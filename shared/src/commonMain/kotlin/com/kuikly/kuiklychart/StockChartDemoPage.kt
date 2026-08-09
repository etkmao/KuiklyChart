package com.kuikly.kuiklychart

import com.kuikly.kuiklychart.base.BasePager
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Color
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.directives.vbind
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.layout.FlexDirection
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.reactive.handler.observableList
import com.tencent.kuikly.core.views.Scroller
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.tencent.kuiklybase.chart.advanced.KagiChart
import com.tencent.kuiklybase.chart.advanced.OhlcChart
import com.tencent.kuiklybase.chart.advanced.PointFigureChart
import com.tencent.kuiklybase.chart.advanced.PointFigureColumn
import com.tencent.kuiklybase.chart.advanced.RenkoChart
import com.tencent.kuiklybase.chart.advanced.StockAreaChart
import com.tencent.kuiklybase.chart.advanced.StockLineChart
import com.tencent.kuiklybase.chart.model.ChartDataPoint
import com.tencent.kuiklybase.chart.model.OhlcPoint
import com.tencent.kuiklybase.chart.config.StockPriceDisplayMode
import com.tencent.kuiklybase.chart.config.StockAuxiliaryIndicator
import com.tencent.kuiklybase.chart.config.StockMainIndicator
import com.tencent.kuiklybase.chart.config.ChartViewportCommand
import com.tencent.kuiklybase.chart.config.ChartViewportRequest
import com.tencent.kuiklybase.chart.core.cartesian.PlotRect
import com.tencent.kuiklybase.chart.stock.StockChart

internal enum class StockPeriod(val label: String, val lineMode: Boolean = false) {
    TIME("分时", true),
    FIVE_DAY("五日", true),
    MIN_1("1分"),
    MIN_5("5分"),
    MIN_15("15分"),
    MIN_30("30分"),
    MIN_60("60分"),
    MIN_120("120分"),
    DAY("日K"),
    WEEK("周K"),
    MONTH("月K"),
    QUARTER("季K"),
    YEAR("年K"),
}

internal fun stockPrimaryPeriods(): List<StockPeriod> =
    listOf(StockPeriod.TIME, StockPeriod.FIVE_DAY, StockPeriod.DAY, StockPeriod.WEEK, StockPeriod.MONTH)

internal data class StockPeriodControl(
    val label: String,
    val period: StockPeriod?,
    val opensMoreMenu: Boolean,
    val showsDropdownIcon: Boolean = opensMoreMenu,
)

internal fun stockPrimaryPeriodControls(): List<StockPeriodControl> =
    stockPrimaryPeriods().map { StockPeriodControl(it.label, it, opensMoreMenu = false) } +
        StockPeriodControl("更多", period = null, opensMoreMenu = true)

internal fun stockPeriodControlSelected(selectedPeriod: StockPeriod, control: StockPeriodControl): Boolean =
    control.period?.let { selectedPeriod == it } ?: (selectedPeriod in stockMorePeriods())

internal fun stockPriceDisplayMode(period: StockPeriod): StockPriceDisplayMode =
    if (period.lineMode) StockPriceDisplayMode.LINE else StockPriceDisplayMode.CANDLE

internal fun stockMorePeriods(): List<StockPeriod> = listOf(
    StockPeriod.MIN_1,
    StockPeriod.MIN_5,
    StockPeriod.MIN_15,
    StockPeriod.MIN_30,
    StockPeriod.MIN_60,
    StockPeriod.MIN_120,
    StockPeriod.QUARTER,
    StockPeriod.YEAR,
)

internal fun stockMorePeriodMenuColumns(): List<List<StockPeriod>> = listOf(stockMorePeriods())

internal data class StockMenuOption<T>(val label: String, val value: T)

internal fun stockMainIndicatorOptions(): List<StockMenuOption<StockMainIndicator>> = listOf(
    StockMenuOption("裸K", StockMainIndicator.BARE_K),
    StockMenuOption("MA", StockMainIndicator.MA),
    StockMenuOption("BOLL", StockMainIndicator.BOLL),
    StockMenuOption("EXPMA", StockMainIndicator.EXPMA),
    StockMenuOption("BBI", StockMainIndicator.BBI),
    StockMenuOption("ENE", StockMainIndicator.ENE),
)

