package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextFieldColors
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 全 App 悬浮弹窗统一入口。
 *
 * 2026-11-23 用户要求「现在优化悬浮弹窗，升级为 miuix 的新样式」：
 * 原来这里包的是旧版 `WindowDialog`（不透明 surfaceContainer 卡片、无玻璃、无
 * DialogMotion.Glass 动画）。现在换成 miuix 的 **GlassDialog**：
 *   - 玻璃材质 + 辉光描边（GlassDialogDefaults.material() / stroke()）；
 *   - 开合动画是 `DialogMotion.Glass`（HyperOS 启动器那套）；
 *   - 支持预测性返回手势（内部 NavigationBackHandler）。
 *
 * ── 关于 [backdrop]（重要）──
 * GlassDialog 要出折射/模糊，必须给它一块「**包含页面和栏、但不含弹窗宿主和遮罩**」的
 * 采样背板（官方 KDoc 原话：The backdrop must include the page and bars but exclude the
 * dialog host and its scrim）。
 *
 * `MgListPage` / `MgContentPage` 已经把本页背板经 [LocalSecondaryPageBackdrop] 透出来了，
 * 而弹窗挂在根 Scaffold 上、与内容 Box 是**兄弟**关系 —— 正好满足前提。
 * 所以这里默认自动取 [LocalSecondaryPageBackdrop]；取不到（页面没开模糊、或弹窗在
 * 没有页面背板的场景）时退回不透明填充，不会画错也不会自采样。
 *
 * 显式传 [backdrop] 的优先级更高，用于特殊场景覆盖。
 *
 * @param backdrop 采样背板；默认自动取本页 [LocalSecondaryPageBackdrop]。
 * @param material 玻璃材质，默认 [mgDialogGlassMaterial]。
 * @param stroke 辉光描边，默认 [GlassDialogDefaults.stroke]。
 * @param containerColor 无背板时的不透明兜底色。
 */
