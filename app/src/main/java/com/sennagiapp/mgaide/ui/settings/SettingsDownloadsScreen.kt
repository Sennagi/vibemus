package com.sennagiapp.mgaide.ui.settings

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import android.os.Environment
import android.provider.MediaStore
import android.text.format.DateUtils
import android.text.format.Formatter
import android.webkit.MimeTypeMap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Add
import top.yukonga.miuix.kmp.basic.DropdownEntry
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarDropdown
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.currentSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop
import com.sennagiapp.mgaide.ui.components.glassTopBarButtonCorner
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.home.GroupCornerStyle
import com.sennagiapp.mgaide.ui.home.MgEditBottomBarContainer
import com.sennagiapp.mgaide.ui.home.MgFloatingGlassAction
import com.sennagiapp.mgaide.ui.home.editBarActionWidth
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sennagiapp.mgaide.ui.components.MgCheckbox
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.update.IdleUpdateDownloader
import com.sennagiapp.mgaide.update.apkUriForFile
import com.sennagiapp.mgaide.update.launchApkInstaller
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 下载页排序弹层定位：算法与 miuix DropdownPositionProvider 一致（横向右对齐锚点、
 * 垂直方向优先锚点下方），但 miuix 默认实现 getMargins() 横向边距为 0.dp，
 * 弹层被窗口右缘钳制时会贴边 —— 这里补 16dp 横向安全边距。
 */
