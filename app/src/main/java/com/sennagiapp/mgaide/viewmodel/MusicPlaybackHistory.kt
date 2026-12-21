package com.sennagiapp.mgaide.viewmodel

import android.app.Application
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.library.isAccompanimentItem
import com.sennagiapp.mgaide.data.library.isMusicItemBlocked
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.PlaybackRecord
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 一条不可变的收听事件（append-only）。 */
internal data class PlayEvent(
    /** 开始时刻 ms。 */
    val ts: Long,
    val songKey: String,
    val title: String? = null,
    val artist: String? = null,
    val cover: String? = null,
    /** 真实收听时长 ms。 */
    val ms: Long = 0L,
    /** 结束原因：`playing`（进行中）/ `skipped` / `ended` / `paused`。 */
    val end: String = "playing",
)

/**
 * 听歌记录（本地播放器版）。
 *
 * 原版是 Room 事件表 + 云同步导入 + FM 历史 + 屏蔽过滤；掏空后保留「事件表 + 投影 + 屏蔽过滤」：
 * - 一次收听会话 = 一条事件。开始时 `end=playing`，每秒 [tick] 累加时长，
 *   切歌/暂停时收尾。
 * - ≥3s 的会话保留（时长计入当天，<10s 不计次数），<3s 的整条撤掉 —— 与原版口径一致。
 * - 1.5s 内同曲重复起播沿用上一条事件（去重）；6h 内续播接管上一条（时长累加、次数不虚增）。
 * - 持久化：单文件 JSON（`play_events.json`），每 60s 或收尾时落盘。
 * - 对外 [playbackHistory] 按当前屏蔽歌手 / 屏蔽伴奏设置实时过滤（与原版一致）。
 *
 * 对外保留控制器/页面会调用的 API 面。
 */
