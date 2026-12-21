@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.sennagiapp.mgaide.ui.home

import android.widget.Toast
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.mine.MinePlaylist
import com.sennagiapp.mgaide.data.mine.MinePlaylistStore
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.mine.NewPlaylistSheet
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

/**
 * 「添加到歌单」选择弹窗（2026-12-15 用户口径：音乐库编辑底栏「添加到」→ 添加到已有歌单，
 * 让用户自己选择；歌曲详情弹窗「收藏」下方「添加到歌单」也走这一套）。
 *
 * - 列出已有歌单（[MinePlaylistStore.load]），每个歌单显示「已含 X 首」；
 *   歌单里已经有 [songs] 中全部歌曲时该行置灰不可点（不允许重复添加同一首）。
 * - 点击歌单：把 [songs] 合并进去（[MinePlaylistStore.mergeSongs] 按身份键去重），
 *   新歌全部已存在时不落盘、只提示；有新增时提示已添加。
 * - 顶部「新建歌单」→ [NewPlaylistSheet]，建好后直接放进这批歌。
 * - 弹窗只负责选歌单与写入，不负责退出编辑态 —— 由调用方在 [onAdded] 里决定。
 *
 * 视觉与顶底距照搬首页「自定义」弹窗（[AudioSectionOrderSheet]）：
 * 直接调 [MgaideBlurBottomSheet]，列表挂 `mgaideSheetContentInset()`（让出悬浮标题栏），
 * 底部补 NexioUI「状态栏 + 5dp」下移量 + 导航栏；行是 miuix `Card`（20dp 圆角、卡片间距 10dp）。
 *
 * 层级：调用方用 `RootOverlay { }` 包住（与 MineScreen 的新建歌单弹窗同口径），
 * 压在底栏 / mini 播放器之上。
 */
