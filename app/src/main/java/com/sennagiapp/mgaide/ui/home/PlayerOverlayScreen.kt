package com.sennagiapp.mgaide.ui.home

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.animation.core.spring
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.Spring
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.utils.MiuixIndication
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.ui.components.artwork.ArtworkDirectionState
import com.sennagiapp.mgaide.ui.components.artwork.PLAYER_ARTWORK_CONTAINER_EXPANSION
import com.sennagiapp.mgaide.ui.components.artwork.PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS
import com.sennagiapp.mgaide.ui.components.artwork.PlayerArtwork
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBlend
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBitmap
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkDirection
import com.sennagiapp.mgaide.ui.components.artwork.BlurredArtworkBackground
import android.os.Handler
import android.os.Looper
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.content.res.Configuration
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollConfiguration
import com.sennagiapp.mgaide.ui.toolkit.mouseWheelScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import top.yukonga.miuix.kmp.anim.DecelerateEasing
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.components.versionedFileUri
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.FlowingBackground
import com.sennagiapp.mgaide.nav.LocalQueueSheetOpen
import com.sennagiapp.mgaide.nav.LocalPlayerEditRequest
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerScrubbing
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkAnchor
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole
import com.sennagiapp.mgaide.ui.components.playback.PLAYER_SHEET_ARTWORK_REQUEST_SIZE
import com.sennagiapp.mgaide.ui.components.playback.ARTWORK_FLIP_DURATION_MILLIS
import com.sennagiapp.mgaide.ui.components.playback.PLAYER_CARD_SHADOW_ELEVATION
import com.sennagiapp.mgaide.ui.components.playback.playerSheetCardShadowTarget
import com.sennagiapp.mgaide.ui.components.playback.playerSheetFullArtworkVisibility
import com.sennagiapp.mgaide.ui.components.playback.recordPlayerSheetLayer
import com.sennagiapp.mgaide.ui.components.playback.reportFullPlayerArtworkGeometry
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.settings.rememberKaraokeLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberLyricsBlurEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberGlowLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberPlaybackDemoEnabledState
import com.sennagiapp.mgaide.ui.settings.applyPlaybackDemoStyleDefaults
import com.sennagiapp.mgaide.ui.settings.restorePlaybackDemoStyleDefaults
import com.sennagiapp.mgaide.ui.settings.rememberLyricsTranslationEnabledState
import com.sennagiapp.mgaide.ui.settings.ImmersiveLandscapeMode
import com.sennagiapp.mgaide.ui.settings.rememberImmersiveLandscapeModeState
import com.sennagiapp.mgaide.ui.settings.rememberFlowingBackgroundEnabledState
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.ui.settings.PlaybackStyle
import com.sennagiapp.mgaide.ui.settings.rememberAudioSettingsState
import com.sennagiapp.mgaide.ui.settings.PlayerBottomAction
import com.sennagiapp.mgaide.ui.settings.PlayerBottomActionsConfig
import com.sennagiapp.mgaide.ui.settings.rememberPlayerBottomActionsState
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.drawText
import kotlin.math.PI
import kotlin.math.cos
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import kotlin.math.absoluteValue
import kotlin.math.sqrt
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.core.graphics.toColorInt
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.rememberCoroutineScope
import java.net.URL
import com.sennagiapp.mgaide.utils.LrcEntry
import com.sennagiapp.mgaide.utils.LrcWord

import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.app.AlarmManager
import android.app.PendingIntent
import androidx.compose.animation.core.animateIntAsState
import com.sennagiapp.mgaide.ui.home.ShareButtonState
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInteropFilter
import kotlin.math.roundToInt
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString

// 播放页长按歌名/歌手快捷复制：长按震动 + 写入剪贴板 + Toast 提示
private fun copySongFieldToClipboard(
    haptic: HapticFeedback,
    clipboard: ClipboardManager,
    context: Context,
    label: String,
    value: String?
) {
    val text = value?.takeIf { it.isNotBlank() } ?: return
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    clipboard.setText(AnnotatedString(text))
    // label 由调用方传入已本地化的字段名（歌名/歌手），这里只负责拼「复制成功」
    Toast.makeText(
        context,
        tr("${label}复制成功", ja = "${label}をコピーしました", en = "${label} copied", hk = "${label}已複製"),
        Toast.LENGTH_SHORT
    ).show()
}

private fun tryOpenUri(context: Context, uriString: String, packageName: String? = null): Boolean {
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (!packageName.isNullOrBlank()) {
                setPackage(packageName)
            }
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private fun buildBilibiliVideoDeepLink(bvId: String?, bvLink: String?): String? {
    fun normalizeId(raw: String): String? {
        val s = raw.trim().trimEnd('/')
        if (s.isEmpty()) return null
        val lower = s.lowercase(Locale.ROOT)
        if (lower.startsWith("bv")) return s
        if (lower.startsWith("av")) return s.drop(2)
        if (s.all { it.isDigit() }) return s
        return null
    }

    fun extractIdFromLink(url: String): String? {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val segments = uri.pathSegments.orEmpty()
        val videoIndex = segments.indexOfFirst { it.equals("video", ignoreCase = true) }
        val candidate = if (videoIndex >= 0 && videoIndex + 1 < segments.size) segments[videoIndex + 1] else null
        val normalizedCandidate = candidate?.let { normalizeId(it) }
        if (!normalizedCandidate.isNullOrBlank()) return normalizedCandidate

        val bvMatch = Regex("(?i)\\b(BV[0-9A-Za-z]{10,})\\b").find(url)?.groupValues?.getOrNull(1)
        if (!bvMatch.isNullOrBlank()) return bvMatch

        val avMatch = Regex("(?i)\\bav(\\d+)\\b").find(url)?.groupValues?.getOrNull(1)
        if (!avMatch.isNullOrBlank()) return avMatch

        return null
    }

    val id = normalizeId(bvId ?: "") ?: bvLink?.let { extractIdFromLink(it) } ?: return null

    val page: Int? = bvLink
        ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        ?.getQueryParameter("p")
        ?.toIntOrNull()
        ?.takeIf { it >= 2 }
        ?.let { it - 1 }

    val base = "bilibili://video/$id"
    return if (page != null) "$base?page=$page" else base
}

private enum class PlayerPlaylistSheetMode {
    Playlist
}

private fun Modifier.fadingEdge(brush: Brush) = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(brush = brush, blendMode = BlendMode.DstIn)
    }

@Composable
fun ButtonPerimeterProgressBar(
    isVisible: Boolean,
    progress: Float,
    ringColor: Color = Color.White,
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
                CircularProgressIndicator(
                    modifier = Modifier.matchParentSize(),
                    color = ringColor,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                )
            } else {
                CircularProgressIndicator(
                    progress = { animatedProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.matchParentSize(),
                    color = ringColor,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                )
            }
        }
    }
}

/**
 * 播放/暂停图标切换动效（照搬 Melox 最新版 `playerControlIconTransition`）。
 *
 * 节奏是**交错**而不是同时交叉：
 * - 旧图标先动：20ms 后开始 120ms 线性淡出，同时 140ms 缩到 0.5；
 * - 新图标后到：延迟 130ms 才开始，180ms 内从 0.6 放大 + 淡入。
 * 观感是"旧图标先收掉、新图标再长出来"，中间有一小段只有旧图标在缩。
 * `SizeTransform(clip = false)` 保证缩到 0.5 时不被裁切。
 */
internal fun AnimatedContentTransitionScope<*>.playerControlIconTransition() =
    (
        fadeIn(tween(180, delayMillis = 130, easing = LinearOutSlowInEasing)) +
            scaleIn(
                tween(180, delayMillis = 130, easing = LinearOutSlowInEasing),
                initialScale = 0.6f,
            )
        ).togetherWith(
        fadeOut(tween(120, delayMillis = 20, easing = LinearEasing)) +
            scaleOut(tween(140, easing = LinearOutSlowInEasing), targetScale = 0.5f),
    ).using(SizeTransform(clip = false))

/**
 * 播放控制按钮的按压反馈（照搬 Melox `rememberPlayerControlPressFeedback`）：
 * 按下缩到 0.94（100ms 线性出），松开 140ms 弹回。
 * 只在 Initial pass 观察按下状态、不消费事件 —— 真正的点击判定仍由 clickable 负责，
 * 滑出边界或事件被别处消费时立即复位，不会"卡住按住态"。
 */
@Composable
internal fun rememberPlayerControlPressed(): Pair<Modifier, Float> {
    var pressed by remember { mutableStateOf(false) }
    val scale = animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(if (pressed) 100 else 140, easing = LinearOutSlowInEasing),
        label = "playerControlPressScale",
    )
    val modifier = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var cancelled = false
            pressed = true
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Final).changes
                        .firstOrNull { it.id == down.id } ?: break
                    cancelled = cancelled || change.isOutOfBounds(size, extendedTouchPadding) ||
                        (change.isConsumed && change.position != change.previousPosition)
                    pressed = change.pressed && !cancelled
                    if (!change.pressed) break
                }
            } finally {
                pressed = false
            }
        }
    }
    return modifier to scale.value
}

/**
 * 封面左右滑切歌手势 —— 平板下播放界面那一套，2026-10-27 起手机竖屏 / 手机横屏也统一用它。
 *
 * 横向拖动越过宽度 1/4 触发：左滑 = [onPrevious]（上一首），右滑 = [onNext]（下一首）。
 *
 * ⚠️ 手势期间持续消费**所有**指针事件（不止越阈那一刻）——宿主的下拉关闭 draggable 在
 * Initial pass 监听，若横向拖动中有竖直分量漏过去会触发「封面横滑切歌 + 播放界面下滑」
 * 同时发生（2026-10-24 用户反馈）。
 *
 * @param pass 消费事件所处的 pass，默认 [PointerEventPass.Main]（平板口径）。
 * 手机竖屏的封面嵌在「封面 ↔ 歌词」横向 pager 里：pager 的 slop 检测只要拿到未被消费的
 * 横向位移就会带着页面一起滑（切歌与翻页同时发生），所以竖屏必须传
 * [PointerEventPass.Initial]，在 pager 之前先把事件消费掉。
 */
@Composable
private fun rememberCoverTrackSwipeModifier(
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    pass: PointerEventPass = PointerEventPass.Main,
    /**
     * 触发范围收窄到专辑图（2026-10-28 用户反馈"手势切换歌曲的触发范围有点大，
     * 精细到专辑图上"）：传入封面卡边长时，只有落在节点内**居中**的这块正方形
     * 区域里的按下才开始跟踪切歌；区域外的按下（封面四周空白）直接放行，
     * 不消费、不干扰宿主的其他手势（下拉关闭/长按进编辑等）。null = 整个节点。
     */
    artworkSizeDp: Dp? = null,
): Modifier = Modifier.pointerInput(pass, artworkSizeDp) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (artworkSizeDp != null) {
            val artPx = artworkSizeDp.toPx()
            val inside = kotlin.math.abs(down.position.x - size.width / 2f) <= artPx / 2f &&
                kotlin.math.abs(down.position.y - size.height / 2f) <= artPx / 2f
            if (!inside) return@awaitEachGesture
        }
        val downTime = down.uptimeMillis
        var totalDragX = 0f
        var lastX = down.position.x
        var tracking = true
        var horizontal = false // 判定为横滑后全程消费
        var triggered = false
        while (true) {
            val event = awaitPointerEvent(pass)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            // 长按保护（2026-10-26 平板用户反馈：长按进编辑/沉浸时被误判横滑切歌）：
            // 按住超过 400ms 仍未判横滑（<24px）即视为长按成立，本次手势不再
            // 参与横滑判定与消费——之后的手指漂移/抬起横移不会触发上下一首
            if (!horizontal && change.uptimeMillis - downTime > 400L) {
                tracking = false
                break
            }
            if (tracking) {
                totalDragX += change.position.x - lastX
                lastX = change.position.x
                // 主轴判定：横向位移显著大于纵向 → 认定横滑，开始消费
                if (!horizontal && kotlin.math.abs(totalDragX) > 24f) {
                    horizontal = true
                }
            }
            if (horizontal) {
                if (!triggered && kotlin.math.abs(totalDragX) > size.width / 4f) {
                    if (totalDragX < 0f) onPrevious() else onNext()
                    triggered = true
                }
                change.consume()
            } else if (kotlin.math.abs(change.position.y - down.position.y) >
                kotlin.math.abs(totalDragX)
            ) {
                // 纵向为主 → 让给下拉关闭
                tracking = false
            }
            if (!event.changes.any { it.pressed }) break
        }
    }
}

/**
 * 「上一首 / 下一首」按钮（照搬 Melox `PlayerTrackSkipButton`）。
 *
 * 图标由**三角形**和**竖条**两块拼成，点击时各自按 [TrackSkipIconMotion] 的曲线运动：
 * 三角形前冲再缓缓归位；竖条晚 60ms 冲出、走得更远、并用弹簧归位。
 * 两个图层错位运动，观感像"往那个方向推了一把"。
 */
@Composable
private fun MeloxTrackSkipButton(
    direction: Int,
    tint: Color,
    iconSize: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
) {
    val motion = remember { TrackSkipIconMotion() }
    val scope = rememberCoroutineScope()
    var animationJob by remember { mutableStateOf<Job?>(null) }
    val (pressModifier, pressScale) = rememberPlayerControlPressed()
    val next = direction > 0

    Box(
        modifier = Modifier
            .size(touchSize)
            .then(pressModifier)
            .clickable(interactionSource = null, indication = null) {
                onClick()
                animationJob?.cancel()
                animationJob = scope.launch { motion.play() }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(iconSize).graphicsLayer {
                val s = motion.scale.value * pressScale
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            // 三角形：单向位移
            Icon(
                painter = painterResource(
                    if (next) R.drawable.mg_ic_player_next_triangle
                    else R.drawable.mg_ic_player_previous_triangle
                ),
                contentDescription = if (next) "Next" else "Prev",
                tint = tint,
                modifier = Modifier.size(iconSize).graphicsLayer {
                    translationX = direction * TRACK_SKIP_TRIANGLE_TRAVEL * size.width / 24f *
                        motion.triangle.value
                },
            )
            // 竖条：位移 + 高度压缩（从自身中心往两头收）
            Icon(
                painter = painterResource(
                    if (next) R.drawable.mg_ic_player_next_bar
                    else R.drawable.mg_ic_player_previous_bar
                ),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize).graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, TRACK_SKIP_BAR_PIVOT_Y)
                    scaleY = motion.barHeight.value
                    translationX = direction * TRACK_SKIP_BAR_TRAVEL * size.width / 24f *
                        motion.bar.value
                },
            )
        }
    }
}

/**
 * 播放 / 暂停按钮（照搬 Melox `AnimatedPlayPauseButton`）：
 * 图标切换走 [playerControlIconTransition]（淡入淡出 + 0.72 缩放交叉），
 * 外层叠加按压反馈。
 */
