package com.sennagiapp.mgaide.data.local

import android.content.Context
import android.net.Uri
import com.sennagiapp.mgaide.data.model.MusicItem
import com.google.gson.Gson
import java.io.File
import java.io.InputStream

/**
 * 播放过的歌曲本地缓存。
 *
 * 根位置由 [CacheStorage] 决定：默认在应用内部存储（`filesDir/song_cache`），
 * 用户也可以在「缓存歌曲管理 → 缓存路径」里用系统目录选择器改到外部目录（SAF）。
 * 因此这里**一律不再出现 `File`**：对外只给 Uri（播放器与图片加载都能直接消费），
 * 目录与文件的增删读写全部交给 [CacheFs]。
 *
 * 每首歌一个子目录，目录名为 stableKey 的 SHA-256，目录内容：
 *  - audio.<扩展名>  音频本体（播放时优先读本地，而非云端在线）
 *  - meta.json      完整的原始 MusicItem JSON（云端 url 原样保留，作为身份依据）
 *  - cover.img      封面原图字节
 *  - lyrics.lrc     歌词文本
 *
 * 音频先写 .tmp 再原子改名——播放过的歌扫描时保证"音频已完整"。
 * 除播放缓存外，[SongFieldSync] 还会把云端 JSON 条目的**字段信息**（meta.json）写进来，
 * 因此也允许存在"只有字段信息/封面/歌词、音频尚未缓存"的部分条目（[Entry.hasAudio] = false）；
 * 用户在「缓存歌曲管理」里删过的身份记在 deleted_keys.txt（留痕固定放在默认根下，
 * **不随缓存位置搬走** —— 它是应用自己的状态，不是缓存内容），字段同步会跳过它们。
 * 删除缓存只删本目录，与 Downloads/MG Aide 的歌曲下载互不影响。
 */
object SongCache {

    private const val AUDIO_BASE = "audio"
    private const val META_FILE = CACHE_META_FILE
    private const val COVER_FILE = "cover.img"
    private const val LYRICS_FILE = "lyrics.lrc"
    private const val TMP_SUFFIX = ".tmp"

    private val gson = AppJson.gson

    data class Entry(
        val key: String,
        val item: MusicItem,
        val audioSize: Long,
        val cachedAt: Long,
        /** 封面字段链接（json 里的原链接）与其缓存大小 */
        val coverLink: String? = null,
        val coverSize: Long = 0L,
        /** 歌词字段链接（json 里的原链接）与其缓存大小 */
        val lyricsLink: String? = null,
        val lyricsSize: Long = 0L,
        /** 字段信息缓存（meta.json）大小 */
        val metaSize: Long = 0L
    ) {
        val hasAudio: Boolean get() = audioSize > 0L
        val hasCover: Boolean get() = coverSize > 0L
        val hasLyrics: Boolean get() = lyricsSize > 0L
        val totalSize: Long get() = audioSize + coverSize + lyricsSize + metaSize
    }

    /** 缓存条目的目录名：stableKey 的 SHA-256。 */
    fun entryDirName(key: String): String = sha256(key)

    private fun fs(context: Context): CacheFs = CacheStorage.currentFs(context)

    /**
     * 全部条目的 key→meta 轻量索引（只读 meta.json，不查字段缓存尺寸）。
     * 供字段同步做"换链迁移"比对：链接变了 stableKey 就变，新 key 查不到旧条目，
     * 需要按 标题+歌手 在索引里找回旧条目才能作废其音频。
     */
    fun metaIndex(context: Context): Map<String, MusicItem> {
        val fs = fs(context)
        val result = HashMap<String, MusicItem>()
        for (entry in fs.listEntries()) {
            val metaText = fs.readText(entry.name, META_FILE) ?: continue
            val item = runCatching { gson.fromJson(metaText, MusicItem::class.java) }.getOrNull() ?: continue
            result[item.stableKey()] = item
        }
        return result
    }

    /**
     * 条目目录里那份音频的文件名（`audio.<ext>`）；没有返回 null。
     * ⚠️ 排除**任何**带 `.tmp` 的名字，不只是以它结尾的：provider 可能给临时文件补后缀
     *（`audio.flac.tmp.flac`），那种名字会把"音频完整"这个前提带坏。
     */
    private fun audioFileName(files: Map<String, Long>): String? =
        files.keys.firstOrNull { it.startsWith(AUDIO_BASE) && !it.contains(TMP_SUFFIX) }

