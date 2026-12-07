package com.tencent.kuiklybase.chart.core.animation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartAnimatorTest {

    /** 假调度器：手动推进时间，避免依赖真实定时器。 */
    private class FakeClock {
        var now: Long = 0L
        private var nextId = 0
        private val pending = mutableMapOf<String, () -> Unit>()
        val scheduledDelays = mutableListOf<Int>()

        fun schedule(delayMs: Int, block: () -> Unit): String {
            val id = "t${nextId++}"
            scheduledDelays += delayMs
            pending[id] = block
            return id
        }

        fun cancel(id: String) {
            pending.remove(id)
        }

        fun advance(ms: Long, stepMs: Long = 16L) {
            var remaining = ms
            while (remaining > 0) {
                val step = minOf(stepMs, remaining)
                now += step
                remaining -= step
                val due = pending.entries.toList()
                pending.clear()
                due.forEach { it.value() }
            }
        }

        val hasPending: Boolean get() = pending.isNotEmpty()
    }

    private fun animator(
        clock: FakeClock,
        onProgress: (Float) -> Unit,
    ) = ChartAnimator(
        schedule = clock::schedule,
        cancel = clock::cancel,
        onProgress = onProgress,
        nowMillis = { clock.now },
    )

    @Test
    fun start_reportsProgressFromZeroToOne() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.start(durationMs = 160, easing = ChartEasing.LINEAR)
        clock.advance(200)

        assertTrue(seen.isNotEmpty())
        assertEquals(1f, seen.last())
        assertFalse(subject.isRunning)
        assertFalse(clock.hasPending)
    }

    @Test
    fun start_firstFrameReportsZeroImmediately() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.start(durationMs = 100, easing = ChartEasing.LINEAR)

        assertEquals(listOf(0f), seen, "entrance starts at zero before the first tick")
        assertTrue(subject.isRunning)
    }

    @Test
    fun start_progressIsMonotonic() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.start(durationMs = 320, easing = ChartEasing.EASE_OUT)
        clock.advance(400)

        var previous = -1f
        seen.forEach { value ->
            assertTrue(value >= previous, "progress went backwards: $value after $previous")
            previous = value
        }
    }

    @Test
    fun cancel_stopsFurtherCallbacks() {
        val clock = FakeClock()
        var count = 0
        val subject = animator(clock) { count++ }

        subject.start(durationMs = 320, easing = ChartEasing.LINEAR)
        clock.advance(64)
        val afterCancel = count
        subject.cancel()
        clock.advance(320)

        assertEquals(afterCancel, count)
        assertFalse(subject.isRunning)
        assertFalse(clock.hasPending)
    }

    @Test
    fun dispose_cancelsPendingTimer() {
        val clock = FakeClock()
        val subject = animator(clock) {}

        subject.start(durationMs = 500, easing = ChartEasing.LINEAR)
        assertTrue(clock.hasPending)

        subject.dispose()

        assertFalse(clock.hasPending)
        assertFalse(subject.isRunning)
    }

    @Test
    fun start_withNonPositiveDuration_jumpsToEndWithoutScheduling() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.start(durationMs = 0, easing = ChartEasing.EASE_OUT)

        assertEquals(listOf(1f), seen)
        assertFalse(subject.isRunning)
        assertFalse(clock.hasPending)
    }

    @Test
    fun start_restartsFromZeroWhenAlreadyRunning() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.start(durationMs = 320, easing = ChartEasing.LINEAR)
        clock.advance(160)
        assertTrue(seen.last() < 1f)

        subject.start(durationMs = 320, easing = ChartEasing.LINEAR)
        clock.advance(400)

        assertEquals(1f, seen.last())
        assertTrue(seen.min() < 0.5f, "restart must begin near 0, min=${seen.min()}")
    }

    @Test
    fun disposedAnimator_ignoresStart() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }

        subject.dispose()
        subject.start(durationMs = 100, easing = ChartEasing.LINEAR)
        clock.advance(200)

        assertTrue(seen.isEmpty())
    }

    @Test
    fun finish_stopsFramesAndReportsFinalProgress() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        val subject = animator(clock) { seen += it }
        subject.start(100, ChartEasing.LINEAR)
        clock.advance(32)
        subject.finish()
        assertEquals(1f, seen.last())
        assertFalse(subject.isRunning)
        val count = seen.size
        clock.advance(200)
        assertEquals(count, seen.size)
    }

    @Test
    fun cancelFromProgressCallbackCannotRestartFramePump() {
        val clock = FakeClock()
        lateinit var subject: ChartAnimator
        subject = animator(clock) { progress -> if (progress > 0f) subject.cancel() }
        subject.start(100, ChartEasing.LINEAR)
        clock.advance(16)
        assertFalse(subject.isRunning)
        assertEquals(1, clock.scheduledDelays.size)
        clock.advance(200)
        assertEquals(1, clock.scheduledDelays.size)
    }

    @Test
    fun restartFromProgressCallbackSchedulesOnlyTheNewGeneration() {
        val clock = FakeClock()
        val seen = mutableListOf<Float>()
        var restarted = false
        lateinit var subject: ChartAnimator
        subject = animator(clock) { progress ->
            seen += progress
            if (progress > 0f && progress < 1f && !restarted) {
                restarted = true
                subject.start(100, ChartEasing.LINEAR)
            }
        }
        subject.start(100, ChartEasing.LINEAR)
        clock.advance(16)
        assertEquals(0f, seen.last())
        assertEquals(2, clock.scheduledDelays.size)
        clock.advance(200)
        assertEquals(1f, seen.last())
        assertFalse(subject.isRunning)
    }

    @Test
    fun finishFromInitialProgressDoesNotScheduleFirstFrame() {
        val clock = FakeClock()
        lateinit var subject: ChartAnimator
        subject = animator(clock) { progress -> if (progress == 0f) subject.finish() }
        subject.start(100, ChartEasing.LINEAR)
        assertFalse(subject.isRunning)
        assertTrue(clock.scheduledDelays.isEmpty())
    }

    @Test
    fun disposeFromProgressCallbackDoesNotLeaveFrameCallbacks() {
        val clock = FakeClock()
        lateinit var subject: ChartAnimator
        subject = animator(clock) { progress -> if (progress > 0f) subject.dispose() }
        subject.start(100, ChartEasing.LINEAR)
        clock.advance(16)
        assertFalse(subject.isRunning)
        assertEquals(1, clock.scheduledDelays.size)
    }

    @Test
    fun frameDelay_neverNegative() {
        val clock = FakeClock()
        val subject = animator(clock) {}

        subject.start(durationMs = 200, easing = ChartEasing.LINEAR)
        clock.advance(64)

        assertTrue(clock.scheduledDelays.all { it >= 0 }, "delays=${clock.scheduledDelays}")
    }
}
