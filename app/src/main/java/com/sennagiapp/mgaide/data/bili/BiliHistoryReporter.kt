package com.sennagiapp.mgaide.data.bili

import android.content.Context
import android.os.SystemClock
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 播放进度 → 哔哩哔哩观看记录。
 *
 * 产品口径（2026-11-09 用户确认）：登录即生效，**没有开关**；曲目带 BV 号时，
 * MGAide 这边播到哪里，哔哩哔哩那边历史记录就同步到哪里，一次播放两边都留下痕迹。
 *
 * 上报目标只看曲目字段（[BiliIds]），**不看分区**：常规 / 活动 / 切片里只要填了
 * `bvId`、`bvLink` 或 `link`（BV 号、av 号、b23.tv 短链都认），就照常上报；
 * 同一条目若同时带网易云链接，则由 NetEaseReporter 另行上报，两路互不影响。
 *
 * 规则：
 *  - 只上报，不拉取、不碰播放量接口；
 *  - 同一视频 15s 节流 + 进度至少前进 10s 才发（避免暂停/拖动时刷一堆重复请求）；
 *  - 起播 5s 内不发（否则「点开又切走」会在 B 站留下脏记录）；
 *  - 会话失效（-101 未登录 / -111 csrf 校验失败）立刻清登录态，界面自然回到扫码页。
 *
 * 调用点只有一个：MusicViewModel 的 250ms 进度轮询。整个上报链路在 IO 线程，
 * 进度轮询撞上来时直接丢弃（in-flight 期间的新采样没有信息量）。
 */
