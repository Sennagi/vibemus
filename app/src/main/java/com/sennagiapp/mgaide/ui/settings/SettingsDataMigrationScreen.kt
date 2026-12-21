package com.sennagiapp.mgaide.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.backup.MgaideBackup
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import java.io.File

/**
 * 设置 → 数据迁移（2026-11-25 用户「能否做一个导出本质数据.zip，然后在另一个设备上导入进去
 * 做到数据手动迁移」）。
 *
 * 两件事：导出整包 `.zip`（分享出去 / 存进文件），在另一台设备选文件导入。
 * 真正的读写逻辑都在 [MgaideBackup]，这里只负责交互与结果文案。
 *
 * 为什么要有这个页面（对用户问题的直接回答）：
 *  · 云同步 / WebDAV 同步只覆盖**它自己那份载荷**里的东西，装到一个没登录同步的机器上
 *    是看不到的；而且两台设备同时连同一个远端会互相覆盖；
 *  · 这个 zip 是**离线整包**：不依赖账号、不依赖网络，导入即合并，适合换机 / 备份。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun SettingsDataMigrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel = remember { MGAideApplication.instance.sharedMusicViewModel }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    // 导入：系统文件选择器挑一个 .zip
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        status = tr("正在导入…", ja = "読み込み中…", en = "Importing…", hk = "正在匯入…")
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    // 复制到缓存再读：OpenDocument 给的 uri 只能顺序读一次，
                    // 而导入要先扫 manifest 再逐条解析
                    val tmp = File(context.cacheDir, "import_${System.currentTimeMillis()}.zip")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                    val r = MgaideBackup.import(context, viewModel, tmp)
                    tmp.delete()
                    r
                }.getOrElse {
                        MgaideBackup.ImportResult(
                            false,
                            tr("导入失败：${it.message}", ja = "読み込み失敗：${it.message}", en = "Import failed: ${it.message}", hk = "匯入失敗：${it.message}"),
                        )
                    }
            }
            status = result.message
            busy = false
        }
    }

    SettingsSecondaryPage(
        title = tr("数据迁移", ja = "データ移行", en = "Data transfer", hk = "資料移轉"),
        onBack = onBack,
    ) {
        item {
            MigrationActionCard(
                title = tr("导出数据包", ja = "データを書き出す", en = "Export data", hk = "匯出資料"),
                subtitle = tr(
                    "把收藏、曲库、播放历史、听歌时长、偏好设置等打包成一个 .zip",
                    ja = "お気に入り・曲库・再生履歴・設定などを .zip にまとめます",
                    en = "Pack favorites, library, history, listening time and prefs into one .zip",
                    hk = "把收藏、曲庫、播放歷史、聽歌時長、偏好設定等打包成一個 .zip",
                ),
                actionText = tr("导出", ja = "書き出す", en = "Export", hk = "匯出"),
                enabled = !busy,
            ) {
                busy = true
                status = tr("正在打包…", ja = "書き出し中…", en = "Packaging…", hk = "正在打包…")
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val dir = File(context.cacheDir, "mgaide_backup")
                            MgaideBackup.export(context, viewModel.backupMusicSnapshot(), dir)
                        }.getOrNull()
                    }
                    busy = false
                    if (result == null) {
                        status = tr("导出失败，请重试", ja = "書き出しに失敗しました。再試行してください", en = "Export failed, please retry", hk = "匯出失敗，請重試")
                        return@launch
                    }
                    status = tr("已导出：${result.file.name}", ja = "書き出しました：${result.file.name}", en = "Exported: ${result.file.name}", hk = "已匯出：${result.file.name}") +
                        tr("（${result.written.size} 项）", ja = "（${result.written.size} 件）", en = " (${result.written.size} items)", hk = "（${result.written.size} 項）")
                    // 直接走系统分享，用户可以存到文件、发到另一台设备
                    runCatching {
                        val uri = FileProvider.getUriForFile(
                            context,
                            context.packageName + ".fileprovider",
                            result.file,
                        )
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                send,
                                tr("导出数据包", ja = "データを書き出す", en = "Export data", hk = "匯出資料"),
                            )
                        )
                    }.onFailure {
                        status = tr("已导出到 ${result.file.absolutePath}", ja = "書き出し先：${result.file.absolutePath}", en = "Exported to ${result.file.absolutePath}", hk = "已匯出到 ${result.file.absolutePath}")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }

        item {
            MigrationActionCard(
                title = tr("导入数据包", ja = "データを読み込む", en = "Import data", hk = "匯入資料"),
                subtitle = tr(
                    "选择另一台设备导出的 .zip，与本机数据合并（不会清空本机已有内容）",
                    ja = "別端末で書き出した .zip を選び、本機のデータと統合します",
                    en = "Pick a .zip exported from another device and merge it (local data is kept)",
                    hk = "選擇另一台裝置匯出的 .zip，與本機資料合併（不會清空本機已有內容）",
                ),
                actionText = tr("导入", ja = "読み込む", en = "Import", hk = "匯入"),
                enabled = !busy,
            ) {
                runCatching { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                    .onFailure {
                        status = tr(
                            "无法打开文件选择器：${it.message}",
                            ja = "ファイル選択を開けません：${it.message}",
                            en = "Cannot open the file picker: ${it.message}",
                            hk = "無法開啟檔案選擇器：${it.message}",
                        )
                    }
            }
        }

        if (status.isNotBlank()) {
            item {
                Text(
                    text = status,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** 迁移页的一张操作卡：标题 + 说明 + 右侧按钮。 */
@Composable
private fun MigrationActionCard(
    title: String,
    subtitle: String,
    actionText: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            MigrationActionButton(
                text = actionText,
                enabled = enabled,
                onClick = onClick,
            )
        }
    }
}

/** 迁移卡右侧的小胶囊按钮（miuix 表面色，与设置页其它行内按钮同款）。 */
@Composable
private fun MigrationActionButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MiuixTheme.colorScheme.primary)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onPrimary),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = MiuixTheme.colorScheme.onPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
