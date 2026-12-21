package com.sennagiapp.mgaide.ui.components.artwork

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 翻转绘制层（2026-10-25 定稿）：
 *
 * - **模糊**：与 Melox 原版逐行一致——API31+ 用 renderEffect 实时高斯（半径随翻转进度
 *   正弦变化），低版本退预模糊小图叠加。此前为流畅度阉割成预模糊位图是误判（Melox
 *   同款实现不卡，卡点在别处），已恢复，观感回归原版。
 * - **重组**：组合期只读 `visibleValueForComposition`（仅随正/背面切换变化），
 *   rotationY/blur 每帧在绘制阶段读 `frame`——翻转不逐帧重组（这是我们优于原版的一点，
 *   保留）。
 */
@Composable
internal fun ArtworkFlipLayer(
    state: ArtworkFlipState<Bitmap>,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    // 黑胶等圆形皮肤：翻转正/背面内容按**圆形**裁剪（含模糊层），不再沿用方形
    circular: Boolean = false,
    // 动态模糊强度（0~1）：黑胶大图传 <1 降档（半径打折）
    blurStrength: Float = 1f,
    content: @Composable (Bitmap, Modifier) -> Unit,
) {
    val bitmap = state.visibleValueForComposition ?: return
    val frontBlur = rememberLegacyFlipBlur(state.front)
    val backBlur = rememberLegacyFlipBlur(state.back)
    Box(
        modifier = modifier,
    ) {
        Box(Modifier.graphicsLayer {
            transformOrigin = TransformOrigin.Center
            // 绘制阶段读 frame：progress 每帧推进只更新矩阵，不触发重组
            rotationY = state.frame.rotationY
            cameraDistance = artworkFlipCameraDistance(size.width, size.height)
            clip = false
            // 黑胶圆裁（矩阵层 shape）
            if (circular) {
                shape = CircleShape
                clip = true
            }
        }) {
            // Melox 原版模糊：API31+ renderEffect 实时高斯；低版本预模糊小图叠加。
            // blurStrength 生效（黑胶大图传 0.5）：半径打折——观感差异很小，
            // 但大尺寸下图层模糊开销显著降低（横屏大屏黑胶尤为明显）。
            val blurModifier = if (Build.VERSION.SDK_INT >= 31) {
                Modifier.graphicsLayer {
                    val radius = minOf(size.width, size.height) * 0.08f *
                        state.frame.blurFraction * blurStrength.coerceIn(0f, 1f)
                    renderEffect = if (radius > 0.1f) BlurEffect(radius, radius, TileMode.Clamp) else null
                }
            } else Modifier.drawWithContent {
                drawContent()
                val fraction = state.frame.blurFraction
                val blurred = if (state.frame.showBack) backBlur else frontBlur
                if (blurred != null && !blurred.isRecycled && fraction > 0f) {
                    val scale = contentScale.computeScaleFactor(
                        Size(blurred.width.toFloat(), blurred.height.toFloat()), size,
                    )
                    val width = (blurred.width * scale.scaleX).roundToInt().coerceAtLeast(1)
                    val height = (blurred.height * scale.scaleY).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = blurred.asImageBitmap(),
                        dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(),
                            ((size.height - height) / 2f).roundToInt()),
                        dstSize = IntSize(width, height),
                        alpha = fraction,
                        filterQuality = FilterQuality.High,
                    )
                }
            }
            content(bitmap, blurModifier)
        }
    }
}

@Composable
private fun rememberLegacyFlipBlur(bitmap: Bitmap?): Bitmap? {
    var blurred by remember(bitmap) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(bitmap) {
        if (Build.VERSION.SDK_INT >= 31 || bitmap == null) return@LaunchedEffect
        blurred = withContext(Dispatchers.Default) {
            val scale = (128f / maxOf(bitmap.width, bitmap.height)).coerceAtLeast(1f / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
            val sampled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
            val source = if (sampled.config == Bitmap.Config.ARGB_8888) sampled
                else sampled.copy(Bitmap.Config.ARGB_8888, false)
            // 用项目内的纯 Java box-blur 替代 renderscript-toolkit（后者是 arm64-only 的本地 AAR）
            val result = blurArtworkLikeRenderScript(source, (minOf(source.width, source.height) * 0.08f)
                .roundToInt().coerceIn(1, 25))
            if (source !== sampled) source.recycle()
            if (sampled !== bitmap) sampled.recycle()
            result
        }
    }
    return blurred
}
