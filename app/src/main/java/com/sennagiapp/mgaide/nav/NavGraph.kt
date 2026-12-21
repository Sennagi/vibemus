package com.sennagiapp.mgaide.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.LocalRootOverlay
import com.sennagiapp.mgaide.ui.components.RootOverlayHost
import com.sennagiapp.mgaide.ui.components.RootOverlayState
import com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop
import com.sennagiapp.mgaide.ui.components.extendOverStatusBar
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkOverlay
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetCompositor
import com.sennagiapp.mgaide.ui.components.playback.playerSheetArtworkPreload
import com.sennagiapp.mgaide.ui.components.playback.rememberPlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.stylePreviewPageBackdrop
import com.sennagiapp.mgaide.ui.components.playback.stylePreviewPagePush
import com.sennagiapp.mgaide.ui.components.stableStatusBarTop
import com.sennagiapp.mgaide.ui.home.FullScreenPlayerOverlay
import com.sennagiapp.mgaide.ui.home.HomeScreen
import com.sennagiapp.mgaide.ui.home.MusicActionSheetOverlay
import com.sennagiapp.mgaide.ui.home.PlayerQueueSheet
import com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop
import com.sennagiapp.mgaide.ui.home.playerEditSteadyScale
import com.sennagiapp.mgaide.ui.player.DriveVinylRotation
import com.sennagiapp.mgaide.ui.player.VinylRotation
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberGlassDarkSurface
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Provides the [NavController] to all screens via CompositionLocal. */
val LocalNavController = compositionLocalOf<NavController?> { null }

/** 全屏播放界面可见状态（由过渡状态的 targetOpen 派生）。 */
val LocalPlayerOverlayVisible = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/** 「打开播放界面并进入编辑」的一次性请求（播放样式详情页「编辑样式」入口）。 */
val LocalPlayerEditRequest = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/** 长按歌曲 → 歌曲详情弹窗的触发器。 */
val LocalMusicActionSheetTrigger = compositionLocalOf<MutableState<MusicItem?>> { mutableStateOf(null) }

/** 播放列表弹窗的全局开关：播放页按钮与 mini 播放器队列按钮都写它。 */
val LocalQueueSheetOpen = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/**
 * 本地播放器导航壳。
 *
 * 保留原版全部播放器壳逻辑（过渡状态 / 冷启动预热 / 封面预取 / 黑胶驱动 / 根 Scaffold 弹窗宿主 /
 * 过渡合成器 / 封面飞行层 / 全屏播放界面 / 歌曲详情弹窗 / 播放队列弹窗 / 根级浮层宿主），
 * 删除左栏、小镇、弹幕、媒体查看器、云端维护 / 播放上限弹窗等在线首页壳。
 */
