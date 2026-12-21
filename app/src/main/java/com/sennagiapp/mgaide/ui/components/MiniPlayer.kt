package com.sennagiapp.mgaide.ui.components

import androidx.compose.ui.draw.drawWithContent
import top.yukonga.miuix.kmp.squircle.squircleClip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.foundation.interaction.MutableInteractionSource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.ui.semantics.Role
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.squircle.squircleBorder
import com.sennagiapp.mgaide.ui.home.playerControlIconTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.onSizeChanged
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBitmap
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBlend
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkDirection
import com.sennagiapp.mgaide.ui.components.artwork.PlayerArtwork
import com.sennagiapp.mgaide.ui.components.artwork.PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.Capsule
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.playerSheetPressPrewarm
import com.sennagiapp.mgaide.ui.components.playback.recordPlayerSheetLayer
import com.sennagiapp.mgaide.ui.components.playback.playerSheetMiniArtworkVisibility
import com.sennagiapp.mgaide.ui.components.playback.reportMiniPlayerArtworkGeometry
import com.sennagiapp.mgaide.ui.components.playback.reportMiniPlayerContentGeometry
import com.sennagiapp.mgaide.ui.components.playback.reportMiniPlayerSheetGeometry
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import androidx.compose.ui.graphics.luminance
import com.sennagiapp.mgaide.ui.components.BottomBarHorizontalPadding
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import com.sennagiapp.mgaide.ui.i18n.tr

// 54dp 卡片。横屏底栏（MgLandscapeBottomBar）按「容器 62dp − 卡片 54dp」算
// 卡片在盒内的居中悬空量来对齐底边，所以这里放开为 internal。
internal val MiniPlayerCardHeight = 54.dp
/**
 * 迷你播放器。
 *
 * 除了原来的播放控制，还承担「展开过渡」的素材上报 —— 这些信息只有组件自己知道
 * （卡片的真实矩形与圆角、内容区边界、封面矩形），所以由它在自己的节点上挂载上报修饰符，
 * 而不是让调用方在外部猜测。调用方只需把过渡状态与两个离屏图层传进来。
 *
 * - [sheetState] 过渡状态；为 null 时全部上报关闭，组件行为与改造前完全一致。
 * - [sheetCardLayer] 整块离屏图层（兜底路径与圆球形态使用）。
 * - [sheetContentLayer] 内容离屏图层（分层路径使用，不含外壳）。
 */
@Composable
fun MiniPlayer(
    song: MusicItem?,
    isPlaying: Boolean,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenQueue: () -> Unit = {},
    /** 相邻曲目：滑动时显示"将要切到的那首"，而不是"上一首/下一首"文字提示（Melox 同款）。 */
    previousTrack: MusicItem? = null,
    nextTrack: MusicItem? = null,
    sheetState: PlayerSheetTransitionState? = null,
    sheetCardLayer: GraphicsLayer? = null,
    sheetContentLayer: GraphicsLayer? = null,
    /** 与底栏同一套模糊材质：miuix 采样底板 + 模糊配色 */
    miuixBackdrop: LayerBackdrop? = null,
    blurColors: BlurColors? = null,
    /**
     * 卡片在 62dp 容器内的对齐（透传给内部实现）。
     * 横屏底栏传 BottomCenter 让卡片贴容器底边，与底栏/搜索共用一条底边。
     */
    cardAlignment: Alignment = Alignment.Center,
    /**
     * 覆盖容器自身的左右内边距（默认 null = 用 [BottomBarHorizontalPadding] 22dp）。
     *
     * 横屏底栏传 0.dp：那里外层已统一给 18dp 边距，内部再加 22dp 会叠成 40dp，
     * 表现为「右侧 mini + 搜索纹丝不动」（2026-11-30 用户反馈）。
     */
    horizontalPadding: Dp? = null,
    /**
     * 卡片外层的**视觉缩放比**（横屏底栏 0.78，竖屏/平板 1f）。
     *
     * 过渡态的几何上报（`boundsInWindow()`）报的是**布局** bounds，不含外层
     * graphicsLayer 缩放 —— 横屏下若不换算，过渡容器会比视觉卡片大 1/0.78 倍，
     * 表现为「过渡态 mini 比正确的又大又偏」（2026-11-30 用户截图）。
     */
) {
    val context = LocalContext.current
    // 本地优先 + 版本化本地 URI：已缓存歌曲字段更新（封面重写）后 mini 播放器要立刻换新图，
    // 直接吃 song.cover 会因为路径没变而命中 Coil 旧缓存
    val coverModel = rememberLocalFirstCover(song)
    val coverRequest = remember(coverModel) {
        ImageRequest.Builder(context)
            .data(coverModel)
            .crossfade(false)
            .size(162)
            .build()
    }

    // 整块图层由 recordPlayerSheetLayer 自动注册到过渡状态（三种迷你形态一处搞定），
    // 这里不再需要额外的 effect。
    // 外壳自身也不需要"变透明让位"：合成器接管绘制时，迷你播放器这一整块**根本不再绘制**
    // （见 recordPlayerSheetLayer 的原地绘制规则），所以外壳颜色始终按原样给，
    // 既不会与合成器的容器底色叠成两层，也不会在过渡开始那一刻闪一下透明。
    // ── 统一形态：大屏/液态玻璃也走**胶囊**分支 ──
    //
    // 之前大屏走 LiquidGlassMiniPlayer（一个 52dp 的"播放球"），与手机的胶囊
    // 是两种完全不同的东西 —— 用户在大屏上看不到"手机那一版"。
    // 现在统一成 StandardMiniPlayer：模糊材质本来就由 miuixBackdrop + blurColors 提供，
    // 所以外观与手机一致，不需要额外的玻璃球形态。
    //
    // 保留 else 分支的写法（而非删掉 if），是为了以后若要恢复玻璃球只需改这里一行。
    StandardMiniPlayer(
        song = song,
        isPlaying = isPlaying,
        coverRequest = coverRequest,
        onPreviousClick = onPreviousClick,
        onPlayPauseClick = onPlayPauseClick,
        onNextClick = onNextClick,
        onExpand = onExpand,
        modifier = modifier,
        sheetState = sheetState,
        sheetCardLayer = sheetCardLayer,
        miuixBackdrop = miuixBackdrop,
        blurColors = blurColors,
        cardAlignment = cardAlignment,
        horizontalPadding = horizontalPadding,
        sheetContentLayer = sheetContentLayer,
        previousTrack = previousTrack,
        nextTrack = nextTrack,
        onOpenQueue = onOpenQueue,
    )
}

