package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 收藏快照与失效登记（[FavoriteSnapshotResolver]）。
 *
 * 2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，以用于失效时能够弹窗提示用户该内容失效，
 * 是否移除」。收藏只存 `q:67` 这种 key，条目从云端消失后收藏页只剩「收藏 q:67 / Unknown」，
 * 既认不出是哪首歌，也没法提示用户处理 —— 这套解析负责把「最后一次记录的歌名/歌手/封面」接上。
 *
 * 判错一次就会把好好活着的收藏当失效删掉，所以规则要能脱离曲库跑单测。
 */
class FavoriteSnapshotResolverTest {

    private fun librarySong(title: String, artist: String, url: String, cover: String) = MusicItem(
        title = title,
        artist = artist,
        url = url,
        cover = cover,
        index = 67,
    )

    private val quku67 = librarySong("热气球", "Hanser", "https://cdn/a.mp3", "https://cdn/a.jpg")

    private fun resolve(
        keys: List<String>,
        lookup: Map<String, MusicItem>,
        snapshots: Map<String, FavoriteSnapshot> = emptyMap(),
    ) = FavoriteSnapshotResolver.resolve(
        keys = keys,
        lookup = lookup,
        snapshots = snapshots,
        indexFor = { key -> key.substringAfter(':').toIntOrNull() },
        fallbackItemFor = { key -> MusicItem(title = "收藏 $key", index = key.substringAfter(':').toIntOrNull()) },
    )

    @Test
    fun `解析成功时顺手记下歌名歌手封面`() {
        val result = resolve(listOf("q:67"), mapOf("q:67" to quku67))
        assertTrue("条目还在曲库里，不该算失效", result.invalid.isEmpty())
        assertEquals(listOf(quku67), result.items)
        val snapshot = result.snapshots["q:67"]
        assertEquals("热气球", snapshot?.title)
        assertEquals("Hanser", snapshot?.artist)
        assertEquals("https://cdn/a.jpg", snapshot?.cover)
        // 身份键连着 url：失效后还要靠它去播放缓存里找回封面文件
        assertEquals("url:https://cdn/a.mp3", snapshot?.stableKey)
    }

    @Test
    fun `条目消失后用快照回填，列表里仍是真实歌名`() {
        val recorded = resolve(listOf("q:67"), mapOf("q:67" to quku67)).snapshots
        // 下一次刷新：曲库里已经没有这条了
        val result = resolve(listOf("q:67"), emptyMap(), recorded)

        assertEquals(1, result.invalid.size)
        val invalid = result.invalid.first()
        assertEquals("q:67", invalid.key)
        assertEquals("热气球", result.items.first().title)
        assertEquals("Hanser", result.items.first().artist)
        assertEquals("https://cdn/a.jpg", result.items.first().cover)
        assertEquals("占位条目要带上 index，排序与去重口径才和以前一致", 67, result.items.first().index)
    }

    @Test
    fun `没有快照的老数据保持原样但仍登记为失效`() {
        val result = resolve(listOf("q:67"), emptyMap())
        assertEquals("收藏 q:67", result.items.first().title)
        val invalid = result.invalid.first()
        assertNull(invalid.snapshot)
        // 没有快照也要进失效名单：功能上线前就已失效的收藏否则永远弹不到用户面前
        //（2026-11-17 用户反馈「失效过滤似乎没有生效」）
        assertEquals(1, result.invalid.size)
    }

    @Test
    fun `云端少带封面不抹掉已经记好的专辑图`() {
        val recorded = resolve(listOf("q:67"), mapOf("q:67" to quku67)).snapshots
        val noCover = quku67.copy(cover = null)
        val refreshed = resolve(listOf("q:67"), mapOf("q:67" to noCover), recorded).snapshots
        assertEquals("https://cdn/a.jpg", refreshed["q:67"]?.cover)

        val blankCover = quku67.copy(cover = "  ")
        val refreshedBlank = resolve(listOf("q:67"), mapOf("q:67" to blankCover), recorded).snapshots
        assertEquals("空串同样不能覆盖", "https://cdn/a.jpg", refreshedBlank["q:67"]?.cover)
    }

    @Test
    fun `占位条目的身份键稳定，编辑态按它反查原始 key`() {
        val recorded = resolve(listOf("q:67"), mapOf("q:67" to quku67)).snapshots
        val first = resolve(listOf("q:67"), emptyMap(), recorded).invalid.first()
        val second = resolve(listOf("q:67"), emptyMap(), recorded).invalid.first()
        // 收藏列表每次刷新都重建条目，编辑态选中记的是 stableKey：两次必须一致才接得上
        assertEquals(first.placeholderKey, second.placeholder.stableKey())
        assertEquals(first.placeholder.stableKey(), first.placeholderKey)
    }

    @Test
    fun `有效条目不会被失效条目的身份键误伤`() {
        val recorded = resolve(listOf("q:67"), mapOf("q:67" to quku67)).snapshots
        val invalid = resolve(listOf("q:67"), emptyMap(), recorded).invalid.first()
        // 真条目带 url，身份键是 "url:..."；失效占位没有 url，是 "meta:..." —— 反查不会认错
        assertEquals("url:https://cdn/a.mp3", quku67.stableKey())
        assertFalse(invalid.placeholderKey == quku67.stableKey())
    }
}
