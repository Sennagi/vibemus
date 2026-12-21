package com.sennagiapp.mgaide.ui.home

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
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetTitleInset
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
import androidx.compose.ui.platform.LocalUriHandler

import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
internal fun BiliLiveHomeReminderSheet(
    coverUrl: String?,
    roomId: Long,
    liveStatus: Int,
    playUrl: String?,
    playFallbackUrl: String?,
    autoDismissSignal: Int,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val displayCoverUrl = coverUrl
    val scope = rememberCoroutineScope()
    val revealVideoAlpha = remember(playUrl) { Animatable(0f) }
    val revealBlurAlpha = remember(playUrl) { Animatable(0f) }
    var hasFirstFrame by remember(playUrl) { mutableStateOf(false) }

    TemplateActionSheet(
        title = when (liveStatus) {
            1 -> tr("直播中", ja = "配信中", en = "Live", hk = "直播中")
            2 -> tr("轮播中", ja = "ループ再生中", en = "Replaying", hk = "輪播中")
            else -> tr("未开播", ja = "配信前", en = "Offline", hk = "未開播")
        },
        leftIcon = MgaideIcons.Close,
        rightIcon = Icons.Rounded.Close,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = onDismissRequest,
        showRightButton = false,
        contentTopSpacing = 0.dp,
        bottomPadding = 0.dp
    ) {
        val dismiss = LocalTemplateActionSheetDismiss.current
        LaunchedEffect(autoDismissSignal) {
            if (autoDismissSignal <= 0) return@LaunchedEffect
            dismiss { onDismissRequest() }
        }
        LaunchedEffect(playUrl) {
            hasFirstFrame = false
            revealVideoAlpha.snapTo(0f)
            revealBlurAlpha.snapTo(0f)
        }

        // 2026-12-14 用户口径「没有做初始顶距底距的优化」—— 照已统一的二级弹窗样式
        //（与「使用常识测试」弹窗同一套）：
        //  顶距 = 共享层下发的标题栏顶距（标题栏浮在内容之上、不参与布局，必须由内容自己让）；
        //  底距 = 平板 24dp；手机「状态栏 + 5dp + 24dp」（弹窗整体下移了「状态栏 + 5dp」，
        //        底边被推出屏幕，不补偿的话底距会被这段偏移吃掉）。
        val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
        val titleInset = LocalMgaideSheetTitleInset.current
        val buttonHeight = 56.dp
        // 与左右边距（TemplateActionSheet 的 horizontal 24dp）齐平，同一口径
        val buttonBottomPadding = 24.dp
        val buttonBottomInset = if (isTablet) {
            0.dp
        } else {
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp
        }
        val coverButtonSpacing = 12.dp

        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = buttonHeight + buttonBottomPadding + buttonBottomInset),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(titleInset))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(displayCoverUrl)
                            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                            .addHeader("Referer", "https://live.bilibili.com/")
                            .addHeader("Origin", "https://live.bilibili.com")
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (painter.state) {
                            is coil.compose.AsyncImagePainter.State.Loading -> {
                                MgInfiniteProgressIndicator()
                            }

                            else -> {
                                SubcomposeAsyncImageContent()
                            }
                        }
                    }

                    if (!playUrl.isNullOrBlank() && (liveStatus == 1 || liveStatus == 2)) {
                        BiliLiveVideoPlayer(
                            playUrl = playUrl,
                            fallbackUrl = playFallbackUrl,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = revealVideoAlpha.value },
                            onFirstFrame = {
                                if (hasFirstFrame) return@BiliLiveVideoPlayer
                                hasFirstFrame = true
                                scope.launch {
                                    revealBlurAlpha.snapTo(0f)
                                    revealVideoAlpha.snapTo(0f)
                                    revealBlurAlpha.animateTo(
                                        1f,
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                    )
                                    revealVideoAlpha.animateTo(
                                        1f,
                                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                    )
                                    revealBlurAlpha.animateTo(
                                        0f,
                                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                    )
                                }
                            },
                            onBufferingChanged = {}
                        )
                    } else if (displayCoverUrl.isNullOrBlank()) {
                        MgInfiniteProgressIndicator()
                    }

                    val blurA = revealBlurAlpha.value
                    if (blurA > 0.001f && !displayCoverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(displayCoverUrl)
                                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                                .addHeader("Referer", "https://live.bilibili.com/")
                                .addHeader("Origin", "https://live.bilibili.com")
                                .crossfade(false)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(18.dp)
                                .graphicsLayer { alpha = blurA }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.25f * blurA))
                        )
                    }

                    if (!hasFirstFrame && !playUrl.isNullOrBlank() && (liveStatus == 1 || liveStatus == 2)) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            MgInfiniteProgressIndicator()
                        }
                    }
                }
                Spacer(modifier = Modifier.height(coverButtonSpacing))
            }

            Button(
                onClick = {
                    dismiss {
                        val ok = openBiliLiveRoom(context = context, roomId = roomId)
                        if (!ok) {
                            Toast.makeText(context, tr("未检测到可打开的哔哩哔哩直播入口", ja = "開ける bilibili 配信が見つかりません", en = "No bilibili live entry available", hk = "未偵測到可開啟嘅嗶哩嗶哩直播入口"), Toast.LENGTH_SHORT).show()
                        }
                        onDismissRequest()
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = buttonBottomPadding + buttonBottomInset)
                    .height(buttonHeight),
                colors = ButtonDefaults.buttonColorsPrimary(
                    color = MiuixTheme.colorScheme.primary
                ),
                cornerRadius = 16.dp
            ) {
                Text(
                    text = tr("前往直播间", ja = "配信へ", en = "Go to stream", hk = "前往直播間"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable

internal fun BiliLiveVideoPlayer(
    playUrl: String,
    fallbackUrl: String?,
    modifier: Modifier = Modifier,
    onFirstFrame: () -> Unit,
    onBufferingChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val onFirstFrameState by rememberUpdatedState(newValue = onFirstFrame)
    val onBufferingChangedState by rememberUpdatedState(newValue = onBufferingChanged)
    val userAgent =
        remember {
            "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
        }
    var effectiveUrl by remember(playUrl) { mutableStateOf(playUrl) }
    var firstFrameRendered by remember(effectiveUrl) { mutableStateOf(false) }
    var firstFrameNotified by remember(effectiveUrl) { mutableStateOf(false) }
    val player =
        remember(effectiveUrl) {
            val httpFactory =
                androidx.media3.datasource.DefaultHttpDataSource.Factory()
                    .setUserAgent(userAgent)
                    .setDefaultRequestProperties(
                        mapOf(
                            "Referer" to "http://bilibili.com"
                        )
                    )
            val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
                .setDataSourceFactory(httpFactory)

            val loadControl =
                androidx.media3.exoplayer.DefaultLoadControl.Builder()
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .setBufferDurationsMs(
                        250,
                        2500,
                        80,
                        150
                    )
                    .build()

            androidx.media3.exoplayer.ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .build().apply {
                setMediaItem(androidx.media3.common.MediaItem.fromUri(effectiveUrl))
                setAudioAttributes(
                    androidx.media3.common.AudioAttributes.Builder()
                        .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                        .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false
                )
                volume = 0f
                playWhenReady = true
                prepare()
            }
        }

    DisposableEffect(player) {
        val listener =
            object : androidx.media3.common.Player.Listener {
                override fun onRenderedFirstFrame() {
                    firstFrameRendered = true
                    if (!firstFrameNotified) {
                        firstFrameNotified = true
                        onFirstFrameState()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    onBufferingChangedState(playbackState == androidx.media3.common.Player.STATE_BUFFERING)
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val fb = fallbackUrl
                    if (!firstFrameRendered && !fb.isNullOrBlank() && fb != effectiveUrl) {
                        effectiveUrl = fb
                    }
                }
            }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(effectiveUrl, fallbackUrl) {
        if (firstFrameRendered) return@LaunchedEffect
        val fb = fallbackUrl
        if (!fb.isNullOrBlank() && fb != effectiveUrl) {
            delay(2500)
            if (!firstFrameRendered) {
                effectiveUrl = fb
            }
        }
    }

    // 2026-12-14 用户「动态页的直播画面被渐进式淡化模糊顶栏遮住后显示异常」：
    // PlayerView 默认用 SurfaceView —— 视频画在系统独立合成层上，不在 Compose 图层树里。
    // 顶栏的渐进模糊采不到它的像素，只能抓到周围背景再叠回去，视频被遮住的部分
    // 就成了一块块错位的锯齿硬边。改用裸 TextureView（与 LyricBookActivity 同一做法）：
    // 帧画进 View 自身缓冲，与普通 View 一样参与合成，模糊层就能正确采到画面。
    // media3 1.4.1 的 surface_type 常量是 private、只能走 XML，所以不经 PlayerView。
    // 没有了 PlayerView 的 RESIZE_MODE_ZOOM，这里自己做等比 Zoom：
    // 按视频宽高比放大到铺满容器，溢出部分由外层 clip 裁掉
    var videoAspect by remember { mutableStateOf(0f) }
    DisposableEffect(player) {
        fun apply(vs: androidx.media3.common.VideoSize) {
            if (vs.width > 0 && vs.height > 0) videoAspect = vs.width.toFloat() / vs.height.toFloat()
        }
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) = apply(videoSize)
        }
        player.addListener(listener)
        apply(player.videoSize)
        onDispose { player.removeListener(listener) }
    }
    BoxWithConstraints(modifier = modifier) {
        // 容器宽高比 vs 视频宽高比：取较大的放大倍率，使画面铺满并居中裁切
        val zoom = if (videoAspect > 0f && maxWidth > 0.dp && maxHeight > 0.dp) {
            val boxAspect = with(LocalDensity.current) { maxWidth.toPx() / maxHeight.toPx() }
            if (boxAspect > videoAspect) boxAspect / videoAspect else videoAspect / boxAspect
        } else {
            1f
        }
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                },
            factory = { ctx -> android.view.TextureView(ctx) },
            update = { view -> player.setVideoTextureView(view) },
        )
    }
}