@Composable
fun MgaideNavHost() {
    val navController = rememberNavController<Route>(Route.Home)
    val predictiveBackEnabled by rememberPredictiveBackEnabledState()
    val viewModel: MusicViewModel = MGAideApplication.sharedMusicViewModel

    // 播放界面的过渡状态：单一 progress（0f = 迷你播放器归位，1f = 播放界面铺满整屏）。
    // mini 在 NavDisplay 内的 HomeScreen 里，播放界面在 NavDisplay 之上 ——
    // 两者分属不同宿主子树，只有共享这一个状态对象，合成器才能把两边图层合成一个「会变形的容器」。
    val playerSheetState = rememberPlayerSheetTransitionState()
    val playerOverlayVisible = remember { mutableStateOf(false) }
    val playerEditRequest = remember { mutableStateOf(false) }
    LaunchedEffect(playerSheetState.targetOpen) {
        playerOverlayVisible.value = playerSheetState.targetOpen
        // 播放界面一收起就作废未消费的编辑请求
        if (!playerSheetState.targetOpen) playerEditRequest.value = false
    }

    // ── 冷启动静默预热：把首次展开的重组 / 布局 / 图层首录成本挪到首页空闲时 ──
    LaunchedEffect(playerSheetState) {
        kotlinx.coroutines.delay(IDLE_PREWARM_DELAY_MS)
        if (!playerSheetState.hasBeenShown && !playerSheetState.targetOpen && !playerSheetState.isDragging) {
            playerSheetState.beginIdlePrewarm()
        }
    }
    val playerSheetCornerPx = with(LocalDensity.current) { rememberNavSystemCornerRadius().toPx() }
    LaunchedEffect(playerSheetCornerPx) { playerSheetState.screenCornerRadius = playerSheetCornerPx }
    val stylePreviewPageScale = playerEditSteadyScale(
        isWideScreen = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600,
        isPhoneLandscape = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp < 600 &&
            androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
    )

    // ── 大屏左栏（MGAide NavGraph 174-203 同口径）────────────────────────────
    // 大屏横屏：左栏作为持久外壳（NavDisplay 之上常驻），首页与设置页等子页面共用同一 railState。
    // 「该有左栏」按 Mishka 口径：窗口宽 ≥ 600dp（竖屏平板也算）；但手机横屏不出左栏（短边 < 600dp）。
    val isWideScreenLandscape = com.sennagiapp.mgaide.ui.home.rememberIsWideScreenLandscape()
    val isPhoneLandscape = com.sennagiapp.mgaide.ui.home.rememberIsPhoneLandscape()
    val isWideUi = com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    val isRailWideScreen = com.sennagiapp.mgaide.ui.home.rememberIsRailWideScreen() && isWideUi && !isPhoneLandscape
    val selectedBottomTabIndex by viewModel.selectedBottomTabIndexState.collectAsState()
    // 横屏直接就是展开态（不要展开动画）；竖屏平板的左栏是抽屉形态，初值折叠。
    val railState = androidx.compose.runtime.key(isRailWideScreen) {
        top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState(initialExpanded = isWideScreenLandscape)
    }
    // VibeMus 没有全屏展示类路由（媒体查看器/视频），左栏在大屏上恒挂载；
    // 二级页期间只把 selectedIndex 传 -1（与 Mishka 一致），点击条目先弹回主路由再切 tab。
    val currentRoute = navController.backStack.lastOrNull()
    val railMounted = isRailWideScreen

    // ── 封面飞行层图源：必须订阅 StateFlow（currentSong 会被反复写成新对象） ──
    val playerCoverUrl by remember(viewModel) {
        viewModel.currentSong.map { it?.cover }.distinctUntilChanged()
    }.collectAsState(initial = null)
    val artworkContext = LocalContext.current
    SideEffect { playerSheetState.artworkCoverUrl = playerCoverUrl }
    LaunchedEffect(playerCoverUrl) {
        playerSheetArtworkPreload(artworkContext, playerCoverUrl, playerSheetState)
    }

    val musicActionSheetTrigger = remember { mutableStateOf<MusicItem?>(null) }
    val queueSheetOpen = remember { mutableStateOf(false) }

    // ── 黑胶皮肤：唱片旋转驱动（全 App 唯一驱动源） ──
    val vinylIsPlaying by viewModel.isPlaying.collectAsState()
    DriveVinylRotation(isPlaying = vinylIsPlaying)
    // 「未落定」窗口（含手指按下预热）或不可见时暂停旋转，避免离屏图层每帧重录
    LaunchedEffect(playerSheetState) {
        androidx.compose.runtime.snapshotFlow { playerSheetState.needsLayers || !playerSheetState.visibleAtRest }
            .collect { holding -> VinylRotation.transitionHold = holding }
    }

    val rootOverlayState = remember { RootOverlayState() }

    // 内容让位（MGAide NavGraph 724-732 同口径）：直接乘组件自己的 morph 连续值，不另开动画。
    // 只在首页让位（二级页左栏整条推走、内容整屏）；大屏**竖屏**悬浮语义让位恒 0（小米相册的做法），
    // 只有横屏并排形态需要让位。
    val railFootprint = com.sennagiapp.mgaide.ui.home.RailFootprintWidth
    val railInsetForContent =
        if (railMounted && isWideScreenLandscape && currentRoute is Route.Home) {
            railState.progress.let { p -> railFootprint * p }
        } else {
            0.dp
        }
    // 左栏跟随转场：子页面压栈时整条按自身宽度左移推出屏幕（MGAide railRouteExitProgress 同口径）
    val railRouteExitProgress = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (currentRoute is Route.Home) 0f else 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 300,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "railRouteExit",
    )
    val railWidthPx = with(LocalDensity.current) { railFootprint.toPx() }
    val railShiftPx = { -railWidthPx * railRouteExitProgress.value }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalNavController provides navController,
        LocalPlayerSheetTransition provides playerSheetState,
        com.sennagiapp.mgaide.ui.player.LocalPlayerSkin provides com.sennagiapp.mgaide.ui.player.rememberPlayerSkin(),
        com.sennagiapp.mgaide.ui.player.LocalVinylDiscStyle
            provides com.sennagiapp.mgaide.ui.player.rememberVinylDiscStyleState().value,
        LocalPlayerOverlayVisible provides playerOverlayVisible,
        LocalPlayerEditRequest provides playerEditRequest,
        LocalMusicActionSheetTrigger provides musicActionSheetTrigger,
        LocalQueueSheetOpen provides queueSheetOpen,
        LocalRootOverlay provides rootOverlayState,
        // 大屏左栏通道：页面内容据 LocalRailContentInset 让位；顶栏标题据 LocalRailTitleFollow 跟随左栏。
        com.sennagiapp.mgaide.ui.home.LocalRailState provides railState.takeIf { railMounted },
        com.sennagiapp.mgaide.ui.home.LocalRailContentInset provides railInsetForContent,
        com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow provides (railMounted && isWideScreenLandscape && currentRoute is Route.Home),
    ) {
        // 根 Scaffold：GlassDialog 走 OverlayDialog（Scaffold 托管的 popup 槽），
        // 内层页面 Scaffold 继承这一份 rootDialogStates，弹窗自动上浮到根级、盖过所有浮层。
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Transparent,
        ) { _ ->
            val rootDialogBackdrop = rememberLayerBackdrop()
            currentRootDialogBackdrop.value = rootDialogBackdrop
            Box(
                Modifier
                    .fillMaxSize()
                    .background(rgbGradientPageBase(MiuixTheme.colorScheme.surface))
                    .stylePreviewPageBackdrop(playerSheetState)
                    .layerBackdrop(rootDialogBackdrop),
            ) {
                // 「编辑样式」把整块页面（含 mini）一起压下去
                // 过渡采样底板：合成器从这里取模糊源；先铺页面底色再录内容
                val sheetBlurBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
                Box(Modifier.fillMaxSize().stylePreviewPagePush(playerSheetState, stylePreviewPageScale)) {
                    NavDisplay(
                        backStack = navController.backStack,
                        onBack = { navController.pop() },
                        transition = NavTransitions.MiuixDefault,
                        effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
                        predictiveBackEnabled = predictiveBackEnabled,
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(sheetBlurBackdrop)
                            .stableStatusBarTop()
                            .clipToBounds(),
                    ) {
                        entry<Route.Home> { HomeScreen(viewModel) }
                        // ── 音乐库二级页（数据从 viewModel.localLibrary 现算分组，与首页 tab 同源） ──
                        entry<Route.LibraryAlbums> {
                            val library by viewModel.localLibrary.collectAsState()
                            val albums = remember(library) { com.sennagiapp.mgaide.ui.home.groupByAlbum(library) }
                            com.sennagiapp.mgaide.ui.home.LibraryAlbumsScreen(
                                albums = albums,
                                onBack = { navController.pop() },
                                onAlbumClick = { album -> navController.push(Route.LibraryAlbumDetail(album.name, album.artist)) },
                            )
                        }
                        entry<Route.LibraryArtists> {
                            val library by viewModel.localLibrary.collectAsState()
                            val artists = remember(library) { com.sennagiapp.mgaide.ui.home.groupByArtist(library) }
                            com.sennagiapp.mgaide.ui.home.LibraryArtistsScreen(
                                artists = artists,
                                onBack = { navController.pop() },
                                onArtistClick = { artist -> navController.push(Route.LibraryArtistDetail(artist.name)) },
                            )
                        }
                        entry<Route.LibraryAlbumDetail> { route ->
                            val library by viewModel.localLibrary.collectAsState()
                            val album = remember(library, route.name, route.artist) {
                                com.sennagiapp.mgaide.ui.home.groupByAlbum(library).firstOrNull { it.name == route.name && it.artist == route.artist }
                            }
                            if (album != null) {
                                val currentSong by viewModel.currentSong.collectAsState()
                                val isPlaying by viewModel.isPlaying.collectAsState()
                                com.sennagiapp.mgaide.ui.home.LibraryGroupDetailScreen(
                                    title = album.name.ifBlank { "未知专辑" },
                                    subtitle = album.artist.ifBlank { "未知歌手" },
                                    songs = album.songs,
                                    cover = album.cover,
                                    isArtist = false,
                                    onBack = { navController.pop() },
                                    currentKey = currentSong?.stableKey(),
                                    isPlaying = isPlaying,
                                    onPlay = { item, list -> viewModel.playMusic(item, list) },
                                    onLongClick = { musicActionSheetTrigger.value = it },
                                    onMoreClick = { musicActionSheetTrigger.value = it },
                                )
                            } else {
                                com.sennagiapp.mgaide.ui.home.LibraryGroupNotFound(onBack = { navController.pop() })
                            }
                        }
                        entry<Route.LibraryArtistDetail> { route ->
                            val library by viewModel.localLibrary.collectAsState()
                            val artist = remember(library, route.name) {
                                com.sennagiapp.mgaide.ui.home.groupByArtist(library).firstOrNull { it.name == route.name }
                            }
                            if (artist != null) {
                                val currentSong by viewModel.currentSong.collectAsState()
                                val isPlaying by viewModel.isPlaying.collectAsState()
                                com.sennagiapp.mgaide.ui.home.LibraryGroupDetailScreen(
                                    title = artist.name.ifBlank { "未知歌手" },
                                    subtitle = com.sennagiapp.mgaide.ui.home.artistSubtitle(artist),
                                    songs = artist.songs,
                                    cover = artist.cover,
                                    isArtist = true,
                                    onBack = { navController.pop() },
                                    currentKey = currentSong?.stableKey(),
                                    isPlaying = isPlaying,
                                    onPlay = { item, list -> viewModel.playMusic(item, list) },
                                    onLongClick = { musicActionSheetTrigger.value = it },
                                    onMoreClick = { musicActionSheetTrigger.value = it },
                                )
                            } else {
                                com.sennagiapp.mgaide.ui.home.LibraryGroupNotFound(onBack = { navController.pop() })
                            }
                        }
                        entry<Route.PlaylistDetail> { route ->
                            com.sennagiapp.mgaide.ui.home.PlaylistDetailScreen(
                                playlistId = route.id,
                                fallbackName = route.fallbackName,
                                viewModel = viewModel,
                                onBack = { navController.pop() },
                                onShowMusicActions = { item, _ -> musicActionSheetTrigger.value = item },
                            )
                        }
                        entry<Route.ListeningHistory> {
                            com.sennagiapp.mgaide.ui.history.ListeningHistoryScreen(
                                viewModel = viewModel,
                                onBack = { navController.pop() },
                            )
                        }
                        entry<Route.AllListeningStats> {
                            val playbackHistory by viewModel.playbackHistory.collectAsState()
                            val listeningStats by viewModel.listeningStats.collectAsState()
                            LaunchedEffect(Unit) {
                                viewModel.ensurePlaybackHistoryLoaded()
                                viewModel.ensureListeningHistoryLoaded()
                            }
                            com.sennagiapp.mgaide.ui.history.AllListeningStatsScreen(
                                listeningStats = listeningStats,
                                playbackHistory = playbackHistory,
                                onBack = { navController.pop() },
                                viewModel = viewModel,
                            )
                        }
                        entry<Route.FavoritesDetail> {
                            com.sennagiapp.mgaide.ui.home.FavoritesDetailScreen(
                                viewModel = viewModel,
                                onBack = { navController.pop() },
                            )
                        }
                        entry<Route.Settings> { com.sennagiapp.mgaide.ui.settings.SettingsScreen(onBack = { navController.pop() }) }
                        entry<Route.SettingsTheme> { com.sennagiapp.mgaide.ui.settings.SettingsThemeScreen(onBack = { navController.pop() }) }
                        entry<Route.SettingsAudio> { com.sennagiapp.mgaide.ui.settings.SettingsAudioScreen(onBack = { navController.pop() }) }
                        entry<Route.BlockedArtists> { com.sennagiapp.mgaide.ui.settings.BlockedArtistsScreen(onBack = { navController.pop() }) }
                        // 设置 → 音频 → 背屏样式（2026-12-15）：仅小米 17/18 Pro 系列有入口。
                        entry<Route.SettingsRearScreenStyle> {
                            com.sennagiapp.mgaide.ui.settings.SettingsRearScreenStyleScreen(
                                onBack = { navController.pop() },
                            )
                        }
                        entry<Route.SettingsPlaybackStyle> { route ->
                            com.sennagiapp.mgaide.ui.settings.SettingsPlaybackStyleScreen(
                                onBack = { navController.pop() },
                                onOpenDetail = { skin -> navController.push(Route.SettingsPlaybackStyleDetail(skin.name)) },
                            )
                        }
                        entry<Route.SettingsPlaybackStyleDetail> { entry ->
                            val skin = remember(entry.skin) {
                                runCatching { com.sennagiapp.mgaide.ui.player.PlayerSkin.valueOf(entry.skin) }
                                    .getOrDefault(com.sennagiapp.mgaide.ui.player.PlayerSkin.DEFAULT)
                            }
                            com.sennagiapp.mgaide.ui.settings.SettingsPlaybackStyleDetailScreen(skin = skin, onBack = { navController.pop() })
                        }
                        entry<Route.FloatingLyrics> { com.sennagiapp.mgaide.ui.settings.FloatingLyricsScreen(onBack = { navController.pop() }) }
                        entry<Route.SettingsPreferences> { com.sennagiapp.mgaide.ui.settings.SettingsPreferencesScreen(onBack = { navController.pop() }) }
                        entry<Route.SettingsPermissions> { com.sennagiapp.mgaide.ui.settings.SettingsPermissionsScreen(onBack = { navController.pop() }) }
                        entry<Route.SettingsLanguage> { com.sennagiapp.mgaide.ui.settings.SettingsLanguageScreen(onBack = { navController.pop() }) }
                        entry<Route.OpenSourceLicenses> { com.sennagiapp.mgaide.ui.settings.OpenSourceLicensesScreen(onBack = { navController.pop() }) }
                    }

                    // ── 大屏左栏：全 App 唯一一份（MGAide NavGraph 1350-1437 同口径，Mishka 契约）──
                    // 与 NavDisplay 同级、绘制在其之上；页面内容通过 LocalRailContentInset 让位。
                    // 二级页不另建实例：selectedIndex 传 -1，点击条目先弹回主路由再切 tab。
                    if (railMounted) {
                        // 大屏竖屏悬浮侧栏的下层阴影（小米相册抽屉口径）：竖屏让位恒 0、侧栏悬浮盖上，
                        // 给下层淡入压暗阴影，点阴影收起侧栏。横屏并排形态不压暗。
                        if (railState.progress > 0.01f && !isWideScreenLandscape) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = (0.35f * railState.progress).coerceIn(0f, 1f)
                                    }
                                    .background(Color.Black)
                                    .pointerInput(Unit) {
                                        detectTapGestures { railState.expanded = false }
                                    },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .graphicsLayer { translationX = railShiftPx() }
                        ) {
                            com.sennagiapp.mgaide.ui.home.SideNavigationRail(
                                railState = railState,
                                visibleTabs = listOf(0, 1, 2, 3),
                                selectedTabIndex = selectedBottomTabIndex,
                                onTabClick = { tabIndex ->
                                    viewModel.setSelectedBottomTabIndex(tabIndex)
                                    while (navController.backStack.size > 1) navController.pop()
                                    // 竖屏是悬浮抽屉语义，与首页同口径：选中即收起，不挡页面内容
                                    if (!isWideScreenLandscape) railState.expanded = false
                                },
                                // 二级页一律无选中（与 Mishka 一致）
                                selectedIndexOverride = if (currentRoute is Route.Home) null else -1,
                                onSettingsClick = {
                                    if (!isWideScreenLandscape) railState.expanded = false
                                    navController.pushUnique(Route.Settings)
                                },
                                backdrop = sheetBlurBackdrop,
                            )
                        }
                    }
                }

                // ── 共享容器合成器：只在 0 < progress < 1 期间接管绘制 ──
                Box(Modifier.fillMaxSize().zIndex(4.2f)) {
                    val sheetPlayerDark = rememberGlassDarkSurface()
                    val transitionBackdrop = homeScreenBlurBackdrop.value ?: sheetBlurBackdrop
                    PlayerSheetCompositor(
                        state = playerSheetState,
                        shellColor = if (sheetPlayerDark) com.sennagiapp.mgaide.ui.theme.playerScopedMiuixSurface(true)
                        else MiuixTheme.colorScheme.surface,
                        backdrop = transitionBackdrop,
                    )
                }
                PlayerSheetArtworkOverlay(state = playerSheetState, modifier = Modifier.zIndex(4.5f))
                FullScreenPlayerOverlay(
                    state = playerSheetState,
                    viewModel = viewModel,
                    onOpenMusicActionSheet = { musicActionSheetTrigger.value = viewModel.currentSong.value },
                )
                MusicActionSheetOverlay(viewModel = viewModel, hideWhenViewerOpen = false, modifier = Modifier.zIndex(5f))
                if (queueSheetOpen.value) {
                    val queuePlaylist by viewModel.currentPlaylist.collectAsState()
                    val queueCurrentSong by viewModel.displaySong.collectAsState()
                    Box(modifier = Modifier.zIndex(5.5f)) {
                        PlayerQueueSheet(
                            show = queueSheetOpen.value,
                            playlist = queuePlaylist,
                            currentSong = queueCurrentSong,
                            onDismiss = { queueSheetOpen.value = false },
                            onJumpTo = { item -> viewModel.playMusic(item, queuePlaylist) },
                            onMove = { from, to -> viewModel.movePlaylistItem(from, to) },
                            onRemove = { index -> viewModel.removePlaylistItem(index) },
                        )
                    }
                }
                RootOverlayHost(state = rootOverlayState, modifier = Modifier.zIndex(7f))
            }
        }
    }
}

/** 冷启动后等多久才开始静默预热播放界面（等首页入场跑完、用户还没动手的那段空隙）。 */
private const val IDLE_PREWARM_DELAY_MS = 1200L

/** 防重复压栈：目标路由已是栈顶时不重复 push。 */
internal fun NavController?.pushUnique(route: Route) {
    if (this == null) return
    if (backStack.lastOrNull() == route) return
    push(route)
}
