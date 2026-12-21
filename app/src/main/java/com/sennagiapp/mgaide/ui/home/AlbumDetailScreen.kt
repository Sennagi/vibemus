package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.filled.Add
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.theme.rememberDynamicColorEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons

import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.sennagiapp.mgaide.ui.components.rememberBlurState
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun VinylRecord(
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = center

        // Vinyl body (black)
        drawCircle(
            color = Color(0xFF111111),
            radius = radius,
            center = center
        )

        // Grooves (lighter black rings)
        val grooveColor = Color(0xFF222222)
        val grooveCount = 15
        val grooveWidth = radius * 0.4f
        for (i in 0 until grooveCount) {
            drawCircle(
                color = grooveColor,
                radius = radius * 0.45f + (grooveWidth * (i.toFloat() / grooveCount)),
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
        }

        // Inner label area (dark grey)
        drawCircle(
            color = Color(0xFF1A1A1A),
            radius = radius * 0.35f,
            center = center
        )
    }
}


/**
 * 专辑速听卡片形变展开全屏页。
 * 2026-11-11：外层形变改走课程表迁移过来的 [MorphPageShell]（三进度 + 绘制期裁切 +
 * 预测性返回跟手），与「我的收藏 / 听歌记录 / 我的小部件二级页」同一套引擎；内容层原样保留。
 */
