# 图表展示动画设计

## 目标与范围

为 KuiklyChart 增加首次展示与数据变更时的入场动画，对齐 MPAndroidChart / DGCharts / @ohos/mpchart 的核心动画体验。

阶段一覆盖笛卡尔系列图（折线、柱、堆叠柱、横向柱、面积、散点）与极坐标图（饼图、环形图）；`AdvancedChartView` 的 8 种高级股票图变体与 `StockChartView` 的专业 K 线动画留待阶段二，通过 `FADE` 模式统一兜底。

动画是显式开启的能力：默认 `ChartAnimationMode.NONE`，现有业务与 Demo 零行为变化。

## 现状约束

1. 渲染是全量重绘：`Canvas { context, width, height -> ... }` 每次回调都把整张图从头画一遍（`CartesianInteractiveView.body()` 中 `drawPlot` → `drawBrush` → `drawCrosshairOverlay`）。动画无需增量 diff，只需每帧修改一个能触发重绘的状态。
2. 重绘由 `observable` 驱动：`viewport`、`selection`、`canvasWidth` 等都是 `observable`，赋值即触发子树重组并重新执行 `Canvas` 回调，这是天然的动画帧泵。
3. 时间源只有 `setTimeout` / `clearTimeout`。仓库内无 `Animate` / `requestAnimationFrame` 使用，需自建帧驱动；`ViewportCommandDrainScheduler` 已提供「带 generation 校验的定时器调度器」范式。
4. 几何绘制函数内部直接计算最终像素（`drawPieSlices` 由 `value / total` 得到 sweep，`drawBarSeries` 由 baseline 画到 value），因此只插值 `viewport` / `selection` 不会产生动画；必须把「进度」传入绘制层，让几何在源头收缩。

## 参考库模型

| 库 | 模型 | 关键特征 |
| --- | --- | --- |
| MPAndroidChart | `Animator` 子类 + `AnimationEasing` | 动画对象只产出 `phaseX` / `phaseY`，`Renderer` 每帧按百分比重算变换 |
| DGCharts | 同 MPAndroidChart 的 Swift 分支 | `ChartAnimator.update()` 每帧更新相位，Renderer 消费 |
| @ohos/mpchart | ArkTS 重写，语义对齐 MPAndroidChart | 属性动画每帧读百分比重绘 |

三者共性可归纳为三层：Animator 只产出 `[0,1]` 百分比与缓动；Phase 把百分比映射为 Y 缩放 / X 逐步展开 / 扇形扫角 / 透明度；Renderer 消费相位。

KuiklyChart 的落点：Animator 用 `setTimeout` 帧泵实现，Phase 以参数传入，Renderer 在几何计算处乘系数。

## 架构方案

新增 `core/animation/` 三个模块，均不依赖 View：

- `ChartEasing`：纯函数缓动（`LINEAR` / `EASE_IN` / `EASE_OUT` / `EASE_IN_OUT` / `OVERSHOOT`），端点严格满足 `f(0) = 0`、`f(1) = 1`。
- `ChartAnimator`：帧泵，构造时注入 `schedule` / `cancel` / `onProgress`，内部用绝对时间戳计算进度，带 generation 校验与 `dispose()`。
- `ChartAnimationConfig`：DSL 配置，挂在 `CartesianChartAttr` / `PolarChartAttr` 上。

### 相位模式

| 模式 | 适用 | 作用 | 做法 |
| --- | --- | --- | --- |
| `NONE` | 默认 | 无动画 | 进度恒为 1 |
| `Y_GROW` | 折线、柱、堆叠柱、横向柱、面积、K 线 | Y 轴 | 绘制时把 value 向 baseline（0 或 plot 底部）插值，网格与坐标轴保持静态 |
| `X_REVEAL` | 折线、散点 | X 轴 | 只画前 `ceil(n * f)` 个点，末点段内插值 |
| `RADIAL_SWEEP` | 饼图、环形图 | 角度 | sweep 乘 `f`，同时作用于绘制与命中测试 |
| `FADE` | 所有图（兜底） | alpha | 整层绘制乘透明度 |

