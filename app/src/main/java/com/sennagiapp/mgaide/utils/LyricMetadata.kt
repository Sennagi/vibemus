package com.sennagiapp.mgaide.utils

/**
 * 歌词「制作信息行」判定 —— 全 App 唯一口径。
 *
 * 2026-12-12 用户「音频页的歌词块能不能过滤掉歌词里的一些作者名、作曲名等和歌词无关的内容。
 * 下载页里现在正在源源不断下载云端的歌词，你看看能不能过一遍寻找规律进行精准编写过滤规则」。
 *
 * 此前有两套各自为政的实现，口径不一致、都在漏：
 *  - [LrcParser.looksLikeMetadataLine]：只认 `" : "` 与全角 `：` 两种分隔，且职位表只有 29 个词，
 *    `编曲：xxx`（半角冒号）、`人声 Vocal Artist：张杰`、`作词 卦者那啥子靈風`（无冒号）全漏；
 *  - [com.sennagiapp.mgaide.ui.home.isLyricMetadataLine]：只在预览块用，播放页不用。
 * 现在统一到本文件，播放页 / 预览块 / 下载落盘三处共用。
 *
 * ── 从 24 份真实云端歌词（1247 行）里归纳出的规律 ──
 *
 * 制作信息行只有三种形态：
 *  ① **行首「职位 + 分隔符 + 值」**，分隔符可能是全角 `：`、半角 `:`、或纯空格（`作词 卦者那啥子靈風`）。
 *     职位段可能是中英混排（`人声 Vocal Artist`、`小号/富鲁格号 Trumpet/Flugelhorn`）。
 *  ② **整句被括号包住**（`（Take me away）`、`【海伊】`）—— 和声/合唱标注与间奏哼唱。
 *  ③ **行首/行尾破折号**（`- xxx`、`xxx -`）。
 *
 * 关键约束是**不能误杀歌词**。所以：
 *  - 只看行首，冒号出现在句中一律不判（`他说：别走`、`神乐：有人在吗？` 都保留）；
 *  - 职位段命中要求整段短（≤48 字符）且能切成职位词，避免 `Guitar 响起来的时候` 这种
 *    以乐器名开头的**歌词**被误判 —— 那种行冒号在句中、或职位段带长句，两道都过不了；
 *  - 纯英文行只有「全是职位词」才判（`The drum beat goes on` 里 drum 是职位词但 beat/goes 不是）。
 */
/**
 * 歌曲身份上下文 —— 判定「和歌名 / 歌手名有关」的行必须有它。
 *
 * 2026-12-12 用户「歌词制作信息过滤你没做好……像这种和歌名有关的，以及和歌手名有关的
 * （但是没括号和冒号）你没能过滤掉」，附图两类漏网：
 *   · `暖暖的旅途（暖暖生贺同人曲` —— 歌名 + 一个**没闭合**的括号注释；
 *   · `Hanser` —— 整行就是歌手名，既没冒号也没括号，纯规则根本认不出。
 * 这两类只能靠「这首歌叫什么、谁唱的」来判断，所以把上下文一并传进来。
 *
 * 没有上下文时（如 LrcParser 内部判「要不要做翻译分离」）传 null，行为与旧版一致。
 */
data class LyricContext(
    val title: String? = null,
    val artist: String? = null,
    /**
     * 同一句歌词在整份文件里出现了几次（去掉时间戳后的正文比较，见 [LyricMetadata.parse]）。
     *
     * 只用于「歌名 == 歌词句」这种歧义：`戒断 戒断` 既是歌名也是副歌反复的那一句，
     * 出现 2 次以上说明它是**正文**，不能当标题头砍掉；只出现 1 次才按标题头处理。
     * 传 null 表示不做这项区分（按标题头处理）。
     */
    val repeatCount: Int? = null,
)

object LyricMetadata {

