// miuix 玻璃下拉的根级浮层宿主。
//
// 背景（2026-11-23 用户要求「一些顶栏点击会有排序下拉弹窗，那个请更新成miuix新样式」）：
//
// miuix 0.9.5 的 GlassIconDropdownMenu / GlassTransformPopup 是**页面内联绘制**的
//（内部用 Box(Modifier.matchParentSize()) 铺在调用点所在的 BoxScope 上），
// 不是 WindowDialog 那种独立窗口。而我们首页的底栏、mini 播放器是 NavGraph 里
// zIndex(4.2f) 的兄弟浮层 —— 内联下拉画在页面内部，天然被它们盖住。
// 这就是 HomeLibrary.kt 里早就记着的「下拉菜单被压在底栏下面」那个坑：
// 所以旧代码被迫一律改用独立窗口的 BackDismissCascadingListPopup。
//
// 解法（与 miuix example 的 TopLayer 同思路，但用 CompositionLocal + 根级宿主实现）：
// 把下拉的**渲染**登记到根级，由 NavGraph 里那个盖住所有浮层的宿主统一绘制，
// 而下拉的**状态**仍留在调用页面（anchor / show 都在原处）。
//
// 调用方只需把 `BoxScope.GlassIconDropdownMenu(...)` 换成 [MgGlassTopBarDropdown]，
// 它会自动上浮；找不到宿主时（比如独立 Dialog 窗口里）就地渲染，行为不退化。
package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup

/**
 * 根级浮层状态：登记需要画在 chrome（底栏 / mini 播放器）之上的内容。
 *
 * 用 [mutableStateListOf] 保证登记/注销会触发根级重组。
 */
@Stable
class RootOverlayState {
    internal val entries = mutableStateListOf<RootOverlayEntry>()
}

@Stable
internal class RootOverlayEntry {
    var content: @Composable BoxScope.() -> Unit by mutableStateOf({})
}

/**
 * 根级浮层宿主。由 NavGraph 在**盖住所有 zIndex 浮层**的那一层末尾挂一份。
 *
 * 为空时调用方就地渲染，不影响独立 Dialog 窗口（弹窗里没有 NavGraph 这层）。
 */
val LocalRootOverlay = staticCompositionLocalOf<RootOverlayState?> { null }

/**
 * 把 [content] 上浮到最近的 [RootOverlayHost]；没有宿主时就地渲染。
 */
@Composable
fun RootOverlay(content: @Composable BoxScope.() -> Unit) {
    val layer = LocalRootOverlay.current
    if (layer == null) {
        Box(modifier = Modifier.fillMaxSize()) { content() }
        return
    }
    val entry = remember { RootOverlayEntry() }
    SideEffect { entry.content = content }
    DisposableEffect(layer, entry) {
        layer.entries += entry
        onDispose { layer.entries -= entry }
    }
}

/**
 * 承载 [RootOverlay] 上浮内容的宿主。必须放在所有需要被盖住的浮层**之后**。
 *
 * ⚠️ 光靠「排在后面」不够：同层兄弟之间**先比 zIndex、再比绘制顺序**。
 * 宿主的兄弟里有 zIndex(4.2f) 的迷你播放器合成器、zIndex(4.5f/5f) 的播放界面与
 * 操作面板、zIndex(6f) 的媒体查看器 —— 宿主不显式挂 zIndex 就是 0f，全被它们压住。
 * 由调用方传 `Modifier.zIndex(7f)`（高于查看器的 6f）。
 */
@Composable
fun RootOverlayHost(state: RootOverlayState, modifier: Modifier = Modifier) {
    state.entries.forEach { entry ->
        Box(modifier = modifier.fillMaxSize()) {
            // 显式传 receiver：content 是带 BoxScope 接收者的函数类型，
            // 直接 entry.content() 会退化成"缺一个参数"的普通调用。
            entry.content.invoke(this)
        }
    }
}

/**
 * 顶栏玻璃下拉（miuix 新样式）。
 *
 * 与直接调用 `GlassIconDropdownMenu` 的区别有两点：
 * 1. 渲染会上浮到根级浮层，因此不会被首页底栏 / mini 播放器盖住；
 * 2. 面板内容由本组件**自己**排版（见 [MgDropdownBody]），以绕开 miuix 的子项
 *    截断上限（详见那个组件的说明）。
 *
 * @param show 是否展开。收起后仍需保持组合以播完退出动画。
 * @param onDismissRequest 点空白处或返回键触发。
 * @param anchor 由 `Modifier.glassPopupAnchor(...)` 绑定到那颗按钮上的锚点。
 * @param anchorContent 收起态过渡用的图标副本（点开瞬间按钮形变成面板）。
 * @param entries 级联菜单数据（只用到两层：分组 + 叶子项）。
 * @param backdrop 面板采样的背板。**不能包含下拉自身**，否则会自采样崩溃。
 * @param collapseOnSelection 选中一项后是否收起。**默认收起。**
 *   旧默认值是 `entries.size <= 1`，而 `entries` 是**分组数**不是选项数 ——
 *   曲库排序是 3 组，`3 <= 1` 为 false，于是点任何一项都不收起，面板一直挂着。
 *   库原组件的这个默认值只在「单组单层菜单」时成立，多组一律失效。
 * @param sizing 面板尺寸约束。**只影响高度上限**，改变不了内容是否被截断。
 */
