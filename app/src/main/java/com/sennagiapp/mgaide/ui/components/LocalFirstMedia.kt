package com.sennagiapp.mgaide.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable

/**
 * 封面解析（本地播放器版）。
 *
 * 原版是「云端字段缓存优先」模型；掏空成本地播放器后 [com.sennagiapp.mgaide.data.model.MusicItem.cover]
 * 本身就是 MediaStore 的 `content://media/external/audio/albumart/<albumId>`，
 * Coil 直接加载即可。保留这两个函数名与签名，是为了让调用方（播放页/迷你播放条/收藏快照）零改动。
 */
@Composable
internal fun rememberLocalFirstCover(item: com.sennagiapp.mgaide.data.model.MusicItem?): Any? =
    item?.cover?.takeIf { it.isNotBlank() }

/** 按「条目身份键 + 封面链接」解析封面。本地版直接透传链接。 */
@Composable
internal fun rememberFavoriteSnapshotCover(stableKey: String?, coverUrl: String?): Any? =
    coverUrl?.takeIf { it.isNotBlank() }

/** 只有链接时使用。本地版直接透传。 */
@Composable
internal fun rememberLocalFirstCoverUrl(url: String?): Any? = url?.takeIf { it.isNotBlank() }

/**
 * 本地文件 URI 追加 `?v=<最后修改时间>`。
 *
 * Coil 的缓存键是 URI 字符串，文件被重写但路径不变时会一直显示旧图；
 * 一被重写 mtime 就变，键随之变化，图片才会重新解码。
 */
internal fun versionedFileUri(uriString: String): String {
    if (!uriString.startsWith("file://")) return uriString
    val path = runCatching { Uri.parse(uriString).path }.getOrNull() ?: return uriString
    val modified = runCatching { java.io.File(path).lastModified() }.getOrDefault(0L)
    return if (modified > 0L) "$uriString?v=$modified" else uriString
}
