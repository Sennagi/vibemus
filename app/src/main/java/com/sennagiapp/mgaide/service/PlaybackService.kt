package com.sennagiapp.mgaide.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.common.MediaMetadata
import android.content.Context
import android.os.Bundle
import coil.imageLoader
import coil.request.ImageRequest
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.sennagiapp.mgaide.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

import androidx.core.graphics.drawable.toBitmap

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var bitmapLoader: CoilBitmapLoader? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var exoPlayer: ExoPlayer
    /** 淡入淡出偏好监听反注册（onDestroy 调用） */
    private var unregisterPauseFadePref: (() -> Unit)? = null
    /** 「允许同时播放」偏好监听反注册（onDestroy 调用） */
    private var unregisterAllowConcurrentPref: (() -> Unit)? = null

    companion object {
        /** 乱序模式「加入下一首」：把新加的窗口提升为 shuffle 序列中当前窗口的紧后面。
         *  参数：current_index（当前窗口线性 index）/ added_index（新加窗口线性 index）。
         *  必须走自定义命令：MediaController 没有 setShuffleOrder，只有服务端 ExoPlayer 能重建序列。 */
        const val ACTION_PROMOTE_NEXT_IN_SHUFFLE = "com.sennagiapp.mgaide.PROMOTE_NEXT_IN_SHUFFLE"

        /** 车机歌词：把当前条目的会话元数据改为歌词行（TITLE=歌词行，ARTIST=歌名 · 歌手）。
         *  参数：title（歌词行，恢复时传歌名）/ artist。
         *  必须由服务端直接对 ExoPlayer 调 replaceMediaItem：MediaController.replaceMediaItem
         *  走 session 的条目解析链（remove+add 重建窗口），对正在播放的条目会把当前索引
         *  弹到别的条目（实测 #3↔#0 乒乓），进而让 VM 误判换曲 → 歌词/进度/封面跟着抖。
         *  服务端直接替换只换元数据、窗口 UID 不变，不触发换曲（官方 demo 已验证）。 */
        const val ACTION_SET_CAR_LYRICS_METADATA = "com.sennagiapp.mgaide.SET_CAR_LYRICS_METADATA"
    }

    override fun onCreate() {
        super.onCreate()
        // 拔出有线耳机 / 断开蓝牙耳机时自动暂停播放
        // 网易云播客直链按需解析：ExoPlayer 打开 outer/url 时才跟随重定向取 CDN 直链
        // （点播哪首解析哪首，秒开；队列构建零网络请求）。其它 URI 原样透传。
        val upstreamFactory = androidx.media3.datasource.DefaultDataSource.Factory(this)
        val resolvingFactory = androidx.media3.datasource.DataSource.Factory {
            NeteaseResolvingDataSource(upstreamFactory.createDataSource())
        }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(resolvingFactory))
            .setHandleAudioBecomingNoisy(true)
            // 音频焦点（2026-10-30 用户口径："新增一个播放功能，允许同时播放，默认关闭，
            // 关闭时其它应用播放时自动停止本应用播放"）：
            // - 关闭（默认）：托管焦点 → 来电响铃与通话中（TRANSIENT 焦点丢失）自动暂停，
            //   通话结束焦点归还自动续播；长时间失焦（其它播放器抢占）暂停且不自动恢复。
            // - 开启「允许同时播放」：handleAudioFocus=false，既不申请也不响应焦点，
            //   与其它应用同时出声（来电/导航等瞬时抢占也不再自动暂停，设置项摘要已说明）。
            // 切换开关实时生效（下方 AllowConcurrentPlaybackPref.registerListener）。
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ !com.sennagiapp.mgaide.ui.settings.AllowConcurrentPlaybackPref.read(this)
            )
            .build()
        exoPlayer = player

        // 播放/暂停音量淡入淡出（2026-10-30 用户反馈"淡入淡出只有程序内生效，后台系统控制失效"）：
        // 淡入淡出下沉到服务端**常驻**生效。此前只挂在应用内播放/暂停按钮上（每次点击临时建
        // 一个 fade 实例），而系统通知栏/耳机等外部控制经 MediaSession 直接命中服务端播放器，
        // 应用在后台时完全不经过应用侧代码。
        // 实现方式：在会话播放器（ForwardingPlayer）的 play/pause/setPlayWhenReady 入口拦截——
        // 所有来自通知栏/耳机/应用内按钮的播放暂停都会走到这里，先把音量拉到 0 再真正暂停
        // （或先置 0 再播放拉起），**在暂停发生之前**完成渐变，没有"恢复播放再淡出"的状态回弹。
        // 来电压制、拔耳机等系统强制暂停由 ExoPlayer 内部直接改 playWhenReady、不经过这个
        // 入口，不会被淡出，也不会反过来恢复播放跟抢占方抢焦点。
        // 开关实时读偏好（编辑面板/设置页切换立即生效，后台亦然）。
        val serviceFade = com.sennagiapp.mgaide.ui.components.playback.PlaybackVolumeFade(
            player = player,
            scope = serviceScope,
        )
        val pauseFadePref = com.sennagiapp.mgaide.ui.settings.PlaybackPauseFadePref
        serviceFade.setEnabled(pauseFadePref.read(this))
        unregisterPauseFadePref = pauseFadePref.registerListener(this) { enabled ->
            serviceFade.setEnabled(enabled)
        }

        // 「允许同时播放」实时跟随（2026-10-30）：切换开关后**正在播放的会话立即生效**，
        // 不用重启服务。切到"允许"→ setAudioAttributes(handleAudioFocus=false) 放弃焦点托管
        //（此后其它应用可以同时出声）；切回"禁止"→ 重新托管焦点（立即向系统申请焦点，
        // 若此时已有其它应用在播，则拿到的可能只是短暂焦点、对方也被通知失焦）。
        unregisterAllowConcurrentPref = com.sennagiapp.mgaide.ui.settings.AllowConcurrentPlaybackPref
            .registerListener(this) { allowConcurrent ->
                player.setAudioAttributes(
                    androidx.media3.common.AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    /* handleAudioFocus = */ !allowConcurrent
                )
            }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val forwardingPlayer = object : androidx.media3.common.ForwardingPlayer(player) {
            /** 未登录每日播放限制（2026-12-16）：通知栏/耳机等外部起播绕过控制器时在此兜底。
             *  已由控制器计过额的同一首会命中 ALLOW_SAME_DAY，不重复占额度。 */
            private fun servicePlayAllowed(): Boolean {
                val key = currentMediaItem?.mediaId?.substringBefore("#").orEmpty()
                if (key.isEmpty()) return true
                val ok = com.sennagiapp.mgaide.data.playback.PlaybackLimit.tryConsume(
                    this@PlaybackService, key
                )
                if (!ok) android.util.Log.i("PlaybackService", "未登录每日播放上限拦截: $key")
                return ok
            }

            override fun play() {
                if (!servicePlayAllowed()) return
                serviceFade.togglePlayPause(play = true)
            }

            override fun pause() {
                serviceFade.togglePlayPause(play = false)
            }

            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady && !servicePlayAllowed()) return
                serviceFade.togglePlayPause(play = playWhenReady)
            }

            override fun seekToPrevious() {
                if (player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                } else {
                    if (player.mediaItemCount > 0) {
                        player.seekTo(player.mediaItemCount - 1, 0)
                    }
                }
            }
        }

        val loader = CoilBitmapLoader(this).also { bitmapLoader = it }
        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(pendingIntent)
            .setBitmapLoader(loader)
            .setCallback(SessionCallback())
            .build()
            
        val notificationProvider = DefaultMediaNotificationProvider(this)
        notificationProvider.setSmallIcon(com.sennagiapp.mgaide.R.mipmap.ic_launcher_round)
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    /** 会话回调：放行自定义命令并在服务端重建 shuffle 序列 */
    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(ACTION_PROMOTE_NEXT_IN_SHUFFLE, Bundle.EMPTY))
                .add(SessionCommand(ACTION_SET_CAR_LYRICS_METADATA, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_SET_CAR_LYRICS_METADATA) {
                // 服务端直接替换当前条目元数据：只改 MediaMetadata，窗口 UID 不变，
                // 不产生换曲事件、不触发 re-prepare（替代 MediaController.replaceMediaItem 的乒乓路径）。
                val title = args.getString("title")
                val artist = args.getString("artist")
                val item = exoPlayer.currentMediaItem
                if (item != null && !title.isNullOrEmpty()) {
                    val metadata = item.mediaMetadata.buildUpon()
                        .setTitle(title)
                        .setArtist(artist ?: item.mediaMetadata.artist?.toString())
                        .build()
                    if (item.mediaMetadata.title?.toString() != title ||
                        item.mediaMetadata.artist?.toString() != artist
                    ) {
                        exoPlayer.replaceMediaItem(
                            exoPlayer.currentMediaItemIndex,
                            item.buildUpon().setMediaMetadata(metadata).build()
                        )
                    }
                }
                return com.google.common.util.concurrent.Futures.immediateFuture(
                    SessionResult(SessionResult.RESULT_SUCCESS)
                )
            }
            if (customCommand.customAction == ACTION_PROMOTE_NEXT_IN_SHUFFLE) {
                val currentIndex = args.getInt("current_index")
                val addedIndex = args.getInt("added_index")
                val count = exoPlayer.mediaItemCount
                if (addedIndex in 0 until count && currentIndex in 0 until count) {
                    // 新序列：当前窗口 → 新加窗口 → 其余窗口随机。
                    // 当前=新加（空列表首个）时序列只含新窗口
                    val order = if (currentIndex == addedIndex) {
                        intArrayOf(addedIndex)
                    } else {
                        val others = (0 until count).filter { it != currentIndex && it != addedIndex }.shuffled()
                        intArrayOf(currentIndex, addedIndex) + others.toIntArray()
                    }
                    exoPlayer.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(order, System.nanoTime()))
                }
                return com.google.common.util.concurrent.Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    override fun onDestroy() {
        unregisterPauseFadePref?.invoke()
        unregisterPauseFadePref = null
        unregisterAllowConcurrentPref?.invoke()
        unregisterAllowConcurrentPref = null
        bitmapLoader?.release()
        bitmapLoader = null
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_PLAY_PAUSE" -> {
                mediaSession?.player?.let { player ->
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        player.play()
                    }
                }
            }
            "ACTION_NEXT" -> {
                mediaSession?.player?.let { player ->
                    if (player.hasNextMediaItem()) {
                        player.seekToNext()
                    }
                }
            }
            "ACTION_PREVIOUS" -> {
                mediaSession?.player?.let { player ->
                    if (player.hasPreviousMediaItem()) {
                        player.seekToPreviousMediaItem()
                    } else {
                        if (player.mediaItemCount > 0) {
                            player.seekTo(player.mediaItemCount - 1, 0)
                        }
                    }
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    // Custom BitmapLoader using shared Coil ImageLoader
    @androidx.annotation.OptIn(UnstableApi::class)
    private inner class CoilBitmapLoader(private val context: android.content.Context) : BitmapLoader {
        private val executor = Executors.newSingleThreadExecutor()

        fun release() {
            executor.shutdownNow()
        }

        override fun supportsMimeType(mimeType: String): Boolean {
            return true
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            executor.submit {
                try {
                    val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                    future.set(bitmap)
                } catch (e: Exception) {
                    future.setException(e)
                }
            }
            return future
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val future = SettableFuture.create<Bitmap>()
            serviceScope.launch {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(uri)
                        .allowHardware(false) // Important for Bitmap usage in Notification
                        .build()
                    val result = context.imageLoader.execute(request)
                    if (result.drawable != null) {
                         future.set(result.drawable!!.toBitmap())
                    } else {
                        future.setException(Exception("Drawable is null"))
                    }
                } catch (e: Exception) {
                    future.setException(e)
                }
            }
            return future
        }
    }
}
