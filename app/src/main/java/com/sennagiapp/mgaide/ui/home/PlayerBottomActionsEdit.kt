package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.os.Build
import android.view.View
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import com.haooz.nexioui.arrowpreference.ArrowPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.haooz.nexioui.switch.SwitchDefaults
import com.haooz.nexioui.switchpreference.SwitchPreference
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.card.CardDefaults
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.overscroll.overScrollVertical
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.MgSlider
import com.sennagiapp.mgaide.ui.components.MgSwitch
import com.sennagiapp.mgaide.ui.settings.PlaybackStyle
import com.sennagiapp.mgaide.ui.settings.PlayerBottomAction
import com.sennagiapp.mgaide.ui.settings.PlayerBottomActionsConfig
import com.sennagiapp.mgaide.ui.settings.PlayerThemeMode
import com.sennagiapp.mgaide.ui.settings.ImmersiveLandscapeMode
import com.sennagiapp.mgaide.ui.settings.rememberImmersiveLandscapeModeState
import com.sennagiapp.mgaide.ui.settings.setImmersiveLandscapeMode
import com.sennagiapp.mgaide.ui.settings.QuickSwitchGestureMode
import com.sennagiapp.mgaide.ui.settings.rememberQuickSwitchGestureModeState
import com.sennagiapp.mgaide.ui.settings.rememberQuickSwitchGestureState
import com.sennagiapp.mgaide.ui.settings.setQuickSwitchGestureEnabled
import com.sennagiapp.mgaide.ui.settings.setQuickSwitchGestureMode
import com.sennagiapp.mgaide.ui.settings.rememberAudioSettingsState
import com.sennagiapp.mgaide.ui.settings.rememberPlayerThemeModeState
import com.sennagiapp.mgaide.ui.settings.setPlayerThemeMode
import com.sennagiapp.mgaide.ui.settings.rememberDisableRotatingCoverState
import com.sennagiapp.mgaide.ui.settings.setDisableRotatingCover
import com.sennagiapp.mgaide.ui.player.VinylDiscStyle
import com.sennagiapp.mgaide.ui.player.rememberVinylDiscStyleState
import com.sennagiapp.mgaide.ui.settings.rememberKaraokeLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberLyricsBlurEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberLyricsTranslationEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberGlowLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberPlaybackDemoEnabledState
import com.sennagiapp.mgaide.ui.settings.setGlowLyricsEnabled
import com.sennagiapp.mgaide.ui.settings.setPlaybackDemoEnabled
import com.sennagiapp.mgaide.ui.settings.rememberSongTitleMarqueeDisabledState
import com.sennagiapp.mgaide.ui.settings.setSongTitleMarqueeDisabled
import com.sennagiapp.mgaide.ui.settings.setLyricFontScale
import com.sennagiapp.mgaide.ui.settings.setLyricFontWeight
import com.sennagiapp.mgaide.ui.settings.LYRIC_FONT_SCALE_MAX
import com.sennagiapp.mgaide.ui.settings.LYRIC_FONT_SCALE_MIN
import com.sennagiapp.mgaide.ui.settings.LYRIC_FONT_WEIGHT_MAX
import com.sennagiapp.mgaide.ui.settings.LYRIC_FONT_WEIGHT_MIN
import com.sennagiapp.mgaide.ui.settings.LYRIC_FONT_WEIGHT_STEP
import com.sennagiapp.mgaide.data.playback.PLAYBACK_SPEED_VALUES
import com.sennagiapp.mgaide.ui.settings.rememberLyricFontScaleState
import com.sennagiapp.mgaide.ui.settings.rememberLyricFontWeightState
import com.sennagiapp.mgaide.ui.settings.rememberLyricsCenterAlignedState
import com.sennagiapp.mgaide.ui.settings.rememberPlaybackSpeedState
import com.sennagiapp.mgaide.ui.settings.setLyricFontScale
import com.sennagiapp.mgaide.ui.settings.setLyricFontWeight
import com.sennagiapp.mgaide.ui.settings.setLyricsCenterAligned
import com.sennagiapp.mgaide.ui.settings.setPlaybackPauseFade
import com.sennagiapp.mgaide.data.playback.setPlaybackSpeedPref
import com.sennagiapp.mgaide.ui.settings.rememberPlaybackStyleState
import com.sennagiapp.mgaide.ui.settings.rememberArtworkSwitchStyleState
import com.sennagiapp.mgaide.ui.settings.savePlayerBottomActions
import com.sennagiapp.mgaide.ui.settings.setKaraokeLyricsEnabled
import com.sennagiapp.mgaide.ui.settings.setLyricsBlurEnabled
import com.sennagiapp.mgaide.ui.settings.setLyricsTranslationEnabled
import com.sennagiapp.mgaide.ui.settings.setPlaybackStyle
import com.sennagiapp.mgaide.data.playback.setSeekBarMode
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons





import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable




/**
 * 播放界面「编辑模式」——**完全复刻** NexioSchedule `CustomizeScheduleScreen`（课表外观编辑页）：
 *
 * - 页面深色底 `0xFF1A1A1A`，界面内容缩放为居中圆角预览卡
 *   （复刻 cardScaleAnim：进入 1→0.65→0.75，退出 →1；圆角 = 屏幕圆角 × 缩放）；
 * - 顶栏（top = 状态栏+16dp、horizontal 20dp）：左侧单个「返回」84×40 白 8% 胶囊
 *   （2026-11-02 用户口径去掉右「应用」、原「取消」改名「返回」；中段切换胶囊更早已改成横滑）；
 * - 底部工具行（cutout 后滑入，bottom 30dp / offset y 7dp / 模糊 8dp→0 / alpha 0→1）：
 *   [56dp 圆钮][4dp][36×2dp 分隔线][4dp][56dp 圆钮][10dp][56dp 圆钮]，
 *   颜色 `0xFF363636`；第一钮（背景面板）恒为灰底 + 背景图标，不随档位变红/变 ✕；
 * - 面板 = MgaideBlurBottomSheet（外观 / 功能），内容为 `0xFF303030` SheetCard + 17sp Medium 开关行；
 * - 面板打开时预览卡整体上移 90dp、顶栏淡出（复刻 sheetOffsetY=-90dp + buttonAlpha→0）；
 * - 全部改动只进内存草稿，退出时才落盘：顶栏「返回」与系统返回键是同一条出口（都提交），
 *   底部工具钮只负责打开各面板，不承担退出/清除语义。
 *
 * 缓动统一为 `CubicBezierEasing(0.3f, 0.72f, 0.2f, 1.0f)`（复刻原文件统一 easing）。
 */
internal val EditEasing = CubicBezierEasing(0.3f, 0.72f, 0.2f, 1.0f)

/**
 * 编辑态预览卡的**稳态缩放**（长按封面进编辑时缩到多小）。
 *
 * 平板 0.60、手机竖屏 0.75、手机横屏 0.55（2026-10-30 用户口径"特殊优化一下手机横屏下的
 * 编辑，画面可以更小一点" —— 右侧还要留给面板抽屉）。
 *
 * 抽成函数是为了让「设置-播放样式详情页 → 编辑样式」的**下沉页**用同一档（2026-11-04 用户口径：
 * "下沉幅度、圆角、速度都要和播放界面真正长按时的对齐"）。两处各写一份数值，迟早会漂。
 */
internal fun playerEditSteadyScale(
    isWideScreen: Boolean,
    isPhoneLandscape: Boolean,
): Float = when {
    isWideScreen -> 0.60f
    isPhoneLandscape -> 0.55f
    else -> 0.75f
}

/**
 * 编辑态 chrome 配色（2026-10-30 用户口径：深浅模式影响的是**播放界面本体**——预览画面、
 * 播放控件、歌词；编辑状态下的按钮/工具行**回到最初的固定深色**，不随主题切换）：
 * - 顶栏「返回」胶囊/标题 = [EditChrome]（White）；
 * - 底部工具钮/分隔线 = [EditToolColor]（0xFF363636）、图标 White，四个钮都不随状态变色。
 * 外观/功能面板（miuix 连底弹窗）仍跟随全局主题，与设置页同源。
 */

/** 编辑态顶栏白（复刻 CustomizeScheduleScreen 的 Color.White：返回胶囊 White 8% 底 + 白字、标题白） */
internal val EditChrome = Color.White

/** 工具钮灰底 / 分隔线（复刻 Color(0xFF363636)） */
internal val EditToolColor = Color(0xFF363636)

@Stable
internal class PlayerBottomActionsEditState {
    var active by mutableStateOf(false)
        private set
    var order: List<PlayerBottomAction> by mutableStateOf(PlayerBottomActionsConfig.DEFAULT.order)
        private set
    var hidden: Set<PlayerBottomAction> by mutableStateOf(emptySet())
        private set

    /** 当前打开的面板（外观 / 功能；null = 关闭） */
    var panel by mutableStateOf<EditPanel?>(null)

    /** 拖拽中的按钮（编辑行据此给拖拽芯片抬层级 + 放大，未拖拽芯片走槽位弹簧动画） */
    var draggingAction by mutableStateOf<PlayerBottomAction?>(null)

    // ── 编辑页编排动画（复刻 CustomizeScheduleScreen 386-409 行的同名 Animatable）──
    /** 预览卡缩放：进入 1→0.65→0.75，退出 →1（复刻 cardScaleAnim，初值即 0.65 的口径改为从全屏进入） */
    val cardScale = Animatable(1f)
    /** 标题透明度：进入淡入、cutout 淡出（复刻 titleFadeAnim/titleAlphaAnim） */
    val titleAlpha = Animatable(0f)
    /** 底部工具行透明度（复刻 toolAlphaAnim） */
    val toolAlpha = Animatable(0f)
    /** 底部工具行上移距离 dp（复刻 toolOffsetYAnim，80dp→0） */
    val toolOffsetY = Animatable(0f)
    /** 底部工具行模糊半径 dp（复刻 toolBlurAnim，8→0） */
    val toolBlur = Animatable(0f)
    /** 开洞时预览卡上移量 dp（复刻 cutoutOffsetY：开洞 -10dp，退出回 0） */
    val cutoutOffsetY = Animatable(0f)
    /**
     * 顶栏飞入飞出缩放（复刻 buttonScaleAnim：入场 1.5→1 延迟 200ms/450ms，退场 1→1.5）。
     * 缩放必须挂在 **fillMaxSize 包裹层 + 屏幕中心 pivot**（参考 952-963 行
     * TransformOrigin(0.5f, 0.5f)）——挂在自己身上 pivot 会变成行中心，轨迹退化成水平横飞。
     */
    val buttonScale = Animatable(1f)
    /**
     * 顶栏/工具行整体透明度。参考项目的入场飞行动画发生在不透明快照遮罩后面
     * （遮罩 t=680ms 淡出时按钮已全部就位）——所以入场不播飞行，收缩完成后整层揭示；
     * 退场才播按钮飞出（buttonScale 1→1.5）+ 整层淡出。
     */
    val chromeAlpha = Animatable(0f)
    /** 退场动画进行中（覆盖层保持组合直到动画播完） */
    var exiting by mutableStateOf(false)
    /**
     * 本轮回合来自「编辑样式」外部入口（整屏淡入淡出），不是长按进入。
     * 入场不播飞入/延迟编排（整屏还在淡入，第一眼就该是缩小后的编辑态）；
     * 退场走"快速放大 + 整屏同时淡出"，由宿主据此触发播放界面的淡出关闭。
     */
    var stylePreviewEntry by mutableStateOf(false)
        private set
    /** 编辑态「开洞」阶段：底部工具行是否可见 */
    var cutoutActive by mutableStateOf(false)
    /** 深色底是否可见（进入置 true，退出动画完成后置 false） */
    var backdropVisible by mutableStateOf(false)

    fun enter(saved: PlayerBottomActionsConfig) {
        order = saved.order
        hidden = saved.hidden
        panel = null
        draggingAction = null
        // 复位上一次被打断的退场标记，避免带着 exiting 进入新一轮编辑
        exiting = false
        stylePreviewEntry = false
        active = true
    }

