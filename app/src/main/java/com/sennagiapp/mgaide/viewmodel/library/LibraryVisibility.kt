package com.sennagiapp.mgaide.viewmodel.library

import android.app.Application
import android.content.Context
import com.sennagiapp.mgaide.data.library.KeyBlockAccompaniment
import com.sennagiapp.mgaide.data.library.KeyBlockedArtists
import com.sennagiapp.mgaide.data.library.getBlockAccompaniment
import com.sennagiapp.mgaide.data.library.getBlockedArtists
import com.sennagiapp.mgaide.data.library.isAccompanimentItem
import com.sennagiapp.mgaide.data.library.isMusicItemBlocked
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

internal class LibraryVisibility(
    private val app: Application,
    private val scope: CoroutineScope,
    private val coldSongs: StateFlow<Map<String, Long>>,
) {
    private val blocked = MutableStateFlow<Set<String>>(emptySet())
    val blockedArtists = blocked.asStateFlow()
    private val accompaniment = MutableStateFlow(false)
    val blockAccompaniment = accompaniment.asStateFlow()
    private val prefs = app.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    private val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            KeyBlockedArtists -> blocked.value = getBlockedArtists(app).toSet()
            KeyBlockAccompaniment -> accompaniment.value = getBlockAccompaniment(app)
        }
    }

    fun observe() {
        prefs.registerOnSharedPreferenceChangeListener(listener)
        blocked.value = getBlockedArtists(app).toSet()
        accompaniment.value = getBlockAccompaniment(app)
    }

    fun close() = prefs.unregisterOnSharedPreferenceChangeListener(listener)

    fun songs(source: StateFlow<List<MusicItem>>): StateFlow<List<MusicItem>> =
        combine(source, blocked, accompaniment, coldSongs) { songs, artists, blockBacking, cold ->
            val now = System.currentTimeMillis()
            songs.filter { song ->
                !isMusicItemBlocked(song, artists) && !(blockBacking && isAccompanimentItem(song)) &&
                    (cold[song.stableKey()] ?: 0L) <= now
            }
        }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun albums(source: StateFlow<List<AlbumData>>): StateFlow<List<AlbumData>> =
        combine(source, blocked, accompaniment) { albums, artists, blockBacking ->
            albums.filter { album ->
                album.songs.isEmpty() || album.songs.any { !isMusicItemBlocked(it, artists) && !(blockBacking && isAccompanimentItem(it)) }
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())
}
