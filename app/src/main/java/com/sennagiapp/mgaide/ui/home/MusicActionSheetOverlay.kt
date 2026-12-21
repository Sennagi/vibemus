package com.sennagiapp.mgaide.ui.home

import android.content.ClipData
import android.content.Context
import android.content.Intent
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
import com.sennagiapp.mgaide.nav.LocalColdStorageTrigger
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 歌曲详情弹窗的**全局宿主**（挂在 NavGraph 根 Box，渲染在播放界面之上）。
 *
 * 为什么必须在这里而不是 HomeScreen 里：
 * 层级要求是「媒体查看器 > 弹窗 > 播放界面」。播放界面（[FullScreenPlayerOverlay]）渲染在
 * NavDisplay **之上**，而 HomeScreen 在 NavDisplay **内部** —— 弹窗若留在 HomeScreen，
 * 就永远被播放界面盖住。
 *
 * 弹窗本身走 `renderInComposition = true`（不开 Dialog 窗口）：
 * Dialog 是独立 Android 窗口，永远浮在 Activity 之上，页面（媒体查看器）盖不住它。
 *
 * 三层顺序最终由三点保证：
 * 1. 本组件在 NavGraph 里排在 FullScreenPlayerOverlay **之后**（+ zIndex(5f)）→ 弹窗 > 播放界面；
 * 2. 弹窗不用 Dialog 窗口（Composition overlay）→ 页面才有机会盖住它；
 * 3. [hideWhenViewerOpen] 为 true 时整体隐藏 → 查看页压栈期间让位，返回后原样恢复。
 *
 * 所有状态都来自 [MusicViewModel]（分享/下载/收藏/冷藏），因此不依赖 HomeScreen 的局部作用域。
 */
