package com.tencent.kuiklybase.chart.core.animation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChartEasingTest {

    private val allEasings = ChartEasing.entries

    @Test
    fun everyEasing_hasExactEndpoints() {
        allEasings.forEach { easing ->
            assertEquals(0f, easing.apply(0f), "easing=$easing start")
            assertEquals(1f, easing.apply(1f), "easing=$easing end")
        }
    }

    @Test
    fun everyEasing_clampsInputOutsideUnitRange() {
        allEasings.forEach { easing ->
            assertEquals(0f, easing.apply(-5f), "easing=$easing negative")
            assertEquals(1f, easing.apply(3f), "easing=$easing overflow")
        }
    }

    @Test
    fun everyEasing_nonDecreasingAtSamplePoints() {
        val samples = (0..20).map { it / 20f }
        allEasings.filter { it != ChartEasing.OVERSHOOT }.forEach { easing ->
            var previous = -1f
            samples.forEach { t ->
                val value = easing.apply(t)
                assertTrue(value >= previous, "easing=$easing not monotonic at t=$t")
                previous = value
            }
        }
    }

    @Test
    fun overshoot_isNeverNegativeAndNeverRunsAway() {
        (0..100).forEach { step ->
            val value = ChartEasing.OVERSHOOT.apply(step / 100f)
            assertTrue(value >= 0f, "OVERSHOOT went negative at step=$step: $value")
            assertTrue(value <= 1.2f, "OVERSHOOT overshoots too far at step=$step: $value")
        }
    }

    @Test
    fun overshoot_returnsToZeroBeforeItOvershoots_soGrowthNeverRunsBackwardsAtStart() {
        // 回弹允许尾部回落，但不允许开头先负向扯动（否则几何会反向生长）。
        val earlySamples = (0..50).map { it / 100f }
        var previous = -1f
        earlySamples.forEach { t ->
            val value = ChartEasing.OVERSHOOT.apply(t)
            assertTrue(value >= previous, "OVERSHOOT reversed at t=$t")
            previous = value
        }
    }

    @Test
    fun easeOut_progressesFasterThanLinearAtStart() {
        assertTrue(ChartEasing.EASE_OUT.apply(0.25f) > ChartEasing.LINEAR.apply(0.25f))
    }

    @Test
    fun easeIn_progressesSlowerThanLinearAtStart() {
        assertTrue(ChartEasing.EASE_IN.apply(0.25f) < ChartEasing.LINEAR.apply(0.25f))
    }

    @Test
    fun linear_isIdentityInsideRange() {
        assertEquals(0.25f, ChartEasing.LINEAR.apply(0.25f))
        assertEquals(0.75f, ChartEasing.LINEAR.apply(0.75f))
    }

    @Test
    fun overshoot_exceedsOneInTheMiddleButSettlesAtOne() {
        val peak = ChartEasing.OVERSHOOT.apply(0.7f)
        assertTrue(peak > 1f, "expected overshoot above 1, got $peak")
        assertTrue(peak < 1.4f, "expected moderate overshoot, got $peak")
        assertEquals(1f, ChartEasing.OVERSHOOT.apply(1f))
    }

    @Test
    fun overshootAtZero_isZero() {
        assertEquals(0f, ChartEasing.OVERSHOOT.apply(0f))
    }
}
