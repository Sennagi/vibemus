package com.sennagiapp.mgaide.viewmodel.sync

import com.sennagiapp.mgaide.data.local.AppJson
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 云端「设备列表 / 版本历史」接口（2026-12-08）。
 *
 * 服务端已经有这三组路由，客户端此前一个都没接 —— 于是用户看不到
 * 「我的账号现在有几台设备在同步」，也回滚不到误覆盖之前的版本。
 *
 * 这里只做传输，不做 UI 状态管理；调用方是设置页的
 * [com.sennagiapp.mgaide.ui.settings.SettingsSyncDevicesScreen] 一类的页面。
 */
internal object CloudSyncAdminApi {

    /** 一台曾经/正在同步的设备。 */
    data class Device(
        val id: String,
        val name: String,
        val kind: String,
        /** 最后一次推送的服务器时刻（ms），0 = 未知。 */
        val lastSyncAt: Long,
        /** 该设备最近一次推送的载荷字节数。 */
        val payloadBytes: Int,
    )

    /** 一个可回滚的历史版本（只含元信息，不含载荷本体）。 */
    data class HistoryEntry(
        val id: Long,
        /** 这份版本当时代表的数据时刻（ms）。 */
        val updatedAt: Long,
        val payloadBytes: Int,
        /** 归档时刻（RFC3339 原文，展示用）。 */
        val archivedAt: String,
        /**
         * 这一版是谁推的（2026-12-08）。
         *
         * 服务端在归档时从 `sync_blobs.device_json` 抄下来的，用于在历史列表里
         * 显示「这一版来自哪台设备」——整包覆盖式同步下，用户排查
         * 「谁把我的数据覆盖了」全靠这个字段。
         *
         * ⚠️ 全部可空/可空串：本功能上线前的历史版本没有这段，
         * 以及服务端解析失败时也会是空串，展示层必须判空。
         */
        val deviceId: String = "",
        val deviceName: String = "",
        val deviceKind: String = "",
    )

    /**
     * 拉设备列表。
     *
     * 返回值 null 表示「请求失败」（网络/鉴权），空列表表示「确实一台都没有」——
     * 这两者 UI 上的文案不一样，不能合并成一个空列表。
     */
    suspend fun listDevices(
        prefs: android.content.SharedPreferences,
        uid: String,
    ): List<Device>? = request(prefs, uid, "sync/devices") { raw ->
        val root = AppJson.gson.fromJson(raw, Map::class.java) ?: return@request null
        @Suppress("UNCHECKED_CAST")
        val arr = root["devices"] as? List<Map<String, Any?>> ?: return@request emptyList()
        arr.mapNotNull { row ->
            val id = (row["id"] as? String)?.trim().orEmpty()
            if (id.isBlank()) return@mapNotNull null
            Device(
                id = id,
                name = (row["name"] as? String)?.trim().orEmpty().ifBlank { id },
                kind = (row["kind"] as? String)?.trim().orEmpty(),
                lastSyncAt = (row["lastSyncAt"] as? Number)?.toLong() ?: 0L,
                payloadBytes = (row["payloadBytes"] as? Number)?.toInt() ?: 0,
            )
        }
    }

    suspend fun listHistory(
        prefs: android.content.SharedPreferences,
        uid: String,
    ): List<HistoryEntry>? = request(prefs, uid, "sync/history") { raw ->
        val root = AppJson.gson.fromJson(raw, Map::class.java) ?: return@request null
        @Suppress("UNCHECKED_CAST")
        val arr = root["history"] as? List<Map<String, Any?>> ?: return@request emptyList()
        arr.mapNotNull { row ->
            val id = (row["id"] as? Number)?.toLong() ?: return@mapNotNull null
            HistoryEntry(
                id = id,
                updatedAt = (row["updatedAt"] as? Number)?.toLong() ?: 0L,
                payloadBytes = (row["payloadBytes"] as? Number)?.toInt() ?: 0,
                archivedAt = (row["archivedAt"] as? String).orEmpty(),
                deviceId = (row["deviceId"] as? String)?.trim().orEmpty(),
                deviceName = (row["deviceName"] as? String)?.trim().orEmpty(),
                deviceKind = (row["deviceKind"] as? String)?.trim().orEmpty(),
            )
        }
    }

    /** 移除一台设备的足迹（不动载荷）。返回是否成功。 */
    suspend fun forgetDevice(
        prefs: android.content.SharedPreferences,
        uid: String,
        deviceId: String,
    ): Boolean = request(
        prefs, uid, "sync/devices/$deviceId", method = "DELETE"
    ) { true } ?: false

    /**
     * 回滚到某个历史版本。
     *
     * 服务端会先把**当前**版本也归档一次，所以「滚错了再滚回来」是安全的。
     */
    suspend fun rollback(
        prefs: android.content.SharedPreferences,
        uid: String,
        historyId: Long,
    ): Boolean = request(
        prefs, uid, "sync/rollback/$historyId", method = "POST"
    ) { true } ?: false

    // ── 传输 ────────────────────────────────────────────────────────

    private suspend fun <T> request(
        prefs: android.content.SharedPreferences,
        uid: String,
        path: String,
        method: String = "GET",
        parse: (String) -> T?,
    ): T? {
        val token = CloudAuth.tokenFor(prefs, uid) ?: run {
            android.util.Log.w("MgaideSync", "$path 跳过: 取不到 token")
            return null
        }
        val urls = cloudApiCandidates(path)
        if (urls.isEmpty()) return null

        return withContext(Dispatchers.IO) {
            val emptyBody = "".toRequestBody("application/json; charset=utf-8".toMediaType())
            for (url in urls) {
                val builder = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                val req = when (method) {
                    "DELETE" -> builder.delete().build()
                    "POST" -> builder.post(emptyBody).build()
                    else -> builder.get().build()
                }
                val raw = runCatching {
                    // 用独立的短超时客户端：这几个接口都是小请求，
                    // 拖 25 秒只会让设置页白转圈。
                    adminHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        resp.body?.string().orEmpty()
                    }
                }.getOrNull() ?: continue
                return@withContext runCatching { parse(raw) }.getOrNull()
            }
            null
        }
    }

    /** 小请求专用：10 秒够用，别拿同步那条 25 秒的配置。 */
    private val adminHttpClient by lazy { CloudTls.buildClient(10L) }
}
