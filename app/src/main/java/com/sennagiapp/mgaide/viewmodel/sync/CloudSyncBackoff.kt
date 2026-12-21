package com.sennagiapp.mgaide.viewmodel.sync

import android.content.SharedPreferences

/**
 * 云端同步的「待推送队列 + 指数退避」（2026-12-08）。
 *
 * ## 解决什么
 *
 * 旧实现只有一个 1.5s 防抖 job：本机一改动就 `scheduleCloudSync()`，跑一次
 * `runCloudSync()` 就完事。网络失败（地铁、弱 Wi-Fi、服务端重启）时：
 * - 改动留在本机，但**没人记得它还欠推**；
 * - 下次同步靠「进某个页面」或用户手动点，可能隔好几天；
 * - 期间进程被杀，欠推的事实一起消失。
 *
 * 现在把「欠推」这件事显式记到 prefs 里（`cloud_pending_dirty`），
 * 推送成功才清；失败按 1s → 2s → 4s …… 封顶 5min 退避重排。
 * 因为落在 prefs，冷启动也能续上（见 [MusicSyncCoordinator.startBackendObserver]）。
 *
 * ## 为什么不用 WorkManager 的 retry
 *
 * WorkManager 的退避只对 Worker 生效，而这里的同步由「本机改动」驱动、
 * 在 ViewModel 的作用域里跑，不是 Worker。两者的退避语义要分开，
 * 否则会出现「Worker 说我该重试了，但 ViewModel 那次失败没人管」。
 */
internal object CloudSyncBackoff {

    private const val PREF_PENDING = "cloud_pending_dirty"
    private const val PREF_PENDING_AT = "cloud_pending_at"
    private const val PREF_FAIL_COUNT = "cloud_retry_count"
    private const val PREF_NEXT_AT = "cloud_next_retry_at"

    /** 首次重试等待。 */
    const val BASE_DELAY_MS = 1_000L

    /** 退避上限。再慢就不如等用户自己点同步了。 */
    const val MAX_DELAY_MS = 5 * 60 * 1000L

    /**
     * 第 [attempt] 次失败后的等待时长（0 起算）。
     *
     * 1s / 2s / 4s / 8s / …… 到 5min 封顶。纯指数、不加抖动：
     * 本应用同时在线设备通常 ≤ 3 台，抖动带来的收益不抵它让行为变得不可预测
     * （用户手动点同步时会看到「有时立刻重试、有时等很久」）。
     */
    fun delayFor(attempt: Int): Long {
        val shift = attempt.coerceIn(0, 20)
        // 用 Long 移位防止大 attempt 溢出成负数
        val base = BASE_DELAY_MS shl shift
        return if (base <= 0L || base > MAX_DELAY_MS) MAX_DELAY_MS else base
    }

    /** 本机有改动尚未推送成功。 */
    fun markDirty(prefs: SharedPreferences, now: Long = System.currentTimeMillis()) {
        val edit = prefs.edit().putBoolean(PREF_PENDING, true)
        // 只记首次变脏的时刻，后续重复调用不覆盖 —— 用于诊断「欠推多久了」
        if (!prefs.getBoolean(PREF_PENDING, false) || prefs.getLong(PREF_PENDING_AT, 0L) <= 0L) {
            edit.putLong(PREF_PENDING_AT, now)
        }
        edit.apply()
    }

    fun isPending(prefs: SharedPreferences): Boolean = prefs.getBoolean(PREF_PENDING, false)

    fun pendingSince(prefs: SharedPreferences): Long = prefs.getLong(PREF_PENDING_AT, 0L)

    fun retryCount(prefs: SharedPreferences): Int = prefs.getInt(PREF_FAIL_COUNT, 0)

    fun nextRetryAt(prefs: SharedPreferences): Long = prefs.getLong(PREF_NEXT_AT, 0L)

    /**
     * 距下次允许重试还有多久；[now] 已过退避期则返回 0。
     *
     * 调度方用它来「抬高」自己的延时：本机持续改动不断触发 1.5s 防抖时，
     * 不能因此绕过退避把失败请求打成 1.5s 一轮。
     */
    fun delayUntilAllowed(prefs: SharedPreferences, now: Long = System.currentTimeMillis()): Long {
        val next = nextRetryAt(prefs)
        if (next <= now) return 0L
        return next - now
    }

    /** 推送成功：欠推状态清零，退避计数归零。 */
    fun recordSuccess(prefs: SharedPreferences) {
        prefs.edit()
            .remove(PREF_PENDING)
            .remove(PREF_PENDING_AT)
            .remove(PREF_FAIL_COUNT)
            .remove(PREF_NEXT_AT)
            .apply()
    }

    /**
     * 本次同步失败：计数 +1，写下下次允许重试的时刻，返回应等待的毫秒数。
     *
     * 失败**不清** pending —— 本机的改动确实还没进云端。
     */
    fun recordFailure(
        prefs: SharedPreferences,
        now: Long = System.currentTimeMillis(),
    ): Long {
        val attempt = retryCount(prefs)
        val delay = delayFor(attempt)
        prefs.edit()
            .putInt(PREF_FAIL_COUNT, (attempt + 1).coerceAtMost(30))
            .putLong(PREF_NEXT_AT, now + delay)
            .apply()
        return delay
    }

    /**
     * 本轮没有东西要推（本机与云端已一致）。
     *
     * 与 [recordSuccess] 的区别：不改退避计数。场景是「改动被合并逻辑消化掉了」
     * ——比如本机的收藏增删最终判定为与云端等价——此时清 pending 是对的，
     * 但之前那几次网络失败的历史不该被抹掉，否则会掩盖真实的连接问题。
     */
    fun clearPending(prefs: SharedPreferences) {
        prefs.edit()
            .remove(PREF_PENDING)
            .remove(PREF_PENDING_AT)
            .apply()
    }
}
