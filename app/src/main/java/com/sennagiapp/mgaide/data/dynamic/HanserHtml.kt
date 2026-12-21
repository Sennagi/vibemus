package com.sennagiapp.mgaide.data.dynamic

/**
 * 憨社（2550505.com）正文 / 楼层 HTML → 纯文本 + 表情映射。
 *
 * 2026-12-15 用户「毛怪俱乐部的帖子你没有做表情适配，MGClub 项目是有素材对接的，你对接一下，
 * 然后有时候会有新的也要能现场直接加载」。
 *
 * 口径**逐条照搬 MG Club `ForumClient`**（那边是同一个后端、已验证可用）：
 *  - 表情就是正文里的一段 `<img class="emoticon-img" data-emotion-name="[笑]" src="...">`；
 *  - 表情名取 `data-emotion-name`（`title` / `alt` 兜底），去掉 `.png` 后缀；
 *  - `src` 可能是 `//cdn…` 或站内相对路径，统一补成绝对 https 地址；
 *  - 其余 `<img>`（正文配图）不当表情，剥掉标签即可。
 *
 * **为什么不做本地表情白名单**：后端会随时上新表情，写死映射表就等于新表情永远显示不出来。
 * 这里把现场 HTML 里的 `src` 直接带出来，UI 按 URL 加载 —— 新表情天然可用。
 *
 * 返回的 [Result.text] 仍是「`[笑]` 原样留在文本里」的纯文本，[Result.emotes] 给出
 * `"[笑]" -> 现场 URL`；UI 层的 `EmoteBodyText` / `CommentContentText` 按 key 切段换图，
 * 与 B 站评论区同一套渲染路径。
 */
internal object HanserHtml {

    private const val BASE = "https://2550505.com"

    private val imgTagRegex = Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE)

    /** 表情名属性：`data-emotion-name` 优先，`title` / `alt` 兜底。 */
    private val emotionAttrRegex =
        Regex("(?:data-emotion-name|title|alt)\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)

    private val srcAttrRegex = Regex("src\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    /** 解析结果：可渲染的纯文本 + 表情映射。 */
    class Result(
        val text: String,
        val emotes: Map<String, String>,
    )

    /**
     * 帖子正文 HTML → 文本 + 表情。
     *
     * 与回复的差别只在非表情 `<img>` 的处理：正文配图由调用方另外从 JSON 的图片字段取，
     * 这里统一剥掉，避免正文里冒出裸 URL。
     */
    fun parseBody(html: String?): Result = parse(html)

    /** 楼层 / 楼中楼回复 HTML → 文本 + 表情。 */
    fun parseReply(html: String?): Result = parse(html)

    private fun parse(html: String?): Result {
        if (html.isNullOrBlank()) return Result("", emptyMap())
        val emotes = LinkedHashMap<String, String>()
        val out = StringBuilder()
        var lastIndex = 0
        for (m in imgTagRegex.findAll(html)) {
            val tag = m.value
            out.append(fragmentToText(html.substring(lastIndex, m.range.first)))
            lastIndex = m.range.last + 1
            if (!isEmoticonTag(tag)) continue
            val src = srcAttrRegex.find(tag)?.groupValues?.get(1)?.trim().orEmpty()
            if (src.isBlank()) continue
            val name = emoticonName(tag)
            // 没有名字就没法在文本里定位占位符，只能丢掉（与 MG Club 同口径）
            if (name.isBlank()) continue
            val key = "[$name]"
            emotes[key] = fixMediaUrl(src)
            out.append(key)
        }
        out.append(fragmentToText(html.substring(lastIndex)))
        return Result(
            text = out.toString().lines().joinToString("\n") { it.trim() }
                .replace(Regex("\n{3,}"), "\n\n")
                .trim(),
            emotes = emotes,
        )
    }

    private fun isEmoticonTag(tag: String): Boolean =
        tag.contains("emoticon-img", ignoreCase = true) ||
            tag.contains("data-emotion-name", ignoreCase = true)

    /** 表情名：去掉 `.png` 后缀、去空白。 */
    private fun emoticonName(tag: String): String =
        emotionAttrRegex.find(tag)?.groupValues?.get(1)
            ?.trim()?.removeSuffix(".png")?.trim().orEmpty()

    /** HTML 片段 → 纯文本：`<br>` / `</p>` 转换行、去标签、解实体。 */
    private fun fragmentToText(fragment: String): String =
        decodeEntities(
            fragment.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("<[^>]+>"), "")
        )

    /** 媒体地址归一：`//x` → `https://x`；绝对地址原样；其余按站内相对路径补全。 */
    private fun fixMediaUrl(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http") -> url
        else -> "$BASE/${url.removePrefix("/")}"
    }

    private fun decodeEntities(text: String): String {
        if (!text.contains('&')) return text
        var out = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&hellip;", "…")
            .replace("&mdash;", "—")
            .replace("&middot;", "·")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
        out = Regex("&#(\\d+);").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
        }
        out = Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
        }
        return out
    }
}
