package com.sennagiapp.mgaide.ui.home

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
 * 2026-11-28 用户「那个歌词块，现在用户滑到下面看内容，再回到顶部就变了」。
 *
 * 根因不是随机函数写错，而是**状态放错了层**：抽歌和抽句原本写在
 * `AudioLyricPreview` 内部（`remember` / `remember(lines)`），而它挂在
 * `LazyColumn` 的一个 item 上 —— 滚出视口后 item 会被销毁，`remember` 一起没了；
 * 滚回来是**全新一次组合**，于是重新抽歌、重新随机句子、重新去读歌词。
 *
 * 所以现在把这三件事全部提到页面级（[rememberLyricPreview] 在 `HomeAudioPage`
 * 的组合期调用，位于列表之外），item 反复销毁重建都只是「重画」，不再重新抽。
 * 换歌只剩两个时机：重启（组合消失）、用户主动下拉刷新（[refreshToken] +1）。
 *
 * 顺带解决了另一个隐性问题：歌词是网络/本地文件读取 + 解析，原先每次滚回来都要重读一遍，
 * 现在一首歌只读一次，结果留在 [lines] 里。
 */
@Stable
internal class LyricPreviewState(
    /** 生成本实例时的换歌令牌（见 [rememberLyricPreview] 的全局兜底）。 */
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
     *
     * 2026-12-12 用户「有些歌没歌词你直接把歌名和作者名写在歌词块了。没歌词的你要直接过滤掉」：
     * 云端给没歌词的歌也会配一个 lrc，内容只有 `歌名 - 歌手` 标题头、或者干脆是空的。
     * 以前这里会退回「歌名 / 歌手」两行兜底，看起来就像"歌词只有歌名和作者名"。
     * 现在这个标志为 true 时，调用方**整块不渲染**。
     */
    internal var hasNoLyric by mutableStateOf(false)

    /**
     * 这首歌的歌词是否**已经读完**（读失败也算读完）。
     *
     * 必须与「lines 为空」区分开：空 lines 有两种含义 —— 还没读 / 这首歌确实没歌词。
     * 前者要显示占位（等它到位），后者要退回歌名/歌手兜底。
     * 没有这个标志就会一直卡在占位上（2026-11-28 自查发现）。
     */
    internal var loaded by mutableStateOf(false)

    /**
     * 已经为哪首歌读过歌词（`MusicItem.stableKey()`）。
     *
     * 2026-12-02：页面被 pager / NavDisplay 销毁重建后重新进组合时，下面那条
     * `LaunchedEffect(state.song)` 会**重新启动** —— 它一跑就会清空 lines/pair、
     * 重读歌词、**重新随机抽句**。song 保住了也没用，用户看到的两句还是换了。
     * 这个键用来识别「这首歌已经处理过」，直接跳过。
     */
    internal var loadedSongKey: String? = null

    /**
     * 本令牌下已经判定「确实没歌词」的歌（`MusicItem.stableKey()`）。
     *
     * 2026-12-12 用户「那首歌在 json 里没填歌词字段的直接跳过。你现在出现了没歌词
     * 还占了歌词块的位，导致变成了什么都不显示」。
     *
     * 抽歌时先按 lyrics 字段过滤，但字段有值 ≠ 有歌词（真实语料里 130 份 lrc
     * 只剩一行 `歌名 - 歌手` 标题头，还有纯空文件）。读完发现确实没内容就换下一首，
     * 这个集合保证每首最多试一次 —— 否则会在几首无歌词歌之间来回跳，变成死循环。
     */
    internal val triedNoLyricKeys = mutableSetOf<String>()
}