    /** 「编辑样式」入口：与长按同一套编辑态，入场交给播放界面的整屏淡入承担。 */
    fun enterStylePreview(saved: PlayerBottomActionsConfig) {
        enter(saved)
        stylePreviewEntry = true
    }

    /** 「编辑样式」退场编排播完后复位（下一次长按进入要走普通入场编排）。 */
    fun endStylePreview() {
        stylePreviewEntry = false
    }

    /** 退出编辑页的唯一出口（顶栏「返回」与系统返回键）：把草稿落盘再退场。 */
    fun commit(context: Context) {
        savePlayerBottomActions(context, order, hidden)
        beginExit()
    }

    /**
     * 退出编辑：`exiting` 必须和 `active = false` **在同一帧**一起生效。
     *
     * 原先 `exiting` 是在宿主的 `LaunchedEffect(active)` 里才置 true（晚一帧），
     * 中间就空出一帧"非编辑态"：预览卡属性被重置（缩放/位移/裁剪）、页内背景撤销，
     * 下一帧又被退出编排改回编辑态 —— 表现就是返回时侧边预览卡闪一下
     *（2026-10-26 用户反馈）。系统栏的 show/hide 已随「系统导航栏全程常显」一并撤掉
     *（2026-10-27），这条同帧规则现在只服务于画面编排的连续性。
     */
    private fun beginExit() {
        if (active) exiting = true
        active = false
        panel = null
        draggingAction = null
    }

    fun toggleHidden(action: PlayerBottomAction) {
        hidden = if (action in hidden) hidden - action else hidden + action
    }

    /** 把 [item] 移到 [newIndex]（钳制到有效范围；位置不变时不写 state）。 */
    fun moveTo(item: PlayerBottomAction, newIndex: Int) {
        val from = order.indexOf(item)
        val to = newIndex.coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return
        val next = order.toMutableList()
        next.removeAt(from)
        next.add(to, item)
        order = next
    }

    fun resetToDefaults() {
        order = PlayerBottomActionsConfig.DEFAULT.order
        hidden = emptySet()
    }

    /**
     * 只同步草稿的按钮顺序/显隐，不动面板与入场编排。
     *
     * 演示模式在编辑态里切换：底部按钮是草稿，退出编辑会 commit 落盘 —— 若不在这里同步，
     * 进/出演示写入 prefs 的默认/自定义布局会被退出时的 commit 覆盖回去（2026-11-10）。
     */
    fun seedDraft(config: PlayerBottomActionsConfig) {
        order = config.order
        hidden = config.hidden
    }
}

/**
 * 编辑面板种类：
 * - [APPEARANCE] 外观（显示样式 + 底部按钮布局）
 * - [FUNCTION] 功能（行为开关）
 * - [BACKGROUND] 背景（模糊封面 / 取色流光 / 彩色流光 —— 2026-10-30 用户口径：
 *   底部工具行首钮由「直接切换两态」改成「弹窗式三选」）
 */
internal enum class EditPanel { APPEARANCE, FUNCTION, BACKGROUND }

/**
 * 编辑页覆盖层（不含面板；面板见 [PlayerEditPanels]）：顶栏 + 标题 + 底部工具行。
 * 预览卡不在这一层 —— 它是宿主里被缩放的真实播放界面。
 *
 * [sheetLift]：面板开合进度（0 关 / 1 开），顶栏随它淡出（复刻 buttonAlphaAnim）。
 */
