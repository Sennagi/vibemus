package com.sennagiapp.mgaide.ui.home

// 播放界面宿主（本地播放器版）：从原 HomeNavigation.kt 抽出与播放相关的全部内容。
// 原文件其余部分（左栏 / 小镇捷径 / 首页内嵌浮层开关 / 搜索条目）是在线首页壳，已随掏空删除。

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitFirstDown
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerScrubbing
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.playerSheetPrewarmInputBlocker
import com.sennagiapp.mgaide.ui.components.playback.recordPlayerSheetLayer
import com.sennagiapp.mgaide.ui.components.playback.reportFullPlayerSheetGeometry
import com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.roundToInt

// ─────────────────────────────────────────────────────────────────────────────
// 共享状态：由 NavGraph 创建/提供，首页与各二级页读取。
// 这些符号原本散落在 HomeNavigation.kt，播放器/二级页/横屏底栏组件都依赖它们。
// ─────────────────────────────────────────────────────────────────────────────

/** 侧栏内容避让量。本地播放器不再有左栏，恒为 0 —— 保留符号供 MgSecondaryPage / 横屏底栏编译。 */
val LocalRailContentInset = androidx.compose.runtime.compositionLocalOf { 0.dp }

/** 本页是否「左侧栏在位」。本地播放器恒 false，顶栏紧凑标题照常显示。 */
val LocalRailTitleFollow = androidx.compose.runtime.compositionLocalOf { false }

/**
 * mini 播放器**进入二级页后**下沿距屏幕底边的距离（屏幕底边起算，已含导航条）。
 * 由首页实测写入，NavGraph 统一 provide 给所有路由（二级页的编辑底栏要与之对齐）。
 */
val LocalMiniPlayerBottomOffset = androidx.compose.runtime.compositionLocalOf { 9.dp }

/** [LocalMiniPlayerBottomOffset] 的真值来源，首页写入。 */
val homeMiniPlayerRestingBottom = androidx.compose.runtime.mutableStateOf(9.dp)

/** 左栏状态通道。本地播放器无左栏，恒 null；保留符号供 MgSecondaryPage 等组件编译。 */
val LocalRailState = androidx.compose.runtime.compositionLocalOf<top.yukonga.miuix.kmp.glass.GlassNavigationRailState?> { null }

/**
 * 首页内容区的模糊采样背板（= mini 播放器 / 底栏用的那一块），暴露给 NavGraph 的过渡态合成器。
 * 过渡态与静止态必须采同一块画面，材质才一致（否则玻璃叠玻璃、更糊更不透）。
 */
val homeScreenBlurBackdrop: androidx.compose.runtime.MutableState<top.yukonga.miuix.kmp.blur.LayerBackdrop?> =
    androidx.compose.runtime.mutableStateOf(null)

/** 侧栏占位宽度（本地播放器无左栏，仍保留给可能引用它的组件）。 */
internal val RailFootprintWidth: Dp
    @Composable get() = top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults.Margin +
        top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults.ExpandedWidth

/** 大屏横屏判据（窗口像素：宽 ≥600dp 且宽 > 高）。 */
@Composable
fun rememberIsWideScreenLandscape(): Boolean {
    val containerSize = LocalWindowInfo.current.containerSize
    if (containerSize.width <= 0 || containerSize.height <= 0) return false
    return with(LocalDensity.current) {
        val w = containerSize.width.toDp()
        val h = containerSize.height.toDp()
        w >= 600.dp && w > h
    }
}

/** 「该有左栏」的判据（窗口宽 ≥ 600dp）。 */
@Composable
fun rememberIsRailWideScreen(): Boolean {
    val containerSize = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { containerSize.width.toDp() >= 600.dp }
}

/** 「该按大屏那套排」的统一判据（窗口短边 ≥ 600dp）。 */
@Composable
fun rememberIsWideUi(): Boolean {
    val configuration = LocalConfiguration.current
    return minOf(configuration.screenWidthDp, configuration.screenHeightDp) >= 600
}