@Composable
private fun MeloxPlayPauseButton(
    playing: Boolean,
    tint: Color,
    iconSize: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
) {
    val (pressModifier, pressScale) = rememberPlayerControlPressed()
    // 乐观更新（2026-10-24 用户口径"指哪打哪"）：点击帧图标立即切换，不等 isPlaying
    // 从 MediaController binder 回流（暂停还有 250ms 音量淡出才真正 pause）。
    // 状态流回来且与预期一致时交还控制权；600ms 兜底（播放失败等异常路径回真值）。
    var optimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playing) {
        if (playing == optimisticPlaying) optimisticPlaying = null
    }
    LaunchedEffect(optimisticPlaying) {
        if (optimisticPlaying != null) {
            delay(600)
            optimisticPlaying = null
        }
    }
    val displayPlaying = optimisticPlaying ?: playing
    Box(
        modifier = Modifier
            .size(touchSize)
            .then(pressModifier)
            .clickable(interactionSource = null, indication = null) {
                optimisticPlaying = !(displayPlaying)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            // 按压缩放挂容器（同 Melox AnimatedContent 的 graphicsLayer），
            // 而不是挂每个图标：交叉过渡期间两枚图标同时带着同一个缩放，不会各缩各的
            modifier = Modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            targetState = displayPlaying,
            // 对齐 Melox-ssh 的 playerControlIconTransition（2026-10-26 用户口径：
            // 之前被改成"无延迟 + 0.72 缩放"的快速版，把交错节奏阉割掉了）：
            // 旧图标 20ms 后 120ms 线性淡出 + 140ms 缩到 0.5，新图标延迟 130ms 后
            // 180ms 从 0.6 放大淡入 —— 观感是"旧图标先收掉、新图标再长出来"。
            // 乐观更新保证了图标切换仍然指哪打哪，只是补回这套节奏。
            transitionSpec = { playerControlIconTransition() },
            label = "playPauseIcon",
        ) { isPlayingNow ->
            Icon(
                painter = painterResource(
                    if (isPlayingNow) R.drawable.mg_ic_player_pause else R.drawable.mg_ic_player_play
                ),
                contentDescription = if (isPlayingNow) "Pause" else "Play",
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun BounceIconButton(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val pressEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60, easing = pressEasing)
        } else {
            spring(stiffness = 600f, dampingRatio = 0.6f)
        },
        label = "bounceIconScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed) 0.75f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60, easing = pressEasing)
        } else {
            spring(stiffness = 600f, dampingRatio = 0.6f)
        },
        label = "bounceIconAlpha"
    )

    // 手势协程必须用 Unit 做 key + rememberUpdatedState 取最新回调：
    // 原来写成 `.pointerInput(onClick, onLongClick)`，而调用方几乎都是内联 lambda，
    // 每次重组都是新实例 ⇒ 手势检测被反复取消重启。歌词页这类「进度在推、外层时不时
    // 重组」的位置就会出现点了没反应（2026-11-09 用户「歌词界面那个还是点不了」）。
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { currentOnClick() },
                    // 传 null 表示该按钮没有长按入口（detectTapGestures 的语义）
                    onLongPress = if (currentOnLongClick != null) {
                        { currentOnLongClick?.invoke() }
                    } else null
                )
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * 拖进度条时自动关掉横滑翻页的 pager。
 *
 * 2026-11-05 用户口径："用户拖动进度条的时候，不要触发左右切换页面" —— 进度条自己虽然
 * consume 了 down / 位移，但 pager 的 scrollable 在 Initial pass 就拿到 down、在 Main pass
 * 等 slop，斜拖或快甩时仍会概率性先越过 slop 把事件抢走（表现为拖进度条时翻页）。
 * 这里在 pager 开关上再补一道确定性闸：进度条一按下就置标记，整段拖动期间 userScrollEnabled = false。
 *
 * 单独包一层而不是在 PlayerOverlayScreen 里直接读标记：snapshot 读的组合作用域就是这个小函数，
 * 拖动开始/结束只重组它，不牵动整个播放页（播放页为避免空重组连 progress 都不在顶层收集）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScrubbingAwarePager(
    pagerState: PagerState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    beyondViewportPageCount: Int = 0,
    pageContent: @Composable PagerScope.(page: Int) -> Unit,
) {
    val scrubbing = LocalPlayerScrubbing.current
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = enabled && !scrubbing.value,
        beyondViewportPageCount = beyondViewportPageCount,
        modifier = modifier,
        pageContent = pageContent,
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerOverlayScreen(
    onBack: () -> Unit,
    viewModel: MusicViewModel,
    onOpenMusicActionSheet: () -> Unit = {},
    // 上下拉拖拽/动画过程中禁用左右翻页（播放界面 ↔ 歌词界面），静止铺满时才允许切换
    pagerScrollEnabled: Boolean = true,
    // 展开过渡：背景与内容各自录一层。两者在过渡中的进场节奏不同（背景 0→0.2 先铺满、
    // 内容 0.1→0.6 后淡入），合成到一层里就没法分别控制了。
    sheetState: PlayerSheetTransitionState? = null,
    sheetBackgroundLayer: GraphicsLayer? = null,
    sheetContentLayer: GraphicsLayer? = null,
) {
    val currentSong by viewModel.displaySong.collectAsState()
    // 2026-12-12 用户「切片的歌曲改成不许用户评论」：
    // 曲目属于直播切片时，评论页只读（隐藏悬浮输入条、点评论行不再弹回复框）。
    // 判定直接查 sliceList —— 切片/直播/曲库三份列表都是同一套 visibility 过滤后的
    // MusicItem（MusicLibraryCatalog 里同构生成），同一对象引用即可命中。
    val sliceList by viewModel.sliceList.collectAsState()
    val songIsSlice = remember(currentSong, sliceList) {
        currentSong?.let { song -> sliceList.any { it.sameSongAs(song) } } == true
    }
    val audioState = rememberAudioSettingsState()
    val seekBarMode = audioState.value.seekBarMode

    // 顶层不收集 progress：无人使用却会让整个播放页每 250ms 空重组一次
    // （进度条/时间文本/逐字歌词各自在自己的作用域内订阅）
    val isPlaying by viewModel.isPlaying.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val playMode by viewModel.playModeState.collectAsState()
    val currentPlaylist by viewModel.currentPlaylist.collectAsState()
    
    val downloadState by viewModel.downloadState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val shareState by viewModel.shareState.collectAsState()
    val shareProgress by viewModel.shareProgress.collectAsState()

    val context = LocalContext.current
    val view = LocalView.current

    // ── 底部功能按钮自定义 + 编辑模式（2026-10-25，交互参考 NexioSchedule 的长按编辑） ──
    // 竖屏长按封面进入编辑模式（横屏长按已被沉浸切换占用，见 PlayerControlsView 入口处注释）。
    // 编辑期间改动只落在 bottomActionsEdit 草稿上（各布局分支即时预览），
    // 「完成」/返回键提交到 prefs；非编辑态读取 savedBottomActions（监听 prefs）。
    val savedBottomActions by rememberPlayerBottomActionsState()
    val bottomActionsEdit = remember { PlayerBottomActionsEditState() }
    // 编辑态页面底是铺满全屏的深色 0xFF1A1A1A，四角必须是直角；而播放界面根节点平时按
    // 屏幕圆角裁切，会把这层深色底的角一起裁成圆弧、露出底下的首页
    //（2026-10-30 用户反馈"黑色的编辑状态背景还是能看到圆角"）。
    // 这里把编辑开关同步给宿主，让它在编辑期间撤掉根节点的圆角裁切。
    LaunchedEffect(bottomActionsEdit.active, sheetState) {
        sheetState?.editModeActive = bottomActionsEdit.active
    }
    // item 4（2026-12-04）：编辑页三个弹窗任一展开时，屏蔽 HomeNavigation 整屏
    // 「下拉关闭播放界面」手势 —— 展开期间把 state.editPanelOpen 置 true，
    // 那边的 draggable 随之 disabled（enabled 翻转会重置手势节点、不回调 onDragStopped，
    // 与 scrubbing 同款处理，另外补 cancelDrag 兜底）；弹窗收起/页面退出即复位。
    DisposableEffect(bottomActionsEdit.panel, sheetState) {
        val open = bottomActionsEdit.panel != null
        sheetState?.editPanelOpen = open
        onDispose { if (open) sheetState?.editPanelOpen = false }
    }
    val bottomActions = if (bottomActionsEdit.active) {
        PlayerBottomActionsConfig(bottomActionsEdit.order, bottomActionsEdit.hidden)
    } else savedBottomActions
    // 编辑入口 lambda 必须记忆化：它会作为 key 喂给各入口的 pointerInput，每次重组新建
    // 实例会让长按手势检测器重启 —— 手指按住的 500ms 里只要有一次重组（换行 currentIndex、
    // 播放/暂停…）就整个作废，长按变成"时灵时不灵"。
    val enterBottomActionsEdit: () -> Unit = remember(savedBottomActions, bottomActionsEdit) {
        { if (!bottomActionsEdit.active) bottomActionsEdit.enter(savedBottomActions) }
    }
    // 编辑态返回键 = 与顶栏「返回」同一出口：落盘草稿再退出（2026-11-02 去掉「应用」钮后，
    // 编辑页只有一个退出语义，不能出现「点返回保存、按返回键丢弃」两套行为）。
    //
    // 2026-12-14 用户「设置页里的编辑样式进入的编辑页，触发系统的返回会退外面的页面，
    // 而没有退掉用户看到的编辑页」。
    //
    // 根因是**回调注册顺序**：OnBackPressedDispatcher 按「后添加的已启用回调优先」派发，
    // 而播放浮层只要打开过一次就常驻挂载（fullMounted = hasBeenShown || …），它的返回回调
    // 早在用户进设置页之前就已注册；样式详情页是之后才组合的，导航库为它注册的回调排在更前。
    // 于是编辑态激活时这条回调虽然 enabled，却排在导航之后 —— 返回被导航先消费，
    // pop 掉了样式详情页，编辑页留在原地。
    //
    // 修法：编辑态激活期间用 key 重新进入组合，让这条回调在**激活的那一刻**才添加，
    // 稳定排在导航回调之前；退出编辑态即整体移除，不干扰其它时机的返回顺序。
    key(bottomActionsEdit.active) {
        if (bottomActionsEdit.active) {
            BackHandler(enabled = true) { bottomActionsEdit.commit(context) }
        }
    }

    // 设置-播放样式详情页「编辑样式」：进的就是长按播放界面这一套编辑态。
    // 请求是一次性的（消费后置回 false，避免下次打开播放界面又自动进编辑）。
    // 入口走整屏淡入（sheetState.fadeTransition，见 openFade）：progress 已是铺满态，
    // 这里不再等形变落定 —— "先压暗、等一秒、再模拟长按"就是那条等待造成的。
    val pendingEditRequest = LocalPlayerEditRequest.current
    LaunchedEffect(pendingEditRequest.value) {
        if (!pendingEditRequest.value) return@LaunchedEffect
        if (sheetState != null && !sheetState.fadeTransition) {
            snapshotFlow { sheetState.progress }
                .first { it >= PlayerSheetTransitionState.STILL_HIGH }
        }
        pendingEditRequest.value = false
        if (!bottomActionsEdit.active) bottomActionsEdit.enterStylePreview(savedBottomActions)
    }

    // 演示模式（2026-11-10 用户口径：长按编辑态「背景」按钮开关）：开启后播放界面不播放，
    // 定格在曲库「室内系的TrackMaker」的 2:55 —— 进度条与歌词都停在那一帧，播放键恒为「播放」，
    // 点播放/暂停或用耳机键都不会让进度动。开关持久化在 prefs，所以每次打开播放界面按当前值
    // 进入/退出；关掉即把进入前的歌、队列、进度与播放状态原样接回来。
    // 同时：进入时把外观/背景/功能三面板 + 底部按钮布局临时重置为默认（不动皮肤），
    // 退出时按备份写回用户自定义。
    val playbackDemoEnabled = rememberPlaybackDemoEnabledState()
    val demoStyleSkin = com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current
    LaunchedEffect(playbackDemoEnabled.value) {
        if (playbackDemoEnabled.value) {
            applyPlaybackDemoStyleDefaults(context, demoStyleSkin)
            // 编辑态底部按钮是草稿：一并置默认，否则退出编辑 commit 会把默认布局覆盖回草稿
            if (bottomActionsEdit.active) {
                bottomActionsEdit.seedDraft(PlayerBottomActionsConfig.DEFAULT)
            }
            viewModel.enterPlaybackDemo()
        } else {
            viewModel.exitPlaybackDemo()
            restorePlaybackDemoStyleDefaults(context)
            // 还原自定义后同步草稿，避免退出编辑时 commit 覆盖回默认布局
            if (bottomActionsEdit.active) {
                bottomActionsEdit.seedDraft(savedBottomActions)
            }
        }
    }
    // 播放界面整个卸载（收起浮层）也要退出演示，别让演示曲目留在迷你条上；
    // 同时还原用户自定义样式，避免演示态下关掉播放器后其它页面一直停在默认样式
    //（演示开关仍在，重新打开播放界面会按当前值再次进入并重置）。
    DisposableEffect(Unit) {
        onDispose {
            viewModel.exitPlaybackDemo()
            restorePlaybackDemoStyleDefaults(context)
        }
    }

    // 播放界面的明暗（跟随应用主题模式），同时决定状态栏/导航栏图标颜色
    val isDarkTheme = rememberEffectiveDarkTheme()
    // 播放界面局部深浅模式（2026-10-30 编辑面板「深浅模式」）：跟随/浅色/深色，只作用于
    // 播放界面、播放控件与歌词——比设置里的全局深浅模式更精细的自定义；
    // FOLLOW 时与全局一致。播放界面自身的取色（强调色/渐变/状态栏）都按这档走。
    // ⚠️ 这档**不外传**：迷你条 / 展开-收起过渡容器的玻璃深浅只看全局（见 [rememberGlassDarkSurface]），
    // 从播放界面返回首页后不会因为这里切了浅/深而改变（2026-10-30 用户口径：
    // "过渡态只跟系统和设置里的全局，不跟播放界面的"）。
    val playerIsDark = when (com.sennagiapp.mgaide.ui.settings.rememberPlayerThemeModeState().value) {
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.FOLLOW -> isDarkTheme
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.LIGHT -> false
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.DARK -> true
    }

    // 状态栏外观跟随播放界面明暗：浅色界面用深色图标（light bars），深色界面用白色图标。
    // Use SideEffect to keep it applied even if parent screens also control system bars.
    // ⚠️ 退出时**必须自己还原**（见下方 onDispose）：不能指望 HomeScreen 的 SideEffect 接管 ——
    // 「编辑样式」是从设置-播放样式详情页进来的，下层根本不是 HomeScreen。
    val activity = context as? Activity
    val window = activity?.window

    // 播放界面常亮：根据设置开关控制 FLAG_KEEP_SCREEN_ON
    if (window != null && !view.isInEditMode) {
        SideEffect {
            if (audioState.value.keepScreenOnEnabled) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // ── 「播放界面此刻是不是真的展开着」（2026-12-12 #162 修正，这是本轮状态栏不还原的根因）──
    //
    // 用户口径：「播放界面是深色模式、外面是浅色模式时，关闭播放界面后系统状态栏没有变回
    // 浅色模式，还在跟着播放界面的深色」。
    //
    // 根因**不是**还原值算错，而是**还原根本没被触发**：
    //   · 播放界面自 [PlayerSheetTransitionState.hasBeenShown] 起就**永久常驻**组合树
    //     （为了展开流畅度，见那边的 KDoc），收起时不卸载；
    //   · 于是下面所有 `DisposableEffect { onDispose { ... } }` —— 包括那条「把状态栏
    //     还原成全局明暗」和「把 playerOwnsBars 置回 false」—— **一次都不会执行**；
    //   · 更糟的是 `playerOwnsBars` 因此**恒为 true**：HomeScreen 那道门在第一次打开
    //     播放界面之后就永远关着，它那条 `SideEffect { = !isDarkTheme }` 整段被跳过，
    //     没有任何节点再去写状态栏。状态栏就停在播放页留下的白色图标上。
    //
    // 所以判据要从「在不在组合树里」换成「展开没展开」：目标打开、或过渡尚未归零。
    // sheetState 为 null 的入口（编辑样式页直连）没有过渡语义，按恒展开处理。
    val playerOpen by remember(sheetState) {
        androidx.compose.runtime.derivedStateOf {
            sheetState == null ||
                sheetState.targetOpen ||
                sheetState.progress > PlayerSheetTransitionState.STILL_LOW
        }
    }

    if (window != null && !view.isInEditMode) {
        val controller = WindowCompat.getInsetsController(window, view)
        // 状态栏底色跟随「播放界面局部深浅色」（2026-10-30：跟随/浅色/深色，独立于全局设置），
        // 不随歌曲取色变化；流光背景只在状态栏以下延伸
        val themedStatusBarColor =
            com.sennagiapp.mgaide.ui.theme.playerScopedMiuixSurface(playerIsDark).toArgb()
        // 退出时要还原的"常态"：透明底 + 图标跟随**全局**明暗 —— 与 HomeScreen、各设置页、
        // 主题它们的口径完全一致（它们都写 `!isDarkTheme`），所以还原结果与任一页面自绘的
        // 状态栏逐值相同，不会出现"退回去之后又多刷一次"的跳变。
        // 用 rememberUpdatedState 取最新值：onDispose 里要的是**退出那一刻**的主题，
        // 而不是 DisposableEffect 建立时捕获的那个（用户可能在播放界面里切过深浅）。
        val exitDarkTheme by rememberUpdatedState(isDarkTheme)
        // ⚠️ 2026-12-12：这条 DisposableEffect **只在真正卸载时**才跑，而播放界面自
        // hasBeenShown 之后永久常驻、收起不卸载 —— 所以它**不再是**还原状态栏的主路径，
        // 只作为「整页被移除（换 Activity / 销毁宿主）」时的兜底。主路径见下方 `playerOpen`。
        DisposableEffect(window, view) {
            onDispose {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                controller.isAppearanceLightStatusBars = !exitDarkTheme
                controller.isAppearanceLightNavigationBars = !exitDarkTheme
            }
        }
        // ── 播放界面接管状态栏期间，其它页面必须让位（2026-12-09，2026-12-12 修正）──
        //
        // 用户口径：「系统是浅色模式，播放界面是单独的深色模式时，从 mini 播放器展开后
        // 还是正常的深色模式状态栏，但是切换下一首时又会变回深色模式状态栏了」——
        // 注意他说的是「深色模式状态栏」，即图标变回**深色**（浅色栏）贴在深色播放页上。
        //
        // 根因是**两个写入方打架**：HomeScreen 在播放界面展开后仍原地组合着，它那条
        // `SideEffect { isAppearanceLightStatusBars = !isDarkTheme }` 按**全局**浅色写；
        // 播放页按**局部**深色写。谁最后重组谁赢 —— 切歌会让 HomeScreen 一并重组
        // （currentSong 是它的状态源），于是状态栏被它抢回去。
        //
        // ⚠️ 2026-12-12：原来这里用 `CompositionLocalProvider(... provides true)` 立门，
        // **完全无效** —— 本页与 NavDisplay（HomeScreen 在里面）是兄弟节点，
        // CompositionLocal 只向下传，HomeScreen 读到的永远是默认 false。改成写全局可变状态。
        //
        // ⚠️ 2026-12-12 #162 二次修正：这道门以前靠 DisposableEffect 的 onDispose 复位，
        // 而播放界面**收起时不卸载**（见 hasBeenShown）⇒ onDispose 永不执行 ⇒ 门恒为 true
        // ⇒ HomeScreen 那条写入整段被跳过 ⇒ 关闭播放界面后状态栏停在播放页留下的白色图标。
        // 现改为**跟随 playerOpen**：只有真正展开期间才立门，一收起就立刻让位。
        val playerOwnsBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current
        val restoreDarkTheme by rememberUpdatedState(isDarkTheme)
        DisposableEffect(playerOwnsBars, playerOpen) {
            if (playerOpen) {
                playerOwnsBars.value = true
            } else {
                // 收起那一刻：交还系统栏，并**主动还原一次**成全局口径。
                // 不能只靠下层页面的 SideEffect —— 「编辑样式」的下层是设置页、
                // 可能压根没有写状态栏的节点（2026-11-04 老问题）。
                playerOwnsBars.value = false
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                controller.isAppearanceLightStatusBars = !restoreDarkTheme
                controller.isAppearanceLightNavigationBars = !restoreDarkTheme
            }
            // 卸载兜底：整页被移出组合树时别把门焊死
            onDispose { playerOwnsBars.value = false }
        }
        // 展开期间：每帧/每次深浅变化都写播放页自己的配色。
        // 收起后**完全不写** —— 让位给下层页面（HomeScreen / MineScreen / 各设置页），
        // 避免和它们各自的判据打架导致状态栏闪烁。
        if (playerOpen) {
            SideEffect {
                window.statusBarColor = themedStatusBarColor
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                controller.isAppearanceLightStatusBars = !playerIsDark
                controller.isAppearanceLightNavigationBars = !playerIsDark
            }
        }
    }

    // ── 系统导航栏全程常显（2026-10-27 用户反馈"展开的时候系统导航栏会被收缩"）──
    // 原先编辑态（bottomActionsEdit.active/exiting）会 hide(navigationBars()) 做沉浸，
    // 展开/退出时肉眼就是系统导航栏被收掉 —— 这里彻底不再碰系统栏的显隐与 behavior，
    // 只保留上面那条「图标配色跟随界面明暗」的 SideEffect。
    // 底部内边距照旧走"稳定值"兜底（stableNavBarBottomPadding），作为 insets 短暂归零
    //（转屏/转场重分发）时不让内容往下窜的保险。

    // ── 横竖屏判定（2026-11-26 改为实时窗口尺寸，不再依赖 Configuration.orientation）──
    //
    // 用户反馈「检测的是进入应用那一瞬间来决定，无法中途应用直接旋转就变化」：
    // Configuration.orientation 在播放页已经组合好之后旋转（尤其应用内强制方向、
    // 分屏/小窗切尺寸）不保证重发到本组合，判定会停在打开那一刻。
    //
    // 改成按**当前窗口实际像素尺寸**判：宽 > 高 = 横屏。这个值来自 BoxWithConstraints
    // 的约束，父级一重排就会变（旋转、分屏、小窗、强制方向都覆盖），
    // 分支随之实时切换——不依赖任何一次性快照。
    val configuration = LocalConfiguration.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isActualLandscape = maxWidth > maxHeight
    val useSplitLayout = isActualLandscape
    // 大屏（平板）横屏左控件 + 右歌词并排的唯一判据：**横屏且短边 ≥ 600dp**。
    //
    // 不能用 smallestScreenWidthDp 判「是不是平板」—— 它恒定取设备短边，平板竖屏时
    // 也 ≥600，会把平板竖屏误判成平板横屏分栏（2026-11-26 用户反馈「平板是竖屏是和手机一样，
    // 而不是现在这种和平板横屏一样了」）。平板竖屏就该和手机竖屏同一套 pager。
    //
    // 也不能只看 screenWidthDp ≥ 600 —— 手机横屏的短边（= 窗口高）普遍不到 600，
    // 但长边常常 ≥600，那样会把手机横屏误判成平板。
    // 用「横屏方向下的短边」= 约束高（= maxHeight），既排除了平板竖屏，也排除了手机横屏。
    val isTabletLandscape = isActualLandscape && maxHeight >= 600.dp
    val isWideScreen = isTabletLandscape
    // 小屏横屏（窗口高度 < 480dp，对齐 miuix isLargeScreen 的高度阈值）：
    // 悬浮弹窗（WindowDialog）整体等比缩小，避免矮宽窗体里内容顶满/溢出
    val compactWindowScale = if (configuration.screenHeightDp < 480) {
        (configuration.screenHeightDp / 480f).coerceIn(0.72f, 1f)
    } else 1f
    val compactDialogModifier = if (compactWindowScale < 1f) {
        // 缩放原点取底部中心：小屏 WindowDialog 贴底对齐，缩放后底边与贴底关系不变
        Modifier.graphicsLayer {
            scaleX = compactWindowScale
            scaleY = compactWindowScale
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
    } else Modifier
    // 播放列表弹窗（2026-10-28 搬迁到 NavGraph 外层，允许播放界面以外单独拉起）：
    // 本页按钮只写全局开关，弹窗本体由 NavGraph 层渲染
    val queueSheetOpen = LocalQueueSheetOpen.current
    val density = LocalDensity.current
    var stableStatusBarTopPadding by remember { mutableStateOf(0.dp) }
    // 导航栏高度稳定值：转屏/转场重分发 insets 时短暂归零，仍要用它兜住内边距
    var stableNavBarBottomPadding by remember { mutableStateOf(0.dp) }

    // 稳定值改从 Compose 原生 WindowInsets 记（2026-12-14 用户「播放页的评论弹窗也有
    // 『输入法首次弹回』的问题」，真机坐实根因）：
    // 此前这里用 ViewCompat.setOnApplyWindowInsetsListener(view) 直接挂在 LocalView
    //（= AndroidComposeView）上 —— 那会**覆盖 Compose 内部更新 WindowInsetsHolder 的
    // 监听**，从此 WindowInsets.ime 不再跟系统走：键盘弹出后 Compose 读到的 IME
    // 约 170ms 就归零（系统层 ViewCompat 仍是 999px），所有靠 imePadding 让位的弹层
    // 先让开、再落回键盘底下，表现就是「输入法一升起弹窗就消失」。
    // 稳定值兜底的意图（insets 短暂归零时不跳动）用 snapshotFlow 读原生 inset 即可，不碰 View 层。
    // WindowInsets.* 是 @Composable getter，须在组合期取值再交给 snapshotFlow 观察。
    val composeStatusTop = WindowInsets.statusBars.getTop(density)
    val composeCutoutTop = WindowInsets.displayCutout.getTop(density)
    val composeNavBottom = WindowInsets.navigationBars.getBottom(density)
    LaunchedEffect(isActualLandscape, density) {
        snapshotFlow {
            val topPx = if (isActualLandscape) 0 else maxOf(composeStatusTop, composeCutoutTop)
            topPx to composeNavBottom
        }.collect { (topPx, navBottomPx) ->
            if (topPx > 0) {
                val topDp = with(density) { topPx.toDp() }
                if (topDp > stableStatusBarTopPadding) stableStatusBarTopPadding = topDp
            }
            if (navBottomPx > 0) {
                val navDp = with(density) { navBottomPx.toDp() }
                if (navDp > stableNavBarBottomPadding) stableNavBarBottomPadding = navDp
            }
        }
    }
    // 内边距取 max(稳定值, 当前值)：正常时用当前值（首帧就有），insets 归零时用稳定值（不跳动）
    val navBottomStable = maxOf(
        stableNavBarBottomPadding,
        with(density) { WindowInsets.navigationBars.getBottom(density).toDp() },
    )
    val statusTopStable = maxOf(
        stableStatusBarTopPadding,
        with(density) { WindowInsets.statusBars.getTop(density).toDp() },
    )

    // 2026-12-04 用户「模糊封面不要补丁的，整层照搬 Melox」：原先挂在模糊封面下的
    // 取色渐变底（gradientTop/Bottom + animatedGradient*）与明暗档 alpha / 浅色白纱
    // 已整段删除 —— Melox 的 BLURRED_ARTWORK 分支就是组件自己满强度铺、自带 #242424 兜底。

    // 背景样式：三档（模糊封面 / 取色流光 / 彩色流光），由编辑态「背景」弹窗或
    // 设置-音频的「流光背景」开关写入。
    val playbackStyle by com.sennagiapp.mgaide.ui.settings.rememberPlaybackStyleState()
    // 彩色流光（2026-10-30 新增，照搬 Melox DynamicFlow）：它要的是**封面位图本体**
    // （三层旋转/漂移 + mesh 扭曲 + 高斯模糊），不是取色列表 —— 与下面取色复用同一次
    // 解码结果（allowHardware(false)，DynamicFlow 要 getPixels，硬件位图读不了）。
    // 彩色流光的帧状态提到外层（**全屏共一份**）：竖屏/横屏编辑态的预览 pager 会给每页再组合一份
    // 背景，若每份各建 state，新组合出来的页面拿到的是一张空帧 → 只能从兜底色淡入 400ms，
    // 就是「长按进入编辑时彩色流光闪烁一次」（2026-10-30 用户反馈）。
    // 共享一份 state 由 DynamicFlowBackground 内部用「渲染权」保证只有一个组合点跑 30fps 循环
    //（其余只绘制同一份帧），既不会闪、也不会像直接共享那样双写抖动。
    val dynamicFlowState = com.sennagiapp.mgaide.ui.components.bg.rememberDynamicFlowBackgroundState()
    var flowingColors by remember { mutableStateOf(listOf(Color(0xFFC98BA6), Color(0xFF9E8AC9), Color(0xFF8FB8D9), Color(0xFFD9A08C))) }
    var coverBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // coverBitmap 对应的封面 URL —— **必须与 coverBitmap 成对更新**。
    // 2026-12-04 用户「浅色的模糊背景专辑图对不上，第二首还是上一首打底，后面就乱了」：
    // 背景原先拿 currentSong?.cover 当 cacheKey，而 coverBitmap 是异步解码 ——
    // 换歌瞬间 key 已是新歌、图还是旧歌，BlurredArtworkBackground 的
    // LaunchedEffect(targetLayer.key) 先以新 key 启动并锁死旧图；等图追上来时 key 没变、
    // effect 不重跑，currentLayer 就永久停在旧图。key 与图必须同批变化才不会错位。
    var coverBitmapKey by remember { mutableStateOf("") }
    // 控件强调色：深色模式白色（现状）；浅色模式取色主色的同色相深色（接近黑）
    var playerAccent by remember { mutableStateOf(Color.White) }

    // ── 评论负一屏数据（切歌静默预加载）──
    // 评论页是 pager 第 0 页，默认不被组合，滑过去才发起请求（首屏白等网络）。
    // 把分页状态提到播放页顶层：切歌立即重置并后台加载第一页，滑进去时数据已就绪；
    // 渲染仍是 LazyColumn 懒组合——用户滑到哪才渲染到哪，不会一次性铺完。
    // 竖屏 / 手机横屏两个 pager 共用同一份状态（横竖切换/旋转不重新拉取）。
    // 发表评论弹窗的状态挂在播放页这一层：评论页本身在 pager 里，
    // 弹窗若随它组合就会跟着页面走（点了输入框再翻页，弹窗跑到别的页上）。
    val commentsCompose = remember { PlayerCommentsComposeState() }

    // 评论两个弹窗（发表评论 / 查看回复）与评论页本体对手势的屏蔽统一见下方
    // pager 声明后的 DisposableEffect（要在那里才拿得到三个 pager 状态）。

    // key 带上 playerIsDark（2026-10-30 深浅模式修复→局部主题）：playerAccent（歌词/播放暂停
    // 图标/进度条/底部功能按钮的统一颜色源）在浅色档是封面主色的深调、深色档是白色——
    // 播放界面局部深浅切换必须重取色，否则这些元素全部不动
    LaunchedEffect(currentSong?.cover, playerIsDark) {
        val url = currentSong?.cover
        if (url.isNullOrBlank()) {
            // 空列表 = 交给 FlowingBackground 用它自带的主题兜底色团
            flowingColors = emptyList()
            // 无色可取的封面：彩色流光退到它自己的兜底底色（DynamicFlow 里按明暗给）
            coverBitmap = null
            coverBitmapKey = ""
            playerAccent = if (playerIsDark) Color.White else Color(0xFF1B1B1F)
            return@LaunchedEffect
        }
        runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(512)
                .build()

            val bitmap = withContext(Dispatchers.IO) {
                val result = context.imageLoader.execute(request)
                val drawable = (result as? coil.request.SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable
                drawable?.bitmap
            } ?: return@runCatching

            // 彩色流光用同一份位图（软件位图，512 边；DynamicFlow 内部再缩到 256 做源）
            // key 与图**同批赋值**：模糊背景的 cacheKey 读它，两者必须一起变（见 coverBitmapKey 注释）
            coverBitmap = bitmap
            coverBitmapKey = url

            // ── 单色取色 + 邻近色变奏（2026-10-26 用户口径）──
            // 只从封面里挑**一个**种子色，其余三色由它派生：只动深浅/微饱和，
            // 色相一点不挪。不再跨 swatch 取色 —— vibrant/lightVibrant/muted 的色相
            // 可能天差地别（红跳橙、紫跳蓝），流光就散了。
            // 同一张专辑图在库里可能有多个链接/尺寸（云端原图、下载缓存的 cover.img），
            // 直接喂给 Palette 会因像素分布差异在两个色系间整块翻转 —— 统一走
            // AlbumTones（归一化尺寸 + 按感知哈希缓存），保证同专辑所有歌配色一致。
            val paletteColors = withContext(Dispatchers.Default) {
                com.sennagiapp.mgaide.ui.components.AlbumTones.tonesFor(bitmap, playerIsDark, url)
            }

            flowingColors = paletteColors.map { Color(it) }

            // 控件强调色：浅色模式用取色主色（亮调 vibrant）的同色相深色 ——
            // 饱和度保持浓郁（≥0.45）、明度压到 0.15–0.28（近黑），作拖动条/
            // 图标/文字色；深色模式维持白色（现状）
            playerAccent = if (playerIsDark) {
                Color.White
            } else {
                val accentHsv = FloatArray(3)
                android.graphics.Color.colorToHSV(paletteColors[0], accentHsv)
                accentHsv[1] = (accentHsv[1] * 1.2f).coerceIn(0.45f, 1f)
                accentHsv[2] = (0.05f + 0.26f * accentHsv[2]).coerceIn(0.15f, 0.28f)
                Color(android.graphics.Color.HSVToColor(accentHsv))
            }
        }.onFailure {
            it.printStackTrace()
        }
    }

    // 分层录制的挂载点。合成器接管时两边都让位，由合成器按各自曲线画出来；
    // 没接管时（预热窗口 / 图层还没录好）迷你播放器照常原地绘制 —— 所以录制与"是否原地绘制"
    // 是两件独立的事，后者由 recordPlayerSheetLayer 内部的角色规则决定。
    val backgroundSheetModifier = if (sheetState != null && sheetBackgroundLayer != null) {
        Modifier.recordPlayerSheetLayer(
            state = sheetState,
            layer = sheetBackgroundLayer,
            role = PlayerSheetLayerRole.FULL_BACKGROUND,
        )
    } else {
        Modifier
    }
    val contentSheetModifier = if (sheetState != null && sheetContentLayer != null) {
        Modifier.recordPlayerSheetLayer(
            state = sheetState,
            layer = sheetContentLayer,
            role = PlayerSheetLayerRole.FULL_CONTENT,
        )
    } else {
        Modifier
    }

    // ── 编辑模式（完全复刻 NexioSchedule CustomizeScheduleScreen，2026-10-25）──
    // 预览卡 = 背景+内容整体缩放（cardScaleAnim：进入 1→0.65→0.75、退出 →1），
    // 页面深色底 0xFF1A1A1A 从缩放卡四周露出；编辑控件在非缩放的覆盖层与面板里。
    // 2026-11-18：封面左侧多一屏「评论负一屏」，手指从封面往右滑进入（左滑仍是歌词）。
    // 页序：0 = 评论负一屏 / 1 = 封面控制区 / 2 = 歌词；初始必须停在封面那一页。
    // 平板竖屏走的就是这个 pager（平板横屏另走左右分栏，不受影响）。
    val portraitPagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    // 手机横屏右栏 pager：与竖屏同一套页序（0 = 评论负一屏 / 1 = 控件 / 2 = 歌词），
    // 初始停控件页。提到这一层是为了让编辑面板能驱动它
    //（2026-10-30 用户口径："手机的横屏调整功能时，也要进行页面自动切换，控制区域和歌词之间的切换"）
    // —— 面板里改歌词类设置要自动滑到歌词页，改底部按钮要滑回控制页。
    // 2026-11-26 用户口径「向右滑控制界面进入评论区板块，就像向左滑动后右边出现歌词一样自然」。
    val landscapePagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    // 平板横屏左栏 pager：0 = 评论 / 1 = 歌词（评论在歌词左侧）。
    // 平板横屏不走 editPreviewPagerState（控件与歌词同屏可见，编辑面板不需要翻页）。
    val tabletLyricsPagerState = rememberPagerState(initialPage = 1, pageCount = { 2 })

    val commentsScope = rememberCoroutineScope()
    val biliCommentsState = remember { BiliCommentsState(commentsScope) }
    val neteaseCommentsState = remember { NeteaseCommentsState(commentsScope) }
    // ── 停留评论页时切歌不要刷新评论（2026-12-09）──
    //
    // 用户口径：「在评论页停留但歌曲被切换时，这一页不要变，等到用户离开了这一页
    // 重新进入评论页才刷新成新评论区」。
    //
    // 做法：把「当前该显示的歌曲」记成一个**挂起值**（[pendingCommentsSongKey]）。
    //  · 换歌时：若正停在评论页 → 只记下新 key，不 restart（页面保持原样）；
    //            否则（不在评论页）→ 立即 restart，沿用原有的静默预加载行为。
    //  · 离开评论页（settledPage 不再是 0）且挂起值与当前已加载的不一致 → 此刻才 restart。
    //
    // 三个 pager 的评论页都在下标 0（竖屏/手机横屏是 3 页、平板横屏是 2 页），
    // 所以判据统一写成 settledPage == 0。只在真正静下来时判 —— 快速甩过评论页
    // 不应该触发一次多余的网络请求。
    val commentsSongKey = currentSong?.identityKey()
    // 已加载评论对应的歌曲 key；null = 还没加载过
    var loadedCommentsKey by remember { mutableStateOf<String?>(null) }
    // 停留评论页期间换歌 → 挂起的新 key（null = 没有挂起的）
    var pendingCommentsKey by remember { mutableStateOf<String?>(null) }

    fun restartComments(song: com.sennagiapp.mgaide.data.model.MusicItem?, key: String?) {
        biliCommentsState.restart(
            song?.bvId?.takeIf { it.isNotBlank() } ?: song?.bvLink?.takeIf { it.isNotBlank() },
            BiliAuth.session(context)?.sessData,
        )
        neteaseCommentsState.restart(song?.wyyLink?.takeIf { it.isNotBlank() }, NeteaseAuth.session(context))
        loadedCommentsKey = key
        pendingCommentsKey = null
    }

    // 当前是否停在评论页（三个 pager 的评论页都是下标 0）。
    //
    // ⚠️ 必须用 derivedStateOf 收口：`settledPage` 在滑动过程中会连续变化，直接在本层
    // 读它会让整个播放页跟着每一帧重组（本文件顶部那条「顶层不收集 progress」是同一个教训）。
    // 这里只关心「是不是 0」这个布尔翻转。
    val onCommentsPage by remember {
        androidx.compose.runtime.derivedStateOf {
            portraitPagerState.settledPage == 0 ||
                landscapePagerState.settledPage == 0 ||
                tabletLyricsPagerState.settledPage == 0
        }
    }

    LaunchedEffect(commentsSongKey) {
        if (loadedCommentsKey == null) {
            // 首次：正常加载（不管在不在评论页）
            restartComments(currentSong, commentsSongKey)
            return@LaunchedEffect
        }
        if (commentsSongKey == loadedCommentsKey) {
            // 切回原来那首（比如上一首）：挂起值作废，页面本来就没动过
            pendingCommentsKey = null
            return@LaunchedEffect
        }
        if (onCommentsPage) {
            // 停在评论页 → 只记账，不动页面
            pendingCommentsKey = commentsSongKey
        } else {
            restartComments(currentSong, commentsSongKey)
        }
    }

    // 离开评论页时，把挂起的新评论区补上
    LaunchedEffect(onCommentsPage) {
        if (!onCommentsPage) {
            val pending = pendingCommentsKey ?: return@LaunchedEffect
            if (pending != loadedCommentsKey) {
                restartComments(currentSong, pending)
            }
        }
    }

    // 评论弹窗的「下拉关闭播放界面」屏蔽（2026-12-04 用户第一轮反馈）：
    // 「打开查看xx条回复弹窗和发布评论弹窗的上方空白区域可以下拉触发关闭播放界面的手势」
    // —— 弹窗是就地绘制的普通组合节点，上方空白区域的下拉会穿透到 HomeNavigation 的
    // 整屏 draggable。机制与编辑页三弹窗完全同款（editPanelOpen → 整屏 draggable disabled
    // + cancelDrag 兜底）。
    //
    // ⚠️ 2026-12-09 用户「处于评论区时，任何地方下滑都无法再触发下滑关闭播放界面。改成
    // 只是滑动评论列表时不触发，其他位置（竖屏顶部歌曲控制区、平板左侧正片区）继续触发」：
    // 这里原先还带了 `commentsPageActive` —— 评论页一成为当前页就把整屏手势关掉，
    // 一刀切，顶部控制区和平板左栏跟着一起废了。**评论页本身不再关整屏手势**，
    // 「滑动列表不关闭」改由列表自己吞竖直拖拽实现
    //（见 PlayerCommentsScreen 的 blockSheetVerticalDrag）。
    // 弹窗仍要关：它盖在整页之上，弹窗外空白处的下滑没有别的归属。
    DisposableEffect(
        commentsCompose.sheetOpen, commentsCompose.subReplyItem, sheetState,
    ) {
        val open = commentsCompose.sheetOpen || commentsCompose.subReplyItem != null
        sheetState?.editPanelOpen = open
        onDispose { if (open) sheetState?.editPanelOpen = false }
    }

    // 编辑面板可驱动的预览 pager：竖屏 = portraitPagerState；手机横屏 = landscapePagerState；
    // 平板横屏是左右分栏（控件与歌词同屏可见），没有可翻的页 → null
    val editPreviewPagerState: androidx.compose.foundation.pager.PagerState? = when {
        !useSplitLayout -> portraitPagerState
        !isWideScreen -> landscapePagerState
        else -> null
    }
    // 编辑态（进入 or 退场动画中）
    val editCardMode = bottomActionsEdit.active || bottomActionsEdit.exiting

    // ── 背景自驱动动画的唯一开关 ──
    // 这里同时覆盖两件事，都由过渡状态算出来，播放页只读这一个布尔：
    //   ① **形变相位冻结**（8.6.684）：过渡窗口里 `needsLayers` 恒为 true，凡每帧改绘制状态
    //      的东西（流光色团相位 / 彩色流光 30fps 帧循环 / 模糊封面 Ken Burns）都会让播放
    //      界面根节点每帧失效 → 背景 + 内容两块整屏离屏图层每帧重录，与弹簧动画抢主线程。
    //   ② **收起态冻结**（8.6.685）：宿主首次打开后永久常驻（对齐 Melox 的 hasBeenShown），
    //      收起态也在组合树里，这些 30/60fps 循环不拦就会在看不见的地方一直跑，
    //      耗电、发热、首页滑动变卡 —— 正是当初"常驻代价高"那条顾虑的实体所在。
    //
    // `visibleAtRest = progress >= STILL_HIGH && !isDragging` 一条判据同时满足两者：
    // 收起态（progress=0）为假、过渡中为假、只有铺满且静止才为真。
    // 无 sheetState 时（脱离过渡单独用本页）退回"常开"，保持旧行为。
    //
    // derivedStateOf 收口：progress 每帧在变，这里只关心布尔翻转，避免整页每帧重组。
    val backdropAnimated by remember(sheetState) {
        androidx.compose.runtime.derivedStateOf {
            if (sheetState == null) true else sheetState.visibleAtRestState.value
        }
    }

    // 竖屏编辑态：预览 pager 的**每一页各自**缩放成一张卡（2026-10-26 用户口径：
    // "屏幕右侧还有个隐形屏，它的动画是给那个隐形屏的"）—— 缩放中心必须是本页中心，
    // 所以缩放层要下放到页内；整卡层这时保持 1。横屏没有 pager，仍走整卡缩放。
    val perPageEditCard = editCardMode && !useSplitLayout
    // 顶部按钮按用户口径改实色（不做玻璃），backdrop 机制整体移除
    // 面板开合时预览卡整体上移 90dp（复刻 sheetOffsetY=-90dp），顶栏随 buttonAlpha 淡出
    val editSheetLift by animateFloatAsState(
        targetValue = if (bottomActionsEdit.panel != null) 1f else 0f,
        animationSpec = if (bottomActionsEdit.panel != null) {
            tween(400, easing = CubicBezierEasing(0.3f, 0.5f, 0.2f, 1.0f))
        } else {
            tween(350, easing = EditEasing)
        },
        label = "editSheetLift",
    )
    // 编辑稳态缩放：平板 0.60、手机竖屏 0.75；手机横屏 0.55（2026-10-30 用户口径
    // "特殊优化一下手机横屏下的编辑，画面可以更小一点" —— 右侧还要留给面板抽屉）
    // 与「编辑样式」的下沉页共用同一档（见 playerEditSteadyScale）
    val isPhoneLandscapeEdit = !isWideScreen && useSplitLayout
    val editSteadyScale = playerEditSteadyScale(
        isWideScreen = isWideScreen,
        isPhoneLandscape = isPhoneLandscapeEdit,
    )
    // 预览卡圆角 = 屏幕圆角 × 缩放（复刻 ContinuousRoundedRectangle(screenRadiusDp * cardScale)）
    val editDensity = LocalDensity.current
    val editScreenCornerDp = sheetState?.screenCornerRadius?.takeIf { it > 0f }
        ?.let { with(editDensity) { it.toDp() } } ?: 28.dp
    // 黑胶回正（2026-10-30 用户口径"进入编辑状态时，黑胶主题的旋转封面要自动回正，
    // 退出编辑状态才继续旋转"）：进编辑态冻结旋转驱动并把盘面就近停正；退出解冻续转
    LaunchedEffect(bottomActionsEdit.active) {
        if (bottomActionsEdit.active) {
            com.sennagiapp.mgaide.ui.player.VinylRotation.frozen = true
            com.sennagiapp.mgaide.ui.player.settleVinylUpright()
        } else {
            com.sennagiapp.mgaide.ui.player.VinylRotation.frozen = false
        }
    }
    // 进入/退出编排（复刻 420-526 行：工具行延迟 200ms、标题延迟 100ms，统一缓动）
    LaunchedEffect(bottomActionsEdit.active) {
        val st = bottomActionsEdit
        if (st.active) {
            if (st.stylePreviewEntry) {
                // 「编辑样式」入口：整屏此刻正在淡入，第一眼就必须是缩小后的编辑态 ——
                // 不飞入、不延迟，收缩与淡入同拍走完（长按那套 150ms 起缩 + 260ms 起飞是给
                // 全屏铺满后展示用的，用在这里就是"淡入后还要再等一段才开始缩小"）
                st.backdropVisible = true
                st.cutoutActive = true
                // 标题与长按入口保持一致：恒不显示（普通入口只归 0、从不升 1）
                st.titleAlpha.snapTo(0f)
                st.chromeAlpha.snapTo(1f)
                st.buttonScale.snapTo(1f)
                st.toolAlpha.snapTo(1f)
                st.toolOffsetY.snapTo(0f)
                st.toolBlur.snapTo(0f)
                st.cardScale.snapTo(1f)
                st.cutoutOffsetY.snapTo(0f)
                // 2026-12-05 用户「样式详情页点编辑样式进入的编辑状态会有两层的收缩，修到一层，
                // 对比播放界面长按时的异同」：竖屏（!useSplitLayout）缩放层在**页内**
                //（perPageEditCard：每页各自的 pageScale 动画，整卡层恒 1），这里再把整卡层
                // 缩到 editSteadyScale 就叠成 0.75 × 0.75 的双层收缩 —— 长按入口没这个问题
                // 是因为普通入口的整卡层在竖屏从不缩放。所以整卡层只在横屏（useSplitLayout，
                // 页内缩放不生效）才走收缩动画，竖屏保持 1 交给页内。
                coroutineScope {
                    launch {
                        if (useSplitLayout) {
                            st.cardScale.animateTo(editSteadyScale, tween(320, easing = EditEasing))
                        }
                    }
                    launch { st.cutoutOffsetY.animateTo(-10f, tween(320, easing = EditEasing)) }
                }
                return@LaunchedEffect
            }
            st.backdropVisible = true
            st.cutoutActive = false
            st.cardScale.snapTo(1f)
            st.titleAlpha.snapTo(0f)
            st.toolAlpha.snapTo(0f)
            st.toolOffsetY.snapTo(80f)
            st.toolBlur.snapTo(8f)
            st.cutoutOffsetY.snapTo(0f)
            st.chromeAlpha.snapTo(1f)
            st.buttonScale.snapTo(1.5f)
            coroutineScope {
                // 顶栏飞入（buttonScaleAnim：1.5→1，屏幕中心 pivot）。必须**等界面开始收缩**
                // 再入场（2026-10-27 用户反馈"按钮入场太快了，界面还没来得及缩小"）：
                // 卡片 150ms 起缩，按钮 260ms 起飞，落在收缩的后半程，缩放/飞入才看得出先后。
                launch {
                    delay(260)
                    st.buttonScale.animateTo(1f, tween(400, easing = EditEasing))
                }
                // 可见收缩为**单调一次** 1→0.75：参考项目页面内部的两段式（0.65 中间态）
                // 发生在不透明快照遮罩后面不可见，用户看到的只有遮罩开始时的单调收缩
                //（enterCustomizePage：coverScale 1→0.75）
                launch {
                    delay(150)
                    st.cutoutActive = true
                    launch { st.cardScale.animateTo(editSteadyScale, tween(320, easing = EditEasing)) }
                    // 复刻 cutoutOffsetY：开洞时卡片上移 10dp（退出时在 else 分支归 0）
                    launch { st.cutoutOffsetY.animateTo(-10f, tween(320, easing = EditEasing)) }
                }
                // 底部工具行：同样等界面收缩铺开再入场（2026-10-27 用户反馈"底部的按钮
                // 还是快了"）：比顶栏按钮晚 30ms 起步（复刻参考项目里工具行晚于顶栏的错峰），
                // 遮罩揭示后随工具行淡入/上移/去模糊一起揭示。
                launch {
                    delay(290)
                    coroutineScope {
                        launch { st.toolAlpha.animateTo(1f, tween(350, easing = EditEasing)) }
                        launch { st.toolOffsetY.animateTo(0f, tween(350, easing = EditEasing)) }
                        launch { st.toolBlur.animateTo(0f, tween(350, easing = EditEasing)) }
                    }
                }
            }
        } else {
            // 退出（复刻 isExiting 编排）：按钮飞出（1→1.5）+ 整层淡出 + 工具收场 + 卡片放大回全屏
            st.cutoutActive = false
            st.panel = null
            st.exiting = true
            if (st.stylePreviewEntry) {
                // 「编辑样式」出口：**快速放大**（退出编辑）与整屏淡出同时进行 ——
                // 先缩回全屏再关会多出一段"明显不是要离开"的画面；反过来先淡出再缩，
                // 又看不到退出编辑那一下。两件事同拍，用户看到的是一次连贯的退回。
                sheetState?.closeFade()
                coroutineScope {
                    launch { st.titleAlpha.animateTo(0f, tween(150)) }
                    launch { st.chromeAlpha.animateTo(0f, tween(180)) }
                    launch {
                        coroutineScope {
                            launch { st.cardScale.animateTo(1f, tween(260, easing = EditEasing)) }
                            launch { st.cutoutOffsetY.animateTo(0f, tween(260, easing = EditEasing)) }
                        }
                    }
                }
                st.backdropVisible = false
                st.exiting = false
                st.endStylePreview()
                return@LaunchedEffect
            }
            coroutineScope {
                launch { st.titleAlpha.animateTo(0f, tween(150)) }
                launch { st.chromeAlpha.animateTo(0f, tween(400, easing = EditEasing)) }
                launch { st.buttonScale.animateTo(1.5f, tween(500, easing = EditEasing)) }
                launch {
                    coroutineScope {
                        launch { st.toolAlpha.animateTo(0f, tween(300, easing = EditEasing)) }
                        launch { st.toolOffsetY.animateTo(80f, tween(300, easing = EditEasing)) }
                        launch { st.toolBlur.animateTo(8f, tween(300, easing = EditEasing)) }
                        launch { st.cutoutOffsetY.animateTo(0f, tween(400, easing = EditEasing)) }
                    }
                }
                launch {
                    st.cardScale.animateTo(1f, tween(500, easing = EditEasing))
                    st.backdropVisible = false
                    st.exiting = false
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // ── 彩色流光「帧生产者」：始终组合、只产帧不绘制（2026-11-05 用户反馈
        // 「第三样式还是有问题，如果没有选过去的话还是灰色的一块在预览。选择之后收起背景弹窗
        // 它才显示对应颜色」的根治）──
        // 根因：DynamicFlowBackground 的 30fps 渲染循环只由「共享 state 的渲染权持有者」跑，
        // 而渲染权归最先组合的那个实例。整屏背景走 Crossfade 按当前档渲染，当前档不是
        // COLOR_FLOW 时整屏与编辑态每页都不组合 DynamicFlowBackground；此时唯一可能的组合点
        // 是背景弹窗横滑列表里的 COLOR_FLOW 预览卡，但它在 LazyRow 中只组合可见项、还会随
        // 横滑反复进出组合，渲染权拿不稳、400ms 淡入被反复重启，共享 state 里始终没有帧，
        // 预览只能露出兜底灰 0xFF242424。切到 COLOR_FLOW 后整屏虽开始组合，也只是「只读帧」；
        // 要等收起弹窗、预览卡被销毁释放渲染权，整屏才接管按全屏尺寸出图，颜色才出现。
        // 改法：这里恒为最先组合的实例 ⇒ 恒定持有渲染权，按全屏尺寸产出同一份帧；整屏
        // Crossfade、编辑态每页、弹窗预览卡都只读这一帧并等比铺满。于是未选中 COLOR_FLOW 时
        // 预览也有对应颜色且同步流动，切档与收起弹窗都不再发生渲染权易主。
        com.sennagiapp.mgaide.ui.components.bg.DynamicFlowBackground(
            state = dynamicFlowState,
            artwork = coverBitmap,
            // 只在 COLOR_FLOW 正在显示或编辑态（背景弹窗/编辑预览可能出现）推进 30fps；
            // 其余时候循环停在等待分支不空转，但初始那一帧始终备好，打开弹窗即有色。
            //
            // ⚠️ 形变相位（展开/收起中）必须停：这条循环每 33ms 发布一张新位图，
            // 每张都会让背景层失效 → 整屏离屏图层重录，与展开动画抢主线程
            //（2026-12-08「展开一顿一顿 / 背景层像同时在加载」的实体来源，
            // 详见 PlayerSheetTransitionState.morphingState）。
            animate = (playbackStyle == PlaybackStyle.COLOR_FLOW || editCardMode) && backdropAnimated,
            modifier = Modifier.fillMaxSize().drawWithContent { },
            dark = playerIsDark,
        )

        // ── 三档材质的「实机渲染」定义 ──
        // 必须放在缩放卡 Box **之外**：编辑面板「背景」弹窗在缩放卡层之外，也要拿到这份渲染。
        // 取色流光 / 彩色流光仍跟随「播放界面局部深浅色」（2026-10-30 用户反馈：长按编辑里的
        // 深浅模式切换只改了字和控件，播放界面的背景没跟着变）；模糊封面按 Melox 口径不跟明暗，
        // 位图自带两层 0x4D000000 压暗、满强度铺 —— 后挂的 backdropCoverAlpha /
        // backdropLiftAlpha 白纱已随「不要补丁」口径整段删除。
        /**
         * 三档背景材质的「实机渲染」单一事实源：播放页整屏背景（下面缩放卡层里的
         * playerBackdrop 按当前档调用）与编辑面板「背景」弹窗预览列表里的预览卡
         * （各自指定档位）都走这里。预览直接用当前播放歌曲的封面 / 取色 / 播放页明暗档，
         * 是缩小的实机画面，不是另画的静态示意图（2026-11-05 用户口径："实时展示每个样式的
         * 目前使用情况，相当于做一个实机运行的预览放在下面，而且是匹配正在播放的歌曲的"；
         * 后续补充："彩色流光在弹窗里的预览和实际的不一样…流动效果也要在里面显示"）。
         */
        val backdropForStyle: @Composable (PlaybackStyle, Modifier) -> Unit = { style, styleModifier ->
            // 形变相位（展开/收起中）冻结自驱动背景动画。
            //
            // 编辑态例外：长按编辑的预览卡与背景弹窗要求"实时展示流动效果"（2026-11-05 口径），
            // 那时 progress 本来就已落定在铺满端、sheetMorphing 为 false，两者不冲突；
            // 这里再显式放行一层，避免"编辑态期间恰好有过渡"时预览卡被冻住。
            val morphFreeze = !backdropAnimated && !editCardMode
            when (style) {
                PlaybackStyle.COLOR_FLOW -> {
                    // ── 彩色流光（照搬 Melox DynamicFlow）──
                    // Melox 的绘制是**软件 Canvas**：三层封面（2.5× 饱和）各自旋转/漂移 →
                    // 5×5 mesh 扭曲 → 两次 wash 叠色 → 高斯模糊 → 与上一帧 25% 混合，
                    // 30fps 输出一张位图，再由 Canvas 铺满。所以它比取色流光「彩」且「大块流动」。
                    // 与播放页局部深浅同一个 dark 档：Melox 内部按 dark 决定兜底色与提亮 scrim。
                    com.sennagiapp.mgaide.ui.components.bg.DynamicFlowBackground(
                        // state 是**整屏共用的一份**（见上方 dynamicFlowState 的声明）；渲染权
                        // 恒由本 Box 开头那份「只产帧不绘制」的帧生产者持有，因此这里与编辑态
                        // 每页、背景弹窗预览卡都只是「只读帧」的绘制点：同一帧、同一时刻、按各自
                        // 尺寸等比铺满，既不会双写抖动，也不会拿空帧从兜底色淡入闪烁。
                        // 2026-11-05：非渲染权持有者不再按自己的小尺寸 prepareViewport 重采样
                        // 共享帧（那会让预览与整屏互相改写 frameViewportSize、画面不一致）。
                        // 帧生产者始终有帧，所以 COLOR_FLOW 未被选中时弹窗预览也有颜色且流动。
                        state = dynamicFlowState,
                        artwork = coverBitmap,
                        // 只有一个渲染者，编辑态也没必要再定格：预览卡直接跟着流动
                        //（原先定格是因为三份实例各跑一个 30fps 软件渲染会拖慢缩放/拖拽动画）
                        // 形变相位除外 —— 理由见本 lambda 开头 morphFreeze
                        animate = !morphFreeze,
                        modifier = styleModifier,
                        dark = playerIsDark,
                    )
                }
                PlaybackStyle.FLOWING -> {
                    // 取色流光背景：AGSL 四色团漂移（低版本退化为取色渐变）
                    // isDark 必须传播放页自己的明暗档（不是全局主题），否则深色全局下选「浅色」
                    // 时色团仍按深色调味，背景不会变亮
                    FlowingBackground(
                        colors = flowingColors,
                        modifier = styleModifier,
                        // 预览卡里也要跑 60fps 色团漂移（2026-11-05 用户口径：
                        // "流动效果也要在里面显示"），不能像编辑态预览那样定格
                        // 形变相位例外：色团每帧漂移会让整屏背景图层每帧重录，见 morphFreeze
                        playing = !morphFreeze,
                        isDark = playerIsDark,
                    )
                }
                else -> {
                    // 模糊封面 —— 2026-12-04 用户「你没有根上处理换成 Melox 的，我不要补丁的」：
                    // 与 Melox FullPlayerScreen 的 BLURRED_ARTWORK 分支**一一对应**，一个外挂层都不留：
                    //   · 没有取色渐变底（Melox 那边 BLURRED_ARTWORK 就只有组件自己）
                    //   · 没有明暗档 alpha（压暗/提亮全烘进位图）
                    //   · 没有外挂白纱（浅色档的白覆盖也在组件里）
                    // 配方全在组件内部：128px 中心方裁 + 饱和 + 压暗/提亮 + 3-pass 盒式模糊
                    // radius 25 烘进位图，Ken Burns 12s 段推进，换歌 400ms weighted crossfade；
                    // 模糊比例与尺寸无关，预览小卡与整屏同款。
                    //
                    // 深浅两档（2026-12-04 用户「Melox 没做浅色，我希望你做一个」）：
                    // Melox 原版只有黑压暗一套，浅色档是本项目自加 —— 走白覆盖提亮 +
                    // #F2F2F2 兜底，dark 必须传播放页自己的明暗档（不是全局主题），
                    // 否则深色全局下选「浅色」时背景不会变亮。
                    BlurredArtworkBackground(
                        source = coverBitmap,
                        // 用与 coverBitmap 同批更新的 key，**不能用 currentSong?.cover** ——
                        // 那个立刻变新、图异步追，key 先行会把旧图锁死（见 coverBitmapKey 注释）
                        cacheKey = coverBitmapKey,
                        dark = playerIsDark,
                        // 与取色流光 / 彩色流光同口径：预览卡是实机运行、整屏也恒动
                        //（Melox 原版跟 isPlaying，这里三档统一恒动）。
                        // 形变相位例外：Ken Burns 每帧推进位移同样会触发整屏重录，见 morphFreeze
                        animate = !morphFreeze,
                        animateArtworkTransition = true,
                        modifier = styleModifier,
                    )
                }
            }
        }
        // 编辑页底色：恒为原本的深色 0xFF1A1A1A，不跟随深浅模式切换（2026-10-29 用户口径：
        // 深浅模式不影响编辑页背景，保持原本深色）。缩放卡四周露出的就是这个底。
        if (bottomActionsEdit.backdropVisible) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A1A1A)))
        }
        // 预览卡：背景+内容整体缩放；面板打开时上移 90dp（复刻 cutoutOffsetY+sheetOffsetY）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // 竖屏编辑态：整卡层不缩放（每页各自缩在自己的舞台上）
                    val scale = if (perPageEditCard) 1f else bottomActionsEdit.cardScale.value
                    scaleX = scale
                    scaleY = scale
                    // 复刻卡片垂直偏移（766-768 行）：基准 2.8% 屏高 + 开洞 -10dp + 面板 -90dp，
                    // 整体随缩放进度衰减 —— scale 回到 1 时偏移必然归零（否则铺满态整体上移）
                    val scaleProg = ((scale - editSteadyScale) / (1f - editSteadyScale)).coerceIn(0f, 1f)
                    // 手机横屏：面板从**右侧**滑出，让位改走横向（不再上移 90dp）
                    val sheetLiftY = if (isPhoneLandscapeEdit) 0f else -90.dp.toPx() * editSheetLift
                    val baseOffsetY = size.height * 0.028f +
                        bottomActionsEdit.cutoutOffsetY.value.dp.toPx() +
                        sheetLiftY
                    translationY = baseOffsetY * (1f - scaleProg)
                    // 手机横屏：抽屉占屏宽 rightRatio（= 右栏权重占比），预览卡左移到剩余区域
                    // (1 - rightRatio) 的中心。可用区中心在 (1 - rightRatio)/2，屏幕中心 1/2，
                    // 故左移 rightRatio/2 屏宽 —— 抽屉宽度一变这里必须跟着变，两边同源取值。
                    translationX = if (isPhoneLandscapeEdit) {
                        -size.width * (PHONE_LANDSCAPE_RIGHT_WEIGHT / PHONE_LANDSCAPE_WEIGHT_SUM / 2f) *
                            editSheetLift
                    } else 0f
                    // 预览卡圆角 = 屏幕圆角 × 当前缩放（复刻 ContinuousRoundedRectangle(screenRadiusDp * cardScale)）：
                    // 卡片缩到中心后**保持圆角**（2026-10-30 用户二次澄清："黑色那个背景的
                    // 角落保持直角，播放界面缩到中心变小后要保持圆角"——直角说的是卡外的
                    // 深色底，卡片本体要圆角）。
                    if (scale < 0.999f) {
                        shape = RoundedCornerShape(editScreenCornerDp * scale)
                        clip = true
                        shadowElevation = 12.dp.toPx()
                    } else {
                        // 退出编辑回到铺满：必须显式复位（graphicsLayer 会保留上一次的 shape/clip）
                        shape = RectangleShape
                        clip = false
                        shadowElevation = 0f
                    }
                }
        ) {
        // 背景层：底色 / 流光 / 模糊封面。单独一层，因为它要在迷你播放器淡出之前就把
        // 容器铺满（见 playerSheetBackgroundAlpha），先有底再露内容才不会闪出下层列表。
        //
        // 竖屏编辑态例外：这时背景要由预览 pager 的**每一页各自**画一份 —— 每页是一张
        // 独立的圆角卡（右侧那页就是"隐形屏"里那张），背景必须跟着它一起缩放，
        // 否则卡外露出的还是整屏背景，而不是编辑页的深色底。
        // 三档材质的实际渲染（含明暗档的模糊封面/提亮纱）见外层 backdropForStyle。
        val playerBackdrop: @Composable (Modifier) -> Unit = { backdropModifier ->
            Box(modifier = backdropModifier) {
                // 三档材质之间淡入淡出（2026-10-30 用户口径："3 个材质切换时做淡入淡出切换处理"）。
                // 原先 if / else if / else 是瞬时替换，从模糊封面跳到彩色流光那一帧是硬切。
                // Crossfade 首次组合不播动画（只渲染当前档），所以进播放页、进编辑态都不会多出一次淡入。
                Crossfade(
                    targetState = playbackStyle,
                    animationSpec = tween(420),
                    label = "backdropStyleCrossfade",
                ) { style ->
                    backdropForStyle(style, Modifier.fillMaxSize())
                }
            }
        }
        // 始终组合、编辑态只是不绘制：退出编辑时外层背景已经备好，
        // 不会因为"重新组合 → 重新解码/模糊"而在返回那一帧闪一下
        playerBackdrop(
            Modifier
                .fillMaxSize()
                .then(backgroundSheetModifier)
                .drawWithContent { if (!perPageEditCard) drawContent() }
        )
        
        // 横屏才分栏。手机横屏：左专辑图 + 右横滑（评论/控件/歌词）；
        // 平板横屏：左右并排（左控件 + 右歌词），与本条互斥，走下面的 else if 分支。
        // 平板竖屏走最后那个 else（和手机竖屏同一套 pager）。
        // ⚠️ 外层只判 useSplitLayout（横屏才分栏）：手机横屏的「左封面 + 右横滑」分支在
        // Column 内部的 else 里。8.6.434 曾把外层错改成 useSplitLayout && isWideScreen，
        // 手机横屏因此掉进竖屏 pager 分支——这就是「怎么改都没变化」的根因（2026-11-26）。
        if (useSplitLayout) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(contentSheetModifier)
                    // 横屏本来就是 edge-to-edge（状态栏安全区在分栏内部各自处理）；
                    // 底部用稳定值：insets 短暂归零时也不跳动
                    .padding(bottom = navBottomStable)
            ) {
            
                // Top Bar
                Spacer(modifier = Modifier.height(12.dp)) 
            
                if (isWideScreen) {
                    // 大屏（平板）横屏：分栏布局（左控件 + 右歌词）。
                    // 双击专辑图进入/退出沉浸模式：沉浸下左侧只剩大专辑图 + 底部歌名/艺术家；
                    // 再双击变回完整控件布局。歌词栏两种状态下都固定占右 1/2，不做左右平移。
                    // 沉浸态存在 ViewModel 里而不是组件内 rememberSaveable：
                    // 播放界面是「过渡归零即卸载」的（FullScreenPlayerOverlay 按 mounted 判断），
                    // 组件内状态会随卸载丢失 —— 那样下拉/返回关闭播放界面后再打开就得重新双击触发。
                    val immersiveLandscape by viewModel.immersiveLandscapeState.collectAsState()
                    // 沉浸模式（2026-11-17 用户要求：只在平板横屏编辑页的外观面板切换）：
                    // 自动 = 空闲 5 秒进入、单击专辑图退出；手动 = 长按进出（旧行为，默认）；
                    // 永久 = 始终保持沉浸。自动进入是**本次打开播放界面**的瞬态标志，不落盘。
                    val immersiveMode by rememberImmersiveLandscapeModeState()
                    var autoImmersive by remember { mutableStateOf(false) }
                    // 空闲计时：任何一次触摸 / 换歌 / 暂停 / 退出沉浸都算「操作」，重置 5 秒。
                    // 2026-11-17 用户反馈「没有操作就要自动变回沉浸呀，我刚刚从沉浸点了点专辑图
                    // 自动退出……不会再自动进去沉浸了」—— 单击退出后同样重新计时，
                    // 放着不动 5 秒会再进沉浸，不再「本次播放永久不再自动进入」。
                    var immersiveIdleTick by remember { mutableIntStateOf(0) }
                    val immersiveActive = when (immersiveMode) {
                        ImmersiveLandscapeMode.PERMANENT -> true
                        ImmersiveLandscapeMode.AUTO -> autoImmersive
                        ImmersiveLandscapeMode.MANUAL -> immersiveLandscape
                    }
                    LaunchedEffect(
                        immersiveMode,
                        autoImmersive,
                        isPlaying,
                        currentSong?.stableKey(),
                        bottomActionsEdit.active,
                        queueSheetOpen.value,
                        immersiveIdleTick,
                    ) {
                        // 编辑/队列展开、暂停、已在沉浸态：不计时
                        if (immersiveMode != ImmersiveLandscapeMode.AUTO || autoImmersive ||
                            !isPlaying || bottomActionsEdit.active || queueSheetOpen.value
                        ) {
                            return@LaunchedEffect
                        }
                        kotlinx.coroutines.delay(5_000L)
                        autoImmersive = true
                    }
                    // 刻意不再「转竖屏/手机横屏自动退出沉浸」：沉浸分支只在「横屏且大屏」下渲染，
                    // 竖屏/手机横屏本来就走不到这里，没有任何视觉影响；留着这条重置反而会让
                    // 「平板竖屏打开过 App」把内存态清零（盘上却还是 true），出现"有时保持有时不保持"。
                    // 现在沉浸态只由用户双击封面切换（并落盘），跨转屏/重开播放界面/重开 App 都保持。
                    // ⚠️ 横屏是 edge-to-edge（上面 Column 在 isActualLandscape 时刻意不加状态栏内边距，
                    // 让背景铺到状态栏后面）。但左栏专辑图尺寸按「栏宽 / 可用高」取，高度受限时
                    // 顶边只剩十几 dp 余量，某些屏幕比例下会压到状态栏上（2026-10-26 用户反馈）。
                    // 这里给整个分栏补状态栏安全区：封面/歌词落在状态栏下方，背景依旧铺满。
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            // 自动沉浸的空闲计时：分栏内任何一次按下都算操作（Initial 阶段
                            // 不消费事件，子级照常收到），避免点了收藏/进度条后还按旧计时进沉浸
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    immersiveIdleTick++
                                }
                            }
                    ) {
                        // 左栏：普通态↔沉浸态在同一布局内按进度平滑插值（封面放大/缩小、
                        // 控制区向下滑出淡出）。旧实现用 Crossfade 在两个不同布局间硬切，
                        // 切到沉浸时封面尺寸/位置会瞬间跳变。
                        PlayerControlsView(
                            viewModel = viewModel,
                            onShowPlaylist = { queueSheetOpen.value = true },
                            onOpenMusicActionSheet = { onOpenMusicActionSheet() },
                            isSplitLayout = true,
                            accentColor = playerAccent,
                            seekBarMode = seekBarMode,
                            bottomActions = bottomActions,
                            // 大屏横屏也开放编辑入口：长按封面区空白处进编辑（封面卡片长按仍是沉浸切换）
                            bottomActionsEditState = bottomActionsEdit,
                            onEnterEditMode = enterBottomActionsEdit,
                            onCoverDoubleClick = {
                                // 长按：手动/自动模式 = 进/退沉浸；永久沉浸下不可退出
                                when (immersiveMode) {
                                    ImmersiveLandscapeMode.PERMANENT -> Unit
                                    ImmersiveLandscapeMode.AUTO -> autoImmersive = !autoImmersive
                                    ImmersiveLandscapeMode.MANUAL ->
                                        viewModel.setImmersiveLandscape(!immersiveLandscape)
                                }
                            },
                            // 单击专辑图立刻退出沉浸（只有自动模式挂；手动模式靠长按、永久不可退）
                            onCoverSingleTap = if (immersiveMode == ImmersiveLandscapeMode.AUTO) {
                                { if (autoImmersive) autoImmersive = false }
                            } else {
                                null
                            },
                            immersiveActive = immersiveActive,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // 歌词栏严格占右 1/2，不做左右平移（2026-10-26 用户口径：
                            // 不要越过屏幕水平中线）。
                            // 2026-11-26 用户口径「平板横屏也是类似，向右滑动歌词页进入评论区块」：
                            // 右半屏改成两页 pager。
                            // 2026-12-05 用户口径「大屏横屏时的评论要放在歌词的左侧」：
                            // 页序换成 0 = 评论 / 1 = 歌词，评论在左，从评论往右滑回歌词。
                            ScrubbingAwarePager(
                                pagerState = tabletLyricsPagerState,
                                enabled = pagerScrollEnabled,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .mouseWheelScroll(tabletLyricsPagerState)
                            ) { page ->
                                if (page == 0) {
                                    PlayerCommentsView(
                                        accentColor = playerAccent,
                                        bili = biliCommentsState,
                                        netease = neteaseCommentsState,
                                        compose = commentsCompose,
                                        viewModel = viewModel,
                                        seekBarMode = seekBarMode,
                                        // 控制区只有竖屏需要（2026-12-05 用户口径）。
                                        showTopHeader = false,
                                        modifier = Modifier.fillMaxSize(),
                                        active = tabletLyricsPagerState.settledPage == 0,
                                        dark = playerIsDark,
                                        sliceOnly = songIsSlice,
                                    )
                                } else {
                                    LyricsView(
                                        viewModel = viewModel,
                                        isLandscape = true,
                                        accentColor = playerAccent,
                                        // 右半屏整片歌词区（含空白）都能长按进编辑
                                        onEnterEditMode = enterBottomActionsEdit
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 手机横屏：Apple Music 式——左专辑图；右横滑，默认控件页，向左滑切歌词页，
                    // 从控件页往右滑回到评论负一屏（页序 0 评论 / 1 控件 / 2 歌词，
                    // 评论那一屏挨着左栏封面，就是它的「负一屏」）。
                    // 平板横屏不接 pager：左右分栏两条并排，评论不作负一屏，见上一个分支。
                    // （pager state 提升到外层 editPreviewPagerState：编辑面板要能驱动它翻页）
                    // ⚠️ 切歌方向必须在左右两栏之间共享：这里是**两个** PlayerControlsView
                    // （左 CoverOnly / 右 ControlsOnly），点右栏「上一首」时若是各自 remember，
                    // 左栏封面拿到的方向仍是 0 ⇒ 按默认(+1)方向翻，"上一首"看着就是反的
                    //（2026-10-27 用户反馈）。同一份 ArtworkDirectionState 传进两栏即可，
                    // 与竖屏（封面+控件在同一实例内）的效果一致。
                    val phoneSkipDirection = rememberArtworkDirection(currentSong?.identityKey())
                    // 右栏控件区要与左栏专辑图上下对齐（2026-10-27 用户反馈：
                    // 手机横屏右侧控制区的顶距/底距和左侧专辑图不一致）。
                    // 专辑图 = 左栏宽与可用高 78% 取小、垂直居中；这里用同一套几何
                    // 反推出它的上下留白，交给 ControlsOnly 当内边距 —— 两边边线齐平。
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val leftColumnWidth = maxWidth * (PHONE_LANDSCAPE_LEFT_WEIGHT / PHONE_LANDSCAPE_WEIGHT_SUM)
                        val coverVerticalGap = phoneSplitCoverVerticalGap(
                            leftColumnWidth = leftColumnWidth,
                            availableHeight = maxHeight
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            PlayerControlsView(
                                viewModel = viewModel,
                                onShowPlaylist = { queueSheetOpen.value = true },
                                onOpenMusicActionSheet = { onOpenMusicActionSheet() },
                                isSplitLayout = true,
                                splitVariant = PlayerSplitVariant.CoverOnly,
                                accentColor = playerAccent,
                                seekBarMode = seekBarMode,
                                bottomActions = bottomActions,
                                // 左栏（专辑图）同样开放编辑入口（2026-10-30 用户反馈"手机横屏长按
                                // 左侧专辑图附近的空白区域触发不了"）：原先只给右栏歌词页传了
                                // onEnterEditMode，左栏整列（封面四周的空白）根本没有入口。
                                bottomActionsEditState = bottomActionsEdit,
                                onEnterEditMode = enterBottomActionsEdit,
                                sharedSkipDirection = phoneSkipDirection,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            ScrubbingAwarePager(
                                pagerState = landscapePagerState,
                                enabled = pagerScrollEnabled,
                                modifier = Modifier
                                    .weight(PHONE_LANDSCAPE_RIGHT_WEIGHT)
                                    .fillMaxHeight()
                                    .mouseWheelScroll(landscapePagerState)
                            ) { page ->
                                // 右栏三页，与竖屏同一套页序：0 = 评论负一屏 / 1 = 控件 / 2 = 歌词。
                                // 2026-11-26 用户口径「适配手机横屏时，向右滑控制界面进入评论区板块，
                                // 就像向左滑动后右边出现歌词一样自然」——评论必须是 pager 的一页，
                                // 靠横滑进出，而不是覆盖层。
                                when (page) {
                                    0 -> PlayerCommentsView(
                                        accentColor = playerAccent,
                                        bili = biliCommentsState,
                                        netease = neteaseCommentsState,
                                        compose = commentsCompose,
                                        viewModel = viewModel,
                                        seekBarMode = seekBarMode,
                                        // 控制区只有竖屏需要（2026-12-05 用户口径）。
                                        showTopHeader = false,
                                        modifier = Modifier.fillMaxSize(),
                                        active = landscapePagerState.settledPage == 0,
                                        dark = playerIsDark,
                                        sliceOnly = songIsSlice,
                                    )
                                    1 -> PlayerControlsView(
                                        viewModel = viewModel,
                                        onShowPlaylist = { queueSheetOpen.value = true },
                                        onOpenMusicActionSheet = { onOpenMusicActionSheet() },
                                        isSplitLayout = true,
                                        splitVariant = PlayerSplitVariant.ControlsOnly,
                                        accentColor = playerAccent,
                                        seekBarMode = seekBarMode,
                                        bottomActions = bottomActions,
                                        coverAlignGap = coverVerticalGap,
                                        sharedSkipDirection = phoneSkipDirection,
                                        // 右栏控件页同样开放编辑入口（2026-10-30 用户反馈"横向时
                                        // 右侧控制区域有空白处长按触发不了"）：原先这一页既没传
                                        // onEnterEditMode，分支里也没挂任何手势层，整栏空白死区。
                                        bottomActionsEditState = bottomActionsEdit,
                                        onEnterEditMode = enterBottomActionsEdit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    else -> LyricsView(
                                        viewModel = viewModel,
                                        isLandscape = true,
                                        accentColor = playerAccent,
                                        seekBarMode = seekBarMode,
                                        // 手机横屏的歌词页同样开放编辑入口（左侧封面页无入口，
                                        // 长按歌词区是最自然的一处）
                                        onEnterEditMode = enterBottomActionsEdit
                                    )
                                }
                            }
                        }
                    }
                }
        }
        } else {
            // ── 竖屏：预览 pager 直铺整屏，每页 = 一张完整预览卡（背景 + 内容）──
            // 平时 scale=1、背景由外层画；进编辑态时每页各自从 1 缩到 editSteadyScale：
            // 左页缩在屏幕中央，右页缩在屏幕右侧那块"隐形屏"里 —— 两页播的是同一段入场
            // （退出反之），缩放中心都是本页中心，所以横滑过去看到的那张卡位置/圆角都是对的。
            val pagerState = portraitPagerState
            // ── 相邻页「滑到过就常驻」──
            //
            // beyondViewportPageCount 默认 0 ⇒ 滑回封面页时相邻页整页被销毁。下次滑过来要
            // 重新组合、重新测量、重新解码，观感就是每次滑过去整页重载一遍。
            // 歌词页：SpringLyricsList 的首次布局是「所有行从下方一屏起步、再级联弹簧入场」
            //（见其 KDoc 的"载入"条），每次滑过来都在重放这段入场
            //（2026-10-27 用户口径："不要每次滑动过来都重载"）。
            // 评论页：整页重建意味着玻璃的 layerBackdrop 离屏录制、LazyColumn 首帧测量、
            // 顶栏进度时钟全部重跑 —— 2026-12-08 用户「滑动到评论页能感受到一些抖动，
            // 滑动到歌词页不会的」，差异就在歌词页早就有这条常驻、评论页没有。
            //
            // 做成「滑到过才常驻」而不是「一直常驻」：首帧不为还没看过的页面付组合成本
            //（展开动画的流畅度优先，见同日的展开态优化）；一旦真的滑到过某个相邻页，
            // 之后来回横滑就是纯平移，不再有任何重建。
            //
            // 判据用 currentPage 而不是 settledPage：快速甩过去再甩回来时 settledPage 可能
            // 压根没落到目标页，但页面确实已经组合过了 —— 只认 settledPage 会漏掉这种情况、
            // 下次过来又重载。
            //
            // 两侧共用一个标记：beyondViewportPageCount 是全有或全无的窗口值（停在中页时
            // 同时保留左右两边），任一相邻页滑到过就置 1，另一侧顺带常驻 —— 对只有 3 页的
            // 播放 pager 来说这点成本换来的是两侧都不再重建。
            var neighborPagesKept by remember(pagerState) { mutableStateOf(false) }
            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.currentPage }.collect { page ->
                    if (page != 1) neighborPagesKept = true
                }
            }
            // 歌词页（第 2 页）/ 评论页（第 0 页）可见时，把封面锚点切到那一页顶部那张小专辑图 ——
            // 用户在那一页下拉关闭时，封面就从那张小图起飞、落回迷你播放器（一镜到底），
            // 而不是从已经滑走的封面页位置上飞出来。
            //
            // 2026-12-12 用户「评论页的下拉和展开，那个专辑图没做连贯动效，参考歌词页做一下」：
            // 评论页此前不在这个映射里，所以停在评论页下拉时终点还是封面页的大卡片。
            val sheetState = LocalPlayerSheetTransition.current
            if (sheetState != null) {
                LaunchedEffect(pagerState, sheetState) {
                    snapshotFlow { pagerState.settledPage }.collect { page ->
                        sheetState.activeArtworkAnchor = when (page) {
                            2 -> PlayerSheetArtworkAnchor.LYRICS_PAGE
                            0 -> PlayerSheetArtworkAnchor.COMMENTS_PAGE
                            else -> PlayerSheetArtworkAnchor.COVER_PAGE
                        }
                    }
                }
            }
            ScrubbingAwarePager(
                pagerState = pagerState,
                // 编辑态的横滑由编辑覆盖层转交（那一层要拦点击，不能同时让 pager 抢拖动）；
                // 拖进度条期间同样一律关掉（见 ScrubbingAwarePager）
                enabled = !editCardMode && pagerScrollEnabled,
                // 编辑态让两页同时组合：右侧那页也要在自己的舞台里把入场播完；
                // 平时只有「相邻页已经滑到过」才保持其常驻（见上面 neighborPagesKept 的说明）。
                beyondViewportPageCount = if (editCardMode || neighborPagesKept) 1 else 0,
                modifier = Modifier
                    .fillMaxSize()
                    // 必须裁掉本页边界之外的东西：pager 的相邻页虽然布局在屏幕右侧外，
                    // 但绘制会溢出（GPU 层录制时尤为明显）——展开播放页的过渡里，
                    // 那一小条会跟着图层缩放被吸进画面，表现为右边缘闪一下歌词页
                    //（2026-10-26 用户反馈"展开时会看到歌词界面覆盖在右侧边缘然后消失"）。
                    .clipToBounds()
                    .then(contentSheetModifier)
                    .mouseWheelScroll(pagerState),
            ) { page ->
                // 本页的缩放动画：进编辑与整卡编排同档（遮罩后 280ms 起、400ms 到位），
                // 退出 500ms 放大回铺满 —— 右侧页被滑出来时直接从这里接上，位置与左页一致。
                val pageScale = remember(page) { Animatable(1f) }
                LaunchedEffect(bottomActionsEdit.active) {
                    if (bottomActionsEdit.active) {
                        pageScale.snapTo(1f)
                        if (bottomActionsEdit.stylePreviewEntry) {
                            // 「编辑样式」整屏淡入：收缩与淡入同拍，没有那 280ms 的等待
                            pageScale.animateTo(editSteadyScale, tween(320, easing = EditEasing))
                        } else {
                            delay(280)
                            pageScale.animateTo(editSteadyScale, tween(400, easing = EditEasing))
                        }
                    } else {
                        // 淡入入口的退出同样是「快速放大 + 整屏淡出」同拍
                        pageScale.animateTo(
                            1f,
                            tween(
                                if (bottomActionsEdit.stylePreviewEntry) 260 else 500,
                                easing = EditEasing,
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (editCardMode) {
                                val s = pageScale.value
                                // 侧边页向中心收拢：两张卡的缝恒定为 EDIT_PREVIEW_SIDE_GAP（约 20dp），
                                // 滑动中与静止时一致 —— 于是停在某一页时，相邻那页会在屏幕边缘
                                // 露出一条边（2026-10-26 用户口径："在侧边的时候要漏出一些，
                                // 和中间的主卡片相差大概 20dp"）。
                                //
                                // 位移总量必须**跟着缩放进度**走：卡片还接近整屏（s≈1）时
                                // 绝不能把它往中间拉，否则它会压在中间那张主卡上、看起来像
                                // 从屏幕中间滑过去（2026-10-26 用户反馈："挡住当前中心卡片"）。
                                // 按"露出量 = (1-s)×页宽"再减目标缝 ⇒ 两卡间距在入场/退场
                                // 全过程恒为 20dp，卡片只在自己的隐形屏里原地缩放。
                                val d = (page - pagerState.currentPage) -
                                    pagerState.currentPageOffsetFraction
                                // clamp 到 0 很关键：退场最后一帧 s→1 时 (1-s)×页宽 会小于目标缝，
                                // 若继续按差值外推，相邻页会被"推进"屏幕约 20dp，紧接着
                                // editCardMode 结束、位移归零 —— 侧边那个预览窗口就会闪一下
                                //（2026-10-26 用户反馈："从编辑返回时侧边的预览窗口会闪烁"）。
                                val sideGapPx = ((1f - s) * size.width -
                                    EDIT_PREVIEW_SIDE_GAP.toPx()).coerceAtLeast(0f)
                                translationX = -sideGapPx * d
                                scaleX = s
                                scaleY = s
                                // 与整卡同口径：基准 2.8% 屏高 + 开洞 -10dp + 面板 -90dp，
                                // 随缩放进度衰减；缩放期间按屏幕圆角裁切并投影
                                val prog = ((s - editSteadyScale) /
                                    (1f - editSteadyScale)).coerceIn(0f, 1f)
                                translationY = (
                                    size.height * 0.028f +
                                        bottomActionsEdit.cutoutOffsetY.value.dp.toPx() -
                                        90.dp.toPx() * editSheetLift
                                    ) * (1f - prog)
                                if (s < 0.999f) {
                                    // 与整卡同口径：圆角 = 屏幕圆角 × 当前缩放，
                                    // 卡片缩到预览位后**保持圆角**（卡外的深色底才是直角）。
                                    shape = RoundedCornerShape(editScreenCornerDp * s)
                                    clip = true
                                    shadowElevation = 12.dp.toPx()
                                }
                            } else {
                                // 退出编辑必须**显式归零**：graphicsLayer 会保留上一次的变换值，
                                // 不重置的话相邻页会带着位移/缩放停在屏边 —— 展开播放页时
                                // 右边缘就会露出一条歌词页（2026-10-26 用户反馈）。
                                scaleX = 1f
                                scaleY = 1f
                                translationX = 0f
                                translationY = 0f
                                clip = false
                                shadowElevation = 0f
                                shape = RectangleShape
                            }
                        }
                ) {
                    // 编辑态每页自带一份背景：卡内是播放页背景，卡外露出编辑页深色底
                    if (editCardMode) {
                        playerBackdrop(Modifier.fillMaxSize())
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = stableStatusBarTopPadding)
                            // 导航栏内边距用稳定值兜住（insets 归零时卡片内容不会往下窜）
                            .padding(bottom = navBottomStable)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        when (page) {
                            // 负一屏：封面左侧，手指往右滑到这里看当前歌曲的两平台评论
                            0 -> PlayerCommentsView(
                                accentColor = playerAccent,
                                bili = biliCommentsState,
                                netease = neteaseCommentsState,
                                compose = commentsCompose,
                                viewModel = viewModel,
                                seekBarMode = seekBarMode,
                                modifier = Modifier.fillMaxSize(),
                                active = pagerState.settledPage == 0,
                                dark = playerIsDark,
                                // 停在评论页下拉时，封面从这张小图起飞（与歌词页同一套）
                                artworkAnchor = PlayerSheetArtworkAnchor.COMMENTS_PAGE,
                                sliceOnly = songIsSlice,
                            )
                            1 -> PlayerControlsView(
                                viewModel = viewModel,
                                onShowPlaylist = { queueSheetOpen.value = true },
                                onOpenMusicActionSheet = { onOpenMusicActionSheet() },
                                accentColor = playerAccent,
                                seekBarMode = seekBarMode,
                                bottomActions = bottomActions,
                                // 编辑模式入口：长按封面/封面区空白处（竖屏无其他长按语义，不冲突）
                                bottomActionsEditState = bottomActionsEdit,
                                onEnterEditMode = enterBottomActionsEdit,
                            )
                            else -> LyricsView(
                                viewModel = viewModel,
                                accentColor = playerAccent,
                                seekBarMode = seekBarMode,
                                // 竖屏歌词页：整片歌词区（含空白/无歌词空态）都能长按进编辑
                                onEnterEditMode = enterBottomActionsEdit
                            )
                        }
                    }
                }
            }
        }
        }

        // ── 评论发表弹窗（宿主层：必须渲染在任何 pager 之外）──
        // 评论页现在是 pager 的一页，弹窗若在页内组合就会跟着翻页跑掉。
        PlayerCommentsComposeHost(
            compose = commentsCompose,
            bili = biliCommentsState,
            netease = neteaseCommentsState,
            accentColor = playerAccent,
        )

        // ── 编辑模式覆盖层 + 面板（非缩放层；预览卡是上面那个缩放 Box）──
        // 退场动画期间保持组合（exiting），飞出/淡出播完才卸载
        if (bottomActionsEdit.active || bottomActionsEdit.exiting) {
            PlayerEditModeOverlay(
                state = bottomActionsEdit,
                accentColor = playerAccent,
                playMode = playMode,
                sheetLift = editSheetLift,
                // 横滑切换预览页：竖屏翻 portraitPager，手机横屏翻「控制区 / 歌词」两页；
                // 平板横屏是左右分栏，两页同屏可见，没有可翻的页
                editPagerState = editPreviewPagerState,
                // 顶栏用稳定值兜住（insets 短暂归零时按钮不上跳）
                topInset = statusTopStable,
                icon = { PlayerBottomActionChipIcon(it, playerAccent, 22.dp, playMode) },
            )
            PlayerEditPanels(
                state = bottomActionsEdit,
                accentColor = playerAccent,
                playMode = playMode,
                // tint 由 PlayerBottomActionsEditorRow 决定（弹窗文字色），这里只是形状
                icon = { action, tint -> PlayerBottomActionChipIcon(action, tint, 22.dp, playMode) },
                onPlaybackSpeedChanged = { viewModel.applyPlaybackSpeed() },
                // 调整歌词/底部按钮等设置时自动跳到对应预览页（竖屏翻封面/歌词，手机横屏翻控制区/歌词）
                editPagerState = editPreviewPagerState,
                // 「背景」弹窗预览列表里各卡的实机运行预览：与整屏背景共用同一段渲染，
                // 因此封面、取色、明暗档全部跟随当前播放歌曲
                backgroundStylePreview = backdropForStyle,
            )
        }
    }
    }
}

