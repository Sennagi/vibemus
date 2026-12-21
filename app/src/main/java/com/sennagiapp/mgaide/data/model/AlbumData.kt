package com.sennagiapp.mgaide.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class AlbumAsset(
    val title: String,
    val url: String
)

@Immutable
data class VideoItem(
    val title: String,
    val cover: String? = null,
    val link: String? = null,
    val bvId: String? = null
)

@Immutable
data class AlbumData(
    val title: String,
    val cover: String,
    val releaseDate: String,
    val description: String,
    val songs: List<MusicItem>,
    val pictureItems: List<AlbumAsset> = emptyList(),
    val lyricBookTitle: String? = null,
    val lyricBookImages: List<AlbumAsset> = emptyList(),
    val videoTitle: String? = null,
    val videoCover: String? = null,
    val videoLink: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val staff: String? = null
)
