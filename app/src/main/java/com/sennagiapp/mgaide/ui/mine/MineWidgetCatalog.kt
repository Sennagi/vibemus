package com.sennagiapp.mgaide.ui.mine

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.vector.ImageVector
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 小部件清单条目（编辑态网格与添加弹窗共用）。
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
        // 2026-12-21 FM 收藏小组件：与音频页 FM 板块里的「我的收藏」同一份数据
        // （MusicFavorites.fmFavoritesList，独立于「我的」页收藏）
        "fm_favorites" -> tr("FM收藏", ja = "FMお気に入り", en = "FM favorites", hk = "FM收藏")
        "exchange" -> tr("名片交换", ja = "名刺交換", en = "Card exchange", hk = "名片交換")
        "exchange_history" -> tr("交换记录", ja = "交換履歴", en = "Exchange history", hk = "交換記錄")
        "card_style" -> tr("卡面", ja = "カード", en = "Card style", hk = "卡面")
        "city" -> tr("居住", ja = "居住地", en = "Location", hk = "居住")
        "note" -> tr("留言", ja = "メッセージ", en = "Message", hk = "留言")
        "donate" -> tr("打赏", ja = "投げ銭", en = "Tips", hk = "打賞")
        "guide" -> tr("首次使用说明", ja = "初回ガイド", en = "Getting started", hk = "首次使用說明")
        "tab_guide" -> tr("标签栏说明", ja = "タブバーの使い方", en = "Tab bar guide", hk = "標籤欄說明")
        "town_player" -> tr("我的皮肤", ja = "マイスキン", en = "My skin", hk = "我嘅皮膚")
        "town_coin" -> tr("憨币余额", ja = "憨幣残高", en = "Coin balance", hk = "憨幣餘額")
        "town_home" -> tr("家园传送", ja = "ホーム転送", en = "Home teleport", hk = "家園傳送")
        "town_status" -> tr("服务器状态", ja = "サーバー状態", en = "Server status", hk = "伺服器狀態")
        "town_transfer" -> tr("最近憨币", ja = "最近の憨幣", en = "Recent coins", hk = "最近憨幣")
        else -> title
    }

    val displaySubtitle: String get() = when (id) {
        "history" -> tr("24 小时刻度", ja = "24時間の目盛り", en = "24-hour scale", hk = "24 小時刻度")
        "favorites" -> tr("照片墙", ja = "フォトウォール", en = "Photo wall", hk = "相片牆")
        "fm_favorites" -> tr("深夜电台收藏", ja = "深夜ラジオのお気に入り", en = "Late-night radio picks", hk = "深夜電台收藏")
        "exchange" -> tr("扫码互换名片", ja = "スキャンして名刺交換", en = "Scan to exchange cards", hk = "掃碼互換名片")
        "exchange_history" -> tr("交换过的朋友", ja = "交換した相手", en = "People you exchanged with", hk = "交換過嘅朋友")
        "card_style" -> tr("当前使用的卡面", ja = "使用中のカード", en = "Card face in use", hk = "目前使用嘅卡面")
        "city" -> tr("编辑居住城市", ja = "居住都市を編集", en = "Edit your city", hk = "編輯居住城市")
        "note" -> tr("编辑个性留言", ja = "メッセージを編集", en = "Edit your message", hk = "編輯個性留言")
        "donate" -> tr("打赏排行", ja = "投げ銭ランキング", en = "Tip ranking", hk = "打賞排行")
        "guide" -> tr("长按进入编辑", ja = "長押しで編集", en = "Long-press to edit", hk = "長按進入編輯")
        // 2026-12-12 用户「要写『长按上方标签栏』给一个位置描述更好理解」
        "tab_guide" -> tr("长按上方标签栏自定义", ja = "上部のタブバーを長押しでカスタマイズ", en = "Long-press the tab bar above to customize", hk = "長按上方標籤欄自訂")
        "town_player" -> tr("当前皮肤素材", ja = "現在のスキン素材", en = "Current skin assets", hk = "目前皮膚素材")
        "town_coin" -> tr("小镇通用货币", ja = "タウンの共通通貨", en = "Town currency", hk = "小鎮通用貨幣")
        "town_home" -> tr("传送点数量", ja = "転送ポイント数", en = "Teleport points", hk = "傳送點數量")
        "town_status" -> tr("监控点在线情况", ja = "監視ポイントの稼働状況", en = "Monitor point status", hk = "監控點在線情況")
        "town_transfer" -> tr("最近一笔转账", ja = "直近の送金", en = "Latest transfer", hk = "最近一筆轉賬")
        else -> subtitle
    }

    val displayGroup: String get() = when (group) {
        "音频" -> tr("音频", ja = "オーディオ", en = "Audio", hk = "音頻")
        "名片" -> tr("名片", ja = "名刺", en = "Card", hk = "名片")
        "打赏" -> tr("打赏", ja = "投げ銭", en = "Tips", hk = "打賞")
        "毛怪小镇" -> tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮")
        "其它" -> tr("其它", ja = "その他", en = "Other", hk = "其它")
        else -> group
    }

    /**
     * 是不是用户新建的歌单条目（2026-12-15）。
     * 歌单条目的 `title` 就是用户自定义的歌单名，`displayTitle` 会原样返回它。
     */
    val isPlaylist: Boolean get() = com.sennagiapp.mgaide.data.mine.isMinePlaylistId(id)

    /**
     * 删除弹窗的文案：歌单是「彻底删除歌单」（不同於其它小部件的「移除」）。
     * 传 true 时删除确认窗换成删除歌单的标题 / 说明 / 确认按钮。
     */
    val isDeletablePlaylist: Boolean get() = isPlaylist
}

