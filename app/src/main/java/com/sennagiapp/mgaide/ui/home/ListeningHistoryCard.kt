package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCoverUrl
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun ListeningHistorySection(
    playbackHistory: List<MusicViewModel.PlaybackRecord>,
    monthDurationMs: Long,
    monthPlayCount: Int,
    onClick: (left: Float, top: Float, width: Float, height: Float) -> Unit,
    onBoundsChanged: (left: Float, top: Float, width: Float, height: Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    isWideScreen: Boolean = false,
    isLoading: Boolean = false
) {
    val shimmer = rememberShimmerState()
    val covers = remember(playbackHistory) {
        playbackHistory
            .asReversed()
            .asSequence()
            .mapNotNull { it.item.cover?.trim()?.takeIf { c -> c.isNotBlank() } }
            .distinct()
            .take(12)
            .toList()
    }

    Column(modifier = modifier.padding(bottom = 10.dp)) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding, vertical = 10.dp)
                    .height(24.dp)
                    .width(100.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .shimmerEffect(shimmer)
            )
        } else {
            Text(
                text = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 10.dp)
            )
        }

        if (isLoading) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .height(if (isWideScreen) 124.dp else 100.dp),
                cornerRadius = 20.dp,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val cardMaxWidth = maxWidth
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .shimmerEffect(shimmer)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .shimmerEffect(shimmer)
                            )
                            if (isWideScreen) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.4f)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .shimmerEffect(shimmer)
                                )
                            }
                        }

                        val rightWidth =
                            if (isWideScreen) (cardMaxWidth * 0.42f).coerceIn(220.dp, 340.dp)
                            else 150.dp
                        val rightHeight = if (isWideScreen) 92.dp else 74.dp
                        Box(
                            modifier = Modifier
                                .width(rightWidth)
                                .height(rightHeight)
                                .clipToBounds(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .padding(end = (idx * 20).dp)
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .shimmerEffect(shimmer)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // 一镜到底（2026-10-28）：卡片用窗口坐标上报自身 bounds，
            // 点击时把位置交给宿主做卡片形变过渡（与「我的收藏」同款）
            //
            // 2026-11-28 性能：原来四个 `mutableStateOf(0f)` 在滚动时每帧被
            // onGloballyPositioned 重写一遍 → 每帧重组整张卡。改成静默容器，
            // 坐标照样实时更新，但只有点击那一刻读值。
            val boundsHolder = remember { RectHolder() }
            Card(
                onClick = {
                    val b = boundsHolder.value
                    onClick(b.left, b.top, b.width, b.height)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .height(if (isWideScreen) 124.dp else 100.dp)
                    .onGloballyPositioned { coordinates ->
                        val position = coordinates.positionInWindow()
                        val size = coordinates.size
                        boundsHolder.value = Rect(
                            position.x,
                            position.y,
                            position.x + size.width,
                            position.y + size.height,
                        )
                        onBoundsChanged(
                            position.x,
                            position.y,
                            size.width.toFloat(),
                            size.height.toFloat(),
                        )
                    },
                cornerRadius = 20.dp,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val cardMaxWidth = maxWidth
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                            text = tr("本月时长", ja = "今月の再生時間", en = "This month", hk = "本月時長"),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatHoursOrMinutes(monthDurationMs),
                            fontSize = if (isWideScreen) 30.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isWideScreen) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = tr("本月次数  ${monthPlayCount.coerceAtLeast(0)} 首", ja = "今月 ${monthPlayCount.coerceAtLeast(0)} 曲", en = "${monthPlayCount.coerceAtLeast(0)} songs this month", hk = "本月次數  ${monthPlayCount.coerceAtLeast(0)} 首"),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val rightWidth =
                        if (isWideScreen) (cardMaxWidth * 0.42f).coerceIn(220.dp, 340.dp)
                        else 150.dp
                    val rightHeight = if (isWideScreen) 92.dp else 74.dp
                    val displayCount = remember(isWideScreen, rightWidth, covers.size) {
                        val target =
                            if (!isWideScreen) 3
                            else when {
                                rightWidth >= 320.dp -> 6
                                rightWidth >= 280.dp -> 5
                                else -> 4
                            }
                        target.coerceAtMost(covers.size).coerceAtLeast(0)
                    }
                    Box(
                        modifier = Modifier
                            .width(rightWidth)
                            .height(rightHeight)
                            .clipToBounds(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        if (covers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else {
                            StackedAlbumCoverRow(
                                covers = covers,
                                displayCount = displayCount,
                                modifier = Modifier
                                    .fillMaxSize(),
                                alignEnd = true
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun StackedAlbumCoverRow(
    covers: List<String>,
    displayCount: Int,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false
) {
    val n = displayCount.coerceAtMost(covers.size).coerceAtLeast(0)
    val displayItems = covers.take(n)

    BoxWithConstraints(modifier = modifier) {
        val overlap = 40.dp
        if (displayItems.isEmpty()) return@BoxWithConstraints

        val maxAllowed = (maxWidth + overlap * (n - 1)) / n
        // Reduce card size factor from 0.82f to 0.7f to avoid clipping due to rotation/offset
        val cardSize = (maxHeight * 0.7f).coerceAtMost(maxAllowed)

        val stepX = cardSize - overlap
        val groupWidth = cardSize * n - overlap * (n - 1)
        // Add more padding from right edge (8.dp)
        val baseX = if (alignEnd) (maxWidth - groupWidth - 8.dp).coerceAtLeast(0.dp) else (maxWidth - groupWidth) / 2
        // Adjust vertical centering
        val baseY = (maxHeight - cardSize) / 2

        displayItems.forEachIndexed { index, cover ->
            val z = index.toFloat()

            val rotation = remember(cover) { Random(cover.hashCode()).nextInt(-8, 8).toFloat() }
            val offsetY = remember(cover) { Random(cover.hashCode() * 31 + 7).nextInt(-8, 8).toFloat() }

            Box(
                modifier = Modifier
                    .zIndex(z)
                    .graphicsLayer {
                        rotationZ = rotation
                        translationY = offsetY
                    }
                    .offset(x = baseX + stepX * index, y = baseY)
                    .size(cardSize)
            ) {
                StackedAlbumCoverCard(
                    cover = cover
                )
            }
        }
    }
}

@Composable
private fun StackedAlbumCoverCard(
    cover: String,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 12.dp,
        modifier = modifier.border(2.dp, Color.White, RoundedCornerShape(12.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = rememberLocalFirstCoverUrl(cover),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun formatHoursOrMinutes(durationMs: Long): String {
    val ms = durationMs.coerceAtLeast(0L)
    val hours = ms.toDouble() / 3_600_000.0
    if (hours >= 10.0) return "${hours.roundToInt()}h"
    if (hours >= 1.0) {
        val v = (hours * 10.0).roundToInt() / 10.0
        val s = if (kotlin.math.abs(v - v.toInt()) < 1e-9) v.toInt().toString() else v.toString()
        return "${s}h"
    }
    val minutes = (ms.toDouble() / 60_000.0).roundToInt().coerceAtLeast(0)
    return "${minutes}min"
}