internal fun stockFirstPaneIndicatorOptions(): List<StockMenuOption<StockAuxiliaryIndicator>> = listOf(
    StockMenuOption("成交量", StockAuxiliaryIndicator.VOLUME),
    StockMenuOption("MACD", StockAuxiliaryIndicator.MACD),
    StockMenuOption("成交额", StockAuxiliaryIndicator.AMOUNT),
)

internal fun stockSecondPaneIndicatorOptions(): List<StockMenuOption<StockAuxiliaryIndicator>> = listOf(
    StockMenuOption("MACD", StockAuxiliaryIndicator.MACD),
    StockMenuOption("KDJ", StockAuxiliaryIndicator.KDJ),
    StockMenuOption("RSI", StockAuxiliaryIndicator.RSI),
    StockMenuOption("WR", StockAuxiliaryIndicator.WR),
    StockMenuOption("BBD", StockAuxiliaryIndicator.BBD),
)

internal fun stockMainIndicatorMenuColumns() = listOf(stockMainIndicatorOptions())
internal fun stockFirstPaneIndicatorMenuColumns() = listOf(stockFirstPaneIndicatorOptions())
internal fun stockSecondPaneIndicatorMenuColumns() = listOf(stockSecondPaneIndicatorOptions())

internal data class StockCompositeState(
    val mainIndicator: StockMainIndicator = StockMainIndicator.MA,
    val firstPaneIndicator: StockAuxiliaryIndicator = StockAuxiliaryIndicator.VOLUME,
    val secondPaneIndicator: StockAuxiliaryIndicator = StockAuxiliaryIndicator.MACD,
    val panesCollapsed: Boolean = false,
    val viewportRequest: ChartViewportRequest = ChartViewportRequest(),
)

internal data class StockDemoSpec(
    val cardTitles: List<String>,
    val initialCompositeState: StockCompositeState,
    val compositeCardHeight: Float,
)

internal fun stockDemoSpec(): StockDemoSpec = StockDemoSpec(
    cardTitles = listOf(
        "K 线图",
        "OHLC图",
        "面积图",
        "折线图",
        "Renko图",
        "Kagi图",
        "点数图",
    ),
    initialCompositeState = StockCompositeState(),
    compositeCardHeight = stockCompositeCardHeight(),
)

internal data class StockPeriodSelectionResult(
    val period: StockPeriod,
    val state: StockCompositeState,
    val changed: Boolean,
)

internal fun reduceStockPeriodSelection(
    currentPeriod: StockPeriod,
    state: StockCompositeState,
    selectedPeriod: StockPeriod,
): StockPeriodSelectionResult {
    if (selectedPeriod == currentPeriod) return StockPeriodSelectionResult(currentPeriod, state, false)
    return StockPeriodSelectionResult(
        period = selectedPeriod,
        state = state.copy(
            viewportRequest = ChartViewportRequest(
                sequence = state.viewportRequest.sequence + 1,
                command = ChartViewportCommand.RESET,
            ),
        ),
        changed = true,
    )
}

internal data class StockChartDemoConfig(
    val title: String,
    val priceDisplayMode: StockPriceDisplayMode,
    val mainIndicator: StockMainIndicator,
    val firstPaneVisible: Boolean,
    val firstPaneIndicator: StockAuxiliaryIndicator,
    val secondPaneVisible: Boolean,
    val secondPaneIndicator: StockAuxiliaryIndicator,
    val panesCollapsed: Boolean,
    val viewportRequest: ChartViewportRequest?,
    val lowerVolumeVisible: Boolean,
)

internal fun compositeStockChartDemoConfig(
    period: StockPeriod,
    state: StockCompositeState,
): StockChartDemoConfig = StockChartDemoConfig(
    title = "",
    priceDisplayMode = stockPriceDisplayMode(period),
    mainIndicator = state.mainIndicator,
    firstPaneVisible = true,
    firstPaneIndicator = state.firstPaneIndicator,
    secondPaneVisible = true,
    secondPaneIndicator = state.secondPaneIndicator,
    panesCollapsed = state.panesCollapsed,
    viewportRequest = state.viewportRequest,
    lowerVolumeVisible = false,
)

// ============== 样式常量 ==============

