package com.sennagiapp.mgaide.data.local

import android.content.Context
import com.sennagiapp.mgaide.data.model.MusicItem
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * 云端 JSON 条目的字段级同步。
 *
 * 对每个条目（曲库 / 活动 / 切片 / 素材 / 专辑速听里的歌与专辑）逐字段比对：
 *  - 字段信息（title/artist/url/down/bvId/bvLink/duration/date/tag/tips…）→ 写进 meta.json
 *    （即"字段信息缓存"，内容没变不重写）；
 *  - 封面 / 歌词 → 按链接存进 [FieldCache]，**链接没变就沿用缓存文件**，变了才重新拉；
 *  - 音频 → 不主动下载（曲库全量音频体积过大），但音频链接变了会把旧音频作废，
 *    下次播放时重新缓存，避免拿旧音源当新链接用。
 *
 * 另外，凡是**内容相关字段**（[contentSignature]：标题/艺人/封面/歌词/音源链接）变了，
 * 这条缓存会在 [SyncResult.contentChanged] 里被标出来，由调用方做整份重载
 * （音频 + 封面 + 歌词一起重来）——只重写 meta.json 的话，用户看到的还是旧缓存。
 */
object SongFieldSync {

    data class SyncResult(
        val metaWritten: Boolean = false,
        val coverFetched: Boolean = false,
        val lyricFetched: Boolean = false,
        val audioInvalidated: Boolean = false,
        /** 每歌缓存里的歌词/封面旧文件被判定过期删除（云端换链或字段内容变了） */
        val staleLyricsDropped: Boolean = false,
        val staleCoverDropped: Boolean = false,
        /**
         * 内容相关字段（标题/艺人/封面/歌词/音源链接）变了：这条缓存需要**整份重载**
         * （音频 + 封面 + 歌词），不能只重写 meta.json。调用方据此触发重下。
         */
        val contentChanged: Boolean = false
    ) {
        val anything: Boolean
            get() = metaWritten || coverFetched || lyricFetched || audioInvalidated ||
                staleLyricsDropped || staleCoverDropped || contentChanged
    }

    /**
     * 缓存「内容相关字段」的指纹。
     *
     * 只取会影响缓存里那三份文件的字段：标题/艺人（展示与歌词配对）、封面链接、
     * 歌词链接、音源链接。index/date/tag/tips/duration 这类列表字段变化**不算**——
     * 它们每次拉列表都可能变，拿来判"要重载"会把整库音频反复重下一遍。
     */
    fun contentSignature(item: MusicItem): String = listOf(
        item.title, item.artist, item.cover, item.lyrics, item.url, item.down, item.link
    ).joinToString("\u0001") { it.orEmpty().trim() }

    /** 该条缓存是否已经和云端最新字段对不上（需要整份重载） */
    fun contentChanged(prev: MusicItem?, next: MusicItem): Boolean =
        prev != null && contentSignature(prev) != contentSignature(next)

