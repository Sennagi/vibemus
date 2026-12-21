package com.sennagiapp.mgaide.data.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

/**
 * 设备分布口径（2026-12-06 用户反馈：「平板还多了个未知来源 0 分钟 0 次」）。
 *
 * ① 时长与次数都为 0 的设备桶不出现在榜上；
 * ② 空 deviceId 的事件归**本机**（判据与上传侧 DeviceOwnership 一致：空来源只可能在
 *    本机产生），不再单列「未知来源」；
 * ③ 传空 localDeviceId 时保持旧行为（单列未知来源），存量调用方无感；
 * ④ 设备名按 deviceNames 解析，查不到才回落 id 前 6 位。
 */
class AnnualReviewDeviceTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val year = 2026
    private val local = "d5165075-local-tablet"

    private fun ts(month: Int, day: Int, hour: Int): Long =
        java.time.LocalDateTime.of(year, month, day, hour, 0)
            .atZone(zone).toInstant().toEpochMilli()

    private fun event(
        ts: Long,
        songKey: String,
        title: String,
        ms: Long,
        deviceId: String,
    ) = PlayEventEntity(
        id = PlayEventStore.eventId(ts, songKey),
        ts = ts,
        songKey = songKey,
        msListened = ms,
        reasonEnd = "synced",
        title = title,
        artist = "歌手",
        cover = "",
        tag = "",
        playUrl = "https://example.com/a.mp3",
        deviceId = deviceId,
        updatedAt = ts,
    )

    @Test
    fun `零时长零次数的设备桶被过滤`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, "dev-phone"),
            // 0 时长事件在遍历时就被 continue 掉，不会进任何桶
            event(ts(3, 1, 11), "song:b", "歌B", 0L, ""),
        )
        val s = AnnualReview.summarize(events, year, emptyMap(), zone, local)
        assertEquals(1, s.devices.size)
        assertEquals("dev-phone", s.devices.single().deviceId)
    }

    @Test
    fun `空来源归到本机名下`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, ""),
        )
        val names = mapOf(local to ("REDMI K Pad" to "tablet"))
        val s = AnnualReview.summarize(events, year, names, zone, local)
        assertEquals(1, s.devices.size)
        assertEquals(local, s.devices.single().deviceId)
        assertEquals("REDMI K Pad", s.devices.single().deviceName)
    }

    @Test
    fun `空来源与本机事件合并成一行`() {
        // 关键场景：本机既有带 id 的事件，也有老数据留下的空来源事件 ——
        // 分开算会在榜上出现两行，其中一行是「未知来源」
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, local),
            event(ts(3, 2, 10), "song:b", "歌B", 120_000L, ""),
        )
        val s = AnnualReview.summarize(events, year, emptyMap(), zone, local)
        assertEquals(1, s.devices.size)
        assertEquals(300_000L, s.devices.single().msListened)
    }

    @Test
    fun `不传本机 id 时保持旧行为单列未知来源`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, ""),
        )
        val s = AnnualReview.summarize(events, year, emptyMap(), zone)
        assertEquals(1, s.devices.size)
        assertEquals("", s.devices.single().deviceId)
        assertEquals("未知来源", s.devices.single().deviceName)
    }

    @Test
    fun `设备名走名册解析`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, "446b1ce6-b94b-42f2-8a3e-6315f03e3443"),
        )
        val names = mapOf(
            "446b1ce6-b94b-42f2-8a3e-6315f03e3443" to ("Xiaomi 18 Pro" to "phone"),
        )
        val s = AnnualReview.summarize(events, year, names, zone, local)
        assertEquals("Xiaomi 18 Pro", s.devices.single().deviceName)
        assertEquals("phone", s.devices.single().deviceKind)
    }

    @Test
    fun `名册查不到时回落 id 前六位`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 180_000L, "1a318eXX"),
        )
        val s = AnnualReview.summarize(events, year, emptyMap(), zone, local)
        assertEquals("1a318e", s.devices.single().deviceName)
    }

    @Test
    fun `两台设备时按总时长降序`() {
        val events = listOf(
            event(ts(3, 1, 10), "song:a", "歌A", 60_000L, "dev-a"),
            event(ts(3, 1, 11), "song:b", "歌B", 300_000L, "dev-b"),
        )
        val s = AnnualReview.summarize(events, year, emptyMap(), zone, local)
        assertEquals(listOf("dev-b", "dev-a"), s.devices.map { it.deviceId })
    }
}
