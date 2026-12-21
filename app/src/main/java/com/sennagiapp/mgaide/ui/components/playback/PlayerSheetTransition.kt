package com.sennagiapp.mgaide.ui.components.playback

import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.shape.CircleShape
import com.sennagiapp.mgaide.ui.player.LocalVinylDiscStyle
import com.sennagiapp.mgaide.R
import androidx.compose.ui.res.painterResource
import android.content.Context
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.squircle.squircleBorder
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.sennagiapp.mgaide.ui.components.artwork.playbackArtworkShadow
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
import com.sennagiapp.mgaide.ui.components.miniplayer.scaledAlpha
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import coil.imageLoader
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes

/**
 * 迷你播放器 ↔ 播放界面 的过渡状态。
 *
 * 单一真相是 [progress]（0f..1f），动画由代数 [animationRequest] 触发。
 *
 * ## 分层模型（对齐参考实现）
 *
 * 旧版把两边各自录成**一整块**离屏图层，再在共享容器里做交叉淡化。问题在于全屏那一块是
 * 按整屏录制的贴图：容器还小时它被等比缩到胶囊尺寸，看起来就是「整屏画面被压扁塞进胶囊」，
 * 与迷你播放器那块互溶 —— 这是"生硬"的根源。
 *
 * 现在按职责拆成四路，各走各的曲线：
 *
 * | 图层                  | 录制内容                     | 过渡中的行为                        |
 * |----------------------|------------------------------|-----------------------------------|
 * | [miniContentLayer]   | 迷你播放器的封面/文字/按钮（不含外壳） | 跟随容器上沿上移，0 → 0.3 淡出      |
 * | [fullBackgroundLayer]| 播放界面的背景（流光 / 模糊封面）      | 0 → 0.2 快速铺满，负责「接管底色」   |
 * | [fullContentLayer]   | 播放界面的其余内容                | 0.1 → 0.6 淡入                     |
 * | 外壳（合成期实时绘制）  | 容器底色 + 随进度插值的圆角        | 1 → 0 退场（前 0.2）               |
 *
 * 关键差别还有两条：
 *
 * 1. **全屏图层不再缩放**。容器虽然从胶囊长到整屏，但全屏内容始终按录制时的原始尺寸绘制，
 *    只是被容器路径裁剪、并随 alpha 淡入 —— 观感是"幕布拉开"，而不是"画面被压扁"。
 * 2. **封面是独立一层**（见 [PlayerSheetArtworkOverlay]），从迷你播放器的封面矩形连续插值到
 *    播放界面的封面矩形。同一张封面在长大，而不是两处封面各自出现。
 */
@Stable
class PlayerSheetTransitionState {

    /** 0f = 迷你播放器归位；1f = 播放界面铺满整屏。过渡的唯一真相。 */
    var progress by mutableFloatStateOf(0f)
        internal set

    /** 期望的终点状态。拖拽过程中它与 [progress] 可以不一致（松手才定归属）。 */
    var targetOpen by mutableStateOf(false)
        internal set

    /** 代数式动画触发计数：任何"需要重新跑一次动画"的事件都让它 +1。 */
    var animationRequest by mutableIntStateOf(0)
        internal set

    var isDragging by mutableStateOf(false)
        internal set

    /**
     * 编辑页的三个弹窗（背景/外观/功能）是否展开（2026-12-04 用户「编辑页的三个弹窗随便
     * 一个被展开时，在弹窗上方空白处下滑会触发下拉关闭播放界面的手势，请屏蔽掉」）。
     *
     * 展开期间 HomeNavigation 的整屏 `draggable` 置为 disabled（enabled 翻转会重置手势
     * 节点、不回调 onDragStopped，与 scrubbing 同款处理），弹窗收起即恢复。
     */
    var editPanelOpen by mutableStateOf(false)
        internal set

    /** 拖拽起点决定输入归属：从迷你播放器起手，和从播放界面起手，松手判定不同。 */
    var inputOwner by mutableStateOf(PlayerInputOwner.MINI)
        internal set

    /** 松手时注入的甩动速度（progress/秒，正=朝播放界面）。 */
    internal var pendingVelocity = 0f

    /**
     * 本轮落定是否来自拖拽松手：拖拽松手走 Melox 同款高速弹簧（见 [runAnimation]），
     * 程序化开关与取消回弹保持 360/400。由 [endDrag] 置位、动画结束清零。
     */
    internal var settleAfterDrag = false

    // ── 图层与几何（窗口坐标；由各自宿主在布局/绘制阶段回填）────────────────────

    /** 迷你播放器的卡片/圆球本体（不含阴影外框）。容器从这个矩形长出去。 */
    var miniBounds by mutableStateOf(Rect.Zero)
    var miniCornerRadius by mutableFloatStateOf(0f)

    /** 迷你播放器整块（含外壳）。整块路径与圆球形态使用。 */
    var miniLayer by mutableStateOf<GraphicsLayer?>(null)

    /** 迷你播放器的内容（不含外壳），分层路径使用。 */
    var miniContentLayer by mutableStateOf<GraphicsLayer?>(null)
    var miniContentBounds by mutableStateOf(Rect.Zero)

    /**
     * 内容层录制的**原始像素尺寸**（布局尺寸，未缩放）。
     *
     * 2026-11-30 横屏：卡片外层有 graphicsLayer 0.78 缩放，`recordPlayerSheetLayer`
     * 录进图层的像素是**布局尺寸**渲染的结果；而 miniContentBounds 已是**视觉**矩形
     * （见 reportMiniPlayerContentGeometry）。合成器画内容层时必须把像素按
     * `视觉宽 / 录制宽` 缩回，否则文字/按钮会按原布局尺寸铺开 —— 比视觉大一圈。
     * 竖屏两者相等，此字段无感。
     */
    var miniContentPixelSize by mutableStateOf(IntSize.Zero)

    /** 播放界面的背景与内容，按整屏录制。 */
    var fullBackgroundLayer by mutableStateOf<GraphicsLayer?>(null)
    var fullContentLayer by mutableStateOf<GraphicsLayer?>(null)

    var fullBounds by mutableStateOf(Rect.Zero)

    /**
     * 各路图层的**已录制尺寸**，由 [recordPlayerSheetLayer] 录制后写入。
     *
     * 为什么不能直接读 `GraphicsLayer.size` 判断就绪：`size` 是普通属性，
     * **不是 Compose 的可观察状态**，快照系统看不到它变化。早先版本用它做
     * "就绪后再接管"的判定，`snapshotFlow` 永远收不到 true（每次白等 600ms 超时，
     * 期间迷你播放器已停画 ⇒ 屏幕上什么都没有）。
     * 把尺寸显式写进快照状态后，就绪与否是可观察的，组合期与绘制期都能安全判定。
     *
     * 注意这里记的是**尺寸**而不是"图层对象非空"：图层对象在挂载那一刻就被赋值，
     * 从赋值到真正录下第一帧之间还隔着一次绘制，用对象判定会放出空白帧。
     */
    internal val recordedSizes = mutableStateMapOf<PlayerSheetLayerRole, IntSize>()

    /** 迷你侧封面在窗口中的矩形。可用时才有资格启用独立封面层。 */
    var miniArtworkBounds by mutableStateOf(Rect.Zero)

    /**
     * 播放界面侧各锚点上报的封面矩形。
     *
     * 播放界面里能当"封面飞行终点"的不止一处：封面页是那张大卡片，歌词页是顶部那个
     * 56dp 小专辑图。两处各写各的槽位、互不覆盖，由 [activeArtworkAnchor] 决定用哪一个 ——
     * 于是在歌词页下拉关闭时，飞行就是从那张小专辑图起飞落回迷你播放器的（一镜到底）。
     * 将来出现没有封面的页面，把 [activeArtworkAnchor] 置 null 即可：飞行层自然不接管，
     * 两侧原生封面照常跟手淡入淡出。
     */
    private val artworkAnchors = mutableStateMapOf<PlayerSheetArtworkAnchor, ArtworkAnchor>()

    /** 当前可见页面的封面锚点；null 表示该页没有封面锚点（无专辑图页面）。 */
    var activeArtworkAnchor: PlayerSheetArtworkAnchor? by mutableStateOf(
        PlayerSheetArtworkAnchor.COVER_PAGE,
    )

    /** 播放界面侧的封面矩形：取当前锚点上报的值。锚点未上报时为零矩形 ⇒ 不启用飞行层。 */
    val fullArtworkBounds: Rect
        get() = activeArtworkAnchor?.let { artworkAnchors[it]?.bounds } ?: Rect.Zero

    /**
     * 过渡期间**冻结**的封面端点矩形（源, 目标）。
     *
     * 与参考实现同做法：过渡一开始就把两侧矩形锁住，之后只在对应一侧**重新上报**时更新。
     * 目的：飞行途中任一端的布局若有微小位移（播放界面封面卡片自己的缩放动画、
     * 富化引起的重排），终点每帧都在动，"飞过去"就永远落不到位 ——
     * 观感是封面在终点前抖动、或者停在半路。
     */
    private var frozenArtworkBounds: Pair<Rect, Rect>? = null

    /** 飞行层实际使用的源矩形（冻结优先）。 */
    val overlayMiniArtworkBounds: Rect get() = frozenArtworkBounds?.first ?: miniArtworkBounds

    /** 飞行层实际使用的目标矩形（冻结优先）。 */
    val overlayFullArtworkBounds: Rect get() = frozenArtworkBounds?.second ?: fullArtworkBounds

    /** 两侧封面矩形都可用时把端点锁住（只锁一次，后续由各侧上报刷新）。 */
    private fun freezeArtworkBounds() {
        if (frozenArtworkBounds == null && miniArtworkBounds.isUsable() && fullArtworkBounds.isUsable()) {
            frozenArtworkBounds = miniArtworkBounds to fullArtworkBounds
        }
    }

    /**
     * 该侧从未上报过时，补一次首报后再冻结。
     *
     * 点按路径上 `open()` 有可能跑在播放界面封面首次上报**之前**（预热没赶上、
     * 或首帧几何正好晚一拍）：那时 [freezeArtworkBounds] 因矩形不可用而什么都不锁，
     * 而后续刷新又写成 `frozenArtworkBounds?.let { ... }` —— 空着就永远补不上，
     * 飞行层只能退回**未冻结**的实时矩形，端点随布局漂移。
     *
     * 所以端点上报统一走这里：已冻结就刷新对应一端；没冻结就尝试整体锁一次
     *（另一端齐了才成立，[freezeArtworkBounds] 自带守卫）。
     *
     * ⚠️ **只在过渡已起手时**才去补锁：静止态下换页/切歌时封面位置本来就在变，
     * 那时锁住端点纯属污染，下次过渡会拿一个过期矩形当终点。
     */
    private fun adoptArtworkEndpoint(isTarget: Boolean, bounds: Rect) {
        val current = frozenArtworkBounds
        if (current != null) {
            frozenArtworkBounds = if (isTarget) {
                current.first to bounds
            } else {
                bounds to current.second
            }
            return
        }
        // 只有「用户已经发起过一次过渡」才补锁，其余情况交给 open()/beginDrag() 冻结
        if (targetOpen || isDragging) freezeArtworkBounds()
    }

    /**
     * 可直接绘制的封面位图。
     *
     * **这是参考实现与 MGAide 最关键的一处结构差异**：参考项目的封面是本地同步位图
     * （另有占位图兜底），所以它敢把"接管"判据写成纯粹的对象存在性；MGAide 若把判据押在
     * 异步 painter 上，就会因为"这一层要等过渡开始才挂载、加载整段没完成"而全程无图。
     * 现在位图由 [playerSheetArtworkPreload] 的 listener 在**换曲时**就取到，点开时早已就绪。
     *
     * 刻意**不是**快照状态：它只在"能画"判据已为 true 之后被飞行层读取，判据本身用的是
     * [artworkBitmapUrl]（同一 listener 在主线程上一前一后写入），让位图去驱动重组反而是浪费。
     */
    internal var artworkBitmapPayload: ImageBitmap? = null

    /**
     * 位图已就绪的封面地址（换曲防串图）。
     *
     * 存地址不存布尔量：换曲后上一首的位图仍躺在 Coil 缓存里，布尔量会让换曲后的第一帧
     * 放出**上一首**的封面。与 [artworkCoverUrl] 相等才算"能画"。
     */
    var artworkBitmapUrl: String? by mutableStateOf(null)

    /** 迷你侧封面的圆角（px）。胶囊是 12dp 圆角，液态玻璃球 / 首页播放球是正圆（=半径）。 */
    var miniArtworkCornerRadius by mutableFloatStateOf(0f)

    /** 播放界面封面的圆角（px）：取当前锚点上报的值，飞行终点才能与真实封面严丝合缝。 */
    val fullArtworkCornerRadius: Float
        get() = activeArtworkAnchor?.let { artworkAnchors[it]?.cornerRadius } ?: 0f

    /**
     * 当前封面地址。与 [artworkBitmapUrl] 一起构成"飞行层能不能画"的判据。
     *
     * 为什么不只留一个布尔量：换曲时上一首的位图还躺在 Coil 的记忆缓存里，只有布尔量的话
     * 换曲后第一帧仍然算"就绪"，于是放出去的是一张**上一首的封面**。存地址则天然对得上号。
     */
    var artworkCoverUrl: String? by mutableStateOf(null)

    /** 合成器自身在窗口中的位置：把窗口坐标换算回绘制坐标用。 */
    var compositorOrigin by mutableStateOf(Offset.Zero)

    /** 屏幕物理圆角（px）。静止铺满时容器圆角与它对齐，避免与真实圆角错位跳变。 */
    var screenCornerRadius by mutableFloatStateOf(0f)

    /**
     * 长按编辑态是否打开（由 PlayerOverlayScreen 每帧同步）。
     *
     * 编辑态的页面底是铺满全屏的深色 `0xFF1A1A1A`，要求四角**直角**；而播放界面根节点
     * 平时按 [screenCornerRadius] 裁圆角，会把这块深色底的角一起裁成圆弧、露出底下的首页
     *（2026-10-30 用户反馈"黑色的编辑状态背景还是能看到圆角"）。
     * 所以编辑期间宿主按这个标志撤掉根节点的圆角裁切，退出编辑立即恢复。
     */
    var editModeActive by mutableStateOf(false)

    /**
     * 播放界面是否曾经被打开过（一旦为真，直到本状态对象销毁都保持）。
     *
     * **这是「展开流畅度」与参考项目 Melox 之间唯一的实体差距**（2026-12-08 用户第三次
     * 反馈「还是很卡，和 Melox 没法比，其实甚至根本没变化」之后查证确认）。
     *
     * 我们先前的口径是「懒挂载」：收起即卸载，理由是"播放界面里有歌词滚动/视频/定时器，
     * 常驻代价高"。代价确实存在，但**换来的代价更大**：每次展开都要把 3000+ 行的播放页
     * 从零重建 ——
     *   · 整页重组 + 布局（首帧）；
     *   · 封面重新解码（Coil，1100px 软件位图）；
     *   · `AlbumTones.tonesFor` 重新取色（`canonicalize` + `signatureOf` 共三次
     *     `createScaledBitmap`）；
     *   · 两路整屏图层**首次录制**（离屏纹理分配 + 50dp 高斯 + AGSL），要跨 2~3 帧。
     *
     * 而合成器在图层就绪前什么都不画（`drawFullPart` 里 `layerWidth <= 0` 直接 return），
     * 所以动画起手那几帧容器里只有底色 —— 用户看到的「背景层是同时加载到」就是它。
     * Melox 之所以「像是一直在后台」，就因为它 `hasBeenShown` 之后宿主永久常驻，
     * 展开只画现成贴图，一次重建都不做。
     *
     * 常驻后的代价用「不绘制」抵消：收起态的宿主在 [playerSheetDrawsInPlace] 里
     * 对 FULL_* 一路返回 false（`fullAtRest` 为假），且 [needsLayers] 为假 ⇒ 不录制，
     * 只有组合/布局常驻，没有离屏纹理和每帧绘制。歌词滚动/定时器仍在跑，
     * 但它们本来就在兜底成本内（见 [morphingState] 对自驱动动画的冻结）。
     */
    var hasBeenShown by mutableStateOf(false)
        private set

    /**
     * 播放界面是否需要在组合树里"活着"。
     *
     * 与参考项目 Melox 的 `fullPlayerHostMounted` 对齐：**首次打开后永久常驻**
     *（`hasBeenShown || isDragging`），不再收起即卸载 —— 理由见 [hasBeenShown]。
     *
     * 过渡期间（0 < progress < 1）由合成器接管绘制，两端各自控制原地绘制
     *（见 [playerSheetDrawsInPlace]），所以常驻不会产生双重绘制。
     */
    val fullMounted: Boolean get() = hasBeenShown || targetOpen || progress > STILL_LOW

    /**
     * 预挂载预热：手指**按下**迷你播放器（尚未松手）就提前把播放界面组合进组合树。
     *
     * 「有概率卡一下」的根因：此前点开的同一帧才组合整个播放界面（三千余行、取色、
     * 模糊节点），重组 + 布局 + 两个全屏图层的**首次录制**（触发离屏纹理分配）全部
     * 挤在动画第一帧，这一帧超过 16ms 就是肉眼可见的一次顿挫 —— 概率性取决于当时
     * 主线程忙不忙。
     *
     * 预热把手势"按下 → 松手"之间那 ~80-150ms 让给组合与布局：松手 [open] 时
     * 播放界面已经布好，动画第一帧只剩"录两路图层"，纹理分配也已在预热帧完成
     *（预热期间 [needsLayers] 同样为 true，图层会录好第一帧）。
     * 预热的界面以 alpha=0 挂载、不注册返回拦截，视觉与事件上都不存在。
     * 松手时若没发生预热（快速点按），行为与旧版完全一致。
     */
    var prewarmed by mutableStateOf(false)
        internal set

    /** 手指按下（预热开始）。已打开/已在过渡中则忽略。 */
    fun beginPressPrewarm() {
        if (!targetOpen && !isDragging && progress <= STILL_LOW) prewarmed = true
    }

    /** 手指抬起/取消：若未真正打开，撤掉预热（界面随即卸载，用户无感知）。 */
    fun endPressPrewarm() {
        prewarmed = false
    }

    /**
     * 冷启动静默预热：首页空闲后把播放界面**提前组合**进组合树。
     *
     * 2026-12-09 用户：「现在很流畅了，不过还有一个极端的。就是冷启动后的第一次展开还是
     * 必定卡，之后才流畅。这个能优化吗」。
     *
     * 根因就在 [hasBeenShown]：**冷启动后第一次展开时它还是 false**，播放界面根本不在
     * 组合树里，于是整页要从零走一遍 —— 3000+ 行重组 + 布局、封面解码、[AlbumTones]
     * 取色（`canonicalize` + `signatureOf` 共三次 `createScaledBitmap`）、两路整屏图层的
     * **首次录制**（离屏纹理分配 + 50dp 高斯 + AGSL 着色器首次编译）。这些全挤在动画
     * 第一帧，那一帧就是用户摸到的那次顿挫。
     *
     * 第二次之后之所以流畅，正是因为 [hasBeenShown] 已是 true：宿主常驻、图层常驻、
     * 取色与封面都已缓存。所以这里做的事就是**把「第一次」提前变成「第二次」** ——
     * 在用户还没点迷你条时就把这份成本付掉，付在首页空闲的窗口里。
     *
     * ⚠️ **为什么复用 [hasBeenShown] 而不是 [prewarmed]**：后者带 [prewarmGated]
     *（整屏事件拦截），只在「手指按下 → 松手」那几十毫秒里成立；若让它长期为真，
     * 首页整片点不动。而 [hasBeenShown] 本就是「已打开过」的**完备状态** ——
     * 提前置真得到的行为，与用户第二次展开时逐像素相同，不需要新增任何判据，
     * 也不会牵动 [hostDisplaced] / [inputGated] 那几条已经调平的判据。
     *
     * ⚠️ **代价必须说清**：冷启动后首页会多一次后台组合 + 两路整屏图层首录
     *（约 30~60ms 主线程 + 两块全屏离屏纹理）。所以**不能放在首帧** ——
     * 调用方必须等首页入场结束、用户尚未操作时再调（见 NavGraph 的
     * [IDLE_PREWARM_DELAY_MS]）。放在首帧就等于把省下来的卡顿换成启动变慢。
     *
     * 可重复调用：已预热/正在展开/正在拖拽/已在过渡中都直接返回。
     */
    fun beginIdlePrewarm() {
        if (hasBeenShown || targetOpen || isDragging || progress > STILL_LOW) return
        hasBeenShown = true
    }

    // ── 整屏淡入淡出入口（2026-11-03「编辑样式」）────────────────────────────
    //
    // 播放样式详情页点「编辑样式」要的是「直接全屏淡入、第一眼就是缩小后的编辑态」。
    // 原先复用形变入口：先压暗 + 等迷你条长到整屏（约 1s），落定后才补一段编辑入场动画——
    // 观感就是"点了之后干等，然后突然出现，再自己模拟长按缩小"。
    // 现在走旁路：progress 直接置 1（整段不经过合成器形变），整屏可见度由 [overlayAlpha]
    // 单独渐变；退出时先淡出、归零后才卸载。

    /** 当前是否处于「整屏淡入淡出」入口（而不是迷你播放器 → 全屏的容器形变）。 */
    var fadeTransition by mutableStateOf(false)
        private set

    /**
     * 整屏可见度。普通过渡恒为 1；只有 [fadeTransition] 期间由 tween 驱动。
     * 宿主（FullScreenPlayerOverlay）在绘制阶段读进 graphicsLayer.alpha。
     */
    var overlayAlpha by mutableFloatStateOf(1f)
        internal set

    /**
     * 下层页面被「编辑样式」压下去的程度（0f..1f）。
     *
     * 2026-11-04 用户口径：「点击编辑样式时，当前页面要压暗向中心缩小，就像被那个编辑界面
     * 压下去一样，压下去的那个页面带圆角；从播放界面退出时要有对应的回升浮起动画」。
     *
     * 只在 [fadeTransition] 期间非零，由 [runFadeAnimation] 与 [overlayAlpha] 同时驱动，
     * 但**不同长**：压入 320ms（与长按编辑里预览卡的收缩同长同缓动）、回升 460ms
     * （长于淡出，把"浮起"的尾巴留在画面上）。
     *
     * 宿主（NavGraph 的 NavDisplay）在**绘制阶段**读它（见 [stylePreviewPagePush]），
     * 所以整段动画不会让三千行的 NavGraph 重组，只重绘。
     */
    var pagePush by mutableFloatStateOf(0f)
        internal set

    /** 是否处于「静止」态（两端）。静止时各自原地绘制，合成器让位，避免双重绘制。 */
    val isStill: Boolean get() = progress <= STILL_LOW || progress >= STILL_HIGH

