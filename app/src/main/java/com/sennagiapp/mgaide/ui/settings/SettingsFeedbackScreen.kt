package com.sennagiapp.mgaide.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.local.CrashLogHelper
import com.sennagiapp.mgaide.data.local.LogFileEntry
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.tools.openGroupLinkInQq
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 设置 → 问题反馈。
 *
 * 从上到下：日志录制、反馈渠道（Q群 / 邮箱）、日志历史。
 * 日志录制与崩溃兜底见 [CrashLogHelper]。
 *
 * ## 2026-12-12 整页重做
 *
 * 用户原话：「全部推翻用 miuix 的控件去重做，天天自绘一堆奇形怪状的。
 * 设置-音频页这么好例子你不参考或者说照搬」。
 *
 * 之前这页自绘了 `SectionTitle` / `CardBlock` / `ActionButton` / `ChannelRow`
 * 四套壳，圆角、内边距、字重全是估的，跟设置-音频页一比就不对。
 * 现在完全照搬 [SettingsAudioScreen] 的结构：
 *
 * - 容器换成 `SettingsSecondaryPage`（与音频页同一个）；
 * - 每组 = 一个 item，**小标题与卡片同处一个 item**，组间由 12dp itemSpacing 拉开；
 * - 卡片是 miuix `Card(cornerRadius = 20.dp, insideMargin = PaddingValues(0.dp))`；
 * - 行是 miuix `BasicComponent` / `ArrowPreference`，按钮是 miuix `Button` / `TextButton`。
 *
 * 页面内不再有任何一个自绘圆角背景。
 */
