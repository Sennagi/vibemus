package com.sennagiapp.mgaide.nav

import kotlinx.serialization.Serializable

/**
 * 本地播放器的全部导航目的地。
 *
 * Routes 是 [NavKey] 标记 —— 纯数据不带行为。`@Serializable` 让返回栈在配置变化 /
 * 进程被杀后能恢复。
 */
@Serializable
sealed interface Route : top.yukonga.miuix.kmp.nav.core.NavKey {

    // ── Root ──────────────────────────────────────────────────────────────

    @Serializable
    data object Home : Route

    // ── Settings ──────────────────────────────────────────────────────────

    @Serializable
    data object Settings : Route

    @Serializable
    data object SettingsTheme : Route

    @Serializable
    data object SettingsAudio : Route

    @Serializable
    data object SettingsPlaybackStyle : Route

    /** 播放样式详情页（皮肤预览轮播 + 编辑样式 / 立即使用），skin = [PlayerSkin.name] */
    @Serializable
    data class SettingsPlaybackStyleDetail(val skin: String) : Route

    @Serializable
    data object FloatingLyrics : Route

    @Serializable
    data object SettingsPreferences : Route

    @Serializable
    data object SettingsPermissions : Route

    @Serializable
    data object SettingsLanguage : Route

    @Serializable
    data object OpenSourceLicenses : Route
}
