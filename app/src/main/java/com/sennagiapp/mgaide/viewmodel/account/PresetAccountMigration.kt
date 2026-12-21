package com.sennagiapp.mgaide.viewmodel.account

import android.content.Context
import android.content.SharedPreferences
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.sync.CloudAuth

private const val PREF_LEGACY_LOGOUT_DONE = "legacy_preset_logout_done_v1"

/** 旧版内置预置账号的身份标识（一次性强制退出迁移用）。 */
private val LEGACY_PRESET_UIDS = setOf("Dev000", "Dev001", "Dev007")
private val LEGACY_PRESET_NAMES = setOf("管理员", "Lihuuu", "LiHuuu")

/**
 * 一次性迁移（2026-12-16）：预置账号改为远端配置后，升级前用旧内置预置账号
 * 登录过的用户需要全部自动退出、重新登录。
 *
 * 只清身份与会话（保留本地个人数据），并把离开的 UID 记到 last_uid，
 * 使同一账号重新登录时仍可从本地文件恢复数据。
 * 标记放在独立 prefs（不在 Auth 里）：换号 `discardPreviousAccount` 会清空 Auth，
 * 标记若放那边会被清掉，下次启动又把新登录的预置账号踢出去。
 */
internal fun forceLogoutLegacyPresetIfNeeded(context: Context) {
    val app = context.applicationContext
    val store = app.getSharedPreferences(PrefsFiles.PresetAccounts, Context.MODE_PRIVATE)
    if (store.getBoolean(PREF_LEGACY_LOGOUT_DONE, false)) return

    val auth: SharedPreferences = app.getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
    val base = auth.getString("mg_profile", null)?.let(::decodeAccountProfile)
    val simulated = auth.getString("simulated_profile", null)?.let(::decodeAccountProfile)
    val devMode = auth.getBoolean("dev_mode", false)

    fun isLegacyPreset(profile: MgUserProfile?): Boolean =
        profile != null && (profile.uid in LEGACY_PRESET_UIDS || profile.username in LEGACY_PRESET_NAMES)

    if (devMode || isLegacyPreset(base) || isLegacyPreset(simulated)) {
        val leavingUid = simulated?.uid ?: base?.uid
        if (!leavingUid.isNullOrBlank()) {
            // 旧 LiHuuu 的预置 UID 为 Dev007，新配置改为 Dev001：
            // 映射成新 UID，避免同一人重新登录时因 UID 变化被当成换号清掉本地数据。
            val mappedUid = if (leavingUid == "Dev007") "Dev001" else leavingUid
            app.getSharedPreferences(PrefsFiles.LocalAccountState, Context.MODE_PRIVATE)
                .edit()
                .putString("last_uid", mappedUid)
                .apply()
        }
        auth.edit()
            .remove("mg_profile")
            .remove("mg_profile_updated_at")
            .remove("simulated_profile")
            .remove("mg_cookies")
            .putBoolean("dev_mode", false)
            .apply()
        runCatching { com.sennagiapp.mgaide.data.bili.BiliAuth.clear(app) }
        runCatching { com.sennagiapp.mgaide.data.bili.BiliSyncStatus.clear(app) }
        runCatching { com.sennagiapp.mgaide.data.netease.NeteaseAuth.clear(app) }
        runCatching {
            val cloudPrefs = app.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE)
            CloudAuth.clear(cloudPrefs)
        }
    }
    store.edit().putBoolean(PREF_LEGACY_LOGOUT_DONE, true).apply()
}
