package com.sennagiapp.mgaide.ui.home

import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TileMode
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import top.yukonga.miuix.kmp.utils.MiuixIndication
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.Indication
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MiscellaneousServices
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.*
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerScrubbing
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole
import com.sennagiapp.mgaide.ui.components.playback.recordPlayerSheetLayer
import com.sennagiapp.mgaide.ui.components.playback.reportFullPlayerSheetGeometry
import com.sennagiapp.mgaide.ui.components.playback.playerSheetPrewarmInputBlocker
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.rememberBlurState
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import top.yukonga.miuix.kmp.basic.TabRowColors
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.material3.*
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons











import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sennagiapp.mgaide.ui.mine.buildMyIdentityCardForQr
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.util.lerp
import androidx.compose.ui.util.fastRoundToInt
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.milliseconds
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.imageLoader
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.palette.graphics.Palette
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.FMSeason
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.repository.BiliLiveRepository
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.utils.openBiliLiveRoom
import com.sennagiapp.mgaide.ui.mine.MineScreen
import com.sennagiapp.mgaide.ui.home.HandheldLyricsScreen
import com.sennagiapp.mgaide.ui.home.PlayerOverlayScreen
import com.sennagiapp.mgaide.ui.tools.ResourceScreen
import com.sennagiapp.mgaide.ui.settings.rememberHideToolsPageState
import com.sennagiapp.mgaide.ui.settings.rememberYhFmEnabledState
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.data.sync.NearbyCardTransport
import com.sennagiapp.mgaide.update.awaitDownloadedApkUri
import com.sennagiapp.mgaide.update.launchApkInstaller
import java.util.concurrent.TimeUnit
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import top.yukonga.miuix.kmp.basic.Checkbox
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.graphics.lerp
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarAnimatedTitle
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.MgBottomBar
import com.sennagiapp.mgaide.ui.components.MgBottomBarItem
import com.sennagiapp.mgaide.ui.components.MiniPlayer
import android.os.Build
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberScreenBackdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.theme.AppStyle
import com.sennagiapp.mgaide.ui.theme.rememberAppStyle
import com.sennagiapp.mgaide.ui.theme.isBlurSupported
import com.kyant.backdrop.Backdrop
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import okhttp3.OkHttpClient
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.AnimatedVisibilityScope
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.ui.search.MineSearchEntry
import com.sennagiapp.mgaide.ui.search.ToolSearchEntry
import com.sennagiapp.mgaide.ui.search.UnifiedSearchResultsContent
import com.sennagiapp.mgaide.ui.search.searchMineEntries
import com.sennagiapp.mgaide.ui.search.searchToolEntries
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.components.rememberBlurBackdrop
import com.sennagiapp.mgaide.ui.components.BlurredBar
import com.sennagiapp.mgaide.ui.data.changelogData
import com.sennagiapp.mgaide.ui.data.ChangelogEntry
import com.kyant.shapes.RoundedRectangle
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import android.graphics.Canvas
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.nav.core.NavController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import androidx.compose.ui.unit.lerp


import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 左栏设置按钮点击逻辑：
 * - 右侧已在设置首页：不响应（重复 push 同一路由会导致闪退）
 * - 在设置的二级页面：弹回设置首页
 * - 其它页面：推入设置页
 */
internal fun handleRailSettingsClick(navController: NavController?) {
    val stack = navController?.backStack ?: return
    when {
        stack.lastOrNull() is Route.Settings -> Unit
        stack.any { it is Route.Settings } -> navController.popUntil { it is Route.Settings }
        else -> navController.push(Route.Settings)
    }
}

/**
 * 大屏侧栏：1:1 照搬 Mishka 的 [GlassNavigationRail]。
 *
 * 参照 `参考项目/Mishka-main/.../ui/navigation/AppNavigation.kt`：
 *
 * ```kotlin
 * GlassNavigationRail(
 *     items = glassItems,
 *     selectedIndex = ...,
 *     onSelect = { index -> ... },
 *     backdrop = sidebarBackdrop,
 *     state = railState,
 * )
 * ```
 *
 * 关键点（2026-11-25 按 Mishka 契约逐条对齐）：
 *  - 用 **`GlassNavigationRail`**（miuix-glass 模块），不是 `basic.NavigationRail`。
 *  - state 用 **`rememberGlassNavigationRailState(initialExpanded)`**；
 *    一切跟着 `state.progress` 走（让位宽度、顶栏淡出），不要再自己开动画。
 *  - **折叠态不是「窄图标条」**：0.9.5-beta03 里是左上角一颗浮动药丸
 *    （高 `GlassNavigationRailDefaults.CollapsedHeight`、顶距 `CollapsedTop`），
 *    展开态才是一整条 12dp 边距 + 250dp 宽的玻璃面板。
 *  - 调用点**不要传** align/fillMaxHeight/background：位置由组件按 Margin 自己定，
 *    背景必须交给玻璃材质（外面套实色 Box 会把玻璃糊成一块板）。
 *  - `backdrop` 必须给真实采样源（壳上 `layerBackdrop` 录的那块），否则玻璃没内容可采。
 *
 * 因此本函数不再有设置入口按钮（Mishka 的设置是侧栏里的一项 tab，
 * MGAide 的设置仍是独立路由，改由调用方在别处提供入口）。
 */