// 颜色
internal val COLOR_PRIMARY = Color(0xFF1677FF)
internal val COLOR_SECONDARY = Color(0xFF8C8C8C)
internal val COLOR_TEXT_SECONDARY = Color(0xFF595959)
internal val COLOR_BG_LIGHT = Color(0xFFF5F5F5)
internal val COLOR_BG_CARD = Color.WHITE
internal val COLOR_MENU_SELECTED_BG = Color(0x1A1677FF)

// 字号
internal const val FONT_SIZE_PERIOD_TAB = 12f
internal const val FONT_SIZE_INDICATOR_BTN = 10f
internal const val FONT_SIZE_MENU_ITEM = 11f

// 尺寸
internal const val INDICATOR_BTN_WIDTH = 76f
internal const val INDICATOR_BTN_HEIGHT = 18f
internal const val PERIOD_TAB_HEIGHT = 34f
internal const val MENU_WIDTH = 82f
internal const val DROPDOWN_ICON_MARGIN = 2f
internal const val DROPDOWN_ICON_SIZE = 9f
internal const val SELECTED_UNDERLINE_MARGIN = 8f
internal const val SELECTED_UNDERLINE_HEIGHT = 2f

// ============== UI 组件构建函数 ==============

private fun <T> stockIndicatorButton(
    currentValue: () -> T,
    options: List<StockMenuOption<T>>,
    onToggle: () -> Unit,
): ViewBuilder = {
    View {
        attr {
            width(INDICATOR_BTN_WIDTH)
            height(INDICATOR_BTN_HEIGHT)
            positionAbsolute()
            left(0f)
            top(0f)
            zIndex(40)
        }
        View {
            attr {
                width(INDICATOR_BTN_WIDTH)
                height(INDICATOR_BTN_HEIGHT)
                flexDirectionRow()
                alignItemsCenter()
                paddingLeft(4f)
                borderRadius(4f)
                backgroundColor(COLOR_BG_LIGHT)
            }
            event { click { onToggle() } }
            // 用 vif 渲染当前选中的标签，避免 attr 块在嵌套内容中不重新求值
            // 导致 observable 变化时按钮文案不更新。
            options.forEach { option ->
                vif({ currentValue() == option.value }) {
                    Text {
                        attr {
                            text("${option.label} ▾")
                            fontSize(FONT_SIZE_INDICATOR_BTN)
                            color(COLOR_TEXT_SECONDARY)
                        }
                    }
                }
            }
        }
    }
}

/** 弹出菜单总高：选项行高 27f × 数量 + 上下 padding 各 5f。 */
private fun stockIndicatorPopupMenuHeight(optionCount: Int): Float = optionCount * 27f + 10f

/**
 * 指标下拉菜单。必须挂在图表外部的卡片层级：插槽容器只有头部行高，
 * 超出边界的子视图接收不到触摸，菜单会点不中并穿透触发下方图表。
 * 菜单统一自锚点头部下方向下展开；最下方副图菜单所需的额外空间
 * 由卡片底部预留（见 secondPaneMenuOverflow），保证菜单完整可见、可点。
 */
private fun <T> ViewContainer<*, *>.stockIndicatorPopupMenu(
    currentValue: () -> T,
    options: List<StockMenuOption<T>>,
    anchorRect: PlotRect?,
    anchorTopOffset: Float,
    onSelect: (T) -> Unit,
) {
    if (anchorRect == null) return
    View {
        attr {
            positionAbsolute()
            left(anchorRect.left)
            top(anchorTopOffset + anchorRect.bottom)
            width(MENU_WIDTH)
            padding(5f)
            zIndex(50)
            flexDirectionColumn()
            borderRadius(7f)
            backgroundColor(COLOR_BG_CARD)
        }
        options.forEach { option ->
            View {
                attr {
                    height(27f)
                    allCenter()
                    backgroundColor(
                        if (currentValue() == option.value) COLOR_MENU_SELECTED_BG
                        else Color.TRANSPARENT,
                    )
                    borderRadius(5f)
                }
                event { click { onSelect(option.value) } }
                Text {
                    attr {
                        text(option.label)
                        fontSize(FONT_SIZE_MENU_ITEM)
                        color(
                            if (currentValue() == option.value) COLOR_PRIMARY
                            else COLOR_TEXT_SECONDARY,
                        )
                    }
                }
            }
        }
    }
}

private enum class StockMenu { MORE_PERIOD, MAIN, FIRST, SECOND }

