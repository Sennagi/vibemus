package com.sennagiapp.mgaide.data.local

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

/**
 * 云端 JSON 的「字段级资源缓存」。
 *
 * 曲库 Quku.json / 素材 mus sc.json / 专辑速听 album_per.json 这些数据源里，每个条目的每个字段
 * 本质就是一个链接：封面图、歌词（LRC 纯文本）、音频、BVID 等。缓存口径就是按**字段里的链接**
 * 判定：
 *  - 链接没变 → 继续用已经缓存好的文件（零网络）；
 *  - 链接变了 → 重新拉一份新的，旧文件由 [pruneUnreferenced] 在整轮同步后回收。
 *
 * 文件按链接的 sha1 命名，因此同一张封面被多首歌引用时只存一份；条目级的字段信息（含 bvId 等）
 * 由 [SongCache] 的 meta.json 承载（即"字段信息缓存"）。
 *
 * 目录：filesDir/field_cache/<kind>/<sha1(link)>
 */
object FieldCache {

    const val KIND_COVER = "cover"
    const val KIND_LYRIC = "lyric"

    private fun sha1(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }

    fun root(context: Context): File = File(context.applicationContext.filesDir, "field_cache")

    fun dirFor(context: Context, kind: String): File {
        val dir = File(root(context), kind)
        if (!dir.isDirectory) dir.mkdirs()
        return dir
    }

    /** 该链接对应的缓存文件路径（不保证存在） */
    fun fileFor(context: Context, kind: String, link: String): File =
        File(dirFor(context, kind), sha1(link.trim()))

    /** 命中缓存（存在且非空）返回文件，否则 null */
    fun cachedOrNull(context: Context, kind: String, link: String?): File? {
        val trimmed = link?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val file = fileFor(context, kind, trimmed)
        return if (file.isFile && file.length() > 0L) file else null
    }

    fun save(context: Context, kind: String, link: String, bytes: ByteArray): File? {
        if (bytes.isEmpty()) return null
        return runCatching {
            val file = fileFor(context, kind, link)
            file.writeBytes(bytes)
            if (file.length() > 0L) file else null
        }.getOrNull()
    }

    fun saveText(context: Context, kind: String, link: String, text: String): File? {
        if (text.isBlank()) return null
        return runCatching {
            val file = fileFor(context, kind, link)
            file.writeText(text)
            if (file.length() > 0L) file else null
        }.getOrNull()
    }

    /**
     * 按需拉取：已缓存直接返回本地文件；否则下载（歌词是纯文本，走 text()）。
     * 失败不抛异常，返回 null（调用方按"没缓存"处理）。
     */
    fun prefetch(context: Context, kind: String, link: String?, client: OkHttpClient): File? {
        val trimmed = link?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("http")) return null
        cachedOrNull(context, kind, trimmed)?.let { return it }
        return runCatching {
            val request = Request.Builder().url(trimmed).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body ?: return@use null
                if (kind == KIND_LYRIC) {
                    saveText(context, kind, trimmed, body.string())
                } else {
                    save(context, kind, trimmed, body.bytes())
                }
            }
        }.getOrNull()
    }

    fun sizeOf(context: Context, kind: String): Long =
        runCatching {
            dirFor(context, kind).listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        }.getOrDefault(0L)

    /** 某一类字段缓存的文件数 */
    fun countOf(context: Context, kind: String): Int =
        runCatching {
            dirFor(context, kind).listFiles()?.count { it.isFile } ?: 0
        }.getOrDefault(0)

    /** 字段缓存池概况（设置页展示用） */
    data class Stats(
        val coverCount: Int = 0,
        val coverSize: Long = 0L,
        val lyricCount: Int = 0,
        val lyricSize: Long = 0L
    ) {
        val totalSize: Long get() = coverSize + lyricSize
        val isEmpty: Boolean get() = coverCount == 0 && lyricCount == 0
    }

    fun stats(context: Context): Stats = Stats(
        coverCount = countOf(context, KIND_COVER),
        coverSize = sizeOf(context, KIND_COVER),
        lyricCount = countOf(context, KIND_LYRIC),
        lyricSize = sizeOf(context, KIND_LYRIC)
    )

    fun totalSize(context: Context): Long = sizeOf(context, KIND_COVER) + sizeOf(context, KIND_LYRIC)

    /** 清空某一类字段缓存，返回释放的字节数 */
    fun clearKind(context: Context, kind: String): Long {
        val dir = dirFor(context, kind)
        val freed = sizeOf(context, kind)
        runCatching { dir.listFiles()?.forEach { it.delete() } }
        return freed
    }

    /**
     * 回收「已经没有任何 JSON 条目引用」的字段文件（整轮同步结束后调用）。
     * 只清理 [keepLinks] 之外的；keepLinks 必须是**全部**数据源当前引用的链接全集，
     * 因此调用方要确保所有列表都抓取完成后再调用。
     */
    fun pruneUnreferenced(context: Context, kind: String, keepLinks: Set<String>): Int {
        if (keepLinks.isEmpty()) return 0
        val keepNames = keepLinks.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { sha1(it) }
            .toHashSet()
        var removed = 0
        runCatching {
            dirFor(context, kind).listFiles()?.forEach { file ->
                if (file.isFile && file.name !in keepNames) {
                    if (file.delete()) removed++
                }
            }
        }
        return removed
    }
}