@Composable
fun SideNavigationRail(
    railState: GlassNavigationRailState,
    visibleTabs: List<Int> = listOf(0, 1, 3, 2),
    selectedTabIndex: Int,
    onTabClick: (Int) -> Unit,
    backdrop: LayerBackdrop? = null,
    customTabs: List<RailTabSpec>? = null,
    /** 非 null 时直接用它当选中下标（-1 = 无选中）。二级页传 -1，与 Mishka 一致。 */
    selectedIndexOverride: Int? = null,
    /** 设置入口（展开态页头、收起按钮右侧；样式与收起按钮一致）。null = 不显示。 */
    onSettingsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glassItems = if (customTabs != null) {
        customTabs.map { spec ->
            GlassNavigationItem(
                icon = spec.icon,
                label = spec.label,
                contentDescription = spec.label
            )
        }
    } else {
        visibleTabs.map { tab ->
            val (icon, label) = when (tab) {
                0 -> AppIcons.MusicSolid to tr("音频", ja = "音楽", en = "Audio", hk = "音頻")
                1 -> MgaideIcons.All to tr("工具", ja = "ツール", en = "Tools", hk = "工具")
                2 -> MgaideIcons.ContactsCircle to tr("我的", ja = "マイ", en = "Mine", hk = "我嘅")
                3 -> MgaideIcons.GlobalVpn to tr("动态", ja = "動態", en = "Dynamic", hk = "動態")
                else -> MgaideIcons.ContactsCircle to tr("我的", ja = "マイ", en = "Mine", hk = "我嘅")
            }
            GlassNavigationItem(
                icon = icon,
                label = label,
                contentDescription = label
            )
        }
    }

    // 2026-11-25 用户口径：
    //  ①「左侧栏的按压反馈你没有用 miuix 的按压反馈」→ 整条栏包一层 MiuixIndicationProvider。
    //     miuix 的 `NavigationRailRow` 点按用的是 `LocalIndication.current`（组件本身不带
    //     MiuixIndication），外面不 provide 就吃到 Compose 默认那个灰色方块 overlay ——
    //     与全 App 其它 miuix 控件手感不一致。
    //  ②「左侧栏不需要做系统导航栏避让，去掉」→ 组件内部是
    //     `windowInsetsPadding(systemBars ∪ captionBar ∪ displayCutout)`，公开参数里没有
    //     「只去掉其中一份」的开关；但 `windowInsetsPadding` 会扣掉祖先已消费的那部分，
    //     所以在这一层先 `consumeWindowInsets(navigationBars)` 即可。状态栏那一份保留
    //     （折叠药丸的 collapsedTop 只有几 dp，去掉会压进状态栏）。
    //  ③「它明明就是在如图圈住的这个地方，怎么就做在列表里了」→ 设置入口就在**页头那一行**、
    //     收起按钮的右侧，不是列表里的一行。上一版把它塞进 `secondaryItems`（分隔线下面那行）
    //     是错的方向，已回退。
    //     玻璃栏没有给页头留内容槽，只能按它自己的几何叠一个 —— 但样式必须与旁边的收起按钮
    //     **完全一致**：收起按钮展开态用的是
    //     `GlassIconButton(inheritTopBarMaterial = false, surfaceAlpha = 0f, shadow = null)`，
    //     即"没有底、没有阴影的裸图标"，不是 8.6.383 那个带玻璃胶囊的按钮。
    val primarySelectedIndex = selectedIndexOverride ?: if (customTabs != null) {
        customTabs.indexOfFirst { it.selected }
    } else {
        visibleTabs.indexOf(selectedTabIndex)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(WindowInsets.navigationBars)
    ) {
        MiuixIndicationProvider {
            GlassNavigationRail(
                items = glassItems,
                selectedIndex = primarySelectedIndex,
                onSelect = { index ->
                    if (customTabs != null) {
                        onTabClick(index)
                    } else {
                        visibleTabs.getOrNull(index)?.let(onTabClick)
                    }
                },
                // 2026-11-25 按 Mishka 契约：backdrop 必须给，否则玻璃没有可采样内容、
                // 只能退化成实色板（这正是横屏那份左栏「像块灰板」的原因）。
                // 2026-12-13 反过来利用这一点：高级材质关闭时**故意不给** backdrop，
                // 让它退化成实色板 —— 这正是关闭态要的形态（用户「大屏时的可折叠
                // 左侧栏还是模糊材质的」）。
                backdrop = backdrop.takeIf { LocalAdvancedMaterialEnabled.current },
                state = railState,
            )
        }
        if (onSettingsClick != null) {
            // 与栏内同一套 insets，页头那个坐标才对得上（navigationBars 已在上面消费掉）。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(railComponentInsets())
            ) {
                // 只在"已经开始展开"之后组合：静止收起时不能留一块看不见的热区
                //（玻璃栏收起是顶部的药丸，那块位置正是药丸的第一个文字槽）。
                // derivedStateOf 只在布尔跨阈值时通知，morph 每帧的 progress 不会引起重组。
                val settingsVisible by remember(railState) {
                    derivedStateOf { railState.progress > 0f }
                }
                if (settingsVisible) {
                    RailHeaderSettingsButton(
                        railState = railState,
                        onClick = onSettingsClick,
                    )
                }
            }
        }
    }
}

/**
 * 复刻 `GlassNavigationRail` 内部那份 `combinedInsets`（`systemBars ∪ captionBar ∪ displayCutout`），
 * 只是为了让叠在页头上的按钮落在与栏内完全相同的坐标系里。
 */
@Composable
private fun railComponentInsets(): WindowInsets = WindowInsets.systemBars
    .union(WindowInsets.captionBar)
    .union(WindowInsets.displayCutout)

// 下面几个数字对应 参考项目/MIUIX 里 GlassNavigationRail.kt 的**私有**常量
// （组件没把页头几何公开出来，只能照抄数值并在此注明出处）：
/** `RailToggleBoxSize = GlassTopAppBarDefaults.ButtonSize`（44dp） */
private val RailHeaderButtonSize: Dp = GlassTopAppBarDefaults.ButtonSize

/** `RailItemHorizontalMargin`：面板内左右留白 */
private val RailHeaderSideMargin = 12.dp

/** `RailExpandedToggleTop`：展开态页头按钮相对**面板**的顶边 */
private val RailExpandedToggleTop = 12.dp

/** 收起态：药丸里第一个文字槽的位置（`ContentPaddingHorizontal + RailLeadingActionWidth`） */
private val RailHeaderCollapsedStart = GlassNavigationBarDefaults.ContentPaddingHorizontal +
    RailHeaderButtonSize + 4.dp

/**
 * 设置齿轮的方框 = 28dp，与左栏列表行图标**同尺寸**（`RailSideIconSize = RailIconSize + 4dp`）。
 *
 * 2026-11-25 用户反馈「这次对了，就是似乎有点小，整个左侧栏所有图标就这个设置最小了」。
 * 上一版给的是 24dp（照抄折叠按钮 `RailIconSize`），但两套图标的"墨迹占比"不一样：
 *  · 折叠按钮是 GlassNavigationRail 内部手写的 stroke 图标，24x24 viewport 里
 *    图形占了 2…22，墨迹比 ≈ **0.83**，画在 24dp 方框里实体约 20dp；
 *  · `MgaideIcons.SettingsOutline` 是填充图标，1333.4 的 viewport 里图形只占
 *    100.4…1042.4，墨迹比 ≈ **0.706**，画在 24dp 方框里实体只有 17dp —— 于是显得最小。
 * 按"实体等大"反推：20 / 0.706 ≈ 28.3dp。取 28dp 既消除缩小感，又正好与列表行图标
 * `RailSideIconSize`（28dp 方框）一致，全栏图标口径统一。
 */
private val RailHeaderIconSize: Dp = 28.dp

