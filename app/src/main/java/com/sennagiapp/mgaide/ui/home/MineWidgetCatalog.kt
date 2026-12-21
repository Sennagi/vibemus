package com.sennagiapp.mgaide.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.sennagiapp.mgaide.data.mine.isMinePlaylistId
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 小部件清单条目（编辑态网格与添加弹窗共用）。与 MGAide `ui/mine/MineWidgetCatalog.kt` 同结构，
 * 目录只保留 VibeMus 已实装的三类：听歌记录 / 我的收藏 / 歌单（动态条目）。
 *
 * `title` / `subtitle` / `group` 是**中文原始值**，只用来做分组键和排序；
 * 展示时一律走 [displayTitle] / [displaySubtitle] / [displayGroup]。
 * 原因：清单是顶层 `val`，初始化时求值一次，那时读不到运行时语言 ——
 * 直接塞 `tr(...)` 会导致切换语言后文案不变。
 */
internal data class MineWidgetEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
) {
    val displayTitle: String get() = when (id) {
        "history" -> tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄")
        "favorites" -> tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏")
        else -> title
    }

    val displaySubtitle: String get() = when (id) {
        "history" -> tr("24 小时刻度", ja = "24時間の目盛り", en = "24-hour scale", hk = "24 小時刻度")
        "favorites" -> tr("照片墙", ja = "フォトウォール", en = "Photo wall", hk = "相片牆")
        else -> subtitle
    }

    val displayGroup: String get() = when (group) {
        "音乐" -> tr("音乐", ja = "ミュージック", en = "Music", hk = "音樂")
        else -> group
    }

    /**
     * 是不是用户新建的歌单条目。歌单条目的 `title` 就是用户自定义的歌单名，
     * `displayTitle` 会原样返回它。
     */
    val isPlaylist: Boolean get() = isMinePlaylistId(id)

    /**
     * 删除弹窗的文案：歌单是「彻底删除歌单」（不同於其它小部件的「移除」）。
     * 传 true 时删除确认窗换成删除歌单的标题 / 说明 / 确认按钮。
     */
    val isDeletablePlaylist: Boolean get() = isPlaylist
}

/** 现有小部件清单：与「我的」页已实装的卡片一一对应。 */
internal val mineWidgetCatalog: List<MineWidgetEntry> = listOf(
    MineWidgetEntry("history", "听歌记录", "24 小时刻度", "音乐", Icons.Rounded.MusicNote),
    MineWidgetEntry("favorites", "我的收藏", "照片墙", "音乐", Icons.Rounded.Star),
)

/**
 * 添加弹窗的分类顺序：按 [MineWidgetGroupOrder] 排，未登记的分类排在已知分类之后。
 * VibeMus 只有一个「音乐」分类（歌单动态条目也归这一类，与 MGAide 歌单归「音频」同口径）。
 */
private val MineWidgetGroupOrder = listOf("音乐")

/** 添加弹窗用：按 [MineWidgetGroupOrder] 排好的「分类 → 条目」列表。 */
internal fun mineWidgetGroupedCatalog(
    /** 动态条目（用户新建的歌单）直接追加到目录后面，按 group 归组。 */
    extraEntries: List<MineWidgetEntry> = emptyList(),
): List<Pair<String, List<MineWidgetEntry>>> =
    (mineWidgetCatalog + extraEntries)
        .groupBy { it.group }
        .toList()
        .sortedBy { (group, _) -> MineWidgetGroupOrder.indexOf(group).let { if (it < 0) Int.MAX_VALUE else it } }
