/**
 * 连底弹窗统一入口。
 *
 * 2026-11-23 用户要求「用它的连底弹窗替换掉我们的，我们的完全删掉」：
 * 这层不再有自研实现，**全部转调参考项目 NexioUI 的 BlurBottomSheet / BlurBottomSheetTablet**，
 * 旧的 BlurBottomSheet.kt / BlurBottomSheetTablet.kt / SheetRimHighlight.kt /
 * SheetTopBarMaterial.kt / SheetContentBackdrop.kt 已整体删除。
 *
 * 2026-11-24 用户反馈「你只改了播放列表，其它的连底弹窗也要一样的问题呀，我开歌曲详情就没改。
 * 而且还没法上下滑动」：把两件事都收进这一层做成共享机制，所有调用点自动生效 ——
 * ① 标题栏按钮左右 16dp 边距（NexioUI 的 BlurBottomSheetHeader 零内边距，
 *    参考项目 AddCourseDialog 是自己在按钮上补的）；
 * ② 内容最大高度约束 + 滚动视口（NexioUI 的弹窗高度 = 内容高度，
 *    不限高就永远没有可滚动区域，内容再多也滑不动）。
 *
 * 分叉逻辑沿用 NexioSchedule 的口径：
 * - 大屏（smallestScreenWidthDp >= 600）：BlurBottomSheetTablet（居中悬浮矩形，从底部滑入）
 * - 小屏：BlurBottomSheet（贴底滑入、圆角 36、拖拽手柄）
 */

package com.sennagiapp.mgaide.ui.components

import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.haooz.softglass.backdrop.GlassBackdrop
import androidx.compose.ui.graphics.Shape
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheet
import com.haooz.nexioui.blurbottomsheet.BlurBottomSheetTablet
import com.haooz.nexioui.text.NexioText
import com.kyant.backdrop.Backdrop
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/**
 * 标题栏操作按钮与弹窗左右边缘的间距。
 *
 * 2026-12-05 用户「减小按钮距离弹窗边缘的距离」：从参考项目照抄的 16dp 收到 8dp；
 * 同日复核「现在有点太靠边了，略微往内收一点点」→ 8dp 收到 12dp。
 * 2026-12-11 任务 H 像素对齐小米官方（截图同口径实测，图标中心距屏边
 * 小米 34.67dp vs 我们 36.09dp）→ 外移 1.42dp 收到 10.5dp。
 */
internal val sheetActionHorizontalPadding = 10.5.dp

/**
 * 标题栏操作按钮的整体上抬量。
 *
 * 2026-12-05 同上：NexioUI 把按钮在 76dp 标题栏里垂直居中（CenterStart/CenterEnd，
 * BottomSheetContentLayout.kt:376/381），上边距 = (76 − 44)/2 = 16dp；当时按手感上抬 8dp。
 * 2026-12-11 任务 H 像素对齐小米官方：小米关闭钮中心距卡片顶 33.96dp，我们在
 * 8dp 上抬下是 31.64dp（偏高 2.32dp）→ 上抬收到 5.7dp，按钮中心落到 33.96dp，
 * 与小米逐像素同高（小米标题与按钮中心差仅 0.18dp，同一水平线）。
 */
internal val sheetActionVerticalLift = 5.7.dp

/**
 * 标题文字相对库自绘位置的整体上抬量（标题统一走 overlay 自绘，见 mergedOverlay 说明）。
 *
 * 2026-12-11 任务 H 像素对齐小米官方：小米标题字形中心距卡片顶 34.13dp，库自绘的
 * 标题在 40.35dp（偏低 6.22dp）→ overlay 里与库同几何（76/74dp 盒居中）重绘后，
 * 整体上抬 6.2dp 落到 34.15dp，与小米对齐、并与按钮（33.96dp）恢复同一水平线。
 */
internal val sheetTitleVerticalLift = 6.2.dp

/**
 * 滚动内容首项需要让位给标题栏的高度。
 *
 * NexioUI 的标题栏是**浮在内容之上**的覆盖层，不参与内容布局；所以内容的初始顶距
 * 必须自己给，否则第一项会被标题栏压住
 * （2026-11-24 用户反馈「如图1，没有初始内容顶距」）。
 *
 * ⚠️ 取值必须照抄参考项目，不能自己按「手柄 22 + 标题栏 76 = 98」去推算 ——
 * 那样留白会比参考项目大一倍（2026-11-24 用户反馈「顶距是有了，但是也太大了。
 * 没有课程表的那么正常」）。标题栏是覆盖层，内容从它**中下部**开始就够，
 * 不需要让满整个高度。
 *
 * 参考项目全部弹窗用的是同一组值（9 处调用点完全一致）：
 *   AddCourseDialog.kt:771、CourseDetailSheet.kt:220、AddEditCourseBottomSheet.kt:345、
 *   CustomizeAppearanceSheets.kt:152、ShiftScheduleScreen.kt:319、WidgetCustomizeOverlay.kt:707、
 *   AdapterSelectionScreen.kt:153、WatchSyncSheet.kt:135 —— 手机 58dp / 平板 56dp。
 */
internal val sheetTitleBarInset = 58.dp

/** 平板上的顶距（参考项目一律比手机少 2dp）。 */
internal val sheetTitleBarInsetTablet = 56.dp

/**
 * 拉杠（拖拽把手）几何 —— 2026-12-11 像素对齐小米官方（实测见 mergedOverlay 的说明）。
 *
 * 小米：宽 56.89dp、高 2.84dp、杠顶距卡片顶 5.5dp（中心 6.93dp）。
 * 库：宽 45dp（pressWidth 初值）、高 4dp、在 22dp 盒里居中（杠顶 9dp）。
 */
internal val sheetDragHandleWidth = 56.9.dp
internal val sheetDragHandleHeight = 2.8.dp
internal val sheetDragHandleTop = 5.5.dp

/**
 * 连底弹窗的标题栏顶距：由 [MgaideBlurBottomSheet] 下发，内容自己取用。
 *
 * 为什么不直接在某处 padding：见 [MgaideBlurBottomSheet] 内 cappedContent 上方的说明 ——
 * 共享层不能替调用方新增布局节点。内容的滚动容器用 [Modifier.mgaideSheetContentInset]
 * 一次挂上「顶距 + 视口上限」，不再需要各调用点各写一份 Spacer。
 */
internal val LocalMgaideSheetTitleInset = staticCompositionLocalOf<Dp> { 58.dp }

/** 连底弹窗内容的高度上限（= 窗口容器高），由 [MgaideBlurBottomSheet] 下发。 */
internal val LocalMgaideSheetContentCap = staticCompositionLocalOf<Dp> { Dp.Unspecified }

/**
 * 连底弹窗标题栏按钮玻璃圆底的淡入淡出进度（0 = 纯图标，1 = 全显），由
 * [MgaideBlurBottomSheet] 在包住按钮的 padded 动作 lambda 里下发；[SheetGlassIconButton]
 * 在 `atContentTop == null` 时用它，`atContentTop` 为 `true/false` 时改用调用方的权威判断
 * （程序化 scrollToItem 打开的场景手势进度读不到，必须靠调用方给 `false` 强制展开）。
 *
 * ── 为什么不直接用库的 ──（2026-12-05 用户「很多弹窗上滑淡入了，下拉到顶却不淡出」）
 * 反编译 SheetScrollState$nestedScrollConnection：库的 contentOffset 是
 * 「未消费滚动量」的**纯累加**（onPostScroll 里 contentOffset += available.y，
 * 无符号过滤、无夹取），只有底部越拉（available.y < 0）才会往回减 ——
 * 于是顶部拉出来的正数永远回不到 0，玻璃圆底淡入后就再也不淡出。
 * 播放列表弹窗靠 atContentTop 硬置 0，又把渐变动画整个跳过了。
 *
 * 这里的语义改成「内容是否离开了顶部」：
 *  · 向离开顶部方向滚动（consumed.y < 0）→ 累积渐显（夹在阈值内）；
 *  · 滚回顶部 / 顶部继续下拉（available.y > 0 且未被消费完）→ 归零淡出；
 *  · 底部越拉不影响（内容本就离开了顶部）。
 * 数值由 Animatable 驱动，淡入淡出都有动画。
 */
