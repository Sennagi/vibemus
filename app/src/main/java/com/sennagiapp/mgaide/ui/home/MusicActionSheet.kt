package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.Canvas
import com.haooz.nexioui.basiccomponent.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons











import top.yukonga.miuix.kmp.window.WindowBottomSheet
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.sheetContentBottomInset
import com.kyant.backdrop.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import com.haooz.nexioui.blurbottomsheet.LocalSheetContentBackdrop
import com.haooz.nexioui.blurbottomsheet.LocalSheetTopBarMaterial
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.i18n.tr
import java.util.Locale
import kotlin.math.roundToInt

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

typealias ShareButtonState = com.sennagiapp.mgaide.download.ShareButtonState

val LocalTemplateActionSheetDismiss = staticCompositionLocalOf<(after: () -> Unit) -> Unit> { { after -> after() } }

@Composable
fun TemplateActionSheet(
    title: String,
    subtitle: String? = null,
    leftIcon: ImageVector,
    rightIcon: ImageVector,
    extraRightIcon: ImageVector? = null,
    backdrop: LayerBackdrop? = null,
    onDismissRequest: () -> Unit,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onExtraRightClick: (() -> Unit)? = null,
    showLeftButton: Boolean = true,
    showRightButton: Boolean = true,
    showExtraRightButton: Boolean = extraRightIcon != null,
    contentTopSpacing: Dp = 8.dp,
    bottomPadding: Dp = 32.dp,
    dismissOnLeftClick: Boolean = true,
    dismissOnRightClick: Boolean = true,
    dismissOnExtraRightClick: Boolean = false,
    sheetGesturesEnabled: Boolean = true,
    immersiveNavigationBar: Boolean = true,
    sheetBackgroundColor: Color? = null,
    /**
     * 内容自带滚动容器（LazyColumn）时置 true：内容铺满弹窗高度，
     * 顶部内边距让位交给内容自己的 contentPadding 首项（[sheetContentTopInset]），
     * 滚动时才能钻进浮层标题栏底下被渐隐。
     */
    scrollableContent: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var showSheet by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismissRequest) }

    // 等退出动画（400ms）播完后再执行外层动作，与原 WindowBottomSheet.onDismissFinished 语义一致
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            pendingAction()
        }
    }

    MgaideBlurBottomSheet(
        show = showSheet,
        title = title,
        sheetBackgroundColor = sheetBackgroundColor,
        onDismissRequest = {
            pendingAction = onDismissRequest
            showSheet = false
        },
        startAction = {
            if (showLeftButton) {
                // 玻璃胶囊（2026-11-23）：与参考项目添加课程弹窗的 × ✓ 一致，
                // 采样弹窗内容而不是页面，内容滚上来时按钮渐显为实心。
                SheetGlassIconButton(
                    onClick = {
                        if (dismissOnLeftClick) {
                            pendingAction = onLeftClick
                            showSheet = false
                        } else {
                            onLeftClick()
                        }
                    },
                    icon = leftIcon,
                    contentDescription = null,
                )
            }
        },
        endAction = {
            if (showRightButton || (showExtraRightButton && extraRightIcon != null)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showExtraRightButton && extraRightIcon != null) {
                        SheetGlassIconButton(
                            onClick = {
                                val action = onExtraRightClick ?: return@SheetGlassIconButton
                                if (dismissOnExtraRightClick) {
                                    pendingAction = action
                                    showSheet = false
                                } else {
                                    action()
                                }
                            },
                            icon = extraRightIcon,
                            contentDescription = null,
                        )
                    }

                    if (showRightButton) {
                        SheetGlassIconButton(
                            onClick = {
                                if (dismissOnRightClick) {
                                    pendingAction = onRightClick
                                    showSheet = false
                                } else {
                                    onRightClick()
                                }
                            },
                            icon = rightIcon,
                            contentDescription = null,
                        )
                    }
                }
            }
        }
    ) {
        CompositionLocalProvider(
            LocalTemplateActionSheetDismiss provides { after ->
                pendingAction = after
                showSheet = false
            }
        ) {
            // 导航栏（小白条）避让**只在容器这一层做，且只在小屏贴底弹窗里做**。
            //
            // 大屏走的是居中悬浮矩形（MgaideBlurBottomSheet → BlurBottomSheetTablet），
            // 它离屏幕底部本来就有间距、内部也不处理 navigationBars，再叠避让会让
            // 弹窗内容整体被顶起、底部凭空多一块空白（用户反馈"开了小白条就多一行"）。
            //
            // ⚠️ 调用方**不要**在 content() 里再写 navigationBarsPadding()：那会和这里叠成双份。
            val isTabletSheet = LocalConfiguration.current.screenWidthDp >= 600
            val applyNavInset = immersiveNavigationBar && !isTabletSheet && bottomPadding > 0.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 可滚动内容：外边距全部交给调用方自己的 contentPadding
                    //（横向 24dp、底部 bottomPadding、顶部 sheetContentTopInset），
                    // 这里再加一层就会把滚动视口挤小、内容又滚不到标题栏底下了。
                    .then(
                        if (scrollableContent) {
                            Modifier
                        } else {
                            Modifier
                                .padding(horizontal = 24.dp)
                                .then(if (applyNavInset) Modifier.navigationBarsPadding() else Modifier)
                                .padding(bottom = bottomPadding)
                        },
                    )
                    .then(modifier),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (contentTopSpacing != 0.dp) {
                    Spacer(modifier = Modifier.height(contentTopSpacing))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * 歌曲详情弹窗里的「可复制文字」（歌名 / 歌手）。
 *
 * 交互约定（按需求）：
 * - **单击或长按**都复制：歌名/歌手常常要发给别人，长按是系统级习惯动作，
 *   但列表里的短文字单击更顺手，所以两种都接、行为一致；
 * - 复制后 Toast 提示（"已复制歌名"），否则用户不知道有没有成功；
 * - 按压缩放用**半透明**反馈，不用水波纹：这个弹窗是玻璃拟态底，
 *   水波纹在玻璃上很脏，而半透只是让文字"按下去暗一点"，克制且明确。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CopyableActionSheetText(
    text: String,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    color: Color,
    maxLines: Int,
    copyLabel: String,
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    fun copy() {
        if (text.isBlank()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            ?: return
        cm.setPrimaryClip(android.content.ClipData.newPlainText(copyLabel, text))
        android.widget.Toast.makeText(
            context,
            // ${copyLabel} 用花括号：直接写 $copyLabel 会把紧跟的假名当成变量名的一部分
            tr(
                "已复制${copyLabel}",
                ja = "${copyLabel}をコピーしました",
                en = "${copyLabel} copied",
                hk = "已複製${copyLabel}"
            ),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            // 按压时半透明；松手恢复
            .alpha(if (pressed) 0.45f else 1f)
            // indication = null：不要水波纹（玻璃底上很脏），靠上面的 alpha 表达按压
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { copy() },
                onLongClick = { copy() },
            ),
    )
}

@Composable
fun MusicActionSheet(
    musicItem: MusicItem,
    isFavorite: Boolean,
    shareButtonState: ShareButtonState,
    shareProgress: Float,
    downloadState: ShareButtonState = ShareButtonState.Idle,
    downloadProgress: Float = 0f,
    isDownloaded: Boolean = false,
    backdrop: LayerBackdrop? = null,
    onDismissRequest: () -> Unit,
    onPlayClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    /** 2026-12-15 新增：收藏行下方「添加到歌单」（与音乐库「添加到」同一套歌单选择能力）。 */
    onAddToPlaylistSheetClick: () -> Unit = {},
    onFavoriteClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    onShareCancelClick: () -> Unit,
    showEditButton: Boolean = false,
    onEditClick: () -> Unit = {},
    // 冷藏：歌曲当前是否处于冷藏中（决定行文案是"冷藏"还是"立刻解冻"）
    isColdStored: Boolean = false,
    // 冷藏剩余毫秒数（未冷藏为 null）。用于行 summary 展示剩余时长
    coldStorageRemainingMs: Long? = null,
    // 永久冷藏（解锁时间哨兵 Long.MAX_VALUE）：行 summary 显示"永久冷藏"而非倒计时
    coldStoragePermanent: Boolean = false,
    // 点击冷藏行：调起全局共享的“冷藏模式”弹窗（NavGraph 层的 ColdStorageDialog）。null = 未接入时隐藏该行
    onColdStorageClick: (() -> Unit)? = null,
    // 立刻解冻（已冷藏时显示该行）
    onUnfreezeClick: (() -> Unit)? = null,
    // 点击专辑图：放大查看封面（null = 不显示该交互，点击无反应）
    onViewCover: (() -> Unit)? = null,
    /**
     * true = 弹窗不用 Dialog 窗口、直接在当前 Composition 渲染。
     *
     * 层级要求「媒体查看器 > 弹窗 > 播放界面」时必须为 true：
     * Dialog 是独立 Android 窗口，永远浮在 Activity 之上，
     * 从弹窗点开专辑图后，查看页会被弹窗盖住。
     */
    renderInComposition: Boolean = false,
    /**
     * 是否可见（页面内渲染模式下由宿主控制）。
     *
     * 用于层级：媒体查看器 > 弹窗 > 播放界面 —— 查看页压栈时把本弹窗置为 false，
     * 返回后恢复 true，弹窗状态不丢（[showSheet] 不被改写）。
     */
    visible: Boolean = true,
    /**
     * 外部关闭请求流（系统返回键等）。
     *
     * 收到 true 时走与点关闭按钮相同的路径：先播退出动画，动画结束后才执行
     * [onDismissRequest]。外部若直接清空宿主状态，弹窗会被瞬间移除、没有返回动画。
     */
    externalCloseRequest: kotlinx.coroutines.flow.MutableStateFlow<Boolean>? = null,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current.density

    // 使用本地状态跟踪收藏状态，确保点击后立即更新 UI
    var localIsFavorite by remember(isFavorite) { mutableStateOf(isFavorite) }
    var isProcessingFavorite by remember { mutableStateOf(false) }

    var showSheet by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismissRequest) }
    // 外部关闭请求（系统返回键等）：必须走与点关闭按钮**完全相同**的路径 ——
    // 先置 showSheet = false 让弹窗播完退出动画，动画结束后才执行 pendingAction。
    // 若外部直接清空宿主状态，弹窗会被瞬间移除、没有返回动画。
    if (externalCloseRequest != null) {
        LaunchedEffect(externalCloseRequest) {
            externalCloseRequest.collect {
                if (it && showSheet) {
                    pendingAction = onDismissRequest
                    showSheet = false
                }
                // 复位：StateFlow 会保留最后一个值，不复位的话下次订阅会立刻收到 true、
                // 导致重新打开的弹窗被瞬间关掉。
                if (it) externalCloseRequest.value = false
            }
        }
    }


    // 等退出动画（400ms）播完后再执行外层动作，与原 WindowBottomSheet.onDismissFinished 语义一致
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            pendingAction()
        }
    }

    val buttonHeight = 56.dp
    val buttonTopPadding = 16.dp
    val buttonBottomPadding = 24.dp
    // 小白条（手势导航栏）避让**只在小屏贴底弹窗里需要**：
    // 大屏走的是居中悬浮矩形（MgaideBlurBottomSheet → BlurBottomSheetTablet），
    // 它不贴底、离屏幕底部还有一段距离，再叠这层 padding 就变成弹窗内底部
    // 凭空多一大块空白（用户反馈"开了小白条导航栏就顶部多一行"——
    // 实际是底部多出的内边距把内容顶上去、视觉上像多了一行）。
    val isTabletSheet = LocalConfiguration.current.screenWidthDp >= 600
    // 底部留白统一走共享常量 sheetContentBottomInset（手机 = 状态栏 + 60dp，平板 = 16dp），
    // 原来这里按导航栏高度算的那份局部变量已无用，删掉避免留死代码。
    // 平板判定要和共享层（MgaideBlurBottomSheet）同一口径 smallestScreenWidthDp：
    // 用 screenWidthDp 的话手机横屏会被误判成平板，底距从「状态栏 + 60dp」掉到 16dp。
    val isTabletForInset = LocalConfiguration.current.smallestScreenWidthDp >= 600


    fun formatRemaining(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val hourUnit = tr("小时", ja = "時間", en = "h", hk = "小時")
        val minUnit = tr("分", ja = "分", en = "m", hk = "分")
        val secUnit = tr("秒", ja = "秒", en = "s", hk = "秒")
        return if (h > 0) "$h$hourUnit$m$minUnit" else if (m > 0) "$m$minUnit$s$secUnit" else "$s$secUnit"
    }

    MgaideBlurBottomSheet(
        // visible=false 时整体隐藏（查看页压栈期间），但不改写 showSheet ——
        // 返回后弹窗原样恢复，内部状态（冷藏/收藏/下载进度）全部保留。
        show = showSheet && visible,
        title = tr("歌曲详情", ja = "曲の詳細", en = "Song details", hk = "歌曲詳情"),
        // 2026-11-24 用户要求「歌曲详情弹窗改成固定高度吧，直接显示好全部内容不需要滚动了」，
        // 随后反馈「你这显示得也不全吧」：把内容上限放到接近整屏，尽量一屏显示全部；
        // 行内边距已收到 8dp（见下方 BasicComponent），8 行 + 摘要卡在常规机型上放得下。
        contentMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.92f,
        // 层级：媒体查看器 > 弹窗 > 播放界面。NexioUI 的连底弹窗直接画在 Composition 里
        // （不开独立 Dialog 窗口），所以查看页不会被它盖住。
        onDismissRequest = {
            pendingAction = onDismissRequest
            showSheet = false
        },
        startAction = {
            // 2026-11-24 用户反馈「我开歌曲详情就没改」：这个弹窗的标题栏按钮还是旧的
            // 裸 IconButton（图标直接贴上去），没换成 NexioUI 的玻璃圆钮。这里与其它弹窗统一。
            SheetGlassIconButton(
                onClick = {
                    pendingAction = onDismissRequest
                    showSheet = false
                },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        // 右上角分享按钮已删除：列表内"分享音频"行承担同一功能（含进行中取消）
    ) {
        // ── Melox TrackActionsOverlay 同款三段式：
        //    ① 歌曲摘要卡（Card 内 56dp 封面 + 标题/歌手）
        //    ② 操作卡组（Card 内每行一个 BasicComponent，图标 22dp 弱化色、全部 Miuix 图标）
        //    底色：sheet 容器传透明（露出模糊玻璃），与 Melox bottomSheetMaterialColor()
        //    在玻璃态返回 Transparent 的做法一致；卡片底 secondaryContainer 与玻璃形成层次。──
        val actionIconTint = MiuixTheme.colorScheme.onSurfaceVariantActions
        // 卡片底色与应用其它卡片（迷你播放器/下载页/详情卡）同款：surfaceContainer
        //（毛怪主题下为白色）。此前照搬 Melox 的 secondaryContainer，在该主题下呈灰色。
        val sheetCardColor = MiuixTheme.colorScheme.surfaceContainer

        // 2026-11-24 用户要求「歌曲详情弹窗改成固定高度吧，直接显示好全部内容不需要滚动了」：
        // 内容整块铺开、不滚动 —— NexioUI 的手机版 BlurBottomSheet 没有高度参数，
        // 弹窗高度就是内容高度，去掉 verticalScroll 后自然把全部行一次显示完
        //（内容最多 9 行 + 摘要卡，竖屏一屏放得下）。
        // 之前的 overScrollVertical / verticalScroll 一并去掉：没有滚动就没有越界回弹。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 左右边距对齐 Melox：它的 TrackActionsOverlay 不给内容加左右 padding，
                // 由 Miuix `OverlayBottomSheet` 的 insideMargin 统一给（水平 16dp）。
                .padding(horizontal = 16.dp)
                // 2026-11-24 用户反馈「这底距都看不到」：原来只有 12dp + 导航栏，
                // 但 NexioUI 把整张弹窗向下偏移了「状态栏高度 + 5dp」，这点底距正好
                // 落进偏移里、被推出屏幕。改用参考项目的口径（SheetBottomInset.kt）：
                // 手机 = 状态栏高度 + 60dp，平板 = 16dp。
                .sheetContentBottomInset(isTablet = isTabletForInset)
        ) {
            // 标题栏让位（NexioUI 标题栏是浮在内容之上的覆盖层，不参与内容布局）
            Spacer(modifier = Modifier.height(sheetTitleBarInset))
            // 2026-11-24 用户反馈「顶距太小。我开局域网同步的顶距就挺对的，
            // 但是歌曲详情弹窗的有点小了」：
            // 局域网同步的首项是「已连接」小标题（自带 top 2dp / bottom 6dp），
            // 小标题本身又矮，标题栏到第一张卡片之间就多出一段呼吸；
            // 歌曲详情原来 58dp 之后直接怼上整块摘要卡，视觉上就贴死了。
            // 这里在摘要卡前补 8dp，让卡片顶边与标题栏拉开（参考项目
            // CourseDetailSheet.kt:218 也是靠 verticalArrangement = spacedBy(16.dp)
            // 给首张卡片留出同样的呼吸）。
            Spacer(modifier = Modifier.height(8.dp))
            // ① 歌曲摘要卡
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.defaultColors(color = sheetCardColor),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 右侧固定 40dp 内边距（需求）：文字与屏幕右缘留出稳定间距
                        .padding(start = 12.dp, top = 12.dp, end = 40.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 专辑图：可点击放大（onViewCover 非空时才有按压反馈）
                    val coverInteraction = remember { MutableInteractionSource() }
                    AsyncImage(
                        model = musicItem.cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            // 上报窗口坐标：媒体查看器入场飞行的起点
                            .viewerThumbRect(musicItem.cover, cornerRadius = 8.dp)
                            .then(
                                if (onViewCover != null) {
                                    Modifier.clickable(
                                        interactionSource = coverInteraction,
                                        indication = null,
                                    ) { onViewCover() }
                                } else {
                                    Modifier
                                }
                            ),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        // 标题：在略小的基础上再放大半档（需求：歌名略微加大），允许换行，
                        // 单击或长按复制歌名。
                        CopyableActionSheetText(
                            text = musicItem.title ?: "Unknown",
                            fontSize = MiuixTheme.textStyles.headline1.fontSize * 0.95f,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 2,
                            copyLabel = tr("歌名", ja = "曲名", en = "Title", hk = "歌名"),
                        )
                        // 歌手：同样略小，单击/长按复制歌手名
                        CopyableActionSheetText(
                            text = musicItem.artist ?: "Unknown Artist",
                            fontSize = MiuixTheme.textStyles.footnote1.fontSize * 0.95f,
                            fontWeight = FontWeight.Normal,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            copyLabel = tr("歌手", ja = "アーティスト", en = "Artist", hk = "歌手"),
                        )
                    }
                }
            }

            // ② 操作卡组（图标全用 Miuix 扩展图标，与 Melox 同源）
            // 收藏行图标的缩放回弹：与播放界面 BounceIconButton 同一套弹簧参数，
            // 点击（状态翻转）时从缩小弹回原位，"像播放/暂停切换一样"的反馈。
            val favoriteIconScale = remember { androidx.compose.animation.core.Animatable(1f) }
            var favoriteScaleArmed by remember { mutableStateOf(false) }
            LaunchedEffect(localIsFavorite) {
                if (!favoriteScaleArmed) {
                    // 首次进入组合：只武装，不播动画
                    favoriteScaleArmed = true
                    return@LaunchedEffect
                }
                // 点击翻转：0.62 → 1 的弹簧回弹（带轻微 overshoot，观感与 BounceIconButton
                // 松手回弹一致 —— 同 stiffness/dampingRatio）
                favoriteIconScale.snapTo(0.62f)
                favoriteIconScale.animateTo(
                    1f,
                    spring(stiffness = 600f, dampingRatio = 0.6f),
                )
            }

            data class RowAction(
                val iconVector: ImageVector? = null,
                val iconRes: Int? = null,
                val iconTint: Color,
                val label: String,
                val summary: String? = null,
                val enabled: Boolean = true,
                val iconScale: () -> Float = { 1f },
                val endSlot: (@Composable () -> Unit)? = null,
                val onClick: () -> Unit,
            )

            val favoriteRow = RowAction(
                iconVector = if (localIsFavorite) MgaideIcons.FavoritesFill else MgaideIcons.Favorites,
                iconTint = if (localIsFavorite) Color.Red else actionIconTint,
                // 文案固定「收藏」，不随状态变成「取消收藏」：
                // 图标（实心/空心）与红色已经表达了当前状态，再改字反而让这一行
                // 在点击时字宽跳动、视觉上像是两个不同的操作。
                label = tr("收藏", ja = "お気に入り", en = "Favorite", hk = "收藏"),
                // ⚠️ 收藏行不走禁用态：isProcessingFavorite 期间 BasicComponent 的禁用态
                // 会把文字变灰 300ms（用户口径：点击收藏文字不要变色）；
                // 防连点由 onClick 内部的 isProcessingFavorite 守卫负责
                enabled = true,
                iconScale = { favoriteIconScale.value },
                onClick = {
                    if (!isProcessingFavorite) {
                        isProcessingFavorite = true
                        localIsFavorite = !localIsFavorite
                        onFavoriteClick()
                        scope.launch {
                            delay(300)
                            isProcessingFavorite = false
                        }
                    }
                },
            )

            val downloadRow = RowAction(
                iconVector = MgaideIcons.Download,
                iconTint = if (isDownloaded) actionIconTint.copy(alpha = 0.5f) else actionIconTint,
                label = when {
                    isDownloaded -> tr("已下载", ja = "ダウンロード済み", en = "Downloaded", hk = "已下載")
                    downloadState == ShareButtonState.Downloading -> tr("下载中...", ja = "ダウンロード中...", en = "Downloading...", hk = "下載緊...")
                    downloadState == ShareButtonState.Success -> tr("下载完成", ja = "ダウンロード完了", en = "Downloaded", hk = "下載完成")
                    else -> tr("下载", ja = "ダウンロード", en = "Download", hk = "下載")
                },
                // ⚠️ 下载中不走禁用态（2026-10-24 用户口径：颜色不要变，黑就黑）——
                // BasicComponent 禁用态会把文字变灰；防重复下载由 onDownloadClick 内部守卫负责
                enabled = true,
                endSlot = if (downloadState == ShareButtonState.Downloading || downloadState == ShareButtonState.Success) {
                    {
                        CircularProgressIndicator(
                            progress = { if (downloadState == ShareButtonState.Success) 1f else downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.size(22.dp),
                            color = MiuixTheme.colorScheme.onSurface,
                            strokeWidth = 3.dp,
                            trackColor = Color.Transparent,
                        )
                    }
                } else null,
                onClick = onDownloadClick,
            )

            val shareRow = RowAction(
                iconVector = if (shareButtonState == ShareButtonState.Downloading) MgaideIcons.Close else MgaideIcons.Share,
                iconTint = actionIconTint,
                label = when (shareButtonState) {
                    ShareButtonState.Downloading -> tr("分享中...（点按取消）", ja = "共有中...（タップで中止）", en = "Sharing... (tap to cancel)", hk = "分享緊...（點按取消）")
                    else -> tr("分享音频", ja = "音声を共有", en = "Share audio", hk = "分享音頻")
                },
                endSlot = if (shareButtonState == ShareButtonState.Downloading) {
                    {
                        CircularProgressIndicator(
                            progress = { if (shareProgress < 0f) 0f else shareProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.size(22.dp),
                            color = MiuixTheme.colorScheme.onSurface,
                            strokeWidth = 3.dp,
                            trackColor = Color.Transparent,
                        )
                    }
                } else null,
                onClick = {
                    if (shareButtonState == ShareButtonState.Downloading) onShareCancelClick()
                    else onShareClick()
                },
            )

            val bvId = musicItem.bvId
            val bvLink = musicItem.bvLink
            val bilibiliVisible = !bvId.isNullOrBlank() || !bvLink.isNullOrBlank()
            val bilibiliRow = RowAction(
                iconRes = AppIcons.ResId_Bilibili,
                iconTint = if (bilibiliVisible) Color(0xFF00A1D6) else actionIconTint.copy(alpha = 0.5f),
                label = tr("在哔哩哔哩打开", ja = "bilibili で開く", en = "Open in bilibili", hk = "喺嗶哩嗶哩開啟"),
                enabled = bilibiliVisible,
                onClick = {
                    val deepLink = buildBilibiliVideoDeepLink(bvId, bvLink)
                    if (deepLink != null) tryOpenUri(context, deepLink)
                },
            )

            // 网易云（2026-12-09 用户「歌曲详情页新增网易云跳转，我们的json里有链接的」）。
            //
            // 链接来源就是曲库 JSON 里的 `wyyLink`（与听歌记录上报同一份数据，见
            // NetEaseReporter）——不再按标题歌手去搜，那样经常搜到翻唱。
            //
            // 跳转顺序：先试网易云 App 的 scheme（`orpheus://song/<id>`，装了就直接进歌），
            // 失败再退回 https 网页。短链（163cn.tv）同步解析不出 id，直接走网页。
            val wyyLink = musicItem.wyyLink?.trim().orEmpty()
            val neteaseSongId = com.sennagiapp.mgaide.data.netease.NeteaseClient.songIdFromLink(wyyLink)
            val neteaseVisible = wyyLink.isNotBlank()
            val neteaseRow = RowAction(
                iconRes = AppIcons.ResId_Netease,
                iconTint = if (neteaseVisible) Color(0xFFC20C0C) else actionIconTint.copy(alpha = 0.5f),
                label = tr("在网易云音乐打开", ja = "NetEase Cloud Music で開く", en = "Open in NetEase Music", hk = "喺網易雲音樂開啟"),
                enabled = neteaseVisible,
                onClick = {
                    if (neteaseSongId > 0L) {
                        // 先 App scheme，失败退回网页（两者都失败则什么也不做）
                        if (!tryOpenUri(context, "orpheus://song/$neteaseSongId")) {
                            tryOpenUri(context, wyyLink)
                        }
                    } else {
                        tryOpenUri(context, wyyLink)
                    }
                },
            )

            val playRow = RowAction(
                iconVector = MgaideIcons.Play,
                iconTint = actionIconTint,
                label = tr("播放", ja = "再生", en = "Play", hk = "播放"),
                onClick = {
                    pendingAction = onPlayClick
                    showSheet = false
                },
            )

            val addToNextRow = RowAction(
                iconVector = MgaideIcons.Add,
                iconTint = actionIconTint,
                label = tr("加入下一首", ja = "次に再生に追加", en = "Play next", hk = "加入下一首"),
                onClick = {
                    pendingAction = onAddToPlaylistClick
                    showSheet = false
                },
            )

            // 「置顶 / 取消置顶」行已于 2026-12-13 随收藏置顶功能一并移除
            // （用户「去掉我的收藏里的置顶功能，如果涉及云端或者其它情况，记得一并调整」）。

            // 2026-12-15 用户「歌曲详情弹窗里的收藏下面加一个添加到歌单的选项」：
            // 紧跟收藏行（冷藏在它下面），与音乐库编辑底栏的「添加到」走同一个歌单选择弹窗。
            val addToPlaylistRow = RowAction(
                iconVector = MgaideIcons.Add,
                iconTint = actionIconTint,
                label = tr("添加到歌单", ja = "プレイリストに追加", en = "Add to playlist", hk = "加入歌單"),
                onClick = {
                    // 先收起本弹窗（400ms 退出动画后执行 pendingAction），再由宿主弹出歌单选择弹窗；
                    // 这里不执行 onDismissRequest，避免宿主把目标曲目清空
                    pendingAction = onAddToPlaylistSheetClick
                    showSheet = false
                },
            )

            val editRow = RowAction(
                iconVector = MgaideIcons.Edit,
                iconTint = actionIconTint,
                label = tr("编辑", ja = "編集", en = "Edit", hk = "編輯"),
                onClick = {
                    pendingAction = onEditClick
                    showSheet = false
                },
            )

            // 冷藏行：与播放界面长按收藏同一弹窗（ColdStorageDialog）。
            // 已冷藏 → 显示剩余时长并提供“立刻解冻”；未冷藏 → 点击调起冷藏弹窗。
            val coldStorageRow = if (onColdStorageClick != null) {
                if (isColdStored) {
                    RowAction(
                        iconVector = MgaideIcons.Show,
                        iconTint = Color(0xFF64B5F6),
                        label = tr("立刻解冻", ja = "今すぐ解凍", en = "Unfreeze now", hk = "即刻解凍"),
                        summary = if (coldStoragePermanent) {
                            tr("永久冷藏", ja = "永久に保管", en = "Cold storage forever", hk = "永久冷藏")
                        } else {
                            coldStorageRemainingMs?.let { tr("冷藏剩余 ${formatRemaining(it)}", ja = "残り ${formatRemaining(it)}", en = "${formatRemaining(it)} left", hk = "冷藏剩餘 ${formatRemaining(it)}") }
                        },
                        onClick = {
                            onUnfreezeClick?.invoke()
                            pendingAction = onDismissRequest
                            showSheet = false
                        },
                    )
                } else {
                    RowAction(
                        iconVector = MgaideIcons.Hide,
                        iconTint = actionIconTint,
                        label = tr("冷藏", ja = "保管", en = "Cold storage", hk = "冷藏"),
                        onClick = {
                            // 直接调起播放界面同款"冷藏模式"弹窗（全局共享实例，NavGraph 层）
                            onColdStorageClick?.invoke()
                        },
                    )
                }
            } else null

            val rows = buildList {
                add(playRow)
                add(addToNextRow)
                add(downloadRow)
                add(favoriteRow)
                // 2026-12-15：添加到歌单紧跟收藏（用户口径「收藏下面」），冷藏在它后面
                add(addToPlaylistRow)
                // 冷藏入口紧跟收藏（用户口径 2026-10-24：长按收藏的旧入口已移除，改在这里）
                coldStorageRow?.let { add(it) }
                if (showEditButton) add(editRow)
                add(shareRow)
                add(bilibiliRow)
                // 2026-12-09：网易云跳转紧跟 B 站跳转（两个都是"去平台看原曲"的同类操作）
                add(neteaseRow)
            }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(color = sheetCardColor),
                ) {
                    // 大屏（>=600dp，悬浮弹窗）：一行两个功能，尾行不足补位；
                    // 小屏维持单列（行宽有限，单列可读性更好）
                    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
                    val columns = if (isWideScreen) 2 else 1
                    // 单列时用 BasicComponent 整宽行（与 Melox 列表一致）；
                    // 双列时每个功能仍是一个 BasicComponent（自身带按压反馈/最小高度），左右各占一半
                    rows.chunked(columns).forEach { rowActions ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            rowActions.forEach { action ->
                                BasicComponent(
                                    modifier = Modifier.weight(1f),
                                    title = action.label,
                                    summary = action.summary,
                                    // 2026-11-24 用户反馈「你这显示得也不全吧」：
                                    // 这个弹窗改成不滚动后，8 行 + 摘要卡 + 顶距会超过一屏。
                                    // NexioUI 行默认 InsideMargin 四边 16dp + 最小高 56dp，
                                    // 单行约 72dp；这里把垂直内边距收到 8dp，
                                    // 单行约 56dp，8 行省下约 128dp，一屏放得下。
                                    insideMargin = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                    ),
                                    startAction = {
                                        when {
                                            action.iconVector != null -> Icon(
                                                imageVector = action.iconVector,
                                                contentDescription = null,
                                                tint = action.iconTint,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer {
                                                        val s = action.iconScale()
                                                        scaleX = s
                                                        scaleY = s
                                                    },
                                            )
                                            action.iconRes != null -> Icon(
                                                painter = painterResource(action.iconRes),
                                                contentDescription = null,
                                                tint = action.iconTint,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer {
                                                        val s = action.iconScale()
                                                        scaleX = s
                                                        scaleY = s
                                                    },
                                            )
                                        }
                                    },
                                    endActions = {
                                        action.endSlot?.invoke()
                                    },
                                    enabled = action.enabled,
                                    onClick = {
                                        if (action.enabled) action.onClick()
                                    },
                                )
                            }
                            // 尾行不足两列时补位，保持左右列宽一致
                            repeat(columns - rowActions.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun TopFadeOverlay(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 52.dp,
    strength: Float = 1f
) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = strength.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "topFadeAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { this.alpha = alpha }
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MaterialTheme.colorScheme.background,
                        0.3f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                        1f to MaterialTheme.colorScheme.background.copy(alpha = 0f)
                    )
                )
            )
    )
}

@Composable
private fun rememberAlbumArtTiltState(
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
    
    // Touch state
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

                val pitch = orientation[1]
                val roll = orientation[2]
                rawPitch = pitch
                rawRoll = roll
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
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "albumArtTiltX"
    )
    val animatedY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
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
                // Sensitivity
                touchPitch = (touchPitch - dragAmount.y * 0.2f).coerceIn(-maxDeg, maxDeg)
                touchRoll = (touchRoll + dragAmount.x * 0.2f).coerceIn(-maxDeg, maxDeg)
            }
        )
    }

    return Triple(animatedX, animatedY, touchModifier)
}

