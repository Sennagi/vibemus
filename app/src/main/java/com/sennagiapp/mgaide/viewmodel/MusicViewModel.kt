package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.viewmodel.cards.CardExchangeController
import com.sennagiapp.mgaide.viewmodel.cards.ExchangeLocationResolver
import com.sennagiapp.mgaide.viewmodel.cards.ExchangedCardHistory
import com.sennagiapp.mgaide.data.local.LibrarySnapshotStore
import com.sennagiapp.mgaide.download.SongFileSharing
import com.sennagiapp.mgaide.download.DownloadedMusicFiles
import com.sennagiapp.mgaide.viewmodel.library.WatchedEpisodes
import com.sennagiapp.mgaide.viewmodel.library.LibraryDiscovery
import com.sennagiapp.mgaide.viewmodel.library.LibraryVisibility
import com.sennagiapp.mgaide.viewmodel.library.ColdSongStorage
import com.sennagiapp.mgaide.viewmodel.library.LibrarySongCache
import com.sennagiapp.mgaide.viewmodel.library.MusicLibraryCatalog
import com.sennagiapp.mgaide.viewmodel.xiamen.XiamenMarksController
import com.sennagiapp.mgaide.viewmodel.account.AccountLocalData
import com.sennagiapp.mgaide.viewmodel.account.MusicAccountSession
import com.sennagiapp.mgaide.viewmodel.playback.MusicPlaybackController
import com.sennagiapp.mgaide.download.ShareButtonState
import com.sennagiapp.mgaide.viewmodel.sync.MusicSyncCoordinator
import com.sennagiapp.mgaide.viewmodel.sync.MusicSyncLocalData
import com.sennagiapp.mgaide.viewmodel.sync.sendHomeCardViaGatt
import com.sennagiapp.mgaide.data.backup.BackupLibrary
import com.sennagiapp.mgaide.data.backup.BackupMusicSnapshot
import com.sennagiapp.mgaide.data.backup.BackupMergeTarget
import com.sennagiapp.mgaide.download.MusicDownloads
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.local.FieldCache
import com.sennagiapp.mgaide.utils.LrcEntry
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.sync.NearbyCardTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.AppHttp

class MusicViewModel(application: Application) : AndroidViewModel(application), BackupMergeTarget {

    private val playback: MusicPlaybackController by lazy {
        MusicPlaybackController(
            getApplication(), viewModelScope, history, libraryIndex, coldStorage,
            favoriteTracks = { favorites.rawMusicItems },
            applyCachedLocalRefs = { songCache.applyCachedLocalRefs(it) },
            onSongPlayed = { song ->
                songCache.cachePlayedSong(song)
                if (isFM(song)) markAsWatched(song)
            },
            isNetworkAvailable = ::isNetworkAvailable,
            reportError = { _error.value = it },
        )
    }

    val playbackSpeed: MutableStateFlow<Float> get() = playback.playbackSpeed

