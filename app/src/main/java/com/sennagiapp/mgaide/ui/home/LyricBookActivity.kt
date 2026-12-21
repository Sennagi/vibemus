package com.sennagiapp.mgaide.ui.home

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import com.sennagiapp.mgaide.ui.theme.MgaideIcons









import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color.Companion.Black
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.theme.rememberDynamicColorEnabledState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Request

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.PI
import kotlin.math.abs
import top.yukonga.miuix.kmp.icon.MiuixIcons




import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.interaction.MutableInteractionSource
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPressScale




import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.squircle.squircleClip
import com.sennagiapp.mgaide.ui.components.BottomBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
import com.sennagiapp.mgaide.ui.components.solidGlassFallbackColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.ui.i18n.tr

@OptIn(ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun LyricBookViewer(
    title: String,
    urls: List<String>,
    startIndex: Int,
    pageTitles: List<String>?,
    verticalMode: Boolean,
    detailFields: Map<String, String>,
    sourceXhsUrl: String?,
    sourceLink: String?,
    onBack: () -> Unit,
    /** 共享元素起点（被点缩略图的窗口矩形；null = 无飞行，直接显示） */
    srcRect: android.graphics.RectF? = null,
    /**
     * 起点缩略图自身的旋转角（度）。卡片歪着显示时必须传
     * （曲库 playfulGridItemModifier 给每张卡随机 ±6°），
     * 否则飞行起点是正的、与斜着的卡片对不上。
     */
    srcRotation: Float = 0f,
    /**
     * 起点控件的圆角半径（px）。缩略图带圆角时必须传：
     * 形变窗口从"缩略图圆角"渐变到方形（全屏），点开/关闭都不会出现
     * "方形与圆角硬切"的接缝。0 = 方形（不处理）。
     */
    srcCornerRadius: Float = 0f,
    /**
     * 视频的预览图（列表里那张封面）。动态壁纸这类"视频页"打开/关闭都用它做飞行，
     * 播放器只在两端出现 —— 见 VideoPagerPlayer 的说明。
     */
    posterUrl: String? = null,
) {
    // 长文模式（漫画 / 文章）现在是**真实子页面**：openMediaViewer 把它压进主导航栈
    //（与图片搜索页同一套 NavDisplay + MiuixDefault 转场，进入/退出都由主导航播）。
    // 之前在这里套临时 NavDisplay（MiuixSlideIn）的方案已删 —— 它的下层是空占位，
    // 转场时底下真实页面纹丝不动，观感永远不像子页面。
    LyricBookViewerBody(
        title = title,
        urls = urls,
        startIndex = startIndex,
        pageTitles = pageTitles,
        verticalMode = verticalMode,
        detailFields = detailFields,
        sourceXhsUrl = sourceXhsUrl,
        sourceLink = sourceLink,
        onBack = onBack,
        srcRect = srcRect,
        srcRotation = srcRotation,
        srcCornerRadius = srcCornerRadius,
        posterUrl = posterUrl,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun LyricBookViewerBody(
    title: String,
    urls: List<String>,
    startIndex: Int,
    pageTitles: List<String>?,
    verticalMode: Boolean,
    detailFields: Map<String, String>,
    sourceXhsUrl: String?,
    sourceLink: String?,
    onBack: () -> Unit,
    srcRect: android.graphics.RectF? = null,
    srcRotation: Float = 0f,
    srcCornerRadius: Float = 0f,
    posterUrl: String? = null,
) {
    // ⚠️ 初始必须是 false：AnimatedVisibility 的 enter 动画只在 false→true 翻转时播放，
    // 初始 true 会让顶栏/底栏在首帧就生硬出现（没有淡入）。飞行结束后置 true 触发淡入。
    var barsVisible by remember { mutableStateOf(false) }
    var currentScale by remember { mutableFloatStateOf(1f) }
    var lastScale by remember { mutableFloatStateOf(1f) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val httpClient = remember { AppHttp.client }
    val author = detailFields["author"].orEmpty()
    val pid = detailFields["pid"].orEmpty()

    var shareState by remember { mutableStateOf(ShareButtonState.Idle) }
    var saveState by remember { mutableStateOf(ShareButtonState.Idle) }
    var saveProgress by remember { mutableFloatStateOf(0f) }
    var showDetailSheet by remember { mutableStateOf(false) }

    // ── 共享元素飞行状态（移植 MG Club ForumImageViewerScreen）──
    // enter: 0 = 缩略图形状，1 = 全屏居中；dragOffset: 下拉丢回手势位移
    val flight = remember { ViewerFlightState() }
    // 入参是 android.graphics.RectF（便于调用方从 View 直接拿），内部统一转成 Compose Rect
    val composeSrcRect = remember(srcRect) {
        srcRect?.let { Rect(it.left, it.top, it.right, it.bottom) }
    }
    var pageAspects by remember(urls) { mutableStateOf(mapOf<Int, Float>()) }
    // 视频页预览图的比例（视频页不经过 ViewerZoomableImage，pageAspects 永远是 0）
    var posterAspectPx by remember { mutableFloatStateOf(0f) }
    /**
     * 是否走共享元素飞行（缩略图 → 全屏的形变）。
     *
     * **长文模式（verticalMode）一律不走**：那种页面是一列长图，
     * 不存在"从某张缩略图长出来"的语义，用普通子页面式的淡入更自然
     *（图库的漫画、文章推荐都属于这一类）。
     */
    val useSharedElementFlight = composeSrcRect != null && !verticalMode
    var aspectSettled by remember(composeSrcRect) { mutableStateOf(composeSrcRect == null) }
    var dismissing by remember { mutableStateOf(false) }
    // 当前"被查看器取走"的那张缩略图（它的原位是空白的）。
    // 离开起始页时要把它立刻放回去 —— 见翻页 effect。
    var hiddenThumbUrl by remember { mutableStateOf<String?>(null) }
    val enterSettled = remember(flight.enter) { derivedStateOf { flight.enter.value >= 0.999f } }

    // ── 顶栏/底栏毛玻璃（对齐 MG Club ForumImageViewerScreen）──
    // ── 白天/夜间配色 ──
    // 白天：栏显示时整页白底；栏收起时变黑（专注看图的沉浸态）。
    // 夜间：始终黑，不随栏显隐变（避免夜里白屏刺眼）。
    val isNightMode = com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()
    // 横屏：不显示底栏，底栏那几个动作挪到顶栏右侧（纯图标、不带文字）
    val isLandscape = LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // ── 屏幕方向控制（2026-12-05 用户「右侧加 UnlockOutline / FlipRight」，小米图库同款）──
    // 系统自动旋转开着（方向锁关）→ 显示 UnlockOutline：点击变 LockOutline，
    //   此时即使系统不锁定屏幕方向，应用也不随设备旋转（SCREEN_ORIENTATION_LOCKED 锁当前方向）。
    // 系统方向锁定（自动旋转关）→ 显示 FlipRight（镜面翻转成小米官方的朝向）：
    //   点一下强制把查看器转到另一个方向（竖 ↔ 横）。
    // 退出查看器一律归还系统方向（requestedOrientation 复位 UNSPECIFIED）。
    val hostActivity = context as? Activity
    // 系统自动旋转开关（ACCELEROMETER_ROTATION：1 = 方向未锁，0 = 已锁定）。查看器打开时读一次。
    val systemAutoRotate = remember {
        try {
            android.provider.Settings.System.getInt(
                context.contentResolver,
                android.provider.Settings.System.ACCELEROMETER_ROTATION,
                0,
            ) == 1
        } catch (_: Exception) {
            false
        }
    }
    // 仅当系统允许旋转时有意义：true = LockOutline 生效（应用锁在当前方向）
    var viewerOrientationLocked by remember { mutableStateOf(false) }
    LaunchedEffect(viewerOrientationLocked) {
        hostActivity?.requestedOrientation = if (systemAutoRotate && viewerOrientationLocked) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            hostActivity?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // 下拉/归位期间**沿用开始那一刻的底色**，不做任何强制切换：
    // 当前是白就白着淡出，当前是黑就黑着淡出。
    // （之前写死 `|| isDragDismissing` 会强制切白 —— 于是"点一下收起栏变黑后再下拉"
    //   会先闪白再淡出；反过来如果去掉这项，又会把"白底下拉"变成黑。）
    // 正确做法是捕获快照，见 onDismissDragStart / dismissViewer。
    // ⚠️ 初值必须跟"打开后的实际底色"一致（白天白 / 夜间黑），不能写死 false：
    // 预测性返回是"先进入拖拽态（isDragDismissing=true → 立即读 dragBgWhite），
    // 再在松手时调用 dismissViewer"。如果初值是 false，松手那一刻就会从
    // 真实的白底瞬间翻成黑底 —— 也就是"松手时闪一下"的那一帧。
    // 正常路径（下拉/关闭）本来就会在开始时捕获，这里只保证兜底值是对的。
    var dragBgWhite by remember { mutableStateOf(!isNightMode) }
    /**
     * 用户**主动**点过画面切换过顶栏/底栏没有。
     *
     * 底色判据要用它区分两种情况：
     * - 还没点过（初始展示阶段，含入场动画刚结束那几帧）→ 按"栏要显示"处理 → 白天白底；
     * - 点过且收起了栏 → 才是"沉浸态" → 黑底。
     *
     * 之前只看 `barsVisible`，而它在入场 effect 末尾才置 true，
     * 中间几帧 enter 已是 1、栏还没出现 → 黑幕翻黑（截图那一帧）。
     */
    var userToggledBars by remember { mutableStateOf(false) }
    // 拖拽/关闭一开始就置 true：期间不再根据 barsVisible 去 show/hide 系统状态栏，
    // 实现"下拉前显示就显示、不明显就不显示"。
    var statusBarFrozen by remember { mutableStateOf(true) }
    val isDragDismissing = flight.dragDistance > 0f || dismissing
    // ⚠️ 入场阶段（栏还没淡入时）也要按"白天 = 白底"走，否则白天打开会是一段黑幕渐变。
    // ⚠️ 而且 entrance 判据**必须在绘制期读** `flight.enter.value`：
    // 它是个 Animatable，值变化不会让这里写的 `val` 失效 ——
    // 之前把它算成组合期常量，结果 enteringNow 恒为 false，黑幕一直是黑，
    // 于是"打开那一下背景全黑一次"。改成函数，在 drawBehind 里调用。
    // ⚠️ 入场判据不能只看 enter < 0.999：
    // enter 冲到 1 之后、barsVisible 被置 true 之前，中间还有若干帧
    //（`barsVisible = true` 是在入场 effect 末尾才写的，隔着一次重组）。
    // 那几帧里 enter 已经是 1、栏又还没出现 —— 判据落空，黑幕瞬间翻黑，
    // 就是截图那一帧"图片铺满、没有栏、背景全黑"的来源。
    //
    // 正确判据：**本次打开还没有被用户"点一下收起栏"之前**，底色都是白（白天）。
    // 用一个只增不减的标志表达：用户第一次点击切换栏之前 = 仍在"初始展示"阶段。
    fun enteringNow(): Boolean =
        !dismissing && flight.dragDistance <= 0f && !userToggledBars

    fun whiteImmersionNow(): Boolean = !isNightMode && (
        if (isDragDismissing) dragBgWhite else (barsVisible || enteringNow())
    )

    // 诊断日志：确认配色判据在真机上到底取了什么值（只在值变化时打，不刷屏）
    var lastLoggedImmersion by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Boolean?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { whiteImmersionNow() }.collect { v ->
            if (lastLoggedImmersion != v) {
                lastLoggedImmersion = v
                android.util.Log.i(
                    "MediaViewer",
                    "immersion=$v night=$isNightMode bars=$barsVisible " +
                        "toggled=$userToggledBars enter=${flight.enter.value} " +
                        "dismissing=$dismissing drag=${flight.dragDistance}",
                )
            }
        }
    }

    // 供组合期逻辑（栏配色等）使用的快照值
    val whiteImmersion = whiteImmersionNow()

    // 栏的配色只在**栏可见时**更新：栏退出淡出的那一小段保持最后一次的配色，
    // 避免"白色 → 隐藏"时先闪一帧黑色栏再淡出（AnimatedVisibility 的 exit 期间
    // barsVisible 已经是 false，若直接读 whiteImmersion 就会翻黑）。
    // 初值取"白天 = 白"：栏会在入场结束后立刻以白底淡入，
    // 若初值是 false（黑），首帧的 backdrop 底座 / 栏配色是黑的，就会在
    // 白底渐变末尾闪一下黑。夜间仍是黑，两种模式首帧都与最终配色一致。
    var barStyleWhite by remember { mutableStateOf(!isNightMode) }
    LaunchedEffect(whiteImmersion, barsVisible) {
        if (barsVisible) barStyleWhite = whiteImmersion
    }
    // 栏内前景色：白底时用深色，黑底时用白色
    val barForeground = if (barStyleWhite) Color(0xFF1A1A1A) else Color.White

    // ⚠️ 白天**保留高斯模糊**：需求是"颜色叠加在模糊结果之上"，不是纯色半透明。
    // （之前为修"发灰"把白天模糊整个关掉，方向错了 —— 发灰的真正原因是
    //  混合色的 alpha 只有 0.55，深色图透过太多；把它提高到接近不透明即可。）
    val useBlur = LocalAdvancedMaterialEnabled.current && Build.VERSION.SDK_INT >= 33
    // ⚠️ backdrop 的底座色必须跟随页面底色：
    // 它先在采样层铺一层底色、再画内容；之前硬编码 Color.Black，
    // 白天页面虽已改成白底，模糊采样出来的仍然是"黑底 + 图"，
    // 栏透上去就发暗（表现为"白背景下顶栏底栏仍然透黑"）。
    val backdropBaseColor = if (barStyleWhite) Color.White else Color.Black
    // ⚠️ 2026-12-19 用户「放大的过渡态看不到压暗底层了，取而代之的是白色背景。在升级 miuix
    // 版本之前是好的，现在坏了而已」：rc06 的 `layerBackdrop` 节点**不再**像 beta03 那样
    // `drawContent()` 直接上屏、另录一份给模糊采样；而是把「backgroundColor + 内容」整层录进
    // GraphicsLayer 再 drawLayer 上屏（LayerBackdropNode.draw → defaultRecordBlock：先
    // `drawRect(backgroundColor)` 再 drawContent）。于是这里传的不透明白底色会被画到屏幕上，
    // 入场飞行途中图片还没铺满的区域就是一整块白，盖住了底下的页面 —— 过渡层不再是半透的。
    // 修法：**飞行途中不铺底色**（Color.Unspecified → 不画），底层页面透出来叠上黑幕才是压暗；
    // 落地后（enter 到 1）再切成实际底色，这时图片已铺满、黑幕已不透明，切换被完全遮住。
    // 用 derivedStateOf 只在「落地」布尔翻转时重组一次，不跟着 enter 每帧重组。
    //
    // 2026-12-19 追加「不过预测性返回的时候还是没有透出底层」：预测性返回 / 下拉关闭走的是
    // 拖拽通道（dragDistance 增大），`enter` 全程停在 1 不回落 —— 只看 enter 的话底色要等到
    // 归位动画才开始撤，整个跟手期间底层仍被白盖着。所以「正在拖拽/关闭」也要算进不铺底色：
    // 拖拽一起步就撤，此刻黑幕 alpha 还是 1（dp = 0），撤掉被完全遮住；随手指移动黑幕按
    // dragDistance 淡出，底层页面跟着透出来，与入场飞行是同一套层次。
    val showBackdropBase by remember {
        derivedStateOf { flight.enter.value >= 0.999f && flight.dragDistance <= 0f && !dismissing }
    }
    val backdropBaseColorForLayer = if (showBackdropBase) backdropBaseColor else Color.Unspecified
    // 这个 lambda 是**每次绘制**时执行的（不是组合期一次），所以能读到最新的 backdropBaseColor，
    // 白/黑切换时不需要重建 backdrop。
    val backdrop: LayerBackdrop? = if (useBlur) {
        rememberLayerBackdrop(backgroundColor = backdropBaseColorForLayer)
    } else null
    val barBlurColors: BlurColors? = if (useBlur) BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(
                // 2026-12-05 用户「之前做了颜色区别于背景的优化，现在不用区别了，去掉」：
                // 之前白天 0xFFF7F7F7@0.55 / 夜间 0x141414@0.55 把栏染得与背景有区分，
                // 现在整条染色归零 —— 栏就只是一层纯模糊，颜色完全交给背后的画面。
                Color.Transparent,
                BlurBlendMode.SrcOver,
            )
        ),
        brightness = 0f, contrast = 1f, saturation = 1f,
    ) else null
    val barModifier: Modifier = if (useBlur && backdrop != null) {
        Modifier.textureBlur(backdrop = backdrop, shape = RectangleShape, colors = barBlurColors!!)
    } else {
        Modifier.background(
            // 无模糊降级（低版本/材质关闭）：白天用同色调的白色半透明兜底
            if (barStyleWhite) Color.White.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.55f)
        )
    }

    val safeUrls = remember(urls) { urls.map { it.trim() }.filter { it.isNotBlank() } }
    val initialPage = remember(safeUrls, startIndex) {
        startIndex.coerceIn(0, (safeUrls.size - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { if (verticalMode) 1 else safeUrls.size.coerceAtLeast(1) }
    )
    val currentUrl = if (verticalMode) safeUrls.firstOrNull().orEmpty() else safeUrls.getOrNull(pagerState.currentPage).orEmpty()

    // ⚠️ 不在首次组合就显示 bars（否则飞入动画还没开始栏就出现了）。
    // 这里只负责**翻页时**恢复显示，判据用 enterSettled（入场动画真的播完了）：
    // 用"首次组合"哨兵是错的 —— 它只挡得住第一次执行，而 pager 初始布局时
    // currentPage 可能再变一次（例如非 0 起始页 settle），第二次就会把 bars 提前点亮，
    // 表现为"有时候动画还没开始，顶栏底栏已经出现了"。
    LaunchedEffect(pagerState.currentPage) {
        if (enterSettled.value) {
            barsVisible = true
        }
        // ── 离开起始页：起始页那张缩略图**立刻显示回来** ──
        // 不还的话它会一直空白到关闭那一刻，而当前页大概率没有对应缩略图
        //（走"中心淡化消失"），于是观感成了"一个在中间消失、一个在空白处突然出现"。
        // 还回来是安全的：归位飞行永远只飞向**当前页**那张，
        // 起始页那块矩形之后不会再被使用（关闭时 page != initialPage 也只会查注册表）。
        if (pagerState.currentPage != initialPage && hiddenThumbUrl != null) {
            clearHiddenThumb()
            hiddenThumbUrl = null
        }
        currentScale = 1f
        lastScale = 1f
        shareState = ShareButtonState.Idle
        saveState = ShareButtonState.Idle
        saveProgress = 0f
        showDetailSheet = false
    }

    // 入场飞行：等原图宽高比回填（超时则走兜底淡入），再 340ms 飞到全屏
    LaunchedEffect(composeSrcRect, initialPage) {
        if (useSharedElementFlight) {
            // 最多等 150ms 拿比例（点击时已预热解码，正常几帧内就到）；拿不到走兜底淡入
            var waited = 0L
            while ((pageAspects[initialPage] ?: 0f) <= 0f && waited < 150L) {
                delay(16L)
                waited += 16L
            }
            if ((pageAspects[initialPage] ?: 0f) <= 0f) {
                android.util.Log.i("MediaViewer", "enter-flight aspect timeout, fallback fade")
            }
            aspectSettled = true
        }
        // ⚠️ 起飞这一刻才隐藏原位缩略图（不能更早）：比例就绪 → 原位让位 → 同一帧开飞，
        // 三者同步，避免"点击先闪白、随后才放大"的空窗期。
        // 长文模式不走飞行，列表里的缩略图就不用让位（让了反而会多一个空白闪动）。
        if (useSharedElementFlight) {
            hiddenThumbUrl = safeUrls.getOrNull(initialPage)
            hideThumbForViewer(hiddenThumbUrl)
        }
        // ── 入场：冲出屏幕一点，再**单调**回到正常尺寸（两段 tween）──
        // enter 是"缩略图→全屏"的路径进度：>1 表示沿同一条放大轨迹继续往外冲。
        // ⚠️ 视频页（VideoPagerPlayer）用 enter 驱动形变窗口，所以这条回弹对视频同样生效。
        //
        // ⚠️ 不用 spring：欠阻尼弹簧的回落会越过目标再回来（缩过头再弹回去），
        // 多出一段"多回来一点"的尾巴 —— 正是要避免的。改成显式两段：
        //   第一段 0 → OVERSHOOT（快速冲出，减速收尾）
        //   第二段 OVERSHOOT → 1（平滑收回，单调不越过 1）
        // 两段都用 tween，时长可控、回程绝不越过 1。
        //
        // ⚠️ 顶栏/底栏**立刻**显示，不再等飞行播完：
        // 之前是"飞完全程才淡入栏"，而栏和图片是两回事 —— 图片在飞、栏就应该在。
        // 视频页尤其明显：它的首帧要等解码，若再压着栏不放，会先看到一段"什么都没有"。
        // 现在栏与飞行同时开始（栏自己有 200ms 淡入），落地时它已经在位。
        barsVisible = true
        flight.enter.animateTo(
            targetValue = ENTER_OVERSHOOT,
            animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing),
        )
        flight.enter.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        )
    }

    // ── 系统状态栏：跟随"点一下切换栏显隐"，但下拉/关闭期间冻结 ──
    // 规则：下拉前状态栏是显示的，下拉过程中就一直显示；下拉前是隐藏的，就一直隐藏。
    // 不在拖拽/归位时刻意去 show/hide，避免中途状态栏突兀地进出。
    //
    // ⚠️ 长文模式与图片/视频**完全同一套规则**（不再"进入即隐藏"）：
    // 进入时状态栏保持原样（不会自己收起来），只有用户点一下画面收起栏时
    // 状态栏才跟着收起 —— 这就是"沉浸"，而不是"打开就隐藏"。
    //
    // ⚠️ 分成两个 effect：
    // - LaunchedEffect 跟随显隐（被 statusBarFrozen 拦住）；
    // - DisposableEffect(Unit) 只在**离开查看器**时恢复，避免栏一收起就 show 再 hide 闪一下。
    val insetsView = LocalView.current
    fun applyStatusBarVisible(visible: Boolean) {
        val window = insetsView.context.findActivityOrNull()?.window ?: return
        // ⚠️ 用 window.decorView 而不是 Compose 的 View 构造控制器：
        // 与全屏弹幕那套一致，避免在 NavDisplay 子页面里拿到的窗口/insets 源不一致。
        val controller = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
        if (visible) {
            controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        } else {
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        }
    }
    val wantStatusBarVisible = barsVisible
    // ⚠️ 状态栏只在**用户主动点画面切栏**时才跟随（userToggledBars 由三处 onTap 置 true）。
    // 入场阶段 barsVisible 会从 false 变成 true，但那只是"栏淡入"，不是用户意图 ——
    // 此时若按 wantStatusBarVisible 去 show()，就会看到"打开时状态栏重新滑下来"。
    // 需求是：打开那一刻状态栏什么样就保持什么样，入场全程不碰它。
    // post 到挂载之后执行：子页面刚被 push 时 View 可能还没 attach，
    // 那一刻的 WindowInsetsController 拿不到有效窗口，调用会静默失败。
    LaunchedEffect(wantStatusBarVisible, userToggledBars) {
        if (!statusBarFrozen && userToggledBars) {
            val v = insetsView
            v.post { applyStatusBarVisible(wantStatusBarVisible) }
        }
    }
    DisposableEffect(Unit) {
        onDispose { applyStatusBarVisible(true) }
    }

    // 顶栏顶部留白**固定**为"状态栏可见时的高度"，**永不变化**：
    // - 跟随收缩 → 状态栏消失时 inset 归零，顶栏被顶上去（上升动画）；
    // - 在"栏显示时"重新赋值 → 那一刻 inset 可能还是 0，之后才变成真实高度，
    //   padding 从 0 加回去 → 顶栏往下降一下（下降动画）。
    // 状态栏高度是常量，所以只记录非零值并保持住，两种情况都不会再动。
    // ⚠️ 长文模式与图片/视频**用同一个固定值**：顶栏高度恒定，
    // 不会因为状态栏显隐（点一下收起栏）而变高变矮。
    val rawStatusTop = androidx.compose.foundation.layout.WindowInsets.statusBars
        .asPaddingValues().calculateTopPadding()
    var statusTopPad by remember { mutableStateOf(rawStatusTop) }
    LaunchedEffect(rawStatusTop) {
        if (rawStatusTop > statusTopPad) statusTopPad = rawStatusTop
    }

    // 归位/中心淡化用到的密度：虚拟落点"往上抬 30dp"要在组合期换算成 px
    val density = LocalDensity.current
    val centerFadeLiftPx = with(density) { 30.dp.toPx() }

    // 关闭：先把图片缩回缩略图原位（黑幕同步淡出），再真正出栈
    // @param keepDrag true = 保留当前拖拽位移，从**当前位置**接着归位
    //   （预测性返回/下拉松手就是这种情况：手指已经把图推走了，不能先复位再飞）
    fun dismissViewer(keepDrag: Boolean = false) {
        if (dismissing) return
        // 长文模式（真实子页面）：**直接 pop**，退场转场交给主导航播。
        // ⚠️ 之前这里照跑 300ms 归位动画，但长文模式早已不自绘任何位移/缩放，
        // 那段动画什么都不画、纯粹空等；等完才 onBack() → pop → 主导航再播一遍
        // 300ms 退场，两段串行 ≈ 一秒 —— 这就是"返回要等一秒钟"。
        if (!useSharedElementFlight) {
            // 先把状态栏还回去再 pop：此时查看器还满屏盖着，转场一开始就已经是
            // "状态栏在位"的正常布局，不会在退场途中露出补偿出来的空白条。
            applyStatusBarVisible(true)
            onBack()
            return
        }
        // 捕获"当前底色"作为淡出颜色：
        // - 普通返回（未拖拽）：取当前 barsVisible；
        // - 下拉/预测性返回：位移已经开始，底**色**应在拖拽开始时捕获过了
        //  （onDismissDragStart / PredictiveBack 的 started 分支）。
        //   ⚠️ 但这里再兜一次底：若因为时序问题没捕获到，
        //   `dragBgWhite` 的初值（= !isNightMode）就是正确值，不会翻黑。
        if (flight.dragDistance <= 0f) {
            dragBgWhite = !isNightMode && barsVisible
        }
        // 关闭期间冻结系统状态栏：下拉前什么样就保持什么样
        statusBarFrozen = true
        // 但归位动画一开始就把状态栏**还回去**：导航容器已对状态栏显隐做了位移补偿
        //（NavDisplay 上的 stableStatusBarTop），恢复它不会带动底下任何页面；
        // 若等到 onDispose 才 show，会看到"查看器已经没了、状态栏才滑进来"。
        applyStatusBarVisible(true)
        dismissing = true
        barsVisible = false
        // 记下松手瞬间的黑幕透明度作为归位起点，避免"先跳回全黑、再淡出"：
        // ⚠️ 参考长度必须与拖拽中的黑幕公式**完全一致**（min(w,h)*0.35）：
        // 之前这里用 height*0.35，而拖拽中用 min(w,h)*0.35 —— 预测性返回是横推，
        // dragDistance 按 width 算，两个参考一换算，松手瞬间黑幕透明度会跳变
        //（白天 = 白底猛地回弹一下，看起来就像"闪一下白色遮罩"）。
        val scrimRef = if (flight.size.height > 0f && flight.size.width > 0f) {
            minOf(flight.size.height, flight.size.width) * 0.35f
        } else {
            0f
        }
        val dragFade = if (scrimRef > 0f) {
            (flight.dragDistance / scrimRef).coerceIn(0f, 1f)
        } else {
            0f
        }
        flight.dismissScrimStart = minOf(flight.enter.value, 1f - dragFade)
        coroutineScope.launch {
            val page = pagerState.currentPage
            val pageUrl = safeUrls.getOrNull(page)
            // ── 归位目标 = **当前页**那张图的缩略图 ──
            // 左右滑过之后再关闭，要飞回"当下这张"的原位，而不是打开时那张。
            // 起始页优先用点击瞬间直传的矩形（最准，且不受列表可能的滚动影响）；
            // 其余页查缩略图注册表 —— 查看器打开期间底下列表不动，登记的就是它现在的真实位置。
            fun lookupThumb(u: String?): Rect? = u?.let { ViewerThumbRectRegistry.rectOf(it) }
            val direct = if (page == initialPage) composeSrcRect else null
            val resolved = direct ?: lookupThumb(pageUrl)
            val vw = flight.size.width.toFloat()
            val vh = flight.size.height.toFloat()
            // 目标矩形必须在视口内才能当落点，否则会飞向屏幕外
            val inViewport = resolved != null && rectInViewport(resolved, flight.origin, flight.size)
            // ⚠️ 飞回去的落点用**预览图真正画出来的那块**（见 ViewerThumbRectRegistry 的 contentRect）：
            // 视频页打开时飞的是列表里那张预览图（Crop，比例可能不是卡片比例），
            // 用卡片矩形当落点会让"落地瞬间"尺寸/位置对不上 —— 表现就是
            // "松手后遮罩凭空消失、然后预览图才出现"，中间少了一段连续的收拢。
            val contentRect = if (inViewport) ViewerThumbRectRegistry.contentRectOf(pageUrl) else null
            val targetRect = contentRect ?: resolved
            val home: Rect = if (targetRect != null) {
                targetRect
            } else {
                // 兜底：屏幕中心偏上、缩到 30%（配合末段淡出 = "在中间淡化消失"）
                // 中心点 = 屏幕中心 − CENTER_FADE_UP_RATIO × 屏高 − 30dp：
                // 原本的 8% 偏置 + 本轮再往上抬的 10%（视觉重心高一点更自然，
                // 居中会显得压在内容上）。
                val cx = flight.origin.x + vw / 2f
                val cy = flight.origin.y + vh / 2f - vh * CENTER_FADE_UP_RATIO - centerFadeLiftPx
                val w = vw * 0.3f
                val h = vh * 0.3f
                Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
            }
            // ⚠️ 视频页先判定，别去等 pageAspects：
            // 那套比例是 ViewerZoomableImage 回填的，视频页永远为 0，
            // 一旦进到下面那段等待就会**真等满 300ms** —— 松手后画面停半拍才归位，
            // 这就是"下拉顿一下"的直接来源。
            val isVideoPage = isVideoUrl(pageUrl.orEmpty())
            val effectiveAspect = if (isVideoPage) posterAspectPx else pageAspects[page] ?: 0f
            // 只有图片页、且比例未回填时才短等解码（刚滑过去就关的边界情况）
            if (!isVideoPage && effectiveAspect <= 0f) {
                withTimeoutOrNull(300L) {
                    snapshotFlow { pageAspects[page] ?: 0f }.first { it > 0f }
                }
            }
            val aspectReady = (if (isVideoPage) posterAspectPx else pageAspects[page] ?: 0f) > 0f
            flight.dismissTarget = home.takeIf { effectiveAspect > 0f }
            // 落点是不是"这张图自己的真实缩略图"：
            // · 是 → 正常飞回原位，不淡出；
            // · 不是（该图在视口外 / 列表里根本没有它）→ 末段淡出，
            //   也就是需求里的"没有归位时在中间淡化消失"。
            // 起始页用的是点击瞬间直传的矩形，本身就已经是那张图的真实位置，
            // 不再要求注册表里还留着它（列表可能已经把它 dispose 掉了）。
            val ownRealRect = lookupThumb(pageUrl)?.takeIf {
                rectInViewport(it, flight.origin, flight.size)
            }
            val landsOnOwnThumb = (page == initialPage && composeSrcRect != null) || ownRealRect != null
            flight.dismissFadeOut = flight.dismissTarget != null && !landsOnOwnThumb
            // 归位目标控件的圆角：只认"这张图自己的真实缩略图"的登记值，
            // 虚拟落点（中心淡化）按方形处理
            flight.dismissCornerRadiusPx = if (landsOnOwnThumb) {
                ViewerThumbRectRegistry.cornerRadiusOf(pageUrl)
            } else {
                0f
            }
            // 飞回去的那张要在列表里让位：把"被取走"的缩略图换成当前页这张
            //（起始页那张随之恢复可见，与关闭后应有的样子一致）。
            if (ownRealRect != null && useSharedElementFlight) hideThumbForViewer(pageUrl)
            // 拖拽量（两个轴）若不归零，translation 会带上它，把归位终点拖偏 ——
            // 表现为"下滑丢回对不上、系统返回却正常"。
            // 用 enter 的每帧回调同步归零：按**原始**位移衰减（阻尼由 setRawDrag 统一换算），
            // 两条动画始终同步，且归位过程中图片的"缩小"也一起平滑回到 1。
            val dragStartX = flight.rawDragX
            val dragStartY = flight.rawDragOffset            // ⚠️ 等一帧再开跑：dismissTarget / dismissFadeOut 是 state 写入，
            // 要让 Pager 里的图先重组看到新矩形。几何是在绘制期读的，晚一帧不会露黑帧；
            // 少了这一帧就会"首帧无路径" —— 缩回动画整段没有落点。
            withFrameNanos { }
            // ── 分两步，不叠加 ──
            // 放大状态下按返回：**先**把缩放快速复原到 1 倍（这一步只动缩放，黑幕不动），
            // 再开始归位飞行。同时跑的话"缩放收回"和"飞回缩略图"两个形变叠在一起，
            // 轨迹看着糊；分开之后各自清楚，总时长仍控制在 0.5s 内。
            if (currentScale > 1.01f) {
                flight.zoomReset.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = ZOOM_RESET_MILLIS, easing = FastOutSlowInEasing),
                )
            }
            // 关闭时长按状态分档：长文模式是"整页滑出"，给够 miuix 转场的时长；
            // 中心淡化给它多一点时间看清"收缩 + 淡出"；正常归位有明确落点，180ms 够利索。
            val dismissMillis = when {
                !useSharedElementFlight -> 300
                flight.dismissFadeOut -> 240
                else -> 180
            }
            // 位移与归位飞行**并行**、同一时长：
            // - 位移用 LinearEasing（不做二次缓动，避免"卡半空"）；
            // - enter 用归位自己的缓动。
            // 两者同帧启动、同帧结束，所以松手位置就是归位起点，中间不会先弹回中间。
            val dragJob = if (dragStartX != 0f || dragStartY != 0f) {
                coroutineScope.launch {
                    val p = Animatable(1f)
                    p.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = dismissMillis,
                            easing = LinearEasing,
                        ),
                    ) {
                        flight.setRawDrag(dragStartX * value, dragStartY * value)
                    }
                }
            } else null
            flight.enter.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = dismissMillis,
                    easing = LinearOutSlowInEasing,
                ),
            )
            dragJob?.join()
            flight.setRawDrag(0f, 0f)
            // 归位动画播完了才恢复列表里的原缩略图：图片"放回去"的同时空位补上，
            // 中途不能提前恢复（否则归位飞行期间原位会先出现一张，看着像两张）。
            com.sennagiapp.mgaide.ui.home.clearHiddenThumb()
            onBack()
        }
    }

    // 系统返回键 / 返回手势（**只在图片/视频的共享元素飞行页注册**）：
    // - 开启预测性返回时：走 PredictiveBackHandler，侧拉过程实时驱动同一套拖拽位移；
    // - 未开启时：退化成普通 BackHandler，直接播归位飞行再关。
    // ⚠️ 长文模式是主导航栈里的真实子页面，这里**不能**再注册返回：
    // 它自己会抢走系统返回，而长文模式早已不自绘拖拽形变 —— 手势过程毫无反馈、
    // 松手后还要空等，且主导航自带的预测性返回转场完全无法生效。
    val predictiveBack = com.sennagiapp.mgaide.ui.theme
        .rememberPredictiveBackEnabledState().value
    if (useSharedElementFlight) {
        if (predictiveBack) {
        androidx.activity.compose.PredictiveBackHandler(enabled = !dismissing) { backEvent ->
            val screenWidth = flight.size.width.toFloat().takeIf { it > 0f } ?: 1f
            val screenHeight = flight.size.height.toFloat().takeIf { it > 0f } ?: 1f
            var started = false
            // 起点：用于把触摸坐标换算成"手指实际走了多远、朝哪个方向"
            var originX = 0f
            var originY = 0f
            var haveOrigin = false
            try {
                backEvent.collect { event ->
                    if (!started) {
                        started = true
                        // 与下拉**完全同一套**开场：捕获当前底色 → 冻结状态栏 → 收起栏。
                        // AnimatedVisibility 的 exit(fadeOut 160ms) 会负责淡出，
                        // 所以预测性返回期间顶栏底栏是淡出的，不是硬切。
                        statusBarFrozen = true
                        dragBgWhite = !isNightMode && barsVisible
                        barsVisible = false
                        // 侧拉的起点在屏幕边缘：按 swipeEdge 定初始 X，Y 用触摸点
                        originX = if (event.swipeEdge ==
                            androidx.activity.BackEventCompat.EDGE_RIGHT
                        ) screenWidth else 0f
                        originY = event.touchY
                        haveOrigin = true
                    }
                    // ⚠️ 跟手指的真实方向走，而不是"只按进度做水平平移"：
                    // 系统只给 progress(0..1) 和 touchX/touchY，用「当前触摸点 − 起点」
                    // 就是手指真实位移向量。斜着划时画面也斜着跟，和下拉开同一条规则。
                    val dx = if (haveOrigin) event.touchX - originX else 0f
                    val dy = if (haveOrigin) event.touchY - originY else 0f
                    // progress 兜底：个别版本 touchX 不连续时用它至少保证有水平位移
                    val fallback = event.progress.coerceIn(0f, 1f) * screenWidth
                    val useTouch = kotlin.math.abs(dx) > 2f || kotlin.math.abs(dy) > 2f
                    if (useTouch) {
                        // 侧拉以水平为主：把竖直分量按手势比例压一部分，
                        // 避免轻微上下抖动导致画面上下乱跳
                        val dampedY = dy * 0.35f
                        flight.setRawDrag(dx, dampedY)
                    } else {
                        val sign = if (event.swipeEdge ==
                            androidx.activity.BackEventCompat.EDGE_RIGHT
                        ) -1f else 1f
                        flight.setRawDrag(sign * fallback, 0f)
                    }
                }
                // 推过阈值松手 → 从**当前位置**继续归位（不先复位再飞）
                dismissViewer(keepDrag = true)
            } catch (cancel: CancellationException) {
                // 中途取消 → 回弹到原位（与下拉不到阈值同一套曲线）
                val startX = flight.rawDragX
                val startY = flight.rawDragOffset
                barsVisible = true
                statusBarFrozen = false
                coroutineScope.launch {
                    val p = Animatable(1f)
                    p.animateTo(
                        targetValue = 0f,
                        animationSpec =
                            tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    ) {
                        flight.setRawDrag(startX * value, startY * value)
                    }
                    flight.setRawDrag(0f, 0f)
                }
            }
        }
    } else {
        androidx.activity.compose.BackHandler(enabled = !dismissing) { dismissViewer() }
    }
    }

    // ── 分享 / 保存：竖屏底栏与横屏顶栏共用同一份逻辑，只在这里写一次 ──
    fun shareCurrent() {
        val urlToShare = currentUrl
        val isVideo = isVideoUrl(urlToShare)
        val baseName = "${author}_${pid}".trim('_').ifBlank { if (isVideo) "video" else "image" }
        coroutineScope.launch {
            shareState = ShareButtonState.Downloading
            runCatching {
                val (uri, mimeType) = downloadMediaToMediaStore(
                    context = context,
                    httpClient = httpClient,
                    url = urlToShare,
                    baseName = baseName,
                    onProgress = {}
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri("media", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (context !is Activity) shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(
                    Intent.createChooser(shareIntent, if (isVideo) tr("分享视频", ja = "動画を共有", en = "Share video", hk = "分享影片") else tr("分享图片", ja = "画像を共有", en = "Share image", hk = "分享圖片"))
                )
                shareState = ShareButtonState.Success
                delay(1200)
            }.onFailure {
                shareState = ShareButtonState.Idle
            }
            shareState = ShareButtonState.Idle
        }
    }

    fun saveCurrent() {
        val urlToSave = currentUrl
        val isVideo = isVideoUrl(urlToSave)
        val baseName = "${author}_${pid}".trim('_').ifBlank { if (isVideo) "video" else "image" }
        coroutineScope.launch {
            saveState = ShareButtonState.Downloading
            saveProgress = -1f
            runCatching {
                downloadMediaToMediaStore(
                    context = context,
                    httpClient = httpClient,
                    url = urlToSave,
                    baseName = baseName,
                    onProgress = { p -> saveProgress = p }
                )
                saveState = ShareButtonState.Success
                saveProgress = 1f
                delay(500)
            }.onFailure {
                saveState = ShareButtonState.Idle
                saveProgress = 0f
            }
            saveState = ShareButtonState.Idle
            saveProgress = 0f
        }
    }

    // ── 下拉丢回：图片页与视频页共用同一套手势处理（原本只写在图片分支里）──
    val onViewerDragDelta: (Float, Float) -> Unit = { dx, dy ->
        flight.setRawDrag(flight.rawDragX + dx, flight.rawDragOffset + dy)
    }
    val onViewerDismissDragStart: () -> Unit = {
        // 先捕获当前底色：白就白着淡出、黑就黑着淡出，之后再把栏收起（收起本身不改底色）
        dragBgWhite = !isNightMode && barsVisible
        // 下拉期间不动系统状态栏：下拉前显示就一直显示，不显示就一直不显示
        statusBarFrozen = true
        barsVisible = false
    }
    val onViewerDismissDragEnd: (Float) -> Unit = { velocityY ->
        val h = flight.size.height.toFloat()
        // 阈值按**总位移**判定：斜推/横推拉够远也算丢回
        if (flight.dragDistance > h * 0.18f || velocityY > 2600f) {
            dismissViewer()
        } else {
            barsVisible = true
            // 回弹、没丢回：解冻系统状态栏，恢复到"跟栏显隐"的正常逻辑
            statusBarFrozen = false
            coroutineScope.launch {
                // 回弹也用原始位移做动画（经阻尼后自动同步衰减），两个轴一起收
                val startX = flight.rawDragX
                val startY = flight.rawDragOffset
                if (startX != 0f || startY != 0f) {
                    val p = Animatable(1f)
                    p.animateTo(
                        0f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    ) {
                        flight.setRawDrag(startX * value, startY * value)
                    }
                }
                flight.setRawDrag(0f, 0f)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 长文模式的"进入/退出"由主导航栈播放（真实子页面，与其它子页面同款转场）。
            // 负责，这里**不再自绘任何平移/缩放** —— 之前那段自绘就是"明显不是 miuix 转场"的来源。
            // ⚠️ 这里**不能**加 .background(Black)：那层底色不透明，
            // 会在飞行一开始就把底下的图库整页盖死，导致"图片只是在自己的黑底上飞"，
            // 看不到它是从列表里那张缩略图长出来的。
            // 黑幕完全交给下面这层随 enter 淡入的 drawBehind（与 MG Club 一致）。
            // 回填查看器容器在窗口中的原点与尺寸（共享元素几何要用）
            .onGloballyPositioned {
                flight.origin = it.positionInWindow()
                flight.size = it.size
            }
            // 黑幕：飞行期间淡入（0=全透，露出底层缩略图），下拉丢回时随进度淡出。
            // ⚠️ 一旦进入归位（dismissing），黑幕**只由 enter 驱动**：
            // 归位动画本身已表达"往回退"，此时若继续用 dragOffset 参与 minOf，
            // 两条曲线下降速度不同会互相抢值 —— 表现为"背景先突然变全黑、然后才淡出"
            // （松手瞬间 dp 接近 1 让黑幕接近透明，归位开始后 t 从 1 下降并接管，就跳黑了）。
            .drawBehind {
                val t = flight.enter.value
                // 长文模式是"整页滑动"，黑幕要**跟着页一起滑**（常驻不透明），
                // 否则滑动途中页面半透明、能看见底下的列表，就不像翻页了。
                val scrimAlpha = if (!useSharedElementFlight) {
                    1f
                } else if (dismissing) {
                    // 归位：从松手瞬间的实际黑幕值单调衰减到 0（连续，不跳黑）
                    flight.dismissScrimStart * t
                } else {
                    // 拖拽中：随手指位移淡出，按**总距离**算（斜推/横推一起淡）。
                    // ⚠️ 参考长度取"较短的边"：下拉时是 height*0.35，侧拉时若还比 height
                    // 就会几乎不淡（水平最多也就推半屏）。用 min(w,h) 让两个方向的
                    // 淡出速度观感一致。
                    val ref = minOf(size.height, size.width) * 0.35f
                    val dp = if (ref > 0f) {
                        (flight.dragDistance / ref).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    minOf(t, 1f - dp)
                }
                // 白天 + 栏可见（或仍在入场）= 白底（看图时的沉浸白）；否则黑底。
                // ⚠️ 这里必须现读状态：黑幕是每帧绘制的，组合期算好的常量会停在旧值上。
                val bg = if (whiteImmersionNow()) Color.White else Color.Black
                drawRect(bg, alpha = scrimAlpha)
            }
    ) {
        if (verticalMode) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    // 顶栏/底栏的模糊靠 backdrop 采样：竖排模式之前**漏了这一层**，
                    // 于是长图页面的顶栏底栏完全没有模糊（图片越高越明显）。
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(safeUrls) { url ->
                    if (url.isBlank()) return@items
                    var aspectRatio by remember(url) { mutableFloatStateOf(0.7f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspectRatio)
                            // 放大后要裁在本条目内，别糊到相邻图片上
                            .clipToBounds()
                    ) {
                        // 单张长图也支持双指/双击放大；未放大时不拦截手势，列表照常滚动
                        VerticalZoomableImage(
                            key = url,
                            onTap = { userToggledBars = true; statusBarFrozen = false; barsVisible = !barsVisible },
                        ) {
                            SubcomposeAsyncImage(
                                // 长图按"宽 × 长边上限"INEXACT 解码：既保比例，
                                // 又不会解出超过纹理上限的巨图（那会让模糊采样一起失效）
                                model = remember(url) { verticalImageRequest(context, url) },
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.matchParentSize()
                            ) {
                            if (painter.state is AsyncImagePainter.State.Success) {
                                val size = painter.intrinsicSize
                                if (size.width > 0f && size.height > 0f) {
                                    val ratio = size.width / size.height
                                    if (ratio.isFinite() && ratio > 0f && kotlin.math.abs(ratio - aspectRatio) > 0.01f) {
                                        SideEffect { aspectRatio = ratio }
                                    }
                                }
                                SubcomposeAsyncImageContent(modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillWidth)
                            } else {
                                Box(modifier = Modifier.matchParentSize().background(Black))
                            }
                            }
                        }
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                // 始终允许翻页：放大状态下的横向拖动由图片组件按"是否还有余量"决定拦截，
                // 它不消费（已顶到图片边缘）时事件自然落到 Pager —— 就是"碰壁后再滑才切图"。
                userScrollEnabled = true,
                // layerBackdrop：作为上方顶栏/底栏 textureBlur 的采样源（Club 同款接法）
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
            ) { page ->
                val url = safeUrls.getOrNull(page).orEmpty()
                if (url.isNotBlank()) {
                    if (isVideoUrl(url)) {
                        // 视频：降级版共享元素（缩放+平移，不做形变，原因见 VideoPagerPlayer 文档）
                        val pageSrcRect = if (page == initialPage) composeSrcRect else null
                        VideoPagerPlayer(
                            url = url,
                            onTap = { if (enterSettled.value) { userToggledBars = true; statusBarFrozen = false; barsVisible = !barsVisible } },
                            posterUrl = posterUrl,
                            srcRect = pageSrcRect,
                            srcRotation = if (page == initialPage) srcRotation else 0f,
                            viewerOrigin = flight.origin,
                            enter = flight.enter,
                            dismissing = dismissing,
                            dismissTarget = flight.dismissTarget,
                            dragOffset = flight.dragOffset,
                            dragOffsetX = flight.dragX,
                            dragDistance = flight.dragDistance,
                            onDragDelta = onViewerDragDelta,
                            onDismissDragStart = onViewerDismissDragStart,
                            onDismissDragEnd = onViewerDismissDragEnd,
                            // 预览图比例回填：视频页不经过 ViewerZoomableImage，
                            // 归位路径需要靠它判断"几何就绪"并算形变窗口
                            onPosterAspect = { a -> if (a > 0f) posterAspectPx = a },
                        )
                    } else {
                        // 共享元素：仅起始页参与飞行（其余页无缩略图起点，直接显示）
                        val pageSrcRect = if (page == initialPage) composeSrcRect else null
                        ViewerZoomableImage(
                            url = url,
                            onTap = { if (enterSettled.value) { userToggledBars = true; statusBarFrozen = false; barsVisible = !barsVisible } },
                            onScaleChanged = { scale ->
                                if (page != pagerState.currentPage) return@ViewerZoomableImage
                                currentScale = scale
                                if (scale <= 1.01f) {
                                    barsVisible = true
                                } else if (lastScale <= 1.01f) {
                                    barsVisible = false
                                }
                                lastScale = scale
                            },
                            srcRect = pageSrcRect,
                            srcRotation = if (page == initialPage) srcRotation else 0f,
                            viewerOrigin = flight.origin,
                            enter = flight.enter,
                            zoomReset = flight.zoomReset,
                            dragOffset = flight.dragOffset,
                            dragOffsetX = flight.dragX,
                            dragDistance = flight.dragDistance,
                            imageAspect = pageAspects[page] ?: 0f,
                            aspectSettled = aspectSettled,
                            isSettledPage = page == pagerState.settledPage,
                            // 只有起始页有"圆角起点"，其余页直接方形
                            srcCornerRadiusPx = if (page == initialPage) srcCornerRadius else 0f,
                            dismissCornerRadiusPx = flight.dismissCornerRadiusPx,
                            dismissTarget = flight.dismissTarget,
                            dismissing = dismissing,
                            fadeOutAtEnd = flight.dismissFadeOut,
                            // 写**原始**手指位移（两个轴），阻尼由 setRawDrag 按总距离统一施加 ——
                            // 越拖越沉、任意方向手感一致，只在这一处生效
                            onDragDelta = onViewerDragDelta,
                            onDismissDragStart = onViewerDismissDragStart,
                            onDismissDragEnd = onViewerDismissDragEnd,
                            // 原图宽高比回填（飞行几何的终点要用）
                            onAspect = { a ->
                                if (a > 0f) {
                                    pageAspects = pageAspects + (page to a)
                                }
                            },
                        )
                    }
                }
            }
        }

        // ── 顶栏：**通栏毛玻璃**（对齐 MG Club ForumImageViewer，不再是悬浮胶囊按钮）──
        // 整条 56dp 高的 bar 采样 backdrop 做 textureBlur；材质关闭/低版本回落半透明黑。
        AnimatedVisibility(
            visible = barsVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(barModifier)
                    // 用**固定**的状态栏留白，而不是 statusBarsPadding()：
                    // 后者会随系统状态栏显隐变化，栏淡出期间 inset 突然归零会把整条栏顶上去
                    // —— 那就是"顶栏有一个上升动画"。固定留白不跟随，栏就原地淡出。
                    // 长文模式与图片/视频用同一个固定留白：顶栏高度恒定，点一下收起栏也不变矮。
                    .padding(top = statusTopPad)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 返回：小米图库同款 —— 平时**只有箭头**，按压才出现圆形底（2026-12-05 用户
                    // 「未按压没有圆形背景，按压才有圆形背景出现」；之前 GlassIconButton 的玻璃面
                    // 是常驻的，不符合）。位置按官方截图实测换算（480dpi、截图 1080→1120 比例）：
                    // 箭头中心距左 ≈30dp、标题距左 ≈64dp → 44dp 按压圆 + start 8dp（中心 30dp）
                    // + Spacer 12dp（标题落在 64dp）。
                    val backInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .pressable(
                                interactionSource = backInteraction,
                                indication = MiuixIndication(barForeground),
                            )
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                onClick = { dismissViewer() },
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MgaideIcons.ChevronBackward,
                            contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                            tint = barForeground,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.ifBlank { author }.ifBlank { tr("查看", ja = "表示", en = "View", hk = "查看") },
                            color = barForeground,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subText = buildString {
                            if (author.isNotBlank() && author != title) append(author)
                            if (!verticalMode && safeUrls.size > 1) {
                                if (isNotEmpty()) append(" · ")
                                append("${(pagerState.currentPage + 1).coerceAtLeast(1)} / ${safeUrls.size}")
                            }
                        }
                        if (subText.isNotBlank()) {
                            Text(
                                text = subText,
                                color = barForeground.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // 横屏：底栏不显示，三个动作直接排到顶栏右侧（纯图标，不带文字）
                    if (isLandscape) {
                        val canShareLandscape = currentUrl.isNotBlank() &&
                            shareState != ShareButtonState.Downloading
                        ViewerTopBarAction(
                            contentColor = barForeground,
                            enabled = canShareLandscape,
                            onClick = { shareCurrent() },
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Share,
                                contentDescription = tr("分享", ja = "共有", en = "Share", hk = "分享"),
                                tint = barForeground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (currentUrl.isNotBlank()) {
                            ViewerTopBarAction(
                                contentColor = barForeground,
                                enabled = saveState == ShareButtonState.Idle,
                                progress = if (saveState == ShareButtonState.Downloading) saveProgress else null,
                                onClick = { saveCurrent() },
                            ) {
                                Icon(
                                    imageVector = MgaideIcons.Download,
                                    contentDescription = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                                    tint = barForeground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        ViewerTopBarAction(
                            contentColor = barForeground,
                            onClick = { showDetailSheet = true },
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Info,
                                contentDescription = tr("详情", ja = "詳細", en = "Details", hk = "詳情"),
                                tint = barForeground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (!sourceXhsUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(sourceXhsUrl))
                                    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Link,
                                contentDescription = tr("打开来源", ja = "元のページを開く", en = "Open source", hk = "開啟來源"),
                                tint = barForeground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    // ── 方向锁按钮（最右，小米图库同款）──
                    // 系统自动旋转开：UnlockOutline（未锁）↔ LockOutline（点一下锁住当前方向，
                    //   系统不锁也不转）。系统方向已锁：FlipRight **镜面翻转**（官方图标朝左，
                    //   miuix 原图朝右）+ 点一下强制转到另一方向。按压 = 与返回键同款圆形底。
                    // 位置实测：图标中心距右 ≈31.8dp → end 10dp + 44dp 圆（中心 32dp）。
                    val orientationInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .pressable(
                                interactionSource = orientationInteraction,
                                indication = MiuixIndication(barForeground),
                            )
                            .clickable(
                                interactionSource = orientationInteraction,
                                indication = null,
                            ) {
                                if (systemAutoRotate) {
                                    // 方向未锁：切换「应用不随设备旋转」
                                    viewerOrientationLocked = !viewerOrientationLocked
                                } else {
                                    // 系统已锁定方向：点一下强制旋转（竖 ↔ 横）
                                    val cur = context.resources.configuration.orientation
                                    hostActivity?.requestedOrientation =
                                        if (cur == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        } else {
                                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                        }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (systemAutoRotate) {
                                if (viewerOrientationLocked) MgaideIcons.LockOutline
                                else MgaideIcons.UnlockOutline
                            } else {
                                MgaideIcons.FlipRight
                            },
                            contentDescription = when {
                                systemAutoRotate && viewerOrientationLocked ->
                                    tr("解除方向锁定", ja = "方向ロックを解除", en = "Unlock orientation", hk = "解除方向鎖定")
                                systemAutoRotate ->
                                    tr("锁定屏幕方向", ja = "画面の向きをロック", en = "Lock orientation", hk = "鎖定螢幕方向")
                                else ->
                                    tr("旋转屏幕", ja = "画面を回転", en = "Rotate screen", hk = "旋轉螢幕")
                            },
                            tint = barForeground,
                            modifier = Modifier
                                .size(28.dp)
                                // FlipRight 镜面翻转成小米官方的朝向（其余图标不翻转）
                                .then(
                                    if (!systemAutoRotate) {
                                        Modifier.graphicsLayer { scaleX = -1f }
                                    } else Modifier
                                ),
                        )
                    }
                }
            }
        }

        // ── 底栏：主页底栏同款玻璃胶囊（2026-12-05 用户「底栏也要换，换成主页底栏同款」）──
        // 横屏不显示底栏：动作已经挪到顶栏右侧（纯图标）。
        // 胶囊与 mini 播放器/主页底栏同一套 glassPanel 参数（材质照搬：采样页面内容做模糊）；
        // 不做选中滑块，但每个动作背后保留滑块形状的胶囊 —— 按压时以官方
        // GlassNavigationIndicator 同款「滑块压下去」效果反馈（见 ViewerBarAction 注释）。
        AnimatedVisibility(
            visible = barsVisible && !isLandscape,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    // 2026-12-12 用户「媒体查看页的底栏可以上升 2dp」。
                    // 必须放在 navigationBarsPadding 之后：写在前面会被内层的导航条避让抵消。
                    .padding(bottom = 2.dp)
            ) {
                val capsuleRadius = GlassNavigationBarDefaults.Height / 2
                val capsuleModifier = if (useBlur && backdrop != null) {
                    Modifier.glassPanel(
                        backdrop = backdrop,
                        shape = GlassShape(capsuleRadius),
                        style = GlassDefaults.style(!barStyleWhite),
                        material = GlassNavigationBarDefaults.material(),
                        stroke = if (barStyleWhite) GlassEdgeStrokes.MiddleLight else GlassEdgeStrokes.MiddleDark,
                        shadow = MiniPlayerBarShadow,
                        shading = false,
                    )
                } else {
                    // 无模糊降级（关闭高级材质 / 低版本）：全 App 统一的关闭态实色，形状仍是胶囊。
                    Modifier
                        .squircleClip(capsuleRadius)
                        .background(solidGlassFallbackColor())
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 主页底栏同款左右边距（22dp）
                        .padding(horizontal = BottomBarHorizontalPadding)
                        .height(GlassNavigationBarDefaults.Height)
                        .then(capsuleModifier),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 分享（与旧版同一套下载+ACTION_SEND 逻辑）
                    val canShare = currentUrl.isNotBlank() && shareState != ShareButtonState.Downloading
                    ViewerBarAction(
                        modifier = Modifier.weight(1f),
                        contentColor = barForeground,
                        label = when (shareState) {
                            ShareButtonState.Downloading -> tr("准备中", ja = "準備中", en = "Preparing", hk = "準備緊")
                            ShareButtonState.Success -> tr("已分享", ja = "共有しました", en = "Shared", hk = "已分享")
                            else -> tr("分享", ja = "共有", en = "Share", hk = "分享")
                        },
                        enabled = canShare,
                        onClick = { shareCurrent() }
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Share,
                            contentDescription = tr("分享", ja = "共有", en = "Share", hk = "分享"),
                            tint = barForeground,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // 保存（带进度环，与旧版同逻辑）
                    if (currentUrl.isNotBlank()) {
                        ViewerBarAction(
                            modifier = Modifier.weight(1f),
                            contentColor = barForeground,
                            label = when {
                                saveState == ShareButtonState.Success -> tr("已保存", ja = "保存しました", en = "Saved", hk = "已儲存")
                                saveState == ShareButtonState.Downloading -> tr("保存中", ja = "保存中", en = "Saving", hk = "儲存緊")
                                else -> tr("保存", ja = "保存", en = "Save", hk = "儲存")
                            },
                            enabled = saveState == ShareButtonState.Idle,
                            progress = if (saveState == ShareButtonState.Downloading) saveProgress else null,
                            onClick = { saveCurrent() }
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Download,
                                contentDescription = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                                tint = barForeground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // 详情
                    ViewerBarAction(
                        modifier = Modifier.weight(1f),
                        contentColor = barForeground,
                        label = tr("详情", ja = "詳細", en = "Details", hk = "詳情"),
                        onClick = { showDetailSheet = true }
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Info,
                            contentDescription = tr("详情", ja = "詳細", en = "Details", hk = "詳情"),
                            tint = barForeground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

            // 2026-12-12 用户「相册页的详情弹窗也是需要像前面重构厦门页菜单弹窗一样重构一下」：
            // 原来走 [TemplateActionSheet]（左 × + 右关闭两个按钮、内容自己套 LazyColumn 加
            // heightIn + bounceOverscroll、左右零边距）。现在与首页三个「自定义」弹窗
            // （RecentSourcesSheet / AudioSectionOrderSheet）**完全同源**：
            //  · 外壳直接调 MgaideBlurBottomSheet（不再套 TemplateActionSheet 的两层）；
            //  · 左侧一颗 × 玻璃圆钮；
            //  · 列表左右各 16dp、首项 8dp、末项补 NexioUI 整卡下移量；
            //  · 每行一张独立 miuix Card（20dp 圆角、卡距 10dp）。
            // 复审：「把右侧的勾去掉」「数据只有一行却给了两行高度，调一下字体大小」
            // 「把"点击来源可打开原页面"这个副文本去掉」—— 右钮与副标题均已移除，
            // 行高改为随内容（min 56dp），字号与卡片留白按单行收口（见 DetailInfoListItem）。
            val detailStatusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val detailNavBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val rows = remember(detailFields) {
                val order = listOf("title", "author", "date", "version", "pid", "tag", "source")
                detailFields.toList()
                    .filter { it.second.isNotBlank() }
                    .sortedBy { order.indexOf(it.first).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
            }
            // 2026-12-16 用户「媒体查看页的详情弹窗没有关闭动画了」：
            // 原先外面套了 `if (showDetailSheet) { … }`，点关闭那一刻整棵弹窗子树被卸载，
            // Nexio 壳的退场动画（下降 + 淡出）根本没机会播。改为常驻组合、只驱动 show
            //（与歌曲详情弹窗 MusicActionSheetOverlay 同一做法）：show=false 后壳自己播完再停画。
            MgaideBlurBottomSheet(
                show = showDetailSheet,
                title = tr("详情", ja = "詳細", en = "Details", hk = "詳情"),
                startAction = {
                    SheetGlassIconButton(
                        onClick = { showDetailSheet = false },
                        icon = MgaideIcons.Close,
                        contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                    )
                },
                onDismissRequest = { showDetailSheet = false },
            ) {
                MiuixIndicationProvider {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mgaideSheetContentInset(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            // 与 RecentSourcesSheet 同一口径：补 NexioUI「整卡下移 状态栏 + 5dp」
                            bottom = detailStatusBar + 5.dp + detailNavBar + 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(rows) { (k, v) ->
                            val isSource = k == "source"
                            val hasLink = isSource && !sourceLink.isNullOrBlank()
                            DetailInfoListItem(
                                label = k,
                                value = v,
                                valueColor = if (hasLink) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                onValueClick = if (hasLink) {
                                    {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(sourceLink))
                                        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                } else null,
                            )
                        }
                    }
                }
            }
    }
}

/**
 * 底栏单个动作：主页底栏条目同款 —— 图标 + 文字，背后垫一颗**滑块形状**的胶囊。
 *
 * 2026-12-05 用户「不做滑块，但是保留滑块的形状，按压时要显示按压效果，
 * 官方的效果相当于是滑块压下去的效果」：
 * 胶囊常驻透明（不做选中指示），按压时按官方 [GlassNavigationIndicator] 的实现
 * 原样复刻 —— fill 渐入 indicatorPressedColor + glassPressScale 缩放，
 * 弹簧用 GlassMotion.pressDown/pressUp（该组件是 miuix internal，无法直接引用，
 * 公式与弹簧参数与源码一致）。
 *
 * 2026-12-05 用户「就当首页底栏的滑块来做，滑块多宽、什么形状，这个按压就多宽、
 * 什么形状」：首页底栏 = miuix GlassNavigationBar，滑块**填满整个条目格**
 * （条目 weight(1f) 平分宽度，滑块 = 整格宽 × (Height - 2×IndicatorPaddingVertical)
 * 的 stadium）。这里完全同构：调用方传 Modifier.weight(1f)，滑块铺满整格。
 *
 * @param progress 非空时在图标外圈画进度环（保存中）
 * @param contentColor 图标/文字颜色（白底时深色、黑底时白色）
 */
@Composable
private fun ViewerBarAction(
    label: String,
    enabled: Boolean = true,
    progress: Float? = null,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f)
    Box(
        modifier = modifier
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
        // 滑块（官方 GlassNavigationIndicator 复刻）：常驻透明 → 按压「压下去」
        val density = LocalDensity.current
        val indicatorHeightPx = with(density) {
            (GlassNavigationBarDefaults.Height - GlassNavigationBarDefaults.IndicatorPaddingVertical * 2)
                .toPx()
        }
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) glassPressScale(indicatorHeightPx, density.density) else 1f,
            animationSpec = if (pressed) GlassMotion.pressDown() else GlassMotion.pressUp(),
            label = "viewerBarIndicatorPress",
        )
        val indicatorFill by animateColorAsState(
            targetValue = if (pressed) GlassNavigationBarDefaults.indicatorPressedColor() else Color.Transparent,
            animationSpec = if (pressed) GlassMotion.navPressEnter() else GlassMotion.navPressExit(),
            label = "viewerBarIndicatorFill",
        )
        // 滑块本体：铺满整格（宽 = weight 平分的条目格宽、高 48dp），stadium 形状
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
                icon()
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
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

/**
 * 顶栏里的**纯图标**动作（横屏时底栏的三项动作挪到这里）。
 *
 * 与 [ViewerBarAction] 的区别：只有图标、没有文字标签，点击区 42dp 与返回键一致；
 * 保存中的进度环仍然保留（画在图标外圈），所以"下载进度"在横屏也看得见。
 */
@Composable
private fun ViewerTopBarAction(
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    progress: Float? = null,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(42.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
            ) { onClick() }
            .pressable(
                interactionSource = interactionSource,
                indication = MiuixIndication(contentColor),
            ),
        contentAlignment = Alignment.Center
    ) {
        icon()
        if (progress != null) {
            RoundedRectProgressIndicator(
                progress = progress,
                color = contentColor,
                strokeWidth = 2.5.dp,
                cornerRadius = 21.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DetailInfoListItem(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onValueClick: (() -> Unit)? = null
) {
    // 2026-12-12 重构相册详情弹窗（对齐首页三个「自定义」弹窗）+ 复审调整：
    // 「数据都是只有一行的，但是却给了两行的高度，所以把字体大小调整一下」——
    // 行高不固定，随内容走：56dp 是单行文字 + 上下留白的最小值（与基准弹窗行高一致）。
    // 上一版 Label / Value 同为 15sp，Label 列固定 84dp 偏挤；这版 Label 收到 14sp（次要信息），
    // Value 保持 15sp（主体信息），并把 Value 的 maxLines 从 2 收到 1 —— 单行数据不再为
    // 「可能的第二行」预留高度。
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 2026-12-12 用户「要么居中在列表里，要么缩小单个列表卡片的高度，现在在里面是偏上的」：
                // 原先写 fillMaxSize() —— LazyColumn 给的纵向约束是无限的，fillMaxSize 撑不到
                // 卡片的 56dp 最小高，行只占文字高并靠顶排布，所以文字偏上。
                // 现改为行自己承担最小高（56dp），配合 verticalAlignment 让单行文字垂直居中。
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.width(84.dp)
            )
            Text(
                text = value,
                fontSize = 15.sp,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onValueClick != null) Modifier.clickable { onValueClick() } else Modifier
            )
        }
    }
}

private suspend fun downloadMediaToMediaStore(
    context: Context,
    httpClient: OkHttpClient,
    url: String,
    baseName: String,
    onProgress: (Float) -> Unit
): Pair<android.net.Uri, String> = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).build()
    httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP ${response.code}")
        val body = response.body ?: error("Empty body")

        val mimeType = response.header("Content-Type")?.substringBefore(';')?.trim().takeIf { !it.isNullOrBlank() }
            ?: guessMediaMimeTypeFromUrl(url)
        val isVideo = mimeType.lowercase().startsWith("video/")
        val ext = guessMediaExtension(mimeType, url)
        val relativeDir = "${Environment.DIRECTORY_DOWNLOADS}/MG Aide"
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val safeBase = sanitizeDisplayName(baseName).ifBlank { if (isVideo) "video" else "image" }
        val displayName = "${safeBase}_${System.currentTimeMillis()}.$ext"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: error("Insert failed")

        try {
            val total = body.contentLength().takeIf { it > 0L }
            withContext(Dispatchers.Main.immediate) { onProgress(if (total == null) -1f else 0f) }
            resolver.openOutputStream(uri)?.use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copied = 0L
                    var lastUpdateAt = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read

                        if (total != null) {
                            val now = SystemClock.uptimeMillis()
                            if (now - lastUpdateAt >= 50L) {
                                val p = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                withContext(Dispatchers.Main.immediate) { onProgress(p) }
                                lastUpdateAt = now
                            }
                        }
                    }
                    output.flush()
                }
            } ?: error("Open output failed")

            val doneValues = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, doneValues, null, null)
            withContext(Dispatchers.Main.immediate) { onProgress(1f) }

            uri to mimeType
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}

private fun isVideoUrl(url: String): Boolean {
    val clean = url.substringBefore('#').substringBefore('?').trim().lowercase()
    return clean.endsWith(".mp4") ||
        clean.endsWith(".webm") ||
        clean.endsWith(".m4v") ||
        clean.endsWith(".mov") ||
        clean.endsWith(".mkv") ||
        clean.endsWith(".m3u8")
}

private fun sanitizeDisplayName(raw: String): String {
    val cleaned = raw.trim()
        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        .replace(Regex("\\s+"), " ")
        .trim()
    return if (cleaned.length > 80) cleaned.take(80).trim() else cleaned
}

private fun guessImageMimeTypeFromUrl(url: String): String {
    val ext = url.substringAfterLast('.', "").substringBefore('?').lowercase()
    return when (ext) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "jpg", "jpeg" -> "image/jpeg"
        else -> "image/*"
    }
}

private fun guessImageExtension(mimeType: String, url: String): String {
    return when (mimeType.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/jpeg" -> "jpg"
        else -> {
            val ext = url.substringAfterLast('.', "").substringBefore('?').lowercase()
            ext.takeIf { it in setOf("png", "webp", "gif", "jpg", "jpeg") }?.let { if (it == "jpeg") "jpg" else it } ?: "jpg"
        }
    }
}

private fun guessMediaMimeTypeFromUrl(url: String): String {
    val ext = url.substringAfterLast('.', "").substringBefore('?').lowercase()
    return when (ext) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "mkv" -> "video/x-matroska"
        "m3u8" -> "application/x-mpegURL"
        else -> guessImageMimeTypeFromUrl(url)
    }
}

private fun guessMediaExtension(mimeType: String, url: String): String {
    val lower = mimeType.lowercase()
    return when {
        lower == "video/mp4" -> "mp4"
        lower == "video/webm" -> "webm"
        lower == "video/quicktime" -> "mov"
        lower == "video/x-matroska" -> "mkv"
        lower == "application/x-mpegurl" || lower == "application/vnd.apple.mpegurl" -> "m3u8"
        lower.startsWith("image/") -> guessImageExtension(mimeType, url)
        else -> {
            val ext = url.substringAfterLast('.', "").substringBefore('?').lowercase()
            ext.takeIf { it.isNotBlank() } ?: "bin"
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
/**
 * 视频分页播放器 + **降级版共享元素飞行**。
 *
 * 为什么视频是"降级版"（只缩放+平移，没有图片那种「等边方块 → 原比例」形变）：
 * - 图片的形变靠 `clipRect` 裁一个逐渐展开的窗口，前提是**内容本身铺满容器**；
 *   视频走 ExoPlayer 的 SurfaceView/PlayerView，它的画面由播放器自己布局
 *   （RESIZE_MODE_FIT），外层 clipRect 会把黑边一起裁掉，视觉上直接破功。
 * - 视频的宽高比要等 `onVideoSizeChanged` 才知道（首帧可能还没到），
 *   飞行起点算不出准确的 F 矩形。
 *
 * 所以视频用：从缩略图矩形的**中心+缩放**线性飞到全屏（缩放起点 = 覆盖缩略图所需比例）。
 * 观感上仍是"从那张缩略图长出来"，只是没有方块展开的过程 —— 可接受，
 * 而且比完全没有动画好得多。
 *
 * @param srcRect 缩略图在查看器容器局部坐标的矩形；null = 无飞行
 * @param enter 飞行进度 0→1
 * @param viewerOrigin 查看器容器在窗口中的原点
 */
@Composable
private fun VideoPagerPlayer(
    url: String,
    onTap: () -> Unit,
    /** 视频的预览图（列表里那张封面）。打开/关闭的飞行都用它，播放器只在两端出现 */
    posterUrl: String? = null,
    srcRect: Rect? = null,
    /** 起点卡片自身的倾斜角（度）；曲库卡片歪着显示时要传，飞行途中渐变回 0 */
    srcRotation: Float = 0f,
    viewerOrigin: Offset = Offset.Zero,
    enter: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>? = null,
    /** 是否正在关闭（归位飞行） */
    dismissing: Boolean = false,
    /** 归位目标矩形（窗口坐标） */
    dismissTarget: Rect? = null,
    /** 下拉丢回：跟手位移/缩放（与图片页同一套状态，见 ViewerFlightState） */
    dragOffset: Float = 0f,
    dragOffsetX: Float = 0f,
    dragDistance: Float = 0f,
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onDismissDragStart: () -> Unit = {},
    onDismissDragEnd: (velocityY: Float) -> Unit = { _ -> },
    /** 预览图比例回填（视频页不经过 ViewerZoomableImage，宿主要靠它判断几何是否就绪） */
    onPosterAspect: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var firstFrameReady by remember(url) { mutableStateOf(false) }
    // 预览图的比例：形变窗口的终点 F 要用（拿不到就先不裁剪）
    var posterAspect by remember(url) { mutableFloatStateOf(0f) }
    // 视频真实宽高（Fit 与飞行几何都要用）
    var videoWidth by remember(url) { mutableIntStateOf(0) }
    var videoHeight by remember(url) { mutableIntStateOf(0) }
    // 抓帧前必须让播放器窗口真正绘制过一帧，否则拿到黑/空画面。
    var surfaceSized by remember(url) { mutableStateOf(false) }

    LaunchedEffect(url) {
        player.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
        player.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameReady = true
            }
        })
        player.prepare()
        player.playWhenReady = true
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    val t = enter?.value ?: 1f
    val target = if (dismissing) dismissTarget else srcRect
    // ⚠️ 覆盖层的比例**必须在绘制期读状态**，不能提前算成 val。
    // 之前 `overlayAspect` 是组合期的普通值，而它要等图片/视频尺寸到位才变成非 0 ——
    // 于是"内容已经画出来、比例还没生效"的那一帧，裁剪判断不成立 → 整层按原尺寸
    // 铺满屏幕，就是截图里那一帧"没有顶栏底栏、像缩略图裁切"的全屏画面。
    // 改成函数：在 drawWithContent / graphicsLayer 里调用，读的是最新状态。
    // 顺序：视频比例优先（它就是这一页真正的内容比例）→ 预览图比例。
    fun overlayAspectNow(): Float = when {
        videoWidth > 0 && videoHeight > 0 -> videoWidth.toFloat() / videoHeight.toFloat()
        posterAspect > 0f -> posterAspect
        else -> 0f
    }

    // 什么时候露出真视频：**首帧就绪即可**，不再等飞行结束。
    //
    // ⚠️ 之前是 `t >= 0.999f` 才露，结果飞行全程飞的是"占位块/预览图"这一层，
    // 飞完才硬切成视频 —— 观感上就比图片页**多出一层**（图片页飞的直接就是图片本身）。
    // TextureView 是能被 Compose 正常缩放/裁剪的普通图层，完全可以**从第一帧就参与飞行**：
    // 它自己就是那张"图"，形变窗口、覆盖缩放、过冲、回弹全都作用在它身上，
    // 与图片页（AsyncImage）完全同构，不再有额外一层。
    val revealVideo = firstFrameReady

    // 覆盖层只在**首帧还没到**时兜底（此时视频还没有画面可飞）。
    // 首帧一到立刻撤掉，飞行改由视频自己承担。
    var coverSwapDone by remember(url) { mutableStateOf(false) }
    LaunchedEffect(firstFrameReady) {
        if (firstFrameReady) {
            withFrameNanos { }
            coverSwapDone = true
        } else {
            coverSwapDone = false
        }
    }

    // ① 打开时先把预览图预热好再播动画：预览图没就绪就起飞，
    //    中间会露出"黑幕 + 透明位图"的一帧 —— 这就是点开后闪的那一下。
    LaunchedEffect(posterUrl) {
        val p = posterUrl ?: return@LaunchedEffect
        enqueuePosterPreload(context, p)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 预览图/遮罩按**图片那套形变窗口**飞行：窗口从缩略图矩形逐边展开成 Fit 矩形，
            // 缩放用同一个"覆盖缩放 k(t)"，与图片页完全一致。
            .drawWithContent {
                // ⚠️ 比例**在绘制期现读**（不能用在组合期算好的常量）：
                // 预览图/遮罩刚到位那一帧，组合期拿到的可能还是 0，
                // 于是整层按原尺寸铺满屏幕 —— 就是"点击瞬间闪一帧全屏"。
                val aspect = overlayAspectNow()
                // 比例未知 ⇒ 什么都别画（宁可空一帧，也不能整屏铺一张图）
                if (aspect <= 0f) return@drawWithContent
                // ⚠️ 过冲段（t>1）**不裁剪**：窗口是容器内的矩形，把放大后的画面
                // 裁进一个"最多等于容器"的窗口里，永远画不到屏幕外 ——
                // 那正是"公式有过冲、画面却只往里收"的成因。过冲时整帧绘制，
                // 让 graphicsLayer 的放大自然冲出屏幕。与图片页同一套判定。
                val overshoot = t > 1f
                var clip: Rect? = null
                if (!overshoot && target != null && t < 1f && size.width > 0f && size.height > 0f) {
                    val local = Rect(
                        target.left - viewerOrigin.x,
                        target.top - viewerOrigin.y,
                        target.right - viewerOrigin.x,
                        target.bottom - viewerOrigin.y,
                    )
                    val g = flightGeometry(t, local, size.width, size.height, aspect)
                    clip = Rect(g.windowLeft, g.windowTop, g.windowRight, g.windowBottom)
                    // ⚠️ 裁剪窗口必须跟随拖拽平移 + dragScale 缩放：
                    // graphicsLayer 里画面带着 (dragOffsetX, dragOffset) 位移、又按 dragScale 缩小，
                    // 窗口若不同步，画面会出窗被切 —— 就是"下拉飞回去的过程被裁剪"。
                    // 先围绕窗口中心按同一比例缩放，再同步平移，画面在窗口内始终完整对齐。
                    // （与 ViewerZoomableImage 里那段保持完全一致。）
                    if (dragOffset != 0f || dragOffsetX != 0f) {
                        val ds = dragScale(dragDistance, size.height)
                        if (ds != 1f) {
                            val cx = (clip.left + clip.right) / 2f
                            val cy = (clip.top + clip.bottom) / 2f
                            val hw = clip.width / 2f * ds
                            val hh = clip.height / 2f * ds
                            clip = Rect(cx - hw, cy - hh, cx + hw, cy + hh)
                        }
                        clip = Rect(
                            clip.left + dragOffsetX,
                            clip.top + dragOffset,
                            clip.right + dragOffsetX,
                            clip.bottom + dragOffset,
                        )
                    }
                }
                val window = clip
                if (window != null) {
                    clipRect(window.left, window.top, window.right, window.bottom) {
                        this@drawWithContent.drawContent()
                    }
                } else {
                    drawContent()
                }
            }
            .graphicsLayer {
                val aspect = overlayAspectNow()
                // ⚠️ 上界必须是 1.15（不是 1f）：入场过冲段 `t` 会短暂 >1（峰值约 1.01），
                // flightGeometry 对 t>1 是**线性外推** —— 缩放略大于 1、窗口外扩，
                // 也就是"沿放大路径再往外冲一下再收回"。写成 t < 1f 就把整段过冲跳过了，
                // 视频页因此一直没有图片那种结尾回弹。
                // （与 ViewerZoomableImage 里同一个上界，两处行为保持一致。）
                val g = if (target != null && aspect > 0f && t < 1.15f &&
                    size.width > 0f && size.height > 0f
                ) {
                    val local = Rect(
                        target.left - viewerOrigin.x,
                        target.top - viewerOrigin.y,
                        target.right - viewerOrigin.x,
                        target.bottom - viewerOrigin.y,
                    )
                    flightGeometry(t, local, size.width, size.height, aspect)
                } else null
                // 下拉丢回：跟手缩小 + 位移（与图片页一致）
                val ds = dragScale(dragDistance, size.height)
                val s = (g?.scale ?: 1f) * ds
                scaleX = s
                scaleY = s
                translationX = (g?.translationX ?: 0f) + dragOffsetX
                translationY = (g?.translationY ?: 0f) + dragOffset
                rotationZ = srcRotation * (1f - t.coerceIn(0f, 1f))
            }
            // 下拉丢回：单指、向下为主时才接管（横向留给 Pager 翻页）
            .pointerInput(url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDy = 0f
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed }) break
                        val pan = event.calculatePan()
                        if (!dragging && event.changes.size == 1 && pan.y > 0f && abs(pan.y) > abs(pan.x)) {
                            dragging = true
                            onDismissDragStart()
                        }
                        if (dragging) {
                            totalDy += pan.y
                            onDragDelta(pan.x, pan.y)
                            event.changes.forEach {
                                if (it.positionChanged()) it.consumeAllChanges()
                            }
                        }
                        if (event.changes.none { it.pressed }) {
                            if (dragging) onDismissDragEnd(totalDy)
                            break
                        }
                    }
                }
            }
            .pointerInput(url) { detectTapGestures(onTap = { onTap() }) }
    ) {
        // 播放器窗口：**TextureView**（不是 SurfaceView）。
        // ⚠️ 之前用 PlayerView + RESIZE_MODE_FIT 让播放器自己排画面；换成裸 TextureView 后
        // 没人管宽高比了，画面就被拉满整屏（"强制铺满"）。这里自己做 Fit：
        // 按播放器给出的视频宽高比在层内居中缩放，宽或高贴边、另一边留黑。
        val videoTexture = remember(url) {
            android.view.TextureView(context).also { playerTextureRef = it }
        }
        LaunchedEffect(videoTexture) {
            player.setVideoTextureView(videoTexture)
        }
        // 视频真实宽高：注册监听 + 主动读一次（监听只在"变化"时回调，进页面时尺寸可能已经有了）
        LaunchedEffect(url) {
            fun apply(size: androidx.media3.common.VideoSize) {
                if (size.width > 0 && size.height > 0) {
                    videoWidth = size.width
                    videoHeight = size.height
                    // ⚠️ 必须把比例回填给宿主：视频页通常**没有预览图**（动态壁纸的
                    // previewLink 就是 mp4），若宿主拿不到比例，dismissViewer 里那段
                    // "等比例最多 300ms" 就会真等满 —— 松手后画面停半拍再归位，
                    // 也就是"下拉顿一下"。这里一回填，关闭时立刻就有落点。
                    onPosterAspect(size.width.toFloat() / size.height.toFloat())
                }
            }
            apply(player.videoSize)
            player.addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                    apply(videoSize)
                }
            })
            // 兜底轮询：个别机型 onVideoSizeChanged 来得晚或不回调
            while (true) {
                apply(player.videoSize)
                kotlinx.coroutines.delay(300L)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
                .onSizeChanged { surfaceSized = it.width > 0 && it.height > 0 },
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { videoTexture },
                modifier = Modifier
                    .fillMaxSize()
                    // 只在该显示的阶段出现；平时整层透明（节点一直在，Surface 不销毁）
                    .graphicsLayer { alpha = if (revealVideo) 1f else 0f }
                    // 按视频比例做 Fit：宽或高贴边、另一边留黑。
                    // ⚠️ 不能只在外层缩放 TextureView：它是原生层，留给它的缓冲区是整屏，
                    // 缩放视图会把"整屏拉伸的画面"整体缩一下，仍然是被拉变形的。
                    // 正确做法是**让 TextureView 本身只占 Fit 后的那块尺寸**（见下方 layout），
                    // 播放器把画面铺到这块正确比例的缓冲区里，就自然不变形了。
                    .layout { measurable, constraints ->
                        val cw = constraints.maxWidth
                        val ch = constraints.maxHeight
                        if (videoWidth > 0 && videoHeight > 0 && cw > 0 && ch > 0) {
                            val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
                            val boxRatio = cw.toFloat() / ch.toFloat()
                            var tw = cw
                            var th = ch
                            if (videoRatio > boxRatio) {
                                th = (cw / videoRatio).toInt().coerceAtLeast(1)
                            } else {
                                tw = (ch * videoRatio).toInt().coerceAtLeast(1)
                            }
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minWidth = tw, maxWidth = tw,
                                    minHeight = th, maxHeight = th,
                                )
                            )
                            layout(cw, ch) {
                                placeable.placeRelative((cw - tw) / 2, (ch - th) / 2)
                            }
                        } else {
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                    }
            )
        }
        // 覆盖层优先级：关闭/下拉时画遮罩（那一帧），否则画预览图 / 纯黑兜底。
        // 覆盖层：只在**还没露出视频**时画（预览图 / 黑块兜底）。
        // 视频一旦露出来，就让它自己跟着归位动画缩放（TextureView 能被 Compose 变换），
        // 不再需要抓帧当遮罩 —— 抓帧是之前"下拉卡一下"的根源，已整个删掉。
        // 覆盖层：只在**还没露出视频**时画（预览图 / 占位块）。
        // ⚠️ 揭视频不能"同一帧把占位撤掉"：TextureView 在 alpha=0 期间可能还没合成出
        // 有效纹理（甚至被系统暂停更新），撤掉覆盖层的那一帧会先露出它自己的黑底 ——
        // 就是"还是能看到黑一下"。所以 coverHidden 比 revealVideo 晚一帧生效，
        // 让播放器先有机会把首帧真正画出来。
        val coverHidden = coverSwapDone
        if (!coverHidden && posterUrl != null) {
            // 预览图按 Fit 画（和视频的 RESIZE_MODE_FIT 一致），配合上面的形变窗口飞行
            AsyncImage(
                model = remember(posterUrl) {
                    ImageRequest.Builder(context)
                        .data(posterUrl)
                        .crossfade(false)
                        .build()
                },
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f),
                contentScale = ContentScale.Fit,
                onSuccess = { state ->
                    val d = state.result.drawable
                    val w = d.intrinsicWidth
                    val h = d.intrinsicHeight
                    if (w > 0 && h > 0) {
                        val ratio = w.toFloat() / h.toFloat()
                        posterAspect = ratio
                        onPosterAspect(ratio)
                    }
                },
            )
        } else if (!coverHidden) {
            // 占位层：只在"既没露视频、也没预览图"的打开飞行段出现，不加载任何东西。
            // ⚠️ 颜色必须跟随当前底色（白天白、夜间黑）：写死 Black 会在白天打开时
            // 先闪一帧纯黑，紧接着才渐变到白 —— 就是"切换前能看到背景变黑一下"。
            val placeholderNight = com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .background(if (placeholderNight) Color.Black else Color.White)
            )
        }
    }
}

