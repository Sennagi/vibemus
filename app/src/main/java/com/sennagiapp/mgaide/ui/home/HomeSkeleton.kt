package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 扫光的相位载体（全页共用一份）。
 *
 * 2026-11-28 用户「优化首页流畅度，添加加载骨架」：
 * 旧实现把动画值当成 [ShimmerState] 的**构造参数**（`data class ShimmerState(startOffsetX)`），
 * 每帧 `remember(startOffsetX)` 都返回一个新实例 → 所有 `shimmerEffect(shimmer)` 的节点
 * 每帧重组一次。首页骨架有几十个占位块，等于每帧几十次重组。
 * 现在只持有 `State<Float>`，在**绘制阶段**读值 —— 动画推进只触发重绘，不再重组。
 *
 * 2026-11-28 用户「所有骨架共用一道柔和的斜向光带，每 1.5 秒从左往右扫过」：
 * 关键是 [progress] 是**整页的**归一化相位（0→1 走完一屏），不是每块自己的局部相位。
 * 每个占位块只把自己的**根坐标**代进去换算光带在自己这块的位置（见 [shimmerEffect]），
 * 于是同一时刻所有块上的亮区连成一条连续的斜线 —— 像一道光扫过整页，
 * 而不是几十块各扫各的（那正是「不优雅」的直观来源）。
 */
class ShimmerState internal constructor(
    /** 整页相位 0→1，周期 1500ms。 */
    internal val progress: State<Float>,
)

/** 光带横扫一圈的时长（用户口径 1.5 秒）。 */
private const val ShimmerPeriodMs = 1500

/** 光带的倾斜度：等亮线方向为 (slope, 1)，即从左上偏右一点的一条斜带。 */
private const val ShimmerSlope = 0.35f

@Composable
fun rememberShimmerState(): ShimmerState {
    val transition = rememberInfiniteTransition(label = "shimmer")
    // 注意不要用 `by` 委托：那会在组合期读值，每次推进都重组。
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(ShimmerPeriodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    return remember(transition) { ShimmerState(progress) }
}

/** 占位块的根坐标（滚动/布局变化时被静默更新，不触发重组）。 */
private class ShimmerOrigin {
    var x = 0f
    var y = 0f
}

/**
 * 骨架占位块的底色 + 斜向扫光。
 *
 * 配色口径（2026-11-28 一并修掉）：旧实现用 `MaterialTheme.surfaceVariant` 打底、
 * `surface` 当高光 —— 在 miuix 主题下两者是**同一个值**（深色都是 #242424、浅色都是纯白），
 * 扫光完全看不见，骨架等于隐形。现在改用 `onSurface` 的低透明度叠层：
 * 与背景无关，深浅主题、任何风格下都能看出是一块占位。
 *
 * 光带几何：全页相位 [ShimmerState.progress] 先换算成「光带中心在屏幕上的 x」，
 * 再用本块的根坐标把它换算到本块的局部坐标（含斜向的 `slope × y` 偏移）。
 * 所以块与块之间不会各扫各的 —— 同一帧里它们的亮区落在同一条斜线上。
 */
fun Modifier.shimmerEffect(shimmer: ShimmerState): Modifier = composed {
    val base = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    val highlight = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.13f)
    val origin = remember { ShimmerOrigin() }
    val screenWidthPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    // 光带半宽：给足才「柔和」，太窄会变成一条硬边。
    val bandHalfPx = with(LocalDensity.current) { 110.dp.toPx() }

    this
        .onGloballyPositioned { coordinates ->
            // 静默更新：骨架期位置基本不变，但滚动时这个回调会每帧来一趟，
            // 写 state 就等于每帧重组这些占位块。
            val position = coordinates.positionInRoot()
            origin.x = position.x
            origin.y = position.y
        }
        .drawBehind {
            drawRect(color = base)

            // 光带中心（屏幕坐标）→ 本块内部坐标。
            // 等亮线满足 x - slope*y = 常数，所以本块拿到的中心值要减去自己的原点，
            // 并把纵向的斜向偏移补回来，才能与相邻块接成同一条线。
            val centerOnScreen = -bandHalfPx + shimmer.progress.value * (screenWidthPx + bandHalfPx * 2f)
            val centerLocal = centerOnScreen - origin.x + ShimmerSlope * origin.y

            // 渐变轴垂直于等亮线：方向 (1, -slope)
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.32f to highlight.copy(alpha = highlight.alpha * 0.45f),
                        0.50f to highlight,
                        0.68f to highlight.copy(alpha = highlight.alpha * 0.45f),
                        1.00f to Color.Transparent,
                    ),
                    start = Offset(centerLocal - bandHalfPx, bandHalfPx * ShimmerSlope),
                    end = Offset(centerLocal + bandHalfPx, -bandHalfPx * ShimmerSlope),
                )
            )
        }
}

