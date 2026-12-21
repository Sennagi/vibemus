package com.sennagiapp.mgaide.ui.tools

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.home.LocalRailState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import java.io.IOException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

// 远程纪念日数据源
private const val MemorialDataUrl =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/09/11/avDjqoAp_%E7%BA%AA%E5%BF%B5%E6%97%A5.json"

data class MemorialResponseItem(
    val index: Int = 0,
    val title: String = "",
    val content: String? = null,
    val date: String = "",
)

/** 单个日期；year 为 null 表示每年重复（M.D），否则为单次事件（Y.M.D） */
data class MemorialDate(val year: Int?, val month: Int, val day: Int)

data class MemorialEntry(
    val index: Int,
    val title: String,
    val content: String,
    val dates: List<MemorialDate>,
) {
    /** 最早一次纪念日（含年份），用于"已过去"的总天数计算；纯周年条目返回 null */
    val firstDatedDate: MemorialDate? by lazy { dates.filter { it.year != null }.minByOrNull { it.year!! } }
}

private fun MemorialResponseItem.toEntry(): MemorialEntry? {
    if (title.isBlank() || date.isBlank()) return null
    val dates = date.split(",").mapNotNull { part ->
        val seg = part.trim().split(".").map { it.trim().toIntOrNull() }
        when {
            seg.size >= 3 && seg[0] != null && seg[1] != null && seg[2] != null ->
                MemorialDate(seg[0], seg[1]!!, seg[2]!!)
            seg.size == 2 && seg[0] != null && seg[1] != null ->
                MemorialDate(null, seg[0]!!, seg[1]!!)
            else -> null
        }
    }
    if (dates.isEmpty()) return null
    return MemorialEntry(index = index, title = title, content = content.orEmpty(), dates = dates)
}

private class OccurrenceInfo(val nextDay: Long, val lastPastDay: Long, val totalDays: Long?)

/** 所有纪念日按周年重复计算：nextDay=最近未来/今天周年，lastPastDay=最近过去周年；
 *  totalDays=从最早一次纪念日至今的总天数（纯周年条目为 null） */
private fun occurrenceOf(entry: MemorialEntry, today: LocalDate): OccurrenceInfo? {
    var nextDay = Long.MAX_VALUE
    var lastPastDay = Long.MIN_VALUE
    val todayEpoch = today.toEpochDay()
    for (d in entry.dates) {
        for (y in intArrayOf(today.year - 1, today.year, today.year + 1)) {
            val monthLen = LocalDate.of(y, d.month, 1).lengthOfMonth()
            val date = runCatching { LocalDate.of(y, d.month, d.day.coerceAtMost(monthLen)) }.getOrNull() ?: continue
            val epoch = date.toEpochDay()
            if (epoch <= todayEpoch && epoch > lastPastDay) lastPastDay = epoch
            if (epoch >= todayEpoch && epoch < nextDay) nextDay = epoch
        }
    }
    if (nextDay == Long.MAX_VALUE) return null
    val totalDays = entry.firstDatedDate?.let { first ->
        runCatching {
            ChronoUnit.DAYS.between(LocalDate.of(first.year!!, first.month, first.day), today)
        }.getOrNull()
    }
    return OccurrenceInfo(nextDay, lastPastDay, totalDays)
}

