package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import kotlin.math.max

/**
 * 「近期上新」卡片底部那层**倒影玻璃** —— 逐行移植 Melox 的实现
 * （参考项目/Melox-ssh .../ui/component/home/HomeRecommendationReflection.kt，加上
 * .../ui/screen/home/HomeScreen.kt L815-888 的绘制部分）。
 *
 * 这不是「把封面翻转一下」那么简单，Melox 是五步叠出来的：
 *
 *  1. **中心裁方 + 缩到 96px**：倒影只用一张极小的图，后面全靠放大糊；
 *  2. **5×5 mesh 扭曲**：顶点坐标被甩到 [0,1] 之外（-0.24 ~ 1.30），
 *     把方图拉成一块向外鼓出的「水玻璃」，这是它不像普通镜像的关键；
 *  3. **饱和度 ×1.5**：倒影比封面更艳；
 *  4. **叠两层 30% 黑**（一层 OVERLAY 一层 SRC_OVER）：压住亮度；
 *  5. **半径 25 的模糊**：最后糊成一团色雾。
 *
 * 画的时候再套一层：`saveLayer` + 以 `scale(1, -1)` 绕枢轴翻转 + 画进卡片下半区，
 * 最后用 `DST_IN` 的竖直线性渐变（从封面 2/3 高度全透明 → 封面底边全不透明）
 * 把倒影往上「吃掉」，只留下卡片下半段那一层雾。
 *
 * 与 Melox 唯一的实现差异：Melox 用 `com.google.android.renderscript.Toolkit.blur`
 * 做模糊，本项目没有这个依赖，改成本文件里自带的**三次盒式模糊**（可分离，
 * 每遍半径 = 25/3，累计等效半径 ≈ 25），在 `Dispatchers.Default` 上算，效果一致。
 *
 * 2026-11-25 用户口径「继续完整复刻」。
 */

/** 封面位图边长（Melox `HOME_RECOMMENDATION_ARTWORK_SIZE_PX`）。 */
internal const val RecentlyAddedArtworkSizePx = 512

/** 倒影位图边长（Melox `HOME_RECOMMENDATION_REFLECTION_SIZE_PX`）。 */
private const val ReflectionSizePx = 96

private const val ReflectionMeshWidth = 5
private const val ReflectionMeshHeight = 5
private const val ReflectionSaturation = 1.5f

/** Melox 传给 Toolkit.blur 的半径 25；这里拆成 3 遍盒式模糊，每遍 8。 */
private const val ReflectionBlurRadius = 25
private const val ReflectionBlurPasses = 3

private const val ReflectionOverlayColor = 0x4D000000
private const val ReflectionDarkenColor = 0x4D000000

/**
 * 渐变遮罩色（Melox `HomeRecommendationReflectionGradientColors`）：
 * 封面 2/3 高度处全透明 → 封面底边全黑不透明，之后 CLAMP 保持不透明。
 * 它是 `DST_IN` 用的，所以「不透明 = 保留倒影」，方向是往下越来越实。
 */
private val ReflectionGradientColors = intArrayOf(
    0x00000000,
    0x4D000000,
    0xCC000000.toInt(),
    0xFF000000.toInt(),
)

/**
 * 归一化 mesh 顶点（Melox 原表，72 个数 = 6×6 个顶点 × (x, y)）。
 * 数值故意越界（如 -0.2351 / 1.3027），就是那股「玻璃被顶起来」的形状，别去 clamp 它。
 */
private val ReflectionNormalizedMesh = floatArrayOf(
    -0.2351f, -0.0967f, 0.2135f, -0.1414f, 0.9221f, -0.0908f,
    0.9221f, -0.0685f, 1.3027f, 0.0253f, 1.2351f, 0.1786f,
    -0.3768f, 0.1851f, 0.2f, 0.2f, 0.6615f, 0.3146f,
    0.9543f, 0f, 0.6969f, 0.1911f, 1f, 0.2f,
    0f, 0.4f, 0.2f, 0.4f, 0.0776f, 0.2318f,
    0.6f, 0.4f, 0.6615f, 0.3851f, 1f, 0.4f,
    0f, 0.6f, 0.1291f, 0.6f, 0.4f, 0.6f,
    0.4f, 0.4304f, 0.4264f, 0.5792f, 1.2029f, 0.8188f,
    -0.1192f, 1f, 0.6f, 0.8f, 0.4264f, 0.8104f,
    0.6f, 0.8f, 0.8f, 0.8f, 1f, 0.8f,
    0f, 1f, 0.0776f, 1.0283f, 0.4f, 1f,
    0.6f, 1f, 0.8f, 1f, 1.1868f, 1.0283f,
)

