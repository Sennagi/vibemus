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
import androidx.compose.material.icons.rounded.ChevronRight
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
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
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
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetTitleInset
import com.sennagiapp.mgaide.ui.components.LayeredOverscrollState
import com.sennagiapp.mgaide.ui.components.rememberLayeredBounceOverscroll
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.AnimatedVisibilityScope
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Phone
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.local.sanitizeExchangedCardMessage
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import coil.request.ImageRequest
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun FlippableIdentityCard(
    card: IdentityCard,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {}
) {
    val style = card.cardStyle ?: 0
    IdentityCard(
        name = card.name,
        uid = card.id,
        avatarUrl = card.avatar,
        style = style,
        webCardId = card.webCardId,
        backgroundGradient = card.backgroundGradient,
        backgroundImageUrl = card.backgroundImageUrl,
        message = sanitizeExchangedCardMessage(card.message) ?: sanitizeExchangedCardMessage(card.signature),
        residence = card.residence,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(IdentityCardAspectRatio),
        shape = identityCardScaledShape(16.dp),
        enableFlip = true,
        enableGlare = false,
        enableCraft = true,
        onLongClick = onLongClick
    )
}

/**
 * NexioUI 把整张弹窗卡贴底对齐后再下移「状态栏 + 5dp」（BlurBottomSheet.kt:291/295），
 * 卡底会探出屏幕这段距离 —— 内容末尾必须补回，否则最后一件东西贴住屏幕底缘、压手势条
 * （8.6.622 楼中楼弹窗同款根因）。平板走居中悬浮矩形（BlurBottomSheetTablet），无此裁切。
 */
@Composable
internal fun nexioSheetBottomCropCompensationDp(): Dp =
    if (LocalConfiguration.current.smallestScreenWidthDp >= 600) {
        0.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp
    }

