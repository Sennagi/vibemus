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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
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

    private val settingsPrefs = app.getSharedPreferences(
        com.sennagiapp.mgaide.data.local.PrefsFiles.Settings,
        android.content.Context.MODE_PRIVATE,
    )

    /** 「听歌统计」开关（设置 → 音频，默认开）。关闭后不记会话、不累时长、不起计时器。 */
    private fun isListeningStatsEnabled(): Boolean =
        settingsPrefs.getBoolean("listening_stats_enabled", true)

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

    // init 块在所有 StateFlow 声明之后（见文件末尾），保证 load() → refreshProjections() 时统计状态已就绪。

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

    /**
     * @param live true = 计时心跳路径（每秒）：只刷新聚合投影与当前页统计，不重算相邻日期；
     *             false = 加载/删除/清空/切日期等「事实变了」的路径，完整重算可用日期与相邻日期统计。
     */
    private fun refreshProjections(live: Boolean = false) {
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
        if (live) {
            updateHistoryStats()
        } else {
            recomputeHistoryAvailableDates()
            updateStatistics()
            updateHistoryStats()
        }
    }

    // ── 听歌记录页视图状态（日 / 周 / 月 / 年 + 选中日期 + 可用日期 + 统计缓存）────
    // 与 MGAide MusicPlaybackHistory 同名状态机一一对应；统计模型在 PlaybackHistoryStatistics.kt。

    private val _historyViewMode = MutableStateFlow(MvHistoryViewMode.DAY)
    val historyViewMode: StateFlow<MvHistoryViewMode> = _historyViewMode.asStateFlow()

    private val _historySelectedDate = MutableStateFlow(LocalDate.now())
    val historySelectedDate: StateFlow<LocalDate> = _historySelectedDate.asStateFlow()

    private val _historyAvailableDates = MutableStateFlow<List<LocalDate>>(emptyList())
    val historyAvailableDates: StateFlow<List<LocalDate>> = _historyAvailableDates.asStateFlow()

    private var historyDayAnchorDate: LocalDate? = null

    fun setHistoryViewMode(mode: MvHistoryViewMode) {
        // 切换日/周/月/年一律默认看最新那天（今天），不沿用上次选中的日期做锚点
        _historyViewMode.value = mode
        val today = LocalDate.now()
        _historySelectedDate.value = normalizeHistoryDate(mode, today)
        historyDayAnchorDate = _historySelectedDate.value
        recomputeHistoryAvailableDates(clampSelectedDate = false)
        updateHistoryStats()
    }

    /** 快速回到今天（进入听歌记录页、顶栏「今天」胶囊时调用）。 */
    fun resetHistoryToToday() {
        val today = normalizeHistoryDate(_historyViewMode.value, LocalDate.now())
        historyDayAnchorDate = today
        _historySelectedDate.value = today
        updateHistoryStats()
    }

    fun setHistorySelectedDate(date: LocalDate) {
        historyDayAnchorDate = date
        _historySelectedDate.value = normalizeHistoryDate(_historyViewMode.value, date)
        clampSelectedDateToAvailable()
        updateHistoryStats()
    }

    fun nextHistoryDate() {
        val available = _historyAvailableDates.value
        val current = _historySelectedDate.value
        _historySelectedDate.value = if (available.isNotEmpty()) {
            val index = available.indexOf(current).takeIf { it >= 0 } ?: run {
                val fallbackIndex = available.indexOfLast { !it.isAfter(current) }
                if (fallbackIndex >= 0) fallbackIndex else 0
            }
            if (index < available.lastIndex) available[index + 1] else available.last()
        } else {
            when (_historyViewMode.value) {
                MvHistoryViewMode.DAY -> current.plusDays(1)
                MvHistoryViewMode.WEEK -> current.plusWeeks(1)
                MvHistoryViewMode.MONTH -> current.plusMonths(1)
                MvHistoryViewMode.YEAR -> current.plusYears(1)
            }
        }
        historyDayAnchorDate = _historySelectedDate.value
        updateHistoryStats()
    }

    fun prevHistoryDate() {
        val available = _historyAvailableDates.value
        val current = _historySelectedDate.value
        _historySelectedDate.value = if (available.isNotEmpty()) {
            val index = available.indexOf(current).takeIf { it >= 0 } ?: run {
                val fallbackIndex = available.indexOfLast { !it.isAfter(current) }
                if (fallbackIndex >= 0) fallbackIndex else 0
            }
            if (index > 0) available[index - 1] else available.first()
        } else {
            when (_historyViewMode.value) {
                MvHistoryViewMode.DAY -> current.minusDays(1)
                MvHistoryViewMode.WEEK -> current.minusWeeks(1)
                MvHistoryViewMode.MONTH -> current.minusMonths(1)
                MvHistoryViewMode.YEAR -> current.minusYears(1)
            }
        }
        historyDayAnchorDate = _historySelectedDate.value
        updateHistoryStats()
    }

    private fun normalizeHistoryDate(mode: MvHistoryViewMode, date: LocalDate): LocalDate {
        return when (mode) {
            MvHistoryViewMode.DAY -> date
            MvHistoryViewMode.WEEK -> {
                val fieldISO = WeekFields.of(Locale.getDefault()).dayOfWeek()
                date.with(fieldISO, 1)
            }
            MvHistoryViewMode.MONTH -> date.withDayOfMonth(1)
            MvHistoryViewMode.YEAR -> date.withDayOfYear(1)
        }
    }

    private fun clampSelectedDateToAvailable() {
        val available = _historyAvailableDates.value
        if (available.isEmpty()) return
        val current = _historySelectedDate.value
        if (available.contains(current)) return
        _historySelectedDate.value = available.lastOrNull { !it.isAfter(current) } ?: available.first()
    }

    private var historyAvailableDatesJob: Job? = null

    fun recomputeHistoryAvailableDates(clampSelectedDate: Boolean = true) {
        historyAvailableDatesJob?.cancel()
        historyAvailableDatesJob = scope.launch(Dispatchers.Default) {
            val mode = _historyViewMode.value
            val todayNormalized = normalizeHistoryDate(mode, LocalDate.now())
            val zoneId = ZoneId.systemDefault()
            val fromPlayback = _playbackHistory.value.asSequence()
                .map { record -> Instant.ofEpochMilli(record.timestamp).atZone(zoneId).toLocalDate() }
                .map { date -> normalizeHistoryDate(mode, date) }
            val fromDuration = _listeningHistory.value.asSequence()
                .mapNotNull { (k, _) -> parseHistoryDateKeyOrNull(k) }
                .map { date -> normalizeHistoryDate(mode, date) }

            val available = (fromPlayback + fromDuration + sequenceOf(todayNormalized))
                .distinct()
                .sorted()
                .toList()

            _historyAvailableDates.value = available
            _historySelectedDate.value = normalizeHistoryDate(mode, _historySelectedDate.value)
            if (clampSelectedDate) {
                clampSelectedDateToAvailable()
            }
        }
    }

    private val _currentHistoryStats = MutableStateFlow(MvExtendedHistoryStats())
    val currentHistoryStats: StateFlow<MvExtendedHistoryStats> = _currentHistoryStats.asStateFlow()

    private val _historyStatsCache = MutableStateFlow<Map<LocalDate, MvExtendedHistoryStats>>(emptyMap())
    val historyStatsCache: StateFlow<Map<LocalDate, MvExtendedHistoryStats>> = _historyStatsCache.asStateFlow()

    /** 相邻日期预取的防抖 Job；连续切日期时取消上一次，避免算一堆用不上的区间。 */
    private var historyAdjacentJob: Job? = null

    fun updateHistoryStats() {
        val mode = _historyViewMode.value
        val date = normalizeHistoryDate(_historyViewMode.value, _historySelectedDate.value)
        val history = _playbackHistory.value
        val durationMap = _listeningHistory.value
        val playCounts = _dailyPlayCounts.value

        scope.launch(Dispatchers.Default) {
            val currentStats = computeHistoryStatsForDate(mode, date, history, durationMap, playCounts)
            _currentHistoryStats.value = currentStats
            _historyStatsCache.value = mapOf(date to currentStats)
        }

        val adjacentDates = buildList {
            val prev = when (mode) {
                MvHistoryViewMode.DAY -> date.minusDays(1)
                MvHistoryViewMode.WEEK -> date.minusWeeks(1)
                MvHistoryViewMode.MONTH -> date.minusMonths(1)
                MvHistoryViewMode.YEAR -> date.minusYears(1)
            }
            val next = when (mode) {
                MvHistoryViewMode.DAY -> date.plusDays(1)
                MvHistoryViewMode.WEEK -> date.plusWeeks(1)
                MvHistoryViewMode.MONTH -> date.plusMonths(1)
                MvHistoryViewMode.YEAR -> date.plusYears(1)
            }
            add(normalizeHistoryDate(mode, prev))
            add(normalizeHistoryDate(mode, next))
        }.distinct()

        historyAdjacentJob?.cancel()
        historyAdjacentJob = scope.launch(Dispatchers.Default) {
            delay(300)
            val cache = _historyStatsCache.value.toMutableMap()
            for (d in adjacentDates) {
                if (!cache.containsKey(d)) {
                    cache[d] = computeHistoryStatsForDate(mode, d, history, durationMap, playCounts)
                }
            }
            _historyStatsCache.value = cache
        }
    }

    /** 本月听歌摘要（「我的」页本月卡片用）。 */
    val thisMonthListeningSummary: StateFlow<MvMonthListeningSummary> = combine(
        _playbackHistory,
        _listeningHistory,
        _dailyPlayCounts,
    ) { history, durationMap, playCounts ->
        val zoneId = ZoneId.systemDefault()
        val start = YearMonth.now().atDay(1)
        val endExclusive = start.plusMonths(1)

        val mapByDate = durationMap.asSequence()
            .mapNotNull { (k, v) -> parseHistoryDateKeyOrNull(k)?.let { d -> d to v } }
            .filter { (d, _) -> !d.isBefore(start) && d.isBefore(endExclusive) }
            .toMap()

        val fromRecords = history.count { record ->
            val d = Instant.ofEpochMilli(record.timestamp).atZone(zoneId).toLocalDate()
            !d.isBefore(start) && d.isBefore(endExclusive)
        }
        val fromLedger = sumDailyPlayCounts(playCounts, start..start.plusMonths(1).minusDays(1))

        MvMonthListeningSummary(
            durationMs = mapByDate.values.sum(),
            playCount = resolveHistoryPlayCount(fromRecords, fromLedger),
        )
    }.stateIn(scope, SharingStarted.Eagerly, MvMonthListeningSummary())

    private val _listeningStats = MutableStateFlow(MvListeningStatistics())
    val listeningStats: StateFlow<MvListeningStatistics> = _listeningStats.asStateFlow()

    /** 全时段统计（「所有统计」页 / 总览卡用）。与 MGAide 同口径：不同歌曲按 identityKey（只看标题+歌手）。 */
    fun updateStatistics() {
        scope.launch(Dispatchers.Default) {
            val history = _playbackHistory.value
            val durationMap = _listeningHistory.value

            val totalDuration = durationMap.values.sum()
            // 明细有 MAX_UI_RECORDS 上限，累计次数取账本与明细的较大者
            val totalPlayed = resolveHistoryPlayCount(history.size, sumDailyPlayCounts(_dailyPlayCounts.value, null))
            val uniqueCount = history.map { it.item.identityKey() }.distinct().size

            val timeDist = mutableMapOf("凌晨" to 0, "上午" to 0, "下午" to 0, "晚上" to 0)
            history.forEach { record ->
                val hour = LocalDateTime.ofInstant(Instant.ofEpochMilli(record.timestamp), ZoneId.systemDefault()).hour
                when (hour) {
                    in 0..5 -> timeDist["凌晨"] = (timeDist["凌晨"] ?: 0) + 1
                    in 6..11 -> timeDist["上午"] = (timeDist["上午"] ?: 0) + 1
                    in 12..17 -> timeDist["下午"] = (timeDist["下午"] ?: 0) + 1
                    else -> timeDist["晚上"] = (timeDist["晚上"] ?: 0) + 1
                }
            }

            val playCounts = history.groupingBy { it.item.identityKey() }.eachCount()

            _listeningStats.value = MvListeningStatistics(
                totalDurationMs = totalDuration,
                totalSongsPlayed = totalPlayed,
                totalUniqueSongs = uniqueCount,
                timeDistribution = timeDist,
                songPlayCounts = playCounts,
            )
        }
    }

    init {
        loadJob = scope.launch(Dispatchers.IO) { load() }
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
        // 「听歌统计」关闭（设置 → 音频）：不开会话、不写事件。与 MGAide 的
        // isListeningStatsEnabled() 门禁同口径 —— 关闭后播放行为完全不受影响，只是不记录。
        if (!isListeningStatsEnabled()) return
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
        // 统计被关掉的那一刻起不再累加（计时器循环下一秒也会自行退出，这里是同秒兜底）。
        if (!isListeningStatsEnabled()) return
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
            // 关闭统计时不起计时器（与 MGAide 一致）；循环内每秒再查一次，
            // 用户在播放途中关掉统计后计时器自行退出，不必等下一次起播。
            if (!isListeningStatsEnabled()) return@launch
            awaitLoaded()
            var lastTickAt = System.currentTimeMillis()
            while (isActive) {
                if (!isListeningStatsEnabled()) break
                delay(1000L)
                val now = System.currentTimeMillis()
                val delta = (now - lastTickAt).coerceIn(0L, 5_000L)
                lastTickAt = now
                tick(delta)
                refreshProjections(live = true)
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
