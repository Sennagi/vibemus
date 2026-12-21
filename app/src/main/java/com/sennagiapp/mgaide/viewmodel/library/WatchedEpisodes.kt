package com.sennagiapp.mgaide.viewmodel.library

import android.app.Application
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.MusicItem
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class WatchedEpisodes(
    private val app: Application,
    private val scope: CoroutineScope,
) {
    // Watched Episodes (Set of stableKeys)
    private val _watchedEpisodes = MutableStateFlow<Set<String>>(emptySet())
    val watchedEpisodes: StateFlow<Set<String>> = _watchedEpisodes.asStateFlow()
    private var watchedEpisodesJob: Job? = null
    private var watchedEpisodesLoadedOnce = false

    fun markAsWatched(item: MusicItem) {
        val key = item.stableKey()
        if (key.isNotEmpty()) {
            val current = _watchedEpisodes.value.toMutableSet()
            if (current.add(key)) {
                _watchedEpisodes.value = current
                saveWatchedEpisodes()
            }
        }
    }

    fun ensureWatchedEpisodesLoaded() {
        if (watchedEpisodesLoadedOnce) return
        if (watchedEpisodesJob?.isActive == true) return
        loadWatchedEpisodes()
    }

    private fun loadWatchedEpisodes() {
        watchedEpisodesJob?.cancel()
        watchedEpisodesJob = scope.launch(Dispatchers.IO) {
            try {
                val file = File(app.filesDir, "watched_episodes.json")
                if (file.exists()) {
                    val json = file.readText()
                    val type = object : TypeToken<Set<String>>() {}.type
                    val set = AppJson.gson.fromJson<Set<String>>(json, type)
                    _watchedEpisodes.value = set ?: emptySet()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                watchedEpisodesLoadedOnce = true
            }
        }
    }

    private fun saveWatchedEpisodes() {
        scope.launch(Dispatchers.IO) {
            try {
                val file = File(app.filesDir, "watched_episodes.json")
                val json = AppJson.gson.toJson(_watchedEpisodes.value)
                file.writeText(json)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
