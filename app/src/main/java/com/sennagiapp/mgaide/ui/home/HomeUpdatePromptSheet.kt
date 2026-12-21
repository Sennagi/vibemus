package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.update.enqueueUpdateApkDownload
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.Text
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

internal data class HomeUpdateLogEntry(
    val version: String,
    val link: String? = null,
    val linktype: String? = null,
    val date: String,
    val type: String,
    val changes: List<String>
)

internal fun normalizeHttpUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
}

internal fun parseVersionKey(raw: String): Long {
    val cleaned =
        raw
            .replace("Android_Ver", "", ignoreCase = true)
            .replace("MG Aide", "", ignoreCase = true)
            .replace(',', '.')
            .replace(Regex("[^0-9.]"), "")
            .trim('.')
    val parts = cleaned.split('.').filter { it.isNotBlank() }
    val major = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
    return major.toLong() * 1_000_000L + minor.toLong() * 1_000L + patch.toLong()
}

internal fun extractVersionNumber(raw: String): String {
    val cleaned =
        raw
            .replace("Android_Ver", "", ignoreCase = true)
            .replace("MG Aide", "", ignoreCase = true)
            .replace(',', '.')
            .replace(Regex("[^0-9.]"), "")
            .trim('.')
    return cleaned.ifBlank { raw }
}

internal suspend fun fetchLatestAndroidUpdate(client: OkHttpClient): HomeUpdateLogEntry? {
    val url = "https://cdn.lightxi.com/cloudreve/uploads/2025/08/12/lU019c6b_changelog-data.json"
    val body =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
        }
    val listType = object : TypeToken<List<HomeUpdateLogEntry>>() {}.type
    val parsed = AppJson.gson.fromJson<List<HomeUpdateLogEntry>>(body, listType).orEmpty()
    val androidItems = parsed.filter { it.type.equals("Android", ignoreCase = true) }
    return androidItems.maxByOrNull { parseVersionKey(it.version) }
}

internal fun isWifiConnected(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}

internal fun enqueueUpdateDownload(context: Context, url: String, version: String): Long? {
    return enqueueUpdateApkDownload(context, url, version)
}

@Composable
internal fun HomeUpdatePromptSheet(
    entry: HomeUpdateLogEntry,
    actionText: String,
    onPrimaryAction: () -> Unit,
    autoDismissSignal: Int,
    onDismissRequest: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    var showDialog by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismissRequest) }

    // 等退出动画播完后再执行外层动作，避免弹窗被立即移出组合导致动画被截断
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            delay(400)
            pendingAction()
        }
    }

    val dismiss: (() -> Unit) -> Unit = { after ->
        pendingAction = after
        showDialog = false
    }

    LaunchedEffect(autoDismissSignal) {
        if (autoDismissSignal <= 0) return@LaunchedEffect
        dismiss(onDismissRequest)
    }

    MgaideWindowDialog(
        show = showDialog,
        title = tr("发现新版本", ja = "新しいバージョンがあります", en = "New version available", hk = "發現新版本"),
        summary = tr("最新版本: ${extractVersionNumber(entry.version)}", ja = "最新バージョン: ${extractVersionNumber(entry.version)}", en = "Latest version: ${extractVersionNumber(entry.version)}", hk = "最新版本: ${extractVersionNumber(entry.version)}"),
        onDismissRequest = {
            pendingAction = onDismissRequest
            showDialog = false
        }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate {
            pendingAction = onDismissRequest
            showDialog = false
        }
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val body = entry.changes.filter { it.isNotBlank() }.joinToString("\n") { "- $it" }
                if (body.isNotBlank()) {
                    // 更新日志限定在固定高度内滚动，避免内容过长把底部按钮顶走
                    Text(
                        text = body,
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier
                            .padding(bottom = 16.dp)
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MgDialogTextButton(
                        text = tr("稍后", ja = "あとで", en = "Later", hk = "遲啲"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            dismiss(onDismissRequest)
                        },
                        role = GlassDialogButtonRole.Normal,
                    )
                    MgDialogTextButton(
                        text = actionText,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            dismiss {
                                onPrimaryAction()
                                onDismissRequest()
                            }
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

internal fun handleUpdatePrimaryAction(
    context: Context,
    entry: HomeUpdateLogEntry
): Long? {
    val link = entry.link?.let(::normalizeHttpUrl)
    val kind = entry.linktype?.trim().orEmpty().lowercase()
    val version = extractVersionNumber(entry.version)
    if (kind == "down" && link != null) {
        return enqueueUpdateDownload(context, link, version)
    }
    (link ?: normalizeHttpUrl("mgaide.rth2.xyz"))?.let { url ->
        openInExternalBrowser(context, url)
    }
    return null
}
