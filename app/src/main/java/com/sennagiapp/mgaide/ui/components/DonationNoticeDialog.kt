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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate

/**
 * 打赏须知确认弹窗（在「我的」页 / 设置页的打赏入口处弹出）。
 *
 * 「同意」→ [onAgree]（调用方负责写入已同意标记并跳转打赏页）；
 * 「取消」/点外部/返回 → [onDismiss]，不算同意。
 */
@Composable
fun DonationNoticeDialog(
    show: Boolean,
    onAgree: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    MgaideWindowDialog(
        show = show,
        title = tr("打赏须知", ja = "寄付にあたって", en = "About donations", hk = "打賞須知"),
        onDismissRequest = onDismiss
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate(onDismiss)
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr("打赏属于自愿行为，打赏后不支持退款", ja = "寄付は任意であり、寄付後の返金には対応しておりません", en = "Donations are voluntary and non-refundable", hk = "打賞屬於自願行為，打賞後不支持退款"),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        // 取消用卡片色，与强调色的「同意」形成主次对比（同「解除屏蔽」确认悬浮窗）
                        colors = ButtonDefaults.buttonColors(
                            color = MiuixTheme.colorScheme.surfaceContainer
                        ),
                        cornerRadius = 16.dp
                    ) {
                        Text(
                            text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onAgree()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 16.dp
                    ) {
                        Text(
                            text = tr("同意", ja = "同意する", en = "Agree", hk = "同意"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
