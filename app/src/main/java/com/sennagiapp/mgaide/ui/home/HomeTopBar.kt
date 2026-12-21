package com.sennagiapp.mgaide.ui.home

import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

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
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.rememberBlurState
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import top.yukonga.miuix.kmp.basic.TabRowColors
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPressScale
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import com.sennagiapp.mgaide.ui.components.BottomBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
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
import com.sennagiapp.mgaide.ui.components.solidGlassFallbackColor
import com.sennagiapp.mgaide.ui.components.glassCapsuleAvailable
import com.sennagiapp.mgaide.ui.components.solidGlassMaterial
import com.sennagiapp.mgaide.ui.data.changelogData
import com.sennagiapp.mgaide.ui.data.ChangelogEntry
import com.sennagiapp.mgaide.ui.i18n.tr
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
import androidx.compose.ui.platform.LocalUriHandler

fun Modifier.alpha(alpha: Float) = this.then(
    Modifier.graphicsLayer(alpha = alpha)
)

/**
 * 首页顶栏容器：根据应用风格应用不同背景材质。
 * - LiquidGlass：ProgressiveBlurTopBar 渐变模糊
 * - HyperOS3：textureBlur 模糊背景（顶栏需在 layerBackdrop 外部使用）
 *
 * backdrop 为 null 时自动降级为纯色。
 */
@Composable

fun StyledTopBarContainer(
    miuixBackdrop: LayerBackdrop? = null,
    topAppBarColors: BlurColors? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val useBlur = LocalAdvancedMaterialEnabled.current && miuixBackdrop != null && topAppBarColors != null && Build.VERSION.SDK_INT >= 33
            Box(
                modifier = modifier.then(
                    if (useBlur) {
                        Modifier.textureBlur(
                            backdrop = miuixBackdrop,
                            shape = RectangleShape,
                            colors = topAppBarColors
                        )
                    } else {
                        Modifier.background(MiuixTheme.colorScheme.surface)
                    }
                )
    ) {
        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            content()
        }
    }
}

/**
 * 首页-搜索页同款搜索顶栏：StyledTopBarContainer + 自定义 Row[返回 | Miuix SearchBar/InputField]，
 * 与「首页-搜索页」完全一致（占位符「搜索歌曲、UP主或素材」、高斯模糊），供音乐收藏页等搜索态复用，勿另造。
 *
 * 调用方须保证：内容盒（layerBackdrop 采样源）与本顶栏为同级兄弟，避免自引用递归闪退。
 */
@Composable
fun HomeSearchPageTopBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    miuixBackdrop: LayerBackdrop?,
    topAppBarColors: BlurColors?,
    modifier: Modifier = Modifier,
    onHeightChange: ((Int) -> Unit)? = null,
    placeholder: String = tr("搜索图片、作者或标题", ja = "画像・作者・タイトルを検索", en = "Search images, authors, titles", hk = "搜尋圖片、作者或標題"),
    onSearchSubmit: ((String) -> Unit)? = null,
) {
    StyledTopBarContainer(
        miuixBackdrop = miuixBackdrop,
        topAppBarColors = topAppBarColors,
        modifier = modifier.then(
            if (onHeightChange != null) Modifier.onSizeChanged { onHeightChange(it.height) } else Modifier
        )
    ) {
        // 2026-11-26 用户「横屏页的搜索没适配左侧栏避让，请优化」：
        // 横屏时侧栏是浮在页面之上的兄弟节点，顶栏这条搜索框原来从 x=0 起画，
        // 前 262dp（侧栏footprint）整段被侧栏压住，只剩末尾几个字露在外面。
        // 避让量放在**内容 Row** 上（不是外层 modifier）：模糊背板仍然整屏铺，
        // 让开的只是内容，与音频页 / 工具页顶栏同一口径。
        val railInset = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current
        // 不再使用 SmallTopAppBar：其 actions 内使用 weight 时会把 navigationIcon 挤掉，导致返回键不渲染。
        // 改为自定义 Row，顶栏高度、状态栏留白由 StyledTopBarContainer 统一处理。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 状态栏留白：普通风格由 StyledTopBarContainer 内层 windowInsetsPadding(statusBars) 统一补，
                // 液态玻璃走的 ProgressiveBlurTopBar 分支没有该层，搜索框会顶进状态栏（视觉上"飞上去"）。
                // 这里显式补齐；普通风格下外层已消费掉 insets，此 padding 自动为 0，不会叠加。
                .statusBarsPadding()
                .padding(start = railInset)
                .height(56.dp)
                .padding(top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(start = 8.dp).size(40.dp)
                ) {
                    Icon(
                        imageVector = MgaideIcons.Back,
                        contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                        tint = MiuixTheme.colorScheme.onSurfaceContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            SearchBar(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        // 48dp 是给宽屏（≥600dp）左上角「展开侧栏」悬浮按钮腾的位置；
                        // 小屏竖屏没有该按钮，左边距与右侧 end=16dp 对称。
                        // 2026-11-26：侧栏已经展开（railInset > 0）时那颗悬浮按钮本来就不存在，
                        // 再留 48dp 只会让搜索框比下面的列表缩进一大截，所以这时与右侧对称。
                        start = if (onBack != null) 4.dp
                        else if (railInset > 0.dp) 16.dp
                        else if (LocalConfiguration.current.screenWidthDp < 600) 16.dp
                        else 48.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = 0.dp
                    ),
                inputField = {
                    // Miuix InputField 占位符颜色硬编码为 onSurfaceContainerHigh，无法经参数调淡；
                    // 因此清空自带 label，自行叠加一层更淡的占位符（两页共用，保持完全一致）。
                    Box(modifier = Modifier.fillMaxWidth()) {
                        InputField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onSearch = {
                                onSearchSubmit?.invoke(searchQuery)
                                onSearchExpandedChange(false)
                            },
                            expanded = searchExpanded,
                            onExpandedChange = { onSearchExpandedChange(it) },
                            label = ""
                        )
                        if (searchQuery.isEmpty() && !searchExpanded) {
                            Text(
                                text = placeholder,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 48.dp),
                                style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                                color = MiuixTheme.colorScheme.onSurfaceContainerHigh.copy(alpha = 0.5f)
                            )
                        }
                    }
                },
                expanded = searchExpanded,
                onExpandedChange = { onSearchExpandedChange(it) }
            ) {
                // 搜索结果在页面主体展示，这里不展开内容
            }
        }
    }
}