internal val LocalMgaideSheetTopBarAlpha = staticCompositionLocalOf<Float?> { null }

/**
 * 标题栏玻璃圆钮的 **Miuix 采样背板**（2026-12-11 用户「模糊源其实都用 miuix 就行了，
 * 本来就不想用 Nexio 的」）。
 *
 * 由 [MgaideBlurBottomSheet] 在弹窗内容区用 Miuix `rememberLayerBackdrop` 录制「弹窗底色 +
 * 内容」后下发；[SheetGlassIconButton] 用它给 Miuix `GlassIconButton` 当 `Backdrop`。
 * 录制位与旧的 Nexio `LocalSheetContentBackdrop` 相同（内容滚到按钮底下时玻璃才有东西可模糊），
 * 只是采样引擎从 SoftGlass 整体换成 Miuix。
 */
internal val LocalMgaideSheetBlurBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * 弹窗底色（[MgaideBlurBottomSheet] 解析出的实际颜色），由 [MgaideBlurBottomSheet] 下发。
 *
 * 玻璃圆钮的采样背板在录制时先铺这层底色，让弹出的模糊圆与不透明弹窗底色对齐、不发彩。
 */
internal val LocalMgaideSheetSurfaceColor = staticCompositionLocalOf<Color> { Color.Transparent }

/**
 * 内容滚动容器的统一修饰符：**视口高 = 容器高 − 标题栏顶距**，内容自身从标题栏下方开始。
 *
 * 等价于参考项目「`Spacer(56/58.dp)` + 列表 fillMaxHeight」的组合，但不额外造节点，
 * 且顶距是算进视口约束里的——滚到底时最后一项不会被推出可视区。
 * 用法：`LazyColumn(modifier = Modifier.mgaideSheetContentInset(), ...)`，首项不要再加 Spacer。
 */
@Composable
internal fun Modifier.mgaideSheetContentInset(): Modifier {
    val inset = LocalMgaideSheetTitleInset.current
    val cap = LocalMgaideSheetContentCap.current
    return this
        .then(if (cap != Dp.Unspecified) Modifier.heightIn(max = cap - inset) else Modifier)
        .padding(top = inset)
}

/**
 * 手柄区高度（22dp）。
 *
 * 2026-11-24 用户反馈「进到小部件详情页或者全部页时应该是从右向左覆盖一个新弹窗才对」：
 * 小部件弹窗的推入层要复刻旧版 [SheetPushLayer]（a4d9979b^ 的 BlurBottomSheet.kt:1249-1319），
 * 那一层的结构是「手柄区 + 标题栏 + 内容」，手柄区高度就是旧版的
 * sheetDragHandleHeight = 22.dp（同文件 :115）。这里提到共享层，推入层与 NexioUI 对齐。
 */
internal val sheetDragHandleAreaHeight = 22.dp

/**
 * 弹窗内容的底部留白。
 *
 * 2026-11-24 用户反馈「这底距都看不到」：根因是 NexioUI 把整张弹窗向下偏移了
 * `状态栏高度 + 5dp`（BlurBottomSheet.kt:291），底边被推出屏幕 ——
 * 内容底部那点 padding 正好落在这段偏移里，视觉上等于没有。
 *
 * 参考项目的底距公式正是为此补偿的（SheetBottomInset.kt:26-35）：
 *   平板 → 16dp（卡片本身还离屏幕底 20dp 的悬浮间距）
 *   手机 → **状态栏高度 + 60dp**
 *
 * 这里照抄同一套口径（参考项目同样写成 Modifier 扩展，调用点直接挂在链上）。
 * ⚠️ 别在调用点写死数字。
 */
@Composable
internal fun Modifier.sheetContentBottomInset(
    isTablet: Boolean,
    phoneExtra: Dp = 60.dp,
): Modifier {
    val inset = if (isTablet) {
        16.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + phoneExtra
    }
    return padding(bottom = inset)
}

/**
 * 连底弹窗统一入口（转调 NexioUI）。
 *
 * @param show 是否显示
 * @param title 标题文字
 * @param backdrop 保留参数，NexioUI 版不需要外部采样层
 * @param dimBackground 是否压暗背景
 * @param sheetBackgroundColor 弹窗背景颜色，null 用主题色
 * @param sheetMaxHeight 大屏最大高度
 * @param sheetMaxWidth 弹窗最大宽度
 * @param isBottomAligned 大屏是否贴底（false 时垂直居中）
 * @param contentMaxHeight 保留参数（限高由 NexioUI 外壳的 blurBottomSheetDetentHeight 负责）
 * @param onDismissRequest 关闭回调
 * @param startAction 标题栏左侧操作按钮（本层自动补 16dp 左边距）
 * @param endAction 标题栏右侧操作按钮（本层自动补 16dp 右边距）
 * @param overlay 浮层：铺满整张弹窗卡片，叠在标题栏之上、拖拽把手之下（弹窗内横滑覆盖的二级页）
 * @param content 内容区域
 */
