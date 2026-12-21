package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * 「骨架 → 内容」的过渡引擎（2026-11-28 用户给的参考口径：
 *
 *   > 数据到了以后，按头像、标题、图片这些块从上到下每块错开 60ms 依次浮现
 *   > （淡入 + 上移 8px），骨架同步淡出，整页不跳动、不闪白。
 *
 * 设计要点：
 *  · **整页一条时间轴**。[RevealState.timeline] 从 0 匀速走到 1，每块按自己的序号
 *    从这条轴上切一段窗口出来。所以错开量天然是 60ms，且是**全页连续**的 ——
 *    从页首第一块一路铺到页尾，不是每个板块各自从头开始。
 *  · **只走绘制阶段**。[Modifier.revealBlock] 把 alpha / translationY 写在
 *    `graphicsLayer { }` 里，那里读 State 只触发重绘、不触发重组。
 *  · **单块 ease-out**（`1-(1-t)³`）：淡入和上移一起收尾，不会线性撞到头。
 *  · **骨架与内容同框交叉**（[RevealSwitcher]）：两者尺寸同构，Box 高度不变，
 *    所以交叉期间整页不跳动；骨架在时间轴前 1/3 就淡完，避免两层半透明叠着发灰。
 */

/** 相邻两块浮现的间隔（用户口径 60ms）。 */
internal const val RevealStaggerMs = 60

/** 单块浮现时长。 */
internal const val RevealBlockMs = 260

/** 浮现时上移的距离（最终位置比起点高 8dp）。 */
private val RevealRise = 8.dp

@Stable
internal class RevealState {

    /**
     * 整页参与浮现的块数。
     *
     * 由列表构建期按实际排版累加后传入 —— 这样「板块顺序被用户调过」也不会算错时长：
     * 序号跟着视觉顺序走，不是代码里写死的。
     *
     * 刻意用**普通字段**而不是 mutableState：它只在绘制阶段（算进度）和
     * 启动动画时被读，写成 State 反而会在组合期写自己、引来不必要的失效。
     */
    internal var blocks: Int = 1

    /** 总时间轴 0→1。Animatable 本身是 State，绘制阶段可直接读。 */
    internal val timeline = Animatable(1f)

    /** 见过 loading（说明这次真的是「从无到有」），才值得播一次浮现。 */
    internal var armed = false

    /** 已经播过就不再重播（否则每次后台对账整页都要重放一遍）。 */
    internal var played = false

    internal val totalMs: Int
        get() = (blocks - 1).coerceAtLeast(0) * RevealStaggerMs + RevealBlockMs

    /** 第 [index] 块的**缓动后**进度 0→1。 */
    internal fun blockProgress(index: Int): Float {
        val elapsedMs = timeline.value * totalMs
        val raw = ((elapsedMs - index * RevealStaggerMs) / RevealBlockMs).coerceIn(0f, 1f)
        val inv = 1f - raw
        return 1f - inv * inv * inv
    }

    /** 骨架淡出进度：时间轴前 1/3 淡完，交叉期不会糊成两层。 */
    internal fun skeletonProgress(): Float = (timeline.value * 3f).coerceIn(0f, 1f)

    internal val isFinished: Boolean get() = timeline.value >= 1f
}

/**
 * 记住页面级的 [RevealState]。
 *
 * 只有「进来时数据没到、随后数据到位」这一次会播；已有内容的重组、刷新、
 * 滚回来重组合都不播 —— 过渡只发生在用户真正感知的那个瞬间。
 *
 * @param blocks 整页参与浮现的块数（决定时间轴总长）。按板块顺序累加得出（见
 *   [revealIndexBase]），所以用户调过板块顺序也不会算错。
 */