/**
 * 首页搜索页同款搜索顶栏（提取自 AboutAppTabContent 搜索态，供各页复用，勿另造）：
 * 单行 [返回箭头 | Miuix TextField | 关闭按钮]，带 textureBlur 高斯模糊。
 * 使用方须保证：内容盒（layerBackdrop 采样源）与本顶栏为同级兄弟，避免自引用递归闪退。
 */
@Composable
internal fun HomeSearchTopBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    blurColors: BlurColors?,
    onBack: (() -> Unit)? = null,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
    onHeightChange: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val surface = MiuixTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (backdrop != null && blurActive && blurColors != null) {
                    Modifier.textureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        colors = blurColors,
                    )
                } else {
                    Modifier.background(surface)
                }
            )
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .then(
                if (onHeightChange != null) {
                    Modifier.onSizeChanged { size -> onHeightChange(size.height) }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startPadding, end = endPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = MgaideIcons.Back,
                        contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                        tint = MiuixTheme.colorScheme.onBackground
                    )
                }
            }
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = tr("搜索歌曲、UP主或素材", ja = "曲・投稿者・素材を検索", en = "Search songs, creators, assets", hk = "搜尋歌曲、UP主或素材"),
                useLabelAsPlaceholder = true,
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                cornerRadius = 20.dp,
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = MiuixTheme.colorScheme.surfaceContainer
                )
            )
            IconButton(onClick = onSearchClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                    tint = MiuixTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun TopBarSection(
    tabs: List<String>, 
    selectedTabIndex: Int, 
    onTabSelected: (Int) -> Unit,
    selectedSubTabIndex: Int = 0,
    onSubTabSelected: (Int) -> Unit = {},
    isSearching: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    isCategoryDetailVisible: Boolean = false,
    categoryTitle: String = "",
    /** 「曲库」标签的下标（tab 文案已按语言本地化，不能再靠字符串比对）。 */
    libraryTabIndex: Int = 1,
    onBackClick: () -> Unit = {},
    isTopBarVisible: Boolean = true,
    titleAlpha: Float = 1f,
    showLiveIndicator: Boolean = false,
    liveStatus: Int = 0,
    liveAvatarUrl: String? = null,
    onLiveIndicatorClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = when {
                isSearching -> 2
                isCategoryDetailVisible -> 1
                else -> 0
            },
            transitionSpec = {
                if (targetState > initialState) {
                    // Enter: New panel slides in from top, Old panel fades out
                    (slideInVertically { -it } + fadeIn()).togetherWith(fadeOut())
                } else {
                    // Exit: New panel slides out to top, Old panel fades in
                    fadeIn().togetherWith(slideOutVertically { -it } + fadeOut())
                }
            },
            label = "TopBarTransition"
        ) { state ->
            when (state) {
                2 -> { // Search Mode
                    // Search Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SecondaryTopBarHeight)
                            .padding(horizontal = SecondaryTopBarHorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                
                                androidx.compose.foundation.text.BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                        fontSize = 13.sp
                                    ),
                                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                                    decorationBox = { innerTextField ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = tr("搜索歌曲、UP主、素材", ja = "曲・投稿者・素材を検索", en = "Search songs, creators, assets", hk = "搜尋歌曲、UP主、素材"),
                                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                                                fontSize = 13.sp
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        // Search Button (Close)
                        IconButton(
                            onClick = { onSearchActiveChange(false) }
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Close,
                                contentDescription = "Close",
                                tint = MiuixTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
                1 -> { // Category Detail Mode or Personal Page Mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SecondaryTopBarHeight)
                            .padding(horizontal = SecondaryTopBarHorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Back Button
                        IconButton(
                            onClick = { onBackClick() }
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Back,
                                contentDescription = "Back",
                                tint = MiuixTheme.colorScheme.onBackground
                            )
                        }
                        
                        // Title
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            // 标题映射为展示文案：categoryTitle 是内部识别键（"音乐收藏" 会被
                            // 多处 == 匹配），不能直接翻译，见 categoryDetailDisplayTitle。
                            val displayTitle = categoryDetailDisplayTitle(categoryTitle)
                            if (categoryTitle == "音乐收藏") {
                                SecondaryTopBarAnimatedTitle(
                                    title = displayTitle,
                                    visible = titleAlpha >= 0.6f
                                )
                            } else {
                                Text(
                                    text = displayTitle,
                                    fontSize = SecondaryTopBarTitleFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onBackground.copy(alpha = titleAlpha),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        
                        // Search Button (Right)
                        IconButton(
                            onClick = { onSearchActiveChange(true) }
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Search,
                                contentDescription = "Search",
                                tint = MiuixTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
                0 -> { // Normal Mode (Tabs)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        // 标签栏区域：裁断到搜索按钮左侧20dp处，右侧100%圆角
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(end = 76.dp) // 搜索按钮56dp + 左侧20dp
                                .clip(RoundedCornerShape(topEnd = 100f, bottomEnd = 100f))
                        ) {
                            // Tabs (Scrollable) - 仅按钮区域应用越界回弹
                            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                                val tabsListState = rememberLazyListState()
                                LazyRow(
                                    state = tabsListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .bounceOverscroll(orientation = Orientation.Horizontal),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (showLiveIndicator) {
                                        item(key = "bili_live_indicator") {
                                            val indicatorBackground =
                                                if (liveStatus == 1) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surface
                                            val innerBackground =
                                                if (liveStatus == 1) MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                                                else MiuixTheme.colorScheme.surfaceVariant
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(indicatorBackground)
                                                    .clickable { onLiveIndicatorClick?.invoke() },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(innerBackground)
                                                ) {
                                                    val avatar = liveAvatarUrl
                                                    if (!avatar.isNullOrBlank()) {
                                                        val request = remember(avatar) {
                                                            ImageRequest.Builder(context)
                                                                .data(avatar)
                                                                .addHeader(
                                                                    "User-Agent",
                                                                    "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
                                                                )
                                                                .addHeader("Referer", "https://live.bilibili.com/")
                                                                .addHeader("Origin", "https://live.bilibili.com")
                                                                .build()
                                                        }
                                                        AsyncImage(
                                                            model = request,
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    items(tabs.size, key = { tabs[it] }) { index ->
                                        val isSelected = selectedTabIndex == index
                                        // tab 文案已按语言本地化，按索引判断曲库标签
                                        val isLibraryTab = index == libraryTabIndex

                                        if (isLibraryTab) {
                                            LibraryTab(
                                                isSelected = isSelected,
                                                selectedSubIndex = selectedSubTabIndex,
                                                onSubSelect = onSubTabSelected,
                                                onClick = { onTabSelected(index) }
                                            )
                                        } else {
                                            val backgroundColor by animateColorAsState(
                                                targetValue = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer,
                                                label = "tabBackgroundColor"
                                            )
                                            val contentColor by animateColorAsState(
                                                targetValue = if (isSelected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                                label = "tabContentColor"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .height(36.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(backgroundColor)
                                                    .clickable { onTabSelected(index) }
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = tabs[index],
                                                    color = contentColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Search Button
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 20.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .clickable { onSearchActiveChange(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable

fun LibraryTab(
    isSelected: Boolean,
    selectedSubIndex: Int,
    onSubSelect: (Int) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer,
        label = "libraryTabBackgroundColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
        label = "libraryTabContentColor"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫"),
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1
        )
    }
}

/**
 * 悬浮玻璃胶囊底栏的**外壳**（2026-12-12 用户「底栏换成和媒体查看页底部一样的悬浮底栏」）。
 *
 * 材质与媒体查看页底栏、主页底栏、mini 播放器同一套：采样页面内容的 [backdrop] 做
 * `glassPanel`，形状是全圆角胶囊，投影用 [MiniPlayerBarShadow]；拿不到背板（未开高级
 * 材质 / API < 33）时降级为同形状的半透明实色。媒体查看页的底栏原先是一段私有实现，
 * 这次抽出来给分类页编辑态复用，两处的观感因此天然一致。
 *
 * @param backdrop 页面内容的采样背板；null = 走无模糊降级
 * @param lightContent true = 浅底深字（亮色玻璃），false = 深底浅字
 * @param modifier 外层修饰（调用方用来 align / 加进出场动画）
 */
@Composable
internal fun MgFloatingGlassBar(
    backdrop: LayerBackdrop?,
    lightContent: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val advanced = LocalAdvancedMaterialEnabled.current
    // 低版本 / 关闭高级材质走同一条实色路径（见 glassCapsuleAvailable）。
    val useGlass = backdrop != null && glassCapsuleAvailable()
    val capsuleRadius = GlassNavigationBarDefaults.Height / 2
    val capsuleModifier = if (useGlass) {
        Modifier
            // 高级材质关闭：在玻璃面板下面垫一层同形状实色（原因见 MiniPlayer 同处注释：
            // miuix 着色器只改 RGB 不改 alpha，背板为空时材质层不生效）。
            // 垫底后描边 / 投影仍由 glassPanel 画，形态与开启态一致。
            .then(
                if (advanced) {
                    Modifier
                } else {
                    // 关闭态：垫一层全 App 统一的关闭态实色，再让 glassPanel 画描边 / 投影。
                    Modifier
                        .squircleClip(capsuleRadius)
                        .background(solidGlassFallbackColor())
                }
            )
            .glassPanel(
                backdrop = backdrop!!,
                shape = GlassShape(capsuleRadius),
                style = GlassDefaults.style(!lightContent),
                material = if (advanced) GlassNavigationBarDefaults.material()
                else solidGlassMaterial(solidGlassFallbackColor()),
                stroke = if (lightContent) GlassEdgeStrokes.MiddleLight else GlassEdgeStrokes.MiddleDark,
                shadow = MiniPlayerBarShadow,
                shading = false,
            )
    } else {
        // 低版本自绘分支：底色与玻璃路径的实色同一档（不再按明暗手写黑白色）
        Modifier
            .squircleClip(capsuleRadius)
            .background(solidGlassFallbackColor())
    }
    // 悬浮高度 = 进入二级页后 mini 播放器的下沿（2026-12-13 用户「我说的是进入音乐库
    // 详情页下降了的 mini 播放器」）。
    //
    // ⚠️ 这里**不加** navigationBarsPadding()：[LocalMiniPlayerBottomOffset] 是从
    // 「屏幕底边」起算的、已含导航条。8.6.753 照搬首页底栏、8.6.754 估「胶囊高 - 6dp」、
    // 8.6.755 取对了值却又加了一遍导航条 —— 三次都是自己另算一套，所以次次对不上。
    // 现在只认这一个值，与 mini 的下沉终点同一条公式。
    //
    // 2026-12-13 用户「编辑底栏继续往上 2dp」：mini 下沿这次也上移了 1dp，本栏随之上移 1dp，
    // 再加这里的 2dp，相对上一版共抬高 3dp。
    //
    // 2026-12-13 用户「手机竖屏的编辑底栏继续往上 1dp」：竖屏再加 1dp。
    // 横屏不走这条 —— 见下方 isWide 分支，底距按小米相册实测值单独给。
    val bottomPadding = editBarBottomPadding()
    val isWide = rememberIsRailWideScreen()

    if (!isWide) {
        // 竖屏：撑满一行，左右各 22dp（原有行为，不变）。
        Row(
            modifier = modifier
                .padding(horizontal = BottomBarHorizontalPadding)
                .padding(bottom = bottomPadding)
                .height(GlassNavigationBarDefaults.Height)
                .then(capsuleModifier),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        return
    }

    // ── 横屏：宽度跟随内容 + 避开左侧栏后在内容区内居中 ──────────────────────────
    //
    // 2026-12-13 用户「优化横屏时编辑底栏对于左侧栏的避让，以及宽度逻辑和底距对标小米规范，
    // 请你精细量化对比后进行调整」+「继续量化对比优化大屏时的编辑底栏」+「你没有避开左侧栏后
    // 居中，也就是没有对齐顶部标题的竖轴线」。
    //
    // 对小米相册横屏编辑态截图（3008×1880 / 450dpi，1dp = 2.8125px）逐像素测量：
    //  · 胶囊 x∈[1536, 2251]、y∈[1650, 1809]：宽 716px = 254.6dp，高 160px = 56.9dp；
    //  · 3 个按钮中心 x = 1669 / 1893 / 2117，**等距 224px = 79.6dp**，两端各留 104px ≈ 半项 ——
    //    即「每项约 80dp、宽度 = 项数 × 80dp」，胶囊不撑满；
    //  · 胶囊下沿距屏幕底边 70px = **24.9dp**；
    //  · 胶囊中心 x = 1893，而屏幕中心是 1503；距屏幕右缘 757px = 距左侧面板右沿（x≈779）757px
    //    —— **它避开左侧面板、在右侧区域内居中**。MGAide 对应的就是「避开左侧栏、在内容区居中」，
    //    与顶部标题共用同一条竖轴线。
    //
    // 宽度（8.6.759 胶囊宽约 544dp、按钮间距 135.8dp 的根因）：调用方给每个 MgFloatingGlassAction
    // 传了 Modifier.weight(1f)，Row 的父约束是整屏宽，weight 按整屏均分，子项自己的 width(80dp)
    // 被覆盖。调用方现在统一走 [editBarActionWidth]：宽屏不加 weight。
    //
    // ⚠️ 居中的两个误区（都踩过）：
    //  · 8.6.759 把 `padding(start = railInset)` 加在**带材质的内层 Row** 上 —— 材质连避让区一起铺，
    //    胶囊被撑宽，避让量还挤占了按钮；
    //  · 8.6.760 以为二级页的 [LocalRailContentInset] 恒为 0 而把它删了 —— 收藏详情页是
    //    `homeOverlayKeepsRail` 名单里的「保留左栏」浮层，该值 = 侧栏占位 × 展开度，**非 0**，
    //    删掉后胶囊按整屏居中，落在标题竖轴线的左边。
    // 正确做法：避让只加在**不带材质的外层定位 Box** 的左侧（与顶栏 contentModifier 同一个
    // `padding(start = LocalRailContentInset.current)`，所以胶囊中心与标题中心是同一条竖轴线），
    // 内层 Row 仍按内容宽度排。侧栏折叠时该值连续回到 0，胶囊随之回到整屏居中。
    //
    // 结构必须分两层：外层只管定位，**玻璃材质只给内层胶囊**。
    val railInset = LocalRailContentInset.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = railInset)
            .padding(bottom = bottomPadding)
            .height(GlassNavigationBarDefaults.Height),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(GlassNavigationBarDefaults.Height)
                .then(capsuleModifier),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * 编辑底栏条目在 [MgFloatingGlassAction] 上该用的宽度修饰。
 *
 * 竖屏：`weight(1f)`，各条目均分整行；宽屏：不加修饰，由条目自己按 [MgFloatingGlassAction]
 * 里的 80dp 定宽，胶囊宽度 = 条目数 × 80dp（对标小米相册横屏编辑栏）。
 */
@Composable
internal fun RowScope.editBarActionWidth(): Modifier =
    if (rememberIsRailWideScreen()) Modifier else Modifier.weight(1f)

/**
 * 编辑底栏的下沿距屏幕底边 —— [MgFloatingGlassBar]（定位）与 [MgEditBottomBarContainer]（升降行程）
 * 共用这一个真值，两处口径不会漂移。
 *
 * 宽屏：对标小米相册横屏编辑栏实测的 24.9dp（取 25dp），与 mini 播放器位置无关。
 * 竖屏：进入二级页后 mini 播放器的下沿（[LocalMiniPlayerBottomOffset]，已含导航条，勿再加
 * navigationBarsPadding）再上移 4dp。
 */
@Composable
internal fun editBarBottomPadding(): Dp =
    if (rememberIsRailWideScreen()) {
        EditBarWideBottomPadding
    } else {
        LocalMiniPlayerBottomOffset.current + 4.dp
    }

/** 横屏编辑底栏的下沿距屏幕底边（对标小米相册实测 24.9dp，见 [MgFloatingGlassBar]）。 */
private val EditBarWideBottomPadding = 25.dp

/**
 * 悬浮玻璃胶囊底栏里的**单个动作**（图标 + 小字标签），结构与按压反馈照搬媒体查看页
 * 的底栏条目：图标在上、12sp 标签在下，背后垫一颗「滑块形状」的胶囊 —— 常驻透明，
 * 按压时按官方 GlassNavigationIndicator 同款「滑块压下去」反馈（fill 渐入 + 缩放）。
 *
 * @param progress 非空时在图标外圈画进度环
 * @param contentColor 图标/文字颜色（按 [MgFloatingGlassBar] 的明暗档给）
 */
@Composable
internal fun MgFloatingGlassAction(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
    progress: Float? = null,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f)
    // 宽屏下每项等宽 80dp：对标小米相册横屏编辑栏（按钮等距 224px = 79.6dp，见 MgFloatingGlassBar）。
    // 竖屏仍按均分撑满，不加宽度约束。判据与 MgFloatingGlassBar 同一个函数，两边不会错配。
    val isWide = rememberIsRailWideScreen()
    Box(
        modifier = modifier
            .then(if (isWide) Modifier.width(80.dp) else Modifier)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            // 滑块纵向内缩 = IndicatorPaddingVertical（3dp），与首页底栏一致
            .padding(vertical = GlassNavigationBarDefaults.IndicatorPaddingVertical),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val indicatorHeightPx = with(density) {
            (GlassNavigationBarDefaults.Height - GlassNavigationBarDefaults.IndicatorPaddingVertical * 2)
                .toPx()
        }
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) glassPressScale(indicatorHeightPx, density.density) else 1f,
            animationSpec = if (pressed) GlassMotion.pressDown() else GlassMotion.pressUp(),
            label = "floatingBarIndicatorPress",
        )
        val indicatorFill by animateColorAsState(
            targetValue = if (pressed) GlassNavigationBarDefaults.indicatorPressedColor() else Color.Transparent,
            animationSpec = if (pressed) GlassMotion.navPressEnter() else GlassMotion.navPressExit(),
            label = "floatingBarIndicatorFill",
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(CircleShape)
                .drawBehind { drawRect(indicatorFill) },
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 尺寸对齐首页底栏（GlassNavigationBarDefaults 反编译取值）：
                // IconSize = 25dp、LabelSize = 11sp、LabelSpacing = 0dp。
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(GlassNavigationBarDefaults.IconSize)
                )
                if (progress != null) {
                    RoundedRectProgressIndicator(
                        progress = progress,
                        color = tint,
                        strokeWidth = 2.5.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = label,
                fontSize = with(LocalDensity.current) { GlassNavigationBarDefaults.LabelSize.toSp() },
                color = tint,
                maxLines = 1,
            )
        }
    }
}

/**
 * 编辑底栏的进出场外壳（2026-12-12 用户「编辑底栏我看现在是没有任何动画的，你要做上升和
 * 下降动画，并且伴随和 mini 播放器进入退出一样的模糊渐变效果」）。
 *
 * 与搜索态收起 mini / 底栏用的是**同一个** [dockFadeBlur]（HomeScreen 里那个）：
 *  · 进度 0 → 1 = 退场：50px 模糊 + 缩到 0.72 + 淡出；进场则反向。
 *  · 另加一段位移：从底栏自身高度下方升起 / 降回，即用户说的「上升和下降」。
 * 用 updateTransition 驱动，进出对称；两条曲线（几何 400ms SearchModeEasing、
 * 模糊 150ms 线性）与搜索态逐参数一致，所以观感和 mini 播放器的收放是同一套。
 *
 * @param visible 是否显示编辑底栏
 * @param modifier 外层定位（调用方 align 到底部即可；上下留白已含在 [MgFloatingGlassBar] 内）
 */
@Composable
internal fun MgEditBottomBarContainer(
    visible: Boolean,
    backdrop: LayerBackdrop?,
    lightContent: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val transition = androidx.compose.animation.core.updateTransition(visible, label = "editBottomBar")
    // 几何进度（位移 + 缩放）：与搜索 dock 同一条 400ms 曲线。
    // 语义同 dockFadeBlur：0 = 完全显示，1 = 完全退场。
    val exit by transition.animateFloat(
        transitionSpec = {
            androidx.compose.animation.core.tween(
                durationMillis = 400,
                easing = com.sennagiapp.mgaide.ui.search.SearchModeEasing,
            )
        },
        label = "editBottomBarGeometry",
    ) { if (it) 0f else 1f }
    // 模糊浓度：退场立即起糊；进场延迟 100ms 再从糊到清（等底栏先落位，与搜索 dock 同层次）
    val blur by transition.animateFloat(
        transitionSpec = {
            androidx.compose.animation.core.tween(
                durationMillis = 150,
                delayMillis = if (targetState) 100 else 0,
                easing = androidx.compose.animation.core.LinearEasing,
            )
        },
        label = "editBottomBarBlur",
    ) { if (it) 0f else 1f }
    // 退场跑完才移出组合，避免动画中途内容消失
    if (exit >= 0.999f) return

    val density = LocalDensity.current
    // 上升 / 下降的行程：底栏自身高度 + 底部留白，从完全在屏幕外升到位。
    // 底部留白必须与 [MgFloatingGlassBar] 用的是同一个真值，否则行程会多出 / 少掉一截。
    val risePx = with(density) {
        (GlassNavigationBarDefaults.Height + editBarBottomPadding()).toPx()
    }
    // 缩放锚点的横向位置（2026-12-13 用户「感觉是从左下出现的，有左侧栏的时候你要从避开
    // 左栏之后的居中位下方出现」）。
    //
    // dockFadeBlur 画在**整屏宽**的定位层上（它在 fillMaxWidth 之前），缩放默认绕该层中线；
    // 而带左侧栏时胶囊在「避开侧栏后的内容区」居中，位于该层中线的右侧 —— 于是缩放中心
    // 落在胶囊左侧，看起来就像从左下角冒出来。
    //
    // 胶囊中心 x = inset + (W - inset) / 2，折成本层宽度的比例即 0.5 + inset / (2W)。
    // inset 随侧栏展开度连续变化，所以用 lambda 在绘制期实时取，不触发重组合。
    val railInsetPx = with(density) { LocalRailContentInset.current.toPx() }
    MgFloatingGlassBar(
        backdrop = backdrop,
        lightContent = lightContent,
        // ⚠️ 位移用 offset { }（布局阶段），**不能用 graphicsLayer**：
        // dockFadeBlur 要求整条链上只有它自己那一层离屏层，再多一层 graphicsLayer
        // 就会把向外扩散的模糊按节点边界裁掉（见 dockFadeBlur 的注释）。
        modifier = modifier
            .offset { IntOffset(0, (risePx * exit).roundToInt()) }
            .dockFadeBlur(
                progress = { exit },
                blurPx = { 50f * blur },
                scale = { 1f - 0.28f * exit },
                originY = 1f,
                originX = { w -> 0.5f + railInsetPx / (2f * w) },
            ),
        content = content,
    )
}

/**
 * 顶栏槽位内容的交叉淡入（2026-12-12 用户「顶栏的标题和图标的切换要加入渐变动画，不要生硬切」）。
 *
 * miuix 的 GlassTopAppBar 只对「大标题 ↔ 小标题」做动画，navigationIcon / actions 这两个
 * 槽位里的内容一换就是硬切。这里用 AnimatedContent 让旧内容淡出、新内容淡入，
 * 并把尺寸变化动画关掉 —— 槽位里两份内容都是同规格的玻璃胶囊（44dp），
 * 关掉 SizeTransform 后过渡期间位置纹丝不动，只有图标在原地交叉淡化。
 *
 * @param itemSpacing 槽位里有**多个**按钮时它们之间的间距。
 *
 * 2026-12-13 用户「音乐收藏页的右上角按钮重叠了，搜索和排序」：这个组件是一个
 * AnimatedContent，会把传入的整组按钮包成**一个**节点。模板 actions 槽位外层那个
 * `Row(spacedBy(10.dp))` 于是只剩一个子节点，间距彻底失效 —— 搜索钮与排序钮叠在一起。
 * 所以有多个按钮的槽位要把间距传进来，在**组件内部**的那行 Row 上排开。
 * 只有一个按钮的槽位（如左侧「返回键 ↔ 关闭钮」）保持默认 0，行为不变。
 */
@Composable
internal fun MgTopBarEditCrossfade(
    editMode: Boolean,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 0.dp,
    normal: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
    editing: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    androidx.compose.animation.AnimatedContent(
        targetState = editMode,
        transitionSpec = {
            (
                androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(220, delayMillis = 60, easing = FastOutSlowInEasing)
                ) + androidx.compose.animation.scaleIn(
                    initialScale = 0.92f,
                    animationSpec = androidx.compose.animation.core.tween(220, delayMillis = 60, easing = FastOutSlowInEasing),
                )
                ) togetherWith androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(140, easing = FastOutSlowInEasing)
                )
        },
        modifier = modifier,
        label = "topBarEditCrossfade",
    ) { isEditing ->
        // 间距必须在**这一层**排：外层 Row 只看得到 AnimatedContent 这一个节点。
        androidx.compose.foundation.layout.Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(itemSpacing),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            if (isEditing) editing() else normal()
        }
    }
}

/**
 * Nexio 课程表「下载更新」弹窗同款进度条（2026-12-12 用户「下载进度条样式参考一下 NExio
 * 课程表的下载更新弹窗的进度条」），**去掉了它的锥形前缘光晕**（用户「不用加 Nexio 那个模糊特效」）。
 *
 * 规格取自 NexioUI `ProgressBar` 的反编译结果：
 *  · 轨道：深色面 `0x26FFFFFF`、浅色面 `0x14000000`；圆角 = 高度的一半。
 *  · 填充：主题色，占轨道宽度的 [progress]，圆角同轨道。
 *  · 进度变化走弹簧（Nexio 用 stiffness≈39.5 的软弹簧，这里取同一手感的临界阻尼）。
 */
@Composable
internal fun MgDownloadProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.primary,
    trackColor: Color? = null,
    height: Dp = 8.dp,
) {
    val fraction = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = 1f,
            stiffness = 400f,
        ),
        label = "downloadProgressBar",
    )
    val dark = com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()
    val track = trackColor ?: if (dark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

@Composable
internal fun EditActionBar(
    selectedCount: Int,
    onFavorite: () -> Unit,
    onDownload: () -> Unit,
    floating: Boolean,
    miuixBackdrop: LayerBackdrop?,
    blurColors: BlurColors?,
    modifier: Modifier = Modifier
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = 64.dp
    val useBlur = LocalAdvancedMaterialEnabled.current && Build.VERSION.SDK_INT >= 33 && miuixBackdrop != null && blurColors != null
    val shape = if (floating) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .then(if (floating) Modifier.wrapContentWidth() else Modifier.fillMaxWidth())
            .then(if (floating) Modifier else Modifier.height(barHeight + navBarPadding))
            .then(
                if (useBlur) {
                    Modifier.textureBlur(backdrop = miuixBackdrop!!, shape = shape, colors = blurColors!!)
                } else {
                    Modifier.clip(shape).background(if (floating) MiuixTheme.colorScheme.surfaceContainer else MiuixTheme.colorScheme.background)
                }
            )
    ) {
        if (!floating) {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        }
        Row(
            modifier = Modifier
                .then(
                    if (floating) Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    else Modifier.fillMaxWidth().height(barHeight).align(Alignment.TopCenter)
                ),
            horizontalArrangement = Arrangement.spacedBy(if (floating) 28.dp else 0.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditActionButton(
                icon = MgaideIcons.Favorites,
                label = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
                enabled = selectedCount > 0,
                onClick = onFavorite,
                modifier = if (floating) Modifier else Modifier.weight(1f).height(barHeight)
            )
            EditActionButton(
                icon = MgaideIcons.Download,
                label = tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                enabled = selectedCount > 0,
                onClick = onDownload,
                modifier = if (floating) Modifier else Modifier.weight(1f).height(barHeight)
            )
        }
    }
}

@Composable

internal fun EditActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (enabled) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceContainerVariant
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        // 圆形 miuix 按压反馈（clip 成圆，套住图标与文字）
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .pressable(
                    interactionSource = interactionSource,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, color = tint)
        }
    }
}

@Composable

internal fun LibraryBulkActionBar(
    enabled: Boolean,
    onAddToFavorites: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MiuixTheme.colorScheme.surface,
        modifier = modifier
            .height(44.dp)
            .width(if (onDelete == null) 140.dp else 190.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val buttonColor = if (enabled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant
            val textColor = if (enabled) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainerVariant

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(buttonColor)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onAddToFavorites() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
                        tint = textColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (onDelete != null) {
                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(44.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(buttonColor)
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
                        tint = textColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable

internal fun SearchTabSelector(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabCount = tabs.size.coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MiuixTheme.colorScheme.surface,
        modifier = modifier
            .height(44.dp)
            .width(if (tabCount == 2) 168.dp else 210.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / tabCount
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "searchTabIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .offset(x = indicatorOffset)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.primary)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedIndex == index
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        label = "searchTabTextColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun SearchResultsContent(
    searchResults: List<MusicItem>,
    searchListState: LazyListState,
    viewModel: MusicViewModel,
    onSortClick: () -> Unit,
    searchSelectedTabIndex: Int,
    onSearchTabSelect: (Int) -> Unit,
    searchTabs: List<String>,
    searchQuery: String,
    showSearchTabs: Boolean = true,
    showSortButton: Boolean = true,
    showEditButton: Boolean = true,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem, List<MusicItem>) -> Unit,
    groupByPinned: Boolean = false,
    // 注意：[groupByPinned] 自 2026-12-13 起不再有任何效果（收藏置顶功能已移除），保留参数只为兼容调用方签名。
    listTopPadding: Dp = 0.dp,
    headerInList: Boolean = false,
    editModeExternal: Boolean? = null,
    selectedKeysExternal: Set<String>? = null,
    onToggleSelectExternal: ((MusicItem) -> Unit)? = null,
    onMoreClick: ((MusicItem, List<MusicItem>) -> Unit)? = null
) {
    val previewState by viewModel.previewState.collectAsState()
    val previewProgress by viewModel.previewProgress.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val currentDownloadItem by viewModel.currentDownloadItem.collectAsState()
    val downloadedFiles by viewModel.downloadedFiles.collectAsState()
    val context = LocalContext.current
    val materialTabIndex = searchTabs.lastIndex
    val canEdit = searchSelectedTabIndex != materialTabIndex
    var isEditMode by rememberSaveable(searchSelectedTabIndex) { mutableStateOf(false) }
    var selectedKeys by remember(searchSelectedTabIndex) { mutableStateOf<Set<String>>(emptySet()) }

    // 外部编辑态覆盖：收藏页搜索复用主列表 isDetailEditMode / 选中集 / 切换逻辑时使用
    val effectiveIsEditMode = editModeExternal ?: isEditMode
    val effectiveSelectedKeys = selectedKeysExternal ?: selectedKeys
    val effectiveOnToggleSelect: (MusicItem) -> Unit = onToggleSelectExternal ?: { item ->
        val k = item.stableKey()
        selectedKeys = if (selectedKeys.contains(k)) selectedKeys - k else selectedKeys + k
    }

    val selectedItems = remember(searchResults, effectiveSelectedKeys) {
        if (effectiveSelectedKeys.isEmpty()) {
            emptyList()
        } else {
            searchResults.filter { effectiveSelectedKeys.contains(it.stableKey()) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // 排序/编辑头部行：headerInList=false 时固定在列表上方；headerInList=true 时作为 LazyColumn 首项
        // 随列表滚动（供悬浮模糊顶栏场景使用，让列表内容能滚到顶栏后方采样）。
        val headerRow: @Composable () -> Unit = {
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
                val canSort = !effectiveIsEditMode
                if (showSortButton) Surface(
                    onClick = {
                        if (effectiveIsEditMode) {
                            if (selectedItems.isEmpty()) {
                                Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                            } else {
                                selectedItems.forEach { item ->
                                    viewModel.downloadMusicWithProgress(context, item) {}
                                }
                                Toast.makeText(context, tr("已添加 ${selectedItems.size} 个下载任务", ja = "${selectedItems.size} 件のダウンロードを追加しました", en = "Added ${selectedItems.size} downloads", hk = "已加入 ${selectedItems.size} 個下載任務"), Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            onSortClick()
                        }
                    },
                    enabled = true,
                    shape = CircleShape,
                    color = if (isEditMode) MiuixTheme.colorScheme.primary.copy(alpha = 0.15f) 
                             else if (canSort) MiuixTheme.colorScheme.surface 
                             else MiuixTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isEditMode) Icons.Filled.CloudDownload else Icons.Filled.SortByAlpha,
                            contentDescription = if (isEditMode) "Download" else "Sort",
                            modifier = Modifier.size(22.dp),
                            tint = if (isEditMode) MiuixTheme.colorScheme.primary 
                                 else if (canSort) MiuixTheme.colorScheme.onSurface 
                                 else MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (isEditMode && canEdit) {
                        LibraryBulkActionBar(
                            enabled = selectedItems.isNotEmpty(),
                            onAddToFavorites = {
                                if (selectedItems.isEmpty()) {
                                    Toast.makeText(context, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), Toast.LENGTH_SHORT).show()
                                } else {
                                    selectedItems.forEach { item ->
                                        if (!viewModel.isFavorite(item)) {
                                            viewModel.toggleFavorite(item)
                                        }
                                    }
                                    isEditMode = false
                                    selectedKeys = emptySet()
                                    Toast.makeText(context, tr("收藏成功", ja = "お気に入りに追加しました", en = "Added to favorites", hk = "收藏成功"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    } else {
                        if (showSearchTabs) {
                            SearchTabSelector(
                                tabs = searchTabs,
                                selectedIndex = searchSelectedTabIndex,
                                onSelect = onSearchTabSelect
                            )
                        }
                    }
                }

                val editEnabled = canEdit
                if (showEditButton) Surface(
                    onClick = {
                        if (effectiveIsEditMode) {
                            isEditMode = false
                            selectedKeys = emptySet()
                        } else {
                            isEditMode = true
                        }
                    },
                    enabled = editEnabled,
                    shape = CircleShape,
                    color = if (editEnabled) MiuixTheme.colorScheme.surface else MiuixTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (effectiveIsEditMode) Icons.Rounded.Close else AppIcons.List,
                            contentDescription = if (isEditMode) "Close" else "Edit",
                            modifier = Modifier.size(if (isEditMode) 20.dp else 22.dp),
                            tint = if (editEnabled) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }
        }
        }
        if (!headerInList && (showSortButton || showEditButton || showSearchTabs)) {
            headerRow()
        }

        Box(modifier = Modifier.weight(1f).bounceOverscroll().scrollEndHaptic()) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (searchQuery.isBlank()) {
                            Text(
                                text = tr("搜索歌曲、UP主、素材", ja = "曲・投稿者・素材を検索", en = "Search songs, creators, assets", hk = "搜尋歌曲、UP主、素材"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            ) {
                                val nullDrawable = remember(context) {
                                    try {
                                        val source = android.graphics.ImageDecoder.createSource(context.resources, R.drawable.null_state)
                                        android.graphics.ImageDecoder.decodeDrawable(source) { _, _, _ -> }
                                    } catch (_: Throwable) {
                                        null
                                    }
                                }
                                var emptyGifPlayed by remember { mutableStateOf(false) }
                                if (nullDrawable != null) {
                                    AndroidView(
                                        factory = { ctx ->
                                            android.widget.ImageView(ctx).apply {
                                                setImageDrawable(nullDrawable)
                                            }
                                        },
                                        modifier = Modifier.size(120.dp),
                                        update = {
                                            if (!emptyGifPlayed && nullDrawable is android.graphics.drawable.AnimatedImageDrawable && !nullDrawable.isRunning) {
                                                nullDrawable.repeatCount = 0
                                                nullDrawable.start()
                                                emptyGifPlayed = true
                                            }
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = tr("无结果", ja = "結果なし", en = "No results", hk = "冇結果"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = searchListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 120.dp + navBarPadding, top = listTopPadding)
                    ) {
                        if (headerInList && (showSortButton || showEditButton || showSearchTabs)) {
                            item(key = "searchHeader") {
                                headerRow()
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // 2026-12-13：收藏搜索的「置顶分组」随收藏置顶功能一并移除，
                        // 结果统一走下方普通列表（置顶/其余不再分组）。
                        items(
                            count = searchResults.size,
                            key = { index ->
                                searchResults[index].stableKeyWithIndex(index)
                            },
                            contentType = { if (searchSelectedTabIndex == 2) "material_item" else "recommendation_item" }
                        ) { index ->
                            val item = searchResults[index]
                            if (searchSelectedTabIndex == 2) {
                                val isPreviewing = previewState == item.url
                                val isDownloading = downloadState == ShareButtonState.Downloading && currentDownloadItem == item
                                val isDownloadSuccess = downloadState == ShareButtonState.Success && currentDownloadItem == item
                                
                                val expectedFileName = remember(item.title, item.artist) { viewModel.getFileName(item) }
                                val expectedBaseName = remember(expectedFileName) { expectedFileName.removeSuffix(".mp3") }
                                
                                val isDownloaded = remember(downloadedFiles, expectedFileName) {
                                     downloadedFiles.any { fileItem ->
                                        val name = fileItem.tips ?: fileItem.url?.let { path -> java.io.File(path).name }
                                        name == expectedFileName || (
                                            !expectedBaseName.isBlank() &&
                                                name != null &&
                                                name.startsWith(expectedBaseName) &&
                                                name.endsWith(".mp3")
                                            )
                                    }
                                }

                                MaterialItemCard(
                                    item = item,
                                    index = index + 1,
                                    isPreviewing = isPreviewing,
                                    progress = if (isPreviewing) previewProgress else 0f,
                                    isDownloading = isDownloading,
                                    isDownloadSuccess = isDownloadSuccess,
                                    downloadProgress = if (isDownloading) downloadProgress else 0f,
                                    isDownloaded = isDownloaded,
                                    onDownloadClick = { 
                                        runCatching {
                                            if (!isDownloaded) {
                                                viewModel.downloadMusicWithProgress(context, item) {}
                                            }
                                        }.onFailure {
                                            it.printStackTrace()
                                        }
                                    },
                                    onPlayClick = {
                                        item.url?.let { viewModel.playPreview(it) }
                                    },
                                    onCardClick = { 
                                        // No action requested
                                    }
                                )
                            } else {
                                val key = item.stableKey()
                                val isSelected = effectiveSelectedKeys.contains(key)
                                RecommendationItem(
                                    item,
                                    { clickedItem ->
                                        if (effectiveIsEditMode) {
                                            effectiveOnToggleSelect(clickedItem)
                                        } else {
                                            onMusicClick(clickedItem, searchResults)
                                        }
                                    },
                                    { clickedItem ->
                                        if (effectiveIsEditMode) {
                                            effectiveOnToggleSelect(clickedItem)
                                        } else {
                                            onLongClick(clickedItem, searchResults)
                                        }
                                    },
                                    onMoreClick = { item -> onMoreClick?.invoke(item, searchResults) },
                                    isEditMode = effectiveIsEditMode,
                                    isSelected = isSelected,
                                    onToggleSelect = {
                                        if (effectiveIsEditMode) {
                                            effectiveOnToggleSelect(item)
                                        }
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
