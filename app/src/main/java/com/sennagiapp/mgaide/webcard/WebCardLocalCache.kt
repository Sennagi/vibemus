package com.sennagiapp.mgaide.webcard

import android.content.Context
import android.net.Uri
import java.io.File

private fun ensureDir(context: Context, name: String): File {
    val dir = File(context.filesDir, name)
    if (!dir.exists()) dir.mkdirs()
    return dir
}

fun webCardImageFile(context: Context, link: String): File {
    val dir = ensureDir(context, "web_card_image")
    val safe = link.hashCode().toString()
    return File(dir, "img_$safe")
}

fun resolveCachedImageUrl(context: Context, link: String): String? {
    val file = webCardImageFile(context, link)
    if (!file.exists()) return null
    if (file.length() <= 0L) return null
    return file.toURI().toString()
}

fun normalizeWebCardLink(link: String): String {
    val trimmed = link.trim()
    if (trimmed.isBlank()) return trimmed
    return Uri.encode(trimmed, ":/?&=%")
}

fun cacheImage(context: Context, link: String, bytes: ByteArray) {
    if (bytes.isEmpty()) return
    val file = webCardImageFile(context, link)
    runCatching { file.writeBytes(bytes) }
}