    fun applyPlaybackSpeed() = playback.applyPlaybackSpeed()
    private val mgPrefs = application.getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
    private val cloudPrefs = application.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE)
    // 2026-12-08：服务端改为自签证书 + 公钥指纹固定（没有域名，拿不到 Let's Encrypt）。
    // 走 CloudTls.buildClient()，它在自定义 X509TrustManager 里比对 SPKI 指纹。
    private val cloudHttpClient = com.sennagiapp.mgaide.viewmodel.sync.CloudTls.buildClient(25L)
    private val settingsPrefs = application.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    private val cloudSyncMutex = Mutex()
    private val account: MusicAccountSession by lazy {
        val localData = AccountLocalData(
            application, favorites, history, cardHistory,
            xiamen = xiamen,
            clearCurrentSong = { playback.clearCurrentSongForAccountChange() },
        )
        MusicAccountSession(application, viewModelScope, mgPrefs, cloudPrefs, cloudHttpClient, localData) { sync }
    }

    private val sync: MusicSyncCoordinator by lazy {
        MusicSyncCoordinator(
            getApplication(), viewModelScope, cloudSyncMutex, logoutEpoch, cloudHttpClient,
            libraryIndex, favorites, history, cardHistory, xiamen, syncLocalData(),
        )
    }

    /** 预置账号头像对齐：远端 DevU.json 的 `pfp` 更新后，已登录的预置账号同步本地头像（2026-12-18）。 */
    fun alignPresetAvatarFromCache() = account.alignPresetAvatarFromCache()

    private fun syncLocalData(): MusicSyncLocalData = object : MusicSyncLocalData {
        override val uid get() = account.currentUid.value
        override val profile get() = account.mgProfile.value
        override val cardProfile get() = account.cardProfile.value

        override fun restoreProfile(profile: MgUserProfile, updatedAt: Long) = account.restoreProfile(profile, updatedAt)
        override fun restoreCardProfile(profile: CardProfile, updatedAt: Long) = account.restoreCardProfile(profile, updatedAt)

        override suspend fun awaitLibraryLoaded() = library.awaitLibraryLoaded()
        override suspend fun enrichLibraryAndWait() {
            library.scheduleEnrichment().join()
        }

    }
    private val logoutEpoch = AtomicLong(0L)

    // 首页底部导航选中tab，存在ViewModel以避免NavDisplay depth-cull导致composition重建时丢失
    private val _selectedBottomTabIndex = MutableStateFlow(0)
    val selectedBottomTabIndexState: StateFlow<Int> = _selectedBottomTabIndex.asStateFlow()
    fun setSelectedBottomTabIndex(index: Int) { _selectedBottomTabIndex.value = index }

    private val _expandButtonVisible = MutableStateFlow(true)
    val expandButtonVisibleState: StateFlow<Boolean> = _expandButtonVisible.asStateFlow()
    fun setExpandButtonVisible(visible: Boolean) { _expandButtonVisible.value = visible }

    // 「我的」页小部件编辑态：左上角那颗 84×40 的「+」胶囊与「展开侧栏」悬浮按钮位置重叠，
    // 悬浮按钮在 NavGraph 层、天然盖在页面之上，胶囊的 zIndex 压不住它 —— 编辑态由宿主写入，
    // 两处展开按钮（HomeScreen 竖屏 / HomeNavigation 横屏）读它各自让出，退出编辑态自动恢复。
    private val _mineWidgetEditing = MutableStateFlow(false)
    val mineWidgetEditingState: StateFlow<Boolean> = _mineWidgetEditing.asStateFlow()
    fun setMineWidgetEditing(editing: Boolean) { _mineWidgetEditing.value = editing }

    // 大屏（平板）横屏播放界面的沉浸模式（双击专辑图切换）。
    // ① 必须存在 ViewModel：播放界面是「过渡归零即卸载」的（见 FullScreenPlayerOverlay 的 mounted 判断），
    //    组件内的 rememberSaveable 会随卸载一起被丢弃 —— 那样下拉/返回关闭播放界面后再打开，
    //    沉浸态就没了、得重新双击触发。
    // ② 还必须落盘到 mgaide_prefs：「应用重新打开」（进程被杀）后 ViewModel 会重建，
    //    只放在内存里同样会回到默认值。
    private val immersiveLandscapePrefsKey = "player_immersive_landscape"
    private val _immersiveLandscape = MutableStateFlow(
        settingsPrefs.getBoolean(immersiveLandscapePrefsKey, false)
    )
    val immersiveLandscapeState: StateFlow<Boolean> = _immersiveLandscape.asStateFlow()
    fun setImmersiveLandscape(immersive: Boolean) {
        if (_immersiveLandscape.value == immersive) return
        _immersiveLandscape.value = immersive
        settingsPrefs.edit().putBoolean(immersiveLandscapePrefsKey, immersive).apply()
    }

    // 打赏须知（投喂打赏页首次进入的确认弹窗）：「同意」后置位，之后不再弹。
    // key 登记在 SYNCED_SETTINGS_KEYS 中 —— 写盘即被音频设置同步监听器盖戳并调度云同步，
    // 所以这里不手动推同步；同账号在别的设备同步到该 key 后也不再弹。
    private val donationNoticeAgreedPrefsKey = "donation_notice_agreed"
    private val _donationNoticeAgreed = MutableStateFlow(
        settingsPrefs.getBoolean(donationNoticeAgreedPrefsKey, false)
    )
    val donationNoticeAgreedState: StateFlow<Boolean> = _donationNoticeAgreed.asStateFlow()
    fun agreeDonationNotice() {
        if (_donationNoticeAgreed.value) return
        _donationNoticeAgreed.value = true
        settingsPrefs.edit().putBoolean(donationNoticeAgreedPrefsKey, true).apply()
    }

    val syncEvents: SharedFlow<String> get() = sync.syncEvents

    private val coldSongs: ColdSongStorage = ColdSongStorage(
        application, viewModelScope,
        removeFromPlayback = { playback.removeColdStoredSong(it) },
        lookupItems = ::coldStorageCandidates,
    )
    val coldStorage get() = coldSongs.coldStorage
    private val visibility = LibraryVisibility(application, viewModelScope, coldStorage)
    private val library: MusicLibraryCatalog = MusicLibraryCatalog(
        LibrarySnapshotStore(application.filesDir), viewModelScope, visibility, ::isNetworkAvailable,
        syncFields = { items, covers -> songCache.scheduleSongFieldSync(items, covers) },
        enrichDependents = ::enrichLibraryDependents,
        refreshPlayingFields = { playback.refreshPlayingSongFields() },
        reportError = { _error.value = it },
    )
    private val libraryIndex get() = library.index
    private val songCache: LibrarySongCache by lazy {
        LibrarySongCache(
            application, viewModelScope,
            downloadedUri = { context, item -> downloads.findExistingDownloadedAudioUriByTitle(context, item.title, item.artist) },
            referencedLinks = library::referencedFieldLinks,
            invalidateMedia = { playback.invalidateMediaItemsCacheForKey(it) },
            onLyricsChanged = { reloadCurrent ->
                playback.invalidateLyrics()
                if (reloadCurrent) playback.refreshCurrentSongAfterLyricsInvalidation()
            },
            refreshPlayingFields = { playback.refreshPlayingSongFields() },
        )
    }

    val qukuList get() = library.qukuList
    val liveList get() = library.liveList
    val sliceList get() = library.sliceList
    val materialList get() = library.materialList

    /**
     * 未经屏蔽过滤的原始列表，只给「屏蔽歌手」页用。
     * 那一页需要列出全部歌手并原地打勾，被过滤后行会消失/换位（见 [MusicLibraryCatalog.rawQukuList]）。
     */
    val rawQukuList get() = library.rawQukuList
    val rawLiveList get() = library.rawLiveList
    val rawSliceList get() = library.rawSliceList
    val audioPageRefresh get() = library.audioPageRefresh
    private val favorites = MusicFavorites(
        application, viewModelScope, libraryIndex, cloudPrefs, settingsPrefs, cloudSyncMutex,
        scheduleCloudSync = { sync.scheduleCloudSync() },
        scheduleLibraryEnrichment = { library.scheduleEnrichment() },
    )

    val favoritesList = visibility.songs(favorites.musicItems)
    val favoritesLoaded: StateFlow<Boolean> get() = favorites.favoritesLoaded
    val fmFavoritesList = visibility.songs(favorites.radioItems)
    val favoriteInvalidEntries: StateFlow<List<InvalidFavorite>> get() = favorites.favoriteInvalidEntries

    val favoriteInvalidPrompt: StateFlow<List<InvalidFavorite>> get() = favorites.favoriteInvalidPrompt

    val favoriteKeys: StateFlow<List<String>> get() = favorites.favoriteKeys

    val fmFavoriteIndices: StateFlow<List<Int>> get() = favorites.fmFavoriteIndices

    val favoriteTimes: StateFlow<Map<String, Long>> get() = favorites.favoriteTimes

    private val history = MusicPlaybackHistory(
        application, viewModelScope, settingsPrefs, mgPrefs, visibility.blockedArtists, visibility.blockAccompaniment,
        libraryIndex, ::isHistoryFileOwner,
    )

    val fmHistoryList: StateFlow<List<MusicItem>> get() = history.fmHistoryList

    private val downloadedIndex = DownloadedMusicFiles(application, viewModelScope)
    val downloadedFiles get() = downloadedIndex.downloadedFiles

    private val cardHistory = ExchangedCardHistory(application)
    private val exchangeLocation = ExchangeLocationResolver(application)
    private val cardExchange = CardExchangeController(
        viewModelScope, cardHistory, exchangeLocation,
        myCard = { getMyIdentityCard() },
        onHistoryChanged = { sync.scheduleCloudSync(500L) },
    )
    val exchangedCards: StateFlow<List<IdentityCard>> get() = cardHistory.records

    val cardProfile: StateFlow<CardProfile> get() = account.cardProfile

    private val xiamen = XiamenMarksController(application, viewModelScope)
    val xiamenMarks: StateFlow<List<XiamenMarkedStore>> get() = xiamen.marks

    // 歌单云同步（2026-12-19）：歌单的全部写入口（建/删/改名/加曲/移曲）都在 MinePlaylistStore 里，
    // 它只认 Context、不认 ViewModel —— 与其逐个 UI 调用点补 scheduleCloudSync，不如在 Store 上
    // 挂一个 onChanged 钩子，由这里统一接到同步链路。replaceFromSync（云端合并写回）不触发它，
    // 否则每次拉取都会再推一次。
    init {
        com.sennagiapp.mgaide.data.mine.MinePlaylistStore.onChanged = { sync.scheduleCloudSync() }
    }

    val detectedCard: StateFlow<IdentityCard?> get() = cardExchange.detectedCard
    val showExchangeSuccess: StateFlow<Boolean> get() = cardExchange.showExchangeSuccess

    fun onCardDetected(card: IdentityCard) = cardExchange.onCardDetected(card)
    fun dismissCardExchange() = cardExchange.dismissCardExchange()
    fun confirmCardExchange() = cardExchange.confirmCardExchange()
    fun saveScannedCard(card: IdentityCard) = cardExchange.saveScannedCard(card)

    fun ensureXiamenMarksLoaded(force: Boolean = false) = xiamen.ensureLoaded(force)

    fun reloadXiamenMarks() = xiamen.ensureLoaded(force = true)

    fun alignXiamenMarksWithDishes(dishes: List<DishItem>) = xiamen.alignWithDishes(dishes)

    fun updateXiamenMark(item: DishItem, favorite: Boolean? = null, checkedIn: Boolean? = null) =
        xiamen.update(item, favorite, checkedIn)

    internal typealias UiGeoInfo = MvUiGeoInfo

    suspend fun resolveCurrentUiGeoInfoOrNull(): UiGeoInfo? = exchangeLocation.resolve()

    fun getMyIdentityCard(): IdentityCard? = account.getMyIdentityCard()
    val mgProfile: StateFlow<MgUserProfile?> get() = account.mgProfile
    val devMode: StateFlow<Boolean> get() = account.devMode
    val simulatedProfile: StateFlow<MgUserProfile?> get() = account.simulatedProfile

    suspend fun enterDeveloperMode(): Result<MgUserProfile> = account.enterDeveloperMode()
    fun startUserSimulation(uid: String, username: String, avatarUrl: String?) =
        account.startUserSimulation(uid, username, avatarUrl)
    fun exitUserSimulation() = account.exitUserSimulation()

    init {
        visibility.observe()
        sync.observeSettings { _donationNoticeAgreed.value = it }
        cardHistory.start(viewModelScope)
    }

    fun deleteExchangedCard(card: IdentityCard) = cardExchange.delete(card)
    suspend fun searchExchangedCards(query: String): List<IdentityCard> = cardHistory.search(query)
    fun saveExchangedCard(card: IdentityCard) = cardExchange.saveEdits(card)

    val currentUid: StateFlow<String?> get() = account.currentUid
    val mgMaobaLoading: StateFlow<Boolean> get() = account.maobaLoading
    val mgMaobaError: StateFlow<String?> get() = account.maobaError
    val mgMaobaHasMore: StateFlow<Boolean> get() = account.maobaHasMore
    val mgMaobaPosts: StateFlow<List<MgMaobaPost>> get() = account.maobaPosts

    fun refreshMgProfileFromPrefs() = account.refreshMgProfileFromPrefs()
    fun updateCardProfile(profile: CardProfile) = account.updateCardProfile(profile)
    fun mgRefreshMaobaPosts() = account.refreshPosts()
    fun mgLoadMoreMaobaPosts() = account.loadMorePosts()
    suspend fun mgLogin(account: String, password: String): Result<MgUserProfile> =
        this.account.mgLogin(account, password)
    fun requestLogout() = account.requestLogout()
    suspend fun mgLogout(): Result<Unit> = account.mgLogout()
    suspend fun refreshAvatar(): Result<Unit> = account.refreshAvatar()

    val listeningHistory: StateFlow<Map<String, Long>> get() = history.listeningHistory

    /**
     * 全量播放事件快照（年度总结用，2026-12-06）。
     *
     * 只暴露**只读快照**，不把 [com.sennagiapp.mgaide.data.history.PlayEventStore]
     * 整个递出去 —— 年度总结是纯读取 + 本地聚合，不应该拿到写入能力。
     * 聚合逻辑在 [com.sennagiapp.mgaide.data.history.AnnualReview]。
     */
    val playEvents: StateFlow<List<com.sennagiapp.mgaide.data.history.PlayEventEntity>>
        get() = history.playEventStore.events

    // Listening History View State
    internal typealias HistoryViewMode = MvHistoryViewMode

    val historyViewMode: StateFlow<HistoryViewMode> get() = history.historyViewMode

    val historySelectedDate: StateFlow<java.time.LocalDate> get() = history.historySelectedDate

    val historyAvailableDates: StateFlow<List<java.time.LocalDate>> get() = history.historyAvailableDates

    fun setHistoryViewMode(mode: HistoryViewMode) =
        history.setHistoryViewMode(mode)

    fun resetHistoryToToday() =
        history.resetHistoryToToday()

    fun setHistorySelectedDate(date: java.time.LocalDate) =
        history.setHistorySelectedDate(date)

    fun nextHistoryDate() =
        history.nextHistoryDate()

    fun prevHistoryDate() =
        history.prevHistoryDate()

    // Extended Statistics Data Model
    internal typealias ExtendedHistoryStats = MvExtendedHistoryStats

    val currentHistoryStats: StateFlow<ExtendedHistoryStats> get() = history.currentHistoryStats

    val historyStatsCache: StateFlow<Map<java.time.LocalDate, ExtendedHistoryStats>> get() = history.historyStatsCache

    // Detailed Playback History
    internal typealias PlaybackRecord = MvPlaybackRecord

    // Statistics Data Model
    internal typealias ListeningStatistics = MvListeningStatistics

    val playbackHistory: StateFlow<List<PlaybackRecord>> get() = history.playbackHistory

    val playbackHistoryLoaded: StateFlow<Boolean> get() = history.playbackHistoryLoaded

    internal typealias MonthListeningSummary = MvMonthListeningSummary

    val thisMonthListeningSummary: StateFlow<MonthListeningSummary> get() = history.thisMonthListeningSummary

    val listeningStats: StateFlow<ListeningStatistics> get() = history.listeningStats

    private val watched = WatchedEpisodes(application, viewModelScope)
    val watchedEpisodes get() = watched.watchedEpisodes
    fun markAsWatched(item: MusicItem) = watched.markAsWatched(item)
    fun ensureWatchedEpisodesLoaded() = watched.ensureWatchedEpisodesLoaded()

    val songCacheUpdated get() = songCache.songCacheUpdated
    val isLoading get() = library.isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val currentSong: StateFlow<MusicItem?> get() = playback.currentSong

    val displaySong: StateFlow<MusicItem?> get() = playback.displaySong

    /** 歌名/歌手秒切流：不做 300ms 去抖，快切时标题立刻跟上（封面仍走 [displaySong]）。 */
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

    val albumSpeedListenList get() = library.albumSpeedListenList
    private val discovery = LibraryDiscovery(viewModelScope, library, favoritesList)
    val randomKeys get() = discovery.randomKeys
    val randomRecommendationList get() = discovery.randomRecommendationList
    fun updateRandomKeys(musicList: List<MusicItem>) = discovery.updateRandomKeys(musicList)
    fun reshuffleRandomRecommendation(musicList: List<MusicItem>) = discovery.reshuffleRandomRecommendation(musicList)

    init {
        library.start()
        ensureFavoritesLoaded()

        // 恢复上次退出前正在播放的歌曲、播放列表和进度（暂停状态），首次启动无数据则保持 null
        playback.restoreSession()
        coldSongs.loadColdStorage()

        account.syncOnStartup()
        playback.observePlayback()
        // 冷启动 ANR 根源：viewModelScope 默认 Main，同步的「应用远端数据 + 推送序列化」
        // 全部压在主线程（ANR 栈顶 n3=libraryIndex.findBestLibraryMatch 全库扫描）。整条管线挪到
        // Default，主线程只消费最终 StateFlow。
        sync.startBackendObserver()

        account.startObservingPreferences()
    }

    fun clearListeningAndPlaybackHistory() =
        history.clearListeningAndPlaybackHistory()

    fun deletePlaybackRecord(timestamp: Long) =
        history.deletePlaybackRecord(timestamp)

    fun deletePlaybackRecordsByStableKey(stableKey: String) =
        history.deletePlaybackRecordsByStableKey(stableKey)

    fun ensureListeningHistoryLoaded(force: Boolean = false) =
        history.ensureListeningHistoryLoaded(force)

    /**
     * 听歌历史 / 播放记录文件的「属主」判定。
     *
     * 属主 = 应用级共享实例（MGAideApplication.sharedMusicViewModel，HomeScreen 用它连接播放器、
     * 累计听歌时长）。导航条目里用 viewModel() 拿到的其它实例从未加载过历史，一旦落盘就会用
     * 空快照覆盖文件 —— 这是"开关悬浮歌词 / MCP 后听歌时长清零"的根因。
     * 该共享实例由 Application 直接构造、不属于任何 ViewModelStore，onCleared 永不触发，
     * 因此 onCleared 里的落盘历史上只会由"空实例"执行。
     */
    private fun isHistoryFileOwner(): Boolean {
        val owner = runCatching { com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel }
            .getOrNull() ?: return true // 应用未就绪时保持原行为，避免误禁写
        return owner === this
    }

    fun ensurePlaybackHistoryLoaded() =
        history.ensurePlaybackHistoryLoaded()

    /**
     * 2026-12-15：把事件表里的封面链接刷新成曲库当前值（云端换源后历史页封面还能加载）。
     * 只改内存事件 + 刷新投影，不写盘；由听歌记录页进入时调用。
     */
    fun syncHistoryMetadataWithLibrary() {
        history.syncMetadataWithLibrary(library.rawSongs().toList())
    }

    fun addPlaybackHistory(item: MusicItem) =
        history.addPlaybackHistory(item)

    fun referencedFieldLinks(): Pair<Set<String>, Set<String>> = library.referencedFieldLinks()
    fun fieldCacheStats(): FieldCache.Stats = songCache.fieldCacheStats()
    fun pruneFieldCache(): Long = songCache.pruneFieldCache()

    fun loadDownloadedFiles() = downloadedIndex.loadDownloadedFiles()
    fun ensureDownloadedFilesLoaded(force: Boolean = false) = downloadedIndex.ensureDownloadedFilesLoaded(force)

    private suspend fun enrichLibraryDependents() {
        favorites.awaitFavoritesLoaded()
        favorites.refreshFavoritesFromCurrentLists()
        favorites.saveFavorites(isFM = false)
        favorites.saveFavorites(isFM = true)
        runCatching { history.sanitizeHistoryPlaceholders() }
        // 云端换源后：曲库拉到新链接，事件表里的封面快照要跟上（只改内存，不写盘）
        runCatching { syncHistoryMetadataWithLibrary() }
    }

    fun unfavorite(item: MusicItem) =
        favorites.unfavorite(item)

    fun removeInvalidFavorites(entries: List<InvalidFavorite>) =
        favorites.removeInvalidFavorites(entries)

    fun dismissInvalidFavoritesPrompt() =
        favorites.dismissInvalidFavoritesPrompt()

    fun isMaterial(item: MusicItem): Boolean = library.isMaterial(item)
    val searchResults get() = discovery.searchResults
    fun search(query: String, targetList: List<MusicItem>? = null) = discovery.search(query, targetList)

    internal typealias CategorizedSearchResult = MvCategorizedSearchResult
    fun searchAll(query: String): CategorizedSearchResult = discovery.searchAll(query)

    fun initializePlayer() = playback.initializePlayer()

    fun playMusic(item: MusicItem, playlist: List<MusicItem>) = playback.playMusic(item, playlist)

    /** 带音量渐入的点播（年度总结「查收 → 播放年度单曲」用，2026-12-06） */
    fun playMusicFadeIn(item: MusicItem, playlist: List<MusicItem>) =
        playback.playMusicFadeIn(item, playlist)

    /** MediaController 是否已连上（年度总结自动开播的前置条件，见 [MusicPlaybackController]）。 */
    val mediaControllerReady get() = playback.mediaControllerReady

    val playbackDemoMode: StateFlow<Boolean> get() = playback.playbackDemoMode

    val playbackDemoPlaying: StateFlow<Boolean> get() = playback.playbackDemoPlaying

    val playbackDemoRequested: StateFlow<Boolean> get() = playback.playbackDemoRequested

    fun enterPlaybackDemo() = playback.enterPlaybackDemo()

    fun exitPlaybackDemo() = playback.exitPlaybackDemo()

    fun coldStorageSong(item: MusicItem, unlockTime: Long) = coldSongs.coldStorageSong(item, unlockTime)
    fun isColdStored(item: MusicItem): Boolean = coldSongs.isColdStored(item)
    fun unfreezeColdStorage(stableKey: String) = coldSongs.unfreezeColdStorage(stableKey)
    fun coldStorageEntriesSnapshot(): List<ColdStorageEntry> = coldSongs.coldStorageEntriesSnapshot()

    private fun coldStorageCandidates(): Sequence<MusicItem> =
        library.rawSongs() + favorites.rawMusicItems.asSequence() +
            favorites.rawRadioItems.asSequence() + playback.rawPlaylist().asSequence()

    fun togglePlayPause() = playback.togglePlayPause()

    fun pausePlayback() = playback.pausePlayback()

    fun pauseWithoutAutoNext() = playback.pauseWithoutAutoNext()

    fun seekTo(position: Long) = playback.seekTo(position)

    fun togglePlayMode() = playback.togglePlayMode()

    fun movePlaylistItem(fromIndex: Int, toIndex: Int) = playback.movePlaylistItem(fromIndex, toIndex)

    fun removePlaylistItem(index: Int) = playback.removePlaylistItem(index)

    internal typealias DownloadTask = com.sennagiapp.mgaide.download.DownloadTask
    internal typealias DownloadTaskState = com.sennagiapp.mgaide.download.DownloadTaskState
    private val downloads by lazy {
        MusicDownloads(getApplication(), viewModelScope, { playback.rawPlaylist() },
            libraryIndex::enrichMusicItemFromLibrary, songCache::cacheDownloadedMusic, downloadedIndex::loadDownloadedFiles)
    }

    val downloadTasks get() = downloads.downloadTasks
    val downloadState get() = downloads.downloadState
    val downloadProgress get() = downloads.downloadProgress
    val currentDownloadItem get() = downloads.currentDownloadItem
    val downloadSpeed get() = downloads.downloadSpeed
    val downloadEtaSeconds get() = downloads.downloadEtaSeconds

    fun getFileName(item: MusicItem) = downloads.getFileName(item)
    fun getMusicFile(filename: String) = downloads.getMusicFile(filename)
    fun isFileExists(item: MusicItem) = downloads.isFileExists(item)
    fun cancelMusicDownload(item: MusicItem) = downloads.cancelMusicDownload(item)
    fun cancelDownloadTask(taskId: String) = downloads.cancelDownloadTask(taskId)
    fun downloadCachedMusic(context: Context, item: MusicItem) = downloads.downloadCachedMusic(item)
    fun downloadMusicWithProgress(context: Context, item: MusicItem, onSuccess: () -> Unit) =
        downloads.downloadMusicWithProgress(item, onSuccess)
    fun downloadGenericFile(context: Context, url: String, fileName: String, mimeType: String?, onSuccess: () -> Unit) =
        downloads.downloadGenericFile(url, fileName, mimeType, onSuccess)

    private val fileSharing by lazy { SongFileSharing(getApplication(), viewModelScope, downloads) }
    val shareState: StateFlow<ShareButtonState> get() = fileSharing.state
    val shareProgress: StateFlow<Float> get() = fileSharing.progress

    fun resetShareState() = fileSharing.reset()

    fun downloadForShare(context: Context, item: MusicItem, onDownloadComplete: (Uri) -> Unit) =
        fileSharing.share(item, onDownloadComplete)

    fun playNext() = playback.playNext()

    fun playPrevious() = playback.playPrevious()

    fun addToNext(item: MusicItem) = playback.addToNext(item)

    fun fetchAllLists(force: Boolean = true, eagerNonCritical: Boolean = true) =
        library.fetchAllLists(force, eagerNonCritical)
    fun refreshAudioPage() = library.refreshAudioPage()
    // 然后在另一个设备上导入进去做到数据手动迁移」）============
    // 与云同步同一套合并口径：收藏按 key 并集、播放明细按 (ts|songKey) 去重、
    // 听歌时长按天取大、曲库各档只在本地为空时整包落盘。入口见 data/backup/MgaideBackup.kt。

    internal fun backupMusicSnapshot() = BackupMusicSnapshot(
        favorites = favoritesList.value,
        fmFavorites = fmFavoritesList.value,
        quku = qukuList.value,
        live = liveList.value,
        slice = sliceList.value,
        material = materialList.value,
        playback = playbackHistory.value,
        listening = listeningHistory.value,
    )

    override fun importLibraryIfEmpty(section: BackupLibrary, items: List<MusicItem>): Boolean =
        library.importIfEmpty(section, items)

    override fun importFavoritesMerge(items: List<MusicItem>, fm: Boolean): Int =
        favorites.importFavoritesMerge(items, fm)

    /**
     * 曲库单档整包写入（section = "Quku" / "Live" / "Slice" / "Material"）。
     * 只在本地为空时由导入调用，并同步刷内容快照，保证重启后仍在。
     */
    fun importLibrarySection(section: String, items: List<MusicItem>) = library.importSection(section, items)

    override fun importPlaybackHistoryMerge(records: List<PlaybackRecord>): Int =
        history.importPlaybackHistoryMerge(records)

    override fun importListeningHistoryMerge(map: Map<String, Long>): Int =
        history.importListeningHistoryMerge(map)

    /** 雷达私聊 / 擦肩留言并集导入，返回新增条数。 */
    override fun importRadarMerge(
        chats: Map<String, List<RadarChat.ChatMessage>>,
        captures: List<RadarCaptureRecord>,
    ): Int {
        if (chats.isEmpty() && captures.isEmpty()) return 0
        val ctx = getApplication<Application>()
        val addedChats = runCatching { RadarChat.mergeImported(ctx, chats) }.getOrDefault(0)
        return addedChats + RadarCaptureStore.importBackup(ctx, captures)
    }

    fun isNetworkAvailable(): Boolean {
        return runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE)
                as android.net.ConnectivityManager
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun isFM(item: MusicItem): Boolean =
        libraryIndex.isFM(item)

    fun toggleFavorite(item: MusicItem) =
        favorites.toggleFavorite(item)

    fun clearAllFavorites() =
        favorites.clearAllFavorites()

    fun clearAllFmFavorites() =
        favorites.clearAllFmFavorites()

    fun isFavorite(item: MusicItem): Boolean =
        favorites.isFavorite(item)

    fun ensureFavoritesLoaded(force: Boolean = false) =
        favorites.ensureFavoritesLoaded(force)

    fun requestSyncNow() =
        sync.requestSyncNow()

    fun requestSyncIfStale(minIntervalMs: Long = 60_000L) =
        sync.requestSyncIfStale(minIntervalMs)

    fun disableCloudSyncNow() =
        sync.disableCloudSyncNow()

    fun sendHomeCardViaGatt(context: Context, targetDevice: NearbyCardTransport.NearbyDevice, myCard: IdentityCard) =
        sync.sendHomeCardViaGatt(context, targetDevice, myCard)

    fun ensureFmHistoryLoaded(force: Boolean = false) =
        history.ensureFmHistoryLoaded(force)

    fun addFmHistory(item: MusicItem) =
        history.addFmHistory(item)

    fun downloadMusic(item: MusicItem) = downloads.enqueuePublicDownload(item) { _error.value = it }

    suspend fun downloadMusicForShare(item: MusicItem, onProgress: (Float) -> Unit): Uri =
        fileSharing.prepareAudio(item, onProgress)

    // ── 编辑态「发送」：多首下载 → 系统分享（2026-12-12）────────────────────────
    // 用户口径「点击发送后要进行所有文件下载，下载之后才弹出系统分享弹窗进行分享。
    // 下载时要弹出进度弹窗……底部只放一个取消下载」。
    // 与单曲分享共用 [SongFileSharing.prepareAudio]：已下载的直接返回 MediaStore Uri，
    // 只有缺的那几首真正走网络。
    /** 批量发送的进度：已完成首数 / 总首数（含正在下载那一首的内部进度）。 */
    private val _batchShareProgress = kotlinx.coroutines.flow.MutableStateFlow(0f)
    val batchShareProgress: StateFlow<Float> = _batchShareProgress.asStateFlow()

    /** 批量发送是否正在进行（驱动进度弹窗显隐）。 */
    private val _batchShareRunning = kotlinx.coroutines.flow.MutableStateFlow(false)
    val batchShareRunning: StateFlow<Boolean> = _batchShareRunning.asStateFlow()

    private var batchShareJob: kotlinx.coroutines.Job? = null

    /**
     * 依次把 [items] 全部准备成可分享的 Uri 后回调 [onReady]；任一首失败则整体回调 null。
     * 调用方负责在弹窗「取消下载」时执行 [cancelBatchShare]。
     */
    fun shareBatch(items: List<MusicItem>, onReady: (List<Uri>?) -> Unit) {
        if (items.isEmpty()) {
            onReady(emptyList())
            return
        }
        batchShareJob?.cancel()
        batchShareJob = viewModelScope.launch {
            _batchShareRunning.value = true
            _batchShareProgress.value = 0f
            val uris = ArrayList<Uri>(items.size)
            try {
                items.forEachIndexed { index, item ->
                    val base = index.toFloat() / items.size
                    val span = 1f / items.size
                    // 已下载的直接跳到下一首；缺的按单曲进度在区间内推进
                    val uri = fileSharing.prepareAudio(item) { p ->
                        val sub = if (p < 0f) 0f else p
                        _batchShareProgress.value = (base + sub * span).coerceIn(0f, 1f)
                    }
                    uris.add(uri)
                    _batchShareProgress.value = ((index + 1).toFloat() / items.size).coerceIn(0f, 1f)
                }
                _batchShareRunning.value = false
                onReady(uris)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                // 取消：状态由 cancelBatchShare 复位，这里不再回调
                throw cancelled
            } catch (error: Exception) {
                error.printStackTrace()
                _batchShareRunning.value = false
                onReady(null)
            }
        }
    }

    /** 取消批量发送（进度弹窗「取消下载」）。 */
    fun cancelBatchShare() {
        batchShareJob?.cancel()
        batchShareJob = null
        _batchShareRunning.value = false
        _batchShareProgress.value = 0f
    }

    val previewState: StateFlow<String?> get() = playback.previewState

    val previewProgress: StateFlow<Float> get() = playback.previewProgress

    fun playPreview(url: String) = playback.playPreview(url)

    fun stopPreview() = playback.stopPreview()

    override fun onCleared() {
        account.close()
        visibility.close()
        playback.stopLyricsOutputs()
        sync.close()

        // 历史落盘只允许属主执行。属主是 Application 直接构造的共享实例（不属于任何
        // ViewModelStore，onCleared 永不触发），因此这段代码实际只可能被导航作用域创建的
        // 副本执行 —— 而副本从未加载历史，落盘就是用空快照覆盖文件（听歌时长清零的根因）。
        history.flushOnOwnerCleared()
        super.onCleared()
        playback.releasePlayers()
    }
}

/** 冷藏管理条目：stableKey + 歌曲条目 + 解锁时间戳（毫秒） */
data class ColdStorageEntry(val key: String, val item: MusicItem, val unlockTime: Long)