/**
 * 展开态页头右侧的设置入口。
 *
 * 2026-11-25 用户口径「你这个设置按钮要对齐左侧的折叠按钮啊」→ 我上一版理解成横向贴过去，
 * 用户随后纠正「你怎么往左挪了，我说的高度不一样而已，位置改回去调高度」：
 * **横向位置保持贴面板右缘**（`Margin + ExpandedWidth − RailItemHorizontalMargin − ButtonSize`
 * = 206dp），要修的是**纵向**。
 *
 * 纵向差 4dp 的成因（可对照源码）：
 *  · 折叠按钮的绝对 y = 面板自身偏移 `expandedTop` + 面板内 `RailExpandedToggleTop`
 *    = `CollapsedTop`(4dp) + 12dp = **16dp**；
 *  · 组件里 `expandedTop = GlassNavigationRailDefaults.CollapsedTop`
 *    = (TopAppBarDefaults.CollapsedHeight 52 − CollapsedHeight 44) / 2 = 4dp，
 *    即整个面板是**向下偏 4dp** 的，我上一版只加了 12dp、漏了这 4dp，
 *    于是设置按钮比折叠按钮高 4dp（正是用户说的「高度不一样」）。
 *  两者都是 44dp 方框、24dp 图标，图标中心因此都落在 38dp 这一条水平线上。
 *
 * 收起态起步于药丸第一个文字槽，随 `railState.progress` 微移并淡到 0；
 * 位移在**布局阶段**读 progress、透明度在**绘制阶段**读，morph 期间不重组。
 *
 * 样式照搬 [RailToggle] 的展开态：`GlassIconButton(surfaceAlpha = 0f, shadow = null,
 * inheritTopBarMaterial = false)` —— 与旁边那个折叠按钮同一套"裸图标"。
 */
