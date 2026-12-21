package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.model.MusicItem

/**
 * 曲库索引（本地播放器版）。
 *
 * 原版服务于「在线曲库 4 个目录 + FM」的多路匹配与富化；掏空后只有一个来源：
 * [com.sennagiapp.mgaide.data.local.LocalMusicLibrary] 扫出来的本地曲库。
 * 这里只保留控制器/收藏仍会调用的几个方法，全部是 O(1) 或透传。
 */
internal class MusicLibraryIndex(
    private val tracks: () -> List<MusicItem>,
) {
    val regularTracks: List<MusicItem> get() = tracks()

    fun catalogTracks(): Sequence<MusicItem> = tracks().asSequence()

    /** 按 stableKey 精确查找（找不到返回 null）。 */
    fun findBestLibraryMatch(item: MusicItem): MusicItem? {
        val key = item.stableKey()
        return tracks().firstOrNull { it.stableKey() == key }
    }

    /** 本地曲库的条目自带全部字段，富化即查表；查不到原样返回。 */
    fun enrichMusicItemFromLibrary(item: MusicItem): MusicItem =
        findBestLibraryMatch(item) ?: item

    fun isFM(@Suppress("UNUSED_PARAMETER") item: MusicItem): Boolean = false
}