    /**
     * 过渡态：宿主应**几何让位**（整体移出屏幕），让事件落回迷你播放器与首页。
     *
     * 2026-12-09 用户：「过渡态的时候似乎播放界面原本位置的按钮好像还生效，导致我收起时
     * 想立刻展开时点到的是暂停/播放或者其他按钮，优化一下，过渡态不要触发」。
     *
     * 问题不在事件派发，而在**命中几何**：容器形变期间屏幕上是缩小的画面，可宿主仍是
     * 铺满全屏、zIndex 4 的节点，内部按钮的布局坐标从来没挪过 —— 点哪儿都命中原来的控件。
     *
     * 为什么不用"加个透明层吃掉事件"：吃掉之后迷你播放器也收不到，收起中途想再展开
     * 就得干等动画跑完。位移是唯一能同时做到"内部全失效"和"事件穿透给下层"的手段
     * （命中测试走变换后的矩形，收起态本来就在用，见 FullScreenPlayerOverlay）。
     *
     * 排除三种情形：
     * - **拖拽中**：手指正按在页面上，位移会把这次下拉判成取消；
     * - **淡入淡出旁路**：progress 恒为 1，页面就在原处，本该可以点；
     * - **预热**（[prewarmed]）：**不能**位移。预热的目的就是让页面在原位完成组合 +
     *   布局 + 图层首录，封面/整屏几何都在这一刻第一次上报。若此时把宿主移出屏幕，
     *   上报的全是屏幕外的假坐标，`open()` 冻结到的飞行终点也是假的 ——
     *   表现正是「点按展开时专辑图先往下走一截」（2026-12-09 用户反馈，上滑正常、点按异常）。
     *   预热期改由一层整屏拦截吃掉事件（见 `playerSheetPrewarmInputBlocker`）。
     *
     * ⚠️ 判据不是"整个未落定窗口"而是带一段**提前退出**：展开侧 progress 到
     * [INPUT_GATE_RELEASE]（0.995）就放行，比 isStill 的 0.9985 早一两帧。
     *
     * 2026-12-09 用户「展开结尾概率轻微一顿一顿」：原判据在 progress 跨过
     * STILL_HIGH 那一帧同时翻转三件事 —— 合成器退场、真实页面原地接管、
     * 宿主从屏幕外跳回原位。最后这一跳会让整棵播放页子树的 `onGloballyPositioned`
     * 回调集中触发（三千余行、几十处上报），主线程同一帧还要做图层回收与接管合成，
     * 就是收尾那一顿的实体来源。
     *
     * 提前放行让位移撤回的时机落在**过渡还在跑、用户还没察觉**的窗口里：
     * 几何回调分散在最后几十毫秒内完成，接管那一帧不再有一次性的回调洪峰。
     * 观感无损：0.995 时容器已铺满 99.5% 屏幕，剩余动画不足一帧。
     */
    val inputGated: Boolean
        get() = when {
            fadeTransition -> false
            isDragging -> false
            // 展开：提前到 0.995 放行，把几何回调从接管那一帧挪走。
            // progress 仍为 0 时（open() 刚调用、动画尚未起手）宿主还在原位，
            // 上报的是真实坐标，不该拦 —— 那正是冻结飞行终点的那一次。
            targetOpen -> progress > 0f && progress < INPUT_GATE_RELEASE
            // 收起：整段都拦，落定到 0 才放行（此时宿主本来就被移出屏幕，无回调洪峰）
            else -> progress > STILL_LOW
        }

    /**
     * 预热期是否需要在宿主上盖一层**整屏事件拦截**（不位移）。
     *
     * 预热时宿主已挂载、铺满全屏但完全不可见，第二根手指落在按钮布局位置上会命中。
     * 这时不需要"穿透给下层"（手指本来就按在迷你条上，松手才会触发 open），
     * 吃掉即可。等 `open()` 被调用、预热撤销后，[inputGated] 接管位移。
     */
    val prewarmGated: Boolean
        get() = prewarmed && isStill

    /**
     * 已请求展开、但弹簧**还没起手**（progress 仍为 0）的那一小段。
     *
     * 2026-12-09 用户「点按展开时往下飞的问题还在」（附截图：容器已铺满，专辑图仍压在
     * 迷你条位置偏下）。根因是 [open] 末尾会清掉 [prewarmed]，而 progress 要等下一帧
     * 动画才离开 0 —— 中间这一两帧里，宿主的位移判据
     * `progress <= 0f && !isDragging && !prewarmed` 三条全成立，被判成"收起态"
     * 当场把宿主移出屏幕；同一时刻 [inputGated] 的展开判据是 `progress > 0f`，
     * 也为 false，于是 [updateFullArtworkBounds] 的守卫形同虚设 ——
     * 屏幕外的假坐标被写进飞行终点，封面朝下方飞。
     *
     * 上滑走 [beginDrag]、不经过 [open]，所以这个窗口只在点按路径上出现。
     *
     * 语义：**宿主必须留在原位量坐标**。窗口自己会关 —— progress 一离开 0 就失效，
     * 之后照常交给 [inputGated] 的位移闸门，过渡态的按钮误触不会回来。
     */
    val awaitingAnimationStart: Boolean
        get() = targetOpen && !fadeTransition && progress <= STILL_LOW && !isDragging

    /**
     * 已请求收起、但**交接还没完成**的那一小段。
     *
     * 2026-12-09 用户「全屏播放界面时通过系统返回触发关闭，会全屏消失一下之后又出现进行
     * 过渡态的动画」：这是 [awaitingAnimationStart] 的镜像面 —— 上一版只堵了展开侧，
     * 收起侧漏了同样的窗口。
     *
     * 收起起手时 progress 仍是 1：此时 [isStill] 为真 ⇒ [compositorActive] 为 false
     * （合成器不画），真实页面靠 `fullAtRest` 原地画着，**画面全靠这个宿主**。
     * 而 [inputGated] 的收起分支判据是 `progress > STILL_LOW`，那一刻直接为真 ⇒
     * [hostDisplaced] 立刻把宿主移出屏幕 ⇒ 整屏空白。等 progress 掉到 0.9985 以下
     * 合成器才接管，画面重新出现 —— 用户看到的就是"消失一下再进行过渡动画"。
     *
     * 语义与展开侧对称：**宿主不能在自己是唯一画面来源时让开**。
     */
    val handoffPending: Boolean
        get() = !targetOpen && !fadeTransition && progress >= STILL_HIGH && !isDragging

    /**
     * 宿主此刻是否被**整体移出屏幕**（[FullScreenPlayerOverlay] 的 translationY 依据）。
     *
     * 全工程唯一出处：宿主位移与 [updateFullArtworkBounds] 的几何守卫都读它。
     *
     * 以前这两处各写各的判据（位移用 `progress<=0 && !dragging && !prewarmed`，
     * 守卫用 `inputGated`），两者在「open() 刚调用、弹簧还没起手」的那一两帧里不一致 ——
     * 位移判成"收起"把宿主挪走，守卫却认为"没在过渡"照单全收，屏幕外假坐标
     * 污染飞行终点。分开写就一定会再错开，合成一条就没有"对不齐"这回事。
     *
     * ⚠️ 核心不变式：**只有别处确实在画这一帧，宿主才准让开**。
     * 两端各有一个"画的人还没接手"的窗口（[awaitingAnimationStart] /
     * [handoffPending]），都必须留在原位 —— 否则就是一次可见的整屏空白。
     */
    val hostDisplaced: Boolean
        get() {
            // 展开：已请求展开、但弹簧还没起手。宿主必须在原位量坐标，不能挪
            if (awaitingAnimationStart) return false
            // 收起：已请求收起、但合成器还没接管。此刻画面全靠宿主原地画，不能让开
            if (handoffPending) return false
            // 真·过渡期一律让开（含展开末段提前放行、收起中段）
            if (inputGated) return true
            // 收起静止：宿主本来就在屏幕外
            return progress <= STILL_LOW && !isDragging && !prewarmed
        }

    /**
     * 手势层是否应当**在场**（[FullScreenPlayerOverlay] 的 draggable 挂载依据）。
     *
     * 2026-12-09 用户「现在是手指上滑下滑连贯不了了，上滑展开时下滑会触发下层也就是音频页
     * 的内容滑动。不过下滑时再快速上滑就没这问题」。
     *
     * 根因不在手势本身，而在**位移与手势挂在同一个节点**上：过渡期 [hostDisplaced] 为真，
     * 那个节点被 translationY 整体移出屏幕，`draggable` 跟着一起走了。手指重新按下时
     * 命中不到它，竖滑自然落到下层页面 ——「展开途中往下拉」就成了滚动下层列表。
     *（同一次手势里反向不经过重新命中，所以「下滑时再快速上滑」反而是好的。）
     *
     * 现在手势与画面拆成两层：画面照旧被移出屏幕（内部按钮仍然点不到，8.6.695 的
     * 「过渡态不要触发」不回退），但手势层永远留在原位接住竖滑。
     *
     * 这里的判据回答的是「手势层要不要存在」，不是「宿主在不在屏幕上」：
     * 收起静止时整层必须**不参与命中**，否则铺满全屏的手势层会把首页整个盖死。
     */
    val sheetGestureEngaged: Boolean
        get() = progress > STILL_LOW || isDragging || prewarmed ||
            awaitingAnimationStart || handoffPending


    /**
     * 绘制阶段的收口布尔量。
     *
     * 为什么必须收口：`progress` 每帧都在变，[recordPlayerSheetLayer] 的绘制修饰符里**直读**
     * 它（哪怕只是拼进一个布尔判断）也会让该修饰符每帧失效 —— 于是整屏两路图层每帧重录一次：
     * 背景里有 50dp 高斯与流光着色器，内容层是整页子树，两份满屏录制叠在过渡的每一帧上，
     * 就是"过渡偶尔掉帧"的主要来源。录音本身没问题，问题是被"容器在动"驱动着录。
     *
     * 派生值只在**翻转时**失效（进入/离开过渡、落定、图层就绪），所以图层只在真正的内容
     * 变化（流光推进、进度条跳动、黑胶旋转）时才重录；容器运动不再牵动录制。
     */
    internal val compositorActiveState = derivedStateOf { compositorActive }

    /**
     * 合成器**已经组合并正在绘制**的快照标记，全工程唯一的「迷你侧要不要让位」判据。
     *
     * [compositorActive] 是纯判据，但被两处读：合成器在组合期、[recordPlayerSheetLayer]
     * 在绘制期。两处错拍一帧（收起动画被打断、图层换对象、组合尚未重组）就会出现
     * 「迷你卡已停画、合成器还没挂载」—— 胶囊只剩描边、内部整片透明（2026-11-05 用户截图）。
     * 所以让位不再由绘制期自己算：只有合成器真正组合出容器，才把这里置 true；
     * 它没画（含几何不可用 / 离开组合）一律 false，迷你侧继续原地绘制，绝不留空壳。
     */
    internal var compositorDrawing by mutableStateOf(false)

    internal val layersNeededState = derivedStateOf { needsLayers }

    /** [progress] 是否已到铺满端（播放界面侧唯一的"原地绘制"条件）。 */
    internal val fullAtRestState = derivedStateOf { progress >= STILL_HIGH }

    /**
     * 是否处于**容器正在形变**的相位（预热窗口 + 未落定的过渡窗口）。
     *
     * 由播放页里的所有**自驱动动画**（流光色团漂移 / 彩色流光 30fps 帧循环 / 模糊封面
     * Ken Burns）读取：为 true 时它们一律冻结。
     *
     * 为什么要冻结（2026-12-08 用户第三次反馈「展开还是一顿一顿的，是不是因为展开的过程中
     * 太多并行的其他任务？」—— 这次判断对了，而且根因比"占 CPU"严重得多）：
     *
     * 过渡期间 [recordPlayerSheetLayer] 的 `recordNow` 由 [needsLayers] 驱动，而它在整个
     * 未落定窗口里**恒为 true**。这些自驱动动画每帧都在改绘制状态（流光改色团相位、
     * 彩色流光每 33ms 发布一张新位图、Ken Burns 每帧推进位移），于是播放界面根节点的
     * draw 每帧失效 → **两块整屏离屏图层每帧重录一次**（960×1920 纹理 + 50dp 高斯 +
     * AGSL 着色器），与同一段主线程上的弹簧动画抢帧。实测尾部尖峰 32~89ms 就是这么来的。
     *
     * 冻结之后 `recordNow` 虽仍为 true，但内容的 draw 不再失效，**整段过渡只录一次**，
     * 开销归零。这正是参考项目 Melox 顺畅的实体原因 —— 它的 `fullPlayerFramesNeedRecording`
     * 录完就永久为 false（不再录），我们是"每帧都重新录一遍"。
     *
     * 观感上完全无损：这几路背景在过渡里是**正在淡入的贴图**（`drawFullPart` 按曲线给
     * alpha），冻结的那 200~400ms 里根本看不出它在动；落定瞬间 [fullAtRest] 变真，
     * 动画从当前相位续上，没有跳变。
     *
     * 用 `derivedStateOf` 而不是直读 progress：这里每帧都在变，直接读会让读取方每帧重组；
     * 收口成布尔后只在相位切换时失效。
     */
    val morphingState = derivedStateOf { prewarmed || !isStill }

    /** 形变相位的即时值（组合期读取用）。 */
    val morphing: Boolean get() = morphingState.value

    /**
     * 播放界面**是否正在屏幕上可见且静止**（铺满端、且不在形变里）。
     *
     * 自驱动动画（流光 / 彩色流光 / Ken Burns）只在它为真时运行。8.6.685 起播放界面宿主
     * **常驻**（见 [hasBeenShown]），收起态也留在组合树里 —— 此时 `progress = 0`、
     * `isStill` 为真，[morphingState] 反而是 false，若不额外拦一道，收起后这些 30/60fps
     * 循环会**在看不见的地方一直跑**：耗电、发热、并让首页滑动变卡。
     *
     * 这正是当初「常驻代价高」那条顾虑的实体所在，所以常驻必须配套这条闸 ——
     * 常驻省下的是重建成本，这里守住的是后台开销，两头都要。
     */
    val visibleAtRestState = derivedStateOf { progress >= STILL_HIGH && !isDragging }

    /** 可见且静止（组合期读取用）。 */
    val visibleAtRest: Boolean get() = visibleAtRestState.value

    /**
     * 是否处于"未落定"窗口 —— 既没完全收起，也没完全展开。
     *
     * 这是**录制离屏图层的充要条件**：
     * - 完全收起（progress=0 且目标闭合）：迷你播放器原地绘制，没人读图层 → 不录（省一次绘制）；
     * - 完全展开（progress=1 且目标打开）：铺满整屏，此时每帧录一张全屏图层代价很高 → 不录；
     * - 其余全部窗口都录 —— 包括"已决定展开、动画还没起来"的预热段。
     *
     * 用"未落定"而不是"过渡进行中"是有意的：图层就绪判定放在绘制阶段自己做（见
     * [compositorActive]），若录制条件也跟着进度走，一旦某一帧还没录好，就再也没有机会补录，
     * 过渡会卡成"迷你播放器原地不动，最后突然全屏"。条件放宽成"未落定"就没有这个死角。
     *
     * ⚠️ 预挂载预热（[prewarmed]）期间也录：那正是"把首录成本挪出动画第一帧"的手段 ——
     * 图层在手指还按着的时候就录好第一帧，松手后的动画帧零首录开销。
     */
    val needsLayers: Boolean
        get() = prewarmed ||
            if (targetOpen) progress < STILL_HIGH else progress > STILL_LOW

    /**
     * 收起态是否还需要给整屏图层补录一帧 —— 「首次打开过、但两路全屏图层还没录好」。
     *
     * 8.6.685 起宿主常驻（见 [hasBeenShown]），所以收起态播放界面仍在组合树里、**已经布好**，
     * 只是 `progress = 0`、[needsLayers] 为假 ⇒ 不录制 ⇒ 下次展开第一帧仍然没有贴图可画
     * （`drawFullPart` 里 `layerWidth <= 0` 直接 return，容器只剩底色 ——
     * 这就是用户说的「背景层是同时加载到」）。
     *
     * 这里让它在收起态补录一次：录到内容即停，因此**不是每帧都录**，只是一帧的代价。
     * 展开时两路图层都已就绪，`compositorActive` 第一帧就能画出来，不存在"后加载"。
     *
     * ⚠️ 判据只认**两路 FULL 图层**，不能用 [layeredReady] —— 后者还要求
     * `MINI_CONTENT` 已录，而收起态迷你内容层同样不录（没有过渡，没人读它）。
     * 用 `layeredReady` 会让本判据**永远为真**，等于收起态每帧都重录两块整屏图层 ——
     * 比不改还糟（那是后台持续空转）。这里只要两路 FULL 录好就停。
     *
     * 只对「打开过且已收起」生效：从未打开过时不录（那时还没人需要这两路图层，
     * 白白两次整屏离屏纹理分配反而拖慢首次启动）。
     */
    val needsCollapsedLayerFill: Boolean
        get() = hasBeenShown && isStill && progress <= STILL_LOW && !fullLayersRecorded

    /** 两路整屏图层是否都已录到过内容（不含 MINI_CONTENT，理由见 [needsCollapsedLayerFill]）。 */
    private val fullLayersRecorded: Boolean
        get() = (recordedSizes[PlayerSheetLayerRole.FULL_BACKGROUND]?.width ?: 0) > 0 &&
            (recordedSizes[PlayerSheetLayerRole.FULL_CONTENT]?.width ?: 0) > 0

    /**
     * 合成器是否**应该**接管绘制 —— 组合期与录制侧共用的原始判据。
     *
     * ⚠️ 它不是「迷你侧要不要让位」的最终判据：真正让位看 [compositorDrawing]，
     * 由 [PlayerSheetCompositor] 组合成功后写入，绘制阶段只读它，避免组合/绘制错拍。
     * 本判据依赖 [miniLayersReady]，而图层是否录好会随帧变化，所以经
     * [compositorActiveState] 收口后再被组合期读取。
     *
     * ⚠️ 判据里**只等迷你侧**，不等播放界面侧 —— 这是"歌名歌手秒没"的根因所在。
     * 播放界面在 MGAide 是懒挂载的（见 [fullMounted]），从点开到它的图层录下第一帧
     * 要跨 2~3 帧；早先要求三路全齐才接管，接管那一帧 progress 已经走到 0.1~0.3，
     * [playerSheetMiniContentAlpha] 只剩三成甚至 4%，于是文字一上场就已经淡完，
     * 还伴随一次位移跳变（真实节点原地画 → 合成器按已长开的容器定位）。
     * 迷你侧图层在**点开那一帧**就录好了（[needsLayers] 一离开静止态就录），
     * 以它为准就能第一帧接管：文字从满亮度起步、跟着容器上移再淡出。
     * 播放界面侧没就绪不影响正确性 —— 那一路自己守卫（见 [drawFullPart]，
     * 图层为空或 alpha≈0 直接跳过），晚 1~2 帧出现时它的 alpha 本就该在那个水平。
     *
     * [fullBounds] 也**不参与**这个判据：播放界面还没布局的那一两帧，合成器把容器退化成
     * 迷你矩形自己顶上（见 [PlayerSheetCompositor] 的绘制 lambda），画面与静止态一致，
     * 因此接管可以发生在**第一帧**。等它反而是把"秒没"重新引进来。
     * 放在绘制阶段读则完全自愈：哪一帧录制就绪，就从哪一帧开始接管；没接管期间
     * 迷你播放器照常原地绘制（见 [playerSheetDrawsInPlace]），因此不存在空白帧，
     * 也就不需要任何等待门。
     */
    val compositorActive: Boolean
        get() = !isStill && miniLayersReady

    /**
     * 迷你侧图层是否齐备 —— 分层接管的**起点**。
     *
     * 只要求"迷你内容层录到过一帧"+"迷你几何可用"：这两件事在点开那一帧同时成立
     *（该帧 [needsLayers] 已为 true，迷你播放器也早就布好了），所以合成器能在
     * 第一帧接管，迷你内容的退场从 progress≈0 起步（满亮度、零位移，接得上静止画面）。
     *
     * 读 [recordedSizes] 而不是图层对象：图层在挂载瞬间就有对象，但没有内容。
     */
    val miniLayersReady: Boolean
        // ⚠️ 这里能安全地读 recordedSizes，前提是 [registerLayer] 换层时会把该路的旧尺寸
        // 清掉：否则图层对象被换掉（HomeScreen 重建迷你轨道、分支进出都会换新的
        // rememberGraphicsLayer）之后，这份"历史记录"会继续声称录过内容，合成器接管一张
        // 空图层，而真实迷你卡此时已停画 —— 收起时表现就是「卡片只剩壳和飞行封面，
        // 歌名/艺人/按钮整片空白，直到落定才突然出现」（2026-11-04 用户截图）。
        get() = (recordedSizes[PlayerSheetLayerRole.MINI_CONTENT]?.width ?: 0) > 0 &&
            miniBounds.isUsable()

    /**
     * 播放界面侧图层是否齐备。
     *
     * **不参与接管判定**（见 [compositorActive]），只回答"容器里该不该有播放界面内容"。
     * 合成器绘制时本就逐路守卫，这里留一个聚合判据给诊断日志用。
     */
    val fullLayersReady: Boolean
        get() = (recordedSizes[PlayerSheetLayerRole.FULL_BACKGROUND]?.width ?: 0) > 0 &&
            (recordedSizes[PlayerSheetLayerRole.FULL_CONTENT]?.width ?: 0) > 0

    /**
     * 三路图层全齐（诊断/日志用；接管判定见 [compositorActive]）。
     */
    val layeredReady: Boolean
        get() = (recordedSizes[PlayerSheetLayerRole.MINI_CONTENT]?.width ?: 0) > 0 &&
            (recordedSizes[PlayerSheetLayerRole.FULL_BACKGROUND]?.width ?: 0) > 0 &&
            (recordedSizes[PlayerSheetLayerRole.FULL_CONTENT]?.width ?: 0) > 0 &&
            miniBounds.isUsable() &&
            fullBounds.isUsable()

    /** 封面两侧矩形是否都可用（决定能否启用独立封面层）。用冻结矩形，飞行途中端点不再漂移。 */
    val artworkFlightReady: Boolean
        get() = overlayMiniArtworkBounds.isUsable() &&
            overlayFullArtworkBounds.isUsable() &&
            artworkAnchorReady &&
            playerSheetArtworkTargetOnscreen(overlayFullArtworkBounds, fullBounds)

    /**
     * 播放界面侧是否有可用的封面锚点。
     *
     * 无封面页面（[activeArtworkAnchor] 为 null，或该页压根没上报过矩形）在这里被挡住 ——
     * 这是"未来出现不带专辑图的页面时自动退化成跟手淡入淡出"的唯一开关，
     * 不需要在飞行层或两侧原生封面里再加任何分支。
     */
    val artworkAnchorReady: Boolean
        get() = activeArtworkAnchor != null && fullArtworkBounds.isUsable()

    /**
     * 飞行封面用的位图是否已经就绪。
     *
     * 判据是"位图对象存在"（外加地址对得上），与参考实现同口径 ——
     * 参考实现的位图是同步的，所以它完全不需要"等解码"这一步；
     * MGAide 把解码提前到换曲时完成（见 [playerSheetArtworkPreload]），
     * 于是这里退化成一次纯粹的对象检查，过渡第一帧就能画。
     */
    val artworkBitmapReady: Boolean
        get() = playerSheetArtworkBitmapReady(
            hasBitmap = artworkBitmapPayload != null,
            bitmapUrl = artworkBitmapUrl,
            coverUrl = artworkCoverUrl,
        )

    /**
     * 独立封面层是否正在接管封面绘制。接管期间两侧原生封面必须隐藏，否则会重影。
     *
     * 判据与合成器对齐（都用 [compositorDrawing]）：容器与封面必须是同一批帧里被接管的，
     * 否则会出现"封面已经飞走了、迷你播放器还杵在原地"的错拍。合成器没真正挂载时
     * 原生封面必须留在原地，避免收起落定错拍时只剩一张悬在胶囊外的飞行封面。
     */
    val artworkLayerActive: Boolean
        get() = playerSheetArtworkLayerActive(
            compositorActive = compositorDrawing,
            artworkBoundsReady = artworkFlightReady,
            artworkBitmapReady = artworkBitmapReady,
        )

    /**
     * 迷你侧原生封面是否可见。
     *
     * 判据就是飞行层的接管判据取反（与播放界面侧、与飞行层本身三者同一个值）。
     * 三条缺一不可，其中"位图在手"这条尤其要紧：它是整段过渡里唯一"能不能画出封面"的保证，
     * 少了它就会在胶囊位置空出一块封面大小的洞。
     */
    val nativeArtworkVisible: Boolean get() = !artworkLayerActive

