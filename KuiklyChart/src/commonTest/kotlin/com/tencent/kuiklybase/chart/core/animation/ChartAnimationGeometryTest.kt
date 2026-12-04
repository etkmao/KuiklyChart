package com.tencent.kuiklybase.chart.core.animation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChartAnimationGeometryTest {

    @Test
    fun xWithProgress_atZeroCollapsesToReference() {
        assertEquals(40f, chartXWithProgress(x = 200f, xRef = 40f, progress = 0f))
    }

    @Test
    fun xWithProgress_atOneKeepsOriginalValue() {
        assertEquals(200f, chartXWithProgress(x = 200f, xRef = 40f, progress = 1f))
    }

    @Test
    fun xWithProgress_interpolatesLinearly() {
        assertEquals(120f, chartXWithProgress(x = 200f, xRef = 40f, progress = 0.5f))
    }

    @Test
    fun xWithProgress_returnsReferenceForNonFiniteInput() {
        assertEquals(40f, chartXWithProgress(x = Float.NaN, xRef = 40f, progress = 0.5f))
        assertEquals(40f, chartXWithProgress(x = 200f, xRef = 40f, progress = Float.NaN))
    }

    @Test
    fun yWithProgress_atZeroCollapsesToReference() {
        assertEquals(120f, chartYWithProgress(y = 20f, yRef = 120f, progress = 0f))
    }

    @Test
    fun yWithProgress_atOneKeepsOriginalValue() {
        assertEquals(20f, chartYWithProgress(y = 20f, yRef = 120f, progress = 1f))
    }

    @Test
    fun yWithProgress_interpolatesLinearly() {
        assertEquals(70f, chartYWithProgress(y = 20f, yRef = 120f, progress = 0.5f))
    }

    @Test
    fun yWithProgress_worksBesidesBaselineBelow() {
        assertEquals(100f, chartYWithProgress(y = 180f, yRef = 100f, progress = 0f))
        assertEquals(180f, chartYWithProgress(y = 180f, yRef = 100f, progress = 1f))
    }

    @Test
    fun yWithProgress_returnsReferenceForNonFiniteInput() {
        assertEquals(50f, chartYWithProgress(y = Float.NaN, yRef = 50f, progress = 0.5f))
        assertEquals(50f, chartYWithProgress(y = 10f, yRef = 50f, progress = Float.NaN))
    }

    @Test
    fun yWithProgress_preservesExactValueAtFullProgress() {
        val sample = 33.333f
        assertEquals(sample, chartYWithProgress(y = sample, yRef = 200f, progress = 1f))
    }

    @Test
    fun sweepWithProgress_scalesAngles() {
        assertEquals(0f, chartSweepWithProgress(sweep = 1.5f, progress = 0f))
        assertEquals(1.5f, chartSweepWithProgress(sweep = 1.5f, progress = 1f))
        assertEquals(0.75f, chartSweepWithProgress(sweep = 1.5f, progress = 0.5f))
    }

    @Test
    fun sweepWithProgress_rejectsNegativeSweep() {
        assertEquals(0f, chartSweepWithProgress(sweep = -1f, progress = 1f))
    }

    @Test
    fun sweepWithProgress_returnsZeroForNonFiniteProgress() {
        assertEquals(0f, chartSweepWithProgress(sweep = 1f, progress = Float.NaN))
    }

    @Test
    fun visiblePointCount_atZeroDrawsNothing() {
        assertEquals(0, chartVisiblePointCount(total = 10, progress = 0f))
    }

    @Test
    fun visiblePointCount_atOneDrawsEverything() {
        assertEquals(10, chartVisiblePointCount(total = 10, progress = 1f))
    }

    @Test
    fun visiblePointCount_roundsUpSoTheLeadingPointIsAlwaysVisible() {
        assertEquals(1, chartVisiblePointCount(total = 10, progress = 0.01f))
        assertEquals(4, chartVisiblePointCount(total = 10, progress = 0.35f))
        assertEquals(10, chartVisiblePointCount(total = 10, progress = 0.95f))
    }

    @Test
    fun visiblePointCount_neverExceedsTotal() {
        assertEquals(10, chartVisiblePointCount(total = 10, progress = 5f))
    }

    @Test
    fun visiblePointCount_handlesEmptySeries() {
        assertEquals(0, chartVisiblePointCount(total = 0, progress = 0.5f))
        assertEquals(0, chartVisiblePointCount(total = -3, progress = 0.5f))
    }

    @Test
    fun revealSegmentFraction_atFullProgressIsOne() {
        assertEquals(1f, chartRevealSegmentFraction(total = 10, progress = 1f))
    }

    @Test
    fun revealSegmentFraction_partialSegmentIsPiecewiseLinear() {
        val fraction = chartRevealSegmentFraction(total = 10, progress = 0.35f)
        assertTrue(fraction > 0.4f && fraction < 0.6f, "expected partial segment, got $fraction")
    }

    @Test
    fun revealSegmentFraction_zeroWhenNothingDrawable() {
        assertEquals(0f, chartRevealSegmentFraction(total = 0, progress = 0.5f))
        assertEquals(0f, chartRevealSegmentFraction(total = 10, progress = 0f))
    }

    @Test
    fun resolvedAnimationProgress_mapsActiveFractionThroughEasing() {
        assertEquals(
            1f,
            resolveAnimationProgress(fraction = 1f, easing = ChartEasing.LINEAR),
        )
        assertEquals(
            ChartEasing.EASE_OUT.apply(0.4f),
            resolveAnimationProgress(fraction = 0.4f, easing = ChartEasing.EASE_OUT),
        )
    }

    @Test
    fun resolvedAnimationProgress_clampsBeforeEasing() {
        assertEquals(1f, resolveAnimationProgress(fraction = 2f, easing = ChartEasing.LINEAR))
        assertEquals(0f, resolveAnimationProgress(fraction = -1f, easing = ChartEasing.LINEAR))
    }
}
