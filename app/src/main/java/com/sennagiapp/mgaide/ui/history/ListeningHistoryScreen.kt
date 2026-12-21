package com.sennagiapp.mgaide.ui.history

import com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase

import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import top.yukonga.miuix.kmp.icon.MiuixIcons

import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import com.sennagiapp.mgaide.ui.components.artwork.PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS
import com.sennagiapp.mgaide.ui.components.artwork.artworkFlipCameraDistance
import com.sennagiapp.mgaide.ui.components.artwork.artworkFlipFrame
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCoverUrl
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.home.MorphPageShell
import com.sennagiapp.mgaide.ui.home.LocalRailContentInset
import com.sennagiapp.mgaide.ui.home.LocalRailState
import com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow
import com.sennagiapp.mgaide.ui.home.rememberIsRailWideScreen
import com.sennagiapp.mgaide.ui.home.OobeCubicOutEasing
import com.sennagiapp.mgaide.ui.home.OobeFifthpowerOutEasing
import com.sennagiapp.mgaide.ui.home.OobeQuadraticOutEasing
import com.sennagiapp.mgaide.ui.home.OobeQuartOutEasing
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.home.BounceIconButton
import com.sennagiapp.mgaide.ui.home.playerControlIconTransition
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

import com.sennagiapp.mgaide.ui.theme.rememberDynamicColorEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberListeningStatsEnabledState
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur


import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.tr

// Data Model for History View
data class HistoryRecord(
    val item: MusicItem,
    val timestamp: LocalDateTime,
    val timestampMs: Long
)

/** 顶栏 tab 的顺序与对应的视图模式（2026-10-27：年月日/周切换由 tab 栏承载） */
// 顶层 val 只在类加载时求值一次，换语言后不会更新；改成函数实时取
private fun historyModeTabs() = listOf(
    tr("日", ja = "日", en = "Day", hk = "日"),
    tr("周", ja = "週", en = "Week", hk = "週"),
    tr("月", ja = "月", en = "Month", hk = "月"),
    tr("年", ja = "年", en = "Year", hk = "年")
)
private val HISTORY_MODE_VALUES = listOf(
    MusicViewModel.HistoryViewMode.DAY,
    MusicViewModel.HistoryViewMode.WEEK,
    MusicViewModel.HistoryViewMode.MONTH,
    MusicViewModel.HistoryViewMode.YEAR,
)

/** 各视图模式下当前时段的文案（顶栏日期胶囊 / 横向滚轮共用） */
private fun historyPeriodLabel(viewMode: MusicViewModel.HistoryViewMode, date: LocalDate): String =
    when (viewMode) {
        MusicViewModel.HistoryViewMode.DAY -> date.format(
                DateTimeFormatter.ofPattern(tr("MM月dd日", ja = "MM月dd日", en = "MMM d", hk = "MM月dd日"))
            )
        MusicViewModel.HistoryViewMode.WEEK -> {
            val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
            val start = date.with(fieldISO, 1)
            val end = date.with(fieldISO, 7)
            "${start.format(DateTimeFormatter.ofPattern("MM.dd"))}-${end.format(DateTimeFormatter.ofPattern("MM.dd"))}"
        }
        MusicViewModel.HistoryViewMode.MONTH -> date.format(
                DateTimeFormatter.ofPattern(tr("yyyy年MM月", ja = "yyyy年MM月", en = "yyyy-MM", hk = "yyyy年MM月"))
            )
        MusicViewModel.HistoryViewMode.YEAR -> date.format(
                DateTimeFormatter.ofPattern(tr("yyyy年", ja = "yyyy年", en = "yyyy", hk = "yyyy年"))
            )
    }

/** 导航路由版听歌记录页（保留给「我的」页等仍走导航栈的入口） */
@Composable
internal fun ListeningHistoryScreen(
    // 用应用级共享实例（= 听歌历史文件属主）：否则导航作用域副本在销毁时会用空快照覆盖
    // 听歌时长文件，并且「清空听歌记录」只会清到副本、被属主重新写回
    viewModel: MusicViewModel = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel,
    onBack: () -> Unit = {}
) {
    ListeningHistoryPage(viewModel = viewModel, onBack = onBack)
}

/**
 * 听歌记录页的**一镜到底形变外壳**（2026-10-28 用户要求"做成我的收藏页那种页面类型，
 * 进退的过渡动画也一致"）—— 形变骨架照搬 ui.home.FavoritesDetailScreen：
 * 卡片快照淡出 + 内容淡入 + 从卡片位置放大铺满（含圆角形变裁剪），退场反向。
 */
@Composable
internal fun ListeningHistoryMorphScreen(
    viewModel: MusicViewModel,
    cardBounds: androidx.compose.ui.geometry.Rect,
    cardSnapshot: android.graphics.Bitmap?,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: Float,
    onBackStart: () -> Unit,
    onBack: () -> Unit,
    useMorphAnimation: Boolean = true,
    contentWindowOffsetX: Float = 0f,
    onContentBackdropChange: (top.yukonga.miuix.kmp.blur.LayerBackdrop?) -> Unit = {}
) {
    MinePageMorphScreen(
        cardBounds = cardBounds,
        cardSnapshot = cardSnapshot,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = screenCornerRadius,
        onBackStart = onBackStart,
        onBack = onBack,
        useMorphAnimation = useMorphAnimation,
        contentWindowOffsetX = contentWindowOffsetX
    ) { onPageBack ->
        ListeningHistoryPage(
            viewModel = viewModel,
            onContentBackdropChange = onContentBackdropChange,
            onBack = onPageBack
        )
    }
}

/**
 * 「我的」页小部件二级页通用一镜到底形变外壳（2026-11-07 用户口径"那些小部件能进入
 * 二级页的动画都改成进入听歌记录卡片的同款"）——骨架即听歌记录卡的形变实现，
 * 页面内容以 content(onPageBack) 注入；onPageBack = 带退场动画的返回（页内返回键用）。
 */
