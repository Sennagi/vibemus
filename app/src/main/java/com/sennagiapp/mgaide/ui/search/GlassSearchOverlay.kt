// 移植自 miuix 0.9.5 官方 example：
//   example/shared/src/commonMain/kotlin/GlassSearchOverlay.kt（Apache-2.0）
//
// 改动点（相对官方）：
//  1. 去掉 `utils.LocalAppPageInsets` 依赖，改用系统 WindowInsets.statusBars；
//  2. `MiuixIcons.Glass.Search/Close` 取本地副本（见 GlassSearchIcons.kt），
//     不引 `miuix-glass-icons` 整套 8.6MB；
//  3. 包名改为 MGAide，函数名保留 GlassSearchOverlay 便于与上游对照。
//  4. 大屏左侧栏避让：展开态整列右移（LocalRailContentInset）；
//     折叠成左上角悬浮药丸时，搜索框整行下移让出药丸（2026-12-14 用户「检测到左侧栏
//     变成折叠的顶栏后需要下移让位」）。

package com.sennagiapp.mgaide.ui.search

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.sennagiapp.mgaide.ui.home.LocalRailState
import com.sennagiapp.mgaide.ui.home.rememberIsPhoneLandscapeLive
import com.sennagiapp.mgaide.ui.home.rememberIsWideUi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import com.sennagiapp.mgaide.ui.i18n.tr

private const val SEARCH_TOP_BAR_BLUR_RADIUS = 50f

/**
 * 把 1 秒的弹簧运动压进 400ms 的搜索转场。
 *
 * 官方注释原文："Map one second of spring motion onto the 400ms search transition."
 * 这是一条**接近临界阻尼**（阻尼 0.98）的欠阻尼弹簧解析解，没有回弹过冲 ——
 * 起步快、末尾极轻地收敛，这是这个转场「高级感」的真正来源，
 * 不是常见的 FastOutSlowIn。
 */
internal val SearchModeEasing: Easing = run {
    val omega = 2.0 * PI / 0.75f
    val stiffness = (omega * omega).toFloat()
    val damping = (0.98f * 2.0 * omega).toFloat()
    val decay = -damping / 2f
    val frequency = sqrt(-(damping.toDouble() * damping - stiffness.toDouble() * 4)).toFloat() / 2f
    val sineCoefficient = decay / frequency
    Easing { fraction ->
        (
            1.0 + exp((decay * fraction).toDouble()) *
                (-cos((frequency * fraction).toDouble()) + sineCoefficient * sin((frequency * fraction).toDouble()))
            ).toFloat()
    }
}

/**
 * 玻璃搜索浮层（miuix 0.9.5 官方 example 移植）。
 *
 * 进入搜索时**整页覆盖**，而不是在原顶栏下面追加一行：搜索框从状态栏位置落下，
 * 右侧圆形取消钮从 66dp 外滑入并放大、同时从 50px 模糊收敛到清晰。
 *
 * [expanded] 为 false 时整页卸载；官方保留了退出动画所需的组合（`active`），
 * 这样取消按钮可以反向播放。
 *
 * @param onDismissRequest 取消/返回时回调
 * @param label 空查询时的占位文案
 * @param content 展开后的结果内容，参数为当前查询词
 */
