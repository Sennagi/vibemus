package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 用户已经点掉「知道了」的维护截止时刻（本进程内有效）。
 *
 * 用 Compose State 而不是普通变量：点击后要立刻触发重组把弹窗收掉；
 * 取值按维护截止时刻区分——配置换了一段新的维护时间会重新弹。
 */
private val maintenanceDismissedUntil = mutableStateOf<Long?>(null)

/**
 * 当前是否处于停机维护期（与用户有没有点掉弹窗无关；到维护截止时刻自动触发一次重组）。
 */
@Composable
internal fun rememberCloudMaintenanceActive(): Boolean {
    val policy by CloudEndpoint.policy.collectAsState()
    val until = policy.maintenanceUntilMs
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        nowMs = System.currentTimeMillis()
        if (until != null && until > nowMs) {
            delay(until - nowMs)
            nowMs = System.currentTimeMillis()
        }
    }
    return until != null && nowMs < until
}

/**
 * 当前是否该弹「服务器维护中」（2026-12-16 用户口径）。
 *
 * 判定：`ipcha.json` 的 `停机维护` 配置了截止时刻且当前时间还没到，用户这条维护还没点掉。
 * 到点后自动收起。
 */
@Composable
internal fun rememberCloudMaintenanceState(): Boolean {
    if (!rememberCloudMaintenanceActive()) return false
    val until = CloudEndpoint.currentPolicy().maintenanceUntilMs ?: return false
    return maintenanceDismissedUntil.value != until
}

/** 用户点了「知道了」：本次维护期间本进程不再弹。 */
internal fun dismissCloudMaintenance() {
    CloudEndpoint.currentPolicy().maintenanceUntilMs?.let { maintenanceDismissedUntil.value = it }
}

/**
 * 服务器维护提示（2026-12-16 用户口径）。
 *
 * 标题「服务器维护中」，副文本说明维护截止时间之前无法使用同步数据功能、其余功能正常。
 * 挂在 NavGraph 根级 zIndex 8f，经 [MgaideWindowDialog] 走根 Scaffold 的 popup 槽渲染，
 * 层级高于底栏 / mini / 播放界面，任何页面上都能盖住。
 */
@Composable
internal fun CloudMaintenanceDialog(
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // 常驻组合：show 跟随维护状态，收起时交给 GlassDialog 播退出动画
    //（2026-12-16 用户「服务器维护中弹窗怎么没有退出动画」：原来调用点用 if(...) 包着，
    // 状态一变直接销毁整棵组合，退场动画没机会播）。
    val show = rememberCloudMaintenanceState()
    val activeUntil = CloudEndpoint.policy.collectAsState().value.maintenanceUntilMs
    // 退出动画期间保留最后一次的截止时刻文案，避免策略清空后文案突然变空。
    var shownUntil by remember { mutableLongStateOf(activeUntil ?: 0L) }
    LaunchedEffect(activeUntil) {
        if (activeUntil != null && activeUntil > 0L) shownUntil = activeUntil
    }
    val timeText = (shownUntil.takeIf { it > 0L } ?: activeUntil)
        ?.let { CloudEndpoint.formatMaintenanceTime(it) }.orEmpty()
    MgaideWindowDialog(
        show = show,
        title = tr("服务器维护中", ja = "サーバーメンテナンス中", en = "Server under maintenance", hk = "伺服器維護中"),
        // 点外部 / 返回不关闭：这是服务端状态提示，只能点按钮确认。
        onDismissRequest = null,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    "在${timeText}之前，将无法使用同步数据功能，其余功能可正常使用",
                    ja = "${timeText} まで、データ同期機能はご利用いただけません。その他の機能は通常どおり使えます",
                    en = "Data sync is unavailable until $timeText. Other features work normally.",
                    hk = "在${timeText}之前，將無法使用同步數據功能，其餘功能可正常使用",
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
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    cornerRadius = 16.dp,
                ) {
                    Text(
                        text = tr("知道了", ja = "了解", en = "OK", hk = "知道了"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
