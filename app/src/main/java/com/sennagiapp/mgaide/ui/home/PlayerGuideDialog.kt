package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole

/**
 * 播放界面首次使用引导（两段式，2026-12-15 用户要求）。
 *
 * 本地播放器版：只保留播放引导；MGAide 同文件里的账号无密码 / 年榜 / 雷达三个引导
 * 都是在线功能的首次提示，随掏空去掉。
 *
 * 第一段「左右滑动查看评论与歌词」用图 `player_guide_swipe`（素材 1.webp），
 * 第二段「长按空白处可进行个性化」用图 `player_guide_edit`（素材 2.webp）。
 *
 * 交互（2026-12-15 二次口径）：
 * - 切换步骤用横向平移：下一步新图从右侧推入、旧图向左滑出；上一步反向。
 * - 去掉步骤指示器（StepDots 已删）。
 * - 第二步加「上一步」按钮；确认文案「已知晓」（首段仍为「下一步」）。
 * - 点「已知晓」之前弹窗一直保留（不因点击外部关闭）：避免用户漏看，必须显式确认。
 */
@Composable
fun PlayerGuideDialog(
    show: Boolean,
    backdrop: LayerBackdrop?,
    onFinish: () -> Unit,
) {
    // 每次重新弹出都从第一段开始。
    var step by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(show) { if (show) step = 0 }

    val haptic = LocalHapticFeedback.current
    val isFirstStep = step == 0
    val title = if (isFirstStep) {
        tr(
            "左右滑动查看评论与歌词",
            ja = "左右スワイプでコメントと歌詞",
            en = "Swipe to see comments and lyrics",
            hk = "左右滑動查看評論與歌詞",
        )
    } else {
        tr(
            "长按空白处可进行个性化",
            ja = "空欄を長押しでカスタマイズ",
            en = "Long-press blank space to customize",
            hk = "長按空白處可進行個性化",
        )
    }

    MgaideWindowDialog(
        show = show,
        backdrop = backdrop,
        title = title,
        // 点击弹窗外不关闭：必须点「已知晓」才算确认（避免误触漏看）。
        onDismissRequest = null,
    ) {
        WindowNavigationEventBridge()
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 两张素材都是竖长手机截图（360×750，约 1:2.08）：
                // 按原比例等比缩放、不裁切不拉伸 —— 先限高（屏幕 45%），宽度按比例反推，
                // 大屏上仍可铺满弹窗宽。matchHeightConstraintsFirst=true 保证比例正确。
                val maxImageHeight = LocalConfiguration.current.screenHeightDp.dp * 0.45f
                // 横向平移切页：目标 > 初始 → 新图从右侧(全宽)推进、旧图向左(-全宽)滑出；
                // 目标 < 初始（上一步）→ 正向。SizeTransform(clip=true) 裁掉滑出/滑入时
                // 溢出内容区的部分，不露出弹窗卡片外。
                //
                // ⚠️ 2026-12-15 用户「素材要做内边距，不要做外边距。内边距才能看到素材从弹窗
                // 最右侧滚进来的样子」：AnimatedContent 容器**满宽**（全屏宽，无外边距），
                // 素材本身加水平内边距（左右各 16dp，与弹窗内容边距对齐）—— 于是素材在
                // 滑动起点停在弹窗内容区最右侧，推进过程中从右侧露出、滑到居中位置。
                // 用容器内 padding 而不是外层加 margin：保证滑出/滑入被内容区裁切，
                // 不越出弹窗卡片。
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(
                            animationSpec = tween(300),
                            initialOffsetX = { dir * it },
                        ) + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(300),
                                targetOffsetX = { -dir * it },
                            ) + fadeOut(tween(200))) using SizeTransform(clip = true)
                    },
                    label = "playerGuideStep",
                ) { s ->
                    // 素材水平内边距用 padding 而非外边距：容器满宽，
                    // 素材在自己槽位里左右各留 16dp 内边距。
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // 两张素材是多帧动图 webp（系统解码为 AnimatedImageDrawable）。
                        // 注意：不要用 painterResource/Image 去显示它 —— 某些位图路径会强转
                        // BitmapDrawable 抛 ClassCastException；这里直接用 Android ImageView
                        // 承载 AnimatedImageDrawable 循环播放（与 NoneStateGif 同套做法）。
                        GuideAnimatedImage(
                            resId = if (s == 0) R.drawable.player_guide_swipe else R.drawable.player_guide_edit,
                            modifier = Modifier
                                .heightIn(max = maxImageHeight)
                                .aspectRatio(360f / 750f, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!isFirstStep) {
                        MgDialogTextButton(
                            text = tr("上一步", ja = "前へ", en = "Previous", hk = "上一步"),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                step = 0
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Normal,
                        )
                    }
                    MgDialogTextButton(
                        text = if (isFirstStep) {
                            tr("下一步", ja = "次へ", en = "Next", hk = "下一步")
                        } else {
                            tr("已知晓", ja = "確認しました", en = "Got it", hk = "已知曉")
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            if (isFirstStep) step = 1 else onFinish()
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

/**
 * 动图 webp 承载：Android ImageView + AnimatedImageDrawable 无限循环。
 *
 * 不能用 Compose `Image(painterResource(...))` —— 动图资源会被解码成
 * AnimatedImageDrawable，而部分取位图路径强转 BitmapDrawable 会抛
 * ClassCastException（54803c11 弹窗一弹即闪退的根因）。
 *
 * 重编码注意：素材带 alpha（手机壳外透明），编码时**必须保留 RGBA 通道**，
 * 不能用 convert('RGB') 压平 alpha —— 否则透明区残留的黑白棋盘格会被烤进
 * 画面，显示为壳边缘一圈马赛克（95c85027 修过）。
 */
@Composable
private fun GuideAnimatedImage(resId: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val drawable = remember(resId) {
        try {
            val source = android.graphics.ImageDecoder.createSource(context.resources, resId)
            android.graphics.ImageDecoder.decodeDrawable(source) { _, _, _ -> }
        } catch (_: Throwable) {
            null
        }
    }
    if (drawable != null) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                android.widget.ImageView(ctx).apply {
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                    setImageDrawable(drawable)
                    if (drawable is android.graphics.drawable.AnimatedImageDrawable) {
                        drawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
                        drawable.start()
                    }
                }
            },
            update = {
                val anim = drawable as? android.graphics.drawable.AnimatedImageDrawable ?: return@AndroidView
                if (!anim.isRunning) {
                    anim.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
                    anim.start()
                }
            },
        )
    }
}