    /**
     * 同步单个歌曲/素材条目。
     *
     * @param prevIndex 全量 key→旧meta 索引（[SongCache.metaIndex]，调用方每轮构建一次）。
     *   链接等身份字段一变 stableKey 就变，新 key 查不到旧条目——换链检测必须靠这个索引
     *   按 标题+歌手 找回旧条目，否则旧音频以旧 key 永久存活，收藏/历史里的旧条目会继续命中旧音源。
     */
    fun syncItem(
        context: Context,
        client: OkHttpClient,
        item: MusicItem,
        prevIndex: Map<String, MusicItem> = emptyMap()
    ): SyncResult {
        val key = item.stableKey().trim()
        if (key.isEmpty()) return SyncResult()
        // 用户在「缓存歌曲管理」里删过的条目不再自动写回，避免删了下次启动又出现
        if (SongCache.isDeleted(context, key)) return SyncResult()

        var prev = prevIndex[key]

        // 换链迁移：新 key 无缓存，但存在"同一首歌"（标题+歌手相同、index 兼容）且有缓存音频的旧条目
        // → 视为链接被更换：删除旧条目（连同旧音频），下面按新 key 重新写 meta；
        //   封面/歌词在 FieldCache 里按链接存放，链接没变会自动复用，不因迁移重下。
        // 守卫（index 兼容 + 须有音频）用于避开"同一首歌在多个列表的镜像条目"互相误删。
        var migratedOldAudio = false
        if (prev == null) {
            val old = prevIndex.entries.firstOrNull { (k, v) ->
                k != key && v.sameSongAs(item) &&
                    (v.index == null || item.index == null || v.index == item.index) &&
                    SongCache.hasAudio(context, k)
            }?.value
            if (old != null) {
                SongCache.delete(context, old.stableKey().trim())
                prev = old
                migratedOldAudio = true
            }
        }

        // 1) 字段信息：全字段比对，内容变了才重写 meta.json
        val metaWritten = prev != item
        if (metaWritten) SongCache.writeMeta(context, key, item)

        // 1.5) 内容相关字段变了（标题/艺人/封面/歌词/音源链接）→ 这条缓存得整份重载。
        // 以前这里只重写 meta.json，音频/封面/歌词三份文件还是旧的，用户看到的就是
        // "字段改了但缓存不动"。具体重下由调用方做（它才拿得到下载链路与已缓存判定）。
        val contentFieldsChanged = contentChanged(prev, item)

        // 2) 音频链接变了 → 旧音频作废（下次播放重新缓存），不主动下载全量音频
        val audioLink = item.url ?: item.down ?: item.link
        val prevAudioLink = prev?.let { it.url ?: it.down ?: it.link }
        val audioInvalidated = migratedOldAudio ||
            (prev != null && !audioLink.isNullOrBlank() && audioLink != prevAudioLink)
        if (audioInvalidated && !migratedOldAudio) SongCache.dropAudio(context, key)

        // 3) 每歌缓存里的封面/歌词文件是"写一次就不再刷新"的；云端换链（或同名链接内容
        //    被替换）后，旧文件仍会被本地优先逻辑沿用 → 拿字段缓存池里当前链接的副本
        //    比对，不一致就删掉旧文件，展示/播放随即回落到新链接。
        //    注意先同步字段缓存（第 4 步）再比对会拖一轮；这里直接允许用旧池比对，
        //    拉到新内容是下一轮同步的事（每轮启动都会跑）。
        val (staleLyricsDropped, staleCoverDropped) =
            SongCache.dropStaleFieldFiles(context, key, item.cover, item.lyrics)

        // 4) 封面 / 歌词：链接没变且已缓存 → 直接用缓存文件（零网络）
        val coverFetched = syncFieldLink(
            context, client, FieldCache.KIND_COVER, item.cover?.takeIf { it.startsWith("http") }
        )
        val lyricFetched = syncFieldLink(
            context, client, FieldCache.KIND_LYRIC, item.lyrics?.takeIf { it.startsWith("http") }
        )

        return SyncResult(
            metaWritten = metaWritten,
            coverFetched = coverFetched,
            lyricFetched = lyricFetched,
            audioInvalidated = audioInvalidated,
            staleLyricsDropped = staleLyricsDropped,
            staleCoverDropped = staleCoverDropped,
            contentChanged = contentFieldsChanged
        )
    }

    /**
     * 用条目当前字段**重写**每歌缓存里的封面与歌词（不看旧文件，直接覆盖）。
     *
     * 和 [syncFieldLink] 的区别：那个只往字段池里存（链接没变就跳过），这里是把内容
     * 落到具体这首歌的缓存目录。字段更新后要做"完整重载"时必须走这条，否则每歌目录里
     * 那份 cover.img / lyrics.lrc 永远还是第一次写进去的旧内容。
     * 字段被云端删掉（链接为空）时把旧文件删掉，避免继续沿用。
     */
    fun rewriteEntryFieldFiles(context: Context, client: OkHttpClient, key: String, item: MusicItem) {
        val coverUrl = item.cover?.trim()?.takeIf { it.startsWith("http") }
        if (coverUrl == null) {
            runCatching { SongCache.dropCover(context, key) }
        } else {
            runCatching {
                client.newCall(Request.Builder().url(coverUrl).build()).execute().use { response ->
                    val body = response.body
                    if (response.isSuccessful && body != null) {
                        SongCache.writeCover(context, key, body.byteStream())
                    }
                }
            }
        }
        val lyricsUrl = item.lyrics?.trim()?.takeIf { it.startsWith("http") }
        if (lyricsUrl == null) {
            runCatching { SongCache.dropLyrics(context, key) }
        } else {
            runCatching {
                client.newCall(Request.Builder().url(lyricsUrl).build()).execute().use { response ->
                    val body = response.body
                    if (response.isSuccessful && body != null) {
                        SongCache.writeLyrics(context, key, body.string())
                    }
                }
            }
        }
    }

    /** 同步一个孤立的图片链接（例如专辑封面），返回是否新拉了一份 */
    fun syncCoverLink(context: Context, client: OkHttpClient, link: String?): Boolean =
        syncFieldLink(context, client, FieldCache.KIND_COVER, link?.takeIf { it.startsWith("http") })

    /** 已缓存则跳过；未缓存才下载。返回是否新拉 */
    private fun syncFieldLink(context: Context, client: OkHttpClient, kind: String, link: String?): Boolean {
        val trimmed = link?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        if (FieldCache.cachedOrNull(context, kind, trimmed) != null) return false
        return FieldCache.prefetch(context, kind, trimmed, client) != null
    }
}
