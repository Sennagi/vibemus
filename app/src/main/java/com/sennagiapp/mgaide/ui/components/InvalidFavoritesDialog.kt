package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.viewmodel.InvalidFavorite
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 收藏失效提醒（2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，以用于失效时能够弹窗
 * 提示用户该内容失效，是否移除」）。
 *
 * 弹窗沿用项目内 `WindowDialog` 那套（自带独立窗口，盖在所有浮层之上；返回手势走
 * [WindowDialogBackGate]，与预测性返回开关一致）。内容全部来自本地记录的快照 ——
 * 条目已经从云端消失了，只有快照还报得出歌名、歌手和封面。
 *
 * 选「取消」的条目会留在收藏列表里，收藏页顶部那行「发现失效歌曲 N 首」随时能再打开本弹窗，
 * 也可以长按进编辑态选中取消收藏（那条路径走 `MusicViewModel.unfavorite`，按原始 key 摘除）。
 */
@Composable
fun InvalidFavoritesDialog(
    entries: List<InvalidFavorite>,
    onRemove: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    // WindowDialog 的收起动画走库内 `DialogContentLayout`：`show=false` 时它先播完动画再撤窗口。
    // 所以这里不能提前 return（一 return 窗口当场被抽走，就是用户说的「没有退出动画」），
    // 而条目在答复后立刻变空，退场那几帧要拿最后一次的非空列表继续画完。
    val lastEntries = remember { arrayOf<List<InvalidFavorite>>(emptyList()) }
    if (entries.isNotEmpty()) lastEntries[0] = entries
    MgaideWindowDialog(
        show = entries.isNotEmpty(),
        title = tr("以下收藏已失效", ja = "次のお気に入りは無効です", en = "These favorites are no longer available", hk = "以下收藏已失效"),
        onDismissRequest = onDismissRequest,
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate(onDismissRequest)
        // 主题内嵌 MaterialTheme 会把 LocalIndication 覆盖成安卓原生波纹，按钮要套回 miuix 反馈
        MiuixIndicationProvider {
            // 失效条目可能一次冒出几十条（云端整库换链接），限高滚动，不让弹窗顶到屏幕外
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                lastEntries[0].forEach { InvalidFavoriteRow(it) }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MgDialogTextButton(
                    text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )
                MgDialogTextButton(
                    text = tr("移除", ja = "削除", en = "Remove", hk = "移除"),
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                )
            }
        }
    }
}

@Composable
private fun InvalidFavoriteRow(entry: InvalidFavorite) {
    val context = LocalContext.current
    val snapshot = entry.snapshot
    // 本地优先：按记录时的身份键取播放缓存里的封面文件，取不到才走远程链接
    val cover = rememberFavoriteSnapshotCover(snapshot?.stableKey, snapshot?.cover)
    val coverRequest = remember(cover) {
        ImageRequest.Builder(context)
            .data(cover)
            .crossfade(false)
            .size(200)
            .build()
    }
    // 功能上线前就已失效的老收藏没有快照，报不出歌手 —— 没有就不写这行，不拿解释凑数
    val artist = snapshot?.artist?.takeIf { it.isNotBlank() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Gray.copy(alpha = 0.1f)),
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = snapshot?.title?.takeIf { it.isNotBlank() }
                    ?: entry.placeholder.title?.takeIf { it.isNotBlank() }
                    ?: tr("未知歌曲", ja = "不明な曲", en = "Unknown song", hk = "未知歌曲"),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (artist != null) {
                Text(
                    text = artist,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
    }
}
