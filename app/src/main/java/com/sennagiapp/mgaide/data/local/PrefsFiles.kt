package com.sennagiapp.mgaide.data.local

/**
 * 全项目 SharedPreferences **文件名的唯一出处**。
 *
 * ── 为什么要有这个文件 ──
 *
 * 2026-11-28 体检：`"mgaide_prefs"` 这个字符串在 **11 个文件**里各写了一份私有常量
 * （`SettingsPrefs.kt` / `Theme.kt` / `AppStyleUtils.kt` / `PlayerSkin.kt`（两处）/
 * `BlockedArtists.kt` / `DownloadNamingMode.kt` / `I18n.kt`，外加若干处直接写字面量），
 * `"music_prefs"` 同理。这是典型的「同源多值」—— 一旦要改名或做迁移，得靠搜索替换，
 * 漏一处就是「某些设置项突然失效」这种只在真机上暴露的问题。
 *
 * 按 `01-工程规范_开发者优化思维.md` 意图一的判断标准：
 * **同一个信息如果出现两次以上，就应该只出现一次。**
 *
 * ── 用法 ──
 *
 * ```kotlin
 * context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
 * ```
 *
 * ── 命名约定 ──
 *
 * 常量名用「这份 prefs 装什么」，不用「谁在用」。装设置就叫 `Settings`，
 * 不要叫 `SettingsPrefsName` / `ThemePrefsName` —— 后者会让下一个开发者以为
 * 主题有一份独立的 prefs，实际上是同一份文件。
 *
 * ── 新增一份 prefs 时 ──
 *
 * 只在这里加一行，不要在业务文件里再定义私有常量。
 * 若要在启动时预热（见 [com.sennagiapp.mgaide.MGAideApplication]），
 * 把常量加进那边的预热列表即可，不要在 Application 里重写字面量。
 */
internal object PrefsFiles {

    /** 主设置文件：主题、音频页板块顺序、播放器外观、屏蔽名单等大量业务偏好。 */
    const val Settings = "mgaide_prefs"

    /** 曲库与播放状态（曲库列表缓存、上次播放曲目、分栏记忆等）。 */
    const val Music = "music_prefs"

    /** 登录凭据（哔哩哔哩 / 网易云）。 */
    const val Auth = "mg_auth"

    /** 云同步的本地状态（各字段 updated_at、同步后端选择）。 */
    const val CloudSync = "cloud_sync"

    /** 网页卡片（云端卡面 JSON）缓存。 */
    const val WebCard = "web_card_store"

    /** MCP 服务的开关与端口配置。 */
    const val McpSettings = "mcp_settings"

    /** 打赏绑定状态。 */
    const val DonationBind = "donation_bind"

    /** 厦门（出门）小游戏的进度缓存。 */
    const val XiamenProgress = "xiamen_progress_cache"

    /** 厦门小游戏云端 JSON 缓存。 */
    const val XiamenCloudJson = "xiamen_cloud_json_cache"

    /** 毛怪小镇的转账历史。 */
    const val TownTransferHistory = "town_transfer_history"

    /** 计时器状态。 */
    const val Timer = "timer_prefs"

    /** 手持端弹幕设置。 */
    const val HandheldDanmaku = "handheld_danmaku_prefs"

    /** 应用使用时长统计。 */
    const val AppUsageStats = "app_usage_stats"

    /** 局域网雷达（附近设备发现）配置。 */
    const val Radar = "radar_prefs"

    /** 本地账号状态（未登录时的临时身份）。 */
    const val LocalAccountState = "local_account_state"

    /** 预置账号缓存（远端 DevU.json 的最近一次内容）与一次性迁移标记。 */
    const val PresetAccounts = "preset_accounts"

    /** 意见反馈上传队列。 */
    const val FeedbackUpload = "feedback_upload_prefs"

    /** 设备铃声选择。 */
    const val DeviceRingtone = "device_ringtone_prefs"

    /** 哔哩哔哩直播监控。 */
    const val BiliLiveMonitor = "bili_live_monitor"

    /** 悬浮歌词服务的独立配置（与 [Settings] 里的 `floating_lyrics_enabled` 是两回事）。 */
    const val FloatingLyrics = "floating_lyrics"

    /** 实验室开关（分批放量的功能）。 */
    const val Lab = "lab_settings"

    /** 出门小游戏的导航偏好。 */
    const val NavPreference = "nav_preference"

    /** 出门小游戏导航偏好的历史文件名（迁移用，勿新增写入）。 */
    const val LegacyNavPreference = "xiamen_nav_preference"

    /** 反馈通知偏好。 */
    const val FeedbackNotification = "feedback_notification_preference"

    /** 局域网设备目录（附近设备名册）。 */
    const val DeviceDirectory = "mgaide_device_directory"

    /** 局域网设备身份（deviceId 等，落盘复用）。 */
    const val DeviceIdentity = "mgaide_device_identity"

    /** 日志录制会话状态（录制中标记、文件路径、可分享成品）。 */
    const val CrashLog = "mgaide_crash_log"

    /** 动态页已读记录（看过的帖子 id、首次提醒是否已展示）。 */
    const val DynamicRead = "dynamic_read_state"

    /** 应用启动时要「点一遍」的文件名列表，让它们的异步解析与启动流程并行。 */    val StartupWarmup: List<String> = listOf(
        Settings,
        Music,
        Auth,
        WebCard,
        CloudSync,
        McpSettings,
        PresetAccounts,
    )
}