/** 现有小部件清单：与各 tab 里已实装的卡片一一对应。 */
internal val mineWidgetCatalog: List<MineWidgetEntry> = listOf(
    MineWidgetEntry("history", "听歌记录", "24 小时刻度", "音频", Icons.Rounded.MusicNote),
    MineWidgetEntry("favorites", "我的收藏", "照片墙", "音频", Icons.Rounded.Star),
    // 2026-12-21 用户「关闭掉设置页里的 FM 隐藏后，我的页要同步出现一个 FM 收藏小组件在音频类
    // 小组件里」：归「音频」分类，样式与「我的收藏」一致；设置里屏蔽 FM 时整条目录隐藏
    // （见 MineScreen 的 yhFmEnabled 过滤）。
    MineWidgetEntry("fm_favorites", "FM收藏", "深夜电台收藏", "音频", Icons.Rounded.Star),
    MineWidgetEntry("exchange", "名片交换", "扫码互换名片", "名片", Icons.Rounded.Contactless),
    MineWidgetEntry("exchange_history", "交换记录", "交换过的朋友", "名片", Icons.Rounded.Contactless),
    MineWidgetEntry("card_style", "卡面", "当前使用的卡面", "名片", Icons.Rounded.Style),
    MineWidgetEntry("city", "居住", "编辑居住城市", "名片", Icons.Rounded.LocationOn),
    MineWidgetEntry("note", "留言", "编辑个性留言", "名片", Icons.Rounded.Chat),
    // 2026-11-13 用户口径：打赏单独归到「打赏」分类，不再和新手引导共用「其它」
    MineWidgetEntry("donate", "打赏", "打赏排行", "打赏", Icons.Rounded.ShoppingCart),
    // 2026-11-13：首次使用说明。默认插在自定义页第一位，用户按引导删掉后可以从
    // 「小部件添加 → 其它」再手动加回来（所以它必须留在目录里）。
    MineWidgetEntry("guide", "首次使用说明", "长按进入编辑", "其它", Icons.Rounded.TouchApp),
    // 2026-12-11 用户要求「新增一个首次使用说明的小部件，和现在已有的那个一样的显示逻辑。
    // 新的这个是让用户长按上方的 tab 栏可以呼出 tab 自定义」：
    // 与 guide 同分类、可删、默认插一次。
    // 2026-12-12 用户「直接一次性显示完整文案，不要做成长按才显示下一句。而且那个图标去掉，
    // 改成模拟那个 tab 栏的形状」—— 卡片改成自绘 tab 栏示意 + 一段完整文案。
    MineWidgetEntry("tab_guide", "标签栏说明", "长按上方标签栏自定义", "其它", Icons.Rounded.Tab),
    // ── 毛怪小镇（2026-11-13 新增分类）────────────────────────────────────────
    // 数据源：本地憨币流水/通讯录 + 网关（玩家、余额、家园）+ 服务器状态监控。
    MineWidgetEntry("town_player", "我的皮肤", "当前皮肤素材", "毛怪小镇", Icons.Rounded.Palette),
    MineWidgetEntry("town_coin", "憨币余额", "小镇通用货币", "毛怪小镇", Icons.Rounded.Payments),
    MineWidgetEntry("town_home", "家园传送", "传送点数量", "毛怪小镇", Icons.Rounded.Home),
    MineWidgetEntry("town_status", "服务器状态", "监控点在线情况", "毛怪小镇", Icons.Rounded.Dns),
    MineWidgetEntry("town_transfer", "最近憨币", "最近一笔转账", "毛怪小镇", Icons.Rounded.SwapHoriz),
    // 2026-11-14 用户口径「删掉快捷支付小部件」：原 town_contact「快捷交易」从目录移除，
    // 入口并到「憨币余额」卡（点余额直接进交易 tab），添加弹窗里不再出现
)