/**
 * 由封面位图造一张倒影位图（Melox `createHomeRecommendationReflectionBitmap`）。
 *
 * **可能耗时**：mesh 绘制 + 三遍模糊，调用方负责放到后台线程。
 * 另外它只读 [source]，不会改动或回收你传进来的位图；中间产物在函数内回收。
 */
internal fun createRecentlyAddedReflection(source: Bitmap): Bitmap {
    val small = source.centerCropAndScale(ReflectionSizePx)
    val processed = small.copy(Bitmap.Config.ARGB_8888, true)
        ?: Bitmap.createBitmap(ReflectionSizePx, ReflectionSizePx, Bitmap.Config.ARGB_8888)

    val paint = Paint(
        Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG,
    ).apply {
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix().apply { setSaturation(ReflectionSaturation) },
        )
    }

    Canvas(processed).apply {
        drawBitmapMesh(
            small,
            ReflectionMeshWidth,
            ReflectionMeshHeight,
            createReflectionMesh(width = processed.width, height = processed.height),
            0,
            null,
            0,
            paint,
        )
        drawColor(ReflectionOverlayColor, PorterDuff.Mode.OVERLAY)
        drawColor(ReflectionDarkenColor)
    }

    blurInPlace(processed, radius = ReflectionBlurRadius / ReflectionBlurPasses)

    // 回收中间产物；source 是卡片正在显示的位图，绝不能回收
    if (small !== source && small !== processed) small.recycle()
    return processed
}

/** 归一化 mesh → 像素坐标（Melox `createHomeRecommendationReflectionMesh`）。 */
private fun createReflectionMesh(width: Int, height: Int): FloatArray =
    FloatArray(ReflectionNormalizedMesh.size) { index ->
        val scale = if (index % 2 == 0) width.toFloat() else height.toFloat()
        ReflectionNormalizedMesh[index] * scale
    }

/** 中心裁成正方形再缩到 [sizePx]（Melox `Bitmap.centerCropAndScale`）。 */
private fun Bitmap.centerCropAndScale(sizePx: Int): Bitmap {
    val cropSize = minOf(width, height)
    val cropped = Bitmap.createBitmap(
        this,
        (width - cropSize) / 2,
        (height - cropSize) / 2,
        cropSize,
        cropSize,
    )
    val scaled = Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true)
    if (cropped !== this && cropped !== scaled) cropped.recycle()
    return scaled
}

/**
 * 原地做三次可分离盒式模糊（横向一遍 + 纵向一遍算一次），
 * 半径 [radius] 每遍。边缘按 clamp 取样，避免四周发暗。
 */
