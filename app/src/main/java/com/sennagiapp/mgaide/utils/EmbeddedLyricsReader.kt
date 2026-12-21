package com.sennagiapp.mgaide.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.DataInputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.util.Locale

/**
 * 音频文件内嵌歌词读取器（字节级自解析，不依赖 MediaMetadataRetriever）。
 *
 * 为什么不用 `MediaMetadataRetriever.extractMetadata(5)`：Android 的 retriever 在大多数
 * OEM 实现上**不返回歌词字段**（Symphony 的文档原话："Android's MediaMetadataRetriever does
 * not provide lyrics extraction capabilities"），小米 / 部分 ROM 上 FLAC / MP4 一律 null。
 * Media3 1.4.1 的 `Id3Decoder` 也只解 `TXXX` 文本帧，不解 `USLT`。
 *
 * 这里照 AntennaPod `parser/media` 的思路直接读字节：
 *  · MP3  → ID3v2.2 / 2.3 / 2.4 的 `USLT`（非同步歌词）、`SYLT`（同步歌词，转 LRC）、
 *           `TXXX` 的 `LYRICS` / `UNSYNCEDLYRICS` / `SYNCEDLYRICS` 描述
 *  · FLAC → `VORBIS_COMMENT` 块的 `LYRICS` / `UNSYNCEDLYRICS` / `SYNCEDLYRICS`
 *  · MP4/M4A → `moov.udta.meta.ilst.©lyr` atom
 *  · OGG/OPUS → 跳过，Vorbis 注释的 `LYRICS`
 *
 * 读取策略：只读文件头（ID3 标签最大 256MB 但通常 < 1MB；FLAC 元数据块头几 KB；MP4 的
 * `moov` 可能在文件尾，需要走 atom 跳转），不把整个文件读进内存。
 */
object EmbeddedLyricsReader {
    private const val TAG = "EmbeddedLyrics"

    /** ID3v2 标签头最多读这么多（实际遇到更大的也放弃，防止异常文件拖慢扫描）。 */
    private const val MAX_ID3_TAG_BYTES = 16 * 1024 * 1024

    /** MP4 atom 遍历的最大深度 / 最多跳转次数，防止畸形文件死循环。 */
    private const val MAX_MP4_DEPTH = 8
    private const val MAX_MP4_ATOMS = 4096

    /**
     * 读内嵌歌词。返回 LRC 格式文本（带 `[mm:ss.xx]` 时间轴）或纯文本；读不到返回空串。
     * 失败一律返回空串，不抛异常（调用方按「没有歌词」处理）。
     */
    fun read(context: Context, audioUri: String?): String {
        if (audioUri.isNullOrBlank()) return ""
        return runCatching {
            when {
                audioUri.startsWith("content://") ->
                    context.contentResolver.openInputStream(Uri.parse(audioUri))?.use { readFrom(it) }.orEmpty()
                audioUri.startsWith("file://") ->
                    File(Uri.parse(audioUri).path.orEmpty()).takeIf { it.exists() }?.inputStream()?.use { readFrom(it) }.orEmpty()
                audioUri.startsWith("http") -> ""
                else -> File(audioUri).takeIf { it.exists() }?.inputStream()?.use { readFrom(it) }.orEmpty()
            }
        }.getOrElse {
            Log.w(TAG, "read failed: $audioUri", it)
            ""
        }
    }

    /** 从输入流读。按文件头判断容器格式，分派到对应解析器。 */
    fun readFrom(input: InputStream): String {
        val din = DataInputStream(input.buffered(64 * 1024))
        val head = ByteArray(12)
        val n = readFully(din, head)
        if (n < 4) return ""
        val isFlac = head[0] == 'f'.code.toByte() && head[1] == 'L'.code.toByte() &&
            head[2] == 'a'.code.toByte() && head[3] == 'C'.code.toByte()
        val isId3 = head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() &&
            head[2] == '3'.code.toByte()
        val isMp4 = n >= 12 && isMp4Brand(head)
        val isOgg = head[0] == 'O'.code.toByte() && head[1] == 'g'.code.toByte() &&
            head[2] == 'g'.code.toByte() && head[3] == 'S'.code.toByte()

        // 需要回放文件头：重新包一层 PushbackInputStream
        val pushback = java.io.PushbackInputStream(din, 12)
        pushback.unread(head, 0, n)

        return when {
            isFlac -> readFlac(pushback)
            isId3 -> readId3(pushback)
            isMp4 -> readMp4(pushback)
            isOgg -> readOgg(pushback)
            else -> ""
        }
    }

