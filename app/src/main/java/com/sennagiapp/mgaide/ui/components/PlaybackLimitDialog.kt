package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.playback.PlaybackLimit
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole

/**
 * 未登录每日播放上限提示（2026-12-16 用户「未登录用户只允许一天播放三首歌，
 * 请你全局做好限制逻辑」）。
 *
 * 第 4 首不同的歌被 [PlaybackLimit.tryConsume] 拦下时置 [PlaybackLimit.limitReachedState]，
 * 由 NavGraph 根级常驻挂载弹出：标题说明上限，副文引导登录，按钮「去登录」（跳账号页）/「知道了」。
 * 常驻组合、只驱动 show，关闭时有 GlassDialog 退场动画。
 */
@Composable
internal fun PlaybackLimitDialog(
    onGoLogin: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val show = PlaybackLimit.limitReachedState.value
    MgaideWindowDialog(
        show = show,
        title = tr(
            "今日试听已达上限",
            ja = "本日の試聴上限に達しました",
            en = "Daily listening limit reached",
            hk = "今日試聽已達上限",
        ),
        summary = tr(
            "未登录用户每天只能播放 3 首歌，登录后可无限畅听",
            ja = "未ログインでは1日3曲まで再生できます。ログインすると無制限に聴けます",
            en = "Signed-out users can play 3 songs a day. Sign in for unlimited listening.",
            hk = "未登入用戶每日只可以播放 3 首歌，登入後可以無限收聽",
        ),
        onDismissRequest = { PlaybackLimit.dismissLimitReached() },
    ) {
        WindowNavigationEventBridge()
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr(
                        "明天 0 点额度自动刷新",
                        ja = "明日0時にリセットされます",
                        en = "Quota resets at midnight",
                        hk = "聽朝 0 點額度自動刷新",
                    ),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MgDialogTextButton(
                        text = tr("知道了", ja = "了解", en = "OK", hk = "知道喇"),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            PlaybackLimit.dismissLimitReached()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("去登录", ja = "ログイン", en = "Sign in", hk = "去登入"),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            PlaybackLimit.dismissLimitReached()
                            onGoLogin()
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}
