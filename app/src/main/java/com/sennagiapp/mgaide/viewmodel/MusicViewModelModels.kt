package com.sennagiapp.mgaide.viewmodel

import android.Manifest
import androidx.media3.common.C
import com.google.gson.JsonElement
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.town.TownTransferRecord
import java.io.File
import okhttp3.HttpUrl

/**
 * 音频页下拉刷新的状态机（2026-11-04 用户口径）。
 *
 * 下拉后先检查本页各个云端 JSON 的内容新旧：
 *  - 全都没变 → 转圈的同时圈下显示「内容已最新」；
 *  - 有变化 → 「加载新内容中 (xx/xx)」，加载完变成「更新了 xx 首歌曲信息」。
 */
data class AudioPageRefreshState(
    val running: Boolean = false,
    /** 已检查完的 JSON 源个数（曲库 / 活动 / 切片 / 素材 / 专辑速推） */
    val progress: Int = 0,
    val total: Int = 0,
    /** 新增 + 字段有变化的歌曲数 */
    val changedCount: Int = 0,
    val hasChanges: Boolean = false,
    val finished: Boolean = false
)

typealias MgUserProfile = com.sennagiapp.mgaide.data.model.MgUserProfile

data class CardProfile(
    val residence: String = "",
    val message: String = "",
    val cardStyle: Int = 0,
    // When cardStyle == 3 (web card), this selects the concrete card by manifest id.
    val webCardId: String? = null
)

data class MgMaobaPost(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: String?,
    val likeCount: Int?,
    val replyCount: Int?,
    val imageUrls: List<String>,
    val postUrl: String
)

data class MvLanLinkedDevice(
        val id: String,
        val name: String,
        val type: String? = null,
        val lastSeenAt: Long = 0L,
        /** 对端 host 的 TCP 地址：断开通知要用，不能只依赖易失的发现列表。 */
        val hostAddress: String? = null,
        val tcpPort: Int? = null
    )

    internal enum class MvMusicCatalog(val code: String) {
        QUKU("q"),
        LIVE("l"),
        SLICE("s"),
        MATERIAL("m");

        companion object {
            fun fromSyncCode(code: Int): MvMusicCatalog? = when (code) {
                1 -> QUKU
                2 -> LIVE
                3 -> SLICE
                4 -> MATERIAL
                else -> null
            }
        }
    }

    internal data class MvFavoriteMusicKey(
        val catalog: MvMusicCatalog,
        val index: Int
    ) {
        fun encode(): String = "${catalog.code}:$index"

        companion object {
            fun parseOrNull(raw: String?): MvFavoriteMusicKey? {
                if (raw.isNullOrBlank()) return null
                val parts = raw.trim().split(":", limit = 2)
                if (parts.size != 2) return null
                val catalog = MvMusicCatalog.entries.firstOrNull { it.code == parts[0] } ?: return null
                val index = parts[1].toIntOrNull() ?: return null
                return MvFavoriteMusicKey(catalog, index)
            }
        }
    }

    internal data class MvExchangedCardDelete(
        val id: String,
        val exchangeDate: Long = 0L,
        val deletedAt: Long
    )

    data class MvUiGeoInfo(
        val address: String?,
        val latitude: Double?,
        val longitude: Double?
    )

    enum class MvHistoryViewMode {
        DAY, WEEK, MONTH, YEAR
    }

    data class MvExtendedHistoryStats(
        val totalDurationMs: Long = 0,
        val totalPlayCount: Int = 0,
        val totalPlayCountAll: Int = 0,
        val timeDistribution: Map<String, Int> = emptyMap(),
        val topSongs: List<Pair<MusicItem, Int>> = emptyList(), // Song -> Count
        val mostPlayedSong: Pair<MusicItem, Int>? = null,
        val dailyDurations: Map<java.time.DayOfWeek, Float> = emptyMap(), // For Week View Bar Chart (Hours)
        val monthlyTopSongs: Map<java.time.Month, Pair<MusicItem, Int>> = emptyMap(), // For Year View Grid
        val songPlayCounts: Map<String, Int> = emptyMap()
    )

typealias MvPlaybackRecord = com.sennagiapp.mgaide.data.model.PlaybackRecord

