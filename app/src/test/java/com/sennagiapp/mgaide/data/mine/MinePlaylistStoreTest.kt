package com.sennagiapp.mgaide.data.mine

import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinePlaylistStoreTest {
    private fun song(title: String, artist: String = "A", url: String? = null) =
        MusicItem(title = title, artist = artist, url = url)

    @Test fun nextIdStartsAtOneAndIncrementsPastMaxSequence() {
        assertEquals("playlist_1", MinePlaylistStore.nextId(emptyList()))
        assertEquals(
            "playlist_4",
            MinePlaylistStore.nextId(
                listOf(
                    MinePlaylist("playlist_1", "A"),
                    MinePlaylist("playlist_3", "B"),
                ),
            ),
        )
    }

    @Test fun validateNameRejectsBlankReservedAndDuplicateNames() {
        assertFalse(MinePlaylistStore.validateName("   ", emptyList()))
        assertFalse(MinePlaylistStore.validateName("我的收藏", emptyList()))
        assertFalse(MinePlaylistStore.validateName("My favorites", emptyList()))
        assertFalse(MinePlaylistStore.validateName("我嘅收藏", emptyList()))
        assertFalse(MinePlaylistStore.validateName("お気に入り", emptyList()))
        assertFalse(MinePlaylistStore.validateName("Late Night", listOf("late night")))
        assertTrue(MinePlaylistStore.validateName("Late Night", listOf("Morning")))
        assertTrue(MinePlaylistStore.validateName("我的收藏 2", emptyList()))
    }

    @Test fun isMinePlaylistIdOnlyMatchesPrefix() {
        assertTrue(isMinePlaylistId("playlist_1"))
        assertTrue(isMinePlaylistId("playlist_12#2"))
        assertFalse(isMinePlaylistId("favorites"))
        assertFalse(isMinePlaylistId("playlist"))
    }

    @Test fun mergeSongsSkipsExistingAndDuplicateInputs() {
        val existing = listOf(song("晴天"), song("七里香"))
        val result = MinePlaylistStore.mergeSongs(
            existing,
            listOf(song("晴天"), song("稻香"), song("稻香", url = "https://x/1"), song("七里香")),
        )
        // 晴天/七里香已存在 → 跳过；稻香 自身重复 → 只进一次；url 补齐不改身份
        assertEquals(listOf("晴天", "七里香", "稻香"), result.songs.map { it.title })
        assertEquals(1, result.addedCount)
        assertEquals(3, result.skippedCount)
        assertEquals(1, result.songs.count { it.title == "稻香" })
    }

    @Test fun mergeSongsTreatsSameTitleDifferentArtistAsDifferentSongs() {
        val result = MinePlaylistStore.mergeSongs(
            listOf(song("晴天", "A")),
            listOf(song("晴天", "B")),
        )
        assertEquals(2, result.songs.size)
        assertEquals(1, result.addedCount)
        assertEquals(0, result.skippedCount)
    }

    @Test fun containsSongMatchesByIdentity() {
        val list = listOf(song("晴天"), song("七里香", "B"))
        assertTrue(MinePlaylistStore.containsSong(list, song("晴天", url = "https://cdn/a.mp3")))
        assertFalse(MinePlaylistStore.containsSong(list, song("稻香")))
    }

    @Test fun mergeSongsIsStableWhenAllAlreadyPresent() {
        val existing = listOf(song("晴天"), song("稻香"))
        val result = MinePlaylistStore.mergeSongs(existing, listOf(song("稻香"), song("晴天")))
        assertEquals(0, result.addedCount)
        assertEquals(2, result.skippedCount)
        assertEquals(existing, result.songs)
    }
}
