package com.tencent.kuiklybase.chart.core.animation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartAnimationLengthTest {

    @Test
    fun resolvedProgress_returnsOneWhenAnimationDisabled() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.Y_GROW
            enabled = false
        }

        assertEquals(1f, config.resolvedProgress(activeFraction = 0.3f))
        assertFalse(config.shouldAnimate())
    }

    @Test
    fun resolvedProgress_returnsOneWhenModeIsNone() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.NONE
        }

        assertEquals(1f, config.resolvedProgress(activeFraction = 0.3f))
        assertFalse(config.shouldAnimate())
    }

    @Test
    fun resolvedProgress_returnsActiveFractionWhenEnabled() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.RADIAL_SWEEP
        }

        assertEquals(0.3f, config.resolvedProgress(activeFraction = 0.3f))
        assertTrue(config.shouldAnimate())
    }

    @Test
    fun resolvedProgress_clampsFractionIntoUnitRange() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.Y_GROW
        }

        assertEquals(0f, config.resolvedProgress(activeFraction = -1f))
        assertEquals(1f, config.resolvedProgress(activeFraction = 2f))
    }

    @Test
    fun resolvedProgress_treatsNonFiniteFractionAsComplete() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.Y_GROW
        }

        assertEquals(1f, config.resolvedProgress(activeFraction = Float.NaN))
    }

    @Test
    fun defaults_areSafeAndBackwardsCompatible() {
        val config = ChartAnimationConfig()

        assertTrue(config.enabled)
        assertEquals(ChartAnimationMode.NONE, config.mode)
        assertEquals(800, config.durationMs)
        assertEquals(ChartEasing.EASE_OUT, config.easing)
        assertTrue(config.animateDataChange)
        assertEquals(0, config.initialDelayMs)
        assertFalse(config.shouldAnimate())
    }

    @Test
    fun durationSetter_rejectsInvalidValues() {
        val config = ChartAnimationConfig()

        config.durationMs = -100
        assertEquals(0, config.durationMs)

        config.durationMs = 950
        assertEquals(950, config.durationMs)
    }

    @Test
    fun initialDelaySetter_rejectsNegativeValues() {
        val config = ChartAnimationConfig()

        config.initialDelayMs = -50
        assertEquals(0, config.initialDelayMs)

        config.initialDelayMs = 200
        assertEquals(200, config.initialDelayMs)
    }

    @Test
    fun nonPositiveDuration_meansAnimationSettlesImmediately() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.Y_GROW
            durationMs = 0
        }

        assertEquals(1f, config.resolvedProgress(activeFraction = 0f))
    }
}
