package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.miniplayer.MiniPlayerBarShadow
import com.sennagiapp.mgaide.ui.home.LocalMiniPlayerBottomOffset
import com.sennagiapp.mgaide.ui.home.rememberIsRailWideScreen
import com.sennagiapp.mgaide.ui.search.SearchModeEasing
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPressScale
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** 编辑底栏的下沿距屏幕底边：[MgFloatingGlassBar]（定位）与 [MgEditBottomBarContainer]（升降行程）共用。 */
@Composable
internal fun editBarBottomPadding(): Dp =
    if (rememberIsRailWideScreen()) {
        EditBarWideBottomPadding
    } else {
        LocalMiniPlayerBottomOffset.current + 4.dp
    }

/** 横屏编辑底栏的下沿距屏幕底边（对标小米相册实测 24.9dp）。 */
private val EditBarWideBottomPadding = 25.dp

/**
 * 悬浮玻璃胶囊底栏的**外壳**（照抄 MGAide `HomeTopBar.kt` 的 `MgFloatingGlassBar`）。
 *
 * 材质与主页底栏、mini 播放器同一套：采样页面内容的 [backdrop] 做 `glassPanel`，
 * 形状是全圆角胶囊，投影用 [MiniPlayerBarShadow]；拿不到背板时降级为同形状的半透明实色。
 *
 * 本地播放器版去掉了左侧栏避让（无左栏）。
 */
@Composable
internal fun MgFloatingGlassBar(
    backdrop: LayerBackdrop?,
    lightContent: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val advanced = LocalAdvancedMaterialEnabled.current
    val useGlass = backdrop != null && glassCapsuleAvailable()
    val capsuleRadius = GlassNavigationBarDefaults.Height / 2
    val capsuleModifier = if (useGlass) {
        Modifier
            .then(
                if (advanced) {
                    Modifier
                } else {
                    Modifier
                        .squircleClip(capsuleRadius)
                        .background(solidGlassFallbackColor())
                },
            )
            .glassPanel(
                backdrop = backdrop!!,
                shape = GlassShape(capsuleRadius),
                style = GlassDefaults.style(!lightContent),
                material = if (advanced) GlassNavigationBarDefaults.material() else solidGlassMaterial(solidGlassFallbackColor()),
                stroke = if (lightContent) GlassEdgeStrokes.MiddleLight else GlassEdgeStrokes.MiddleDark,
                shadow = MiniPlayerBarShadow,
                shading = false,
            )
    } else {
        Modifier
            .squircleClip(capsuleRadius)
            .background(solidGlassFallbackColor())
    }
    val bottomPadding = editBarBottomPadding()
    val isWide = rememberIsRailWideScreen()

    if (!isWide) {
        Row(
            modifier = modifier
                .padding(horizontal = BottomBarHorizontalPadding)
                .padding(bottom = bottomPadding)
                .height(GlassNavigationBarDefaults.Height)
                .then(capsuleModifier),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        return
    }

    // 横屏：宽度跟随内容、整屏居中（MGAide 是避开左侧栏后在内容区居中，这里无左栏）
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
            .height(GlassNavigationBarDefaults.Height),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(GlassNavigationBarDefaults.Height)
                .then(capsuleModifier),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** 编辑底栏条目的宽度修饰：竖屏 `weight(1f)` 均分整行；宽屏不加修饰，由条目自己按 80dp 定宽。 */
@Composable
internal fun RowScope.editBarActionWidth(): Modifier =
    if (rememberIsRailWideScreen()) Modifier else Modifier.weight(1f)

/**
 * 悬浮玻璃胶囊底栏里的**单个动作**（图标 + 小字标签），按压反馈照搬 GlassNavigationIndicator 同款。
 *
 * @param progress 非空时在图标外圈画进度环（本地播放器暂未用到，保留签名与 MGAide 一致）
 */
@Composable
internal fun MgFloatingGlassAction(
    label: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tint = if (enabled) contentColor else contentColor.copy(alpha = 0.4f)
    val isWide = rememberIsRailWideScreen()
    Box(
        modifier = modifier
            .then(if (isWide) Modifier.width(80.dp) else Modifier)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(vertical = GlassNavigationBarDefaults.IndicatorPaddingVertical),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val indicatorHeightPx = with(density) {
            (GlassNavigationBarDefaults.Height - GlassNavigationBarDefaults.IndicatorPaddingVertical * 2).toPx()
        }
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) glassPressScale(indicatorHeightPx, density.density) else 1f,
            animationSpec = if (pressed) GlassMotion.pressDown() else GlassMotion.pressUp(),
            label = "floatingBarIndicatorPress",
        )
        val indicatorFill by animateColorAsState(
            targetValue = if (pressed) GlassNavigationBarDefaults.indicatorPressedColor() else Color.Transparent,
            animationSpec = if (pressed) GlassMotion.navPressEnter() else GlassMotion.navPressExit(),
            label = "floatingBarIndicatorFill",
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(CircleShape)
                .drawBehind { drawRect(indicatorFill) },
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(GlassNavigationBarDefaults.IconSize),
            )
            Text(
                text = label,
                fontSize = with(LocalDensity.current) { GlassNavigationBarDefaults.LabelSize.toSp() },
                color = tint,
                maxLines = 1,
            )
        }
    }
}

/**
 * 编辑底栏的进出场外壳：400ms 几何（位移 + 缩放）+ 150ms 模糊，与搜索态收起 mini 播放器同一条曲线。
 *
 * @param visible 是否显示编辑底栏
 * @param modifier 外层定位（调用方 align 到底部即可）
 */
@Composable
internal fun MgEditBottomBarContainer(
    visible: Boolean,
    backdrop: LayerBackdrop?,
    lightContent: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val transition = updateTransition(visible, label = "editBottomBar")
    val exit by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 400, easing = SearchModeEasing) },
        label = "editBottomBarGeometry",
    ) { if (it) 0f else 1f }
    val blur by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = 150,
                delayMillis = if (targetState) 100 else 0,
                easing = LinearEasing,
            )
        },
        label = "editBottomBarBlur",
    ) { if (it) 0f else 1f }
    if (exit >= 0.999f) return

    val density = LocalDensity.current
    val risePx = with(density) { (GlassNavigationBarDefaults.Height + editBarBottomPadding()).toPx() }
    MgFloatingGlassBar(
        backdrop = backdrop,
        lightContent = lightContent,
        modifier = modifier
            .offset { IntOffset(0, (risePx * exit).roundToInt()) }
            .dockFadeBlur(
                progress = { exit },
                blurPx = { 50f * blur },
                scale = { 1f - 0.28f * exit },
                originY = 1f,
            ),
        content = content,
    )
}