@Composable
fun MgaideBlurBottomSheet(
    show: Boolean,
    title: String,
    /**
     * 标题下方那行小字（可选）。
     *
     * 2026-11-29 用户「副标题能否加到弹窗的标题区域，而不是正文区域」。
     *
     * 为什么不用库参数：NexioUI 的 `BlurBottomSheet` 标题只有 `title: String`，
     * header 也不参与布局（内容要自己让 58dp）；把它塞进 content 就成了正文第一行，
     * 而且会被标题栏那层「从底色渐隐到透明」的渐变盖住（越往下越透，字发灰）——
     * 这正是「看起来还在正文区」的真正原因。
     *
     * 改走 `overlay` 通道：NexioUI 的 overlay 画在**标题栏之上、拖拽把手之下**，
     * 所以在那一层按标题栏的同一几何（76dp 高的盒子、居中）排两行，位置与库自己画的
     * 标题完全重合，且不会被渐变糊。传了 subtitle 时，库的 title 传空串避免两行重影。
     */
    subtitle: String? = null,
    backdrop: Backdrop? = null,
    dimBackground: Boolean = true,
    sheetBackgroundColor: Color? = null,
    sheetMaxHeight: Dp = Dp.Unspecified,
    sheetMaxWidth: Dp = Dp.Unspecified,
    isBottomAligned: Boolean = false,
    contentMaxHeight: Dp = Dp.Unspecified,
    onDismissRequest: () -> Unit,
    startAction: @Composable (() -> Unit)? = null,
    endAction: @Composable (() -> Unit)? = null,
    /**
     * 内容采样层回调（透传 NexioUI）。
     *
     * 2026-11-24：供二级推入层做玻璃材质 —— 推入层读不到 [LocalSheetContentBackdrop]
     * （它是在 BlurBottomSheet 内部 provide 的），必须通过这个回调拿到主弹窗的采样层，
     * NexioUI 的注释也是这么说的（BlurBottomSheet.kt:98-105 BackdropHolder）。
     */
    onSheetContentBackdropCreated: ((GlassBackdrop?) -> Unit)? = null,
    overlay: @Composable () -> Unit = {},
    /**
     * 临时下沉进度（0=正常，1=只剩 [collapsedHeight] 露头）。
     *
     * 2026-11-24 用户要求「点击添加到组件时要用…连底弹窗暂时收缩的动画，
     * 这个在换 Nexio 组件之前是有的」：换成 NexioUI 之后弹窗高度由内容决定，
     * 原来那套「压缩 sheetFixedHeight」的做法没了。现在由外壳整卡下移实现同一观感，
     * 内容随之淡出，标题栏最后才走。
     */
    collapseProgress: Float = 0f,
    collapsedHeight: Dp = 96.dp,
    /**
     * 强制「连底」形态（贴屏幕底、只有上方圆角、带拖拽把手），大屏也不切成悬浮卡片。
     *
     * 2026-11-25 用户要求「单独优化这个小组件弹窗在大屏上为连底弹窗，不悬浮」：
     * NexioUI 的平板实现是居中悬浮卡片（`isBottomAligned` 只决定纵向位置，
     * 左右仍有留白、四角全圆、下方不贴边）。这里给一个开关，直接走手机那套贴底实现。
     */
    bottomFlush: Boolean = false,
    /**
     * 飞行层：铺满窗口、盖在卡片之上且不被裁切，坐标即窗口坐标（不跟随卡片下沉）。
     * 「添加到组件」卡片飞出用它。
     */
    flyOverlay: @Composable () -> Unit = {},
    /**
     * 整卡上抬量（dp），0 = 不动。
     *
     * 2026-12-03 用户口径「播放界面编辑页的背景、外观、功能弹窗略微往上抬 20dp」。
     * NexioUI 的卡片是 `align(BottomCenter)` 后再整体下移「状态栏 + 5dp」
     * （反编译 BlurBottomSheetKt 确认 `offset(0f, statusBar + 5f)`），没有可调的
     * 偏移形参；而它在本工程里是就地绘制（无 Dialog / Popup 窗口），所以外面套一层
     * Box 用 `offset` 整体平移即可。**只在 lift != 0 时才套**，其余 40+ 个调用点的
     * 组合树与约束完全不变（Box 透传入约束，子节点拿到的约束与改造前一致）。
     *
     * ⚠️ 只给「不压暗背景」的弹窗用：上移会在屏幕底部露出一条未被遮罩盖住的缝。
     */
    lift: Dp = 0.dp,
    /**
     * 禁用「拉杠往上拖成全屏」（2026-12-04 用户「帮我禁用拉杠往上拖拽成全屏的能力」）。
     *
     * 为什么不能整块屏蔽拉杠：NexioUI 的 `detentState.dragBy(deltaY)` **只有拉杠一个入口**
     * （内容区没有 nestedScroll 驱动它），而 `dismissOffset` 与 expansionRange 无关、照常累积
     * ——所以「下拉关弹窗」必须留着，只能把**往上**那一半吃掉。
     *
     * 实现：overlay 槽（bounds == 卡片矩形）与 flyOverlay 槽（窗口坐标）各记一次 bounds，
     * 在 flyOverlay 里铺一条 22dp 高（= 手柄区）、左右各让开 64dp（避开 CenterStart /
     * CenterEnd 两颗按钮）的透明条带，跑在 `PointerEventPass.Initial`（先于 draggable 的
     * Main pass）：上拖越过 touchSlop 就整段消费该手势，把手的 draggable 拿到的全是
     * isConsumed → `awaitTouchSlopOrCancellation` 返回 null → 永不 beginDrag()；
     * 往下不消费，下拉关弹窗照旧。
     *
     * 默认 false，其余 40+ 个调用点组合树完全不变。
     */
    disableHandleExpand: Boolean = false,
    /**
     * 2026-12-05 用户「手机横屏时的播放界面编辑态点击按钮呼出的弹窗……形态参考旧的，
     * 容器控件用新的」：true = 渲染成**右侧滑入的全高侧板**（旧版自研 sideAligned 形态），
     * 而不是 NexioUI 的贴底 detent 弹窗——后者按竖屏窗口的 detent/位置模型计算，
     * 在横屏窗口下不可靠（表现为编辑态按钮点了没反应）。仅手机横屏传 true。
     * 内容仍走统一的 Nexio 包装（NexioTheme + 标题栏顶距 + 返回门控），
     * 所以「容器是新的、内容控件是 Nexio 的」口径不变。
     */
    sideAligned: Boolean = false,
    /** 侧板宽度（仅 [sideAligned] 生效），缺省 320dp。 */
    sideSheetWidth: Dp = Dp.Unspecified,
    /**
     * 暗色覆写（2026-12-06 用户「所有 Nexio 弹窗都没有适配夜间模式」）：
     * null = 跟随 app 全局深浅模式（[rememberEffectiveDarkTheme]，不再只跟系统）；
     * 播放页编辑面板传播放界面的局部主题口径（播放页主题可独立于全局设置）。
     * 这层 NexioTheme 现在包住**整个容器**——此前只包内容，NexioUI 的外壳
     *（底色 / 边缘高光 / 压暗层）读的是调用点的 ambient，恒为亮色，整条暗色链路断在容器上。
     */
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val cfg = LocalConfiguration.current
    // 平板判定用 min(宽,高)：手机横屏的窗口宽也会 ≥600，但最小边仍是 360–420。
    // 8.6.637：宽高改读 LocalWindowInfo.containerSize（窗口像素，父级一重排就变）——
    // 自理 configChanges 的 ROM 连 configuration.screenWidthDp/screenHeightDp 都可能
    // 停在旋转前的旧值（8.6.636 的 sideAligned 仍失效即此因），containerSize 不会骗人。
    val isTablet = with(androidx.compose.ui.platform.LocalDensity.current) {
        val windowSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
        if (windowSize.width > 0 && windowSize.height > 0) {
            minOf(
                windowSize.width.toDp(),
                windowSize.height.toDp(),
            ) >= 600.dp
        } else {
            minOf(cfg.screenWidthDp, cfg.screenHeightDp) >= 600
        }
    }

    // 弹窗暗色口径（见 [darkTheme] 的 KDoc）：覆写优先，否则跟随 app 全局深浅模式。
    val sheetIsDark = darkTheme ?: com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()

    // 2026-11-24 用户反馈「歌曲详情页还是无法滑动」「编辑状态的『功能』弹窗也是无法滑动的」：
    //
    // 根因不在内容没写 verticalScroll —— 而是**弹窗视口比屏幕还高**。
    // NexioUI 的外壳给的是 `.heightIn(max = 窗口高度)`（BlurBottomSheet.kt:304），
    // 随后又把整张卡片向下偏移了「状态栏高度 + 5dp」（同文件 :291），
    // 于是内容可以长到整屏高、再被推出屏幕底部。滚动容器以为自己有的是空间，
    // 就没有任何可滚余量 —— 手指怎么划都不动，底部内容也永远够不着。
    //
    // 参考项目的每个弹窗都给内容设了**显式高度**，从不依赖隐式行为：
    //   CustomizeAppearanceSheets.kt:138-144
    //     isTablet -> heightIn(max = 580.dp) / expanded -> fillMaxHeight() / else -> height(屏高 × 0.52)
    //   AddCourseDialog.kt:759 的课程表内容靠 sheetContentBottomInset 收住底边
    //
    // 2026-11-24 用户反馈「这个连底弹窗它确实还没达到占全屏啊」：
    // 上一版的上限取的是「屏高 − 状态栏 − 导航栏 − 16dp」，比 NexioUI 的容器上限矮了一截，
    // 所以无论内容怎么撑都到不了全屏。NexioUI 的容器上限就是**整屏高度**
    // （BlurBottomSheet.kt:304 的 heightIn(max = windowInfo.containerSize.height)），
    // 卡片随后被下移「状态栏 + 5dp」（:291），因此内容取
    //   屏高 − 状态栏 − 5dp
    // 就正好顶满容器、铺满全屏且底部不溢出。这里把上限改成这个值。
    // 2026-11-24 用户对比截图指出「你自己对比，根本就没全屏」：
    // 上一版扣了「状态栏 + 5dp」，但 NexioUI 的卡片是**贴底对齐后由 :291 的 offset
    // 整体下移**「状态栏 + 5dp」—— 下移是绘制变换，不改变测量约束。
    // 所以内容要想让卡片顶到状态栏正下方，内容高度就必须是**完整的容器高度**，
    // 一点都不能扣：扣了那段，卡片顶部就落到状态栏之下、再往下偏一截。
    // 课程表弹窗正是内容撑满整个容器高度，所以顶到状态栏正下方。
    val containerHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val resolvedContentCap = contentMaxHeight.takeIf { it != Dp.Unspecified }
        ?: containerHeight.coerceAtLeast(160.dp)

    // ① 标题栏按钮边距：在共享层统一包，调用方不用各自补。
    //    （paddedStartAction / paddedEndAction 的定义挪到 sheetGlassBackdrop 之后 ——
    //    它们现在还要给圆钮补 Miuix 采样背板与滚动进度，需要先拿到那几个值。）

    // ② 内容视口上限：让 verticalScroll / LazyColumn 真的有可滚余量。
    //    外面再包一层 NexioTheme：它会把 LocalIndication 换成 NexioIndication
    //    （NexioTheme.kt:43-52，注释原文「按压反馈与 miuix 一致：整块淡色覆盖，
    //    而不是 Material 水波纹」）。
    //    2026-11-24 用户反馈「这个弹窗的列表点击效果怎么是原生水波纹，不是 miuix 按压」：
    //    根因就是弹窗内容从来没用 NexioTheme 包过，NexioUI 的 BasicComponent 内部
    //    用的是 `Modifier.clickable` 且未显式传 indication，于是拿到了外层
    //    Material 的 ripple。包上主题后自动变成 NexioUI 的按压反馈。
    //
    // ③ 这里曾经加过一层「吞掉剩余滚动量」的 nestedScroll，用来挡「上拉弹窗带动页面上滑」。
    //    那是个错误的补丁，现已删除（2026-11-24 用户反馈「小部件连底弹窗的底部越界回弹
    //    现在手感和其它的不一样」）：
    //      · 真正的根因是「我的」页把小部件弹窗声明在了 LazyColumn 的 item 内部，
    //        弹窗与页面共用同一条滚动链 —— 已改为把弹窗移出列表（见 MineScreen.kt）；
    //      · 而在共享层吞滚动量会影响**所有**弹窗的越界回弹手感，
    //        与全项目其它弹窗（默认 nestedScrollToParent = true）不一致。
    //    共享层保持零干预，回弹完全交给 NexioUI 的 overScrollVertical 自己处理。
    // 标题栏顶距（2026-11-26 用户反馈「很多连底弹窗的内容初始顶距都是没有的，
    // 导致显示不全，比如登录二维码」，并追问「参考项目用同一套 NexioUI 为什么顶距正常」）。
    //
    // 源码事实（NexioUI BlurBottomSheet.kt:403-434）：内容 Box 与 BlurBottomSheetHeader
    // 是**同一个 Box 的两个兄弟子项**，Header 浮在内容之上、完全不参与布局 ——
    // NexioUI 不会替任何调用方避让标题栏。参考项目每个弹窗都是自己给顶距
    // （CourseDetailSheet.kt:221 `Spacer(height = if (isTablet) 56.dp else 58.dp)`），
    // 我们这边有的弹窗漏了，才出现首项被压住。
    //
    // 修法必须**零额外布局节点**：NexioTheme 是纯 CompositionLocalProvider（不产生布局），
    // 直接返回 content() 即可；若在内容外面再包一层带 padding 的 Box，会给所有调用方
    // 多插一个父节点，`Modifier.fillMaxSize()` 的语义和列表视口都会变
    //（播放队列、歌曲详情这类靠 LazyColumn 撑满的弹窗首当其冲）。
    // 所以改由 [LocalBlurBottomSheetContentExpanded] 之外再补一个 CompositionLocal，
    // 把「标题栏顶距 + 内容上限」下发给内容自己挂在滚动容器上。
    val sheetTitleInset = if (isTablet) sheetTitleBarInsetTablet else sheetTitleBarInset
    // ── 顶栏玻璃圆底的正确淡入淡出信号（见 [LocalMgaideSheetTopBarAlpha] 的说明）──
    val topBarAlphaAnimatable = remember { androidx.compose.animation.core.Animatable(0f) }
    val topBarRawOffset = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val densityTopBar = LocalDensity.current
    val topBarFadeThresholdPx = remember(densityTopBar) { with(densityTopBar) { 64.dp.toPx() } }
    val topBarScrollConnection = remember(topBarFadeThresholdPx) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                    return androidx.compose.ui.geometry.Offset.Zero
                }
                val c = consumed.y
                val a = available.y
                when {
                    // 滚回顶部（还有剩余未消费的向下量）→ 内容在顶部 → 淡出
                    a > 0f && c < a -> topBarRawOffset.floatValue = 0f
                    // 向离开顶部方向滚动 → 累积渐显（夹在阈值内）
                    c < 0f -> topBarRawOffset.floatValue =
                        (topBarRawOffset.floatValue - c).coerceIn(0f, topBarFadeThresholdPx)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { topBarRawOffset.floatValue }
            .collect { raw ->
                val target = (raw / topBarFadeThresholdPx).coerceIn(0f, 1f)
                topBarAlphaAnimatable.animateTo(
                    target,
                    androidx.compose.animation.core.tween(180),
                )
            }
    }
    // 稳定关闭引用（见 cappedContent 内的说明）：Nexio 会把 onDismissRequest 缓存进
    // `remember`，缓存键里没有上层闭包，直接传 lambda 就会永远执行首次组合那一帧的版本。
    // 先折进一个 remember 出来的固定实例，内部每次转发到最新的 onDismissRequest。
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val stableDismissRequest: () -> Unit = remember { { latestDismiss() } }

    // 圆钮的 Miuix 采样背板（见 [LocalMgaideSheetBlurBackdrop] 的说明）：录「弹窗底色 + 内容」。
    // 先铺一层弹窗底色再录内容 —— 内容没画到的区域在录制结果里是透明的，采样方（圆钮玻璃）
    // 采到透明会发灰发彩；先铺底色后，弹出的模糊圆与不透明弹窗底色一致。
    // 录制位与旧的 Nexio `LocalSheetContentBackdrop` 相同（内容滚到按钮底下时玻璃才有东西可糊）。
    //
    // ⚠️ 底色必须按**弹窗自身**的深浅 [sheetIsDark] 取，不能用 ambient 版 nexioSheetBgColor()：
    // 本值在函数体顶部录制、位于 `NexioTheme(sheetIsDark)` 之外，ambient 还是调用点（系统/全局）
    // 的深浅。播放页深色、系统浅色时会把背板录成亮白 → 关闭钮圆底发白（2026-12-11 用户反馈）。
    val sheetSurfaceColor = sheetBackgroundColor ?: if (NexioTheme.isDynamicColor) {
        NexioTheme.colorScheme.surfaceContainer
    } else {
        nexioSheetBgColor(sheetIsDark)
    }
    val sheetGlassBackdrop = rememberLayerBackdrop(backgroundColor = sheetSurfaceColor)

    // ① 标题栏按钮边距 + 圆钮的三样环境值（采样背板 / 底色 / 滚动进度）。
    //
    // ⚠️ 关键：Nexio 的标题栏按钮（startAction / endAction）由库在**自己的 header 槽**里渲染，
    // 与 content() 是兄弟节点，**不在 cappedContent 的作用域内**。所以这几样绝不能只 provide 在
    // cappedContent 里（那样按钮读不到 → correctedAlpha = null → 回退 0 → 弹簧进度恒 0 →
    // 玻璃圆底 graphicsLayer alpha = 0 全透明，只剩图标 —— 这正是 8.6.721 上滑看不到圆底的原因）。
    // 改为在包住按钮的 padded 动作 lambda 内部 provide —— 无论库把 header 画在哪都能覆盖。
    val paddedStartAction: (@Composable () -> Unit)? = startAction?.let { original ->
        {
            CompositionLocalProvider(
                LocalMgaideSheetTopBarAlpha provides topBarAlphaAnimatable.value,
                LocalMgaideSheetSurfaceColor provides sheetSurfaceColor,
                LocalMgaideSheetBlurBackdrop provides sheetGlassBackdrop,
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = sheetActionHorizontalPadding)
                        // 上抬减小上边距（offset 平移绘制与触控，不影响测量约束）
                        .offset(y = -sheetActionVerticalLift)
                ) {
                    original()
                }
            }
        }
    }
    val paddedEndAction: (@Composable () -> Unit)? = endAction?.let { original ->
        {
            CompositionLocalProvider(
                LocalMgaideSheetTopBarAlpha provides topBarAlphaAnimatable.value,
                LocalMgaideSheetSurfaceColor provides sheetSurfaceColor,
                LocalMgaideSheetBlurBackdrop provides sheetGlassBackdrop,
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = sheetActionHorizontalPadding)
                        .offset(y = -sheetActionVerticalLift)
                ) {
                    original()
                }
            }
        }
    }

    val cappedContent: @Composable () -> Unit = {
        NexioTheme(isDark = sheetIsDark) {
            CompositionLocalProvider(
                LocalMgaideSheetTitleInset provides sheetTitleInset,
                LocalMgaideSheetContentCap provides resolvedContentCap,
            ) {
                // 2026-11-29 用户「Nexio 的所有弹窗都没有接入预测性返回开关按钮」，
                // 2026-12-01 用户复核「这个还是没有接入预测性返回开关，比如播放列表弹窗」。
                //
                // ── 上一版为什么没生效 ──
                // 8.6.5xx 挂的是 [WindowDialogBackGate]，它靠
                // `(view.parent as? DialogWindowProvider)?.window.onBackInvokedDispatcher` 工作。
                // 反编译 NexioUI 确认：它**既不是 Dialog 也不是 Popup** ——
                // `DialogLayout` 把内容塞进 `NexioDialogEntry`，再由 `states.add(entry)`
                // 挂到 Scaffold 的弹层宿主里，是普通组合节点，没有自己的 Window。
                // 于是 `view.parent as? DialogWindowProvider` 恒为 null，那个 if 分支从没进去过，
                // 等于什么都没做 —— 开关关掉时 Nexio 自带的跟手动画照样播。
                //
                // ── 正确解法 ──
                // Nexio 的 `DialogContentLayout` 用 `NavigationBackHandler(state, isBackEnabled = show)`
                // **无条件注册**（show 只控制是否消费，不控制是否注册），而它的
                // `enablePredictiveBackGesture` 形参被 `BlurBottomSheet` 吞掉了、不透传。
                // 所以只能从外部压制：Compose 的返回分派「后注册者优先」，
                // 在本 wrapper 的内容里挂 [InlineOverlayBackGate]（比库内那层更内层、后注册），
                // 开关关闭时先抢到手势 → 返回键直接关弹窗、全程无跟手收缩位移；
                // 开关打开时不注册任何回调 → Nexio 自带预测动画完整生效。
                //
                // 只挂这一处：所有 Nexio 弹窗最终都经过本 wrapper
                //（TemplateActionSheet 26 处 + 直接调用 17 处，共 43 个调用点），全覆盖且以后新增也自动生效。
                // 2026-12-06 用户「我并没有看到未提交退出确认弹窗」的真因（真机坐实）：
                // Nexio 的返回走的是 `androidx.navigationevent`，与 activity 的 BackHandler
                // 是两套独立分派器，只挂 activity 那条收不到事件。所以「未提交确认」
                // 不能靠 activity 通道，要由内容自己用 navigationevent 的
                // NavigationBackHandler 接分派 —— 见
                // [com.sennagiapp.mgaide.ui.components.OverlayBackConfirmGate]。
                // 2026-12-19 补充：反编译确认 Nexio 的 BlurBottomSheetContent 本身就注册了
                // `NavigationBackHandler(isBackEnabled = show)`，完成回调经 rememberUpdatedState
                // 转发到这里的 onDismissRequest。所以开关打开时 OverlayBackConfirmGate 什么都不挂，
                // 让 Nexio 播跟手动画、完成后再回到业务侧的 requestClose；开关关闭才由它接管。
                InlineOverlayBackGate(enabled = show, onDismissRequest = stableDismissRequest)
                // 顶栏玻璃圆底的滚动信号采集点：挂在内容外圈（比库自己的连接更内层），
                // 能第一时间看到列表的真实 consumed/available；只读不改写，透传原约束。
                // 同时把「弹窗底色 + 内容」录进 Miuix 采样背板，供标题栏圆钮玻璃采样。
                Box(
                    modifier = Modifier
                        .nestedScroll(topBarScrollConnection)
                        .layerBackdrop(sheetGlassBackdrop)
                ) {
                    content()
                }
            }
        }
    }

    // 标题统一走 overlay 自绘（2026-12-11 任务 H：像素对齐小米官方）。
    //
    // ── 为什么必须自绘 ──
    // NexioUI 的标题由 `BlurBottomSheetHeader` 里的 `NexioText(align Center)` 画在写死的
    // `titleBarHeight`（手机 76dp / 平板 74dp）盒子里垂直居中，**没有任何形参能调它的垂直位置**。
    // 而标题栏两颗按钮我们挂了 `-sheetActionVerticalLift` 上抬，标题不动 ——
    // 实测就出现「小米标题与按钮中心差 0.18dp（同一水平线），我们差 8.71dp」。
    //
    // overlay 槽的坐标系 = 卡片顶边、且画在标题栏那层渐变的**上方**（两行标题一直这么走，
    // 位置与库自绘完全重合）。这里把单行标题也搬进来：与库同一几何（同高盒子、居中）重绘，
    // 再整体上抬 [sheetTitleVerticalLift]，落到小米的 34.13dp 一线并与按钮同高。
    // 库的 title 一律置空（见 resolvedTitle），否则会和这层重影。
    // item 2：禁用拉杠上拖时，分别记录「卡片矩形」（overlay 槽 bounds == 卡片）与
    // 「窗口矩形」（flyOverlay 槽铺满窗口），用于把防上拖条带精确定位到手柄区。
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    var flyBounds by remember { mutableStateOf<Rect?>(null) }

    val mergedOverlay: @Composable () -> Unit = {
        Box(
            modifier = if (disableHandleExpand) {
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            } else {
                Modifier
            },
        ) {
            // ── 绘制顺序（2026-12-11 修正）──
            // 标题 → overlay → 拉杠。
            //
            // 库的 overlay 槽语义是「画在标题栏之上、拖拽把手之下」（NexioUI
            // BlurBottomSheet.kt:98-105）。这里原先写成 overlay() 打头，于是主弹窗的标题
            // 被后画的一层压住 —— 用户「进入『全部』二级页或详情页后，新一页的顶部标题
            // 没能覆盖旧的」就是这个。顺序归位后，覆盖卡片（自带完整标题栏）压住主标题，
            // 自绘拉杠仍在最上层可见。
            // 空标题的弹窗（极少数只给按钮不给标题的调用点）不占这层，保持原样。
            if (title.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTablet) 74.dp else 76.dp)
                        .offset(y = -sheetTitleVerticalLift),
                    contentAlignment = Alignment.Center,
                ) {
                    if (subtitle == null) {
                        // 单行标题：与库完全同参（同一 fontSize / 字重 / 对齐 / 颜色）。
                        NexioText(
                            text = title,
                            fontSize = NexioTheme.textStyles.title4.fontSize,
                            fontWeight = FontWeight.Medium,
                            color = NexioTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        val baseScheme = if (sheetIsDark) NexioDarkColorScheme else NexioLightColorScheme
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NexioText(
                                text = title,
                                fontSize = NexioTheme.textStyles.title4.fontSize,
                                fontWeight = FontWeight.Medium,
                                color = NexioTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            NexioText(
                                text = subtitle,
                                modifier = Modifier.padding(top = 2.dp),
                                fontSize = 13.sp,
                                // 副标题色直读原始色板：本层 ambient 的 onSurfaceVariantSummary
                                // 已被 chrome 覆盖成弹窗底色（为让库拉杠隐形），不能用它。
                                color = baseScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            // overlay 不挂任何指针修饰符：一旦挂 pointerInput/clickable 就参与命中测试，
            // 会把压在下面的库手柄拦掉，「上拖展开 / 下拉关闭」立刻失效。
            overlay()
            // ── 拉杠像素对齐小米官方（2026-12-11）──
            //
            // 同口径实测（1dp = 2.8125px，卡片顶边 MIUI=732 / MGAide=985）：
            //   · 小米：宽 160px = 56.89dp，实心高 8px ≈ 2.84dp，中心距卡顶 19.5px = 6.93dp
            //   · 我们（库自绘）：宽 136px = 48.36dp，高 12px ≈ 4.27dp，中心距卡顶 32px = 11.38dp
            //   ⇒ 偏窄 8.5dp、偏厚 1.4dp、偏低 4.45dp。
            //
            // 库拉杠写死在 `BottomSheetContentLayout.kt:268`（BlurBottomSheetDragHandle）：
            // 外层 22dp 盒（zIndex 3f）、杠体高 4dp、宽取 `pressWidth` 初值 45f，无形参可调。
            //
            // ⚠️ 关键教训：这个 fork 里库杠**渲染在 overlay（zIndex 10f）之上** ——
            // 实测用全宽不透明色块都盖不住它（zIndex 在本 fork 不跨这两层生效）。
            // 所以「遮盖」路线彻底走不通，改为**从颜色源让库杠隐形**：
            // 杠色 = onSurfaceVariantSummary.copy(alpha=0.2f)，在 chrome 作用域内把这个色字段
            // 换成弹窗底色（见 sheetBody），库杠即与背景同色不可见。
            //
            // 这里（overlay 槽）只负责按小米几何**自绘一条**。⚠️ 本槽也在那个被覆盖的
            // NexioTheme 作用域里，读 NexioTheme 会拿到被改的底色 → 必须直读原始色板。
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val barShift = (maxWidth - sheetDragHandleWidth) / 2
                val baseScheme = if (sheetIsDark) NexioDarkColorScheme else NexioLightColorScheme
                Box(
                    modifier = Modifier
                        .offset(x = barShift, y = sheetDragHandleTop)
                        .width(sheetDragHandleWidth)
                        .height(sheetDragHandleHeight)
                        .clip(ContinuousRoundedRectangle(sheetDragHandleHeight / 2))
                        .background(
                            baseScheme.onSurfaceVariantSummary.copy(alpha = 0.2f),
                        ),
                )
            }
        }
    }

    // item 2 条带：只在启用时才给 flyOverlay 套一层（其余调用点组合树原样）。
    val resolvedFlyOverlay: @Composable () -> Unit = if (disableHandleExpand) {
        {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { flyBounds = it.boundsInWindow() },
            ) {
                HandleExpandGuardBand(cardBounds = cardBounds, flyBounds = flyBounds)
                flyOverlay()
            }
        }
    } else {
        flyOverlay
    }
    // Nexio 的 title 一律置空（避免与 overlay 自绘标题重影）；
    // 侧板（MgaideSidePanel）没有 overlay 槽、自己画标题，所以继续拿原始 title。
    // 有副标题时同样只走 overlay（见 mergedOverlay）。
    val resolvedTitle = ""
    val sidePanelTitle = title

    val sheetBody: @Composable () -> Unit = {
        // 2026-12-12 用户「之前横屏切回竖屏影响底栏的问题，现在发现在连底弹窗这一块还会复现」：
        //
        // 反编译 nexioui-fork-0.1.1 的 `BlurBottomSheetKt` 确认，卡片在
        // `sheetMaxWidth == Dp.Unspecified` 时给自己挂了
        //     windowInsetsPadding(safeDrawing.only(Horizontal))
        // （字节码 3659-3678：getSafeDrawing → only(Horizontal) → windowInsetsPadding）。
        // 本 Activity 自理 configChanges，旋转后系统有概率不再向 View 树重发 insets
        // （见 MainActivity.onConfigurationChanged 的注释），横屏的挖孔左右边距就留在竖屏上
        // —— 卡片于是被整体右推（实测左边距 113px / 右边距 0，弹窗右侧出界）。
        //
        // 与底栏同一套解法（MgBlurBottomBar.consumeHorizontalInsets）：在外层精准消费掉
        // displayCutout ∪ safeDrawing 的 Horizontal 部分，库内部那段 padding 读到 0，
        // 卡片左右边距回归由 sheetMaxWidth / 外层容器决定，与 mini 播放器同源。
        //
        // 只在**竖屏**消费：竖屏挖孔在顶部，横向本就没有需要避让的东西；横屏挖孔确实在左右，
        // 那里必须保留避让，否则内容会钻到挖孔底下。判据用 containerSize 宽高关系
        // （自理 configChanges 的 ROM 上 Configuration 字段会停在旋转前的旧值）。
        val insetsWindowSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
        val insetsPortrait = insetsWindowSize.height >= insetsWindowSize.width
        Box(
            modifier = if (insetsPortrait) {
                Modifier.consumeWindowInsets(
                    WindowInsets.displayCutout
                        .union(WindowInsets.safeDrawing)
                        .only(WindowInsetsSides.Horizontal)
                )
            } else {
                Modifier
            }
        ) {
        // 拉杠隐形方案（2026-12-11）：库拉杠（BlurBottomSheetDragHandle）写死在 zIndex 3f 的
        // 手柄盒里，实测它渲染在 overlay（zIndex 10f）**之上** —— 任何遮盖都盖不住它。
        // 唯一可靠的办法是从颜色源下手：杠色 = `onSurfaceVariantSummary.copy(alpha = 0.2f)`。
        // ⚠️ 注意 copy(alpha=0.2f) 会**覆盖**掉 alpha：传 Transparent 会变成「半透明黑」而非隐形。
        // 正确做法是传**弹窗底色本身** —— 底色@0.2 叠在底色上 = 底色，完全隐形。
        // 再用 overlay 自绘小米几何的杠（mergedOverlay 里直接用原始色板，避免读到本覆盖）。
        // 只动这一个字段，其余色板字段照搬标准值，库的标题/按钮/内容不受影响。
        // 内容区 cappedContent 内部另有一层 `NexioTheme(isDark = sheetIsDark)`，会自动恢复标准色板。
        val chromeBarBlendColor = sheetBackgroundColor
            ?: if (NexioTheme.isDynamicColor) {
                NexioTheme.colorScheme.surfaceContainer
            } else if (sheetIsDark) {
                Color(0xFF1E1E1E)
            } else {
                Color(0xFFF2F2F2)
            }
        val chromeColorScheme = remember(sheetIsDark, chromeBarBlendColor) {
            val base = if (sheetIsDark) NexioDarkColorScheme else NexioLightColorScheme
            base.copy(onSurfaceVariantSummary = chromeBarBlendColor)
        }
        NexioTheme(isDark = sheetIsDark, colorScheme = chromeColorScheme) {
            // 2026-12-06 用户「弹窗里的配色也没有接入主题的配色」：容器此前只提供
            // NexioTheme，从不提供 MiuixTheme —— 弹窗内的 miuix 部件（玻璃下拉菜单、
            // 下拉项文字/按压色、miuix Button 等）拿到的是**调用点**的 ambient，
            // 也就是全局深浅，播放页的局部深浅（darkTheme 形参）改不动它们。
            // 这里按弹窗自身的明暗补一套 miuix 配色，弹窗内外观与主题一致。
            // MiuixTheme 是纯 CompositionLocalProvider，不产生布局节点。
            MiuixTheme(
                colors = if (sheetIsDark != com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
                    com.sennagiapp.mgaide.ui.components.miuixColorsFromMaterial(
                        cs = com.sennagiapp.mgaide.ui.theme.aideColorSchemeForDark(sheetIsDark),
                        darkTheme = sheetIsDark,
                    )
                } else {
                    MiuixTheme.colorScheme
                },
            ) {
                    if (sideAligned && !isTablet) {
                        MgaideSidePanel(
                show = show,
                title = sidePanelTitle,
                sideWidth = sideSheetWidth.takeIf { it != Dp.Unspecified } ?: 320.dp,
                sheetBackgroundColor = sheetBackgroundColor,
                startAction = paddedStartAction,
                endAction = paddedEndAction,
                onDismissRequest = stableDismissRequest,
                content = cappedContent,
            )
        } else if (isTablet && !bottomFlush) {
            BlurBottomSheetTablet(
                show = show,
                title = resolvedTitle,
                dimBackground = dimBackground,
                sheetBackgroundColor = sheetBackgroundColor,
                sheetMaxWidth = sheetMaxWidth.takeIf { it != Dp.Unspecified } ?: 560.dp,
                sheetMaxHeight = sheetMaxHeight,
                isBottomAligned = isBottomAligned,
                onDismissRequest = stableDismissRequest,
                startAction = paddedStartAction,
                endAction = paddedEndAction,
                onSheetContentBackdropCreated = onSheetContentBackdropCreated,
                overlay = mergedOverlay,
                collapseProgress = collapseProgress,
                collapsedHeight = collapsedHeight,
                flyOverlay = resolvedFlyOverlay,
                content = cappedContent,
            )
        } else {
            BlurBottomSheet(
                show = show,
                title = resolvedTitle,
                dimBackground = dimBackground,
                sheetBackgroundColor = sheetBackgroundColor,
                sheetMaxWidth = sheetMaxWidth,
                onDismissRequest = stableDismissRequest,
                startAction = paddedStartAction,
                endAction = paddedEndAction,
                onSheetContentBackdropCreated = onSheetContentBackdropCreated,
                overlay = mergedOverlay,
                collapseProgress = collapseProgress,
                collapsedHeight = collapsedHeight,
                flyOverlay = resolvedFlyOverlay,
                // 2026-12-03 用户「播放界面编辑模式时的背景和外观弹窗现在都太高了，对齐功能弹窗」：
                // NexioUI 的**手机版** BlurBottomSheet 根本没有 sheetMaxHeight 形参（只有平板版有），
                // 所以调用方传进来的高度上限在手机上一直被静默丢弃 ——
                // 内容短的弹窗（功能）看着正常，内容长/带 fillMaxSize 的（外观、背景）就直接顶到
                // 窗口容器高，整屏铺满。
                // 这里补上：显式给了上限才生效（Dp.Unspecified 保持库的默认行为，其余 43 个
                // 调用点完全不受影响）。
                content = if (sheetMaxHeight != Dp.Unspecified) {
                    {
                        Box(modifier = Modifier.heightIn(max = sheetMaxHeight)) {
                            cappedContent()
                        }
                    }
                } else {
                    cappedContent
                },
            )
                }
            }
        }
        }
    }
    // 上抬 / 下压（见 [lift] 的 KDoc）：0 时不套 Box，其余调用点组合树原样。
    // 侧板分支不吃 lift（8.6.639）：lift 是给贴底弹窗「往上抬 20dp」用的，侧板本来就
    // 全高——被 offset 上推后顶部圆角整体推出屏幕外（左上角看着是直角）、底部露出
    // 20dp 缺口（看着「没沉浸导航栏」）。全高形态与 lift 语义互斥，直接跳过。
    if (lift == 0.dp || (sideAligned && !isTablet)) {
        sheetBody()
    } else {
        Box(modifier = Modifier.offset(y = -lift)) { sheetBody() }
    }
}

