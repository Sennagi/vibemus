package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.PlaybackRecord
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** 听歌记录页的四种时间视图（日 / 周 / 月 / 年）。MGAide 里嵌在 MusicViewModel 内，VibeMus 提为顶层。 */
enum class MvHistoryViewMode {
    DAY, WEEK, MONTH, YEAR
}

/** 听歌记录页某一视图下的汇总（次数 / 时长 / 时段分布 / 单曲榜 / 周柱状 / 月格）。 */
data class MvExtendedHistoryStats(
    val totalDurationMs: Long = 0,
    val totalPlayCount: Int = 0,
    val totalPlayCountAll: Int = 0,
    val timeDistribution: Map<String, Int> = emptyMap(),
    val topSongs: List<Pair<MusicItem, Int>> = emptyList(), // Song -> Count
    val mostPlayedSong: Pair<MusicItem, Int>? = null,
    val dailyDurations: Map<java.time.DayOfWeek, Float> = emptyMap(), // For Week View Bar Chart (Hours)
    val monthlyTopSongs: Map<java.time.Month, Pair<MusicItem, Int>> = emptyMap(), // For Year View Grid
    val songPlayCounts: Map<String, Int> = emptyMap(),
)

typealias MvPlaybackRecord = PlaybackRecord

/** 全时段听歌统计（「听歌统计」总览卡用）。 */
data class MvListeningStatistics(
    val totalDurationMs: Long = 0,
    val totalSongsPlayed: Int = 0,
    val totalUniqueSongs: Int = 0,
    val timeDistribution: Map<String, Int> = emptyMap(), // "Morning" -> Count
    val songPlayCounts: Map<String, Int> = emptyMap(), // "index" or "stableKey" -> Count
)

/** 本月听歌摘要（「我的」页本月卡片用）。 */
data class MvMonthListeningSummary(
    val durationMs: Long = 0,
    val playCount: Int = 0,
)

internal fun parseHistoryDateKeyOrNull(key: String): java.time.LocalDate? {
    return runCatching { java.time.LocalDate.parse(key) }.getOrNull()
}

