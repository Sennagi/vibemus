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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.TileMode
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
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.ui.i18n.tr

internal val ToolLikeCardCornerRadius = 25.dp
internal val ToolLikeCardShape = RoundedCornerShape(ToolLikeCardCornerRadius)
internal fun toolLikeNestedCornerRadius(inset: androidx.compose.ui.unit.Dp) =
    (ToolLikeCardCornerRadius - inset).coerceAtLeast(0.dp)

internal const val IdentityCardAspectRatio = 1.6f

/** 卡面右上角品牌小字，默认是个人名片的口径；小镇闪付卡等场景可覆盖。 */
internal const val IdentityCardDefaultBrandLabel = "MG Aide | 个人名信片"

// region 名片统一缩放系统
// 设计参考宽：长按预览在 360dp 屏宽下为 0.81*360 ≈ 292dp，对应缩放约 0.86。
// 使用轻度非线性压缩，使小尺寸卡片不会缩得太小，同时让预览几乎保持原样。
internal const val IdentityCardReferenceWidthDp = 340f
internal const val IdentityCardScaleCompression = 0.85f
internal const val IdentityCardShapeScaleCompression = 0.75f
internal const val IdentityCardMinRawScale = 0.45f
internal const val IdentityCardMaxRawScale = 1.25f
internal const val IdentityCardMinContentScale = 0.5f
internal const val IdentityCardMaxContentScale = 1.3f

internal const val IdentityCardReferenceCornerRadiusDp = 18f
internal const val IdentityCardReferenceAvatarSizeDp = 60f
internal const val IdentityCardReferenceAvatarBorderDp = 2f
internal const val IdentityCardReferenceContentPaddingDp = 12f
internal const val IdentityCardReferenceUsernameFontSp = 38f
internal const val IdentityCardReferenceRightLabelFontSp = 10f
internal const val IdentityCardReferenceRightSmallFontSp = 8f
internal const val IdentityCardReferenceRightPaddingDp = 16f
internal const val IdentityCardReferenceRightSpacingDp = 2f
internal const val IdentityCardMinUsernameSp = 16f
internal const val IdentityCardMinRightLabelSp = 4f
internal const val IdentityCardMinRightSmallSp = 3f

internal const val IdentityCardReferenceBackTopPaddingDp = 20f
internal const val IdentityCardReferenceBackIconSizeDp = 14f
internal const val IdentityCardReferenceBackIconCornerDp = 3f
internal const val IdentityCardReferenceBackHeaderFontSp = 14f
internal const val IdentityCardReferenceBackMessageFontSp = 18f
internal const val IdentityCardReferenceBackMessageLineHeightSp = 26f
internal const val IdentityCardReferenceBackMessageHorizontalPaddingDp = 32f
internal const val IdentityCardReferenceBackBottomPaddingDp = 24f
internal const val IdentityCardReferenceBackNameFontSp = 16f

@Composable
internal fun rememberIdentityCardContentScale(layoutMaxWidth: Dp): Float {
    val rawScale = layoutMaxWidth / IdentityCardReferenceWidthDp.dp
    return rawScale
        .coerceIn(IdentityCardMinRawScale, IdentityCardMaxRawScale)
        .pow(IdentityCardScaleCompression)
        .coerceIn(IdentityCardMinContentScale, IdentityCardMaxContentScale)
}

internal fun identityCardScaledShape(cornerRadius: Dp = IdentityCardReferenceCornerRadiusDp.dp): Shape =
    IdentityCardScaledShape(
        baseWidth = IdentityCardReferenceWidthDp.dp,
        baseHeight = (IdentityCardReferenceWidthDp / IdentityCardAspectRatio).dp,
        baseRadius = cornerRadius
    )

internal class IdentityCardScaledShape(
    private val baseWidth: Dp,
    private val baseHeight: Dp,
    private val baseRadius: Dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val widthScale = size.width / with(density) { baseWidth.toPx() }
        val heightScale = size.height / with(density) { baseHeight.toPx() }
        val shapeScale = minOf(widthScale, heightScale)
            .coerceIn(IdentityCardMinRawScale, IdentityCardMaxRawScale)
            .pow(IdentityCardShapeScaleCompression)
            .coerceIn(IdentityCardMinContentScale, IdentityCardMaxContentScale)
        val radiusPx = with(density) { (baseRadius * shapeScale).toPx() }.coerceAtLeast(0f)
        return Outline.Rounded(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                topLeft = CornerRadius(radiusPx, radiusPx),
                topRight = CornerRadius(radiusPx, radiusPx),
                bottomRight = CornerRadius(radiusPx, radiusPx),
                bottomLeft = CornerRadius(radiusPx, radiusPx)
            )
        )
    }
}
// endregion


@Composable
internal fun ExchangeCityLabel(city: String?, modifier: Modifier = Modifier) {
    val text = city?.trim().orEmpty()
    if (text.isEmpty()) return
    Text(
        text = text,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        fontSize = 12.sp,
        modifier = modifier
    )
}

