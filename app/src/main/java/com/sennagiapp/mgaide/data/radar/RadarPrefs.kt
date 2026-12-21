package com.sennagiapp.mgaide.data.radar

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.MgUserProfile

/** 雷达设置持久化（radar_prefs）：持续雷达 / 雷达通知 / 擦肩留言 */
object RadarPrefs {

    private const val PREFS = "radar_prefs"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ── 云同步/局域网同步：设置变更盖戳与导出/应用 ──

    /** 雷达设置最后修改时间：任一设置项变更时盖戳，同步时按「最后写入胜出」合并 */
    fun settingsSyncTs(context: Context): Long =
        prefs(context).getLong("radar_settings_sync_ts", 0L)

    private fun bumpSettingsTs(context: Context) {
        prefs(context).edit()
            .putLong("radar_settings_sync_ts", System.currentTimeMillis())
            .apply()
    }

    /** 参与同步的设置键（值统一编码为字符串） */
    private val SYNC_KEYS = listOf(
        "persistent", "notification", "notification_style",
        "nickname", "auth_notice_dismissed"
    )

    /** 导出可同步的设置键值（值编码为字符串：Bool "true"/"false"，Int 十进制，String 原样） */
    fun exportForSync(context: Context): Map<String, String> {
        val p = prefs(context)
        return mapOf(
            "persistent" to p.getBoolean("radar_persistent", false).toString(),
            "notification" to p.getBoolean("radar_notification", false).toString(),
            "notification_style" to p.getInt("radar_notification_style", defaultNotificationStyle()).toString(),
            "nickname" to p.getString("radar_nickname", "").orEmpty(),
            "auth_notice_dismissed" to p.getBoolean("radar_auth_notice_dismissed", false).toString()
        ).filterKeys { it in SYNC_KEYS }
    }

    /** 应用同步来的设置键值并盖 [ts] 戳（调用方保证远端戳更新；空 map 只盖戳） */
    fun applyFromSync(context: Context, values: Map<String, String>, ts: Long) {
        val p = prefs(context)
        val e = p.edit()
        values["persistent"]?.let { e.putBoolean("radar_persistent", it == "true") }
        values["notification"]?.let { e.putBoolean("radar_notification", it == "true") }
        values["notification_style"]?.let { v -> v.toIntOrNull()?.let { e.putInt("radar_notification_style", it) } }
        values["nickname"]?.let { e.putString("radar_nickname", it.trim().take(24)) }
        values["auth_notice_dismissed"]?.let { e.putBoolean("radar_auth_notice_dismissed", it == "true") }
        e.putLong("radar_settings_sync_ts", ts)
        e.apply()
    }

    /** 发现通知样式：0 = 普通通知，1 = 实况通知（常驻岛，仅 Android 16+ 生效并展示设置） */
    fun getNotificationStyle(context: Context): Int =
        prefs(context).getInt("radar_notification_style", defaultNotificationStyle())

    fun setNotificationStyle(context: Context, value: Int) {
        prefs(context).edit().putInt("radar_notification_style", value).apply()
        bumpSettingsTs(context)
    }

    /** 样式默认值：恒为普通通知（0）；实况通知仅在用户手动切换后（显式写入 1）才生效 */
    fun defaultNotificationStyle(): Int = NOTIFICATION_STYLE_NORMAL

    const val NOTIFICATION_STYLE_NORMAL = 0
    const val NOTIFICATION_STYLE_LIVE = 1

    /**
     * 通知样式一次性强制回落普通通知（2026-12-16 用户「样式选择所有用户强制切回到普通通知一次，
     * 用户下次选择再生效他选择的实况通知」）：仅首次启动执行一次，之后用户再选实况通知不受影响。
     * 盖戳时间保证本地这次回落能盖过云端旧值。
     */
    fun resetNotificationStyleToNormalOnce(context: Context) {
        val p = prefs(context)
        if (p.getBoolean("radar_style_normal_reset_v1", false)) return
        p.edit()
            .putInt("radar_notification_style", NOTIFICATION_STYLE_NORMAL)
            .putBoolean("radar_style_normal_reset_v1", true)
            .putLong("radar_settings_sync_ts", System.currentTimeMillis())
            .apply()
    }

