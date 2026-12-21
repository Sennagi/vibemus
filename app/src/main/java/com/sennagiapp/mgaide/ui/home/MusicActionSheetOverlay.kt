package com.sennagiapp.mgaide.ui.home

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 歌曲详情弹窗的**全局宿主**（挂在 NavGraph 根 Box，渲染在播放界面之上）。
 *
 * 本地播放器版：保留「播放 / 下一首 / 收藏 / 添加到歌单 / 分享」。
 * 原版的下载、冷藏、查看封面（媒体查看器）随在线功能删除；
 * 「添加到歌单」走本地歌单（MinePlaylistStore）；分享直接用 MediaStore 的 content URI。
 *
 * 弹窗走 `renderInComposition = true`（不开 Dialog 窗口），层级由 NavGraph 的 zIndex(5f) 保证：
 * 弹窗 > 播放界面（4f）> 过渡合成器（4.2f）> 页面。
 */
@Composable
internal fun MusicActionSheetOverlay(
    viewModel: MusicViewModel,
    @Suppress("UNUSED_PARAMETER") hideWhenViewerOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val trigger = LocalMusicActionSheetTrigger.current

    var item by remember { mutableStateOf<MusicItem?>(null) }
    // 供"下一首"用的列表：缺省就单曲
    var playlist by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    // 「添加到歌单」底部弹窗开关
    var addToPlaylistOpen by remember { mutableStateOf(false) }

    LaunchedEffect(trigger.value) {
        val t = trigger.value
        if (t != null) {
            item = t
            playlist = emptyList()
            trigger.value = null
        }
    }

    val target = item ?: return

    val favoritesList by viewModel.favoritesList.collectAsState()
    val isFavorite = favoritesList.any { it.title == target.title && it.artist == target.artist }

    // 弹窗层自己处理返回键：必须走弹窗内部的关闭流程（写关闭请求 → 播完退出动画 → 才清空 item）
    val closeRequest = remember { MutableStateFlow(false) }
    BackHandler(enabled = true) { closeRequest.value = true }

    Box(modifier = modifier.fillMaxSize()) {
        MusicActionSheet(
            musicItem = target,
            backdrop = null,
            isFavorite = isFavorite,
            shareButtonState = ShareButtonState.Idle,
            shareProgress = 0f,
            renderInComposition = true,
            externalCloseRequest = closeRequest,
            onDismissRequest = { item = null },
            onPlayClick = {
                val list = playlist.ifEmpty { listOf(target) }
                viewModel.playMusic(target, list)
                item = null
            },
            onAddToPlaylistClick = {
                viewModel.addToNext(target)
                Toast.makeText(context, tr("已加入下一首", ja = "次に再生に追加しました", en = "Added to play next", hk = "已加入下一首"), Toast.LENGTH_SHORT).show()
                item = null
            },
            // 「添加到歌单」：先收起歌曲详情弹窗，再弹歌单选择（MGAide 同款：弹窗套弹窗）
            onAddToPlaylistSheetClick = {
                item = null
                addToPlaylistOpen = true
            },
            onFavoriteClick = { viewModel.toggleFavorite(target) },
            onShareClick = {
                val raw = target.url?.trim().orEmpty()
                val uri = raw.toUriOrNull()
                if (uri == null) {
                    Toast.makeText(context, tr("该文件已不存在", ja = "このファイルは存在しません", en = "This file no longer exists", hk = "該文件已不存在"), Toast.LENGTH_SHORT).show()
                    return@MusicActionSheet
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri("audio", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, tr("分享音频", ja = "音声を共有", en = "Share audio", hk = "分享音頻")))
                }.onFailure {
                    it.printStackTrace()
                    Toast.makeText(context, tr("分享失败", ja = "共有に失敗しました", en = "Share failed", hk = "分享失敗"), Toast.LENGTH_SHORT).show()
                }
            },
            onShareCancelClick = {},
        )
    }

    // 「添加到歌单」底部弹窗（歌曲详情弹窗已收起后弹出，退场动画不冲突）
    if (addToPlaylistOpen) {
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            AddToPlaylistSheet(
                songs = listOf(target),
                onDismissRequest = { addToPlaylistOpen = false },
            )
        }
    }
}

/** 把 MusicItem.url（content:// 或 file 路径）解析成可分享的 Uri。 */
private fun String.toUriOrNull(): Uri? = runCatching {
    when {
        startsWith("content://") || startsWith("file://") -> Uri.parse(this)
        startsWith("/") -> Uri.fromFile(java.io.File(this))
        else -> null
    }
}.getOrNull()