@Composable
private fun RailHeaderSettingsButton(
    railState: GlassNavigationRailState,
    onClick: () -> Unit,
) {
    val buttonSize = RailHeaderButtonSize
    val expandedX = GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth -
        RailHeaderSideMargin - buttonSize
    // 面板整体下沉 CollapsedTop，再叠加面板内的 RailExpandedToggleTop，才与折叠按钮同高
    val expandedY = GlassNavigationRailDefaults.CollapsedTop + RailExpandedToggleTop
    Box(
        modifier = Modifier
            .offset {
                val p = railState.progress
                IntOffset(
                    lerp(RailHeaderCollapsedStart, expandedX, p).roundToPx(),
                    lerp(0.dp, expandedY, p).roundToPx(),
                )
            }
            .graphicsLayer { alpha = railState.progress }
    ) {
        GlassIconButton(
            onClick = onClick,
            inheritTopBarMaterial = false,
            size = buttonSize,
            surfaceAlpha = 0f,
            shadow = null,
        ) {
            Icon(
                imageVector = MgaideIcons.SettingsOutline,
                contentDescription = tr("设置", ja = "設定", en = "Settings", hk = "設定"),
                modifier = Modifier.size(RailHeaderIconSize),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * 已移除：横屏子页面用的「第二份左栏」[LandscapeSubPageRail]。
 *
 * 2026-11-25 用户要求「按 Mishka 的契约改」：Mishka 全 App 只有**一份**
 * `GlassNavigationRail`，挂在壳上（`NavDisplay` 同级、绘制在其之上），
 * 二级页期间只把 `selectedIndex` 传 -1，不另建实例。
 * 这里那份的额外问题：传 `backdrop = null` 又在外面套 `.background(surface)`，
 * 与竖屏那份（真玻璃）材质不一致，且它画在 `NavDisplay` **之下**、靠内容让位躲开，
 * 让位宽度还差了 22dp —— 三件事叠起来就是「左栏和右侧布局相性不好」。
 */

/**
 * 侧栏在展开态占用的整块宽度 = `GlassNavigationRailDefaults.Margin + ExpandedWidth`。
 *
 * 2026-11-25 用户要求「按 Mishka 的契约把左栏改对」：
 * 这个数字必须来自 **glass** 那套 defaults（12dp + 250dp = 262dp）。
 * 以前取的是 `NavigationRailDefaults.ExpandedWidth`（basic 的 240dp），
 * 而实际画在屏幕上的是玻璃栏 —— 内容让位比栏窄 22dp，栏右侧那一条永远被页面盖住，
 * 就是「左栏和右侧布局相性不好」最直接的那一处错位。
 *
 * 让位时要乘以 `railState.progress`（组件自己的 morph 连续值），不要再另开动画。
 */
internal val RailFootprintWidth: Dp
    @Composable get() = GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth

/**
 * 内容让位：把内容按 [inset] 从左侧推入，**但自身仍是全宽**。
 *
 * 照 Mishka 的 `sidebarStartInset()`（`参考项目/Mishka-main/.../ui/util/WindowSize.kt:42`）：
 * 子项按 `constraints.offset(horizontal = -insetPx)` 测量（可用宽减掉 inset），
 * 再 `placeRelative(insetPx, 0)` 落位，返回宽度 = 子宽 + inset。
 *
 * 与 `Modifier.padding(start = ...)` 的区别：
 * ① **只测量一次**。padding 会改变子节点的可用宽度 → 内容逐层重排（LazyColumn 的
 *    行宽、折行、图片尺寸全部重算）；这里子节点拿到的宽度本来就含 inset 的削减，
 *    落位只是平移，内容沿 X 轴刚性滑动。
 * ② 节点自身仍铺满，背景 / 采样背板不被切掉左边一条。
 *
 * [inset] 是 lambda，在**测量阶段**调用；因此它内部只能读**已经存好的值**，
 * 不能在里面读 CompositionLocal（读会触发重组，measure 作用域不是 @Composable）。
 * 调用方在组合期把 `LocalRailContentInset.current` 取成局部变量再传进来。
 */
@Composable
fun Modifier.railLayoutInset(inset: () -> Dp): Modifier = layout { measurable, constraints ->
    // 宽松约束下 maxWidth 是无穷大，不能拿来 clamp —— 只有有界时才收敛。
    val maxWidth = constraints.maxWidth
    val insetPx = inset().roundToPx().let {
        if (maxWidth == androidx.compose.ui.unit.Constraints.Infinity) it.coerceAtLeast(0)
        else it.coerceIn(0, maxWidth)
    }
    val placeable = measurable.measure(constraints.offset(horizontal = -insetPx))
    layout(placeable.width + insetPx, placeable.height) {
        placeable.placeRelative(insetPx, 0)
    }
}

/**
 * 侧栏内容避让量（Mishka 的 `LocalTopBarStartInset` 同一契约）。
 *
 * 2026-11-25 用户「换成整体架构，不要左右分的」：
 *
 * 【旧架构：左右分】NavDisplay 自己被 railStartInset 收窄成「右侧一栏」，
 *   于是页面背景、采样背板、转场动画全部只发生在右半边 ——
 *   用户看到的就是「顶栏模糊到不了左侧栏」「进厦门页的过渡动画只有右侧有」。
 *
 * 【新架构：整体】NavDisplay 铺满整屏（转场、背景、背板都是整屏的），
 *   左栏作为兄弟节点浮在它上面；页面**内容**通过本 CompositionLocal 拿到
 *   连续避让量，自己让开侧栏。这样侧栏底部的背景来自页面本身，模糊也铺得过去。
 */
val LocalRailContentInset = androidx.compose.runtime.compositionLocalOf { 0.dp }

/**
 * mini 播放器**进入二级页后**下沿距屏幕底边的距离（由 HomeScreen 写入）。
 *
 * 2026-12-13 用户「这下又太高了，你参考的是首页的，我说的是进入音乐库详情页下降了的
 * mini 播放器」：编辑底栏要与那条「下降后的 mini」底边重合。
 *
 * ⚠️ 这是「屏幕底边」起算的距离，**已经包含导航条**，调用方不要再加
 * `navigationBarsPadding()` —— 8.6.755 就是加了，等于把导航条算了两遍，反而更高。
 *
 * 值由 HomeScreen 用 mini 下沉终点的同一公式给出（见 `miniPlayerMorphTargetPx`），
 * 两边永远同源。
 */
val LocalMiniPlayerBottomOffset = androidx.compose.runtime.compositionLocalOf { 9.dp }

/**
 * 由 HomeScreen 实测写入的 `LocalMiniPlayerBottomOffset` 真值（与 HomeScreen 里的
 * `miniPlayerRestingBottom` 同一份数据）。
 *
 * 为什么需要它：HomeScreen 是 NavDisplay 里的一个路由（Route.Home），它的
 * `CompositionLocalProvider` 只覆盖自己那棵子树 —— 歌单 / 收藏 / 分类这些「首页内嵌
 * 整页浮层」能读到真实值，而雷达页、我的下载页这些独立路由是它的兄弟节点，读到的永远是
 * 默认 9dp（2026-12-19 用户「雷达页的长按进入编辑态的编辑底栏高度不对，参考歌单页的
 * 改一下」——底栏比歌单页低一截）。由 NavHost 读这份状态并统一 provide 给所有路由。
 */
val homeMiniPlayerRestingBottom = androidx.compose.runtime.mutableStateOf(9.dp)

/**
 * 首页内嵌的**整页浮层**是否正在展示 —— 展示期间主壳要把左侧栏整块收起（盖上）。
 *
 * 2026-11-26 用户「横屏进入专辑速听详情页时，要把左侧栏页盖上。你现在只是把画面延伸了过去，
 * 但没有把它盖上，导致我进入专辑速听页，内容却被左侧栏盖起来了。不过mini播放器不需要盖，
 * 这个保持不变就行」：
 *
 * 专辑速听详情 / 收藏详情 / 听歌记录 / 搜索结果详情这些页是**首页内嵌**的整页浮层
 * （不是 NavDisplay 的路由），而左栏在 NavGraph 里是**它的兄弟节点、且画在它上面** ——
 * 所以这类页面自己铺满整屏也没用，只会「延伸到左栏底下」再被左栏压住。
 * 要真正盖上，只能是主壳那一层把左栏收起：本状态由 HomeScreen 写、NavGraph 读
 * （CompositionLocal 只能向下传，反向必须走这种共享可变状态）。
 *
 * mini 播放器不受影响：它在 HomeScreen 内部、且 zIndex 高于这类浮层，照旧显示。
 */
val homeOverlayCoversRail = androidx.compose.runtime.mutableStateOf(false)

/**
 * 首页内嵌的整页详情浮层**保留左栏**（不收起）时写 true —— 目前是专辑速听详情 / 我的收藏。
 *
 * NavGraph 用它决定页面内容是否要给左栏让位：这类浮层自己铺满整屏、左栏压在它左侧，
 * 内容必须让开那一块，否则会被左栏盖住（2026-11-27 用户口径：这两个页面保持左栏在左侧覆盖显示）。
 * 与 [homeOverlayCoversRail] 互斥：那个是「收起左栏」，这个是「留着左栏，请让位」。
 */
val homeOverlayKeepsRail = androidx.compose.runtime.mutableStateOf(false)

/**
 * 本页是否「左侧栏在位」——顶栏紧凑标题的显隐要跟随侧栏展开/折叠的页面才为 true。
 *
 * 2026-12-05 用户口径「大屏的折叠标题全部折叠到顶部；可折叠左侧栏上到顶部后，
 * 折叠的标题不用显示，用户把它点回左侧栏时标题才重新出现」：
 * 只有首页与保留左栏的详情浮层（[homeOverlayKeepsRail] 那批）左侧栏真实在位，
 * 这类页面的标题 alpha 才跟随 `LocalRailContentInset`（rail 展开度）连续淡入淡出；
 * 工具页子页面（左栏收起让位）与手机形态恒为 false，标题照常显示。
 * 由 NavGraph 在组合 [LocalRailContentInset] 的同一处写入，两边口径不会漂移。
 */
val LocalRailTitleFollow = androidx.compose.runtime.compositionLocalOf { false }

/**
 * 把内容右侧让位交给页面自己处理 —— 本 Modifier 现在**不再收窄画布**。
 *
 * 旧实现用 `constraints.offset(horizontal = -insetPx)` 减掉测量宽度，
 * 这会把整棵页面子树压进右半边（转场动画、页面背景、采样层一起被切）。
 * 现在只保留 0 位移的原样测量：让位由 [LocalRailContentInset] 交给页面内部做。
 *
 * 保留这个函数是为了不动 NavGraph 的调用点，语义已改为「整体架构」。
 */
@Composable
fun Modifier.railStartInset(inset: () -> Dp): Modifier = layout { measurable, constraints ->
    // 画布始终整屏：不再 offset 掉 insetPx，也不再右推。
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}

/**
 * 播放界面（NavGraph 层浮层）。
 *
 * 与旧实现的关键区别：**不再用 offsetY 平移整棵子树**。平移会让播放界面在过渡全程以
 * 「偏离顶部的半屏高度」重新布局，文字折行、控件挤压；现在整块按全屏尺寸录制成离屏图层，
 * 由 [PlayerSheetCompositor] 用 scale 变换缩放合成 —— 任何 progress 下比例都自洽。
 *
 * 本函数因此只负责三件事：
 *   ① 在「预挂载窗口」内让播放界面留在组合树里（它的画面被录进离屏图层）；
 *   ② 静止在两端时原地绘制（drawInPlace），过渡中让位给合成器；
 *   ③ 压暗层与下拉关闭手势。
 */
@Composable
internal fun FullScreenPlayerOverlay(
    state: PlayerSheetTransitionState,
    viewModel: com.sennagiapp.mgaide.viewmodel.MusicViewModel,
    onOpenMusicActionSheet: () -> Unit = {},
) {
    // 预挂载窗口：目标打开、或过渡尚未归零、或**手指按下预热中**时保持挂载；归零即卸载。
    // 播放界面里有歌词滚动/视频/定时器，常驻代价高（这点与 Melox 的常驻 host 不同），
    // 而卸载点正好落在过渡结束之后，所以视觉上没有缺口。
    // 预热（prewarmed）：手指按下迷你播放器、尚未松手时就提前组合+布局+首录图层，
    // 把这份开销挪出动画第一帧 —— 消除"展开有概率卡一下"。
    // isDragging：上滑刚过 slop 的那一帧 progress 可能还 ≤ STILL_LOW，而此时预热已被
    // 消费事件撤销 —— 旧判据会当场把宿主卸载，下面的 onDispose cancelDrag() 把拖拽状态
    // 清空，手指却还在拖：进度被无主拖走、松手 endDrag 被忽略，过渡就冻在半途
    //（2026-11-17 用户反馈"上滑像断触一样回去、中途撒手滞留半途"）。
    // 手指在拖就必须保持挂载。
    // derivedStateOf 收口：progress 每帧在变，这里只关心布尔翻转。
    val mounted by remember(state) {
        androidx.compose.runtime.derivedStateOf {
            state.fullMounted || state.prewarmed || state.isDragging
        }
    }
    if (!mounted) return

    // 宿主若在拖拽途中被卸载，draggable 的 onCancelPointerInput 只重置检测状态、不回调
    // onDragStopped ⇒ isDragging 残留、progress 悬在未落定窗口，收起后 mini 会变透明壳。
    DisposableEffect(state) {
        onDispose { state.cancelDrag() }
    }

    // 左右翻页（播放界面 ↔ 歌词界面）只在静止铺满时可用，同样用 derivedStateOf 收口，
    // 否则整页会跟着过渡每帧重组。
    val pagerScrollEnabled by remember(state) {
        androidx.compose.runtime.derivedStateOf {
            state.progress >= PlayerSheetTransitionState.STILL_HIGH
        }
    }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 背景与内容各录一层 —— 两者在过渡中的进场节奏不同（背景 0→0.2 先铺满、
    // 内容 0.1→0.6 后淡入），合到一层就没法分别控制。
    // 图层对象由 recordPlayerSheetLayer 按角色自动登记到过渡状态，这里只负责卸载时摘掉它们。
    val sheetBackgroundLayer = rememberGraphicsLayer()
    val sheetContentLayer = rememberGraphicsLayer()
    DisposableEffect(sheetBackgroundLayer, sheetContentLayer) {
        onDispose {
            if (state.fullBackgroundLayer === sheetBackgroundLayer) state.fullBackgroundLayer = null
            if (state.fullContentLayer === sheetContentLayer) state.fullContentLayer = null
        }
    }

    // 压暗下层：与子页面转场同一套（深色 scrim 0xFF2C2C2C / 浅色 Black，上限 0.5）。
    // 在绘制阶段读 progress，只重绘不重组；progress 归零时 alpha 为 0，等于不存在。
    // ⚠️ 「编辑样式」的整屏淡入淡出**不用**这层压暗：屏幕本身在渐变，再叠一层 scrim
    // 就是用户吐槽的"点了先全局压暗"（淡入淡出要的是从设置页直接渐变过去）。
    // 2026-12-09：改读实时系统深浅 —— isSystemInDarkTheme() 在本工程自理 uiMode 的
    // Activity 上不刷新，夜间模式要重启才变（详见 rememberSystemDarkTheme）。
    val scrimColor =
        if (com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme()) Color(0xFF2C2C2C) else Color.Black
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(3.9f)
            .drawBehind {
                if (state.fadeTransition) return@drawBehind
                val p = state.progress
                if (p > 0f) drawRect(scrimColor, alpha = (p * 0.5f).coerceIn(0f, 0.5f))
            }
    )

    val useHandheldLyrics =
        configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            configuration.screenWidthDp < 600

    // 进度条拖动中的标记（见 LocalPlayerScrubbing）：本层创建、进度条写入、pager 与下拉关闭读取。
    // 拖动期间下拉关闭必须失效 —— 用户口径："拖动进度条的时候不要触发收起播放界面动作"。
    val scrubbing = remember { mutableStateOf(false) }
    // draggable 的 enabled=!scrubbing 在置 true 那一刻会被 Compose 重置手势节点，
    // 但只走 onCancelPointerInput、不会回调 onDragStopped；正在下拉的手势必须在这里补收尾，
    // 否则 isDragging 会一直挂着，progress 永远落不到 0。
    LaunchedEffect(scrubbing.value) {
        if (scrubbing.value) state.cancelDrag()
    }
    // item 4（2026-12-04 用户「编辑页的三个弹窗随便一个被展开时，在弹窗上方空白处下滑会
    // 触发下拉关闭播放界面的手势，请屏蔽掉」）：与 scrubbing 完全同款的处理 ——
    // enabled 翻转会重置手势节点但不回调 onDragStopped，正在下拉的要在这里补收尾。
    LaunchedEffect(state.editPanelOpen) {
        if (state.editPanelOpen) state.cancelDrag()
    }
    // 2026-12-12 用户「长按进入播放界面编辑页时，能够直接下滑关闭播放界面，这个逻辑是错的，
    // 编辑页不许下滑」：编辑页本身（不是它里面的三个弹窗）也一律禁止下拉关闭。
    // 判据用 editModeActive 而不是 editPanelOpen —— 后者只覆盖弹窗展开的那一段。
    LaunchedEffect(state.editModeActive) {
        if (state.editModeActive) state.cancelDrag()
    }

    // ── 长按锁定（2026-11-11 用户口径："长按播放界面过程中请锁定事件，
    //    不要触发下拉关闭播放界面的手势"）──
    //
    // draggable 的 slop 判定不看按住了多久：长按歌名/歌手复制、长按收藏呼出冷藏、长按歌词
    // 进编辑态之后，手指只要稍微一移动就越过 slop 开始下拉，把播放界面整个拽下去。
    // 这里在 Initial 阶段只记按下时刻（不消费任何事件，点击/横滑不受影响），
    // 拖拽起点若距按下已超过系统长按时长，就认定这次是"长按后拖"，整段手势不接管。
    val longPressDownUptime = remember { mutableStateOf(0L) }
    val longPressTimeoutMs = remember {
        android.view.ViewConfiguration.getLongPressTimeout().toLong()
    }
    fun longPressHeld(): Boolean {
        val down = longPressDownUptime.value
        return down > 0L && android.os.SystemClock.uptimeMillis() - down >= longPressTimeoutMs
    }
    // 本次拖拽是否被长按锁定。**只在拖拽开始那一刻判一次**，之后整段手势都用它：
    // 2026-11-11 用户反馈「从播放界面下拉会卡在某个阈值不让继续、松手又弹回全屏，只有
    // 短暂下拉才能收起」—— 根因就是这里原先把 longPressHeld() 写在每帧的 drag 回调里。
    // 它的口径是"按下至今已超过系统长按时长"，慢慢下拉必然满足，于是从按下 500ms 起
    // 位移全被忽略：progress 卡住、松手走 cancelDrag 弹回；快速下拉在 500ms 内完成所以正常。
    val dragLockedByLongPress = remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalPlayerScrubbing provides scrubbing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(4f)
                // bounds 必须在**位移之前**上报：合成器要的是"铺满整屏时这个页面在哪"，
                // 与宿主当前是否被移出屏幕无关。放在 graphicsLayer 之后会带上 translation，
                // 收起态报出屏幕外的坐标 —— 下次展开容器的目标矩形就错了。
                .reportFullPlayerSheetGeometry(state)
                // ── 手势层自己也要会"让开" ──
                //
                // 2026-12-09 用户「现在 mini 播放器展开到播放界面，再收起来就点不了屏幕
                // 任何东西了，系统返回只能直接退出」：8.6.697 把画面位移挪到内层之后，
                // 这一层（fillMaxSize + zIndex 4 + pointerInput 观察长按）就**永远留在原位**了。
                // 它是命中测试里最上面的那个带 pointerInput 的节点 —— 桌面收起后仍然铺满全屏，
                // 首页的每一次点击都被它截胡，整个屏幕因此点不动。
                //
                // 原来的做法（Node 整体移出屏幕 → 命中测试跳过它）没变，只是判据换成
                // [PlayerSheetTransitionState.sheetGestureEngaged]：
                //   · 收起静止 → false → 移出屏幕，事件落回首页；
                //   · 过渡期 / 拖拽 / 预热 / 两端交接窗口 → true → 留在原位接住竖滑。
                // 这正是 8.6.697 想让手势层做到的：**只在有人拖的时候存在**。
                .graphicsLayer {
                    translationY = if (state.sheetGestureEngaged) 0f else size.height + 8f
                }
                // 圆角 / 透明度 / 位移**都挪到内层**了（见下方内层 Box 的 graphicsLayer）。
                //
                // 2026-12-09 用户「现在是手指上滑下滑连贯不了了，上滑展开时下滑会触发下层
                // 也就是音频页的内容滑动。不过下滑时再快速上滑就没这问题」：
                // 位移与手势原先挂在**同一个节点**上 —— 过渡期 hostDisplaced 为真，
                // 这个节点被 translationY 整体移出屏幕，`draggable` 跟着一起走了。
                // 手指重新按下时命中不到它，竖滑自然落到下层音频页。
                //（同一次手势里反向不需要重新命中，所以「下滑时再快速上滑」是好的 ——
                // 这个不对称正好说明问题在命中几何，不在拖拽阈值或速度判定。）
                //
                // 现在手势留在这一层（永不位移），画面交给内层去让开。内层内部的按钮
                // 仍然点不到，8.6.695「过渡态不要触发」不回退。
                //
                // 下拉关闭。与旧实现同为「内层先消费」：歌词/列表等可滚区域会先吃掉竖直拖拽，
                // 只有它们不消费时这里才生效。
                //
                // 进度条拖动期间整条手势开关关掉（2026-11-05 用户口径"拖动进度条的时候不要触发
                // 收起播放界面动作，现在播放界面的那个是有概率触发的"）：光靠子层 consume 不够，
                // 宿主这一层在 Initial pass 拿 down、Main pass 等 slop，斜拖/快甩时仍可能先越 slop。
                // 长按锁定：只观察按下时刻，不消费事件（见上面 longPressHeld 的说明）
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            longPressDownUptime.value = down.uptimeMillis
                        }
                    }
                }
                .draggable(
                    // item 4：编辑页三个弹窗展开期间同样禁用（弹窗上方空白处下滑不该
                    // 触发下拉关闭播放界面）
                    //
                    // sheetGestureEngaged：收起静止态整层不接管。此时这一层也已被
                    // graphicsLayer 移出屏幕（见上方），两个判据同源、一起翻。
                    //
                    // editModeActive（2026-12-12）：编辑页整页禁止下拉关闭 —— 用户在编辑
                    // 底部按钮布局时，任何下滑都不该把播放界面拽下去（含编辑页里的滚动区
                    // 之外的空白处）。编辑页里的三个弹窗另有 editPanelOpen 单独覆盖。
                    enabled = state.sheetGestureEngaged && !scrubbing.value &&
                        !state.editPanelOpen && !state.editModeActive,
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        if (!dragLockedByLongPress.value) {
                            state.beginDrag(fromMini = false)
                            state.dragBy(delta, screenHeightPx)
                        }
                    },
                    onDragStarted = {
                        // 判定只做一次（见 dragLockedByLongPress 的说明）：拖起来之后不再重判，
                        // 否则慢慢下拉会被"按住超过长按时长"判成锁定，位移从那一刻起全部丢失。
                        dragLockedByLongPress.value = longPressHeld()
                        if (!dragLockedByLongPress.value) state.beginDrag(fromMini = false)
                    },
                    onDragStopped = { velocity ->
                        val locked = dragLockedByLongPress.value
                        dragLockedByLongPress.value = false
                        // 长按后的松手不是"下拉关闭"的落定，直接撤掉（isDragging 本来也没起）
                        if (locked) state.cancelDrag()
                        else state.endDrag(velocity, screenHeightPx)
                    },
                )
                // 预热期整屏拦截（**不位移**）：宿主必须留在原位，让封面/整屏几何
                // 在这一刻第一次上报，否则 open() 冻结到的飞行终点是屏幕外的假值 ——
                // 表现是「点按展开时专辑图先往下走一截」（2026-12-09 用户反馈）。
                // 位移只交给 inputGated（真·过渡期），预热期这里吃掉事件即可。
                .playerSheetPrewarmInputBlocker(state),
        ) {
            // 内层：**画面**。圆角裁切、整体透明度、以及"让开首页"的位移都集中在这一层，
            // 与上面的手势层解耦 —— 移出屏幕的只是它，手势还在原位接得住竖滑。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                    // 「编辑样式」入口是整屏淡入淡出：整块宿主（含正在缩放的编辑卡片层）一起调透明度。
                    // 普通过渡里它是恒 1，不产生额外开销。
                    //
                    // ⚠️ 这里**刻意不按 progress 兜底调 alpha**：graphicsLayer 的 alpha 作用于
                    // 整个子树绘制，连内部 recordPlayerSheetLayer 的 record 一起包含 ——
                    // 收起态若把 alpha 置 0，补录进图层的就是一张全透明贴图，展开时画面空白。
                    // 收起态的不可见由「两路图层都不原地绘制」保证（见 playerSheetDrawsInPlace）。
                    alpha = state.overlayAlpha
                    val r = state.screenCornerRadius
                    if (r > 0f && !state.isStill && !state.editModeActive) {
                        shape = RoundedCornerShape(r)
                        clip = true
                    } else {
                        shape = RectangleShape
                        clip = false
                    }

                    // ── 收起态让触摸穿透给首页 ──
                    // 8.6.685 起播放界面宿主**首次打开后永久常驻**（见 fullMounted / hasBeenShown），
                    // 不再收起即卸载，于是这个铺满全屏、zIndex 4 的节点在收起态依然盖在首页上。
                    //
                    // 三种做法都试过、都不行：
                    //   · `alpha = 0` —— 连内部 record 一起变透明，展开时图层是空白贴图；
                    //   · `pointerInput` 消费事件 —— 那是"吃掉"，首页照样点不动；
                    //   · 空 `pointerInput` —— 节点仍在命中测试里，下层拿不到事件。
                    //
                    // 正解是**几何上让开**（Melox 同款思路）：把宿主整体平移出屏幕。
                    // 命中测试按变换后的矩形算，移出屏幕的节点自然不命中，事件落回首页；
                    // 它仍在组合树里、仍按原尺寸布局，图层录制尺寸与内容都不受影响。
                    //
                    // 用 translation 而不是 offset：后者参与布局，会改变图层录制区域坐标。
                    //
                    // ⚠️ 2026-12-09 用户「过渡态不要触发」：判据以前只认 `progress <= 0f`，
                    // 于是**收起动画跑的那 700ms 里宿主仍原地不动** —— 屏幕上看到的是缩小的
                    // 画面，可内部按钮的布局坐标从来没挪过，点哪儿都命中"暂停/播放"。
                    // 现在过渡期同样让开（见 [PlayerSheetTransitionState.inputGated]）。
                    //
                    // 之所以敢在过渡期位移：bounds 上报已经挪到 graphicsLayer **之前**，
                    // 封面几何在过渡期也被同一判据挡掉，合成器与飞行层都不受影响。
                    // 拖拽进行中不让开 —— 手指正按在页面上，位移会把这次下拉判成取消。
                    //
                    // ⚠️ 判据只有一处：[PlayerSheetTransitionState.hostDisplaced]。
                    // 以前这里和 updateFullArtworkBounds 的守卫各写各的，在「open() 刚调用、
                    // 弹簧还没起手」的那一两帧里不一致 —— 位移判成收起把宿主挪出屏幕，
                    // 守卫却认为没在过渡照单全收，屏幕外假坐标污染飞行终点，
                    // 表现就是「点按展开时专辑图先往下飞」（2026-12-09 用户两次反馈）。
                    translationY =
                        if (state.hostDisplaced) size.height + 8f else 0f
                },
        ) {
            if (useHandheldLyrics) {
                // 手写歌词页自身没有"背景 / 内容"之分，两路都挂在这一个节点上。
                // 必须挂满两路：分层判定要求三路图层都有内容，缺一路整段过渡就画不出东西。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .recordPlayerSheetLayer(
                            state = state,
                            layer = sheetBackgroundLayer,
                            role = PlayerSheetLayerRole.FULL_BACKGROUND,
                        )
                        .recordPlayerSheetLayer(
                            state = state,
                            layer = sheetContentLayer,
                            role = PlayerSheetLayerRole.FULL_CONTENT,
                        ),
                ) {
                    HandheldLyricsScreen(viewModel = viewModel)
                }
            } else {
                // 皮肤分发宿主（2026-10-24 用户口径：播放器皮肤化）：按用户选择分发到对应皮肤组件，
                // 经典皮肤 = 现 PlayerOverlayScreen。皮肤契约见 PlayerSkin 的 KDoc。
                com.sennagiapp.mgaide.ui.player.PlayerSkinHost(
                    onBack = { state.close() },
                    viewModel = viewModel,
                    onOpenMusicActionSheet = onOpenMusicActionSheet,
                    pagerScrollEnabled = pagerScrollEnabled,
                    sheetState = state,
                    sheetBackgroundLayer = sheetBackgroundLayer,
                    sheetContentLayer = sheetContentLayer,
                )
            }
            }
        }
    }
}

