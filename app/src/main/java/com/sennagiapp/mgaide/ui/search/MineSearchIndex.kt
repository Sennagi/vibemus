package com.sennagiapp.mgaide.ui.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.sennagiapp.mgaide.nav.Route

/**
 * 全局搜索里的「我的页」功能入口条目。
 *
 * 收录我的页顶部所有可交互入口：账号、名片、交换、打赏、设置、同步、编辑等。
 * 对于没有独立 Route 的入口（居住/留言编辑、名片交换），统一跳转到账号/设置页，
 * 用户到对应页面后手动触发即可。
 */
data class MineSearchEntry(
    val id: String,
    val title: String,
    /** 展示用路径，如「我的 · 账号」。 */
    val path: String,
    /** 额外搜索关键词（别名、相关词），不参与展示。 */
    val keywords: List<String> = emptyList(),
    val icon: ImageVector,
    val iconBg: Color,
    val route: Route,
)

val MineSearchEntries: List<MineSearchEntry> = listOf(
    MineSearchEntry(
        id = "account",
        title = "账号设置",
        path = "我的 · 账号",
        keywords = listOf("账号", "登录", "退出", "用户信息", "profile"),
        icon = Icons.AutoMirrored.Rounded.Logout,
        iconBg = Color(0xFFE3F2FD),
        route = Route.SettingsAccount,
    ),
    MineSearchEntry(
        id = "card_style",
        title = "个性名片",
        path = "我的 · 名片",
        keywords = listOf("名片", "卡面", "样式", "个性", "card"),
        icon = Icons.Rounded.Edit,
        iconBg = Color(0xFFF3E5F5),
        route = Route.CardStyle,
    ),
    MineSearchEntry(
        id = "exchange_history",
        title = "交换记录",
        path = "我的 · 名片",
        keywords = listOf("交换", "记录", "历史", "名片交换"),
        icon = Icons.Rounded.ViewList,
        iconBg = Color(0xFFE8F5E9),
        route = Route.ExchangeHistory,
    ),
    MineSearchEntry(
        id = "exchange_sheet",
        title = "名片交换",
        path = "我的 · 名片",
        keywords = listOf("名片交换", "换名片", "NFC", "附近"),
        icon = Icons.Rounded.Contactless,
        iconBg = Color(0xFFFFF3E0),
        route = Route.SettingsAccount,
    ),
    MineSearchEntry(
        id = "residence",
        title = "居住",
        path = "我的 · 信息",
        keywords = listOf("居住", "城市", "地址", "所在地"),
        icon = Icons.Rounded.LocationOn,
        iconBg = Color(0xFFE0F7FA),
        route = Route.SettingsAccount,
    ),
    MineSearchEntry(
        id = "message",
        title = "留言",
        path = "我的 · 信息",
        keywords = listOf("留言", "签名", "个性签名", "message"),
        icon = Icons.Rounded.Forum,
        iconBg = Color(0xFFF1F8E9),
        route = Route.SettingsAccount,
    ),
    MineSearchEntry(
        id = "donate",
        title = "我的打赏",
        path = "我的 · 捐赠榜",
        keywords = listOf("打赏", "捐赠", "赞助", "donate"),
        icon = Icons.Rounded.CardGiftcard,
        iconBg = Color(0xFFFFF8E1),
        route = Route.Donate,
    ),
    MineSearchEntry(
        id = "quiz",
        title = "使用常识测试",
        path = "我的 · 入口",
        keywords = listOf("测试", "常识", "答题", "quiz"),
        icon = Icons.AutoMirrored.Rounded.HelpOutline,
        iconBg = Color(0xFFE8EAF6),
        route = Route.Quiz,
    ),
    MineSearchEntry(
        id = "sync",
        title = "数据同步",
        path = "我的 · 设置",
        keywords = listOf("同步", "云同步", "webdav", "局域网"),
        icon = Icons.Rounded.Sync,
        iconBg = Color(0xFFECEFF1),
        route = Route.Settings,
    ),
    MineSearchEntry(
        id = "settings",
        title = "应用设置",
        path = "我的 · 设置",
        keywords = listOf("设置", "通用", "主题", "权限", "更新", "关于"),
        icon = Icons.Rounded.Settings,
        iconBg = Color(0xFFFFE0E6),
        route = Route.Settings,
    ),
)

fun searchMineEntries(query: String, limit: Int = 8): List<MineSearchEntry> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()

    val scored = ArrayList<Pair<MineSearchEntry, Int>>()
    for (entry in MineSearchEntries) {
        val title = entry.title.lowercase()
        val score = when {
            title == q -> 0
            title.startsWith(q) -> 1
            title.contains(q) -> 2
            entry.keywords.any { it.lowercase().startsWith(q) } -> 3
            entry.keywords.any { it.lowercase().contains(q) } -> 4
            entry.path.lowercase().contains(q) -> 5
            else -> -1
        }
        if (score >= 0) scored.add(entry to score)
    }
    return scored.sortedBy { it.second }.take(limit).map { it.first }
}