@Composable
fun ActionItem(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.surfaceContainer, CircleShape)
                .pressable(
                    interactionSource = interactionSource,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .size(48.dp)
                    .padding(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * 圆角矩形按钮环绕进度条：沿按钮边框绘制进度，用于下载/保存按钮。
 */
@Composable
fun RoundedRectProgressIndicator(
    progress: Float,
    color: Color,
    strokeWidth: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { strokeWidth.toPx() }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }

    val indeterminate = progress < 0f
    val clampedProgress = progress.coerceIn(0f, 1f)

    val transition = rememberInfiniteTransition()
    val animatedPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween<Float>(
                durationMillis = 900,
                easing = LinearEasing
            )
        ),
    )

    val phase = if (indeterminate) animatedPhase else 0f

    Canvas(modifier = modifier) {
        val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val inset = strokeWidthPx / 2f
        val width = size.width
        val height = size.height
        val r = (cornerRadiusPx - inset).coerceAtLeast(0f)

        // Construct path starting from top center and going clockwise
        val path = Path().apply {
            // Start at top center
            moveTo(width / 2f, inset)

            // Top right line
            lineTo(width - r - inset, inset)
            // Top right corner
            arcTo(
                rect = Rect(
                    left = width - 2 * r - inset,
                    top = inset,
                    right = width - inset,
                    bottom = 2 * r + inset
                ),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )

            // Right line
            lineTo(width - inset, height - r - inset)
            // Bottom right corner
            arcTo(
                rect = Rect(
                    left = width - 2 * r - inset,
                    top = height - 2 * r - inset,
                    right = width - inset,
                    bottom = height - inset
                ),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )

            // Bottom line
            lineTo(r + inset, height - inset)
            // Bottom left corner
            arcTo(
                rect = Rect(
                    left = inset,
                    top = height - 2 * r - inset,
                    right = 2 * r + inset,
                    bottom = height - inset
                ),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )

            // Left line
            lineTo(inset, r + inset)
            // Top left corner
            arcTo(
                rect = Rect(
                    left = inset,
                    top = inset,
                    right = 2 * r + inset,
                    bottom = 2 * r + inset
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )

            // Top left line back to center
            lineTo(width / 2f, inset)
        }

        val pathMeasure = PathMeasure().apply { setPath(path, true) }
        val length = pathMeasure.length
        if (length <= 0f) return@Canvas

        fun drawSegment(start: Float, end: Float) {
            val segment = Path()
            val s = start.coerceIn(0f, length)
            val e = end.coerceIn(0f, length)
            if (e > s) {
                pathMeasure.getSegment(s, e, segment, true)
                drawPath(segment, color = color, style = stroke)
            }
        }

        if (indeterminate) {
            val segmentLen = length * 0.28f
            val start = phase * length
            val end = start + segmentLen
            if (end <= length) {
                drawSegment(start, end)
            } else {
                drawSegment(start, length)
                drawSegment(0f, end - length)
            }
        } else {
            drawSegment(0f, length * clampedProgress)
        }
    }
}
