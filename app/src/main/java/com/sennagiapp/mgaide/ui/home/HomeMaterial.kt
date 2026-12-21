package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.theme.AppIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

@Composable
fun MaterialItemCard(
    item: MusicItem,
    index: Int,
    isPreviewing: Boolean,
    progress: Float,
    isDownloading: Boolean,
    isDownloadSuccess: Boolean,
    downloadProgress: Float,
    isDownloaded: Boolean,
    onDownloadClick: () -> Unit,
    /** 下载中再点按钮 = 取消下载（与播放页下载键一致）。 */
    onDownloadCancel: () -> Unit = {},
    onPlayClick: () -> Unit,
    onCardClick: () -> Unit,
    // 大屏多列时由行统一控制左右边距（2026-10-28 素材页大屏一行 2-3 个）
    sidePadding: Dp = 20.dp,
) {
    val cardInteraction = remember { MutableInteractionSource() }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePadding, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pressable(interactionSource = cardInteraction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onCardClick
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Text Info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.index ?: index}. ${item.title ?: "Unknown"}",
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.tips.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.tips,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            maxLines = Int.MAX_VALUE,
                            overflow = TextOverflow.Clip
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // 右侧操作区**固定宽度** = 下载(40) + 间距(12) + 试听(40)。
                // 2026-11-13 用户口径「左侧的文本要保持好右边距，根据机型动态调整，反正原本算上
                // 下载和播放右侧剩多少空间，右边距就始终保持，不要因为下载按钮消失了就扩过去」：
                // 下载完成后的按钮只是淡出（AnimatedVisibility 只隐含内容），外面那个 40dp 的
                // 占位 Box 永远在，所以文本列 weight 分到的宽度恒定。宽度由按钮尺寸常量推导，
                // 换机型/换按钮尺寸时会一起变，不是写死的数值。
                MaterialRowActions(
                    isPreviewing = isPreviewing,
                    previewProgress = progress,
                    isDownloading = isDownloading,
                    isDownloadSuccess = isDownloadSuccess,
                    downloadProgress = downloadProgress,
                    isDownloaded = isDownloaded,
                    onDownloadClick = onDownloadClick,
                    onDownloadCancel = onDownloadCancel,
                    onPreviewClick = onPlayClick,
                )
            }
        }
    }
}

// ── 素材卡右侧两枚圆形按钮的公共规格 ──────────────────────────────────────────
// 2026-11-13 用户口径：
// 1.「整个按钮包括圆形背景压下去才对」→ 下沉缩放挂在最外层 graphicsLayer，圆底一起缩；
// 2.「那个播放中的终止按钮的进度条要在圆上」→ 进度环按按钮直径 40dp 画在圆边上；
// 3.「下载按钮也做播放试听按钮一样的动效改变」→ 两枚按钮共用同一套容器/动画。
private val MaterialActionSize = 40.dp
private val MaterialActionGap = 12.dp
internal val MaterialActionRingStroke = 2.5.dp
internal val MaterialActionGlyphSize = 20.dp
private val MaterialActionStopSquareSize = 10.dp

/** 终止标记：播放页「取消下载」中心那个 10dp / 2dp 圆角小方块。 */
@Composable
private fun MaterialStopSquare(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(MaterialActionStopSquareSize)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

/** 压在圆形按钮边上的进度环（直径 = 按钮直径，2.5dp 描边、25% 轨道）。 */
@Composable
internal fun MaterialRingProgress(progress: Float, color: Color) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = 200,
            easing = androidx.compose.animation.core.LinearEasing
        ),
        label = "materialActionRing"
    )
    CircularProgressIndicator(
        progress = { animatedProgress },
        modifier = Modifier.size(MaterialActionSize),
        color = color,
        strokeWidth = MaterialActionRingStroke,
        trackColor = color.copy(alpha = 0.25f),
        gapSize = 0.dp,
    )
}

/**
 * 圆形操作按钮容器：按压时**整个按钮（圆形背景 + 内容）作为一个整体**缩到 0.94 再弹回。
 *
 * 2026-11-13 用户二次反馈「只是把范围铺满了圆形背景，但我需要的是连同圆形背景作为整体
 * 一起压下去」：
 * - 缩放层挂在最外层 Box 的**第一个**修饰符上，圆形背景（内层 Box 的 background）和图标、
 *   进度环都在它内侧，所以缩的是整颗按钮，不是"给圆填一层按压蒙层"；
 * - 去掉 MiuixIndication 按压蒙层（indication = null）—— 之前的黑色覆盖层铺满圆形背景，
 *   视觉上像是只有范围在变、按钮没动，现在只留缩放这一种反馈；
 * - 按压状态直接订阅 clickable/pressable 用的那份 interactionSource
 *   （collectIsPressedAsState），不再用独立 pointerInput 抢事件，按下/抬起与点击判定严格同步。
 */
