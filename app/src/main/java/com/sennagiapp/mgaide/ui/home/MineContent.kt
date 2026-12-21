package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

// ── 小部件口径（与 MGAide MineScreen / MineWidgetGrid 逐值一致） ───────────────

/** 所有「我的」页小部件卡共用的圆角。 */
internal val MineWidgetCardRadius = 24.dp
internal val MineWidgetCardShape = RoundedCornerShape(MineWidgetCardRadius)

/** 网格：160dp 卡宽、最小 12dp 列间距、20dp 左右边距。 */
internal val MineWidgetCell = 160.dp
internal val MineWidgetMinGap = 12.dp
internal val MineWidgetSidePadding = 20.dp

/** 按压下沉比例。 */
private const val MineWidgetSinkScale = 0.94f

/** 「我的」页分区 key（与 MGAide 一致：首页 / 音频 / 面基）。 */
internal object MineTab {
    const val Home = "custom"
    const val Audio = "audio"
    const val Meet = "meet"
    val order = listOf(Home, Audio, Meet)
}

/** 网格规格：列数、卡宽（dp）、间距（px）。 */
internal data class MineWidgetGridSpec(val columns: Int, val cell: androidx.compose.ui.unit.Dp, val gapPx: Int)

/** 与曲库宫格同源：按含边距的整行宽度推列数（2~6 列）。 */
/**
 * @param rowWidth 整行可用宽（**含**两侧 [MineWidgetSidePadding]，即容器实测宽）
 */
internal fun mineWidgetGridSpec(rowWidth: Dp, density: androidx.compose.ui.unit.Density): MineWidgetGridSpec {
    val columns = if (rowWidth.value <= 0f) 2 else libraryGridColumns(rowWidth.value.toInt()).coerceIn(2, 6)
    val cellPx = with(density) { MineWidgetCell.roundToPx() }
    val rowPx = with(density) { rowWidth.roundToPx() } - with(density) { MineWidgetSidePadding.roundToPx() } * 2
    val minGap = with(density) { MineWidgetMinGap.roundToPx() }
    // 剩余宽全部摊到列间：gap = (row - n*cell) / (n-1)，不小于 minGap
    val gap = if (columns <= 1) 0 else ((rowPx - cellPx * columns) / (columns - 1)).coerceAtLeast(minGap)
    return MineWidgetGridSpec(columns, MineWidgetCell, gap)
}

/**
 * 小部件按压下沉（MGAide `widgetPressSink` 同款）：按下弹簧沉到 0.94、松手弹回 1f。
 */
internal fun Modifier.widgetPressSink(): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val sinkScale = remember { androidx.compose.animation.core.Animatable(1f) }
    val sinkSpec = remember { spring<Float>(dampingRatio = 0.8f, stiffness = 600f) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> sinkScale.animateTo(MineWidgetSinkScale, sinkSpec)
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    try {
                        if (sinkScale.value > MineWidgetSinkScale + 0.001f) {
                            sinkScale.animateTo(MineWidgetSinkScale, sinkSpec)
                        }
                        sinkScale.animateTo(1f, sinkSpec)
                    } finally {
                    }
                }
            }
        }
    }
    pressable(interactionSource = interactionSource, indication = null, delay = null)
        .graphicsLayer {
            scaleX = sinkScale.value
            scaleY = sinkScale.value
        }
}

// ── 页面内容 ─────────────────────────────────────────────────────────────────

/**
 * 「我的」页内容（MGAide 风格）：头像区 + 分类胶囊 + 小部件网格。
 */
