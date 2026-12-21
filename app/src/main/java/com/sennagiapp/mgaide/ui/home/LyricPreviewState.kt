package com.sennagiapp.mgaide.ui.home

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.utils.LrcEntry
import com.sennagiapp.mgaide.utils.LrcParser
import com.sennagiapp.mgaide.utils.LyricContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 首页歌词块的**全部状态**：抽中的那首歌 + 抽中的连续两句 + 歌词是否已读完。
 *
 * 照抄 MGAide `LyricPreviewState`：状态不能放在 `LazyColumn` 的 item 里（滚出视口 item 销毁、
 * `remember` 一起没了，滚回来就重新抽歌）。所以抽歌 / 抽句 / 读歌词全部在这里（页面级持有），
 * item 反复销毁重建都只是「重画」。
 * 换歌只剩两个时机：重启（组合消失）、用户主动下拉刷新（[rememberLyricPreview] 的 refreshToken +1）。
 *
 * 与 MGAide 的差异：MGAide 的歌是云端 json 配的 `lyrics`（lrc 下载地址）；VibeMus 是本地播放器，
 * 歌词来源 = `song.lyrics`（伴生 .lrc）→ 音频文件内嵌歌词（ID3 USLT / FLAC LYRICS / MP4 ©lyr）。
 */
@Stable
internal class LyricPreviewState(
    /** 生成本实例时的换歌令牌（见 [LyricPreviewHolder]）。 */
    internal val refreshToken: Int = 0,
) {
    /** 抽中的歌（钉住；只在 [refreshToken] 变化时重抽）。 */
    internal var song by mutableStateOf<MusicItem?>(null)

    /** 这首歌里可用的歌词行（已滤掉制作信息、纯括注行）。 */
    internal var lines by mutableStateOf<List<LrcEntry>>(emptyList())

    /** 从 [lines] 里抽中的连续两句；为空表示没有可显示的歌词。 */
    internal var pair by mutableStateOf<List<LrcEntry>>(emptyList())

    /**
     * 这首歌**是否真的没有歌词**（读完了、且过滤后一句有效歌词都不剩）。
     * 为 true 时调用方**整块不渲染**（MGAide：没歌词的要去掉，不拿歌名/歌手凑一个"歌词块"）。
     */
    internal var hasNoLyric by mutableStateOf(false)

    /**
     * 这首歌的歌词是否**已经读完**（读失败也算读完）。
     * 必须与「lines 为空」区分开：空 lines 有两种含义 —— 还没读 / 这首歌确实没歌词。
     */
    internal var loaded by mutableStateOf(false)

    /** 已经为哪首歌读过歌词（`MusicItem.stableKey()`）。页面重建后 effect 重启时靠它跳过重抽。 */
    internal var loadedSongKey: String? = null

    /**
     * 本令牌下已经判定「确实没歌词」的歌。读完发现没内容就换下一首，
     * 这个集合保证每首最多试一次 —— 否则会在几首无歌词歌之间来回跳，变成死循环。
     */
    internal val triedNoLyricKeys = mutableSetOf<String>()
}

/**
 * 跨组合存活的歌词状态：状态挂在进程级单例上，页面销毁重建只是重画。
 * **只有进程重启才换歌**；用户主动下拉刷新通过 refreshToken 显式 +1 强制重抽。
 */
private object LyricPreviewHolder {
    private var token: Int = -1
    private var cached: LyricPreviewState? = null

    fun obtain(refreshToken: Int): LyricPreviewState {
        val current = cached
        if (current != null && token == refreshToken) return current
        return LyricPreviewState(refreshToken).also {
            token = refreshToken
            cached = it
        }
    }
}

/**
 * 收齐 [LyricPreviewState]。必须在列表**外面**调用（页面级），否则又会被 item 生命周期带走。
 *
 * @param songs 全库曲目
 * @param refreshToken 只有「重启 / 下拉刷新」会变；变了才重抽一首、重抽两句
 */
