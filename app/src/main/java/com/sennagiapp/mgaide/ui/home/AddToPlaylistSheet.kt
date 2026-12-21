package com.sennagiapp.mgaide.ui.home

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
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
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

/**
 * 「添加到歌单」底部弹窗（照抄 MGAide `AddToPlaylistSheet`）。
 *
 * 顶部「新建歌单」行（primary 色）+ 已有歌单各一行 miuix Card；全部已在歌单中的行置灰并打勾。
 * 点行 → 按身份键去重追加 → Toast 反馈 → 走 400ms 退场动画后再回调。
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

    // 收起动画语义：show=false 起退场，400ms 后才回调真正的 onDismissRequest / onAdded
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
        // 新建歌单：建好后直接把这一批歌放进去，再回调 onAdded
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
                    // 必须走 dismiss（等 400ms 退场动画）再回调，不能直接 onDismissRequest()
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
                    imageVector = MgaideIcons.Check,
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

/** 弹窗里的圆角行卡片：miuix Card 默认底色、20dp 圆角、左右内边距 16dp、miuix 按压压暗。 */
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
