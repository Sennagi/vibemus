package com.sennagiapp.mgaide.ui.home

/**
 * 播放列表弹窗 —— **一比一移植自 Melox-ssh 的 QueueSheet**
 *（D:/All_Project/Androidapp_Project/参考项目/MIUIX/Melox-ssh
 *  app/src/main/java/com/melox/player/ui/screen/playback/QueueSheet.kt，2026-10-28 用户要求
 *  "除了弹窗容器用我们自己的，其它的（列表样式、可长按拖动调整顺序、列表逻辑等等）都换过去"）。
 *
 * 与 Melox 原版的差异仅两处（数据模型/依赖所致，逻辑零改动）：
 *  - 数据源 PlaybackQueueItem → MGAide 的 [com.sennagiapp.mgaide.data.model.MusicItem]，
 *    queueSlotKey 用 stableKey/url/down 拼（Melox 用 mediaId/contentUri/sourceOrder）；
 *  - `folmeSpring(0.9, 0.38)`（Melox fork 的 miuix-ui 才有）→ 等价的
 *    `spring(dampingRatio = 0.9f, stiffness = 273f)`（response 0.38s ≈ stiffness 273）。
 * 弹窗容器按用户口径换成 MGAide 自己的 [MgaideBlurBottomSheet]；
 * 封面用 MGAide 的本地优先加载（rememberLocalFirstCover）。
 */
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import com.haooz.nexioui.blurbottomsheet.LocalSheetContentBackdrop
import com.haooz.nexioui.blurbottomsheet.LocalSheetTopBarMaterial
import com.haooz.nexioui.iconbutton.IconButton
import com.haooz.nexioui.overscroll.overScrollVertical
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetContentCap
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

private val QueueArtworkSize = 44.dp
private val QueueArtworkCornerRadius = 6.dp
private val QueueRowHeight = QueueArtworkSize + 24.dp
private val QueuePositionRowHeight = 16.dp
private val QueueTitlePositionSpacing = 6.dp

@Composable
private fun QueueSheetPosition(position: String) {
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Text(
                text = position,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(QueuePositionRowHeight),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                lineHeight = QueuePositionRowHeight.value.sp,
            )
        },
    ) { measurables, constraints ->
        val positionText = measurables.single().measure(Constraints(maxWidth = constraints.maxWidth))
        layout(constraints.maxWidth, QueueTitlePositionSpacing.roundToPx()) {
            positionText.placeRelative(0, -positionText.height)
        }
    }
}

private fun MusicItem.queueSlotKey(): String = buildString {
    append(stableKey().length)
    append(':')
    append(stableKey())
    append((url ?: "").length)
    append(':')
    append(url ?: "")
    append(':')
    append((down ?: "").length)
    append(down ?: "")
}

internal fun <T> moveQueueListItem(
    items: List<T>,
    fromIndex: Int,
    toIndex: Int,
): List<T> {
    if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
        return items
    }
    return items.toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}

internal fun queueMoveTargetAfterCurrent(
    itemIndex: Int,
    currentIndex: Int,
    itemCount: Int,
): Int? {
    if (
        itemIndex == currentIndex ||
        itemIndex !in 0 until itemCount ||
        currentIndex !in 0 until itemCount
    ) {
        return null
    }
    return if (itemIndex < currentIndex) currentIndex else currentIndex + 1
}

internal fun queueShowsPlayNextAction(
    itemIndex: Int,
    currentIndex: Int,
    itemCount: Int,
): Boolean =
    itemIndex in 0 until itemCount &&
        currentIndex in 0 until itemCount &&
        itemIndex != currentIndex &&
        itemIndex != currentIndex + 1

internal fun queueOffscreenExitTranslation(
    itemIndex: Int,
    currentIndex: Int,
    itemOffsetPx: Int,
    itemSizePx: Int,
    viewportStartPx: Int,
    viewportEndPx: Int,
): Float = if (itemIndex > currentIndex) {
    (viewportStartPx - itemOffsetPx - itemSizePx).toFloat()
} else {
    (viewportEndPx - itemOffsetPx).toFloat()
}

