package com.sennagiapp.mgaide.viewmodel.sync

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 锁 `sync_backend` 的默认语义。
 *
 * 2026-12-08 用户实测「应用分身登录同一账号，数据没下来」。根因是把
 * 「这个 key 从来不存在」误判成「用户主动选了单独使用」，同步入口直接 return。
 *
 * 判断依据只有一条：**显式 `none` 才是关闭**，其余（含 null）一律官方同步。
 */
class SyncBackendDefaultTest {

    /** 新装机 / 应用分身 / 换机首次安装：prefs 里没有这个 key。 */
    @Test fun missingValueMeansCloudNotNone() {
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend(null))
    }

    @Test fun blankAndUnknownFallBackToCloud() {
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend(""))
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("   "))
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("whatever"))
    }

    /** 已下线的两条自建链路：升级前是有同步的，不能归一成 none。 */
    @Test fun retiredBackendsBecomeCloud() {
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("webdav"))
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("LAN"))
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("WebDav"))
    }

    /** 只有用户亲口选的「单独使用」才是关闭。 */
    @Test fun explicitNoneStaysNone() {
        assertEquals(SYNC_BACKEND_NONE, normalizeSyncBackend(SYNC_BACKEND_NONE))
        assertEquals(SYNC_BACKEND_NONE, normalizeSyncBackend("NONE"))
        assertEquals(SYNC_BACKEND_NONE, normalizeSyncBackend(" none "))
    }

    @Test fun explicitCloudStaysCloud() {
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("cloud"))
        assertEquals(SYNC_BACKEND_CLOUD, normalizeSyncBackend("CLOUD"))
    }
}
