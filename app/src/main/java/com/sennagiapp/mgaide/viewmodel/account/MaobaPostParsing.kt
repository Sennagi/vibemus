package com.sennagiapp.mgaide.viewmodel.account

import android.os.Build
import android.text.Html
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun mgStripHtml(raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return ""
    val spanned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY)
    } else {
        @Suppress("DEPRECATION")
        Html.fromHtml(s)
    }
    return spanned.toString().trim()
}

internal fun mgNormalizeUrl(raw: String?): String? {
    val v = raw?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
    if (v.startsWith("http://", true) || v.startsWith("https://", true)) return v
    if (v.startsWith("//")) return "https:$v"
    return "https://2550505.com" + (if (v.startsWith("/")) v else "/$v")
}

internal fun mgNormalizeCreatedAt(raw: String?): String? {
    val v = raw?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
    val digits = v.all { it.isDigit() }
    if (!digits) return v

    val n = v.toLongOrNull() ?: return v
    val ms = when {
        v.length >= 13 -> n
        v.length == 10 -> n * 1000L
        n > 3_000_000_000_000L -> n
        else -> n * 1000L
    }

    return runCatching {
        val dt = Instant.ofEpochMilli(ms)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(dt)
    }.getOrDefault(v)
}

internal fun mgCanonicalImageKey(url: String): String {
    val raw = mgNormalizeUrl(url) ?: ""
    val noThumb = raw.replace(Regex("(?i)/(?:thumbnail\\.|thumb[_\\-.]|small[_\\-.])"), "/")
    val noHash = noThumb.substringBefore("#")
    val noQuery = noHash.substringBefore("?")
    return noQuery.lowercase()
}

internal fun mgExtractFirstDateTimeFromHtml(rawHtml: String?): String? {
    val html = rawHtml.orEmpty()
    if (html.isBlank()) return null

    Regex("(?is)<time[^>]*datetime\\s*=\\s*['\"]([^'\"]+)['\"]")
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { return it }

    Regex("(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}\\s+\\d{1,2}:\\d{2}(?::\\d{2})?)")
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.let { return it }

    Regex("(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})")
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.let { return it }

    Regex("(\\d{4}年\\d{1,2}月\\d{1,2}日(?:\\s*\\d{1,2}:\\d{2})?)")
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.let { return it }

    return null
}

internal fun mgExtractImageUrls(rawHtml: String?): List<String> {
    val html = rawHtml.orEmpty()
    if (html.isBlank()) return emptyList()
    val regex = Regex("(?i)<img[^>]+(?:data-src|data-original|data-url|src)=[\"']([^\"'>\\s]+)[\"']")
    return regex.findAll(html)
        .mapNotNull { m -> mgNormalizeUrl(m.groupValues.getOrNull(1)) }
        .distinctBy { mgCanonicalImageKey(it) }
        .take(3)
        .toList()
}

internal fun mgPickFirstArray(root: com.google.gson.JsonObject): com.google.gson.JsonArray? {
    root.get("list")?.takeIf { it.isJsonArray }?.asJsonArray?.let { return it }
    root.get("posts")?.takeIf { it.isJsonArray }?.asJsonArray?.let { return it }
    root.get("data")?.let { data ->
        if (data.isJsonArray) return data.asJsonArray
        if (data.isJsonObject) {
            val obj = data.asJsonObject
            obj.get("list")?.takeIf { it.isJsonArray }?.asJsonArray?.let { return it }
            obj.get("data")?.takeIf { it.isJsonArray }?.asJsonArray?.let { return it }
        }
    }
    return null
}