@Composable
internal fun MusicActionSheetOverlay(
    viewModel: MusicViewModel,
    /** 栈顶是媒体查看器/视频播放器时为 true —— 弹窗让位，避免与查看页抢层级 */
    hideWhenViewerOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val trigger = LocalMusicActionSheetTrigger.current

    // 当前要展示的歌曲。两个入口共用：
    // ① HomeScreen 各列表长按 → 写 selectedMusicItem（经 LocalMusicActionSheetTrigger）
    // ② 播放界面长按 → musicActionSheetTrigger
    var item by remember { mutableStateOf<MusicItem?>(null) }
    // 供"下一首"用的列表（HomeScreen 传过来的当前列表；缺省就单曲）
    var playlist by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    // 「添加到歌单」选择弹窗（2026-12-15）：非空时在歌曲详情弹窗之上弹出歌单选择
    var addToPlaylistTarget by remember { mutableStateOf<MusicItem?>(null) }

    // 播放界面触发
    LaunchedEffect(trigger.value) {
        val t = trigger.value
        if (t != null) {
            item = t
            playlist = emptyList()
            trigger.value = null
        }
    }

    val target = item ?: return

    // 「添加到歌单」歌单选择弹窗：包在 RootOverlay 里（与音乐库编辑底栏同一套弹窗）。
    // 只在选择弹窗打开时才有内容；它退出（选完歌单 / 点 × / 返回）后把 item 清掉。
    if (addToPlaylistTarget != null) {
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            AddToPlaylistSheet(
                songs = listOf(addToPlaylistTarget!!),
                onDismissRequest = {
                    addToPlaylistTarget = null
                    item = null
                },
            )
        }
    }

    val favoritesList by viewModel.favoritesList.collectAsState()
    val fmFavoritesList by viewModel.fmFavoritesList.collectAsState()
    val downloadedFiles by viewModel.downloadedFiles.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val currentDownloadItem by viewModel.currentDownloadItem.collectAsState()
    val shareState by viewModel.shareState.collectAsState()
    val shareProgress by viewModel.shareProgress.collectAsState()

    val isFavorite = if (viewModel.isFM(target)) {
        fmFavoritesList.any { it.title == target.title && it.artist == target.artist }
    } else {
        favoritesList.any { it.title == target.title && it.artist == target.artist }
    }

    // 冷藏状态（响应式）：coldStorage 是 stableKey → 解锁时间戳 的映射。
    // 未冷藏 → 弹窗显示「冷藏」行（写 coldStorageTrigger 调起全局 ColdStorageDialog，
    // 与播放界面同款）；已冷藏 → 显示「立刻解冻」行 + 剩余时长。
    val coldStorageMap by viewModel.coldStorage.collectAsState()
    val targetStableKey = remember(target) { target.stableKey() }
    val coldStorageUnlockTime = coldStorageMap[targetStableKey]
    val isTargetColdStored =
        coldStorageUnlockTime != null && System.currentTimeMillis() < coldStorageUnlockTime
    val coldStorageTrigger = LocalColdStorageTrigger.current

    val expectedFileName = remember(target.title, target.artist) { viewModel.getFileName(target) }
    val expectedBaseName = remember(expectedFileName) { expectedFileName.removeSuffix(".mp3") }
    val isDownloadedOnDisk = remember(downloadedFiles, expectedFileName, expectedBaseName) {
        downloadedFiles.any { fileItem ->
            val name = fileItem.tips ?: fileItem.url?.let { path -> java.io.File(path).name }
            name == expectedFileName || (
                !expectedBaseName.isBlank() &&
                    name != null &&
                    name.startsWith(expectedBaseName) &&
                    name.endsWith(".mp3")
                )
        }
    }
    val isDownloadedEffective =
        isDownloadedOnDisk || (downloadState == ShareButtonState.Success && currentDownloadItem == target)
    val isDownloadingOrSuccess = downloadState != ShareButtonState.Idle && currentDownloadItem == target

    // 弹窗层自己处理返回键（不再有 Dialog 的窗口级拦截）。
    // ⚠️ 查看页压栈时**不拦截**：那时按返回应该先关查看页，而不是关弹窗。
    //
    // ⚠️ 必须走弹窗内部的关闭流程（写关闭请求 → MusicActionSheet 播完 400ms 退出动画
    // → 才执行 onDismissRequest 清空 item）。直接 `item = null` 会让弹窗被瞬间移除，
    // 没有返回动画 —— 那是"按返回直接消失"的原因。
    val closeRequest = remember { MutableStateFlow(false) }
    BackHandler(enabled = !hideWhenViewerOpen) { closeRequest.value = true }

    Box(modifier = modifier.fillMaxSize()) {
        MusicActionSheet(
            musicItem = target,
            backdrop = null,
            isFavorite = isFavorite,
            shareButtonState = shareState,
            shareProgress = shareProgress,
            downloadState = if (isDownloadingOrSuccess) downloadState else ShareButtonState.Idle,
            downloadProgress = if (isDownloadingOrSuccess) downloadProgress else 0f,
            isDownloaded = isDownloadedEffective,
            renderInComposition = true,
            // ⚠️ 始终可见：查看页压栈时弹窗**不收起**，只是由宿主的 zIndex 把它降到
            // NavDisplay 之下（见 NavGraph 里 zIndex 的那段注释）。
            // 之前这里写 visible = !hideWhenViewerOpen，会让弹窗在点开专辑图时整块消失，
            // 且 MusicActionSheet 内部的 showSheet 会走完退出动画被重置，返回后状态就乱了。
            externalCloseRequest = closeRequest,
            onDismissRequest = { item = null },
            onViewCover = {
                val coverUrl = target.cover?.trim().orEmpty()
                if (coverUrl.isNotBlank()) {
                    // 不关弹窗：查看页压栈后位于弹窗之上，返回时弹窗还在
                    openMediaViewer(
                        viewerRoute(
                            url = coverUrl,
                            urls = listOf(coverUrl),
                            startIndex = 0,
                            title = target.title ?: tr("封面", ja = "カバー", en = "Cover", hk = "封面"),
                        )
                    )
                }
            },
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
            // 2026-12-15 歌曲详情弹窗「收藏」下方「添加到歌单」：先收起歌曲详情，再弹出歌单选择
            onAddToPlaylistSheetClick = {
                addToPlaylistTarget = target
            },
            onFavoriteClick = { viewModel.toggleFavorite(target) },
            onDownloadClick = {
                // 下载行已改为常 enabled（不变灰）：重复点击的拦截在这里做，
                // 拦下时不弹"开始下载"的提示
                if (!isDownloadedEffective && downloadState == ShareButtonState.Idle) {
                    runCatching {
                        viewModel.downloadMusicWithProgress(context, target) {}
                    }.onFailure { it.printStackTrace() }
                    Toast.makeText(context, tr("开始下载...", ja = "ダウンロードを開始...", en = "Starting download...", hk = "開始下載..."), Toast.LENGTH_SHORT).show()
                }
            },
            onShareClick = {
                runCatching {
                    viewModel.downloadForShare(context, target) { audioUri ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "audio/*"
                            putExtra(Intent.EXTRA_STREAM, audioUri)
                            clipData = ClipData.newRawUri("audio", audioUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, tr("分享音频", ja = "音声を共有", en = "Share audio", hk = "分享音頻")))
                        }.onFailure {
                            it.printStackTrace()
                            Toast.makeText(context, tr("分享失败", ja = "共有に失敗しました", en = "Share failed", hk = "分享失敗"), Toast.LENGTH_SHORT).show()
                            viewModel.resetShareState()
                        }
                    }
                }.onFailure { it.printStackTrace() }
            },
            onShareCancelClick = { viewModel.resetShareState() },
            // 冷藏入口（用户口径 2026-10-24：原先只在播放界面长按收藏呼出，现移到详情弹窗收藏行下方）
            isColdStored = isTargetColdStored,
            coldStoragePermanent = isTargetColdStored && coldStorageUnlockTime == Long.MAX_VALUE,
            coldStorageRemainingMs = coldStorageUnlockTime
                ?.takeIf { isTargetColdStored }
                ?.takeUnless { it == Long.MAX_VALUE }
                ?.let { (it - System.currentTimeMillis()).coerceAtLeast(0L) },
            onColdStorageClick = {
                // 写全局触发器：NavGraph 层的 ColdStorageDialog（与播放界面同款）统一渲染
                coldStorageTrigger.value = target
            },
            onUnfreezeClick = { viewModel.unfreezeColdStorage(targetStableKey) },
        )
    }
}
