package com.sennagiapp.mgaide.ui.mine

import android.Manifest
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.produceState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.material.icons.rounded.Close as SettingsClose
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings as RoundedSettings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Contactless

import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SwapHoriz

import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TouchApp
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.BadgeFinishOverlay
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.FlatTabs
import com.sennagiapp.mgaide.ui.components.FinishIdForStyle
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
// 网格口径与「音频-曲库页」共用同一份实现，避免两边各算一套
import com.sennagiapp.mgaide.ui.home.libraryGridColumns
import com.sennagiapp.mgaide.ui.home.gridGapPx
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
import top.yukonga.miuix.kmp.basic.TextButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.mutableFloatStateOf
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
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import com.sennagiapp.mgaide.ui.home.railLayoutInset
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MgDialogButton
import com.sennagiapp.mgaide.ui.components.mgGlassTextFieldColors
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.DonationNoticeDialog
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.sheetDragHandleAreaHeight
import com.sennagiapp.mgaide.ui.components.sheetActionHorizontalPadding
import com.sennagiapp.mgaide.ui.components.nexioSheetBgColor
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.blurbottomsheet.sheetRimHighlight
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheetDragHandle
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheetHeader
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.sennagiapp.mgaide.ui.components.nexioSheetFullHeight
import com.sennagiapp.mgaide.ui.components.nexioSheetShape
import com.sennagiapp.mgaide.ui.components.sheetContentBottomInset
import com.haooz.nexioui.overscroll.overScrollVertical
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
import com.sennagiapp.mgaide.data.mine.MineWidgetLayoutSync
import com.sennagiapp.mgaide.data.mine.MinePlaylistStore
import com.sennagiapp.mgaide.data.mine.isMinePlaylistId
import com.sennagiapp.mgaide.ui.settings.loadMineGuideInserted
import com.sennagiapp.mgaide.ui.settings.loadMineGuideStep
import com.sennagiapp.mgaide.ui.settings.parseDonationRankings
import com.sennagiapp.mgaide.ui.settings.loadMineTabGuideInserted
import com.sennagiapp.mgaide.ui.settings.loadMineTabHidden
import com.sennagiapp.mgaide.ui.settings.loadMineTabOrder
import com.sennagiapp.mgaide.ui.settings.rememberMineTabBarHiddenState
import com.sennagiapp.mgaide.ui.settings.saveMineTabHidden
import com.sennagiapp.mgaide.ui.settings.saveMineTabOrder
import com.sennagiapp.mgaide.ui.settings.saveMineGuideInserted
import com.sennagiapp.mgaide.ui.settings.saveMineGuideStep
import com.sennagiapp.mgaide.ui.settings.saveMineTabGuideInserted
import com.sennagiapp.mgaide.data.mine.loadMineWidgetOrder
import com.sennagiapp.mgaide.data.mine.saveMineTabWidgets
import com.sennagiapp.mgaide.data.mine.saveMineWidgetOrder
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
import kotlin.random.Random
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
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
import com.sennagiapp.mgaide.ui.components.unclippedBounceTranslation
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.AnimatedVisibilityScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Phone
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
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
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.ui.i18n.tr

private enum class CardPackViewMode {
    List,
    Grid
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> HorizontalCardList(
    title: String,
    items: List<T>,
    onHeaderClick: (() -> Unit)? = null,
    showChevron: Boolean = onHeaderClick != null,
    maxItems: Int = 3,
    centerItems: Boolean = false,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(toolLikeNestedCornerRadius(16.dp)))
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val displayItems = items.take(maxItems.coerceAtLeast(1))
            if (centerItems) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val itemCount = displayItems.size.coerceAtLeast(1)
                    val itemWidth =
                        ((maxWidth - 12.dp * (itemCount - 1)) / itemCount) * 0.86f

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(
                            12.dp,
                            alignment = Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        displayItems.forEach { item ->
                            Box(modifier = Modifier.width(itemWidth)) {
                                itemContent(item)
                            }
                        }

                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    displayItems.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            itemContent(item)
                        }
                    }
                    repeat(maxItems - displayItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (onHeaderClick != null) {
        Card(
            onClick = onHeaderClick,
            modifier = modifier.fillMaxWidth(),
            cornerRadius = ToolLikeCardCornerRadius,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = ToolLikeCardCornerRadius,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            
        ) {
            content()
        }
    }
}