@Composable
internal fun AddToPlaylistSheet(
    songs: List<MusicItem>,
    onDismissRequest: () -> Unit,
    onAdded: (playlistName: String) -> Unit = {},
) {
    val context = LocalContext.current
    val revision by MinePlaylistStore.revision.collectAsState()
    val playlists = remember(revision) { MinePlaylistStore.load(context) }
    var creating by remember { mutableStateOf(false) }

    // 收起动画语义与 CardRedeemSheet / TemplateActionSheet 同款：show=false 起退场，
    // 400ms 后才回调真正的 onDismissRequest / onAdded（调用方在回调里把弹窗摘掉）。
    var showSheet by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf(onDismissRequest) }
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            pendingAction()
        }
    }
    val dismiss: (() -> Unit) -> Unit = { after ->
        pendingAction = after
        showSheet = false
    }

    if (creating) {
        // 新建歌单：建好后直接把这一批歌放进去，再回调 onAdded（退出编辑态等）
        NewPlaylistSheet(
            existingNames = MinePlaylistStore.existingNamesForSheet(context),
            onDismissRequest = { creating = false },
            onCreate = { name ->
                creating = false
                val created = MinePlaylistStore.createWithSongs(context, name, songs)
                if (created != null) {
                    Toast.makeText(
                        context,
                        tr(
                            "已添加到「${created.name}」",
                            ja = "「${created.name}」に追加しました",
                            en = "Added to \"${created.name}\"",
                            hk = "已加入「${created.name}」",
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                    // 必须走 dismiss（等 400ms 退场动画）再回调，不能直接 onDismissRequest()：
                    // 直接回调会在同一帧里把宿主 MusicActionSheetOverlay 的 item 清空 → 整棵树
                    // 退出组合，而此刻主列表刚因 createWithSongs 刷新了 revision 正要重组，
                    // Compose 在已释放的 slot 上取节点 → NPE 闪退（2026-12-19 用户
                    // 「通过歌曲详情弹窗添加歌单后会闪退」）。主列表点歌单那条路一直走的是
                    // dismiss，所以只有「新建歌单」这一支会崩。
                    dismiss {
                        onDismissRequest()
                        onAdded(created.name)
                    }
                }
            },
        )
        return
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // NexioUI 把整张弹窗向下偏移「状态栏 + 5dp」，底部留白必须把这层偏移补回来，
    // 否则最后一项会被推出屏幕（与 AudioSectionOrderSheet 同一口径）。
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    MgaideBlurBottomSheet(
        show = showSheet,
        title = tr("添加到歌单", ja = "プレイリストに追加", en = "Add to playlist", hk = "加入歌單"),
        backdrop = null,
        startAction = {
            SheetGlassIconButton(
                onClick = { dismiss(onDismissRequest) },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        onDismissRequest = { dismiss(onDismissRequest) },
    ) {
        MiuixIndicationProvider {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mgaideSheetContentInset()
                        .bounceOverscroll(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        // 与首页自定义弹窗同一口径：顶 8dp，底部补状态栏 + 5dp + 导航栏
                        top = 8.dp,
                        bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "add_to_playlist_new") {
                        AddToPlaylistNewRow(onClick = { creating = true })
                    }
                    if (playlists.isEmpty()) {
                        item(key = "add_to_playlist_empty") {
                            Text(
                                text = tr(
                                    "还没有歌单，点上方新建一个",
                                    ja = "プレイリストがありません。上から作成できます",
                                    en = "No playlists yet. Create one above",
                                    hk = "仲未有歌單，撳上面新建一個",
                                ),
                                fontSize = 14.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { playlist ->
                            AddToPlaylistRow(
                                playlist = playlist,
                                songs = songs,
                                onClick = {
                                    // 先算结果再走 dismiss（dismiss 只负责收起动画）
                                    val result = MinePlaylistStore.addSongsToPlaylist(context, playlist.id, songs)
                                    if (result == null) return@AddToPlaylistRow
                                    val msg = when {
                                        result.addedCount == 0 -> tr(
                                            "「${playlist.name}」里已有这些歌",
                                            ja = "「${playlist.name}」にすでに含まれています",
                                            en = "Already in \"${playlist.name}\"",
                                            hk = "「${playlist.name}」已經有呢啲歌",
                                        )
                                        result.addedCount == 1 -> tr(
                                            "已添加到「${playlist.name}」",
                                            ja = "「${playlist.name}」に追加しました",
                                            en = "Added to \"${playlist.name}\"",
                                            hk = "已加入「${playlist.name}」",
                                        )
                                        else -> tr(
                                            "已添加 ${result.addedCount} 首到「${playlist.name}」",
                                            ja = "${result.addedCount} 曲を「${playlist.name}」に追加しました",
                                            en = "Added ${result.addedCount} songs to \"${playlist.name}\"",
                                            hk = "已加入 ${result.addedCount} 首到「${playlist.name}」",
                                        )
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    dismiss {
                                        onDismissRequest()
                                        if (result.addedCount > 0) onAdded(playlist.name)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistRow(
    playlist: MinePlaylist,
    songs: List<MusicItem>,
    onClick: () -> Unit,
) {
    val contained = remember(playlist.songs, songs) {
        songs.count { MinePlaylistStore.containsSong(playlist.songs, it) }
    }
    val allContained = songs.isNotEmpty() && contained == songs.size
    val interactionSource = remember { MutableInteractionSource() }
    AddToPlaylistCard(
        onClick = onClick,
        enabled = !allContained,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allContained) MiuixTheme.colorScheme.onSurfaceVariantSummary
                    else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (allContained) {
                        tr("已全部在歌单中", ja = "すべて追加済み", en = "All already added", hk = "已經全部喺歌單入面")
                    } else {
                        tr(
                            "已含 ${playlist.songs.size} 首",
                            ja = "${playlist.songs.size} 曲収録",
                            en = "${playlist.songs.size} songs",
                            hk = "已含 ${playlist.songs.size} 首",
                        )
                    },
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (allContained) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun AddToPlaylistNewRow(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    AddToPlaylistCard(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("新建歌单", ja = "新しいプレイリスト", en = "New playlist", hk = "新建歌單"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 弹窗里的圆角行卡片：与首页「自定义」弹窗（AudioSectionOrderSheet）同一视觉口径
 * —— miuix [Card] 默认底色、20dp 圆角、左右内边距 16dp、miuix 按压压暗；
 * 禁用态由调用方自行置灰文字。
 */
@Composable
private fun AddToPlaylistCard(
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                    onClick = onClick,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
        }
    }
}
