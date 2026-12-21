package com.sennagiapp.mgaide.data.history

import com.sennagiapp.mgaide.data.sync.DeviceIdentity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 年度总结（2026-12-06 用户「现在帮我做一下年度总结」）。
 *
 * ## 为什么单独一个文件
 *
 * 数据源只有 [PlayEventStore.events] 一张表，但呈现要的东西跟「历史页」完全不同：
 * 历史页按时间倒序看单条，年度总结要的是**一组聚合结论**（总时长、天数、
 * 最爱的歌/歌手/专辑、月度分布、时段分布、设备分布）。
 * 把它抽成纯函数放在 data 层，一是能配单测（不碰 Compose、不碰 Context），
 * 二是将来 WebDAV 多设备汇总只要换掉输入的事件列表，结论就能直接重算。
 *
 * ## 口径（与历史页严格一致，避免两处数字对不上）
 *
 * - **时长**：所有 `msListened > 0` 的会话，含兜底伪事件（它承载的是真实时长，
 *   只是没有身份，见 [PlayEventStore.totalsByDevice] 注释）。
 * - **次数**：只数 `msListened >= COUNT_MIN_MS` 且非兜底伪事件的会话。
 * - **跨天归属**：按会话开始时间 `ts` 落在哪一天，整段记在那天（与
 *   `PlayEventStore.dayOf` 同口径）。
 * - **年度**：按本地时区判定，`ts` 落在 [year] 年内的事件才参与。
 */
object AnnualReview {

    /** 一年 12 个月的时长合计（ms），下标 0 = 1 月 */
    data class MonthBuckets(val months: List<Long>) {
        val peakMonthIndex: Int get() = months.indices.maxByOrNull { months[it] } ?: 0
        val peakMonthMs: Long get() = months.getOrElse(peakMonthIndex) { 0L }
    }

    /** 一个「最爱」条目（歌 / 歌手 / 专辑通用） */
    data class Favorite(
        /** 展示名（歌名 / 歌手名 / 专辑名） */
        val name: String,
        /** 副标题（歌 → 歌手；歌手/专辑 → 空） */
        val subtitle: String = "",
        /** 封面地址，可空 */
        val cover: String = "",
        val playCount: Int = 0,
        val msListened: Long = 0L,
        /** 用于回放/定位的曲目身份（只有「最爱单曲」有） */
        val songKey: String = "",
    )

    /** 一台设备的贡献 */
    data class DeviceShare(
        val deviceId: String,
        val deviceName: String,
        val deviceKind: String,
        val msListened: Long,
        val playCount: Int,
        /** 占总时长比例 0f..1f */
        val ratio: Float,
    )

    /** 一天是否听过歌（年历用） */
    data class CalendarDay(val date: LocalDate, val msListened: Long)