`RADIAL_SWEEP` 必须让 `PolarHitTester.hitSlice` 消费同一个进度，否则动画中途点击会命中尚未绘制的扇区；唯一真源是 View 上的 `animateFraction`。

### 绘制层改造

`ChartCanvasRenderer` 的 `drawLineSeries`、`drawLineSeriesEnhanced`、`drawBarSeries`、`drawStackedBarSeries`、`drawHorizontalBarSeries`、`drawAreaSeries`、`drawScatterSeries`、`drawPieSlices` 新增带默认值的 `progress: Float = 1f` 参数：

- `progress == 1f` 时必须走与旧实现完全一致的代码路径，保证像素级回归安全。
- `drawGrid` / `drawAxes` / 阈值线 / 注释不参与动画。
- 几何映射统一走可测的纯函数：`chartYWithProgress(y, yRef, progress)`、`chartSweepWithProgress(sweep, progress)`、`chartVisiblePointCount(total, progress)`。

绘制壳改造：

- `CartesianInteractiveView` 新增 `protected var animateFraction by observable(1f)` 与 `protected fun progress(): Float`；抽象方法 `drawPlot` 签名不变，子类按需读取进度。
- `PolarChartChromeView` 同样新增 `animateFraction`。

### 触发时机

触发点只有三个，互斥去重：

1. `created()` 后首次拿到有效画布尺寸（非 0）。
2. 数据指纹变化（`animateDataChange = true`）。
3. `resetViewport()` 重播（默认关闭）。

手势开始时必须打断动画：`onViewportChanged` 与 `touchDown` 中调用 cancel，否则拖拽过程中 Y 比例仍在变化。

```mermaid
sequenceDiagram
    participant V as View
    participant A as ChartAnimator
    participant C as Canvas
    V->>A: start(duration, easing)
    loop 每帧
        A->>V: animateFraction = eased(t)
        V->>C: observable 触发重绘
        C->>C: drawPlot(progress)
    end
    V->>A: cancel()（手势开始 / viewWillUnload）
```

## 公共 API

```kotlin
BarChart(series) {
    attr {
        animation {
            mode = ChartAnimationMode.Y_GROW
            durationMs = 600
            easing = ChartEasing.EASE_OUT
        }
    }
}
```

`ChartAnimationConfig` 字段：`enabled`（默认 true）、`durationMs`（默认 800，非正值表示直接就位）、`easing`（默认 `EASE_OUT`）、`mode`（默认 `NONE`）、`animateDataChange`（默认 true）、`initialDelayMs`（默认 0）。

## 性能与风险

| 风险 | 对策 |
| --- | --- |
| 帧率无保障 | 用绝对时间戳算进度，掉帧只跳帧不变时长；duration 不写死 |
| 全量重绘成本 | 动画期间网格/轴保持静态，避免重复布局计算 |
| 定时器泄漏 | `viewWillUnload` 调 `dispose()`；generation 校验旧回调失效 |
| 视口事件污染 | `animateFraction` 绝不写入 `viewport`，不触发 `onViewportChange` / `onSelectionChange` |
| 命中错位 | `RADIAL_SWEEP` 下绘制与命中共享同一进度 |

## 测试

- `ChartEasing`：端点精确性、区间内单调性、`OVERSHOOT` 越界范围。
- `ChartAnimator`：注入假调度器，断言帧推进、cancel 后不再回调、dispose 清理挂起定时器、`duration = 0` 直接就位、进度不倒流。
- 几何纯函数：`progress = 0` 退化态、`progress = 1` 与原值一致、边界与非法输入。
- 兼容性：`progress = 1f` 时渲染结果与原实现一致；未开启动画的既有测试保持通过。
