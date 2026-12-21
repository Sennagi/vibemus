package com.sennagiapp.mgaide.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassPopupVisuals
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

/**
 * 下拉展开期间把返回事件抢过来（预测性返回**关闭**时用）。
 *
 * 为什么不能只挂 `BackHandler`：库内 `GlassDropdownPreference` 自己也注册了返回处理，
 * 且它的注册发生在本组件之后（在 `GlassDropdownPreference(...)` 调用内部组合时），
 * 而 `OnBackPressedDispatcher` 是**后注册先派发** —— 库内那层永远先拿到事件，
 * 开关关掉也照样播跟手动画。所以这里绕开分发顺序，直接抢窗口级优先级。
 *
 * - API 33+：`registerOnBackInvokedCallback(PRIORITY_OVERLAY, …)`。OVERLAY 恒高于库内用的
 *   `PRIORITY_DEFAULT`，与注册先后无关；`onBackInvoked` 里**不**再委托，事件就此终止。
 * - API 30~32：无 OnBackInvokedDispatcher，退回 Activity 分发器；用 DisposableEffect
 *   在组合提交后注册（晚于库内组合期注册），按后注册先派发同样能抢到。
 *
 * 注意：本函数只在预测性返回**关闭**分支调用。开启时走 `PredictiveBackHandler`，
 * 那条路径库内会让位（库内只在没别人消费时才播自己的进度动画）。
 */
@Composable
private fun WindowBackGate(onBack: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val currentOnBack by androidx.compose.runtime.rememberUpdatedState(onBack)
    androidx.compose.runtime.DisposableEffect(view) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            // 取最近的窗口：普通设置页拿 Activity 的窗口，弹窗语境拿 Dialog 的窗口。
            // 两者都是下拉真正所在的那个窗口，注册在这里才能覆盖它自己的分发链。
            val hostWindow = generateSequence(view as android.view.View) { it.parent as? android.view.View }
                .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                .firstOrNull()?.window
                ?: (view.context as? android.app.Activity)?.window
            val dispatcher = hostWindow?.onBackInvokedDispatcher
            val callback = object : android.window.OnBackInvokedCallback {
                override fun onBackInvoked() = currentOnBack()
            }
            dispatcher?.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                callback,
            )
            onDispose { dispatcher?.unregisterOnBackInvokedCallback(callback) }
        } else {
            val activity = view.context as? androidx.activity.ComponentActivity
            val dispatcher = activity?.onBackPressedDispatcher
            val callback = object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = currentOnBack()
            }
            dispatcher?.addCallback(callback)
            onDispose { callback.remove() }
        }
    }
}

/**
 * [GlassDropdownPreference] 的返回键接入包装。
 *
 * 库内 PopupLayout 硬编码 `enableBackHandler = false`：浮层展开时按返回键/侧滑
 * 什么都不发生（且设置里打开预测性返回也没有库动画可让）。因此**两态都必须由
 * 应用接管关闭**：
 *  - 预测性返回开：挂 [PredictiveBackHandler] 消费进度，手势提交后关闭；
 *  - 预测性返回关：挂 [BackHandler] 直接关闭。
 *
 * ── 弹窗窗口双通道（8.6.642 用户「编辑状态的外观和功能弹窗里面的下拉菜单没有接入
 * 预测性返回开关」）──
 * 本下拉常嵌在 Nexio 连底弹窗（PopupLayout 子窗口）里：返回事件先走**该子窗口自己的
 * OnBackInvokedDispatcher**，库里那层不消费，事件沿窗口链落到连底弹窗窗口上注册的
 * 「关闭整面板」回调 —— 下拉展开时按返回直接关掉整面板，根本到不了 Activity 分发器上
 * 的 compose 处理器（API 33+ 窗口回调优先于 OnBackPressedDispatcher）。
 * 照 [EditSubpageBackInterceptor] 的实证口径补第二通道：expanded 期间在本下拉最近的
 * DialogWindowProvider 窗口上注册 PRIORITY_DEFAULT 回调（同分发器后注册先派发，
 * 抢过面板关闭回调），消费为收起下拉；收起即注销。非弹窗语境（设置页等）拿不到
 * 窗口则自动退化为纯 compose 通道。
 *
 * 关闭手段：库没有暴露外部收起入口，但 `enabled = false` 时库内
 * `LaunchedEffect(actualEnabled)` 会自动收起（并回调 onExpandedChange(false)）。
 * 所以走「forceCollapse → 短暂置 false → 收起回调后复位」的链路；复位前的
 * 一两帧行内文字会呈禁用色，是已知的小代价。
 */