    /**
     * 年度总结的完整结论。
     *
     * 所有字段都保证可展示 —— 数据不足时是 0 / 空列表，[hasData] 为 false，
     * 呈现层据此决定是显示空态还是正文。
     */
    data class Summary(
        val year: Int,
        // ── 总量 ──────────────────────────────────────────────
        /** 总收听时长 ms */
        val totalMs: Long,
        /** 总播放次数（口径见类注释） */
        val totalPlays: Int,
        /** 有听歌记录的天数 */
        val activeDays: Int,
        /** 最长连续听歌天数 */
        val longestStreak: Int,
        /** 收录的不同曲目数 */
        val distinctSongs: Int,
        /** 收录的不同歌手数 */
        val distinctArtists: Int,
        // ── 最爱 ──────────────────────────────────────────────
        /** 最爱单曲（按时长排，次按时长） */
        val topSong: Favorite?,
        val topSongRunnerUps: List<Favorite>,
        /**
         * 年度前十单曲（按时长降序，含第 1 名；2026-12-06 用户「你的前十曲目是」）。
         * [topSong] / [topSongRunnerUps] 保持不动，供旧排版复用。
         */
        val topSongs: List<Favorite> = emptyList(),
        /** 最爱歌手 Top（按时长排，取前 5） */
        val topArtists: List<Favorite>,
        /**
         * 四季各自听得最久的曲目（下标 0 = 春 3–5 月、1 = 夏 6–8、2 = 秋 9–11、3 = 冬 12–2 月；
         * 该季无记录为 null）。年度总结四季页「春天 / 金玟岐《姗姗》是你最爱歌曲」版式用。
         */
        val seasonTopSongs: List<Favorite?> = emptyList(),
        // ── 分布 ──────────────────────────────────────────────
        val months: MonthBuckets,
        /** 24 个小时桶的时长分布，下标 = 小时 */
        val hours: List<Long>,
        /** 听歌年历（按日期升序，只含有记录的天） */
        val calendar: List<CalendarDay>,
        /** 设备贡献（按时长降序；空 deviceId 归为「未知来源」） */
        val devices: List<DeviceShare>,
        // ── 时间点 ────────────────────────────────────────────
        /** 全年第一条记录的时间戳 */
        val firstTs: Long,
        /** 全年最后一条记录的时间戳 */
        val lastTs: Long,
        /**
         * 深夜（0–5 点）收听占比 0f..1f。
         * 「深夜听歌」是年度报告里最能引发共鸣的一个维度，留下给文案使用。
         */
        val nightRatio: Float,
    ) {
        val hasData: Boolean get() = totalMs > 0L || totalPlays > 0

        /** 总时长（小时，保留一位小数由呈现层处理） */
        val totalHours: Float get() = totalMs / 3_600_000f
    }