// 投影的高度定义在 PlayerSheetTransition.kt（过渡规格集中在那里）。
//
// ⚠️ 这里**已经不再有**"按状态淡入淡出"的代码了（2026-09-22 用户口径：「阴影能不能跟随
// 专辑图一起动，而不是靠淡入淡出」）。投影现在由**飞行层自己带着走**：画在飞行层的局部坐标系里、
// 随图层 scale 一起长大（见 PlayerSheetArtworkOverlay），终点与这张卡片的 28dp 投影逐像素相同。
// 于是卡片这一侧退化成下面那个 0/1 开关 —— 切换与飞行层的挂载发生在同一帧、同一位置、同一张影子，
// 交接肉眼不可见，也就不再需要任何时长（淡出 140ms / 淡入 260ms 那套已删）。

/**
 * 播放界面那张封面卡片：**投影层与内容层分成兄弟节点**。
 *
 * 为什么要分层：投影的归属与封面的可见性**不是同一条时间线** —— 封面在飞行层接管期间要隐掉，
 * 投影却要按过渡状态自己开关（过渡期间整圈交给飞行层，落定那一帧立刻由这里接手）。
 * 投影与封面若同处一个节点，这两个诉求互相打架：隐封面就带掉了投影，显投影又把封面拖出来。
 *
 * 分层之后各管一头：
 * - ① 投影层：**只负责投影** —— elevation 恒定 28dp、形状恒定圆角，强度写进**阴影颜色的
 *     alpha**（0/1 开关，见 [playerSheetCardShadowTarget]）。这一层**不带底色、不带任何
 *     可见内容**（见下方 ⚠️）。
 * - ② 内容层：卡片底色 + 封面，跟着 [coverSheetModifier]（飞行层接管期间整层隐掉）。
 *
 * ⚠️ 底色**绝不能**留在 ① 里（2026-09-22 事故）。早先 ① 是
 * `graphicsLayer { alpha = shadowAlpha } + 阴影 + 底色`，靠图层 alpha 把"底色 + 投影"
 * 一起收掉；改成"强度写进阴影颜色"之后，图层 alpha 这条路没了，**底色就永远不透明**：
 * 过渡期间 ② 照旧隐掉、① 却把一块深色圆角矩形留在原地 —— 而容器此刻还只有胶囊大，
 * 于是它从容器里透出一角。这正是 `25ad962`（"专辑图在展开过渡里连贯"）修掉的现象，
 * 被我一脚踩了回去：**投影可以自己开关，底色必须跟可见性走**。
 * 底色只由 ② 提供即可（静止态恒在，过渡态本就不该有）。
 *
 * 顺带把旧实现的一个误解记在这里：① 不需要"有不透明内容才能投影" ——
 * `Modifier.shadow(elevation, shape, clip = false)` 本身就是
 * `graphicsLayer { shadowElevation = ...; shape = ...; clip = false }`，
 * 投影由节点 outline 决定，与有没有内容无关。
 *
 * 2026-09-22 用户口径「阴影能不能跟随专辑图一起动，而不是靠淡入淡出」之后，这一层在
 * **过渡期间是关着的**：那一整段由飞行层画同一张影子（跟着封面缩放长大），落定的同一帧
 * 这里再开回 1 —— 同一位置、同一张影子，所以看不出交接，也不需要任何时长。
 */
