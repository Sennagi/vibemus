package com.sennagiapp.mgaide.ui.components.artwork

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.min

// 以下内容从 Melox 的 DynamicFlowBackground.kt 中抽取：
// 只保留「按封面主色算背景色」这条链路（不含动态流背景的渲染部分）。
internal const val DYNAMIC_FLOW_BACKGROUND_DARKEN_AMOUNT = 0.25f
private val DynamicFlowFallbackColor = Color(0xFF242424)
private val DynamicFlowLightFallbackColor = Color(0xFFF2F2F2)

private fun defaultDynamicFlowBackgroundColor(): Color = Color(0xFF0B0B0D)

internal fun dynamicFlowBackgroundColor(bitmap: Bitmap?, dark: Boolean = true): Color {
    val representative = representativeDynamicFlowAccent(bitmap)
        ?: return if (!dark) {
            DynamicFlowLightFallbackColor
        } else if (bitmap == null) {
            DynamicFlowFallbackColor
        } else {
            defaultDynamicFlowBackgroundColor()
        }
    val accent = representative.toDynamicFlowAccent()
    return if (dark) accent.darken(DYNAMIC_FLOW_BACKGROUND_DARKEN_AMOUNT)
    else accent.lighten(DYNAMIC_FLOW_BACKGROUND_DARKEN_AMOUNT)
}

internal fun dynamicFlowPrimaryWashColor(backgroundColor: Color, dark: Boolean): Color =
    if (dark) {
        blendDynamicFlowColors(backgroundColor, Color.Black, 0.24f).copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.48f)
    }

internal fun dynamicFlowSecondaryWashColor(dark: Boolean): Color =
    if (dark) Color(0xFF121316).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.16f)

private fun representativeDynamicFlowAccent(bitmap: Bitmap?): Color? {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return null
    val sampleStep = (min(bitmap.width, bitmap.height) / 36).coerceAtLeast(1)
    val buckets = linkedMapOf<Int, LongArray>()
    val fallback = LongArray(4)
    val hsv = FloatArray(3)
    var sampled = 0
    var brightNeutral = 0
    var eligible = 0

    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) > 24) {
                val red = android.graphics.Color.red(pixel)
                val green = android.graphics.Color.green(pixel)
                val blue = android.graphics.Color.blue(pixel)
                android.graphics.Color.RGBToHSV(red, green, blue, hsv)
                val saturation = hsv[1]
                val value = hsv[2]

                sampled += 1
                fallback[0] += 1L
                fallback[1] += red.toLong()
                fallback[2] += green.toLong()
                fallback[3] += blue.toLong()
                if (value > 0.78f && saturation < 0.18f) brightNeutral += 1

                if (value > 0.08f && !(value > 0.94f && saturation < 0.20f)) {
                    eligible += 1
                    val key = ((red ushr 4) shl 8) or
                        ((green ushr 4) shl 4) or
                        (blue ushr 4)
                    val bucket = buckets.getOrPut(key) { LongArray(4) }
                    bucket[0] += 1L
                    bucket[1] += red.toLong()
                    bucket[2] += green.toLong()
                    bucket[3] += blue.toLong()
                }
            }
            x += sampleStep
        }
        y += sampleStep
    }
    if (fallback[0] == 0L) return null
    if (
        sampled > 0 &&
        brightNeutral.toFloat() / sampled > 0.56f &&
        eligible.toFloat() / sampled < 0.24f
    ) {
        val count = fallback[0].coerceAtLeast(1L)
        return Color(
            (fallback[1] / count).toInt(),
            (fallback[2] / count).toInt(),
            (fallback[3] / count).toInt(),
        )
    }

    val best = buckets.values.maxByOrNull { bucket ->
        val count = bucket[0].coerceAtLeast(1L)
        val red = (bucket[1] / count).toInt()
        val green = (bucket[2] / count).toInt()
        val blue = (bucket[3] / count).toInt()
        android.graphics.Color.RGBToHSV(red, green, blue, hsv)
        val luminance = (0.2126f * red + 0.7152f * green + 0.0722f * blue) / 255f
        val balance = 1f - abs(luminance - 0.50f).coerceIn(0f, 0.50f) * 1.25f
        count.toFloat() * (0.55f + hsv[1] * 1.65f) * (0.75f + balance * 0.55f)
    } ?: fallback
    val count = best[0].coerceAtLeast(1L)
    return Color(
        (best[1] / count).toInt(),
        (best[2] / count).toInt(),
        (best[3] / count).toInt(),
    )
}

private fun Color.toDynamicFlowAccent(): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (red * 255f).toInt().coerceIn(0, 255),
        (green * 255f).toInt().coerceIn(0, 255),
        (blue * 255f).toInt().coerceIn(0, 255),
        hsv,
    )
    if (hsv[1] < 0.12f) return Color(0xFF4D72B8)
    hsv[1] = hsv[1].coerceAtLeast(0.34f)
    hsv[2] = hsv[2].coerceIn(0.46f, 0.88f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun Color.darken(amount: Float): Color = Color(
    red = red * (1f - amount),
    green = green * (1f - amount),
    blue = blue * (1f - amount),
    alpha = 1f,
)

private fun Color.lighten(amount: Float): Color = Color(
    red = red + (1f - red) * amount,
    green = green + (1f - green) * amount,
    blue = blue + (1f - blue) * amount,
    alpha = alpha,
)

private fun blendDynamicFlowColors(first: Color, second: Color, amount: Float): Color {
    val fraction = amount.coerceIn(0f, 1f)
    return Color(
        red = first.red + (second.red - first.red) * fraction,
        green = first.green + (second.green - first.green) * fraction,
        blue = first.blue + (second.blue - first.blue) * fraction,
        alpha = first.alpha + (second.alpha - first.alpha) * fraction,
    )
}