    /**
     * 计算某一年的总结。
     *
     * @param events 全量播放事件（[PlayEventStore.events]）
     * @param year 目标年份；默认取**今天所在年**
     * @param deviceNames 设备 id → (展示名, 类型)。传空则设备名回落为 id 前 6 位，
     *   类型回落为 [DeviceIdentity.KIND_OTHER]。
     * @param localDeviceId 本机设备 id。空 deviceId 的事件归到它名下（判据与上传侧
     *   `DeviceOwnership` 一致：空来源只可能产生在本机）。传空则不归并，单列「未知来源」。
     * @param zone 时区，默认系统时区（与 `PlayEventStore.dayOf` 一致）
     */
    fun summarize(
        events: List<PlayEventEntity>,
        year: Int = LocalDate.now().year,
        deviceNames: Map<String, Pair<String, String>> = emptyMap(),
        zone: ZoneId = ZoneId.systemDefault(),
        localDeviceId: String = "",
    ): Summary {
        val yearStart = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val yearEnd = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()

        // 只保留本年度的事件。ts 是会话开始时间，跨年会话整段算在开始那年。
        val inYear = events.filter { it.ts >= yearStart && it.ts < yearEnd }

        var totalMs = 0L
        var totalPlays = 0
        val months = LongArray(12)
        val hours = LongArray(24)
        val dayMs = LinkedHashMap<LocalDate, Long>()
        val songMs = LinkedHashMap<String, Long>()
        val songPlays = LinkedHashMap<String, Int>()
        val songMeta = LinkedHashMap<String, PlayEventEntity>()
        val artistMs = LinkedHashMap<String, Long>()
        val artistPlays = LinkedHashMap<String, Int>()
        // 季节 → (songKey → 时长)，供四季页取「该季最爱的那首歌」
        val seasonSongMs = Array(4) { LinkedHashMap<String, Long>() }
        val seasonSongPlays = Array(4) { LinkedHashMap<String, Int>() }
        val deviceMs = LinkedHashMap<String, Long>()
        val devicePlays = LinkedHashMap<String, Int>()
        var firstTs = Long.MAX_VALUE
        var lastTs = Long.MIN_VALUE
        var nightMs = 0L

        for (e in inYear) {
            if (e.ts < firstTs) firstTs = e.ts
            if (e.ts > lastTs) lastTs = e.ts
            if (e.msListened <= 0L) continue

            val backfill = PlayEventStore.isBackfillEvent(e)
            val countsAsPlay = e.msListened >= PlayEventStore.COUNT_MIN_MS && !backfill
            val zoned = Instant.ofEpochMilli(e.ts).atZone(zone)
            val date = zoned.toLocalDate()
            val hour = zoned.hour

            // 总量：时长含兜底事件，次数只数真实播放
            totalMs += e.msListened
            if (countsAsPlay) totalPlays++

            // 月度 / 时段 / 年历
            months[date.monthValue - 1] += e.msListened
            // 时段分布：兜底伪事件的 ts 统一落在当天 12:00（只用于按天对账，不是真实收听时刻），
            // 把所有兜底时长堆进 12 点会把午后虚高成 64% —— 兜底不进时段统计。
            // 真实会话的时长从起播时刻起，按真实流逝摊到跨过的每个小时：
            // 长挂机会话（6 小时级）不再整段记在起播那一小时上。
            if (!backfill) {
                var remain = e.msListened
                var cursor = e.ts
                while (remain > 0L) {
                    val hz = Instant.ofEpochMilli(cursor).atZone(zone)
                    val nextHour = hz.truncatedTo(java.time.temporal.ChronoUnit.HOURS)
                        .plusHours(1).toInstant().toEpochMilli()
                    val take = minOf(remain, (nextHour - cursor).coerceAtLeast(1L))
                    hours[hz.hour] += take
                    remain -= take
                    cursor += take
                }
            }
            dayMs[date] = (dayMs[date] ?: 0L) + e.msListened
            if (hour <= 5) nightMs += e.msListened

            // 兜底伪事件没有可靠身份，不参与「最爱」排行与设备归属
            if (backfill) continue

            // 2026-12-16 用户「所有统计页我还是能看到有歌名未知或者作者名未知的歌曲」：
            // 歌名或歌手缺失的条目不进曲目榜与歌手榜（界面只能显示「未知曲目」「未知歌手」）。
            // 设备归属仍照常计入（时长/次数是真实发生的）。
            if (com.sennagiapp.mgaide.data.model.isCompleteSongMeta(e.title, e.artist)) {
                val songKey = e.songKey
                if (songKey.isNotBlank()) {
                    songMs[songKey] = (songMs[songKey] ?: 0L) + e.msListened
                    if (countsAsPlay) songPlays[songKey] = (songPlays[songKey] ?: 0) + 1
                    // 留一份有封面的快照（后写的覆盖前写的，只是为了拿到一张图）
                    if (e.cover.isNotBlank()) songMeta[songKey] = e
                    else if (songMeta[songKey] == null) songMeta[songKey] = e
                    // 四季：春 3–5 月 / 夏 6–8 / 秋 9–11 / 冬 12–2（与 seasonShares 同口径）
                    val seasonIdx = when (date.monthValue) {
                        in 3..5 -> 0
                        in 6..8 -> 1
                        in 9..11 -> 2
                        else -> 3
                    }
                    seasonSongMs[seasonIdx][songKey] = (seasonSongMs[seasonIdx][songKey] ?: 0L) + e.msListened
                    if (countsAsPlay) {
                        seasonSongPlays[seasonIdx][songKey] = (seasonSongPlays[seasonIdx][songKey] ?: 0) + 1
                    }
                }

                val artist = e.artist.trim()
                artistMs[artist] = (artistMs[artist] ?: 0L) + e.msListened
                if (countsAsPlay) artistPlays[artist] = (artistPlays[artist] ?: 0) + 1
            }

            // 设备归属：空 deviceId 归**本机**（2026-12-06）。判据与上传侧
            // `DeviceOwnership` 完全一致 —— 来源在导入时「只补空不覆盖」，只有本机采集
            // 才可能留空，所以空来源一定产生在本机。单列成「未知来源」会让榜上多一行
            // 0 分钟 0 次的噪声（老数据不足 1 分钟就这么显示），且分不清到底是谁听的。
            // 没传 localDeviceId 时保持旧行为（单列未知来源），方便存量调用方无感。
            val dev = e.deviceId.ifBlank { localDeviceId }
            deviceMs[dev] = (deviceMs[dev] ?: 0L) + e.msListened
            if (countsAsPlay) devicePlays[dev] = (devicePlays[dev] ?: 0) + 1
        }

        // ── 曲目排行：**按播放次数降序**（2026-12-06 用户「前十排行顺序是错的，
        // 你要不直接调用听歌记录页里年视图的本年单曲的数据」）。
        //
        // 年视图那边 `computeHistoryStatsForDate` 是 `groupBy(identityKey).sortedByDescending { size }`
        // —— 纯次数排序。这边原来按**时长**排，两处口径不同，同一个用户在前十里的名次
        // 就会对不上（时长榜偏爱长曲/循环单曲，次数榜才是「最常听」）。
        // 现在统一到次数优先、时长作平手裁决，与年视图对齐。
        // 兜底伪事件（unknown: 系列）本来就不进 songMs/songPlays 之外的排行，
        // 这里同样只数真实播放（countsAsPlay）。
        val songRanked: List<Pair<String, Int>> = songPlays.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenByDescending { songMs[it.key] ?: 0L })
            .map { it.key to it.value }
            // 一首都没数到次数（全是 <10s 的碎片）时回落按时长排，避免整页消失
            .ifEmpty {
                songMs.entries
                    .sortedByDescending { it.value }
                    .map { it.key to (songPlays[it.key] ?: 0) }
            }
        fun toFavorite(key: String): Favorite {
            val meta = songMeta[key]
            return Favorite(
                name = meta?.title?.takeIf { it.isNotBlank() } ?: "未知曲目",
                subtitle = meta?.artist?.takeIf { it.isNotBlank() }.orEmpty(),
                cover = meta?.cover.orEmpty(),
                playCount = songPlays[key] ?: 0,
                msListened = songMs[key] ?: 0L,
                songKey = key,
            )
        }
        val topSong = songRanked.firstOrNull()?.let { toFavorite(it.first) }
        val songRunnerUps = songRanked.drop(1).take(4).map { toFavorite(it.first) }
        val topSongs = songRanked.take(10).map { toFavorite(it.first) }