@Composable
private fun PlayerCoverCard(
    size: Dp,
    cornerRadius: Dp,
    /** 封面四周内边距（照抄 Melox：播放 6dp / 暂停 24dp，spring 过渡）——延迟读取，呼吸逐帧不重组 */
    artworkPadding: () -> Dp,
    shadowAlpha: Float,
    coverSheetModifier: Modifier,
    song: MusicItem?,
    direction: Int,
    // 封面被过渡飞行层接管期间冻结呼吸（修"暂停瞬间下滑掉帧"）
    contentPaddingFrozen: Boolean = false,
    /**
     * 直接挂在封面卡片本体上的手势（2026-10-28 用户口径：左右滑切歌的触发范围
     * 精细到专辑图，不再挂在"封面区"大容器上——那里的四周空白全是误触区）。
     */
    gestureModifier: Modifier = Modifier,
) {
    // ── 结构照搬 Melox ──
    //
    // Melox 的 PlayerArtwork 是**自己给定尺寸**（size 参数），外层只负责定位，
    // 不再包一层 `Box(Modifier.size(size))` + `BoxWithConstraints` 去量父级。
    // 之前量父级会在平板横屏量到整个左栏，导致上报的飞行终点与实际封面不一致 ——
    // 落定那一帧就对不上。
    AnimatedAlbumCover(
        song = song,
        imageSize = PLAYER_SHEET_ARTWORK_REQUEST_SIZE,
        direction = direction,
        cornerRadius = cornerRadius,
        artworkPadding = artworkPadding,
        slotSize = size,
        modifier = coverSheetModifier.then(gestureModifier),
        contentPaddingFrozen = contentPaddingFrozen,
    )
}

@Composable
private fun AnimatedAlbumCover(
    song: MusicItem?,
    imageSize: Int,
    direction: Int,
    cornerRadius: Dp,
    slotSize: Dp? = null,
    artworkPadding: () -> Dp = { 0.dp },
    modifier: Modifier = Modifier,
    contentPaddingFrozen: Boolean = false,
) {
    // ── 封面：**完整使用 Melox 移植过来的组件** ──
    //
    // 不再自己拼 AsyncImage + graphicsLayer，而是走移植的 PlayerArtwork：
    // - 外框是 **squircle（超椭圆）** 裁剪 + Melox 同款阴影（playbackArtworkShadow）；
    // - 切歌时走 ArtworkFlipLayer 的 Y 轴翻转（含侧面动态模糊）；
    // - 没有封面时显示 Melox 的占位图，透明度随展开进度从 0.3 → 0.9。
    //
    // 一镜到底的锚点也按 Melox 的做法：由组件自己量出**封面真正显示的那块矩形**
    // （playbackArtworkBounds 按位图比例算），而不是外层容器框 ——
    // 这样下拉关闭时飞行起点与屏幕上看到的封面严丝合缝。
    val songKey = song?.identityKey()

    // 一镜到底的锚点状态（下拉关闭播放界面时，飞行起点/终点都用它）
    val sheetState = LocalPlayerSheetTransition.current
    // 封面被飞行层接管（组合期安全口径：derivedStateOf 收口，只在边界翻转触发重组，
    // 不随过渡 progress 每帧重组）。接管期间呼吸冻结（PlayerArtwork contentPaddingFrozen）
    val contentPaddingFrozen by remember(sheetState) {
        androidx.compose.runtime.derivedStateOf { sheetState?.fullArtworkReplaced == true }
    }
    // ⚠️ 不再用槽位上报：slot 可能比封面大（如横屏左栏），导致飞行层先报大的再被覆盖成小的 → 跳变。
    // 让 PlayerArtwork 直接回调 onArtworkGeometryChanged 上报精确的封面矩形即可。
    val artworkSlotModifier: Modifier = modifier

    // 用 Coil 解码成 Bitmap：Melox 的封面组件以 Bitmap 为输入（翻转/模糊/取主色都基于它），
    // 这样既复用 MGAide 现成的加载链路（本地优先 + 内存缓存），又能对上移植组件的接口。
    val context = LocalContext.current
    // 快切丢图修复（2026-10-25）：per-key `remember(songKey)` 在 A→B→C 连切时，B 的解码
    // 结果落在"已被丢弃的 state"上而丢失；C 又未就绪 → 界面滞留旧图"迟迟不翻"。
    // 改为 key→位图 的会话级 LRU 缓存（上限 6 张）：解码完成按发起时的 key 入缓存；
    // 换歌先同步查缓存（含绕回的）命中立即出图，未命中才发起解码。
    val coverBitmapCache = remember {
        object : LinkedHashMap<Any, android.graphics.Bitmap?>(6, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, android.graphics.Bitmap?>): Boolean = size > 6
        } as LinkedHashMap<Any, android.graphics.Bitmap?>
    }
    var coverBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // 换歌先查缓存：这张歌解码过（含快切绕回）零等待出图
    LaunchedEffect(songKey) { coverBitmap = songKey?.let { coverBitmapCache[it] } }
    var lastPublishedCover by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(coverBitmap) { if (coverBitmap != null) lastPublishedCover = coverBitmap }
    // 已缓存歌曲的封面本地文件被字段更新覆盖重写时，路径/链接都没变 —— 只订阅 song.cover
    // 会一直命中 Coil 旧图。这里带上缓存 revision 与文件 mtime 版本，内容真变了才重新解码。
    val coverRevision by com.sennagiapp.mgaide.MGAideApplication.instance
        .sharedMusicViewModel.songCacheUpdated.collectAsState()
    val localCoverModel = remember(songKey, song?.cover, coverRevision) {
        val stable = song?.stableKey().orEmpty()
        val url = song?.cover?.trim().orEmpty()
        val perItem = if (stable.isNotBlank()) {
            com.sennagiapp.mgaide.data.local.SongCache.coverUri(context, stable)?.toString()
        } else null
        (perItem ?: com.sennagiapp.mgaide.data.local.FieldCache.cachedOrNull(
            context, com.sennagiapp.mgaide.data.local.FieldCache.KIND_COVER, url
        )?.let { android.net.Uri.fromFile(it).toString() })
            ?.let { versionedFileUri(it) }
    }
    LaunchedEffect(songKey, song?.cover, localCoverModel) {
        val url = song?.cover
        if (url.isNullOrBlank()) {
            coverBitmap = null
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(localCoverModel ?: url)
            .crossfade(false)
            .size(imageSize)
            // 翻转要读像素做模糊、取主色也要 getPixel，硬件位图不行
            .allowHardware(false)
            .build()
        val decoded = runCatching {
            val result = context.imageLoader.execute(request)
            val drawable = result.drawable
            when {
                drawable is android.graphics.drawable.BitmapDrawable -> drawable.bitmap
                drawable != null -> {
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    android.graphics.Bitmap
                        .createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                        .also { bmp ->
                            val canvas = android.graphics.Canvas(bmp)
                            drawable.setBounds(0, 0, bmp.width, bmp.height)
                            drawable.draw(canvas)
                        }
                }
                else -> null
            }
        }.getOrNull()
        // 快切丢图修复：解码结果按发起时的 key 入会话缓存；仍是当前歌才上屏
        //（已切走的结果留在缓存，绕回来瞬时出图——此前落在被丢弃的 per-key state 上丢失，
        // 表现即"迟迟不翻"）
        if (decoded != null) {
            songKey?.let { coverBitmapCache[it] = decoded }
            if (songKey == song?.identityKey() ?: songKey) coverBitmap = decoded
        }
    }

    // contentKey 用"就绪位图自己的歌键"（songKey 在解码完成前先变）：
    // ready=false 期间 blend 停在旧 target（旧图+旧键），新位图解码完成时键与图同时切换，
    // 翻转才开跑——消除"歌名已换、封面迟迟不翻/翻出占位"的错拍（2026-10-24）。
    val readySongKey = remember(coverBitmap) { if (coverBitmap != null) songKey else null }
    val lastPublishedKey = remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(readySongKey) { if (readySongKey != null) lastPublishedKey.value = readySongKey }
    val blendContentKey = readySongKey ?: lastPublishedKey.value
    // 看门狗（2026-10-25 加固"切歌封面必换"）：songKey 已变而封面键迟迟未跟（解码链
    // 极端失手：displaySong 停旧 + 缓存 miss + 解码反复取消）超过 3s，强制用当前
    // songKey 作为键、lastPublishedCover（或占位 null）作为目标走一次 snap——
    // 宁可短暂显示旧位图/占位，也不能永远停在上一首的封面上。
    var watchdogFiredKey by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(songKey, blendContentKey) {
        if (songKey != null && songKey != blendContentKey) {
            delay(3000L)
            if (songKey != blendContentKey && coverBitmap == null) {
                watchdogFiredKey = songKey
            }
        } else {
            watchdogFiredKey = null
        }
    }
    val watchdogKey = watchdogFiredKey ?: blendContentKey
    val artworkBlend = rememberArtworkBlend(
        targetBitmap = coverBitmap ?: lastPublishedCover,
        animate = true,
        durationMillis = PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS,
        contentKey = watchdogKey,
        transitionDirection = direction,
        flipAnimationEnabled = true,
        targetReady = coverBitmap != null,
    )

    // ── 与 Melox PlayerArtwork 的尺寸约定对齐 ──
    //
    // Melox 的约定（PlayerArtwork 内部）：
    //     外框 Box   = size + PLAYER_ARTWORK_CONTAINER_EXPANSION(12dp)
    //     内容（真正画的封面） = 外框 - artworkPadding * 2
    //
    // 也就是说 **size 是"净尺寸"**，不是要画出来的内容尺寸。
    // 我们之前传的是 (slotSize - 12dp)，于是内容变成 slotSize - 24dp - padding*2 ——
    // 每多算一次 12dp 就小一点，这就是"过渡态一直偏小"的最后一块。
    //
    // 正确做法：直接把卡片边长当作 size 传进去，让 12dp 去补上阴影/扩展的留白。
    val contentSize = (slotSize ?: 0.dp).coerceAtLeast(0.dp)
    Box(modifier = artworkSlotModifier) {
        PlayerArtwork(
            artworkBlend = artworkBlend,
            artworkPadding = artworkPadding,
            cornerRadius = cornerRadius,
            size = contentSize,
            sharedArtworkVisible = true,
            contentPaddingFrozen = contentPaddingFrozen,
            // 上报值就是 PlayerArtwork **实际绘制的那块内容**的屏幕矩形与屏幕圆角：
            // 内部已经吃掉祖先 graphicsLayer 变换（平板横屏沉浸布局的 morphScale）、
            // 约束压缩与 artworkPadding，这里不做任何二次换算 ——
            // 飞行层按它落点，落定那一帧与真实封面逐像素重合。
            onArtworkGeometryChanged = { bounds, visualCornerRadiusPx ->
                sheetState?.updateFullArtworkBounds(
                    anchor = PlayerSheetArtworkAnchor.COVER_PAGE,
                    bounds = bounds,
                    cornerRadius = visualCornerRadiusPx,
                )
            },
        )
    }
}
// 横屏拆分模式：Stacked=封面+控件上下堆叠；CoverOnly=仅封面（左栏）；ControlsOnly=仅控件（右栏横滑默认页）

private enum class PlayerSplitVariant { Stacked, CoverOnly, ControlsOnly, ImmersiveCover }

// ── 手机横屏分栏几何（左封面 / 右控件）──
// 左右两栏的 weight：左 1f、右 1.15f。两值分开定义是为了让编辑抽屉（右侧全高抽屉）能算出
// 与右栏严格重合的宽度 —— 抽屉比栏窄会露出一条控件栏，比栏宽会压住封面。
internal const val PHONE_LANDSCAPE_LEFT_WEIGHT = 1f
internal const val PHONE_LANDSCAPE_RIGHT_WEIGHT = 1.15f
internal const val PHONE_LANDSCAPE_WEIGHT_SUM =
    PHONE_LANDSCAPE_LEFT_WEIGHT + PHONE_LANDSCAPE_RIGHT_WEIGHT
// 手机横屏的内容横向留白（与 PlayerControlsView 里 isCompact 口径的 horizontalPadding 一致）
private val PHONE_SPLIT_HORIZONTAL_PADDING = 36.dp
// 专辑图高度只吃可用高的 78%：横屏时窗体顶到状态栏/挖孔区，满高会戳进状态栏
private const val PHONE_SPLIT_COVER_HEIGHT_RATIO = 0.78f

/** 手机横屏专辑图边长：左栏宽度（减去两侧留白）与可用高 78% 取小。 */
private fun phoneSplitCoverSize(
    leftColumnWidth: Dp,
    availableHeight: Dp,
    horizontalPadding: Dp = PHONE_SPLIT_HORIZONTAL_PADDING
): Dp = minOf(
    (leftColumnWidth - horizontalPadding * 2).coerceAtLeast(0.dp),
    availableHeight * PHONE_SPLIT_COVER_HEIGHT_RATIO
)

/**
 * 专辑图垂直居中后上下各留的空白 —— 右栏控件区按它作上下内边距铺满，
 * 顶边/底边就与左栏专辑图齐平（2026-10-27 用户口径："右侧的控制区域的顶距和底距要对齐左侧的专辑图"）。
 */
private fun phoneSplitCoverVerticalGap(
    leftColumnWidth: Dp,
    availableHeight: Dp,
    horizontalPadding: Dp = PHONE_SPLIT_HORIZONTAL_PADDING
): Dp = ((availableHeight - phoneSplitCoverSize(leftColumnWidth, availableHeight, horizontalPadding)) / 2)
    .coerceAtLeast(0.dp)

/**
 * 歌名/歌手自适应字号：在单行约束下尽量填满可用宽度——短歌名放大、长歌名缩小，
 * 并夹在 [minSp,maxSp] 之间。大屏（如 14 寸平板）不再显得过小，超长歌名也不会溢出换行。
 * 依据文本内容实测宽度按比例缩放（textMeasurer），比单纯按屏幕尺寸放大更贴合真实排版。
 */
