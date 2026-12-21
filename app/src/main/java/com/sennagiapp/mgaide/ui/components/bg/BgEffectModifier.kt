// Copyright 2026 MGAide
// SPDX-License-Identifier: Apache-2.0
//
// Modified for MGAide: 自研 AM 风格流光的绘制节点 —— 色团位置/半径全部在
// shader 内按时间确定性计算，不再有 logo 取景/预设点漂移参数；保留
// MGAide 的跨实例动画时间续播与帧间隙钳制。

package com.sennagiapp.mgaide.ui.components.bg

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 跨节点实例延续的动画时间：节点重挂载（旋转/布局切换导致组合重建）后
 * 流光从上一进度无缝续播，而不是把图案重置回 t=0 造成硬切。
 */
@Volatile
internal var LastBgEffectAnimTime: Float = 0f

internal fun Modifier.bgEffectDraw(
    painter: BgEffectPainter,
    preset: BgEffectConfig.Config,
    surface: Color,
    playing: Boolean,
    colorStage: () -> Float,
    alpha: () -> Float,
): Modifier = this then BgEffectElement(
    painter = painter,
    preset = preset,
    surface = surface,
    playing = playing,
    colorStage = colorStage,
    alpha = alpha,
)

private data class BgEffectElement(
    val painter: BgEffectPainter,
    val preset: BgEffectConfig.Config,
    val surface: Color,
    val playing: Boolean,
    val colorStage: () -> Float,
    val alpha: () -> Float,
) : ModifierNodeElement<BgEffectNode>() {

    override fun create(): BgEffectNode = BgEffectNode(
        painter = painter,
        preset = preset,
        surface = surface,
        playing = playing,
        colorStage = colorStage,
        alpha = alpha,
    )

    override fun update(node: BgEffectNode) {
        node.update(
            painter = painter,
            preset = preset,
            surface = surface,
            playing = playing,
            colorStage = colorStage,
            alpha = alpha,
        )
    }
}

private class BgEffectNode(
    private var painter: BgEffectPainter,
    private var preset: BgEffectConfig.Config,
    private var surface: Color,
    private var playing: Boolean,
    private var colorStage: () -> Float,
    private var alpha: () -> Float,
) : Modifier.Node(),
    DrawModifierNode {

    private var animationJob: Job? = null
    private var animTime: Float = 0f

    override fun onAttach() {
        if (playing) startAnimation()
    }

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
    }

    fun update(
        painter: BgEffectPainter,
        preset: BgEffectConfig.Config,
        surface: Color,
        playing: Boolean,
        colorStage: () -> Float,
        alpha: () -> Float,
    ) {
        this.painter = painter
        this.preset = preset
        this.surface = surface

        if (this.playing != playing) {
            this.playing = playing
            if (playing) {
                startAnimation()
            } else {
                animationJob?.cancel()
                animationJob = null
            }
        }
        this.colorStage = colorStage
        this.alpha = alpha
        invalidateDraw()
    }

    private fun startAnimation() {
        animationJob?.cancel()
        // 首次启动时从跨实例续播值接续：重挂载（旋转/布局重建）后图案不再重置回起点
        if (animTime <= 0f) animTime = LastBgEffectAnimTime
        animationJob = coroutineScope.launch {
            val minDeltaNanos = 1_000_000_000L / 60L
            var last = withFrameNanos { it }
            while (isActive) {
                val now = withFrameNanos { it }
                if (now - last < minDeltaNanos) continue
                // 按帧累加并把单帧 dt 钳制在 0.1s：熄屏/遮挡/失焦等帧间隙恢复时，
                // 画面保持原位自然续播，不瞬移硬切
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                last = now
                animTime += dt
                LastBgEffectAnimTime = animTime
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawRect(surface)
        val alphaValue = alpha()
        if (alphaValue <= 0f) {
            animationJob?.cancel()
            animationJob = null
        } else {
            if (playing && animationJob == null) startAnimation()
            painter.updateResolution(size.width, size.height)
            painter.updatePresetIfNeeded(preset)
            painter.updateColors(preset, colorStage())
            painter.updateAnimTime(animTime)
            drawRect(painter.brush, alpha = alphaValue)
        }
        drawContent()
    }
}
