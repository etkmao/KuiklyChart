package com.tencent.kuiklybase.chart.core.animation

import kotlin.time.TimeSource

/**
 * 图表动画帧泵。
 *
 * 只负责按帧推进 `[0, 1]` 的进度并把缓动后的值交给 [onProgress]，不持有任何绘制状态。
 * 进度依赖「动画开始时间 + 当前时间戳」计算，因此掉帧只表现为跳帧，不影响总时长。
 * 每次 [start] 都会递增 generation，旧定时器回调自动失效。
 *
 * @param schedule 延时调度，注入 `setTimeout`。
 * @param cancel 取消调度，注入 `clearTimeout`。
 * @param onProgress 进度回调，由宿主写入 `observable` 触发重绘。
 * @param nowMillis 单调毫秒时间源，测试可注入假时钟。
 */
class ChartAnimator(
    private val schedule: (delayMs: Int, block: () -> Unit) -> String,
    private val cancel: (String) -> Unit,
    private val onProgress: (Float) -> Unit,
    private val nowMillis: () -> Long = defaultNowMillis,
) {
    private var timeoutRef: String? = null
    private var generation = 0
    private var startTime = 0L
    private var duration = 0
    private var easing = ChartEasing.LINEAR
    private var disposed = false
    private var running = false

    val isRunning: Boolean get() = running

    /** 从 0 开始播放动画；已结束的动画再次调用会重新起播。 */
    fun start(durationMs: Int, easing: ChartEasing) {
        if (disposed) return
        cancel()
        val currentGeneration = generation
        if (durationMs <= 0) {
            onProgress(1f)
            return
        }
        this.duration = durationMs
        this.easing = easing
        startTime = nowMillis()
        running = true
        onProgress(0f)
        scheduleNext(currentGeneration)
    }

    /** 停止动画，保留当前已绘制的进度。 */
    fun cancel() {
        generation += 1
        running = false
        cancelPending()
    }

    /** 用户交互打断时停止调度并落到最终态；卸载仍使用 dispose 静默清理。 */
    fun finish() {
        if (disposed) return
        cancel()
        onProgress(1f)
    }

    /** 页面卸载时释放：停止动画且此后不再接受新的播放请求。 */
    fun dispose() {
        disposed = true
        cancel()
    }

    private fun cancelPending() {
        val pending = timeoutRef
        timeoutRef = null
        pending?.let(cancel)
    }

    private fun scheduleNext(currentGeneration: Int) {
        if (disposed || !running || currentGeneration != generation || timeoutRef != null) return
        timeoutRef = schedule(FRAME_DELAY_MS) {
            if (disposed || !running || currentGeneration != generation) return@schedule
            timeoutRef = null
            tick(currentGeneration)
        }
    }

    private fun tick(currentGeneration: Int) {
        val elapsed = (nowMillis() - startTime).toFloat()
        val fraction = if (duration <= 0) 1f else sanitizeFraction(elapsed / duration)
        if (fraction >= 1f) {
            running = false
            onProgress(1f)
            return
        }
        onProgress(easing.apply(fraction))
        scheduleNext(currentGeneration)
    }

    private companion object {
        /** 目标帧间隔；实际帧率由宿主运行时决定。 */
        const val FRAME_DELAY_MS = 16
    }
}

/** 基于标准库单调时钟的默认毫秒时间源（同一进程内只创建一次起点）。 */
private val monotonicOrigin: TimeSource.Monotonic = TimeSource.Monotonic
private val monotonicStart: kotlin.time.TimeMark = monotonicOrigin.markNow()

private val defaultNowMillis: () -> Long = { monotonicStart.elapsedNow().inWholeMilliseconds }
