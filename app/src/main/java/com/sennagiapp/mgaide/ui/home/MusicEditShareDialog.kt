package com.sennagiapp.mgaide.ui.home

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole

/**
 * 编辑态「发送」的下载进度弹窗（2026-12-12 用户口径）。
 *
 *  「点击发送后要进行所有文件下载，下载之后才弹出系统分享弹窗进行分享。下载时要弹出进度弹窗，
 *   弹窗用悬浮弹窗，底部只放一个取消下载到弹窗，然后下载进度条样式你参考一下 NExio 课程表的
 *   下载更新弹窗的进度条，底部的百分比文案我们也显示，但不用加 NExio 那个模糊特效，
 *   我们的标题叫正在下载音频，副文本……我们显示下载完成后即可分享」
 *
 * 逐条对应：
 *  · 悬浮弹窗 → [MgaideWindowDialog]（GlassDialog，全 App 统一入口）。
 *  · 进度条 → [MgDownloadProgressBar]（Nexio ProgressBar 同规格，去掉了锥形前缘光晕）。
 *  · 底部只有「取消下载」一个按钮 → 点外不可关闭、无返回键关闭，只能点它取消。
 *  · 全部下载完成由 [BatchShareFlow] 负责：它收到非空列表后拉起系统分享面板。
 *
 * @param show 弹窗显隐，由调用方持有（[MusicViewModel.batchShareRunning] 驱动）
 */
@Composable
internal fun BatchShareProgressDialog(
    viewModel: MusicViewModel,
    show: Boolean,
    onCancel: () -> Unit,
) {
    val progress by viewModel.batchShareProgress.collectAsState()
    MgaideWindowDialog(
        show = show,
        // 点外 / 返回键都不关闭：用户只能用「取消下载」终止，避免弹窗关了后台还在下
        onDismissRequest = null,
        title = tr("正在下载音频", ja = "音声をダウンロード中", en = "Downloading audio", hk = "正在下載音頻"),
        summary = tr("下载完成后即可分享", ja = "ダウンロード完了後に共有できます", en = "You can share once the download finishes", hk = "下載完成後即可分享"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(12.dp))
            MgDownloadProgressBar(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${(progress * 100).toInt()}%",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(24.dp))
            MgDialogTextButton(
                text = tr("取消下载", ja = "ダウンロードをキャンセル", en = "Cancel download", hk = "取消下載"),
                modifier = Modifier.fillMaxWidth(),
                onClick = onCancel,
                role = GlassDialogButtonRole.Normal,
            )
        }
    }
}

/**
 * 编辑态「发送」：依次下载 [items] 全部音频，齐了以后拉起系统多选分享面板。
 *
 * 复用单曲分享同一条 [MusicViewModel.downloadMusicForShare] 链路：已下载的直接命中
 * MediaStore，只有缺的那几首真正走网络；任一首失败整体不分享（已下的保留在下载目录）。
 */
internal fun startBatchShare(
    context: android.content.Context,
    viewModel: MusicViewModel,
    items: List<com.sennagiapp.mgaide.data.model.MusicItem>,
) {
    if (items.isEmpty()) return
    viewModel.shareBatch(items) { uris ->
        if (uris.isNullOrEmpty()) {
            android.widget.Toast.makeText(
                context,
                tr("下载失败", ja = "ダウンロードに失敗しました", en = "Download failed", hk = "下載失敗"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return@shareBatch
        }
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "audio/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            val clip = ClipData.newRawUri("audio", uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(
                shareIntent,
                tr("分享音频", ja = "音声を共有", en = "Share audio", hk = "分享音頻")
            )
        )
    }
}