@Composable
private fun MaterialRoundActionButton(
    interactionSource: MutableInteractionSource,
    background: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    // ⚠️ 结构照抄播放页播放/暂停键（MeloxPlayPauseButton）：
    //  - 外层 touch Box 挂 pointerInput 观察按压、并负责点击判定；
    //  - 内层「视觉 Box」挂 graphicsLayer 缩放，**圆形背景画在这个 Box 上**，
    //    所以缩的就是整颗圆，而不是贴一层蒙层、也不是只缩里面的图标。
    // 2026-11-13 用户三次反馈「圆形背景就是没压下去」：上一版用 collectIsPressedAsState
    // 依赖 clickable 往 interactionSource 发事件，实际按压态收不到（父级 miuix pressable
    // 会抢先消费指针），目标值一直是 1f，所以只有图标的 AnimatedContent 在动、圆不动。
    // 现在改用播放页同一套 rememberPlayerControlPressed()（Initial pass 只观察不消费），
    // 与卡片自身的按压手势互不干扰。
    val (pressModifier, pressScale) = rememberPlayerControlPressed()
    Box(
        modifier = Modifier
            .size(MaterialActionSize)
            .then(pressModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(MaterialActionSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/** 试听 / 终止按钮：播放图标 ⇄ 圆上进度环 + 终止小方块，切换走播放页同一套交错过渡。 */
@Composable
internal fun MaterialPreviewActionButton(
    isPreviewing: Boolean,
    progress: Float,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
) {
    MaterialRoundActionButton(
        interactionSource = interactionSource,
        background = MiuixTheme.colorScheme.primary,
        onClick = onClick
    ) {
        AnimatedContent(
            targetState = isPreviewing,
            transitionSpec = { playerControlIconTransition() },
            label = "materialPreviewStateIcon"
        ) { previewing ->
            if (previewing) {
                Box(
                    modifier = Modifier.size(MaterialActionSize),
                    contentAlignment = Alignment.Center
                ) {
                    MaterialRingProgress(
                        progress = progress,
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                    MaterialStopSquare(color = MiuixTheme.colorScheme.onPrimary)
                }
            } else {
                Box(
                    modifier = Modifier.size(MaterialActionSize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(AppIcons.ResId_Play),
                        contentDescription = "Play",
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(MaterialActionGlyphSize)
                    )
                }
            }
        }
    }
}

/** 下载 / 取消下载按钮：与试听键同一套按压下沉与图标过渡，进度环同样压在圆边上。 */
@Composable
internal fun MaterialDownloadActionButton(
    isBusy: Boolean,
    isSuccess: Boolean,
    progress: Float,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
) {
    MaterialRoundActionButton(
        interactionSource = interactionSource,
        background = MiuixTheme.colorScheme.surfaceVariant,
        onClick = onClick
    ) {
        AnimatedContent(
            targetState = isBusy,
            transitionSpec = { playerControlIconTransition() },
            label = "materialDownloadStateIcon"
        ) { busy ->
            if (busy) {
                Box(
                    modifier = Modifier.size(MaterialActionSize),
                    contentAlignment = Alignment.Center
                ) {
                    MaterialRingProgress(
                        progress = progress,
                        color = MiuixTheme.colorScheme.primary
                    )
                    // 下载中才给「取消」方块；成功那 500ms 只留满环
                    if (!isSuccess) {
                        MaterialStopSquare(color = MiuixTheme.colorScheme.primary)
                    }
                }
            } else {
                Box(
                    modifier = Modifier.size(MaterialActionSize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(AppIcons.ResId_Download),
                        contentDescription = "Download",
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(MaterialActionGlyphSize)
                    )
                }
            }
        }
    }
}

/**
 * 素材列表行右端的「下载 + 试听」两枚圆形按钮 —— 旧版 [MaterialItemCard] 那一对，
 * 原样复用，不另画一套。
 *
 * 2026-11-28 用户口径「语音素材页虽然列表样式跟随我的收藏，但是右侧的更多按钮
 * 要做成之前旧版的一个下载加一个试听的按钮」：
 * 分类页把列表行统一成了收藏那种 70dp 融合块，右端只剩一个「更多」位；
 * 素材页用本组件填进去，尺寸与间距沿用素材卡的 [MaterialActionSize] / [MaterialActionGap]，
 * 两枚按钮的按压/进度环/图标过渡全部走 [MaterialDownloadActionButton] 与
 * [MaterialPreviewActionButton]，与素材页卡片逐像素一致。
 *
 * 宽度固定为「两枚按钮 + 一个间距」：下载完成后第一个按钮只淡出、占位仍在，
 * 文本列不会因为按钮消失而突然变宽（与素材卡同一口径）。
 */
@Composable
internal fun MaterialRowActions(
    isPreviewing: Boolean,
    previewProgress: Float,
    isDownloading: Boolean,
    isDownloadSuccess: Boolean,
    downloadProgress: Float,
    isDownloaded: Boolean,
    onDownloadClick: () -> Unit,
    onDownloadCancel: () -> Unit,
    onPreviewClick: () -> Unit,
) {
    val downloadInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.width(MaterialActionSize * 2 + MaterialActionGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(MaterialActionSize),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !isDownloaded,
                enter = fadeIn(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(200))
            ) {
                MaterialDownloadActionButton(
                    isBusy = isDownloading || isDownloadSuccess,
                    isSuccess = isDownloadSuccess,
                    progress = if (isDownloadSuccess) 1f else downloadProgress,
                    interactionSource = downloadInteraction,
                    onClick = {
                        // 与播放页下载键一致：下载中再点 = 取消下载
                        if (isDownloading) onDownloadCancel() else onDownloadClick()
                    }
                )
            }
        }
        Spacer(modifier = Modifier.width(MaterialActionGap))
        MaterialPreviewActionButton(
            isPreviewing = isPreviewing,
            progress = previewProgress,
            interactionSource = playInteraction,
            onClick = onPreviewClick
        )
    }
}