/** 关闭时抓帧用的 TextureView（同步取 bitmap，不需要 PixelCopy） */
private var playerTextureRef: android.view.TextureView? = null

/** 点击瞬间把预览图推进 Coil 内存缓存，飞行开始就能立刻画出来 */
internal fun enqueuePosterPreload(context: Context, posterUrl: String) {
    runCatching {
        context.imageLoader.enqueue(
            ImageRequest.Builder(context)
                .data(posterUrl)
                .crossfade(false)
                .build()
        )
    }
}


@Composable
private fun ZoomablePagerImage(
    url: String,
    onTap: () -> Unit,
    onScaleChanged: (Float) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var containerSize by remember(url) { mutableStateOf(IntSize.Zero) }
    var doubleTapJob by remember(url) { mutableStateOf<Job?>(null) }

    LaunchedEffect(scale) {
        onScaleChanged(scale)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        val targetScale = if (scale > 1.01f) 1f else 2.6f
                        val targetOffset = if (targetScale <= 1.01f || containerSize.width <= 0 || containerSize.height <= 0) {
                            Offset.Zero
                        } else {
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val dx = (center.x - tap.x) * (targetScale - 1f)
                            val dy = (center.y - tap.y) * (targetScale - 1f)
                            val maxX = (containerSize.width * (targetScale - 1f) / 2f).coerceAtLeast(0f)
                            val maxY = (containerSize.height * (targetScale - 1f) / 2f).coerceAtLeast(0f)
                            Offset(
                                x = dx.coerceIn(-maxX, maxX),
                                y = dy.coerceIn(-maxY, maxY)
                            )
                        }
                        doubleTapJob?.cancel()
                        val startScale = scale
                        val startOffset = offset
                        doubleTapJob = coroutineScope.launch {
                            val progress = Animatable(0f)
                            progress.animateTo(1f, animationSpec = tween(220)) {
                                val t = value.coerceIn(0f, 1f)
                                scale = startScale + (targetScale - startScale) * t
                                offset = Offset(
                                    x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                                    y = startOffset.y + (targetOffset.y - startOffset.y) * t
                                )
                            }
                            scale = targetScale
                            offset = targetOffset
                        }
                    }
                )
            }
            .pointerInput(url) {
                detectZoomGestures(shouldConsume = { scale > 1.01f }) { _, pan, zoom, _ ->
                    doubleTapJob?.cancel()
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = if (newScale <= 1.01f) 1f else newScale

                    offset = if (scale <= 1.01f) {
                        Offset.Zero
                    } else {
                        val next = offset + pan
                        val maxX = (containerSize.width * (scale - 1f) / 2f).coerceAtLeast(0f)
                        val maxY = (containerSize.height * (scale - 1f) / 2f).coerceAtLeast(0f)
                        Offset(
                            x = next.x.coerceIn(-maxX, maxX),
                            y = next.y.coerceIn(-maxY, maxY)
                        )
                    }
                }
            }
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        val request = remember(url, containerSize) {
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(false)
                .allowHardware(true)
                .apply {
                    if (containerSize.width > 0 && containerSize.height > 0) {
                        val w = (containerSize.width * 2).coerceAtMost(4096)
                        val h = (containerSize.height * 2).coerceAtMost(4096)
                        size(w, h)
                        precision(coil.size.Precision.EXACT)
                    } else {
                        size(coil.size.Size.ORIGINAL)
                    }
                }
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.Fit
        )
    }
}

