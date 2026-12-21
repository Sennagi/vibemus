package com.sennagiapp.mgaide.viewmodel.library

import com.sennagiapp.mgaide.data.backup.BackupLibrary
import com.sennagiapp.mgaide.data.library.incrementalMusicList
import com.sennagiapp.mgaide.data.local.AppDispatchers
import com.sennagiapp.mgaide.data.local.LibraryContentSnapshot
import com.sennagiapp.mgaide.data.local.LibrarySnapshotStore
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.viewmodel.AudioPageRefreshState
import com.sennagiapp.mgaide.viewmodel.MusicLibraryIndex
import com.sennagiapp.mgaide.viewmodel.MvMusicCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class MusicLibraryCatalog(
    private val snapshotStore: LibrarySnapshotStore,
    private val scope: CoroutineScope,
    visibility: LibraryVisibility,
    private val isNetworkAvailable: () -> Boolean,
    private val syncFields: (List<MusicItem>, List<String>) -> Unit,
    private val enrichDependents: suspend () -> Unit,
    private val refreshPlayingFields: () -> Unit,
    private val reportError: (String?) -> Unit,
) {
    private val raw = MvMusicCatalog.entries.associateWith { MutableStateFlow(emptyList<MusicItem>()) }
    private fun source(catalog: MvMusicCatalog) = raw.getValue(catalog)
    val index = MusicLibraryIndex(source(MvMusicCatalog.QUKU), source(MvMusicCatalog.LIVE),
        source(MvMusicCatalog.SLICE), source(MvMusicCatalog.MATERIAL))
    val qukuList = visibility.songs(source(MvMusicCatalog.QUKU))
    val liveList = visibility.songs(source(MvMusicCatalog.LIVE))
    val sliceList = visibility.songs(source(MvMusicCatalog.SLICE))
    val materialList = visibility.songs(source(MvMusicCatalog.MATERIAL))

    /**
     * **未经屏蔽过滤**的曲库/活动/切片列表（2026-12-08 用户「屏蔽歌手页的逻辑不对，
     * 勾选了就在那里显示就行了，不用从列表中去除」）。
     *
     * 屏蔽歌手页要列出「所有歌手」，勾选只是打标记。它原先读 [qukuList] —— 那是
     * 经 [LibraryVisibility.songs] 过滤后的结果：一旦勾选，该歌手的歌全部被滤掉，
     * 歌手就从列表里消失，然后被末尾「已屏蔽但曲库已无」的兜底行接住，
     * 看起来像「勾了就跑到最下面」。改成读这份原始列表，勾选前后列表内容和顺序都不变。
     */
    val rawQukuList get() = source(MvMusicCatalog.QUKU)
    val rawLiveList get() = source(MvMusicCatalog.LIVE)
    val rawSliceList get() = source(MvMusicCatalog.SLICE)
    private val albums = AlbumCatalog(scope, visibility, syncFields)
    val albumSpeedListenList = albums.visibleAlbums
    private val fetchJobs = mutableMapOf<MvMusicCatalog, Job>()
    private var deferredFetch: Job? = null
    private var enrichment: Job? = null
    private var snapshotSave: Job? = null
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun rawSongs(): Sequence<MusicItem> = raw.values.asSequence().flatMap { it.value.asSequence() }

    fun isMaterial(item: MusicItem) = source(MvMusicCatalog.MATERIAL).value.any { it.stableKey() == item.stableKey() }

    fun start() {
        albums.refresh()
        // ⚠️ 用 AppDispatchers.BackgroundIo 而不是 Dispatchers.IO：这是冷启动期的
        // 快照读取 + 全库字段同步，属于「用户看不见但需要跑」的活。IO 池的线程是
        // THREAD_PRIORITY_DEFAULT，与 UI 渲染同档 —— 8 核被启动期 7 个后台任务占满时，
        // 渲染线程只能排队，用户摸到的就是「刚打开那会儿卡」。
        // 降两档到 BACKGROUND 后，只在 CPU 有空时被调度：滑动优先、不动时照常满速。
        scope.launch(AppDispatchers.BackgroundIo) {
            delay(2_000L)
            val snapshot = snapshotStore.read() ?: return@launch
            val items = snapshot.quku.orEmpty() + snapshot.live.orEmpty() + snapshot.slice.orEmpty()
            if (items.isNotEmpty()) syncFields(items, emptyList())
        }
    }

    fun fetchAllLists(force: Boolean, eagerNonCritical: Boolean) {
        _isLoading.value = true
        reportError(null)
        fetch(MvMusicCatalog.QUKU, force)
        deferredFetch?.cancel()
        if (eagerNonCritical) {
            fetchSecondary(force)
        } else {
            deferredFetch = scope.launch {
                delay(1_800)
                fetchSecondary(false)
            }
        }
    }

    private fun fetchSecondary(force: Boolean) {
        fetch(MvMusicCatalog.LIVE, force)
        fetch(MvMusicCatalog.SLICE, force)
        fetch(MvMusicCatalog.MATERIAL, force)
    }

    private fun fetch(catalog: MvMusicCatalog, force: Boolean): Job? = synchronized(fetchJobs) {
        val primary = catalog == MvMusicCatalog.QUKU
        val target = source(catalog)
        if (!force && target.value.isNotEmpty()) {
            if (primary) _isLoading.value = false
            return@synchronized null
        }
        fetchJobs[catalog]?.takeIf { it.isActive } ?: scope.launch(Dispatchers.IO) {
            try {
                if (!isNetworkAvailable()) {
                    loadContentSnapshotIntoEmptyLists()
                    return@launch
                }
                val service = RetrofitClient.apiService
                val items = when (catalog) {
                    MvMusicCatalog.QUKU -> service.getMusicList()
                    MvMusicCatalog.LIVE -> service.getLiveList()
                    MvMusicCatalog.SLICE -> service.getSliceList()
                    MvMusicCatalog.MATERIAL -> service.getMaterialList()
                }.sortedByDescending { it.index ?: 0 }
                target.update { incrementalMusicList(it, items) }
                if (primary) _isLoading.value = false
                if (catalog != MvMusicCatalog.MATERIAL) syncFields(items, emptyList())
                persistContentSnapshot()
                scheduleEnrichment()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                e.printStackTrace()
                loadContentSnapshotIntoEmptyLists()
                if (primary && target.value.isEmpty()) reportError(e.message)
            } finally {
                if (primary) _isLoading.value = false
            }
        }.also { fetchJobs[catalog] = it }
    }

    // ── 音频页下拉刷新（2026-11-04 用户口径：先检查各个 JSON 内容新旧，再给「已最新 / 加载中 xx/xx / 更新了 xx 首」）──
    private val _audioPageRefresh = MutableStateFlow(AudioPageRefreshState())
    val audioPageRefresh: StateFlow<AudioPageRefreshState> = _audioPageRefresh.asStateFlow()
    private var audioPageRefreshJob: Job? = null
    fun refreshAudioPage() {
        if (audioPageRefreshJob?.isActive == true) return
        audioPageRefreshJob = scope.launch {
            val before = audioPageSongSnapshot()
            val changedKeys = HashSet<String>()
            val total = 5
            var progress = 0
            _audioPageRefresh.value = AudioPageRefreshState(running = true, progress = 0, total = total)

            // 拉一个源 → 等它真正落地 → 再比对一次全量快照（跨源重复的歌只算一次）
            suspend fun pull(job: Job?) {
                job?.join()
                progress++
                // 新条目落地后立刻与「正在播的那一首」对账：mini 播放器显示的是 _currentSong，
                // 不换的话它会一直停在旧封面旧歌名（列表只换列表，不动正在播的这份）。
                refreshPlayingFields()
                collectChangedSongs(before, audioPageSongSnapshot(), changedKeys)
                _audioPageRefresh.value = AudioPageRefreshState(
                    running = true,
                    progress = progress,
                    total = total,
                    changedCount = changedKeys.size,
                    hasChanges = changedKeys.isNotEmpty()
                )
            }

            for (catalog in MvMusicCatalog.entries) pull(fetch(catalog, force = true))
            pull(albums.refresh())
            val hasChanges = changedKeys.isNotEmpty()
            _audioPageRefresh.value = AudioPageRefreshState(
                running = true,
                progress = total,
                total = total,
                changedCount = changedKeys.size,
                hasChanges = hasChanges,
                finished = true
            )
            // 没变化：让「内容已最新」在转圈下面停留一下，否则一闪而过看不见
            if (!hasChanges) delay(700)
            _audioPageRefresh.value = _audioPageRefresh.value.copy(running = false)
        }
    }

    /** 音频页当下全部歌曲的 key→条目快照（曲库 / 活动 / 切片 / 素材 / 专辑速推内的歌） */
    private fun audioPageSongSnapshot(): Map<String, MusicItem> {
        val map = LinkedHashMap<String, MusicItem>()
        for (item in rawSongs()) {
            val key = item.stableKey().trim()
            if (key.isNotEmpty()) map[key] = item
        }
        for (album in albums.rawAlbums.value) {
            for (item in album.songs) {
                val key = item.stableKey().trim()
                if (key.isNotEmpty()) map[key] = item
            }
        }
        return map
    }

    /** 旧快照 vs 新快照：按 stableKey 对齐，统计新增 + 字段有变化的歌曲 */
    private fun collectChangedSongs(
        before: Map<String, MusicItem>,
        after: Map<String, MusicItem>,
        into: MutableSet<String>
    ) {
        for ((key, item) in after) {
            val prev = before[key]
            if (prev == null || prev != item) into.add(key)
        }
    }

    fun referencedFieldLinks(): Pair<Set<String>, Set<String>> {
        val covers = HashSet<String>()
        val lyrics = HashSet<String>()
        fun take(item: MusicItem) {
            item.cover?.trim()?.takeIf { it.startsWith("http") }?.let { covers.add(it) }
            item.lyrics?.trim()?.takeIf { it.startsWith("http") }?.let { lyrics.add(it) }
        }
        rawSongs().forEach(::take)
        for (album in albums.rawAlbums.value) {
            album.cover.trim().takeIf { it.startsWith("http") }?.let { covers.add(it) }
            for (song in album.songs) take(song)
        }
        return covers to lyrics
    }


    /** Local imports and offline fallback only fill an empty RAW catalog, even when a UI filter hides everything. */
    fun importIfEmpty(section: BackupLibrary, items: List<MusicItem>): Boolean {
        val catalog = when (section) {
            BackupLibrary.Quku -> MvMusicCatalog.QUKU
            BackupLibrary.Live -> MvMusicCatalog.LIVE
            BackupLibrary.Slice -> MvMusicCatalog.SLICE
            BackupLibrary.Material -> MvMusicCatalog.MATERIAL
        }
        val target = source(catalog)
        if (!target.compareAndSet(emptyList(), items)) return false
        if (items.isNotEmpty()) onImported(catalog)
        return true
    }

    fun importSection(section: String, items: List<MusicItem>) {
        if (items.isEmpty()) return
        val catalog = when (section) {
            "Quku" -> MvMusicCatalog.QUKU
            "Live" -> MvMusicCatalog.LIVE
            "Slice" -> MvMusicCatalog.SLICE
            "Material" -> MvMusicCatalog.MATERIAL
            else -> return
        }
        source(catalog).value = items
        onImported(catalog)
    }

    private fun onImported(catalog: MvMusicCatalog) {
        persistContentSnapshot()
        if (catalog == MvMusicCatalog.QUKU) scheduleEnrichment()
    }

    @Synchronized
    private fun persistContentSnapshot() {
        snapshotSave?.cancel()
        snapshotSave = scope.launch(Dispatchers.IO) {
            runCatching {
                snapshotStore.write {
                    LibraryContentSnapshot(
                        savedAt = System.currentTimeMillis(),
                        quku = source(MvMusicCatalog.QUKU).value,
                        live = source(MvMusicCatalog.LIVE).value,
                        slice = source(MvMusicCatalog.SLICE).value,
                        material = source(MvMusicCatalog.MATERIAL).value,
                    )
                }
            }
        }
    }

    private fun loadContentSnapshotIntoEmptyLists() {
        val snapshot = snapshotStore.read() ?: return
        fun restore(catalog: MvMusicCatalog, songs: List<MusicItem>?) {
            if (!songs.isNullOrEmpty()) source(catalog).compareAndSet(emptyList(), songs)
        }
        restore(MvMusicCatalog.QUKU, snapshot.quku)
        restore(MvMusicCatalog.LIVE, snapshot.live)
        restore(MvMusicCatalog.SLICE, snapshot.slice)
        restore(MvMusicCatalog.MATERIAL, snapshot.material)
        if (source(MvMusicCatalog.QUKU).value.isNotEmpty()) scheduleEnrichment()
    }

    @Synchronized
    fun scheduleEnrichment(): Job {
        enrichment?.cancel()
        // ⚠️ 低优先级：delay 500ms 后跑 enrichDependents() —— 全库富化，是纯 CPU 密集扫描。
        // 实测它在冷启动 T+2s 前后会单线程吃掉半个核（top -H 抓到 DefaultDispatcher 59.2%），
        // 而那是用户最可能刚开始滑首页的时刻。降两档后只在 CPU 有空时跑。
        return scope.launch(AppDispatchers.Background) {
            delay(500)
            awaitLibraryLoaded()
            enrichDependents()
        }.also { enrichment = it }
    }

    suspend fun awaitLibraryLoaded() {
        var waited = 0L
        while (raw.values.any { it.value.isEmpty() } && waited < 30_000L) {
            delay(100L)
            waited += 100L
        }
    }
}
