package com.sennagiapp.mgaide

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 本地播放器 Application。
 *
 * 原版在这里恢复了 5 个后台服务（直播监控/MCP/悬浮歌词/雷达/缓存迁移）+ 云端策略探测 +
 * 卡面预热；掏空后只剩：
 * - Coil ImageLoader（播放页封面、迷你条、小组件都用它）；
 * - prefs 预热（首帧不等 XML 解析）；
 * - 悬浮歌词开关若已开则恢复服务（这是播放器特性，保留）。
 */
class MGAideApplication : Application(), ImageLoaderFactory {

    companion object {
        lateinit var instance: MGAideApplication
            private set

        /**
         * 应用级共享的播放 ViewModel。
         *
         * 它是纯播放状态容器（曲库 / 播放控制器 / 收藏 / 历史），生命周期与进程一致，
         * 不依赖任何 NavBackStackEntry —— 首页、设置页、NavGraph 都读这一份，
         * 避免导航作用域副本「从未加载历史、销毁时把时长清零」的老问题。
         */
        val sharedMusicViewModel: MusicViewModel by lazy { MusicViewModel(instance) }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this

        // SharedPreferences 首次打开会把整份 XML 交给自己的线程解析，而第一次 getString
        // 会阻塞等解析完 —— 先"点"一遍让解析与启动流程并行。
        PrefsFiles.StartupWarmup.forEach { name ->
            runCatching { getSharedPreferences(name, MODE_PRIVATE) }
        }

        // Coil 的 ImageLoader 是懒建单例，build 里的 DiskCache 初始化是同步 I/O，
        // 先在 IO 线程把它建好，首帧只需命中缓存。
        appScope.launch { runCatching { imageLoader } }

        // 悬浮歌词：开关已开启则恢复悬浮窗服务（内部含权限与启动失败保护）
        runCatching {
            val prefs = getSharedPreferences(PrefsFiles.Settings, MODE_PRIVATE)
            if (prefs.getBoolean(com.sennagiapp.mgaide.service.FloatingLyricsService.KeyEnabled, false)) {
                com.sennagiapp.mgaide.service.FloatingLyricsService.start(this)
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components { add(ImageDecoderDecoder.Factory()) }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.05)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
