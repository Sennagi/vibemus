package com.sennagiapp.mgaide.utils

import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File

/**
 * 歌词解析回归测试。
 *
 * 背景：带翻译的歌词有两条标准路径
 *   ① 重复时间轴 —— 同一时间戳两行，上原文、下翻译（LRC 生态最规范，本项目歌词源 100% 使用）
 *   ② 行内最小间隔符 —— U+2009 窄间隔（THIN SPACE），以及括号 / 竖线等显式符号
 *
 * 半角空格、双空格、全角空格都是"歌词内部的停顿"，不是翻译分隔符。
 */
class LrcParserTest {

    // ---------------------------------------------------------------- 重复时间轴

    @Test
    fun lrcParser_pairs_two_lines_same_timestamp_even_when_both_han() {
        val lrc = buildString {
            appendLine("[00:01.00]天天天天天天天天")
            appendLine("[00:01.00]国国国国国国国国")
            appendLine("[00:02.00]天天天天天国天")
            appendLine("[00:02.00]地狱地狱地狱地狱")
            appendLine("[00:03.00]山山山山山山")
            appendLine("[00:03.00]海海海海海海")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(3, parsed.size)
        assertEquals("天天天天天天天天", parsed[0].mainText)
        assertEquals("国国国国国国国国", parsed[0].subText)
        assertEquals("天天天天天国天", parsed[1].mainText)
        assertEquals("地狱地狱地狱地狱", parsed[1].subText)
        assertEquals("山山山山山山", parsed[2].mainText)
        assertEquals("海海海海海海", parsed[2].subText)
    }

    @Test
    fun lrcParser_pairs_japanese_and_chinese_same_timestamp() {
        val lrc = buildString {
            appendLine("[00:00.50]君の名前を呼んだ")
            appendLine("[00:01.00]アル晴レタ日ノ事")
            appendLine("[00:01.00]在某个晴朗的日子里")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("君の名前を呼んだ", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("アル晴レタ日ノ事", parsed[1].mainText)
        assertEquals("在某个晴朗的日子里", parsed[1].subText)
    }

    @Test
    fun lrcParser_pairs_english_and_chinese_same_timestamp_as_main_and_translation() {
        val lrc = buildString {
            appendLine("[00:01.00]I love you")
            appendLine("[00:01.00]我爱你")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(1, parsed.size)
        assertEquals("I love you", parsed[0].mainText)
        assertEquals("我爱你", parsed[0].subText)
    }

    @Test
    fun lrcParser_does_not_assign_translation_when_timestamp_has_only_chinese_lines() {
        val lrc = buildString {
            appendLine("[00:00.50]hello world hello world hello world")
            appendLine("[00:01.00]世界真美")
            appendLine("[00:01.00]真的很美")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("hello world hello world hello world", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("世界真美\n真的很美", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
    }

    @Test
    fun lrcParser_foreign_mode_does_not_treat_pure_han_as_translation_without_latin_in_timestamp() {
        val lrc = buildString {
            appendLine("[00:00.50]hello world hello world hello world")
            appendLine("[00:01.00]世界真美")
            appendLine("[00:01.00]世界真美")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("hello world hello world hello world", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("世界真美", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
    }

    @Test
    fun lrcParser_foreign_mode_keeps_pure_han_inline_backslash_n_in_main_text() {
        val lrc = buildString {
            appendLine("[00:00.50]hello world hello world hello world")
            appendLine("[00:01.00]世界真美\\n世界真美")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("hello world hello world hello world", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("世界真美\n世界真美", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
    }

    // ---------------------------------------------------------------- 显式分隔符

    @Test
    fun lrcParser_splits_on_thin_space_u2009() {
        // U+2009 窄间隔：业界最可靠的"行内最小间隔符"
        val lrc = buildString {
            appendLine("[00:00.50]hello world hello world")
            appendLine("[00:01.00]アル晴レタ日ノ事\u2009在某个晴朗的日子里")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("hello world hello world", parsed[0].mainText)
        assertEquals("アル晴レタ日ノ事", parsed[1].mainText)
        assertEquals("在某个晴朗的日子里", parsed[1].subText)
    }

    @Test
    fun lrcParser_splits_on_vertical_bar_separator() {
        val lrc = buildString {
            appendLine("[00:01.00]hello world")
            appendLine("[00:02.00]I love you|我爱你")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("hello world", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("I love you", parsed[1].mainText)
        assertEquals("我爱你", parsed[1].subText)
    }

    // ------------------------------------------------- 空格不是翻译分隔符（本次修复）

    @Test
    fun lrcParser_does_not_split_pure_chinese_with_single_space() {
        val lrc = buildString {
            appendLine("[00:01.00]我爱你 直到永远")
            appendLine("[00:02.00]这不是翻译 只是分隔")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("我爱你 直到永远", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("这不是翻译 只是分隔", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
    }

    @Test
    fun lrcParser_does_not_split_pure_chinese_single_space_in_japanese_song() {
        // 日语歌 + 重复时间轴双语，其中夹了一句带空格的纯中文歌词。
        // 旧实现会按空格把它切成「我爱你 / 直到永远」。
        val lrc = buildString {
            appendLine("[00:00.50]君の名前を呼んだ")
            appendLine("[00:01.00]アル晴レタ日ノ事")
            appendLine("[00:01.00]在某个晴朗的日子里")
            appendLine("[00:02.00]我爱你 直到永远")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(3, parsed.size)
        assertEquals("君の名前を呼んだ", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("アル晴レタ日ノ事", parsed[1].mainText)
        assertEquals("在某个晴朗的日子里", parsed[1].subText)
        assertEquals("我爱你 直到永远", parsed[2].mainText)
        assertEquals(null, parsed[2].subText)
    }

    @Test
    fun lrcParser_does_not_split_pure_chinese_single_space_when_song_has_bilingual_pairs() {
        // 整首已有大量重复时间轴双语证据，也不允许把纯中文行的空格解释成翻译。
        val lrc = buildString {
            appendLine("[00:01.00]サクラ")
            appendLine("[00:01.00]樱花")
            appendLine("[00:02.00]キミ")
            appendLine("[00:02.00]你")
            appendLine("[00:03.00]アリガトウ")
            appendLine("[00:03.00]谢谢")
            appendLine("[00:04.00]我爱你 直到永远")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(4, parsed.size)
        assertEquals("サクラ", parsed[0].mainText)
        assertEquals("樱花", parsed[0].subText)
        assertEquals("キミ", parsed[1].mainText)
        assertEquals("你", parsed[1].subText)
        assertEquals("アリガトウ", parsed[2].mainText)
        assertEquals("谢谢", parsed[2].subText)
        assertEquals("我爱你 直到永远", parsed[3].mainText)
        assertEquals(null, parsed[3].subText)
    }

    @Test
    fun lrcParser_does_not_split_pure_chinese_double_space_in_japanese_song() {
        val lrc = buildString {
            appendLine("[00:01.00]サクラ")
            appendLine("[00:02.00]さくら")
            appendLine("[00:03.00]桜")
            appendLine("[00:04.00]我爱你  直到永远")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(4, parsed.size)
        assertEquals("サクラ", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("桜", parsed[2].mainText)
        assertEquals(null, parsed[2].subText)
        assertEquals("我爱你  直到永远", parsed[3].mainText)
        assertEquals(null, parsed[3].subText)
    }

    @Test
    fun lrcParser_keeps_double_space_inside_single_line_untouched() {
        // 来自真实歌词的两个例子：英文行 `Yeah  this world...`（双空格是节奏停顿）、
        // 中文行 `我爱你  直到永远`。都不能被拆成「原文 / 翻译」。
        val lrc = buildString {
            appendLine("[00:00.50]Yeah  this world can get so lonely")
            appendLine("[00:01.00]我爱你  直到永远")
            appendLine("[00:02.00]binary universe")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(3, parsed.size)
        assertEquals("Yeah  this world can get so lonely", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
        assertEquals("我爱你  直到永远", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
        assertEquals("binary universe", parsed[2].mainText)
        assertEquals(null, parsed[2].subText)
    }

    @Test
    fun lrcParser_does_not_split_inline_english_chinese_with_single_space() {
        val lrc = buildString {
            appendLine("[00:00.50]hello world hello world")
            appendLine("[00:01.00]I love you 我爱你")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.size)
        assertEquals("I love you 我爱你", parsed[1].mainText)
        assertEquals(null, parsed[1].subText)
    }

    @Test
    fun lrcParser_drops_metadata_lines_with_colon_or_spaces() {
        // 真实歌词里存在用空格代替冒号的元数据行："作曲   Yunomi"
        // 2026-12-12 用户「音频页的歌词块能不能过滤掉歌词里的一些作者名、作曲名等和歌词无关的内容」：
        // 这两行现在都应被丢弃，只留真正的歌词。
        val lrc = buildString {
            appendLine("[00:00.00]作词 : みきとP")
            appendLine("[00:01.00]作曲   Yunomi")
            appendLine("[00:02.00]hello world")
        }

        val parsed = LrcParser.parse(lrc)
        assertEquals(1, parsed.size)
        assertEquals("hello world", parsed[0].mainText)
        assertEquals(null, parsed[0].subText)
    }

    // ---------------------------------------------------------------- 真实语料不变式

    /**
     * 用工程内 308 份真实歌词做端到端不变式校验：
     * 只有当某个时间戳在源文件里出现 ≥2 行时，才允许输出 subText。
     * 任何"把单行歌词里的空格当成分隔符"的行为都会在这里被抓出来。
     */
    @Test
    fun lrcParser_never_invents_translation_for_single_line_timestamps_across_corpus() {
        val dir = sequenceOf(
            File("D:/All_Project/Androidapp_Project/lrc_out/lrc"),
            File("../../lrc_out/lrc"),
            File("../../../lrc_out/lrc")
        ).firstOrNull { it.isDirectory }
        assumeTrue("真实歌词语料不存在，跳过", dir != null)

        val files = dir!!.listFiles { f -> f.isFile && f.extension.equals("txt", true) }.orEmpty()
        assumeTrue("真实歌词语料为空，跳过", files.isNotEmpty())

        val tsRegex = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})](.*)""")
        var entries = 0
        var withTranslation = 0

        files.forEach { file ->
            val text = file.readText()
            val lineCount = HashMap<Long, Int>()
            text.lineSequence().forEach { line ->
                tsRegex.findAll(line).forEach { m ->
                    val msRaw = m.groupValues[3]
                    val ms = if (msRaw.length == 2) msRaw.toLong() * 10 else msRaw.toLong()
                    if (m.groupValues[4].isNotBlank()) {
                        val t = m.groupValues[1].toLong() * 60000 +
                            m.groupValues[2].toLong() * 1000 + ms
                        lineCount[t] = (lineCount[t] ?: 0) + 1
                    }
                }
            }

            LrcParser.parse(text).forEach { entry ->
                entries++
                val sub = entry.subText ?: return@forEach
                withTranslation++
                val lines = lineCount[entry.time] ?: 0
                assertTrue(
                    "${file.name} @${entry.time}ms 源文件只有 $lines 行，却被拆出了翻译：" +
                        "main='${entry.mainText}' sub='$sub'",
                    lines >= 2
                )
            }
        }

        assertTrue("语料解析条目数异常：$entries", entries > 15_000)
        assertTrue("重复时间轴的翻译配对丢失过多：$withTranslation", withTranslation > 5_000)
    }

    @Test
    fun lrcParser_parses_real_hibikase_file() {
        val file = sequenceOf(
            File("D:/All_Project/Androidapp_Project/lrc_out/lrc/HIBIKASE - Hanser.txt"),
            File("../../lrc_out/lrc/HIBIKASE - Hanser.txt")
        ).firstOrNull { it.isFile }
        assumeTrue("样例歌词不存在，跳过", file != null)

        val parsed = LrcParser.parse(file!!.readText())
        val first = parsed.first { it.time == 32950L }
        // U+3000 全角空格是行内停顿，必须原样保留在原文/翻译里
        assertEquals("真夜中に告ぐ\u3000音の警告", first.mainText)
        assertEquals("在深夜中呜响的\u3000声音的警告", first.subText)
        assertNotNull(first.subText)
    }
}