    /**
     * 播放界面侧封面卡片（连同 28dp 投影与深色底）是否已被飞行层取代。
     *
     * 与迷你侧**同一个判据**（[artworkLayerActive]）—— 参考实现也是这样：两侧隐藏与飞行层
     * 绘制共用一条表达式，要隐一起隐、要画一起画。任何一处单独放宽都会造出空白段：
     * 早先这里只要求"矩形就绪"就隐卡片，位图却整段没到位 ⇒ 飞行层不画、卡片已隐、
     * 迷你封面又随卡片淡出 = 全程无图（2026-09-21 事故）。
     *
     * 位图始终不来时（预取失败）自然会退回"两侧原生封面兜住整段过渡"：
     * 图层的 `record{}` 在合成器接管期间**每帧重录**，"卡片藏没藏"是实时状态，
     * 所以卡片会留在录制里被容器一路揭开，而不是留下空白。
     */
    val fullArtworkReplaced: Boolean get() = artworkLayerActive

    // ── 触发 ────────────────────────────────────────────────────────────────

    fun open() {
        if (targetOpen) return
        // 一旦打开过就永久常驻（见 hasBeenShown）：后续每次展开都直接画现成图层，
        // 不再重组/重解码/重录 —— 这是与 Melox 对齐的关键一步。
        hasBeenShown = true
        // 淡入入口还没落定就被要求正常展开：先收回淡入旁路，避免整屏一直透明
        fadeTransition = false
        overlayAlpha = 1f
        // 旁路撤掉时下层页面必须立刻归位，否则会一直停在"被压下去"的缩小态
        pagePush = 0f
        // 起手先冻结封面端点：从这一刻到落定，飞行轨迹的起终点不再随布局漂移。
        freezeArtworkBounds()
        targetOpen = true
        // 程序化展开必须从静止起手：上一次拖拽留下的甩动速度若被带进来，
        // 弹簧会带着大初速度直接冲到终点 —— 观感就是"点了以后没有动画"。
        pendingVelocity = 0f
        settleAfterDrag = false
        animationRequest++
        // 预热使命完成（若发生过）：保持 prewarmed=true 到这里再撤，避免"松手帧先卸载
        // 再重挂"的抖动 —— targetOpen 已为 true，fullMounted 恒为 true，界面不掉线。
        prewarmed = false
    }

    fun close() {
        // 从「编辑样式」淡入进来的，退出也走淡出 —— 直接甩给形变收起会先缩回迷你条，不对
        if (fadeTransition) {
            closeFade()
            return
        }
        if (!targetOpen) return
        freezeArtworkBounds()
        targetOpen = false
        pendingVelocity = 0f
        settleAfterDrag = false
        animationRequest++
    }

    /**
     * 直接铺满打开：progress 瞬时到 1，整屏从透明淡入。
     *
     * 用于没有迷你播放器可在屏幕上长出来的入口（当前唯一调用方：播放样式详情页「编辑样式」）。
     * 不冻结封面端点 —— 旁路里合成器与飞行层全程不接管，没有飞行轨迹可算。
     */
    fun openFade() {
        if (targetOpen) return
        hasBeenShown = true
        frozenArtworkBounds = null
        fadeTransition = true
        targetOpen = true
        progress = 1f
        overlayAlpha = 0f
        pendingVelocity = 0f
        isDragging = false
        prewarmed = false
        animationRequest++
    }

    /** 淡出并卸载（[openFade] 的出口）。淡出跑完才把 progress 归零，播放界面不会提前消失。 */
    fun closeFade() {
        if (!fadeTransition) return
        if (!targetOpen && overlayAlpha <= 0.001f) return
        targetOpen = false
        pendingVelocity = 0f
        animationRequest++
    }

    fun toggle() {
        if (targetOpen) close() else open()
    }

    // ── 拖拽 ────────────────────────────────────────────────────────────────

    /** 最近一次拖拽的竖直增量（手指方向，向上为负）：速度为 0 时用它判方向。 */
    internal var lastDragAmountY: Float = 0f

    /**
     * 当前是否朝"收起"方向走 —— 决定迷你内容的绘制层级与淡变窗口
     *（见 [playerSheetMiniContentAlpha] 与 drawLayered）。
     *
     * 拖拽中看手指的**净位移**，其余看终点归属：拖拽期间 [targetOpen] 还是上一次落定的值，
     * 只看它会把"从播放界面往下拖"误判成展开，文字便迟迟不浮现 —— 那正是
     * 2026-11-04 用户报的"下拉关闭没有文字标题下降回来的动画"。
     */
    internal val contentFadesAsClosing: Boolean
        get() = if (isDragging) dragNetY > 0f else !targetOpen

    /**
     * 本次拖拽的**净位移**（手指方向，向下为正）。
     *
     * 用累计量而不是"最后一小段位移"判方向：手指在一两个像素上回摆很常见，
     * 逐帧取最后一小段会让方向来回翻面，文字便在两个淡变窗口之间闪；
     * 用净位移则天然抗抖动（回摆会被抵消），也不会被起步那一两个像素带偏。
     */
    private var dragNetY = 0f

    /** 手势取消：按拖拽起点原来的归属回弹（Melox cancelDrag 同款）。 */
    fun cancelDrag() {
        if (!isDragging) return
        isDragging = false
        lastDragAmountY = 0f
        animationRequest++
    }

    /**
     * 拖拽被外部打断时的落定：按**当前进度**就近吸附，而不是回弹到起点。
     *
     * 迷你播放器的上滑展开被别的手势抢走事件时（历史上元数据横滑会抢先 consume），
     * 回弹到 0 的观感就是「上滑到中途像断触一样缩回去」（2026-11-16 反馈）。
     * 就近吸附保持连续性：已拖过半程顺势展开，没过半程再回迷你条。
     * 判据用进度而不是"最后一段位移"——打断可能恰好落在手指停顿的那一帧（位移为 0），
     * 按位移判会把展开误判成收起。
     */
    fun settleAfterCancel(screenHeightPx: Float) {
        if (!isDragging) return
        val open = progress > 0.5f
        // 只借符号指定落定方向，量级取一屏（归一化后为 1 progress/s，弹簧起步不突兀）
        val v = if (screenHeightPx > 0f) (if (open) -screenHeightPx else screenHeightPx) else 0f
        endDrag(velocityPxPerSec = v, screenHeightPx = screenHeightPx)
    }

    fun beginDrag(fromMini: Boolean) {
        if (isDragging) return
        // 淡入淡出旁路里没有可拖拽的容器形变；此时按下的下拉不接管，交给页面自己
        if (fadeTransition) return
        freezeArtworkBounds()
        isDragging = true
        inputOwner = if (fromMini) PlayerInputOwner.MINI else PlayerInputOwner.FULL
        lastDragAmountY = 0f
        // 方向按净位移判（见 dragNetY）：从零开始累计
        dragNetY = 0f
        // 让正在跑的动画立刻停住（LaunchedEffect 看到 isDragging 直接返回）
        animationRequest++
    }

    /** 手指竖直位移（dx 为手指方向，向上为负）。 */
    fun dragBy(deltaPx: Float, screenHeightPx: Float) {
        if (screenHeightPx <= 0f) return
        // 没有 beginDrag 的位移一律不受理：拖拽状态若已在中途被清掉（宿主卸载走了
        // cancelDrag、事件被别的手势抢走），还继续写 progress 就会出现「手指能拖、
        // 松手 endDrag 却被忽略」的悬空态 —— 过渡冻在半途
        //（2026-11-17 用户反馈"中途撒手滞留半途，除非继续拖动"）。
        if (!isDragging) return
        // beginDrag 在淡入旁路里被忽略，这里必须同样忽略 —— 否则下拉会直接改 progress
        if (fadeTransition) return
        progress = (progress - deltaPx / screenHeightPx).coerceIn(0f, 1f)
        lastDragAmountY = deltaPx
        dragNetY += deltaPx
    }

    fun endDrag(velocityPxPerSec: Float, screenHeightPx: Float) {
        // 没有 beginDrag 的 endDrag（draggable 的 onDragStopped 可能不配对回调）
        // 必须整体忽略 —— 否则 targetOpen 会被松手方向改写、"手指没动却自己弹开"。
        if (!isDragging) return
        freezeArtworkBounds()
        val wasOpen = targetOpen
        isDragging = false
        val v = if (screenHeightPx > 0f) -velocityPxPerSec / screenHeightPx else 0f
        // ── 松手归属：照搬 Melox 的 playerSheetDragTarget ──
        //
        // 参考实现**完全不看拖了多远**，只看松手瞬间的速度方向：
        //   velocityY < 0（向上甩）→ 展开
        //   velocityY > 0（向下甩）→ 收起
        //   速度为 0 时看"最后一次拖拽方向"
        //   都没有 → 保持原状态
        //
        // 我们之前是"速度够大听速度、否则看是否过半"，于是"慢慢拖到 20% 松手"
        // 会弹回去、拖到 60% 又突然弹开 —— 用户觉得"逻辑很怪"就是这个。
        // 注意符号：velocityPxPerSec 是屏幕坐标（向下为正），归一化后的 v 向上为正。
        targetOpen = when {
            v > 0f -> true
            v < 0f -> false
            lastDragAmountY < 0f -> true
            lastDragAmountY > 0f -> false
            else -> wasOpen
        }
        // 在写入处就夹紧：归一化后的甩动速度偶尔会很大，一路存到动画再夹紧的话，
        // 中间任何一次读取都可能拿到一个会让弹簧瞬移的值。
        //
        // ⚠️ 收起方向单独夹到很低的 [MAX_CLOSE_SETTLE_VELOCITY]（2026-11-04 二次反馈：
        // "下拉关闭时依旧看不到标题下降回来，和系统返回的不一样"）。
        // 系统返回那条路 pendingVelocity 恒为 0，弹簧从静止起手，最后 20% 的行程要走
        // 150~200ms，迷你标题来得及在容器上沿一路降回迷你条；而下拉松手的甩动可以到
        // 3.5 progress/s，同样的弹簧被那一脚初始速度带走，最后 20% 只剩一两帧 ——
        // 同一套曲线、同一个绘制顺序，两条出口却是"看得见"和"看不见"。
        // 收起夹到 0.9：跟手的手感由手势本身提供（拖拽是 1:1 跟手的），松手只需要"落定"，
        // 0.9 的初速与 0 在观感上几乎一致，却能让文字回落的窗口稳定存在。
        pendingVelocity = if (v < 0f) {
            v.coerceIn(-MAX_CLOSE_SETTLE_VELOCITY, 0f)
        } else {
            v.coerceIn(0f, MAX_SETTLE_VELOCITY)
        }
        // 松手落定走 Melox 同款高速弹簧（见 runAnimation 的 settleAfterDrag 分支）。
        settleAfterDrag = true
        animationRequest++
    }

    /** 供 UI 线程之外的几何变化（旋转、多窗口改变尺寸）重新对位。 */
    fun requestReconcile() {
        // 窗口尺寸变了，之前冻结的端点全部作废（下一次过渡重新冻结）。
        frozenArtworkBounds = null
        animationRequest++
    }

    // ── 图层登记 ────────────────────────────────────────────────────────────

    /** 把 [layer] 登记为 [role] 的载体。由 [recordPlayerSheetLayer] 在布局阶段调用。 */
    internal fun registerLayer(role: PlayerSheetLayerRole, layer: GraphicsLayer) {
        when (role) {
            PlayerSheetLayerRole.MINI_CARD ->
                if (miniLayer !== layer) miniLayer = layer

            PlayerSheetLayerRole.MINI_CONTENT ->
                if (miniContentLayer !== layer) {
                    miniContentLayer = layer
                    // 换到新图层 = 里面还没有任何内容。老尺寸留着会骗过 miniLayersReady，
                    // 让合成器接管一张空图层（收起时迷你卡只剩壳 + 飞行封面）。
                    recordedSizes.remove(PlayerSheetLayerRole.MINI_CONTENT)
                }

            PlayerSheetLayerRole.FULL_BACKGROUND ->
                if (fullBackgroundLayer !== layer) {
                    fullBackgroundLayer = layer
                    recordedSizes.remove(PlayerSheetLayerRole.FULL_BACKGROUND)
                }

            PlayerSheetLayerRole.FULL_CONTENT ->
                if (fullContentLayer !== layer) {
                    fullContentLayer = layer
                    recordedSizes.remove(PlayerSheetLayerRole.FULL_CONTENT)
                }
        }
    }

    /**
     * 迷你侧封面上报矩形。
     *
     * 顺带刷新冻结端点里的源端 —— 参考实现同样处理：冻结不是"锁死不动"，
     * 而是"保留一个成对的端点，某一侧没上报时不会被对方清零"。
     */
    internal fun updateMiniArtworkBounds(bounds: Rect) {
        if (miniArtworkBounds != bounds) miniArtworkBounds = bounds
        adoptArtworkEndpoint(isTarget = false, bounds = bounds)
    }

    /**
     * 播放界面侧某个锚点上报封面矩形（同时刷新冻结端点的目标端）。
     *
     * ⚠️ [bounds] 与 [cornerRadius] 都是**屏幕空间**的值（窗口坐标、祖先 graphicsLayer
     * 变换折算后的视觉圆角）—— 飞行层画在窗口坐标系里，落点与最终一帧的圆角按它们取。
     * 上报方要么直接量"真正绘制内容的节点"（PlayerArtwork 的内容 Box），
     * 要么自己做视觉缩放折算（reportFullPlayerArtworkGeometry 的歌词页小图）。
     *
     * 写入按 [anchor] 分槽：封面页的大卡片与歌词页的小专辑图各自上报，互不覆盖。
     * 只有"当前可见锚点"的上报才去刷新冻结端点 —— 否则歌词页小图的上报会在过渡途中
     * 把封面页锁定的目标改掉，飞机会半路改道。
     */
    internal fun updateFullArtworkBounds(
        anchor: PlayerSheetArtworkAnchor,
        bounds: Rect,
        cornerRadius: Float,
    ) {
        // ⚠️ 过渡期宿主被移出屏幕（见 [hostDisplaced]），此时上报的坐标是屏幕外的假值。
        // 飞行终点在 open()/close() 那一刻已经冻结（frozenArtworkBounds），
        // 这里若照单全收会把终点改到屏幕外 —— 封面直接飞丢。
        //
        // 判据**不能**直接用 hostDisplaced：收起静止态也算"宿主在外"，可那个状态下
        // 上报的是真实布局（播放界面常驻、仍按原尺寸布局），是后续冻结要用的基准。
        // 只认真·过渡期（inputGated）；展开起手前的窗口 [awaitingAnimationStart]
        // 宿主已留在原位，同样要收。
        if (inputGated && !awaitingAnimationStart) return
        val previous = artworkAnchors[anchor]
        if (previous?.bounds != bounds || previous.cornerRadius != cornerRadius) {
            artworkAnchors[anchor] = ArtworkAnchor(bounds, cornerRadius)
        }
        if (anchor == activeArtworkAnchor) {
            adoptArtworkEndpoint(isTarget = true, bounds = bounds)
        }
    }

    /**
     * 作废某个锚点的上报值。
     *
     * 用于"这个锚点所在的那一块已经不渲染了"：例如横屏布局里歌词页顶部那张小专辑图根本不存在，
     * 若不清掉，旋转之后飞行层还会拿一张早已不在屏幕上的小图当终点。
     */
    fun clearArtworkAnchor(anchor: PlayerSheetArtworkAnchor) {
        artworkAnchors.remove(anchor)
    }

    /**
     * 记录 [role] 这一路刚刚录下的尺寸。
     *
     * 只在真的变化时写入：这里被每帧的绘制阶段调用，值不变却反复写会白白触发重绘。
     */
    internal fun markRecorded(role: PlayerSheetLayerRole, size: IntSize) {
        if (recordedSizes[role] != size) recordedSizes[role] = size
        // 每路图层第一次录到内容时留一条日志。过渡出问题时，这一行能直接回答
        // "是哪一路没录上" —— 三次盲改之后补上的诊断口，logcat 里搜 MGAidePlayerSheet。
        // 用 println 而不是 android.util.Log：这个函数在纯 JVM 单测里也会被调用，
        // Log 未被 mock 会直接抛异常。
        if (size.width > 0 && loggedRecording.add(role) && com.sennagiapp.mgaide.BuildConfig.DEBUG) {
            println("MGAidePlayerSheet layer recorded: $role size=$size")
        }
    }

    private val loggedRecording = mutableSetOf<PlayerSheetLayerRole>()

    /**
     * 展开起手前，最多等 [FRAME_READY_WAIT_MS] 让播放界面的整屏图层录下第一帧。
     *
     * 为什么值得等：这两路图层是**懒挂载**的产物（播放界面收起时不在组合树里，见 [fullMounted]），
     * 展开那一刻才组合 + 布局 + 首录。离屏纹理分配落在动画帧上就是可见的一顿 ——
     * 实测 `dumpsys gfxinfo` 尾部尖峰 32/42/53/81-85ms 若干次。
     * 等待期间容器仍贴在迷你条位置，画面与静止态完全一致，用户完全看不出停顿；
     * 而动画一旦跑起来就再没有这一帧了。
     *
     * 为什么不会重演"每次白等 600ms"：那次失败是因为判据用了 `GraphicsLayer.size`
     *（不可观察的普通属性），`snapshotFlow` 收不到任何变化，只能等超时。这里的
     * [recordedSizes] 是 `mutableStateMapOf`，录制完成即写入，条件成立是一个真事件。
     *
     * 超时上限只有 [FRAME_READY_WAIT_MS]（约两帧）：等不到就放弃、照旧自愈 ——
     * 合成器按绘制期读到的就绪状态决定接管时机（[compositorActive]），没接管期间
     * 迷你播放器继续原地绘制。最坏情况只是没变快，不会变慢、也不会出现空白帧。
     */
    private suspend fun awaitFullLayersBriefly() {
        if (layeredReady) return
        withTimeoutOrNull(FRAME_READY_WAIT_MS) {
            snapshotFlow { layeredReady }.first { it }
        }
    }

    internal suspend fun runAnimation() {
        if (isDragging) return
        if (fadeTransition) {
            runFadeAnimation()
            return
        }
        val target = if (targetOpen) 1f else 0f
        val v = pendingVelocity.coerceIn(-MAX_SETTLE_VELOCITY, MAX_SETTLE_VELOCITY)
        pendingVelocity = 0f
        if (abs(progress - target) < STILL_LOW) {
            progress = target
            return
        }
        // ── 等首帧图层就绪（2026-12-08「展开一顿一顿 / 背景层像同时在加载」）──
        //
        // 历史教训不能被推翻，但结论要更新：当年"每次展开先白等 600ms"的真正原因是
        // 判据用了 `GraphicsLayer.size` —— 普通属性、不可观察，snapshotFlow 永远收不到变化，
        // 于是只能等超时。现在 [recordedSizes] 是 mutableStateMapOf（可观察快照状态），
        // 录制完成即在绘制阶段写入，条件成立是**真·事件**，不再依赖轮询或超时。
        //
        // 为什么必须等这一下：播放界面是懒挂载的（[fullMounted]），收起时整页不在组合树里，
        // 展开这一帧才组合 → 布局 → 首次录制两路整屏图层。离屏纹理分配（尤其背景那层带
        // 50dp 高斯 + 流光着色器）就是"一顿"的实体来源，实测尾部尖峰 32~89ms。
        // 把这段开销挪到动画**起手之前**（此时容器还贴在迷你条位置、画面与静止态完全一致，
        // 用户看不出任何停顿），动画本身就没有这一帧了。
        //
        // 上限 [FRAME_READY_WAIT_MS]：绝不重犯 600ms 的错。等不到就照旧自愈 ——
        // 合成器按绘制期读到的就绪状态决定何时接管（见 compositorActive），
        // 没接管期间迷你播放器继续原地绘制，行为与改动前完全一致（最坏只是没变快）。
        if (targetOpen) awaitFullLayersBriefly()
        // 收敛阈值按容器高度换算成"半像素"：动画必须真正落到 0f / 1f，
        // 否则 fullMounted 会一直为 true（播放界面永远卸载不掉）。
        val visibilityThreshold = (0.5f / fullBounds.height.coerceAtLeast(1f))
            .coerceIn(0.0002f, 0.002f)
        // ── 阻尼（2026-12-08 用户口径：「必须强调阻尼」）──
        //
        // 上一版按"非线性"去做 `tween + 贝塞尔`、并给时长 +0.5s —— 两处都错：
        // **不是曲线形状问题，是阻尼问题**。贝塞尔能画出"先快后慢"的形状，但那是
        // 一条固定的时间函数：没有惯性、不吃初速、松手速度被丢掉。用户说的"阻尼感"
        // 是"甩出去之后它自己慢慢被吃掉"，只有弹簧做得到。
        //
        // 参数取 `dampingRatio = [SHEET_DAMPING_RATIO]`（> 1 = **过阻尼**）：
        // 临界阻尼（=1）时速度包络是单指数，收尾干脆但"啪"地贴上；
        // 过阻尼后包络变成两个指数项叠加，起步更猛、尾巴更长更软。
        // 刚度同步从 360 提到 [CLOSE_STIFFNESS]，否则"加阻尼"会连起步一起变慢 ——
        // 那只是整体慢，不是先快后慢。
        try {
            animate(
                initialValue = progress,
                targetValue = target,
                initialVelocity = v,
                animationSpec = if (settleAfterDrag) {
                    // ── 拖拽松手（2026-12-08 用户：「我受到上滑下滑还是原来那套」）──
                    //
                    // ⚠️ **上一版把这条路径漏掉了**：只改了程序化分支，这里仍是 Melox
                    // 原版的 `dampingRatio = 1f, stiffness = 987f` —— 临界阻尼、快收尾。
                    // 而用户上滑展开/下滑收起走的正是这一条，所以"阻尼感"一点都没感受到。
                    // **这才是他真正摸到的路径。**
                    //
                    // 现在两条分支共用同一组阻尼与同一组刚度，只有"初速谁来给"不同：
                    // 程序化开关初速为 0（静止起步），拖拽松手初速来自 [pendingVelocity]。
                    //
                    // ⚠️ 刚度必须**按方向**取，不能用一个固定值。以前这里用单值
                    // `SHEET_DRAG_STIFFNESS`（等于收起刚度），展开降档后若仍取它，
                    // 用户上滑展开（最常摸的路径）还是会撞上收起那个偏硬的刚度
                    // —— 又是"改了等于没改"的老坑。
                    spring(
                        // ζ 按方向取：展开要更绵（见 [OPEN_DAMPING_RATIO]），
                        // 收起保持 1.35 —— 用户只嫌展开快，收起快了才跟手。
                        dampingRatio = if (targetOpen) OPEN_DAMPING_RATIO else SHEET_DAMPING_RATIO,
                        stiffness = if (targetOpen) OPEN_STIFFNESS else CLOSE_STIFFNESS,
                        visibilityThreshold = visibilityThreshold,
                    )
                } else {
                    // ── 程序化开关：点击 / 系统返回 ──
                    //
                    // 2026-12-08 用户纠正：「我觉得你对非线性的理解有误，我应该说添加阻尼感」。
                    // 上一版换成 `tween + cubic-bezier` 是**错的方向**，两条理由：
                    //
                    // ① 贝塞尔给的是「时间→位置」的固定减速，**不含惯性与动量**。用户松手
                    //    那一刻的速度被彻底丢弃，读起来是"重新照曲线播一遍"，而不是
                    //    "手甩出去、它自己慢慢停下来"。
                    // ② 它把两条路径割裂了：程序化走了新曲线，拖拽还留在旧弹簧上。
                    //    用户最常摸的是拖拽，于是"改了等于没改"。
                    //
                    // 弹簧才是"阻尼"的正解：`dampingRatio > 1` 是**过阻尼**，速度包络
                    // 由单个指数变成两个指数项叠加 —— 起步更快、尾巴更长更软。
                    // 观感是先快后慢，而这个"慢"是物理惯性，不是画出来的曲线。
                    spring(
                        // ζ 按方向取：展开要更绵（见 [OPEN_DAMPING_RATIO]），
                        // 收起保持 1.35 —— 用户只嫌展开快，收起快了才跟手。
                        dampingRatio = if (targetOpen) OPEN_DAMPING_RATIO else SHEET_DAMPING_RATIO,
                        stiffness = if (targetOpen) OPEN_STIFFNESS else CLOSE_STIFFNESS,
                        visibilityThreshold = visibilityThreshold,
                    )
                },
            ) { value, _ -> progress = value }
        } finally {
            // 防"mini 播放器概率消失"加固：本协程会被下一次请求取消（拖拽起手/reconcile/
            // 再次开关），取消后 animate 之后的落定行不再执行，progress 会悬停在 STILL_LOW
            // 之上的微小值 —— isStill 恒为 false，合成器一直接管、迷你原生绘制一直被抑制，
            // 表现就是"下滑关闭后 mini 播放器不见了"，直到下次开关才自愈。
            // 所以取消时也要落定：拖拽中 progress 归手势管、不许碰；目标已变（用户再次开关）
            // 也不碰（新的一轮动画自会接管）；只有"目标未变的取消"（reconcile/重试）才强制落定。
            if (!isDragging) {
                if ((if (targetOpen) 1f else 0f) == target) progress = target
                frozenArtworkBounds = null
            }
            settleAfterDrag = false
        }
    }