@Composable
fun MgGlassDropdownPreference(
    onSelectedIndexChange: (Int) -> Unit,
    items: List<String>,
    selectedIndex: Int,
    title: String,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showValue: Boolean = true,
    renderInRootScaffold: Boolean = true,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    summary: String? = null,
    summaryColor: BasicComponentColors = BasicComponentDefaults.summaryColor(),
    startAction: @Composable (() -> Unit)? = null,
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: androidx.compose.foundation.layout.PaddingValues = BasicComponentDefaults.InsideMargin,
    sizing: GlassPopupSizing = GlassPopupSizing(),
    visuals: GlassPopupVisuals = GlassPopupDefaults.visuals(),
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
    var expanded by remember { mutableStateOf(false) }
    var forceCollapse by remember { mutableStateOf(false) }

    if (expanded) {
        if (predictiveBackEnabled) {
            PredictiveBackHandler(enabled = true) { events ->
                events.collect { }
                // 手势提交（取消时 flow 被取消，走不到这里）
                forceCollapse = true
            }
        } else {
            // 2026-12-08 用户「厦门设置页的地图选择那里的下拉菜单没有接入预测性返回开关」
            // 「账号页的设备类型的下拉菜单没接入预测开关（还有工具页的地图选择、小部件页的
            // 所有下拉菜单）」：
            //
            // ⚠️ 这里原来只有一个 `BackHandler`，而那**抢不过库内那层**。
            // 库内 GlassDropdownPreference 自己也挂了一个返回处理（`rememberGlassPopupBackProgress`，
            // 展开时播跟手动画再收起）。两者都注册到 Activity 的 OnBackPressedDispatcher，
            // 而分发规则是**后注册先派发**；库内那层是在 `GlassDropdownPreference(...)` 调用
            // 内部组合的，晚于本函数的 `if (expanded)` 块 → 库内后注册 → 库内先拿到返回事件
            // → 我们这颗 BackHandler 永远收不到，开关关闭时下拉照样播跟手动画。
            //
            // 音频页当年"看起来好了"是巧合：那次改动同时补了 navigationevent 通道，
            // 而音频页恰好也走那条；厦门/账号/工具/小部件是纯 Activity 分发，就漏了。
            //
            // 修法：关闭时不再依赖分发顺序，直接**抢窗口级最高优先级**。
            //  - API 33+：在最近祖先窗口上注册 `PRIORITY_OVERLAY` 回调。OVERLAY 恒定优先于
            //    库内用的 PRIORITY_DEFAULT，无论谁先注册都能先拿到，且消费后事件不再往下传。
            //  - API 30~32：没有 OnBackInvokedDispatcher，退回到 effect 里手动
            //    `addCallback` —— DisposableEffect 在组合提交后运行，晚于库内的组合期注册，
            //    按"后注册先派发"同样能抢到。
            WindowBackGate(onBack = { forceCollapse = true })
        }
        // 2026-12-06 真机坐实：编辑面板（外观/功能）跑在 Nexio 连底弹窗里，而 Nexio 的返回
        // 走的是 `androidx.navigationevent`，与 activity 的 BackHandler 是两套独立分派器。
        // 只挂下面那些通道的话，开关关掉时下拉依然由库内那层 `rememberGlassPopupBackProgress`
        // 接管、照样播跟手动画 —— 也就是用户说的「还是没接入预测性返回开关」。
        // 这里补 navigationevent 通道：后注册者优先，开关关闭时直接拦下、让库自动收起。
        val navState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(
            state = navState,
            isBackEnabled = true,
            onBackCancelled = {},
            onBackCompleted = { forceCollapse = true },
        )
        // 窗口级第二通道（见上方 KDoc「弹窗窗口双通道」）：连底弹窗子窗口语境下
        // compose 处理器收不到返回事件，必须在最近祖先 PopupLayout 窗口上注册，
        // 且晚于面板关闭回调注册（后注册先派发）才能抢到分派权。
        val backGateView = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(backGateView) {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val dialogWindow = generateSequence(
                    backGateView as android.view.View,
                ) { it.parent as? android.view.View }
                    .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                    .firstOrNull()?.window
                val dispatcher = dialogWindow?.onBackInvokedDispatcher
                val gateCallback = object : android.window.OnBackInvokedCallback {
                    override fun onBackInvoked() {
                        forceCollapse = true
                    }
                }
                dispatcher?.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    gateCallback,
                )
                onDispose { dispatcher?.unregisterOnBackInvokedCallback(gateCallback) }
            } else {
                onDispose { }
            }
        }
    }

    GlassDropdownPreference(
        onSelectedIndexChange = onSelectedIndexChange,
        items = items,
        selectedIndex = selectedIndex,
        title = title,
        backdrop = backdrop,
        modifier = modifier,
        enabled = enabled && !forceCollapse,
        showValue = showValue,
        renderInRootScaffold = renderInRootScaffold,
        titleColor = titleColor,
        summary = summary,
        summaryColor = summaryColor,
        startAction = startAction,
        bottomAction = bottomAction,
        insideMargin = insideMargin,
        sizing = sizing,
        visuals = visuals,
        onExpandedChange = { next ->
            expanded = next
            if (!next) forceCollapse = false
            onExpandedChange?.invoke(next)
        },
    )
}