suspend fun PointerInputScope.detectZoomGestures(
    panZoomLock: Boolean = false,
    shouldConsume: () -> Boolean,
    onGesture: (centroid: Offset, pan: Offset, zoom: Float, rotation: Float) -> Unit
) {
    awaitEachGesture {
        var rotation = 0f
        var zoom = 1f
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop
        var lockedToPanZoom = false

        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val canceled = event.changes.any { it.isConsumed }
            if (!canceled) {
                val zoomChange = event.calculateZoom()
                val rotationChange = event.calculateRotation()
                val panChange = event.calculatePan()

                if (!pastTouchSlop) {
                    zoom *= zoomChange
                    rotation += rotationChange
                    pan += panChange

                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                    val zoomMotion = abs(1 - zoom) * centroidSize
                    val rotationMotion = abs(rotation * PI.toFloat() * centroidSize / 180f)
                    val panMotion = pan.getDistance()

                    if (zoomMotion > touchSlop ||
                        rotationMotion > touchSlop ||
                        panMotion > touchSlop
                    ) {
                        pastTouchSlop = true
                        lockedToPanZoom = panZoomLock && rotationMotion < touchSlop
                    }
                }

                if (pastTouchSlop) {
                    val centroid = event.calculateCentroid(useCurrent = false)
                    val effectiveRotation = if (lockedToPanZoom) 0f else rotationChange
                    if (effectiveRotation != 0f ||
                        zoomChange != 1f ||
                        panChange != Offset.Zero
                    ) {
                        onGesture(centroid, panChange, zoomChange, effectiveRotation)
                    }
                    
                    if (shouldConsume() || event.changes.size > 1) {
                        event.changes.forEach {
                            if (it.positionChanged()) {
                                it.consumeAllChanges()
                            }
                        }
                    }
                }
            }
        } while (!canceled && event.changes.any { it.pressed })
    }
}