    /**
     * 淡入/淡出旁路的动画：progress 恒为 1（铺满），只驱动 [overlayAlpha]。
     *
     * 淡出跑完才把 progress 归零 —— [fullMounted] 在此期间一直为 true，
     * 播放界面不会在淡出半途被卸载；归零同时清掉编辑态标记，下次正常打开不受影响。
     */
    private suspend fun runFadeAnimation() {
        if (targetOpen) {
            progress = 1f
            try {
                // 两条线同时起步，但**压入比淡入短**（170 < 260）：页面必须先把"被压下去"
                // 演出来，才有资格被盖住。若两者等长，缩小与不透明度会严格同比例推进 ——
                // 观众能看清页面的每一帧都同时是"半透明盖住"的，实际看到的最大缩幅只剩几个百分点。
                coroutineScope {
                    launch {
                        animate(
                            initialValue = overlayAlpha,
                            targetValue = 1f,
                            animationSpec = tween(FADE_IN_MILLIS, easing = FastOutSlowInEasing),
                        ) { value, _ -> overlayAlpha = value }
                    }
                    launch {
                        animate(
                            initialValue = pagePush,
                            targetValue = 1f,
                            // 与长按编辑里预览卡的收缩同长同缓动（320ms / EditEasing）
                            animationSpec = tween(
                                STYLE_PREVIEW_PUSH_IN_MILLIS,
                                easing = com.sennagiapp.mgaide.ui.home.EditEasing,
                            ),
                        ) { value, _ -> pagePush = value }
                    }
                }
            } finally {
                if (targetOpen && !isDragging) {
                    overlayAlpha = 1f
                    pagePush = 1f
                }
            }
        } else {
            try {
                coroutineScope {
                    launch {
                        animate(
                            initialValue = overlayAlpha,
                            targetValue = 0f,
                            animationSpec = tween(FADE_OUT_MILLIS, easing = FastOutSlowInEasing),
                        ) { value, _ -> overlayAlpha = value }
                    }
                    // 回升浮起（2026-11-04 用户口径："从播放界面退出的时候也要有与之对应的
                    // 回升浮起动画"）：缓动与下沉同一条 [EditEasing]，时长刻意比淡出（300ms）长 ——
                    // 播放界面淡完那一刻页面还没完全回到铺满，剩下的浮起留在画面上自己收尾。
                    // 若和淡出等长，回升会严格藏在不透明度的倒退里，等于没演。
                    // 弹簧做不到这件事：无论调软到什么程度，它的包络都是指数衰减，
                    // 300ms 时早已回到 99% 以上；tween 才能把"尾巴"真正留给观众。
                    launch {
                        animate(
                            initialValue = pagePush,
                            targetValue = 0f,
                            animationSpec = tween(
                                STYLE_PREVIEW_PUSH_OUT_MILLIS,
                                easing = com.sennagiapp.mgaide.ui.home.EditEasing,
                            ),
                        ) { value, _ -> pagePush = value }
                    }
                }
            } finally {
                // 只有"目标未变的结束"才收尾：被新一轮打开取消时不能把整屏收掉
                if (!targetOpen && !isDragging && progress >= STILL_HIGH) {
                    overlayAlpha = 0f
                    pagePush = 0f
                    progress = 0f
                    fadeTransition = false
                    // 编辑态标记挂在常驻的过渡状态上，这里必须显式复位 ——
                    // 播放界面卸载后它不会再有 LaunchedEffect 去同步
                    editModeActive = false
                }
            }
        }
    }

    companion object {
        const val STILL_LOW = 0.0015f
        const val STILL_HIGH = 0.9985f

        /**
         * 展开方向放行输入闸门的进度（见 [inputGated]）。
         *
         * 比 [STILL_HIGH] 早约一两帧，让宿主从屏幕外回到原位的几何回调分散在过渡尾巴里，
         * 不与"合成器退场 + 真实页面接管"挤在同一帧。取 0.995 时剩余动画不足一帧，
         * 用户看不出差别。
         */
        const val INPUT_GATE_RELEASE = 0.995f

        /** 「编辑样式」整屏淡入时长（ms）：点下即走，不做等待。 */
        const val FADE_IN_MILLIS = 260

        /** 整屏淡出时长（ms）：与编辑态快速放大（260ms）同拍，两者一起收尾。 */
        const val FADE_OUT_MILLIS = 300

        /** 超过这个速度（progress/秒）就直接按甩动方向定归属。 */
        const val FLING_THRESHOLD = 0.32f

        /**
         * 注入弹簧的甩动速度上限（progress/秒）。
         *
         * 拖拽速度按整屏高度归一化后偶尔会得到很大的值，直接喂给弹簧会一步冲到终点；
         * 夹住之后"甩一下顺势接上"的手感保留，但不会退化成瞬移。
         */
        const val MAX_SETTLE_VELOCITY = 3.5f

        /**
         * 展开起手前等待整屏图层首录的上限（毫秒）。
         *
         * 32 → 96（2026-12-09 用户「mini 播放器展开到播放界面的动画还是能看到帧率不够稳定」）。
         *
         * 32ms ≈ 60Hz 下两帧，而首录实测要 32~89ms（组合 → 布局 → 绘制 + 离屏纹理分配，
         * 背景那层还带 50dp 高斯 + 流光着色器）。**32ms 的上限意味着大多数时候根本等不到**，
         * 那帧 80ms 的尖峰照旧落在动画里 —— 这就是"帧率不够稳定"的主因。
         *
         * 96ms ≈ 六帧，覆盖实测的尾部尖峰区间。这段等待发生在动画**起手之前**，
         * 此时容器还贴在迷你条位置、画面与静止态逐像素一致，用户看不出任何停顿；
         * 换来的是动画本身一颗掉帧都没有。
         *
         * 仍然有上限：绝不会重演当年那次 600ms 白等。超时即放弃并走原有自愈路径
         *（[compositorActive]），不阻塞、不留空白帧 —— 最坏只是没变快。
         */
        const val FRAME_READY_WAIT_MS = 96L

        /**
         * **收起方向**注入弹簧的速度上限（progress/秒）。
         *
         * 与 [MAX_SETTLE_VELOCITY] 差一个量级是刻意的：收起时"跟手"已经由手势本身给足
         *（拖拽 1:1 跟手），松手只剩落定；而落定的末段正是迷你内容回落的可见窗口 ——
         * 初速一大，弹簧在最后 20% 只停留一两帧，标题就"落定后突然贴上"。
         * 详见 [endDrag] 里的说明。
         */
        const val MAX_CLOSE_SETTLE_VELOCITY = 0.9f

        /**
         * **阻尼比**：整个播放界面开关过渡的唯一形状参数（2026-12-08 用户「必须强调阻尼」）。
         *
         * > 1 即**过阻尼**。临界阻尼（1.0）速度包络是单指数 `e^(−ωt)`，收尾利落但末端
         * "啪"地贴住；过阻尼后是两个衰减率不同的指数项叠加 —— 快的一项管起步、
         * 慢的一项管尾巴，于是**起步更急、收尾更绵**。这才是"先快后慢"的物理来源，
         * 而不是画一条时间→位置的缓动曲线（曲线没有惯性，松手速度会被丢弃）。
         *
         * 取 1.35 的依据（数值模拟，0→1，480Hz 步长）：
         *
         * | 参数 | 到 50% | 到 90% |
         * | --- | --- | --- |
         * | k360 ζ=1.00（改前） | 88ms | 206ms |
         * | **k945 ζ=1.35（现在）** | 67ms | 188ms |
         *
         * ζ 决定**形状**（先快后慢的陡缓），刚度决定**整体节奏**（快慢）。
         * 两者分开调：要更绵/更急改 ζ，要整体慢一点/快一点只改刚度。
         * 这一档前段仍比改前快 24%、收尾更长 —— 方向正确、幅度不夸张。
         *
         * ⚠️ 刚度必须与 ζ 配套。只把 ζ 抬到 1.35、刚度仍留在 360，
         * 会得到 700ms/90%@246ms —— 纯变慢，形状也没了。
         */
        const val SHEET_DAMPING_RATIO = 1.35f

        /**
         * **展开方向**的阻尼比，比收起更绵。
         *
         * 2026-12-09 用户「mini 播放器展开到播放界面的速度再次减缓一点点」。
         *
         * 为什么不动刚度而是动 ζ：刚度 700 是实测安全带的下限（低于它展开超过 760ms，
         * 读起来从"慢"变成"卡"），再压只会得到迟滞感而不是从容感。
         * ζ 抬高改的是**形状** —— 速度包络的两个指数项更分散，起步的冲劲被摊平，
         * 尾巴更长更软。实测 k=700：ζ 1.35 → 549ms，ζ 1.5 → 631ms（+82ms，+15%）。
         * 这个幅度正对用户说的"一点点"：能明显感到从容，又不至于让人等。
         *
         * ⚠️ 只用于展开。收起保持 [SHEET_DAMPING_RATIO]（1.35）——
         * 用户从没嫌收起快，收起是"退到你手指那一条"，慢了反而不跟手。
         */
        const val OPEN_DAMPING_RATIO = 1.5f

        /**
         * 程序化展开刚度（与 [SHEET_DAMPING_RATIO] 配套）。
         *
         * 945 → 780 → 720 → 700（2026-12-08/09 用户三轮「展开还是太快了」「可以再略微慢一点点」
         * 「mini 播放器展开到播放界面的速度再次减缓一点点」）。
         * ζ 始终 1.35（形状不动，只松节奏）。
         * 780 那次：程序化展开 717 → 746ms（+4%），到 90% 206 → 215ms。
         *
         * ⚠️ 700 是**下限**，也是单测 `整体节奏保持在可接受区间内` 的护栏值。
         * 再往下（试过 660）展开超过 760ms，读起来不再是"慢"而是"卡"——
         * 用户要的是减速，不是迟滞感。要更慢应该改 ζ（让曲线更绵），
         * 而不是继续压刚度。
         *
         * 注意展开现在**比收起软**（700 vs 900），这是故意的：8.6.689 之前两者相近
         * 时用户只嫌展开快、不嫌收起快。展开是"从无到有铺满整屏"，视觉重量更大，
         * 需要更多时间被读懂；收起是"退到你手指那一条"，快一点才跟手。
         */
        const val OPEN_STIFFNESS = 700f

        /**
         * 程序化收起刚度。取法见 [OPEN_STIFFNESS]。
         *
         * 保持 900 不动（8.6.689 的值）。再降会把迷你内容回落窗口压到 4 帧以下。
         */
        const val CLOSE_STIFFNESS = 900f
    }
}

enum class PlayerInputOwner { MINI, FULL }

/**
 * 播放界面里可以充当"封面飞行终点"的锚点。
 *
 * 一个界面里可以有多个锚点（封面页的大封面卡片、歌词页顶部的小专辑图），
 * 由 [PlayerSheetTransitionState.activeArtworkAnchor] 选出当前可见的那一个。
 * 未来新增页面时：该页有封面就加一档并让它在自己的节点上报，没有封面就置 null（走降级）。
 */
enum class PlayerSheetArtworkAnchor {
    /** 封面页的大封面卡片。 */
    COVER_PAGE,

    /** 歌词页顶部的小专辑图。 */
    LYRICS_PAGE,

    /**
     * 评论页（负一屏）顶部的小专辑图。
     *
     * 2026-12-12 用户「评论页的下拉和展开，那个专辑图没做连贯动效，参考歌词页做一下」：
     * 评论页顶部渲染的是与歌词页**同一块** [LyricsTopControlHeader]，但当时没上报锚点，
     * 于是停在评论页下拉关闭时，飞行终点还是封面页那张**已经滑走**的大卡片 ——
     * 封面从屏幕外飞出来，整段不连贯。
     *
     * 单独一档而不是复用 [LYRICS_PAGE]：pager 开着 beyondViewportPageCount 时
     * 相邻页会同时组合、两处小图都在上报，共用一个槽位会互相覆盖。
     */
    COMMENTS_PAGE,
}

/**
 * 单个锚点上报的几何：矩形 + 该处真实圆角。
 *
 * 两处封面各写各的槽位（封面页大卡片 / 歌词页顶部的小专辑图），由
 * [PlayerSheetTransitionState.activeArtworkAnchor] 选出当前可见的那一个。
 * 圆角必须由锚点自己声明（封面页 16|20dp、歌词页小图 12dp）：硬编码一个值
 * 会让飞行终点比真封面圆一点或方一点，交接那一帧看得出来。
 */
internal data class ArtworkAnchor(
    val bounds: Rect,
    val cornerRadius: Float,
)

fun Rect.isUsable(): Boolean = width > 0f && height > 0f

// ── 过渡曲线（与参考实现逐条对齐）────────────────────────────────────────────

/** 播放界面背景铺满的终点：到这之前容器底色由它完全接管。 */
internal const val PLAYER_SHELL_HANDOFF_END = 0.2f

/** 迷你播放器内容淡出终点（展开方向）。 */
internal const val PLAYER_MINI_CONTENT_FADE_END = 0.3f

/**
 * 收起方向迷你内容**开始浮现**的进度点（高于它 alpha 恒为 0）。
 *
 * 取值只由一件事决定：那一刻容器上沿降到屏幕哪儿 —— 因为迷你内容永远贴着容器上沿画。
 * p = 0.6 ⇒ 容器上沿在 40% 屏高处（手机上约 1070px）。所以：
 *
 * - 拖拽期要拖过四成屏高它才会出现，绝不会出现"才刚下拉，顶部就冒出一行标题"
 *  （2026-11-05 用户反馈，配图就是刚下拉一点点、屏幕顶端已经有一行字）；
 * - 松手后弹簧从 p≈0.9 起跳，到 0.6 只要 ~70ms —— 那 70ms 里观众先看清"卡片在缩小"，
 *   然后标题才在卡片上沿浮现，接着跟着卡片往下走。
 *
 * ⚠️ 为什么不能更早：拖拽期是**用户控制的时长**（手指停在哪儿，画面就停在哪儿），
 * 阈值一旦落在 0.9 附近，随便拖 200px 就会被看到"顶端一行字"。而松手后的弹簧是**固定
 * 450ms**，所以真正的"可见段"本来就只能放在 p 较小的后半程。
 *
 * 与 [PLAYER_MINI_CONTENT_FADE_END]（展开方向 0.3 起步）刻意不对称。
 */
internal const val PLAYER_MINI_CONTENT_RETURN_START = 0.6f

/**
 * 收起方向迷你内容**拉满亮度**的进度点（低于它恒为 1f）。
 *
 * 弹簧的包络是指数衰减，p 的大头总在头一两百毫秒里跑完，所以"满亮"必须压到弹簧
 * **慢速的尾巴**上：p < 它之后到落定，标题贴着容器上沿一路降回迷你条，这一段才是
 * 用户要的"回落"。
 *
 * 0.25 是 2026-11-05 真机验收通过的取值。实测（stiffness 360 / 120fps）：
 * [PLAYER_MINI_CONTENT_RETURN_START]（0.6）→ 0.25 约 4-6 帧（够看清是从哪冒出来的），
 * 满亮段 30 帧 / 320ms、位移 800px（够看清落到底）。
 *
 * 两端都是被真机打回过的：更早（例如"一拖就亮"）＝ 拖拽期就在屏幕顶端出现，
 * 更晚（0.35 起满亮）＝ 满亮被挤到落定前一瞬，等于没有。只动一个不改另一个必失衡。
 */
internal const val PLAYER_MINI_CONTENT_RETURN_FULL = 0.25f

/**
 * 播放界面内容进场区间。起点落在背景铺满区间内，让"底"先于"内容"到位。
 *
 * 2026-11-05 用户口径："入场要提快一点点"——收尾从 0.6 提前到 0.5。
 * 只收尾不动起点：起点再往前提就会抢在背景铺满（0.2）之前露内容，
 * 那一段容器里还是个半透明底，露出来就是"白色/花色闪一下"。
 */
internal const val PLAYER_CONTENT_APPEAR_START = 0.1f
internal const val PLAYER_CONTENT_APPEAR_END = 0.5f

/**
 * 迷你播放器内容退场：比容器长大稍慢，形成"壳还在长、内容先走"的层次。
 *
 * ⚠️ 缓动**刻意不用参考实现的 easeOutCubic**：那条曲线前段掉得太快
 *（progress=0.1 只剩三成、0.15 剩一成），而 MGAide 里这一段文字真正可见的窗口，
 * 就是"播放界面背景铺满之前的那 0.2"（背景层画在迷你内容之上）——
 * 于是它还没来得及被看出"跟着上滑"，就已经淡完了，观感正是"歌名歌手秒没"。
 * 改为线性后，可见段内保有三分之二 → 三分之一的亮度：先跟着容器上移、越走越淡，
 * 最后在背景盖上来时正好走完（0.2~0.3 那段与背景铺满重叠，是刻意的交接区）。
 */
internal fun playerSheetMiniContentAlpha(progress: Float, closing: Boolean = false): Float {
    val p = progress.coerceIn(0f, 1f)
    // 展开和收起是两条**方向相反**的曲线（2026-11-04/05 连续四次的反馈）：
    //  - 展开：文字必须**先走**（0.3 内线性淡完），给背景铺满让路，否则就是"歌名歌手秒没"；
    //  - 收起：窗口放在 p 的后半程 [0.6, 0.25]，两头都是平段。
    //
    // 这条曲线被调过四遍，前几遍错的都不是形状而是**位置**：
    // ① 0.3 → 0 线性：亮度压在最后几帧（弹簧的 p 大头是 450ms 里跑掉的）⇒ "看不到"；
    // ② 0.3 → 0.85：一样，只是把窗口拉宽 ⇒ 还是"看不到"；
    // ③ 1 → 0.92：改成"一拖就亮" ⇒ 变成"才刚下拉，顶部就出现了"（拖拽期可见）。
    // ④ 现在：p > [PLAYER_MINI_CONTENT_RETURN_START] 恒 0（拖拽期绝不出现在顶端），
    //    [START, FULL] 之间线性浮现，p < FULL 恒 1（满亮跑完弹簧的慢速尾巴）。
    if (closing) {
        val start = PLAYER_MINI_CONTENT_RETURN_START
        val full = PLAYER_MINI_CONTENT_RETURN_FULL
        val span = (start - full).coerceAtLeast(0.001f)
        return ((start - p) / span).coerceIn(0f, 1f)
    }
    return 1f - (p / PLAYER_MINI_CONTENT_FADE_END).coerceIn(0f, 1f)
}

/**
 * 迷你内容纵向跟随容器上边界的比例（1 = 与容器上沿同速，0 = 原地不动、只靠 alpha 退场）。
 *
 * 取 1 就是参考实现的行为：内容贴着容器上沿内侧被带着走 —— 容器上沿一路冲向屏顶，
 * 文字跟着走完同样的位移，配合 alpha 退场读作"跟着上滑然后淡出"。
 *
 * 参考实现里这个系数是**隐含的 1**：它的纵向偏移写作 `contentBounds.top - sourceBounds.top`
 *（在容器坐标系里是个常量），换算成绝对坐标后正好等于"跟随容器上边界 1:1"。
 * 这里显式取 1 与它等价；调小则是"内容被容器甩在后面"，观感更飘一些。
 */
internal const val PLAYER_MINI_CONTENT_FOLLOW = 1f

/**
 * 迷你内容层在**合成器坐标系**里该画到哪儿。
 *
 * ⚠️ 基准是内容自身的绝对位置 [contentBounds]，**不是**"内容相对卡片的偏移"。
 * 图层是用 `drawLayer(layer)` 直接画在合成器画布上的（原点=屏幕左上角），而图层自身的
 * 原点就是内容节点的左上角 —— 少加这个绝对基准，整层内容会被画到屏幕左上角，
 * 再被"贴在屏幕底部"的容器裁掉：歌名、艺术家、按钮、封面一起消失。
 * 这正是「上滑时内容秒没」的真身：内容从来就没被画出来过，动 alpha 曲线当然看不到变化。
 *
 * 参考实现同口径：它的偏移式写在**容器坐标系**里（画布挂在带 `.offset(bounds.topLeft)`
 * 的容器节点上），换算成绝对坐标同样是 [contentBounds]。坐标系不同，公式形状不能照抄。
 *
 * 纵向跟随容器上边界：容器从底部胶囊长到整屏，上边界一路往上走，内容跟着上移，
 * 于是"上滑展开"在文字上也能看见。系数见 [PLAYER_MINI_CONTENT_FOLLOW]，
 * 取 1 即与参考实现等价（内容贴着容器上沿内侧、被带着走）。
 *
 * 横向刻意**不跟随** —— 与参考实现一样恒定（它的横向式在容器坐标系里退化成常数），
 * 免得文字在容器长大的过程中左右漂移。
 *
 * progress = 0 时 container == sourceBounds，结果正好是 [contentBounds] 本身，
 * 与过渡开始前一帧的静止画面完全一致（不会有起手跳变）。
 * 内容矩形尚未上报时退回容器起点：宁可差一个内边距，也绝不画到屏幕角落。
 */
internal fun sharedMiniPlayerContentOffset(
    sourceBounds: Rect,
    container: Rect,
    contentBounds: Rect,
    follow: Float = PLAYER_MINI_CONTENT_FOLLOW,
): Offset = Offset(
    x = if (contentBounds.isUsable()) contentBounds.left else sourceBounds.left,
    y = (if (contentBounds.isUsable()) contentBounds.top else sourceBounds.top) +
        (container.top - sourceBounds.top) * follow,
)

/** 播放界面背景进场：前 0.2 内铺满，负责在迷你内容淡出之前接管容器底色。 */
internal fun playerSheetBackgroundAlpha(progress: Float): Float =
    easeInCubic((progress.coerceIn(0f, 1f) / PLAYER_SHELL_HANDOFF_END).coerceIn(0f, 1f))

/**
 * 播放界面内容进场：起步晚、收尾早，先把背景铺满再露出内容。
 *
 * 2026-11-05 用户口径："淡入的过程要自然，现在有时候要么没过渡动画要么就是很生硬"。
 * 生硬来自缓动形状本身：easeInCubic 在窗口末段斜率最大（0.5 → 1.0 只在最后 10% 的进度里跳完），
 * 于是内容结束得像一次"啪"地落定。这里换 smoothstep（两端斜率为 0）：
 * 同一区间内起步更早、中段推进更匀、收尾贴住 1 —— 形状上就不会再有那一下顿挫。
 *
 * 与背景的交叠关系不变：0.2 处背景已铺满（=1），内容此时才 0.24，仍满足"底先于内容"。
 */
