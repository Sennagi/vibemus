package com.sennagiapp.mgaide.data.douyin

import java.net.URLEncoder
import kotlin.random.Random

/**
 * 抖音 Web 接口的 `a_bogus` 签名（Kotlin 移植）。
 *
 * 2026-12-14 用户「有没有什么开源项目参考」：真机坐实 WebView 里裸 fetch
 * `/aweme/v1/web/aweme/post/` 会被服务端挂起到超时 —— 该接口要求 `a_bogus`
 * 签名（与 Cookie 绑定）。参考业界成熟实现（JoeanAmier/TikTokDownloader、
 * Evil0ctal/Douyin_TikTok_Download_API、DLWangSan/douyin_parse 的 `abogus.py`），
 * 它们的共同路线都是「用户 Cookie + 本地算签名 + 纯 HTTP 直连」，不依赖浏览器。
 * 本文件按 `abogus.py` 逐函数移植，算法：随机串 + (参数 SM3 + 方法 SM3 + 时间戳)
 * → RC4(key="y") → 自定义 Base64（s4 字符表）。
 *
 * SM3（国密哈希）内联实现，不引第三方库。
 */
internal object ABogus {

    private const val END_STRING = "cus"
    private val ARGUMENTS = intArrayOf(0, 1, 14)
    private val UA_KEY = "\u0000\u0001\u000e"
    private val VERSION = intArrayOf(1, 0, 1, 5)

    /** 桌面 Chrome 固定的浏览器特征串（与 [DESKTOP_UA] 配套）。 */
    private const val BROWSER = "1536|742|1536|864|0|0|0|0|1536|864|1536|864|1536|742|24|24|MacIntel"

    /** UA 特征码：对应桌面 Chrome UA 的固定值（abogus.py 默认值）。 */
    private val UA_CODE = intArrayOf(
        76, 98, 15, 131, 97, 245, 224, 133, 122, 199,
        241, 166, 79, 34, 90, 191, 128, 126, 122, 98,
        66, 11, 14, 40, 49, 110, 110, 173, 67, 96, 138, 252,
    )

    private const val CHARSET_S4 =
        "Dkdpgh2ZmsQB80/MfvV36XI1R45-WUAlEixNLwoqYTOPuzKFjJnry79HbGcaStCe"

    private val browserCode = BROWSER.map { it.code }.toIntArray()

    /** 生成 `a_bogus` 签名（已 URL 编码，可直接拼到 query）。 */
    fun sign(query: String, method: String = "GET"): String {
        val s1 = generateString1()
        val s2 = generateString2(query, method)
        return encodeResult(s1 + s2)
    }

    // ---- 随机串 ----

    private fun randomList(a: Int? = null, b: Int = 170, c: Int = 85, d: Int = 0, e: Int = 0, f: Int = 0, g: Int = 0): IntArray {
        val r = a ?: (Random.nextDouble() * 10000).toInt()
        val v1 = r and 255
        val v2 = r shr 8
        return intArrayOf(v1 and b or d, v1 and c or e, v2 and b or f, v2 and c or g)
    }

    private fun fromCharCode(vararg codes: Int) = buildString { codes.forEach { append(it.toChar()) } }

    private fun generateString1(): String =
        fromCharCode(*randomList(b = 170, c = 85, d = 1, e = 2, f = 5, g = 45 and 170)) +
            fromCharCode(*randomList(b = 170, c = 85, d = 1)) +
            fromCharCode(*randomList(b = 170, c = 85, d = 1, e = 0, f = 5))

    // ---- 字符串 2 ----

    private fun generateString2(query: String, method: String): String {
        val a = list4List(query, method)
        val e = endCheckNum(a)
        val full = a + browserCode + intArrayOf(e)
        return rc4Encrypt(fromCharCode(*full), "y")
    }

    private fun list4List(query: String, method: String): IntArray {
        val start = System.currentTimeMillis()
        val end = start + Random.nextInt(4, 9)
        val params = sm3Bytes(query + END_STRING)
        val m = sm3Bytes(method + END_STRING)
        fun b(v: Long, shift: Int) = ((v shr shift) and 0xFF).toInt()
        return list4(
            b(end, 24), params[21], UA_CODE[23],
            b(end, 16), params[22], UA_CODE[24],
            b(end, 8), b(end, 0),
            b(start, 24), b(start, 16),
            b(start, 8), b(start, 0),
            m[21], m[22],
            b(end, 32), b(start, 32),
            browserCode.size,
        )
    }

    private fun list4(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int, g: Int, h: Int, i: Int, j: Int, k: Int, m: Int, n: Int, o: Int, p: Int, q: Int, r: Int): IntArray =
        intArrayOf(
            44, a, 0, 0, 0, 0, 24, b, n, 0, c, d, 0, 0, 0, 1, 0, 239,
            e, o, f, g, 0, 0, 0, 0, h, 0, 0, 14, i, j, 0, k, m, 3, p, 1,
            q, 1, r, 0, 0, 0,
        )

    private fun endCheckNum(arr: IntArray): Int = arr.fold(0) { acc, v -> acc xor v }

    // ---- RC4 ----

