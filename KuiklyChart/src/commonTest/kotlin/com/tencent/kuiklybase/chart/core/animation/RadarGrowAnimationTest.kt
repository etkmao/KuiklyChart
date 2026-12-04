package com.tencent.kuiklybase.chart.core.animation

import com.tencent.kuiklybase.chart.core.polar.PolarScale
import com.tencent.kuiklybase.chart.model.RadarDimension
import com.tencent.kuiklybase.chart.model.RadarSeries
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RadarGrowAnimationTest {

    private val centerX = 100f
    private val centerY = 100f
    private val radius = 50f
    private val dimensions = listOf(
        RadarDimension("A", 100f),
        RadarDimension("B", 100f),
        RadarDimension("C", 100f),
    )
    private val series = listOf(
        RadarSeries("s1", listOf(100f, 100f, 100f), 0xFF3B82F6),
    )

    /** 顶点角度：起点在正上方，步长 2π/count。 */
    private fun vertex(progressRatio: Float, index: Int): Pair<Float, Float> {
        val angleStep = (2 * kotlin.math.PI).toFloat() / dimensions.size
        val angle = -kotlin.math.PI.toFloat() / 2f + angleStep * index
        val r = radius * progressRatio
        return centerX + r * cos(angle) to centerY + r * sin(angle)
    }

    @Test
    fun radarGrowModeIsDeclared() {
        assertEquals("RADAR_GROW", ChartAnimationMode.RADAR_GROW.name)
    }

    @Test
    fun radarGrowProducesVisibleAnimation() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.RADAR_GROW
            durationMs = 800
        }
        assertEquals(true, config.shouldAnimate())
        assertEquals(0.5f, config.resolvedProgress(0.5f))
    }

    @Test
    fun radarGrowResolvesFullProgressWhenDisabled() {
        val config = ChartAnimationConfig().apply {
            mode = ChartAnimationMode.RADAR_GROW
            enabled = false
        }
        assertEquals(1f, config.resolvedProgress(0.3f))
    }

    @Test
    fun hitTestAtFullProgressMatchesStaticGeometry() {
        val expected = vertex(1f, 1)
        val hit = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            expected.first, expected.second,
        )
        assertEquals(0 to 1, hit)
    }

    @Test
    fun hitTestFollowsShrunkVerticesDuringAnimation() {
        val half = vertex(0.5f, 2)
        val hitAtHalf = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            half.first, half.second,
            progress = 0.5f,
        )
        assertEquals(0 to 2, hitAtHalf)
    }

    @Test
    fun hitTestMissesFullProgressPointWhileCollapsed() {
        val full = vertex(1f, 1)
        val hit = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            full.first, full.second,
            progress = 0.2f,
        )
        assertNull(hit)
    }

    @Test
    fun hitTestCollapsesToCenterAtZeroProgress() {
        val hit = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            centerX, centerY,
            progress = 0f,
        )
        assertNotNull(hit)
        assertEquals(0, hit.first)
    }

    @Test
    fun hitTestTreatsNonFiniteProgressAsZero() {
        val hit = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            centerX, centerY,
            progress = Float.NaN,
        )
        assertNotNull(hit)
    }

    @Test
    fun hitTestClampsProgressAboveOne() {
        val expected = vertex(1f, 0)
        val hit = PolarScale.hitRadarPoint(
            centerX, centerY, radius, dimensions, series,
            expected.first, expected.second,
            progress = 5f,
        )
        assertEquals(0 to 0, hit)
    }
}