/** 组合卡片顶部周期 Tab 行高；卡片层级弹出菜单以此为纵向锚点偏移。 */
private const val STOCK_PERIOD_TAB_HEIGHT = 36f

/**
 * 组合卡片内图表的固定高度。卡片可为容纳弹出菜单向下延伸，
 * 但图表高度必须保持恒定，否则副图锚点随图表下移、溢出量不变，且会产生布局回环。
 */
private fun stockCompositeChartHeight(): Float =
    stockCompositeCardHeight() - STOCK_PERIOD_TAB_HEIGHT - DEMO_CARD_PADDING * 2f

/** 股票图变体画廊：可交互 K 线与多种高级图表示例。 */
@Page("stock_chart_demo", supportInLocal = true)
internal class StockChartDemoPage : BasePager() {
    private val demoSpec = stockDemoSpec()
    private var candles by observableList<OhlcPoint>()
    private var stockPoints by observableList<ChartDataPoint>()
    private var renko by observableList<ChartDataPoint>()
    private var kagi by observableList<ChartDataPoint>()
    private var pointFigure by observableList<PointFigureColumn>()
    private var selectedPeriod by observable(StockPeriod.DAY)
    private var compositeState by observable(demoSpec.initialCompositeState)
    private var openMenu by observable<StockMenu?>(null)
    private var mainHeaderRect by observable<PlotRect?>(null)
    private var firstPaneHeaderRect by observable<PlotRect?>(null)
    private var secondPaneHeaderRect by observable<PlotRect?>(null)

    override fun created() {
        super.created()
        candles.addAll(DemoSampleData.stockSeries(selectedPeriod))
        stockPoints.addAll(AdvancedDemoData.stockPoints())
        renko.addAll(AdvancedDemoData.renko())
        kagi.addAll(AdvancedDemoData.kagi())
        pointFigure.addAll(AdvancedDemoData.pointFigure())
    }

    private fun selectPeriod(period: StockPeriod) {
        val result = reduceStockPeriodSelection(selectedPeriod, compositeState, period)
        selectedPeriod = result.period
        compositeState = result.state
        openMenu = null
        if (!result.changed) return
        candles.clear()
        candles.addAll(DemoSampleData.stockSeries(period))
    }

    private fun toggleMenu(menu: StockMenu) {
        openMenu = if (openMenu == menu) null else menu
    }

    /**
     * 第二副图菜单向下展开超出卡片内容区的高度，作为卡片底部预留空间。
     * 副图隐藏（含手势收起）时无需预留；图表高度固定，该值不会引起布局回环。
     */
    private fun secondPaneMenuOverflow(): Float {
        val config = compositeStockChartDemoConfig(selectedPeriod, compositeState)
        if (!config.secondPaneVisible || config.panesCollapsed) return 0f
        val rect = secondPaneHeaderRect ?: return 0f
        val menuBottom = STOCK_PERIOD_TAB_HEIGHT + rect.bottom +
            stockIndicatorPopupMenuHeight(stockSecondPaneIndicatorMenuColumns().single().size)
        val contentBottom = stockCompositeCardHeight() - DEMO_CARD_PADDING * 2f
        return maxOf(0f, menuBottom - contentBottom)
    }