    private fun isMp4Brand(head: ByteArray): Boolean {
        val brand = String(head, 4, 4, Charsets.ISO_8859_1)
        return brand in setOf("isom", "iso2", "M4A ", "M4B ", "mp42", "ftyp", "avc1", "qt  ")
    }

    // ── ID3v2 ─────────────────────────────────────────────────────────────────

    private fun readId3(input: InputStream): String {
        val din = DataInputStream(input)
        val header = ByteArray(10)
        if (readFully(din, header) < 10) return ""
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) return ""
        val major = header[3].toInt() and 0xFF
        val flags = header[5].toInt() and 0xFF
        val size = syncsafeInt(header, 6)
        if (size <= 0 || size > MAX_ID3_TAG_BYTES) return ""

        val tag = ByteArray(size)
        if (readFully(din, tag) < size) return ""

        // 有扩展头：跳过（v2.3 / v2.4）
        var pos = 0
        if (flags and 0x40 != 0 && major >= 3) {
            if (tag.size < 4) return ""
            val extSize = if (major == 4) syncsafeInt(tag, 0) else beInt(tag, 0)
            pos += 4 + extSize
            if (major == 3) pos -= 4 // v2.3 扩展头大小含自身 4 字节
        }
        // 有脚（v2.4）：不用管，帧循环到末尾自然停

        var uslt: String? = null
        var sylt: String? = null
        val txxxCandidates = mutableListOf<Pair<String, String>>()
        var frameCount = 0

        while (pos + 10 <= tag.size && frameCount < 10000) {
            frameCount++
            val id: String
            val frameSize: Int
            val frameFlags: Int
            when (major) {
                2 -> { // v2.2：3 字节 ID + 3 字节大小
                    if (pos + 6 > tag.size) break
                    id = String(tag, pos, 3, Charsets.ISO_8859_1)
                    frameSize = beInt24(tag, pos + 3)
                    frameFlags = 0
                    pos += 6
                }
                3 -> {
                    id = String(tag, pos, 4, Charsets.ISO_8859_1)
                    frameSize = beInt(tag, pos + 4)
                    frameFlags = (tag[pos + 8].toInt() and 0xFF shl 8) or (tag[pos + 9].toInt() and 0xFF)
                    pos += 10
                }
                else -> { // v2.4
                    id = String(tag, pos, 4, Charsets.ISO_8859_1)
                    frameSize = syncsafeInt(tag, pos + 4)
                    frameFlags = (tag[pos + 8].toInt() and 0xFF shl 8) or (tag[pos + 9].toInt() and 0xFF)
                    pos += 10
                }
            }
            if (frameSize <= 0 || pos + frameSize > tag.size) break
            if (!id[0].isLetterOrDigit() && id[0] != 'T') break // 填充 / 垃圾

            val body = tag.copyOfRange(pos, pos + frameSize)
            pos += frameSize

            // 跳过压缩 / 加密 / 分组帧（极少数文件，不支持）
            if (major >= 3) {
                val compressed = frameFlags and (if (major == 3) 0x0080 else 0x0008) != 0
                val encrypted = frameFlags and (if (major == 3) 0x0040 else 0x0004) != 0
                if (compressed || encrypted) continue
            }

            when (id) {
                "USLT", "ULT" -> {
                    val text = parseUslt(body)
                    if (!text.isNullOrBlank() && uslt == null) uslt = text
                }
                "SYLT", "SLT" -> {
                    val text = parseSylt(body)
                    if (!text.isNullOrBlank() && sylt == null) sylt = text
                }
                "TXXX", "TXX" -> {
                    val (desc, value) = parseTextFrame(body, major)
                    val d = desc.uppercase(Locale.ROOT)
                    if (d in LYRICS_TXXX_KEYS) txxxCandidates += d to value
                }
            }
            if (uslt != null && sylt != null) break
        }

