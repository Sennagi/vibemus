package com.sennagiapp.mgaide.viewmodel

import android.app.Application
import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 收藏（本地播放器版）。
 *
 * 收藏 = 一组 stableKey（`url:content://media/...`）+ 首次收藏时刻。落盘在
 * [PrefsFiles.Music] 的 `favorites_v1`（JSON）。原版的 FM 收藏、云同步墓碑、
 * 失效快照全部移除 —— 本地文件不会被「云端下架」，失效只有文件被删一种情况，
 * 那种由曲库重扫自然过滤。
 *
 * 对外保留 UI 用到的 API 面：[musicItems] / [favoriteKeys] / [favoriteTimes] /
 * [isFavorite] / [toggleFavorite] / [unfavorite] / [favoritesLoaded] / [clearAllFavorites]。
 */
internal class MusicFavorites(
    private val app: Application,
    private val scope: CoroutineScope,
    private val libraryIndex: MusicLibraryIndex,
    @Suppress("UNUSED_PARAMETER") settingsPrefs: android.content.SharedPreferences,
) {
    private var favoritesJob: Job? = null
    private var favoritesLoadedOnce = false

    private val prefs = app.getSharedPreferences(PrefsFiles.Music, Context.MODE_PRIVATE)

    private val _favoritesList = MutableStateFlow<List<MusicItem>>(emptyList())
    private val _favoritesLoaded = MutableStateFlow(false)
    val favoritesLoaded: StateFlow<Boolean> = _favoritesLoaded.asStateFlow()

    /** FM 收藏在本地播放器里没有数据源，保留空流以兼容调用方。 */
    private val _fmFavoritesList = MutableStateFlow<List<MusicItem>>(emptyList())
    val radioItems: StateFlow<List<MusicItem>> = _fmFavoritesList.asStateFlow()

    private val _favoriteKeys = MutableStateFlow<List<String>>(emptyList())
    private val _fmFavoriteIndices = MutableStateFlow<List<Int>>(emptyList())

    /** 收藏时间（key → 首次收藏时刻 ms）。收藏页「添加时间」排序的依据。 */
    private val _favoriteTimes = MutableStateFlow<Map<String, Long>>(emptyMap())

    val favoriteKeys: StateFlow<List<String>> = _favoriteKeys.asStateFlow()
    val fmFavoriteIndices: StateFlow<List<Int>> = _fmFavoriteIndices.asStateFlow()
    val favoriteTimes: StateFlow<Map<String, Long>> = _favoriteTimes.asStateFlow()

    fun refreshFavoritesFromCurrentLists() = resolveAndPublish()

    fun unfavorite(item: MusicItem) {
        val key = item.stableKey()
        _favoriteKeys.value = _favoriteKeys.value - key
        _favoriteTimes.value = _favoriteTimes.value - key
        persist()
        resolveAndPublish()
    }

    fun toggleFavorite(item: MusicItem) {
        val key = item.stableKey()
        if (_favoriteKeys.value.contains(key)) {
            unfavorite(item)
            return
        }
        _favoriteKeys.value = _favoriteKeys.value + key
        _favoriteTimes.value = _favoriteTimes.value + (key to System.currentTimeMillis())
        persist()
        resolveAndPublish()
    }

    fun clearAllFavorites() {
        _favoriteKeys.value = emptyList()
        _favoriteTimes.value = emptyMap()
        _favoritesList.value = emptyList()
        persist()
    }

    fun clearAllFmFavorites() {
        _fmFavoriteIndices.value = emptyList()
        _fmFavoritesList.value = emptyList()
    }

    fun isFavorite(item: MusicItem): Boolean = _favoriteKeys.value.contains(item.stableKey())

    fun loadFavorites() {
        val (keys, times) = readFromDisk()
        _favoriteKeys.value = keys
        _favoriteTimes.value = times
        resolveAndPublish()
        _favoritesLoaded.value = true
        favoritesLoadedOnce = true
    }

    fun ensureFavoritesLoaded(force: Boolean = false) {
        if (!force && favoritesLoadedOnce) return
        if (favoritesJob?.isActive == true) return
        favoritesJob = scope.launch(Dispatchers.IO) { loadFavorites() }
    }

    suspend fun awaitFavoritesLoaded() {
        ensureFavoritesLoaded(force = false)
        favoritesJob?.join()
    }

    /** 把 key 列表解析成条目：曲库里有的给完整条目，没有的（文件已删）直接不显示。 */
    private fun resolveAndPublish() {
        val catalog = libraryIndex.regularTracks
        val byKey = HashMap<String, MusicItem>(catalog.size)
        for (item in catalog) byKey[item.stableKey()] = item
        _favoritesList.value = _favoriteKeys.value.mapNotNull { byKey[it] }
    }

    private fun persist() {
        val payload = Payload(keys = _favoriteKeys.value, times = _favoriteTimes.value)
        prefs.edit().putString(KEY_FAVORITES, AppJson.gson.toJson(payload)).apply()
    }

    private fun readFromDisk(): Pair<List<String>, Map<String, Long>> {
        val raw = prefs.getString(KEY_FAVORITES, null)
            ?: return emptyList<String>() to emptyMap<String, Long>()
        return runCatching {
            val type = object : TypeToken<Payload>() {}.type
            val payload = AppJson.gson.fromJson<Payload>(raw, type)
            payload.keys.orEmpty() to payload.times.orEmpty()
        }.getOrDefault(emptyList<String>() to emptyMap<String, Long>())
    }

    val musicItems: StateFlow<List<MusicItem>> = _favoritesList.asStateFlow()

    var keys: List<String>
        get() = _favoriteKeys.value
        set(value) {
            _favoriteKeys.value = value
            persist()
        }

    var times: Map<String, Long>
        get() = _favoriteTimes.value
        set(value) {
            _favoriteTimes.value = value
            persist()
        }

    private data class Payload(
        val keys: List<String> = emptyList(),
        val times: Map<String, Long> = emptyMap(),
    )

    private companion object {
        const val KEY_FAVORITES = "favorites_v1"
    }
}
