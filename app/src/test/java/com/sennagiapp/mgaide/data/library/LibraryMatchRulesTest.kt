package com.sennagiapp.mgaide.data.library

import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 曲库富化与去重规则（[LibraryMatchRules]）。
 *
 * 2026-11-29 L2-1：这套规则原来埋在 15,000 行的 `MusicViewModel` 里，改一个权重只能上真机点。
 * 抽出来的目的不是「整理代码」，是让「哪条记录会被选中」这件事能被测试锁住 ——
 * 权重或兜底顺序一变，这里就红。
 */
class LibraryMatchRulesTest {

    private fun song(
        title: String? = null,
        artist: String? = null,
        url: String? = null,
        lyrics: String? = null,
        cover: String? = null,
        index: Int? = null,
        down: String? = null,
        wyyLink: String? = null,
    ) = MusicItem(
        title = title,
        artist = artist,
        url = url,
        lyrics = lyrics,
        cover = cover,
        index = index,
        down = down,
        wyyLink = wyyLink,
    )

    // ── 完整度 ────────────────────────────────────────────────────

    @Test
    fun `十一个字段全空时得零分`() {
        assertEquals(0, LibraryMatchRules.completenessScore(song()))
    }

    @Test
    fun `完整度按权重累加 url和lyrics各3分 cover2分 其余各1分`() {
        val item = song(
            url = "https://cdn/a.mp3",
            lyrics = "lrc",
            cover = "https://cdn/a.jpg",
            down = "https://cdn/a.flac",
            index = 67,
        )
        // 3 + 3 + 2 + 1 + 1(index)
        assertEquals(10, LibraryMatchRules.completenessScore(item))
    }

    @Test
    fun `空串字段不计分`() {
        val item = song(url = "", lyrics = "  ", cover = "", index = null)
        assertEquals(0, LibraryMatchRules.completenessScore(item))
    }

    // ── 同键取优 ──────────────────────────────────────────────────

    @Test
    fun `缓存为空时任何条目都算更优`() {
        assertTrue(LibraryMatchRules.replaces(null, song(title = "热气球")))
    }

    @Test
    fun `同键时完整度高的顶掉低的`() {
        val weak = song(title = "热气球", artist = "Hanser")
        val strong = song(title = "热气球", artist = "Hanser", url = "https://cdn/a.mp3")
        assertTrue(LibraryMatchRules.replaces(weak, strong))
    }

    @Test
    fun `完整度低的不会顶掉已有的`() {
        val strong = song(title = "热气球", artist = "Hanser", url = "https://cdn/a.mp3")
        val weak = song(title = "热气球", artist = "Hanser")
        assertFalse(LibraryMatchRules.replaces(strong, weak))
    }

    @Test
    fun `完整度相同时保留先出现的`() {
        // 原实现判据是 `<` 不是 `<=`，同分不覆盖。改成后者会让索引随扫描顺序漂移。
        val first = song(title = "热气球", artist = "Hanser", url = "https://cdn/a.mp3")
        val second = song(title = "热气球", artist = "Hanser", url = "https://cdn/b.mp3")
        assertFalse(LibraryMatchRules.replaces(first, second))
    }

    // ── 标题+歌手键 ───────────────────────────────────────────────

    @Test
    fun `标题或歌手缺失时不建标题歌手键`() {
        assertNull(LibraryMatchRules.titleArtistKey("热气球", null))
        assertNull(LibraryMatchRules.titleArtistKey(null, "Hanser"))
        assertNull(LibraryMatchRules.titleArtistKey("", "Hanser"))
        assertNull(LibraryMatchRules.titleArtistKey("热气球", "   "))
    }

    @Test
    fun `标题歌手键裁掉首尾空白`() {
        assertEquals(
            LibraryMatchRules.titleArtistKey("热气球", "Hanser"),
            LibraryMatchRules.titleArtistKey("  热气球 ", " Hanser  "),
        )
    }

