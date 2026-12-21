package com.sennagiapp.mgaide.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.tools.openUrlInBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.roundToInt
import com.sennagiapp.mgaide.data.network.AppHttp

// ---------------- 数据模型 ----------------

data class StatusHeartbeat(val status: Int, val ping: Int, val time: String)

data class StatusMonitor(val id: Int, val name: String)

data class StatusGroup(val name: String, val monitors: List<StatusMonitor>)

data class StatusPageData(
    val title: String,
    val groups: List<StatusGroup>
)

// 历史事件（Uptime Kuma incident / maintenance）
data class StatusIncident(
    val id: Int,
    val title: String,
    val content: String,
    val style: String,          // info / warning / danger
    val active: Boolean,        // 是否未解除
    val createdDate: String,
    val lastUpdatedDate: String
)

data class StatusMaintenance(
    val id: Int,
    val title: String,
    val description: String,
    val status: String,         // under-maintenance / scheduled / ended / inactive / unknown
    val dateRange: String
)

data class TownStatusResult(
    val page: StatusPageData?,
    val heartbeats: Map<Int, List<StatusHeartbeat>>,
    val incidents: List<StatusIncident>,
    val maintenances: List<StatusMaintenance>,
    val success: Boolean
)

enum class TownOverallStatus { LOADING, FAILED, UNKNOWN, OFFICIAL }

// ---------------- 网络与解析（Uptime Kuma 公开 API） ----------------

private const val STATUS_BASE = "https://status.mgtown.cn"
private const val STATUS_SLUG = "mgtown"

object TownStatusRepository {
    var cached: TownStatusResult? = null
        private set

    /** 缓存写入时刻（2026-11-14）：没有它小部件会一直显示第一次拉到的那份"早上八点"。 */
    private var cachedAt: Long = 0L

    /** 缓存有效期：状态页本身几分钟才更新一次，3 分钟足够新鲜，也避免每次切页都打网络。 */
    private const val CACHE_TTL_MS = 3 * 60 * 1000L

    /**
     * 未过期的缓存（过期返回 null，调用方自行 [refresh]）。
     * 小部件每次进「我的」页都会来取，不能像原来那样"有缓存就永远用缓存"。
     */
    fun cachedIfFresh(now: Long = System.currentTimeMillis()): TownStatusResult? =
        cached?.takeIf { now - cachedAt <= CACHE_TTL_MS }

    /** 最近一次拉取到的维护列表（status-page API 自带 maintenanceList） */
    var lastMaintenances: List<StatusMaintenance> = emptyList()
        private set

    suspend fun refresh(): TownStatusResult = withContext(Dispatchers.IO) {
        val client = AppHttp.newBuilder()
            .callTimeout(java.time.Duration.ofSeconds(15))
            .build()
        val pageBody = fetchBody(client, "$STATUS_BASE/api/status-page/$STATUS_SLUG")
            ?: return@withContext TownStatusResult(null, emptyMap(), emptyList(), emptyList(), false)
        val hbBody = fetchBody(client, "$STATUS_BASE/api/status-page/heartbeat/$STATUS_SLUG")
        val incidents = fetchIncidentHistory(client)
        try {
            val page = parsePage(pageBody)
            val maintenances = lastMaintenances
            val heartbeats = if (hbBody != null) parseHeartbeats(hbBody) else emptyMap()
            TownStatusResult(page, heartbeats, incidents, maintenances, true).also {
                cached = it
                cachedAt = System.currentTimeMillis()
            }
        } catch (e: Exception) {
            TownStatusResult(null, emptyMap(), emptyList(), emptyList(), false)
        }
    }

    /** 拉取事件历史（分页游标，取回全部；含未解除与已解除） */
    private fun fetchIncidentHistory(client: OkHttpClient): List<StatusIncident> {
        val out = mutableListOf<StatusIncident>()
        var cursor: String? = null
        repeat(5) { // 最多 5 页，防御性上限
            val url = buildString {
                append("$STATUS_BASE/api/status-page/$STATUS_SLUG/incident-history")
                if (cursor != null) append("?cursor=").append(java.net.URLEncoder.encode(cursor, "UTF-8"))
            }
            val body = fetchBody(client, url) ?: return out
            try {
                val obj = org.json.JSONObject(body)
                if (!obj.optBoolean("ok", false)) return out
                val arr = obj.optJSONArray("incidents") ?: return out
                for (i in 0 until arr.length()) {
                    val it = arr.optJSONObject(i) ?: continue
                    out.add(
                        StatusIncident(
                            id = it.optInt("id"),
                            title = it.optString("title"),
                            content = it.optString("content"),
                            style = it.optString("style", "info"),
                            active = it.optBoolean("active", false),
                            createdDate = it.optString("createdDate"),
                            lastUpdatedDate = it.optString("lastUpdatedDate")
                        )
                    )
                }
                if (!obj.optBoolean("hasMore", false)) return out
                cursor = obj.optString("nextCursor").takeIf { it.isNotEmpty() } ?: return out
            } catch (e: Exception) {
                return out
            }
        }
        return out
    }