@Composable
fun IdentityCardBack(
    name: String,
    message: String,
    modifier: Modifier = Modifier,
    uid: String = "",
    style: Int = 0,
    webCardId: String? = null,
    backgroundGradient: List<String>? = null,
    backgroundImageUrl: String? = null,
    residence: String? = null,
    enableCraft: Boolean = false,
    deferEnterUntilLoaded: Boolean = false,
    shape: Shape = identityCardScaledShape(IdentityCardReferenceCornerRadiusDp.dp),
    onAssetsReadyChanged: ((Boolean) -> Unit)? = null,
    onManifestJsonUpdated: (() -> Unit)? = null
) {
    val isAdmin = (uid == "Dev000") && name == "管理员"
    val context = LocalContext.current
    val normalizedWebCardId = webCardId?.trim().takeIf { !it.isNullOrBlank() }
    val unlocked by produceState(false, isAdmin, style, normalizedWebCardId) {
        value = !isAdmin && style >= 3 && if (!normalizedWebCardId.isNullOrBlank()) {
            WebCardStore.getUnlockedCardIdsSuspend(context).contains(normalizedWebCardId)
        } else {
            WebCardStore.getUnlockedStylesSuspend(context).contains(style)
        }
    }
    val gson = remember { AppJson.gson }
    val manifestKey = remember(style, normalizedWebCardId) {
        if (!normalizedWebCardId.isNullOrBlank()) "id:$normalizedWebCardId" else "style:$style"
    }
    var storedRaw by remember(manifestKey) { mutableStateOf<String?>(null) }
    LaunchedEffect(manifestKey) {
        storedRaw =
            if (!normalizedWebCardId.isNullOrBlank()) WebCardStore.getStoredManifestJsonByIdSuspend(context, normalizedWebCardId)
            else WebCardStore.getStoredManifestJsonByStyleSuspend(context, style)
    }
    LaunchedEffect(manifestKey) {
        if (style < 3) return@LaunchedEffect
        // Always fetch from the global catalog URL for web cards.
        // Per-card stored URLs can get stale after you update the catalog (leading to "no change" symptoms).
        val url = if (!normalizedWebCardId.isNullOrBlank()) {
            WebCardStore.getStoredManifestUrlSuspend(context, 3) ?: WebCardDefaults.DefaultManifestUrl
        } else {
            WebCardStore.getStoredManifestUrlSuspend(context, style) ?: WebCardDefaults.DefaultManifestUrl
        }
        val fetchedRaw = mineHttpGetTextTtlCached(url)?.trim().orEmpty()
        if (fetchedRaw.isBlank()) return@LaunchedEffect
        val fetchedPick =
            if (!normalizedWebCardId.isNullOrBlank()) {
                parseWebCardManifestWithRawByIdOrNull(fetchedRaw, gson, normalizedWebCardId)
            } else {
                parseWebCardManifestOrNull(fetchedRaw, gson, style = style)?.let { it to fetchedRaw }
            } ?: return@LaunchedEffect
        val (fetched, pickedRaw) = fetchedPick
        val fetchedLayers = fetched.layers?.count { it != null } ?: 0
        if (style == 3 && fetchedLayers < 2) return@LaunchedEffect
        val fetchedId = fetched.id?.trim().orEmpty()
        if (!normalizedWebCardId.isNullOrBlank()) {
            if (fetchedId.isNotBlank() && fetchedId != normalizedWebCardId) return@LaunchedEffect
            if (pickedRaw != storedRaw) {
                // Normalize per-card url to global catalog url to avoid stale per-card pointers.
                WebCardStore.setManifestUrlByIdSuspend(context, normalizedWebCardId, url)
                WebCardStore.setManifestJsonByIdSuspend(context, normalizedWebCardId, pickedRaw)
                storedRaw = pickedRaw
                onManifestJsonUpdated?.invoke()
            }
        } else {
            val current = parseWebCardManifestOrNull(storedRaw, gson, style = style)
            val currentId = current?.id?.trim().orEmpty()
            if (currentId.isNotBlank() && fetchedId.isNotBlank() && currentId != fetchedId) return@LaunchedEffect
            if (pickedRaw != storedRaw) {
                WebCardStore.setManifestJsonByStyleSuspend(context, style, pickedRaw)
                storedRaw = pickedRaw
            }
        }
    }
    val storedManifest = remember(storedRaw) {
        parseWebCardManifestOrNull(
            storedRaw,
            gson,
            style = if (normalizedWebCardId.isNullOrBlank()) style else null
        )
    }
    val baseImageUrl = storedManifest?.resolvePrimaryImageUrl()?.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }
    val storedLink = baseImageUrl?.let { resolveCachedImageUrl(context, it) }
    // 当有 webCardId 时（交换来的卡片），不需要检查解锁状态，直接显示对方的卡面
    val isImageCard = (unlocked || !normalizedWebCardId.isNullOrBlank()) && !storedLink.isNullOrBlank()
    val finishId = FinishIdForStyle(style = style, manifestFinish = storedManifest?.resolvePrimaryCraftId())
    val resolvedImageUrl = backgroundImageUrl?.takeIf { it.isNotBlank() }
        ?: storedLink?.takeIf { isImageCard }
        // 当有 webCardId 时，优先使用 baseImageUrl（远程 URL），让 Coil 直接加载
        ?: baseImageUrl?.takeIf { !normalizedWebCardId.isNullOrBlank() }
        ?: if (style == 3 && normalizedWebCardId.isNullOrBlank()) MaoGuaiTownCardBackgroundUrl else null
    val resolvedGradientColors = parseGradientColorsOrNull(backgroundGradient) ?: identityCardDefaultGradientColors(style)
    val assetSignature = remember(uid, style, resolvedImageUrl, storedRaw) {
        val rawHash = storedRaw?.hashCode() ?: 0
        "IdentityCardBack|$uid|$style|${resolvedImageUrl.orEmpty()}|$rawHash"
    }
    Card(
        modifier = modifier,
        cornerRadius = IdentityCardReferenceCornerRadiusDp.dp,
        
        colors = CardDefaults.defaultColors(color = Color.Transparent)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val layoutMaxWidth = maxWidth
            val layerStack = storedManifest?.layers
            val hasLayerStack = layerStack != null && layerStack.any { it != null }
            val debugLayerCount = layerStack?.count { it != null } ?: 0
                val webToken = remember(storedManifest, storedRaw) {
                    webCardVisualHash(storedManifest, storedRaw)
                }
            val badgeIconUrl = MineCardBadgeIconUrl
            val expectedKeys = remember(assetSignature, hasLayerStack, layerStack, resolvedImageUrl) {
                buildList {
                    add("badge_icon")
                    if (hasLayerStack) {
                        for ((idx, layer) in layerStack.orEmpty().withIndex()) {
                            val url = layer?.image?.trim().orEmpty()
                            if (url.isNotBlank()) add("layer_$idx")
                        }
                    } else if (!resolvedImageUrl.isNullOrBlank()) {
                        add("bg")
                    }
                }
            }
            val (markTerminal, isAllDone) = rememberImageTerminalTracker(assetSignature)
            // 兜底：个别图片迟迟无终态时超时放行，避免卡片永远不出现
            var assetsTimedOut by remember(assetSignature) { mutableStateOf(false) }
            LaunchedEffect(assetSignature) {
                delay(4000)
                assetsTimedOut = true
            }
            val assetsReady = isAllDone(expectedKeys) || assetsTimedOut
            LaunchedEffect(assetSignature, assetsReady) {
                onAssetsReadyChanged?.invoke(assetsReady)
            }
            val (enterAlpha, enterScale) = rememberDeferredEnter(
                signature = assetSignature,
                ready = assetsReady,
                enabled = deferEnterUntilLoaded
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = enterAlpha
                        scaleX = enterScale
                        scaleY = enterScale
                    }
            ) {
            if (hasLayerStack) {
                val hasAnyLayerCraft = enableCraft && layerStack.orEmpty().any { layer ->
                    val craft = layer?.craft?.trim().orEmpty()
                    val craftId = craftToFinishId(craft)
                    !craftId.isNullOrBlank() && craftId.lowercase() != "web"
                }
                for ((idx, layer) in layerStack.orEmpty().withIndex()) {
                    if (layer == null) continue
                    val alpha = if (layer.translucent == true) 0.68f else 1f
                    val colorStr = layer.color?.trim().orEmpty()
                    val rgb = layer.rgb
                    if (colorStr.isNotBlank()) {
                        val hex = colorStr.removePrefix("0x").removePrefix("0X")
                        val argb = runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()
                        if (argb != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.alpha = alpha; scaleX = -1f }
                                    .then(
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            Modifier.blur(20.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .background(Color(argb))
                            )
                        }
                    } else if (rgb != null && rgb.size >= 3) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.alpha = alpha; scaleX = -1f }
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Modifier.blur(20.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .background(Color(rgb[0], rgb[1], rgb[2]))
                        )
                    }

                    val imgUrl = layer.image?.trim().orEmpty()
                    val normalizedImgUrl = imgUrl.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }.orEmpty()
                    val cacheKey = webCardCacheBustedUrl(normalizedImgUrl, webToken)
                    val model = rememberWebCardImageModel(context, normalizedImgUrl, webToken)
                    if (normalizedImgUrl.isNotBlank()) {
                        TrackedAsyncImage(
                            trackKey = "layer_$idx",
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(model)
                                .memoryCacheKey(cacheKey)
                                .diskCacheKey(cacheKey)
                                .crossfade(false)
                                .build(),
                            onTerminal = markTerminal,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.alpha = alpha; scaleX = -1f }
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Modifier.blur(20.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentScale = ContentScale.Crop
                        )
                        if (layer.dim == true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.alpha = alpha; scaleX = -1f }
                                    .then(
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            Modifier.blur(20.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .background(Color.Black.copy(alpha = 0.22f))
                            )
                        }
                    }

                    val craft = layer.craft?.trim().orEmpty()
                    val craftId = craftToFinishId(craft)
                    if (enableCraft && !craftId.isNullOrBlank() && craftId.lowercase() != "web") {
                        BadgeFinishOverlay(
                            finishId = craftId,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.alpha = alpha; scaleX = -1f }
                        )
                    }
                }
                if (enableCraft) {
                    if (!hasAnyLayerCraft && finishId != null) {
                        BadgeFinishOverlay(
                            finishId = finishId,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { scaleX = -1f }
                        )
                    }
                }
                // Only apply the global dim when any layer explicitly requests it.
                val anyLayerDim = layerStack.orEmpty().any { it?.dim == true }
                if (anyLayerDim) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f))
                    )
                }
            } else if (resolvedImageUrl != null) {
                TrackedAsyncImage(
                    trackKey = "bg",
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(resolvedImageUrl)
                        .crossfade(false)
                        .build(),
                    onTerminal = markTerminal,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = -1f
                        }
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(20.dp)
                            } else {
                                Modifier
                            }
                        ),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = -1f
                        }
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(20.dp)
                            } else {
                                Modifier
                            }
                        )
                        .background(
                            Brush.linearGradient(
                                colors = resolvedGradientColors,
                                start = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                                end = Offset(0f, 0f)
                            )
                        )
                )
            }

            if (BuildConfig.DEBUG && style >= 3) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(100f)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "layers=$debugLayerCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            val scale = rememberIdentityCardContentScale(layoutMaxWidth)

            if (unlocked && finishId != null && !hasLayerStack) {
                BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
            }

            // Top Left Header
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(IdentityCardReferenceBackTopPaddingDp.dp * scale),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(IdentityCardReferenceBackIconSizeDp.dp * scale)
                        .clip(RoundedCornerShape(IdentityCardReferenceBackIconCornerDp.dp * scale))
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    TrackedAsyncImage(
                        trackKey = "badge_icon",
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(badgeIconUrl)
                            .crossfade(false)
                            .build(),
                        onTerminal = markTerminal,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.width(8.dp * scale))
                Text(
                    text = tr("|  卡片留言", ja = "|  メッセージ", en = "|  Message", hk = "|  卡片留言"),
                    color = Color.White,
                    fontSize = IdentityCardReferenceBackHeaderFontSp.sp * scale,
                    fontWeight = FontWeight.Medium
                )
            }

            // Center Message
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = IdentityCardReferenceBackMessageHorizontalPaddingDp.dp * scale),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = message.ifBlank { tr("未留言", ja = "メッセージなし", en = "No message", hk = "未留言") },
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = IdentityCardReferenceBackMessageFontSp.sp * scale,
                    fontWeight = FontWeight.Medium,
                    lineHeight = IdentityCardReferenceBackMessageLineHeightSp.sp * scale,
                    textAlign = TextAlign.Start
                )
            }

            // Bottom Right Name
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        bottom = IdentityCardReferenceBackBottomPaddingDp.dp * scale,
                        end = IdentityCardReferenceBackBottomPaddingDp.dp * scale
                    ),
                horizontalAlignment = Alignment.End
            ) {
                if (!residence.isNullOrBlank()) {
                    Text(
                        text = "—— $residence · $name",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = IdentityCardReferenceBackNameFontSp.sp * scale,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Text(
                        text = "—— $name",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = IdentityCardReferenceBackNameFontSp.sp * scale,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            }
        }
    }
}


