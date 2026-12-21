package com.sennagiapp.mgaide.data.sync

import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 歌单同步合并规则（[resolvePlaylistMerge]）与墓碑。
 *
 * 与 [FavoriteMergeTest] 同口径：规则只有一份实现，配测试锁死。
 * 核心差异见 [resolvePlaylistMerge] 的文档：歌单层按 id 对齐 + 墓碑传播删除，
 * 内容层**整个歌单 LWW**（不做曲目并集，否则「移除曲目」永远传不出去）。
 */
class PlaylistMergeTest {

    private fun song(title: String) = MusicItem(title = title)

    private fun playlist(id: String, name: String = id, vararg songs: String, updatedAt: Long = 1_000L) =
        PlaylistSyncEntry(id, name, songs.map { song(it) }, updatedAt)

    // ── 基础合并 ──────────────────────────────────────────────────────

    @Test
    fun `remote only playlists are appended in remote order`() {
        val local = listOf(playlist("a"))
        val remote = listOf(playlist("b"), playlist("c"))
        val d = resolvePlaylistMerge(local, remote, emptyMap(), emptyMap())

        assertEquals(listOf("a", "b", "c"), d.playlists.map { it.id })
        assertEquals(1, d.localOnlyCount) // 本地 a 远端没有 → 本地独有，待推
        assertEquals(2, d.remoteOnlyCount)
        assertTrue(d.needPush)
    }

    @Test
    fun `local only playlists are kept and need push`() {
        val local = listOf(playlist("a"), playlist("b"))
        val remote = listOf(playlist("a"))
        val d = resolvePlaylistMerge(local, remote, emptyMap(), emptyMap())

        assertEquals(listOf("a", "b"), d.playlists.map { it.id })
        assertEquals(1, d.localOnlyCount)
        assertTrue(d.needPush)
    }

    /** 与 FavoriteMergeTest 的 `newerButTinyLocalKeepsRemoteCollection` 对照：歌单是整单 LWW，不取并集。 */
    @Test
    fun `newer whole playlist wins over older one on the other side`() {
        val local = listOf(playlist("a", "旧名", "s1", "s2", updatedAt = 1_000L))
        val remote = listOf(playlist("a", "新名", "s1", updatedAt = 2_000L))
        val d = resolvePlaylistMerge(local, remote, emptyMap(), emptyMap())

        assertEquals(1, d.playlists.size)
        val a = d.playlists.single()
        assertEquals("新名", a.name)
        assertEquals(listOf("s1"), a.songs.map { it.title })
        assertFalse(d.needPush)
    }

    // ── 墓碑：让删除能传出去 ───────────────────────────────────────────

    /** 用户在手机上删了歌单 b：平板同步后 b 必须消失，而不是被并回来。propagate. */
    @Test
    fun `remote tombstone removes local playlist`() {
        val local = listOf(playlist("a"), playlist("b", updatedAt = 1_000L))
        val remote = listOf(playlist("a"))
        val d = resolvePlaylistMerge(local, remote, emptyMap(), mapOf("b" to 2_000L))

        assertEquals(listOf("a"), d.playlists.map { it.id })
        assertTrue(d.needPush) // 本地还留着的 b 被剔掉 → 回推让对端一致
        assertEquals(2_000L, d.tombstones["b"])
    }

    @Test
    fun `local tombstone removes remote playlist and needs push`() {
        val local = listOf(playlist("a"))
        val remote = listOf(playlist("a"), playlist("b"))
        val d = resolvePlaylistMerge(local, remote, mapOf("b" to 2_000L), emptyMap())

        assertEquals(listOf("a"), d.playlists.map { it.id })
        assertTrue(d.needPush)
    }

    @Test
    fun `tombstone older than playlist update is ignored`() {
        // 删了又建同 id 的（目前 id 自增不复用，留作自洽）：updatedAt 更新 → 墓碑失效
        val local = listOf(playlist("a", updatedAt = 3_000L))
        val remote = listOf(playlist("a", updatedAt = 1_000L))
        val d = resolvePlaylistMerge(local, remote, mapOf("a" to 1_500L), emptyMap())

        assertEquals(listOf("a"), d.playlists.map { it.id })
        assertTrue(d.needPush)
    }

    // ── 两端都改 ──────────────────────────────────────────────────────

    @Test
    fun `identical on both sides does not need push`() {
        val local = listOf(playlist("a"))
        val remote = listOf(playlist("a"))
        val d = resolvePlaylistMerge(local, remote, emptyMap(), emptyMap())

        assertFalse(d.needPush)
        assertEquals(1, d.playlists.size)
    }

    @Test
    fun `local tombstone unknown to remote needs push`() {
        val local = emptyList<PlaylistSyncEntry>()
        val remote = listOf(playlist("a"))
        val d = resolvePlaylistMerge(local, remote, mapOf("a" to 2_000L), emptyMap())

        assertTrue(d.needPush)
        assertTrue(d.playlists.isEmpty())
    }
}