    private fun fetchBody(client: OkHttpClient, url: String): String? {
        return try {
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("User-Agent", "MGAide/1.0 (town status page)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parsePage(body: String): StatusPageData {
        val obj = org.json.JSONObject(body)
        val title = obj.optJSONObject("config")?.optString("title").orEmpty()
        val groups = mutableListOf<StatusGroup>()
        val groupArr = obj.optJSONArray("publicGroupList") ?: return StatusPageData(title, emptyList())
        for (gi in 0 until groupArr.length()) {
            val g = groupArr.optJSONObject(gi) ?: continue
            val groupName = g.optString("name").trim()
            val monitors = mutableListOf<StatusMonitor>()
            val mArr = g.optJSONArray("monitorList")
            if (mArr != null) {
                for (mi in 0 until mArr.length()) {
                    val m = mArr.optJSONObject(mi) ?: continue
                    monitors.add(StatusMonitor(id = m.optInt("id"), name = m.optString("name")))
                }
            }
            if (groupName.isNotEmpty() && monitors.isNotEmpty()) {
                groups.add(StatusGroup(groupName, monitors))
            }
        }
        // 维护列表（官方 status-page API 自带）
        val maintenances = mutableListOf<StatusMaintenance>()
        val mArr2 = obj.optJSONArray("maintenanceList")
        if (mArr2 != null) {
            for (i in 0 until mArr2.length()) {
                val mt = mArr2.optJSONObject(i) ?: continue
                maintenances.add(
                    StatusMaintenance(
                        id = mt.optInt("id"),
                        title = mt.optString("title"),
                        description = mt.optString("description"),
                        status = parseMaintenanceStatus(mt.optJSONObject("status")),
                        dateRange = parseMaintenanceTimeRange(mt)
                    )
                )
            }
        }
        return StatusPageData(title, groups).also {
            lastMaintenances = maintenances
        }
    }

    /** maintenance.status 的 text 字段（官方 enum） */
    private fun parseMaintenanceStatus(st: org.json.JSONObject?): String {
        st ?: return "unknown"
        return st.optString("text", "unknown")
    }

    /** 维护时间窗文案 */
    private fun parseMaintenanceTimeRange(mt: org.json.JSONObject): String {
        val s = mt.optString("starttime").takeIf { it.isNotEmpty() } ?: return ""
        val e = mt.optString("endtime").takeIf { it.isNotEmpty() }
        return if (e != null) "$s ~ $e" else "$s 起"
    }

    private fun parseHeartbeats(body: String): Map<Int, List<StatusHeartbeat>> {
        val obj = org.json.JSONObject(body)
        val listObj = obj.optJSONObject("heartbeatList") ?: return emptyMap()
        val map = mutableMapOf<Int, List<StatusHeartbeat>>()
        val keys = listObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val arr = listObj.optJSONArray(key) ?: continue
            val items = mutableListOf<StatusHeartbeat>()
            for (i in 0 until arr.length()) {
                val h = arr.optJSONObject(i) ?: continue
                items.add(
                    StatusHeartbeat(
                        status = h.optInt("status", 2),
                        ping = h.optInt("ping", 0),
                        time = h.optString("time")
                    )
                )
            }
            key.toIntOrNull()?.let { map[it] = items }
        }
        return map
    }
}

// ---------------- 状态配色 ----------------

private val StatusGreen = Color(0xFF4CAF50)
private val StatusRed = Color(0xFFEF5350)
private val StatusAmber = Color(0xFFFFB300)
private val StatusGray = Color(0xFF9E9E9E)
private val StatusBlue = Color(0xFF42A5F5)

private fun heartbeatColor(status: Int): Color = when (status) {
    1 -> StatusGreen
    0 -> StatusRed
    3 -> StatusBlue
    2 -> StatusAmber
    else -> StatusGray
}

// ---------------- 文案工具（状态页与「我的」页小部件共用） ----------------

private val STATUS_CLOCK_FORMAT = java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.US)