@Composable
private fun StandardMiniPlayer(
    song: MusicItem?,
    isPlaying: Boolean,
    coverRequest: ImageRequest,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetTransitionState?,
    previousTrack: MusicItem? = null,
    nextTrack: MusicItem? = null,
    onOpenQueue: () -> Unit = {},
    sheetCardLayer: GraphicsLayer?,
    miuixBackdrop: LayerBackdrop? = null,
    blurColors: BlurColors? = null,
    sheetContentLayer: GraphicsLayer?,
    /**
     * 卡片在 62dp 容器内的对齐方式。
     *
     * 默认 [Alignment.Center]（上下各 4dp 悬空，竖屏沿用，展开手势的拖拽热区更大）。
     * 横屏底栏传 [Alignment.BottomCenter]：那里 mini 与底栏/搜索共用一条底边，
     * 卡片必须贴容器底边才能与其它块对齐 —— 而外层用 offset 补偿是设备相关的魔数
     * （2026-11-30 用户「你就没有代码型约束吗」）。
     */
    cardAlignment: Alignment = Alignment.Center,
    /**
     * 覆盖容器自身的左右内边距（默认 null = 用 [BottomBarHorizontalPadding] 22dp）。
     * 横屏传 0.dp：外层已统一给 18dp，内部再加 22dp 会叠成 40dp。
     */
    horizontalPadding: Dp? = null,
    /**
     * 卡片外层的**视觉缩放比**（横屏底栏 0.78，竖屏/平板 1f）。
     *
     * 过渡态的几何上报（`boundsInWindow()`）报的是**布局** bounds，不含外层
     * graphicsLayer 缩放 —— 横屏下若不换算，过渡容器会比视觉卡片大 1/0.78 倍，
     * 表现为「过渡态 mini 比正确的又大又偏」（2026-11-30 用户截图）。
     */
) {
    val density = LocalDensity.current
    // 卡片本体：几何与整块图层都挂在这里，bounds 与图层尺寸才同源（不含外层阴影留白）。
    val cardSheetModifier = if (sheetState == null) {
        Modifier
    } else {
        Modifier
            .reportMiniPlayerSheetGeometry(sheetState, with(density) { MiniPlayerCardHeight.toPx() / 2f })
            .then(
                if (sheetCardLayer != null) {
                    Modifier.recordPlayerSheetLayer(
                        state = sheetState,
                        layer = sheetCardLayer,
                        role = PlayerSheetLayerRole.MINI_CARD,
                    )
                } else {
                    Modifier
                },
            )
    }
    // 这里不要挂 .height()：卡片高度由下方 .height(MiniPlayerCardHeight) 决定，
    // 再叠一个固定高度会和它冲突（此前遗留的 62dp 会把卡片撑高）。
    Box(
        modifier = modifier
            // 左右边距必须与底栏一致。
            //
            // 2026-11-21 用户反馈「左右边距也是没对齐底栏的」：此前这里是 10dp，
            // 而底栏是 BottomBarHorizontalPadding，两块浮层左右各差 6dp，
            // 截图实测 mini 左缘 x≈34、底栏左缘 x≈52，肉眼一眼就能看出没对齐。
            // 与底栏共用同一个常量（当前 22dp），两块浮层的左右边距永远一致。
            //
            // 2026-11-30 横屏例外：那里外层容器已统一给 18dp 边距，
            // 内部再加 22dp 会叠成 40dp（右侧「纹丝不动」的根因），
            // 所以由调用方传 horizontalPadding = 0.dp 归零。
            .padding(horizontal = horizontalPadding ?: BottomBarHorizontalPadding)
            // 54dp 卡片 + 上下各 4dp 留白 = 62dp。
            //
            // 之前是 84.dp（54dp 卡片 + 30dp 留白），比 Melox 的 68dp 容器还厚，
            // 视觉上 mini 播放器显得又高又空（2026-11-21 用户对比截图：
            // MGAide 的 mini 高 169px，Melox 只有 111px）。
            .height(62.dp)
            // 展开预热：手指按下（未松手）就提前组合播放界面，把首帧开销挪出动画
            .playerSheetPressPrewarm(sheetState)
    ) {
        // 与底栏**同一套**玻璃面板：SDK33+ 且拿到 backdrop 时走 glassPanel，
        // 低版本 / 无 backdrop 降级成自绘实色容器。
        //
        // 高级材质开关只决定**垫底**，不决定形态（2026-12-13 用户「底栏没必要变回连底，
        // 直接从模糊变成实色就行了」，mini 同理）：关闭时仍走 glassPanel 画胶囊 ——
        // 圆角 / 描边 / 投影与底栏走同一条渲染路径，两块浮层并排时才对得齐；
        // 只是在它下面多垫一层实色（原因见下方 glassPanel 处的注释）。
        val advancedMaterial = LocalAdvancedMaterialEnabled.current
        // 低版本 / 关闭高级材质走同一条实色路径（见 glassCapsuleAvailable）。
        val useGlass = miuixBackdrop != null && glassCapsuleAvailable()
        // 低版本自绘分支的底色：与玻璃路径的实色同一档，不再用 surface（见 solidGlassFallbackColor）。
        val fallbackBarColor = solidGlassFallbackColor()
        // ⚠️ 圆角统一用半高（胶囊的真实半径）。之前写 100.dp：Card 会把它 clamp 成 27dp，
        // 但 squircleBorder 按 100dp 画路径 → 直边完全落在卡片外、只有四个角露出一点点，
        // 看起来就是"描边没加成功/没对齐"。
        val capsuleRadius = MiniPlayerCardHeight / 2
        // 与 HomeScreen 同口径：按主题背景亮度判定，不用 isSystemInDarkTheme
        // （用户在应用内强制深/浅色时前者不跟随）。
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        val surfaceShape = RoundedCornerShape(capsuleRadius)
        // drawWithContent 不是 @Composable，颜色先取好
        val fallbackBorderColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(MiniPlayerCardHeight)
                .align(cardAlignment)
                // 描边交给 glassPanel 的 stroke 参数（= 底栏用的
                // GlassNavigationBarDefaults.stroke()）。
                //
                // 2026-11-21 用户反馈「描边错的」：此前这里用 drawWithContent 自绘了
                // 一圈 1dp、onSurface 8% 的圆角矩形，而底栏用的是 miuix-glass 的
                // EdgeStroke（带 bevel 与光照方向的边缘描边）。两者粗细、颜色、
                // 渐变都不一样，所以两块浮层的描边对不上。
                //
                // 现在删掉自绘那圈，玻璃路径只留 glassPanel 的 stroke；
                // 低版本降级路径（无玻璃组件）仍画一圈细边，保持轮廓可辨。
                .then(
                    if (useGlass) {
                        Modifier
                    } else {
                        Modifier.drawWithContent {
                            drawContent()
                            val stroke = 1.dp.toPx()
                            val inset = stroke / 2f
                            drawRoundRect(
                                color = fallbackBorderColor,
                                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                                size = androidx.compose.ui.geometry.Size(
                                    width = (size.width - stroke).coerceAtLeast(0f),
                                    height = (size.height - stroke).coerceAtLeast(0f),
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    (capsuleRadius.toPx() - inset).coerceAtLeast(0f),
                                ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            )
                        }
                    }
                )
                .then(cardSheetModifier)
                // 与底栏**完全同一套玻璃 + 同一档投影**。
                //
                // 2026-11-30 用户「mini播放器的阴影比底栏重的多，能不能同步从底栏的阴影」：
                // 这里原先手写 dropShadow(radius=10.dp, alpha=isDark?0.2:0.1)，
                // 而底栏 GlassNavigationBar 用的是 miuix 默认 GlassShadows.Float
                // （alpha 仅 0.05）。手写那份 alpha 是底栏的 2~4 倍，所以观感更重。
                //
                // 现在不再自己画阴影，而是把**底栏同一个档位**通过 glassPanel 的
                // shadow 参数传进去 —— 走同一条渲染路径，才能真正"与底栏一致"
                // （dropShadow 与 glassPanel 的 shadow 是两套实现，只抄数值也对不齐）。
                // 手机竖屏、手机横屏、平板三种形态都经过这一处，因此一次改全。
                .then(
                    if (useGlass) {
                        Modifier
                            // 高级材质关闭：在玻璃面板**下面**垫一层同形状实色。
                            // 不能靠换材质解决 —— miuix 的颜色混合着色器只改 RGB、不改 alpha
                            // （末行 `return half4(d * a, src.a)`），且背板像素 alpha 为 0 时
                            // 直接原样返回；关闭态页面不录背板，采到的就是全透明，
                            // 三层材质给成实色也画不出任何东西（2026-12-13「只剩描边」的真正根因）。
                            // 垫底放在 glassPanel 之前：描边 / 投影仍由 glassPanel 画，形态与开启态一致。
                            .then(
                                if (advancedMaterial) {
                                    Modifier
                                } else {
                                    Modifier
                                        .squircleClip(capsuleRadius)
                                        .background(solidGlassFallbackColor())
                                }
                            )
                            .glassPanel(
                                backdrop = miuixBackdrop!!,
                                shape = GlassShape(capsuleRadius),
                                style = GlassDefaults.style(isDark),
                                // 高级材质关闭：材质换成不透明实色（与底栏同一个函数、同一个颜色）。
                                // 只垫底不够 —— 上面的磨砂材质层会盖在垫底之上，看到的仍是模糊。
                                material = if (advancedMaterial) {
                                    GlassNavigationBarDefaults.material()
                                } else {
                                    solidGlassMaterial(solidGlassFallbackColor())
                                },
                                stroke = if (isDark) {
                                    GlassEdgeStrokes.MiddleDark
                                } else {
                                    GlassEdgeStrokes.MiddleLight
                                },
                                // ⭐ 与底栏同档投影（底栏未显式传 shadow，即用这个默认值）
                                shadow = MiniPlayerBarShadow,
                                shading = false,
                            )
                    } else {
                        Modifier
                            .squircleClip(capsuleRadius)
                            .background(fallbackBarColor)
                    },
                )
                // 卡片本身不要按压指示（用户：会漏出安卓原生 ripple）
                .clickable(
                    enabled = song != null,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onExpand,
                )
                .padding(8.dp),
        ) {
            MiniPlayerContent(
                song = song,
                isPlaying = isPlaying,
                onPreviousClick = onPreviousClick,
                onPlayPauseClick = onPlayPauseClick,
                onNextClick = onNextClick,
                previousTrack = previousTrack,
                nextTrack = nextTrack,
                onOpenQueue = onOpenQueue,
                sheetState = sheetState,
                sheetContentLayer = sheetContentLayer,
                    )
        }
    }
}

