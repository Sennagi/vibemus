package com.sennagiapp.mgaide.data.model

import com.google.gson.annotations.SerializedName

data class MusicItem(
    @SerializedName("title") val title: String? = null,
    @SerializedName("artist") val artist: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("down") val down: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("cover") val cover: String? = null,
    @SerializedName("lyrics") val lyrics: String? = null,
    /** 逐字歌词（TTML 文本或链接），曲库当前留空。 */
    @SerializedName("TTML") val ttml: String? = null,
    @SerializedName("bvId") val bvId: String? = null,
    @SerializedName("bvLink") val bvLink: String? = null,
    /**
     * 这首歌在网易云的原曲分享链接（曲库 wyyLink）。
     *
     * 听歌记录上报直接从这里取 songId —— 标题+歌手反查会把翻唱/伴奏/不同版本认错，
     * 链接是唯一的、人眼可核对的对应关系。
     */
    @SerializedName("wyyLink") val wyyLink: String? = null,
    @SerializedName("duration") val duration: String? = null,
    @SerializedName("tips") val tips: String? = null,
    @SerializedName("index") val index: Int? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("tag") val tag: String? = null
) {
    fun stableKey(): String {
        val primary = when {
            !url.isNullOrBlank() -> "url:$url"
            !down.isNullOrBlank() -> "down:$down"
            !link.isNullOrBlank() -> "link:$link"
            !bvId.isNullOrBlank() -> "bvId:$bvId"
            !bvLink.isNullOrBlank() -> "bvLink:$bvLink"
            else -> null
        }

        if (primary != null) return primary

        val t = title.orEmpty()
        val a = artist.orEmpty()
        val i = index?.toString().orEmpty()
        val d = duration.orEmpty()
        return "meta:$t|$a|$i|$d"
    }

    fun stableKeyWithIndex(index: Int): String {
        return "${stableKey()}#$index"
    }

    /**
     * 是否与 [other] 是同一首曲目（身份口径，与封面/歌词等易变字段解耦）。
     *
     * 用途：当前曲目在播放途中会被「曲库富化 / 缓存回填 / 播放列表重建」反复写成新对象，
     * 判等（`==` 比全部字段）会把同一首歌当成"换了歌"。身份判定优先用 stableKey
     * （url/down/link 等），stableKey 因 url 从空被补齐而改变时，再用 标题+歌手 兜住。
     */
    fun sameSongAs(other: MusicItem?): Boolean {
        if (other == null) return false
        if (stableKey() == other.stableKey()) return true
        val t = title?.trim().orEmpty()
        return t.isNotEmpty() && t == other.title?.trim() && artist?.trim() == other.artist?.trim()
    }

    /**
     * 曲目身份键（UI 转场/去重专用）：**只看 标题+歌手**，与 url/封面无关。
     *
     * 为什么不能直接用 [stableKey]：stableKey 优先取 url，同一首歌 url 从空被补齐
     * （富化/队列重建）就会换 key，UI 的封面转场会因此反复重启 —— 症状是专辑图与歌名
     * 在上一首/下一首之间抽搐、而音频完全正常。标题为空时才退回 stableKey。
     */
    fun identityKey(): String {
        val t = title?.trim().orEmpty()
        val a = artist?.trim().orEmpty()
        return if (t.isEmpty()) "key:${stableKey()}" else "id:$t\u0000$a"
    }

    /** 歌名与歌手齐全才进统计榜（判定见 [isCompleteSongMeta]）。 */
    fun hasCompleteMeta(): Boolean = isCompleteSongMeta(title, artist)
}

/**
 * 统计/排行过滤口径（2026-12-16 用户「所有统计页我还是能看到有歌名未知或者作者名未知的歌曲，
 * 这种不过滤的吗」）：歌名或歌手缺失（界面只能回落显示「未知」）的条目不进任何排行榜。
 * 总时长、总次数、不同歌曲等汇总数字仍照常计入，只把「未知」行从榜单里剔除。
 */
fun isCompleteSongMeta(title: String?, artist: String?): Boolean =
    !title.isNullOrBlank() && !artist.isNullOrBlank()
