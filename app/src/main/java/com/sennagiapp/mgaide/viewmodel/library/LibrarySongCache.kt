package com.sennagiapp.mgaide.viewmodel.library

import android.app.Application
import android.content.Context
import android.net.Uri
import com.sennagiapp.mgaide.data.local.AppDispatchers
import com.sennagiapp.mgaide.data.local.FieldCache
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.local.SongFieldSync
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.network.AppHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

internal class LibrarySongCache(
    private val app: Application,
    private val scope: CoroutineScope,
    private val downloadedUri: (Context, MusicItem) -> Uri?,
    private val referencedLinks: () -> Pair<Set<String>, Set<String>>,
    private val invalidateMedia: (String) -> Unit,
    private val onLyricsChanged: (reloadCurrent: Boolean) -> Unit,
    private val refreshPlayingFields: () -> Unit,
) {
    private val httpClient = AppHttp.client

    // ============ 播放过的歌曲本地缓存 ============
    // 正在写缓存的 key（单飞去重）；写完/删除后 bump songCacheUpdated 让管理页刷新
    private val cachingKeys = java.util.Collections.synchronizedSet(HashSet<String>())
    /** 字段更新后的整份重载串行执行：一次列表刷新可能命中很多条，不能同时开几十个下载 */
    private val recacheLock = Mutex()
    private val _songCacheUpdated = MutableStateFlow(0L)
    val songCacheUpdated: StateFlow<Long> = _songCacheUpdated.asStateFlow()

    // ============ 云端 JSON 字段级缓存队列 ============
    // 抓取回来的条目逐个做「字段同步」：链接没变的字段直接用缓存文件，变了的才重新拉。
    // 多个列表（曲库/活动/切片/素材）先后到达共用同一条队列，避免后到的取消先到的。
    private val fieldSyncQueue = LinkedHashMap<String, MusicItem>()
    private val fieldSyncCoverQueue = LinkedHashSet<String>()
    private var fieldSyncJob: Job? = null
    private var fieldSyncBumpedAt = 0L

    /**
     * 播放过的歌自动缓存：音频 + meta.json（完整原始歌曲 JSON，云端 url 原样保留）+
     * 封面 + 歌词。下次播放同一首时 getOrBuildMediaItems 直接用本地文件 URI，
     * 不再走云端在线。已在缓存/正在写入时跳过（单飞）。
     */
    fun cachePlayedSong(item: MusicItem) {
        val url = item.url?.takeIf { it.startsWith("http") } ?: return
        val key = item.stableKey()
        if (key.isBlank()) return
        scope.launch(Dispatchers.IO) {
            val context = app
            // 已缓存且缓存的字段与当前条目一致才算命中；字段变过（标题/艺人/封面/
            // 歌词/音源）就当成没缓存——整份重下，而不是留着旧的不动
            //（2026-11-04 用户口径"已经缓存了的歌曲，如果有字段更新了要完全重载一遍"）。
            val cachedMeta = SongCache.cachedMetaOrNull(context, key)
            val stale = SongFieldSync.contentChanged(cachedMeta, item)
            if (SongCache.hasAudio(context, key) && !stale) return@launch
            if (!cachingKeys.add(key)) return@launch
            try {
                val audio = runCatching {
                    val request = Request.Builder().url(url).build()
                    httpClient.newCall(request).execute().use { response ->
                        val body = response.body
                        if (!response.isSuccessful || body == null) return@use null
                        SongCache.writeAudio(
                            context,
                            key,
                            SongCache.audioExtensionFromUrl(url),
                            body.byteStream()
                        )
                    }
                }.getOrNull()
                if (audio != true) {
                    // 音频没下完整就不留半截条目（meta.json 未写，扫描时不可见）
                    return@launch
                }
                // meta.json 写在音频之后：完整条目的判定依据
                SongCache.writeMeta(context, key, item)
                // 封面 / 歌词尽力而为，失败不影响条目成立；字段变过则强制重写
                cacheCoverAndLyrics(context, key, item, force = stale)
                // 同一列表实例此前构建的 MediaItem 可能仍是云端 URI，
                // 失效化后下次 playMusic 重建队列即用本地文件
                invalidateMedia(key)
                _songCacheUpdated.value = System.currentTimeMillis()
            } finally {
                cachingKeys.remove(key)
            }
        }
    }

    /**
     * 尽力缓存封面与歌词（http 源），失败不影响条目成立。
     *
     * @param force 字段更新后的整体重载：不判旧文件，直接按当前链接覆盖写一遍
     *   （链接被云端删掉时把旧文件删掉）。非 force 才走"已有就跳过"的老逻辑。
     */
    private fun cacheCoverAndLyrics(
        context: android.content.Context,
        key: String,
        item: MusicItem,
        force: Boolean = false
    ) {
        if (force) {
            SongFieldSync.rewriteEntryFieldFiles(context, httpClient, key, item)
            return
        }
        item.cover?.takeIf { it.startsWith("http") && SongCache.coverUri(context, key) == null }?.let { coverUrl ->
            runCatching {
                val request = Request.Builder().url(coverUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body
                    if (response.isSuccessful && body != null) {
                        SongCache.writeCover(context, key, body.byteStream())
                    }
                }
            }
        }
        if (SongCache.lyricsUri(context, key) == null) {
            item.lyrics?.takeIf { it.startsWith("http") }?.let { lyricsUrl ->
                runCatching {
                    val text = java.net.URL(lyricsUrl).readText()
                    SongCache.writeLyrics(context, key, text)
                }
            }
        }
    }

    /**
     * 手动下载成功的歌曲同步写入歌曲缓存：优先从已下载的 MediaStore 文件复制，
     * 不重复走网络。缓存失败不影响下载本身；下载完成后下次即可离线播放。
     */
    suspend fun cacheDownloadedMusic(context: Context, item: MusicItem) {
        val key = item.stableKey()
        if (key.isBlank()) return
        withContext(Dispatchers.IO) {
            val appContext = app
            val cachedMeta = SongCache.cachedMetaOrNull(appContext, key)
            val stale = SongFieldSync.contentChanged(cachedMeta, item)
            if (SongCache.hasAudio(appContext, key) && !stale) return@withContext
            val uri = downloadedUri(context, item)
                ?: return@withContext
            runCatching {
                val audio = context.contentResolver.openInputStream(uri)?.use { input ->
                    SongCache.writeAudio(appContext, key, SongCache.audioExtensionFromUrl(item.url), input)
                }
                if (audio == true) {
                    SongCache.writeMeta(appContext, key, item)
                    cacheCoverAndLyrics(appContext, key, item, force = stale)
                    invalidateMedia(key)
                    _songCacheUpdated.value = System.currentTimeMillis()
                }
            }
        }
    }

    /**
     * 已缓存歌曲的字段更新后**整份重载**：音频重新下一份、再重写 meta 与封面/歌词。
     *
     * 触发点见 [drainSongFieldSync]：字段同步发现内容相关字段（标题/艺人/封面/歌词/
     * 音源链接）和缓存里的 meta 对不上，且这条缓存本来就有音频（用户确实缓存过）。
     * 音频用 [SongCache.writeAudio] 的 .tmp 原子改名，下载失败不会把旧的删掉，
     * 离线可用性不受影响。
     */
    private fun recacheSongFully(item: MusicItem) {
        val url = item.url?.takeIf { it.startsWith("http") } ?: return
        val key = item.stableKey().trim()
        if (key.isBlank()) return
        scope.launch(Dispatchers.IO) {
            val context = app
            if (!cachingKeys.add(key)) return@launch
            try {
                recacheLock.withLock {
                    val audio = runCatching {
                        val request = Request.Builder().url(url).build()
                        httpClient.newCall(request).execute().use { response ->
                            val body = response.body
                            if (!response.isSuccessful || body == null) return@use null
                            SongCache.writeAudio(
                                context,
                                key,
                                SongCache.audioExtensionFromUrl(url),
                                body.byteStream()
                            )
                        }
                    }.getOrNull()
                    if (audio != true) return@withLock
                    SongCache.writeMeta(context, key, item)
                    cacheCoverAndLyrics(context, key, item, force = true)
                    invalidateMedia(key)
                    _songCacheUpdated.value = System.currentTimeMillis()
                }
            } finally {
                cachingKeys.remove(key)
            }
        }
    }

    // ============ 云端 JSON 字段级缓存 ============
    // 列表抓取完成后把条目推进队列：逐条做字段同步（字段信息 meta.json / 封面 / 歌词）。
    // 内容相关字段变了 → 该条缓存整份重载（音频 + 封面 + 歌词 + meta），见 recacheSongFully。
    private val FieldSyncBatchSize = 6

    fun scheduleSongFieldSync(items: List<MusicItem>, albumCovers: List<String> = emptyList()) {
        if (items.isEmpty() && albumCovers.isEmpty()) return
        val context = app
        synchronized(fieldSyncQueue) {
            for (item in items) {
                val key = item.stableKey()
                // 已从「缓存歌曲管理」删除过的条目不再自动写回（下次播放会自行撤销留痕）
                if (key.isBlank() || SongCache.isDeleted(context, key)) continue
                fieldSyncQueue[key] = item
            }
            for (cover in albumCovers) {
                cover.trim().takeIf { it.startsWith("http") }?.let { fieldSyncCoverQueue.add(it) }
            }
            if (fieldSyncJob == null) startFieldSyncLocked()
        }
    }

    // Both producers and the worker finish under the same lock, so late enqueues are drained.
    private fun startFieldSyncLocked() {
        // ⚠️ 低优先级：drainSongFieldSync 是逐条读改写 prefs（每首歌一次 edit + apply），
        // 冷启动时被 MusicLibraryCatalog.start() 的 delay(2000) 触发，正好落在
        // 用户开始滑首页的窗口里。走 BackgroundIo 后只在 CPU 有空时跑。
        fieldSyncJob = scope.launch(AppDispatchers.BackgroundIo) {
            try {
                drainSongFieldSync()
            } finally {
                synchronized(fieldSyncQueue) {
                    fieldSyncJob = null
                    if (scope.isActive && (fieldSyncQueue.isNotEmpty() || fieldSyncCoverQueue.isNotEmpty())) {
                        startFieldSyncLocked()
                    }
                }
            }
        }
    }

    private suspend fun drainSongFieldSync() {
        val context = app
        // 每轮 drain 建一次 key→旧meta 索引：供换链迁移按 标题+歌手 找回旧条目（stableKey 因链接变更而改变时）
        val metaIndex = SongCache.metaIndex(context)
        while (true) {
            val batch = ArrayList<MusicItem>(FieldSyncBatchSize)
            synchronized(fieldSyncQueue) {
                val iterator = fieldSyncQueue.entries.iterator()
                while (iterator.hasNext() && batch.size < FieldSyncBatchSize) {
                    batch.add(iterator.next().value)
                    iterator.remove()
                }
            }
            if (batch.isEmpty()) break
            coroutineScope {
                val results = batch.map { item ->
                    async {
                        item to runCatching { SongFieldSync.syncItem(context, httpClient, item, metaIndex) }
                    }
                }.awaitAll()
                // 某首歌的每歌歌词文件被判定过期删除（云端换链/内容变更）→
                // 解除当前歌词的 no-op 守卫并把正在播的歌切到新歌词来源
                if (results.any { it.second.getOrNull()?.staleLyricsDropped == true }) {
                    onLyricsChanged(true)
                }
                // 内容相关字段变了 → 整份重载。本来就有音频的（用户确实缓存过）连音频
                // 一起重下；只有字段信息/封面/歌词的部分条目只重写封面与歌词。
                // 这一步就是"已缓存歌曲字段更新后要完全重载，而不是保留旧的不动"。
                for ((item, result) in results) {
                    val sync = result.getOrNull() ?: continue
                    if (!sync.contentChanged) continue
                    val key = item.stableKey().trim()
                    if (key.isEmpty()) continue
                    if (SongCache.hasAudio(context, key)) {
                        recacheSongFully(item)
                    } else {
                        SongFieldSync.rewriteEntryFieldFiles(context, httpClient, key, item)
                    }
                    onLyricsChanged(false)
                }
                // 字段刚更新过的这首如果正在播：把当前曲目换成新条目，mini 播放器才不会
                // 停在旧封面旧歌名（换封面时文件已重写，本地 URI 的 ?v= 版本号随之变化）
                refreshPlayingFields()
            }
            bumpSongCacheUpdatedThrottled()
        }
        while (true) {
            val covers = ArrayList<String>(FieldSyncBatchSize)
            synchronized(fieldSyncQueue) {
                val iterator = fieldSyncCoverQueue.iterator()
                while (iterator.hasNext() && covers.size < FieldSyncBatchSize) {
                    covers.add(iterator.next())
                    iterator.remove()
                }
            }
            if (covers.isEmpty()) break
            coroutineScope {
                covers.map { cover ->
                    async { runCatching { SongFieldSync.syncCoverLink(context, httpClient, cover) } }
                }.awaitAll()
            }
            bumpSongCacheUpdatedThrottled()
        }
        _songCacheUpdated.value = System.currentTimeMillis()
    }

    /** 字段缓存写入节流通知：管理页与封面「本地优先」据此刷新，避免逐条抖动 */
    private fun bumpSongCacheUpdatedThrottled() {
        val now = System.currentTimeMillis()
        if (now - fieldSyncBumpedAt < 1200L) return
        fieldSyncBumpedAt = now
        _songCacheUpdated.value = now
    }

    fun fieldCacheStats(): FieldCache.Stats = FieldCache.stats(app)

    /**
     * 回收字段缓存池里已经不被任何 JSON 条目引用的文件（口径：链接）。
     * 返回释放的字节数；链接没变、仍被引用的缓存文件一律保留。
     */
    fun pruneFieldCache(): Long {
        val context = app
        val (covers, lyrics) = referencedLinks()
        if (covers.isEmpty() && lyrics.isEmpty()) return 0L
        val before = FieldCache.totalSize(context)
        FieldCache.pruneUnreferenced(context, FieldCache.KIND_COVER, covers)
        FieldCache.pruneUnreferenced(context, FieldCache.KIND_LYRIC, lyrics)
        val freed = before - FieldCache.totalSize(context)
        if (freed > 0L) _songCacheUpdated.value = System.currentTimeMillis()
        return freed
    }

    /**
     * 把缓存里的本地资源替换到用于"展示"的 MusicItem 上（封面→本地文件 URI，
     * 歌词→本地路径，loadLyrics 原生支持非 http 路径）。
     * 注意绝不替换 url/down/link/bvId——stableKey 是歌曲身份，动了会
     * 污染听歌记录与队列匹配。仅封面/歌词已缓存时才替换。
     */
    fun applyCachedLocalRefs(item: MusicItem): MusicItem {
        if (item.url.isNullOrBlank() && item.down.isNullOrBlank() && item.link.isNullOrBlank()) return item
        val key = item.stableKey()
        val context = app
        var next = item
        val cover = SongCache.coverUri(context, key)
        if (cover != null && !item.cover.isNullOrBlank()) {
            next = next.copy(cover = cover.toString())
        }
        val lyrics = SongCache.lyricsUri(context, key)
        if (lyrics != null && !item.lyrics.isNullOrBlank()) {
            next = next.copy(lyrics = lyrics.toString())
        }
        return next
    }
}