@Composable
private fun AutoFitSongText(
    text: String,
    color: Color,
    fontWeight: FontWeight? = null,
    minSp: TextUnit,
    maxSp: TextUnit,
    // 居中进度 0→1：大屏横屏沉浸态把标题/歌手滑到与专辑图竖直中线对齐。
    // 用「放置期位移」而不是切换对齐方式，所以进出沉浸是连续动画，不是硬切；
    // AutoFit 的可用宽度不变 ⇒ 字号也不会在过渡里跳
    centerProgress: Float = 0f,
    // 居中目标跨度（从左缘算起），调用方传专辑图边长
    centerSpan: Dp = 0.dp,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseStyle = MaterialTheme.typography.titleLarge
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val maxWidthPx = density.run { maxWidth.toPx() }
        if (maxWidthPx <= 0f || text.isEmpty()) {
            Text(
                text = text,
                color = color,
                fontWeight = fontWeight,
                fontSize = minSp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            return@BoxWithConstraints
        }
        val ref = 16.sp
        val refPx = density.run { ref.toPx() }
        val measured = remember(text, fontWeight) {
            textMeasurer.measure(
                text = AnnotatedString(text),
                style = TextStyle(
                    fontSize = ref,
                    fontWeight = fontWeight,
                    fontFamily = baseStyle.fontFamily,
                    letterSpacing = baseStyle.letterSpacing
                )
            )
        }
        val naturalPx = measured.size.width.toFloat().coerceAtLeast(1f)
        val basePx = density.run { maxSp.toPx() }
        // 该字号下文本宽度：若超出可用宽度则收缩到刚好填满（不截断），
        // 短文本保持基准字号、不再被拉伸放大（避免小平板短歌名顶到上限显得过大）。
        val widthAtBase = naturalPx * (basePx / refPx)
        val finalPx = if (widthAtBase <= maxWidthPx) {
            basePx
        } else {
            basePx * (maxWidthPx / widthAtBase)
        }.coerceAtLeast(density.run { minSp.toPx() })
        var isOverflowing by remember(text) { mutableStateOf(false) }
        // 文字实宽（= 排版结果里 Text 的自然宽度），居中位移要靠它算左右余量
        var renderedPx by remember(text) { mutableStateOf(0f) }
        // 自实现跑马灯的滚动量（basicMarquee 的位移在绘制期、布局坐标读不到，
        // 见 rememberMarqueeOffset 的说明）。左端渐隐直接用它定强度：静置为 0 → 左缘实心
        val marqueeOffset = rememberMarqueeOffset(
            overflowing = isOverflowing,
            contentWidthPx = renderedPx,
            viewportWidthPx = maxWidthPx,
        )
        // 居中位移：在 [0, centerSpan] 内居中，按 centerProgress 从 0 平滑推到位。
        // 长歌名已经铺满（rendered ≥ span）时余量为 0，自然不位移
        val centerDx = if (centerProgress > 0f && centerSpan > 0.dp) {
            val spanPx = density.run { centerSpan.toPx() }
            val textPx = renderedPx.coerceAtMost(maxWidthPx)
            (((spanPx - textPx) / 2f).coerceAtLeast(0f)) * centerProgress
        } else {
            0f
        }
        // 结构：视口外框（居中位移 + 渐隐）→ 自实现跑马灯（裁切 + 平移）→ 文字。
        // 跑马灯不用 basicMarquee：它的位移发生在绘制期、布局坐标读不到
        //（见 rememberMarqueeOffset 的说明），自己滚才拿得到位移量，左端渐隐才能跟滚动联动
        //（2026-11-05 用户反馈"还是硬切"）。
        Box(
            modifier = Modifier
                // ⚠️ 居中位移必须挂在**最外侧**（链的最左）：offset 是放置期修饰符，
                // 挂在跑马灯内侧时，文字一滑出可视框就整段被裁掉 —— 表现就是"位移完直接
                // 隐藏消失"（2026-10-26 用户反馈）。挂最外层则整块（含裁切层）一起平移；
                // 且外层修饰符不改内层测量约束 ⇒ 每帧跟随进度滑动不触发重排
                .offset { IntOffset(centerDx.roundToInt(), 0) }
                // ⚠️ 渐隐必须在跑马灯**外侧**：遮罩量的是"可视区宽度"，放内侧时它量到的
                // 是整段文字的全宽（跑马灯把内容按无限宽量），渐隐会落在文字末尾
                //（静止时在屏幕外），观感等于没有渐隐。
                // 右端常驻（静止时右缘一直在裁字）；左端随滚动量淡入（静置为 0 → 左缘实心）
                .fadeMarqueeEdges(28.dp, isOverflowing) { marqueeOffset.floatValue }
        ) {
            Box(modifier = Modifier.marqueeSelfScroll { marqueeOffset.floatValue }) {
                Text(
                    text = text,
                    color = color,
                    fontWeight = fontWeight,
                    fontSize = density.run { finalPx.toSp() },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { result ->
                        // 只有文字真的比容器宽（需要跑马灯/被截断）时才启用渐隐。
                        // ⚠️ 不能用 hasVisualOverflow / layoutInput.constraints.maxWidth：
                        // 内容是按**无限宽**量的，文字永远"装得下"，这两个判据恒为 false，
                        // 遮罩永远不开（观感就是硬切）。用文字实宽对比容器宽才是真实溢出。
                        isOverflowing = result.size.width > maxWidthPx + 0.5f
                        renderedPx = result.size.width.toFloat()
                    },
                    modifier = Modifier
                        // 长按复制（61711f5d 渐隐改造时被误删，2026-10-24 用户反馈恢复）：
                        // 跑马灯只消费拖动不消费长按，与其共存无冲突
                        .then(
                            if (onLongClick != null) {
                                Modifier.pointerInput(onLongClick) {
                                    detectTapGestures(onLongPress = { onLongClick.invoke() })
                                }
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun PlayerControlsView(
    viewModel: MusicViewModel,
    onShowPlaylist: () -> Unit,
    onOpenMusicActionSheet: () -> Unit,
    isSplitLayout: Boolean = false,
    splitVariant: PlayerSplitVariant = PlayerSplitVariant.Stacked,
    accentColor: Color = Color.White,
    seekBarMode: SeekBarMode = SeekBarMode.TAP,
    onCoverDoubleClick: (() -> Unit)? = null,
    // 自动沉浸模式：单击专辑图立刻退出（仅平板横屏左栏传；为 null 时单击不消费）
    onCoverSingleTap: (() -> Unit)? = null,
    // 大屏横屏左栏专用：非空时在同一布局内按此状态在「普通态↔沉浸态」之间平滑插值
    // （封面尺寸/左缘、下方内容块位置与宽度连续过渡，控制按钮向下滑出淡出）。
    // 为 null 时走原有各 splitVariant 分支，其他调用点不受影响。
    immersiveActive: Boolean? = null,
    // 底部功能按钮自定义（长按封面区空白处进入编辑模式，2026-10-25）：
    // bottomActions 为实际展示的顺序/显隐；editState + onEnterEditMode 由竖屏与大屏横屏
    // 传入（长按空白进编辑；封面卡片长按在平板上仍是沉浸切换，二者按命中区域自然分流）。
    bottomActions: PlayerBottomActionsConfig = PlayerBottomActionsConfig.DEFAULT,
    bottomActionsEditState: PlayerBottomActionsEditState? = null,
    onEnterEditMode: (() -> Unit)? = null,
    // 手机横屏右栏（ControlsOnly）专用：左栏专辑图垂直居中后的上下留白。
    // 传进来后右栏内容在「可用高 − 2×gap」这段里 SpaceBetween 撑满，
    // 顶边/底边与专辑图齐平；其余分支不看这个值。
    coverAlignGap: Dp = 0.dp,
    // 切歌方向（+1 下一首 / −1 上一首）共享实例：手机横屏左右分栏是**两个**
    // PlayerControlsView（左封面 / 右控件），方向必须共用同一个 ArtworkDirectionState，
    // 否则点右栏的「上一首」只改了右栏自己那份，左栏封面拿到的还是 0、按默认(+1)方向翻
    // —— 即"手机横屏上一首的翻转方向反了"（2026-10-27 用户反馈）。
    // 竖屏 / 平板是单实例（封面与控件同在一个实例里），传 null 用内部 remember 即可。
    sharedSkipDirection: ArtworkDirectionState? = null,
    modifier: Modifier = Modifier
) {
    val currentSong by viewModel.displaySong.collectAsState()
    // 歌名/歌手秒切流：快切时标题立刻换、封面等停下来再换（2026-12-19 用户口径）
    val titleSong by viewModel.displayTitleSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    // 演示模式（2026-11-09 用户口径更正）：允许切换播放/暂停**状态**（按钮图标跟着变），
    // 只是不真的出声、也不让进度走动。所以按钮的可视状态取演示态的假播放标志，
    // 其余依赖 isPlaying 的动画（封面旋转、歌词滚动）仍保持定格不动。
    val playbackDemoMode by viewModel.playbackDemoMode.collectAsState()
    val playbackDemoPlaying by viewModel.playbackDemoPlaying.collectAsState()
    // 「现在算不算演示态」= 打开开关或仍在等曲库/地址。跟播放控制的门闩同源，
    // 不能只看 playbackDemoMode：等待窗口里它是 false，图标就会读真实 isPlaying（恒 false），
    // 点了完全没反应（2026-11-09「歌词界面那个还是点不了变成暂停图标」）。
    val playbackDemoRequested by viewModel.playbackDemoRequested.collectAsState()
    val demoActive = playbackDemoMode || playbackDemoRequested
    val effectivePlaying = if (demoActive) playbackDemoPlaying else isPlaying
    // ⚠️ progress **不在这里** collect。
    //
    // 进度是 250ms 一次的高频状态，而它只被进度条（draw 期）、时间文字与下载环用到。
    // 之前写成 `val progress by viewModel.progress.collectAsState()`，
    // 结果是每 250ms 整个播放界面（含封面、控件、布局计算）全部重组一遍 ——
    // 这是"不如 Melox 流畅"的主要原因之一。
    //
    // ⚠️ 但也不能用 derivedStateOf { viewModel.progress.value }（599b7b0e 的写法）：
    // StateFlow.value **不是快照状态**，derivedStateOf 对它永不失效——进度条/时间/下载环
    // 全部冻结，只能重开播放界面（2026-10-24 用户反馈）。
    // 正确做法与歌词页一致：remember 一个快照 State + 收集协程搬运，
    // 写入只让**读取方**（进度条 draw / 时间文字 / 下载环）失效，本函数不重组。
    val progressState = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        viewModel.progress.collect { progressState.longValue = it }
    }
    val duration by viewModel.duration.collectAsState()
    val playMode by viewModel.playModeState.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    // 下载转圈只跟随**当前歌曲**的下载任务（2026-10-24 用户口径）：切歌后上一首的下载
    // 在后台继续，但环不再显示 —— currentDownloadItem 是下载发起时的歌曲，与当前歌做身份比对
    val currentDownloadItem by viewModel.currentDownloadItem.collectAsState()
    val isDownloadingCurrentSong = downloadState == ShareButtonState.Downloading &&
        currentDownloadItem != null && currentSong != null &&
        currentDownloadItem?.identityKey() == currentSong?.identityKey()
    // 下载/分享进度只在按钮转圈里用：同样快照 State + 收集协程，避免下载中整个播放界面反复重组
    val downloadProgressState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        viewModel.downloadProgress.collect { downloadProgressState.floatValue = it }
    }
    val shareProgress by viewModel.shareProgress.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isCompact = isSplitLayout
    // 编辑模式（长按封面区空白处进入）：界面整体缩为预览卡（缩放在 PlayerOverlayScreen 根 Box），
    // 这里只需要在编辑态收掉入口手势，防止覆盖层之外再次触发 enter 重置未提交的草稿。
    val bottomActionsEditing = bottomActionsEditState?.active == true
    // 「长按封面/封面区空白处进编辑」不再单独成层（原 blankEditGestureModifier 已删）：
    // detectTapGestures 起手即 down.consume、awaitFirstDown 拒绝已消费 down，它与双击层
    // 叠挂会把双击整个饿死（2026-10-30 竖屏"双击切换和暂停都没效果"根因）。长按进编辑
    // 已并入下方 coverTapEditModifier（双击+长按同一个 detectTapGestures）。
    // 双击封面 = 播放 / 暂停（与平板下播放界面同一口径，2026-10-27 起手机竖屏 / 横屏也有）。
    // ⚠️ 手机上只挂双击、不挂长按：手机没有沉浸态可切，长按在手机上是「进编辑模式」的语义，
    // 不能在这里抢走（平板的 coverGestureModifier 是长按切沉浸 + 双击播放）。
    // （双击的分区逻辑见下方 coverDoubleTapModifier —— 需要引用 setPrevDirection/setNextDirection，
    //   所以创建挪到了它们之后。）
    // 字号按屏幕「物理对角线」连续缩放，而不是手机/平板二分：
    // 之前 8 寸平板被二分阈值判成平板、套 30sp，短歌名直接顶到上限显得过大。
    // 现用 sqrt(wDp²+hDp²)（≈英寸×160）做连续插值，6 寸手机→14 寸平板平滑过渡，
    // 小平板不再被放大过头，大平板依旧够大。
    val cfg = LocalConfiguration.current
    val diagonalDp = sqrt(
        (cfg.screenWidthDp * cfg.screenWidthDp + cfg.screenHeightDp * cfg.screenHeightDp).toDouble()
    ).toFloat()
    val fontT = ((diagonalDp - 900f) / (2200f - 900f)).coerceIn(0f, 1f)
    // 歌词排版偏好（编辑面板「外观」）：字号缩放 / 字重 / 居中（Melox lyricFontScale /
    // lyricFontWeight / centerLyrics 口径）。字号基准仍按屏幕对角线插值，缩放档位乘在其上。
    val lyricFontScale = com.sennagiapp.mgaide.ui.settings.rememberLyricFontScaleState().value
    val lyricFontWeightInt = com.sennagiapp.mgaide.ui.settings.rememberLyricFontWeightState().value
    val lyricsCenterAligned = com.sennagiapp.mgaide.ui.settings.rememberLyricsCenterAlignedState().value
    val lyricMainFontWeight = androidx.compose.ui.text.font.FontWeight(lyricFontWeightInt)
    val lyricAlignPosition = if (lyricsCenterAligned) 0.5f else 0.35f
    val lyricHorizontalAlignment =
        if (lyricsCenterAligned) Alignment.CenterHorizontally else Alignment.Start
    val lyricTextAlign = if (lyricsCenterAligned) TextAlign.Center else TextAlign.Start
    val lyricTransformOrigin =
        if (lyricsCenterAligned) TransformOrigin(0.5f, 0.5f) else TransformOrigin(0f, 0.5f)

    val lerpSp = { a: Float, b: Float -> (a + (b - a) * fontT).sp }
    // ⚠️ 歌名字号对齐**歌词页那一行**（播放界面歌词视图顶部的封面+歌名行）：
    // 那边用的是 `MaterialTheme.typography.titleLarge`，并非写死的 28sp。
    // 之前我按 HandheldLyricsScreen 里的 28sp 去对齐，那个其实是"无歌词时的占位文字"，
    // 不是歌词页标题 —— 结果播放界面反而比歌词页大了一圈。
    // 这里直接取同一套 typography，两处逐像素同大。
    val songBaseSp = MaterialTheme.typography.titleLarge.fontSize
    // 下限也锁成同一个值：长标题不再把字号压低（靠 marquee 滚动 + 省略号）。
    val songMinSp = songBaseSp
    val artistBaseSp = lerpSp(14f, 17f)
    val artistMinSp = lerpSp(12f, 14f)
    val horizontalPadding = if (isCompact) 36.dp else 24.dp

    // 小屏横屏（窗口高度 < 480dp，对齐 miuix isLargeScreen 的高度阈值）：
    // 悬浮弹窗（WindowDialog）内容做真实布局级等比缩小——通过覆盖 LocalDensity 实现，
    // 避免 graphicsLayer 视觉缩放不改变布局约束、内容仍溢出被裁的问题
    val baseDensity = LocalDensity.current
    val compactDialogDensity = if (LocalConfiguration.current.screenHeightDp < 480) {
        Density(
            density = baseDensity.density * (LocalConfiguration.current.screenHeightDp / 480f).coerceIn(0.72f, 1f),
            fontScale = baseDensity.fontScale,
        )
    } else baseDensity



// Timer dialog state
    var showTimerDialog by remember { mutableStateOf(false) }
    var timerHours by remember { mutableStateOf(0) }
    var timerMinutes by remember { mutableStateOf(30) }
    var tempTimerHours by remember { mutableIntStateOf(0) }
    var tempTimerMinutes by remember { mutableIntStateOf(0) }
    var tempTimerSeconds by remember { mutableIntStateOf(0) }
    var lastTimerSeconds by remember { mutableLongStateOf(0L) }
    var scheduledTotalMinutes by remember { mutableLongStateOf(0L) }
    var pendingTimerDismiss by remember { mutableStateOf<() -> Unit>({}) }

    // 退出动画播完后再执行真正的关闭逻辑
    LaunchedEffect(showTimerDialog) {
        if (!showTimerDialog) {
            delay(400)
            pendingTimerDismiss()
        }
    }

    val dismissTimer: (() -> Unit) -> Unit = { after ->
        pendingTimerDismiss = after
        showTimerDialog = false
    }

    val TIMER_SHUTDOWN_REQUEST_CODE = 0x1001
    var triggerTimeMs by remember { mutableLongStateOf(0L) }
    val isTimerScheduled = scheduledTotalMinutes > 0
    var playCompleteMode by remember { mutableStateOf(false) }
    var isWaitingSongComplete by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableLongStateOf(0L) }

    // Persist last timer seconds
    val timerPrefs = context.getSharedPreferences("timer_prefs", android.content.Context.MODE_PRIVATE)
    LaunchedEffect(Unit) {
        lastTimerSeconds = timerPrefs.getLong("last_timer_seconds", 0L)
    }
    DisposableEffect(lastTimerSeconds) {
        timerPrefs.edit().putLong("last_timer_seconds", lastTimerSeconds).apply()
        onDispose {}
    }

    // Persist playCompleteMode
    val prefs = context.getSharedPreferences("timer_prefs", android.content.Context.MODE_PRIVATE)
    LaunchedEffect(Unit) {
        playCompleteMode = prefs.getBoolean("play_complete_mode", false)
    }
    DisposableEffect(playCompleteMode) {
        prefs.edit().putBoolean("play_complete_mode", playCompleteMode).apply()
        onDispose {}
    }

    // 冷藏弹窗已抽为全局共享组件（ColdStorageDialog，挂 NavGraph 层）：
    // 长按收藏只写 LocalColdStorageTrigger，弹窗由 NavGraph 统一渲染（歌曲详情弹窗的冷藏行共用同一实例）

    // 倒计时归零后的统一收尾逻辑：完整播放模式关闭自动切歌并在当前歌曲末位暂停
    fun onTimerExpired() {
        if (playCompleteMode) {
            viewModel.pauseWithoutAutoNext()
            scheduledTotalMinutes = 0L
            triggerTimeMs = 0L
            remainingSeconds = 0L
        } else {
            viewModel.pausePlayback()
            scheduledTotalMinutes = 0L
            triggerTimeMs = 0L
            remainingSeconds = 0L
        }
    }

    // Timer pause BroadcastReceiver (保留用于应用进程内其他组件触发)
    val receiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == "com.sennagiapp.mgaide.action.TIMER_PAUSE") {
                    onTimerExpired()
                }
            }
        }
    }
    DisposableEffect(context, splitVariant) {
        // 封面实例不含定时控件，跳过注册（控件实例会注册，避免 TIMER_PAUSE 双触发）
        if (splitVariant == PlayerSplitVariant.CoverOnly || splitVariant == PlayerSplitVariant.ImmersiveCover) {
            onDispose { }
        } else {
            val filter = IntentFilter("com.sennagiapp.mgaide.action.TIMER_PAUSE")
            val receiverObj = receiver
            androidx.core.content.ContextCompat.registerReceiver(
                context, receiverObj, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
            onDispose {
                try { context.unregisterReceiver(receiverObj) } catch (_: Exception) {}
            }
        }
    }

    // 倒计时主循环：基于 triggerTimeMs 每秒刷新，归零时触发暂停
    LaunchedEffect(isTimerScheduled, triggerTimeMs) {
        if (isTimerScheduled && triggerTimeMs > 0) {
            while (true) {
                val remain = (triggerTimeMs - System.currentTimeMillis()) / 1000
                if (remain <= 0) {
                    remainingSeconds = 0L
                    onTimerExpired()
                    break
                }
                remainingSeconds = remain
                delay(200L)
            }
        } else {
            remainingSeconds = 0L
        }
    }

    // 完整播放模式：在歌曲真正结束瞬间暂停，不等 ExoPlayer 自动切下一首
    LaunchedEffect(isWaitingSongComplete) {
        if (!isWaitingSongComplete) return@LaunchedEffect
        try {
            val startSongKey = viewModel.currentSong.value?.stableKey()
            var lastProgress = viewModel.progress.value
            while (isWaitingSongComplete) {
                val curProgress = viewModel.progress.value
                val curSongKey = viewModel.currentSong.value?.stableKey()
                // 歌曲切走了或用户主动关了弹窗 → 放弃
                if (curSongKey != startSongKey || !isWaitingSongComplete) break
                if (curProgress != lastProgress) {
                    lastProgress = curProgress
                } else {
                    // progress 300ms 没变 + 没在播放 → 歌曲真正结束，赶在自动切歌前暂停
                    delay(300L)
                    val stillNotPlaying = !viewModel.isPlaying.value
                    val stillSameKey = viewModel.currentSong.value?.stableKey() == startSongKey
                    if (stillNotPlaying && stillSameKey && isWaitingSongComplete) {
                        viewModel.pausePlayback()
                        isWaitingSongComplete = false
                        scheduledTotalMinutes = 0L
                        triggerTimeMs = 0L
                        remainingSeconds = 0L
                        break
                    }
                }
                delay(100L)
            }
        } catch (_: CancellationException) {
            // Effect cancelled
        }
    }

    fun formatCountdown(totalSeconds: Long): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }

    // AlarmManager schedule/cancel
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    fun scheduleTimerShutdown(totalSeconds: Long) {
        if (totalSeconds <= 0 || alarmManager == null) return
        scheduledTotalMinutes = totalSeconds
        val triggerTime = System.currentTimeMillis() + totalSeconds * 1000L
        triggerTimeMs = triggerTime
        val intent = Intent(context, com.sennagiapp.mgaide.receiver.TimerShutdownReceiver::class.java).apply {
            action = "com.sennagiapp.mgaide.action.TIMER_SHUTDOWN"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TIMER_SHUTDOWN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: Exception) {
        }
    }

    fun cancelTimerShutdown() {
        val intent = Intent(context, com.sennagiapp.mgaide.receiver.TimerShutdownReceiver::class.java).apply {
            action = "com.sennagiapp.mgaide.action.TIMER_SHUTDOWN"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TIMER_SHUTDOWN_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try { alarmManager?.cancel(pendingIntent) } catch (_: Exception) {}
        try { pendingIntent.cancel() } catch (_: Exception) {}
    }
    val coverCornerRadius = if (isCompact) 16.dp else 20.dp

    // 封面卡片的过渡可见性：过渡中播放界面侧那份封面由飞行层取代，这里把**底色与封面**
    // 隐掉 —— 只隐图片的话，会在正在长大的容器里留下一块空的圆角矩形。
    //（28dp 投影**不**在这条链路上：它单独一层、由下面 cardShadowAlpha 那个开关管着 ——
    //  过渡期间整圈投影交给飞行层，跟着封面一起长。）
    val sheetTransitionState = LocalPlayerSheetTransition.current
    val coverCardSheetModifier = if (sheetTransitionState != null) {
        Modifier.playerSheetFullArtworkVisibility(sheetTransitionState)
    } else {
        Modifier
    }
    // 投影的 0/1 开关。判据与飞行层的挂载判据**同源**（artworkLayerActive）：
    // 飞行层在画 ⇒ 这圈收掉（否则同一位置两张影子）；飞行层不画（落定、或位图没到位
    // 走了"两侧原生封面兜底"那条路）⇒ 这圈必须留着。
    // 因为飞行层落地那一帧画的就是**这张卡片的影子**，切换在同一帧、同一位置发生，
    // 肉眼不可见 —— 所以这里不需要任何时长（用户口径见 playerSheetCardShadowTarget）。
    //
    // ⚠️ 判据必须用 derivedStateOf 收口（与下面 contentPaddingFrozen 同口径）。
    // artworkLayerActive 的链路里连着 progress（compositorActive ← isStill ← progress），
    // 直接在组合期读会让这个两千行、带定时器/广播/SharedPreferences 的控件页，在整段
    // 展开/收起动画里**逐帧重组** —— 而它真正关心的只是"飞行层有没有在画"这一个布尔，
    // 整段过渡里只翻两次（接管 / 交还）。
    val cardShadowFollowsFlight by remember(sheetTransitionState) {
        androidx.compose.runtime.derivedStateOf {
            sheetTransitionState?.artworkLayerActive == true
        }
    }
    val cardShadowAlpha = if (sheetTransitionState == null) {
        1f
    } else {
        playerSheetCardShadowTarget(cardShadowFollowsFlight)
    }
    // 封面被飞行层接管（derivedStateOf 收口，只在边界翻转重组）——接管期间冻结呼吸
    val contentPaddingFrozen by remember(sheetTransitionState) {
        androidx.compose.runtime.derivedStateOf { sheetTransitionState?.fullArtworkReplaced == true }
    }

    // 切歌方向（+1 = next song, -1 = previous song）：改用与迷你播放器 / 歌词页
    // 同一套 ArtworkDirectionState（先置方向再切歌 + 换曲 1500ms 后自动归零）。
    //
    // 原来这里是 400ms 就归零：封面翻转要等新图解码完成才开跑，解码链一慢（在线封面、
    // 快切）方向已经被清成 0，上一首/下一首就翻成同一个方向 —— 与 ArtworkFlipShared
    // 里注释记录的那个 bug 同源。现在统一走 1500ms（覆盖解码 + 翻转两段动画）。
    val skipDirection = sharedSkipDirection ?: rememberArtworkDirection(currentSong?.identityKey())

    // Set direction on button press（先置方向，再执行切歌 —— 顺序不能反）
    fun setPrevDirection() {
        skipDirection.direction = -1
        viewModel.playPrevious()
    }
    fun setNextDirection() {
        skipDirection.direction = 1
        viewModel.playNext()
    }

    // ── 快切手势（2026-10-30 功能面板）──控制「封面手势快速切上/下一首」：
    // 「水平滑动封面」= 封面左右滑切歌（现状手势）；「双击封面两侧」= 封面左 1/3 双击
    // 上一首、右 1/3 双击下一首，中段维持既有双击播放/暂停；开关关闭 = 两种切歌手势都
    // 不可用（按钮切歌不受影响）。
    val quickSwitchEnabled = com.sennagiapp.mgaide.ui.settings.rememberQuickSwitchGestureState().value
    val quickSwitchMode = com.sennagiapp.mgaide.ui.settings.rememberQuickSwitchGestureModeState().value
    val coverSwipeSwitchedOn = quickSwitchEnabled &&
        quickSwitchMode == com.sennagiapp.mgaide.ui.settings.QuickSwitchGestureMode.SWIPE

    // 双击封面的分区逻辑（2026-10-27 口径）：默认整块 = 播放/暂停；快切方式为
    // 「双击封面两侧」时左 1/3 = 上一首、右 1/3 = 下一首、中段维持播放/暂停。
    // 分区以**挂载节点自身的宽度**为基准（竖屏=整行、平板捕捉盒=封面、沉浸态=整栏），
    // 所以节点宽度由 pointerInput 块内传入（size 只在 PointerInputScope 里有）。
    // ⚠️ 需要引用 setPrevDirection/setNextDirection，所以创建在它们之后。
    val coverDoubleTapRegionHandler: (Offset, Float) -> Unit = { offset, nodeWidth ->
        if (quickSwitchEnabled &&
            quickSwitchMode == com.sennagiapp.mgaide.ui.settings.QuickSwitchGestureMode.DOUBLE_TAP_SIDES
        ) {
            val third = nodeWidth / 3f
            when {
                offset.x < third -> setPrevDirection()
                offset.x > nodeWidth - third -> setNextDirection()
                else -> viewModel.togglePlayPause()
            }
        } else {
            viewModel.togglePlayPause()
        }
    }
    // ⚠️ detectTapGestures 起手即 down.consume()，且 awaitFirstDown() 默认要求未消费的
    // down（KDoc：down 被别处消费则整个手势被跳过）——同一命中路径上叠两层
    // detectTapGestures 时，**内层会把外层整个饿死**（2026-10-30 用户反馈竖屏
    // "双击切换和暂停都没有效果"的根因：双击层外面还套了个长按进编辑层）。
    // 因此双击与长按进编辑必须合成同一个 detectTapGestures，禁止再叠层。
    // 双击（分区切歌/播放暂停）+ 长按进编辑 合一手势层：竖屏封面区、平板横屏普通态
    // 封面区（coverAreaSwipeModifier 外侧）、手机横屏左栏（CoverOnly 整列）共用。
    // 只要双击的地方就用它 —— 单独的"只双击"层已删：它会被同一节点上的长按层饿死，
    // 且 onEnterEditMode 为 null 时本层行为与纯双击层完全一致。
    val coverTapEditModifier = Modifier.pointerInput(
        quickSwitchEnabled, quickSwitchMode, onEnterEditMode, bottomActionsEditing
    ) {
        detectTapGestures(
            onDoubleTap = { coverDoubleTapRegionHandler(it, size.width.toFloat()) },
            onLongPress = if (onEnterEditMode != null && !bottomActionsEditing) {
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEnterEditMode.invoke()
                }
            } else {
                null
            }
        )
    }

    // 手机横屏右栏（ControlsOnly）空白处：**只挂长按进编辑**，不挂双击。
    // 与左栏不同——左栏整列只有封面，双击 = 播放/暂停（或分区切歌）不会歧义；
    // 右栏是控件页，里面已经有播放键/进度条/功能键，双击空白若再抢一个"播放暂停"
    // 会与"点两下某个键"混淆，所以这里只留长按（2026-10-30 用户口径只提长按）。
    //
    // 为什么可以直接挂在整栏上：子层的 clickable（按钮）与进度条 TAP 模式在
    // down 阶段就 consume 事件，本层 detectTapGestures 的 awaitFirstDown() 默认
    // requireUnconsumed = true ⇒ 手指落在控件上时本层根本收不到 down，只有真正的
    // 空白（歌名与控件行之间的空档、上下留白）才会触发。这就是"长按按钮不误进
    // 编辑、长按空白才进编辑"的分流机制，与歌词页 enterEditFromLyrics 同一套。
    // 只有一层，不存在 detectTapGestures 叠层互相饿死的问题。
    val enterEditLongPressModifier = if (onEnterEditMode != null && !bottomActionsEditing) {
        Modifier.pointerInput(onEnterEditMode) {
            detectTapGestures(
                onLongPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEnterEditMode.invoke()
                }
            )
        }
    } else {
        Modifier
    }

    // 「双击封面两侧」方式是否生效：coverGestureModifier（平板捕捉盒/沉浸整栏）据此把
    // 双击从播放/暂停切换成分区切歌——它必须自己处理双击，不能靠外层再挂一层
    // detectTapGestures（会双触发或互相饿死）。
    val doubleTapSidesActive = quickSwitchEnabled &&
        quickSwitchMode == com.sennagiapp.mgaide.ui.settings.QuickSwitchGestureMode.DOUBLE_TAP_SIDES

    // 竖屏封面区的左右滑切歌：与平板同一套手势，但消费事件走 **Initial pass** ——
    // 竖屏封面嵌在「封面 ↔ 歌词」横向 pager 里，pager 的 slop 检测一旦拿到未消费的
    // 横向位移就会连页面一起滑（切歌 + 翻页同时发生），必须在它之前先把事件吃掉。
    // （手机横屏左栏没有 pager，用 Main pass 的默认版本即可，见 coverSwipeModifier。）
    // 快切手势关或为双击方式时不挂（2026-10-30）。
    val portraitCoverSwipeModifier = if (coverSwipeSwitchedOn) {
        rememberCoverTrackSwipeModifier(
            onPrevious = { setPrevDirection() },
            onNext = { setNextDirection() },
            pass = PointerEventPass.Initial
        )
    } else {
        Modifier
    }

    // 播放/暂停封面缩放：播放全尺寸，真正暂停才缩小（缓冲卡顿/拖动进度条不缩）。
    // 先快后慢：DecelerateEasing(3) = 1-(1-t)^6，20% 时间走完 ~74% 路程，
    // 起步最快、长尾缓停（弹簧从静止起步天生慢启动，线性感来源，弃用）
    val isPlaybackIntended by viewModel.isPlaybackIntended.collectAsState()
    // 加载态（缓冲/切歌/队列重建空窗）：见下方 isPlayingNow 的口径说明
    val isPlaybackLoading by viewModel.isPlaybackLoading.collectAsState()
    var isScrubbing by remember { mutableStateOf(false) }
    // ── 封面"呼吸"（照抄 Melox）：用**内边距**收缩，而不是缩放 ──
    //
    // Melox 的 FullPlayerScreen：
    //   artworkPadding = animateDpAsState(
    //       if (playWhenReady) PLAYER_ARTWORK_PLAYING_PADDING (6dp)
    //       else PLAYER_ARTWORK_PAUSED_PADDING (24dp),
    //       spring(dampingRatio = 0.6f, stiffness = 200f))
    // 播放时封面放大到近乎贴边、暂停时四周留出 24dp —— 这是"内容区域"的变化，
    // 不是 graphicsLayer 缩放，所以圆角/阴影粗细都不会跟着变形。
    //
    // ⚠️ 原来 MGAide 用的是 scale 0.92 + tween(380, DecelerateEasing)：
    // 缩放会把圆角和阴影一起缩小（阴影看起来"变细"），而且时机是"暂停即缩"。
    // 现在改成 padding，时序与曲线都跟 Melox 一致。
    // 收缩的判据是"**用户是不是按了暂停**"，而不是"此刻有没有出声"：
    // isPlaying 在缓冲/切歌/准备阶段本来就是 false，用它当判据会让封面在
    // 加载中途缩一下、出声后又涨回去（2026-10-26 用户反馈"加载时和切上下一首
    // 都会触发暂停的缩小动画"）。所以：
    //   - Intended：playWhenReady 且非 IDLE/ENDED —— 缓冲也算在播；
    //   - Loading：有播放意图但还没真正出声 —— 兜住切歌瞬间那一两帧 STATE_IDLE。
    // 两者都为 false 只剩"用户真的暂停/停止"，这时才收缩。
    //
    // 演示模式（2026-11-09 用户口径："播放暂停时的封面缩放要跟着变呀，不要因为演示模式
    // 不播放就不变了"）：封面的放大/收缩跟随按钮的**假播放标志**，和图标同步 ——
    // 点播放就涨到 6dp、点暂停就缩回 24dp，只是进度条与歌词仍停在 2:55。
    val isPlayingNow = if (demoActive) {
        playbackDemoPlaying
    } else {
        isPlaybackIntended || isPlaybackLoading
    }
    val artworkPadding by animateDpAsState(
        targetValue = if (isPlayingNow) 6.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f),
        label = "playerArtworkPadding",
    )
    val infoVerticalPadding = if (isCompact) 12.dp else 16.dp
    // 控制区距屏幕底部至少 20dp：外层已有 navigationBarsPadding，但信息块行高、
    // 弹窗裁剪等会吃掉部分底部空间，这里保底而不是让内容继续往下挤
    val minBottomPadding = 20.dp
    val infoToControlsSpacer = if (isCompact) 14.dp else 24.dp
    // 播放/暂停、上一首/下一首图标：按用户反馈整片区域缩小（放大一倍太大）。
    // 竖屏播放键图标 82dp（原 66dp 的约 1.24 倍），其余按键按同比例缩放。
    // 按钮触控框与图标等大：可见图标就是可点区域，图标不会溢出到框外造成"点边缘没反应"。
    // 宽度预算：竖屏 55+82+55 = 192dp；分栏 42+67+42 = 151dp，均远小于可用宽度，不会互相挤压。
    // 播放控制尺寸：照搬 Melox 的图标/触控区分口径
    // （Melox: 侧键图标 26dp、播放键 42dp；触控区 56dp / 72dp）
    // MGAide 原来把按钮和图标设成一样大（55/82），图标会顶满触控区、按压时显得笨重。
    // 这里按 Melox 的比例：图标比触控区小一圈，留出按压与视觉呼吸空间。
    val prevNextButtonSize = if (isCompact) 44.dp else 56.dp   // 触控区
    val prevNextIconSize = if (isCompact) 22.dp else 26.dp     // 图标
    val playButtonSize = if (isCompact) 56.dp else 72.dp       // 触控区
    val playIconSize = if (isCompact) 34.dp else 42.dp         // 图标
    val bottomIconButtonSize = if (isCompact) 40.dp else 44.dp
    val bottomIconSize = if (isCompact) 20.dp else 22.dp
    val timeFontSize = if (isCompact) 11.sp else 12.sp
    // 封面下方固定轨道（进度条 + 主控键 + 功能键）的高度估算：只用于封面可用高度的
    // 首帧兜底（布局完成后由 onSizeChanged 实测接管），宁大勿小——估小了封面会比
    // 可用区高、纵向压到歌名。
    val progressRowHeight = 34.dp
    val controlsButtonsHeight = playButtonSize + bottomIconButtonSize + 12.dp
    val songInfoEstimateHeight = 56.dp

    // 歌名/艺术家 + 收藏按钮。favoriteAlpha 供沉浸态把收藏按钮淡出；
    // centerProgress / centerSpan 供大屏横屏沉浸态把标题**连续滑**到大专辑图的竖直中线上
    // （2026-10-26 用户口径：要连贯位移，不要到位后瞬间切对齐方式）。
    val favoriteIconSize = if (isCompact) 22.dp else 28.dp
    val songInfoContent: @Composable (Modifier, Float, Float, Dp) -> Unit =
        { songInfoModifier, favoriteAlpha, centerProgress, centerSpan ->
        // 用 Box 而不是 Row + weight：收藏按钮改为叠在右端，文字区恒为满宽减按钮位，
        // 这样进出沉浸时 AutoFit 可用宽度不变、字号不会跳；居中靠文字自身位移完成
        Box(modifier = songInfoModifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 恒留收藏按钮位（等价于原来 Row + weight(1f) 的兄弟布局）
                    .padding(end = favoriteIconSize),
            ) {
                AutoFitSongText(
                    text = titleSong?.title ?: currentSong?.title ?: "No Song",
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    minSp = songMinSp,
                    maxSp = songBaseSp,
                    centerProgress = centerProgress,
                    centerSpan = centerSpan,
                    onLongClick = {
                        copySongFieldToClipboard(haptic, clipboard, context, tr("歌名", ja = "曲名", en = "Title", hk = "歌名"), titleSong?.title ?: currentSong?.title)
                    }
                )
                AutoFitSongText(
                    text = titleSong?.artist ?: currentSong?.artist ?: "Unknown Artist",
                    color = accentColor.copy(alpha = 0.7f),
                    minSp = artistMinSp,
                    maxSp = artistBaseSp,
                    centerProgress = centerProgress,
                    centerSpan = centerSpan,
                    onLongClick = {
                        copySongFieldToClipboard(haptic, clipboard, context, tr("歌手", ja = "アーティスト", en = "Artist", hk = "歌手"), titleSong?.artist ?: currentSong?.artist)
                    }
                )
            }

            val favoriteKeys by viewModel.favoriteKeys.collectAsState()
            val fmFavoriteIndices by viewModel.fmFavoriteIndices.collectAsState()
            val isFav = remember(currentSong, favoriteKeys, fmFavoriteIndices) {
                viewModel.isFavorite(currentSong ?: MusicItem())
            }
            val isColdStored = currentSong?.let { viewModel.isColdStored(it) } ?: false
            // 冷藏入口不再在收藏按钮上（旧的长按收藏已移除，2026-10-24 用户口径）：
            // 统一收敛到歌曲详情弹窗（MusicActionSheet）收藏行下方的「冷藏」行，
            // 冷藏弹窗本身由 NavGraph 层的 ColdStorageDialog 全局统一渲染。

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .graphicsLayer { alpha = favoriteAlpha }
            ) {
                BounceIconButton(
                    onClick = { currentSong?.let { viewModel.toggleFavorite(it) } },
                ) {
                    Icon(
                        imageVector = if (isFav || isColdStored) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isColdStored) Color(0xFF64B5F6) else if (isFav) Color.Red else accentColor,
                        modifier = Modifier.size(favoriteIconSize)
                    )
                }
            }
        }
    }

    // 进度条 + 时间 + 传输控制 + 底部图标（沉浸态下整体向下滑出并淡出）
    val controlsBodyContent: @Composable (Modifier) -> Unit = { bodyModifier ->
        Column(modifier = bodyModifier) {
            Spacer(modifier = Modifier.height(infoToControlsSpacer))

            // Interactive Progress Bar
            var scrubProgress by remember { mutableStateOf<Float?>(null) }
            // 拖动歌词标签的数据源：只有拖动中才读它查行，平时仅维持一份引用
            val scrubLyricLines by viewModel.lyricsLines.collectAsState()
            InteractiveProgressBar(
                // 延迟读取：VM 进度更新（约 250ms 一次）只触发 draw 重绘，不再重组本组件
                progressProvider = { if (duration > 0) progressState.longValue.toFloat() / duration else 0f },
                duration = duration,
                onSeek = { viewModel.seekTo(it) },
                seekBarMode = seekBarMode,
                onScrubbingChange = { isScrubbing = it },
                // 拖动实时进度 → 左下时间标签实时跟随（2026-10-30 用户口径）
                onScrubProgress = { scrubProgress = it },
                // 切歌清 seek 对账残留（见 InteractiveProgressBar.resetKey）
                resetKey = listOf(currentSong?.identityKey(), duration),
                // 轨道未填充部分的半透：标准图实测 0.20（原来 0.30 偏亮，
                // 换成 0.20 后条身坡道的亮度才是标准图量到的那组数）
                trackColor = accentColor.copy(alpha = 0.2f),
                fillColor = accentColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 2026-12-16 用户「没有蓝牙设备名但开关开着时，还是会导致右侧的总时长跑到左侧」的教训：
            // 中间标签**必须始终组合、始终占位**（哪怕没有文字），右侧时长才不会被拽到左侧。
            // 标签组件内部 Layout 常驻，这里用 weight(1f) 让它稳定承接两侧之间的全部宽度。
            //
            // 2026-12-19 用户「拖动进度条时显示歌词和有蓝牙设备名称显示在下面时，都会把进度条
            // 及其上方内容往上顶一顶。请你优化一下，不要变化高度」+「中间那一行歌词/蓝牙名称文案
            // 的水平对齐没有对齐左右侧的时间」：标签 11sp 与两侧时长 12sp 字号不同、行高也不同。
            // 原来用 Box + 各自 align 居中：标签一出现就把本行撑高（控制区底部对齐 → 顶端往上长，
            // 进度条及以上跟着上移）；改 matchParentSize 后不撑高了，但几何居中让 11sp 的基线
            // 比 12sp 的偏上，文字看起来「浮」在上面、没对齐。
            // 现改为 Row + alignByBaseline()：三者共用同一条文字基线（标签容器用自定义 Layout
            // 把内部 Text 的基线透传出来，所以 alignByBaseline 对它有效）。Row 高度 = 最高子项
            // = 时长文本高度，11sp 的标签更矮、不会撑高本行 —— 标签出现与否行高都不变。
            // 标签左右让位由 weight 区域天然完成，不再需要实测时长宽度 + padding。
            Row(modifier = Modifier.fillMaxWidth()) {
                LyricsTimeText(
                    progressState = progressState,
                    duration = duration,
                    color = accentColor.copy(alpha = 0.7f),
                    fontSize = timeFontSize,
                    scrubProgress = scrubProgress,
                    modifier = Modifier.alignByBaseline(),
                )
                // 蓝牙设备名与两侧时长同一行、居中（2026-12-06 用户「蓝牙设备名称要显示在
                // 进度条左右两边数字时长那的同一行」）。
                // 拖动进度条时这一位换成当前拖动位置的歌词（2026-12-19 用户口径）：
                // 歌词淡入、蓝牙名暂退，松手反向；长句在两侧时长之间省略。
                com.sennagiapp.mgaide.ui.components.ScrubLyricLabel(
                    scrubProgress = scrubProgress,
                    duration = duration,
                    lyricsLines = scrubLyricLines,
                    accentColor = accentColor,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline(),
                )
                Text(
                    formatTime(duration),
                    color = accentColor.copy(alpha = 0.7f),
                    fontSize = timeFontSize,
                    modifier = Modifier.alignByBaseline(),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            
            // Main Play Controls
            // ⚠️ 这一组（上一首 / 播放暂停 / 下一首）照搬 Melox：
            // - 图标用 Melox 的矢量资源（mg_ic_player_*）；上/下一首由"三角形 + 竖条"两个图层拼成；
            // - 播放↔暂停：AnimatedContent + playerControlIconTransition()（淡入淡出 + 0.72 缩放）；
            // - 上/下一首：TrackSkipIconMotion —— 三角形前冲后归位、竖条延迟冲出并弹簧归位、
            //   整体缩到 0.82 再弹回、竖条高度压到 0.84 再弹回（两个图层错位运动）；
            // - 按压反馈统一走 rememberPlayerControlPressFeedback（0.94 缩放）。
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MeloxTrackSkipButton(
                    direction = -1,
                    tint = accentColor,
                    iconSize = prevNextIconSize,
                    touchSize = prevNextButtonSize,
                    onClick = { setPrevDirection() },
                )

                MeloxPlayPauseButton(
                    playing = effectivePlaying,
                    tint = accentColor,
                    iconSize = playIconSize,
                    touchSize = playButtonSize,
                    onClick = { viewModel.togglePlayPause() },
                )

                MeloxTrackSkipButton(
                    direction = 1,
                    tint = accentColor,
                    iconSize = prevNextIconSize,
                    touchSize = prevNextButtonSize,
                    onClick = { setNextDirection() },
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 底部功能按钮（播放模式/下载/更多/定时/播放列表）：
            // 顺序与显隐由用户自定义（竖屏长按封面进入编辑模式，配置存 prefs 的 player_bottom_actions）
            val renderBottomAction: @Composable (PlayerBottomAction) -> Unit = { action ->
                when (action) {
                PlayerBottomAction.MODE -> {
                // Mode Button（miuix 风格矢量图标：0=顺序 1=单曲 2=随机）
                val modeIconRes = when (playMode) {
                    1 -> AppIcons.ResId_PlayRepeatOne
                    2 -> AppIcons.ResId_PlayShuffle
                    else -> AppIcons.ResId_PlayOrder
                }
                PlayerBottomIconButton(
                    onClick = { viewModel.togglePlayMode() },
                    contentDescription = "Mode",
                    size = bottomIconButtonSize,
                    iconSize = bottomIconSize,
                    tint = accentColor,
                    painter = painterResource(modeIconRes),
                )
                }
                PlayerBottomAction.DOWNLOAD -> {
                // Download（2026-10-24 用户口径：市场详情页同款交互）——
                // 点击下载图标：与播放/暂停切换同一套缩放过渡（playerControlIconTransition）
                // 切到下载转圈（环形进度）；下载成功后同一套过渡切回下载图标
                AnimatedContent(
                    // 只在「当前歌曲」有下载在跑时才切转圈：切歌后上一首的下载继续但环隐藏
                    targetState = isDownloadingCurrentSong,
                    transitionSpec = { playerControlIconTransition() },
                    label = "playerDownloadStateIcon"
                ) { downloading ->
                    if (downloading) {
                        Box(
                            modifier = Modifier.size(bottomIconButtonSize),
                            contentAlignment = Alignment.Center
                        ) {
                            // 进度平滑：下载回调是分块跳变的，环上做 200ms 补间（与市场变形按钮同口径）
                            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = downloadProgressState.floatValue.coerceIn(0f, 1f),
                                animationSpec = androidx.compose.animation.core.tween(200),
                                label = "playerDownloadRing"
                            )
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.size(28.dp),
                                color = accentColor,
                                strokeWidth = 2.5.dp,
                                trackColor = accentColor.copy(alpha = 0.25f),
                                // M3 1.4 默认轨道缺口归零，保持圆环连贯（与市场下载圈同款观感）
                                gapSize = 0.dp,
                            )
                            // 中心小方块（应用商店下载标记）：点击取消下载——
                            // 上版漏了这个，取消只能去下载管理页
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor)
                                    .clickable {
                                        currentSong?.let { viewModel.cancelMusicDownload(it) }
                                    }
                            )
                        }
                    } else {
                        PlayerBottomIconButton(
                            onClick = {
                                runCatching {
                                    currentSong?.let {
                                        viewModel.downloadMusicWithProgress(context, it) {
                                            Toast.makeText(context, tr("下载完成", ja = "ダウンロード完了", en = "Download complete", hk = "下載完成"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }.onFailure { it.printStackTrace() }
                            },
                            contentDescription = "Download",
                            size = bottomIconButtonSize,
                            iconSize = bottomIconSize,
                            tint = accentColor,
                            painter = painterResource(AppIcons.ResId_Download),
                        )
                    }
                }
                }
                PlayerBottomAction.DETAIL -> {
                // Open Music Action Sheet (long press detail sheet)
                PlayerBottomIconButton(
                    onClick = { onOpenMusicActionSheet() },
                    contentDescription = "More",
                    size = bottomIconButtonSize,
                    iconSize = bottomIconSize,
                    tint = accentColor,
                    imageVector = MgaideIcons.MoreCircle,
                )
                }
                PlayerBottomAction.TIMER -> {
                // Timer（2026-10-28 用户口径：图标换成 Melox 项目的 ic_player_sleep_timer）
                PlayerBottomIconButton(
                    onClick = {
                        val last = lastTimerSeconds
                        tempTimerHours = (last / 3600).toInt()
                        tempTimerMinutes = ((last % 3600) / 60).toInt()
                        tempTimerSeconds = (last % 60).toInt()
                        showTimerDialog = true
                    },
                    contentDescription = "Timer",
                    size = bottomIconButtonSize,
                    iconSize = bottomIconSize,
                    tint = accentColor,
                    painter = painterResource(R.drawable.mg_ic_player_sleep_timer),
                )
                }
                PlayerBottomAction.PLAYLIST -> {
                // Playlist
                PlayerBottomIconButton(
                    onClick = onShowPlaylist,
                    contentDescription = "Playlist",
                    size = bottomIconButtonSize,
                    iconSize = bottomIconSize,
                    tint = accentColor,
                    painter = painterResource(AppIcons.ResId_Playlist),
                )
                }
                }
            }
            // 编辑态下按钮行也按草稿渲染（预览卡实时反映排序/显隐）；
            // 编辑控件在 PlayerEditModeOverlay 覆盖层的面板里，这里不放编辑器
            // 隐藏部分按钮后，剩下的按「可见数量」等分整行、各自在槽位居中，
            // 不再用 SpaceBetween 把首尾两个钉在屏幕两边（2026-11-02 用户口径：
            // "隐藏了一些控件后，剩下的应自动调整一下间距，而不是留在原位。
            // 比如我剩下播放模式和列表时，它俩应该往中间靠，而不是留在两边"）。
            // 全部显示时仍保持原来的 SpaceBetween，默认观感不变。
            val visibleBottomActions = bottomActions.visible
            val bottomActionsAutoSpread =
                visibleBottomActions.size < PlayerBottomAction.entries.size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (bottomActionsAutoSpread) Arrangement.Start else Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleBottomActions.forEach { action ->
                    if (bottomActionsAutoSpread) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            renderBottomAction(action)
                        }
                    } else {
                        renderBottomAction(action)
                    }
                }
            }
        }
    }

    // 兼容既有调用点：歌名信息 + 控制体合成一个整体（非沉浸分支行为不变）
    val controlsContent: @Composable (Modifier) -> Unit = { controlsModifier ->
        Column(modifier = controlsModifier) {
            songInfoContent(Modifier.fillMaxWidth(), 1f, 0f, 0.dp)
            controlsBodyContent(Modifier.fillMaxWidth())
        }
    }

    if (isCompact) {
        // 封面手势（2026-10-24 用户口径，仅大屏横屏左栏挂载；竖屏 pager / 手机横屏不受影响）：
        // 长按 = 进/退沉浸模式（原双击）；双击 = 播放/暂停；左右滑 = 切上一首/下一首。
        // 「双击封面两侧」方式下双击换成分区逻辑（本节点宽度的左1/3上一首/右1/3下一首/
        // 中段播放暂停）——本层是命中路径上唯一的 detectTapGestures（捕捉盒），分区必须
        // 在这里做，外层再挂一层会互相饿死/双触发；pointerInput 带 mode 键，切换方式后即时重启。
        val coverGestureModifier = if (onCoverDoubleClick != null) {
            Modifier.pointerInput(onCoverDoubleClick, onCoverSingleTap, quickSwitchEnabled, quickSwitchMode) {
                detectTapGestures(
                    onLongPress = { onCoverDoubleClick.invoke() },
                    // 自动沉浸：单击专辑图立刻退出（有 onTap 时单击会等双击超时才派发，
                    // 这是 detectTapGestures 的固有语义，换来双击播放/暂停不被抢走）
                    onTap = onCoverSingleTap?.let { tap -> { _: androidx.compose.ui.geometry.Offset -> tap() } },
                    onDoubleTap = if (doubleTapSidesActive) {
                        { coverDoubleTapRegionHandler(it, size.width.toFloat()) }
                    } else {
                        { viewModel.togglePlayPause() }
                    },
                )
            }
        } else Modifier
        // 左右滑切歌（平板 / 手机横屏左栏 / 手机竖屏封面统一这一套，2026-10-27）：
        // 横向拖动越过阈值（宽度的 1/4）触发，左滑 = 上一首，右滑 = 下一首。
        // 以前只有平板（onCoverDoubleClick != null）才挂，现在手机竖屏/横屏也要。
        // 快切手势关或为「双击封面两侧」方式时不挂（2026-10-30）。
        val coverSwipeModifier = if (coverSwipeSwitchedOn) {
            rememberCoverTrackSwipeModifier(
                onPrevious = { setPrevDirection() },
                onNext = { setNextDirection() }
            )
        } else {
            Modifier
        }
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            // 340dp 上限只服务于「手机横屏」那几栏（窄栏历史口径）。
            // 大屏横屏左栏不套这个上限，见下方 halfContentWidth。
            val contentWidth = minOf((maxWidth - horizontalPadding * 2).coerceAtLeast(0.dp), 340.dp)
            if (immersiveActive != null) {
                // 大屏横屏左栏：普通态↔沉浸态放在同一布局内按进度 t 连续过渡。
                // 封面：布局尺寸恒定（取沉浸态尺寸），放大/缩小 + 左缘位移全走 graphicsLayer
                //（纯绘制矩阵，不重排）—— 与迷你播放器→播放界面的共享封面同一套手法。
                // 文字块：宽度/左缘插值（重排代价小）；控制区：向下滑出 + 淡出 + 高度收起。
                // （旧实现用 Crossfade 在两个不同布局间硬切，封面会瞬间跳变。）
                val immersive = immersiveActive
                val t by animateFloatAsState(
                    targetValue = if (immersive) 1f else 0f,
                    animationSpec = tween(320),
                    label = "immersiveMorph"
                )
                // 封面区（weight(1f) 那一格）的高度用 onSizeChanged **实测**；首帧还没量到时
                // 退回估算兜底。实测值让"封面不超过封面区"变成精确约束，而估算只影响第一帧
                //（用户平板上宽度先触顶，估算根本轮不到生效）。
                val layoutDensity = LocalDensity.current
                var coverAreaHeight by remember { mutableStateOf(0.dp) }
                val controlsBodyEstimateHeight =
                    songInfoEstimateHeight + infoToControlsSpacer +
                        progressRowHeight + controlsButtonsHeight + minBottomPadding
                val artworkAvailableHeight = if (coverAreaHeight > 0.dp) {
                    coverAreaHeight
                } else {
                    (maxHeight - controlsBodyEstimateHeight).coerceAtLeast(0.dp)
                }
                // ── 大屏横屏左栏：宽度自适应自己那一半 ──
                //
                // 这一栏是 Row 里 weight(1f)，宽度就是横屏的左 1/2。内容宽度取「栏宽 − 两侧
                // padding」，不再被手机横屏的 340dp 上限压住 —— 那个上限会让平板上封面/进度条
                // 一律固死在 340dp 居中，只有进沉浸才放大，普通态与沉浸态尺寸割裂
                //（2026-10-26 用户口径：控制区按左 1/2 自适应，专辑图等比例跟着放大）。
                // 封面仍是正方形：边长 = min(内容宽, 封面区实测高)，所以宽度涨上去后高度
                // 同步等比放大，超过可用高度时按高度收边，绝不变形成矩形。
                // 两侧留白单独加宽一档（36 → 48dp）：宽度吃满左半屏后，平板上有更足的
                // 左右呼吸位才不显得贴边；只作用于大屏横栏，手机横屏那几栏仍是 36dp。
                val columnPadding = 48.dp
                val halfContentWidth = (maxWidth - columnPadding * 2).coerceAtLeast(0.dp)
                // ── 横屏普通态封面：**与进度条两端对齐** ──
                //
                // 进度条组件铺满 halfContentWidth 且无内边距（轨道从 0 画到边），封面取同宽、
                // 同为中心放置（stackedCoverLeft == blockLeft），左右两端自然与进度条共线 ——
                // 这是用户在平板上熟悉的观感。Melox 的 内容宽−56dp 会把封面缩得比
                // 进度条窄一圈，不用。高度吃不满时按封面区实测高度收缩。
                // 留 16dp 呼吸位：宽度吃满后封面常常由高度封顶，不留空隙的话专辑图底边
                // 会直接顶到歌名（歌名块没有上内边距）
                val stackedCoverSize = minOf(
                    halfContentWidth,
                    (artworkAvailableHeight - 16.dp).coerceAtLeast(0.dp)
                )
                // 沉浸态封面 = min(栏宽-2pad, 栏高-底部歌名区)。预留 88dp 给歌名/艺术家，避免溢出。
                val immersiveCoverSize =
                    minOf(halfContentWidth, (maxHeight - 88.dp).coerceAtLeast(0.dp))
                // ⚠️ 封面**不参与布局插值**：布局尺寸恒定取沉浸态尺寸，过渡只改绘制层矩阵
                //（graphicsLayer 的 scale / translationX，见下）。若让 `size` 每帧变化，卡片每帧都要
                // 重新 measure，并连带重算 28dp 投影的 outline —— 和迷你播放器→播放界面那套
                // "共享封面只有 scale 矩阵在动" 相比，就会显得顿、不连贯。
                // 由终点往回缩：t=1 时 morphScale=1（就是布局尺寸本身）。
                val stackedScale = if (immersiveCoverSize.value > 0.1f) {
                    (stackedCoverSize.value / immersiveCoverSize.value).coerceIn(0.25f, 1f)
                } else 1f
                val morphScale = stackedScale + (1f - stackedScale) * t
                val stackedCoverLeft = (maxWidth - stackedCoverSize) / 2f
                // 缩放原点固定在「布局左缘的垂直中线」⇒ t=1 时封面左缘就是栏内 padding 起点
                //（与歌名/艺术家左缘共线）；普通态再靠 translationX 把封面推回居中位置，
                // 于是"左缘对齐"在两端都成立，中间过程也是同一条直线。
                val coverTx = (stackedCoverLeft - columnPadding) * (1f - t)
                // 内容块宽度恒为栏内可用宽（普通态=沉浸态），不再随沉浸进度插值：
                // 宽度已经吃满左 1/2，两种状态没有宽度差可插，省掉一次每帧重排
                val blockWidth = halfContentWidth
                // 沉浸态让歌名/艺术家**上提**去贴近专辑图底边，专辑图本身一个像素都不动。
                // 专辑图在封面区内垂直居中 ⇒ 其底边距封面区底 = (封面区高 - 封面高)/2；
                // 把内容块上提同样的距离就能贴住它（再留呼吸位，不至于顶死）。
                // 呼吸位 12dp → 32dp（2026-10-26 用户口径：标题不要贴图、要再往下落 20dp）。
                // 封面区高用实测（它会随控制区显隐一起变），上提量再乘 t ⇒ 普通态恒为 0。
                // ⚠️ y 轴向下为正 ⇒ 「上提」必须取**负值**。第一版漏了负号，等于把内容块
                // 往下推：歌名离专辑图更远、还被推出屏幕底边。
                val immersiveLiftY = -(
                    ((coverAreaHeight - immersiveCoverSize) / 2f - 32.dp)
                        .coerceAtLeast(0.dp)
                    ) * t
                // 左缘恒为栏内 padding 起点（宽度吃满后无需再从中缝平移过来）
                val blockLeft = columnPadding
                // 普通态封面区的左右滑切歌（2026-10-28 用户口径：触发范围精细到专辑图）：
                // 普通态视觉封面是居中的 stackedCoverSize，四周空白不再触发切歌；
                // 沉浸态的切歌直接挂封面卡片本体（布局盒=封面，见下方 PlayerCoverCard）。
                // ⚠️ 不能挂在这个 Box 的卡片布局盒上——布局盒恒为沉浸态尺寸，普通态封面
                // 视觉缩到 stackedCoverSize，四周一圈不可见边距也算封面（2026-10-25 结论）。
                // 快切手势关或为「双击封面两侧」方式时不挂（2026-10-30）。
                val coverAreaSwipeModifier = if (coverSwipeSwitchedOn) {
                    rememberCoverTrackSwipeModifier(
                        onPrevious = { setPrevDirection() },
                        onNext = { setNextDirection() },
                        artworkSizeDp = stackedCoverSize
                    )
                } else {
                    Modifier
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // 沉浸态下双击任意处退出（普通态只让封面可双击，避免误触控件）
                        // 沉浸态：长按（退沉浸）+ 双击（播放/暂停；两侧方式=分区切歌）挂整块
                        // 封面区——都在 coverGestureModifier 这一个 detectTapGestures 里，
                        // 不能再叠区域层（内层会把长按饿死）。
                        // 左右滑切歌已精细到卡片本体（下方 PlayerCoverCard.gestureModifier）
                        .then(if (immersive) coverGestureModifier else Modifier)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onSizeChanged {
                                coverAreaHeight = with(layoutDensity) { it.height.toDp() }
                            }
                            // 普通态：限封面范围的滑切歌 + 双击/长按合一层（双击=分区切歌或
                            // 播放暂停、长按=进编辑）。捕捉盒（下方 size(stackedCoverSize)
                            // 那层）命中时内层 coverGestureModifier 先消费、本层自然让位，
                            // 命中空白处时本层负责——两层各管各的区域，互不双触发。
                            .then(
                                if (immersive) Modifier
                                else coverAreaSwipeModifier.then(coverTapEditModifier)
                            )
                    ) {
                        // 普通态封面手势捕捉盒（**视觉尺寸**）：长按进沉浸 + 双击播放/暂停。
                        // ⚠️ 不能挂在下方卡片的布局盒上——布局盒恒为沉浸态尺寸，普通态封面
                        // 视觉缩到 stackedCoverSize，四周一圈不可见边距也算封面，长按封面旁的
                        // 空白会误触沉浸，挤占「长按空白进编辑」的区域（2026-10-25 用户反馈）。
                        // 卡片布局盒 CenterStart + translationX 后视觉恰为水平/垂直居中，
                        // 与 align(Center) 的捕捉盒重合；morph 过渡 320ms 内短暂错位可忽略。
                        if (!immersive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(stackedCoverSize)
                                    .then(coverGestureModifier)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                // 布局左缘恒定 = 沉浸态左缘（栏内 padding 起点）
                                .offset(x = columnPadding)
                                // ⚠️ 必须用 requiredSize 而不是 size：普通态这一行 weight(1f)
                                // 的封面区比沉浸态矮（下方还占着控制区），普通 `size` 会被父约束
                                // 压扁（宽不压、高被压）⇒ 等比缩放后专辑图就成了矩形。
                                // requiredSize 忽略父约束，保证卡片恒为 immersiveCoverSize²。
                                .requiredSize(immersiveCoverSize)
                                // 过渡全部交给绘制层：scale 缩放 + translationX 位移，
                                // 不触发布局重排（这是"连贯"的来源）
                                .graphicsLayer {
                                    scaleX = morphScale
                                    scaleY = morphScale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    translationX = coverTx.toPx()
                                }
                        ) {
                            PlayerCoverCard(
                                size = immersiveCoverSize,
                                // 圆角按当前缩放比折算，视觉圆角在整段过渡里保持不变
                                cornerRadius = coverCornerRadius / morphScale,
                                artworkPadding = { artworkPadding },
                                shadowAlpha = cardShadowAlpha,
                                coverSheetModifier = coverCardSheetModifier,
                                song = currentSong,
                                direction = skipDirection.direction,
                                // coverScale（暂停 0.92 的呼吸感）自身的缩放原点随进度从中心移到左缘：
                                // 普通态居中缩放外观不变，沉浸态图片内容左缘锚定 padding 起点，
                                // 与歌名/艺术家左缘共线。
                                // 沉浸态滑切歌直挂卡片本体（布局盒=封面，无不可见边距）；
                                // 普通态不挂——布局盒比视觉封面大（2026-10-25 结论），
                                // 由上面 coverAreaSwipeModifier 按视觉尺寸收窄。
                                gestureModifier = if (immersive) coverSwipeModifier else Modifier,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .offset(x = blockLeft, y = immersiveLiftY)
                            .width(blockWidth)
                            // 与其他分支一致：控制区底部保底 20dp，避免贴窗底
                            .padding(bottom = minBottomPadding)
                    ) {
                        songInfoContent(
                            Modifier.fillMaxWidth(),
                            1f - t,
                            // 居中进度直接跟着沉浸进度 t 走：标题与"上提 + 放大"同一条曲线，
                            // 是连贯的斜向位移，而不是到位后瞬间切对齐方式。
                            // 跨度取专辑图边长 ⇒ 位移终点就是专辑图的竖直中线
                            t,
                            immersiveCoverSize
                        )
                        AnimatedVisibility(
                            visible = !immersive,
                            // 高度也要一起收：否则控制区一退场，上方封面区的 weight(1f)
                            // 会瞬间变高、封面垂直中心瞬移（观感上的"跳一下"）。
                            enter = fadeIn(tween(240)) + slideInVertically(tween(320)) { it / 2 } +
                                expandVertically(tween(320), expandFrom = Alignment.Top),
                            exit = fadeOut(tween(200)) + slideOutVertically(tween(320)) { it } +
                                shrinkVertically(tween(320), shrinkTowards = Alignment.Top)
                        ) {
                            controlsBodyContent(Modifier.fillMaxWidth())
                        }
                    }
                }
            } else if (splitVariant == PlayerSplitVariant.CoverOnly) {
                // Apple Music 式左栏：仅封面，以可用宽高中的较小者为边长居中。
                // 边长口径统一收到 phoneSplitCoverSize()：右栏靠同一函数反推上下留白来对齐边线
                val coverSize = phoneSplitCoverSize(
                    leftColumnWidth = maxWidth,
                    availableHeight = maxHeight,
                    horizontalPadding = horizontalPadding
                )
                Box(
                    // 手机横屏左栏：双击播放/暂停仍是整栏（与平板左栏一致）；
                    // 左右滑切歌 2026-10-28 精细到专辑图卡片本体（四周空白不再触发）。
                    // 本栏没有横向 pager（pager 在右栏），Main pass 消费即可。
                    // 长按 = 进编辑模式（2026-10-30 用户反馈"左侧专辑图附近有空白区域却触发
                    // 不了"）：原先这里只挂双击层，整列（封面四周的空白）没有编辑入口。
                    // ⚠️ 仍必须是**单一**层：双击 + 长按合在 coverTapEditModifier 的同一个
                    // detectTapGestures 里，再叠一层会互相饿死（见该 modifier 的 KDoc）。
                    modifier = Modifier
                        .fillMaxSize()
                        .then(coverTapEditModifier),
                    contentAlignment = Alignment.Center
                ) {
                    PlayerCoverCard(
                        size = coverSize,
                        cornerRadius = coverCornerRadius,
                        artworkPadding = { artworkPadding },
                        shadowAlpha = cardShadowAlpha,
                        coverSheetModifier = coverCardSheetModifier,
                        song = currentSong,
                        direction = skipDirection.direction,
                        contentPaddingFrozen = contentPaddingFrozen,
                        gestureModifier = coverSwipeModifier,
                    )
                }
            } else if (splitVariant == PlayerSplitVariant.ControlsOnly) {
                // Apple Music 式右栏默认页：歌名在上、控件在下。
                // 2026-10-27 用户口径："右侧的控制区域的顶距和底距要对齐左侧的专辑图"。
                // 上下留白都取专辑图垂直居中的留白（coverAlignGap），Column 必须 fillMaxHeight
                // 才能把内容在这段高度里 SpaceBetween 撑开 —— 上一版漏了它，Column 变成
                // wrap 高度再被 Box 居中，等于又回到了整块垂直居中，底部依旧对不上
                //（2026-10-27 用户反馈："底部的底距改成对齐左侧专辑图，现在还是太高了"）。
                //
                // 底部再补一段"图标视觉内缩"：功能键触控框 40dp、图标 20dp，图标框内居中
                // ⇒ 框底天然留 10dp 空白。内容区底边下放这 10dp，让**图标本身**贴齐下边线；
                // 顶部标题的顶距保持不变（用户确认顶部正常）。
                val bottomIconVisualInset = (bottomIconButtonSize - bottomIconSize) / 2
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // 长按空白处 = 进编辑（2026-10-30 用户反馈"手机横屏右侧控制区域
                        // 有空白处长按触发不了"）。挂在 padding **之前**，覆盖整栏
                        // （含上下留白）；落在按钮/进度条上的长按被子层消费掉，不会误触。
                        .then(enterEditLongPressModifier)
                        .padding(
                            top = coverAlignGap,
                            bottom = (coverAlignGap - bottomIconVisualInset).coerceAtLeast(0.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            // 右边距 = 横向留白 + 40dp（2026-10-27 用户口径："控制区域的右边距
                            // 可以加40dp"）；左缘直接贴住右栏边界，与左栏专辑图之间隔着
                            // 专辑图居中留白，不再有内部左边距。
                            // ⚠️ 只作用于控件页：左滑过来的歌词页（pager 第 2 页）单独渲染，
                            // 不吃这个 padding，右边距保持原样。
                            .padding(end = horizontalPadding + 40.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        songInfoContent(Modifier.fillMaxWidth(), 1f, 0f, 0.dp)
                        controlsBodyContent(Modifier.fillMaxWidth())
                    }
                }
            } else if (splitVariant == PlayerSplitVariant.ImmersiveCover) {
                // 大屏横屏沉浸模式左栏：只有专辑图 + 底部歌名/艺术家（无进度条/控件）。
                // 双击任意处退出（回调已在调用方保证非空才进入此分支，但仍旧判空兜底）。
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalPadding)
                        // 沉浸模式分支：长按退出沉浸 + 双击播放/暂停（两侧方式=分区切歌）
                        // 挂整栏，都在 coverGestureModifier 一个 detectTapGestures 里。
                        // 左右滑切歌 2026-10-28 精细到封面卡片本体（下方 gestureModifier）
                        .then(coverGestureModifier)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        // 封面尽可能大：占满可用宽高的较小者（封面区已让出底部文字高度）
                        val immersiveCoverSize = minOf(maxWidth, maxHeight)
                        // 用 Row（默认 Arrangement.Start）+ 垂直居中来左对齐封面，
                        // 不再依赖 BoxWithConstraints 的 contentAlignment：该对齐在 weight 子项下
                        // 偶尔不生效，封面会被水平居中、左边缘相对歌名/艺术家缩进、再次错位。
                        // 注意：封面卡片在 scale<1 时若仍按中心缩放，图片内容左缘会内缩；
                        // 沉浸模式强制 transformOrigin = (0,0.5) 以左缘为锚点缩放，保证
                        // 图片内容左缘始终与栏内 padding 起点（即文字左缘）共线。
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerCoverCard(
                                    size = immersiveCoverSize,
                                    cornerRadius = coverCornerRadius,
                                    artworkPadding = { artworkPadding },
                                    shadowAlpha = cardShadowAlpha,
                                    coverSheetModifier = coverCardSheetModifier,
                                    song = currentSong,
                                    direction = skipDirection.direction,
                                    contentPaddingFrozen = contentPaddingFrozen,
                                    // 左右滑切歌直挂卡片本体：封面左对齐（不居中），
                                    // 挂整栏会把右侧大块空白也算进触发区
                                    gestureModifier = coverSwipeModifier,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 12.dp)
                            ) {
                                var immersiveTitleOverflow by remember(titleSong?.title ?: currentSong?.title) { mutableStateOf(false) }
                                var immersiveTitleNaturalPx by remember(titleSong?.title ?: currentSong?.title) { mutableFloatStateOf(0f) }
                                BoxWithConstraints {
                                    // 溢出口径 = 文字实宽 > 容器宽（同歌词页标题：首帧 onSizeChanged
                                    // 未就绪会让短歌名误判溢出，见该处注释）
                                    val maxWidthPx = constraints.maxWidth.toFloat()
                                    // 自实现跑马灯（basicMarquee 位移读不到，见 rememberMarqueeOffset）；
                                    // 左端渐隐强度 = 滚动量（静置为 0）
                                    val marqueeOffset = rememberMarqueeOffset(
                                        overflowing = immersiveTitleOverflow,
                                        contentWidthPx = immersiveTitleNaturalPx,
                                        viewportWidthPx = maxWidthPx,
                                    )
                                    // 结构同 AutoFitSongText：视口外框（渐隐）→ 跑马灯（裁切+平移）→ 文字
                                    Box(
                                        modifier = Modifier
                                            .fadeMarqueeEdges(28.dp, immersiveTitleOverflow) { marqueeOffset.floatValue }
                                    ) {
                                        Box(modifier = Modifier.marqueeSelfScroll { marqueeOffset.floatValue }) {
                                            Text(
                                                text = titleSong?.title ?: currentSong?.title ?: "No Song",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = accentColor,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip,
                                                onTextLayout = { r ->
                                                    immersiveTitleOverflow = r.size.width > maxWidthPx + 0.5f
                                                    immersiveTitleNaturalPx = r.size.width.toFloat()
                                                },
                                                modifier = Modifier
                                                    .pointerInput(Unit) {
                                                        detectTapGestures(onLongPress = {
                                                            copySongFieldToClipboard(haptic, clipboard, context, tr("歌名", ja = "曲名", en = "Title", hk = "歌名"), titleSong?.title ?: currentSong?.title)
                                                        })
                                                    }
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = titleSong?.artist ?: currentSong?.artist ?: "Unknown Artist",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = accentColor.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .pointerInput(Unit) {
                                            detectTapGestures(onLongPress = {
                                                copySongFieldToClipboard(haptic, clipboard, context, tr("歌手", ja = "アーティスト", en = "Artist", hk = "歌手"), titleSong?.artist ?: currentSong?.artist)
                                            })
                                        }
                                )
                            }
                        }
                    }
                }
            } else {
                val maxCoverSize = minOf(maxHeight * 0.52f, contentWidth)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 封面在「控件区上方的剩余空间」内竖直居中（大平板屏幕高，
                    // 原先 BottomCenter+bottom padding 会让封面沉到贴近控件区）
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding)
                            // 非大屏分支：长按进沉浸（onCoverDoubleClick），双击播放/暂停
                            // （两侧方式=分区切歌）——都在 coverGestureModifier 一个
                            // detectTapGestures 里，不叠层。
                            .then(coverGestureModifier),
                        contentAlignment = Alignment.Center
                    ) {
                    PlayerCoverCard(
                        size = maxCoverSize,
                        cornerRadius = coverCornerRadius,
                        artworkPadding = { artworkPadding },
                        shadowAlpha = cardShadowAlpha,
                        coverSheetModifier = coverCardSheetModifier,
                        song = currentSong,
                        direction = skipDirection.direction,
                        contentPaddingFrozen = contentPaddingFrozen,
                    )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = horizontalPadding,
                                end = horizontalPadding,
                                bottom = minBottomPadding
                            ),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        controlsContent(
                            Modifier
                                .width(contentWidth)
                        )
                    }
                }
            }
        }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val maxCoverSize = minOf(maxHeight * 0.52f, maxWidth - horizontalPadding * 2)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            // 必须撑满整行宽（2026-10-30 快切手势修复）：weight 只分配高度、宽度默认
                            // 包内容——不撑满的话节点宽度=封面卡宽，「封面两侧」的空白区根本不在这个
                            // 节点里，双击两侧切歌（以及空白处长按进编辑）都不会命中
                            .fillMaxWidth()
                        // 双击（整块=播放/暂停；两侧方式=左1/3上一首/右1/3下一首）+ 长按进编辑
                        // 合在 coverTapEditModifier 一个 detectTapGestures 里——2026-10-30 用户
                        // 反馈"竖屏双击切换和暂停都没有效果"的根因就是双击层与长按层叠挂、
                        // 内层长按层消费 down 把外层双击层整个饿死（detectTapGestures 起手
                        // 即 down.consume + awaitFirstDown 拒绝已消费 down）。
                        // 左右滑切歌 2026-10-28 精细到专辑图卡片本体（下方 gestureModifier）：
                        // 卡片上下的空白高度不再触发切歌。滑动手势内部有 400ms 长按保护；
                        // 双击只认两下轻点，也不会被长按抢走。
                        .then(coverTapEditModifier),
                    contentAlignment = Alignment.Center
                    ) {
                    // 阴影/圆角固定在 Crossfade 外层：切歌时 Crossfade 的 alpha 会让半透明节点
                    // 的 outline 阴影退化为按矩形边界投影的直角阴影。
                    // 投影可见度由 PlayerCoverCard 的 shadowAlpha 单独控制（见其文档）。
                    PlayerCoverCard(
                        size = maxCoverSize,
                        cornerRadius = coverCornerRadius,
                        artworkPadding = { artworkPadding },
                        shadowAlpha = cardShadowAlpha,
                        coverSheetModifier = coverCardSheetModifier,
                        song = currentSong,
                        direction = skipDirection.direction,
                        contentPaddingFrozen = contentPaddingFrozen,
                        // 滑切歌直挂卡片本体；仍走 Initial pass（在 pager 之前消费，
                        // 防止"切歌 + 翻页同时发生"，见 portraitCoverSwipeModifier 注释）
                        gestureModifier = portraitCoverSwipeModifier,
                    )
                }

                controlsContent(
                    Modifier
                        .padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = infoVerticalPadding,
                            bottom = minBottomPadding
                        )
                )
            }
        }
    }

    // Cold storage dialog state (kept near dialog for reference, actual state defined at PlayerOverlayScreen level)
    // Timer dialog
    MgaideWindowDialog(
        show = showTimerDialog,
        title = tr("定时关闭", ja = "スリープタイマー", en = "Sleep timer", hk = "定時關閉"),
        onDismissRequest = {
            dismissTimer {}
        }
    ) {
        // 小屏横屏：弹窗内容整体等比缩小（布局级，含文字/间距），窗口尺寸不变
        CompositionLocalProvider(LocalDensity provides compactDialogDensity) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { dismissTimer {} }
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isTimerScheduled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberPicker(
                            value = tempTimerHours,
                            onValueChange = { tempTimerHours = it },
                            range = 0..99,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { String.format("%02d", it) },
                            wrapAround = false,
                            modifier = Modifier.weight(1f)
                        )
                        Text(":",
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding()
                                .offset(y = (-2).dp))
                        NumberPicker(
                            value = tempTimerMinutes,
                            onValueChange = { tempTimerMinutes = it },
                            range = 0..59,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { String.format("%02d", it) },
                            wrapAround = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(":",
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding()
                                .offset(y = (-2).dp))
                        NumberPicker(
                            value = tempTimerSeconds,
                            onValueChange = { tempTimerSeconds = it },
                            range = 0..59,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { String.format("%02d", it) },
                            wrapAround = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MgDialogTextButton(
                            text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                dismissTimer { }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        MgDialogTextButton(
                            text = tr("确定", ja = "OK", en = "OK", hk = "確定"),
                            modifier = Modifier.weight(1f),
                            enabled = (tempTimerHours * 3600L + tempTimerMinutes * 60L + tempTimerSeconds) > 0,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                val total = tempTimerHours * 3600L + tempTimerMinutes * 60L + tempTimerSeconds
                                if (total > 0) {
                                    lastTimerSeconds = total
                                    scheduleTimerShutdown(total)
                                }
                                dismissTimer { }
                            },
                            role = GlassDialogButtonRole.Primary,
                        )
                    }
                }
                if (isTimerScheduled) {
                    Text(
                        text = formatCountdown(remainingSeconds),
                        style = MiuixTheme.textStyles.title1,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        MgDialogTextButton(
                            text = tr("停止倒计时", ja = "タイマーを停止", en = "Stop timer", hk = "停止倒數"),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                cancelTimerShutdown()
                                scheduledTotalMinutes = 0L
                                triggerTimeMs = 0L
                                remainingSeconds = 0L
                                dismissTimer { }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            role = GlassDialogButtonRole.Normal,
                        )
                    }
                }
            }
        }
        }
    }

    }

    // Cold storage dialog moved to shared component: ColdStorageDialog (NavGraph-level).
    // Both entries (player long-press favorite / song detail sheet row) share one instance
    // via LocalColdStorageTrigger.


