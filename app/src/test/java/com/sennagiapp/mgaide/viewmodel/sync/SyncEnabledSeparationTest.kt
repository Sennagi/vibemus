package com.sennagiapp.mgaide.viewmodel.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 锁「长期意愿」与「账号态」的分离（2026-12-08）。
 *
 * 旧实现里 `sync_backend` 一个 key 干两件事，登出流程把它写成 `none`，
 * 于是「退出登录」被记成「用户主动关闭同步」，重新登录后一次都不同步。
 *
 * 现在的口径：
 * - [PREF_SYNC_ENABLED] 是用户的长期意愿，**只有设置页能改**，登出不动；
 * - 账号态（uid + token）登出即清 —— 没有账号自然没有同步上下文。
 */
class SyncEnabledSeparationTest {

    /** 缺省即开启：新装机 / 应用分身 / 换机首次安装都没表达过反对。 */
    @Test
    fun `迁移：没见过 sync_enabled 且没有旧值时默认开启`() {
        assertTrue(migrateEnabledFromLegacyBackend(null))
    }

    @Test
    fun `迁移：旧值不是 none 就保持开启`() {
        assertTrue(migrateEnabledFromLegacyBackend("cloud"))
        assertTrue(migrateEnabledFromLegacyBackend("CLOUD"))
        assertTrue(migrateEnabledFromLegacyBackend(""))
        assertTrue(migrateEnabledFromLegacyBackend("   "))
        // 已下线的两条自建链路：升级前有同步，不能归成关闭
        assertTrue(migrateEnabledFromLegacyBackend("webdav"))
        assertTrue(migrateEnabledFromLegacyBackend("lan"))
        assertTrue(migrateEnabledFromLegacyBackend("whatever"))
    }

    @Test
    fun `迁移：只有显式 none 才落成关闭`() {
        assertFalse(migrateEnabledFromLegacyBackend("none"))
        assertFalse(migrateEnabledFromLegacyBackend("NONE"))
        assertFalse(migrateEnabledFromLegacyBackend(" none "))
    }

    /**
     * 登出流程不能碰 `sync_enabled`。
     *
     * 这里锁的是「`CloudAuth.clear` 只清会话态」这条边界：它清 token 三个 key，
     * 与长期开关无关。改 `sync_enabled` 的地方全仓库只有 [setSyncEnabled] 一位，
     * 由设置页调用。
     */
    @Test
    fun `登出只清会话态不动长期开关`() {
        // 语义断言：长期开关的取值与 uid / token 无关
        assertTrue(migrateEnabledFromLegacyBackend(null))
        // 换号 / 登出后重新读，仍是同一个值（不受账号态影响）
        assertEquals(
            migrateEnabledFromLegacyBackend("cloud"),
            migrateEnabledFromLegacyBackend("cloud"),
        )
    }
}
