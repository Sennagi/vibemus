package com.sennagiapp.mgaide.data.backup

import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.PlaybackRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarChat

internal data class BackupMusicSnapshot(
    val favorites: List<MusicItem>,
    val fmFavorites: List<MusicItem>,
    val quku: List<MusicItem>,
    val live: List<MusicItem>,
    val slice: List<MusicItem>,
    val material: List<MusicItem>,
    val playback: List<PlaybackRecord>,
    val listening: Map<String, Long>,
)

interface BackupMergeTarget {
    fun importFavoritesMerge(items: List<MusicItem>, fm: Boolean): Int
    fun importLibraryIfEmpty(section: BackupLibrary, items: List<MusicItem>): Boolean
    fun importPlaybackHistoryMerge(records: List<PlaybackRecord>): Int
    fun importListeningHistoryMerge(map: Map<String, Long>): Int
    fun importRadarMerge(chats: Map<String, List<RadarChat.ChatMessage>>, captures: List<RadarCaptureRecord>): Int
}

enum class BackupLibrary { Quku, Live, Slice, Material }
