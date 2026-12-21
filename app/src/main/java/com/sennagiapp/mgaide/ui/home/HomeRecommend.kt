package com.sennagiapp.mgaide.ui.home

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.utils.MiuixIndication
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.consumeAllChanges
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCoverUrl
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
import androidx.compose.foundation.layout.BoxScope
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import okhttp3.OkHttpClient
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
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
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import androidx.compose.ui.platform.LocalUriHandler
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun AlbumSpeedListenSection(
    albumList: List<AlbumData>,
    onAlbumClick: (AlbumData, Rect) -> Unit,
    onBoundsChanged: (album: AlbumData, left: Float, top: Float, width: Float, height: Float) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    if (albumList.isEmpty()) return

    Column(modifier = modifier.padding(bottom = AudioSectionBottomSpacing)) {
        // 与「随机推荐」同一套标题（Melox HomeSectionTitle 规格）
        AudioSectionTitle(title = tr("专辑速听", ja = "アルバムをざっと聴く", en = "Album quick listen", hk = "專輯速聽"))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AudioContentInset),
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            albumList.take(2).forEach { album ->
                AlbumSpeedListenCard(
                    album = album,
                    onClick = onAlbumClick,
                    onBoundsChanged = onBoundsChanged,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}



/**
 * 音频页各横向板块**最多显示几张卡**。
 *
 * 2026-11-25 用户「音频页那些横向滚动的，除了近期上新保持不变，其它的都改成只显示5张卡片」，
 * 并明确「就是横向滑动只能看到5张，我没说一个屏幕塞五张啊，这是横向滚动的啊」——
 * 是**列表长度上限**（滑到第 N 张就到底），不是按屏宽反算卡宽。
 *
 * 2026-11-25 后续「卡片横向5张帮我改10张吧」：5 → 10。
 */
internal const val HorizontalItemLimit = 10

/**
 * 「随机推荐 / 语音素材」那一列融合卡的**固定**宽度。
 *
 * 2026-11-25 用户「优化随机推荐和素材的卡片样式，固定好一个宽度，就像近期上新一样，
 * 然后用户展开和收起侧栏时都不要影响它的宽度」——保持固定，不随侧栏展收变化。
 * 2026-11-25 用户「随机推荐的卡片现在太宽了，对齐一下语音素材的，缩一下」：
 * 从 300dp 收到 240dp，随机推荐和语音素材**共用这一个值**，这就是「对齐」。
 */
internal val RandomColumnWidth = 240.dp

/**
 * 手机竖屏时随机推荐单列比视口窄多少 —— 让右侧下一列露出来的宽度。
 *
 * 2026-12-12 用户「手机竖屏时单张卡片的宽度略微缩短一些，让右侧的卡片能更好的露出来」。
 * 28dp + 列间距 12dp = 下一列露出 40dp 卡面（封面 + 卡片圆角都看得见）。
 */
internal val RandomPortraitPeek = 28.dp

/**
 * 平板（非手机）时随机推荐单列固定宽度。
 *
 * 2026-12-15 用户「平板下的随机推荐保持一张卡宽480dp就行，不用和手机一样」：
 * 平板上的列宽不再按手机口径（竖屏吃满视口宽 / 横屏 288dp），统一固定 480dp。
 * 手机竖屏仍按视口宽扣 [RandomPortraitPeek] 露头，不受影响。
 */
internal val RandomTabletColumnWidth = 480.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun RandomRecommendationSection(
    list: List<MusicItem>,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    // 重排滑动动画（2026-11-08 下放「我的」页网格逻辑）：注册表/重排代/启用条件
    reflowPlacements: MutableMap<String, IntOffset>? = null,
) {
    if (list.isEmpty()) return

    // 2026-11-25 用户「除了近期上新保持不变，其它的都改成只显示5张卡片」：
    // 随机推荐一组三首拼一张融合卡，这里的「5 张」按**5 列**算（滑到第 5 列到底）。
    val columns = remember(list) { list.chunked(3).take(HorizontalItemLimit) }
    // 卡片内缩统一 16dp（Melox HomeRecommendationHorizontalContentPadding）
    val contentPadding = AudioContentInset
    // 可用宽去抖（2026-11-09：侧栏开关是连续宽度动画，停稳 80ms 后才切列数/重排，
    // 动画期间只变行尾空隙；非当前页的融合列静默就位不等滑动）
    var settledAvailableWidth by remember { mutableStateOf(Float.NaN) }
    val columnSpacing = 12.dp
    val minColumnWidth = RandomColumnWidth
    val configuration = LocalConfiguration.current
    // 2026-12-15 用户「平板下的随机推荐保持一张卡宽480dp就行，不用和手机一样」：
    // 平板（短边 ≥ 600dp）单独走固定 480dp 列宽分支，不再复用手机的竖屏/横屏两套宽度。
    // 手机竖屏仍走「视口宽 − 28dp 露头」，手机横屏保持原横屏固定列宽。
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isPortrait = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        configuration.screenWidthDp < configuration.screenHeightDp
    }

    Column(modifier = modifier.padding(bottom = AudioSectionBottomSpacing)) {
        // 标题统一走 AudioSectionTitle（Melox HomeSectionTitle 规格），
        // 「换一批」挂在标题行右侧，和其它板块共用同一条右边线。
        AudioSectionTitle(
            title = tr("随机推荐", ja = "ランダムおすすめ", en = "Random picks", hk = "隨機推薦"),
            trailing = if (onRefresh == null) {
                null
            } else {
                {
                    // miuix 按压反馈（圆形蒙层），替代 IconButton 的默认 ripple
                    val refreshInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .pressable(
                                interactionSource = refreshInteraction,
                                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                            )
                            .clickable(
                                interactionSource = refreshInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onRefresh,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Refresh,
                            contentDescription = tr("换一批", ja = "入れ替え", en = "Shuffle", hk = "換一批"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            },
        )

        // 根据主内容区宽度自适应列数，避免大屏下固定 310dp 导致右侧大片空白
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val liveAvailableWidth = maxWidth - contentPadding * 2
            LaunchedEffect(liveAvailableWidth.value) {
                delay(80)
                settledAvailableWidth = liveAvailableWidth.value
            }
            // 列数是结构量：仍按【停稳 80ms 后的宽度】算（切列要重排分组，动画期间跟着实时宽
            // 抖动会一闪一闪）。
            // ⚠️ 首次还没有"停稳宽度"（settled 是 NaN）时必须回退实时宽 —— NaN.dp 会让后面的
            // Dp 乘加 .roundToInt() 抛 "Cannot round NaN value"（2026-11-09 手机竖屏首帧必崩，
            // 平板横屏走 LazyRow 分支不碰这段宽度所以不崩）。
            val settledWidthDp = if (settledAvailableWidth.isNaN()) {
                liveAvailableWidth
            } else {
                settledAvailableWidth.dp
            }
            // 竖屏列的宽度：首帧还没有「停稳宽度」（NaN）时回退实时宽，
            // 避免 Dp 走 NaN 一路传到 roundToInt 抛异常（2026-11-09 那个坑）。
            //
            // 2026-12-12 用户「手机竖屏时单张卡片的宽度略微缩短一些，让右侧的卡片能更好的露出来」：
            // 原来这里 = 视口宽，卡右缘与视口右缘基本齐平，右侧只能露出 12dp 的间距缝，
            // 看不出"后面还有一张"。现在扣掉 [RandomPortraitPeek]（28dp），
            // 下一列于是稳定露出 12(间距) + 28 = 40dp 的卡面。
            val portraitColumnWidth = if (settledAvailableWidth.isNaN()) {
                liveAvailableWidth
            } else {
                (settledAvailableWidth.dp - RandomPortraitPeek).coerceAtLeast(120.dp)
            }
            val columnsPerPage = max(
                1,
                ((settledWidthDp + columnSpacing) / (minColumnWidth + columnSpacing)).toInt()
            )
            // 2026-11-25 用户「随机推荐的卡片现在太宽了，对齐一下语音素材的，缩一下」：
            // 列宽从 300dp 收到 [RandomColumnWidth]（240dp），且**与语音素材共用同一个常量**，
            // 这就是「对齐」。侧栏展收仍不影响卡宽。
            //
            // 2026-12-15 用户「平板下的随机推荐保持一张卡宽480dp就行，不用和手机一样」：
            // 平板固定 480dp；手机横屏仍是 [RandomColumnWidth]（240dp）。
            // 竖屏分支不读这个值（它按可用宽算），所以手机竖屏不受影响。
            val columnWidth = if (isTablet) RandomTabletColumnWidth else RandomColumnWidth

            // 2026-11-25 用户口径「随机推荐在手机竖屏时的效果显示得不够好，右侧空太多了，
            // 可以拉宽一下，然后右侧的卡片可以向左露头漏多点（其实你做还是只有一行的语音素材
            // 横向滑动的那个就挺好的，可以的话直接照搬那个宽度逻辑）」：
            // 竖屏不再走 Pager + 固定 300dp 列（屏宽 412dp 时右侧空 80dp+），
            // 改成与 MaterialSection 完全同一套宽度逻辑 —— LazyRow + 列 fillMaxWidth：
            // 列宽 = 视口宽，首个列从 16dp 起排、右缘**出血**（超出屏幕右边一点），
            // 滑动时下一列从右缘探头进入，观感就是素材板块那个「拉宽 + 露头」。
            // 2026-12-15 用户「平板下的随机推荐保持一张卡宽480dp就行，不用和手机一样」：
            // 平板（isTablet）无论横竖屏都走下面 else 的固定 [RandomTabletColumnWidth]（480dp），
            // 不再和手机共用「视口宽 − 28dp 露头」这套。
            if (isPortrait && !isTablet) {
                val rowState = rememberLazyListState()
                // 2026-12-12 用户「优化随机推荐的滑动，改成和近期上新一样的逻辑」：
                // 近期上新走 HorizontalPager + `PagerSnapDistance.atMost(100)` —— 甩得动就跨多张，
                // 松手吸附到卡边界。LazyRow 侧的等价物是 `rememberSnapFlingBehavior`：
                // 同样允许一甩越过任意多列，停下时按列（本行 item = 一整列融合卡）对齐。
                //
                // 2026-12-12 用户「随机推荐的吸附在手机是对了，但是平板不对」：
                // 这个重载的默认吸附位置是 `SnapPosition.Center` —— 把 item **居中**到视口。
                // 手机竖屏列宽≈视口宽，居中等价于对齐，所以看不出问题；
                // 平板列宽固定 288dp，居中吸附会把列推到视口正中，左缘对不上标题、
                // 右边还会多出一截（截图里第三列被裁）。必须显式指定按 item **起点**吸附。
                val snapFling = rememberSnapFlingBehavior(
                    lazyListState = rowState,
                    snapPosition = androidx.compose.foundation.gestures.snapping.SnapPosition.Start,
                )
                // 2026-11-26 同一条横向列表的越界回弹一并换成 miuix `overScrollHorizontal()`
                // （自研 bounceOverscroll 只认手指位移、甩动越界不弹，见上方 LibraryCategorySection 的注释），
                // 免得同一页里这行和上面几行手感不一致。
                Box(modifier = Modifier.overScrollHorizontal()) {
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        LazyRow(
                            state = rowState,
                            contentPadding = PaddingValues(horizontal = contentPadding),
                            horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                            overscrollEffect = null,
                            flingBehavior = snapFling,
                        ) {
                            items(
                                count = columns.size,
                                key = { index ->
                                    columns[index].firstOrNull()?.stableKeyWithIndex(index)
                                        ?: "random_column_$index"
                                },
                                contentType = { "random_recommendation_column" },
                            ) { index ->
                                // 逻辑位置（横向 dp 坐标）记忆：重排时差值即横滑起点。
                                // ⚠️ 2026-12-12：列宽已经不再等于视口宽（扣掉了 [RandomPortraitPeek]），
                                // 这里必须跟着用 `portraitColumnWidth`，否则重排滑动的起点会逐列累加偏差。
                                val randKey = "rand_" + (columns[index].firstOrNull()?.stableKey() ?: "c$index")
                                val curPos = IntOffset(
                                    ((portraitColumnWidth + columnSpacing) * index).value.roundToInt(),
                                    0,
                                )
                                val prevPos = reflowPlacements?.put(randKey, curPos)
                                val startOffset = prevPos?.let { it - curPos } ?: IntOffset.Zero
                                // ⚠️ 2026-11-25 用户「随机推荐的歌名和歌手名现在显示不出来了」：
                                // 上一版这里写的是 fillMaxWidth()，而 LazyRow 的 item 拿到的
                                // 是**无穷宽**约束，fillMaxWidth 在无穷约束下没有意义 ——
                                // 列宽被算成了 0/异常值，Text 连一个字都放不下，于是「歌名歌手没了」。
                                // 必须显式给宽度：用停稳后的可用宽（首帧未停稳回退实时宽，
                                // 与上面的 curPos 同一口径，避免 NaN）。
                                Column(
                                    modifier = Modifier.width(portraitColumnWidth)
                                ) {
                                    ReflowSlide(startOffset = startOffset) {
                                        columns[index].forEachIndexed { rowIndex, item ->
                                            RandomRecommendationItemCard(
                                                item = item,
                                                onMusicClick = onMusicClick,
                                                onLongClick = onLongClick,
                                                rowShape = randomRowShape(rowIndex, columns[index].size),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val rowState = rememberLazyListState()
                // 同竖屏分支：甩动可跨多列，松手吸附到列边界（对齐近期上新的 Pager 手感）。
                // 2026-12-12：必须显式 `SnapPosition.Start` —— 默认的 Center 会把
                // 固定 288dp 的列吸到视口正中，平板上左缘对不齐标题、右边还多一截。
                val snapFling = rememberSnapFlingBehavior(
                    lazyListState = rowState,
                    snapPosition = androidx.compose.foundation.gestures.snapping.SnapPosition.Start,
                )
                Box(modifier = Modifier.overScrollHorizontal()) {
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        LazyRow(
                            state = rowState,
                            contentPadding = PaddingValues(horizontal = contentPadding),
                            horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                            overscrollEffect = null,
                            flingBehavior = snapFling,
                        ) {
                            items(
                                count = columns.size,
                                key = { index ->
                                    columns[index].firstOrNull()?.stableKeyWithIndex(index) ?: "random_column_$index"
                                },
                                contentType = { "random_recommendation_column" }
                            ) { index ->
                                // 逻辑位置（横向 dp 坐标）记忆：重排时差值即横滑起点
                                val randKey = "rand_" + (columns[index].firstOrNull()?.stableKey() ?: "c$index")
                                val curPos = IntOffset(
                                    ((columnWidth + columnSpacing) * index).value.roundToInt(),
                                    0
                                )
                                val prevPos = reflowPlacements?.put(randKey, curPos)
                                val startOffset = prevPos?.let { it - curPos } ?: IntOffset.Zero
                                // 一组三首拼成一张融合卡：行间不留间距，只靠分段圆角收边
                                Column(modifier = Modifier.width(columnWidth)) {
                                    ReflowSlide(startOffset = startOffset) {
                                    columns[index].forEachIndexed { rowIndex, item ->
                                        RandomRecommendationItemCard(
                                            item = item,
                                            onMusicClick = onMusicClick,
                                            onLongClick = onLongClick,
                                            rowShape = randomRowShape(rowIndex, columns[index].size),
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

/**
 * 融合卡的逐行圆角（2026-11-05 用户口径：「改成和专辑详情页那种一样三个为一个融合型卡片」）：
 * 首行只圆上、末行只圆下、中间直角，组内只有一首时四角全圆 ——
 * 与 AlbumDetailScreen 里 MusicItemRow 的 rowShape 同一套口径。
 */
private fun randomRowShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    index == count - 1 -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(0.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

internal fun RandomRecommendationItemCard(
    item: MusicItem,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    // 融合型列表：行自带分段圆角底色，相邻行之间不留间距，三行拼成一张大卡片
    rowShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    modifier: Modifier = Modifier,
    /**
     * 右侧操作区（2026-11-25 用户「语音素材不用那个样式，改成和随机推荐一样的列表卡片来显示。
     * 然后随机推荐右侧是更多按钮，素材的话则显示下载和试听按钮」）。
     *
     * 传 null = 随机推荐原样的「更多」按钮；素材行传「下载 + 试听」两枚圆钮。
     * 两种都按固定宽度占位，所以文本列的可用宽度恒定，不会因为按钮差别而抖。
     */
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val localCover = rememberLocalFirstCover(item)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(160)
            .build()
    }

    // 行本身不包 Card：融合卡的外形由每行自己的分段圆角拼出来（同专辑详情页的歌曲行）。
    // 行高 72dp = 封面 48 + 上下各 12，与专辑详情页逐像素一致。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = { onMusicClick(item) },
                    onLongClick = { onLongClick(item) }
                )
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
                        .background(Color.Gray.copy(alpha = 0.1f))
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
                        color = MiuixTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.artist ?: "Unknown",
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (trailingActions != null) {
                    trailingActions()
                } else {
                    val moreInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = moreInteraction,
                                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                                role = Role.Button,
                                onClick = { onLongClick(item) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More",
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable

fun AlbumSpeedListenCard(
    album: AlbumData,
    onClick: (AlbumData, Rect) -> Unit,
    onBoundsChanged: (album: AlbumData, left: Float, top: Float, width: Float, height: Float) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val containerShape = RoundedCornerShape(20.dp)
    // 2026-11-28 性能：滚动时 onGloballyPositioned 每帧回调，写 mutableStateOf 会每帧重组
    // 整张卡（含 AsyncImage 的父级重组）。改用静默容器，坐标照样实时、但不触发重组。
    val boundsHolder = remember { RectHolder() }
    // 正被一镜到底展开的就是这张：原位 alpha 0 占位（保留测量，不受列数/换行影响）。
    // 2026-11-11 用户口径「一镜到底不要带上下面的标题，图片区域触发即可」—— 只藏封面图，
    // 卡片下面的标题保持原样不动；形变几何也只用封面这块（下方标题不参与）。
    val hiddenWhileMorphing = LocalMorphSourceCard.current.let {
        it is MorphSourceCard.Album && it.cover == album.cover
    }
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .alpha(if (hiddenWhileMorphing) 0f else 1f)
                .onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInWindow()
                    val size = coordinates.size
                    boundsHolder.value = Rect(
                        position.x,
                        position.y,
                        position.x + size.width,
                        position.y + size.height
                    )
                    onBoundsChanged(album, position.x, position.y, size.width.toFloat(), size.height.toFloat())
                }
        ) {
            val interactionSource = remember { MutableInteractionSource() }
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        shape = containerShape
                        clip = true
                    }
                    .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onClick(album, boundsHolder.value) }
                    ),
                cornerRadius = 20.dp,
                colors = CardDefaults.defaultColors(color = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            shape = containerShape
                            clip = true
                        }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(album.cover)
                            .crossfade(true)
                            .size(600)
                            .build(),
                        contentDescription = album.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            fontSize = 16.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}



@Composable

fun CircularProgressWrapper(
    isVisible: Boolean,
    progress: Float,
    color: Color = Color.White,
    content: @Composable () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        content()
        
        if (isVisible) {
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = progress,
                label = "progress"
            )
            
            if (progress < 0f) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.matchParentSize(),
                    color = color,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                )
            } else {
                androidx.compose.material3.CircularProgressIndicator(
                    progress = { animatedProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.matchParentSize(),
                    color = color,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                )
            }
        }
    }
}



@OptIn(ExperimentalFoundationApi::class)
@Composable

fun RecommendationItem(
    item: MusicItem,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onMoreClick: ((MusicItem) -> Unit)? = null,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    // 曲库列表模式（2026-10-24 用户口径）：右侧不渲染「···」，改为**点击歌曲标题**弹出同一菜单；
    // 行内其余区域（封面/空白）仍是播放。其他调用点默认 false 行为不变。
    titleClickOpensMenu: Boolean = false,
    // 左右内缩统一走 AudioContentInset(16dp)，与音频页各板块卡片同一条边线
    modifier: Modifier = Modifier.padding(horizontal = AudioContentInset, vertical = 6.dp)
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val localCover = rememberLocalFirstCover(item)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(200)
            .build()
    }
    val baseContainerColor = MiuixTheme.colorScheme.surfaceContainer
    val containerColor =
        if (isEditMode && isSelected) {
            if (baseContainerColor.luminance() < 0.5f) {
                lerp(baseContainerColor, Color.White, 0.10f)
            } else {
                lerp(baseContainerColor, Color.Black, 0.06f)
            }
        } else {
            baseContainerColor
        }
    val titleColor = MiuixTheme.colorScheme.onBackground
    val subtitleColor = MiuixTheme.colorScheme.onSurfaceContainerVariant
    Card(
        colors = CardDefaults.defaultColors(color = containerColor),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp) // Reduced height from 90.dp
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        if (isEditMode) {
                            onToggleSelect?.invoke()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            onMusicClick(item)
                        }
                    },
                    onLongClick = {
                        if (isEditMode) {
                            onToggleSelect?.invoke()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            onLongClick(item)
                        }
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Image
                Box(
                    modifier = Modifier
                        .size(50.dp) // Reduced from 60.dp
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Text
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                    ) {
                    Text(
                        text = item.title ?: "Unknown",
                        color = titleColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (titleClickOpensMenu && !isEditMode) {
                            Modifier.clickable {
                                onMoreClick?.invoke(item) ?: onLongClick(item)
                            }
                        } else {
                            Modifier
                        },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.artist ?: "Unknown",
                        color = subtitleColor,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Menu：titleClickOpensMenu 时不再渲染「···」（菜单改由点击标题弹出）
                if (isEditMode) {
                    Checkbox(
                        state = if (isSelected) ToggleableState.On else ToggleableState.Off,
                        onClick = { onToggleSelect?.invoke() },
                        modifier = Modifier.size(26.dp)
                    )
                } else if (!titleClickOpensMenu) {
                    val moreInteraction = remember { MutableInteractionSource() }
                    val morePressed by moreInteraction.collectIsPressedAsState()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = moreInteraction,
                                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                                role = Role.Button,
                                onClick = { onMoreClick?.invoke(item) ?: onLongClick(item) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More",
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp).alpha(if (morePressed) 0.45f else 1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable

fun AlbumRecommendationItem(album: AlbumData, onAlbumClick: (AlbumData) -> Unit) {
    val context = LocalContext.current
    val localCover = rememberLocalFirstCoverUrl(album.cover)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(200)
            .build()
    }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .height(70.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onAlbumClick(album) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Image
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = album.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Text
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    Text(
                        text = album.title,
                        color = MiuixTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = album.description,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun RecentlyAddedSection(list: List<MusicItem>, onMusicClick: (MusicItem) -> Unit, onLongClick: (MusicItem) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(
            text = tr("近期上线", ja = "新着", en = "Recently added", hk = "近期上線"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
        )

        Box(modifier = Modifier.bounceOverscroll(Orientation.Horizontal)) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    items(
                        count = list.size,
                        key = { index ->
                            list[index].stableKeyWithIndex(index)
                        },
                        contentType = { "recently_added_card" }
                    ) { index ->
                        RecentlyAddedCard(list[index], onMusicClick, onLongClick)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun RecentlyAddedCard(item: MusicItem, onMusicClick: (MusicItem) -> Unit, onLongClick: (MusicItem) -> Unit) {
    val context = LocalContext.current
    val localCover = rememberLocalFirstCover(item)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(420)
            .build()
    }
    Column(
        modifier = Modifier
            .width(140.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Gray.copy(alpha = 0.1f))
        ) {
            val interactionSource = remember { MutableInteractionSource() }
            AsyncImage(
                model = coverRequest,
                contentDescription = item.title,
                modifier = Modifier
                    .matchParentSize()
                    .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onMusicClick(item) },
                        onLongClick = { onLongClick(item) }
                    ),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title ?: "Unknown",
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}



