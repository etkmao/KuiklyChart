package com.tencent.kuiklybase.chart.core.polar

import com.tencent.kuikly.core.base.ComposeEvent
import com.tencent.kuikly.core.base.ComposeView
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.base.ViewContainer
import com.tencent.kuikly.core.base.event.layoutFrameDidChange
import com.tencent.kuikly.core.directives.vif
import com.tencent.kuikly.core.layout.FlexDirection
import com.tencent.kuikly.core.reactive.ReactiveObserver
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.timer.clearTimeout
import com.tencent.kuikly.core.timer.setTimeout
import com.tencent.kuikly.core.views.Canvas
import com.tencent.kuikly.core.views.ContextApi
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import com.tencent.kuiklybase.chart.config.PolarChartAttr
import com.tencent.kuiklybase.chart.core.animation.ChartAnimationMode
import com.tencent.kuiklybase.chart.core.animation.ChartAnimator
import com.tencent.kuiklybase.chart.core.animation.chartAlphaWithProgress
import com.tencent.kuiklybase.chart.core.toChartColor

/**
 * 极坐标图壳：标题 / Canvas 点击 / 图例 / 可选叠加层。
 * 饼图与雷达图共用，子类只负责绘制、命中与图例内容。
 */
abstract class PolarChartChromeView<A : PolarChartAttr, E : ComposeEvent> :
    ComposeView<A, E>() {

    protected var canvasWidth by observable(0f)
    protected var canvasHeight by observable(0f)
    protected var canvasOffsetX by observable(0f)
    protected var canvasOffsetY by observable(0f)

    private var animateFraction by observable(0f)
    private var hasPlayedEntrance = false
    private var animationRequest = 0
    private var animationDisposed = false
    private val animator by lazy {
        ChartAnimator(
            schedule = { delayMs, block -> this.setTimeout(delayMs) { block() } },
            cancel = { ref -> this.clearTimeout(ref) },
            onProgress = { animateFraction = it },
        )
    }

    /** 当前帧绘制应使用的动画进度；未开启动画时恒为 1。 */
    protected fun animationProgress(): Float = attr.animation.resolvedProgress(animateFraction)

    /** 当前动画模式；默认 NONE。 */
    protected val animationMode: ChartAnimationMode get() = attr.animation.mode

    /**
     * FADE 模式下使用的整体不透明度；非 FADE 模式或未开启动画时恒为 1。
     * 与 [animationProgress] 互斥使用：FADE 不再缩放几何，只降低透明。
     */
    protected fun animationAlpha(): Float {
        if (!attr.animation.shouldAnimate()) return 1f
        if (attr.animation.mode != ChartAnimationMode.FADE) return 1f
        return chartAlphaWithProgress(animateFraction)
    }

    /** 从 0 重新播放动画；配置未启用时直接落位。 */
    protected fun replayAnimation() {
        val request = ++animationRequest
        ReactiveObserver.addLazyTaskUtilEndCollectDependency {
            if (animationDisposed || request != animationRequest) return@addLazyTaskUtilEndCollectDependency
            if (!attr.animation.shouldAnimate()) animator.finish()
            else animator.start(attr.animation.durationMs, attr.animation.easing)
        }
    }

    /** 打断进行中的动画，保留当前帧状态。 */
    protected fun cancelAnimation() {
        animator.cancel()
    }

    /**
     * 数据变化时按配置重播动画。
     * 子类在检测到数据快照变化后调用；`animateDataChange` 关闭时无副作用。
     */
    protected fun notifyDataChangedForAnimation() {
        if (!attr.animation.enabled || !attr.animation.animateDataChange) return
        replayAnimation()
    }

    /** 首次拿到有效画布尺寸时播放入场动画。 */
    private fun playEntranceAnimationIfNeeded() {
        if (hasPlayedEntrance) return
        hasPlayedEntrance = true
        replayAnimation()
    }

    override fun viewWillUnload() {
        animationDisposed = true
        animationRequest += 1
        animator.dispose()
        super.viewWillUnload()
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            View {
                attr {
                    flex(1f)
                    flexDirection(FlexDirection.COLUMN)
                    backgroundColor(ctx.attr.theme.backgroundColor.toChartColor())
                }
                vif({ ctx.attr.title.isNotEmpty() }) {
                    Text {
                        attr {
                            text(ctx.attr.title)
                            fontSize(16f)
                            fontWeightSemiBold()
                            color(ctx.attr.theme.textColor.toChartColor())
                            marginBottom(8f)
                            marginLeft(12f)
                        }
                    }
                }
                View {
                    attr { flex(1f) }
                    event {
                        layoutFrameDidChange { frame ->
                            ctx.canvasOffsetX = frame.x
                            ctx.canvasOffsetY = frame.y
                            if (frame.width > 0f) ctx.canvasWidth = frame.width
                            if (frame.height > 0f) ctx.canvasHeight = frame.height
                        }
                        click { params ->
                            if (!ctx.attr.interaction.enableTap) return@click
                            ctx.onCanvasClick(params.x, params.y)
                        }
                    }
                    Canvas({ attr { flex(1f) } }) { context, width, height ->
                        ctx.canvasWidth = width
                        ctx.canvasHeight = height
                        if (width > 0f && height > 0f) ctx.playEntranceAnimationIfNeeded()
                        ctx.drawPolar(context, width, height)
                    }
                }
                ctx.renderLegend(this)
                ctx.renderOverlay(this)
            }
        }
    }

    protected abstract fun drawPolar(context: ContextApi, width: Float, height: Float)

    protected abstract fun onCanvasClick(x: Float, y: Float)

    protected open fun renderLegend(parent: ViewContainer<*, *>) {}

    protected open fun renderOverlay(parent: ViewContainer<*, *>) {}
}
