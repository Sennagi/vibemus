package com.sennagiapp.mgaide.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sennagiapp.mgaide.data.local.LocalMusicLibrary
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.utils.LrcEntry
import com.sennagiapp.mgaide.viewmodel.library.LibraryVisibility
import com.sennagiapp.mgaide.viewmodel.playback.MusicPlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 本地播放器的唯一 ViewModel。
 *
 * 原版 777 行里 90% 是账号/云同步/卡片/厦门/下载/雷达的转发；掏空后只剩三件事：
 * 1. 启动时扫描本机音乐（[LocalMusicLibrary]）并驱动 [libraryIndex]；
 * 2. 持有 [MusicPlaybackController]，把播放状态流原样暴露给 UI；
 * 3. 收藏 / 听歌历史 / 队列操作的薄转发。
 *
 * 所有 UI 用到的成员名与签名与原版一致，播放页、迷你播放条、小组件无需改动。
 */
class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsPrefs = application.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // ── 曲库 ───────────────────────────────────────────────────────────

    private val libraryIndex = MusicLibraryIndex { LocalMusicLibrary.library.value }

    /** 屏蔽歌手 / 屏蔽伴奏的单一事实来源；曲库与听歌记录都从这里拿过滤规则。 */
    private val visibility = LibraryVisibility(application, viewModelScope)

    /** 扫描出的原始曲库（未经屏蔽过滤），只给「屏蔽歌手」页用——那一页要列出全部歌手原地打勾。 */
    val rawLocalLibrary: StateFlow<List<MusicItem>> = LocalMusicLibrary.library

    /** 对外曲库：已按屏蔽歌手 / 屏蔽伴奏过滤。 */
    val localLibrary: StateFlow<List<MusicItem>> = visibility.songs(LocalMusicLibrary.library)
    val libraryScanning: StateFlow<Boolean> = LocalMusicLibrary.scanning
    val libraryLoadedOnce: StateFlow<Boolean> = LocalMusicLibrary.loadedOnce
    val isLoading: Boolean get() = LocalMusicLibrary.scanning.value

    /** 扫描本机音乐。首次启动自动调用；设置页「重新扫描」用 force=true。 */
    fun scanLibrary(force: Boolean = false) {
        viewModelScope.launch { LocalMusicLibrary.scan(getApplication(), force) }
    }

    // ── 收藏 / 历史 ────────────────────────────────────────────────────

    private val favorites = MusicFavorites(getApplication(), viewModelScope, libraryIndex, settingsPrefs)

    private val history = MusicPlaybackHistory(
        getApplication(), viewModelScope, visibility.blockedArtists, visibility.blockAccompaniment,
    )

    // ── 播放器 ─────────────────────────────────────────────────────────

    private val playback: MusicPlaybackController by lazy {
        MusicPlaybackController(
            getApplication(), viewModelScope, history, libraryIndex,
            reportError = { _error.value = it },
        )
    }

    val playbackSpeed: MutableStateFlow<Float> get() = playback.playbackSpeed
    fun applyPlaybackSpeed() = playback.applyPlaybackSpeed()

    val currentSong: StateFlow<MusicItem?> get() = playback.currentSong
    val displaySong: StateFlow<MusicItem?> get() = playback.displaySong
    val displayTitleSong: StateFlow<MusicItem?> get() = playback.displayTitleSong
    val currentPlaylist: StateFlow<List<MusicItem>> get() = playback.currentPlaylist
    val isPlaying: StateFlow<Boolean> get() = playback.isPlaying
    val isPlaybackIntended: StateFlow<Boolean> get() = playback.isPlaybackIntended
    val isPlaybackLoading: StateFlow<Boolean> get() = playback.isPlaybackLoading
    val progress: StateFlow<Long> get() = playback.progress
    val duration: StateFlow<Long> get() = playback.duration
    val playModeState: StateFlow<Int> get() = playback.playModeState
    val lyricsLines: StateFlow<List<LrcEntry>> get() = playback.lyricsLines
    val lyricsOwnerKey: StateFlow<String?> get() = playback.lyricsOwnerKey
    val playbackDemoMode: StateFlow<Boolean> get() = playback.playbackDemoMode
    val playbackDemoPlaying: StateFlow<Boolean> get() = playback.playbackDemoPlaying
    val playbackDemoRequested: StateFlow<Boolean> get() = playback.playbackDemoRequested

    fun initializePlayer() {
        playback.initializePlayer()
        playback.observePlayback()
    }

    fun playMusic(item: MusicItem, playlist: List<MusicItem>) = playback.playMusic(item, playlist)
    fun playMusicFadeIn(item: MusicItem, playlist: List<MusicItem>) = playback.playMusicFadeIn(item, playlist)
    fun togglePlayPause() = playback.togglePlayPause()
    fun pausePlayback() = playback.pausePlayback()
    fun pauseWithoutAutoNext() = playback.pauseWithoutAutoNext()
    fun seekTo(position: Long) = playback.seekTo(position)
    fun togglePlayMode() = playback.togglePlayMode()
    fun playNext() = playback.playNext()
    fun playPrevious() = playback.playPrevious()
    fun addToNext(item: MusicItem) = playback.addToNext(item)
    fun movePlaylistItem(fromIndex: Int, toIndex: Int) = playback.movePlaylistItem(fromIndex, toIndex)
    fun removePlaylistItem(index: Int) = playback.removePlaylistItem(index)
    fun rawPlaylist(): List<MusicItem> = playback.rawPlaylist()
    fun enterPlaybackDemo() = playback.enterPlaybackDemo()
    fun exitPlaybackDemo() = playback.exitPlaybackDemo()
    fun releasePlayers() = playback.releasePlayers()
    fun invalidateLyrics() = playback.invalidateLyrics()
    fun refreshCurrentSongAfterLyricsInvalidation() = playback.refreshCurrentSongAfterLyricsInvalidation()

    // ── 收藏 ───────────────────────────────────────────────────────────

    val favoritesList: StateFlow<List<MusicItem>> get() = favorites.musicItems
    val fmFavoritesList: StateFlow<List<MusicItem>> get() = favorites.radioItems
    val favoritesLoaded: StateFlow<Boolean> get() = favorites.favoritesLoaded
    val favoriteKeys: StateFlow<List<String>> get() = favorites.favoriteKeys
    val fmFavoriteIndices: StateFlow<List<Int>> get() = favorites.fmFavoriteIndices
    val favoriteTimes: StateFlow<Map<String, Long>> get() = favorites.favoriteTimes

    fun isFavorite(item: MusicItem): Boolean = favorites.isFavorite(item)
    fun toggleFavorite(item: MusicItem) = favorites.toggleFavorite(item)
    fun unfavorite(item: MusicItem) = favorites.unfavorite(item)
    fun clearAllFavorites() = favorites.clearAllFavorites()
    fun ensureFavoritesLoaded(force: Boolean = false) = favorites.ensureFavoritesLoaded(force)
    fun refreshFavorites() = favorites.refreshFavoritesFromCurrentLists()

    /** 本地播放器没有 FM 数据源，恒为 false；保留签名兼容歌曲弹窗。 */
    fun isFM(@Suppress("UNUSED_PARAMETER") item: MusicItem): Boolean = false

    // ── 听歌历史 ───────────────────────────────────────────────────────

    val listeningHistory: StateFlow<Map<String, Long>> get() = history.listeningHistory
    val dailyPlayCounts: StateFlow<Map<String, Int>> get() = history.dailyPlayCounts
    val playbackHistory: StateFlow<List<com.sennagiapp.mgaide.data.model.PlaybackRecord>> get() = history.playbackHistory
    val playbackHistoryLoaded: StateFlow<Boolean> get() = history.playbackHistoryLoaded

    fun ensureListeningHistoryLoaded(force: Boolean = false) = history.ensureListeningHistoryLoaded(force)
    fun ensurePlaybackHistoryLoaded() = history.ensurePlaybackHistoryLoaded()
    fun addPlaybackHistory(item: MusicItem) = history.addPlaybackHistory(item)
    fun clearListeningAndPlaybackHistory() = history.clearListeningAndPlaybackHistory()
    fun deletePlaybackRecord(timestamp: Long) = history.deletePlaybackRecord(timestamp)
    fun deletePlaybackRecordsByStableKey(stableKey: String) = history.deletePlaybackRecordsByStableKey(stableKey)

    // ── 听歌记录页视图状态（与 MGAide MusicViewModel 同名同型）────────────

    internal typealias HistoryViewMode = MvHistoryViewMode
    internal typealias ExtendedHistoryStats = MvExtendedHistoryStats
    internal typealias ListeningStatistics = MvListeningStatistics
    internal typealias MonthListeningSummary = MvMonthListeningSummary
    internal typealias PlaybackRecord = com.sennagiapp.mgaide.data.model.PlaybackRecord

    val historyViewMode: StateFlow<HistoryViewMode> get() = history.historyViewMode
    val historySelectedDate: StateFlow<java.time.LocalDate> get() = history.historySelectedDate
    val historyAvailableDates: StateFlow<List<java.time.LocalDate>> get() = history.historyAvailableDates

    fun setHistoryViewMode(mode: HistoryViewMode) = history.setHistoryViewMode(mode)
    fun resetHistoryToToday() = history.resetHistoryToToday()
    fun setHistorySelectedDate(date: java.time.LocalDate) = history.setHistorySelectedDate(date)
    fun nextHistoryDate() = history.nextHistoryDate()
    fun prevHistoryDate() = history.prevHistoryDate()

    val currentHistoryStats: StateFlow<ExtendedHistoryStats> get() = history.currentHistoryStats
    val historyStatsCache: StateFlow<Map<java.time.LocalDate, ExtendedHistoryStats>> get() = history.historyStatsCache
    val thisMonthListeningSummary: StateFlow<MonthListeningSummary> get() = history.thisMonthListeningSummary
    val listeningStats: StateFlow<ListeningStatistics> get() = history.listeningStats

    // ── UI 杂项状态（原版遗留，播放页/底部栏仍在用）────────────────────

    private val _selectedBottomTabIndex = MutableStateFlow(0)
    val selectedBottomTabIndexState: StateFlow<Int> = _selectedBottomTabIndex.asStateFlow()
    fun setSelectedBottomTabIndex(index: Int) { _selectedBottomTabIndex.value = index }

    private val _expandButtonVisible = MutableStateFlow(true)
    val expandButtonVisibleState: StateFlow<Boolean> = _expandButtonVisible.asStateFlow()
    fun setExpandButtonVisible(visible: Boolean) { _expandButtonVisible.value = visible }

    private val _immersiveLandscape = MutableStateFlow(false)
    val immersiveLandscapeState: StateFlow<Boolean> = _immersiveLandscape.asStateFlow()
    fun setImmersiveLandscape(immersive: Boolean) { _immersiveLandscape.value = immersive }

    /** 曲库刷新信号（原版 audioPageRefresh），本地版在扫描完成时置位。 */
    private val _audioPageRefresh = MutableStateFlow(0L)
    val audioPageRefresh: StateFlow<Long> = _audioPageRefresh.asStateFlow()
    fun refreshAudioPage() {
        scanLibrary(force = true)
    }

    init {
        visibility.observe()
        scanLibrary()
        viewModelScope.launch {
            LocalMusicLibrary.library.collect {
                if (it.isNotEmpty()) _audioPageRefresh.value = System.currentTimeMillis()
                favorites.refreshFavoritesFromCurrentLists()
            }
        }
        favorites.ensureFavoritesLoaded()
        history.ensurePlaybackHistoryLoaded()

        // 恢复上次退出前正在播放的歌曲、播放列表和进度（暂停状态），首次启动无数据则保持 null。
        // 必须在 observePlayback() 之前：后者会 collect currentSong 并把非空值写回 SP，
        // 顺序反了会把 null 之前读到的旧值覆盖掉。
        playback.restoreSession()
        playback.observePlayback()
    }

    override fun onCleared() {
        visibility.close()
        playback.releasePlayers()
        super.onCleared()
    }
}
