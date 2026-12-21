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
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons




import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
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
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

@Composable
internal fun FavoriteMusicRow(
    item: MusicItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current
    val coverRequest = remember(item.cover, item.title, item.artist) {
        ImageRequest.Builder(context)
            .data(item.cover)
            .crossfade(true)
            .size(200)
            .build()
    }

    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = ToolLikeCardCornerRadius,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(vertical = 4.dp),
        
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onMoreClick
                )
                // 行内水平内边距对齐「设置-音频」口径（16dp，原来是 12dp，比同一页其它行窄 4dp）
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(toolLikeNestedCornerRadius(12.dp)))
                    .background(MiuixTheme.colorScheme.surfaceVariant)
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
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = item.title ?: "Unknown",
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.artist ?: "Unknown",
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 标题块与右侧按钮之间留固定间距（原来是紧贴）
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More",
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AboutItem(
    title: String,
    icon: ImageVector,
    marginTop: androidx.compose.ui.unit.Dp,
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
    contentColor: Color = MiuixTheme.colorScheme.onSurface
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 20.dp)
            .padding(top = marginTop),
        cornerRadius = ToolLikeCardCornerRadius,
        colors = CardDefaults.defaultColors(color = backgroundColor),
        
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .padding(start = 20.dp)
                    .size(20.dp)
            )
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                modifier = Modifier.padding(start = 20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistCard(
    title: String,
    cover: String?,
    shape: Shape = RoundedCornerShape(20.dp),
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .aspectRatio(1f),
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            if (cover != null) {
                AsyncImage(
                    model = androidx.compose.ui.platform.LocalContext.current.let {
                        coil.request.ImageRequest.Builder(it)
                            .data(cover)
                            .crossfade(true)
                            .size(300) // Optimize image size
                            .build()
                    },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, MiuixTheme.colorScheme.windowDimming.copy(alpha = 0.6f)),
                                startY = 100f
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            Text(
                text = title,
                color = if (cover != null) Color.White else MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CompactCategoryCard(
    title: String,
    icon: ImageVector,
    hasContent: Boolean,
    coverUrl: String?,
    shape: Shape = ToolLikeCardShape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val normalizedCoverUrl = coverUrl?.takeIf { it.isNotBlank() }
    Card(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        cornerRadius = ToolLikeCardCornerRadius,
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            if (hasContent && normalizedCoverUrl != null) {
                AsyncImage(
                    model = androidx.compose.ui.platform.LocalContext.current.let {
                        coil.request.ImageRequest.Builder(it)
                            .data(normalizedCoverUrl)
                            .crossfade(true)
                            .size(240)
                            .build()
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(22.dp),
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
                        .background(MiuixTheme.colorScheme.surface)
                )
            }

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .wrapContentSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (hasContent && normalizedCoverUrl != null) Color.White else MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasContent && normalizedCoverUrl != null) Color.White else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AddPlaylistCard(
    modifier: Modifier = Modifier,
    isDeleteTarget: Boolean = false,
    onClick: () -> Unit
) {
    val cornerRadius = 20.dp
    val stroke = Stroke(
        width = 4f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f), 0f)
    )
    
    val borderColor = if (isDeleteTarget) Color.Red else Color.Gray
    val iconTint = if (isDeleteTarget) Color.Red else Color.Gray
    
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(cornerRadius))
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .drawBehind {
                drawRoundRect(
                    color = borderColor,
                    style = stroke,
                    cornerRadius = CornerRadius(cornerRadius.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (isDeleteTarget) {
            Icon(
                painter = painterResource(id = R.drawable.ic_delete),
                contentDescription = "Delete Playlist",
                tint = iconTint,
                modifier = Modifier.size(32.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Playlist",
                tint = iconTint,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun UndoTooltipPill(
    progress: Float
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color.Black)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 3.dp.toPx()
            val inset = strokeWidth / 2f
            val w = size.width - strokeWidth
            val h = size.height - strokeWidth
            if (w <= 0f || h <= 0f) return@Canvas

            val r = min(h / 2f, 20.dp.toPx())
            val left = inset
            val top = inset
            val right = left + w
            val bottom = top + h

            val path = Path().apply {
                moveTo(left + w / 2f, top)
                lineTo(right - r, top)
                arcTo(
                    rect = Rect(right - 2f * r, top, right, top + 2f * r),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(right, bottom - r)
                arcTo(
                    rect = Rect(right - 2f * r, bottom - 2f * r, right, bottom),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(left + r, bottom)
                arcTo(
                    rect = Rect(left, bottom - 2f * r, left + 2f * r, bottom),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(left, top + r)
                arcTo(
                    rect = Rect(left, top, left + 2f * r, top + 2f * r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }

            val style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            drawPath(path = path, color = Color.White.copy(alpha = 0.22f), style = style)

            val pm = PathMeasure()
            pm.setPath(path, false)
            val dst = Path()
            val p = progress.coerceIn(0f, 1f)
            pm.getSegment(0f, pm.length * p, dst, true)
            drawPath(path = dst, color = Color.White.copy(alpha = 0.9f), style = style)
        }

        Text(
            text = tr("撤回", ja = "取り消し", en = "Undo", hk = "撤回"),
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
    }
}



internal fun Modifier.vertical() = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.height, placeable.width) {
        placeable.place(
            x = -(placeable.width / 2 - placeable.height / 2),
            y = -(placeable.height / 2 - placeable.width / 2)
        )
    }
}.rotate(90f)

@Composable
fun ListeningHeatMap(history: Map<String, Long>, showHeader: Boolean = true) {
    val monthsToShow = 12
    val today = LocalDate.now()
    
    val todayDuration = history[today.toString()] ?: 0L
    val hours = todayDuration / 3600000L
    val minutes = (todayDuration % 3600000L) / 60000L
    
    val isDark = isSystemInDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ToolLikeCardShape)
            .background(if (isDark) Color(0xFF2C2C2C) else Color.White)
            .padding(16.dp)
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = tr("今日听歌时长 ", ja = "今日の再生時間 ", en = "Today's listening ", hk = "今日聽歌時長 "), fontSize = 12.sp, color = Color.Gray)
                    Text(text = "${hours}h${minutes}m", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            reverseLayout = true
        ) {
            items(monthsToShow) { index ->
                val targetMonthDate = today.withDayOfMonth(1).minusMonths(index.toLong())
                val daysInMonth = targetMonthDate.lengthOfMonth()
                val columns = (daysInMonth + 6) / 7
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (col in 0 until columns) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (row in 0 until 7) {
                                    val dayOfMonth = col * 7 + row + 1
                                    if (dayOfMonth <= daysInMonth) {
                                        val date = targetMonthDate.withDayOfMonth(dayOfMonth)
                                        val isFuture = date.isAfter(today)
                                        
                                        if (!isFuture) {
                                            val duration = history[date.toString()] ?: 0L
                                            val durationMin = duration / 60000L
                                            
                                            val color = when {
                                                durationMin == 0L -> Color(0xFFEEEEEE)
                                                durationMin < 10 -> Color(0xFFFFF9C4)
                                                durationMin < 30 -> Color(0xFFC8E6C9)
                                                durationMin < 60 -> Color(0xFF80DEEA)
                                                durationMin < 120 -> Color(0xFF2196F3)
                                                else -> Color(0xFF1565C0)
                                            }
                                            
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(color)
                                            )
                                        } else {
                                            Box(modifier = Modifier.size(12.dp))
                                        }
                                    } else {
                                        Box(modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                    
                    Text(
                        text = tr("${targetMonthDate.monthValue}月", ja = "${targetMonthDate.monthValue}月", en = "M${targetMonthDate.monthValue}", hk = "${targetMonthDate.monthValue}月"),
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun NewPlaylistSheet(
    existingNames: List<String>,
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    val closeKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    // 居中弹窗（2026-12-15 用户要求：创建歌单弹窗换成居中弹窗那种）。
    // 收起动画语义与 CardRedeemSheet 同款：show=false 起退场，400ms 后才回调 onDismissRequest
    // / onCreate（调用方回调契约不变：都在弹窗真正收起后触发）。
    var showSheet by remember { mutableStateOf(true) }
    var pendingCreate by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            val name = pendingCreate
            if (name != null) {
                onCreate(name)
            } else {
                onDismissRequest()
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val confirmCreate: () -> Unit = {
        val name = playlistName.trim()
        when {
            name.isBlank() -> Toast.makeText(
                context,
                tr("请输入歌单名称", ja = "プレイリスト名を入力してください", en = "Enter a playlist name", hk = "請輸入歌單名稱"),
                Toast.LENGTH_SHORT,
            ).show()
            existingNames.contains(name) -> Toast.makeText(
                context,
                tr("歌单名已存在", ja = "その名前は既に使われています", en = "That name already exists", hk = "歌單名已存在"),
                Toast.LENGTH_SHORT,
            ).show()
            else -> {
                closeKeyboard()
                pendingCreate = name
                showSheet = false
            }
        }
    }

    MgaideWindowDialog(
        show = showSheet,
        title = tr("创建歌单", ja = "プレイリストを作成", en = "Create playlist", hk = "建立歌單"),
        onDismissRequest = {
            closeKeyboard()
            showSheet = false
        },
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate {
            closeKeyboard()
            showSheet = false
        }
        MiuixIndicationProvider {
            // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
            // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
            Column(modifier = Modifier.fillMaxWidth()) {
                // 与住宅/留言弹窗同款 Miuix TextField 配色（GlassTextField 会按动态取色泛绿）。
                TextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    singleLine = true,
                    label = tr("歌单名称", ja = "プレイリスト名", en = "Playlist name", hk = "歌單名稱"),
                    useLabelAsPlaceholder = true,
                    cornerRadius = 20.dp,
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp)
                        .focusRequester(focusRequester),
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = {
                            closeKeyboard()
                            showSheet = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("创建", ja = "作成", en = "Create", hk = "建立"),
                        modifier = Modifier.weight(1f),
                        onClick = confirmCreate,
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}