/**
 * 「禁用拉杠上拖成全屏」的透明拦截条带（见 [MgaideBlurBottomSheet] 的 disableHandleExpand）。
 *
 * 几何：窗口坐标下与卡片手柄区完全重合的一条 22dp 高矩形（= sheetDragHandleAreaHeight），
 * 左右各让开 64dp 给标题栏的 startAction / endAction 按钮，按钮点击不受影响。
 *
 * 分发：跑在 `PointerEventPass.Initial` —— 全局先于 Main pass，而 NexioUI 手柄的
 * `draggable` / `awaitFirstDown` 都跑在 Main。上拖越过 touchSlop 时把该批 change 全部
 * consume 掉，把手在 Main 拿到的全是 isConsumed → `awaitTouchSlopOrCancellation` 返回
 * null → 永不 beginDrag() → 档位涨不上去。往下不消费，`dismissOffset` 照常累积
 * ⇒ 「下拉关弹窗」原样保留。
 */
@Composable
private fun HandleExpandGuardBand(cardBounds: Rect?, flyBounds: Rect?) {
    if (cardBounds == null || flyBounds == null) return
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .offset(
                x = with(density) { (cardBounds.left - flyBounds.left).toDp() },
                y = with(density) { (cardBounds.top - flyBounds.top).toDp() },
            )
            .width(with(density) { cardBounds.width.toDp() })
            .height(sheetDragHandleAreaHeight)
            .padding(horizontal = 64.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var downY = Float.NaN
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        when {
                            change.changedToDownIgnoreConsumed() -> downY = change.position.y
                            !change.pressed -> downY = Float.NaN
                            !downY.isNaN() &&
                                change.position.y - downY < -viewConfiguration.touchSlop ->
                                event.changes.forEach { it.consume() }
                        }
                    }
                }
            },
    )
}

