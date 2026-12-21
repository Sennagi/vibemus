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

/**
 * 曲库可见性：屏蔽歌手 / 屏蔽伴奏的单一事实来源（本地播放器版）。
 *
 * 与原版一致：两个 [StateFlow] 跟随 `PrefsFiles.Settings` 实时变化，
 * [songs] / [albums] 给曲库各视图做过滤；听歌记录也拿同一对 flow 过滤。
 * 原版还有「歌曲冷藏」维度，本地版无此功能，已去掉。
 */
internal class LibraryVisibility(
    private val app: Application,
    private val scope: CoroutineScope,
) {
    private val blocked = MutableStateFlow<Set<String>>(emptySet())
    val blockedArtists: StateFlow<Set<String>> = blocked.asStateFlow()
    private val accompaniment = MutableStateFlow(false)
    val blockAccompaniment: StateFlow<Boolean> = accompaniment.asStateFlow()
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
        combine(source, blocked, accompaniment) { songs, artists, blockBacking ->
            songs.filter { song ->
                !isMusicItemBlocked(song, artists) && !(blockBacking && isAccompanimentItem(song))
            }
        }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, emptyList())
}