/**
 * 心跳时间转设备本地时间（2026-11-14 用户反馈「我现在都下午了，却还显示刷新于早上八点，
 * 官网是最后更新于 2026-11-14 16:44:43」）。
 *
 * Uptime Kuma 的 `time` 是**不带时区标记的 UTC**（实测 `2026-11-14 11:27:50.197`），
 * 原来直接 `substring(11, 16)` 取的是 UTC 的 HH:mm，所以永远差一个时区。
 * 这里带 Z / 带偏移的按它自己的偏移解析，不带的按 UTC 解析，再转本地时区输出 HH:mm。
 */
internal fun formatStatusClock(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return null
    val instant = runCatching {
        java.time.OffsetDateTime.parse(text.replace(' ', 'T')).toInstant()
    }.getOrNull() ?: runCatching {
        java.time.Instant.parse(text)
    }.getOrNull() ?: runCatching {
        java.time.LocalDateTime.parse(text.replace(' ', 'T'))
            .toInstant(java.time.ZoneOffset.UTC)
    }.getOrNull() ?: return null
    return STATUS_CLOCK_FORMAT.withZone(java.time.ZoneId.systemDefault()).format(instant)
}

/**
 * 按状态拆分监控点（2026-11-14 用户反馈「有一些点进去看只是橙色，不是不在线的红色，
 * 但小部件却显示它不在线」）：橙色是 status=2「检测中」，既不是在线也不是故障，
 * 原来只数 1 当在线，检测中的点就被读成"不在线"。
 *
 * 输出形如「，在线 9 · 检测中 2 · 故障 1 · 维护 1」，为 0 的项不出现；全 0 时返回空串。
 */
internal fun statusBreakdownText(
    online: Int,
    pending: Int,
    down: Int,
    maintenance: Int,
): String = buildList {
    if (online > 0) add("在线 $online")
    if (pending > 0) add("检测中 $pending")
    if (down > 0) add("故障 $down")
    if (maintenance > 0) add("维护 $maintenance")
}.joinToString(" · ").let { if (it.isEmpty()) "" else "，$it" }