/**
 * 弹窗底色 —— 与 NexioUI 完全同一套取值。
 *
 * 2026-11-24 用户反馈「你这个盖上去的和小部件弹窗要一样高，一样的材质」：
 * 推入层不再复用整个 BlurBottomSheet（那样会连带带来「从底部升起」的位移动画、
 * 自带的阴影、以及重复的 DialogLayout 导致预测性返回失效），而是自己画背景，
 * 但**颜色/圆角必须与 NextioUI 的整卡一致**，所以照抄这里的公式
 * （BlurBottomSheet.kt:190-196）：莫奈取 surfaceContainer，否则暗 #1E1E1E / 亮 #F2F2F2。
 */
@Composable
internal fun nexioSheetBgColor(): Color {
    // 动态取色：莫奈 surfaceContainer（深浅由 ambient 色板自带，无需单独取 isDark）。
    if (NexioTheme.isDynamicColor) return NexioTheme.colorScheme.surfaceContainer
    return nexioSheetBgColor(NexioTheme.isDark)
}

/**
 * 按**显式深浅**取弹窗底色（不读 ambient 的 NexioTheme.isDark）。
 *
 * 2026-12-11 用户「新介入的 Melox 模糊似乎没有做程序内夜间模式的接入。播放界面的评论区
 * 回复弹窗，系统浅色、程序深色 / 仅播放界面深色时，关闭钮的圆形玻璃底是亮的」：
 * 那个圆钮的玻璃底采样背板（[LocalMgaideSheetBlurBackdrop]）底色必须是**弹窗自身**的底色。
 * 但采样背板在函数体顶部录制（`NexioTheme(sheetIsDark)` **之外**），旧代码用
 * `nexioSheetBgColor()` 读的是调用点 ambient 的 `NexioTheme.isDark` —— 播放页深色、系统浅色
 * 时 ambient 仍是浅色，于是背板底色录成亮白，圆钮采到亮色就发白。侧板因在 `NexioTheme` 内
 * 无此问题；这里补一个显式 isDark 的重载，让背板底色跟随 [sheetIsDark]。
 *
 * 动态取色时深浅由色板自带，调用方仍用 ambient 版本即可（见上）。
 */