    override fun body(): ViewBuilder {
        val page = this
        return chartDemoShell(page, "StockChart") {
            Scroller {
                attr {
                    flex(1f)
                    flexDirection(FlexDirection.COLUMN)
                    showScrollerIndicator(false)
                    paddingBottom(28f)
                }
                stockDemoVariantSection(
                    1,
                    page.demoSpec.cardTitles[0],
                    "多周期 · 主图指标 · 双辅助指标",
                    page.demoSpec.compositeCardHeight,
                    extraHeight = { page.secondPaneMenuOverflow() },
                ) {
                    View {
                        attr {
                            flex(1f)
                            backgroundColor(Color.WHITE)
                        }
                        View {
                            attr {
                                height(STOCK_PERIOD_TAB_HEIGHT)
                                flexDirectionRow()
                                alignItemsCenter()
                            }
                            stockPrimaryPeriodControls().forEach { control ->
                                View {
                                    attr {
                                        flex(1f)
                                        height(PERIOD_TAB_HEIGHT)
                                        allCenter()
                                        flexDirectionRow()
                                    }
                                    event {
                                        click {
                                            if (control.opensMoreMenu) {
                                                page.toggleMenu(StockMenu.MORE_PERIOD)
                                            } else {
                                                control.period?.let(page::selectPeriod)
                                            }
                                        }
                                    }
                                    // 用 vbind 绑定选中状态，官方指令会在值变化时自动重建闭包
                                    vbind({ stockPeriodControlSelected(page.selectedPeriod, control) to control.opensMoreMenu }) {
                                        when {
                                            stockPeriodControlSelected(page.selectedPeriod, control) && !control.opensMoreMenu -> {
                                                // 普通 tab 高亮态
                                                Text {
                                                    attr {
                                                        text(control.label)
                                                        fontSize(FONT_SIZE_PERIOD_TAB)
                                                        color(COLOR_PRIMARY)
                                                    }
                                                }
                                            }
                                            control.opensMoreMenu && page.selectedPeriod in stockMorePeriods() -> {
                                                // "更多"tab 选中更多周期时
                                                Text {
                                                    attr {
                                                        text(page.selectedPeriod.label)
                                                        fontSize(FONT_SIZE_PERIOD_TAB)
                                                        color(COLOR_PRIMARY)
                                                    }
                                                }
                                            }
                                            else -> {
                                                // 普通 tab 非高亮态 或 "更多"tab 未选中
                                                Text {
                                                    attr {
                                                        text(control.label)
                                                        fontSize(FONT_SIZE_PERIOD_TAB)
                                                        color(COLOR_SECONDARY)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (control.showsDropdownIcon) {
                                        Text {
                                            attr {
                                                text("▾")
                                                fontSize(DROPDOWN_ICON_SIZE)
                                                marginLeft(DROPDOWN_ICON_MARGIN)
                                                color(if (page.selectedPeriod in stockMorePeriods()) COLOR_PRIMARY else COLOR_SECONDARY)
                                            }
                                        }
                                    }
                                    // 下划线：仅普通 tab 显示（"更多"tab 用箭头颜色区分状态）
                                    vif({ stockPeriodControlSelected(page.selectedPeriod, control) && !control.opensMoreMenu }) {
                                        View {
                                            attr {
                                                positionAbsolute()
                                                bottom(0f)
                                                left(SELECTED_UNDERLINE_MARGIN)
                                                right(SELECTED_UNDERLINE_MARGIN)
                                                height(SELECTED_UNDERLINE_HEIGHT)
                                                backgroundColor(COLOR_PRIMARY)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        StockChart({ page.candles }) {
                            attr {
                                val config = compositeStockChartDemoConfig(page.selectedPeriod, page.compositeState)
                                height(stockCompositeChartHeight())
                                title = config.title
                                priceDisplayMode = config.priceDisplayMode
                                mainIndicator = config.mainIndicator
                                firstPane.show = config.firstPaneVisible
                                firstPane.indicator = config.firstPaneIndicator
                                secondPane.show = config.secondPaneVisible
                                secondPane.indicator = config.secondPaneIndicator
                                panesCollapsed = config.panesCollapsed
                                viewportRequest = config.viewportRequest ?: ChartViewportRequest()
                                volumePanel.show = config.lowerVolumeVisible
                            }
                            onHeaderSlotsChange = { main, first, second ->
                                page.mainHeaderRect = main
                                page.firstPaneHeaderRect = first
                                page.secondPaneHeaderRect = second
                            }
                            mainHeader(
                                stockIndicatorButton(
                                    currentValue = { page.compositeState.mainIndicator },
                                    onToggle = { page.toggleMenu(StockMenu.MAIN) },
                                    options = stockMainIndicatorMenuColumns().single(),
                                ),
                            )
                            firstPaneHeader(
                                stockIndicatorButton(
                                    currentValue = { page.compositeState.firstPaneIndicator },
                                    onToggle = { page.toggleMenu(StockMenu.FIRST) },
                                    options = stockFirstPaneIndicatorMenuColumns().single(),
                                ),
                            )
                            secondPaneHeader(
                                stockIndicatorButton(
                                    currentValue = { page.compositeState.secondPaneIndicator },
                                    onToggle = { page.toggleMenu(StockMenu.SECOND) },
                                    options = stockSecondPaneIndicatorMenuColumns().single(),
                                ),
                            )
                        }

                        vif({ page.openMenu == StockMenu.MAIN }) {
                            stockIndicatorPopupMenu(
                                currentValue = { page.compositeState.mainIndicator },
                                options = stockMainIndicatorMenuColumns().single(),
                                anchorRect = page.mainHeaderRect,
                                anchorTopOffset = STOCK_PERIOD_TAB_HEIGHT,
                                onSelect = { indicator ->
                                    page.compositeState = page.compositeState.copy(mainIndicator = indicator)
                                    page.openMenu = null
                                },
                            )
                        }

                        vif({ page.openMenu == StockMenu.FIRST }) {
                            stockIndicatorPopupMenu(
                                currentValue = { page.compositeState.firstPaneIndicator },
                                options = stockFirstPaneIndicatorMenuColumns().single(),
                                anchorRect = page.firstPaneHeaderRect,
                                anchorTopOffset = STOCK_PERIOD_TAB_HEIGHT,
                                onSelect = { indicator ->
                                    page.compositeState = page.compositeState.copy(firstPaneIndicator = indicator)
                                    page.openMenu = null
                                },
                            )
                        }

                        vif({ page.openMenu == StockMenu.SECOND }) {
                            stockIndicatorPopupMenu(
                                currentValue = { page.compositeState.secondPaneIndicator },
                                options = stockSecondPaneIndicatorMenuColumns().single(),
                                anchorRect = page.secondPaneHeaderRect,
                                anchorTopOffset = STOCK_PERIOD_TAB_HEIGHT,
                                onSelect = { indicator ->
                                    page.compositeState = page.compositeState.copy(secondPaneIndicator = indicator)
                                    page.openMenu = null
                                },
                            )
                        }

                        vif({ page.openMenu == StockMenu.MORE_PERIOD }) {
                            View {
                                attr {
                                    positionAbsolute()
                                    top(34f)
                                    right(0f)
                                    width(MENU_WIDTH)
                                    padding(8f)
                                    zIndex(30)
                                    flexDirectionColumn()
                                    borderRadius(8f)
                                    backgroundColor(COLOR_BG_CARD)
                                }
                                stockMorePeriodMenuColumns().single().forEach { period ->
                                    View {
                                        attr {
                                            height(30f)
                                            allCenter()
                                            borderRadius(5f)
                                            backgroundColor(if (page.selectedPeriod == period) COLOR_MENU_SELECTED_BG else Color.TRANSPARENT)
                                        }
                                        event { click { page.selectPeriod(period) } }
                                        Text {
                                            attr {
                                                text(period.label)
                                                fontSize(FONT_SIZE_PERIOD_TAB)
                                                color(if (page.selectedPeriod == period) COLOR_PRIMARY else COLOR_TEXT_SECONDARY)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                stockDemoVariantSection(2, page.demoSpec.cardTitles[1], "左短线表示开盘，右短线表示收盘，适合分析日内价格分布") {
                    OhlcChart({ page.candles }) {
                        attr {
                            flex(1f)
                        }
                    }
                }

                stockDemoVariantSection(3, page.demoSpec.cardTitles[2], "收盘价趋势与渐变面积填充") {
                    StockAreaChart({ page.stockPoints }) {
                        attr {
                            flex(1f)
                        }
                    }
                }

                stockDemoVariantSection(4, page.demoSpec.cardTitles[3], "轻量展示连续收盘价走势") {
                    StockLineChart({ page.stockPoints }) {
                        attr {
                            flex(1f)
                        }
                    }
                }

                stockDemoVariantSection(5, page.demoSpec.cardTitles[4], "忽略时间间隔，以固定价格变化生成砖块，适合判断趋势持续性") {
                    RenkoChart({ page.renko }) {
                        attr {
                            flex(1f)
                        }
                    }
                }

                stockDemoVariantSection(6, page.demoSpec.cardTitles[5], "通过转折与线宽变化表达趋势反转，适合判断买卖信号") {
                    KagiChart({ page.kagi }) {
                        attr {
                            flex(1f)
                        }
                    }
                }

                stockDemoVariantSection(7, page.demoSpec.cardTitles[6], "使用 X / O 列过滤小幅价格波动，适合判断支撑阻力与趋势") {
                    PointFigureChart({ page.pointFigure }) {
                        attr {
                            flex(1f)
                        }
                    }
                }
            }
        }
    }
}
