package com.sennagiapp.mgaide.data.netease

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 网易云「听歌记录 / 听歌排行」上报。
 *
 * 匹配口径：**只认曲目自带的 [MusicItem.wyyLink]**，从链接里直接取 id，不再按标题搜。
 * 之前的搜索方案已经去掉 —— 搜出来的第一条经常是翻唱/伴奏/别的版本，人眼核对过
 * 500 多首之后，链接才是唯一可靠的对应关系。没有链接的曲目一律不报。
 *
 * 链接分两种：
 *  - 曲库（Quku）的歌曲链接 → song id，`type:"song"`，涨听歌排行；
 *  - 切片（mus zb.json）的播客节目链接（`/program?id=`）→ programId，开播发 listen +
 *    startplay 各一条，涨节目页的「播放次数」，不进歌曲排行。
 *
 * 计数口径与网易一致：歌曲单首播满 60 秒才算一首（上报取 61）；播客节目开播即报。
 * 每次有效播放各报一次，不再按「同一首当天只报一次」去重 —— 上报接口回 200
 * 并不代表服务端真记上了，按天去重会把「回 200 但没计入」的歌锁死一整天（2026-11-15
 * 真机实测发现）。每天最多 300 首（服务端也有同样的上限）。
 *
 * 播客发 listen + startplay 各一次、均不重试，且只在真正播放时发。2026-11-16 冷门节目
 * 逐条屏蔽对照：单发 listen=0、单发 startplay=+2、换 EAPI 通道同样 +2、页面加载不计数；
 * 官方网页播放器同样的序列也时而 +1 时而 +2，加几由服务端算，客户端无法控制。客户端能
 * 保证的是「一次播放只发一对、不重复发」。同账号短时间内重播不再计数是服务端去重
 *（官方行为），不是客户端问题。
 *
 * 只走直连上报（2026-11-16 用户口径「保留直连上报能力即可，UI 上把选择的列表去掉」）：
 * 官方网页版后台播放那条路实测不入账，已连同模式选择一起删除，代码里不再有开关。
 *
 * 注意：上报接口对任何请求都回 `{"code":200,"data":"success"}`，**200 不等于已计入**；
 * 真正的确认要回读「最近播放 / 听歌排行」，而且服务端有 10~30 分钟的延迟。
 */
class NetEaseReporter(context: Context) {

    companion object {
        private const val TAG = "NetEaseReporter"

        /**
         * 网易云计入听歌量的门槛：服务端判「播放**超过** 60 秒」才算一首，
         * 所以上报的秒数取 61（报 60 会被判成不足）。
         */
        private const val MIN_COUNTED_SEC = 61

        /** 每日上限 300 首。 */
        private const val DAILY_LIMIT = 300

        /** 一次采样间隔内的位置跳变超过这个值就不是"在听"，是 seek / 换曲。 */
        private const val MAX_STEP_MS = 2_000L

        /** 短链解析 / 上报失败的自行重试次数（进度循环会继续递采样）。 */
        private const val MAX_RETRY = 2

        private const val KEY_COUNTED = "counted"
        private const val KEY_LINK_IDS = "link_ids"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_LAST_SYNC_SONG = "last_sync_song"
        private const val KEY_LAST_ERROR = "last_error"

        private const val PREFS = "netease_sync"

        /** 登录态健康检查的最小间隔：上报失败时顺手查一次，别把失败风暴放大成请求风暴。 */
        private const val VERIFY_MIN_INTERVAL_MS = 60_000L
    }

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val lock = Any()

    /** 登录态健康检查的节流：一分钟内至多查一次，且同一时刻只跑一个。 */
    @Volatile
    private var lastVerifyAt = 0L
    @Volatile
    private var verifying = false

    private fun enterVerify(): Boolean = synchronized(lock) {
        val now = System.currentTimeMillis()
        if (verifying || now - lastVerifyAt < VERIFY_MIN_INTERVAL_MS) {
            false
        } else {
            verifying = true
            lastVerifyAt = now
            true
        }
    }

