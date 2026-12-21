package com.sennagiapp.mgaide.ui.history

import androidx.compose.runtime.key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import top.yukonga.miuix.kmp.icon.MiuixIcons

import top.yukonga.miuix.kmp.basic.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.sennagiapp.mgaide.ui.i18n.tr

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllListeningStatsScreen(
    listeningStats: com.sennagiapp.mgaide.viewmodel.MvListeningStatistics,
    playbackHistory: List<com.sennagiapp.mgaide.data.model.PlaybackRecord>,
    onBack: () -> Unit,
    viewModel: MusicViewModel
) {
    // 按 identityKey()（只看 标题+歌手）分组，与 updateStatistics 的统计口径统一。
    val rankedSongs = remember(playbackHistory) {
        playbackHistory
            // 歌名或歌手缺失（界面只能显示「未知」）的条目不进榜。
            .filter { it.item.hasCompleteMeta() }
            .groupBy { it.item.identityKey() }
            .mapNotNull { (_, records) ->
                val first = records.firstOrNull() ?: return@mapNotNull null
                first.item to records.size
            }
            .sortedByDescending { it.second }
    }

    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val backgroundColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)

    // GlassTopAppBar 的大标题折叠需要一个 scrollBehavior。
    val scrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior()

    Scaffold(
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AllListeningStatsTopBar(
                onBack = onBack,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (advancedMaterial) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .bounceOverscroll()
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    LazyColumn(
                        // 大标题折叠：GlassTopAppBar 不碰 nestedScrollConnection，需要列表自己把
                        // scrollBehavior 的连接挂上，否则大标题永远不会收起。
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                            bottom = 24.dp + navBarPadding
                        )
                    ) {
                        item {
                            AllStatsSummaryCard(listeningStats = listeningStats)
                        }

                        itemsIndexed(
                            items = rankedSongs,
                            // key 与分组口径一致（identityKey）
                            key = { _, (item, _) -> item.identityKey() }
                        ) { index, (item, count) ->
                            SongCountRowCard(
                                index = index + 1,
                                item = item,
                                count = count,
                                totalCount = rankedSongs.size,
                                isFirst = index == 0,
                                isLast = index == rankedSongs.lastIndex
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun AllListeningStatsTopBar(
    onBack: () -> Unit,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
) {
    val advancedMaterial = LocalAdvancedMaterialEnabled.current

    // 共享的 GlassTopAppBar：大标题折叠、上滑浮出 band、玻璃返回钮（Glass.ChevronBackward）。
    // MGAide 原版底部还有「概览 / B站 / 网易云」分段 tab；本地播放器只有本地曲库，
    // 在线源两个 tab 随掏空一并去掉，只保留概览。
    GlassTopAppBar(
        title = tr("所有统计", ja = "すべての統計", en = "All stats", hk = "所有統計"),
        // 内容滚动判定（齐 miuix glass 指南 5.4）
        isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
            scrollBehavior,
        ),
        largeTitle = tr("所有统计", ja = "すべての統計", en = "All stats", hk = "所有統計"),
        expandable = true,
        backdrop = if (advancedMaterial) backdrop else null,
        scrollBehavior = scrollBehavior,
        progressiveBlur = advancedMaterial,
        bandBrush = rememberGlassBandBrush(),
        bandOverhang = GlassTopAppBarDefaults.BandOverhang,
        defaultWindowInsetsPadding = false,
        navigationIcon = {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = MgaideIcons.ChevronBackward,
                    contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
    )
}

@Composable
private fun AllStatsSummaryCard(listeningStats: com.sennagiapp.mgaide.viewmodel.MvListeningStatistics) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // 2026-10-28 用户反馈"下面歌曲列表的第一行的顶距太小了，要对齐左右边距"：
            // 底距 8dp→20dp，让下方融合歌曲列表首行与摘要卡之间距 = 列表左右边距 20dp
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = tr("累计听歌统计", ja = "累計再生統計", en = "All-time stats", hk = "累計聽歌統計"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.size(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(label = tr("总时长", ja = "合計時間", en = "Total time", hk = "總時長"), value = formatDuration(listeningStats.totalDurationMs))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(label = tr("总次数", ja = "合計回数", en = "Total plays", hk = "總次數"), value = "${listeningStats.totalSongsPlayed}" + tr("首", ja = "曲", en = "", hk = "首"))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(label = tr("不同歌曲", ja = "曲数", en = "Unique songs", hk = "不同歌曲"), value = "${listeningStats.totalUniqueSongs}" + tr("首", ja = "曲", en = "", hk = "首"))
                }
            }

            Spacer(modifier = Modifier.size(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.size(16.dp))

            Text(
                text = tr("时段分布", ja = "時間帯の分布", en = "By time of day", hk = "時段分佈"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.size(12.dp))
            TimeDistributionBar(listeningStats.timeDistribution)
        }
    }
}

@Composable
private fun SongCountRowCard(
    index: Int,
    item: MusicItem,
    count: Int,
    totalCount: Int,
    isFirst: Boolean,
    isLast: Boolean
) {
    // 融合型列表（2026-10-28 用户要求，与专辑详情页/下载页同款做法）：
    // 每行自带分段圆角底色，相邻行拼成一张合并大卡片，行间不再留缝
    val rowShape = when {
        totalCount == 1 -> RoundedCornerShape(20.dp)
        isFirst -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        isLast -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(0.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            // 2026-10-28 用户反馈"歌曲排行列表第一行的顶距还是小了，要等于左边距"：
            // 行内上下留白原为 (64 - 封面 44) / 2 = 10dp，而左右留白 16dp —— 上下比左右挤；
            // 照同款融合列表（专辑详情页 MusicItemRow：上下=左右=12dp）口径改为上下=左右=16dp，
            // 行高随之 64 → 76dp（44 + 16 × 2）
            .height(76.dp)
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = rememberAsyncImagePainter(item.cover),
                contentDescription = null,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.size(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.title ?: tr("未知", ja = "不明", en = "Unknown", hk = "未知"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.artist ?: tr("未知", ja = "不明", en = "Unknown", hk = "未知"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 排名/次数挪到右侧（2026-10-28 用户口径）：排名在上、次数在下，
            // 字号与颜色分别对齐左侧的歌名（15sp SemiBold onSurface）与歌手（12sp onSurfaceVariant）
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$index",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr("${count}次", ja = "${count} 回", en = "${count}x", hk = "${count} 次"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