    /**
     * 中文职位词。覆盖云端歌词实际出现的全部变体 + 常见扩展（乐器、后期、视觉）。
     */
    private val ZhRoles: Set<String> = setOf(
        // 词曲
        "词", "曲", "词曲", "作词", "作曲", "编曲", "填词", "谱曲", "改编",
        // 人声
        "演唱", "歌手", "人声", "原唱", "翻唱", "配唱", "配唱制作人", "声乐",
        // 后期
        "混音", "混音师", "音编", "母带", "母带制作", "后期", "缩混",
        "录音", "录音棚", "录音师", "录音室", "棚",
        // 制作
        "制作", "制作人", "监制", "出品", "出品人", "发行", "音乐发行",
        "统筹", "策划", "企划", "宣发", "版权", "厂牌", "经纪", "经纪人",
        // 器乐
        "吉他", "钢琴", "键盘", "鼓", "贝斯", "弦乐", "管弦乐编写",
        "笛子", "琵琶", "大提琴", "小提琴", "中提琴", "小号", "长号", "圆号",
        "萨克斯", "二胡", "古筝", "箫", "笙", "唢呐", "手风琴",
        "富鲁格号", "打击乐", "和声", "和声编写", "合唱", "伴唱",
        // 视觉 / 其它
        "封面", "视频", "曲绘", "调教", "音效", "图", "PV", "文案", "设计",
        "美术", "插画", "摄影", "动画", "特效", "字幕",
        // 伴奏
        "伴奏", "伴奏混音", "纯音乐",
    )

    /** 英文职位词（小写比较）。 */
    private val EnRoles: Set<String> = setOf(
        "vocal", "vocals", "artist", "singer", "voice",
        "composer", "compose", "composed", "lyricist", "lyrics", "lyric", "words",
        "arrangement", "arranger", "arranged", "arrange",
        "producer", "produced", "produce", "production",
        "mixing", "mix", "mixer", "mastering", "master", "mastered",
        "recording", "recorded", "engineer", "studio", "studios",
        "guitar", "piano", "keyboard", "keyboards", "drum", "drums",
        "bass", "strings", "violin", "cello", "viola", "trumpet", "trombone",
        "flugelhorn", "saxophone", "sax", "harmony", "chorus", "backing",
        "art", "artwork", "design", "designer", "video", "pv", "director",
        "supervisor", "executive", "label", "publishing", "op", "sp", "a&r",
        "illustration", "illustrator", "animation", "photo", "photography",
        "recording", "engineered", "mixed", "arranged",
    )

    /** 段落标记（`Hook：` / `Verse2:`），也是非歌词行。 */
    private val SectionMarks: Set<String> = setOf(
        "hook", "verse", "chorus", "bridge", "intro", "outro",
        "pre-chorus", "prechorus", "refrain", "interlude", "rap",
        "drop", "solo", "instrumental", "break", "coda", "tag",
    )

    private val EnToken = Regex("[A-Za-z][A-Za-z&'.\\-]*")

    /** 制作信息块里的**续行**特征：机构名 / 带 @ / 以斜杠结尾（跨行拆开的长名单）。 */
    private val InstitutionHint = Regex(
        "(@|studio|studios|records?|music|entertainment|media|label|productions?)",
        RegexOption.IGNORE_CASE,
    )

