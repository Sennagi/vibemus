package com.sennagiapp.mgaide.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 歌词制作信息过滤回归测试（2026-12-12）。
 *
 * 语料：`D:/All_Project/下载的歌词` 24 份真实云端 lrc，共 1247 行。
 * 旧实现（[LrcParser] 自带 29 词职位表、只认 `" : "` 与全角 `：`）在该语料上漏 30 行。
 */
class LyricMetadataTest {

    // ---------------------------------------------------------------- 必须过滤

    @Test
    fun filters_colon_metadata_full_width_and_half_width() {
        assertTrue(LyricMetadata.isMetadataLine("作词：冉语优"))
        assertTrue(LyricMetadata.isMetadataLine("作曲：塔库"))
        // 半角冒号（旧实现全漏）
        assertTrue(LyricMetadata.isMetadataLine("编曲：DMYoung"))
        assertTrue(LyricMetadata.isMetadataLine("混音：Mr.曾经"))
        // 半角冒号 + 两侧空格（旧实现认这一种）
        assertTrue(LyricMetadata.isMetadataLine("作词 : 李崎/往人不识"))
        assertTrue(LyricMetadata.isMetadataLine("作曲 : 王可鑫 Eli.W (HOYO-MiX)"))
    }

    @Test
    fun filters_bilingual_role_head() {
        assertTrue(LyricMetadata.isMetadataLine("人声 Vocal Artist：张杰"))
        assertTrue(LyricMetadata.isMetadataLine("小号/富鲁格号 Trumpet/Flugelhorn：夏非"))
        assertTrue(LyricMetadata.isMetadataLine("长号 Trombone：曹侃"))
        assertTrue(LyricMetadata.isMetadataLine("混音师 Mixing Engineer：崔瀚普TSAR (HOYO-MiX)"))
        assertTrue(LyricMetadata.isMetadataLine("母带制作 Mastering Engineer：崔瀚普TSAR (HOYO-MiX)"))
        assertTrue(LyricMetadata.isMetadataLine("出品 Produced by：HOYO-MiX"))
        assertTrue(LyricMetadata.isMetadataLine("录音棚 Recording Studio：未来•福录音室FUTURE•LIVE STUDIO/"))
    }

    @Test
    fun filters_space_separated_metadata_without_colon() {
        assertTrue(LyricMetadata.isMetadataLine("作词 卦者那啥子靈風"))
        assertTrue(LyricMetadata.isMetadataLine("编曲 DBRT"))
        assertTrue(LyricMetadata.isMetadataLine("混音 白茶_joe"))
        assertTrue(LyricMetadata.isMetadataLine("策划 叁咉"))
    }

    @Test
    fun filters_wrapped_and_dash_lines() {
        assertTrue(LyricMetadata.isMetadataLine("（Take me away）"))
        assertTrue(LyricMetadata.isMetadataLine("【海伊】"))
        assertTrue(LyricMetadata.isMetadataLine("(I lost count of it)"))
        assertTrue(LyricMetadata.isMetadataLine("- 制作信息"))
    }

    @Test
    fun filters_section_marks() {
        assertTrue(LyricMetadata.isMetadataLine("Hook："))
        assertTrue(LyricMetadata.isMetadataLine("Verse2:"))
    }

    @Test
    fun filters_continuation_inside_meta_block() {
        // 跨行拆开的机构名单：本身没有职位词，靠"上一行是制作信息"识别
        assertTrue(LyricMetadata.isMetadataLine("升赫录音棚Soundhub Studio", insideMetaBlock = true))
        assertTrue(LyricMetadata.isMetadataLine("Kevin刘瀚文@Soundhub Studios", insideMetaBlock = true))
        // 同一行出现在块外时不能杀（可能是歌词）
        assertFalse(LyricMetadata.isMetadataLine("升赫录音棚Soundhub Studio", insideMetaBlock = false))
    }

    // ---------------------------------------------------------------- 绝不能误杀