/**
 * 跨组合存活的歌词状态（2026-12-02）。
 *
 * 用户「从歌曲页切换到我的页，再从我的页切回音频页，歌词块会被刷新，请修复」。
 *
 * 第一层修法是把状态从「LazyColumn 的 item 里」提到「音频页页面级」（2026-11-28 那次）。
 * 但音频页本身是 `HorizontalPager` 的第 0 页 —— 切到「我的」（page 3）后超出
 * `beyondViewportPageCount` 的预取窗口，**整个第 0 页的组合被销毁**，页面级 remember
 * 一样归零，切回来还是重新抽歌。
 *
 * 所以再加一层：状态挂在进程级单例上，页面销毁重建只是重画。
 * HomeScreen 自己也可能被 NavDisplay depth-cull 销毁重建（进二级页/回主壳），
 * 放在它里面仍然会丢 —— 只有进程级能真正扛住「切 tab + 进出二级页」。
 *
 * 生命周期口径与用户要求一致：**只有进程重启才换歌**；用户主动下拉刷新通过
 * [rememberLyricPreview] 的 refreshToken 显式 +1 强制重抽。
 */
private object LyricPreviewHolder {
    private var token: Int = -1
    private var cached: LyricPreviewState? = null

    fun obtain(refreshToken: Int): LyricPreviewState {
        val current = cached
        // 令牌一致 → 复用（含「换歌」这件事已经做过的状态）。
        if (current != null && token == refreshToken) return current
        // 令牌变了（或首次）→ 新建一份，等于重抽。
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
    // 进程级复用（见 LyricPreviewHolder）：同一个令牌下拿到的永远是同一份状态，
    // 页面被 pager / NavDisplay 销毁重建都不会重抽。
    val state = remember(refreshToken) { LyricPreviewHolder.obtain(refreshToken) }

    // 抽歌：曲库可能首帧还是空的，等它真正有内容再抽；抽过就不再动。
    //
    // 2026-12-12 用户「那首歌在 json 里没填歌词字段的直接跳过」：
    // 原来 `songs.randomOrNull()` 从全库随机，会抽到 lyrics 字段为空的歌 ——
    // 那类歌必然没有歌词，歌词块就空着占位、什么都不显示。
    // 现在只从「填了歌词字段」的歌里抽，等于在源头就把没歌词的排除掉。
    LaunchedEffect(songs, refreshToken) {
        if (state.song == null && songs.isNotEmpty()) {
            state.song = songs
                .filter { !it.lyrics.isNullOrBlank() }
                .ifEmpty { songs }
                .randomOrNull()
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
        val url = song.lyrics
        val parsed = if (url.isNullOrBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    LrcParser.parse(
                        lyricsTextOf(context, url),
                        LyricContext(title = song.title, artist = song.artist),
                    )
                }.getOrDefault(emptyList())
            }
        }
        val usable = parsed.filter { entry ->
            val text = entry.mainText.trim()
            text.isNotEmpty() && !isLyricMetadataLine(text)
        }
        state.lines = usable
        // 2026-12-12 用户「没歌词的你要直接过滤掉」：过滤后一句有效歌词都不剩 ⇒ 这首歌没歌词，
        // 调用方整块不渲染（不再拿歌名/歌手名凑一个"歌词块"）。
        state.hasNoLyric = usable.isEmpty()
        state.pair = if (usable.size >= 2) {
            val start = (0..usable.size - 2).random()
            listOf(usable[start], usable[start + 1])
        } else {
            emptyList()
        }
        // 读完了（有歌词或确实没歌词），占位可以撤
        state.loaded = true
        state.loadedSongKey = song.stableKey()

        // 2026-12-12 用户「你现在出现了没歌词还占了歌词块的位，导致变成了什么都不显示」：
        // lyrics 字段有值但内容其实是空的（只剩 `歌名 - 歌手` 标题头 / 空文件 / 纯制作信息），
        // 这类同样不该占着歌词块。抽歌时已按字段过滤，这里补一道内容级兜底：
        // 换下一首还有歌词的、且本令牌下没试过的歌。
        if (state.hasNoLyric) {
            state.triedNoLyricKeys += song.stableKey()
            val next = songs
                .filter { !it.lyrics.isNullOrBlank() }
                .filter { it.stableKey() !in state.triedNoLyricKeys }
                .randomOrNull()
            if (next != null) {
                // 换歌即触发下一轮 effect（song 变了），这次读的是真的还有歌词的歌。
                // 本首已记入 triedNoLyricKeys，不会再来回跳。
                state.song = next
            }
        }
    }

    return state
}