@Composable
fun MgaideWindowDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = DialogDefaults.titleColor(),
    summary: String? = null,
    summaryColor: Color = DialogDefaults.summaryColor(),
    // ⚠️ 这里**不能**把 `currentSecondaryPageBackdrop.value` 写在默认参数位置。
    //
    // 默认参数在调用点求值，那里不是 @Composable 读取上下文 —— 读 MutableState.value
    // 不会注册成重组依赖。而 MgListPage/MgContentPage 是用 SideEffect 写入背板的
    // （首次组合之后才写），于是弹窗永远停在首次组合读到的 null 上，之后再也不会重组。
    // 表现就是「有玻璃描边、但面板不透背景」—— glassPanel 在 backdrop == null 时
    // 只画 containerColor + edgeStroke，描边还在、玻璃没有。
    //
    // 所以默认值只留 CompositionLocal（它在组合中读、天然正确），
    // 全局兜底放到函数体里做，那里读 .value 才会登记依赖。
    backdrop: Backdrop? = LocalSecondaryPageBackdrop.current,
    // 2026-12-19 用户「优化底部悬浮弹窗的配色和材质表现，升级为 miuix 最新版……完整搬挪 miuix 的
    // 组件，然后才是用我们的主题色填进去」：材质 / 描边 / 兜底实色全部回到 miuix 最新版
    // GlassDialogDefaults 的官方口径，不再由我们自行覆盖色层。
    //
    // 之前（8.6.736）为压住「兑换卡面弹窗泛绿」在材质 first 层塞了一层
    // `surfaceContainerHigh @ 0.72 SrcOver` —— 方向反了：官方 GlassMaterial 的层序是
    // first（最贴背板/最底层）→ second → third（最上层），官方 dynamicGlassMaterial
    // 也是把 tint 覆盖在 **third**；压在 first 会把背板先盖掉 72%，上面再叠 SoftLight /
    // HardLight 两层亮层，结果就是一块近乎不透明的白实色（用户对比图右）。
    // 恢复官方三层（PlusDarker 5% 黑 / SoftLight 白 / HardLight 白，blur 60dp）后，
    // miuix 主题下与 miuix demo 的 Glass Dialog 同款底色与透光感。
    material: GlassMaterial = GlassDialogDefaults.material(),
    stroke: EdgeStroke? = GlassDialogDefaults.stroke(),
    // 官方兜底实色是主题 background（miuix 主题下即 miuix 原生底色），不是 surfaceContainer。
    // 只在「高级材质关闭」（glassBackdrop 置空）或设备不支持运行时着色器时才会用到。
    containerColor: Color = GlassDialogDefaults.containerColor(),
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    cornerRadius: Dp? = null,
    maxWidth: Dp = DialogDefaults.MaxWidth,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    defaultWindowInsetsPadding: Boolean = true,
    content: @Composable () -> Unit,
) {
    // 函数体内读取 → 登记为重组依赖：模板 SideEffect 晚一步写入背板时，这里会跟着重组。
    // 采样优先级：显式传入 > 根级背板 > 页面背板。
    //
    // 为什么根级优先于页面级：用户截图里弹窗正压在 mini 播放器 + 底栏上方，而页面级背板
    // 录的是**页面内容**，不含 mini/底栏（它们是 NavGraph 里 zIndex(4.2f) 的兄弟浮层）。
    // 采页面背板等于拿"弹窗背后那块页面"去糊，跟弹窗身后真实的 mini/底栏对不上，
    // 看起来就是"一点没透出来"。根级背板覆盖了全部浮层，才是弹窗身后真实画面。
    val resolvedBackdrop = backdrop
        ?: currentRootDialogBackdrop.value
        ?: currentSecondaryPageBackdrop.value
    // 高级材质关闭时不给采样源：GlassDialog 拿到 backdrop 就会画玻璃，
    // 而关闭态的材质是全透明的，弹窗会只剩描边、内容直接透出底下的页面。
    // 置空后 miuix 自己回落到 containerColor 实色（见上方注释）。
    // （2026-12-13 用户「高级材质关闭后的垫底实色材质没做，很多控件直接透明了」）
    val glassBackdrop = resolvedBackdrop.takeIf { com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled.current }

    // onDismissRequest 在 miuix 里是非空回调；调用方习惯传 null 表示「不可点外关闭」。
    // 这里统一兜成空实现，保持既有 30 个调用点不用改签名。
    GlassDialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        show = show,
        backdrop = glassBackdrop,
        modifier = modifier,
        enableWindowDim = enableWindowDim,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        title = title,
        titleColor = titleColor,
        summary = summary,
        summaryColor = summaryColor,
        cornerRadius = cornerRadius,
        maxWidth = maxWidth,
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        material = material,
        stroke = stroke,
        containerColor = containerColor,
        onDismissFinished = onDismissFinished,
    ) {
        // 2026-11-30 用户「miuix 新悬浮弹窗……都没有把预测性返回特性接入设置里的开关」：
        //
        // GlassDialog 内部（DialogContentLayout）自带 NavigationBackHandler 驱动的跟手
        // 缩放位移，**不受应用内「预测性返回」开关控制**，开关关掉时照样播。
        //
        // ⚠️ 2026-12-02 修正（屏蔽歌手页「屏蔽失败」弹窗实测开关无效）：
        // 这里原来挂的是 [WindowDialogBackGate]，**对它无效**。反编译确认 GlassDialog
        // 走的是 OverlayDialog → MiuixPopupUtils.DialogLayout → MiuixPopupHost，
        // 是**页面内浮层**（Box + zIndex 铺在 MiuixPopupHost 里），并没有自己的 Window。
        // WindowDialogBackGate 里 `(view.parent as? DialogWindowProvider)?.window`
        // 于是恒为 null → 整段注册逻辑被静默跳过，开关怎么拨都没反应。
        // （只有 [MgaideOpaqueWindowDialog] 用的 WindowDialog 才是真 Compose Dialog。）
        //
        // 换成页面内联浮层那套 [InlineOverlayBackGate]：先挂 PredictiveBackHandler
        // 压掉库的跟手动画，再挂 BackHandler 拿分派权。它必须挂在 content 内部 ——
        // 库的 NavigationBackHandler 在 DialogContentLayout 里、包着 content，
        // 我们在更内层注册（后注册者优先）才能抢到手势。
        //
        // 2026-12-19 用户「程序里无法被点按关闭的悬浮弹窗比如雷达页底下的找不到毛怪，
        // 预测性返回请不要触发」：onDismissRequest 为 null 的弹窗不可关闭（必须点内部按钮），
        // 此前开关打开时它照样交给库播跟手动画，松手后弹窗不关、页面不返回，动画却播了一半再回弹。
        // 现在 null 直接当作 dismissible = false 交给闸门：无视开关、压掉动画、吞掉返回。
        // ⚠️ 调用方约定：不可关闭的弹窗请传 `onDismissRequest = null`，**不要**传空实现 `{}` ——
        //    空实现和非空回调在这里无法区分，会被当成「可关闭」而继续播预测动画。
        InlineOverlayBackGate(
            enabled = show,
            onDismissRequest = { onDismissRequest?.invoke() },
            dismissible = onDismissRequest != null,
        )
        // 2026-12-05 用户「移除小部件弹窗下面两个按钮按压反馈是原生的，改成 miuix」：
        // miuix Button/TextButton 的默认 indication 走 LocalIndication，而这个弹窗容器
        // 不在任何 MiuixIndicationProvider 的作用域里 → 落回 Compose 默认反馈。
        // 在容器统一注入一次，所有 MgaideWindowDialog 弹窗里的按钮/列表项
        // （凡没显式传 indication 的）都自动获得 miuix 压暗反馈，不必逐弹窗包一层。
        MiuixIndicationProvider {
            content()
        }
    }
}