internal class MusicPlaybackHistory(
    private val app: Application,
    private val scope: CoroutineScope,
    blockedArtistsFlow: StateFlow<Set<String>>,
    blockAccompanimentFlow: StateFlow<Boolean>,
) {
    private val file: File get() = File(app.filesDir, "play_events.json")
    private val fileMutex = Mutex()

    private val _events = MutableStateFlow<List<PlayEvent>>(emptyList())
    val events: StateFlow<List<PlayEvent>> = _events.asStateFlow()

    // Listening History (Date -> Duration in ms)
    private val _listeningHistory = MutableStateFlow<Map<String, Long>>(emptyMap())
    val listeningHistory: StateFlow<Map<String, Long>> = _listeningHistory.asStateFlow()

    /** 每日播放次数（`yyyy-MM-dd` → 次数），只数 ≥10s 的会话。 */
    private val _dailyPlayCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val dailyPlayCounts: StateFlow<Map<String, Int>> = _dailyPlayCounts.asStateFlow()

    /**
     * 播放明细（时间倒序，最多 [MAX_UI_RECORDS] 条）。
     * 被屏蔽歌手 / 屏蔽伴奏命中的记录不进此列表（与原版一致）；`listeningHistory` / `dailyPlayCounts`
     * 是按天聚合的投影，不随屏蔽变化。
     */
    private val _playbackHistory = MutableStateFlow<List<PlaybackRecord>>(emptyList())
    val playbackHistory: StateFlow<List<PlaybackRecord>> =
        combine(_playbackHistory, blockedArtistsFlow, blockAccompanimentFlow) { records, blocked, blockAcc ->
            records.filter { !isMusicItemBlocked(it.item, blocked) && !(blockAcc && isAccompanimentItem(it.item)) }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _playbackHistoryLoaded = MutableStateFlow(false)
    val playbackHistoryLoaded: StateFlow<Boolean> = _playbackHistoryLoaded.asStateFlow()

    // ── 当前会话 ───────────────────────────────────────────────────────
    private var openSessionTs: Long = -1L
    private var openSessionKey: String? = null
    /** 会话代次：endSession 据此放弃过期的收尾请求。 */
    private var sessionGeneration = 0L

    private var playbackTimerJob: Job? = null
    private var loadJob: Job? = null
    @Volatile
    private var loadedOnce = false

    @Volatile
    private var lastPersistAt = 0L

    init {
        loadJob = scope.launch(Dispatchers.IO) { load() }
    }

    // ── 装载 / 落盘 ─────────────────────────────────────────────────────

    private suspend fun load() {
        val f = file
        if (f.isFile) {
            runCatching {
                val type = object : TypeToken<List<PlayEvent>>() {}.type
                val list: List<PlayEvent> =
                    AppJson.gson.fromJson<List<PlayEvent>>(f.readText(), type).orEmpty()
                // 上次进程被杀时仍在 playing 的事件：按已累计时长收尾
                _events.value = list.map { if (it.end == "playing") it.copy(end = "paused") else it }
            }
        }
        refreshProjections()
        loadedOnce = true
        _playbackHistoryLoaded.value = true
    }

    private suspend fun persistLocked() {
        val f = file
        val tmp = File(f.parentFile, "${f.name}.tmp")
        runCatching {
            tmp.writeText(AppJson.gson.toJson(_events.value))
            if (!tmp.renameTo(f)) {
                f.writeText(AppJson.gson.toJson(_events.value))
                tmp.delete()
            }
            lastPersistAt = System.currentTimeMillis()
        }
    }

    /** 周期落盘（每 [PERSIST_INTERVAL_MS] 最多一次）。 */
    private fun persistPeriodic() {
        if (System.currentTimeMillis() - lastPersistAt < PERSIST_INTERVAL_MS) return
        scope.launch(Dispatchers.IO) { fileMutex.withLock { persistLocked() } }
    }

    fun flushNow() {
        scope.launch(Dispatchers.IO) { fileMutex.withLock { persistLocked() } }
    }

    // ── 投影 ───────────────────────────────────────────────────────────

    private fun refreshProjections() {
        val events = _events.value
        val durations = HashMap<String, Long>()
        val counts = HashMap<String, Int>()
        val records = ArrayList<PlaybackRecord>(events.size)
        for (e in events) {
            if (e.ms < KEEP_SESSION_MIN_MS) continue
            val day = Instant.ofEpochMilli(e.ts).atZone(ZoneId.systemDefault()).toLocalDate().toString()
            durations[day] = (durations[day] ?: 0L) + e.ms
            if (e.ms >= COUNT_MIN_MS) counts[day] = (counts[day] ?: 0) + 1
            records += PlaybackRecord(
                item = MusicItem(
                    title = e.title,
                    artist = e.artist,
                    url = e.songKey.removePrefix("url:"),
                    cover = e.cover,
                ),
                timestamp = e.ts,
                msListened = e.ms,
                songKey = e.songKey,
            )
        }
        _listeningHistory.value = durations
        _dailyPlayCounts.value = counts
        _playbackHistory.value = records.sortedByDescending { it.timestamp }.take(MAX_UI_RECORDS)
    }

    // ── 会话 ───────────────────────────────────────────────────────────

    /**
     * 开始一次会话。
     *
     * @param allowAdopt true 时若该曲最近一次事件在 [ADOPT_WINDOW_MS] 内，接管它续播
     *（时长累加、次数不虚增）；false 时总是新开（但 1.5s 内同曲重复起播沿用上一条）。
     */
    private suspend fun beginSession(
        ts: Long,
        songKey: String,
        title: String?,
        artist: String?,
        cover: String?,
        allowAdopt: Boolean,
    ) {
        awaitLoaded()
        fileMutex.withLock {
            endSessionLocked("paused")
            val events = _events.value
            var target: PlayEvent? = null
            val last = events.firstOrNull()
            if (last != null && last.songKey == songKey) {
                if (allowAdopt && ts - last.ts < ADOPT_WINDOW_MS) {
                    target = last
                } else if (ts - last.ts < DEDUPE_WINDOW_MS) {
                    target = last
                }
            }
            if (target != null) {
                val reopened = target.copy(end = "playing")
                _events.value = listOf(reopened) + events.filter { it !== target }
                openSessionTs = reopened.ts
            } else {
                _events.value = listOf(PlayEvent(ts = ts, songKey = songKey, title = title, artist = artist, cover = cover)) + events
                openSessionTs = ts
            }
            openSessionKey = songKey
            currentListenRecordKey = songKey
            sessionGeneration++
        }
        refreshProjections()
    }

    /** 收尾当前会话。<3s 的整条撤掉。 */
    private fun endSessionLocked(reason: String) {
        val key = openSessionKey ?: return
        val ts = openSessionTs
        val events = _events.value
        val idx = events.indexOfFirst { it.ts == ts && it.songKey == key && it.end == "playing" }
        if (idx >= 0) {
            val e = events[idx]
            if (e.ms < KEEP_SESSION_MIN_MS) {
                val out = ArrayList<PlayEvent>(events.size - 1)
                for (i in events.indices) if (i != idx) out += events[i]
                _events.value = out
            } else {
                _events.value = events.toMutableList().also { it[idx] = e.copy(end = reason) }
            }
        }
        openSessionKey = null
        openSessionTs = -1L
        currentListenRecordKey = null
        sessionGeneration++
    }

    /** 每秒心跳：给进行中的会话累加真实时长（上限 5s 防挂起后一次性补大头）。 */
    fun tick(deltaMs: Long) {
        val key = openSessionKey ?: return
        val ts = openSessionTs
        val events = _events.value
        val idx = events.indexOfFirst { it.ts == ts && it.songKey == key && it.end == "playing" }
        if (idx < 0) return
        val e = events[idx]
        _events.value = events.toMutableList().also { it[idx] = e.copy(ms = e.ms + deltaMs) }
    }

    private suspend fun awaitLoaded() {
        loadJob?.join()
    }

    // ── 对外 API（与控制器/页面对接）───────────────────────────────────

    fun startPlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = scope.launch(Dispatchers.Default) {
            awaitLoaded()
            var lastTickAt = System.currentTimeMillis()
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val delta = (now - lastTickAt).coerceIn(0L, 5_000L)
                lastTickAt = now
                tick(delta)
                refreshProjections()
                persistPeriodic()
            }
        }
    }

    fun pausePlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
        scope.launch(Dispatchers.Default) {
            awaitLoaded()
            fileMutex.withLock {
                endSessionLocked("paused")
                persistLocked()
            }
            refreshProjections()
        }
    }

    fun stopPlaybackTimer() = pausePlaybackTimer()

    /** 结算当前歌的会话（切歌/自然播完前调用）。 */
    fun finalizeShortListenSession() {
        val generation = sessionGeneration
        scope.launch(Dispatchers.Default) {
            awaitLoaded()
            fileMutex.withLock {
                // 代次未推进 = 期间没人开新会话，才收尾；否则交给新会话那一侧
                if (openSessionKey != null && sessionGeneration == generation) {
                    endSessionLocked("skipped")
                }
            }
            refreshProjections()
        }
    }

    /** 登记一首歌开始播放。 */
    fun addPlaybackHistory(item: MusicItem) {
        scope.launch(Dispatchers.Default) {
            beginSession(
                ts = System.currentTimeMillis(),
                songKey = item.stableKey(),
                title = item.title,
                artist = item.artist,
                cover = item.cover,
                allowAdopt = false,
            )
        }
    }

    /** 当前正在计时的听歌会话对应的歌曲 key（无会话时为 null）。控制器用它判断是否需要补记会话。 */
    @Volatile var currentListenRecordKey: String? = null
        private set

    /** 恢复播放后的首次起播：优先接管该曲最近一次收听事件。 */
    fun adoptOrRestorePlaybackHistory(item: MusicItem) {
        scope.launch(Dispatchers.Default) {
            beginSession(
                ts = System.currentTimeMillis(),
                songKey = item.stableKey(),
                title = item.title,
                artist = item.artist,
                cover = item.cover,
                allowAdopt = true,
            )
        }
    }

    fun playbackHistoryKey(item: MusicItem): String = item.stableKey()

    fun ensurePlaybackHistoryLoaded() {
        if (loadedOnce) return
        if (loadJob?.isActive == true) return
        loadJob = scope.launch(Dispatchers.IO) { load() }
    }

    fun ensureListeningHistoryLoaded(force: Boolean = false) {
        if (!force && loadedOnce) return
        ensurePlaybackHistoryLoaded()
    }

    suspend fun awaitPlaybackHistoryLoaded() = awaitLoaded()

    fun fullPlaybackRecords(): List<PlaybackRecord> = _playbackHistory.value

    /** 清空全部听歌记录（含事件表与投影）。 */
    fun clearListeningAndPlaybackHistory() {
        scope.launch(Dispatchers.IO) {
            awaitLoaded()
            fileMutex.withLock {
                _events.value = emptyList()
                openSessionKey = null
                openSessionTs = -1L
                persistLocked()
            }
            refreshProjections()
        }
    }

    fun deletePlaybackRecord(timestamp: Long) {
        scope.launch(Dispatchers.IO) {
            awaitLoaded()
            fileMutex.withLock {
                _events.value = _events.value.filterNot { it.ts == timestamp }
                persistLocked()
            }
            refreshProjections()
        }
    }

    fun deletePlaybackRecordsByStableKey(stableKey: String) {
        scope.launch(Dispatchers.IO) {
            awaitLoaded()
            fileMutex.withLock {
                _events.value = _events.value.filterNot { it.songKey == stableKey }
                persistLocked()
            }
            refreshProjections()
        }
    }

    /** 曲库重扫后刷新投影（本地版条目已完整，这里只做同步刷新）。 */
    fun syncMetadataWithLibrary(@Suppress("UNUSED_PARAMETER") libraryItems: List<MusicItem>) {
        refreshProjections()
    }

    companion object {
        /** <3s 的会话整条撤掉。 */
        const val KEEP_SESSION_MIN_MS = 3_000L
        /** ≥10s 的会话才计一次播放。 */
        const val COUNT_MIN_MS = 10_000L
        /** 1.5s 内同曲重复起播沿用上一条事件。 */
        private const val DEDUPE_WINDOW_MS = 1_500L
        /** 续播接管窗口：该曲最近一次收听在 6h 内算同一次。 */
        private const val ADOPT_WINDOW_MS = 6 * 60 * 60 * 1000L
        /** UI 明细上限，避免几千条记录一次性进 Compose。 */
        private const val MAX_UI_RECORDS = 5000
        /** 周期落盘间隔。 */
        private const val PERSIST_INTERVAL_MS = 60_000L
    }
}
