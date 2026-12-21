package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.ui.components.MgBottomBar
import com.sennagiapp.mgaide.ui.components.MgBottomBarItem
import com.sennagiapp.mgaide.ui.components.MgLandscapeBottomBar
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
import com.sennagiapp.mgaide.ui.components.solidGlassFallbackColor
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 竖屏底栏（全 App 唯一一份）。
 *
 * 2026-12-04 用户「底栏不进一镜到底页做得不对，让它跟着旧页面被压下去就行了，而不是自己
 * 消失不见」：它必须声明在 HomeScreen 的 **chrome 形变层**里 —— 那层按 token 录进
 * morphChromeSnapshot、冻结后不再绘制，底栏于是和整页快照一起被 0.9 缩放 + 模糊，
 * 观感是「跟着旧页被压下去」。8.6.601 用 showNavigation=false 让它凭空消失，是错的。
 *
 * mini 播放器**不**走这里：它要实时浮在二级页之上并单独下移（见 [HomeBottomControls]）。
 */
@Composable
internal fun BoxScope.HomeBottomNavigationBar(
    showNavigation: Boolean,
    items: List<MgBottomBarItem>,
    selectedId: Int,
    selectedPosition: () -> Float,
    onSelect: (Int) -> Unit,
    onSearch: () -> Unit,
    onHeightChange: (Dp) -> Unit,
    backdrop: LayerBackdrop?,
    blurColors: BlurColors?,
    navigationModifier: () -> Modifier,
) {
    if (!showNavigation) return
    MgBottomBar(
        items = items, selectedId = selectedId, selectedPosition = selectedPosition(),
        onItemClick = onSelect, modifier = navigationModifier(),
        containerColor = MiuixTheme.colorScheme.background,
        miuixBackdrop = backdrop, blurColors = blurColors, onHeightChange = onHeightChange,
        // 2026-12-11 用户「横屏切回竖屏时底栏会避让左侧的问题又出现了」：
        // GlassNavigationBar 内部会吃 displayCutout ∪ navigationBars 的**横向** inset，
        // 而本 Activity 自理 configChanges，旋转后系统可能不再重发 insets ——
        // 横屏挖孔的左侧边距就残留到竖屏，胶囊整体被推右约 46dp（mini 播放条不动，两块分叉）。
        // 该横向 padding 是库内硬编码、无开关，所以传 false 让 MgBottomBar 在外层用
        // consumeWindowInsets only(Horizontal) 屏蔽掉它；竖屏挖孔在顶部、左右无避让需求，
        // 屏蔽后左右边距只由 22dp 决定，与 mini 播放器同源。
        consumeHorizontalInsets = false,
        trailingAction = {
            // 高级材质关闭 / 低版本（< API 33，无运行时着色器）：不给采样源，GlassIconButton 内部
            // 退化为不透明填充色。fill 取全 App 统一的关闭态实色（solidGlassFallbackColor），
            // 与旁边底栏胶囊同色。低版本上开关默认仍是开，所以门要用 glassCapsuleAvailable()
            // 而不是只看开关（否则搜索钮是半透明玻璃色、底栏却是实色，两块分叉）。
            //
            // 2026-12-21 用户「搜索的话描边好像没有，阴影重过头了，要对齐 mini 播放器」：
            // GlassIconButton 默认 shadow = GlassShadows.High（offset 4/80，≈27dp），比 mini / 底栏的
            // Float 档重一大截。现在显式传 MiniPlayerBarShadow（= GlassShadows.Float，与 mini 同源），
            // 描边传 mini 玻璃路径同款 GlassEdgeStrokes.MiddleDark / MiddleLight。
            val glassAvailable = com.sennagiapp.mgaide.ui.components.glassCapsuleAvailable()
            val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
            GlassIconButton(
                onClick = onSearch,
                backdrop = backdrop.takeIf { glassAvailable },
                size = GlassNavigationBarDefaults.Height,
                fill = if (glassAvailable) GlassTopAppBarDefaults.buttonFill()
                else solidGlassFallbackColor(),
                shadow = MiniPlayerBarShadow,
                stroke = if (isDark) GlassEdgeStrokes.MiddleDark else GlassEdgeStrokes.MiddleLight,
            ) {
                Icon(
                    imageVector = MgaideIcons.Search, contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                    tint = MiuixTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp),
                )
            }
        },
    )
}

