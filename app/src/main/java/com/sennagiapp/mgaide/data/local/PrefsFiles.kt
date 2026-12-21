package com.sennagiapp.mgaide.data.local

/**
 * 全项目 SharedPreferences **文件名的唯一出处**。
 *
 * 同一个信息出现两次以上，就应该只出现一次：prefs 文件名只在这里加一行，
 * 业务文件不要再定义私有常量。启动预热列表见 [StartupWarmup]。
 */
internal object PrefsFiles {

    /** 主设置文件：主题、播放器外观、播放器行为等偏好。 */
    const val Settings = "mgaide_prefs"

    /** 播放状态（上次播放曲目、队列、进度、播放模式）。 */
    const val Music = "music_prefs"

    /** 计时器状态（定时关闭）。 */
    const val Timer = "timer_prefs"

    /** 悬浮歌词服务的独立配置（与 [Settings] 里的 `floating_lyrics_enabled` 是两回事）。 */
    const val FloatingLyrics = "floating_lyrics"

    /** 桌面小部件样式。 */
    const val Widget = "widget_prefs"

    /** 应用使用时长统计。 */
    const val AppUsageStats = "app_usage_stats"

    /** 应用启动时要「点一遍」的文件名列表，让它们的异步解析与启动流程并行。 */
    val StartupWarmup: List<String> = listOf(
        Settings,
        Music,
        Timer,
        FloatingLyrics,
        Widget,
    )
}