    @Test
    fun keeps_dialogue_lines_with_colon_in_middle() {
        assertFalse(LyricMetadata.isMetadataLine("神乐：他们有事出去了，你有什么困扰呢？万事屋神乐为您服务阿鲁！"))
        assertFalse(LyricMetadata.isMetadataLine("雪莉：有人在吗？"))
        assertFalse(LyricMetadata.isMetadataLine("他说：别走"))
        assertFalse(LyricMetadata.isMetadataLine("答案是: 42"))
    }

    @Test
    fun keeps_normal_lyrics() {
        assertFalse(LyricMetadata.isMetadataLine("不要只剩月光借我依偎"))
        assertFalse(LyricMetadata.isMetadataLine("是你么，按图指点三千言"))
        assertFalse(LyricMetadata.isMetadataLine("月明かり昇る刻"))
        assertFalse(LyricMetadata.isMetadataLine("図書館へ行く"))
        assertFalse(LyricMetadata.isMetadataLine("夜空に咲いた"))
        assertFalse(LyricMetadata.isMetadataLine("I love you"))
        assertFalse(LyricMetadata.isMetadataLine("Yeah  this world can get so lonely"))
    }

    @Test
    fun keeps_lyrics_starting_with_instrument_word() {
        // 以乐器名开头但其实是歌词 —— 冒号不在行首，两道判定都过不了
        assertFalse(LyricMetadata.isMetadataLine("Guitar 响起来的时候"))
        assertFalse(LyricMetadata.isMetadataLine("The drum beat goes on"))
        assertFalse(LyricMetadata.isMetadataLine("I want to be a singer someday"))
        assertFalse(LyricMetadata.isMetadataLine("Sing a song for you"))
    }

    // ---------------------------------------------------------------- 整份文件过滤

