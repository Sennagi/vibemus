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
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.bili.BiliClient
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.data.netease.NeteaseClient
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

/** 顶栏轨道 tab：MG Aide 本地统计 / 哔哩哔哩、网易云两个服务商自己的历史记录 */
// 顶层 val 只在类加载时求值一次，换语言后不会更新；改成函数实时取
private fun statsTabs() = listOf(
    "MG Aide",
    tr("哔哩哔哩", ja = "bilibili", en = "bilibili", hk = "嗶哩嗶哩"),
    tr("网易云", ja = "NetEase", en = "NetEase", hk = "網易雲")
)

private enum class ProviderSource { BILIBILI, NETEASE }

private data class ProviderRecord(
    val title: String,
    val artist: String,
    val cover: String,
    val timeMs: Long,
)

private sealed interface ProviderUiState {
    data object Loading : ProviderUiState
    data object LoggedOut : ProviderUiState
    data object Expired : ProviderUiState
    data object Error : ProviderUiState
    data class Loaded(val records: List<ProviderRecord>) : ProviderUiState
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllListeningStatsScreen(
    listeningStats: MusicViewModel.ListeningStatistics,
    playbackHistory: List<MusicViewModel.PlaybackRecord>,
    onBack: () -> Unit,
    viewModel: MusicViewModel
) {
    // 2026-10-29 用户反馈"予明日的叶笺在统计里出现 3 次（第2/第7/第232都是它）"：
    // 原先按 stableKey() 分组，而 stableKey 优先取 url —— 同一首歌的 url 有时为空、
    // 有时是不同音质/源的链接，就会被拆成多组、同一首歌在榜上重复出现多次。
    // 改用 identityKey()（只看 标题+歌手，标题为空才退回 stableKey），与 MusicItem
    // 里同名函数的口径一致，也与下方 updateStatistics 的统计口径统一。
    val rankedSongs = remember(playbackHistory) {
        playbackHistory
            // 2026-12-16 用户「所有统计页我还是能看到有歌名未知或者作者名未知的歌曲」：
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
    val topAppBarColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f,
        contrast = 1f,
        saturation = 1.2f
    )

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    // GlassTopAppBar 的大标题折叠需要一个 scrollBehavior；切 tab 时重建，让新页回到展开态。
    val scrollBehavior = key(selectedTab) { top.yukonga.miuix.kmp.basic.MiuixScrollBehavior() }

    Scaffold(
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AllListeningStatsTopBar(
                onBack = onBack,
                backdrop = backdrop,
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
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
                    if (selectedTab == 0) {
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
                                // key 必须与分组口径一致（identityKey）：此前分组用 identityKey、
                                // key 用 stableKey，同一首歌的多个 stableKey 会撞 key，LazyColumn
                                // 复用错位 —— 症状就是榜上次数不递减（342 次排第 3、303 次排第 1）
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
                    } else {
                        ProviderHistoryContent(
                            source = if (selectedTab == 1) ProviderSource.BILIBILI else ProviderSource.NETEASE,
                            innerPadding = innerPadding,
                            navBarPadding = navBarPadding,
                            scrollBehavior = scrollBehavior,
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun ProviderHistoryContent(
    source: ProviderSource,
    innerPadding: PaddingValues,
    navBarPadding: Dp,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
) {
    val context = LocalContext.current
    var retryKey by remember(source) { mutableIntStateOf(0) }
    var state by remember(source) { mutableStateOf<ProviderUiState>(ProviderUiState.Loading) }

    LaunchedEffect(source, retryKey) {
        state = ProviderUiState.Loading
        state = loadProviderHistory(context, source)
    }

    val topPadding = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding
    val bottomPadding = 24.dp + navBarPadding

    when (val current = state) {
        ProviderUiState.Loading -> ProviderMessage(topPadding, bottomPadding) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = MiuixTheme.colorScheme.onBackground,
            )
        }

        ProviderUiState.LoggedOut -> ProviderMessage(topPadding, bottomPadding) {
            ProviderStateText(tr("未登录", ja = "未ログイン", en = "Not signed in", hk = "未登入"))
        }

        ProviderUiState.Expired -> ProviderMessage(topPadding, bottomPadding) {
            ProviderStateText(tr("登录已失效", ja = "ログインの有効期限が切れました", en = "Login expired", hk = "登入已失效"))
        }

        ProviderUiState.Error -> ProviderMessage(topPadding, bottomPadding) {
            TextButton(text = tr("重新加载", ja = "再読み込み", en = "Reload", hk = "重新載入"), onClick = { retryKey++ })
        }

        is ProviderUiState.Loaded -> {
            if (current.records.isEmpty()) {
                ProviderMessage(topPadding, bottomPadding) {
                    ProviderStateText(tr("暂无记录", ja = "記録なし", en = "No records", hk = "暫無記錄"))
                }
            } else {
                LazyColumn(
                    // 大标题折叠：与 MG Aide 列表同款，挂上顶栏 scrollBehavior 的连接
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
                ) {
                    itemsIndexed(
                        items = current.records,
                    ) { index, record ->
                        ProviderRecordRow(
                            record = record,
                            isFirst = index == 0,
                            isLast = index == current.records.lastIndex,
                            totalCount = current.records.size
                        )
                    }
                }
            }
        }
    }
}

private suspend fun loadProviderHistory(
    context: android.content.Context,
    source: ProviderSource,
): ProviderUiState = when (source) {
    ProviderSource.BILIBILI -> {
        val session = BiliAuth.session(context) ?: return ProviderUiState.LoggedOut
        when (val result = BiliClient.fetchHistory(session.sessData)) {
            is BiliClient.HistoryResult.Ok -> ProviderUiState.Loaded(
                result.entries.map {
                    ProviderRecord(
                        title = it.title,
                        artist = it.author,
                        cover = it.cover,
                        timeMs = it.viewAtSec * 1000L,
                    )
                // B 站 UP 主名严格等于 hanser（2026-11-17 用户口径「必须严格只显示 hanser，
                // 多一个字少一个字都不显示」）：不做包含匹配
                }.filter { it.artist.trim().equals(HANSER_FILTER, ignoreCase = true) }
                    // 游标翻页在页边界可能回同一批条目（标题/时间完全相同），去重防列表重复
                    .distinctBy { "${it.title}|${it.artist}|${it.timeMs}" }
            )

            BiliClient.HistoryResult.Unauthorized -> ProviderUiState.Expired
            BiliClient.HistoryResult.Failed -> ProviderUiState.Error
        }
    }

    ProviderSource.NETEASE -> {
        val session = NeteaseAuth.session(context) ?: return ProviderUiState.LoggedOut
        when (val result = NeteaseClient.fetchRecentSongs(session.musicU)) {
            is NeteaseClient.RecentResult.Ok -> ProviderUiState.Loaded(
                result.entries.map {
                    ProviderRecord(
                        title = it.name,
                        artist = it.artists,
                        cover = it.cover,
                        timeMs = it.playTimeMs,
                    )
                }.filter { it.artist.contains(HANSER_FILTER, ignoreCase = true) }
            )

            NeteaseClient.RecentResult.Unauthorized -> ProviderUiState.Expired
            NeteaseClient.RecentResult.Failed -> ProviderUiState.Error
        }
    }
}

/**
 * 服务商历史只显示该歌手：B 站 UP 主名严格等于（2026-11-17 用户口径「多一个字少一个字都不显示」），
 * 网易云的歌手串仍是「带 Hanser」的包含匹配（合作曲会写成「Hanser / 某某」）。
 */
private const val HANSER_FILTER = "Hanser"

private fun formatProviderTime(timeMs: Long): String {
    if (timeMs <= 0L) return ""
    val dateTime = Instant.ofEpochMilli(timeMs).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    return when {
        dateTime.toLocalDate() == today -> dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        dateTime.year == today.year -> dateTime.format(DateTimeFormatter.ofPattern("MM-dd"))
        else -> dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }
}

@Composable
private fun ProviderMessage(
    topPadding: Dp,
    bottomPadding: Dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding, bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun ProviderStateText(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.6f)
    )
}

@Composable
private fun ProviderRecordRow(
    record: ProviderRecord,
    isFirst: Boolean,
    isLast: Boolean,
    totalCount: Int,
) {
    // 与下方歌曲榜同一套融合列表：每行自带分段圆角底色，相邻行拼成一张大卡片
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
                painter = rememberAsyncImagePainter(record.cover),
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
                    text = record.title.ifBlank { tr("未知", ja = "不明", en = "Unknown", hk = "未知") },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = record.artist.ifBlank { tr("未知", ja = "不明", en = "Unknown", hk = "未知") },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.size(8.dp))

            Text(
                text = formatProviderTime(record.timeMs),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AllListeningStatsTopBar(
    onBack: () -> Unit,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
) {
    val advancedMaterial = LocalAdvancedMaterialEnabled.current

    // 2026-11-23 用户反馈「听歌记录页、所有统计页的顶栏你没有改造，tab 也是，这两个没有用
    // 共享模板去做吗」：
    // 原来这里是完全自建的 Column + textureBlur + 普通 IconButton + MgaideIcons.Back，
    // 和全 App 其它子页面（MgListPage / GlassTopAppBar）不是一套东西。
    // 现在换成共享的 GlassTopAppBar：大标题折叠、上滑浮出 band、玻璃返回钮（Glass.ChevronBackward）、
    // 底部 bottomContent 挂玻璃分段 tab —— 与听歌记录页/厦门页完全一致。
    GlassTopAppBar(
        title = tr("所有统计", ja = "すべての統計", en = "All stats", hk = "所有統計"),
        // 内容滚动判定（齐 miuix glass 指南 5.4）：切 tab 跳顶是程序化滚动，需要它。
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
        bottomContent = {
            // 2026-12-14：标出顶栏槽位 + 透出顶栏自己的滚动判定 —— 让统计页轨道 tab 上滑后
            // 淡入 miuix 阴影（见 GlassTabs 的 LocalTabTopBarScrolled）。
            androidx.compose.runtime.CompositionLocalProvider(
                com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides
                    com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(scrollBehavior),
            ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // 与听歌记录页同一处问题（2026-12-03）：20dp 写死，比其它页面的
                    // GlassTabTopBarHorizontalPadding（miuix 顶栏 12dp）每边多缩进 8dp。
                    .padding(horizontal = GlassTabTopBarHorizontalPadding)
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                MgGlassTabRow(
                    tabs = statsTabs(),
                    selectedIndex = selectedTab,
                    onSelect = onTabSelected,
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = if (advancedMaterial) backdrop else null,
                    segmented = true,
                )
            }
            }
        },
    )
}

@Composable
private fun AllStatsSummaryCard(listeningStats: MusicViewModel.ListeningStatistics) {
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