internal fun buildMyIdentityCardForQr(profile: MgUserProfile?, cardProfile: CardProfile): IdentityCard? {
    if (profile == null) return null
    val style = cardProfile.cardStyle
    // Web 卡面不再使用硬编码 URL，而是通过 webCardId 让接收方解析
    val backgroundImageUrl: String? = null
    val backgroundGradient = if (style >= 3) {
        // Web 卡面不使用渐变背景，让接收方根据 webCardId 解析
        null
    } else {
        when ((style % 3 + 3) % 3) {
            1 -> listOf("#1565C0", "#42A5F5")
            2 -> listOf("#00C853", "#FFD600")
            else -> listOf("#FF6B00", "#FF9E00")
        }
    }
    return IdentityCard(
        id = profile.uid,
        name = profile.username,
        avatar = profile.avatarUrl.orEmpty(),
        signature = cardProfile.message,
        exchangeDate = System.currentTimeMillis(),
        cardStyle = style,
        backgroundGradient = backgroundGradient,
        backgroundImageUrl = backgroundImageUrl,
        message = cardProfile.message,
        residence = cardProfile.residence,
        webCardId = cardProfile.webCardId // 传递 webCardId 让接收方识别具体卡面
    )
}

internal const val IdentityQrPrefixV1 = "mgaide_card_v1:"
internal const val IdentityQrPrefixV2 = "mgaide_card_v2:"
internal const val IdentityQrMaxAgeMs = 5000L

internal data class IdentityQrPayload(
    val ts: Long,
    val card: IdentityCard
)

internal data class PreloadedQr(
    val payload: String,
    val bitmap: Bitmap?,
    val done: Boolean
)

internal sealed class IdentityQrParseResult {
    data class Ok(val card: IdentityCard) : IdentityQrParseResult()
    data object Expired : IdentityQrParseResult()
    data object Unsupported : IdentityQrParseResult()
    data object Invalid : IdentityQrParseResult()
}

internal fun buildIdentityCardQrPayload(card: IdentityCard, issuedAtMs: Long = System.currentTimeMillis()): String {
    val json = AppJson.gson.toJson(IdentityQrPayload(ts = issuedAtMs, card = card))
    val data = Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(Charsets.UTF_8))
    return IdentityQrPrefixV2 + data
}

internal sealed class IdentityQrParseDetail {
    data object NoPrefix : IdentityQrParseDetail()
    data object Base64Fail : IdentityQrParseDetail()
    data object JsonFail : IdentityQrParseDetail()
    data class Expired(val ageMs: Long) : IdentityQrParseDetail()
    data class Ok(val card: IdentityCard) : IdentityQrParseDetail()
}

