package com.sennagiapp.mgaide.ui.mine

import android.Manifest
import android.os.Build
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.graphics.Shader
import android.graphics.RenderEffect as AndroidRenderEffect
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.produceState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TouchApp
import com.sennagiapp.mgaide.ui.components.BadgeFinishOverlay
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.FlatTabs
import com.sennagiapp.mgaide.ui.components.FinishIdForStyle
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import com.sennagiapp.mgaide.data.model.NavPreferenceStore
import com.sennagiapp.mgaide.data.model.WebCardManifest
import com.sennagiapp.mgaide.data.model.craftToFinishId
import com.sennagiapp.mgaide.data.model.parseWebCardManifestOrNull
import com.sennagiapp.mgaide.data.model.parseWebCardManifestWithRawByIdOrNull
import com.sennagiapp.mgaide.data.model.resolvePrimaryCraftId
import com.sennagiapp.mgaide.data.model.resolvePrimaryImageUrl
import com.sennagiapp.mgaide.ui.tools.MapAppKind
import com.sennagiapp.mgaide.ui.tools.installedMapApps
import com.sennagiapp.mgaide.ui.tools.isMapAppInstalled
import com.sennagiapp.mgaide.ui.tools.openMapChooser
import com.sennagiapp.mgaide.ui.tools.openMapCoordinateNavi
import com.sennagiapp.mgaide.ui.tools.openMapLocation
import com.sennagiapp.mgaide.ui.tools.openMapSearch
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.webcard.cacheImage
import com.sennagiapp.mgaide.webcard.resolveCachedImageUrl
import com.sennagiapp.mgaide.webcard.normalizeWebCardLink
import com.sennagiapp.mgaide.webcard.webCardImageFile
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.viewinterop.AndroidView
import com.google.gson.Gson
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.home.RecommendationItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.viewmodel.MgMaobaPost
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.ui.settings.rememberHideToolsPageState
import com.sennagiapp.mgaide.ui.settings.rememberListeningStatsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberYhFmEnabledState
import com.sennagiapp.mgaide.data.model.XiamenMarksStore
import com.sennagiapp.mgaide.data.repository.WebCardManifestRepository
import com.sennagiapp.mgaide.data.network.DonationResponse
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.webcard.WebCardDefaults
import com.sennagiapp.mgaide.webcard.WebCardStore
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.YearMonth
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.math.min
import kotlin.math.pow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.LayeredOverscrollState
import com.sennagiapp.mgaide.ui.components.rememberLayeredBounceOverscroll
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.AnimatedVisibilityScope
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Phone
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import coil.request.ImageRequest
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import com.sennagiapp.mgaide.data.network.AppHttp

internal const val MaoGuaiTownCardBackgroundUrl =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/19/5CyCaJ2d_Image_1768754064904_744.png"

/** 卡片背面左上角那枚徽章图标（网络图）；town 页会提前预热，避免切 tab 时才拉 */
internal const val MineCardBadgeIconUrl =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/15/ffyYzxDk_icon_or.png"

internal const val MineXiamenDishesUrl =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/22/g5Kn9rZd_xiamen_dishes.json"

internal val mineXiamenHttpClient by lazy { AppHttp.client }
internal val webCardImageHttpClient by lazy { AppHttp.client }

internal fun mineCacheBustedUrl(originalUrl: String): String {
    val httpUrl = originalUrl.toHttpUrlOrNull() ?: return originalUrl
    val host = httpUrl.host
    val shouldBust = host.endsWith("lightxi.com") || host.contains("cdn")
    if (!shouldBust) return originalUrl
    return httpUrl.newBuilder()
        .addQueryParameter("_ts", System.currentTimeMillis().toString())
        .build()
        .toString()
}

internal suspend fun mineHttpGetText(url: String): String {
    return withContext(Dispatchers.IO) {
        val fetchUrl = mineCacheBustedUrl(url)
        val request = Request.Builder()
            .url(fetchUrl)
            .get()
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
            .build()
        mineXiamenHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }
}

// 卡片清单文本的进程级缓存：url -> (拉取时间, 内容)。
// 页面里每张卡都会拉同一份清单，TTL 内直接复用，避免每次进页都发起 N 个相同请求挤占图片带宽。
private val mineManifestTextMemory = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, String>>()
private val mineManifestFetchMutex = Mutex()
private const val MineManifestFetchTtlMs = 5 * 60 * 1000L

