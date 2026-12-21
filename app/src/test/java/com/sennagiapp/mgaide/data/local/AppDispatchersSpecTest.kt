package com.sennagiapp.mgaide.data.local

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 冷启动后台任务优先级的护栏（2026-12-09 用户「冷启动应用层面的卡，需要静置一会才流畅」）。
 *
 * ## 为什么要有这条测试
 *
 * 实测冷启动后第 1~2 秒进程里有 **7 个 `DefaultDispatcher` 线程同时在跑**外加 GC，
 * 整机 8 核被吃掉 263% user。它们跟首屏渲染**同档优先级**，于是渲染线程只能排队 ——
 * 用户摸到的就是「刚打开那会儿卡」，等这些活跑完（"静置一会"）才流畅。
 *
 * 修法是把这些启动期任务挪到 [AppDispatchers.Background] / [AppDispatchers.BackgroundIo]
 * （`THREAD_PRIORITY_BACKGROUND`，比 UI 低两档）：滑动时让路、不动时照常满速。
 *
 * ⚠️ 这条测试**必须存在**，因为这种退化是静默的：谁把某处 `AppDispatchers.Background`
 * 改回 `Dispatchers.IO`，编译照样过、功能照样对，只有冷启动的体感会变差 ——
 * 而体感问题最难在回归里被发现。
 *
 * 注意这里断言的是**源码文本**而不是运行时行为：单测是纯 JVM，没有 Android 的
 * `Process.setThreadPriority`，跑不起真实优先级。文本护栏足够拦住"改回去"这一类退化。
 */
class AppDispatchersSpecTest {

    /** 从模块根或仓库根定位源码文件（单测工作目录可能是 app/ 或仓库根）。 */
    private fun source(relPath: String): File {
        val direct = File(relPath)
        return if (direct.exists()) direct else File("app/$relPath")
    }

    private fun assertSource(relPath: String): String {
        val file = source(relPath)
        assertTrue("找不到源码：${file.absolutePath}", file.exists())
        return file.readText()
    }

    @Test
    fun `启动期重活必须走低优先级调度器`() {
        // 这几处是冷启动时最重的活：整库快照同步、冷数据反序列化、云端身份同步、
        // 上次播放会话恢复、全库富化、逐条字段写回。它们原先全在
        // Dispatchers.IO / Dispatchers.Default / viewModelScope(Main) 上，
        // 与 UI 渲染同档 —— 必须留在低优先级通道里。
        val targets = listOf(
            "src/main/java/com/sennagiapp/mgaide/viewmodel/library/MusicLibraryCatalog.kt"
                to "AppDispatchers.BackgroundIo",
            "src/main/java/com/sennagiapp/mgaide/viewmodel/library/ColdSongStorage.kt"
                to "AppDispatchers.BackgroundIo",
            "src/main/java/com/sennagiapp/mgaide/viewmodel/account/MusicAccountSession.kt"
                to "AppDispatchers.Background",
            "src/main/java/com/sennagiapp/mgaide/viewmodel/playback/MusicPlaybackController.kt"
                to "AppDispatchers.BackgroundIo",
            // 2026-12-09 实测补充：这两处才是 T+2s 那个单线程 59.2% 的实体。
            // scheduleEnrichment 是全库富化（CPU 密集），
            // startFieldSyncLocked 是逐条 prefs 读改写（IO 密集）。
            "src/main/java/com/sennagiapp/mgaide/viewmodel/library/LibrarySongCache.kt"
                to "AppDispatchers.BackgroundIo",
        )
        for ((path, token) in targets) {
            val src = assertSource(path)
            assertTrue(
                "$path 里的启动期任务必须走 $token —— 改回 Dispatchers.IO/Default 会与 UI 渲染" +
                    "同档抢核，冷启动后前两秒的卡顿会回来",
                src.contains(token),
            )
        }
    }

    @Test
    fun `调度器必须真的设置后台线程优先级`() {
        // 只写 AppDispatchers.Background 这个"名字"没有意义 —— 关键是线程启动时
        // 真的调了 Process.setThreadPriority。这条钉住实现本身。
        val src = assertSource("src/main/java/com/sennagiapp/mgaide/data/local/AppDispatchers.kt")
        assertTrue(
            "AppDispatchers 必须调用 Process.setThreadPriority —— 否则只是换了个线程池名字，优先级没变",
            src.contains("Process.setThreadPriority"),
        )
        assertTrue(
            "必须用 THREAD_PRIORITY_BACKGROUND（比 UI 低两档）。用 DEFAULT 等于没改",
            src.contains("THREAD_PRIORITY_BACKGROUND"),
        )
        // 两个通道都要有：CPU 型用 2 条线程，IO 型用 4 条（等待磁盘时能重叠）
        assertTrue("必须有 Background 通道", src.contains("val Background:"))
        assertTrue("必须有 BackgroundIo 通道", src.contains("val BackgroundIo:"))
    }

    @Test
    fun `启动期任务不许再退回 Dispatchers Default`() {
        // Dispatchers.Default 的线程优先级是 DEFAULT，与 UI 渲染同档 —— 正是这次问题的根因。
        // 启动期那几处不许再出现它。（MusicLibraryCatalog.start 原先用的 IO，ColdSongStorage
        // 也是 IO，都换掉了；这里额外守一道 Default，防止有人"顺手改成 Default 更合理"。）
        val src = assertSource("src/main/java/com/sennagiapp/mgaide/viewmodel/library/MusicLibraryCatalog.kt")
        val startFn = src.substringAfter("fun start()").substringBefore("fun fetchAllLists")
        assertTrue(
            "MusicLibraryCatalog.start 里不许用 Dispatchers.Default —— 那是 CPU 型全库扫描，" +
                "同档优先级会把首屏渲染挤掉",
            !startFn.contains("Dispatchers.Default"),
        )
    }
}