/**
 * 竖排（长图）模式下的单张图：支持双指放大 / 双击放大。
 *
 * 未放大时**不消费手势**，所以 LazyColumn 照常滚动；放大后才拦截平移，
 * 并把位移夹在图片边缘内（与分页模式同一套"以内容边缘为界"的规则）。
 */
@Composable
private fun VerticalZoomableImage(
    key: String,
    onTap: () -> Unit,
    content: @Composable () -> Unit,
) {
    var scale by remember(key) { mutableFloatStateOf(1f) }
    var offset by remember(key) { mutableStateOf(Offset.Zero) }
    var boxSize by remember(key) { mutableStateOf(IntSize.Zero) }
    var doubleTapJob by remember(key) { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    fun boundsFor(s: Float): Offset = Offset(
        (boxSize.width * (s - 1f) / 2f).coerceAtLeast(0f),
        (boxSize.height * (s - 1f) / 2f).coerceAtLeast(0f),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
            .pointerInput(key) {
                detectViewerZoomGestures(
                    canConsumePan = { panX ->
                        if (scale <= 1.01f) {
                            false
                        } else {
                            val m = boundsFor(scale)
                            when {
                                panX == 0f -> true
                                m.x <= 0f -> false
                                panX > 0f -> offset.x < m.x - 0.5f
                                else -> offset.x > -m.x + 0.5f
                            }
                        }
                    },
                    onGesture = { _, pan, zoom, _ ->
                        doubleTapJob?.cancel()
                        val next = (scale * zoom).coerceIn(1f, 5f)
                        scale = if (next <= 1.01f) 1f else next
                        offset = if (scale <= 1.01f) {
                            Offset.Zero
                        } else {
                            val m = boundsFor(scale)
                            val moved = offset + pan
                            Offset(
                                moved.x.coerceIn(-m.x, m.x),
                                moved.y.coerceIn(-m.y, m.y),
                            )
                        }
                    },
                )
            }
            .pointerInput(key) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        val target = if (scale > 1.01f) 1f else 2.5f
                        doubleTapJob?.cancel()
                        val startScale = scale
                        val startOffset = offset
                        doubleTapJob = scope.launch {
                            val progress = Animatable(0f)
                            progress.animateTo(1f, animationSpec = tween(220)) {
                                val t = value.coerceIn(0f, 1f)
                                scale = startScale + (target - startScale) * t
                                offset = startOffset * (1f - t)
                            }
                            scale = target
                            offset = Offset.Zero
                        }
                    },
                )
            }
    ) {
        content()
    }
}

