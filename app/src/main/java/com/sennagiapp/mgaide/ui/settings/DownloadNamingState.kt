package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.download.DownloadNamingMode
import com.sennagiapp.mgaide.download.KeyDownloadNamingMode
import com.sennagiapp.mgaide.download.getDownloadNamingMode

@Composable
fun rememberDownloadNamingMode(): MutableState<DownloadNamingMode> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(getDownloadNamingMode(context)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KeyDownloadNamingMode) state.value = getDownloadNamingMode(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}
