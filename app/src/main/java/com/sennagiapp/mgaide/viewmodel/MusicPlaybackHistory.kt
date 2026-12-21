package com.sennagiapp.mgaide.viewmodel

import android.app.Application
import android.content.SharedPreferences
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.library.isAccompanimentItem
import com.sennagiapp.mgaide.data.library.isMusicItemBlocked
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
import kotlinx.coroutines.withContext

internal class MusicPlaybackHistory(
    private val app: Application,
    private val scope: CoroutineScope,
    private val settingsPrefs: SharedPreferences,
    private val mgPrefs: SharedPreferences,
    blockedArtistsFlow: StateFlow<Set<String>>,
    blockAccompanimentFlow: StateFlow<Boolean>,
    private val libraryIndex: MusicLibraryIndex,
    private val isHistoryFileOwner: () -> Boolean,
) {
    private var listeningHistoryJob: Job? = null
    private var listeningHistoryLoadedOnce = false
    private var fmHistoryJob: Job? = null
    private var fmHistoryLoadedOnce = false

    private val _fmHistoryList = MutableStateFlow<List<MusicItem>>(emptyList())
    val fmHistoryList: StateFlow<List<MusicItem>> = _fmHistoryList.asStateFlow()

    // Listening History (Date -> Duration in ms)
    private val _listeningHistory = MutableStateFlow<Map<String, Long>>(emptyMap())
    val listeningHistory: StateFlow<Map<String, Long>> = _listeningHistory.asStateFlow()

    /**
     * 每日播放次数（`yyyy-MM-dd` → 次数）。2026-10-28 事件化后这是**投影**：
     * 由事件表按天聚合（[com.sennagiapp.mgaide.data.history.PlayEventStore.dailyCounts]，
     * 只数 ≥10s 的会话），不再有手工维护的账本 —— 明细裁剪/删除/同步合并
     * 都不可能再让它与事实失同步。
     */
    private val _dailyPlayCounts = MutableStateFlow<Map<String, Int>>(emptyMap())

    // ============ 听歌事件存储（2026-10-28 重构：append-only 单一事实源）============
    // 一次收听会话 = 一条不可变事件（Room play_events 表），按天时长/次数全部由事件聚合，
    // 不再有任何"只增不减、无法自证"的账本。唯一写入口是 PlayEventStore
    //（tick/beginSession/endSession/importCandidates/delete/clear），下面所有历史
    // StateFlow 都只是它的投影（refreshHistoryProjections），云/WebDAV/局域网同步
    // 的合并结果也经 importCandidates 并集进事件表，同 id 天然幂等。
    val playEventStore: com.sennagiapp.mgaide.data.history.PlayEventStore by lazy {
        com.sennagiapp.mgaide.data.history.PlayEventStore.getInstance(app)
    }

    /**
     * 把事件存储投影成旧的三个 StateFlow（明细/时长/次数），并同步三份 JSON 导出
     * （MCP get_listening_history、旧版本对账都还读它们）。
     *
     * @param live true = 计时心跳路径：只刷新聚合投影与页面统计，不重建明细（省去每秒 5000 条映射）
     * @param persist false = 不写三份 JSON 导出（同步链路用，落盘与盖戳交给 persistListeningStatsNow）
     */
    /**
     * 完整明细（不截断）：同步 wire format 专用。
     *
     * 2026-10-28 修"手机 5278 首、平板 4964 首且排行第三变成未知"：
     * playback_history.json 就是同步链路传出去的数据源，而它原先写的是 UI 投影
     * _playbackHistory（被 take(5000) 硬截断）—— 于是另一台设备永远最多只拿得到
     * 5000 条，总次数必然对不上，排行也随之错位（真实歌曲次数被削，空标题的
     * "未知"聚合相对上升挤进前三）。
     *
     * 同步导出与落盘一律走这里（完整事件）；UI 投影保持截断，两侧同截断仍一致。
     */
    fun fullPlaybackRecords(): List<PlaybackRecord> =
        playEventStore.events.value
            .filter { it.msListened >= com.sennagiapp.mgaide.data.history.PlayEventStore.COUNT_MIN_MS }
            // 2026-10-29 / 2026-11-10 归一：时长兜底伪事件不进明细投影 —— 它不是真实播放，
            // 会出现在歌曲排行里顶掉真实歌曲（用户反馈：平板第三名是未知收听），也不该再同步给
            // 别的设备。它承载的**时长**仍由 dailyDurations 保留，总时长不会缩水。
            // 判定统一走 PlayEventStore.isBackfillEvent：tag=sync_backfill、标题="未知收听"、
            // songKey 或标题是 unknown:yyyy-MM-dd，都在这一处收口，不再各写一条过滤
            //（原来只按 tag 和精确标题判，标题被写成 unknown:2026-07-12 的那种就漏成
            //  "unknown:2026-07-12 / 未知"进了统计页）。
            .filter { !com.sennagiapp.mgaide.data.history.PlayEventStore.isBackfillEvent(it) }
            .map { e ->
                PlaybackRecord(
                    item = MusicItem(
                        title = e.title.ifBlank { null },
                        artist = e.artist.ifBlank { null },
                        cover = e.cover.ifBlank { null },
                        tag = e.tag.ifBlank { null },
                        url = e.playUrl.ifBlank { null },
                        down = e.playUrl.ifBlank { null }
                    ),
                    timestamp = e.ts,
                    // 真实时长随明细一起传（对端不再靠按天均分估算）
                    msListened = e.msListened,
                    // 采集设备随明细一起传（2026-11-11）：到对端后归属不会退化成"未知设备"
                    deviceId = e.deviceId.ifBlank { null }
                )
            }

    fun refreshHistoryProjections(live: Boolean = false, persist: Boolean = true) {
        if (!live) {
            // UI 投影保留上限但抬到 20000：统计页排行/不同歌曲都基于这份投影，
            // 上限太低会让"最近 5000 条之外"的播放不计入排行（用户 5278 条已超 5000，
            // 排行实际只覆盖了部分历史）。20000 足够覆盖个人多年听歌量，内存可控。
            _playbackHistory.value = fullPlaybackRecords().take(20000)
        }
        _listeningHistory.value = playEventStore.dailyDurations()
        _dailyPlayCounts.value = playEventStore.dailyCounts()
        if (live) {
            updateHistoryStats()
            return
        }
        if (persist) {
            saveListeningHistory()
            saveDailyPlayCounts()
            savePlaybackHistory()
        }
        updateStatistics()
        recomputeHistoryAvailableDates()
        updateHistoryStats()
    }

    // Listening History View State
    internal typealias HistoryViewMode = MvHistoryViewMode

    private val _historyViewMode = MutableStateFlow(HistoryViewMode.DAY)
    val historyViewMode: StateFlow<HistoryViewMode> = _historyViewMode.asStateFlow()

    private val _historySelectedDate = MutableStateFlow(java.time.LocalDate.now())
    val historySelectedDate: StateFlow<java.time.LocalDate> = _historySelectedDate.asStateFlow()

    private val _historyAvailableDates = MutableStateFlow<List<java.time.LocalDate>>(emptyList())
    val historyAvailableDates: StateFlow<List<java.time.LocalDate>> = _historyAvailableDates.asStateFlow()

    private var historyDayAnchorDate: java.time.LocalDate? = null

    fun setHistoryViewMode(mode: HistoryViewMode) {
        _historyViewMode.value = mode
        // 2026-10-28 用户口径：切换日/周/月/年一律默认看最新那天（今天），
        // 不再沿用上次选中的日期做锚点
        val today = java.time.LocalDate.now()
        _historySelectedDate.value = normalizeHistoryDate(mode, today)
        historyDayAnchorDate = _historySelectedDate.value
        recomputeHistoryAvailableDates(clampSelectedDate = false)
        updateHistoryStats()
    }

    /**
     * 快速回到今天（进入听歌记录页、顶栏「今天」胶囊时调用）。
     * 今天必然在可用日期列表里（computeHistoryAvailableDates 恒并入 today），
     * 即使今天还没有听歌数据也直接选中，不往有数据的日子回退。
     */
    fun resetHistoryToToday() {
        val today = normalizeHistoryDate(_historyViewMode.value, java.time.LocalDate.now())
        historyDayAnchorDate = today
        _historySelectedDate.value = today
        updateHistoryStats()
    }

    fun setHistorySelectedDate(date: java.time.LocalDate) {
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
                HistoryViewMode.DAY -> current.plusDays(1)
                HistoryViewMode.WEEK -> current.plusWeeks(1)
                HistoryViewMode.MONTH -> current.plusMonths(1)
                HistoryViewMode.YEAR -> current.plusYears(1)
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
                HistoryViewMode.DAY -> current.minusDays(1)
                HistoryViewMode.WEEK -> current.minusWeeks(1)
                HistoryViewMode.MONTH -> current.minusMonths(1)
                HistoryViewMode.YEAR -> current.minusYears(1)
            }
        }
        historyDayAnchorDate = _historySelectedDate.value
        updateHistoryStats()
    }

    private fun normalizeHistoryDate(mode: HistoryViewMode, date: java.time.LocalDate): java.time.LocalDate {
        return when (mode) {
            HistoryViewMode.DAY -> date
            HistoryViewMode.WEEK -> {
                val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
                date.with(fieldISO, 1)
            }
            HistoryViewMode.MONTH -> date.withDayOfMonth(1)
            HistoryViewMode.YEAR -> date.withDayOfYear(1)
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
        // 5000 条播放历史的日期归并 + 排序虽不重，但同步应用阶段会在主线程反复触发；
        // 统一丢到 Default 上算（后发起的取消先前的），结果仍写回 StateFlow。
        historyAvailableDatesJob?.cancel()
        historyAvailableDatesJob = scope.launch(Dispatchers.Default) {
            val mode = _historyViewMode.value
            val todayNormalized = normalizeHistoryDate(mode, java.time.LocalDate.now())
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

    // Extended Statistics Data Model
    internal typealias ExtendedHistoryStats = MvExtendedHistoryStats

    private val _currentHistoryStats = MutableStateFlow(ExtendedHistoryStats())
    val currentHistoryStats: StateFlow<ExtendedHistoryStats> = _currentHistoryStats.asStateFlow()

    private val _historyStatsCache = MutableStateFlow<Map<java.time.LocalDate, ExtendedHistoryStats>>(emptyMap())
    val historyStatsCache: StateFlow<Map<java.time.LocalDate, ExtendedHistoryStats>> = _historyStatsCache.asStateFlow()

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
                HistoryViewMode.DAY -> date.minusDays(1)
                HistoryViewMode.WEEK -> date.minusWeeks(1)
                HistoryViewMode.MONTH -> date.minusMonths(1)
                HistoryViewMode.YEAR -> date.minusYears(1)
            }
            val next = when (mode) {
                HistoryViewMode.DAY -> date.plusDays(1)
                HistoryViewMode.WEEK -> date.plusWeeks(1)
                HistoryViewMode.MONTH -> date.plusMonths(1)
                HistoryViewMode.YEAR -> date.plusYears(1)
            }
            add(normalizeHistoryDate(mode, prev))
            add(normalizeHistoryDate(mode, next))
        }.distinct()

        scope.launch(Dispatchers.Default) {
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

    // Detailed Playback History
    internal typealias PlaybackRecord = MvPlaybackRecord

    // Statistics Data Model
    internal typealias ListeningStatistics = MvListeningStatistics

    private val _playbackHistory = MutableStateFlow<List<PlaybackRecord>>(emptyList())
    val playbackHistory: StateFlow<List<PlaybackRecord>> =
        combine(_playbackHistory, blockedArtistsFlow, blockAccompanimentFlow) { records, blocked, blockAcc ->
            records.filter { !isMusicItemBlocked(it.item, blocked) && !(blockAcc && isAccompanimentItem(it.item)) }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())
    private val _playbackHistoryLoaded = MutableStateFlow(false)
    val playbackHistoryLoaded: StateFlow<Boolean> = _playbackHistoryLoaded.asStateFlow()

    internal typealias MonthListeningSummary = MvMonthListeningSummary

    val thisMonthListeningSummary: StateFlow<MonthListeningSummary> = combine(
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

        val mapSum = mapByDate.values.sum()

        // 次数同样取账本与明细的较大者（明细 5000 条上限，见 _dailyPlayCounts 的说明）
        val fromRecords = history.count { record ->
            val d = Instant.ofEpochMilli(record.timestamp).atZone(zoneId).toLocalDate()
            !d.isBefore(start) && d.isBefore(endExclusive)
        }
        val fromLedger = sumDailyPlayCounts(playCounts, start..start.plusMonths(1).minusDays(1))

        MonthListeningSummary(
            durationMs = mapSum,
            playCount = resolveHistoryPlayCount(fromRecords, fromLedger),
        )
    }.stateIn(scope, SharingStarted.Eagerly, MonthListeningSummary())

    private val _listeningStats = MutableStateFlow(ListeningStatistics())
    val listeningStats: StateFlow<ListeningStatistics> = _listeningStats.asStateFlow()

    private var playbackHistoryLoadedOnce = false
    private var playbackHistoryJob: Job? = null

    private var playbackTimerJob: Job? = null
    private val localHistoryFileMutex = Mutex()

    // 当前听歌会话镜像（2026-10-28 事件化后真正的会话状态在 PlayEventStore 里，
    // 这里只留 ts/key 两个镜像：ts 用于结算防竞态，key 用于 isPlaying 兜底补记判断）
    private var currentListenRecordTimestamp: Long? = null
    /**
     * 当前听歌会话对应记录的 stableKey（在 addPlaybackHistory 入口同步登记）。
     * 起播记录正常由"换曲 transition → syncCurrentSongFromMediaItem"写入；但同曲起播
     * （启动恢复后播上次的歌、重播当前歌）命中同曲早退、车机歌词回声窗还可能把整条
     * transition 吞掉 —— 那些路径下 transition 不会写记录。onIsPlayingChanged 用这个
     * 键兜底：开始播放时若没有这首歌的会话记录，就补记一条（去重交给 1500ms 闸）。
     */
    var currentListenRecordKey: String? = null

    private fun isListeningStatsEnabled(): Boolean {
        return settingsPrefs.getBoolean("listening_stats_enabled", true)
    }

    fun clearListeningAndPlaybackHistory() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
        listeningHistoryJob?.cancel()
        playbackHistoryJob?.cancel()

        _listeningHistory.value = emptyMap()
        _playbackHistory.value = emptyList()
        _dailyPlayCounts.value = emptyMap()
        listeningHistoryLoadedOnce = true
        playbackHistoryLoadedOnce = true
        _playbackHistoryLoaded.value = true
        recomputeHistoryAvailableDates()
        updateHistoryStats()
        updateStatistics()

        scope.launch(Dispatchers.IO) {
            // 事件表是真身，一并清空；迁移标记同步删掉（数据已没了，重装/恢复后允许重新迁移）
            runCatching { playEventStore.clearAll() }
            runCatching { File(app.filesDir, "play_events_migrated_v1").delete() }
            val dir = app.filesDir
            localHistoryFileMutex.withLock {
                listOf(
                    "listening_history.json",
                    "listening_history.json.bak",
                    "listening_history.json.tmp",
                    "playback_history.json",
                    "playback_history.json.bak",
                    "playback_history.json.tmp",
                    "play_count_history.json",
                    "play_count_history.json.bak",
                    "play_count_history.json.tmp"
                ).forEach { name ->
                    runCatching { File(dir, name).delete() }
                }
            }
        }
    }

    /**
     * 删除单条播放记录
     * @param timestamp 记录的时间戳，作为唯一标识
     */
    fun deletePlaybackRecord(timestamp: Long) {
        scope.launch(Dispatchers.Default) {
            awaitPlaybackHistoryLoaded()
            // 删事件（唯一事实源），投影与三份 JSON 导出由 refreshHistoryProjections 重放
            playEventStore.deleteByTs(timestamp)
            refreshHistoryProjections()
            // 使用当前时间戳盖戳，确保同步时本地的更新时间比云端新（触发推送）
            savePlaybackHistoryWithTimestamp(System.currentTimeMillis())
        }
    }

    /**
     * 删除指定歌曲的所有播放记录（通过 stableKey 匹配）
     * @param stableKey 歌曲的唯一标识
     */
    fun deletePlaybackRecordsByStableKey(stableKey: String) {
        scope.launch(Dispatchers.Default) {
            awaitPlaybackHistoryLoaded()
            playEventStore.deleteBySongKey(stableKey)
            refreshHistoryProjections()
            savePlaybackHistoryWithTimestamp(System.currentTimeMillis())
        }
    }

    private fun savePlaybackHistoryWithTimestamp(timestamp: Long) {
        // 与 savePlaybackHistory 一致：非属主实例不得落盘
        if (!isHistoryFileOwner()) return
        scope.launch(Dispatchers.IO) {
            try {
                if (!isListeningStatsEnabled()) return@launch
                if (!playbackHistoryLoadedOnce) return@launch
                val dir = app.filesDir
                val file = File(dir, "playback_history.json")
                val json = AppJson.gson.toJson(_playbackHistory.value)
                localHistoryFileMutex.withLock {
                    HistorySnapshotWriter.writeAtomically(file, json)
                    // 更新文件时间戳，确保同步时能检测到本地更新
                    if (timestamp > 0) {
                        file.setLastModified(timestamp)
                        File(file.parentFile, "${file.name}.bak").setLastModified(timestamp)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 落盘播放次数账本（[_dailyPlayCounts]）。
     *
     * 与其它历史文件同一套护栏：非属主实例不写（导航作用域副本从未加载过历史，
     * 落盘会用空账本覆盖真数据）、关掉听歌统计不写、空快照不覆盖非空文件。
     * 写入走 [HistorySnapshotWriter]（tmp → 原子 rename + .bak）。
     */
    private fun saveDailyPlayCounts() {
        if (!isHistoryFileOwner()) return
        scope.launch(Dispatchers.IO) {
            try {
                if (!isListeningStatsEnabled()) return@launch
                val file = File(app.filesDir, "play_count_history.json")
                val snapshot = _dailyPlayCounts.value
                if (snapshotWouldEraseFile(file, snapshot.isEmpty(), force = false)) return@launch
                val json = AppJson.gson.toJson(snapshot)
                localHistoryFileMutex.withLock {
                    HistorySnapshotWriter.writeAtomically(file, json)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun startPlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
        playbackTimerJob = scope.launch(Dispatchers.Default) {
            if (!isListeningStatsEnabled()) return@launch
            awaitListeningHistoryLoaded()
            var lastTickAt = System.currentTimeMillis()
            while (isActive) {
                if (!isListeningStatsEnabled()) break
                delay(1000L) // Update every second
                val now = System.currentTimeMillis()
                // 按真实时间差记账（避免 delay 漂移少计/多计），上限 5s 防止挂起异常后一次性补大头
                val delta = (now - lastTickAt).coerceIn(0L, 5_000L)
                lastTickAt = now
                // 心跳直接喂给事件表（无进行中会话时 tick 是 no-op）；
                // 事件表自己负责周期落盘（60s），这里只刷新聚合投影
                playEventStore.tick(delta)
                val today = java.time.LocalDate.now().toString()
                val hadTodayKey = _listeningHistory.value.containsKey(today)
                _listeningHistory.value = playEventStore.dailyDurations()
                _dailyPlayCounts.value = playEventStore.dailyCounts()
                if (!hadTodayKey && _listeningHistory.value.containsKey(today)) {
                    recomputeHistoryAvailableDates()
                }
                updateHistoryStats()
            }
        }
    }

    fun pausePlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
        scope.launch(Dispatchers.Default) {
            if (!isListeningStatsEnabled()) return@launch
            saveListeningHistory()
        }
    }

    fun stopPlaybackTimer() {
        playbackTimerJob?.cancel()
        playbackTimerJob = null
        scope.launch(Dispatchers.Default) {
            if (!isListeningStatsEnabled()) return@launch
            savePlaybackHistory()
            saveListeningHistory()
        }
    }

    /**
     * 历史装载（2026-10-28 起的唯一入口）：事件表迁移 + 投影刷新。
     * 旧的三份 JSON 只作为**迁移输入**读一次，之后它们变成投影导出（refreshHistoryProjections 写）。
     */
    fun loadListeningHistory() {
        listeningHistoryJob?.cancel()
        listeningHistoryJob = scope.launch(Dispatchers.IO) {
            try {
                migrateLegacyHistoryIfNeeded()
                // 同秒同歌重复事件归并（一次性）——必须在投影导出前跑，否则导出的 JSON 还带重复
                runCatching { dedupSameSecondEvents() }
                // 无标题/无地址的幽灵事件标记成兜底（不计次数），否则两端计数永远差几十条
                runCatching { normalizeIdentitylessEvents() }
                refreshHistoryProjections()
                // 迁移/同步入库的重复占位先清一轮（同 ts 有真实记录的直接删，不依赖曲库）；
                // 曲库就绪后 scheduleLibraryEnrichment 里还会再跑一遍做反查补全
                runCatching { sanitizeHistoryPlaceholders() }
                // 占位净化首跑误删时长后的一次性回血（抓到账本真值，跑过即关闸）
                runCatching { oneShotRepairDeflatedDurations() }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                listeningHistoryLoadedOnce = true
            }
        }
    }

    /**
     * 一次性迁移：把旧三件套（明细 + 按天时长账本）折算成事件表。
     * - 每条旧明细 → 一条事件（身份不变）；
     * - 当天总时长按当天事件数均摊到各条（四舍五入的零头给最新一条），
     *   保证迁移后"按天时长/总时长"与旧账本完全一致；
     * - 有时长没明细的天（旧 bug 的历史遗留）→ 合成"未知收听"事件兜底，时长不凭空消失。
     * 完成后写标记文件，之后三份 JSON 只作为投影导出存在。
     */
    private suspend fun migrateLegacyHistoryIfNeeded() {
        playEventStore.loadFromDisk()
        val dir = app.filesDir
        val flag = File(dir, "play_events_migrated_v1")
        if (flag.exists()) return
        val type = object : TypeToken<List<PlaybackRecord>>() {}.type
        fun readJson(name: String): String? =
            File(dir, name).takeIf { it.exists() }?.let { f ->
                runCatching { f.readText() }.getOrNull()
            }

        val records: List<PlaybackRecord> = runCatching {
            AppJson.gson.fromJson<List<PlaybackRecord>>(readJson("playback_history.json"), type)
        }.getOrNull() ?: emptyList()

        val durationType = object : TypeToken<Map<String, Long>>() {}.type
        val dayDurations: Map<String, Long> = runCatching {
            AppJson.gson.fromJson<Map<String, Long>>(readJson("listening_history.json"), durationType)
        }.getOrNull() ?: emptyMap()

        val candidates = records.filter { it.item != null }.map { rec ->
            com.sennagiapp.mgaide.data.history.PlayEventStore.ImportCandidate(
                ts = rec.timestamp,
                songKey = playbackHistoryKey(rec.item),
                title = rec.item.title,
                artist = rec.item.artist,
                cover = rec.item.cover,
                tag = rec.item.tag,
                playUrl = rec.item.url ?: rec.item.down
            )
        }
        playEventStore.importCandidates(candidates, dayDurations)
        runCatching { flag.writeText(System.currentTimeMillis().toString()) }
    }

    fun ensureListeningHistoryLoaded(force: Boolean = false) {
        if (!force && listeningHistoryLoadedOnce) return
        if (listeningHistoryJob?.isActive == true) return
        loadListeningHistory()
    }

    suspend fun awaitListeningHistoryLoaded() {
        ensureListeningHistoryLoaded(force = false)
        listeningHistoryJob?.join()
    }

    /** 兜底：内存快照为空时禁止覆盖一个已有内容的文件（听歌记录被误清无法在本地恢复） */
    private fun snapshotWouldEraseFile(file: File, isEmptySnapshot: Boolean, force: Boolean): Boolean {
        if (force || !isEmptySnapshot) return false
        return runCatching { file.exists() && file.length() > 2L }.getOrDefault(false)
    }

    private fun saveListeningHistory(force: Boolean = false) {
        // 只有属主可以落盘：设置页 / 雷达页等导航作用域创建的副本从未加载历史，
        // 落盘会用空快照把听歌时长清零
        if (!isHistoryFileOwner()) {
            android.util.Log.i("MgaideHistory", "跳过 listening 落盘：非属主实例（未加载过历史）")
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                if (!force && !isListeningStatsEnabled()) return@launch
                if (!force && !listeningHistoryLoadedOnce) return@launch
                val file = File(app.filesDir, "listening_history.json")
                if (snapshotWouldEraseFile(file, _listeningHistory.value.isEmpty(), force)) {
                    android.util.Log.w("MgaideHistory", "拒绝用空快照覆盖非空的 ${file.name}")
                    return@launch
                }
                val json = AppJson.gson.toJson(_listeningHistory.value)
                localHistoryFileMutex.withLock {
                    HistorySnapshotWriter.writeAtomically(file, json)
                }
                updateStatistics()
                recomputeHistoryAvailableDates()
                updateHistoryStats()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateStatistics() {
        scope.launch(Dispatchers.Default) {
            val history = _playbackHistory.value
            val durationMap = _listeningHistory.value

            // 1. Total Duration
            val totalDuration = durationMap.values.sum()

            // 2. Total Songs Played
            // 与历史统计同一口径：明细有 5000 条上限，累计次数取账本与明细的较大者
            //（"所有统计"页的"总听歌次数"就是它，原先同样封顶 5000）
            val totalPlayed = resolveHistoryPlayCount(history.size, sumDailyPlayCounts(_dailyPlayCounts.value, null))

            // 3. Unique Songs (by Index if available, else Stable Key)
            // 不同歌曲口径统一 identityKey（只看标题+歌手；index/url 都会变，三套 key 并存曾致统计对不上）
            val uniqueCount = history.map { it.item.identityKey() }.distinct().size

            // 4. Time Distribution
            val timeDist = mutableMapOf(
                "凌晨" to 0, // 00:00 - 06:00
                "上午" to 0, // 06:00 - 12:00
                "下午" to 0, // 12:00 - 18:00
                "晚上" to 0  // 18:00 - 24:00
            )

            history.forEach { record ->
                val hour = LocalDateTime.ofInstant(Instant.ofEpochMilli(record.timestamp), ZoneId.systemDefault()).hour
                when (hour) {
                    in 0..5 -> timeDist["凌晨"] = (timeDist["凌晨"] ?: 0) + 1
                    in 6..11 -> timeDist["上午"] = (timeDist["上午"] ?: 0) + 1
                    in 12..17 -> timeDist["下午"] = (timeDist["下午"] ?: 0) + 1
                    else -> timeDist["晚上"] = (timeDist["晚上"] ?: 0) + 1
                }
            }

            // 5. Song Play Counts
            val playCounts = history.groupingBy {
                it.item.identityKey()
            }.eachCount()

            _listeningStats.value = ListeningStatistics(
                totalDurationMs = totalDuration,
                totalSongsPlayed = totalPlayed,
                totalUniqueSongs = uniqueCount,
                timeDistribution = timeDist,
                songPlayCounts = playCounts
            )
        }
    }

    fun loadPlaybackHistory() {
        playbackHistoryJob?.cancel()
        playbackHistoryJob = scope.launch(Dispatchers.IO) {
            try {
                // 2026-10-28 事件化：明细不再从 playback_history.json 加载，
                // 迁移 + 投影统一由 loadListeningHistory 负责；这里只保证它完成
                if (listeningHistoryJob != null) {
                    listeningHistoryJob?.join()
                } else if (!listeningHistoryLoadedOnce) {
                    migrateLegacyHistoryIfNeeded()
                    refreshHistoryProjections()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                playbackHistoryLoadedOnce = true
                _playbackHistoryLoaded.value = true
            }
        }
    }

    fun ensurePlaybackHistoryLoaded() {
        if (playbackHistoryLoadedOnce) return
        if (playbackHistoryJob?.isActive == true) return
        loadPlaybackHistory()
    }

    suspend fun awaitPlaybackHistoryLoaded() {
        ensurePlaybackHistoryLoaded()
        playbackHistoryJob?.join()
    }

    private fun savePlaybackHistory(force: Boolean = false) {
        // 同 saveListeningHistory：非属主实例不得落盘
        if (!isHistoryFileOwner()) {
            android.util.Log.i("MgaideHistory", "跳过 playback 落盘：非属主实例")
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                if (!force && !isListeningStatsEnabled()) return@launch
                if (!force && !playbackHistoryLoadedOnce) return@launch
                val file = File(app.filesDir, "playback_history.json")
                if (snapshotWouldEraseFile(file, _playbackHistory.value.isEmpty(), force)) {
                    android.util.Log.w("MgaideHistory", "拒绝用空快照覆盖非空的 ${file.name}")
                    return@launch
                }
                // 同步 wire format：必须导出完整明细，不能用被 take(5000) 截断的 UI 投影，
                // 否则另一台设备最多只拿得到 5000 条（2026-10-28 手机 5278 / 平板 4964）
                val json = AppJson.gson.toJson(fullPlaybackRecords())
                localHistoryFileMutex.withLock {
                    HistorySnapshotWriter.writeAtomically(file, json)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 三份 JSON 投影导出的落盘（带显式 mtime 盖戳）。
     * 2026-10-28 事件化后它只做"投影导出"：数据真身在事件表里，
     * 同步链路先 importHistorySnapshot 并集进事件表，再刷新投影、最后用它盖戳落盘。
     */
    suspend fun persistListeningStatsNow(
        listeningHistory: Map<String, Long>,
        playbackHistory: List<PlaybackRecord>,
        updatedAt: Long? = null
    ) {
        withContext(Dispatchers.IO) {
            val dir = app.filesDir
            val historyFile = File(dir, "listening_history.json")
            val historyBak = File(historyFile.parentFile, "${historyFile.name}.bak")
            val playbackFile = File(dir, "playback_history.json")
            val playbackBak = File(playbackFile.parentFile, "${playbackFile.name}.bak")
            val historyJson = AppJson.gson.toJson(listeningHistory)
            val playbackJson = AppJson.gson.toJson(playbackHistory)

            localHistoryFileMutex.withLock {
                val historyTmp = File(historyFile.parentFile, "${historyFile.name}.tmp")
                val playbackTmp = File(playbackFile.parentFile, "${playbackFile.name}.tmp")

                historyTmp.writeText(historyJson)
                if (historyBak.exists()) historyBak.delete()
                if (historyFile.exists()) historyFile.renameTo(historyBak)
                if (!historyTmp.renameTo(historyFile)) {
                    if (historyBak.exists() && !historyFile.exists()) {
                        historyBak.renameTo(historyFile)
                    }
                    historyFile.writeText(historyJson)
                }

                playbackTmp.writeText(playbackJson)
                if (playbackBak.exists()) playbackBak.delete()
                if (playbackFile.exists()) playbackFile.renameTo(playbackBak)
                if (!playbackTmp.renameTo(playbackFile)) {
                    if (playbackBak.exists() && !playbackFile.exists()) {
                        playbackBak.renameTo(playbackFile)
                    }
                    playbackFile.writeText(playbackJson)
                }
            }

            val t = updatedAt ?: return@withContext
            if (t > 0L) {
                historyFile.setLastModified(t)
                playbackFile.setLastModified(t)
                historyBak.setLastModified(t)
                playbackBak.setLastModified(t)
            }
        }
    }

    /**
     * 结算当前歌的听歌会话。2026-10-28 事件化后只是把会话交回事件表收尾：
     * ≥3s 的会话保留（时长计入当天，<10s 不计次数），<3s 的整条撤掉——
     * 不再有"删明细 + 回退次数账本"两步走，次数/时长天然一致。
     * 在写下一首记录前、歌曲自然播完时调用。
     */
    fun finalizeShortListenSession() {
        currentListenRecordTimestamp = null
        currentListenRecordKey = null
        // 入口快照会话代次：协程真正执行时若已开了新会话（代次变了），
        // endSession 会放弃本次结算，绝不误关新会话
        val generation = playEventStore.currentSessionGeneration
        scope.launch(Dispatchers.Default) {
            runCatching { playEventStore.endSession("skipped", expectedGeneration = generation) }
            refreshHistoryProjections(live = true)
        }
    }

    fun addPlaybackHistory(item: MusicItem) {
        // 结算上一首 + 登记新会话键都在入口同步做：调用方（transition / isPlaying 兜底）
        // 的先后顺序不能被协程调度打乱，否则兜底判断会读到过期的键。
        // （beginSession 内部也会 endSession 上一会话，这里只是同步清掉镜像）
        finalizeShortListenSession()
        currentListenRecordKey = item.stableKey()
        scope.launch(Dispatchers.Default) {
            if (!isListeningStatsEnabled()) {
                return@launch
            }
            // 对应不上 id 的条目（匹配不上曲库的幽灵元数据）不记录
            if (!hasResolvableId(item)) {
                return@launch
            }
            awaitPlaybackHistoryLoaded()

            val now = System.currentTimeMillis()
            val incomingKey = playbackHistoryKey(item)
            // 1.5s 内同曲重复起播去重：沿用上一条事件的身份（同 id），不新增记录
            val last = playEventStore.events.value.firstOrNull()
            val ts = if (last != null && last.songKey == incomingKey && (now - last.ts) < 1500L) {
                last.ts
            } else {
                now
            }
            playEventStore.beginSession(
                ts = ts,
                songKey = incomingKey,
                title = item.title,
                artist = item.artist,
                cover = item.cover,
                tag = item.tag,
                playUrl = item.url ?: item.down,
                allowAdopt = false
            )
            // 记录落点日志（2026-11-06）：听歌记录重复一直难复现，把每次落库的
            // 曲目/时间戳/是否复用了 1.5s 内的同一事件打出来，配合 transition 日志
            // 就能一眼看出「多出来的一条」是谁写的。
            android.util.Log.i(
                "MgaideTune",
                "播放记录 +1: ${item.title} key=${incomingKey.take(60)} " +
                    "ts=$ts reuse=${ts != now}"
            )
            currentListenRecordTimestamp = playEventStore.openSessionTs
            refreshHistoryProjections()
        }
    }

    /**
     * 恢复播放后的首次起播：优先「接管」该曲最近一次收听事件作为当前会话
     * （关应用前这首歌已被记录、但没播完 → 续播算进那一条，ms 累加、次数不虚增）。
     * 接管条件：该曲最近一次收听结束时间在 6h 窗口内（隔天/隔太久再续视为新的一次）。
     * 接不上则由 beginSession 正常开新会话。
     */
    fun adoptOrRestorePlaybackHistory(item: MusicItem) {
        // 会话键同步登记，防止兜底分支在协程完成前再次触发补记
        currentListenRecordKey = item.stableKey()
        scope.launch(Dispatchers.Default) {
            if (!isListeningStatsEnabled() || !hasResolvableId(item)) {
                return@launch
            }
            awaitPlaybackHistoryLoaded()
            playEventStore.beginSession(
                ts = System.currentTimeMillis(),
                songKey = playbackHistoryKey(item),
                title = item.title,
                artist = item.artist,
                cover = item.cover,
                tag = item.tag,
                playUrl = item.url ?: item.down,
                allowAdopt = true
            )
            currentListenRecordTimestamp = playEventStore.openSessionTs
            refreshHistoryProjections()
        }
    }

    fun playbackHistoryKey(item: MusicItem): String {
        val stable = item.stableKey()
        if (stable.isNotBlank()) return stable
        return listOfNotNull(
            item.title?.takeIf { it.isNotBlank() },
            item.artist?.takeIf { it.isNotBlank() },
            item.url?.takeIf { it.isNotBlank() },
            item.bvId?.takeIf { it.isNotBlank() },
            item.bvLink?.takeIf { it.isNotBlank() }
        ).joinToString("|")
    }

    /**
     * 条目是否能对应到真实 id（url/down/link/bvId/bvLink 至少一个非空）。
     * 全空时 stableKey 退化为 "meta:标题|歌手|..."——匹配不上曲库的幽灵
     * 条目（如媒体会话恢复出来的裸元数据），不记入听歌记录。
     */
    private fun hasResolvableId(item: MusicItem): Boolean =
        !item.url.isNullOrBlank() ||
            !item.down.isNullOrBlank() ||
            !item.link.isNullOrBlank() ||
            !item.bvId.isNullOrBlank() ||
            !item.bvLink.isNullOrBlank()

    /**
     * 历史记录可保留判据（存量数据用，比 hasResolvableId 宽）：
     * 有可解析 id，或带 index/title。8.3.000 的 pending 占位记录
     * （只有 index + "曲库 #N" 标题）必须保留待曲库加载后解析，
     * 否则升级首次启动就会误杀旧数据。
     */
    private fun isRepresentableHistoryItem(item: MusicItem?): Boolean =
        item != null && (hasResolvableId(item) || item.index != null || !item.title.isNullOrBlank())

    /**
     * 云/WebDAV/局域网同步的统一导入入口（2026-10-28 事件化）：
     * 把远端快照（按天时长 + 明细）转成候选并集进事件表——同 id 幂等，
     * 本机已有的 msListened/reason 不被覆盖，缺失的元数据用快照补全。
     * 不再在内存里手工 merge 三份 JSON，也不再有"过滤幽灵记录 + 回退账本"的自愈逻辑
     * （事件不可变、按 id 合并，结构上不可能失同步）。
     */
    suspend fun importHistorySnapshot(
        remoteHistory: Map<String, Long>?,
        remotePlayback: List<PlaybackRecord>?
    ) {
        // ── 同步取证日志（2026-10-29 排查"手机 5278 / 平板 4964"）──
        // 三个数字足以定位卡在哪一环：远端明细条数=源设备上传了多少条；
        // 候选条数=本机去重/过滤吃掉多少；导入后事件条数=本地最终有多少。
        android.util.Log.i(
            "MgaideSync",
            "导入远端: 明细=${remotePlayback?.size ?: 0} 条, 按天=${remoteHistory?.size ?: 0} 天, 导入前本机事件=${playEventStore.events.value.size} 条"
        )
        // ── 按 (时刻, 歌曲) 去重 + 占位过滤（2026-10-28 修"听歌记录很多歌变成曲库 #N"）──
        // 同一次播放在远端快照里可能有 3 种表示：pf 真实记录 / px 裸 key 占位 /
        // p(catalog:index) 解析失败占位。事件 id=sha1(ts|songKey)，songKey 不同就
        // 并存成 3 条。这里：
        // ① 同 (ts, 歌曲) 只保留"最完整"的一条（有真实地址且标题非占位 > 其它）；
        // ② 本机该 ts 已有真实记录时，远端的占位表示直接丢弃，不再入库；
        // ③ 同一 ts 的**不同歌曲必须都保留**——事件主键本身含 songKey，旧实现
        //    按 ts 整组只留一条，把"同一秒记录到的另一首"吞掉了（2026-10-29 实测
        //    手机 5386 条上传、两端只还原 5040 条，事件数/排名永远差 315）。
        val localByTs = playEventStore.events.value.groupBy { it.ts }
        fun recCompleteness(rec: PlaybackRecord): Int {
            val item = rec.item ?: return -1
            val real = hasResolvableId(item) && !isPlaceholderHistoryTitle(item.title)
            // 2026-10-29：靠载荷标题兜底还原的记录（对端曲库没有这首歌，item 里没有 url）
            // 也是**真实播放**，不能算占位 —— 否则「本机该时刻已有别的歌」时会被整组丢掉，
            // 实测两端计入次数永远差 13 条。
            val titledFallback = !item.title.isNullOrBlank() && !isPlaceholderHistoryTitle(item.title)
            return when {
                real && !item.cover.isNullOrBlank() -> 3
                real -> 2
                titledFallback -> 1
                else -> 0
            }
        }
        val candidates = (remotePlayback ?: emptyList())
            .filter { isRepresentableHistoryItem(it.item) }
            .groupBy { rec -> rec.timestamp to (rec.songKey ?: playbackHistoryKey(rec.item!!)) }
            .mapNotNull { (identity, group) ->
                val ts = identity.first
                val best = group.maxByOrNull { recCompleteness(it) } ?: return@mapNotNull null
                if (recCompleteness(best) == 0) {
                    // 该时刻这首歌全是占位：本机已有真实记录则整组丢弃；否则保留一条待解析
                    val localReal = localByTs[ts]?.any {
                        it.playUrl.isNotBlank() && !isPlaceholderHistoryTitle(it.title)
                    } == true
                    if (localReal) return@mapNotNull null
                    group.minByOrNull { playbackHistoryKey(it.item!!) }
                } else {
                    best
                }
            }
            .map { rec ->
                com.sennagiapp.mgaide.data.history.PlayEventStore.ImportCandidate(
                    ts = rec.timestamp,
                    // 源端带了 songKey 就用它：事件 id=sha1(ts|songKey) 才能与源设备对齐
                    songKey = rec.songKey ?: playbackHistoryKey(rec.item),
                    title = rec.item.title,
                    artist = rec.item.artist,
                    cover = rec.item.cover,
                    tag = rec.item.tag,
                    playUrl = rec.item.url ?: rec.item.down,
                    // 远端带来的精确时长（0 也是精确值）；载荷没带（老版本）才传 null 走均分兜底
                    msListened = if (rec.msKnown) rec.msListened else null,
                    // 采集设备（2026-11-11）：事件表只补空不覆盖，所以老数据不会被后来的
                    // 转发设备"抢走"归属
                    deviceId = rec.deviceId
                )
            }
        val localIds = playEventStore.events.value.mapTo(HashSet()) { it.id }
        val newCount = candidates.count {
            com.sennagiapp.mgaide.data.history.PlayEventStore.eventId(it.ts, it.songKey) !in localIds
        }
        android.util.Log.i(
            "MgaideSync",
            "导入候选: ${candidates.size} 条（按 ts 去重 + 占位过滤后，明细 ${remotePlayback?.size ?: 0} 条），" +
                "其中新增 $newCount 条"
        )
        // 存量短时长修正已并入 importCandidates（跳过本次由精确时长修正过的 id，
        // 见 PlayEventStore 里"存量短时长兜底"那段）
        playEventStore.importCandidates(candidates, remoteHistory ?: emptyMap())
        val after = playEventStore.events.value
        android.util.Log.i(
            "MgaideSync",
            "导入完成: 本机事件=${after.size} 条" +
                "（兜底伪事件=${after.count { com.sennagiapp.mgaide.data.history.PlayEventStore.isBackfillEvent(it) }}," +
                " 短于10s=${after.count { it.msListened < com.sennagiapp.mgaide.data.history.PlayEventStore.COUNT_MIN_MS }}," +
                " 计入次数=${after.count {
                    it.msListened >= com.sennagiapp.mgaide.data.history.PlayEventStore.COUNT_MIN_MS &&
                        !com.sennagiapp.mgaide.data.history.PlayEventStore.isBackfillEvent(it)
                }}）"
        )
        // 时长账本对齐：远端按天账本比本地事件总和大时按比例补足（只补不缩）——
        // 兜住本地时长被误删的场景（云端老账本是真值）
        remoteHistory?.forEach { (day, total) ->
            if (total > 0) playEventStore.topUpDayTo(day, total)
        }
    }

    /** 占位符精确匹配：整条标题就是 "曲库/直播/切片/素材/未知 #N"（真实歌名含 # 的不受影响）。
     *  第二组捕获目录序号 N（占位解析回真实歌名时用）。 */
    val placeholderTitlePattern = Regex("^\\s*(曲库|直播|切片|素材|未知)\\s*#(\\d+)\\s*$")

    /** 占位事件判定：标题就是 "曲库/直播/切片/素材/未知 #N" 且没有可重播地址 */
    private fun isPlaceholderHistoryTitle(title: String?): Boolean =
        title != null && title.matches(placeholderTitlePattern)

    /**
     * 一次性归并「同一秒 + 同一首歌」的重复事件（2026-10-29）。
     *
     * 历史 bug：pending 占位（"曲库 #N"）解析回真实歌名时**新插**了一条事件，songKey 随之改变，
     * 于是一次播放留下 2~3 条事件。实测手机 5610 条事件里有 337 条这种重复、平板只有 31 条，
     * 而两端「唯一播放时刻」都恰好是 5039 个 —— 并集其实早已同步，只是重复条目让手机
     * 「计入次数」虚高 315、两端排名/总次数永远对不上（远端快照按 catalog+index 传，
     * 这些重复在传输中天然折叠成一条，本地必须用同一口径才能一致）。
     *
     * 归并保留"非兜底 > 带播放地址 > 时长最长"的那条，其余时长并入（absorbAndDelete，
     * 总时长不缩水）。幂等：跑过写标记文件。
     */
    private suspend fun dedupSameSecondEvents() {
        // v2：导入端的"同秒同歌合并"上线时再跑一次，清掉这之间又累积起来的重复
        //（v1 已跑过、只会清到当时那批；2026-10-29 实测手机又涨到 7825，PC 去重后是 6249）
        val flag = File(app.filesDir, "play_events_dedup_same_second_v2")
        if (flag.exists()) return
        val duplicateGroups = playEventStore.events.value
            .filter { !it.title.isNullOrBlank() }
            .groupBy { Triple(it.ts, it.title.trim(), it.artist?.trim().orEmpty()) }
            .values
            .filter { it.size > 1 }
        var removed = 0
        for (group in duplicateGroups) {
            val keeper = group.maxByOrNull { e ->
                var score = e.msListened.coerceAtMost(6L * 3600_000L)
                if (e.playUrl.isNotBlank()) score += 100_000_000L
                if (!com.sennagiapp.mgaide.data.history.PlayEventStore.isBackfillEvent(e)) score += 1_000_000_000L
                score
            } ?: continue
            val others = group.map { it.id }.filter { it != keeper.id }
            if (others.isEmpty()) continue
            playEventStore.absorbAndDelete(keeper.id, others)
            removed += others.size
        }
        android.util.Log.i(
            "MgaideSync",
            "重复事件归并: 同秒同歌删除 $removed 条, 剩余 ${playEventStore.events.value.size} 条"
        )
        runCatching { flag.writeText("1") }
    }

    /**
     * 一次性清洗「无身份」事件（2026-10-29）。
     *
     * 标题和播放地址都为空的记录既进不了同步载荷（上传时 stableKey 与 title 都空 → 整条跳过），
     * 也不会出现在明细/排行里，只让两端各自计一次数（实测手机 117 条、平板 110 条，
     * 是「计入次数」始终差 20 条、怎么同步都对不上的最后一层原因）。
     *
     * 处理：标记成兜底事件（tag=sync_backfill）——不计次数、不进明细投影，
     * 但时长仍保留在 dailyDurations 里（总时长不缩水）。幂等，跑过写标记文件。
     */
    private suspend fun normalizeIdentitylessEvents() {
        val flag = File(app.filesDir, "play_events_identityless_v1")
        if (flag.exists()) return
        val targets = playEventStore.events.value.filter {
            it.playUrl.isBlank() && it.title.isBlank() &&
                it.tag != com.sennagiapp.mgaide.data.history.PlayEventStore.BACKFILL_TAG
        }
        for (e in targets) {
            playEventStore.enrichEvent(
                id = e.id,
                title = e.title,
                artist = e.artist,
                cover = e.cover,
                tag = com.sennagiapp.mgaide.data.history.PlayEventStore.BACKFILL_TAG,
                playUrl = e.playUrl
            )
        }
        android.util.Log.i(
            "MgaideSync",
            "无身份事件清洗: ${targets.size} 条已标记为兜底（不计次数，时长保留）"
        )
        runCatching { flag.writeText("1") }
    }

    /**
     * 存量占位净化（2026-10-28 修"听歌记录页很多歌变成曲库 #xxx"，真机取证确认：
     * 同一播放同 ts 存在"真实记录 + 2 条占位（tag=null / pending_resolve:1）"三连，
     * 占位事件 id=sha1(ts|songKey) 因 songKey 不同与真实记录并存，且 idx/url 全空
     * 永远解析不回来）：
     * - 同一次播放已有真实记录 → 删除重复的占位事件；
     * - 只有占位 → 按 tag/标题里的"目录+序号"回曲库反查，命中就把元数据补写成真实歌名
     *   （事件 id/ts/收听时长不动）；解析不了的保留（时长不丢）。
     * 幂等，迁移后与曲库加载后各跑一次。
     */
    suspend fun sanitizeHistoryPlaceholders() {
        val events = playEventStore.events.value
        var changed = false
        for ((_, group) in events.groupBy { it.ts }) {
            val placeholders = group.filter {
                it.playUrl.isBlank() && isPlaceholderHistoryTitle(it.title)
            }
            if (placeholders.isEmpty()) continue
            val real = group.filter {
                it.playUrl.isNotBlank() && !isPlaceholderHistoryTitle(it.title)
            }
            if (real.isNotEmpty()) {
                // 同一次播放已有真实记录：占位是重复表示。删占位前把其收听时长并入
                // 真实记录（absorbAndDelete），时长不因去重缩水
                val target = real.maxByOrNull { it.msListened } ?: real.first()
                playEventStore.absorbAndDelete(target.id, placeholders.map { it.id })
                changed = true
                continue
            }
            // 只有占位：第一条解析成功后为保留条，其余同 ts 占位的时长并入它再删
            var resolvedId: String? = null
            for (ph in placeholders) {
                val item = if (resolvedId == null) resolvePlaceholderHistoryItem(ph) else null
                if (resolvedId == null && item != null) {
                    playEventStore.enrichEvent(
                        id = ph.id,
                        title = item.title.orEmpty(),
                        artist = item.artist.orEmpty(),
                        cover = item.cover.orEmpty(),
                        tag = item.tag.orEmpty(),
                        playUrl = item.url ?: item.down.orEmpty(),
                    )
                    resolvedId = ph.id
                    changed = true
                } else if (resolvedId != null) {
                    playEventStore.absorbAndDelete(resolvedId, listOf(ph.id))
                    changed = true
                }
            }
        }
        if (changed) {
            // 有删除/补写：重建明细与统计投影，听歌记录页立即看到干净数据
            refreshHistoryProjections()
        }
    }

    /**
     * 一次性回血（2026-10-28）：占位净化首跑误删了占位事件携带的时长（时长账本整体
     * 掉到 1/4）。用修复前真机取证（MCP get_history_debug）抓到的账本真值按比例补足。
     * 只补不缩，跑过一次即关闸。
     */
    private suspend fun oneShotRepairDeflatedDurations() {
        if (mgPrefs.getBoolean("history_duration_repair_v1", false)) return
        val captured = mapOf(
            "2026-10-28" to 1428742L, "2026-10-27" to 29270328L, "2026-10-26" to 38869860L,
            "2026-10-25" to 108142360L, "2026-10-24" to 25124964L, "2026-10-23" to 30273348L,
            "2026-10-22" to 30383124L, "2026-10-21" to 27928628L, "2026-10-20" to 22557920L,
            "2026-10-19" to 13550880L, "2026-10-18" to 18416160L, "2026-10-17" to 2001L,
            "2026-10-16" to 16131740L, "2026-10-15" to 1556044L
        )
        for ((day, target) in captured) {
            playEventStore.topUpDayTo(day, target)
        }
        mgPrefs.edit().putBoolean("history_duration_repair_v1", true).apply()
        refreshHistoryProjections()
    }

    /** 从占位事件的 tag(pending_resolve:目录码) / 标题("曲库/直播/切片/素材 #N") 反查曲库真实条目 */
    private fun resolvePlaceholderHistoryItem(
        event: com.sennagiapp.mgaide.data.history.PlayEventEntity
    ): MusicItem? {
        val match = placeholderTitlePattern.find(event.title) ?: return null
        val catalogName = match.groupValues[1]
        val index = match.groupValues[2].toIntOrNull() ?: return null
        val code = event.tag.removePrefix("pending_resolve:").toIntOrNull()
            ?: when (catalogName) {
                "曲库" -> 1
                "直播" -> 2
                "切片" -> 3
                "素材" -> 4
                else -> return null // "未知 #N" 没有目录信息，无法反查
            }
        val catalog = MvMusicCatalog.fromSyncCode(code) ?: return null
        // 与 musicItemFromCatalogIndex 同一查找表；只接受解析成功的真实条目
        return libraryIndex.itemAt(catalog, index)
    }

    /** 播放明细并集导入（按 timestamp + songKey 去重），返回新增条数。 */
    fun importPlaybackHistoryMerge(records: List<PlaybackRecord>): Int {
        if (records.isEmpty()) return 0
        val old = _playbackHistory.value
        val seen = old.map { "${it.timestamp}|${it.songKey ?: it.item.stableKey()}" }.toHashSet()
        val added = records.filter {
            seen.add("${it.timestamp}|${it.songKey ?: it.item.stableKey()}")
        }
        if (added.isEmpty()) return 0
        _playbackHistory.value = (old + added).sortedByDescending { it.timestamp }.take(20000)
        savePlaybackHistory(force = true)
        updateStatistics()
        recomputeHistoryAvailableDates()
        updateHistoryStats()
        return added.size
    }

    /** 听歌时长并集导入（同一天取较大值），返回合并后的天数。 */
    fun importListeningHistoryMerge(map: Map<String, Long>): Int {
        if (map.isEmpty()) return 0
        val merged = _listeningHistory.value.toMutableMap()
        map.forEach { (day, ms) ->
            val prev = merged[day] ?: 0L
            if (ms > prev) merged[day] = ms
        }
        _listeningHistory.value = merged
        saveListeningHistory(force = true)
        updateStatistics()
        return merged.size
    }

    private fun loadFmHistory() {
        fmHistoryJob?.cancel()
        fmHistoryJob = scope.launch(Dispatchers.IO) {
            try {
                val file = File(app.filesDir, "fm_history_v1.json")
                if (file.exists()) {
                    val json = file.readText()
                    val type = object : TypeToken<List<MusicItem>>() {}.type
                    val list = AppJson.gson.fromJson<List<MusicItem>>(json, type)
                    _fmHistoryList.value = list
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                fmHistoryLoadedOnce = true
            }
        }
    }

    fun ensureFmHistoryLoaded(force: Boolean = false) {
        if (!force && fmHistoryLoadedOnce) return
        if (fmHistoryJob?.isActive == true) return
        loadFmHistory()
    }

    fun addFmHistory(item: MusicItem) {
        val currentList = _fmHistoryList.value.toMutableList()
        // Remove existing if present to move to top
        val existing = currentList.find { it.title == item.title && it.artist == item.artist }
        if (existing != null) {
            currentList.remove(existing)
        }
        currentList.add(0, item)
        // Limit to 50
        if (currentList.size > 50) {
            currentList.removeAt(currentList.size - 1)
        }
        _fmHistoryList.value = currentList

        scope.launch(Dispatchers.IO) {
            try {
                val file = File(app.filesDir, "fm_history_v1.json")
                val json = AppJson.gson.toJson(currentList)
                file.writeText(json)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun markHistoryLoaded(loaded: Boolean) {
        listeningHistoryLoadedOnce = loaded
        playbackHistoryLoadedOnce = loaded
        _playbackHistoryLoaded.value = loaded
    }

    fun resetAccountProjection(loaded: Boolean) {
        _listeningHistory.value = emptyMap()
        _playbackHistory.value = emptyList()
        _dailyPlayCounts.value = emptyMap()
        markHistoryLoaded(loaded)
    }

    fun refreshAfterImport() {
        refreshHistoryProjections(persist = false)
        markHistoryLoaded(true)
    }

    /**
     * 2026-12-15：云端换源（换域名/换路径）后，事件表里的 `cover` / `playUrl` 还是
     * 播放当时的旧链接 —— 历史页拿旧链接去加载就 404 / 一直转圈。这里按「标题+歌手」
     * 把曲库当前值同步进事件表：只改内存事件 + 刷新投影，**不写盘**（新的封面链接
     * 是派生值，下次任何一次真正的持久化都会带出去；这里不制造额外写入）。
     *
     * 歌手匹配口径：完全相等；或一边带多个歌手（`Hanser / 某某`）时以它开头且后面
     * 紧跟分隔符 —— 避免「Hanser」误配到「HanserX」。
     */
    fun syncMetadataWithLibrary(libraryItems: List<MusicItem>) {
        if (libraryItems.isEmpty()) return
        val byTitle = HashMap<String, MutableList<MusicItem>>()
        for (item in libraryItems) {
            val title = item.title?.trim().orEmpty()
            if (title.isEmpty()) continue
            byTitle.getOrPut(title) { ArrayList() }.add(item)
        }
        val events = playEventStore.events.value
        var changed = false
        val updated = ArrayList<com.sennagiapp.mgaide.data.history.PlayEventEntity>(events.size)
        for (e in events) {
            val title = e.title.trim()
            val artist = e.artist.trim()
            val candidate =
                if (title.isNotEmpty() && artist.isNotEmpty()) {
                    byTitle[title]?.firstOrNull { it.artist?.let { a -> matchHistoryArtist(artist, a) } == true }
                } else null
            if (candidate == null) {
                updated.add(e)
                continue
            }
            val cover = candidate.cover?.trim().orEmpty()
            if (cover.isNotEmpty() && cover != e.cover) {
                updated.add(e.copy(cover = cover))
                changed = true
            } else {
                updated.add(e)
            }
        }
        if (!changed) return
        playEventStore.replaceInMemory(updated)
        refreshHistoryProjections(persist = false)
    }

    fun flushOnOwnerCleared() {
        if (isHistoryFileOwner()) {
            val filesDir = app.filesDir
            val playbackSnapshot = _playbackHistory.value.toList()
            val listeningSnapshot = _listeningHistory.value.toMap()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                localHistoryFileMutex.withLock {
                    HistorySnapshotWriter.write(
                        filesDir = filesDir,
                        playbackJson = AppJson.gson.toJson(playbackSnapshot),
                        listeningJson = AppJson.gson.toJson(listeningSnapshot)
                    )
                }
            }
        } else {
            android.util.Log.i("MgaideHistory", "onCleared 跳过历史落盘：非属主实例")
        }

    }

    val allRecords: List<PlaybackRecord> get() = _playbackHistory.value
}