@Composable
internal fun GlassSearchOverlay(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    label: String = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
    // 查询词由调用方持有：点搜索记录要能把词填进框里，提交/点结果要能记历史。
    query: String,
    onQueryChange: (String) -> Unit,
    onQuerySubmit: (String) -> Unit = {},
    content: @Composable ColumnScope.(String) -> Unit = {},
) {
    val transition = updateTransition(expanded, label = "glassSearch")
    val progress = transition.animateFloat(
        transitionSpec = { tween(400, easing = SearchModeEasing) },
        label = "glassSearchGeometry",
    ) { if (it) 1f else 0f }
    val cancelAlpha = transition.animateFloat(
        transitionSpec = { tween(150, delayMillis = if (targetState) 100 else 0, easing = LinearEasing) },
        label = "glassSearchCancelMaterial",
    ) { if (it) 1f else 0f }

    // 2026-11-26 用户「搜索页的内容（就是指搜索记录、搜索设置这些在"正文"的内容）也要有上升动画，
    // 速率和路径和外面的内容上升淡出的要一致」：
    //
    // 「外面的内容」指首页内容区进搜索态时的那条动画（HomeScreen 的 glassContentShift）：
    //   translationY = -40dp * 进度，tween(220, FastOutSlowInEasing)；
    //   alpha        = rememberGlassSearchBarAlpha，150ms 贝塞尔淡出。
    // 搜索页正文要「升上来」，就是同一条路径的镜像：
    //   起点低 40dp → 落位 0（同样是 220ms FastOutSlowInEasing，位移量一样，速率一样）；
    //   alpha 用同一条 150ms 曲线的补值（外面淡出多少，这边就淡入多少）。
    val bodyRise by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = tween(durationMillis = 220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "glassSearchBodyRise",
    )
    // rememberGlassSearchBarAlpha 给的是「外面内容/顶栏」的淡出值（展开时 1→0），
    // 正文要的是反过来的淡入，所以取补值。
    val outsideContentAlpha by rememberGlassSearchBarAlpha(expanded)
    val bodyAlpha = 1f - outsideContentAlpha
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val direction = LocalLayoutDirection.current
    val topInsets = WindowInsets.statusBars.only(WindowInsetsSides.Top)
    // 侧栏折叠成左上角悬浮药丸（44dp 高 + 顶距 4dp）时，搜索框那一行正好被它压住，
    // 整列下移让位。判据与主壳 railMounted 同口径（大屏 + 左栏在位 + 非手机横屏）；
    // 独立 Activity（搜索页不在首页壳内）里 LocalRailState 为 null，这里恒 0。
    // 让位量随 railState.progress 连续变化（1 展开 → 0 折叠），与药丸的 morph 同一条时间线，
    // 不另开动画（单一动画源，与 HomeScreen 的 railContentInset 同口径）。
    // 满额 48dp 与动态页 HomeScreen 里的 listTopPadding 同一个数。
    val railCollapsedTopPad = run {
        val railState = LocalRailState.current
        val mounted = railState != null && rememberIsWideUi() && !rememberIsPhoneLandscapeLive()
        if (mounted) 48.dp * (1f - (railState?.progress ?: 1f).coerceIn(0f, 1f)) else 0.dp
    }
    val active = expanded || transition.currentState || transition.isRunning
    LaunchedEffect(expanded) {
        if (expanded) {
            focusRequester.requestFocus()
            keyboard?.show()
        } else if (active) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    if (!active) return
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = expanded,
        onBackCompleted = onDismissRequest,
    )
    val colors = MiuixTheme.colorScheme
    // 背景色（官方 example 里这一层是透明的 —— 它挂在 GlassPage 自己的页面 Box 内，
    // 背后本来就有页面底色；我们挂在 HomeScreen 根 Box 上，背后是工具页内容，
    // 不铺底色就会看到工具卡片透出来）。
    //
    // 用页面同一条 surface 渐变（与子页面/工具页一致），alpha 跟 progress 同步：
    // 动画第一帧是透明的，随搜索框落下一起铺满，不会在开头闪一块实色。
    val pageBg = rgbGradientPageBase(colors.surface)
    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        // 页面底色层（在内容之下、点击拦截之上）
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = progress.value }
                .background(pageBg),
        )
        // 退出动画期间挡住穿透点击，只收键盘
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(interactionSource = null, indication = null) { keyboard?.hide() },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                // 2026-11-26 用户「横屏页的搜索没适配左侧栏避让，请优化」：
                // 横屏时侧栏浮在本浮层之上（NavGraph 里是兄弟节点），整页搜索的输入框
                // 与历史/结果列表原来从 x=0 起画，前 262dp 被侧栏压住。
                // 避让加在**内容列**上：上面那层页面底色仍然整屏铺（侧栏底部透出的是底色）。
                .padding(start = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current)
                .windowInsetsPadding(topInsets)
                // 侧栏折叠成悬浮药丸时下移让位（在状态栏之后：药丸本来就浮在状态栏下方）
                .padding(top = railCollapsedTopPad)
                .imePadding(),
        ) {
            // content 的接收者是 ColumnScope；正文要包一层带位移/透明度的 Box，
            // 在 Box 的 scope 里无法隐式调用，先把 ColumnScope 存下来显式传进去。
            val bodyScope = this
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GlassTopAppBarDefaults.HorizontalPadding, vertical = 4.dp)
                    // 整条搜索栏从状态栏上方「落下」到位：progress 0 时被顶上去一个状态栏高度
                    .graphicsLayer { translationY = -topInsets.getTop(this) * (1f - progress.value) },
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    enabled = expanded,
                    singleLine = true,
                    textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboard?.hide()
                        onQuerySubmit(query)
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        // 取消钮滑入时按比例让出右侧空间，输入区不会被压在按钮底下
                        .layout { measurable, constraints ->
                            val endSpace = (54.dp.toPx() * progress.value).toInt()
                            val width = (constraints.maxWidth - endSpace).coerceAtLeast(0)
                            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                            layout(constraints.maxWidth, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .height(44.dp)
                        .focusRequester(focusRequester),
                    decorationBox = { field ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surfaceContainerHigh, CircleShape)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = GlassSearchIcon,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = colors.disabledOnSurface,
                            )
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(label, color = colors.disabledOnSurface, style = MiuixTheme.textStyles.body1)
                                }
                                field()
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onQueryChange("")
                                        focusRequester.requestFocus()
                                    },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        imageVector = GlassCloseIcon,
                                        contentDescription = tr("清除", ja = "クリア", en = "Clear", hk = "清除"),
                                        modifier = Modifier.size(16.dp * (7f / 6f)),
                                        tint = colors.disabledOnSurface,
                                    )
                                }
                            }
                        }
                    },
                )
                // 取消钮：从右侧 66dp 外滑入 + 从 0 放大 + 从 50px 模糊收敛
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            val fraction = progress.value
                            translationX = 66.dp.toPx() * (1f - fraction) *
                                if (direction == LayoutDirection.Ltr) 1f else -1f
                            scaleX = fraction
                            scaleY = fraction
                            alpha = cancelAlpha.value
                            val blur = 50f * (1f - cancelAlpha.value)
                            renderEffect = if (blur > 0.5f) BlurEffect(blur, blur, TileMode.Decal) else null
                        },
                ) {
                    IconButton(
                        onClick = onDismissRequest,
                        enabled = expanded,
                        modifier = Modifier.size(44.dp).background(colors.surfaceContainerHigh, CircleShape),
                    ) {
                        Icon(
                            imageVector = GlassCloseIcon,
                            contentDescription = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            modifier = Modifier.size(28.dp),
                            tint = colors.onSurface,
                        )
                    }
                }
            }
            // 正文（搜索记录 / 搜索设置 / 结果列表）：整体上升 40dp + 同步淡入。
            // 与首页内容区那条「上升 + 淡出」共用同一条 220ms FastOutSlowInEasing 位移路径
            // 和同一条 150ms 淡入淡出曲线，只是方向相反 ——
            // 外面升上去、这边升上来，进出搜索时看着是同一个动作的两半。
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // 只是加一层变换：不给 weight、不改测量语义 ——
                    // 正文原本就是 Column 的普通子节点，包一层 Box 后仍是普通子节点，
                    // 布局结果与改动前完全一致，变的只有绘制时的位移/透明度。
                    .graphicsLayer {
                        translationY = 40.dp.toPx() * bodyRise
                        alpha = bodyAlpha
                    },
            ) {
                bodyScope.content(query)
            }
        }
    }
}