    /** 从 url 推断音频扩展名（含点），无法识别时回退 .mp3 */
    fun audioExtensionFromUrl(url: String?): String {
        if (url.isNullOrBlank()) return ".mp3"
        val path = url.split("?").firstOrNull().orEmpty()
        val dot = path.lastIndexOf('.')
        if (dot > 0 && dot < path.length - 1) {
            val ext = path.substring(dot).lowercase()
            if (ext.matches(Regex("\\.[a-z0-9]{2,5}"))) return ext
        }
        return ".mp3"
    }

    // ── 读 ──────────────────────────────────────────────────────────────────

    /** 已缓存的音频 Uri；返回 null 表示未缓存（或音频不完整）。 */
    fun audioUri(context: Context, key: String): Uri? {
        val fs = fs(context)
        val dir = entryDirName(key)
        val files = fs.entryFiles(dir) ?: return null
        val audio = audioFileName(files) ?: return null
        return fs.fileUri(dir, audio)
    }

    fun audioSize(context: Context, key: String): Long {
        val fs = fs(context)
        val dir = entryDirName(key)
        val files = fs.entryFiles(dir) ?: return 0L
        val audio = audioFileName(files) ?: return 0L
        return files[audio] ?: 0L
    }

    /** 打开缓存音频的输入流（导出到下载目录用）。 */
    fun openAudioInput(context: Context, key: String): InputStream? {
        val fs = fs(context)
        val dir = entryDirName(key)
        val files = fs.entryFiles(dir) ?: return null
        val audio = audioFileName(files) ?: return null
        return fs.openInput(dir, audio)
    }

    fun hasAudio(context: Context, key: String): Boolean = audioUri(context, key) != null

    fun hasLyrics(context: Context, key: String): Boolean = lyricsUri(context, key) != null

    fun coverUri(context: Context, key: String): Uri? =
        fs(context).fileUri(entryDirName(key), COVER_FILE)

    fun lyricsUri(context: Context, key: String): Uri? =
        fs(context).fileUri(entryDirName(key), LYRICS_FILE)

    /** 已缓存的完整条目字段信息（meta.json）；未缓存返回 null */
    fun cachedMetaOrNull(context: Context, key: String): MusicItem? {
        val text = fs(context).readText(entryDirName(key), META_FILE) ?: return null
        return runCatching { gson.fromJson(text, MusicItem::class.java) }.getOrNull()
    }

    /** 已缓存歌词的文本内容（无则 null）——下载流程的 lrc 兜底用（2026-11-06 云端 flac 不带 lrc） */
    fun cachedLyricsText(context: Context, key: String): String? =
        fs(context).readText(entryDirName(key), LYRICS_FILE)?.takeIf { it.isNotBlank() }

    fun hasMeta(context: Context, key: String): Boolean =
        fs(context).fileSize(entryDirName(key), META_FILE) > 0L

    // ── 写 ──────────────────────────────────────────────────────────────────

    /** 音频流写入缓存（.tmp 原子改名）；成功返回 true */
    fun writeAudio(context: Context, key: String, ext: String, input: InputStream): Boolean {
        val fs = fs(context)
        val dir = entryDirName(key)
        // 用户重新播放/下载 = 明确要缓存，撤销之前的删除留痕
        clearDeleted(context, key)
        val fileName = "$AUDIO_BASE${ext.ifBlank { ".mp3" }}"
        val ok = fs.writeAtomically(dir, fileName, input, mimeForFileName(fileName))
        if (ok) {
            // 音源换过扩展名时（audio.flac → audio.mp3）会留下上一份，清掉它
            runCatching {
                fs.entryFiles(dir)?.keys
                    ?.filter { it.startsWith(AUDIO_BASE) && it != fileName && !it.endsWith(TMP_SUFFIX) }
                    ?.forEach { fs.deleteFile(dir, it) }
            }
        }
        return ok
    }

    fun writeMeta(context: Context, key: String, item: MusicItem) {
        runCatching { fs(context).writeText(entryDirName(key), META_FILE, gson.toJson(item)) }
    }