/**
 * 大屏左栏状态（railState）共享通道：由 NavGraph 主壳创建并提供，
 * HomeScreen（竖屏抽屉）与横屏持久左栏外壳共用同一个状态，保证收起/展开一致。
 */
val LocalRailState = androidx.compose.runtime.compositionLocalOf<GlassNavigationRailState?> { null }

/**
 * 小镇助手快捷页的 tab 选中态共享通道（平板横屏用）：
 * NavGraph 主壳创建并提供 —— 左栏点击写它、页面内容读它，一个真源。
 * 手机竖屏下左栏不存在，页面退回自己的本地状态，这个 local 不参与。
 */
val LocalTownShortcutTab =
    androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.MutableIntState?> { null }

/**
 * 「自带 tab 的页面」接管左栏时的一组 tab（图标 + 文案 + 选中态）。
 * 非空时左栏只渲染这一组，[SideNavigationRail] 的 visibleTabs / selectedTabIndex 不再参与；
 * 点击仍走同一个 onTabClick(下标)。
 */
data class RailTabSpec(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
)

/**
 * 大屏横屏判据 —— 与 NavGraph 左栏的显示条件同源。
 * 页面用它决定「tab 交给左栏、自己不显示底栏」，两边口径不一致时会出现
 * 既没左栏也没底栏（或两者都有）的空档。
 */