/**
 * 歌词页/评论页共用的播放进度时钟（8.6.617 从 [LyricsView] 抽出）。
 *
 * 帧级插值（60fps 逐字高亮 / 进度条平滑推进），规则与原实现逐字相同：
 *  · 换歌瞬间立刻对齐真实进度；
 *  · 「控制器瞬时归零」（队列重建 / re-prepare 回声）持续 400ms 才认作真实回退，
 *    避免歌词拽回首行（2026-10-26 用户反馈"歌词和进度老是会跳到 00:00"）；
 *  · VM 落后 >300ms（缓冲/停顿）时冻结推进，等 VM 追上。
 *
 * 返回的 State 实例在组件生命周期内唯一（remember 无 key）——调用方可以放心把它
 * 长期捕获进 LaunchedEffect / draw 阶段，这是原实现的硬性约束，抽取后语义不变。
 * 歌词页与评论页各自持有一份时钟（pager 分页各自组合，互不干扰）。
 */
@Composable
internal fun rememberLyricsProgressClock(viewModel: MusicViewModel): androidx.compose.runtime.MutableLongState {
    val vmProgressState = viewModel.progress.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentSong by viewModel.displaySong.collectAsState()
    val progressState = remember { mutableLongStateOf(0L) }
    LaunchedEffect(currentSong?.stableKey()) {
        // 换歌瞬间立刻对齐真实进度（替代原来靠 remember 初值）
        progressState.longValue = vmProgressState.value
        var lastFrame = withFrameNanos { it }
        var lastVmProgress = vmProgressState.value
        // 「控制器瞬时归零」的首次出现时刻（见下面 suspiciousZero）
        var zeroSinceNanos = -1L
        while (isActive) {
            val now = withFrameNanos { it }
            val dtMs = (now - lastFrame) / 1_000_000
            lastFrame = now
            val vm = vmProgressState.value
            // 瞬时归零识别：进度从远处（>5s）塌到开头附近（<1s）时不立刻跟随。
            // 要求「塌回开头」持续 400ms 才认作真实回退（用户真拖回开头只晚 400ms）。
            val suspiciousZero = vm < 1_000L && progressState.longValue > 5_000L
            if (suspiciousZero) {
                if (zeroSinceNanos < 0L) {
                    zeroSinceNanos = now
                    android.util.Log.w(
                        "MgaideTune",
                        "进度疑似瞬时归零（暂不跟随）：$lastVmProgress -> $vm，等 400ms 确认"
                    )
                }
            } else {
                zeroSinceNanos = -1L
            }
            val zeroConfirmed = suspiciousZero && now - zeroSinceNanos >= 400_000_000L
            when {
                // 已确认是真实归零（持续 400ms）：跟随
                zeroConfirmed -> progressState.longValue = vm
                // 真实回退 seek：VM 位置自身明显下降 → 跟随（瞬时归零先冻住，见上）
                vm < lastVmProgress - 100 -> if (!suspiciousZero) progressState.longValue = vm
                // 正常向前对齐：VM 领先插值较多（seek 前进/恢复播放）
                vm - progressState.longValue > 60 -> progressState.longValue = vm
                else -> {
                    // VM 落后 >300ms（缓冲/停顿）：冻结推进，等 VM 追上
                    if (isPlaying && progressState.longValue - vm <= 300) progressState.longValue += dtMs
                }
            }
            lastVmProgress = vm
        }
    }
    return progressState
}

/**
 * 歌词页 / 评论页共用的顶部控制区（8.6.617 从 [LyricsView] 顶部抽出）：
 * 小专辑图（56dp）+ 歌名/歌手（跑马灯 + 长按复制）+ 播放/暂停键 + 粗进度条 + 时间行。
 *
 * 2026-12-04 用户「评论区顶部也加上歌词页顶部一样的控制区域」：
 * 评论负一屏顶部渲染同款控制区，浏览评论时也能直接控制播放/拖进度。
 *
 * @param progressState [rememberLyricsProgressClock] 返回的进度时钟
 * @param artworkAnchor 这块小图作为封面飞行锚点的身份：歌词页传 [PlayerSheetArtworkAnchor.LYRICS_PAGE]、
 *   评论页传 [PlayerSheetArtworkAnchor.COMMENTS_PAGE]（2026-12-12 用户「评论页的下拉和展开，
 *   那个专辑图没做连贯动效，参考歌词页做一下」）；传 null 表示这处不参与上报（背屏等精简口径）。
 */
