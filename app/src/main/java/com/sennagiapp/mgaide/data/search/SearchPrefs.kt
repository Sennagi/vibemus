package com.sennagiapp.mgaide.data.search

import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 搜索页本机偏好：搜索历史（最近提交/使用的查询词，去重、最近优先、最多 [MaxHistory] 条）。
 * 照抄 MGAide `SearchPrefs`，去掉 VibeMus 没有的「搜索范围开关」。
 * 与其它本机偏好同口径：SharedPreferences + JSON，只存本机（搜索词属于隐私数据）。
 */
object SearchPrefs {

    private const val PREFS = "search_prefs"
    private const val KEY_HISTORY = "search_history"

    const val MaxHistory = 12

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun history(context: Context): List<String> = runCatching {
        val raw = prefs(context).getString(KEY_HISTORY, null) ?: return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        AppJson.gson.fromJson<List<String>>(raw, type).orEmpty()
    }.getOrDefault(emptyList())

    /** 提交搜索时调用：新词置顶、忽略大小写去重、超过上限截断。空词直接原样返回。 */
    fun record(context: Context, query: String): List<String> {
        val text = query.trim()
        if (text.isEmpty()) return history(context)
        val next = buildList {
            add(text)
            history(context).forEach { old ->
                if (!old.equals(text, ignoreCase = true) && size < MaxHistory) add(old)
            }
        }
        prefs(context).edit().putString(KEY_HISTORY, AppJson.gson.toJson(next)).apply()
        return next
    }

    /** 删除单条历史（长按胶囊→变红→再点一下）。 */
    fun remove(context: Context, query: String): List<String> {
        val next = history(context).filterNot { it.equals(query.trim(), ignoreCase = true) }
        prefs(context).edit().putString(KEY_HISTORY, AppJson.gson.toJson(next)).apply()
        return next
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_HISTORY).apply()
    }
}