    @Test
    fun filterLrcText_drops_metadata_and_keeps_lyrics() {
        val src = buildString {
            appendLine("[00:00.000] 作词 : 李崎/往人不识")
            appendLine("[00:01.000] 作曲 : 王可鑫 Eli.W (HOYO-MiX)")
            appendLine("[00:02.000] 编曲 : 崔瀚普TSAR (HOYO-MiX)")
            appendLine("[00:15.746]车窗外 这夜色 流光溢彩")
            appendLine("[00:19.611]别忘了 闭上眼 才算醒来")
            appendLine("[02:13.109] 人声 Vocal Artist：张杰")
            appendLine("[02:15.109] 升赫录音棚Soundhub Studio")
            appendLine("[02:17.609] 出品 Produced by：HOYO-MiX")
        }
        val out = LyricMetadata.filterLrcText(src)
        val lines = out.trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].endsWith("车窗外 这夜色 流光溢彩"))
        assertTrue(lines[1].endsWith("别忘了 闭上眼 才算醒来"))
    }

    @Test
    fun filterLrcText_keeps_header_tags_and_dialogue() {
        val src = buildString {
            appendLine("[ti:测试]")
            appendLine("[ar:歌手]")
            appendLine("[00:01.000]神乐：没问题阿鲁！全都交给我吧！")
            appendLine("[00:02.000]作词：某人")
            appendLine("[00:03.000]真正的一句歌词")
        }
        val out = LyricMetadata.filterLrcText(src)
        assertTrue(out.contains("[ti:测试]"))
        assertTrue(out.contains("[ar:歌手]"))
        assertTrue(out.contains("神乐：没问题阿鲁"))
        assertTrue(out.contains("真正的一句歌词"))
        assertFalse(out.contains("作词：某人"))
    }

    @Test
    fun parse_drops_metadata_lines() {
        val lrc = buildString {
            appendLine("[00:00.000] 作词 : 李崎/往人不识")
            appendLine("[00:01.000] 作曲 : 王可鑫 Eli.W (HOYO-MiX)")
            appendLine("[00:15.746]车窗外 这夜色 流光溢彩")
        }
        val parsed = LrcParser.parse(lrc)
        assertEquals(1, parsed.size)
        assertEquals("车窗外 这夜色 流光溢彩", parsed[0].mainText)
    }

    // ------------------------------------------- 歌曲上下文：歌名 / 裸歌手名（2026-12-12）

    private val ctx = LyricContext(title = "暖暖的旅途", artist = "Hanser")

    @Test
    fun songIdentity_drops_title_with_unclosed_bracket() {
        // 附图第一类：歌名 + 一个没闭合的括号注释
        assertTrue(LyricMetadata.isMetadataLine("暖暖的旅途（暖暖生贺同人曲", context = ctx))
        assertTrue(LyricMetadata.isMetadataLine("暖暖的旅途", context = ctx))
        assertTrue(LyricMetadata.isMetadataLine("暖暖的旅途 (Demo)", context = ctx))
    }

    @Test
    fun songIdentity_drops_bare_artist_name() {
        // 附图第二类：整行就是歌手名，没括号也没冒号
        assertTrue(LyricMetadata.isMetadataLine("Hanser", context = ctx))
        assertTrue(LyricMetadata.isMetadataLine("hanser", context = ctx))
        assertTrue(LyricMetadata.isMetadataLine("Hanser（翻唱）", context = ctx))
        assertTrue(LyricMetadata.isMetadataLine("Hanser / 洛天依", context = LyricContext(artist = "Hanser / 洛天依")))
    }

    @Test
    fun songIdentity_keeps_real_lyrics() {
        // 不能误杀：歌名里的字出现在正文里要留着
        assertFalse(LyricMetadata.isMetadataLine("暖暖的旅途 我好想再走一遍", context = ctx))
        assertFalse(LyricMetadata.isMetadataLine("旅途上的风", context = ctx))
        assertFalse(LyricMetadata.isMetadataLine("Hanser 唱得太好了", context = ctx))
        assertFalse(LyricMetadata.isMetadataLine("这一路都是暖暖的", context = ctx))
    }

    @Test
    fun songIdentity_no_context_keeps_old_behaviour() {
        // 不传上下文时这两条不生效（旧行为），避免影响 LrcParser 内部的翻译分离判定
        assertFalse(LyricMetadata.isMetadataLine("Hanser"))
        assertFalse(LyricMetadata.isMetadataLine("暖暖的旅途（暖暖生贺同人曲"))
    }

    @Test
    fun filterLrcText_with_context_drops_song_identity_lines() {
        val src = buildString {
            appendLine("[ti:暖暖的旅途]")
            appendLine("[00:00.000]暖暖的旅途（暖暖生贺同人曲")
            appendLine("[00:01.000]Hanser")
            appendLine("[00:02.000]作词 : 某人")
            appendLine("[00:15.746]车窗外 这夜色 流光溢彩")
        }
        val out = LyricMetadata.filterLrcText(src, ctx)
        assertFalse(out.contains("暖暖的旅途（"))
        assertFalse(out.contains("[00:01.000]Hanser"))
        assertFalse(out.contains("作词"))
        assertTrue(out.contains("车窗外 这夜色 流光溢彩"))
    }

    @Test
    fun parse_with_context_drops_song_identity_lines() {
        val lrc = buildString {
            appendLine("[00:00.000]暖暖的旅途（暖暖生贺同人曲")
            appendLine("[00:01.000]Hanser")
            appendLine("[00:15.746]车窗外 这夜色 流光溢彩")
        }
        val parsed = LrcParser.parse(lrc, ctx)
        assertEquals(1, parsed.size)
        assertEquals("车窗外 这夜色 流光溢彩", parsed[0].mainText)
    }

    // -------------------------------------------- 「歌名 - 歌手」标题头（2026-12-12）

    /**
     * 云端 lrc 极常见把 `歌名 - 歌手` 当第一行 —— 377 份真实云端歌词里 130 份有。
     * 这些行必须剔掉，否则播放时会被当歌词滚过去。
     */
    @Test
    fun drops_title_artist_head_line() {
        val cases = listOf(
            "不眠之夜 - hanser" to LyricContext(title = "不眠之夜 翻唱", artist = "Hanser"),
            "hanser - 不乱不破" to LyricContext(title = "不乱不破", artist = "Hanser"),
            "小家伙 - hanser/HOYO-MiX" to LyricContext(title = "小家伙", artist = "Hanser"),
            "感谢陪伴 - 海阔/卢喃" to LyricContext(title = "感谢陪伴", artist = "海阔/卢喃"),
            "搬运小能手-hanser" to LyricContext(title = "搬运小能手", artist = "Hanser"),
            // 歌名带空格/全半角差异（曲库里 title 是 `梦色轨迹 TVsize`）
            "梦色轨迹 (TV size) - Hanser" to LyricContext(title = "梦色轨迹 TVsize", artist = "Hanser"),
        )
        cases.forEach { (line, c) ->
            assertTrue("应过滤: $line", LyricMetadata.isMetadataLine(line, context = c))
        }
    }

    /** 标题头混进制作信息（thin space 分隔）也要能切干净。 */
    @Test
    fun drops_title_artist_head_with_meta_tail() {
        val c = LyricContext(title = "Cherry Pop 翻唱", artist = "Hanser")
        assertTrue(LyricMetadata.isMetadataLine("Cherry Pop - hanser\u2009词：DECO*27", context = c))
    }

    /**
     * 反向：歌名本身就是一个完整短句时，正文里反复出现的那一句**不能**被当标题头砍掉。
     * 语料里真实踩过的坑：`戒断 戒断`、`M87 黑洞`、`Fall in love`、
     * `Do you wanna build a snowman`、`我不管 我要过六一`。
     */
    @Test
    fun keeps_repeated_body_line_equal_to_title() {
        val c = LyricContext(title = "戒断 戒断", artist = "Hanser")
        val lrc = buildString {
            appendLine("[00:02.33]反复翻阅 手机里 的碎片")
            appendLine("[00:46.71]戒断 戒断")
            appendLine("[00:50.65]戒断 戒断")
        }
        val parsed = LrcParser.parse(lrc, c)
        assertEquals(3, parsed.size)
        assertTrue(parsed.any { it.mainText == "戒断 戒断" })
    }

    /** 空格差异不能影响「同一句」的计数（`我不管我要过六一` vs `我不管 我要过六一`）。 */
    @Test
    fun repeated_body_count_ignores_whitespace() {
        val c = LyricContext(title = "我不管我要过六一", artist = "Hanser")
        val lrc = buildString {
            appendLine("[00:00.00]我不管我要过六一 - hanser")
            appendLine("[00:16.06]关掉了麦克风 合上了电脑")
            appendLine("[00:20.00]我不管 我要过六一")
            appendLine("[00:24.00]我不管 我要过六一")
        }
        val parsed = LrcParser.parse(lrc, c)
        assertFalse(parsed.any { it.mainText.contains(" - hanser") })
        assertEquals(2, parsed.count { it.mainText == "我不管 我要过六一" })
    }

    /** 整份文件只有一行「歌名 - 歌手」⇒ 这首歌没歌词，解析结果为空。 */
    @Test
    fun title_only_file_yields_no_lyric() {
        val c = LyricContext(title = "某首歌", artist = "某人")
        val lrc = "[00:00.00]某首歌 - 某人\n"
        val parsed = LrcParser.parse(lrc, c)
        assertTrue(parsed.isEmpty())
        assertTrue(LyricMetadata.hasNoLyric(parsed))
    }

    /** 空文件也算没歌词。 */
    @Test
    fun empty_file_yields_no_lyric() {
        val parsed = LrcParser.parse("\r\n", LyricContext(title = "今をかける少女", artist = "Hanser"))
        assertTrue(parsed.isEmpty())
        assertTrue(LyricMetadata.hasNoLyric(parsed))
    }
}
