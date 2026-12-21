// 返回键可关闭的 miuix Window 系浮层包装。
// miuix 官方 Window* 浮层内部统一使用 platformDialogProperties()，其
// DialogProperties(dismissOnBackPress = false, ...)（库内 Utils.android.kt:56）导致
// 预测性返回关闭时（用独立窗口浮层），系统返回键无法触发 onDismissRequest，
// 只能点击空白处关闭。以下包装与库实现一致，仅把 dismissOnBackPress 打开。
package com.sennagiapp.mgaide.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import top.yukonga.miuix.kmp.basic.DropdownColors
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.mgaide.layout.CascadingListPopupLayout
import top.yukonga.miuix.kmp.mgaide.layout.ListPopupLayout
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.utils.RemovePlatformDialogDefaultEffects

/** [top.yukonga.miuix.kmp.window.WindowCascadingListPopup] 的返回键可关闭版本。 */
@Composable
internal fun BackDismissCascadingListPopup(
    show: Boolean,
    entries: List<DropdownEntry>,
    onDismissRequest: () -> Unit,
    popupModifier: Modifier = Modifier,
    onDismissFinished: (() -> Unit)? = null,
    popupPositionProvider: PopupPositionProvider = ListPopupDefaults.DropdownPositionProvider,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.End,
    enableWindowDim: Boolean = true,
    maxHeight: Dp? = null,
    minWidth: Dp = 200.dp,
    dropdownColors: DropdownColors = DropdownDefaults.dropdownColors(),
    collapseOnSelection: Boolean = true,
) {
    val currentOnDismissRequest = rememberUpdatedState(onDismissRequest)

    CascadingListPopupLayout(
        show = show,
        popupHost = { visible, hostContent ->
            if (visible) {
                Dialog(
                    onDismissRequest = { currentOnDismissRequest.value() },
                    properties = DialogProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false,
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ) {
                    RemovePlatformDialogDefaultEffects()
                    hostContent()
                    // 放在 hostContent 之后：Compose 的 Dialog 自己在弹窗窗口上注册的是**预测性**
                    // 返回回调（跟手缩放/位移），不受应用内「预测性返回」开关控制 —— 关掉开关时
                    // 这条浮层仍会播预测动画。同 WindowDialogBackGate 的口径：后注册者优先，
                    // 用它注册普通回调压掉预测回调，返回即直接关闭。
                    WindowDialogBackGate(onDismissRequest = { currentOnDismissRequest.value() })
                }
            }
        },
        entries = entries,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        popupModifier = popupModifier,
        popupPositionProvider = popupPositionProvider,
        alignment = alignment,
        enableWindowDim = enableWindowDim,
        maxHeight = maxHeight,
        minWidth = minWidth,
        dropdownColors = dropdownColors,
        collapseOnSelection = collapseOnSelection,
    )
}

/** [top.yukonga.miuix.kmp.window.WindowListPopup] 的返回键可关闭版本。 */
@Composable
internal fun BackDismissListPopup(
    show: Boolean,
    popupModifier: Modifier = Modifier,
    popupPositionProvider: PopupPositionProvider = ListPopupDefaults.DropdownPositionProvider,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.Start,
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    maxHeight: Dp? = null,
    minWidth: Dp = ListPopupDefaults.MinWidth,
    content: @Composable () -> Unit,
) {
    val currentOnDismissRequest = rememberUpdatedState(onDismissRequest)

    ListPopupLayout(
        show = show,
        popupHost = { visible, hostContent ->
            if (visible) {
                Dialog(
                    onDismissRequest = { currentOnDismissRequest.value?.invoke() },
                    properties = DialogProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false,
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ) {
                    RemovePlatformDialogDefaultEffects()
                    hostContent()
                    // 同上：关掉「预测性返回」开关时，返回直接关闭浮层，不播 Compose Dialog 自带的预测动画
                    WindowDialogBackGate(onDismissRequest = { currentOnDismissRequest.value?.invoke() })
                }
            }
        },
        popupModifier = popupModifier,
        popupPositionProvider = popupPositionProvider,
        alignment = alignment,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        maxHeight = maxHeight,
        minWidth = minWidth,
        content = {
            CompositionLocalProvider(
                LocalDismissState provides {
                    currentOnDismissRequest.value?.invoke()
                },
            ) {
                content()
            }
        },
    )
}