/** 手机横屏（实时版，按窗口实际尺寸判）。 */
@Composable
fun rememberIsPhoneLandscapeLive(): Boolean {
    val containerSize = LocalWindowInfo.current.containerSize
    if (containerSize.width <= 0 || containerSize.height <= 0) return false
    return with(LocalDensity.current) {
        val w = containerSize.width.toDp()
        val h = containerSize.height.toDp()
        w > h && minOf(w, h) < 600.dp
    }
}

@Composable
fun rememberIsPhoneLandscape(): Boolean = rememberIsPhoneLandscapeLive()

/** 把内容右侧让位交给页面自己 —— 本 Modifier 不收窄画布，整屏原样测量。 */
@Composable
fun Modifier.railStartInset(inset: () -> Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}

/**
 * 内容让位：把内容按 [inset] 从左侧推入，**但自身仍是全宽**（MGAide `railLayoutInset` 同实现）。
 *
 * 照 Mishka 的 `sidebarStartInset()`：子项按 `constraints.offset(horizontal = -insetPx)` 测量
 * （可用宽减掉 inset），再 `placeRelative(insetPx, 0)` 落位，返回宽度 = 子宽 + inset。
 *
 * 与 `Modifier.padding(start = ...)` 的区别：
 * ① **只测量一次**。padding 会改变子节点的可用宽度 → 内容逐层重排（LazyColumn 的行宽、
 *    折行、图片尺寸全部重算）；这里子节点拿到的宽度本来就含 inset 的削减，落位只是平移。
 * ② 节点自身仍铺满，背景 / 采样背板不被切掉左边一条。
 *
 * [inset] 在**测量阶段**调用，内部只能读已存好的值，不能读 CompositionLocal。
 */