/**
 * 底栏余下的部分：横屏 [MgLandscapeBottomBar]（底栏 + mini 合一）、竖屏 mini 播放器。
 * 竖屏底栏已拆到 [HomeBottomNavigationBar]，理由见那里的注释。
 */
@Composable
internal fun BoxScope.HomeBottomControls(
    phoneLandscape: Boolean,
    showNavigation: Boolean,
    hasSong: Boolean,
    items: List<MgBottomBarItem>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
    onSearch: () -> Unit,
    backdrop: LayerBackdrop?,
    miniBackdrop: LayerBackdrop?,
    blurColors: BlurColors?,
    miniModifier: () -> Modifier,
    /** 横屏时左侧内容避让量（侧栏展开 = 连续值，收起 = 0），让底栏与页面内容同一条边距基准。 */
    contentInsetStart: Dp = 0.dp,
    /**
     * 横屏路径专用的**手势修饰符**（只含拖拽展开等交互，不含定位/边距/偏移）。
     *
     * 2026-11-30 用户「手机横屏时的mini播放器无法上滑展开，只能点击展开」：
     * 横屏走 [MgLandscapeBottomBar]，位置由它的内部布局决定，所以这里之前只传了
     * `Modifier.width(miniWidth)` —— 把 [miniModifier] 里那条 `playerSheetDragGesture`
     * 一起丢掉了，于是横屏 mini 只认点击、不认上滑。
     * 现在把「手势」与「定位」拆开：位置仍由横屏布局决定，手势由本参数注入。
     */
    miniGestureModifier: () -> Modifier = { Modifier },
    /**
     * 横屏退场的三个进度，与竖屏 mini / 底栏的 dockFadeBlur 入参一一对应，
     * 由 HomeScreen 的 glassDockProgress / glassDockBlurProgress 驱动 —— 同一条曲线。
     */
    dockProgress: () -> Float = { 0f },
    dockBlurPx: () -> Float = { 0f },
    dockScale: () -> Float = { 1f },
    miniPlayer: @Composable (Modifier, LayerBackdrop?, BlurColors?) -> Unit,
) {
    if (phoneLandscape) {
        // 2026-12-13 用户「手机横屏的底栏和 mini 播放器以及搜索按钮，在进入编辑态显示编辑底栏时
        // 请隐藏起来……那个模糊消失的动画和 mini 播放器的进入退出要一样」：
        // 原先是 `if (showNavigation) MgLandscapeBottomBar(...)` 直接增删节点 —— 硬切、没有动画。
        // 现改为常驻，由退场进度驱动缩小 + 模糊 + 淡出（与竖屏 mini 同一个 dockFadeBlur）；
        // 进度跑满后才用 alpha = 0 移出命中区（不能在动画起步时就移走，否则看不到退场过程）。
        // 完全退场后不再可点。用 derivedStateOf 只在跨过阈值时重组一次 ——
        // 退场进度是每帧变的，不能直接在组合期读它。
        val dockedAway by remember { derivedStateOf { dockProgress() >= 0.999f } }
        if (showNavigation || !dockedAway) {
            MgLandscapeBottomBar(
                items = items, selectedId = selectedId, onItemClick = onSelect,
                miniPlayer = { modifier ->
                    if (hasSong) miniPlayer(modifier.then(miniGestureModifier()), backdrop, blurColors)
                },
                onSearchClick = onSearch, backdrop = backdrop, blurColors = blurColors,
                // 完全退场后不再可点（动画过程中仍保留命中，避免手指悬空）
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(3.5f)
                    .then(if (dockedAway) Modifier.graphicsLayer { alpha = 0f } else Modifier),
                contentInsetStart = contentInsetStart,
                dockProgress = dockProgress,
                dockBlurPx = dockBlurPx,
                dockScale = dockScale,
            )
        }
        return
    }
    miniPlayer(miniModifier(), miniBackdrop, blurColors)
}