internal fun nexioSheetBgColor(isDark: Boolean): Color {
    return if (isDark) Color(0xFF1E1E1E) else Color(0xFFF2F2F2)
}

/** 弹窗圆角：NexioUI 固定 ContinuousRoundedRectangle(36.dp)（BlurBottomSheet.kt:201）。 */
internal val nexioSheetShape: Shape = ContinuousRoundedRectangle(36.dp)

/**
 * 弹窗内容的统一高度 = **占满全屏**（2026-11-24 用户反馈「这个连底弹窗它确实还没达到
 * 占全屏啊。课程表的添加课程弹窗没有写占全屏的写法吗」）。
 *
 * 结论：课程表弹窗也没有任何「占全屏」的写法 —— 它是内容长、把 NexioUI 的容器上限
 * 顶满了。NexioUI 的容器上限是**整屏高度**（BlurBottomSheet.kt:304 的
 * heightIn(max = windowInfo.containerSize.height)），卡片再被下移
 * 「状态栏 + 5dp」（:291）。所以内容取 屏高 − 状态栏 − 5dp 就是「占满全屏」，
 * 与共享层 resolvedContentCap 完全同一个值。
 */
@Composable
internal fun nexioSheetFullHeight(): Dp {
    // 2026-11-24 用户对比截图指出「根本就没全屏」：
    // 内容高度 = 完整的容器高度（windowInfo.containerSize.height），一点不扣。
    // 卡片的「状态栏 + 5dp」下移是绘制变换（BlurBottomSheet.kt:291），不改测量约束；
    // 内容只有撑满整个容器，卡片顶部才会顶到状态栏正下方 —— 课程表弹窗正是如此。
    val containerHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    return containerHeight.coerceAtLeast(240.dp)
}

