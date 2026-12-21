package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.data.library.setBlockAccompaniment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.data.playback.setSeekBarMode

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

@Suppress("UnusedPrivateProperty")
// 下拉浮层定位：贴右侧、优先展开在下（设置-音频页与播放界面编辑面板共用）
internal val AudioPopupPositionProvider = object : PopupPositionProvider {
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

    override fun getMargins() = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)
}

/**
 * 设置 → 音频（本地播放器版）：保留与播放本身相关的开关 + 屏蔽分组。
 * 原版里的「屏蔽 FM / 歌曲冷藏 / 下载命名 / 缓存管理」是在线曲库功能，随掏空一并删除；
 * 「屏蔽歌手 / 屏蔽伴奏」对本地曲库同样有效，予以保留。
 */
@Composable
internal fun SettingsAudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val audioState = rememberAudioSettingsState()

    val blockedArtists = rememberBlockedArtists()

    val blockAccompaniment = rememberBlockAccompanimentState()

    SettingsSecondaryPage(
        title = tr("音频", ja = "オーディオ", en = "Audio", hk = "音訊"),
        onBack = onBack
    ) {
        item {
            val navController = LocalNavController.current
            SmallTitle(text = tr("样式", ja = "スタイル", en = "Style", hk = "樣式"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("播放样式", ja = "再生スタイル", en = "Player style", hk = "播放樣式"),
                        // 摘要 = 当前皮肤（2026-10-24 用户口径：播放样式页升级为皮肤选择页）
                        summary = when (com.sennagiapp.mgaide.ui.player.rememberPlayerSkin()) {
                            com.sennagiapp.mgaide.ui.player.PlayerSkin.DEFAULT -> tr("经典", ja = "クラシック", en = "Classic", hk = "經典")
                            com.sennagiapp.mgaide.ui.player.PlayerSkin.VINYL -> tr("黑胶", ja = "レコード", en = "Vinyl", hk = "黑膠")
                        },
                        onClick = { navController?.push(Route.SettingsPlaybackStyle) }
                    )
                    // 2026-12-15 用户要求：设置-音频新增「背屏样式」入口，位于「播放样式」下方，
                    // 仅对小米 17 Pro / 17 Pro Max / 18 Pro / 18 Pro Max 定向显示（见 RearScreenDeviceSupport）。
                    if (com.sennagiapp.mgaide.utils.RearScreenDeviceSupport.isSupported()) {
                        ArrowPreference(
                            title = tr("背屏样式", ja = "背画面スタイル", en = "Rear screen style", hk = "背屏樣式"),
                            onClick = { navController?.push(Route.SettingsRearScreenStyle) }
                        )
                    }
                }
            }
        }

        item {
            val navController = LocalNavController.current
            SmallTitle(text = tr("屏蔽", ja = "ブロック", en = "Blocking", hk = "屏蔽"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("屏蔽歌手", ja = "歌手をブロック", en = "Blocked artists", hk = "屏蔽歌手"),
                        summary = formatBlockedArtistsSummary(blockedArtists),
                        onClick = { navController?.push(Route.BlockedArtists) }
                    )
                    SwitchPreference(
                        checked = blockAccompaniment.value,
                        onCheckedChange = { setBlockAccompaniment(context, it) },
                        title = tr("屏蔽伴奏", ja = "伴奏をブロック", en = "Block instrumentals", hk = "屏蔽伴奏"),
                        summary = tr("开启后屏蔽歌名或标签带「伴奏」的歌曲", ja = "オンにすると曲名やタグに「伴奏」を含む曲をブロックします", en = "Blocks songs whose title or tags mention instrumentals", hk = "開啟後屏蔽歌名或標籤帶「伴奏」的歌曲")
                    )
                }
            }
        }

        item {
            val navController = LocalNavController.current
            val floatingSummary = when {
                !android.provider.Settings.canDrawOverlays(context) -> tr("需要悬浮窗权限", ja = "オーバーレイ権限が必要です", en = "Overlay permission required", hk = "需要懸浮窗權限")
                audioState.value.floatingLyricsEnabled -> tr("已开启", ja = "オン", en = "On", hk = "已開啟")
                else -> tr("未开启", ja = "オフ", en = "Off", hk = "未開啟")
            }
            SmallTitle(text = tr("歌词桌面与歌词", ja = "歌詞デスクトップと歌詞", en = "Desktop & lyrics", hk = "歌詞桌面與歌詞"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("悬浮歌词", ja = "浮動歌詞", en = "Floating lyrics", hk = "懸浮歌詞"),
                        summary = floatingSummary,
                        onClick = { navController?.push(Route.FloatingLyrics) }
                    )
                    SwitchPreference(
                        checked = audioState.value.carLyricsEnabled,
                        onCheckedChange = { setCarLyricsEnabled(context, it) },
                        title = tr("车机歌词", ja = "カーナビ歌詞", en = "Car lyrics", hk = "車機歌詞"),
                        summary = tr("连接车载蓝牙时，歌词逐句同步到车机屏幕", ja = "車載Bluetooth接続時、歌詞を行ごとにカーナビ画面へ同期します", en = "Syncs lyrics line by line to the car screen over Bluetooth", hk = "連接車載藍牙時，歌詞逐句同步到車機屏幕")
                    )
                }
            }
        }

        item {
            SmallTitle(text = tr("其他", ja = "その他", en = "Other", hk = "其他"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        checked = audioState.value.listeningStatsEnabled,
                        onCheckedChange = { setListeningStatsEnabled(context, it) },
                        title = tr("听歌统计", ja = "再生統計", en = "Listening stats", hk = "聽歌統計"),
                        summary = tr("关闭后不记录听歌统计与听歌记录", ja = "オフにすると再生統計と履歴を記録しません", en = "Stops recording listening stats and history", hk = "關閉後不記錄聽歌統計與聽歌記錄")
                    )
                    SwitchPreference(
                        checked = audioState.value.keepScreenOnEnabled,
                        onCheckedChange = { setKeepScreenOnEnabled(context, it) },
                        title = tr("播放界面常亮", ja = "再生画面を常に点灯", en = "Keep player screen on", hk = "播放介面常亮"),
                        summary = tr("播放界面保持屏幕开启", ja = "再生画面では画面をオンのままにします", en = "Keeps the screen on while in the player", hk = "播放介面保持屏幕開啟")
                    )
                    // 播放/暂停淡入淡出（移植 Melox PlaybackVolumeFade）：
                    // 播放时 250ms 音量 0 → 1；暂停时 250ms 音量 → 0 后再真正暂停。
                    SwitchPreference(
                        checked = audioState.value.playbackPauseFade,
                        onCheckedChange = { setPlaybackPauseFade(context, it) },
                        title = tr("播放暂停时淡入淡出", ja = "再生/一時停止時にフェード", en = "Fade on play/pause", hk = "播放暫停時淡入淡出"),
                        summary = tr("播放时音量渐入、暂停时渐出，避免突然响起或掐断", ja = "再生時に音量を上げ、一時停止時に下げて急な出音や途切れを防ぎます", en = "Volume fades in on play and out on pause — no abrupt starts or cuts", hk = "播放時音量漸入、暫停時漸出，避免突然響起或掐斷")
                    )
                    // 允许同时播放：默认关 —— 其它应用（其它播放器/导航播报）开始播放时，
                    // 本应用自动暂停让出音频通道；开启后不理会音频焦点，两边同时出声。
                    SwitchPreference(
                        checked = audioState.value.allowConcurrentPlayback,
                        onCheckedChange = { setAllowConcurrentPlayback(context, it) },
                        title = tr("允许同时播放", ja = "同時再生を許可", en = "Allow simultaneous playback", hk = "允許同時播放"),
                        summary = tr("开启后其它应用播放时本应用不暂停；关闭时其它应用播放会自动停止本应用播放（来电等抢占也不再自动暂停）", ja = "オンにすると他アプリの再生中でも本アプリは一時停止しません。オフにすると他アプリの再生開始時に自動で止まります（着信などの割り込みでも自動一時停止はしません）", en = "On: keeps playing while other apps play. Off: pauses automatically when another app plays (call interruptions no longer auto-pause either)", hk = "開啟後其它應用播放時本應用不暫停；關閉時其它應用播放會自動停止本應用播放（來電等搶佔也不再自動暫停）")
                    )
                    // 进度条拖动模式下拉菜单（miuix GlassDropdownPreference）
                    val seekBarModes = listOf(SeekBarMode.RELATIVE_DRAG, SeekBarMode.TAP)
                    val seekBarModeLabels = listOf(
                        tr("相对位移式", ja = "スライド式", en = "Slide", hk = "相對位移式"),
                        tr("点按式", ja = "タップ式", en = "Tap", hk = "點按式"),
                    )
                    val seekBarModeIndex = seekBarModes.indexOf(audioState.value.seekBarMode).coerceIn(0, seekBarModes.lastIndex)
                    MgGlassDropdownPreference(
                        title = tr("进度条拖动模式", ja = "シークバーの操作方式", en = "Seek bar mode", hk = "進度條拖動模式"),
                        summary = tr("进度条的操作方式", ja = "シークバーの操作方法です", en = "How the seek bar responds", hk = "進度條的操作方式"),
                        items = seekBarModeLabels,
                        selectedIndex = seekBarModeIndex,
                        onSelectedIndexChange = { setSeekBarMode(context, seekBarModes[it]) },
                        backdrop = LocalSecondaryPageBackdrop.current,
                    )
                }
            }
        }

    }
}
