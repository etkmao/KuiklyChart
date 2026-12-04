package com.tencent.kuiklybase.chart.core.animation

/**
 * 绘制层使用的动画几何纯函数。
 *
 * 全部满足「进度为 1 时输出与原始值完全一致」的契约（[chartYWithProgress] 除外，
 * 但它在进度为 1 时直接返回原始 `y`），从而保证关闭动画时像素级无回归。
 */

/** 把像素 Y 向参考基线 [yRef] 插值；`progress = 0` 时贴在基线，`progress = 1` 时返回原值。 */
fun chartYWithProgress(y: Float, yRef: Float, progress: Float): Float {
    if (!y.isFinite() || !yRef.isFinite() || progress.isNaN()) return yRef
    if (progress >= 1f) return y
    if (progress <= 0f) return yRef
    return yRef + (y - yRef) * progress
}

/** 把像素 X 向参考位置 [xRef] 插值；用于横向柱条的生长。 */
fun chartXWithProgress(x: Float, xRef: Float, progress: Float): Float {
    if (!x.isFinite() || !xRef.isFinite() || progress.isNaN()) return xRef
    if (progress >= 1f) return x
    if (progress <= 0f) return xRef
    return xRef + (x - xRef) * progress
}

/** 缩放极坐标扇区的扫角；负角度归零，非有限进度视为 0。 */
fun chartSweepWithProgress(sweep: Float, progress: Float): Float {
    if (!sweep.isFinite() || sweep <= 0f) return 0f
    if (progress.isNaN()) return 0f
    val clamped = progress.coerceIn(0f, 1f)
    return sweep * clamped
}

/**
 * X 轴展开模式下已完整绘制的点数。
 *
 * 使用向上取整，保证进度刚起步时也能画出第一个点，不会出现「空白闪帧」。
 */
fun chartVisiblePointCount(total: Int, progress: Float): Int {
    if (total <= 0 || progress.isNaN() || progress <= 0f) return 0
    if (progress >= 1f) return total
    val scaled = total * progress
    val ceil = kotlin.math.ceil(scaled).toInt()
    return ceil.coerceIn(1, total)
}

/**
 * X 轴展开模式下最后一个可见点到下一个点的段内插值比例，取值 `[0, 1)`。
 *
 * 用于让「正在生长」的那一段线不出现突变。
 */
fun chartRevealSegmentFraction(total: Int, progress: Float): Float {
    if (total <= 0 || progress.isNaN() || progress <= 0f) return 0f
    if (progress >= 1f) return 1f
    val scaled = total * progress
    val whole = scaled.toInt().coerceIn(0, total)
    if (whole >= total) return 1f
    return (scaled - whole).coerceIn(0f, 1f)
}

/** 把原始播放进度经缓动映射为绘制进度，入参先钳制到 `[0, 1]`。 */
fun resolveAnimationProgress(fraction: Float, easing: ChartEasing): Float =
    easing.apply(sanitizeFraction(fraction))
