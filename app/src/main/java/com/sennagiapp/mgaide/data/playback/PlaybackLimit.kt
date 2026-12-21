package com.sennagiapp.mgaide.data.playback

import android.content.Context
import android.content.SharedPreferences
import com.sennagiapp.mgaide.data.local.PrefsFiles
import java.time.LocalDate

/**
 * 未登录用户的每日播放限制（2026-12-16 用户口径：「未登录用户只允许一天播放三首歌，
 * 请你全局做好限制逻辑」）。
 *
 * 口径：
 *  - **未登录** = 毛怪俱乐部 App 账号未登录（`mg_auth` 里没有 `mg_profile`）。
 *  - **一天三首**：自然日（本地时区 `yyyy-MM-dd`）内最多起播 **3 首不同的歌**。
 *    同一首暂停/继续、重复点同一首不重复计数；第 4 首不同歌曲被拦下并置全局提示。
 *  - 计数按日期键存；跨天自动清零。
 *
 * 放在 data 层（纯逻辑 + prefs），不反向依赖 viewmodel / ui。核心判定抽成纯函数
 * [decide] 方便单测；[tryConsume] 只做读写。
 */
object PlaybackLimit {

    /** 每天可播放的不同歌曲数。 */
    const val MAX_SONGS_PER_DAY = 3

    private const val PREF_DATE_KEY = "play_limit_daily_date"
    private const val PREF_SONGS_KEY = "play_limit_daily_songs"
    private const val PREF_VISITOR_LOGIN_PROMPTED = "play_limit_visitor_prompted_date"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

    /** 是否已登录：毛怪俱乐部账号档案存在即已登录。 */
    fun isLoggedIn(context: Context): Boolean {
        val raw = context.applicationContext
            .getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
            .getString("mg_profile", null)
        return !raw.isNullOrBlank() && raw.trim() != "null"
    }

    /** 今天的自然日键（本地时区 `yyyy-MM-dd`）。 */
    fun dayKey(now: LocalDate = LocalDate.now()): String = now.toString()

    /** 一次起播判定的结果（纯数据，便于单测）。 */
    enum class Verdict { ALLOW_LOGGED_IN, ALLOW_SAME_DAY, ALLOW_CONSUME, DENY_LIMIT }

    /**
     * 纯判定：给定登录态、今天日期、今天已播集合；返回是否放行以及是否要新增计数。
     *
     * - 已登录 → [Verdict.ALLOW_LOGGED_IN]；
     * - 今天已播过同一首 → [Verdict.ALLOW_SAME_DAY]（不重复占额度）；
     * - 已满 [MAX_SONGS_PER_DAY] 首 → [Verdict.DENY_LIMIT]；
     * - 否则 → [Verdict.ALLOW_CONSUME]（要把它加进今天的集合）。
     */
    fun decide(
        loggedIn: Boolean,
        today: String,
        storedDate: String?,
        storedSongs: Set<String>,
        songKey: String,
    ): Verdict {
        if (loggedIn) return Verdict.ALLOW_LOGGED_IN
        val key = songKey.trim()
        val songs = if (storedDate == today) storedSongs else emptySet()
        if (key.isNotEmpty() && songs.contains(key)) return Verdict.ALLOW_SAME_DAY
        if (songs.size >= MAX_SONGS_PER_DAY) return Verdict.DENY_LIMIT
        return Verdict.ALLOW_CONSUME
    }

    private fun readSongs(raw: String?): Set<String> =
        raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /** 今日已播放的歌曲 key 集合（跨天返回空集）。 */
    fun playedSongsToday(context: Context, today: String = dayKey()): Set<String> {
        val p = prefs(context)
        if (p.getString(PREF_DATE_KEY, null) != today) return emptySet()
        return readSongs(p.getString(PREF_SONGS_KEY, null))
    }

    /** 今日已播放的不同歌曲数。 */
    fun playedCountToday(context: Context, today: String = dayKey()): Int =
        playedSongsToday(context, today).size

    /** 今日剩余可播歌曲数（已登录返回 [Int.MAX_VALUE]）。 */
    fun remainingToday(context: Context, today: String = dayKey()): Int {
        if (isLoggedIn(context)) return Int.MAX_VALUE
        return (MAX_SONGS_PER_DAY - playedCountToday(context, today)).coerceAtLeast(0)
    }

    /**
     * 起播前调用：尝试为 [songKey] 占用今天的额度。
     * @return true = 放行；false = 超额（已置 [limitReachedState] 提示弹窗）。
     */
    fun tryConsume(context: Context, songKey: String, today: String = dayKey()): Boolean {
        val p = prefs(context)
        val verdict = decide(
            loggedIn = isLoggedIn(context),
            today = today,
            storedDate = p.getString(PREF_DATE_KEY, null),
            storedSongs = readSongs(p.getString(PREF_SONGS_KEY, null)),
            songKey = songKey,
        )
        when (verdict) {
            Verdict.ALLOW_LOGGED_IN, Verdict.ALLOW_SAME_DAY -> return true
            Verdict.DENY_LIMIT -> {
                limitReachedState.value = true
                return false
            }
            Verdict.ALLOW_CONSUME -> {
                val songs = readSongs(p.getString(PREF_SONGS_KEY, null))
                    .let { if (p.getString(PREF_DATE_KEY, null) == today) it else emptySet() }
                    .toMutableSet()
                val key = songKey.trim()
                if (key.isNotEmpty()) songs.add(key)
                p.edit()
                    .putString(PREF_DATE_KEY, today)
                    .putString(PREF_SONGS_KEY, songs.joinToString("\n"))
                    .apply()
                return true
            }
        }
    }

    /** 是否应展示「试听已达上限」提示（Compose State，供根级弹窗订阅）。 */
    val limitReachedState = androidx.compose.runtime.mutableStateOf(false)

    /** 用户关掉提示弹窗或去登录后调用；登录成功后也会清。 */
    fun dismissLimitReached() {
        limitReachedState.value = false
    }

    fun clearLimitState() {
        limitReachedState.value = false
    }

    /** 游客今天是否还没提示过「未登录只能试听 3 首」。 */
    fun shouldShowVisitorPrompt(context: Context, today: String = dayKey()): Boolean {
        if (isLoggedIn(context)) return false
        return prefs(context).getString(PREF_VISITOR_LOGIN_PROMPTED, null) != today
    }

    fun markVisitorPromptShown(context: Context, today: String = dayKey()) {
        prefs(context).edit().putString(PREF_VISITOR_LOGIN_PROMPTED, today).apply()
    }
}