/**
 * 封面节点的过渡挂载：上报矩形与圆角 + 在飞行封面层接管时隐藏原生封面。
 *
 * [cornerRadiusPx] 必须由调用点给：胶囊封面是 12dp 圆角，液态玻璃球 / 首页播放球是正圆，
 * 三者共用同一段飞行代码，硬编码任何一个都会让另外两种形态起手时形状对不上。
 *
 * 可见性刻意放在绘制阶段读：接管状态每次过渡只翻转两次，但放组合期会连带重置
 * 封面节点的图片加载状态，绘制期读取则完全无副作用。
 */
private fun artworkSheetModifier(
    state: PlayerSheetTransitionState?,
    cornerRadiusPx: Float,
): Modifier = if (state == null) {
    Modifier
} else {
    Modifier
        .reportMiniPlayerArtworkGeometry(state, cornerRadiusPx)
        .playerSheetMiniArtworkVisibility(state)
}

@Composable
private fun MiniPlayerContent(
    song: MusicItem?,
    isPlaying: Boolean,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    previousTrack: MusicItem? = null,
    nextTrack: MusicItem? = null,
    onOpenQueue: () -> Unit,
    sheetState: PlayerSheetTransitionState? = null,
    sheetContentLayer: GraphicsLayer? = null,
) {
    val density = LocalDensity.current
    val contentSheetModifier = if (sheetState == null || sheetContentLayer == null) {
        Modifier
    } else {
        Modifier
            .reportMiniPlayerContentGeometry(sheetState)
            .recordPlayerSheetLayer(sheetState, sheetContentLayer, PlayerSheetLayerRole.MINI_CONTENT)
    }

    // ── 尺寸/间距全部对齐 Melox（NORMAL 样式）──
    //
    //   卡片高 68dp → 封面 = 高 - 20 = 48dp，圆角 7dp
    //   封面左距 10dp，封面↔文字 6dp，右侧内边距 10dp
    //   播放键 22dp 图标 / 队列键 24dp 图标，播放键左移 6dp（Melox 的视觉居中补偿）
    // 切歌方向：与播放界面共用 ArtworkDirectionState（+1 下一首 / -1 上一首）
    val artDirection = rememberArtworkDirection(song?.identityKey())
    val artworkSize = MiniPlayerCardHeight - 20.dp
    val artworkCorner = 7.dp
    // 黑胶（圆形唱片）左留白对齐上下留白（2026-10-31 用户反馈"左边距大于上下边距，没有对等"）：
    // 竖直留白 = 卡片 padding 8 + (38 内容高 - 34 封面)/2 = 10dp（到卡片边缘）；
    // 经典封面左距 = 8 + 10 = 18dp。黑胶时封面左距收到 2dp，总左留白 = 10dp 与上下对等。
    val isVinylSkin = com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current ==
        com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL
    val artworkStartPadding = if (isVinylSkin) 2.dp else 10.dp
    val artworkMetadataSpacing = 6.dp
    val endPadding = 10.dp
    val playPauseIconSize = 22.dp
    val controlIconSize = 24.dp

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = artworkStartPadding, end = endPadding)
            .then(contentSheetModifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── 封面：与播放界面**同一套**翻转实现（ArtworkBlend / rememberArtworkBlend）──
        //
        // 不再自绘 graphicsLayer 旋转：直接走 Melox 移植过来的 PlayerArtwork + ArtworkBlend，
        // 这样翻转曲线、方向语义（+1 下一首 / -1 上一首）、时序都与播放界面完全一致，
        // 以后改一处两边一起变。
        // 解码尺寸只需要盖住**显示尺寸**（34dp，xxhdpi 下约 102px）：512 是播放界面大封面的量级，
        // 用在胶囊里等于每首歌多解一份 4 倍大的位图，白占内存、白占 GPU 纹理上传。
        // 展开过渡用的封面**不走这里** —— 飞行层读的是 playerSheetArtworkPreload 预取的
        // PLAYER_SHEET_ARTWORK_REQUEST_SIZE 那一份（见 NavGraph），两者互不影响。
        val artworkBitmap = rememberArtworkBitmap(song = song, imageSize = 320)
        val artworkBlend = rememberArtworkBlend(
            targetBitmap = artworkBitmap,
            animate = true,
            durationMillis = PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS,
            contentKey = song?.identityKey(),
            transitionDirection = artDirection.direction,
            flipAnimationEnabled = true,
            targetReady = artworkBitmap != null,
        )
        // 黑胶皮肤：mini 封面为圆形，上报圆角 = 半径（飞行层圆↔圆插值）
        val miniArtworkCornerPx = with(density) {
            if (com.sennagiapp.mgaide.ui.player.LocalPlayerSkin.current ==
                com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL
            ) (artworkSize / 2).toPx() else artworkCorner.toPx()
        }
        Box(
            modifier = Modifier
                .size(artworkSize)
                .then(artworkSheetModifier(sheetState, miniArtworkCornerPx)),
        ) {
            PlayerArtwork(
                size = artworkSize,
                artworkPadding = { 0.dp },
                artworkBlend = artworkBlend,
                cornerRadius = artworkCorner,
                sharedArtworkVisible = true,
                onArtworkGeometryChanged = { _, _ -> },
            )
        }
        Spacer(modifier = Modifier.width(artworkMetadataSpacing))

        // 元数据区：左右滑动切上一首/下一首（Melox SwipeableMetadata 同款交互）
        SwipeableMiniMetadata(
            song = song,
            sheetState = sheetState,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            // ⚠️ 必须在这里包一层：先置方向再切歌。
            // 直接传裸回调会让 direction 恒为 0 → 上一首/下一首翻出来是同一个方向。
            onPreviousClick = { artDirection.previous(onPreviousClick) },
            onNextClick = { artDirection.next(onNextClick) },
        )

        Spacer(modifier = Modifier.width(6.dp))
        if (song != null) {
            // 播放队列（2026-10-30 用户要求与播放键互换位置：队列在左、播放键靠右成为末位）
            // 24dp 图标；「视觉居中补偿」的 -6dp 左移随位置转移给队列键（贴文字侧让出呼吸位）
            val queueInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .offset(x = (-6).dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .pressable(
                        interactionSource = queueInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
                    )
                    .clickable(
                        interactionSource = queueInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenQueue
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(
                        com.sennagiapp.mgaide.ui.theme.AppIcons.ResId_Playlist
                    ),
                    contentDescription = tr("播放队列", ja = "再生キュー", en = "Queue", hk = "播放隊列"),
                    modifier = Modifier.size(controlIconSize),
                )
            }

            // 播放/暂停：22dp 图标（末位；进度环绕已于 2026-10-31 移除）
            val playPauseInteraction = remember { MutableInteractionSource() }
            // 乐观更新（与播放界面同口径）：点击帧图标立即切换，不等 isPlaying binder 回流
            var optimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(isPlaying) {
                if (isPlaying == optimisticPlaying) optimisticPlaying = null
            }
            LaunchedEffect(optimisticPlaying) {
                if (optimisticPlaying != null) {
                    kotlinx.coroutines.delay(600)
                    optimisticPlaying = null
                }
            }
            val displayPlaying = optimisticPlaying ?: isPlaying
            // 进度环绕已按 2026-10-31 用户口径移除（保留按钮互换与队列键的 -6dp 补偿）
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .pressable(
                        interactionSource = playPauseInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
                    )
                    .clickable(
                        interactionSource = playPauseInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            optimisticPlaying = !(displayPlaying)
                            onPlayPauseClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 图标切换动画与播放界面 / 参考项目 Melox 同款：交错过渡
                //（旧图标先缩掉、新图标延迟 130ms 再长出来），不再是无延迟快速交叉
                androidx.compose.animation.AnimatedContent(
                    targetState = displayPlaying,
                    transitionSpec = { playerControlIconTransition() },
                    label = "miniPlayPauseIcon",
                ) { playing ->
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(
                            if (playing) {
                                com.sennagiapp.mgaide.R.drawable.mg_ic_player_pause
                            } else {
                                com.sennagiapp.mgaide.R.drawable.mg_ic_player_play
                            }
                        ),
                        contentDescription = if (playing) tr("暂停", ja = "一時停止", en = "Pause", hk = "暫停") else tr("播放", ja = "再生", en = "Play", hk = "播放"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(playPauseIconSize),
                    )
                }
            }
        }
    }
}