internal fun parseIdentityCardFromQr(text: String): Pair<IdentityQrParseResult, IdentityQrParseDetail> {
    val (payloadText, isV2) = when {
        text.startsWith(IdentityQrPrefixV2) -> text.removePrefix(IdentityQrPrefixV2) to true
        text.startsWith(IdentityQrPrefixV1) -> text.removePrefix(IdentityQrPrefixV1) to false
        else -> return IdentityQrParseResult.Invalid to IdentityQrParseDetail.NoPrefix
    }

    val json = runCatching {
        // 尝试URL-safe解码（Android生成）
        String(Base64.getUrlDecoder().decode(payloadText), Charsets.UTF_8)
    }.getOrNull() ?: runCatching {
        // 尝试标准Base64解码（iOS生成，可能包含填充）
        String(Base64.getDecoder().decode(payloadText), Charsets.UTF_8)
    }.getOrNull() ?: return (IdentityQrParseResult.Invalid to IdentityQrParseDetail.Base64Fail)

    if (!isV2) {
        return IdentityQrParseResult.Unsupported to IdentityQrParseDetail.Base64Fail
    }

    val parsed = runCatching { AppJson.gson.fromJson(json, IdentityQrPayload::class.java) }.getOrNull()
        ?: return (IdentityQrParseResult.Invalid to IdentityQrParseDetail.JsonFail)

    val now = System.currentTimeMillis()
    val age = now - parsed.ts
    if (age < 0L || age > IdentityQrMaxAgeMs) {
        return IdentityQrParseResult.Expired to IdentityQrParseDetail.Expired(age)
    }

    return IdentityQrParseResult.Ok(parsed.card.copy(exchangeDate = now)) to IdentityQrParseDetail.Ok(parsed.card)
}

internal fun generateQrBitmap(text: String, sizePx: Int): Bitmap? {
    if (text.isBlank() || sizePx <= 0) return null
    val writer = QRCodeWriter()
    val hints = mapOf(
        EncodeHintType.MARGIN to 1
    )
    val matrix = runCatching { writer.encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints) }.getOrNull() ?: return null
    val w = matrix.width
    val h = matrix.height
    val bmp = runCatching { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return null
    for (y in 0 until h) {
        for (x in 0 until w) {
            bmp.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bmp
}

@Composable
internal fun IdentityQrDisplayCard(
    modifier: Modifier = Modifier,
    payload: String,
    preloadedPayload: String? = null,
    preloadedBitmap: Bitmap? = null,
    preloadedDone: Boolean = false
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // Use available width directly as we expect modifier to set size
        val sizePx = with(density) { (maxWidth * 0.8f).roundToPx() }
        val result by produceState(
            initialValue = Pair(
                if (payload == preloadedPayload) preloadedBitmap else null,
                (payload == preloadedPayload && (preloadedBitmap != null || preloadedDone))
            ),
            payload,
            sizePx,
            preloadedBitmap,
            preloadedDone,
            preloadedPayload
        ) {
            if (payload.isBlank() || sizePx <= 0) {
                value = Pair(null, false)
                return@produceState
            }
            if (payload == preloadedPayload && (preloadedBitmap != null || preloadedDone)) {
                value = Pair(preloadedBitmap, true)
                return@produceState
            }
            value = Pair(withContext(Dispatchers.Default) { generateQrBitmap(payload, sizePx) }, true)
        }

        val shape = RoundedCornerShape(16.dp)
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color.Transparent), // Transparent background
            contentAlignment = Alignment.Center
        ) {
            val bmp = result.first
            val done = result.second
            if (bmp != null) {
                androidx.compose.foundation.Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.85f) // QR takes 85% of the box
                )
            } else if (!done) {
                MgInfiniteProgressIndicator(
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = tr("二维码生成失败", ja = "QR コードの生成に失敗しました", en = "Failed to generate QR code", hk = "二維碼生成失敗"),
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
    }
}

@Composable
@androidx.camera.core.ExperimentalGetImage
internal fun IdentityQrScannerCard(
    modifier: Modifier = Modifier,
    blurEffect: androidx.compose.ui.graphics.RenderEffect? = null,
    active: Boolean = true,
    scanSession: Int = 0,
    onQrText: (String) -> Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasPermission = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    var granted by remember { mutableStateOf(hasPermission) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(16.dp)

        if (!active) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.5f), shape)
                )
            }
            return@Box
        }
        
        if (!granted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(MiuixTheme.colorScheme.surfaceVariant), // Placeholder bg if no permission
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(tr("需要相机权限", ja = "カメラの権限が必要です", en = "Camera permission needed", hk = "需要相機權限"), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        cornerRadius = 14.dp,
                        
                    ) {
                        Text(tr("授权并打开相机", ja = "許可してカメラを開く", en = "Allow and open camera", hk = "授權並開啟相機"))
                    }
                }
            }
            return@Box
        }

        val providerFuture = remember { ProcessCameraProvider.getInstance(context) }
        var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
        LaunchedEffect(providerFuture) {
            cameraProvider = withContext(Dispatchers.IO) {
                runCatching { providerFuture.get() }.getOrNull()
            }
        }

        val previewView = remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

        val scanner = remember { BarcodeScanning.getClient() }
        val analyzing = remember { AtomicBoolean(false) }
        val accepted = remember { AtomicBoolean(false) }
        val executor = remember { Executors.newSingleThreadExecutor() }

        LaunchedEffect(scanSession) {
            accepted.set(false)
            analyzing.set(false)
        }

        DisposableEffect(cameraProvider, lifecycleOwner) {
            val provider = cameraProvider
            if (provider == null) return@DisposableEffect onDispose {}

            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { imageProxy ->
                if (accepted.get()) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                val image = imageProxy.image
                if (image == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }
                if (!analyzing.compareAndSet(false, true)) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val inputImage = InputImage.fromMediaImage(image, imageProxy.imageInfo.rotationDegrees)
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val value = barcodes
                            .firstOrNull { it.valueType == Barcode.TYPE_TEXT || it.valueType == Barcode.TYPE_URL || it.valueType == Barcode.TYPE_UNKNOWN }
                            ?.rawValue
                            ?.trim()
                            .orEmpty()
                        if (value.isNotBlank()) {
                            val ok = onQrText(value)
                            if (ok) {
                                accepted.set(true)
                            }
                        }
                    }
                    .addOnCompleteListener {
                        analyzing.set(false)
                        imageProxy.close()
                    }
            }

            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }

            onDispose {
                runCatching { provider.unbindAll() }
                runCatching { executor.shutdown() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color.Transparent) // Transparent background
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = blurEffect
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.5f), shape)
            )
        }
    }
}