@Composable
internal fun Modifier.nexioSheetBottomCropCompensation(): Modifier =
    height(nexioSheetBottomCropCompensationDp())

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IdentityCardDetailSheet(
    card: IdentityCard,
    onDismissRequest: () -> Unit,
    onDeleteCard: ((IdentityCard) -> Unit)?,
    onSaveCard: ((IdentityCard) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val deleteEnabled = onDeleteCard != null

    val dateTime = remember(card.exchangeDate) {
        Instant.ofEpochMilli(card.exchangeDate).atZone(ZoneId.systemDefault())
    }
    val dateText = remember(card.exchangeDate) {
        dateTime.toLocalDate().format(
            DateTimeFormatter.ofPattern(tr("yyyy年MM月dd日", ja = "yyyy年MM月dd日", en = "yyyy-MM-dd", hk = "yyyy年MM月dd日"))
        )
    }
    val timeText = remember(card.exchangeDate) {
        dateTime.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val locationText = remember(card.residence, card.exchangeCity) {
        card.exchangeCity?.takeIf { it.isNotBlank() } ?: "未知地点"
    }
    val coordinateText = remember(card.exchangeLatitude, card.exchangeLongitude) {
        val lat = card.exchangeLatitude
        val lon = card.exchangeLongitude
        if (lat == null || lon == null) {
            null
        } else {
            val latText = String.format(Locale.US, "%.6f", lat)
            val lonText = String.format(Locale.US, "%.6f", lon)
            tr("纬度 $latText，经度 $lonText", ja = "緯度 $latText、経度 $lonText", en = "Lat $latText, lon $lonText", hk = "緯度 $latText，經度 $lonText")
        }
    }
    var showCoordinates by rememberSaveable(card.id, card.exchangeDate) { mutableStateOf(false) }
    var showDepartureSheet by remember { mutableStateOf(false) }
    var departureUseCoordinates by remember { mutableStateOf(false) }
    var departureLat by remember { mutableStateOf<Double?>(null) }
    var departureLon by remember { mutableStateOf<Double?>(null) }
    var departureQuery by remember { mutableStateOf("") }
    
    // 修改地点相关状态 - 使用card的dbId作为key，确保每次打开不同卡片时重置状态
    var showEditLocationSheet by remember { mutableStateOf(false) }
    var editedLocationText by remember(card.dbId) { mutableStateOf(card.exchangeCity?.takeIf { it.isNotBlank() } ?: "未知地点") }
    var editedLatitude by remember(card.dbId) { mutableStateOf(card.exchangeLatitude?.toString() ?: "") }
    var editedLongitude by remember(card.dbId) { mutableStateOf(card.exchangeLongitude?.toString() ?: "") }
    // 记录原始值，用于判断是否需要添加"已编辑"后缀
    val originalLocation = remember(card.dbId) { card.exchangeCity?.takeIf { it.isNotBlank() } ?: "未知地点" }
    val originalLat = remember(card.dbId) { card.exchangeLatitude }
    val originalLon = remember(card.dbId) { card.exchangeLongitude }
    
    val displayLocationText = if (showCoordinates && coordinateText != null) coordinateText else editedLocationText
    val isLocationEdited = editedLocationText != originalLocation || editedLatitude.toDoubleOrNull() != originalLat || editedLongitude.toDoubleOrNull() != originalLon
    val finalLocationText = if (isLocationEdited && !showCoordinates) "${editedLocationText}（已编辑）" else displayLocationText

    val scope = rememberCoroutineScope()
    var isDeletePending by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val deleteProgress = remember { Animatable(0f) }

    TemplateActionSheet(
        title = card.name,
        leftIcon = MgaideIcons.Close,
        rightIcon = if (isDeletePending) Icons.Rounded.Refresh else MgaideIcons.Delete,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = {
            if (!deleteEnabled) return@TemplateActionSheet
            if (!isDeleting) {
                isDeletePending = !isDeletePending
            }
        },
        showRightButton = deleteEnabled,
        // 2026-12-05 用户「名片的上顶距加大到 40dp，下面的地点底距加大到 20dp」：
        // 顶距/底距都在内容里自己排（contentTopSpacing 归零），见本内容块两处 Spacer。
        contentTopSpacing = 0.dp,
        bottomPadding = 20.dp,
        dismissOnRightClick = false
    ) {
        val dismissSheet = LocalTemplateActionSheetDismiss.current
        val densityState = LocalDensity.current
        var spinCompleted by remember { mutableStateOf(false) }
        val spinAnim = remember { Animatable(0f) }
        val alphaAnim = remember { Animatable(0f) }
        val scaleAnim = remember { Animatable(0.85f) }
        var assetsReady by remember(card.id, card.cardStyle, card.avatar, card.backgroundImageUrl) { mutableStateOf(false) }

        LaunchedEffect(card.id) {
            spinCompleted = false
            spinAnim.snapTo(0f)
            alphaAnim.snapTo(0f)
            scaleAnim.snapTo(0.85f)
            isDeletePending = false
            isDeleting = false
            deleteProgress.snapTo(0f)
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

        val style = card.cardStyle ?: 0
        val isAdmin = (card.id == "0" || card.id == "00000") && card.name == "管理员"
        val baseRotationY = spinAnim.value * 720f
        val alpha = alphaAnim.value
        val scale = scaleAnim.value
        val crackProgress = deleteProgress.value

        var isFlipped by remember { mutableStateOf(false) }
        val rotation by animateFloatAsState(
            targetValue = if (isFlipped) 180f else 0f,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "cardFlip"
        )

        val (tiltXRaw, tiltYRaw, touchModifierRaw) = rememberCardTiltState(
            enabled = spinCompleted && !isDeleting,
            context = context
        )
        val tiltX = tiltXRaw
        val tiltY = tiltYRaw
        val touchModifier = touchModifierRaw
        val backProgress = ((rotation - 90f) / 90f).coerceIn(0f, 1f)
        val visualTiltY = tiltY
        val cardTiltX = if (spinCompleted) tiltX else 0f
        val cardTiltY = if (spinCompleted) visualTiltY else 0f

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 标题栏是覆盖层（视口从卡顶铺起）：先让出标题栏 inset，再留 40dp 顶距到名片
            //（2026-12-05 用户「名片的上顶距加大到 40dp」）
            Spacer(modifier = Modifier.height(LocalMgaideSheetTitleInset.current + 40.dp))

            val cardShape = identityCardScaledShape(16.dp)

            // Common card content for reuse in split parts
            val CardContent = @Composable { modifier: Modifier ->
                Box(modifier = modifier) {
                    IdentityCard(
                        name = card.name,
                        uid = card.id,
                        avatarUrl = card.avatar,
                        style = card.cardStyle ?: 0,
                        webCardId = card.webCardId,
                        backgroundGradient = card.backgroundGradient,
                        backgroundImageUrl = card.backgroundImageUrl,
                        modifier = Modifier.fillMaxSize(),
                        shape = cardShape,
                        enableFlip = false,
                        enableGlare = true,
                        enableCraft = true,
                        tiltXDeg = cardTiltX,
                        tiltYDeg = cardTiltY,
                        deferEnterUntilLoaded = false,
                        onAssetsReadyChanged = { assetsReady = it }
                    )

                    if (isDeletePending && !isDeleting) {
                         val overlayColor = MiuixTheme.colorScheme.error.copy(
                            alpha = 0.78f
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(overlayColor)
                        )
                    }
                }
            }

            if (!isDeleting) {
                // Normal state or Pending Delete state (not yet cracked)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.81f)
                        .aspectRatio(IdentityCardAspectRatio)
                        .alpha(alpha)
                        .graphicsLayer {
                            rotationY = baseRotationY + rotation
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                        .then(touchModifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                             if (!isDeletePending) {
                                 isFlipped = !isFlipped
                             }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (rotation <= 90f) {
                        CardContent(Modifier.fillMaxSize())
                        
                        if (isDeletePending) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        isDeleting = true
                                        scope.launch {
                                            deleteProgress.snapTo(0f)
                                            deleteProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(
                                                    durationMillis = 600,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                            dismissSheet {
                                                onDeleteCard?.invoke(card)
                                                onDismissRequest()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("点一下确认删除", ja = "もう一度タップで削除", en = "Tap again to delete", hk = "點一下確認刪除"),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            IdentityCard(
                                name = card.name,
                                uid = card.id,
                                avatarUrl = card.avatar,
                                style = card.cardStyle ?: 0,
                                webCardId = card.webCardId,
                                backgroundGradient = card.backgroundGradient,
                                backgroundImageUrl = card.backgroundImageUrl,
                                message = sanitizeExchangedCardMessage(card.message) ?: sanitizeExchangedCardMessage(card.signature),
                                residence = card.residence,
                                modifier = Modifier.fillMaxSize(),
                                shape = cardShape,
                                enableFlip = false,
                                showBack = true,
                                enableGlare = true,
                                enableCraft = true,
                                tiltXDeg = cardTiltX,
                                tiltYDeg = cardTiltY,
                                deferEnterUntilLoaded = false
                            )

                            if (isDeletePending && !isDeleting) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f }
                                ) {
                                    val overlayColor = MiuixTheme.colorScheme.error.copy(alpha = 0.78f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(overlayColor)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                isDeleting = true
                                                scope.launch {
                                                    deleteProgress.snapTo(0f)
                                                    deleteProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = 600,
                                                            easing = FastOutSlowInEasing
                                                        )
                                                    )
                                                    dismissSheet {
                                                        onDeleteCard?.invoke(card)
                                                        onDismissRequest()
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tr("点一下确认删除", ja = "もう一度タップで削除", en = "Tap again to delete", hk = "點一下確認刪除"),
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Deleting state - Split animation
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.81f)
                        .aspectRatio(IdentityCardAspectRatio)
                        .alpha(alpha)
                        .graphicsLayer {
                            rotationY = baseRotationY
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                ) {
                    // Left Part
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // 稍微向左偏移一点点，主要靠旋转
                                translationX = -10f * crackProgress * density
                                // 向下一点点，模拟重力
                                translationY = 10f * crackProgress * density
                                rotationZ = -12.75f * crackProgress
                                cameraDistance = 12f * density
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                clip = true
                                shape = GenericShape { size, _ ->
                                    moveTo(0f, 0f)
                                    lineTo(size.width * 0.5f, 0f)
                                    // Jagged line down the middle
                                    var y = 0f
                                    val steps = 10
                                    val stepHeight = size.height / steps
                                    val centerX = size.width * 0.5f
                                    for (i in 1..steps) {
                                        y = i * stepHeight
                                        val xOffset = if (i % 2 == 0) 6f else -6f
                                        lineTo(centerX + xOffset * density, y)
                                    }
                                    lineTo(0f, size.height)
                                    close()
                                }
                            }
                    ) {
                        CardContent(Modifier.fillMaxSize())
                    }

                    // Right Part
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = 10f * crackProgress * density
                                translationY = 10f * crackProgress * density
                                rotationZ = 12.75f * crackProgress
                                cameraDistance = 12f * density
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                clip = true
                                shape = GenericShape { size, _ ->
                                    moveTo(size.width, 0f)
                                    lineTo(size.width * 0.5f, 0f)
                                    // Jagged line down the middle (matching left part)
                                    var y = 0f
                                    val steps = 10
                                    val stepHeight = size.height / steps
                                    val centerX = size.width * 0.5f
                                    for (i in 1..steps) {
                                        y = i * stepHeight
                                        val xOffset = if (i % 2 == 0) 6f else -6f
                                        lineTo(centerX + xOffset * density, y)
                                    }
                                    lineTo(size.width, size.height)
                                    close()
                                }
                            }
                    ) {
                        CardContent(Modifier.fillMaxSize())
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "$dateText | $timeText",
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = finalLocationText,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (coordinateText != null) {
                            showCoordinates = !showCoordinates
                        }
                    },
                    onLongClick = {
                        // 长按直接显示导航选择弹窗，不再判断单/双导航
                        val lat = card.exchangeLatitude
                        val lon = card.exchangeLongitude
                        val hasCoordinates = lat != null && lon != null
                        val addressQuery = editedLocationText.takeIf { it.isNotBlank() && it != "未知地点" }.orEmpty()
                        val openByCoordinates = hasCoordinates && (showCoordinates || addressQuery.isBlank())
                        
                        departureUseCoordinates = openByCoordinates
                        departureLat = lat
                        departureLon = lon
                        departureQuery = addressQuery
                        showDepartureSheet = true
                    }
                )
            )

            // 底距 = 20dp（bottomPadding）+ 补回 NexioUI「状态栏+5dp」卡底探出屏幕的裁切，
            // 让地点行与手势条之间留足 20dp 可见间距（2026-12-05 用户口径）
            Spacer(modifier = Modifier.nexioSheetBottomCropCompensation())
        }
    }

    if (showDepartureSheet) {
        val mapOptions = remember(context) { installedMapApps(context) }
        TemplateActionSheet(
            title = tr("出发", ja = "出発", en = "Navigate", hk = "出發"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Close,
            onDismissRequest = { showDepartureSheet = false },
            onLeftClick = { showDepartureSheet = false },
            onRightClick = { showDepartureSheet = false },
            // 2026-12-05 用户「出发弹窗顶距大过头了」：撤掉 626 加的 titleInset+40dp，
            // 恢复模板默认顶距（contentTopSpacing 8dp）；底距口径（20dp+裁切补偿）保留
            showRightButton = false,
            bottomPadding = 20.dp
        ) {
            // 2026-12-05 用户「顶距让你稍微改改怎么又直接没了」：627 恢复的只是模板默认的
            // contentTopSpacing 8dp，但 NexioUI 标题栏是覆盖层、不参与布局，内容初始顶距
            // 必须自己让 —— 与 WebDAV 同步弹窗同口径，垫 sheetTitleBarInset。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = sheetTitleBarInset),
            ) {
                mapOptions.forEach { kind ->
                    val (title, subtitle, iconRes) = when (kind) {
                        MapAppKind.Amap -> Triple(
                            tr("高德地图", ja = "Amap", en = "Amap", hk = "高德地圖"),
                            if (departureUseCoordinates) {
                                tr("打开坐标点", ja = "座標を開く", en = "Open coordinates", hk = "開啟座標點")
                            } else {
                                tr("跳转到高德进行地点搜索", ja = "Amap で場所を検索", en = "Search this place in Amap", hk = "跳轉到高德進行地點搜尋")
                            },
                            R.drawable.gdm
                        )
                        MapAppKind.Baidu -> Triple(
                            tr("百度地图", ja = "Baidu Maps", en = "Baidu Maps", hk = "百度地圖"),
                            if (departureUseCoordinates) {
                                tr("打开坐标点", ja = "座標を開く", en = "Open coordinates", hk = "開啟座標點")
                            } else {
                                tr("跳转到百度进行地点搜索", ja = "Baidu Maps で場所を検索", en = "Search this place in Baidu Maps", hk = "跳轉到百度進行地點搜尋")
                            },
                            R.drawable.bdm
                        )
                    }
                    Card(
                        onClick = {
                            val lat = departureLat
                            val lon = departureLon
                            if (departureUseCoordinates && lat != null && lon != null) {
                                openMapCoordinateNavi(context, kind, lat, lon)
                            } else {
                                openMapSearch(context, kind, departureQuery)
                            }
                            showDepartureSheet = false
                        },
                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .height(70.dp),
                        
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MiuixTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    color = MiuixTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                }
                
                // 修改地点选项
                Card(
                    onClick = {
                        showDepartureSheet = false
                        showEditLocationSheet = true
                    },
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(70.dp),
                    
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.primary.copy(alpha = 0.1f),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("修改地点", ja = "場所を変更", en = "Edit location", hk = "修改地點"),
                                color = MiuixTheme.colorScheme.onBackground,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tr("修改地名和经纬度坐标", ja = "地名と緯度経度を変更", en = "Edit place name and coordinates", hk = "修改地名同經緯度座標"),
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }

            // 底距 = 20dp（bottomPadding）+ 补回 NexioUI「状态栏+5dp」卡底探出屏幕的裁切
            Spacer(modifier = Modifier.nexioSheetBottomCropCompensation())
        }
    }

    // 修改地点弹窗
    if (showEditLocationSheet) {
        EditLocationSheet(
            currentLocation = editedLocationText,
            currentLatitude = editedLatitude,
            currentLongitude = editedLongitude,
            originalLocation = originalLocation,
            originalLatitude = originalLat,
            originalLongitude = originalLon,
            onDismissRequest = { showEditLocationSheet = false },
            onConfirm = { newLocation, newLat, newLon ->
                // 判断是否需要添加"已编辑"后缀
                val isLocationChanged = newLocation != originalLocation
                val isLatChanged = newLat.toDoubleOrNull() != originalLat
                val isLonChanged = newLon.toDoubleOrNull() != originalLon
                val hasChanged = isLocationChanged || isLatChanged || isLonChanged
                
                // 如果用户改回原始值，去掉后缀；否则添加后缀（如果还没有的话）
                val finalLocation = when {
                    !hasChanged -> {
                        // 改回原始值，去掉后缀
                        newLocation.removeSuffix("（已编辑）").removeSuffix("(已编辑)")
                    }
                    newLocation.endsWith("（已编辑）") || newLocation.endsWith("(已编辑)") -> {
                        // 已经有后缀，保持不变
                        newLocation
                    }
                    else -> {
                        // 需要添加后缀
                        newLocation + "（已编辑）"
                    }
                }
                
                editedLocationText = finalLocation
                editedLatitude = newLat
                editedLongitude = newLon
                showEditLocationSheet = false
                
                // 保存到数据库
                val updatedCard = card.copy(
                    exchangeCity = finalLocation,
                    exchangeLatitude = newLat.toDoubleOrNull(),
                    exchangeLongitude = newLon.toDoubleOrNull()
                )
                onSaveCard?.invoke(updatedCard)
            }
        )
    }
}

@Composable
fun WebCardStyleDetailSheet(
    title: String,
    name: String,
    uid: String,
    avatarUrl: String?,
    residence: String?,
    message: String?,
    onDismissRequest: () -> Unit,
    onDeleteCard: (() -> Unit)?,
    style: Int = 3,
    webCardId: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val deleteEnabled = onDeleteCard != null

    val scope = rememberCoroutineScope()
    var isDeletePending by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val deleteProgress = remember { Animatable(0f) }

    TemplateActionSheet(
        title = title,
        leftIcon = MgaideIcons.Close,
        rightIcon = if (isDeletePending) Icons.Rounded.Refresh else MgaideIcons.Delete,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = {
            if (!deleteEnabled) return@TemplateActionSheet
            if (!isDeleting) {
                isDeletePending = !isDeletePending
            }
        },
        showRightButton = deleteEnabled,
        bottomPadding = 48.dp,
        dismissOnRightClick = false
    ) {
        val dismissSheet = LocalTemplateActionSheetDismiss.current
        var spinCompleted by remember { mutableStateOf(false) }
        val spinAnim = remember { Animatable(0f) }
        val alphaAnim = remember { Animatable(0f) }
        val scaleAnim = remember { Animatable(0.85f) }
        var assetsReady by remember(style, webCardId, title, uid, avatarUrl) { mutableStateOf(false) }

        LaunchedEffect(style, webCardId, title) {
            spinCompleted = false
            spinAnim.snapTo(0f)
            alphaAnim.snapTo(0f)
            scaleAnim.snapTo(0.85f)
            isDeletePending = false
            isDeleting = false
            deleteProgress.snapTo(0f)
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
        val crackProgress = deleteProgress.value

        val (tiltX, tiltY, touchModifier) = rememberCardTiltState(
            enabled = spinCompleted && !isDeleting,
            context = context
        )

        var isFlipped by remember { mutableStateOf(false) }
        val rotation by animateFloatAsState(
            targetValue = if (isFlipped) 180f else 0f,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "webCardStyleFlip"
        )
        val backProgress = ((rotation - 90f) / 90f).coerceIn(0f, 1f)
        val visualTiltY = tiltY
        val cardTiltX = if (spinCompleted) tiltX else 0f
        val cardTiltY = if (spinCompleted) visualTiltY else 0f
        val displayMessage = message?.takeIf { it.isNotBlank() } ?: " "
        val displayResidence = residence?.takeIf { it.isNotBlank() }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            val cardShape = identityCardScaledShape(16.dp)
            val CardContent = @Composable { modifier: Modifier ->
                Box(modifier = modifier) {
                    IdentityCard(
                        name = name,
                        uid = uid,
                        avatarUrl = avatarUrl,
                        style = style,
                        webCardId = webCardId,
                        modifier = Modifier.fillMaxSize(),
                        shape = cardShape,
                        enableFlip = false,
                        enableGlare = true,
                        enableCraft = true,
                        tiltXDeg = cardTiltX,
                        tiltYDeg = cardTiltY,
                        deferEnterUntilLoaded = false,
                        onAssetsReadyChanged = { assetsReady = it }
                    )

                    if (isDeletePending && !isDeleting) {
                        val overlayColor = MiuixTheme.colorScheme.error.copy(alpha = 0.78f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(overlayColor)
                        )
                    }
                }
            }

            if (!isDeleting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.81f)
                        .aspectRatio(IdentityCardAspectRatio)
                        .alpha(alpha)
                        .graphicsLayer {
                            rotationY = baseRotationY + rotation
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                        .then(touchModifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isDeletePending) isFlipped = !isFlipped
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (rotation <= 90f) {
                        CardContent(Modifier.fillMaxSize())
                        if (isDeletePending && !isDeleting) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        isDeleting = true
                                        scope.launch {
                                            deleteProgress.snapTo(0f)
                                            deleteProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(
                                                    durationMillis = 600,
                                                    easing = FastOutSlowInEasing
                                                )
                                            )
                                            dismissSheet {
                                                onDeleteCard?.invoke()
                                                onDismissRequest()
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("点一下确认删除", ja = "もう一度タップで削除", en = "Tap again to delete", hk = "點一下確認刪除"),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            IdentityCard(
                                name = name,
                                uid = uid,
                                avatarUrl = avatarUrl,
                                style = style,
                                webCardId = webCardId,
                                message = displayMessage,
                                residence = displayResidence,
                                modifier = Modifier.fillMaxSize(),
                                shape = cardShape,
                                enableFlip = false,
                                showBack = true,
                                enableGlare = true,
                                enableCraft = true,
                                tiltXDeg = cardTiltX,
                                tiltYDeg = cardTiltY,
                                deferEnterUntilLoaded = false
                            )
                            if (isDeletePending && !isDeleting) {
                                val overlayColor = MiuixTheme.colorScheme.error.copy(alpha = 0.78f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(overlayColor)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                isDeleting = true
                                                scope.launch {
                                                    deleteProgress.snapTo(0f)
                                                    deleteProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = 600,
                                                            easing = FastOutSlowInEasing
                                                        )
                                                    )
                                                    dismissSheet {
                                                        onDeleteCard?.invoke()
                                                        onDismissRequest()
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tr("点一下确认删除", ja = "もう一度タップで削除", en = "Tap again to delete", hk = "點一下確認刪除"),
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.81f)
                        .aspectRatio(IdentityCardAspectRatio)
                        .alpha(alpha)
                        .graphicsLayer {
                            rotationY = baseRotationY
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = -10f * crackProgress * density
                                translationY = 10f * crackProgress * density
                                rotationZ = -12.75f * crackProgress
                                cameraDistance = 12f * density
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                clip = true
                                shape = GenericShape { size, _ ->
                                    moveTo(0f, 0f)
                                    lineTo(size.width * 0.5f, 0f)
                                    var y = 0f
                                    val steps = 10
                                    val stepHeight = size.height / steps
                                    val centerX = size.width * 0.5f
                                    for (i in 1..steps) {
                                        y = i * stepHeight
                                        val xOffset = if (i % 2 == 0) 6f else -6f
                                        lineTo(centerX + xOffset * density, y)
                                    }
                                    lineTo(0f, size.height)
                                    close()
                                }
                            }
                    ) {
                        CardContent(Modifier.fillMaxSize())
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = 10f * crackProgress * density
                                translationY = 10f * crackProgress * density
                                rotationZ = 12.75f * crackProgress
                                cameraDistance = 12f * density
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                clip = true
                                shape = GenericShape { size, _ ->
                                    moveTo(size.width, 0f)
                                    lineTo(size.width * 0.5f, 0f)
                                    var y = 0f
                                    val steps = 10
                                    val stepHeight = size.height / steps
                                    val centerX = size.width * 0.5f
                                    for (i in 1..steps) {
                                        y = i * stepHeight
                                        val xOffset = if (i % 2 == 0) 6f else -6f
                                        lineTo(centerX + xOffset * density, y)
                                    }
                                    lineTo(size.width, size.height)
                                    close()
                                }
                            }
                    ) {
                        CardContent(Modifier.fillMaxSize())
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

