package com.sennagiapp.mgaide.ui.home

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.mine.MinePlaylistStore
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.components.MgEditBottomBarContainer
import com.sennagiapp.mgaide.ui.components.MgFloatingGlassAction
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.components.editBarActionWidth
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 歌单详情页（照抄 MGAide `PlaylistDetailScreen`，去掉 MorphPageShell / 左侧栏 / 下载 / 发送）。
 *
 * 版式：MgListPage 折叠大标题 + [librarySongItems] 歌曲列表。
 * 数据从 [MinePlaylistStore] 实时读（revision 驱动）：「添加到歌单」写入后这里同步刷新。
 *
 * 编辑态底栏：[MgEditBottomBarContainer] + [MgFloatingGlassAction]，
 * 「移除」把选中的歌从歌单里删掉（[MinePlaylistStore.removeSongs]），「添加到」打开 [AddToPlaylistSheet]。
 */
@Composable
internal fun PlaylistDetailScreen(
    playlistId: String,
    fallbackName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onShowMusicActions: (MusicItem, List<MusicItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerOverlayOpen = LocalPlayerOverlayVisible.current.value

    var isEditMode by rememberSaveable(playlistId) { mutableStateOf(false) }
    var selectedKeys by remember(playlistId) { mutableStateOf<Set<String>>(emptySet()) }

    // 播放界面是更上层浮层：它可见时不接管返回，让系统返回先去关播放界面。
    // 编辑态时返回键先退出编辑，而不是直接关页面。
    BackHandler(enabled = !playerOverlayOpen && isEditMode) {
        isEditMode = false
        selectedKeys = emptySet()
    }

    PlaylistDetailContent(
        playlistId = playlistId,
        fallbackName = fallbackName,
        viewModel = viewModel,
        onBack = onBack,
        onShowMusicActions = onShowMusicActions,
        isEditMode = isEditMode,
        selectedKeys = selectedKeys,
        onEditModeChange = { editing ->
            isEditMode = editing
            if (!editing) selectedKeys = emptySet()
        },
        onSelectedKeysChange = { selectedKeys = it },
        modifier = modifier,
    )
}

@Composable
private fun PlaylistDetailContent(
    playlistId: String,
    fallbackName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onShowMusicActions: (MusicItem, List<MusicItem>) -> Unit,
    isEditMode: Boolean,
    selectedKeys: Set<String>,
    onEditModeChange: (Boolean) -> Unit,
    onSelectedKeysChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val revision by MinePlaylistStore.revision.collectAsState()
    val playlist = remember(revision, playlistId) {
        MinePlaylistStore.load(context).firstOrNull { it.id == playlistId }
    }
    val title = playlist?.name ?: fallbackName
    val songs = playlist?.songs.orEmpty()

    val selectedItems = remember(songs, selectedKeys) {
        songs.filter { selectedKeys.contains(it.stableKey()) }
    }
    fun exitEdit() {
        onEditModeChange(false)
    }
    // 「添加到」歌单选择弹窗：点「添加到」时记下当前选中的歌
    var addToPlaylistItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }

    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    // 编辑底栏玻璃材质：页面背板录制
    val editBarSurface = MiuixTheme.colorScheme.surface
    val editBarBackdrop = rememberLayerBackdrop(backgroundColor = editBarSurface)

    Box(modifier = modifier.fillMaxSize()) {
        MgListPage(
            title = if (isEditMode) {
                if (selectedKeys.isEmpty()) {
                    tr("请选择歌曲", ja = "曲を選択してください", en = "Select songs", hk = "請選擇歌曲")
                } else {
                    tr(
                        "已选择${selectedKeys.size}首",
                        ja = "${selectedKeys.size}曲を選択中",
                        en = "${selectedKeys.size} selected",
                        hk = "已選擇${selectedKeys.size}首",
                    )
                }
            } else {
                title
            },
            titleCrossfadeKey = if (isEditMode) {
                if (selectedKeys.isEmpty()) "edit:none" else "edit:${selectedKeys.size}"
            } else {
                "normal"
            },
            onBack = onBack,
            editing = isEditMode,
            editingNavigationIcon = {
                MgGlassTopBarAction(
                    icon = MgaideIcons.Close,
                    iconSize = 28.dp,
                    contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
                ) { exitEdit() }
            },
            editingActions = {
                if (songs.isNotEmpty()) {
                    val allSelected = selectedKeys.size == songs.size
                    MgGlassTopBarAction(
                        icon = if (allSelected) MgaideIcons.SelectAll else MgaideIcons.MultiSelect,
                        iconSize = 28.dp,
                        contentDescription = tr("全选", ja = "すべて選択", en = "Select all", hk = "全選"),
                    ) {
                        onSelectedKeysChange(
                            if (allSelected) {
                                emptySet()
                            } else {
                                songs.map { it.stableKey() }.toSet()
                            },
                        )
                    }
                }
            },
            bottomContentPadding = 120.dp,
            itemSpacing = 0.dp,
        ) {
            if (songs.isEmpty()) {
                item(key = "playlist_empty") {
                    Text(
                        text = tr(
                            "歌单里还没有歌曲",
                            ja = "プレイリストにはまだ曲がありません",
                            en = "No songs in this playlist yet",
                            hk = "歌單入面仲未有歌",
                        ),
                        fontSize = 15.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 48.dp),
                    )
                }
            } else {
                librarySongItems(
                    items = songs,
                    isEditMode = isEditMode,
                    selectedKeys = selectedKeys,
                    currentKey = currentSong?.stableKey(),
                    isPlaying = isPlaying,
                    onMusicClick = { clicked -> viewModel.playMusic(clicked, songs) },
                    onLongClick = { clicked ->
                        onEditModeChange(true)
                        onSelectedKeysChange(setOf(clicked.stableKey()))
                    },
                    onMoreClick = { clicked -> onShowMusicActions(clicked, songs) },
                    onToggleSelect = { item ->
                        val k = item.stableKey()
                        onSelectedKeysChange(
                            if (selectedKeys.contains(k)) selectedKeys - k else selectedKeys + k,
                        )
                    },
                )
            }
        }

        // 编辑态底部操作栏（与 mini 播放器同一套升降 / 模糊动画）
        val barForeground = if (rememberEffectiveDarkTheme()) Color.White else Color(0xFF1A1A1A)
        MgEditBottomBarContainer(
            visible = isEditMode,
            backdrop = editBarBackdrop,
            lightContent = barForeground == Color(0xFF1A1A1A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            MgFloatingGlassAction(
                label = tr("移除", ja = "削除", en = "Remove", hk = "移除"),
                icon = MgaideIcons.Delete,
                enabled = selectedItems.isNotEmpty(),
                onClick = {
                    val count = selectedItems.size
                    if (count > 0) {
                        MinePlaylistStore.removeSongs(context, playlistId, selectedItems)
                        Toast.makeText(
                            context,
                            tr(
                                "已移除 $count 首",
                                ja = "$count 曲を削除しました",
                                en = "Removed $count songs",
                                hk = "已移除 $count 首",
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    exitEdit()
                },
                contentColor = barForeground,
                modifier = editBarActionWidth(),
            )
            MgFloatingGlassAction(
                label = tr("添加到", ja = "追加先", en = "Add to", hk = "加入至"),
                icon = MgaideIcons.AddCircle,
                enabled = selectedItems.isNotEmpty(),
                onClick = { addToPlaylistItems = selectedItems },
                contentColor = barForeground,
                modifier = editBarActionWidth(),
            )
        }

        // 「添加到」歌单选择弹窗：根级浮层，压住编辑底栏 / mini 播放器
        if (addToPlaylistItems.isNotEmpty()) {
            RootOverlay {
                AddToPlaylistSheet(
                    songs = addToPlaylistItems,
                    onDismissRequest = { addToPlaylistItems = emptyList() },
                    onAdded = { exitEdit() },
                )
            }
        }
    }
}
