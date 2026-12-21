package com.sennagiapp.mgaide.data.library

import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LibraryListMergeTest {
    @Test fun preservesUnchangedInstancesButUsesIncomingOrderAndFields() {
        val first = MusicItem(title = "first", index = 1)
        val second = MusicItem(title = "second", url = "file:///second")
        val removed = MusicItem(title = "removed", index = 3)
        val old = listOf(first, second, removed)
        val updated = first.copy(title = "updated first")

        assertSame(old, incrementalMusicList(old, old.map { it.copy() }))
        val next = incrementalMusicList(old, listOf(second.copy(), updated))
        assertEquals(listOf(second, updated), next)
        assertSame(second, next[0])
        assertSame(updated, next[1])
    }

    @Test fun albumsRetainReferencesOnlyWhenTheirSongsAndMetadataAreEqual() {
        val album = AlbumData("title", "cover", "2026", "", listOf(MusicItem(title = "A")))
        val previous = listOf(album)
        assertSame(previous, incrementalAlbumList(previous, listOf(album.copy())))
        val changed = album.copy(songs = listOf(MusicItem(title = "B")))
        assertSame(changed, incrementalAlbumList(previous, listOf(changed)).single())
        assertEquals(emptyList<AlbumData>(), incrementalAlbumList(previous, emptyList()))
    }
}