    fun writeCover(context: Context, key: String, input: InputStream) {
        val fs = fs(context)
        val dir = entryDirName(key)
        if (!fs.createEntry(dir)) return
        // 原子写：中途失败不留半张图
        if (!fs.writeAtomically(dir, COVER_FILE, input, mimeForFileName(COVER_FILE))) {
            runCatching { fs.deleteFile(dir, COVER_FILE) }
        }
    }

    fun writeLyrics(context: Context, key: String, content: String) {
        if (content.isBlank()) return
        runCatching { fs(context).writeText(entryDirName(key), LYRICS_FILE, content) }
    }

    /** 作废已缓存的音频（音源链接变了时用）：只删音频本体，meta/封面/歌词保留 */
    fun dropAudio(context: Context, key: String): Boolean =
        fs(context).deleteFilesWithPrefix(entryDirName(key), AUDIO_BASE)

    /** 作废已缓存的封面（云端去掉封面链接等场景） */
    fun dropCover(context: Context, key: String): Boolean =
        fs(context).deleteFile(entryDirName(key), COVER_FILE)

    /** 作废已缓存的歌词 */
    fun dropLyrics(context: Context, key: String): Boolean =
        fs(context).deleteFile(entryDirName(key), LYRICS_FILE)

    /**
     * 校验每歌缓存里的封面/歌词是否仍是云端**当前链接**的内容，不是就删掉旧文件。
     *
     * 背景：每歌那份文件一旦写入就不再刷新（写前只判"存在与否"）。云端换链后
     * meta.json 会被字段同步更新，但旧文件仍被"本地优先"逻辑（展示回填 /
     * applyCachedLocalRefs）一直沿用，新歌词/新封面永远不生效。
     * 这里拿字段缓存池里当前链接的副本（[SongFieldSync] 每轮同步都会确保已拉取）
     * 比对：大小或内容不一致 → 删除，展示/播放随即回落到云端新链接，下次播放重写；
     * 云端已去掉链接的孤儿文件也一并清掉。链接新内容本轮还没拉到时跳过，下轮再校验。
     * 返回 (歌词被删, 封面被删)。
     */
    fun dropStaleFieldFiles(
        context: Context,
        key: String,
        coverLink: String?,
        lyricsLink: String?
    ): Pair<Boolean, Boolean> {
        val fs = fs(context)
        val dir = entryDirName(key)
        var lyricsDropped = false
        var coverDropped = false

        val lyricsStale = when {
            lyricsLink.isNullOrBlank() -> fs.fileUri(dir, LYRICS_FILE) != null
            else -> {
                val fresh = FieldCache.cachedOrNull(context, FieldCache.KIND_LYRIC, lyricsLink)
                if (fresh == null) false else {
                    val freshLen = fresh.length()
                    val oldLen = fs.fileSize(dir, LYRICS_FILE)
                    oldLen > 0L && (freshLen != oldLen || runCatching {
                        fresh.readText() != fs.readText(dir, LYRICS_FILE)
                    }.getOrDefault(false))
                }
            }
        }
        if (lyricsStale && fs.deleteFile(dir, LYRICS_FILE)) lyricsDropped = true

        val coverStale = when {
            coverLink.isNullOrBlank() -> fs.fileUri(dir, COVER_FILE) != null
            else -> {
                val fresh = FieldCache.cachedOrNull(context, FieldCache.KIND_COVER, coverLink)
                if (fresh == null) false else {
                    val freshLen = fresh.length()
                    val oldLen = fs.fileSize(dir, COVER_FILE)
                    oldLen > 0L && (freshLen != oldLen || runCatching {
                        val old = fs.openInput(dir, COVER_FILE)?.use { it.readBytes() }
                        old == null || !old.contentEquals(fresh.readBytes())
                    }.getOrDefault(false))
                }
            }
        }
        if (coverStale && fs.deleteFile(dir, COVER_FILE)) coverDropped = true

        return lyricsDropped to coverDropped
    }

    // ── 扫描与删除 ──────────────────────────────────────────────────────────