/** 长图解码请求：宽按屏宽、长边封顶 [MAX_VIEWER_BITMAP_SIDE]，INEXACT 保比例 */
private fun verticalImageRequest(context: Context, url: String): ImageRequest {
    val dm = context.resources.displayMetrics
    return ImageRequest.Builder(context)
        .data(url)
        .crossfade(false)
        .allowHardware(true)
        .size(
            dm.widthPixels.coerceAtMost(MAX_VIEWER_BITMAP_SIDE),
            MAX_VIEWER_BITMAP_SIDE,
        )
        .precision(coil.size.Precision.INEXACT)
        .build()
}

/**
 * 入场过冲的峰值进度（1.01 = 冲出屏幕约 1%）。
 *
 * 用两段 tween 实现"冲出→收回"：第一段冲到本值，第二段**单调**回到 1。
 * 不用 spring：欠阻尼弹簧回落时会越过 1（缩过头再弹回），多出一段尾巴 ——
 * 正是要避免的"多回来了一点"。
 */
private const val ENTER_OVERSHOOT = 1.01f

/**
 * 「没有真实原位」时中心淡化落点相对屏幕中心的**上移比例**（按查看器高度算）。
 *
 * 0.18 = 原本的 0.08 偏置 + 再往上抬的 0.10；再叠加 30dp（density 各自换算）。
 * 居中会显得压在内容上，视觉重心偏上一点更自然。
 */
private const val CENTER_FADE_UP_RATIO = 0.18f

/**
 * 关闭时"先把缩放复原到 1 倍"的时长（ms）。
 *
 * 放大状态下按返回，先单独跑这一段，再开始归位飞行（两者不叠加）。
 * 20ms：约一帧，几乎等于"瞬间归位"；保留极短插值只为避免硬跳帧。
 */
private const val ZOOM_RESET_MILLIS = 20

/**
 * 从任意 Context 里找出宿主 Activity（穿透 ContextWrapper）。
 *
 * 用于拿 Window / InsetsController 控制系统状态栏显隐。
 * 找不到就返回 null（预览、非 Activity 场景直接跳过，不崩）。
 */
private tailrec fun android.content.Context.findActivityOrNull(): android.app.Activity? {
    when (this) {
        is android.app.Activity -> return this
        is android.content.ContextWrapper -> {
            val base = baseContext ?: return null
            return base.findActivityOrNull()
        }
        else -> return null
    }
}
