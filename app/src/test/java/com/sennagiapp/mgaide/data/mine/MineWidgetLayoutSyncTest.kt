package com.sennagiapp.mgaide.data.mine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MineWidgetLayoutSyncTest {

    @Test
    fun baseIdOf_strips_instance_suffix() {
        assertEquals("history", MineWidgetLayoutSync.baseIdOf("history"))
        assertEquals("history", MineWidgetLayoutSync.baseIdOf("history#2"))
        assertEquals("guide", MineWidgetLayoutSync.baseIdOf("guide#3"))
    }

    @Test
    fun isBuiltinPinned_only_matches_bare_builtin_ids() {
        assertTrue(MineWidgetLayoutSync.isBuiltinPinned("guide"))
        assertTrue(MineWidgetLayoutSync.isBuiltinPinned("quiz"))
        // User-added duplicate instances carry `#` suffix and sync normally
        assertFalse(MineWidgetLayoutSync.isBuiltinPinned("guide#2"))
        assertFalse(MineWidgetLayoutSync.isBuiltinPinned("quiz#2"))
        assertFalse(MineWidgetLayoutSync.isBuiltinPinned("history"))
    }

    @Test
    fun mergeIds_pins_local_builtins_and_applies_remote_deletions_and_order() {
        val local = listOf("guide", "quiz", "history", "favorites", "donate")
        val remote = listOf("donate", "history", "card_style")

        val merged = MineWidgetLayoutSync.mergeIds(local, remote)

        // Builtins stay pinned at front; `favorites` removed on remote is NOT resurrected
        assertEquals(listOf("guide", "quiz", "donate", "history", "card_style"), merged)
    }

    @Test
    fun mergeIds_ignores_remote_builtins_blanks_and_duplicates() {
        val local = listOf("quiz", "history")
        val remote = listOf("guide", "  ", "favorites", "favorites", "guide#2", "quiz")

        val merged = MineWidgetLayoutSync.mergeIds(local, remote)

        assertEquals(listOf("quiz", "favorites", "guide#2"), merged)
    }

    @Test
    fun defaultIds_returns_defaults_for_known_tabs_and_empty_for_unknown() {
        MineWidgetLayoutSync.TabKeys.forEach { tab ->
            assertTrue("Tab $tab should have defaults", MineWidgetLayoutSync.defaultIds(tab).isNotEmpty())
        }
        assertEquals(emptyList<String>(), MineWidgetLayoutSync.defaultIds("unknown_tab"))
    }
}
