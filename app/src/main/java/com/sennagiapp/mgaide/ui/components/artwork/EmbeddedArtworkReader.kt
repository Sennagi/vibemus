package com.sennagiapp.mgaide.ui.components.artwork

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri

/**
 * 读取音频文件内嵌的封面（移植 Melox 同名函数）。
 *
 * ⚠️ 与参考实现的差异：Melox 用 `io.github.kyant0:taglib` 的 `TagLib.getFrontCover`
 * （再加 WAV 兜底）。MGAide 原本就靠 `MediaMetadataRetriever` 取内嵌封面，
 * 且为一个封面再引第三方库不划算 —— 这里改用 `MediaMetadataRetriever.embeddedPicture`，
 * 函数签名与调用方约定保持不变，上层（TrackArtwork / PlaybackArtworkResource）无需改动。
 *
 * 失败一律返回 null（调用方会退回占位图），不抛异常。
 */
internal fun readEmbeddedArtworkData(
    context: Context,
    contentUri: String,
): ByteArray? = runCatching {
    if (contentUri.isBlank()) return@runCatching null
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, Uri.parse(contentUri))
        retriever.embeddedPicture?.takeIf(ByteArray::isNotEmpty)
    } finally {
        runCatching { retriever.release() }
    }
}.getOrNull()
