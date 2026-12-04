package com.kuikly.kuiklychart

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.reactive.handler.observableList
import com.kuikly.kuiklychart.base.BasePager
import com.tencent.kuiklybase.chart.core.animation.ChartAnimationMode
import com.tencent.kuiklybase.chart.core.animation.ChartEasing
import com.tencent.kuiklybase.chart.radar.RadarChart

@Page("radar_chart_demo", supportInLocal = true)
internal class RadarChartDemoPage : BasePager() {
    private var radarSeries by observableList<com.tencent.kuiklybase.chart.model.RadarSeries>()

    override fun created() {
        super.created()
        radarSeries.addAll(DemoSampleData.radarSeries())
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return chartDemoBody(ctx, "RadarChart") {
            RadarChart({ ctx.radarSeries }) {
                attr {
                    flex(1f)
                    title = "能力评估（点选高亮 + Tooltip）"
                    legend {
                        show = true
                        interactive = true
                    }
                    dimensions {
                        dimension("销售", 100f)
                        dimension("管理", 100f)
                        dimension("技术", 100f)
                        dimension("客服", 100f)
                        dimension("研发", 100f)
                        dimension("市场", 100f)
                    }
                    interaction { enableTap = true }
                    animation { enableRadarGrowDemoAnimation() }
                }
            }
        }
    }
}

/** 雷达图 demo：多边形顶点从圆心沿各轴向外生长，网格与坐标轴保持静态。 */
private fun com.tencent.kuiklybase.chart.core.animation.ChartAnimationConfig.enableRadarGrowDemoAnimation() {
    mode = ChartAnimationMode.RADAR_GROW
    durationMs = 800
    easing = ChartEasing.EASE_OUT
    animateDataChange = true
}
