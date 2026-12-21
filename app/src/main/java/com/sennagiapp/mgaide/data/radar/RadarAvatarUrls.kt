package com.sennagiapp.mgaide.data.radar

import android.content.Context
import com.sennagiapp.mgaide.data.account.PresetAccounts

/**
 * 头像 URL 归一化（雷达列表 / 捕获记录 / 年度总结共用）：
 * - 应用 `usesCleartextTraffic=false`，明文 http 会被系统直接拦下，统一升级为 https；
 * - 协议相对 `//host/...` 补 `https:`；
 * - 纯路径 `/...` 补 `https://2550505.com`；无协议的 `host/...` 补 `https://`。
 */
internal fun normalizeRadarAvatarUrl(raw: String?): String {
    val v = raw?.trim().orEmpty()
    if (v.isEmpty()) return ""
    return when {
        v.startsWith("https://", ignoreCase = true) -> v
        v.startsWith("http://", ignoreCase = true) -> "https://" + v.substring(7)
        v.startsWith("//") -> "https:$v"
        v.startsWith("/") -> "https://2550505.com$v"
        v.substringBefore('/').contains('.') -> "https://$v"
        else -> "https://2550505.com/$v"
    }
}

/**
 * 取可展示的对端头像：优先档案里已存 URL（顺带归一化），空值时回退预置账号头像
 * （旧版 LiHuuu 的 Dev007、管理员的 Dev000 等只存在于预置账号配置里）。
 */
internal fun resolveRadarAvatarUrl(context: Context, uid: String, stored: String?): String {
    val fixed = normalizeRadarAvatarUrl(stored)
    if (fixed.isNotBlank()) return fixed
    return runCatching {
        normalizeRadarAvatarUrl(PresetAccounts.findByUid(context.applicationContext, uid)?.avatarUrl)
    }.getOrDefault("")
}