    /**
     * 单行判定。
     *
     * @param raw 已去掉时间戳的歌词原文。
     * @param insideMetaBlock 上一行是否已被判为制作信息 —— 制作信息常被拆成多行
     *        （`录音棚 ...：xxx/` 换行 `升赫录音棚Soundhub Studio`），续行没有冒号也没有
     *        职位词，只能靠上下文识别。调用方按行序维护这个状态。
     * @param context 歌曲身份（歌名 / 歌手名）。用来兜住两类纯规则认不出的行：
     *        与歌名相关的行（`暖暖的旅途（暖暖生贺同人曲`）、裸歌手名（`Hanser`）。
     *        传 null 时这两条不生效。
     */
    fun isMetadataLine(
        raw: String,
        insideMetaBlock: Boolean = false,
        context: LyricContext? = null,
    ): Boolean {
        val text = raw.trim()
        if (text.isEmpty()) return false

        // ── ⓪ 与歌名 / 歌手名相关的行（必须有歌曲上下文） ──
        if (context != null && matchesSongIdentity(text, context)) return true

        // ── ② 整句被括号包住 ──
        if (text.length > 2) {
            val first = text.first()
            val last = text.last()
            val wrapped = (first == '(' && last == ')') ||
                (first == '（' && last == '）') ||
                (first == '[' && last == ']') ||
                (first == '【' && last == '】')
            if (wrapped) return true
        }

        // ── ① 行首「职位 + 分隔符 + 值」 ──
        val colonIndex = text.indexOfFirst { it == '：' || it == ':' }
        if (colonIndex >= 1) {
            val head = text.substring(0, colonIndex).trim()
            if (head.length <= MaxHeadLength && headIsRole(head)) return true
        } else {
            // 无冒号形态：`作词 卦者那啥子靈風`、`编曲 DBRT`。
            // 只认「职位词 + 空格 + 值」，且职位段本身必须整体命中（不能是长句开头）。
            val spaceIndex = text.indexOfFirst { it == ' ' || it == '\u3000' }
            if (spaceIndex in 1..12) {
                val head = text.substring(0, spaceIndex).trim()
                if (head in ZhRoles) return true
            }
        }

        // ── ③ 行首 / 行尾破折号 ──
        if (text.startsWith("-") || text.startsWith("—")) return true
        if (text.endsWith(" -") || text.endsWith("—")) return true

        // ── 续行：只在制作信息块内部才判 ──
        if (insideMetaBlock) {
            if (text.endsWith("/")) return true
            if (InstitutionHint.containsMatchIn(text) && text.length <= MaxHeadLength) return true
        }

        return false
    }

    /** 职位段最长多少字符还可能是职位（超过就不是职位，是句子）。 */
    private const val MaxHeadLength = 48

