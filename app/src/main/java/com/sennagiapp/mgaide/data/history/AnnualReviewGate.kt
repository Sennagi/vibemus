package com.sennagiapp.mgaide.data.history

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 年度总结的「门槛」状态（2026-12-06 用户「年度总结要用户打开时就进入」）。
 *
 * 全部落在独立 prefs 里（不随登出清除）：
 * - **已完整观看的年份**：只有把放映翻到最后一页、点了「继续使用」才算看完；
 *   中途 ✕ 退出不算，下次启动还会再进来。看完进入主页后记录，当年不再自动弹。
 * - **今年的启动次数**：进程每次冷启动 +1（热启动回前台不计——用户感知里的
 *   「打开一次」就是重新打开 App）。
 * - **开放时间**（2026-12-18 用户「年度总结到 2027 年 1 月 1 日的 00:00 之后用户
 *   启动才显示。包括账号页里的入口也是」）：[isOpen] 在本地时间 2027-01-01 00:00
 *   之后才为 true，启动直进与账号页入口都以它为前提，开放前一概不出现。
 *
 * 长按账号页的年度总结入口可以清除观看记录，下次启动再观看一遍。
 */
object AnnualReviewGate {

    private const val PREFS = "mgaide_annual_review"
    private const val KEY_WATCHED_YEAR = "watched_year"
    private const val KEY_LAUNCH_PREFIX = "launches_"

    /** 本届年度总结的报告年份（2027 年 1 月打开时回顾的仍是这一年）。 */
    const val REPORT_YEAR = 2026

    /** 开放时间：2027 年 1 月 1 日 00:00（本地时区）。 */
    private val OPEN_AT: LocalDateTime = LocalDateTime.of(2027, 1, 1, 0, 0)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 今年启动次数（进程冷启动累计，按年分桶）。 */
    fun launchCount(context: Context, year: Int): Int =
        runCatching { prefs(context).getInt(KEY_LAUNCH_PREFIX + year, 0) }.getOrDefault(0)

    /** 应用冷启动 +1（[MGAideApplication.onCreate] 调用，按年分桶）。 */
    fun recordLaunch(context: Context, year: Int = LocalDate.now().year) {
        runCatching {
            prefs(context).edit()
                .putInt(KEY_LAUNCH_PREFIX + year, launchCount(context, year) + 1)
                .apply()
        }
    }

    /** 已完整观看的年份；0 = 从未看完过。 */
    fun watchedYear(context: Context): Int =
        runCatching { prefs(context).getInt(KEY_WATCHED_YEAR, 0) }.getOrDefault(0)

    /**
     * 年度总结是否已开放：本地时间到 [OPEN_AT]（2027-01-01 00:00）之后才为 true。
     * 启动直进与账号页入口都以它为前提。
     */
    fun isOpen(now: LocalDateTime = LocalDateTime.now()): Boolean = !now.isBefore(OPEN_AT)

    /**
     * 是否该在启动时直接进入年度总结。
     *
     * 判据绑定到报告年份 [REPORT_YEAR] 而不是当前自然年：这份报告回顾的是 2026 年，
     * 2027 年 1 月打开时看的仍是它。若按 `watchedYear != now.year` 判，2027 年整年
     * 每次启动都会再弹一遍（watchedYear 停在 2026，永远不等于 2027）。
     */
    fun shouldOpenOnLaunch(context: Context, now: LocalDateTime = LocalDateTime.now()): Boolean =
        isOpen(now) && watchedYear(context) != REPORT_YEAR

    /** 翻完全部页、点了「继续使用」才算看完（记下年份）。 */
    fun markWatched(context: Context, year: Int) {
        runCatching { prefs(context).edit().putInt(KEY_WATCHED_YEAR, year).apply() }
    }

    /** 清除观看记录（账号页长按入口），下次启动重新放映。启动计数保留。 */
    fun clearWatched(context: Context) {
        runCatching { prefs(context).edit().remove(KEY_WATCHED_YEAR).apply() }
    }
}
