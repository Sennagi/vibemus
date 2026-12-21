package com.sennagiapp.mgaide.data.network

import com.google.gson.annotations.SerializedName

/**
 * 网易云播客（DJ电台）公开接口数据。
 * 端点（免登录，带浏览器 UA + Referer 即可）：
 * - GET music.163.com/api/dj/program/byradio?radioId=<id>&limit=&offset=  节目列表（分页）
 * - GET music.163.com/api/djradio/get?id=<radioId>                       电台信息
 * 音频直链：music.163.com/song/media/outer/url?id=<mainSong.id>.mp3（302 到 CDN，免费节目完整可播）
 */
data class NeteaseDjRadio(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String? = null,
    @SerializedName("programCount") val programCount: Int = 0,
    @SerializedName("desc") val desc: String? = null
)

data class NeteaseProgram(
    @SerializedName("name") val name: String? = null,
    @SerializedName("createTime") val createTime: Long = 0L,
    @SerializedName("coverUrl") val coverUrl: String? = null,
    @SerializedName("mainSong") val mainSong: NeteaseSong? = null
)

data class NeteaseSong(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("name") val name: String? = null,
    @SerializedName("duration") val duration: Long = 0L
)

/** 一个切片条目（已映射为可播放/可下载的模型） */
data class NeteaseSliceItem(
    val songId: Long,
    val title: String,
    val durationMs: Long,
    val createTime: Long,
    val audioUrl: String
)