@Composable
internal fun PlayerEditModeOverlay(
    state: PlayerBottomActionsEditState,
    accentColor: Color,
    playMode: Int,
    sheetLift: Float,
    /** 编辑态预览 pager：横滑在这里驱动（预览卡里的控件不能响应，手势必须由本层转交） */
    editPagerState: androidx.compose.foundation.pager.PagerState? = null,
    /**
     * 顶栏顶部内边距。宿主传入的"稳定值"：编辑态会隐藏系统导航栏（状态栏保持常显），
     * 顶部内边距用稳定值兜住，旋转/分屏等 insets 抖动时顶栏按钮也不跳。
     */
    topInset: Dp = 0.dp,
    icon: @Composable (PlayerBottomAction) -> Unit,
) {
    val context = LocalContext.current
    // 演示模式状态：长按底部工具行的「背景」按钮时切换（2026-11-10 用户口径）
    val playbackDemo = rememberPlaybackDemoEnabledState()
    val dragScope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .fillMaxSize()
            // 拦截预览卡里的**真实控件**（仅编辑态）：不能被真的点中。但横向拖动不吞 ——
            // 要转成预览页的横滑平移切换（2026-10-26 用户口径：去掉顶部切换钮，改成横滑查看），
            // pager 的 userScrollEnabled 在编辑态是关的，位移统一由这里 dispatchRawDelta 交给它。
            //
            // ⚠️ 2026-12-07 用户「平板播放界面编辑状态下，那三个弹窗还是无法呼出」：
            // 原实现把 DOWN、每一帧 MOVE、以及 UP **全部** consume 掉了。本层挂在编辑层的
            // **根节点**上，底部工具行的三个按钮是它的子节点 —— 子节点的 `detectTapGestures`
            // 判定点击要拿到**未被消费的 UP**（`waitForUpOrCancellation` 见 consume 就返回
            // null），被本层一吞，三个按钮的 onClick 永不触发。
            // `adb input tap` 只注入 DOWN/UP 两个事件，本层 while 循环来不及 consume 就 break，
            // 所以自动化点击能点中、手指点不中 —— 现象与日志都吻合。
            //
            // 改法：点击只在**预览卡矩形内**才吞（卡里的播放键/进度条不该被点到），
            // 卡外（顶栏、底部工具行）一律放行；横滑位移仍全程消费。
            .then(
                if (state.active) {
                    Modifier.pointerInput(editPagerState, state.cardScale.value) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // 预览卡 = fillMaxSize 以中心缩放 → 命中矩形按当前缩放算
                            val scale = state.cardScale.value
                            val halfW = size.width * scale / 2f
                            val halfH = size.height * scale / 2f
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val inCard = kotlin.math.abs(down.position.x - cx) <= halfW &&
                                kotlin.math.abs(down.position.y - cy) <= halfH
                            // 卡内按下才算"拦截"起点（吞 DOWN 让卡里控件收不到）
                            if (inCard) down.consume()
                            var dragging = false
                            var dxTotal = 0f
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val dx = change.positionChange().x
                                dxTotal += dx
                                if (!dragging && kotlin.math.abs(dxTotal) > slop) dragging = true
                                // 横滑位移始终消费（pager 在编辑态 userScrollEnabled=false）
                                if (dragging && dx != 0f) {
                                    change.consume()
                                    editPagerState?.dispatchRawDelta(-dx)
                                } else if (inCard && !change.pressed) {
                                    // 卡内松手也吞掉，避免抬起被卡里控件判成点击
                                    change.consume()
                                }
                                if (!change.pressed) break
                            }
                            val pager = editPagerState
                            if (dragging && pager != null && pager.pageCount > 1) {
                                // 松手吸附：拖过屏宽 12% 才真的换页，否则回弹原位
                                val passThreshold = size.width * 0.12f
                                val target = when {
                                    kotlin.math.abs(dxTotal) < passThreshold -> pager.currentPage
                                    dxTotal < 0 -> pager.currentPage + 1
                                    else -> pager.currentPage - 1
                                }.coerceIn(0, pager.pageCount - 1)
                                dragScope.launch { pager.animateScrollToPage(target) }
                            }
                        }
                    }
                } else Modifier
            )
            // 用稳定值顶替 statusBarsPadding：insets 短暂归零时按钮不会上跳
            .padding(top = topInset)
            .graphicsLayer { alpha = state.chromeAlpha.value }
    ) {
        // ── 顶栏飞行层：fillMaxSize + 屏幕中心 pivot，返回胶囊从上方左角斜飞入位（复刻 952-963 行）──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = (1f - sheetLift).coerceIn(0f, 1f)
                    scaleX = state.buttonScale.value
                    scaleY = state.buttonScale.value
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
                }
        ) {
            Column {
        // ── 顶栏：返回（复刻 951-1163 行：top=statusBar+16dp、horizontal 20dp）──
        // 中段的预览切换胶囊已移除（2026-10-26 用户口径：改成横滑平移查看）
        // 「应用」钮已去掉（2026-11-02 用户口径："去掉编辑页下右上角的应用按钮，左边的取消改名为返回"）：
        // 只有一个出口，退出时把草稿一并落盘，不再有「改了但没应用」的中间态。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 返回：84×40dp 实色胶囊（与底部工具钮同色，用户口径：不做玻璃）——原始固定白 8% + 白字
            EditPlainCapsule(
                text = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                color = EditChrome.copy(alpha = 0.08f),
                textColor = EditChrome,
                onClick = {
                    state.commit(context)
                },
            )
        }

            // ── 标题（复刻：24sp White Medium，top=statusBar+70dp，cutout 时淡出）──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("播放界面", ja = "再生画面", en = "Player", hk = "播放界面"),
                    color = EditChrome,
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    modifier = Modifier.graphicsLayer {
                        alpha = state.titleAlpha.value * (1f - sheetLift).coerceIn(0f, 1f)
                    },
                )
            }
            }
        }

        // ── 底部：滑出面板 + 工具行（不随顶栏飞行层缩放，BottomCenter 对齐）──
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
        // ── 底部工具行（复刻 1200-1311 行：cutout 后滑入）──
        AnimatedVisibility(
            visible = state.cutoutActive,
            enter = slideInVertically(tween(350, easing = EditEasing)) { it },
            exit = slideOutVertically(tween(250)) { it },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // 14dp 贴底（2026-10-26 用户四轮反馈"还是很高且遮挡卡底"：手机卡底距屏底
                    // 约 83dp，56dp 钮 + 30 = 顶到卡底；降到 14dp 后钮顶 70dp，与卡底留 13dp 间隙）
                    .padding(bottom = 14.dp)
                    .graphicsLayer {
                        alpha = state.toolAlpha.value
                        translationY = state.toolOffsetY.value.dp.toPx()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 复刻：radius=0 时不挂 blur，避免 Modifier.blur 额外建 RenderEffect 离屏层
                val toolBlurModifier =
                    if (state.toolBlur.value > 0.01f) Modifier.blur(state.toolBlur.value.dp)
                    else Modifier
                // 钮 1：背景（2026-10-30 用户口径「改成弹窗式」）——
                // 打开「背景」面板三选（模糊封面 / 取色流光 / 彩色流光）。
                // 2026-11-05：「呼出背景弹窗的按钮不需要变成红色按钮加交叉，保持灰色加图标
                // 就行不用变任何东西」⇒ 恒为 EditToolColor 灰底 + MgaideIcons.Photos，
                // 不再跟随当前背景档变色，也不再有 ✕ 的关闭/清除语义。
                ToolCircle(toolBlurModifier) {
                    BounceIconButton(
                        onClick = {
                            state.panel = EditPanel.BACKGROUND
                        },
                        // 长按这个「背景」按钮 = 开/关演示模式（2026-11-10 用户口径）：
                        // 进入演示会把外观/背景/功能三面板 + 底部按钮布局临时重置为默认，
                        // 退出再还原用户自定义（见 SettingsPrefs 的演示样式快照）。
                        onLongClick = {
                            setPlaybackDemoEnabled(context, !playbackDemo.value)
                        },
                    ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(EditToolColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MgaideIcons.Photos,
                                    contentDescription = tr("背景样式", ja = "背景スタイル", en = "Background style", hk = "背景樣式"),
                                    modifier = Modifier.size(26.dp),
                                    tint = EditChrome,
                                )
                            }
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                ToolCircle(toolBlurModifier) {
                    // 分隔线（复刻 VerticalDivider 36dp 高、2dp 厚、0xFF363636）
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(EditToolColor)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                ToolCircle(toolBlurModifier) {
                    BounceIconButton(
                        onClick = {
                            state.panel = EditPanel.APPEARANCE
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(EditToolColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MgaideIcons.GridView,
                                contentDescription = tr("外观", ja = "外観", en = "Appearance", hk = "外觀"),
                                modifier = Modifier.size(24.dp),
                                tint = EditChrome,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                ToolCircle(toolBlurModifier) {
                    BounceIconButton(
                        onClick = {
                            state.panel = EditPanel.FUNCTION
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(EditToolColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Tune,
                                contentDescription = tr("功能", ja = "機能", en = "Features", hk = "功能"),
                                modifier = Modifier.size(28.dp),
                                tint = EditChrome,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/** 外层 padding(7dp) 承载模糊溢出，内层为工具钮本体（复刻原文件的同款结构）。 */
/**
 * 顶栏胶囊（参考项目 84×40dp 形态，用户口径：去玻璃、去柔性拉伸）：
 * 纯色底 + pressable 按压回弹（与音频页操作按钮同款反馈）。
 */
@Composable
private fun EditPlainCapsule(
    text: String,
    color: Color,
    textColor: Color,
    onClick: () -> Unit,
) {
    // 按压回弹与播放界面收藏键同款（BounceIconButton：按下 0.88 缩小 + 松手 spring 回弹）
    BounceIconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = textColor)
        }
    }
}

@Composable
private fun ToolCircle(outerModifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = Modifier.padding(7.dp).then(outerModifier), content = content)
}


/**
 * 两个底部面板（复刻 1609-1711 行的挂载方式）：「外观」= 显示样式 + 底部按钮布局，「功能」= 行为开关。
 * 面板打开时由宿主把预览卡上移 90dp（复刻 sheetOffsetY=-90dp）。
 */
@Composable
internal fun PlayerEditPanels(
    state: PlayerBottomActionsEditState,
    accentColor: Color,
    playMode: Int,
    // 第二个参数是 tint：由使用点决定（底部按钮编辑器传弹窗文字色，见 PlayerBottomActionsEditorRow）
    icon: @Composable (PlayerBottomAction, Color) -> Unit,
    // 倍速档位变化后由宿主让 ViewModel 立即应用到 MediaController（不等下一首歌）
    onPlaybackSpeedChanged: () -> Unit = {},
    // 编辑态预览 pager（2026-10-30 用户口径：调整哪块画面就自动跳到对应预览页）；
    // 横屏分栏没有 pager，传 null 即不跳
    editPagerState: androidx.compose.foundation.pager.PagerState? = null,
    // 「背景」弹窗横滑预览卡里的实机运行预览：由播放页传入，按档位渲染当前歌曲的
    // 封面 / 取色 / 明暗档（与整屏背景共用同一段渲染代码，不是另画的静态示意图）
    backgroundStylePreview: @Composable (PlaybackStyle, Modifier) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    // 外观设置按皮肤记忆（2026-10-30 用户口径：选择不同主题时，长按编辑里的设置单独记忆）——
    // 读取侧（remember*State）内部经 LocalPlayerSkin 自动取作用域，这里拿 skin 供 setter 写入
    val skin = com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current
    val panelScope = rememberCoroutineScope()

    /**
     * 调整某项设置时把预览切到受影响的页面（0 = 播放界面 / 1 = 歌词界面）：
     * 歌词类（字号/粗细/居中/逐字/模糊/翻译）→ 歌词页；底部按钮 → 播放界面页；
     * 倍速、淡入淡出、进度条点按等纯行为设置不影响画面，不跳。已在目标页时不重跳。
     */
    fun jumpToPreviewPage(page: Int) {
        val pager = editPagerState ?: return
        // 2026-11-18 封面左侧插入评论负一屏后，原逻辑页 0/1（控制区/歌词）整体后移一位；
        // 这里只改映射，调用方传的仍是原来的 0/1 口径，不用逐个改十几处调用点。
        val target = page + 1
        if (pager.currentPage != target) {
            panelScope.launch { pager.animateScrollToPage(target) }
        }
    }

    val closeAction: @Composable () -> Unit = {
        EditSheetCloseButton(onClose = { state.panel = null })
    }
    // 歌词字号/字重二级页（仅外观面板；面板关闭/切走即复位）。
    // lastSubpage：关闭动画期间 editSubpage 已置 null，用它保住正在滑出的那页内容。
    var editSubpage by remember { mutableStateOf<EditSubpage?>(null) }
    var lastSubpage by remember { mutableStateOf(EditSubpage.FONT_WEIGHT) }
    LaunchedEffect(state.panel) {
        if (state.panel != EditPanel.APPEARANCE) editSubpage = null
    }
    val subpageBackAction: @Composable () -> Unit = {
        EditSheetBackButton(onBack = { editSubpage = null })
    }
    // 歌词排版偏好（Melox lyricFontScale / lyricFontWeight / centerLyrics 口径）
    val lyricFontScale = rememberLyricFontScaleState()
    val lyricFontWeight = rememberLyricFontWeightState()
    // 主歌词字号基准随屏幕对角线插值（与播放页同公式：手机 28sp → 平板 34sp），
    // 二级页头部/入口行的显示值 = 基准 × 缩放
    val cfg = LocalConfiguration.current
    // 面板尺寸与落点（2026-10-30 用户口径："显示在屏幕的一半以下的位置的 3/4 位置"，平板同样）：
    // - 手机竖屏：贴底弹窗，高度 = 屏高 × 3/8（即下半屏的 3/4）
    // - 手机横屏：改为右侧抽屉，宽度 = 屏宽 × 3/8（即"横屏长度的一半的 3/4"），高度铺满
    // - 平板：居中/贴底悬浮框（BlurBottomSheetTablet）——
    //   竖屏屏幕高（1280dp 上下）用 3/8 仍然够大；**横屏**屏高只有 800dp 上下，3/8 只剩 300dp，
    //   用户口径「平板横屏下还是半屏显示吧，现在平板看着弹窗太小了」⇒ 横屏回到半屏（×1/2）
    // 平板判定改用窗口宽高直接算（min(宽,高) = smallestScreenWidthDp 的手动等价）：
    // 自理 configChanges 的设备上个别 ROM 的 configuration 在旋转后报告不完整刷新，
    // orientation / smallestScreenWidthDp 都可能骗人，宽高数值不会（8.6.634：
    // 「编辑态三弹窗横屏仍从底部出现」—— sideAligned 分支被这些字段误判绕过）。
    // 平板/手机横屏判定改用窗口实际像素（LocalWindowInfo.containerSize，父级一重排就变）：
    // 8.6.634 用 configuration 宽高直接算还是没生效 —— 自理 configChanges 的 ROM 连
    // screenWidthDp/screenHeightDp 都可能停在旧值（旋转后不互换），configuration 整个
    // 不可信。containerSize 与 rememberIsPhoneLandscapeLive 同口径，旋转/分屏/小窗全覆盖。
    val windowSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val windowWDp = with(androidx.compose.ui.platform.LocalDensity.current) {
        if (windowSize.width > 0) windowSize.width.toDp() else cfg.screenWidthDp.dp
    }
    val windowHDp = with(androidx.compose.ui.platform.LocalDensity.current) {
        if (windowSize.height > 0) windowSize.height.toDp() else cfg.screenHeightDp.dp
    }
    val isTabletPanel = minOf(windowWDp, windowHDp) >= 600.dp
    val isPhoneLandscape =
        !isTabletPanel && windowWDp > windowHDp
    val isTabletLandscape =
        isTabletPanel && windowWDp > windowHDp
    // 2026-12-04 用户「三个弹窗的高度可以略微再高一点点，大概 4dp」：上限 +4f。
    // 被 sheetMaxHeight 封顶的弹窗靠这里抬高；未触顶（内容驱动）的靠 editSheetBottomInset +4dp。
    // 尺寸同样按窗口值（cfg 可能残留旋转前的旧值，同上面的判定口径）。
    val editSheetHeight = when {
        isTabletLandscape -> (windowHDp.value * 0.5f + 4f).dp
        else -> (windowHDp.value * 0.375f + 4f).dp
    }
    // 手机横屏抽屉宽度对齐右侧歌词栏（横屏 pager 那 1.15 份），与「封面｜右栏」的分栏界线严格重合。
    // 原口径是 3/8（0.375），比右栏窄一截，抽屉右侧会多露出一条控件栏。
    // 2026-12-06 用户三轮收窄：−20dp → 再−40dp → 再−40dp：累计 −100dp。
    val phoneSplitRightRatio = PHONE_LANDSCAPE_RIGHT_WEIGHT / PHONE_LANDSCAPE_WEIGHT_SUM
    val editSheetWidth = (windowWDp.value * phoneSplitRightRatio - 100f).dp
    // 编辑面板的明暗（2026-12-06 用户「播放界面编辑页里的三个弹窗的深浅主题不要被
    // 外观-深浅模式影响了，那个只用于控制播放界面而已」）：
    // 「外观 › 深浅模式」是**播放界面局部主题**，只作用于播放页本身（封面/歌词/控件），
    // 不能传染给盖在上面的三个编辑弹窗 —— 它们是应用级 UI，跟 app 全局深浅走。
    // 所以这里传 `null`：MgaideBlurBottomSheet 内部会退回 rememberEffectiveDarkTheme()。
    val editSheetDarkTheme: Boolean? = null
    val diagonalDp = sqrt(
        (cfg.screenWidthDp * cfg.screenWidthDp + cfg.screenHeightDp * cfg.screenHeightDp).toDouble()
    ).toFloat()
    val fontT = ((diagonalDp - 900f) / (2200f - 900f)).coerceIn(0f, 1f)
    // 二级页头部右侧按钮（2026-11-06 用户口径：右上角不显示数值，放「恢复默认」按钮，
    // 图标/尺寸对齐弹幕设置页顶栏右上角——miuix IconButton + Refresh，字号恢复默认 1f、
    // 粗细恢复默认 400
    val subpageValueAction: @Composable () -> Unit = {
        IconButton(onClick = {
            when (editSubpage) {
                EditSubpage.FONT_SCALE -> setLyricFontScale(context, 1f, skin)
                EditSubpage.FONT_WEIGHT -> setLyricFontWeight(context, 400, skin)
                EditSubpage.SPEED -> {
                    setPlaybackSpeedPref(context, 1f)
                    onPlaybackSpeedChanged()
                }
                null -> {}
            }
        }) {
            Icon(
                imageVector = MgaideIcons.Refresh,
                contentDescription = tr("恢复默认", ja = "初期化", en = "Reset", hk = "還原預設"),
                tint = MiuixTheme.colorScheme.onSurfaceContainer
            )
        }
    }

    // 二级页过渡进度（0 关 / 1 开）：弹窗固定高与容器过渡共用同一进度，开合全程无跳变
    val subpageProgress by animateFloatAsState(
        targetValue = if (editSubpage != null) 1f else 0f,
        animationSpec = tween(350, easing = EditEasing),
        label = "editSubpageProgress",
    )

    // 面板分流（2026-10-26 用户口径）：手机竖屏 = 连底弹窗（MgaideBlurBottomSheet 手机版）；
    // 大屏 = 贴底浮层（Tablet 版，直接盖在工具行上、不再给按钮腾位置），配色一律跟随主题
    // 手机横屏（2026-11-26 恢复）：右侧全高抽屉 —— 宽度同上，内容区吃掉屏幕高度，
    // 预览卡在 PlayerOverlayScreen 里按同一比例左移，二者合起来就是「左侧预览 + 右侧抽屉」。
    MgaideBlurBottomSheet(
        show = state.panel == EditPanel.APPEARANCE,
        // 二级页打开时标题切为条目名、左上 ✕ 变 ←、右侧显示当前值（MIUI 子页口径）
        title = editSubpage?.title ?: tr("外观", ja = "外観", en = "Appearance", hk = "外觀"),
        backdrop = null,
        isBottomAligned = true,
        // 展开高度 = 屏高 × 3/8（2026-10-30 用户口径：屏幕下半区的 3/4）；二级页过渡期间切回
        // 内容驱动，弹窗照旧随二级页收矮（进度归零即回到固定高）
        sheetMaxHeight = editSheetHeight,
        // 手机横屏专用宽度（右侧全高抽屉）。其它形态传 Unspecified 走默认。
        // 横屏走右侧滑入侧板（旧形态），竖屏维持 Nexio 贴底弹窗（sheetMaxWidth 不再需要）
        sideAligned = isPhoneLandscape,
        sideSheetWidth = if (isPhoneLandscape) editSheetWidth else Dp.Unspecified,
        darkTheme = editSheetDarkTheme,
        dimBackground = false,
        // 2026-12-03 用户「背景、外观、功能弹窗略微往上抬 20dp」
        // 2026-12-07 用户「平板的三个弹窗不要避让底部系统导航栏，连着就行」：
        // 平板走居中悬浮矩形，Nexio 的卡片在 isBottomAligned 分支里自带
        // `padding(bottom = 20.dp)`（反编译 BlurBottomSheetTabletKt:3811 确认），
        // 卡片底边因此停在离屏幕底 20dp 处 —— 上抬 20dp 更是把它推到 40dp。
        // 这里改成负 lift 把这 20dp 抵消掉：卡片底边落到屏幕底，与导航栏连着。
        lift = if (isTabletPanel) (-20).dp else 20.dp,
        // 2026-12-04 用户「禁用拉杠往上拖拽成全屏的能力」：只禁上拖，下拉关弹窗保留
        disableHandleExpand = true,
        onDismissRequest = { state.panel = null },
        startAction = if (editSubpage != null) subpageBackAction else closeAction,
        endAction = if (editSubpage != null) subpageValueAction else null,
    ) {
        // 二级页返回键拦截（组合在弹窗 Dialog 内：BackHandler + 弹窗窗口 OnBackInvokedDispatcher 双通道）
        EditSubpageBackInterceptor(enabled = editSubpage != null) { editSubpage = null }
        // 深浅模式（2026-10-30 改为播放界面局部主题：只作用于播放界面/控件/歌词，
        // 不改变整个程序——比设置里的全局深浅模式更精细的自定义；Miuix 下拉弹层）
        val playerThemeMode = rememberPlayerThemeModeState()
        val lyricsCenter = rememberLyricsCenterAlignedState()
        EditSubpageContainer(
            subpageProgress = subpageProgress,
            subpage = {
                Column {
                    // 顶距：浮标题栏不参与内容布局，先让开 58dp（与主面板 EditSheetScaffold 同款）
                    Spacer(Modifier.height(sheetTitleBarInset))
                    when (lastSubpage) {
                        EditSubpage.FONT_SCALE -> EditFontScaleSubpage(
                            scale = lyricFontScale.value,
                            onScaleChange = { setLyricFontScale(context, it, skin) },
                        )
                        EditSubpage.FONT_WEIGHT -> EditWeightSubpage(
                            weight = lyricFontWeight.value,
                            onWeightChange = { setLyricFontWeight(context, it, skin) },
                        )
                        // SPEED 二级页挂在功能面板，外观面板不会打开它
                        else -> {}
                    }
                    // 底距：与主面板脚部同款（2026-12-04 用户「二级子页面显示 slider 时的
                    // 初始顶距和底距不够，参考 WebDAV 弹窗改一下」）
                    Spacer(Modifier.height(editSheetBottomInset()))
                }
            },
        ) {
            EditSheetScaffold {
                EditSheetCard {
                    EditDropdownRow(
                        title = tr("深浅模式", ja = "ライト／ダーク", en = "Light / dark", hk = "深淺模式"),
                        summary = tr("播放界面的深浅色，跟随 = 使用全局设置", ja = "再生画面の明暗。自動は全体設定に従います", en = "Player theme. Auto follows the global setting", hk = "播放界面嘅深淺色，跟隨 = 用全局設定"),
                        valueText = when (playerThemeMode.value) {
                            PlayerThemeMode.FOLLOW -> tr("跟随", ja = "自動", en = "Auto", hk = "跟隨")
                            PlayerThemeMode.LIGHT -> tr("浅色", ja = "ライト", en = "Light", hk = "淺色")
                            PlayerThemeMode.DARK -> tr("深色", ja = "ダーク", en = "Dark", hk = "深色")
                        },
                        options = listOf(
                            PlayerThemeMode.FOLLOW to tr("跟随", ja = "自動", en = "Auto", hk = "跟隨"),
                            PlayerThemeMode.LIGHT to tr("浅色", ja = "ライト", en = "Light", hk = "淺色"),
                            PlayerThemeMode.DARK to tr("深色", ja = "ダーク", en = "Dark", hk = "深色"),
                        ),
                        onPick = { setPlayerThemeMode(context, it, skin) },
                    )
                    // 切歌封面动画样式（2026-11-18）：渐变 / 翻转（立体样式已删除）
                    val artworkSwitchStyle = rememberArtworkSwitchStyleState()
                    EditDropdownRow(
                        title = tr("切换样式", ja = "切り替え演出", en = "Transition style", hk = "切換樣式"),
                        summary = tr("切歌时封面的切换动画", ja = "曲を変えるときのカバーアニメーション", en = "Cover animation when switching songs", hk = "切歌時封面嘅切換動畫"),
                        valueText = artworkSwitchStyle.value.label,
                        options = com.sennagiapp.mgaide.ui.settings.ArtworkSwitchStyle.entries.map { it to it.label },
                        onPick = { com.sennagiapp.mgaide.ui.settings.setArtworkSwitchStyle(context, it) },
                    )
                    // 沉浸模式（2026-11-17 用户要求：只在平板横屏编辑页的外观里出现）：
                    // 自动进入 = 播放 5 秒后进入、单击专辑图退出；手动进入 = 长按进出；
                    // 永久沉浸 = 始终保持。手机横竖屏 / 平板竖屏都不显示这一行。
                    if (isTabletLandscape) {
                        val immersiveLandscapeMode = rememberImmersiveLandscapeModeState()
                        EditDropdownRow(
                            title = tr("沉浸模式", ja = "イマーシブモード", en = "Immersive mode", hk = "沉浸模式"),
                            summary = tr("横屏播放时只留专辑图", ja = "横向き再生時にカバーのみ表示", en = "Show only the cover in landscape", hk = "橫屏播放時只留專輯圖"),
                            valueText = immersiveLandscapeMode.value.title,
                            options = ImmersiveLandscapeMode.entries.map { it to it.title },
                            onPick = { setImmersiveLandscapeMode(context, it) },
                        )
                    }
                    // 歌词字号：点击进二级页拖动条调节（Melox 2/3–2 连续口径，头部值 = 实际 sp）
                    EditSubpageArrowRow(
                        title = tr("歌词字号", ja = "歌詞の文字サイズ", en = "Lyrics size", hk = "歌詞字號"),
                        summary = tr("主歌词与译文的显示大小", ja = "歌詞と訳詞の表示サイズ", en = "Size of lyrics and translation", hk = "主歌詞同譯文嘅顯示大細"),
                        valueText = lyricMainDisplaySp(
                            fontT,
                            lyricFontScale.value,
                            com.sennagiapp.mgaide.ui.settings.isLargeScreenDevice(context),
                        ).toString(),
                        onClick = {
                            lastSubpage = EditSubpage.FONT_SCALE
                            editSubpage = EditSubpage.FONT_SCALE
                            jumpToPreviewPage(1)
                        },
                    )
                    // 歌词粗细：点击进二级页拖动条调节（Melox 100–900 步进 100）
                    EditSubpageArrowRow(
                        title = tr("歌词粗细", ja = "歌詞の太さ", en = "Lyrics weight", hk = "歌詞粗細"),
                        summary = tr("主歌词的字重", ja = "歌詞の文字の太さ", en = "Font weight of lyrics", hk = "主歌詞嘅字重"),
                        valueText = lyricFontWeight.value.toString(),
                        onClick = {
                            lastSubpage = EditSubpage.FONT_WEIGHT
                            editSubpage = EditSubpage.FONT_WEIGHT
                            jumpToPreviewPage(1)
                        },
                    )
                    EditSwitchRow(
                        label = tr("歌词居中", ja = "歌詞を中央揃え", en = "Center lyrics", hk = "歌詞置中"),
                        checked = lyricsCenter.value,
                        onChange = {
                            setLyricsCenterAligned(context, it, skin)
                            jumpToPreviewPage(1)
                        },
                    )
                    // 蓝牙设备名（2026-12-05 用户「进度条下面居中显示已连接在播放的蓝牙设备名称，
                    // 并且在编辑状态下的外观页加入这个控制的开关」）：开启后进度条下方居中显示
                    // 正在播放的蓝牙 A2DP 设备名，无连接设备时不显示内容。
                    val showBtLabel = com.sennagiapp.mgaide.ui.settings.rememberShowBluetoothDeviceLabelState()
                    EditSwitchRow(
                        label = tr("蓝牙设备名", ja = "Bluetooth機器名", en = "Bluetooth device name", hk = "藍牙設備名"),
                        checked = showBtLabel.value,
                        onChange = {
                            com.sennagiapp.mgaide.ui.settings.setShowBluetoothDeviceLabel(context, it)
                            jumpToPreviewPage(0)
                        },
                    )
                    // 禁止歌曲标题滚动（2026-11-06 用户要求）：开启后溢出标题静态截断
                    // （右缘渐隐），不再自动跑马灯；按皮肤记忆
                    val titleMarqueeDisabled = rememberSongTitleMarqueeDisabledState()
                    EditSwitchRow(
                        label = tr("禁止歌曲标题滚动", ja = "曲名のスクロールを禁止", en = "No title scrolling", hk = "禁止歌曲標題滾動"),
                        checked = titleMarqueeDisabled.value,
                        onChange = {
                            setSongTitleMarqueeDisabled(context, it, skin)
                            jumpToPreviewPage(0)
                        },
                    )
                    // 禁用旋转封面（2026-10-30 用户要求）：仅黑胶主题出现，按皮肤记忆；
                    // 开启后黑胶盘不旋转并停正，关闭恢复旋转
                    if (skin == com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL) {
                        val disableRotating = rememberDisableRotatingCoverState(skin)
                        EditSwitchRow(
                            label = tr("禁用旋转封面", ja = "カバーの回転を無効化", en = "No rotating cover", hk = "停用旋轉封面"),
                            checked = disableRotating.value,
                            onChange = {
                                setDisableRotatingCover(context, it, skin)
                                jumpToPreviewPage(0)
                            },
                        )
                    }
                }
                val karaoke = rememberKaraokeLyricsEnabledState()
                val lyricsBlur = rememberLyricsBlurEnabledState()
                EditSheetCard {
                    EditSwitchRow(
                        label = tr("逐字歌词", ja = "一文字ずつの歌詞", en = "Word-by-word lyrics", hk = "逐字歌詞"),
                        checked = karaoke.value,
                        onChange = {
                            setKaraokeLyricsEnabled(context, it, skin)
                            jumpToPreviewPage(1)
                        },
                    )
                    EditSwitchRow(
                        label = tr("歌词模糊", ja = "歌詞をぼかす", en = "Blur lyrics", hk = "歌詞模糊"),
                        checked = lyricsBlur.value,
                        onChange = {
                            setLyricsBlurEnabled(context, it, skin)
                            jumpToPreviewPage(1)
                        },
                    )
                    // 辉光歌词（2026-11-06 用户要求）：逐字歌词的辉光泛光，默认开；
                    // 关闭后逐字路径不画泛光层，按皮肤记忆
                    val glowLyrics = rememberGlowLyricsEnabledState()
                    EditSwitchRow(
                        label = tr("辉光歌词", ja = "発光する歌詞", en = "Glowing lyrics", hk = "輝光歌詞"),
                        checked = glowLyrics.value,
                        onChange = {
                            setGlowLyricsEnabled(context, it, skin)
                            jumpToPreviewPage(1)
                        },
                    )
                }
                // 底部按钮布局：拖动排序 + 显隐（黑胶皮肤已移到设置-播放样式页，2026-10-27 用户口径）
                EditSheetCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 文字样式对齐设置-音频列表卡片（SettingsComponents）：17sp SemiBold onSurface / 14sp onSurfaceVariant
                        Text(
                            tr("底部按钮", ja = "下部ボタン", en = "Bottom buttons", hk = "底部按鈕"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            tr("恢复默认", ja = "初期化", en = "Reset", hk = "還原預設"),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                state.resetToDefaults()
                                jumpToPreviewPage(0)
                            },
                        )
                    }
                    Text(
                        tr("拖动排序 · 点按隐藏或显示", ja = "ドラッグで並べ替え・タップで表示切替", en = "Drag to reorder, tap to show or hide", hk = "拖動排序 · 點按隱藏或顯示"),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, bottom = 12.dp),
                    )
                    PlayerBottomActionsEditorRow(
                        state = state,
                        playMode = playMode,
                        icon = icon,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        // 调整底部按钮（拖动换位/点按显隐）时预览自动跳回播放界面页
                        onUserInteract = { jumpToPreviewPage(0) },
                    )
                }
                // 黑胶样式（2026-11-18 用户要求）：仅黑胶皮肤出现，放在外观最底下；
                // 切换盘贴图与封面洞径，播放页/mini/歌词小图/过渡飞行层全部即时联动
                if (skin == com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL) {
                    val discStyle = rememberVinylDiscStyleState()
                    EditSheetCard {
                        EditDropdownRow(
                            title = tr("黑胶样式", ja = "レコードの見た目", en = "Vinyl style", hk = "黑膠樣式"),
                            summary = tr("盘面外观", ja = "盤面の外観", en = "Disc appearance", hk = "盤面外觀"),
                            valueText = discStyle.value.label,
                            options = VinylDiscStyle.entries.map { it to it.label },
                            onPick = {
                                VinylDiscStyle.save(context, it)
                                jumpToPreviewPage(0)
                            },
                        )
                    }
                }
            }
        }
    }

    MgaideBlurBottomSheet(
        show = state.panel == EditPanel.FUNCTION,
        // 倍速二级页（8.6.642）打开时标题/按钮切为子页口径，与外观面板二级页同款
        title = editSubpage?.title ?: tr("功能", ja = "機能", en = "Features", hk = "功能"),
        backdrop = null,
        isBottomAligned = true,
        // 展开高度 = 屏高 × 3/8（2026-10-30 用户口径：屏幕下半区的 3/4）；手机横屏走右侧抽屉
        sheetMaxHeight = editSheetHeight,
        // 横屏走右侧滑入侧板（旧形态），竖屏维持 Nexio 贴底弹窗（sheetMaxWidth 不再需要）
        sideAligned = isPhoneLandscape,
        sideSheetWidth = if (isPhoneLandscape) editSheetWidth else Dp.Unspecified,
        darkTheme = editSheetDarkTheme,
        dimBackground = false,
        // 2026-12-03 用户「背景、外观、功能弹窗略微往上抬 20dp」
        // 2026-12-07 用户「平板的三个弹窗不要避让底部系统导航栏，连着就行」：
        // 平板走居中悬浮矩形，Nexio 的卡片在 isBottomAligned 分支里自带
        // `padding(bottom = 20.dp)`（反编译 BlurBottomSheetTabletKt:3811 确认），
        // 卡片底边因此停在离屏幕底 20dp 处 —— 上抬 20dp 更是把它推到 40dp。
        // 这里改成负 lift 把这 20dp 抵消掉：卡片底边落到屏幕底，与导航栏连着。
        lift = if (isTabletPanel) (-20).dp else 20.dp,
        // 2026-12-04 用户「禁用拉杠往上拖拽成全屏的能力」：只禁上拖，下拉关弹窗保留
        disableHandleExpand = true,
        onDismissRequest = { state.panel = null },
        startAction = if (editSubpage != null) subpageBackAction else closeAction,
        endAction = if (editSubpage != null) subpageValueAction else null,
    ) {
        // 倍速二级页返回键拦截（与外观面板 820 同款双通道）
        EditSubpageBackInterceptor(enabled = editSubpage != null) { editSubpage = null }
        EditSubpageContainer(
            subpageProgress = subpageProgress,
            subpage = {
                Column {
                    // 顶距：浮标题栏不参与内容布局，先让开 58dp（与外观面板二级页同款）
                    Spacer(Modifier.height(sheetTitleBarInset))
                    if (lastSubpage == EditSubpage.SPEED) {
                        EditSpeedSubpage(
                            speed = rememberPlaybackSpeedState().value,
                            onSpeedChange = { picked ->
                                setPlaybackSpeedPref(context, picked)
                                onPlaybackSpeedChanged()
                            },
                        )
                    }
                    Spacer(Modifier.height(editSheetBottomInset()))
                }
            },
        ) {
        EditSheetScaffold {
            val audio = rememberAudioSettingsState()
            val lyricsTranslation = rememberLyricsTranslationEnabledState()
            val playbackSpeed = rememberPlaybackSpeedState()
            EditSheetCard {
                // 倍速（Melox playbackSpeed 口径）：选完即写偏好并回调宿主应用到播放器
                fun speedLabel(speed: Float): String = when (speed) {
                    0.5f -> "0.5x"
                    0.75f -> "0.75x"
                    1f -> tr("1.0x（正常）", ja = "1.0x（標準）", en = "1.0x (normal)", hk = "1.0x（正常）")
                    1.25f -> "1.25x"
                    1.5f -> "1.5x"
                    1.75f -> "1.75x"
                    else -> "2.0x"
                }
                // 倍速（Melox playbackSpeed 口径）：2026-12-06 用户「倍速调整也改成和
                // 歌词粗细一样的多档 slider 调整」—— 从下拉换成与歌词字号/粗细同款
                // 二级页 TappableSlider（7 档全量吸附），选完即写偏好并回调宿主应用
                EditSubpageArrowRow(
                    title = tr("倍速", ja = "再生速度", en = "Speed", hk = "倍速"),
                    summary = tr("播放速度，全局生效", ja = "再生速度。全体に適用されます", en = "Playback speed, applies everywhere", hk = "播放速度，全局生效"),
                    valueText = speedLabel(playbackSpeed.value),
                    onClick = {
                        lastSubpage = EditSubpage.SPEED
                        editSubpage = EditSubpage.SPEED
                    },
                )
                EditSwitchRow(
                    label = tr("播放暂停淡入淡出", ja = "再生・停止のフェード", en = "Play and pause fade", hk = "播放暫停淡入淡出"),
                    checked = audio.value.playbackPauseFade,
                    onChange = { setPlaybackPauseFade(context, it) },
                )
                EditSwitchRow(
                    label = tr("歌词翻译", ja = "歌詞の翻訳", en = "Lyrics translation", hk = "歌詞翻譯"),
                    checked = lyricsTranslation.value,
                    onChange = {
                        setLyricsTranslationEnabled(context, it)
                        jumpToPreviewPage(1)
                    },
                )
                EditSwitchRow(
                    label = tr("进度条点按跳转", ja = "シークバーをタップで移動", en = "Tap the progress bar to seek", hk = "進度條點按跳轉"),
                    checked = audio.value.seekBarMode == SeekBarMode.TAP,
                    onChange = { setSeekBarMode(context, if (it) SeekBarMode.TAP else SeekBarMode.RELATIVE_DRAG) },
                )
            }
            // 快切手势（2026-10-30）：单独分类卡——封面手势快速切上/下一首的开关 + 切换方式
            // （方式仅在开关开启时可选；关闭 = 不用封面手势切歌，按钮切歌不受影响）
            val quickSwitchEnabled = rememberQuickSwitchGestureState()
            val quickSwitchMode = rememberQuickSwitchGestureModeState()
            EditSheetCard {
                EditSwitchRow(
                    label = tr("快切手势", ja = "クイック切り替え", en = "Quick switch gesture", hk = "快切手勢"),
                    checked = quickSwitchEnabled.value,
                    onChange = { setQuickSwitchGestureEnabled(context, it) },
                )
                EditDropdownRow(
                    title = tr("切换方式", ja = "切り替え方法", en = "Switch method", hk = "切換方式"),
                    summary = tr("在封面上横滑或双击两侧快速切歌", ja = "カバーを横スワイプ、または両端をダブルタップで曲送り", en = "Swipe the cover or double-tap its edges to switch songs", hk = "喺封面橫滑或雙擊兩側快速切歌"),
                    valueText = when (quickSwitchMode.value) {
                        QuickSwitchGestureMode.DOUBLE_TAP_SIDES -> tr("双击封面两侧", ja = "カバー両端をダブルタップ", en = "Double-tap cover edges", hk = "雙擊封面兩側")
                        QuickSwitchGestureMode.SWIPE -> tr("水平滑动封面", ja = "カバーを横スワイプ", en = "Swipe the cover", hk = "水平滑動封面")
                    },
                    // 顺序：双击在前（2026-10-30 用户口径「双击放到第一位」），与默认值一致
                    options = listOf(
                        QuickSwitchGestureMode.DOUBLE_TAP_SIDES to tr("双击封面两侧", ja = "カバー両端をダブルタップ", en = "Double-tap cover edges", hk = "雙擊封面兩側"),
                        QuickSwitchGestureMode.SWIPE to tr("水平滑动封面", ja = "カバーを横スワイプ", en = "Swipe the cover", hk = "水平滑動封面"),
                    ),
                    enabled = quickSwitchEnabled.value,
                    onPick = { setQuickSwitchGestureMode(context, it) },
                )
            }
        }
        }
    }

    // ── 背景面板（2026-10-30 新增）──
    //
    // 三档：模糊封面（DEFAULT）/ 取色流光（FLOWING，MGAide 自研 AGSL 四色团）/
    //   彩色流光（COLOR_FLOW，照搬 Melox DynamicFlow）。选完**不关面板**，方便来回对比。
    // 2026-11-05 用户口径修正：「我说把嵌套的卡片背景删了，不是弹窗的背景，还有弹窗的居中
    // 标题加回来」：弹窗本体恢复 miuix 主题背景（与外观/功能面板一致）与居中的「背景」
    // 标题，删掉的只是原来套在预览卡外面的 EditSheetCard 卡片底。
    // 后续口径「宽边矩形、间距按 miuix 规范缩小、选中框缩放淡入淡出」「优化那个框的图层，
    // 它要从样式预览卡片底部出现，而不是盖在顶上」「还是改成两竖列吧，不要横向滚动了，
    // 形状不变」见 [BackgroundStyleGrid] / [BackgroundStylePreviewItem]：内容区是固定两列
    // 网格，三档一屏可见、不滚动，点击卡片才切档。2026-12-04 用户「为每个背景下面补充回
    // 文字描述」：样式名排在卡片**下方**（不压卡面），选中档名走主色。卡内跑宿主传入的
    // backdropForStyle（当前歌曲的封面/取色/明暗档，与整屏背景同一段渲染代码，彩色流光
    // 还共用同一帧），因此三档都是**正在流动**的画面。
    MgaideBlurBottomSheet(
        show = state.panel == EditPanel.BACKGROUND,
        title = tr("背景", ja = "背景", en = "Background", hk = "背景"),
        backdrop = null,
        isBottomAligned = true,
        sheetMaxHeight = editSheetHeight,
        // 横屏走右侧滑入侧板（旧形态），竖屏维持 Nexio 贴底弹窗（sheetMaxWidth 不再需要）
        sideAligned = isPhoneLandscape,
        sideSheetWidth = if (isPhoneLandscape) editSheetWidth else Dp.Unspecified,
        darkTheme = editSheetDarkTheme,
        dimBackground = false,
        // 2026-12-03 用户「背景、外观、功能弹窗略微往上抬 20dp」
        // 2026-12-07 用户「平板的三个弹窗不要避让底部系统导航栏，连着就行」：
        // 平板走居中悬浮矩形，Nexio 的卡片在 isBottomAligned 分支里自带
        // `padding(bottom = 20.dp)`（反编译 BlurBottomSheetTabletKt:3811 确认），
        // 卡片底边因此停在离屏幕底 20dp 处 —— 上抬 20dp 更是把它推到 40dp。
        // 这里改成负 lift 把这 20dp 抵消掉：卡片底边落到屏幕底，与导航栏连着。
        lift = if (isTabletPanel) (-20).dp else 20.dp,
        // 2026-12-04 用户「禁用拉杠往上拖拽成全屏的能力」：只禁上拖，下拉关弹窗保留
        disableHandleExpand = true,
        onDismissRequest = { state.panel = null },
        startAction = closeAction,
    ) {
        val playbackStyle = rememberPlaybackStyleState()
        // 2026-12-03 用户「背景页要单独优化一下内容的初始顶距和底距，这个比另外两个弹窗都矮」：
        // 首行预览卡原本直接顶在浮标题栏下面（76dp 覆盖层压住卡片顶边）、末卡也没有底距 ——
        // 外观 / 功能两页都是走 [EditSheetScaffold] 拿到这两段的。这里复用同一个 scaffold：
        // 顶距 = 标题栏让位 Spacer（58dp）+ 12dp 卡间距，底距 = 状态栏 / 导航栏补偿 + 12dp，
        // 顺带接上越界回弹，与另外两个弹窗同一套口径。
        EditSheetScaffold {
            BackgroundStyleGrid(
                currentStyle = playbackStyle.value,
                onPick = { setPlaybackStyle(context, it) },
                preview = backgroundStylePreview,
            )
        }
    }
}

/** 面板左上关闭钮：播放列表等连底弹窗同款 miuix IconButton（2026-10-26 用户口径）。 */
@Composable
internal fun EditSheetCloseButton(onClose: () -> Unit) {
    top.yukonga.miuix.kmp.basic.IconButton(
        onClick = onClose,
    ) {
        Icon(
            imageVector = MgaideIcons.Close,
            contentDescription = "Close",
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** 面板二级页左上返回钮：与 [EditSheetCloseButton] 同款 miuix IconButton，图标换 [MgaideIcons.Back]。 */
@Composable
private fun EditSheetBackButton(onBack: () -> Unit) {
    top.yukonga.miuix.kmp.basic.IconButton(
        onClick = onBack,
    ) {
        Icon(
            imageVector = MgaideIcons.Back,
            contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * 面板内二级页入口行（2026-10-29 用户口径）：与 [EditDropdownRow] 同款排版（miuix [BasicComponent]，
 * 左 title + summary、右当前值），右侧箭头换 [MgaideIcons.ArrowRight] 16dp
 * （同设置页 ArrowPreference），整行点击进入二级页。
 */
@Composable
private fun EditSubpageArrowRow(
    title: String,
    summary: String,
    valueText: String,
    onClick: () -> Unit,
) {
    // 2026-11-24：换成 NexioUI 的 ArrowPreference（与 EditDropdownRow、参考项目
    // CustomizeAppearanceSheets 一致），右侧箭头由 NexioUI 自己绘制。
    ArrowPreference(
        title = title,
        summary = summary,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        endActions = {
            Text(
                text = valueText,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                fontSize = 15.sp,
            )
        },
        onClick = onClick,
    )
}

/**
 * 面板内二级页过渡容器（2026-10-29 用户口径）：主内容整体**向左移出**、二级页从右滑入，
 * 容器高度随进度在两者之间插值 —— 内容驱动模式下弹窗高度由内容撑开，二级页更矮 → 弹窗跟着变矮。
 * 进度由调用方持有（[PlayerEditPanels] 用同一进度切换弹窗固定高/内容驱动，开合全程无跳变）。
 *
 * 高度采样规则：主内容高度只在 progress≈0 时写回（滑出后主层被变矮的容器约束压扁，
 * 那个高度不作数，否则回程动画会塌陷在压扁值上）；二级页始终 ≤ 容器高，随时采样有效。
 * 首帧（两者都未测量）不挂 height，让 Box 先量出主内容自然高度。
 */
@Composable
private fun EditSubpageContainer(
    subpageProgress: Float,
    subpage: @Composable () -> Unit,
    main: @Composable () -> Unit,
) {
    val progress = subpageProgress
    var mainHeightPx by remember { mutableStateOf(0) }
    var subHeightPx by remember { mutableStateOf(0) }
    val containerHeight = with(LocalDensity.current) {
        val subTargetPx = if (subHeightPx > 0) subHeightPx.toFloat() else mainHeightPx.toFloat()
        lerp(mainHeightPx.toFloat(), subTargetPx, progress).toDp()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (mainHeightPx > 0) Modifier.height(containerHeight) else Modifier)
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { if (progress <= 0.001f && it.height > 0) mainHeightPx = it.height }
                .graphicsLayer { translationX = -size.width * progress },
        ) {
            main()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { if (it.height > 0) subHeightPx = it.height }
                .graphicsLayer { translationX = size.width * (1f - progress) },
        ) {
            subpage()
        }
    }
}

/** 外观面板二级页种类（2026-10-30：歌词字号 / 歌词粗细均进二级页拖动条调节）；SPEED 挂功能面板（8.6.642） */
private enum class EditSubpage(val title: String) {
    FONT_SCALE(tr("歌词字号", ja = "歌詞の文字サイズ", en = "Lyrics size", hk = "歌詞字號")),
    FONT_WEIGHT(tr("歌词粗细", ja = "歌詞の太さ", en = "Lyrics weight", hk = "歌詞粗細")),
    SPEED(tr("倍速", ja = "再生速度", en = "Speed", hk = "倍速")),
}

/** 主歌词字号显示值（sp 取整）：与播放页同基准（小屏 28sp 插值 → 大屏固定 40）× 缩放档位 */
private fun lyricMainDisplaySp(fontT: Float, scale: Float, largeScreen: Boolean): Int =
    (com.sennagiapp.mgaide.ui.settings.lyricMainBaseSp(fontT, largeScreen) * scale).roundToInt()

/**
 * 歌词粗细二级页（Melox LyricsInterfacePreferences 的 TappableSliderPreference 口径）：
 * 拖动条实时调节（拖动即写偏好，歌词区实时跟随 = Melox 的 preview+commit 合一）、
 * 数值四舍五入到 100 步进（setLyricFontWeight 内的 normalizeLyricFontWeight，与 Melox 同公式）、
 * 轨道画 9 个档位圆点（miuix showKeyPoints + steps=7 口径）、两端标 100/900。
 * 当前值在弹窗标题栏右侧（与 ← 同排）。编辑页静默口径 → 滑条震动关闭。
 */
@Composable
private fun EditWeightSubpage(
    weight: Int,
    onWeightChange: (Int) -> Unit,
) {
    EditSheetCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 2026-12-06 用户「歌词字号和歌词粗细界面的初始顶距还是小了一点」：12 → 20dp
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Text(
                tr("拖动调节主歌词字重", ja = "ドラッグで歌詞の太さを調整", en = "Drag to adjust lyrics weight", hk = "拖動調節主歌詞字重"),
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        // 点按轨道直接跳到最近档位（Melox TappableSliderPreference 的 tap-to-set）
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var maxDistance = 0f
                            var tapX = down.position.x
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                tapX = change.position.x
                                maxDistance = maxOf(maxDistance, (change.position - down.position).getDistance())
                                if (!change.pressed) {
                                    if (maxDistance < viewConfiguration.touchSlop) {
                                        onWeightChange(weightAtTapX(tapX, size.width, size.height))
                                    }
                                    break
                                }
                            }
                        }
                    },
            ) {
                MgSlider(
                    value = weight.toFloat(),
                    onValueChange = { onWeightChange(it.roundToInt()) },
                    valueRange = LYRIC_FONT_WEIGHT_MIN.toFloat()..LYRIC_FONT_WEIGHT_MAX.toFloat(),
                    // 步进 100：7 个中间档（9 个停点）= 9 个档位圆点；拖动在 MgSlider 内全量吸附 + 每档震动
                    steps = (LYRIC_FONT_WEIGHT_MAX - LYRIC_FONT_WEIGHT_MIN) / LYRIC_FONT_WEIGHT_STEP - 1,
                    showKeyPoints = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    LYRIC_FONT_WEIGHT_MIN.toString(),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    LYRIC_FONT_WEIGHT_MAX.toString(),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/**
 * 歌词字号二级页（Melox 字号滑条口径）：2/3–2 连续可调、轨道仅在标准 1f 处画一个
 * 档位圆点（Melox keyPoints = listOf(DEFAULT_LYRIC_FONT_SCALE)）、点按轨道贴近标准值时
 * 磁吸（Melox magnetThreshold 0.02）；拖动连续、实时写偏好。当前值在弹窗标题栏右侧。
 */
@Composable
private fun EditFontScaleSubpage(
    scale: Float,
    onScaleChange: (Float) -> Unit,
) {
    EditSheetCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 与歌词粗细二级页同口径：初始顶距 12 → 20dp（8.6.642）
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Text(
                tr("拖动调节主歌词字号", ja = "ドラッグで歌詞のサイズを調整", en = "Drag to adjust lyrics size", hk = "拖動調節主歌詞字號"),
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        // 点按轨道设值；贴近标准 1f 时磁吸（Melox tap-to-set + magnet 口径）
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var maxDistance = 0f
                            var tapX = down.position.x
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                tapX = change.position.x
                                maxDistance = maxOf(maxDistance, (change.position - down.position).getDistance())
                                if (!change.pressed) {
                                    if (maxDistance < viewConfiguration.touchSlop) {
                                        onScaleChange(fontScaleAtTapX(tapX, size.width, size.height))
                                    }
                                    break
                                }
                            }
                        }
                    },
            ) {
                MgSlider(
                    value = scale,
                    onValueChange = { onScaleChange(it) },
                    valueRange = LYRIC_FONT_SCALE_MIN..LYRIC_FONT_SCALE_MAX,
                    // 连续滑条（Melox 字号不设 steps），仅在标准 1f 处画一个圆点；
                    // 拖动贴近标准值时磁吸（magnetThreshold 0.02）+ 到点震动
                    showKeyPoints = true,
                    keyPoints = listOf(1f),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * 倍速二级页（2026-12-06 用户「倍速调整也改成和歌词粗细一样的多档 slider 调整」）：
 * 与歌词粗细同款 TappableSliderPreference 口径 —— PLAYBACK_SPEED_VALUES 7 档（0.5x–2x）
 * 全量吸附 + 每档震动，轨道画 7 个档位圆点，点按轨道直接跳最近档位；选完即写偏好并
 * 回调宿主应用到播放器（不等下一首歌）。两端标 0.5x / 2x。
 */
@Composable
private fun EditSpeedSubpage(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
) {
    EditSheetCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Text(
                tr("拖动调节播放倍速", ja = "ドラッグで再生速度を調整", en = "Drag to adjust playback speed", hk = "拖動調節播放倍速"),
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        // 点按轨道直接跳到最近档位（与歌词粗细二级页同款 tap-to-set）
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var maxDistance = 0f
                            var tapX = down.position.x
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                tapX = change.position.x
                                maxDistance = maxOf(maxDistance, (change.position - down.position).getDistance())
                                if (!change.pressed) {
                                    if (maxDistance < viewConfiguration.touchSlop) {
                                        onSpeedChange(speedAtTapX(tapX, size.width, size.height))
                                    }
                                    break
                                }
                            }
                        }
                    },
            ) {
                MgSlider(
                    value = speed,
                    onValueChange = { onSpeedChange(speedStopNearest(it)) },
                    valueRange = PLAYBACK_SPEED_VALUES.first()..PLAYBACK_SPEED_VALUES.last(),
                    // 7 档 → 5 个中间档（7 个停点圆点）；拖动在 MgSlider 内全量吸附 + 每档震动
                    steps = PLAYBACK_SPEED_VALUES.size - 2,
                    showKeyPoints = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "0.5x",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    "2x",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/** 点按位置 → 最近倍速档位（与 weightAtTapX 同公式：滑块半径内缩 + 最近停点）。 */
private fun speedAtTapX(x: Float, width: Int, height: Int): Float {
    val thumbRadius = height / 2f
    val availableWidth = (width - 2f * thumbRadius).coerceAtLeast(0f)
    val fraction = if (availableWidth == 0f) {
        0f
    } else {
        ((x - thumbRadius) / availableWidth).coerceIn(0f, 1f)
    }
    val stopIndex = (fraction * (PLAYBACK_SPEED_VALUES.size - 1)).roundToInt().coerceIn(0, PLAYBACK_SPEED_VALUES.size - 1)
    return PLAYBACK_SPEED_VALUES[stopIndex]
}

/** 拖动连续值吸附最近倍速档位（MgSlider steps 已吸附，这里兜底归一）。 */
private fun speedStopNearest(speed: Float): Float =
    PLAYBACK_SPEED_VALUES.minByOrNull { abs(it - speed) } ?: 1f

/** 点按位置 → 最近字重档位（Melox sliderValueAtPosition 的 steps 分支：滑块半径内缩 + 最近停点）。 */
private fun weightAtTapX(x: Float, width: Int, height: Int): Int {
    val thumbRadius = height / 2f
    val availableWidth = (width - 2f * thumbRadius).coerceAtLeast(0f)
    val fraction = if (availableWidth == 0f) {
        0f
    } else {
        ((x - thumbRadius) / availableWidth).coerceIn(0f, 1f)
    }
    val stopCount = (LYRIC_FONT_WEIGHT_MAX - LYRIC_FONT_WEIGHT_MIN) / LYRIC_FONT_WEIGHT_STEP
    val stopIndex = (fraction * stopCount).roundToInt().coerceIn(0, stopCount)
    return LYRIC_FONT_WEIGHT_MIN + stopIndex * LYRIC_FONT_WEIGHT_STEP
}

/**
 * 点按位置 → 字号缩放值（Melox sliderValueAtPosition 的 keyPoints 磁吸分支：
 * 贴近标准 1f（阈值 2%）吸附到 1f，否则取连续值）。
 */
private fun fontScaleAtTapX(x: Float, width: Int, height: Int): Float {
    val thumbRadius = height / 2f
    val availableWidth = (width - 2f * thumbRadius).coerceAtLeast(0f)
    val fraction = if (availableWidth == 0f) {
        0f
    } else {
        ((x - thumbRadius) / availableWidth).coerceIn(0f, 1f)
    }
    val rangeLength = LYRIC_FONT_SCALE_MAX - LYRIC_FONT_SCALE_MIN
    val base = LYRIC_FONT_SCALE_MIN + rangeLength * fraction
    val keyFraction = (1f - LYRIC_FONT_SCALE_MIN) / rangeLength
    return if (abs(fraction - keyFraction) < 0.02f) 1f else base
}

/**
 * 面板内二级页的返回键拦截（组合在弹窗 Dialog 内容里，双通道）：
 * - 非预测性返回（API < 33，或预测性开关关闭）：Dialog.onBackPressed 走弹窗自己的
 *   OnBackPressedDispatcher → [BackHandler] 拦截；
 * - API 33+：返回事件走弹窗窗口的 OnBackInvokedDispatcher，连底弹窗在显示时已注册
 *   「关闭整面板」的回调（同分发器后注册先派发）——二级页打开期间再注册一个抢在前面，
 *   把返回消费为「关闭二级页」；二级页关闭后自动注销，交还给面板关闭回调。
 *
 * 2026-12-12 用户「这俩的弹窗动画也没有接入预测性返回开关，里面的下拉菜单倒是接入了」：
 * 预测性返回开关**打开**时，二级页这一层不能再抢返回 —— 否则手势一提交就被这里消费成
 * 「关二级页」，系统那套跟手/缩放动画永远等不到提交事件，看起来就是「开关开了也没动画」。
 * 所以打开时整段拦截直接不挂（与 [InlineOverlayBackGate] 的口径一致），把返回完整交给
 * 库/Nexio 的预测动画；关闭时才挂上面这两条通道做即时拦截。
 */
@Composable
private fun EditSubpageBackInterceptor(enabled: Boolean, onBack: () -> Unit) {
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
    // 开关打开 → 完全不接管，交给预测性返回动画链路
    val intercept = enabled && !predictiveBackEnabled
    BackHandler(enabled = intercept, onBack = onBack)
    if (!intercept) return
    val view = LocalView.current
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(view) {
        if (Build.VERSION.SDK_INT >= 33) {
            val dialogWindow = generateSequence(view) { v -> (v.parent as? View) }
                .filterIsInstance<DialogWindowProvider>()
                .firstOrNull()?.window
            val dispatcher = dialogWindow?.onBackInvokedDispatcher
            val callback = object : OnBackInvokedCallback {
                override fun onBackInvoked() {
                    currentOnBack()
                }
            }
            dispatcher?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            onDispose { dispatcher?.unregisterOnBackInvokedCallback(callback) }
        } else {
            onDispose { }
        }
    }
}

/** 面板滚动内容的底距（脚手架与二级子页共用，两处口径必须一致）。
 *
 *  2026-12-03 用户「外观和功能弹窗的列表底距不对，参考 WebDAV 弹窗改一下」：
 *  底距原来只有 12dp，被 NexioUI「整卡下移 状态栏 + 5dp」（BlurBottomSheet.kt:291）
 *  吃掉一大截，末卡贴到手势条。照 WebDAV 同步弹窗（WebDavLanSync.kt:1533）的口径补回来：
 *    手机 = 状态栏 + 5dp + 导航栏 + 12dp
 *    平板 = 16dp + 12dp（卡片本身离屏幕底还有 20dp 悬浮间距，不需要再补状态栏）
 *
 *  2026-12-04 用户「三个弹窗的高度可以略微再高一点点，大概 4dp」：底距整体 +4dp。
 *  弹窗实际高由两个杠杆共同决定 —— 被 sheetMaxHeight 封顶的弹窗靠 [editSheetHeight] +4f，
 *  内容驱动（未触顶）的弹窗靠这里 +4dp，二者互斥，合起来恰好 +4 不会翻倍。 */
@Composable
internal fun editSheetBottomInset(): Dp {
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val base = if (isTablet) {
        // 2026-12-07 用户「平板的三个弹窗不要避让底部系统导航栏，连着就行」：
        // 平板卡片贴屏幕底后，末卡只要留 12dp 手感间距即可，导航栏那 16dp 不再让出来。
        12.dp
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
            5.dp +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            12.dp
    }
    return base + 4.dp
}

/** 面板滚动内容脚手架（verticalScroll，卡片间距按 miuix 基础栅格 12dp）。
 *  2026-11-05 用户口径：「顶部底部都能看到在按压反馈下显示了顶部/底部的白条，多了一些
 *  顶距底距，将他们去掉」⇒ 去掉原先尾部 16dp Spacer 与卡片间距 16dp 造成的多余白条，
 *  卡片内部也不再叠 padding(vertical=4.dp)。
 *  2026-11-05 二次反馈：「第一张卡和最后一张卡的顶距底距又完全没了，也不能说没，就是一行字
 *  还正常，但两行字就没自适应加距离」⇒ 上一版把两端留白连同行内 padding 一起去掉了；
 *  现在两端补回 12dp 内容 padding（只作用于滚动内容两端，不产生卡片内白条），
 *  行内垂直留白则交给 BasicComponent 的 insideMargin 12dp 随文本行数自适应。 */
@Composable
internal fun EditSheetScaffold(content: @Composable () -> Unit) {
    // 2026-11-24 用户反馈「播放页长按进去的编辑状态的"功能"弹窗也是无法滑动的」
    // +「没有初始内容顶距」：照参考项目课程表 AddCourseDialog.kt:759-771 的写法改 ——
    //   ① overScrollVertical()：越界量经 nestedScroll 分发给弹窗外壳，才有顶部回弹；
    //   ② 顶距用 Spacer 放在**滚动内容最前面**，内容滚动时从 76dp 标题栏底下穿过；
    //   ③ verticalScroll 在 padding 之前，padding 作用于滚动内容而非视口。
    //
    val bottomInset = editSheetBottomInset()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 高度交给父约束（面板固定高 = 屏高 3/8 / 手机横屏抽屉全高），内容超出即内部滚动。
            // 不再写死 326dp 上限 —— 那个值是按旧 400dp 面板尺寸配的，面板改矮/改高后会失配。
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            // 末卡底距：按 WebDAV 弹窗口径补上 NexioUI 的整卡下移量，跟随滚动内容一起移动。
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 标题栏让位：NexioUI 标题栏是浮在内容之上的 76dp 覆盖层，不参与内容布局。
        Spacer(modifier = Modifier.height(sheetTitleBarInset))
        content()
    }
}

/**
 * 面板内容卡片。
 *
 * 2026-11-24 用户反馈「没有课程表的那么正常。是不是弹窗里面用的控件比如列表那些
 * 没有用 Nexio 的导致的」：卡片也换成 NexioUI 的 [Card]，照抄参考项目
 * CustomizeAppearanceSheets.kt 的 SheetCard ——
 * 圆角 20dp 连续曲率曲面、四边留白由每行自己的 insideMargin 撑开（卡片本身不叠内边距），
 * 这正是课程表弹窗看起来紧凑的原因。之前是 miuix 的 clip + background 手写卡片。
 */
@Composable
internal fun EditSheetCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        // 2026-12-12 用户「播放页编辑页的功能弹窗和外观弹窗配色没有换成主题色」：
        // 原来这里读 `NexioTheme.colorScheme.surfaceContainerHigh` —— NexioUI 是**另一套主题系统**，
        // 它的色板由 NexioTheme(isDark) 自己算，跟应用主题（MiuixTheme，动态取色）不是同一条链路，
        // 于是同一屏里文字/图标全是 MiuixTheme 的颜色、卡片底却是 Nexio 的灰，看着就不对味。
        // 换成 MiuixTheme.colorScheme.surfaceContainer —— 与首页三个「自定义」弹窗
        // （AudioSectionOrderSheet / RecentSourcesSheet）的卡片底色**完全同源**。
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
            contentColor = MiuixTheme.colorScheme.onBackground,
        ),
        content = content,
    )
}

/**
 * 开关行。
 *
 * 2026-11-24 用户反馈「没有课程表的那么正常。是不是弹窗里面用的控件比如列表那些
 * 没有用 Nexio 的导致的」：确实如此 —— 参考项目弹窗里的开关行一律用 NexioUI 的
 * [SwitchPreference]（CustomizeAppearanceSheets.kt 等），四边 16dp 内边距、
 * 标题/摘要排版与开关尺寸都来自 NexioUI 的 BasicComponent；
 * 我们之前是 miuix BasicComponent + 手写 Row（horizontal 16 / vertical 12），
 * 行高与留白都不同。这里换成 NexioUI 原生组件。
 *
 * 编辑页整体静默（2026-10-26 用户口径）：NexioUI 的 Switch 不触发震动。
 */
@Composable
private fun EditSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    // 2026-12-12 用户「只有 switch 没有跟随（主题），你改改」：
    // NexioUI 的 `SwitchDefaults.colors` 选中轨道色取的是 **`NexioTheme.colorScheme.primary`**
    // （反编译 nexioui-fork 0.1.1 `SwitchDefaults.colors` 取证：checkedTrackColor = primary、
    // checkedThumbColor = onPrimary）。NexioTheme 是另一套色板，不跟应用的「毛怪」主题走，
    // 所以弹窗里卡片/文字都换了色、唯独开关还是蓝色。
    // 这里按 MiuixTheme（应用主题）显式给一份 SwitchColors，轨道/滑块与主题同源。
    val miuix = MiuixTheme.colorScheme
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = miuix.onPrimary,
        uncheckedThumbColor = miuix.onSecondary,
        disabledCheckedThumbColor = miuix.disabledOnPrimary,
        disabledUncheckedThumbColor = miuix.disabledOnSurface,
        checkedTrackColor = miuix.primary,
        uncheckedTrackColor = if (miuix.background.luminance() > 0.5f) {
            Color(0xFFD8D8D8)
        } else {
            Color(0xFF3A3A3A)
        },
        disabledCheckedTrackColor = miuix.disabledPrimarySlider,
        disabledUncheckedTrackColor = miuix.disabledSecondary,
    )
    SwitchPreference(
        checked = checked,
        onCheckedChange = onChange,
        title = label,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        switchColors = switchColors,
    )
}

/**
 * 背景档位预览网格（2026-11-05 用户口径汇总）：
 * 「预览样式做成宽边矩形，缩小高度。然后他们之间的左右间距也缩小，根据 miuix 的规范来做」
 * 「选中框要做缩放和淡入淡出，让它看着像从预览卡片周围向外扩出来向内收起来一样」
 * 「优化那个框的图层，它要从样式预览卡片底部出现，而不是盖在顶上」
 * 「你还是改成两竖列吧，不要横向滚动了。形状不变」。
 *
 * - 固定两列网格：3 档排成 2 行（末行左列 + 等宽空位），一屏可见，不横向也不纵向滚动。
 * - 卡片仍是 16:9 宽边矩形（aspectRatio 固定比例），间距按 miuix 基础栅格 8.dp，左右留白 16.dp。
 * - 选中框在**卡片下层**（Box 中先组合即先绘制），缩放淡入时从卡片背后/底部向外扩出，
 *   收起时缩回卡片底下淡出，不会盖在卡片内容上。
 * - 卡内仍是宿主传入的 [preview] 实机运行预览，与整屏背景共用同一帧、同步流动。
 * - 2026-12-04 用户「为每个背景下面补充回文字描述」：每张卡下方补一行样式名（[PlaybackStyle.editLabel]），
 *   单元格因此从「单个定高 Box」改成「卡片 + 6dp + 居中文字」的 Column；选中框仍只框住卡片区。
 * - 内容区不铺卡片底；编辑页整体静默，不给 ripple。
 */
@Composable
private fun BackgroundStyleGrid(
    currentStyle: PlaybackStyle,
    onPick: (PlaybackStyle) -> Unit,
    preview: @Composable (PlaybackStyle, Modifier) -> Unit,
) {
    val styles = PlaybackStyle.entries
    // 2026-12-03 用户「背景弹窗现在太高了，对齐功能弹窗」：
    // 原来是 `BoxWithConstraints(fillMaxSize)` —— 内容**强制吃满**弹窗高度上限，
    // 所以三张卡再小，弹窗也永远是满高（功能弹窗是内容驱动，自然矮一截）。
    // 现在改成内容驱动：宽度铺满、高度由卡片自己决定（16:9 × 行数），
    // 弹窗跟着变矮；高度上限仍由外壳的 sheetMaxHeight 兜住（内容再多也只是滚动）。
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val gap = 8.dp
        // 窄屏（手机）两列；宽屏（平板）三列一行。
        val columns = if (maxWidth >= 600.dp) 3 else 2
        val cellWidth = (maxWidth - gap * (columns - 1)) / columns.toFloat()
        // 16:9 宽边矩形。不再拿「每行可用高度」去压它 —— 那正是之前被 fillMaxSize
        // 拖成满高的路径；现在高度反过来由卡片推着弹窗长。
        val cardHeight = cellWidth * 9f / 16f
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            styles.chunked(columns).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    rowStyles.forEach { style ->
                        BackgroundStylePreviewItem(
                            style = style,
                            selected = currentStyle == style,
                            onPick = { if (currentStyle != style) onPick(style) },
                            preview = preview,
                            cardHeight = cardHeight,
                            // 只给宽度：高度 = 卡片 + 间距 + 样式名，由单元格自己推
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // 补齐到 columns，保持网格规整
                    repeat(columns - rowStyles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * 单张 16:9 预览卡 + 卡下样式名（2026-12-04「为每个背景下面补充回文字描述」）。
 * 选中框单独一层绘制在卡片下方，从卡片背后缩放淡入淡出地扩出/收回 —— 它只框卡片区，
 * 不吃下面那行文字。
 */
@Composable
private fun BackgroundStylePreviewItem(
    style: PlaybackStyle,
    selected: Boolean,
    onPick: () -> Unit,
    preview: @Composable (PlaybackStyle, Modifier) -> Unit,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight),
        ) {
            // 先组合 = 先绘制 = 压在卡片下层：框从卡片底部（背后）扩出来，不盖在卡片内容上。
            // 卡片比框内缩 4dp，所以扩到稳态时描边仍完整露在卡片四周。
            // 全限定名：单元格改成 Column 后 ColumnScope.AnimatedVisibility 会挤进候选，
            // 与顶层那个撞解析（BoxScope 没有自己的 AnimatedVisibility）。
            androidx.compose.animation.AnimatedVisibility(
                visible = selected,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = tween(220)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
                exit = fadeOut(animationSpec = tween(180)) +
                    scaleOut(targetScale = 0.88f, animationSpec = tween(180)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 3.dp, vertical = 4.dp)
                        .border(
                            width = 2.dp,
                            color = MiuixTheme.colorScheme.primary,
                            shape = RoundedCornerShape(22.dp),
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 外框与卡片之间留一圈空隙（参考图的框是"套"在卡片外的）
                    .padding(horizontal = 3.dp, vertical = 4.dp)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPick,
                    ),
            ) {
                preview(style, Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = style.editLabel(),
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
            // 选中档名跟选中框同走主色，未选中压成次级灰，扫一眼就知道当前档
            color = if (selected) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
        )
    }
}

/** 背景档位名（编辑页「背景」弹窗卡下文字）；文案与设置-小部件页三档保持一致。 */
private fun PlaybackStyle.editLabel(): String = when (this) {
    PlaybackStyle.DEFAULT -> tr("模糊封面", ja = "ぼかしカバー", en = "Blurred cover", hk = "模糊封面")
    PlaybackStyle.FLOWING -> tr("取色流光", ja = "取色流光", en = "Tone glow", hk = "取色流光")
    PlaybackStyle.COLOR_FLOW -> tr("彩色流光", ja = "カラフル流光", en = "Colorful glow", hk = "彩色流光")
}

/**
 * 下拉选择行 —— miuix 0.9.5 玻璃下拉 [GlassDropdownPreference]（2026-12-04 用户
 * 「下拉菜单还没换成 miuix0.9.5 新样式」）：与设置-音频页「歌曲下载命名」等 6 处同款。
 *
 * 旧实现是 NexioUI ArrowPreference + 两套 CascadingListPopup 分支，整行点击浮出列表，
 * 已整体删除。
 *
 * backdrop 取 [LocalSecondaryPageBackdrop]（与设置页 6 处 GlassDropdownPreference 同款）：
 * 播放界面不在任何 MgListPage / MgContentPage 子树里 ⇒ 恒为 null，miuix 回落不透明填充。
 * 绝不能改用 currentRootDialogBackdrop —— RootOverlayHost 那块全屏背板一旦被弹层录进
 * 自己的采样子树就会自采样闪退（HomeLibrary.kt:220 明确告警）。
 *
 * [enabled] = false 时整行置灰不可点（如「切换方式」依赖「快切手势」开关）。
 */
@Composable
internal fun <T> EditDropdownRow(
    title: String,
    summary: String,
    valueText: String,
    options: List<Pair<T, String>>,
    onPick: (T) -> Unit,
    enabled: Boolean = true,
) {
    MgGlassDropdownPreference(
        title = title,
        summary = summary,
        items = options.map { (_, text) -> text },
        selectedIndex = options.indexOfFirst { (_, text) -> text == valueText }.coerceAtLeast(0),
        enabled = enabled,
        onSelectedIndexChange = { index ->
            options.getOrNull(index)?.let { (value, _) -> onPick(value) }
        },
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        backdrop = LocalSecondaryPageBackdrop.current,
    )
}

/**
 * 底部按钮编辑行：固定按 [PlayerBottomAction.entries] 顺序渲染等宽槽位，
 * 每个按钮靠 offset 从「基准槽」滑到「当前槽」——非拖拽芯片槽位变化走弹簧动画，
 * 拖拽芯片槽位直接吸附（跟手位移已补足差值，视觉连续）。拖过半格即换位。
 *
 * 点按（未越过 slop 抬起）= 隐藏/显示该按钮（隐藏态：压暗 + 标题划线）。
 *
 * 图标颜色由行内统一给出（[MaterialTheme.colorScheme.onSurface]，与同卡片里
 * 「底部按钮」「拖动排序 · 点按隐藏或显示」这些文字同色）；**不再传播放界面的强调色**
 *（2026-10-30 用户口径："底部按钮设置里的图标颜色请跟随那个弹窗的文字色，不要跟着播放界面的颜色"）。
 */
@Composable
internal fun PlayerBottomActionsEditorRow(
    state: PlayerBottomActionsEditState,
    playMode: Int,
    icon: @Composable (PlayerBottomAction, Color) -> Unit,
    modifier: Modifier = Modifier,
    // 用户开始调整底部按钮（点按显隐 / 拖动换位）时回调（2026-10-30：预览自动跳回播放界面页）
    onUserInteract: () -> Unit = {},
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val slotCount = PlayerBottomAction.entries.size
    var rowWidthPx by remember { mutableStateOf(0) }
    val slotWidthDp = if (rowWidthPx > 0) with(density) { (rowWidthPx / slotCount.toFloat()).toDp() } else 0.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { rowWidthPx = it.width },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerBottomAction.entries.forEach { action ->
            val baseIndex = action.ordinal
            val currentIndex = state.order.indexOf(action).coerceAtLeast(0)
            val isDragging = state.draggingAction == action
            val hidden = action in state.hidden
            // 后台始终跟踪弹簧值：拖拽芯片松手归位后切回它，槽位已就绪、无跳变
            val animatedSlotOffset by animateDpAsState(
                targetValue = slotWidthDp * (currentIndex - baseIndex),
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                label = "chipSlotOffset",
            )
            val slotOffset = if (isDragging) slotWidthDp * (currentIndex - baseIndex) else animatedSlotOffset
            val pressScale by animateFloatAsState(
                targetValue = if (isDragging) 1.08f else 1f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                label = "chipScale",
            )
            // 跟手位移：拖拽期直接写状态（手势作用域是受限挂起上下文，不能用 Animatable.snapTo），
            // 松手后在普通协程里做 easeOutQuad 帧动画归零，归零后清除拖拽态、切回槽位弹簧值
            val dragX = remember(action) { mutableFloatStateOf(0f) }
            val settleDrag: () -> Unit = {
                scope.launch {
                    val start = dragX.floatValue
                    if (start != 0f) {
                        val durationNanos = 220_000_000L
                        val startTime = withFrameNanos { it }
                        var elapsed = 0L
                        while (elapsed < durationNanos) {
                            withFrameNanos { now -> elapsed = now - startTime }
                            val t = (elapsed / durationNanos.toFloat()).coerceIn(0f, 1f)
                            val eased = 1f - (1f - t) * (1f - t)
                            dragX.floatValue = start * (1f - eased)
                        }
                    }
                    dragX.floatValue = 0f
                    if (state.draggingAction == action) state.draggingAction = null
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .zIndex(if (isDragging) 1f else 0f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = dragX.floatValue
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .offset(x = slotOffset)
                        .pointerInput(action, slotWidthDp.value) {
                            // 槽位宽 = 行宽/槽位数（芯片内容宽 ≠ 槽位宽，换位判定必须用槽位宽）
                            val slotPx = slotWidthDp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var isDrag = false
                                var overX = 0f
                                var overY = 0f
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val delta = change.positionChange()
                                    overX += delta.x
                                    overY += delta.y
                                    if (!isDrag && abs(overX) > viewConfiguration.touchSlop &&
                                        abs(overX) > abs(overY)
                                    ) {
                                        isDrag = true
                                        onUserInteract()
                                        state.draggingAction = action
                                    }
                                    if (isDrag) {
                                        change.consume()
                                        var newX = dragX.floatValue + delta.x
                                        val half = slotPx / 2f
                                        while (slotPx > 0f && abs(newX) > half) {
                                            val dir = if (newX > 0) 1 else -1
                                            val current = state.order.indexOf(action)
                                            val target = current + dir
                                            if (current < 0 || target < 0 || target >= state.order.size) {
                                                newX = newX.coerceIn(-half, half)
                                                break
                                            }
                                            state.moveTo(action, target)
                                            newX -= dir * slotPx
                                        }
                                        dragX.floatValue = newX
                                    } else if (delta != androidx.compose.ui.geometry.Offset.Zero) {
                                        // 判定前也持续消费：防父级滚动手势抢走
                                        change.consume()
                                    }
                                }
                                if (isDrag) settleDrag()
                                else {
                                    onUserInteract()
                                    state.toggleHidden(action)
                                }
                            }
                        },
                ) {
                    Box(Modifier.alpha(if (hidden) 0.38f else 1f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // 图标色 = 弹窗文字色（与下面 action.title 同一色源），不跟播放界面强调色
                            icon(action, MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                action.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (hidden) TextDecoration.LineThrough else null,
                            )
                        }
                    }
                }
            }
        }
    }
}