@Composable
fun Modifier.railLayoutInset(inset: () -> Dp): Modifier = layout { measurable, constraints ->
    val maxWidth = constraints.maxWidth
    val insetPx = inset().roundToPx().let {
        if (maxWidth == Constraints.Infinity) it.coerceAtLeast(0)
        else it.coerceIn(0, maxWidth)
    }
    val placeable = measurable.measure(constraints.offset(horizontal = -insetPx))
    layout(placeable.width + insetPx, placeable.height) {
        placeable.placeRelative(insetPx, 0)
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// 播放界面宿主
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 播放界面（NavGraph 层浮层）。
 *
 * 整块按全屏尺寸录制成离屏图层，由 PlayerSheetCompositor 用 scale 变换缩放合成 ——
 * 任何 progress 下比例都自洽。
 *
 * 本函数只负责三件事：
 *   ① 在「预挂载窗口」内让播放界面留在组合树里（它的画面被录进离屏图层）；
 *   ② 静止在两端时原地绘制（drawInPlace），过渡中让位给合成器；
 *   ③ 压暗层与下拉关闭手势。
 */
@Composable
internal fun FullScreenPlayerOverlay(
    state: PlayerSheetTransitionState,
    viewModel: MusicViewModel,
    onOpenMusicActionSheet: () -> Unit = {},
) {
    // 预挂载窗口：目标打开、或过渡尚未归零、或**手指按下预热中**时保持挂载；归零即卸载。
    // 播放界面里有歌词滚动/视频/定时器，常驻代价高（这点与 Melox 的常驻 host 不同），
    // 而卸载点正好落在过渡结束之后，所以视觉上没有缺口。
    // 预热（prewarmed）：手指按下迷你播放器、尚未松手时就提前组合+布局+首录图层，
    // 把这份开销挪出动画第一帧 —— 消除"展开有概率卡一下"。
    // isDragging：上滑刚过 slop 的那一帧 progress 可能还 ≤ STILL_LOW，而此时预热已被
    // 消费事件撤销 —— 旧判据会当场把宿主卸载，下面的 onDispose cancelDrag() 把拖拽状态
    // 清空，手指却还在拖：进度被无主拖走、松手 endDrag 被忽略，过渡就冻在半途
    //（2026-11-17 用户反馈"上滑像断触一样回去、中途撒手滞留半途"）。
    // 手指在拖就必须保持挂载。
    // derivedStateOf 收口：progress 每帧在变，这里只关心布尔翻转。
    val mounted by remember(state) {
        androidx.compose.runtime.derivedStateOf {
            state.fullMounted || state.prewarmed || state.isDragging
        }
    }
    if (!mounted) return

    // 宿主若在拖拽途中被卸载，draggable 的 onCancelPointerInput 只重置检测状态、不回调
    // onDragStopped ⇒ isDragging 残留、progress 悬在未落定窗口，收起后 mini 会变透明壳。
    DisposableEffect(state) {
        onDispose { state.cancelDrag() }
    }

    // 左右翻页（播放界面 ↔ 歌词界面）只在静止铺满时可用，同样用 derivedStateOf 收口，
    // 否则整页会跟着过渡每帧重组。
    val pagerScrollEnabled by remember(state) {
        androidx.compose.runtime.derivedStateOf {
            state.progress >= PlayerSheetTransitionState.STILL_HIGH
        }
    }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 背景与内容各录一层 —— 两者在过渡中的进场节奏不同（背景 0→0.2 先铺满、
    // 内容 0.1→0.6 后淡入），合到一层就没法分别控制。
    // 图层对象由 recordPlayerSheetLayer 按角色自动登记到过渡状态，这里只负责卸载时摘掉它们。
    val sheetBackgroundLayer = rememberGraphicsLayer()
    val sheetContentLayer = rememberGraphicsLayer()
    DisposableEffect(sheetBackgroundLayer, sheetContentLayer) {
        onDispose {
            if (state.fullBackgroundLayer === sheetBackgroundLayer) state.fullBackgroundLayer = null
            if (state.fullContentLayer === sheetContentLayer) state.fullContentLayer = null
        }
    }

    // 压暗下层：与子页面转场同一套（深色 scrim 0xFF2C2C2C / 浅色 Black，上限 0.5）。
    // 在绘制阶段读 progress，只重绘不重组；progress 归零时 alpha 为 0，等于不存在。
    // ⚠️ 「编辑样式」的整屏淡入淡出**不用**这层压暗：屏幕本身在渐变，再叠一层 scrim
    // 就是用户吐槽的"点了先全局压暗"（淡入淡出要的是从设置页直接渐变过去）。
    // 2026-12-09：改读实时系统深浅 —— isSystemInDarkTheme() 在本工程自理 uiMode 的
    // Activity 上不刷新，夜间模式要重启才变（详见 rememberSystemDarkTheme）。
    val scrimColor =
        if (com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme()) Color(0xFF2C2C2C) else Color.Black
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(3.9f)
            .drawBehind {
                if (state.fadeTransition) return@drawBehind
                val p = state.progress
                if (p > 0f) drawRect(scrimColor, alpha = (p * 0.5f).coerceIn(0f, 0.5f))
            }
    )

    val useHandheldLyrics =
        configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            configuration.screenWidthDp < 600

    // 进度条拖动中的标记（见 LocalPlayerScrubbing）：本层创建、进度条写入、pager 与下拉关闭读取。
    // 拖动期间下拉关闭必须失效 —— 用户口径："拖动进度条的时候不要触发收起播放界面动作"。
    val scrubbing = remember { mutableStateOf(false) }
    // draggable 的 enabled=!scrubbing 在置 true 那一刻会被 Compose 重置手势节点，
    // 但只走 onCancelPointerInput、不会回调 onDragStopped；正在下拉的手势必须在这里补收尾，
    // 否则 isDragging 会一直挂着，progress 永远落不到 0。
    LaunchedEffect(scrubbing.value) {
        if (scrubbing.value) state.cancelDrag()
    }
    // item 4（2026-12-04 用户「编辑页的三个弹窗随便一个被展开时，在弹窗上方空白处下滑会
    // 触发下拉关闭播放界面的手势，请屏蔽掉」）：与 scrubbing 完全同款的处理 ——
    // enabled 翻转会重置手势节点但不回调 onDragStopped，正在下拉的要在这里补收尾。
    LaunchedEffect(state.editPanelOpen) {
        if (state.editPanelOpen) state.cancelDrag()
    }
    // 2026-12-12 用户「长按进入播放界面编辑页时，能够直接下滑关闭播放界面，这个逻辑是错的，
    // 编辑页不许下滑」：编辑页本身（不是它里面的三个弹窗）也一律禁止下拉关闭。
    // 判据用 editModeActive 而不是 editPanelOpen —— 后者只覆盖弹窗展开的那一段。
    LaunchedEffect(state.editModeActive) {
        if (state.editModeActive) state.cancelDrag()
    }

    // ── 长按锁定（2026-11-11 用户口径："长按播放界面过程中请锁定事件，
    //    不要触发下拉关闭播放界面的手势"）──
    //
    // draggable 的 slop 判定不看按住了多久：长按歌名/歌手复制、长按收藏呼出冷藏、长按歌词
    // 进编辑态之后，手指只要稍微一移动就越过 slop 开始下拉，把播放界面整个拽下去。
    // 这里在 Initial 阶段只记按下时刻（不消费任何事件，点击/横滑不受影响），
    // 拖拽起点若距按下已超过系统长按时长，就认定这次是"长按后拖"，整段手势不接管。
    val longPressDownUptime = remember { mutableStateOf(0L) }
    val longPressTimeoutMs = remember {
        android.view.ViewConfiguration.getLongPressTimeout().toLong()
    }
    fun longPressHeld(): Boolean {
        val down = longPressDownUptime.value
        return down > 0L && android.os.SystemClock.uptimeMillis() - down >= longPressTimeoutMs
    }
    // 本次拖拽是否被长按锁定。**只在拖拽开始那一刻判一次**，之后整段手势都用它：
    // 2026-11-11 用户反馈「从播放界面下拉会卡在某个阈值不让继续、松手又弹回全屏，只有
    // 短暂下拉才能收起」—— 根因就是这里原先把 longPressHeld() 写在每帧的 drag 回调里。
    // 它的口径是"按下至今已超过系统长按时长"，慢慢下拉必然满足，于是从按下 500ms 起
    // 位移全被忽略：progress 卡住、松手走 cancelDrag 弹回；快速下拉在 500ms 内完成所以正常。
    val dragLockedByLongPress = remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalPlayerScrubbing provides scrubbing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(4f)
                // bounds 必须在**位移之前**上报：合成器要的是"铺满整屏时这个页面在哪"，
                // 与宿主当前是否被移出屏幕无关。放在 graphicsLayer 之后会带上 translation，
                // 收起态报出屏幕外的坐标 —— 下次展开容器的目标矩形就错了。
                .reportFullPlayerSheetGeometry(state)
                // ── 手势层自己也要会"让开" ──
                //
                // 2026-12-09 用户「现在 mini 播放器展开到播放界面，再收起来就点不了屏幕
                // 任何东西了，系统返回只能直接退出」：8.6.697 把画面位移挪到内层之后，
                // 这一层（fillMaxSize + zIndex 4 + pointerInput 观察长按）就**永远留在原位**了。
                // 它是命中测试里最上面的那个带 pointerInput 的节点 —— 桌面收起后仍然铺满全屏，
                // 首页的每一次点击都被它截胡，整个屏幕因此点不动。
                //
                // 原来的做法（Node 整体移出屏幕 → 命中测试跳过它）没变，只是判据换成
                // [PlayerSheetTransitionState.sheetGestureEngaged]：
                //   · 收起静止 → false → 移出屏幕，事件落回首页；
                //   · 过渡期 / 拖拽 / 预热 / 两端交接窗口 → true → 留在原位接住竖滑。
                // 这正是 8.6.697 想让手势层做到的：**只在有人拖的时候存在**。
                .graphicsLayer {
                    translationY = if (state.sheetGestureEngaged) 0f else size.height + 8f
                }
                // 圆角 / 透明度 / 位移**都挪到内层**了（见下方内层 Box 的 graphicsLayer）。
                //
                // 2026-12-09 用户「现在是手指上滑下滑连贯不了了，上滑展开时下滑会触发下层
                // 也就是音频页的内容滑动。不过下滑时再快速上滑就没这问题」：
                // 位移与手势原先挂在**同一个节点**上 —— 过渡期 hostDisplaced 为真，
                // 这个节点被 translationY 整体移出屏幕，`draggable` 跟着一起走了。
                // 手指重新按下时命中不到它，竖滑自然落到下层音频页。
                //（同一次手势里反向不需要重新命中，所以「下滑时再快速上滑」是好的 ——
                // 这个不对称正好说明问题在命中几何，不在拖拽阈值或速度判定。）
                //
                // 现在手势留在这一层（永不位移），画面交给内层去让开。内层内部的按钮
                // 仍然点不到，8.6.695「过渡态不要触发」不回退。
                //
                // 下拉关闭。与旧实现同为「内层先消费」：歌词/列表等可滚区域会先吃掉竖直拖拽，
                // 只有它们不消费时这里才生效。
                //
                // 进度条拖动期间整条手势开关关掉（2026-11-05 用户口径"拖动进度条的时候不要触发
                // 收起播放界面动作，现在播放界面的那个是有概率触发的"）：光靠子层 consume 不够，
                // 宿主这一层在 Initial pass 拿 down、Main pass 等 slop，斜拖/快甩时仍可能先越 slop。
                // 长按锁定：只观察按下时刻，不消费事件（见上面 longPressHeld 的说明）
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            longPressDownUptime.value = down.uptimeMillis
                        }
                    }
                }
                .draggable(
                    // item 4：编辑页三个弹窗展开期间同样禁用（弹窗上方空白处下滑不该
                    // 触发下拉关闭播放界面）
                    //
                    // sheetGestureEngaged：收起静止态整层不接管。此时这一层也已被
                    // graphicsLayer 移出屏幕（见上方），两个判据同源、一起翻。
                    //
                    // editModeActive（2026-12-12）：编辑页整页禁止下拉关闭 —— 用户在编辑
                    // 底部按钮布局时，任何下滑都不该把播放界面拽下去（含编辑页里的滚动区
                    // 之外的空白处）。编辑页里的三个弹窗另有 editPanelOpen 单独覆盖。
                    enabled = state.sheetGestureEngaged && !scrubbing.value &&
                        !state.editPanelOpen && !state.editModeActive,
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        if (!dragLockedByLongPress.value) {
                            state.beginDrag(fromMini = false)
                            state.dragBy(delta, screenHeightPx)
                        }
                    },
                    onDragStarted = {
                        // 判定只做一次（见 dragLockedByLongPress 的说明）：拖起来之后不再重判，
                        // 否则慢慢下拉会被"按住超过长按时长"判成锁定，位移从那一刻起全部丢失。
                        dragLockedByLongPress.value = longPressHeld()
                        if (!dragLockedByLongPress.value) state.beginDrag(fromMini = false)
                    },
                    onDragStopped = { velocity ->
                        val locked = dragLockedByLongPress.value
                        dragLockedByLongPress.value = false
                        // 长按后的松手不是"下拉关闭"的落定，直接撤掉（isDragging 本来也没起）
                        if (locked) state.cancelDrag()
                        else state.endDrag(velocity, screenHeightPx)
                    },
                )
                // 预热期整屏拦截（**不位移**）：宿主必须留在原位，让封面/整屏几何
                // 在这一刻第一次上报，否则 open() 冻结到的飞行终点是屏幕外的假值 ——
                // 表现是「点按展开时专辑图先往下走一截」（2026-12-09 用户反馈）。
                // 位移只交给 inputGated（真·过渡期），预热期这里吃掉事件即可。
                .playerSheetPrewarmInputBlocker(state),
        ) {
            // 内层：**画面**。圆角裁切、整体透明度、以及"让开首页"的位移都集中在这一层，
            // 与上面的手势层解耦 —— 移出屏幕的只是它，手势还在原位接得住竖滑。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                    // 「编辑样式」入口是整屏淡入淡出：整块宿主（含正在缩放的编辑卡片层）一起调透明度。
                    // 普通过渡里它是恒 1，不产生额外开销。
                    //
                    // ⚠️ 这里**刻意不按 progress 兜底调 alpha**：graphicsLayer 的 alpha 作用于
                    // 整个子树绘制，连内部 recordPlayerSheetLayer 的 record 一起包含 ——
                    // 收起态若把 alpha 置 0，补录进图层的就是一张全透明贴图，展开时画面空白。
                    // 收起态的不可见由「两路图层都不原地绘制」保证（见 playerSheetDrawsInPlace）。
                    alpha = state.overlayAlpha
                    val r = state.screenCornerRadius
                    if (r > 0f && !state.isStill && !state.editModeActive) {
                        shape = RoundedCornerShape(r)
                        clip = true
                    } else {
                        shape = RectangleShape
                        clip = false
                    }

                    // ── 收起态让触摸穿透给首页 ──
                    // 8.6.685 起播放界面宿主**首次打开后永久常驻**（见 fullMounted / hasBeenShown），
                    // 不再收起即卸载，于是这个铺满全屏、zIndex 4 的节点在收起态依然盖在首页上。
                    //
                    // 三种做法都试过、都不行：
                    //   · `alpha = 0` —— 连内部 record 一起变透明，展开时图层是空白贴图；
                    //   · `pointerInput` 消费事件 —— 那是"吃掉"，首页照样点不动；
                    //   · 空 `pointerInput` —— 节点仍在命中测试里，下层拿不到事件。
                    //
                    // 正解是**几何上让开**（Melox 同款思路）：把宿主整体平移出屏幕。
                    // 命中测试按变换后的矩形算，移出屏幕的节点自然不命中，事件落回首页；
                    // 它仍在组合树里、仍按原尺寸布局，图层录制尺寸与内容都不受影响。
                    //
                    // 用 translation 而不是 offset：后者参与布局，会改变图层录制区域坐标。
                    //
                    // ⚠️ 2026-12-09 用户「过渡态不要触发」：判据以前只认 `progress <= 0f`，
                    // 于是**收起动画跑的那 700ms 里宿主仍原地不动** —— 屏幕上看到的是缩小的
                    // 画面，可内部按钮的布局坐标从来没挪过，点哪儿都命中"暂停/播放"。
                    // 现在过渡期同样让开（见 [PlayerSheetTransitionState.inputGated]）。
                    //
                    // 之所以敢在过渡期位移：bounds 上报已经挪到 graphicsLayer **之前**，
                    // 封面几何在过渡期也被同一判据挡掉，合成器与飞行层都不受影响。
                    // 拖拽进行中不让开 —— 手指正按在页面上，位移会把这次下拉判成取消。
                    //
                    // ⚠️ 判据只有一处：[PlayerSheetTransitionState.hostDisplaced]。
                    // 以前这里和 updateFullArtworkBounds 的守卫各写各的，在「open() 刚调用、
                    // 弹簧还没起手」的那一两帧里不一致 —— 位移判成收起把宿主挪出屏幕，
                    // 守卫却认为没在过渡照单全收，屏幕外假坐标污染飞行终点，
                    // 表现就是「点按展开时专辑图先往下飞」（2026-12-09 用户两次反馈）。
                    translationY =
                        if (state.hostDisplaced) size.height + 8f else 0f
                },
        ) {
            if (useHandheldLyrics) {
                // 手写歌词页自身没有"背景 / 内容"之分，两路都挂在这一个节点上。
                // 必须挂满两路：分层判定要求三路图层都有内容，缺一路整段过渡就画不出东西。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .recordPlayerSheetLayer(
                            state = state,
                            layer = sheetBackgroundLayer,
                            role = PlayerSheetLayerRole.FULL_BACKGROUND,
                        )
                        .recordPlayerSheetLayer(
                            state = state,
                            layer = sheetContentLayer,
                            role = PlayerSheetLayerRole.FULL_CONTENT,
                        ),
                ) {
                    HandheldLyricsScreen(viewModel = viewModel)
                }
            } else {
                // 皮肤分发宿主（2026-10-24 用户口径：播放器皮肤化）：按用户选择分发到对应皮肤组件，
                // 经典皮肤 = 现 PlayerOverlayScreen。皮肤契约见 PlayerSkin 的 KDoc。
                com.sennagiapp.mgaide.ui.player.PlayerSkinHost(
                    onBack = { state.close() },
                    viewModel = viewModel,
                    onOpenMusicActionSheet = onOpenMusicActionSheet,
                    pagerScrollEnabled = pagerScrollEnabled,
                    sheetState = state,
                    sheetBackgroundLayer = sheetBackgroundLayer,
                    sheetContentLayer = sheetContentLayer,
                )
            }
            }
        }
    }
}
