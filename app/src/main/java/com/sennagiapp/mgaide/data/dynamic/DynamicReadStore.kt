package com.sennagiapp.mgaide.data.dynamic

import android.content.Context
import android.content.SharedPreferences
import com.sennagiapp.mgaide.data.local.PrefsFiles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 动态页的「已读 / 未读」状态（2026-12-14 用户要求）。
 *
 * 口径：
 * - **首次使用不计数**，只提醒一次「有新动态时底栏会显示数量」；
 * - 看过一次动态页后开始记录，之后打开应用时若首屏出现了没见过的帖子，
 *   底栏「动态」项显示对应数量；
 * - 进入动态页即视为全部看过，数量清零。
 */
object DynamicReadStore {

    private const val KEY_SEEN_IDS = "seen_ids"
    private const val KEY_GUIDE_SHOWN = "guide_shown"

    /** 最多记住最近这么多个帖子 id，防止集合无限增长。 */
    private const val MAX_SEEN = 400

    private lateinit var prefs: SharedPreferences

    private val _unreadCount = MutableStateFlow(0)
    /** 底栏「动态」项要显示的数量，0 = 不显示。 */
    val unreadCount: StateFlow<Int> get() = _unreadCount

    private val _guideShown = MutableStateFlow(true)
    /** 是否已展示过首次使用提醒。 */
    val guideShown: StateFlow<Boolean> get() = _guideShown

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PrefsFiles.DynamicRead, Context.MODE_PRIVATE)
        _guideShown.value = prefs.getBoolean(KEY_GUIDE_SHOWN, false)
    }

    /** 是否已经看过动态页（看过之后才会计数）。 */
    fun hasEverSeen(): Boolean = prefs.getStringSet(KEY_SEEN_IDS, null)?.isNotEmpty() == true

    /**
     * 动态页首屏加载完成时调用。
     *
     * ⚠️ 从未看过动态页时不建立基线：首页 pager 会预组合动态页并触发首屏请求，
     * 那一刻用户并没有在看。只有用户真正进过一次动态页（[markAllRead]）才开始计数。
     *
     * @return 当前未读数量（未看过时不计数，返回 0）
     */
    fun onFirstPageLoaded(items: List<HanserDynamic.DynamicItem>): Int {
        val seen = prefs.getStringSet(KEY_SEEN_IDS, null).orEmpty()
        if (seen.isEmpty()) {
            _unreadCount.value = 0
            return 0
        }
        val unread = items.asSequence().map { it.id }.filter { it.isNotBlank() }.count { it !in seen }
        _unreadCount.value = unread
        return unread
    }

    /**
     * 用户正在看动态页时，首屏加载完成调用：这一屏全部记为已读，未读数清零。
     *
     * 只并入、不清空 —— 进入页面那一刻列表可能还是空的，不能因此丢掉旧基线。
     */
    fun markAllRead(items: List<HanserDynamic.DynamicItem>) {
        persistSeen(items.asSequence().map { it.id }.filter { it.isNotBlank() }.toList())
        _unreadCount.value = 0
    }

    /** 用户看过首次提醒（点按钮或直接关掉都算）。 */
    fun markGuideShown() {
        prefs.edit().putBoolean(KEY_GUIDE_SHOWN, true).apply()
        _guideShown.value = true
    }

    private fun persistSeen(ids: List<String>) {
        if (ids.isEmpty()) return
        val merged = LinkedHashSet(prefs.getStringSet(KEY_SEEN_IDS, null).orEmpty())
        merged.addAll(ids)
        // SharedPreferences 的 StringSet 不保证顺序，无法精确「保留最近 N 个」；
        // 超限时退回只记本次这一屏 —— 足够判断「首屏里哪些是没见过的」。
        val trimmed = if (merged.size > MAX_SEEN) ids.toSet() else merged.toSet()
        prefs.edit().putStringSet(KEY_SEEN_IDS, trimmed).apply()
    }
}
