package com.sennagiapp.mgaide.nav

import kotlinx.serialization.Serializable

/**
 * All navigation destinations in the app.
 *
 * Routes are [NavKey] markers — pure data carrying no behavior. The [NavDisplay] DSL
 * registers an [entry] per concrete type; navigation is via [NavController.push]/[pop].
 *
 * `@Serializable` enables back-stack persistence across configuration change / process death.
 */
@Serializable
sealed interface Route : top.yukonga.miuix.kmp.nav.core.NavKey {

    // ── Root ──────────────────────────────────────────────────────────────

    @Serializable
    data object Home : Route

    // ── Onboarding ────────────────────────────────────────────────────────

    @Serializable
    data object Quiz : Route

    // ── Audio / Music ─────────────────────────────────────────────────────

    @Serializable
    data class LyricBook(
        val title: String,
        val urlsJson: String,        // JSON array of image URLs
        val startIndex: Int = 0,
        val titlesJson: String = "[]", // JSON array of page titles
        val verticalMode: Boolean = false,
        val sourceXhsUrl: String? = null,
        val sourceLink: String? = null,
        val detailFieldsJson: String = "{}", // JSON map of detail fields
        /** 共享元素起点（被点缩略图的窗口矩形，全 0 = 无起点，退化为直接显示） */
        val srcLeft: Float = 0f,
        val srcTop: Float = 0f,
        val srcRight: Float = 0f,
        val srcBottom: Float = 0f,
        /** 起点缩略图自身的旋转角（度）；卡片歪着显示时必须传，否则飞行起点会是正的 */
        val srcRotation: Float = 0f,
        /**
         * 起点控件的圆角半径（px）。
         *
         * 缩略图带圆角时，飞行起点的形变窗口也要是这个圆角 —— 否则"点开/关闭"
         * 都会从方形硬切成圆角（或反过来），接口处一眼就能看出接缝。
         * 0 = 方形（不处理）。
         */
        val srcCornerRadius: Float = 0f,
        /**
         * 视频页（动态壁纸）的预览图 URL。
         *
         * 打开时先用它把入场动画播完，再硬切成视频播放；关闭时抓一帧当遮罩飞回去，
         * 归位完成后露出列表里的预览图 —— 播放器只在两端出现。
         */
        val posterUrl: String? = null,
    ) : Route

    @Serializable
    data class VideoPlayer(val url: String) : Route

    @Serializable
    data object ListeningHistory : Route

    @Serializable
    data object AllListeningStats : Route

    // ── Tools ─────────────────────────────────────────────────────────────

    @Serializable
    data object DanmakuDisplay : Route

    @Serializable
    data object HandheldDanmakuSettings : Route

    @Serializable
    data class FullScreenDanmaku(
        val text: String,
        val fontScale: Float = 1f,
        val speedScale: Float = 1f,
        val textColorArgb: Int = 0xFFFFFFFF.toInt(),
        val backgroundColorArgb: Int = 0xFF000000.toInt(),
        val orientation: Int = 0, // 0 = landscape, 1 = portrait
        val motion: Int = 0,      // 0 = static, 1 = scrolling
        val blink: Boolean = false,
        val bold: Boolean = false,
        val shakeStrength: Float = 0f,
        val imageResId: Int = 0,
    ) : Route

    @Serializable
    data object Xiamen : Route

    @Serializable
    data object XiamenSettings : Route

    @Serializable
    data object FeedbackSettings : Route

    @Serializable
    data class StoreDetail(val itemJson: String) : Route

    /** 店铺照片子页面：把店铺的所有图片铺成网格，点图进全屏查看（共享元素） */
    @Serializable
    data class StorePhotos(val itemJson: String, val startIndex: Int = 0) : Route

    @Serializable
    data object DeviceRingtone : Route

    @Serializable
    data object XiaoAi : Route

    @Serializable
    data class SnackDetail(val itemJson: String) : Route

    @Serializable
    data object EventInfo : Route

    @Serializable
    data object MemorialDay : Route

    @Serializable
    data class EventLinkList(val linksJson: String, val eventName: String) : Route

    @Serializable
    data object ArticleRec : Route

    @Serializable
    data object Fanart : Route

    @Serializable
    data class FanartSpecialSection(val sectionTitle: String) : Route

    @Serializable
    data object FanartSearch : Route

    @Serializable
    data object Market : Route

    @Serializable
    data class MarketAppDetail(val itemJson: String) : Route

    @Serializable
    data class MarketResourceDetail(val resourceJson: String) : Route

    @Serializable
    data class MarketCategory(val title: String, val itemsJson: String) : Route

    @Serializable
    data object Club : Route

    @Serializable
    data object GroupRec : Route

    @Serializable
    data object MaoGuaiTown : Route

    /** 小镇助手（2026-10-31）：从毛怪小镇页拆分出的独立子页，内部连顶 tab = 首页/手册/更多 */
    @Serializable
    data object TownPlay : Route

    /** 桌面快捷方式进入的小镇助手（2026-11-01）：顶栏照常显示，只去掉顶部滑动 tab，改用首页底栏 */
    @Serializable
    data object TownPlayShortcut : Route

    @Serializable
    data object TownStatus : Route

