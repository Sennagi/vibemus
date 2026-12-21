package com.sennagiapp.mgaide.viewmodel.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 锁住「每个同步终态都能被界面识别」（2026-12-08）。
 *
 * 背景：「我的」页那颗同步灯以前靠**中文子串匹配**判状态，而同步层文案散着写。
 * 两边词表一旦对不上，灯就永远停在「同步中」—— 用户以为卡死，实际同步早完成。
 * 8.6.666 里我写的一句「同步未开启」不含任何 token，当场复现。
 *
 * 现在文案收敛成 [SyncMilestone]，这里断言三件事：
 * 1. 枚举里**每一个**里程碑都能被 [syncMilestoneOf] 认回自己（不会再有匹配不到的文案）；
 * 2. 各里程碑文案互不相同（避免先命中的把别的盖掉）；
 * 3. 未知/空文案返回 null（宁可停在原状，也不瞎猜）。
 */
class SyncMilestoneTest {

    @Test
    fun `每个里程碑都能被认回自己`() {
        SyncMilestone.entries.forEach { m ->
            assertEquals("文案「${m.message}」认不回 $m", m, syncMilestoneOf(m.message))
        }
    }

    @Test
    fun `文案两两不同`() {
        val messages = SyncMilestone.entries.map { it.message }
        assertEquals("存在重复文案，子串匹配会串味", messages.size, messages.toSet().size)
    }

    @Test
    fun `每个里程碑都有非空文案`() {
        SyncMilestone.entries.forEach { m ->
            assertNotNull("$m 的文案为 null", m.message)
            assertEquals("$m 的文案是空白", true, m.message.isNotBlank())
        }
    }

    /** 成功态不能被判成失败态（反过来也一样）。 */
    @Test
    fun `成功与失败不互串`() {
        assertEquals(SyncMilestone.UP_TO_DATE, syncMilestoneOf(SyncMilestone.UP_TO_DATE.message))
        assertEquals(SyncMilestone.PUSHED, syncMilestoneOf(SyncMilestone.PUSHED.message))
        // 「同步失败：…」不能被当成成功
        SyncMilestone.entries
            .filter { it.name.startsWith("FAILED") }
            .forEach { m ->
                assertEquals(m, syncMilestoneOf(m.message))
            }
    }

    /**
     * 空 / 未知文案不返回任何里程碑。
     *
     * 这一条是防线：万一以后又有人手写字符串 emit，界面会停在原状而不是
     * 乱上一颗灯 —— 停着至少能靠「手动再点一次」自愈，错灯会误导用户。
     */
    @Test
    fun `空与未知文案返回 null`() {
        assertNull(syncMilestoneOf(null))
        assertNull(syncMilestoneOf(""))
        assertNull(syncMilestoneOf("   "))
        assertNull(syncMilestoneOf("今天天气不错"))
        assertNull(syncMilestoneOf("拉取中"))
    }

    /** 存量旧文案（8.6.667 之前 emit 的）仍要能识别，不能让老用户的灯卡死。 */
    @Test
    fun `兼容存量旧文案`() {
        assertEquals(SyncMilestone.UP_TO_DATE, syncMilestoneOf("同步：云端无变化"))
        assertEquals(SyncMilestone.FAILED_PULL, syncMilestoneOf("拉取失败"))
        assertEquals(SyncMilestone.FAILED_PULL, syncMilestoneOf("连接超时，错误"))
        assertEquals(SyncMilestone.FAILED_NO_ACCOUNT, syncMilestoneOf("账号未登录"))
    }
}
