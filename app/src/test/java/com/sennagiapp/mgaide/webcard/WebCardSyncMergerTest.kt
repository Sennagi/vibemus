package com.sennagiapp.mgaide.webcard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebCardSyncMergerTest {
    @Test
    fun merge_preservesLocalFieldsWhenRemoteFieldsAreMissing() {
        val local = WebCardStore.SyncedStyle(
            style = 3,
            id = " card-a ",
            manifestUrl = "https://example.test/local.json",
            manifestJson = "{\"local\":true}"
        )
        val remote = WebCardStore.SyncedStyle(
            style = 3,
            id = "card-a",
            manifestUrl = "https://example.test/remote.json"
        )

        val result = WebCardSyncMerger.merge(listOf(local), listOf(remote)).merged.single()

        assertEquals("card-a", result.id)
        assertEquals("https://example.test/remote.json", result.manifestUrl)
        assertEquals("{\"local\":true}", result.manifestJson)
    }

    @Test
    fun merge_filtersUnsupportedStylesAndNormalizesBlankFields() {
        val entries = listOf(
            WebCardStore.SyncedStyle(style = 4, id = "ignored"),
            WebCardStore.SyncedStyle(style = 3, id = "card-a", manifestUrl = "   ")
        )

        val result = WebCardSyncMerger.merge(emptyList(), entries).merged.single()

        assertEquals("card-a", result.id)
        assertNull(result.manifestUrl)
    }

    /**
     * 兑换的卡面跨设备（2026-12-02 用户实测：平板兑换的两张卡，手机「卡面更替」页没有）。
     *
     * 调用方会把「主拉取 + 各设备文件」的条目**扁平化**成一份 remote 再 merge。
     * 这条测试锁住两点：多份设备文件的卡能并成完整一份；重复并不会翻倍（幂等）。
     */
    @Test
    fun merge_unionsCardsFromEveryDeviceFileIdempotently() {
        val local = listOf(WebCardStore.SyncedStyle(style = 3, id = "local-card", manifestJson = "{\"l\":1}"))
        val phoneFile = listOf(WebCardStore.SyncedStyle(style = 3, id = "phone-card", manifestJson = "{\"p\":1}"))
        val tabletFile = listOf(
            WebCardStore.SyncedStyle(style = 3, id = "tablet-card-a", manifestJson = "{\"a\":1}"),
            WebCardStore.SyncedStyle(style = 3, id = "tablet-card-b", manifestJson = "{\"b\":1}"),
        )

        // 模拟调用方：各设备文件的条目拼成一份 remote
        val remoteAll = phoneFile + tabletFile
        val first = WebCardSyncMerger.merge(local, remoteAll).merged

        assertEquals(4, first.size)
        assertEquals(
            setOf("local-card", "phone-card", "tablet-card-a", "tablet-card-b"),
            first.map { it.id }.toSet(),
        )

        // 再跑一轮（下一轮同步）：同一批条目重复并，结果不变
        val second = WebCardSyncMerger.merge(first, remoteAll).merged
        assertEquals(first.size, second.size)
        assertEquals(first.toSet(), second.toSet())
    }
}