@Composable
fun rememberIsWideScreenLandscape(): Boolean {
    // 8.6.637：不再读 Configuration.orientation —— 自理 configChanges 的 ROM 旋转后
    // orientation 可能不刷新（与 2026-11-29 底栏、2026-12-06 弹窗侧板同一个坑），
    // 竖屏平板被误判成横屏导致左栏悬浮化失效。改读窗口实际像素：宽 ≥600dp 且宽 > 高。
    val containerSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    if (containerSize.width <= 0 || containerSize.height <= 0) return false
    return with(LocalDensity.current) {
        val w = containerSize.width.toDp()
        val h = containerSize.height.toDp()
        w >= 600.dp && w > h
    }
}

/**
 * 「该有左栏」的判据 —— 按 Mishka 的口径：**看窗口宽度，不看方向**。
 *
 * `参考项目/Mishka-main/.../ui/util/WindowSize.kt:29`：窗口宽 ≥ 600dp 就有左栏，
 * 竖屏平板同样有。以前 MGAide 只有「横屏 + 宽」才有左栏（[rememberIsWideScreenLandscape]），
 * 竖屏平板那条只能由 HomeScreen 自己再塞一份 —— 于是全 App 有三份左栏实例、
 * 材质还不一样。
 *
 * 用 `LocalWindowInfo.containerSize`（窗口像素）而不是 `screenWidthDp`：后者是
 * 「屏幕」宽高，分屏 / 小窗 / 折叠屏展开态下与窗口宽并不相等。
 */