/** 整页透明度：内容与它采样到的顶栏背景保持同步。 */
@Composable
internal fun rememberGlassSearchBarAlpha(expanded: Boolean): State<Float> {
    val transition = updateTransition(expanded, label = "glassSearchTopBarOpacity")
    return transition.animateFloat(
        transitionSpec = {
            tween(
                150,
                easing = if (targetState) {
                    CubicBezierEasing(0f, 0f, 0.67f, 1f)
                } else {
                    CubicBezierEasing(0.26f, 0f, 0.6f, 0.2f)
                },
            )
        },
        label = "glassSearchTopBarAlpha",
    ) { if (it) 0f else 1f }
}

/**
 * 原顶栏进入搜索态的退场：淡出 + 缩到 0.9 + 50px 模糊。
 *
 * 必须用 `drawWithCache` 手动录一层带 halo 的 [androidx.compose.ui.graphics.layer.GraphicsLayer]：
 * 直接给节点加 blur 会被裁掉阴影和模糊边缘（官方注释也点了这个坑）。
 */
@Composable
internal fun Modifier.glassSearchBarTransition(expanded: Boolean, barAlpha: () -> Float): Modifier {
    val density = LocalDensity.current
    val layerOutset = remember(density) {
        val shadow = GlassShadows.Regular
        val shadowOutset =
            ((shadow.radius + maxOf(abs(shadow.offsetX), abs(shadow.offsetY))) / GlassDefaults.SourceDensity).dp
        // 阴影与最大模糊全程都要留出固定 halo，否则退场过程会被裁边
        with(density) { shadowOutset.toPx() } + SEARCH_TOP_BAR_BLUR_RADIUS * 3f
    }
    val transition = updateTransition(expanded, label = "glassSearchTopBar")
    val scale = transition.animateFloat(
        transitionSpec = { tween(400, easing = SearchModeEasing) },
        label = "glassSearchTopBarScale",
    ) { if (it) 0.9f else 1f }
    val blur = transition.animateFloat(
        transitionSpec = { tween(if (targetState) 150 else 120, easing = LinearEasing) },
        label = "glassSearchTopBarBlur",
    ) { if (it) SEARCH_TOP_BAR_BLUR_RADIUS else 0f }
    return drawWithCache {
        val layer = obtainGraphicsLayer()
        val halo = ceil(layerOutset).toInt()
        val layerSize = IntSize(size.width.toInt() + halo * 2, size.height.toInt() + halo * 2)
        onDrawWithContent {
            val opacity = barAlpha().coerceIn(0f, 1f)
            val currentScale = scale.value
            val currentBlur = blur.value
            if (opacity > 0f) {
                if (opacity == 1f && currentScale == 1f && currentBlur == 0f) {
                    drawContent()
                } else {
                    layer.record(density = this@drawWithCache, size = layerSize) {
                        translate(halo.toFloat(), halo.toFloat()) { this@record.drawContent() }
                    }
                    layer.alpha = opacity
                    layer.scaleX = currentScale
                    layer.scaleY = currentScale
                    layer.renderEffect =
                        if (currentBlur > 0.5f) BlurEffect(currentBlur, currentBlur, TileMode.Decal) else null
                    translate(-halo.toFloat(), -halo.toFloat()) { drawLayer(layer) }
                }
            }
        }
    }
}