    /** 扫描全部缓存条目（含只缓存了字段信息/封面/歌词、音频尚未缓存的部分条目） */
    fun loadAll(context: Context): List<Entry> {
        val fs = fs(context)
        val result = ArrayList<Entry>()
        for (entry in fs.listEntries()) {
            val metaText = fs.readText(entry.name, META_FILE) ?: continue
            val item = runCatching { gson.fromJson(metaText, MusicItem::class.java) }.getOrNull() ?: continue
            val audio = audioFileName(entry.files)
            val coverLink = item.cover?.trim()?.takeIf { it.isNotBlank() }
            val lyricsLink = item.lyrics?.trim()?.takeIf { it.isNotBlank() }
            result.add(
                Entry(
                    key = item.stableKey(),
                    item = item,
                    audioSize = audio?.let { entry.files[it] } ?: 0L,
                    cachedAt = entry.metaModified,
                    coverLink = coverLink,
                    coverSize = FieldCache.cachedOrNull(context, FieldCache.KIND_COVER, coverLink)
                        ?.length() ?: 0L,
                    lyricsLink = lyricsLink,
                    lyricsSize = FieldCache.cachedOrNull(context, FieldCache.KIND_LYRIC, lyricsLink)
                        ?.length() ?: 0L,
                    // 按逻辑名取：provider 可能给名字补过后缀
                    metaSize = entry.files.logicalSize(META_FILE),
                )
            )
        }
        return result.sortedByDescending { it.cachedAt }
    }

    /** 删除缓存条目（只删缓存目录内的那一个条目目录，不触碰歌曲下载） */
    fun delete(context: Context, key: String): Boolean = fs(context).deleteEntry(entryDirName(key))

    fun totalSizeBytes(context: Context): Long =
        runCatching { fs(context).totalSize() }.getOrDefault(0L)

    // ============ 删除留痕（tombstone） ============
    // 字段级缓存会在每次 JSON 刷新时把「条目字段信息 + 封面/歌词」写回缓存目录，
    // 导致用户在「缓存歌曲管理」里删掉的条目下次启动又冒出来。这里把被删过的身份记下来，
    // 字段同步跳过它们；只有再次播放/下载（writeAudio）才算用户主动要缓存，撤销留痕。
    //
    // ⚠️ 这个文件固定放在**默认根**下，不跟缓存一起搬到 SAF 目录：
    // 它是应用自己的状态，且换根过程中必须有稳定的落脚点。
    private const val DELETED_FILE = "deleted_keys.txt"

    @Volatile private var deletedCache: Set<String>? = null
    @Volatile private var deletedCacheStamp: Long = -1L

    private fun deletedFile(context: Context): File =
        File(CacheStorage.defaultRoot(context), DELETED_FILE)

    private fun deletedSet(context: Context): Set<String> {
        val file = deletedFile(context)
        val stamp = if (file.isFile) file.lastModified() else 0L
        deletedCache?.let { if (deletedCacheStamp == stamp) return it }
        val set = runCatching {
            if (!file.isFile) emptySet() else file.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toHashSet()
        }.getOrDefault(emptySet())
        deletedCache = set
        deletedCacheStamp = stamp
        return set
    }

    private fun writeDeletedSet(context: Context, set: Set<String>) {
        val root = CacheStorage.defaultRoot(context)
        if (!root.isDirectory && !root.mkdirs()) return
        val file = File(root, DELETED_FILE)
        runCatching {
            if (set.isEmpty()) {
                file.delete()
            } else {
                file.writeText(set.joinToString("\n"))
            }
        }
        deletedCache = set
        deletedCacheStamp = if (file.isFile) file.lastModified() else 0L
    }

    /** 该条目是否被用户删除过（字段同步据此跳过，避免删了又回来） */
    fun isDeleted(context: Context, key: String): Boolean =
        key.isNotBlank() && sha256(key) in deletedSet(context)

    fun markDeleted(context: Context, key: String) {
        if (key.isBlank()) return
        writeDeletedSet(context, deletedSet(context) + sha256(key))
    }

    /** 撤销删除留痕（再次播放/下载缓存时调用） */
    fun clearDeleted(context: Context, key: String) {
        if (key.isBlank()) return
        val current = deletedSet(context)
        val token = sha256(key)
        if (token !in current) return
        writeDeletedSet(context, current - token)
    }

    private fun sha256(text: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }
}
