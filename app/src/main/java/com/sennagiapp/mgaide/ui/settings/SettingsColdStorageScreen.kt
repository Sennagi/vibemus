package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.viewmodel.ColdStorageEntry
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/**
 * 歌曲冷藏管理：列出冷藏中的歌曲与剩余倒计时（UI 对齐"缓存歌曲管理"）。
 * 点击歌曲弹出悬浮窗展示倒计时，底部大按钮"立刻解冻"立即解除该歌曲的冷藏。
 */
@Composable
internal fun SettingsColdStorageScreen(onBack: () -> Unit) {
    val musicViewModel: MusicViewModel = remember {
        com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel
    }

    val coldMap by musicViewModel.coldStorage.collectAsState()
    // 每秒刷新一次，驱动列表里的剩余倒计时
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val entries = remember(coldMap, nowMs) { musicViewModel.coldStorageEntriesSnapshot() }

    var countdownEntry by remember { mutableStateOf<ColdStorageEntry?>(null) }

    MgListPage(
        title = tr("歌曲冷藏管理", ja = "冷蔵管理", en = "Cold storage", hk = "歌曲冷藏管理"),
        onBack = onBack,
        showLargeTitle = true,
        itemSpacing = 0.dp,
        fixedHeaderContent = { }
    ) {
        if (entries.isEmpty()) {
            item {
                NoneStateGif(
                    message = tr(
                        "暂无冷藏，可在播放界面长按收藏按钮触发",
                        ja = "冷蔵中の曲はありません。再生画面でお気に入りを長押しすると冷蔵できます",
                        en = "No tracks in cold storage. Long-press Favorite on the player to add one",
                        hk = "暫無冷藏，可喺播放界面長按收藏按鈕觸發"
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 120.dp)
                )
            }
        }

        items(items = entries, key = { it.key }) { entry ->
            // 永久冷藏（解锁时间哨兵 Long.MAX_VALUE）：剩余时长以"永久"呈现，不走倒计时
            val isForever = entry.unlockTime == Long.MAX_VALUE
            val remaining = (entry.unlockTime - nowMs).coerceAtLeast(0L)
            val artist = entry.item.artist?.takeIf { it.isNotBlank() }
                ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手")
            val subtitle = if (isForever) {
                "$artist · " + tr("永久", ja = "無期限", en = "Forever", hk = "永久")
            } else {
                "$artist · " + tr(
                    "剩余 ${formatColdRemaining(remaining)}",
                    ja = "残り ${formatColdRemaining(remaining)}",
                    en = "${formatColdRemaining(remaining)} left",
                    hk = "剩餘 ${formatColdRemaining(remaining)}"
                )
            }

            val rowShape = when {
                entries.size == 1 -> RoundedCornerShape(20.dp)
                entry === entries.first() -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                entry === entries.last() -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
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
                        .clickable { countdownEntry = entry }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = rememberAsyncImagePainter(entry.item.cover),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.item.title
                                ?: tr("未知标题", ja = "不明なタイトル", en = "Unknown title", hk = "未知標題"),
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    countdownEntry?.let { entry ->
        ColdStorageCountdownDialog(
            entry = entry,
            onDismiss = { countdownEntry = null },
            onUnfreeze = {
                musicViewModel.unfreezeColdStorage(entry.key)
                countdownEntry = null
            }
        )
    }
}

/** 冷藏倒计时悬浮窗：大字倒计时 + 底部大按钮"立刻解冻" */
@Composable
private fun ColdStorageCountdownDialog(
    entry: ColdStorageEntry,
    onDismiss: () -> Unit,
    onUnfreeze: () -> Unit
) {
    var remainingMs by remember { mutableLongStateOf(entry.unlockTime - System.currentTimeMillis()) }
    LaunchedEffect(entry.key) {
        while (true) {
            remainingMs = entry.unlockTime - System.currentTimeMillis()
            delay(250L)
        }
    }
    // 倒计时自然到点（自动解冻协程已收尾）时关掉弹窗
    LaunchedEffect(remainingMs <= 0L) {
        if (remainingMs <= 0L) onDismiss()
    }

    MgaideWindowDialog(
        show = true,
        title = tr("冷藏倒计时", ja = "冷蔵の残り時間", en = "Cold storage", hk = "冷藏倒數"),
        onDismissRequest = onDismiss
    ) {
        WindowDialogBackGate(onDismiss)
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = entry.item.title
                        ?: tr("未知标题", ja = "不明なタイトル", en = "Unknown title", hk = "未知標題"),
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Text(
                    text = entry.item.artist?.takeIf { it.isNotBlank() }
                        ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = if (entry.unlockTime == Long.MAX_VALUE) {
                        tr("永久", ja = "無期限", en = "Forever", hk = "永久")
                    } else {
                        formatColdRemaining(remainingMs)
                    },
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 6.dp)
                )
                Text(
                    text = tr(
                        "解冻后歌曲将重新出现在曲库列表",
                        ja = "解凍すると曲がライブラリに戻ります",
                        en = "Unfreezing puts the track back in your library",
                        hk = "解凍後歌曲會重新出現喺曲庫列表"
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 13.sp
                )
                MgDialogTextButton(
                    text = tr("立刻解冻", ja = "今すぐ解凍", en = "Unfreeze", hk = "立刻解凍"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .height(48.dp),
                    onClick = onUnfreeze,
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}

/**
 * 剩余时长格式化：不足一天显示 HH:MM:SS，超过一天显示「X天 HH:MM:SS」。
 * 天数单位随语言走（日语「日」/ 英语「d」），保持窄栏下一行放得下。
 */
private fun formatColdRemaining(remainingMs: Long): String {
    val total = (remainingMs / 1000L).coerceAtLeast(0L)
    val d = total / 86400
    val h = (total % 86400) / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (d > 0) String.format("%d%s %02d:%02d:%02d", d, tr("天", ja = "日", en = "d", hk = "天"), h, m, s)
    else String.format("%02d:%02d:%02d", h, m, s)
}
