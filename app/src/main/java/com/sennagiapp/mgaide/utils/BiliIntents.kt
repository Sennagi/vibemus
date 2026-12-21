package com.sennagiapp.mgaide.utils

import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri

fun openBiliLiveRoom(context: Context, roomId: Long): Boolean {
    if (roomId <= 0L) return false

    val pkg = "tv.danmaku.bili"
    val bilibiliScheme = Uri.parse("bilibili://live/$roomId")
    val bilibiliSchemeAlt = Uri.parse("bilibili://live/$roomId?broadcast_type=0&is_room_feed=1")
    val httpsUrl = Uri.parse("https://live.bilibili.com/$roomId")

    val candidates = ArrayList<Intent>(8)

    runCatching {
        candidates += Intent.parseUri(
            "intent://live.bilibili.com/$roomId#Intent;scheme=https;package=$pkg;end",
            0
        )
    }
    runCatching {
        candidates += Intent.parseUri(
            "intent://live/$roomId#Intent;scheme=bilibili;package=$pkg;end",
            0
        )
    }

    candidates += Intent(Intent.ACTION_VIEW, bilibiliScheme).setPackage(pkg)
    candidates += Intent(Intent.ACTION_VIEW, bilibiliSchemeAlt).setPackage(pkg)
    candidates += Intent(Intent.ACTION_VIEW, httpsUrl).setPackage(pkg)
    candidates += Intent(Intent.ACTION_VIEW, httpsUrl)

    for (intent in candidates) {
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        try {
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    return false
}

/**
 * 在外部浏览器中打开 URL
 * @param context 上下文
 * @param url 要打开的 URL
 * @return 是否成功打开
 */
fun openInExternalBrowser(context: Context, url: String): Boolean {
    if (url.isBlank()) return false

    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false

    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: Exception) {
        false
    }
}