@Composable
internal fun LyricsTopControlHeader(
    viewModel: MusicViewModel,
    accentColor: Color,
    seekBarMode: SeekBarMode,
    progressState: androidx.compose.runtime.MutableLongState,
    artworkAnchor: PlayerSheetArtworkAnchor?,
) {
    val currentSong by viewModel.displaySong.collectAsState()
    // 歌名/歌手秒切流（与播放页同口径，封面仍走 displaySong）
    val titleSong by viewModel.displayTitleSong.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    // 演示模式下真实播放器恒为暂停，但用户仍可切换「假播放」形态（2026-11-09 口径）。
    // 播放键图标看假播放标志，否则演示态里点它永远停在「播放」。
    val playbackDemoMode by viewModel.playbackDemoMode.collectAsState()
    val playbackDemoPlaying by viewModel.playbackDemoPlaying.collectAsState()
    val playbackDemoRequested by viewModel.playbackDemoRequested.collectAsState()
    val demoActive = playbackDemoMode || playbackDemoRequested
    val uiPlaying = if (demoActive) playbackDemoPlaying else isPlaying
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    // 竖屏歌词页顶部那张小专辑图是"歌词页"这一档的封面飞行终点（见 PlayerSheetArtworkAnchor）。
    // 评论页不渲染飞行锚点（reportArtworkAnchor = false），不读 sheet 状态。
    val lyricsSheetState = LocalPlayerSheetTransition.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // Top Header for Lyrics View
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 右内边距 24 → 18：右侧播放键触摸区从 28dp 放大到 40dp 后，
                // 图标中心到屏幕右边的距离仍是 38dp（18+20 = 24+14），视觉位置不动。
                .padding(start = 24.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art
            // 这张小图同时是**封面飞行的锚点之一**：在歌词页下拉关闭播放界面时，
            // 一镜到底的起点就是它（PlayerSheetArtworkAnchor.LYRICS_PAGE）。
            // 可见性沿用与封面页大卡片同一个判据：飞行层接管期间隐掉，不留重影。
            // 小图本身没有投影，也不需要额外声明什么：飞行层已经不画投影了
            //（投影的唯一来源是播放界面那张卡片，见 PlayerCoverCard）。
            val lyricsArtworkSheetModifier = if (artworkAnchor != null && lyricsSheetState != null) {
                Modifier
                    .reportFullPlayerArtworkGeometry(
                        lyricsSheetState,
                        // 黑胶皮肤：56dp 小图为圆形，锚点圆角 = 半径 28dp；经典 = 12dp 圆角
                        with(LocalDensity.current) {
                            if (com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current ==
                                com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL
                            ) 28.dp.toPx() else 12.dp.toPx()
                        },
                        artworkAnchor,
                    )
                    .playerSheetFullArtworkVisibility(lyricsSheetState)
            } else {
                Modifier
            }
            // Album Art：改用与迷你播放器 / 播放界面**同一套**实现
            //（PlayerArtwork + rememberArtworkBlend ⇒ 切歌翻转、阴影、占位图全部同源）
            val lyricsDir = rememberArtworkDirection(currentSong?.identityKey())
            val lyricsBitmap = rememberArtworkBitmap(song = currentSong, imageSize = 256)
            val lyricsBlend = rememberArtworkBlend(
                targetBitmap = lyricsBitmap,
                animate = true,
                durationMillis = PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS,
                contentKey = currentSong?.identityKey(),
                transitionDirection = lyricsDir.direction,
                flipAnimationEnabled = true,
                targetReady = lyricsBitmap != null,
            )
            Box(
                modifier = Modifier
                    // 可见性 / 几何上报挂最外层（同原实现）
                    .then(lyricsArtworkSheetModifier)
                    .size(56.dp),
            ) {
                PlayerArtwork(
                    size = 56.dp - PLAYER_ARTWORK_CONTAINER_EXPANSION,
                    artworkPadding = { 0.dp },
                    artworkBlend = lyricsBlend,
                    cornerRadius = 12.dp,
                    sharedArtworkVisible = true,
                    onArtworkGeometryChanged = { _, _ -> },
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Title & Artist（歌名/歌手走秒切流，封面小图仍走 displaySong）
            var lyricsTitleOverflow by remember(titleSong?.title ?: currentSong?.title) { mutableStateOf(false) }
            var lyricsTitleNaturalPx by remember(titleSong?.title ?: currentSong?.title) { mutableFloatStateOf(0f) }
            Column(modifier = Modifier.weight(1f).widthIn(max = 160.dp)) {
                BoxWithConstraints {
                    // 溢出口径 = 文字实宽（跑马灯无限宽度量下的整段宽）> 容器宽：
                    // 不能拿 onSizeChanged 的节点宽对比——首帧 onTextLayout 先于 onSizeChanged
                    // 触发时宽度还是 0，短歌名会被误判溢出而常驻右侧淡化（2026-10-24 用户反馈）
                    val maxWidthPx = constraints.maxWidth.toFloat()
                    // 自实现跑马灯（basicMarquee 位移读不到，见 rememberMarqueeOffset）；
                    // 左端渐隐强度 = 滚动量（静置为 0）
                    val marqueeOffset = rememberMarqueeOffset(
                        overflowing = lyricsTitleOverflow,
                        contentWidthPx = lyricsTitleNaturalPx,
                        viewportWidthPx = maxWidthPx,
                    )
                    // 结构同 AutoFitSongText：视口外框（渐隐）→ 跑马灯（裁切+平移）→ 文字
                    Box(
                        modifier = Modifier
                            .fadeMarqueeEdges(28.dp, lyricsTitleOverflow) { marqueeOffset.floatValue }
                    ) {
                        Box(modifier = Modifier.marqueeSelfScroll { marqueeOffset.floatValue }) {
                            Text(
                                text = titleSong?.title ?: currentSong?.title ?: "Unknown",
                                style = MaterialTheme.typography.titleLarge, // Larger Title
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                onTextLayout = { r ->
                                    lyricsTitleOverflow = r.size.width > maxWidthPx + 0.5f
                                    lyricsTitleNaturalPx = r.size.width.toFloat()
                                },
                                modifier = Modifier
                                    .pointerInput(Unit) {
                                        detectTapGestures(onLongPress = {
                                            copySongFieldToClipboard(haptic, clipboard, context, tr("歌名", ja = "曲名", en = "Title", hk = "歌名"), titleSong?.title ?: currentSong?.title)
                                        })
                                    },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = titleSong?.artist ?: currentSong?.artist ?: "Unknown",
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(onLongPress = {
                                copySongFieldToClipboard(haptic, clipboard, context, tr("歌手", ja = "アーティスト", en = "Artist", hk = "歌手"), titleSong?.artist ?: currentSong?.artist)
                            })
                        }
                )
            }

            // Play/Pause Button：Melox 图标 + 与播放界面同一套切换动画
            // 40dp 触摸区（图标 28dp）是项目统一的按压/触摸标准。
            // 乐观更新（同 MeloxPlayPauseButton 口径）：点击帧立刻翻转图标，不等 VM /
            // 播放器状态回流；真值回来后再交还控制权。
            val (lyricsPressModifier, lyricsPressScale) = rememberPlayerControlPressed()
            var lyricsOptimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(uiPlaying) {
                if (lyricsOptimisticPlaying == uiPlaying) lyricsOptimisticPlaying = null
            }
            val lyricsShownPlaying = lyricsOptimisticPlaying ?: uiPlaying
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .then(lyricsPressModifier)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                    ) {
                        android.util.Log.i(
                            "MgaideTune",
                            "歌词页播放键点击 demo=${viewModel.playbackDemoMode.value}" +
                                "/req=${viewModel.playbackDemoRequested.value}" +
                                " demoPlaying=${viewModel.playbackDemoPlaying.value}" +
                                " isPlaying=${viewModel.isPlaying.value}"
                        )
                        lyricsOptimisticPlaying = !lyricsShownPlaying
                        viewModel.togglePlayPause()
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    modifier = Modifier.graphicsLayer {
                        scaleX = lyricsPressScale
                        scaleY = lyricsPressScale
                    },
                    targetState = lyricsShownPlaying,
                    transitionSpec = { playerControlIconTransition() },
                    label = "lyricsPlayPauseIcon",
                ) { playing ->
                    Icon(
                        painter = painterResource(
                            if (playing) {
                                com.sennagiapp.mgaide.R.drawable.mg_ic_player_pause
                            } else {
                                com.sennagiapp.mgaide.R.drawable.mg_ic_player_play
                            }
                        ),
                        contentDescription = if (playing) tr("暂停", ja = "一時停止", en = "Pause", hk = "暫停") else tr("播放", ja = "再生", en = "Play", hk = "播放"),
                        tint = accentColor,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // Custom Thick Progress Bar (Interactive)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            var scrubProgress by remember { mutableStateOf<Float?>(null) }
            // 拖动歌词标签的数据源（与播放页同口径，只在拖动中查行）
            val lyricsLines by viewModel.lyricsLines.collectAsState()
            InteractiveProgressBar(
                // 延迟读取：progressState 逐帧推进只在 draw 期生效，
                // 不再让 LyricsView（乃至本组件）每帧重组
                progressProvider = { if (duration > 0) progressState.longValue.toFloat() / duration else 0f },
                duration = duration,
                onSeek = { viewModel.seekTo(it) },
                seekBarMode = seekBarMode,
                // 拖动实时进度 → 左下时间标签实时跟随（2026-10-30 用户口径）
                onScrubProgress = { scrubProgress = it },
                // 切歌清 seek 对账残留（见 InteractiveProgressBar.resetKey）
                resetKey = listOf(currentSong?.identityKey(), duration),
                // 轨道未填充部分的半透：标准图实测 0.20（原来 0.30 偏亮，
                // 换成 0.20 后条身坡道的亮度才是标准图量到的那组数）
                trackColor = accentColor.copy(alpha = 0.2f),
                fillColor = accentColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 2026-12-16 与播放页同一口径：中间标签必须始终组合、始终占位（weight 承接），
            // 没有设备名 / 开关关闭都不会让右侧时长跑到左侧。
            // 2026-12-19 与播放页同一口径：Row + alignByBaseline —— 三者共用同一条文字基线
            // （标签 11sp 与时长 13sp 字号不同，几何居中会让标签基线偏上、看起来没对齐），
            // 且 11sp 标签比时长矮、不撑高本行，蓝牙名 / 拖动歌词出现时不再把控制区向上顶。
            Row(modifier = Modifier.fillMaxWidth()) {
                // 独立小作用域 + derivedStateOf 去重：文本仅每秒变化一次才重组，
                // 逐帧进度推进不再扫到 LyricsView 整个重组作用域
                LyricsTimeText(
                    progressState,
                    duration = duration,
                    color = accentColor.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    scrubProgress = scrubProgress,
                    modifier = Modifier.alignByBaseline(),
                )
                com.sennagiapp.mgaide.ui.components.ScrubLyricLabel(
                    scrubProgress = scrubProgress,
                    duration = duration,
                    lyricsLines = lyricsLines,
                    accentColor = accentColor,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline(),
                )
                Text(
                    formatTime(duration),
                    color = accentColor.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LyricsView(
    viewModel: MusicViewModel,
    isLandscape: Boolean = false,
    accentColor: Color = Color.White,
    seekBarMode: SeekBarMode = SeekBarMode.TAP,
    // 长按歌词区（整块歌词区域，含没有文字覆盖的空白）进编辑模式。
    // 传 null 表示该布局没有编辑入口（当前三处播放页布局都会传）。
    onEnterEditMode: (() -> Unit)? = null,
    /**
     * 精简模式（背屏专用，2026-12-03 用户口径「歌词页不用显示进度条、播放暂停按钮、
     * 专辑图，只需要显示歌词，大小固定为和背屏主页的歌名一样大小」）：
     *  - 不渲染顶部区（专辑图 / 歌名歌手 / 播放键）与进度条；
     *  - 字号不走播放页的按屏幕对角线插值，固定取 [compactFontSp]；
     *  - 歌词内容按 [compactStartPadding] 让开摄像头。
     */
    compactMode: Boolean = false,
    /** 精简模式下的歌词字号（sp）。背屏传主页歌名的 17sp。 */
    compactFontSp: Float = 17f,
    /** 精简模式下的内容左内边距（让开摄像头）。 */
    compactStartPadding: Dp = 0.dp,
    /** 精简模式下的内容右内边距。 */
    compactEndPadding: Dp = 24.dp,
) {
    val lyricsLines by viewModel.lyricsLines.collectAsState()
    // ⚠️ 不 `by`：只在下面的插值协程里读 `.value`。组合期读它会让整个歌词页
    //（行列表 + 全部行参数）每 250ms 重组一次 —— 播放进度就是这么一跳一跳来的。
    val currentSong by viewModel.displaySong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val karaokeEnabled by rememberKaraokeLyricsEnabledState()
    val lyricsBlurEnabled by rememberLyricsBlurEnabledState()
    val glowLyricsEnabled by rememberGlowLyricsEnabledState()
    val lyricsTranslationEnabled by rememberLyricsTranslationEnabledState()
    // 翻译开关直接下传 SpringLyricsList（Melox 口径）：行数据不动、组件内部
    // 布局/绘制阶段做高度折叠 + 淡入淡出，切换不触发行列表重建（无重载动画）。
    val haptic = LocalHapticFeedback.current

    // 歌词区空白处的长按入口：行内文字之外的空白由 SpringLyricsList 的 combinedClickable
    // 负责，这里兜住「没有任何行覆盖」的区域（首行之上/末行之下、无歌词空态）。
    // 歌词文字本身不进入编辑模式（用户口径）。
    // 行内长按不会双触发：行的 clickable 会先消费 down，本层 requireUnconsumed 的
    // awaitFirstDown 直接跳过——与封面卡片长按 / 封面区空白长按的分流是同一机制。
    val enterEditFromLyrics: (() -> Unit)? = remember(onEnterEditMode, haptic) {
        onEnterEditMode?.let { callback ->
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                callback()
            }
        }
    }

    // 歌词字号与播放页歌名/歌手同口径：按屏幕「物理对角线」连续插值（见 PlayerControlsView
    // 的 lerpSp 注释）。6 寸手机 → 14 寸平板平滑过渡，大屏歌词不至于显小、小平板不再放大过头。
    val cfg = LocalConfiguration.current
    val diagonalDp = sqrt(
        (cfg.screenWidthDp * cfg.screenWidthDp + cfg.screenHeightDp * cfg.screenHeightDp).toDouble()
    ).toFloat()
    val fontT = ((diagonalDp - 900f) / (2200f - 900f)).coerceIn(0f, 1f)
    // 大屏（启动时记录的设备类型标记）默认字号固定 40，小屏维持原插值
    val isLargeDevice = com.sennagiapp.mgaide.ui.settings.isLargeScreenDevice(androidx.compose.ui.platform.LocalContext.current)
    // 歌词排版偏好（编辑面板「外观」）：字号缩放 / 字重 / 居中（Melox lyricFontScale /
    // lyricFontWeight / centerLyrics 口径）。字号基准仍按屏幕对角线插值，缩放档位乘在其上。
    val lyricFontScale = com.sennagiapp.mgaide.ui.settings.rememberLyricFontScaleState().value
    val lyricFontWeightInt = com.sennagiapp.mgaide.ui.settings.rememberLyricFontWeightState().value
    val lyricsCenterAligned = com.sennagiapp.mgaide.ui.settings.rememberLyricsCenterAlignedState().value
    val lyricMainFontWeight = androidx.compose.ui.text.font.FontWeight(lyricFontWeightInt)
    val lyricAlignPosition = if (lyricsCenterAligned) 0.5f else 0.35f
    val lyricHorizontalAlignment =
        if (lyricsCenterAligned) Alignment.CenterHorizontally else Alignment.Start
    val lyricTextAlign = if (lyricsCenterAligned) TextAlign.Center else TextAlign.Start
    val lyricTransformOrigin =
        if (lyricsCenterAligned) TransformOrigin(0.5f, 0.5f) else TransformOrigin(0f, 0.5f)

    val lyricMainFontSp = if (compactMode) {
        // 背屏：固定字号，不跟随播放界面的屏幕对角线插值，也不乘用户的字号缩放档
        //（背屏只有 212dp 高，放大档会把歌词顶出可视区）
        compactFontSp
    } else {
        com.sennagiapp.mgaide.ui.settings.lyricMainBaseSp(fontT, isLargeDevice) * lyricFontScale   // 焦点行主歌词：小屏 28sp 插值 → 大屏 40sp
    }
    val lyricMainLineSp = if (compactMode) {
        (compactFontSp * 1.32f)
    } else {
        (38f + 9f * fontT) * lyricFontScale   // 行高随字号同步放大（2026-10-30 字号联动行距）
    }
    val lyricSubFontSp = if (compactMode) compactFontSp * 0.8f else (20f + 4f * fontT) * lyricFontScale    // 译文/副行
    val lyricSubLineSp = if (compactMode) compactFontSp * 1.1f else (26f + 7f * fontT) * lyricFontScale

    // 竖屏歌词页顶部那张小专辑图是"歌词页"这一档的封面飞行终点（见 PlayerSheetArtworkAnchor）。
    // 横屏布局里它根本不渲染，所以这里把它的槽位作废、飞行终点收回封面页 ——
    // 否则旋转到横屏后，飞行层还会拿一张早已不在屏幕上的小图当终点。
    val lyricsSheetState = LocalPlayerSheetTransition.current
    LaunchedEffect(lyricsSheetState, isLandscape) {
        if (lyricsSheetState == null || !isLandscape) return@LaunchedEffect
        lyricsSheetState.clearArtworkAnchor(PlayerSheetArtworkAnchor.LYRICS_PAGE)
        lyricsSheetState.activeArtworkAnchor = PlayerSheetArtworkAnchor.COVER_PAGE
    }

    // 进度插值时钟已抽到 [rememberLyricsProgressClock]（8.6.617，评论页顶部控制区共用
    // 同一套插值规则）。⚠️ 原实现的硬性约束保留：State 实例在本组件生命周期内唯一
    //（remember 无 key）——它被下面的行索引 effect 长期捕获，实例换新会让行索引冻结。
    val progressState = rememberLyricsProgressClock(viewModel)

    // Current line index (SpringLyricsList handles all scrolling/animation internally)
    var currentIndex by remember { mutableIntStateOf(-1) }

    // 当前歌词归属哪首歌（loadLyrics 同步写入，比 displaySong 更早反映换歌）
    val lyricsOwnerKey by viewModel.lyricsOwnerKey.collectAsState()
    // 归属比对用 identityKey（标题+歌手）：与 loadLyrics 的 lyricsOwnerKey 同口径，
    // stableKey 会被缓存回填/富化改掉，用它会让过渡窗口误判（歌词反复回首行）
    val displaySongKey = currentSong?.identityKey()

    // 行索引：key 必须同时含「歌词」与「歌曲身份」——缺任何一个，自动连播时都会停在旧行上
    LaunchedEffect(lyricsLines, lyricsOwnerKey, displaySongKey) {
        if (lyricsLines.isEmpty()) {
            currentIndex = -1
            return@LaunchedEffect
        }
        // 过渡窗口：歌词已经是新歌，但展示流（标题/封面/插值基准）还停在旧歌。
        // 此刻 progress 仍是上一首末尾的大值，照它算会先把歌词滚到末行再跳回开头；
        // 先按首行摆好，等展示流切过来（displaySongKey 变化会重启本 effect）再正常推进。
        // 兜底 1.2s：展示流因"与播放器当前条目不符"拒绝上屏时不至于永远不推进。
        if (!lyricsOwnerKey.isNullOrBlank() && !displaySongKey.isNullOrBlank() &&
            lyricsOwnerKey != displaySongKey
        ) {
            currentIndex = 0
            delay(1200L)
        }
        // snapshotFlow emits its current value on collection, seeding the initial index.
        // LYRICS_TIME_OFFSET_MS shifts lyric timing ahead to match perceived audio.
        // 时间戳升序（LrcParser 已排序）：二分定位最后一条 time <= shifted，
        // 替代逐帧 O(n) 的 indexOfLast（progress 每帧推进都会触发收集）
        snapshotFlow { progressState.longValue }.collect { p ->
            val shifted = p + LYRICS_TIME_OFFSET_MS
            val i = lyricsLines.binarySearch { it.time.compareTo(shifted) }
            var idx = if (i >= 0) i else -i - 2
            // 语义对齐 indexOfLast：同刻度多条取最后一条
            if (i >= 0) {
                while (idx + 1 < lyricsLines.size && lyricsLines[idx + 1].time <= shifted) idx++
            }
            idx = idx.coerceAtLeast(0)
            if (idx != currentIndex) currentIndex = idx
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 背屏精简模式整块跳过：不画专辑图、歌名歌手、播放键，也不画进度条
        // 8.6.617：顶部控制区（专辑图/歌名歌手/播放键/进度条）整体抽到
        // [LyricsTopControlHeader] —— 评论负一屏顶部复用同一块。
        if (!isLandscape && !compactMode) {
            LyricsTopControlHeader(
                viewModel = viewModel,
                accentColor = accentColor,
                seekBarMode = seekBarMode,
                progressState = progressState,
                artworkAnchor = PlayerSheetArtworkAnchor.LYRICS_PAGE,
            )
        }

        // Lyrics List
        // 空白长按入口挂在整个歌词区（含无歌词空态）：文字之间/首行之上/末行之下都能进编辑。
        // 拖动浏览不会误触发——SpringLyricsList 的拖动手势消费位移后，本层 detectTapGestures
        // 的长按计时会被取消。
        val blankLongPressModifier = if (enterEditFromLyrics != null) {
            Modifier.pointerInput(enterEditFromLyrics) {
                detectTapGestures(onLongPress = { enterEditFromLyrics?.invoke() })
            }
        } else Modifier
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(blankLongPressModifier),
            contentAlignment = Alignment.Center
        ) {
            if (lyricsLines.isEmpty()) {
                 Text(
                    text = tr("暂无歌词", ja = "歌詞がありません", en = "No lyrics", hk = "暫無歌詞"),
                    color = accentColor.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            } else {
                // 稳定 lambda：progressState 每帧变化时 SpringLyricsList 才能整体跳过重组
                val onLineClick = remember(viewModel) {
                    { entry: LrcEntry ->
                        // 歌词时钟整体提前 LYRICS_TIME_OFFSET_MS（换行/逐字同一基准），
                        // seek 目标回扣同一偏移，落点才是该句行首；否则逐字高亮
                        // 一上来就在句中（约跑 4 个字）
                        viewModel.seekTo((entry.time - LYRICS_TIME_OFFSET_MS).coerceAtLeast(0L))
                    }
                }
                // Modifier 记忆化：保证 progressState 逐帧变化时 SpringLyricsList
                // 能整体跳过重组（每次重组现建的 Modifier 链可能打破参数相等性）
                val listModifier = remember { Modifier.fillMaxSize() }
                SpringLyricsList(
                    lines = lyricsLines,
                    currentIndex = currentIndex.coerceAtLeast(0),
                    // 歌词专用进度（State，draw 期读取）：内部整体提前 LYRICS_TIME_OFFSET_MS 对齐歌声
                    progressState = progressState,
                    isPlaying = isPlaying,
                    karaokeEnabled = karaokeEnabled,
                    glowEnabled = glowLyricsEnabled,
                    onLineClick = onLineClick,
                    textColor = accentColor,
                    modifier = listModifier,
                    alignPosition = lyricAlignPosition,
                    mainFontSize = lyricMainFontSp.sp,
                    mainLineHeight = lyricMainLineSp.sp,
                    mainFontWeight = lyricMainFontWeight,
                    subFontSize = lyricSubFontSp.sp,
                    subLineHeight = lyricSubLineSp.sp,
                    // 行间距随字号档位联动（Melox lyricLineVerticalPaddingDp 口径）
                    lineSpacingScale = 1f + (lyricFontScale - 1f) * 0.25f,
                    // 背屏精简模式按调用方给的内边距让开摄像头，其余场景沿用 24 / 48
                    contentStartPadding = if (compactMode) compactStartPadding else 24.dp,
                    contentEndPadding = if (compactMode) compactEndPadding else 48.dp,
                    subSpacing = 4.dp,
                    contentHorizontalAlignment = lyricHorizontalAlignment,
                    textAlign = lyricTextAlign,
                    subTextAlign = lyricTextAlign,
                    transformOrigin = lyricTransformOrigin,
                    edgeFade = true,
                    // 背屏歌词区只有 212dp 高，100dp 渐隐带几乎吃掉整屏 → 收到 2dp
                    edgeFadeDp = if (compactMode) LYRIC_EDGE_FADE_COMPACT_DP else LYRIC_EDGE_FADE_DP,
                    lyricBlurEnabled = lyricsBlurEnabled,
                    // 翻译显隐开关（Melox 口径：组件内布局/绘制阶段折叠，不重载行列表）
                    translationEnabled = lyricsTranslationEnabled,
                    // 行内「文字之外的空白」（文字右侧留白、行上下内边距）长按也进编辑；
                    // 文字命中框内不触发，仍按普通按压/点击处理
                    onLongPress = enterEditFromLyrics
                )
            }
        }
    }
}
/** 逐字绘制用的单字几何与动画状态（draw 期临时对象，不进 Compose 状态） */
private class KaraokeGlyph(
    val index: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    // 逐字微上升位移：0 → -2dp（唱完保持）
    val dy: Float,
    // 泛光强度：sin²(πp)，只在 0<p<1（正在唱）期间非零，唱完归零
    val glowAlpha: Float,
)

/** 单个字预烘焙好的泛光位图（高斯模糊后的 alpha 图）及其在布局坐标里的落点。 */
private class KaraokeGlow(val image: ImageBitmap, val dx: Int, val dy: Int)

/**
 * 逐字泛光缓存。
 *
 * ⚠️ 泛光**不能用文本 Shadow**：`drawText` 画的永远是一整段 `TextLayoutResult`，
 * 阴影是按整段字形一起做模糊的，裁剪框挡不住（阴影层会按文本边界扩张），表现就是
 * 整句都挂着一层泛光在随字脉动闪烁（2026-10-26 用户连续反馈）。
 *
 * 这里改成几何方案：把本行文字光栅化成一张位图 → 取目标字的像素切片 → 高斯模糊得到
 * 一张**有物理边界**的 alpha 图 → 逐帧只贴这张图。它只可能出现在该字附近，漏不到整句，
 * 也不依赖任何布局/阴影实现。每个字只在第一次进入"正在唱"时烘焙一次（<1ms），之后都是贴图。
 */
private class KaraokeGlowCache {
    // 键 = 排版行 << 32 | 字符下标：每行是一份独立排版，光栅也按行建
    private val glows = HashMap<Long, KaraokeGlow>()
    private val failed = HashSet<Long>()
    private val rasters = HashMap<Int, ImageBitmap>()
    private val failedRasters = HashSet<Int>()
    private var rasterPad = 0

    private fun key(row: Int, index: Int): Long =
        (row.toLong() shl 32) or (index.toLong() and 0xffffffffL)

    /**
     * 懒建单行光栅（白色，只取 alpha —— 泛光靠 tint 上色）：只有真的需要时才付这份成本。
     * 四周留 [padPx]：紧行距下字墨会溢出这一行的排版框，不留白会被位图边缘切掉。
     */
    private fun raster(
        row: Int,
        layout: TextLayoutResult,
        density: Density,
        layoutDirection: LayoutDirection,
        padPx: Int,
    ): ImageBitmap? {
        rasters[row]?.let { return it }
        if (row in failedRasters) return null
        rasterPad = padPx.coerceAtLeast(0)
        val image = runCatching {
            buildKaraokeRaster(layout, Color.White, density, layoutDirection, rasterPad)
        }.getOrNull()
        if (image == null) {
            failedRasters.add(row)
            return null
        }
        rasters[row] = image
        return image
    }

    fun get(
        row: Int,
        index: Int,
        layout: TextLayoutResult,
        density: Density,
        layoutDirection: LayoutDirection,
        padPx: Int,
        box: Rect,
        blurPx: Float,
    ): KaraokeGlow? {
        val k = key(row, index)
        glows[k]?.let { return it }
        if (k in failed) return null
        val image = raster(row, layout, density, layoutDirection, padPx) ?: return null
        // 切片取自留有白边的光栅，字框要同步平移到光栅坐标
        val shifted = Rect(
            box.left + rasterPad,
            box.top + rasterPad,
            box.right + rasterPad,
            box.bottom + rasterPad,
        )
        val glow = runCatching { buildKaraokeGlow(image, shifted, blurPx) }.getOrNull()
        if (glow == null) {
            failed.add(k)
            return null
        }
        // 落点换算回本行布局坐标（光栅带白边）
        val placed = if (rasterPad != 0) {
            KaraokeGlow(glow.image, glow.dx - rasterPad, glow.dy - rasterPad)
        } else {
            glow
        }
        glows[k] = placed
        return placed
    }
}

/** 把一行文字按 [color] 光栅化一次，之后逐字泛光从这张图上取像素切片。四周各留 [padPx]。 */
private fun buildKaraokeRaster(
    layout: TextLayoutResult,
    color: Color,
    density: Density,
    layoutDirection: LayoutDirection,
    padPx: Int,
): ImageBitmap? {
    // TextLayoutResult.size 已经是向上取整的像素尺寸
    val width = layout.size.width
    val height = layout.size.height
    if (width <= 0 || height <= 0 || width > 4096 || height > 4096) return null
    val image = ImageBitmap(width + padPx * 2, height + padPx * 2)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = layoutDirection,
        canvas = androidx.compose.ui.graphics.Canvas(image),
        size = Size((width + padPx * 2).toFloat(), (height + padPx * 2).toFloat()),
    ) {
        drawText(
            textLayoutResult = layout,
            color = color,
            topLeft = Offset(padPx.toFloat(), padPx.toFloat()),
        )
    }
    return image
}

/** 取 [box] 范围的像素切片，按 [blurPx] 做高斯模糊，得到该字的泛光图。 */
private fun buildKaraokeGlow(raster: ImageBitmap, box: Rect, blurPx: Float): KaraokeGlow? {
    val src = raster.asAndroidBitmap()
    val left = floor(box.left).toInt().coerceIn(0, src.width - 1)
    val top = floor(box.top).toInt().coerceIn(0, src.height - 1)
    val right = ceil(box.right).toInt().coerceIn(left + 1, src.width)
    val bottom = ceil(box.bottom).toInt().coerceIn(top + 1, src.height)
    val slice = Bitmap.createBitmap(src, left, top, right - left, bottom - top)
    val offsets = IntArray(2)
    val alpha = slice.extractAlpha(
        android.graphics.Paint().apply {
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        },
        offsets,
    )
    if (slice !== src) slice.recycle()
    return KaraokeGlow(alpha.asImageBitmap(), left + offsets[0], top + offsets[1])
}

@Composable
fun LyricsMainText(
    line: LrcEntry,
    // 逐字进度 State：仅在 drawWithContent 内读取（draw 期失效，不触发重组）；
    // 非当前行传 null。内部整体提前 LYRICS_TIME_OFFSET_MS 对齐歌声。
    progressState: androidx.compose.runtime.State<Long>?,
    isCurrentLine: Boolean,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    // 主歌词字重（编辑面板「歌词粗细」），默认 Bold 保持原口径
    fontWeight: FontWeight = FontWeight.Bold,
    karaokeEnabled: Boolean = true,
    // 逐字辉光泛光（外观弹窗「辉光歌词」，默认开）：false 时逐字路径不画泛光层
    glowEnabled: Boolean = true,
    // 文字基色：默认白色（深色沉浸背景）；浅色模式播放页传深色强调色
    textColor: Color = Color.White,
    // 水平对齐（2026-10-30 歌词居中修复）：跟随调用方（编辑面板「歌词居中」开 → Center），
    // 逐字路径的透明测量 Text 与逐字绘制层同用一份排版结果，居中偏移天然一致
    textAlign: TextAlign = TextAlign.Start,
) {
    if (!isCurrentLine || line.words.isNullOrEmpty() || !karaokeEnabled) {
        Text(
            text = line.mainText,
            color = textColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            lineHeight = lineHeight
        )
        return
    }

    val words = line.words
    val activeColor = textColor
    // 未唱到的字的 alpha：暗字直接画这个值，混合态则用行级 DstIn 遮罩乘到整层上
    val inactiveAlpha = 0.35f
    val inactiveColor = textColor.copy(alpha = inactiveAlpha)
    val fullText = line.mainText

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val textMeasurer = rememberTextMeasurer()

    // 逐字泛光缓存（光栅按排版行懒建）：排版结果变化即重建，一行一份
    val glowDensity = LocalDensity.current
    val glowLayoutDirection = LocalLayoutDirection.current
    val glowCache = remember(layoutResult) { KaraokeGlowCache() }

    // 每个排版行单独再排一次（用测量占位那份排版的最终样式/约束/字体解析器，字形与位置完全一致）。
    // 为什么要拆行：英文的下伸（y/g/p）与下一行的上伸（b/l/d）在纵向上是交错的 —— 任何基于
    // 整段排版的纵向裁剪都切不开两行（裁剪线要么切掉本行下伸，要么让邻行整段重画把别行墨
    // 按本行状态再画一遍）。用户 2026-11-17 反馈的「y/g 必定串行、下沉笔画自己那句不亮，
    // 跟着下一句才亮」就是邻行未开唱的整段重画把本行下伸盖成暗色。拆行后每行只画自己的
    // 字形，行间不再需要任何裁剪。
    val rowLayouts = remember(layoutResult, textMeasurer) {
        val l = layoutResult ?: return@remember null
        if (l.lineCount <= 1) return@remember null
        runCatching {
            val style = l.layoutInput.style
            val constraints = l.layoutInput.constraints
            List(l.lineCount) { row ->
                val start = l.getLineStart(row)
                val end = l.getLineEnd(row, visibleEnd = true)
                if (end <= start) null else textMeasurer.measure(
                    text = androidx.compose.ui.text.AnnotatedString(fullText.substring(start, end)),
                    style = style,
                    constraints = constraints,
                    layoutDirection = l.layoutInput.layoutDirection,
                    density = l.layoutInput.density,
                    fontFamilyResolver = l.layoutInput.fontFamilyResolver,
                )
            }
        }.getOrNull()
    }

    Box {
        // 只负责测量与占位：颜色透明。所有字（含未唱的暗字）都由下面的逐字层画 ——
        // 分两层画会重影：亮字上浮了，暗字还留在原位，看起来就是双影，而且像把
        // 下面几行也带歪了（2026-10-26 用户反馈）。
        Text(
            text = fullText,
            color = Color.Transparent,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            lineHeight = lineHeight,
            onTextLayout = { layoutResult = it }
        )

        // 逐字层（2026-10-26 从 Melox 抄过来的逐字特性，同日二次修正重影/闪烁）：
        // 关键约束：**每个字只画一次，且横向严格裁在自己的字框内**。
        // 上一版把裁剪框按光晕半径外扩 8dp，于是邻字的墨迹会落进本字裁剪框里、被按
        // 本字的 dy 再画一遍；而本字又在自己框里画一份。一个字因此以两三个不同 dy
        // 同时出现，未唱到的字还会跟着邻居的动画一起滑动 —— 看到的就是重叠重影 +
        // 未播放到的字一直在闪（2026-10-26 用户反馈）。
        // 现在：
        //   1. 逐字逻辑与微上升保持（仍对齐 Melox：错峰起唱、cos 上浮 0→-2dp）；
        //   2. 暗字不再靠"再画一份"，改为整层画完后用一条**行级 DstIn 渐变**把未唱到
        //      的部分统一压回 0.35 alpha —— 每个像素只被乘一次，稳定不闪，边界也仍然
        //      落在字内部、随进度连续推进（平滑扫光不跳块）；
        //   3. 逐字泛光不再用文本 Shadow（它会按整段字形糊、漏到整句），改为几何方案：
        //      本行光栅化一次 → 取该字切片做高斯模糊 → 贴一张有物理边界的 alpha 图；
        //   4. 整行全未唱 / 全唱完时直接退回"整行一次绘制"，连逐字裁剪都不做。
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    val layout = layoutResult ?: return@drawWithContent
                    val totalLen = layout.layoutInput.text.length
                    if (totalLen == 0) return@drawWithContent
                    // draw 期读取逐字进度（整体提前 LYRICS_TIME_OFFSET_MS 对齐歌声）
                    val progress = (progressState?.value ?: 0L) + LYRICS_TIME_OFFSET_MS
                    val floatMaxPx = 2.dp.toPx()
                    val glowRadiusPx = 4.dp.toPx()
                    val fadePx = 12.dp.toPx()
                    // 光栅四周留白：0.5 字高，容纳紧行距下溢出行框的首尾行字墨
                    val rasterPadPx = ceil(with(glowDensity) { fontSize.toPx() } * 0.5f).toInt()
                    // 横向一律裁在字框内，不做不分行的外扩：外扩必然串到相邻的字

                    // 按「排版行」分组：歌词换行后每一行必须独立扫光。用一条贯穿整段的
                    // 水平遮罩会出错 —— 第 2 行行首的 x 比第 1 行的边界还小，于是第 1 行
                    // 没唱完第 2 行左侧就一直亮着；等第 2 行开唱、边界跳回行首，第 1 行又
                    // 被整行压暗重跑（2026-10-26 用户反馈"上下行互相影响"）。
                    val lineCount = layout.lineCount.coerceAtLeast(1)
                    val rowGlyphs = ArrayList<MutableList<KaraokeGlyph>>(lineCount)
                    repeat(lineCount) { rowGlyphs.add(ArrayList()) }
                    val rowStarted = BooleanArray(lineCount)            // 该行是否已有字开始唱
                    val rowDone = BooleanArray(lineCount) { true }      // 该行是否全部唱完
                    val rowRevealX = FloatArray(lineCount) { -1f }      // 正在唱的字内部边界
                    val rowLastSungRight = FloatArray(lineCount) { -1f } // 词间空档时的边界兜底

                    var charOffset = 0
                    for (word in words) {
                        val wordLen = word.text.length
                        if (wordLen <= 0) continue
                        val wordDur = (word.endTime - word.startTime).coerceAtLeast(1L)
                        val window = (wordDur * (2f / (wordLen + 1)))
                            .coerceAtMost(wordDur.toFloat())
                            .coerceAtLeast(1f)
                        for (i in 0 until wordLen) {
                            val index = charOffset + i
                            if (index >= totalLen) break
                            // 逐字错峰：词内第 i 个字从 (词时长-窗口) 的 i/(n-1) 处起唱
                            val ratio = if (wordLen == 1) 0f else i.toFloat() / (wordLen - 1)
                            val charStart = word.startTime + ((wordDur - window) * ratio).toLong()
                            val p = ((progress - charStart) / window).coerceIn(0f, 1f)
                            // 微上升：0 → -floatMaxPx（cos 缓动），后半段保持
                            val dy = -floatMaxPx * (1f - cos(p * PI).toFloat()) * 0.5f
                            // 泛光包络：只有正在唱的那一个字才亮，sin² 在字中段最强，唱完归零
                            val glowAlpha = if (p > 0f && p < 1f) {
                                val s = sin(p * PI).toFloat()
                                s * s
                            } else {
                                0f
                            }
                            val box = layout.getBoundingBox(index)
                            val row = layout.getLineForOffset(index).coerceIn(0, lineCount - 1)
                            rowGlyphs[row].add(
                                KaraokeGlyph(
                                    index = index,
                                    left = box.left,
                                    top = box.top,
                                    right = box.right,
                                    bottom = box.bottom,
                                    dy = dy,
                                    glowAlpha = glowAlpha,
                                )
                            )
                            if (p > 0f) rowStarted[row] = true
                            if (p < 1f) rowDone[row] = false
                            if (p >= 1f) {
                                rowLastSungRight[row] = maxOf(rowLastSungRight[row], box.right)
                            }
                            if (p > 0f && p < 1f) {
                                rowRevealX[row] = maxOf(rowRevealX[row], box.left + box.width * p)
                            }
                        }
                        charOffset += wordLen
                    }



                    // 每个排版行拆开、只画自己的字形（rowLayouts 见上）。英文的下伸（y/g/p）
                    // 与下一行上伸（b/l/d）在紧行距下纵向交错，任何基于整段排版的纵向
                    // 裁剪都切不开：切了本行下伸，邻行整段重画又把本行墨按邻行状态再画一遍
                    // —— 这正是「下沉笔画自己那句不亮、跟着下一句才亮」的成因。
                    // 拆行后行间不再需要任何裁剪（2026-11-17 用户反馈）。
                    for (row in 0 until lineCount) {
                        val glyphs = rowGlyphs[row]
                        if (glyphs.isEmpty()) continue
                        val rowLayout = rowLayouts?.getOrNull(row)
                        // 行子串排版相对整段排版的落点：水平按行左边界差（居中/对齐），
                        // 纵向按基线差。行布局拿不到时退回整段排版（dyRow 全 0）。
                        val dx = if (rowLayout != null) {
                            layout.getLineLeft(row) - rowLayout.getLineLeft(0)
                        } else 0f
                        val dyRow = if (rowLayout != null) {
                            layout.getLineBaseline(row) - rowLayout.getLineBaseline(0)
                        } else 0f
                        val rowText = rowLayout ?: layout
                        // 行布局可用时纵向完全不裁；只有在退回整段排版时才用行框兜底
                        val clipTop = if (rowLayout != null) -100_000f else layout.getLineTop(row)
                        val clipBottom = if (rowLayout != null) 100_000f else layout.getLineBottom(row)
                        if (!rowStarted[row]) {
                            // 这一行还没开唱：整行一次绘制，只含本行字形，不会碰到别的行
                            clipRect(left = 0f, top = clipTop, right = size.width, bottom = clipBottom) {
                                drawText(
                                    textLayoutResult = rowText,
                                    color = inactiveColor,
                                    topLeft = Offset(dx, dyRow),
                                )
                            }
                        } else if (rowDone[row]) {
                            // 这一行唱完：每个字都已浮到最高位，整行一次绘制即可
                            clipRect(
                                left = 0f,
                                top = clipTop - floatMaxPx,
                                right = size.width,
                                bottom = clipBottom - floatMaxPx,
                            ) {
                                drawText(
                                    textLayoutResult = rowText,
                                    color = activeColor,
                                    topLeft = Offset(dx, dyRow - floatMaxPx),
                                )
                            }
                        } else {
                            // 混合态：逐字绘制 + **本行自己的**渐变遮罩（不外溢到别的行）
                            val rowLeft = glyphs.minOf { it.left }
                            val rowRight = glyphs.maxOf { it.right }
                            val revealX = if (rowRevealX[row] >= 0f) {
                                rowRevealX[row]
                            } else {
                                rowLastSungRight[row]
                            }
                            // 图层边界用**整段排版坐标**（字框本身就是整段坐标）：行排版在
                            // 绘制时已按 (dx, dyRow) 贴回整段坐标系，这里不能再加 dyRow，
                            // 否则第 2 行起裁剪框整体下移一行，正是「第一行正常、后面被
                            // 裁掉半边」（2026-11-17 用户 8.6.227 反馈）。
                            // 纵向再各放半个字高：紧行距下字框本身比字墨窄，不放会把本行
                            // 上下伸切掉（与 8.6.223/8.6.225 同一坑）。
                            val layerBounds = Rect(
                                rowLeft - fadePx - glowRadiusPx * 2f,
                                glyphs.minOf { it.top } - rasterPadPx - glowRadiusPx * 3f - floatMaxPx,
                                rowRight + fadePx + glowRadiusPx * 2f,
                                glyphs.maxOf { it.bottom } + rasterPadPx + glowRadiusPx * 3f + floatMaxPx,
                            )
                            drawIntoCanvas { canvas ->
                                canvas.saveLayer(layerBounds, Paint())
                                // ① 文字：每个字只画一次，横向裁在本字字框内（字框互不重叠），
                                //    纵向随本字上浮量 dy 平移边界；行布局下纵向不限
                                for (g in glyphs) {
                                    clipRect(
                                        left = g.left,
                                        top = clipTop + g.dy,
                                        right = g.right,
                                        bottom = clipBottom + g.dy,
                                    ) {
                                        drawText(
                                            textLayoutResult = rowText,
                                            color = activeColor,
                                            topLeft = Offset(dx, dyRow + g.dy),
                                        )
                                    }
                                }
                                // ② 本行渐变遮罩：边界之后统一压回暗色 alpha，12dp 软过渡
                                val maskLeft = revealX
                                val span = layerBounds.right - maskLeft
                                if (maskLeft >= 0f && span > 0.01f) {
                                    val fadeStop = (fadePx / span).coerceIn(0.001f, 1f)
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            0f to Color.White,
                                            fadeStop to Color.White.copy(alpha = inactiveAlpha),
                                            1f to Color.White.copy(alpha = inactiveAlpha),
                                            startX = maskLeft,
                                            endX = layerBounds.right,
                                        ),
                                        topLeft = Offset(maskLeft, layerBounds.top),
                                        size = Size(span, layerBounds.height),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                                // ③ 逐字泛光：贴预烘焙好的模糊 alpha 图（画在遮罩之后，
                                //    所以泛光本身不会被压暗）。图有物理边界，绝不会漏到整句；
                                //    只有"正在唱的那一个字"有，唱完即消失。
                                //    外观弹窗「辉光歌词」关闭时整段跳过（glowCache 懒建，
                                //    不进循环就不建）。
                                if (glowEnabled) {
                                    for (g in glyphs) {
                                        if (g.glowAlpha <= 0.02f) continue
                                        // 字框换算回本行排版坐标（光栅按行建、按行坐标切片）
                                        val glow = glowCache.get(
                                            row = row,
                                            index = g.index,
                                            layout = rowText,
                                            density = glowDensity,
                                            layoutDirection = glowLayoutDirection,
                                            padPx = rasterPadPx,
                                            box = Rect(
                                                g.left - dx,
                                                g.top - dyRow,
                                                g.right - dx,
                                                g.bottom - dyRow,
                                            ),
                                            blurPx = glowRadiusPx,
                                        ) ?: continue
                                        drawImage(
                                            image = glow.image,
                                            topLeft = Offset(glow.dx + dx, glow.dy + dyRow + g.dy),
                                            alpha = 0.55f * g.glowAlpha,
                                            colorFilter = ColorFilter.tint(activeColor),
                                        )
                                    }
                                }
                                canvas.restore()
                            }
                        }
                    }
                }
        )
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}

@Composable
fun InteractiveProgressBar(
    // 进度以延迟读取下发：Canvas draw 期取当前值，进度逐帧推进不再触发本组件
    // 重组，也不再逐帧重启 LaunchedEffect（旧实现两者都是歌词页卡顿主因之一）
    progressProvider: () -> Float,
    duration: Long,
    onSeek: (Long) -> Unit,
    onScrubbingChange: (Boolean) -> Unit = {},
    // 拖动中的实时进度（2026-10-30 用户口径"调整拖动条时，进度条左下的数字实时变更"）：
    // 按下/拖动持续回调 0..1；对账完成（真实进度追上 seek 目标）后回调 null，
    // 调用方的时长标签据此在「拖动位置 ↔ 实时进度」间切换
    onScrubProgress: (Float?) -> Unit = {},
    trackColor: Color = Color.White.copy(alpha = 0.2f),
    fillColor: Color = Color.White,
    seekBarMode: SeekBarMode = SeekBarMode.TAP,
    modifier: Modifier = Modifier,
    // 歌曲切换键：换歌时清掉 seek 对账残留 —— 否则切歌后新进度长时间对不上旧歌的目标位，
    // 绘制会一直停在旧目标直到重开播放界面（2026-10-24 用户反馈的"切歌后进度条不刷新"）
    resetKey: Any? = null
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var pendingSeekProgress by remember { mutableStateOf<Float?>(null) }

    // 拖动进度条期间关掉左右翻页与下拉收起（2026-11-05 用户口径："用户拖动进度条的时候，
    // 不要触发左右切换页面也不要触发收起播放界面动作，现在播放界面的那个是有概率触发的"）。
    // 写入点在手势回调里（同步、当帧生效，不等 recomposition），读取点见 LocalPlayerScrubbing。
    val scrubbingState = LocalPlayerScrubbing.current
    fun setDragging(value: Boolean) {
        isDragging = value
        scrubbingState.value = value
        onScrubbingChange(value)
    }
    // 保险：拖动途中被移出组合（切歌/翻页/关播放页）时手势协程会被取消，
    // 收尾代码不一定跑到 —— 标记若停在 true 会把翻页与下拉永关。
    DisposableEffect(Unit) {
        onDispose { scrubbingState.value = false }
    }

    LaunchedEffect(resetKey) {
        pendingSeekProgress = null
    }

    // 拖动落点对账：进度追上 seek 目标（±0.02）前，进度条停在目标位，
    // 对齐后清除 pending 恢复实时跟随（与旧实现逐次 diff 检查语义一致）
    LaunchedEffect(isDragging, pendingSeekProgress) {
        if (isDragging) return@LaunchedEffect
        val pending = pendingSeekProgress ?: return@LaunchedEffect
        snapshotFlow { progressProvider() }.collect { p ->
            if (kotlin.math.abs(p - pending) <= 0.02f) {
                pendingSeekProgress = null
                dragProgress = p
                onScrubProgress(null)
            }
        }
    }

    val trackHeight by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isDragging) 12.dp else 6.dp,
        label = "trackHeight"
    )
    // 拖动中 = 普通进度条：弥散光长尾 + 头部光团立刻收掉（0ms，不留拖影），
    // 松手后再用 300ms 淡回来（2026-11-04 用户口径"拖动进度条时隐藏掉那些元素
    // 变成普通的进度条，松手才淡入回来"）。淡出不能留过渡时间，否则跟手拖动时
    // 那团雾会拖着走一段，看着像卡了一下。
    //
    // 2026-12-12 用户「把浅色模式下播放界面的辉光去掉，只留深色模式的」：
    // 弥散光 / 头部光团是**深色档**的彗星效果（白 fillColor 在暗底上发光）；
    // 浅色档 fillColor 是封面主色的近黑深调，同一套光晕在亮底上不是辉光而是一团黑雾。
    // 所以浅色档整段不画（glowAlpha 恒 0 → 条身坡道也一并压平成实色，退化成普通进度条）。
    //
    // ⚠️ 必须读**播放页局部**深浅档（编辑面板「深浅模式」），不能读全局
    // rememberEffectiveDarkTheme() —— 深色全局下选「浅色」时全局仍为 dark，判错。
    val playerIsDark = when (com.sennagiapp.mgaide.ui.settings.rememberPlayerThemeModeState().value) {
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.FOLLOW -> rememberEffectiveDarkTheme()
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.LIGHT -> false
        com.sennagiapp.mgaide.ui.settings.PlayerThemeMode.DARK -> true
    }
    val glowAlpha by animateFloatAsState(
        targetValue = if (isDragging || !playerIsDark) 0f else 1f,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 300),
        label = "progressGlowAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(duration, seekBarMode) {
                when (seekBarMode) {
                    SeekBarMode.TAP -> {
                        // 点按式 = **按下即跳转 + 按住可继续拖拽**（2026-10-30 用户口径：
                        // "点按式要支持拖动，点按上去之后要支持再拖拽调整。只是相比于相对式，
                        // 点按的是立刻到手指点击处，然后再拖动"）。
                        // 与相对式的区别只有一处：起点/跟随都按手指的**绝对 x 位置**换算，
                        // 而不是从当前进度叠增量。旧实现只有 detectTapGestures，手指一落下
                        // 就被判成"轻点"、拖动完全不跟手。
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val width = size.width
                            if (width <= 0) return@awaitEachGesture
                            val downProgress = (down.position.x / width).coerceIn(0f, 1f)
                            // 先吃掉 down：点按式下本区域的横向拖动属于"调进度"，
                            // 不该再让 pager 拿去翻页
                            down.consume()
                            setDragging(true)
                            pendingSeekProgress = null
                            dragProgress = downProgress
                            onScrubProgress(downProgress)
                            // 立刻 seek 到手指处（不等松手）
                            onSeek((downProgress * duration).toLong())

                            var lastProgress = downProgress
                            var released = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        released = true
                                        change.consume()
                                        break
                                    }
                                    if (change.position != change.previousPosition) {
                                        lastProgress = (change.position.x / width).coerceIn(0f, 1f)
                                        dragProgress = lastProgress
                                        onScrubProgress(lastProgress)
                                        change.consume()
                                    }
                                }
                            } finally {
                                // 手势被取消（pointerInput 重启/整页销毁）也必须落到 false，
                                // 否则 scrubbing 标记会把翻页与下拉一直关着
                                setDragging(false)
                            }
                            // 拖动过才补一次 seek；单纯点一下按下时已经发过了，不重复
                            if (released && kotlin.math.abs(lastProgress - downProgress) > 0.0005f) {
                                onSeek((lastProgress * duration).toLong())
                            }
                            // 停在落点等播放进度追上（与相对式同一套对账）；
                            // scrub 覆盖保持到对账完成，期间左下时间显示 seek 目标
                            pendingSeekProgress = lastProgress
                        }
                    }
                    SeekBarMode.RELATIVE_DRAG -> {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                setDragging(true)
                                pendingSeekProgress = null
                                dragProgress = progressProvider()
                                onScrubProgress(dragProgress)
                            },
                            onDragEnd = {
                                setDragging(false)
                                pendingSeekProgress = dragProgress
                                onSeek((dragProgress * duration).toLong())
                            },
                            onDragCancel = {
                                setDragging(false)
                                pendingSeekProgress = null
                                onScrubProgress(null)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consumeAllChanges()
                                val width = size.width
                                if (width > 0) {
                                    val delta = dragAmount / width
                                    dragProgress = (dragProgress + delta).coerceIn(0f, 1f)
                                    onScrubProgress(dragProgress)
                                }
                            }
                        )
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                // 画布固定 24dp 高、轨道在画布里垂直居中画：标准图里的彗头是一团
                // 圆光，明显盖过轨道上下沿（各溢出约 0.6 个条高）。画布若只有条高，
                // 溢出的那部分会被画布自身裁掉，怎么调 alpha 都出不来（2026-11-04
                // 用户对比截图"这也不一样啊"）。
                .height(24.dp)
        ) {
            // 用 drawRoundRect 画胶囊，不再用 drawLine(StrokeCap.Round)：
            // 圆头线帽会向起点外侧伸出 strokeWidth/2，手机横屏右栏把进度条贴到
            // 本栏左缘后（2026-10-27 去掉内部左边距），伸出的一半圆头正好被
            // Pager 的页面裁剪切掉，左端就成了直角（2026-10-27 用户反馈）。
            // roundRect 的圆角永远在自身边界内，不怕贴边。
            val strokeWidth = trackHeight.toPx()
            val trackTop = (size.height - strokeWidth) / 2f
            val corner = CornerRadius(strokeWidth / 2f, strokeWidth / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, strokeWidth),
                cornerRadius = corner
            )

            // draw 期取值：拖动跟随手；seek 对账期停在目标位；其余实时跟随进度
            val fraction = (
                if (isDragging) dragProgress else pendingSeekProgress ?: progressProvider()
                ).coerceIn(0f, 1f)
            if (fraction > 0f) {
                // 宽度小于一个圆头时按圆头直径取，保证始终是胶囊而不是方点
                val fillWidth = (size.width * fraction).coerceAtLeast(strokeWidth)
                val cy = trackTop + strokeWidth / 2f

                // 条身亮度坡道（2026-11-04 第三次按标准图重做，这次是照着像素实测
                // 拟合的，单位=整条高 hb，d=距端点的距离）。标准图中线上量到的
                // 「最终 alpha」（条身压在轨道上的合成值）：
                //   d(hb) 13.7 10.7  9.2  7.7  6.2  5.2  4.2  3.1  2.1  1.6  0
                //   合成  0.61 0.61 0.62 0.69 0.77 0.82 0.87 0.92 0.97 1.00 1.00
                // 先减掉底下 0.20 的轨道（合成 α = 1-(1-条身α)(1-0.20)）换算成条身
                // 自己该有的 alpha，才是下面这组数。上一版直接拿合成值当条身颜色，
                // 叠上轨道后整条偏亮，而且按填充比例从尾端一路淡、远端不是平的，
                // 两处都和标准图对不上（用户："还是不一样…像彗星划过一样"）。
                // 注意这几个值比"从合成值反算"的略低一点点：弥散光是画在条身**之前**
                // 的，条身半透的地方会透出下面那层雾，所以条身自身要再压暗 ~0.02，
                // 叠加后才是标准图量到的那组数。
                val rampPoints = listOf(
                    10f to 0.50f, 8f to 0.58f, 6f to 0.69f, 4.5f to 0.79f,
                    3f to 0.885f, 2f to 0.96f, 1.5f to 1f, 0f to 1f,
                )
                // 按 d 降序 → 位置升序；填充不足 10hb 时多个点会钳到 0，须保序去重
                // （同一点保留更靠端点的亮度），保证 Brush.horizontalGradient 严格递增。
                // 拖动时（glowAlpha→0）坡道也一并压平成一条实色，整根就退化成
                // "普通的进度条"——渐变本身也是彗星效果的一部分，只收弥散光的话
                // 端点前仍是一段发白的斜光，不像普通进度条（2026-11-04 用户口径
                // "拖动进度条时隐藏掉那些元素变成普通的进度条"）。
                val flatFillAlpha = 0.88f
                val rampStops = ArrayList<Pair<Float, Color>>(rampPoints.size)
                for ((distH, rampAlpha) in rampPoints) {
                    val fx = (1f - distH * strokeWidth / fillWidth).coerceIn(0f, 1f)
                    val alpha = glowAlpha * rampAlpha + (1f - glowAlpha) * flatFillAlpha
                    val last = rampStops.lastOrNull()
                    when {
                        last == null || fx > last.first ->
                            rampStops.add(fx to fillColor.copy(alpha = alpha))
                        fx == last.first ->
                            rampStops[rampStops.lastIndex] = fx to fillColor.copy(alpha = alpha)
                    }
                }

                // 拖尾强度随进度淡入：前 1/3 从无到满，之后全程保持（2026-11-04 用户口径）。
                // 端点刚离开起点时整条进度条还很短，一上来就是满强度光晕会在左端糊成一团，
                // 先随进度淡入再稳定，离开 1/3 后不再变化。
                val tailGlow = glowAlpha * (fraction / (1f / 3f)).coerceIn(0f, 1f)
                if (tailGlow > 0.001f) {
                    // 弥散光（2026-11-04 照标准图像素实测拟合）：它不是端点上一颗球，
                    // 而是贴着条身上下沿、越靠近头部越亮的一层雾。实测（hb=条高）：
                    //   离条身边缘 0.1hb→0.45、0.2hb→0.33、0.3hb→0.19、0.5hb→0.05
                    //   沿条身往左 1.6hb→0.42、2.6hb→0.33、3.6hb→0.26、4.6hb→0.18
                    //   6.6hb→0.086、7.6hb→0.06、11hb 之外归零
                    // 横纵两个剖面相互独立，所以不用一层层胶囊去逼近（层数少会露出
                    // alpha 台阶，看着像套了个方块），而是在离屏 layer 里把纵向渐变和
                    // 横向渐变用 DstIn 相乘——两个一维渐变本身连续，乘出来就是这团雾。
                    val vStops = floatArrayOf(
                        0f, 0.13f, 0.204f, 0.24f, 0.278f, 0.315f, 0.407f, 0.5f,
                        0.593f, 0.685f, 0.722f, 0.76f, 0.796f, 0.87f, 1f,
                    )
                    val vAlphas = floatArrayOf(
                        0f, 0.05f, 0.19f, 0.33f, 0.45f, 0.50f, 0.53f, 0.55f,
                        0.53f, 0.50f, 0.45f, 0.33f, 0.19f, 0.05f, 0f,
                    )
                    // 横向剖面（0 = 端点左 11.5hb，1 = 端点）：到端点处已经收到 0，
                    // 收口留给下面那颗圆形光团，这样端点的轮廓才是圆弧而不是一刀切。
                    val hStops = floatArrayOf(
                        0f, 0.339f, 0.426f, 0.513f, 0.6f, 0.687f, 0.774f, 0.861f,
                        0.943f, 0.974f, 1f,
                    )
                    val hAlphas = floatArrayOf(
                        0.02f, 0.13f, 0.19f, 0.28f, 0.40f, 0.57f, 0.73f, 0.95f,
                        0.75f, 0.45f, 0f,
                    )
                    val glowStart = fillWidth - 11.5f * strokeWidth
                    val glowHalf = 1.35f * strokeWidth
                    val glowTop = cy - glowHalf
                    val glowW = fillWidth - glowStart
                    val glowH = glowHalf * 2f
                    // 裁到轨道范围内：端点靠近起点时，往左 11.5hb 的拖尾会越过轨道
                    // 起始点画到外面（2026-11-04 用户截图"拖尾不要拖到轨道起始点左侧"）。
                    // 只裁左右 —— 纵向光晕本来就该溢出轨道上下沿（见上面画布 24dp 的说明）。
                    clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                    drawIntoCanvas { canvas ->
                        val n = canvas.nativeCanvas
                        n.saveLayer(glowStart, glowTop, fillWidth, cy + glowHalf, null)
                        // 纵向：以圆心对称，越过条身边缘后快速衰减
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = Array(vStops.size) { i ->
                                    vStops[i] to fillColor.copy(alpha = vAlphas[i] * tailGlow)
                                },
                                startY = glowTop,
                                endY = cy + glowHalf,
                            ),
                            topLeft = Offset(glowStart, glowTop),
                            size = Size(glowW, glowH),
                        )
                        // 横向：端点处最亮，往左 11.5hb 淡到 0
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = Array(hStops.size) { i ->
                                    hStops[i] to fillColor.copy(alpha = hAlphas[i])
                                },
                                startX = glowStart,
                                endX = fillWidth,
                            ),
                            topLeft = Offset(glowStart, glowTop),
                            size = Size(glowW, glowH),
                            blendMode = BlendMode.DstIn,
                        )
                        n.restore()
                    }
                    // 头部光团：以条身圆头圆心为中心的椭圆光，负责端点的圆弧轮廓。
                    // 上面那条长尾是矩形（右端 alpha 收到 0，看不出边），端点这一圈
                    // 全靠这颗椭圆收口，标准图里"接近焦点那一块被弥散光包围"就是它。
                    val bulbCx = (fillWidth - 0.5f * strokeWidth).coerceAtLeast(0f)
                    val bulbRx = 1.55f * strokeWidth
                    val bulbRy = 1.15f * strokeWidth
                    val bulbScale = (bulbCx / bulbRx).coerceIn(0f, 1f)
                    if (bulbScale > 0.01f) {
                        val rx = bulbRx * bulbScale
                        val ry = bulbRy * bulbScale
                        scale(scaleX = rx / ry, scaleY = 1f, pivot = Offset(bulbCx, cy)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0f to fillColor.copy(alpha = 0.34f * tailGlow),
                                        0.35f to fillColor.copy(alpha = 0.30f * tailGlow),
                                        0.55f to fillColor.copy(alpha = 0.235f * tailGlow),
                                        0.72f to fillColor.copy(alpha = 0.135f * tailGlow),
                                        0.87f to fillColor.copy(alpha = 0.04f * tailGlow),
                                        1f to Color.Transparent,
                                    ),
                                    center = Offset(bulbCx, cy),
                                    radius = ry,
                                ),
                                radius = ry,
                                center = Offset(bulbCx, cy),
                            )
                        }
                    }
                    }
                }

                // 条身：从远端到端点沿坡道提亮，端点就是实色圆头。
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colorStops = rampStops.toTypedArray(),
                        startX = 0f,
                        endX = fillWidth,
                    ),
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillWidth, strokeWidth),
                    cornerRadius = corner,
                )
            }
        }
    }
}
/**
 * 播放界面左下角的"当前时间"文字。
 *
 * 单独抽出来的唯一目的：把 `progress` 的读取**限制在这一行**。
 * 进度 250ms 更新一次，若让父级直接读，整个播放界面都会跟着重组。
 *
 * [scrubProgress] 非空 = 正在拖动进度条（或拖动后对账中）：左下时间显示**拖动位置**
 * 而非真实播放进度（2026-10-30 用户口径"调整拖动条时，进度条左下的数字实时变更"），
 * 对账完成后由进度条回调置空、回到实时进度。
 */
