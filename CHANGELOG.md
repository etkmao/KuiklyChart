# Changelog

## Release
https://github.com/etkmao/KuiklyChart/releases

## Unreleased

- `StockChart` 新增浅色/深色券商主题预设、MA 均线、可选成交量副图与成交量均线，并在 Tooltip 中展示 OHLCV。
- 笛卡尔图 X 轴刻度改为自适应规划，避免标签重叠；复合股票图仅在最底部绘制共享 X 轴。
- 新增基于 `ChartViewportRequest` 的程序化缩放、平移与复位命令。
- `StockChart` 新增类型安全的主图指标与副图指标配置，支持两个独立副图窗格，并让主图和副图共享水平视口与交互状态。
- OHLC、蜡烛柱、股票面积、股票折线、Renko、Kagi 和点数图统一支持点击/长按查看、准星、平移、缩放和双击复位。
- 股票图 Demo 调整为七张示例卡片，K 线统一为带主/副指标的专业复合卡片“K 线图”；周期控件、主题与设备方向由业务/宿主持有。
- 修复组合 K 线图 Demo 上主图/副图指标下拉按钮在切换后文案不更新的问题。
- 修复主图/副图头部指标切换按钮不显示的问题：overlay 槽位状态读取移入响应式 `attr` 块内，布局完成后正确刷新可见性与位置。
- 修复指标下拉菜单选项点不中且点击穿透触发 K 线选中的问题：`StockChart` 新增 `onHeaderSlotsChange` 回调暴露头部槽位矩形，Demo 弹出菜单改为在图表外的卡片层级锚定展示。
- 移除组合 K 线图 Demo 主图下方的“收起/展开/放大/缩小/左移/右移”五按钮工具栏。
- 修复辅助副图 Y 轴数值在中文/宽字符标签下被画布左边界裁切的问题（统一加大 `CartesianLayoutEngine` 左边距）。
- 修复窗格头部信息条放不下时末尾只剩孤立省略号的问题：放不下的整段会被舍弃，而不是用 `…` 占位。

## 1.4.3

- 加开关，可发外网产物，也可发内网产物
- 升级 Kuikly 版本到 2.30.0

## 1.4.1

- 修复入场首帧先完整显示再生长：初始绘制从零进度开始，ChartAnimator.start 同步输出零进度；图表回放在 Core 依赖收集完成后执行，保留 Canvas 动画订阅。
- 修复直角图触摸或视口交互打断动画停在中间态：ChartAnimator.finish 停止帧泵并显示最终几何；卸载仍静默清理。
- 修复 onProgress 内重播、取消或销毁的帧泵重入：代次和运行状态保护阻止旧播放轮残留调度。

## 1.4.0

- 发布仓库：`https://mirrors.tencent.com/repository/maven/kuikly-open/`。
- 发布坐标：`com.tencent.kuiklybase:KuiklyChart:1.4.0-2.1.21`（标准平台）与 `com.tencent.kuiklybase:KuiklyChart:1.4.0-2.0.21-KBA-010`（鸿蒙）。
- 新增图表入场/数据更新动画能力，支持组件：`LineChart`、`BarChart`、`AreaChart`、`ScatterChart`、`PieChart`、`DonutChart`、`RadarChart`。
- 新增动画模式：`Y_GROW`、`X_REVEAL`、`FADE`、`RADIAL_SWEEP`、`RADAR_GROW`。
- `LineChart`/`BarChart`/`AreaChart`/`ScatterChart`/`PieChart`/`RadarChart` Demo 页面接入动画配置，默认支持数据变更重播（`animateDataChange = true`）。

## 1.3.0

- 新增双轴柱状图、瀑布图、直方图、子弹图、半环图、玫瑰图、旭日图、嵌套饼图、OHLC、股票面积图、股票折线图、Renko、Kagi 和点数图公共组件。
- 14 类高级图表统一使用类型安全数据模型、响应式数据 provider、主题配置、点击选择事件和共享渲染内核。
- 修复堆叠面积图、百分比面积图和流图的 Y 轴视口计算，避免堆叠值超出绘图区。

## 1.2.1

- 折线图支持点击空白取消选中、多系列同 X 聚合 Tooltip 与 `tooltip { formatter { ... } }` 格式化 DSL。
- 折线图变体统一开启点按、平移、缩放、双击复位、长按框选与十字准星交互。
- 类别轴刻度优先展示 `ChartDataPoint.label` / `OhlcPoint.label`（柱状 / 条形 / 折线等）。
- 交互事件始终注册，开关在回调内判断。
- 饼图百分比标签归入 `PieChartAttr.showPercentLabel`。
- 主题改为 `ChartThemeOptions` + `resolved()` 不可变快照；运行时改主题需重建节点。
- `StockChart` 不再暴露系列图例配置。

## 1.2.0

- **折线 / 面积职责拆分**：`LineChart` 仅绘制折线与点；面积填充统一走 `AreaChart`（移除 `areaFill`）。
- **单交互壳**：`StockChart` 与系列图共用 `CartesianInteractiveView`（手势 / Tooltip / 框选叠加）。
- **柱状公开面收敛**：`StackedBarChart` / `HorizontalBarChart` 改为 `BarChart` 薄封装。
- **饼 / 环收敛**：`DonutChart` 复用 `PieChart`（`ringWidth` / `centerText`）。
- **手势默认回归组件风格**：默认全量视口；框选放大改为显式开启；移除库内操作提示文案。

## 1.1.0

- LineChart：平滑曲线、点标记配置；选中态保持系列色。
- BarChart：单柱颜色、`stacked` / `horizontal` 变体。
- 新增 `HorizontalBarChart`（条形图）、`StockChart`（K 线）。
- 修复饼/环/散点/柱/线/雷达选中统一变蓝问题。
- 雷达图：轴高亮、系列强调、Tooltip。
- 手势：单指平移、双指捏合、长按框选放大、双击复位、十字准星。

## 1.0.0

- 提供 Line、Bar、Area、Scatter、StackedBar、Pie、Donut、Radar 八类图表。
- 支持主题、响应式数据、选中、拖选、缩放、平移和视口重置。
- 提供 Android、iOS、鸿蒙宿主 Demo。
- 发布坐标：`com.tencent.kuiklybase:KuiklyChart:1.0.0-{kotlin}`。
