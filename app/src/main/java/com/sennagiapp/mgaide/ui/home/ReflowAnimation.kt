package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 网格重排补位动画（2026-11-08 用户口径"检测到多出位置就触发一个位置调整的动画，
 * 把卡片上移补位"，下放到随机推荐/曲库/素材/收藏页列表）。
 *
 * 旧版（窗口坐标注册表）的问题：懒加载回收的卡片会带着数千像素外的旧坐标回来，
 * 侧栏开关也会让整窗坐标平移——动画被播成"飞走/闪回"。
 * 改为【数据驱动的逻辑位置】：调用方按歌曲 key 记 (row, col) 等逻辑坐标（dp），
 * 重排时新旧差值就是滑动起点；滚动/回收/静止下差值恒为 0，天然不会误触发。
 */
@Composable
fun rememberReflowPlacementMap(): MutableMap<String, IntOffset> = remember { mutableMapOf() }

/**
 * 可见行登记表：行 key -> 行内歌曲 key 列表（懒组合的可见行在组合期写入）。
 * 容器宽度停稳后：可见行内的卡片滑动补位；登记表之外（屏幕外）的卡片
 * 由调用方按新列数静默写入新逻辑位置，不再等滚动入场时才滑。
 */
@Composable
fun rememberReflowRowSongs(): MutableMap<String, List<String>> = remember { mutableMapOf() }

/**
 * 内容从旧逻辑位置滑向新逻辑位置（无回弹慢弹簧）。
 *
 * @param startOffset 与上一帧逻辑位置的差（dp），由调用方在组合期算出：
 * 先从记忆表读旧位置、再写入本帧位置，差值非 0 即发生重排。
 */