    /** 小镇手册（2026-10-30）：渲染 mgtown.cn 手册站（VitePress）的任意文档页，url = 完整页面地址 */
    @Serializable
    data class TownGuide(val url: String) : Route

    @Serializable
    data object Wiki : Route

    @Serializable
    data object Links : Route

    @Serializable
    data class BiliLiveMonitor(val roomId: Long = 0L) : Route

    /**
     * 音频页「常规曲库 / 线下Live / 直播切片 / 语音素材」四行分类卡片的完整列表页
     * （2026-11-25 用户「点击之后可以进入一个新页面展示列表」）。
     * `category` 存 AudioCategory 的 name —— 用字符串省得给枚举加序列化器。
     */
    @Serializable
    data class HomeCategory(val category: String = "Library") : Route

    // ── Settings ──────────────────────────────────────────────────────────

    @Serializable
    data object Settings : Route

    @Serializable
    data object SettingsAccount : Route

    /** 同步设备列表 + 版本历史回滚（2026-12-08） */
    @Serializable
    data object SettingsSyncDevices : Route

    /** 可共享数据（账号页入口）：导出/导入 .mgaback 数据包 */
    @Serializable
    data object ShareableData : Route

    @Serializable
    data object SettingsTheme : Route

    @Serializable
    data object SettingsWidgets : Route

    @Serializable
    data object SettingsPreferences : Route

    @Serializable
    data object SettingsDownloads : Route

    @Serializable
    data object SettingsAudio : Route

    @Serializable
    data object SettingsSongCache : Route

    @Serializable
    data object SettingsPlaybackStyle : Route

    /** 播放样式详情页（皮肤预览轮播 + 编辑样式 / 立即使用），skin = [PlayerSkin.name] */
    @Serializable
    data class SettingsPlaybackStyleDetail(val skin: String) : Route

    /** 设置 → 音频 → 背屏样式（仅小米 17/18 Pro 系列定向显示，2026-12-15 用户要求） */
    @Serializable
    data object SettingsRearScreenStyle : Route

    @Serializable
    data object SettingsColdStorage : Route

    /** 设置 → 数据迁移（导出/导入本质数据 .zip，2026-11-25 用户要求） */
    @Serializable
    data object SettingsDataMigration : Route

    /** 设置 → 账号 → 年度总结（2026-12-06 用户「现在帮我做一下年度总结」） */
    @Serializable
    data object SettingsAnnualReview : Route

    @Serializable
    data object BlockedArtists : Route

    @Serializable
    data object FloatingLyrics : Route

    @Serializable
    data object SettingsTools : Route

    /** 设置 → 我的（2026-11-14：工具下面新增的分区，目前只有「隐藏tab」一个开关）。 */
    @Serializable
    data object SettingsMine : Route

    @Serializable
    data object SettingsPermissions : Route

    @Serializable
    data object SettingsLanguage : Route

    @Serializable
    data object SettingsUpdate : Route

    @Serializable
    data object SettingsMcp : Route

    /** 设置 → 问题反馈（日志录制 / Q群 / 邮箱 / 日志历史）。 */
    @Serializable
    data object SettingsFeedback : Route

    @Serializable
    data object ChangelogList : Route

    @Serializable
    data object OpenSourceLicenses : Route

    @Serializable
    data object Credits : Route

    @Serializable
    data object TermsOfService : Route

    @Serializable
    data object PrivacyPolicy : Route

    @Serializable
    data object Donate : Route

    // ── Component Demos ───────────────────────────────────────────────────

    @Serializable
    data object DemoListPage : Route

    @Serializable
    data object DemoContentPage : Route

    @Serializable
    data object DemoBottomSheet : Route

    @Serializable
    data object DemoPopup : Route

    // ── Mine / Cards ──────────────────────────────────────────────────────

    /**
     * 「我的」页小部件的子页面（2026-11-25 用户「我的页的小部件点进去也是」——
     * 要真正的整屏子页面，而不是只把首页右半边换掉）。
     *
     * 这三个页面原本只有 HomeScreen 内的形变浮层一种呈现，现在同时在主导航栈里注册一份：
     * 小部件点击走导航（整屏推入 + 预测性返回），形变浮层保留给别处仍在用的入口。
     */
    @Serializable
    data object MineFavoritesDetail : Route

    @Serializable
    data object MineHistoryDetail : Route

    @Serializable
    data object CardStyle : Route

    @Serializable
    data object ExchangeHistory : Route

    // 2026-12-12：ExchangeHistorySearch 路由已删除 —— 搜索改成交换记录页内的浮层
    // （与音乐收藏同一套 GlassSearchOverlay），不再需要独立页面。

    // ── Radar ─────────────────────────────────────────────────────────────

    @Serializable
    data object Radar : Route

    @Serializable
    data object RadarSettings : Route

    /** 雷达屏蔽名单（雷达设置二级页）：展示已屏蔽用户，可逐个解除屏蔽 */
    @Serializable
    data object RadarBlockList : Route

    @Serializable
    data class RadarPrivateChat(
        val peerUid: String,
        val peerName: String,
        val peerHost: String
    ) : Route

    /** 蓝牙页专属私聊页：定向发送一条擦肩留言（≤24 字/表情），不进聊天记录 */
    @Serializable
    data class RadarBleChat(
        val peerUid: String,
        val peerName: String
    ) : Route
}
