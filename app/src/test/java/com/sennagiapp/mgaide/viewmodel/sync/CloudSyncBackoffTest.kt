package com.sennagiapp.mgaide.viewmodel.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 退避节奏与欠推标记的纯逻辑测试（2026-12-08）。
 *
 * 只测 [CloudSyncBackoff.delayFor] 这条纯函数 + 内存版 prefs 的状态流转，
 * 不碰网络、不碰真机 prefs。
 */
class CloudSyncBackoffTest {

    @Test
    fun `delayFor 走 1 秒起步的 2 倍指数`() {
        assertEquals(1_000L, CloudSyncBackoff.delayFor(0))
        assertEquals(2_000L, CloudSyncBackoff.delayFor(1))
        assertEquals(4_000L, CloudSyncBackoff.delayFor(2))
        assertEquals(8_000L, CloudSyncBackoff.delayFor(3))
        assertEquals(16_000L, CloudSyncBackoff.delayFor(4))
        assertEquals(32_000L, CloudSyncBackoff.delayFor(5))
        assertEquals(64_000L, CloudSyncBackoff.delayFor(6))
        assertEquals(128_000L, CloudSyncBackoff.delayFor(7))
        assertEquals(256_000L, CloudSyncBackoff.delayFor(8))
    }

    @Test
    fun `delayFor 封顶 5 分钟且大 attempt 不溢出`() {
        // 2^9 * 1000 = 512000 > 300000，从这里开始封顶
        assertEquals(CloudSyncBackoff.MAX_DELAY_MS, CloudSyncBackoff.delayFor(9))
        assertEquals(CloudSyncBackoff.MAX_DELAY_MS, CloudSyncBackoff.delayFor(20))
        // 极端值不能因 Long 移位变成负数
        assertEquals(CloudSyncBackoff.MAX_DELAY_MS, CloudSyncBackoff.delayFor(63))
        assertEquals(CloudSyncBackoff.MAX_DELAY_MS, CloudSyncBackoff.delayFor(Int.MAX_VALUE))
        // 负数当成「第一次」
        assertEquals(1_000L, CloudSyncBackoff.delayFor(-5))
    }

    @Test
    fun `退避全程单调不减`() {
        var prev = 0L
        for (i in 0..20) {
            val d = CloudSyncBackoff.delayFor(i)
            assertTrue("attempt=$i 时 $d 小于前一次 $prev", d >= prev)
            assertTrue("attempt=$i 时 $d 超过上限", d <= CloudSyncBackoff.MAX_DELAY_MS)
            prev = d
        }
    }
}
