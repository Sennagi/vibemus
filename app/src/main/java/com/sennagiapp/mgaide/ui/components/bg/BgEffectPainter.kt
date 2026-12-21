// Copyright 2026 MGAide
// SPDX-License-Identifier: Apache-2.0
//
// Modified for MGAide: 自研 AM 风格流光 shader 的 uniform 驱动层 ——
// 只保留分辨率 / 时间 / 四色 / 饱和亮度偏移；miuix 的 uBound 取景重映射与
// uPoints 圆周漂移机制移除（色团位置/半径由 shader 内按时间确定性计算，
// 跨重挂载续播由 BgEffectModifier 的 animTime 保证）。

package com.sennagiapp.mgaide.ui.components.bg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.Brush
import top.yukonga.miuix.kmp.material.RuntimeShader
import top.yukonga.miuix.kmp.material.asBrush
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal class BgEffectPainter {

    val runtimeShader by lazy {
        RuntimeShader(AM_BG_FRAG)
    }

    val brush: Brush get() = runtimeShader.asBrush()

    private val resolution = FloatArray(2)
    private val colorsBuffer = FloatArray(16)

    private var animTime = Float.NaN
    private var cachedColorStage = Float.NaN
    private var cachedColorsPreset: BgEffectConfig.Config? = null

    private var presetApplied = false

    fun updateResolution(width: Float, height: Float) {
        if (resolution[0] == width && resolution[1] == height) return
        resolution[0] = width
        resolution[1] = height
        runtimeShader.setFloatUniform("uResolution", resolution)
    }

    fun updateAnimTime(time: Float) {
        if (animTime == time) return
        animTime = time
        runtimeShader.setFloatUniform("uAnimTime", animTime)
    }

    fun updatePresetIfNeeded(preset: BgEffectConfig.Config) {
        if (presetApplied && cachedColorsPreset === preset) return
        runtimeShader.setFloatUniform("uSaturateOffset", preset.saturateOffset)
        runtimeShader.setFloatUniform("uLightOffset", preset.lightOffset)
        presetApplied = true
    }

    fun updateColors(preset: BgEffectConfig.Config, stage: Float) {
        if (cachedColorsPreset === preset && cachedColorStage == stage) return

        val base = stage.toInt()
        val fraction = stage - base
        val start = colorsForCycleIndex(preset, base)
        val end = colorsForCycleIndex(preset, base + 1)
        for (i in 0 until 16) {
            colorsBuffer[i] = start[i] + (end[i] - start[i]) * fraction
        }
        runtimeShader.setFloatUniform("uColors", colorsBuffer)

        cachedColorsPreset = preset
        cachedColorStage = stage
    }

    private fun colorsForCycleIndex(preset: BgEffectConfig.Config, index: Int): FloatArray = when (index.mod(3)) {
        0 -> preset.colors1
        1 -> preset.colors2
        else -> preset.colors3
    }
}

/**
 * 给桌面小部件用：与播放界面**同源调色**的取色流光静态帧。
 * 复用 BgEffectConfig.fromPalette 的深浅相间四色团调色（这是播放页多色观感的来源），
 * 色团位置照搬 shader blobBase（四角错落），用大半径径向渐变近似高斯融合，取 t=0 一帧。
 * 底层底色由调用方（composeWidgetBackground）先铺，这里生成的位图带 alpha 叠加其上。
 */
internal fun generateToneFlowStaticFrame(
    albumColors: List<androidx.compose.ui.graphics.Color>,
    dark: Boolean,
    widthPx: Int,
    heightPx: Int,
): Bitmap {
    val preset = BgEffectConfig.fromPalette(albumColors, dark)
    val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val aspect = widthPx.toFloat() / heightPx.coerceAtLeast(1)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val baseRadius = 0.56f
    // 与 shader blobBase 一致：0.5 + (0.27cos(i·π/2+0.65), 0.31sin(i·π/2+0.35))
    for (i in 0 until 4) {
        val o = i * 4
        val r = (preset.colors1[o] * 255f).roundToInt().coerceIn(0, 255)
        val g = (preset.colors1[o + 1] * 255f).roundToInt().coerceIn(0, 255)
        val b = (preset.colors1[o + 2] * 255f).roundToInt().coerceIn(0, 255)
        val a = (preset.colors1[o + 3] * 255f).roundToInt().coerceIn(0, 255)
        val bx = 0.5f + 0.27f * cos(i * 1.5707964f + 0.65f)
        val by = 0.5f + 0.31f * sin(i * 1.5707964f + 0.35f)
        val cx = bx * aspect * heightPx
        val cy = by * heightPx
        val radius = baseRadius * heightPx * 1.15f
        val center = Color.argb(a, r, g, b)
        paint.shader = RadialGradient(
            cx, cy, radius,
            center, Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), paint)
    }
    return out
}