/**
 * 弹层宿主。
 *
 * NexioUI 的 DialogLayout 在没有宿主时会退回就地绘制；MGAide 的弹窗本来就画在
 * 根 Box 的 zIndex 高层，不需要额外宿主。这里仅保留 miuix 浮层宿主，
 * 让弹窗内的下拉菜单（OverlayCascadingListPopup）有地方绘制。
 */
@Composable
internal fun SheetPopupHost(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        MiuixPopupUtils.MiuixPopupHost()
    }
}

/**
 * 手机横屏编辑面板的右侧滑入侧板（2026-12-05 用户「形态参考旧的，容器控件用新的」）。
 *
 * 形态复刻旧版自研 sideAligned 抽屉：右侧全高、宽 3/8 屏宽、左缘圆角，从屏幕右缘
 * 滑入滑出；标题栏是覆盖在内容之上的独立层，内容用 [sheetTitleBarInset] 顶距避让、
 * 底部让开导航栏 —— 与 Nexio 贴底弹窗同口径。容器本体不走 NexioUI 的 detent 模型
 *（那是按竖屏窗口设计的，横屏窗口下不可靠），视觉参数（圆角/标题字号/按压反馈）
 * 仍取 Nexio 口径；内容 lambda 直接复用 [MgaideBlurBottomSheet] 的统一包装
 *（NexioTheme + 标题栏顶距 + 返回门控），所以面板内所有控件依然是 Nexio 控件。
 */
