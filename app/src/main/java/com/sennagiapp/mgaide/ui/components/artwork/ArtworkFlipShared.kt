package com.sennagiapp.mgaide.ui.components.artwork

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.local.FieldCache
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.delay

/**
 * 封面「翻转 + 换向」的**共享实现**。
 *
 * 播放界面与迷你播放器都用这里的类 / 函数，保证：
 * - 翻转曲线、方向语义、时序完全一致；
 * - 以后改一处，两个地方一起变。
 *
 * ## 方向语义（沿用播放界面既有口径）
 * - `+1` = 下一首（封面沿 Y 轴向前翻入）
 * - `-1` = 上一首（反向翻入）
 * - `0`  = 无方向（普通换图，不带翻转朝向）
 */

/** 切歌方向状态：按钮按下时置方向，动画结束后自动归零。 */
@Stable
class ArtworkDirectionState {
    internal var direction by mutableIntStateOf(0)

    /** 上一首：先把方向置成 -1，再执行真正的切歌回调。 */
    fun previous(onPrevious: () -> Unit) {
        direction = -1
        onPrevious()
    }

    /** 下一首：先把方向置成 +1，再执行真正的切歌回调。 */
    fun next(onNext: () -> Unit) {
        direction = 1
        onNext()
    }
}

/**
 * 记住一个方向状态，并在换曲 [songKey] 变化 400ms 后自动归零。
 *
 * 400ms 覆盖翻转动画（2 × 160ms）加上一点余量；提前归零会让"连点下一首"失向。
 */
@Composable
fun rememberArtworkDirection(songKey: Any?): ArtworkDirectionState {
    val state = remember { ArtworkDirectionState() }
    LaunchedEffect(songKey) {
        if (songKey != null) {
            // 那时方向已被清零 → 上一首/下一首翻出来是同一个方向（用户报的 bug）。
            // 放宽到 1500ms，覆盖解码 + 翻转两段动画。
            delay(1500)
            state.direction = 0
        }
    }
    return state
}

/**
 * 用 Coil 把封面解码成 [android.graphics.Bitmap]。
 *
 * Melox 的封面组件以 Bitmap 为输入（翻转要读像素、取主色要 getPixel），
 * 所以必须 `allowHardware(false)`。播放界面与迷你播放器共用这个加载器。
 */
@Composable
fun rememberArtworkBitmap(
    song: MusicItem?,
    imageSize: Int,
): android.graphics.Bitmap? {
    val context = LocalContext.current
    val songKey = song?.identityKey()
    var bitmap by remember(songKey) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(songKey, song?.cover) {
        val url = song?.cover
        if (url.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        // 切歌"先切封面后等歌"（2026-10-24 用户口径）：请求源先解析本地缓存
        // （播放缓存条目封面 → 字段缓存池），命中则 Coil 走本地文件解码——零网络、
        // 翻转翻出的直接就是新封面；未命中才回落在线 URL（启动预热通常已填上）。
        val stable = song?.stableKey().orEmpty()
        val localCover = (
            if (stable.isNotBlank()) SongCache.coverUri(context, stable)?.toString() else null
            ) ?: FieldCache.cachedOrNull(context, FieldCache.KIND_COVER, url)?.let {
                android.net.Uri.fromFile(it).toString()
            }
        val request = ImageRequest.Builder(context)
            .data(localCover ?: url)
            .crossfade(false)
            .size(imageSize)
            .allowHardware(false)
            // 在线封面：优先命中磁盘缓存，避免每次进播放界面都重新下载
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .build()
        bitmap = runCatching {
            val result = context.imageLoader.execute(request)
            val drawable = result.drawable
            when {
                drawable is android.graphics.drawable.BitmapDrawable -> drawable.bitmap
                drawable != null -> {
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    android.graphics.Bitmap
                        .createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                        .also { bmp ->
                            val canvas = android.graphics.Canvas(bmp)
                            drawable.setBounds(0, 0, bmp.width, bmp.height)
                            drawable.draw(canvas)
                        }
                }
                else -> null
            }
        }.getOrNull()
    }
    return bitmap
}