internal fun LazyListScope.mineContent(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    library: List<MusicItem>,
    favorites: List<MusicItem>,
    history: List<com.sennagiapp.mgaide.data.model.PlaybackRecord>,
    playlists: List<com.sennagiapp.mgaide.data.mine.MinePlaylist>,
    onOpenPlaylist: (playlist: com.sennagiapp.mgaide.data.mine.MinePlaylist) -> Unit = {},
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    // ── 头部：头像 / 昵称（MGAide MineScreen 头像区同款） ──
    item(key = "mine_header") {
        MineHeader()
    }

    // ── 横向滚动胶囊 ──
    item(key = "mine_pills") {
        Spacer(Modifier.height(40.dp))
        MinePills(selectedTab = selectedTab, onTabSelected = onTabSelected)
        Spacer(Modifier.height(16.dp))
    }

    // 今日逐小时收听（分钟）：听歌记录卡的 24 根小时柱数据源
    val todayHourMinutes = computeTodayHourMinutes(history)
    val todayListenHours = todayHourMinutes.sum() / 60

    when (selectedTab) {
        MineTab.Audio -> {
            item(key = "mine_audio_widgets") {
MineWidgetGrid(
                    buildList {
                        add {
                            MineFavoritesWidgetCard(
                                favoritesList = favorites,
                                fallbackCovers = library.mapNotNull { it.cover?.takeIf { c -> c.isNotBlank() } },
                                onClick = onOpenFavorites,
                            )
                        }
                        add {
                            MineHistoryWidgetCard(
                                todayListenHours = todayListenHours,
                                todayHourMinutes = todayHourMinutes,
                                onClick = onOpenHistory,
                            )
                        }
                        playlists.forEach { playlist ->
                            add {
                                MineFavoritesWidgetCard(
                                    favoritesList = playlist.songs,
                                    fallbackCovers = emptyList(),
                                    title = playlist.name,
                                    onClick = { onOpenPlaylist(playlist) },
                                )
                            }
                        }
                    }
                )
            }
        }
        MineTab.Meet -> {
            item(key = "mine_meet_widgets") {
MineWidgetGrid(
                    listOf(
                        { MineExchangeActionWidgetCard(onClick = {}) },
                        {
                            MineSimpleWidgetCard(
                                title = tr("歌单", ja = "プレイリスト", en = "Playlists", hk = "歌單"),
                                summary = tr("%d 个", ja = "%d 個", en = "%d", hk = "%d 個").format(playlists.size),
                                icon = MgaideIcons.NotesFill,
                                onClick = onCreatePlaylistClick,
                            )
                        },
                    )
                )
            }
        }
        else -> {
            item(key = "mine_home_widgets") {
MineWidgetGrid(
                    listOf(
                        {
                            MineHistoryWidgetCard(
                                todayListenHours = todayListenHours,
                                todayHourMinutes = todayHourMinutes,
                                onClick = onOpenHistory,
                            )
                        },
                        {
                            MineFavoritesWidgetCard(
                                favoritesList = favorites,
                                fallbackCovers = library.mapNotNull { it.cover?.takeIf { c -> c.isNotBlank() } },
                                onClick = onOpenFavorites,
                            )
                        },
                        {
                            MineSimpleWidgetCard(
                                title = tr("本地音乐", ja = "ローカルミュージック", en = "Local music", hk = "本地音樂"),
                                summary = tr("%d 首", ja = "%d 曲", en = "%d songs", hk = "%d 首").format(library.size),
                                icon = MgaideIcons.Music,
                                onClick = onOpenLibrary,
                            )
                        },
                        {
                            MineSimpleWidgetCard(
                                title = tr("歌单", ja = "プレイリスト", en = "Playlists", hk = "歌單"),
                                summary = tr("%d 个", ja = "%d 個", en = "%d", hk = "%d 個").format(playlists.size),
                                icon = MgaideIcons.NotesFill,
                                onClick = onCreatePlaylistClick,
                            )
                        },
                    )
                )
            }
        }
    }
}

/** 今日逐小时收听分钟数（MGAide MineScreen `todayHourMinutes` 同款算法）。 */
private fun computeTodayHourMinutes(history: List<com.sennagiapp.mgaide.data.model.PlaybackRecord>): IntArray {
    val today = java.time.LocalDate.now()
    val arr = IntArray(24)
    history.forEach { r ->
        val start = java.time.Instant.ofEpochMilli(r.timestamp)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        if (start.toLocalDate() == today) {
            var remaining = r.msListened.coerceAtLeast(0L)
            var hour = start.hour
            var offsetInHour = (start.minute * 60 + start.second) * 1000L
            var guard = 0
            while (remaining > 0 && hour < 24 && guard < 48) {
                val avail = 3_600_000L - offsetInHour
                val take = minOf(remaining, avail)
                arr[hour] += (take / 60_000L).toInt()
                remaining -= take
                offsetInHour = 0
                hour++
                guard++
            }
        }
    }
    return arr
}