internal fun playerSheetContentAlpha(progress: Float): Float =
    smoothStep01(
        (
            (progress.coerceIn(0f, 1f) - PLAYER_CONTENT_APPEAR_START) /
                (PLAYER_CONTENT_APPEAR_END - PLAYER_CONTENT_APPEAR_START)
            ).coerceIn(0f, 1f)
    )

// ── 关于"先快后慢"为什么不用缓动曲线（2026-12-08 的一次错误，留档防止重犯）──
//
// 曾按"非线性"把它实现成 `tween(850/870ms) + CubicBezierEasing(0f, 0f, 0.3f, 1f)`，
// 被用户否掉：「我觉得你对非线性的理解有误，我应该说添加阻尼感」。
//
// 错在两点：
// ① **缓动曲线没有惯性**。它给的是「时间→位置」的固定映射，用户松手那一刻的速度被
//    完全丢弃 —— 读起来是"重新照曲线播一遍"，而不是"手甩出去、它自己慢慢停下来"。
//    "阻尼感"必须来自**有初速、且速度被持续消耗**的物理模型，也就是弹簧。
// ② **它只覆盖了程序化开关**。用户实际最常摸的是上滑/下滑（拖拽松手），那条路当时
//    还留在旧弹簧上 —— 于是"改了等于没改"。用户原话："我发现你上次的曲线改动只对
//    点击和系统返回生效，用户受到上滑下滑还是原来那套"。
//
// 现在的做法：**两条路径统一走弹簧**，只有 `dampingRatio`（过阻尼）与刚度是可调项。
// 形状参数见 [PlayerSheetTransitionState.SHEET_DAMPING_RATIO]。

/**
 * smoothstep：3t² − 2t³。
 *
 * 与 easeInCubic 的区别就在**两端**：easeIn 在 t=1 处斜率为 3（收尾是一刀切），
 * smoothstep 首尾斜率都是 0 —— 淡入淡出这类"从无到有"的过渡要的是后者。
 */
internal fun smoothStep01(value: Float): Float {
    val c = value.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

internal fun easeInCubic(value: Float): Float {
    val c = value.coerceIn(0f, 1f)
    return c * c * c
}

internal fun easeOutCubic(value: Float): Float {
    val c = value.coerceIn(0f, 1f)
    val f = 1f - c
    return 1f - f * f * f
}

/** 共享容器矩形：逐边线性插值。缓动只放在各路 alpha 上，容器本身匀速长大最自然。 */
internal fun sharedContainerRect(source: Rect, target: Rect, progress: Float): Rect {
    val f = progress.coerceIn(0f, 1f)
    return Rect(
        left = lerpF(source.left, target.left, f),
        top = lerpF(source.top, target.top, f),
        right = lerpF(source.right, target.right, f),
        bottom = lerpF(source.bottom, target.bottom, f),
    )
}

/**
 * 封面飞行矩形。
 *
 * 水平走 easeOutCubic、竖直走"easeIn 与线性加权混合"，尺寸线性 —— 三条不同节奏叠加的结果
 * 是封面像被抛出去一样先快后慢地长大，而不是死板地匀速放大。
 *
 * ## 2026-11-30 横跨越远，水平缓动越接近线性
 *
 * 用户「手机横屏时的mini播放器里面的专辑图，过渡态的路径参考大屏横屏时的展开路径优化」。
 *
 * 大屏横屏（平板）mini 在左栏底部、封面在中间偏下，横向位移**短**，
 * easeOutCubic 那种"起步猛冲、后段几乎不动"的节奏看着正好。
 * 但手机横屏是分栏布局（左封面 / 右控件），mini 在**右下角**，
 * 横向要跨过几乎整个屏幕 —— 同样的 easeOutCubic 会让封面在头 20% 就窜到终点附近，
 * 后 80% 几乎只做放大，观感是"先甩过去再原地长"，而不是"飞过去"。
 *
 * 所以按横向位移占屏幕宽度的比例，把水平缓动从 easeOutCubic **逐步拉向线性**：
 *  · 位移 ≤ [ARTWORK_CROSS_BLEND_START] × 宽度 → 纯 easeOutCubic（大屏、竖屏行为不变）；
 *  · 位移 ≥ [ARTWORK_CROSS_BLEND_END] × 宽度 → 纯线性（手机横屏跨屏）；
 *  · 中间线性过渡，避免某个尺寸下突变。
 */
internal fun sharedArtworkRect(source: Rect, target: Rect, progress: Float): Rect {
    val f = progress.coerceIn(0f, 1f)
    // 横向位移相对屏幕宽度的比例（用 target 所在窗口宽近似 —— 两端矩形都在同一窗口里）。
    val span = maxOf(source.right, target.right) - minOf(source.left, target.left)
    val crossRatio = if (span > 0f) {
        (kotlin.math.abs(target.center.x - source.center.x) / span).coerceIn(0f, 1f)
    } else {
        0f
    }
    // 0 = 完全 easeOutCubic，1 = 完全线性
    val linearWeight = (
        (crossRatio - ARTWORK_CROSS_BLEND_START) /
            (ARTWORK_CROSS_BLEND_END - ARTWORK_CROSS_BLEND_START)
        ).coerceIn(0f, 1f)
    val horizontalFraction = lerpF(easeOutCubic(f), f, linearWeight)
    val centerX = lerpF(source.center.x, target.center.x, horizontalFraction)
    val verticalFraction = lerpF(easeInCubic(f), f, ARTWORK_VERTICAL_LINEAR_WEIGHT)
    val centerY = lerpF(source.center.y, target.center.y, verticalFraction)
    // ⚠️ 尺寸按**两条边各自插值**，不能用"按宽度等比缩放"。
    //
    // 之前是 width = source.width * scale、height = source.height * scale，
    // 只在源/目标宽高比相同时才等价 —— 一旦不同（平板横屏的左栏封面就是），
    // 末帧高度永远到不了 target.height，落定那一帧就会"跳一下"。
    // 逐边插值保证 f=1 时恰好等于 target，交接严丝合缝。
    val left = lerpF(source.left, target.left, f)
    val top = lerpF(source.top, target.top, f)
    val width = lerpF(source.width, target.width, f).coerceAtLeast(1f)
    val height = lerpF(source.height, target.height, f).coerceAtLeast(1f)
    // 位置用插值中心，尺寸用插值边长（f=1 时中心与边长都等于 target）
    val halfW = width / 2f
    val halfH = height / 2f
    return Rect(
        left = if (f >= 1f) target.left else centerX - halfW,
        top = if (f >= 1f) target.top else centerY - halfH,
        right = if (f >= 1f) target.right else centerX + halfW,
        bottom = if (f >= 1f) target.bottom else centerY + halfH,
    )
}

private const val ARTWORK_VERTICAL_LINEAR_WEIGHT = 0.4f

/**
 * 横向跨屏比例的两个门限（见 [sharedArtworkRect] 的说明）。
 *
 * 起点 0.35、终点 0.70：手机横屏 mini→封面的横向位移通常占屏宽 60%~75%，
 * 落在这个区间末端，于是基本走线性；大屏/竖屏的位移多在 0.35 以下，保持原节奏。
 */
private const val ARTWORK_CROSS_BLEND_START = 0.35f
private const val ARTWORK_CROSS_BLEND_END = 0.70f

/** 把 [frame] 位置钳进 [container]（尺寸最多缩到容器大小，超界时贴边），保证"始终在内"。 */
private fun Rect.coerceInto(container: Rect): Rect {
    val width = width.coerceAtMost(container.width)
    val height = height.coerceAtMost(container.height)
    // 浮点误差会让 container.right - width 比 container.left 略小（封面钳到与容器等宽时必现，
    // 如大屏竖屏展开：285.86548 < 285.8655），区间倒空时 coerceIn 直接抛异常 → 先钳平上下界。
    val maxLeft = (container.right - width).coerceAtLeast(container.left)
    val maxTop = (container.bottom - height).coerceAtLeast(container.top)
    val left = left.coerceIn(container.left, maxLeft)
    val top = top.coerceIn(container.top, maxTop)
    return Rect(left, top, left + width, top + height)
}

/** 四边均为有限值才算可用矩形（NaN/Infinity 任一出现即整帧放弃绘制）。 */
private fun Rect.isFinite(): Boolean =
    left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite()

internal fun lerpF(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

/**
 * 飞行封面在**图层局部坐标系**里的圆角（px）。
 *
 * 飞行层的内容是按**目标尺寸**布局的，整体再被 `scale = frame.width / target.width`
 * 缩到当前应落的大小。所以"屏幕空间看到的圆角"必须按缩放比折算回局部空间：
 *
 *     localRadius = lerp(迷你圆角, 目标圆角, progress) / scale
 *
 * 不折算会两头出错：这一层被缩到迷你尺寸时（scale ≈ 0.15），直接给 18dp 会被缩成不到 3dp
 * —— 起点那一帧看起来就是一张直角方图，而不是圆角胶囊封面。
 *
 * 上限取**短边一半**：那既是"正圆"的几何极限，也避免圆角超过半边长、形状被裁成直角。
 *
 * ⚠️ 封面的**裁剪路径**与飞行投影的 **shape** 必须共用这一个值，否则影子会与封面边缘错开。
 */
internal fun sharedArtworkLocalCornerRadius(
    target: Rect,
    frame: Rect,
    miniCornerRadius: Float,
    fullCornerRadius: Float,
    progress: Float,
): Float {
    val scale = (frame.width / target.width.coerceAtLeast(1f)).coerceAtLeast(0.001f)
    // 使用 progress 而非 sizeFraction 插值，确保末帧与静态卡片圆角一致。
    // 交接点（STILL_HIGH）时飞行层消隐、静态卡片显现，两端圆角必须完全相同。
    val rawRadius = if (progress >= PlayerSheetTransitionState.STILL_HIGH) fullCornerRadius
    else lerpF(miniCornerRadius, fullCornerRadius, progress)
    return (rawRadius / scale)
        .coerceIn(0f, minOf(target.width, target.height) / 2f)
}

/**
 * 创建并驱动过渡状态。整个 App 只应存在一个实例（在 NavGraph 主壳创建，
 * 经 [LocalPlayerSheetTransition] 下发），因为迷你播放器与播放界面分属两棵宿主子树，
 * 只有共享同一个状态对象才能合成。
 */
@Composable
fun rememberPlayerSheetTransitionState(): PlayerSheetTransitionState {
    val state = remember { PlayerSheetTransitionState() }
    LaunchedEffect(state.animationRequest, state.isDragging) {
        state.runAnimation()
    }
    return state
}

/**
 * 过渡状态的共享通道。迷你播放器侧写入自己的图层与几何，
 * 主壳侧的 [PlayerSheetCompositor] 读出并合成。
 */
val LocalPlayerSheetTransition = compositionLocalOf<PlayerSheetTransitionState?> { null }

/**
 * 播放页「正在拖进度条」共享标记。
 *
 * 2026-11-05 用户反馈：「用户拖动进度条的时候，不要触发左右切换页面也不要触发收起播放界面动作，
 * 现在播放界面的那个是有概率触发的，歌词页似乎没有」。
 *
 * 进度条自己已经 consume 了 down 与后续位移，但父级（pager 的 scrollable、宿主的下拉关闭
 * draggable）是在 Initial pass 先拿到 down、再在 Main pass 里等 slop —— 斜着拖、或情绪性地
 * 甩一下时仍有概率先越过 slop 把事件抢走。所以补一道确定性闸：手指一落在进度条上就置 true，
 * 期间
 *   - 左右翻页（HorizontalPager.userScrollEnabled）关掉；
 *   - 下拉收起（宿主上的 draggable 回调）直接 no-op。
 *
 * 用 CompositionLocal 而不是逐层穿参数：写入点在进度条的手势回调和宿主的手势回调里
 *（都是非组合期执行，不产生组合订阅），读取点在 pager 开关与折叠手势判断处，
 * 中间隔着上千行的播放页层级，穿参数只会更脆。
 */
val LocalPlayerScrubbing = compositionLocalOf { mutableStateOf(false) }

// ── 录制与手势修饰符 ────────────────────────────────────────────────────────

/**
 * 图层归属。
 *
 * **必须逐路区分**，不能用"迷你侧 / 播放界面侧"两档：早先版本只有一个 `MINI` 档，
 * 于是五个节点（胶囊卡片、胶囊内容行、液态玻璃球、播放球整块、播放球内容）
 * 全都往同一个字段里注册，谁最后布局谁赢 —— 兜底路径画出来的"迷你播放器"是哪一块
 * 完全不确定。播放界面侧同理（整块图层与分层图层也混在一起）。
 *
 * 分档之后每个字段只有一个写入者，`layeredReady` 才有意义。
 */
enum class PlayerSheetLayerRole {
    /** 迷你播放器整块（含外壳）。 */
    MINI_CARD,

    /** 迷你播放器的内容（不含外壳）。分层路径里贴容器原位的那一层。 */
    MINI_CONTENT,

    /** 播放界面背景（流光 / 模糊封面）。负责在迷你内容淡出前接管容器底色。 */
    FULL_BACKGROUND,

    /** 播放界面其余内容。 */
    FULL_CONTENT,
}

/**
 * 合成器是否接管绘制（纯函数，便于单测锁死"任何 progress 下屏幕上都有人在画"）。
 *
 * ⚠️ [layersReady] 指**迷你侧**图层就绪（[PlayerSheetTransitionState.miniLayersReady]），
 * 不是三路全齐：合成器要从第一帧接管，迷你内容才会从满亮度起步跟着容器上移淡出。
 * 等播放界面侧图层得跨 2~3 帧，那时 progress 已经 0.1~0.3、[playerSheetMiniContentAlpha]
 * 只剩几个百分点 —— 那正是"歌名歌手秒没"的现场。播放界面侧由绘制时逐路守卫
 *（图层为空 / alpha≈0 跳过）；那个界面还没布局时合成器用迷你矩形当容器兜底，
 * 所以连 `fullBounds` 都不必等。
 *
 * [layersReady] 为假时合成器一律不接管 —— 这正是空白帧的天然屏障：
 * 没接管的时候迷你播放器还照常原地绘制（见 [playerSheetDrawsInPlace]）。
 */
internal fun playerSheetCompositorActive(
    progress: Float,
    layersReady: Boolean,
): Boolean = progress > PlayerSheetTransitionState.STILL_LOW &&
    progress < PlayerSheetTransitionState.STILL_HIGH &&
    layersReady

/**
 * 飞行封面层是否接管封面绘制（纯函数，便于单测锁死三条缺一不可）。
 *
 * - [compositorActive]：合成器没接管时两端各自原地绘制，飞行层插进去只会多出一张封面；
 * - [artworkBoundsReady]：两侧封面矩形未知就算不出飞行轨迹；
 * - [artworkBitmapReady]：位图还没到手就接管，等于把迷你封面换成一块空白。
 *
 * 这条判据是全工程唯一的"封面归谁画"，覆盖层的绘制与两侧原生封面的隐藏**必须**都用它 ——
 * 任何一处单独放宽都会造出"没人画封面"的空白段（参考实现同理，它三处共用同一个表达式）。
 */
internal fun playerSheetArtworkLayerActive(
    compositorActive: Boolean,
    artworkBoundsReady: Boolean,
    artworkBitmapReady: Boolean,
): Boolean = compositorActive && artworkBoundsReady && artworkBitmapReady

/**
 * 位图是否可用于飞行（纯函数）。
 *
 * 地址相等这一条是防换曲串图：换曲后旧位图仍在缓存里，只看"有位图"会放出上一首的封面。
 */
internal fun playerSheetArtworkBitmapReady(
    hasBitmap: Boolean,
    bitmapUrl: String?,
    coverUrl: String?,
): Boolean = hasBitmap && bitmapUrl != null && bitmapUrl == coverUrl

/**
 * 封面目标位是否落在可视范围内。
 *
 * 横屏拆分布局里封面可能被排到屏幕外（那时"飞过去"没有落点），
 * 与参考实现同口径：目标不在屏内就不启用飞行层，两侧原生封面照常显示。
 */
internal fun playerSheetArtworkTargetOnscreen(
    artworkBounds: Rect,
    viewportBounds: Rect,
): Boolean = !artworkBounds.isUsable() ||
    !viewportBounds.isUsable() ||
    artworkBounds.center.x in viewportBounds.left..viewportBounds.right

/** 播放界面封面卡片投影的高度。恒定不动，强度只由**阴影颜色的 alpha** 表达。 */
internal val PLAYER_CARD_SHADOW_ELEVATION = 28.dp

/**
 * 飞行封面**自己带的那圈投影**的强度（纯函数，按 progress 插值，不是时间动画）。
 *
 * 用户口径（2026-09-22）：「阴影能不能跟随专辑图一起动，而不是靠淡入淡出」。
 * 于是投影从"卡片上按状态淡入淡出的一层"改成**挂在飞行层身上、跟着封面一起长**：
 * 它画在飞行层的**局部坐标系**里，再随图层一起缩放 —— 起点是"胶囊里那张小图"，
 * 终点与播放界面那张卡片的 28dp 投影**逐像素相同**（同 elevation、同 shape、同尺寸），
 * 所以两端交接都是"同一帧、同一位置、同一张影子"，**不需要任何时长**。
 *
 * 强度为什么是 0 → 目标 的线性插值，而不是恒为 1：
 * - **迷你端（progress = 0）必须是 0**：迷你播放器/播放球的封面本身没有投影，那圈影子
 *   属于**容器**（胶囊外壳），由合成器按容器矩形自己画（见 `drawContainerShadow`）。
 *   这里若也画一圈，就是"两道影子"，而且它落在胶囊内部，会从封面周围透出一圈黑边。
 * - **目标端取决于目标那张图有没有投影**（见 [playerSheetArtworkShadowTarget]）。
 *
 * ⚠️ **不随 progress 变化**：用户口径是"mini 有影子、上滑途中影子不能消失再出现"，
 * 所以这里直接返回目标端的开关值（0 或 1），整段过渡保持恒定。
 */
internal fun playerSheetArtworkShadowStrength(
    anchor: PlayerSheetArtworkAnchor?,
    progress: Float,
): Float = playerSheetArtworkShadowTarget(anchor)

/**
 * 同上，**不接 progress** 的重载 —— 调用点（飞行层）用它。
 *
 * 强度与进度无关（见上一条 KDoc），调用点若为"传参"顺手读一次 `state.progress`，
 * 就等于把整层挂到了每帧都在变的状态上：飞行层会在整段过渡里逐帧重组，
 * 而它的运动其实全在 graphicsLayer 里完成，组合期一帧都不用跑。
 */
internal fun playerSheetArtworkShadowStrength(
    anchor: PlayerSheetArtworkAnchor?,
): Float = playerSheetArtworkShadowTarget(anchor)
/**

 * 目标端（播放界面侧）那张封面**有没有**可继承的投影。
 *
 * - [PlayerSheetArtworkAnchor.COVER_PAGE]：播放界面那张大卡片，带 28dp 投影 ⇒ 1。
 *   飞行层落地的最后一帧必须与它完全一致，交接才看不出来。
 * - [PlayerSheetArtworkAnchor.LYRICS_PAGE]：歌词页顶部那张 56dp 小图**没有**投影 ⇒ 0。
 *   ⚠️ 这一条是"歌词页下拉时影子漏在歌词列表上"的护栏：写成**按锚点取开关**，
 *   而不是沿路读某一端的强度 —— 后者的毛病是"任何一端读数不对就漏"。
 * - null（无封面页面）：不启用飞行层，也给 0。
 */
internal fun playerSheetArtworkShadowTarget(anchor: PlayerSheetArtworkAnchor?): Float =
    // ⚠️ 默认**有**阴影：过渡期间 activeArtworkAnchor 还是 null（播放界面尚未上报），
    // 若对 null 返回 0，就会出现"一上滑阴影消失、快落定才出现"—— 用户报的就是这个。
    // 只有歌词页那张 56dp 小图明确不要阴影。
    1f   // 三处（迷你/过渡/播放界面/歌词页）统一都有阴影

/**
 * ⚠️ 2026-09-22 起这里不再"淡入淡出"（用户口径："阴影能不能跟随专辑图一起动，而不是靠
 * 淡入淡出"）：过渡期间卡片这一圈投影**完全交给飞行层**（[playerSheetArtworkShadowStrength]），
 * 卡片这边只留一个开关。切换必须与飞行层的挂载判据**同源**（[PlayerSheetTransitionState.artworkLayerActive]）：
 * - 飞行层在画 ⇒ 卡片这圈收掉（否则同一位置两张影子）；
 * - 飞行层不画（落定、或位图没到位走了兜底路径）⇒ 卡片这圈必须留着。
 *
 * 因为飞行层落地那一帧画的就是**这张卡片的影子**（同 elevation / shape / 尺寸 / 位置），
 * 开关切换发生在同一帧、肉眼不可见 —— 这也是它不再需要时长的原因。
 * 早先"当帧硬 0"之所以被用户看出"秒没"，是因为当时过渡期间**根本没人画影子**；
 * 现在有人接着画了，硬切才是对的。
 *
 * ⚠️ 返回值在调用点写进**阴影颜色的 alpha**，不是图层 alpha ——
 * 图层一旦带非 0/1 的 alpha，`Modifier.shadow` 的 outline 会退化成直角阴影。
 */
internal fun playerSheetCardShadowTarget(artworkLayerActive: Boolean): Float =
    if (artworkLayerActive) 0f else 1f

/**
 * 该侧是否"原地绘制"。
 *
 * - 迷你侧：合成器没接管就自己画。**这是整个过渡里最关键的一条规则** ——
 *   它同时覆盖了"刚点开、动画还没起来"与"图层还没录好"两种情况，
 *   所以屏幕上永远不会出现"两边都不画"的空白帧。
 * - 播放界面侧：只在铺满整屏（progress 到顶，[fullAtRest]）时自己画。过渡中一律让给合成器
 *   （否则它会以整屏尺寸盖住正在长大的容器）；预热窗口里也不画（那时它应该完全不可见）。
 *
 * ⚠️ 第三参是**收口后的布尔量**而不是 progress：这个函数在绘制修饰符里被每帧求值，
 * 直接读 progress 会让修饰符每帧失效、整屏图层每帧重录（见
 * [PlayerSheetTransitionState.compositorActiveState]）。
 */
internal fun playerSheetDrawsInPlace(
    role: PlayerSheetLayerRole,
    compositorActive: Boolean,
    fullAtRest: Boolean,
): Boolean = when (role) {
    PlayerSheetLayerRole.MINI_CARD,
    PlayerSheetLayerRole.MINI_CONTENT,
    -> !compositorActive

    PlayerSheetLayerRole.FULL_BACKGROUND,
    PlayerSheetLayerRole.FULL_CONTENT,
    -> fullAtRest
}

/**
 * 把节点（及其子树）的绘制录进离屏 [layer]，并决定它是否在原地绘制。
 *
 * 零侵入：被包裹的布局一行都不用改，只是最外层多套一层。
 *
 * [state] 与 `layer.size` 的读取全部落在**绘制阶段**：progress 每帧变化，若在组合阶段读
 * 会让整个宿主（HomeScreen 三千余行）每帧重组；放在这里则只是重绘。
 *
 * 一帧里 `drawContent()` 只会被调用**一次**，这是刻意的：录制与原地绘制若各调一次，
 * 预热窗口（已决定展开、动画还没起来）会命中"既要录、又要原地画"的组合，
 * 同一棵子树被绘制两遍，既浪费又可能让图片/模糊等有副作用的绘制出问题。
 * 需要同时录制与原地绘制时，改为把录好的图层 [drawLayer] 画回来。
 */
/**
 * 这一帧该不该把节点录进离屏图层（纯函数，便于单测锁死）。
 *
 * [layersNeeded] 是"当前是否处于未落定窗口"（见 [PlayerSheetTransitionState.needsLayers]），
 * 不满足就一律不录 —— 静止在两端时各自原地绘制，录了没人用。
 *
 * ⚠️ 唯一的例外是 **MINI_CARD**：这一路图层**没有任何消费者**。
 *
 * - 合成器画的是 [PlayerSheetTransitionState.miniContentLayer]（MINI_CONTENT，不含外壳材质）；
 * - 迷你侧原地绘制走的是 `drawContent()` 直画（见 [playerSheetDrawsInPlace]），不读图层；
 * - `PlayerSheetTransitionState.miniLayer` 只有登记、没有读取方（全仓库 grep 仅一处赋值）。
 *
 * 而这一路的录制范围是**整张胶囊**（含 `textureBlur` 材质）：预热窗口里它既被录进图层、
 * 又被原地画一遍；过渡窗口里则每帧白录一次（没人画）。停掉它，迷你侧每帧就只剩
 * MINI_CONTENT 一次绘制 —— 展开/收起时每帧省下的正是那层全尺寸模糊采样。
 *
 * 骨架保留：MiniPlayer / 播放球两处调用点继续传图层，将来真要恢复"整块路径"时
 * 只要改这一个返回值即可。
 */
internal fun playerSheetRecordsLayer(
    role: PlayerSheetLayerRole,
    layersNeeded: Boolean,
): Boolean = layersNeeded && role != PlayerSheetLayerRole.MINI_CARD

fun Modifier.recordPlayerSheetLayer(
    state: PlayerSheetTransitionState,
    layer: GraphicsLayer,
    role: PlayerSheetLayerRole,
): Modifier = this
    // 图层自报家门：按角色登记到对应字段。
    // 放在修饰符里而不是让各调用方自己写 effect，是因为迷你播放器有三种形态
    // （胶囊卡片 / 液态玻璃球 / 首页播放球），漏一处那条路径的过渡就整段画不出东西。
    // 用布局阶段回调而不是在绘制 lambda 里赋值：绘制期**写**状态是要避开的，
    // onGloballyPositioned 是官方给"把自己登记到外部状态"的地方，节点布好必然触发一次。
    .onGloballyPositioned { state.registerLayer(role, layer) }
    .drawWithContent {
        // ⚠️ 不直读 progress（哪怕只是拼进判断）会让本修饰符每帧失效、整屏图层每帧重录。
        // 更关键的是：这里不能自己算「合成器是否接管」。合成器在组合期、本修饰符在绘制期，
        // 两处错拍一帧就会出现「迷你卡已停画、合成器还没挂载」＝只剩胶囊描边的透明壳。
        // 统一读 [PlayerSheetTransitionState.compositorDrawing]：它由合成器组合成功后写入，
        // 合成器没真正画出来就恒为 false，迷你侧继续原地绘制，绝不留空帧。
        val compositorActive = state.compositorDrawing
        // ⚠️ MINI_CONTENT 是这条规则的**唯一例外**：它在过渡窗口里必须每帧重录。
        //
        // 三路图层地位不同：背景 / 播放界面内容在过渡里是"正在淡出的贴图"，内容差一帧没人看得出；
        // 而 MINI_CONTENT 是收起尾段**唯一**被画出来的东西（背景和内容都淡到 0 了）。
        // 而节点的 draw 只由上面那几个派生布尔量翻转驱动 —— 整段过渡通常只录到**一两次**；
        // 只要那一次恰好落在空状态下（换图层对象清了就绪、预热帧、内容尚未就绪……），
        // 合成器就会整段都在画一张空图层：表现正是"歌名 / 艺人 / 按钮全都没有"，
        // 而同一处 drawRect 却能画出来（2026-11-05：用户看到的那条紫带跟随回落，
        // 就是排查时加的标记框 —— 它有、文字没有，说明几何全对、图层是空的）。
        // 代价只是一块迷你内容大小的离屏录制（约 1080×120），与整屏那两路不是一个量级。
        val miniContentProgress =
            if (role == PlayerSheetLayerRole.MINI_CONTENT) state.progress else 0f
        val recordNow = playerSheetRecordsLayer(role, compositorActive || state.layersNeededState.value) ||
            (role == PlayerSheetLayerRole.MINI_CONTENT && miniContentProgress > 0f) ||
            // 收起态补录一帧整屏图层（见 needsCollapsedLayerFill）：宿主常驻后播放页已经
            // 布好却因为 progress=0 不录，导致下次展开第一帧无贴图可画。这里补一次即停。
            // 只对 FULL_* 生效，且 recordPlayerSheetLayer 内部对本判据不做进度依赖。
            (
                (role == PlayerSheetLayerRole.FULL_BACKGROUND || role == PlayerSheetLayerRole.FULL_CONTENT) &&
                    state.needsCollapsedLayerFill
                )
        val drawsInPlace = playerSheetDrawsInPlace(
            role = role,
            compositorActive = compositorActive,
            fullAtRest = state.fullAtRestState.value,
        )

        if (recordNow) {
            layer.record { this@drawWithContent.drawContent() }
            // 录制尺寸写进快照状态 —— 合成器的就绪判定（layeredReady）由此变得可观察。
            state.markRecorded(role, layer.size)
        }
        if (drawsInPlace) {
            if (recordNow) {
                layer.alpha = 1f
                drawLayer(layer)
            } else {
                // 不录制时直接画内容。读图层的旧内容会让节点在静止态**冻住**：
                // 收起后歌曲切换、进度更新都不会反映到屏幕上。
                this@drawWithContent.drawContent()
            }
        }
    }

/**
 * 迷你播放器上的竖向拖拽：上滑展开。
 *
 * 用 [draggable] 而不是 detectVerticalDragGestures，是为了拿到 `onDragStopped` 的
 * 甩动速度 —— 速度注入正是"甩到一半松手能顺势接上"的关键。
 * 拖拽要越过 touch slop 才成立，所以不影响原有的点击（Card onClick / clickable）。
 *
 * 刻意**不是** @Composable：调用点用 remember 缓存这个修饰符，避免宿主每次重组
 * 都现造一个 pointerInput 处理器 —— 处理器变化会让 Compose 重置正在进行的手势，
 * 上滑展开就会在中途被掐断。
 */
fun Modifier.playerSheetDragGesture(
    state: PlayerSheetTransitionState,
    screenHeightPx: () -> Float,
): Modifier = this.pointerInput(state) {
    // ── 照搬 Melox：detectVerticalDragGestures + VelocityTracker ──
    //
    // 参考实现就是用这两个：
    // - detectVerticalDragGestures 自己完成主轴判定（纵向位移先越过 slop 才成立），
    //   横向手势不会被它吃掉，左右滑动切歌因此不会和展开打架；
    // - VelocityTracker 在 onDragEnd 里给出松手速度，交给 endDrag 决定展开/收起。
    //
    // 我们之前的两个问题：
    // 1) draggable(Orientation.Vertical) 在斜向拖动时会横向切歌、纵向展开同时触发；
    // 2) 手写循环丢掉了速度，endDrag 拿到 0 就只能靠"拖过半"判定 —— 逻辑很怪。
    val velocityTracker = VelocityTracker()
    try {
        detectVerticalDragGestures(
            onDragStart = {
                velocityTracker.resetTracking()
                state.beginDrag(fromMini = true)
            },
            onVerticalDrag = { change, dragAmount ->
                velocityTracker.addPointerInputChange(change)
                state.dragBy(dragAmount, screenHeightPx())
                change.consume()
            },
            onDragEnd = {
                state.endDrag(velocityTracker.calculateVelocity().y, screenHeightPx())
            },
            onDragCancel = {
                // 手势被别的手势抢走时按当前进度就近吸附，而不是回弹 ——
                // 回弹的观感就是「上滑到中途像断触一样缩回去」（2026-11-16 反馈）。
                state.settleAfterCancel(screenHeightPx())
            },
        )
    } finally {
        // pointerInput 协程被取消（手势节点卸载 / key 变化 / 宿主重组）时，Compose 不保证
        // onDragEnd / onDragCancel 成对回调。isDragging 若一直为 true，runAnimation 直接返回、
        // progress 永远悬在未落定窗口，合成器一直接管 ⇒ 收起后 mini 只剩胶囊描边。
        // 正常结束时 endDrag / cancelDrag 已把 isDragging 置 false，这里自然 no-op。
        //
        // 被打断时按**当前进度就近吸附**，而不是 cancelDrag 回弹：上滑展开到一半被打断
        // （2026-11-11 用户反馈「触发上滑展开后卡一下又退出 mini 播放器 / 卡在半路不动」，
        // 2026-11-16 再次反馈「上滑中途像断触一样断回去」）若回弹成 progress=0，
        // 观感正是"卡一下缩回去"。settleAfterCancel 同样会复位 isDragging，不会留下悬空的过渡态。
        if (state.isDragging) state.settleAfterCancel(screenHeightPx())
    }
}

/**
 * 展开预热的按下手势：手指**按下**即预热播放界面（组合+布局+图层首录全部前移），
 * 松手/取消时若没有真正打开就撤掉预热。
 *
 * 只观察按下事件，不消费任何事件 —— 点击/长按/拖拽行为完全不受影响
 *（pointerInput 的 awaitPointerEventScope 里只 awaitFirstDown 且不 consume）。
 */
fun Modifier.playerSheetPressPrewarm(state: PlayerSheetTransitionState?): Modifier =
    if (state == null) {
        this
    } else {
        this.pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    state.beginPressPrewarm()
                    // 等所有指针抬起（含多点触控全部离开）再结束预热
                    waitForUpOrCancellation()
                    state.endPressPrewarm()
                }
            }
        }
    }