private fun blurInPlace(bitmap: Bitmap, radius: Int) {
    if (radius <= 0) return
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return
    var pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    repeat(ReflectionBlurPasses) {
        pixels = boxBlurPass(pixels, w, h, radius, horizontal = true)
        pixels = boxBlurPass(pixels, w, h, radius, horizontal = false)
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

private fun boxBlurPass(
    src: IntArray,
    w: Int,
    h: Int,
    radius: Int,
    horizontal: Boolean,
): IntArray {
    val dst = IntArray(src.size)
    if (src.isEmpty()) return dst
    val div = radius * 2 + 1
    val lines = if (horizontal) h else w
    val len = if (horizontal) w else h
    if (len <= 0) return dst
    val lineStride = if (horizontal) 1 else w
    val lineStartStep = if (horizontal) w else 1

    for (line in 0 until lines) {
        val base = line * lineStartStep
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        // 初始化滑窗 [-radius, radius]
        for (k in -radius..radius) {
            val p = src[base + k.coerceIn(0, len - 1) * lineStride]
            a += (p ushr 24) and 0xFF
            r += (p ushr 16) and 0xFF
            g += (p ushr 8) and 0xFF
            b += p and 0xFF
        }
        for (x in 0 until len) {
            dst[base + x * lineStride] =
                ((a / div) shl 24) or ((r / div) shl 16) or ((g / div) shl 8) or (b / div)
            val out = src[base + (x - radius).coerceIn(0, len - 1) * lineStride]
            val inc = src[base + (x + radius + 1).coerceIn(0, len - 1) * lineStride]
            a += ((inc ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
            r += ((inc ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
            g += ((inc ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
            b += (inc and 0xFF) - (out and 0xFF)
        }
    }
    return dst
}

/** 目标矩形（整数化，Melox `HomeRecommendationCropPlacement.toRectF`）。 */
private class CropPlacement(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    fun toRectF(): RectF = RectF(
        left.toInt().toFloat(),
        top.toInt().toFloat(),
        (left + width).toInt().toFloat(),
        (top + height).toInt().toFloat(),
    )
}

/** Melox `homeRecommendationCropPlacement`：按 cover 语义居中裁切铺满目标区域。 */
private fun cropPlacement(
    sourceWidth: Int,
    sourceHeight: Int,
    destinationWidth: Float,
    destinationHeight: Float,
    verticalOffset: Float = 0f,
): CropPlacement {
    val scale = max(
        destinationWidth / sourceWidth.coerceAtLeast(1),
        destinationHeight / sourceHeight.coerceAtLeast(1),
    )
    val scaledWidth = sourceWidth * scale
    val scaledHeight = sourceHeight * scale
    return CropPlacement(
        left = (destinationWidth - scaledWidth) / 2f,
        top = (destinationHeight - scaledHeight) / 2f + verticalOffset,
        width = scaledWidth,
        height = scaledHeight,
    )
}

/** Melox `homeRecommendationReflectionPivotY`：翻转枢轴在「卡片下半段」正中。 */
private fun reflectionPivotY(cardHeight: Float, clearArtworkHeight: Float): Float {
    val reflectionTop = clearArtworkHeight / 2f
    return (cardHeight - reflectionTop) / 2f + reflectionTop
}

/**
 * 把「清晰封面 + 倒影」按 Melox `HomeRecommendationReflectionArtwork` 画进 [modifier] 的区域。
 *
 * 调用方的区域尺寸必须是 卡宽 × 卡高，[clearArtworkHeight] 是封面那块正方形的高度
 * （本项目 = [RecentlyAddedCardWidth] = 220dp），三个量一起决定翻转折轴与裁切范围。
 */
@Composable
internal fun RecentlyAddedReflectionArtwork(
    clearArtwork: Bitmap,
    reflectedArtwork: Bitmap,
    clearArtworkHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val clearHeight = clearArtworkHeight.toPx()
        val reflectionTop = clearHeight / 2f
        drawIntoCanvas { composeCanvas ->
            val nativeCanvas = composeCanvas.nativeCanvas
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // 1) 清晰封面：只在顶部那块正方形里
            nativeCanvas.drawBitmap(
                clearArtwork,
                null,
                cropPlacement(
                    sourceWidth = clearArtwork.width,
                    sourceHeight = clearArtwork.height,
                    destinationWidth = size.width,
                    destinationHeight = clearHeight,
                ).toRectF(),
                bitmapPaint,
            )

            // 2) 倒影：单独开一层，画完再用渐变遮罩吃掉上半段
            val layerSave = nativeCanvas.saveLayer(
                0f,
                reflectionTop,
                size.width,
                size.height,
                Paint(Paint.ANTI_ALIAS_FLAG),
            )
            val transformSave = nativeCanvas.save()
            nativeCanvas.scale(
                1f,
                -1f,
                size.width / 2f,
                reflectionPivotY(
                    cardHeight = size.height,
                    clearArtworkHeight = clearHeight,
                ),
            )
            nativeCanvas.drawBitmap(
                reflectedArtwork,
                null,
                cropPlacement(
                    sourceWidth = reflectedArtwork.width,
                    sourceHeight = reflectedArtwork.height,
                    destinationWidth = size.width,
                    destinationHeight = size.height - reflectionTop,
                    verticalOffset = reflectionTop / 2f,
                ).toRectF(),
                bitmapPaint,
            )
            nativeCanvas.restoreToCount(transformSave)

            // 3) DST_IN 遮罩：封面 2/3 高度起，越往下越实
            val gradientMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    clearHeight * 2f / 3f,
                    0f,
                    clearHeight,
                    ReflectionGradientColors,
                    null,
                    Shader.TileMode.CLAMP,
                )
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            nativeCanvas.drawRect(0f, 0f, size.width, size.height, gradientMaskPaint)
            nativeCanvas.restoreToCount(layerSave)
        }
    }
}
