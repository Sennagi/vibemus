package com.sennagiapp.mgaide.viewmodel.library

import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MvCategorizedSearchResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class LibraryDiscovery(
    private val scope: CoroutineScope,
    private val library: MusicLibraryCatalog,
    private val favoritesList: StateFlow<List<MusicItem>>,
) {
    private val _randomKeys = MutableStateFlow<List<String>>(emptyList())
    val randomKeys: StateFlow<List<String>> = _randomKeys.asStateFlow()

    private val _randomRecommendationList = MutableStateFlow<List<MusicItem>>(emptyList())
    val randomRecommendationList: StateFlow<List<MusicItem>> = _randomRecommendationList.asStateFlow()

    fun updateRandomKeys(musicList: List<MusicItem>) {
        if (_randomKeys.value.isEmpty() && musicList.isNotEmpty()) {
            val targetCount = minOf(15, musicList.size)
            val keys = if (musicList.size <= targetCount) {
                musicList.map { it.stableKey() }
            } else {
                val indices = LinkedHashSet<Int>(targetCount)
                while (indices.size < targetCount) {
                    indices.add(kotlin.random.Random.nextInt(musicList.size))
                }
                indices.map { musicList[it].stableKey() }
            }
            _randomKeys.value = keys

            // Also update the list itself for persistence
            val byKey = musicList.associateBy { it.stableKey() }
            _randomRecommendationList.value = keys.mapNotNull { byKey[it] }
        }
    }

    /** 重掷随机推荐：忽略已保存 keys，从当前曲库重新随机 targetCount 首 */
    fun reshuffleRandomRecommendation(musicList: List<MusicItem>) {
        if (musicList.isEmpty()) return
        val targetCount = minOf(15, musicList.size)
        val indices = LinkedHashSet<Int>(targetCount)
        while (indices.size < targetCount) {
            indices.add(kotlin.random.Random.nextInt(musicList.size))
        }
        val keys = indices.map { musicList[it].stableKey() }
        _randomKeys.value = keys
        val byKey = musicList.associateBy { it.stableKey() }
        _randomRecommendationList.value = keys.mapNotNull { byKey[it] }
    }


    private val _searchResults = MutableStateFlow<List<MusicItem>>(emptyList())
    val searchResults: StateFlow<List<MusicItem>> = _searchResults.asStateFlow()

    fun search(query: String, targetList: List<MusicItem>? = null) {
        scope.launch(Dispatchers.Default) {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
                return@launch
            }
            val lowerQuery = query.lowercase()

            val source = if (targetList != null) {
                targetList.asSequence()
            } else {
                val fmItems = FMData.allFM.asSequence().flatMap { it.second.asSequence() }
                sequenceOf(
                    library.qukuList.value.asSequence(),
                    library.liveList.value.asSequence(),
                    library.sliceList.value.asSequence(),
                    library.materialList.value.asSequence(),
                    fmItems
                ).flatten()
            }

            val results = source.filter {
                (it.title?.lowercase()?.contains(lowerQuery) == true) ||
                (it.artist?.lowercase()?.contains(lowerQuery) == true) ||
                (it.tag?.lowercase()?.contains(lowerQuery) == true)
            }.distinctBy { it.stableKey() }.toList()

            _searchResults.value = results
        }
    }

    /**
     * 全局搜索（底栏「搜索」页）的分类结果。
     * songs 含曲库 / 直播 / 切片 / FM；materials 素材；albums 专辑速听；
     * favorites 我的收藏。
     */

    /**
     * 同步分类搜索：在内存列表上按关键词过滤并分组。
     * 列表已在启动时加载完成，搜索时直接读取 .value 即可。
     */
    fun searchAll(query: String): MvCategorizedSearchResult {
        if (query.isBlank()) return MvCategorizedSearchResult()
        val lowerQuery = query.lowercase()
        val fmItems = FMData.allFM.flatMap { it.second }
        val songSource = sequenceOf(
            library.qukuList.value.asSequence(),
            library.liveList.value.asSequence(),
            library.sliceList.value.asSequence(),
            fmItems.asSequence()
        ).flatten()
        val matchMusic: (MusicItem) -> Boolean = { item ->
            (item.title?.lowercase()?.contains(lowerQuery) == true) ||
            (item.artist?.lowercase()?.contains(lowerQuery) == true) ||
            (item.tag?.lowercase()?.contains(lowerQuery) == true)
        }
        val songs = songSource.filter(matchMusic).distinctBy { it.stableKey() }
            .filter { !library.index.isFM(it) }.toList()
        val materials = library.materialList.value.filter(matchMusic).distinctBy { it.stableKey() }
        val albums = library.albumSpeedListenList.value.filter { it.title.lowercase().contains(lowerQuery) }
        val favorites = favoritesList.value.filter(matchMusic).distinctBy { it.stableKey() }
        val fms = fmItems.filter(matchMusic).distinctBy { it.stableKey() }.toList()
        return MvCategorizedSearchResult(
            songs = songs,
            materials = materials,
            albums = albums,
            favorites = favorites,
            fms = fms,
        )
    }
}
