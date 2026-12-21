package com.sennagiapp.mgaide.ui.mine

import com.sennagiapp.mgaide.MGAideApplication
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
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetTitleInset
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
import com.sennagiapp.mgaide.ui.i18n.tr

internal enum class IdentitySheetTransport {
    Nearby,
    Qr
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.camera.core.ExperimentalGetImage
@Composable
internal fun IdentityExchangeSheet(
    profile: MgUserProfile?,
    detectedCard: IdentityCard?,
    cardProfile: CardProfile,
    onSaveScannedCard: (IdentityCard) -> Unit,
    onConfirmDetectedCard: () -> Unit,
    onDismissDetectedCard: () -> Unit,
    onNearbyCardDetected: (IdentityCard) -> Unit,
    onDismissRequest: () -> Unit
) {
    val dismiss = com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel
    var showQrCamera by remember { mutableStateOf(false) }
    var qrResultCard by remember { mutableStateOf<IdentityCard?>(null) }
    var lastQrInvalidToastAt by remember { mutableLongStateOf(0L) }
    var qrScannerSession by remember { mutableStateOf(0) }
    var qrReturnRequested by remember { mutableStateOf(false) }

    // 靠近交换状态
    val nearbyTransport = com.sennagiapp.mgaide.data.sync.NearbyCardTransport
    // 强信号事件已直接携带设备快照，无需再订阅设备列表（少一次重组）
    val homeStrongSignalEvent by nearbyTransport.homeStrongSignalEvent.collectAsState()
    val homeCardReceivedEvent by nearbyTransport.homeCardReceivedEvent.collectAsState()

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val cardWidth = (screenWidth * 0.78f).coerceIn(240.dp, 360.dp)
    val cardHeight = cardWidth / IdentityCardAspectRatio
    val minContentHeight = (cardHeight + 40.dp).coerceAtMost(260.dp)
    val qrSizePx = with(LocalDensity.current) { (cardWidth * 0.8f).roundToPx() }
    val myQrCard = remember(profile, cardProfile) { buildMyIdentityCardForQr(profile, cardProfile) }

    // 名片缓存和蓝牙初始化（权限已在 MainActivity 申请）
    LaunchedEffect(myQrCard) {
        myQrCard?.let { nearbyTransport.setHomeCard(it) }
        nearbyTransport.initialize(context)
        val deviceId = profile?.uid ?: ""
        val deviceName = profile?.username ?: tr("未知设备", ja = "不明なデバイス", en = "Unknown device", hk = "未知設備")
        val avatarUrl = profile?.avatarUrl ?: ""
        val isAdmin = profile?.uid == "Dev000" || profile?.username == "管理员"
        nearbyTransport.startHomeDetection(
            context,
            deviceId,
            deviceName,
            avatarUrl,
            isAdmin
        )
    }

    // 清理
    DisposableEffect(Unit) {
        onDispose {
            nearbyTransport.stopHomeDetection()
        }
    }

    // 弹窗关闭时清理靠近模式状态
    DisposableEffect(Unit) {
        onDispose {
            nearbyTransport.stopHomeDetection()
        }
    }

    // 监听到强信号设备，自动发送名片；使用 viewModelScope 避免 Composable 退出组合后协程被取消
    LaunchedEffect(homeStrongSignalEvent, myQrCard) {
        homeStrongSignalEvent?.let { device ->
            myQrCard?.let { card ->
                musicViewModel.sendHomeCardViaGatt(context, device, card)
            }
            nearbyTransport.clearHomeStrongSignalEvent()
        }
    }

    // 监听收到名片事件：触发外部确认弹窗，而不是直接保存
    LaunchedEffect(homeCardReceivedEvent) {
        homeCardReceivedEvent?.let { receivedCard ->
            android.util.Log.d("NearbyCard", "[UI] 靠近交换收到名片: ${receivedCard.name}")
            // 弹出确认弹窗期间暂停本机广播与自动交换，确认/关闭后恢复
            nearbyTransport.pauseHomeExchange()
            onNearbyCardDetected(receivedCard)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            nearbyTransport.clearHomeCardReceivedEvent()
        }
    }

    // 确认交换弹窗关闭（确认或取消）后恢复广播与自动交换
    LaunchedEffect(detectedCard) {
        if (detectedCard == null) {
            nearbyTransport.resumeHomeExchange()
        }
    }

    val qrTimeBucket by produceState(
        initialValue = 0L,
        myQrCard?.id
    ) {
        if (myQrCard == null) {
            value = 0L
            return@produceState
        }
        while (true) {
            value = System.currentTimeMillis() / 5000L
            delay(250)
        }
    }
    val qrPayloadForDisplay = remember(myQrCard, qrTimeBucket) {
        val card = myQrCard ?: return@remember ""
        buildIdentityCardQrPayload(card, qrTimeBucket * 5000L)
    }
    val preloadedQr by produceState(
        initialValue = PreloadedQr(payload = "", bitmap = null, done = false),
        qrPayloadForDisplay,
        qrSizePx
    ) {
        if (qrPayloadForDisplay.isBlank() || qrSizePx <= 0) {
            value = PreloadedQr(payload = qrPayloadForDisplay, bitmap = null, done = false)
            return@produceState
        }
        value = PreloadedQr(
            payload = qrPayloadForDisplay,
            bitmap = withContext(Dispatchers.Default) { generateQrBitmap(qrPayloadForDisplay, qrSizePx) },
            done = true
        )
    }

    val close = {
        onDismissDetectedCard()
        onDismissRequest()
    }

    val title = tr("名片交换", ja = "名刺交換", en = "Card exchange", hk = "名片交換")
    val subtitle = tr("扫码传递 或者 打开蓝牙靠近交换", ja = "スキャン、または Bluetooth で近づけて交換", en = "Scan, or turn on Bluetooth and tap devices together", hk = "掃碼傳遞 或者 開啟藍牙靠近交換")
    // 2026-12-16 用户「名片交换弹窗的初始顶距底距需要优化」：
    // 与全工程连底弹窗统一口径（DonateBindDialog / 厦门出发弹窗同一公式）：
    //   顶 = 标题栏顶距（NexioUI 标题栏浮在内容之上、不参与布局，首项必须自己让）；
    //   底 = 手机「状态栏 + 5dp + 24dp」抵消 NexioUI 整卡下移「状态栏 + 5dp」，平板只 24dp。
    val sheetIsTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val sheetTopInset = LocalMgaideSheetTitleInset.current
    val sheetBottomInset = if (sheetIsTablet) {
        24.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp + 24.dp
    }

    val isQrSuccess = qrResultCard != null
    val rightIcon = if (showQrCamera) MgaideIcons.Send else MgaideIcons.Scan
    val showRightButton = !isQrSuccess

    var showSheet by remember { mutableStateOf(true) }

    LaunchedEffect(showSheet) {
        if (!showSheet) {
            // 等退出动画（400ms）播完后再执行 close()，与原 onDismissFinished 语义一致
            delay(400)
            close()
        }
    }

    MgaideBlurBottomSheet(
        show = showSheet,
        title = title,
        backdrop = null,
        onDismissRequest = {
            showSheet = false
        },
        startAction = {
            SheetGlassIconButton(
                onClick = {
                    if (isQrSuccess) {
                        qrReturnRequested = true
                    } else {
                        showSheet = false
                    }
                },
                icon = if (isQrSuccess) MgaideIcons.Back else MgaideIcons.Close,
                contentDescription = if (isQrSuccess) tr("返回", ja = "戻る", en = "Back", hk = "返回") else tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        endAction = {
            if (showRightButton) {
                SheetGlassIconButton(
                    onClick = {
                        if (!isQrSuccess) {
                            val next = !showQrCamera
                            showQrCamera = next
                            if (next) {
                                qrScannerSession += 1
                            }
                        }
                    },
                    icon = rightIcon,
                    contentDescription = tr("扫描", ja = "スキャン", en = "Scan", hk = "掃描"),
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 初始顶距：让出浮在内容之上的标题栏
            Spacer(modifier = Modifier.height(sheetTopInset))
            // 副标题（WindowBottomSheet 无 subtitle 参数，放在 content 中）
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

        val scanned = qrResultCard
        val footerHeight = if (scanned != null) 72.dp else 0.dp
        val qrContentHeight = cardWidth + 64.dp
        val contentHeightTarget = qrContentHeight
        val animatedContentHeight by animateDpAsState(
            targetValue = contentHeightTarget,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "transportContentHeight"
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedContentHeight),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Unit,
                    transitionSpec = {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    contentAlignment = Alignment.Center,
                    label = "qrContent"
                ) { _ ->
                            val density = LocalDensity.current
                            val blurDpAnim = remember { Animatable(0f) }
                            val cameraScaleAnim = remember { Animatable(1f) }
                            val cameraAlphaAnim = remember { Animatable(1f) }
                            val cameraCloseAlphaAnim = remember { Animatable(1f) }
                            var cameraPreviewEnabled by remember { mutableStateOf(true) }
                            val aspectRatioAnim = remember { Animatable(1f) }
                            val cardScaleAnim = remember { Animatable(0.92f) }
                            val cardAlphaAnim = remember { Animatable(0f) }
                            val cardRotateZAnim = remember { Animatable(-14f) }
                            val badgeMorphAnim = remember { Animatable(0f) }
                            val badgeScaleAnim = remember { Animatable(1f) }
                            val badgeAlphaAnim = remember { Animatable(0f) }
                            var scannedAssetsReady by remember(scanned?.id) { mutableStateOf(false) }

                            LaunchedEffect(scanned?.id, qrReturnRequested) {
                                if (scanned == null || qrReturnRequested) return@LaunchedEffect
                                blurDpAnim.snapTo(0f)
                                cameraScaleAnim.snapTo(1f)
                                cameraAlphaAnim.snapTo(1f)
                                cameraCloseAlphaAnim.snapTo(1f)
                                cameraPreviewEnabled = false
                                aspectRatioAnim.snapTo(1f)
                                cardScaleAnim.snapTo(0.92f)
                                cardAlphaAnim.snapTo(0f)
                                cardRotateZAnim.snapTo(-14f)
                                badgeMorphAnim.snapTo(0f)
                                badgeScaleAnim.snapTo(1f)
                                badgeAlphaAnim.snapTo(0f)
                                scannedAssetsReady = false

                                badgeAlphaAnim.snapTo(1f)

                                coroutineScope {
                                    launch {
                                        badgeMorphAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        badgeScaleAnim.animateTo(
                                            targetValue = 0.26f,
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cameraScaleAnim.animateTo(
                                            targetValue = 0.26f,
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cameraCloseAlphaAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        aspectRatioAnim.animateTo(
                                            targetValue = IdentityCardAspectRatio,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessLow
                                            )
                                        )
                                    }
                                }

                                delay(140)

                                coroutineScope {
                                    launch {
                                        badgeScaleAnim.animateTo(
                                            targetValue = 0.08f,
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        badgeAlphaAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }

                                snapshotFlow { scannedAssetsReady }.filter { it }.first()

                                coroutineScope {
                                    launch {
                                        cardAlphaAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cardScaleAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cardRotateZAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }
                            }

                            LaunchedEffect(qrReturnRequested, scanned?.id) {
                                if (!qrReturnRequested) return@LaunchedEffect
                                if (scanned == null) {
                                    qrReturnRequested = false
                                    return@LaunchedEffect
                                }

                                showQrCamera = true
                                blurDpAnim.snapTo(0f)
                                cameraAlphaAnim.snapTo(1f)
                                cameraScaleAnim.snapTo(0.92f)
                                cameraCloseAlphaAnim.snapTo(1f)
                                cameraPreviewEnabled = true
                                badgeMorphAnim.snapTo(0f)
                                badgeScaleAnim.snapTo(1f)
                                badgeAlphaAnim.snapTo(0f)
                                aspectRatioAnim.snapTo(IdentityCardAspectRatio)
                                cardScaleAnim.snapTo(1f)
                                cardAlphaAnim.snapTo(1f)
                                cardRotateZAnim.snapTo(0f)

                                coroutineScope {
                                    launch {
                                        cardAlphaAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cardScaleAnim.animateTo(
                                            targetValue = 0.92f,
                                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cameraCloseAlphaAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    launch {
                                        cameraScaleAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }

                                aspectRatioAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )

                                qrResultCard = null
                                showQrCamera = true
                                cameraPreviewEnabled = true
                                qrScannerSession += 1
                                cameraAlphaAnim.snapTo(1f)
                                cameraScaleAnim.snapTo(1f)
                                cameraCloseAlphaAnim.snapTo(1f)
                                cardAlphaAnim.snapTo(0f)
                                cardScaleAnim.snapTo(0.92f)
                                cardRotateZAnim.snapTo(-14f)
                                qrReturnRequested = false
                            }

                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val animatedHeight = cardWidth / aspectRatioAnim.value
                                Box(
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .height(animatedHeight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val camSwitchTransition =
                                        updateTransition(targetState = showQrCamera, label = "qrCamSwitch")
                                    val camSwitchAlpha by camSwitchTransition.animateFloat(
                                        transitionSpec = { tween(durationMillis = 240, easing = FastOutSlowInEasing) },
                                        label = "qrCamAlpha"
                                    ) { isCam -> if (isCam) 1f else 0f }
                                    val qrSwitchAlpha by camSwitchTransition.animateFloat(
                                        transitionSpec = { tween(durationMillis = 240, easing = FastOutSlowInEasing) },
                                        label = "qrDisplayAlpha"
                                    ) { isCam -> if (isCam) 0f else 1f }
                                    val camSwitchScale by camSwitchTransition.animateFloat(
                                        transitionSpec = { tween(durationMillis = 260, easing = FastOutSlowInEasing) },
                                        label = "qrCamScale"
                                    ) { isCam -> if (isCam) 1f else 0.94f }
                                    val qrSwitchScale by camSwitchTransition.animateFloat(
                                        transitionSpec = { tween(durationMillis = 260, easing = FastOutSlowInEasing) },
                                        label = "qrDisplayScale"
                                    ) { isCam -> if (isCam) 0.94f else 1f }

                                    if (scanned == null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = qrSwitchAlpha
                                                    scaleX = qrSwitchScale
                                                    scaleY = qrSwitchScale
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            IdentityQrDisplayCard(
                                                modifier = Modifier.fillMaxSize(),
                                                payload = qrPayloadForDisplay,
                                                preloadedPayload = preloadedQr.payload,
                                                preloadedBitmap = preloadedQr.bitmap,
                                                preloadedDone = preloadedQr.done
                                            )
                                        }
                                    }

                                    if (scanned != null || camSwitchAlpha > 0.001f || showQrCamera) {
                                        val blurPx = with(density) { blurDpAnim.value.dp.toPx() }
                                        val blurEffect =
                                            if (scanned != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
                                                AndroidRenderEffect
                                                    .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                                                    .asComposeRenderEffect()
                                            } else {
                                                null
                                            }
                                        val cameraActive = showQrCamera && cameraPreviewEnabled
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = cameraAlphaAnim.value *
                                                        cameraCloseAlphaAnim.value *
                                                        (if (scanned != null) 1f else camSwitchAlpha)
                                                    scaleX = cameraScaleAnim.value * (if (scanned != null) 1f else camSwitchScale)
                                                    scaleY = cameraScaleAnim.value * (if (scanned != null) 1f else camSwitchScale)
                                                    cameraDistance = 12f * density.density
                                                }
                                        ) {
                                            IdentityQrScannerCard(
                                                modifier = Modifier.fillMaxSize(),
                                                blurEffect = blurEffect,
                                                active = cameraActive,
                                                scanSession = qrScannerSession,
                                                onQrText = { text ->
                                                    if (qrResultCard != null) return@IdentityQrScannerCard true
                                                    val (result, detail) = parseIdentityCardFromQr(text)
                                                    android.util.Log.d("IdentityQR", "扫描结果: $result, 详情: $detail, 文本长度: ${text.length}, 文本前50字: ${text.take(50)}")
                                                    when (result) {
                                                        is IdentityQrParseResult.Ok -> {
                                                            qrResultCard = result.card
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            true
                                                        }
                                                        IdentityQrParseResult.Expired -> {
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastQrInvalidToastAt >= 1200L) {
                                                                lastQrInvalidToastAt = now
                                                                Toast.makeText(context, tr("二维码已过期，请让对方重新生成", ja = "QR コードの有効期限が切れました。再生成してもらってください", en = "QR code expired. Ask the other side to regenerate it", hk = "二維碼已過期，請對方重新生成"), Toast.LENGTH_SHORT).show()
                                                            }
                                                            false
                                                        }
                                                        IdentityQrParseResult.Unsupported -> {
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastQrInvalidToastAt >= 1200L) {
                                                                lastQrInvalidToastAt = now
                                                                Toast.makeText(context, tr("二维码版本过旧，请更新毛怪助手", ja = "QR コードが古い形式です。MG アシスタントを更新してください", en = "QR code is outdated. Please update MGAide", hk = "二維碼版本過舊，請更新毛怪助手"), Toast.LENGTH_SHORT).show()
                                                            }
                                                            false
                                                        }
                                                        IdentityQrParseResult.Invalid -> {
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastQrInvalidToastAt >= 1200L) {
                                                                lastQrInvalidToastAt = now
                                                                val detailMsg = when (detail) {
                                                                    is IdentityQrParseDetail.NoPrefix -> tr("无有效前缀", ja = "有効なプレフィックスがありません", en = "No valid prefix", hk = "無有效前綴")
                                                                    is IdentityQrParseDetail.Base64Fail -> tr("Base64解码失败", ja = "Base64 のデコードに失敗", en = "Base64 decode failed", hk = "Base64解碼失敗")
                                                                    is IdentityQrParseDetail.JsonFail -> tr("JSON解析失败", ja = "JSON の解析に失敗", en = "JSON parse failed", hk = "JSON解析失敗")
                                                                    else -> tr("未知错误", ja = "不明なエラー", en = "Unknown error", hk = "未知錯誤")
                                                                }
                                                                android.util.Log.e("IdentityQR", "二维码解析失败: $detailMsg, 原始文本: ${text.take(100)}")
                                                                Toast.makeText(context, tr("请扫码卡片 ($detailMsg)", ja = "名刺の QR を読み取ってください（$detailMsg）", en = "Please scan a card ($detailMsg)", hk = "請掃碼卡片 ($detailMsg)"), Toast.LENGTH_LONG).show()
                                                            }
                                                            false
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    if (scanned != null) {
                                        val morph = badgeMorphAnim.value
                                        val badgeAlpha = badgeAlphaAnim.value
                                        if (badgeAlpha > 0.001f) {
                                            val corner = 16.dp + (999.dp - 16.dp) * morph
                                            val shape = RoundedCornerShape(corner)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        alpha = badgeAlpha
                                                        scaleX = badgeScaleAnim.value
                                                        scaleY = badgeScaleAnim.value
                                                    }
                                                    .clip(shape)
                                                    .background(Color(0xFF00C853).copy(alpha = morph))
                                                    .border(2.dp, Color(0xFF00C853).copy(alpha = morph), shape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = morph),
                                                    modifier = Modifier.size(56.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = cardAlphaAnim.value
                                                    scaleX = cardScaleAnim.value
                                                    scaleY = cardScaleAnim.value
                                                    rotationZ = cardRotateZAnim.value
                                                    cameraDistance = 12f * density.density
                                                }
                                        ) {
                                            IdentityDetectedCardContent(
                                                card = scanned,
                                                tiltEnabled = true,
                                                entranceAnimation = false,
                                                onAssetsReadyChanged = { scannedAssetsReady = it },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(footerHeight)
            ) {
                if (scanned != null) {
                    val buttonAlpha by animateFloatAsState(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 260, delayMillis = 520, easing = FastOutSlowInEasing),
                        label = "qrConfirmAlpha"
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                launch { onSaveScannedCard(scanned) }
                                qrReturnRequested = true
                            }
                        },
                        modifier = Modifier
                            .alpha(buttonAlpha)
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(
                            color = MiuixTheme.colorScheme.primary
                        ),

                        cornerRadius = 16.dp
                    ) {
                        Text(
                            text = tr("确认交换", ja = "交換する", en = "Confirm exchange", hk = "確認交換"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
            // 初始底距（含手机端 NexioUI 整卡下移补偿），替代原先被推出屏幕的 24dp。
            // 必须留在 Column 内部：此前这行写在了 Column 闭合之后，成了内容 Box 的
            // 并列子项，Box 高度取 max(Column, Spacer) → 底距被整块吞掉，等于没加。
            Spacer(modifier = Modifier.height(sheetBottomInset))
        }
    }
}

@Composable
internal fun NearbyExchangeContent(
    devices: List<com.sennagiapp.mgaide.data.sync.NearbyCardTransport.NearbyDevice>,
    isDiscovering: Boolean,
    exchangeState: com.sennagiapp.mgaide.data.sync.NearbyCardTransport.ExchangeState,
    lockedDevice: com.sennagiapp.mgaide.data.sync.NearbyCardTransport.NearbyDevice?,
    onDeviceClick: (com.sennagiapp.mgaide.data.sync.NearbyCardTransport.NearbyDevice) -> Unit
) {
    // 保持首次发现顺序，不按 RSSI 排序，避免列表频繁跳动
    val sortedDevices = remember(devices) {
        devices.take(12)
    }
    val hasDevice = sortedDevices.isNotEmpty()

    val infiniteTransition = rememberInfiniteTransition(label = "searchRotate")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing)
        ),
        label = "searchRotation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        // 搜索中 / 空状态
        AnimatedVisibility(
            visible = !hasDevice,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isDiscovering) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = tr("搜索中", ja = "検索中", en = "Searching", hk = "搜尋緊"),
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.BluetoothDisabled,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = tr("未发现附近设备", ja = "近くにデバイスが見つかりません", en = "No nearby devices", hk = "未發現附近設備"),
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 设备网格列表 - 4列布局
        AnimatedVisibility(
            visible = hasDevice,
            enter = fadeIn(tween(400, delayMillis = 150)),
            exit = fadeOut(tween(200))
        ) {
            Box(modifier = Modifier.fillMaxSize().bounceOverscroll()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                items(
                    items = sortedDevices,
                    key = { it.deviceAddress }
                ) { device ->
                    NearbyDeviceGridItem(
                        device = device,
                        isLocked = lockedDevice?.deviceAddress == device.deviceAddress || device.localLocked,
                        onClick = { onDeviceClick(device) }
                    )
                }
            }
        }
    }
}
}

@Composable
internal fun NearbyDeviceGridItem(
    device: com.sennagiapp.mgaide.data.sync.NearbyCardTransport.NearbyDevice,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val pressEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60, easing = pressEasing)
        } else {
            spring(stiffness = 600f, dampingRatio = 0.6f)
        },
        label = "gridItemPressScale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.75f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60, easing = pressEasing)
        } else {
            spring(stiffness = 600f, dampingRatio = 0.6f)
        },
        label = "gridItemPressAlpha"
    )

    // 锁定状态动画
    val lockScale by animateFloatAsState(
        targetValue = if (isLocked) 1.08f else 1f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "gridLockScale"
    )

    // 锁定边框颜色
    val borderColor by animateColorAsState(
        targetValue = if (isLocked) MiuixTheme.colorScheme.primary else Color.White,
        animationSpec = tween(durationMillis = 300),
        label = "gridLockBorderColor"
    )

    val currentOnClick by rememberUpdatedState(onClick)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(4.dp)
            .graphicsLayer {
                scaleX = pressScale * lockScale
                scaleY = pressScale * lockScale
                alpha = pressAlpha
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { currentOnClick() }
                )
            }
    ) {
        // 头像 - 网格中较小尺寸
        Box(
            modifier = Modifier
                .size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            if (device.avatarUrl.isNotEmpty()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(device.avatarUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(3.dp, borderColor, CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            Color.LightGray.copy(alpha = 0.3f),
                            CircleShape
                        )
                        .border(3.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // 锁定图标
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 用户名
        Text(
            text = device.deviceName,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(2.dp))

        // 状态提示 - 锁定后到交换成功前都显示“已锁定”
        if (isLocked) {
            Text(
                text = tr("已锁定", ja = "ロック中", en = "Locked", hk = "已鎖定"),
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun IdentityQrScanSuccessCardAnim(
    card: IdentityCard,
    width: Dp
) {
    val aspectRatioAnim = remember(card.id) { Animatable(1f) }
    val qrScaleAnim = remember(card.id) { Animatable(1f) }
    val qrAlphaAnim = remember(card.id) { Animatable(1f) }
    val cardScaleAnim = remember(card.id) { Animatable(0.92f) }
    val cardAlphaAnim = remember(card.id) { Animatable(0f) }
    val cardRotationAnim = remember(card.id) { Animatable(-10f) }

    LaunchedEffect(card.id) {
        aspectRatioAnim.snapTo(1f)
        qrScaleAnim.snapTo(1f)
        qrAlphaAnim.snapTo(1f)
        cardScaleAnim.snapTo(0.92f)
        cardAlphaAnim.snapTo(0f)
        cardRotationAnim.snapTo(-10f)

        delay(160)

        launch {
            qrScaleAnim.animateTo(
                targetValue = 0.84f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        launch {
            qrAlphaAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        launch {
            aspectRatioAnim.animateTo(
                targetValue = IdentityCardAspectRatio,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
            )
        }

        delay(170)

        launch {
            cardAlphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
        launch {
            cardScaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        launch {
            cardRotationAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = Modifier
            .width(width)
            .aspectRatio(aspectRatioAnim.value)
    ) {
        val qrTimeBucket by produceState(
            initialValue = System.currentTimeMillis() / 5000L,
            card.id
        ) {
            while (true) {
                value = System.currentTimeMillis() / 5000L
                delay(250)
            }
        }
        val qrPayload = remember(card.id, qrTimeBucket) { buildIdentityCardQrPayload(card, qrTimeBucket * 5000L) }
        if (qrAlphaAnim.value > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = qrScaleAnim.value
                        scaleY = qrScaleAnim.value
                        alpha = qrAlphaAnim.value
                    },
                contentAlignment = Alignment.Center
            ) {
                IdentityQrDisplayCard(
                    modifier = Modifier.fillMaxSize(),
                    payload = qrPayload
                )
            }
        }

        if (cardAlphaAnim.value > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = cardScaleAnim.value
                        scaleY = cardScaleAnim.value
                        rotationZ = cardRotationAnim.value
                        alpha = cardAlphaAnim.value
                    }
            ) {
                IdentityDetectedCardContent(
                    card = card,
                    tiltEnabled = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}



@Composable
internal fun IdentityTransportButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        colors = ButtonDefaults.buttonColors(
            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceContainerVariant
        ),

        cornerRadius = 16.dp
    ) {
        Text(text = text, fontWeight = FontWeight.Bold)
    }
}

