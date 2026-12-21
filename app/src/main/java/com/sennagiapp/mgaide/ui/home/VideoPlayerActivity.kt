package com.sennagiapp.mgaide.ui.home

import android.app.Activity
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.Window
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sennagiapp.mgaide.ui.theme.MGAideTheme

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerScreen(url: String, onBack: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        mediaPlaybackRequiresUserGesture = false
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            return handleUrlOverride(view, request.url.toString())
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                            return handleUrlOverride(view, url)
                        }
                    }
                    loadUrl(normalizeInitialUrl(url))
                }
            },
            update = { webView ->
                // 横竖屏切换时，Compose 的 fillMaxSize 可能因为系统栏 insets 计算延迟，
                // 导致 WebView 高度略小于实际可用区域。在 update 阶段强制将 WebView
                // 高度同步为父容器的测量高度，消除底部缝隙。
                webView.post {
                    val parent = webView.parent as? android.view.ViewGroup
                    val targetHeight = parent?.height ?: android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    val params = webView.layoutParams
                    if (params.height != targetHeight) {
                        params.height = targetHeight
                        webView.layoutParams = params
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

internal fun normalizeVideoPlaybackUrl(url: String): String {
    return toBilibiliPlayerUrl(url) ?: url
}

private fun normalizeInitialUrl(url: String): String = normalizeVideoPlaybackUrl(url)

private fun handleUrlOverride(view: WebView, rawUrl: String): Boolean {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase() ?: return false

    if (scheme == "http" || scheme == "https") {
        val normalized = toBilibiliPlayerUrl(rawUrl) ?: rawUrl
        return if (normalized != rawUrl) {
            view.loadUrl(normalized)
            true
        } else {
            false
        }
    }

    if (scheme == "bilibili") {
        val normalized = toBilibiliPlayerUrl(rawUrl)
        if (!normalized.isNullOrBlank()) {
            view.loadUrl(normalized)
        }
        return true
    }

    if (scheme == "intent") {
        val normalized = runCatching {
            Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                .getStringExtra("browser_fallback_url")
        }.getOrNull()

        if (!normalized.isNullOrBlank()) {
            view.loadUrl(normalized)
        }
        return true
    }

    return true
}

private fun toBilibiliPlayerUrl(url: String): String? {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null

    if (scheme == "bilibili") {
        val host = uri.host.orEmpty()
        val pathSegments = uri.pathSegments.orEmpty()
        val page = uri.getQueryParameter("page") ?: uri.getQueryParameter("p")

        return when (host) {
            "video" -> {
                val id = pathSegments.firstOrNull().orEmpty()
                when {
                    id.startsWith("BV") -> buildBilibiliPlayerUrl(bvid = id, page = page)
                    id.all { it.isDigit() } -> buildBilibiliPlayerUrl(aid = id, page = page)
                    else -> null
                }
            }

            "bangumi" -> {
                val path = uri.path.orEmpty().trimStart('/')
                if (path.isNotBlank()) "https://www.bilibili.com/bangumi/$path" else null
            }

            else -> {
                if (host.isBlank()) return null
                "https://www.bilibili.com/$host${uri.path.orEmpty()}"
            }
        }
    }

    if (scheme != "http" && scheme != "https") return null

    val host = uri.host?.lowercase().orEmpty()
    val segments = uri.pathSegments.orEmpty()
    if ((host == "www.bilibili.com" || host == "m.bilibili.com") && segments.size >= 2 && segments[0] == "video") {
        val id = segments[1]
        val page = uri.getQueryParameter("p") ?: uri.getQueryParameter("page")
        return when {
            id.startsWith("BV") -> buildBilibiliPlayerUrl(bvid = id, page = page)
            id.startsWith("av") && id.drop(2).all { it.isDigit() } -> buildBilibiliPlayerUrl(aid = id.drop(2), page = page)
            else -> url
        }
    }

    return url
}

private fun buildBilibiliPlayerUrl(aid: String? = null, bvid: String? = null, page: String? = null): String {
    val p = page?.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val params = buildList {
        if (!aid.isNullOrBlank()) add("aid=$aid")
        if (!bvid.isNullOrBlank()) add("bvid=$bvid")
        add("page=$p")
        add("autoplay=1")
        add("high_quality=1")
        add("danmaku=0")
    }
    return "https://player.bilibili.com/player.html?${params.joinToString("&")}"
}
