package com.sennagiapp.mgaide.data.mine

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles

// ── 「我的」页小部件顺序（长按拖动重排，2026-11-10 用户口径）──────────────────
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

/**
 * 保存某个小部件网格的顺序。
 *
 * [touchLayoutUpdatedAt] = false 用于同步导入回写：导入不是「本机用户改动」，
 * 不能把布局时间戳刷成 now，否则会把别的设备刚改过的布局判成旧的（LWW 反转）。
 */
fun saveMineWidgetOrder(
    context: Context,
    key: String,
    order: List<Int>,
    touchLayoutUpdatedAt: Boolean = true,
) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineWidgetOrderPrefix + key, order.joinToString(",")).apply()
    if (touchLayoutUpdatedAt) touchMineWidgetLayoutUpdatedAt(context)
}

// ── 「我的」页自定义小部件（添加到组件，2026-11-11 用户口径）────────────────────
private const val KeyMineCustomWidgets = "mine_custom_widgets"

/** 读取「我的」页已添加的自定义小部件 id（按添加顺序）。 */
fun loadMineCustomWidgets(context: Context): List<String> =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineCustomWidgets, null)
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()

/** 保存「我的」页已添加的自定义小部件 id。 */
fun saveMineCustomWidgets(context: Context, ids: List<String>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineCustomWidgets, ids.joinToString(",")).apply()
}

// ── 四个 tab 的小部件清单（2026-11-12：编辑态四页统一用同一份逻辑）───────────────
private const val KeyMineTabWidgetsPrefix = "mine_tab_widgets_"

/** 读取某个 tab 的小部件 id 列表；没存过时用默认清单。 */
fun loadMineTabWidgets(context: Context, tab: String, defaults: List<String>): List<String> {
    val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineTabWidgetsPrefix + tab, null) ?: return defaults
    return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

/**
 * 保存某个 tab 的小部件 id 列表（添加/移除后）。
 *
 * [touchLayoutUpdatedAt] = false 用于**内置补位**这类不是用户操作的回写（新手引导/使用常识
 * 首次插入）：否则重装后的自动补位会把布局时间戳刷成"刚刚"，同步时反而盖掉云端那份
 * 用户自己摆过的布局。
 */
fun saveMineTabWidgets(
    context: Context,
    tab: String,
    ids: List<String>,
    touchLayoutUpdatedAt: Boolean = true,
) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineTabWidgetsPrefix + tab, ids.joinToString(",")).apply()
    if (touchLayoutUpdatedAt) touchMineWidgetLayoutUpdatedAt(context)
}

// ── 小部件布局的同步元数据（2026-11-13 WebDAV 云同步前置）───────────────────────
// 布局本体就是上面两段（每个 tab 的 id 清单 + 每个 tab 的顺序），这里只额外记一个
// 「最后一次本地改动时间」和「最后写它的设备」：同步合并用 LWW（时间新的那份为准），
// 带上设备 id 才能解释「这份布局是谁摆的」。
private const val KeyMineWidgetLayoutUpdatedAt = "mine_widget_layout_updated_at"
private const val KeyMineWidgetLayoutDeviceId = "mine_widget_layout_device_id"

/** 小部件布局最后一次本地改动时间（0 = 从没改过）。 */
fun loadMineWidgetLayoutUpdatedAt(context: Context): Long =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getLong(KeyMineWidgetLayoutUpdatedAt, 0L)

/**
 * 标记布局被本地改过（写入时间 + 设备 id）。
 *
 * 由 [saveMineTabWidgets] / [saveMineWidgetOrder] 自动调用 —— 每次增删/排序都会走到那里，
 * 这样「谁最后动过布局」不需要调用方逐个补记。
 */
fun touchMineWidgetLayoutUpdatedAt(context: Context, at: Long = System.currentTimeMillis()) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putLong(KeyMineWidgetLayoutUpdatedAt, at)
        .putString(KeyMineWidgetLayoutDeviceId, com.sennagiapp.mgaide.data.sync.DeviceIdentity.snapshot(context).id)
        .apply()
}

/** 最后写这份布局的设备 id（空 = 未知）。 */
fun loadMineWidgetLayoutDeviceId(context: Context): String =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineWidgetLayoutDeviceId, null).orEmpty()