    @Test
    fun `标题歌手键用空字符分隔 不会串键`() {
        // "ab"+"c" 与 "a"+"bc" 若用普通拼接会撞成同一个键
        val left = LibraryMatchRules.titleArtistKey("ab", "c")
        val right = LibraryMatchRules.titleArtistKey("a", "bc")
        assertNotNull(left)
        assertNotNull(right)
        assertFalse(left == right)
    }

    // ── 字段合并 ──────────────────────────────────────────────────

    @Test
    fun `主字段为空串时回落到兜底值`() {
        assertEquals("https://cdn/a.mp3", LibraryMatchRules.mergeField("", "https://cdn/a.mp3"))
        assertEquals("https://cdn/a.mp3", LibraryMatchRules.mergeField("   ", "https://cdn/a.mp3"))
        assertEquals("https://cdn/a.mp3", LibraryMatchRules.mergeField(null, "https://cdn/a.mp3"))
    }

    @Test
    fun `主字段有值时不被兜底覆盖`() {
        assertEquals("https://cdn/mine.mp3", LibraryMatchRules.mergeField("https://cdn/mine.mp3", "https://cdn/lib.mp3"))
    }

    @Test
    fun `两边都空时结果为空`() {
        assertNull(LibraryMatchRules.mergeField("", null))
        assertNull(LibraryMatchRules.mergeField(null, "  "))
    }

    // ── 富化 ──────────────────────────────────────────────────────

    @Test
    fun `富化只补空字段 已有值原样保留`() {
        val mine = song(title = "热气球", artist = "Hanser", index = 3, wyyLink = "https://music.163.com/song?id=1")
        val library = song(
            title = "热气球（重制）",
            artist = "Hanser",
            url = "https://cdn/a.mp3",
            cover = "https://cdn/a.jpg",
            index = 67,
        )

        val merged = LibraryMatchRules.enrich(mine, library)

        assertEquals("热气球", merged.title)
        assertEquals("Hanser", merged.artist)
        assertEquals(3, merged.index)
        assertEquals("https://music.163.com/song?id=1", merged.wyyLink)
        assertEquals("https://cdn/a.mp3", merged.url)
        assertEquals("https://cdn/a.jpg", merged.cover)
    }

    @Test
    fun `我的字段全是空串时全部回落到曲库`() {
        val mine = song(title = "", artist = "  ")
        val library = song(title = "热气球", artist = "Hanser", url = "https://cdn/a.mp3", index = 67)

        val merged = LibraryMatchRules.enrich(mine, library)

        assertEquals("热气球", merged.title)
        assertEquals("Hanser", merged.artist)
        assertEquals("https://cdn/a.mp3", merged.url)
        assertEquals(67, merged.index)
    }

    @Test
    fun `我这边没有 index 时取曲库的 index`() {
        val merged = LibraryMatchRules.enrich(song(title = "热气球"), song(title = "热气球", index = 67))
        assertEquals(67, merged.index)
    }

    @Test
    fun `富化返回新对象 不改动入参`() {
        val mine = song(title = "热气球")
        val library = song(title = "热气球", url = "https://cdn/a.mp3")

        val merged = LibraryMatchRules.enrich(mine, library)

        assertNull(mine.url)
        assertNotNull(merged.url)
        assertFalse(mine === merged)
    }

    // ── 稳定键 ────────────────────────────────────────────────────

    @Test
    fun `有 url 时稳定键取 url`() {
        assertEquals("url:https://cdn/a.mp3", LibraryMatchRules.stableKeyOrNull(song(url = "https://cdn/a.mp3")))
    }

    @Test
    fun `全空条目的稳定键是 meta 兜底 不是 null`() {
        // 现有 `MusicItem.stableKey()` 用 `meta:|||` 兜底，这里如实锁住，
        // 免得有人以为「空条目不该进映射」而顺手改掉语义。
        assertEquals("meta:|||", LibraryMatchRules.stableKeyOrNull(song()))
    }
}
