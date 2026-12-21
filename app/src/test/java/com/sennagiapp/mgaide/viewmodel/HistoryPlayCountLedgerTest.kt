package com.sennagiapp.mgaide.viewmodel

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 「总听歌次数」口径回归：明细有 5000 条上限，统计必须走按天账本。
 *
 * 2026-10-27 用户反馈"年视图下的总听歌次数好像限定死5000首了"：
 * 年视图原先直接数 playbackHistory（全局只保留最近 5000 条），听满 5000 首后
 * 年/累计次数就永远停在 5000。这里锁死修复后的两条规则：
 * 1) 账本按区间求和（含边界日）；
 * 2) 总数取 max(账本, 明细条数)，账本缺失时回落到明细而不是腰斩。
 */
class HistoryPlayCountLedgerTest {

    @Test
    fun `账本按区间求和且含首尾两天`() {
        val counts = mapOf(
            "2025-12-31" to 3,
            "2026-01-01" to 5,
            "2026-06-15" to 7,
            "2026-12-31" to 11,
            "2027-01-01" to 13,
        )
        val year = LocalDate.of(2026, 1, 1)..LocalDate.of(2026, 12, 31)
        assertEquals(23, sumDailyPlayCounts(counts, year))
    }

    @Test
    fun `单日区间只算那一天`() {
        val counts = mapOf("2026-10-27" to 42, "2026-10-26" to 8)
        val day = LocalDate.of(2026, 10, 27)..LocalDate.of(2026, 10, 27)
        assertEquals(42, sumDailyPlayCounts(counts, day))
    }

    @Test
    fun `range 为 null 表示全部时间`() {
        val counts = mapOf("2024-05-01" to 1, "2026-10-27" to 2)
        assertEquals(3, sumDailyPlayCounts(counts, null))
    }

    @Test
    fun `脏键跳过不影响合计`() {
        val counts = mapOf("2026-10-27" to 5, "not-a-date" to 999, "" to 7)
        val year = LocalDate.of(2026, 1, 1)..LocalDate.of(2026, 12, 31)
        assertEquals(5, sumDailyPlayCounts(counts, year))
    }

    @Test
    fun `空账本返回零`() {
        assertEquals(0, sumDailyPlayCounts(emptyMap(), null))
    }

    @Test
    fun `总次数取账本与明细的较大者`() {
        // 明细被 5000 条上限卡住，账本正确越过：以账本为准
        assertEquals(6800, resolveHistoryPlayCount(recordCount = 5000, ledgerCount = 6800))
        // 账本缺失（旧版本升级 / 换设备未同步）：回落到明细条数，不能显示成 0
        assertEquals(1200, resolveHistoryPlayCount(recordCount = 1200, ledgerCount = 0))
        // 云端拉回了他机记录但本地没记账：明细更大时同样不能少报
        assertEquals(900, resolveHistoryPlayCount(recordCount = 900, ledgerCount = 300))
    }
}
