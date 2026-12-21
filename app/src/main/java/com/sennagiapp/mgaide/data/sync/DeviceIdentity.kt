package com.sennagiapp.mgaide.data.sync

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import java.util.UUID

/**
 * 本机设备身份（2026-11-11 用户需求）：
 * 同步时带上"这台设备叫什么、是什么类型"，让对端（以及以后的年度总结）能回答
 * "哪些数据来自哪里、哪台设备听得最多"。
 *
 * 存储放在**独立 prefs**（`mgaide_device_identity`，登出不清）——
 * 局域网原来的 `lan_device_id` 存在 `cloud_sync` 里，而登出会 `clear()` 那个文件，
 * 直接复用会让"登出→重登"变成一台新设备、历史归属断裂，所以首次启动时把它迁过来。
 *
 * 注意：`mgaide_prefs` 里已经有 `device_type`（"large"/"small" 大屏小屏标记，给歌词字号用），
 * 语义不同，这里的 key 一律用 `device_kind`。
 */
object DeviceIdentity {

    const val KIND_PHONE = "phone"
    const val KIND_TABLET = "tablet"
    const val KIND_WATCH = "watch"
    const val KIND_DESKTOP = "desktop"
    const val KIND_OTHER = "other"

    /** 可选类型（顺序即界面顺序） */
    val KINDS = listOf(KIND_PHONE, KIND_TABLET, KIND_WATCH, KIND_DESKTOP, KIND_OTHER)

    private const val PrefsName = "mgaide_device_identity"
    private const val KeyId = "device_id"
    private const val KeyName = "device_name"
    private const val KeyKind = "device_kind"

    /** 老位置：局域网设备 id 存在 cloud_sync 里 */
    private const val LegacyPrefsName = "cloud_sync"
    private const val LegacyKeyId = "lan_device_id"

    data class Snapshot(val id: String, val name: String, val kind: String)

    fun snapshot(context: Context): Snapshot {
        val prefs = prefs(context)
        val id = prefs.getString(KeyId, null)?.takeIf { it.isNotBlank() } ?: ensureId(context)
        val name = prefs.getString(KeyName, null)?.takeIf { it.isNotBlank() } ?: defaultName(context)
        val kind = prefs.getString(KeyKind, null)?.takeIf { it.isNotBlank() } ?: defaultKind(context)
        return Snapshot(id, name, kind)
    }

    fun setIdIfAbsent(context: Context): String = ensureId(context)

    fun setName(context: Context, name: String) {
        val trimmed = name.trim().take(24)
        if (trimmed.isBlank()) return
        prefs(context).edit().putString(KeyName, trimmed).apply()
    }

    fun setKind(context: Context, kind: String) {
        if (kind !in KINDS) return
        prefs(context).edit().putString(KeyKind, kind).apply()
    }

    /** 恢复成自动识别的名称/类型 */
    fun resetToAuto(context: Context) {
        prefs(context).edit().remove(KeyName).remove(KeyKind).apply()
    }

    /**
     * 出厂默认名：**本机实际的设备名**，不是型号代号。
     *
     * 2026-11-14 用户口径「能不能不要显示设备型号，而是实际的设备名，比如 Xiaomi15 这样的」：
     * 所以优先取系统「关于手机 → 设备名称」（`Settings.Global.DEVICE_NAME`，小米/华为/OPPO 等
     * ROM 上就是营销名或用户自己起的名字），取不到才退回 [Build.MODEL]。
     *
     * 退回 [Build.MODEL] 时还要挡一道：很多机型的 MODEL 是纯代号（`24129PN74C`、`SM-S9280`、
     * `V2178A`），直接拼成「厂商 + 型号」就是用户嫌弃的那串编号，那就只留厂商名。
     */
    fun defaultName(context: Context? = null): String {
        systemDeviceName(context)?.let { return it }
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
            .replaceFirstChar { it.uppercaseChar() }
        val model = Build.MODEL?.trim().orEmpty()
        return when {
            model.isBlank() -> manufacturer.ifBlank { "Android 设备" }
            looksLikeModelCode(model) -> manufacturer.ifBlank { "Android 设备" }
            manufacturer.isBlank() -> model
            else -> "$manufacturer $model"
        }
    }

    /** 系统设置里的设备名（是否带 setter 取决于 ROM，读不到就是 null） */
    private fun systemDeviceName(context: Context?): String? {
        if (context == null) return null
        return runCatching {
            android.provider.Settings.Global.getString(
                context.applicationContext.contentResolver,
                android.provider.Settings.Global.DEVICE_NAME,
            )
        }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    /**
     * 型号是不是「内部代号」而不是可读名字。
     * 例：`24129PN74C`、`SM-S9280`、`V2178A`、`M2101K9C` 都算；`Pixel 8`、`Xiaomi 15` 不算。
     */
    private fun looksLikeModelCode(model: String): Boolean {
        if (model.length < 6 || model.contains(' ')) return false
        val letters = model.count { it.isLetter() }
        val digits = model.count { it.isDigit() }
        return letters >= 2 && digits >= 2
    }

    /** 出厂默认类型：手表特性 → 手表；最小宽度 ≥600dp → 平板；其余手机 */
    fun defaultKind(context: Context): String = when {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH) -> KIND_WATCH
        (context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
            Configuration.UI_MODE_TYPE_WATCH -> KIND_WATCH
        context.resources.configuration.smallestScreenWidthDp >= 600 -> KIND_TABLET
        else -> KIND_PHONE
    }

    /**
     * 设备类型的展示名。这里**故意不走 `tr(...)`**：`data` 层不认识界面语言，
     * 而且这个值会随同步数据发给别的设备，翻成外语反而认不出。
     * 界面上的多语言由调用方（设置-账号页）负责。
     */
    fun kindLabel(kind: String): String = when (kind) {
        KIND_PHONE -> "手机"
        KIND_TABLET -> "平板"
        KIND_WATCH -> "手表"
        KIND_DESKTOP -> "桌面端"
        KIND_OTHER -> "其他"
        else -> "未知"
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    /** 首次生成稳定 id；优先接管局域网那套（同一个人同一台机器不该有两个身份） */
    private fun ensureId(context: Context): String {
        val prefs = prefs(context)
        prefs.getString(KeyId, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val legacy = runCatching {
            context.applicationContext
                .getSharedPreferences(LegacyPrefsName, Context.MODE_PRIVATE)
                .getString(LegacyKeyId, null)
        }.getOrNull()?.takeIf { it.isNotBlank() }
        val id = legacy ?: UUID.randomUUID().toString()
        prefs.edit().putString(KeyId, id).apply()
        return id
    }
}
