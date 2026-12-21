package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.library.LibraryMatchRules
import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.MusicItem
import java.util.HashMap
import kotlinx.coroutines.flow.StateFlow

internal class MusicLibraryIndex(
    private val quku: StateFlow<List<MusicItem>>,
    private val live: StateFlow<List<MusicItem>>,
    private val slice: StateFlow<List<MusicItem>>,
    private val material: StateFlow<List<MusicItem>>,
) {
    val regularTracks: List<MusicItem> get() = quku.value

    /** Search precedence for a controller callback containing only a media ID or display metadata. */
    fun catalogTracks(): Sequence<MusicItem> = sequence {
        yieldAll(quku.value)
        yieldAll(live.value)
        yieldAll(slice.value)
        yieldAll(material.value)
    }

    // ── 曲库匹配缓存 ────────────────────────────────────────────────
    // findBestLibraryMatch 原实现对每条待匹配记录都全库线性扫描（O(N)）；
    // 云同步应用阶段要对几百条历史/收藏逐条富化，曲库上千条时就是 O(N×M)，
    // 在主线程上足以顶出 ANR（冷启动 3 秒后卡死闪退的直接原因）。
    // 这里把「stableKey → 最佳条目 / 标题+歌手 → 最佳条目 / 目录+index → 条目」
    // 一次性建成哈希表，四个目录列表赋值即换引用（不可变快照），用引用比对失效，
    // 命中即 O(1)/条。
    private class LibraryMatchCache(
        val sources: Array<Any?>,
        val byStableKey: Map<String, MusicItem>,
        val byTitleArtist: Map<String, MusicItem>,
        val catalogByStableKey: Map<String, Pair<MvMusicCatalog, MusicItem>>,
        val catalogByTitleArtist: Map<String, Pair<MvMusicCatalog, MusicItem>>,
        val byFavoriteKey: Map<String, MusicItem>,
        val indexByCatalog: Map<MvMusicCatalog, Map<Int, MusicItem>>
    )

    @Volatile
    private var libraryMatchCache: LibraryMatchCache? = null

    private fun currentLibraryMatchCache(): LibraryMatchCache {
        val q = quku.value
        val l = live.value
        val s = slice.value
        val m = material.value
        libraryMatchCache?.let { cache ->
            if (cache.sources[0] === q && cache.sources[1] === l && cache.sources[2] === s && cache.sources[3] === m) {
                return cache
            }
        }
        synchronized(this) {
            libraryMatchCache?.let { cache ->
                if (cache.sources[0] === q && cache.sources[1] === l && cache.sources[2] === s && cache.sources[3] === m) {
                    return cache
                }
            }

            fun putBestScore(map: HashMap<String, MusicItem>, key: String, item: MusicItem) {
                if (LibraryMatchRules.replaces(map[key], item)) {
                    map[key] = item
                }
            }

            val byStableKey = HashMap<String, MusicItem>()
            val byTitleArtist = HashMap<String, MusicItem>()
            val catalogByStableKey = HashMap<String, Pair<MvMusicCatalog, MusicItem>>()
            val catalogByTitleArtist = HashMap<String, Pair<MvMusicCatalog, MusicItem>>()
            val byFavoriteKey = HashMap<String, MusicItem>()
            val indexByCatalog = HashMap<MvMusicCatalog, HashMap<Int, MusicItem>>()

            // 口径与原实现一致：目录条目进所有映射；FM 条目只进 stableKey / 标题+歌手 映射
            fun consume(catalog: MvMusicCatalog?, item: MusicItem) {
                val stable = LibraryMatchRules.stableKeyOrNull(item)
                if (stable != null) {
                    putBestScore(byStableKey, stable, item)
                    if (catalog != null) {
                        val existing = catalogByStableKey[stable]
                        if (LibraryMatchRules.replaces(existing?.second, item)) {
                            catalogByStableKey[stable] = catalog to item
                        }
                    }
                }
                val pairKey = LibraryMatchRules.titleArtistKey(item.title, item.artist)
                if (pairKey != null) {
                    putBestScore(byTitleArtist, pairKey, item)
                    if (catalog != null) {
                        val existing = catalogByTitleArtist[pairKey]
                        if (LibraryMatchRules.replaces(existing?.second, item)) {
                            catalogByTitleArtist[pairKey] = catalog to item
                        }
                    }
                }
                val index = item.index
                if (catalog != null && index != null) {
                    putBestScore(byFavoriteKey, MvFavoriteMusicKey(catalog = catalog, index = index).encode(), item)
                    // 与原 firstOrNull 语义一致：同 index 取先出现的
                    val idxMap = indexByCatalog.getOrPut(catalog) { HashMap() }
                    if (!idxMap.containsKey(index)) idxMap[index] = item
                }
            }

            for ((catalog, list) in listOf(
                MvMusicCatalog.QUKU to q,
                MvMusicCatalog.LIVE to l,
                MvMusicCatalog.SLICE to s,
                MvMusicCatalog.MATERIAL to m
            )) {
                for (item in list) consume(catalog, item)
            }
            for ((_, items) in FMData.allFM) {
                for (item in items) consume(null, item)
            }

            val cache = LibraryMatchCache(
                sources = arrayOf(q, l, s, m),
                byStableKey = byStableKey,
                byTitleArtist = byTitleArtist,
                catalogByStableKey = catalogByStableKey,
                catalogByTitleArtist = catalogByTitleArtist,
                byFavoriteKey = byFavoriteKey,
                indexByCatalog = indexByCatalog
            )
            libraryMatchCache = cache
            return cache
        }
    }

    fun buildMusicKeyLookup(): Map<String, MusicItem> {
        return currentLibraryMatchCache().byFavoriteKey
    }

    fun buildFmIndexLookup(): Map<Int, MusicItem> {
        // FM 数据是静态资源，单独建 index → 条目 映射（口径与原实现一致）
        val map = LinkedHashMap<Int, MusicItem>()
        val fmItems = FMData.allFM.asSequence().flatMap { it.second.asSequence() }
        for (item in fmItems) {
            val index = item.index ?: continue
            val existing = map[index]
            if (LibraryMatchRules.replaces(existing, item)) {
                map[index] = item
            }
        }
        return map
    }

    // 2026-11-29 L2-1：完整度权重、匹配键、字段合并全部搬进 LibraryMatchRules。
    // 这里只保留「缓存查表」这一层 —— 签名与返回语义一个字都没改。
    fun findBestLibraryMatch(item: MusicItem): MusicItem? {
        val cache = currentLibraryMatchCache()

        val stable = LibraryMatchRules.stableKeyOrNull(item)
        if (stable != null) {
            cache.byStableKey[stable]?.let { return it }
        }

        LibraryMatchRules.titleArtistKey(item.title, item.artist)?.let { key ->
            return cache.byTitleArtist[key]
        }
        return null
    }

    private fun findBestMusicLibraryMatchWithCatalog(item: MusicItem): Pair<MvMusicCatalog, MusicItem>? {
        val cache = currentLibraryMatchCache()

        val stable = LibraryMatchRules.stableKeyOrNull(item)
        if (stable != null) {
            cache.catalogByStableKey[stable]?.let { return it }
        }

        LibraryMatchRules.titleArtistKey(item.title, item.artist)?.let { key ->
            return cache.catalogByTitleArtist[key]
        }
        return null
    }

    fun resolveFavoriteMusicKeyOrNull(item: MusicItem): MvFavoriteMusicKey? {
        val best = findBestMusicLibraryMatchWithCatalog(item) ?: return null
        val index = best.second.index ?: return null
        return MvFavoriteMusicKey(catalog = best.first, index = index)
    }

    fun enrichMusicItemFromLibrary(item: MusicItem): MusicItem {
        val candidate = findBestLibraryMatch(item) ?: return item
        return LibraryMatchRules.enrich(item, candidate)
    }

    fun isFM(item: MusicItem): Boolean {
        val stable = item.stableKey().trim().takeIf { it.isNotBlank() }
        val title = item.title?.trim()
        val artist = item.artist?.trim()

        return FMData.allFM.any { (_, list) ->
            list.any { candidate ->
                val cStable = candidate.stableKey().trim()
                (stable != null && cStable.isNotBlank() && cStable == stable) ||
                    (!title.isNullOrBlank() && !artist.isNullOrBlank() &&
                        candidate.title?.trim() == title &&
                        candidate.artist?.trim() == artist)
            }
        }
    }

    fun itemAt(catalog: MvMusicCatalog?, index: Int): MusicItem? = currentLibraryMatchCache().indexByCatalog[catalog]?.get(index)

    fun hasItems(catalog: MvMusicCatalog): Boolean = when (catalog) {
        MvMusicCatalog.QUKU -> quku.value.isNotEmpty()
        MvMusicCatalog.LIVE -> live.value.isNotEmpty()
        MvMusicCatalog.SLICE -> slice.value.isNotEmpty()
        MvMusicCatalog.MATERIAL -> material.value.isNotEmpty()
    }
}