/**
 * 取坐标在**窗口坐标系**下的视觉矩形。
 *
 * ⚠️ 这是横屏过渡态错位的**唯一正解**（2026-11-30 用户「你一直在补丁而已，
 * 没有正确理解实现方式去修复」）：
 *
 * `boundsInWindow()` 只返回**布局**矩形，**不含 graphicsLayer 的缩放/平移**。
 * 横屏底栏对 mini 施加了 0.78 的 graphicsLayer 缩放，于是：
 *   布局矩形 = 原尺寸，视觉矩形 = ×0.78 —— 两者差了 1.28 倍。
 * 过渡态此前一律用布局矩形当视觉矩形，容器/内容就全错位。
 *
 * 之前我用「底边 + 中心锚点 + 手乘 scale」硬推换算公式，那是**猜的**：
 * 实际锚点取决于外层 modifier 链（scaledToSize 用左上锚、scaledFromBottom 用底边锚），
 * 猜错一次就整体错位（8.6.549/550 两轮失败的原因）。
 *
 * 正确做法：用 [LayoutCoordinates.localToWindow] 把**四个角**分别换算 ——
 * 它会带上本次绘制链上所有 layer 变换，所以得到的矩形就是屏幕上看到的那个。
 * 不需要知道任何锚点/缩放比，也不必回头改底栏。
 */
private fun visualRectInWindow(coordinates: LayoutCoordinates): Rect {
    val topLeft = coordinates.localToWindow(Offset.Zero)
    val bottomRight = coordinates.localToWindow(
        Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
    )
    // 缩放不会翻转，直接取 min/max 保证矩形规范化。
    return Rect(
        left = minOf(topLeft.x, bottomRight.x),
        top = minOf(topLeft.y, bottomRight.y),
        right = maxOf(topLeft.x, bottomRight.x),
        bottom = maxOf(topLeft.y, bottomRight.y),
    )
}

/**
 * 迷你播放器侧：上报容器起点与圆角。
 *
 * 必须挂在**卡片/圆球本体**而不是外层含阴影的 Box 上：外层高度含上下阴影留白，
 * 用它算出的半高圆角会比真实胶囊半径大一截，容器起手时圆角就是错的。
 *
 * 用 [visualRectInWindow] 而不是 `boundsInWindow()`：横屏 mini 外层有 graphicsLayer
 * 缩放，布局矩形 ≠ 视觉矩形（见前者的注释）。
 */
fun Modifier.reportMiniPlayerSheetGeometry(
    state: PlayerSheetTransitionState,
    cornerRadiusPx: Float,
): Modifier = this.onGloballyPositioned { coordinates ->
    val bounds = visualRectInWindow(coordinates)
    if (bounds != state.miniBounds) state.miniBounds = bounds
    if (cornerRadiusPx != state.miniCornerRadius) state.miniCornerRadius = cornerRadiusPx
}

/**
 * 迷你播放器内容侧：上报内容矩形（用于把它贴到容器里的正确偏移）。
 *
 * 与 [reportMiniPlayerSheetGeometry] 必须用**同一套坐标口径**（都用视觉矩形），
 * 否则容器与内容基准不一致、偏移全错（2026-11-30「全错了」的教训）。
 */
fun Modifier.reportMiniPlayerContentGeometry(
    state: PlayerSheetTransitionState,
): Modifier = this.onGloballyPositioned { coordinates ->
    val bounds = visualRectInWindow(coordinates)
    if (bounds != state.miniContentBounds) state.miniContentBounds = bounds
}

/**
 * 迷你播放器封面侧：上报封面矩形与圆角，供封面飞行层使用。
 *
 * 圆角必须由调用点给：胶囊封面是 12dp 圆角，液态玻璃球 / 首页播放球是正圆，
 * 三者共用同一段飞行代码，硬编码任何一个都会让另外两种形态起手时形状对不上。
 */
fun Modifier.reportMiniPlayerArtworkGeometry(
    state: PlayerSheetTransitionState,
    cornerRadiusPx: Float,
): Modifier = this.onGloballyPositioned { coordinates ->
    state.updateMiniArtworkBounds(visualRectInWindow(coordinates))
    if (cornerRadiusPx != state.miniArtworkCornerRadius) {
        state.miniArtworkCornerRadius = cornerRadiusPx
    }
}

/**
 * 迷你侧原生封面的可见性开关：飞行层接管期间隐掉，否则同一张封面会画两份。
 *
 * ⚠️ 必须挂在**整个封面链的最外层**（`.then(this).size().clip()...`）：里面的
 * `graphicsLayer { alpha }` 只罩得住链上更靠内容的那一段。若把 `clip` / `background`
 * 排在它之前，那些绘制节点不受 alpha 影响 —— 封面隐了、灰底/占位还在
 *（歌词页那张 56dp 小图就踩过：飞行层接管期间留下一块"阴影占位"，2026-09-21）。
 */
fun Modifier.playerSheetMiniArtworkVisibility(
    state: PlayerSheetTransitionState,
): Modifier = this.graphicsLayer { alpha = if (state.nativeArtworkVisible) 1f else 0f }

/**
 * 播放界面侧封面卡片**内容层**（底色 + 封面）的可见性开关。
 *
 * 只管内容层，**不含**那圈 28dp 投影：投影单独一层、按过渡状态自己淡入淡出
 *（见 [playerSheetCardShadowTarget]）—— 展开落定后才淡入、一检测到下拉就开始淡出，
 * 那种时序只有让它脱离可见性开关才做得出来。
 * 内容层不隐的话，过渡里会看到一块空的圆角矩形跟着容器长大。
 *
 * ⚠️ 与 [playerSheetMiniArtworkVisibility] 同一条硬要求：必须挂在**内容链的最外层**，
 * 排在 `clip` / `background` 之前 —— 里面的 `graphicsLayer { alpha }` 罩不住排在它
 * 之外的那些绘制节点，否则会出现"封面隐了、灰底占位还在"。
 */
fun Modifier.playerSheetFullArtworkVisibility(
    state: PlayerSheetTransitionState,
): Modifier = this.graphicsLayer { alpha = if (state.fullArtworkReplaced) 0f else 1f }

/** 播放界面侧：上报整屏几何。 */
fun Modifier.reportFullPlayerSheetGeometry(
    state: PlayerSheetTransitionState,
): Modifier = this.onGloballyPositioned { coordinates ->
    val bounds = coordinates.boundsInWindow()
    if (bounds != state.fullBounds) state.fullBounds = bounds
}

/**
 * 预热期 + 两端"交接未完成"窗口的整屏事件拦截（**不位移**）。
 *
 * 与 [PlayerSheetTransitionState.hostDisplaced] 的分工：这几段里宿主都留在原位，
 * 于是内部按钮的布局坐标也都在原位 —— 第二根手指落上去会命中，必须吃掉。
 *
 * 覆盖三个窗口：
 * - [PlayerSheetTransitionState.prewarmGated]：手指按下迷你条预热中；
 * - [PlayerSheetTransitionState.awaitingAnimationStart]：已 open、弹簧还没起手；
 * - [PlayerSheetTransitionState.handoffPending]：已 close、合成器还没接管。
 *
 * 后两个以前都漏了：展开侧那一两帧既没位移也没拦截（点按瞬间能误触内部按钮），
 * 收起侧那一两帧宿主留在原位但页面正在被收走（2026-12-09 用户「系统返回会全屏
 * 消失一下再出现」的同一段窗口）。
 *
 * 手指本来就按在屏幕上，不需要"穿透给下层"，吃掉即可。
 */
fun Modifier.playerSheetPrewarmInputBlocker(
    state: PlayerSheetTransitionState,
): Modifier = this.pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (state.prewarmGated || state.awaitingAnimationStart || state.handoffPending) {
                event.changes.forEach { it.consume() }
            }
        }
    }
}

/**
 * 播放界面封面侧：上报封面矩形与圆角，供封面飞行层使用。
 *
 * [anchor] 区分"这处封面属于哪一页"：封面页的大卡片与歌词页顶部的小专辑图各写各的槽位，
 * 由过渡状态按当前可见页选出真正的飞行终点（见 [PlayerSheetTransitionState.activeArtworkAnchor]）。
 */
fun Modifier.reportFullPlayerArtworkGeometry(
    state: PlayerSheetTransitionState,
    cornerRadiusPx: Float,
    anchor: PlayerSheetArtworkAnchor = PlayerSheetArtworkAnchor.COVER_PAGE,
): Modifier = this.onGloballyPositioned { coordinates ->
    val bounds = coordinates.boundsInWindow()
    // 圆角必须上报**屏幕视觉值**：boundsInWindow 已包含祖先 graphicsLayer 的缩放
    //（平板沉浸布局的 morphScale、暂停呼吸的 coverScale），而 cornerRadiusPx 是
    // 布局坐标系里的值 —— 平板上 morphScale≈0.6 时调用点会传 16dp/0.6≈27dp 来抵消
    // 缩放，直接上报会让飞行终点比静态封面圆一截。视觉缩放 = 视觉宽 / 布局宽，
    // 无缩放的调用点（竖屏卡片、歌词页小图）比值恒为 1，不受影响。
    val visualScale = if (coordinates.size.width > 0) {
        bounds.width / coordinates.size.width.toFloat()
    } else {
        1f
    }
    state.updateFullArtworkBounds(
        anchor,
        bounds,
        cornerRadiusPx * visualScale,
    )
}

/**
 * 「编辑样式」进入时下层页面被"压下去"的时长（ms）。
 *
 * 与长按编辑里预览卡的收缩**同长同缓动**（`tween(320, easing = EditEasing)`，
 * 2026-11-04 用户口径："速度要和播放界面真正长按时的对齐"）。
 * 整屏淡入仍是 260ms：页面在淡入收尾时已经压到底，观感是"被按下去了、然后被盖住"。
 */
internal const val STYLE_PREVIEW_PUSH_IN_MILLIS = 320

/**
 * 「编辑样式」退出时下层页面"回升浮起"的时长（ms）。
 *
 * 刻意比整屏淡出（300ms）长一点：播放界面淡完时页面还没完全回到铺满，
 * 最后那点浮起留在干净的画面上收尾 —— 用户要的"回升浮起动画"就是这一段。
 * 缓动仍用编辑态那条 [EditEasing]，与下沉是一对。
 */
internal const val STYLE_PREVIEW_PUSH_OUT_MILLIS = 460

/**
 * 「编辑样式」按下层的圆角兜底值。
 *
 * 真正用的是 `屏幕物理圆角 × 当前缩放`（与编辑态预览卡 `screenRadiusDp * cardScale` 同一条关系）；
 * 只有在拿不到屏幕圆角（[PlayerSheetTransitionState.screenCornerRadius] 为 0）时才退回这里 ——
 * 与编辑态预览卡的兜底 28dp 同源。
 */
internal val STYLE_PREVIEW_PAGE_PUSH_CORNER = 28.dp

/** 「编辑样式」按下层四周露出的深色底：与编辑页底色 0xFF1A1A1A 同源。 */
private val STYLE_PREVIEW_PAGE_BACKDROP = Color(0xFF1A1A1A)

/**
 * 「编辑样式」按下层四周的深色底：铺满整个窗口（含状态栏那一条）。
 *
 * 必须挂在**页面节点的外层**（NavGraph 主壳那个全屏 Box）上，不能放进页面自身：
 * 页面节点在状态栏补偿内边距之内，只盖住状态栏以下那一条 —— 挂错就是
 * "页面被压暗压小了、顶上却留一条原色亮带"。
 *
 * 颜色取编辑页底色 0xFF1A1A1A：播放界面淡入到底时两者完全重合，交接那一帧不换底。
 */
fun Modifier.stylePreviewPageBackdrop(state: PlayerSheetTransitionState): Modifier =
    this.drawBehind {
        val p = state.pagePush.coerceIn(0f, 1f)
        if (p > 0f) drawRect(STYLE_PREVIEW_PAGE_BACKDROP, alpha = p)
    }

/**
 * 「编辑样式」按下层：把整块页面朝中心缩小、裁圆角、压暗。
 *
 * 用户口径（2026-11-04）：「点击编辑样式时，当前页面要压暗向中心缩小，就像被那个编辑界面
 * 压下去一样，记得压下去的那个页面带圆角」；二次补充：「下沉幅度、圆角、速度都要和播放界面
 * 真正长按时的对齐」。所以 [targetScale] 传的是编辑态预览卡那一档稳态缩放
 *（见 playerEditSteadyScale），圆角按 `屏幕物理圆角 × 当前缩放` 取 —— 与长按编辑里
 * `RoundedCornerShape(screenRadiusDp * cardScale)` 是同一条关系，两个入口缩到同一个尺寸时
 * 圆角也逐像素一致。
 *
 * 挂在 NavGraph 的 NavDisplay 上（下层页面整块，含页面背景），播放界面浮层是它的**兄弟节点**，
 * 所以缩放不会牵动浮层；四周露出的深色底由 [stylePreviewPageBackdrop] 负责（铺满窗口）。
 *
 * 实现刻意用**纯绘制**（clipPath + withTransform + drawRect）而不用 `Modifier.graphicsLayer`：
 * 后者会给整块导航内容建一个常驻图层，而这里只在 300ms 的淡入淡出里用到 —— 静止时
 * push 为 0，走的是最上面那条直通分支，零额外图层、零重组（[PlayerSheetTransitionState.pagePush]
 * 在绘制阶段读）。
 *
 * 裁剪矩形按**缩放后**的屏幕矩形算、圆角也按最终视觉半径给：若先裁再缩放，圆角会跟着
 * 一起变小（缩得越多角越尖），和长按编辑那张卡的圆角就对不上了。
 */
fun Modifier.stylePreviewPagePush(
    state: PlayerSheetTransitionState,
    /** 压到底时的缩放（= 编辑态预览卡的稳态缩放，如手机竖屏 0.75）。 */
    targetScale: Float,
): Modifier =
    this.drawWithCache {
        val clip = Path()
        val fallbackCornerPx = STYLE_PREVIEW_PAGE_PUSH_CORNER.toPx()
        onDrawWithContent {
            val push = state.pagePush
            // 静止：完全直通，与普通页面一模一样
            if (push <= 0.001f) {
                drawContent()
                return@onDrawWithContent
            }
            val p = push.coerceIn(0f, 1f)
            // 缩放与圆角都夹稳（圆角为负会直接抛异常；scale 只允许 0.3..1）
            val scale = (1f + (targetScale.coerceIn(0.3f, 1f) - 1f) * p)
                .coerceIn(0.3f, 1f)
            val screenCornerPx = state.screenCornerRadius
            val cornerPx = (if (screenCornerPx > 0f) screenCornerPx else fallbackCornerPx) * scale
            val frameWidth = size.width * scale
            val frameHeight = size.height * scale
            val left = (size.width - frameWidth) / 2f
            val top = (size.height - frameHeight) / 2f
            clip.rewind()
            clip.addRoundRect(
                RoundRect(
                    left = left,
                    top = top,
                    right = left + frameWidth,
                    bottom = top + frameHeight,
                    cornerRadius = CornerRadius(cornerPx),
                ),
            )
            clipPath(clip) {
                withTransform({
                    scale(scale, scale, pivot = center)
                }) {
                    this@onDrawWithContent.drawContent()
                }
                // 压暗画在缩放之后、同一裁剪内：跟着页面的圆角走，不会在四角漏出一圈亮边。
                drawRect(Color.Black, alpha = 0.35f * p)
            }
        }
    }