    private fun exitVerify() {
        synchronized(lock) { verifying = false }
    }

    /** 短链 → songId（解析一次就记住，含落盘）。 */
    private val linkIds = ConcurrentHashMap<String, Long>()

    /** 当日已上报的 `yyyyMMdd#songId`，只在内存里按天滚动。 */
    private val counted = HashSet<String>()

    private var countedDay: String = ""

    private var track: Track? = null

    private class Track(
        val key: String,
        val title: String,
        val link: String,
        /** 播客节目（`/program?id=`）：id 是节目 id，上报走 `dj/program/listen`。 */
        val dj: Boolean,
    ) {
        var songId: Long = 0L
        var playedMs: Long = 0L
        var lastPositionMs: Long = -1L
        var resolving: Boolean = false
        var resolveAttempts: Int = 0
        var listenReported: Boolean = false
        var startReported: Boolean = false
        var startAttempts: Int = 0
        var playReported: Boolean = false
        var playAttempts: Int = 0
    }

    private sealed interface Cmd {
        /** 短链还没解析出 songId。 */
        data class Resolve(val track: Track, val link: String) : Cmd

        /** 播客节目「收听」一下（涨节目页的播放次数），只在 dj 曲目上报。 */
        data class Listen(val programId: Long) : Cmd

        /** 报"开始播放"（只进最近播放）。 */
        data class StartPlay(val songId: Long, val track: Track) : Cmd

        /** 报"播完/切走"（涨听歌排行）。 */
        data class Play(
            val songId: Long,
            val seconds: Int,
            val end: String,
            val track: Track,
        ) : Cmd
    }

    init {
        prefs.getStringSet(KEY_LINK_IDS, emptySet())?.forEach { entry ->
            val link = entry.substringBefore('\t')
            val id = entry.substringAfter('\t', "").toLongOrNull() ?: 0L
            if (link.isNotBlank() && id > 0L) linkIds[link] = id
        }
        NeteaseClient.deviceId = prefs.getString(KEY_DEVICE_ID, null)
            ?: (1..16).map { "%02x".format((0..255).random()) }.joinToString("").also {
                prefs.edit().putString(KEY_DEVICE_ID, it).apply()
            }
        countedDay = today()
        prefs.getStringSet(KEY_COUNTED, emptySet())?.forEach { entry ->
            if (entry.startsWith("$countedDay#")) counted += entry
        }
        // 启动后查一次登录态：服务端作废 / Keystore 解不出来时不等到下次播放才提醒
        //（延迟 3 秒，等首页把失效通知收集器挂上）
        scope.launch {
            kotlinx.coroutines.delay(3_000)
            verifySession()
        }
    }

    // ── 进度采样入口 ──────────────────────────────────────────────────────