/** 历史事件表里的歌手快照与曲库条目歌手是否同一个人（纯函数，单测锁口径） */
internal fun matchHistoryArtist(eventArtist: String, itemArtist: String): Boolean =
    com.sennagiapp.mgaide.data.history.matchHistoryArtist(eventArtist, itemArtist)

    data class MvListeningStatistics(
        val totalDurationMs: Long = 0,
        val totalSongsPlayed: Int = 0,
        val totalUniqueSongs: Int = 0,
        val timeDistribution: Map<String, Int> = emptyMap(), // "Morning" -> Count
        val songPlayCounts: Map<String, Int> = emptyMap() // "index" or "stableKey" -> Count
    )

    data class MvMonthListeningSummary(
        val durationMs: Long = 0,
        val playCount: Int = 0
    )

    internal data class MvCloudAlbum(
        val albumname: String? = null,
        val tips: String? = null,
        val cover: String? = null,
        val time: String? = null,
        val picture: MvCloudPicture? = null,
        val lyricBook: JsonElement? = null,
        val video: MvCloudVideo? = null,
        val staff: String? = null,
        val songs: List<MusicItem>? = null
    )

    internal data class MvCloudPicture(
        val picLink: JsonElement? = null
    )

    internal data class MvCloudVideo(
        val bvId: String? = null,
        val link: String? = null,
        val title: String? = null,
        val videoCover: String? = null,
        val videoList: List<MvCloudVideoEntry>? = null
    )

    internal data class MvCloudVideoEntry(
        val bvId: String? = null,
        val link: String? = null,
        val title: String? = null,
        val videoCover: String? = null
    )

    data class MvCategorizedSearchResult(
        val songs: List<MusicItem> = emptyList(),
        val materials: List<MusicItem> = emptyList(),
        val albums: List<AlbumData> = emptyList(),
        val favorites: List<MusicItem> = emptyList(),
        val fms: List<MusicItem> = emptyList(),
    )

    internal data class MvPrefEntry(
        val key: String,
        val type: String,
        val value: String
    )

    internal data class MvCloudSyncPullResponse(
        val favoritesKey: List<String>? = null,
        val favoritesIndex: List<Int>? = null,
        val fmFavoritesIndex: List<Int>? = null,
        val favorites: List<MusicItem>? = null,
        val fmFavorites: List<MusicItem>? = null,
        val favoritesUpdatedAt: Long? = null,
        /**
         * 收藏时间（key → 首次收藏时刻 ms，2026-11-13）。
         * ⚠️ 可空：旧载荷没有这个字段（裸 Gson 不执行 Kotlin 默认值），缺省时按 key 顺序合成。
         */
        val favoriteTimes: Map<String, Long>? = null,
        /**
         * 收藏墓碑（key → 取消收藏时刻 ms，2026-12-02）。
         *
         * 没有它时「云端删了这首」和「云端从没见过这首」在数据上完全等价，只能 fail-safe
         * 取并集 —— 用户取消收藏永远传不出去，下次同步又被并回来。规则见
         * `data/sync/FavoriteMerge.kt`。
         * ⚠️ 可空：旧载荷没有这个字段（裸 Gson 不执行 Kotlin 默认值），缺省视为「没有墓碑」。
         */
        val favoriteTombstones: Map<String, Long>? = null,
        /**
         * 「最后添加时刻」（key → 最后一次收藏时刻 ms，2026-12-02）：与 [favoriteTombstones]
         * 配对使用，判据是 `deletedAt > addedAt`。**不能**拿 [favoriteTimes] 代替 ——
         * 那个是首次收藏时刻、合并时取 min，会把「删了又加回来」判成「删除仍生效」。
         * ⚠️ 可空：旧载荷没有这个字段，缺省按 0 处理（历史墓碑继续有效）。
         */
        val favoriteAddedAt: Map<String, Long>? = null,
        val fmFavoritesUpdatedAt: Long? = null,
        val exchangedCards: List<IdentityCard>? = null,
        val exchangedCardsUpdatedAt: Long? = null,
        val exchangedCardDeletes: List<MvExchangedCardDelete>? = null,
        val exchangedCardDeletesUpdatedAt: Long? = null,
        val webCards: List<MvWebCardSyncEntry>? = null,
        val webCardsUpdatedAt: Long? = null,
        val cardProfile: CardProfile? = null,
        val cardProfileUpdatedAt: Long? = null,
        val mgUid: String? = null,
        val mgUsername: String? = null,
        val mgAvatarUrl: String? = null,
        val mgProfileUpdatedAt: Long? = null,
        val mgProfileJson: String? = null,
        val xiamenMarkIds: List<String>? = null,
        val xiamenMarkKeys: List<String>? = null,
        val xiamenMarkDeletes: List<XiamenMarkDelete>? = null,
        val xiamenMarkDeletesUpdatedAt: Long? = null,
        val xiamenMarks: List<XiamenMarkedStore>? = null,
        val xiamenMarksUpdatedAt: Long? = null,
        val appUsageStats: List<MvPrefEntry>? = null,
        val appUsageUpdatedAt: Long? = null,
        val listeningHistory: Map<String, Long>? = null,
        val playbackHistory: List<MvPlaybackRecord>? = null,
        val listeningStatsUpdatedAt: Long? = null,
        val donationBindName: String? = null,
        val donationBindAmount: Double? = null,
        val donationBindRank: Int? = null,
        val donationBindUpdatedAt: Long? = null,
        val audioSettings: MvWebDavSettingsPart? = null,
        val radar: MvWebDavRadarPart? = null,
        /**
         * 「我的」页小部件布局（2026-11-13 WebDAV 云同步前置）。
         *
         * 内置的新手引导 / 使用常识测试**不在**里面：它们由本机决定，重装后必须重新补在
         * home（custom tab）最前面两位，只有用户手动再添加的那一份才算用户条目。
         * ⚠️ 可空：旧载荷没有这段，裸 Gson 不执行 Kotlin 默认值。
         */
        val mineWidgetLayout: com.sennagiapp.mgaide.data.mine.MineWidgetLayoutDoc? = null,
        val mineWidgetLayoutUpdatedAt: Long? = null,
        /**
         * 用户歌单（2026-12-19 用户「新增一下歌单云同步能力」）。
         *
         * 合并规则见 `data/sync/PlaylistMerge.kt`：歌单层按 id 对齐 + 墓碑传播删除，
         * 内容层整个歌单按 [com.sennagiapp.mgaide.data.sync.PlaylistSyncEntry.updatedAt] LWW。
         * 三条链路（云 / WebDAV / 局域网）同一份结构。
         * ⚠️ 可空：旧载荷没有这段，裸 Gson 不执行 Kotlin 默认值。
         */
        val playlists: List<com.sennagiapp.mgaide.data.sync.PlaylistSyncEntry>? = null,
        /** 歌单墓碑 id → 删除时刻：没有它「删除歌单」传不出去，下次同步又被并回来。 */
        val playlistTombstones: Map<String, Long>? = null,
        /**
         * 小镇助手「近期交易」（2026-11-14 加进 WebDAV/局域网同步）。
         *
         * 网关没有流水接口，记录是双方各自本地留的 append-only 事件：合并侧用并集去重，
         * 不看时间戳（两台设备记的是不同的笔，整份覆盖会丢记录）。
         * ⚠️ 可空：旧载荷没有这段，裸 Gson 不执行 Kotlin 默认值。
         */
        val townTransfers: List<TownTransferRecord>? = null,
        /** 推送方设备身份（2026-11-11）：局域网/云端载荷带上是哪台设备，便于日后按设备归属 */
        val device: MvDeviceInfo? = null,
        /**
         * 服务端「自 since 之后没有变化」的短路标记（2026-12-08）。
         *
         * 服务端在这种情况下只回 `{"notModified":true,"serverTime":N}`，**不带任何分区**。
         * 缺这个字段时裸 Gson 会把响应解析成「所有分区都是 null 的空包」，
         * 于是 `shouldPush` 里 `local > remote(0)` 全部成立 → 每次同步都全量重推一遍。
         *
         * ⚠️ 可空：旧服务端不返回它，缺省按 false（当作有新数据）处理。
         */
        val notModified: Boolean? = null,
        val serverTime: Long? = null
    )

    /**
     * 服务端判定「没有变化」。
     *
     * 判据是 [MvCloudSyncPullResponse.notModified] 为 true，或者响应体里
     * 一个分区字段都没有 —— 后者兼容那些回了空 JSON 的服务端实现。
     *
     * ⚠️ 2026-12-08 审查：字段清单必须与载荷**完全一致**。
     *
     * 这里漏一个字段，后果是那个分区**永久拉不下来**：
     *   ① 另一台设备只改了雷达备注（或音频设置/小镇交易/打赏绑定/网页卡…），
     *      服务端返回的包里只有那几个字段；
     *   ② 本判据发现「收藏/历史/卡面/设置/雷达」都是 null → 判成 notModified；
     *   ③ `runCloudSync` 直接把 since 推进到 serverTime 并 return UP_TO_DATE；
     *   ④ 那个分区的内容被跳过，而且 since 已推进，下次也不会再拉它。
     * 旧清单只覆盖了 10 个字段，载荷有 40+ 个 —— 上面这条路是常态而非边界。
     */
    internal fun MvCloudSyncPullResponse?.isNotModified(): Boolean {
        if (this == null) return false
        if (notModified == true) return true
        return favoritesKey == null &&
            favoritesIndex == null &&
            favorites == null &&
            fmFavorites == null &&
            fmFavoritesIndex == null &&
            favoriteTimes == null &&
            favoriteTombstones == null &&
            favoriteAddedAt == null &&
            playbackHistory == null &&
            listeningHistory == null &&
            listeningStatsUpdatedAt == null &&
            exchangedCards == null &&
            exchangedCardsUpdatedAt == null &&
            exchangedCardDeletes == null &&
            exchangedCardDeletesUpdatedAt == null &&
            webCards == null &&
            webCardsUpdatedAt == null &&
            cardProfile == null &&
            cardProfileUpdatedAt == null &&
            mgUid == null &&
            mgUsername == null &&
            mgAvatarUrl == null &&
            mgProfileJson == null &&
            mgProfileUpdatedAt == null &&
            xiamenMarks == null &&
            xiamenMarkIds == null &&
            xiamenMarkKeys == null &&
            xiamenMarkDeletes == null &&
            xiamenMarksUpdatedAt == null &&
            xiamenMarkDeletesUpdatedAt == null &&
            appUsageStats == null &&
            appUsageUpdatedAt == null &&
            donationBindName == null &&
            donationBindRank == null &&
            donationBindUpdatedAt == null &&
            audioSettings == null &&
            radar == null &&
            mineWidgetLayout == null &&
            mineWidgetLayoutUpdatedAt == null &&
            playlists == null &&
            playlistTombstones == null &&
            townTransfers == null
    }

    /**
     * 设备身份（2026-11-11）：id 稳定不变，名称/类型用户可改。
     * ⚠️ 全部可空：裸 Gson 不执行 Kotlin 默认值，旧载荷缺字段时会是 null，用之前必须判空。
     */
    internal data class MvDeviceInfo(
        val id: String? = null,
        val name: String? = null,
        val kind: String? = null
    )

    internal data class MvWebCardSyncEntry(
        val style: Int,
        val id: String? = null,
        val manifestUrl: String? = null,
        val manifestJson: String? = null
    )

    internal data class MvCloudSyncPushRequest(
        val uid: String,
        val favoritesKey: List<String>,
        val favoritesIndex: List<Int>,
        val fmFavoritesIndex: List<Int>,
        val favorites: List<MusicItem>,
        val fmFavorites: List<MusicItem>,
        val favoritesUpdatedAt: Long,
        /** 收藏时间（key → ms）：与 favoritesKey 一起上传，保证各设备「添加时间」顺序一致。 */
        val favoriteTimes: Map<String, Long> = emptyMap(),
        /**
         * 收藏墓碑（key → 取消收藏时刻 ms，2026-12-02）：让「删除」成为可比较的事件，
         * 否则取消收藏传不出去。见 `data/sync/FavoriteMerge.kt`。
         * 默认空表 —— 旧服务端不认识这个字段时忽略即可，不影响其余载荷。
         */
        val favoriteTombstones: Map<String, Long> = emptyMap(),
        /**
         * 「最后添加时刻」（key → 最后一次收藏时刻 ms，2026-12-02）：与 [favoriteTombstones]
         * 配对，判据 `deletedAt > addedAt`。见 `data/sync/FavoriteMerge.kt`。
         */
        val favoriteAddedAt: Map<String, Long> = emptyMap(),
        val fmFavoritesUpdatedAt: Long,
        val exchangedCards: List<IdentityCard> = emptyList(),
        val exchangedCardsUpdatedAt: Long = 0L,
        val exchangedCardDeletes: List<MvExchangedCardDelete> = emptyList(),
        val exchangedCardDeletesUpdatedAt: Long = 0L,
        val cardProfile: CardProfile = CardProfile(),
        val cardProfileUpdatedAt: Long = 0L,
        val mgUid: String? = null,
        val mgUsername: String? = null,
        val mgAvatarUrl: String? = null,
        val mgProfileUpdatedAt: Long = 0L,
        val mgProfileJson: String? = null,
        val xiamenMarkIds: List<String> = emptyList(),
        val xiamenMarkKeys: List<String> = emptyList(),
        val xiamenMarkDeletes: List<XiamenMarkDelete> = emptyList(),
        val xiamenMarkDeletesUpdatedAt: Long = 0L,
        val xiamenMarks: List<XiamenMarkedStore> = emptyList(),
        val xiamenMarksUpdatedAt: Long = 0L,
        val appUsageStats: List<MvPrefEntry> = emptyList(),
        val appUsageUpdatedAt: Long = 0L,
        val listeningHistory: Map<String, Long> = emptyMap(),
        val playbackHistory: List<MvPlaybackRecord> = emptyList(),
        val listeningStatsUpdatedAt: Long = 0L,
        /**
         * 「我的」页小部件布局（卡面）。
         *
         * 2026-12-01 补：Pull 响应早就有这个字段（`mineWidgetLayout`），但 Push 请求一直
         * 没带 —— 云端同步链路上这份数据从来没上传过，另外两条链路（WebDAV / 局域网）
         * 的载荷里都有。默认 null，旧服务端忽略未知字段不受影响。
         */
        val mineWidgetLayout: com.sennagiapp.mgaide.data.mine.MineWidgetLayoutDoc? = null,
        val mineWidgetLayoutUpdatedAt: Long = 0L,
        /** 推送方设备身份（2026-11-11）：服务端可忽略，仅用于对端/年度总结按设备归属 */
        val device: MvDeviceInfo? = null,
        /**
         * 10 = 带 favoriteTimes（2026-11-13 收藏时间）。
         *
         * ⚠️ 加了 mineWidgetLayout 字段但**不升版本号**：服务端按这个值做兼容判断，
         * 升到 11 有可能被旧服务端当作不认识的版本拒收（整包 push 失败，比丢卡面严重得多）。
         * 卡面字段是纯增量、服务端不认识也只是忽略，不升版本更安全。
         */
        val schemaVersion: Int = 10
    )

    internal data class MvCloudSyncPushResponse(
        val ok: Boolean? = null,
        val serverTime: Long? = null
    )

    /**
     * 设置项同步分区（音频页 8 项 + 打赏须知确认位）：
     * u[key] = updatedAt（缺失/0 = 未动过的默认值，同步时跳过），
     * v[key] = 编码后的值（Bool "true"/"false"，blocked_artists 原样换行分隔，枚举为原始名）。
     */
    internal data class MvWebDavSettingsPart(
        val u: Map<String, Long> = emptyMap(),
        val v: Map<String, String> = emptyMap()
    )
    /**
     * 雷达页同步分区：捕获记录 + 雷达设置 + 私聊记录（文字/表情全量；媒体已占位化，
     * 只保留 UI 表现数据，不含媒体字节）。
     * u = 捕获/聊天整体 updatedAt（文件 mtime 最大值）；pu = 设置 updatedAt（盖戳合并）。
     */
    internal data class MvWebDavRadarPart(
        val u: Long = 0L,
        val pu: Long = 0L,
        val cap: String? = null,
        val pref: Map<String, String>? = null,
        val chat: Map<String, String>? = null,
        /** 捕获记录删除墓碑：key=uid@capturedAt，deletedAt=删除时刻（最后写入胜出） */
        val capDel: List<MvRadarCaptureDelete>? = null,
        /**
         * 私聊备注（2026-12-08 用户「雷达页的私聊右上角的设置里面有个备注，有没有做云同步
         * 处理的，没有的话请帮我做上」）：uid → 备注文本。
         *
         * 只同步**备注**，不同步 name/avatarUrl —— 后两者是服务器下发的对端资料，
         * 各设备自己 upsert 即可，跟着同步反而会用旧值盖掉新值。
         * 合并按 uid 并集，同 uid 取 [remarkAt] 里时间戳较新的一侧（逐条最后写入胜出），
         * 这样「A 机改备注、B 机没改」不会被 B 的旧值覆盖，两边都改则新改的赢。
         */
        val remark: Map<String, String>? = null,
        /** 备注的逐条时间戳：uid → 写入时刻，与 [remark] 同 key 集合 */
        val remarkAt: Map<String, Long>? = null
    )

    internal data class MvRadarCaptureDelete(
        val key: String,
        val deletedAt: Long
    )