/**
 * 共享容器合成器：用一个 [PlayerSheetTransitionState.progress] 驱动一个会变形的容器。
 *
 * 绘制顺序（均在容器路径裁剪内）：
 *   ① 容器底色 —— 保证整段过渡里容器都是不透明实体，迷你内容淡出时露出的是这层而不是列表；
 *   ② 迷你内容 —— 贴容器左上角原位，不缩放（缩放会让文字变形）；
 *   ③ 播放界面背景 —— 按原尺寸绘制、只被裁剪，前 0.2 完成"接管底色"；
 *   ④ 播放界面内容 —— 同上，0.1 → 0.6 淡入。
 *
 * 注意 ③④ **不做等比缩放**：全屏图层按整屏录制，容器还小时它只是被裁掉大半，
 * 所以看不到任何挤压变形 —— 观感是幕布拉开，而不是画面被塞进胶囊。
 */
@Composable
fun PlayerSheetCompositor(
    state: PlayerSheetTransitionState,
    shellColor: Color,
    modifier: Modifier = Modifier,
    /** 模糊采样底板（与迷你播放器/底栏同一个）。给了就让容器是模糊材质，否则退化为实色。 */
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    /**
     * 模糊配色（与底栏同一份）。
     *
     * ⚠️ 目前**未参与渲染**：玻璃走 glassPanel 的 material 链路（与 mini 播放器同一份
     * GlassNavigationBarDefaults.material()），不再消费 BlurColors。保留参数只是为了
     * 不打断调用方签名；真正要改过渡态的压色请改 material，不要改这里。
     */
    blurColors: top.yukonga.miuix.kmp.blur.BlurColors? = null,
) {
    // ── 结构照搬 Melox PlayerSheetContentOverlay ──
    //
    // 容器是**真实 Compose 节点**：offset/size 跟容器矩形、squircleClip 裁剪，
    // `textureBlur` 作为 Modifier 挂在它上面 —— 这样过渡期间容器本身就是模糊材质，
    // 与迷你播放器同一套观感。
    //
    // ⚠️ progress 在**组合期**读取：整个 overlay 每帧重组一次。
    // 参考实现也是这么做的（PlayerSheetRenderer 第 314 行 val progress = transition.progress），
    // 这是让 size/shape 每帧更新的前提。
    // 「谁在画」也在这里收口：读与录制修饰符同源的派生量，组合成功后才写
    // [PlayerSheetTransitionState.compositorDrawing]。绘制期只读这个标记，组合/绘制不再错拍。
    val compositorActive = state.compositorActiveState.value
    if (!compositorActive) {
        if (state.compositorDrawing) state.compositorDrawing = false
        return
    }
    val progress = state.progress
    // 模糊材质只在「背景层还没接管容器」的窗口里可见：progress 到 0.2 时背景层 alpha 已是 1、
    // 整块容器都被它盖住，再采样一次 backdrop 只是白烧一次全屏模糊 —— 而那个时段容器已接近
    // 整屏，正是每帧最贵的地方。背景层尚未录好时保留模糊兜底（否则会露出实色壳）。
    val backgroundLayerReady =
        (state.recordedSizes[PlayerSheetLayerRole.FULL_BACKGROUND]?.width ?: 0) > 0
    // 高级材质关闭时强制走实色壳：glassPanel 在关闭态下是全透明材质，
    // 容器会只剩描边、露出底下的列表（2026-12-13 用户「垫底实色材质没做」）。
    val shellBlurVisible = LocalAdvancedMaterialEnabled.current &&
        (progress < PLAYER_SHELL_HANDOFF_END || !backgroundLayerReady)
    val density = LocalDensity.current
    val origin = state.compositorOrigin
    val miniRect = state.miniBounds.translate(-origin.x, -origin.y)
    val fullRect = state.fullBounds.translate(-origin.x, -origin.y)
        .takeIf { it.isUsable() } ?: miniRect
    if (!miniRect.isUsable() || !fullRect.isUsable()) {
        // 几何不可用 = 这一帧不会画出容器，迷你侧必须继续自己画。
        if (state.compositorDrawing) state.compositorDrawing = false
        return
    }
    // 真正开始组合容器：从这一帧起迷你侧才能让位。离开组合（静止/几何失效/宿主卸载）
    // 一律复位，杜绝「两边都不画」的透明壳。
    if (!state.compositorDrawing) state.compositorDrawing = true
    DisposableEffect(state) {
        onDispose { state.compositorDrawing = false }
    }
    val container = sharedContainerRect(miniRect, fullRect, progress)
    // 圆角只插值到屏幕物理圆角为止，最后 12% 不再收到 0
    //（2026-11-03 用户口径："过渡态最后一帧要保持屏幕尺寸的圆角。直角是定格之后的事，
    // 不需要过渡态进行对接"）：整段运动都按屏幕圆角裁切，铺满静止后宿主的真实节点
    // 才切成直角 —— 两者在全屏尺寸下逐像素重合，交接处看不到变化。
    val corner = lerpF(state.miniCornerRadius, state.screenCornerRadius, progress)
    // ── 外壳形状：走 Melox 的路子 —— 把 smoothing 拉到 0 ──
    //
    // 2026-12-09 用户三次反馈（「描边承接不上 mini 播放器」、「阴影圆角对不上」、
    // 「圆角上的描边不连续、阴影也对不上圆角」）。前三次我都想"让几处共用同一个
    // Shape"，或"把 clip 也改成超椭圆"，全错。参考 Melox 的实现才看清正解：
    //
    // miuix 的 `GlassShape` 有 smoothing 这个旋钮，但它**只作用于玻璃着色器**，
    // `createOutline` / `Modifier.clip` 永远画标准圆角（Melox 内联的 KDoc 原话：
    //   "The glass renderer uses this value; Modifier.clip and createOutline use a
    //    plain rounded rectangle."）
    //
    // 所以两条路可选：
    //   A. 让 GlassShape 保持 smoothing=1（默认），我们再补一个真超椭圆 Shape
    //      去对齐 clip / dropShadow —— 我 8.6.700 走的就是这条，还是对不上：
    //      超椭圆是 shader 里的解析式，addSquircleRect 是另一套贝塞尔近似，
    //      两条曲线本就不同源，永远差那么零点几像素。
    //   B. 把 smoothing 设成 **0** —— 玻璃着色器直接退回标准圆角
    //      （shader 里 `if (in_smoothing <= 0.001) return box;`），
    //      于是着色器的轮廓与 `createOutline` / `clip` **完全同一条曲线**。
    //
    // Melox 选 B，并且注释写得很明白：
    //   "The default shader switches from circular to continuous corners as the pill
    //    expands. Keep its outline identical to Compose's circular clipping path."
    //
    // 这一版的差别：从"造一个新形状去追 shader"，改成"把 shader 拉回标准圆角"。
    // 形状只剩一个来源 —— Compose 的标准圆角，填充 / 描边 / 阴影 / 裁剪全部对齐。
    //
    // ⚠️ 视觉代价：过渡态的四角是标准圆角，不是超椭圆。但 mini 播放器是胶囊
    // （corner = 半高，标准圆角与超椭圆在正圆极限下重合），整屏时 corner 是屏幕
    // 物理圆角，两端的观感差异都可以忽略；中途那几十帧的一致性比"角型更圆润"重要。
    //
    // ⚠️ 性能：shape 必须按 corner 量化到 1px 后 remember 复用。每帧新建会让玻璃
    // 管线的 pipeline 比较失效、轮廓路径每帧重算（2026-11-23「展开时帧率抖动」的根因）。
    val shellGlassShape = remember(corner.toInt(), density) {
        GlassShape(
            cornerRadius = with(density) { corner.toDp() },
            // ⚠️ 必须是 0f。默认 1f 会让玻璃画超椭圆，与下面的 clip / dropShadow
            // 所用的标准圆角错开 —— 那就是用户看到的"描边断开、阴影对不上角"。
            smoothing = 0f,
        )
    }
    // 所有非玻璃路径共用这一份：与 shellGlassShape 的 corner 同源，
    // 且 GlassShape 在 smoothing 不参与 createOutline 的前提下，这里等价于
    // RoundedCornerShape(corner) —— 但用同一个对象可读性更好，也不会有人
    // 再去改一处忘一处。
    val shellShape: Shape = shellGlassShape
    // 压色（与底栏 / 迷你播放器完全一致）：没有它，模糊只是"把背后糊掉"，
    // 看起来是一块透明的毛玻璃 —— 迷你条却因为带了这层压色而显得"有底色"。
    //
    // 底色用页面 surface 基准（`rgbGradientPageBase`），不再用白/黑玻璃：White@0.8 Screen
    // 那层会把整块容器提白发亮，和页面底色差一档（2026-11-02 用户口径："过渡态还是白色模糊"，
    // 与底栏同一批问题）。改成 surface 同色系 SrcOver 后深浅完全由主题自带，无需再判明暗。
    // 压色已由 glassPanel 的 material（GlassNavigationBarDefaults.material()）承担，
    // 与 mini 播放器同一份 —— 不再自造 blendColors / glassSurfaceBase。
    //
    // 历史：这里曾用 rgbGradientPageBase(surface)@0.7f 造一份 BlendColorEntry 列表，
    // 那是 textureBlur 时代（miuix-blur）的压色链路。改成 glassPanel 之后
    // （8.6.271 起）玻璃只吃 material、不吃 blurColors，这两个值就再没被任何地方读过，
    // 纯属死代码 —— 留着只会让人误以为过渡态和 mini 的压色是两套算法。
    // 2026-11-22 用户反馈「过渡态的模糊效果和静止态不一样」排查时在此绕了弯路，故删除。
    //
    // 明暗档只看**全局**（2026-10-30 用户口径："过渡态只跟系统和设置里的全局，不跟播放界面的"）。
    // 它同时决定 EdgeStroke 取 MiddleDark 还是 MiddleLight，以及阴影 alpha。
    val darkTheme = com.sennagiapp.mgaide.ui.theme.rememberGlassDarkSurface()
    // 投影浓度：起步与迷你播放器**完全同档**（scale = 1），随后随 progress 淡出到 0。
    //
    // 2026-12-09 用户口径两条：「过渡态的阴影和 mini 播放器的不一样，会更深」、
    //「快到展开全屏播放界面时，阴影你应该减弱到消失，而不要一直增强」。
    //
    // 旧实现两处都反了：
    // ① 浓度按 `container.height / 54dp` 从 1 一路**放大**到 4 倍 —— 越接近全屏越重，
    //    而铺满时下面就是页面自己，一圈深投影读起来像浮在半空的卡片；
    // ② 兜底路径（无玻璃）用的是 mini 播放器 2026-11-30 就废弃的手写值
    //    `radius 10dp / alpha 0.1~0.2`，比底栏档位（alpha 0.05）重 2~4 倍。
    //
    // 现在：起步 scale = 1（与 mini 逐像素一致），progress 0 → 0.75 线性淡出到 0，
    // 最后 25% 保持 0 —— 铺满前投影已经彻底退场，不会和真实播放界面叠加出"第二圈"。
    // 量化到 0.05 一档：每帧最多变 0.05，肉眼无阶梯，重算次数也可忽略。
    val shadowAlphaStep: Float = run {
        val fade = (1f - (progress / 0.75f)).coerceIn(0f, 1f)
        kotlin.math.ceil(fade * 20f) / 20f
    }
    // 描边随 progress 淡出的透明度。玻璃路径直接把它揉进 EdgeStroke 的颜色里，
    // 不再另画一圈 —— 见下方 glassPanel 的 stroke 参数。
    //
    // 2026-12-09 用户「过渡态的描边一开始是承接不上 mini 播放器的」：
    // 此前这里自绘一圈 `drawRoundRect`（标准圆角、内缩 1dp），而填充与玻璃描边走的是
    // GlassShape 的**超椭圆**路径。27dp 这种大圆角下两条路径偏差肉眼可见 ——
    // 表现就是「填充没贴到边、外面浮着一道细线」，起手第一帧接不上 mini 播放器。
    // mini 播放器从来自绘，只用 glassPanel 的 EdgeStroke；现在两边同源。
    val borderFade = (1f - progress.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    // 把淡出揉进 EdgeStroke 自己的颜色：宽度 / bevel / 光照方向全部沿用
    // GlassEdgeStrokes 的原值（与 mini 播放器逐像素一致），只有 color 的 alpha 随
    // progress 归零。EdgeStroke 是 data class，copy 保留其余字段。
    //
    // ⚠️ 2026-12-09 用户「展开到播放界面还是能看到帧率不够稳定」：
    // `borderFade = 1f - progress` 是**连续值**，直接当 remember key 等于每帧都命中不了，
    // 于是每帧都 `copy()` 出一个新 `EdgeStroke` → `GlassPipeline.equals` 失败 →
    // miuix 的 drawBackdrop 每帧重建修饰符节点与着色器 uniforms。整段过渡 60fps 都在重建。
    //
    // 改成量化到 1/20 一档（与 [shadowAlphaStep] 同一手法）：alpha 差 0.05 在 1dp 描边上
    // 完全看不出来，而 key 的变化次数从「每帧」降到「最多 20 次」。
    val borderFadeStep = kotlin.math.ceil(borderFade * 20f) / 20f
    val strokeFaded = remember(darkTheme, borderFadeStep) {
        val base = if (darkTheme) GlassEdgeStrokes.MiddleDark else GlassEdgeStrokes.MiddleLight
        base.copy(color = base.color.copy(alpha = base.color.alpha * borderFadeStep))
    }
    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                val o = coordinates.positionInWindow()
                if (o != state.compositorOrigin) state.compositorOrigin = o
            }
            .offset { IntOffset(container.left.roundToInt(), container.top.roundToInt()) }
            .size(
                width = with(density) { container.width.coerceAtLeast(1f).toDp() },
                height = with(density) { container.height.coerceAtLeast(1f).toDp() },
            )
            // ── 投影必须画在 clip **外面** ──
            //
            // 2026-12-09 用户：「你现在这个描边是对了。但是阴影没了」。
            // 描边对了正是 smoothing = 0 的功劳，而阴影没了是这一刀的位置问题：
            //
            // 阴影本身画在轮廓**之外**（recede 到远处），而 Modifier 链上
            // **写在 clip 后面的一切都在裁剪区内**。8.6.700 把投影塞进了
            // glassPanel 的 shadow 参数，而 glassPanel 在外层 `.clip(shellShape)` 之后
            // ⇒ 影子整片落在裁剪区外，被裁得一干二净。
            //
            // Melox 的顺序正好相反（PlayerSheetRenderer.kt）：
            //   glassShadow(shape, GlassShadows.Float, alpha)   ← 最外，先画影子
            //   → clip(shape)                                    ← 再裁内容
            //   → glassSurface / drawGlassStroke(shape, …)       ← 最后画玻璃与描边
            // 影子在 clip 之前着色，自然不会被它裁掉。
            //
            // 现在照抄这个顺序：外层挂公开的 [glassShadow]（与 glassPanel 内部同一份
            // 实现、同一个 shape、同一档 GlassShadows.Float），glassPanel 的 shadow
            // 参数改传 null —— 否则两个实现会叠出第二圈。
            .then(
                if (backdrop != null && shellBlurVisible) {
                    // 玻璃路径：与底栏/迷你条同一档（MiniPlayerBarShadow = GlassShadows.Float）。
                    Modifier.glassShadow(
                        shape = shellGlassShape,
                        shadow = MiniPlayerBarShadow,
                        alpha = shadowAlphaStep,
                    )
                } else if (shadowAlphaStep <= 0f) {
                    Modifier
                } else {
                    // 兜底路径没有玻璃管线，用 dropShadow 按底栏档位换算
                    // （radius 10dp / alpha 0.05，见 MiniPlayerBarShadow 的注释）。
                    Modifier.dropShadow(
                        shape = shellShape,
                        shadow = Shadow(
                            radius = 10.dp,
                            color = Color.Black,
                            alpha = 0.05f * shadowAlphaStep,
                        ),
                    )
                }
            )
            // 裁剪：只裁**内容**，必须排在投影之后。
            //
            // 2026-11-21 用户「白色描边在圆角处显示不完整、圆角值对不上」时一度以
            // 为"外层 clip 与玻璃路径不重合"，把外层裁剪整个去掉了。那是把症状当病因 ——
            // 真正不重合的是**玻璃着色的超椭圆**与**clip 的标准圆角**。
            // smoothing = 0 之后两者是同一条曲线，外层这一刀就是纯粹的容器裁剪。
            .clip(shellShape)
            // 底色：容器在整段过渡里必须是**不透明实体**，否则迷你内容淡出时会露出列表。
            //
            // 玻璃路径由 material 承担压色，这里不能再叠（否则比 mini 播放器亮一档，
            // 2026-11-02「过渡态还是白色模糊」就是这个）。只有兜底路径需要自己铺底色。
            .then(
                if (backdrop != null && shellBlurVisible) {
                    Modifier
                } else {
                    Modifier.background(shellColor)
                }
            )
            .then(
                // 与**我们自己的 mini 播放器**逐项对齐（2026-11-21 用户澄清：
                // 「我让你对齐的是我们自己的 mini 播放器，而不是 melox 的」）。
                //
                // mini 播放器（ui/components/MiniPlayer.kt）的玻璃组合**只有一句**：
                //   glassPanel(
                //       shape    = GlassShape(capsuleRadius),
                //       style    = GlassDefaults.style(isDark),
                //       material = GlassNavigationBarDefaults.material(),
                //       stroke   = GlassEdgeStrokes.MiddleDark/MiddleLight,
                //       shadow   = MiniPlayerBarShadow,
                //       shading  = false)
                // 没有外层 clip，没有手写 dropShadow —— 这正是它描边/阴影从来不出问题的原因。
                if (backdrop != null && shellBlurVisible) {
                    Modifier.glassPanel(
                        backdrop = backdrop,
                        // ⚠️ 性能：shape 必须按 corner 值 remember 复用，不能每帧新建。
                        //
                        // 2026-11-23 用户反馈「播放界面展开时帧率抖动比较厉害」，根因就在这里：
                        //   · miuix 的 drawBackdrop(pipeline) 靠**值相等**保留 modifier 节点；
                        //   · GlassPipeline.equals 里比的是 `other.glassShape == glassShape`。
                        // 每帧 `GlassShape(...)` 一新建就是一次新的值对象比较 + 一次新的
                        // 路径缓存，整段过渡 60fps 都在重建 shape 与重算轮廓。
                        //
                        // （更正：这里原先写着「GlassShape 没有覆写 equals，比较退化成引用相等」，
                        //  经 javap 核实**不成立** —— 它覆写了 equals 且按 CornerSize 逐项比较。
                        //  但 remember 仍然必要，只是理由从"引用不等"变成"避免每帧重建"。
                        //  2026-12-09 统一形状时顺带改正，别让后来人据此做错误推断。）
                        //
                        // remember(corner) 之后：圆角只在「容器从胶囊长成整屏圆角」的少数几个
                        // 取值上变化（corner 是随 progress 插值的 Dp，取值变化远少于帧数），
                        // 其余帧复用同一实例 → pipeline 相等 → 节点保留、着色器复用。
                        //
                        // corner 是**浮点像素**、每帧连续变化，直接拿它当 key 永远不会命中，
                        // 所以先量化到 1px 整数：视觉上圆角差 1px 完全看不出来，
                        // 但 key 的变化次数从「每帧」降到「圆角真正跨过整像素的那几次」。
                        //
                        // 2026-12-09：玻璃侧用 GlassShape（glassPanel 签名写死要求）。
                        // ⚠️ 它带 smoothing = 0f —— 让玻璃着色器与上面那圈 clip 走
                        // 同一条标准圆角曲线。这是本轮唯一的实质改动，详见形状定义处。
                        shape = shellGlassShape,
                        style = GlassDefaults.style(darkTheme),
                        material = GlassNavigationBarDefaults.material(),
                        // 描边：与 mini 播放器**同一取法**（GlassEdgeStrokes.MiddleLight/Dark）。
                        //
                        // ⚠️ alpha 必须恒为 1f，不能写成 1f - progress。
                        //
                        // 2026-11-21 用户反馈「过渡态的模糊材质好像还是和 mini 播放器
                        // 的不太一样」：glassPanel 的 alpha 会同时降低**材质浓度与描边**，
                        // 之前用 1f - progress 让它一开局就往下掉，材质比 mini 播放器淡
                        // 一大截 —— 而 mini 播放器是不传 alpha（默认 1f）的。
                        //
                        // 描边需要淡出（播放界面本身没有描边，最后一帧必须消失）——
                        // 这件事在 EdgeStroke 自己的颜色里做（见下方 strokeFaded），
                        // 不再借用 alpha 这个"一降全降"的旋钮。
                        stroke = strokeFaded,
                        // ⚠️ 必须传 null —— 投影已经在外层用 [glassShadow] 画过了。
                        //
                        // 2026-12-09 用户「阴影没了」：阴影画在轮廓**外面**，
                        // 而 glassPanel 在外层 `.clip(shellShape)` 之后 —— 它画的影子
                        // 整片落在裁剪区外，被裁得一干二净。
                        // 现在投影搬到 clip 之前的外层 glassShadow，这一处必须置空，
                        // 否则两层叠加会重出一圈更黑的边。
                        shadow = null,
                        alpha = 1f,
                        shading = false,
                    )
                } else {
                    Modifier
                },
            )
            // 描边**不再自绘**。
            //
            // 2026-12-09 用户「过渡态的描边一开始是承接不上 mini 播放器的」（附图对比了
            // 过渡态与静止态的胶囊边缘）：此前这里画一圈 `drawRoundRect` —— 标准圆角、
            // 内缩 1dp、onSurface 8%。而容器填充/玻璃描边走的是 GlassShape 的**超椭圆**
            // 路径，两条路径在 27dp 大圆角处偏差肉眼可见，叠在一起就是「填充没贴到边、
            // 外面浮一道细线」。
            //
            // mini 播放器从来自绘：它只把 GlassEdgeStrokes 传给 glassPanel，那条描边
            // 由玻璃管线按 GlassShape 自己的路径画，天然贴合。过渡态现在做同一件事，
            // 淡出改由 strokeFaded 在颜色 alpha 上完成。
    ) {
        // 内容层：录制图层画在容器节点内，坐标系平移到容器左上角。
        Canvas(modifier = Modifier.fillMaxSize()) {
            withTransform({ translate(-container.left, -container.top) }) {
                drawLayered(
                    state, container, miniRect, fullRect, progress, shellColor, drawBase = false,
                )
            }
        }
    }
}