@Composable
fun AlbumDetailScreen(
    albumData: AlbumData,
    cardBounds: Rect,
    cardSnapshot: Bitmap?,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: Float,
    onBackStart: () -> Unit,
    onBack: () -> Unit,
    onPlayClick: (MusicItem, List<MusicItem>) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    modifier: Modifier = Modifier,
    useMorphAnimation: Boolean = true,
    contentWindowOffsetX: Float = 0f,
    // 页内内容层 backdrop 上报（2026-10-28）：本页是 HomeScreen 内容盒之外的覆盖层，
    // mini 播放器的模糊材质采样不到这里 —— 显示期间把页内 backdrop 上报给宿主切换
    onContentBackdropChange: (LayerBackdrop?) -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    // 播放界面是更上层的浮层：它可见时不接管返回，让系统返回先去关播放界面
    // （PredictiveBackHandler 后注册者优先，本页注册在 HomeScreen 统一返回处理器之后，
    //  不禁用就会抢走返回事件 → "系统返回先关详情页、播放界面还开着"）。
    val playerOverlayOpen = LocalPlayerOverlayVisible.current.value
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value

    MorphPageShell(
        cardBounds = cardBounds,
        cardSnapshot = cardSnapshot,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = screenCornerRadius,
        scrimColor = if (isDark) Color(0xFF2C2C2C) else Color.Black,
        pageBackground = MiuixTheme.colorScheme.surface,
        onBackStart = onBackStart,
        onBack = onBack,
        useMorphAnimation = useMorphAnimation,
        contentWindowOffsetX = contentWindowOffsetX,
        backEnabled = !playerOverlayOpen,
        gestureEnabled = predictiveBackEnabled,
        modifier = modifier,
    ) { _, _, onPageBack ->
        AlbumDetailContent(
            albumData = albumData,
            onBackClick = onPageBack,
            onPlayClick = onPlayClick,
            onMoreClick = onMoreClick,
            onContentBackdropChange = onContentBackdropChange
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumDetailContent(
    albumData: AlbumData,
    onBackClick: () -> Unit,
    onPlayClick: (MusicItem, List<MusicItem>) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onScrollChange: (Int, Int) -> Unit = { _, _ -> },
    onContentBackdropChange: (LayerBackdrop?) -> Unit = {}
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollIndex,
        initialFirstVisibleItemScrollOffset = initialScrollOffset
    )

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            onScrollChange(index, offset)
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val view = LocalView.current
    // 2026-12-09：跟随系统的实时版（isSystemInDarkTheme 在本工程自理 uiMode 的
    // Activity 上不刷新，夜间模式要重启才变）。详见 rememberSystemDarkTheme。
    val isDarkTheme = com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme()
    // 播放界面展开期间由它独占系统栏，本页跳过写入（见 LocalPlayerOwnsSystemBars）
    val playerOwnsSystemBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current.value
    if (!view.isInEditMode && !playerOwnsSystemBars) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    val backgroundColor = MiuixTheme.colorScheme.surface
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    val (blurActive, topBarColor, topAppBarColors) = rememberBlurState(true, listState)
    // 上报条件与 layerBackdrop 挂载条件（下方 blurActive）一致，保证上报时 backdrop 必在录制
    DisposableEffect(blurActive, backdrop) {
        onContentBackdropChange(if (blurActive) backdrop else null)
        onDispose { onContentBackdropChange(null) }
    }
    val topBarTapModifier = Modifier.pointerInput(Unit) {
        detectTapGestures(
            onTap = { },
            onDoubleTap = { scope.launch { listState.animateScrollToItem(0) } }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
            Scaffold(
                containerColor = backgroundColor,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造，现在好像
                    // 只有厦门页是对的，上滑时会有新版 miuix 的特性」+「设置页的顶栏你还没改造」：
                    // 这类自建 Scaffold 的页面被 8.6.314 漏掉，仍是 TopAppBar + textureBlur。
                    // 统一换成 GlassTopAppBar（大标题折叠 + 滚动浮出 band + 玻璃按钮）。
                    GlassTopAppBar(
                        title = albumData.title,
                        // 内容滚动判定（齐 miuix glass 指南 5.4）：阈值 -1f + overscrollOffset。
                        isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                            listState, scrollBehavior,
                        ),
                        largeTitle = albumData.title,
                        expandable = true,
                        backdrop = if (blurActive) backdrop else null,
                        scrollBehavior = scrollBehavior,
                        progressiveBlur = blurActive,
                        bandBrush = rememberGlassBandBrush(),
                        bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                        defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏顶栏右移）
                        // 2026-11-27 用户反馈「专辑详情页的标题没有避让左侧栏」：
                        // 顶栏画布保持整屏（自带 band/progressiveBlur 要横跨整屏），
                        // 只让**内容层**（返回键 + 标题）避让侧栏 —— 与 MgSecondaryPage 同一套写法。
                        contentModifier = Modifier.padding(
                            start = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                        ),
                        navigationIcon = {
                            GlassIconButton(
                                modifier = Modifier.then(topBarTapModifier),
                                onClick = { onBackClick() },
                            ) {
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
            ) { innerPadding ->
                val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurActive && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .zIndex(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .bounceOverscroll()
                    ) {
                        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    // 2026-11-27 用户口径「专辑详情页你要腾出左侧栏位置」：
                                    // 本页保留左栏覆盖显示，内容必须让开那条宽度，
                                    // 否则列表会被左栏压住（与 MgListPage 同一套让位量）。
                                    .padding(start = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current)
                                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                                    .scrollEndHaptic(),
                                contentPadding = PaddingValues(
                                    top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                                    bottom = 120.dp + navBarPadding
                                )
                            ) {
                            // 1. Album Header Info (Cover + Text)
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp)
                                        .padding(top = 8.dp, bottom = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Cover
                                    Card(
                                        modifier = Modifier
                                            .size(120.dp)
                                            .shadow(8.dp, RoundedCornerShape(20.dp)),
                                        cornerRadius = 20.dp
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    shape = RoundedCornerShape(20.dp)
                                                    clip = true
                                                }
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(albumData.cover)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = albumData.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    // Info
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = tr("发布于 ${albumData.releaseDate}", ja = "${albumData.releaseDate} リリース", en = "Released ${albumData.releaseDate}", hk = "發佈於 ${albumData.releaseDate}"),
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (albumData.description.isNotBlank()) {
                                            Text(
                                                text = albumData.description,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (albumData.songs.isNotEmpty()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                                    .clickable { onPlayClick(albumData.songs.first(), albumData.songs) }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = MiuixTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = tr("播放全部", ja = "すべて再生", en = "Play all", hk = "播放全部"),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MiuixTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Tab Switcher
                            // 2026-11-27 用户口径「专辑详情页的轨道 tab 还没换成新的样式，请更换」：
                            // FlatTabs（旧的自绘分段条）换成全局统一的玻璃轨道 tab。
                            // segmented = true → 有轨道版（GlassSegmentedTabRow，玻璃轨道 + 滑块）。
                            item {
                                // 2026-11-27 用户口径「列表里的无论如何都不要触发模糊，
                                // 只有吸顶的被折叠上去之后才要模糊」：
                                // 本 tab 是普通列表项、跟着内容一起滚，不吸顶 → 恒不模糊。
                                com.sennagiapp.mgaide.ui.components.MgGlassTabRow(
                                    tabs = listOf(
                                                tr("歌曲列表", ja = "曲一覧", en = "Tracks", hk = "歌曲列表"),
                                                tr("关联内容", ja = "関連コンテンツ", en = "Related", hk = "關聯內容")
                                            ),
                                    selectedIndex = selectedTabIndex,
                                    onSelect = { selectedTabIndex = it },
                                    segmented = true,
                                    blurEnabled = false,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                                )
                            }

                            // 3. Content Area
                            if (selectedTabIndex == 0) {
                                // Song List
                                itemsIndexed(albumData.songs, key = { index, item -> item.stableKey() }) { index, item ->
                                    val coverRequest = remember(albumData.cover) {
                                        ImageRequest.Builder(context)
                                            .data(albumData.cover)
                                            .build()
                                    }

                                    // 融合型列表：每行自带分段圆角底色，相邻行拼成一张合并大卡片（与下载页同款做法）
                                    val rowShape = when {
                                        albumData.songs.size == 1 -> RoundedCornerShape(20.dp)
                                        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                                        index == albumData.songs.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                                        else -> RoundedCornerShape(0.dp)
                                    }

                                    MusicItemRow(
                                        item = item,
                                        isPlaying = false, // TODO: Observe current playing item
                                        onItemClick = { onPlayClick(item, albumData.songs) },
                                        onMoreClick = { onMoreClick(item) },
                                        index = index + 1,
                                        coverRequest = coverRequest,
                                        rowShape = rowShape
                                    )
                                }
                            } else {
                                // Related Content
                                // 1. Album Special / Bonus (Horizontal Scroll)
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    ) {
                                        Text(
                                            text = tr("专辑特典", ja = "アルバム特典", en = "Album extras", hk = "專輯特典"),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                        )
                                        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                                            androidx.compose.foundation.lazy.LazyRow(
                                                modifier = Modifier.bounceOverscroll(orientation = Orientation.Horizontal),
                                                contentPadding = PaddingValues(horizontal = 24.dp),
                                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                item {
                                                    val lyricBookFirst = albumData.lyricBookImages.firstOrNull()?.url
                                                    val lyricBookTitle = albumData.lyricBookTitle?.takeIf { it.isNotBlank() }
                                                ?: tr("歌词本", ja = "歌詞ブック", en = "Lyric book", hk = "歌詞本")
                                                    Column(modifier = Modifier.width(140.dp)) {
                                                        Card(
                                                            modifier = Modifier
                                                                .size(140.dp)
                                                                .clickable(enabled = lyricBookFirst != null) {
                                                                    openMediaViewer(
                                                                        viewerRoute(
                                                                            url = lyricBookFirst,
                                                                            urls = albumData.lyricBookImages.map { it.url },
                                                                            startIndex = 0,
                                                                            title = lyricBookTitle,
                                                                        )
                                                                    )
                                                                },
                                                            cornerRadius = 16.dp,
                                                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
                                                        ) {
                                                            Box(modifier = Modifier.fillMaxSize()) {
                                                                if (lyricBookFirst != null) {
                                                                    AsyncImage(
                                                                        model = ImageRequest.Builder(context)
                                                                            .data(lyricBookFirst)
                                                                            .crossfade(true)
                                                                            .build(),
                                                                        contentDescription = tr("歌词本", ja = "歌詞ブック", en = "Lyric book", hk = "歌詞本"),
                                                                        // 上报窗口坐标：媒体查看器入场飞行的起点
                                                                        modifier = Modifier
                                                                            .fillMaxSize()
                                                                            .viewerThumbRect(lyricBookFirst, cornerRadius = 16.dp),
                                                                        contentScale = ContentScale.Crop
                                                                    )
                                                                } else {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxSize()
                                                                            .background(MiuixTheme.colorScheme.surfaceContainer)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        Text(
                                                            text = lyricBookTitle,
                                                            fontSize = 14.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                items(albumData.pictureItems.size) { index ->
                                                    val item = albumData.pictureItems[index]
                                                    Column(modifier = Modifier.width(140.dp)) {
                                                        Card(
                                                            modifier = Modifier
                                                                .size(140.dp)
                                                                .clickable(enabled = albumData.pictureItems.isNotEmpty()) {
                                                                    openMediaViewer(
                                                                        viewerRoute(
                                                                            url = item.url,
                                                                            urls = albumData.pictureItems.map { it.url },
                                                                            startIndex = index,
                                                                            title = tr("专辑特典", ja = "アルバム特典", en = "Album extras", hk = "專輯特典"),
                                                                            pageTitles = albumData.pictureItems.map { it.title },
                                                                        )
                                                                    )
                                                                },
                                                            cornerRadius = 16.dp,
                                                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
                                                        ) {
                                                            AsyncImage(
                                                                model = ImageRequest.Builder(context)
                                                                    .data(item.url)
                                                                    .crossfade(true)
                                                                    .build(),
                                                                contentDescription = null,
                                                                // 上报窗口坐标：媒体查看器入场飞行的起点
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .viewerThumbRect(item.url, cornerRadius = 16.dp),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        Text(
                                                            text = item.title,
                                                            fontSize = 14.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 3. Staff
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 24.dp, bottom = 24.dp)
                                    ) {
                                        Text(
                                            text = "Staff",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                        )
                                        Text(
                                            text = albumData.staff.orEmpty(),
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MusicItemRow(
    item: MusicItem,
    isPlaying: Boolean,
    onItemClick: () -> Unit,
    onMoreClick: () -> Unit,
    index: Int,
    coverRequest: ImageRequest,
    rowShape: RoundedCornerShape
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(72.dp)
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = { onItemClick() },
                    onLongClick = { onMoreClick() }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    // 内容左右边距与上下边距一致（行高 72 - 封面 48 = 上下各 12dp）
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    Text(
                        text = item.title ?: "Unknown",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.artist ?: "Unknown",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = { onMoreClick() }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