@Composable
internal fun IdentityDetectedCardContent(
    card: IdentityCard,
    tiltEnabled: Boolean,
    entranceAnimation: Boolean = true,
    onAssetsReadyChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    var spinCompleted by remember { mutableStateOf(false) }
    val spinAnim = remember { Animatable(0f) }
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.85f) }
    var assetsReady by remember(card.id, card.cardStyle, card.avatar, card.backgroundImageUrl) { mutableStateOf(false) }

    LaunchedEffect(card.id) {
        if (!entranceAnimation) {
            spinCompleted = true
            spinAnim.snapTo(0f)
            alphaAnim.snapTo(1f)
            scaleAnim.snapTo(1f)
            onAssetsReadyChanged?.invoke(true)
            return@LaunchedEffect
        }

        spinCompleted = false
        spinAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        scaleAnim.snapTo(0.85f)
        assetsReady = false
        snapshotFlow { assetsReady }.filter { it }.first()
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        spinAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
        spinCompleted = true
    }

    val baseRotationY = spinAnim.value * 720f
    val alpha = alphaAnim.value
    val scale = scaleAnim.value

    val (tiltX, tiltY, touchModifier) = rememberCardTiltState(
        enabled = tiltEnabled && spinCompleted,
        context = context
    )
    
    val cardShape = identityCardScaledShape(16.dp)

    Box(
        modifier = modifier
            .alpha(alpha)
            .graphicsLayer {
                shape = cardShape
                clip = true
                rotationX = if (spinCompleted) tiltX else 0f
                rotationY = baseRotationY + if (spinCompleted) tiltY else 0f
                scaleX = scale
                scaleY = scale
                cameraDistance = 12f * density
            }
            .then(touchModifier),
        contentAlignment = Alignment.Center
    ) {
        IdentityCard(
            name = card.name,
            uid = card.id,
            avatarUrl = card.avatar,
            style = card.cardStyle ?: 0,
            webCardId = card.webCardId,
            backgroundGradient = card.backgroundGradient,
            backgroundImageUrl = card.backgroundImageUrl,
            modifier = Modifier.fillMaxSize(),
            enableGlare = false,
            enableCraft = true,
            tiltXDeg = tiltX,
            tiltYDeg = tiltY,
            onAssetsReadyChanged = {
                assetsReady = it
                onAssetsReadyChanged?.invoke(it)
            }
        )
    }
}

@Composable
internal fun rememberCardTiltState(
    enabled: Boolean,
    context: Context
): Triple<Float, Float, Modifier> {
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationVector = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }

    var rawPitch by remember { mutableFloatStateOf(0f) }
    var rawRoll by remember { mutableFloatStateOf(0f) }

    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchRoll by remember { mutableFloatStateOf(0f) }
    var isTouching by remember { mutableStateOf(false) }

    DisposableEffect(enabled, rotationVector) {
        if (!enabled || rotationVector == null) return@DisposableEffect onDispose {}

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)

                rawPitch = orientation[1]
                rawRoll = orientation[2]
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val maxDeg = 15f
    val gyroPitchDeg = (-rawPitch * 57.29578f).coerceIn(-maxDeg, maxDeg)
    val gyroRollDeg = (rawRoll * 57.29578f).coerceIn(-maxDeg, maxDeg)

    val targetPitch = if (isTouching) touchPitch else gyroPitchDeg
    val targetRoll = if (isTouching) touchRoll else gyroRollDeg

    val animatedX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardTiltX_inline"
    )
    val animatedY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardTiltY_inline"
    )

    LaunchedEffect(enabled) {
        if (!enabled) {
            rawPitch = 0f
            rawRoll = 0f
        }
    }

    val touchModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { isTouching = true },
            onDragEnd = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDragCancel = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDrag = { change, dragAmount ->
                change.consumeAllChanges()
                touchPitch = (touchPitch - dragAmount.y * 0.2f).coerceIn(-maxDeg, maxDeg)
                touchRoll = (touchRoll + dragAmount.x * 0.2f).coerceIn(-maxDeg, maxDeg)
            }
        )
    }

    return Triple(animatedX, animatedY, touchModifier)
}

@Composable
internal fun rememberAlbumArtTiltState(
    enabled: Boolean,
    context: Context
): Triple<Float, Float, Modifier> {
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationVector = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }

    var rawPitch by remember { mutableFloatStateOf(0f) }
    var rawRoll by remember { mutableFloatStateOf(0f) }

    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchRoll by remember { mutableFloatStateOf(0f) }
    var isTouching by remember { mutableStateOf(false) }

    DisposableEffect(enabled, rotationVector) {
        if (!enabled || rotationVector == null) return@DisposableEffect onDispose {}

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)

                rawPitch = orientation[1]
                rawRoll = orientation[2]
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val maxDeg = 15f
    val gyroPitchDeg = (-rawPitch * 57.29578f).coerceIn(-maxDeg, maxDeg)
    val gyroRollDeg = (rawRoll * 57.29578f).coerceIn(-maxDeg, maxDeg)

    val targetPitch = if (isTouching) touchPitch else gyroPitchDeg
    val targetRoll = if (isTouching) touchRoll else gyroRollDeg

    val animatedX by animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "albumArtTiltX"
    )
    val animatedY by animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "albumArtTiltY"
    )

    LaunchedEffect(enabled) {
        if (!enabled) {
            rawPitch = 0f
            rawRoll = 0f
        }
    }

    val touchModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { isTouching = true },
            onDragEnd = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDragCancel = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDrag = { change, dragAmount ->
                change.consumeAllChanges()
                touchPitch = (touchPitch - dragAmount.y * 0.2f).coerceIn(-maxDeg, maxDeg)
                touchRoll = (touchRoll + dragAmount.x * 0.2f).coerceIn(-maxDeg, maxDeg)
            }
        )
    }

    return Triple(animatedX, animatedY, touchModifier)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

