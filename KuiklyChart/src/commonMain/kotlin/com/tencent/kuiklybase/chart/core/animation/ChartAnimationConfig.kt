package com.tencent.kuiklybase.chart.core.animation

/** 图表入场动画的相位模式。 */
enum class ChartAnimationMode {
    /** 关闭动画（默认）。 */
    NONE,

    /** 数据图元从基线向目标值生长，网格与坐标轴保持静态。 */
    Y_GROW,

    /** 数据沿 X 轴从左向右逐步展开。 */
    X_REVEAL,

    /** 极坐标扇形扫角展开。 */
    RADIAL_SWEEP,

    /**
     * 雷达图顶点从圆心沿各轴向外生长，基准网格与坐标轴保持静态。
     * 仅对雷达图生效；作用于其他图时等价于不播放动画。
     */
    RADAR_GROW,

    /** 整层透明度渐入，作为任意图的兜底方案。 */
    FADE,
}

/**
 * 图表动画配置。
 *
 * 默认为 [ChartAnimationMode.NONE]，即不改变既有渲染行为；业务需显式开启。
 */
class ChartAnimationConfig {
    var enabled: Boolean = true

    /** 动画总时长（毫秒）。非正值表示直接就位、不播放动画。 */
    var durationMs: Int = 800
        set(value) {
            field = value.coerceAtLeast(0)
        }

    var easing: ChartEasing = ChartEasing.EASE_OUT

    var mode: ChartAnimationMode = ChartAnimationMode.NONE

    /** 数据变更时是否重播动画。 */
    var animateDataChange: Boolean = true

    /** 首次展示前的延迟（毫秒）。 */
    var initialDelayMs: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
        }

    /** 当前配置是否会产生可见动画。 */
    fun shouldAnimate(): Boolean =
        enabled && mode != ChartAnimationMode.NONE && durationMs > 0

    /**
     * 把当前播放进度解析成绘制使用的进度。
     *
     * 未开启动画、模式为 NONE、或进度非有限时返回 1，即完全展开的静态图。
     * 非正时长同样返回 1，实现「无动画直接落位」。
     */
    fun resolvedProgress(activeFraction: Float): Float {
        if (!shouldAnimate()) return 1f
        return sanitizeFraction(activeFraction)
    }
}