@Composable
fun rememberIsRailWideScreen(): Boolean {
    val containerSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { containerSize.width.toDp() >= 600.dp }
}

/**
 * 「该按大屏那套排」的统一判据 —— 左栏 / 大屏内容排布 / 横屏小底栏三条路径都读它。
 *
 * 2026-11-29 用户「手机横屏小底栏没生效」。根因是判据各自为政：
 *  · 左栏用 `窗口宽 ≥ 600dp` —— 横屏必然命中 → 左栏照出；
 *  · HomeScreen 的 `isWideScreen` 用 `screenWidthDp ≥ 600` —— 横屏同样必中；
 *  · 新加的手机横屏判据第一版用 `smallestScreenWidthDp < 600` —— 折叠屏短边本来就大，没命中。
 *
 * 统一为：**窗口短边 ≥ 600dp 才算大屏**。短边取 [LocalConfiguration] 的 min(width, height)，
 * 竖屏平板（短边≥600）仍算大屏，手机横屏（短边=高度，通常 360~430）不算。
 *
 * ⚠️ 这是「组合期快照」判据，只适合决定**是否挂载**某类外壳（左栏 / 底栏）。
 * 需要在旋转后实时翻转的布局分支，请用 [rememberIsPhoneLandscapeLive]。
 */