private val DownloadsSortPopupPositionProvider = object : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowBounds: IntRect,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
        popupMargin: IntRect,
        alignment: PopupPositionProvider.Align
    ): IntOffset {
        val offsetX = anchorBounds.right - popupContentSize.width - popupMargin.right
        val x = offsetX.coerceIn(
            windowBounds.left + popupMargin.left,
            (windowBounds.right - popupContentSize.width - popupMargin.right)
                .coerceAtLeast(windowBounds.left + popupMargin.left)
        )
        val offsetY = if (windowBounds.bottom - anchorBounds.bottom > popupContentSize.height) {
            anchorBounds.bottom + popupMargin.bottom
        } else if (anchorBounds.top - windowBounds.top > popupContentSize.height) {
            anchorBounds.top - popupContentSize.height - popupMargin.top
        } else {
            anchorBounds.top + anchorBounds.height / 2 - popupContentSize.height / 2
        }
        val y = offsetY.coerceIn(
            (windowBounds.top + popupMargin.top)
                .coerceAtMost(windowBounds.bottom - popupContentSize.height - popupMargin.bottom),
            windowBounds.bottom - popupContentSize.height - popupMargin.bottom
        )
        return IntOffset(x, y)
    }

    override fun getMargins(): PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsDownloadsScreen(onBack: () -> Unit) {

    val context = LocalContext.current



    // Use the shared MusicViewModel from application scope to sync with HomeScreen downloads

    val musicViewModel: com.sennagiapp.mgaide.viewmodel.MusicViewModel = remember {

        com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel

    }



    var isLoading by remember { mutableStateOf(true) }

    var items by remember { mutableStateOf<List<MgDownloadFile>>(emptyList()) }

    var isEditing by rememberSaveable { mutableStateOf(false) }

    var showSortMenu by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current

    var sortMode by rememberSaveable { mutableStateOf(SettingsDownloadsSortMode.DateDesc) }

    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }

    var selectedTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val scope = rememberCoroutineScope()




    // Download progress states - use the same ViewModel instance as HomeScreen

    val downloadState by musicViewModel.downloadState.collectAsState(initial = com.sennagiapp.mgaide.ui.home.ShareButtonState.Idle)

    val downloadProgress by musicViewModel.downloadProgress.collectAsState(initial = 0f)

    val currentDownloadItem by musicViewModel.currentDownloadItem.collectAsState(initial = null)

    val downloadSpeed by musicViewModel.downloadSpeed.collectAsState(initial = 0L)

    val downloadEta by musicViewModel.downloadEtaSeconds.collectAsState(initial = 0)



    // Active download tasks (collected at composable level, not inside lazy column)

    val allDownloadTasks by musicViewModel.downloadTasks.collectAsState(initial = emptyList())

    // 编辑态(多选删除)：系统返回先退出编辑，而非关闭页面
    BackHandler(enabled = isEditing) {
        isEditing = false
        selectedUris = emptySet()
        selectedTaskIds = emptySet()
    }



    LaunchedEffect(Unit) {

        isLoading = true

        items = runCatching {

            val updateFiles = loadIdleUpdateDownloadedApkFiles(context)

            val downloadFiles = loadMgAideDownloadFiles(context)

            (updateFiles + downloadFiles)

                .distinctBy { "${it.displayName}|${it.sizeBytes}|${it.modifiedTimeMillis}" }

        }.getOrDefault(emptyList())

        isLoading = false

    }



    // Refresh list when download completes

    LaunchedEffect(downloadState) {

        if (downloadState == com.sennagiapp.mgaide.ui.home.ShareButtonState.Success) {

            kotlinx.coroutines.delay(500)

            isLoading = true

            items = runCatching {

                val updateFiles = loadIdleUpdateDownloadedApkFiles(context)

                val downloadFiles = loadMgAideDownloadFiles(context)

                (updateFiles + downloadFiles)

                    .distinctBy { "${it.displayName}|${it.sizeBytes}|${it.modifiedTimeMillis}" }

            }.getOrDefault(emptyList())

            isLoading = false

        }

    }



    val currentDownloadedFiles by musicViewModel.downloadedFiles.collectAsState()

    LaunchedEffect(currentDownloadedFiles) {

        if (currentDownloadedFiles.isNotEmpty()) {

            kotlinx.coroutines.delay(300)

            isLoading = true

            items = runCatching {

                val updateFiles = loadIdleUpdateDownloadedApkFiles(context)

                val downloadFiles = loadMgAideDownloadFiles(context)

                (updateFiles + downloadFiles)

                    .distinctBy { "${it.displayName}|${it.sizeBytes}|${it.modifiedTimeMillis}" }

            }.getOrDefault(emptyList())

            isLoading = false

        }

    }



    val displayedItems = remember(items, sortMode) {

        when (sortMode) {

            SettingsDownloadsSortMode.DateDesc -> items.sortedByDescending { it.modifiedTimeMillis }

            SettingsDownloadsSortMode.DateAsc -> items.sortedBy { it.modifiedTimeMillis }

            SettingsDownloadsSortMode.TitleAsc ->

                items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })

            SettingsDownloadsSortMode.TitleDesc ->

                items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }).asReversed()

        }

    }

    val isEmpty = remember(displayedItems) { displayedItems.isEmpty() }

    val downloadBarSurface = MiuixTheme.colorScheme.surface
    val downloadBarBackdrop = rememberLayerBackdrop(backgroundColor = downloadBarSurface)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(downloadBarBackdrop)) {

    MgListPage(

        title = tr("我的下载", ja = "マイダウンロード", en = "My downloads", hk = "我的下載"),

        onBack = onBack,

        actions = {
            val canSort = !isEditing
            // 2026-11-23 用户要求「一些顶栏点击会有排序下拉弹窗，那个请更新成miuix新样式」：
            // 与曲库页 / 收藏页同款玻璃胶囊 + glassPopupAnchor（点开时按钮形变成面板）。
            val sortAnchor = top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor()
            MiuixIndicationProvider {
                Box {
                    top.yukonga.miuix.kmp.glass.GlassIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            showSortMenu = !showSortMenu
                        },
                        modifier = Modifier.glassPopupAnchor(
                            anchor = sortAnchor,
                            cornerRadius = glassTopBarButtonCorner,
                            floating = true,
                        ),
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Tune,
                            contentDescription = "Sort",
                            modifier = Modifier
                                .size(22.dp)
                                .glassPopupAnchorContent(sortAnchor),
                            tint = if (canSort) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    val downloadsSortEntries = listOf(
                            DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = tr("升序", ja = "昇順", en = "Ascending", hk = "升序"),
                                        selected = sortMode == SettingsDownloadsSortMode.DateAsc ||
                                            sortMode == SettingsDownloadsSortMode.TitleAsc,
                                        onClick = {
                                            val dateField = sortMode == SettingsDownloadsSortMode.DateAsc ||
                                                sortMode == SettingsDownloadsSortMode.DateDesc
                                            sortMode = if (dateField) SettingsDownloadsSortMode.DateAsc
                                            else SettingsDownloadsSortMode.TitleAsc
                                        },
                                    ),
                                    DropdownItem(
                                        text = tr("降序", ja = "降順", en = "Descending", hk = "降序"),
                                        selected = sortMode == SettingsDownloadsSortMode.DateDesc ||
                                            sortMode == SettingsDownloadsSortMode.TitleDesc,
                                        onClick = {
                                            val dateField = sortMode == SettingsDownloadsSortMode.DateAsc ||
                                                sortMode == SettingsDownloadsSortMode.DateDesc
                                            sortMode = if (dateField) SettingsDownloadsSortMode.DateDesc
                                            else SettingsDownloadsSortMode.TitleDesc
                                        },
                                    ),
                                ),
                            ),
                            DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = tr("时间", ja = "日時", en = "Date", hk = "時間"),
                                        selected = sortMode == SettingsDownloadsSortMode.DateDesc ||
                                            sortMode == SettingsDownloadsSortMode.DateAsc,
                                        onClick = {
                                            val ascending = sortMode == SettingsDownloadsSortMode.DateAsc ||
                                                sortMode == SettingsDownloadsSortMode.TitleAsc
                                            sortMode = if (ascending) SettingsDownloadsSortMode.DateAsc
                                            else SettingsDownloadsSortMode.DateDesc
                                        },
                                    ),
                                    DropdownItem(
                                        text = tr("标题AZ", ja = "タイトル AZ", en = "Title A-Z", hk = "標題AZ"),
                                        selected = sortMode == SettingsDownloadsSortMode.TitleAsc ||
                                            sortMode == SettingsDownloadsSortMode.TitleDesc,
                                        onClick = {
                                            val ascending = sortMode == SettingsDownloadsSortMode.DateAsc ||
                                                sortMode == SettingsDownloadsSortMode.TitleAsc
                                            sortMode = if (ascending) SettingsDownloadsSortMode.TitleAsc
                                            else SettingsDownloadsSortMode.TitleDesc
                                        },
                                    ),
                                ),
                            ),
                        )
                    // 2026-11-23：换成 miuix 玻璃下拉（与曲库页 / 收藏页同款）。
                    // 原先按「预测性返回」开关分叉成 Overlay / 独立窗口两套浮层，都没有玻璃材质；
                    // 现在统一走 MgGlassTopBarDropdown，渲染上浮到 NavGraph 根级浮层，
                    // 既不会被底栏压住，也拿到了玻璃材质与锚点形变动画。
                    // 返回键与预测性返回动画由库内部 rememberGlassPopupBackProgress 处理，
                    // 所以不再需要 predictiveBackEnabledState 分叉。
                    MgGlassTopBarDropdown(
                        show = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        anchor = sortAnchor,
                        anchorContent = {
                            Icon(
                                imageVector = MgaideIcons.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        entries = downloadsSortEntries,
                        // ⚠️ 不能传根级背板（2026-11-25 同类闪退）：根级背板挂在 NavGraph 的
                        // 全屏 Box 上，而下拉的根级浮层宿主本身就在这个 Box 里 —— 面板一开就
                        // 采到「自己正在被录制的那一层」，libhwui 无限递归，点开即闪退。
                        //
                        // 2026-12-05 用户「我的下载页右上角的排序下拉菜单模糊材质丢了」：
                        // 原来写死 null，miuix 拿不到 backdrop 就退回「透明 + 阴影」兜底 ——
                        // 不是模糊面板。改成与收藏页同一条兜底链（页面 CompositionLocal >
                        // 全局最近一块页面背板），两者都是页面内容背板，与根级浮层是兄弟，
                        // 不含面板自身，不会自采样。
                        backdrop = LocalSecondaryPageBackdrop.current
                            ?: currentSecondaryPageBackdrop.value,
                    )
                }
            }
        },

        showLargeTitle = true,

        // 融合型列表：行间无间距，相邻行拼成整块卡片（间距由各行/组自行控制）
        itemSpacing = 0.dp,

        // 编辑态给悬浮底栏让位，与歌单页 / 雷达页同口径 120dp
        bottomContentPadding = if (isEditing) 120.dp else null,

        floatingBottomContent = null,
        fixedHeaderContent = {


        }

    ) {

        if (isLoading) {

            item {

                Box(

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(vertical = 28.dp),

                    contentAlignment = Alignment.Center

                ) {

                    MgInfiniteProgressIndicator()

                }

            }

            return@MgListPage

        }



        // Active download cards (show all tasks - downloading + queued)

        if (allDownloadTasks.isNotEmpty()) {

            items(items = allDownloadTasks, key = { it.id }) { task ->

                val taskState by task.state.collectAsState()

                val taskProgress by task.progress.collectAsState()

                val taskSpeed by task.speed.collectAsState()

                val taskEta by task.etaSeconds.collectAsState()

                val taskSelected = remember(selectedTaskIds, task.id) { task.id in selectedTaskIds }



                val animatedProgress by animateFloatAsState(

                    targetValue = taskProgress,

                    label = "downloadProgress_${task.id}"

                )

                val progressColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)

                val cardShape = RoundedCornerShape(20.dp)



                Box(

                    modifier = Modifier

                        .fillMaxWidth()

                        // 页面 itemSpacing=0（文件列表融合），任务卡之间手动留 12dp 间距

                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)

                ) {

                    Box(

                        modifier = Modifier

                            .fillMaxWidth()

                            .height(68.dp)

                            .clip(cardShape)

                            .background(

                                if (taskSelected)

                                    MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)

                                else

                                    MiuixTheme.colorScheme.surface.copy(alpha = 0.6f)

                            )

                            .combinedClickable(

                                onClick = {

                                    if (isEditing) {

                                        selectedTaskIds = if (taskSelected) {

                                            selectedTaskIds - task.id

                                        } else {

                                            selectedTaskIds + task.id

                                        }

                                    }

                                },

                                onLongClick = {

                                    if (!isEditing) {

                                        isEditing = true

                                        selectedTaskIds = setOf(task.id)

                                    }

                                }

                            )

                    ) {

                        // Progress background

                        if (!taskSelected) {

                            Box(

                                modifier = Modifier

                                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))

                                    .fillMaxHeight()

                                    .background(progressColor)

                            )

                        }



                        Row(

                            modifier = Modifier

                                .fillMaxWidth()

                                .fillMaxHeight()

                                .padding(horizontal = 16.dp, vertical = 12.dp),

                            verticalAlignment = Alignment.CenterVertically

                        ) {

                            Icon(

                                imageVector = when (task.type) {

                                    "lyric" -> Icons.Rounded.Description

                                    else -> Icons.Rounded.CloudDownload

                                },

                                contentDescription = null,

                                tint = if (taskState == com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Queued)

                                    MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f)

                                else MiuixTheme.colorScheme.primary,

                                modifier = Modifier.size(24.dp)

                            )

                            Spacer(modifier = Modifier.width(14.dp))



                            Column(modifier = Modifier.weight(1f)) {

                                Text(

                                    text = task.title,

                                    color = if (taskState == com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Queued)

                                        MiuixTheme.colorScheme.onSurfaceContainerVariant

                                        else MiuixTheme.colorScheme.onBackground,

                                    fontSize = 16.sp,

                                    fontWeight = FontWeight.Bold,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                                Spacer(modifier = Modifier.height(4.dp))



                                val subtitleText = when (taskState) {

                                    com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Queued -> tr("等待中", ja = "待機中", en = "Queued", hk = "等待中")

                                    com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Downloading -> {

                                        val speedText = remember(taskSpeed) {

                                            if (taskSpeed > 0) Formatter.formatShortFileSize(context, taskSpeed) + "/s" else ""

                                        }

                                        val etaText = remember(taskEta) {

                                            if (taskEta > 0) {

                                                when {

                                                    taskEta < 60 -> tr("预计${taskEta}秒", ja = "残り約${taskEta}秒", en = "~${taskEta}s left", hk = "預計${taskEta}秒")

                                                    taskEta < 3600 -> tr("预计${taskEta / 60}分钟", ja = "残り約${taskEta / 60}分", en = "~${taskEta / 60} min left", hk = "預計${taskEta / 60}分鐘")

                                                    else -> tr("预计${taskEta / 3600}小时", ja = "残り約${taskEta / 3600}時間", en = "~${taskEta / 3600} h left", hk = "預計${taskEta / 3600}小時")

                                                }

                                            } else ""

                                        }

                                        when {

                                            speedText.isNotEmpty() && etaText.isNotEmpty() -> "$speedText · $etaText"

                                            speedText.isNotEmpty() -> speedText

                                            else -> tr("下载中...", ja = "ダウンロード中…", en = "Downloading…", hk = "下載中…")

                                        }

                                    }

                                    com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Success -> tr("已完成", ja = "完了", en = "Done", hk = "已完成")

                                    com.sennagiapp.mgaide.viewmodel.MusicViewModel.DownloadTaskState.Failed -> tr("下载失败", ja = "失敗", en = "Failed", hk = "下載失敗")

                                    else -> ""

                                }



                                Text(

                                    text = subtitleText,

                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    fontSize = 13.sp,

                                    lineHeight = 20.sp,

                                    maxLines = 1,

                                    overflow = TextOverflow.Ellipsis

                                )

                            }

                            Spacer(modifier = Modifier.width(10.dp))



                            if (isEditing) {

                                // In editing mode, show selection indicator on the right

                                MgCheckbox(

                                    checked = taskSelected,

                                    onCheckedChange = null,

                                    modifier = Modifier.size(26.dp)

                                )

                            } else {

                                // Close icon to cancel/delete download task

                                Icon(

                                    imageVector = Icons.Rounded.Close,

                                    contentDescription = tr("取消下载", ja = "ダウンロードを中止", en = "Cancel download", hk = "取消下載"),

                                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                                    modifier = Modifier

                                        .size(20.dp)

                                        .clickable {

                                            musicViewModel.cancelDownloadTask(task.id)

                                        }

                                )

                            }

                        }

                    }

                }

            }

        }



        // Show empty state if no downloads and no active downloads

        if (displayedItems.isEmpty() && allDownloadTasks.isEmpty()) {

            item {

                NoneStateGif(

                    message = tr("暂无下载记录", ja = "ダウンロード履歴はありません", en = "No downloads yet", hk = "暫無下載記錄"),

                    modifier = Modifier

                        .fillMaxWidth()

                        .padding(top = 120.dp)

                )

            }

        }



        itemsIndexed(items = displayedItems, key = { _, file -> file.uri.toString() }) { index, file ->

            val subtitle = remember(file.sizeBytes, file.modifiedTimeMillis) {

                val sizeText = Formatter.formatShortFileSize(context, file.sizeBytes.coerceAtLeast(0L))

                // 下载中断/未落盘的文件拿不到有效时间戳（lastModified 回来是 0），
                // 0 会被相对时间算成 1970年1月1日 —— 这种情况只显示大小。
                if (file.modifiedTimeMillis <= 0L) {

                    sizeText

                } else {

                    val timeText =

                        DateUtils.getRelativeTimeSpanString(

                            file.modifiedTimeMillis,

                            System.currentTimeMillis(),

                            DateUtils.MINUTE_IN_MILLIS

                        ).toString()

                    "$sizeText · $timeText"

                }

            }

            val selected = remember(selectedUris, file.uri) { file.uri.toString() in selectedUris }



            // 融合型列表：每行自带分段圆角底色，相邻行拼成一张合并大卡片（与收藏详情页同款做法）

            val rowShape = when {

                displayedItems.size == 1 -> RoundedCornerShape(20.dp)

                index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

                index == displayedItems.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)

                else -> RoundedCornerShape(0.dp)

            }



            Box(

                modifier = Modifier

                    .padding(horizontal = 16.dp)

                    .fillMaxWidth()

                    .clip(rowShape)

                    .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)

            ) {

                Row(

                    modifier = Modifier

                        .fillMaxWidth()

                        .combinedClickable(

                            onClick = {

                                if (isEditing) {

                                    val uriStr = file.uri.toString()

                                    selectedUris =

                                        if (selected) selectedUris - uriStr else selectedUris + uriStr

                                } else {

                                    val isApk =

                                        file.mimeType.equals("application/vnd.android.package-archive", ignoreCase = true) ||

                                            file.displayName.endsWith(".apk", ignoreCase = true)

                                    if (isApk) {

                                        if (!launchApkInstaller(context, file.uri)) {

                                            openDownloadFile(

                                                context = context,

                                                uri = file.uri,

                                                fallbackMimeType = file.mimeType

                                            )

                                        }

                                    } else {

                                        openDownloadFile(

                                            context = context,

                                            uri = file.uri,

                                            fallbackMimeType = file.mimeType

                                        )

                                    }

                                }

                            },

                            onLongClick = {

                                if (!isEditing) {

                                    isEditing = true

                                    selectedUris = setOf(file.uri.toString())

                                }

                            }

                        )

                        .padding(horizontal = 16.dp, vertical = 12.dp),

                    verticalAlignment = Alignment.CenterVertically

                ) {

                    val fileIcon = remember(file.displayName, file.mimeType) {

                        val name = file.displayName.lowercase()

                        when {

                            name.endsWith(".mp3") || name.endsWith(".wav") ||

                            name.endsWith(".flac") || name.endsWith(".aac") ||

                            name.endsWith(".ogg") || name.endsWith(".m4a") ||

                            file.mimeType?.startsWith("audio/") == true -> Icons.Rounded.MusicNote

                            name.endsWith(".apk") ||

                            file.mimeType == "application/vnd.android.package-archive" -> Icons.Rounded.PhoneAndroid

                            name.endsWith(".zip") || name.endsWith(".7z") ||

                            name.endsWith(".rar") || name.endsWith(".tar") ||

                            name.endsWith(".gz") || file.mimeType?.contains("zip") == true ||

                            file.mimeType?.contains("compressed") == true -> Icons.Rounded.FolderZip

                            else -> Icons.Rounded.InsertDriveFile

                        }

                    }

                    Icon(

                        imageVector = fileIcon,

                        contentDescription = null,

                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                        modifier = Modifier.size(24.dp)

                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {

                        Text(

                            text = file.displayName,

                            color = MiuixTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = subtitle,

                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    if (isEditing) {

                        MgCheckbox(

                            checked = selected,

                            onCheckedChange = null,

                            modifier = Modifier.size(26.dp)

                        )

                    } else {

                        // 与设置页 ArrowPreference 的右侧箭头一致（ArrowRight 16dp）
                        Icon(

                            imageVector = MgaideIcons.ArrowRight,

                            contentDescription = null,

                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,

                            modifier = Modifier.size(16.dp)

                        )

                    }

                }

            }

        }

    }
    }
    // 编辑态悬浮底栏（2026-12-19 用户「我的下载页的编辑底栏没有换成新的，请更换一下。
    // 记得包括完整动画，注意底距问题不要再犯」）：
    // 与歌单页 / 雷达页同一套 —— MgEditBottomBarContainer（上升/下降 + 模糊渐变，与 mini
    // 播放器收放同一条 dockFadeBlur 曲线）→ MgFloatingGlassBar（玻璃胶囊外壳）→
    // MgFloatingGlassAction（滑块按压反馈）。
    // 底距只认 editBarBottomPadding()（竖屏 = LocalMiniPlayerBottomOffset + 4dp，横屏 =
    // 小米相册实测 25dp），这里不再自己叠 navigationBarsPadding 或写死 24dp —— 8.6.755 把
    // 导航条算了两次就是栽在这上面。
    // ⚠️ 槽位必须常驻（不能包 if）：显隐交给 visible，退场动画才播得完。
    val barForeground = if (com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
        Color.White
    } else {
        Color(0xFF1A1A1A)
    }
    MgEditBottomBarContainer(
        visible = isEditing,
        backdrop = downloadBarBackdrop,
        lightContent = barForeground == Color(0xFF1A1A1A),
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        MgFloatingGlassAction(
            label = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
            icon = MgaideIcons.Delete,
            enabled = selectedUris.size + selectedTaskIds.size > 0,
            onClick = {
                scope.launch {
                    if (selectedTaskIds.isNotEmpty()) {
                        selectedTaskIds.forEach { taskId ->
                            musicViewModel.cancelDownloadTask(taskId)
                        }
                        selectedTaskIds = emptySet()
                    }
                    if (selectedUris.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            selectedUris.forEach { uriStr ->
                                val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
                                deleteDownloadFile(context, uri)
                            }
                        }
                        musicViewModel.loadDownloadedFiles()
                        isLoading = true
                        items = runCatching {
                            val updateFiles = loadIdleUpdateDownloadedApkFiles(context)
                            val downloadFiles = loadMgAideDownloadFiles(context)
                            (updateFiles + downloadFiles)
                                .distinctBy { "${it.displayName}|${it.sizeBytes}|${it.modifiedTimeMillis}" }
                        }.getOrDefault(emptyList())
                        isLoading = false
                        selectedUris = emptySet()
                    }
                    isEditing = false
                }
            },
            contentColor = barForeground,
            modifier = editBarActionWidth(),
        )
    }
    }
}

