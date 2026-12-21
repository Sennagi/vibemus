package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 歌曲冷藏时长选择弹窗（时:分:秒 NumberPicker）。
 *
 * 全工程唯一的"冷藏模式"弹窗，两个入口共用：
 *  - 播放界面长按收藏按钮（target = 正在播放的歌）
 *  - 歌曲详情弹窗（长按歌曲 → 冷藏行，target = 被长按的歌）
 *
 * 确认即调 [MusicViewModel.coldStorageSong]：写冷藏记录 + 持久化 + 清 mediaItems 缓存 +
 * 更新播放器队列（冷藏的是当前歌则立刻切下一首）+ 到点自动解冻协程。
 *
 * 小屏横屏（窗口高度 < 480dp）：内容经 LocalDensity 做真实布局级等比缩小（与
 * PlayerOverlayScreen 的 compactDialogDensity 同口径），避免内容溢出被裁。
 */
@Composable
fun ColdStorageDialog(
    show: Boolean,
    target: MusicItem?,
    onDismissRequest: () -> Unit,
    viewModel: MusicViewModel,
    // 2026-11-23：这个弹窗在 NavGraph 层渲染（不在任何页面模板内），全局
    // currentSecondaryPageBackdrop 里留着的是**上一个页面**的背板，直接采会采样到别的页。
    // 所以由 NavGraph 显式传它自己那块 sheetBlurBackdrop（挂在 NavDisplay 上，
    // 与弹窗是兄弟关系，不自采样）。
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
) {
    val haptic = LocalHapticFeedback.current

    // 选择的时:分:秒是冷藏时长，解锁时间 = 现在 + 时长
    // 「永久」档：小时拨到 -1（000 上面一格），冷藏到永远（解锁时间用 Long.MAX_VALUE）
    var coldStorageHours by remember { mutableIntStateOf(0) }
    var coldStorageMinutes by remember { mutableIntStateOf(0) }
    var coldStorageSeconds by remember { mutableIntStateOf(0) }
    val isForever = coldStorageHours == -1
    // 每次打开重置为 0（上一轮的选择不残留）
    LaunchedEffect(show, target) {
        if (show) {
            coldStorageHours = 0
            coldStorageMinutes = 0
            coldStorageSeconds = 0
        }
    }

    // 小屏横屏等比缩小（照搬 PlayerOverlayScreen 的 compactDialogDensity 口径）
    val baseDensity = LocalDensity.current
    val compactDialogDensity = if (LocalConfiguration.current.screenHeightDp < 480) {
        Density(
            density = baseDensity.density * (LocalConfiguration.current.screenHeightDp / 480f).coerceIn(0.72f, 1f),
            fontScale = baseDensity.fontScale,
        )
    } else baseDensity

    MgaideWindowDialog(
        show = show,
        title = tr("冷藏模式", ja = "保管モード", en = "Cold storage", hk = "冷藏模式"),
        backdrop = backdrop,
        onDismissRequest = onDismissRequest,
    ) {
        CompositionLocalProvider(LocalDensity provides compactDialogDensity) {
            WindowNavigationEventBridge()
            WindowDialogBackGate { onDismissRequest() }
            MiuixIndicationProvider {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberPicker(
                            value = coldStorageHours,
                            // -1 = 永久（显示在 000 上面一格）；滚到永久后时/分不再参与
                            onValueChange = {
                                coldStorageHours = it
                                if (it == -1) {
                                    coldStorageMinutes = 0
                                    coldStorageSeconds = 0
                                }
                            },
                            range = -1..999,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { if (it == -1) tr("永久", ja = "永久", en = "Forever", hk = "永久") else String.format("%03d", it) },
                            wrapAround = false,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            ":",
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = if (isForever) {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.offset(y = (-2).dp)
                        )
                        NumberPicker(
                            value = coldStorageMinutes,
                            onValueChange = { coldStorageMinutes = it },
                            range = 0..59,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { String.format("%02d", it) },
                            wrapAround = true,
                            // 永久档下置灰且不可滚动（组件内建禁用态配色）
                            enabled = !isForever,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            ":",
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = if (isForever) {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.offset(y = (-2).dp)
                        )
                        NumberPicker(
                            value = coldStorageSeconds,
                            onValueChange = { coldStorageSeconds = it },
                            range = 0..59,
                            visibleItemCount = 3,
                            itemHeight = 60.dp,
                            label = { String.format("%02d", it) },
                            wrapAround = true,
                            enabled = !isForever,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MgDialogTextButton(
                            text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDismissRequest()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        MgDialogTextButton(
                            text = tr("冷藏", ja = "保管", en = "Store", hk = "冷藏"),
                            modifier = Modifier.weight(1f),
                            enabled = isForever ||
                                (coldStorageHours * 3600L + coldStorageMinutes * 60L + coldStorageSeconds) > 0,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                if (isForever) {
                                    // 永久：解锁时间用哨兵值 Long.MAX_VALUE（各展示处以"永久"呈现）
                                    target?.let { song ->
                                        viewModel.coldStorageSong(song, Long.MAX_VALUE)
                                    }
                                } else {
                                    val durationMs =
                                        (coldStorageHours * 3600L + coldStorageMinutes * 60L + coldStorageSeconds) * 1000L
                                    if (durationMs > 0) {
                                        target?.let { song ->
                                            viewModel.coldStorageSong(song, System.currentTimeMillis() + durationMs)
                                        }
                                    }
                                }
                                onDismissRequest()
                            },
                            role = GlassDialogButtonRole.Primary,
                        )
                    }
                }
            }
        }
    }
}