@Composable
internal fun rememberLyricPreview(
    songs: List<MusicItem>,
    refreshToken: Int,
): LyricPreviewState {
    val context = LocalContext.current
    val state = remember(refreshToken) { LyricPreviewHolder.obtain(refreshToken) }

    // 抽歌：曲库可能首帧还是空的，等它真正有内容再抽；抽过就不再动。
    // 本地播放器没有「填了歌词字段」这个预筛条件（歌词是否内嵌要读文件才知道），直接从全库随机抽。
    LaunchedEffect(songs, refreshToken) {
        if (state.song == null && songs.isNotEmpty()) {
            state.song = songs.randomOrNull()
        }
    }

    // 读歌词 + 抽连续两句：只在「换了歌」时跑一次
    LaunchedEffect(state.song) {
        val song = state.song
        // 已经为这首歌读过 → 直接跳过（页面重建后 effect 会重启，不拦就会重新抽句）
        if (song != null && state.loadedSongKey == song.stableKey() && state.loaded) return@LaunchedEffect
        state.loaded = false
        state.lines = emptyList()
        state.pair = emptyList()
        state.hasNoLyric = false
        if (song == null) return@LaunchedEffect

        val parsed = withContext(Dispatchers.IO) {
            val text = readLyricTextForPreview(context, song)
            if (text.isBlank()) {
                emptyList()
            } else {
                runCatching {
                    LrcParser.parse(text, LyricContext(title = song.title, artist = song.artist))
                }.getOrDefault(emptyList())
            }
        }
        val usable = parsed.filter { entry ->
            val text = entry.mainText.trim()
            text.isNotEmpty() && !isLyricMetadataLine(text)
        }
        state.lines = usable
        state.hasNoLyric = usable.isEmpty()
        state.pair = if (usable.size >= 2) {
            val start = (0..usable.size - 2).random()
            listOf(usable[start], usable[start + 1])
        } else {
            emptyList()
        }
        state.loaded = true
        state.loadedSongKey = song.stableKey()

        // 这首歌确实没歌词 → 换下一首、且本令牌下没试过的歌（每首最多试一次，不会死循环）
        if (state.hasNoLyric) {
            state.triedNoLyricKeys += song.stableKey()
            val next = songs
                .filter { it.stableKey() !in state.triedNoLyricKeys }
                .randomOrNull()
            if (next != null) {
                state.song = next
            }
        }
    }

    return state
}

/**
 * 首页预览块读歌词文本：伴生 .lrc（`song.lyrics`）→ 音频内嵌歌词。
 * 与 `MusicViewModel.loadLyrics` 同一口径（那边是 private，这里按预览块需要重写一份最小实现）。
 */
private fun readLyricTextForPreview(context: android.content.Context, song: MusicItem): String {
    val lrcUrl = song.lyrics
    if (!lrcUrl.isNullOrBlank()) {
        val text = runCatching {
            when {
                lrcUrl.startsWith("http") -> java.net.URL(lrcUrl).readText()
                lrcUrl.startsWith("content://") -> context.contentResolver
                    .openInputStream(android.net.Uri.parse(lrcUrl))
                    ?.use { it.readBytes().toString(Charsets.UTF_8) }
                    .orEmpty()
                lrcUrl.startsWith("file://") ->
                    java.io.File(android.net.Uri.parse(lrcUrl).path.orEmpty())
                        .takeIf { it.exists() }?.readText().orEmpty()
                else -> java.io.File(lrcUrl).takeIf { it.exists() }?.readText().orEmpty()
            }
        }.getOrDefault("")
        if (text.isNotBlank()) return text
    }
    return readEmbeddedLyricsForPreview(context, song.url)
}

/**
 * 读音频文件内嵌歌词：优先字节级自解析（ID3 USLT / FLAC LYRICS / MP4 ©lyr），
 * 兜底 `MediaMetadataRetriever`（部分 OEM 不返回该字段）。失败返回空串。
 */
internal fun readEmbeddedLyricsForPreview(context: android.content.Context, audioUri: String?): String {
    if (audioUri.isNullOrBlank()) return ""
    val parsed = com.sennagiapp.mgaide.utils.EmbeddedLyricsReader.read(context, audioUri)
    if (parsed.isNotBlank()) return parsed
    return runCatching {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            when {
                audioUri.startsWith("content://") -> retriever.setDataSource(context, Uri.parse(audioUri))
                audioUri.startsWith("file://") -> retriever.setDataSource(Uri.parse(audioUri).path.orEmpty())
                else -> retriever.setDataSource(audioUri)
            }
            retriever.extractMetadata(5)?.trim().orEmpty()
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault("")
}