@Composable
fun HomeSkeleton() {
    val shimmer = rememberShimmerState()
    // 顶栏高度 = 状态栏 + 标签栏(50dp)，无标题栏
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarTotalHeight = statusBarTopPadding + 50.dp
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(top = topBarTotalHeight),
        contentPadding = PaddingValues(bottom = 120.dp),
        userScrollEnabled = false
    ) {
        item {
            SkeletonRecentlyAddedSection(shimmer)
        }
        item {
            SkeletonRandomRecommendationSection(shimmer)
        }
        item {
            SkeletonAlbumSpeedListenSection(shimmer)
        }
        item {
            SkeletonMyFavoritesSection(shimmer)
        }
        item {
            SkeletonListeningHistorySection(shimmer)
        }
    }
}

@Composable
private fun SkeletonSectionTitle(shimmer: ShimmerState, text: String) {
    Box(
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
            .height(24.dp)
            .width(100.dp)
            .clip(RoundedCornerShape(4.dp))
            .shimmerEffect(shimmer)
    )
}

@Composable
private fun SkeletonRecentlyAddedSection(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        SkeletonSectionTitle(shimmer, tr("近期上新", ja = "新着", en = "Recently added", hk = "近期上新"))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp),
            userScrollEnabled = false
        ) {
            items(3) {
                Column(modifier = Modifier.width(140.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .shimmerEffect(shimmer)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect(shimmer)
                    )
                }
            }
        }
    }
}

/**
 * 随机推荐骨架行：与真卡片同一套"融合卡"外形（2026-11-05 用户口径改成三首一张融合卡），
 * 行间不留间距，靠 [rowShape] 分段圆角拼成一张，避免数据到位时占位与真内容形状对不上。
 */
@Composable
private fun SkeletonRandomRecommendationItemCard(
    shimmer: ShimmerState,
    rowShape: RoundedCornerShape = RoundedCornerShape(20.dp),
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .shimmerEffect(shimmer)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .shimmerEffect(shimmer)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .shimmerEffect(shimmer)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .shimmerEffect(shimmer)
                )
            }
        }
    }
}

@Composable
private fun SkeletonRandomRecommendationSection(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(24.dp)
                .width(100.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect(shimmer)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(5) {
                Column(modifier = Modifier.width(310.dp)) {
                    repeat(3) { index ->
                        val rowShape = when (index) {
                            0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                            1 -> RoundedCornerShape(0.dp)
                            else -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        }
                        SkeletonRandomRecommendationItemCard(shimmer, rowShape)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonAlbumSpeedListenSection(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(24.dp)
                .width(100.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect(shimmer)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            repeat(2) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .shimmerEffect(shimmer)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect(shimmer)
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonMyFavoritesSection(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(24.dp)
                .width(100.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect(shimmer)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(100.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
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
    }
}

@Composable
private fun SkeletonListeningHistorySection(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(24.dp)
                .width(100.dp)
                .clip(RoundedCornerShape(4.dp))
                .shimmerEffect(shimmer)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(100.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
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
                            .fillMaxWidth(0.35f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .shimmerEffect(shimmer)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .shimmerEffect(shimmer)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(74.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .padding(end = (idx * 26).dp)
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .shimmerEffect(shimmer)
                        )
                    }
                }
            }
        }
    }
}
