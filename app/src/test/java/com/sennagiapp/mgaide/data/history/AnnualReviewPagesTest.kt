package com.sennagiapp.mgaide.data.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * 2026-12-06 年度总结版式改版新增的纯函数：
 * 前十曲目 / 全史初遇日 / 收听时段 / 四季占比。
 */
class AnnualReviewPagesTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun ts(month: Int, day: Int, hour: Int): Long =
        java.time.LocalDateTime.of(2026, month, day, hour, 0)
            .atZone(zone).toInstant().toEpochMilli()

    private fun event(
        ts: Long,
        songKey: String,
        title: String,
        ms: Long,
        artist: String = "歌手",
    ) = PlayEventEntity(
        id = PlayEventStore.eventId(ts, songKey),
        ts = ts,
        songKey = songKey,
        msListened = ms,
        reasonEnd = "synced",
        title = title,
        artist = artist,
        cover = "",
        tag = "",
        playUrl = "https://example.com/a.mp3",
        deviceId = "",
        updatedAt = ts,
    )

    // ── 前十曲目 ──

    @Test
    fun `topSongs 取前十且按时长降序`() {
        val events = (1..12).map { i ->
            event(ts(3, i, 10), "song:$i", "歌$i", (12 - i) * 60_000L)
        }
        val s = AnnualReview.summarize(events, 2026, emptyMap(), zone, "local")
        assertEquals(10, s.topSongs.size)
        assertEquals("歌1", s.topSongs.first().name)
        // 降序：第 10 名的时长比第 1 名短
        assertTrue(s.topSongs.first().msListened > s.topSongs.last().msListened)
        // topSong 与 topSongs[0] 一致
        assertEquals(s.topSong?.songKey, s.topSongs.first().songKey)
    }

    /**
     * 2026-12-06 用户「前十排行顺序是错的，你要不直接调用听歌记录页里年视图里的
     * 本年单曲的数据」—— 年视图按**播放次数**排，年度总结原来按时长排，两处名次对不上。
     */
    @Test
    fun `排行按播放次数优先而不是时长`() {
        val events = listOf(
            // 短歌但听得多：5 次 × 1 分钟
            event(ts(3, 1, 10), "song:often", "常听的短歌", 60_000L),
            event(ts(3, 2, 10), "song:often", "常听的短歌", 60_000L),
            event(ts(3, 3, 10), "song:often", "常听的短歌", 60_000L),
            event(ts(3, 4, 10), "song:often", "常听的短歌", 60_000L),
            event(ts(3, 5, 10), "song:often", "常听的短歌", 60_000L),
            // 长歌但只听 1 次：总时长更长
            event(ts(3, 6, 10), "song:long", "只听一次的长歌", 600_000L),
        )
        val s = AnnualReview.summarize(events, 2026, emptyMap(), zone, "local")
        // 次数多的一定排在时长多的前面（年视图口径）
        assertEquals("song:often", s.topSongs.first().songKey)
        assertEquals(5, s.topSongs.first().playCount)
        assertEquals("song:long", s.topSongs[1].songKey)
    }

    @Test
    fun `不足十首时只出实际数量`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L),
            event(ts(3, 2, 10), "song:b", "歌B", 120_000L),
        )
        val s = AnnualReview.summarize(events, 2026, emptyMap(), zone, "local")
        assertEquals(2, s.topSongs.size)
    }

    // ── 初遇日 ──

    @Test
    fun `初遇日取全部历史最早一条`() {
        val events = listOf(
            event(ts(6, 1, 10), "song:x", "歌X", 60_000L),
            // 2025 年的一条，更早
            event(ts(1, 15, 10), "song:y", "歌Y", 60_000L).let { e ->
                val old = java.time.LocalDateTime.of(2025, 3, 10, 8, 0)
                    .atZone(zone).toInstant().toEpochMilli()
                e.copy(ts = old, id = "old", updatedAt = old)
            },
        )
        val got = AnnualReview.firstEverTs(events)
        val date = java.time.Instant.ofEpochMilli(got).atZone(zone).toLocalDate()
        assertEquals(java.time.LocalDate.of(2025, 3, 10), date)
    }

    @Test
    fun `无事件时初遇日为 0`() {
        assertEquals(0L, AnnualReview.firstEverTs(emptyList()))
    }

    // ── 收听时段 ──

    @Test
    fun `凌晨峰值`() {
        val hours = List(24) { if (it in 0..5) 100L else 10L }
        val (period, share) = AnnualReview.peakPeriod(hours)
        assertEquals(AnnualReview.Period.DAWN, period)
        assertEquals(600f / 780f, share, 0.001f)
    }

    @Test
    fun `夜晚峰值`() {
        val hours = List(24) { if (it in 18..23) 200L else 0L }
        val (period, _) = AnnualReview.peakPeriod(hours)
        assertEquals(AnnualReview.Period.EVENING, period)
    }

    @Test
    fun `无时长时段回落 AFTERNOON 且占比为 0`() {
        val (period, share) = AnnualReview.peakPeriod(List(24) { 0L })
        assertEquals(AnnualReview.Period.AFTERNOON, period)
        assertEquals(0f, share, 0.0001f)
    }

    // ── 四季 ──

    @Test
    fun `四季占比合计为 1`() {
        // 1 月（冬）+ 4 月（春）+ 7 月（夏）+ 10 月（秋）
        val months = MutableList(12) { 0L }
        months[0] = 300L; months[3] = 300L; months[6] = 200L; months[9] = 200L
        val shares = AnnualReview.seasonShares(months)
        assertEquals(0.3f, shares[0], 0.001f) // 春
        assertEquals(0.2f, shares[1], 0.001f) // 夏
        assertEquals(0.2f, shares[2], 0.001f) // 秋
        assertEquals(0.3f, shares[3], 0.001f) // 冬
        assertEquals(1f, shares.sum(), 0.001f)
    }

    @Test
    fun `全零月份四季全 0`() {
        assertEquals(listOf(0f, 0f, 0f, 0f), AnnualReview.seasonShares(List(12) { 0L }))
    }

    // ── 年历画廊 ──

    @Test
    fun `年历网格是 12 行 31 列 且越界日为 null`() {
        val days = listOf(
            AnnualReview.CalendarDay(java.time.LocalDate.of(2026, 1, 1), 60_000L),
            AnnualReview.CalendarDay(java.time.LocalDate.of(2026, 2, 28), 120_000L),
        )
        val grid = AnnualReview.calendarGrid(2026, days)
        assertEquals(12, grid.size)
        assertEquals(31, grid[0].size)
        // 1 月 1 日有记录
        assertEquals(java.time.LocalDate.of(2026, 1, 1), grid[0][0].date)
        assertEquals(60_000L, grid[0][0].msListened)
        // 2 月只有 28 天，29/30/31 必须是 null
        assertEquals(null, grid[1][28].date)
        assertEquals(null, grid[1][29].date)
        assertEquals(null, grid[1][30].date)
        // 2 月 28 日有记录
        assertEquals(java.time.LocalDate.of(2026, 2, 28), grid[1][27].date)
    }

    @Test
    fun `单日峰值取时长最大那天`() {
        val days = listOf(
            AnnualReview.CalendarDay(java.time.LocalDate.of(2026, 3, 1), 10_000L),
            AnnualReview.CalendarDay(java.time.LocalDate.of(2026, 7, 14), 99_000L),
            AnnualReview.CalendarDay(java.time.LocalDate.of(2026, 12, 31), 50_000L),
        )
        val peak = AnnualReview.peakDay(days)
        assertEquals(java.time.LocalDate.of(2026, 7, 14), peak?.date)
        assertEquals(99_000L, peak?.msListened)
        assertEquals(null, AnnualReview.peakDay(emptyList()))
    }

    // ── 2026-12-06 「多用图片」：可视素材派生 ──

    /** 带封面的测试事件（上面那个 event 固定 cover=""，这里单独造）。 */
    private fun eventWithCover(
        ts: Long,
        songKey: String,
        artist: String,
        cover: String,
        ms: Long,
    ) = PlayEventEntity(
        id = PlayEventStore.eventId(ts, songKey),
        ts = ts,
        songKey = songKey,
        msListened = ms,
        reasonEnd = "synced",
        title = songKey,
        artist = artist,
        cover = cover,
        tag = "",
        playUrl = "https://example.com/a.mp3",
        deviceId = "",
        updatedAt = ts,
    )

    @Test
    fun `月度封面取该月时长最长的那张`() {
        val events = listOf(
            eventWithCover(ts(1, 5, 10), "a", "歌手甲", "cover-a", 30_000L),
            eventWithCover(ts(1, 20, 10), "b", "歌手乙", "cover-b", 90_000L),
            eventWithCover(ts(7, 3, 10), "c", "歌手丙", "cover-c", 10_000L),
            // 跨年事件不应进 2026 年的月度封面
            eventWithCover(
                java.time.LocalDateTime.of(2027, 1, 2, 10, 0).atZone(zone).toInstant().toEpochMilli(),
                "d", "歌手丁", "cover-d", 999_000L,
            ),
        )
        val covers = AnnualReview.monthlyCovers(events, 2026, zone)
        assertEquals(12, covers.size)
        assertEquals("cover-b", covers[0]) // 1 月取时长更长的 b
        assertEquals("cover-c", covers[6]) // 7 月
        assertEquals("", covers[11]) // 12 月没有
    }

    @Test
    fun `歌手头像取该歌手时长最长曲目的封面`() {
        val events = listOf(
            eventWithCover(ts(3, 1, 10), "a", "歌手甲", "cover-a1", 20_000L),
            eventWithCover(ts(3, 2, 10), "b", "歌手甲", "cover-a2", 80_000L),
            eventWithCover(ts(3, 3, 10), "c", "歌手乙", "cover-b1", 10_000L),
        )
        val map = AnnualReview.artistCovers(events, 2026, zone)
        assertEquals("cover-a2", map["歌手甲"])
        assertEquals("cover-b1", map["歌手乙"])
    }

    @Test
    fun `封面拼贴按时长降序且去重`() {
        val events = listOf(
            eventWithCover(ts(2, 1, 10), "a", "甲", "cover-a", 50_000L),
            // 同一张封面两次，应合并累加
            eventWithCover(ts(2, 2, 10), "b", "甲", "cover-a", 50_000L),
            eventWithCover(ts(2, 3, 10), "c", "乙", "cover-b", 30_000L),
            eventWithCover(ts(2, 4, 10), "d", "丙", "cover-c", 10_000L),
        )
        val mosaic = AnnualReview.coverMosaic(events, 2026, limit = 2, zone = zone)
        assertEquals(listOf("cover-a", "cover-b"), mosaic)
        // limit 生效
        assertEquals(3, AnnualReview.coverMosaic(events, 2026, limit = 12, zone = zone).size)
    }

    // ── 2026-12-16 设计稿复审新增的纯函数 ──

    @Test
    fun `daysTogether 按自然日差且以年末为界`() {
        // 2024-03-07 → 2026-12-20 应为 1018 天
        val first = java.time.LocalDate.of(2024, 3, 7)
        val today = java.time.LocalDate.of(2026, 12, 20)
        assertEquals(1018, AnnualReview.daysTogether(first, 2026, today))
        // 历史年份以该年 12-31 收口
        assertEquals(
            java.time.temporal.ChronoUnit.DAYS
                .between(first, java.time.LocalDate.of(2025, 12, 31)).toInt(),
            AnnualReview.daysTogether(first, 2025, today),
        )
        // 没有初遇日 / 初遇日在年末之后
        assertEquals(null, AnnualReview.daysTogether(null, 2026, today))
        assertEquals(0, AnnualReview.daysTogether(java.time.LocalDate.of(2027, 1, 1), 2026, today))
    }

    @Test
    fun `yearSpan 含首尾且过去年份以最后一条记录收口`() {
        val lastTs = java.time.LocalDateTime.of(2026, 12, 20, 10, 0)
            .atZone(zone).toInstant().toEpochMilli()
        val span = AnnualReview.yearSpan(2026, lastTs, java.time.LocalDate.of(2026, 12, 20), zone)
        assertEquals(java.time.LocalDate.of(2026, 1, 1), span.start)
        assertEquals(java.time.LocalDate.of(2026, 12, 20), span.end)
        assertEquals(354, span.days)
        // 无记录时用今天，且不越出年份
        val empty = AnnualReview.yearSpan(2025, 0L, java.time.LocalDate.of(2026, 12, 16), zone)
        assertEquals(java.time.LocalDate.of(2025, 12, 31), empty.end)
        assertEquals(365, empty.days)
    }
}