    /**
     * 播放进度回调（250ms 一次，主线程）。
     *
     * 这里只做记账与判定（纯内存），真正的网络请求都丢到 IO 线程，不拖慢进度循环。
     * 登录态 / 模式 / 当日已报集合都有内存缓存 —— 以前每 250ms 都要解一次 Keystore，
     * 这条循环是播放页最热的路径，不该做加密和读盘。
     */
    fun onPlaybackProgress(
        song: MusicItem?,
        positionMs: Long,
        durationMs: Long,
        isPlaying: Boolean,
    ) {
        val item = song ?: return
        val title = item.title?.trim().orEmpty()
        val link = item.wyyLink?.trim().orEmpty()
        if (title.isEmpty() && link.isEmpty()) return
        if (NeteaseAuth.session(appContext) == null) return

        // 同一首网易云歌的不同曲库条目（重复条目 / 短链与长链）按链接归到一起。
        // 播客节目链接单独识别：它的 id 是节目 id，不能当 songId 去解析短链。
        val programId = NeteaseClient.programIdFromLink(link)
        val dj = programId > 0L
        val key = if (link.isNotEmpty()) "w:$link" else "t:$title\u0000${item.artist?.trim().orEmpty()}"
        val knownId = when {
            dj -> programId
            link.isNotEmpty() -> songIdOf(link)
            else -> 0L
        }

        val commands = ArrayList<Cmd>(3)

        synchronized(lock) {
            var current = track
            if (current == null || current.key != key) {
                // 换曲：上一首按"用户切歌"结算
                current?.let { old -> settle(old, commands) }
                current = Track(key, title, link, dj).also {
                    it.songId = knownId
                    track = it
                    if (link.isEmpty()) Log.i(TAG, "跳过（曲目没有 wyyLink）：$title")
                    else Log.i(TAG, "新曲目 ${if (dj) "program" else "song"}=$knownId link=$link")
                }
            }

            val previous = current.lastPositionMs
            current.lastPositionMs = positionMs
            if (isPlaying && previous >= 0L && positionMs > previous) {
                val step = positionMs - previous
                // 只累加"在往下听"的那部分：seek / 换曲造成的大跳变不算播放时长
                if (step <= MAX_STEP_MS) current.playedMs += step
            }

            if (current.songId <= 0L) {
                if (current.link.isNotEmpty() && !current.resolving &&
                    current.resolveAttempts < MAX_RETRY + 1
                ) {
                    current.resolving = true
                    current.resolveAttempts += 1
                    commands += Cmd.Resolve(current, current.link)
                }
            } else if (current.dj) {
                // 播客按官方网页播放器口径发 listen + startplay，节目页「播放次数」只认
                // startplay；一次播放只发一对、都不重试。2026-11-16 冷门节目逐条对照：
                // 单发 listen=0、单发 startplay=+2、换 EAPI 通道也 +2、页面加载不计数，
                // 官方网页同样的序列也时而 +1 时而 +2 —— 加几由服务端算，客户端控制不了。
                //
                // 必须 isPlaying 才发：从后台恢复 / 冷启动回到上次进度时 isPlaying=false，
                // 以前这种没播的瞬间也会给暂停中的节目记一次收听。
                if (isPlaying) {
                    if (!current.listenReported) {
                        current.listenReported = true
                        commands += Cmd.Listen(current.songId)
                    }
                    if (!current.startReported) {
                        current.startReported = true
                        commands += Cmd.StartPlay(current.songId, current)
                    }
                }
            } else {
                if (!current.startReported) {
                    current.startReported = true
                    current.startAttempts += 1
                    commands += Cmd.StartPlay(current.songId, current)
                }
                val seconds = (current.playedMs / 1000L).toInt()
                if (!current.playReported && seconds >= MIN_COUNTED_SEC) {
                    current.playReported = true
                    if (dailyCount() >= DAILY_LIMIT) {
                        Log.w(TAG, "今日已报满 $DAILY_LIMIT 首，不再上报")
                    } else {
                        current.playAttempts += 1
                        commands += Cmd.Play(current.songId, seconds, "playend", current)
                    }
                }
            }
        }

        if (commands.isEmpty()) return
        scope.launch {
            val session = sessionWithFreshCookies() ?: return@launch
            commands.forEach { cmd ->
                when (cmd) {
                    is Cmd.Resolve -> resolveShort(session, cmd.track, cmd.link)
                    is Cmd.Listen -> reportListen(session, cmd.programId)
                    is Cmd.StartPlay -> reportStart(session, cmd.songId, cmd.track)
                    is Cmd.Play -> reportPlay(session, cmd.songId, cmd.seconds, cmd.end, cmd.track)
                }
            }
        }
    }

    /** 上一首离场结算：播够门槛就补一条 `play`（end=ui，用户切歌）。 */
    private fun settle(old: Track, commands: MutableList<Cmd>) {
        if (old.playReported) return
        old.playReported = true
        // 播客开播时就报过 listen，离场不再补任何记录
        if (old.dj) return
        val seconds = (old.playedMs / 1000L).toInt()
        if (old.songId <= 0L || seconds < MIN_COUNTED_SEC) return
        if (dailyCount() >= DAILY_LIMIT) return
        old.playAttempts += 1
        commands += Cmd.Play(old.songId, seconds, "ui", old)
    }