/** 元数据区滑动切歌的提交阈值：内容宽度的 35%（与 Melox 的手感一致，拖过三分之一即提交）。 */
private val MiniSwipeCommitFraction = 0.35f
/** 滑动回弹动画时长（Melox 同款 160ms）。 */
private const val MiniSwipeReturnMillis = 160
/** 边缘提示遮罩宽度（dp）——左端窄带，配合内容 6dp 左缩进，静止时歌名起笔不被削。 */
private val MiniSwipeEdgeMaskWidth = 4.dp
/** 右端淡化带宽度（dp）：歌名/艺术家超出被裁时在这里柔和淡出（用户口径：去省略号改淡化、不滚动）。 */
private val MiniMetadataFadeWidth = 22.dp

/**
 * 元数据区的横向拖拽（滑动切歌），带「竖向让位」判定。
 *
 * 为什么不用 detectHorizontalDragGestures：它只量横向累计位移，不看纵向分量，也不管
 * 父层是不是已经在做竖向手势。mini 上的「上滑展开」由外层父节点识别 —— 用户在歌名区域
 * 上滑时手指顺带漂移几十像素，横向位移越过 touch slop 后子层就抢先 consume，父层的
 * 竖向拖拽随即收到 cancel、progress 弹回 0，观感正是「上滑到中途像断触一样缩回去」
 *（2026-11-16 反馈）。
 *
 * 所以接管条件收紧成两条：
 *  1. 横向累计位移越过 slop 且**压过纵向**（|dx| > |dy|）；斜着往上滑一律让给展开；
 *  2. 父层的展开拖拽已经开始（[canStart]）就不再接管。
 * 纵向先越过 slop 则整段手势直接放弃，不 consume 任何事件。
 */
