package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.home.gridGapPx
import com.sennagiapp.mgaide.ui.home.libraryGridColumns
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

// ── 小部件口径（与 MGAide MineScreen / MineWidgetGrid 逐值一致） ───────────────

/** 所有「我的」页小部件卡共用的圆角（MGAide `MineScreen.kt` 同值）。 */
internal val MineWidgetCardRadius = 24.dp
internal val MineWidgetCardShape = RoundedCornerShape(MineWidgetCardRadius)

/**
 * 一镜到底的形变目标：打开期间原位隐藏对应的那张卡（[MineHiddenWhileMorphing]），
 * 并给 [MineWidgetPressGate] 挂按压抑制窗口。
 *
 * VibeMus 只有三种可进入的小部件页：听歌记录 / 我的收藏 / 歌单详情。
 * （MGAide 另有 CARD_STYLE / EXCHANGE_HISTORY / DONATE / FM_FAVORITES / TOWN_* 等，VibeMus 没有。）
 */
enum class MineWidgetMorphTarget { HISTORY, FAVORITES, PLAYLIST }

/** 小部件实例 id 的基础 id：`history#2` → `history`（与 MGAide `mineWidgetBaseId` 同实现）。 */
internal fun mineWidgetBaseId(instanceId: String): String = instanceId.substringBefore('#')

/** 不允许用户删除的小部件：没有红点、也拦截删除回调。VibeMus 没有此类小部件，留空集保持同口径。 */
internal val mineWidgetUndeletableIds: Set<String> = emptySet()

internal val MineWidgetCell = 160.dp

/** 与曲库页 GridRowReflow 的 minGap 同值。 */
internal val MineWidgetMinGap = 12.dp

/** 左右边距，与曲库页网格行同值；列数按含边距的整行宽度算才对得上。 */
internal val MineWidgetSidePadding = 20.dp

/**
 * 大屏下「小组件」连底弹窗的宽度上限。
 *
 * 2026-11-25 用户要求「连底弹窗的小部件弹窗在大屏下还是需要左右边距的，
 * 和悬浮的那个左右边距一致就行」：NexioUI 悬浮弹窗默认就是这个 560dp，
 * 两种形态共用同一个宽度，左右边距自然一致。
 */
internal val MINE_SHEET_MAX_WIDTH = 560.dp

/**
 * 「添加到组件」按钮圆角。
 *
 * 2026-11-24 用户要求「圆角要用 miuix 的平滑圆角」：这里只给半径，
 * 实际形状由 miuix 的 squircle 绘制（[squircleClip] / [squircleBackground]），
 * 不再是 [RoundedCornerShape] 那种正圆弧。
 */
internal val MineWidgetAddButtonCorner = 16.dp

internal data class MineWidgetGridSpec(val columns: Int, val cell: Dp, val gapPx: Int)

internal fun mineWidgetGridSpec(availableWidth: Dp, density: Density): MineWidgetGridSpec {
    // availableWidth 已扣掉左右边距，而 libraryGridColumns 吃的是含边距的整行宽度
    val rowWidthDp = (availableWidth + MineWidgetSidePadding * 2).value
    val columns = if (rowWidthDp <= 0f) {
        2
    } else {
        libraryGridColumns(rowWidthDp.roundToInt()).coerceIn(2, 6)
    }
    val gapPx = with(density) {
        gridGapPx(
            rowWidthPx = availableWidth.roundToPx(),
            columns = columns,
            cardPx = MineWidgetCell.roundToPx(),
            minGapPx = MineWidgetMinGap.roundToPx(),
        )
    }
    return MineWidgetGridSpec(columns, MineWidgetCell, gapPx)
}


/**
 * 拖动光晕的跨层状态（2026-11-14 用户口径：「小部件拖动时不要变成半透明，我只是说让其它控件被照亮，
 * 不要照亮背景层而已。而且现在这版似乎只对小部件亮，其它 tab、头像没被照亮」）。
 *
 * 网格只负责写入光心/半径/透明度，真正的绘制发生在页面内容层：用**内容层的 alpha** 做遮罩，
 * 光只落在已绘制的内容像素上（其它小部件、tab、头像、卡片），背景底色与头图不在这一层，
 * 一点光都不会上；被拖卡也在内容层里，照样被照亮、不会因为周围变亮而显得发灰/半透明。
 */
internal class MineDragGlowState {
    /** 150ms 渐入 / 180ms 渐出，由网格驱动；页面层在绘制阶段读取，只重绘不重组 */
    val alpha = Animatable(0f)

    /** 光心（窗口坐标）：网格局部坐标 + 网格在窗口里的位置 */
    var centerWindow by mutableStateOf(Offset.Zero)

    /**
     * 是否需要内容层持续提供遮罩快照（拖动/落位期间为 true）。
     *
     * 用一个普通布尔而不是光晕 alpha 来驱动：alpha 是动画值，读它会让整页内容在
     * 150/180ms 渐入渐出里每帧重绘 + 重录；布尔只在起拖/落位各翻一次，整页最多重绘两帧。
     */
    var maskActive by mutableStateOf(false)

    /** 光半径（px）：1.15 × 卡宽 */
    var radiusPx by mutableFloatStateOf(0f)

    /**
     * 被拖卡当前占位矩形（窗口坐标）。
     *
     * 2026-11-14 用户口径「优化拖动时的发光，卡片本身的表层不要有光显示的效果，
     * 只是它周围的控件亮就行了」：光晕绘制时把这个矩形从光里抠掉，卡面一点光都不上，
     * 光只留在卡四周的其它控件上（视觉上正好是一圈环）。
     */
    var cardRectWindow by mutableStateOf(Rect.Zero)
}

