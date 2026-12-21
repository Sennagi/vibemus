package com.sennagiapp.mgaide.utils

import java.util.regex.Pattern

data class LrcWord(
    val startTime: Long,
    val endTime: Long,
    val text: String
)

data class LrcEntry(
    val time: Long,
    val mainText: String,
    val subText: String? = null,
    val words: List<LrcWord>? = null,
    val subWords: List<LrcWord>? = null
)

object LrcParser {
    private val PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})](.*)")
    private val WORD_TIMESTAMP = Pattern.compile("<(\\d{2}):(\\d{2})\\.(\\d{2,3})>")
    private val WORD_PATTERN = Pattern.compile("<(\\d{2}):(\\d{2})\\.(\\d{2,3})>([^<]*)")

    // 制作信息行判定统一走 LyricMetadata（2026-12-12 用户「歌词块过滤掉作者名、作曲名等
    // 和歌词无关的内容」）：此前这里自带一份 29 词的职位表、只认 `" : "` 与全角 `：`，
    // `编曲：xxx`（半角）、`人声 Vocal Artist：张杰`、`作词 xxx`（无冒号）全漏。
    // 现在全 App 一套口径，播放页 / 预览块 / 下载落盘共用。
    private fun looksLikeMetadataLine(text: String): Boolean =
        LyricMetadata.isMetadataLine(text)

    /**
     * @param context 歌曲身份（歌名 / 歌手名）。过滤「和歌名有关的行」「裸歌手名」必须靠它 ——
     *        纯行内规则认不出 `暖暖的旅途（暖暖生贺同人曲` 与 `Hanser`。
     *        不传则这两条不生效（行为与旧版一致）。
     */
    fun parse(lrcContent: String, context: LyricContext? = null): List<LrcEntry> {
        val rawEntries = ArrayList<Pair<Long, String>>()
        val wordTimestampsMap = mutableMapOf<Long, List<Pair<Long, String>>>()
        // 制作信息块状态：块内续行（`升赫录音棚Soundhub Studio`）没有职位词也没有冒号，
        // 只能靠"上一行是制作信息"识别。这里按行序维护，逐行传给 LyricMetadata。
        var insideMetaBlock = false

        // 2026-12-12 用户「没歌词的你要直接过滤掉」：先把整份文件的正文行统计一遍出现次数。
        // 歌名有时本身就是一句歌词（`戒断 戒断`、`M87 黑洞`、`Fall in love`），
        // 出现 2 次以上说明是**副歌反复**，不能当标题头砍掉；只出现 1 次才是标题头。
        //
        // 计数键用**归一化文本**（去空白 / 全半角括号统一 / 小写），否则
        // `我不管我要过六一` 与 `我不管 我要过六一` 会被当成两句，标题头照样误杀。
        val bodyRepeat: Map<String, Int> = run {
            val counts = HashMap<String, Int>()
            lrcContent.lines().forEach { line ->
                val m = PATTERN.matcher(line)
                while (m.find()) {
                    val t = m.group(4)?.trim().orEmpty()
                    if (t.isNotEmpty()) {
                        val k = LyricMetadata.repeatKey(t)
                        counts[k] = (counts[k] ?: 0) + 1
                    }
                }
            }
            counts
        }

        lrcContent.lines().forEach { line ->
            val matcher = PATTERN.matcher(line)
            while (matcher.find()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0
                val sec = matcher.group(2)?.toLongOrNull() ?: 0
                val msStr = matcher.group(3) ?: "0"
                val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
                val rawText = matcher.group(4)?.trim() ?: ""
                val time = min * 60 * 1000 + sec * 1000 + ms
                if (rawText.isNotBlank()) {
                    // 2026-12-12 用户「音频页的歌词块能不能过滤掉歌词里的一些作者名、作曲名等
                    // 和歌词无关的内容」：解析阶段就丢掉制作信息行 —— 播放页、悬浮歌词、
                    // 车机歌词、音频页预览块全都走 parse()，在这里拦一次就够了。
                    // 以前只在预览块外层过滤，播放页照旧把「作词 : xxx」当歌词滚过去。
                    val lineCtx = context?.copy(
                        repeatCount = bodyRepeat[LyricMetadata.repeatKey(rawText)] ?: 0,
                    )
                    val isMeta = LyricMetadata.isMetadataLine(rawText, insideMetaBlock, lineCtx)
                    insideMetaBlock = isMeta
                    if (isMeta) continue
                    if (WORD_TIMESTAMP.matcher(rawText).find()) {
                        val words = parseWordTimestamps(rawText)
                        if (words.isNotEmpty()) {
                            wordTimestampsMap[time] = words
                        }
                        val cleanText = WORD_TIMESTAMP.matcher(rawText).replaceAll("").trim()
                        rawEntries.add(time to cleanText)
                    } else {
                        rawEntries.add(time to rawText)
                    }
                }
            }
        }

        rawEntries.sortBy { it.first }
        val merged = mergeEntries(rawEntries)

        return merged.mapIndexed { index, entry ->
            val entryEndTime = merged.getOrNull(index + 1)?.time ?: (entry.time + 3000L)
            val words = if (wordTimestampsMap.containsKey(entry.time)) {
                buildLrcWords(
                    alignWordsToLine(wordTimestampsMap[entry.time]!!, entry.mainText),
                    entryEndTime,
                )
            } else {
                generateWordsFromText(entry.mainText, entry.time, entryEndTime)
            }
            val subWords = entry.subText?.let {
                generateWordsFromText(it, entry.time, entryEndTime)
            }
            entry.copy(words = words, subWords = subWords)
        }
    }

    private fun parseWordTimestamps(rawText: String): List<Pair<Long, String>> {
        val result = mutableListOf<Pair<Long, String>>()
        val matcher = WORD_PATTERN.matcher(rawText)
        while (matcher.find()) {
            val min = matcher.group(1)?.toLongOrNull() ?: 0
            val sec = matcher.group(2)?.toLongOrNull() ?: 0
            val msStr = matcher.group(3) ?: "0"
            val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
            val time = min * 60 * 1000 + sec * 1000 + ms
            val text = matcher.group(4)?.trim() ?: ""
            if (text.isNotEmpty()) {
                result.add(time to text)
            }
        }
        return result
    }

    /**
     * 让逐词文本与整行文本严格逐字对应：Karaoke 绘制按字符下标定位，逐词长度之和必须
     * 等于 mainText 长度。带时间戳的词组是逐个 trim 出来的，英文词间空格会丢，拼接后
     * 就短了几个字符 —— 越靠后的词（尤其行尾）越对不上，表现为「行尾的字总是不亮、
     * 跟着下一句才亮」（2026-11-17 用户反馈的英文症状之一）。
     * 这里按顺序在整行里找回每个词，把词间空格归给前一个词；行首/行尾空格丢弃。
     * 任何一个词在整行里找不到（双语合并/清洗过）就原样返回，保持旧行为。
     */
    private fun alignWordsToLine(
        rawWords: List<Pair<Long, String>>,
        line: String,
    ): List<Pair<Long, String>> {
        if (rawWords.isEmpty() || line.isEmpty()) return rawWords
        val tokens = rawWords.map { it.second.trim() }
        if (tokens.any { it.isEmpty() }) return rawWords
        val starts = IntArray(tokens.size)
        var cursor = 0
        for (i in tokens.indices) {
            val found = line.indexOf(tokens[i], cursor)
            if (found < 0) return rawWords
            starts[i] = found
            cursor = found + tokens[i].length
        }
        return rawWords.mapIndexed { i, (time, _) ->
            val begin = if (i == 0) 0 else starts[i]
            val end = if (i == rawWords.lastIndex) line.length else starts[i + 1]
            time to line.substring(begin, end)
        }
    }

    private fun buildLrcWords(rawWords: List<Pair<Long, String>>, lineEndTime: Long): List<LrcWord> {
        val avgDuration = if (rawWords.size > 1) {
            rawWords.zipWithNext { a, b -> (b.first - a.first).coerceAtLeast(100L) }.average().toLong()
        } else {
            1500L
        }
        return rawWords.mapIndexed { index, (startTime, text) ->
            val nextStart = rawWords.getOrNull(index + 1)?.first ?: lineEndTime
            val endTime = if (index == rawWords.lastIndex) {
                minOf(nextStart, startTime + avgDuration.coerceIn(500L, 2000L))
            } else {
                nextStart
            }
            LrcWord(startTime, endTime, text)
        }
    }

    private fun generateWordsFromText(text: String, lineStartTime: Long, lineEndTime: Long): List<LrcWord> {
        val tokens = splitTextIntoWords(text)
        if (tokens.isEmpty()) return emptyList()
        val duration = (lineEndTime - lineStartTime).coerceAtLeast(1L)
        val perToken = duration / tokens.size
        return tokens.mapIndexed { index, token ->
            val start = lineStartTime + perToken * index
            val end = if (index == tokens.lastIndex) {
                minOf(lineEndTime, start + perToken * 3 / 2)
            } else {
                start + perToken
            }
            LrcWord(start, end, token)
        }
    }

    private fun splitTextIntoWords(text: String): List<String> {
        val words = mutableListOf<String>()
        val current = StringBuilder()
        for (ch in text) {
            if (ch.isWhitespace()) {
                if (current.isNotEmpty()) {
                    current.append(ch)
                    words.add(current.toString())
                    current.clear()
                } else if (words.isNotEmpty()) {
                    words[words.lastIndex] = words.last() + ch
                }
            } else if (isCjkChar(ch)) {
                if (current.isNotEmpty()) {
                    words.add(current.toString())
                    current.clear()
                }
                current.append(ch)
                words.add(ch.toString())
                current.clear()
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            words.add(current.toString())
        }
        return words
    }

    private fun isCjkChar(ch: Char): Boolean {
        val block = Character.UnicodeBlock.of(ch.code)
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS
    }

    private fun mergeEntries(raw: List<Pair<Long, String>>): List<LrcEntry> {
        val result = ArrayList<LrcEntry>()
        val grouped = raw.groupBy { it.first } // Group by timestamp

        val times = grouped.keys.sorted()
        val songLanguage = determineSongLanguage(raw.map { it.second })
        val songKind = determineSongKind(raw.map { it.second })
        val songHasJapanese = raw.any { isJaLike(it.second) }
        val songHasLatin = raw.any { scriptStats(it.second).latin > 0 }
        val zhEnNoJapaneseMode = songHasLatin && !songHasJapanese
        val bilingualHint = determineBilingualHint(grouped)
        val effectiveHint = bilingualHint || songLanguage.foreignMode
        
        for (time in times) {
            val lines = grouped[time]?.map { it.second.trim() }?.filter { it.isNotBlank() } ?: continue
            if (lines.isEmpty()) continue
            
            if (lines.size == 1) {
                val text = lines[0]
                val (main, sub) = splitBilingual(
                    text,
                    songLanguage.foreignMode,
                    zhEnNoJapaneseMode
                )
                result.add(LrcEntry(time, main, sub))
            } else {
                // 同一时间轴上整行被一对括号包住的行是注释/勘误（如 "(唱错词儿了，应是 …)"），
                // 属于翻译层：主行取其余行，括号行整体下沉为 sub，而不是并进主歌词
                val parenIndices = lines.indices.filter { isFullyParenthesizedLine(lines[it]) }
                if (parenIndices.size == 1 && lines.size > 1) {
                    val main = lines.filterIndexed { i, _ -> i != parenIndices[0] }.joinToString("\n")
                    if (main.isNotBlank()) {
                        result.add(LrcEntry(time, main, lines[parenIndices[0]]))
                        continue
                    }
                }

                val hasChinese = lines.any { isZhDominant(it) }
                val hasForeign = lines.any { isJaLike(it) || isEnglishLike(it) }
                val forceSplit = songKind == SongKind.JapaneseLike || songKind == SongKind.MixedCjk
                val timestampHasLatin = lines.any { scriptStats(it).latin > 0 }

                if (!zhEnNoJapaneseMode && songLanguage.foreignMode && lines.size >= 2 && lines.all { isZhLike(it) }) {
                    val main = lines.first()
                    val sub = lines.drop(1).joinToString("\n").ifBlank { null }
                    result.add(LrcEntry(time, main, sub))
                    continue
                }

                if (lines.size == 2 && allZhLike(lines[0], lines[1]) && isCjkVariantPair(lines[0], lines[1])) {
                    val (main, sub) = determineVariantMainSub(lines[0], lines[1])
                    result.add(LrcEntry(time, main, sub))
                    continue
                }

                if (zhEnNoJapaneseMode && !timestampHasLatin && lines.all { isZhLike(it) }) {
                    result.add(LrcEntry(time, lines.joinToString("\n"), null))
                    continue
                }

                if (lines.size == 2 && (forceSplit || effectiveHint)) {
                    val (main, sub) = determineMainSubForSong(lines[0], lines[1], songKind)
                    result.add(LrcEntry(time, main, sub))
                    continue
                }

                if (hasChinese && !hasForeign && !forceSplit && !effectiveHint) {
                    result.add(LrcEntry(time, lines.joinToString("\n"), null))
                    continue
                }

                val originals = lines.filter { isLikelyOriginal(it) }
                val translations = lines.filter { looksLikeTranslation(it) && (!zhEnNoJapaneseMode || timestampHasLatin) }

                if (originals.isEmpty() || translations.isEmpty()) {
                    if (forceSplit) {
                        val main = lines.first()
                        val sub = lines.drop(1).joinToString("\n").ifBlank { null }
                        result.add(LrcEntry(time, main, sub))
                    } else {
                        result.add(LrcEntry(time, lines.joinToString("\n"), null))
                    }
                    continue
                }

                val main = originals.maxWithOrNull(
                    compareBy<String>(
                        { originalPriority(it) },
                        { it.length }
                    )
                ) ?: lines[0]

                val remaining = lines.filter { it != main }
                val subLines = remaining.filter { looksLikeTranslation(it) }
                val mainExtraLines = remaining.filterNot { looksLikeTranslation(it) }

                val mergedMain = (listOf(main) + mainExtraLines).joinToString("\n")
                val mergedSub = subLines.joinToString("\n").ifBlank { null }

                result.add(LrcEntry(time, mergedMain, mergedSub))
            }
        }
        return result
    }

    private fun originalPriority(s: String): Int {
        val st = scriptStats(s)
        return when {
            st.kana > 0 -> 3
            st.latin > 0 -> 2
            st.digit > 0 && st.han == 0 -> 1
            else -> 0
        }
    }

    private fun determineMainSub(s1: String, s2: String): Pair<String, String> {
        val aTrans = looksLikeTranslation(s1)
        val bTrans = looksLikeTranslation(s2)
        val aOrig = isLikelyOriginal(s1)
        val bOrig = isLikelyOriginal(s2)

        if (aOrig && bTrans && !aTrans) return s1 to s2
        if (bOrig && aTrans && !bTrans) return s2 to s1

        if (bTrans && !aTrans) return s1 to s2
        if (aTrans && !bTrans) return s2 to s1

        if (isLikelyOriginal(s1) && !isLikelyOriginal(s2)) return s1 to s2
        if (!isLikelyOriginal(s1) && isLikelyOriginal(s2)) return s2 to s1

        return s1 to s2
    }

    private fun splitBilingual(
        text: String,
        foreignMode: Boolean,
        zhEnNoJapaneseMode: Boolean
    ): Pair<String, String?> {
        // 元数据行（职位 : 人名）不进行翻译分离
        if (looksLikeMetadataLine(text)) {
            return text to null
        }

        // 1. 优先检测 thin space (\u2009) —— 最常见且最可靠的歌词翻译分隔符
        val thinSpaceSplit = splitByThinSpace(text)
        if (thinSpaceSplit != null) {
            val (main, sub) = thinSpaceSplit
            if (zhEnNoJapaneseMode && isZhLike(main) && isZhLike(sub)) {
                return text to null
            }
            return main to sub
        }

        if (foreignMode) {
            val newlineSplit = splitOnNewlineMarker(text)
            if (newlineSplit != null) {
                val main = newlineSplit.first.trim()
                val sub = newlineSplit.second.trim()
                if (main.isNotEmpty() && sub.isNotEmpty()) {
                    if (zhEnNoJapaneseMode && isZhLike(main) && isZhLike(sub)) {
                        return (main + "\n" + sub) to null
                    }
                    return main to sub
                }
            }
        }

        // 2. Brackets: Text [Translation]
        // Note: parentheses "()" and "（）" are often part of lyric itself, do not treat as translation.
        val bracketMatch = Regex("^(.*)\\s*[\\[【](.*)[\\]】]\\s*$").find(text)
        if (bracketMatch != null) {
            val main = bracketMatch.groupValues[1].trim()
            val sub = bracketMatch.groupValues[2].trim()
            if (main.isNotEmpty() && sub.isNotEmpty()) {
                // 与显式分隔符一致：两侧必须跨语言，且纯汉字 | 纯汉字不算翻译
                if (!isCrossScriptPair(main, sub)) return text to null
                val ordered = determineMainSub(main, sub)
                return ordered.first to ordered.second
            }
        }

        // 3. Other explicit separators
        // 显式分隔符：作者有意写下的符号，出现即视为原文/翻译分界。
        // - | ｜ / ／："原文|翻译" 这类写法（BesLyric 等编辑器支持）
        // - //：BesLyric 社区约定，翻译写在 // 之后
        // 刻意不收录 U+3000 全角空格 / U+00A0 NBSP 等空白字符——实测它们在真实歌词里
        // 是行内停顿（如「在深夜中呜响的　声音的警告」），而不是翻译分隔符。
        val hardSeps = listOf(
            " / ",
            " | ",
            "｜",
            " — ",
            "／",
            "|",
            "//"
        )
        for (sep in hardSeps) {
            val p = text.indexOf(sep)
            if (p >= 0) {
                // "//" 可能来自 http:// 之类的 URL，前一字符是冒号时跳过
                if (sep == "//" && p > 0 && text[p - 1] == ':') continue
                val left = text.substring(0, p).trim()
                val right = text.substring(p + sep.length).trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    // 显式分隔符同样要求两侧跨语言才算原文/翻译：
                    // 语料中命中的 3 处全是 Mixed/Mixed（并列项），例如
                    //   "录音棚 Recording Studio：九紫天诚录音棚 / 升赫录音棚 Soundhub Studio"
                    //   "旋转吧! 雪月花 (Live|Remix) - 椒盐菠萝"
                    // 分开的是并列内容，不是原文与翻译。
                    if (!isCrossScriptPair(left, right)) continue
                    val ordered = determineMainSub(left, right)
                    return ordered.first to ordered.second
                }
            }
        }

        // 4. 空格（含破折号）不再作为翻译分隔符
        //
        // 实测本项目 308 份真实歌词（17072 个时间戳）后的结论：
        //   · 带翻译的行 100% 由"重复时间轴"表达（同一时间戳两行：原文在上、翻译在下），
        //     共 5813 组配对；这才是本项目歌词源的双语标准。
        //   · 单行歌词内部出现 2+ 连续半角空格的有 84 处，全部是行内停顿：
        //       英文  "Yeah  this world can get so lonely"
        //       中文  "我爱你  直到永远"
        //       元数据 "作曲   Yunomi"
        //     没有一处是原文/翻译分界。
        //   · 除 U+2009 窄间隔外，其他特殊空白（U+00A0/U+2002/U+2003/U+3000）在单行歌词中
        //     出现 0 次，只在配对行内部当停顿用。
        //
        // 因此：半角空格、双空格、全角空格一律原样保留，
        // 只在 U+2009 窄间隔、括号、| 等显式分隔符上拆分。
        // （此前这里还有一条"按空格切 token"的日语歌分支和一条"单个空格兜底"分支，
        //   它们正是把 "我爱你 直到永远" 之类的一句话误判成「原文 + 翻译」的原因，已移除。）
        return text to null
    }

    private fun splitByThinSpace(text: String): Pair<String, String>? {
        val thinSpace = "\u2009"
        val index = text.indexOf(thinSpace)
        if (index > 0 && index < text.length - 1) {
            val original = text.substring(0, index).trimEnd()
            val translation = text.substring(index + 1).trimStart()
            if (original.isNotBlank() && translation.isNotBlank()) {
                return original to translation
            }
        }
        return null
    }

    /**
     * 整首歌词是否自带双语证据。
     *
     * 唯一可靠的证据是"重复时间轴"：同一时间戳出现两行（原文 + 翻译）。
     * 行内空格不再参与判断 —— 实测它在本项目歌词源里 100% 是行内停顿。
     */
    private fun determineBilingualHint(
        grouped: Map<Long, List<Pair<Long, String>>>
    ): Boolean {
        if (grouped.isEmpty()) return false
        val totalTimestamps = grouped.size.coerceAtLeast(1)
        val multiLineTimestamps = grouped.values.count { it.size >= 2 }
        val twoLineTimestamps = grouped.values.count { it.size == 2 }

        val ratio = multiLineTimestamps.toDouble() / totalTimestamps.toDouble()
        val mostlyPairs = multiLineTimestamps > 0 &&
            (twoLineTimestamps.toDouble() / multiLineTimestamps.toDouble()) >= 0.8

        return ratio >= 0.12 && mostlyPairs && multiLineTimestamps >= 3
    }

    // --- Language Detection Utils ---

    private enum class SongKind {
        ChineseDominant,
        JapaneseLike,
        MixedCjk,
        Other,
        Unknown
    }

    private data class ScriptStats(
        val han: Int,
        val kana: Int,
        val latin: Int,
        val digit: Int
    )

    private fun plus(a: ScriptStats, b: ScriptStats): ScriptStats {
        return ScriptStats(
            han = a.han + b.han,
            kana = a.kana + b.kana,
            latin = a.latin + b.latin,
            digit = a.digit + b.digit
        )
    }

    private fun determineSongKind(lines: List<String>): SongKind {
        val total = lines.fold(ScriptStats(0, 0, 0, 0)) { acc, s -> plus(acc, scriptStats(s)) }
        val letters = total.han + total.kana + total.latin
        if (letters <= 0) return SongKind.Unknown

        val hanRatio = total.han.toDouble() / letters.toDouble()
        val foreignRatio = (total.kana + total.latin).toDouble() / letters.toDouble()
        val kanaRatio = total.kana.toDouble() / letters.toDouble()
        val hasJapaneseMarks = lines.any { it.indexOf('々') >= 0 || it.indexOf('〆') >= 0 }

        if (hasJapaneseMarks || total.kana >= 8 || kanaRatio >= 0.015) return SongKind.JapaneseLike
        if (foreignRatio >= 0.45 && hanRatio >= 0.20) return SongKind.MixedCjk
        if (hanRatio >= 0.70 && foreignRatio <= 0.30) return SongKind.ChineseDominant
        return SongKind.Other
    }

    private data class SongLanguage(
        val chineseRatio: Double,
        val foreignMode: Boolean
    )

    private fun determineSongLanguage(lines: List<String>): SongLanguage {
        val total = lines.fold(ScriptStats(0, 0, 0, 0)) { acc, s -> plus(acc, scriptStats(s)) }
        val letters = total.han + total.kana + total.latin
        if (letters <= 0) return SongLanguage(chineseRatio = 1.0, foreignMode = false)

        val chineseRatio = total.han.toDouble() / letters.toDouble()
        val allChinese = total.han > 0 && total.kana == 0 && total.latin == 0
        val foreignMode = !allChinese && chineseRatio < 0.70
        return SongLanguage(chineseRatio = chineseRatio, foreignMode = foreignMode)
    }

    private fun splitOnNewlineMarker(text: String): Pair<String, String>? {
        if (text.indexOf('\n') < 0 &&
            text.indexOf('\r') < 0 &&
            text.indexOf("\\n") < 0 &&
            text.indexOf("\\r\\n") < 0
        ) {
            return null
        }

        val parts = text.split(Regex("\\r?\\n|\\\\r\\\\n|\\\\n"), limit = 2)
        if (parts.size < 2) return null
        return parts[0] to parts[1]
    }

    private fun allZhLike(a: String, b: String): Boolean = isZhLike(a) && isZhLike(b)

    private fun normalizedCjk(s: String): String {
        val builder = StringBuilder()
        var i = 0
        while (i < s.length) {
            val codePoint = Character.codePointAt(s, i)
            if (isCjkIdeographCodePoint(codePoint)) {
                builder.appendCodePoint(codePoint)
            }
            i += Character.charCount(codePoint)
        }
        return builder.toString()
    }

    private fun isCjkIdeographCodePoint(codePoint: Int): Boolean {
        val block = Character.UnicodeBlock.of(codePoint)
        if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS
        ) {
            return true
        }

        if (codePoint in 0x2B820..0x2CEAF) return true
        if (codePoint in 0x2CEB0..0x2EBEF) return true

        return false
    }

    private fun cjkLcsRatio(a: String, b: String): Double {
        val s1 = normalizedCjk(a)
        val s2 = normalizedCjk(b)
        if (s1.isEmpty() || s2.isEmpty()) return 0.0
        val m = s1.length
        val n = s2.length
        if (m == 0 || n == 0) return 0.0
        val dp = IntArray(n + 1)
        for (i in 1..m) {
            var prev = 0
            for (j in 1..n) {
                val temp = dp[j]
                dp[j] = if (s1[i - 1] == s2[j - 1]) prev + 1 else maxOf(dp[j], dp[j - 1])
                prev = temp
            }
        }
        val lcs = dp[n]
        val maxLen = maxOf(m, n)
        return if (maxLen == 0) 0.0 else lcs.toDouble() / maxLen.toDouble()
    }

    private fun isCjkVariantPair(a: String, b: String): Boolean {
        if (a == b) return true
        val ratio = cjkLcsRatio(a, b)
        return ratio >= 0.75
    }

    private fun determineVariantMainSub(a: String, b: String): Pair<String, String?> {
        if (a == b) return a to null
        if (normalizedCjk(a) == normalizedCjk(b)) return a to null
        val ordered = determineMainSub(a, b)
        return ordered.first to ordered.second
    }

    private fun determineMainSubForSong(a: String, b: String, songKind: SongKind): Pair<String, String?> {
        if (a == b) return a to null
        if (songKind == SongKind.JapaneseLike || songKind == SongKind.MixedCjk) {
            val aZh = isZhLike(a)
            val bZh = isZhLike(b)
            if (!aZh && bZh) return a to b
            if (aZh && !bZh) return b to a

            val ordered = determineMainSub(a, b)
            return ordered.first to ordered.second
        }

        val ordered = determineMainSub(a, b)
        return ordered.first to ordered.second
    }

    private fun scriptStats(s: String): ScriptStats {
        var han = 0
        var kana = 0
        var latin = 0
        var digit = 0

        var i = 0
        while (i < s.length) {
            val codePoint = Character.codePointAt(s, i)
            if (Character.isDigit(codePoint)) {
                digit++
                i += Character.charCount(codePoint)
                continue
            }

            val block = Character.UnicodeBlock.of(codePoint)
            when (block) {
                Character.UnicodeBlock.HIRAGANA,
                Character.UnicodeBlock.KATAKANA,
                Character.UnicodeBlock.KATAKANA_PHONETIC_EXTENSIONS -> kana++

                Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.LATIN_1_SUPPLEMENT,
                Character.UnicodeBlock.LATIN_EXTENDED_A,
                Character.UnicodeBlock.LATIN_EXTENDED_B,
                Character.UnicodeBlock.LATIN_EXTENDED_ADDITIONAL -> {
                    if (Character.isLetter(codePoint)) latin++
                }

                Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS -> {
                    val code = codePoint
                    if (code in 0xFF66..0xFF9D) kana++
                    else if (Character.isLetter(codePoint)) latin++
                }
            }

            if (isCjkIdeographCodePoint(codePoint)) {
                han++
            }

            i += Character.charCount(codePoint)
        }

        return ScriptStats(han = han, kana = kana, latin = latin, digit = digit)
    }

    /** 整行被一对括号包住（半角或全角）——同一时间轴上的这种行是注释/勘误，归翻译层 */
    private fun isFullyParenthesizedLine(s: String): Boolean {
        val t = s.trim()
        if (t.length < 2) return false
        return (t.startsWith("(") && t.endsWith(")")) ||
            (t.startsWith("（") && t.endsWith("）"))
    }

    private fun looksLikeTranslation(s: String): Boolean {
        val trimmed = s.trim()
        if (trimmed.length >= 2) {
            if ((trimmed.startsWith("(") && trimmed.endsWith(")")) ||
                (trimmed.startsWith("（") && trimmed.endsWith("）"))
            ) {
                return false
            }
        }
        val st = scriptStats(s)
        if (st.han <= 0) return false
        if (st.kana > 0) return false
        if (st.latin > 0) return false
        return st.han >= st.digit
    }

    private fun isLikelyOriginal(s: String): Boolean {
        val st = scriptStats(s)
        if (st.kana > 0) return true
        if (st.latin > 0) return true
        if (st.digit > 0 && st.han == 0) return true
        if (st.digit > 0 && st.latin > 0) return true
        if (st.digit > 0 && st.kana > 0) return true
        return false
    }

    // --- 翻译判定：脚本类别 ---

    /** 文本的脚本类别，用于回答"这半句和那半句是不是同一种语言"。 */
    private enum class ScriptClass { Han, Kana, Latin, Mixed, Other }

    private fun scriptClassOf(s: String): ScriptClass {
        val st = scriptStats(s)
        val kinds = (if (st.han > 0) 1 else 0) +
            (if (st.kana > 0) 1 else 0) +
            (if (st.latin > 0) 1 else 0)
        return when {
            kinds >= 2 -> ScriptClass.Mixed
            st.kana > 0 -> ScriptClass.Kana
            st.han > 0 -> ScriptClass.Han
            st.latin > 0 -> ScriptClass.Latin
            else -> ScriptClass.Other
        }
    }

    /**
     * (原文, 翻译) 的必要条件：两侧脚本类别不同。
     *
     * 带翻译的歌词里原文与译文必然是不同的语言（假名/汉字、拉丁/汉字…），
     * 因此同脚本的切分都不是翻译：
     *   - "我爱你 | 直到永远"            → Han | Han，只是并列
     *   - "Live|Remix"                   → Mixed | Mixed，只是标签
     *   - "九紫天诚录音棚 / 升赫录音棚"   → Mixed | Mixed，只是并列项
     */
    private fun isCrossScriptPair(main: String, sub: String): Boolean {
        val a = scriptClassOf(main)
        val b = scriptClassOf(sub)
        if (a == ScriptClass.Other || b == ScriptClass.Other) return false
        if (a == ScriptClass.Han && b == ScriptClass.Han) return false
        return a != b
    }

    private fun isJaLike(s: String): Boolean {
        val st = scriptStats(s)
        return st.kana > 0 || s.indexOf('々') >= 0 || s.indexOf('〆') >= 0
    }

    private fun isZhLike(s: String): Boolean {
        val st = scriptStats(s)
        return st.han > 0 && st.kana == 0 && st.latin == 0
    }

    private fun isZhDominant(s: String): Boolean {
        val st = scriptStats(s)
        if (st.han <= 0) return false
        if (st.kana > 0) return false

        val letters = st.han + st.kana + st.latin
        if (letters <= 0) return false

        val ratio = st.han.toDouble() / letters.toDouble()
        return ratio >= 0.6
    }

    private fun isEnglishLike(s: String): Boolean {
        val st = scriptStats(s)
        return st.latin > 0 && st.han == 0 && st.kana == 0
    }
}
