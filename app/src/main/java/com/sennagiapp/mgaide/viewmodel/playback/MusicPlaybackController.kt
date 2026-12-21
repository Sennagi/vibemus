package com.sennagiapp.mgaide.viewmodel.playback

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.sennagiapp.mgaide.data.local.AppDispatchers
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.playback.getPlaybackSpeed
import com.sennagiapp.mgaide.service.PlaybackService
import com.sennagiapp.mgaide.viewmodel.MusicLibraryIndex
import com.sennagiapp.mgaide.viewmodel.MusicPlaybackHistory
import com.sennagiapp.mgaide.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class MusicPlaybackController(
    private val app: Application,
    private val scope: CoroutineScope,
    private val history: MusicPlaybackHistory,
    private val libraryIndex: MusicLibraryIndex,
    private val coldSongs: StateFlow<Map<String, Long>>,
    private val favoriteTracks: () -> List<MusicItem>,
    private val applyCachedLocalRefs: (MusicItem) -> MusicItem,
    private val onSongPlayed: (MusicItem) -> Unit,
    private val isNetworkAvailable: () -> Boolean,
    reportError: (String) -> Unit,
) {
    /** 播放倍速（Melox playbackSpeed 口径，编辑面板「功能」）。默认 1.0。 */
    val playbackSpeed = MutableStateFlow(readPlaybackSpeedPref())

    private fun readPlaybackSpeedPref(): Float = getPlaybackSpeed(app)

    /**
     * 把持久化的倍速应用到当前 MediaController。
     * 面板改档位后由宿主回调；MediaController 连接成功后也要应用一次（initializePlayer）。
     */
    fun applyPlaybackSpeed() {
        val speed = readPlaybackSpeedPref()
        playbackSpeed.value = speed
        runCatching { mediaController?.setPlaybackSpeed(speed) }
    }

    /**
     * 哔哩哔哩观看记录同步（2026-11-09 用户口径：扫码登录后自动生效，不做开关）。
     * 未登录 / 曲目无 BV 号时 [BiliHistoryReporter.onPlaybackProgress] 首行即返回，
     * 常规播放路径上只剩一次判空的开销。
     */
    private val biliHistoryReporter: com.sennagiapp.mgaide.data.bili.BiliHistoryReporter by lazy {
        com.sennagiapp.mgaide.data.bili.BiliHistoryReporter(app)
    }

    /**
     * 网易云「听歌记录 / 听歌排行」上报（2026-11-15 用户口径：不要走开放平台审核，
     * 直接让播过的歌登记进账号的听歌记录）。
     *
     * 未登录 / 未开启 / 搜不到网易云版本时首行即返回，常规播放路径上只剩一次判空开销。
     */
    private val neteaseReporter: com.sennagiapp.mgaide.data.netease.NetEaseReporter by lazy {
        com.sennagiapp.mgaide.data.netease.NetEaseReporter(app)
    }

    // Player State
    private val _currentSong = MutableStateFlow<MusicItem?>(null)

    val currentSong: StateFlow<MusicItem?> = _currentSong.asStateFlow()

    // 展示用曲目（抗抖）：**UI 只消费这个流**。
    // 当前曲目在播放途中会被「曲库富化 / 缓存回填 / 车机歌词改写元数据 / 播放列表重建」
    // 反复写成新对象，极端情况下 key 会在两个值之间交替。若 UI 直接消费 currentSong，
    // 播放页封面转场与歌名、首页头图都会随之反复重启 —— 视觉上是"专辑图和歌名在上一首/
    // 下一首之间一直闪"，而音频完全正常。这里做两道收敛：同身份去重 + 短时间去抖。
    private val _displaySong = MutableStateFlow<MusicItem?>(null)

    val displaySong: StateFlow<MusicItem?> = _displaySong.asStateFlow()

    // 歌名/歌手秒切流（2026-12-19 用户「用户快速切换时，我们的逻辑是封面可以不跟着一起换，
    // 停下来再换。但是歌名你得做秒切，不然用户不知道自己切到哪一首了」）：
    // 与 [displaySong] 的区别只有一处——**不做 300ms 去抖**，收到换曲立刻提交。
    // 对账逻辑保留（只接受与播放器当前条目匹配的歌）：快切风暴里 _currentSong 可能被
    // 回声回调写旧，不校验会把上一首的歌名闪回来；对账不上的直接丢弃、等下一个值。
    // 封面、歌词等重组代价高的仍走 [displaySong] 去抖流。
    private val _displayTitleSong = MutableStateFlow<MusicItem?>(null)

    val displayTitleSong: StateFlow<MusicItem?> = _displayTitleSong.asStateFlow()

    private val _currentPlaylist = MutableStateFlow<List<MusicItem>>(emptyList())

    val currentPlaylist: StateFlow<List<MusicItem>> =
        combine(_currentPlaylist, coldSongs) { playlist, cold ->
            val now = System.currentTimeMillis()
            playlist.filter { item ->
                val key = item.stableKey()
                key !in cold || cold[key] ?: 0L <= now
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _isPlaying = MutableStateFlow(false)

    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /**
     * 播放/暂停点击的序号：每次 [togglePlayPause] 自增。
     *
     * 用来让「1.2s 后按播放器真值自愈」的兜底任务失效 —— 期间用户又点过，
     * 老任务就不能再拿真值去覆盖新意图（否则连点两下会被前一次的回写打回原形）。
     */
    private var playPauseToggleSeq = 0L

    // 播放意图态：playWhenReady 且未空闲/结束（缓冲、卡顿也算“在播”）——
    // 供封面缩放等动效使用，避免缓冲时被 isPlaying=false 误判成暂停
    private val _isPlaybackIntended = MutableStateFlow(false)

    val isPlaybackIntended: StateFlow<Boolean> = _isPlaybackIntended.asStateFlow()

    /**
     * 加载态（2026-10-26 用户口径：加载中与切上下一首都属于加载，不要触发暂停的收缩动画）：
     * 有播放意图、但音频还没真正出声 —— 缓冲/重连、切歌后的队列重建空窗、
     * READY 但尚未开始渲染（isPlaying 还没翻上来）都算。
     *
     * 为什么不直接复用 [isPlaybackIntended]：切歌那一瞬可能先落一帧
     * `STATE_IDLE`（setMediaItems 重建队列）且 `isPlaying` 仍是 false，
     * 那一下 Intended 也是 false —— 正好被"暂停收缩"吃掉。
     */
    private val _isPlaybackLoading = MutableStateFlow(false)

    val isPlaybackLoading: StateFlow<Boolean> = _isPlaybackLoading.asStateFlow()

    /** 播放意图态同步：真正暂停（用户/焦点丢失/停止）才为 false。 */
    private fun syncPlaybackIntent() {
        val controller = mediaController ?: return
        val state = controller.playbackState
        val playWhenReady = controller.playWhenReady
        _isPlaybackIntended.value =
            playWhenReady && state != Player.STATE_IDLE && state != Player.STATE_ENDED
        // 只认"用户在播"（playWhenReady）为前提：暂停/结束时两者同时为 false，
        // 封面照旧收缩；其余任何"还没出声"的组合都算加载。
        _isPlaybackLoading.value =
            playWhenReady && (state != Player.STATE_READY || !controller.isPlaying)
    }

    private val _progress = MutableStateFlow(0L)

    val progress: StateFlow<Long> = _progress.asStateFlow()

    private val _duration = MutableStateFlow(0L)

    val duration: StateFlow<Long> = _duration.asStateFlow()


    // 0: Loop All, 1: Loop One, 2: Shuffle
    private val _playModeState = MutableStateFlow(0)

    val playModeState: StateFlow<Int> = _playModeState.asStateFlow()

    private val sessionPreferences = PlaybackSessionPreferences(app)
    private val timeline = PlaybackTimeline(app, coldSongs)
    private val lyrics = PlaybackLyrics(app, scope, currentSong, progress) { mediaController }
    val lyricsLines get() = lyrics.lyricsLines
    val lyricsOwnerKey get() = lyrics.lyricsOwnerKey
    private val preview = AudioPreviewPlayer(app, scope, {
        if (mediaController?.isPlaying == true) togglePlayPause()
    }, reportError)
    val previewState get() = preview.previewState
    val previewProgress get() = preview.previewProgress
    fun playPreview(url: String) = preview.playPreview(url)
    fun stopPreview() = preview.stopPreview()

    private var mediaController: MediaController? = null

    /**
     * MediaController 是否已连上（2026-12-07 年度总结自动开播用）。
     *
     * `initializePlayer()` 是 `MediaController.Builder().buildAsync()`，连上要走一次
     * bind + 回调，启动直进年度总结时往往还没到。自动开播必须等它 —— 否则 `playMusic`
     * 拿到 null 直接 return，用户听到的是「封面都放完了还没声音」。
     */
    private val _mediaControllerReady = kotlinx.coroutines.flow.MutableStateFlow(false)
    val mediaControllerReady: kotlinx.coroutines.flow.StateFlow<Boolean> = _mediaControllerReady

    /** 曲库 + 播放器是否都够用了（年度总结自动开播的前置条件）。 */
    val canAutoplay: Boolean get() = mediaController != null


    private var lastAppliedPlaylist: List<MusicItem>? = null

    private var suppressNextMediaItemRecord = false

    private var restoredSongNeedsPlaybackRecord = false

    // 用户主动切歌的时刻：振荡熔断要与"用户自己连点上一首/下一首"区分开
    private var userSkipAtMs = 0L

    // 单曲循环回绕补记的限频账本（2026-11-06 用户反馈"索性一分钟记录一次了，明明那首
    // 我才听了两次"）：同曲两次回绕记录的间隔物理上不可能小于歌长，这里按 0.9 倍歌长
    // 限频——REPEAT 补记与回绕兜底共用这份账本，杜绝任何比循环更密的重复记录
    private var lastWrapRecordKey: String? = null

    private var lastWrapRecordAtMs = 0L

    // 当前曲目与播放器对账的冷却时间戳（避免解析失败时 250ms 轮询反复重试）
    private var lastReconcileAtMs = 0L

    // 上次对账的目标条目 key：同一目标 10s 内不重复对账
    private var lastReconcileKey: String? = null

    private fun onPlayerStateChanged(isPlaying: Boolean) {
        if (isPlaying) {
            history.startPlaybackTimer()
        } else {
            history.pausePlaybackTimer()
        }
        updateWidget()
    }

    private fun updateWidget() {
        val context = app
        val song = _currentSong.value
        WidgetUpdater.update(
            context,
            title = song?.title,
            artist = song?.artist,
            coverUrl = song?.cover,
            isPlaying = _isPlaying.value
        )
    }

    /**
     * 字段同步判定某首歌的每歌歌词缓存过期删除后调用：
     * 若当前播放的就是那首歌，重新走一遍"本地缓存回填 → loadLyrics"，
     * 让正在播的歌立即切到新歌词（meta 里的新链接，或 FieldCache 新文件）。
     */
    fun refreshCurrentSongAfterLyricsInvalidation() {
        val song = _currentSong.value ?: return
        val key = song.stableKey()
        if (key.isBlank() || SongCache.hasLyrics(app, key)) return
        scope.launch(Dispatchers.Main) {
            val refreshed = applyCachedLocalRefs(libraryIndex.enrichMusicItemFromLibrary(song))
            if (refreshed.lyrics != song.lyrics) {
                android.util.Log.i(
                    "MgaideTune",
                    "歌词换链刷新: ${song.title}/${song.artist} ${song.lyrics} -> ${refreshed.lyrics}"
                )
                _currentSong.value = refreshed
                lyrics.loadLyrics(refreshed)
            }
        }
    }

    fun initializePlayer() {
        if (closed || mediaController != null || connecting != null) return

        val context = app
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()

        connecting = controllerFuture
        controllerFuture.addListener({
            if (connecting !== controllerFuture) return@addListener
            connecting = null
            try {
                mediaController = controllerFuture.get()
                // 2026-12-07 年度总结「不点查收不会播放」：播放器连上是异步的，
                // 调用方（自动开播）需要知道什么时候才能真的 play()，否则只能盲等。
                _mediaControllerReady.value = true
                setupControllerListener()
                restorePlayMode()
                applyPlaybackSpeed()
                // Initial sync
                _isPlaying.value = mediaController?.isPlaying == true
                syncPlaybackIntent()
                if (mediaController?.playbackState == Player.STATE_READY) {
                    _duration.value = mediaController?.duration ?: 0L
                }
                mediaController?.currentMediaItem?.let { syncCurrentSongFromMediaItem(it, recordPlaybackTransition = false) }
                syncPlayMode()
                startProgressUpdate()
                // Widget 更新延迟到主线程空闲后异步执行，避免与首屏 UI 重组竞争
                scope.launch(Dispatchers.Main) {
                    kotlinx.coroutines.yield()
                    updateWidget()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun setupControllerListener() {
        mediaController?.addListener(object : Player.Listener {
            private var durationRefreshJob: Job? = null
            // onMediaItemTransition 去抖用：记录上一次回调的媒体项与时刻
            private var lastTransitionMediaId: String? = null
            private var lastTransitionAtMs = 0L
            // 换曲振荡检测：最近若干次换曲回调的 (mediaId, 时刻)
            private val recentTransitionStamps = ArrayDeque<Pair<String?, Long>>()
            // 最近一次**真实**回绕的条目与时刻：回绕后紧接着的几句 carPush 位置仍在开头
            // （<2.5s），单靠位置校验拦不住，用这个把它们归为同一次回绕的回声。
            private var lastRealRepeatKey: String? = null
            private var lastRealRepeatAtMs = 0L

            private fun refreshDurationAsync() {
                val controller = mediaController ?: return
                durationRefreshJob?.cancel()
                durationRefreshJob = scope.launch(Dispatchers.Main.immediate) {
                    repeat(40) {
                        val d = controller.duration
                        if (d > 0L) {
                            if (_duration.value != d) _duration.value = d
                            return@launch
                        }
                        delay(50)
                    }
                    _duration.value = 0L
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // 演示模式硬刹车（2026-11-09 用户「怎么做成可播放了」）：
                // 演示态只允许「静态画面」，任何路径把播放器真正拉起来都要立刻按回去 ——
                // 外部媒体键/通知栏/车机/MediaSession 恢复/播完重播都不经过 togglePlayPause
                // 的短路。放在最前面 return，连听歌记录与播放意图的副作用都不让它发生。
                if (demoControlHeld && isPlaying) {
                    mediaController?.pause()
                    return
                }
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    val song = _currentSong.value
                    if (restoredSongNeedsPlaybackRecord && song != null) {
                        restoredSongNeedsPlaybackRecord = false
                        // 关应用前这首歌可能已在历史里（没播完就退出了）：
                        // 优先接管那条记录续算，接不上才新记一条
                        history.adoptOrRestorePlaybackHistory(song)
                    } else if (song != null && history.currentListenRecordKey != song.stableKey()) {
                        // 起播兜底：同曲起播（恢复后播上次的歌/重播当前歌）不会产生"换曲"
                        // transition 记录——同曲早退会把 sync 拦掉，车机歌词回声窗还可能把
                        // 整条 transition 吞掉。只要开始播放而当前没有这首歌的听歌会话，
                        // 就补记一条（同 key 1500ms 去抖 + ≤10s 结算照常生效）。
                        history.addPlaybackHistory(song)
                    }
                }
                onPlayerStateChanged(isPlaying)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncPlayMode()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncPlayMode()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _duration.value = mediaController?.duration ?: 0L
                    refreshDurationAsync()
                } else if (playbackState == Player.STATE_ENDED) {
                    mediaController?.let { controller ->
                        val duration = controller.duration
                        val position = controller.currentPosition
                        if (duration > 0L) _duration.value = duration
                        if (position > 0L) _progress.value = position
                    }
                    history.stopPlaybackTimer()
                    // 播完即结算（短于 10s 的歌/直接 seek 到末尾 → 移除本次记录）
                    history.finalizeShortListenSession()
                    if (mediaController?.hasNextMediaItem() == false) {
                        mediaController?.seekTo(0, 0)
                        mediaController?.play()
                    }
                }
                syncPlaybackIntent()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                syncPlaybackIntent()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)
                // 演示模式（2026-11-09）：进入演示时 `setMediaItems(单曲, 0, 2:55)` 本身也会
                // 回一次 transition。此刻既不能归零进度（定格画面会闪回 00:00、歌词拽回第一句），
                // 也不能结算播放会话 / 写播放记录 —— 演示只是看样式，不该产生/改写听歌记录。
                // 曲目与进度已由 beginPlaybackDemo 直接写好，这里整段跳过即可。
                if (_playbackDemoMode.value) return
                // ⚠️ reason=REPEAT **不等于**音频真的回绕了（2026-11-05 那版的断言是错的）。
                // 车机歌词 carPush 每句都会 replaceMediaItem，控制器随后就以 reason=0
                // （= MEDIA_ITEM_TRANSITION_REASON_REPEAT）回调这里。2026-11-06 logcat 实锤：
                // 每一条 carPush 后面都紧跟一条
                //   "transition 重置进度: reason=0 mid=...#21 prev=...#21 count=458"
                // 于是旧实现（把 reason 当唯一判据、且对 REPEAT 豁免全部回声闸门）造成两个 bug：
                //   ① 每句歌词都走一次 REPEAT 补记 → addPlaybackHistory 结算上一个会话，
                //      其中存活 >10s 的那些沉淀成记录 ⇒ 一首歌听三次记六次（用户反馈）；
                //   ② 每句都把 _progress 归零 ⇒ 进度条每隔几秒闪回 00:00。
                // 真实回绕与元数据回声的唯一可靠区别是**播放位置**：真回绕在 0 附近
                // （回调早于控制器状态刷新时仍读得到末尾）；元数据替换不改变播放位置。
                val repeatReason = reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                val repeatPos = mediaController?.currentPosition ?: -1L
                val repeatDur = mediaController?.duration ?: 0L
                val isRealRepeat = repeatReason && (
                    repeatPos in 0L..2_500L ||
                        (repeatDur > 0L && repeatPos >= repeatDur - 2_500L)
                    )
                if (repeatReason && !isRealRepeat) {
                    // 元数据回声伪装的 REPEAT：既不是换曲也不是回绕，直接丢弃。
                    // 不能放它往下走——下游会归零进度、结算会话、补记一条历史。
                    android.util.Log.i(
                        "MgaideTune",
                        "transition 忽略（元数据回声伪装 REPEAT）：pos=$repeatPos dur=$repeatDur " +
                            "mid=${mediaItem?.mediaId}"
                    )
                    return
                }
                // 未登录每日播放限制（2026-12-16）：播完自动下一首 / 外部控制切到第 4 首不同的歌
                // 时在这里兜底——停下来并回到上一首位置，再置全局提示。用户主动点播已被
                // playMusic / playNext / playPrevious 提前拦截，走到这里的是「播放器自己换曲」。
                if (!isRealRepeat && mediaItem != null) {
                    val transKey = mediaItem.mediaId.substringBefore("#")
                    if (transKey.isNotEmpty() && !allowPlayback(transKey)) {
                        userSkipAtMs = System.currentTimeMillis()
                        mediaController?.pause()
                        val cur = _currentSong.value
                        if (cur != null) {
                            mediaController?.let { c ->
                                val back = c.mediaItemCount
                                if (back > 0) {
                                    val curKey = cur.stableKey()
                                    val curIdx = (0 until back).indexOfFirst { i ->
                                        val mid = c.getMediaItemAt(i).mediaId.substringBefore("#")
                                        mid == curKey
                                    }
                                    if (curIdx >= 0 && curIdx != c.currentMediaItemIndex) {
                                        c.seekTo(curIdx, _progress.value)
                                    }
                                }
                            }
                        }
                        _isPlaying.value = false
                        return
                    }
                }
                if (isRealRepeat) {
                    // 回绕之后播放器从头开始推歌词（"词：" "曲：" 两句常连推），它们的
                    // carPush 也会以 REPEAT 回调、位置同样落在开头 2.5s 内——位置校验区分
                    // 不了。同曲 3 秒内只认第一条真回绕，其余按回声丢弃，否则一次回绕会
                    // 把进度归零三次（用户看到的进度条闪回 00:00）。
                    val repeatKeyNow = mediaItem?.mediaId?.substringBefore("#")
                    val nowRepeat = System.currentTimeMillis()
                    if (repeatKeyNow != null && repeatKeyNow == lastRealRepeatKey &&
                        nowRepeat - lastRealRepeatAtMs < 3_000L
                    ) {
                        android.util.Log.i(
                            "MgaideTune",
                            "transition 忽略（同轮回绕重复）：pos=$repeatPos dt=${nowRepeat - lastRealRepeatAtMs}ms"
                        )
                        return
                    }
                    lastRealRepeatKey = repeatKeyNow
                    lastRealRepeatAtMs = nowRepeat
                }
                // 车机歌词 replaceMediaItem 的回声窗：替换刚发出的 600ms 内，控制器会把
                // 当前条目瞬时翻到队首再弹回（两次 LIST_ITEM_CHANGED，音频不变）。
                // 照常处理会归零进度+重解析曲目 → 进度闪 0:00、歌词拽回第一句。
                // 实锤日志：carPush 后 2ms/33ms 各一条乒乓过渡（liveIdx 3→0→3）。
                val nowForEcho = System.currentTimeMillis()
                if (!isRealRepeat && nowForEcho - lyrics.lastCarPushAtMs < 600L) {
                    android.util.Log.i(
                        "MgaideTune",
                        "transition 忽略（车机歌词回声窗）：reason=$reason mid=${mediaItem?.mediaId} " +
                            "dt=${nowForEcho - lyrics.lastCarPushAtMs}ms"
                    )
                    return
                }
                // 车机歌词逐句改写元数据（TITLE=歌词行）后，控制器按 MediaItem.equals
                // 比较（metadata 参与相等性）会把同一条目误判为"换曲"并回调这里。
                // mediaId 未变即为元数据替换而非真实换曲：忽略，避免 _progress 归零
                // 导致逐字歌词弹回开头、以及重复记录播放历史。
                if (!isRealRepeat && mediaItem != null && lyrics.lastCarLyricsMediaId != null &&
                    mediaItem.mediaId == lyrics.lastCarLyricsMediaId
                ) {
                    return
                }
                // 同媒体项极短时间内的重复回调一律按"元数据/队列回声"处理：
                // 既不归零进度也不重新解析当前曲目。否则播放页的曲目状态会被反复重写，
                // 封面转场与歌名会在上一首/下一首之间抽搐（而音频其实没变）。
                val transitionNow = System.currentTimeMillis()
                val transitionMid = mediaItem?.mediaId
                if (!isRealRepeat && transitionMid != null && transitionMid == lastTransitionMediaId &&
                    transitionNow - lastTransitionAtMs < 600L
                ) {
                    android.util.Log.i(
                        "MgaideTune",
                        "transition 去抖: reason=$reason mid=$transitionMid dt=${transitionNow - lastTransitionAtMs}"
                    )
                    lastTransitionAtMs = transitionNow
                    return
                }
                // 回声回调防护（第一道）：MediaController 的状态传播是异步且可合并的，切歌
                // （尤其伴随拖动进度条时的密集进度回调）之后，可能补派一条携带"旧条目"的
                // onMediaItemTransition。它的 mediaId 与播放器"当前条目"不一致——若照它解析，
                // 就会把封面/歌名写回上一首（用户反馈：点下一首/拖进度条后封面歌名自己跳回
                // 第一首，而音频一直正常）。播放器 currentMediaItem 与音频同源，是可信口径。
                val liveKeyNow = currentPlayerKeyPart()
                val cbKeyNow = transitionMid?.takeIf { it.isNotEmpty() }?.substringBefore("#")
                if (liveKeyNow != null && cbKeyNow != null && cbKeyNow != liveKeyNow) {
                    android.util.Log.i(
                        "MgaideTune",
                        "transition 忽略（回声回调）：回调=$cbKeyNow 当前=$liveKeyNow reason=$reason"
                    )
                    return
                }
                // 振荡熔断：3 秒内 ≥5 次换曲回调、只在 ≤2 个条目之间交替、且相邻间隔都很短
                // （<700ms；用户手动连点很难这么快，且主动切歌另有 userSkipAtMs 保护）——
                // 这说明是队列在自我反复跳（加载失败自动跳过、外部逐句改写元数据等），
                // 而不是用户在切歌。此时不再重解析当前曲目，否则播放页封面/歌名与首页
                // 都会跟着高频闪（用户反馈的"第二首和第一首来回闪"）。
                recentTransitionStamps.addLast(transitionMid to transitionNow)
                while (recentTransitionStamps.size > 8) recentTransitionStamps.removeFirst()
                while (recentTransitionStamps.isNotEmpty() &&
                    transitionNow - recentTransitionStamps.first().second > 3000L
                ) {
                    recentTransitionStamps.removeFirst()
                }
                if (recentTransitionStamps.size >= 5 && transitionNow - userSkipAtMs > 700L) {
                    val gapsFast = recentTransitionStamps
                        .zipWithNext { a, b -> b.second - a.second }
                        .all { it in 0L..700L }
                    val distinctIds = recentTransitionStamps.map { it.first }.distinct()
                    if (gapsFast && distinctIds.size <= 2) {
                        android.util.Log.w(
                            "MgaideTune",
                            "换曲振荡熔断：3s 内 ${recentTransitionStamps.size} 次回调，" +
                                "仅在 ${distinctIds.size} 个条目（${distinctIds.joinToString()}）间交替" +
                                " → 冻结 UI 曲目，等待稳定"
                        )
                        return
                    }
                }
                // 上一个**真实**回调的条目 id：用来区分"换曲"与"队列被整体重设"（见下）。
                val previousTransitionMid = lastTransitionMediaId
                lastTransitionMediaId = transitionMid
                lastTransitionAtMs = transitionNow
                val recordTransition = if (suppressNextMediaItemRecord) {
                    suppressNextMediaItemRecord = false
                    false
                } else {
                    true
                }
                if (mediaItem != null) {
                    lyrics.clearCarMetadataTrack()
                    syncCurrentSongFromMediaItem(mediaItem, recordPlaybackTransition = recordTransition)
                }
                // 单曲循环重播：REPEAT_MODE_ONE 下播完不触发 STATE_ENDED，而是以 REPEAT
                // 回调这里且条目不变 → syncCurrentSongFromMediaItem 的"身份未变"早退（防元数据
                // 回声重复记录的那道闸）会把这次重播拦掉，导致循环听一晚上也只算一条。
                // 听多少次就该记多少次：按当前曲目补记一条。结算语义与切歌一致——
                // addPlaybackHistory 先结算上一轮（上一轮实际听 ≤10s 的记录会被移除），再起新会话。
                // 判据用 isRealRepeat（位置校验后的真回绕），不能用 reason：车机歌词的元数据
                // 回声同样是 reason=REPEAT，从这里进去就会凭空多记一条（2026-11-06 双记根因）。
                if (isRealRepeat) {
                    if (recordTransition) {
                        // 同步回绕限频账本（与回绕兜底共用，同曲两次记录间隔 ≥0.9 倍歌长）
                        val song = _currentSong.value
                        val wrapKeyNow = song?.stableKey()
                        val durNow = mediaController?.duration?.takeIf { it > 0L } ?: _duration.value
                        // 读账本：同一轮回绕若既命中 REPEAT 又被兜底补记（或 carPush 恰好
                        // 撞在位置 0 附近也被判成回绕），间隔远小于 0.9 倍歌长 → 只认第一条。
                        val rateOk = wrapKeyNow != null && (
                            wrapKeyNow != lastWrapRecordKey || durNow <= 0L ||
                                System.currentTimeMillis() - lastWrapRecordAtMs >= (durNow * 0.9f).toLong()
                            )
                        if (song != null && rateOk) {
                            lastWrapRecordKey = wrapKeyNow
                            lastWrapRecordAtMs = System.currentTimeMillis()
                            history.addPlaybackHistory(song)
                        }
                    }
                }
                if (recordTransition &&
                    !isPlaylistRebuildTransition(reason, transitionMid, previousTransitionMid)
                ) {
                    android.util.Log.w(
                        "MgaideTune",
                        "transition 重置进度: reason=$reason mid=$transitionMid prev=$previousTransitionMid " +
                            "count=${mediaController?.mediaItemCount} liveIdx=${mediaController?.currentMediaItemIndex}"
                    )
                    restoredSongNeedsPlaybackRecord = false
                    _progress.value = 0L
                    _duration.value = 0L
                }
                refreshDurationAsync()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // 单条播放失败的默认处理是"跳过到下一首"，队列穷尽后进入 STATE_ENDED；
                // 记录下来，便于区分"曲目状态抖动"与"播放失败连环跳过"——两者都会让 UI 闪。
                android.util.Log.w(
                    "MgaideTune",
                    "player error: ${error.errorCodeName} / ${error.message} " +
                        "(item=${mediaController?.currentMediaItem?.mediaId})"
                )
                com.sennagiapp.mgaide.data.local.CrashLogHelper.trace(
                    "player", "error",
                    "${error.errorCodeName} | ${error.message} | item=${mediaController?.currentMediaItem?.mediaId}"
                )
            }
        })

        // Restore progress if needed when controller is ready
        scope.launch(Dispatchers.IO) {
            restoreJob?.join()
            val lastProgress = sessionPreferences.lastPosition()
            val currentList = _currentPlaylist.value
            val currentSong = _currentSong.value
            val controller = mediaController
            if (currentList.isEmpty() || currentSong == null || controller == null) return@launch

            val shouldRestore = withContext(Dispatchers.Main) {
                controller.mediaItemCount == 0
            }
            if (!shouldRestore) return@launch

            val cached = withContext(Dispatchers.Default) { timeline.getOrBuildMediaItems(currentList) }
            if (cached.mediaItems.isEmpty()) return@launch

            val startIndex = timeline.resolveStartIndex(cached, currentSong, currentList)

            withContext(Dispatchers.Main) {
                if (controller !== mediaController || controller.mediaItemCount != 0 ||
                    _currentSong.value?.sameSongAs(currentSong) != true
                ) return@withContext
                suppressNextMediaItemRecord = true
                restoredSongNeedsPlaybackRecord = true
                controller.setMediaItems(cached.mediaItems, startIndex, lastProgress)
                controller.prepare()
                controller.pause()
                _progress.value = lastProgress
                _duration.value = controller.duration.takeIf { it > 0L } ?: 0L
                lastAppliedPlaylist = currentList
            }
        }
    }

    private fun restorePlayMode() {
        try {
            val mode = sessionPreferences.playMode() // Default Loop All (0)

            mediaController?.let { player ->
                when (mode) {
                    0 -> { // Loop All
                        player.repeatMode = Player.REPEAT_MODE_ALL
                        player.shuffleModeEnabled = false
                    }
                    1 -> { // Loop One
                        player.repeatMode = Player.REPEAT_MODE_ONE
                        player.shuffleModeEnabled = false
                    }
                    2 -> { // Shuffle：随机列表歌单（持久化的列表已是随机序，启动不重洗）
                        player.repeatMode = Player.REPEAT_MODE_ALL
                        player.shuffleModeEnabled = false
                    }
                }
                _playModeState.value = mode
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun syncPlayMode() {
        // 显式状态机：随机模式用物理洗牌后的线性队列（shuffleModeEnabled 恒 false），
        // 不能再从 player.shuffleModeEnabled 反推，否则随机模式会被吞成顺序模式（图标消失）。
        // 唯一的例外：外部把播放器切到 REPEAT_MODE_ONE（如系统媒体通知）时跟随单曲循环。
        if (mediaController?.repeatMode == Player.REPEAT_MODE_ONE && _playModeState.value != 2) {
            _playModeState.value = 1
        }
        sessionPreferences.savePlayModeState(_playModeState.value)
    }

    private var syncSongJob: Job? = null

    /**
     * 播放器"当前条目"的稳定身份 = mediaId 前缀（队列构建时写入的真实曲目 key）。
     *
     * 这个前缀由 getOrBuildMediaItems 写入，任何"改写元数据"的操作（车机歌词会把 TITLE
     * 逐句改成歌词行、ARTIST 改成"歌名 · 歌手"）都动不了它；而播放器 currentMediaItem 与
     * 正在播放的音频同源，不会像 onMediaItemTransition 的回调参数那样出现滞后/回声。
     * 因此它是"当前到底在放哪首歌"的唯一可信口径。返回 null 表示无法判定。
     */
    private fun currentPlayerKeyPart(): String? {
        val mid = mediaController?.currentMediaItem?.mediaId ?: return null
        if (mid.isEmpty()) return null
        return mid.substringBefore("#")
    }

    /**
     * [song] 是否就是播放器当前条目。[keyPart] 为 [currentPlayerKeyPart] 的返回值。
     *
     * 逐个比对 stableKey 的各构成分支而不用 [MusicItem.stableKey] 单值比较：同一首歌在
     * 播放途中会被富化/缓存回填改写成"url 从空被补齐"的另一版对象（stableKey 因此变化），
     * 单值比较会把同一首歌判成"不是当前曲目"，导致 UI 该切的时候不切。
     */
    private fun songMatchesPlayerKey(song: MusicItem, keyPart: String): Boolean {
        if (keyPart.isEmpty()) return true
        if (song.stableKey() == keyPart) return true
        song.url?.takeIf { it.isNotBlank() }?.let { if (keyPart == "url:$it") return true }
        song.down?.takeIf { it.isNotBlank() }?.let { if (keyPart == "down:$it") return true }
        song.link?.takeIf { it.isNotBlank() }?.let { if (keyPart == "link:$it") return true }
        song.bvId?.takeIf { it.isNotBlank() }?.let { if (keyPart == "bvId:$it") return true }
        song.bvLink?.takeIf { it.isNotBlank() }?.let { if (keyPart == "bvLink:$it") return true }
        return keyPart == "meta:${song.title.orEmpty()}|${song.artist.orEmpty()}|" +
            "${song.index?.toString().orEmpty()}|${song.duration.orEmpty()}"
    }

    private fun syncCurrentSongFromMediaItem(
        mediaItem: MediaItem,
        recordPlaybackTransition: Boolean
    ) {
        val title = mediaItem.mediaMetadata.title?.toString()
        val artist = mediaItem.mediaMetadata.artist?.toString()
        val mediaId = mediaItem.mediaId
        // 「下一首播放」的歌开始播放 = 登记被消费
        nextUpKeys.remove(mediaId.substringBeforeLast('#'))

        // 身份未变 = 不是换歌，直接返回。
        // mediaId 前缀是队列构建时写入的**真实曲目身份**（stableKey），任何"改写元数据"的
        // 操作都改不动它：车机歌词会把 TITLE 逐句改成歌词行、ARTIST 改成"歌名 · 歌手"，
        // 控制器随后会按 MediaItem.equals（metadata 参与相等性）回调"换曲"。此时若继续用
        // 被改写的 title/artist 去重解析，匹配必然失败并落进 fallback，造出"歌名=歌词行"
        // 的假曲目写进当前曲目 —— 播放页封面与歌名就会在旧新两首之间反复抽搐，而音频
        // 完全正常（这正是用户反馈的现象）。
        val currentKey = _currentSong.value?.stableKey()
        if (currentKey != null && mediaId.isNotEmpty() && mediaId.substringBefore("#") == currentKey) {
            return
        }

        if (title != null) {
            if ((mediaId.isEmpty() || currentKey == null) &&
                _currentSong.value?.title == title && _currentSong.value?.artist == artist
            ) return

            syncSongJob?.cancel()
            syncSongJob = scope.launch(Dispatchers.Default) {
                val match = findPlaybackTrack(mediaId, title, artist, _currentPlaylist.value) {
                    sequence {
                        yieldAll(libraryIndex.catalogTracks())
                        yieldAll(favoriteTracks())
                        for ((_, tracks) in FMData.allFM) yieldAll(tracks)
                    }
                }

                withContext(Dispatchers.Main) {
                    // 回声回调防护（第二道）：MediaController 的状态推进是异步的，上面这段解析
                    // 期间"播放器当前条目"可能已经变成别的条目。等状态收敛后再确认一次，避免把
                    // 过期的旧条目写成当前曲目（会让封面/歌名跳回上一首，而音频没变）。
                    // 反过来若回调比控制器状态更新（正常换曲的常见情形），这个等待也让状态追上，
                    // 于是两种时序都能正确处理。
                    if (mediaController?.currentMediaItem?.mediaId != mediaId) {
                        delay(150L)
                        val liveIdNow = mediaController?.currentMediaItem?.mediaId
                        if (liveIdNow != null && liveIdNow != mediaId) {
                            android.util.Log.i(
                                "MgaideTune",
                                "sync 丢弃（条目已过期）：回调 mediaId=$mediaId 当前=$liveIdNow"
                            )
                            return@withContext
                        }
                    }
                    if (match != null) {
                        val enriched = libraryIndex.enrichMusicItemFromLibrary(match)
                        val next = applyCachedLocalRefs(enriched)
                        val current = _currentSong.value
                        // 同一首歌不重写：播放列表重建、元数据替换、缓存路径回填都会让
                        // 同一首歌反复以"新对象"（甚至不同列表里的另一份副本，stableKey
                        // 也可能不同）到达这里。无谓回写会让播放页的封面转场与歌名反复
                        // 重组，表现为"专辑图与歌名在上一首/下一首之间抽搐"而音频不变。
                        // 仅当确实是另一首歌、或当前对象明显更缺信息（没封面/没地址而新对象齐全）时才写。
                        val sameSong = current != null &&
                            (current.stableKey() == next.stableKey() ||
                                (current.title == next.title && current.artist == next.artist))
                        val currentIsThin = current != null &&
                            (current.cover.isNullOrBlank() || current.url.isNullOrBlank())
                        val nextIsComplete = !next.cover.isNullOrBlank() && !next.url.isNullOrBlank()
                        if (current == null || !sameSong || (currentIsThin && nextIsComplete)) {
                            android.util.Log.i(
                                "MgaideTune",
                                "currentSong <- sync: ${next.title}/${next.artist} key=${next.stableKey()} (was ${current?.title}/${current?.stableKey()})"
                            )
                            _currentSong.value = next
                        }
                        history.ensurePlaybackHistoryLoaded()
                        if (recordPlaybackTransition) {
                            history.addPlaybackHistory(enriched)
                        }
                    } else if (_currentSong.value == null ||
                        _currentSong.value?.stableKey() != mediaId.substringBefore("#")
                    ) {
                         android.util.Log.i(
                             "MgaideTune",
                             "currentSong <- sync(fallback): $title/$artist (was ${_currentSong.value?.title}/${_currentSong.value?.stableKey()})"
                         )
                         _currentSong.value = MusicItem(
                            title = title,
                            artist = artist ?: "",
                            cover = mediaItem.mediaMetadata.artworkUri?.toString(),
                            url = null,
                            down = null,
                            link = null,
                            lyrics = null,
                            bvId = null,
                            bvLink = null,
                            duration = null,
                            tips = null,
                            index = null
                        )
                    }
                    updateWidget()
                }
            }
        }
    }

    private var progressJob: Job? = null

    private fun startProgressUpdate() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main.immediate) {
            var lastPosition = Long.MIN_VALUE
            while (isActive) {
                val controller = mediaController
                if (controller == null) {
                    delay(500)
                    continue
                }

                val position = controller.currentPosition
                // 回绕判定必须用【上一轮采样的位置】。2026-11-09 真机日志实锤：
                //   09:05:53 进度疑似瞬时归零：110512 -> 41
                //   09:07:44 进度疑似瞬时归零：110634 -> 172
                // 两次真实回绕都被下面的 lastPosition 覆盖成 41/172 之后再判
                // "lastPosition >= 时长-2500"，恒不成立 → 兜底补记一次都没命中，
                // 单曲循环又变回"只记最开始那一条"。所以覆盖前先快照一份。
                val previousPosition = lastPosition
                // 只在 STATE_READY 时信任位置：BUFFERING 期 currentPosition 可能瞬时回 0
                //（元数据替换 re-prepare / 网络重缓冲），照写会把 _progress 打回 0——
                // UI 插值视作"真实回退 seek"跟随，歌词拽回第一句、进度条闪 0:00。
                // BUFFERING 期间保持上一个位置不动，插值协程会自行冻结推进等 VM 追上。
                // 再一道瞬时归零防护：状态已经是 READY 的瞬间（re-prepare 尾帧、条目被替换的
                // 那一帧），currentPosition 仍可能读成 0 而 state 已不是 BUFFERING。此时把 0
                // 发布出去，UI 就是进度闪 00:00 + 逐字歌词被拽回第一句（2026-10-26 用户反馈
                // "歌词和进度老是会跳到 00:00"）。真实回绕/切歌走 onMediaItemTransition 那条
                // 独立路径归零，用户主动拖回开头走 seekTo 直接写入，都不依赖这里发布 0；
                // 真停到 0 的情况下一轮（250ms）位置就会继续前进并写回。
                val transientZero = position == 0L && lastPosition > 1_000L && controller.isPlaying
                // 演示模式：进度锁死在 2:55，任何采样都不许改写自己 ——
                // setMediaItems(startPosition) 生效前可能有几帧 READY + currentPosition=0，
                // 照写会让进度条闪 0:00、歌词被拽回第一句（演示要的是"一眼定住"）。
                // 顺带每轮校正一次，避免任何路径把它挪走。
                if (_playbackDemoMode.value) {
                    lastPosition = playbackDemoPositionMs
                    if (_progress.value != playbackDemoPositionMs) {
                        _progress.value = playbackDemoPositionMs
                    }
                    // 演示态「不播放」是硬约束：耳机键 / 通知栏 / 车机等外部入口
                    // 都可能把播放器重新拉起来（这些路径不经过 togglePlayPause 的短路），
                    // 一旦发现真的在出声就立刻按回去 —— 每 250ms 校正一次。
                    if (controller.isPlaying) controller.pause()
                } else if (controller.playbackState == Player.STATE_READY && position != lastPosition &&
                    !transientZero
                ) {
                    lastPosition = position
                    _progress.value = position
                    // 实时保存播放进度，避免异常退出后进度丢失
                    sessionPreferences.saveLastProgress(position)
                    // 哔哩哔哩观看记录同步：只把「此刻在播什么、播到哪」递过去，
                    // 节流 / 未登录 / 无 BV 号 / 会话失效都在 reporter 内部处理，
                    // 且整条链路在 IO 线程，不会拖慢这个 250ms 进度循环。
                    biliHistoryReporter.onPlaybackProgress(
                        song = _currentSong.value,
                        positionMs = position,
                        durationMs = controller.duration,
                        isPlaying = controller.isPlaying,
                    )
                    // 网易云听歌记录 / 听歌排行上报：同样只递「此刻在播什么、播到哪」，
                    // songId 直接从曲目自带的 wyyLink 解析（短链才联网跳一次），
                    // 记账 / 去重都在 reporter 内部，网络请求走 IO 线程。
                    neteaseReporter.onPlaybackProgress(
                        song = _currentSong.value,
                        positionMs = position,
                        durationMs = controller.duration,
                        isPlaying = controller.isPlaying,
                    )
                }

                // 单曲循环回绕兜底（2026-11-06）：REPEAT_MODE_ONE 的自然回绕本应走
                // onMediaItemTransition(REASON_REPEAT) 的补记分支，但该回调在本机型
                // 根本不派发（2026-11-09 logcat：134 秒里两次回绕，transition 一条都没有），
                // 整段循环就只剩最初一条记录，时间线看不到同曲连排。这里按回绕特征兜底补记：
                // 正在播、单曲循环、位置从逼近时长跳回开头、且非用户 seek/换歌
                //（seekTo/playMusic 都会打 userSkipAtMs 戳，800ms 内不算回绕；换歌时播放器
                // 当前条目已不是 _currentSong，同样排除）。判据用 previousPosition
                //（本函数覆盖 lastPosition 之前快照的前一采样位置），re-prepare 在曲中
                // 读 0 的瞬时 glitch 不会命中该条件。
                // 与 REPEAT 补记同曲同瞬间的重复调用由 addPlaybackHistory 的 1.5s
                // 同曲去重并成同一条，不会双记。
                val durationNow = controller.duration
                val nowForWrap = System.currentTimeMillis()
                val wrapSong = _currentSong.value
                val wrapSongKey = wrapSong?.stableKey()
                val wrapPlayerKey = controller.currentMediaItem?.mediaId?.substringBefore("#")
                // 同曲限频：两次回绕记录的间隔不得小于 0.9 倍歌长（回绕物理上不可能比
                // 歌长更密）——杜绝卡在回绕窗口附近时的重复补记
                val wrapRateOk = wrapSongKey == null ||
                    wrapSongKey != lastWrapRecordKey ||
                    nowForWrap - lastWrapRecordAtMs >= (durationNow * 0.9f).toLong()
                val wrapRepeat = _playModeState.value == 1 &&
                    controller.isPlaying &&
                    durationNow > 0L &&
                    previousPosition >= durationNow - 2500L &&
                    position in 0..2000L &&
                    nowForWrap - userSkipAtMs > 800L &&
                    wrapRateOk &&
                    // 用 canonical 比对而不是裸相等：兜底曲目可能是 "meta:…" 身份，
                    // 播放器条目是 "url:…"，裸相等会把正常回绕漏掉
                    wrapSong != null && wrapPlayerKey != null &&
                    songMatchesPlayerKey(wrapSong, wrapPlayerKey)
                if (wrapRepeat) {
                    android.util.Log.i("MgaideTune", "单曲循环回绕兜底补记：pos=$position prev=$previousPosition dur=$durationNow")
                    lastWrapRecordKey = wrapSongKey
                    lastWrapRecordAtMs = nowForWrap
                    history.addPlaybackHistory(wrapSong!!)
                }

                // 当前曲目自愈对账：播放器的"当前条目"是音频的唯一真相。若 UI 用的当前曲目
                // 与它不一致（陈旧/回声的换曲回调可能把曲目写错或写旧），按播放器当前条目
                // 重解析一次，保证"封面/歌名"永远和正在播放的音频一致。
                reconcileCurrentSongWithPlayer(controller)

                if (controller.isPlaying) {
                    delay(250)
                } else {
                    delay(1000)
                }
            }
        }
    }

    /**
     * 把"当前曲目"与播放器当前条目对齐（自愈）。
     *
     * 只在两者确实不一致、且该条目能在队列/曲库里解析出真实歌曲时才动作——兜底造出的
     * "meta:..."曲目与队列的 "url:..." key 天然不等，靠 [songMatchesPlayerKey] 的分支比对
     * 判定为一致，避免 250ms 轮询反复重解析。2s 冷却进一步兜住解析失败的情形。
     */
    private fun reconcileCurrentSongWithPlayer(controller: MediaController) {
        val liveItem = controller.currentMediaItem ?: return
        val keyPart = liveItem.mediaId.takeIf { it.isNotEmpty() }?.substringBefore("#") ?: return
        if (keyPart.isEmpty()) return
        val current = _currentSong.value
        if (current != null && songMatchesPlayerKey(current, keyPart)) return
        val now = System.currentTimeMillis()
        // 冷却：全局 1s 下限 + 同一目标 10s 内不重复（防解析失败时反复重试）
        if (now - lastReconcileAtMs < 1000L) return
        if (keyPart == lastReconcileKey && now - lastReconcileAtMs < 10_000L) return
        lastReconcileAtMs = now
        lastReconcileKey = keyPart
        android.util.Log.w(
            "MgaideTune",
            "对账：当前曲目与播放器不一致（UI=${current?.title}/${current?.stableKey()} " +
                "播放器=${liveItem.mediaId}）→ 按播放器当前条目重解析"
        )
        syncCurrentSongFromMediaItem(liveItem, recordPlaybackTransition = false)
    }

    /**
     * 未登录每日播放限制（2026-12-16 用户「未登录用户只允许一天播放三首歌，请你全局做好限制逻辑」）：
     * 所有「起播一首歌」的路径统一在这里过闸——点播 / 恢复播放 / 切歌 / 播完自动下一首 /
     * 队列恢复 / 外部控制（通知栏/耳机）。
     *
     * - 已登录、或今天已经计过这首 → 放行；
     * - 未登录且今日不同歌曲已满 3 首 → 拦截（返回 false），由 [PlaybackLimit] 置起全局提示。
     */
    private fun allowPlayback(songKey: String): Boolean {
        val ok = com.sennagiapp.mgaide.data.playback.PlaybackLimit.tryConsume(app, songKey)
        if (!ok) {
            android.util.Log.i(
                "MgaideTune",
                "未登录每日播放上限拦截（${com.sennagiapp.mgaide.data.playback.PlaybackLimit.MAX_SONGS_PER_DAY} 首/天）: $songKey"
            )
        }
        return ok
    }

    fun playMusic(item: MusicItem, playlist: List<MusicItem>) {
        // 演示模式：点别的歌会把定格画面顶掉，演示期间一律忽略（关掉演示模式后恢复）
        if (demoControlHeld) return
        // 未登录每日播放限制：超额直接拦下（不写任何状态/记录）
        if (!allowPlayback(item.stableKey())) return
        // 无网点播：已缓存的歌曲直接读本地播放；未缓存的提示检查网络，
        // 不发起注定失败的在线播放，也不写任何状态/记录
        val playUrl = item.url
        val canPlayOffline = (playUrl != null && !playUrl.startsWith("http")) ||
            SongCache.hasAudio(app, item.stableKey())
        if (!isNetworkAvailable() && !canPlayOffline) {
            android.widget.Toast.makeText(
                app,
                "当前无网，该内容尚未缓存过",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        suppressNextMediaItemRecord = false
        restoredSongNeedsPlaybackRecord = false
        // 换歌同样是用户发起：给回绕兜底打戳（新歌起播位置 0 不得判成单曲循环回绕）
        userSkipAtMs = System.currentTimeMillis()
        // 播放过的歌自动缓存：所有播放入口（曲库/直播/切片/素材/FM/收藏/历史/搜索）都经过这里
        onSongPlayed(item)
        history.ensurePlaybackHistoryLoaded()
        // 点了别的列表的新歌 = 新队列上下文，「下一首播放」登记随之作废
        if (_currentPlaylist.value !== playlist) nextUpKeys.clear()
        _currentSong.value = applyCachedLocalRefs(libraryIndex.enrichMusicItemFromLibrary(item))
        _currentPlaylist.value = playlist
        val player = mediaController ?: return
        scope.launch(Dispatchers.Default) {
            val cached = timeline.getOrBuildMediaItems(playlist)
            if (cached.mediaItems.isEmpty()) return@launch

            val startIndex = timeline.resolveStartIndex(cached, item, playlist)

            withContext(Dispatchers.Main) {
                val reuseQueue = (lastAppliedPlaylist === playlist) && (player.mediaItemCount == cached.mediaItems.size)
                if (reuseQueue) {
                    player.seekTo(startIndex, 0L)
                    if (player.playbackState == Player.STATE_IDLE) {
                        player.prepare()
                    }
                } else {
                    player.setMediaItems(cached.mediaItems, startIndex, 0L)
                    player.prepare()
                    lastAppliedPlaylist = playlist
                }
                player.play()
            }
        }
    }

    /**
     * 带音量渐入的点播（2026-12-06 用户「点击查收后要直接开始播放他的年度单曲，
     * 加一个逐渐声音放大的效果，不要影响系统音量，是逐渐放大到系统的音量」）。
     *
     * 只动 `Player.volume`（0→1 的播放器内部增益），**不碰系统音量**：系统音量仍是
     * 用户当前设定的那一档，渐入结束后播放器增益回到 1.0，等于「放大到系统的音量」。
     *
     * 起始点不是 0 而是 [FADE_IN_FROM]：全静音起步会有几百毫秒的「没反应」感。
     */
    fun playMusicFadeIn(
        item: MusicItem,
        playlist: List<MusicItem>,
        durationMs: Long = 2600L,
    ) {
        playMusic(item, playlist)
        val player = mediaController ?: return
        volumeFadeJob?.cancel()
        volumeFadeJob = scope.launch(Dispatchers.Main) {
            val steps = 24
            val from = 0.06f
            runCatching { player.volume = from }
            val stepMs = (durationMs / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                delay(stepMs)
                val t = i.toFloat() / steps
                // 平方曲线：前段慢、后段快，听感上比线性更像「自然响起来」
                runCatching { player.volume = from + (1f - from) * (t * t) }
            }
            runCatching { player.volume = 1f }
        }
    }

    /** 音量渐入的协程（再次点播时取消上一轮，避免两个渐入叠加） */
    private var volumeFadeJob: Job? = null
    // 「现在帮我加播放界面演示模式……只是让播放界面一直保持那个状态，但不播放，进度条和
    //   歌词都要到 2:55，然后播放暂停按钮一直显示为播放（点暂停还是播放都不影响进度）」
    // 入口是外观弹窗里的「演示模式」开关（不是编辑样式），开关状态持久化在 prefs。
    //
    // 做法：真的把播放器切到那一首、定位到 2:55 并保持暂停（不是画一层假 UI）——
    // 这样进度条、逐字歌词、封面、时长全部天然对得上，预览看到的就是最终效果。
    // 所有会让进度跑掉的入口（播放/暂停、拖动进度条/点歌词 seek）在演示态里直接拦掉。
    private val _playbackDemoMode = MutableStateFlow(false)

    /** 播放界面是否处于「演示模式」（进度锁在 2:55、不播放） */
    val playbackDemoMode: StateFlow<Boolean> = _playbackDemoMode.asStateFlow()

    /**
     * 演示态的「假播放」标志：只驱动播放键的图标形态，完全不碰播放器。
     *
     * 用户口径（2026-11-09 更正）：「我是说了暂停和播放都不动进度而已，没说不给切换
     * 播放暂停状态」—— 点按钮要能看到图标在播放/暂停之间切换，但进度条与歌词永远停在
     * 2:55，也不出任何声音。所以状态只在这一层翻转，不调用 player.play()/pause()。
     */
    private val _playbackDemoPlaying = MutableStateFlow(false)

    /** 演示态下播放键该显示的形态（true = 暂停图标） */
    val playbackDemoPlaying: StateFlow<Boolean> = _playbackDemoPlaying.asStateFlow()

    /** 长期保存进入演示态前的现场，退出时原样恢复（不把用户正在听的歌顶掉） */
    private data class PlaybackDemoSnapshot(
        val song: MusicItem?,
        val playlist: List<MusicItem>,
        val positionMs: Long,
        val wasPlaying: Boolean,
    )

    private var playbackDemoSnapshot: PlaybackDemoSnapshot? = null

    /**
     * 演示是否仍被需要：等待曲库的重试协程据此及时放弃（用户可能已经关掉开关）。
     *
     * 用 StateFlow 而不是普通 Boolean：UI 侧的「现在算不算演示态」必须和播放控制的
     * 门闩同源。否则会出现状态分裂 —— 开关刚打开、曲库还没到位时 `playbackDemoMode`
     * 仍是 false，而点击已经被拦（只翻 `_playbackDemoPlaying`），于是按钮点了完全没反应：
     * 图标既不切换、也没有声音（2026-11-09 用户「歌词界面那个还是点不了变成暂停图标」）。
     */
    private val _playbackDemoRequested = MutableStateFlow(false)

    /** 演示请求已生效（含曲库/地址就绪前的等待窗口）：UI 与播放控制都以它为准 */
    val playbackDemoRequested: StateFlow<Boolean> = _playbackDemoRequested.asStateFlow()

    /**
     * 播放控制是否已经被演示模式接管。
     *
     * 比 `_playbackDemoMode` 更早成立：开关打开后要等曲库就位、还要取一次可播地址，
     * 这段时间（最长 4s）里标志位还是 false，用户点播放键就会真的把原来的歌播起来 ——
     * 表现为"演示模式可播放"（2026-11-09 反馈）。凡是拦截播放动作的地方都看这个门闩。
     */
    private val demoControlHeld: Boolean
        get() = _playbackDemoMode.value || _playbackDemoRequested.value

    /**
     * 演示曲目：按 Quku.json 的 `index` 字段取 **184**
     * =「室内系的TrackMaker(YUNOMI)(翻自 nicamoq)」/ Hanser，时长 198.8s。
     * 只能按 index 找，不能按列表位置：上游列表重排过，同一首按位置取已经挪到 361，
     * 位置 362 现在是 index 183 的「视力检查」。
     * 2:53~2:57 有歌词行，定格在 2:55 时歌词页不会空。
     */
    private val playbackDemoIndex = 184

    /** 演示定格位置：2 分 55 秒 */
    private val playbackDemoPositionMs = 175_000L

    /** 演示曲目时长（198.8s）：拿不到可播地址时也要让进度条比例与时间标签对得上 */
    private val playbackDemoDurationMs = 198_800L

    /**
     * 进入演示模式：切到曲库第 [playbackDemoIndex] 首、定位 [playbackDemoPositionMs] 并暂停。
     *
     * 曲库还没拉下来时（冷启动直接开播放界面）会短暂等它到位再进，
     * 避免"打开了演示模式却什么都没发生"。
     */
    fun enterPlaybackDemo() {
        if (_playbackDemoMode.value) return
        _playbackDemoRequested.value = true
        if (beginPlaybackDemo()) return
        scope.launch {
            repeat(20) {
                delay(200)
                if (!_playbackDemoRequested.value) return@launch
                if (_playbackDemoMode.value) return@launch
                if (beginPlaybackDemo()) return@launch
            }
            android.util.Log.w(
                "MgaideTune",
                "播放演示：等待曲库超时，放弃（size=${libraryIndex.regularTracks.size} index=$playbackDemoIndex）"
            )
            // 放弃演示：把门闩一起放开，否则播放键会一直点不动
            _playbackDemoRequested.value = false
            _playbackDemoPlaying.value = false
        }
    }

    /** @return 是否已成功进入演示态 */
    private fun beginPlaybackDemo(): Boolean {
        if (_playbackDemoMode.value) return true
        val source = libraryIndex.regularTracks
        val raw = source.firstOrNull { it.index == playbackDemoIndex }
            ?: source.getOrNull(playbackDemoIndex)
        if (raw == null) return false
        val player = mediaController ?: return false
        val song = applyCachedLocalRefs(libraryIndex.enrichMusicItemFromLibrary(raw))
        playbackDemoSnapshot = PlaybackDemoSnapshot(
            song = _currentSong.value,
            playlist = _currentPlaylist.value,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            wasPlaying = player.isPlaying,
        )
        _playbackDemoMode.value = true
        // 进入演示立即静音，不等下面那个异步换队列的协程（换队列要先取地址，可能几百毫秒）。
        // 否则这段时间里原来正在播的歌还在响 —— 用户会认为「演示模式是可播放的」。
        player.pause()
        // 进入演示一律从「播放」形态起（画面静止，凭什么显示成正在播）
        _playbackDemoPlaying.value = false
        // 演示不写播放记录：只换当前曲目与进度，不碰 addPlaybackHistory 的入口
        userSkipAtMs = System.currentTimeMillis()
        _currentSong.value = song
        _currentPlaylist.value = listOf(song)
        _progress.value = playbackDemoPositionMs
        // 时长先按演示曲填好：即使播放器还没 READY（或拿不到地址走下面的定格兜底），
        // 进度条比例与「2:55 / 3:18」也立刻是对的
        _duration.value = playbackDemoDurationMs
        android.util.Log.i(
            "MgaideTune",
            "播放演示：index=$playbackDemoIndex ${song.title}/${song.artist} @ ${playbackDemoPositionMs}ms"
        )
        scope.launch {
            // 队列只放这一首：演示态不会有「播完自动下一首」这种东西
            val cached = timeline.getOrBuildMediaItems(listOf(song))
            withContext(Dispatchers.Main) {
                if (cached.mediaItems.isEmpty()) {
                    // ⚠️ 绝对不能在这里退出演示态（2026-11-09 用户「怎么做成可播放了」）：
                    // 一旦 `_playbackDemoMode` 回 false，所有按钮就恢复成真实控制，
                    // 而 _currentSong 已经是演示曲、进度显示 2:55 —— 用户一点播放键就真的出声。
                    // 拿不到可播地址时保持「纯视觉定格」：曲目/进度/时长都已写好，
                    // 播放器不动即可，行为与正常演示完全一致（只是没把队列换过去）。
                    android.util.Log.w(
                        "MgaideTune",
                        "播放演示：拿不到可播地址，保持视觉定格（不退出演示态）"
                    )
                    return@withContext
                }
                // 先 pause 再换队列：playWhenReady 若还停在 true，prepare 后会自动出声
                player.pause()
                player.setMediaItems(cached.mediaItems, 0, playbackDemoPositionMs)
                player.prepare()
                // prepare 之后再按一次：上面那次 pause 可能还压在 250ms 音量淡出里，
                // 队列重建完成的那一帧 playWhenReady 仍可能为 true ⇒ 自动出声。
                // 演示态的硬要求就是「不出声」，多按一次没有副作用。
                player.pause()
                lastAppliedPlaylist = null
            }
        }
        return true
    }

    /** 退出演示态：恢复进入前的歌曲、队列、进度与播放状态。 */
    fun exitPlaybackDemo() {
        _playbackDemoRequested.value = false
        if (!_playbackDemoMode.value) return
        _playbackDemoMode.value = false
        // 退出演示：把"假播放"标志一起复位，别让按钮停在上一次的形态
        _playbackDemoPlaying.value = false
        val snapshot = playbackDemoSnapshot ?: return
        playbackDemoSnapshot = null
        val player = mediaController ?: return
        val song = snapshot.song
        if (song == null) {
            // 进入演示前本来没有歌：清干净，别把演示曲目留在播放器里
            player.pause()
            player.clearMediaItems()
            _currentSong.value = null
            _currentPlaylist.value = emptyList()
            _progress.value = 0L
            return
        }
        val restored = applyCachedLocalRefs(libraryIndex.enrichMusicItemFromLibrary(song))
        _currentSong.value = restored
        _currentPlaylist.value = snapshot.playlist
        _progress.value = snapshot.positionMs
        scope.launch {
            val cached = timeline.getOrBuildMediaItems(snapshot.playlist)
            withContext(Dispatchers.Main) {
                if (cached.mediaItems.isEmpty()) return@withContext
                val startIndex = timeline.resolveStartIndex(cached, restored, snapshot.playlist)
                player.pause()
                player.setMediaItems(cached.mediaItems, startIndex, snapshot.positionMs)
                player.prepare()
                if (snapshot.wasPlaying) player.play()
                lastAppliedPlaylist = null
            }
        }
    }

    // 播放/暂停：音量淡入淡出已下沉到 PlaybackService 常驻生效（2026-10-30）——
    // 应用内按钮与系统通知栏/耳机控制走同一条 MediaSession 链路，由服务端在
    // 会话播放器的 play/pause 入口统一做渐变，这里直接切播放状态即可。
    fun togglePlayPause() {
        // 演示模式（2026-11-09 用户口径更正）：允许切换播放/暂停**状态**（按钮图标跟着变），
        // 但只翻一个视觉标志，不碰播放器 —— 不出声、进度与歌词始终停在 2:55。
        // 点这一下同时顺手把播放器按回暂停：演示态里若已有外部路径把它拉起来，
        // 用户点按钮的动作必须让「真的没在播」重新成立（反馈"怎么做成可播放了"）。
        if (demoControlHeld) {
            mediaController?.let { if (it.isPlaying || it.playWhenReady) it.pause() }
            _playbackDemoPlaying.value = !_playbackDemoPlaying.value
            android.util.Log.i(
                "MgaideTune",
                "演示播放键翻转 -> demoPlaying=${_playbackDemoPlaying.value}" +
                    "（mode=${_playbackDemoMode.value} req=${_playbackDemoRequested.value}，" +
                    "进度仍锁 $playbackDemoPositionMs）"
            )
            return
        }
        val player = mediaController ?: return
        // ⚠️ 判据用「我们记录的播放意图」[_isPlaying]，不用 player.isPlaying：
        // isPlaying 在缓冲中、音频焦点被系统短暂压制、暂停淡出还没落地时都是 false，
        // 这种时刻点「暂停」会走进 play() —— 歌不停、图标也不换，
        // 表现就是「按钮只下沉、图标不换成播放」（2026-11-15 用户反馈）。
        // 也不能换成 playWhenReady：淡出那 250ms 里它仍是 true，连点两下第二下会被判成暂停。
        val state = player.playbackState
        val intendPlaying = _isPlaying.value &&
            state != Player.STATE_IDLE && state != Player.STATE_ENDED
        android.util.Log.i(
            "MgaideTune",
            "播放键点击 intendPlaying=$intendPlaying 意图=${_isPlaying.value}" +
                " isPlaying=${player.isPlaying} pwr=${player.playWhenReady}" +
                " state=$state vol=${player.volume}"
        )
        if (state == Player.STATE_IDLE) player.prepare()
        if (intendPlaying) {
            player.pause()
        } else {
            // 未登录每日播放限制：恢复播放前也要过闸（切到第 4 首被拦后停在暂停态，
            // 点播放不能绕过额度）
            val resumeKey = _currentSong.value?.stableKey()
                ?: player.currentMediaItem?.mediaId?.substringBefore("#").orEmpty()
            if (resumeKey.isNotEmpty() && !allowPlayback(resumeKey)) return
            // 播完停在 ENDED 时 play() 不会重来（playWhenReady 本来就是 true），
            // 先回到本曲起点再播，免得「点了播放没反应」
            if (state == Player.STATE_ENDED) player.seekToDefaultPosition()
            player.play()
        }
        // 乐观回填（2026-11-15 用户反馈「点击暂停后按钮只是下沉了，并没有迅速换成播放」）：
        // 暂停要先做 250ms 音量淡出才真正 pause()，isPlaying 回流得等它落地；
        // 之前只有播放页/迷你条各自在本地下注，别的入口（歌词页、封面双击、通知）
        // 根本没有这层，形态就变成「有的地方点得动、有的地方只下沉」。
        // 这里在 VM 统一按用户意图先翻一格，真值回来时 onIsPlayingChanged 会覆盖。
        _isPlaying.value = !intendPlaying
        // 兜底自愈：暂停要先淡出、外部还可能抢焦点，真值偶尔迟迟不回流甚至压根不变。
        // 1.2s 后如果这仍是最后一次操作，就按播放器真值把图标校正回来，不让它一直错着。
        val seq = ++playPauseToggleSeq
        scope.launch {
            delay(1200)
            if (seq != playPauseToggleSeq) return@launch
            _isPlaying.value = mediaController?.isPlaying == true
        }
    }

    fun pausePlayback() {
        mediaController?.let { player ->
            if (player.isPlaying) player.pause()
        }
    }

    private var finishTrackTimer: Job? = null
    private var restoreTimerModes: (() -> Unit)? = null

    /** 当前曲目到达设定的结束时间后暂停，并还原临时的循环与随机设置。 */
    fun pauseWithoutAutoNext() {
        val player = mediaController ?: return
        finishTrackTimer?.cancel()
        restoreTimerModes?.invoke()
        val previousShuffle = player.shuffleModeEnabled
        val previousRepeat = player.repeatMode
        player.shuffleModeEnabled = false
        player.repeatMode = Player.REPEAT_MODE_OFF
        val duration = player.duration
        val position = player.currentPosition
        val remaining = if (duration > position && duration > 0L) duration - position else 2000L

        val restore = {
            if (mediaController === player && player.repeatMode == Player.REPEAT_MODE_OFF && !player.shuffleModeEnabled) {
                player.shuffleModeEnabled = previousShuffle
                player.repeatMode = previousRepeat
            }
        }
        restoreTimerModes = restore
        finishTrackTimer = scope.launch(Dispatchers.Main) {
            try {
                delay(remaining)
                // Media3 可能已自然过渡到下一首，到期仍须暂停这次定时对应的控制器。
                if (mediaController === player) player.pause()
            } finally {
                if (restoreTimerModes === restore) {
                    restore()
                    restoreTimerModes = null
                }
            }
        }
    }

    fun seekTo(position: Long) {
        // 演示模式：进度锁死 2:55，拖进度条 / 点歌词都不许把画面挪走
        if (_playbackDemoMode.value) {
            _progress.value = playbackDemoPositionMs
            return
        }
        // 用户发起的 seek：给回绕兜底打戳（800ms 内进度从末尾跳回开头不算循环回绕）
        userSkipAtMs = System.currentTimeMillis()
        mediaController?.seekTo(position)
        _progress.value = position
    }

    fun togglePlayMode() {
        mediaController?.let { player ->
            when (_playModeState.value) {
                0 -> { // Loop All -> Loop One
                    _playModeState.value = 1
                    player.repeatMode = Player.REPEAT_MODE_ONE
                    player.shuffleModeEnabled = false
                }
                1 -> { // Loop One -> Shuffle（随机列表歌单：物理洗牌）
                    _playModeState.value = 2
                    player.repeatMode = Player.REPEAT_MODE_ALL
                    player.shuffleModeEnabled = false
                    shuffleCurrentPlaylist()
                }
                else -> { // Shuffle -> Loop All（原时间线内移回洗牌前的原始顺序，无缝）
                    _playModeState.value = 0
                    player.repeatMode = Player.REPEAT_MODE_ALL
                    player.shuffleModeEnabled = false
                    preShufflePlaylist?.let { original ->
                        val current = _currentSong.value
                        // 「下一首播放」的歌插回当前歌之后（其余按原始顺序）
                        val nextUpItems = nextUpKeys.mapNotNull { key ->
                            _currentPlaylist.value.firstOrNull { it.stableKey() == key }
                        }.filterNot { it.stableKey() == current?.stableKey() }
                        val curIdx = original.indexOfFirst { it.stableKey() == current?.stableKey() }
                            .takeIf { it >= 0 } ?: (original.size - 1)
                        val restored = buildList {
                            addAll(original.subList(0, curIdx + 1))
                            addAll(nextUpItems.filterNot { n ->
                                original.any { it.stableKey() == n.stableKey() }
                            })
                            addAll(original.subList(curIdx + 1, original.size))
                        }
                        _currentPlaylist.value = restored
                        reorderPlayerTimeline(restored)
                    }
                    preShufflePlaylist = null
                }
            }
            syncPlayMode()
        }
    }

    /**
     * 进入随机模式时把「播放列表本体」重排为随机序（Melox 式"随机列表歌单"）：
     * 当前歌固定在队首继续播放，其余歌曲 Fisher-Yates 洗牌后排在后面，并整体重建播放器队列 ——
     * 队列 UI 里看到的就是打乱后的真实顺序。物理列表已随机，播放器保持线性顺序（不再叠加 shuffleMode）。
     */
    /** 进入随机前的原始顺序（切回顺序播放时恢复）；null = 当前不在随机洗牌态 */
    private var preShufflePlaylist: List<MusicItem>? = null

    private fun shuffleCurrentPlaylist() {
        val playlist = _currentPlaylist.value
        if (playlist.size < 2) return
        val player = mediaController ?: return
        // 首次进入随机时记下原始顺序，供切回顺序播放时恢复
        if (preShufflePlaylist == null) preShufflePlaylist = playlist
        val current = _currentSong.value
        // 「下一首播放」的歌紧随当前歌（保持加入顺序），不参与随机
        val nextUpItems = nextUpKeys.mapNotNull { key -> playlist.firstOrNull { it.stableKey() == key } }
            .filterNot { it.stableKey() == current?.stableKey() }
        val nextUpKeySet = nextUpItems.map { it.stableKey() }.toSet()
        val others = playlist.filterNot {
            it.stableKey() == current?.stableKey() || nextUpKeySet.contains(it.stableKey())
        }.toMutableList()
        for (i in others.size - 1 downTo 1) {
            val j = kotlin.random.Random.nextInt(i + 1)
            val tmp = others[i]; others[i] = others[j]; others[j] = tmp
        }
        // 目标顺序：当前歌 → 下一首播放（按加入序）→ 其余随机
        val shuffled = listOfNotNull(current) + nextUpItems + others
        _currentPlaylist.value = shuffled
        // 原时间线内 moveMediaItem 重排：正在播的条目不重载、不断流、进度不走
        reorderPlayerTimeline(shuffled)
    }

    /**
     * 把播放器时间线原地重排成 [target] 的顺序（Melox 式无缝切序）。
     * 用 Media3 的 moveMediaItem 在原时间线内挪位置：正在播放的条目不重载、不重缓冲，
     * 进度天然延续 —— 区别于 setMediaItems 重建（会短暂断流并可能重播）。
     */
    private fun reorderPlayerTimeline(target: List<MusicItem>) {
        val player = mediaController ?: return
        if (player.mediaItemCount == 0) return
        for (pos in target.indices) {
            val key = target[pos].stableKey()
            var idx = -1
            for (i in pos until player.mediaItemCount) {
                val mid = player.getMediaItemAt(i).mediaId
                if (mid == key || mid.startsWith(key + "#")) { idx = i; break }
            }
            if (idx < 0) continue
            if (idx != pos) player.moveMediaItem(idx, pos)
        }
    }

    // ============ 播放列表弹窗（Melox QueueSheet 移植，2026-10-28） ============

    /**
     * 播放列表弹窗：长按拖动调整顺序。
     * 原时间线内 [reorderPlayerTimeline] 重排（Melox 式无缝切序）：正在播的条目
     * 不重载、不断流、进度不走。
     */
    fun movePlaylistItem(fromIndex: Int, toIndex: Int) {
        val list = _currentPlaylist.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        list.add(toIndex, list.removeAt(fromIndex))
        _currentPlaylist.value = list
        reorderPlayerTimeline(list)
    }

    /** 播放列表弹窗：从队列移除一首（时间线与列表同序，直接 removeMediaItem；当前歌被移除则自动顺延） */
    fun removePlaylistItem(index: Int) {
        val list = _currentPlaylist.value.toMutableList()
        if (index !in list.indices) return
        list.removeAt(index)
        _currentPlaylist.value = list
        mediaController?.removeMediaItem(index)
    }

    fun playNext() {
        // 演示模式：切歌会把定格画面带走，演示期间不放行（门闩同 togglePlayPause）
        if (demoControlHeld) return
        userSkipAtMs = System.currentTimeMillis()
        mediaController?.let { player ->
            // 未登录每日播放限制：切下一首前先校验目标曲目
            if (!allowPlayback(nextTargetKey(player, forward = true))) return
            if (player.hasNextMediaItem()) {
                player.seekToNext()
            } else {
                if (player.mediaItemCount > 0) {
                    player.seekTo(0, 0)
                }
            }
            if (!player.isPlaying) {
                player.play()
            }
        }
    }

    fun playPrevious() {
        // 演示模式：同 playNext，阻止切歌
        if (demoControlHeld) return
        userSkipAtMs = System.currentTimeMillis()
        mediaController?.let { player ->
            // 未登录每日播放限制：切上一首前先校验目标曲目
            if (!allowPlayback(nextTargetKey(player, forward = false))) return
            if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
            } else {
                if (player.mediaItemCount > 0) {
                    player.seekTo(player.mediaItemCount - 1, 0)
                }
            }
            if (!player.isPlaying) {
                player.play()
            }
        }
    }

    /** 当前播放器的前/后一首曲目 key（越界时按现有循环语义回绕）；取不到返回空串（放行）。 */
    private fun nextTargetKey(player: androidx.media3.common.Player, forward: Boolean): String {
        val count = player.mediaItemCount
        if (count <= 0) return ""
        val cur = player.currentMediaItemIndex
        val targetIndex = if (forward) {
            if (player.hasNextMediaItem()) cur + 1 else 0
        } else {
            if (player.hasPreviousMediaItem()) cur - 1 else count - 1
        }
        val idx = targetIndex.coerceIn(0, count - 1)
        return player.getMediaItemAt(idx).mediaId.substringBefore("#")
    }

    /** 「下一首播放」登记的歌曲 key（按加入顺序）：模式切换时始终紧随当前歌 */
    private val nextUpKeys = mutableListOf<String>()

    fun addToNext(item: MusicItem) {
        val player = mediaController ?: return
        val url = item.url ?: return
        // 重复加入 = 提到最新的下一首位
        nextUpKeys.remove(item.stableKey())
        nextUpKeys.add(item.stableKey())

        val metadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.artist)
            .setArtworkUri(if (item.cover != null) Uri.parse(item.cover) else null)
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(metadata)
            .setMediaId(item.stableKey())
            .build()

        val currentWindowIndex = player.currentMediaItemIndex
        val nextIndex = if (currentWindowIndex == -1) 0 else currentWindowIndex + 1

        if (player.shuffleModeEnabled) {
            // 乱序模式：线性 index+1 不是播放顺序的下一首——ExoPlayer 会把新窗口随机插进
            // shuffle 序列。改为加到队尾后由服务端重建 shuffle 序列：把新歌放在当前窗口
            // 紧后面（MediaController 没有 setShuffleOrder，必须走自定义 SessionCommand）。
            // 这样「加入下一首」的歌一定是乱序播放的下一首。
            val addIndex = player.mediaItemCount
            player.addMediaItem(addIndex, mediaItem)
            val current = if (currentWindowIndex == -1) 0 else currentWindowIndex
            if (current != addIndex) {
                val args = android.os.Bundle().apply {
                    putInt("current_index", current)
                    putInt("added_index", addIndex)
                }
                player.sendCustomCommand(
                    androidx.media3.session.SessionCommand(
                        com.sennagiapp.mgaide.service.PlaybackService.ACTION_PROMOTE_NEXT_IN_SHUFFLE,
                        android.os.Bundle.EMPTY
                    ),
                    args
                )
            }
        } else {
            player.addMediaItem(nextIndex, mediaItem)
        }

        // Update local playlist state
        val newPlaylist = _currentPlaylist.value.toMutableList()
        if (nextIndex <= newPlaylist.size) {
            newPlaylist.add(nextIndex, item)
            _currentPlaylist.value = newPlaylist
        }
    }

    /**
     * 把「正在播放的这一首」与最新列表对账：字段更新过的，当前曲目换成新条目。
     *
     * 背景：列表刷新只换列表里的对象，`_currentSong`/`_displaySong` 还指着旧对象 ——
     * mini 播放器、播放页会一直显示旧封面旧歌名，直到用户重新点播或切歌。
     * 展示流那套「同身份去重」只在封面变化时才上屏，标题这类单字段变化会被吞掉，
     * 所以这里确认播放器确实停在这首歌后，直接把新条目提交到展示流。
     *
     * **只在 stableKey 不变时替换**：音源链接换了 stableKey 也会变，而播放器里放的仍是
     * 旧音频，换掉 UI 曲目会让「封面歌名」与音频错位。旧音频继续播完，新链接下次播放生效。
     */
    fun refreshPlayingSongFields() {
        // 调用方可能在 IO（字段同步 drain）里，StateFlow / 播放器状态统一回主线程改
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            scope.launch(Dispatchers.Main) { refreshPlayingSongFields() }
            return
        }
        val current = _currentSong.value ?: return
        val key = current.stableKey().trim()
        if (key.isEmpty()) return
        // 播放器当前条目是唯一可信口径：陈旧/回声状态下宁可不改，也不让封面歌名跑到别的歌上
        val playingKey = mediaController?.currentMediaItem?.mediaId?.substringBefore("#")
        if (playingKey != null && playingKey != key) return
        val fresh = libraryIndex.findBestLibraryMatch(current) ?: return
        if (fresh.stableKey().trim() != key) return
        val next = applyCachedLocalRefs(fresh)
        if (next == current) return
        android.util.Log.i(
            "MgaideTune",
            "当前曲目字段刷新：${next.title}/${next.artist} key=$key"
        )
        _currentSong.value = next
        _displaySong.value = next
        _displayTitleSong.value = next
        if (next.lyrics != current.lyrics) {
            lyrics.invalidate()
            lyrics.loadLyrics(next)
        }
        // 队列里的旧对象一起换掉：切下一首再切回来，不会又退回旧封面
        val playlist = _currentPlaylist.value
        if (playlist.any { it.stableKey().trim() == key }) {
            _currentPlaylist.value = playlist.map { if (it.stableKey().trim() == key) next else it }
        }
    }

    private var restoreJob: Job? = null
    private var connecting: ListenableFuture<MediaController>? = null
    private var closed = false

    fun restoreSession() {
        // ⚠️ 外层起步也降优先级：原先 scope.launch 用 viewModelScope（Main），
        // 两个子任务虽各自 launch(Dispatchers.IO)，但外层本身占主线程一帧；
        // 且与 library.start / loadColdStorage / syncOnStartup 同时起跑挤满 8 核。
        // 内层仍回 Main 写状态（withContext(Dispatchers.Main.immediate)），语义不变。
        restoreJob = scope.launch(AppDispatchers.BackgroundIo) {
            launch(Dispatchers.IO) restoreSong@{
                try {
                    val song = sessionPreferences.restoreLastSong()?.let(applyCachedLocalRefs) ?: return@restoreSong
                    withContext(Dispatchers.Main.immediate) {
                        if (!closed && _currentSong.value == null) {
                            _currentSong.value = song
                            _isPlaying.value = false
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    android.util.Log.w("MgaideTune", "恢复上次播放曲目失败", error)
                }
            }
            launch(Dispatchers.IO) restoreQueue@{
                val playlist = sessionPreferences.restoreLastPlaylist() ?: return@restoreQueue
                withContext(Dispatchers.Main.immediate) {
                    if (!closed && _currentPlaylist.value.isEmpty()) _currentPlaylist.value = playlist
                }
            }
        }
    }

    fun observePlayback() {
        scope.launch {
            currentSong.collect { song ->
                if (song != null) {
                    val enriched = libraryIndex.enrichMusicItemFromLibrary(song)
                    if (enriched != song) {
                        android.util.Log.i(
                            "MgaideTune",
                            "currentSong <- enrich: ${enriched.title}/${enriched.artist} key=${enriched.stableKey()} (was ${song.stableKey()})"
                        )
                        _currentSong.value = enriched
                        // 富化后立刻按新条目加载歌词（歌词地址可能刚被补上），
                        // 不要直接 return 跳过
                        lyrics.loadLyrics(enriched)
                        return@collect
                    }
                    // 保存当前歌曲到本地，便于下次启动恢复
                    sessionPreferences.saveLastSong(enriched)
                }
                lyrics.loadLyrics(song)
            }
        }

        // 歌名秒切流：不去抖、只做一次同步对账（不等不重试——对不上就丢，等下一个值）。
        // 同身份去重与 displaySong 同口径，避免同一首歌被反复重写时标题无意义重组。
        scope.launch {
            currentSong.collect { song ->
                if (song == null) {
                    _displayTitleSong.value = null
                    return@collect
                }
                val shown = _displayTitleSong.value
                if (shown != null && shown.sameSongAs(song) && shown.title == song.title && shown.artist == song.artist) {
                    return@collect
                }
                val keyPart = currentPlayerKeyPart()
                // keyPart 为 null = 控制器未就绪/无法判定，与 displaySong 一致放行
                if (keyPart == null || songMatchesPlayerKey(song, keyPart)) {
                    _displayTitleSong.value = song
                }
            }
        }

        // 展示流：**UI 只消费 displaySong**。同身份去重 + 300ms 去抖（collectLatest 每来一个
        // 新值都会取消上一次的等待，天然实现"稳定 300ms 才提交"），把播放途中"当前曲目被
        // 反复重写"的抖动全部吸收；抖动期间保持已提交值不动，视觉上纹丝不动，只有真正换歌
        // 才切换一次（并正常播放封面滑动转场）。
        scope.launch {
            currentSong.collectLatest { song ->
                if (song == null) {
                    _displaySong.value = null
                    return@collectLatest
                }
                val shown = _displaySong.value
                if (shown != null && shown.sameSongAs(song) && shown.cover == song.cover) {
                    return@collectLatest
                }
                delay(300L)
                // 上屏前与播放器对账：只有"播放器当前条目就是这首歌"才允许提交。
                // 播放器的 currentMediaItem 与音频同源，是唯一可信口径；而 _currentSong 可能被
                // 陈旧/回声的换曲回调写旧（表现为：切下一首后先正常，随后封面与歌名自己跳回上一首，
                // 而音频一直是对的）。此时宁可不切换，也不让"封面/歌名"跑到别的歌上。
                // 最多等 2s 让播放器状态收敛；期间若有更新的一版曲目到达，collectLatest 会取消本协程。
                var matched = false
                var waitedMs = 0L
                while (waitedMs < 2000L) {
                    val keyPart = currentPlayerKeyPart()
                    if (keyPart == null || songMatchesPlayerKey(song, keyPart)) {
                        matched = true
                        break
                    }
                    delay(100L)
                    waitedMs += 100L
                }
                if (!matched && song == _currentSong.value) {
                    // 对账 2s 超时但这首歌仍是 VM 当前曲目（播放器对账迟迟不收敛，
                    // 如快切风暴后的尾部竞态）：宁可提交（短暂可能错位，下次对账自愈），
                    // 也不能吞掉——吞掉的表现是"歌已经切了，封面/歌名永远停在上一首"。
                    matched = true
                    android.util.Log.w("MgaideTune", "displaySong 对账超时，按 VM 当前曲目兑底提交：" +
                        "${song.title}/${song.stableKey()}")
                }
                if (matched) {
                    _displaySong.value = song
                    // 兜底：秒切流若因同步对账丢弃了这次换曲（播放器当时还没就绪），
                    // 这里去抖对账成功后补齐，保证歌名最终一定跟上
                    _displayTitleSong.value = song
                } else {
                    android.util.Log.w(
                        "MgaideTune",
                        "displaySong 不上屏（与播放器当前条目不符）：" +
                            "${song.title}/${song.stableKey()} 当前=${currentPlayerKeyPart()}"
                    )
                }
            }
        }

        scope.launch {
            currentPlaylist.collect { playlist ->
                if (playlist.isNotEmpty()) {
                    // 整表 Gson 序列化可能上百 KB，放 IO；collect 顺序消费保证写入不乱序
                    withContext(Dispatchers.IO) { sessionPreferences.saveLastPlaylist(playlist) }
                }
            }
        }

        lyrics.observePreferences()
    }

    fun clearCurrentSongForAccountChange() {
        restoreJob?.cancel()
        _currentSong.value = null
    }

    fun rawPlaylist(): List<MusicItem> = _currentPlaylist.value

    fun invalidateMediaItemsCacheForKey(key: String) {
        timeline.invalidate(key)
        // 让 playMusic 的 reuseQueue 判定失效：重建的队列才会真正 setMediaItems 应用本地 URI
        lastAppliedPlaylist = null
    }

    fun invalidateLyrics() = lyrics.invalidate()

    fun stopLyricsOutputs() = lyrics.close()

    fun releasePlayers() {
        closed = true
        finishTrackTimer?.cancel()
        restoreTimerModes?.invoke()
        restoreTimerModes = null
        restoreJob?.cancel()
        connecting?.let { MediaController.releaseFuture(it) }
        connecting = null
        mediaController?.release()
        mediaController = null
        preview.release()
    }

    suspend fun removeColdStoredSong(stable: String) {
        withContext(Dispatchers.Main) {
            timeline.clear()
            val playlist = _currentPlaylist.value.toMutableList()
            val removedIdx = playlist.indexOfFirst { it.stableKey() == stable }
            if (removedIdx >= 0) {
                playlist.removeAt(removedIdx)
                _currentPlaylist.value = playlist
            }
            val player = mediaController ?: return@withContext
            if (playlist.isEmpty()) {
                player.stop()
                player.clearMediaItems()
                return@withContext
            }
            if (player.mediaItemCount == 0) return@withContext
            scope.launch(Dispatchers.Default) {
                val cached = timeline.getOrBuildMediaItems(playlist)
                if (cached.mediaItems.isEmpty()) return@launch
                withContext(Dispatchers.Main) {
                    val currentMusic = _currentSong.value
                    val currentKey = currentMusic?.stableKey()
                    val currentPlaylistIdx = playlist.indexOfFirst { it.stableKey() == currentKey }
                    val startIndex = when {
                        currentPlaylistIdx >= 0 && currentPlaylistIdx < cached.mediaItems.size -> currentPlaylistIdx
                        // 冷藏的是当前歌：被移除的位置顺延即下一首
                        removedIdx >= 0 && removedIdx < cached.mediaItems.size -> removedIdx
                        else -> 0
                    }
                    // 重建队列时若**当前歌仍在队列里**，必须沿用它现在的播放位置：
                    // 固定传 0L 会把正在放的这首歌从开头重放 —— 音频真的回 0，UI 的进度
                    // 与逐字歌词就一起跳到 00:00（2026-10-26 用户反馈的复现路径之一）。
                    val keepPosition = if (currentPlaylistIdx >= 0) player.currentPosition else 0L
                    player.setMediaItems(cached.mediaItems, startIndex, keepPosition)
                    player.prepare()
                    if (currentPlaylistIdx < 0) {
                        // 冷藏的当前歌被移除后顺延到的下一首也要过未登录每日播放限制
                        if (allowPlayback(_currentSong.value?.stableKey().orEmpty())) {
                            player.play()
                        } else {
                            player.pause()
                        }
                    }
                    lastAppliedPlaylist = playlist
                }
            }
        }
    }
}