// ── 头像区（MGAide MineScreen 4122-4207 行同款） ─────────────────────────────

/** 头像 100dp + 白色 4dp 描边 + 昵称 24sp Bold + 副标题 14sp 60%。 */
@Composable
private fun MineHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(100.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MgaideIcons.Music,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "VibeMus",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr("本地音乐播放器", ja = "ローカル音楽プレーヤー", en = "Local music player", hk = "本地音樂播放器"),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}

// ── 分类胶囊（MGAide MineScreen 4240-4330 行同款） ───────────────────────────

/**
 * 横向滚动胶囊：18dp 圆角、选中主色动画、miuix 按压反馈、EFFECT_TICK 震动；
 * 首页为 36dp 正圆图标胶囊、其余为文字胶囊（水平 20dp 内边距）。
 */
@Composable
private fun MinePills(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    val labels = mapOf(
        MineTab.Home to tr("首页", ja = "ホーム", en = "Home", hk = "首頁"),
        MineTab.Audio to tr("音频", ja = "オーディオ", en = "Audio", hk = "音頻"),
        MineTab.Meet to tr("面基", ja = "オフ会", en = "Meetup", hk = "面基"),
    )
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            count = MineTab.order.size,
            key = { MineTab.order[it] },
        ) { index ->
            val tabKey = MineTab.order[index]
            val title = labels[tabKey] ?: tabKey
            val isSelected = tabKey == selectedTab
            val isHomePill = tabKey == MineTab.Home
            val backgroundColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer,
                label = "minePillBg",
            )
            val contentColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                label = "minePillContent",
            )
            val tabInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .then(if (isHomePill) Modifier.width(36.dp) else Modifier)
                    .clip(if (isHomePill) CircleShape else RoundedCornerShape(18.dp))
                    .background(backgroundColor)
                    .pressable(
                        interactionSource = tabInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                    )
                    .combinedClickable(
                        interactionSource = tabInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            @Suppress("DEPRECATION")
                            (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                                ?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                            onTabSelected(tabKey)
                        },
                    )
                    .then(if (isHomePill) Modifier else Modifier.padding(horizontal = 20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (isHomePill) {
                    Icon(
                        imageVector = MgaideIcons.Home,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = title,
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

// ── 小部件网格（MGAide MineAdaptiveWidgetGrid 的 Layout 口径） ──────────────

/**
 * 2 列（按宽度自适应）正方形小部件网格：160dp 卡宽、12dp 列间跹、20dp 左右边距，
 * 行列间距相等。
 */
@Composable
private fun MineWidgetGrid(cells: List<@Composable () -> Unit>) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    // 用容器实测宽（折叠屏 / 横竖切换时 Configuration.screenWidthDp 不可靠）
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // maxWidth 即整行宽（含两侧 20dp 边距）；spec 内部按 MineWidgetSidePadding 扣除后再算列宽
        val spec = remember(maxWidth, density) { mineWidgetGridSpec(maxWidth, density) }
        val cellPxInt = with(density) { spec.cell.roundToPx() }
        val gapPxInt = spec.gapPx
        val columns = spec.columns
        val sidePxInt = with(density) { MineWidgetSidePadding.roundToPx() }
        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = { cells.forEach { it() } },
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(Constraints.fixed(cellPxInt, cellPxInt)) }
            val rowCount = if (placeables.isEmpty()) 0 else (placeables.size + columns - 1) / columns
            val rowWidth = cellPxInt * columns + gapPxInt * (columns - 1)
            // 两侧至少留 MineWidgetSidePadding，再把剩余宽均摊居中
            val inset = (sidePxInt + (constraints.maxWidth - rowWidth - sidePxInt * 2) / 2).coerceAtLeast(0)
            layout(constraints.maxWidth, rowCount * cellPxInt + (rowCount - 1) * gapPxInt) {
                placeables.forEachIndexed { index, placeable ->
                    placeable.place(
                        inset + (index % columns) * (cellPxInt + gapPxInt),
                        (index / columns) * (cellPxInt + gapPxInt),
                    )
                }
            }
        }
    }
}

