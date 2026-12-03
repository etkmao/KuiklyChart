package com.tencent.kuiklybase.chart.core.animation

import kotlin.math.abs

/**
 * 动画缓动函数。所有实现满足 `f(0) = 0`、`f(1) = 1`，并将输入钳制到 `[0, 1]`。
 */
enum class ChartEasing {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT,
    OVERSHOOT;

    /** 将归一化进度 `t` 映射为缓动后的进度；`OVERSHOOT` 可能短暂超过 1。 */
    fun apply(t: Float): Float {
        val clamped = sanitizeFraction(t)
        return when (this) {
            LINEAR -> clamped
            EASE_IN -> clamped * clamped
            EASE_OUT -> easeOut(clamped)
            EASE_IN_OUT -> if (clamped < 0.5f) {
                2f * clamped * clamped
            } else {
                val flipped = 1f - clamped
                1f - 2f * flipped * flipped
            }
            OVERSHOOT -> overshoot(clamped)
        }
    }
}

/**
 * 把颜色按动画进度降低不透明度，用于 [ChartAnimationMode.FADE]。
 *
 * 返回原始 Long 颜色值（ARGB），`progress = 1` 时原值不变。
 */
fun chartAlphaColor(color: Long, progress: Float): Long {
    if (progress >= 1f) return color
    val alpha = chartAlphaWithProgress(progress)
    if (alpha >= 1f) return color
    val base = color and 0x00FFFFFFL
    val alphaBits = (alpha * 255f).toInt().coerceIn(0, 255).toLong() shl 24
    return base or alphaBits
}

/** 把任意输入钳制到 `[0, 1]`；非有限值视为已完成。 */
fun sanitizeFraction(t: Float): Float = when {
    t.isNaN() -> 1f
    t <= 0f -> 0f
    t >= 1f -> 1f
    else -> t
}

/**
 * 透明度渐入用的 alpha 系数。
 *
 * 预留一段最短显示时长，避免线性 alpha 让首尾帧几乎不可见。
 */
fun chartAlphaWithProgress(progress: Float): Float {
    if (progress.isNaN()) return 1f
    val clamped = progress.coerceIn(0f, 1f)
    return FADE_FLOOR + (1f - FADE_FLOOR) * clamped
}

private const val FADE_FLOOR = 0.15f

private fun easeOut(t: Float): Float {
    val flipped = 1f - t
    val value = 1f - flipped * flipped
    // 浮点误差兜底，保证端点严格为 0 / 1。
    return when {
        abs(t) < EPSILON -> 0f
        abs(t - 1f) < EPSILON -> 1f
        else -> value
    }
}

private fun overshoot(t: Float): Float {
    if (t <= 0f) return 0f
    if (t >= 1f) return 1f
    // 以 ease-out 为骨架，保证单调且非负；尾部叠加一个平滑鼓包形成回弹，
    // 鼓包在 t = 1 处严格归零，因此端点保持精确。
    val bone = 1f - (1f - t) * (1f - t)
    if (t <= OVERSHOOT_START) return bone
    val span = 1f - OVERSHOOT_START
    val u = (t - OVERSHOOT_START) / span
    val bump = OVERSHOOT_LIFT * u * (1f - u) * (1f - u) * 4f
    return (bone + bump).coerceIn(0f, OVERSHOOT_MAX)
}

private const val EPSILON = 1e-7f
private const val OVERSHOOT_LIFT = 0.16f
private const val OVERSHOOT_START = 0.55f
private const val OVERSHOOT_MAX = 1.2f