/**
 * 旧版不透明弹窗入口（保留给「玻璃不合适」的场合）。
 *
 * 仅当明确需要不透明卡片时使用：例如弹窗内容本身是密集表单 / 长列表，
 * 玻璃透出背景会干扰阅读。其余场景请用 [MgaideWindowDialog]。
 */
@Composable
fun MgaideOpaqueWindowDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = MiuixTheme.colorScheme.onBackground,
    summary: String? = null,
    summaryColor: Color = MiuixTheme.colorScheme.onSurfaceSecondary,
    backgroundColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    defaultWindowInsetsPadding: Boolean = true,
    content: @Composable () -> Unit,
) {
    WindowDialog(
        show = show,
        modifier = modifier,
        title = title,
        titleColor = titleColor,
        summary = summary,
        summaryColor = summaryColor,
        backgroundColor = backgroundColor,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
    ) {
        // 同上：WindowDialog 是**真 Compose Dialog**（AndroidDialog），有独立 Window，
        // 所以这里继续用基于 DialogWindowProvider 的 WindowDialogBackGate。
        WindowDialogBackGate(onDismissRequest = { onDismissRequest?.invoke() })
        // 与 MgaideWindowDialog 同口径：独立 Window 同样不在 MiuixIndication 作用域内。
        MiuixIndicationProvider {
            content()
        }
    }
}

/**
 * 根级采样背板（覆盖 NavDisplay + 左栏 + mini 播放器 + 播放界面 + 操作面板 + 查看器）。
 *
 * 由 NavGraph 在根 Scaffold 内创建并发布；[MgaideWindowDialog] 优先采样它。
 *
 * 与 [currentSecondaryPageBackdrop] 的分工：
 * - 页面级背板只含页面内容，适合"弹窗压在页面上"的普通场景；
 * - 根级背板含全部浮层，适合"弹窗压在 mini 播放器 / 底栏 / 播放界面之上"的场景。
 *
 * 弹窗经根 Scaffold 的 popup 槽渲染，是这层背板 Box 的**兄弟**节点，
 * 不在录制子树里 —— 不会自采样。
 */
val currentRootDialogBackdrop: androidx.compose.runtime.MutableState<Backdrop?> =
    androidx.compose.runtime.mutableStateOf(null)

/**
 * 玻璃弹窗内的**输入框**配色（[top.yukonga.miuix.kmp.glass.GlassTextField] 用）。
 *
 * 2026-12-19 用户「miuix 主题颜色下对了，可是换成毛怪主题，那个输入框就变浅绿了，请你确保其他主题也要正常」。
 *
 * 根因：miuix 官方 `GlassTextFieldDefaults.textFieldColors()` 的半透明底色 / label 色是拿
 * `MiuixTheme.colorScheme.onBackground` 调 alpha 得来的 —— miuix 原生主题下 onBackground
 * 是纯黑/纯白，看起来就是中性灰；但本项目其它主题（毛怪 / 雷神 / 黑白 / 动态流彩等）走
 * `miuixColorsFromMaterial`，onBackground 会带上色相（毛怪主题偏绿），调 alpha 后叠在
 * 弹窗玻璃上就是一块浅绿（实机截图）。
 *
 * 修法：明度档位与官方完全一致（浅色底 24/255、深色底 26/255；label 浅色 0.45、深色 0.5），
 * 只把基色固定为**中性**黑/白（按主题 background 亮度定明暗），不再沿用 onBackground 的色相；
 * 边框（focus 描边）仍用主题 primary 强调色。
 */
