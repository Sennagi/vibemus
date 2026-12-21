package com.sennagiapp.mgaide.ui.home

import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rememberMorphTransitionEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.semantics.*
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassIconButton
import com.sennagiapp.mgaide.ui.components.BottomBarBottomNudge
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetTitleInset
import com.sennagiapp.mgaide.ui.components.NavigationBarMinBottomPadding
import com.sennagiapp.mgaide.ui.components.RootOverlay
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons








import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import coil.imageLoader
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.palette.graphics.Palette
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.repository.BiliLiveRepository
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.ui.mine.MineScreen
import com.sennagiapp.mgaide.ui.mine.MineWidgetMorphTarget
import com.sennagiapp.mgaide.ui.home.LocalRailState
import com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow
import com.sennagiapp.mgaide.ui.home.rememberIsRailWideScreen
import com.sennagiapp.mgaide.ui.tools.ResourceScreen
import com.sennagiapp.mgaide.ui.settings.rememberHideToolsPageState
import com.sennagiapp.mgaide.ui.settings.rememberYhFmEnabledState
import com.sennagiapp.mgaide.update.awaitDownloadedApkUri
import com.sennagiapp.mgaide.update.launchApkInstaller
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.AppIcons
// 收藏内容失效提醒（2026-11-17 用户口径：失效时弹窗问一次是否移除）
import com.sennagiapp.mgaide.ui.components.InvalidFavoritesDialog
import com.sennagiapp.mgaide.ui.components.MgBottomBarItem
import com.sennagiapp.mgaide.ui.components.MiniPlayer
import android.os.Build
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberScreenBackdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex


import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.nav.LocalQueueSheetOpen
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.components.playback.playerSheetDragGesture
import com.sennagiapp.mgaide.ui.search.UnifiedSearchResultsContent
import com.sennagiapp.mgaide.ui.dynamic.DynamicScreen
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.SearchSection
import com.sennagiapp.mgaide.ui.search.SearchResultItem
import com.sennagiapp.mgaide.ui.search.SearchResultDetailScreen
import com.sennagiapp.mgaide.ui.search.searchMineEntries
import com.sennagiapp.mgaide.ui.search.searchToolEntries
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.data.search.SearchPrefs
import androidx.core.graphics.createBitmap
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider


import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/**
 * 大屏侧栏内容位移：在布局阶段读动画 inset(px)，动态缩窄内容宽度（右缘贴屏幕右边），
 * 不触发重组合，避免侧栏滑入/滑出动画掉帧（替代 padding(start = animatedDp) 的重组合+重测）。
 */
/** 退场模糊的扩图层留边：要大于最大模糊半径，模糊才有扩散空间不被裁。 */
private val DOCK_BLUR_HALO = 56.dp

/**
 * 退场模糊（底栏 / mini 播放器共用）。
 *
 * 为什么不直接用 `graphicsLayer { renderEffect = BlurEffect(...) }`：
 * BlurEffect 只作用于**节点自身边界**内，模糊向外扩散的部分会被硬裁成直边。
 * 而用 padding 撑大节点再扣回尺寸的做法，对 62dp 高的底栏/mini 行不通 ——
 * 2×56dp 的 halo 远大于自身高度，扣减后得到负尺寸，直接抛
 * `IllegalStateException: Size(472 x -97) is out of range`（2026-11-22 闪退）。
 *
 * 所以改用官方顶栏那套：`drawWithCache` 里手动录一层带 halo 的 GraphicsLayer，
 * 对图层做模糊后画回原位 —— 布局尺寸完全不变，模糊也不会被裁。
 */
/**
 * 退场效果（底栏 / mini 播放器共用）：模糊 + 缩放 + 淡出，**全部在一个节点内完成**。
 *
 * 关键约束：只能有一层会建离屏层的修饰符。
 * `graphicsLayer` 的 alpha / scale 各自都会建离屏层，而离屏层按节点边界采样 ——
 * 模糊和 dropShadow 都画在边界之外，叠两层就一定会被裁
 * （这就是之前「halo 加了也没用」「只有动画中才切」的原因）。
 *
 * 做法：只用一个 graphicsLayer（承载 alpha/scale，走 Compose 原生语义，
 * 动画路径与最初完全一致），模糊用 drawWithContent 在**同一节点**里自绘，
 * 且先按 halo 扩画布再模糊，避免 RenderEffect 按边界采样裁掉扩散部分。
 */