@Composable
fun MgGlassTopBarDropdown(
    show: Boolean,
    onDismissRequest: () -> Unit,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    entries: List<DropdownEntry>,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    collapseOnSelection: Boolean = true,
    sizing: GlassPopupSizing = GlassPopupSizing(),
) {
    // 2026-11-29 起不再用 GlassIconDropdownMenu：它内部走 GlassPopupColumn，
    // 而那个组件算高度时**只累加前 8 个直接子项**（行与分隔线一起计数，见
    // miuix-glass `GlassPopupColumn.kt` 的 `POPUP_PROBE_COUNT`）。
    // 排序菜单 3 组 = 7 行 + 2 分隔线 = 9 个子项 → 第 9 项被丢弃，
    // 面板矮一行，「宫格」被压进滚动区。抬 sizing.maxHeight 无效（截断在更前面）。
    //
    // 改用 public 的 [GlassTransformPopup]（同一条弹层实现，动画 / 玻璃 / 锚点形变
    // 完全一致），把整张菜单包成**一个**子项交给它 —— 子项数恒为 1，截断永不触发。
    // 菜单内部由 [MgDropdownBody] 用普通 Column 排，分组数与选项数都不再受限。
    //
    // 必须**无条件**组合，不能等 show 变 true 再挂上去：库内的
    // `updateTransition(show)` 把首次组合时的 show 当作动画起点，延迟组合等于
    // 让起点直接落在展开态 → 展开动画被整段跳过，预测性返回的 handler 也晚一帧
    // 注册。关闭态由库自己 `if (!active) return` 兜住，退出动画靠 transition
    // 的 isRunning 续播，不需要我们额外保留。
    RootOverlay {
        GlassTransformPopup(
            show = show,
            onDismissRequest = onDismissRequest,
            anchor = anchor,
            backdrop = backdrop,
            anchorContent = anchorContent,
            modifier = modifier,
            sizing = sizing,
        ) {
            // 2026-11-30 用户「全局的 miuix 玻璃下拉菜单……没有把预测性返回特性接入
            // 设置里的开关」：GlassTransformPopup 是页面内联浮层，没有独立 Window，
            // 用不了 WindowDialogBackGate；且库内那个 enabled 参数没暴露
            //（反编译确认为 `show && !interactive` 算出来的）。
            // 这里靠「后注册者优先」接管返回分派 —— 详见 [InlineOverlayBackGate]。
            InlineOverlayBackGate(enabled = show, onDismissRequest = onDismissRequest)
            // 上下内边距由库的 contentPadding 负责（GlassPopupDefaults.ContentPaddingVertical）。
            MgDropdownBody(
                entries = entries,
                onDismissRequest = { if (collapseOnSelection) onDismissRequest() },
            )
        }
    }
}

/**
 * 下拉面板的内容体。
 *
 * 存在的唯一理由：miuix 的 `GlassPopupColumn` 只对前 8 个**直接子项**做高度采样
 * （`POPUP_PROBE_COUNT = 8`，行与分隔线一起计数），第 9 项起被当作不存在，
 * 面板于是比内容矮一截、最后几项只能滚动才看得到。
 *
 * 把整张菜单收进一个 `Column` 之后，交给 `GlassPopupColumn` 的直接子项恒为 1 个，
 * 采样完整，`scrollable` 再也不会真的生效。
 *
 * 视觉与交互对齐 miuix 原生菜单（[GlassPopupItem] + 分隔线，同一套默认值），
 * 结构上只保留本 App 用到的两层（分组 + 叶子项，无子菜单）。
 */
@Composable
private fun MgDropdownBody(
    entries: List<DropdownEntry>,
    onDismissRequest: () -> Unit,
) {
    val groups = remember(entries) { entries.filter { it.items.isNotEmpty() } }
    Column {
        groups.forEachIndexed { groupIndex, entry ->
            entry.items.forEachIndexed { _, item ->
                val enabled = entry.enabled && item.enabled
                GlassPopupItem(
                    text = item.text,
                    summary = item.summary,
                    enabled = enabled,
                    selected = item.selected,
                    onClick = {
                        if (enabled) {
                            item.onClick?.invoke()
                            onDismissRequest()
                        }
                    },
                )
            }
            if (groupIndex != groups.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(
                        horizontal = GlassPopupDefaults.DividerPaddingHorizontal,
                        vertical = GlassPopupDefaults.DividerPaddingVertical,
                    ),
                    thickness = GlassPopupDefaults.DividerThickness,
                )
            }
        }
    }
}

/** 顶栏玻璃按钮的圆角（胶囊）：与 `GlassTopAppBarDefaults.ButtonSize` 一半对齐。 */
internal val glassTopBarButtonCorner: Dp = 22.dp