    // ── 上报 ──────────────────────────────────────────────────────────────

    /**
     * 读登录态，并把 Cookie 罐同步回存。
     *
     * 服务端在每次响应里都会补发 Cookie（NMTID / __csrf 之类），罐子只增不减；
     * 存回登录态是因为上报必须连整罐一起发，只塞 MUSIC_U 有可能被静默丢弃。
     */
    private fun sessionWithFreshCookies(): NeteaseSession? {
        val session = NeteaseAuth.session(appContext) ?: return null
        val jar = NeteaseClient.cookieJar()
        if (jar.isBlank() || jar == session.cookies) return session
        val merged = session.copy(cookies = jar)
        NeteaseAuth.save(appContext, merged)
        return merged
    }

    private fun songIdOf(link: String): Long =
        linkIds[link] ?: NeteaseClient.songIdFromLink(link).also { id ->
            if (id > 0L) rememberLink(link, id)
        }

    private fun rememberLink(link: String, id: Long) {
        linkIds[link] = id
        val entry = "$link\t$id"
        val set = prefs.getStringSet(KEY_LINK_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (set.add(entry)) prefs.edit().putStringSet(KEY_LINK_IDS, set).apply()
    }

    /** 短链（163cn.tv）走一次跳转解析；解析结果落盘，之后离线也能用。 */
    private suspend fun resolveShort(session: NeteaseSession, target: Track, link: String) {
        val id = NeteaseClient.resolveShareLinkSongId(link)
        if (id <= 0L) {
            synchronized(lock) { target.resolving = false }
            Log.i(TAG, "短链没解析出 songId：$link")
            return
        }
        rememberLink(link, id)
        val startId = synchronized(lock) {
            target.resolving = false
            if (track !== target) return@synchronized 0L
            target.songId = id
            if (target.startReported) return@synchronized 0L
            target.startReported = true
            target.startAttempts += 1
            id
        }
        if (startId <= 0L) return
        reportStart(session, startId, target)
    }

    /**
     * 播客只报一次 listen，失败了也不重试 —— 重试有可能把同一次播放记成两次，
     * 这一条请求宁缺毋滥（登录态问题由 [verifySession] 兜底）。
     */
    private suspend fun reportListen(session: NeteaseSession, programId: Long) {
        val ok = NeteaseClient.reportProgramListen(
            cookie = cookieHeader(session),
            csrf = session.csrf,
            programId = programId,
        )
        Log.i(TAG, "program/listen $programId -> $ok")
    }

    private suspend fun reportStart(session: NeteaseSession, songId: Long, target: Track) {
        val ok = NeteaseClient.reportStartPlay(
            cookie = cookieHeader(session),
            csrf = session.csrf,
            songId = songId,
            dj = target.dj,
        )
        Log.i(TAG, "startplay ${if (target.dj) "dj" else "song"} $songId -> $ok")
        if (ok) {
            markStatus(System.currentTimeMillis(), songId)
            return
        }
        synchronized(lock) {
            // 歌曲网络抖一下允许下一轮重试；播客只报一次，重试会重复计数
            if (!target.dj && track === target && target.startAttempts <= MAX_RETRY) {
                target.startReported = false
            }
        }
        markError("开始播放上报失败")
        verifySession()
    }

    private suspend fun reportPlay(
        session: NeteaseSession,
        songId: Long,
        seconds: Int,
        end: String,
        target: Track,
    ) {
        if (seconds < MIN_COUNTED_SEC) return
        val ok = NeteaseClient.reportPlay(
            cookie = cookieHeader(session),
            csrf = session.csrf,
            songId = songId,
            playedSeconds = seconds,
            end = end,
        )
        Log.i(TAG, "play song $songId ${seconds}s $end -> $ok")
        if (ok) {
            markCounted(songId)
            markStatus(System.currentTimeMillis(), songId)
            return
        }
        synchronized(lock) {
            if (track === target && target.playAttempts <= MAX_RETRY) target.playReported = false
        }
        markError("播放上报失败")
        verifySession()
    }

    /**
     * 登录态健康检查（启动时一次，上报失败时顺带一次）。
     *
     * 两种情况算「登录已失效」：
     *  - 盘上还有凭据密文，但 Keystore 解不出来（清锁屏 / 恢复出厂 / 换机）；
     *  - 服务端 `account/get` 明确回未登录（301 / -201 / 302）。
     * 判定失效后清登录态并发 [NeteaseLoginExpiredNotifier]，首页弹「以下登录已失效」。
     * 网络异常只当暂不可知，绝不清登录态。
     */
    private suspend fun verifySession() {
        val session = NeteaseAuth.session(appContext)
        if (session == null) {
            if (NeteaseAuth.hasStoredCredential(appContext)) {
                Log.w(TAG, "登录凭据解不出来（Keystore 失效），清登录态")
                NeteaseAuth.clear(appContext)
                NeteaseLoginExpiredNotifier.notifyExpired()
            }
            return
        }
        if (!enterVerify()) return
        try {
            when (NeteaseClient.fetchAccountState(cookieHeader(session))) {
                is NeteaseClient.AccountState.Ok -> Unit
                NeteaseClient.AccountState.Expired -> {
                    Log.w(TAG, "服务端判定登录已失效，清登录态")
                    NeteaseAuth.clear(appContext)
                    NeteaseLoginExpiredNotifier.notifyExpired()
                }
                NeteaseClient.AccountState.Error -> Log.i(TAG, "登录态检查网络异常，暂不动登录态")
            }
        } finally {
            exitVerify()
        }
    }

    /** 上报用的 Cookie 头：登录期那罐 + 兜底补上 MUSIC_U / __csrf。 */
    private fun cookieHeader(session: NeteaseSession): String {
        val parts = session.cookies.split(";").map { it.trim() }
            .filter { it.isNotEmpty() }.toMutableList()
        val names = parts.map { it.substringBefore('=') }.toSet()
        if (!names.contains("MUSIC_U")) parts += "MUSIC_U=${session.musicU}"
        if (!names.contains("__csrf")) parts += "__csrf=${session.csrf}"
        return parts.joinToString("; ")
    }

    // ── 当日去重 / 状态 ───────────────────────────────────────────────────

    private fun today(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun rollDayLocked() {
        val day = today()
        if (day == countedDay) return
        countedDay = day
        counted.clear()
        prefs.getStringSet(KEY_COUNTED, emptySet())?.forEach { entry ->
            if (entry.startsWith("$day#")) counted += entry
        }
    }

    private fun markCounted(songId: Long) {
        synchronized(lock) {
            rollDayLocked()
            val entry = "$countedDay#$songId"
            if (counted.add(entry)) {
                // 只留当天的，隔天自动清空
                prefs.edit().putStringSet(KEY_COUNTED, counted.toSet()).apply()
            }
        }
    }

    private fun dailyCount(): Int {
        rollDayLocked()
        return counted.size
    }

    private fun markStatus(lastSyncAt: Long, song: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SYNC_AT, lastSyncAt)
            .putLong(KEY_LAST_SYNC_SONG, song)
            .remove(KEY_LAST_ERROR)
            .apply()
    }

    private fun markError(message: String) {
        prefs.edit().putString(KEY_LAST_ERROR, message).apply()
    }

    fun lastSyncAt(): Long = prefs.getLong(KEY_LAST_SYNC_AT, 0L)

    fun lastSyncSong(): Long = prefs.getLong(KEY_LAST_SYNC_SONG, 0L)

    fun lastError(): String = prefs.getString(KEY_LAST_ERROR, null).orEmpty()
}