@Composable
internal fun MemorialDayScreen(onBack: () -> Unit) {
    val today = remember { LocalDate.now() }
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // 大屏横屏：左栏展开=2列，收起=3列；大屏竖屏固定 2 列；小屏 1 列
    val railState = LocalRailState.current
    val columnCount = when {
        !isWideScreen -> 1
        isLandscape -> if (railState?.expanded == true) 2 else 3
        else -> 2
    }
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<MemorialEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var detailEntry by remember { mutableStateOf<MemorialEntry?>(null) }

    LaunchedEffect(refreshKey) {
        isLoading = true
        loadError = null
        scope.launch(Dispatchers.IO) {
            try {
                val client = AppHttp.client
                val request = Request.Builder().url(MemorialDataUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val responseData = response.body?.string() ?: throw IOException(tr("响应内容为空", ja = "レスポンスが空です", en = "Empty response", hk = "回應內容為空"))
                    val type = object : TypeToken<List<MemorialResponseItem>>() {}.type
                    val remote: List<MemorialResponseItem> = AppJson.gson.fromJson(responseData, type)
                    val parsed = remote.mapNotNull { it.toEntry() }
                    withContext(Dispatchers.Main) {
                        entries = parsed
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    loadError = e.message
                        ?: tr("网络请求失败", ja = "通信に失敗しました", en = "Request failed", hk = "網絡請求失敗")
                    isLoading = false
                }
            }
        }
    }

    val sortedItems = remember(entries) {
        entries.mapNotNull { e -> occurrenceOf(e, today)?.let { e to it } }
            .sortedBy { it.second.nextDay }
    }
    val skeletonAlpha by rememberInfiniteTransition(label = "memorial_skeleton")
        .animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "memorial_skeleton_anim"
        )

    MgListPage(title = tr("纪念日", ja = "記念日", en = "Anniversaries", hk = "紀念日"), onBack = onBack) {
        if (isLoading) {
            items(6) {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    SkeletonCard(alpha = skeletonAlpha)
                }
            }
        } else if (loadError != null) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tr("加载失败", ja = "読み込み失敗", en = "Failed to load", hk = "載入失敗") + ": $loadError",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            onClick = { refreshKey++ },
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.surface,
                            modifier = Modifier.height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr("重试", ja = "再試行", en = "Retry", hk = "重試"),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 32.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (sortedItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("暂无纪念日", ja = "記念日がありません", en = "No anniversaries yet", hk = "暫無紀念日"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            if (columnCount == 1) {
                items(sortedItems) { (entry, occ) ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        CountdownCard(
                            entry = entry,
                            occ = occ,
                            today = today,
                            onClick = { detailEntry = entry }
                        )
                    }
                }
            } else {
                val rows = sortedItems.chunked(columnCount)
                items(rows.size) { rowIdx ->
                    val row = rows[rowIdx]
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { (entry, occ) ->
                            Box(modifier = Modifier.weight(1f)) {
                                CountdownCard(
                                    entry = entry,
                                    occ = occ,
                                    today = today,
                                    onClick = { detailEntry = entry }
                                )
                            }
                        }
                        repeat(columnCount - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                ContactFooter()
            }
        }
    }

    val detail = detailEntry
    if (detail != null) {
        DetailDialog(
            entry = detail,
            today = today,
            onDismiss = { detailEntry = null }
        )
    }
}

@Composable
private fun CountdownCard(
    entry: MemorialEntry,
    occ: OccurrenceInfo,
    today: LocalDate,
    onClick: () -> Unit,
) {
    val focusDate = LocalDate.ofEpochDay(occ.nextDay)
    val dateLabel = memorialDateLabel(focusDate.monthValue, focusDate.dayOfMonth)
    val nextDays = ChronoUnit.DAYS.between(today, focusDate)
    val isToday = nextDays == 0L
    val isWithinMonth = nextDays in 1..30
    // "已过去" = 距离第一次该纪念日的总天数（无年份的纯周年条目没有"第一次"，不显示）
    val totalDays = occ.totalDays

    // 当天=强调色底+白字；仅"Hanser·生日"用淡强调色底；其它生日/纪念日=常规卡片（一月内日期用强调色）
    val isBirthday = entry.title == "Hanser·生日"
    val primary = MaterialTheme.colorScheme.primary
    val cardColor = when {
        isToday -> primary
        isBirthday -> primary.copy(alpha = 0.14f)
        else -> MiuixTheme.colorScheme.surfaceContainer
    }
    val titleColor = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface
    val bodyColor =
        if (isToday) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val dateColor =
        when {
            isToday -> Color.White
            isWithinMonth -> primary
            else -> MaterialTheme.colorScheme.onSurface
        }

    Card(
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = cardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = dateLabel,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = dateColor
                )
            }
            if (entry.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.content,
                    fontSize = 13.sp,
                    color = bodyColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            val nextText = if (isToday) {
                tr("距下次 今天", ja = "次回まで 今日", en = "Today", hk = "距下次 今天")
            } else {
                tr("距下次 %d天", ja = "次回まで %d日", en = "In %d days", hk = "距下次 %d天").format(nextDays)
            }
            Text(
                text = if (totalDays != null) {
                    tr("已过去 %d天", ja = "%d日前", en = "%d days ago", hk = "已過去 %d天").format(totalDays) +
                        " | " + nextText
                } else nextText,
                fontSize = 12.sp,
                color = bodyColor
            )
        }
    }
}