private data class FavoriteCategoryItem(
    val title: String,
    val icon: ImageVector,
    val coverUrl: String?,
    val hasContent: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun MineSubpageScaffold(
    title: String,
    showTitle: Boolean,
    onBackClick: () -> Unit,
    edgeToEdge: Boolean = false,
    actions: @Composable (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        contentWindowInsets = if (edgeToEdge) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SecondaryTopBarHeight)
                        .padding(horizontal = SecondaryTopBarHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .clickable { onBackClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        val offsetPx = with(LocalDensity.current) { 12.dp.roundToPx() }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showTitle,
                            enter = slideInVertically(
                                initialOffsetY = { offsetPx },
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                            exit = slideOutVertically(
                                targetOffsetY = { offsetPx },
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(durationMillis = 160))
                        ) {
                            Text(
                                text = title,
                                fontSize = SecondaryTopBarTitleFontSize,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (actions != null) {
                        actions()
                    } else {
                        Spacer(modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val adjustedPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection),
            top = padding.calculateTopPadding() + SecondaryPageContentTopPadding,
            end = padding.calculateEndPadding(layoutDirection),
            bottom = padding.calculateBottomPadding()
        )
        content(adjustedPadding)
    }
}

private enum class SyncPillState {
    Idle,
    Syncing,
    Failed,
    Synced,
    Maintenance
}

private fun syncPillStateFromSyncEvent(message: String): SyncPillState? {
    // 2026-12-08：改走 SyncMilestone，不再在这里维护一份中文子串词表。
    //
    // 旧实现的词表与同步层 emit 的文案是两份独立维护的东西：同步层改一个字，
    // 这边就匹配不上，灯永远停在「同步中」—— 用户以为卡死，实际早同步完了。
    // 我 8.6.666 写的一句「同步未开启」当场复现了这个 bug。
    // 现在文案与状态的对应关系由 SyncMilestone 独占，这里只做枚举 → UI 状态的映射。
    return when (com.sennagiapp.mgaide.viewmodel.sync.syncMilestoneOf(message)) {
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.UP_TO_DATE,
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.PUSHED -> SyncPillState.Synced

        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_PULL,
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_PUSH,
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_EXCEPTION,
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.FAILED_NO_ACCOUNT,
        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.DISABLED -> SyncPillState.Failed

        com.sennagiapp.mgaide.viewmodel.sync.SyncMilestone.MAINTENANCE -> SyncPillState.Maintenance

        null -> null
    }
}

@Composable
private fun SyncStatusPill(
    state: SyncPillState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val text = when (state) {
        SyncPillState.Idle -> tr("未同步", ja = "未同期", en = "Not synced", hk = "未同步")
        SyncPillState.Syncing -> tr("同步中", ja = "同期中", en = "Syncing", hk = "同步中")
        SyncPillState.Failed -> tr("同步失败", ja = "同期に失敗", en = "Sync failed", hk = "同步失敗")
        SyncPillState.Synced -> tr("已同步", ja = "同期済み", en = "Synced", hk = "已同步")
        SyncPillState.Maintenance -> tr("维护中", ja = "メンテナンス中", en = "Maintenance", hk = "維護中")
    }
    val dotBaseColor = when (state) {
        SyncPillState.Idle -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        SyncPillState.Syncing -> MiuixTheme.colorScheme.primary
        SyncPillState.Failed -> MiuixTheme.colorScheme.error
        SyncPillState.Synced -> MiuixTheme.colorScheme.tertiaryContainer
        SyncPillState.Maintenance -> MiuixTheme.colorScheme.error
    }
    val containerColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)

    // ⚠️ 这里必须用 State 而不是 `.value`：在组合期读动画值会让整个「我的」页
    // 每帧重组一次（实测 30 秒 256 次），重组排队把绘制挤掉，画面就会闪空。
    // 改成把 State 交给下面的 graphicsLayer 在**绘制阶段**读，动画照跑但不触发重组。
    val dotAlphaState = if (state == SyncPillState.Syncing) {
        val t = rememberInfiniteTransition(label = "syncPillDot")
        t.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "syncPillDotAlpha"
        )
    } else {
        null
    }

    Surface(
        modifier = modifier
            .height(36.dp),
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    // alpha 在绘制阶段读（dotAlphaState?.value ?: 1f），不进入组合
                    .graphicsLayer { alpha = dotAlphaState?.value ?: 1f }
                    .background(dotBaseColor)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = text,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MineScreen(
    favoritesList: List<MusicItem>,
    fmFavoritesList: List<MusicItem>,
    downloadedList: List<MusicItem>,
    exchangedCards: List<IdentityCard> = emptyList(),
    listeningHistory: Map<String, Long>,
    mgProfile: MgUserProfile?,
    cardProfile: CardProfile,
    onUpdateCardProfile: (CardProfile) -> Unit = {},
    detectedCard: IdentityCard?,
    onSaveScannedCard: (IdentityCard) -> Unit,
    onConfirmDetectedCard: () -> Unit,
    onDismissDetectedCard: () -> Unit,
    onNearbyCardDetected: (IdentityCard) -> Unit = {},
    maobaPosts: List<MgMaobaPost>,
    maobaIsLoading: Boolean,
    maobaError: String?,
    maobaHasMore: Boolean,
    onMaobaRefresh: () -> Unit,
    onMaobaLoadMore: () -> Unit,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onCategoryClick: (String, List<MusicItem>) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    listState: LazyGridState = rememberLazyGridState(),
    onSettingsClick: () -> Unit = {},
    onDeleteExchangedCard: (IdentityCard) -> Unit = {},
    onDashboardDragProgressChange: (Float) -> Unit = {},
    onHideBottomBar: (Boolean) -> Unit = {},
    animatedVisibilityScope: AnimatedVisibilityScope,
    isCurrentTab: Boolean = true,
    showQuizEntry: Boolean = false,
    onStartQuiz: () -> Unit = {},
    // 「音频」胶囊里收藏/记录小部件的一镜到底（与音频页同款动画，bounds 取小部件自身）
    onOpenFavoritesWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    // 歌单小部件（2026-12-15）：点击打开歌单详情页（播放 / 管理歌单里的歌）
    onOpenPlaylistWidget: (name: String, songs: List<MusicItem>, left: Float, top: Float, width: Float, height: Float) -> Unit =
        { _, _, _, _, _, _ -> },
    onOpenHistoryWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    // FM 收藏小部件（2026-12-21）：点击打开音频页 FM 板块「我的收藏」的一镜到底
    onOpenFmFavoritesWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    // 「面基/打赏」小部件二级页一镜到底（2026-11-07 用户口径：动画改成听歌记录卡同款）
    onOpenCardStylePage: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onOpenExchangeHistoryPage: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onOpenDonatePage: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    // 「毛怪小镇」小部件进入小镇页的一镜到底（2026-11-14 用户口径：与其它小部件同一套动画）。
    // 第一个参数是被点击的那张卡，宿主据此在网格里原位隐藏它
    onOpenTownPage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    /** 憨币余额卡：直达交易 tab（[onOpenTownPage] 是首页 tab，2026-11-14 用户口径） */
    onOpenTownTradePage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    onOpenTownStatusPage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    /**
     * 正被一镜到底"抽走"的那张小部件（2026-11-11 用户口径：课程表打开后原位不留卡片）。
     * 传进来后该卡片在网格里原位隐藏，避免"飞行中的形变页 + 原位那张卡"重影。
     */
    morphTarget: MineWidgetMorphTarget? = null,
    /** [MineWidgetMorphTarget.PLAYLIST] 时被抽走的是哪一个歌单（只隐藏那一张歌单卡） */
    morphPlaylistName: String? = null
) {
    var selectedExchangedCard by remember { mutableStateOf<IdentityCard?>(null) }
    var previewMyCard by remember { mutableStateOf<IdentityCard?>(null) }
    var showExchangeSheet by remember { mutableStateOf(false) }
    // 打赏须知弹窗：入口点击时若尚未同意则先弹窗，同意后才进打赏页
    var showDonationNotice by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val navController = LocalNavController.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val density = LocalDensity.current

    // 用应用级共享实例：导航作用域副本从未加载听歌历史，销毁时会把时长文件清零
    val musicViewModel: MusicViewModel = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel
    val cloudSyncPrefs = remember { context.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE) }
    fun computeSyncEnabled(): Boolean {
        // 未设置 = 官方同步（新装机 / 应用分身 / 换机首次安装都没有这个 key）。
        // 只有显式写了 none 才是用户主动选的「单独使用」。
        return com.sennagiapp.mgaide.viewmodel.sync.readSyncBackend(cloudSyncPrefs) !=
            com.sennagiapp.mgaide.viewmodel.sync.SYNC_BACKEND_NONE
    }
    var syncEnabled by remember { mutableStateOf(computeSyncEnabled()) }
    // 2026-12-02：初值不再默认「已同步」，改为按上次同步事件推导；
    // 没有可用事件时视为未同步，避免「路径空却显示已同步」的假同步观感。
    var syncPillState by rememberSaveable {
        mutableStateOf(
            syncPillStateFromSyncEvent(
                cloudSyncPrefs.getString("last_sync_event", null)?.trim().orEmpty()
            ) ?: SyncPillState.Idle
        )
    }
    val listeningStatsEnabled = rememberListeningStatsEnabledState().value
    val vmListeningHistory by musicViewModel.listeningHistory.collectAsState()
    val vmPlaybackHistory by musicViewModel.playbackHistory.collectAsState()
    // 今日逐小时收听（分钟）：听歌记录卡的 24 根小时柱数据源（2026-11-06 小部件改版）
    val todayHourMinutes = remember(vmPlaybackHistory) {
        val today = java.time.LocalDate.now()
        val arr = IntArray(24)
        vmPlaybackHistory.forEach { r ->
            val start = java.time.Instant.ofEpochMilli(r.timestamp)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
            if (start.toLocalDate() == today) {
                var remaining = r.msListened.coerceAtLeast(0L)
                var hour = start.hour
                var offsetInHour = (start.minute * 60 + start.second) * 1000L
                var guard = 0
                while (remaining > 0 && hour < 24 && guard < 48) {
                    val avail = 3_600_000L - offsetInHour
                    val take = minOf(remaining, avail)
                    arr[hour] += (take / 60_000L).toInt()
                    remaining -= take
                    offsetInHour = 0
                    hour++
                    guard++
                }
            }
        }
        arr
    }
    val todayListenHours = todayHourMinutes.sum() / 60
    // 曲库列表：收藏卡无收藏时的封面轮播源（2026-11-07 用户口径）
    val vmQukuList by musicViewModel.qukuList.collectAsState()
    val vmCurrentHistoryStats by musicViewModel.currentHistoryStats.collectAsState()
    var donationTotalText by remember { mutableStateOf("0.00 " + tr("元", ja = "元", en = "CNY", hk = "元")) }
    val donationBindPrefs = remember { context.getSharedPreferences("donation_bind", Context.MODE_PRIVATE) }
    var bindName by remember { mutableStateOf(donationBindPrefs.getString("bind_name", null)) }
    var bindAmount by remember { mutableStateOf(donationBindPrefs.getFloat("bind_amount", 0f).toDouble()) }
    var bindRank by remember { mutableIntStateOf(donationBindPrefs.getInt("bind_rank", 0)) }
    
    // 监听 SharedPreferences 变化，实现绑定信息实时更新
    DisposableEffect(donationBindPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "bind_name" || key == "bind_amount" || key == "bind_rank") {
                bindName = donationBindPrefs.getString("bind_name", null)
                bindAmount = donationBindPrefs.getFloat("bind_amount", 0f).toDouble()
                bindRank = donationBindPrefs.getInt("bind_rank", 0)
            }
        }
        donationBindPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            donationBindPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        musicViewModel.syncEvents.collect { msg ->
            syncPillStateFromSyncEvent(msg)?.let { syncPillState = it }
        }
    }

    DisposableEffect(cloudSyncPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == com.sennagiapp.mgaide.viewmodel.sync.PREF_SYNC_ENABLED) {
                syncEnabled = computeSyncEnabled()
            }
            if (key == "last_sync_event") {
                val msg = prefs.getString("last_sync_event", null)?.trim().orEmpty()
                val next = syncPillStateFromSyncEvent(msg) ?: return@OnSharedPreferenceChangeListener
                syncPillState = next
            }
        }
        cloudSyncPrefs.registerOnSharedPreferenceChangeListener(listener)
        syncEnabled = computeSyncEnabled()
        val initialMsg = cloudSyncPrefs.getString("last_sync_event", null)?.trim().orEmpty()
        syncPillStateFromSyncEvent(initialMsg)?.let { syncPillState = it }
        onDispose { cloudSyncPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    LaunchedEffect(listeningStatsEnabled) {
        if (listeningStatsEnabled) {
            musicViewModel.ensureListeningHistoryLoaded()
            musicViewModel.ensurePlaybackHistoryLoaded()
            musicViewModel.setHistorySelectedDate(LocalDate.now())
            musicViewModel.setHistoryViewMode(MusicViewModel.HistoryViewMode.MONTH)
        }
    }

    LaunchedEffect(mgProfile?.uid) {
        if (mgProfile == null) {
            donationTotalText = "0.00 " + tr("元", ja = "元", en = "CNY", hk = "元")
            return@LaunchedEffect
        }
        runCatching {
            withContext(Dispatchers.IO) { RetrofitClient.apiService.getDonations() }
        }.onSuccess { resp ->
            donationTotalText = formatDonationTotal(resp)
            // 绑定后金额/排名要以最新榜单为准（与 DonateActivity.parseDonationRankings 同口径：
            // 按姓名聚合全部金钱打赏、按金额降序）。绑定时落盘的只是当时的快照，
            // 若用户之后又打赏、记录被登记进榜单，这里能让小部件跟上，不必重新绑定。
            val currentBindName = bindName?.trim().orEmpty()
            if (currentBindName.isNotEmpty()) {
                val rankings = parseDonationRankings(resp)
                val index = rankings.indexOfFirst { it.name == currentBindName }
                if (index >= 0) {
                    bindAmount = rankings[index].totalAmount
                    bindRank = index + 1
                }
            }
        }.onFailure {
            donationTotalText = "0.00 " + tr("元", ja = "元", en = "CNY", hk = "元")
        }
    }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val isWideLayout = configuration.screenWidthDp >= 600
    val isDarkTheme = isSystemInDarkTheme()
    val accentBackgroundColor =
        lerp(
            MiuixTheme.colorScheme.background,
            MiuixTheme.colorScheme.primary,
            if (isDarkTheme) 0.12f else 0.18f
        )
    val navBarHeight = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val bottomDockHeight = 80.dp + navBarHeight
    val statusBarHeightDp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    
    // Header Layout Constants
    val headerTopPadding = 100.dp
    val myCardHeight = 200.dp
    val myCardTopPadding = 0.dp
    val scope = rememberCoroutineScope()
    val showTopMyCard = true
    var selectedCardPanel by rememberSaveable { mutableIntStateOf(0) }
    var cardTabsBottomPx by remember { mutableIntStateOf(0) }

    val latestOnUpdateCardProfile by rememberUpdatedState(onUpdateCardProfile)
    // 可编辑字段的本地状态（仅用于编辑交互）
    var residence by remember(cardProfile) { mutableStateOf(cardProfile.residence) }
    var message by remember(cardProfile) { mutableStateOf(cardProfile.message) }
    var focusedField by remember { mutableStateOf<String?>(null) }
    var showCardRedeemSheet by remember { mutableStateOf(false) }
    // 2026-11-26 用户反馈「从设置二级页一路退回我的页，内容会全部消失一秒」：
    // 根因是 NavDisplay 的 depth-cull 会销毁 HomeScreen 组合（见 HomeScreen.kt:493 的注释），
    // 返回时 MineScreen 整棵重建。这组卡面状态原来是**普通 remember**，重建即归零：
    //   · unlockedCardStyles 变空集 → 下面的 LaunchedEffect 判定「当前卡面未解锁」
    //     并把 cardProfile 重置成默认卡面（数据被改成错的）；
    //   · 卡面网格 / 网页卡清单先渲染一帧空态，看上去就是「内容全没了」再长回来。
    // 三态统一挪到 ViewModel 级的进程内单例缓存里：只解析一次，重建时直接是已就绪的值。
    val unlockedCardStylesState = remember {
        com.sennagiapp.mgaide.ui.mine.MineCardAssets.unlockedStylesState
    }
    // 只有「还没真正加载过」才重新读盘（重建时不要覆盖已就绪的值）
    LaunchedEffect(Unit) {
        if (!com.sennagiapp.mgaide.ui.mine.MineCardAssets.stylesLoaded) {
            unlockedCardStylesState.value = WebCardStore.getUnlockedStylesSuspend(context)
            com.sennagiapp.mgaide.ui.mine.MineCardAssets.stylesLoaded = true
        }
    }
    
    // 卡面样式直接从 cardProfile 派生，不使用本地缓存，避免同步问题
    val displayCardStyle = if (cardProfile.cardStyle == 4) 0 else cardProfile.cardStyle
    val displayWebCardId = if (displayCardStyle == 3) cardProfile.webCardId else null
    
    // 手动保存函数：将当前编辑的字段合并到 cardProfile 并保存
    fun saveCurrentEdit() {
        val updated = CardProfile(
            residence = residence,
            message = message,
            cardStyle = cardProfile.cardStyle,
            webCardId = cardProfile.webCardId
        )
        latestOnUpdateCardProfile(updated)
    }
    
    // 更新卡面样式
    fun updateCardStyle(newStyle: Int) {
        val updated = cardProfile.copy(
            cardStyle = newStyle,
            webCardId = if (newStyle >= 3) cardProfile.webCardId else null
        )
        latestOnUpdateCardProfile(updated)
    }

    LaunchedEffect(unlockedCardStylesState.value) {
        // 清单还没真正加载完（重建后的一帧）时**不要**做校验：
        // 空集会把用户已选好的卡面误判成「未解锁」并重置掉。
        if (!com.sennagiapp.mgaide.ui.mine.MineCardAssets.stylesLoaded) return@LaunchedEffect
        val unlocked = unlockedCardStylesState.value
        val isCurrentCardValid = when {
            displayCardStyle in 0..2 -> true
            displayCardStyle == 3 && displayWebCardId != null -> {
                WebCardStore.getUnlockedCardIdsSuspend(context).contains(displayWebCardId)
            }
            else -> false
        }
        if (!isCurrentCardValid && (displayCardStyle != 0 || displayWebCardId != null)) {
            // 只重置卡面样式，保留用户编辑的其他字段（居住地、联系、留言等）
            val updated = CardProfile(
                residence = residence,
                message = message,
                cardStyle = 0,
                webCardId = null
            )
            latestOnUpdateCardProfile(updated)
        }
    }
    val dashboardDragProgress = 0f

    LaunchedEffect(Unit) {
        onDashboardDragProgressChange(0f)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncEnabled = computeSyncEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var editField by rememberSaveable { mutableStateOf<String?>(null) }
    // 「我的」页小部件编辑态（2026-11-10 用户口径）：顶栏设置钮渐变「完成」、
    // 自定义页网格首位出现虚线加号卡、点它拉起「小部件添加」连底弹窗。
    var mineWidgetEditing by rememberSaveable { mutableStateOf(false) }
    var mineWidgetAddSheet by rememberSaveable { mutableStateOf(false) }

    // 停机维护期间禁用「我的」页下拉刷新（2026-12-16 用户要求）：
    // 维护期云端只拉不推，下拉既不该触发同步，也不该把同步灯打成「同步中」。
    // 用内层 nestedScroll 把下拉余量吃掉，PullToRefresh 收不到位移就不会起刷新头；
    // 回调里再兜一层 guard，防止别的路径触发 onManualSync。
    val syncMaintenanceActive = com.sennagiapp.mgaide.ui.components.rememberCloudMaintenanceActive()
    // 编辑态顶栏动效放在 MineRefreshedLayout 里（手机实际显示的 GlassTopAppBar）；
    // 这里只持有全局的编辑态 / 添加弹窗状态并传下去，不再维护第二份动画逻辑。

    // 编辑态：系统返回先退出编辑态。添加弹窗是独立 Dialog 窗口，返回键由它自己消化；
    // 半漏状态则由弹窗走「关弹窗 + 退编辑态」的完整收尾。
    BackHandler(enabled = isCurrentTab && mineWidgetEditing && !mineWidgetAddSheet) {
        mineWidgetEditing = false
    }
    // 编辑态被「完成」等入口结束时，还挂着的添加弹窗一并收起，避免只剩半漏弹窗
    // 留在非编辑态页面上（弹窗首页自己点关闭只收弹窗，不触发这里）。
    LaunchedEffect(mineWidgetEditing) {
        if (!mineWidgetEditing && mineWidgetAddSheet) mineWidgetAddSheet = false
    }
    // 编辑态同时下沉隐藏底栏与 mini 播放器；离开本 tab / 页面销毁都复位，
    // 避免 Pager 保留相邻页时底栏一直不回来。大屏本来就不绘底栏，左栏不受影响。
    val latestOnHideBottomBar by rememberUpdatedState(onHideBottomBar)
    val hideBottomUi = isCurrentTab && mineWidgetEditing
    LaunchedEffect(hideBottomUi) { latestOnHideBottomBar(hideBottomUi) }
    // 编辑态期间把左上角「展开侧栏」悬浮按钮让出去：它在 NavGraph 层浮于页面之上，
    // 编辑态的「+」胶囊（无论 zIndex 多大）都盖不住，只能由 NavGraph/HomeScreen 读这个状态躲开。
    // 带上 isCurrentTab：切到别的底部 tab 时即使编辑态残留也不该继续隐藏全局展开按钮。
    LaunchedEffect(mineWidgetEditing, isCurrentTab) {
        musicViewModel.setMineWidgetEditing(isCurrentTab && mineWidgetEditing)
    }
    DisposableEffect(Unit) {
        onDispose {
            latestOnHideBottomBar(false)
            musicViewModel.setMineWidgetEditing(false)
        }
    }

    val nearbyTransport = com.sennagiapp.mgaide.data.sync.NearbyCardTransport
    LaunchedEffect(showExchangeSheet) {
        nearbyTransport.setExchangeSheetOpen(showExchangeSheet)
    }

    // 拖动光晕（2026-11-14 用户口径「小部件拖动时不要变成半透明，只是让其它控件被照亮，
    // 不要照亮背景层」）：网格只写状态，MineRefreshedLayout 在内容层绘制。
    // 光按内容层 alpha 遮罩 → 落在其它小部件 / tab / 头像等已绘制内容上，背景头图与底色不亮；
    // 被拖卡也在内容层里，照样被照亮，不会因为周围变亮而显得发灰。
    val dragGlow = remember { MineDragGlowState() }

    Box(modifier = Modifier.fillMaxSize()) {
        MineRefreshedLayout(
            morphTarget = morphTarget,
            morphPlaylistName = morphPlaylistName,
            dragGlow = dragGlow,
            mgProfile = mgProfile,
            cardStyle = cardProfile.cardStyle,
            webCardId = cardProfile.webCardId,
            residence = residence,
            message = message,
            syncEnabled = syncEnabled,
            syncState = syncPillState,
            onManualSync = {
                if (!syncMaintenanceActive) {
                    syncPillState = SyncPillState.Syncing
                    musicViewModel.requestSyncNow()
                }
            },
            onOpenExchangeSheet = { showExchangeSheet = true },
            onOpenCardStyle = onOpenCardStylePage,
            onOpenExchangeHistory = onOpenExchangeHistoryPage,
            onOpenResidenceEdit = { editField = "residence" },
            onOpenMessageEdit = { editField = "message" },
            donationTotalText = donationTotalText,
            bindName = bindName,
            bindAmount = bindAmount,
            bindRank = bindRank,
            onOpenDonate = { left, top, width, height ->
                if (musicViewModel.donationNoticeAgreedState.value) {
                    onOpenDonatePage(left, top, width, height)
                } else {
                    showDonationNotice = true
                }
            },
            onOpenSettings = { onSettingsClick() },
            onOpenTownPage = onOpenTownPage,
            onOpenTownTradePage = onOpenTownTradePage,
            onOpenTownStatusPage = onOpenTownStatusPage,
            navBarPadding = navBarPadding,
            showQuizEntry = showQuizEntry,
            onStartQuiz = onStartQuiz,
            onOpenFavoritesWidget = onOpenFavoritesWidget,
            onOpenFmFavoritesWidget = onOpenFmFavoritesWidget,
            onOpenPlaylistWidget = onOpenPlaylistWidget,
            onOpenHistoryWidget = onOpenHistoryWidget,
            todayListenHours = todayListenHours,
            qukuList = vmQukuList,
            todayHourMinutes = todayHourMinutes,
            favoritesList = favoritesList,
            fmFavoritesList = fmFavoritesList,
            listeningHistory = listeningHistory,
            exchangedCards = exchangedCards,
            widgetEditing = mineWidgetEditing,
            onWidgetEditingChange = { mineWidgetEditing = it },
            widgetAddSheetShowing = mineWidgetAddSheet,
            onWidgetAddSheetChange = { mineWidgetAddSheet = it },
        )

        // 打赏须知确认弹窗：同意 → 写入标记并进入打赏页；取消 → 仅收起
        DonationNoticeDialog(
            show = showDonationNotice,
            onAgree = {
                musicViewModel.agreeDonationNotice()
                showDonationNotice = false
                navController?.push(Route.Donate)
            },
            onDismiss = { showDonationNotice = false }
        )

        // 2026-12-05 用户「我的页的名片交换弹窗被 mini 播放器和底栏一起遮住了」：
        // NexioUI 的连底弹窗在本工程是**就地绘制**（无独立窗口，DialogLayout 回退分支），
        // 弹窗写在「我的」tab 内容里，z 层级天然低于 HomeScreen 根层的 mini 播放器与底栏。
        // 走项目现成的根级浮层通道 [RootOverlay]（宿主挂在 NavGraph 最顶层，与小部件弹窗同源），
        // 渲染上浮后天然盖住 mini / 底栏 / 弹窗 / 查看器。
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            if (showExchangeSheet) {
                IdentityExchangeSheet(
                    profile = mgProfile,
                    detectedCard = detectedCard,
                    cardProfile = CardProfile(
                        residence = residence,
                        message = message,
                        cardStyle = displayCardStyle,
                        webCardId = displayWebCardId
                    ),
                    onSaveScannedCard = onSaveScannedCard,
                    onConfirmDetectedCard = onConfirmDetectedCard,
                    onDismissDetectedCard = onDismissDetectedCard,
                    onNearbyCardDetected = onNearbyCardDetected,
                    onDismissRequest = {
                        showExchangeSheet = false
                    }
                )
            }
        }
    }

    if (editField != null) {
        val isResidenceField = editField == "residence"
        // 草稿：仅在弹窗打开时从真实值初始化；取消不写回真实状态，确认才提交
        var draftText by remember(editField) {
            mutableStateOf(if (isResidenceField) residence else message)
        }

        var showEditDialog by remember { mutableStateOf(false) }
        var pendingEditDismiss by remember { mutableStateOf<() -> Unit>({}) }

        // 打开：editField 被置为非空即弹出（入场动画），不立即清空防止整块退出
        LaunchedEffect(editField) {
            if (editField != null) {
                showEditDialog = true
            }
        }

        // 退出动画播完后再执行真正的关闭逻辑，避免弹窗被立即移出组合导致动画被截断
        LaunchedEffect(showEditDialog) {
            if (!showEditDialog) {
                delay(400)
                editField = null
                pendingEditDismiss()
            }
        }

        val dismissEdit: (() -> Unit) -> Unit = { after ->
            pendingEditDismiss = after
            showEditDialog = false
        }

        MgaideWindowDialog(
            show = showEditDialog,
            title = if (isResidenceField) tr("居住", ja = "居住地", en = "Location", hk = "居住") else tr("留言", ja = "メッセージ", en = "Message", hk = "留言"),
            onDismissRequest = { showEditDialog = false }
        ) {
            WindowNavigationEventBridge()
            WindowDialogBackGate { showEditDialog = false }
            MiuixIndicationProvider {
                // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
                // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // 2026-12-19 用户「输入框是实色的、miuix demo 是模糊材质的；消极/中立按钮官方是灰色
                    // 而不是白色」：玻璃弹窗里的控件换成 miuix GlassDialog 官方配套组件 ——
                    // 输入框用 GlassTextField（半透明灰底，叠在玻璃弹窗上透出模糊背板），
                    // 取消用 GlassDialogButton(Normal)（中性灰）、保存用 Primary（主题强调色）。
                    if (isResidenceField) {
                        GlassTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = tr("填写你的居住城市，例如 厦门", ja = "お住まいの都市を入力（例：厦門）", en = "Your city, e.g. Xiamen", hk = "填寫你嘅居住城市，例如 廈門"), useLabelAsPlaceholder = true,
                            singleLine = true,
                            cornerRadius = 20.dp,
                            colors = mgGlassTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .heightIn(min = 56.dp)
                        )
                    } else {
                        GlassTextField(
                            value = draftText,
                            onValueChange = { draftText = it.take(10) },
                            label = tr("最多 10 个字，让对方记住你", ja = "10文字まで。相手の印象に残る一言を", en = "Up to 10 characters", hk = "最多 10 個字，令對方記住你"), useLabelAsPlaceholder = true,
                            singleLine = true,
                            cornerRadius = 20.dp,
                            colors = mgGlassTextFieldColors(),
                            trailingIcon = {
                                Text(
                                    text = "${draftText.length}/10",
                                    color = if (draftText.length > 10) Color.Red else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(end = TextFieldDefaults.InsideMargin.width),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .heightIn(min = 56.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MgDialogButton(
                            onClick = { dismissEdit { editField = null } },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Normal,
                            cornerRadius = 16.dp,
                        ) {
                            Text(
                                text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                        MgDialogButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                dismissEdit {
                                    if (isResidenceField) residence = draftText else message = draftText
                                    saveCurrentEdit()
                                    editField = null
                                }
                            },
                            role = GlassDialogButtonRole.Primary,
                            cornerRadius = 16.dp,
                        ) {
                            Text(
                                text = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    }
                }
            }
        }
    }
    return

    @Composable
    fun MineWideLayout() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(
                        start = SecondaryTopBarHorizontalPadding,
                        end = SecondaryTopBarHorizontalPadding
                    )
            ) {
                var headerBlockHeightPx by remember { mutableIntStateOf(0) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { headerBlockHeightPx = it.height }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("名片", ja = "名刺", en = "Card", hk = "名片"),
                                color = MiuixTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.weight(1f))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                                        .clickable {
                                            showExchangeSheet = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Contactless,
                                        contentDescription = "One-way mode",
                                        tint = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (syncEnabled) {
                            SyncStatusPill(
                                state = syncPillState,
                                onClick = {
                                    syncPillState = SyncPillState.Syncing
                                    musicViewModel.requestSyncNow()
                                },
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                if (true) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .offset { IntOffset(0, -(headerBlockHeightPx / 2)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (mgProfile == null) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    cornerRadius = 24.dp,
                                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.primaryContainer),
                                    
                                    onClick = { navController?.push(Route.SettingsAccount) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = tr("点击登录", ja = "タップしてログイン", en = "Tap to sign in", hk = "點擊登入"),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MiuixTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            } else {
                                val autoFlipToBack = remember(focusedField) {
                                    focusedField == "residence" || focusedField == "message"
                                }
                                val rotation by animateFloatAsState(
                                    targetValue = if (autoFlipToBack) 180f else 0f,
                                    animationSpec = tween(
                                        durationMillis = 400,
                                        easing = FastOutSlowInEasing
                                    ),
                                    label = "mineWideCardFlip"
                                )
                                val densityValue = LocalDensity.current.density
                                val cardShape = identityCardScaledShape(16.dp)
                                BoxWithConstraints(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val cardWidth = maxWidth.coerceAtMost(520.dp)
                                    Box(
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .aspectRatio(IdentityCardAspectRatio)
                                            .graphicsLayer {
                                                shape = cardShape
                                                clip = true
                                                rotationY = rotation
                                                cameraDistance = 12f * densityValue
                                            }
                                    ) {
                                        if (rotation <= 90f) {
                                            Crossfade(targetState = displayCardStyle, label = "mineWideCardStyleFront") { style ->
                                                MyIdentityCard(
                                                    profile = mgProfile,
                                                    animatedVisibilityScope = animatedVisibilityScope,
                                                    style = style,
                                                    webCardId = if (style == 3) displayWebCardId else null,
                                                    enableShared = true,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            Crossfade(targetState = displayCardStyle, label = "mineWideCardStyleBack") { style ->
                                                IdentityCard(
                                                    name = mgProfile.username,
                                                    uid = mgProfile.uid,
                                                    avatarUrl = mgProfile.avatarUrl,
                                                    style = style,
                                                    webCardId = if (style == 3) displayWebCardId else null,
                                                    message = message,
                                                    residence = residence,
                                                    modifier = Modifier.fillMaxSize(),
                                                    shape = identityCardScaledShape(16.dp),
                                                    enableFlip = false,
                                                    initialFlipped = true,
                                                    enableGlare = false,
                                                    enableCraft = true,
                                                    deferEnterUntilLoaded = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            if (mgProfile == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tr("登录后可编辑名片", ja = "ログインすると名刺を編集できます", en = "Sign in to edit your card", hk = "登入後可以編輯名片"),
                                        color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                    )
                                }
                            } else {
                                FlatTabs(
                                    options = listOf(
                                        tr("信息", ja = "情報", en = "Info", hk = "資料"),
                                        tr("卡面", ja = "カード", en = "Card face", hk = "卡面"),
                                        tr("交换", ja = "交換", en = "Exchange", hk = "交換")
                                    ),
                                    selectedIndex = selectedCardPanel,
                                    onOptionSelected = { selectedCardPanel = it },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.TopStart
                                ) {
                                    val contentModifier = Modifier.fillMaxSize()

                                    if (selectedCardPanel == 0) {
                                        LazyColumn(
                                            modifier = contentModifier,
                                            contentPadding = PaddingValues(top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                    item(key = "card_info_residence") {
                                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                                            Text(tr("居住地", ja = "居住地", en = "Location", hk = "居住地"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            TextField(
                                                value = residence,
                                                onValueChange = { residence = it },
                                                label = tr("填写你的居住城市，例如 厦门", ja = "お住まいの都市を入力（例：厦門）", en = "Your city, e.g. Xiamen", hk = "填寫你嘅居住城市，例如 廈門"), useLabelAsPlaceholder = true,
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusChanged { state ->
                                                        focusedField =
                                                            if (state.isFocused) "residence" else if (focusedField == "residence") null else focusedField
                                                    },
                                                cornerRadius = 16.dp,
                                                colors = TextFieldDefaults.textFieldColors(
                                                    backgroundColor = MiuixTheme.colorScheme.surface,

                                                )
                                            )
                                        }
                                    }

                                    item(key = "card_info_message") {
                                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                                            Text(tr("个性留言", ja = "メッセージ", en = "Message", hk = "個性留言"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            TextField(
                                                value = message,
                                                onValueChange = { message = it.take(10) },
                                                label = tr("最多 10 个字，让对方记住你", ja = "10文字まで。相手の印象に残る一言を", en = "Up to 10 characters", hk = "最多 10 個字，令對方記住你"), useLabelAsPlaceholder = true,
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusChanged { state ->
                                                        focusedField =
                                                            if (state.isFocused) "message" else if (focusedField == "message") null else focusedField
                                                    },
                                                cornerRadius = 16.dp,
                                                colors = TextFieldDefaults.textFieldColors(
                                                    backgroundColor = MiuixTheme.colorScheme.surface,

                                                )
                                            )
                                            Text(
                                                text = "${message.length}/10",
                                                color = if (message.length > 10) Color.Red else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                                fontSize = 12.sp,
                                                modifier = Modifier.fillMaxWidth().padding(end = 4.dp, top = 4.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        val p = mgProfile ?: return@Surface
                                                        val createdAt = System.currentTimeMillis()
                                                        val base =
                                                            IdentityCard(
                                                                id = p.uid.toString(),
                                                                name = p.username,
                                                                avatar = p.avatarUrl.orEmpty(),
                                                                signature = "",
                                                                exchangeDate = createdAt,
                                                                cardStyle = displayCardStyle,
                                                                backgroundGradient = null,
                                                                backgroundImageUrl = null,
                                                                message = message,
                                                                residence = residence,
                                                                exchangeCity = tr("定位中…", ja = "位置情報を取得中…", en = "Locating…", hk = "定位緊…")
                                                            )
                                                        previewMyCard = base
                                                        scope.launch {
                                                            val geo = musicViewModel.resolveCurrentUiGeoInfoOrNull()
                                                            val updated =
                                                                base.copy(
                                                                    exchangeCity = geo?.address ?: tr("定位失败", ja = "位置情報を取得できません", en = "Location failed", hk = "定位失敗"),
                                                                    exchangeLatitude = geo?.latitude,
                                                                    exchangeLongitude = geo?.longitude
                                                                )
                                                            val current = previewMyCard
                                                            if (current?.id == base.id && current.exchangeDate == createdAt) {
                                                                previewMyCard = updated
                                                            }
                                                        }
                                                    },
                                                    color = MiuixTheme.colorScheme.surface,
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier.height(44.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .padding(horizontal = 18.dp)
                                                            .fillMaxHeight(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = tr("预览", ja = "プレビュー", en = "Preview", hk = "預覽"),
                                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                                            fontWeight = FontWeight.Medium,
                                                            fontSize = 14.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                    } else if (selectedCardPanel == 1) {
                                        val context = LocalContext.current
                                        val unlocked = unlockedCardStylesState.value
                                        val gson = remember { AppJson.gson }
                                        val webManifestMap by produceState<Map<Int, WebCardManifest>>(emptyMap(), unlocked) {
                                            value = buildMap {
                                                for (s in unlocked) {
                                                    if (s < 3) continue
                                                    val raw = WebCardStore.getStoredManifestJsonByStyleSuspend(context, s) ?: continue
                                                    val manifest = parseWebCardManifestOrNull(raw, gson, style = s) ?: continue
                                                    put(s, manifest)
                                                }
                                            }
                                        }
                                        fun titleForStyle(style: Int): String {
                                            val title = webManifestMap[style]?.title?.trim()
                                            if (!title.isNullOrBlank()) return title
                                            return when (style) {
                                                3 -> tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮")
                                                else -> tr("卡面$style", ja = "カード$style", en = "Card $style", hk = "卡面$style")
                                            }
                                        }

                                        val options = remember(unlocked) {
                                            buildList {
                                                add(Triple(0, tr("渐变橙", ja = "オレンジグラデーション", en = "Orange gradient", hk = "漸變橙"), listOf(Color(0xFFFF6B00), Color(0xFFFF9E00))))
                                                add(Triple(1, tr("渐变蓝", ja = "ブルーグラデーション", en = "Blue gradient", hk = "漸變藍"), listOf(Color(0xFF1565C0), Color(0xFF42A5F5))))
                                                add(Triple(2, tr("渐变绿", ja = "グリーングラデーション", en = "Green gradient", hk = "漸變綠"), listOf(Color(0xFF00C853), Color(0xFFFFD600))))
                                                val webStyles = unlocked.filter { it >= 3 && it != 4 }.sorted()
                                                for (s in webStyles) {
                                                    add(Triple(s, titleForStyle(s), null))
                                                }
                                            }
                                        }
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            modifier = contentModifier,
                                            contentPadding = PaddingValues(top = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            item(key = "redeem_card_entry") {
                                                val shape = RoundedCornerShape(16.dp)
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) { showCardRedeemSheet = true },
                                                    horizontalAlignment = Alignment.Start
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(IdentityCardAspectRatio)
                                                            .clip(shape)
                                                            .background(Color.White),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = null,
                                                            tint = Color.Black.copy(alpha = 0.7f),
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = tr("兑换卡面", ja = "カードと交換", en = "Redeem card face", hk = "兌換卡面"),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MiuixTheme.colorScheme.onBackground
                                                    )
                                                }
                                            }
                                            items(items = options, key = { it.first }) { (style, name, colors) ->
                                                val selected = displayCardStyle == style
                                                val overlayAlpha by animateFloatAsState(
                                                    targetValue = if (selected) 1f else 0f,
                                                    animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                                                    label = "mineWideCardStyleOverlayAlpha"
                                                )
                                                val shape = RoundedCornerShape(16.dp)
                                                val onSelect = {
                                                    if (displayCardStyle != style) {
                                                        updateCardStyle(style)
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) { onSelect() },
                                                    horizontalAlignment = Alignment.Start
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(IdentityCardAspectRatio)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(shape)
                                                        ) {
                                                            if (colors != null) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(
                                                                            Brush.linearGradient(
                                                                                colors = colors,
                                                                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                                                                end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                                            )
                                                                        )
                                                                )
                                                            } else {
                                                                val manifest = webManifestMap[style]
                val webToken = remember(manifest) { webCardVisualHash(manifest, null) }
                                                                val layers = manifest?.layers
                                                                val hasLayerStack = layers != null && layers.any { it != null }
                                                                if (hasLayerStack) {
                                                                    val allLayers = layers.orEmpty().mapNotNull { it }
                                                                    for (layer in allLayers) {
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
                                                                            AsyncImage(
                                                                                model = ImageRequest.Builder(LocalContext.current)
                                                                                    .data(model)
                                                                                    .memoryCacheKey(cacheKey)
                                                                                    .diskCacheKey(cacheKey)
                                                                                    .crossfade(false)
                                                                                    .build(),
                                                                                contentDescription = null,
                                                                                modifier = Modifier
                                                                                    .fillMaxSize()
                                                                                    .graphicsLayer { this.alpha = alpha },
                                                                                contentScale = ContentScale.Crop
                                                                            )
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
                                                                        if (craft.isNotBlank() && craft.lowercase() != "web") {
                                                                            BadgeFinishOverlay(
                                                                                finishId = craft,
                                                                                modifier = Modifier
                                                                                    .fillMaxSize()
                                                                                    .graphicsLayer { this.alpha = alpha }
                                                                            )
                                                                        }
                                                                    }
                                                                } else {
                                                                    val baseImageUrl =
                                                                        manifest?.resolvePrimaryImageUrl()
                                                                            ?.takeIf { it.isNotBlank() }
                                                                            ?.let { normalizeWebCardLink(it) }
                                                                    val link = baseImageUrl?.let { resolveCachedImageUrl(context, it) }
                                                                    val finishId = FinishIdForStyle(style = style, manifestFinish = manifest?.resolvePrimaryCraftId())
                                                                    if (!link.isNullOrBlank()) {
                                                                        AsyncImage(
                                                                            model = ImageRequest.Builder(LocalContext.current)
                                                                                .data(link)
                                                                                .crossfade(true)
                                                                                .build(),
                                                                            contentDescription = null,
                                                                            modifier = Modifier.fillMaxSize(),
                                                                            contentScale = ContentScale.Crop
                                                                        )
                                                                        if (finishId != null) {
                                                                            BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
                                                                        }
                                                                    } else if (finishId != null) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .background(
                                                                                    Brush.linearGradient(
                                                                                        colors = listOf(
                                                                                            Color(0xFF111827),
                                                                                            Color(0xFF1F2937)
                                                                                        ),
                                                                                        start = Offset(0f, Float.POSITIVE_INFINITY),
                                                                                        end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                                                    )
                                                                                )
                                                                        )
                                                                        BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
                                                                    } else {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .background(
                                                                                    Brush.linearGradient(
                                                                                        colors = listOf(
                                                                                            Color(0xFF111827),
                                                                                            Color(0xFF1F2937)
                                                                                        ),
                                                                                        start = Offset(0f, Float.POSITIVE_INFINITY),
                                                                                        end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                                                    )
                                                                                )
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(shape)
                                                                .graphicsLayer { alpha = overlayAlpha }
                                                                .background(
                                                                    Brush.verticalGradient(
                                                                        colors = listOf(
                                                                            Color.Transparent,
                                                                            Color.Black.copy(alpha = 0.45f)
                                                                        )
                                                                    )
                                                                )
                                                        ) {
                                                            Text(
                                                                text = tr("当前使用", ja = "使用中", en = "In use", hk = "目前使用"),
                                                                color = Color.White.copy(alpha = 0.9f),
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(8.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = name,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MiuixTheme.colorScheme.onBackground
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = contentModifier,
                                            contentPadding = PaddingValues(top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (exchangedCards.isEmpty()) {
                                                item(key = "empty_cards") {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 36.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = tr("暂无名片", ja = "名刺がありません", en = "No card yet", hk = "暫無名片"),
                                                            color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                                        )
                                                    }
                                                }
                                            } else {
                                                val zoneId = java.time.ZoneId.systemDefault()
                                                val dayFormatter = java.time.format.DateTimeFormatter.ofPattern(
                                                    tr("yyyy年MM月dd日", ja = "yyyy年MM月dd日", en = "yyyy-MM-dd", hk = "yyyy年MM月dd日")
                                                )
                                                val sortedCards = exchangedCards.sortedByDescending { it.exchangeDate }

                                                data class ExchangeGroup(
                                                    val dayText: String,
                                                    val cityText: String?,
                                                    val cards: List<IdentityCard>
                                                )

                                                val groups = run {
                                                    val result = mutableListOf<ExchangeGroup>()
                                                    val builderCards = mutableListOf<IdentityCard>()

                                                    var currentDay: String? = null
                                                    var currentCityNormalized: String? = null
                                                    var currentCityText: String? = null

                                                    fun flush() {
                                                        val day = currentDay ?: return
                                                        result.add(
                                                            ExchangeGroup(
                                                                dayText = day,
                                                                cityText = currentCityText,
                                                                cards = builderCards.toList()
                                                            )
                                                        )
                                                        builderCards.clear()
                                                    }

                                                    sortedCards.forEach { card ->
                                                        val dayText = java.time.Instant.ofEpochMilli(card.exchangeDate)
                                                            .atZone(zoneId)
                                                            .toLocalDate()
                                                            .format(dayFormatter)
                                                        val cityNormalized = card.exchangeCity?.trim().orEmpty()
                                                        val cityText = cityNormalized.takeIf { it.isNotEmpty() }

                                                        val shouldStartNewGroup =
                                                            currentDay == null ||
                                                                currentDay != dayText ||
                                                                currentCityNormalized != cityNormalized

                                                        if (shouldStartNewGroup) {
                                                            if (builderCards.isNotEmpty()) flush()
                                                            currentDay = dayText
                                                            currentCityNormalized = cityNormalized
                                                            currentCityText = cityText
                                                        }
                                                        builderCards.add(card)
                                                    }
                                                    if (builderCards.isNotEmpty()) flush()
                                                    result.toList()
                                                }

                                                groups.forEachIndexed { groupIndex, group ->
                                                    item(key = "wide_exchange_group_header_${groupIndex}_${group.dayText}_${group.cityText.orEmpty()}") {
                                                        ExchangeCardHeader(
                                                            dateText = group.dayText,
                                                            cityText = group.cityText,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 4.dp)
                                                                .padding(top = 10.dp, bottom = 2.dp)
                                                        )
                                                    }

                                                    itemsIndexed(
                                                        items = group.cards.chunked(2),
                                                        key = { index, row ->
                                                            "wide_exchange_group_${groupIndex}_${index}_" + row.joinToString("-") { "${it.id}_${it.exchangeDate}" }
                                                        }
                                                    ) { rowIndex, rowCards ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(
                                                                    start = 4.dp,
                                                                    end = 4.dp,
                                                                    top = if (rowIndex == 0) 4.dp else 8.dp,
                                                                    bottom = 8.dp
                                                                ),
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            rowCards.forEach { card ->
                                                                IdentityCard(
                                                                    name = card.name,
                                                                    uid = card.id,
                                                                    avatarUrl = card.avatar,
                                                                    style = card.cardStyle ?: 0,
                                                                    webCardId = card.webCardId,
                                                                    backgroundGradient = card.backgroundGradient,
                                                                    backgroundImageUrl = card.backgroundImageUrl,
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .aspectRatio(IdentityCardAspectRatio),
                                                                    cornerRadius = 12.dp,
                                                                    enableGlare = false,
                                                                    enableCraft = false,
                                                                    deferEnterUntilLoaded = true,
                                                                    onClick = { selectedExchangedCard = card }
                                                                )
                                                            }
                                                            if (rowCards.size == 1) {
                                                                Spacer(modifier = Modifier.weight(1f))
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
                }
            }
        }
    }

    // 从 exchangedCards 列表中获取最新的选中卡片数据
    val currentSelectedCard = remember(selectedExchangedCard, exchangedCards) {
        selectedExchangedCard?.let { selected ->
            exchangedCards.find { it.dbId == selected.dbId && it.dbId > 0 }
                ?: exchangedCards.find { it.id == selected.id && it.exchangeDate == selected.exchangeDate }
                ?: selected
        }
    }
    
    if (currentSelectedCard != null) {
        IdentityCardDetailSheet(
            card = currentSelectedCard,
            onDismissRequest = { selectedExchangedCard = null },
            onDeleteCard = { card ->
                onDeleteExchangedCard(card)
                selectedExchangedCard = null
            },
            onSaveCard = { card ->
                musicViewModel.saveExchangedCard(card)
            }
        )
    }
    if (previewMyCard != null) {
        IdentityCardDetailSheet(
            card = previewMyCard!!,
            onDismissRequest = { previewMyCard = null },
            onDeleteCard = null
        )
    }
    if (showCardRedeemSheet) {
        CardRedeemSheet(
            context = context,
            catalogUrl = WebCardDefaults.DefaultManifestUrl,
            onDismissRequest = { showCardRedeemSheet = false },
            onRedeemSuccess = { manifestId, manifestUrl, manifestRawJson, _ ->
                scope.launch {
                    WebCardStore.unlockCardSuspend(context, manifestId)
                    if (!manifestUrl.isNullOrBlank()) {
                        WebCardStore.setManifestUrlByIdSuspend(context, manifestId, manifestUrl)
                    }
                    WebCardStore.setManifestJsonByIdSuspend(context, manifestId, manifestRawJson)
                    unlockedCardStylesState.value = WebCardStore.getUnlockedStylesSuspend(context)
                }
            }
        )
    }

    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val topBarTotalHeightDp = statusBarHeightDp + 56.dp
    val topBarCoverLinePx = statusBarTopPx + with(density) { 56.dp.roundToPx() }
    val topBarFadeRangePx = with(density) { 56.dp.toPx() }
    var savedAlpha by rememberSaveable { mutableFloatStateOf(0f) }
    val mineTopBarTargetAlpha by remember(listState) {
        derivedStateOf {
            if (listState.layoutInfo.totalItemsCount == 0) -1f
            else if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val offset = listState.firstVisibleItemScrollOffset.toFloat()
                val start = with(density) { 64.dp.toPx() }
                val end = with(density) { 120.dp.toPx() }
                ((offset - start) / (end - start)).coerceIn(0f, 1f)
            }
        }
    }
    val mineTopBarAlphaAnim = remember { Animatable(savedAlpha) }
    LaunchedEffect(mineTopBarTargetAlpha) {
        if (mineTopBarTargetAlpha != -1f) {
            savedAlpha = mineTopBarTargetAlpha
            mineTopBarAlphaAnim.animateTo(
                targetValue = mineTopBarTargetAlpha,
                animationSpec = tween(durationMillis = 220, easing = LinearEasing)
            )
        }
    }
    val mineTopBarAlpha = mineTopBarAlphaAnim.value

    // Status Bar Control
    val view = LocalView.current
    // 播放界面展开期间由它独占系统栏，本页跳过写入（见 LocalPlayerOwnsSystemBars）
    val playerOwnsSystemBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current.value
    if (isCurrentTab && !view.isInEditMode && !playerOwnsSystemBars) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            val lightBars = !isDarkTheme && (isWideLayout || mineTopBarAlpha >= 0.72f || dashboardDragProgress >= 0.6f)
            window.statusBarColor =
                if (!isWideLayout && dashboardDragProgress >= 0.6f) {
                    accentBackgroundColor.toArgb()
                } else {
                    android.graphics.Color.TRANSPARENT
                }
            insetsController.isAppearanceLightStatusBars = lightBars
            insetsController.isAppearanceLightNavigationBars = lightBars
        }
    }

    // 拖动光晕状态（声明必须在 MineRefreshedLayout 调用之前）

    if (isWideLayout) {
        MineWideLayout()
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
        val headerImageHeight = 400.dp
        val accentGradientHeight = 96.dp
        val headerTranslateYPx by remember(dashboardDragProgress, density) {
            derivedStateOf { (-dashboardDragProgress * with(density) { headerImageHeight.toPx() }).roundToInt() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accentBackgroundColor)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerImageHeight)
                .align(Alignment.TopCenter)
                .background(accentBackgroundColor)
        )
        Image(
            painter = painterResource(id = R.drawable.udb_bg),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(headerImageHeight)
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, headerTranslateYPx) }
                .alpha((1f - dashboardDragProgress * 0.9f).coerceIn(0f, 1f)),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0.5f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(accentGradientHeight)
                    .align(Alignment.TopCenter)
                    .offset(y = headerImageHeight - accentGradientHeight)
                    .offset { IntOffset(0, headerTranslateYPx) }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, accentBackgroundColor)
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = headerImageHeight)
                    .background(accentBackgroundColor)
            )

            val tabsCutoffDp = with(density) { cardTabsBottomPx.toDp() }
            val cardPanelContentStart = headerImageHeight - 16.dp
            val cardPanelTopPadding = (cardPanelContentStart - tabsCutoffDp).coerceAtLeast(0.dp)
            val cardPanelContentModifier = Modifier
                .fillMaxSize()
                .padding(top = tabsCutoffDp)
                .clipToBounds()

            if (selectedCardPanel == 1) {
                val context = LocalContext.current
                val unlocked = unlockedCardStylesState.value
                val gson = remember { AppJson.gson }
                val webManifestMap by produceState<Map<Int, WebCardManifest>>(emptyMap(), unlocked) {
                    value = buildMap {
                        for (s in unlocked) {
                            if (s < 3) continue
                            val raw = WebCardStore.getStoredManifestJsonByStyleSuspend(context, s) ?: continue
                            val manifest = parseWebCardManifestOrNull(raw, gson, style = s) ?: continue
                            put(s, manifest)
                        }
                    }
                }
                fun titleForStyle(style: Int): String {
                    val title = webManifestMap[style]?.title?.trim()
                    if (!title.isNullOrBlank()) return title
                    return when (style) {
                        3 -> tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮")
                        else -> tr("卡面$style", ja = "カード$style", en = "Card $style", hk = "卡面$style")
                    }
                }
                val options = remember(unlocked) {
                    buildList {
                        add(Triple(0, tr("渐变橙", ja = "オレンジグラデーション", en = "Orange gradient", hk = "漸變橙"), listOf(Color(0xFFFF6B00), Color(0xFFFF9E00))))
                        add(Triple(1, tr("渐变蓝", ja = "ブルーグラデーション", en = "Blue gradient", hk = "漸變藍"), listOf(Color(0xFF1565C0), Color(0xFF42A5F5))))
                        add(Triple(2, tr("渐变绿", ja = "グリーングラデーション", en = "Green gradient", hk = "漸變綠"), listOf(Color(0xFF00C853), Color(0xFFFFD600))))
                        val webStyles = unlocked.filter { it >= 3 && it != 4 }.sorted()
                        for (s in webStyles) {
                            add(Triple(s, titleForStyle(s), null))
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = cardPanelContentModifier,
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = cardPanelTopPadding,
                        bottom = bottomDockHeight + 20.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "redeem_card_entry") {
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showCardRedeemSheet = true },
                            horizontalAlignment = Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(IdentityCardAspectRatio)
                                    .clip(shape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.Black.copy(alpha = 0.7f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tr("兑换卡面", ja = "カードと交換", en = "Redeem card face", hk = "兌換卡面"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onBackground
                            )
                        }
                    }
                    items(items = options, key = { it.first }) { (style, name, colors) ->
                        val selected = displayCardStyle == style
                        val overlayAlpha by animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                            label = "mineCardStyleOverlayAlpha"
                        )
                        val shape = RoundedCornerShape(16.dp)
                        val onSelect = {
                            if (displayCardStyle != style) {
                                updateCardStyle(style)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelect() },
                            horizontalAlignment = Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(IdentityCardAspectRatio)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                ) {
                                    if (colors != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = colors,
                                                        start = Offset(0f, Float.POSITIVE_INFINITY),
                                                        end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                    )
                                                )
                                        )
                                    } else {
                                        val manifest = webManifestMap[style]
                                        val webToken = remember(manifest) { webCardVisualHash(manifest, null) }
                                        val layers = manifest?.layers
                                        val hasLayerStack = layers != null && layers.any { it != null }
                                        if (hasLayerStack) {
                                            val allLayers = layers.orEmpty().mapNotNull { it }
                                            for (layer in allLayers) {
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
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(LocalContext.current)
                                                            .data(model)
                                                            .memoryCacheKey(cacheKey)
                                                            .diskCacheKey(cacheKey)
                                                            .crossfade(false)
                                                            .build(),
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer { this.alpha = alpha },
                                                        contentScale = ContentScale.Crop
                                                    )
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
                                                if (craft.isNotBlank() && craft.lowercase() != "web") {
                                                    BadgeFinishOverlay(
                                                        finishId = craft,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer { this.alpha = alpha }
                                                    )
                                                }
                                            }
                                        } else {
                                            val baseImageUrl =
                                                manifest?.resolvePrimaryImageUrl()
                                                    ?.takeIf { it.isNotBlank() }
                                            val link = baseImageUrl?.let { resolveCachedImageUrl(context, it) }
                                            val finishId = FinishIdForStyle(style = style, manifestFinish = manifest?.resolvePrimaryCraftId())
                                            if (!link.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(LocalContext.current)
                                                        .data(link)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                                if (finishId != null) {
                                                    BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
                                                }
                                            } else if (finishId != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                colors = listOf(
                                                                    Color(0xFF111827),
                                                                    Color(0xFF1F2937)
                                                                ),
                                                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                                                end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                            )
                                                        )
                                                )
                                                BadgeFinishOverlay(finishId = finishId, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                colors = listOf(
                                                                    Color(0xFF111827),
                                                                    Color(0xFF1F2937)
                                                                ),
                                                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                                                end = Offset(Float.POSITIVE_INFINITY, 0f)
                                                            )
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                        .graphicsLayer { alpha = overlayAlpha }
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.45f)
                                                )
                                            )
                                        )
                                ) {
                                    Text(
                                        text = tr("当前使用", ja = "使用中", en = "In use", hk = "目前使用"),
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = cardPanelContentModifier,
                    contentPadding = PaddingValues(top = cardPanelTopPadding, bottom = bottomDockHeight + 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedCardPanel == 0) {
                        item(key = "card_info_residence") {
                            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                                Text(tr("居住地", ja = "居住地", en = "Location", hk = "居住地"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                TextField(
                                    value = residence,
                                    onValueChange = { residence = it },
                                    label = tr("填写你的居住城市，例如 厦门", ja = "お住まいの都市を入力（例：厦門）", en = "Your city, e.g. Xiamen", hk = "填寫你嘅居住城市，例如 廈門"), useLabelAsPlaceholder = true,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { state ->
                                            focusedField =
                                                if (state.isFocused) "residence" else if (focusedField == "residence") null else focusedField
                                        },
                                    cornerRadius = 16.dp,
                                    colors = TextFieldDefaults.textFieldColors(
                                        backgroundColor = MiuixTheme.colorScheme.surface,

                                    )
                                )
                            }
                        }

                        item(key = "card_info_message") {
                            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                                Text(tr("个性留言", ja = "メッセージ", en = "Message", hk = "個性留言"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                TextField(
                                    value = message,
                                    onValueChange = { message = it.take(10) },
                                    label = tr("最多 10 个字，让对方记住你", ja = "10文字まで。相手の印象に残る一言を", en = "Up to 10 characters", hk = "最多 10 個字，令對方記住你"), useLabelAsPlaceholder = true,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { state ->
                                            focusedField =
                                                if (state.isFocused) "message" else if (focusedField == "message") null else focusedField
                                        },
                                    cornerRadius = 16.dp,
                                    colors = TextFieldDefaults.textFieldColors(
                                        backgroundColor = MiuixTheme.colorScheme.surface,

                                    )
                                )
                                Text(
                                    text = "${message.length}/10",
                                    color = if (message.length > 10) Color.Red else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.fillMaxWidth().padding(end = 4.dp, top = 4.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        onClick = {
                                            val p = mgProfile ?: return@Surface
                                            val createdAt = System.currentTimeMillis()
                                            val base =
                                                IdentityCard(
                                                    id = p.uid.toString(),
                                                    name = p.username,
                                                    avatar = p.avatarUrl.orEmpty(),
                                                    signature = "",
                                                    exchangeDate = createdAt,
                                                    cardStyle = displayCardStyle,
                                                    backgroundGradient = null,
                                                    backgroundImageUrl = null,
                                                    message = message,
                                                    residence = residence,
                                                    exchangeCity = tr("定位中…", ja = "位置情報を取得中…", en = "Locating…", hk = "定位緊…")
                                                )
                                            previewMyCard = base
                                            scope.launch {
                                                val geo = musicViewModel.resolveCurrentUiGeoInfoOrNull()
                                                val updated =
                                                    base.copy(
                                                        exchangeCity = geo?.address ?: tr("定位失败", ja = "位置情報を取得できません", en = "Location failed", hk = "定位失敗"),
                                                        exchangeLatitude = geo?.latitude,
                                                        exchangeLongitude = geo?.longitude
                                                    )
                                                val current = previewMyCard
                                                if (current?.id == base.id && current.exchangeDate == createdAt) {
                                                    previewMyCard = updated
                                                }
                                            }
                                        },
                                        color = MiuixTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .padding(horizontal = 18.dp)
                                                .fillMaxHeight(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = tr("预览", ja = "プレビュー", en = "Preview", hk = "預覽"),
                                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (exchangedCards.isEmpty()) {
                            item(key = "empty_cards") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tr("暂无名片", ja = "名刺がありません", en = "No card yet", hk = "暫無名片"),
                                        color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        } else {
                            val zoneId = java.time.ZoneId.systemDefault()
                            val dayFormatter = java.time.format.DateTimeFormatter.ofPattern(
                                                    tr("yyyy年MM月dd日", ja = "yyyy年MM月dd日", en = "yyyy-MM-dd", hk = "yyyy年MM月dd日")
                                                )
                            val sortedCards = exchangedCards.sortedByDescending { it.exchangeDate }

                            data class ExchangeGroup(
                                val dayText: String,
                                val cityText: String?,
                                val cards: List<IdentityCard>
                            )

                            val groups = run {
                                val result = mutableListOf<ExchangeGroup>()
                                val builderCards = mutableListOf<IdentityCard>()

                                var currentDay: String? = null
                                var currentCityNormalized: String? = null
                                var currentCityText: String? = null

                                fun flush() {
                                    val day = currentDay ?: return
                                    result.add(
                                        ExchangeGroup(
                                            dayText = day,
                                            cityText = currentCityText,
                                            cards = builderCards.toList()
                                        )
                                    )
                                    builderCards.clear()
                                }

                                sortedCards.forEach { card ->
                                    val dayText = java.time.Instant.ofEpochMilli(card.exchangeDate)
                                        .atZone(zoneId)
                                        .toLocalDate()
                                        .format(dayFormatter)
                                    val cityNormalized = card.exchangeCity?.trim().orEmpty()
                                    val cityText = cityNormalized.takeIf { it.isNotEmpty() }

                                    val shouldStartNewGroup =
                                        currentDay == null ||
                                            currentDay != dayText ||
                                            currentCityNormalized != cityNormalized

                                    if (shouldStartNewGroup) {
                                        if (builderCards.isNotEmpty()) flush()
                                        currentDay = dayText
                                        currentCityNormalized = cityNormalized
                                        currentCityText = cityText
                                    }
                                    builderCards.add(card)
                                }
                                if (builderCards.isNotEmpty()) flush()
                                result.toList()
                            }

                            groups.forEachIndexed { groupIndex, group ->
                                item(key = "exchange_group_header_${groupIndex}_${group.dayText}_${group.cityText.orEmpty()}") {
                                    ExchangeCardHeader(
                                        dateText = group.dayText,
                                        cityText = group.cityText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .padding(top = 10.dp, bottom = 2.dp)
                                    )
                                }

                                itemsIndexed(
                                    items = group.cards.chunked(2),
                                    key = { index, row ->
                                        "exchange_group_${groupIndex}_${index}_" + row.joinToString("-") { "${it.id}_${it.exchangeDate}" }
                                    }
                                ) { rowIndex, rowCards ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 20.dp,
                                                end = 20.dp,
                                                top = if (rowIndex == 0) 4.dp else 8.dp,
                                                bottom = 8.dp
                                            ),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowCards.forEach { card ->
                                            IdentityCard(
                                                name = card.name,
                                                uid = card.id,
                                                avatarUrl = card.avatar,
                                                style = card.cardStyle ?: 0,
                                                webCardId = card.webCardId,
                                                backgroundGradient = card.backgroundGradient,
                                                backgroundImageUrl = card.backgroundImageUrl,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(IdentityCardAspectRatio),
                                                cornerRadius = 12.dp,
                                                enableGlare = false,
                                                enableCraft = false,
                                                deferEnterUntilLoaded = true,
                                                onClick = { selectedExchangedCard = card }
                                            )
                                        }
                                        if (rowCards.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(10f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 2026-11-14 用户口径「把我的页上滑时出现的顶栏去掉」：
                        // 原来随滚动淡入的那层底色 + 居中标题（用户名/登录）整块移除，
                        // 只保留左侧联系人与右侧设置这两个常驻按钮（它们自带胶囊底，不需要顶栏托底）。
                        .height(topBarTotalHeightDp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        // 编辑态左上角换成「+」胶囊（见下面的飞行层），这里原地淡出
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !mineWidgetEditing,
                            enter = fadeIn(tween(220)),
                            exit = fadeOut(tween(220)),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 20.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                                    .clickable {
                                        showExchangeSheet = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Contactless,
                                    contentDescription = "One-way mode",
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // 居中标题（用户名 / 登录胶囊）已按 2026-11-14 用户口径移除：
                        // 上滑时不再有顶栏淡入。账号入口仍在身份卡与右上角设置页里。

                        if (syncEnabled) {
                            SyncStatusPill(
                                state = syncPillState,
                                onClick = {
                                    syncPillState = SyncPillState.Syncing
                                    musicViewModel.requestSyncNow()
                                },
                                modifier = Modifier
                                    .align(Alignment.Center)
                            )
                        }

                        // Settings Button (Right Aligned)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !mineWidgetEditing,
                            enter = fadeIn(tween(220)),
                            exit = fadeOut(tween(220)),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 20.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
                                    )
                                    .clickable {
                                        onSettingsClick()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MgaideIcons.Settings,
                                    contentDescription = "Settings",
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showTopMyCard) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
                    .padding(top = headerTopPadding)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp)
                    .pointerInput(Unit) {}
            ) {
                if (mgProfile == null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        cornerRadius = 24.dp,
                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.primaryContainer),
                        
                        onClick = { navController?.push(Route.SettingsAccount) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = tr("点击登录", ja = "タップしてログイン", en = "Tap to sign in", hk = "點擊登入"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MiuixTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                } else {
                    val autoFlipToBack = remember(focusedField) {
                        focusedField == "residence" || focusedField == "message"
                    }
                    val rotation by animateFloatAsState(
                        targetValue = if (autoFlipToBack) 180f else 0f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = FastOutSlowInEasing
                        ),
                        label = "mineMyCardFlip"
                    )
                    val densityValue = LocalDensity.current.density
                    val cardShape = identityCardScaledShape(16.dp)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(IdentityCardAspectRatio)
                                .graphicsLayer {
                                    shape = cardShape
                                    clip = true
                                    rotationY = rotation
                                    cameraDistance = 12f * densityValue
                                }
                        ) {
                            if (rotation <= 90f) {
                                Crossfade(targetState = displayCardStyle, label = "mineMyCardStyleFront") { style ->
                                    MyIdentityCard(
                                        profile = mgProfile,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        style = style,
                                        webCardId = if (style == 3) displayWebCardId else null,
                                        enableShared = true,
                                        modifier = Modifier.fillMaxSize(),
                                        onClick = {}
                                    )
                                }
                            } else {
                                Crossfade(targetState = displayCardStyle, label = "mineMyCardStyleBack") { style ->
                                    IdentityCard(
                                        name = mgProfile.username,
                                        uid = mgProfile.uid,
                                        avatarUrl = mgProfile.avatarUrl,
                                        style = style,
                                        webCardId = if (style == 3) displayWebCardId else null,
                                        message = message,
                                        residence = residence,
                                        modifier = Modifier.fillMaxSize(),
                                        shape = identityCardScaledShape(16.dp),
                                        enableFlip = false,
                                        initialFlipped = true,
                                        enableGlare = false,
                                        enableCraft = true,
                                        deferEnterUntilLoaded = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FlatTabs(
                    options = listOf(
                        tr("信息", ja = "情報", en = "Info", hk = "資料"),
                        tr("卡面", ja = "カード", en = "Card face", hk = "卡面"),
                        tr("交换", ja = "交換", en = "Exchange", hk = "交換")
                    ),
                    selectedIndex = selectedCardPanel,
                    onOptionSelected = { selectedCardPanel = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            cardTabsBottomPx =
                                (coordinates.positionInRoot().y + coordinates.size.height.toFloat()).roundToInt()
                        }
                )
        }
    }
}
}
}

@Composable
internal fun AdaptiveUsernameText(
    username: String,
    scale: Float,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        
        // Ensure maxWidth is valid
        val maxWidthPx = with(density) { maxWidth.roundToPx() }
        
        // 1. Base style (1 line)
        val baseFontSize = maxOf(IdentityCardReferenceUsernameFontSp * scale, IdentityCardMinUsernameSp).sp
        val baseStyle = MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.2f,
            color = Color.White
        )
        
        val baseResult = remember(username, baseStyle, maxWidthPx) {
            textMeasurer.measure(
                text = username,
                style = baseStyle,
                constraints = Constraints(maxWidth = maxWidthPx),
                maxLines = 1
            )
        }
        
        if (!baseResult.hasVisualOverflow) {
            Text(
                text = username,
                style = baseStyle,
                maxLines = 1
            )
        } else {
            // 2. Pyramid Split Strategy
            // Rule A: Bottom line longer by 2 chars
            val len = username.length
            val idealSplitIndex = (len - 2) / 2
            val splitIndex = idealSplitIndex.coerceAtLeast(0)

            // Check if ideal split works
            val line1Ideal = username.substring(0, splitIndex)
            val line2Ideal = username.substring(splitIndex)
            
            // Note: We use baseStyle (no shrinking) as requested
            val m1Ideal = textMeasurer.measure(line1Ideal, baseStyle)
            val m2Ideal = textMeasurer.measure(line2Ideal, baseStyle)
            
            val fit1Ideal = m1Ideal.size.width <= maxWidthPx
            val fit2Ideal = m2Ideal.size.width <= maxWidthPx
            
            if (fit1Ideal && fit2Ideal) {
                 Column(horizontalAlignment = Alignment.Start) {
                    Text(text = line1Ideal, style = baseStyle)
                    Text(text = line2Ideal, style = baseStyle)
                }
            } else {
                // Rule B: "Fill bottom normally then top" (Maximize bottom line)
                // Find smallest k such that substring(k) fits AND substring(0,k) fits
                var bestK = -1
                
                // Search for best split (Prioritize making Line 2 as full as possible -> Smallest K)
                for (k in 0 until len) {
                    val sub2 = username.substring(k)
                    val m2 = textMeasurer.measure(sub2, baseStyle)
                    if (m2.size.width <= maxWidthPx) {
                        // Line 2 fits. Check Line 1.
                        val sub1 = username.substring(0, k)
                        val m1 = textMeasurer.measure(sub1, baseStyle)
                        if (m1.size.width <= maxWidthPx) {
                            bestK = k
                            break // Found smallest K (Longest Line 2)
                        }
                    }
                }
                
                if (bestK != -1) {
                     Column(horizontalAlignment = Alignment.Start) {
                        Text(text = username.substring(0, bestK), style = baseStyle)
                        Text(text = username.substring(bestK), style = baseStyle)
                    }
                } else {
                    // Fallback: Standard 2 lines with ellipsis (Top full, Bottom ellipsis)
                    // This handles the "too many words" case
                    Text(
                        text = username,
                        style = baseStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MineRefreshedLayout(
    /** 正被一镜到底抽走的小部件（原位隐藏，见 [MineHiddenWhileMorphing]） */
    morphTarget: MineWidgetMorphTarget? = null,
    /** [MineWidgetMorphTarget.PLAYLIST] 时被抽走的是哪一个歌单（只隐藏那一张歌单卡） */
    morphPlaylistName: String? = null,
    mgProfile: MgUserProfile?,
    cardStyle: Int = 0,
    webCardId: String? = null,
    residence: String,
    message: String,
    syncEnabled: Boolean,
    syncState: SyncPillState,
    onManualSync: () -> Unit,
    onOpenExchangeSheet: () -> Unit,
    onOpenCardStyle: (Float, Float, Float, Float) -> Unit,
    onOpenExchangeHistory: (Float, Float, Float, Float) -> Unit,
    onOpenResidenceEdit: () -> Unit,
    onOpenMessageEdit: () -> Unit,
    donationTotalText: String,
    bindName: String?,
    bindAmount: Double,
    bindRank: Int,
    onOpenDonate: (Float, Float, Float, Float) -> Unit,
    // 毛怪小镇小部件的一镜到底入口（2026-11-14）：首页 / 交易 tab / 服务器状态
    onOpenTownPage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    /** 憨币余额卡：直达交易 tab（2026-11-14 用户口径，原「快捷交易」卡的落点） */
    onOpenTownTradePage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    onOpenTownStatusPage: (MineWidgetMorphTarget, Float, Float, Float, Float) -> Unit =
        { _, _, _, _, _ -> },
    onOpenSettings: () -> Unit,
    /** 拖动光晕状态：由 MineScreen 持有，这里在内容层绘制（见 [MineDragGlowState]） */
    dragGlow: MineDragGlowState? = null,
    navBarPadding: Dp,
    showQuizEntry: Boolean = false,
    onStartQuiz: () -> Unit = {},
    onOpenFavoritesWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    /** FM 收藏小部件（2026-12-21）：点击一镜到底打开音频页 FM 板块的「我的收藏」 */
    onOpenFmFavoritesWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onOpenPlaylistWidget: (name: String, songs: List<MusicItem>, left: Float, top: Float, width: Float, height: Float) -> Unit =
        { _, _, _, _, _, _ -> },
    onOpenHistoryWidget: (Float, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    todayListenHours: Int = 0,
    todayHourMinutes: IntArray = IntArray(24),
    qukuList: List<MusicItem> = emptyList(),
    favoritesList: List<MusicItem> = emptyList(),
    fmFavoritesList: List<MusicItem> = emptyList(),
    listeningHistory: Map<String, Long> = emptyMap(),
    exchangedCards: List<IdentityCard> = emptyList(),
    // 「我的」页小部件编辑态（状态在 MineScreen，顶栏与本页网格共用）
    widgetEditing: Boolean = false,
    onWidgetEditingChange: (Boolean) -> Unit = {},
    widgetAddSheetShowing: Boolean = false,
    onWidgetAddSheetChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val isLoggedIn = mgProfile != null

    // 编辑态顶栏「+ / 完成」的进/出场（2026-11-11 用户口径：照抄播放界面编辑页左上角返回胶囊）：
    // 整屏层 + 中心 pivot 的 1.5 倍缩放飞入到 1，退出放大回 1.5 并整层淡出，播完才卸载。
    // 放在这里是因为手机实际显示的是本函数的 GlassTopAppBar（MineScreen 后面那段是宽屏旧死代码）。
    // 2026-11-24 用户要求「把长按进入小部件编辑态时底栏向下收缩的动画改成点击底栏右侧
    // 悬浮按钮收缩时的收缩动画，展开动画也是」+「点击完成的出现动画显然不一样啊」：
    // 「+ / 完成」原来是自己一套 1.5 倍缩放飞入（还带 60ms 延迟），与底栏那条 dock 曲线
    // 完全不是一路。这里换成与底栏**完全相同**的官方双曲线：
    //   · 几何  tween(400, SearchModeEasing)    缩放 1.5 → 1（同一个缓动、同样时长）
    //   · 模糊/透明度 tween(150, Linear)        进场立即起、退场延迟 100ms
    // 用 updateTransition 统一驱动，和 HomeScreen 底栏的 glassDockTransition 参数逐项一致。
    val mineTbTransition = androidx.compose.animation.core.updateTransition(
        widgetEditing,
        label = "mineTopBarDock",
    )
    val mineTbScale by mineTbTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = 400,
                easing = com.sennagiapp.mgaide.ui.search.SearchModeEasing,
            )
        },
        label = "mineTbScale",
    ) { if (it) 1f else 1.5f }
    val mineTbAlpha by mineTbTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = 150,
                delayMillis = if (targetState) 0 else 100,
                easing = androidx.compose.animation.core.LinearEasing,
            )
        },
        label = "mineTbAlpha",
    ) { if (it) 1f else 0f }
    // 退场动画播完才卸载（与原来同样的语义，只是时长跟着新曲线走）。
    var mineTbExiting by remember { mutableStateOf(false) }
    LaunchedEffect(widgetEditing) {
        if (widgetEditing) {
            mineTbExiting = true
        } else if (mineTbExiting) {
            delay(420)
            mineTbExiting = false
        }
    }
    val statusBarTopDp = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(LocalDensity.current).toDp()
    }

    val showTopRightSettings =
        LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val cardColor = MiuixTheme.colorScheme.surfaceContainer
    val iconBg = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.68f)
    // 当前选中的标签（按 key 而不是下标：标签顺序/显隐可由用户调整，下标会漂移）。
    // 2026-11-13 用户口径「我的页默认展示 home 页的小部件」：默认落自定义（home）页。
    var selectedMineTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("custom") }
    // 长按标签弹出的排序/显隐弹窗
    var mineTabSheetShowing by remember { mutableStateOf(false) }
    // 编辑态虚线加号格的窗口坐标：点「添加到组件」时卡片要飞到这里实装（不是飞到空白处）
    var widgetAddSlotBounds by remember { mutableStateOf<Rect?>(null) }
    // 网格第一格的窗口坐标：添加新组件时据此推算"下一格"当飞行落点
    var firstCustomCellBounds by remember { mutableStateOf<Rect?>(null) }
    // 新组件要落进的"下一格"窗口坐标（由第一格 + 网格规格推算）。
    // 2026-11-25 用户反馈「添加的动画还是不连贯…我说的是从小部件详情页弹窗回到我的页的网格
    // 上这一个行为的动画」：上一版飞行落点只接 widgetAddSlotBounds（空表那张虚线加号格），
    // 网格非空时它是 null（非空表根本不渲染加号格），于是每次添加都走"页面上方 180dp 空白点"
    // 兜底 —— 卡片看着是往上飞走再淡掉，根本没有落到格子上。
    var widgetNextSlotBounds by remember { mutableStateOf<Rect?>(null) }
    // 「添加到可视区最左上」的落点（2026-12-05 用户「不再移动到底部添加，而是添加到当前
    // 显示界面能看到的最左上角且没被顶栏遮的那一块」）：
    // first = 插入下标（= 网格视觉槽位，行首），second = 飞行落点矩形。
    // null = 没有任何整行落在可视区（网格滚出屏幕外），退回页尾追加的旧行为。
    var widgetInsertSlot by remember { mutableStateOf<Pair<Int, Rect>?>(null) }
    // 刚插入的组件 id（自增刻度 + id）：网格据此把新卡当**透明占位**——
    // 位置先空好、旧卡整排让位，等飞行卡落到那一帧才显形
    //（2026-12-07 用户「小部件下落之前就应该让好位置给新小部件，而非一起进行」）。
    var widgetInsertedTick by remember { mutableIntStateOf(0) }
    var pendingRevealId by remember { mutableStateOf<String?>(null) }
    // 让位那一刻锁定的飞行落点：让位后列表变长、`widgetInsertSlot` 会重算成别的位置，
    // 飞行终点必须用**让位前**算好的那一格，否则卡片会飞到一个又挪过位的格子上。
    var pendingRevealBounds by remember { mutableStateOf<Rect?>(null) }
    // 兜底：显形本该由飞行落地回调触发，异常路径（飞行层没起来 / 中途取消）不能让它
    // 永久透明。1200ms 远大于 380ms 的飞行时长，正常流程永远先到。
    LaunchedEffect(pendingRevealId) {
        if (pendingRevealId == null) return@LaunchedEffect
        delay(1200)
        pendingRevealId = null
        pendingRevealBounds = null
    }
    // 网格实测可用宽（含侧栏避让后的真实值），由 item 内的 BoxWithConstraints 上抛。
    // 2026-12-01：外层算弹窗尺寸要用它 —— 不能按屏宽推算，大屏横屏左栏展开时
    // 屏宽比真实可用宽多 262dp，弹窗与网格尺寸就对不上了。NaN = 尚未测量。
    var outerGridMeasuredWidth by remember { mutableStateOf(Float.NaN) }
    // 网格整块的窗口矩形（含已滚出屏幕的部分）+ 它属于哪个 tab。
    // 2026-11-28 用户「如果当前呈现的画面里已经满了，在小组件添加进去的动画进行前
    // 要先快速移动到有空位展示出来的位置，小组件再飞过去」：
    // 「下一格」按数学推算可能落在屏幕外（用户滑到页面下方时尤其明显），
    // 此时必须先滚动把那一格露出来，飞行终点才是可视的落点。
    // 注意**不能**在 isCurrent=false 时清空：三页常驻组合，两侧预加载页每次布局都会
    // 以 false 回报，若清空会把当前页刚上报的矩形覆盖掉（v488 首版 cut 恒为 null 的根因）。
    // 改为记录 tab，读取时校验是不是当前 tab。
    var customGridBounds by remember { mutableStateOf<Rect?>(null) }
    var customGridBoundsTab by remember { mutableStateOf(-1) }
    // 弹窗（已移出 LazyColumn）用的网格规格：item 内那份 gridSpec 依赖 BoxWithConstraints
    // 的实测宽度，外层拿不到，这里按屏宽重算一份，口径与 item 内一致。
    //
    // 2026-12-01 用户「大屏时无法添加小组件，请修复」：
    // 原来这里直接用 `screenWidthDp - 边距*2`，**没有减侧栏避让量**。大屏横屏左栏展开占
    // 262dp，真实可用宽只有「屏宽 − 262dp − 边距」，而网格本体（item 内的 BoxWithConstraints）
    // 算的是实测宽度 —— 两边一宽一窄，弹窗目录卡/预览卡的尺寸比网格大一圈，
    // 飞行终点落到网格之外，添加动画落不到格子上，表现出来就是「加不上」。
    // 现在与网格同源：屏宽 − 侧栏避让 − 边距，并在网格上报实测宽后以实测值为准。
    val outerGridDensity = LocalDensity.current
    val outerGridRailInset = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current
    // 组合期先取屏宽：remember 的 lambda 不是 @Composable，里面读 CompositionLocal 编译不过。
    val outerGridScreenWidth = LocalConfiguration.current.screenWidthDp.dp
    // 网格实测可用宽（由 item 内的 BoxWithConstraints 上抛，见 gridAvailableWidth 处）。
    // NaN = 还没量过（首帧），此时回退到「按屏宽 − 侧栏避让」推算。
    val outerGridAvailableWidth = remember(
        outerGridMeasuredWidth, outerGridRailInset, outerGridScreenWidth,
    ) {
        if (!outerGridMeasuredWidth.isNaN()) {
            outerGridMeasuredWidth.dp
        } else {
            outerGridScreenWidth - outerGridRailInset - MineWidgetSidePadding * 2
        }
    }
    val outerGridSpec = remember(outerGridAvailableWidth, outerGridDensity) {
        mineWidgetGridSpec(outerGridAvailableWidth, outerGridDensity)
    }
    // 正在等确认移除的那个组件（null = 没弹窗）+ 它属于哪个 tab
    var pendingRemoveWidget by remember { mutableStateOf<MineWidgetEntry?>(null) }
    var pendingRemoveTab by remember { mutableStateOf(0) }
    // 同一款可能被添加多份，删除必须按「实例 id」定位，不能只按目录里的基础 id
    var pendingRemoveInstanceId by remember { mutableStateOf<String?>(null) }
    // 2026-12-15：这次删除是「彻底删除歌单」（音频分区/隐藏 tab 下的歌单规则），
    // 还是普通的「移除小部件」。弹窗文案与爆散后的落库都由它区分。
    var pendingRemoveIsPlaylistDelete by remember { mutableStateOf(false) }
    // 正在爆散的那张卡如果是「彻底删除歌单」，散尽后要删掉的歌单基础 id
    var burstDeletesPlaylistId by remember { mutableStateOf<String?>(null) }
    // 两段式删除（2026-11-12 用户口径：碎屑散完再补位）：确认后数据先不删，
    // 由网格把碎屑炸完、卡片塌掉，散尽后回调这里才真正从清单里移除。
    // 记住它属于哪一页，切 tab 时另一页不会乱炸。
    var removingBurstId by remember { mutableStateOf<String?>(null) }
    var burstRemoveTab by remember { mutableIntStateOf(0) }

    // 删除音效：页面一进来就把 SoundPool 解码好。等按下删除才 load 必然慢半拍，
    // 是「音效出现太迟」的老根因（见 WidgetRemoveSound 注释）。
    LaunchedEffect(Unit) { WidgetRemoveSound.preload(context) }

    // 全部标签：分类加一个就要多一个 tab（2026-11-13 用户口径「除了『其它』分类，别的分类
    // 我让你加的时候，那一行 tab 也要有」）。「其它」只是添加弹窗里的分组名，不对应 tab。
    // 这里的顺序是**默认顺序**，用户长按标签可以在排序弹窗里改。
    val mineTabKeys = listOf("custom", "audio", "face", "donate", "town")
    val mineTabLabels = mapOf(
        "custom" to tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
        "audio" to tr("音频", ja = "オーディオ", en = "Audio", hk = "音頻"),
        "face" to tr("面基", ja = "オフ会", en = "Meetup", hk = "面基"),
        "donate" to tr("打赏", ja = "投げ銭", en = "Tips", hk = "打賞"),
        "town" to tr("小镇", ja = "タウン", en = "Town", hk = "小鎮"),
    )
    // 用户自定义的顺序（追加缺失项，保证新增分类自动出现在末尾）与隐藏集合
    var mineTabOrder by remember {
        mutableStateOf(
            loadMineTabOrder(context)
                ?.filter { it in mineTabKeys }
                ?.let { saved -> saved + mineTabKeys.filter { it !in saved } }
                ?: mineTabKeys
        )
    }
    var mineTabHidden by remember { mutableStateOf(loadMineTabHidden(context).filter { it in mineTabKeys }.toSet()) }
    // 设置 → 我的 → 隐藏tab（2026-11-14 用户口径「开启后仅显示自定义小部件」）：
    // 开启后 tab 栏整条不画，可见分类收敛成只有「自定义」；开关由设置页写 prefs，
    // 这里监听同一个 key，切回来立刻生效（见 SettingsPrefs.rememberMineTabBarHiddenState）。
    val mineTabBarHidden = rememberMineTabBarHiddenState().value
    // 可见标签：至少保留一个（最后一个可见的不能隐藏）
    val visibleMineTabs = if (mineTabBarHidden) {
        listOf("custom")
    } else {
        mineTabOrder.filter { it !in mineTabHidden }.ifEmpty { listOf(mineTabOrder.first()) }
    }
    LaunchedEffect(visibleMineTabs) {
        if (selectedMineTab !in visibleMineTabs) selectedMineTab = visibleMineTabs.first()
    }

    // ── 桌面式整页平移（2026-11-13 用户口径）──────────────────────────────────────
    // 「你这加入太多多余的动画了，要像手机桌面一样的屏幕平移滑动，一整个分类一起滑，
    // 不是单个小部件。而且提前加载好两侧切换过来会被看到的小组件，而不是切换的过程才加载」：
    // 当前页 + 左右各一页**常驻组合**（三页都已完成测量/绘制，切页只是把整块内容横向挪动），
    // 不做逐卡错峰、不做淡入淡出、不做缩放。
    //
    // mineTabPageSlide 存的是**绝对页位置**（浮点，单位 = 页宽），不是相对位移：
    // 动画结束不需要改组合基准、也不需要把位移归零，就不会出现"基准先变、位移后归零"
    // 的中间帧（那会闪一下空白）。组合窗口只负责预加载，页面位置一律 = index × 页宽 - slide。
    // 状态放页面级而不是 tab 那个 item 里：item 滚出屏幕会连 remember 一起销毁。
    var mineTabPagerAnimating by remember { mutableStateOf(false) }
    /** 动画起点页：动画期间保留起始页/中间页常驻组合，静止时为 -1。 */
    var mineTabPagerFromIndex by remember { mutableIntStateOf(-1) }
    val mineTabPageSlide = remember {
        Animatable(visibleMineTabs.indexOf(selectedMineTab).coerceAtLeast(0).toFloat())
    }
    val pagerScope = rememberCoroutineScope()

    fun switchMineTab(target: String) {
        if (target == selectedMineTab || mineTabPagerAnimating) return
        val from = visibleMineTabs.indexOf(selectedMineTab).coerceAtLeast(0)
        val to = visibleMineTabs.indexOf(target)
        if (to < 0) return
        // 先扩大组合窗口（起始页→目标页之间所有页），动画开始前它们就已加载完
        mineTabPagerFromIndex = from
        mineTabPagerAnimating = true
        selectedMineTab = target              // 胶囊高亮立刻响应，不等动画
        pagerScope.launch {
            mineTabPageSlide.animateTo(
                targetValue = to.toFloat(),
                animationSpec = tween(durationMillis = 330, easing = FastOutSlowInEasing),
            )
            // 窗口收缩回「当前页 ±1」；画面位置不变，被收掉的页都在屏幕外
            mineTabPagerFromIndex = -1
            mineTabPagerAnimating = false
        }
    }

    // 非点击路径（隐藏标签后的自动纠正、答题完成跳回 custom、标签排序变化）不播滑动，
    // 直接把绝对页位置对齐到新的选中页
    LaunchedEffect(selectedMineTab, visibleMineTabs, mineTabPagerAnimating) {
        if (!mineTabPagerAnimating) {
            mineTabPageSlide.snapTo(
                visibleMineTabs.indexOf(selectedMineTab).coerceAtLeast(0).toFloat()
            )
        }
    }
    // 小部件布局被同步改写后要重读 SP：清单本身放在 remember 里，
    // 组合期不读盘，靠这个计数器当 key
    val widgetLayoutRevision by MineWidgetLayoutSync.revision.collectAsState()
    // 2026-12-21 FM 收藏小部件：老用户音频页一次性补位（只补缺、不打时间戳，见 ensureFmFavoritesEntry）。
    // 放在 LaunchedEffect 里而不是组合期：里面要写 SP，不能在组合里做副作用。
    LaunchedEffect(Unit) { MineWidgetLayoutSync.ensureFmFavoritesEntry(context) }
    // ── 音频分区的用户歌单（2026-12-15）──────────────────────────────────────
    // 用户口径：音频小部件分区顶栏左侧「创建歌单」→ 弹窗起名 → 从底部飞进网格；
    // 样式与「我的收藏」一致；「我的收藏」保留、不可重名。
    // 歌单存在本地 SP（MinePlaylistStore），revision 变化时重读。
    val playlistRevision by MinePlaylistStore.revision.collectAsState()
    val minePlaylists = remember(playlistRevision) { MinePlaylistStore.load(context) }
    // 隐藏 tab（设置 → 我的 → 隐藏tab）：页面只剩自定义页，但歌单规则仍生效 ——
    // 左上角照样出现「创建歌单」按钮，歌单也可直接删除而非移除。
    // 但连底弹窗的「音频」分类不显示歌单小部件（用户口径）。
    val playlistsVisibleInAddSheet = !mineTabBarHidden
    // 动态目录条目（音频分类下的歌单）：隐藏 tab 时为空
    val playlistEntries: List<MineWidgetEntry> = remember(minePlaylists, playlistsVisibleInAddSheet) {
        if (playlistsVisibleInAddSheet) minePlaylistWidgetEntries(minePlaylists) else emptyList()
    }
    // 当前是否处在「有歌单规则」的页面：音频分区，或隐藏 tab 时的自定义页
    val playlistRuleActive = mineTabBarHidden || selectedMineTab == "audio"
    // 飞行启动用的协程作用域（网格让位 / 飞行 / 显形在同一条动画里）
    val widgetFlyScope = androidx.compose.runtime.rememberCoroutineScope()
    // 「创建歌单」弹窗是否打开
    var newPlaylistSheetShowing by remember { mutableStateOf(false) }
    // 刚创建的歌单正在从底部飞进网格：飞行层数据（null = 没有飞行）
    var playlistFlyEntry by remember { mutableStateOf<MineWidgetEntry?>(null) }
    val playlistFlyProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var playlistFlyOrigin by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var playlistFlyTargetBounds by remember { mutableStateOf<Rect?>(null) }
    var tabWidgetIds by remember(widgetLayoutRevision) {
        mutableStateOf(
            listOf(
                // 2026-11-13 用户口径「home 页默认显示听歌记录、我的收藏、卡面更替、交换记录、
                // 打赏小组件」：第 0 格（home）的默认清单就是这五个。
                // 兼容旧版只写在 mine_custom_widgets 里的数据：老用户已有清单优先，没写过才用新默认。
                // 2026-11-13 用户口径：第一位是「首次使用说明」，第二位是「使用常识测试」，
                // 之后才是听歌记录/我的收藏/卡面更替/交换记录/打赏。
                // 迁移见 migrateCustomMineWidgets：引导只插一次（删掉不会再回来），
                // 常识测试未完成时固定跟在引导后面，完成后从清单里清掉。
                migrateCustomMineWidgets(
                    context = context,
                    stored = MineWidgetLayoutSync.loadIds(context, "custom"),
                    quizPending = showQuizEntry,
                ),
                // 其余四页的默认清单与同步投影共用一份（MineWidgetLayoutSync.defaultIds），
                // 免得「页面默认值」和「同步导出/导入的默认值」各写一套、日后新增小部件只改一处
                MineWidgetLayoutSync.loadIds(context, "audio"),
                MineWidgetLayoutSync.loadIds(context, "face"),
                MineWidgetLayoutSync.loadIds(context, "donate"),
                // 毛怪小镇页：默认把 6 张小镇卡都摆上（用户可在这里编辑态拖动排序）
                MineWidgetLayoutSync.loadIds(context, "town"),
            )
        )
    }
    fun setTabWidgets(tab: Int, ids: List<String>) {
        tabWidgetIds = tabWidgetIds.toMutableList().also { it[tab] = ids }
        saveMineTabWidgets(context, mineTabKeys[tab], ids)
    }

    // 2026-12-16 用户「优化歌单小部件在首页的逻辑，只允许用户添加一次，添加一次之后不许在小部件弹窗里出现，
    // 除非用户移除了」：
    // 首页（自定义页）网格里已有的歌单（实例 id 可能带 #N，按基础 id 判定）从小组件弹窗的音频分类里剔除；
    // 用户在首页移除该实例后自动重新出现，可再次添加。
    val addedPlaylistWidgetIds: Set<String> = remember(tabWidgetIds) {
        val customTabIndex = mineTabKeys.indexOf("custom").coerceAtLeast(0)
        tabWidgetIds.getOrNull(customTabIndex)
            .orEmpty()
            .mapNotNull { id -> mineWidgetBaseId(id).takeIf { isMinePlaylistId(it) } }
            .toSet()
    }
    val playlistEntriesForAddSheet: List<MineWidgetEntry> = remember(playlistEntries, addedPlaylistWidgetIds) {
        playlistEntries.filter { it.id !in addedPlaylistWidgetIds }
    }

    /**
     * 新建歌单（2026-12-15）：落盘 → 立刻插入当前页的网格（让位）→ 从底部飞进落点显形。
     * 「当前页」= 隐藏 tab 时是自定义页（`visibleMineTabs` 只有 custom），否则是音频分区。
     * 逻辑与 `MineWidgetAddSheet.addWidgetToMinePage` 一致：先让位（数据进去、旧卡后移、
     * 新卡透明占位），飞行卡落到那一格时撤掉 `pendingRevealId` 让真实卡片显形。
     */
    fun createPlaylistAndFlyIntoGrid(name: String) {
        val created = MinePlaylistStore.create(context, name) ?: return
        val entry = minePlaylistWidgetEntries(listOf(created)).firstOrNull() ?: return
        val tab = mineTabKeys.indexOf(selectedMineTab).coerceAtLeast(0)
        // 让位：插入到可视区最左上（widgetInsertSlot），没有整行可见则追加
        widgetInsertedTick++
        val nextIds = insertMineWidgetInstance(
            tabWidgetIds[tab],
            entry.id,
            widgetInsertSlot?.first,
        )
        pendingRevealBounds = widgetInsertSlot?.second
        pendingRevealId = nextIds.firstOrNull { it !in tabWidgetIds[tab] }
        setTabWidgets(tab, nextIds)
        // 飞行：起点 = 屏幕底部（从底部飞进），终点 = 落点格子（与弹窗那条同一份落点状态）
        val target = widgetInsertSlot?.second ?: widgetNextSlotBounds ?: widgetAddSlotBounds
        playlistFlyTargetBounds = target
        playlistFlyEntry = entry
        widgetFlyScope.launch {
            playlistFlyProgress.snapTo(0f)
            playlistFlyProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            // 落地同一帧：撤掉透明占位让真实卡片显形（与 onWidgetRevealed 同一时序）
            pendingRevealId = null
            pendingRevealBounds = null
            playlistFlyEntry = null
            playlistFlyTargetBounds = null
        }
    }

    // 「首次使用说明」当前步骤（2026-11-13 用户口径）：
    // 0 = 第一步「长按小组件」；用户一旦长按进了编辑态就持久化成 1，文案换成
    // 「即可进入编辑状态，可以把我删掉」。用编辑态而不是卡片自己的长按手势来判断，
    // 是因为长按手势在网格层就被 detectDragGesturesAfterLongPress 吃掉了（进拖拽 + 编辑态），
    // 卡片内部收不到 onLongClick；而"进入编辑态"正是引导要教的动作。
    var mineGuideStep by remember { mutableStateOf(loadMineGuideStep(context)) }
    LaunchedEffect(widgetEditing) {
        if (widgetEditing && mineGuideStep == 0) {
            mineGuideStep = 1
            saveMineGuideStep(context, 1)
        }
    }

    // 「标签栏说明」2026-12-12 起不再有步骤：用户要求「直接一次性显示完整文案」，
    // 所以原来的 mineTabGuideStep / LaunchedEffect(mineTabSheetShowing) 一并删除。

    // 「使用常识测试」完成 → 小部件自动爆炸消失（2026-11-13 用户口径）。
    // showQuizEntry = !quizDone，答题页写完 quiz_version 返回后它会翻成 false；
    // 这里复用删除的两段式爆散：先把 quiz 交给网格炸，散尽后 onBurstFinished 才真正从清单移除。
    var quizPendingSnapshot by remember { mutableStateOf(showQuizEntry) }
    LaunchedEffect(showQuizEntry) {
        if (quizPendingSnapshot && !showQuizEntry) {
            val customTabIndex = mineTabKeys.indexOf("custom")
            val quizId = tabWidgetIds[customTabIndex].firstOrNull { mineWidgetBaseId(it) == "quiz" }
            if (quizId != null) {
                // 常识测试这条没有确认窗，答题完就算确认删除，同样当场响（原来在粒子帧）
                if (!widgetEditing) WidgetRemoveSound.play(context)
                selectedMineTab = "custom"
                burstRemoveTab = customTabIndex
                removingBurstId = quizId
            }
        }
        quizPendingSnapshot = showQuizEntry
    }

    // 编辑态下小部件本体不响应任何点击：只保留右上角的红色减号与长按拖动，
    // 免得在编辑时点一下卡片就跳进对应功能（2026-11-12 用户口径）。
    // 卡片的 clickable 都关掉了 indication，所以这里单纯不执行动作，视觉上没有任何差别。
    // 用 rememberUpdatedState 取点击那一刻的最新值，不依赖 lambda 何时重建。
    val editingWidgetsNow by rememberUpdatedState(widgetEditing)
    // 卡片点击 → **先让按压回弹整段播完，再做展开/跳转**（2026-11-15 用户口径
    // 「改成回弹动画完成再展开吧，这样就不用拖到后面才复位了」）。
    //
    // 以前是点击当场导航：指针手势在那一刻被打断，pressable 的 Release 可能送不到，
    // 卡片停在 0.94，只能等返回落地时补一次复位，于是"返回时会从正常比例缩成下沉比例
    // 又变回正常比例"。现在点击只挂一个等待，等格子里的 widgetPressSink 把缩放弹回 1f
    // 再执行 action —— 卡片被抽走/被盖住的那一刻本来就在正常比例，返回时无需再补复位。
    val widgetTapScope = rememberCoroutineScope()
    val widgetPressGate = remember { MineWidgetPressGate() }
    // 复位刻度：只作兜底（Release 真的丢了的时候，把缩放瞬时归 1，别停在 0.94）。
    var widgetTapTick by remember { mutableIntStateOf(0) }
    fun widgetTap(action: () -> Unit) {
        if (editingWidgetsNow) return
        widgetTapScope.launch {
            if (!widgetPressGate.awaitPressSettled()) widgetTapTick++
            action()
        }
    }
    // 需要卡片窗口矩形的点击（一镜到底那几个）：卡片给的是「取矩形」的 provider，
    // 等按压回弹播完、缩放回到 1f 之后再量。
    // ⚠ 不能在点击那一刻量（卡片原来就是这么做的）：按下时格子被 widgetPressSink 缩放，
    // 窗口坐标带上下沉量、尺寸却是未缩放值，形变按它落地就是左/上缺一条
    //（2026-11-15 用户反馈「裁切的程度和按压下沉的大小有关，点得快几乎没下沉就没事」）。
    fun widgetTapWithBounds(bounds: () -> Rect, action: (Rect) -> Unit) {
        widgetTap {
            val b = bounds()
            if (b != Rect.Zero) action(b)
        }
    }
    // 一镜到底收起（返回落地）时压掉补发的 down（2026-11-15 用户反馈「归位复原的时候，
    // 卡片的左边和顶部被裁掉了一点，停止之后才把裁掉的部分显示出来」）。
    //
    // 浮层被移除的那一帧 hit path 变了，指针若还在屏幕上（返回手势尾部 / 按住不放），
    // Compose 会把这一次 down 补发给新命中的卡片 —— pressable 当成一次按压，卡片从 1f 缩到
    // ~0.977 再弹回，量出来正好是左右上下各内缩 8px（视频逐帧核对过）。
    //
    // ⚠ 必须在**组合期同步**开窗：以前放在 LaunchedEffect 里，协程要等下一次调度才跑，
    // 补发的 down 反而先到，窗口白开。这里直接写进 gate（普通字段，不进 snapshot），
    // 同一帧就已经生效。
    widgetPressGate.syncMorphTarget(morphTarget)

    // 毛怪小镇小部件的数据快照（本地流水/通讯录立刻可读，网关部分异步补）
    val selfUid by com.sennagiapp.mgaide.MGAideApplication.instance
        .sharedMusicViewModel.currentUid.collectAsState()
    val townSnapshot = rememberTownWidgetSnapshot(selfUid)
    // 2026-12-21 用户「设置里的屏蔽开启后是全局屏蔽的……我的页要同步出现一个 FM 收藏小组件
    // ……开启屏蔽后才一起隐藏掉」：设置 → 音频 →「YH的深夜FM」是**功能开关**（true = FM 可用，
    // 与 `HomeAudioPage` 的 `fmEnabled` 同一语义），关掉它才是屏蔽。屏蔽时 FM 收藏小部件整条隐藏
    // （网格里已添加的那张卡也不渲染，添加弹窗目录里也不出现）；重新打开立刻回来。
    val yhFmEnabled by rememberYhFmEnabledState()
    val fmWidgetHidden = !yhFmEnabled
    // 所有小部件的真实卡片：四页共用同一张 id → 卡片 的渲染表（含一镜到底点击与抽走时隐藏）
    val widgetCards: Map<String, @Composable () -> Unit> = mapOf(
        "history" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.HISTORY) {
                MineHistoryWidgetCard(todayListenHours, todayHourMinutes) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenHistoryWidget(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
        "favorites" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.FAVORITES) {
                MineFavoritesWidgetCard(favoritesList, qukuList) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenFavoritesWidget(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
        "exchange" to {
            MineExchangeActionWidgetCard(onClick = { widgetTap(onOpenExchangeSheet) })
        },
        "card_style" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.CARD_STYLE) {
                MineCardStyleWidgetCard(mgProfile, cardStyle, webCardId) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenCardStyle(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
        "exchange_history" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.EXCHANGE_HISTORY) {
                MineExchangeHistoryWidgetCard(exchangedCards) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenExchangeHistory(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
        "city" to {
            MineResidenceWidgetCard(residence, onClick = { widgetTap(onOpenResidenceEdit) })
        },
        "note" to {
            MineNoteWidgetCard(message, onClick = { widgetTap(onOpenMessageEdit) })
        },
        "donate" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.DONATE) {
                MineDonateWidgetCard(donationTotalText, bindName, bindRank, bindAmount) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenDonate(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
        // 首次使用说明（可删，删掉后能在「小部件添加 → 其他」里加回来）
        "guide" to {
            MineFirstUseGuideWidgetCard(
                step = mineGuideStep,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        },
        // 标签栏说明（同构的第二张引导卡，教「长按标签栏呼出自定义」）
        "tab_guide" to {
            MineTabGuideWidgetCard(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        },
        // 使用常识测试（不在添加弹窗里、不允许删除，答完自动爆散）
        "quiz" to {
            MineQuizWidgetCard(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                onClick = { widgetTap(onStartQuiz) },
            )
        },
        // ── 毛怪小镇（2026-11-13）────────────────────────────────────────────
        // 2026-11-14 用户口径「小镇页的小部件点击进入动画也做成一镜到底」：
        // 全部套 TownMorphTapBox 上报卡片窗口坐标，点击把坐标交给宿主播形变
        "town_player" to {
            TownMorphTapBox(
                target = MineWidgetMorphTarget.TOWN_SKIN,
                current = morphTarget,
                onOpen = { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenTownPage(MineWidgetMorphTarget.TOWN_SKIN, b.left, b.top, b.width, b.height)
                    }
                },
            ) { click ->
                TownSkinWidgetCard(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    onClick = click,
                )
            }
        },
        "town_coin" to {
            // 2026-11-14 用户口径「憨币余额小部件改成点击进入交易页」：
            // 原来进小镇首页 tab，现在和已删掉的「快捷交易」卡落点一致，直接开交易 tab
            TownMorphTapBox(
                target = MineWidgetMorphTarget.TOWN_COIN,
                current = morphTarget,
                onOpen = { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenTownTradePage(MineWidgetMorphTarget.TOWN_COIN, b.left, b.top, b.width, b.height)
                    }
                },
            ) { click ->
                TownCoinWidgetCard(
                    snapshot = townSnapshot,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    onClick = click,
                )
            }
        },
        "town_home" to {
            TownMorphTapBox(
                target = MineWidgetMorphTarget.TOWN_HOME,
                current = morphTarget,
                onOpen = { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenTownPage(MineWidgetMorphTarget.TOWN_HOME, b.left, b.top, b.width, b.height)
                    }
                },
            ) { click ->
                TownHomeWidgetCard(
                    snapshot = townSnapshot,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    onClick = click,
                )
            }
        },
        "town_status" to {
            TownMorphTapBox(
                target = MineWidgetMorphTarget.TOWN_STATUS,
                current = morphTarget,
                onOpen = { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenTownStatusPage(MineWidgetMorphTarget.TOWN_STATUS, b.left, b.top, b.width, b.height)
                    }
                },
            ) { click ->
                TownStatusWidgetCard(
                    snapshot = townSnapshot,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    onClick = click,
                )
            }
        },
        "town_transfer" to {
            TownMorphTapBox(
                target = MineWidgetMorphTarget.TOWN_TRANSFER,
                current = morphTarget,
                onOpen = { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenTownPage(MineWidgetMorphTarget.TOWN_TRANSFER, b.left, b.top, b.width, b.height)
                    }
                },
            ) { click ->
                TownTransferWidgetCard(
                    snapshot = townSnapshot,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    onClick = click,
                )
            }
        },
        // FM 收藏（2026-12-21）：与「我的收藏」同一张照片墙卡，数据换成 FM 收藏。
        // 屏蔽 FM 时由 cardFor 拦下（见下），网格与添加弹窗都不会出现这张卡。
        "fm_favorites" to {
            MineHiddenWhileMorphing(morphTarget == MineWidgetMorphTarget.FM_FAVORITES) {
                MineFavoritesWidgetCard(fmFavoritesList, emptyList()) { bounds ->
                    widgetTapWithBounds(bounds) { b ->
                        onOpenFmFavoritesWidget(b.left, b.top, b.width, b.height)
                    }
                }
            }
        },
    )
    val headerHeight = 420.dp
    val avatarSize = 100.dp

    // 分层越位回弹
    val layeredState = remember { LayeredOverscrollState() }
    val (rootModifier, _, bottomModifier) = rememberLayeredBounceOverscroll(
        state = layeredState,
        topResistMultiplier = 1.6f
)

    // 列表滚动状态：驱动背景图折叠与顶栏收起
    val listState = rememberLazyListState()

    // 下拉刷新状态（2026-12-08 用户「我的页去掉那个头像右下角同步按钮，改为下拉刷新」）。
    //
    // ⚠️ `PullToRefreshState.isRefreshing` 是 internal 的，读不到；刷新态只能由业务侧给。
    // 这里直接绑 [syncState]（MusicViewModel 按同步里程碑推导的三态），好处是
    // 「后台同步在跑」和「用户刚下拉」显示的是同一个转圈，不会互相打架。
    val minePullState = rememberPullToRefreshState()
    val mineRefreshing = syncState == SyncPillState.Syncing

    // 停机维护期间禁用下拉刷新（2026-12-16 用户要求）：用内层 nestedScroll 把下拉余量
    // 吃掉，PullToRefresh 收不到位移就不会起刷新头；onManualSync 那侧还有一层 guard。
    val syncMaintenanceActive = com.sennagiapp.mgaide.ui.components.rememberCloudMaintenanceActive()
    val syncMaintenanceActiveState = rememberUpdatedState(syncMaintenanceActive)
    val pullRefreshGuard = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!syncMaintenanceActiveState.value) return Offset.Zero
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                return if (available.y > 0f) Offset(0f, available.y) else Offset.Zero
            }
        }
    }

    // 刷新头的让位：本页顶部是头像大图（statusBarsPadding + 64dp 起），
    // 指示器不往下推就会顶在状态栏里、压在头像上。
    // 与音频页同一口径 —— 反编译确认 RefreshHeader 的落点只由 contentPadding.top 决定。
    val mineRefreshHeaderTopPadding = 64.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 侧栏让位要在组合期先取成局部变量：railLayoutInset 的 lambda 在测量阶段执行，
    // 那里不是 @Composable，直接读 CompositionLocal 编译不过。
    val mineRailInset = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current

    // 顶栏玻璃材质的采样源（2026-11-21 用户口径「我的页也做工具页那种顶栏模糊效果」）：
    // 与首页工具页同源 —— 挂在下方的滚动内容层上，顶栏的玻璃设置钮采样它身后的头像/卡片。
    // 无 runtime shader 时 GlassTopAppBar 内部自行回落纯色，这里不必判断。
    // 注意底色要在 composable 上下文先取出来：rememberLayerBackdrop 的 draw scope 里不能读 MiuixTheme。
    val topBarBackdropColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val topBarBackdrop = rememberLayerBackdrop(backgroundColor = topBarBackdropColor)
    val topBarScrollBehavior = MiuixScrollBehavior()


    // 拖动光晕（2026-11-14 用户口径「让其它控件被照亮，不要照亮背景层」）：
    // 网格只写状态，这里在**可滚动内容层**绘制 —— 头图/页面底色是它的兄弟节点、不在这一层，
    // 所以光只落在头像、tab、小部件、卡片这些内容像素上。
    val glowState = dragGlow ?: remember { MineDragGlowState() }
    val glowLayer = rememberGraphicsLayer()
    var glowLayerWindow by remember { mutableStateOf(Offset.Zero) }
    // 列表视口尺寸（添加小部件前判断"下一格"是否已在可视区用）
    // 窗口像素尺寸（真实可视区）：判断「空位是否在屏幕上」必须用它，
    // 不能用 LazyColumn 高度 —— 条目总高超出屏幕时 LazyColumn 自身高度也会接近内容高。
    val windowSizePx = LocalWindowInfo.current.containerSize
    // 光晕浮层自己在窗口里的位置：遮罩 layer 是内容层坐标系，浮层要先把画布平移过去
    var glowOverlayWindow by remember { mutableStateOf(Offset.Zero) }
    // 每帧都要用的画笔/路径缓存起来：以前在 draw 里 new Paint()，拖动时每帧分配两份
    val glowPlusPaint = remember { Paint().apply { blendMode = BlendMode.Plus } }
    val glowMaskPaint = remember { Paint().apply { blendMode = BlendMode.DstIn } }
    val glowCardPath = remember { Path() }
    val density = LocalDensity.current

    // 顶栏头像的折叠淡入（2026-11-21 用户口径「模糊顶栏出现时也顺便出现用户的头像上去，
    // 和 miuix 折叠标题那种模糊出现文字那样」）。
    //
    // 照抄 miuix BasicTopAppBar 的 smallTitle 时序：一个布尔翻转触发 spring，
    // alpha 0→1、translationY 20→0 同时跑，并叠加 BlurEffect 景深模糊（随 alpha 收敛）。
    // 这里不用 expandable=true + scrollBehavior 那套：本页大标题就是下方列表里的头像，
    // 开了 expandable 反而会让 nestedScroll 去折叠一块并不存在的顶栏大标题，
    // 把上滑手势吃掉。改为直接读 listState 的滚动量推布尔翻转。
    //
    // 2026-11-21 修正（用户反馈「没出现」）：阈值原定 220dp —— 那是头像整块滚出屏幕之后的
    // 位置，而 band 渐变 32dp 就开始浮出，于是模糊带都出来了头像还没触发。对齐 band 的
    // 浮出时机（RampDistance 32dp）：滚过 48dp 就翻转，头像与模糊带基本同时出现。
    val topBarAvatarVisible by remember(listState) {
        derivedStateOf {
            val idx = listState.firstVisibleItemIndex
            if (idx > 0) {
                true
            } else {
                val threshold = with(density) { 48.dp.toPx() }
                listState.firstVisibleItemScrollOffset.toFloat() >= threshold
            }
        }
    }
    val topBarAvatarAlpha = remember { Animatable(0f) }
    val topBarAvatarOffsetY = remember { Animatable(20f) }
    LaunchedEffect(topBarAvatarVisible) {
        if (topBarAvatarVisible) {
            // 与 miuix 同款 spring：damping 1.0 / response 0.3s
            val showSpec = spring<Float>(dampingRatio = 1.0f, stiffness = 1200f)
            launch { topBarAvatarAlpha.animateTo(1f, showSpec) }
            launch { topBarAvatarOffsetY.animateTo(0f, showSpec) }
        } else {
            val hideSpec = spring<Float>(dampingRatio = 1.0f, stiffness = 2000f)
            launch { topBarAvatarAlpha.animateTo(0f, hideSpec) }
            launch { topBarAvatarOffsetY.animateTo(20f, hideSpec) }
        }
    }
    val topBarAvatarTint = MiuixTheme.colorScheme.surfaceVariant
    // 2026-12-11 用户「大屏时不需要显示未折叠的标题…左侧栏折叠成为顶栏后顶部的标题要淡化消失，
    // 之前你好像只做了子页面的适配」：本页没有文字标题（大标题就是下方列表里的头像），
    // 折叠态显示的是顶栏中间那颗小头像 —— 它就是本页的「折叠标题」，
    // 侧栏折叠成药丸后必须跟着淡化消失，否则会有一颗粒子挂在折叠成顶栏的侧栏旁边。
    // 口径与子页模板 MgSecondaryPage（:362-371）完全一致：alpha 直读 railState.progress，
    // 与左栏 morph 共用同一条曲线，不另开动画。
    val mineRailState = com.sennagiapp.mgaide.ui.home.LocalRailState.current
    // 2026-12-13 用户「手机的横屏从我的页进去的页面会不显示折叠后的标题」：
    // 原判据只看窗口宽 ≥ 600dp —— 手机横屏命中，但它没有左栏、progress 恒 0，标题 alpha 恒 0。
    // 与 NavGraph.railMounted 同口径：短边 ≥ 600dp 才是左栏在位的大屏形态。
    val mineIsRailWideUi = mineRailState != null &&
        com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    val mineRailTitleFollow = mineIsRailWideUi &&
        com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow.current
    // 顶栏标题（= 折叠态小头像）的侧栏联动系数：左栏在位时随 progress 淡出，否则恒 1。
    val mineRailTitleAlpha: () -> Float = if (mineRailTitleFollow) {
        { (mineRailState?.progress ?: 0f).coerceIn(0f, 1f) }
    } else {
        { 1f }
    }
    val headerHeightPx = with(density) { headerHeight.toPx() }
    // 2026-11-14 用户口径「我让你删顶栏，之后现在还剩个头像在左上角，给我删掉」：
    // 顶栏的底色、标题、左上头像现在全部没有了，原来驱动它们随滚动淡入的折叠进度
    // （topBarCollapsePx / collapseFraction / collapseAnim / topBarColor）已无消费者，一并删掉。

    // 编辑态常亮压暗（2026-11-14 用户口径：「只要处于编辑状态就一直压暗，即便小部件弹窗
    // 收了起来」；同时嫌 0.40 太深，改成淡一档）。只压在「页面底色 + 头图」上 ——
    // 这一层在 LazyColumn 之前声明，头像/顶栏/卡片面板/网格都画在它上面，颜色不变。
    // 目标值挂编辑态而不是弹窗下沉进度：弹窗收起（或升回原位）后编辑态仍在，压暗就该继续；
    // 用 animateFloatAsState 过渡，进出编辑态不会硬切，alpha 在绘制阶段读取只重绘不重组整页。
    val editDim by animateFloatAsState(
        targetValue = if (widgetEditing) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = LinearOutSlowInEasing),
        label = "mineEditDim",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerColor)
    ) {
        // 顶栏玻璃的采样盒（2026-11-21 修正：此前 layerBackdrop 只挂在 LazyColumn 上，
        // 而头图是它的兄弟节点、自己 offset 折叠 —— 结果滚动后顶栏的模糊里只有文字/卡片
        // 重影，橙色头图完全采不进去（用户截图反馈）。把「头图 + 列表」包进同一个采样盒，
        // GlassTopAppBar 留在盒子外面（兄弟节点），既采得到全部内容又不会自引用递归。
        Box(
            modifier = Modifier
                .fillMaxSize()
                // 回弹层的 nestedScroll 必须挂在**这一层**（PullToRefresh 外面），
                // 不能挂在 LazyColumn 的 modifier 上 —— 原因见下面 LazyColumn 处的注释。
                .then(rootModifier)
                .layerBackdrop(topBarBackdrop)
        ) {
        // 背景图 + 渐进式淡化遮罩：随列表滚动折叠移出屏幕（保留顶部越位回弹）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    // 连续折叠量：第一个 item（头部大图）滚出后接着累加 offset，
                    // 避免 index 0→1 那一帧背景图整体位移跳变（顶栏闪烁的诱因之一）。
                    val scrolled = if (listState.firstVisibleItemIndex > 0) {
                        headerHeightPx + listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        listState.firstVisibleItemScrollOffset.toFloat()
                    }
                    IntOffset(0, -scrolled.roundToInt())
                }
                .unclippedBounceTranslation(layeredState)
        ) {
            Image(
                painter = painterResource(id = R.drawable.udb_bg),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.05f),
                                Color.White.copy(alpha = 0.1f),
                                containerColor
                            )
                        )
                    )
            )
        }

        // 压暗层：只盖在「页面底色 + 头图」上（这层在 LazyColumn 之前声明，
        // 所以头像/顶栏/卡片面板/网格都画在它上面，颜色不变）。
        // 编辑态常亮、强度 0.20（原来弹窗下沉时是 0.40，用户嫌太深）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dim = editDim * 0.20f
                    if (dim > 0.001f) {
                        drawRect(Color.Black.copy(alpha = dim))
                    }
                }
        )

        // 第二组：可滚动内容区域（应用底部越位效果）
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            // 下拉刷新（2026-12-08 用户「我的页去掉那个头像右下角同步按钮，改为下拉刷新，
            // 使用 miuix 刷新动画」）：
            //
            // 那个圆形按钮只做一件事 —— 触发一次同步，但它压在头像右下角，
            // 既挡头像又和「点头像换头像」抢同一块手势区。改成下拉刷新后动作更自然，
            // 动画直接用 miuix 的 PullToRefresh 标准实现，不自绘。
            //
            // 刷新头落点由 contentPadding.top 决定（反编译 PullToRefreshKt 确认：
            // `RefreshHeader(modifier = Modifier.offset(y = contentPadding.calculateTopPadding()))`）。
            // 本页顶部是头像大图区，不传 top 会把指示器钉在状态栏里、压在头像上，
            // 所以这里给一段让位；bottom 与列表自身一致，否则落点会偏。
            //
            // 2026-12-13 用户「平板横屏有左侧栏时，下拉刷新没有避开左侧栏再进行居中」：
            // 刷新头由 miuix 自己画，横向居中基准是**本节点的宽度**。本节点原来整屏宽，
            // 而列表内容用 contentPadding.start 让开了侧栏 —— 两者中轴相差 railInset / 2，
            // 指示器就偏在内容区中轴的左侧。与曲库页（HomeAudioPage）同一修法：
            // 让位从列表的 contentPadding 上移到本容器，改用测量期平移（railLayoutInset，
            // 不收窄节点宽度、不触发逐层重排），居中基准即内容区。
            // 背景头图 / 底色是本容器的兄弟节点，不受影响，仍铺满整屏。
            PullToRefresh(
                isRefreshing = mineRefreshing,
                onRefresh = onManualSync,
                modifier = Modifier
                    .fillMaxSize()
                    .railLayoutInset { mineRailInset },
                pullToRefreshState = minePullState,
                contentPadding = PaddingValues(
                    top = mineRefreshHeaderTopPadding,
                    bottom = navBarPadding + 120.dp,
                ),
                refreshTexts = listOf(
                    tr("下拉同步", ja = "引いて同期", en = "Pull to sync", hk = "下拉同步"),
                    tr("松开立即同步", ja = "離して同期", en = "Release to sync", hk = "鬆手即刻同步"),
                    tr("同步中…", ja = "同期中…", en = "Syncing…", hk = "同步緊…"),
                    tr("已同步", ja = "同期済み", en = "Synced", hk = "已同步"),
                ),
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // ⚠️ rootModifier（回弹层的 nestedScroll）已上移到父 Box，不能留在这里。
                    // 2026-12-08 排查「我的页下拉刷新不生效」：nestedScroll 的 onPostScroll
                    // 分发顺序是**从内到外**（LazyColumn → 回弹层 → PullToRefresh）。
                    // 回弹层挂在 LazyColumn 上时它先拿到剩余位移，而它的实现是
                    // `return available` —— 把还没被消费的位移**全额吃掉**，
                    // PullToRefresh 的连接永远收到 0，攒不够触发阈值，刷新头压根不出现。
                    // 把它提到 PullToRefresh 外面，顺序变成 LazyColumn → PullToRefresh → 回弹层，
                    // 下拉位移先被刷新头取走，剩下的才轮到回弹。
                    .then(bottomModifier)
                    // 维护期吞掉下拉余量（位置与回弹层同理：在 PullToRefresh 内层才能先拿到位移）
                    .nestedScroll(pullRefreshGuard)
                    .nestedScroll(topBarScrollBehavior.nestedScrollConnection)
                    .onGloballyPositioned {
                        glowLayerWindow = it.positionInWindow()
                    }
                    .drawWithContent {
                        // 光晕遮罩：拖动期间把内容录进 glowLayer，浮层用它的 alpha 当遮罩，
                        // 光只落在已绘制的内容像素上（背景头图/底色是兄弟节点，不会上光）。
                        // 2026-11-14 用户口径「优化小部件拖动帧率」：这一帧的录制只在
                        // maskActive 翻转（起拖/落位）与内容本身重绘时发生，光心跟手不再
                        // invalidate 本层 —— 以前每帧都在这里重录整页内容，卡越复杂越掉帧。
                        if (glowState.maskActive) {
                            glowLayer.record { this@drawWithContent.drawContent() }
                        }
                        drawContent()
                    },
                // 底部安全距：与推荐页内容底距（120dp）对齐——只有 navBarPadding+24dp 时
                // 面基等胶囊的最后一排卡片到底只露出一个头，拉不上来看全（2026-11-07 用户反馈）
                contentPadding = PaddingValues(
                    // 2026-11-25 整体架构：内容让开侧栏（主壳连续值）。
                    // 本页背景（头像大图/渐变）仍铺满整屏，所以侧栏底部透出的是本页内容。
                    // 2026-12-13：这个让位已上移到外层 PullToRefresh 容器（刷新头中轴对齐），
                    // 这里归 0，否则会缩进两次。
                    start = 0.dp,
                    bottom = navBarPadding + 120.dp,
                )
            ) {
                // 头部：头像/昵称/UID 叠在背景图上（背景图为独立图层，随列表滚动折叠）
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(4.dp, Color.White, CircleShape)
                            ) {
                                val avatar = mgProfile?.avatarUrl?.trim().orEmpty()
                                if (avatar.isNotBlank()) {
                                    AsyncImage(
                                        // 头像走本地文件缓存，避免源站 no-store 导致冷启动重复下载
                                        model = ImageRequest.Builder(context)
                                            .data(rememberAvatarFileModel(context, avatar))
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MiuixTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                            // 2026-12-08 用户「我的页去掉那个头像右下角同步按钮，改为下拉刷新」：
                            // 这里原来挂着一个 SyncCircleButton（云图标 + 按压即同步）。
                            // 它压在头像右下角，既挡头像、又和「点头像」抢手势区，
                            // 而它唯一的动作（触发一次同步）现在由下拉刷新承担 —— 见下方
                            // PullToRefresh。故整块删除，不再保留任何头像上的浮标。
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isLoggedIn) {
                            Text(
                                text = mgProfile.username.takeIf { it.isNotBlank() } ?: tr("未命名用户", ja = "名無しユーザー", en = "Unnamed user", hk = "未命名用戶"),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "UID ${mgProfile.uid}",
                                fontSize = 14.sp,
                                color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        } else {
                            Button(
                                onClick = { navController?.push(Route.SettingsAccount) },
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(horizontal = 26.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = tr("登录账号", ja = "アカウントにログイン", en = "Sign in", hk = "登入帳號"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 2026-11-29 用户「未登录时不是不显示网格吗，单独搞个 miuix 的列表来显示就行了」：
                // 未登录时整块胶囊 + 网格都不渲染，原先那张 1:1 的「使用常识测试」方卡也就跟着消失了。
                // 这里补一条**独立列表行**（miuix Card + BasicComponent，与设置页那些行同款），
                // 位置在登录按钮下面；答完之后 showQuizEntry 翻 false，这一行自然消失。
                if (!isLoggedIn && showQuizEntry) {
                    item(key = "mine_quiz_entry") {
                        Spacer(modifier = Modifier.height(24.dp))
                        // 2026-11-29 用户「未登录时那个使用常识测试的方块，按压反馈没有用 miuix 按压反馈」：
                        // Card + BasicComponent 本身走 Material ripple；外面套一层 MiuixIndicationProvider
                        // 把 LocalIndication 换成 miuix 的矩形压暗，与全站列表行一致。
                        MiuixIndicationProvider {
                            top.yukonga.miuix.kmp.basic.Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                cornerRadius = 20.dp,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                top.yukonga.miuix.kmp.basic.BasicComponent(
                                    title = tr("使用常识测试", ja = "常識テストについて", en = "Common sense test", hk = "使用常識測試"),
                                    summary = tr("完成前会一直提示", ja = "完了するまで案内が表示されます", en = "Keeps prompting until done", hk = "完成前會一直提示"),
                                    onClick = onStartQuiz,
                                )
                            }
                        }
                    }
                }

                // 横向滚动胶囊 + 卡片（2026-11-06 改版，替代原快速操作/信息卡/打赏/测试入口）
                if (isLoggedIn) {
                    item(key = "mine_pills") {
                        // 距 UID 区块下移留白（2026-11-06 用户口径："放的有点高了"；
                        // tab 与内容并入同一 item，整体同步位移）
                        // 隐藏 tab 时整条胶囊不画，上间距也收一点，别留一块空白
                        Spacer(modifier = Modifier.height(if (mineTabBarHidden) 20.dp else 40.dp))
                        // 厦门页顶栏同款胶囊（XiamenTopTextTabs 口径）：18dp 圆角、
                        // 选中主色动画、miuix 按压反馈、Vibrator EFFECT_TICK 震动
                        val context = LocalContext.current
                        // 切页状态在页面级（见 mineTabPageSlide 附近），这里只调 switchMineTab
                        // 触发整页横向平移；两侧页面早已组合好，切换过程中不需要加载。
                        // 标签列表由「顺序 + 显隐」驱动（2026-11-13 用户口径：分类加一个就要有一个 tab；
                        // 长按标签可拖动排序、显示/隐藏）。「自定义」格仍是 home 正圆图标、不带文案。
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 隐藏 tab 时条目数给 0：LazyRow 的高度由 item 撑起，空列表就是 0 高，
                            // 胶囊整条不显示（比在外面套 if 改动小，也不影响后面的 pager）
                            items(
                                count = if (mineTabBarHidden) 0 else visibleMineTabs.size,
                                key = { visibleMineTabs[it] },
                            ) { index ->
                                val tabKey = visibleMineTabs[index]
                                val title = mineTabLabels[tabKey] ?: tabKey
                                val isSelected = tabKey == selectedMineTab
                                // 第一格「自定义」改成 miuix home 正圆图标、不再带文案；
                                // 其余仍是 18dp 圆角胶囊 + 文案（2026-11-13 用户口径）。
                                val isHomePill = tabKey == "custom"
                                val backgroundColor by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                                  else MiuixTheme.colorScheme.surfaceContainer,
                                    label = "minePillBg"
                                )
                                val contentColor by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                  else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "minePillContent"
                                )
                                val tabInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .then(if (isHomePill) Modifier.width(36.dp) else Modifier)
                                        .clip(if (isHomePill) CircleShape else RoundedCornerShape(18.dp))
                                        .background(backgroundColor)
                                        .pressable(
                                            interactionSource = tabInteraction,
                                            indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                                        )
                                        // 长按标签 → 排序 / 显隐弹窗（2026-11-13 用户口径）
                                        .combinedClickable(
                                            interactionSource = tabInteraction,
                                            indication = null,
                                            onClick = {
                                                @Suppress("DEPRECATION")
                                                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                                vibrator?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
                                                // 整页横向平移：两侧页面已常驻组合，直接滑过去
                                                switchMineTab(tabKey)
                                            },
                                            onLongClick = {
                                                @Suppress("DEPRECATION")
                                                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                                                vibrator?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_HEAVY_CLICK))
                                                mineTabSheetShowing = true
                                            },
                                        )
                                        .then(if (isHomePill) Modifier else Modifier.padding(horizontal = 20.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isHomePill) {
                                        Icon(
                                            imageVector = MgaideIcons.Home,
                                            contentDescription = title,
                                            tint = contentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = title,
                                            color = contentColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        // 动态列数（2026-11-08 用户口径：平板展开侧栏/竖屏默认 4 列、
                        // 收起侧栏横屏可多一列，手机 2 列——按可用宽度以 160dp 目标卡宽
                        // 推导，2~5 列随宽度自适应；列数变化由网格内动画平滑过渡）
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            // 可用宽去抖（2026-11-09 三段式口径）：侧栏 320ms 宽度动画期间
                            // 只变行尾空隙（卡宽固定不动），停稳 80ms 后才重排 + 滑动补位
                            var settledGridAvailableWidth by remember { mutableStateOf(Float.NaN) }
                            LaunchedEffect(maxWidth.value) {
                                if (maxWidth.value > 0f) {
                                    delay(80)
                                    settledGridAvailableWidth = maxWidth.value
                                }
                            }
                            val gridAvailableWidth = if (settledGridAvailableWidth.isNaN()) {
                                maxWidth - 40.dp
                            } else {
                                settledGridAvailableWidth.dp - 40.dp
                            }
                            // 2026-12-01 用户「大屏时无法添加小组件」：
                            // 把**实测可用宽**上抛给页面级（添加弹窗的目录/预览/飞行层要用）。
                            // 外层只能按屏宽推算，大屏横屏左栏展开时屏宽比真实可用宽多 262dp，
                            // 弹窗里的卡会比网格里的大一圈，飞行落点因此落到格子之外。
                            // 去抖后的值才上抛（与网格重排同一时机），避免侧栏动画期间抖动。
                            SideEffect {
                                outerGridMeasuredWidth = gridAvailableWidth.value
                            }
                            // 尺寸只在这里算一次（2026-11-12 口径「提前做好尺寸计算」）：
                            // 页面网格、空表虚线加号格、添加弹窗的目录/预览/飞行层全用这份 spec，
                            // 卡宽/列数/间距与曲库页同源，飞行落点和预览尺寸就不会各算一套。
                            val gridDensity = LocalDensity.current
                            val gridSpec = remember(gridAvailableWidth, gridDensity) {
                                mineWidgetGridSpec(gridAvailableWidth, gridDensity)
                            }
                            // 新组件要落进的"下一格"：按网格规格从第一格推算（空表时用那张加号卡）
                            val nextCustomSlotBounds = firstCustomCellBounds?.let { first ->
                                val cellPx = with(gridDensity) { gridSpec.cell.toPx() }
                                val stepPx = cellPx + gridSpec.gapPx
                                val columns = gridSpec.columns.coerceAtLeast(1)
                                val index = tabWidgetIds[mineTabKeys.indexOf(selectedMineTab)].size
                                val left = first.left + (index % columns) * stepPx
                                val top = first.top + (index / columns) * stepPx
                                Rect(left, top, left + cellPx, top + cellPx)
                            }
                            // 2026-12-05 用户「添加小部件不再移动到底部添加，而是添加到当前显示
                            // 界面能看到的最左上角且没被顶栏遮的那一块」：
                            // 落点从「末尾下一格」改为「可视区里最靠上的整行行首」——插入时该行
                            // 及以下组件整体后移一行，新卡片正好出现在眼前，不再需要滚动让位。
                            // 判定沿用旧滚动逻辑的安全区口径：顶部让出顶栏 120dp、底部让出 96dp。
                            val insertSlotInfo = firstCustomCellBounds?.let { first ->
                                val cellPx = with(gridDensity) { gridSpec.cell.toPx() }
                                val stepPx = cellPx + gridSpec.gapPx
                                val columns = gridSpec.columns.coerceAtLeast(1)
                                val count = tabWidgetIds[mineTabKeys.indexOf(selectedMineTab)].size
                                val screenH = windowSizePx.height.toFloat()
                                val safeTop = with(gridDensity) { 120.dp.toPx() }
                                val safeBottom = screenH - with(gridDensity) { 96.dp.toPx() }
                                if (screenH > 0f && safeBottom > safeTop) {
                                    // 0 行起向下找第一行完整落在可视区内的；最大行 = 末尾空位所在行
                                    //（它可见时退化为普通追加）。行首 = 最左上。
                                    var found: Pair<Int, Rect>? = null
                                    for (r in 0..count / columns) {
                                        val top = first.top + r * stepPx
                                        val bottom = top + cellPx
                                        if (top >= safeTop && bottom <= safeBottom) {
                                            found = (r * columns) to
                                                Rect(first.left, top, first.left + cellPx, bottom)
                                            break
                                        }
                                    }
                                    found
                                } else {
                                    null
                                }
                            }
                            // 这两条在 LazyColumn 的 item 里算出来，弹窗已经搬到 item 外面拿不到，
                            // 上抛成页面级状态给「添加到组件」的飞行终点 / 插入下标用。
                            SideEffect {
                                widgetNextSlotBounds = nextCustomSlotBounds
                                widgetInsertSlot = insertSlotInfo
                            }

                            // 四个 tab 共用这一个网格入口（2026-11-12 用户口径：不要自定义一份逻辑、
                            // 右边三页又一份逻辑）：同一份 id 表、同一张渲染表、同一个可编辑网格。
                            /** 2026-12-15：歌单条目的渲染（静态表里没有它们的 id，按名字动态生成）。 */
                            @Composable
                            fun PlaylistCardFor(name: String, songs: List<MusicItem>) {
                                MineHiddenWhileMorphing(
                                    morphTarget == MineWidgetMorphTarget.PLAYLIST && morphPlaylistName == name
                                ) {
                                    // 2026-12-15 歌单有自己的歌（音乐库「添加到」/ 歌曲详情「添加到歌单」写入）：
                                    // 卡片内容按歌单曲目渲染（无歌时与收藏空态同款），标题仍是歌单名。
                                    // 点击 → 打开歌单详情页（播放 / 管理歌单里的歌）。
                                    MineFavoritesWidgetCard(songs, qukuList, title = name) { bounds ->
                                        widgetTapWithBounds(bounds) { b ->
                                            onOpenPlaylistWidget(name, songs, b.left, b.top, b.width, b.height)
                                        }
                                    }
                                }
                            }
                            /** 取某 id 的卡片渲染：内置走静态表，歌单按名字走 [PlaylistCardFor]。 */
                            fun cardFor(id: String): (@Composable () -> Unit)? {
                                val base = mineWidgetBaseId(id)
                                // 2026-12-21 设置「YH的深夜FM」屏蔽时 FM 收藏小部件整条隐藏
                                // （网格里已添加的那张也不渲染；关掉屏蔽立刻回来）
                                if (base == "fm_favorites" && fmWidgetHidden) return null
                                widgetCards[base]?.let { return it }
                                val pl = minePlaylists.firstOrNull { it.id == base } ?: return null
                                return { PlaylistCardFor(pl.name, pl.songs) }
                            }
                            /** 歌单条目对应的目录条目（音频分类、「歌单」副标题，标题 = 歌单名）。 */
                            fun playlistEntryOf(id: String): MineWidgetEntry? {
                                val base = mineWidgetBaseId(id)
                                val pl = minePlaylists.firstOrNull { it.id == base } ?: return null
                                return minePlaylistWidgetEntries(listOf(pl)).firstOrNull()
                            }

                            @Composable
                            fun MineTabGrid(
                                tab: Int,
                                /** 只有当前画在屏幕上的那页能交互/上报落点；两侧预加载的页只读展示。 */
                                isCurrent: Boolean = true,
                            ) {
                                // cells 与 cellIds 必须严格一一对应：卡片资源缺失的 id 要同时从两边剔掉，
                                // 否则下标错位，删除补位时按 id 找 key 会跳格
                                // 实例 id 可能带 "#N" 后缀，查渲染表要还原成基础 id
                                val ids = tabWidgetIds[tab].filter { cardFor(it) != null }
                                val cells = ids.map { cardFor(it)!! }
                                // 空表 → 首个组件（2026-11-15 用户反馈「home 页没有小部件，添加的第一个
                                // 没有回弹」）：空表走下面 AddCell 分支，Grid 不在组合树里；第一个组件
                                // 进来 Grid 才首次组合，此时 count 已经是 1，lastCellCount 若照 count
                                // 初始化会误判成"没有新增"，涟漪 token 不递增、第一个就不弹。
                                // 记一下上一帧是否空表，把「从空到有」这个信号交给 Grid。
                                var tabWasEmpty by remember(tab) { mutableStateOf(cells.isEmpty()) }
                                val firstFromEmpty = tabWasEmpty && cells.isNotEmpty()
                                SideEffect {
                                    if (tabWasEmpty != cells.isEmpty()) tabWasEmpty = cells.isEmpty()
                                }
                                if (cells.isEmpty()) {
                                    // 空表：留一张虚线加号卡作为唯一添加入口
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = MineWidgetSidePadding),
                                    ) {
                                        // 落点必须报**卡片格子本身**（160dp），不能报外面这层
                                        // 铺满行宽的 Box：格子未填满时（第一次添加就是这个分支）
                                        // 飞行终点会变成整行中心、目标宽度 = 行宽，卡片一边飞一边
                                        // 被放大成整行宽，看着像「弹窗飞到屏幕上方」
                                        // （2026-11-12 用户反馈首次添加的动画异常）。
                                        Box(
                                            modifier = Modifier
                                                .size(gridSpec.cell)
                                                .onGloballyPositioned { c ->
                                                    // 三页常驻组合：两侧预加载页的坐标不能覆盖当前页的落点
                                                    if (isCurrent) {
                                                        val pos = c.positionInWindow()
                                                        widgetAddSlotBounds = Rect(
                                                            pos.x, pos.y,
                                                            pos.x + c.size.width, pos.y + c.size.height,
                                                        )
                                                    }
                                                },
                                        ) {
                                            MineWidgetAddCell(
                                                // 非自定义页只允许排序，不提供添加入口
                                                enabled = mineTabKeys[tab] == "custom",
                                                onClick = { onWidgetAddSheetChange(true) },
                                            )
                                        }
                                    }
                                } else {
                                    val orderKey = MineWidgetLayoutSync.orderKey(mineTabKeys[tab])
                                    MineAdaptiveWidgetGrid(
                                        availableWidth = gridAvailableWidth,
                                        persistKey = orderKey,
                                        readOrder = { count -> loadMineWidgetOrder(context, orderKey, count) },
                                        writeOrder = { order -> saveMineWidgetOrder(context, orderKey, order) },
                                        layoutRevision = widgetLayoutRevision,
                                        cells = cells,
                                        cellIds = ids,
                                        // 光晕状态写回页面内容层（本层只算光心/半径，见 MineDragGlowState）
                                        dragGlow = glowState,
                                        // 两侧预加载的页只读展示：不给编辑态红点、不响应长按起拖
                                        editing = widgetEditing && isCurrent,
                                        // 2026-11-12 用户口径：只有「自定义」这一栏能删小部件，
                                        // 音频 / 面基 / 打赏三页编辑态只用来长按拖动调整顺序。
                                        // 2026-12-15：音频分区（以及隐藏 tab 时的自定义页）允许
                                        // **删除歌单** —— 只删歌单，听歌记录 / 我的收藏等非歌单
                                        // 条目不给红点、也不接删除回调（见 canRemoveCell/onRemoveCell）。
                                        allowRemove = (mineTabKeys[tab] == "custom" ||
                                            mineTabKeys[tab] == "audio") && isCurrent,
                                        // 删除的两段式：这一页有积压的爆散时把 id 交给网格，
                                        // 网格炸完再回调把数据删掉（补位动画因此排在粒子之后）
                                        burstRemoveId = if (burstRemoveTab == tab) removingBurstId else null,
                                        // 卡片被点开（进子页面/一镜到底）时立即复位按压态
                                        pressResetKey = widgetTapTick,
                                        // 回弹完成信号：宿主的 widgetTap 要等它播完才展开
                                        pressGate = widgetPressGate,
                                        onBurstFinished = {
                                            val id = removingBurstId
                                            removingBurstId = null
                                            if (id != null) {
                                                setTabWidgets(
                                                    burstRemoveTab,
                                                    tabWidgetIds[burstRemoveTab] - id,
                                                )
                                                // 2026-12-15 歌单：音频分区（含隐藏 tab 时的自定义页）
                                                // 里对歌单的删除是「彻底删除歌单」（不同于主页的移除）：
                                                // 除了从网格清单去掉，还要把歌单本身从本地库删掉，
                                                // 音频分类的添加目录也会随之消失。
                                                val base = mineWidgetBaseId(id)
                                                if (burstDeletesPlaylistId == base) {
                                                    MinePlaylistStore.delete(context, base)
                                                    burstDeletesPlaylistId = null
                                                }
                                            }
                                        },
                                        onRemoveCell = { id ->
                                            // 不可删的小部件直接吞掉（红点本身也不显示，这里是双保险）。
                                            // 2026-12-15 音频页规则：只有歌单能删 —— 听歌记录 / 我的收藏
                                            // 等非歌单小部件即使网格层传进来也一律忽略。
                                            val base = mineWidgetBaseId(id)
                                            val isPlaylist = isMinePlaylistId(base)
                                            val playlistDelete = playlistRuleActive && isPlaylist
                                            val customRemove = mineTabKeys[tab] == "custom" &&
                                                !mineWidgetUndeletableIds.contains(base)
                                            if (isCurrent && (playlistDelete || customRemove)) {
                                                val entry = if (isPlaylist) {
                                                    playlistEntryOf(id)
                                                } else {
                                                    mineWidgetCatalog.firstOrNull { it.id == base }
                                                }
                                                if (entry != null) {
                                                    pendingRemoveTab = tab
                                                    pendingRemoveInstanceId = id
                                                    pendingRemoveWidget = entry
                                                    pendingRemoveIsPlaylistDelete = playlistDelete
                                                }
                                            }
                                        },
                                        // 2026-12-15 红点显隐：
                                        // · 音频分区只有歌单能删（听歌记录 / 我的收藏不给红点）；
                                        // · 自定义页沿用原口径：除 quiz 外全都能移除；
                                        // · 隐藏 tab 时自定义页叠加歌单规则：歌单同样可删。
                                        canRemoveCell = { id ->
                                            val base = mineWidgetBaseId(id)
                                            val isPlaylist = isMinePlaylistId(base)
                                            val playlistDelete = playlistRuleActive && isPlaylist
                                            val customRemove = mineTabKeys[tab] == "custom" &&
                                                !mineWidgetUndeletableIds.contains(base)
                                            playlistDelete || customRemove
                                        },
                                        onFirstCellBounds = {
                                            if (isCurrent) firstCustomCellBounds = it
                                        },
                                        // 2026-12-05「添加到可视区最左上」：cellIds 新增一个 cell 时，
                                        // 网格把它放到这个视觉槽位（= 插入下标），不再末尾追加。
                                        // 平板「点击添加没反应」同根：旧逻辑新卡永远落在页尾 /
                                        // 屏幕外，现在落进可视区。
                                        insertAtSlotHint = widgetInsertSlot?.first,
                                        // 等飞行卡落地的新卡先当透明占位：旧卡整排让位时
                                        // 落点这块是空的，落地那一帧才显形（见 pendingRevealId）
                                        pendingRevealId = pendingRevealId,
                                        onGridBounds = {
                                            // 三页常驻组合：只接受当前页的矩形，预加载页的忽略
                                            //（不能置 null，见 customGridBoundsTab 的注释）
                                            if (isCurrent) {
                                                customGridBounds = it
                                                customGridBoundsTab = tab
                                            }
                                        },
                                        // 长按起拖的同时进入编辑态，四页一致（预加载页不接管手势）
                                        onLongDragStart = if (isCurrent) {
                                            { if (!widgetEditing) onWidgetEditingChange(true) }
                                        } else {
                                            null
                                        },
                                        // 空表 → 首个组件：Grid 首次组合时 count 已是 1，
                                        // 让它按 0 起算 lastCellCount，好触发第一次落地涟漪
                                        firstCellIsNew = firstFromEmpty,
                                    )
                                }
                            }
                            val removingWidget = pendingRemoveWidget
                            MineWidgetRemoveDialog(
                                show = removingWidget != null,
                                widgetTitle = removingWidget?.title.orEmpty(),
                                // 歌单规则下的删除 → 「删除歌单」文案（不可恢复）；
                                // 主页（自定义页）对歌单的移除仍是「移除小部件」
                                deletePlaylist = pendingRemoveIsPlaylistDelete,
                                onDismissRequest = {
                                    pendingRemoveWidget = null
                                    pendingRemoveInstanceId = null
                                    pendingRemoveIsPlaylistDelete = false
                                },
                                onConfirm = {
                                    // 用实例 id：重复添加时只删被点减号的那一份
                                    val id = pendingRemoveInstanceId
                                    val isPlaylistDelete = pendingRemoveIsPlaylistDelete
                                    pendingRemoveWidget = null
                                    pendingRemoveInstanceId = null
                                    pendingRemoveIsPlaylistDelete = false
                                    if (id != null) {
                                        // 音效按下确认就响（2026-11-13 用户口径：不要等爆炸特效）。
                                        // 粒子要等取样颜色那一帧才炸，放一起会明显慢半拍。
                                        WidgetRemoveSound.play(context)
                                        // 再交给网格爆散，散尽后由 onBurstFinished 真正删除并补位
                                        burstRemoveTab = pendingRemoveTab
                                        burstDeletesPlaylistId =
                                            if (isPlaylistDelete) mineWidgetBaseId(id) else null
                                        removingBurstId = id
                                    }
                                },
                            )
                            // ── 桌面式整页平移（2026-11-13 用户口径）─────────────────────────
                            // 「你这加入太多多余的动画了，要像手机桌面一样的屏幕平移滑动，
                            // 一整个分类一起滑，不是单个小部件。而且提前加载好两侧切换过来
                            // 会被看到的小组件，而不是切换的过程才加载」：
                            // 当前页 + 左右各一页**常驻组合**（MineTabGrid 三次调用，卡片、
                            // 测量与数据在切换之前就已就绪），切页时只把整块 Layout 按页宽平移；
                            // 没有逐卡错峰、没有淡入淡出、没有缩放、没有 Y 位移。
                            val selectedIndex = visibleMineTabs.indexOf(selectedMineTab).coerceAtLeast(0)
                            // measure 阶段要读「当前选中的是第几页」：Layout 的 measure lambda 不是
                            // composable，不能直接读 selectedMineTab，用 State 间接拿最新值。
                            val selectedPagerIndexState = rememberUpdatedState(selectedIndex)
                            // 静止时预加载当前页 ±1；跨多个标签切换时把起点到终点之间所有页都
                            // 一起组合，滑动经过的每一页都是现成的（窗口只在动画期间扩大）。
                            val fromIndex = mineTabPagerFromIndex
                            val pagerIndices = if (fromIndex >= 0) {
                                (minOf(fromIndex, selectedIndex) - 1)..
                                    (maxOf(fromIndex, selectedIndex) + 1)
                            } else {
                                (selectedIndex - 1)..(selectedIndex + 1)
                            }
                                .filter { it in visibleMineTabs.indices }
                                .ifEmpty { listOf(selectedIndex) }
                            // 2026-11-30 用户「大屏横屏时左侧栏的区域是透明的，所以做向左向右
                            // 切换分区时，不显示在可操控区域的小部件要做淡出处理」：
                            // 侧栏盖住的那一条虽然还在可视区内，但**不可操控**（点击落到侧栏上），
                            // 所以淡出按「可操控区」而不是「整个可视区」来算。
                            // 组合期读一次（measure lambda 里读 CompositionLocal 不合法），用 State 传进去。
                            val railOcclusionState = rememberUpdatedState(
                                com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                            )
                            Layout(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // 滑动中吃掉触摸：滑到一半时不该点到旁边那页的小部件
                                    .pointerInput(mineTabPagerAnimating) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                if (mineTabPagerAnimating) {
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }
                                    },
                                content = {
                                    pagerIndices.forEach { pageIndex ->
                                        key(visibleMineTabs[pageIndex]) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                            ) {
                                                // 自定义页：2026-11-13 顶部那张「使用常识测试」
                                                // banner 已移除，改成网格里的 quiz 小部件（固定
                                                // 第二位，不可删，答完自动爆散）。
                                                MineTabGrid(
                                                    tab = mineTabKeys
                                                        .indexOf(visibleMineTabs[pageIndex])
                                                        .coerceAtLeast(0),
                                                    isCurrent = pageIndex == selectedIndex,
                                                )
                                            }
                                        }
                                    }
                                },
                            ) { measurables, constraints ->
                                val pageWidth = constraints.maxWidth
                                val placeables = measurables.map {
                                    it.measure(
                                        constraints.copy(minWidth = pageWidth, maxWidth = pageWidth),
                                    )
                                }
                                // 2026-11-28 用户「自定义页的顶上去的高度还是不对 / 留白太小，顶得不够」：
                                // 底距**只给自定义页**，量加大到 200dp。
                                // 滚到底时网格底部的抬高量 = (pager 高度 - 本页网格高度) + contentPadding。
                                // 所以：
                                //  · 取「自身高度 + 200dp」→ 抬高量恒为 200dp，与其它页内容无关（确定）；
                                //  · 取「三页最大值 + 200dp」→ 抬高量 = 200dp + (最高页 - 本页)，会随音频页
                                //    内容变长而浮动，这正是上一版「高度还是不对」的原因。
                                // 但只取自身高度可能比原来的 pager 高度还小（本页明显比别人短时），
                                // 可滚范围反而收缩、滚不动 —— 取两者最大值，既保证抬高量 ≥ 200dp，
                                // 又保证可滚范围不小于改动前。其它 tab 仍走原来的三页取最大值。
                                val selectedIdx = selectedPagerIndexState.value
                                val selectedPlaceableIdx = pagerIndices.indexOf(selectedIdx)
                                val isCustomTab = visibleMineTabs.getOrNull(selectedIdx) == "custom"
                                val maxPagerHeight = placeables.maxOfOrNull { it.height } ?: 0
                                val pagerHeightFinal = if (isCustomTab) {
                                    val own = placeables.getOrNull(selectedPlaceableIdx)?.height ?: 0
                                    maxOf(
                                        maxPagerHeight,
                                        own + with(density) { 200.dp.toPx() }.roundToInt(),
                                    )
                                } else {
                                    maxPagerHeight
                                }
                                layout(pageWidth, pagerHeightFinal) {
                                    // 在**摆放阶段**读位移：值变化只重新 place，不重组、也不重测
                                    // 已经加载好的三页；命中测试跟着真实布局位置走，不会点错页。
                                    val slidePx = (mineTabPageSlide.value * pageWidth).roundToInt()
                                    // 2026-11-30 用户「切换分类时会把其它的分类左右推，但因为大屏横屏时
                                    // 左侧栏的区域是透明的，所以做向左向右切换分区时，
                                    // 不显示在可操控区域的小部件要做淡出处理，而且速度要快，
                                    // 不要到了外面才淡出，运动时就要」：
                                    //
                                    // 根因：相邻页在屏幕外（或压在透明左栏下）时仍然**完全不透明**地摆着，
                                    // 大屏横屏下左栏是透明玻璃，能直接看见它们，像"推着一起走"。
                                    // 做法：按每页相对可视区的位置，在摆放阶段用 layerBlock 给 alpha ——
                                    // 一旦开始离开可视区就快速淡出（淡出距离取 min(页宽, 侧栏宽) 的一部分），
                                    // 这样"运动时"就已经淡掉了，而不是等它跑到屏幕外才消失。
                                    //
                                    // ⚠️ 用 placeWithLayer 的 alpha 而不是 Modifier.alpha：
                                    // 这里是 Layout 阶段，改 Composition 的 alpha 会触发重组；
                                    // layerBlock 只在绘制阶段生效，正好符合"值变只重新 place"的既有约定。
                                    val fadeSpan = (pageWidth * WIDGET_PAGE_FADE_SPAN_RATIO)
                                        .coerceAtLeast(1f)
                                    // 左侧被侧栏盖住的宽度：那一段不算「可操控区」。
                                    val occludedLeftPx: Float = with(density) {
                                        railOcclusionState.value.toPx()
                                    }.coerceAtLeast(0f)
                                    val pageWidthF = pageWidth.toFloat()
                                    placeables.forEachIndexed { i, p ->
                                        val x: Float = (pagerIndices[i] * pageWidth - slidePx).toFloat()
                                        // 该页在**可操控区**（扣掉侧栏遮挡后）露出的宽度。
                                        val visible: Float = (
                                            minOf(x + pageWidthF, pageWidthF) -
                                                maxOf(x, occludedLeftPx)
                                            ).coerceAtLeast(0f)
                                        // 露出的宽度不到 fadeSpan 时按比例淡出：
                                        // 露出 0 → 全透明；露出 ≥25% 页宽 → 完全不透明。
                                        // 相邻页在切换刚开始时只会露一点点，于是「一动就淡掉」。
                                        val alpha: Float = (visible / fadeSpan).coerceIn(0f, 1f)
                                        p.placeWithLayer(x.toInt(), 0) {
                                            this.alpha = alpha
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        } // end 顶栏玻璃采样盒（头图 + 列表）

        // ── 弹窗：必须放在 LazyColumn 之外 ─────────────────────────────────
        // 2026-11-24 用户反馈「完全没变化，你一直没修对地方。页面的滑动还是能被触发」：
        // 这两个弹窗原先写在 LazyColumn 的 item(key = "mine_pills") 内部，
        // 于是它们和页面列表共处同一个滚动容器 —— 手指在弹窗上滚动时，
        // 剩余滚动量会传导给外层 LazyColumn，页面跟着上滑；
        // 而弹窗本身又是列表项，被页面滚动带着一起位移（看起来像弹窗被拉上去）。
        // 在弹窗内容层做的任何 nestedScroll 拦截都无效，因为它们本来就在同一个滚动链里。
        // 正确做法：移出列表，作为 LazyColumn 的兄弟节点浮在页面上。
        // 添加 / 移除弹窗放在 when 之外：四个 tab 点「+」或减号走的是同一套
        //
        // 2026-11-24 用户反馈「层级应比添加和完成按钮高才对」：
        // MGAide 没用 NexioUI 的 Scaffold，所以 DialogLayout 走的是「就地绘制」分支
        // （DialogLayout.kt:32-44），只给一个 zIndex(1f)；而编辑态顶栏的
        // 「+ / 完成」胶囊层是 zIndex(30f)（见本文件 4399 行附近）。
        // 1 < 30 —— 所以弹窗被那两个按钮压住了。
        // 这里把弹窗整体抬到 40f，盖住按钮层。
        // 2026-11-24 用户反馈「那个小部件弹窗还是漏出了添加按钮和完成按钮的位置出来没有盖上去」：
        // 真正的根因不是 zIndex 不够，而是这个包壳**没有指定尺寸** ——
        // Box(zIndex(40f)) 会被内容撑成「内容大小」，弹窗里面的 fillMaxSize
        // 于是只能铺满那个被内容撑出来的小盒子，顶到状态栏下方就停住了，
        // 顶栏那排「+ / 完成」自然露在外面。
        // 这里补上 fillMaxSize，弹窗才真正覆盖整屏、把按钮压在下面（不再靠隐藏按钮）。
        //
        // 2026-11-30 用户「那个"小组件"弹窗的层级要比左侧栏高，现在被左侧栏覆盖了」：
        // zIndex 只在**同一个父容器内**比较大小。这个 Box 在页面（NavDisplay 子树）内部，
        // 而左侧栏在 NavGraph 里是 NavDisplay 的**兄弟节点且绘制在其上** ——
        // 页面内部再大的 zIndex 也压不过它。
        // 走项目现成的根级浮层通道 [RootOverlay]（宿主挂在 NavGraph 最顶层），
        // 才能真正盖住左侧栏。
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            Box(modifier = Modifier.fillMaxSize().zIndex(40f)) {
            MineWidgetAddSheet(
            // 只有「自定义」页能添加；其它三页编辑态只用来排序
            show = widgetAddSheetShowing && selectedMineTab == "custom",
            onDismiss = { onWidgetAddSheetChange(false) },
            // 半漏状态继续下推拉杆 / 系统返回：关弹窗并一起退出编辑态
            onExit = {
                onWidgetAddSheetChange(false)
                onWidgetEditingChange(false)
            },
            // 卡片落点：可视区最左上的插入槽（2026-12-05 口径，见 widgetInsertSlot）；
            // 没有任何整行可见时退回「末尾下一格」，空表退回虚线加号格。
            //
            // 2026-12-07「先让位、再下落」：让位后 `widgetInsertSlot` 会按新的列表长度重算，
            // 落点格子会挪位。让位那一刻锁定的 `pendingRevealBounds` 优先 —— 飞行终点必须是
            // 卡片最终要落进去的那一格（也就是刚空出来的那格）。
            addSlotBounds = {
                pendingRevealBounds
                    ?: widgetInsertSlot?.second
                    ?: widgetNextSlotBounds
                    ?: widgetAddSlotBounds
            },
            // 提前算好的网格尺寸：弹窗目录、预览卡、飞行层与页面卡片同尺寸。
            // 同样因为移出 item，改用屏幕宽度重算一份（与 item 内口径一致）。
            widgetCell = outerGridSpec.cell,
            widgetColumns = outerGridSpec.columns,
            // 2026-12-15 动态目录：音频分类下追加用户歌单（隐藏 tab 时为空清单，
            // 用户口径「隐藏 tab 时小部件连底弹窗分类里不显示歌单小部件」）。
            // 2026-12-16：已添加到首页的歌单不再出现在弹窗里（只允许添加一次，移除后重新出现）。
            extraCatalog = playlistEntriesForAddSheet,
            // 飞行落位后才真正插入，加到「当前所在」的 tab。
            // 自定义页允许重复添加同款：每份都拿一个唯一实例 id，
            // 网格 key / 删除 / 顺序迁移才不会把两份认成同一个。
            onWidgetAdded = { entry ->
                val tab = mineTabKeys.indexOf(selectedMineTab).coerceAtLeast(0)
                if (mineTabKeys[tab] == "custom") {
                    // 2026-12-16 歌单在首页只允许添加一次：弹窗目录已经过滤掉已添加的歌单，
                    // 这里再按基础 id 兜底拦截（防止既有点击时序里重复插入同一歌单的第二份实例）。
                    val duplicatePlaylist = isMinePlaylistId(entry.id) &&
                        tabWidgetIds[tab].any { mineWidgetBaseId(it) == entry.id }
                    if (!duplicatePlaylist) {
                        // 2026-12-05 用户「添加到可视区最左上」：插入到可视区第一行的行首
                        //（该行及以下整体后移一行），不再固定追加到页尾。
                        // 没有任何整行可见（widgetInsertSlot == null）时退回追加。
                        //
                        // 2026-12-07 用户「小部件下落之前就应该让好位置给新小部件，而非一起进行」：
                        // 插入与显形拆成两步 —— 这里只**让位**（数据进去、旧卡整排后移、新卡
                        // 以透明占位站在落点上），飞行卡落到那一格时由 `onWidgetRevealed` 显形。
                        widgetInsertedTick++
                        val nextIds = insertMineWidgetInstance(
                            tabWidgetIds[tab],
                            entry.id,
                            widgetInsertSlot?.first,
                        )
                        // 让位前把落点锁下来：让位后列表变长、insertSlot 会重算成别的位置
                        pendingRevealBounds = widgetInsertSlot?.second
                        pendingRevealId = nextIds.firstOrNull { it !in tabWidgetIds[tab] }
                        setTabWidgets(tab, nextIds)
                    }
                }
                // 2026-11-29 用户「首次使用说明小组件，如果是用户新添加进来的，文案也要恢复到最新，
                // 不要直接显示『即可进入编辑状态，可以把我删掉』，触发它这个新加的这一个已经被长按过了」：
                //
                // 那个文案由 `mineGuideStep`（持久化在 prefs）驱动，只要用户历史上进过一次编辑态
                // 就永久是 1。新加进来的这张卡是一张全新的卡，它自己没被长按过，所以插入时把
                // 步骤重置回 0（「长按小组件」），并把新值落盘 —— 否则下次重组又读回 1。
                if (mineWidgetBaseId(entry.id) == "guide") {
                    mineGuideStep = 0
                    saveMineGuideStep(context, 0)
                }
                // 2026-12-12 用户「那个新增的标签栏说明小部件直接一次性显示完整文案」：
                // 这张卡不再有步骤，上面的 tab_guide 重置逻辑一并去掉。
            },
            // 飞行卡落到那一格：撤掉透明占位，新卡当场显形
            onWidgetRevealed = {
                pendingRevealId = null
                pendingRevealBounds = null
            },
            todayListenHours = todayListenHours,
            todayHourMinutes = todayHourMinutes,
            favoritesList = favoritesList,
            // FM 收藏小部件预览数据；屏蔽 FM 时目录同步剔除（与网格渲染表同一开关）
            fmFavoritesList = fmFavoritesList,
            excludeBaseIds = if (fmWidgetHidden) setOf("fm_favorites") else emptySet(),
            qukuList = qukuList,
            exchangedCards = exchangedCards,
            mgProfile = mgProfile,
            cardStyle = cardStyle,
            webCardId = webCardId,
            residence = residence,
            message = message,
            donationTotalText = donationTotalText,
            bindName = bindName,
            bindRank = bindRank,
            bindAmount = bindAmount,
        )
        }

        // ── 2026-12-15 歌单飞行层 ──────────────────────────────────────────
        // 新建歌单确认后，弹窗收起，歌单小组件从屏幕底部飞到网格落点（与连底弹窗
        // 添加同一条落点状态：widgetInsertSlot / pendingRevealBounds）。飞行层画在
        // 整屏层（zIndex 30f，压在底栏/迷你播放器/顶栏之上），落地那一帧由真实
        // 卡片接手显形（pendingRevealId 在协程里与落地同一时序撤掉）。
        val flyEntry = playlistFlyEntry
        if (flyEntry != null) {
            val density = LocalDensity.current
            val cellPx = with(density) { outerGridSpec.cell.toPx() }
            val screenSize = LocalWindowInfo.current.containerSize
            val target = playlistFlyTargetBounds
            val targetCx: Float
            val targetCy: Float
            val targetW: Float
            if (target != null) {
                targetCx = target.center.x
                targetCy = target.center.y
                targetW = target.width
            } else {
                // 兜底（落点尚未上报）：页面上方 180dp 附近居中，与连底弹窗兜底一致
                targetCx = screenSize.width / 2f
                targetCy = with(density) { 180.dp.toPx() }
                targetW = cellPx
            }
            // 起点 = 屏幕底部（卡片整体从屏幕下方飞入），落到目标格子的中心
            val startCx = targetCx
            val startCy = screenSize.height.toFloat() + cellPx / 2f
            val flyProgressState = playlistFlyProgress.asState()
            // 飞行层是整屏 Box，直接按进度做布局偏移/缩放（不每帧重组）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(30f),
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val p = flyProgressState.value
                            val cx = startCx + (targetCx - startCx) * p
                            val cy = startCy + (targetCy - startCy) * p
                            val curW = cellPx + (targetW - cellPx) * p
                            val s = if (cellPx > 0f) curW / cellPx else 1f
                            translationX = cx - cellPx / 2f
                            translationY = cy - cellPx / 2f
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            alpha = 1f
                        }
                        .size(outerGridSpec.cell),
                ) {
                    MineFavoritesWidgetCard(
                        favoritesList = favoritesList,
                        qukuList = qukuList,
                        title = flyEntry.title,
                    )
                }
            }
        }

        // 创建歌单弹窗（根级浮层，压住左侧栏/底栏）。
        // 与 NewPlaylistSheet 自带的 TemplateActionSheet 同层：RootOverlay 内部提供
        // 顶层根 Box 作为模板弹窗的宿主；NewPlaylistSheet 的「确认」通过
        // LocalTemplateActionSheetDismiss 收起后再回调 onCreate。
        if (newPlaylistSheetShowing) {
            RootOverlay {
                Box(modifier = Modifier.fillMaxSize()) {
                    NewPlaylistSheet(
                        existingNames = MinePlaylistStore.existingNamesForSheet(context),
                        onDismissRequest = { newPlaylistSheetShowing = false },
                        onCreate = { name ->
                            newPlaylistSheetShowing = false
                            // 落库与飞行都在这里做（createPlaylistAndFlyIntoGrid 内部自己 create），
                            // 不要在外面再 create 一遍：那样第二次会被重名校验拒掉、歌单反而飞不起来。
                            createPlaylistAndFlyIntoGrid(name)
                        },
                    )
                }
            }
        }

        // 长按标签 → 排序 / 显隐弹窗（打底照播放列表弹窗那一套）
        //
        // 2026-11-25 用户反馈「标签排序弹窗有一些问题的，比如滑不动、没有初始顶距、内容显示不完整、
        // 显示层级错误在mini播放器和底栏之下诸多问题，都要修复」：
        //  · 层级：弹窗原本直接写在页面组合里，而 NavGraph 的底栏与 mini 播放器是页面的**后方兄弟**，
        //    所以弹窗被压在它们下面。现在整块经 RootOverlay 上浮到根级浮层宿主
        //    —— 那个宿主是根 Box 的最后一个子节点，画在底栏与 mini 播放器之上。
        //  · 顶距 / 裁切 / 滑不动：见 MineTabOrderSheet 内部的 padding 与 contentPadding 修正。
        RootOverlay {
            MineTabOrderSheet(
                show = mineTabSheetShowing,
                order = mineTabOrder,
                hiddenKeys = mineTabHidden,
                labelOf = { key -> mineTabLabels[key] ?: key },
                onDismiss = { mineTabSheetShowing = false },
                onMove = { from, to ->
                    if (from in mineTabOrder.indices && to in mineTabOrder.indices && from != to) {
                        mineTabOrder = mineTabOrder.toMutableList().also { list ->
                            val item = list.removeAt(from)
                            list.add(to, item)
                        }
                        saveMineTabOrder(context, mineTabOrder)
                    }
                },
                onToggleVisible = { key ->
                    val visibleCount = mineTabOrder.count { it !in mineTabHidden }
                    if (key in mineTabHidden) {
                        mineTabHidden = mineTabHidden - key
                        saveMineTabHidden(context, mineTabHidden)
                    } else if (visibleCount > 1) {
                        mineTabHidden = mineTabHidden + key
                        saveMineTabHidden(context, mineTabHidden)
                    }
                },
            )
        }
            }
        }

        // 拖动光晕浮层（2026-11-14 用户口径「优化小部件拖动帧率」+「卡片本身的表层不要有
        // 光显示的效果，只是它周围的控件亮就行了」）：
        // 以前光直接画在 LazyColumn 的 drawWithContent 里 —— 光心每帧变化会让**整页内容**
        // （全部小部件）每帧重绘 + 重新录一遍遮罩，卡内容越复杂越掉帧（用户反馈「只有小镇
        // 系列稍微顺滑，其它都一顿顿」）。现在拆成独立浮层：只有这一层跟随光心重绘，
        // 内容层完全不参与；绘制时再把被拖卡自己的矩形从光里抠掉，卡面一点光都不上。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { glowOverlayWindow = it.positionInWindow() }
                .drawWithContent {
                    drawContent()
                    val glowAlpha = glowState.alpha.value
                    val radius = glowState.radiusPx
                    if (glowAlpha <= 0.001f || radius <= 0f) return@drawWithContent
                    // 遮罩快照用的是内容层坐标：浮层与内容层通常重合，越位回弹时补上差值
                    val maskShift = glowOverlayWindow - glowLayerWindow
                    val center = glowState.centerWindow - glowLayerWindow
                    val cardRect = glowState.cardRectWindow.translate(-glowLayerWindow)
                    val bounds = Rect(
                        center.x - radius,
                        center.y - radius,
                        center.x + radius,
                        center.y + radius,
                    )
                    drawIntoCanvas { canvas ->
                        canvas.save()
                        canvas.translate(maskShift.x, maskShift.y)
                        // 外层以 Plus 提亮，内层用 DstIn 把光乘上内容 alpha：
                        // 光只出现在已绘制的内容像素上，卡与卡之间的空隙一点不上
                        canvas.saveLayer(bounds, glowPlusPaint)
                        val clipCard = cardRect.width > 0f && cardRect.height > 0f
                        if (clipCard) {
                            glowCardPath.reset()
                            glowCardPath.addRoundRect(
                                RoundRect(cardRect, CornerRadius(22.dp.toPx())),
                            )
                            canvas.save()
                            canvas.clipPath(glowCardPath, ClipOp.Difference)
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to Color.White.copy(alpha = 0.34f * glowAlpha),
                                0.5f to Color.White.copy(alpha = 0.16f * glowAlpha),
                                1f to Color.Transparent,
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                            center = center,
                        )
                        if (clipCard) canvas.restore()
                        canvas.saveLayer(bounds, glowMaskPaint)
                        drawLayer(glowLayer)
                        canvas.restore()
                        canvas.restore()
                        canvas.restore()
                    }
                },
        )

        // 2026-11-21 用户口径「我的页也做工具页那种顶栏模糊效果」：
        // 换成 miuix 0.9.5 的 GlassTopAppBar（与首页工具页同一套）。
        //
        // 本页与工具页的差异：没有标题（大标题就是下面那组小部件），所以 expandable = false
        // 保持紧凑条、title 传空 —— 空标题在 TitlePadding 下不占视觉空间，只留滚动时浮出的
        // band 渐变 + 玻璃按钮。原来那颗自绘「40dp 圆 + surfaceContainer 0.6 底」的设置钮
        // 由 GlassIconButton 取代（玻璃胶囊 + bloom 描边 + 投影），与工具页按钮同材质。
        //
        // 2026-12-15：音频分区（含隐藏 tab 后的自定义页）在左侧 navigationIcon 槽位
        // 多一颗「创建歌单」按钮 —— 与右侧设置钮同一颗 GlassIconButton，玻璃胶囊的
        // backdrop / 边距由顶栏上下文提供。本页 title / largeTitle 都是空串，加左槽
        // 不影响任何可见文字居中；居中头像浮层在槽位之外、按整屏中轴算，也不受影响。
        // 编辑态淡出，把位置让给飞进来的 + / 完成 胶囊。
        GlassTopAppBar(
            title = "",
            // 内容滚动判定（齐 miuix glass 指南 5.4）：点卡片跳顶这类程序化滚动
            // 不经 NestedScrollConnection，不传这个模糊带追不上。
            isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                listState, topBarScrollBehavior,
            ),
            largeTitle = "",
            expandable = false,
            // 2026-12-11 大屏标题口径（同子页模板）：本页折叠态标题就是下面那颗居中小头像，
            // 侧栏折叠成药丸后由它淡出。title/largeTitle 都是空串，这里传 alpha 只是
            // 保持与工具页 / 动态页同一份契约，空标题本身没有可见像素。
            titleAlpha = mineRailTitleAlpha,
            // 关闭高级材质时置空，让顶栏回落到实色带
            backdrop = topBarBackdrop.takeIf { LocalAdvancedMaterialEnabled.current },
            scrollBehavior = topBarScrollBehavior,
            progressiveBlur = LocalAdvancedMaterialEnabled.current,
            bandBrush = com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush(),
            bandOverhang = GlassTopAppBarDefaults.BandOverhang,
            defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏顶栏右移）
            navigationIcon = {
                if (playlistRuleActive) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !widgetEditing,
                        enter = fadeIn(animationSpec = tween(durationMillis = 220)),
                        exit = fadeOut(animationSpec = tween(durationMillis = 220)),
                    ) {
                        GlassIconButton(onClick = { newPlaylistSheetShowing = true }) {
                            Icon(
                                imageVector = MgaideIcons.Add,
                                contentDescription = tr("创建歌单", ja = "プレイリストを作成", en = "Create playlist", hk = "建立歌單"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            },
            actions = {
                if (showTopRightSettings) {
                    // 编辑态：设置钮原地淡入淡出（不跟着飞），位置让给飞进来的「完成」胶囊
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !widgetEditing,
                        enter = fadeIn(animationSpec = tween(durationMillis = 220)),
                        exit = fadeOut(animationSpec = tween(durationMillis = 220)),
                    ) {
                        // 玻璃胶囊由 GlassTopAppBar 经 LocalGlassTopAppBarContext 提供，
                        // 这里不要自己画底色，否则会盖住材质、和工具页对不上。
                        //
                        // 2026-12-02 用户「我的页设置按钮，我不确定大小是否符合 miuix 标准，你看看」：
                        // 不符合 —— 原来用 `MgaideIcons.Settings`（24dp 网格）画在 24dp，
                        // 而玻璃图标集按 28dp 绘制、顶栏返回钮也是 28dp，这里偏小一档。
                        // 换成玻璃图标集 `MgaideIcons.SettingsOutline` + 28dp，
                        // 与工具页顶栏设置钮、子页返回钮完全同一规格。
                        GlassIconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = MgaideIcons.SettingsOutline,
                                contentDescription = tr("设置", ja = "設定", en = "Settings", hk = "設定"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        )

        // 顶栏居中头像浮层（2026-11-21 用户反馈「出现了但是没有居中，显示在顶栏的左侧」）。
        //
        // 一开始放在 GlassTopAppBar 的 navigationIcon 槽位 —— 那是**左侧导航位**，天生靠左。
        // 改放 title 槽位也不行：miuix 的 TopAppBarLayout 会把标题组夹在「左侧导航宽 ~ 右侧
        // 操作宽」之间居中，本页左边空、右边有个设置钮，算出来的中心仍会偏左半个按钮。
        // 所以干脆不进任何槽位：顶栏外面盖一层独立的居中浮层，位置只跟屏幕中心有关。
        //
        // 纵向对齐顶栏的折叠高度中心（CollapsedHeight 52dp / 2 = 26dp），与设置钮同一水平线。
        // 淡入时序、景深模糊与之前一致（见 topBarAvatarVisible 注释）。
        run {
            // 2026-12-11：乘上侧栏联动系数 —— 侧栏折叠成药丸（progress→0）时这颗
            // 「折叠标题」跟着淡化消失，点回侧栏时随滚动态一起淡回来。
            val aa = topBarAvatarAlpha.value * mineRailTitleAlpha()
            val radiusDp = 8.dp.value * (1f - aa)
            // 2026-12-01 用户「大屏横屏时我的页折叠后的顶部小头像没做左侧栏避让」：
            // 这颗头像用 `Alignment.TopCenter` 挂在整屏根 Box 上，居中基准是**整屏中轴**；
            // 而页面内容与顶栏标题的基准是「侧栏右边那块」的中轴 —— 侧栏在左占 railInset，
            // 内容区中轴 = (railInset + 屏宽)/2，比整屏中轴**偏右** railInset/2。
            // 8.6.564 首版把符号写反（左移），头像反而更偏左（真机截图证实）；
            // 改为**右移** railInset/2，与音频页刷新指示器、mini 播放器同一口径。
            val avatarRailInset =
                com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarTopDp + 10.dp) // (52 - 32) / 2 = 10dp，纵向居中
                    // 右移半个侧栏宽：整屏中轴 + railInset/2 = 内容区中轴
                    .offset { IntOffset((avatarRailInset / 2).roundToPx(), 0) }
                    .zIndex(3f) // 高于顶栏（顶栏在 2f 层级由父布局决定，这里给足）
                    .size(32.dp)
                    .graphicsLayer {
                        alpha = aa
                        translationY = topBarAvatarOffsetY.value.dp.toPx()
                        if (radiusDp > 0.1f) {
                            val r = radiusDp.dp.toPx()
                            renderEffect = BlurEffect(r, r, TileMode.Decal)
                        }
                    }
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                val avatarUrl = mgProfile?.avatarUrl?.trim().orEmpty()
                if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(rememberAvatarFileModel(context, avatarUrl))
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(topBarAvatarTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // 编辑态顶栏飞行层（整屏 + 中心 pivot，照抄播放界面编辑页左上角返回胶囊的飞入路径）：
        // 缩放 1.5 时两颗胶囊在屏幕左上/右上外侧，收到 1 就是顶栏上的位置。
        // 画在根 Box 最后一层，不受顶栏 slot 布局限制。
        if (widgetEditing || mineTbExiting) {
            // 2026-11-30 用户「大屏横屏时我的页长按进入编辑状态时的添加小组件按钮
            // 没做左侧栏避让，优化一下」：
            // 大屏横屏左栏是独立绘制在页面之上的（NavGraph 里是 NavDisplay 的兄弟节点），
            // 所以左上角那颗「+」必须让开它的宽度，否则会被压在栏底下点不到。
            // 这里与页面内容的让位口径一致，直接读同一个 CompositionLocal。
            val railInset = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(30f)
                    .graphicsLayer {
                        scaleX = mineTbScale
                        scaleY = mineTbScale
                        alpha = mineTbAlpha
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarTopDp)
                        // 高度对齐 GlassTopAppBar 的折叠高度（TopAppBarDefaults.CollapsedHeight = 52dp），
                        // 否则飞进来的胶囊会比顶栏里的设置钮低 4dp，落定那一帧看得出错位。
                        .height(52.dp)
                        // start 加侧栏避让量；end 不变（右侧没有栏）
                        .padding(start = railInset + 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MineAddCapsule(
                        // 2026-11-12 用户口径：除「自定义」外，其它页编辑态只能排序，
                        // 左上角「+」置灰禁用（不弹添加弹窗、不吞点击反馈）
                        enabled = selectedMineTab == "custom",
                        onClick = { onWidgetAddSheetChange(true) },
                    )
                    MineDoneCapsule(onClick = { onWidgetEditingChange(false) })
                }
            }
        }
    }
}

private fun formatDonationTotal(resp: DonationResponse): String {
    val total = resp.donations.values
        .asSequence()
        .flatMap { it.values.asSequence() }
        .flatMap { it.asSequence() }
        .filter { it.isMoneyType() }
        .sumOf { it.getAmountAsDouble() }
    return String.format(Locale.US, "%.2f ", total) + tr("元", ja = "元", en = "CNY", hk = "元")
}
@Composable
private fun MineHeaderIconButton(
    icon: ImageVector,
    background: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}


@Composable
private fun MineQuickActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        cornerRadius = 18.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MineInfoRow(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    showChevron: Boolean = true,
    isError: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            // 水平内边距对齐「设置-音频」口径（16dp，原来是 18dp，与同页其它列表行不齐）
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            modifier = Modifier.widthIn(min = 44.dp)
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            color = if (isError) Color.Red else MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showChevron) {
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditLocationSheet(
    currentLocation: String,
    currentLatitude: String,
    currentLongitude: String,
    originalLocation: String,
    originalLatitude: Double?,
    originalLongitude: Double?,
    onDismissRequest: () -> Unit,
    onConfirm: (location: String, latitude: String, longitude: String) -> Unit
) {
    var locationText by remember { mutableStateOf(currentLocation.removeSuffix("（已编辑").removeSuffix("(已编辑")) }
    var latitudeText by remember { mutableStateOf(currentLatitude) }
    var longitudeText by remember { mutableStateOf(currentLongitude) }

    // 去掉可能存在的后缀，显示原始地名
    val displayLocation = remember(currentLocation) {
        currentLocation.removeSuffix("（已编辑）").removeSuffix("(已编辑)")
    }

    LaunchedEffect(displayLocation) {
        if (locationText.isBlank() || locationText == tr("未知地点", ja = "不明な場所", en = "Unknown place", hk = "未知地點")) {
            locationText = displayLocation
        }
    }

    TemplateActionSheet(
        title = tr("修改地点", ja = "場所を変更", en = "Edit location", hk = "修改地點"),
        // 2026-12-12 用户「关闭按钮和刷新按钮也没有用 miuix 的图标」：
        // 换 miuix 图标集，与出发 / 音效 / 创建歌单等已优化弹窗同款
        leftIcon = MgaideIcons.Close,
        rightIcon = MgaideIcons.Refresh,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = {
            // 恢复到原始值
            locationText = originalLocation.removeSuffix("（已编辑）").removeSuffix("(已编辑)")
            latitudeText = originalLatitude?.toString() ?: ""
            longitudeText = originalLongitude?.toString() ?: ""
        },
        showRightButton = true,
        dismissOnRightClick = false,
        // 底距对齐出发弹窗（20dp），末尾再补 NexioUI 卡底探出屏幕的裁切
        bottomPadding = 20.dp
    ) {
        // 2026-12-12 用户「修改地点弹窗还没做初始顶距底距优化」：
        // NexioUI 的标题栏是浮在内容之上的覆盖层、不参与布局，首项必须自己让出
        // sheetTitleBarInset（手机 58 / 平板 56）。原来写死的 24dp 会被标题栏压住。
        Spacer(modifier = Modifier.height(sheetTitleBarInset))

        // 地点名称输入
        TextField(
            value = locationText,
            onValueChange = { locationText = it },
            label = tr("请输入地点名称", ja = "場所の名前を入力", en = "Enter a place name", hk = "請輸入地點名稱"), useLabelAsPlaceholder = true,
            singleLine = true,
            cornerRadius = 20.dp,
            colors = TextFieldDefaults.textFieldColors(
                // 原来是写死的 Color.White：深色模式下三块纯白刺眼，
                // 改跟随主题卡片色（浅色近白、深色近黑），描边沿用强调色
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                borderColor = MiuixTheme.colorScheme.primary,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .heightIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 纬度输入
        TextField(
            value = latitudeText,
            onValueChange = {
                if (it.isEmpty() || it.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                    latitudeText = it
                }
            },
            label = tr("纬度，例如：39.9042", ja = "緯度（例：39.9042）", en = "Latitude, e.g. 39.9042", hk = "緯度，例如：39.9042"), useLabelAsPlaceholder = true,
            singleLine = true,
            cornerRadius = 20.dp,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = TextFieldDefaults.textFieldColors(
                // 原来是写死的 Color.White：深色模式下三块纯白刺眼，
                // 改跟随主题卡片色（浅色近白、深色近黑），描边沿用强调色
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                borderColor = MiuixTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .heightIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 经度输入
        TextField(
            value = longitudeText,
            onValueChange = {
                if (it.isEmpty() || it.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                    longitudeText = it
                }
            },
            label = tr("经度，例如：116.4074", ja = "経度（例：116.4074）", en = "Longitude, e.g. 116.4074", hk = "經度，例如：116.4074"), useLabelAsPlaceholder = true,
            singleLine = true,
            cornerRadius = 20.dp,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = TextFieldDefaults.textFieldColors(
                // 原来是写死的 Color.White：深色模式下三块纯白刺眼，
                // 改跟随主题卡片色（浅色近白、深色近黑），描边沿用强调色
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                borderColor = MiuixTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .heightIn(min = 56.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = tr(
                "修改后地点名称将添加\"已编辑\"标记，点击右上角恢复按钮可恢复原始值",
                ja = "変更後は名前に「編集済み」が付きます。右上の復元ボタンで元に戻せます",
                en = "The name will be marked as edited. Use the restore button at top right to revert",
                hk = "修改後地點名稱會加上「已編輯」標記，點右上角還原按鈕可以還原原本嘅值"
            ),
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.padding(start = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                onConfirm(locationText, latitudeText, longitudeText)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            cornerRadius = 14.dp,
            colors = ButtonDefaults.buttonColorsPrimary(
                color = MiuixTheme.colorScheme.primary
            )
        ) {
            Text(
                text = tr("确认修改", ja = "変更する", en = "Confirm", hk = "確認修改"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onPrimary
            )
        }

        // NexioUI 把弹窗卡贴底后再下移「状态栏 + 5dp」，末尾补回裁切，否则确认键压手势条
        Spacer(modifier = Modifier.nexioSheetBottomCropCompensation())
    }
}


// 「我的」页小部件网格：与「音频-曲库页」的歌曲网格**同一套口径**，逐项对齐：
//   卡宽恒定 160dp（= HomeLibrary 的 LibraryGridCard），列数由 libraryGridColumns()
//   按 (W+12)/172 推出并钳在 2~6 列，列间距用同一份 gridGapPx() 取 max(12dp, 余量摊平)。
// 2026-11-10 用户口径：网格卡片不能因为左侧栏收缩而变化比例，要与音频-曲库页一致。
// 2026-11-13 用户口径：撤回 8.6.189「提前放大卡片（196dp / 间距 16dp）」那一版，
//   改为「对齐曲库页的大小」—— 曲库页这套 160dp + 富余摊进间距的观感更合适。
//   所以这里不再做任何放大：cardPx 恒为 [MineWidgetCell]，富余全部进列间距。
// 口径唯一实现：展示态网格、空表虚线加号格、添加弹窗的目录/预览/飞行层都从这里取。
/**
 * 所有「我的」页小部件卡共用的圆角（2026-11-13 用户口径「大圆角保留，然后把这个圆角值
 * 同步给其它的小部件」）。卡片本体、编辑态虚线加号格、添加弹窗预览卡、拖动时挖洞的
 * 形状都从这里取，避免以后某张卡又单独写死一个值。
 */
internal val MineWidgetCardRadius = 24.dp
internal val MineWidgetCardShape = RoundedCornerShape(MineWidgetCardRadius)

/** 一镜到底正在打开的小部件（决定网格里哪张卡原位隐藏）。 */
enum class MineWidgetMorphTarget {
    HISTORY, FAVORITES, PLAYLIST, CARD_STYLE, EXCHANGE_HISTORY, DONATE,
    // FM 收藏小部件（2026-12-21）：打开音频页 FM 板块「我的收藏」时原位隐藏
    FM_FAVORITES,
    // 毛怪小镇五张卡（2026-11-14 全部接一镜到底；「快捷交易」卡已按用户口径删除）
    TOWN_SKIN, TOWN_COIN, TOWN_HOME, TOWN_STATUS, TOWN_TRANSFER,
}

/**
 * 「毛怪小镇」小部件的可测量外壳（2026-11-14 用户口径「点击进入也做成一镜到底」）。
 *
 * 与听歌记录卡同一做法：卡片自己上报窗口坐标，点击时把窗口矩形交给宿主的 morph 浮层，
 * 打开期间原位用 [MineHiddenWhileMorphing] 隐藏，避免"飞行中的页面 + 原位卡片"重影。
 *
 * 矩形用 provider 延迟到真正取用的那一刻（见 [MineWidgetBoundsTracker]）：按下时卡片被
 * [widgetPressSink] 缩放，此刻量出来的窗口矩形会带上下沉量。
 */
@Composable
private fun TownMorphTapBox(
    target: MineWidgetMorphTarget,
    current: MineWidgetMorphTarget?,
    onOpen: (bounds: () -> Rect) -> Unit,
    content: @Composable (onClick: () -> Unit) -> Unit,
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    MineHiddenWhileMorphing(current == target) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates -> bounds.update(coordinates) },
        ) {
            content {
                onOpen { bounds.current() }
            }
        }
    }
}

/**
 * 一镜到底打开期间的原位占位（2026-11-11 用户口径："课程表打开后原位看到没有卡片残留"）。
 *
 * 用 alpha 隐藏而不是"不渲染"：卡片仍然参与测量，网格列数/换行不会在打开的那一帧跳一下。
 */
@Composable
private fun MineHiddenWhileMorphing(hidden: Boolean, content: @Composable () -> Unit) {
    Box(modifier = Modifier.alpha(if (hidden) 0f else 1f)) { content() }
}

// 「我的」页画廊小部件卡：骨架取自音频胶囊的「听歌记录」卡（2026-11-07 用户口径
// "基于听歌记录页那张卡片去做新的替换掉旧的，而不是直接在旧的上面改"）：
// 等边白卡 r18 padding14、20sp Medium 标题贴顶、10sp 41% 副行紧随其下，
// 弹性留白后底部放各卡内容；软色圆底图标为 MIUI 画廊元素。
@Composable
internal fun MineGalleryCard(
    title: String,
    subText: String,
    accent: Color,
    modifier: Modifier = Modifier,
    topIcon: ImageVector? = null,
    onClick: () -> Unit = {},
    bottomContent: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            // 按压下沉由格子外层 [widgetPressSink] 统一提供，这里不再叠一层圆形蒙层
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subText,
                    fontSize = 10.sp,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (topIcon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = topIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        bottomContent()
    }
}

/**
 * 「首次使用说明」小部件（2026-11-13 用户口径）。
 *
 * 背景色持续呼吸闪烁，把第一次进「我的」页的注意力引到这张卡上：
 * - 第一步标题「长按小组件」；
 * - 用户真的长按进编辑态后（宿主把 [step] 置 1 并持久化），文案换成
 *   「即可进入编辑状态，可以把我删掉」；
 * - 它跟普通小部件一样可删，删掉后能在「小部件添加 → 其他」里再加回来。
 */
@Composable
internal fun MineFirstUseGuideWidgetCard(
    step: Int,
    modifier: Modifier = Modifier,
) {
    // 2026-11-13 用户口径「不要做成半透明，要实色不透明的」：
    // 原来靠主色 alpha 在 0.08~0.30 之间呼吸，整张卡是半透的，能透出页面背景；
    // 现在改成两种**不透明**颜色之间插值（主色 ↔ 略微加深的主色），
    // lerp 的两个端点都是 alpha=1，卡片始终实色，闪烁靠亮度脉动。
    val accent = MiuixTheme.colorScheme.primary
    val blink = rememberInfiniteTransition(label = "mineGuideBlink")
    // ⚠️ 不要用 `by ... .value` 在组合期读：会让整页每帧重组（同 SyncPill 那处）。
    // 交给下面 drawWithContent 在绘制阶段读，动画照跑、零重组。
    val pulse = blink.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mineGuidePulse",
    )
    Box(
        modifier = modifier
            .clip(MineWidgetCardShape)
            .drawBehind { drawRect(lerp(accent, Color.Black, 0.18f * pulse.value)) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(if (step == 0) 34.dp else 26.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (step == 0) {
                    tr("长按小组件", ja = "ウィジェットを長押し", en = "Long-press the widget", hk = "長按小部件")
                } else {
                    tr("即可进入编辑状态，可以把我删掉", ja = "編集モードに入り、削除できます", en = "to enter edit mode and remove me", hk = "就可以進入編輯狀態，可以將我刪除")
                },
                fontSize = if (step == 0) 18.sp else 14.sp,
                lineHeight = if (step == 0) 24.sp else 19.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 「标签栏说明」小部件（2026-12-11 新增，2026-12-12 重做）。
 *
 * 2026-12-12 用户口径：
 * ① 「直接一次性显示完整文案，不要做成长按才显示下一句」——不再分两步，文案一次给全。
 * ② 「那个图标去掉，改成模拟那个 tab 栏的形状，一个圆圈后面跟着两个胶囊，
 *    让用户更好理解」——图标换成自绘的 tab 栏示意（1 圆 + 2 胶囊）。
 * ③ 「要写"长按上方标签栏"给一个位置描述更好理解」——文案明确指向位置。
 *
 * 呼吸底色与卡片形状仍与 [MineFirstUseGuideWidgetCard] 一致（同 [MineWidgetCardShape]、
 * 同主色压暗呼吸），只是内容换成示意图形 + 一段完整文案。
 */
@Composable
internal fun MineTabGuideWidgetCard(
    modifier: Modifier = Modifier,
) {
    val accent = MiuixTheme.colorScheme.primary
    val blink = rememberInfiniteTransition(label = "mineTabGuideBlink")
    val pulse = blink.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mineTabGuidePulse",
    )
    val ink = MiuixTheme.colorScheme.onPrimary
    Box(
        modifier = modifier
            .clip(MineWidgetCardShape)
            .drawBehind { drawRect(lerp(accent, Color.Black, 0.18f * pulse.value)) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // tab 栏示意图：一个圆形 tab + 两个胶囊 tab（模拟底栏形态）
            // 2026-12-12 用户「后面的胶囊可以宽一点，然后左边那个圆可以小一点」：
            // 圆从 h 缩到 h*0.72，胶囊高 h*0.58、宽度吃掉圆让出来的部分，视觉重心右移，
            // 更像「一个圆后面跟着两条胶囊」的 tab 栏。
            Canvas(
                modifier = Modifier
                    .width(104.dp)
                    .height(28.dp),
            ) {
                val h = size.height
                val gap = 8.dp.toPx()
                val circleD = h * 0.72f
                val pillH = h * 0.58f
                val pillW = (size.width - circleD - gap * 2) / 2f
                val pillTop = (h - pillH) / 2f
                // 第一个：小正圆（选中态那种圆形 tab），垂直居中
                drawCircle(color = ink, radius = circleD / 2f, center = Offset(circleD / 2f, h / 2f))
                // 第二、三个：加宽的胶囊
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(circleD + gap, pillTop),
                    size = androidx.compose.ui.geometry.Size(pillW, pillH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(circleD + gap + pillW + gap, pillTop),
                    size = androidx.compose.ui.geometry.Size(pillW, pillH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tr("长按上方标签栏", ja = "上部のタブバーを長押し", en = "Long-press the tab bar above", hk = "長按上方標籤欄"),
                fontSize = 17.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Medium,
                color = ink,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            // 2026-12-12 用户「文案里把"可以帮我删掉"去掉，毕竟另一个指引小部件有教」
            Text(
                text = tr("即可自定义标签", ja = "タブをカスタマイズできます", en = "to customize tabs", hk = "就可以自訂標籤"),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = ink.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 「使用常识测试」小部件（2026-11-13 用户口径）：取代原来自定义页顶部那张 banner。
 * 不在「小部件添加」里（不进 catalog），不允许删除（红点与删除回调都拦掉），
 * 答对后由宿主复用删除的两段式爆散自动消失。
 */
@Composable
private fun MineQuizWidgetCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    // 2026-11-13 用户口径「设计做成和名片交换那种一样即可」：
    // 直接照 MineExchangeActionWidgetCard 的骨架 —— 20sp Medium 标题 + 10sp 41% 副行，
    // 弹性留白后右下角一枚 44dp 渐变圆形图标钮。
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(14.dp)
    ) {
        Text(
            text = tr("使用常识测试", ja = "常識テストについて", en = "Common sense test", hk = "使用常識測試"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tr("完成前会一直提示", ja = "完了するまで案内が表示されます", en = "Keeps prompting until done", hk = "完成前會一直提示"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
        )
        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF4980F7), Color(0xFF6FA3FF)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ── 「我的」页小部件编辑（2026-11-10 用户口径）────────────────────────────────
//
// 自定义页下方「编辑」→ 编辑态：按钮消失、右上角设置钮渐变「完成」、
// 网格第一位出现虚线加号卡（点击拉起「小部件添加」连底弹窗）。
// 本轮只做到这里：加号卡不真正添加小部件，编辑态网格也不接拖动/删除。

/** 编辑态顶栏按钮飞入/飞出的缓动（照抄播放界面编辑页的 EditEasing）。 */
private val MineEditEasing = CubicBezierEasing(0.3f, 0.72f, 0.2f, 1f)

/**
 * 分类横向切换时，相邻页**淡出所需的可见宽度**（占页宽的比例）。
 *
 * 2026-11-30 用户「做向左向右切换分区时，不显示在可操控区域的小部件要做淡出处理，
 * 而且速度要快，不要到了外面才淡出，运动时就要」。
 *
 * 取 0.25：一页只要露出不到 1/4 就已经几乎透明了 —— 手指刚起势、页面才挪开一点点，
 * 被推走的那页就已经淡下去，不会出现"还清楚地看着它滑出去"。
 * 调大 → 更早消失（更激进）；调小 → 更接近原来的硬切。
 */
private const val WIDGET_PAGE_FADE_SPAN_RATIO = 0.25f

/** 编辑态顶栏「完成」：形态复刻播放界面编辑页左上角「返回」（84×40、圆角 20 实色胶囊）。 */
@Composable
private fun MineDoneCapsule(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 84.dp, height = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
}

/** 编辑态顶栏左上角的「+」胶囊：与「完成」同尺寸（84×40 / r20），只显示居中加号。 */
@Composable
private fun MineAddCapsule(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 非自定义页：置灰禁用，那一页编辑态只允许拖动排序。 */
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 84.dp, height = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (enabled) {
                    MiuixTheme.colorScheme.surfaceContainer
                } else {
                    // 禁用态只要灰底，不要再叠半透明（用户口径：变灰就行）
                    MiuixTheme.colorScheme.surfaceVariant
                }
            )
            .then(
                if (enabled) {
                    Modifier
                        .pressable(
                            interactionSource = interaction,
                            indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MgaideIcons.Add,
            contentDescription = if (enabled) {
                tr("添加小部件", ja = "ウィジェットを追加", en = "Add widget", hk = "加入小部件")
            } else {
                tr("此页不支持添加小部件", ja = "このページにはウィジェットを追加できません", en = "This page does not support widgets", hk = "呢頁唔支援加入小部件")
            },
            tint = if (enabled) {
                MiuixTheme.colorScheme.onSurface
            } else {
                MiuixTheme.colorScheme.disabledOnSurface
            },
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * 不允许用户删除的小部件（没有红点、也拦截删除回调）。
 *
 * 2026-11-13 用户口径：「使用常识测试……不允许删掉，只有完成了之后自动爆炸消失」。
 * quiz 刻意**不进** [mineWidgetCatalog]：添加弹窗直接遍历目录分组渲染，
 * 进了目录就会出现在「其他」里被手动添加。
 */
internal val mineWidgetUndeletableIds = setOf("quiz")

/**
 * 「自定义」页小部件清单的一次性迁移（2026-11-13 用户口径）。
 *
 * - 首次使用说明：没插过就补到第一位。只插一次（`mine_guide_inserted`），
 *   用户按引导把自己删掉之后不会再被迁移逻辑加回来；
 * - 使用常识测试：未完成时保证它在清单里、且紧跟在新手引导后面（第二位）；
 *   已完成（含旧版本已答过）则从清单里清掉，避免残留。
 *
 * 结果只在有变化时回写 SP，避免每次进页面都写盘。
 */
private fun migrateCustomMineWidgets(
    context: Context,
    stored: List<String>,
    quizPending: Boolean,
): List<String> {
    val list = stored.toMutableList()
    var changed = false
    if (!loadMineGuideInserted(context) && list.none { mineWidgetBaseId(it) == "guide" }) {
        list.add(0, "guide")
        saveMineGuideInserted(context)
        changed = true
    }
    // 「标签栏说明」（2026-12-11）：同样只插一次，位置紧跟在前一张引导卡后面。
    // 老用户没有这条记录 → 本次升级后补一次；按引导删掉后不再回来。
    if (!loadMineTabGuideInserted(context) && list.none { mineWidgetBaseId(it) == "tab_guide" }) {
        val guideIndex = list.indexOfFirst { mineWidgetBaseId(it) == "guide" }
        list.add(if (guideIndex >= 0) guideIndex + 1 else 0, "tab_guide")
        saveMineTabGuideInserted(context)
        changed = true
    }
    val hasQuiz = list.any { mineWidgetBaseId(it) == "quiz" }
    if (quizPending) {
        if (!hasQuiz) {
            // 排在两张引导卡之后（先 guide、再 tab_guide、再常识测试）
            val lastGuideIndex = list.indexOfLast {
                mineWidgetBaseId(it) in setOf("guide", "tab_guide")
            }
            list.add(if (lastGuideIndex >= 0) lastGuideIndex + 1 else 0, "quiz")
            changed = true
        }
    } else if (hasQuiz) {
        list.removeAll { mineWidgetBaseId(it) == "quiz" }
        changed = true
    }
    // 内置补位不算「用户改过布局」：不刷新布局时间戳，否则重装后这次补位会盖掉云端
    // 那份用户自己摆过的布局（LWW 按用户操作时间比较）
    if (changed) saveMineTabWidgets(context, "custom", list, touchLayoutUpdatedAt = false)
    return list
}

/**
 * 「自定义」页允许重复添加同一种小部件（2026-11-12 用户口径）。
 *
 * tabWidgetIds 存的是**实例 id**：第一份是基础 id（如 "history"），再添加同款依次变成
 * "history#2"、"history#3"…… 之所以不直接存重复的基础 id：网格的 key、删除爆散的
 * 目标、拖动顺序的按 id 迁移全都以这份字符串为唯一身份，重了就会「删一个塌两张 /
 * 补位乱飞 / Compose key 冲突」。查渲染表、查目录条目时统一用 [mineWidgetBaseId]。
 */
internal fun mineWidgetBaseId(instanceId: String): String = instanceId.substringBefore('#')

/**
 * 插入一份小部件并给它分配一个未被占用的实例 id；旧数据里已有的 #N 不会被复用。
 * [index] 为 null 或越界（含 == size 的「末尾空位」场景）时追加到末尾。
 */
private fun insertMineWidgetInstance(ids: List<String>, baseId: String, index: Int?): List<String> {
    var n = 1
    var candidate = baseId
    while (candidate in ids) {
        n++
        candidate = "$baseId#$n"
    }
    if (index == null || index !in ids.indices) return ids + candidate
    return buildList {
        addAll(ids)
        add(index, candidate)
    }
}

/** 编辑态卡片右上角的移除按钮（红色圆 + 白边 + 白色减号，2026-11-11 参考 MIUI 桌面编辑态）。 */
/**
 * 小部件卡片的窗口矩形**现场**测量器。
 *
 * ⚠ 不要在 `onGloballyPositioned` 里就把结果算成 [Rect] 存下来（各卡片原来都是这么写的）：
 * 按下时格子被 [widgetPressSink] 缩放，`positionInWindow()` 含祖先变换、`coordinates.size`
 * 不含 —— 存下来的是「左上角右移/下移了半个下沉量、宽高不变」的矩形。形变按这个矩形起手和
 * 落地，落地那一刻卡片看起来就左/上少一条，而右下是多出来的背景
 *（2026-11-15 用户反馈「裁切的程度和按压下沉的大小有关，点得快几乎没下沉就没事」）。
 *
 * 这里只留引用，等真正要用的那一刻现算：宿主现在会等按压回弹播完才开形变
 *（见 [MineWidgetPressGate]），那时缩放已经是 1f，量出来就是卡片真实的窗口矩形。
 */
private class MineWidgetBoundsTracker {
    private var coordinates: LayoutCoordinates? = null

    fun update(c: LayoutCoordinates) {
        coordinates = c
    }

    /** 当前窗口矩形（未缩放口径）；还没量到或已脱离组合时返回 [Rect.Zero]。 */
    fun current(): Rect {
        val c = coordinates ?: return Rect.Zero
        if (!c.isAttached) return Rect.Zero
        val pos = c.positionInWindow()
        return Rect(pos.x, pos.y, pos.x + c.size.width, pos.y + c.size.height)
    }
}

@Composable
internal fun MineHistoryWidgetCard(
    todayListenHours: Int,
    todayHourMinutes: IntArray,
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coordinates -> bounds.update(coordinates) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onOpen { bounds.current() } }
            .padding(14.dp)
    ) {
        Text(
            text = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tr("今日 $todayListenHours 小时", ja = "今日 $todayListenHours 時間", en = "$todayListenHours h today", hk = "今日 $todayListenHours 小時"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(24) { hour ->
                val listened = todayHourMinutes.getOrNull(hour) ?: 0
                val frac = (listened / 60f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100))
                        .background(
                            if (listened > 0)
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.4f + 0.6f * frac)
                            else
                                MiuixTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
            Text("24:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
        }
    }
}

// 样式原样保留（2026-11-10 用户反馈"我的收藏卡片你怎么改样式了，我没让你改啊"）：
// 空态"未收藏"小字 + 常驻底部渐变 + 同款大标题，无收藏时用曲库封面 2s 轮播兜底。
@Composable
internal fun MineFavoritesWidgetCard(
    favoritesList: List<MusicItem>,
    qukuList: List<MusicItem>,
    modifier: Modifier = Modifier,
    /** 2026-12-15：歌单小部件复用同一张卡，标题换成歌单名（默认 = 「我的收藏」）。 */
    title: String? = null,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val context = LocalContext.current
    val bounds = remember { MineWidgetBoundsTracker() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coordinates -> bounds.update(coordinates) },
        contentAlignment = Alignment.BottomStart
    ) {
        val hasFav = favoritesList.isNotEmpty()
        val libCovers = remember(qukuList) {
            qukuList.map { it.cover }.filter { !it.isNullOrBlank() }.distinct()
        }
        var bottomCover by remember { mutableStateOf<String?>(null) }
        var topCover by remember { mutableStateOf<String?>(null) }
        var topLoaded by remember { mutableStateOf(false) }
        val topAlpha = remember { Animatable(0f) }
        LaunchedEffect(hasFav, libCovers) {
            if (!hasFav && libCovers.size > 1) {
                if (bottomCover == null) bottomCover = libCovers.first()
                var idx = libCovers.indexOf(bottomCover).coerceAtLeast(0)
                while (true) {
                    delay(2000)
                    idx = (idx + 1) % libCovers.size
                    val next = libCovers[idx]
                    topLoaded = false
                    topCover = next
                    topAlpha.snapTo(0f)
                    val ok = kotlinx.coroutines.withTimeoutOrNull(3_000) {
                        while (!topLoaded) delay(32)
                        true
                    } ?: false
                    if (ok) {
                        topAlpha.animateTo(1f, tween(600))
                        bottomCover = next
                    }
                    topCover = null
                }
            }
        }
        if (hasFav) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(rememberAvatarFileModel(context, favoritesList.lastOrNull()?.cover ?: ""))
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else if (bottomCover != null) {
            Box(modifier = Modifier.matchParentSize()) {
                AsyncImage(
                    model = rememberAvatarFileModel(context, bottomCover ?: ""),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (topCover != null) {
                    AsyncImage(
                        model = rememberAvatarFileModel(context, topCover ?: ""),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state -> topLoaded = state is coil.compose.AsyncImagePainter.State.Success },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(topAlpha.value)
                    )
                }
            }
        } else {
            Box(modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.5f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        ) {
            if (favoritesList.isEmpty()) {
                Text(
                    text = tr("未收藏", ja = "未登録", en = "Not favorited", hk = "未收藏"),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                text = title ?: tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onOpen { bounds.current() } }
        )
    }
}

@Composable
internal fun MineExchangeActionWidgetCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(14.dp)
    ) {
        Text(
            text = tr("名片交换", ja = "名刺交換", en = "Card exchange", hk = "名片交換"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tr("扫一扫互换名片", ja = "スキャンして名刺を交換", en = "Scan to exchange cards", hk = "掃一掃互換名片"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
        )
        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF4980F7), Color(0xFF6FA3FF)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
internal fun MineCardStyleWidgetCard(
    profile: MgUserProfile?,
    cardStyle: Int,
    webCardId: String?,
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coordinates -> bounds.update(coordinates) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onOpen { bounds.current() } }
            .padding(14.dp)
    ) {
        Text(
            text = tr("卡面", ja = "カード", en = "Card style", hk = "卡面"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tr("当前卡面", ja = "現在のカード", en = "Current card", hk = "目前卡面"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
        )
        if (profile != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds(),
                contentAlignment = Alignment.BottomStart
            ) {
                IdentityCard(
                    name = profile.username,
                    uid = profile.uid,
                    avatarUrl = profile.avatarUrl,
                    style = cardStyle,
                    webCardId = webCardId,
                    pressable = false,
                    enableGlare = false,
                    enableCraft = false,
                    // 2026-11-13 用户口径「卡面更替小组件去掉那个出现的动画」：
                    // 默认 true 会等封面/头像加载完再淡入 + 从 0.985 放大，每次进「我的」页
                    // 这张小部件都会自己“冒”一下。这里直接静态呈现。
                    deferEnterUntilLoaded = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(IdentityCardAspectRatio)
                )
            }
        }
    }
}

@Composable
internal fun MineExchangeHistoryWidgetCard(
    exchangedCards: List<IdentityCard>,
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    MineGalleryCard(
        title = tr("交换记录", ja = "交換履歴", en = "Exchange history", hk = "交換記錄"),
        subText = tr("交换过的朋友", ja = "交換した相手", en = "People you exchanged with", hk = "交換過嘅朋友"),
        accent = Color(0xFF34A853),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .onGloballyPositioned { coordinates -> bounds.update(coordinates) },
        onClick = { onOpen { bounds.current() } }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${exchangedCards.size}",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tr("张", ja = "枚", en = "", hk = "張"),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            val recentCards = exchangedCards.takeLast(3)
            if (recentCards.isNotEmpty()) {
                val context = LocalContext.current
                Row {
                    recentCards.forEachIndexed { idx, cardItem ->
                        AsyncImage(
                            model = rememberAvatarFileModel(context, cardItem.avatar),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .offset(x = if (idx == 0) 0.dp else (-8).dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MineResidenceWidgetCard(
    residence: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    MineGalleryCard(
        title = tr("居住", ja = "居住地", en = "Location", hk = "居住"),
        subText = tr("点击编辑居住城市", ja = "タップして都市を編集", en = "Tap to edit your city", hk = "點擊編輯居住城市"),
        accent = Color(0xFFE8960C),
        modifier = modifier.fillMaxWidth().aspectRatio(1f),
        onClick = onClick
    ) {
        val residenceText = residence.trim()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = residenceText.ifBlank { tr("未填写", ja = "未入力", en = "Not set", hk = "未填寫") },
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (residenceText.isBlank()) {
                    MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
                } else {
                    MiuixTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun MineNoteWidgetCard(
    message: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    MineGalleryCard(
        title = tr("留言", ja = "メッセージ", en = "Message", hk = "留言"),
        subText = if (message.length > 10) {
            tr("留言超过 10 字", ja = "10文字を超えています", en = "Over 10 characters", hk = "留言超過 10 字")
        } else {
            tr("点击编辑个性留言", ja = "タップしてメッセージを編集", en = "Tap to edit your message", hk = "點擊編輯個性留言")
        },
        accent = Color(0xFFE74B3C),
        modifier = modifier.fillMaxWidth().aspectRatio(1f),
        onClick = onClick
    ) {
        if (message.isBlank()) {
            Text(
                text = tr("未填写", ja = "未入力", en = "Not set", hk = "未填寫"),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
            )
        } else {
            // 2026-11-11 用户反馈「字体可以大一点，然后往下挪一行，现在这个看着底部空一行不美观」：
            // 原先 Row 默认顶对齐，13sp 文字贴在 40dp 竖条的顶端，下面白出一整行。
            // 现在文字 16sp 并改为底部对齐（竖条按文字高度铺满、最少 40dp），
            // 文字落到竖条底部，底部只剩卡片自身的 14dp 内边距。
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100))
                        .background(Color(0xFFE74B3C).copy(alpha = 0.8f))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.trim(),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun MineDonateWidgetCard(
    donationTotalText: String,
    bindName: String?,
    bindRank: Int,
    bindAmount: Double,
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    val donateBound = bindName != null && bindRank > 0
    // 2026-12-18 用户口径：绑定后小部件要显示**所绑定那个人**的打赏金额，
    // 而不是所有人的合计。绑定人金额取 prefs 里随绑定一起写入的 bind_amount
    //（DonateActivity 绑定时落盘），与下方排名/姓名同源，取消绑定即回退到总池。
    val boundAmountText = remember(bindAmount) {
        String.format(Locale.US, "%.2f ", bindAmount) + tr("元", ja = "元", en = "CNY", hk = "元")
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coordinates -> bounds.update(coordinates) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onOpen { bounds.current() } }
            .padding(14.dp)
    ) {
        Text(
            text = tr("我的打赏", ja = "投げ銭", en = "My tips", hk = "我嘅打賞"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (donateBound) {
                tr("打赏排名 $bindRank", ja = "投げ銭ランキング $bindRank", en = "Tip rank $bindRank", hk = "打賞排名 $bindRank")
            } else {
                tr("打赏排名 未知", ja = "投げ銭ランキング 不明", en = "Tip rank unknown", hk = "打賞排名 未知")
            },
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.BottomStart
        ) {
            // 2026-11-13 用户口径（参考系统日历小部件底部那块浅灰药丸）：
            // 底部矩形高度 41→52dp、圆角 8→12dp，文字与内边距一并放大，
            // 让它像参考图那样成为卡片下半部的整块区域，而不是一条细条。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (donateBound) Color(0xFFFFB500)
                        else Color(0xFFFFB500).copy(alpha = 0.61f)
                    ),
                contentAlignment = if (donateBound) Alignment.TopStart else Alignment.Center
            ) {
                if (donateBound) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = bindName,
                            fontSize = 10.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = boundAmountText.trim().ifBlank { "0" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = tr("未绑定", ja = "未連携", en = "Not linked", hk = "未綁定"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/** 通过拖动和勾选调整个人页标签，至少保留一个可见标签。 */
@Composable
private fun MineTabOrderSheet(
    show: Boolean,
    order: List<String>,
    hiddenKeys: Set<String>,
    labelOf: (String) -> String,
    onDismiss: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onToggleVisible: (String) -> Unit,
) {
    // 由弹窗处理 show，关闭后可继续播放收起动画。
    val listState = rememberLazyListState()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = order.indexOfFirst { it == from.key }
        val toIndex = order.indexOfFirst { it == to.key }
        if (fromIndex >= 0 && toIndex >= 0) onMove(fromIndex, toIndex)
    }
    val visibleCount = order.count { it !in hiddenKeys }
    MgaideBlurBottomSheet(
        show = show,
        title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
        subtitle = tr("自定义排序或隐藏内容", ja = "並び順の変更や非表示の設定", en = "Reorder or hide items", hk = "自訂排序或隱藏內容"),
        backdrop = null,
        startAction = {
            SheetGlassIconButton(
                onClick = onDismiss,
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        endAction = {
            SheetGlassIconButton(
                onClick = onDismiss,
                icon = Icons.Rounded.Check,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            )
        },
        onDismissRequest = onDismiss,
    ) {
        MiuixIndicationProvider {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .mgaideSheetContentInset(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    // 底部补 NexioUI 的整卡下移量（状态栏 + 5dp），否则最后一行被屏幕裁掉
                    bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(order, key = { _, key -> key }) { _, key ->
                    ReorderableItem(state = reorderState, key = key) {
                        MineTabOrderRow(
                            label = labelOf(key),
                            visible = key !in hiddenKeys,
                            // 只剩最后一个可见标签时禁止再隐藏，否则我的页会被清空
                            canToggle = key in hiddenKeys || visibleCount > 1,
                            onToggle = { onToggleVisible(key) },
                            // 拖动热区必须在这一层建：`longPressDraggableHandle` 只在
                            // ReorderableItem 的作用域里可见。
                            dragHandleModifier = Modifier.longPressDraggableHandle(),
                        )
                    }
                }
            }
        }
    }
}

/** 排序弹窗里的一行：miuix Card + 拖动手柄 + 标签名 + 圆形勾选（与音频页同款）。 */
@Composable
private fun MineTabOrderRow(
    label: String,
    visible: Boolean,
    canToggle: Boolean,
    onToggle: () -> Unit,
    dragHandleModifier: Modifier,
) {
    top.yukonga.miuix.kmp.basic.Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(
                    enabled = canToggle,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.DragHandleThree,
                contentDescription = tr("拖动排序", ja = "ドラッグで並べ替え", en = "Drag to reorder", hk = "拖動排序"),
                tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            top.yukonga.miuix.kmp.basic.Checkbox(
                state = if (visible) {
                    androidx.compose.ui.state.ToggleableState.On
                } else {
                    androidx.compose.ui.state.ToggleableState.Off
                },
                onClick = { if (canToggle) onToggle() },
                enabled = canToggle,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * 「我的」页卡面相关资源的**进程内缓存**。
 *
 * 为什么需要它：NavDisplay 的 depth-cull 会在子页面压栈时销毁 HomeScreen 组合
 *（HomeScreen.kt:493 有同样的说明），返回时 MineScreen 整棵重建。原先这些值是
 * `remember { mutableStateOf(...) }`，重建即归零 —— 用户看到的就是「内容消失一秒」，
 * 更糟的是空集会让卡面校验逻辑把用户已选的卡面重置掉
 *（2026-11-26 用户反馈「一路退出到我的页会发现内容会全部消失一秒」）。
 *
 * 放在 object 里而不是 rememberSaveable：解锁清单 / 网页卡清单都是可以从磁盘
 * 廉价重建的快照，没必要每次重建都读一遍 SharedPreferences + 解析 manifest。
 */
internal object MineCardAssets {
    /** 已解锁的卡面样式集合；进程内只解析一次，重建时直接复用。 */
    val unlockedStylesState = androidx.compose.runtime.mutableStateOf<Set<Int>>(emptySet())

    /** [unlockedStylesState] 是否已经真正加载过（区分「空集」与「还没读」）。 */
    @Volatile
    var stylesLoaded: Boolean = false
}