class BiliHistoryReporter(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val refCache = ConcurrentHashMap<String, BiliClient.VideoRef>()
    private val lastSentAt = ConcurrentHashMap<String, Long>()
    private val lastSentProgress = ConcurrentHashMap<String, Long>()
    private val inFlight = AtomicBoolean(false)

    fun onPlaybackProgress(
        song: MusicItem?,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
    ) {
        if (!isPlaying || song == null) return
        val source = BiliIds.from(song) ?: return
        val progressSec = positionMs / 1000L
        if (progressSec < MIN_PROGRESS_SEC) return

        val now = SystemClock.elapsedRealtime()
        val lastAt = lastSentAt[source] ?: 0L
        if (now - lastAt < MIN_INTERVAL_MS) return
        // 首次上报不做增量判定；之后进度变化（含往回拖）超过 10s 才发，
        // 否则暂停/拖动条会刷出一串内容相同的请求
        val lastProgress = lastSentProgress[source]
        if (lastProgress != null && kotlin.math.abs(progressSec - lastProgress) < MIN_PROGRESS_DELTA_SEC) return
        if (!inFlight.compareAndSet(false, true)) return

        // 先占位再发：失败也不要在下一个 tick 立刻重试，避免断网时打成一串请求
        lastSentAt[source] = now
        lastSentProgress[source] = progressSec

        scope.launch {
            try {
                val session = BiliAuth.session(appContext) ?: return@launch
                val ref = refCache[source]
                    ?: BiliClient.resolveVideo(source)?.also { refCache[source] = it }
                    ?: run {
                        BiliSyncStatus.markFailure(appContext, "视频信息解析失败")
                        return@launch
                    }
                val capSec = when {
                    ref.durationSec > 0 -> ref.durationSec.toLong()
                    durationMs > 0L -> durationMs / 1000L
                    else -> 0L
                }
                val target = if (capSec > 0L) progressSec.coerceAtMost(capSec) else progressSec
                val code = BiliClient.reportHistory(
                    sessData = session.sessData,
                    csrf = session.csrf,
                    bvid = ref.bvid,
                    ref = ref,
                    progressSec = target,
                )
                when (code) {
                    0 -> BiliSyncStatus.markSuccess(appContext, ref.bvid, target)
                    // 凭据被服务端作废（改密 / 退出全部设备 / cookie 过期）
                    -101, -111 -> {
                        BiliLoginExpiredNotifier.notifyExpired()
                        BiliAuth.clear(appContext)
                        BiliSyncStatus.markFailure(appContext, "登录已失效")
                    }
                    else -> BiliSyncStatus.markFailure(appContext, "上报失败($code)")
                }
            } finally {
                inFlight.set(false)
            }
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 15_000L
        const val MIN_PROGRESS_DELTA_SEC = 10L
        const val MIN_PROGRESS_SEC = 5L
    }
}

/**
 * 曲目 → 视频来源（上报通用模板的哔哩哔哩一半，与分区无关）。
 *
 * 依次看 `bvId` → `bvLink` → `link`，每个字段里认三种写法：
 *  - `BV…` 号（大小写前缀都认，主体 10 位大小写敏感）；
 *  - `av…` 号（`/video/av123` 或裸 `av123`）；
 *  - `b23.tv` / `bili2233.cn` 等分享短链（上报时联网跟跳转取出 BV）。
 * 都没有则返回 null —— 该曲目只走网易云或不上报。
 */
object BiliIds {

    // BV 号主体 10 位大小写敏感（base58 变体），只对 "BV" 前缀放宽大小写
    private val bvPattern = Regex("[Bb][Vv]([0-9A-Za-z]{10})")

    // av 号：链接里的 /video/av123 或整串就是 av123
    private val avPattern = Regex("(?i)(?:^|[/=])av(\\d{1,12})")

    private val shortHosts = setOf("b23.tv", "bili2233.cn", "bili22.cn", "bili33.cn")

    fun from(item: MusicItem): String? = source(item.bvId)
        ?: source(item.bvLink)
        ?: source(item.link)

    private fun source(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        bvOf(text)?.let { return it }
        avOf(text)?.let { return "av$it" }
        if (text.startsWith("http", ignoreCase = true)) {
            val host = text.substringAfter("://", "").substringBefore('/').substringBefore('?').lowercase()
            if (host in shortHosts) return text
        }
        return null
    }

    fun bvOf(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val group = bvPattern.find(text)?.groupValues?.getOrNull(1) ?: return null
        return "BV$group"
    }

    fun avOf(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        return avPattern.find(text)?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
    }
}

/** 上报状态（供设置页展示「上次同步」，与登录态分文件存，避免互相触发监听）。 */
object BiliSyncStatus {

    private const val PREFS = "bili_sync"
    private const val KEY_LAST_AT = "last_sync_at"
    private const val KEY_LAST_BVID = "last_sync_bvid"
    private const val KEY_LAST_PROGRESS = "last_sync_progress"
    private const val KEY_ERROR = "last_error"

    data class Snapshot(
        val lastSyncAt: Long,
        val lastBvid: String,
        val lastProgressSec: Long,
        val error: String?,
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(context: Context): Snapshot {
        val p = prefs(context)
        return Snapshot(
            lastSyncAt = p.getLong(KEY_LAST_AT, 0L),
            lastBvid = p.getString(KEY_LAST_BVID, "").orEmpty(),
            lastProgressSec = p.getLong(KEY_LAST_PROGRESS, 0L),
            error = p.getString(KEY_ERROR, null),
        )
    }

    fun markSuccess(context: Context, bvid: String, progressSec: Long) {
        prefs(context).edit()
            .putLong(KEY_LAST_AT, System.currentTimeMillis())
            .putString(KEY_LAST_BVID, bvid)
            .putLong(KEY_LAST_PROGRESS, progressSec)
            .remove(KEY_ERROR)
            .apply()
    }

    fun markFailure(context: Context, message: String) {
        prefs(context).edit().putString(KEY_ERROR, message).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun formatTime(ms: Long): String =
        if (ms <= 0L) "--" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

    fun formatDuration(sec: Long): String {
        if (sec <= 0L) return "--"
        val m = sec / 60
        val s = sec % 60
        return "%d:%02d".format(m, s)
    }
}