internal fun queueOffscreenExitAlpha(
    itemIndex: Int,
    currentIndex: Int,
    itemOffsetPx: Int,
    itemSizePx: Int,
    translationY: Float,
    viewportStartPx: Int,
    viewportEndPx: Int,
): Float {
    if (itemSizePx <= 0) return 0f
    val translatedTop = itemOffsetPx + translationY
    return if (itemIndex > currentIndex) {
        ((translatedTop + itemSizePx - viewportStartPx) / itemSizePx).coerceIn(0f, 1f)
    } else {
        ((viewportEndPx - translatedTop) / itemSizePx).coerceIn(0f, 1f)
    }
}

internal fun queuePlayNextPeerTranslation(
    itemIndex: Int,
    movingIndex: Int,
    currentIndex: Int,
    rowHeightPx: Float,
    progress: Float,
): Float = when {
    movingIndex > currentIndex && itemIndex in (currentIndex + 1) until movingIndex ->
        rowHeightPx * progress
    movingIndex < currentIndex && itemIndex in (movingIndex + 1)..currentIndex ->
        -rowHeightPx * progress
    else -> 0f
}

@Composable
internal fun PlayerQueueSheet(
    show: Boolean,
    playlist: List<MusicItem>,
    currentSong: MusicItem?,
    onDismiss: () -> Unit,
    onJumpTo: (MusicItem) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val queueListState = rememberLazyListState()
    // 2026-12-11 用户「播放列表一点开就滑到中间，那层不是 miuix 圆形背景」：
    // 队列一打开就程序化 scrollToItem 到当前歌（可能第 5 首），内容已离开顶部，
    // 但程序化滚动不产生手势进度 → 圆钮读不到 → 圆底停在收起态，露出一块非圆残影。
    // 这里按真实列表位置给出三态：在顶 → true（收起）；已滚离 → false（强制展开成完整正圆）；
    // 正在滑动 / 首帧未测量 → null（交回共享层手势进度）。
    val queueAtTopState: Boolean? by remember(queueListState) {
        derivedStateOf {
            when {
                queueListState.firstVisibleItemIndex > 0 -> false
                queueListState.firstVisibleItemScrollOffset > 0 -> false
                queueListState.isScrollInProgress -> null
                queueListState.layoutInfo.visibleItemsInfo.isEmpty() -> null
                else -> true
            }
        }
    }
    var draftQueue by remember { mutableStateOf(playlist) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var playNextExitKey by remember { mutableStateOf<String?>(null) }
    var playNextExitTranslationY by remember { mutableStateOf(0f) }
    var playNextExitItemOffsetPx by remember { mutableIntStateOf(0) }
    var playNextExitItemSizePx by remember { mutableIntStateOf(0) }
    var playNextExitViewportStartPx by remember { mutableIntStateOf(0) }
    var playNextExitViewportEndPx by remember { mutableIntStateOf(0) }
    val playNextExitProgress = remember { Animatable(0f) }
    val queueCoroutineScope = rememberCoroutineScope()
    val currentOnMove by rememberUpdatedState(onMove)
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val queueReorderState = rememberReorderableLazyListState(queueListState) { from, to ->
        val fromIndex = draftQueue.indexOfFirst { item -> item.queueSlotKey() == from.key }
        val toIndex = draftQueue.indexOfFirst { item -> item.queueSlotKey() == to.key }
        if (fromIndex in draftQueue.indices && toIndex in draftQueue.indices) {
            draftQueue = moveQueueListItem(draftQueue, fromIndex, toIndex)
        }
    }

    fun finishDraggedItem(activeKey: String) {
        if (draggedKey != activeKey) return
        val fromIndex = dragStartIndex
        val toIndex = draftQueue.indexOfFirst { it.queueSlotKey() == activeKey }
        if (fromIndex in draftQueue.indices && toIndex in draftQueue.indices && fromIndex != toIndex) {
            currentOnMove(fromIndex, toIndex)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
        }
        draggedKey = null
        dragStartIndex = -1
    }

    LaunchedEffect(show) {
        if (!show) {
            draftQueue = playlist
            playNextExitKey = null
            playNextExitProgress.snapTo(0f)
            draggedKey = null
            dragStartIndex = -1
        } else {
            draftQueue = playlist
            withFrameNanos { }
            val currentKey = currentSong?.queueSlotKey()
            val currentIndex = playlist.indexOfFirst { it.queueSlotKey() == currentKey }
            if (currentIndex in playlist.indices) {
                queueListState.scrollToItem(currentIndex)
            }
        }
    }
    LaunchedEffect(show, playlist) {
        if (show && !queueReorderState.isAnyItemDragging && playNextExitKey == null) {
            draftQueue = playlist
        }
    }
    // 2026-12-05 用户「最下面的底距要加一下，最后一首歌只显示了 2/3 出来」：
    // 原口径（导航栏 + 12dp）漏了 NexioUI「状态栏 + 5dp」整卡下移探出屏幕的裁切 ——
    // 末项正好沉进那段偏移里被裁掉。补上裁切补偿（平板无裁切自动归零）。
    val queueListBottomPadding = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding() + 12.dp + nexioSheetBottomCropCompensationDp()
    val currentKey = currentSong?.queueSlotKey()
    val displayedCurrentIndex = draftQueue.indexOfFirst { item ->
        item.queueSlotKey() == currentKey
    }
    val queuePosition =
        "${(displayedCurrentIndex + 1).coerceAtLeast(0)} / ${draftQueue.size}"

    fun moveAfterCurrent(index: Int, slotKey: String) {
        if (playNextExitKey != null) return
        val targetIndex = queueMoveTargetAfterCurrent(
            itemIndex = index,
            currentIndex = displayedCurrentIndex,
            itemCount = draftQueue.size,
        ) ?: return
        val layoutInfo = queueListState.layoutInfo
        val currentVisible = layoutInfo.visibleItemsInfo.any { itemInfo ->
            itemInfo.key == currentKey
        }
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { visibleItem ->
            visibleItem.key == slotKey
        }

        if (currentVisible || itemInfo == null) {
            draftQueue = moveQueueListItem(draftQueue, index, targetIndex)
            currentOnMove(index, targetIndex)
            return
        }

        val exitTranslationY = queueOffscreenExitTranslation(
            itemIndex = index,
            currentIndex = displayedCurrentIndex,
            itemOffsetPx = itemInfo.offset,
            itemSizePx = itemInfo.size,
            viewportStartPx = layoutInfo.viewportStartOffset,
            viewportEndPx = layoutInfo.viewportEndOffset,
        )
        queueCoroutineScope.launch {
            playNextExitKey = slotKey
            playNextExitTranslationY = exitTranslationY
            playNextExitItemOffsetPx = itemInfo.offset
            playNextExitItemSizePx = itemInfo.size
            playNextExitViewportStartPx = layoutInfo.viewportStartOffset
            playNextExitViewportEndPx = layoutInfo.viewportEndOffset
            playNextExitProgress.snapTo(0f)
            playNextExitProgress.animateTo(
                targetValue = 1f,
                // Melox 原版是 folmeSpring(damping = 0.9f, response = 0.38f)，
                // MGAide 的 miuix 0.9.3 没有 folmeSpring，用等价 spring 表达
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 273f),
            )
            draftQueue = moveQueueListItem(draftQueue, index, targetIndex)
            currentOnMove(index, targetIndex)
            playNextExitProgress.snapTo(0f)
            withFrameNanos { }
            playNextExitKey = null
        }
    }

    // 容器 = MGAide 自己的 MgaideBlurBottomSheet（用户口径），退出动画等旧的 400ms 语义
    var showSheet by remember { mutableStateOf(true) }
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            onDismiss()
        }
    }

    MgaideBlurBottomSheet(
        show = showSheet,
        title = tr("播放列表", ja = "再生リスト", en = "Queue", hk = "播放列表"),
        backdrop = null,
        // 列表自带 LazyColumn：内容铺满弹窗高度，顶部 82dp 由列表自己的
        // contentPadding 首项让位，滚动时列表项才会钻进标题栏底下被渐隐
        //（2026-11-23 用户反馈「没变化，还是一个硬裁切，不是课程表那种沉浸式的」）。
        onDismissRequest = { showSheet = false },
        startAction = {
            // 2026-11-23 用户反馈「是沉浸了，但是效果不对，图2是课程表的」：
            // 参考项目的标题栏按钮是**玻璃圆钮**（44dp 圆底 + 细描边 + 轻投影），
            // 我们之前是裸 IconButton，图标直接贴在半透明渐变上，看着很单薄。
            SheetGlassIconButton(
                onClick = { showSheet = false },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                atContentTop = queueAtTopState,
            )
        },
        endAction = {
            // 2026-10-28 用户反馈"右侧的两个按钮改成一个就行了，不需要删除"：
            // 清空按钮与确认弹窗删除，只留定位；定位按钮去掉显式 size(44) 与
            // Row(end=8) 包裹，用与左侧关闭按钮相同的默认 IconButton 尺寸，
            // 左右对称、与边缘的间距一致。
            val currentTrackAvailable = displayedCurrentIndex in draftQueue.indices
            if (currentTrackAvailable) {
                SheetGlassIconButton(
                    onClick = {
                        queueCoroutineScope.launch {
                            queueListState.animateScrollToItem(displayedCurrentIndex)
                        }
                    },
                    // 2026-11-04 用户口径：右上角定位当前歌曲换成 MIUIX 的返回图标
                    icon = MgaideIcons.Back,
                    contentDescription = tr("定位当前歌曲", ja = "再生中の曲へ移動", en = "Jump to current song", hk = "定位當前歌曲"),
                    atContentTop = queueAtTopState,
                )
            } else {
                // 不可用时保持占位，避免标题因为少了右侧按钮而左右偏移
                Box(modifier = Modifier.size(44.dp))
            }
        }
    ) {
        // 2026-12-03 用户「播放列表弹窗在大屏时的大小要和音频页底部自定义按钮拉出的
        // 自定义弹窗一样」：参照物是 [AudioSectionOrderSheet]（HomeAudioPage 底部「自定义」），
        // 它**不传 sheetMaxHeight**、内容也不写死高度 —— 手机内容驱动，
        // 平板由 NexioUI 外壳给默认上限「容器高 × 0.8」。
        //
        // 这里原来把 52% 屏高硬塞给内容 Column，平板下就比参照物矮一截。
        // 现在改成内容驱动：高度上限 = 共享层下发的容器上限（与参照物同一个值），
        // 列表短就保底半屏、列表长就撑到上限再滚动。
        //
        // 顶距仍走 contentPadding（而不是 mgaideSheetContentInset 的 padding）：
        // 首项要能钻进标题栏底下被 sheetTopOpacityMask 渐隐 —— 那是沉浸效果的本体。
        // 2026-12-05 用户口径「播放列表弹窗高度要占据半屏以上，怎么被改成只露个头了」：
        // 内容驱动后列表短就整个塌掉，改为给列表保底半屏（heightIn 的 min 会被
        // 内部 coerce 进 max，超上限仍走滚动，不会与 contentCap 冲突）。
        val contentCap = LocalMgaideSheetContentCap.current
        val containerHeightDp = with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height.toDp()
        }
        val listModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = containerHeightDp / 2f)
            .then(
                if (contentCap != Dp.Unspecified) {
                    Modifier.heightIn(max = contentCap - sheetTitleBarInset)
                } else {
                    Modifier
                }
            )
        if (draftQueue.isEmpty()) {
            Box(
                modifier = listModifier.padding(bottom = queueListBottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("播放列表为空", ja = "再生リストは空です", en = "Queue is empty", hk = "播放列表係空嘅"),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            LazyColumn(
                modifier = listModifier
                    // 2026-11-24 用户反馈「我下拉回到顶部了，正常来讲按钮的圆形背景应该会淡去的，
                    // 但是却没有」：参考项目课程表的滚动容器带 overScrollVertical()，
                    // 它把顶部下拉的越界量通过 nestedScroll 分发给弹窗，
                    // 弹窗的 SheetScrollState 才能记到 overScrollOffset、驱动顶栏材质淡出。
                    // 我们的 LazyColumn 少了这一层，下拉回弹时材质一直停在展开态。
                    .overScrollVertical(),
                state = queueListState,
                userScrollEnabled = !queueReorderState.isAnyItemDragging,
                // 顶部让位给浮层标题栏（手柄 22 + 标题栏 76 = 98dp），
                // 首屏第一项仍从标题栏下方开始显示；滚动时该项会钻进标题栏底下，
                // 被 sheetTopOpacityMask 渐隐掉 —— 这才是沉浸。
                contentPadding = PaddingValues(
                    top = sheetTitleBarInset,
                    bottom = queueListBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                    // 首项：当前位置（"10 / 12"），跟着列表一起滚、一起被顶部渐隐
                    item(key = "queue_position_header") {
                        QueueSheetPosition(queuePosition)
                    }
                    itemsIndexed(
                        items = draftQueue,
                        key = { _, item -> item.queueSlotKey() },
                    ) { index, item ->
                        val slotKey = item.queueSlotKey()
                        val isCurrent = slotKey == currentKey
                        val isPlayNextExiting = slotKey == playNextExitKey
                        val peerTranslationY = playNextExitKey?.let { movingKey ->
                            val movingIndex = draftQueue.indexOfFirst { queueItem ->
                                queueItem.queueSlotKey() == movingKey
                            }
                            queuePlayNextPeerTranslation(
                                itemIndex = index,
                                movingIndex = movingIndex,
                                currentIndex = displayedCurrentIndex,
                                rowHeightPx = with(density) { QueueRowHeight.toPx() },
                                progress = playNextExitProgress.value,
                            )
                        } ?: 0f
                        ReorderableItem(
                            state = queueReorderState,
                            key = slotKey,
                            animateItemModifier = if (playNextExitKey == null) {
                                Modifier.animateItem(
                                    fadeInSpec = null,
                                    placementSpec = spring(),
                                    fadeOutSpec = null,
                                )
                            } else {
                                Modifier
                            },
                        ) { isDragging ->
                            val context = LocalContext.current
                            val localCover = rememberLocalFirstCover(item)
                            val coverRequest = remember(localCover) {
                                ImageRequest.Builder(context)
                                    .data(localCover)
                                    .crossfade(false)
                                    .size(200)
                                    .build()
                            }
                            // 左滑删除（2026-11-04 用户口径：行尾删除按钮去掉，改成向左滑动删掉）。
                            // 只有横向拖动会进这里，长按拖拽排序（纵向）仍归 longPressDraggableHandle。
                            val swipeDismissThresholdPx = with(density) { QueueRowHeight.toPx() * 0.45f }
                            var swipeOffset by remember(slotKey) { mutableFloatStateOf(0f) }
                            // 红色浓度单独拿一个状态：拖动时按滑开比例渐变，松手后跟卡片同一条
                            // 动画一起淡出（2026-11-04 用户口径）。
                            var swipeRedAlpha by remember(slotKey) { mutableFloatStateOf(0f) }
                            val swipeScope = rememberCoroutineScope()
                            // clipToBounds：滑出去的那一段必须被行框裁掉，否则会糊到弹窗圆角外
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clipToBounds()
                            ) {
                                // 滑开后露出的删除底：整行铺 error 色，右侧一枚删除图标
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        // ⚠️ graphicsLayer 必须排在 background **外层**：Modifier 是
                                        // 由外到内包裹的，写在 background 后面的 graphicsLayer 只作用于
                                        // 它之后的绘制（这里为空），底色照样全不透明 —— 表现就是整张
                                        // 列表全红（2026-11-04 用户截图）。放到前面 alpha 才管得住底色。
                                        .graphicsLayer { alpha = swipeRedAlpha }
                                        .background(MiuixTheme.colorScheme.error),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.mg_ic_remove_circle),
                                        contentDescription = tr("从列表移除", ja = "リストから削除", en = "Remove from queue", hk = "由列表移除"),
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(end = 28.dp)
                                            .size(22.dp),
                                    )
                                }
                                BasicComponent(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset { IntOffset(swipeOffset.roundToInt(), 0) }
                                    .pointerInput(slotKey, playNextExitKey) {
                                        if (playNextExitKey != null) return@pointerInput
                                        // 回弹：卡片往右退，红色跟着"剩下多少位移"同步变淡
                                        val settleBack: () -> Unit = {
                                            swipeScope.launch {
                                                val startOffset = swipeOffset
                                                if (startOffset == 0f) {
                                                    swipeRedAlpha = 0f
                                                } else {
                                                    Animatable(0f).animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(durationMillis = 180),
                                                    ) {
                                                        swipeOffset = startOffset * (1f - value)
                                                        swipeRedAlpha = queueSwipeRedAlpha(
                                                            swipeOffset,
                                                            swipeDismissThresholdPx,
                                                        )
                                                    }
                                                    swipeOffset = 0f
                                                    swipeRedAlpha = 0f
                                                }
                                            }
                                        }
                                        detectHorizontalDragGestures(
                                            onHorizontalDrag = { change, dragAmount ->
                                                // 2026-11-15 用户口径「只剩最后一个的时候不许拖拽删掉」：
                                                // 只剩一首时左滑不起步，红色删除底也就拖不出来
                                                //（长按拖拽排序不受影响）。
                                                if (draftQueue.size > 1) {
                                                    change.consume()
                                                    swipeOffset = (swipeOffset + dragAmount)
                                                        .coerceIn(-size.width.toFloat(), 0f)
                                                    // 只跟"滑开了多少"走：越滑越红，不一动就满
                                                    swipeRedAlpha = queueSwipeRedAlpha(
                                                        swipeOffset,
                                                        swipeDismissThresholdPx,
                                                    )
                                                }
                                            },
                                            onDragEnd = {
                                                if (draftQueue.size > 1 && swipeOffset <= -swipeDismissThresholdPx) {
                                                    // 滑出去再删：红色跟卡片用同一条进度淡出，
                                                    // 与卡片左滑的速度一致，而不是硬切
                                                    swipeScope.launch {
                                                        val startOffset = swipeOffset
                                                        val startAlpha = swipeRedAlpha
                                                        val endOffset = -size.width.toFloat()
                                                        Animatable(0f).animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = tween(durationMillis = 160),
                                                        ) {
                                                            swipeOffset =
                                                                startOffset + (endOffset - startOffset) * value
                                                            swipeRedAlpha = startAlpha * (1f - value)
                                                        }
                                                        // index 可能已被拖动/删除改过，落地时按 slotKey 重新定位
                                                        val liveIndex = draftQueue.indexOfFirst {
                                                            it.queueSlotKey() == slotKey
                                                        }
                                                        // 兜底：只剩一首时哪怕手势进度已经走完也不删
                                                        //（2026-11-15 用户口径「只剩最后一个的时候不许拖拽删掉」）
                                                        if (liveIndex >= 0 && draftQueue.size > 1) {
                                                            onRemove(liveIndex)
                                                        }
                                                    }
                                                } else {
                                                    settleBack()
                                                }
                                            },
                                            onDragCancel = { settleBack() },
                                        )
                                    }
                                    .longPressDraggableHandle(
                                        enabled = playNextExitKey == null,
                                        onDragStarted = {
                                            view.performHapticFeedback(
                                                HapticFeedbackConstants.LONG_PRESS,
                                            )
                                            draggedKey = slotKey
                                            dragStartIndex = draftQueue.indexOfFirst { queueItem ->
                                                queueItem.queueSlotKey() == slotKey
                                            }
                                        },
                                        onDragStopped = { finishDraggedItem(slotKey) },
                                    )
                                    .then(
                                        when {
                                            isPlayNextExiting -> Modifier
                                                .zIndex(1f)
                                                .graphicsLayer {
                                                    val progress = playNextExitProgress.value
                                                    translationY = playNextExitTranslationY * progress
                                                    alpha = queueOffscreenExitAlpha(
                                                        itemIndex = index,
                                                        currentIndex = displayedCurrentIndex,
                                                        itemOffsetPx = playNextExitItemOffsetPx,
                                                        itemSizePx = playNextExitItemSizePx,
                                                        translationY = translationY,
                                                        viewportStartPx = playNextExitViewportStartPx,
                                                        viewportEndPx = playNextExitViewportEndPx,
                                                    )
                                                }
                                            peerTranslationY != 0f -> Modifier.graphicsLayer {
                                                translationY = peerTranslationY
                                            }
                                            else -> Modifier
                                        }
                                    ),
                                holdDownState = isCurrent || isDragging,
                                startAction = {
                                    Box(
                                        modifier = Modifier
                                            .size(QueueArtworkSize)
                                            .clip(RoundedCornerShape(QueueArtworkCornerRadius))
                                            .background(Color.Gray.copy(alpha = 0.1f))
                                    ) {
                                        AsyncImage(
                                            model = coverRequest,
                                            contentDescription = item.title,
                                            modifier = Modifier.matchParentSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                },
                                endActions = {
                                    if (
                                        queueShowsPlayNextAction(
                                            itemIndex = index,
                                            currentIndex = displayedCurrentIndex,
                                            itemCount = draftQueue.size,
                                        )
                                    ) {
                                        IconButton(
                                            onClick = { moveAfterCurrent(index, slotKey) },
                                            enabled = playNextExitKey == null,
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    if (index < displayedCurrentIndex) {
                                                        R.drawable.mg_ic_queue_play_next_end
                                                    } else {
                                                        R.drawable.mg_ic_queue_play_next_start
                                                    },
                                                ),
                                                contentDescription = tr("移到当前歌曲之后", ja = "再生中の曲の次へ移動", en = "Move after current song", hk = "移到當前歌曲之後"),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    // 2026-11-04 用户口径：行尾删除按钮去掉，改成整行向左滑删除
                                },
                                insideMargin = PaddingValues(
                                    start = 24.dp,
                                    top = 12.dp,
                                    end = 16.dp,
                                    bottom = 12.dp,
                                ),
                                onClick = {
                                    onJumpTo(item)
                                    showSheet = false
                                },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = item.title ?: "Unknown",
                                        style = MiuixTheme.textStyles.headline2,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.artist ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }
    }
}

/**
 * 左滑删除的红色浓度：只跟"滑开了多少"走。
 *
 * 拖动期间从 0 渐增到满（滑到可删阈值时正好满）；松手后由动画按同一条进度把它推回 0 ——
 * 这样既不是手指一动就整行满红，也不是松手瞬间硬切（2026-11-04 用户口径：
 * 「手指滑动的距离越大才越来越红」「松手后红色随卡片左/右滑动的速度淡化消失」）。
 */
private fun queueSwipeRedAlpha(offsetPx: Float, thresholdPx: Float): Float {
    if (thresholdPx <= 0f) return 0f
    // 满红点取 1.4 倍可删阈值：滑到"松手就能删"的那一刻大约七成红，继续滑才吃满，
    // 全程都是渐变的（用户要的是"滑得越多才越红"，不是到阈值一档跳满）。
    return (abs(offsetPx) / (thresholdPx * 1.4f)).coerceIn(0f, 1f)
}

/**
 * NexioUI 把整张弹窗卡贴底对齐后再下移「状态栏 + 5dp」，卡底会探出屏幕这段距离 ——
 * 内容末尾必须补回，否则最后一件东西贴住屏幕底缘、压手势条。
 * 平板走居中悬浮矩形，无此裁切。（原在 ui.mine.MineCardSheets，随掏空迁到此处。）
 */
@Composable
private fun nexioSheetBottomCropCompensationDp(): Dp =
    if (LocalConfiguration.current.smallestScreenWidthDp >= 600) {
        0.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp
    }
