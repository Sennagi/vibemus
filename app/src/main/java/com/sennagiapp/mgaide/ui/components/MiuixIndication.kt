package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

/**
 * Provides Miuix rectangular-dim press feedback for its content (replaces Material ripple).
 * Intended for dialogs, list items and other Miuix-style press surfaces.
 */
@Composable
fun MiuixIndicationProvider(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)
    ) {
        content()
    }
}
