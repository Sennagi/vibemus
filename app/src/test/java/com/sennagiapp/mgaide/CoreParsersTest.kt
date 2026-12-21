package com.sennagiapp.mgaide

import com.sennagiapp.mgaide.data.netease.NeteaseClient
import com.sennagiapp.mgaide.data.network.TownPrefixModel
import com.sennagiapp.mgaide.ui.tools.wallpaperDateSortKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreParsersTest {

    // ── compareVersion ────────────────────────────────────────────────────

    @Test
    fun compareVersion_handles_semver_leading_zeros_and_segment_lengths() {
        assertEquals(0, compareVersion("8.2.000", "8.2.0"))
        assertTrue(compareVersion("8.6.10", "8.6.9") > 0)
        assertTrue(compareVersion("8.6.495", "8.10.0") < 0)
        assertTrue(compareVersion("8.6", "8.6.1") < 0)
        assertEquals(0, compareVersion("8.6", "8.6.0"))
        assertTrue(compareVersion("9.0.0", "8.99.999") > 0)
    }

    // ── wallpaperDateSortKey ──────────────────────────────────────────────

    @Test
    fun wallpaperDateSortKey_orders_unpadded_months_and_days_numerically() {
        // Regression for 8.6.244: lexicographic sort placed "2026.9.28" ahead of "2026.11.18"
        assertTrue(wallpaperDateSortKey("2026.11.18") > wallpaperDateSortKey("2026.9.28"))
        assertTrue(wallpaperDateSortKey("2026-03-06") > wallpaperDateSortKey("2026.3.5"))
        assertEquals(20261118L, wallpaperDateSortKey("2026年11月18日"))
        assertEquals(20261100L, wallpaperDateSortKey("2026.11"))
        assertEquals(20260000L, wallpaperDateSortKey("2026"))
        assertEquals(Long.MIN_VALUE, wallpaperDateSortKey(null))
        assertEquals(Long.MIN_VALUE, wallpaperDateSortKey("   "))
        assertEquals(Long.MIN_VALUE, wallpaperDateSortKey("unknown"))
    }

    // ── TownPrefixModel.plainName ─────────────────────────────────────────

    @Test
    fun townPrefixModel_plainName_strips_minimessage_and_legacy_formatting() {
        val mini = TownPrefixModel(
            id = "p1",
            rawPrefix = "<gradient:#ff0000:#00ff00><bold>毛怪镇长</bold></gradient>",
        )
        assertEquals("毛怪镇长", mini.plainName)

        val legacy = TownPrefixModel(
            id = "p2",
            displayName = "§6§l金牌毛怪§r ",
            rawPrefix = "<gold>fallback</gold>",
        )
        assertEquals("金牌毛怪", legacy.plainName)

        val fallbackId = TownPrefixModel(id = "plain_id")
        assertEquals("plain_id", fallbackId.plainName)
    }

    // ── NeteaseClient link parsers ────────────────────────────────────────

    @Test
    fun netease_songIdFromLink_parses_standard_mobile_and_numeric_inputs() {
        assertEquals(1842025914L, NeteaseClient.songIdFromLink("https://music.163.com/#/song?id=1842025914"))
        assertEquals(1842025914L, NeteaseClient.songIdFromLink("https://y.music.163.com/m/song?id=1842025914&uct2=abc"))
        assertEquals(1842025914L, NeteaseClient.songIdFromLink("https://music.163.com/song/1842025914"))
        assertEquals(1842025914L, NeteaseClient.songIdFromLink("  1842025914  "))
        assertEquals(0L, NeteaseClient.songIdFromLink("https://163cn.tv/abc123"))
        assertEquals(0L, NeteaseClient.songIdFromLink("https://example.com/song?id=123"))
        assertEquals(0L, NeteaseClient.songIdFromLink(null))
    }

    @Test
    fun netease_programIdFromLink_extracts_dj_program_id() {
        assertEquals(2540012345L, NeteaseClient.programIdFromLink("https://music.163.com/#/program?id=2540012345"))
        assertEquals(2540012345L, NeteaseClient.programIdFromLink("https://y.music.163.com/m/program?id=2540012345&foo=1"))
        assertEquals(0L, NeteaseClient.programIdFromLink("https://music.163.com/#/song?id=1842025914"))
        assertEquals(0L, NeteaseClient.programIdFromLink(""))
    }
}