    private fun rc4Encrypt(plaintext: String, key: String): String {
        val s = IntArray(256) { it }
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + key[i % key.length].code) % 256
            val t = s[i]; s[i] = s[j]; s[j] = t
        }
        var i = 0; j = 0
        return buildString {
            for (ch in plaintext) {
                i = (i + 1) % 256
                j = (j + s[i]) % 256
                val t = s[i]; s[i] = s[j]; s[j] = t
                append((s[(s[i] + s[j]) % 256] xor ch.code).toChar())
            }
        }
    }

    // ---- 自定义 Base64（s4） ----

    private fun encodeResult(s: String): String {
        val cs = CHARSET_S4
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val rem = s.length - i
            if (rem >= 3) {
                val n = (s[i].code shl 16) or (s[i + 1].code shl 8) or s[i + 2].code
                out.append(cs[(n shr 18) and 63]); out.append(cs[(n shr 12) and 63])
                out.append(cs[(n shr 6) and 63]); out.append(cs[n and 63])
                i += 3
            } else if (rem == 2) {
                val n = (s[i].code shl 16) or (s[i + 1].code shl 8)
                out.append(cs[(n shr 18) and 63]); out.append(cs[(n shr 12) and 63]); out.append(cs[(n shr 6) and 63])
                i += 2
            } else {
                val n = s[i].code shl 16
                out.append(cs[(n shr 18) and 63]); out.append(cs[(n shr 12) and 63])
                i += 1
            }
        }
        out.append("=".repeat((4 - out.length % 4) % 4))
        return out.toString()
    }

    // ---- SM3（国密哈希，GB/T 32905-2016，内联实现，不引第三方库） ----

    private fun sm3Bytes(data: String): IntArray = sm3(data.toByteArray(Charsets.UTF_8)).map { it.toInt() and 0xFF }.toIntArray()

    /** SM3 摘要：32 字节。internal 以便单测对照 GB/T 32905 标准向量。 */
    internal fun sm3(msg: ByteArray): ByteArray {
        val IV = longArrayOf(
            0x7380166fL, 0x4914b2b9L, 0x172442d7L, 0xda8a0600L,
            0xa96f30bcL, 0x163138aaL, 0xe38dee4dL, 0xb0fb0e4eL,
        )
        fun p0(x: Long) = (x xor rotl(x, 9) xor rotl(x, 17)) and 0xffffffffL
        fun p1(x: Long) = (x xor rotl(x, 15) xor rotl(x, 23)) and 0xffffffffL
        fun ff(j: Int, x: Long, y: Long, z: Long) = if (j < 16) x xor y xor z else (x and y) or (x and z) or (y and z)
        fun gg(j: Int, x: Long, y: Long, z: Long) = if (j < 16) x xor y xor z else (x and y) or (x.inv() and 0xffffffffL and z)

        // 填充：1 bit + 0 bit + 64 bit 长度
        val bitLen = msg.size.toLong() * 8
        val padLen = ((56 - (msg.size + 1) % 64) + 64) % 64
        val padded = msg + ByteArray(1) { 0x80.toByte() } + ByteArray(padLen) +
            ByteArray(8) { i -> (bitLen ushr (56 - i * 8)).toByte() }

        var v = IV.copyOf()
        for (off in padded.indices step 64) {
            val w = LongArray(68)
            for (i in 0 until 16) {
                w[i] = ((padded[off + i * 4].toLong() and 0xFF) shl 24) or
                    ((padded[off + i * 4 + 1].toLong() and 0xFF) shl 16) or
                    ((padded[off + i * 4 + 2].toLong() and 0xFF) shl 8) or
                    (padded[off + i * 4 + 3].toLong() and 0xFF)
            }
            for (i in 16 until 68) {
                w[i] = p1(w[i - 16] xor w[i - 9] xor rotl(w[i - 3], 15)) xor rotl(w[i - 13], 7) xor w[i - 6]
            }
            // W'[j] = W[j] ^ W[j+4]
            val w1 = LongArray(64) { w[it] xor w[it + 4] }
            var a = v[0]; var b = v[1]; var c = v[2]; var d = v[3]
            var e = v[4]; var f = v[5]; var g = v[6]; var h = v[7]
            for (j in 0 until 64) {
                val t = if (j < 16) 0x79cc4519L else 0x7a879d8aL
                val ss1 = rotl((rotl(a, 12) + e + rotl(t, j % 32)) and 0xffffffffL, 7)
                val ss2 = ss1 xor rotl(a, 12)
                val tt1 = (ff(j, a, b, c) + d + ss2 + w1[j]) and 0xffffffffL
                val tt2 = (gg(j, e, f, g) + h + ss1 + w[j]) and 0xffffffffL
                d = c; c = rotl(b, 9); b = a; a = tt1
                h = g; g = rotl(f, 19); f = e; e = p0(tt2)
            }
            // 与初始向量异或（非加法）
            val nv = longArrayOf(a, b, c, d, e, f, g, h)
            v = LongArray(8) { v[it] xor nv[it] }
        }
        val out = ByteArray(32)
        v.forEachIndexed { i, x ->
            out[i * 4] = (x ushr 24).toByte(); out[i * 4 + 1] = (x ushr 16).toByte()
            out[i * 4 + 2] = (x ushr 8).toByte(); out[i * 4 + 3] = x.toByte()
        }
        return out
    }

    private fun rotl(x: Long, n: Int): Long = ((x shl n) or (x ushr (32 - n))) and 0xffffffffL

    fun urlEncode(s: String): String = URLEncoder.encode(s, "UTF-8")
}