internal suspend fun mineHttpGetTextTtlCached(url: String): String? {
    mineManifestTextMemory[url]?.let { (ts, raw) ->
        if (System.currentTimeMillis() - ts < MineManifestFetchTtlMs) return raw
    }
    return mineManifestFetchMutex.withLock {
        mineManifestTextMemory[url]?.let { (ts, raw) ->
            if (System.currentTimeMillis() - ts < MineManifestFetchTtlMs) return@withLock raw
        }
        val fetched = runCatching { mineHttpGetText(url) }.getOrNull()
        if (fetched != null) {
            mineManifestTextMemory[url] = System.currentTimeMillis() to fetched
            fetched
        } else {
            // 网络失败时回退到过期缓存，保证页面仍能即时显示
            mineManifestTextMemory[url]?.second
        }
    }
}

internal suspend fun mineHttpGetBytes(url: String): ByteArray {
    return withContext(Dispatchers.IO) {
        val fetchUrl = mineCacheBustedUrl(url)
        val request = Request.Builder()
            .url(fetchUrl)
            .get()
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
            .build()
        webCardImageHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.bytes() ?: ByteArray(0)
        }
    }
}

// 进程级记忆：url -> 最近一次成功下载时的 cacheToken。
// lastToken 是组合级状态，每次进页都会重置；配合这份进程级记忆，
// 本地缓存文件已存在且 token 一致时不再重复下载，二次进页卡片立即显示。
private val webCardImageTokenMemory = java.util.concurrent.ConcurrentHashMap<String, Int>()

@Composable
internal fun rememberWebCardImageModel(
    context: Context,
    normalizedUrl: String,
    cacheToken: Int
): Any {
    val cachedFile = remember(normalizedUrl) {
        if (normalizedUrl.isBlank()) null else webCardImageFile(context, normalizedUrl)
    }
    val initialModel: Any = remember(normalizedUrl) {
        val file = cachedFile
        if (file != null && file.exists() && file.length() > 0L) file else normalizedUrl
    }
    var lastToken by remember(normalizedUrl) { mutableStateOf(Int.MIN_VALUE) }
    LaunchedEffect(normalizedUrl, cacheToken) {
        if (normalizedUrl.isBlank()) return@LaunchedEffect
        val file = cachedFile
        if (file == null) return@LaunchedEffect
        if (file.exists() && file.length() > 0L && webCardImageTokenMemory[normalizedUrl] == cacheToken) return@LaunchedEffect
        lastToken = cacheToken
        val bytes = runCatching { mineHttpGetBytes(normalizedUrl) }.getOrNull() ?: ByteArray(0)
        if (bytes.isNotEmpty()) {
            cacheImage(context, normalizedUrl, bytes)
            webCardImageTokenMemory[normalizedUrl] = cacheToken
        }
    }
    return initialModel
}

/**
 * 头像加载模型：本地有缓存文件时直接返回文件（零网络），否则先让 Coil 走远端并后台落盘。
 * 头像源站多为 no-store/no-cache 响应头，Coil 默认 respectCacheHeaders 会跳过磁盘缓存，
 * 导致每次冷启动都重新下载；此处改为一次性落盘复用，与卡面图层同一套文件缓存。
 */
@Composable
internal fun rememberAvatarFileModel(context: Context, avatarUrl: String?): Any? {
    val url = avatarUrl?.trim().orEmpty()
    if (url.isBlank()) return null
    val cachedFile = remember(url) { runCatching { webCardImageFile(context, url) }.getOrNull() }
    if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 0L) return cachedFile
    LaunchedEffect(url) {
        val bytes = runCatching { mineHttpGetBytes(url) }.getOrNull() ?: return@LaunchedEffect
        if (bytes.isNotEmpty()) runCatching { cacheImage(context, url, bytes) }
    }
    return url
}

internal fun webCardCacheBustedUrl(url: String, token: Int): String {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return trimmed
    return "$trimmed#v=$token"
}

// Used for image cache keys. Intentionally excludes `codes`, so redeem-code updates won't force image reload.
internal fun webCardVisualHash(manifest: WebCardManifest?, raw: String?): Int {
    if (manifest == null) return raw?.hashCode() ?: 0
    val sb = StringBuilder(256)
    sb.append(manifest.id.orEmpty()).append('|')
    sb.append(manifest.title.orEmpty()).append('|')
    sb.append(manifest.description.orEmpty()).append('|')
    sb.append(manifest.author.orEmpty()).append('|')
    sb.append(manifest.finish.orEmpty()).append('|')
    sb.append(manifest.baseImage.orEmpty()).append('|')
    val layers = manifest.layers
    if (layers != null) {
        for (layer in layers) {
            if (layer == null) continue
            sb.append('#')
            sb.append(layer.color.orEmpty()).append(',')
            sb.append(layer.rgb?.joinToString(separator = "_").orEmpty()).append(',')
            sb.append(layer.image.orEmpty()).append(',')
            sb.append(layer.craft.orEmpty()).append(',')
            sb.append(layer.translucent == true).append(',')
            sb.append(layer.dim == true).append(',')
            sb.append(layer.mainpic == true)
        }
    }
    return sb.toString().hashCode()
}