private suspend fun PointerInputScope.detectMiniMetadataHorizontalDrag(
    canStart: () -> Boolean,
    onDragStart: () -> Unit,
    onHorizontalDrag: (PointerInputChange, Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val touchSlop = viewConfiguration.touchSlop
        var startChange: PointerInputChange? = null
        while (startChange == null) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (change.changedToUpIgnoreConsumed() || change.isConsumed) break
            val totalX = change.position.x - down.position.x
            val totalY = change.position.y - down.position.y
            // 纵向已成规模：这是上滑展开，不是切歌
            if (abs(totalY) > touchSlop && abs(totalY) >= abs(totalX)) break
            if (abs(totalX) > touchSlop) {
                if (!canStart()) break
                startChange = change
            }
        }
        val start = startChange ?: return@awaitEachGesture
        start.consume()
        onDragStart()
        var cancelled = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == start.id }
            if (change == null || change.isConsumed) {
                cancelled = true
                break
            }
            if (change.changedToUpIgnoreConsumed()) break
            val dx = change.positionChange().x
            change.consume()
            onHorizontalDrag(change, dx)
        }
        if (cancelled) onDragCancel() else onDragEnd()
    }
}

/**
 * 迷你播放器元数据区：左右滑动切上一首/下一首（移植 Melox SwipeableMetadata）。
 *
 * - 向右滑 = 上一首，向左滑 = 下一首；拖动时内容整体跟随手指位移；
 * - 越过提交阈值（内容宽 35%）触发一次触觉反馈，松手提交切歌并 crossfade 回弹；
 * - 拖动方向的对侧渐显「上一首 / 下一首」提示标签。
 */
