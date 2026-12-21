package com.sennagiapp.mgaide.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

/**
 * 页面内联浮层的预测性返回开关接入（玻璃下拉菜单 / miuix 玻璃变换弹窗）。
 *
 * ── 为什么这里不能用 [WindowDialogBackGate] ──
 * 那个组件走的是 `DialogWindowProvider.window.onBackInvokedDispatcher`，只对**独立窗口**
 * 有效。而 `GlassTransformPopup` / `GlassIconDropdownMenu` 是**页面内联绘制**的
 *（用 `Box(Modifier.matchParentSize())` 铺在调用点所在的 BoxScope 上，见 RootOverlay.kt
 * 开头的说明），没有自己的 Window，拿不到 dispatcher。
 *
 * ── 库自己的开关为什么不管用 ──
 * miuix 经 `rememberGlassPopupBackProgress(show, active, enabled, …)` 注册
 * `NavigationBackHandler`，其签名是 `(show, active, enabled, retainWhenInactive,
 * resetSpec, onDismissRequest)`。反编译确认：
 *  - `NavigationBackHandler(state, enabled = 第3个参数, …)` —— 它确实受 `enabled` 控制；
 *  - 但 `GlassTransformPopup` 调用时把第 3 个参数按 `show && !interactive` 算出来，
 *    **没有暴露给调用方**，所以应用内开关关掉时它照样注册、照样播预测动画。
 *
 * ── 解法 ──
 * Compose 的返回分派是**后注册者优先**。本组件挂在 [MgGlassTopBarDropdown] 的
 * content 里（比库内那层更内层、后注册），因此能先接到手势：
 *  - `PredictiveBackHandler` 抢先注册，让库的跟手动画失效（手势一到就被我们这一层接管）；
 *  - `BackHandler` 紧接着注册（更靠后，优先级更高），负责真正的关闭动作。
 *
 * 开关状态语义：
 *  - **关闭**：挂这两个处理器 → 返回键直接收起浮层，全程无跟手缩放位移；
 *  - **打开**：两个都不挂 → 库自带的预测性返回动画完整生效。
 *
 * ── 不可关闭的浮层（[dismissible] = false）──
 * 2026-12-19 用户「程序里无法被点按关闭的悬浮弹窗比如雷达页底下的找不到毛怪，
 * 预测性返回请不要触发」。这类弹窗必须点内部按钮才关（`onDismissRequest` 为空），
 * 但此前开关打开时它照样交给库播跟手动画：手势拖动中弹窗跟着缩小位移，松手后
 * miuix 调一个空的 onDismissRequest —— 弹窗不关、页面也不返回，动画却已经播完一半
 * 再回弹，观感就是「返回做了一半又弹回来」。
 * 对不可关闭的弹窗，返回手势本身就是无效操作，不该有任何视觉反馈。所以 [dismissible]
 * = false 时**无视预测性返回开关**，无条件挂处理器把手势接住：
 *  - `PredictiveBackHandler` 压掉库的跟手动画（不消费 progress）；
 *  - `BackHandler` 消费返回事件但不做任何事 —— 弹窗不动、页面不退。
 *
 * @param enabled 浮层当前是否展开。收起后必须停止拦截，否则会把返回键吃掉。
 * @param onDismissRequest 开关关闭时，返回键触发的关闭动作。
 * @param dismissible 返回键能否关闭本浮层。false = 不可关闭（见上），true = 按开关语义走。
 */
@Composable
fun InlineOverlayBackGate(
    enabled: Boolean,
    onDismissRequest: () -> Unit,
    dismissible: Boolean = true,
) {
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)

    // 已收起 → 绝不能拦，否则整页返回都失灵。
    if (!enabled) return

    // 不可关闭的浮层：无视开关，无条件接管（压动画 + 吞返回，不做任何事）。
    if (!dismissible) {
        PredictiveBackHandler(enabled = true) {
            // 不消费 progress：告诉系统本次手势不支持预测预览，库的跟手动画不会启动。
        }
        BackHandler(enabled = true) {
            // 有意留空：返回对不可关闭的弹窗是无效操作。
        }
        return
    }

    // 可关闭的浮层：只有「预测性返回关闭」时才拦；开关打开 → 交给库播动画。
    if (predictiveBackEnabled) return

    // 顺序不能反：先挂预测性处理器（压制库的跟手动画），后挂 BackHandler 拿最终分派权。
    PredictiveBackHandler(enabled = true) {
        // 不消费 progress —— 开关关闭的语义就是「不要预测动画」。
        // 这里立刻结束，等同于告诉系统「本次手势不支持预测预览」。
    }
    BackHandler(enabled = true) {
        currentOnDismiss()
    }
}

/**
 * 连底弹窗「折叠态」的返回强制接管。
 *
 * 2026-12-11 用户「如果刚添加完小部件，弹窗处于折叠态时触发系统返回请直接关闭这个弹窗，
 * 而不是触发返回那个弹窗的上一级」：折叠态（`collapseProgress → 1`，屏幕上只剩露头）时，
 * 屏幕上已经没有任何二级页 —— 此时系统返回若还按「逐层退（详情页 → 分类页 → 首页）」
 * 走，用户看到的就是「弹窗没关、反而退了一层」，要按好几次才关得掉。
 *
 * 与 [InlineOverlayBackGate] 的区别：那个只在开关**关闭**时才拦（开关打开要留给库的动画）；
 * 这个**无条件**接管，且必须抢在 NexioUI 自己的返回处理之前 —— 原因见
 * [OverlayBackConfirmGate] 的说明：库走 `androidx.navigationevent`，与 activity 的
 * `BackHandler` 是两套分派器，后者收不到事件。所以三条通道一起挂。
 *
 * @param enabled 是否处于折叠态。非折叠时立刻注销，正常的分层返回不受影响。
 * @param onBack 返回触发的动作（本场景 = 关弹窗 + 退出编辑态）。需幂等。
 */
