package com.sennagiapp.mgaide.data.mine

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles

// ── 「我的」页小部件顺序（长按拖动重排，与 MGAide `MineWidgetLayoutPrefs.kt` 同实现，去掉云同步元数据）──
private const val KeyMineWidgetOrderPrefix = "mine_widget_order:"

/** 读取某个小部件网格保存的顺序（slot -> 原始 cell 下标）；非法/长度不符返回 null（走默认顺序）。 */
fun loadMineWidgetOrder(context: Context, key: String, count: Int): List<Int>? {
    val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineWidgetOrderPrefix + key, null) ?: return null
    val list = raw.split(',').mapNotNull { it.trim().toIntOrNull() }
    if (list.size != count) return null
    if (list.toSet() != (0 until count).toSet()) return null
    return list
}

/** 保存某个小部件网格的顺序。 */
fun saveMineWidgetOrder(context: Context, key: String, order: List<Int>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineWidgetOrderPrefix + key, order.joinToString(",")).apply()
}

// ── 各 tab 的小部件清单 ──────────────────────────────────────────────────────
private const val KeyMineTabWidgetsPrefix = "mine_tab_widgets_"

/** 读取某个 tab 的小部件 id 列表；没存过时用默认清单。 */
fun loadMineTabWidgets(context: Context, tab: String, defaults: List<String>): List<String> {
    val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineTabWidgetsPrefix + tab, null) ?: return defaults
    return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

/** 保存某个 tab 的小部件 id 列表（添加/移除后）。 */
fun saveMineTabWidgets(context: Context, tab: String, ids: List<String>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineTabWidgetsPrefix + tab, ids.joinToString(",")).apply()
}