@Composable
internal fun SettingsFeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var recording by remember { mutableStateOf(CrashLogHelper.isRecording) }
    var canShare by remember { mutableStateOf(CrashLogHelper.hasReadyRecording) }
    var elapsedSec by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<LogFileEntry>>(emptyList()) }

    fun refreshHistory() {
        history = CrashLogHelper.listHistory(context)
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { CrashLogHelper.ensureRecovered(context) }
        recording = CrashLogHelper.isRecording
        canShare = CrashLogHelper.hasReadyRecording
        elapsedSec = (CrashLogHelper.recordingElapsedMs() / 1000L).toInt()
        refreshHistory()
    }

    // 录制中每秒刷新剩余时长；到点自动结束
    LaunchedEffect(recording) {
        if (!recording) return@LaunchedEffect
        while (true) {
            delay(1000L)
            CrashLogHelper.ensureRecordingNotExpired()
            recording = CrashLogHelper.isRecording
            canShare = CrashLogHelper.hasReadyRecording
            elapsedSec = (CrashLogHelper.recordingElapsedMs() / 1000L).toInt()
            if (!recording) {
                refreshHistory()
                break
            }
        }
    }

    SettingsSecondaryPage(
        title = tr("问题反馈", ja = "フィードバック", en = "Feedback", hk = "問題回報"),
        onBack = onBack
    ) {
        // ── 日志录制 ──
        item {
            val status = when {
                recording -> {
                    val remain = ((CrashLogHelper.MAX_RECORD_MS / 1000L) - elapsedSec).coerceAtLeast(0)
                    val mm = remain / 60
                    val ss = (remain % 60).toString().padStart(2, '0')
                    tr(
                        "录制中 · 剩余 $mm:$ss",
                        ja = "録画中 · 残り $mm:$ss",
                        en = "Recording · $mm:ss left",
                        hk = "錄製中 · 剩 $mm:$ss"
                    )
                }
                canShare -> when (CrashLogHelper.readyReason) {
                    "crash" -> tr("已捕获崩溃，可直接分享", ja = "クラッシュを記録しました", en = "Crash captured", hk = "已捕捉到崩潰")
                    "process_killed" -> tr("上次录制被系统中断，已保存", ja = "前回の録画は中断されましたが保存済みです", en = "Previous recording was interrupted but saved", hk = "上次錄製被系統中斷，已保存")
                    "timeout_30min" -> tr("已录满 30 分钟", ja = "30分間録画しました", en = "Recorded the full 30 min", hk = "已錄滿 30 分鐘")
                    else -> tr("录制已结束，可分享", ja = "録画が終了しました", en = "Recording finished", hk = "錄製已結束，可分享")
                }
                else -> tr(
                    "录制期间的操作与崩溃会写入日志，最长 30 分钟",
                    ja = "録画中の操作とクラッシュを記録します（最大30分）",
                    en = "Records actions and crashes while active, up to 30 min",
                    hk = "錄製期間嘅操作同崩潰會寫入日誌，最長 30 分鐘"
                )
            }
            SmallTitle(
                text = tr("日志录制", ja = "ログ記録", en = "Log recording", hk = "日誌錄製"),
                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
            )
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 状态说明走 BasicComponent 的 summary 位，不再手写 13sp 灰字
                    BasicComponent(
                        title = tr("录制状态", ja = "録画の状態", en = "Status", hk = "錄製狀態"),
                        summary = status,
                        endActions = {
                            if (recording) {
                                Text(
                                    text = tr("进行中", ja = "実行中", en = "Active", hk = "進行中"),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        },
                        onClick = null
                    )
                    // 两个操作按钮：miuix Button / TextButton，与弹窗按钮同一套材质
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            text = if (recording) {
                                tr("停止", ja = "停止", en = "Stop", hk = "停止")
                            } else {
                                tr("开始录制", ja = "録画開始", en = "Start", hk = "開始錄製")
                            },
                            onClick = {
                                if (!busy) {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    busy = true
                                    scope.launch {
                                        val wasRecording = CrashLogHelper.isRecording
                                        withContext(Dispatchers.IO) {
                                            if (wasRecording) {
                                                CrashLogHelper.stopRecording(context, "manual")
                                            } else {
                                                CrashLogHelper.startRecording(context)
                                            }
                                        }
                                        busy = false
                                        recording = CrashLogHelper.isRecording
                                        canShare = CrashLogHelper.hasReadyRecording
                                        elapsedSec = (CrashLogHelper.recordingElapsedMs() / 1000L).toInt()
                                        if (wasRecording) refreshHistory()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            cornerRadius = 16.dp,
                            enabled = !busy
                        )
                        Button(
                            onClick = {
                                if (!busy) {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    busy = true
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            CrashLogHelper.shareReadyRecording(context)
                                        }
                                        busy = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            cornerRadius = 16.dp,
                            enabled = canShare && !busy
                        ) {
                            Text(
                                text = tr("分享", ja = "共有", en = "Share", hk = "分享"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // ── 反馈渠道 ──
        item {
            SmallTitle(
                text = tr("反馈渠道", ja = "連絡先", en = "Channels", hk = "回報渠道"),
                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
            )
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("Q群反馈", ja = "QQグループ", en = "QQ group", hk = "Q群回報"),
                        summary = "702641288",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            openGroupLinkInQq(context, "702641288")
                        }
                    )
                    ArrowPreference(
                        title = tr("邮箱反馈", ja = "メールで報告", en = "Email", hk = "郵箱回報"),
                        summary = "sennagi@qq.com",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:sennagi@qq.com")
                                putExtra(Intent.EXTRA_SUBJECT, "MGAide Feedback")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    )
                }
            }
        }

        // ── 日志历史 ──
        item {
            SmallTitle(
                text = tr("日志历史", ja = "ログ履歴", en = "Log history", hk = "日誌歷史"),
                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
            )
            // 整段历史塞进同一张 Card：miuix 的卡片内行与行之间自带分隔线，
            // 不再需要 rowShapeFor 那套首尾圆角拼接。
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (history.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Text(
                                text = tr(
                                    "暂无日志。开始录制或发生崩溃后会出现在这里",
                                    ja = "ログはまだありません。録画やクラッシュで作成されます",
                                    en = "No logs yet — they appear after recording or a crash",
                                    hk = "暫時冇日誌。開始錄製或發生崩潰之後會出現"
                                ),
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        history.forEach { entry ->
                            BasicComponent(
                                title = formatTime(entry.time),
                                summary = buildSubtitle(entry),
                                endActions = {
                                    TextButton(
                                        text = tr("分享", ja = "共有", en = "Share", hk = "分享"),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            CrashLogHelper.shareHistoryFile(context, entry)
                                        },
                                        textStyle = MiuixTheme.textStyles.body2,
                                    )
                                },
                                onClick = null
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildSubtitle(entry: LogFileEntry): String {
    val kind = if (entry.isCrash) {
        tr("崩溃", ja = "クラッシュ", en = "Crash", hk = "崩潰")
    } else {
        tr("录制", ja = "録画", en = "Recording", hk = "錄製")
    }
    val size = when {
        entry.sizeBytes >= 1024 * 1024 -> "%.1f MB".format(Locale.ROOT, entry.sizeBytes / 1024f / 1024f)
        entry.sizeBytes >= 1024 -> "%.0f KB".format(Locale.ROOT, entry.sizeBytes / 1024f)
        else -> "${entry.sizeBytes} B"
    }
    return "$kind · $size"
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date(millis))