@Composable
fun TownStatusScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf(TownStatusRepository.cached) }
    var loading by remember { mutableStateOf(TownStatusRepository.cached == null) }
    var selectedTab by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        loading = true
        result = TownStatusRepository.refresh()
        loading = false
    }

    // 本页采样背板：与厦门页同款（顶栏 tab 与内容共用同一块）
    val pageBaseColorTs = MiuixTheme.colorScheme.surface
    val pageBackdropTs = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop(backgroundColor = pageBaseColorTs)
    MgListPage(
        title = "小镇今天炸了吗",
        onBack = onBack,
        backdropOverride = pageBackdropTs,
        actions = {
            MgGlassTopBarAction(
                // 2026-11-14 用户口径：换成 miuix 的刷新图标（原来是 Material 的 Refresh）
                icon = MgaideIcons.Refresh,
                contentDescription = "刷新",
            ) {
                scope.launch {
                    loading = true
                    result = TownStatusRepository.refresh()
                    loading = false
                }
            }
        },
        // 2026-11-27 用户口径「移进顶栏，常驻不吸顶」：
        // 列表内的吸顶 tab 拿不到真实背板 → 实色，做不出磨砂。
        // 移进顶栏槽位后与内容 Box 是兄弟节点，能采到真实内容（与厦门页同结构）。
        topBarBottomContent = {
            // 2026-11-28 用户口径「组件不是直接共用的吗，怎么还东一块西一块变化的」：
            // 结构必须与毛怪雷达页（正确的那页）完全一致 ——
            // **padding 套在外层 Box，tab 自身只 fillMaxWidth()**。
            // 之前把 padding 直接写在 tab 的 modifier 上，会被 GlassSegmentedTabRow
            // 内部的约束链吃掉一部分，实测偏窄（群聊推荐 / 小镇助手都是这个原因）。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // 2026-11-28 用户口径「就差小镇助手页了，这个还是没变化」：
                    // 之前用的是 GlassTabTopBarHorizontalPadding（12dp），
                    // 而毛怪雷达 / 群聊推荐 / 美化分类统一是 16dp —— 差 4dp 所以看着没变。
                    // 这里改成与其它三页完全相同的 16dp。
                    .padding(horizontal = com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding),
            ) {
                com.sennagiapp.mgaide.ui.components.MgGlassTabRow(
                    tabs = listOf("节点情况", "历史事件"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    segmented = true,
                    // 顶栏槽位：可安全继承页面背板（与内容 Box 是兄弟）
                    usePageBackdrop = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        statusPageContent(result = result, loading = loading, selectedTab = selectedTab)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.statusPageContent(
    result: TownStatusResult?,
    loading: Boolean,
    selectedTab: Int,
) {
    val page = result?.page
    val heartbeats = result?.heartbeats ?: emptyMap()

    item(key = "overall") {
        TownStatusOverallCard(
            result = result,
            loading = loading,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }

    if (selectedTab == 0) {
        page?.groups?.forEach { group ->
            item(key = "group_${group.name}") {
                SmallTitle(
                    text = group.name,
                    modifier = Modifier
                        .padding(start = 20.dp)
                        .offset(x = (-16).dp)
                )
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        group.monitors.forEach { monitor ->
                            MonitorRow(monitor = monitor, heartbeats = heartbeats[monitor.id] ?: emptyList())
                        }
                    }
                }
            }
        }
    } else {
        historyEventsContent(result)
    }

    item(key = "footer") {
        val context = LocalContext.current
        val linkColor = MaterialTheme.colorScheme.primary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "数据来自 ",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "status.mgtown.cn",
                fontSize = 12.sp,
                color = linkColor,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable {
                    openUrlInBrowser(context, "$STATUS_BASE/status/$STATUS_SLUG")
                }
            )
            Text(
                text = " · 每 5 分钟自动检测一次",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 顶部整体状态卡。状态页与小镇助手首页共用；
 * 传入 [onClick] 时整卡可点（首页用来进入完整状态页）。
 */
@Composable
fun TownStatusOverallCard(
    result: TownStatusResult?,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val page = result?.page
    val heartbeats = result?.heartbeats ?: emptyMap()
    val monitors = page?.groups?.flatMap { it.monitors } ?: emptyList()
    val lastStatuses = monitors.mapNotNull { m -> heartbeats[m.id]?.lastOrNull()?.status }
    val downCount = lastStatuses.count { it == 0 }
    val onlineCount = lastStatuses.count { it == 1 }
    val maintenanceCount = lastStatuses.count { it == 3 }
    // status=2 是「检测中」（详情页那颗橙点），既不是在线也不是故障
    val pendingCount = lastStatuses.count { it == 2 }
    val lastTime = heartbeats.values.mapNotNull { it.lastOrNull()?.time }.maxOrNull()
    val overall = when {
        loading && result == null -> TownOverallStatus.LOADING
        result?.success != true -> TownOverallStatus.FAILED
        monitors.isEmpty() -> TownOverallStatus.UNKNOWN
        else -> TownOverallStatus.OFFICIAL
    }
    // Uptime Kuma 官方横幅判定 + 「检测中」单列一档：
    // 有橙色但没红色时不该说"部分服务出现故障"，也不该报成全部正常
    val officialText = when {
        downCount > 0 && onlineCount + maintenanceCount + pendingCount == 0 -> "全部服务出现故障"
        downCount > 0 -> "部分服务出现故障"
        maintenanceCount > 0 && onlineCount + pendingCount == 0 -> "正在维护"
        pendingCount > 0 -> "部分监控点检测中"
        else -> "所有服务运行正常"
    }
    val subtitle = when {
        result == null -> "正在获取状态页数据…"
        result.success != true -> "网络异常，点击重试"
        else -> {
            val base = "共 ${monitors.size} 个监控点" +
                statusBreakdownText(onlineCount, pendingCount, downCount, maintenanceCount)
            val clock = formatStatusClock(lastTime)
            if (clock != null) "$base · 更新于 $clock" else base
        }
    }
    OverallHeader(
        overall = overall,
        officialText = officialText,
        lastStatuses = lastStatuses,
        subtitle = subtitle,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun OverallHeader(
    overall: TownOverallStatus,
    officialText: String,
    lastStatuses: List<Int>,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    // 配色跟随官方横幅语义：正常绿 / 部分故障琥珀 / 全部故障红 / 维护蓝
    val hasDown = lastStatuses.any { it == 0 }
    val allDown = lastStatuses.isNotEmpty() && lastStatuses.none { it == 1 || it == 3 }
    val inMaintenance = lastStatuses.isNotEmpty() && lastStatuses.all { it == 3 }
    val (color, icon, text) = when (overall) {
        TownOverallStatus.OFFICIAL -> when {
            inMaintenance -> Triple(StatusBlue, Icons.Rounded.Build, officialText)
            allDown -> Triple(StatusRed, Icons.Rounded.Cancel, officialText)
            hasDown -> Triple(StatusAmber, Icons.Rounded.Warning, officialText)
            else -> Triple(StatusGreen, Icons.Rounded.CheckCircle, officialText)
        }
        TownOverallStatus.FAILED -> Triple(StatusRed, Icons.Rounded.Cancel, "查询失败")
        TownOverallStatus.UNKNOWN -> Triple(StatusGray, Icons.Rounded.Warning, "暂无数据")
        TownOverallStatus.LOADING -> Triple(StatusGray, MgaideIcons.Refresh, "正在查询…")
    }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (overall == TownOverallStatus.LOADING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = color
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonitorRow(monitor: StatusMonitor, heartbeats: List<StatusHeartbeat>) {
    val last = heartbeats.lastOrNull()
    val ups = heartbeats.count { it.status == 1 }
    val total = heartbeats.size
    val uptimePct = if (total > 0) ups * 100f / total else null
    val avgPing = heartbeats
        .filter { it.status == 1 && it.ping > 0 }
        .map { it.ping }
        .takeIf { it.isNotEmpty() }
        ?.average()

    val statusLabel = when (last?.status) {
        1 -> "运行正常"
        0 -> "当前故障"
        3 -> "维护中"
        2 -> "检测中"
        else -> "暂无数据"
    }
    val parts = mutableListOf(statusLabel)
    avgPing?.let { parts.add("平均延迟 ${it.roundToInt()} ms") }
    uptimePct?.let {
        val pctText = if (it >= 99.95f) "100%" else String.format(Locale.US, "%.1f%%", it)
        parts.add("正常率 $pctText")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(heartbeatColor(last?.status ?: -1))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = monitor.name,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            // 心跳时间同样要转本地时区（原来直接截 UTC 的 HH:mm）
            formatStatusClock(last?.time)?.let { clock ->
                Text(
                    text = clock,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        HeartbeatStrip(heartbeats = heartbeats, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = parts.joinToString(" · "),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HeartbeatStrip(heartbeats: List<StatusHeartbeat>, modifier: Modifier = Modifier) {
    val bars = heartbeats.takeLast(40)
    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (bars.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(StatusGray.copy(alpha = 0.2f))
            )
        } else {
            bars.forEach { hb ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(heartbeatColor(hb.status))
                )
            }
        }
    }
}

// ---------------- 历史事件 Tab ----------------

private fun androidx.compose.foundation.lazy.LazyListScope.historyEventsContent(
    result: TownStatusResult?
) {
    val incidents = result?.incidents ?: emptyList()
    val maintenances = result?.maintenances ?: emptyList()

    if (incidents.isEmpty() && maintenances.isEmpty()) {
        item(key = "events_empty") {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "暂无重要事件",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                )
            }
        }
        return
    }

    // 公告事件（incident）：原站管理员手动发布，如实展示原文
    incidents.forEach { incident ->
        item(key = "incident_${incident.id}") {
            IncidentCard(
                incident = incident,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }
    }

    // 维护公告（maintenance）：原站动态数据，有则渲染、无则不出现
    maintenances.forEach { maintenance ->
        item(key = "maintenance_${maintenance.id}") {
            MaintenanceCard(
                maintenance = maintenance,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun IncidentCard(incident: StatusIncident, modifier: Modifier = Modifier) {
    val accent = when (incident.style) {
        "danger" -> StatusRed
        "warning" -> StatusAmber
        "info" -> StatusBlue
        else -> StatusGray
    }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = incident.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (incident.active) {
                    Text(
                        text = "进行中",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent
                    )
                }
            }
            if (incident.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = incident.content,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (incident.lastUpdatedDate.isNotBlank() && incident.lastUpdatedDate != incident.createdDate) {
                    "发布于 ${incident.createdDate} · 更新于 ${incident.lastUpdatedDate}"
                } else {
                    "发布于 ${incident.createdDate}"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MaintenanceCard(maintenance: StatusMaintenance, modifier: Modifier = Modifier) {
    val accent = when (maintenance.status) {
        "under-maintenance" -> StatusBlue
        "scheduled" -> StatusAmber
        "ended" -> StatusGreen
        else -> StatusGray
    }
    val statusLabel = when (maintenance.status) {
        "under-maintenance" -> "维护中"
        "scheduled" -> "已排期"
        "ended" -> "已结束"
        "inactive" -> "未启用"
        else -> ""
    }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = maintenance.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (statusLabel.isNotEmpty()) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent
                    )
                }
            }
            if (maintenance.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = maintenance.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
            if (maintenance.dateRange.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = maintenance.dateRange,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