@Composable
internal fun MineAdaptiveWidgetGrid(
    availableWidth: Dp,
    cells: List<@Composable () -> Unit>,
    persistKey: String,
    readOrder: (Int) -> List<Int>?,
    writeOrder: (List<Int>) -> Unit,
    /** 与 cells 一一对应的小部件 id（编辑态移除时用）。 */
    cellIds: List<String> = emptyList(),
    /** 编辑态：右上角显示红色减号。只有「自定义」页为 true（其它页只能调整顺序）。 */
    editing: Boolean = false,
    /** 是否允许显示删除按钮；非自定义页恒为 false。 */
    allowRemove: Boolean = true,
    /** 点减号：把该 id 交给宿主弹确认窗。 */
    onRemoveCell: ((String) -> Unit)? = null,
    /**
     * 哪些 cell 允许显示红点（2026-12-15：音频分区的歌单规则 —— 只有歌单能删，
     * 听歌记录 / 我的收藏等非歌单条目不给红点）。null = 沿用旧口径
     * （`allowRemove` 且不在 [mineWidgetUndeletableIds] 里）。
     * 传函数时由调用方按 id 判定；同时仍保留 quiz 这类不可删的拦截。
     */
    canRemoveCell: ((String) -> Boolean)? = null,
    /** 第一格的窗口坐标（添加新组件时推算"下一格"落点）。 */
    onFirstCellBounds: (Rect) -> Unit = {},
    /** 网格整块的窗口矩形（添加前判断"下一格"是否已在可视区、需滚多远）。 */
    onGridBounds: (Rect) -> Unit = {},
    /** 长按起拖时顺带回调（进入编辑态），四个 tab 共用同一套手势。 */
    onLongDragStart: (() -> Unit)? = null,
    /**
     * 已确认删除、等待爆散的卡片 id。非空时网格先炸碎屑 + 让这张卡塌掉，
     * 散尽后回调 [onBurstFinished]（宿主那时才真正删数据，补位接在粒子之后）。
     */
    burstRemoveId: String? = null,
    /** 爆散播完（粒子已散尽）的回调，宿主在这里落数据变更。 */
    onBurstFinished: (() -> Unit)? = null,
    /** 卡片点击后的按压态复位刻度（宿主每次点击递增，网格把缩放瞬时归 1）。 */
    pressResetKey: Any? = null,
    /** 按压回弹的完成信号（宿主点击后等它播完再展开，见 [MineWidgetPressGate]）。 */
    pressGate: MineWidgetPressGate? = null,
    /** 拖动光晕：网格只写状态，绘制在页面内容层（见 [MineDragGlowState]） */
    dragGlow: MineDragGlowState? = null,
    /** 空表 → 首个组件：Grid 首次组合时 count 已是 1，lastCellCount 要按 0 起算才会触发涟漪。 */
    firstCellIsNew: Boolean = false,
    /**
     * 布局被同步改写过的版本号（2026-11-15 修复「位置记忆不生效」）：变化时丢掉内存里的
     * 旧 order，从 SP 重读远端刚落地的顺序。否则 cellIds 只是换了个排列，网格会走
     * [remapMineWidgetOrder] 按旧相对顺序重映射，把远端顺序盖回去。
     */
    layoutRevision: Int = 0,
    /**
     * 「添加到可视区最左上」的落位提示（2026-12-05）：cellIds 恰好新增一个 cell
     *（size+1）时，把新 cell 放到这个**视觉槽位**（= 宿主的插入下标），而不是
     * [remapMineWidgetOrder] 的末尾追加 —— 否则新卡片永远落在页尾，添加看起来
     * 像没反应（平板「点击添加没反应」同根）。落位后写回持久化顺序，重启不丢。
     * 平时（非插入帧）传 null，不影响拖动排序。
     */
    insertAtSlotHint: Int? = null,
    /**
     * 正在等飞行卡落地的**新卡 id**（2026-12-07 用户「小部件下落之前就应该让好位置给新
     * 小部件，而非一起进行」）。
     *
     * 插入拆成两步：数据先插进去 → 旧卡整排让位（spring 补间，看得见），此刻这张新卡
     * 以**透明占位**站在落点上 —— 位置已经空好了，但什么都不画。等飞行卡落到那一格的
     * 同一帧，宿主把它置 null，新卡才显形（元素共享式交接，不滑入、不淡出）。
     *
     * 不能省掉这层占位直接「落地再插数据」：那样旧卡是在飞行卡落下的同时才后移，
     * 两件事挤在一起，看着就是「卡片飞过去、底下那排还在动」。
     */
    pendingRevealId: String? = null,
    // 切页动画由外层整页 Layout 平移负责（2026-11-13 用户口径「一整个分类一起滑」），
    // 网格内部不再有任何切页状态 —— 之前那些逐卡出场/退场/错峰全删掉了。
) {
    // pointerInput 的 key 不随重组变化，回调要取最新值
    val currentWriteOrder by rememberUpdatedState(writeOrder)
    val currentOnLongDragStart by rememberUpdatedState(onLongDragStart)
    val currentOnRemoveCell by rememberUpdatedState(onRemoveCell)
    val currentCanRemoveCell by rememberUpdatedState(canRemoveCell)
    val currentOnFirstCellBounds by rememberUpdatedState(onFirstCellBounds)
    val currentOnGridBounds by rememberUpdatedState(onGridBounds)
    val currentOnBurstFinished by rememberUpdatedState(onBurstFinished)
    val context = LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = LocalDensity.current
    val spec = remember(availableWidth, density) { mineWidgetGridSpec(availableWidth, density) }
    val targetColumns = spec.columns
    val cellSize = spec.cell

    val count = cells.size
    // slot -> 原始 cell 下标：持久化后按用户拖动出的顺序渲染。
    // 2026-11-12 起改成「按 id 迁移」而不是按下标重建 —— 删除会让后面所有下标前移，
    // 按下标重建等于把用户拖出来的相对顺序丢掉，剩下的卡会各自乱飞，而不是整排补位。
    val order = remember(persistKey, layoutRevision) { mutableStateListOf<Int>() }
    var previousCellIds by remember(persistKey, layoutRevision) {
        mutableStateOf<List<String>>(emptyList())
    }
    if (previousCellIds != cellIds || order.size != cellIds.size ||
        order.toSet() != cellIds.indices.toSet()
    ) {
        val seed = if (order.isEmpty()) {
            readOrder(cellIds.size)
        } else {
            null
        }
        val next = seed ?: if (previousCellIds.isEmpty()) {
            cellIds.indices.toList()
        } else {
            remapMineWidgetOrder(previousCellIds, cellIds, order)
        }
        // 插入落位（2026-12-05「添加到可视区最左上」）：remap 会把新增 cell 追加到末尾，
        // 这里按宿主提示把它挪到指定视觉槽位（= 插入下标），并把最终顺序写回持久化，
        // 重启后仍留在插入位置而不是掉回页尾。
        //
        // ⚠️ 2026-12-07 用户「优化小部件添加，现在只是往左上飞了，但是没有把小部件往后挤
        // 加去前面，而是继续出现在了最末尾」：原条件是 `!next.contains(insertAtSlotHint)`，
        // 但 [remapMineWidgetOrder] 会先按旧顺序把**所有旧 id 的新下标**塞进 result
        //（旧0 的新下标就是 0），所以 `next` 里必然已经包含 0 —— 想插到 0 号位时条件
        // 恒为 false，调整分支永远进不去，新卡就留在 remap 分配的末尾下标上。
        // 正确做法：新增 cell 的下标 = `next` 里那个**不在旧映射里**的项（remap 把它
        // 追加在末尾），把它 remove 掉再插到 hint 位置。
        //
        // 新卡的「透明占位 → 显形」由宿主的 pendingRevealId 驱动（见该参数），
        // 这里只负责把视觉槽位排对。
        val adjustedNext = if (insertAtSlotHint != null &&
            previousCellIds.isNotEmpty() &&
            cellIds.size == previousCellIds.size + 1 &&
            insertAtSlotHint in cellIds.indices &&
            next.isNotEmpty()
        ) {
            // 新卡下标：next 中「在 previousCellIds 里找不到对应 id」的那个位置
            val newIdx = next.lastOrNull { idx ->
                val id = cellIds.getOrNull(idx)
                id != null && previousCellIds.indexOf(id) < 0
            }
            if (newIdx != null) {
                // ⚠️ 比的是**槽位**，不是 cell 下标（2026-12-07 用户「还是动画飞到左上，
                // 但实际在末尾出现了」）：`next` 是 slot -> cell 下标 的映射表，而
                // `insertAtSlotHint` 是槽位。数据层已经先把新卡插到了 hint 位置，remap 于是
                // 产出 [1,2,…,0] —— 新卡的 **cell 下标** 正好等于 hint（都是 0），旧代码
                // 直接比 `newIdx != insertAtSlotHint` 得到「已经就位」，调整分支永远跳过，
                // 新卡就留在 remap 分配的末尾槽位上。正确判断是它在 next 里的**位置**。
                val currentSlot = next.indexOf(newIdx)
                if (currentSlot != insertAtSlotHint) {
                    val mutable = next.toMutableList()
                    mutable.removeAt(currentSlot)
                    mutable.add(insertAtSlotHint.coerceIn(0, mutable.size), newIdx)
                    currentWriteOrder(mutable)
                    mutable
                } else {
                    next
                }
            } else {
                next
            }
        } else {
            next
        }
        order.clear()
        order.addAll(adjustedNext)
        previousCellIds = cellIds
    }

    // 长按拖动：被拖起的 cell 下标 + 相对其当前槽位的像素位移。
    // 位移用普通 state 跟手（手势回调不是 suspend，不能直接驱动 Animatable）；
    // 松手后在 settleAt 里用 animate(typeConverter) 做 spring 吸附。
    var draggingCell by remember { mutableStateOf(-1) }
    // ⚠️ 刻意用 State 对象而不是 `by mutableStateOf` 的委托：委托写法很容易在组合期
    // `dragOffset.x` 直接读到值，那样每帧 onDrag 都会重组整个网格（所有小部件内容全部
    // 重新组合 + 重新测量），卡内容越复杂越掉帧 —— 2026-11-14 用户反馈「只有小镇系列
    // 稍微平滑，其它都一顿顿」就是这个。现在只在绘制期（graphicsLayer 里）读 value，
    // 拖动时只更新那一层的位移，网格本身一帧都不重组。
    val dragOffset = remember { mutableStateOf(Offset.Zero) }
    // 松手后位移还在 spring 回落的那个 cell 下标（dragOffset 是共享状态，只允许它读）
    var settlingCell by remember { mutableStateOf(-1) }

    // —— 添加/删除的动效（2026-11-12 用户口径：添加要回弹、且带动周围一起弹；单纯移动不要）——
    // 落地涟漪：添加后由 rippleToken 触发，每一格按「到落点的距离」延迟弹一下（1.08 → 1f），
    // 所以看起来是落点把周围震了一圈。纯拖动换位不改变数量，不会触发。
    var rippleToken by remember { mutableIntStateOf(0) }
    var rippleCenterPx by remember { mutableStateOf(Offset.Zero) }
    // 碎屑爆散只在删除时出现（2026-11-12 用户口径：添加时不要粒子），
    // 炸在被删那一格的中心；粒子散尽后才回调宿主删数据。
    val burstProgress = remember { Animatable(1f) }
    var burstToken by remember { mutableIntStateOf(0) }
    var burstCenter by remember { mutableStateOf(Offset.Zero) }
    val burstParticles = remember { mutableStateListOf<WidgetBurstParticle>() }
    // 粒子颜色从小部件身上取色（2026-11-13 用户口径「长按删除小部件的颗粒颜色要从小部件身上
    // 取色」）：网格自己录一层 layer，炸之前从被删那一格里采样像素颜色；采样失败才退回主题色。
    // layer 必须一直在录 —— 炸的那一刻卡片已经塌了（alpha→0），那时再录只会录到空白。
    val burstCaptureLayer = rememberGraphicsLayer()
    var burstColors by remember { mutableStateOf<List<Color>>(emptyList()) }
    val burstFallbackColor = MiuixTheme.colorScheme.onSurface

    // 全场统一成「取整后的像素」再参与摆放、命中测试与光晕：组合期按 dp 取整、测量期按
    // px 取整会各差 1px，累积到后几列就是卡片之间对不齐、拖拽换位时目标格偏一格
    val cellPxInt = with(density) { cellSize.roundToPx() }
    val gapPxInt = spec.gapPx
    val cellPx = cellPxInt.toFloat()
    val gapPx = gapPxInt.toFloat()
    val stepPx = cellPx + gapPx
    // 间距由余量摊平，正常正好铺满行宽；取整会剩 0~1px，左右平分这点零头
    val rowWidthPx = cellPxInt * targetColumns + gapPxInt * (targetColumns - 1)
    val gridInsetPx = ((with(density) { availableWidth.roundToPx() } - rowWidthPx) / 2)
        .coerceAtLeast(0)

    // 跟手光晕（课程表口径）：拖动卡背后一圈柔光，半径明显大于卡宽，从卡边大幅溢出；
    // 150ms 渐入、松手 180ms 渐出。位置单独存一份——松手那一帧 draggingCell 要归 -1，
    // 若实时按槽位算，光晕会瞬移回格子里。
    // 2026-11-14 起绘制交给页面内容层（[MineDragGlowState]），网格只驱动 alpha 与光心。
    val localGlowAlpha = remember { Animatable(0f) }
    val glowAlphaAnim = dragGlow?.alpha ?: localGlowAlpha
    var glowOn by remember { mutableStateOf(false) }
    // 网格自身在窗口里的位置：把光心换算成窗口坐标给页面层用
    var gridWindowPos by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(glowOn) {
        glowAlphaAnim.animateTo(
            targetValue = if (glowOn) 1f else 0f,
            animationSpec = tween(durationMillis = if (glowOn) 150 else 180),
        )
    }

    fun slotOrigin(slot: Int) = Offset(
        gridInsetPx + (slot % targetColumns) * stepPx,
        (slot / targetColumns) * stepPx,
    )

    /** 在 [center]（网格内 px）炸一撮碎屑，对齐 MIUI 移除小组件时的效果。 */
    fun fireBurst(center: Offset) {
        burstCenter = center
        burstParticles.clear()
        burstParticles.addAll(generateWidgetBurstParticles(cellPx))
        burstToken++
        // 碎屑炸开的那一帧震一下：手上收到「东西被炸掉」的同时眼前正好散开。
        // 音效不放这里（在确认动作里响，见 onConfirm）。
        // 不能加 editing 判断：删除本来就只在编辑态发生，加了等于永不触发。
        performWidgetRemoveVibrate(context)
    }

    LaunchedEffect(burstToken) {
        if (burstToken == 0) return@LaunchedEffect
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = MineWidgetBurstDurationMs, easing = LinearEasing),
        )
    }

    // 删除爆散（两段式）：宿主确认删除后把 id 传进来，此刻数据还没删——
    // 先按它当前槽位炸碎屑，等粒子彻底散尽再回调宿主删数据，剩下的卡片这时才开始补位。
    // 这样「先炸、炸完再挪」是串行的，不会出现粒子还飞着格子已经挪走的情况。
    LaunchedEffect(burstRemoveId) {
        val id = burstRemoveId ?: return@LaunchedEffect
        val cellIndex = cellIds.indexOf(id)
        val slot = if (cellIndex >= 0) order.indexOf(cellIndex) else -1
        if (slot < 0) {
            // 兜底：这一格已经不在网格里（例如切页后重进），直接落数据，别把删除卡住
            currentOnBurstFinished?.invoke()
            return@LaunchedEffect
        }
        // 先从小部件身上取色（同一帧内读完，不拖慢爆散），再炸：
        // 颗粒颜色必须来自卡面本身，而不是主题色（2026-11-13 用户口径）。
        burstColors = sampleWidgetColors(
            layer = burstCaptureLayer,
            origin = slotOrigin(slot),
            cellPx = cellPxInt,
        )
        fireBurst(slotOrigin(slot) + Offset(cellPx / 2f, cellPx / 2f))
        delay((MineWidgetBurstDurationMs + 32).toLong())
        currentOnBurstFinished?.invoke()
    }

    // 数量 +1 = 添加：只做落地涟漪（带动周围一起弹），不再出粒子（2026-11-12 用户口径）。
    // 数量不变（拖动换位）什么都不做；删除的粒子由 burstRemoveId 那条流程负责。
    //
    // ⚠️ 这两个状态必须按 persistKey 分开记：同一个网格组合位在两个 tab 之间复用，
    // 不分开的话"自定义页 6 张 → 音频页 2 张 → 再切回来"会被当成「数量 +1」，
    // 于是切页时莫名其妙多震一圈涟漪（2026-11-13 用户反馈）。
    var lastCellCount by remember(persistKey, layoutRevision) {
        mutableStateOf(if (firstCellIsNew) 0 else count)
    }
    LaunchedEffect(persistKey, layoutRevision, count) {
        val previous = lastCellCount
        lastCellCount = count
        if (count > previous) {
            val newCenter = slotOrigin(count - 1) + Offset(cellPx / 2f, cellPx / 2f)
            // 让新卡先落位一帧，再震开
            delay(60)
            rippleCenterPx = newCenter
            rippleToken++
        }
    }

    // 光晕中心 = 被拖卡当前槽位中心 + 跟手位移（换位后槽位已变，必须按新槽位重算）
    fun updateGlowCenter(cellIndex: Int) {
        val slot = order.indexOf(cellIndex)
        if (slot < 0) return
        val offset = dragOffset.value
        val origin = slotOrigin(slot)
        val center = Offset(
            origin.x + cellPx / 2f + offset.x,
            origin.y + cellPx / 2f + offset.y,
        )
        // 页面层要的是窗口坐标 + 半径（卡宽在网格里才知道）
        dragGlow?.let { state ->
            state.centerWindow = gridWindowPos + center
            state.radiusPx = cellPx * 1.15f
            // 被拖卡自身的矩形：页面层绘制光时把它抠掉（卡面不上光）
            state.cardRectWindow = Rect(
                offset = gridWindowPos + origin + offset,
                size = Size(cellPx, cellPx),
            )
            // 光晕要画了：让内容层提供一份 alpha 遮罩快照（只在翻转时录，不是每帧）
            state.maskActive = true
        }
    }

    /**
     * 只更新「被拖卡矩形」，不动光心。
     *
     * 松手吸附阶段光心要留在松手处渐隐（回槽位会瞬移），但卡本身还在 spring 回位，
     * 抠光的矩形得跟着卡走，否则卡面上会重新压一层光。
     */
    fun updateDraggedCardRect(cellIndex: Int) {
        val state = dragGlow ?: return
        val slot = order.indexOf(cellIndex)
        if (slot < 0) {
            state.cardRectWindow = Rect.Zero
            return
        }
        val offset = dragOffset.value
        state.cardRectWindow = Rect(
            offset = gridWindowPos + slotOrigin(slot) + offset,
            size = Size(cellPx, cellPx),
        )
    }

    fun persistOrder() {
        currentWriteOrder(order.toList())
    }

    val settleScope = rememberCoroutineScope()

    // 放置吸附：位移 spring 吸回槽位（DampingRatioNoBouncy，无过冲）。
    // 2026-11-10 用户口径"松手后的全部一起回弹删掉"：这里不再触发任何涟漪/回弹。
    fun settleAt(cellIndex: Int) {
        glowOn = false
        // 立刻收抬起态：缩放/阴影回落与位移吸附并行，不再等 spring 收尾才降下来
        // （2026-11-10 用户反馈"松手归位有 0.5 秒的滞空"）
        if (draggingCell == cellIndex) draggingCell = -1
        settlingCell = cellIndex
        settleScope.launch {
            animate(
                typeConverter = Offset.VectorConverter,
                initialValue = dragOffset.value,
                targetValue = Offset.Zero,
                // StiffnessMedium + 0.9 阻尼约 200ms 收住；NoBouncy/MediumLow 的尾巴太长，
                // 最后一小段几乎不动，看着就是「悬在空中半天不落」
                animationSpec = spring(
                    dampingRatio = 0.9f,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) { value, _ ->
                dragOffset.value = value
                // 卡还在回位：抠光的矩形跟着它走（光心不动，留在松手处渐隐），
                // 否则卡一边滑回去，光一边盖在它身上
                updateDraggedCardRect(cellIndex)
            }
            if (settlingCell == cellIndex) settlingCell = -1
            // 光 180ms 渐出完了再撤掉内容层的遮罩录制，别让整页一直白录
            delay(240)
            if (draggingCell < 0 && settlingCell < 0) dragGlow?.maskActive = false
        }
        persistOrder()
    }

    Layout(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            // 上报网格窗口位置：光心要给页面内容层换算坐标
            .onGloballyPositioned {
                gridWindowPos = it.positionInWindow()
                // 2026-11-28 用户「如果当前呈现的画面里已经满了，在小组件添加进去的动画
                // 进行前要先快速移动到有空位展示出来的位置」：
                // 这里把网格**整块**的窗口矩形报上去，宿主据此判断「下一个空位」是否
                // 已在可视区、要滚多远才露出来。网格是自定义 Layout、非懒加载，
                // 所有格子始终在组合树里，所以高度已经是最终值，能直接算。
                currentOnGridBounds(
                    Rect(
                        it.positionInWindow().x,
                        it.positionInWindow().y,
                        it.positionInWindow().x + it.size.width,
                        it.positionInWindow().y + it.size.height,
                    )
                )
            }
            // 光晕本身不在这里画（见 [MineDragGlowState]）：本层只有网格，画在这里就只亮小部件。
            .drawWithContent {
                // 录一层纯内容（不含光晕/碎屑）：删除爆散前从这里采样被删卡片的颜色。
                // 只在编辑态录 —— 删除只可能发生在编辑态（红点减号），非编辑态白录一层纯亏。
                if (editing) {
                    burstCaptureLayer.record {
                        this@drawWithContent.drawContent()
                    }
                }
                drawContent()
                // 光晕不在这里画：网格层只有小部件，画在本层就只亮小部件、tab 与头像照不到。
                // 页面内容层统一绘制（[MineDragGlowState]），光只落在内容像素上。

                // 删除的碎屑爆散（对齐 MIUI 移除小组件）：画在卡片之上，允许溢出到相邻格。
                // 添加不再出粒子（2026-11-12 用户口径），所以这里只有删除会走到非零进度。
                val bp = burstProgress.value
                if (bp < 1f) {
                    drawWidgetBurst(
                        center = burstCenter,
                        particles = burstParticles,
                        progress = bp,
                        colors = burstColors,
                        fallbackColor = burstFallbackColor,
                    )
                }
            }
            // 长按拖拽后的这次抬手必须在 Initial 阶段吃掉：卡面自身带 clickable，
            // 长按了但没怎么移动就松手会被它当成单击，直接把小部件打开。
            // 消费 up 后 detectDragGesturesAfterLongPress 走 onDragCancel 分支，
            // 与 onDragEnd 同一处理（都调 settleAt），不会重复收尾。
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (draggingCell >= 0 && event.type == PointerEventType.Release) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            },
        content = {
            order.forEachIndexed { slot, cellIndex ->
                // key 必须绑小部件 id：以前用 cells 下标，删掉一个后后面所有下标前移，
                // key 全变 -> 组合器把剩下的卡当新项重建，AnimatedGridCell 的槽位补间
                // 随之丢失，表现就是「删除后瞬间跳到新位置、没有补位位移」
                // （2026-11-12 用户口径：补位要有位移，和大屏侧栏开关换行一样的动画）。
                val cellKey = cellIds.getOrNull(cellIndex) ?: "cell_$cellIndex"
                // ⚠️ key 必须再带上 persistKey（哪个 tab 的网格）：两个 tab 完全可以有同一个
                // 小部件（home 与音频页都有 history / favorites），只按 id 做 key 会让组合器
                // **复用同一个 AnimatedGridCell 实例** —— 上一页退场动画留下的 exitAlpha=0 /
                // exitSlide=1 会被带到新页，那张卡就一直透明（2026-11-13 用户反馈「主页有
                // 另一页分类一样的小部件，切过去时会吞掉不显示，切别的页再切回去才显示」：
                // 切到第三页时该实例才被销毁，再切回来重新建、状态复位才显示）。
                key(persistKey, cellKey) {
                    // 槽位偏移直接用 slotOrigin 的 px 口径，与 Layout 的 place、拖动换位的
                    // 命中测试三处同源，避免 dp/px 各取整一次导致的错位
                    val slotOffset = IntOffset(
                        slotOrigin(slot).x.roundToInt(),
                        slotOrigin(slot).y.roundToInt(),
                    )
                    val isDragging = cellIndex == draggingCell
                    // 松手后 draggingCell 已经归 -1，但位移还在 spring 回落的那个 cell
                    val isSettling = cellIndex == settlingCell
                    // 等飞行卡落地：新卡先当透明占位，落地那一帧宿主撤掉 pendingRevealId 才显形。
                    // 只认 pendingRevealId —— 不要叠一层「插入帧」计时，那个比飞行短，
                    // 会在卡片还在空中时就把新卡显出来。
                    val awaitingReveal = pendingRevealId != null &&
                        cellIds.getOrNull(cellIndex) == pendingRevealId
                    AnimatedGridCell(
                        slotPx = slotOffset,
                        awaitingReveal = awaitingReveal,
                        cellSizePx = cellPxInt,
                        isDragging = isDragging,
                        // 网格级的 dragOffset 是共享状态：只有正在拖 / 正在回落的那一张能读到，
                        // 其余必须传 Zero，否则拖动一个会带着全部一起位移。
                        // 传 lambda 而不是值：位移在绘制期才被读，拖动时不触发本格重组/重测。
                        dragOffsetProvider = {
                            if (isDragging || isSettling) dragOffset.value else Offset.Zero
                        },
                        // 添加后的落地涟漪：按到落点的距离延迟弹一下（拖动换位时 token 不变，不弹）
                        rippleToken = rippleToken,
                        rippleCenterPx = rippleCenterPx,
                        // 正在被删的那一张：数据还没删，但卡片要立刻塌掉，
                        // 否则碎屑会从一张完好无损的卡上冒出来
                        vanishing = cellIds.getOrNull(cellIndex) != null &&
                            cellIds[cellIndex] == burstRemoveId,
                        pressResetKey = pressResetKey,
                        pressGate = pressGate,
                        // 切页不做逐卡动画：整页一起平移（见外层 Layout）
                        modifier = Modifier
                            // 位移还没落回槽位时也要浮在上层，否则松手瞬间会被目标格盖住
                            .zIndex(if (isDragging || isSettling) 1f else 0f)
                            .then(
                                // 2026-11-11 用户口径：自定义页只有 1 张组件时长按也要能起拖
                                // （以前 count > 1 才挂手势，导致那一页完全触发不了长按）。
                                if (count > 0) {
                                    Modifier.pointerInput(cellIndex, count) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingCell = cellIndex
                                                settlingCell = -1
                                                dragOffset.value = Offset.Zero
                                                glowOn = true
                                                updateGlowCenter(cellIndex)
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                                                // 长按进拖拽的同时切到编辑态（左上角 + / 红色减号）
                                                currentOnLongDragStart?.invoke()
                                            },
                                            onDrag = { change, delta ->
                                                change.consume()
                                                dragOffset.value += delta
                                                val from = order.indexOf(cellIndex)
                                                if (from >= 0) {
                                                    val origin = slotOrigin(from)
                                                    val offset = dragOffset.value
                                                    val finger = Offset(
                                                        origin.x + offset.x,
                                                        origin.y + offset.y,
                                                    )
                                                    val col = ((finger.x + cellPx / 2f) / stepPx)
                                                        .roundToInt().coerceIn(0, targetColumns - 1)
                                                    val row = ((finger.y + cellPx / 2f) / stepPx)
                                                        .roundToInt().coerceAtLeast(0)
                                                    val to = (row * targetColumns + col)
                                                        .coerceIn(0, order.lastIndex)
                                                    if (to != from) {
                                                        order.removeAt(from)
                                                        order.add(to, cellIndex)
                                                        val newOrigin = slotOrigin(order.indexOf(cellIndex))
                                                        // 换位后位移要按新槽位重算，否则卡片会跳一下
                                                        dragOffset.value = Offset(
                                                            finger.x - newOrigin.x,
                                                            finger.y - newOrigin.y,
                                                        )
                                                        haptics.performHapticFeedback(
                                                            HapticFeedbackType.TextHandleMove
                                                        )

                                                    }
                                                }
                                                // 换位后槽位已变，光晕要跟着新槽位重算
                                                updateGlowCenter(cellIndex)
                                            },
                                            // 松手 / 被抢走都走吸附：手一松卡片顺着 spring 滑进格子
                                            onDragEnd = { settleAt(cellIndex) },
                                            onDragCancel = { settleAt(cellIndex) },
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        // 编辑态的红色减号与第一格坐标上报统一收在网格里，四个 tab 不再各写一份
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { c ->
                                    if (slot == 0) {
                                        val pos = c.positionInWindow()
                                        currentOnFirstCellBounds(
                                            Rect(pos.x, pos.y, pos.x + c.size.width, pos.y + c.size.height)
                                        )
                                    }
                                },
                        ) {
                            cells[cellIndex]()
                            val id = cellIds.getOrNull(cellIndex)
                            // quiz 这类「不可删」小部件不给红点：2026-11-13 用户口径
                            // 「使用常识测试……不允许删掉，只有完成了之后自动爆炸消失」
                            if (currentOnRemoveCell != null) {
                                // 2026-12-05 用户「删除按钮加入中心缩放动画，退出时也要有，
                                // 和出现的正相反」：常驻组合 + AnimatedVisibility 中心缩放，
                                // 进入编辑态 scale 0→1，退出 1→0（默认 TransformOrigin.Center）。
                                val removableByHost = id != null && (currentCanRemoveCell?.invoke(id) ?: true)
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = editing && allowRemove && id != null &&
                                        removableByHost &&
                                        !mineWidgetUndeletableIds.contains(mineWidgetBaseId(id)),
                                    enter = androidx.compose.animation.scaleIn(
                                        initialScale = 0f,
                                        animationSpec = androidx.compose.animation.core.tween(220),
                                    ),
                                    exit = androidx.compose.animation.scaleOut(
                                        targetScale = 0f,
                                        animationSpec = androidx.compose.animation.core.tween(220),
                                    ),
                                    modifier = Modifier.align(Alignment.TopEnd),
                                ) {
                                    MineWidgetRemoveBadge(
                                        onClick = {
                                            // 只是交给宿主弹确认窗；真正的爆散与删除在确认后走 burstRemoveId
                                            id?.let { currentOnRemoveCell?.invoke(it) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { measurables, constraints ->
        // cellPxInt / gapPxInt 与组合期用的是同一份取整结果，这里不再各算一次
        val placeables = measurables.map { it.measure(Constraints.fixed(cellPxInt, cellPxInt)) }
        val rowCount = if (placeables.isEmpty()) 0 else (placeables.size + targetColumns - 1) / targetColumns
        layout(constraints.maxWidth, rowCount * cellPxInt + (rowCount - 1) * gapPxInt) {
            placeables.forEachIndexed { index, placeable ->
                placeable.place(
                    gridInsetPx + (index % targetColumns) * (cellPxInt + gapPxInt),
                    (index / targetColumns) * (cellPxInt + gapPxInt)
                )
            }
        }
    }
}

/**
 * 把「slot -> 旧 cell 下标」的顺序表按 id 迁移到新的 cell 列表上。
 *
 * 删除/新增都会让下标整体位移，若按下标重建顺序就等于把用户拖出来的相对顺序丢掉。
 * 规则：旧顺序里还活着的 id 按原相对顺序占位，新来的 id 按默认顺序补在后面。
 */
internal fun remapMineWidgetOrder(
    previousIds: List<String>,
    cellIds: List<String>,
    previousOrder: List<Int>,
): List<Int> {
    val result = ArrayList<Int>(cellIds.size)
    previousOrder.forEach { oldIndex ->
        val id = previousIds.getOrNull(oldIndex) ?: return@forEach
        val newIndex = cellIds.indexOf(id)
        if (newIndex >= 0 && !result.contains(newIndex)) result.add(newIndex)
    }
    cellIds.indices.forEach { if (!result.contains(it)) result.add(it) }
    return result
}

/** 小部件按压缩到的比例（对齐 Melox 首页歌单卡 miuix `SinkFeedback` 的默认 0.94）。 */
private const val MineWidgetSinkScale = 0.94f

/**
 * 按压复位后的抑制窗口（ms）：见 `widgetPressSink` 里的 mutedUntil。
 *
 * 复位（点开卡片 / 一镜到底返回落地）后这段时间内收到的 Press 一律忽略，覆盖"指针还没抬起、
 * 事件被重新命中到卡片上"的那一下。260ms 与 Melox 按下回弹的时长同量级，肉眼无感。
 */
private const val MineWidgetPressMuteMillis = 260L

/**
 * 一镜到底落地后的抑制窗口（ms）：见 [MineWidgetPressGate.syncMorphTarget]。
 *
 * 浮层被移除那一帧 hit path 变化，指针还在屏幕上时 Compose 会补发一次 down，卡片会从 1f
 * 缩到 ~0.977 再弹回（2026-11-15 用户反馈「卡片的左边和顶部被裁掉了一点」）。补发的 down
 * 只会落在浮层移除后的第一两个输入帧里，220ms 足够覆盖，也不会拖慢落地后的正常点击。
 */
private const val MineWidgetPressLandingMuteMillis = 220L

/**
 * 等按压回弹播完的上限（ms）。
 *
 * `spring(dampingRatio = 0.8f, stiffness = 600f)` 从 0.94 回到 1f 约 270ms；快点时还会先
 * 把下沉补完（见 [widgetPressSink]），所以留一点余量。超过这个时长基本就是 Release 丢了，
 * 由宿主兜底复位，不再干等。
 */
private const val MineWidgetPressSettleTimeoutMillis = 460L

/**
 * 小部件按压回弹的完成信号（宿主与格子里的 [widgetPressSink] 之间共享）。
 *
 * 2026-11-15 用户口径「改成回弹动画完成再展开吧，这样就不用拖到后面才复位了」：
 * 点击卡片不再当场导航，而是先等这一次按压的 spring 回弹整段播完（缩放回到 1f），
 * 再抽开一镜到底 / 打开子页面。于是卡片被抽走的那一刻本来就在正常比例，
 * 不需要「返回落地时再补一次复位」。
 *
 * 在 Press 上登记而不是松手才登记：点击回调和 pressable 的 Release 谁先被处理没有保证，
 * 但没有 Press 就不会有 Release，按下即登记可以保证"点击那一刻一定有等待目标"。
 */
internal class MineWidgetPressGate {
    /** 这一次按压的回弹：按下时创建，回弹播完 / 手势被取消时完成。 */
    private var pendingSettle: CompletableDeferred<Unit>? = null

    /** 抑制窗口（绝对时间戳）：这段时间内收到的 Press 不算按压，见 [syncMorphTarget]。 */
    private var mutedUntilMillis = 0L

    /** 上一次同步的形变目标：只用来判断"刚落地"那一次跳变。 */
    private var lastMorphTarget: MineWidgetMorphTarget? = null
    private var lastMorphTargetSynced = false

    /**
     * 跟随一镜到底状态挂抑制窗口（**必须在组合期同步调用**）。
     *
     * - 浮层打开期间：一直抑制（卡片本来就被抽走/盖住了）；
     * - 刚落地（非 null → null）那一帧：再开 [MineWidgetPressLandingMuteMillis] 的窗口，
     *   把 hit path 变化补发的那一次 down 吃掉，卡片落地后不会先缩一点点再弹回。
     *
     * 写的是普通字段、不走 snapshot：组合期写入即生效，不需要等 LaunchedEffect 调度
     *（以前就是慢了这一拍，补发的 down 抢先到达）。
     */
    fun syncMorphTarget(target: MineWidgetMorphTarget?) {
        if (lastMorphTargetSynced && lastMorphTarget == target) return
        val landed = lastMorphTargetSynced && lastMorphTarget != null && target == null
        lastMorphTarget = target
        lastMorphTargetSynced = true
        when {
            target != null -> mutedUntilMillis = System.currentTimeMillis() + 10_000L
            landed -> mutedUntilMillis = System.currentTimeMillis() + MineWidgetPressLandingMuteMillis
        }
    }

    /** 当前是否处在抑制窗口内（[widgetPressSink] 收到 Press 时判一次即可）。 */
    val isMuted: Boolean
        get() = System.currentTimeMillis() < mutedUntilMillis

    /**
     * 当前格子的按压缩放（0.94 → 1f 回弹中；未按下时 1f）。
     *
     * 由 [widgetPressSink] 的 graphicsLayer 块在绘制期写入（普通字段，不进 snapshot）。
     * 用途：2026-12-22 用户口径「展开动画不要等按压结束才进行，要直接进行」——
     * 不等回弹就要在**按下缩放中**量卡片矩形，而 `positionInWindow()` 含祖先变换，
     * 直接量到的矩形带下沉量（MGAide 正是为了避开它才等回弹）。宿主读这个值做逆变换
     * 还原未缩放口径（见 `MineContent.gatedOpen`）。
     */
    @Volatile
    var sinkScale: Float = 1f
        private set

    /** 回写当前缩放（仅 [widgetPressSink] 调用）。 */
    fun reportSinkScale(scale: Float) {
        sinkScale = scale
    }

    /** 按下：登记本次回弹（上一次若没正常结束就直接放行，不让点击干等）。 */
    fun onPressDown() {
        pendingSettle?.complete(Unit)
        pendingSettle = CompletableDeferred()
    }

    /** 回弹播完（或手势被取消）：放行所有等待中的点击。 */
    fun onPressSettled() {
        pendingSettle?.complete(Unit)
        pendingSettle = null
    }

    /**
     * 等这一次按压的回弹播完。
     *
     * @return true = 已经回到 1f（或本来就没有按压）；false = 等待超时（Release 丢了，需要兜底）。
     */
    suspend fun awaitPressSettled(): Boolean {
        val settle = pendingSettle ?: return true
        return withTimeoutOrNull(MineWidgetPressSettleTimeoutMillis) { settle.await() } != null
    }
}

/**
 * 小部件卡统一按压反馈：**照搬 Melox 首页歌单卡（PlaylistGridItem / PageCard）的
 * `PressFeedbackType.Sink`**，2026-11-13 用户口径「参考 melox 的首页按压歌单的按压反馈，
 * 按压的动画、展示逻辑」。
 *
 * 与 miuix `SinkFeedback` 逐项对齐：
 * - 缩放 0.94，**按下与回弹共用同一条 `spring(dampingRatio = 0.8f, stiffness = 600f)`**；
 *   阻尼比 < 1 所以松手有一点点过冲回弹，不是 tween 线性回位；
 * - `pressable(delay = null)`：按下瞬间就开始下沉，不套 miuix 默认的 150ms 点击延迟
 *   （默认延迟在快速滑动列表时会被取消，观感就是"点了没反应"）；
 * - **只有缩放**：indication = null（无水波纹 / 无按压蒙层），也没有 alpha、阴影、位移；
 * - 手指滑出或事件被列表消费 → `PressInteraction.Cancel` → 立刻回弹，不留下按住态。
 *
 * 唯一的自定义：快速点击时先把下沉补完再回弹（用户当天早些时候明确要求
 * 「点击小组件无论快慢都请触发按压回弹」）。仍用同一条 spring，不改变观感曲线。
 *
 * 放在格子外层而不是每张卡内部：卡片自带的 clickable 只在自己那层，
 * 有几张卡（收藏等）的点击层是透明 overlay，作用于它只会缩放一层空气。
 * interactionSource 自己持有，由 pressable 检测按压、这里订阅同一份事件流驱动缩放。
 */
internal fun Modifier.widgetPressSink(
    enabled: Boolean = true,
    /**
     * 复位刻度：值一变就把缩放**瞬时**拉回 1f（snapTo，不走 spring）。
     *
     * 2026-11-13 用户口径「进入子页面后小组件保持了下沉的效果，返回时会看到小组件从小
     * 闪现变成正常大小」：点击卡片会立刻导航，指针手势在导航那一刻被中断，
     * `pressable` 的 Release/Cancel 未必还能送达，缩放就停在 0.94；
     * 回到页面后才补上回弹，看起来就是"从小变大闪一下"。
     * 宿主在卡片点击时递增这个刻度，所有格子当场归位，返回时就是正常大小。
     */
    resetKey: Any? = null,
    /**
     * 回弹完成信号：按下时登记、缩放回到 1f 时放行（见 [MineWidgetPressGate]）。
     *
     * 2026-11-15 用户口径「改成回弹动画完成再展开吧，这样就不用拖到后面才复位了」：
     * 宿主点击卡片后先等这里放行，再抽开一镜到底 —— 卡片被抽走时就在正常比例。
     */
    gate: MineWidgetPressGate? = null,
): Modifier =
    if (!enabled) this else composed {
        val interactionSource = remember { MutableInteractionSource() }
        val sinkScale = remember { Animatable(1f) }
        val sinkSpec = remember { spring<Float>(dampingRatio = 0.8f, stiffness = 600f) }
        // 复位之后的短暂抑制窗口（绝对时间戳，只在协程里读写）：
        // 一镜到底收起（返回落地）那一帧，指针事件会从形变浮层重新命中到下层卡片 —— 手指
        // 通常还没抬起，Compose 会为新命中的节点补发一次 down，pressable 就当成一次按压。
        // 主抑制窗口由宿主的 gate 在**组合期同步**挂上（见 MineWidgetPressGate.syncMorphTarget，
        // 放在 LaunchedEffect 里会慢一拍，补发的 down 抢先到达）；这里这一份是 resetKey 兜底复位
        // 时的同一道保险。
        val mutedUntil = remember { mutableLongStateOf(0L) }
        // resetKey 作为 key：刻度一变就把整条 effect 重启，重启第一帧先把缩放瞬时归 1，
        // 再重新订阅指针事件。这样既保证「点开子页面后不再停在 0.94」，
        // 又不会出现"另一个协程 snapTo 打断正在跑的回弹"导致订阅被取消的问题。
        LaunchedEffect(interactionSource, resetKey) {
            if (sinkScale.value != 1f) sinkScale.snapTo(1f)
            mutedUntil.longValue = System.currentTimeMillis() + MineWidgetPressMuteMillis
            // 被抑制窗口吃掉的那一次按下：它的 Release 也必须一起忽略。否则"按住超过窗口
            // 时长再松手"会走 Release 分支（先补沉到 0.94 再回弹），又冒出一次没按过的下沉。
            var mutedPress = false
            interactionSource.interactions.collect { interaction ->
                val muted = System.currentTimeMillis() < mutedUntil.longValue ||
                    gate?.isMuted == true
                when (interaction) {
                    is PressInteraction.Press -> {
                        if (muted) {
                            mutedPress = true
                            // 抑制窗口之前就已经开始下沉的那一次（窗口慢了一帧）：直接归 1，
                            // 否则它会一直挂着，等窗口结束后才露出下沉比例
                            if (sinkScale.value != 1f) sinkScale.snapTo(1f)
                        } else {
                            // 先在按下这一刻登记（Release 可能比点击回调晚被处理）
                            gate?.onPressDown()
                            sinkScale.animateTo(
                                targetValue = MineWidgetSinkScale,
                                animationSpec = sinkSpec,
                            )
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        if (mutedPress || muted) {
                            mutedPress = false
                            // 被抑制的那次按下如果已经把缩放带下去了，这里一并归 1
                            if (sinkScale.value != 1f) sinkScale.snapTo(1f)
                            gate?.onPressSettled()
                            return@collect
                        }
                        // 回弹到位就把点击放行；被打断（effect 重启/协程取消）也放行，
                        // 免得宿主白等一个超时。
                        try {
                            // 快点：下沉只走了一部分，先补完再回弹，保证任何速度都有按压反馈
                            if (sinkScale.value > MineWidgetSinkScale + 0.001f) {
                                sinkScale.animateTo(
                                    targetValue = MineWidgetSinkScale,
                                    animationSpec = sinkSpec,
                                )
                            }
                            sinkScale.animateTo(targetValue = 1f, animationSpec = sinkSpec)
                        } finally {
                            gate?.onPressSettled()
                        }
                    }
                }
            }
        }
        pressable(interactionSource = interactionSource, indication = null, delay = null)
            .graphicsLayer {
                // 抑制窗口内一律按 1f 画（普通字段，绘制期读，不进 snapshot）：
                // 一镜到底落地之后，卡片必须是原尺寸 —— 哪怕有补发的 down 抢先落进来，
                // 也不能在落地那一帧露出「左/上少一截」的下沉比例。
                val scale = if (gate?.isMuted == true) 1f else sinkScale.value
                scaleX = scale
                scaleY = scale
                // 回写给宿主：不等回弹直接展开时，用它把量到的窗口矩形逆变换回未缩放口径
                gate?.reportSinkScale(scale)
            }
    }

// 网格单元格：当父网格分配的槽位变化（行/列重排）时，内容从旧槽位平滑滑到新槽位；
// 拖动中的卡片不参与槽位滑动，直接按拖动位移跟手。
// slotPx / cellSizePx 都由父网格按「取整后的像素」传进来，这里不再做 dp→px 换算，
// 保证卡片实际摆放位置与父网格的 place、拖动命中测试逐像素一致。
@Composable
private fun AnimatedGridCell(
    slotPx: IntOffset,
    cellSizePx: Int,
    /**
     * 等飞行卡落地的透明占位（见 [MineAdaptiveWidgetGrid] 的 pendingRevealId）。
     *
     * true 时整格只占位不绘制、也不接手势 —— 旧卡照常让位，落点这块是空的；
     * 飞行卡落地那一帧置 false，卡片当场显形（尺寸位置一致，看不出切换）。
     */
    awaitingReveal: Boolean = false,
    isDragging: Boolean = false,
    /**
     * 拖动位移的取值器（**不要**改成直接传 Offset）。
     *
     * 2026-11-14 用户口径「优化小部件拖动帧率」：拖动时位移每一帧都在变，若以参数形式
     * 传进来，网格与所有格子每帧重组 + 重测；传取值器则只在 `graphicsLayer` 的绘制期读，
     * 一帧只更新被拖那一层的位移，其余内容完全不动。
     */
    dragOffsetProvider: () -> Offset = { Offset.Zero },
    /** 落地涟漪的触发刻度：变化即按「到 [rippleCenterPx] 的距离」延迟弹一下（仅添加时递增）。 */
    rippleToken: Int = 0,
    rippleCenterPx: Offset = Offset.Zero,
    /** 正在被删除爆散：卡片先缩灭（数据要等碎屑散尽才删），碎屑不会从完好的卡上冒出来。 */
    vanishing: Boolean = false,
    /** 按压态复位刻度：变化即把下层卡的缩放瞬时归 1（见 widgetPressSink 的 resetKey）。 */
    pressResetKey: Any? = null,
    /** 按压回弹的完成信号（宿主点击后等它播完再展开，见 [MineWidgetPressGate]）。 */
    pressGate: MineWidgetPressGate? = null,
    // 切页由外层整页 Layout 平移负责，单元格内部不再挂任何切页动画
    // （2026-11-13 用户口径「加入太多多余的动画了，一整个分类一起滑」）
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // 用普通 state 而不是 Animatable：槽位突变时必须在同一帧的组合期就把反向位移写进去，
    // 否则 place 会先用 0 偏移画一帧新位置 —— 表现就是「先闪到新位置，再从原位平移过去」
    // （2026-11-10 用户反馈：和左上角第一张交换时的避让动画不自然）
    var animOffset by remember { mutableStateOf(IntOffset.Zero) }
    var lastSlotPx by remember { mutableStateOf(IntOffset.Zero) }
    var hasLastSlot by remember { mutableStateOf(false) }

    if (!hasLastSlot) {
        hasLastSlot = true
        lastSlotPx = slotPx
        animOffset = IntOffset.Zero
    } else if (isDragging) {
        // 拖动中：直接跟手，不做槽位补间（否则会和 dragOffset 叠加导致抖动）
        lastSlotPx = slotPx
        animOffset = IntOffset.Zero
    } else if (lastSlotPx != slotPx) {
        // 被让位：同帧先把卡片按回旧槽位，再由下面的协程滑到新槽位
        animOffset = lastSlotPx - slotPx
        lastSlotPx = slotPx
    }

    LaunchedEffect(slotPx, isDragging) {
        if (animOffset == IntOffset.Zero) return@LaunchedEffect
        animate(
            typeConverter = IntOffset.VectorConverter,
            initialValue = animOffset,
            targetValue = IntOffset.Zero,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
        ) { value, _ -> animOffset = value }
    }

    // 落地涟漪（最初版拖放手感，2026-11-12 起改为「添加专属」）：
    // 离落点越远弹得越晚（每 px 0.3ms、封顶 400ms，扣掉 0.6 个卡宽的死区），
    // 幅度 1.08 @ 80ms、再 320ms 收回 1f —— 周围卡片因此是「被落点震了一下」的联动感，
    // 而不是各自原地抖。单纯拖动换位不递增 token，所以完全没有这个效果。
    val rippleScale = remember { Animatable(1f) }
    // 首次组合要忽略当前刻度：token 是网格级的、切页不重置，新页的卡片一进场就照着
    // 上一轮的 token 弹一次 —— 表现就是「切页后莫名多一下和添加一样的涟漪」
    // （2026-11-13 用户反馈）。
    val rippleTokenAtStart = remember { rippleToken }
    LaunchedEffect(rippleToken) {
        if (rippleToken == rippleTokenAtStart) return@LaunchedEffect
        val centerPx = Offset(
            slotPx.x + cellSizePx / 2f,
            slotPx.y + cellSizePx / 2f,
        )
        val dist = (centerPx - rippleCenterPx).getDistance()
        val delayMs = ((dist - cellSizePx * 0.6f) * 0.3f).coerceIn(0f, 400f)
        delay(delayMs.toLong())
        rippleScale.snapTo(1f)
        rippleScale.animateTo(1.08f, tween(durationMillis = 80, easing = FastOutSlowInEasing))
        rippleScale.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }

    // 删除先把卡塌掉：130ms 缩灭，之后一直是透明的，等碎屑散尽由宿主删数据。
    // 用 Animatable 而不是 animateFloatAsState，是为了第一帧就锁在 1f 再往下走，
    // 不会因为初始值推断出一次多余的淡入。
    val vanishAlpha = remember { Animatable(1f) }
    LaunchedEffect(vanishing) {
        if (vanishing) {
            vanishAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing),
            )
        }
    }

    // 切页不做任何单元格动画：外层整页 Layout 平移，这里只保留拖动、涟漪、删除塌陷。
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .size(with(LocalDensity.current) { cellSizePx.toDp() })
                    // 等飞行卡落地的占位：整格不绘制、也不接手势（落点这块空着等卡片落下）
                    .alpha(if (awaitingReveal) 0f else 1f)
                    // 拖动中的卡不给下沉反馈（抬起时是 lift，不是 press）
                    .widgetPressSink(!isDragging && !awaitingReveal, pressResetKey, gate = pressGate)
                    .graphicsLayer {
                        // 只做位移，不改材质：不放大、不加阴影、不叠高光
                        // （2026-11-10 用户口径"移动时，被移动的卡片本身的材质不需要发生变化"）
                        // 位移在这里（绘制期）取值，拖动因此不引起任何重组/重测
                        val drag = dragOffsetProvider()
                        translationX = drag.x
                        translationY = drag.y
                        // 删除时塌掉：淡出的同时轻微收一点，像被碎屑带走了
                        val v = vanishAlpha.value
                        alpha = v
                        val s = rippleScale.value * (0.92f + 0.08f * v)
                        scaleX = s
                        scaleY = s
                    }
            ) {
                content()
            }
        }
    ) { measurables, _ ->
        val placeable = measurables.first().measure(Constraints.fixed(cellSizePx, cellSizePx))
        layout(cellSizePx, cellSizePx) {
            placeable.place(animOffset.x, animOffset.y)
        }
    }
}

/** 一次添加/删除爆散里的单颗粒子（方向向量 + 距离/半径/延迟，全部以 px 计）。 */
private class WidgetBurstParticle(
    val dx: Float,
    val dy: Float,
    val dist: Float,
    val radius: Float,
    val delay: Float,
    /** 取色槽位：从「被删卡片身上采到的那组颜色」里挑一种（槽位是固定的，颜色表长度可变）。 */
    val colorSlot: Int,
)

/** 一次删除爆散的时长（ms）：粒子按这个时长线性推进，数据删除也等它散完。 */
private const val MineWidgetBurstDurationMs = 460

/** 删除振动的单次时长（ms）：要「短而脆」的一下，长了会变成拖沓的嗡嗡声。 */
private const val MineWidgetRemoveVibrateMs = 22L

/** 删除振动的振幅（0..255）：短促但明确，弱一点容易被当成没振。 */
private const val MineWidgetRemoveVibrateAmplitude = 170

/**
 * 删除小部件时的一下系统振动（2026-11-13 用户口径「小部件删除时加入系统震动效果」）。
 *
 * 走系统 Vibrator 而不是 Compose 的 HapticFeedbackType：后者在部分 ROM 上被映射成极轻的
 * 触感反馈（甚至无效果），而这里要的是能明确感知的一下。VIBRATE 权限清单里早已声明，
 * 主色选择的 EFFECT_TICK 也是同一路实现。取不到马达或设备不支持时静默跳过，不打断动画。
 */
private fun performWidgetRemoveVibrate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    if (vibrator == null || !vibrator.hasVibrator()) return
    runCatching {
        val amplitude = if (vibrator.hasAmplitudeControl()) {
            MineWidgetRemoveVibrateAmplitude
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vibrator.vibrate(
            VibrationEffect.createOneShot(MineWidgetRemoveVibrateMs, amplitude),
        )
    }
}

/** 在「我的」页面预载样本，用于常识测试完成后自动移除卡片的提示音。 */
internal object WidgetRemoveSound {
    private var pool: SoundPool? = null
    private var soundId = 0

    /** 进页面就解码完，别等第一次按下删除才开始 load。 */
    @Synchronized
    fun preload(context: Context) {
        if (pool != null) return
        val sp = runCatching {
            SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
        }.getOrNull() ?: return
        sp.setOnLoadCompleteListener { _, _, status ->
            // 只按 status 判，不比对 id：load 的返回值要等调用返回才拿得到，而 7KB 的
            // 样本可能在赋值之前就回调完成 —— 按 id 比对会永久错过，于是 play 一直
            // 走「等解码完再响」那条路，这就是「音效出现太慢」的真因。
            // 这个池只装一个样本，status 足够。
            if (status != 0) return@setOnLoadCompleteListener
            // 预热：0 音量放一次，让混音器把这条流建起来。第一次 play 最慢的就是
            // 建 AudioTrack 那一步，预热掉之后真正删除时几乎是立刻出声（听不见）。
            runCatching { sp.play(soundId, 0f, 0f, 1, 0, 1f) }
        }
        soundId = runCatching { sp.load(context.applicationContext, R.raw.weight_ex, 1) }.getOrDefault(0)
        pool = sp
    }

    fun play(context: Context) {
        preload(context)
        val sp = pool ?: return
        if (soundId == 0) return
        // 不再等 loaded：SoundPool 对尚未解码完的 id 只返回 0、不抛异常，
        // 而拦下来等解码才是「响得慢」的来源。进页面已 preload，实际不会走到这。
        runCatching { sp.play(soundId, 1f, 1f, 1, 0, 1f) }
    }
}

/**
 * 生成一撮碎屑：方向铺满 360°，距离/大小各自抖动。
 *
 * 2026-11-12 用户口径「粒子没有视频里多」——参考视频里是一把细沙炸开：
 * 颗数极多、单颗极小、铺得很开（约 1.5 个卡宽），其中夹着少量稍大的碎屑。
 * 因此颗数 44 → 170，半径整体缩一档，大颗只占一成多。
 *
 * 2026-11-13 用户口径「只需要粒子效果，帮我加多一些粒子」：170 → 260，
 * 距离上限略放（1.42 → 1.55 个卡宽），颗粒数上去了也不会挤成一团。
 */
private fun generateWidgetBurstParticles(cellPx: Float): List<WidgetBurstParticle> {
    val rnd = Random.Default
    return List(260) {
        val angle = rnd.nextFloat() * 2f * PI.toFloat()
        val big = rnd.nextFloat() < 0.12f
        WidgetBurstParticle(
            dx = cos(angle),
            dy = sin(angle),
            dist = cellPx * (0.22f + rnd.nextFloat() * 1.55f),
            radius = if (big) {
                cellPx * (0.010f + rnd.nextFloat() * 0.007f)
            } else {
                cellPx * (0.0026f + rnd.nextFloat() * 0.005f)
            },
            // 延迟窗很窄：碎屑是同一瞬间炸开的，不是一颗颗排队往外飞
            delay = rnd.nextFloat() * 0.12f,
            // 颜色槽位：固定一个下标，绘制时对「采样色表长度」取模
            colorSlot = rnd.nextInt(0, 1 shl 16),
        )
    }
}

/**
 * 画一次爆散（progress 0f → 1f，约 460ms）：碎屑按各自延迟以 easeOutQuart 飞出、
 * **一路保持实色**、靠缩小收尾。
 *
 * 2026-11-13 用户口径「小部件删除的粒子本身不要半透明，要实色」：原先每颗粒子有随机
 * alpha（0.30~1.0）再叠 (1-t)^1.5 的淡出，整撮碎屑看起来是一团半透明的雾；现在颜色
 * 一律压到 alpha=1f，退场改由半径衰减负责。
 *
 * 2026-11-13 用户口径「删除时有时候会看到一个圈扩散开来……我只需要粒子效果」：
 * 中心那圈空心环（0~34% 外扩 + 收细线宽）整段删掉了，现在只有碎屑。
 *
 * [colors] 是「被删那张卡片身上采到的颜色」（见 [sampleWidgetColors]），每颗粒子按自己的
 * 槽位挑一种；[colors] 为空时退回 [fallbackColor]（主题色），保证任何情况下都能看见碎屑。
 */
private fun DrawScope.drawWidgetBurst(
    center: Offset,
    particles: List<WidgetBurstParticle>,
    progress: Float,
    colors: List<Color>,
    fallbackColor: Color,
) {
    if (particles.isEmpty()) return
    // 采样色可能自带半透明（卡片有 alpha 的图层），这里统一压成实色
    fun colorOf(slot: Int): Color =
        (if (colors.isEmpty()) fallbackColor else colors[slot % colors.size]).copy(alpha = 1f)

    particles.forEach { p ->
        val t = ((progress - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
        if (t <= 0f) return@forEach
        // easeOutQuart：起步就窜出去、再慢慢停住（视频里的碎屑是"炸开"而不是匀速飘）
        val ease = 1f - (1f - t).pow(4f)
        // 实色粒子：颜色不带任何 alpha，生命周期靠半径缩到看不见，而不是淡出
        val shrink = (1f - t).pow(0.7f)
        if (shrink <= 0.03f) return@forEach
        drawCircle(
            color = colorOf(p.colorSlot),
            radius = p.radius * shrink,
            center = Offset(
                center.x + p.dx * p.dist * ease,
                center.y + p.dy * p.dist * ease,
            ),
        )
    }
}

/**
 * 从网格的录制层里采出「被删那一格」身上的颜色（2026-11-13 用户口径「长按删除小部件的颗粒
 * 颜色要从小部件身上取色」）。
 *
 * 做法：在 [origin] 起、[cellPx] 见方的区域里按 6×6 的点阵采样，跳过透明像素（圆角外那点
 * 空白），再按 5 bit 量化去重 —— 同一块底色不会把 170 颗粒子刷成一个颜色，卡片上的图标/
 * 文字色也会被带进来。取不到（layer 还没录过、draw 没发生、低版本不支持）返回空列表，
 * 由调用方退回主题色。
 */
private suspend fun sampleWidgetColors(
    layer: GraphicsLayer,
    origin: Offset,
    cellPx: Int,
): List<Color> {
    if (cellPx <= 0) return emptyList()
    val source = runCatching { layer.toImageBitmap().asAndroidBitmap() }.getOrNull()
        ?: return emptyList()
    if (source.width <= 0 || source.height <= 0) return emptyList()
    // 硬件位图不支持 getPixel：先拷一份软件位图（正常情况下 layer 本来就是 ARGB_8888，走不到这里）
    val bitmap = if (source.config == Bitmap.Config.HARDWARE) {
        runCatching { source.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return emptyList()
    } else {
        source
    }
    val steps = 6
    val inset = cellPx * 0.14f
    val span = cellPx - inset * 2f
    val seen = HashSet<Int>()
    val out = ArrayList<Color>(steps * steps)
    for (row in 0 until steps) {
        for (col in 0 until steps) {
            val x = (origin.x + inset + span * (col + 0.5f) / steps).roundToInt()
            val y = (origin.y + inset + span * (row + 0.5f) / steps).roundToInt()
            if (x < 0 || y < 0 || x >= bitmap.width || y >= bitmap.height) continue
            val argb = runCatching { bitmap.getPixel(x, y) }.getOrDefault(0)
            // 圆角外是透明像素（alpha 很低），采进去会把碎屑刷成灰白
            if ((argb ushr 24) and 0xFF < 0xC0) continue
            // 5 bit 量化去重（每通道 8 档），相邻两档视为同一种颜色
            val q = ((argb ushr 19) and 0x1F shl 10) or
                ((argb ushr 11) and 0x1F shl 5) or
                ((argb ushr 3) and 0x1F)
            if (!seen.add(q)) continue
            // 采样点可能落在带 alpha 的图层上（0xC0~0xFF），色表本身也统一成实色
            out += Color(argb).copy(alpha = 1f)
        }
    }
    runCatching { bitmap.recycle() }
    return out
}


@Composable
private fun MineWidgetRemoveBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .offset(x = 2.dp, y = (-2).dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(Color(0xFFE5484D))
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 11.dp, height = 2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Color.White),
        )
    }
}

/** 移除小部件确认弹窗：沿用项目内 TownCoin 那套 WindowDialog（已接预测性返回）。 */
@Composable
internal fun MineWidgetRemoveDialog(
    show: Boolean,
    widgetTitle: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    /**
     * 2026-12-15：删除歌单走的文案（用户口径「这里的删除则不同于主页的移除，这里是直接删除歌单」）。
     * true 时标题/说明/确认按钮换成「删除歌单」，而不是「移除小部件」。
     */
    deletePlaylist: Boolean = false,
) {
    MgaideWindowDialog(
        show = show,
        title = if (deletePlaylist) {
            tr("删除歌单「$widgetTitle」？", ja = "プレイリスト「$widgetTitle」を削除しますか？", en = "Delete playlist \"$widgetTitle\"?", hk = "刪除歌單「$widgetTitle」？")
        } else {
            tr("移除「$widgetTitle」小部件？", ja = "「$widgetTitle」ウィジェットを削除しますか？", en = "Remove \"$widgetTitle\" widget?", hk = "移除「$widgetTitle」小部件？")
        },
        summary = if (deletePlaylist) {
            tr("删除后不可恢复", ja = "削除すると元に戻せません", en = "This cannot be undone", hk = "刪除後不能復原")
        } else {
            tr("移除此小部件不会删除任何数据", ja = "削除してもデータは失われません", en = "Removing it does not delete any data", hk = "移除呢個小部件唔會刪除任何數據")
        },
        onDismissRequest = onDismissRequest,
    ) {
        // 预测性返回：手势跟手缩放弹窗，松手确认才真正关闭
        WindowNavigationEventBridge()
        WindowDialogBackGate { onDismissRequest() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MgDialogTextButton(
                text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                onClick = onDismissRequest,
                modifier = Modifier.weight(1f),
            )
            MgDialogTextButton(
                text = if (deletePlaylist) {
                        tr("删除", ja = "削除", en = "Delete", hk = "刪除")
                    } else {
                        tr("移除", ja = "削除", en = "Remove", hk = "移除")
                    },
                modifier = Modifier.weight(1f),
                onClick = onConfirm,
                role = GlassDialogButtonRole.Primary,
            )
        }
    }
}

/** 虚线描边 + miuix 加号的小部件添加位（空表时的唯一入口）。 */
@Composable
internal fun MineWidgetAddCell(onClick: () -> Unit, enabled: Boolean = true) {
    val strokeColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
        .copy(alpha = if (enabled) 0.55f else 0.28f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MineWidgetCardShape)
            .then(
                if (enabled) {
                    Modifier
                        .widgetPressSink()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                }
            )
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                val radius = MineWidgetCardRadius.toPx()
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = stroke / 2f,
                            top = stroke / 2f,
                            right = size.width - stroke / 2f,
                            bottom = size.height - stroke / 2f,
                            radiusX = radius,
                            radiusY = radius,
                        )
                    )
                }
                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    ),
                )
            },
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
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            } else {
                MiuixTheme.colorScheme.disabledOnSurface
            },
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * 一镜到底打开期间的原位占位（MGAide `MineScreen.kt` 同实现，2026-11-11 用户口径："课程表打开后原位看到没有卡片残留"）。
 *
 * 用 alpha 隐藏而不是"不渲染"：卡片仍然参与测量，网格列数/换行不会在打开的那一帧跳一下。
 */
@Composable
internal fun MineHiddenWhileMorphing(hidden: Boolean, content: @Composable () -> Unit) {
    Box(modifier = Modifier.alpha(if (hidden) 0f else 1f)) { content() }
}

/** 编辑态右上角「完成」胶囊（MGAide `MineScreen.kt` 同实现）：84×40 / r20。 */
@Composable
internal fun MineDoneCapsule(onClick: () -> Unit, modifier: Modifier = Modifier) {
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

/** 编辑态顶栏左上角的「+」胶囊（MGAide `MineScreen.kt` 同实现）：与「完成」同尺寸（84×40 / r20），只显示居中加号。 */
@Composable
internal fun MineAddCapsule(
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
