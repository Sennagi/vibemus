package com.sennagiapp.mgaide.viewmodel.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.local.PrefsFiles
import java.util.concurrent.TimeUnit

/**
 * 后台周期同步（2026-12-08）。
 *
 * ## 解决什么
 *
 * 官方同步原本只有「本机改动 → 1.5s 防抖」和「手动点同步」两个触发点。
 * App 不在前台时，另一台设备改的东西本机永远不知道 —— 用户第二天打开 App
 * 才发现收藏/历史过期，而「打开 App」本身并不触发同步（只有账号态变化才触发）。
 *
 * ## 为什么是 15 分钟
 *
 * WorkManager 对 `PeriodicWorkRequest` 的最小周期硬限制就是 15 分钟，
 * 写更小的值会被系统静默抬到 15 分钟。而且这本来就是「兜底轮询」，
 * 主路径仍然是改动即推 —— 15 分钟足够，也不至于把待机功耗拉起来。
 *
 * ## 「仅 WiFi」开关
 *
 * 用户口径里的「仅 WiFi」直接落到 [NetworkType.UNMETERED]：
 * 同步载荷可能几 MB（完整听歌明细），走移动数据容易被用户视为偷流量。
 * 关掉「仅 WiFi」时用 [NetworkType.CONNECTED]。
 *
 * ⚠️ 约束只影响**这个 Worker**。用户手动点同步、或前台改东西触发的同步
 * 不受此约束 —— 那是用户明确要求的动作，不该被他自己的省流量设置拦下。
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MGAideApplication ?: return Result.success()
        val prefs = app.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE)

        // 开关在排队后被用户关掉：直接放弃，别偷偷同步
        if (!readSyncEnabled(prefs)) {
            android.util.Log.i("MgaideSync", "后台同步跳过: 用户已关闭同步")
            return Result.success()
        }

        val vm = app.sharedMusicViewModel
        vm.requestSyncNow()

        // 这里不 await 同步结果：requestSyncNow 把活交给 ViewModel 作用域，
        // 而 Worker 的 doWork 返回后进程随时可能被回收。
        // 真正的重试语义在 CloudSyncBackoff（prefs 里的 pending 标记）——
        // 下一轮周期任务或下次本机改动都会把它续上，不需要 WorkManager 的 Result.retry。
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "mgaide_cloud_sync_periodic"

        /** WorkManager 硬下限。写更小会被系统抬回这里。 */
        private const val PERIOD_MINUTES = 15L

        /**
         * 按当前用户设置安排（或取消）周期同步。
         *
         * 幂等：可以每次启动都调。[ExistingPeriodicWorkPolicy.UPDATE] 保证
         * 只有约束变了才真的重建任务，不会每次都重置计时器。
         */
        fun reconcile(context: Context, prefs: android.content.SharedPreferences) {
            val manager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return

            if (!readSyncEnabled(prefs)) {
                manager.cancelUniqueWork(UNIQUE_NAME)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (readWifiOnly(prefs)) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .build()

            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(
                PERIOD_MINUTES, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            runCatching {
                manager.enqueueUniquePeriodicWork(
                    UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            }
        }
    }
}

internal const val PREF_SYNC_WIFI_ONLY = "sync_wifi_only"

/**
 * 「仅 WiFi 同步」开关，默认**开启**。
 *
 * 默认开是有意的：同步载荷可能几 MB，用户没主动表态时不该默认花他的流量。
 * 这也是同类 App 的通行默认值。
 */
internal fun readWifiOnly(prefs: android.content.SharedPreferences): Boolean =
    prefs.getBoolean(PREF_SYNC_WIFI_ONLY, true)

internal fun setWifiOnly(prefs: android.content.SharedPreferences, enabled: Boolean) {
    prefs.edit().putBoolean(PREF_SYNC_WIFI_ONLY, enabled).apply()
}