/**
 * 添加弹窗的分类顺序（2026-11-13 用户口径「『其它』分类排在最下面」）。
 *
 * 不直接用目录的书写顺序：目录里是「音频 → 名片 → 打赏 → 其它 → 毛怪小镇」，
 * groupBy 按首次出现排序会把毛怪小镇排到「其它」后面。未登记的分类排在已知分类之后、
 * 「其它」之前，免得以后新增分类忘了登记就掉到最下面。
 */
private val MineWidgetGroupOrder = listOf("音频", "名片", "打赏", "毛怪小镇")

/** 固定排在最后的分类名。 */
private const val MineWidgetLastGroup = "其它"

/** 添加弹窗用：按 [MineWidgetGroupOrder] +「其它」收尾排好的「分类 → 条目」列表。 */
internal fun mineWidgetGroupedCatalog(
    /** 动态条目（2026-12-15：用户新建的歌单）直接追加到目录后面，按 group 归组。 */
    extraEntries: List<MineWidgetEntry> = emptyList(),
    /**
     * 整条不进弹窗的 base id（2026-12-21）：设置「YH的深夜FM」屏蔽时传 `setOf("fm_favorites")`。
     * 过滤后若某个分类被清空，该分类也不会出现（避免一个空分类标题）。
     */
    excludeBaseIds: Set<String> = emptySet(),
): List<Pair<String, List<MineWidgetEntry>>> =
    (mineWidgetCatalog + extraEntries)
        .filter { it.id !in excludeBaseIds }
        .groupBy { it.group }
        .entries
        .sortedBy { (group, _) ->
            when (group) {
                MineWidgetLastGroup -> Int.MAX_VALUE
                else -> MineWidgetGroupOrder.indexOf(group)
                    .let { if (it >= 0) it else Int.MAX_VALUE - 1 }
            }
        }
        .map { it.key to it.value }

/**
 * 把用户歌单列表投影成「音频」分类下的目录条目（2026-12-15）。
 *
 * 歌单卡片的样式与「我的收藏」一致（`MineFavoritesWidgetCard`），所以图标也复用 Star。
 * 隐藏 tab 时调用方传空列表即可：用户口径「隐藏 tab 时小部件连底弹窗分类里不显示歌单小部件」。
 */
internal fun minePlaylistWidgetEntries(
    playlists: List<com.sennagiapp.mgaide.data.mine.MinePlaylist>,
): List<MineWidgetEntry> = playlists.map { playlist ->
    MineWidgetEntry(
        id = playlist.id,
        title = playlist.name,
        subtitle = tr("歌单", ja = "プレイリスト", en = "Playlist", hk = "歌單"),
        group = "音频",
        icon = Icons.Rounded.Star,
    )
}
