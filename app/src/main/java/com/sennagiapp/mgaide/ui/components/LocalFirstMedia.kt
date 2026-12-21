package com.sennagiapp.mgaide.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.local.FieldCache
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.model.MusicItem
import java.util.concurrent.ConcurrentHashMap

/**
 * 封面「本地优先」模型（云端 JSON 字段级缓存）。
 *
 * json 里该条目的 cover 链接没变 → 直接用已经缓存过的封面文件（零网络、零解码抖动）；
 * 没缓存过才退回云端 URL（Coil 照常显示，随后台字段同步落盘，之后就走本地文件）。
 *
 * 订阅 `songCacheUpdated`：后台字段同步新落了封面文件时，正在显示的行会重新取一次模型，
 * 从云端 URL 切到本地文件。
 *
 * 冷启动/大列表优化：磁盘解析结果（含"尚未缓存"的否定结果）进进程级缓存，按
 * `songCacheUpdated` revision 分桶——
 *  - 同一 revision 内：滚动回收重组、同一首歌出现在多处，全部命中内存，零磁盘调用
 *    （此前每次组合都要对每行做 2~4 次文件系统调用，快速滚动 + 同步期 revision 频繁
 *    递增会在主线程叠加出可感的卡顿）；
 *  - revision 变化：仅可见行各重查一次（新封面落盘 → 该行从云端 URL 切到本地文件）。
 */
@Composable
internal fun rememberLocalFirstCover(item: MusicItem?): Any? =
    rememberFavoriteSnapshotCover(item?.stableKey(), item?.cover)

/**
 * 按「条目身份键 + 封面链接」解析封面，本地优先。
 *
 * 收藏失效提醒弹窗用它：失效条目只剩本地记录的快照，条目身份键是**当初记下来的那串**
 * （含 url），所以播过/下载过的歌即便换了链接、云端条目消失，也还能从播放缓存里取出封面文件。
 */
@Composable
internal fun rememberFavoriteSnapshotCover(stableKey: String?, coverUrl: String?): Any? {
    val context = LocalContext.current
    val revision by MGAideApplication.instance.sharedMusicViewModel.songCacheUpdated.collectAsState()
    val key = stableKey?.trim().orEmpty()
    val link = coverUrl?.trim().orEmpty()
    if (link.isEmpty() && key.isEmpty()) return null
    val local = resolveCachedCover(context, revision, "i|$key|$link") {
        // ① 播放缓存目录里的封面（播放过的歌）→ ② 字段缓存池（按链接）
        val perItem = if (key.isNotEmpty()) SongCache.coverUri(this, key)?.toString() else null
        perItem ?: FieldCache.cachedOrNull(this, FieldCache.KIND_COVER, link)
            ?.let { Uri.fromFile(it).toString() }
    }
    return local?.let { versionedFileUri(it) } ?: coverUrl
}

/**
 * 本地文件 URI 追加 `?v=<最后修改时间>`。
 *
 * 字段更新会**整份重载**并覆盖写 cover.img，但路径不变 —— Coil 的缓存键是 URI 字符串，
 * 不换键就一直显示旧图（用户看到"封面没更新"）。文件一被重写 mtime 就变，键随之变化，
 * 图片才会重新解码。
 */
internal fun versionedFileUri(uriString: String): String {
    if (!uriString.startsWith("file://")) return uriString
    val path = runCatching { Uri.parse(uriString).path }.getOrNull() ?: return uriString
    val modified = runCatching { java.io.File(path).lastModified() }.getOrDefault(0L)
    return if (modified > 0L) "$uriString?v=$modified" else uriString
}

/** 只有链接、没有条目身份时（专辑封面等）使用：按字段缓存池链接命中 */
@Composable
internal fun rememberLocalFirstCoverUrl(url: String?): Any? {
    val context = LocalContext.current
    val revision by MGAideApplication.instance.sharedMusicViewModel.songCacheUpdated.collectAsState()
    val link = url?.trim().orEmpty()
    if (link.isEmpty()) return url
    val local = resolveCachedCover(context, revision, "l|$link") {
        FieldCache.cachedOrNull(this, FieldCache.KIND_COVER, link)
            ?.let { Uri.fromFile(it).toString() }
    }
    return local?.let { versionedFileUri(it) } ?: url
}

// ── 进程级解析缓存 ─────────────────────────────────────────────────────────

private const val COVER_CACHE_MAX_ENTRIES = 6000

private class CoverCacheEntry(val revision: Long, val value: String?)

/** (scope, 标识, 链接) → 上次解析结果；只存字符串，不持有 Context。 */
private val coverResolveCache = ConcurrentHashMap<String, CoverCacheEntry>()

/** 同 revision 直接返回缓存；revision 前进才重查一次磁盘并刷新分桶。 */
private inline fun resolveCachedCover(
    context: Context,
    revision: Long,
    cacheKey: String,
    compute: Context.() -> String?
): String? {
    val entry = coverResolveCache[cacheKey]
    if (entry != null && entry.revision == revision) return entry.value
    val value = runCatching { context.compute() }.getOrNull()
    if (coverResolveCache.size > COVER_CACHE_MAX_ENTRIES) coverResolveCache.clear()
    coverResolveCache[cacheKey] = CoverCacheEntry(revision, value)
    return value
}
