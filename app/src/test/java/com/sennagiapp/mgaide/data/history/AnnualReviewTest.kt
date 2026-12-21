package com.sennagiapp.mgaide.data.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 年度总结聚合规则（[AnnualReview]）。
 *
 * 2026-12-06 做年度总结时抽出来的纯函数。要锁住的是**口径**：
 * 时长含兜底伪事件、次数不含、跨天按开始时间归属、连续天数怎么算。
 * 这些一旦和「历史页」对不上，用户会看到两处数字互相矛盾。
 */
class AnnualReviewTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    /** 在指定年月日时分造一条事件 */
    private fun event(
        date: LocalDate,
        hour: Int = 12,
        minute: Int = 0,
        songKey: String = "k1",
        title: String = "歌1",
        artist: String = "歌手1",
        tag: String = "专辑1",
        cover: String = "",
        ms: Long = 60_000L,
        deviceId: String = "dev-a",
        reason: String = "completed",
    ): PlayEventEntity {
        val ts = LocalDateTime.of(date, java.time.LocalTime.of(hour, minute))
            .atZone(zone).toInstant().toEpochMilli()
        return PlayEventEntity(
            id = "$ts|$songKey",
            ts = ts,
            songKey = songKey,
            msListened = ms,
            reasonEnd = reason,
            title = title,
            artist = artist,
            cover = cover,
            tag = tag,
            playUrl = "",
            deviceId = deviceId,
            updatedAt = ts,
        )
    }

    @Test
    fun `空数据时 hasData 为 false 且各项归零`() {
        val s = AnnualReview.summarize(emptyList(), year = 2026, zone = zone)
        assertFalse(s.hasData)
        assertEquals(0L, s.totalMs)
        assertEquals(0, s.totalPlays)
        assertEquals(0, s.activeDays)
        assertEquals(0, s.longestStreak)
        assertNull(s.topSong)
        assertTrue(s.topArtists.isEmpty())
    }

    @Test
    fun `只统计目标年份的事件`() {
        val events = listOf(
            event(LocalDate.of(2025, 12, 31), ms = 600_000L),
            event(LocalDate.of(2026, 1, 1), ms = 300_000L),
            event(LocalDate.of(2027, 1, 1), ms = 900_000L),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(300_000L, s.totalMs)
        assertEquals(1, s.activeDays)
    }

    @Test
    fun `时长含兜底伪事件但次数不含`() {
        val date = LocalDate.of(2026, 3, 1)
        val events = listOf(
            event(date, songKey = "k1", ms = 120_000L),
            // 兜底伪事件：tag = sync_backfill
            event(date, songKey = "backfill-1", tag = "sync_backfill", ms = 300_000L),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        // 时长两边都算
        assertEquals(420_000L, s.totalMs)
        // 次数只数真实播放
        assertEquals(1, s.totalPlays)
    }

    @Test
    fun `短于 COUNT_MIN_MS 的会话计时长不计次数`() {
        val date = LocalDate.of(2026, 3, 2)
        val events = listOf(
            event(date, songKey = "k1", ms = 5_000L),   // 不足 10s
            event(date, songKey = "k2", ms = 15_000L),  // 够 10s
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(20_000L, s.totalMs)
        assertEquals(1, s.totalPlays)
    }

    @Test
    fun `年度单曲按时长排序`() {
        val date = LocalDate.of(2026, 4, 1)
        val events = listOf(
            event(date, songKey = "a", title = "歌A", ms = 100_000L),
            event(date.plusDays(1), songKey = "b", title = "歌B", ms = 400_000L),
            event(date.plusDays(2), songKey = "b", title = "歌B", ms = 200_000L),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals("歌B", s.topSong?.name)
        assertEquals(600_000L, s.topSong?.msListened)
        assertEquals(2, s.topSong?.playCount)
    }

    @Test
    fun `最长连续天数跨越断档重新计数`() {
        val base = LocalDate.of(2026, 5, 1)
        val events = listOf(
            event(base),
            event(base.plusDays(1)),
            event(base.plusDays(2)),
            // 断 2 天
            event(base.plusDays(5)),
            event(base.plusDays(6)),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(5, s.activeDays)
        assertEquals(3, s.longestStreak)
    }

    @Test
    fun `月度与时段分布按本地时区落桶`() {
        val events = listOf(
            event(LocalDate.of(2026, 1, 15), hour = 23, ms = 100_000L),
            event(LocalDate.of(2026, 1, 16), hour = 2, ms = 200_000L),
            event(LocalDate.of(2026, 7, 1), hour = 14, ms = 300_000L),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(300_000L, s.months.months[0])   // 1 月两条合计
        assertEquals(300_000L, s.months.months[6])   // 7 月
        // 1 月与 7 月并列 300k，peakMonthIndex 取首个最大值（1 月 → 下标 0）
        assertEquals(0, s.months.peakMonthIndex)
        assertEquals(300_000L, s.months.peakMonthMs)
        assertEquals(100_000L, s.hours[23])
        assertEquals(200_000L, s.hours[2])
        assertEquals(300_000L, s.hours[14])
        // 深夜（0-5 点）占比 = 200k / 600k
        assertEquals(200_000f / 600_000f, s.nightRatio, 0.0001f)
    }

    @Test
    fun `设备分布按时长降序并计算占比`() {
        val date = LocalDate.of(2026, 6, 1)
        val events = listOf(
            event(date, deviceId = "phone", ms = 100_000L),
            event(date, songKey = "k2", deviceId = "tablet", ms = 300_000L),
        )
        val names = mapOf(
            "phone" to ("我的手机" to "phone"),
            "tablet" to ("我的平板" to "tablet"),
        )
        val s = AnnualReview.summarize(events, year = 2026, deviceNames = names, zone = zone)
        assertEquals(2, s.devices.size)
        assertEquals("我的平板", s.devices[0].deviceName)
        assertEquals("tablet", s.devices[0].deviceKind)
        assertEquals(0.75f, s.devices[0].ratio, 0.001f)
        assertEquals("我的手机", s.devices[1].deviceName)
        assertEquals(0.25f, s.devices[1].ratio, 0.001f)
    }

    @Test
    fun `未知设备回落为未知来源`() {
        val events = listOf(event(LocalDate.of(2026, 6, 1), deviceId = "", ms = 100_000L))
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals("未知来源", s.devices[0].deviceName)
    }

    @Test
    fun `可用年份去重并升序`() {
        val events = listOf(
            event(LocalDate.of(2026, 6, 1)),
            event(LocalDate.of(2024, 6, 1)),
            event(LocalDate.of(2026, 8, 1)),
        )
        assertEquals(listOf(2024, 2026), AnnualReview.availableYears(events, zone))
    }

    @Test
    fun `不同曲目与歌手分别计数`() {
        val date = LocalDate.of(2026, 9, 1)
        val events = listOf(
            event(date, songKey = "a", artist = "甲"),
            event(date, songKey = "b", artist = "甲"),
            event(date, songKey = "c", artist = "乙"),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(3, s.distinctSongs)
        assertEquals(2, s.distinctArtists)
        // 歌手甲时长更高，排第一
        assertEquals("甲", s.topArtists[0].name)
    }

    @Test
    fun `歌名或歌手缺失的条目不进年度曲目榜与歌手榜`() {
        val date = LocalDate.of(2026, 9, 2)
        val events = listOf(
            event(date, songKey = "ok", title = "好歌", artist = "好歌手", ms = 60_000L),
            // 歌名缺失：播放 5 次也不该顶掉好歌
            event(date, songKey = "no-title", title = "", artist = "某歌手", ms = 600_000L),
            event(date, songKey = "no-title", title = "", artist = "某歌手", ms = 600_000L),
            // 歌手缺失
            event(date, songKey = "no-artist", title = "某歌", artist = " ", ms = 600_000L),
        )
        val s = AnnualReview.summarize(events, year = 2026, zone = zone)
        assertEquals(listOf("好歌"), s.topSongs.map { it.name })
        assertEquals(listOf("好歌手"), s.topArtists.map { it.name })
        assertEquals("好歌", s.topSong?.name)
        // 汇总数字不受过滤影响：4 条真实播放照常计入
        assertEquals(4, s.totalPlays)
    }
}
