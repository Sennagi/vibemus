package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import android.os.Build
import android.app.DownloadManager
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.CircularProgressIndicator
import com.sennagiapp.mgaide.ui.theme.AppIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.BuildConfig
import top.yukonga.miuix.kmp.basic.Switch
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import com.sennagiapp.mgaide.update.enqueueUpdateApkDownload
import com.sennagiapp.mgaide.update.launchApkInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import okhttp3.OkHttpClient
import okhttp3.Request
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

@Composable

internal fun SettingsUpdateScreen(onBack: () -> Unit, forceUpdate: Boolean = false) {

    // 强制升级：吃掉系统返回（含手势预测性返回），且不显示左上返回键
    androidx.activity.compose.BackHandler(enabled = forceUpdate) { }

    val context = LocalContext.current

    val navController = LocalNavController.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }



    fun normalizeHttpUrl(raw: String): String? {

        val trimmed = raw.trim()

        if (trimmed.isBlank()) return null

        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"

    }



    var homePromptEnabled by remember { mutableStateOf(prefs.getBoolean("update_home_prompt_enabled", true)) }

    var idleDownloadEnabled by remember { mutableStateOf(prefs.getBoolean("update_idle_download_enabled", false)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            when (key) {

                "update_home_prompt_enabled" -> homePromptEnabled = p.getBoolean(key, true)

                "update_idle_download_enabled" -> idleDownloadEnabled = p.getBoolean(key, false)

            }

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }



    val client = remember { AppHttp.client }

    var isLoading by remember { mutableStateOf(true) }

    var latest by remember { mutableStateOf<UpdateLogEntry?>(null) }

    var errorText by remember { mutableStateOf<String?>(null) }



    suspend fun fetchLatestAndroidLog() {

        isLoading = true

        errorText = null

        val url = "https://cdn.lightxi.com/cloudreve/uploads/2025/08/12/lU019c6b_changelog-data.json"

        val body =

            withContext(Dispatchers.IO) {

                val req = Request.Builder().url(url).get().build()

                client.newCall(req).execute().use { resp ->

                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")

                    resp.body?.string().orEmpty()

                }

            }

        val listType = object : TypeToken<List<UpdateLogEntry>>() {}.type

        val parsed = AppJson.gson.fromJson<List<UpdateLogEntry>>(body, listType).orEmpty()

        val androidItems = parsed.filter { it.type.equals("Android", ignoreCase = true) }

        latest = androidItems.maxByOrNull { parseVersionKey(it.version) }

        isLoading = false

    }



    LaunchedEffect(Unit) {

        runCatching { fetchLatestAndroidLog() }

            .onFailure {

                isLoading = false

                errorText = it.message ?: tr("更新检查失败", ja = "アップデートの確認に失敗しました", en = "Failed to check for updates", hk = "更新檢查失敗")

            }

    }



    val currentVersion = BuildConfig.VERSION_NAME

    val currentKey = remember(currentVersion) { parseVersionKey(currentVersion) }

    val latestKey = remember(latest?.version) { parseVersionKey(latest?.version.orEmpty()) }

    val hasNew = latest != null && latestKey > currentKey

    val latestVersionText = latest?.version?.let { extractVersionNumber(it) } ?: currentVersion

    val statusTitle = when {

        isLoading -> tr("正在检查更新", ja = "アップデートを確認中", en = "Checking for updates", hk = "正在檢查更新")

        errorText != null -> tr("检查更新失败", ja = "確認に失敗しました", en = "Update check failed", hk = "檢查更新失敗")

        hasNew -> tr("有新版本", ja = "新バージョンあり", en = "New version available", hk = "有新版本")

        else -> tr("已是最新版", ja = "最新版です", en = "Up to date", hk = "已是最新版")

    }

    val statusTitleColor =

        when {

            hasNew -> MaterialTheme.colorScheme.primary

            errorText != null -> MaterialTheme.colorScheme.error

            else -> MaterialTheme.colorScheme.onBackground

        }



    val updateInstallScope = rememberCoroutineScope()

    var downloadState by remember { mutableStateOf(UpdateDownloadState.Idle) }

    var downloadProgress by remember { mutableStateOf(0f) }

    var downloadId by remember { mutableStateOf<Long?>(null) }



    LaunchedEffect(downloadId) {

        val id = downloadId ?: return@LaunchedEffect

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return@LaunchedEffect

        var missedPolls = 0

        var failureReason = Int.MIN_VALUE

        while (true) {

            val row = runCatching {

                dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->

                    if (!c.moveToFirst()) null

                    else UpdateDownloadRow(

                        status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),

                        total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),

                        soFar = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),

                        reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)),

                    )

                }

            }.getOrNull()

            if (row == null) {

                // 个别 ROM 下载中途 query 会短暂拿不到行：连续多次才判失败，避免把进行中的下载误报成失败

                missedPolls++

                if (missedPolls >= 5) {

                    downloadState = UpdateDownloadState.Failed

                    break

                }

            } else {

                missedPolls = 0

                downloadProgress = if (row.total > 0L) row.soFar.toFloat() / row.total.toFloat() else -1f

                when (row.status) {

                    DownloadManager.STATUS_SUCCESSFUL -> {

                        downloadState = UpdateDownloadState.Success

                        downloadProgress = 1f

                        break

                    }

                    DownloadManager.STATUS_FAILED -> {

                        failureReason = row.reason

                        downloadState = UpdateDownloadState.Failed

                        break

                    }

                    else -> Unit

                }

            }

            delay(300L)

        }

        if (downloadState == UpdateDownloadState.Failed) {

            // 失败要有可读反馈：原先只有按钮闪一下错误配色（0.9s）就复原，用户以为"没反应/下载不了"

            Toast.makeText(
                context,

                when (failureReason) {

                    DownloadManager.ERROR_FILE_ALREADY_EXISTS -> tr("下载目录已存在同名文件", ja = "ダウンロード先に同名ファイルが既に存在します", en = "A file with the same name already exists in the download folder", hk = "下載目錄已存在同名文件")

                    DownloadManager.ERROR_INSUFFICIENT_SPACE -> tr("存储空间不足，无法下载", ja = "空き容量が足りずダウンロードできません", en = "Not enough storage to download", hk = "存儲空間不足，無法下載")

                    DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> tr("下载链接响应异常，请稍后重试", ja = "ダウンロードURLの応答が異常です。しばらくしてから再試行してください", en = "The download link responded abnormally. Please try again later", hk = "下載鏈接響應異常，請稍後重試")

                    DownloadManager.ERROR_HTTP_DATA_ERROR -> tr("下载链接响应异常，请稍后重试", ja = "ダウンロードURLの応答が異常です。しばらくしてから再試行してください", en = "The download link responded abnormally. Please try again later", hk = "下載鏈接響應異常，請稍後重試")

                    DownloadManager.ERROR_DEVICE_NOT_FOUND -> tr("未找到存储设备", ja = "ストレージが見つかりません", en = "Storage device not found", hk = "未找到存儲設備")

                    else -> tr("下载失败，请稍后重试", ja = "ダウンロードに失敗しました。しばらくしてから再試行してください", en = "Download failed. Please try again later", hk = "下載失敗，請稍後重試")

                },

                Toast.LENGTH_LONG,

            ).show()

        }

        // 成功/失败状态停留 2s 再复位（原先 0.9s，成功勾一闪而过像没生效）

        delay(2000L)

        downloadState = UpdateDownloadState.Idle

        downloadProgress = 0f

        downloadId = null

    }



    fun enqueueDownload(url: String, version: String) {

        val id = enqueueUpdateApkDownload(context, url, version)

        if (id != null) {

            downloadState = UpdateDownloadState.Downloading

            downloadProgress = -1f

            downloadId = id

            updateInstallScope.launch {

                val apkUri = com.sennagiapp.mgaide.update.awaitDownloadedApkUri(context, id)

                if (apkUri != null) com.sennagiapp.mgaide.update.launchApkInstaller(context, apkUri)

            }

        } else {

            downloadState = UpdateDownloadState.Failed

        }

    }



    fun handlePrimaryAction() {

        val item = latest ?: return

        val link = item.link?.let(::normalizeHttpUrl)

        val kind = item.linktype?.trim().orEmpty().lowercase()

        if (link.isNullOrBlank()) return

        if (kind == "down") {

            enqueueDownload(link, latestVersionText)

        } else {

            openInExternalBrowser(context, link)

        }

    }



    SettingsSecondaryPage(

        title = tr("更新", ja = "アップデート", en = "Updates", hk = "更新"),

        onBack = onBack,

        hideBackButton = forceUpdate

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),


            ) {

                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp, vertical = 14.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = statusTitle,

                            color = statusTitleColor,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = "MG Aide $latestVersionText",

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                    }



                    // 下载按钮常驻（2026-10-24 用户口径）：不再仅"有新版本"时开放，
                    // 只要更新日志提供了下载/链接就随时可下（同版本重装也走唯一文件名）
                    if (latest?.link != null) {

                        Spacer(modifier = Modifier.width(12.dp))

                        val isDownloading = downloadState == UpdateDownloadState.Downloading

                        // 市场同款变形按钮（2026-10-27 用户口径：直接复刻资源市场页那套，
                        // 之前那版"恒定胶囊 + 内部填充条"没有形状动画，要的就是能变成圈）：
                        // 下载中收窄成进度圆（中心小方块取消下载），完成后沿同一补间涨回胶囊显示「安装」，
                        // 宽度 / 底色 / 内容三者共用 200ms 补间，圆↔胶囊形状连续不跳变；
                        // 其余状态显示「下载」（常驻，随时可下）

                        // 播放界面「下载歌曲」同款按钮（2026-11-06 用户口径：更新页下载按钮
                        // 换成播放界面的图标与动画逻辑）：AnimatedContent 交错过渡（旧图标
                        // 先收、新图标再长出）—— 下载中收成 28dp 进度环（进度 200ms 补间，
                        // 中心 10dp 方块点击取消）；空闲/失败显示下载图标；成功切「安装」。
                        // 动效参数与 PlayerOverlayScreen 的 playerControlIconTransition 逐项一致。
                        AnimatedContent(
                            targetState = downloadState,
                            transitionSpec = {
                                (
                                    fadeIn(tween(180, delayMillis = 130, easing = LinearOutSlowInEasing)) +
                                        scaleIn(
                                            tween(180, delayMillis = 130, easing = LinearOutSlowInEasing),
                                            initialScale = 0.6f,
                                        )
                                    ).togetherWith(
                                    fadeOut(tween(120, delayMillis = 20, easing = LinearEasing)) +
                                        scaleOut(tween(140, easing = LinearOutSlowInEasing), targetScale = 0.5f),
                                ).using(SizeTransform(clip = false))
                            },
                            label = "updateDownloadStateIcon",
                        ) { state ->
                            if (state == UpdateDownloadState.Downloading) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // 进度平滑：下载回调是分块跳变的，环上做 200ms 补间（与播放页同口径）
                                    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = downloadProgress.coerceIn(0f, 1f),
                                        animationSpec = androidx.compose.animation.core.tween(200),
                                        label = "updateDownloadRing",
                                    )
                                    CircularProgressIndicator(
                                        progress = { animatedProgress },
                                        modifier = Modifier.size(28.dp),
                                        color = MiuixTheme.colorScheme.primary,
                                        strokeWidth = 2.5.dp,
                                        trackColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.25f),
                                        // 轨道缺口归零，保持圆环连贯（与播放页下载圈同款观感）
                                        gapSize = 0.dp,
                                    )
                                    // 中心小方块：点击取消下载（DownloadManager remove）
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MiuixTheme.colorScheme.primary)
                                            .clickable {
                                                downloadId?.let { id ->
                                                    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                                                    runCatching { dm?.remove(id) }
                                                    downloadState = UpdateDownloadState.Idle
                                                    downloadProgress = 0f
                                                    downloadId = null
                                                }
                                            },
                                    )
                                }
                            } else if (state == UpdateDownloadState.Success && downloadId != null) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.primary)
                                        .clickable {
                                            // 下载完成：直接拉起安装器
                                            updateInstallScope.launch {
                                                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                                                val uri = downloadId?.let { id ->
                                                    runCatching { dm?.getUriForDownloadedFile(id) }.getOrNull()
                                                }
                                                if (uri != null) launchApkInstaller(context, uri)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tr("安装", ja = "インストール", en = "Install", hk = "安裝"),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { handlePrimaryAction() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(AppIcons.ResId_Download),
                                        contentDescription = tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                                        tint = MiuixTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                    }

                }



                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp, vertical = 10.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = tr("首页弹窗提示", ja = "ホーム通知", en = "Home prompt", hk = "首頁彈窗提示"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("开启后在首页进行第一时间提醒", ja = "オンにするとホーム画面でいち早く通知します", en = "Prompts on the home screen as soon as an update lands", hk = "開啟後在首頁進行第一時間提醒"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = homePromptEnabled,

                        onCheckedChange = { enabled ->

                            prefs.edit().putBoolean("update_home_prompt_enabled", enabled).apply()

                        }

                    )

                }



                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(horizontal = 16.dp, vertical = 10.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = tr("闲时下载", ja = "アイドル時ダウンロード", en = "Idle download", hk = "閒時下載"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("自动在 WLAN 下下载最新版，下载完成后提示更新", ja = "WLAN 接続時に最新版を自動ダウンロードし、完了後に通知します", en = "Downloads the latest version over WLAN automatically, then prompts to update", hk = "自動在 WLAN 下下載最新版，下載完成後提示更新"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = idleDownloadEnabled,

                        onCheckedChange = { enabled ->

                            prefs.edit().putBoolean("update_idle_download_enabled", enabled).apply()

                        }

                    )

                }



                if (errorText != null) {

                    Text(

                        text = errorText.orEmpty(),

                        color = MaterialTheme.colorScheme.onSurfaceVariant,

                        fontSize = 12.sp,

                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp)

                    )

                }

            }

        }



        // 分组间距与设置页一致（itemSpacing 12dp），不再叠加额外 Spacer
        item {

            val item = latest

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),


            ) {

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {

                    Row(

                        modifier = Modifier.fillMaxWidth(),

                        verticalAlignment = Alignment.Bottom

                    ) {

                        Text(

                            text = latestVersionText,

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 26.sp,

                            fontWeight = FontWeight.Bold

                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(

                            text = item?.date.orEmpty(),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp

                        )

                    }



                    Spacer(modifier = Modifier.height(10.dp))



                    val changes = item?.changes.orEmpty()

                    changes.forEach { line ->

                        val changeItem = parseChangeItem(line)

                        Row(

                            modifier = Modifier

                                .fillMaxWidth()

                                .padding(vertical = 4.dp),

                            verticalAlignment = Alignment.Top

                        ) {

                            if (changeItem.tag.isNotEmpty()) {

                                ChangeTagBadge(tag = changeItem.tag)

                                Spacer(modifier = Modifier.width(8.dp))

                            }

                            Text(

                                text = changeItem.content,

                                color = MaterialTheme.colorScheme.onSurfaceVariant,

                                fontSize = 14.sp,

                                lineHeight = 22.sp,

                                modifier = Modifier.weight(1f)

                            )

                        }

                    }



                    Spacer(modifier = Modifier.height(14.dp))



                    Surface(

                        onClick = {

                            navController?.push(Route.ChangelogList)

                        },

                        shape = RoundedCornerShape(16.dp),

                        color = MiuixTheme.colorScheme.surface,

                        modifier = Modifier

                            .fillMaxWidth()

                            .height(52.dp)

                    ) {

                        Box(contentAlignment = Alignment.Center) {

                            Text(

                                text = tr("查看所有更新日志", ja = "すべての更新履歴を見る", en = "View all changelogs", hk = "查看所有更新日誌"),

                                color = MaterialTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                fontWeight = FontWeight.Bold

                            )

                        }

                    }

                }

            }

        }

    }

}

/** DownloadManager 轮询行（status/total/soFar/reason 一次读出，避免多次 getColumnIndexOrThrow） */
private data class UpdateDownloadRow(
    val status: Int,
    val total: Long,
    val soFar: Long,
    val reason: Int,
)

