package com.sennagiapp.mgaide.ui.search

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.utils.LrcParser
import com.sennagiapp.mgaide.utils.LyricContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 搜索结果里的一条歌词命中：命中的是 [item] 这首歌，命中在 [line] 这一句（已去掉时间轴与
 * 制作信息、双语歌词只取主行），[line] 里包含搜索词（大小写不敏感）。
 */
internal data class LyricMatch(
    val item: MusicItem,
    val line: String,
)

/**
 * 进程级歌词索引：所有歌的「可搜索歌词行」。
 *
 * 为什么放进程级：搜索框每输入一个字都要重新查歌词，不能每次重读文件；而首页列表/搜索浮层
 * 的 `remember` 会在离开搜索时销毁。进程级缓存 + 按 `stableKey` 失效，搜索框重新打开时命中仍在。
 *
 * 线程模型：只在 IO 线程写、主线程读。主线程读的是 `snapshot`（不可变 Map），
 * 写入后整体替换 `snapshot` 引用再 `revision++`，读侧靠 `revision` 触发重组，不会读到半成品。
 */
private object LyricSearchIndex {
    /** 每首歌可搜索的行（主行 + 翻译副行，副行常是中文翻译，搜中文也要命中）。 */
    private class IndexedSong(val lines: List<String>)

    /** key = `MusicItem.stableKey()`。 */
    private var index: Map<String, IndexedSong> = emptyMap()

    /** 索引内容变更计数：读侧在 remember 里当 key 用（主线程写、主线程读）。 */
    var revision by mutableIntStateOf(0)
        private set

    /** 上次对齐时的曲库 key 快照，曲库变了才重建。 */
    private var indexedKeys: List<String> = emptyList()

    /** 正在扫描中的 key 集合（防重复扫描；只在主线程访问）。 */
    private val inFlight = HashSet<String>()

    /** 启动一次后台补读：结果在主线程写回索引（不在 IO 线程碰 Compose 状态）。 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /**
     * 与 [songs] 对齐：同步移除曲库里已不存在的歌；新出现的歌异步读取歌词后补进索引。
     * 已有索引的歌不重读。
     */
    fun sync(context: Context, songs: List<MusicItem>) {
        val keys = songs.map { it.stableKey() }
        if (keys == indexedKeys) return
        val alive = keys.toSet()
        val removed = index.keys - alive
        if (removed.isNotEmpty()) {
            index = index - removed
            revision++
        }
        indexedKeys = keys
        for (song in songs) {
            val key = song.stableKey()
            if (key in index || !inFlight.add(key)) continue
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching { parseSearchableLines(context, song) }.getOrDefault(emptyList())
                }
                index = index + (key to IndexedSong(parsed))
                revision++
            }
        }
    }

    /** 命中列表：按曲库顺序返回（每首歌最多一条，取第一句命中的歌词）。 */
    fun search(songs: List<MusicItem>, query: String): List<LyricMatch> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val result = ArrayList<LyricMatch>()
        for (song in songs) {
            val indexed = index[song.stableKey()] ?: continue
            val hit = indexed.lines.firstOrNull { it.lowercase().contains(q) } ?: continue
            result += LyricMatch(item = song, line = hit)
        }
        return result
    }

    /** 读一首歌的歌词文本 → LRC 解析 → 可搜索的行（已滤掉制作信息与纯括注）。 */
    private fun parseSearchableLines(context: Context, song: MusicItem): List<String> {
        val text = readLyricTextForSearch(context, song)
        if (text.isBlank()) return emptyList()
        val entries = runCatching {
            LrcParser.parse(text, LyricContext(title = song.title, artist = song.artist))
        }.getOrDefault(emptyList())
        val out = ArrayList<String>()
        for (entry in entries) {
            entry.mainText.lines().forEach { line ->
                val t = line.trim()
                if (t.isNotEmpty()) out += t
            }
            entry.subText?.lines()?.forEach { line ->
                val t = line.trim()
                if (t.isNotEmpty() && t !in out) out += t
            }
        }
        return out
    }

    /** 歌词文本来源与播放页同口径：伴生 .lrc（`song.lyrics`）→ 音频内嵌歌词。 */
    private fun readLyricTextForSearch(context: Context, song: MusicItem): String {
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
        val audioUri = song.url
        if (audioUri.isNullOrBlank()) return ""
        val parsed = com.sennagiapp.mgaide.utils.EmbeddedLyricsReader.read(context, audioUri)
        if (parsed.isNotBlank()) return parsed
        return runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                when {
                    audioUri.startsWith("content://") -> retriever.setDataSource(context, android.net.Uri.parse(audioUri))
                    audioUri.startsWith("file://") -> retriever.setDataSource(android.net.Uri.parse(audioUri).path.orEmpty())
                    else -> retriever.setDataSource(audioUri)
                }
                retriever.extractMetadata(5)?.trim().orEmpty()
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrDefault("")
    }
}

/**
 * 在首页组合里挂载歌词索引：曲库变化时让索引与 [songs] 对齐（新歌补读歌词、下架歌移除）。
 * 索引构建在后台线程，不阻塞首帧；搜索框输入时 [LyricSearchIndex.search] 直接查内存。
 */
@Composable
internal fun rememberLyricSearchIndex(songs: List<MusicItem>) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(songs) {
        LyricSearchIndex.sync(context, songs)
    }
}

/**
 * 读一次索引修订号：调用方把它放进 `remember(...)` 的 key 里，后台补读歌词完成后
 * 搜索结果自动刷新（搜索结果与索引的可见性保持同步）。
 */
@Composable
internal fun lyricSearchRevision(): Int = LyricSearchIndex.revision

/** 搜索歌词：返回命中歌曲与命中的那句歌词，按曲库顺序。 */
internal fun searchLyricMatches(songs: List<MusicItem>, query: String): List<LyricMatch> =
    LyricSearchIndex.search(songs, query)
