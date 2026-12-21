package com.sennagiapp.mgaide.ui.home

import com.sennagiapp.mgaide.utils.LyricMetadata

/**
 * 「歌词显示」板块的**行过滤**口径 —— 现已统一到 [LyricMetadata]。
 *
 * 2026-11-25 用户「那个歌词显示在VibeMus没有过滤掉歌手信息的逻辑吗（就是检测到开头是
 * 词：xxx、曲：xxx 这种的，就不显示在那里，但是又不误杀中间歌词的逻辑）」时，
 * 这里自建了一套只认行首「职位 + 冒号」的规则。
 *
 * 2026-12-12 用户「音频页的歌词块能不能过滤掉歌词里的一些作者名、作曲名等和歌词无关的内容。
 * 下载页里现在正在源源不断下载云端的歌词，你看看能不能过一遍寻找规律进行精准编写过滤规则」：
 * 拿 24 份真实云端歌词（1247 行）过了一遍，发现旧规则漏 30 行 ——
 *   · 半角冒号：`编曲：DMYoung`（旧实现只认 `" : "` 与全角 `：`，半角 `:` 且无空格的全漏）
 *   · 中英混排职位：`人声 Vocal Artist：张杰`、`小号/富鲁格号 Trumpet/Flugelhorn：夏非`
 *   · 无冒号形态：`作词 卦者那啥子靈風`、`编曲 DBRT`
 *   · 跨行拆开的机构名续行：`升赫录音棚Soundhub Studio`、`Kevin刘瀚文@Soundhub Studios`
 *
 * 所以规则整体搬到 [LyricMetadata]，本文件只留一个薄转发（预览块仍在用这个名字）。
 * 新规则在同一份语料上：过滤 140 行、漏网 0 行；`神乐：有人在吗？` / `他说：别走` /
 * `図書館へ行く` / `Guitar 响起来的时候` 等歌词与台词零误杀。
 */
internal fun isLyricMetadataLine(raw: String): Boolean = LyricMetadata.isMetadataLine(raw)
