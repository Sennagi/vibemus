package com.sennagiapp.mgaide.webcard

import com.sennagiapp.mgaide.data.model.WebCardCodeItem
import com.sennagiapp.mgaide.data.model.WebCardManifest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed class WebCardRedeemResult {
    data class Success(val manifest: WebCardManifest, val matched: WebCardCodeItem) : WebCardRedeemResult()
    data class Failure(val reason: String) : WebCardRedeemResult()
}

fun validateRedeemCode(
    manifest: WebCardManifest,
    codeInput: String,
    today: LocalDate = LocalDate.now()
): WebCardRedeemResult {
    val code = codeInput.trim()
    if (code.isBlank()) return WebCardRedeemResult.Failure("请输入兑换码")

    val matchedItems = manifest.codes.orEmpty().filter { it.code?.trim() == code }
    if (matchedItems.isEmpty()) return WebCardRedeemResult.Failure("兑换码无效")

    // Supported single-date formats.
    val formatters = listOf(
        "yyyy.MM.dd",
        "yyyy.MM.d",
        "yyyy.M.dd",
        "yyyy.M.d",
        "yyyy-MM-dd",
        "yyyy-M-d",
        "yyyy/MM/dd",
        "yyyy/M/d",
        "yyyy年MM月dd日",
        "yyyy年M月d日"
    ).map { DateTimeFormatter.ofPattern(it) }

    fun parseDate(raw: String): LocalDate? {
        val t = raw.trim()
        if (t.isBlank()) return null
        for (f in formatters) {
            val d = runCatching { LocalDate.parse(t, f) }.getOrNull()
            if (d != null) return d
        }
        return null
    }

    fun parseRange(raw: String): Pair<LocalDate, LocalDate>? {
        val t = raw.trim()
        if (t.isBlank()) return null

        // Avoid treating "yyyy-MM-dd" as a range.
        // Range separators:
        // - " - " / "~" / "～" / "至"
        // - A single '-' (e.g. "2026.03.05-2036.05.10"). We only accept it when there is exactly one hyphen,
        //   so it won't conflict with a single date like "yyyy-MM-dd" (which has two hyphens).
        val parts: List<String> = when {
            t.contains(" - ") -> t.split(" - ", limit = 2)
            t.contains("~") -> t.split("~", limit = 2)
            t.contains("～") -> t.split("～", limit = 2)
            t.contains("至") -> t.split("至", limit = 2)
            t.count { it == '-' } == 1 -> t.split("-", limit = 2)
            else -> listOf(t)
        }.map { it.trim() }.filter { it.isNotBlank() }

        val start = parseDate(parts.firstOrNull().orEmpty()) ?: return null
        val end = parseDate(parts.getOrNull(1).orEmpty()) ?: start
        return start to end
    }

    var anyDateProvided = false
    var anyRangeParsed = false

    for (matched in matchedItems) {
        val dateRaw = matched.date?.trim().orEmpty()

        // Empty date means "always valid".
        if (dateRaw.isBlank()) {
            return WebCardRedeemResult.Success(manifest = manifest, matched = matched)
        }

        anyDateProvided = true
        val (start, end) = parseRange(dateRaw) ?: continue
        anyRangeParsed = true

        val ok = !today.isBefore(start) && !today.isAfter(end)
        if (ok) return WebCardRedeemResult.Success(manifest = manifest, matched = matched)
    }

    return when {
        anyRangeParsed -> WebCardRedeemResult.Failure("不在可兑换日期内")
        anyDateProvided -> WebCardRedeemResult.Failure("兑换码日期格式不支持")
        else -> WebCardRedeemResult.Failure("兑换码无效")
    }
}