@Composable
fun rememberIsWideUi(): Boolean {
    val configuration = LocalConfiguration.current
    val windowShortSide = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    return windowShortSide >= 600
}

/**
 * 手机横屏（实时版）：**按当前窗口实际布局尺寸**判，宽 > 高即横屏，且短边 < 600dp。
 *
 * 2026-11-29 用户「手机横屏的识别变小版底栏还是没见到效果，只看到平板那个可折叠侧栏
 * 确实消失了，但是用的还是手机竖屏那个底栏」+「播放界面都能识别手机横屏，应该不难的吧」：
 *
 * 播放界面（[com.sennagiapp.mgaide.ui.home.PlayerOverlayScreen] 960-966 行）早就踩过同一个坑，
 * 注释写得很清楚 —— `Configuration.orientation` 在 Activity 已经组合好之后旋转
 *（尤其应用内强制方向、分屏、小窗切尺寸）**不保证重发到本组合**，判定会停在打开那一刻。
 * 而本项目的 MainActivity 声明了 `configChanges="orientation|screenSize"`，自己处理旋转，
 * Activity 不重建 → 基于 Configuration 的判据更可能不刷新。
 *
 * 所以这里跟播放界面同一套：读 [androidx.compose.ui.platform.LocalWindowInfo] 的
 * `containerSize`（窗口像素，父级一重排就变），换算成 dp 后比宽高。
 * 旋转、分屏、小窗、折叠展开全部覆盖，不依赖一次性快照。
 */
@Composable
fun rememberIsPhoneLandscapeLive(): Boolean {
    val containerSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    if (containerSize.width <= 0 || containerSize.height <= 0) return false
    return with(LocalDensity.current) {
        val w = containerSize.width.toDp()
        val h = containerSize.height.toDp()
        w > h && minOf(w, h) < 600.dp
    }
}

/**
 * 手机横屏（兼容旧调用点）：等价于 [rememberIsPhoneLandscapeLive]。
 *
 * 保留这个名字是因为 NavGraph / HomeScreen 已经引用它；实现统一走实时版，
 * 避免再出现「左栏消失了但底栏没换」这种半生效状态。
 */
@Composable
fun rememberIsPhoneLandscape(): Boolean = rememberIsPhoneLandscapeLive()

/**
 * 侧栏/底栏 tab 点击刻度（2026-11-10 用户反馈「在我的页进入的子页面无法单击侧栏
 * 快速退出」）：每点一次 +1，HomeScreen 的 LaunchedEffect 消费它强退一镜到底子页
 * （收藏/听歌记录/专辑/搜索详情/我的小部件二级页）。光靠 selectedBottomTabIndex 兜不住：
 * ①切回音频页（tab 0）旧判据 `!= 0` 直接漏掉；②同 tab 重点 StateFlow 同值不发射、
 * effect 键不变不重启。点击刻度让 effect 在**每次 tab 点击**都重启，任意目标 tab
 * 无条件强退，不再有判据缺口。
 */
val homeTabClickTick: androidx.compose.runtime.MutableIntState =
    androidx.compose.runtime.mutableIntStateOf(0)

/**
 * 正在被一镜到底「抽走」的那张原位卡片。
 *
 * 2026-11-11 用户口径：「课程表打开后原位看到没有卡片残留」，但我们展开专辑详情/搜索结果
 * 详情后，浮层之下那张原卡还在原地 —— 形变中或返回手势里缩小页面时就会露出来。
 *
 * HomeScreen 按当前打开目标写这个值，卡片自己按它做 alpha 0 原位占位（仍参与测量，
 * 列表/网格布局不会跳）。null = 没有卡片在被抽走。
 */
internal sealed interface MorphSourceCard {
    /** 首页推荐「专辑速听」里被点开的那张（按封面认）。 */
    data class Album(val cover: String) : MorphSourceCard

    /** 搜索结果里被「查看更多」展开的那个板块卡（按板块 id 认）。 */
    data class SearchSection(val sectionId: String) : MorphSourceCard

    /**
     * 音频页「音乐库」方块网格里被点开的那一块（按分类认，2026-11-28）。
     * 用户口径「你把动画改成和专辑速听一样的一镜到底吧」—— 方块是整块入口，
     * 形变起点就是这块方形本身，所以让位也按整块来。
     */
    data class Category(val category: AudioCategory) : MorphSourceCard
}

internal val LocalMorphSourceCard: androidx.compose.runtime.ProvidableCompositionLocal<MorphSourceCard?> =
    androidx.compose.runtime.compositionLocalOf { null }

/**
 * 首页内容区的模糊采样背板（= mini 播放器 / 底栏用的那一块），暴露给 NavGraph 的过渡态合成器。
 *
 * 为什么需要它（2026-11-23 用户反馈「mini 播放器展开成播放界面的过渡态会更模糊，没那么透」）：
 *
 * 过渡态合成器原先采的是挂在 NavDisplay 上的 `sheetBlurBackdrop`，而 mini 播放器采的是
 * HomeScreen 内容区里的 `screenBackdrop` —— **两块背板录到的内容根本不是一回事**：
 *
 * - `screenBackdrop` 只录「页面内容」，并且先铺一层不透明页面底色（`drawRect`）；
 *   mini 和底栏本身在采样盒**之外**，所以玻璃采到的是干净的背后内容。
 * - `sheetBlurBackdrop` 挂在 NavDisplay 上，而 `entry<Route.Home>` 的内容就是整个
 *   HomeScreen（含底栏、含 mini 播放器自己）。于是过渡态的玻璃采到的是
 *   「已经带玻璃的底栏 + mini 条」再糊一遍 —— 玻璃叠玻璃，浓度自然更高、更不透。
 *
 * 参数逐项对齐没用，因为差异不在参数而在**采样源**。这里把 mini 那块背板透出去，
 * 让过渡态与静止态采同一块画面，材质才真正一致。
 *
 * 由 HomeScreen 在 `SideEffect` 里写入；NavGraph 读到就用，读不到（还没组合）时
 * 退回原来的 `sheetBlurBackdrop`，保证不会因为时序问题变成无模糊的实色壳。
 */
val homeScreenBlurBackdrop: androidx.compose.runtime.MutableState<
    top.yukonga.miuix.kmp.blur.LayerBackdrop?> =
    androidx.compose.runtime.mutableStateOf(null)

// 2026-11-28 删除 `BottomNavigationBar`（约 35 行，用 material3 `NavigationBar` 的旧底栏）。
//
// 全项目 0 个调用点 —— 底栏早已统一走 `MgBlurBottomBar` / `GlassNavigationBar`。
// 留着它是 miuix glass 迁移清单里「NavigationBar → GlassNavigationBar」的唯一残留，
// 以后有人误用会得到一个 Material3 底栏混在 miuix 界面里。


