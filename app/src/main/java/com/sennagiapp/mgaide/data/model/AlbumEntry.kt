package com.sennagiapp.mgaide.data.model

data class AlbumEntry(
    val index: Int,
    val title: String,
    val artist: String,
    val url: String?,
    val down: String?,
    val cover: String,
    val lyrics: String?,
    val date: String?,
    val year: String?,
    val bvId: String?,
    val bvLink: String?,
    val duration: String?
)
