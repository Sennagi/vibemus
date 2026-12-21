package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Favorite
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun MyFavoritesSection(
    favoritesList: List<MusicItem>,
    onClick: (left: Float, top: Float, width: Float, height: Float) -> Unit,
    onBoundsChanged: (left: Float, top: Float, width: Float, height: Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    cardHeight: Dp = 100.dp,
    isLoading: Boolean = false
) {
    val shimmer = rememberShimmerState()
    // 2026-11-28 性能：滚动时 onGloballyPositioned 每帧回调，写 state 会每帧重组整张卡。
    // 换静默容器：坐标实时更新，但不触发重组，只在点击时读一次。
    val boundsHolder = remember { RectHolder() }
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
                text = tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏"),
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
                    .height(cardHeight),
                cornerRadius = 20.dp,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .shimmerEffect(shimmer)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.35f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .shimmerEffect(shimmer)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .height(60.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .padding(end = (idx * 20).dp)
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .shimmerEffect(shimmer)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .shimmerEffect(shimmer)
                    )
                }
            }
        } else {
            Card(
                onClick = {
                    val b = boundsHolder.value
                    onClick(b.left, b.top, b.width, b.height)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .height(cardHeight)
                    .onGloballyPositioned { coordinates ->
                        val position = coordinates.positionInWindow()
                        val size = coordinates.size
                        boundsHolder.value = Rect(
                            position.x,
                            position.y,
                            position.x + size.width,
                            position.y + size.height,
                        )
                        onBoundsChanged(position.x, position.y, size.width.toFloat(), size.height.toFloat())
                    },
                cornerRadius = 20.dp,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Text Info
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tr("我喜欢的音乐", ja = "好きな音楽", en = "Liked songs", hk = "我鍾意嘅音樂"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr("共 ${favoritesList.size} 首", ja = "全 ${favoritesList.size} 曲", en = "${favoritesList.size} songs", hk = "共 ${favoritesList.size} 首"),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Right: Cover Stack
                        Box(
                            modifier = Modifier
                                .width(100.dp)
                                .height(60.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (favoritesList.isNotEmpty()) {
                                val takeCount = minOf(3, favoritesList.size)
                                val displayList = favoritesList.take(takeCount).reversed()
                                
                                displayList.forEachIndexed { index, item ->
                                     val offset = (takeCount - 1 - index) * 20
                                     
                                     AsyncImage(
                                        model = rememberLocalFirstCover(item),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .padding(end = offset.dp)
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            .align(Alignment.CenterEnd)
                                    )
                                }
                            } else {
                                // Empty state placeholder
                                 Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        // Arrow
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class CardBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    companion object {
        val Zero = CardBounds(0f, 0f, 0f, 0f)
    }
}