internal fun computeHistoryStatsForDate(
    mode: MvHistoryViewMode,
    date: java.time.LocalDate,
    history: List<MvPlaybackRecord>,
    durationMap: Map<String, Long>,
    /** 每日播放次数账本（[_dailyPlayCounts]）：明细有 5000 条上限，总次数靠它补齐 */
    dailyPlayCounts: Map<String, Int>,
): MvExtendedHistoryStats {
    val zoneId = ZoneId.systemDefault()

    // 当前视图覆盖的日期区间：时长与次数共用一份，四种模式的边界只在这里算一次
    val range: ClosedRange<java.time.LocalDate> = when (mode) {
        MvHistoryViewMode.DAY -> date..date
        MvHistoryViewMode.WEEK -> {
            val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
            date.with(fieldISO, 1)..date.with(fieldISO, 7)
        }
        MvHistoryViewMode.MONTH -> {
            val start = date.withDayOfMonth(1)
            start..start.plusMonths(1).minusDays(1)
        }
        MvHistoryViewMode.YEAR -> {
            val start = date.withDayOfYear(1)
            start..start.plusYears(1).minusDays(1)
        }
    }

    val filteredRecords = history.asSequence()
        .filter { record ->
            val recordDate = Instant.ofEpochMilli(record.timestamp).atZone(zoneId).toLocalDate()
            when (mode) {
                MvHistoryViewMode.DAY -> recordDate == date
                MvHistoryViewMode.WEEK ->
                    !recordDate.isBefore(range.start) && !recordDate.isAfter(range.endInclusive)
                MvHistoryViewMode.MONTH -> recordDate.year == date.year && recordDate.month == date.month
                MvHistoryViewMode.YEAR -> recordDate.year == date.year
            }
        }.toList()

    // ⚠️ 次数不能直接数明细：明细只保留最近 5000 条，数出来封顶 5000
    //（2026-10-27 用户反馈"年视图下的总听歌次数好像限定死5000首了"）。
    // 取「账本合计」与「明细条数」的较大者 —— 账本还没建立（旧版本升级的第一次、
    // 换设备还没同步回来）时自动回落到明细，任何情况下都不会比改动前更少。
    val ledgerPlayCount = sumDailyPlayCounts(dailyPlayCounts, range)
    val playCount = resolveHistoryPlayCount(filteredRecords.size, ledgerPlayCount)
    val totalPlayCountAll = playCount

    val totalDurationMs = durationMap.asSequence()
        .mapNotNull { (k, v) -> parseHistoryDateKeyOrNull(k)?.let { d -> d to v } }
        .filter { (d, _) -> d in range }
        .sumOf { it.second }
    val totalPlayCount = playCount

    val timeDistribution = filteredRecords.groupBy {
        val hour = Instant.ofEpochMilli(it.timestamp).atZone(zoneId).hour
        when (hour) {
            in 0..5 -> "凌晨"
            in 6..11 -> "上午"
            in 12..17 -> "下午"
            else -> "晚上"
        }
    }.mapValues { it.value.size }

    val rawSongCounts = filteredRecords.groupBy { it.item.identityKey() }
        .mapValues { it.value.size }

    // 单曲榜只收歌名与歌手都齐全的曲目（2026-12-16 用户「所有统计页我还是能看到有歌名未知或者
    // 作者名未知的歌曲」）：缺失的条目界面只能显示「未知」，不进今日听得最多 / 周月年单曲榜 / 月份格。
    // 汇总数字（次数/时长/时段分布/不同歌曲）仍按全量 filteredRecords 计算，不缩水。
    val rankedRecords = filteredRecords.filter { it.item.hasCompleteMeta() }

    val songCounts = rankedRecords.groupBy { it.item.identityKey() }
        .mapValues { entry ->
            entry.value.first().item to entry.value.size
        }
        .values
        .sortedByDescending { it.second }

    val topSongs = songCounts.take(if (mode == MvHistoryViewMode.YEAR) 10 else 3)
    val mostPlayedSong = songCounts.firstOrNull()

    val dailyDurations = if (mode == MvHistoryViewMode.WEEK) {
        val fieldISO = java.time.temporal.WeekFields.of(Locale.getDefault()).dayOfWeek()
        val startOfWeek = date.with(fieldISO, 1)
        val endOfWeek = date.with(fieldISO, 7)

        val mapByDate = durationMap.asSequence()
            .mapNotNull { (k, v) -> parseHistoryDateKeyOrNull(k)?.let { d -> d to v } }
            .filter { (d, _) -> !d.isBefore(startOfWeek) && !d.isAfter(endOfWeek) }
            .toMap()

        java.time.DayOfWeek.values().associateWith { day ->
            val diff = (day.value - startOfWeek.dayOfWeek.value + 7) % 7
            val dayDate = startOfWeek.plusDays(diff.toLong())
            val mapMs = mapByDate[dayDate] ?: 0L
            (mapMs.toFloat() / 3600000f)
        }
    } else emptyMap()

    val monthlyTopSongs = if (mode == MvHistoryViewMode.YEAR) {
        rankedRecords
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zoneId).month }
            .mapNotNull { (month, records) ->
                val top = records
                    .groupBy { it.item.identityKey() }
                    .maxByOrNull { it.value.size }
                    ?.value
                    ?.let { list -> list.first().item to list.size }
                top?.let { month to it }
            }
            .toMap()
    } else emptyMap()

    return MvExtendedHistoryStats(
        totalDurationMs = totalDurationMs,
        totalPlayCount = totalPlayCount,
        totalPlayCountAll = totalPlayCountAll,
        timeDistribution = timeDistribution,
        topSongs = topSongs,
        mostPlayedSong = mostPlayedSong,
        dailyDurations = dailyDurations,
        monthlyTopSongs = monthlyTopSongs,
        songPlayCounts = rawSongCounts
    )
}


/**
 * 每日播放次数账本的区间求和（纯函数，单测锁口径）。
 *
 * [counts] 的键是 `yyyy-MM-dd`（本地时区，与 listening_history.json 同一口径），
 * [range] 为 null 表示"全部时间"。解析不了的键直接跳过（历史脏数据不参与统计）。
 */
internal fun sumDailyPlayCounts(
    counts: Map<String, Int>,
    range: ClosedRange<java.time.LocalDate>?,
): Int {
    if (counts.isEmpty()) return 0
    if (range == null) return counts.values.sum()
    return counts.entries.sumOf { (key, value) ->
        val date = runCatching { java.time.LocalDate.parse(key) }.getOrNull()
        if (date != null && date in range) value else 0
    }
}

/**
 * "总听歌次数"的统一口径。
 *
 * 明细（playbackHistory.json）只保留最近 5000 条，直接数明细会封顶 5000；
 * 次数账本按天累计、不截断。取两者的较大者：
 * - 账本正常：账本更大，累计次数正确越过 5000；
 * - 账本缺失（旧版本升级后的第一次、换设备还没同步回来）：回落到明细条数，不会显示成 0。
 */
internal fun resolveHistoryPlayCount(recordCount: Int, ledgerCount: Int): Int =
    maxOf(recordCount, ledgerCount)