// ── 小部件卡片 ───────────────────────────────────────────────────────────────

/**
 * 听歌记录卡（MGAide `MineHistoryWidgetCard` 同款）：20sp 标题 + 10sp「今日 N 小时」+
 * 24 根小时柱（primary，透明度随分钟数 40%→100%）+ 00:00 / 24:00。
 */
@Composable
internal fun MineHistoryWidgetCard(
    todayListenHours: Int,
    todayHourMinutes: IntArray,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .widgetPressSink()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(14.dp)
    ) {
        Text(
            text = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tr("今日 $todayListenHours 小时", ja = "今日 $todayListenHours 時間", en = "$todayListenHours h today", hk = "今日 $todayListenHours 小時"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(24) { hour ->
                val listened = todayHourMinutes.getOrNull(hour) ?: 0
                val frac = (listened / 60f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100))
                        .background(
                            if (listened > 0) {
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.4f + 0.6f * frac)
                            } else {
                                MiuixTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            }
                        )
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("00:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
            Text("24:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
        }
    }
}

/**
 * 我的收藏卡（MGAide `MineFavoritesWidgetCard` 同款）：封面铺底 + 45%→100% 黑色渐变 +
 * 底部白字 20sp；无收藏时显示「未收藏」小字，并用曲库封面 2s 轮播兜底。
 */
@Composable
internal fun MineFavoritesWidgetCard(
    favoritesList: List<MusicItem>,
    fallbackCovers: List<String>,
    modifier: Modifier = Modifier,
    title: String? = null,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.BottomStart,
    ) {
        val hasFav = favoritesList.isNotEmpty()
        val libCovers = remember(fallbackCovers) { fallbackCovers.distinct() }
        var bottomCover by remember { mutableStateOf<String?>(null) }
        var topCover by remember { mutableStateOf<String?>(null) }
        var topLoaded by remember { mutableStateOf(false) }
        val topAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(hasFav, libCovers) {
            if (!hasFav && libCovers.size > 1) {
                if (bottomCover == null) bottomCover = libCovers.first()
                var idx = libCovers.indexOf(bottomCover).coerceAtLeast(0)
                while (true) {
                    delay(2000)
                    idx = (idx + 1) % libCovers.size
                    val next = libCovers[idx]
                    topLoaded = false
                    topCover = next
                    topAlpha.snapTo(0f)
                    val ok = kotlinx.coroutines.withTimeoutOrNull(3_000) {
                        while (!topLoaded) delay(32)
                        true
                    } ?: false
                    if (ok) {
                        topAlpha.animateTo(1f, tween(600))
                        bottomCover = next
                    }
                    topCover = null
                }
            }
        }
        if (hasFav) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(favoritesList.lastOrNull()?.cover ?: "")
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else if (bottomCover != null) {
            Box(modifier = Modifier.matchParentSize()) {
                AsyncImage(
                    model = bottomCover ?: "",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (topCover != null) {
                    AsyncImage(
                        model = topCover ?: "",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state -> topLoaded = state is coil.compose.AsyncImagePainter.State.Success },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = topAlpha.value },
                    )
                }
            }
        } else {
            Box(modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.5f),
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            if (favoritesList.isEmpty()) {
                Text(
                    text = tr("未收藏", ja = "未登録", en = "Not favorited", hk = "未收藏"),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Text(
                text = title ?: tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .widgetPressSink()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
        )
    }
}

/**
 * 面基卡（MGAide `MineExchangeActionWidgetCard` 口径：surfaceContainer 底 + 图标 + 大标题）。
 */
@Composable
internal fun MineExchangeActionWidgetCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .widgetPressSink()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MgaideIcons.Contacts,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = tr("面基", ja = "オフ会", en = "Meetup", hk = "面基"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr("与附近的朋友交换歌单", ja = "近くの友達とプレイリストを交換", en = "Swap playlists with nearby friends", hk = "與附近的朋友交換歌單"),
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 通用小部件卡：图标 + 大标题 20sp + 小字摘要 10sp。 */
@Composable
internal fun MineSimpleWidgetCard(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .widgetPressSink()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