fun ExchangeCardHeader(
    dateText: String,
    cityText: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = dateText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface
        )
        if (!cityText.isNullOrBlank()) {
            Text(
                text = cityText,
                style = MaterialTheme.typography.bodySmall,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IdentityCardView(
    name: String,
    uid: String,
    avatarUrl: String?,
    style: Int = 0,
    webCardId: String? = null,
    backgroundGradient: List<String>? = null,
    backgroundImageUrl: String? = null,
    tiltXDeg: Float? = null,
    tiltYDeg: Float? = null,
    enableGlare: Boolean = true,
    enableCraft: Boolean = true,
    deferEnterUntilLoaded: Boolean = false,
    onAssetsReadyChanged: ((Boolean) -> Unit)? = null,
    onManifestJsonUpdated: (() -> Unit)? = null,
    shape: Shape = identityCardScaledShape(IdentityCardReferenceCornerRadiusDp.dp),
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    brandLabel: String = IdentityCardDefaultBrandLabel,
    // 2026-12-16 用户「交易页的闪付卡卡面一直用毛怪小镇卡面，不需要跟随用户的交换名片卡面」：
    // 传入非空 URL 时整张卡面的底图强制用它，且不再读/写本地 style manifest（WebCardStore 里
    // 所有网页卡都是 style=3，含交换来的卡，按 style 取会拿到用户换过的卡面）。
    forcedImageUrl: String? = null,
    contentOverlay: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val forcedImage = forcedImageUrl?.takeIf { it.isNotBlank() }
    val isAdmin = (uid == "Dev000") && name == "管理员"
    val normalizedWebCardId = webCardId?.trim().takeIf { !it.isNullOrBlank() }
    val unlocked by produceState(false, isAdmin, style, normalizedWebCardId, forcedImage) {
        value = if (forcedImage != null) {
            false
        } else {
            !isAdmin && style >= 3 && if (!normalizedWebCardId.isNullOrBlank()) {
                WebCardStore.getUnlockedCardIdsSuspend(context).contains(normalizedWebCardId)
            } else {
                WebCardStore.getUnlockedStylesSuspend(context).contains(style)
            }
        }
    }
    val gson = remember { AppJson.gson }
    val manifestKey = remember(style, normalizedWebCardId) {
        if (!normalizedWebCardId.isNullOrBlank()) "id:$normalizedWebCardId" else "style:$style"
    }
    var storedRaw by remember(manifestKey) { mutableStateOf<String?>(null) }
    LaunchedEffect(manifestKey, forcedImage) {
        if (forcedImage != null) return@LaunchedEffect
        val raw =
            if (!normalizedWebCardId.isNullOrBlank()) WebCardStore.getStoredManifestJsonByIdSuspend(context, normalizedWebCardId)
            else WebCardStore.getStoredManifestJsonByStyleSuspend(context, style)
        if (raw != storedRaw) {
            storedRaw = raw
            onManifestJsonUpdated?.invoke()
        }
    }
    LaunchedEffect(manifestKey, forcedImage) {
        if (forcedImage != null) return@LaunchedEffect
        if (style < 3) return@LaunchedEffect
        // Always fetch from the global catalog URL for web cards.
        val url = if (!normalizedWebCardId.isNullOrBlank()) {
            WebCardStore.getStoredManifestUrlSuspend(context, 3) ?: WebCardDefaults.DefaultManifestUrl
        } else {
            WebCardStore.getStoredManifestUrlSuspend(context, style) ?: WebCardDefaults.DefaultManifestUrl
        }
        val fetchedRaw = mineHttpGetTextTtlCached(url)?.trim().orEmpty()
        if (fetchedRaw.isBlank()) return@LaunchedEffect
        val fetchedPick =
            if (!normalizedWebCardId.isNullOrBlank()) {
                parseWebCardManifestWithRawByIdOrNull(fetchedRaw, gson, normalizedWebCardId)
            } else {
                parseWebCardManifestOrNull(fetchedRaw, gson, style = style)?.let { it to fetchedRaw }
            } ?: return@LaunchedEffect
        val (fetched, pickedRaw) = fetchedPick
        val fetchedLayers = fetched.layers?.count { it != null } ?: 0
        if (style == 3 && fetchedLayers < 2) return@LaunchedEffect
        val fetchedId = fetched.id?.trim().orEmpty()
        if (!normalizedWebCardId.isNullOrBlank()) {
            if (fetchedId.isNotBlank() && fetchedId != normalizedWebCardId) return@LaunchedEffect
            if (pickedRaw != storedRaw) {
                WebCardStore.setManifestUrlByIdSuspend(context, normalizedWebCardId, url)
                WebCardStore.setManifestJsonByIdSuspend(context, normalizedWebCardId, pickedRaw)
                storedRaw = pickedRaw
                onManifestJsonUpdated?.invoke()
            }
        } else {
            val current = parseWebCardManifestOrNull(storedRaw, gson, style = style)
            val currentId = current?.id?.trim().orEmpty()
            if (currentId.isNotBlank() && fetchedId.isNotBlank() && currentId != fetchedId) return@LaunchedEffect
            if (pickedRaw != storedRaw) {
                WebCardStore.setManifestJsonByStyleSuspend(context, style, pickedRaw)
                storedRaw = pickedRaw
                onManifestJsonUpdated?.invoke()
            }
        }
    }
    val storedManifest = remember(storedRaw, forcedImage) {
        if (forcedImage != null) {
            null
        } else {
            parseWebCardManifestOrNull(
                storedRaw,
                gson,
                style = if (normalizedWebCardId.isNullOrBlank()) style else null
            )
        }
    }
    val baseImageUrl = storedManifest?.resolvePrimaryImageUrl()?.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }
    val storedLink = baseImageUrl?.let { resolveCachedImageUrl(context, it) }
    // 当有 webCardId 时（交换来的卡片），不需要检查解锁状态，直接显示对方的卡面
    val isImageCard = (unlocked || !normalizedWebCardId.isNullOrBlank()) && !storedLink.isNullOrBlank()
    val finishId = FinishIdForStyle(style = style, manifestFinish = storedManifest?.resolvePrimaryCraftId())
    val resolvedImageUrl = forcedImage
        ?: backgroundImageUrl?.takeIf { it.isNotBlank() }
        ?: storedLink?.takeIf { isImageCard }
        // 当有 webCardId 时，优先使用 baseImageUrl（远程 URL），让 Coil 直接加载
        ?: baseImageUrl?.takeIf { !normalizedWebCardId.isNullOrBlank() }
        ?: if (style == 3 && normalizedWebCardId.isNullOrBlank()) MaoGuaiTownCardBackgroundUrl else null
    val resolvedGradientColors = parseGradientColorsOrNull(backgroundGradient) ?: identityCardDefaultGradientColors(style)
    val uidText = uid
    val assetSignature = remember(uidText, style, avatarUrl, resolvedImageUrl, storedRaw, forcedImage) {
        val rawHash = if (forcedImage != null) 0 else (storedRaw?.hashCode() ?: 0)
        "IdentityCardView|$uidText|$style|${avatarUrl.orEmpty()}|${resolvedImageUrl.orEmpty()}|$rawHash"
    }

    Card(
        modifier = modifier,
        cornerRadius = IdentityCardReferenceCornerRadiusDp.dp,
        
        colors = CardDefaults.defaultColors(color = Color.Transparent)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val layers = storedManifest?.layers
            val hasLayerStack = layers != null && layers.any { it != null }
            val debugLayerCount = layers?.count { it != null } ?: 0
                val webToken = remember(storedManifest, storedRaw) {
                    webCardVisualHash(storedManifest, storedRaw)
                }
            val layoutMaxWidth = maxWidth
            val expectedKeys = remember(assetSignature, hasLayerStack, layers, resolvedImageUrl, avatarUrl) {
                buildList {
                    if (!avatarUrl.isNullOrBlank()) add("avatar")
                    if (hasLayerStack) {
                        for ((idx, layer) in layers.orEmpty().withIndex()) {
                            val url = layer?.image?.trim().orEmpty()
                            if (url.isNotBlank()) add("layer_$idx")
                        }
                    } else if (!resolvedImageUrl.isNullOrBlank()) {
                        add("bg")
                    }
                }
            }
            val (markTerminal, isAllDone) = rememberImageTerminalTracker(assetSignature)
            // 兜底：个别图片迟迟无终态时超时放行，避免卡片永远不出现
            var assetsTimedOut by remember(assetSignature) { mutableStateOf(false) }
            LaunchedEffect(assetSignature) {
                delay(4000)
                assetsTimedOut = true
            }
            val assetsReady = isAllDone(expectedKeys) || assetsTimedOut
            LaunchedEffect(assetSignature, assetsReady) {
                onAssetsReadyChanged?.invoke(assetsReady)
            }
            val (enterAlpha, enterScale) = rememberDeferredEnter(
                signature = assetSignature,
                ready = assetsReady,
                enabled = deferEnterUntilLoaded
            )
            val clickEnabled = !deferEnterUntilLoaded || assetsReady
            val clickModifier =
                if (clickEnabled && (onClick != null || onLongClick != null)) {
                    Modifier.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick)
                } else {
                    Modifier
                }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(clickModifier)
                    .graphicsLayer {
                        alpha = enterAlpha
                        scaleX = enterScale
                        scaleY = enterScale
                    }
            ) {
                val layers = storedManifest?.layers
                val hasLayerStack = layers != null && layers.any { it != null }
                val debugLayerCount = layers?.count { it != null } ?: 0
                val webToken = remember(storedManifest, storedRaw) {
                    webCardVisualHash(storedManifest, storedRaw)
                }
            if (hasLayerStack) {
                val hasAnyLayerCraft = enableCraft && layers.orEmpty().any { layer ->
                    val craft = layer?.craft?.trim().orEmpty()
                    val craftId = craftToFinishId(craft)
                    !craftId.isNullOrBlank() && craftId.lowercase() != "web"
                }
                for ((idx, layer) in layers.orEmpty().withIndex()) {
                    if (layer == null) continue
                    val alpha = if (layer.translucent == true) 0.68f else 1f
                    val colorStr = layer.color?.trim().orEmpty()
                    val rgb = layer.rgb
                    if (colorStr.isNotBlank()) {
                        val hex = colorStr.removePrefix("0x").removePrefix("0X")
                        val argb = runCatching { android.graphics.Color.parseColor("#$hex") }.getOrNull()
                        if (argb != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.alpha = alpha }
                                    .background(Color(argb))
                            )
                        }
                    } else if (rgb != null && rgb.size >= 3) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.alpha = alpha }
                                .background(Color(rgb[0], rgb[1], rgb[2]))
                        )
                    }

                    val imgUrl = layer.image?.trim().orEmpty()
                    val normalizedImgUrl = imgUrl.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }.orEmpty()
                    val cacheKey = webCardCacheBustedUrl(normalizedImgUrl, webToken)
                    val model = rememberWebCardImageModel(context, normalizedImgUrl, webToken)
                    if (normalizedImgUrl.isNotBlank()) {
                        val request = ImageRequest.Builder(LocalContext.current)
                            .data(model)
                            .memoryCacheKey(cacheKey)
                            .diskCacheKey(cacheKey)
                            .crossfade(false)
                            .build()
                        if (layer.mainpic == true) {
                            TrackedMainPicAsyncImage(
                                trackKey = "layer_$idx",
                                request = request,
                                onTerminal = markTerminal,
                                modifier = Modifier.fillMaxSize(),
                                alpha = alpha
                            )
                        } else {
                            TrackedAsyncImage(
                                trackKey = "layer_$idx",
                                model = request,
                                onTerminal = markTerminal,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alpha = alpha
                            )
                        }
                        if (layer.dim == true) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.alpha = alpha }
                                    .background(Color.Black.copy(alpha = 0.22f))
                            )
                        }
                    }

                    val craft = layer.craft?.trim().orEmpty()
                    val craftId = craftToFinishId(craft)
                    if (enableCraft && !craftId.isNullOrBlank() && craftId.lowercase() != "web") {
                        BadgeFinishOverlay(
                            finishId = craftId,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.alpha = alpha },
                            tiltXDeg = tiltXDeg,
                            tiltYDeg = tiltYDeg
                        )
                    }
                }
                if (enableCraft) {
                    if (!hasAnyLayerCraft && finishId != null) {
                        BadgeFinishOverlay(
                            finishId = finishId,
                            modifier = Modifier.fillMaxSize(),
                            tiltXDeg = tiltXDeg,
                            tiltYDeg = tiltYDeg
                        )
                    }
                }
            } else if (resolvedImageUrl != null) {
                TrackedAsyncImage(
                    trackKey = "bg",
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(resolvedImageUrl)
                        .crossfade(false)
                        .build(),
                    onTerminal = markTerminal,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = resolvedGradientColors,
                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                end = Offset(Float.POSITIVE_INFINITY, 0f)
                            )
                        )
                )
            }

            if (BuildConfig.DEBUG && style >= 3) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(100f)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "layers=$debugLayerCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            val scale = rememberIdentityCardContentScale(layoutMaxWidth)

            if (enableCraft && unlocked && finishId != null && !hasLayerStack) {
                BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
            }

            TrackedAsyncImage(
                trackKey = "avatar",
                // 头像走本地文件缓存：源站多为 no-store，Coil 磁盘缓存会被跳过导致每次冷启动重下
                model = rememberAvatarFileModel(LocalContext.current, avatarUrl),
                onTerminal = markTerminal,
                modifier = Modifier
                    .padding((IdentityCardReferenceContentPaddingDp.dp * scale))
                    .size(IdentityCardReferenceAvatarSizeDp.dp * scale)
                    .clip(CircleShape)
                    .border(IdentityCardReferenceAvatarBorderDp.dp * scale, Color.White, CircleShape)
                    .align(Alignment.TopStart),
                contentScale = ContentScale.Crop
            )

            AdaptiveUsernameText(
                username = name,
                scale = scale,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        start = IdentityCardReferenceContentPaddingDp.dp * scale,
                        bottom = IdentityCardReferenceContentPaddingDp.dp * scale,
                        end = IdentityCardReferenceContentPaddingDp.dp * scale
                    )
            )

            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(IdentityCardReferenceRightSpacingDp.dp * scale),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = IdentityCardReferenceRightPaddingDp.dp * scale,
                        end = IdentityCardReferenceRightPaddingDp.dp * scale
                    )
                    .vertical()
            ) {
                val labelFontSp = maxOf(IdentityCardReferenceRightLabelFontSp * scale, IdentityCardMinRightLabelSp)
                val smallFontSp = maxOf(IdentityCardReferenceRightSmallFontSp * scale, IdentityCardMinRightSmallSp)

                Text(
                    text = brandLabel,
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = labelFontSp.sp,
                        lineHeight = labelFontSp.sp
                    )
                )



                Text(
                    text = "UID $uidText",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = smallFontSp.sp,
                        lineHeight = smallFontSp.sp
                    )
                )
            }
            
            if (enableGlare) {
                com.sennagiapp.mgaide.ui.components.CommonGlareOverlay(
                    tiltXDeg = tiltXDeg,
                    tiltYDeg = tiltYDeg
                )
            }
            contentOverlay()
            }
        }
    }
}