@Composable
internal fun rememberRevealState(loading: Boolean, blocks: Int): RevealState {
    val state = remember(blocks) { RevealState().also { it.blocks = blocks.coerceAtLeast(1) } }
    LaunchedEffect(loading) {
        if (loading) {
            if (!state.played) {
                state.armed = true
                state.timeline.snapTo(0f)
            }
        } else if (state.armed && !state.played) {
            state.played = true
            state.timeline.animateTo(
                targetValue = 1f,
                animationSpec = tween(state.totalMs, easing = LinearEasing),
            )
        }
    }
    return state
}

internal val LocalRevealState = compositionLocalOf<RevealState?> { null }

/**
 * 给一块内容挂上「错开浮现」。
 *
 * @param index 整页自上而下的序号（0 是页首第一块）
 *
 * 没有 [LocalRevealState] 时**原样返回**，所以这套过渡对其它页面零影响。
 */
internal fun Modifier.revealBlock(index: Int): Modifier = composed {
    val state = LocalRevealState.current ?: return@composed this
    val risePx = with(LocalDensity.current) { RevealRise.toPx() }
    graphicsLayer {
        val t = state.blockProgress(index)
        alpha = t
        // 起点在下方 8dp，随浮现回原位；只改位移不动布局，不会挤动相邻块
        translationY = (1f - t) * risePx
    }
}

/** 骨架这一侧的淡出（与 [revealBlock] 共用同一条时间轴）。 */
private fun Modifier.revealSkeletonFade(): Modifier = composed {
    val state = LocalRevealState.current ?: return@composed this
    graphicsLayer {
        alpha = 1f - state.skeletonProgress()
    }
}

/**
 * 骨架 / 内容的交叉切换容器。
 *
 * 单板块用：骨架与内容的尺寸同构，外层 Box 高度恒等于内容高度 —— 交叉期间不会出现
 * 「骨架 200dp、内容 290dp」那种整页跳动。
 *
 * 时间轴由外层的 [LocalRevealState] 提供（页面级一条），本容器只负责「什么时候撤骨架」。
 *
 * ⚠️ 为什么是「外层 Box、内层 Column」两层，而不是简单一个 Box
 * （2026-11-28 用户「过渡是自然了，但内容更加对不上了」，附启动三帧截图）：
 *
 * 骨架侧和内容侧现在都是**多节点** —— 板块标题 + 数据区各发一个（为了「标题画真文字、
 * 与内容侧像素重合」）。而 `Box` 会把多个子节点**叠在同一位置**：
 * 于是标题和数据区互相覆盖，每个板块都矮了「一个标题的高度」。
 * 现象就是截图里那样 —— 骨架期标题压在卡片左上角（骨架是半透明灰，字还能透出来），
 * 数据一到真卡不透明，标题被**完全盖住消失**；各板块间距也全乱了。
 *
 * 所以这里拆成两层：
 *  · **外层 Box**：让「骨架」和「内容」两套东西叠在同一个位置 —— 这是交叉淡入淡出的前提；
 *  · **内层 Column**：让每套东西内部的多个节点竖排 —— 标题在上、数据区在下，高度才对。
 *
 * 两层缺一不可：只用 Box 会重叠，只用 Column 会让骨架和内容竖排双份、高度翻倍。
 */
@Composable
internal fun RevealSwitcher(
    loading: Boolean,
    modifier: Modifier = Modifier,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = LocalRevealState.current
    // 骨架何时撤掉：只在终点翻一次。直接读 isFinished 会让本容器每帧重组，
    // derivedStateOf 只在真假翻转时通知，中间每帧的淡出全落在绘制阶段。
    val skeletonGone by remember(state) {
        derivedStateOf { state?.isFinished ?: true }
    }
    Box(modifier = modifier) {
        if (loading || !skeletonGone) {
            Box(modifier = Modifier.revealSkeletonFade()) {
                // 内层 Column：骨架内部也是「标题 + 数据区」两段，必须竖排
                Column { skeleton() }
            }
        }
        if (!loading) {
            // 内层 Column：内容内部同理（标题 + 数据区）
            Column { content() }
        }
    }
}
