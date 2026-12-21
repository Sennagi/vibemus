package com.sennagiapp.mgaide.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.widget.WidgetStyleStore
import com.sennagiapp.mgaide.widget.composeWidgetBackground
import com.sennagiapp.mgaide.widget.widgetCornerDp
import com.sennagiapp.mgaide.widget.widgetPalette
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 小部件实拍预览：与桌面端 RemoteViews 同一套版式与外观参数
 * （壁纸取景 / 模糊 / 深浅 / 字号 / 边距样式），只是这里用 Compose 画。
 *
 * 桌面端把背景烘成位图；预览直接按同一裁剪公式现画，所见即所得。
 */
@Composable
internal fun WidgetPreview(
    widgetKey: String,
    style: WidgetStyleStore.Style,
    dark: Boolean,
    title: String,
    isPlaying: Boolean,
    cover: ImageBitmap?,
    layoutMode: Int = style.layoutMode,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = widgetPalette(dark)
    val veil = if (dark) Color(0x40000000) else Color(0x1FFFFFFF)
    // 档位补偿是「整卡外边距」（背景 + 内容一起内缩），与 Nexio 课程表同口径；
    // padding 在外、clip 在内，圆角落在内缩后的卡片边缘，与桌面端烘焙的背景位图一致。
    // 所有规格（含紧凑）都吃档位，和桌面端五种 RemoteViews 保持所见即所得。
    val (padTopDp, padBottomDp) = WidgetStyleStore.verticalPaddingDp(layoutMode)
    Box(
        modifier
            .padding(top = padTopDp.dp, bottom = padBottomDp.dp)
            .clip(RoundedCornerShape(widgetCornerDp(compact = compact).dp))
    ) {
        // 背景：三档全部调用桌面端同一个烘焙函数，所见即所得（流光静态帧同源）。
        val context = LocalContext.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wDp = maxWidth.value.roundToInt().coerceAtLeast(64)
            val hDp = maxHeight.value.roundToInt().coerceAtLeast(64)
            val bgBitmap by produceState<ImageBitmap?>(null, widgetKey, cover, dark, style.backgroundMode, wDp, hDp) {
                value = withContext(Dispatchers.IO) {
                    composeWidgetBackground(
                        context = context,
                        key = widgetKey,
                        cover = cover?.asAndroidBitmap(),
                        wDp = wDp,
                        hDp = hDp,
                        dark = dark,
                    ).asImageBitmap()
                }
            }
            if (bgBitmap != null) {
                Image(
                    bitmap = bgBitmap!!,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(
                            if (dark) listOf(Color(0xFF3A3A3E), Color(0xFF242426))
                            else listOf(Color(0xFFF2F2F4), Color(0xFFDDDDE2))
                        )
                    )
                )
            }
        }
        Box(Modifier.fillMaxSize().background(veil))

        val textScale = style.textScale
        if (compact) {
            // 紧凑规格在桌面端用独立最小布局，预览也必须换一套，否则所见非所得
            CompactPlayerPreviewBody(
                palette = palette, title = title, isPlaying = isPlaying, cover = cover,
            )
            return@Box
        }
        // 内容列不再吃档位补偿：那部分已经变成整卡外边距，在上面统一内缩了
        // 2026-12-12 小部件精简：歌词 / 快捷两种预览已随对应小部件删除，只剩播放控制一套。
        PlayerPreviewBody(
            palette = palette, textScale = textScale, title = title, isPlaying = isPlaying,
            cover = cover,
        )
    }
}

@Composable
private fun CompactPlayerPreviewBody(
    palette: com.sennagiapp.mgaide.widget.WidgetPalette,
    title: String,
    isPlaying: Boolean,
    cover: ImageBitmap?,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cover != null) {
            Image(
                bitmap = cover, contentDescription = null,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
            Spacer(Modifier.size(10.dp))
        }
        // 与 4×2 标准版同构：上方「状态 / 歌名」垂直居中，下方三键行（2026-12-13 用户
        // 「文案和按钮的排版不一致，手机这边有播放状态、歌名、上下一首暂停播放」）。
        Column(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (isPlaying) tr("正在播放", ja = "再生中", en = "Now playing", hk = "正在播放") else tr("继续播放", ja = "続きを再生", en = "Continue", hk = "繼續播放"),
                    color = Color(palette.state),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
                Text(
                    text = title.ifBlank { tr("未播放", ja = "停止中", en = "Not playing", hk = "未播放") },
                    color = Color(palette.title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PreviewControls(palette, isPlaying, iconSize = 22.dp, playSize = 28.dp)
        }
    }
}

@Composable
private fun PlayerPreviewBody(
    palette: com.sennagiapp.mgaide.widget.WidgetPalette,
    textScale: Float,
    title: String,
    isPlaying: Boolean,
    cover: ImageBitmap?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 内容列固定 10dp；档位补偿已变成整卡外边距，在外层统一内缩
        val coverSide = (maxHeight - 20.dp).coerceAtLeast(24.dp)
        if (cover != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
                    .size(coverSide)
                    .clip(RoundedCornerShape(coverSide * 0.11f))
            ) {
                Image(
                    bitmap = cover, contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (cover != null) 10.dp + coverSide + 16.dp else 26.dp,
                    end = 26.dp,
                    top = 10.dp,
                    bottom = 10.dp,
                )
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (isPlaying) tr("正在播放", ja = "再生中", en = "Now playing", hk = "正在播放") else tr("继续播放", ja = "続きを再生", en = "Continue", hk = "繼續播放"),
                    color = Color(palette.state),
                    fontSize = (12f * textScale).sp,
                    maxLines = 1,
                )
                Text(
                    text = title.ifBlank { tr("未播放", ja = "停止中", en = "Not playing", hk = "未播放") },
                    color = Color(palette.title),
                    fontSize = (18f * textScale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PreviewControls(palette, isPlaying, iconSize = 30.dp, playSize = 40.dp)
        }
    }
}

@Composable
private fun PreviewControls(
    palette: com.sennagiapp.mgaide.widget.WidgetPalette,
    isPlaying: Boolean,
    iconSize: androidx.compose.ui.unit.Dp,
    playSize: androidx.compose.ui.unit.Dp,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PreviewIcon(R.drawable.mg_ic_widget_skip_previous, palette.iconTint, iconSize)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            PreviewIcon(
                if (isPlaying) R.drawable.mg_ic_widget_pause else R.drawable.mg_ic_widget_play,
                palette.iconTint, playSize,
            )
        }
        PreviewIcon(R.drawable.mg_ic_widget_skip_next, palette.iconTint, iconSize)
    }
}

@Composable
private fun PreviewIcon(res: Int, tint: Int, size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = Modifier.size(size),
        colorFilter = ColorFilter.tint(Color(tint)),
    )
}