@Composable
fun MyIdentityCard(
    profile: MgUserProfile,
    style: Int = 0,
    webCardId: String? = null,
    modifier: Modifier = Modifier
) {
    IdentityCard(
        name = profile.username,
        uid = profile.uid,
        avatarUrl = profile.avatarUrl,
        style = style,
        webCardId = webCardId,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(IdentityCardAspectRatio)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyIdentityCard(
    profile: MgUserProfile,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
    style: Int = 0,
    webCardId: String? = null,
    enableShared: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val cardShape = identityCardScaledShape(16.dp)
    val cardModifier = modifier
        .aspectRatio(IdentityCardAspectRatio)
    IdentityCard(
        name = profile.username,
        uid = profile.uid,
        avatarUrl = profile.avatarUrl,
        style = style,
        webCardId = webCardId,
        modifier = cardModifier,
        shape = cardShape,
        enableGlare = false,
        enableCraft = true,
        onClick = onClick,
        onLongClick = onLongClick
    )
}

/**
 * 统一名片展示组件。
 *
 * 将长按预览中的名片视觉（比例、圆角缩放、正反面）封装为单一组件，
 * 所有需要显示名片的地方都应优先使用它，确保各处头像、文字、圆角等比例一致。
 *
 * @param enableFlip 点击是否翻转；为 false 时只展示正面，点击触发 onClick。
 * @param enableGlare 是否开启光晕效果；无动画场景建议 false。
 * @param enableCraft 是否开启工艺效果；无动画场景建议 false。
 * @param tiltXDeg/tiltYDeg 3D 倾斜角度，仅在需要交互倾斜时传入。
 * @param brandLabel 卡面右上角品牌小字，默认「MG Aide | 个人名信片」。
 * @param clipToShape 倾斜时是否按卡片形状裁切；旋转时会把四角切掉，按压倾斜场景可关闭
 * （内容本身已有圆角裁切，不会溢出）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IdentityCard(
    name: String,
    uid: String,
    avatarUrl: String?,
    style: Int,
    modifier: Modifier = Modifier,
    webCardId: String? = null,
    backgroundGradient: List<String>? = null,
    backgroundImageUrl: String? = null,
    forcedImageUrl: String? = null,
    message: String? = null,
    residence: String? = null,
    shape: Shape? = null,
    cornerRadius: Dp = IdentityCardReferenceCornerRadiusDp.dp,
    enableFlip: Boolean = false,
    initialFlipped: Boolean = false,
    showBack: Boolean = false,
    enableGlare: Boolean = false,
    enableCraft: Boolean = false,
    tiltXDeg: Float = 0f,
    tiltYDeg: Float = 0f,
    tiltRotatesCard: Boolean = true,
    deferEnterUntilLoaded: Boolean = true,
    frontOverlay: @Composable BoxScope.() -> Unit = {},
    backOverlay: @Composable BoxScope.() -> Unit = {},
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onAssetsReadyChanged: ((Boolean) -> Unit)? = null,
    interactionModifier: Modifier = Modifier,
    pressable: Boolean = true,
    brandLabel: String = IdentityCardDefaultBrandLabel,
    clipToShape: Boolean = true,
    // 换卡模糊（2026-11-05 用户口径："修一下卡面更替页的模糊切换动画，让他在卡面内进行"）：
    // 半径（px，视觉口径）在**绘制期**读，不逐帧重组卡片。⚠️ 必须挂在本组件自己的
    // 裁切层**内侧**：renderEffect 的模糊扩散不受节点边界约束，挂在外层时会糊出卡面轮廓
    //（卡面又带可按压/3D 翻转，视觉上就是"模糊跑出卡外"）；挂内侧则被卡面圆角裁切约束，
    // 并随 3D 翻转一起走。API31 以下无 renderEffect，退化为纯淡入淡出。
    blurRadiusPx: () -> Float = { 0f }
) {
    val density = LocalDensity.current.density
    var isFlipped by remember(style, webCardId, initialFlipped) { mutableStateOf(initialFlipped) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "identityCardFlip"
    )
    val backProgress = ((rotation - 90f) / 90f).coerceIn(0f, 1f)
    val visualTiltY = tiltYDeg

    val interactionSource = remember { MutableInteractionSource() }
    val pressModifier: Modifier = if (pressable)
        Modifier.pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
    else Modifier

    val clickModifier: Modifier = when {
        onLongClick != null -> pressModifier
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (enableFlip) isFlipped = !isFlipped
                    onClick?.invoke()
                },
                onLongClick = onLongClick
            )
        enableFlip || onClick != null -> pressModifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                if (enableFlip) isFlipped = !isFlipped
                onClick?.invoke()
            }
        else -> Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .then(clickModifier)
            .then(interactionModifier)
    ) {
        val referenceWidth = IdentityCardReferenceWidthDp.dp
        val rawScale = maxWidth / referenceWidth
        val scale = if (rawScale.isNaN() || rawScale.isInfinite()) 1f else rawScale.coerceIn(0.1f, 3f)
        val referenceShape = RoundedCornerShape(cornerRadius)
        val outerShape = shape ?: RoundedCornerShape(cornerRadius * scale)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.shape = outerShape
                    this.clip = clipToShape
                    this.rotationX = if (tiltRotatesCard) tiltXDeg else 0f
                    this.rotationY = rotation + (if (tiltRotatesCard) visualTiltY else 0f)
                    this.cameraDistance = 12f * density
                },
            contentAlignment = Alignment.Center
        ) {
            // 固定参考尺寸渲染，通过几何缩放适配实际大小，确保各处比例完全一致
            Box(
                modifier = Modifier
                    .requiredWidth(referenceWidth)
                    .requiredHeight(referenceWidth / IdentityCardAspectRatio)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        // 换卡模糊挂在裁切层内侧（见参数注释）。本层还要整体缩放 scale，
                        // renderEffect 先于缩放生效，所以半径按参考尺寸折算（÷ scale）
                        val radius = blurRadiusPx() / scale
                        renderEffect = if (Build.VERSION.SDK_INT >= 31 && radius > 0.1f) {
                            BlurEffect(radius, radius, TileMode.Clamp)
                        } else {
                            null
                        }
                    }
            ) {
                val showBackContent = rotation > 90f || showBack
                if (!showBackContent) {
                    IdentityCardView(
                        name = name,
                        uid = uid,
                        avatarUrl = avatarUrl,
                        style = style,
                        webCardId = webCardId,
                        backgroundGradient = backgroundGradient,
                        backgroundImageUrl = backgroundImageUrl,
                        forcedImageUrl = forcedImageUrl,
                        tiltXDeg = tiltXDeg,
                        tiltYDeg = visualTiltY,
                        enableGlare = enableGlare,
                        enableCraft = enableCraft,
                        deferEnterUntilLoaded = deferEnterUntilLoaded,
                        shape = referenceShape,
                        modifier = Modifier.fillMaxSize(),
                        onAssetsReadyChanged = onAssetsReadyChanged,
                        brandLabel = brandLabel
                    )
                } else {
                    IdentityCardBack(
                        name = name,
                        message = message?.takeIf { it.isNotBlank() } ?: " ",
                        uid = uid,
                        style = style,
                        webCardId = webCardId,
                        backgroundGradient = backgroundGradient,
                        backgroundImageUrl = backgroundImageUrl,
                        residence = residence,
                        enableCraft = false,
                        deferEnterUntilLoaded = deferEnterUntilLoaded,
                        shape = referenceShape,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f },
                        onAssetsReadyChanged = onAssetsReadyChanged
                    )
                }
            }
            // Overlay 在实际尺寸上，不随内容缩放
            if (rotation <= 90f && !showBack) {
                Box(modifier = Modifier.fillMaxSize()) {
                    frontOverlay()
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    backOverlay()
                }
            }
        }
    }
}
