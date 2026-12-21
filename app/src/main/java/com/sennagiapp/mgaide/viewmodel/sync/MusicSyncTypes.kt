package com.sennagiapp.mgaide.viewmodel.sync

/**
 * 同步方式只有两种。
 *
 * 2026-12-07 用户口径：「直接把云同步全部去掉吧，直接保留我们新的官方同步」——
 * WebDAV 与局域网两条自建链路已删除，`webdav` / `lan` 不再是有效取值。
 */
internal const val SYNC_BACKEND_NONE = "none"
internal const val SYNC_BACKEND_CLOUD = "cloud"

internal const val PREF_SYNC_ENABLED = "sync_enabled"

/**
 * 用户是否开启了同步（**长期开关**，只有设置页能改）。
 *
 * ## 为什么要跟账号态分开（2026-12-08）
 *
 * 旧实现只有一个 `sync_backend`，同时承担两件事：
 * - 「用户在设置里选了同步 / 单独使用」——这是长期意愿；
 * - 「本次会话是否有效」——登出后本就该停。
 *
 * 于是登出流程一调 `disableCloudSyncNow()` 就把 `sync_backend` 写成 `none`，
 * 用户的长期意愿被一次登出永久改写：重新登录后读到 `none`，一次都不同步，
 * 而设置页仍然显示「单独使用」，用户根本不知道是自己登出「关掉」的。
 *
 * 现在拆成两层：
 * - [PREF_SYNC_ENABLED] 布尔 —— 用户的长期意愿，登出**不动**它；
 * - 账号态（`deviceData.uid` + token）—— 登出清掉，自然就没有同步上下文。
 *
 * 未设置时默认 **true**：新装机 / 应用分身 / 换机首次安装都属于「没表达过反对」，
 * 应当跟着登录自动同步。
 */
internal fun readSyncEnabled(prefs: android.content.SharedPreferences): Boolean {
    if (prefs.contains(PREF_SYNC_ENABLED)) {
        return prefs.getBoolean(PREF_SYNC_ENABLED, true)
    }
    // ── 一次性迁移 ──
    val enabled = migrateEnabledFromLegacyBackend(prefs.getString("sync_backend", null))
    prefs.edit().putBoolean(PREF_SYNC_ENABLED, enabled).apply()
    return enabled
}

/**
 * 老版本只有 `sync_backend` 时的迁移判据（纯函数，便于单测）。
 *
 * 显式 `none` 代表用户确实选过「单独使用」；缺 key / 空 / 已下线的
 * `webdav`、`lan` / 未知值一律视为开启 —— 那些用户在升级前是**有**同步的，
 * 归一成关闭等于悄悄关掉他的同步。
 */
internal fun migrateEnabledFromLegacyBackend(legacyBackend: String?): Boolean =
    normalizeSyncBackend(legacyBackend) != SYNC_BACKEND_NONE

/** 写用户的长期意愿。只有设置页的同步开关该调它。 */
internal fun setSyncEnabled(prefs: android.content.SharedPreferences, enabled: Boolean) {
    prefs.edit().putBoolean(PREF_SYNC_ENABLED, enabled).apply()
}

/**
 * 同步后端：由 [readSyncEnabled] 推导，只为兼容既有的「后端」写法。
 *
 * 新代码直接用 [readSyncEnabled]；保留这个入口是为了让调用点不必区分两种表达。
 */
internal fun readSyncBackend(prefs: android.content.SharedPreferences): String =
    if (readSyncEnabled(prefs)) SYNC_BACKEND_CLOUD else SYNC_BACKEND_NONE

/**
 * 把存量的 `sync_backend` 归一成两值。
 *
 * 语义见 [readSyncEnabled]：只有 `none` 是关闭，其余一律 cloud。
 */
internal fun normalizeSyncBackend(raw: String?): String {
    val v = raw?.trim()?.lowercase().orEmpty()
    return if (v == SYNC_BACKEND_NONE) SYNC_BACKEND_NONE else SYNC_BACKEND_CLOUD
}