@Composable
fun ReflowSlide(
    startOffset: IntOffset,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Animatable 以「旧位置→新位置」的偏移为初值：首帧即画在旧槽位上（懒加载
    // 重建的行也不会闪现到新位置），再滑向 0（2026-11-09 修收藏页丢位移动画——
    // LazyColumn 行重建后 LaunchedEffect 晚于首帧绘制，snapTo 方案首帧已在新位）
    val anim = remember(startOffset) { Animatable(startOffset, IntOffset.VectorConverter) }
    LaunchedEffect(startOffset) {
        if (startOffset != IntOffset.Zero) {
            anim.animateTo(
                IntOffset.Zero,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }
    Layout(
        // 竖排容器：随机推荐融合列含多张卡片需依序堆叠；单卡场景与 Box 等价
        content = { Column(modifier = modifier) { content() } }
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.place(anim.value.x, anim.value.y)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 网格换列「一镜到底」重排（2026-11-09 用户反馈"侧栏展开/关闭结束后的卡片位移换行
// 还是断续，不是一镜到底的平滑位移，而是突然闪一下之后位移"）
//
// 旧方案为什么闪：换列时按「歌曲 key」记住各自上一帧的格子编号，组合期算出
// prev - cur 作为滑动起点，靠 place 偏移补位。两个致命点：
//   ① 起点只按「格子编号差 × 固定步进(172dp)」算，可侧栏动画期间列间距是实时弹性
//      变化的（16~56dp），卡片真实视觉位置与"编号差"对不上 → 动画起点错位，
//      首帧就是一次小跳；
//   ② 列数变化让行 item 的 key（含首曲）整批变化，LazyColumn 整块重建，
//      重建那一帧旧内容已消失、新内容还没画 → "闪一下"。
//
// 现方案：不记忆任何历史位置。列数切换时只记下「旧列数」，每个卡片的旧槽位
// 直接由 index 反推（index % 旧列数 / index / 旧列数），新槽位由 index 反推新列数，
// 新旧位置的 x 都用【当前行宽】算间距 —— 于是 progress=0 那一帧画出来的位置
// 与切换前一帧的视觉位置逐像素相等，随后与侧栏动画同源的一条进度插值到新位置，
// 横向（含弹性间距）与纵向（跨行）同步推进。滚动时 progress 恒为 1，天然不误触发。
// ─────────────────────────────────────────────────────────────────────────────

/** 网格重排状态：旧列数 + 0(旧布局)~1(新布局) 的插值进度 */
@Stable
class GridReflowState {
    /** 上一版布局的列数（重排起点列数） */
    var fromColumns by mutableIntStateOf(2)

    /** 0 = 停在旧布局，1 = 停在新布局 */
    var progress by mutableFloatStateOf(1f)
}

@Composable
fun rememberGridReflowState(): GridReflowState = remember { GridReflowState() }

/**
 * 列数变化时驱动一镜到底重排，返回当前**实际渲染**的列数。
 *
 * @param targetColumns 目标列数（容器宽度停稳后算出）
 * @param widthKey 算出 [targetColumns] 所用的实测宽度（px）。为 0 表示还没测到（用兜底屏宽）。
 *        只有"上一次列数也是按实测宽度算的"才播重排动画——进页面时从兜底屏宽校准到实测宽度
 *        属于首次落位，直接切（2026-11-09 用户口径"进入我的收藏时能不能提前调整好，
 *        每次进去都会看到在调位"）。
 */
@Composable
fun rememberReflowedColumns(
    targetColumns: Int,
    widthKey: Int,
    reflow: GridReflowState,
    durationMillis: Int = 380,
): Int {
    var columns by remember { mutableIntStateOf(targetColumns) }
    var lastWidthKey by remember { mutableIntStateOf(0) }
    val tweenSpec = tween<Float>(durationMillis = durationMillis, easing = FastOutSlowInEasing)

    LaunchedEffect(targetColumns, widthKey) {
        val animate = lastWidthKey != 0 && widthKey != 0
        lastWidthKey = widthKey
        if (targetColumns == columns) return@LaunchedEffect
        if (!animate) {
            // 首次校准 / 宽度还没测到：直接落位，不播滑动
            reflow.fromColumns = targetColumns
            reflow.progress = 1f
            columns = targetColumns
            return@LaunchedEffect
        }
        // 顺序很重要：先把进度归零（下一帧重组时按旧布局摆放），再切列数
        reflow.progress = 0f
        reflow.fromColumns = columns
        columns = targetColumns
        try {
            animate(0f, 1f, animationSpec = tweenSpec) { value, _ ->
                reflow.progress = value
            }
        } finally {
            // 协程被新一次切列取消时，也要把进度收回到 1，避免残留在中间态
            reflow.progress = 1f
            reflow.fromColumns = columns
        }
    }
    return columns
}

/**
 * 网格一行：按 [columns] 与 [reflow] 计算每张卡片的位置。
 *
 * 卡片子项的 index（= rowIndex * columns + col）既用于算新槽位也用于反推旧槽位，
 * 所以调用方必须按列顺序依次给出卡片，且只给存在的（末行不足列数时自然截断）。
 */
@Composable
fun GridRowReflow(
    reflow: GridReflowState?,
    rowIndex: Int,
    columns: Int,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 160.dp,
    rowStride: Dp = 228.dp,
    minGap: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    Layout(modifier = modifier, content = content) { measurables, constraints ->
        val cardPx = cardWidth.roundToPx()
        val minGapPx = minGap.roundToPx()
        val stridePx = rowStride.roundToPx()
        val width = constraints.maxWidth
        val placeables = measurables.map {
            it.measure(constraints.copy(minWidth = 0, maxWidth = cardPx, minHeight = 0))
        }
        val rowHeight = placeables.maxOfOrNull { it.height } ?: 0

        val toGap = gridGapPx(width, columns, cardPx, minGapPx)
        val progress = reflow?.progress ?: 1f
        val fromColumns = reflow?.fromColumns ?: columns
        val fromGap = gridGapPx(width, fromColumns, cardPx, minGapPx)
        val reflowing = progress < 1f && fromColumns != columns

        layout(width, rowHeight) {
            placeables.forEachIndexed { col, placeable ->
                val toX = col * (cardPx + toGap)
                val toY = rowIndex * stridePx
                if (!reflowing) {
                    placeable.place(toX, 0)
                } else {
                    val index = rowIndex * columns + col
                    // 旧槽位：同一个 index 在旧列数下的位置（间距也按旧列数 + 同一行宽算，
                    // 与切换前一帧的视觉位置一致 → progress=0 的首帧不会跳）
                    val fromX = (index % fromColumns) * (cardPx + fromGap)
                    val fromY = (index / fromColumns) * stridePx
                    val x = lerp(fromX.toFloat(), toX.toFloat(), progress)
                    // 跨行时把「绝对 y」换算成相对本行 item 顶部的偏移（可为负，画到上一行区域）
                    val y = lerp(fromY.toFloat(), toY.toFloat(), progress) - toY
                    placeable.place(x.roundToInt(), y.roundToInt())
                }
            }
        }
    }
}

/** 网格列间距：卡片宽度固定，行宽富余部分平均分给列间（不放大卡片） */
internal fun gridGapPx(rowWidthPx: Int, columns: Int, cardPx: Int, minGapPx: Int): Int =
    if (columns > 1) max(minGapPx, (rowWidthPx - columns * cardPx) / (columns - 1)) else 0