@Composable
internal fun MinePageMorphScreen(
    cardBounds: androidx.compose.ui.geometry.Rect,
    cardSnapshot: android.graphics.Bitmap?,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: Float,
    onBackStart: () -> Unit,
    onBack: () -> Unit,
    useMorphAnimation: Boolean = true,
    contentWindowOffsetX: Float = 0f,
    /** 源控件圆角（dp）：必须与被点那张卡实际画的一致，否则形变每帧都对不上（默认小部件 20dp）。 */
    sourceCornerRadiusDp: Float = 20f,
    content: @Composable (onPageBack: () -> Unit) -> Unit
) {
    // 2026-11-11：形变骨架换成课程表迁移过来的 MorphTransition（三进度 + 绘制期裁切 +
    // 预测性返回跟手）；签名不变，所以 6 个二级页都不用改。
    // 播放界面是更上层的浮层：它可见时不接管返回，让系统返回先去关播放界面。
    val playerOverlayOpen = com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible.current.value
    val predictiveBackEnabled = com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState().value
    val isDark = isSystemInDarkTheme()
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
        sourceCornerRadiusDp = sourceCornerRadiusDp,
    ) { _, _, onPageBack ->
        content(onPageBack)
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListeningHistoryPage(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    // 页内内容层 backdrop 上报（2026-10-28）：morph 覆盖层在 HomeScreen 内容盒之外，
    // mini 播放器的模糊材质采样不到这里 —— 显示期间把页内 backdrop 上报给宿主切换
    onContentBackdropChange: (top.yukonga.miuix.kmp.blur.LayerBackdrop?) -> Unit = {}
) {
    val context = LocalContext.current
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    if (showClearHistoryConfirm) {
        TemplateActionSheet(
            title = tr("清空听歌记录", ja = "再生履歴を消去", en = "Clear listening history", hk = "清空聽歌記錄"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Delete,
            onDismissRequest = { showClearHistoryConfirm = false },
            onLeftClick = { showClearHistoryConfirm = false },
            onRightClick = {
                viewModel.clearListeningAndPlaybackHistory()
                Toast.makeText(context, tr("已清空听歌记录", ja = "再生履歴を消去しました", en = "Listening history cleared", hk = "已清空聽歌記錄"), Toast.LENGTH_SHORT).show()
                showClearHistoryConfirm = false
            }
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = tr("将清空所有听歌统计与播放历史，且无法恢复。", ja = "再生統計と履歴をすべて消去します。元に戻せません。", en = "This clears all listening stats and history and cannot be undone.", hk = "會清空所有聽歌統計同播放歷史，而且無法復原。"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    val listeningStatsEnabled = rememberListeningStatsEnabledState().value
    if (!listeningStatsEnabled) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = tr("听歌统计已关闭", ja = "再生統計はオフです", en = "Listening stats are off", hk = "聽歌統計已關閉"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr("请在设置 → 功能 → 音频里重新开启", ja = "設定 → 機能 → オーディオ で再度オンにしてください", en = "Turn it back on in Settings → Features → Audio", hk = "請喺設定 → 功能 → 音頻入面重新開啟"),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(text = tr("返回", ja = "戻る", en = "Back", hk = "返回"), onClick = onBack)
            }
        }
        return
    }
    val viewMode by viewModel.historyViewMode.collectAsState()
    val selectedDate by viewModel.historySelectedDate.collectAsState()
    val stats by viewModel.currentHistoryStats.collectAsState()
    val statsCache by viewModel.historyStatsCache.collectAsState()
    val playbackHistory by viewModel.playbackHistory.collectAsState()

    // Ensure data is loaded and updated
    LaunchedEffect(Unit) {
        viewModel.ensurePlaybackHistoryLoaded()
        viewModel.ensureListeningHistoryLoaded()
        // 2026-10-28 用户口径：进入听歌记录页一定要显示今天的数据
        viewModel.resetHistoryToToday()
    }

    // 2026-12-15 用户「听歌记录页的一些专辑图加载有问题，我云端换了源之后它不会重载」：
    // 播放事件里存的是**播放当时**的封面链接；云端换源后曲库里的 cover 已经变了，但
    // 事件表里的 cover 还是旧的（域名/路径都变了，云源会 404 / 被防盗链拦下），历史页
    // 直接拿记录里的 cover 去加载就一直转圈/空白。曲库非空后按「标题+歌手」把事件里
    // 的封面/音源链接刷新成当前曲库的值——纯内存过滤比对，不写磁盘（链接没变不触发）。
    // 等曲库加载（冷启动时列表是异步来的）：到点非空就刷一次历史元数据，超时不阻塞。
    LaunchedEffect(Unit) {
        val catalogs = listOf(
            viewModel.qukuList, viewModel.liveList, viewModel.sliceList, viewModel.materialList
        )
        if (catalogs.none { it.value.isNotEmpty() }) {
            val deadline = System.currentTimeMillis() + 15_000L
            while (System.currentTimeMillis() < deadline && catalogs.none { it.value.isNotEmpty() }) {
                kotlinx.coroutines.delay(150L)
            }
        }
        if (catalogs.any { it.value.isNotEmpty() }) viewModel.syncHistoryMetadataWithLibrary()
    }

    fun normalizeForMode(mode: MusicViewModel.HistoryViewMode, date: LocalDate): LocalDate {
        return when (mode) {
            MusicViewModel.HistoryViewMode.DAY -> date
            MusicViewModel.HistoryViewMode.WEEK -> {
                val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
                date.with(fieldISO, 1)
            }
            MusicViewModel.HistoryViewMode.MONTH -> date.withDayOfMonth(1)
            MusicViewModel.HistoryViewMode.YEAR -> date.withDayOfYear(1)
        }
    }

    val normalizedSelectedDate = remember(viewMode, selectedDate) {
        normalizeForMode(viewMode, selectedDate)
    }

    val topBarIconButtonColor = MiuixTheme.colorScheme.surfaceContainer
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    // 上报条件与下方 layerBackdrop 挂载条件（advancedMaterial）一致，保证上报时必在录制
    androidx.compose.runtime.DisposableEffect(advancedMaterial, backdrop) {
        onContentBackdropChange(if (advancedMaterial) backdrop else null)
        onDispose { onContentBackdropChange(null) }
    }
    val topAppBarColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f,
        contrast = 1f,
        saturation = 1.2f
    )

    // ⚠️ 折叠/非折叠态是"每个日期各自一份"的状态：这里按选中日期重建 ScrollBehavior ——
    // 2026-10-28 左右滑动切换日期已删（连 HorizontalPager 底层一起移除），箭头/滚轮切日期
    // 后列表直接换数据；如果共用一份，从已滚动（标题已折叠）的日期切到新日期，标题会保持
    // 折叠态、与"新内容在顶部"矛盾。重建即"换日期 = 回到非折叠态"。
    val scrollBehavior = key(normalizedSelectedDate) { MiuixScrollBehavior() }

    // 2026-12-05 用户「三个页面没有做左侧栏未折叠时的避让」：本页是自建 Scaffold，
    // 顶栏/列表此前都没有让位。大屏保留左栏（听歌记录 morph）时：
    //  · 顶栏内容层（返回键/标题/日周月年 tab）整体让开左栏，bottomContent 随 contentModifier 生效；
    //  · 与 625 模板口径一致 —— 大屏不展示未折叠大标题，标题 alpha 随 rail morph 连续显隐。
    val railState = LocalRailState.current
    // 2026-12-13：判据改为「左栏在位的大屏」（短边 ≥ 600dp），手机横屏不再误入导致标题消失
    val isRailWideUi = railState != null && com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    val railTitleFollow = isRailWideUi && LocalRailTitleFollow.current
    val railInsetNow = LocalRailContentInset.current
    val topBarTitleAlpha: () -> Float = if (railTitleFollow) {
        // 8.6.635 item 8：竖屏悬浮化后 inset 竖屏恒 0，alpha 直读 railState.progress
        { (railState?.progress ?: 0f).coerceIn(0f, 1f) }
    } else {
        { 1f }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造，现在好像只有
            // 厦门页是对的，上滑时会有新版 miuix 的特性」：
            // 这处自建 Scaffold 的 TopAppBar 换成 GlassTopAppBar（大标题折叠 + 滚动浮出
            // band + 玻璃返回钮/玻璃操作钮）。
            // 下面的 tab 栏仍走 bottomContent，随大标题一起折叠上移。
            GlassTopAppBar(
                title = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
                // 内容滚动判定（齐 miuix glass 指南 5.4）：切筛选跳顶是程序化滚动，需要它。
                isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                    scrollBehavior,
                ),
                largeTitle = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
                // 大屏统一折叠到顶部 + 标题随左栏 morph 淡入淡出（与 MgListPage/MgContentPage 同口径）
                expandable = !isRailWideUi,
                backdrop = if (advancedMaterial) backdrop else null,
                scrollBehavior = scrollBehavior,
                progressiveBlur = advancedMaterial,
                bandBrush = rememberGlassBandBrush(),
                bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                titleAlpha = topBarTitleAlpha,
                // 关掉默认横向避让：miuix 会把挖孔横向 insets 加给整条顶栏，横屏时标题被推出大半屏宽
                defaultWindowInsetsPadding = false,
                // 2026-12-05：顶栏内容层（返回键/标题/日周月年 tab）随左栏让位
                contentModifier = Modifier.padding(start = railInsetNow),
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
                actions = {
                    // 「所有统计」入口提到顶栏右上角（2026-10-27 用户口径）：原先它是每个
                    // 时段页面列表最后一张卡，翻到日/周/月/年任意一页都能看到，重复且占版。
                    // 图标用 miuix 扩展图标里的 MindMap（节点/关系图），在这套图标里最接近
                    // "统计 / 数据"的语义；整套图标没有 chart 类图标，All（全部）是备选。
                    val statsNavController = LocalNavController.current
                    MgGlassTopBarAction(
                        icon = MgaideIcons.MindMap,
                        contentDescription = tr("所有统计", ja = "すべての統計", en = "All stats", hk = "所有統計"),
                    ) { statsNavController?.push(Route.AllListeningStats) }
                },
                bottomContent = {
                    // 2026-12-14：标出顶栏槽位 + 透出顶栏自己的滚动判定 —— 让日/周/月/年
                    // 轨道 tab 上滑后淡入 miuix 阴影（见 GlassTabs 的 LocalTabTopBarScrolled）。
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides
                            com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(scrollBehavior),
                    ) {
                    // ── 日/周/月/年 tab（原"年月日切换"，2026-10-27 改为 tab 承载）──
                    // 2026-10-28：旧的横向日期滚轮（选日期态）已整体删除 —— 左右滑动
                    // 切日期的入口只剩顶部箭头与「今天」胶囊
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // 2026-12-03 用户「听歌记录页 / 所有统计页的轨道 tab 左右边距和别的
                            // 页面的不一样，是不是多层嵌套了」：没有多层嵌套 —— 就是这里写死了 20dp，
                            // 而小镇炸了吗 / 毛怪雷达 / 群聊推荐 / 美化分类 / 厦门全部走
                            // GlassTabTopBarHorizontalPadding（= miuix 顶栏 12dp，反编译确认）。
                            // 20dp 比它们每边多缩进 8dp，整条轨道窄一圈。改成同一常量对齐。
                            .padding(horizontal = GlassTabTopBarHorizontalPadding)
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // 2026-11-23 用户反馈「听歌记录页、所有统计页的顶栏你没有改造，tab 也是」：
                        // 日/周/月/年 tab 换成 miuix 玻璃分段 tab（与工具页子页面同一套）。
                        // segmented = true 走 GlassSegmentedTabRow（有轨道 + 滑块）；
                        // 滑块颜色见 GlassTabs 里的说明 —— 按用户口径取页面背景色，不用强调色。
                        MgGlassTabRow(
                            tabs = historyModeTabs(),
                            selectedIndex = HISTORY_MODE_VALUES.indexOf(viewMode).coerceAtLeast(0),
                            onSelect = { index ->
                                HISTORY_MODE_VALUES.getOrNull(index)?.let { viewModel.setHistoryViewMode(it) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            backdrop = if (advancedMaterial) backdrop else null,
                            segmented = true,
                        )
                    }
                    }
                }
            )
        },
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    ) { innerPadding ->
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // 当前选中时段的统计与明细（2026-10-28：Pager 已删，列表直接按选中日期变更数据显示）
        val currentStats = statsCache[normalizedSelectedDate] ?: stats
        val currentPlaybackHistory = remember(playbackHistory, normalizedSelectedDate, viewMode) {
            val zoneId = ZoneId.systemDefault()
            playbackHistory.filter { record ->
                val recordDate = Instant.ofEpochMilli(record.timestamp).atZone(zoneId).toLocalDate()
                when (viewMode) {
                    MusicViewModel.HistoryViewMode.DAY -> recordDate == normalizedSelectedDate
                    MusicViewModel.HistoryViewMode.WEEK -> {
                        val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
                        val startOfWeek = normalizedSelectedDate.with(fieldISO, 1)
                        val endOfWeek = normalizedSelectedDate.with(fieldISO, 7)
                        !recordDate.isBefore(startOfWeek) && !recordDate.isAfter(endOfWeek)
                    }
                    MusicViewModel.HistoryViewMode.MONTH -> recordDate.year == normalizedSelectedDate.year && recordDate.month == normalizedSelectedDate.month
                    MusicViewModel.HistoryViewMode.YEAR -> recordDate.year == normalizedSelectedDate.year
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (advancedMaterial) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 底部越界回弹（2026-10-28 用户反馈"周视图的底部越界回弹没了"）：
                    // 删 Pager 时被一起删掉了，恢复原套法 —— 外层 Box 挂橡皮筋，
                    // 内层关掉系统默认的 stretch 过滚动，避免两套效果叠加
                    .bounceOverscroll()
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    LazyColumn(
                        // 顶栏折叠/非折叠态由这条滚动连接驱动（与群聊页同一套 TopAppBar + ScrollBehavior）
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            // 2026-12-05：列表随左栏让位
                            start = railInsetNow,
                            top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                            bottom = 24.dp + navBarPadding
                        )
                    ) {
                val onRequestClearHistory = { showClearHistoryConfirm = true }

                // 当前时段头部（2026-10-28 用户口径）：左「‹ 日期 ›」箭头点按切换（箭头位置
                // 固定，不随日期文字长度变化；按压反馈=图标变浅，不用系统涟漪）；右侧「今天」
                // 扁平胶囊（抄播放编辑页「应用」），不在今天时高亮可按、一键切回今天。
                // 左右滑动切换日期已删（连 Pager 与横向日期滚轮一起移除）。
                item(key = "dateHeader") {
                    val isToday = normalizedSelectedDate == normalizeForMode(viewMode, LocalDate.now())
                    HistoryPeriodHeader(
                        viewMode = viewMode,
                        date = normalizedSelectedDate,
                        isToday = isToday,
                        onPrev = { viewModel.prevHistoryDate() },
                        onNext = { viewModel.nextHistoryDate() },
                        onBackToToday = { viewModel.resetHistoryToToday() }
                    )
                }
                when (viewMode) {
                    MusicViewModel.HistoryViewMode.DAY -> DayViewContent(
                        stats = currentStats,
                        playbackHistory = currentPlaybackHistory,
                        selectedDate = normalizedSelectedDate,
                        onRequestClearHistory = onRequestClearHistory,
                        viewModel = viewModel
                    )
                    MusicViewModel.HistoryViewMode.WEEK -> WeekViewContent(
                        stats = currentStats,
                        useDynamicColor = false,
                        onRequestClearHistory = onRequestClearHistory
                    )
                    MusicViewModel.HistoryViewMode.MONTH -> MonthViewContent(
                        stats = currentStats,
                        selectedDate = normalizedSelectedDate,
                        playbackHistory = currentPlaybackHistory,
                        onRequestClearHistory = onRequestClearHistory
                    )
                    MusicViewModel.HistoryViewMode.YEAR -> YearViewContent(
                        stats = currentStats,
                        onRequestClearHistory = onRequestClearHistory
                    )
                }
                    }
                }
            }

        }
    }
}