@Composable
internal fun rememberImageTerminalTracker(signature: String): Pair<(String) -> Unit, (List<String>) -> Boolean> {
    val done = remember(signature) { mutableStateMapOf<String, Boolean>() }
    val mark: (String) -> Unit = remember(signature) {
        { key -> done[key] = true }
    }
    val isAllDone: (List<String>) -> Boolean = remember(signature) {
        { keys -> keys.all { done[it] == true } }
    }
    return mark to isAllDone
}

@Composable
internal fun TrackedAsyncImage(
    trackKey: String,
    model: Any?,
    onTerminal: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f
) {
    val painter = rememberAsyncImagePainter(model = model)
    val state = painter.state
    // onTerminal 也作为 key：tracker 因 signature 变化重置后，用当前终态重新标记，避免永久卡在未就绪
    LaunchedEffect(onTerminal, trackKey, state) {
        if (state is AsyncImagePainter.State.Success || state is AsyncImagePainter.State.Error || state is AsyncImagePainter.State.Empty) {
            onTerminal(trackKey)
        }
    }
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier.graphicsLayer { this.alpha = alpha },
        contentScale = contentScale
    )
}

@Composable
internal fun TrackedMainPicAsyncImage(
    trackKey: String,
    request: ImageRequest,
    onTerminal: (String) -> Unit,
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    val painter = rememberAsyncImagePainter(model = request)
    val state = painter.state
    // onTerminal 也作为 key：tracker 因 signature 变化重置后，用当前终态重新标记，避免永久卡在未就绪
    LaunchedEffect(onTerminal, trackKey, state) {
        if (state is AsyncImagePainter.State.Success || state is AsyncImagePainter.State.Error || state is AsyncImagePainter.State.Empty) {
            onTerminal(trackKey)
        }
    }
    Box(modifier = modifier) {
        if (state is AsyncImagePainter.State.Success) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .blur(26.dp)
                    .graphicsLayer { this.alpha = alpha },
                contentScale = ContentScale.Crop
            )
        }
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.matchParentSize().graphicsLayer { this.alpha = alpha },
            contentScale = ContentScale.FillHeight
        )
    }
}

@Composable
internal fun rememberDeferredEnter(
    signature: String,
    ready: Boolean,
    enabled: Boolean
): Pair<Float, Float> {
    val gateTarget = if (enabled && ready) 1f else if (enabled) 0f else 1f
    val alpha by animateFloatAsState(
        targetValue = gateTarget,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "cardDeferredEnterAlpha_$signature"
    )
    val scaleTarget = if (enabled && ready) 1f else if (enabled) 0.985f else 1f
    val scale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "cardDeferredEnterScale_$signature"
    )
    return alpha to scale
}

internal fun mineParseXiamenValidStoreKeysFromDishesJson(raw: String): Set<String> {
    val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return emptySet()
    val root = el.takeIf { it.isJsonObject }?.asJsonObject ?: return emptySet()
    val arr = root.get("dishes")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptySet()

    fun readString(obj: com.google.gson.JsonObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
            if (v.isNotBlank()) return v
        }
        return ""
    }

    fun readShopId(obj: com.google.gson.JsonObject): String {
        return readString(obj, "shopid", "shopId", "id")
    }

    val out = LinkedHashSet<String>()
    for (dishEl in arr) {
        val obj = dishEl.takeIf { it.isJsonObject }?.asJsonObject ?: continue
        val shopId = readShopId(obj)
        if (shopId.isBlank()) continue
        val imagesArr = obj.get("images")?.takeIf { it.isJsonArray }?.asJsonArray
        val hasImages = imagesArr?.any { it.isJsonPrimitive && it.asString.trim().isNotBlank() } ?: false
        if (!hasImages) continue
        out.add(shopId)
    }
    return out
}

internal fun identityCardDefaultGradientColors(style: Int): List<Color> {
    return when ((style % 3 + 3) % 3) {
        1 -> listOf(Color(0xFF1565C0), Color(0xFF42A5F5))
        2 -> listOf(Color(0xFF00C853), Color(0xFFFFD600))
        else -> listOf(Color(0xFFFF6B00), Color(0xFFFF9E00))
    }
}

internal fun parseHexColorOrNull(hex: String): Color? {
    val raw = hex.trim()
    if (raw.isEmpty()) return null
    return runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrNull()
}

internal fun parseGradientColorsOrNull(gradient: List<String>?): List<Color>? {
    val parsed = gradient
        ?.mapNotNull(::parseHexColorOrNull)
        ?.takeIf { it.size >= 2 }
    return parsed
}

