package com.sennagiapp.mgaide.viewmodel.playback

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.service.FloatingLyricsBus
import com.sennagiapp.mgaide.service.FloatingLyricsSnapshot
import com.sennagiapp.mgaide.service.PlaybackService
import com.sennagiapp.mgaide.utils.LrcEntry
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** `MediaMetadataRetriever.METADATA_KEY_LYRICS`（@hide，AOSP 固定值 5）。 */
private const val EMBEDDED_LYRICS_METADATA_KEY = 5

internal class PlaybackLyrics(
    private val app: Application,
    private val scope: CoroutineScope,
    private val currentSong: StateFlow<MusicItem?>,
    private val progress: StateFlow<Long>,
    private val controller: () -> MediaController?,
) {
    private var carPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null

    private val _lyricsLines = MutableStateFlow<List<LrcEntry>>(emptyList())

    val lyricsLines: StateFlow<List<LrcEntry>> = _lyricsLines.asStateFlow()

    // 当前 _lyricsLines 归属哪首歌（loadLyrics 里**同步**写入，紧跟 currentSong 变化）：
    // 自动连播时歌词是立刻异步加载的（本地缓存几乎瞬时），而 displaySong 还有 300ms
    // 去抖 + 与播放器对账 ⇒ 存在"歌词已是新歌、展示流还是旧歌"的过渡窗口。
    // UI 靠它识别这个窗口，不要用旧歌的进度去算新歌的行号（会先把歌词滚到末行再跳回）。
    private val _lyricsOwnerKey = MutableStateFlow<String?>(null)

    val lyricsOwnerKey: StateFlow<String?> = _lyricsOwnerKey.asStateFlow()

    // 每歌歌词缓存被字段同步判定过期删除（云端换链/内容变更）时递增：
    // UI（如当前播放页）订阅它可即时重读歌词；loadLyrics 侧也用它解除"同曲不重载"守卫
    private val _lyricsRevision = MutableStateFlow(0L)

    // 车机歌词：把当前歌词行写入 MediaSession 元数据，车机蓝牙经 AVRCP 显示
    // 默认关：逐句 replaceMediaItem 会在控制器链路把当前条目瞬时翻到队首再弹回
    //（实锤于 2026-09-22 MgaideTune 日志，队列 58 首时 liveIdx 3→0→3，进度闪 0:00、
    // 歌词拽回首句），只在用户显式打开（车机场景）时才值得做。
    private val _carLyricsEnabled = MutableStateFlow(false)

    private var lastCarLyricTitle: String? = null

    var lastCarLyricsMediaId: String? = null
        private set

    /** 上次车机歌词 replaceMediaItem 的时刻：其后的换曲回调是替换的"回声"，忽略。 */
    var lastCarPushAtMs = 0L
        private set

    // 当前 _lyricsLines 归属的歌曲 key（loadLyrics 切歌时同步更新）：
    // combine 各流更新有先后差，用它识别「歌已切但歌词还是上一首」的过渡窗口防串写
    private var carLyricsSourceKey: String? = null

    // 悬浮歌词：把当前歌曲/歌词/进度推送给悬浮窗服务渲染
    private val _floatingLyricsEnabled = MutableStateFlow(false)

    private var floatingLyricsPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null

    private var loadLyricsJob: Job? = null

    private var lastLoadedLyricsRevision = 0L

    fun loadLyrics(song: MusicItem?) {
        // 归属判定用 identityKey（标题+歌手）：播放途中缓存回填/富化会把同一首歌的
        // url 从 http 换成 content://（或反向），stableKey 随之改变——用它判归属会让
        // 守卫失效、同曲被反复 clear+reload（症状：播一句歌词就整场重新入场一次）。
        // identityKey 与 url/封面解耦，回填前后不变，守卫才真正兜得住。
        val ownerKey = song?.identityKey()
        // 同一首歌且歌词已装载 → 整个方法按 no-op 处理：不清空、不重拉、不再起协程。
        // currentSong 在播放途中会被同曲异版对象反复重写（富化补字段/缓存路径回填/
        // 车机歌词逐句改元数据引发的回调链），以前每次到这里都先 emptyList() 再重载，
        // 歌词列表实例一换，SpringLyricsList 就走一次 isRebuild 全场入场动画 ——
        // 表现为“播一句歌词就重新加载一次”。
        // 例外：歌词缓存被字段同步判定过期删除（云端换链）→ revision 递增，强制重载一次；
        // revision 消费后与 lastLoadedLyricsRevision 持平，后续同曲调用照旧 no-op。
        val revision = _lyricsRevision.value
        if (ownerKey != null && ownerKey == carLyricsSourceKey && _lyricsLines.value.isNotEmpty()) {
            if (revision == lastLoadedLyricsRevision) return
            android.util.Log.i("MgaideTune", "loadLyrics 缓存失效重载: owner=$ownerKey rev=$revision")
        }
        lastLoadedLyricsRevision = revision
        android.util.Log.w(
            "MgaideTune",
            "loadLyrics 重载: owner=$ownerKey stored=$carLyricsSourceKey " +
                "lines=${_lyricsLines.value.size} hasLyricsField=${!song?.lyrics.isNullOrBlank()}"
        )
        loadLyricsJob?.cancel()
        _lyricsLines.value = emptyList()
        carLyricsSourceKey = ownerKey
        _lyricsOwnerKey.value = ownerKey

        val url = song?.lyrics
        val audioUri = song?.url
        if (url.isNullOrBlank() && audioUri.isNullOrBlank()) return

        loadLyricsJob = scope.launch(Dispatchers.IO) {
            try {
                // 读取顺序：同名 .lrc 伴生文件 → 音频内嵌歌词（ID3 USLT / FLAC LYRICS / MP4 ©lyr）。
                // 本地播放器多数文件没有伴生 .lrc，内嵌歌词是唯一来源。
                var content = readLocalLyricText(url)
                if (content.isBlank() && !audioUri.isNullOrBlank()) {
                    content = readEmbeddedLyrics(audioUri)
                    android.util.Log.w(
                        "MgaideTune",
                        "readEmbeddedLyrics: ${song?.title} -> ${if (content.isBlank()) "无内嵌歌词" else "${content.length} 字符"}"
                    )
                }
                if (content.isNotBlank() && isActive) {
                    // 传歌曲上下文：过滤「和歌名有关的行」与「裸歌手名」必须靠它
                    // （2026-12-12 用户「和歌手名有关的（但是没括号和冒号）你没能过滤掉」）。
                    _lyricsLines.value = com.sennagiapp.mgaide.utils.LrcParser.parse(
                        content,
                        com.sennagiapp.mgaide.utils.LyricContext(
                            title = song?.title,
                            artist = song?.artist,
                        ),
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** 读本地歌词文本（content / file / 裸路径，也兼容 http 以防用户手动填在线歌词）；空串表示读不到。 */
    private fun readLocalLyricText(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return runCatching {
            when {
                url.startsWith("http") -> java.net.URL(url).readText()
                url.startsWith("content://") -> app.contentResolver
                    .openInputStream(Uri.parse(url))
                    ?.use { it.readBytes().toString(Charsets.UTF_8) }
                    .orEmpty()
                url.startsWith("file://") ->
                    java.io.File(Uri.parse(url).path.orEmpty())
                        .takeIf { it.exists() }?.readText().orEmpty()
                else ->
                    java.io.File(url).takeIf { it.exists() }?.readText().orEmpty()
            }
        }.getOrDefault("")
    }

    /**
     * 读音频文件内嵌歌词。
     *
     * 主路径：[com.sennagiapp.mgaide.utils.EmbeddedLyricsReader] 字节级自解析
     * （ID3v2 USLT / SYLT / TXXX:LYRICS、FLAC VORBIS_COMMENT LYRICS、MP4 ©lyr、OGG Vorbis 注释）。
     * 兜底：`MediaMetadataRetriever.extractMetadata(5)`——部分 OEM（含小米）对 FLAC / MP4
     * 不返回歌词字段，所以不能只靠它；但少数 ROM 对 MP3 USLT 支持还行，作为第二道保险。
     * 失败一律返回空串（调用方按「没有歌词」处理），不抛异常。
     */
    private fun readEmbeddedLyrics(audioUri: String): String {
        val parsed = com.sennagiapp.mgaide.utils.EmbeddedLyricsReader.read(app, audioUri)
        if (parsed.isNotBlank()) return parsed
        return runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                when {
                    audioUri.startsWith("content://") -> retriever.setDataSource(app, Uri.parse(audioUri))
                    audioUri.startsWith("file://") -> retriever.setDataSource(Uri.parse(audioUri).path.orEmpty())
                    else -> retriever.setDataSource(audioUri)
                }
                // METADATA_KEY_LYRICS 是 @hide 常量（值 5），公开 SDK 不可引用；按 AOSP 定义传字面值。
                retriever.extractMetadata(EMBEDDED_LYRICS_METADATA_KEY)?.trim().orEmpty()
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrDefault("")
    }

    // 与界面逐字歌词的 1s 提前量一致，保证车机与手机屏显示同一行
    private val carLyricsOffsetMs = 1000L

    /** 悬浮歌词：把当前歌曲/歌词/进度推送给悬浮窗服务（服务未运行时仅更新总线，零开销） */
    private fun startFloatingLyricsSync() {
        scope.launch {
            combine(progress, _lyricsLines, currentSong, _floatingLyricsEnabled) { progress, lines, song, enabled ->
                FloatingLyricsBus.push(
                    if (!enabled || song == null) {
                        null
                    } else {
                        FloatingLyricsSnapshot(
                            title = song.title.orEmpty(),
                            artist = song.artist.orEmpty(),
                            lines = lines,
                            progressMs = progress
                        )
                    }
                )
            }.collect { }
        }
    }

    /** 车机歌词：当前行写入 MediaSession 元数据（TITLE=歌词行，ARTIST=歌名 · 歌手），车机蓝牙经 AVRCP 显示 */
    private fun startCarLyricsSync() {
        scope.launch {
            combine(progress, _lyricsLines, currentSong, _carLyricsEnabled) { progress, lines, song, enabled ->
                pushCarLyricsMetadata(progress, lines, song, enabled)
            }.collect { }
        }
    }

    /** 当前是否有蓝牙音频输出设备（A2DP/SCO）——车机歌词逐句写入只在此时有意义。 */
    private fun hasBluetoothAudioOutput(): Boolean {
        val am = app.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            ?: return false
        return am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).any {
            it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
    }

    private fun pushCarLyricsMetadata(progress: Long, lines: List<LrcEntry>, song: MusicItem?, enabled: Boolean) {
        val controller = controller() ?: return
        val item = controller.currentMediaItem ?: return
        // 没有蓝牙音频输出时逐句 replaceMediaItem 毫无意义（元数据只经 AVRCP 到车机），
        // 反而会让播放器瞬时 re-prepare：250ms 轮询在 BUFFERING 期读到 position=0 写进
        // _progress，UI 插值当成"真实回退 seek"跟随 → 进度条闪 0:00、歌词拽回第一句
        //（未缓存/在线流媒体歌曲最明显；本地缓存文件替换无缝所以偶尔"只有某几首复现"）。
        if (!enabled || song == null || !hasBluetoothAudioOutput()) {
            restoreCarLyricsMetadata(controller, item, song)
            return
        }
        val songKey = song.stableKey()
        // 换曲过渡防串写：combine 的 song/lines 更新滞后于播放器当前条目切换，
        // 若 song/lines 还停在上一首而 item 已是下一首，把上一首的歌词行/歌名
        // 写到下一首元数据上后（restore 还会清掉 lastCarLyricTitle）就没人再纠正，
        // 车机会一直显示上一首 → 过渡期直接跳过，既不写歌词行也不恢复
        if (item.mediaId.substringBefore("#") != songKey) return
        // carLyricsSourceKey 与 loadLyrics 的归属键同为 identityKey（stableKey 会被缓存回填改掉）
        if (carLyricsSourceKey != song.identityKey()) return // 歌词仍属于上一首（loadLyrics 尚未清空/装载）
        if (lines.isEmpty()) {
            restoreCarLyricsMetadata(controller, item, song)
            return
        }
        val line = lines.lastOrNull { it.time <= progress + carLyricsOffsetMs }?.mainText?.trim().orEmpty()
        if (line.isEmpty() || line == lastCarLyricTitle) return
        lastCarLyricTitle = line
        lastCarLyricsMediaId = item.mediaId
        if (item.mediaMetadata.title?.toString() == line) return // 播放列表重建后已是目标状态
        val artistText = listOfNotNull(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" · ")
        runCatching {
            android.util.Log.w("MgaideTune", "carPush: idx=${controller.currentMediaItemIndex} mid=${item.mediaId} line=$line")
            lastCarPushAtMs = System.currentTimeMillis()
            // 走自定义命令 → 服务端直接 exoPlayer.replaceMediaItem（窗口 UID 不变，无换曲事件）。
            // 不能用 controller.replaceMediaItem：它经 session 条目解析链（remove+add），
            // 对正在播放的条目会把当前索引弹到别的条目（#3↔#0 乒乓），VM 误判换曲后
            // 又去推送另一首的歌词行，形成自我维持的逐句震荡 → 歌词整场重载。
            val args = android.os.Bundle().apply {
                putString("title", line)
                putString("artist", artistText)
            }
            controller.sendCustomCommand(
                androidx.media3.session.SessionCommand(
                    com.sennagiapp.mgaide.service.PlaybackService.ACTION_SET_CAR_LYRICS_METADATA,
                    android.os.Bundle.EMPTY
                ),
                args
            )
        }.onFailure {
            lastCarLyricTitle = null
            lastCarLyricsMediaId = null
        }
    }

    private fun restoreCarLyricsMetadata(controller: MediaController, item: MediaItem, song: MusicItem?) {
        if (lastCarLyricTitle == null) return
        lastCarLyricTitle = null
        // 记下 mediaId，让本次恢复元数据触发的控制器"换曲"回调同样被忽略
        lastCarLyricsMediaId = item.mediaId
        val title = song?.title ?: item.mediaMetadata.title?.toString() ?: return
        val artist = song?.artist ?: item.mediaMetadata.artist?.toString() ?: return
        if (item.mediaMetadata.title?.toString() == title && item.mediaMetadata.artist?.toString() == artist) return
        runCatching {
            android.util.Log.w("MgaideTune", "carRestore: idx=${controller.currentMediaItemIndex} mid=${item.mediaId}")
            // 与 carPush 同路：自定义命令 → 服务端直接 replaceMediaItem，避免 controller 端解析链乒乓
            val args = android.os.Bundle().apply {
                putString("title", title)
                putString("artist", artist)
            }
            controller.sendCustomCommand(
                androidx.media3.session.SessionCommand(
                    com.sennagiapp.mgaide.service.PlaybackService.ACTION_SET_CAR_LYRICS_METADATA,
                    android.os.Bundle.EMPTY
                ),
                args
            )
        }
    }
    fun invalidate() {
        _lyricsRevision.value = System.currentTimeMillis()
    }

    fun clearCarMetadataTrack() {
        lastCarLyricTitle = null
        lastCarLyricsMediaId = null
    }

    fun observePreferences() {
        // 车机歌词开关，与 SettingsPrefs.kt 的 mgaide_prefs/car_lyrics_enabled 保持一致（默认开启）
        // ⚠️ 2026-12-05 修正：这里原来读默认 false，而 SettingsPrefs.kt:887 默认 true ——
        // 新用户 SP 里没有这个键时设置页显示「开」、实际同步却是关的，必须关掉再打开
        // （写入了 SP 才触发监听）才生效。两处默认值统一成 true。
        val carPrefs = app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
        _carLyricsEnabled.value = carPrefs.getBoolean("car_lyrics_enabled", true)
        carPrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "car_lyrics_enabled") _carLyricsEnabled.value = p.getBoolean(key, true)
        }
        carPrefs.registerOnSharedPreferenceChangeListener(carPrefsListener)
        startCarLyricsSync()

        // 悬浮歌词开关，与 SettingsPrefs.kt 的 mgaide_prefs/floating_lyrics_enabled 保持一致（默认关闭）
        _floatingLyricsEnabled.value = carPrefs.getBoolean("floating_lyrics_enabled", false)
        floatingLyricsPrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "floating_lyrics_enabled") _floatingLyricsEnabled.value = p.getBoolean("floating_lyrics_enabled", false)
        }
        carPrefs.registerOnSharedPreferenceChangeListener(floatingLyricsPrefsListener)
        startFloatingLyricsSync()

    }

    fun close() {
        runCatching {
            carPrefsListener?.let {
                app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(it)
            }
        }
        carPrefsListener = null
        runCatching {
            floatingLyricsPrefsListener?.let {
                app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(it)
            }
        }
        floatingLyricsPrefsListener = null
        FloatingLyricsBus.push(null)
    }
}