    /** 持续雷达：开启后离开雷达页/应用退到后台，广播与扫描仍持续（由前台服务托管） */
    fun isPersistent(context: Context): Boolean =
        prefs(context).getBoolean("radar_persistent", false)

    fun setPersistent(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("radar_persistent", value).apply()
        bumpSettingsTs(context)
    }

    /** 雷达通知：应用在后台时发现新用户 → 系统通知 */
    fun isNotificationEnabled(context: Context): Boolean =
        prefs(context).getBoolean("radar_notification", false)

    fun setNotificationEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("radar_notification", value).apply()
        bumpSettingsTs(context)
    }

    private val mapGson by lazy { AppJson.gson }

    // ── 当日发现去重（uid 级）：同一天重复发现不重复通知/不重复记录 ──

    /** uid → 最后一次「通知+记录」的日期键（yyyyMMdd） */
    fun getCaptureDayMap(context: Context): Map<String, Int> =
        runCatching {
            val json = prefs(context).getString("radar_capture_day_map", null) ?: return emptyMap()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Int>>() {}.type
            mapGson.fromJson<Map<String, Int>>(json, type).orEmpty()
        }.getOrDefault(emptyMap())

    fun setCaptureDay(context: Context, uid: String, dayKey: Int) {
        val map = getCaptureDayMap(context).toMutableMap()
        map[uid] = dayKey
        prefs(context).edit().putString("radar_capture_day_map", mapGson.toJson(map)).apply()
    }

    /** 记录页授权「允许今日再次通知」后清除该 uid 的当日去重 */
    fun removeCaptureDay(context: Context, uid: String) {
        val map = getCaptureDayMap(context).toMutableMap()
        if (map.remove(uid) != null) {
            prefs(context).edit().putString("radar_capture_day_map", mapGson.toJson(map)).apply()
        }
    }

    // ── 「允许今日再次通知」授权队列（20 秒延迟生效，扫描循环消费） ──

    /** uid → 允许今日再次通知的生效时间戳 */
    fun getAllowAgainMap(context: Context): Map<String, Long> =
        runCatching {
            val json = prefs(context).getString("radar_allow_again_map", null) ?: return emptyMap()
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
            mapGson.fromJson<Map<String, Long>>(json, type).orEmpty()
        }.getOrDefault(emptyMap())

    fun setAllowAgainAt(context: Context, uid: String, effectiveAtMs: Long) {
        val map = getAllowAgainMap(context).toMutableMap()
        map[uid] = effectiveAtMs
        prefs(context).edit().putString("radar_allow_again_map", mapGson.toJson(map)).apply()
    }

    fun removeAllowAgain(context: Context, uid: String) {
        val map = getAllowAgainMap(context).toMutableMap()
        if (map.remove(uid) != null) {
            prefs(context).edit().putString("radar_allow_again_map", mapGson.toJson(map)).apply()
        }
    }

    private fun readUserProfile(context: Context): MgUserProfile? {
        val json = context.applicationContext.getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
            .getString("mg_profile", null) ?: return null
        return runCatching { AppJson.gson.fromJson(json, MgUserProfile::class.java) }.getOrNull()
    }

    /**
     * 雷达 uid 解析：登录用户用账号 uid；未登录用本机稳定的匿名 uid
     * （首次生成后持久化），保证"持续雷达"不依赖登录状态。
     */
    fun resolveRadarUid(context: Context): String {
        val appCtx = context.applicationContext
        readUserProfile(appCtx)?.uid?.takeIf { it.isNotBlank() }?.let { return it }

        val anonPrefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var anon = anonPrefs.getString("anonymous_uid", null)
        if (anon.isNullOrBlank()) {
            anon = "A" + java.util.UUID.randomUUID().toString().replace("-", "").take(11)
            anonPrefs.edit().putString("anonymous_uid", anon).apply()
        }
        return anon
    }

    /** 切片来源播客 radioId（网易云播客），默认云村七月·Hanser直播翻唱合辑 */
    fun sliceRadioId(context: Context): String =
        prefs(context).getString("slice_radio_id", null)
            ?: com.sennagiapp.mgaide.data.network.NeteaseRadioClient.DEFAULT_RADIO_ID

    fun setSliceRadioId(context: Context, value: String) {
        prefs(context).edit().putString("slice_radio_id", value.trim()).apply()
    }

    /** 自定义雷达昵称（未登录时的广播名），空 = 用匿名昵称 */
    fun getRadarNickname(context: Context): String =
        prefs(context).getString("radar_nickname", "")?.trim().orEmpty()

    fun setRadarNickname(context: Context, value: String) {
        prefs(context).edit().putString("radar_nickname", value.trim().take(24)).apply()
        bumpSettingsTs(context)
    }

    /** 雷达昵称解析：登录用户用账号昵称；未登录用自定义昵称，再退到匿名昵称 */
    fun resolveRadarName(context: Context): String? {
        readUserProfile(context)?.username?.takeIf { it.isNotBlank() }?.let { return it }
        return getRadarNickname(context).takeIf { it.isNotBlank() }
            ?: ("MGAide-" + resolveRadarUid(context).takeLast(4))
    }

    // ── 最近一次成功反编码的定位（lat/lon + 地址）：雷达记录兜底用 ──

    /** 本机最近一次成功拿到地址的定位（Geocoder 反编码成功后写入） */
    data class LastGeo(val latitude: Double, val longitude: Double, val city: String?)

    fun getLastGeo(context: Context): LastGeo? = runCatching {
        val p = prefs(context)
        val lat = p.getString("radar_last_geo_lat", null)?.toDoubleOrNull() ?: return null
        val lon = p.getString("radar_last_geo_lon", null)?.toDoubleOrNull() ?: return null
        LastGeo(lat, lon, p.getString("radar_last_geo_city", null)?.takeIf { it.isNotBlank() })
    }.getOrNull()

    fun setLastGeo(context: Context, latitude: Double, longitude: Double, city: String?) {
        prefs(context).edit()
            .putString("radar_last_geo_lat", latitude.toString())
            .putString("radar_last_geo_lon", longitude.toString())
            .putString("radar_last_geo_city", city.orEmpty())
            .apply()
    }

    /**
     * 用一次本机实时定位刷新缓存坐标（雷达页 5s 一次回调）：
     * 移动 <200m 直接跳过（不写盘）；移动 200m~2km 视为同一地点、保留已缓存地址；
     * 移动 >2km 视为异地，地址清空等待重新反编码——避免拿旧地址凑一个错的城市。
     * 这样即使某次 Geocoder 反编码失败，坐标也不会丢，记录页靠缓存坐标仍能补出地址。
     */
    fun updateLastGeoFix(context: Context, latitude: Double, longitude: Double) {
        val prev = getLastGeo(context)
        if (prev != null) {
            val dist = FloatArray(1)
            android.location.Location.distanceBetween(
                latitude, longitude, prev.latitude, prev.longitude, dist
            )
            if (dist[0] < 200f) return
            if (dist[0] <= 2_000f) {
                setLastGeo(context, latitude, longitude, prev.city)
                return
            }
        }
        setLastGeo(context, latitude, longitude, null)
    }

    /** 「重要通知：手动授权」引导卡是否已被用户永久关闭（点"不再提示"后不再显示） */
    fun isAuthNoticeDismissed(context: Context): Boolean =
        prefs(context).getBoolean("radar_auth_notice_dismissed", false)

    fun setAuthNoticeDismissed(context: Context, dismissed: Boolean = true) {
        prefs(context).edit().putBoolean("radar_auth_notice_dismissed", dismissed).apply()
        bumpSettingsTs(context)
    }
}