@Composable
private fun DetailDialog(entry: MemorialEntry, today: LocalDate, onDismiss: () -> Unit) {
    val occ = remember(entry) { occurrenceOf(entry, today) }
    // 延迟 400ms 再真正移除弹窗，给 WindowDialog 留出退出动画时间（与 UID 弹窗 dismiss 模式一致）
    var dialogVisible by remember { mutableStateOf(true) }
    var pendingDismiss by remember { mutableStateOf(false) }

    LaunchedEffect(pendingDismiss) {
        if (pendingDismiss) {
            kotlinx.coroutines.delay(400)
            dialogVisible = false
            onDismiss()
        }
    }
    val dismiss: () -> Unit = {
        if (!pendingDismiss) {
            pendingDismiss = true
            dialogVisible = false
        }
    }

    MgaideWindowDialog(
        show = dialogVisible,
        title = entry.title,
        onDismissRequest = dismiss
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { dismiss() }
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                val dateText = entry.dates.joinToString("、") { d ->
                    if (d.year != null) {
                        tr("%d年%d月%d日", ja = "%d年%d月%d日", en = "%d/%d/%d", hk = "%d年%d月%d日")
                            .format(d.year, d.month, d.day)
                    } else {
                        tr("每年%d月%d日", ja = "毎年%d月%d日", en = "Every %d/%d", hk = "每年%d月%d日")
                            .format(d.month, d.day)
                    }
                }
                Text(
                    text = tr("日期", ja = "日付", en = "Date", hk = "日期") + "：$dateText",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (entry.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr("备注", ja = "メモ", en = "Note", hk = "備註") + "：${entry.content}",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (occ != null) {
                    val nextDays = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(occ.nextDay))
                    val nextText = if (nextDays == 0L) {
                        tr("距下次 今天", ja = "次回まで 今日", en = "Today", hk = "距下次 今天")
                    } else {
                        tr("距下次 %d天", ja = "次回まで %d日", en = "In %d days", hk = "距下次 %d天")
                            .format(nextDays)
                    }
                    val distText = if (occ.totalDays != null) {
                        tr("已过去 %d天", ja = "%d日前", en = "%d days ago", hk = "已過去 %d天").format(occ.totalDays) +
                            " | " + nextText
                    } else nextText
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr("距离", ja = "残り", en = "Distance", hk = "距離") + "：$distText",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                MgDialogTextButton(
                    text = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                    onClick = dismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ContactFooter() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val email = "sennagi@qq.com"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = tr("如有其它纪念日请联系我 ", ja = "他の記念日があればご連絡ください ", en = "Contact me for other anniversaries ", hk = "如有其它紀念日請聯繫我 "),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = email,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable {
                clipboard.setText(AnnotatedString(email))
                Toast.makeText(
                    context,
                    tr("已复制", ja = "コピーしました", en = "Copied", hk = "已複製") + " $email",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun SkeletonCard(alpha: Float) {
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
    Card(
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 16.dp)
                    .background(barColor, RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 12.dp)
                    .background(barColor, RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 12.dp)
                    .background(barColor, RoundedCornerShape(4.dp))
            )
        }
    }
}

/**
 * 纪念日日期标签。中文「5月15日」，日英走 `5/15` 这类短格式。
 */
private fun memorialDateLabel(month: Int, day: Int): String = tr(
    "%d月%d日",
    ja = "%d/%d",
    en = "%d/%d",
    hk = "%d月%d日",
).format(month, day)
