package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.data.model.MarketResourceItem
import com.sennagiapp.mgaide.ui.components.stickyGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MarketCategoryScreen(title: String, items: List<MarketResourceItem>, onBack: () -> Unit) {
    // Sort items by date descending
    val sortedItems = remember(items) {
        val dateFormat = SimpleDateFormat("yyyy-M-d", Locale.getDefault())
        items.sortedByDescending { item ->
            try {
                // Try parsing full date
                dateFormat.parse(item.date)?.time ?: 0L
            } catch (e: Exception) {
                0L
            }
        }
    }

    // 路由参数 title 就是市场条目的 type 原值，判断保持中文；显示时经 marketCategoryLabel 转译
    val isBeauty = title == "美化"
    val beautyTabs = remember { listOf("电脑", "手机", "表环", "其他") }
    fun resolveBeautyCategory(item: MarketResourceItem): String {
        val tags = item.tags.map { it.trim() }.filter { it.isNotEmpty() }
        fun has(category: String): Boolean = tags.any { it.contains(category) }
        return when {
            has("电脑") -> "电脑"
            has("手机") -> "手机"
            has("表环") -> "表环"
            else -> "其他"
        }
    }
    val initialBeautyIndex = remember(sortedItems) {
        val categories = sortedItems.asSequence().map(::resolveBeautyCategory).toSet()
        beautyTabs.indexOfFirst { it in categories }.takeIf { it >= 0 } ?: 0
    }
    var beautySelectedIndex by rememberSaveable(isBeauty) { mutableIntStateOf(initialBeautyIndex) }
    val beautySelectedTitle = beautyTabs.getOrNull(beautySelectedIndex) ?: beautyTabs.first()
    val displayItems = remember(sortedItems, isBeauty, beautySelectedTitle) {
        if (!isBeauty) {
            sortedItems
        } else {
            sortedItems.filter { resolveBeautyCategory(it) == beautySelectedTitle }
        }
    }

    // 本页采样背板：与厦门页同款（顶栏 tab 与内容共用同一块）
    val pageBaseColorMk = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface
    val pageBackdropMk = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop(backgroundColor = pageBaseColorMk)
    MgListPage(
        title = marketCategoryLabel(title),
        showLargeTitle = true,
        onBack = onBack,
        backdropOverride = pageBackdropMk,
        // 2026-11-27 用户口径「移进顶栏，常驻不吸顶」：
        // 吸顶 tab 在列表内部拿不到真实背板（采到的是纯色兜底 → 实色，做不出磨砂）。
        // 移进顶栏槽位后与内容 Box 是兄弟节点，能采到真实内容 —— 与厦门页同一结构，
        // 磨砂才看得见。代价是 tab 常驻标题下方，不再随滚动吸顶（用户已确认接受）。
        topBarBottomContent = if (isBeauty) {
            {
                // 与毛怪雷达页结构完全一致：padding 在外层 Box，tab 只 fillMaxWidth()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding),
                ) {
                    com.sennagiapp.mgaide.ui.components.MgGlassTabRow(
                        tabs = beautyTabs.map { marketBeautyTabLabel(it) },
                        selectedIndex = beautySelectedIndex.coerceIn(0, beautyTabs.lastIndex),
                        onSelect = { beautySelectedIndex = it.coerceIn(0, beautyTabs.lastIndex) },
                        segmented = true,
                        // 顶栏槽位：可安全继承页面背板（与内容 Box 是兄弟）
                        usePageBackdrop = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else null,
    ) {

        items(displayItems) { item ->
            SmallResourceCard(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }
    }
}

/** 市场分类页标题：`type` 原值 → 显示文案。 */
private fun marketCategoryLabel(type: String): String = when (type) {
    "美化" -> tr("美化", ja = "カスタマイズ", en = "Customization", hk = "美化")
    "手机程序" -> tr("手机程序", ja = "スマホアプリ", en = "Apps", hk = "手機程式")
    else -> type
}

/** 美化子分类 tab。键保持中文（下面 `has("电脑")` 等判断依赖），渲染时现取译文。 */
private fun marketBeautyTabLabel(key: String): String = when (key) {
    "电脑" -> tr("电脑", ja = "PC", en = "Desktop", hk = "電腦")
    "手机" -> tr("手机", ja = "スマホ", en = "Phone", hk = "手機")
    "表环" -> tr("表环", ja = "ウェアラブル", en = "Wearables", hk = "錶環")
    "其他" -> tr("其他", ja = "その他", en = "Other", hk = "其他")
    else -> key
}
