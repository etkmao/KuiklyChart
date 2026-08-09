package com.kuikly.kuiklychart

import com.kuikly.kuiklychart.base.BridgeModule
import com.tencent.kuiklybase.chart.config.StockPriceDisplayMode
import com.tencent.kuiklybase.chart.config.StockAuxiliaryIndicator
import com.tencent.kuiklybase.chart.config.StockMainIndicator
import com.tencent.kuiklybase.chart.config.ChartViewportCommand
import com.tencent.kuiklybase.chart.config.ChartViewportRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DemoLayoutTest {
    @Test
    fun stockDemoSpec_isTheSingleProductionSourceForLayoutDefaults() {
        val spec = stockDemoSpec()
        assertEquals(
            listOf("K 线图", "OHLC图", "面积图", "折线图", "Renko图", "Kagi图", "点数图"),
            spec.cardTitles,
        )
        assertEquals(StockCompositeState(), spec.initialCompositeState)
        assertEquals(520f, spec.compositeCardHeight)
    }

    @Test
    fun landscapeBridge_usesHostOwnedOutboundMethod() {
        assertEquals("requestLandscape", BridgeModule.REQUEST_LANDSCAPE)
    }

    @Test
    fun responsiveChartHeight_usesWidthBasedRatioOnTallScreens() {
        assertEquals(324f, responsiveChartHeight(360f, 780f, 24f))
    }

    @Test
    fun responsiveChartHeight_isCappedByAvailableHeightOnShortScreens() {
        assertEquals(220f, responsiveChartHeight(720f, 300f, 24f))
    }

    @Test
    fun stockPeriods_exposeRequiredTabsModesAndPeriodSpecificData() {
        val controls = stockPrimaryPeriodControls()
        assertEquals(listOf("分时", "五日", "日K", "周K", "月K", "更多"), controls.map { it.label })
        assertEquals(
            listOf(StockPeriod.TIME, StockPeriod.FIVE_DAY, StockPeriod.DAY, StockPeriod.WEEK, StockPeriod.MONTH, null),
            controls.map { it.period },
        )
        assertEquals(listOf(false, false, false, false, false, true), controls.map { it.opensMoreMenu })
        assertEquals(listOf(false, false, false, false, false, true), controls.map { it.showsDropdownIcon })
        assertEquals(true, stockPeriodControlSelected(StockPeriod.DAY, controls[2]))
        assertEquals(false, stockPeriodControlSelected(StockPeriod.DAY, controls.last()))
        assertEquals(true, stockPeriodControlSelected(StockPeriod.YEAR, controls.last()))
        assertEquals(
            listOf("1分", "5分", "15分", "30分", "60分", "120分", "季K", "年K"),
            stockMorePeriods().map { it.label },
        )
        assertEquals(StockPriceDisplayMode.LINE, stockPriceDisplayMode(StockPeriod.TIME))
        assertEquals(StockPriceDisplayMode.LINE, stockPriceDisplayMode(StockPeriod.FIVE_DAY))
        assertEquals(StockPriceDisplayMode.CANDLE, stockPriceDisplayMode(StockPeriod.DAY))
        assertEquals("09:30", DemoSampleData.stockSeries(StockPeriod.TIME).first().label)
        assertEquals("周一 09:30", DemoSampleData.stockSeries(StockPeriod.FIVE_DAY).first().label)
    }

    @Test
    fun stockCardConfigs_keepCompositeFullyVisible() {
        assertEquals(520f, stockCompositeCardHeight())
        val composite = compositeStockChartDemoConfig(StockPeriod.DAY, StockCompositeState())
        assertEquals("", composite.title)
        assertEquals(StockPriceDisplayMode.CANDLE, composite.priceDisplayMode)
        assertEquals(StockMainIndicator.MA, composite.mainIndicator)
        assertEquals(true, composite.firstPaneVisible)
        assertEquals(StockAuxiliaryIndicator.VOLUME, composite.firstPaneIndicator)
        assertEquals(true, composite.secondPaneVisible)
        assertEquals(StockAuxiliaryIndicator.MACD, composite.secondPaneIndicator)
        assertEquals(false, composite.lowerVolumeVisible)
    }

    @Test
    fun compositeIndicatorMenus_matchWhitelistsAndDefaults() {
        assertEquals(listOf("裸K", "MA", "BOLL", "EXPMA", "BBI", "ENE"), stockMainIndicatorOptions().map { it.label })
        assertEquals(listOf("成交量", "MACD", "成交额"), stockFirstPaneIndicatorOptions().map { it.label })
        assertEquals(listOf("MACD", "KDJ", "RSI", "WR", "BBD"), stockSecondPaneIndicatorOptions().map { it.label })
        val defaults = stockDemoSpec().initialCompositeState
        assertEquals(StockMainIndicator.MA, defaults.mainIndicator)
        assertEquals(StockAuxiliaryIndicator.VOLUME, defaults.firstPaneIndicator)
        assertEquals(StockAuxiliaryIndicator.MACD, defaults.secondPaneIndicator)
    }

    @Test
    fun stockMenus_areSingleVerticalColumnsInExactOrder() {
        assertEquals(
            listOf(listOf("1分", "5分", "15分", "30分", "60分", "120分", "季K", "年K")),
            stockMorePeriodMenuColumns().map { column -> column.map { it.label } },
        )
        assertEquals(1, stockMainIndicatorMenuColumns().size)
        assertEquals(1, stockFirstPaneIndicatorMenuColumns().size)
        assertEquals(1, stockSecondPaneIndicatorMenuColumns().size)
    }

    @Test
    fun periodSelection_resetsViewportOnlyWhenPeriodActuallyChanges() {
        val state = StockCompositeState(
            mainIndicator = StockMainIndicator.BOLL,
            firstPaneIndicator = StockAuxiliaryIndicator.AMOUNT,
            secondPaneIndicator = StockAuxiliaryIndicator.RSI,
            panesCollapsed = true,
            viewportRequest = ChartViewportRequest(9, ChartViewportCommand.PAN_LEFT),
        )

        val changed = reduceStockPeriodSelection(StockPeriod.DAY, state, StockPeriod.WEEK)
        assertEquals(StockPeriod.WEEK, changed.period)
        assertEquals(ChartViewportRequest(10, ChartViewportCommand.RESET), changed.state.viewportRequest)
        assertEquals(state.copy(viewportRequest = changed.state.viewportRequest), changed.state)
        assertTrue(changed.changed)

        val same = reduceStockPeriodSelection(changed.period, changed.state, StockPeriod.WEEK)
        assertEquals(changed.period, same.period)
        assertEquals(changed.state, same.state)
        assertEquals(false, same.changed)
    }

}
