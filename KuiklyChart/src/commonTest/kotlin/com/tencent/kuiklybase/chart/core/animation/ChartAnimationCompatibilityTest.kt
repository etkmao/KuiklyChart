package com.tencent.kuiklybase.chart.core.animation

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 动画接入的兼容性约束：关闭动画时几何映射必须与原始实现逐点一致。
 */
class ChartAnimationCompatibilityTest {

    @Test
    fun yMappingAtFullProgress_isBitIdenticalToOriginal() {
        val values = listOf(0.1f, 12.34f, 99.99f, 1000f, -42.5f)
        val refs = listOf(0f, 120f, 333.3333f)
        refs.forEach { ref ->
            values.forEach { value ->
                assertEquals(value, chartYWithProgress(value, ref, 1f), "value=$value ref=$ref")
            }
        }
    }

    @Test
    fun xMappingAtFullProgress_isBitIdenticalToOriginal() {
        val values = listOf(0.1f, 12.34f, 99.99f, 1000f, -42.5f)
        val refs = listOf(0f, 40f, 333.3333f)
        refs.forEach { ref ->
            values.forEach { value ->
                assertEquals(value, chartXWithProgress(value, ref, 1f), "value=$value ref=$ref")
            }
        }
    }

    @Test
    fun sweepAtFullProgress_isBitIdenticalToOriginal() {
        listOf(0.001f, 0.7853982f, 3.1415927f, 6.2831855f).forEach { sweep ->
            assertEquals(sweep, chartSweepWithProgress(sweep, 1f), "sweep=$sweep")
        }
    }

    @Test
    fun defaultConfigProducesFullProgressForEveryActiveFraction() {
        val config = ChartAnimationConfig()
        listOf(0f, 0.1f, 0.5f, 0.99f, 1f).forEach { fraction ->
            assertEquals(1f, config.resolvedProgress(fraction), "fraction=$fraction")
        }
    }

    @Test
    fun modeNoneProducesFullProgressEvenWhenEnabled() {
        val config = ChartAnimationConfig().apply {
            enabled = true
            mode = ChartAnimationMode.NONE
        }
        assertEquals(1f, config.resolvedProgress(0.25f))
    }

    @Test
    fun visiblePointCountAtFullProgressEqualsSeriesSize() {
        listOf(1, 2, 7, 500).forEach { size ->
            assertEquals(size, chartVisiblePointCount(size, 1f), "size=$size")
        }
    }
}
