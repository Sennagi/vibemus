package com.sennagiapp.mgaide.data.library

import com.sennagiapp.mgaide.data.model.MusicItem

/**
 * 曲库富化与去重的纯规则：给定条目，算出完整度、匹配键与合并结果。
 *
 * 2026-11-29 从 `MusicViewModel` 抽出（L2-1）。抽出的理由是这些规则本来就是纯函数式的
 * —— 不碰 StateFlow、不碰网络、不碰 Android，却和历史/收藏/同步几百条记录耦合在
 * 15,000 行的 ViewModel 里，改一个权重只能靠真机点。
 *
 * **本文件不许 import `android.*` / `androidx.*`**：一旦引入，单测就要起 Robolectric，
 * 「规则可脱离环境验证」这件事就没了。缓存与状态读写仍留在 ViewModel。
 */
object LibraryMatchRules {

    /**
     * 标题与歌手拼键的分隔符。
     *
     * 原来 `currentLibraryMatchCache`、`findBestLibraryMatch` 各写一遍字面量，
     * 改动一处漏一处就会「缓存里存了、查的时候对不上」—— 现在只有这一个出处。
     */
    private const val KEY_SEPARATOR = "\u0000"

    /**
     * 去首尾空白后为空一律视为缺值。
     *
     * 曲库里大量字段是 `""` 而不是 `null`（JSON 缺字段反序列化成空串），
     * 直接判 `!= null` 会把「空串」当成有效值，导致富化时用空串盖掉真实数据。
     */
    fun normalize(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

    /** 条目的稳定身份键；空白键当没有（`MusicItem.stableKey()` 兜底会返回 `meta:|||`）。 */
    fun stableKeyOrNull(item: MusicItem): String? = item.stableKey().takeIf { it.isNotBlank() }

    /**
     * 标题+歌手匹配键。
     *
     * 任一为空就返回 null —— 现有语义是「只有歌手缺失的条目不进这条匹配通道」，
     * 不是「用空字符串拼一个键」，否则一堆同名单曲会互相命中。
     */
    fun titleArtistKey(title: String?, artist: String?): String? {
        val t = normalize(title) ?: return null
        val a = normalize(artist) ?: return null
        return "$t$KEY_SEPARATOR$a"
    }

    /**
     * 条目完整度：11 个字段加权求和，分高者胜。
     *
     * 权重是历史调出来的（url/lyrics 各 3 分最重要，index 现算 1 分），
     * 改权重等于改「哪条记录被选中」，必须配测试并解释为什么变。
     */
    fun completenessScore(item: MusicItem): Int {
        var score = 0
        if (!item.url.isNullOrBlank()) score += 3
        if (!item.lyrics.isNullOrBlank()) score += 3
        if (!item.cover.isNullOrBlank()) score += 2
        if (!item.down.isNullOrBlank()) score += 1
        if (!item.link.isNullOrBlank()) score += 1
        if (!item.bvId.isNullOrBlank()) score += 1
        if (!item.bvLink.isNullOrBlank()) score += 1
        if (!item.duration.isNullOrBlank()) score += 1
        if (!item.tips.isNullOrBlank()) score += 1
        if (!item.date.isNullOrBlank()) score += 1
        if (!item.tag.isNullOrBlank()) score += 1
        if (item.index != null) score += 1
        return score
    }

    /**
     * 同键冲突时 [candidate] 是否应该顶掉 [existing]。
     *
     * **分数相同保留先出现的** —— 这是原实现的语义（判据用的是 `<` 不是 `<=`），
     * 也是 `indexByCatalog` 注释里写明的口径。改成「后者覆盖」会让索引随扫描顺序漂移。
     */
    fun replaces(existing: MusicItem?, candidate: MusicItem): Boolean {
        if (existing == null) return true
        return completenessScore(candidate) > completenessScore(existing)
    }

    /**
     * 字段合并：优先取 [primary]，空值/空串回落到 [fallback]。
     *
     * 注意「空串」与 `null` 等价处理 —— 见 [normalize]。
     */
    fun mergeField(primary: String?, fallback: String?): String? {
        return normalize(primary) ?: normalize(fallback)
    }

    /**
     * 用曲库条目 [candidate] 补齐 [item] 的空字段。
     *
     * 逐字段具名参数构造，**不能用 `copy()`**：`copy` 对没提到的字段保留原值，
     * 而这里每个字段的取值语义都是 `item` 优先、`candidate` 兜底，两者不可互换。
     * `index` 例外 —— 它是 Int?，没有「空串」概念，直接 `?:` 兜底。
     */
    fun enrich(item: MusicItem, candidate: MusicItem): MusicItem {
        return MusicItem(
            title = mergeField(item.title, candidate.title),
            artist = mergeField(item.artist, candidate.artist),
            url = mergeField(item.url, candidate.url),
            down = mergeField(item.down, candidate.down),
            link = mergeField(item.link, candidate.link),
            cover = mergeField(item.cover, candidate.cover),
            lyrics = mergeField(item.lyrics, candidate.lyrics),
            ttml = mergeField(item.ttml, candidate.ttml),
            bvId = mergeField(item.bvId, candidate.bvId),
            bvLink = mergeField(item.bvLink, candidate.bvLink),
            wyyLink = mergeField(item.wyyLink, candidate.wyyLink),
            duration = mergeField(item.duration, candidate.duration),
            tips = mergeField(item.tips, candidate.tips),
            index = item.index ?: candidate.index,
            date = mergeField(item.date, candidate.date),
            tag = mergeField(item.tag, candidate.tag)
        )
    }
}