@Composable
private fun LyricsTimeText(
    progressState: State<Long>,
    duration: Long,
    color: Color,
    fontSize: TextUnit,
    scrubProgress: Float? = null,
    modifier: Modifier = Modifier,
) {
    // 在子作用域读：只有本 Composable 因进度变化重组
    val progress = scrubProgress?.let { scrub -> if (duration > 0) (scrub * duration).toLong() else 0L }
        ?: progressState.value
    Text(formatTime(progress), color = color, fontSize = fontSize, modifier = modifier)
}
/**
 * 播放界面底部按钮：miuix 圆形按压反馈（替代 IconButton 的默认 ripple）。
 *
 * 与迷你播放器、歌单刷新按钮用的是同一套 `pressable + MiuixIndication`。
 */
@Composable
private fun PlayerBottomIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    tint: Color,
    painter: androidx.compose.ui.graphics.painter.Painter,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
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
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
/** 同上，接受 ImageVector（More / Timer 用的是图标库）。 */
@Composable
private fun PlayerBottomIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    tint: Color,
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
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
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 底部按钮编辑器芯片用的纯图标（无点击语义，点击/拖拽由编辑器的手势层统一处理）。 */
@Composable
private fun PlayerBottomActionChipIcon(
    action: PlayerBottomAction,
    tint: Color,
    iconSize: Dp,
    playMode: Int,
) {
    when (action) {
        PlayerBottomAction.MODE -> Icon(
            painterResource(
                when (playMode) {
                    1 -> AppIcons.ResId_PlayRepeatOne
                    2 -> AppIcons.ResId_PlayShuffle
                    else -> AppIcons.ResId_PlayOrder
                }
            ),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        PlayerBottomAction.DOWNLOAD -> Icon(
            painterResource(AppIcons.ResId_Download),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        PlayerBottomAction.DETAIL -> Icon(
            MgaideIcons.MoreCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        PlayerBottomAction.TIMER -> Icon(
            painterResource(R.drawable.mg_ic_player_sleep_timer),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        PlayerBottomAction.PLAYLIST -> Icon(
            painterResource(AppIcons.ResId_Playlist),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
/**
 * 自实现跑马灯的滚动量（px）：非溢出恒 0；溢出时按 basicMarquee 的默认节奏循环 ——
 * 速度 30dp/s、起始/重复间隔 1200ms、路程 = 整段文字宽 + 容器宽 1/3（留空拍再回起点）。
 *
 * ⚠️ 为什么不继续用 basicMarquee：它的位移发生在**绘制期**（画布平移），布局坐标读不到 ——
 * 2026-11-05 连试两版都恒为 0：①在同一节点修饰符链上读 positionInParent（basicMarquee 是
 * 同 LayoutNode 内部的放置/绘制，读到的是节点外层坐标）；②改成文字子节点做窗口坐标 x 差
 *（绘制期平移不进坐标）。用户两次反馈"还是硬切"。要让左端渐隐跟滚动联动，位移量必须在
 * 自己手里，所以自己滚。位移在绘制期消费（[Modifier.marqueeSelfScroll] 与渐隐遮罩），
 * 逐帧只重绘、不触发重组。
 */
@Composable
private fun rememberMarqueeOffset(
    overflowing: Boolean,
    contentWidthPx: Float,
    viewportWidthPx: Float,
): MutableFloatState {
    // 「禁止歌曲标题滚动」（外观弹窗，按皮肤记忆，2026-11-06）：关闭后溢出标题静态
    // 截断（右缘渐隐），不再自动跑马灯。在这里统一读开关，三个使用点（主标题/
    // 沉浸态标题/歌词页标题）自动全部生效
    val marqueeDisabled = com.sennagiapp.mgaide.ui.settings.rememberSongTitleMarqueeDisabledState().value
    val velocityPxPerSecond = with(LocalDensity.current) { MARQUEE_VELOCITY.toPx() }
    val offset = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(overflowing, contentWidthPx, viewportWidthPx, marqueeDisabled) {
        offset.floatValue = 0f
        if (!overflowing || marqueeDisabled || contentWidthPx <= 0f || viewportWidthPx <= 0f) {
            return@LaunchedEffect
        }
        // 整段路程 = 文字要推出视口的量 + 容器宽 1/3 的空拍（MarqueeDefaults.Spacing）
        val distancePx = contentWidthPx + viewportWidthPx / 3f
        val durationMillis = (distancePx / velocityPxPerSecond * 1000f).toInt().coerceAtLeast(1)
        // 重入时长：从右缘滑回原位，走一个视口宽
        val reentryMillis = (viewportWidthPx / velocityPxPerSecond * 1000f).toInt().coerceAtLeast(1)
        var firstLoop = true
        while (true) {
            delay(if (firstLoop) MARQUEE_INITIAL_DELAY_MILLIS else MARQUEE_REPEAT_DELAY_MILLIS)
            firstLoop = false
            animate(
                initialValue = 0f,
                targetValue = distancePx,
                animationSpec = tween(durationMillis, easing = LinearEasing),
            ) { value, _ -> offset.floatValue = value }
            delay(MARQUEE_REPEAT_DELAY_MILLIS)
            // 重入（2026-11-06 修"滚完之后只会闪现从原位出现"）：此刻文字完全在视口
            // 左侧外，先把 offset 瞬移到 -viewportWidth（文字整体在右缘外，两个状态
            // 视口内都为空，跳变无感），再从右侧滑回原位 —— 观感即"滚完从右侧出现"
            animate(
                initialValue = -viewportWidthPx,
                targetValue = 0f,
                animationSpec = tween(reentryMillis, easing = LinearEasing),
            ) { value, _ -> offset.floatValue = value }
        }
    }
    return offset
}

/** 自实现跑马灯：把内容按 [offsetPx]（px，向左为正）平移，并裁在本节点边界内。 */
internal fun Modifier.marqueeSelfScroll(offsetPx: () -> Float): Modifier =
    this
        // 内容按无限宽测量：onTextLayout 拿到的才是整段文字的自然宽度（溢出判定靠它），
        // 与 basicMarquee 的测量口径一致
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
            val height = if (constraints.hasBoundedHeight) {
                minOf(placeable.height, constraints.maxHeight)
            } else {
                placeable.height
            }
            layout(width, height) {
                placeable.place(0, 0)
            }
        }
        .drawWithContent {
            clipRect {
                translate(left = -offsetPx()) {
                    // drawContent 只在 ContentDrawScope（drawWithContent 的接收者）上存在，
                    // clipRect/translate 的块里要把外层接收者显式带上
                    this@drawWithContent.drawContent()
                }
            }
        }

private val MARQUEE_VELOCITY = 30.dp
private const val MARQUEE_INITIAL_DELAY_MILLIS = 1200L
private const val MARQUEE_REPEAT_DELAY_MILLIS = 1200L

/**
 * 跑马灯文字的两端渐隐（**仅当文字真的比容器宽时**才生效）。
 *
 * ⚠️ 之前是无条件切最右 28dp —— 短歌名根本没到边界也被削掉一截。
 * 现在由调用点用 `onTextLayout` 的文字实宽对比容器宽判断"是否溢出"，
 * 只有溢出时（文字顶到边界 / 正在左右滚动）才启用遮罩。
 *
 * 右端常驻、左端随滚动淡入（2026-11-05 用户口径："左侧也帮我做成和右侧超出部分的
 * 渐进式淡化"→ 之后补的反馈："左侧不一样，头部静置时不需要淡化显示"）。
 * 右端在静止时也在裁字，必须常驻；左端只有在 marquee 真的把文字推出去了才会裁字，
 * 所以用 [scrolledPx] 把左端渐隐的强度跟滚动量绑定：位移 0 时左缘全实心，滚过 [width]
 * 后到满强度。位移是**绘制期**读的，逐帧变化只重绘、不触发重组。
 *
 * 遮罩本身用 `BlendMode.DstIn`：只作用在本节点已绘制的内容上，
 * 不影响背后的动态背景（与迷你播放器的滑动边缘遮罩同一套）。
 */
internal fun Modifier.fadeMarqueeEdges(
    width: Dp,
    enabled: Boolean,
    scrolledPx: () -> Float = { 0f },
): Modifier =
    if (!enabled) this else this
        .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val maskPx = width.toPx().coerceAtMost(size.width * 0.45f)
            if (maskPx <= 0f) return@drawWithContent
            // 两侧各占一份，中段保持全不透明（两段加起来最多 90%，中间必有一条实心）
            val edgeFraction = (maskPx / size.width.coerceAtLeast(1f)).coerceIn(0f, 0.45f)
            // 左端淡化强度 = 已经滚出去多少（推满整段 maskPx 才算满）
            val leftFade = (scrolledPx() / maskPx).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 1f - leftFade),
                    edgeFraction to Color.Black,
                    (1f - edgeFraction) to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }

// 取色算法（单种子 + 邻近色变奏，含"同一专辑图稳定"的归一化与缓存）已抽到
// com.sennagiapp.mgaide.ui.components.AlbumTones，这里只负责把结果套到 UI 状态上。

/**
 * 编辑态预览卡之间的横向缝隙（2026-10-26 用户口径："在侧边的时候要漏出一些，
 * 和中间的主卡片相差大概 20dp"）。
 *
 * 卡片本身是整页 0.75 缩放居中，两张卡天然相距 (1-0.75)×屏宽 ≈ 90dp；
 * 这里把这个缝压到 20dp，多出来的部分折算成相邻页的位移 —— 于是侧边那页会
 * 被拉进屏幕 25dp 左右，露出一条边，而主卡片仍在正中。
 */
private val EDIT_PREVIEW_SIDE_GAP = 20.dp