@Composable
fun mgGlassTextFieldColors(): TextFieldColors {
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val neutral = if (isDark) Color.White else Color.Black
    return GlassTextFieldDefaults.textFieldColors(
        backgroundColor = neutral.copy(alpha = if (isDark) 26f / 255f else 24f / 255f),
        labelColor = neutral.copy(alpha = if (isDark) 0.5f else 0.45f),
        borderColor = scheme.primary,
    )
}

/**
 * 玻璃弹窗内的**按钮**配色（[MgDialogButton] 用）。
 *
 * 与 [mgGlassTextFieldColors] 同一根因：官方 `GlassDialogButtonDefaults.buttonColors()`
 * 在非动态取色分支把中性按钮填充写成 `onBackground.copy(alpha = 15/255 / 深色 36/255)`，
 * 其它主题的 onBackground 带色相时按钮也会偏色。
 *
 * - Primary：完全用官方原样（主题强调色 primary + onPrimary）；
 * - Normal / Destructive：明度档位与官方一致（15/255 / 深色 36/255，文字 0.9 / 深色 0.8、
 *   禁用文字 0.38），基色固定中性黑/白；Destructive 的文字仍保留主题 error 红。
 */
@Composable
fun mgDialogButtonColors(role: GlassDialogButtonRole): ButtonColors {
    if (role == GlassDialogButtonRole.Primary) {
        return GlassDialogButtonDefaults.buttonColors(role)
    }
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val neutral = if (isDark) Color.White else Color.Black
    val fill = neutral.copy(alpha = if (isDark) 36f / 255f else 15f / 255f)
    val content = when (role) {
        GlassDialogButtonRole.Destructive -> scheme.error
        else -> neutral.copy(alpha = if (isDark) 0.8f else 0.9f)
    }
    val disabledContent = when (role) {
        GlassDialogButtonRole.Destructive -> scheme.error.copy(alpha = 0.3f)
        else -> neutral.copy(alpha = 0.38f)
    }
    return ButtonColors(fill, fill, content, disabledContent)
}

/**
 * 玻璃弹窗动作按钮：miuix 官方 [GlassDialogButton] 的薄封装，仅把配色换成各主题都中性的
 * [mgDialogButtonColors]（官方组件本体、圆角、按压反馈、尺寸全部原样）。
 *
 * 2026-12-19 用户「优化一下 miuix 的悬浮弹窗，我发现程序里很多的配色还是只有面板和积极按钮
 * 是对的，其他按钮应该是灰色才对啊」：全 App 玻璃弹窗内的取消 / 次要 / 关闭等按钮统一走
 * 本入口（[role] 默认 Normal = 中性灰底），积极按钮显式传 [GlassDialogButtonRole.Primary]，
 * 破坏性操作传 [GlassDialogButtonRole.Destructive]。
 *
 * 在此之前各弹窗用的是 miuix 基础 `TextButton`（默认底色 `secondaryVariant`、文字
 * `onSecondaryVariant`，**带主题色相**，不是灰）和 `Button`（实色 surfaceContainer 或
 * 强调色），与玻璃面板的 HyperOS 口径不一致。
 */
@Composable
fun MgDialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
    cornerRadius: Dp = GlassDialogButtonDefaults.CornerRadius,
    insideMargin: PaddingValues = GlassDialogButtonDefaults.InsideMargin,
    content: @Composable RowScope.() -> Unit,
) {
    GlassDialogButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        role = role,
        cornerRadius = cornerRadius,
        colors = mgDialogButtonColors(role),
        pressedColor = GlassDialogButtonDefaults.pressedColor(),
        insideMargin = insideMargin,
        content = content,
    )
}

/**
 * [MgDialogButton] 的纯文字便捷版：等价于 `MgDialogButton(role) { Text(text, style = button) }`。
 *
 * 文字样式用 miuix 官方 `textStyles.button`，颜色由 [ButtonColors.contentColor] 经
 * `LocalContentColor` 提供（不要在调用处再硬写 `Color.White`）。
 */
@Composable
fun MgDialogTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
    cornerRadius: Dp = GlassDialogButtonDefaults.CornerRadius,
    insideMargin: PaddingValues = GlassDialogButtonDefaults.InsideMargin,
) {
    MgDialogButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        role = role,
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.button,
        )
    }
}