@Composable
private fun SwipeableMiniMetadata(
    song: MusicItem?,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    previousTrack: MusicItem? = null,
    nextTrack: MusicItem? = null,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetTransitionState? = null,
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var horizontalOffset by remember { mutableFloatStateOf(0f) }
    var thresholdHapticDirection by remember { mutableIntStateOf(0) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var contentWidth by remember { mutableFloatStateOf(1f) }

    // crossfade：切换提交时旧元数据淡出、新元数据淡入
    var visibleSong by remember { mutableStateOf(song) }
    var outgoingSong by remember { mutableStateOf<MusicItem?>(null) }
    var crossfadeProgress by remember { mutableFloatStateOf(1f) }
    var expectedSwipeKey by remember { mutableStateOf<String?>(null) }

    val identity = song?.stableKey()
    val commitThreshold = (contentWidth * MiniSwipeCommitFraction).coerceAtLeast(1f)
    val swipeProgress = (abs(horizontalOffset) / commitThreshold).coerceIn(0f, 1f)
    // 提示内容：向右滑显示"上一首"那首的真实歌名，向左滑显示"下一首"那首（Melox 同款）
    val swipeLabel = when {
        horizontalOffset > 0f -> previousTrack?.title ?: tr("上一首", ja = "前の曲", en = "Previous", hk = "上一首")
        horizontalOffset < 0f -> nextTrack?.title ?: tr("下一首", ja = "次の曲", en = "Next", hk = "下一首")
        else -> ""
    }
    LaunchedEffect(identity) {
        if (expectedSwipeKey != null && identity == expectedSwipeKey) {
            expectedSwipeKey = null
            return@LaunchedEffect
        }
        if (song == visibleSong) return@LaunchedEffect
        settleJob?.cancel()
        horizontalOffset = 0f
        outgoingSong = visibleSong
        visibleSong = song
        val animation = Animatable(0f)
        animation.animateTo(1f, tween(MiniSwipeReturnMillis)) {
            crossfadeProgress = value
        }
        crossfadeProgress = 1f
        outgoingSong = null
    }

    Box(
        modifier = modifier
            .onSizeChanged { contentWidth = it.width.toFloat().coerceAtLeast(1f) }
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // 两端渐隐遮罩：内容贴边滑出时柔和淡出，不生硬裁切。
                // 左端窄（滑动提示带）；右端宽 —— 歌名/艺术家超出宽度后在此柔和淡出
                //（已去省略号，文字直达右缘被裁，窄带看不出来）。
                val leftFraction = (MiniSwipeEdgeMaskWidth.toPx() / size.width.coerceAtLeast(1f))
                    .coerceIn(0f, 0.18f)
                val rightFraction = (MiniMetadataFadeWidth.toPx() / size.width.coerceAtLeast(1f))
                    .coerceIn(0f, 0.4f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        leftFraction to Color.Black,
                        1f - rightFraction to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            .pointerInput(identity, contentWidth) {
                if (song == null) return@pointerInput
                detectMiniMetadataHorizontalDrag(
                    // 外层「上滑展开」的拖拽一旦开始，横滑切歌就不再接管
                    canStart = { sheetState?.isDragging != true },
                    onDragStart = {
                        settleJob?.cancel()
                        thresholdHapticDirection = 0
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val updatedOffset = (horizontalOffset + dragAmount).coerceIn(-contentWidth, contentWidth)
                        horizontalOffset = updatedOffset
                        // 首次越过阈值方向的触发触觉反馈（同方向只触发一次）
                        val direction = when {
                            updatedOffset >= commitThreshold -> 1
                            updatedOffset <= -commitThreshold -> -1
                            else -> 0
                        }
                        if (direction != 0 && thresholdHapticDirection != direction) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        }
                        thresholdHapticDirection = direction
                    },
                    onDragEnd = {
                        val startOffset = horizontalOffset
                        val commits = abs(startOffset) >= commitThreshold
                        val targetSong = if (startOffset > 0f) null else null // 占位：真实目标由切歌回调上屏
                        if (commits) {
                            // 先做 crossfade 预备：旧元数据淡出；新元数据等播放器上屏后经 LaunchedEffect 交叉
                            outgoingSong = visibleSong
                            crossfadeProgress = 0f
                        }
                        settleJob = scope.launch {
                            if (commits) {
                                // 方向与播放界面同源：向右滑 = 上一首(-1)，向左滑 = 下一首(+1)
                                // 方向由调用点负责：MiniPlayerContent 里已把回调包成 artDirection.previous/next
                                if (startOffset > 0f) onPreviousClick() else onNextClick()
                            }
                            val animation = androidx.compose.animation.core.Animatable(startOffset)
                            animation.animateTo(0f, tween(MiniSwipeReturnMillis)) {
                                horizontalOffset = value
                            }
                            horizontalOffset = 0f
                        }
                        thresholdHapticDirection = 0
                    },
                    onDragCancel = {
                        thresholdHapticDirection = 0
                        settleJob = scope.launch {
                            Animatable(horizontalOffset).animateTo(0f, tween(MiniSwipeReturnMillis)) {
                                horizontalOffset = value
                            }
                        }
                    },
                )
            },
    ) {
        if (swipeLabel.isNotEmpty()) {
            // 标签跟着内容一起位移（Melox 同款）：向右滑时它贴在内容左侧 12dp 处、
            // 向左滑时贴在右侧 12dp 处，随拖拽同步进出，而不是原地淡出。
            var labelWidthPx by remember { mutableStateOf(0f) }
            val labelSpacingPx = with(density) { 12.dp.toPx() }
            Text(
                text = swipeLabel,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(if (horizontalOffset > 0f) Alignment.CenterStart else Alignment.CenterEnd)
                    .onSizeChanged { labelWidthPx = it.width.toFloat() }
                    .graphicsLayer {
                        alpha = swipeProgress
                        translationX = if (horizontalOffset > 0f) {
                            horizontalOffset - labelWidthPx - labelSpacingPx
                        } else {
                            horizontalOffset + labelWidthPx + labelSpacingPx
                        }
                    },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // 左端让出渐隐遮罩带：静止时歌名不被边缘淡化削掉一截
                .padding(start = 6.dp)
                .graphicsLayer { translationX = horizontalOffset },
        ) {
            outgoingSong?.let { out ->
                MiniMetadataColumn(song = out, alpha = 1f - crossfadeProgress)
            }
            MiniMetadataColumn(
                song = visibleSong,
                alpha = if (outgoingSong == null) 1f else crossfadeProgress,
            )
        }
    }
}

@Composable
private fun MiniMetadataColumn(song: MusicItem?, alpha: Float) {
    Column(
        modifier = Modifier.graphicsLayer { this.alpha = alpha },
    ) {
        // 标题：Melox 用 body1（主信息），不加粗
        // 歌手：footnote1（次级信息），颜色降一档
        // ⚠️ 不用省略号（用户口径 2026-10-24）：文字直达右缘被 Clip，由外层容器
        // 的右端淡化带柔和收尾；刻意**不挂 marquee**——mini 上不滚动。
        Text(
            text = song?.title ?: tr("暂未播放", ja = "再生していません", en = "Nothing playing", hk = "暫未播放"),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Clip
        )
        Text(
            text = song?.artist ?: "—",
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            overflow = TextOverflow.Clip
        )
    }
}