/** 分层路径：四路各走各的曲线。 */
private fun DrawScope.drawLayered(
    state: PlayerSheetTransitionState,
    container: Rect,
    miniRect: Rect,
    /** 播放界面整屏矩形（局部坐标）：整屏图层不一定铺在 (0,0)，绘制要按它的原点对齐 */
    fullRect: Rect,
    p: Float,
    shellColor: Color,
    /** false = 容器底色由外层真实节点负责（模糊材质），这里只画内容层。 */
    drawBase: Boolean = true,
) {
    //
    // ⚠️ 不要试图在这里画"录制的迷你卡片图层"来还原模糊：
    // 那张图层是给飞行层/兜底路径用的录制结果，直接缩放绘制出来是空的
    // （实测表现为容器完全透明、只剩内容浮在列表上）。
    // DrawScope 里也拿不到 backdrop 采样入口，所以容器只能用实色。
    //
    // 颜色对齐迷你条模糊材质的结果色：浅色模式偏白、深色模式偏黑，
    // 这样"迷你条 → 容器"第一帧的色差最小。
    if (drawBase) drawRect(color = shellColor)

    // 收起方向：迷你内容要换到播放界面**之上**画（见下方 drawMiniContentPart 的注释）。
    val closing = state.contentFadesAsClosing

    // ② 迷你播放器内容：随容器上移一小段（见 sharedMiniPlayerContentOffset）+ 同步淡出。
    //    位移与 alpha 一起，才是"跟随上滑然后淡出"；只有 alpha 就是原先的原地秒没。
    //    ⚠️ 这一路之所以能"跟手"，前提是合成器**从第一帧就接管**（见 [miniLayersReady]）：
    //    若等播放界面侧图层就绪才接管，这里读到的 progress 已经 0.1~0.3，alpha 早掉没了。
    fun drawMiniContentPart() {
        val miniContent = state.miniContentLayer
        if (miniContent == null || miniContent.size.width <= 0) return
        // 方向决定淡变窗口（收起要早浮现，见 [playerSheetMiniContentAlpha]）
        val alpha = playerSheetMiniContentAlpha(p, closing = closing)
        if (alpha <= 0.001f) return
        val origin = state.compositorOrigin
        val contentBounds = state.miniContentBounds.translate(-origin.x, -origin.y)
        // ⚠️ 这里**不能**在内容矩形缺失时退回 Offset.Zero —— 那正是"秒没"的写法：
        // 偏移是相对合成器画布的，零偏移 = 把整层内容画到屏幕左上角，随后被容器裁掉。
        // 缺矩形时由函数内部退回容器起点（差一个内边距，但看得见）。
        val offset = sharedMiniPlayerContentOffset(miniRect, container, contentBounds)
        miniContent.alpha = alpha
        // 2026-11-30 横屏：图层里录的像素是**布局尺寸**渲染的（recordPlayerSheetLayer
        // 挂在内层 Row 上，boundsInWindow 时代它是视觉=布局；现在 miniContentBounds
        // 已是视觉矩形）。合成器要把像素按「视觉宽 / 录制宽」缩回，否则文字/按钮
        // 按原布局尺寸铺开 —— 比视觉大一圈（用户截图「又大又偏」）。
        // 竖屏两者相等，scale = 1，此变换无感。
        val recordedW = (state.recordedSizes[PlayerSheetLayerRole.MINI_CONTENT]?.width ?: 0).toFloat()
        val visualW = contentBounds.width
        val pixelScale = if (recordedW > 0f && visualW > 0f) visualW / recordedW else 1f
        withTransform({
            translate(offset.x, offset.y)
            scale(pixelScale, pixelScale, pivot = Offset(offset.x, offset.y))
        }) {
            drawLayer(miniContent)
        }
    }

    fun drawFullParts() {
        // ③ 播放界面背景：原尺寸、只裁剪
        drawFullPart(state.fullBackgroundLayer, container, fullRect, playerSheetBackgroundAlpha(p))
        // ④ 播放界面内容
        drawFullPart(state.fullContentLayer, container, fullRect, playerSheetContentAlpha(p))
    }

    if (closing) {
        // 收起：**先画播放界面、再把迷你内容叠上去**。
        //
        // 2026-11-04 用户反馈："下拉关闭还是没有文字标题下降回来的动画，过渡态结束后标题
        // 突然出现在 mini 播放器上"。根因不是 alpha 曲线，而是**绘制顺序**：迷你内容画在
        // 播放界面背景之下，而背景在 p ≥ 0.2 是**不透明**的 —— 于是整段收起里文字一直被盖着，
        // 只剩最后 20% 的行程（先淡入、再落地）能露出来，判定"下拉"时那一甩又刚好把这段
        // 压缩到不足两帧，看起来就是落定后突然贴上。
        // 收起时把文字叠到最上层：它全程可见、真的跟着容器降回迷你条；
        // 展开方向保持原顺序 —— 那时背景正要"接管底色"，文字必须让路。
        drawFullParts()
        drawMiniContentPart()
    } else {
        drawMiniContentPart()
        drawFullParts()
    }
}

/**
 * 播放界面图层的绘制。
 *
 * 2026-11-14 用户反馈「横屏一镜到底被底部 mini 播放器影响，向上错位」：
 * 原来只按**宽度**缩放（`container.width / layerWidth`），前提是"容器宽≈整屏宽"，
 * 竖屏成立（迷你条几乎通栏，比例 0.95~1）；横屏迷你条被限到 480dp / 半个窗宽，
 * 比例只有 0.5~0.6，内容等比缩完只占容器上半部分、下半截露底色 —— 观感就是内容整体上移。
 *
 * 现在改成 **cover**（宽高比取大者、不放大）：内容始终铺满容器，容器只当"幕布"裁剪，
 * 随容器长高逐步揭示同样的画面。竖屏首个比例是 `w/lw≈0.95 > h/lh≈0.07`，
 * 取大者仍是宽度基准，逐像素与旧行为一致。
 *
 * 锚点也改成相对 [fullRect]：整屏图层不保证原点在合成器坐标 (0,0)，直接贴 container
 * 会把这段偏差 1:1 变成内容平移（竖屏 fullRect.topLeft=(0,0)，位移恒为 0）。
 */
private fun DrawScope.drawFullPart(
    layer: GraphicsLayer?,
    container: Rect,
    fullRect: Rect,
    alpha: Float,
) {
    if (layer == null || alpha <= 0.001f) return
    val layerWidth = layer.size.width
    val layerHeight = layer.size.height
    if (layerWidth <= 0 || layerHeight <= 0 || container.width <= 0f || container.height <= 0f) return
    val scale = maxOf(container.width / layerWidth, container.height / layerHeight)
        .coerceAtMost(1f)
    layer.alpha = alpha
    withTransform({
        translate(container.left - fullRect.left, container.top - fullRect.top)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        drawLayer(layer)
    }
}

/**
 * 容器投影。两层阴影与迷你播放器本体同款（核心 + 环境），随容器矩形与圆角实时变化。
 *
 * ⚠️ 两个 [Paint]（含 [android.graphics.BlurMaskFilter]）与缓存的圆角值必须在**绘制作用域之外**
 * 创建 —— 本函数每帧调用，原实现每次都新建 Paint + BlurMaskFilter，是过渡期间最密集的
 * 每帧分配源之一（BlurMaskFilter 构造本身不便宜）。圆角每帧变化，但 BlurMaskFilter 只吃
 * 模糊半径、与矩形无关，因此可以跨帧复用。
 */
private class ContainerShadowPaints {
    // Compose 1.13 起 asFrameworkPaint() 升为 error 级弃用（提示改用平台专属扩展），
    // 换等价扩展属性 nativePaint（androidx.compose.ui.graphics.nativePaint），行为一致。
    val ambient = Paint().apply {
        color = Color.Black.copy(alpha = 0.05f)
        nativePaint.maskFilter = android.graphics.BlurMaskFilter(
            12f,
            android.graphics.BlurMaskFilter.Blur.NORMAL,
        )
    }
    val core = Paint().apply {
        color = Color.Black.copy(alpha = 0.12f)
        nativePaint.maskFilter = android.graphics.BlurMaskFilter(
            6f,
            android.graphics.BlurMaskFilter.Blur.NORMAL,
        )
    }

    companion object {
        /** 在 Density 作用域内创建：BlurMaskFilter 的半径按本机密度换算成 px。 */
        fun create(density: Density): ContainerShadowPaints = with(density) {
            ContainerShadowPaints().apply {
                ambient.nativePaint.maskFilter = android.graphics.BlurMaskFilter(
                    12.dp.toPx(),
                    android.graphics.BlurMaskFilter.Blur.NORMAL,
                )
                core.nativePaint.maskFilter = android.graphics.BlurMaskFilter(
                    6.dp.toPx(),
                    android.graphics.BlurMaskFilter.Blur.NORMAL,
                )
            }
        }
    }
}

private fun DrawScope.drawContainerShadow(container: Rect, corner: Float, paints: ContainerShadowPaints) {
    drawIntoCanvas { canvas ->
        canvas.drawRoundRect(
            left = container.left,
            top = container.top + 7.dp.toPx(),
            right = container.right,
            bottom = container.bottom + 7.dp.toPx(),
            radiusX = corner,
            radiusY = corner,
            paint = paints.ambient,
        )
        canvas.drawRoundRect(
            left = container.left,
            top = container.top + 2.dp.toPx(),
            right = container.right,
            bottom = container.bottom + 2.dp.toPx(),
            radiusX = corner,
            radiusY = corner,
            paint = paints.core,
        )
    }
}

/**
 * 飞行封面层。
 *
 * 独立于容器之外（不受容器裁剪），从迷你播放器的封面矩形连续插值到播放界面的封面矩形。
 * 因为容器在长大、封面在长大、两条曲线节奏还不同，看起来就是"同一张封面被抛进了播放界面"。
 *
 * ## 为什么基准取**播放界面**那一侧
 *
 * 坐标基准取目标（大）矩形，图层整体被 graphicsLayer 缩小到迷你封面大小，随进度放大回 1。
 * 反过来（基准取迷你矩形、放大十倍）有两个代价：随封面一起缩放的阴影在起点会被放大十倍，
 * 且起点那张小图的解码分辨率直接决定终点画质。
 *
 * ## 为什么画的是**位图**而不是异步图片
 *
 * 参考实现的这一层拿的是同步位图（本地文件 + 占位图兜底），所以它敢把"接管"判据写成
 * 纯粹的对象存在性。MGAide 早先在这一层现挂一个 painter，等于把"能不能画"押在
 * "过渡开始才发起的加载"上 —— 加载没在过渡窗口内完成，整段过渡就没有封面。
 * 现在位图在**换曲时**就由 [playerSheetArtworkPreload] 取好放进状态（见
 * [PlayerSheetTransitionState.artworkBitmapPayload]），这一层只负责把它画出来。
 *
 * ## 与两侧原生封面的关系
 *
 * 挂载判据就是 [PlayerSheetTransitionState.artworkLayerActive] —— 与两侧原生封面的
 * 隐藏判据是**同一个值**。参考实现三处共用同一个表达式，理由很硬：任何一处单独放宽，
 * 都会造出"没人画封面"的空白段（要么空一块，要么两张封面重影）。
 */
@Composable
fun PlayerSheetArtworkOverlay(
    state: PlayerSheetTransitionState,
    modifier: Modifier = Modifier,
) {
    // 组合期读的全是快照状态（位图地址、当前地址、合成器接管、两侧矩形），翻转一定会重组；
    // 这里不用 GraphicsLayer.size 这类不可观察的值（那会让"读到一次 false"整段消失）。
    // 挂载判据里的 compositorActive 含 progress —— 经 derivedStateOf 收口，
    // 否则这一层会在整段过渡里逐帧重组（它的运动全在绘制阶段做，组合期一帧都不用跑）。
    val artworkActive by remember(state) {
        derivedStateOf { state.artworkLayerActive }
    }
    if (!artworkActive) return
    val bitmap = state.artworkBitmapPayload ?: return
    val context = androidx.compose.ui.platform.LocalContext.current

    val origin = state.compositorOrigin
    val source = state.overlayMiniArtworkBounds.translate(-origin.x, -origin.y)
    val target = state.overlayFullArtworkBounds.translate(-origin.x, -origin.y)
    if (!source.isUsable() || !target.isUsable()) return

    // 接管时留一条日志：过渡出问题时，"有没有接管"是第一个要回答的问题
    // （另两条日志见 playerSheetArtworkPreload 与 markRecorded）。logcat 搜 MGAidePlayerSheet。
    LaunchedEffect(state.artworkCoverUrl) {
        if (com.sennagiapp.mgaide.BuildConfig.DEBUG) {
            println(
                "MGAidePlayerSheet artwork flight mounted: " +
                    "src=${source.left.roundToInt()},${source.top.roundToInt()} " +
                    "${source.width.roundToInt()}x${source.height.roundToInt()} " +
                    "dst=${target.left.roundToInt()},${target.top.roundToInt()} " +
                    "${target.width.roundToInt()}x${target.height.roundToInt()}",
            )
        }
    }

    val density = LocalDensity.current
    // 竖屏：完全跟随 Melox 缓动路径（先向右、再向上）；横屏（平板/多窗口）：保留钳位，
    // 防止专辑图在拆分布局里飞出播放界面（2026-10-01 用户口径：仅竖屏对齐 Melox）。
    val isLandscape = LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val targetWidth = target.width.coerceAtLeast(1f)
    val targetHeight = target.height.coerceAtLeast(1f)
    // 自绘阴影：与 mini / 播放界面同一套（恒定强度）。
    // ⚠️ 这里**不能**读 state.progress：强度只按锚点取开关（见该函数 KDoc），
    // 多读一个每帧都在变的 progress，会让这一层在整段过渡里逐帧重组 ——
    // 而它的全部运动都在 graphicsLayer 里（绘制期读），组合期本来一帧都不用跑。
    val flightShadowAlpha = playerSheetArtworkShadowStrength(state.activeArtworkAnchor)
    // 圆角取"落地那一帧"的值；若还没上报（大屏首帧），退化成迷你端的圆角，不会是 0
    val flightShadowCorner = with(density) {
        val r = if (state.fullArtworkCornerRadius > 0f) {
            state.fullArtworkCornerRadius
        } else {
            state.miniArtworkCornerRadius
        }
        r.toDp()
    }
    Box(
        modifier = modifier
            .offset { IntOffset(target.left.roundToInt(), target.top.roundToInt()) }
            .size(
                width = with(density) { targetWidth.toDp() },
                height = with(density) { targetHeight.toDp() },
            )
            .graphicsLayer {
                // 竖屏：飞行帧完全跟随 sharedArtworkRect 的缓动路径
                // （水平 easeOutCubic 先走、竖直后到 —— "先向右、再向上"）。
                // 钳位会把缓动中心强行贴回线性插值的容器边，路径退化成"纯两点之间"的直线
                //（2026-10-01 用户口径：竖屏必须与 Melox 一致，不做钳位）。
                // 横屏：恢复 coerceInto 钳位，防止专辑图越出播放界面（拆分布局场景）。
                val frameRaw = sharedArtworkRect(source, target, state.progress)
                val frame = if (isLandscape) {
                    frameRaw.coerceInto(sharedContainerRect(source, target, state.progress))
                } else {
                    frameRaw
                }
                // 非有限防护：任何一环出现 NaN/Infinity 都不画这一帧（宁可不飞，不能崩）
                if (!frameRaw.isFinite()) return@graphicsLayer
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = frame.width / targetWidth
                scaleY = frame.height / targetHeight
                translationX = frame.left - target.left
                translationY = frame.top - target.top

                // 圆角按 progress 插值（与 sharedArtworkLocalCornerRadius 同源），
                // 确保飞行层最后一帧圆角与静态卡片一致。
                // 不再使用 sizeFraction：sizeFraction 基于 frame.width 增长比例，
                // 受 easeOutCubic 影响会在末帧 plateau，与静态卡片的 fullArtworkCornerRadius
                // 产生偏差，交接处肉眼可见圆角跳变。
                // 当 progress >= STILL_HIGH 时飞行层即将消隐、静态卡片显现，
                // 两端圆角必须完全相同。
                val onScreenRadius = if (state.progress >= PlayerSheetTransitionState.STILL_HIGH) {
                    state.fullArtworkCornerRadius
                } else {
                    lerpF(
                        state.miniArtworkCornerRadius,
                        state.fullArtworkCornerRadius,
                        state.progress,
                    )
                }
                val localRadius = onScreenRadius / (frame.width / targetWidth)
                    .coerceAtLeast(0.001f)
                // ── 投影：改用与 mini / 播放界面**同一个**自绘实现 ──
                //
                // 之前用 graphicsLayer 的 shadowElevation：那是 Compose 的 elevation 阴影，
                // 比自绘的 BlurMaskFilter 更紧更黑 —— 同一强度下质感也对不上，
                // 落定瞬间会有"阴影换了个人"的感觉。
                // 现在这一层的阴影由外层 modifier 的 playbackArtworkShadow 绘制（见下方 Box），
                // 这里只保留圆角裁剪，elevation 归零。
                shadowElevation = 0f
            }
            // 自绘阴影挂在图层内部，随图层一起缩放 —— 与 mini / 播放界面是同一个实现
            .playbackArtworkShadow(
                cornerRadius = flightShadowCorner,
                alpha = flightShadowAlpha,
            ),
    ) {
        // 黑胶皮肤：盘面 + 圆形封面 + 轴孔（与 VinylArtworkFrame 同一套绘制口径），
        // 落定帧与播放页真实黑胶逐像素重合；经典 = 方形封面 + 圆角裁剪（原样）
        val isVinyl = com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current ==
            com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL
        if (isVinyl) {
            // 贴图结构与组件同构：封面 + 盘贴图**整体同转**（rotationZ 提升到外层，
            // 与 VinylArtworkFrame 一致——飞行中专辑图跟着转，落定帧与两端衔接无跳变）。
            // 贴图与洞径按当前黑胶样式取，与两端真实盘同一套。
            val discStyle = LocalVinylDiscStyle.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = com.sennagiapp.mgaide.ui.player.VinylRotation.angle.value },
            ) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize(discStyle.coverFraction)
                        .align(Alignment.Center)
                        .clip(CircleShape),
                )
                // 盘贴图按飞行目标尺寸解码缓存（与组件同 helper 口径），避免大图过采样
                val discBitmap = remember(targetWidth, targetHeight, discStyle) {
                    com.sennagiapp.mgaide.ui.components.artwork.VinylDiscBitmapCacheAccess.get(
                        context, discStyle, with(density) { minOf(targetWidth, targetHeight).roundToInt() },
                    )
                }
                Image(
                    bitmap = discBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .playerSheetArtworkFrame(state, source, target),
            )
        }
    }
}

/**
 * 封面本体：只画圆角。
 *
 * 圆角必须**跟着图层一起缩放**，所以画在图层内部、并按当前缩放比折算
 *（见 [sharedArtworkLocalCornerRadius]）—— 与飞行投影的 shape 共用同一个值，
 * 影子才与封面边缘严丝合缝。
 *
 * 这条链路上投影有且只有一个来源：**飞行层自己**（见 [PlayerSheetArtworkOverlay] 的
 * graphicsLayer，强度由 [playerSheetArtworkShadowStrength] 给）。2026-09-22 用户口径
 * 「阴影能不能跟随专辑图一起动，而不是靠淡入淡出」就是把它挪到这里的：投影画在图层内部，
 * 随 scale 一起长大，终点与播放界面那张卡片的 28dp 投影逐像素相同。
 *
 * 早先"飞行层不画投影"的两条理由现在都被这一层的前置条件消掉了：
 * ① "两端真实卡片都看不见投影、飞行层凭空画一圈就是两道影子" —— 现在卡片那圈由
 *    [playerSheetCardShadowTarget] 收掉，同时飞行投影在迷你端强度为 0（迷你那圈属于**容器**，
 *    由合成器按容器矩形自己画）；
 * ② "飞行层画在容器之外、没人裁它 ⇒ 从歌词页下拉时影子漏在歌词列表上" —— 现在强度按**锚点**
 *    取开关：歌词页那张 56dp 小图没有投影，于是全程 0，压根不画（而不是靠另外的读数去收）。
 */
private fun Modifier.playerSheetArtworkFrame(
    state: PlayerSheetTransitionState,
    source: Rect,
    target: Rect,
): Modifier = this.drawWithCache {
    // 每帧复用同一 Path（rewind + add）：过渡期间这层每帧重绘，Path 只在尺寸变化
    // （drawWithCache 重建）时分配一次。之前每次绘制都新建一个 Path + RoundRect，
    // 是过渡窗口里最密集的每帧分配源之一（注释早已写明做法，这里才真正落地）。
    val clipPathCache = Path()
    onDrawWithContent {
        val progress = state.progress.coerceIn(0f, 1f)
        val frame = sharedArtworkRect(source, target, progress)
        val localRadius = sharedArtworkLocalCornerRadius(
            target = target,
            frame = frame,
            miniCornerRadius = state.miniArtworkCornerRadius,
            fullCornerRadius = state.fullArtworkCornerRadius,
            progress = progress,
        )
        clipPathCache.rewind()
        clipPathCache.addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(localRadius, localRadius),
            ),
        )
        clipPath(clipPathCache) {
            this@onDrawWithContent.drawContent()
        }
    }
}

/**
 * 展开之前就把封面按**飞行尺寸**解码好，并把位图本体交给过渡状态（另附一次缓存预热）。
 *
 * 为什么不能在这一层现挂 painter 等它加载：参考实现的封面是本地同步位图，所以它的
 * "接管"判据里根本没有"等解码"这一项；MGAide 早先把判据押在"过渡开始才挂载的 painter"上，
 * 加载没在过渡窗口内完成 → 整段过渡没有任何封面（2026-09-21 两次事故）。
 * 现在换曲时就发起、成功即把 `Bitmap` 放进状态，点开时它早已就绪 —— 判据退化成对象存在性。
 *
 * 请求本身同时预热 Coil 记忆缓存：播放界面真实封面与飞行层尺寸一致（同 [PLAYER_SHEET_ARTWORK_REQUEST_SIZE]），
 * 命中同一张位图，落地那一帧不会有解码缺口。
 *
 * 失败不写地址（判据不成立 → 飞行层不接管），只留一条日志：
 * logcat 里搜 `MGAidePlayerSheet artwork`。
 */
fun playerSheetArtworkPreload(
    context: Context,
    coverUrl: String?,
    state: PlayerSheetTransitionState?,
) {
    if (coverUrl.isNullOrBlank()) return
    context.imageLoader.enqueue(
        ImageRequest.Builder(context)
            .data(coverUrl)
            .crossfade(false)
            .size(PLAYER_SHEET_ARTWORK_REQUEST_SIZE)
            .listener(
                onSuccess = { _, result ->
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                    if (state != null && bitmap != null && !bitmap.isRecycled) {
                        // 先放位图本体、再放地址：判据读的是地址，顺序保证判据成立时位图已在。
                        state.artworkBitmapPayload = bitmap.asImageBitmap()
                        state.artworkBitmapUrl = coverUrl
                    }
                    if (com.sennagiapp.mgaide.BuildConfig.DEBUG) {
                        println(
                            "MGAidePlayerSheet artwork bitmap: " +
                                "${bitmap?.width}x${bitmap?.height} ${bitmap?.config} $coverUrl",
                        )
                    }
                },
                onError = { _, result ->
                    if (com.sennagiapp.mgaide.BuildConfig.DEBUG) {
                        println("MGAidePlayerSheet artwork decode FAILED: $coverUrl ${result.throwable}")
                    }
                },
            )
            .build(),
    )
}

/**
 * 飞行封面与播放界面真实封面的**共用解码尺寸**（px）。
 *
 * 两个数字必须一致：Coil 的记忆缓存键含尺寸，不一致就等于各解码各的，
 * 预取就白做了。三个调用点（竖屏、横屏堆叠、横屏拆分布局）统一取这一个常量。
 */
const val PLAYER_SHEET_ARTWORK_REQUEST_SIZE = 1100

/** 封面翻转动画时长（ms）：切歌时沿 Y 轴翻 180°。 */
const val ARTWORK_FLIP_DURATION_MILLIS = 440

/** 过渡态飞行封面的阴影高度（比卡片弱，与削弱后的 PLAYBACK_ARTWORK_SHADOW_BLUR_RADIUS 对齐）。 */
private val FLIGHT_ARTWORK_SHADOW_ELEVATION = 8.dp