        val topArtists = artistMs.entries
            .sortedWith(compareByDescending<Map.Entry<String, Long>> { it.value }
                .thenByDescending { artistPlays[it.key] ?: 0 })
            .take(5)
            .map { (name, ms) ->
                Favorite(
                    name = name,
                    playCount = artistPlays[name] ?: 0,
                    msListened = ms,
                )
            }

        // 四季最爱的歌：每季按时长取第一名（与曲目榜口径一致：时长优先，次数作平手裁决）
        val seasonTopSongs = seasonSongMs.indices.map { s ->
            val plays = seasonSongPlays[s]
            seasonSongMs[s].entries
                .sortedWith(compareByDescending<Map.Entry<String, Long>> { it.value }
                    .thenByDescending { plays[it.key] ?: 0 })
                .firstOrNull()
                ?.let { toFavorite(it.key) }
        }

        // ── 连续天数 ──
        val sortedDays = dayMs.keys.sorted()
        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in sortedDays) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }

        // ── 设备贡献 ──
        val devices = deviceMs.entries
            // 时长与次数都为 0 的桶没有任何信息量，只会让榜上多出一行「未知来源 0 分钟 0 次」。
            // 0 时长事件通常是同步进来的空壳（老数据没带 deviceId 也没带时长），
            // 单独列出来既误导又占版面（2026-12-06 用户反馈）。
            .filter { (id, ms) -> ms > 0L || (devicePlays[id] ?: 0) > 0 }
            .sortedByDescending { it.value }
            .map { (id, ms) ->
                val (displayName, kind) = when {
                    id.isBlank() -> "未知来源" to DeviceIdentity.KIND_OTHER
                    deviceNames[id] != null -> deviceNames.getValue(id)
                    else -> id.take(6) to DeviceIdentity.KIND_OTHER
                }
                DeviceShare(
                    deviceId = id,
                    deviceName = displayName,
                    deviceKind = kind,
                    msListened = ms,
                    playCount = devicePlays[id] ?: 0,
                    ratio = if (totalMs > 0L) ms.toFloat() / totalMs else 0f,
                )
            }

        return Summary(
            year = year,
            totalMs = totalMs,
            totalPlays = totalPlays,
            activeDays = sortedDays.size,
            longestStreak = longest,
            distinctSongs = songMs.size,
            distinctArtists = artistMs.size,
            topSong = topSong,
            topSongRunnerUps = songRunnerUps,
            topSongs = topSongs,
            topArtists = topArtists,
            seasonTopSongs = seasonTopSongs,
            months = MonthBuckets(months.toList()),
            hours = hours.toList(),
            calendar = sortedDays.map { CalendarDay(it, dayMs.getValue(it)) },
            devices = devices,
            firstTs = if (firstTs == Long.MAX_VALUE) 0L else firstTs,
            lastTs = if (lastTs == Long.MIN_VALUE) 0L else lastTs,
            nightRatio = if (totalMs > 0L) nightMs.toFloat() / totalMs else 0f,
        )
    }

    /**
     * 可用于年度总结的年份列表（升序）。
     *
     * 呈现层拿它做年份切换：只列出**真的有记录**的年份，避免让用户翻到空年份。
     */
    fun availableYears(
        events: List<PlayEventEntity>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Int> {
        if (events.isEmpty()) return emptyList()
        val years = events.mapTo(sortedSetOf()) {
            Instant.ofEpochMilli(it.ts).atZone(zone).year
        }
        return years.toList()
    }

    /**
     * 一句话文案（呈现层直接展示，避免把「怎么描述」散落在 UI 里）。
     *
     * 2026-12-06 文案口径：不动用感叹号堆砌，只陈述事实，
     * 「你听过 X 小时」这种句式比「哇！你听了 X 小时！」更耐看。
     */
    fun headline(s: Summary): String {
        if (!s.hasData) return "${s.year} 年还没有收听记录"
        val hours = s.totalHours
        return when {
            hours >= 1f -> "${s.year} 年，你听了 ${hours.toInt()} 小时"
            else -> "${s.year} 年，你听了 ${(s.totalMs / 60_000L)} 分钟"
        }
    }

    /**
     * 抬头文案的**结构化**版本（供 UI 层套四语）：
     * 返回「单位 + 数值」二元组，由呈现层决定怎么拼句子。
     *
     * 保留 [headline] 是纯中文版本，方便日志与调试；真正上屏用这个。
     */
    fun headlineParts(s: Summary): Pair<String, Long> {
        val hours = s.totalHours
        return if (hours >= 1f) "hour" to hours.toInt().toLong()
        else "minute" to (s.totalMs / 60_000L)
    }

    // ── 2026-12-06 版式改版新增的纯函数（可单测）─────────────────────────

    /**
     * 「我们的初次相遇」：**全部历史数据**里最早的一条记录时间戳（不限年份）。
     * 0 = 一条记录都没有。副标题口径是「我们或许相遇得更早」——记录只会晚于真实相遇。
     */
    fun firstEverTs(events: List<PlayEventEntity>): Long =
        events.fold(Long.MAX_VALUE) { acc, e -> if (e.ts < acc) e.ts else acc }
            .let { if (it == Long.MAX_VALUE) 0L else it }

    // ── 2026-12-16 对照新版设计稿补的展示口径 ─────────────────────────────

    /**
     * 「已陪伴你 N 天」：初次相遇日 → [year] 年末（当年则算到 [today]）。
     * 与设计稿口径一致：2024-03-07 → 2026-12-20 = 1018 天（按自然日差，不含起点当天）。
     */
    fun daysTogether(
        firstMeet: LocalDate?,
        year: Int,
        today: LocalDate = LocalDate.now(),
    ): Int? {
        if (firstMeet == null) return null
        val end = if (year >= today.year) today else LocalDate.of(year, 12, 31)
        if (end <= firstMeet) return 0
        return java.time.temporal.ChronoUnit.DAYS.between(firstMeet, end).toInt()
    }

    /** 年度区间：1 月 1 日 → 该年最后一条记录的日期（当年则今天），含首尾。 */
    data class YearSpan(val start: LocalDate, val end: LocalDate, val days: Int)

    fun yearSpan(
        year: Int,
        lastTs: Long,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): YearSpan {
        val start = LocalDate.of(year, 1, 1)
        val endOfYear = LocalDate.of(year, 12, 31)
        val lastDate = if (lastTs > 0L) {
            Instant.ofEpochMilli(lastTs).atZone(zone).toLocalDate()
        } else today
        val end = lastDate.coerceAtMost(endOfYear).coerceAtLeast(start)
        val days = java.time.temporal.ChronoUnit.DAYS.between(start, end).toInt() + 1
        return YearSpan(start, end, days)
    }

    /** 收听时段（2026-12-06 用户「早中晚凌晨各配一个文案」） */
    enum class Period { DAWN, MORNING, AFTERNOON, EVENING }

    /**
     * 全年时长最集中的时段：0–5 凌晨 / 6–11 早晨 / 12–17 午后 / 18–23 夜晚。
     * 返回 (时段, 该时段占全年比例 0f..1f)；没有任何时长时返回 (AFTERNOON, 0f)。
     */
    fun peakPeriod(hours: List<Long>): Pair<Period, Float> {
        fun rangeMs(from: Int, to: Int) =
            hours.indices.filter { it in from..to }.sumOf { hours.getOrElse(it) { 0L } }
        val total = hours.sumOf { it }
        if (total <= 0L) return AnnualReview.Period.AFTERNOON to 0f
        val ranked = listOf(
            Period.DAWN to rangeMs(0, 5),
            Period.MORNING to rangeMs(6, 11),
            Period.AFTERNOON to rangeMs(12, 17),
            Period.EVENING to rangeMs(18, 23),
        ).sortedByDescending { it.second }
        val (period, ms) = ranked.first()
        return period to if (total > 0L) ms.toFloat() / total else 0f
    }

    /**
     * 四季时长（2026-12-06 用户「你的四季听歌足迹」）：春夏秋冬各占总比例。
     * 春 = 3–5 月，夏 = 6–8，秋 = 9–11，冬 = 12 + 1 + 2（跨年冬天）。
     */
    fun seasonShares(months: List<Long>): List<Float> {
        val total = months.sumOf { it }
        if (total <= 0L) return listOf(0f, 0f, 0f, 0f)
        fun seasonMs(idxs: List<Int>) = idxs.sumOf { months.getOrElse(it) { 0L } }.toFloat()
        val spring = seasonMs(listOf(2, 3, 4))
        val summer = seasonMs(listOf(5, 6, 7))
        val autumn = seasonMs(listOf(8, 9, 10))
        val winter = seasonMs(listOf(11, 0, 1))
        return listOf(spring, summer, autumn, winter).map { it / total }
    }

    // ── 2026-12-06 年度总结大改：年历画廊 / 单日峰值 ────────────────────

    /** 年历画廊里的一格。 */
    data class CalendarCell(
        val date: LocalDate?,
        val msListened: Long,
        /** 该日时长 / 全年单日峰值，0f..1f。空格子恒 0f。 */
        val ratio: Float,
    )

    /**
     * 把 [Summary.calendar] 铺成 12 行 × 31 列的固定网格（GitHub 贡献图同款），
     * 方便 UI 直接 forEachIndexed 渲染而不必处理「哪天是周几」。
     *
     * 为什么按月 × 日而不是周 × 七：年度报告里用户更关心「哪个月密集」，
     * 竖着看一列就是一个月的起伏，比 GitHub 那种周视图更贴合年度节奏。
     */
    fun calendarGrid(year: Int, days: List<CalendarDay>): List<List<CalendarCell>> {
        val byDate = days.associateBy { it.date }
        val peak = days.maxOfOrNull { it.msListened }?.coerceAtLeast(1L) ?: 1L
        return (1..12).map { m ->
            val month = java.time.YearMonth.of(year, m)
            (1..31).map { d ->
                if (d > month.lengthOfMonth()) {
                    CalendarCell(null, 0L, 0f)
                } else {
                    val date = LocalDate.of(year, m, d)
                    val ms = byDate[date]?.msListened ?: 0L
                    CalendarCell(date, ms, (ms.toFloat() / peak).coerceIn(0f, 1f))
                }
            }
        }
    }

    /**
     * 全年听得最多的那一天（2026-12-06「具体到那一天」叙事页）。
     *
     * 返回 null 表示没有任何记录。有记录但时长为 0（只有次数）时也会返回，
     * UI 侧再判断要不要展示时长。
     */
    fun peakDay(days: List<CalendarDay>): CalendarDay? =
        days.maxByOrNull { it.msListened }

    // ── 2026-12-06 排版改版：为「多用图片」补的可视素材 ──────────────────

    /**
     * 12 个月的**代表封面**（下标 0 = 1 月，空串 = 该月没有可用封面）。
     *
     * 取法：该月时长最长的曲目封面。月历/四季这类「按月」的版式直接铺图，
     * 比一排灰格子有信息量得多（参考 Apple Music Replay 每月一张卡）。
     *
     * 只依赖 [PlayEventEntity] 的 ts/cover/msListened，纯函数，可单测。
     */
    fun monthlyCovers(
        events: List<PlayEventEntity>,
        year: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<String> {
        val yearStart = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val yearEnd = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        // 月份 → (封面, 该封面对应的时长)；只保留时长最大的一张
        val bestMs = LongArray(12)
        val bestCover = arrayOfNulls<String>(12)
        for (e in events) {
            if (e.ts < yearStart || e.ts >= yearEnd) continue
            if (e.msListened <= 0L || e.cover.isBlank()) continue
            val m = Instant.ofEpochMilli(e.ts).atZone(zone).monthValue - 1
            if (e.msListened > bestMs[m]) {
                bestMs[m] = e.msListened
                bestCover[m] = e.cover
            }
        }
        return bestCover.map { it.orEmpty() }
    }

    /**
     * 歌手 → 头像图（该歌手时长最长曲目的封面，当作「歌手图」用）。
     *
     * 我们没有歌手写真数据，但专辑封面在听歌场景里就是歌手的视觉身份，
     * 所以 [Summary.topArtists] 的每一行都能配一张图。
     */
    fun artistCovers(events: List<PlayEventEntity>, year: Int, zone: ZoneId = ZoneId.systemDefault()): Map<String, String> {
        val yearStart = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val yearEnd = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val bestMs = LinkedHashMap<String, Long>()
        val bestCover = LinkedHashMap<String, String>()
        for (e in events) {
            if (e.ts < yearStart || e.ts >= yearEnd) continue
            if (e.msListened <= 0L || e.cover.isBlank()) continue
            val artist = e.artist.trim().ifBlank { "未知歌手" }
            val prev = bestMs[artist] ?: 0L
            if (e.msListened > prev) {
                bestMs[artist] = e.msListened
                bestCover[artist] = e.cover
            }
        }
        return bestCover
    }

    /**
     * 全年「封面拼贴」：按时长降序取前 [limit] 张不同封面。
     *
     * 给总量页 / 人格卡当背景拼贴用（Apple Music Replay 那种一整面专辑墙）。
     */
    fun coverMosaic(events: List<PlayEventEntity>, year: Int, limit: Int = 12, zone: ZoneId = ZoneId.systemDefault()): List<String> {
        val yearStart = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val yearEnd = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val msByCover = LinkedHashMap<String, Long>()
        for (e in events) {
            if (e.ts < yearStart || e.ts >= yearEnd) continue
            if (e.msListened <= 0L || e.cover.isBlank()) continue
            msByCover[e.cover] = (msByCover[e.cover] ?: 0L) + e.msListened
        }
        return msByCover.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }
}