internal suspend fun loadMgAideDownloadFiles(context: Context): List<MgDownloadFile> = withContext(Dispatchers.IO) {

    val relativeBase = "${Environment.DIRECTORY_DOWNLOADS}/MG Aide"

    val relativeWithSlash = "$relativeBase/"

    val resolver = context.contentResolver



    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val projection =

            arrayOf(

                MediaStore.MediaColumns._ID,

                MediaStore.MediaColumns.DISPLAY_NAME,

                MediaStore.MediaColumns.SIZE,

                MediaStore.MediaColumns.DATE_MODIFIED,

                MediaStore.MediaColumns.DATE_ADDED,

                MediaStore.MediaColumns.MIME_TYPE,

                MediaStore.MediaColumns.RELATIVE_PATH

            )

        val selection =

            "${MediaStore.MediaColumns.RELATIVE_PATH}=? OR ${MediaStore.MediaColumns.RELATIVE_PATH}=? OR ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"

        val selectionArgs = arrayOf(relativeWithSlash, relativeBase, "$relativeBase%")

        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"



        val cursor: Cursor? = runCatching {

            resolver.query(collection, projection, selection, selectionArgs, sortOrder)

        }.getOrNull()



        cursor?.use { c ->

            val idIndex = c.getColumnIndex(MediaStore.MediaColumns._ID)

            val nameIndex = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)

            val sizeIndex = c.getColumnIndex(MediaStore.MediaColumns.SIZE)

            val dateIndex = c.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)

            val addedIndex = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)

            val mimeIndex = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)



            val result = ArrayList<MgDownloadFile>(c.count.coerceAtLeast(0))

            while (c.moveToNext()) {

                val id = if (idIndex >= 0) runCatching { c.getLong(idIndex) }.getOrDefault(0L) else 0L

                val uri = ContentUris.withAppendedId(collection, id)

                val name = if (nameIndex >= 0) c.getString(nameIndex).orEmpty() else "download"

                val size = if (sizeIndex >= 0) runCatching { c.getLong(sizeIndex) }.getOrDefault(0L) else 0L

                val modifiedSeconds = if (dateIndex >= 0) runCatching { c.getLong(dateIndex) }.getOrDefault(0L) else 0L

                val addedSeconds = if (addedIndex >= 0) runCatching { c.getLong(addedIndex) }.getOrDefault(0L) else 0L

                // 有的 ROM 对下载失败/尚未落盘的文件不填 DATE_MODIFIED（读回来是 0），
                // 0 拿去格式化就是 1970-01-01：退化用 DATE_ADDED 兜底。
                val dateSeconds = modifiedSeconds.takeIf { it > 0L } ?: addedSeconds

                val mime = if (mimeIndex >= 0) c.getString(mimeIndex) else null

                result.add(

                    MgDownloadFile(

                        uri = uri,

                        displayName = name,

                        sizeBytes = size,

                        modifiedTimeMillis = dateSeconds * 1000L,

                        mimeType = mime

                    )

                )

            }

            return@withContext result

        }

        return@withContext emptyList()

    } else {

        val dir = java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide")

        val files = runCatching { dir.listFiles()?.toList().orEmpty() }.getOrDefault(emptyList())

            .filter { it.isFile }

            .sortedByDescending { it.lastModified() }

        return@withContext files.map { f ->

            val ext = f.extension.lowercase()

            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)

            MgDownloadFile(

                uri = Uri.fromFile(f),

                displayName = f.name,

                sizeBytes = f.length(),

                modifiedTimeMillis = f.lastModified(),

                mimeType = mime

            )

        }

    }

}



internal suspend fun loadIdleUpdateDownloadedApkFiles(context: Context): List<MgDownloadFile> = withContext(Dispatchers.IO) {

    val appContext = context.applicationContext

    val path = IdleUpdateDownloader.getDownloadedPath(appContext)?.trim().orEmpty()

    if (path.isBlank()) return@withContext emptyList()

    val file = java.io.File(path)

    if (!file.exists() || file.length() <= 0L) return@withContext emptyList()

    val uri = runCatching { apkUriForFile(appContext, file) }.getOrNull() ?: return@withContext emptyList()

    listOf(

        MgDownloadFile(

            uri = uri,

            displayName = file.name.ifBlank { "MG_Aide_update.apk" },

            sizeBytes = file.length(),

            modifiedTimeMillis = file.lastModified(),

            mimeType = "application/vnd.android.package-archive"

        )

    )

}