    /**
     * 「这行是不是在说这首歌自己」。
     *
     * 三类命中，都要求**整行基本只由歌名/歌手名构成**，不做包含式宽匹配 ——
     * `暖暖的旅途` 是一首歌，但正文里出现「旅途」两个字的行必须留着：
     *  · ① 整行 == 歌手名（`Hanser`）—— 裸歌手名，最常见的漏网形态；
     *  · ② 整行以歌手名开头、后面只跟括号/分隔符（`Hanser（翻唱）`）；
     *  · ③ 整行以歌名开头、后面只跟一个**没闭合**的括号注释（`暖暖的旅途（暖暖生贺同人曲`）
     *     —— 云端歌词里这种断括号极常见，闭括号那种已被「② 整句被括号包住」之外的情况覆盖。
     *
     * 另外「多位歌手用 / 、 & , 分隔」的整行名单（`Hanser/洛天依`）也算。
     */
    private fun matchesSongIdentity(text: String, context: LyricContext): Boolean {
        val title = context.title?.trim().orEmpty()
        val artist = context.artist?.trim().orEmpty()
        if (title.isEmpty() && artist.isEmpty()) return false
        if (text.length > MaxHeadLength * 3) return false

        // ── 「歌名 - 歌手」标题头 ──
        //
        // 2026-12-12 用户「有些歌没歌词你直接把歌名和作者名写在歌词块了。没歌词的你要直接过滤掉」：
        // 云端 lrc 极常见把 `歌名 - 歌手` 当第一行（377 份真实歌词里 130 份有），
        // 例如 `不眠之夜 - hanser`、`小家伙 - hanser/HOYO-MiX`、`感谢陪伴 - 海阔/卢喃`。
        // 这一行没有任何时间信息价值，播放时会被当歌词滚过去，必须剔掉。
        //
        // 判据：两半分别对上「歌名」与「歌手名」（任意顺序，允许前缀/包含与括号注释差异）。
        // 对不上就一律不判 —— 正文里 `A - B` 形态的歌词很多，不能宽杀。
        if (matchesTitleArtistHead(text, title, artist)) return true

        // 归一：去掉空白、统一全半角括号，便于比较
        val norm = normalizeForCompare(text)
        if (norm.isEmpty()) return false

        // 正文里重复出现的句子不是标题头（`戒断 戒断` 既是歌名也是副歌）。
        // repeatCount 由 LrcParser 统计后传进来；null 表示不做这项区分。
        val repeatedInBody = (context.repeatCount ?: 0) >= 2

        // ① / ② 歌手名（先比整串，再逐位比 —— `Hanser / 洛天依` 这种整行名单要能整体命中）
        if (artist.isNotEmpty()) {
            val wholeArtist = normalizeForCompare(artist)
            if (wholeArtist.length >= 2 && norm.startsWith(wholeArtist)) {
                val tail = norm.substring(wholeArtist.length)
                if (tail.isEmpty()) {
                    // 整行就是歌手名：正文里重复出现（比如歌词就是念歌手名）就不砍
                    if (!repeatedInBody) return true
                } else if (isOnlyAnnotationTail(tail)) {
                    return true
                }
            }
            for (one in splitArtists(artist)) {
                val a = normalizeForCompare(one)
                if (a.isEmpty() || a.length < 2 || !norm.startsWith(a)) continue
                val tail = norm.substring(a.length)
                if (tail.isEmpty()) {
                    if (!repeatedInBody) return true
                } else if (isOnlyAnnotationTail(tail)) {
                    return true
                }
            }
        }

        // ③ 歌名 + 未闭合括号注释 / 整行 == 歌名
        if (title.isNotEmpty()) {
            val t = normalizeForCompare(title)
            if (t.length >= 2 && norm.startsWith(t)) {
                val tail = norm.substring(t.length)
                // `M87 黑洞` / `Fall in love` / `Do you wanna build a snowman` 这类
                // 「歌名本身就是一个完整短句」的情况：正文里会反复出现，不能当标题头砍。
                // 所以「整行就是歌名」（tail 为空）要求只出现一次；带了括号注释尾巴的才无条件砍。
                if (tail.isEmpty()) {
                    if (!repeatedInBody) return true
                } else if (isOnlyAnnotationTail(tail)) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * 「歌名 - 歌手」标题头判定。
     *
     * 兼容的真实形态（都来自 377 份云端歌词）：
     *  · `不眠之夜 - hanser`（歌名在前）
     *  · `hanser - 不乱不破`（歌手在前）
     *  · `Cherry Pop - hanser 词：DECO*27`（尾部混进制作信息，thin space 分隔）
     *  · `Taste of home (崩坏3《女武神的餐桌》动画片头曲) - 陶典/hanser/花玲/多多poi`
     *  · `梦色轨迹 (TV size) - 永夜蛰居`（歌名带空格/全半角差异）
     *
     * 对不上一律不判：`A - B` 在正文里太常见，宁可漏也不能宽杀。
     */
    private fun matchesTitleArtistHead(text: String, title: String, artist: String): Boolean {
        if (title.isEmpty() || artist.isEmpty()) return false

        // 先按 thin space（\u2009）切掉尾部混进来的制作信息
        val head = text.split('\u2009', '\u3000').firstOrNull()?.trim().orEmpty()
        if (head.isEmpty()) return false

        // 找分隔符：优先「空格 + 破折号 + 空格」，退而求其次「破折号」
        val sep = Regex("\\s+[-－—–]\\s+|[-－—–]").find(head) ?: return false
        val left = head.substring(0, sep.range.first).trim()
        val right = head.substring(sep.range.last + 1).trim()
        if (left.isEmpty() || right.isEmpty()) return false

        val nt = normalizeForCompare(title)
        val na = normalizeForCompare(artist)
        if (nt.isEmpty() || na.isEmpty()) return false

        fun near(part: String, target: String): Boolean {
            val p = normalizeForCompare(part)
            if (p.isEmpty()) return false
            if (p == target) return true
            // 括号注释差异（翻唱版 / 国语 / TV size …）：去掉括号内容后再比
            val pBare = normalizeForCompare(stripBrackets(part))
            val tBare = normalizeForCompare(stripBrackets(target))
            if (pBare.isNotEmpty() && tBare.isNotEmpty()) {
                if (pBare == tBare) return true
                // 前缀互相包含（`梦色轨迹` vs `梦色轨迹tvsize`）
                if (pBare.length >= 3 && tBare.length >= 3 &&
                    (tBare.startsWith(pBare) || pBare.startsWith(tBare))
                ) return true
            }
            if (p.length >= 3 && target.length >= 3 && (target.startsWith(p) || p.startsWith(target))) return true
            return false
        }

        // 歌手侧可能是 `A/B/C` 名单：任一段命中即可
        fun nearArtist(part: String): Boolean =
            near(part, na) || splitArtists(part).any { near(it, na) }

        // 两种顺序都试：歌名-歌手、歌手-歌名
        return (near(left, nt) && nearArtist(right)) || (nearArtist(left) && near(right, nt))
    }

    /** 去掉括号及其内容（含未闭合的左括号尾巴）。 */
    private fun stripBrackets(s: String): String {
        var out = s.replace(Regex("[(（\\[【][^)）\\]】]*[)）\\]】]?"), "")
        return out.trim()
    }


    /** 归一化：去空白、全角括号转半角、小写化（英文歌手名大小写不敏感）。 */
    private fun normalizeForCompare(s: String): String = s
        .replace(Regex("[\\s\u3000\u2009\u00a0]+"), "")
        .replace('（', '(')
        .replace('）', ')')
        .replace('【', '[')
        .replace('】', ']')
        .lowercase()

    /**
     * 正文行「是否同一句」的计数键 —— 去空白、全半角括号统一、小写。
     *
     * 公开给 [LrcParser] 统计重复次数用（`我不管我要过六一` 与 `我不管 我要过六一`
     * 必须算同一句，否则歌名==歌词句时会把正文误当标题头砍掉）。
     */
    fun repeatKey(s: String): String = normalizeForCompare(s)

    /** 歌手名可能写成 `A/B`、`A、B`、`A & B`、`A feat. B`。 */
    private fun splitArtists(artist: String): List<String> =
        artist.split('/', '、', ',', '，', '&', ';', '；')
            .flatMap { it.split(Regex("(?i)\\s+feat\\.?\\s+|\\s+ft\\.?\\s+")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /**
     * 「剩余部分只是注释尾巴」—— 用于歌名/歌手名开头的行。
     *
     * 允许三种尾巴：
     *  · 空串（整行就是歌名/歌手名）；
     *  · 只剩分隔符 `-` `–` `|` `：` `:`；
     *  · **以左括号开头**的注释 —— 不管右括号有没有闭合。
     *    云端歌词里断括号极常见（用户附图的 `暖暖的旅途（暖暖生贺同人曲` 就没有右括号），
     *    要能兜住。正文里整行以「歌名 + 左括号」开头的极少，代价可接受。
     *
     * 只要尾巴是成句文字（`暖暖的旅途 我好想再走一遍`）就不算，那是歌词。
     */
    private fun isOnlyAnnotationTail(tail: String): Boolean {
        if (tail.isEmpty()) return true
        if (tail.first() == '(' || tail.first() == '[') return true
        // 去掉括号与分隔符后应当什么都不剩
        val rest = tail.replace(Regex("[()\\[\\]（）【】\\-–—|:：·、,，.。!！?？~～\"'“”‘’]"), "")
        return rest.isEmpty()
    }

    /**
     * 职位段判定：中英混排逐段命中。
     *
     * 关键：英文命中要求「职位段整体都很短」，否则 `Guitar 响起来的时候` 这类以乐器名
     * 开头的歌词会被误杀（那行的冒号在句中，本来就过不了第一道；这里再加一道保险）。
     */
    private fun headIsRole(head: String): Boolean {
        if (head.isEmpty()) return false
        if (head in ZhRoles) return true

        // 中文部分：去掉英文/数字/标点后，按分隔符切开逐段比
        val zhOnly = head.replace(Regex("[A-Za-z0-9&'.\\-()（）\\s]+"), "")
        if (zhOnly.isNotEmpty()) {
            val parts = zhOnly.split('/', '、', ',', '，', '和', '&')
            if (parts.any { it.isNotEmpty() && it in ZhRoles }) return true
        }

        // 英文部分
        val tokens = EnToken.findAll(head).map { it.value.lowercase() }.toList()
        if (tokens.isEmpty()) return false
        // 全部 token 都是职位词/段落标记 → 判定
        if (tokens.all { it in EnRoles || it in SectionMarks }) return true
        // 有职位词且整段很短 → 判定（`人声 Vocal Artist`、`小号/富鲁格号 Trumpet/Flugelhorn`）
        return tokens.any { it in EnRoles } && head.length <= MaxHeadLength
    }

    /**
     * 整份 LRC 文本的行过滤（保持原行、只去掉制作信息行）。
     *
     * 下载落盘用：云端歌词原样写文件，但把作者/作曲/录音棚等非歌词行剔掉 ——
     * 用户「下载页里现在正在源源不断下载云端的歌词」，那些文件在本地播放器里
     * 同样会把制作信息当歌词滚过去。
     *
     * 只处理带时间戳的行；无时间戳的头部标签（`[ti:]` / `[ar:]` / `[by:]`）原样保留
     * （它们本来就是元数据标签，播放器不会当歌词显示）。
     */
    fun filterLrcText(lrcContent: String, context: LyricContext? = null): String {
        val timestamp = Regex("""^((?:\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?])+)(.*)$""")
        // 正文出现次数统计（与 LrcParser.parse 同一口径）：歌名本身是歌词句时不能当标题头砍。
        val bodyRepeat = run {
            val counts = HashMap<String, Int>()
            lrcContent.lineSequence().forEach { line ->
                val m = timestamp.find(line) ?: return@forEach
                val t = m.groupValues[2].trim()
                if (t.isNotEmpty()) {
                    val k = repeatKey(t)
                    counts[k] = (counts[k] ?: 0) + 1
                }
            }
            counts
        }
        var insideMetaBlock = false
        val out = StringBuilder(lrcContent.length)
        lrcContent.lineSequence().forEach { line ->
            val match = timestamp.find(line)
            if (match == null) {
                out.append(line).append('\n')
                return@forEach
            }
            val body = match.groupValues[2]
            if (body.isBlank()) {
                // 空行不打断制作信息块（块内常夹空行），也不保留 —— 空歌词行没有意义
                out.append(line).append('\n')
                return@forEach
            }
            val lineCtx = context?.copy(repeatCount = bodyRepeat[repeatKey(body.trim())] ?: 0)
            val meta = isMetadataLine(body, insideMetaBlock, lineCtx)
            insideMetaBlock = meta
            if (!meta) out.append(line).append('\n')
        }
        return out.toString()
    }

    /**
     * 这首歌**根本没有歌词** —— 过滤后一句有效歌词都不剩。
     *
     * 2026-12-12 用户「有些歌没歌词你直接把歌名和作者名写在歌词块了。没歌词的你要直接过滤掉」：
     * 云端给没歌词的歌也会配一个 lrc，内容只有 `歌名 - 歌手` 标题头、或干脆是空的。
     * 这种文件过滤完就是 0 行，UI 不该再拿歌名/歌手名去凑一个「歌词块」，
     * 应当整块不显示。
     */
    fun hasNoLyric(lines: List<LrcEntry>): Boolean = lines.none { it.mainText.isNotBlank() }
}
