package com.sennagiapp.mgaide.data.douyin

import java.security.MessageDigest
import java.util.Locale

/**
 * 抖音 `x-secsdk-web-signature`（WebSign）第二层签名（Kotlin 移植）。
 *
 * 2026-12-14 真机：`/aweme/v1/web/aweme/post/` 带上 `a_bogus` 后服务端改报
 * `Signature Not Found` —— 该接口在 `a_bogus` 之外还要求这层签名，缺了直接 403。
 * 算法逆向自抖音 secsdk（runtime_bundler_34.js），参考 JoeanAmier/TikTokDownloader
 * 的 `websign.py`（Apache 2.0，原作者 Evil0ctal）。
 *
 * 流程：query（已含 uifid 与 a_bogus）→ 追加 `timestamp=<秒>` → 按 WebSign 规则重编码
 * → `md5(uifid_timestamp_SALT_hashed)` → 拼到 query 末尾。
 */
internal object WebSign {

    private const val SALT = "A96D855A08C0A9707F8BEF0D9A527E4E"
    private const val SIGNATURE_PARAM = "x-secsdk-web-signature"
    private const val UIFID_PARAM = "uifid"
    private const val TIMESTAMP_PARAM = "timestamp"

    /** 对 query 追加 timestamp 并签名；返回可直接发送的最终 query。 */
    fun sign(query: String, uifid: String, nowSeconds: Long = System.currentTimeMillis() / 1000): String {
        val stamp = nowSeconds.toString()
        val pairs = parsePairs(query)
        val hasUifid = pairs.any { it.first == UIFID_PARAM }
        val mutable = pairs.toMutableList()
        if (!hasUifid) mutable.add(UIFID_PARAM to uifid)
        mutable.add(TIMESTAMP_PARAM to stamp)
        val hashed = encodePairs(mutable)
        val signature = md5Hex("${uifid}_${stamp}_${SALT}_${hashed}")
        return "$hashed&$SIGNATURE_PARAM=$signature"
    }

    /** 拆 query；保留字面 `+`，其余按百分号解码。 */
    private fun parsePairs(query: String): List<Pair<String, String>> =
        query.split("&").filter { it.isNotEmpty() }.map { part ->
            val idx = part.indexOf('=')
            if (idx < 0) percentDecode(part) to ""
            else percentDecode(part.substring(0, idx)) to percentDecode(part.substring(idx + 1))
        }

    /** WebSign 编码：除 `*-._` 与字母数字外全部百分号编码，空格用 `%20`（不是 `+`）。 */
    private fun encodePairs(pairs: List<Pair<String, String>>): String =
        pairs.joinToString("&") { (k, v) -> "${percentEncode(k)}=${percentEncode(v)}" }

    private fun percentEncode(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = ch.code
            val safe = c in 0x21..0x7E && (Character.isLetterOrDigit(c) || c == '*'.code || c == '-'.code || c == '.'.code || c == '_'.code)
            if (safe) sb.append(ch) else {
                val bytes = ch.toString().toByteArray(Charsets.UTF_8)
                for (b in bytes) sb.append('%').append(String.format(Locale.ROOT, "%02X", b.toInt() and 0xFF))
            }
        }
        return sb.toString()
    }

    private fun percentDecode(s: String): String {
        if (!s.contains('%')) return s
        val out = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '%' && i + 2 < s.length) {
                val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) { out.write(hex); i += 3; continue }
            }
            out.write(ch.code and 0xFF)
            i++
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    private fun md5Hex(s: String): String {
        val d = MessageDigest.getInstance("MD5").digest(s.toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }
}
