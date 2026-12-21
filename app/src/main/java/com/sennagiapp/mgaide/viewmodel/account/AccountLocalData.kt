package com.sennagiapp.mgaide.viewmodel.account

import com.sennagiapp.mgaide.viewmodel.xiamen.XiamenMarksController
import android.content.Context
import com.sennagiapp.mgaide.data.local.AppDatabase
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.viewmodel.cards.ExchangedCardHistory
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.viewmodel.MusicFavorites
import com.sennagiapp.mgaide.viewmodel.MusicPlaybackHistory
import java.io.File

internal class AccountLocalData(
    private val context: Context,
    private val favorites: MusicFavorites,
    private val history: MusicPlaybackHistory,
    private val cardHistory: ExchangedCardHistory,
    private val xiamen: XiamenMarksController,
    private val clearCurrentSong: () -> Unit,
) {
    fun hideOnLogout() {
        // 个人数据内存态（文件保留，供同账号重登恢复）
        favorites.keys = emptyList()
        favorites.radioIndices = emptyList()
        favorites.legacyFavoritesPendingResolve = emptyList()
        favorites.legacyFmFavoritesPendingResolve = emptyList()
        favorites.rawMusicItems = emptyList()
        history.resetAccountProjection(loaded = false)
        xiamen.hideOnLogout()
        cardHistory.hideOnLogout()
        clearCurrentSong()

        // 播放进度 prefs（避免未登录态恢复旧账号歌曲）
        context.getSharedPreferences(PrefsFiles.Music, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun reloadAfterLogin() {
        favorites.loadFavorites()
        history.loadListeningHistory()
        history.loadPlaybackHistory()
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    suspend fun discardPreviousUserData() {
        val filesDir = context.filesDir

        // 3. 交换名片与 web card
        runCatching { cardHistory.clearStoredCards() }
        runCatching { AppDatabase.getInstance(context).webCardDao().deleteAll() }
        context.getSharedPreferences(PrefsFiles.WebCard, Context.MODE_PRIVATE).edit().clear().apply()
        cardHistory.hideOnLogout()
        cardHistory.clearLegacyFiles()

        // 4. 收藏
        favorites.keys = emptyList()
        favorites.times = emptyMap()
        favorites.radioIndices = emptyList()
        favorites.legacyFavoritesPendingResolve = emptyList()
        favorites.legacyFmFavoritesPendingResolve = emptyList()
        favorites.rawMusicItems = emptyList()
        listOf(
            "favorites_keys_v3.json",
            "favorites_times_v1.json",
            "favorites_indices_v2.json",
            "favorites_pending_v2.json",
            "favorites_fm_indices_v2.json",
            "favorites_fm_pending_v2.json",
            "favorites.json",
            "favorites_fm.json"
        ).forEach { runCatching { File(filesDir, it).delete() } }

        // 5. 播放记录
        history.resetAccountProjection(loaded = true)
        // 事件表（听歌记录真身）一并清空；迁移标记删掉，之后如从云端恢复数据可重新迁移
        runCatching { history.playEventStore.clearAll() }
        listOf(
            "listening_history.json",
            "listening_history.json.bak",
            "listening_history.json.tmp",
            "playback_history.json",
            "playback_history.json.bak",
            "playback_history.json.tmp",
            "play_count_history.json",
            "play_count_history.json.bak",
            "play_count_history.json.tmp",
            "play_events_migrated_v1"
        ).forEach { runCatching { File(filesDir, it).delete() } }

        // 6. 厦门收藏
        xiamen.discardPreviousUserData()

        // 7. 应用使用统计
        context.getSharedPreferences("app_usage_stats", Context.MODE_PRIVATE).edit().clear().apply()

        // 8. 音乐播放状态
        context.getSharedPreferences(PrefsFiles.Music, Context.MODE_PRIVATE).edit().clear().apply()
        clearCurrentSong()

        // 9. B 站直播监控
        context.getSharedPreferences("bili_live_monitor", Context.MODE_PRIVATE).edit().clear().apply()
        runCatching { BiliLiveMonitorService.stop(context) }

        // 10. 反馈草稿
        context.getSharedPreferences("feedback_upload_prefs", Context.MODE_PRIVATE).edit().clear().apply()

        // 11. 观看记录
        runCatching { File(filesDir, "watched_episodes.json").delete() }

        // 12. 手持弹幕
        context.getSharedPreferences("handheld_danmaku_prefs", Context.MODE_PRIVATE).edit().clear().apply()

        // 13. 设备铃声
        context.getSharedPreferences("device_ringtone_prefs", Context.MODE_PRIVATE).edit().clear().apply()

        // 14. 捐赠绑定
        context.getSharedPreferences("donation_bind", Context.MODE_PRIVATE).edit().clear().apply()

        // 15. 图片缓存
        runCatching {
            val imageLoader = coil.Coil.imageLoader(context)
            imageLoader.diskCache?.clear()
            imageLoader.memoryCache?.clear()
        }
    }

    fun clearRadarData() {
        // 17. 雷达数据（2026-10-24 用户口径：之前登出清理漏了雷达，换账号登录后
        // 私聊/擦肩留言/对端档案会叠加显示上一个账号的数据）
        RadarChat.clearAll()
        RadarCaptureStore.clearAll(context)
        RadarPeerStore.clearAll(context)
        // 私聊媒体缓存（图片/语音落盘文件）随记录一并清理
        runCatching { RadarChat.mediaDir(context).deleteRecursively() }
    }
}