// ---------------- Content Views ----------------

fun androidx.compose.foundation.lazy.LazyListScope.DayViewContent(
    stats: MusicViewModel.ExtendedHistoryStats,
    playbackHistory: List<MusicViewModel.PlaybackRecord>,
    selectedDate: LocalDate,
    onRequestClearHistory: () -> Unit,
    viewModel: MusicViewModel
) {
    // 1. Most Played Today（当天没听歌也显示占位卡）
    item {
        // 翻转方向随切天变化：切到后一天正翻、切到前一天反翻（2026-10-28 用户口径）。
        // 加固（2026-10-28 用户反馈"有时候方向还是会错"）修掉两个漏洞：
        // ① prevDate 原是普通 remember，挂在 LazyListScope.item 里 —— 切去周/月/年视图再回
        //   日视图时 item 被销毁重建，prevDate 重置为 null，方向记忆清零，此后切前一天也被
        //   判成正翻；改 rememberSaveable（存 epochDay，Long.MIN_VALUE 表示"无上一天"）跨
        //   item 重建/页面回收保留。
        // ② prevDate 原用 LaunchedEffect（帧末协程）回写，快速连续切天时存在"方向已按旧
        //   基准算出、基准还停在更早一天"的滞后窗口（如 10-25→10-27→10-26 被误判正翻）；
        //   改 SideEffect 在重组提交后同步回写，用户下一次交互前基准必然就位。
        var prevDateEpochDay by rememberSaveable { mutableLongStateOf(Long.MIN_VALUE) }
        val mostPlayedFlipDirection = when {
            prevDateEpochDay == Long.MIN_VALUE -> 1
            selectedDate.toEpochDay() > prevDateEpochDay -> 1
            else -> -1
        }
        SideEffect { prevDateEpochDay = selectedDate.toEpochDay() }
        MostPlayedCard(
            data = stats.mostPlayedSong,
            title = tr("今日听得最多", ja = "今日の再生トップ", en = "Most played today", hk = "今日聽得最多"),
            flipDirection = mostPlayedFlipDirection,
            onLongPress = onRequestClearHistory
        )
    }

    // 2. Stats
    item {
        StatsCard(stats, tr("今日听歌统计", ja = "今日の再生統計", en = "Today's stats", hk = "今日聽歌統計"), onLongPress = onRequestClearHistory)
    }

    // 3. Timeline
    item {
        TimelineCard(
            playbackHistory = playbackHistory,
            selectedDate = selectedDate,
            viewModel = viewModel
        )
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.WeekViewContent(
    stats: MusicViewModel.ExtendedHistoryStats,
    useDynamicColor: Boolean,
    onRequestClearHistory: () -> Unit
) {
    // 1+2. 图表与单曲榜（2026-10-28 用户要求：大屏（≥600dp）时前两卡并排、窄屏保持上下排列；
    // 并排时外层 Row 统一左右 20dp 边距、卡间 12dp，卡片自身 sidePadding 置 0 避免双份边距）
    item {
        BoxWithConstraints {
            if (maxWidth >= 600.dp) {
                // 2026-12-12 用户「周视图太灾难了…右侧卡片高度也对不上，你需要深度调整」：
                // 原来 Row 里两卡各按内容高排布，左边柱状图卡远高于右边三首歌的榜单卡，
                // 两卡底边错开一截。改用 EqualHeightRow 两遍测量：先各按自然高量，
                // 再让矮的那张撑到与高的那张等高 —— 短卡照顾长卡，底边齐平。
                EqualHeightRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    identity = MusicViewModel.HistoryViewMode.WEEK to stats.topSongs.size
                ) {
                    WeeklyChartCard(
                        stats.dailyDurations,
                        useDynamicColor,
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TopSongsCard(
                        stats.topSongs,
                        tr("本周单曲", ja = "今週のトップ曲", en = "Top songs this week", hk = "本週單曲"),
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                }
            } else {
                Column {
                    WeeklyChartCard(stats.dailyDurations, useDynamicColor)
                    TopSongsCard(stats.topSongs, tr("本周单曲", ja = "今週のトップ曲", en = "Top songs this week", hk = "本週單曲"))
                }
            }
        }
    }

    // 3. Stats
    item {
        StatsCard(stats, tr("本周听歌统计", ja = "今週の再生統計", en = "This week's stats", hk = "本週聽歌統計"), onLongPress = onRequestClearHistory)
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.MonthViewContent(
    stats: MusicViewModel.ExtendedHistoryStats,
    selectedDate: LocalDate,
    playbackHistory: List<MusicViewModel.PlaybackRecord>,
    onRequestClearHistory: () -> Unit
) {
    // 1+2. 月历与单曲榜（2026-10-28 用户要求：大屏（≥600dp）时前两卡并排、窄屏保持上下排列；
    // 并排时外层 Row 统一左右 20dp 边距、卡间 12dp，卡片自身 sidePadding 置 0 避免双份边距）
    item {
        // Reuse logic to build historyData map for the calendar
        val historyData = remember(playbackHistory) {
            val map = mutableMapOf<LocalDate, MutableList<HistoryRecord>>()
            playbackHistory.forEach { record ->
                val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(record.timestamp), ZoneId.systemDefault())
                val date = dt.toLocalDate()
                val historyRecord = HistoryRecord(record.item, dt, record.timestamp)

                if (!map.containsKey(date)) {
                    map[date] = mutableListOf()
                }
                map[date]?.add(historyRecord)
            }
            map
        }

        BoxWithConstraints {
            if (maxWidth >= 600.dp) {
                // 2026-12-12 用户「平板下的月视图本月单曲下面空了，请做成短的卡片照顾长的卡片，
                // 把高度拉一下对齐」：日历卡是 7 列正方形格，平板半屏宽 → 极高；
                // 右边三首歌的榜单卡只有一半高，右列下方空一大片。
                // 同周视图：EqualHeightRow 两遍测量，矮卡撑到与日历卡等高。
                EqualHeightRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    identity = MusicViewModel.HistoryViewMode.MONTH to stats.topSongs.size
                ) {
                    CalendarView(
                        currentMonth = YearMonth.from(selectedDate),
                        onMonthChange = {}, // No-op
                        onDateSelected = {}, // No-op
                        historyData = historyData,
                        interactive = false,
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TopSongsCard(
                        stats.topSongs,
                        tr("本月单曲", ja = "今月のトップ曲", en = "Top songs this month", hk = "本月單曲"),
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                }
            } else {
                Column {
                    CalendarView(
                        currentMonth = YearMonth.from(selectedDate),
                        onMonthChange = {}, // No-op
                        onDateSelected = {}, // No-op
                        historyData = historyData,
                        interactive = false
                    )
                    TopSongsCard(stats.topSongs, tr("本月单曲", ja = "今月のトップ曲", en = "Top songs this month", hk = "本月單曲"))
                }
            }
        }
    }

    // 3. Stats
    item {
        StatsCard(stats, tr("本月听歌统计", ja = "今月の再生統計", en = "This month's stats", hk = "本月聽歌統計"), onLongPress = onRequestClearHistory)
    }
}

fun androidx.compose.foundation.lazy.LazyListScope.YearViewContent(
    stats: MusicViewModel.ExtendedHistoryStats,
    onRequestClearHistory: () -> Unit
) {
    // 1+2. 月历格子与单曲榜（2026-10-28 用户要求：大屏（≥600dp）时前两卡并排、窄屏保持上下排列；
    // 并排时外层 Row 统一左右 20dp 边距、卡间 12dp，卡片自身 sidePadding 置 0 避免双份边距）
    item {
        BoxWithConstraints {
            if (maxWidth >= 600.dp) {
                // 2026-12-12 同周/月视图：EqualHeightRow 两遍测量，矮卡撑到与高卡等高
                EqualHeightRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    identity = MusicViewModel.HistoryViewMode.YEAR to stats.topSongs.size
                ) {
                    YearlyGridCard(
                        stats.monthlyTopSongs,
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                    TopSongsCard(
                        stats.topSongs,
                        tr("本年单曲", ja = "今年のトップ曲", en = "Top songs this year", hk = "本年單曲"),
                        sidePadding = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                }
            } else {
                Column {
                    YearlyGridCard(stats.monthlyTopSongs)
                    TopSongsCard(stats.topSongs, tr("本年单曲", ja = "今年のトップ曲", en = "Top songs this year", hk = "本年單曲"))
                }
            }
        }
    }

    // 3. Stats
    item {
        StatsCard(stats, tr("本年听歌统计", ja = "今年の再生統計", en = "This year's stats", hk = "本年聽歌統計"), onLongPress = onRequestClearHistory)
    }
}

// ---------------- Cards & Components ----------------

/**
 * 日视图「今日听得最多」卡片。
 *
 * 2026-10-28 用户口径：
 * - 当天没听歌 → 年视图足迹同款占位（灰色底 + 居中唱片图案）；
 * - 有歌时封面用**播放界面同款翻转动画**（[artworkFlipFrame] 同一套相机/过冲/模糊规格），
 *   切换天数直接翻转；翻到后一天正翻、翻到前一天反翻（[flipDirection] 由调用方给出）。
 */
@Composable
fun MostPlayedCard(
    data: Pair<MusicItem, Int>?,
    title: String,
    flipDirection: Int = 1,
    onLongPress: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .then(
                if (onLongPress != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onLongPress = { onLongPress() })
                    }
                } else {
                    Modifier
                }
            ),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // ── 封面（播放界面同款翻转）──
                // face 内容为空 = 未听歌占位面（灰底 + 唱片图案），与有歌封面互相翻转。
                // 2026-10-28 用户二轮口径：
                //  ① 去掉外层 64dp 裁剪框 —— 播放界面的翻转外层从不裁剪（clip=false），
                //     圆角由每个面内容自己带，翻转侧面才不会被"框"住；
                //  ② 每次进入日视图先显示占位面，再翻转到封面（frontUrl 初始为 null）。
                val targetCover = data?.first?.cover
                var frontUrl by remember { mutableStateOf<String?>(null) }
                var backUrl by remember { mutableStateOf<String?>(null) }
                var direction by remember { mutableIntStateOf(1) }
                val flipProgress = remember { Animatable(1f) }
                // 请求队列（conflated）+ 独立协程顺序执行：快速切天时当前翻转一定完整
                // 播完（含结尾过冲回正）再翻向最新目标 —— 与播放界面 rememberArtworkFlipState 同款结构
                val flipRequests = remember { kotlinx.coroutines.channels.Channel<Pair<String?, Int>>(kotlinx.coroutines.channels.Channel.CONFLATED) }
                LaunchedEffect(Unit) {
                    var currentFront: String? = frontUrl
                    for ((target, dir) in flipRequests) {
                        if (target == currentFront) continue
                        direction = dir
                        backUrl = target
                        // 与播放界面 ArtworkFlipState.finish() 逐参数一致（2026-10-28 用户反馈
                        // "这动画被你魔改了，和播放界面的不一样"——之前时长被我写成固定 360ms）：
                        // ① 时长用播放界面的 PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS(400)
                        // ② 按"剩余时长"推进（本处每圈都从头开始，即整段 400ms），保底 60ms
                        // ③ tween(FastOutSlowInEasing) 冲到过冲点 1.04（≈7.2°）
                        // ④ 临界弹簧（dampingRatio=1 / stiffness=100）轻缓回正，无二次回弹
                        flipProgress.snapTo(0f)
                        val remaining = (PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS * (1f - flipProgress.value))
                            .roundToInt()
                            .coerceAtLeast(60)
                        flipProgress.animateTo(
                            1.04f,
                            tween(remaining, easing = FastOutSlowInEasing)
                        )
                        flipProgress.animateTo(
                            1f,
                            spring(dampingRatio = 1f, stiffness = 100f, visibilityThreshold = 0.001f)
                        )
                        frontUrl = target
                        currentFront = target
                        backUrl = null
                    }
                }
                LaunchedEffect(targetCover, flipDirection) {
                    flipRequests.trySend(targetCover to flipDirection)
                }
                val flipFrame = artworkFlipFrame(
                    if (backUrl != null) flipProgress.value else 1f,
                    direction
                )
                val shownCover = if (flipFrame.showBack && backUrl != null) backUrl else frontUrl
                // 旋转层：只做 rotationY + 相机距离（clip=false 不裁剪）。
                // 2026-10-28 用户反馈"翻转时圆角处有异常（被裁/变白）"根因：之前把
                // renderEffect(模糊) 与 rotationY 放在同一 graphicsLayer —— renderEffect
                // 会让该层离屏渲染并按 bounds 强制裁剪，旋转越界内容被硬切 + Clamp
                // 拉伸边缘，圆角处就出现切边/发白。播放界面 ArtworkFlipLayer 是两层结构：
                // 模糊 renderEffect 挂在**内容层**、旋转挂在外层，这里改成同构。
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            rotationY = flipFrame.rotationY
                            cameraDistance = artworkFlipCameraDistance(size.width, size.height)
                            clip = false
                        }
                ) {
                    // 2026-10-28 三轮排查定根因："圆角处异常/发白"不是边界裁剪，而是
                    // **圆角与模糊的嵌套顺序反了**。播放界面 PlaybackArtworkFrame 的链是
                    // .playbackArtworkClip(圆角).then(artworkEffect 模糊) —— 圆角 clip 在
                    // **外层**、模糊在**内层**：高斯作用于方形满铺图（边缘全是不透明像素，
                    // 采样不会引入透明），结果再被外层裁成干净圆角。
                    // 之前反过来（圆角在最内）：高斯把圆角外的透明 alpha 混进边缘 → 圆角一圈
                    // 发灰/发白。Modifier 后写的在内层，故顺序为 .clip(圆角).graphicsLayer(模糊)。
                    // 半径 = 64dp×0.08×blurFraction（与播放界面"封面边长×0.08"口径一致）。
                    val faceBlurModifier = Modifier.graphicsLayer {
                        if (android.os.Build.VERSION.SDK_INT >= 31) {
                            val radius = 64.dp.toPx() * 0.08f * flipFrame.blurFraction
                            renderEffect = if (radius > 0.1f) {
                                BlurEffect(radius, radius, TileMode.Clamp)
                            } else null
                        }
                    }
                    if (shownCover == null) {
                        // 未听歌占位面：灰色底 + 居中唱片图案（年视图足迹同款）
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(faceBlurModifier)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            VinylPattern(modifier = Modifier.size(40.dp))
                        }
                    } else {
                        Image(
                            painter = rememberAsyncImagePainter(rememberLocalFirstCoverUrl(shownCover)),
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(faceBlurModifier),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                if (data != null) {
                    Column {
                        Text(text = data.first.title ?: tr("未知", ja = "不明", en = "Unknown", hk = "未知"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(text = data.first.artist ?: tr("未知", ja = "不明", en = "Unknown", hk = "未知"), style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = tr("播放 ${data.second} 次", ja = "${data.second} 回再生", en = "Played ${data.second} times", hk = "播放 ${data.second} 次"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Column {
                        Text(text = tr("暂无听歌", ja = "再生なし", en = "Nothing played", hk = "暫無聽歌"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = tr("这一天还没有播放记录", ja = "この日の再生履歴はありません", en = "No plays on this day", hk = "呢一日仲未有播放記錄"), style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun StatsCard(
    stats: MusicViewModel.ExtendedHistoryStats,
    title: String,
    onLongPress: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .then(
                if (onLongPress != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onLongPress = { onLongPress() })
                    }
                } else {
                    Modifier
                }
            ),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            // 「有时长、没明细」= 这一段的播放明细已经被滚动窗口丢掉了：
            // playback_history.json 只保留最近 5000 条，而按天时长（_listeningHistory）
            // 与按天次数（_dailyPlayCounts）是永久的 ⇒ 老时段只剩时长/次数，没有曲目明细。
            // 这种情况不要把"不知道"显示成"0 首 / 暂无数据"，那看起来就是 bug。
            //
            // 判据用「明细为空」而不是「次数为 0」：加了次数账本之后，明细没了次数还在，
            // 那时次数照常显示，只有"不同歌曲 / 时段分布"无从得知。
            val detailsExpired = stats.songPlayCounts.isEmpty() &&
                (stats.totalDurationMs > 0L || stats.totalPlayCountAll > 0)

            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(label = tr("总时长", ja = "合計時間", en = "Total time", hk = "總時長"), value = formatDuration(stats.totalDurationMs))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(
                        label = tr("总次数", ja = "合計回数", en = "Total plays", hk = "總次數"),
                        value = if (stats.totalPlayCountAll > 0) {
                            "${stats.totalPlayCountAll}" + tr("首", ja = "曲", en = "", hk = "首")
                        } else if (detailsExpired) {
                            "—"
                        } else {
                            "0" + tr("首", ja = "曲", en = "", hk = "首")
                        },
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    StatItem(
                        label = tr("不同歌曲", ja = "曲数", en = "Unique songs", hk = "不同歌曲"),
                        value = if (detailsExpired) "—" else "${stats.songPlayCounts.size}" + tr("首", ja = "曲", en = "", hk = "首"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Distribution
            Text(text = tr("时段分布", ja = "時間帯の分布", en = "By time of day", hk = "時段分佈"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(12.dp))

            TimeDistributionBar(
                distribution = stats.timeDistribution,
                emptyText = tr("暂无数据", ja = "データなし", en = "No data", hk = "暫無數據"),
            )
        }
    }
}

@Composable
fun TimeDistributionBar(
    distribution: Map<String, Int>,
    /** 空态文案：早期只记时长的时段单独提示，别让用户以为是没数据 */
    emptyText: String = tr("暂无数据", ja = "データなし", en = "No data", hk = "暫無數據"),
) {
    val periods = listOf(
        tr("凌晨", ja = "未明", en = "Night", hk = "凌晨"),
        tr("上午", ja = "午前", en = "Morning", hk = "上午"),
        tr("下午", ja = "午後", en = "Afternoon", hk = "下午"),
        tr("晚上", ja = "夜", en = "Evening", hk = "晚上")
    )
    val periodColors = mapOf(
        periods[0] to Color(0xFF9FA8DA),
        periods[1] to Color(0xFFFFCC80),
        periods[2] to Color(0xFF81D4FA),
        periods[3] to Color(0xFFB39DDB)
    )
    
    val total = distribution.values.sum().toFloat()
    
    if (total > 0) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer)
        ) {
            periods.forEach { period ->
                val count = distribution[period] ?: 0
                if (count > 0) {
                    val weight = count / total
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxHeight()
                            .background(periodColors[period] ?: Color.Gray)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            periods.forEach { period ->
                val count = distribution[period] ?: 0
                val percentage = (count / total * 100).toInt()
                if (count > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(periodColors[period] ?: Color.Gray, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$period $percentage%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    } else {
        Text(emptyText, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
fun TopSongsCard(
    songs: List<Pair<MusicItem, Int>>,
    title: String,
    // 大屏并排时由外层 Row 统一控制左右边距（2026-10-28 用户要求宽屏前两卡并排）
    sidePadding: Dp = 20.dp,
    // 并排时由调用方传 fillMaxHeight，让短卡被拉齐到与旁边长卡等高
    //（2026-12-12 用户「做成短的卡片照顾长的卡片，把高度拉一下对齐」）
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = sidePadding, vertical = 8.dp),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            // 2026-12-12 用户「平板下的月视图本月单曲下面空了」：
            // 原来空列表直接 return 整卡不渲染，右侧永远没有卡与日历等高 ——
            // 改为照常出卡、内部给空态，等高才有对象可拉。
            if (songs.isEmpty()) {
                Text(
                    text = tr("暂无听歌", ja = "再生なし", en = "Nothing played", hk = "暫無聽歌"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
                return@Column
            }
            songs.forEachIndexed { index, (item, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (index < 3) MaterialTheme.colorScheme.primary else Color.Gray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(24.dp)
                    )
                    Image(
                        painter = rememberAsyncImagePainter(
                            // 与首页同款「本地优先」：本地有封面文件就直出（零网络），没有才走云端
                            rememberLocalFirstCover(item)
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.title ?: tr("未知", ja = "不明", en = "Unknown", hk = "未知"), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = tr("${count}次", ja = "${count} 回", en = "${count}x", hk = "${count} 次"), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }
        }
    }
}

/**
 * 两卡并排且等高。
 *
 * 2026-12-12 用户「平板下的月视图本月单曲下面空了，请做成短的卡片照顾长的卡片，
 * 把高度拉一下对齐」「周视图…右侧卡片高度也对不上」。
 *
 * 为什么不用 `Row(Modifier.height(IntrinsicSize.Max))`：日历 / 年度格子里是
 * `aspectRatio(1f)` 的正方形格 —— 高度由宽度反推，而 Compose 的 Intrinsic 测量
 * 对 aspectRatio 拿不到确定值，量出来是 0 或错值，行高会塌掉、日历被压扁。
 *
 * ⚠️ 2026-12-12 修崩溃（用户「听歌记录页一进去就闪退」）：
 * 前一版对同一批 `Measurable` **连续 measure 两次**，直接崩：
 * `IllegalStateException: measure() may not be called multiple times on the same Measurable`。
 * Compose 的 `Measurable` 是一次性消耗品，量过一次就作废。
 *
 * 现在改用**跨布局轮次的收敛**，每轮每个 Measurable 只量一次：
 *  · 第 1 轮：`rowHeightPx` 还是 0 ⇒ 高度放开量自然高，取最大值写回 state；
 *  · 第 2 轮：state 生效 ⇒ 所有子项按**固定高 = rowHeightPx** 量（maxHeight 也设成它，
 *    `fillMaxHeight()` 才解析得出来），最高的那张自然高就等于它 ⇒ 本轮 max 不变
 *    ⇒ 不再写 state，收敛，不会死循环。
 * 代价只是首帧多一次布局，视觉不可见（第 1 轮画出来的高度就是正确的自然高）。
 *
 * ⚠️ 2026-12-12 修「月视图底部留白太多」（用户附图）：
 * 第 1 轮量自然高时用的是 `maxHeight = constraints.maxHeight` —— 那是 **LazyColumn
 * 的视口高度**（整屏）。两张卡都带 `fillMaxHeight()`，于是第一轮就双双被撑到整屏高，
 * 取 max 得整屏高，第二轮锁死成整屏高 ⇒ 卡片被拉得极高，右侧「本月单曲」只有一首歌，
 * 下方一大片空白。修法：第 1 轮把高度上限放开成 `Constraints.Infinity`，
 * 量到的才是**内容自然高**；日历卡 6 行格子的高成为行高，单曲卡被拉到等高即止。
 *
 * ⚠️ 2026-12-12 再修「从年视图切换成月视图才会重新出现底部大留白」（用户二次反馈）：
 * 周 / 月 / 年三个视图都是在同一个 `when (viewMode)` 分支里调本函数，**处在同一组合位置**，
 * Compose 会把它们当成同一个节点复用 —— 包括这里的 `remember`。
 * 年视图的 `YearlyGridCard` 只有 12 个格子（3 行），量出的行高比月视图小；
 * 反过来从年切到月时，上一轮留下的行高会被继续使用，月视图第 1 轮就被锁在
 * 「年视图的行高」上（或反向把月的高度带给年），于是留白重现。
 *
 * 修法：加 [identity] 参数并作为 `remember` 的 key —— 视图类型一变就丢掉上一份行高，
 * 重新从 0 开始量。**这是必须的**：不传就等于跨视图串味。
 *
 * ⚠️ 2026-12-12 三修「平板上月视图留白还在，周视图也有」（用户实测，前两次都没修透）：
 * 真机日志（E/EQROW）量到的现场是这样的 ——
 * ```
 * 年 → 月：target=0  h=[1003, 2048]   ← 右卡自然高被量成 2048
 *          target=2048 h=[2048, 2048] ← 锁死 2048，留白重现
 * 正常月： target=0  h=[1003, 781]    ← 右卡只有 781
 * ```
 * 根因不在测量方式，而在**单曲榜条数随视图变化**：年视图取 10 首、周/月只取 3 首
 * （`PlaybackHistoryStatistics` 里 `take(if (mode == YEAR) 10 else 3)`）。
 * 切到月视图的**第一帧**，右卡还在渲染年视图那 10 首的内容（高度约 2048px），
 * 于是这一帧量出的「自然高」是 2048；它被写回 state 后就**永久锁死** ——
 * 之后数据换成 3 首、卡内容变矮，也不会再收缩，右列下方就空出一大块。
 * 这就是「只有从年视图切到月视图才出现」的真正原因（也是周视图偶发的原因）。
 *
 * 修法：把**单曲榜条数并入 [identity]** —— 条数一变就当新布局，行高作废重量。
 * 三个调用点都传 `viewMode to stats.topSongs.size`。
 */
@Composable
fun EqualHeightRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    /**
     * 布局身份：内容换了一套（周↔月↔年、单曲榜条数变了）就必须变，
     * 否则会沿用上一套量出的行高。**必须把单曲榜条数一起带上**，原因见下方注释。
     */
    identity: Any? = null,
    content: @Composable () -> Unit,
) {
    // 上一轮量出的行高（px）。0 = 还没量过（第一轮）。
    // identity 变了 ⇒ 这是一套新内容 ⇒ 行高作废重来（见上方 2026-12-12 二次修复）。
    val rowHeightPx = androidx.compose.runtime.remember(identity) {
        androidx.compose.runtime.mutableIntStateOf(0)
    }

    // ⚠️ 2026-12-12 修「月视图留白仍在、周视图也出现」（用户三次反馈）：
    // 这个 state 过去是在下面 `Layout { }` 的**测量 lambda 内部**读的，
    // 而测量 lambda 跑在 layout 阶段 —— 在那里读 State 不会被 Compose 登记为依赖，
    // 写回 `rowHeightPx` 后**不会触发重新布局**。于是第一轮量完就停在那儿：
    // 矮卡永远只有自然高、高卡撑满行高，两卡从不等高，右列下方一片空白。
    // 必须把值读到 composable 作用域（会正确登记依赖，写入即失效重组 → 重新测量）。
    val target = rowHeightPx.intValue
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val gapPx = spacing.roundToPx()
        val count = measurables.size
        if (count == 0) {
            return@Layout layout(0, 0) {}
        }
        val totalGap = gapPx * (count - 1)
        val slotWidth = ((constraints.maxWidth - totalGap) / count).coerceAtLeast(0)

        // 每个 Measurable 本轮只 measure 一次。
        val placeables = measurables.map { measurable ->
            if (target > 0) {
                // 已知目标行高：宽高都锁死，子项的 fillMaxHeight() 才生效
                measurable.measure(
                    androidx.compose.ui.unit.Constraints(
                        minWidth = slotWidth,
                        maxWidth = slotWidth,
                        minHeight = target,
                        maxHeight = target,
                    )
                )
            } else {
                // 第一轮：高度**完全放开**，量内容自然高。
                //
                // 这里不能传 constraints.maxHeight —— LazyColumn 视口就是整屏，
                // 而两张卡都带 fillMaxHeight()，一传上限它们立刻被撑满整屏，
                // 量出来的「自然高」其实是视口高，后续就锁死在整屏高（留白根因）。
                measurable.measure(
                    androidx.compose.ui.unit.Constraints(
                        minWidth = slotWidth,
                        maxWidth = slotWidth,
                        minHeight = 0,
                        maxHeight = androidx.compose.ui.unit.Constraints.Infinity,
                    )
                )
            }
        }
        val maxHeight = placeables.maxOf { it.height }
        if (maxHeight != target) {
            // 行高变了：写回 state，下一轮布局按它锁死。收敛后不再写。
            rowHeightPx.intValue = maxHeight
        }
        layout(constraints.maxWidth, maxHeight) {
            var x = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x, 0)
                x += placeable.width + gapPx
            }
        }
    }
}

@Composable
fun WeeklyChartCard(
    dailyDurations: Map<java.time.DayOfWeek, Float>,
    useDynamicColor: Boolean = false,
    // 大屏并排时由外层 Row 统一控制左右边距（2026-10-28 用户要求宽屏前两卡并排）
    sidePadding: Dp = 20.dp,
    // 并排时由调用方传 fillMaxHeight，与右侧单曲卡等高
    modifier: Modifier = Modifier,
) {
    val barProgress = remember { Animatable(0f) }

    // 数字淡入独立于柱子生长：柱子停稳后再淡入（2026-10-28 用户反馈
    // "柱子升起的时候不要显示数字，停下来再淡入"——原来 0.65 起边升边显）
    val labelAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        barProgress.snapTo(0f)
        labelAlpha.snapTo(0f)
        barProgress.animateTo(
            targetValue = 1f,
            // 2026-10-28 用户口径：去掉末尾回弹（原 (0.34, 1.56) 曲线会过冲），
            // 生长速率先快后慢、平滑（easeOut 类曲线，无过冲）
            animationSpec = tween(
                durationMillis = 800,
                easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
            )
        )
        labelAlpha.animateTo(1f, tween(durationMillis = 250))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            // 2026-12-12 修「平板周视图左侧卡片左边距大右边距大」：
            // 原来这里写死 20dp，没用 sidePadding 形参 —— 外层 Row 已有 20dp，
            // 并排时左侧卡实际左右各 40dp，右侧单曲卡是 0dp，两卡宽度与边距全歪。
            .padding(horizontal = sidePadding, vertical = 8.dp),
        // 2026-10-28 用户口径：卡片圆角对齐「本周单曲」的 16dp（原 24dp 不一致）
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        // 内边距对齐 TopSongsCard 的 16dp（原 24dp，并排时两卡标题行高差一截）
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr("一周听歌时长 (小时)", ja = "1週間の再生時間（時間）", en = "Listening this week (hours)", hk = "一週聽歌時長（小時）"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            val days = java.time.DayOfWeek.values()
            val maxVal = dailyDurations.values.maxOrNull() ?: 1f
            val displayMax = if (maxVal > 0) maxVal else 1f
            val barAreaHeight = 200.dp
            // 柱顶数字带（2026-10-30 用户口径：数字从柱内搬到柱顶**外侧**、角度摆正）：
            // 单独让出这一条给数字，柱区仍是 200dp —— 柱子高度与网格线的比例保持不变，
            // 只是整张图连同卡片高出一截
            val barLabelBand = 24.dp
            
            val colorScheme = MaterialTheme.colorScheme
            val barThemePairs = if (useDynamicColor) {
                listOf(
                    colorScheme.primary to colorScheme.onPrimary,
                    colorScheme.secondary to colorScheme.onSecondary,
                    colorScheme.tertiary to colorScheme.onTertiary,
                    colorScheme.error to colorScheme.onError,
                    colorScheme.primaryContainer to colorScheme.onPrimaryContainer,
                    colorScheme.secondaryContainer to colorScheme.onSecondaryContainer,
                    colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
                )
            } else {
                listOf(
                    Color(0xFFCE93D8) to Color.Black, // Purple 200
                    Color(0xFFEF9A9A) to Color.Black, // Red 200
                    Color(0xFFE1BEE7) to Color.Black, // Purple 100
                    Color(0xFFD1C4E9) to Color.Black, // Deep Purple 100
                    Color(0xFFFFAB91) to Color.Black, // Deep Orange 200
                    Color(0xFFB39DDB) to Color.Black, // Deep Purple 200
                    Color(0xFF90CAF9) to Color.Black  // Blue 200
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barAreaHeight + barLabelBand)
            ) {
                // 网格线只铺柱区：顶部那条要与最高柱的柱顶重合，不能整框均分
                //（否则柱区被数字带压掉 24dp，最高柱永远差一截够不到最上面的线）
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = barLabelBand)
                ) {
                    val step = size.height / 4
                    for (i in 0..4) {
                        val y = step * i
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.2f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = barLabelBand),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { index, day ->
                        val value = dailyDurations[day] ?: 0f
                        val heightRatio = value / displayMax

                        // 2026-10-28 用户口径二轮反馈："周四往后都是0了，柱子还是有初始高度"：
                        // 原来的 minVisualRatio=0.32 保底高度删掉 —— 0 就没有柱子（数值随柱子消失）；
                        // 切换日期时柱子高度平滑过渡到新值（不重新从 0 长出）；
                        // 进入周视图时再乘 barProgress 整体从 0 升起
                        val dateSwitchHeightRatio by animateFloatAsState(
                            targetValue = heightRatio,
                            animationSpec = tween(
                                durationMillis = 300,
                                easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                            ),
                            label = "weeklyBarHeight"
                        )
                        val animatedHeightRatio = (dateSwitchHeightRatio * barProgress.value).coerceIn(0f, 1f)
                        val barColor = if (value > 0f) {
                            barThemePairs[index % barThemePairs.size].first
                        } else {
                            colorScheme.surfaceVariant
                        }
                        // 数字的出现与消失都淡入淡出（2026-10-30 用户口径）：柱高归零时目标
                        // alpha = 0，animateFloatAsState 正反两个方向各走一条 260ms 曲线；
                        // 入场再乘 labelAlpha（柱子停稳后才淡入，2026-10-28 口径保留）。
                        val barLabelAlpha by animateFloatAsState(
                            targetValue = if (animatedHeightRatio > 0.001f) 1f else 0f,
                            animationSpec = tween(durationMillis = 260),
                            label = "weeklyBarLabelAlpha"
                        )

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            // 数字要落在柱顶**外侧**，得知道柱子的实际高度：柱高 = 列高 × 高度比例
                            //（柱子就是 fillMaxHeight(ratio)，比例基准正是列高）
                            val barHeight = maxHeight * animatedHeightRatio

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(animatedHeightRatio)
                                    .align(Alignment.BottomCenter)
                                    // 顶部**始终最大胶囊态**（半径=柱形短边一半，CornerSize(50) 百分比
                                    // 圆角自动收敛到几何上限，柱子再窄/再矮都是圆头）、底部直角
                                    //（柱子立在 x 轴上，底部不收圆）。2026-10-28 用户口径。
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = CornerSize(50), topEnd = CornerSize(50),
                                            bottomStart = CornerSize(0), bottomEnd = CornerSize(0)
                                        )
                                    )
                                    .background(barColor)
                            )

                            // 数值（2026-10-30 用户口径：从柱内搬到柱顶外侧、角度摆回正向）：
                            // 底边抬到柱顶之上 4dp；数字在柱外，颜色改用卡片正文色（柱内那套
                            // 深色对比色放到白/深色卡片上都不可读）
                            Text(
                                text = String.format("%.1f", value),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    // 列宽比 "12.5" 还窄时也要完整居中画出（不换行、不省略）
                                    .wrapContentWidth(
                                        align = Alignment.CenterHorizontally,
                                        unbounded = true
                                    )
                                    .offset(y = -(barHeight + 4.dp))
                                    .alpha(barLabelAlpha * labelAlpha.value)
                            )
                        }
                    }
                }

            }

            // 周几标签放在横轴下方（2026-10-28 用户二轮反馈："我让你把周几放在下面，
            // 你放在上面干什么"—— 上轮编辑误把标签行插进了柱状图 Box 内部，Box 内
            // 默认顶部对齐导致标签出现在图上方）。必须放在 Box 外、图的正下方；
            // 列对齐方式与柱子行一致（等分 + 同间距）。
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEach { day ->
                    Text(
                        text = weekdayLabel(day),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun YearlyGridCard(
    monthlyTopSongs: Map<java.time.Month, Pair<MusicItem, Int>>,
    // 大屏并排时由外层 Row 统一控制左右边距（2026-10-28 用户要求宽屏前两卡并排）
    sidePadding: Dp = 20.dp,
    // 并排时由调用方传 fillMaxHeight（2026-12-12 高度对齐）
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(10.dp)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = sidePadding, vertical = 8.dp),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr("年度听歌足迹", ja = "年間の再生記録", en = "Yearly listening", hk = "年度聽歌足跡"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Use Column with Rows instead of LazyVerticalGrid to avoid nested scrolling issues
            // 2026-10-28 用户口径：一行最多 4 个月份（12 个月 → 3 行 × 4 列）
            val months = java.time.Month.values()
            val cols = 4
            val rows = (months.size + cols - 1) / cols

            // 揭示动画（与月视图日历同款，2026-10-28）：先全部灰色唱片卡，随机 1-5 轮
            // 把有听歌的月份翻成封面卡（洗牌不按顺序），每轮系统震动，非线性间隔、全程 <1s
            var revealedMonths by remember(monthlyTopSongs.keys.hashCode()) {
                mutableStateOf(emptySet<java.time.Month>())
            }
            LaunchedEffect(monthlyTopSongs.keys.hashCode()) {
                val listened = months
                    .filter { !monthlyTopSongs[it]?.first?.cover.isNullOrBlank() }
                    .shuffled()
                revealedMonths = emptySet()
                if (listened.isEmpty()) return@LaunchedEffect
                delay(80)
                // 与月历同款震动规则：固定 4 轮、每轮均分剩余量（向上取整），
                // 保证每轮都有揭示、每轮都震动
                val rounds = 4
                var cursor = 0
                repeat(rounds) { round ->
                    if (cursor >= listened.size) return@repeat
                    vibrateTick(context)
                    val roundsLeft = rounds - round
                    val remaining = listened.size - cursor
                    val chunk = maxOf(1, (remaining + roundsLeft - 1) / roundsLeft)
                    val next = minOf(cursor + chunk, listened.size)
                    revealedMonths = revealedMonths + listened.subList(cursor, next).toSet()
                    cursor = next
                    if (cursor < listened.size) delay(kotlin.random.Random.nextLong(60, 141))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (c in 0 until cols) {
                            val index = r * cols + c
                            if (index >= months.size) {
                                Spacer(modifier = Modifier.weight(1f))
                                continue
                            }
                            val month = months[index]
                            val data = monthlyTopSongs[month]
                            val coverUrl = data?.first?.cover
                            val isRevealed = month in revealedMonths
                            val cellScale = remember(month) { Animatable(1f) }
                            LaunchedEffect(isRevealed) {
                                if (isRevealed) {
                                    cellScale.animateTo(0.85f, tween(70))
                                    cellScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
                                }
                            }
                            // 2026-10-28 用户口径：月份字放在**图外**左下角（参考截图的
                            // Spotify 网格：封面卡 + 下方左对齐小字），卡片只留干净封面
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .graphicsLayer {
                                            scaleX = cellScale.value
                                            scaleY = cellScale.value
                                        }
                                        .clip(cardShape)
                                ) {
                                    AnimatedContent(
                                        targetState = isRevealed && !coverUrl.isNullOrBlank(),
                                        transitionSpec = { playerControlIconTransition() },
                                        contentAlignment = Alignment.Center,
                                        label = "yearlyCoverReveal"
                                    ) { showCover ->
                                        if (showCover) {
                                            // 听过歌（已揭示）：干净封面铺满，无任何叠加文字
                                            Image(
                                                painter = rememberAsyncImagePainter(
                                                    rememberLocalFirstCover(data?.first)
                                                ),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(cardShape)
                                            )
                                        } else {
                                            // 没听过 / 未揭示：灰色卡片 + 居中唱片图案
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(cardShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                VinylPattern(modifier = Modifier.size(52.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tr("${month.value}月", ja = "${month.value}月", en = "M${month.value}", hk = "${month.value}月"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 黑胶唱片简笔图案（年视图未听歌月份的占位）：外环 + 内环 + 标签面 + 中孔 */
@Composable
private fun VinylPattern(modifier: Modifier = Modifier) {
    // 2026-10-28 用户口径：颜色淡化些，只当背景纹理不抢眼
    val tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
    val hole = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier) {
        val min = size.minDimension
        drawCircle(color = tint, radius = min * 0.46f, style = Stroke(width = min * 0.07f))
        drawCircle(color = tint, radius = min * 0.30f, style = Stroke(width = min * 0.03f))
        drawCircle(color = tint, radius = min * 0.13f)
        drawCircle(color = hole, radius = min * 0.04f)
    }
}

@Composable
fun TimelineCard(
    playbackHistory: List<MusicViewModel.PlaybackRecord>,
    selectedDate: LocalDate,
    viewModel: MusicViewModel
) {
    // Filter for selected date locally for display
    val selectedRecords = playbackHistory.filter { 
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), ZoneId.systemDefault())
        dt.toLocalDate() == selectedDate
    }.map { 
        HistoryRecord(
            it.item,
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), ZoneId.systemDefault()),
            it.timestamp
        )
    }.sortedByDescending { it.timestamp }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr("今日听歌时间线", ja = "今日の再生タイムライン", en = "Today's timeline", hk = "今日聽歌時間線"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (selectedRecords.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        tr("暂无记录", ja = "記録がありません", en = "No records", hk = "暫無記錄"),
                        color = Color.Gray
                    )
                }
            } else {
                selectedRecords.forEach { record ->
                    key(record.timestampMs) {
                        TimelineItem(
                            record = record
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
    }
}

fun formatDuration(ms: Long): String {
    val hours = ms / 3600000
    val minutes = (ms % 3600000) / 60000
    // 2026-10-28 用户口径：小时/分改成 h/m（听歌记录页与"所有统计"页共用本函数）
    return "${hours}h${minutes}m"
}

/** 系统短震动（月历封面揭示每轮一次），失败静默（与工具页同款 EFFECT_TICK） */
private fun vibrateTick(context: android.content.Context) {
    runCatching {
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        vibrator?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
    }
}

@Composable
fun CalendarView(
    currentMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    historyData: Map<LocalDate, List<HistoryRecord>>,
    interactive: Boolean = true,
    // 大屏并排时由外层 Row 统一控制左右边距（2026-10-28 用户要求宽屏前两卡并排）
    sidePadding: Dp = 20.dp,
    // 并排时由调用方传 fillMaxHeight（2026-12-12 高度对齐）
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = sidePadding, vertical = 8.dp),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 2026-10-28 用户反馈：月份标题去掉（顶部时段切换器上已有"2026年9月"，
            // 卡片里再放一份重复且占版），卡片直接从星期表头开始

            // Days of Week Header
            Row(modifier = Modifier.fillMaxWidth()) {
                // 中文用单字（日一二三四五六），日英用 S/M/T/W/T/F/S 式短名
                val daysOfWeek = weekdayHeaders()
                daysOfWeek.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Days Grid
            val daysInMonth = currentMonth.lengthOfMonth()
            val firstDayOfMonth = currentMonth.atDay(1)
            val dayOfWeek = firstDayOfMonth.dayOfWeek.value % 7 // 0 for Sunday, 1 for Monday...
            val startOffset = if (firstDayOfMonth.dayOfWeek.value == 7) 0 else firstDayOfMonth.dayOfWeek.value

            val totalCells = daysInMonth + startOffset
            val rows = (totalCells + 6) / 7

            // 2026-10-28 用户口径：进入月视图 / 切换月份时，日历**先全空白**（不显示封面），
            // 然后分 1-5 轮随机把"有听歌"的日期卡片翻成封面卡片（不按日期顺序），
            // 每轮开始时系统震动一下；单卡动画 = 卡片先回弹缩放，封面按播放页下载按钮
            // 的同款交错过渡（playerControlIconTransition：旧内容先缩掉、新内容再长出来）出现。
            // remember(currentMonth)：切月份自动重置；数据异步到达（keys 变化）时重播一轮。
            val context = LocalContext.current
            var revealedDates by remember(currentMonth) { mutableStateOf(emptySet<LocalDate>()) }
            val historyDataSignature = remember(historyData) { historyData.keys.hashCode() }
            LaunchedEffect(currentMonth, historyDataSignature) {
                val listenedDates = historyData.entries
                    .filter { entry -> !entry.value.maxByOrNull { it.timestamp }?.item?.cover.isNullOrBlank() }
                    .map { it.key }
                    .shuffled()
                revealedDates = emptySet()
                if (listenedDates.isEmpty()) return@LaunchedEffect
                delay(80)
                // 震动规则（2026-10-28 用户二轮反馈"不管怎么延迟，最终一定要震出4轮"）：
                // 轮数**固定 4**，每轮均分剩余量（向上取整）—— 每轮必有揭示、必震一次，
                // 延迟只影响节奏不影响轮数
                val rounds = 4
                var cursor = 0
                repeat(rounds) { round ->
                    if (cursor >= listenedDates.size) return@repeat
                    vibrateTick(context)
                    val roundsLeft = rounds - round
                    val remaining = listenedDates.size - cursor
                    val chunk = maxOf(1, (remaining + roundsLeft - 1) / roundsLeft)
                    val next = minOf(cursor + chunk, listenedDates.size)
                    revealedDates = revealedDates + listenedDates.subList(cursor, next).toSet()
                    cursor = next
                    if (cursor < listenedDates.size) delay(kotlin.random.Random.nextLong(60, 141))
                }
            }

            // 行距 8dp = 格子左右间隙（格子自带 4dp 内边距），上下行距与左右间距一致
            //（2026-10-28 用户反馈"缩小每天之间的间距，且做到上下行距和左右间距一致"）
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val dayIndex = row * 7 + col - startOffset + 1
                            if (dayIndex in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayIndex)
                                val records = historyData[date]
                                val lastRecord = records?.maxByOrNull { it.timestamp }
                                // 2026-10-28 用户口径：格子 = 圆形；听过歌 → 封面铺满 +
                                // 均匀深色遮罩 + 居中日期；没听过 → 卡片色圆形 + 居中日期
                                //（今天 = 强调色实色填充）。揭示动画：卡片先回弹（缩到 0.85
                                // 再弹簧回 1，过冲收尾），内容按 playerControlIconTransition
                                //（旧内容先缩掉、新内容延迟 130ms 再长出来）切换。
                                val coverUrl = lastRecord?.item?.cover
                                val isRevealed = date in revealedDates
                                val cellScale = remember(date) { Animatable(1f) }
                                LaunchedEffect(isRevealed) {
                                    if (isRevealed) {
                                        cellScale.animateTo(0.85f, tween(70))
                                        cellScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(4.dp)
                                        .graphicsLayer {
                                            scaleX = cellScale.value
                                            scaleY = cellScale.value
                                        }
                                        .clip(CircleShape)
                                        .then(
                                            if (interactive) Modifier.clickable { onDateSelected(date) } else Modifier
                                        )
                                        .then(
                                            if (date == LocalDate.now()) Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = isRevealed && !coverUrl.isNullOrBlank(),
                                        transitionSpec = { playerControlIconTransition() },
                                        // ⚠️ 必须显式居中：AnimatedContent 默认 TopStart 放置内容，
                                        // 且内容 lambda 不是 BoxScope，外层 Box 的 contentAlignment
                                        // 管不到它 —— 这就是日期跑到圆形左上角的根因
                                        contentAlignment = Alignment.Center,
                                        label = "calendarCoverReveal"
                                    ) { showCover ->
                                        if (showCover) {
                                            // 听过歌（已揭示）：封面铺满 + 均匀遮罩 + 居中日期
                                            // ⚠️ 内层 Box 必须显式 Center（默认 TopStart，
                                            // 否则日期又跑到左上角）
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    // 分支内容自剪圆形：动画任何瞬间都保持圆
                                                    .clip(CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = rememberAsyncImagePainter(
                                                        rememberLocalFirstCoverUrl(coverUrl)
                                                    ),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.matchParentSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        // 均匀遮罩：整圆统一压暗，日期数字在哪都看得清
                                                        .background(Color.Black.copy(alpha = 0.4f))
                                                )
                                                Text(
                                                    text = dayIndex.toString(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        } else {
                                            // 空白态 / 没听过：居中日期。今天 = 强调色实色填充、
                                            // 文字用主题 onPrimary（跟随主题）；其余天 = 卡片色
                                            val isToday = date == LocalDate.now()
                                            val fillColor =
                                                if (isToday) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                            val dateTextColor =
                                                if (isToday) MiuixTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .background(fillColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = dayIndex.toString(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dateTextColor
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineItem(
    record: HistoryRecord
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Time Column
        Column(
            modifier = Modifier
                .width(50.dp) // Reduced width
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = record.timestamp.format(timeFormatter),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }

        // Content Card
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(start = 0.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
            ),
            cornerRadius = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberAsyncImagePainter(
                        rememberLocalFirstCover(record.item)
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.item.title
                            ?: tr("未知歌曲", ja = "不明な曲", en = "Unknown song", hk = "未知歌曲"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = record.item.artist
                                ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }
    }
}

// 旧的"点一下循环切换 日→周→月→年"按钮已由顶栏 tab 栏取代（2026-10-27）

/**
 * 听歌记录页顶部时段行（2026-10-28 用户口径）：左「‹ 日期 ›」+ 右「今天」胶囊。
 * - 箭头位置固定预留（40dp 箭头 + 110dp 日期区 + 40dp 箭头），不随日期文字长度变化；
 * - 箭头按压反馈 = 图标变浅色（alpha 动画），不用系统按压反馈/涟漪；
 * - 「今天」胶囊抄长按编辑播放页右上角的「应用」（84×40dp 实色胶囊）：
 *   默认灰色不可按（已在今天），切走日期后变强调色可按，点击一键回今天。
 */
@Composable
private fun HistoryPeriodHeader(
    viewMode: MusicViewModel.HistoryViewMode,
    date: LocalDate,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onBackToToday: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 2026-10-28 用户反馈：整行水平边距与列表卡片对齐（20dp），
            // 「今天」胶囊右缘不再比卡片凸出
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HistoryArrowButton(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = tr("上一时段", ja = "前の期間", en = "Previous period", hk = "上一時段"),
            onClick = onPrev
        )
        Box(
            modifier = Modifier
                // 2026-10-28 用户反馈：150dp 预留太大（日期与箭头间距过远），收窄到 110dp
                //（最长的周标签 "12.29-01.04" 16sp Bold 也能放下）
                .width(110.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = historyPeriodLabel(viewMode, date),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
        HistoryArrowButton(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = tr("下一时段", ja = "次の期間", en = "Next period", hk = "下一時段"),
            onClick = onNext
        )
        Spacer(modifier = Modifier.weight(1f))
        TodayCapsule(enabled = !isToday, onClick = onBackToToday)
    }
}

/** 时段切换箭头：40dp 固定占位；按压反馈 = 图标变浅色（无涟漪、无缩放） */
@Composable
private fun HistoryArrowButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val baseTint = MiuixTheme.colorScheme.onBackground
    val tint by animateColorAsState(
        targetValue = if (pressed) baseTint.copy(alpha = 0.35f) else baseTint,
        animationSpec = tween(durationMillis = 80),
        label = "historyArrowTint"
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * 「今天」扁平胶囊（抄「应用」84×40dp 实色胶囊）：灰色 = 已在今天不可按；强调色 = 可一键切回。
 *
 * 动效（2026-10-28 用户反馈"按一下就有一个执行一半的回弹然后就变灰了"）：
 * - BounceIconButton **常驻**组合（enabled 只决定 onClick 是否生效）——
 *   原实现 enabled 翻 false 时会从 BounceIconButton 分支切到裸 Box 分支，
 *   按压回弹动画中途被换掉，看起来就是"回弹执行一半突然定住变灰"；
 * - 底色/文字色走 animateColorAsState 过渡，回弹完成的同时平滑褪回灰色。
 */
@Composable
private fun TodayCapsule(enabled: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        targetValue = if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer,
        animationSpec = tween(durationMillis = 200),
        label = "todayCapsuleBackground"
    )
    val textColor by animateColorAsState(
        targetValue = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "todayCapsuleTextColor"
    )
    BounceIconButton(onClick = { if (enabled) onClick() }) {
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("今天", ja = "今日", en = "Today", hk = "今天"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        }
    }
}

/** 星期标签：中文「周一」式，日英取系统短名（Mon / 月）。 */
private fun weekdayLabel(day: java.time.DayOfWeek): String = when (AppLanguage.resolved) {
    AppLang.JA -> day.getDisplayName(java.time.format.TextStyle.SHORT, Locale.JAPANESE)
    AppLang.EN -> day.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)
    else -> day.getDisplayName(java.time.format.TextStyle.SHORT, Locale.CHINA).replace("星期", "周")
}

/** 日历表头：中文单字，日英单字母。 */
private fun weekdayHeaders(): List<String> = when (AppLanguage.resolved) {
    AppLang.JA -> listOf("日", "月", "火", "水", "木", "金", "土")
    AppLang.EN -> listOf("S", "M", "T", "W", "T", "F", "S")
    else -> listOf("日", "一", "二", "三", "四", "五", "六")
}