internal fun Modifier.dockFadeBlur(
    progress: () -> Float,
    blurPx: () -> Float,
    scale: () -> Float,
    originY: Float = 1f,
    originX: (nodeWidth: Int) -> Float = { 0.5f },
): Modifier = this.drawWithCache {
    val halo = DOCK_BLUR_HALO.toPx().toInt().coerceAtLeast(0)
    val nodeW = size.width.toInt()
    val nodeH = size.height.toInt()
    val layerSize = IntSize(nodeW + halo * 2, nodeH + halo * 2)
    val layer = obtainGraphicsLayer()
    onDrawWithContent {
        val p = progress()
        val blur = blurPx()
        val sc = scale()
        if (p <= 0.001f && blur <= 0.5f && sc >= 0.999f) {
            drawContent()
        } else {
            // ⚠️ 这里**绝对不能**再挂 graphicsLayer。
            //
            // 本节点若带 graphicsLayer，它就是一个 RenderNode，drawWithContent 的
            // 绘制范围被限制在节点边界内 —— 下面 translate(-halo) 想画到外面的部分
            // 会被这层 RenderNode 直接裁掉，halo 等于白留。
            // （2026-11-22 反复「加了 halo 还是切」的真正原因：dockFadeBlur 内部
            //  自己挂了一个 graphicsLayer 做 alpha/scale。）
            //
            // 所以 alpha / scale / 模糊**全部**交给这一层 GraphicsLayer：
            // 没有中间 RenderNode，画到节点外的 halo 能真正显示出来。
            layer.record(density = this@drawWithCache, size = layerSize) {
                translate(halo.toFloat(), halo.toFloat()) { this@record.drawContent() }
            }
            layer.alpha = (1f - p).coerceIn(0f, 1f)
            if (blur > 0.5f) layer.renderEffect = BlurEffect(blur, blur, TileMode.Decal)
            // 用 GraphicsLayer 自带的 pivotOffset，**不要手算 translation**。
            //
            // GraphicsLayer 的 translation 是缩放之后叠加的位移，语义与
            // `graphicsLayer { transformOrigin + scale }`（绕锚点缩放）不同 ——
            // 之前用 `translation = pivot × (1 - s)` 去模拟，算出来的偏移方向
            // 与真实锚点不一致，表现为「往右下角收」（2026-11-22 用户反馈）。
            //
            // pivotOffset 是图层内像素坐标：横向 = halo + 节点宽 × originX（默认居中），
            // 纵向 = halo + 节点高 × originY（节点在图层里的偏移就是 halo）。
            // originX 用 lambda：编辑底栏这类「整屏宽定位层里只放一枚胶囊」的节点，
            // 胶囊并不在节点正中，缩放锚点要对准胶囊自身的中线（见 MgEditBottomBarContainer）。
            layer.pivotOffset = Offset(
                halo + nodeW * originX(nodeW).coerceIn(0f, 1f),
                halo + nodeH * originY,
            )
            layer.scaleX = sc
            layer.scaleY = sc
            translate(-halo.toFloat(), -halo.toFloat()) { drawLayer(layer) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: MusicViewModel = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel,
    quizDone: Boolean = true,
    onQuizCompleted: () -> Unit = {}
) {
    val context = LocalContext.current
    val navController = LocalNavController.current

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    // ViewModel 是唯一真相源：composition 被 NavDisplay depth-cull 销毁后重建时，
    // bottomPagerState 的 rememberSaveable 恢复值可能与 ViewModel 不一致，
    // 因此 selectedBottomTabIndex 必须只从 ViewModel 读取，绝不被 pager 反向覆盖
    val selectedBottomTabIndex by viewModel.selectedBottomTabIndexState.collectAsState()
    val expandButtonVisible by viewModel.expandButtonVisibleState.collectAsState()
    // 小部件编辑态：左上角那颗 84×40 的「+」胶囊会与展开侧栏按钮抢同一块位置，
    // 悬浮按钮在更上层（zIndex 3），胶囊盖不住它 —— 编辑态直接让出（2026-11-12 用户口径）。
    val mineWidgetEditing by viewModel.mineWidgetEditingState.collectAsState()
    var librarySubTabIndex by remember { mutableIntStateOf(0) }
    var libraryEditMode by rememberSaveable { mutableStateOf(false) }
    var librarySelectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var librarySelectedItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    // 歌曲详情弹窗的触发：**直接读写全局触发器**，弹窗本体已上移到 NavGraph 层
    // （MusicActionSheetOverlay）渲染 —— 必须排在播放界面之上才不会被它盖住。
    // 用委托保留同名变量，8 处调用点无需改动。
    val musicActionSheetTrigger = LocalMusicActionSheetTrigger.current
    var selectedMusicItem by musicActionSheetTrigger
    // 歌曲冷藏弹窗触发器（弹窗本体挂 NavGraph 层，两个入口共用）
    val coldStorageTrigger = com.sennagiapp.mgaide.nav.LocalColdStorageTrigger.current
    var selectedMusicList by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    // MusicActionSheet 来源：true=音乐收藏页（显示置顶按钮），false=其他列表页
    var musicActionFromFavorites by remember { mutableStateOf(false) }
    // 音乐收藏页：长按底栏"编辑"后自增，触发详情页进入多选编辑模式
    var favoritesEnterEditSignal by remember { mutableStateOf(0) }
    var favoritesEditMode by rememberSaveable { mutableStateOf(false) }
    // 歌单详情页编辑态（与 favoritesEditMode 同口径）：并入 bottomBarDockTarget，驱动 mini 联动退场
    var playlistEditMode by remember { mutableStateOf(false) }
    val yhFmEnabled = rememberYhFmEnabledState().value
    val hideToolsPageEnabled = rememberHideToolsPageState().value
    val showToolsPage = !hideToolsPageEnabled

    val biliLivePrefs = remember(context) { context.getSharedPreferences(BiliLiveMonitorService.PrefsName, Context.MODE_PRIVATE) }
    var biliLiveUid by remember {
        mutableStateOf(
            biliLivePrefs.getString(BiliLiveMonitorService.KeyUid, null)
                .orEmpty()
                .trim()
                .ifBlank { "11073" }
        )
    }
    // 2026-12-14 用户「我并没有看到首页弹窗生效」：这个开关默认是关的，又藏在「工具 → 直播监控」里，
    // 用户不知道有它、也不会专门去开 —— 等于功能形同虚设。改为**默认开启**：直播提醒的语义就是
    // 「有直播时提醒」，默认关掉没有意义；工具页的开关保留，想关的人随时能关。
    // 已显式设置过的用户不受影响（prefs 里有值就不会走默认）。
    var homePopupEnabled by remember { mutableStateOf(biliLivePrefs.getBoolean("home_entry_enabled", true)) }

    DisposableEffect(biliLivePrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            when (key) {
                BiliLiveMonitorService.KeyUid -> {
                    biliLiveUid =
                        p.getString(BiliLiveMonitorService.KeyUid, null)
                            .orEmpty()
                            .trim()
                            .ifBlank { "11073" }
                }

                "home_entry_enabled" -> {
                    homePopupEnabled = p.getBoolean("home_entry_enabled", true)
                }
            }
        }
        biliLivePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { biliLivePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val biliHttpClient = remember { AppHttp.client }
    val biliRepo = remember(biliHttpClient) { BiliLiveRepository(biliHttpClient) }

    val updatePrefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    // 动态页未读角标（2026-12-14）：已读记录与底栏数量
    remember(context) { com.sennagiapp.mgaide.data.dynamic.DynamicReadStore.init(context.applicationContext) }
    val dynamicUnread by com.sennagiapp.mgaide.data.dynamic.DynamicReadStore.unreadCount.collectAsState()
    var updateHomePromptEnabled by remember {
        mutableStateOf(updatePrefs.getBoolean("update_home_prompt_enabled", true))
    }
    var updateIdleDownloadEnabled by remember {
        mutableStateOf(updatePrefs.getBoolean("update_idle_download_enabled", false))
    }
    DisposableEffect(updatePrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            when (key) {
                "update_home_prompt_enabled" -> updateHomePromptEnabled = p.getBoolean(key, true)
                "update_idle_download_enabled" -> updateIdleDownloadEnabled = p.getBoolean(key, false)
            }
        }
        updatePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { updatePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val updateHttpClient = remember { AppHttp.client }
    var latestAndroidUpdate by remember { mutableStateOf<HomeUpdateLogEntry?>(null) }
    var showUpdatePromptSheet by rememberSaveable { mutableStateOf(false) }
    var updatePromptShownThisLaunch by remember { mutableStateOf(false) }

    val updateInstallScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // 更新检查推迟到首屏稳定后，避免与 UI 初始化竞争
        delay(1500)
        runCatching { fetchLatestAndroidUpdate(updateHttpClient) }
            .onSuccess { latestAndroidUpdate = it }
    }

    val currentVersionKey = remember { parseVersionKey(BuildConfig.VERSION_NAME) }
    val latestVersionKey = remember(latestAndroidUpdate?.version) { parseVersionKey(latestAndroidUpdate?.version.orEmpty()) }
    val hasUpdate = latestAndroidUpdate != null && latestVersionKey > currentVersionKey

    LaunchedEffect(updateHomePromptEnabled, latestAndroidUpdate?.version) {
        val entry = latestAndroidUpdate ?: return@LaunchedEffect
        if (!updateHomePromptEnabled) return@LaunchedEffect
        if (!hasUpdate) return@LaunchedEffect
        if (updatePromptShownThisLaunch) return@LaunchedEffect
        updatePromptShownThisLaunch = true
        showUpdatePromptSheet = true
    }

    LaunchedEffect(updateIdleDownloadEnabled, latestAndroidUpdate?.version) {
        val entry = latestAndroidUpdate ?: return@LaunchedEffect
        if (!updateIdleDownloadEnabled) return@LaunchedEffect
        if (!hasUpdate) return@LaunchedEffect
        val kind = entry.linktype?.trim().orEmpty().lowercase()
        val url = entry.link?.let(::normalizeHttpUrl)
        if (kind != "down" || url.isNullOrBlank()) return@LaunchedEffect
        if (!isWifiConnected(context)) return@LaunchedEffect
        val downloaded = updatePrefs.getString("update_auto_download_version", null)
        if (downloaded == entry.version) return@LaunchedEffect
        enqueueUpdateDownload(context, url, extractVersionNumber(entry.version))
        updatePrefs.edit().putString("update_auto_download_version", entry.version).apply()
    }

    var showBiliLiveSheet by remember { mutableStateOf(false) }
    var biliLiveSheetAutoDismissSignal by remember { mutableIntStateOf(0) }
    var pendingBiliLiveReset by remember { mutableStateOf(false) }
    var shownBiliLiveRoomId by remember { mutableStateOf(0L) }
    var biliLiveRoomId by remember { mutableStateOf(0L) }
    var biliLiveLiveStatus by remember { mutableIntStateOf(0) }
    var biliLiveCoverUrl by remember { mutableStateOf<String?>(null) }
    var biliLivePlayUrl by remember { mutableStateOf<String?>(null) }
    var biliLivePlayFallbackUrl by remember { mutableStateOf<String?>(null) }
    var biliLiveAvatarUrl by remember { mutableStateOf<String?>(null) }
    var biliLivePlayUrlRefreshSignal by remember { mutableIntStateOf(0) }
    // 音频页右上角那颗 UP 主头像被点击时自增：走「手动打开直播提醒弹窗」这条独立路径
    var manualBiliLiveSheetSignal by remember { mutableIntStateOf(0) }

    val shouldPollBiliLive by remember(homePopupEnabled, selectedBottomTabIndex) {
        derivedStateOf { homePopupEnabled && selectedBottomTabIndex == 0 }
    }

    LaunchedEffect(biliLiveUid) {
        val uid = biliLiveUid.trim().toLongOrNull()
        if (uid == null || uid <= 0L) {
            biliLiveAvatarUrl = null
            return@LaunchedEffect
        }

        val cached = biliLivePrefs.getString(BiliLiveMonitorService.KeyAvatarUrl, null).orEmpty().trim()
        var resolved = cached.takeIf { it.isNotBlank() }

        val delays = longArrayOf(0L, 600L, 1800L)
        for (d in delays) {
            if (d > 0L) delay(d)
            val fetched = runCatching { biliRepo.fetchUserAvatarUrl(uid) }.getOrNull().orEmpty().trim()
            if (fetched.isNotBlank()) {
                resolved = fetched
                biliLivePrefs.edit().putString(BiliLiveMonitorService.KeyAvatarUrl, fetched).apply()
                break
            }
        }

        biliLiveAvatarUrl = resolved
    }

    LaunchedEffect(shouldPollBiliLive, biliLiveUid) {
        if (!shouldPollBiliLive) return@LaunchedEffect
        while (isActive) {
            val uid = biliLiveUid.trim().toLongOrNull()
            if (uid != null && uid > 0L) {
                val status = runCatching { biliRepo.fetchRoomStatus(uid) }.getOrNull()
                if (status != null) {
                    biliLiveLiveStatus = status.liveStatus
                    if (status.roomId > 0L) {
                        biliLiveRoomId = status.roomId
                    }
                    biliLiveCoverUrl = status.coverUrl
                    status.coverUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        val req =
                            ImageRequest.Builder(context)
                                .data(url)
                                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                                .addHeader("Referer", "https://live.bilibili.com/")
                                .addHeader("Origin", "https://live.bilibili.com")
                                .build()
                        context.imageLoader.enqueue(req)
                    }

                    if (status.liveStatus == 1) {
                        val rid = status.roomId
                        if (rid > 0L && shownBiliLiveRoomId != rid && !showBiliLiveSheet) {
                            pendingBiliLiveReset = false
                            biliLiveSheetAutoDismissSignal = 0
                            shownBiliLiveRoomId = rid
                            showBiliLiveSheet = true
                            biliLivePlayUrl = null
                            biliLivePlayFallbackUrl = null
                            biliLivePlayUrlRefreshSignal += 1
                        }
                    } else {
                        shownBiliLiveRoomId = 0L
                        if (showBiliLiveSheet && pendingBiliLiveReset) {
                            biliLiveSheetAutoDismissSignal += 1
                        }
                    }
                } else {
                    biliLiveLiveStatus = 0
                    if (showBiliLiveSheet && pendingBiliLiveReset) {
                        biliLiveSheetAutoDismissSignal += 1
                    }
                }
            }
            delay(15000)
        }
    }

    val shouldFetchBiliLivePlayUrls by remember(showBiliLiveSheet, biliLiveRoomId, biliLiveLiveStatus) {
        derivedStateOf { showBiliLiveSheet && biliLiveRoomId > 0L && (biliLiveLiveStatus == 1 || biliLiveLiveStatus == 2) }
    }

    LaunchedEffect(shouldFetchBiliLivePlayUrls, biliLiveRoomId, biliLivePlayUrlRefreshSignal) {
        if (!shouldFetchBiliLivePlayUrls || biliLiveRoomId <= 0L) {
            biliLivePlayUrl = null
            biliLivePlayFallbackUrl = null
            return@LaunchedEffect
        }
        val urls = runCatching { biliRepo.fetchLivePlayUrls(roomId = biliLiveRoomId, qn = 80) }.getOrNull()
        biliLivePlayUrl = urls?.primaryUrl
        biliLivePlayFallbackUrl = urls?.fallbackUrl
    }

    // 音频页右上角那颗 UP 主头像 → 手动打开「直播提醒」弹窗。
    //
    // 2026-11-25 用户要求「点击可以触发那个直播提醒弹窗」。不复用上面那条自动弹出的路径：
    // 自动那条要求「开了首页入口 + 正停在首页」才会轮询，手动点击必须随时能用；
    // 而且要先拉一次最新状态，否则弹出来的是上次轮询留下的旧封面、旧开播状态。
    // 顺手把 shownBiliLiveRoomId 记上，免得关掉之后下一轮轮询又把它当成「刚开播」再弹一次。
    LaunchedEffect(manualBiliLiveSheetSignal) {
        if (manualBiliLiveSheetSignal <= 0) return@LaunchedEffect
        val uid = biliLiveUid.trim().toLongOrNull() ?: return@LaunchedEffect
        if (uid <= 0L) return@LaunchedEffect
        val status = runCatching { biliRepo.fetchRoomStatus(uid) }.getOrNull()
            ?: return@LaunchedEffect
        biliLiveLiveStatus = status.liveStatus
        if (status.roomId > 0L) {
            biliLiveRoomId = status.roomId
            shownBiliLiveRoomId = status.roomId
        }
        biliLiveCoverUrl = status.coverUrl
        pendingBiliLiveReset = false
        biliLiveSheetAutoDismissSignal = 0
        biliLivePlayUrl = null
        biliLivePlayFallbackUrl = null
        biliLivePlayUrlRefreshSignal += 1
        showBiliLiveSheet = true
    }

    val tabs = remember(yhFmEnabled) {
        val recommend = tr("推荐", ja = "おすすめ", en = "For you", hk = "推薦")
        val library = tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")
        val material = tr("素材", ja = "素材", en = "Assets", hk = "素材")
        if (yhFmEnabled) listOf(recommend, "FM", library, material) else listOf(recommend, library, material)
    }
    val fmTabIndex = if (yhFmEnabled) 2 else -1
    val materialTabIndex = if (yhFmEnabled) 3 else 2

    val searchTabs = remember(yhFmEnabled) {
        val library = tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")
        val material = tr("素材", ja = "素材", en = "Assets", hk = "素材")
        if (yhFmEnabled) listOf(library, "FM", material) else listOf(library, material)
    }
    val materialSearchTabIndex = searchTabs.lastIndex
    val fmSearchTabIndex = if (yhFmEnabled) 1 else -1
    var searchSelectedTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(yhFmEnabled) {
        if (!yhFmEnabled) {
            if (selectedTabIndex == 2) selectedTabIndex = 1
            if (selectedTabIndex == 3) selectedTabIndex = 2
            if (searchSelectedTabIndex == 1) searchSelectedTabIndex = 0
            if (searchSelectedTabIndex == 2) searchSelectedTabIndex = 1
        } else {
            if (selectedTabIndex == 2) selectedTabIndex = 3
            if (searchSelectedTabIndex == 1) searchSelectedTabIndex = 2
        }
    }

    LaunchedEffect(showToolsPage) {
        if (!showToolsPage && selectedBottomTabIndex == 1) viewModel.setSelectedBottomTabIndex(0)
    }
    
    // List States
    val homeListState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }
    val materialListState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }
    val libraryListState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }
    val searchListState = remember {
        LazyListState()
    }
    // 玻璃搜索浮层自己的列表状态：与旧搜索 tab 的 searchListState 分开，
    // 否则两边滚动位置互相打架（浮层关闭后再开 tab 会停在上次的偏移）。
    val glassSearchListState = remember {
        LazyListState()
    }
    val toolsGridState = rememberSaveable(saver = LazyGridState.Saver) {
        LazyGridState()
    }
    val mineGridState = rememberSaveable(saver = LazyGridState.Saver) {
        LazyGridState()
    }

    // Top Bar Visibility State
    var isTopBarVisible by remember { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Detect scroll direction
                if (available.y < -5f) { // Scrolling Up (Finger moves up, content moves down)
                    isTopBarVisible = false
                } else if (available.y > 5f) { // Scrolling Down (Finger moves down, content moves up)
                    isTopBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    if (showBiliLiveSheet) {
        // 2026-12-14 用户「首页 4 个页面都不见有弹窗」：诊断确认 sheet=true（已触发）但界面看不到。
        // 根因：弹窗原来直接写在 HomeScreen 里**就地绘制**，整棵子树在 NavDisplay 之内，
        // 被左栏 / 底栏 / 迷你播放器等 NavGraph 层的 zIndex 浮层压在下面。
        // 修法与下方「常识测试弹窗」同一套：渲染上浮到根级浮层通道（RootOverlay → RootOverlayHost，z = 7）。
        // 弹窗状态仍留在本页面，只是**渲染**上浮。
        RootOverlay {
            BiliLiveHomeReminderSheet(
            coverUrl = biliLiveCoverUrl,
            roomId = biliLiveRoomId,
            liveStatus = biliLiveLiveStatus,
            playUrl = biliLivePlayUrl,
            playFallbackUrl = biliLivePlayFallbackUrl,
            autoDismissSignal = biliLiveSheetAutoDismissSignal,
            onDismissRequest = {
                showBiliLiveSheet = false
                biliLivePlayUrl = null
                biliLivePlayFallbackUrl = null
                if (pendingBiliLiveReset) {
                    pendingBiliLiveReset = false
                    shownBiliLiveRoomId = 0L
                    biliLiveLiveStatus = 0
                }
            }
            )
        }
    }

    var showQuizReminder by remember { mutableStateOf(false) }
    LaunchedEffect(quizDone) {
        if (!quizDone) {
            showQuizReminder = true
        }
    }

    if (showQuizReminder && !quizDone) {
        // 2026-12-03 用户「使用常识测试的弹窗在大屏时的层级要超过左侧栏，就像播放列表弹窗一样」：
        // HomeScreen 的整棵子树在 NavDisplay 之内，而左栏（SideNavigationRail）是 NavGraph 里
        // 与 NavDisplay **同级**的兄弟节点、靠绘制顺序压在页面之上 —— 所以写在页面里的弹窗
        // 天然被左栏盖住一条。
        //
        // 修法走现成的根级浮层通道（[RootOverlay] → NavGraph 末尾的 RootOverlayHost，
        // z = 7，高于左栏与所有 zIndex 浮层），与顶栏玻璃下拉同一套机制。
        // 弹窗自己的状态（showQuizReminder）仍留在本页面，只是**渲染**上浮。
        RootOverlay {
            QuizReminderSheet(
                onDismissRequest = { showQuizReminder = false },
                onStartQuiz = {
                    showQuizReminder = false
                    navController?.push(Route.Quiz)
                },
                // 2026-12-02 用户要求「在开始测试按钮上也加一个长按直接完全测试的功能」：
                // 长按 = 跳过答题、直接按已完成处理（写 quiz_version），语义与答题页里
                // 「交卷」按钮的长按一致（那边早就有长按直通）。
                onCompleteDirect = {
                    showQuizReminder = false
                    onQuizCompleted()
                }
            )
        }
    }

    val qukuList by viewModel.qukuList.collectAsState()
    val liveList by viewModel.liveList.collectAsState()
    val sliceList by viewModel.sliceList.collectAsState()
    val materialList by viewModel.materialList.collectAsState()
    val favoritesList by viewModel.favoritesList.collectAsState()
    val fmFavoritesList by viewModel.fmFavoritesList.collectAsState()
    val albumSpeedListenList by viewModel.albumSpeedListenList.collectAsState()
    val exchangedCards by viewModel.exchangedCards.collectAsState()
    val favoritesLoaded by viewModel.favoritesLoaded.collectAsState()
    val playbackHistoryLoaded by viewModel.playbackHistoryLoaded.collectAsState()
    
    val searchResults by viewModel.searchResults.collectAsState()
    var isSearching by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // 搜索页：历史与「搜索设置」里的内容开关只存本机（SearchPrefs）。
    // 实时搜索常开，输入即出结果；用户点了结果/查看全部即使没回车也记一条历史。
    var searchHistory by remember { mutableStateOf(SearchPrefs.history(context)) }
    var searchScopes by remember { mutableStateOf(SearchPrefs.enabledScopes(context)) }
    var showClearSearchHistoryDialog by remember { mutableStateOf(false) }
    // 搜索历史胶囊的「待删除」态提到页面根：退出判定要覆盖整页（顶栏输入框、底栏、其它板块的
    // 空白都算「点别处」），而不是只在搜索首页这一块里生效（2026-11-17 用户口径）。
    val searchHistoryDeleting = remember { mutableStateOf<String?>(null) }
    val searchHistoryChipsBounds = remember { mutableStateOf<Rect?>(null) }
    val recordSearchHistory: () -> Unit = {
        val text = searchQuery.trim()
        if (text.isNotEmpty()) searchHistory = SearchPrefs.record(context, text)
    }
    var searchTopBarHeight by remember { mutableStateOf(100.dp) }
    var searchExpanded by remember { mutableStateOf(false) }
    var categorizedSearchResults by remember { mutableStateOf(viewModel.searchAll("")) }
    val toolSearchEntriesState = remember(searchQuery) { searchToolEntries(searchQuery) }
    val mineSearchEntriesState = remember(searchQuery) { searchMineEntries(searchQuery) }
    // 玻璃搜索浮层（miuix 官方 GlassSearchOverlay，整页覆盖）的查询词：
    // 独立于旧搜索 tab 的 searchQuery，两边互不干扰。
    var glassSearchQuery by rememberSaveable { mutableStateOf("") }
    // 搜索记录的「待删除」态（长按胶囊变红「删除」，再点一下删掉这一条）
    val glassSearchHistoryDeleting = remember { mutableStateOf<String?>(null) }
    // 玻璃搜索浮层的检索结果：与旧 tab 那套完全同源（同一个 searchAll / 同一批索引），
    // 但各自持有状态 —— 浮层与 tab 可以同时存在，共用一个变量会互相覆盖。
    var glassCategorizedResults by remember { mutableStateOf(viewModel.searchAll("")) }
    val glassToolEntries = remember(glassSearchQuery) { searchToolEntries(glassSearchQuery) }
    val glassMineEntries = remember(glassSearchQuery) { searchMineEntries(glassSearchQuery) }
    LaunchedEffect(glassSearchQuery) {
        withContext(Dispatchers.Default) {
            glassCategorizedResults = viewModel.searchAll(glassSearchQuery)
        }
    }
    LaunchedEffect(glassCategorizedResults) {
        glassSearchListState.scrollToItem(0, 0)
    }
    LaunchedEffect(searchQuery) {
        withContext(Dispatchers.Default) {
            categorizedSearchResults = viewModel.searchAll(searchQuery)
        }
    }
    LaunchedEffect(categorizedSearchResults) {
        searchListState.scrollToItem(0, 0)
    }
    var showSearchSortSheet by remember { mutableStateOf(false) }
    var searchSortMode by rememberSaveable { mutableStateOf(MusicLibrarySortMode.DateDesc) }

    val displayedSearchResults = remember(searchResults, searchSortMode, searchSelectedTabIndex, yhFmEnabled) {
        val filtered = when (searchSelectedTabIndex) {
            0 -> searchResults.filter { !viewModel.isMaterial(it) && !viewModel.isFM(it) }
            fmSearchTabIndex -> searchResults.filter { viewModel.isFM(it) }
            materialSearchTabIndex -> searchResults.filter { viewModel.isMaterial(it) }
            else -> searchResults
        }

        when (searchSortMode) {
            MusicLibrarySortMode.AddedTimeDesc -> filtered.asReversed()
            MusicLibrarySortMode.AddedTimeAsc -> filtered
            MusicLibrarySortMode.DateDesc ->
                filtered.sortedByDescending { musicDateSortKey(it.date) }
            MusicLibrarySortMode.DateAsc ->
                filtered.sortedBy { musicDateSortKey(it.date) }
            MusicLibrarySortMode.TitleAsc ->
                filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            MusicLibrarySortMode.TitleDesc ->
                filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
        }
    }

    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val currentSong by viewModel.displaySong.collectAsState()
    // 迷你播放器滑动提示用：当前曲目的前后各一首
    val playlistForMini by viewModel.currentPlaylist.collectAsState()
    val miniPlaylistIndex = remember(playlistForMini, currentSong) {
        playlistForMini.indexOfFirst { it.stableKey() == currentSong?.stableKey() }
    }
    val previousOfCurrent = if (miniPlaylistIndex > 0) playlistForMini[miniPlaylistIndex - 1] else null
    val nextOfCurrent = if (miniPlaylistIndex >= 0 && miniPlaylistIndex < playlistForMini.lastIndex) {
        playlistForMini[miniPlaylistIndex + 1]
    } else null
    val isPlaying by viewModel.isPlaying.collectAsState()
    val detectedCard by viewModel.detectedCard.collectAsState()

    // 播放界面过渡状态与 NavGraph 主壳共享：迷你播放器与播放界面分属两棵宿主子树
    // （前者在 NavDisplay 内的 HomeScreen 中，后者在 NavDisplay 之上），
    // 只有共享同一个状态对象，PlayerSheetCompositor 才能把两边的离屏图层合成起来。
    val playerSheet = LocalPlayerSheetTransition.current

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp
    // 2026-12-05 用户「从横屏恢复到竖屏时，底栏有概率会缩短」：
    // 本项目 MainActivity 自己处理旋转（configChanges），基于 Configuration 的判据在
    // 应用内强制方向/旋转后**不保证重发**（详见 rememberIsPhoneLandscapeLive 的注释）——
    // 残留横屏值时 isWideScreen 误判 true，底栏/搜索钮误走宽屏变体。
    // 与播放界面同一套修法：读 LocalWindowInfo.containerSize（窗口像素，父级一重排就变）
    // 实时换算，语义保持与 screenWidthDp ≥600 完全一致（当前窗口宽 ≥600dp），
    // 只是数据源换成实时的 —— 手机横屏仍走宽屏变体，竖屏恢复后立即回正。
    val density = LocalDensity.current
    val windowSizePx = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val windowWidthDp = with(density) { windowSizePx.width.toDp() }
    val windowHeightDp = with(density) { windowSizePx.height.toDp() }
    val isWideScreen = windowWidthDp >= 600.dp
    // 2026-11-29：手机横屏时 `screenWidthDp >= 600` 恒为 true，会把手机当成平板 ——
    // 于是大屏内容排布、左栏让位全按平板走。统一判据见 rememberIsWideUi()（短边 ≥ 600dp）。
    val isPhoneLandscape = com.sennagiapp.mgaide.ui.home.rememberIsPhoneLandscape()
    // 2026-12-11 用户「手机横屏时，右上角不需要出现搜索按钮」：
    // 顶栏右上角那颗搜索按钮原本按 isWideScreen（窗口宽≥600dp）显示 —— 手机横屏必然命中，
    // 于是手机横屏也冒出一颗。实机口径：手机横屏走 [MgLandscapeBottomBar]，搜索已在
    // 右下角 mini 旁那颗；右上角那颗只在**平板**（非手机横屏）才该有。
    // isWideScreen 是组合期快照（可能残留在横屏旧值），这里用实时判据取反，旋转即翻转。
    val isPhoneLandscapeLive = com.sennagiapp.mgaide.ui.home.rememberIsPhoneLandscapeLive()
    val isWideUi = com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    // isWideScreenPortrait 判据已随 8.6.642 移除：竖屏悬浮语义下唯一需要让位的只有横屏
    val isWideScreenLandscape = isWideScreen && windowHeightDp < windowWidthDp
    val screenHeightPx = with(density) { screenHeight.toPx() }
    val screenWidthPx = with(density) { screenWidth.toPx() }

    val screenCornerRadius = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        // WindowInsets.getRoundedCorner(int) 是 API 31+ (Android 12+) 方法，
        // 在 Android 11 及以下会抛出 NoSuchMethodError (Error 类型，不会被 catch(Exception) 捕获)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val windowMetrics = windowManager.currentWindowMetrics
                val insets = windowMetrics.windowInsets
                @SuppressLint("WrongConstant")
                insets.getRoundedCorner(0)?.radius?.toFloat() ?: 0f
            } catch (_: Exception) {
                0f
            }
        } else {
            0f
        }
    }

    val coroutineScope = rememberCoroutineScope()

    var showFavoritesMorphDetail by remember { mutableStateOf(false) }
    var favoritesCardBounds by remember { mutableStateOf<Rect?>(null) }
    var favoritesCardSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    // 歌单详情页一镜到底（2026-12-15）：从「我的」页音频分区的歌单卡片点开
    var showPlaylistMorphDetail by remember { mutableStateOf(false) }
    var playlistMorphId by remember { mutableStateOf("") }
    var playlistMorphName by remember { mutableStateOf("") }
    var playlistCardBounds by remember { mutableStateOf<Rect?>(null) }
    var playlistCardSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    // 听歌记录页一镜到底（2026-10-28 用户要求与我的收藏页同款形变过渡）
    var showListeningHistoryMorph by remember { mutableStateOf(false) }
    var listeningHistoryCardBounds by remember { mutableStateOf<Rect?>(null) }
    var listeningHistoryCardSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    var showAlbumMorphDetail by remember { mutableStateOf(false) }
    var albumCardBounds by remember { mutableStateOf<Rect?>(null) }
    var albumCardSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    // 音乐库方块 → 分类列表页的一镜到底（2026-11-28 用户「你把动画改成和专辑速听一样的
    // 一镜到底吧」）：方块本身就是源卡，几何/快照/放行闸门全部复用专辑速听那套引擎。
    var showCategoryMorph by remember { mutableStateOf(false) }
    var categoryMorphBounds by remember { mutableStateOf<Rect?>(null) }
    var categoryMorphSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    var searchResultDetailQuery by remember { mutableStateOf("") }
    // 被「查看更多」展开的搜索板块 id：卡片据此在原位做 alpha 0 占位（一镜到底不留残影）
    var searchResultDetailSectionId by remember { mutableStateOf<String?>(null) }
    var showSearchResultDetail by remember { mutableStateOf(false) }
    var searchResultDetailTitle by remember { mutableStateOf("") }
    var searchResultDetailItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    var searchResultDetailExtraItems by remember { mutableStateOf<List<SearchResultItem>?>(null) }
    var searchResultDetailEntryList by remember { mutableStateOf<List<SearchResultItem>?>(null) }
    var searchResultDetailCardBounds by remember { mutableStateOf<Rect?>(null) }
    var searchResultDetailCardSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    var searchDetailEditMode by remember { mutableStateOf(false) }
    var contentWindowOffsetX by remember { mutableFloatStateOf(0f) }
    // 主内容盒的窗口 Y 偏移：卡片 bounds 是窗口坐标，裁快照/算形变几何都要减掉它
    var contentWindowOffsetY by remember { mutableFloatStateOf(0f) }
    // 一镜到底 morph 动画依赖 GraphicsLayer.record/blur，在 Android 13 以下会触发
    // androidx.core 内部 getRoundedCorner (API 31+) 调用导致闪退，低版本禁用
    val supportsMorph = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    // 「一镜到底」开关（2026-12 用户「在使用偏好的高级材质下新增一镜到底开关。关闭后
    // 专辑速听、动态页、小部件这些用一镜到底动画的页面改用普通的 miuix 过渡动画」）。
    // 只作用于专辑速听 / 动态详情 / 「我的」页小部件三类浮层：关掉后这三处不再录快照、
    // 不再冻结整页，打开函数走 else 分支直接置 show=true，浮层以 MorphPageShell 的
    // 滑入降级（从右滑入 / 滑出 + 半透明底幕）入场，与 miuix 页面切换同一种观感。
    // 收藏 / 歌单 / 听歌记录 / 搜索结果 / 音乐库分类仍只看 supportsMorph，不受此开关影响。
    // 低版本 remember 函数恒为 false，与原本「不支持」的语义一致。
    val morphTransitionEnabled = supportsMorph && rememberMorphTransitionEnabledState().value
    val mainGraphicsLayer = rememberGraphicsLayer()
    // 点击时只把卡片那一块单独录一层再回读（见 captureCardSnapshot），不再整屏回读
    val morphCardCaptureLayer = rememberGraphicsLayer()
    // 页面 chrome（上底栏 / 下底栏）的录制层：整页冻结快照要把它也带上
    val morphChromeCaptureLayer = rememberGraphicsLayer()
    // 形变期间的下层背景：点击后冻结的整页（内容 + chrome）两张纹理，缩放/模糊都只作用在它们
    // 身上，实时页面不再绘制（2026-11-17 照课程表最新版：形变背景快照独立缩放）
    var morphPageSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    var morphChromeSnapshot by remember { mutableStateOf<Bitmap?>(null) }
    val morphBackgroundScale = remember { Animatable(1f) }
    // 展开放行闸门：快照就绪前浮层停在起点卡态（见 LocalMorphPageStarted）
    var morphAnimStarted by remember { mutableStateOf(false) }
    // chrome 层按需录一帧（写 token 才录），不在平时每帧都录整页 chrome
    var morphChromeCaptureToken by remember { mutableIntStateOf(0) }
    var morphChromeRecordedToken by remember { mutableIntStateOf(0) }
    // ── 主内容层同样是「按需录一帧」（2026-11-28 首页流畅度）───────────────
    //
    // 原来 mainGraphicsLayer 在 drawWithContent 里**每帧**都录一次整棵页面树：
    // 每次绘制都要把整屏内容额外光栅化进一张离屏纹理，再画一遍 —— 等于首页常驻
    // 一份「双倍绘制 + 全屏离屏层」的开销。而这张层的唯一用途是点击卡片那一瞬间
    // 截卡片快照做一镜到底，平时完全是白干。
    //
    // 现在改成 token 驱动的按需录制：平时一帧都不录（零开销），
    // 只有真正要截快照前把 token +1、等两帧让它按最新画面录一次，再回读。
    var mainLayerCaptureToken by remember { mutableIntStateOf(0) }
    var mainLayerRecordedToken by remember { mutableIntStateOf(0) }
    // 专辑 / 搜索结果那两张源卡的原位占位（见下方 morphingSourceCard 注释）
    var morphSourceCardHidden by remember { mutableStateOf(false) }
    val managePageBlurRadius = remember { Animatable(0f) }
    val miniPlayerMorphOffsetY = remember { Animatable(0f) }
    // ⚠️ 加固（2026-10-24 用户反馈"大屏有概率 mini 不显示在底部"）：morph 位移的开/关动画
    // 都带 if (!isWideScreen) 守卫，而 isWideScreen（smallestScreenWidthDp≥600）会在
    // 分屏/自由窗口拖拽时跨阈值翻转——手机上打开 morph（offset=48）后窗口拉宽跨 600，
    // 关闭详情时回零动画被守卫跳过，offset 永久悬停 → mini 沉到屏幕底外。
    // 大屏时 morph 位移恒应为 0：无论详情开关都强制归零（渲染层另有同口径双保险）。
    if (isWideScreen) {
        LaunchedEffect(isWideScreen) {
            miniPlayerMorphOffsetY.snapTo(0f)
        }
    }
    // 背景「下沉 + 模糊」保留，但不再作用在**实时页面**上（2026-11-17 用户口径「课程管理页卡片
    // 进子页面的一镜到底很流畅，我们的小组件还是太卡」）。拉课程表最新版对照：它把原始页面在
    // 点击那一帧录成一整屏快照、冻成一张纹理，形变期间只对这张纹理做 0.9 缩放和模糊，实时页面
    // 干脆不画（见 MorphPageBackdrop）。以前我们是每帧缩放并模糊整棵 HomeScreen，等于每帧重建
    // 一层全屏离屏层，正是课程表注释里「整屏离屏层是掉帧第一来源」的东西。

    /**
     * 把主内容层里 [left, top, width, height]（窗口坐标）那块裁成位图。
     *
     * 旧做法是 `mainGraphicsLayer.toImageBitmap()` 整屏回读再 `Bitmap.createBitmap` 软件裁剪：
     * 1080×2400 一帧要光栅化并拷出整屏（约 10MB），正好落在点击那一帧，慢机型明显顿一下。
     * 参考课程表改为只录卡片大小的一层再回读（见 CourseScheduleAppState.openCourseDetail 的
     * retainedDetailLayer）：光栅化面积和回读量都从整屏降到一张卡片，点击帧的开销就压下去了。
     */
    suspend fun captureCardSnapshot(left: Float, top: Float, width: Float, height: Float): Bitmap? =
        try {
            // 录制是 token 驱动的按需模式（见 mainLayerCaptureToken 注释）：
            // 先拍一下令牌、等两帧让主内容盒按当前画面录一次，再回读，
            // 否则读到的会是上一帧甚至空白的层。
            mainLayerCaptureToken++
            withFrameNanos { }
            withFrameNanos { }
            val x = (left - contentWindowOffsetX).toInt().coerceAtLeast(0)
            val y = (top - contentWindowOffsetY).toInt().coerceAtLeast(0)
            val w = width.toInt().coerceAtLeast(1)
                .coerceAtMost((mainGraphicsLayer.size.width - x).coerceAtLeast(1))
            val h = height.toInt().coerceAtLeast(1)
                .coerceAtMost((mainGraphicsLayer.size.height - y).coerceAtLeast(1))
            morphCardCaptureLayer.record(density, LayoutDirection.Ltr, IntSize(w, h)) {
                translate(-x.toFloat(), -y.toFloat()) { drawLayer(mainGraphicsLayer) }
            }
            morphCardCaptureLayer.toImageBitmap().asAndroidBitmap()
        } catch (_: Exception) {
            null
        }

    /**
     * 把 [GraphicsLayer] 的当前内容回读成一张**软件位图**（`ARGB_8888`）。
     *
     * 与直接 `layer.toImageBitmap().asAndroidBitmap()` 的唯一区别：那个交出来的是
     * `Config.HARDWARE` 位图（显存纹理），本函数会再 `copy` 到内存里。
     * 冻结快照应当是一份独立拷贝，不该继续引用 layer 的显存（layer 之后还要重录，
     * 引用同一块存储会让快照内容被改写）；软件位图也便于绘制期间做像素级处理。
     *
     * 回读失败时返回 null，调用方按「拿不到快照」处理，与旧行为一致。
     */
    suspend fun freezeLayerSnapshot(layer: GraphicsLayer): Bitmap? = try {
        val hw = layer.toImageBitmap().asAndroidBitmap()
        // copy(Config.ARGB_8888) 是硬件位图转内存位图的标准做法：内部会走一次 GPU 回读，
        // 比「新建软件位图再用软件 Canvas 画硬件位图」可靠（后者在部分实现上会直接抛）。
        if (hw.config == Bitmap.Config.HARDWARE) hw.copy(Bitmap.Config.ARGB_8888, false) else hw
    } catch (_: Exception) {
        null
    }

    /**
     * 冻结整页快照并放行形变。
     *
     * 必须等浮层先按「起点卡态」上屏、源卡隐藏后的那一帧画完再回读，快照里才不会留着原位卡片、
     * 首帧也不会空洞（照课程表 openCourseDetail：「先上屏卡态，再藏源卡拍快照」）。chrome 层
     * 与内容层各回读一张，绘制时叠在一起。
     */
    suspend fun freezePageAndStartMorph() {
        withFrameNanos { }
        withFrameNanos { }
        // 源卡的原地 alpha 0 占位必须在**读快照之前**压上，否则快照里就留着原位卡片，
        // 形变/预测性返回时四周会露出那块残影（2026-11-11 专辑速听就是这个反馈）。
        //
        // ⚠️ 2026-11-28 修正：这里原来只写了 `showAlbumMorphDetail || showSearchResultDetail`，
        // 音乐库方块那条路径没算进来 —— 它是**直接赋值 false**，会把上面
        // LaunchedEffect(anyMorphSourceActive) 刚置的 true 又抹掉，于是冻页那一帧方块
        // 还是不透明的，快照里就带上了它。用户反馈「预测性返回动画的时候会看到有原控件
        // 留在原位」，根因就是这一行。
        // 现在按「哪条路径正在 morph」逐个列全，不再靠猜。
        // 注：「我的」页小部件与动态详情页不在此列 —— 它们的源卡由各自列表按目标逐卡
        // 隐藏（MineScreen 的 mineMorphWidget / DynamicScreen 的 morphingItemId），
        // 本函数定义在那些状态声明之前，也访问不到它们。
        morphSourceCardHidden = showAlbumMorphDetail ||
            showSearchResultDetail ||
            showCategoryMorph
        withFrameNanos { }
        // 主内容层是 token 驱动的按需录制（平时不录），冻页前补拍一次令牌，
        // 保证这张整页快照录的是「源卡已藏起来之后」的最新一帧。
        // 等两帧与 captureCardSnapshot 同口径：第一帧完成 record，第二帧层才光栅化到位。
        mainLayerCaptureToken++
        withFrameNanos { }
        withFrameNanos { }
        // 冻结整页快照。这里交出来的位图必须是**软件位图**（ARGB_8888），见
        // [freezeLayerSnapshot] 的注释。
        morphPageSnapshot = freezeLayerSnapshot(mainGraphicsLayer)
        morphChromeSnapshot = freezeLayerSnapshot(morphChromeCaptureLayer)
        // 快照层先上屏一帧再放行动画，展开首帧不会露出实时页面
        withFrameNanos { }
        morphAnimStarted = true
    }

    suspend fun clearPageSnapshots() {
        morphPageSnapshot = null
        morphChromeSnapshot = null
        morphBackgroundScale.snapTo(1f)
        managePageBlurRadius.snapTo(0f)
    }

    // 进入子页面（一镜到底 morph）时迷你播放器要往下沉一截，让出二级页的底部。
    //
    // 原来写死 48dp：那是按"悬浮位 = 底栏 64dp + 导航栏 - 20dp"定的旧位置算的。
    // 悬浮位后来为了"下沿离开底栏"整体抬过一截（现在 = 64dp + 导航栏 - 12dp），
    // 48dp 就沉不够了 —— 二级页底下会留一条空档，迷你条看着还是浮在半空。
    //
    // 现在按同构成算：从悬浮位往下沉到"窗口底边上方 9dp"。导航栏高度真实参与，
    // 悬浮位以后再怎么调，这个位移都会跟着走；下限 47dp 兜底，
    // 免得手势导航（导航栏高度≈0）的机器上沉得比别的机器浅得多。
    //
    // 2026-12-03 用户「Mini 播放器下移得有点多，把下移量减少 1dp」：
    // 终点抬高 1dp（8dp → 9dp），下限同步 48dp → 47dp —— 不然手势导航那条地板
    // 正好吃掉这 1dp，等于没改。
    //
    // 2026-12-13 用户「mini 播放器进入二级页下移后的高度上移 1dp」：再抬 1dp
    //（9dp → 10dp），下限同步 47dp → 46dp，理由同上。
    val miniPlayerMorphTargetPx = with(density) {
        val navBarsPx = WindowInsets.navigationBars.getBottom(this)
        val restOffsetPx = 64.dp.toPx() + navBarsPx - 12.dp.toPx()
        (restOffsetPx - 10.dp.toPx()).coerceAtLeast(46.dp.toPx())
    }

    // 2026-12-15 用户「平板模式下的 mini 播放器不用做假衔接，直接下移隐藏就行」：
    // 平板上 mini 停在 20dp 悬浮位、卡片高 54dp，下移 120dp 已整块离屏，
    // 取整数只为观感（跟着首页一起滑走，不是硬切）。
    val dynamicPostMiniHidePx = with(density) { 120.dp.toPx() }

    // 平板专用：动态帖子详情期间的 mini 下沉位移（手机竖屏恒为 0，走假 mini 快照）
    val dynamicPostMiniOffset = remember { Animatable(0f) }

    val openFavoritesMorphDetail: (Float, Float, Float, Float) -> Unit = { left, top, width, height ->
        viewModel.setExpandButtonVisible(false)
        if (morphTransitionEnabled) {
            coroutineScope.launch {
                favoritesCardSnapshot = captureCardSnapshot(left, top, width, height)
                favoritesCardBounds = Rect(left, top, left + width, top + height)
                morphAnimStarted = false
                morphChromeCaptureToken++
                showFavoritesMorphDetail = true
                // 源卡随浮层上屏后已隐藏：等画完再冻结整页，快照里不留原位卡片
                freezePageAndStartMorph()
                launch {
                    morphBackgroundScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
                if (!isWideScreen) {
                    launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            // 不做形变（开关关闭或低版本）：直接打开，浮层走滑入过渡。
            // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
            favoritesCardBounds = Rect(left, top, left + width, top + height)
            morphAnimStarted = true
            showFavoritesMorphDetail = true
            viewModel.setExpandButtonVisible(false)
            // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
            if (!isWideScreen) {
                coroutineScope.launch {
                    miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val closeFavoritesMorphDetail: () -> Unit = {
        coroutineScope.launch {
            showFavoritesMorphDetail = false
            favoritesCardSnapshot = null
            favoritesCardBounds = null
            favoritesEditMode = false
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    // ── 歌单详情页一镜到底（2026-12-15）：与「我的收藏」详情同款形变 ──
    val openPlaylistMorphDetail: (id: String, name: String, left: Float, top: Float, width: Float, height: Float) -> Unit =
        { id, name, left, top, width, height ->
            viewModel.setExpandButtonVisible(false)
            playlistEditMode = false
            playlistMorphId = id
            playlistMorphName = name
            if (morphTransitionEnabled) {
                coroutineScope.launch {
                    playlistCardSnapshot = captureCardSnapshot(left, top, width, height)
                    playlistCardBounds = Rect(left, top, left + width, top + height)
                    morphAnimStarted = false
                    morphChromeCaptureToken++
                    showPlaylistMorphDetail = true
                    freezePageAndStartMorph()
                    launch {
                        morphBackgroundScale.animateTo(
                            MORPH_BACKGROUND_SHRINK,
                            animationSpec = tween(560, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                    if (!isWideScreen) {
                        launch {
                            miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                        }
                    }
                }
            } else {
                // 不做形变（开关关闭或低版本）：直接打开，浮层走滑入过渡。
                // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
                playlistCardBounds = Rect(left, top, left + width, top + height)
                morphAnimStarted = true
                showPlaylistMorphDetail = true
                // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
                if (!isWideScreen) {
                    coroutineScope.launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        }

    val closePlaylistMorphDetail: () -> Unit = {
        coroutineScope.launch {
            showPlaylistMorphDetail = false
            playlistCardSnapshot = null
            playlistCardBounds = null
            playlistMorphId = ""
            playlistMorphName = ""
            playlistEditMode = false
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    val startPlaylistMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // ── 听歌记录页一镜到底：打开（截卡片快照 + 记 bounds + 背景模糊）──
    val openListeningHistoryMorphDetail: (Float, Float, Float, Float) -> Unit = { left, top, width, height ->
        viewModel.setExpandButtonVisible(false)
        if (morphTransitionEnabled) {
            coroutineScope.launch {
                listeningHistoryCardSnapshot = captureCardSnapshot(left, top, width, height)
                listeningHistoryCardBounds = Rect(left, top, left + width, top + height)
                morphAnimStarted = false
                morphChromeCaptureToken++
                showListeningHistoryMorph = true
                freezePageAndStartMorph()
                launch {
                    morphBackgroundScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
                if (!isWideScreen) {
                    launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            // 不做形变（开关关闭或低版本）：直接打开，浮层走滑入过渡。
            // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
            listeningHistoryCardBounds = Rect(left, top, left + width, top + height)
            morphAnimStarted = true
            showListeningHistoryMorph = true
            viewModel.setExpandButtonVisible(false)
            // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
            if (!isWideScreen) {
                coroutineScope.launch {
                    miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val closeListeningHistoryMorphDetail: () -> Unit = {
        coroutineScope.launch {
            showListeningHistoryMorph = false
            listeningHistoryCardSnapshot = null
            listeningHistoryCardBounds = null
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    val startListeningHistoryMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // 「我的」页小部件二级页一镜到底（卡面更替/交换记录/打赏；2026-11-07 用户口径
    // "那些小部件能进入二级页的动画都改成进入听歌记录卡片的同款"）——
    // 打开/关闭/退场动画与听歌记录卡完全一致，目标页面用 Route 对象区分
    var showMineSubpageMorph by remember { mutableStateOf(false) }
    var mineSubpageCardBounds by remember { mutableStateOf<Rect?>(null) }
    var mineSubpageCardSnapshot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var mineSubpageTarget by remember { mutableStateOf<Route?>(null) }
    // 毛怪小镇小部件的一镜到底（2026-11-14）：记住被点的那张卡（原位隐藏）与要落的 tab
    var mineTownMorphWidget by remember { mutableStateOf(MineWidgetMorphTarget.TOWN_COIN) }
    var mineTownMorphTab by remember { mutableStateOf(0) }

    val openMineSubpageMorph: (Route, Float, Float, Float, Float) -> Unit = { target, left, top, width, height ->
        viewModel.setExpandButtonVisible(false)
        if (morphTransitionEnabled) {
            coroutineScope.launch {
                mineSubpageCardSnapshot = captureCardSnapshot(left, top, width, height)
                mineSubpageCardBounds = Rect(left, top, left + width, top + height)
                mineSubpageTarget = target
                morphAnimStarted = false
                morphChromeCaptureToken++
                showMineSubpageMorph = true
                freezePageAndStartMorph()
                launch {
                    morphBackgroundScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
                if (!isWideScreen) {
                    launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            // 不做形变（开关关闭或低版本）：直接打开，浮层走滑入过渡。
            // morphAnimStarted 必须置 true —— 它是 LocalMorphPageStarted 的来源，
            // 为 false 时 MorphPageShell 的入场动画不会启动，页面会瞬间出现。
            mineSubpageCardBounds = Rect(left, top, left + width, top + height)
            mineSubpageTarget = target
            morphAnimStarted = true
            showMineSubpageMorph = true
            viewModel.setExpandButtonVisible(false)
            // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
            if (!isWideScreen) {
                coroutineScope.launch {
                    miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val closeMineSubpageMorph: () -> Unit = {
        coroutineScope.launch {
            showMineSubpageMorph = false
            mineSubpageCardSnapshot = null
            mineSubpageCardBounds = null
            mineSubpageTarget = null
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    /**
     * 小镇页在小部件形变浮层里时的页内跳转（2026-11-14）。
     *
     * 小镇首页里的状态卡、手册链接、视频按钮都会 push 新路由；浮层盖在 NavDisplay 之上，
     * 直接 push 会被浮层挡得看不见。这里先收起浮层（不走收起动画，浮层本来就是跳转），
     * 再把真实路由压进导航栈。
     */
    val navigateFromTownMorph: (Route) -> Unit = { route ->
        showMineSubpageMorph = false
        mineSubpageCardSnapshot = null
        mineSubpageCardBounds = null
        mineSubpageTarget = null
        viewModel.setExpandButtonVisible(true)
        morphPageSnapshot = null
        morphChromeSnapshot = null
        coroutineScope.launch {
            managePageBlurRadius.snapTo(0f)
            morphBackgroundScale.snapTo(1f)
        }
        navController?.push(route)
    }

    val startMineSubpageMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // ── 动态帖子详情一镜到底（2026-12-14 用户「把动态页除了直播以外的单击事件都改成查看帖子
    // 详情…进入和退出过渡动画帮我做成和我的页进入小部件的一样，不过动态页进入后不需要留 mini
    // 播放器，跟着底栏一起下移就行。平板的话保留左侧栏就行」）──
    //
    // 与「我的」页小部件同一条流程（captureCardSnapshot → freezePageAndStartMorph → 浮层展开；
    // 返回反向）。差别只有两点，都由下方的接线体现：
    //  · 浮层 zIndex = 1f（与 showMineSubpageMorph 同列）→ 盖在 mini 之上，mini 随底栏一起压下去；
    //  · 计入 keepsRailOverlayOpen → 平板上左侧栏保留展开、内容让位。
    var showDynamicPostMorph by remember { mutableStateOf(false) }
    var dynamicPostCardBounds by remember { mutableStateOf<Rect?>(null) }
    var dynamicPostCardSnapshot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var dynamicPostItem by remember { mutableStateOf<com.sennagiapp.mgaide.data.dynamic.HanserDynamic.DynamicItem?>(null) }
    // 被点那张动态卡「真正让位」的时刻（2026-12-19 用户「动态页的卡片点击后会闪一下才打开」）。
    //
    // 与上方 morphSourceCardHidden 同一个口径（2026-11-15「点专辑速听会快速闪一下」就是同一
    // 个毛病）：源卡不能和浮层**同一帧**就 alpha 0。浮层首帧为了避开「原点还没实测」会整层
    // 透明（MorphPageShell 的 geometryReady 守卫），卡要是同时消失，那一帧就是「卡没了、
    // 浮层也什么都没画」的空窗 → 肉眼看就是闪一下。所以 showDynamicPostMorph 置 true 后
    // 先让卡照常画着，等浮层真正画出第一帧（跨两个帧边界）再把卡藏起来。
    // 冻页快照在 freezePageAndStartMorph 里要再等 2 帧才拍，此时卡已藏好，快照里不留残影。
    //
    // 复位只认 showDynamicPostMorph = false：所有关闭路径（closeDynamicPostMorph / 进视频页 /
    // 视频页返回重建）都会把它置 false，这里自动把卡放回来，不用逐个关闭分支各写一遍。
    var dynamicPostCardHidden by remember { mutableStateOf(false) }
    LaunchedEffect(showDynamicPostMorph) {
        if (showDynamicPostMorph) {
            withFrameNanos { }
            withFrameNanos { }
            dynamicPostCardHidden = true
        } else {
            dynamicPostCardHidden = false
        }
    }

    val openDynamicPostMorph: (com.sennagiapp.mgaide.data.dynamic.HanserDynamic.DynamicItem, Float, Float, Float, Float) -> Unit =
        open@{ item, left, top, width, height ->
            val bounds = Rect(left, top, left + width, top + height)
            if (bounds.width <= 0f || bounds.height <= 0f) {
                // 没量到卡片矩形（极少数嵌入场景）：退回旧行为 —— 视频进播放页、其它开原文
                if (item.videoUrl.isNotBlank()) navController?.push(com.sennagiapp.mgaide.nav.Route.VideoPlayer(url = item.videoUrl))
                return@open
            }
            viewModel.setExpandButtonVisible(false)
            if (morphTransitionEnabled) {
                coroutineScope.launch {
                    dynamicPostCardSnapshot = captureCardSnapshot(left, top, width, height)
                    dynamicPostCardBounds = bounds
                    dynamicPostItem = item
                    morphAnimStarted = false
                    morphChromeCaptureToken++
                    showDynamicPostMorph = true
                    freezePageAndStartMorph()
                    launch {
                        morphBackgroundScale.animateTo(
                            MORPH_BACKGROUND_SHRINK,
                            animationSpec = tween(560, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                    // 2026-12-15 用户「mini 播放器跟着底栏一起消失就行了，不需要下移」：
                    // 手机竖屏不做 mini 下沉 —— 真 mini 撤出组合，原位由 chrome 层里的
                    // 静态副本顶替，随整页快照一起被压下去。
                    // 2026-12-15 追加「平板模式下的 mini 播放器不用做假衔接，直接下移隐藏就行」：
                    // 平板走原来的下沉位移（miniModifier 里 `if (isWideScreen) 0f` 是给
                    // 二级页留的旧口径，这里单独用 dynamicPostMiniOffset 覆盖）。
                    if (isWideScreen) {
                        launch {
                            dynamicPostMiniOffset.animateTo(
                                dynamicPostMiniHidePx,
                                animationSpec = tween(560, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                }
            } else {
                // 不做形变（开关关闭或低版本）：直接打开，浮层走滑入过渡。
                // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
                dynamicPostCardBounds = bounds
                dynamicPostItem = item
                morphAnimStarted = true
                showDynamicPostMorph = true
                viewModel.setExpandButtonVisible(false)
                // mini 处理与 morph 分支同口径（2026-12-19 用户「动态页的不用下移啊，和开启时
                // 一样直接消失」）：手机竖屏真 mini 撤出组合直接消失（没有快照，假 mini 不建）；
                // 平板没有假 mini，真 mini 靠 dynamicPostMiniOffset 下移离屏。
                if (isWideScreen) {
                    coroutineScope.launch {
                        dynamicPostMiniOffset.animateTo(dynamicPostMiniHidePx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        }

    // 「查看视频」后返回详情页用的「待恢复」标记（见下方 effect 的说明）
    var dynamicPostResumeOnHome by remember { mutableStateOf(false) }

    val closeDynamicPostMorph: () -> Unit = {
        coroutineScope.launch {
            showDynamicPostMorph = false
            dynamicPostCardSnapshot = null
            dynamicPostCardBounds = null
            dynamicPostItem = null
            dynamicPostResumeOnHome = false
            dynamicPostMiniOffset.snapTo(0f)
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    val startDynamicPostMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            // 手机竖屏：mini 靠假 mini 快照随整页压下去，无需归位；
            // 平板：下沉位移回到 0，mini 从底部滑回来。
            if (isWideScreen) {
                launch {
                    dynamicPostMiniOffset.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // ── 「查看视频」后返回详情页（2026-12-14 用户「点击查看视频后返回到首页了，应该要回到帖子详情页的」）──
    //
    // 详情页在 morph 浮层里，视频页是真实路由（NavDisplay 内），两者不在同一层：浮层盖着
    // NavDisplay，push 进去的视频页会被挡住。所以只能先收起浮层再 push。
    // 原来收浮层时把 dynamicPostItem / bounds 一起清掉了，视频页 pop 后首页没有任何
    // 「刚才开着详情」的记忆，于是回到了首页。
    // 现在：收浮层时**保留** item 与 bounds，只打一个「待恢复」标记；视频页 pop、
    // 栈顶回到 Home 时按保留的 item/bounds 重新走一遍 openDynamicPostMorph
    //（含重新拍卡片快照与入场动画，观感与首次点开一致）。
    LaunchedEffect(dynamicPostResumeOnHome, navController?.backStack?.lastOrNull()) {
        if (!dynamicPostResumeOnHome) return@LaunchedEffect
        val top = navController?.backStack?.lastOrNull()
        val backOnHome = top is Route.Home || top is Route.TownPlayShortcut
        if (backOnHome) {
            dynamicPostResumeOnHome = false
            val item = dynamicPostItem
            val bounds = dynamicPostCardBounds
            if (item != null && bounds != null) {
                openDynamicPostMorph(item, bounds.left, bounds.top, bounds.width, bounds.height)
            }
        }
    }

    val openSearchResultDetail: (String, List<MusicItem>, Float, Float, Float, Float, String, List<SearchResultItem>?, List<SearchResultItem>?) -> Unit = { title, searchItems, left, top, width, height, query, extraItems, entryList ->
        run {
            if (searchItems.isEmpty() && (extraItems?.isEmpty() != false)) return@run
            val targetBounds = Rect(left, top, left + width, top + height)
            searchResultDetailTitle = title
            searchResultDetailQuery = query
            searchResultDetailItems = searchItems
            searchResultDetailExtraItems = extraItems
            searchResultDetailEntryList = entryList
            searchResultDetailCardBounds = targetBounds
            if (supportsMorph) {
                coroutineScope.launch {
                    searchResultDetailCardSnapshot = captureCardSnapshot(left, top, width, height)
                    morphAnimStarted = false
                    morphChromeCaptureToken++
                    showSearchResultDetail = true
                    freezePageAndStartMorph()
                    launch {
                        morphBackgroundScale.animateTo(
                            MORPH_BACKGROUND_SHRINK,
                            animationSpec = tween(560, easing = FastOutSlowInEasing)
                        )
                    }
                    launch { managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing)) }
                    if (!isWideScreen) {
                        launch { miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing)) }
                    }
                }
            } else {
                showSearchResultDetail = true
            }
        }
    }

    val closeSearchResultDetail: () -> Unit = {
        coroutineScope.launch {
            showSearchResultDetail = false
            searchResultDetailCardSnapshot = null
            searchResultDetailCardBounds = null
            searchResultDetailQuery = ""
            searchResultDetailExtraItems = null
            searchResultDetailEntryList = null
            searchResultDetailSectionId = null
            searchDetailEditMode = false
            clearPageSnapshots()
        }
    }

    val startSearchResultDetailBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch { miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing)) }
            }
        }
    }

    val startFavoritesMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val bottomBarLastTapUptimeMs = remember { LongArray(4) }
    val bottomBarDoubleTapThresholdMs = 350L
    var mineDashboardDragProgress by remember { mutableFloatStateOf(0f) }
    var mineHideBottomBar by remember { mutableStateOf(false) }

    LaunchedEffect(selectedBottomTabIndex) {
        if (selectedBottomTabIndex != 2) mineDashboardDragProgress = 0f
    }

    val scrollBottomTabToTop: (Int) -> Unit = remember(
        coroutineScope,
        isSearching,
        selectedTabIndex,
        homeListState,
        libraryListState,
        materialListState,
        searchListState,
        toolsGridState,
        mineGridState
    ) {
        { tabIndex ->
            coroutineScope.launch {
                when (tabIndex) {
                    3 -> searchListState.scrollToItem(0)
                    0 -> {
                        if (isSearching) {
                            searchListState.scrollToItem(0)
                        } else {
                            when (selectedTabIndex) {
                                0 -> homeListState.scrollToItem(0)
                                1 -> libraryListState.scrollToItem(0)
                                materialTabIndex -> materialListState.scrollToItem(0)
                            }
                        }
                    }
                    1 -> toolsGridState.scrollToItem(0)
                    2 -> mineGridState.scrollToItem(0)
                }
            }
        }
    }

    LaunchedEffect(selectedMusicItem) {
        viewModel.resetShareState()
    }

    LaunchedEffect(Unit) {
        // 延迟到首屏渲染稳定后再初始化播放器，避免与首帧竞争主线程
        withFrameNanos { }
        delay(800)
        viewModel.initializePlayer()
    }

    LaunchedEffect(selectedBottomTabIndex, selectedTabIndex) {
        when {
            selectedBottomTabIndex == 0 -> {
                // 音频页（关于应用页）需要曲库数据来展示最新专辑封面，以及各推荐/收藏/记录板块
                viewModel.fetchAllLists(force = false, eagerNonCritical = false)
                viewModel.ensureFavoritesLoaded()
                viewModel.ensureListeningHistoryLoaded()
                viewModel.ensurePlaybackHistoryLoaded()
            }
            selectedBottomTabIndex == 2 -> {
                viewModel.ensureFavoritesLoaded()
                viewModel.ensureListeningHistoryLoaded()
                viewModel.ensurePlaybackHistoryLoaded()
            }
        }
    }

    LaunchedEffect(selectedBottomTabIndex, selectedTabIndex, selectedMusicItem) {
        if (selectedBottomTabIndex == 2 || selectedTabIndex == materialTabIndex || selectedMusicItem != null) {
            viewModel.ensureDownloadedFilesLoaded()
        }
    }


    var categoryDetailState by remember { mutableStateOf<CategoryDetailState?>(null) }
    // 2026-11-25 用户「进入语音素材页、直播切片页、常规曲库页时只需要把底栏盖下去，
    // mini播放器要留下来，就像进入专辑速听详情页一样」：
    //
    // 音频页那四个分类的「进入全部」页，改成**首页内嵌的一层页面**（不走导航栈）。
    // 非 null 时：底栏不再组合（被盖下去），这一层铺满整屏，而 mini 播放器仍画在它上面。
    var homeCategoryPage by remember { mutableStateOf<AudioCategory?>(null) }
    var albumDetailCover by remember { mutableStateOf<String?>(null) }
    // 搜索结果里的专辑可能不在首页「专辑速听」列表里（按标题命中等），拿不到就用点击时
    // 带进来的那一份，否则 overlay 条件不成立、详情页整页不显示
    var albumDetailFallback by remember { mutableStateOf<AlbumData?>(null) }
    val albumDetailState = remember(albumDetailCover, albumSpeedListenList, albumDetailFallback) {
        val cover = albumDetailCover ?: return@remember null
        albumSpeedListenList.firstOrNull { it.cover == cover } ?: albumDetailFallback
    }

    val closeCategoryDetail: () -> Unit = {
        categoryDetailState = null
        viewModel.setExpandButtonVisible(true)
    }

    val navigationState = remember(categoryDetailState) {
        if (categoryDetailState != null) HomeNavigationState.CategoryDetail(categoryDetailState!!)
        else HomeNavigationState.Main
    }

    val isCategoryDetailVisible = categoryDetailState != null || albumDetailCover != null ||
        showFavoritesMorphDetail || showPlaylistMorphDetail || showAlbumMorphDetail || showListeningHistoryMorph ||
        showMineSubpageMorph || showDynamicPostMorph

    // 2026-11-26 用户「横屏进入专辑速听详情页时，要把左侧栏页盖上。你现在只是把画面延伸了过去，
    // 但没有把它盖上，导致我进入专辑速听页，内容却被左侧栏盖起来了。不过mini播放器不需要盖，
    // 这个保持不变就行」：
    //
    // 这类详情页都是**首页内嵌**的整页浮层，而左栏是 NavGraph 那边画的兄弟节点、在它们之上。
    // 页面自己铺满整屏只能「延伸到左栏底下」，要真盖上必须请主壳把左栏收起来 ——
    // 把状态写给 [homeOverlayCoversRail]，NavGraph 读到就整块不组合左栏。
    //
    // 只包含「整页详情浮层」：语音素材/直播切片/常规曲库那类分类页（homeCategoryPage）
    // 是列表页，用户只要求盖底栏、留 mini，左栏仍要在（内容自己让开），所以不在其中。
    //
    // 2026-11-27 用户口径：**专辑速听详情页 / 我的收藏页**要保留左栏在左侧覆盖显示
    // （平板左栏、手机底栏都照常），所以这两个 morph 浮层不再计入「覆盖左栏」。
    //
    // 2026-12-05 用户口径「大屏从我的页小部件进入对应子页面时，全部统一为可折叠左侧栏
    // 保留（听歌历史 / 小镇助手等），只有从工具页进入的页面不需要腾让左侧位置」：
    // 听歌历史 morph、我的页子页 morph（面基卡片 / 交换记录 / 打赏 / 小镇 / 服务器状态）
    // 一并计入保留左栏 + 内容让位（与专辑速听同一套机制）。工具页入口走的是
    // toolSubpageCoversRail 路由（NavGraph），不受这里影响，左栏照旧收起。
    val keepsRailOverlayOpen = showAlbumMorphDetail || showFavoritesMorphDetail ||
        showPlaylistMorphDetail ||
        showListeningHistoryMorph || showMineSubpageMorph || showDynamicPostMorph
    val homeFullPageOverlayOpen = (isCategoryDetailVisible || showSearchResultDetail) &&
        !keepsRailOverlayOpen
    SideEffect {
        homeOverlayCoversRail.value = homeFullPageOverlayOpen
        // 这两个详情浮层要「保留左栏 + 内容让位」，与上面那个互斥
        com.sennagiapp.mgaide.ui.home.homeOverlayKeepsRail.value = keepsRailOverlayOpen
    }
    // 离开首页（或本组件被销毁）时一定要复位，否则左栏会一直不出现
    DisposableEffect(Unit) {
        onDispose {
            homeOverlayCoversRail.value = false
            com.sennagiapp.mgaide.ui.home.homeOverlayKeepsRail.value = false
        }
    }

    // 一镜到底期间原位卡片不留残影（课程表口径，2026-11-11 用户反馈"底部能看到原本的卡片"）：
    // 按当前打开的浮层告诉那张源卡片自己在原位 alpha 0 占位。所有关闭路径都会让这里回到
    // null，不用在每个 close 分支里各写一遍。
    //
    // ⚠ 但占位不能和浮层同一帧就上（2026-11-15 用户反馈「点专辑速听会快速闪一下才执行
    // 一镜到底」）：浮层首帧为了避开「原点还没实测」会整层透明（MorphPageShell 的
    // geometryReady 守卫），源卡片要是同时 alpha 0，这一帧就成了「卡片没了、浮层也什么都
    // 没画」的空窗。所以等浮层真正画出第一帧（跨两个帧边界）再让位 —— 那时快照已经正好
    // 盖在卡片上，切换肉眼看不出来。冻结整页快照那一步也会在回读前把它压上（见
    // freezePageAndStartMorph），快照里才不留原位卡片的残影。
    val anyMorphSourceActive = (showAlbumMorphDetail && albumDetailState != null) ||
        showSearchResultDetail ||
        (showCategoryMorph && homeCategoryPage != null)
    LaunchedEffect(anyMorphSourceActive) {
        if (anyMorphSourceActive) {
            withFrameNanos { }
            withFrameNanos { }
            morphSourceCardHidden = true
        } else {
            morphSourceCardHidden = false
        }
    }
    val morphingSourceCard = if (morphSourceCardHidden) {
        when {
            showAlbumMorphDetail && albumDetailCover != null ->
                MorphSourceCard.Album(albumDetailCover!!)
            showSearchResultDetail && searchResultDetailSectionId != null ->
                MorphSourceCard.SearchSection(searchResultDetailSectionId!!)
            showCategoryMorph && homeCategoryPage != null ->
                MorphSourceCard.Category(homeCategoryPage!!)
            else -> null
        }
    } else {
        null
    }

    val openAlbumMorphDetail: (AlbumData, Rect) -> Unit = { album, bounds ->
        viewModel.setExpandButtonVisible(false)
        if (morphTransitionEnabled) {
            coroutineScope.launch {
                albumCardSnapshot = captureCardSnapshot(bounds.left, bounds.top, bounds.width, bounds.height)
                albumCardBounds = bounds
                albumDetailCover = album.cover
                albumDetailFallback = album
                morphAnimStarted = false
                morphChromeCaptureToken++
                showAlbumMorphDetail = true
                freezePageAndStartMorph()
                launch {
                    morphBackgroundScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
                // 2026-12-03 用户「手机竖屏时进入那些一镜到底的页面，统一改回 mini 播放器
                // 下移、底栏不进入」：撤销 2026-11-29「专辑速听 mini 不下移」那版口径，
                // 与收藏/听歌记录/搜索结果详情同一套下沉。
                if (!isWideScreen) {
                    launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            // 不做形变（开关关闭或 Android 12 及以下）：直接打开，浮层走滑入过渡。
            // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
            albumCardBounds = bounds
            albumDetailCover = album.cover
            albumDetailFallback = album
            morphAnimStarted = true
            showAlbumMorphDetail = true
            viewModel.setExpandButtonVisible(false)
            // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
            if (!isWideScreen) {
                coroutineScope.launch {
                    miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val closeAlbumMorphDetail: () -> Unit = {
        coroutineScope.launch {
            showAlbumMorphDetail = false
            albumDetailCover = null
            albumDetailFallback = null
            albumCardSnapshot = null
            albumCardBounds = null
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    val startAlbumMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // ── 音乐库方块 → 分类列表页的一镜到底（2026-11-28 用户「你把动画改成和专辑速听一样
    // 的一镜到底吧」）──────────────────────────────────────────────────────────
    // 与 openAlbumMorphDetail 逐句同构：录源方块快照 → 设几何 → 藏源卡 → 冻整页 → 放行动画。
    // 差别只在「源卡是音乐库网格里的那块方块」和「目标是 homeCategoryPage 那张列表页」。
    val openCategoryMorph: (AudioCategory, Rect) -> Unit = { category, bounds ->
        viewModel.setExpandButtonVisible(false)
        if (morphTransitionEnabled) {
            coroutineScope.launch {
                categoryMorphSnapshot =
                    captureCardSnapshot(bounds.left, bounds.top, bounds.width, bounds.height)
                categoryMorphBounds = bounds
                morphAnimStarted = false
                morphChromeCaptureToken++
                homeCategoryPage = category
                showCategoryMorph = true
                freezePageAndStartMorph()
                launch {
                    morphBackgroundScale.animateTo(
                        MORPH_BACKGROUND_SHRINK,
                        animationSpec = tween(560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    managePageBlurRadius.animateTo(5f, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
                // 2026-12-03 用户「手机竖屏时进入那些一镜到底的页面，统一改回 mini 播放器
                // 下移、底栏不进入」：撤销 2026-11-28「音乐库四页不下移 mini」那版口径，
                // 分类页与其余五条 morph 入口同一套下沉。
                if (!isWideScreen) {
                    launch {
                        miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            // 不做形变（开关关闭或 Android 12 及以下）：直接打开，浮层走滑入过渡。
            // morphAnimStarted 必须置 true，否则 MorphPageShell 的入场动画不会启动。
            categoryMorphBounds = bounds
            homeCategoryPage = category
            morphAnimStarted = true
            showCategoryMorph = true
            // 播放器跟着底栏一起下移（2026-12-19 用户「播放器要记得下移」）
            if (!isWideScreen) {
                coroutineScope.launch {
                    miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, animationSpec = tween(560, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val closeCategoryMorph: () -> Unit = {
        coroutineScope.launch {
            showCategoryMorph = false
            homeCategoryPage = null
            categoryMorphSnapshot = null
            categoryMorphBounds = null
            clearPageSnapshots()
            viewModel.setExpandButtonVisible(true)
        }
    }

    val startCategoryMorphBack: () -> Unit = {
        coroutineScope.launch {
            launch {
                managePageBlurRadius.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            launch {
                morphBackgroundScale.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            }
            // 分类页已恢复下移 mini（见 openCategoryMorph），返回时同步归零 ——
            // 与 startAlbumMorphBack 同口径。
            if (!isWideScreen) {
                launch {
                    miniPlayerMorphOffsetY.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    // 切换/重选 tab 时，一镜到底浮层立即无动画消失（2026-11-06 用户反馈：
    // 平板上看着"我的收藏/听歌记录"，点工具/搜索/我的后列表还盖在原处）。这些浮层的
    // 挂载点都是普通 if（无 AnimatedVisibility），状态清掉下一帧即消失；背景模糊
    // 同步 snap 回常态，不走 350ms 动画。横屏左栏与手机底栏两条路径都经过
    // setSelectedBottomTabIndex + homeTabClickTick，在这里统一兜住。
    // 2026-11-10 用户反馈「在我的页进入的子页面无法单击侧栏快速退出」：旧判据
    // `selectedBottomTabIndex != 0` 只兜「切离音频页」——切回音频页（tab 0）漏掉，
    // 同 tab 重点又因 StateFlow 同值不发射、effect 键不变不重启。现改为 tab 值变化
    // 或 homeTabClickTick 任一变化即强退，不再看目标 tab 是谁。
    LaunchedEffect(selectedBottomTabIndex, homeTabClickTick.intValue) {
        if (showFavoritesMorphDetail || showPlaylistMorphDetail || showListeningHistoryMorph ||
                showAlbumMorphDetail || showSearchResultDetail || albumDetailCover != null ||
                showMineSubpageMorph || showCategoryMorph || showDynamicPostMorph
        ) {
            showFavoritesMorphDetail = false
            favoritesCardSnapshot = null
            favoritesCardBounds = null
            favoritesEditMode = false
            showPlaylistMorphDetail = false
            playlistCardSnapshot = null
            playlistCardBounds = null
            playlistMorphId = ""
            playlistMorphName = ""
            playlistEditMode = false
            showListeningHistoryMorph = false
            listeningHistoryCardSnapshot = null
            listeningHistoryCardBounds = null
            showMineSubpageMorph = false
            mineSubpageCardSnapshot = null
            mineSubpageCardBounds = null
            mineSubpageTarget = null
            showAlbumMorphDetail = false
            albumDetailCover = null
            albumDetailFallback = null
            albumCardSnapshot = null
            albumCardBounds = null
            showCategoryMorph = false
            homeCategoryPage = null
            categoryMorphSnapshot = null
            categoryMorphBounds = null
            showSearchResultDetail = false
            searchResultDetailCardSnapshot = null
            searchResultDetailCardBounds = null
            searchResultDetailQuery = ""
            showDynamicPostMorph = false
            dynamicPostCardSnapshot = null
            dynamicPostCardBounds = null
            dynamicPostItem = null
            dynamicPostResumeOnHome = false
            dynamicPostMiniOffset.snapTo(0f)
            managePageBlurRadius.snapTo(0f)
            morphBackgroundScale.snapTo(1f)
            morphPageSnapshot = null
            morphChromeSnapshot = null
            viewModel.setExpandButtonVisible(true)
        }
    }

    val searchScale = remember { Animatable(1f) }

    // ── 音频页歌词块的状态（2026-12-02 用户「从歌曲页切换到我的页，再从我的页切回音频页，
    //    歌词块会被刷新，请修复」）────────────────────────────────────────────
    //
    // 状态必须放在**这里**（HorizontalPager 之外）。原先它在 HomeAudioPage 内部，
    // 而音频页是 pager 的第 0 页：切到「我的」（page 3）后超出 beyondViewportPageCount
    // 的预取窗口，第 0 页的组合被销毁、页面里所有 remember 归零；切回来是全新一次组合，
    // 于是重新抽歌、重新随机句子、重新读歌词 —— 用户看到的就是「歌词块被刷新」。
    //
    // 提到 pager 外面之后，页面反复销毁重建都只是重画；换歌只剩两个时机：
    // 进程重启（本组合消失）、用户主动下拉刷新（lyricRefreshToken +1）。
    var lyricRefreshToken by remember { mutableStateOf(0) }
    val lyricPreview = rememberLyricPreview(
        songs = qukuList,
        refreshToken = lyricRefreshToken,
    )

    val bottomPagerTabs = remember(showToolsPage) {
        if (showToolsPage) listOf(0, 1, 3, 2) else listOf(0, 3, 2)
    }
    // 使用 key() 包裹 rememberPagerState，防止 depth-cull 重建时从旧 saveable state 恢复到错误页码。
    // remember { Any() } 在每次 composition 重建（depth-cull 后重新进入）时生成新实例，
    // 使 key() 创建新的 composition group，rememberPagerState 内部的 rememberSaveable
    // 生成不同的 currentCompositeKeyHash，跳过旧 saveable state 恢复，
    // 确保每次重建都使用 initialPage（来自 ViewModel 的 selectedBottomTabIndex）初始化。
    val compositionScopeId = remember { Any() }
    val bottomPagerState = key(compositionScopeId) {
        rememberPagerState(
            initialPage = bottomPagerTabs.indexOf(selectedBottomTabIndex).coerceAtLeast(0),
            pageCount = { bottomPagerTabs.size }
        )
    }
    val bottomPagerFlingBehavior = PagerDefaults.flingBehavior(
        state = bottomPagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1)
    )
    val bottomPagerPosition by remember(bottomPagerState, bottomPagerTabs) {
        derivedStateOf {
            (bottomPagerState.currentPage + bottomPagerState.currentPageOffsetFraction)
                .coerceIn(0f, (bottomPagerTabs.size - 1).toFloat())
        }
    }

    val onBottomBarClick: (Int) -> Unit = remember(
        selectedBottomTabIndex,
        isSearching,
        searchScale,
        categoryDetailState,
        albumDetailCover,
        coroutineScope,
        scrollBottomTabToTop,
        startAlbumMorphBack,
        bottomBarLastTapUptimeMs,
        bottomPagerTabs,
        bottomPagerState
    ) {
        { tabIndex ->
            // 每次 tab 点击都打点：一镜到底子页强退兜底（含同 tab 重点回根）走 homeTabClickTick
            homeTabClickTick.intValue++
            val now = SystemClock.uptimeMillis()
            if (tabIndex == selectedBottomTabIndex) {
                val delta = now - bottomBarLastTapUptimeMs[tabIndex]
                bottomBarLastTapUptimeMs[tabIndex] = now
                if (delta in 1..bottomBarDoubleTapThresholdMs) {
                    scrollBottomTabToTop(tabIndex)
                }
            } else {
                if (isSearching) {
                    isSearching = false
                    searchQuery = ""
                    coroutineScope.launch { searchScale.snapTo(1f) }
                }
                if (categoryDetailState != null) {
                    categoryDetailState = null
                    viewModel.setExpandButtonVisible(true)
                }
                if (albumDetailCover != null) {
                    startAlbumMorphBack()
                    albumDetailCover = null
                    albumDetailFallback = null
                    showAlbumMorphDetail = false
                    albumCardSnapshot = null
                    albumCardBounds = null
                    morphPageSnapshot = null
                    morphChromeSnapshot = null
                    viewModel.setExpandButtonVisible(true)
                }
                viewModel.setSelectedBottomTabIndex(tabIndex)
                bottomBarLastTapUptimeMs[tabIndex] = now
                val targetPage = bottomPagerTabs.indexOf(tabIndex)
                if (targetPage >= 0) {
                    coroutineScope.launch {
                        bottomPagerState.scrollToPage(targetPage)
                    }
                }
            }
        }
    }

    val isMainNav = navigationState is HomeNavigationState.Main
    LaunchedEffect(isMainNav, isSearching, selectedBottomTabIndex, bottomPagerTabs) {
        if (!isMainNav) return@LaunchedEffect
        val targetTab = if (isSearching) 0 else selectedBottomTabIndex
        val targetPage = bottomPagerTabs.indexOf(targetTab).coerceAtLeast(0)
        val hasOffset = kotlin.math.abs(bottomPagerState.currentPageOffsetFraction) > 0.0001f
        if (bottomPagerState.currentPage == targetPage && !hasOffset) return@LaunchedEffect

        bottomPagerState.scrollToPage(targetPage)
    }

    // 不需要 settledPage → selectedBottomTabIndex 的反向同步：
    // HorizontalPager 的 userScrollEnabled = false，pager 只能通过 scrollToPage 程序化移动，
    // 而 scrollToPage 调用本身就由 selectedBottomTabIndex 驱动。
    // 如果保留此收集器，composition 重建后 rememberSaveable 恢复的 pager 页码
    // 会反向覆盖 ViewModel 中的 selectedBottomTabIndex，导致 tab 跳回音频页。

    // 全屏播放界面是 NavGraph 层最顶层浮层（渲染在整个 NavDisplay 与左栏之上），
    // 因此「系统返回」永远优先关它。声明提前到这里，供下面的返回处理器判断使用。
    val playerOverlayOpen = playerSheet?.targetOpen == true
    // 预测性返回总开关（设置里那个）。分类页那层也吃它：关掉时退回普通 BackHandler，
    // 打开时交给 MorphPageShell 的 PredictiveBackHandler 做跟手形变。
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value

    // Unified Back Handler
    // 注意：morph 详情页（我的收藏 / 专辑速听 / 搜索结果详情）自带 BackHandler，且注册在本处理器
    // 之后 —— Compose 里后注册者优先，会把事件抢走，表现为「系统返回先关详情页、播放界面还开着」。
    // 所以这里把「播放界面可见」单独放开（不再受详情页可见性限制），详情页侧同步按播放界面
    // 可见与否禁用各自的 BackHandler，让位给这里。
    // 2026-11-14：一镜到底页现在和媒体查看器一样改用 androidx.activity 的
    // PredictiveBackHandler（同一个分发器，后注册者优先）。这里必须把「我的」页二级页
    // 与搜索详情也加进让位条件，否则它们会跟浮层抢同一份手势，浮层收不到逐帧进度。
    //
    // 2026-12-05 用户「评论区点开图片后，系统返回退不出查看器，点查看器左上返回却把
    // 播放界面关了回到首页」：查看器开着时这里必须**整体让位**——它的返回要交给
    // 查看器自己的 BackHandler（MediaViewerOverlay 内部）去做归位飞行，否则本处理器
    // 一旦抢到就会把播放界面关在查看器背后（用户先看到「返回没反应」，再点查看器
    // 返回时露出来的已经是首页）。与 MusicActionSheetOverlay 的 hideWhenViewerOpen
    // 是同一套让位口径。
    val mediaViewerOpen = com.sennagiapp.mgaide.nav.LocalMediaViewerRoute.current.value != null
    PredictiveBackHandler(
        enabled = !mediaViewerOpen &&
            (playerOverlayOpen ||
            ((isSearching || isCategoryDetailVisible) &&
                !showFavoritesMorphDetail && !showPlaylistMorphDetail && !showAlbumMorphDetail && !showListeningHistoryMorph &&
                !showMineSubpageMorph && !showSearchResultDetail && !showDynamicPostMorph))
    ) { backEvent ->
        try {
            backEvent.collect { }
            if (playerOverlayOpen) {
                playerSheet?.close()
            } else if (isSearching) {
                isSearching = false
                searchQuery = ""
                coroutineScope.launch { searchScale.snapTo(1f) }
            } else if (isCategoryDetailVisible) {
                when {
                    albumDetailState != null -> {
                        startAlbumMorphBack()
                        showAlbumMorphDetail = false
                        albumDetailCover = null
                        albumDetailFallback = null
                        albumCardSnapshot = null
                        albumCardBounds = null
                        morphPageSnapshot = null
                        morphChromeSnapshot = null
                        viewModel.setExpandButtonVisible(true)
                    }
                    categoryDetailState != null -> {
                        categoryDetailState = null
                        viewModel.setExpandButtonVisible(true)
                    }
                }
            }
        } catch (_: CancellationException) {
        }
    }
    
    // 首页内嵌的分类页：系统返回先关它（播放界面开着时让位给「关播放界面」）。
    // 2026-11-28 起走 [closeCategoryMorph] —— 要同步把 morph 的几何/快照/背景缩放一起收掉，
    // 只置 homeCategoryPage = null 会留下冻结的整页快照和 0.9 缩放。
    //
    // ⚠️ 仅在「预测性返回关闭」时才挂这个普通 BackHandler。
    // MorphPageShell 自己会注册 PredictiveBackHandler（设置里的开关通过 gestureEnabled
    // 传下去），而后注册者优先 —— 这里若照旧常驻，会把手势事件整个抢走，开关就成了摆设。
    if (!predictiveBackEnabled) {
        BackHandler(enabled = homeCategoryPage != null && !playerOverlayOpen) {
            closeCategoryMorph()
        }
    }

    // 曲库页编辑态：系统返回先退出编辑，而非关闭页面（播放界面开着时让位给"关播放界面"）
    BackHandler(enabled = libraryEditMode && !playerOverlayOpen) {
        libraryEditMode = false
        librarySelectedKeys = emptySet()
    }

    // Search effect
    LaunchedEffect(searchQuery) {
        if (isCategoryDetailVisible) {
             viewModel.search(searchQuery, categoryDetailState?.list ?: emptyList())
        } else {
             viewModel.search(searchQuery)
        }
    }
    
    if (showSearchSortSheet) {
        MusicLibrarySortSheet(
            current = searchSortMode,
            onSelect = { mode -> searchSortMode = mode },
            onDismissRequest = { showSearchSortSheet = false }
        )
    }

    val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 底栏实际高度：由 MgBottomBar 实测回报（2026-11-20 用户反馈「有时候有些尺寸会导致
    // mini 播放器会很贴近底栏没有间距」）。
    //
    // 早先这里写死 `navBarHeight = 64.dp` 且 `miniPlayerFloatGap = (-12).dp`：
    //  - 64.dp 与真实底栏不符 —— 现在是 GlassNavigationBar，高度是
    //    GlassNavigationBarDefaults.Height(54dp) + 导航条 inset；
    //  - 间隙取负值，等于把 mini 播放器往底栏里压。
    // 两者叠加，只要屏幕宽度/字重让底栏高度偏离 64dp，下沿就会扣进底栏。
    //
    // 现在改成实测 + 固定正间隙，任何尺寸下都不会贴上去。
    // 初值按 rc06 真实口径（胶囊 54dp + max(24dp, 导航条) − 2dp nudge）估算，避免首帧跳动；
    // 口径与 MgBottomBar 的实测一致，首帧到底栏回报之间的 mini 位置不会跳。
    var bottomBarHeight by remember {
        mutableStateOf(
            GlassNavigationBarDefaults.Height + maxOf(NavigationBarMinBottomPadding, navigationBarsPadding) -
                BottomBarBottomNudge
        )
    }
    // mini 播放器**卡片下沿**与底栏胶囊**可见上沿**的间隙。
    //
    // 历史：2026-11-21 用户逐次把 mini 往下压：8dp → -2dp → -6dp（旧口径下相对「底栏容器
    // 上沿」）。那时胶囊在容器里 offset 下压了 10dp，容器上沿比胶囊可见上沿高 10dp，
    // 所以 -6dp 换算成可见间隙其实是 8dp —— 这就是用户当年逐次下调后停在的观感。
    //
    // 2026-12-19 起 bottomBarHeight 的口径改为「胶囊可见上沿到屏幕底」（见 MgBottomBar 的
    // onGloballyPositioned），间隙直接按可见距离定义：mini 容器 62dp、卡片 54dp 居中，
    // 卡片下沿比容器下沿高 4dp，所以容器间隙 4dp = 卡片下沿与胶囊上沿相距 8dp，
    // 与升级前的设计间距完全一致。
    //
    // 这样 nudge（胶囊在容器内的下压量）怎么调，mini 都跟着胶囊一起走，
    // 不会再出现「只有底栏动了、mini 钉在原地」的贴合。
    val miniPlayerFloatGap = 4.dp
    val defaultMiniPlayerOffset = if (isWideScreen) {
        navigationBarsPadding + 12.dp
    } else {
        // bottomBarHeight 现在是「胶囊可见上沿到屏幕底」的实测距离（由 MgBottomBar
        // 用 positionInWindow 换算并扣掉容器内 offset 下压量），已经包含了导航条 inset
        // 与父容器留白 —— 直接加间隙即可，不要再补任何常量。
        //
        // ⚠️ 必须 coerceAtLeast(0.dp)（2026-11-24 用户反馈「我的页，现在进入小部件编辑页
        // 就会闪退」）：bottomBarHeight 是**实测**值，进入「我的」页小部件编辑态后底栏
        // 向下沉出屏幕（320ms 动画），这期间测到的距离会掉到 0 甚至更小，传给
        // Modifier.padding(bottom = ...) 一个负数会直接抛
        // IllegalArgumentException: Padding must be non-negative 闪退。
        (bottomBarHeight + miniPlayerFloatGap).coerceAtLeast(0.dp)
    }
    val searchMiniPlayerOffset = navigationBarsPadding + 8.dp
    val miniPlayerHidePx = with(density) {
        bottomBarHeight.toPx()
    }
    
    val miniPlayerOffset by androidx.compose.animation.core.animateDpAsState(
        // 搜索态也必须算上底栏高度。
        //
        // 2026-11-21 用户反馈「你这 mini 播放器根本没动啊，位置完全没变化」——
        // 因为截图正好在搜索页：搜索态走的是 searchMiniPlayerOffset
        // （只有 navigationBarsPadding + 8dp），完全没算底栏高度，所以无论怎么改
        // defaultMiniPlayerOffset，搜索页都纹丝不动。
        //
        // 搜索页的底栏依然显示（截图里 音频/工具/搜索/我的 都在），
        // 因此这里必须和默认态用同一套算法。
        targetValue = defaultMiniPlayerOffset,
        label = "miniPlayerOffset"
    )
    // mini 下沉后的**下沿**距屏幕底边的距离，供二级页的编辑悬浮底栏对齐
    //（见 LocalMiniPlayerBottomOffset 的注释）。必须由上面的位移反推，不能另写常量：
    // 悬浮位 − 下沉位移 = 下沿，任何一边单独取数都会和另一边对不上。
    // 宽屏不叠加下沉位移（与下方 miniModifier 里 `morph = if (isWideScreen) 0f` 一致），
    // mini 一直停在 20dp 的悬浮位。
    val miniPlayerRestingBottom = if (isWideScreen) 20.dp else with(density) {
        (miniPlayerOffset.toPx() - miniPlayerMorphTargetPx).toDp().coerceAtLeast(0.dp)
    }
    // 同步给 NavHost：雷达页 / 我的下载页等独立路由不在本页的 CompositionLocal 子树里，
    // 由 NavHost 用这份真值统一 provide（见 homeMiniPlayerRestingBottom 的注释）。
    SideEffect { homeMiniPlayerRestingBottom.value = miniPlayerRestingBottom }

    // 音频页头部（TabRow）吸顶状态，由 AboutAppTabContent 回报，用于动态控制状态栏显隐
    var audioHeaderCollapsed by remember { mutableStateOf(false) }

    // Status Bar & Navigation Bar Control — 单一状态栏控制源
    val view = LocalView.current
    val isDarkTheme = MiuixTheme.colorScheme.background.luminance() < 0.5f
    // 2026-10-28 用户反馈"浅色播放器时系统状态栏经常会因为各种操控变成深色状态栏（图标变白）"：
    // 原逻辑在播放器展开过半（overlayHasFocus）时硬写 false（白图标），而播放页
    // PlayerOverlayScreen 自己写的是 !isDarkTheme（浅色主题=深色图标，其底色恒为
    // 主题 surface）——两个写入方交替覆盖，谁最后重组谁赢，浅色播放页就时对时错。
    // 现统一：无论播放器开合，主页都写与播放页相同的 !isDarkTheme，播放页底色
    // 本就恒为主题表面色，图标深浅只随主题，写入值一致后竞争自然消失。
    // （原 derivedStateOf(overlayHasFocus) 仅此处使用，一并删除。）
    //
    // 2026-12-09 用户「系统浅色 + 播放界面局部深色，展开后正常，切换下一首又变回深色
    // 模式状态栏」：上一条"写入值一致"的前提是播放页跟随全局深浅 —— 一旦用户在编辑面板
    // 给播放界面单独选了深浅档，两者**不存在**共同值，竞争又回来了（切歌让 HomeScreen
    // 重组，它就抢着按全局值覆盖）。所以再加一道门：播放界面展开期间由它独占系统栏，
    // 本页整段跳过写入（[LocalPlayerOwnsSystemBars]）。
    // ⚠️ 2026-12-12：这扇门以前是 CompositionLocal 传布尔值，而播放页与本页是**兄弟节点**，
    // 传不过来、本页恒读 false，等于没门。现在改成读全局可变状态（.value）。
    val playerOwnsSystemBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current.value
    if (!view.isInEditMode && navigationState is HomeNavigationState.Main && !playerOwnsSystemBars) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    val tabStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()

    // 无网启动提示：与更新弹窗同款 miuix WindowDialog（本次启动仅提示一次），
    // 内容用上次启动的快照，已缓存的歌曲可离线播放
    var showOfflineDialog by remember { mutableStateOf(false) }
    var showOfflineSheet by remember { mutableStateOf(false) }

    // ── 播放界面首次使用提醒（2026-12-14 用户「用屏蔽歌手页屏蔽失败弹窗做一个播放界面首次使用的
    // 提醒，用户展开播放界面一秒后再弹出」）──
    // 只在**首次**展开播放界面时弹一次：用 prefs 持久化「已知晓」，点按钮或关掉都算知晓。
    // 触发条件 = 播放界面静止铺满（playerSheet.visibleAtRest，过渡/拖拽中不算）持续 1 秒。
    // 弹出后若用户收回播放界面，弹窗跟着关（不悬在首页上），下次展开仍会再提醒。
    var showPlayerEditGuide by remember { mutableStateOf(false) }
    LaunchedEffect(playerSheet, updatePrefs) {
        if (updatePrefs.getBoolean("player_edit_guide_shown", false)) return@LaunchedEffect
        snapshotFlow { playerSheet?.visibleAtRest == true }
            .distinctUntilChanged()
            .collectLatest { atRest ->
                if (!atRest) {
                    showPlayerEditGuide = false
                    return@collectLatest
                }
                delay(1000L)
                // 1 秒内被收回（atRest 已翻回 false）会走 cancel，不会走到这里
                if (!updatePrefs.getBoolean("player_edit_guide_shown", false)) showPlayerEditGuide = true
            }
    }
    val hapticFeedback = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (!viewModel.isNetworkAvailable()) {
            showOfflineDialog = true
            showOfflineSheet = true
        }
    }
    LaunchedEffect(showOfflineDialog) {
        if (!showOfflineDialog && showOfflineSheet) {
            delay(400)
            showOfflineSheet = false
        }
    }
    MgaideWindowDialog(
        show = showOfflineSheet,
        // 2026-11-23 用户反馈「新的弹窗我没有看到玻璃效果」：
        // HomeScreen 不走 MgListPage，LocalSecondaryPageBackdrop 是 null，
        // 弹窗拿不到采样源就退回不透明 containerColor。这里显式传本页背板
        //（homeScreenBlurBackdrop 由 HomeScreen 自己写入，弹窗在 Scaffold popup 槽、
        // 与背板挂载的内容 Box 是兄弟关系，不会自采样）。
        backdrop = homeScreenBlurBackdrop.value,
        title = tr("当前无网", ja = "ネットワークなし", en = "No network", hk = "目前無網"),
        summary = tr(
            "未检测到网络连接，正在使用上次启动的内容。已缓存的歌曲可离线播放，未缓存的内容暂时无法播放。",
            ja = "ネットワークに接続されていません。前回起動時の内容を表示しています。キャッシュ済みの曲はオフライン再生できます。",
            en = "No network connection. Showing content from the last launch. Cached songs still play offline.",
            hk = "未偵測到網絡連接，正在使用上次啟動嘅內容。已緩存嘅歌曲可以離線播放。"
        ),
        onDismissRequest = { showOfflineDialog = false }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showOfflineDialog = false }
        MiuixIndicationProvider {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MgDialogTextButton(
                    text = tr("知道了", ja = "了解", en = "Got it", hk = "知道喇"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        showOfflineDialog = false
                    },
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }

    // 播放界面首次使用提醒（2026-12-15 改两段式，见 PlayerGuideDialog）：
    // 第一段「左右滑动查看评论与歌词」素材 91795，第二段「长按空白处可进行个性化」素材 91792。
    // 点「我已知晓」/「跳过」/直接关掉都算知晓，写入 prefs 后不再弹。
    PlayerGuideDialog(
        show = showPlayerEditGuide,
        backdrop = homeScreenBlurBackdrop.value,
        onFinish = {
            updatePrefs.edit().putBoolean("player_edit_guide_shown", true).apply()
            showPlayerEditGuide = false
        },
    )

    // 搜索页「清空搜索历史」确认（Miuix WindowDialog，与其它确认弹窗同款布局）
    MgaideWindowDialog(
        show = showClearSearchHistoryDialog,
        backdrop = homeScreenBlurBackdrop.value,
        title = tr("清空搜索历史", ja = "検索履歴を消去", en = "Clear search history", hk = "清空搜尋記錄"),
        summary = tr("清空后无法恢复。", ja = "消去すると元に戻せません。", en = "This cannot be undone.", hk = "清空後無法復原。"),
        onDismissRequest = { showClearSearchHistoryDialog = false }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showClearSearchHistoryDialog = false }
        MiuixIndicationProvider {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MgDialogTextButton(
                    text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                    onClick = { showClearSearchHistoryDialog = false },
                    modifier = Modifier.weight(1f),
                )
                MgDialogTextButton(
                    text = tr("清空", ja = "消去", en = "Clear", hk = "清空"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        SearchPrefs.clear(context)
                        searchHistory = emptyList()
                        showClearSearchHistoryDialog = false
                    },
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }

    // 登录失效提醒（2026-12-15 用户「动态页的列表顶部可以加一个横向的长方体卡片用来显示
    // 所有失效的绑定平台，然后之前那个弹窗式提醒就不要了」）：弹窗整段移除。
    // 这里只保留「抖音凭据落盘但解不出来 / 缺 sessionid」的启动检查：发现即清态并登记进
    // LoginExpiredRegistry，由动态页顶部的「绑定平台已失效」卡片展示（B 站 / 网易云各自在
    // 失效时调 notifier，同样只是登记，不再弹窗）。
    LaunchedEffect(Unit) {
        delay(1_000)
        val appContext = context.applicationContext
        val douyin = com.sennagiapp.mgaide.data.douyin.DouyinAuth
        if (douyin.hasStoredCredential(appContext) &&
            douyin.cookie(appContext)?.let { cookie ->
                cookie.split(";").none { part ->
                    val t = part.trim()
                    t.startsWith("sessionid=", ignoreCase = true) && t.length > "sessionid=".length
                }
            } != false
        ) {
            douyin.clear(appContext)
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("douyin")
        }
    }

    // 收藏内容失效提醒（2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，以用于失效时
    // 能够弹窗提示用户该内容失效，是否移除」）：曲库/FM 里查不到的收藏，用本地记录的快照
    // 报出歌名/歌手/封面问一次。与登录失效弹窗一样**全局挂载**，不依赖当前在哪个页面。
    val invalidFavoritesPrompt by viewModel.favoriteInvalidPrompt.collectAsState()
    InvalidFavoritesDialog(
        entries = invalidFavoritesPrompt,
        onRemove = { viewModel.removeInvalidFavorites(invalidFavoritesPrompt) },
        onDismissRequest = { viewModel.dismissInvalidFavoritesPrompt() },
    )

    // 一镜到底期间的原位卡片隐藏走 CompositionLocal：与浮层的 if 在同一次组合里求值，
    // 收起结束那一帧浮层移除、卡片同帧恢复 —— 既不闪，也不会在收回途中露出原卡。
    //
    // 同时把「进入二级页后 mini 播放器的下沿」交给二级页（编辑悬浮底栏与它底边重合，见
    // LocalMiniPlayerBottomOffset 的注释）。该值从屏幕底边起算、已含导航条。
    CompositionLocalProvider(
        LocalMorphSourceCard provides morphingSourceCard,
        LocalMiniPlayerBottomOffset provides miniPlayerRestingBottom,
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Initial 通道只观察不消费：搜索历史「待删除」态下，落在胶囊区以外的任意一处
            // （含顶栏、底栏、其它板块）都退出该态，胶囊自身的点击照常分发。
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (searchHistoryDeleting.value == null) continue
                        val pressed = event.changes.firstOrNull { it.pressed } ?: continue
                        val bounds = searchHistoryChipsBounds.value
                        if (bounds == null || !bounds.contains(pressed.position)) {
                            searchHistoryDeleting.value = null
                        }
                    }
                }
            },
    ) {
        val downloadState by viewModel.downloadState.collectAsState()
        val downloadProgress by viewModel.downloadProgress.collectAsState()
        val currentDownloadItem by viewModel.currentDownloadItem.collectAsState()
        val shareState by viewModel.shareState.collectAsState()
        val shareProgress by viewModel.shareProgress.collectAsState()

        // 大屏左栏由 NavGraph 主壳（LocalRailState）统一管理，HomeScreen 只读（全 App 唯一一份）。
        val railState: GlassNavigationRailState = LocalRailState.current
            ?: rememberGlassNavigationRailState(initialExpanded = false)
        // 2026-12-11 用户「大屏时不需要显示未折叠的标题…左侧栏折叠成为顶栏后顶部的标题要淡化消失，
        // 之前你好像只做了子页面的适配」：主 tab 页（工具 / 动态）此前漏了子页模板
        // MgSecondaryPage 那套大屏标题口径，这里补齐同一份判据，供两处顶栏共用。
        //  · isRailWideUi   —— 左栏在位的大屏形态，决定是否挂大标题展开态；
        //  · topBarTitleAlpha —— 标题 alpha 直读 railState.progress，与左栏 morph 共用同一条曲线
        //    （侧栏折叠成药丸 → progress 0 → 标题淡出；点回侧栏 → 淡入），不另开动画。
        // 手机形态 / 手机横屏（左栏不在位）走 else，标题恒显、行为不变。
        //
        // 2026-12-13 用户「手机横屏时会受到平板的逻辑影响不显示折叠标题和非折叠标题」：
        // 原判据只看 `LocalRailState != null && 窗口宽 ≥ 600dp` —— 手机横屏宽 812dp 必然命中，
        // 而它根本没有左栏，progress 恒 0 → 标题 alpha 恒 0，两种标题全没了。
        // 改用与 NavGraph.railMounted 同一口径（短边 ≥ 600dp 才是大屏），手机横屏不再误入。
        val isRailWideUi = LocalRailState.current != null &&
            com.sennagiapp.mgaide.ui.home.rememberIsWideUi() && !isPhoneLandscapeLive
        val railTitleFollow = isRailWideUi && LocalRailTitleFollow.current
        val topBarTitleAlpha: () -> Float = if (railTitleFollow) {
            { (railState.progress).coerceIn(0f, 1f) }
        } else {
            { 1f }
        }
        // mini 播放器/全屏播放界面要「算上左栏区域」：让位宽度必须与主壳**同一个数、同一条时间线**。
        // 2026-11-25 按 Mishka 契约：不再自己开 `animateDpAsState(tween(320))`，
        // 直接取 `RailFootprintWidth（Margin + ExpandedWidth = 262dp） × railState.progress`
        // —— progress 是玻璃栏自己 morph 出来的连续值，两边天然同帧对齐。
        val railFootprint = RailFootprintWidth
        val railContentPad by remember(railState, railFootprint) {
            derivedStateOf {
                // 8.6.642 用户「大屏竖屏时 mini 播放器要处于下层，现在会受影响挤到右边」：
                // 竖屏悬浮语义（8.6.635 item 8）让位恒 0 —— 原判据 isWideScreenLandscape ||
                // isWideScreenPortrait 在平板竖屏命中后者，mini 被展开的侧栏让位量推走。
                // 只剩横屏并排形态需要让位。
                if (isWideScreenLandscape) {
                    railFootprint * railState.progress
                } else {
                    0.dp
                }
            }
        }

        // 播放界面的开关不再需要「两个布尔量双向回写」：它的真相是 NavGraph 主壳里那个连续的
        // progress，本页只读不写（迷你播放器触发 open/close 也是写同一个对象）。

        // 2026-12-01 用户「左侧栏展开和收起时，右侧内容宽度会发生变化，MGAide 和 Mishka
        // 分别是怎么处理的，他们的看起来很流畅」：
        //
        // 这里原来套了一层 `animateDpAsState(tween(320, FastOutSlowInEasing))`，
        // 而它的 target 本身已经是 `railState.progress`（玻璃栏自己 morph 出来的连续值）。
        // 于是同一次折叠被两条时间线各跑一遍：侧栏按自己的曲线走，内容被 320ms 匀速包一层，
        // 中途始终差一截 —— 就是「看起来不流畅」的直接来源。Mishka 没有这层，
        // 它把 `railState.progress` 直接下发给内容（`LocalTopBarStartInset` 函数类型）。
        // 现在照做：直接透出，单一动画源。
        val railContentInset = LocalRailContentInset.current

        // 横屏搜索顶栏偏移同样由主壳统一处理，这里归零
        val searchRailOffset = animateDpAsState(
            targetValue = 0.dp,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "searchRailOffset"
        )

        val toolsScrollBehavior = MiuixScrollBehavior()

        // 2026-11-26 用户「顶部的搜索去掉，然后换上和我的页一样的上滑才显示出来的
        // miuix 顶部渐进式淡化模糊」：动态页换成 GlassTopAppBar 后需要自己的滚动行为，
        // 由 DynamicScreen 的 nestedScroll 喂给顶栏，band 才会随滚动浮出。
        val dynamicScrollBehavior = MiuixScrollBehavior()

        // MIUIX 基础 backdrop 层（带背景色绘制），kyant backdrop 必须在同一 modifier 链上应用（不能嵌套在子 Box 上）
        // 参考 hyper_schedule-master 的 CourseEditScreen 结构
        val advancedMaterial = LocalAdvancedMaterialEnabled.current
        val wallpaperBackdropColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
        val screenBackdrop = rememberScreenBackdrop(backgroundColor = wallpaperBackdropColor)
        // 2026-12-19 之前的做法是给覆盖层盒挂一块 layerBackdrop(subPageBackdrop) 让 mini 采：
        // ① 它是 fillMaxSize 整屏离屏层，浮层还在卡态的那几帧（快照就位前）盒子里大片空白，
        //    以底色填充后盖在主内容上 —— 用户看到的「打开一瞬间全屏闪白」；
        // ② 浮层没铺满时（展开/收缩途中）大片透明，mini 落上去模糊出灰黑 ——
        //    用户看到的「打开关闭时 mini 变灰黑闪烁」。两个症状同一来源，整块去掉。
        // 形变期间 mini 不再采样任何层，直接走实色（见下方 HomeBottomControls 的 miniBackdrop）。
        // 把 mini / 底栏用的这块背板透给 NavGraph 的过渡态合成器。
        //
        // 过渡态原先采的是挂在 NavDisplay 上的另一块背板，而那块会把「底栏 + mini 条
        // 自己」也录进去 —— 玻璃采到玻璃，糊第二遍，所以过渡态明显比静止态更浓、更不透
        //（2026-11-23 用户反馈「过渡态会更模糊，没那么透」）。
        // 这里把它交出去，让过渡态与静止态采同一块干净画面。
        // 用 SideEffect 而不是直接赋值：赋值属于副作用，要在组合成功提交后再写。
        androidx.compose.runtime.SideEffect {
            if (com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop.value !== screenBackdrop) {
                com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop.value = screenBackdrop
            }
        }
        // 离开组合时清掉，免得过渡态拿着一个已经释放的图层去采样。
        // 只清「自己写进去的那一份」：新实例可能已经抢先写入，误清会把它一起清掉。
        androidx.compose.runtime.DisposableEffect(screenBackdrop) {
            onDispose {
                if (com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop.value === screenBackdrop) {
                    com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop.value = null
                }
            }
        }
        val anyMorphOverlayVisible = showFavoritesMorphDetail || showPlaylistMorphDetail || showAlbumMorphDetail ||
            showListeningHistoryMorph || showMineSubpageMorph || showDynamicPostMorph
        // 六条一镜到底入口的全集。上面那个只覆盖浮层盒里的几页（缺搜索结果详情、
        // 音乐库分类页，那两层本就不在这个盒里），判「底栏进没进二级页」要用这份全的。
        val anyMorphPageOpen = showFavoritesMorphDetail || showPlaylistMorphDetail || showAlbumMorphDetail ||
            showSearchResultDetail || showListeningHistoryMorph ||
            showMineSubpageMorph || showCategoryMorph || showDynamicPostMorph
        // mini 沉降复位兜底（2026-12-05 用户「小镇手册二级页退出到首页，mini 播放器忘记上移」）：
        // openMineSubpageMorph 会把 mini 沉下去（miniPlayerMorphOffsetY → target），但浮层有
        // 三条「无动画瞬间消失」的路径 —— navigateFromTownMorph 跳真实路由、tab 切换强退、
        // closeMineSubpageMorph —— 它们只复位模糊/缩放，不复位 mini 沉降，mini 就留在沉底位置。
        // 这里统一兜底：所有浮层关完且 mini 还没回位时，把它拉回原位。
        LaunchedEffect(anyMorphPageOpen) {
            if (!anyMorphPageOpen && miniPlayerMorphOffsetY.value != 0f) {
                miniPlayerMorphOffsetY.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
            }
            // 平板动态帖子详情同理：下沉位移也要归位（三条无动画消失路径会跳过
            // startDynamicPostMorphBack）。
            if (!anyMorphPageOpen && dynamicPostMiniOffset.value != 0f) {
                dynamicPostMiniOffset.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
            }
        }
        // 竖屏底栏的归属（2026-12-04 用户「底栏不进一镜到底页做得不对，让它跟着旧页面被
        // 压下去就行了，而不是自己消失不见」）：它现在声明在 chrome 形变层里
        // （见 HomeBottomNavigationBar），冻结时随整页快照一起缩小+模糊，不再需要
        // 8.6.601 那条 showNavigation=false 的凭空隐藏。
        // 只有不走 morph 的机型（Android 11/12，没有快照可压）才开页即藏 ——
        // 否则底栏会一直浮在二级页之上。
        // 「一镜到底」开关关闭时，受开关管的那几页（收藏 / 歌单 / 听歌记录 / 专辑速听 /
        // 动态详情 / 小部件 / 音乐库分类）同样没有快照可压，也要开页即藏；
        // 只有搜索结果详情仍只看 supportsMorph、照旧随整页快照被压下去。
        val morphlessPagesOpen = anyMorphPageOpen && !showSearchResultDetail
        val bottomBarHiddenWithoutMorph =
            (anyMorphPageOpen && !supportsMorph) || (morphlessPagesOpen && !morphTransitionEnabled)

        // 顶栏模糊材质：以页面 surface 色为基准半透明叠色（随主题自适应），
        // 让顶栏与页面背景同色系；滚动内容透出 25% 保留「毛玻璃」质感。
        // 旧实现用白/黑 30% 叠色 + saturation 1.2f，会把顶栏整体提亮/压暗并增强饱和度，
        // 与页面背景（浅灰/米色/彩色主题）形成明显色差——音频/工具/搜索三页顶栏皆中招。
        val topAppBarColors = if (advancedMaterial) BlurDefaults.blurColors(
            blendColors = listOf(
                BlendColorEntry(
                    rgbGradientPageBase(MiuixTheme.colorScheme.surface).copy(alpha = 0.75f),
                    BlurBlendMode.SrcOver
                )
            ),
            brightness = 0f,
            contrast = 1f,
            saturation = 1f
        ) else null
        // 底栏（及与其同材质的 mini / 编辑操作条）原来走白玻璃：White@0.8 Screen + saturation 1.2，
        // 叠在页面上会整体提白发亮，和页面底色差一档（2026-11-02 用户口径：底栏有点偏白，最初没有那层白）。
        // 现与顶栏、二级页底栏统一：以页面 surface 色为基准 SrcOver 半透明，饱和度不再加成，
        // 深浅由主题自带的 surface 决定，不再需要 isDark 兜底判断。
        val blurColors = if (advancedMaterial) BlurDefaults.blurColors(
            blendColors = listOf(
                BlendColorEntry(
                    rgbGradientPageBase(MiuixTheme.colorScheme.surface).copy(alpha = 0.7f),
                    BlurBlendMode.SrcOver
                )
            ),
            brightness = 0f,
            contrast = 1f,
            saturation = 1f
        ) else null

        // 共享变量（需要在外层 Box 之前定义，底栏在 Box 外面使用）
        val bottomBarHidePx = with(density) {
            (80.dp + WindowInsets.navigationBars.getBottom(this).toDp()).toPx()
        }
        // 2026-11-24 用户要求「把长按进入小组件编辑态时底栏向下收缩的动画改成点击底栏
        // 右侧搜索按钮收缩时的收缩动画，展开动画也是。如果有其他收起和展开底栏的
        // 旧动画场景也一并帮我改了」：
        // 编辑态不再用「整体往下平移」，改为与搜索按钮完全同一套 dock 收起动画
        // （向底部中心等比缩小 + 模糊消失）。两个入口共用同一个 transition，
        // 由下面的 bottomBarDockTarget 统一驱动。
        // 编辑态共用同一套收放曲线后，原来的纯平移偏移量保留给「我的」页下拉手势
        // （那个是跟手的，不是动画），编辑态部分不再叠加位移。
        val bottomBarTranslationY = when {
            selectedBottomTabIndex == 2 -> mineDashboardDragProgress * bottomBarHidePx
            else -> 0f
        }
        // 底栏右侧独立搜索按钮（2026-11-21 用户要求：与原有搜索页并存）。
        // 点它打开新的独立搜索页 HomeSearchPage（miuix 标准玻璃顶栏 + SearchBar 联动），
        // 原有「搜索」tab 与它的页面保持不动。
        // 顶栏内联搜索（2026-11-21 照 Melox 做法重做）：搜索框挂在顶栏 bottomContent 槽位，
        // 点搜索钮就地展开（miuix SearchBar 自带展开动画），不跳新页面。
        // 玻璃搜索浮层（miuix 官方 GlassSearchOverlay，整页覆盖）
        var glassSearchExpanded by remember { mutableStateOf(false) }
        // 顶栏/页面退场透明度（官方 rememberGlassSearchBarAlpha）：进搜索时顶栏与内容一起
        // 淡出，搜索浮层淡入 —— 这就是「联动」的来源，不接这个顶栏会纹丝不动。
        val glassSearchBarAlpha = com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha(
            glassSearchExpanded
        )
        // 底栏 / mini 退场：**完全照搬搜索浮层关闭钮那套官方双曲线**（2026-11-22 用户要求
        // 「这个模糊效果才是官方效果，更符合官方设定」）。
        //
        // ① 几何进度 glassDockProgress —— tween(400, SearchModeEasing)：
        //    官方那条把 1 秒弹簧压进 400ms 的近临界阻尼解析解，起步快、末尾极轻收敛。
        //    位移/缩放都吃它，进出对称（与关闭钮的 translationX/scale 同源）。
        // ② 模糊浓度 glassDockBlurProgress —— tween(150, Linear)。
        //    ⚠️ 语义是「退场进度」（0 = 常态清晰, 1 = 完全退场），与官方 cancelAlpha
        //    的「可见度」相反，所以公式是 blur = 50 × 进度，**不是** 50 × (1 - 进度)。
        //    （上一版照抄官方公式导致常态下 1-0 = 1，底栏一直 50px 糊着。）
        //    延迟：进搜索立即起糊（底栏要走，不用等）；出搜索延迟 100ms 再从糊到清
        //    （等底栏先落位，与官方关闭钮「先到位再变清楚」同一层次感）。
        // 2026-11-24 用户要求：编辑态底栏收放也走这套动画。
        // 搜索态与编辑态合并成一个驱动布尔，两条路径共用同一组曲线与参数。
        // 2026-12-12 用户「长按进入编辑态和退出编辑态时的 mini 播放器出现和消失动画要和
        // 进退搜索页的一样」：此前这里只含 libraryEditMode / mineHideBottomBar，收藏页与
        // 四个分类页的编辑态漏在外面 —— 它们的 mini 只走了下面那条「下移 + 淡出」的老动画
        //（没有模糊、也不是缩放），所以和搜索态不一样。补齐后所有编辑态同一条曲线。
        val bottomBarDockTarget = glassSearchExpanded || libraryEditMode || mineHideBottomBar ||
            favoritesEditMode || playlistEditMode || CategoryEditModeActive.value
        val glassDockTransition = androidx.compose.animation.core.updateTransition(
            bottomBarDockTarget,
            label = "glassDock",
        )
        val glassDockProgress by glassDockTransition.animateFloat(
            transitionSpec = {
                androidx.compose.animation.core.tween(
                    durationMillis = 400,
                    easing = com.sennagiapp.mgaide.ui.search.SearchModeEasing,
                )
            },
            label = "glassDockProgress",
        ) { if (it) 1f else 0f }
        val glassDockBlurProgress by glassDockTransition.animateFloat(
            transitionSpec = {
                androidx.compose.animation.core.tween(
                    durationMillis = 150,
                    delayMillis = if (targetState) 0 else 100,
                    easing = androidx.compose.animation.core.LinearEasing,
                )
            },
            label = "glassDockBlurProgress",
        ) { if (it) 1f else 0f }

        // 「已经完全收起来了」——用动画进度判定，不要在按下的那一刻就为真：
        // 只有进度真跑完才需要把底栏 / mini 挪出屏幕外（去命中区域），
        // 收放动画本身照常播。derivedStateOf 保证只在翻转时重组一次。
        val bottomBarDockedAway by remember {
            androidx.compose.runtime.derivedStateOf { glassDockProgress >= 0.999f }
        }
        // 内容区上移进度：比淡出稍慢（220ms 缓出），让「滑走」看得出来
        val glassContentShift by animateFloatAsState(
            targetValue = if (glassSearchExpanded) 1f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "glassContentShift",
        )

        val bottomItems = remember(showToolsPage, dynamicUnread) {
            val tabs = if (showToolsPage) listOf(0, 1, 3, 2) else listOf(0, 3, 2)
            tabs.map { tab ->
                when (tab) {
                    0 -> MgBottomBarItem(id = 0, icon = AppIcons.MusicSolid, label = tr("音频", ja = "音楽", en = "Audio", hk = "音頻"))
                    1 -> MgBottomBarItem(id = 1, icon = MgaideIcons.All, label = tr("工具", ja = "ツール", en = "Tools", hk = "工具"))
                    2 -> MgBottomBarItem(id = 2, icon = MgaideIcons.ContactsCircle, label = tr("我的", ja = "マイ", en = "Mine", hk = "我嘅"))
                    3 -> MgBottomBarItem(id = 3, icon = MgaideIcons.GlobalVpn, label = tr("动态", ja = "動態", en = "Dynamic", hk = "動態"), badge = dynamicUnread)
                    else -> MgBottomBarItem(id = tab, icon = MgaideIcons.GlobalVpn, label = tr("动态", ja = "動態", en = "Dynamic", hk = "動態"), badge = dynamicUnread)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // 竖屏大屏的「展开侧栏」悬浮按钮已移除（2026-11-25）：
            // 左栏收敛到 NavGraph 主壳的那一份 `GlassNavigationRail`，折叠态是组件自带的
            // 左上角浮动药丸（自带折叠/展开按钮）。这里再画一个手写按钮就是两个入口叠在一起，
            // 也正是「左栏和右侧布局相性不好」里那个多余的一层。

            // 整屏录制供侧栏与顶栏采样；内容区单独避让侧栏。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 采样层覆盖**整屏**（含侧栏那块）：侧栏浮在它上面，
                    // 顶栏模糊在侧栏区域下面采到的就是这层录下的画面。
                    // 让这一层成为采样源：迷你条在它之外，不会被采到。
                    //
                    // ⚠️ layerBackdrop 必须包住内容区位移/淡化的 graphicsLayer。
                    // 采样层录的是本节点**自身**的内容；若变换挂在它外面，录进背板的
                    // 永远是「没上移、没淡化」的原位画面 —— 于是 dock 动画期间内容区
                    // 真实在滑走/淡出，mini 与底栏的玻璃却一直渲染同一张旧的下方内容，
                    // 与停下后的材质对不上（2026-11-22 用户反馈「运动时渲染的是
                    // 下方内容，没有实时变化」）。
                    // 变换放进盒内后，背板录制的是子 GraphicsLayer 的引用，
                    // 回放按其当前 alpha/translationY 取，采样全程实时。
                    // ⚠️ 2026-11-26 用户「横屏一点动态页就闪退了」——
                    // 采样层**不能挂在这个根 Box 上**：搜索页顶栏（StyledTopBarContainer →
                    // Modifier.textureBlur(backdrop = screenBackdrop)）是它的**子孙节点**，
                    // 录进背板的内容里就包含采样者自己的祖先 → libhwui 的 RenderNode
                    // 形成引用环，prepareTreeImpl 无限递归爆栈（native SIGSEGV，
                    // 512 帧全是 prepareTreeImpl）。采样层因此下移到内容盒（见下面的
                    // Box(2449)），让顶栏/底栏/mini 都成为它的**兄弟**。
                    // 位移/淡化的每一帧都强制背板重录：draw 里读动画态即注册绘制失效。
                    // 重录成本极低（子内容已是 GraphicsLayer 引用，只重录「底色 + drawLayer」），
                    // 但保证背板必然与真实画面同步，不依赖图层引用回放是否实时。
                    .drawBehind {
                        glassContentShift
                        glassSearchBarAlpha.value
                    }
            ) {
            // 2026-11-25 整体架构（修正）：**这里不再给容器加左 padding**。
            //
            // 上一版我把 padding(start) 加在了这个容器上，而 HorizontalPager 就在它里面，
            // 于是「音频/工具/搜索/我的」四个页面连同各自的页面背景一起被压进右半边 ——
            // 用户看到的就是「首页的四个页面仍然是和左边切割的」。
            //
            // 正确做法：Pager 与页面背景保持整屏（这样四个页面自身是全屏的，
            // 侧栏底部透出的是本页背景），避让量由各页面**内部**去用
            // LocalRailContentInset 处理（各自的列表/顶栏内容）。
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 2026-11-26 采样层落点（原挂在最外层根 Box 上，导致搜索页顶栏
                    // self-sample → RenderNode 引用环 → 横屏进动态页 native 爆栈闪退）：
                    // 挂在**只包含页面内容**的这一盒上，于是顶栏 / 底栏 / mini 播放器
                    // 都是它的兄弟节点，谁采样它都不会把祖先录进去。
                    // 顺序很关键：放在 graphicsLayer **之前**，背板录到的才是
                    // 「已经上移/淡化过」的实时画面（与原先的语义一致）。
                    // 高级材质关闭时**也要录背板**：底栏 / mini 关闭态仍是 miuix 胶囊，
                    // 只是材质换成实色；而 miuix 的颜色混合着色器只改 RGB 不改 alpha，
                    // 背板像素 alpha 为 0 时直接原样返回 —— 不录背板，实色材质画不出任何东西，
                    // 胶囊只剩描边（2026-12-13「很多控件直接透明了」的根因）。
                    // 录制本身不产生模糊，代价只是一张图层，关闭态可接受。
                    .then(if (screenBackdrop != null) Modifier.layerBackdrop(screenBackdrop) else Modifier)
                    // 进搜索态：内容区**上移 + 淡化消失**（小米官方新做法）。
                    // 不是跟着顶栏一起缩放模糊 —— 顶栏只缩自己的内容层，内容区单独往上走。
                    //
                    // 位移单独走一条 220ms 的缓出曲线，不复用 alpha 那条 150ms 线性：
                    // 位移比淡出稍慢一点，视觉上才是「往上滑走」而不是「原地消失」。
                    .graphicsLayer {
                        val p = glassContentShift
                        alpha = glassSearchBarAlpha.value
                        translationY = -40.dp.toPx() * p
                    }
            ) {
                    AnimatedContent(
                        targetState = navigationState,
                        transitionSpec = {
                            // 临时禁用动画测试 graphicsLayer 冲突
                            EnterTransition.None.togetherWith(ExitTransition.None)
                        },
                        label = "DetailTransition"
                    ) { navState ->
                        when (navState) {
            is HomeNavigationState.CategoryDetail -> {
                val detailState = navState.data
                val categoryListState = rememberLazyListState()
                val context = LocalContext.current
                val haptic = LocalHapticFeedback.current
                val isFavoritesDetail = detailState.title == "音乐收藏"
                val showDetailActions = isFavoritesDetail
                val isActiveNavState = navState === navigationState

                LaunchedEffect(isActiveNavState, detailState.title) {
                    if (isActiveNavState && isFavoritesDetail) {
                        viewModel.requestSyncIfStale(minIntervalMs = 15_000L)
                    }
                }

                var isDetailEditMode by rememberSaveable(detailState.title) { mutableStateOf(false) }
                var showDetailSortSheet by remember(detailState.title) { mutableStateOf(false) }
                var detailSortMode by rememberSaveable(detailState.title) { mutableStateOf(MusicLibrarySortMode.AddedTimeDesc) }
                var detailSelectedKeys by remember(detailState.title) { mutableStateOf<Set<String>>(emptySet()) }

                // 音乐收藏(CategoryDetail)编辑态：系统返回先退出编辑，而非关闭详情页
                // （播放界面开着时让位给"关播放界面"）
                BackHandler(enabled = isDetailEditMode && !playerOverlayOpen) {
                    isDetailEditMode = false
                    detailSelectedKeys = emptySet()
                }

                val detailBaseList = remember(detailState.title, detailState.list, favoritesList) {
                    when (detailState.title) {
                        "音乐收藏" -> favoritesList
                        else -> detailState.list
                    }
                }

                val displayedDetailList = remember(detailBaseList, showDetailActions, detailSortMode) {
                    if (!showDetailActions) return@remember detailBaseList
                    when (detailSortMode) {
                        MusicLibrarySortMode.AddedTimeDesc -> detailBaseList.asReversed()
                        MusicLibrarySortMode.AddedTimeAsc -> detailBaseList
                        MusicLibrarySortMode.DateDesc -> detailBaseList.sortedByDescending { musicDateSortKey(it.date) }
                        MusicLibrarySortMode.DateAsc -> detailBaseList.sortedBy { musicDateSortKey(it.date) }
                        MusicLibrarySortMode.TitleAsc ->
                            detailBaseList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
                        MusicLibrarySortMode.TitleDesc ->
                            detailBaseList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
                    }
                }

                val detailSelectedItems = remember(displayedDetailList, detailSelectedKeys) {
                    if (detailSelectedKeys.isEmpty()) {
                        emptyList()
                    } else {
                        displayedDetailList.filter { detailSelectedKeys.contains(it.stableKey()) }
                    }
                }

                val headerCover = remember(detailState.title, detailBaseList) { detailBaseList.lastOrNull()?.cover }
                val coverIsLight by produceState<Boolean?>(initialValue = null, key1 = headerCover) {
                    if (headerCover.isNullOrBlank()) {
                        value = null
                        return@produceState
                    }
                    try {
                        val request = ImageRequest.Builder(context)
                            .data(headerCover)
                            .allowHardware(false)
                            .build()
                        val result = context.imageLoader.execute(request)
                        val drawable = (result as? SuccessResult)?.drawable ?: return@produceState
                        val bitmap = drawable.toBitmap()
                        val dominant = withContext(Dispatchers.Default) {
                            Palette.from(bitmap).generate().getDominantColor(Color.Black.toArgb())
                        }
                        value = ColorUtils.calculateLuminance(dominant) > 0.6
                    } catch (_: Exception) {
                        value = null
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                ) {
                    val density = LocalDensity.current
                    val headerHeight = 340.dp
                    
                    val fadeStartPx = with(density) { (headerHeight - 80.dp).toPx() }
                    val fadeEndPx = with(density) { (headerHeight - 40.dp).toPx() }

                    val firstVisibleItemIndex by remember { derivedStateOf { categoryListState.firstVisibleItemIndex } }
                    val firstVisibleItemScrollOffset by remember { derivedStateOf { categoryListState.firstVisibleItemScrollOffset } }

                    val titleAlpha by remember {
                        derivedStateOf {
                            if (firstVisibleItemIndex > 0) 1f
                            else {
                                val offset = firstVisibleItemScrollOffset.toFloat()
                                if (offset < fadeStartPx) 0f
                                else ((offset - fadeStartPx) / (fadeEndPx - fadeStartPx)).coerceIn(0f, 1f)
                            }
                        }
                    }
                    val topBarBackgroundAlpha by remember {
                        derivedStateOf { titleAlpha.coerceIn(0f, 1f) }
                    }
                    val topBarSolidAlpha by remember {
                        derivedStateOf { titleAlpha.coerceIn(0f, 1f) }
                    }

                    val preferDarkStatusBarIcons by remember(isDarkTheme, isSearching, coverIsLight, topBarSolidAlpha) {
                        derivedStateOf {
                            if (isDarkTheme) return@derivedStateOf false
                            if (isSearching) return@derivedStateOf true
                            if (topBarSolidAlpha >= 0.55f) return@derivedStateOf true
                            coverIsLight ?: false
                        }
                    }
                    if (isActiveNavState && !view.isInEditMode) {
                        // 状态栏已由顶部统一的 SideEffect 控制，此处不再重复设置
                        val w = (view.context as Activity).window
                        w.statusBarColor = android.graphics.Color.TRANSPARENT
                        w.navigationBarColor = android.graphics.Color.TRANSPARENT
                    }

                    if (showDetailActions && showDetailSortSheet) {
                        MusicLibrarySortSheet(
                            current = detailSortMode,
                            onSelect = { mode -> detailSortMode = mode },
                            onDismissRequest = { showDetailSortSheet = false }
                        )
                    }

                    AnimatedContent(
                        targetState = isSearching,
                        transitionSpec = {
                            if (targetState && !initialState) {
                                (slideInVertically { it / 10 } + fadeIn(tween(220))).togetherWith(
                                    slideOutVertically { -it / 10 } + fadeOut(tween(180))
                                )
                            } else {
                                (slideInVertically { -it / 10 } + fadeIn(tween(220))).togetherWith(
                                    slideOutVertically { it / 10 } + fadeOut(tween(180))
                                )
                            }
                        },
                        label = "PlaylistDetailSearchContentTransition"
                    ) { searching ->
                        if (searching) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MiuixTheme.colorScheme.surface)
                            ) {
                                TopBarSection(
                                    tabs = tabs,
                                    selectedTabIndex = selectedTabIndex,
                                    onTabSelected = { selectedTabIndex = it },
                                    selectedSubTabIndex = librarySubTabIndex,
                                    onSubTabSelected = { librarySubTabIndex = it },
                                    isSearching = isSearching,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSearchActiveChange = { active -> 
                                        isSearching = active 
                                        if (!active) searchQuery = ""
                                    },
                                    isCategoryDetailVisible = true,
                                    categoryTitle = detailState.title,
                                    // 曲库固定在下标 1（推荐在前，FM 开关只影响后面的位置）
                                    libraryTabIndex = 1,
                                    onBackClick = {
                                        isSearching = false
                                        searchQuery = ""
                                        categoryDetailState = null
                                        viewModel.setExpandButtonVisible(true)
                                    },
                                    isTopBarVisible = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                )
                                SearchResultsContent(
                                    searchResults = displayedSearchResults,
                                    searchListState = searchListState,
                                    viewModel = viewModel,
                                    onSortClick = { showSearchSortSheet = true },
                                    searchSelectedTabIndex = 0,
                                    onSearchTabSelect = {},
                                    searchTabs = searchTabs,
                                    searchQuery = searchQuery,
                                    showSearchTabs = false,
                                    onMusicClick = { item, list -> viewModel.playMusic(item, list) },
                                    onLongClick = { item, list ->
                                        musicActionFromFavorites = false
                                        selectedMusicItem = item
                                        selectedMusicList = list
                                    }
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize().bounceOverscroll().zIndex(1f)) {
                                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                                    LazyColumn(
                                        state = categoryListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 120.dp)
                                    ) {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(headerHeight)
                                                    // 视差会把图片向下「拖尾」，容器裁切防止压住下方内容
                                                    .clipToBounds()
                                            ) {
                                                val headerHeightPx = with(density) { headerHeight.toPx() }
                                                // M3 carousel 口径：项（头图块）随列表全速滚出视口，项内视觉（图片）反向平移，
                                                // 使其以 (1 - maskIntensity) 倍速跟随 —— 位移 = maskIntensity × 已滚出像素，
                                                // 封顶 = 头图高 × maskIntensity，完全可见时为 0（只在进出视口时出现，见 Parallax）。
                                                // maskIntensity 由头图宽高比给出（340dp / 屏宽 ≈ 0.83 → ≈ 0.30）。
                                                // 头图整块必然滚出屏幕，位移侧永远在屏幕外 → 无需覆盖余量，只要 clipToBounds。
                                                AsyncImage(
                                                    model = headerCover,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .graphicsLayer {
                                                            val raw = if (categoryListState.firstVisibleItemIndex > 0) {
                                                                headerHeightPx
                                                            } else {
                                                                categoryListState.firstVisibleItemScrollOffset.toFloat()
                                                            }
                                                            // 位移挂在「项内视觉」上：项全速走，图片反向平移（M3 carouselParallaxScrollEffect）
                                                            translationY = Parallax.leadingExitShiftPx(
                                                                scrolledOutPx = raw,
                                                                itemMainAxisPx = size.height,
                                                                itemCrossAxisPx = size.width
                                                            )
                                                            // 非 M3 的加法：项尺寸随进度轻微放大（对应 M3「items change size when
                                                            // scrolled」在同一项内的等价表达）；不想要时删掉下面四行
                                                            val progress = (raw / headerHeightPx).coerceIn(0f, 1f)
                                                            val zoom = 1f + 0.06f * progress
                                                            scaleX = zoom
                                                            scaleY = zoom
                                                        }
                                                )
                                                if (!isFavoritesDetail) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(160.dp)
                                                            .align(Alignment.BottomCenter)
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    colors = listOf(
                                                                        Color.Transparent,
                                                                        Color.Black.copy(alpha = 0.7f)
                                                                    )
                                                                )
                                                            )
                                                    )
                                                    Text(
                                                        text = detailState.title,
                                                        fontSize = 32.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(18.dp))
                                        }
                                        if (showDetailActions) {
                                            item {
                                                Surface(
                                                    color = MiuixTheme.colorScheme.background,
                                                    contentColor = MiuixTheme.colorScheme.onBackground,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 20.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val canSort = !isDetailEditMode
                                                        Surface(
                                                            onClick = {
                                                                if (isDetailEditMode) {
                                                                    if (detailSelectedItems.isEmpty()) {
                                                                        Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                                                                    } else {
                                                                        detailSelectedItems.forEach { item ->
                                                                            viewModel.downloadMusicWithProgress(context, item) {}
                                                                        }
                                                                        Toast.makeText(context, tr("已添加 ${detailSelectedItems.size} 个下载任务", ja = "${detailSelectedItems.size} 件のダウンロードを追加しました", en = "Added ${detailSelectedItems.size} downloads", hk = "已加入 ${detailSelectedItems.size} 個下載任務"), Toast.LENGTH_SHORT).show()
                                                                    }
                                                                } else {
                                                                    showDetailSortSheet = true
                                                                }
                                                            },
                                                            enabled = true,
                                                            shape = CircleShape,
                                                            color = if (isDetailEditMode) MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                                     else if (canSort) MiuixTheme.colorScheme.surface 
                                                                     else MiuixTheme.colorScheme.surfaceVariant,
                                                            modifier = Modifier.size(44.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = if (isDetailEditMode) Icons.Filled.CloudDownload else Icons.Filled.SortByAlpha,
                                                                    contentDescription = if (isDetailEditMode) "Download" else "Sort",
                                                                    modifier = Modifier.size(22.dp),
                                                                    tint = if (isDetailEditMode) MiuixTheme.colorScheme.primary 
                                                                         else if (canSort) MiuixTheme.colorScheme.onSurface 
                                                                         else MiuixTheme.colorScheme.onSurfaceContainerVariant
                                                                )
                                                            }
                                                        }

                                                        Box(
                                                            modifier = Modifier.weight(1f),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (isDetailEditMode) {
                                                                FavoritesBulkActionBar(
                                                                    enabled = detailSelectedItems.isNotEmpty(),
                                                                    onRemoveFromFavorites = {
                                                                        if (detailSelectedItems.isEmpty()) {
                                                                            Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                                                                        } else {
                                                                            detailSelectedItems.forEach { item ->
                                                                                if (viewModel.isFavorite(item)) {
                                                                                    viewModel.toggleFavorite(item)
                                                                                }
                                                                            }
                                                                            val newList = detailState.list.filterNot { detailSelectedKeys.contains(it.stableKey()) }
                                                                            categoryDetailState = CategoryDetailState(
                                                                                title = detailState.title,
                                                                                list = newList,
                                                                                isPlaylistDetail = false,
                                                                                source = detailState.source
                                                                            )
                                                                            isDetailEditMode = false
                                                                            detailSelectedKeys = emptySet()
                                                                            Toast.makeText(context, tr("已取消收藏", ja = "お気に入りから外しました", en = "Removed from favorites", hk = "已取消收藏"), Toast.LENGTH_SHORT).show()
                                                                        }
                                                                    }
                                                                )
                                                            }
                                                        }

                                                        val canEdit = true
                                                        Surface(
                                                            onClick = {
                                                                if (isDetailEditMode) {
                                                                    isDetailEditMode = false
                                                                    detailSelectedKeys = emptySet()
                                                                } else {
                                                                    showDetailSortSheet = false
                                                                    isDetailEditMode = true
                                                                }
                                                            },
                                                            enabled = canEdit,
                                                            shape = CircleShape,
                                                            color = if (canEdit) MiuixTheme.colorScheme.surface else MiuixTheme.colorScheme.surfaceVariant,
                                                            modifier = Modifier.size(44.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = if (isDetailEditMode) Icons.Rounded.Close else AppIcons.List,
                                                                    contentDescription = if (isDetailEditMode) "Close" else "Edit",
                                                                    modifier = Modifier.size(if (isDetailEditMode) 20.dp else 22.dp),
                                                                    tint = if (canEdit) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceContainerVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            item {
                                                Spacer(modifier = Modifier.height(12.dp))
                                            }
                                        }
                                        items(
                                            count = displayedDetailList.size,
                                            key = { index ->
                                                displayedDetailList[index].stableKeyWithIndex(index)
                                            },
                                            contentType = { "recommendation_item" }
                                        ) { index ->
                                            val item = displayedDetailList[index]
                                            val key = item.stableKey()
                                            val isSelected = detailSelectedKeys.contains(key)

                                            RecommendationItem(
                                                item = item,
                                                onMusicClick = { clicked ->
                                                    if (showDetailActions && isDetailEditMode) {
                                                        val clickedKey = clicked.stableKey()
                                                        detailSelectedKeys =
                                                            if (detailSelectedKeys.contains(clickedKey)) detailSelectedKeys - clickedKey else detailSelectedKeys + clickedKey
                                                    } else {
                                                        viewModel.playMusic(clicked, displayedDetailList)
                                                    }
                                                },
                                                onLongClick = { clicked ->
                                                    if (showDetailActions && isDetailEditMode) {
                                                        val clickedKey = clicked.stableKey()
                                                        detailSelectedKeys =
                                                            if (detailSelectedKeys.contains(clickedKey)) detailSelectedKeys - clickedKey else detailSelectedKeys + clickedKey
                                                    } else {
                                                        musicActionFromFavorites = false
                                                        selectedMusicItem = clicked
                                                        selectedMusicList = displayedDetailList
                                                    }
                                                },
                                                isEditMode = showDetailActions && isDetailEditMode,
                                                isSelected = isSelected,
                                                onToggleSelect = {
                                                    if (showDetailActions && isDetailEditMode) {
                                                        detailSelectedKeys = if (isSelected) detailSelectedKeys - key else detailSelectedKeys + key
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isSearching) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .zIndex(2f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // ⚠️ 顺序很重要：必须先 statusBarsPadding() 再 background()。
                                    // 反过来（旧写法）时，背景只画在"内容那一段"，
                                    // 状态栏那一条始终是透明的 —— 滚动到实色时就会看到
                                    // "顶栏是实色、状态栏位置却是透的"，像被削掉一条。
                                    // 先 padding 会让 Box 自身高度含状态栏区域，背景自然铺满。
                                    .statusBarsPadding()
                                    .background(MiuixTheme.colorScheme.background.copy(alpha = topBarBackgroundAlpha))
                            ) {
                                TopBarSection(
                                    tabs = tabs,
                                    selectedTabIndex = selectedTabIndex,
                                    onTabSelected = { selectedTabIndex = it },
                                    selectedSubTabIndex = librarySubTabIndex,
                                    onSubTabSelected = { librarySubTabIndex = it },
                                    isSearching = isSearching,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSearchActiveChange = { active ->
                                        isSearching = active
                                        if (!active) searchQuery = ""
                                    },
                                    isCategoryDetailVisible = true,
                                    categoryTitle = detailState.title,
                                    // 曲库固定在下标 1（推荐在前，FM 开关只影响后面的位置）
                                    libraryTabIndex = 1,
                                    onBackClick = {
                                        isSearching = false
                                        searchQuery = ""
                                        categoryDetailState = null
                                        viewModel.setExpandButtonVisible(true)
                                    },
                                    isTopBarVisible = true,
                                    titleAlpha = titleAlpha,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (!isFavoritesDetail) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(20.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    MiuixTheme.colorScheme.background.copy(alpha = topBarBackgroundAlpha),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
            HomeNavigationState.Main -> {
                val mainNavScope = this
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coordinates ->
                            // morph 详情打开期间冻结主内容盒的窗口偏移：开合两端用的都是打开前
                            // 那一份（浮层取卡片快照、换算卡片 bounds 都要它），中途实测值若
                            // 有抖动会让浮层宽度跟着跳（右侧露缝）
                            // 2026-11-28：加上 showCategoryMorph —— 音乐库方块那条路径也要
                            // 参与「morph 期间不更新原点」，否则横屏/左栏展开时快照坐标会偏。
                            if (!(showFavoritesMorphDetail || showPlaylistMorphDetail || showAlbumMorphDetail || showSearchResultDetail ||
                                    showListeningHistoryMorph || showMineSubpageMorph || showCategoryMorph ||
                                    showDynamicPostMorph)
                            ) {
                                // 快照是从本盒录的（mainGraphicsLayer），本盒的局部原点才是快照坐标原点：
                                // 卡片 bounds 是窗口坐标，两个轴都要减掉这里的窗口偏移。Y 以前直接当 0 —
                                // 竖屏内容窗格原点确实是 (0,0)，横屏不一定（状态栏补偿/左栏展开），
                                // 于是快照会截到偏上一截的画面，开合两端都能看见。
                                val winPosition = coordinates.positionInWindow()
                                contentWindowOffsetX = winPosition.x
                                contentWindowOffsetY = winPosition.y
                            }
                        }
                        .drawWithContent {
                            // 形变期间整页已冻结成背景快照（MorphPageBackdrop），主内容盒不再
                            // 绘制、也不再重录：每帧重绘整棵页面树正是掉帧的来源
                            val pageFrozen = supportsMorph && morphPageSnapshot != null
                            if (supportsMorph && !pageFrozen &&
                                mainLayerCaptureToken != mainLayerRecordedToken
                            ) {
                                mainGraphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                mainLayerRecordedToken = mainLayerCaptureToken
                            }
                            if (!pageFrozen) drawContent()
                        }
                ) {
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
                    ) { innerPadding ->
                    val currentLayoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    val baseBottomPadding = innerPadding.calculateBottomPadding()
                    
                    val adjustedInnerPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(currentLayoutDirection),
                        top = innerPadding.calculateTopPadding(),
                        end = innerPadding.calculateEndPadding(currentLayoutDirection),
                        bottom = innerPadding.calculateBottomPadding()
                    )

                    val contentPadding = if (selectedBottomTabIndex == 2) {
                        PaddingValues(
                            start = adjustedInnerPadding.calculateStartPadding(currentLayoutDirection),
                            end = adjustedInnerPadding.calculateEndPadding(currentLayoutDirection),
                            bottom = baseBottomPadding,
                            top = 0.dp
                        )
                    } else {
                        adjustedInnerPadding
                    }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .nestedScroll(nestedScrollConnection)
                ) {
                        // 首页搜索页内容：复用原本的搜索结果列表（SearchResultsContent）。
                        // 搜索输入框与关闭按钮已上移到共享顶栏 HomeTabBar（搜索态），此处只放结果区，
                        // 与推荐/曲库/素材并列，由 AboutAppTabContent 在 isSearching 时显示。
                        // 全新的首页搜索页内容（不再复用备份主页的 SearchResultsContent）。
                        // 与推荐/曲库/素材并列，由 AboutAppTabContent 在 isSearching 时显示；
                        // 顶部搜索框 + 关闭按钮已上移到共享顶栏 HomeTabBar（搜索态）。
                        // 这里只负责本地的搜索结果展示：空态提示 / 无结果 / 结果列表，全部自己画。
                        val homeSearchPage: @Composable () -> Unit = {
                            val results = searchResults
                            val query = searchQuery
                            when {
                                query.isBlank() -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(56.dp)
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = tr("搜索歌曲、UP主、素材", ja = "曲・投稿者・素材を検索", en = "Search songs, creators, assets", hk = "搜尋歌曲、UP主、素材"),
                                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                            )
                                        }
                                    }
                                }
                                results.isEmpty() -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tr("没有找到「$query」相关的结果", ja = "「$query」に一致する結果はありません", en = "No results for \"$query\"", hk = "搵唔到「$query」相關嘅結果"),
                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                        )
                                    }
                                }
                                else -> {
                                    LazyColumn(
                                        state = searchListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(top = searchTopBarHeight + 8.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(results, key = { _, item -> item.stableKey() }) { _, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                                    .clickable { viewModel.playMusic(item, results) }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AsyncImage(
                                                    model = item.cover,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.title ?: tr("未知标题", ja = "無題", en = "Untitled", hk = "未知標題"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = MiuixTheme.colorScheme.onSurface
                                                    )
                                                    if (!item.artist.isNullOrBlank()) {
                                                        Spacer(modifier = Modifier.height(3.dp))
                                                        Text(
                                                            text = item.artist,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // ── 冷启动首帧只组合当前页（2026-10-27）──
                        //
                        // beyondViewportPageCount = 2 会让**首帧**同时组合三整页：
                        // 首页（65KB 的 AboutAppTabContent，含整库排序 + hero 取图）
                        // + 工具页（ResourceScreen 几十个 ToolItem）
                        // + 搜索页（UnifiedSearchResultsContent）——
                        // 冷启动"卡那么一下"的主线程大头就是这三棵树一起组合/测量。
                        //
                        // 这里首帧先只组合当前页，等首帧画完（一帧 + 400ms 余量）再放开预组合：
                        // 切 tab 的瞬发感与改动前完全一致（那时三页已经都在了），
                        // 但那笔成本不再计在"启动 → 可见"的窗口里。
                        // 各 tab 的滚动/展开状态由 tabStateHolder 的 SaveableStateProvider 保存，
                        // 卸载后重挂不丢（第 4 页 Mine 一直是这么工作的）。
                        var preloadNeighborTabs by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            withFrameNanos { }
                            delay(400)
                            preloadNeighborTabs = true
                        }
                        HorizontalPager(
                            state = bottomPagerState,
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = bottomPagerFlingBehavior,
                            userScrollEnabled = false,
                            beyondViewportPageCount = if (preloadNeighborTabs) 2 else 0
                        ) { page ->
                            val tabId = bottomPagerTabs.getOrNull(page) ?: 0
                            if (tabId == 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                ) {
                                HomeAudioPage(
                                    viewModel = viewModel,
                                    onMusicClick = { item, list -> viewModel.playMusic(item, list) },
                                    onLongClick = { item -> musicActionFromFavorites = false; selectedMusicItem = item },
                                    onAlbumClick = openAlbumMorphDetail,
                                    topAppBarColors = topAppBarColors,
                                    railCollapsed = isWideUi && !railState.expanded,
                                    // 2026-11-25：顶栏的渐进模糊带要铺到侧栏那块区域下面，
                                    // 需要知道「有没有侧栏」和「侧栏是否展开」
                                    isWideScreen = isWideScreen,
                                    railExpanded = railState.expanded,
                                    toolsGridState = toolsGridState,
                                    // 2026-11-25 用户「音频页首页右上角的直播按钮也可以去掉了」：
                                    // 顶栏右上角不再有直播提醒入口（onLiveClick 参数已删）。
                                    // 2026-11-25 用户「进入语音素材页、直播切片页、常规曲库页时
                                    // 只需要把底栏盖下去，mini播放器要留下来，就像进入专辑速听详情页一样」：
                                    //
                                    // 之前这里走 `navController.push(Route.HomeCategory)` —— 那是把整个
                                    // HomeScreen（连底栏**带 mini 播放器**）推到后台再铺一张新页，
                                    // 所以 mini 播放器跟着一起没了。
                                    //
                                    // 现在改成**首页内嵌一层页面**（[homeCategoryPage]），与专辑速听详情
                                    // 同一个生存空间：底栏在 `navigationState !is Main` 时不组合（等于被盖下去），
                                    // mini 播放器在它外面、z 更高，所以照旧在。
                                    //
                                    // ⚠️ 不能用 [categoryDetailState]：那条分支是给 morph（一镜到底）用的，
                                    // 它要求先用卡片冻结快照再起浮层；从分类行直接进会停在半模糊的冻结帧上。
                                    // 2026-11-28 用户「你把动画改成和专辑速听一样的一镜到底吧」：
                                    // 走 [openCategoryMorph]——与专辑速听同一套 MorphPageShell 引擎，
                                    // 方块从原位长成整页、返回时缩回方块。
                                    // 底栏：这一层浮层在 animate 之后保留底栏（见底栏 zIndex 那处）。
                                    onCategoryEnter = { category, bounds ->
                                        openCategoryMorph(category, bounds)
                                    },
                                    // 2026-11-25 用户「搜索放在音频页和工具页右上角就行了。
                                    // 而且要链接到新搜索页，而不是旧的」：
                                    // 点右上角这颗按钮 → 打开 GlassSearchOverlay（新搜索页）。
                                    //
                                    // 2026-11-26 用户「那个右上角搜索是横屏才有，
                                    // 竖屏时首页靠右下角的搜索就够了」：
                                    // 横屏（宽屏 → 走左栏布局，没有底栏）才挂这颗按钮；
                                    // 竖屏走底栏布局，搜索入口就是底栏右侧那颗（trailingAction）。
                                    // 两边同时出现会重复。
                                    //
                                    // 2026-12-11 用户「手机横屏时，右上角不需要出现搜索按钮」：
                                    // 追加 !isPhoneLandscapeLive —— 手机横屏虽也是 isWideScreen，但它走
                                    // [MgLandscapeBottomBar]，搜索在右下角 mini 旁那颗；右上角只留给平板。
                                    onSearchClick = if (isWideScreen && !isPhoneLandscapeLive) {
                                        { glassSearchExpanded = true }
                                    } else {
                                        null
                                    },
                                    // 歌词块状态由本层持有（pager 之外），页面被销毁重建也不丢。
                                    lyricPreview = lyricPreview,
                                    onLyricRefresh = { lyricRefreshToken++ },
                                )
                            }
                            } else if (tabId == 1) {
                                tabStateHolder.SaveableStateProvider("tab_tools") {
                                    ResourceScreen(
                                        gridState = toolsGridState,
                                        scrollBehavior = toolsScrollBehavior,
                                    )
                                }
                            } else if (tabId == 3) {
                                // 2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去，
                                // 旧搜索页改成"动态"，竖向排列Hanser的动态
                                // （https://space.bilibili.com/11073/dynamic 和
                                //   https://2550505.com/space/1），卡片样式暂时参考文章推荐页的」。
                                //
                                // 这一格原来是旧搜索页（SearchHomeContent / UnifiedSearchResultsContent）。
                                // 搜索能力本身没丢：顶栏的玻璃搜索浮层（GlassSearchOverlay）才是现在的
                                // 搜索入口，搜索设置也已经搬过去。旧页整块换成动态流，
                                // 数据源见 data/dynamic/HanserDynamic.kt。
                                tabStateHolder.SaveableStateProvider("tab_dynamic") {
                                    DynamicScreen(
                                        modifier = Modifier.fillMaxSize(),
                                        // 2026-11-26 顶栏换成 GlassTopAppBar（无搜索框）后，
                                        // 不再需要为搜索条留高度；顶部留白由 DynamicScreen
                                        // 自己用状态栏 inset 处理。
                                        //
                                        // 但侧栏**收起**时那颗悬浮药丸（44dp 高 + 顶距 4dp）
                                        // 正好浮在页面最顶上，卡片会从它底下穿过去 —— 让出 48dp。
                                        // 侧栏展开时顶部本来就是空的，不需要额外留白。
                                        scrollBehavior = dynamicScrollBehavior,
                                        listTopPadding = if (isWideScreen && !railState.expanded) 48.dp else 0.dp,
                                        // 只有用户真正停在这一页时才算「看过」（pager 预组合期间不算）
                                        // 注意：动态是 tabId=3，但 pager 页码不是 3（有工具页时 tabs=[0,1,3,2] 页码=2，
                                        // 无工具页时 tabs=[0,3,2] 页码=1），必须按 bottomPagerTabs 反查
                                        isCurrentPage = navigationState is HomeNavigationState.Main &&
                                            selectedBottomTabIndex == 3 &&
                                            bottomPagerTabs.getOrNull(bottomPagerState.currentPage) == 3 &&
                                            bottomPagerTabs.getOrNull(bottomPagerState.settledPage) == 3,
                                        onOpenDetail = { item, bounds ->
                                            if (bounds.width > 0f && bounds.height > 0f) {
                                                openDynamicPostMorph(
                                                    item, bounds.left, bounds.top, bounds.width, bounds.height,
                                                )
                                            } else {
                                                openDynamicPostMorph(item, 0f, 0f, 0f, 0f)
                                            }
                                        },
                                        // 2026-12-19 用户「动态页的预测性返回……能看到内容留在原位」：
                                        // 被点那张卡在列表里原地隐藏（与「我的」页 mineMorphWidget 同口径），
                                        // 冻页快照里不再残留它 —— 预测性返回缩小详情页时四周才不会露出原位卡。
                                        // 读的是 dynamicPostCardHidden（延迟 2 帧）而不是 showDynamicPostMorph：
                                        // 同帧隐藏会让卡在浮层首帧透明的那一帧露出空窗（闪一下），见其声明处注释。
                                        morphingItemId = if (dynamicPostCardHidden) dynamicPostItem?.id else null,
                                    )
                                }
                                val downloadedFiles by viewModel.downloadedFiles.collectAsState()
                                val listeningHistory by viewModel.listeningHistory.collectAsState()
                                val mgProfile by viewModel.mgProfile.collectAsState()
                                val cardProfile by viewModel.cardProfile.collectAsState()
                                val maobaPosts by viewModel.mgMaobaPosts.collectAsState()
                                val maobaIsLoading by viewModel.mgMaobaLoading.collectAsState()
                                val maobaError by viewModel.mgMaobaError.collectAsState()
                                val maobaHasMore by viewModel.mgMaobaHasMore.collectAsState()

                                // 一镜到底打开中的那张小部件：网格里原位隐藏，避免"飞行的形变页 +
                                // 原位卡片"重影（2026-11-11 用户口径：课程表打开后原位没有卡片残留）
                                val mineMorphWidget = when {
                                    showListeningHistoryMorph -> MineWidgetMorphTarget.HISTORY
                                    showFavoritesMorphDetail -> MineWidgetMorphTarget.FAVORITES
                                    showPlaylistMorphDetail -> MineWidgetMorphTarget.PLAYLIST
                                    showMineSubpageMorph && mineSubpageTarget == Route.CardStyle ->
                                        MineWidgetMorphTarget.CARD_STYLE
                                    showMineSubpageMorph && mineSubpageTarget == Route.ExchangeHistory ->
                                        MineWidgetMorphTarget.EXCHANGE_HISTORY
                                    showMineSubpageMorph && mineSubpageTarget == Route.Donate ->
                                        MineWidgetMorphTarget.DONATE
                                    // 毛怪小镇：六张卡分别隐藏自己那张（2026-11-14）
                                    showMineSubpageMorph && (
                                        mineSubpageTarget == Route.TownPlay ||
                                            mineSubpageTarget == Route.TownStatus
                                        ) -> mineTownMorphWidget
                                    else -> null
                                }

                                tabStateHolder.SaveableStateProvider("tab_mine") {
                                    MineScreen(
                                        favoritesList = favoritesList,
                                        fmFavoritesList = fmFavoritesList,
                                        downloadedList = downloadedFiles,
                                        exchangedCards = exchangedCards,
                                        listeningHistory = listeningHistory,
                                        mgProfile = mgProfile,
                                        cardProfile = cardProfile,
                                        morphTarget = mineMorphWidget,
                                        morphPlaylistName = if (showPlaylistMorphDetail) playlistMorphName else null,
                                        onUpdateCardProfile = { profile -> viewModel.updateCardProfile(profile) },
                                        detectedCard = detectedCard,
                                        onSaveScannedCard = { card -> viewModel.saveScannedCard(card) },
                                        onConfirmDetectedCard = { viewModel.confirmCardExchange() },
                                        onDismissDetectedCard = { viewModel.dismissCardExchange() },
                                        onNearbyCardDetected = { card -> viewModel.onCardDetected(card) },
                                        maobaPosts = maobaPosts,
                                        maobaIsLoading = maobaIsLoading,
                                        maobaError = maobaError,
                                        maobaHasMore = maobaHasMore,
                                        onMaobaRefresh = { viewModel.mgRefreshMaobaPosts() },
                                        onMaobaLoadMore = { viewModel.mgLoadMoreMaobaPosts() },
                                        onMusicClick = { item, list -> viewModel.playMusic(item, list) },
                                        onCategoryClick = { title, list ->
                                            viewModel.setExpandButtonVisible(false)
                                            categoryDetailState = CategoryDetailState(
                                                title = title,
                                                list = list,
                                                isPlaylistDetail = false,
                                                source = CategoryDetailSource.MINE
                                            )
                                        },
                                        onMoreClick = { item -> musicActionFromFavorites = false; selectedMusicItem = item },
                                        listState = mineGridState,
                                        onSettingsClick = { navController?.push(Route.Settings) },
                                        onDeleteExchangedCard = { card -> viewModel.deleteExchangedCard(card) },
                                        onDashboardDragProgressChange = { mineDashboardDragProgress = it },
                                        onHideBottomBar = { mineHideBottomBar = it },
                                        animatedVisibilityScope = mainNavScope,
                                        isCurrentTab = selectedBottomTabIndex == 2 &&
                                            navigationState is HomeNavigationState.Main &&
                                            !isSearching,
                                        showQuizEntry = !quizDone,
                                        onStartQuiz = {
                                            navController?.push(Route.Quiz)
                                        },
                                        // 「我的」页改版（2026-11-06）：音频胶囊里的收藏/记录
                                        // 小部件走同一镜到底动画（bounds 由小部件自身上报）
                                        //
                                        // 2026-11-25 用户「我说的是非编辑状态下的，点击进入二级页。
                                        // 像进入我的收藏页现在变成横向覆盖了。看了一下只有小镇的
                                        // 小部件还保留着一镜到底」：
                                        // 上一版这里把 bounds 全丢了（`{ _, _, _, _ -> push(...) }`），
                                        // 于是改走导航栈推入 = 用户看到的「横向覆盖」，一镜到底没了。
                                        // 现在照小镇那套接回去 —— 把上报的 bounds 原样传给形变打开函数，
                                        // openFavoritesMorphDetail / openListeningHistoryMorph 里
                                        // 会截卡片快照 + 记 bounds + 冻结页面，从原位形变到全屏。
                                        onOpenFavoritesWidget = { l, t, w, h ->
                                            openFavoritesMorphDetail(l, t, w, h)
                                        },
                                        // 歌单卡片 → 歌单详情页（2026-12-15）
                                        onOpenPlaylistWidget = { name, _songs, l, t, w, h ->
                                            val id = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.load(context)
                                                .firstOrNull { it.name == name }?.id
                                            if (id != null) openPlaylistMorphDetail(id, name, l, t, w, h)
                                        },
                                        onOpenHistoryWidget = { l, t, w, h ->
                                            openListeningHistoryMorphDetail(l, t, w, h)
                                        },
                                        // FM 收藏小部件（2026-12-21）：与音乐库方块同一镜到底，
                                        // 目标是 FM 板块的「我的收藏」列表页
                                        onOpenFmFavoritesWidget = { l, t, w, h ->
                                            openCategoryMorph(
                                                AudioCategory.FmFavorites,
                                                androidx.compose.ui.geometry.Rect(l, t, l + w, t + h),
                                            )
                                        },
                                        // 面基/打赏小部件二级页同款一镜到底（2026-11-07）
                                        onOpenCardStylePage = { l, t, w, h ->
                                            openMineSubpageMorph(Route.CardStyle, l, t, w, h)
                                        },
                                        onOpenExchangeHistoryPage = { l, t, w, h ->
                                            openMineSubpageMorph(Route.ExchangeHistory, l, t, w, h)
                                        },
                                        onOpenDonatePage = { l, t, w, h ->
                                            openMineSubpageMorph(Route.Donate, l, t, w, h)
                                        },
                                        // 毛怪小镇小部件的一镜到底（2026-11-14 用户口径）：
                                        // 首页 tab / 交易 tab（憨币余额卡，原「快捷交易」卡的落点）
                                        // / 服务器状态页三个落点
                                        onOpenTownPage = { target, l, t, w, h ->
                                            mineTownMorphWidget = target
                                            mineTownMorphTab = 0
                                            openMineSubpageMorph(Route.TownPlay, l, t, w, h)
                                        },
                                        onOpenTownTradePage = { target, l, t, w, h ->
                                            mineTownMorphWidget = target
                                            mineTownMorphTab = 1
                                            openMineSubpageMorph(Route.TownPlay, l, t, w, h)
                                        },
                                        onOpenTownStatusPage = { target, l, t, w, h ->
                                            mineTownMorphWidget = target
                                            openMineSubpageMorph(Route.TownStatus, l, t, w, h)
                                        }
                                    )
                                }
                            }
                        }

                        if (detectedCard != null) {
                            CardExchangeSheet(
                                card = detectedCard!!,
                                backdrop = null,
                                onDismissRequest = { viewModel.dismissCardExchange() },
                                onExchangeClick = { viewModel.confirmCardExchange() }
                            )
                        }

                    }
                                if (showUpdatePromptSheet && latestAndroidUpdate != null) {
                    val entry = latestAndroidUpdate!!
                    val kind = entry.linktype?.trim().orEmpty().lowercase()
                    val actionText = if (kind == "down") {
                        tr("下载更新", ja = "更新をダウンロード", en = "Download update", hk = "下載更新")
                    } else {
                        tr("查看更新", ja = "更新を見る", en = "View update", hk = "查看更新")
                    }
                    HomeUpdatePromptSheet(
                        entry = entry,
                        actionText = actionText,
                        onPrimaryAction = {
                            val id = handleUpdatePrimaryAction(context, entry)
                            if (id != null) {
                                updateInstallScope.launch {
                                    val apkUri = awaitDownloadedApkUri(context, id)
                                    if (apkUri != null) launchApkInstaller(context, apkUri)
                                }
                            }
                        },
                        autoDismissSignal = 0,
                        onDismissRequest = {
                            showUpdatePromptSheet = false
                        }
                    )
                }
}
            }
        }
    }
                        }
            }
            }

            // 页面 chrome（上底栏 / 下底栏）：整页冻结快照要求它跟内容一起被录进快照，所以这里挂
            // 一层按需录制（写 token 才录一帧），形变期间同样不再绘制。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (supportsMorph && morphChromeCaptureToken != morphChromeRecordedToken) {
                            morphChromeCaptureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            morphChromeRecordedToken = morphChromeCaptureToken
                        }
                        if (!(supportsMorph && morphPageSnapshot != null)) drawContent()
                    }
            ) {
            // ── 假 mini（2026-12-15 用户「真 mini 瞬间隐藏的同时瞬间出现一个假的 mini 播放器在原位，
            // 来做到可以跟着首页一起被动画处理压下去」）────────────────────────────
            //
            // 真 mini 是活控件、在 chrome 层外面，没法进整页快照一起缩放。打开动态帖子详情时：
            //  ① 真 mini 撤出组合（不画、不响应触摸）；
            //  ② 这里原位放一份「静态副本」—— 数据、尺寸、边距与真 mini 完全一致，但整体吞掉触摸。
            // chrome 层会被录进 morphChromeSnapshot，随整页一起缩小+模糊，观感就是「跟着底栏一起被压下去」。
            // 2026-12-15 追加「平板模式下的 mini 播放器不用做假衔接，直接下移隐藏就行」：
            // 平板不建假 mini（isWideScreen 排除），真 mini 走 dynamicPostMiniOffset 下移。
            // 「一镜到底」关闭时不建假 mini（没有快照可压，停在原位会露馅），真 mini 直接消失。
            if (showDynamicPostMorph && morphTransitionEnabled && currentSong != null && !isPhoneLandscape && !isWideScreen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(3f)
                        .then(if (isWideScreen) {
                            val maxWidth = (configuration.screenWidthDp.dp - railContentPad - 24.dp).coerceAtLeast(320.dp)
                            Modifier.width(minOf(480.dp, maxWidth))
                        } else Modifier.fillMaxWidth())
                        .padding(bottom = miniPlayerOffset)
                        // 吞掉所有触摸：假 mini 只是视觉素材，不能成为隐形热区
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false).consume()
                                var event = awaitPointerEvent()
                                while (event.changes.any { it.pressed }) {
                                    event.changes.forEach { it.consume() }
                                    event = awaitPointerEvent()
                                }
                            }
                        },
                ) {
                    MiniPlayer(
                        song = currentSong,
                        isPlaying = isPlaying,
                        previousTrack = previousOfCurrent,
                        nextTrack = nextOfCurrent,
                        onPreviousClick = {},
                        onPlayPauseClick = {},
                        onNextClick = {},
                        onOpenQueue = {},
                        onExpand = {},
                        sheetState = null,
                        miuixBackdrop = screenBackdrop,
                        blurColors = blurColors,
                        horizontalPadding = if (isPhoneLandscape) 0.dp else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            // 工具页顶栏：在 HorizontalPager 外部。
            //
            // 2026-11-21 换成 miuix 0.9.5 的 GlassTopAppBar（OS4 玻璃材质，与 Mishka 同源）：
            // 返回/操作按钮各是一颗玻璃胶囊，顶栏本身不再是整块磨砂面板，而是「滚动才浮出的
            // band 渐变」—— 大标题滚动折叠时标题做景深模糊（TitleBlurRadius 8dp），
            // 滚出内容被 band 渐进压暗。替代原来的 StyledTopBarContainer + TopAppBar 整块 textureBlur。
            //
            // backdrop 传 screenBackdrop（根 Box 捕获的整页内容），玻璃按钮据此采样身后的列表；
            // progressiveBlur 需要 runtime shader，MGAide 播放页已有降级判断，这里交给组件内部
            // isRuntimeShaderSupported() 自行回落纯色。
            if (navigationState is HomeNavigationState.Main && bottomPagerTabs.getOrNull(bottomPagerState.currentPage) == 1) {
                // 顶栏回到常态：搜索改为 miuix 官方 GlassSearchOverlay 整页覆盖
                // （见下方挂载点），这里不再用 bottomContent 追加一行 ——
                // 那版与官方设计不是一回事（官方是整页覆盖 + 三段复合动画）。
                GlassTopAppBar(
                    title = tr("工具", ja = "ツール", en = "Tools", hk = "工具"),
                    // 内容滚动判定（齐 miuix glass 指南 5.4）：
                    // 工具页真正的滚动容器是 ResourceScreen 内部的 LazyColumn，外部拿不到
                    // 它的 listState，所以只能靠 scrollBehavior 累积的 contentOffset /
                    // overscrollOffset 兜底（阈值 -1f，避免回弹抖边闪材质）。
                    // 注意：这里传 null 是刻意的 —— 没有 listState 就无法感知程序化滚动，
                    // 若要彻底覆盖「跳回顶部」场景，得让 ResourceScreen 把 listState 交出来。
                    isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                        toolsScrollBehavior,
                    ),
                    largeTitle = tr("工具", ja = "ツール", en = "Tools", hk = "工具"),
                    // 2026-12-11 用户「大屏时不需要显示未折叠的标题，直接显示为折叠标题就行了。
                    // 然后就是左侧栏折叠成为顶栏后顶部的标题要淡化消失，之前你好像只做了子页面的适配」：
                    // 与子页模板 MgSecondaryPage（:450/:457）完全同一口径 ——
                    // ① 大屏（rail 形态）下 expandable = false，大标题展开态直接不挂载，
                    //    恒为折叠后的紧凑条（原先这里压根没传 expandable，默认 true）；
                    // ② titleAlpha 直读 railState.progress，侧栏折叠成药丸时标题连续淡出，
                    //    点回侧栏时再淡入。
                    // 手机形态 / 手机横屏（无左栏）走 else 分支，行为不变。
                    expandable = !isRailWideUi,
                    titleAlpha = topBarTitleAlpha,
                    backdrop = screenBackdrop.takeIf { advancedMaterial },
                    scrollBehavior = toolsScrollBehavior,
                    progressiveBlur = LocalAdvancedMaterialEnabled.current,
                    bandBrush = com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    // 关掉横向挖孔避让（横屏标题右移，竖屏残留）；状态栏顶距由组件内部
                    // windowInsetsPadding(systemBars.Top) 无条件补齐，不依赖此开关。
                    defaultWindowInsetsPadding = false,
                    // 顶栏只让**自己的内容层**缩放+模糊退场（小米官方新做法）：
                    // 挂 contentModifier 而不是 modifier —— 后者会把顶栏的背景 band
                    // 也一起缩放，看起来像整条顶栏在抽搐。
                    contentModifier = Modifier
                        .glassSearchBarTransition(glassSearchExpanded) {
                            glassSearchBarAlpha.value
                        }
                        // 2026-11-25 整体架构：内容让开侧栏（连续值），
                        // 画布本身保持整屏 —— 这样顶栏自带的 band / progressiveBlur
                        // 能横跨到侧栏下面，而标题不会被侧栏压住。
                        // 2026-12-01：换成测量期位移（与音频页同一 Modifier），
                        // 标题沿 X 轴刚性跟随侧栏，不参与逐帧换行重排。
                        .railLayoutInset { railContentInset },
                    modifier = Modifier
                        // 顶栏画布铺满整屏：不裁、不缩、不偏移。
                        .fillMaxWidth()
                        .zIndex(2f),
                    // 2026-11-25 用户「搜索放在音频页和工具页右上角就行了。
                    // 而且要链接到新搜索页，而不是旧的，旧的已经删掉了」：
                    // 工具页右上角同样挂一颗玻璃搜索按钮 → 打开 GlassSearchOverlay。
                    actions = {
                        // 2026-11-26 用户「那个右上角搜索是横屏才有，竖屏时首页靠右下角的搜索就够了」：
                        // 与音频页同一口径 —— 只有横屏（宽屏左栏布局，没有底栏）才挂这颗按钮。
                        // 2026-12-11 用户「手机横屏时，右上角不需要出现搜索按钮」：追加
                        // !isPhoneLandscapeLive，手机横屏的搜索走 [MgLandscapeBottomBar] 右下角那颗，
                        // 右上角只留给平板。
                        if (isWideScreen && !isPhoneLandscapeLive) {
                            GlassIconButton(
                                onClick = { glassSearchExpanded = true },
                                // 显式传采样源：否则拿不到页面背板，会退化成纯白圆
                                backdrop = screenBackdrop.takeIf { advancedMaterial },
                                size = 40.dp,
                            ) {
                                Icon(
                                    imageVector = MgaideIcons.Search,
                                    contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    },
                )
            }

            // 2026-11-26 用户「顶部的搜索去掉，然后换上和我的页一样的上滑才显示出来的
            // miuix 顶部渐进式淡化模糊」：
            //
            // 原来第 3 个 tab 顶着一条 HomeSearchPageTopBar（搜索框）。现在搜索入口统一在
            // 音频页/工具页右上角那颗玻璃按钮（→ GlassSearchOverlay），这一页不需要再摆搜索框。
            // 换成「我的」页同款 GlassTopAppBar：title 传空、expandable = false，
            // 平时完全隐形，只有列表往上滚时那层 band 渐进模糊才浮出来（progressiveBlur）。
            if (navigationState is HomeNavigationState.Main && bottomPagerTabs.getOrNull(bottomPagerState.currentPage) == 3) {
                GlassTopAppBar(
                    // 2026-11-30 用户「动态页帮我加水折叠标题和渐进式顶栏模糊，就像工具页一样」：
                    // 原来这里是 title/largeTitle 都传空、expandable = false ——
                    // 顶栏完全隐形，只剩滚动时才浮出的 band，所以既没有标题也不折叠。
                    // 现在对齐工具页：给真实标题 + expandable = true，
                    // 大标题随滚动收起为顶栏居中小标题，band 也是同一套渐进式模糊。
                    title = tr("动态", ja = "動態", en = "Dynamic", hk = "動態"),
                    // 内容滚动判定（齐 miuix glass 指南 5.4）：真正的列表在 DynamicScreen 内部，
                    // 外部拿不到 listState，只能靠 scrollBehavior 累积的滚动量判；
                    // 阈值仍是 -1f + overscrollOffset，避免回弹抖边闪材质。
                    isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                        dynamicScrollBehavior,
                    ),
                    largeTitle = tr("动态", ja = "動態", en = "Dynamic", hk = "動態"),
                    // 2026-12-11 用户「大屏时不需要显示未折叠的标题…左侧栏折叠成为顶栏后
                    // 顶部的标题要淡化消失」：原写死 expandable = true，大屏下仍会展开大标题。
                    // 改为与工具页 / 子页模板同一口径。
                    expandable = !isRailWideUi,
                    titleAlpha = topBarTitleAlpha,
                    backdrop = screenBackdrop.takeIf { advancedMaterial },
                    scrollBehavior = dynamicScrollBehavior,
                    progressiveBlur = LocalAdvancedMaterialEnabled.current,
                    bandBrush = com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏顶栏右移）
                    // 2026-12-01 用户「大屏横屏时动态页的未折叠标题没做左侧栏避让」：
                    // 顶栏画布保持整屏（band / 渐进模糊要铺到侧栏下面），只把**内容层**
                    // 让开侧栏 —— 与音频页 / 工具页完全同一口径（railLayoutInset 是测量期位移）。
                    // 之前这里没传 contentModifier，展开态大标题「动态」被压在左栏底下。
                    contentModifier = Modifier.railLayoutInset { railContentInset },
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f),
                )
            }

            // 竖屏底栏：刻意声明在本 chrome 层内（见上方注释与 HomeBottomNavigationBar）。
            // 整页冻结时这一层不再绘制，底栏于是只存在于 morphChromeSnapshot 里 ——
            // 与内容、顶栏同一张纹理一起被 0.9 缩放 + 模糊，就是「跟着旧页面被压下去」。
            // ⚠️ 不能挪回外层：挪出去要么画在二级页之上（8.6.601 之前），
            // 要么得靠 showNavigation=false 凭空消失（8.6.601，用户已否掉）。
            // 横屏底栏与 mini 合在 MgLandscapeBottomBar 里、要保持实时，不走这条路径。
            //
            // 冻结帧一到就撤出组合：像素已经进 morphChromeSnapshot，而上面那条 drawWithContent
            // 只是「不画」—— 节点还留在命中树里，二级页没消费掉的点击会落到这条看不见的底栏上。
            if (!(supportsMorph && morphPageSnapshot != null)) HomeBottomNavigationBar(
                showNavigation = navigationState is HomeNavigationState.Main && !isSearching &&
                    // !isPhoneLandscape 用实时窗口判据兜底：MainActivity 自理 configChanges，
                    // 旋转后 Configuration 不保证重发，isWideUi 可能停留竖屏旧值，
                    // 竖屏底栏就会残留在横屏里（2026-12-05 用户「旋转横屏竖屏底栏残留」）。
                    !isWideUi && !isPhoneLandscape && !bottomBarHiddenWithoutMorph,
                items = bottomItems,
                selectedId = selectedBottomTabIndex,
                selectedPosition = { bottomPagerPosition },
                onSelect = onBottomBarClick,
                onSearch = { glassSearchExpanded = true },
                onHeightChange = { bottomBarHeight = it },
                backdrop = screenBackdrop,
                blurColors = blurColors,
                // 2026-11-30 用户「还是没有靠两边，感觉完全没动」：
                // 上一版传了 railContentInset，导致底栏被侧栏避让量（262dp）整个推开 ——
                // 实测「音频」图标左缘 103.7dp，而页面内容左缘只有 16.9dp。
                // 首页内容**本身并不避让侧栏**（侧栏是悬浮玻璃栏，内容从它下面穿过），
                // 底栏作为页面浮层应当与内容同一基准，所以这里不传避让量。
                navigationModifier = {
                    Modifier.align(Alignment.BottomCenter)
                        .zIndex(if (homeCategoryPage != null) 3.5f else 0f)
                        .offset { IntOffset(0, bottomBarTranslationY.roundToInt()) }
                        // Move the hit target only after the exit animation has finished.
                        .offset { IntOffset(0, if (bottomBarDockedAway) 4000 else 0) }
                        .dockFadeBlur(
                            progress = { glassDockProgress }, blurPx = { 50f * glassDockBlurProgress },
                            scale = { 1f - 0.28f * glassDockProgress }, originY = 1f,
                        )
                },
            )
            } // end chrome morph layer

        }

            val onEditFavorite = {
                if (librarySelectedItems.isEmpty()) {
                    Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                } else {
                    librarySelectedItems.forEach { item ->
                        if (!viewModel.isFavorite(item)) viewModel.toggleFavorite(item)
                    }
                    librarySelectedKeys = emptySet()
                    libraryEditMode = false
                    Toast.makeText(context, tr("收藏成功", ja = "お気に入りに追加しました", en = "Added to favorites", hk = "收藏成功"), Toast.LENGTH_SHORT).show()
                }
            }
            val onEditDownload = {
                if (librarySelectedItems.isEmpty()) {
                    Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                } else {
                    librarySelectedItems.forEach { item ->
                        viewModel.downloadMusicWithProgress(context, item) {}
                    }
                    Toast.makeText(context, tr("已添加 ${librarySelectedItems.size} 个下载任务", ja = "${librarySelectedItems.size} 件のダウンロードを追加しました", en = "Added ${librarySelectedItems.size} downloads", hk = "已加入 ${librarySelectedItems.size} 個下載任務"), Toast.LENGTH_SHORT).show()
                }
            }
            AnimatedVisibility(
                visible = libraryEditMode && navigationState is HomeNavigationState.Main && !isSearching,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (isWideScreen) Modifier.padding(bottom = 24.dp) else Modifier)
            ) {
                EditActionBar(
                    selectedCount = librarySelectedItems.size,
                    floating = isWideScreen,
                    onFavorite = onEditFavorite,
                    onDownload = onEditDownload,
                    miuixBackdrop = screenBackdrop,
                    blurColors = blurColors
                )
            }

        val showExchangeSuccess by viewModel.showExchangeSuccess.collectAsState()

        LaunchedEffect(showExchangeSuccess) {
            if (showExchangeSuccess) {
                Toast.makeText(context, tr("交换成功", ja = "交換しました", en = "Exchanged", hk = "交換成功"), Toast.LENGTH_SHORT).show()
            }
        }

        // 形变背景：点击那一帧冻结的整页（内容 + chrome），铺在所有 morph 浮层之下。
        // 形变期间只对这两张纹理做 0.9 缩放和模糊，实时页面不画（见 MorphPageBackdrop）。
        if (supportsMorph && morphPageSnapshot != null) {
            MorphPageBackdrop(
                page = morphPageSnapshot,
                chrome = morphChromeSnapshot,
                shrink = { morphBackgroundScale.value },
                blurPx = { managePageBlurRadius.value * density.density },
                backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
                modifier = Modifier.fillMaxSize(),
            )
        }
        CompositionLocalProvider(LocalMorphPageStarted provides morphAnimStarted) {

        // Favorites morph detail overlay
        if (showSearchResultDetail && searchResultDetailCardBounds != null) {
            SearchResultDetailScreen(
                // 2026-12-16 用户「搜索页里点查看更多时层级不对，跑到搜索页下面去了」：
                // 搜索浮层 GlassSearchOverlay 带 zIndex(21f)，本页原先没给 zIndex（0）被压住，
                // 抬到 22f 浮在搜索页之上。
                modifier = Modifier.zIndex(22f),
                title = searchResultDetailTitle,
                items = searchResultDetailItems,
                viewModel = viewModel,
                cardBounds = searchResultDetailCardBounds!!,
                cardSnapshot = searchResultDetailCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                query = searchResultDetailQuery,
                extraItems = searchResultDetailExtraItems,
                entryList = searchResultDetailEntryList,
                onBackStart = startSearchResultDetailBack,
                onBack = closeSearchResultDetail,
                // 详情页点播与搜索结果列表同一口径：命中结果在前，所属整表去重接在后面。
                onMusicClick = { item, list ->
                    val full = com.sennagiapp.mgaide.ui.search.unifiedSearchFullListFor(
                        searchResultDetailSectionId, item, viewModel
                    )
                    viewModel.playMusic(item, com.sennagiapp.mgaide.ui.search.appendWholeList(list, full))
                },
                onLongClick = { item, list -> musicActionFromFavorites = false; selectedMusicItem = item },
                onToolEntryClick = { entry -> navController?.push(entry.route) },
                onMineEntryClick = { entry -> navController?.push(entry.route) },
                onEditModeChange = { searchDetailEditMode = it },
                useMorphAnimation = supportsMorph,
                contentWindowOffsetX = contentWindowOffsetX
            )
        }

        // 三个 morph 覆盖层直接铺在 HomeScreen 根节点上：HomeScreen 本身已在 NavDisplay
        // 内容窗格内（主壳 start=railContentPad），这里**不能**再补一次左栏宽，
        // 否则覆盖层原点变成 2×左栏宽、子页只占右侧剩下一半（2026-10-29 用户反馈
        // "展开侧边栏时子页面只展开成右侧剩下区域的一半"）。
        // 子页用 contentWindowOffsetX（推荐页内容区的 positionInWindow）做形变几何，
        // 它与本层原点同属窗格坐标系，直接对齐。
        // 覆盖层整栈原先挂一块 layerBackdrop(subPageBackdrop) 给 mini 采样。
        // 2026-12-19 用户「打开那一瞬间还是会全屏闪一次白」：这个盒子是 fillMaxSize，
        // 挂上 layerBackdrop 后 miuix 会为它维护一张**整屏离屏层**；浮层还在卡态的那几帧
        // （快照就位前）盒子里大片没有内容，离屏层以底色填充后盖在主内容之上 —— 那就是闪白。
        // 现在形变期间 mini 不采样任何层、直接走实色，这层录制没有消费者了，整个去掉：
        // 既不再有整屏离屏层，也不再可能盖住任何东西。
        Box(
            modifier = Modifier
                .fillMaxSize()
                // 2026-11-14 用户口径「除了音频类小部件，其余点进去的时候 mini 播放器不要在上层，
                // 跟着底栏和背景一起压下去即可」：
                // 本层的兄弟节点顺序决定绘制次序 —— mini 播放器声明在后面（3099 行起），
                // 默认就浮在所有二级页之上。给它一个只有非音频小部件二级页（卡面更替/交换记录/
                // 打赏/毛怪小镇，全部走 showMineSubpageMorph）才生效的 zIndex，把这层抬到 mini
                // 之上；音频类（我的收藏/听歌记录）走另外两个 flag，zIndex 仍为 0，保持原样。
                // mini 自己的下沉位移（miniPlayerMorphOffsetY）照旧，于是观感与底栏一致：一起被压下去。
                .zIndex(if (showMineSubpageMorph || showDynamicPostMorph) 1f else 0f)
        ) {
        // Favorites morph detail overlay
        if (showFavoritesMorphDetail && favoritesCardBounds != null) {
            FavoritesDetailScreen(
                favoritesList = favoritesList,
                viewModel = viewModel,
                cardBounds = favoritesCardBounds!!,
                cardSnapshot = favoritesCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startFavoritesMorphBack,
                onBack = closeFavoritesMorphDetail,
                onShowMusicActions = { item, list ->
                    musicActionFromFavorites = true
                    selectedMusicItem = item
                    selectedMusicList = list
                },
                enterEditModeSignal = favoritesEnterEditSignal,
                editModeActive = favoritesEditMode,
                onEditModeActiveChange = { favoritesEditMode = it },
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX
            )
        }

        // Playlist morph detail overlay（2026-12-15：我的页歌单卡片 → 歌单详情）
        if (showPlaylistMorphDetail && playlistCardBounds != null) {
            PlaylistDetailScreen(
                playlistId = playlistMorphId,
                fallbackName = playlistMorphName,
                viewModel = viewModel,
                cardBounds = playlistCardBounds!!,
                cardSnapshot = playlistCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startPlaylistMorphBack,
                onBack = closePlaylistMorphDetail,
                onShowMusicActions = { item, list ->
                    musicActionFromFavorites = true
                    selectedMusicItem = item
                    selectedMusicList = list
                },
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX,
                onEditModeActiveChange = { playlistEditMode = it },
            )
        }

        // Album morph detail overlay
        if (showAlbumMorphDetail && albumCardBounds != null && albumDetailState != null) {
            AlbumDetailScreen(
                albumData = albumDetailState,
                cardBounds = albumCardBounds!!,
                cardSnapshot = albumCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startAlbumMorphBack,
                onBack = closeAlbumMorphDetail,
                onPlayClick = { item, list -> viewModel.playMusic(item, list) },
                onMoreClick = { item -> musicActionFromFavorites = false; selectedMusicItem = item },
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX
            )
        }

        // 听歌记录一镜到底浮层（2026-10-28 用户要求与我的收藏页同款页面类型）
        if (showListeningHistoryMorph && listeningHistoryCardBounds != null) {
            com.sennagiapp.mgaide.ui.history.ListeningHistoryMorphScreen(
                viewModel = viewModel,
                cardBounds = listeningHistoryCardBounds!!,
                cardSnapshot = listeningHistoryCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startListeningHistoryMorphBack,
                onBack = closeListeningHistoryMorphDetail,
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX
            )
        }

        // 「我的」页小部件二级页一镜到底浮层（卡面更替/交换记录/打赏，听歌记录卡同款）
        if (showMineSubpageMorph && mineSubpageCardBounds != null && mineSubpageTarget != null) {
            com.sennagiapp.mgaide.ui.history.MinePageMorphScreen(
                cardBounds = mineSubpageCardBounds!!,
                cardSnapshot = mineSubpageCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startMineSubpageMorphBack,
                onBack = closeMineSubpageMorph,
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX
            ) { onPageBack ->
                when (mineSubpageTarget) {
                    Route.CardStyle -> com.sennagiapp.mgaide.ui.mine.CardStyleScreen(onBack = onPageBack)
                    Route.ExchangeHistory -> com.sennagiapp.mgaide.ui.mine.ExchangeHistoryScreen(onBack = onPageBack)
                    Route.Donate -> com.sennagiapp.mgaide.ui.settings.DonateScreen(
                        viewModel = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel,
                        onBack = onPageBack
                    )
                    // 毛怪小镇：首页/交易 tab 与服务器状态页（2026-11-14 接一镜到底）
                    Route.TownPlay -> com.sennagiapp.mgaide.ui.tools.MaoGuaiTownPlayScreen(
                        onBack = onPageBack,
                        initialTab = mineTownMorphTab,
                        onNavigate = navigateFromTownMorph,
                    )
                    Route.TownStatus -> com.sennagiapp.mgaide.ui.tools.TownStatusScreen(
                        onBack = onPageBack,
                    )
                    else -> {}
                }
            }
        }

        // 动态帖子详情一镜到底浮层（与「我的」页小部件同款外壳；zIndex 见上方说明）
        if (showDynamicPostMorph && dynamicPostCardBounds != null && dynamicPostItem != null) {
            com.sennagiapp.mgaide.ui.history.MinePageMorphScreen(
                cardBounds = dynamicPostCardBounds!!,
                cardSnapshot = dynamicPostCardSnapshot,
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                screenCornerRadius = screenCornerRadius,
                onBackStart = startDynamicPostMorphBack,
                onBack = closeDynamicPostMorph,
                useMorphAnimation = morphTransitionEnabled,
                contentWindowOffsetX = contentWindowOffsetX,
                sourceCornerRadiusDp = 18f,
            ) { onPageBack ->
                com.sennagiapp.mgaide.ui.dynamic.DynamicPostDetailScreen(
                    item = dynamicPostItem!!,
                    onBack = onPageBack,
                    onOpenVideo = { url ->
                        // 视频走真实路由：先收起浮层（否则被盖住），再 push。
                        // ⚠️ 不清 dynamicPostItem / bounds：视频页 pop 回到 Home 后
                        // 由上面的 dynamicPostResumeOnHome effect 按它们重新打开详情页。
                        showDynamicPostMorph = false
                        dynamicPostCardSnapshot = null
                        dynamicPostResumeOnHome = true
                        viewModel.setExpandButtonVisible(true)
                        morphPageSnapshot = null
                        morphChromeSnapshot = null
                        coroutineScope.launch {
                            managePageBlurRadius.snapTo(0f)
                            morphBackgroundScale.snapTo(1f)
                        }
                        navController?.push(com.sennagiapp.mgaide.nav.Route.VideoPlayer(url = url))
                    },
                )
            }
        }
        } // end overlay stack Box
        } // end LocalMorphPageStarted provider

        // 歌曲详情弹窗已上移到 NavGraph 层（MusicActionSheetOverlay）渲染 ——
        // 必须排在播放界面之上才不会被它盖住；触发走 LocalMusicActionSheetTrigger。

        // MiniPlayer - 始终显示，不随全屏播放器状态消失
        // 位置以内容窗格为基准（见下方 graphicsLayer 注释）：这里不要再补 railContentPad
            val miniPlayerOffsetPx = with(density) { miniPlayerOffset.toPx() }
            // 2026-11-14 用户口径「我不要它在音频类页面隐藏」：横屏 morph 期间**不动** mini 的
            // 显隐/位移（上一版错加了下沉重，已撤销）。横屏的上移与裁剪另有根因，见下方内容窗格。
            // 2026-11-25 用户反馈「进入和退出编辑状态时的底栏和 mini 播放器的收起展开动画，
            // mini 播放器好像多了个上下位移动画。我点底栏右侧搜索按钮进入新搜索页时的收起
            // 展开动画应该没有这个的，所以统一一下，去掉位移动画，做成和进退新搜索页的动画
            // 一样即可」：
            // 「我的」页编辑态（mineHideBottomBar）以前既走 dockFadeBlur（缩+模糊退场，
            // 与搜索态同一套），又额外叠了这份「整体往下平移 + 淡出」的老动画 ——
            // 搜索态只走 dockFadeBlur，所以两边看着不一样。这里把编辑态从老动画里摘出去，
            // 只保留 dockFadeBlur，与进退搜索页完全同一条曲线。
            // 2026-12-05 加分类页：四个分类页（常规曲库/线下Live/直播切片/语音素材）的
            // 编辑态是独立 Route 的文件级共享状态，长按进多选时同样要收 mini。
            // 2026-12-12 用户「长按进入编辑态和退出编辑态时的 mini 播放器出现和消失动画
            // 要和进退搜索页的一样」：所有编辑态已并入上面的 bottomBarDockTarget，
            // mini 的收放统一走下方 dockFadeBlur（50px 模糊 + 缩到 0.72 + 淡出）。
            // 原先这里还有一份「整体下移 + 淡出」的老动画，与 dockFadeBlur 叠加后
            // 既位移又缩放，和搜索态不一致 —— 已移除。
            // 搜索结果详情页的编辑态不在本轮范围（用户未提），保持它原来的「下移 + 淡出」
            // 老动画不变；其余编辑态（曲库 / 收藏 / 四个分类页 / 我的）统一走 dockFadeBlur。
            val searchDetailMiniOffsetPx by animateFloatAsState(
                targetValue = if (searchDetailEditMode) (miniPlayerHidePx + miniPlayerOffsetPx) else 0f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                label = "searchDetailMiniOffset"
            )
            val searchDetailMiniAlpha by animateFloatAsState(
                targetValue = if (searchDetailEditMode) 0f else 1f,
                animationSpec = tween(durationMillis = 200),
                label = "searchDetailMiniAlpha"
            )
            val miniPlayerLayer = rememberGraphicsLayer()
            val miniContentLayer = rememberGraphicsLayer()
            // 上滑展开的手势修饰符按过渡状态缓存：每次重组现造一个 pointerInput 处理器，
            // Compose 会重置正在进行的拖拽（上滑途中偶发"断触"的来源之一）。
            // 屏幕高度用 rememberUpdatedState 跟随旋转，不把旧值锁进 remember。
            val miniDragScreenHeightPx = rememberUpdatedState(screenHeightPx)
            val miniDragGesture = remember(playerSheet) {
                playerSheet?.let { state ->
                    Modifier.playerSheetDragGesture(state) { miniDragScreenHeightPx.value }
                } ?: Modifier
            }
            // 组合作用域读一次触发器（回调 lambda 内不能读 CompositionLocal）
            val queueSheetOpenState = LocalQueueSheetOpen.current
            // 玻璃搜索浮层（2026-11-21，移植 miuix 官方 example 的 GlassSearchOverlay）：
            // 整页覆盖，搜索框从状态栏落下、取消钮从右侧 66dp 外滑入并放大、同时从 50px 模糊收敛。
            //
            // 2026-11-22 接内容：空查询 = 搜索记录（照 MIUI 搜索页截图），
            // 有查询 = 直接复用旧搜索页的 UnifiedSearchResultsContent，逻辑不分叉。
            // 「搜索设置」板块暂不搬过来（用户口径）。
            com.sennagiapp.mgaide.ui.search.GlassSearchOverlay(
                expanded = glassSearchExpanded,
                onDismissRequest = {
                    glassSearchExpanded = false
                    glassSearchQuery = ""
                },
                label = tr("搜索歌曲、UP主、素材", ja = "曲・投稿者・素材を検索", en = "Search songs, creators, assets", hk = "搜尋歌曲、UP主、素材"),
                query = glassSearchQuery,
                onQueryChange = { glassSearchQuery = it },
                onQuerySubmit = { text ->
                    val trimmed = text.trim()
                    if (trimmed.isNotEmpty()) searchHistory = SearchPrefs.record(context, trimmed)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(21f),
            ) { query ->
                val effectiveScopes =
                    if (yhFmEnabled) searchScopes else searchScopes - "fms"
                if (query.isBlank()) {
                    com.sennagiapp.mgaide.ui.search.SearchHistoryContent(
                        history = searchHistory,
                        deletingQuery = glassSearchHistoryDeleting.value,
                        onHistoryClick = { text ->
                            glassSearchQuery = text
                            searchHistory = SearchPrefs.record(context, text)
                        },
                        onHistoryLongClick = { glassSearchHistoryDeleting.value = it },
                        onHistoryRemove = { text ->
                            glassSearchHistoryDeleting.value = null
                            searchHistory = SearchPrefs.remove(context, text)
                        },
                        onDeletingExit = { glassSearchHistoryDeleting.value = null },
                        onClearHistory = { showClearSearchHistoryDialog = true },
                        // 2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去」：
                        // 把旧搜索页那一整块「搜索设置」挂到新搜索页的历史胶囊下面。
                        showScopeSettings = true,
                        enabledScopes = effectiveScopes,
                        fmFeatureEnabled = yhFmEnabled,
                        onScopeEnabledChange = { scope, enabled ->
                            searchScopes = if (enabled) {
                                searchScopes + scope
                            } else {
                                searchScopes - scope
                            }
                            SearchPrefs.setScopeEnabled(context, scope, enabled)
                        },
                    )
                } else {
                    UnifiedSearchResultsContent(
                        query = query,
                        categorizedResults = glassCategorizedResults,
                        toolEntries = glassToolEntries,
                        mineEntries = glassMineEntries,
                        enabledSections = effectiveScopes,
                        searchListState = glassSearchListState,
                        viewModel = viewModel,
                        onMusicClick = { item, list ->
                            searchHistory = SearchPrefs.record(context, query)
                            viewModel.playMusic(item, list)
                        },
                        onMusicLongClick = { item ->
                            searchHistory = SearchPrefs.record(context, query)
                            musicActionFromFavorites = false
                            selectedMusicItem = item
                        },
                        onAlbumClick = { album, bounds ->
                            searchHistory = SearchPrefs.record(context, query)
                            openAlbumMorphDetail(album, bounds)
                        },
                        onToolEntryClick = { entry ->
                            searchHistory = SearchPrefs.record(context, query)
                            navController?.push(entry.route)
                        },
                        onMineEntryClick = { entry ->
                            searchHistory = SearchPrefs.record(context, query)
                            navController?.push(entry.route)
                        },
                        onSectionViewMore = { section, bounds ->
                            searchHistory = SearchPrefs.record(context, query)
                            searchResultDetailSectionId = section.id
                            // 分支逻辑照搬旧搜索 tab（工具/我的页要传 entryList 才有图标）
                            if (section.id == "favorites") {
                                val items = section.items.filterIsInstance<SearchResultItem.Favorite>().map { it.item }
                                if (items.isNotEmpty()) {
                                    openSearchResultDetail(section.title, items, bounds.left.toFloat(), bounds.top.toFloat(), bounds.width().toFloat(), bounds.height().toFloat(), query, null, null)
                                }
                            } else if (section.id == "tools") {
                                val toolItems = section.items.filterIsInstance<SearchResultItem.Tool>()
                                if (toolItems.isNotEmpty()) {
                                    val musicItems = toolItems.map { entry ->
                                        MusicItem(
                                            title = entry.title,
                                            artist = entry.path,
                                            cover = null,
                                            url = null,
                                            down = null,
                                            link = null
                                        )
                                    }
                                    openSearchResultDetail(section.title, musicItems, bounds.left.toFloat(), bounds.top.toFloat(), bounds.width().toFloat(), bounds.height().toFloat(), query, null, toolItems)
                                }
                            } else if (section.id == "mine") {
                                val mineItems = section.items.filterIsInstance<SearchResultItem.Mine>()
                                if (mineItems.isNotEmpty()) {
                                    val musicItems = mineItems.map { entry ->
                                        MusicItem(
                                            title = entry.title,
                                            artist = entry.path,
                                            cover = null,
                                            url = null,
                                            down = null,
                                            link = null
                                        )
                                    }
                                    openSearchResultDetail(section.title, musicItems, bounds.left.toFloat(), bounds.top.toFloat(), bounds.width().toFloat(), bounds.height().toFloat(), query, null, mineItems)
                                }
                            } else if (section.id == "fms") {
                                val items = section.items.filterIsInstance<SearchResultItem.FM>().map { it.item }
                                if (items.isNotEmpty()) {
                                    openSearchResultDetail(section.title, items, bounds.left.toFloat(), bounds.top.toFloat(), bounds.width().toFloat(), bounds.height().toFloat(), query, null, null)
                                }
                            } else {
                                val items = section.items.filterIsInstance<SearchResultItem.Song>().map { it.item } +
                                        section.items.filterIsInstance<SearchResultItem.Material>().map { it.item } +
                                        section.items.filterIsInstance<SearchResultItem.Album>().flatMap { it.album.songs } +
                                        section.items.filterIsInstance<SearchResultItem.Favorite>().map { it.item }
                                if (items.isNotEmpty()) {
                                    openSearchResultDetail(section.title, items, bounds.left.toFloat(), bounds.top.toFloat(), bounds.width().toFloat(), bounds.height().toFloat(), query, null, null)
                                }
                            }
                        },
                    )
                }
            }

            // 2026-11-25 用户「进入语音素材页、直播切片页、常规曲库页时只需要把底栏盖下去，
            // mini播放器要留下来，就像进入专辑速听详情页一样」：
            //
            // 内嵌分类页（[HomeCategoryScreen]）就铺在这里。
            //
            // 2026-11-28 用户「你把动画改成和专辑速听一样的一镜到底吧」：
            // 外层换成 [MorphPageShell] —— 与专辑速听 / 我的收藏 / 听歌记录同一套引擎
            // （三进度 + 绘制期裁切 + 预测性返回跟手）。方块从原位长成整页，返回时缩回方块。
            //   · 起点几何用 categoryMorphBounds（方块自己的窗口矩形）+ categoryMorphSnapshot；
            //   · zIndex 2.5f 高于音频页顶栏 2f、低于 mini 3f（mini 照旧浮在页面上）；
            //   · 底栏在分类页打开时抬到 3.5f（见底栏那处），所以不会被这层盖住。
            //
            // 与专辑速听对齐的还有两处形状口径：方块是 18dp 圆角**普通圆角**（不是 squircle），
            // 必须显式传进去，否则形变每一帧的角都对不上。
            val categoryMorphRect = categoryMorphBounds
            if (showCategoryMorph && homeCategoryPage != null && categoryMorphRect != null) {
                MorphPageShell(
                    cardBounds = categoryMorphRect,
                    cardSnapshot = categoryMorphSnapshot,
                    screenWidth = screenWidthPx,
                    screenHeight = screenHeightPx,
                    screenCornerRadius = screenCornerRadius,
                    scrimColor = if (isSystemInDarkTheme()) Color(0xFF2C2C2C) else Color.Black,
                    pageBackground = MiuixTheme.colorScheme.surface,
                    onBackStart = startCategoryMorphBack,
                    onBack = closeCategoryMorph,
                    useMorphAnimation = morphTransitionEnabled,
                    contentWindowOffsetX = contentWindowOffsetX,
                    // 播放界面是更上层的浮层：它开着时本层不接管返回，让系统返回先去关它。
                    backEnabled = !playerOverlayOpen,
                    // 设置里的预测性返回开关：关掉时退回普通返回，不再跟手形变。
                    gestureEnabled = predictiveBackEnabled,
                    sourceCornerRadiusDp = 18f,
                    sourceCornerSquircle = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2.5f),
                ) { _, _, onPageBack ->
                    HomeCategoryScreen(
                        category = homeCategoryPage!!,
                        onBack = onPageBack,
                    )
                }
            }

            HomeBottomControls(
                phoneLandscape = isPhoneLandscape,
                // 竖屏底栏已拆进 chrome 形变层（见 HomeBottomNavigationBar）；
                // 这里只剩横屏底栏（底栏+mini 合一）与竖屏 mini。
                // 2026-12-13：横屏三块的隐藏不再靠增删节点（硬切），改由下面这条退场进度驱动。
                // 搜索态的隐藏已含在 glassDockProgress 里，这里不再用 !isSearching 硬切。
                showNavigation = navigationState is HomeNavigationState.Main,
                // 与竖屏底栏 / mini 完全同一组值：几何进度 / 模糊浓度 / 缩放（见 miniModifier 里的 dockFadeBlur）
                dockProgress = { glassDockProgress.coerceIn(0f, 1f) },
                dockBlurPx = { 50f * glassDockBlurProgress.coerceIn(0f, 1f) },
                dockScale = { 1f - 0.28f * glassDockProgress.coerceIn(0f, 1f) },
                hasSong = currentSong != null,
                items = bottomItems,
                selectedId = selectedBottomTabIndex,
                onSelect = onBottomBarClick,
                onSearch = { glassSearchExpanded = true },
                backdrop = screenBackdrop,
                // 2026-12-19 用户「打开关闭的时候 mini 播放器会变成灰黑色闪烁」+
                // 「要直接变成实色」。原来浮层在场就采覆盖层盒（subPageBackdrop），但浮层
                // 没铺满时那层大片透明，mini 模糊出来就是一截灰黑。
                // 现在形变期间（整页快照在场）**不给采样源**：MiniPlayer 内建了这条降级 ——
                // miuixBackdrop 为 null 时 useGlass=false，直接走 solidGlassFallbackColor() 实色
                // （与「高级材质关闭」时全 App 同一档），不模糊任何一帧。平时仍采 screenBackdrop。
                miniBackdrop = if (morphPageSnapshot != null) null else screenBackdrop,
                blurColors = blurColors,
                miniModifier = {
                    Modifier.padding(start = railContentPad)
                        .align(Alignment.BottomCenter)
                        .zIndex(3f)
                        .then(if (isWideScreen) {
                            val maxWidth = (configuration.screenWidthDp.dp - railContentPad - 24.dp).coerceAtLeast(320.dp)
                            Modifier.width(minOf(480.dp, maxWidth))
                        } else Modifier.fillMaxWidth())
                        .offset {
                            val drag = if (selectedBottomTabIndex == 2) mineDashboardDragProgress.coerceIn(0f, 1f) else 0f
                            val morph = if (isWideScreen) 0f else miniPlayerMorphOffsetY.value
                            // 平板动态帖子详情：mini 直接下移离屏（手机竖屏走假 mini 快照，恒 0）
                            val dynamicHide = if (isWideScreen) dynamicPostMiniOffset.value else 0f
                            val hidden = if (bottomBarDockedAway) 4000f else 0f
                            IntOffset(0, (drag * (miniPlayerHidePx + miniPlayerOffsetPx) + morph + dynamicHide + searchDetailMiniOffsetPx + hidden).roundToInt())
                        }
                        .graphicsLayer {
                            val drag = if (selectedBottomTabIndex == 2) mineDashboardDragProgress.coerceIn(0f, 1f) else 0f
                            // 动态帖子详情期间真 mini 已整体撤出组合（见 MiniPlayer 调用处），
                            // 这里不再做 alpha 处理。
                            alpha = (1f - drag) * searchDetailMiniAlpha
                        }
                        // Keep the shrink origin on the card edge, ahead of the bottom padding.
                        // 搜索 dock 收起（glassDockProgress）的模糊 + 缩放 + 淡出。
                        .dockFadeBlur(
                            progress = { glassDockProgress.coerceIn(0f, 1f) },
                            blurPx = { 50f * glassDockBlurProgress.coerceIn(0f, 1f) },
                            scale = { 1f - 0.28f * glassDockProgress.coerceIn(0f, 1f) },
                            originY = 1f,
                        )
                        .padding(bottom = if (isWideScreen) 20.dp else miniPlayerOffset)
                        .then(if (playerSheet != null && currentSong != null && playlistForMini.isNotEmpty()) miniDragGesture else Modifier)
                },
                // 2026-11-30 用户「手机横屏时的mini播放器无法上滑展开，只能点击展开」：
                // 横屏位置由 MgLandscapeBottomBar 的布局决定，但**手势必须单独注入** ——
                // 否则 miniDragGesture 传不进去，只剩点击展开。
                miniGestureModifier = {
                    if (playerSheet != null && currentSong != null && playlistForMini.isNotEmpty()) {
                        miniDragGesture
                    } else {
                        Modifier
                    }
                },
            ) { modifier, backdrop, colors ->
                // 动态帖子详情打开期间：手机竖屏真 mini 撤出组合（不画、不响应触摸），
                // 原位由 chrome 层里的静态副本顶替，随整页快照一起被压下去（见上方「假 mini」）。
                // 平板不撤出 —— 那里没有假 mini，真 mini 靠 dynamicPostMiniOffset 下移离屏。
                // 横屏底栏与 mini 合在 MgLandscapeBottomBar 里、保持实时，不参与这条路径。
                // 「一镜到底」关闭时（2026-12-19 用户「动态页的不用下移啊，和开启时一样直接消失
                // 用静态的去衔接」）：没有快照可压，假 mini 不建，真 mini 照旧撤出 = 直接消失。
                if (!(showDynamicPostMorph && !isPhoneLandscape && !isWideScreen)) {
                MiniPlayer(
                    song = currentSong,
                    isPlaying = isPlaying,
                    previousTrack = if (isPhoneLandscape) null else previousOfCurrent,
                    nextTrack = if (isPhoneLandscape) null else nextOfCurrent,
                    onPreviousClick = { viewModel.playPrevious() },
                    onPlayPauseClick = { viewModel.togglePlayPause() },
                    onNextClick = { viewModel.playNext() },
                    onOpenQueue = { if (currentSong != null) queueSheetOpenState.value = true },
                    onExpand = { if (currentSong != null && playlistForMini.isNotEmpty()) playerSheet?.open() },
                    sheetState = playerSheet,
                    sheetCardLayer = miniPlayerLayer,
                    sheetContentLayer = miniContentLayer,
                    miuixBackdrop = backdrop,
                    blurColors = colors,
                    // 2026-11-30 横屏底栏三块共用一条底边：mini 卡片要贴 62dp 容器
                    // 底边（默认 Center 会上下各悬空 4dp，破坏对齐）。
                    // 竖屏保持 Center —— 那里拖拽热区更大是刻意设计。
                    cardAlignment = if (isPhoneLandscape) {
                        Alignment.BottomCenter
                    } else {
                        Alignment.Center
                    },
                    // 2026-11-30 横屏：外层 MgLandscapeBottomBar 已统一给 18dp 边距，
                    // mini 容器自带的 22dp 必须归零，否则叠成 40dp
                    //（用户「右侧的播放器+搜索则纹丝不动」的根因）。
                    horizontalPadding = if (isPhoneLandscape) 0.dp else null,
                    modifier = modifier,
                )
                }
            }
        }

        // 竖屏大屏的侧栏已上移到 NavGraph 主壳（2026-11-25 按 Mishka 契约收敛为全 App 唯一一份）：
        // Mishka 的 `GlassNavigationRail` 只在壳里挂一次，二级页期间只把 selectedIndex 传 -1。
        // 这里原先自己又挂了一份（backdrop = screenBackdrop），与横屏那份材质/层级都不一致 —— 已删除。
        // 竖屏平板的判定也随之改由主壳的 `rememberIsRailWideScreen()`（窗口宽 ≥ 600dp）负责。

        // Full Screen Player Overlay 已提升至 NavGraph 层（FullScreenPlayerOverlay），
        // 作为 NavDisplay/左栏之上的最顶层浮层，从底部全屏展开，完全不受左栏影响。
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun QuizReminderSheet(
    onDismissRequest: () -> Unit,
    onStartQuiz: () -> Unit,
    /**
     * 长按「开始测试」直接完成测试（2026-12-02 用户要求）。
     *
     * 「完全测试」= 跳过答题、按已通过处理 —— 与答题页 `交卷` 按钮的长按同一语义
     * （那边 `onLongClick` 直接 `onComplete()`）。放在开始测试按钮上，是因为
     * 这个弹窗是用户被拦住的第一道门槛，老用户重装后不想再答一遍时不必先进答题页。
     */
    onCompleteDirect: () -> Unit,
) {
    val dismiss = LocalTemplateActionSheetDismiss.current
    // 2026-11-29 用户口径「底部按钮的底距以及正文内容的顶距没优化，按二级弹窗的样式改造」。
    //
    // 两个根因都不在本文件，而在 NexioUI 的弹窗结构：
    //  ① 正文顶距：内容 Box 与浮层标题栏是**兄弟节点**，标题栏不参与布局 ——
    //    所以顶距必须由内容自己让（原来只留 16 + 12dp，文字直接贴在标题底下）。
    //  ② 按钮底距：NexioUI 把整张卡片下移「状态栏 + 5dp」，写死的 24dp 正好落进这段
    //    偏移里，按钮贴到手势条甚至被裁掉一截。
    // 修法照已统一的二级弹窗口径：
    //  顶距 = 共享层下发的标题栏顶距；底距 = 状态栏 + 5dp + 24dp（平板只有 24dp）。
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val titleInset = LocalMgaideSheetTitleInset.current
    val buttonHeight = 56.dp
    // 与左右边距（TemplateActionSheet 的 horizontal 24dp）齐平，同一口径
    val buttonBottomPadding = 24.dp

    TemplateActionSheet(
        title = tr("使用常识测试", ja = "常識テストについて", en = "Common sense test", hk = "使用常識測試"),
        leftIcon = MgaideIcons.Close,
        rightIcon = Icons.Rounded.Close,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = onDismissRequest,
        showRightButton = false,
        bottomPadding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = titleInset),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tr("必须完成该测试，否则会一直进行提示", ja = "このテストを完了するまで、この案内が表示され続けます", en = "This prompt keeps appearing until you finish the test", hk = "必須完成呢個測試，否則會一直提示"),
                fontSize = 15.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 2026-12-02 用户要求「在开始测试按钮上也加一个长按直接完全测试的功能」。
            //
            // 不能用 miuix 的 `Button` 了 —— 它的 `clickable` 只有 onClick，
            // 而 `combinedClickable` 不能叠在 clickable 之上（两个手势识别器抢同一段按下）。
            // 所以改成与答题页「交卷」按钮完全同构的写法：Box + clip + background +
            // combinedClickable，视觉参数（56dp 高 / 16dp 圆角 / primary 底 / 白字 18sp Bold）
            // 与原来的 miuix Button 保持一致。
            val haptic = LocalHapticFeedback.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        bottom = if (isTablet) {
                            buttonBottomPadding
                        } else {
                            WindowInsets.statusBars.asPaddingValues()
                                .calculateTopPadding() + 5.dp + buttonBottomPadding
                        }
                    )
                    .height(buttonHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MiuixTheme.colorScheme.primary)
                    .combinedClickable(
                        onClick = { dismiss { onStartQuiz() } },
                        onLongClick = {
                            // 长按给一次重触觉确认，再直接按「已通过」落盘并关弹窗
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            dismiss { onCompleteDirect() }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("开始测试", ja = "テストを開始", en = "Start test", hk = "開始測試"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    HomeScreen()
}

