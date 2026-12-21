package com.sennagiapp.mgaide.ui.components

import android.os.Build
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

/**
 * 悬浮 WindowDialog 的预测性返回开关接入。
 *
 * miuix WindowDialog 内置了不受开关控制的预测性返回动画（DialogContentLayout 的
 * NavigationBackHandler + backProgress 缩放位移）。该组件在弹窗窗口的
 * OnBackInvokedDispatcher 上注册普通返回回调（后注册者优先，压过 Compose Dialog
 * 自己的预测回调），使「预测性返回」开关关闭时返回直接关闭弹窗、不触发预测动画；
 * 开关打开时不注册任何回调，miuix 内置预测性返回自然生效。
 *
 * 必须放在 WindowDialog 的 content 内部调用（才能拿到弹窗自己的窗口）。
 */
@Composable
fun WindowDialogBackGate(onDismissRequest: () -> Unit) {
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val view = LocalView.current
    DisposableEffect(view, predictiveBackEnabled) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        if (dialogWindow != null && Build.VERSION.SDK_INT >= 33 && !predictiveBackEnabled) {
            val dispatcher = dialogWindow.onBackInvokedDispatcher
            val callback = OnBackInvokedCallback { currentOnDismissRequest() }
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            onDispose { dispatcher.unregisterOnBackInvokedCallback(callback) }
        } else {
            onDispose { }
        }
    }
}
