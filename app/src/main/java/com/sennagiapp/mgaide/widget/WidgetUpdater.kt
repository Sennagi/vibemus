package com.sennagiapp.mgaide.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import coil.imageLoader
import coil.request.ImageRequest
import coil.target.Target
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetUpdater {

    private var lastTitle: String? = null
    private var lastArtist: String? = null
    private var lastIsPlaying: Boolean = false
    private var lastCoverUrl: String? = null

    fun update(
        context: Context,
        title: String?,
        artist: String?,
        coverUrl: String?,
        isPlaying: Boolean
    ) {
        lastTitle = title
        lastArtist = artist
        lastIsPlaying = isPlaying
        lastCoverUrl = coverUrl

        val appContext = context.applicationContext
        if (coverUrl != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // 2026-12-03 用户「左侧经常会丢失专辑图的显示」的**第三个根因**：
                    // 这里原来是 `ImageLoader(appContext)` —— 每次刷新都新建一个 loader，
                    // 而且是**裸 loader**：绕过了 MGAideApplication.newImageLoader() 里配置的
                    // 磁盘缓存（cacheDir/image_cache）与 AppHttp 客户端。
                    // 于是每次切歌都要重新联网拉封面，网络慢/抖动就 onError，
                    // 再叠加下面「失败即置 GONE」的老逻辑，封面就频繁消失。
                    // 改用 Coil 的进程级单例：命中磁盘缓存时是纯本地解码，基本不会失败。
                    val loader = appContext.imageLoader
                    val request = ImageRequest.Builder(appContext)
                        .data(coverUrl)
                        // 按小部件实际高度动态解码（targetCoverPx）：MIUI 上 4×2 实际高度
                        // 150~170dp，@2.75x 封面边长需求 ≈380~460px；此前固定 256 属于
                        // 1.5 倍上采样，是封面发虚的主因。上限 512：更大部件显示端等比缩小不损清晰度
                        .size(MusicWidgetCore.targetCoverPx(appContext))
                        .allowHardware(false)
                        .target(object : Target {
                            override fun onSuccess(result: Drawable) {
                                val bitmap = (result as? BitmapDrawable)?.bitmap
                                // Coil 的 Target 回调默认落在主线程，而 updateWidget 要跑
                                // 合成背景（多次 createBitmap + 圆角遮罩 + 缩放 + Canvas 绘制），
                                // 正好和播放页封面切换动画抢同一帧 → 挪到后台线程
                                CoroutineScope(Dispatchers.Default).launch {
                                    MusicPlayerWidgetProvider.updateWidget(
                                        appContext, title, artist, bitmap, isPlaying
                                    )
                                }
                            }

                            override fun onError(error: Drawable?) {
                                // 2026-12-03 用户「左侧经常会丢失专辑图的显示」：
                                // 加载失败时不能把 null 一路传下去 —— updateAll 只在非空时才写缓存，
                                // 但 renderForId 拿到 null 会把封面置 GONE，一次网络抖动就白掉一块。
                                // 这里退回已缓存的封面（上一条成功加载的那张），实在没有再给 null。
                                MusicPlayerWidgetProvider.updateWidget(
                                    appContext, title, artist,
                                    MusicWidgetCore.cachedCover(appContext), isPlaying
                                )
                            }
                        })
                        .build()
                    loader.enqueue(request)
                } catch (_: Exception) {
                    // 同上：异常路径也退回缓存封面，不要用 null 把封面打掉。
                    MusicPlayerWidgetProvider.updateWidget(
                        appContext, title, artist,
                        MusicWidgetCore.cachedCover(appContext), isPlaying
                    )
                }
            }
        } else {
            MusicPlayerWidgetProvider.updateWidget(appContext, title, artist, null, isPlaying)
        }
    }

    fun getLastState(): Triple<String?, String?, Boolean> {
        return Triple(lastTitle, lastArtist, lastIsPlaying)
    }
}

class WidgetMediaControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra("action") ?: return
        val serviceIntent = Intent(context, com.sennagiapp.mgaide.service.PlaybackService::class.java)

        when (action) {
            "PLAY_PAUSE" -> {
                serviceIntent.action = "ACTION_PLAY_PAUSE"
            }
            "NEXT" -> {
                serviceIntent.action = "ACTION_NEXT"
            }
        }
        context.startService(serviceIntent)
    }
}