@Composable
fun SheetCollapsedBackGate(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    if (!enabled) return
    val currentOnBack by rememberUpdatedState(onBack)
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = state,
        isBackEnabled = true,
        onBackCancelled = {},
        onBackCompleted = { currentOnBack() },
    )
    BackHandler(enabled = true) { currentOnBack() }
    val view = LocalView.current
    DisposableEffect(view) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val dialogWindow = generateSequence(view as android.view.View) { v ->
                (v.parent as? android.view.View)
            }
                .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                .firstOrNull()?.window
            val dispatcher = dialogWindow?.onBackInvokedDispatcher
            val callback = object : android.window.OnBackInvokedCallback {
                override fun onBackInvoked() { currentOnBack() }
            }
            dispatcher?.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
            val ok = dispatcher != null
            onDispose { if (ok) dispatcher?.unregisterOnBackInvokedCallback(callback) }
        } else {
            onDispose { }
        }
    }
}

/**
 * 连底弹窗（NexioUI `BlurBottomSheet`）里的返回拦截。
 *
 * 与 [InlineOverlayBackGate] 的区别：那个只管「预测性返回开关」，开关打开时不拦；
 * 这个用于「关闭前必须先过一道确认」的场景（自定义排序未提交）。
 *
 * ── 2026-12-19 用户「音频页底部的自定义弹窗点开后无法触发预测性返回，程序里另外两个
 * 自定义弹窗都支持的，请修复」──
 * 此前本组件**无条件**挂 `NavigationBackHandler(isBackEnabled = true)`，而它不消费手势进度，
 * 于是预测性返回开关打开时手势也被它从头吃掉 —— Nexio 的跟手收缩动画永远不播。
 * 反编译 NexioUI 0.1.1 确认：`BlurBottomSheetContent` 自己就注册了
 * `NavigationBackHandler(state, isBackEnabled = show)`，完成回调直接调用调用方传入的
 * [onDismissRequest]（经 `rememberUpdatedState` 转发，拿到的是最新闭包）。所以开关打开时
 * 本组件**什么都不挂**即可：Nexio 播完跟手动画 → 回调 `onDismissRequest` → 业务侧照常
 * 判断「有未提交改动先弹确认」。开关关闭时才三通道无条件接管（直接关、无动画）。
 *
 * ── 为什么不能只挂 androidx.activity 的 BackHandler ──
 * 8.6.644 真机坐实：NexioUI 的返回完全不走 androidx.activity，而是走
 * `androidx.navigationevent`（`NavigationBack_androidKt.rememberNavigationBack` →
 * `NavigationEventHandlerKt.NavigationBackHandler`）。两套分派器彼此独立，
 * navigationevent 优先级更高 —— 只挂 activity 的 `BackHandler` 一条日志都收不到，
 * 弹窗照样被关掉。
 *
 * ── 通道（开关关闭时）──
 *  ① navigationevent：`NavigationBackHandler(state, isBackEnabled, …)`，
 *     同样「后注册者优先」，挂在弹窗内容里（比 Nexio 那层更内层）能先接到事件；
 *  ② 兜底：activity `BackHandler` +（若有）`DialogWindowProvider` 窗口的
 *     `OnBackInvokedCallback`，都指向同一个 [onBack]，重复到达时业务侧需幂等。
 *
 * @param enabled 弹窗是否展开。收起后必须全部注销，否则会吃掉整页的返回。
 * @param onBack 返回触发的动作。**注意**：开关关闭时回调可能拿到首次组合那一帧的闭包，
 *   若依赖会变的状态，请自己折一层 `remember { mutableStateOf(...) }` 镜像。
 */
@Composable
fun OverlayBackConfirmGate(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    if (!enabled) return
    // 预测性返回开关打开 → 放行给 Nexio 自带的 NavigationBackHandler 播跟手动画，
    // 手势完成后由容器回调 onDismissRequest（= 调用方的 requestClose）。
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
    if (predictiveBackEnabled) return
    val currentOnBack by rememberUpdatedState(onBack)
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = state,
        isBackEnabled = true,
        onBackCancelled = {},
        onBackCompleted = { currentOnBack() },
    )
    // 兜底：activity 分派器 + 独立窗口（若有）。与上面同指 onBack。
    BackHandler(enabled = true) { currentOnBack() }
    val view = LocalView.current
    DisposableEffect(view) {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            // 上溯到 ViewRootImpl 时 parent 是 ViewParent 而非 View，直接 `as View` 会崩
            //（真机实测 ClassCastException: ViewRootImpl cannot be cast to View）。
            val dialogWindow = generateSequence(view as android.view.View) { v ->
                (v.parent as? android.view.View)
            }
                .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                .firstOrNull()?.window
            val dispatcher = dialogWindow?.onBackInvokedDispatcher
            val callback = object : android.window.OnBackInvokedCallback {
                override fun onBackInvoked() { currentOnBack() }
            }
            dispatcher?.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
            val ok = dispatcher != null
            onDispose { if (ok) dispatcher?.unregisterOnBackInvokedCallback(callback) }
        } else {
            onDispose { }
        }
    }
}
