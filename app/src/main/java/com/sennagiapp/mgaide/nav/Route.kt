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

    // ── 音乐库二级页 ──────────────────────────────────────────────────────

    /** 音乐库 → 全部专辑（3 列网格） */
    @Serializable
    data object LibraryAlbums : Route

    /** 音乐库 → 全部艺术家（A-Z 索引列表） */
    @Serializable
    data object LibraryArtists : Route

    /** 专辑详情（按专辑名 + 歌手定位） */
    @Serializable
    data class LibraryAlbumDetail(val name: String, val artist: String) : Route

    /** 艺术家详情（按歌手名定位；空串 = 未知歌手） */
    @Serializable
    data class LibraryArtistDetail(val name: String) : Route

    // ── 歌单 ──────────────────────────────────────────────────────────────

    /** 歌单详情（按 [com.sennagiapp.mgaide.data.mine.MinePlaylistStore] 里的 id 定位） */
    @Serializable
    data class PlaylistDetail(val id: String, val fallbackName: String) : Route

    // ── 我的 ──────────────────────────────────────────────────────────────

    /** 听歌记录页（日 / 周 / 月 / 年视图 + 时间线） */
    @Serializable
    data object ListeningHistory : Route

    /** 全部听歌统计（「所有统计」页） */
    @Serializable
    data object AllListeningStats : Route

    /** 我的收藏页（分组列表） */
    @Serializable
    data object FavoritesDetail : Route

    // ── Settings ──────────────────────────────────────────────────────────

    @Serializable
    data object Settings : Route

    @Serializable
    data object SettingsTheme : Route

    @Serializable
    data object SettingsAudio : Route

    /** 设置 → 音频 → 屏蔽歌手（曲库全量歌手 + 勾选屏蔽） */
    @Serializable
    data object BlockedArtists : Route

    @Serializable
    data object SettingsPlaybackStyle : Route

    /** 设置 → 音频 → 背屏样式（仅小米 17/18 Pro 系列定向显示，2026-12-15 用户要求） */
    @Serializable
    data object SettingsRearScreenStyle : Route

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