        // 优先级：SYLT（带时间轴，转 LRC）> USLT（通常是 LRC 文本）> TXXX
        return sylt ?: uslt ?: txxxCandidates.firstOrNull()?.second.orEmpty()
    }

    private val LYRICS_TXXX_KEYS = setOf("LYRICS", "UNSYNCEDLYRICS", "SYNCEDLYRICS", "LYRIC", "UNSYNCED LYRICS")

    /** USLT 帧：编码 1 字节 + 语言 3 字节 + 内容描述（以 $00 / $00 00 结尾）+ 歌词文本。 */
    private fun parseUslt(body: ByteArray): String? {
        if (body.size < 5) return null
        val cs = charsetOf(body[0]) ?: return null
        var i = 4
        // 跳过内容描述
        i = skipZeroTerminated(body, i, cs)
        if (i >= body.size) return ""
        return String(body, i, body.size - i, cs).trimEnd('\u0000').trim()
    }

    /** SYLT 帧（同步歌词）：编码 + 语言 + 时间戳格式 + 内容类型 + 描述 + [文本 $00 时间戳(4B)]… → LRC。 */
    private fun parseSylt(body: ByteArray): String? {
        if (body.size < 7) return null
        val cs = charsetOf(body[0]) ?: return null
        val useMs = body[4].toInt() == 2 // 1 = MPEG frames, 2 = milliseconds
        if (!useMs) return null
        var i = 6
        i = skipZeroTerminated(body, i, cs)
        val sb = StringBuilder()
        while (i < body.size) {
            val textStart = i
            val textEnd = indexOfZero(body, textStart, cs)
            if (textEnd < 0) break
            val text = String(body, textStart, textEnd - textStart, cs)
            var tsPos = textEnd + terminatorLen(cs)
            if (tsPos + 4 > body.size) break
            val ts = beInt(body, tsPos)
            tsPos += 4
            i = tsPos
            if (text.isBlank()) continue
            sb.append('[').append(formatLrcTime(ts)).append(']').append(text).append('\n')
        }
        return sb.toString().trim()
    }

    private fun parseTextFrame(body: ByteArray, major: Int): Pair<String, String> {
        if (body.isEmpty()) return "" to ""
        val cs = charsetOf(body[0]) ?: return "" to ""
        var i = 1
        // v2.4 的 TXXX 多值用 $00 分隔；v2.2/2.3 整段一个值
        val descEnd = indexOfZero(body, i, cs)
        if (descEnd < 0) return "" to String(body, i, body.size - i, cs)
        val desc = String(body, i, descEnd - i, cs)
        i = descEnd + terminatorLen(cs)
        if (i >= body.size) return desc to ""
        return desc to String(body, i, body.size - i, cs).trimEnd('\u0000').trim()
    }

    // ── FLAC ──────────────────────────────────────────────────────────────────

    private fun readFlac(input: InputStream): String {
        val din = DataInputStream(input)
        // 跳过 "fLaC"
        if (din.skipBytes(4) < 4) return ""
        // METADATA_BLOCK_HEADER: 1 字节 (last-flag << 7 | type) + 3 字节长度
        var blocks = 0
        while (blocks++ < 64) {
            val h = ByteArray(4)
            if (readFully(din, h) < 4) return ""
            val last = h[0].toInt() and 0x80 != 0
            val type = h[0].toInt() and 0x7F
            val len = beInt24(h, 1)
            if (type == 4) { // VORBIS_COMMENT
                val body = ByteArray(len)
                if (readFully(din, body) < len) return ""
                return parseVorbisComment(body)
            }
            if (din.skipBytes(len) < len) return ""
            if (last) break
        }
        return ""
    }

    /** Vorbis 注释：vendor_len + vendor + count + [len + "KEY=value"]… */
    fun parseVorbisComment(body: ByteArray): String {
        var pos = 0
        if (body.size < 4) return ""
        val vendorLen = leInt(body, pos)
        pos += 4 + vendorLen
        if (pos + 4 > body.size) return ""
        val count = leInt(body, pos)
        pos += 4
        val hits = mutableListOf<Pair<String, String>>()
        repeat(count) {
            if (pos + 4 > body.size) return@repeat
            val len = leInt(body, pos)
            pos += 4
            if (len < 0 || pos + len > body.size) return@repeat
            val entry = String(body, pos, len, Charsets.UTF_8)
            pos += len
            val eq = entry.indexOf('=')
            if (eq > 0) {
                val key = entry.substring(0, eq).uppercase(Locale.ROOT)
                val value = entry.substring(eq + 1)
                if (key in LYRICS_TXXX_KEYS) hits += key to value
            }
        }
        // 带时间轴的优先
        return hits.firstOrNull { it.first == "SYNCEDLYRICS" }?.second
            ?: hits.firstOrNull { it.first == "LYRICS" }?.second
            ?: hits.firstOrNull()?.second
            ?: ""
    }

    // ── MP4 / M4A ────────────────────────────────────────────────────────────

    /**
     * MP4 / M4A：走 atom 流式遍历找 `moov.udta.meta.ilst.©lyr.data`。
     * 只把容器 atom（moov/udta/meta/ilst）的 payload 读进内存，`mdat` 等大块直接 skip。
     */
    private fun readMp4(input: InputStream): String {
        val din = DataInputStream(input)
        // 顶层：找 moov
        val moov = findAtomPayload(din, "moov", Long.MAX_VALUE) ?: return ""
        // moov → udta
        val udta = findAtomPayload(DataInputStream(moov.inputStream()), "udta") ?: return ""
        // udta → meta（FullBox，payload 前 4 字节是 version/flags，atom 树从 +4 开始）
        val meta = findAtomPayload(DataInputStream(udta.inputStream()), "meta") ?: return ""
        if (meta.size <= 4) return ""
        val ilst = findAtomPayload(DataInputStream(meta.inputStream(4, meta.size - 4)), "ilst") ?: return ""
        val lyr = findAtomPayload(DataInputStream(ilst.inputStream()), "\u00a9lyr") ?: return ""
        val data = findAtomPayload(DataInputStream(lyr.inputStream()), "data") ?: return ""
        // data atom：4 字节 type(1=文本) + 4 字节 locale + 文本
        if (data.size <= 8) return ""
        return String(data, 8, data.size - 8, Charsets.UTF_8).trim().trimEnd('\u0000')
    }

    /**
     * 在当前流里顺序找 [type] 的 atom，返回它的 payload（读进内存）；其余 atom（含大 mdat）直接 skip。
     * 找不到返回 null。
     */
    private fun findAtomPayload(din: DataInputStream, type: String, limit: Long = Long.MAX_VALUE): ByteArray? {
        var consumed = 0L
        var steps = 0
        while (steps++ < MAX_MP4_ATOMS && consumed < limit) {
            val h = ByteArray(8)
            if (readFully(din, h) < 8) return null
            var size = beInt(h, 0).toLong() and 0xFFFFFFFFL
            val t = String(h, 4, 4, Charsets.ISO_8859_1)
            var headerLen = 8L
            if (size == 1L) {
                val ext = ByteArray(8)
                if (readFully(din, ext) < 8) return null
                size = beLong(ext, 0)
                headerLen = 16L
            } else if (size == 0L) {
                // 到流末尾
                val rest = runCatching { din.available() }.getOrDefault(0).toLong()
                size = headerLen + rest
            }
            val payloadLen = (size - headerLen).coerceAtLeast(0L)
            consumed += size
            if (t == type) {
                if (payloadLen > 64L * 1024 * 1024) return null
                val payload = ByteArray(payloadLen.toInt())
                return if (readFully(din, payload) >= payload.size) payload else null
            }
            // skip：DataInputStream.skipBytes 可能少跳，循环补齐
            var left = payloadLen
            while (left > 0) {
                val skipped = din.skip(left)
                if (skipped <= 0) {
                    // skip 失败就用 read 丢
                    val chunk = ByteArray(minOf(left, 1L shl 16).toInt())
                    val r = readFully(din, chunk)
                    if (r <= 0) return null
                    left -= r
                } else {
                    left -= skipped
                }
            }
        }
        return null
    }

    // ── OGG / OPUS ───────────────────────────────────────────────────────────

    /** Ogg 的 Vorbis 注释在第二页； simplistic：扫前 64KB 找 "LYRICS=" 文本。 */
    private fun readOgg(input: InputStream): String {
        val buf = ByteArray(64 * 1024)
        val n = readFully(input, buf)
        val text = String(buf, 0, n, Charsets.ISO_8859_1)
        // 找 LYRICS= 或 UNSYNCEDLYRICS= 字段，读到一个二进制 0 或者下一个长度字段
        for (key in listOf("LYRICS=", "UNSYNCEDLYRICS=", "SYNCEDLYRICS=")) {
            val idx = text.indexOf(key, ignoreCase = true)
            if (idx >= 0) {
                val start = idx + key.length
                var end = text.indexOf("\u0000", start)
                if (end < 0 || end - start > 200000) end = n.coerceAtMost(start + 200000)
                val value = text.substring(start, end)
                if (value.isNotBlank()) return value.trim()
            }
    }
        return ""
    }

    // ── 工具 ──────────────────────────────────────────────────────────────────

    private fun charsetOf(b: Byte): Charset? = when (b) {
        0.toByte() -> Charsets.ISO_8859_1
        1.toByte() -> Charsets.UTF_16
        2.toByte() -> Charsets.UTF_16BE
        3.toByte() -> Charsets.UTF_8
        else -> null
    }

    private fun terminatorLen(cs: Charset) = if (cs == Charsets.UTF_16 || cs == Charsets.UTF_16BE) 2 else 1

    private fun indexOfZero(body: ByteArray, from: Int, cs: Charset): Int {
        val step = terminatorLen(cs)
        var i = from
        while (i + step <= body.size) {
            if (body[i] == 0.toByte() && (step == 1 || body[i + 1] == 0.toByte())) return i
            i += step
        }
        return -1
    }

    private fun skipZeroTerminated(body: ByteArray, from: Int, cs: Charset): Int {
        val end = indexOfZero(body, from, cs)
        return if (end < 0) body.size else end + terminatorLen(cs)
    }

    /** 4 字节 syncsafe（每字节只用低 7 位）。 */
    private fun syncsafeInt(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0x7F) shl 21) or ((b[off + 1].toInt() and 0x7F) shl 14) or
            ((b[off + 2].toInt() and 0x7F) shl 7) or (b[off + 3].toInt() and 0x7F)

    private fun beInt(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 24) or ((b[off + 1].toInt() and 0xFF) shl 16) or
            ((b[off + 2].toInt() and 0xFF) shl 8) or (b[off + 3].toInt() and 0xFF)

    private fun beInt24(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 16) or ((b[off + 1].toInt() and 0xFF) shl 8) or (b[off + 2].toInt() and 0xFF)

    private fun beLong(b: ByteArray, off: Int): Long {
        var v = 0L
        for (i in 0 until 8) v = (v shl 8) or (b[off + i].toLong() and 0xFF)
        return v
    }

    private fun leInt(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun readFully(din: InputStream, b: ByteArray): Int {
        var off = 0
        while (off < b.size) {
            val r = din.read(b, off, b.size - off)
            if (r < 0) break
            off += r
        }
        return off
    }

    private fun formatLrcTime(ms: Int): String {
        val total = ms / 1000
        val m = total / 60
        val s = total % 60
        val centis = (ms % 1000) / 10
        return String.format(Locale.ROOT, "%02d:%02d.%02d", m, s, centis)
    }
}