@Composable
private fun MgaideSidePanel(
    show: Boolean,
    title: String,
    sideWidth: Dp,
    sheetBackgroundColor: Color?,
    startAction: (@Composable () -> Unit)?,
    endAction: (@Composable () -> Unit)?,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val panelShape = androidx.compose.foundation.shape.RoundedCornerShape(
        topStart = 26.dp, topEnd = 0.dp, bottomEnd = 0.dp, bottomStart = 26.dp,
    )
    // 底色走 Nexio 口径（nexioSheetBgColor 读外层 NexioTheme.isDark）：暗色时 #1E1E1E，
    // 与贴底弹窗整卡同色——原先读 Miuix ambient（app 全局主题），播放页局部暗色时面板仍亮。
    val panelColor = sheetBackgroundColor ?: nexioSheetBgColor()
    // 窗口 edge-to-edge：顶部内容要让开状态栏（标题栏覆盖层同样下压到状态栏之下）。
    // 底部手势条区域不需要侧板出 inset——内容（EditSheetScaffold）的滚动尾距已含导航栏。
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // ── 预测性返回（2026-12-12 用户「这俩弹窗的动画也没有接入预测性返回开关」）──
    //
    // 本面板是**纯自定义实现**（不是 Nexio 的 BlurBottomSheet），此前只有
    // `AnimatedVisibility` 的入场/退场补间，系统返回手势跟手这一层完全没做 ——
    // 于是开关打开时，手机横屏这个形态的编辑弹窗没有任何预测动画。
    //
    // 这里补上与其余弹窗同一套语义（见 InlineOverlayBackGate 的开关口径）：
    //  · 开关打开 → 挂 PredictiveBackHandler 吃 progress，面板跟手右移、手势提交后关闭；
    //  · 开关关闭 → 不挂，由外层 InlineOverlayBackGate 的 BackHandler 直接收起（无跟手）。
    // 进度用 Animatable 而不用 animateFloatAsState：手势取消时要能原地回弹，
    // 而 target 驱动的那套在取消时也会平滑回 0，两者等价，但 Animatable 便于 snapTo。
    val predictiveBackEnabled = com.sennagiapp.mgaide.ui.theme
        .rememberPredictiveBackEnabledState().value
    val sideBackProgress = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    // 关掉面板或手势取消后把进度复位，避免下次打开时带着上次的位移
    androidx.compose.runtime.LaunchedEffect(show) {
        if (!show) sideBackProgress.snapTo(0f)
    }
    if (show && predictiveBackEnabled) {
        androidx.activity.compose.PredictiveBackHandler(enabled = true) { events ->
            try {
                events.collect { event ->
                    when (event) {
                        is androidx.activity.BackEventCompat -> {
                            // 侧板在右边，返回手势从左往右划 → 进度越大越往右推
                            sideBackProgress.snapTo(event.progress.coerceIn(0f, 1f))
                        }
                        else -> Unit
                    }
                }
                // flow 正常结束 = 手势提交（取消时会被 cancel 掉，走不到这里）
                onDismissRequest()
            } catch (e: kotlinx.coroutines.CancellationException) {
                // 手势取消：回弹到原位
                sideBackProgress.animateTo(0f, androidx.compose.animation.core.tween(180))
                throw e
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 面板外点击关闭（淡入淡出的透明拦截层）
        androidx.compose.animation.AnimatedVisibility(
            visible = show,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures {
                            onDismissRequest()
                        }
                    },
            )
        }
        // 右侧滑入的面板本体（滑距 = 侧板宽度）
        androidx.compose.animation.AnimatedVisibility(
            visible = show,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(sideWidth)
                // 预测性返回跟手位移：progress 0→1 时面板整体右移一个板宽，与系统手势同步。
                // 放在 AnimatedVisibility 的 modifier 上（不是内部 Box），
                // 这样入场/退场补间与手势位移各走各的，互不干扰。
                .graphicsLayer {
                    translationX = sideBackProgress.value * size.width
                },
            enter = androidx.compose.animation.slideInHorizontally(
                animationSpec = androidx.compose.animation.core.tween(350),
            ) { it } + androidx.compose.animation.fadeIn(
                androidx.compose.animation.core.tween(280),
            ),
            exit = androidx.compose.animation.slideOutHorizontally(
                animationSpec = androidx.compose.animation.core.tween(280),
            ) { it } + androidx.compose.animation.fadeOut(
                androidx.compose.animation.core.tween(220),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(panelShape)
                    .background(panelColor)
                    .border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f), panelShape),
            ) {
                // 标题栏覆盖层（整体压到状态栏之下；内容用 sheetTitleBarInset + 状态栏顶距避让）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .height(56.dp)
                        .align(Alignment.TopStart)
                        .padding(horizontal = sheetActionHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (startAction != null) {
                        Box(modifier = Modifier.offset(y = -sheetActionVerticalLift)) { startAction() }
                    }
                    Text(
                        text = title,
                        fontSize = NexioTheme.textStyles.title4.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = NexioTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    if (endAction != null) {
                        Box(modifier = Modifier.offset(y = -sheetActionVerticalLift)) { endAction() }
                    }
                }
                // 内容列：只让状态栏顶距。标题栏 58dp 顶距与手势条底距由内容自己负责
                //（三个编辑面板都走 EditSheetScaffold：滚动内容最前面有 58dp 标题让位、
                // 末尾带 statusbar+导航栏+12dp 的 contentPadding 跟随滚动）——
                // 视口因此通到面板底边：卡片裁切线就是面板边缘，不再有「裁一半 + 底部空条」。
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.height(statusBarTopPadding))
                    Box(modifier = Modifier.weight(1f)) { content() }
                }
            }
        }
    }
}
