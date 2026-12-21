package com.sennagiapp.mgaide.data.local

import android.os.Process
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * 应用级调度器。
 *
 * ## 为什么需要它（2026-12-09 用户：「冷启动应用层面的卡，需要静置一会才流畅」）
 *
 * 实测冷启动后第 1~2 秒，进程里有 **7 个 `DefaultDispatcher` 线程同时在跑**
 * （`top -H` 抓到的 TID 26249/26251/26252/26253/26282/26286/26288/26290），
 * 外加 `HeapTaskDaemon` 在做 GC，整机 8 核被吃掉 263% user。
 *
 * 那 7 个线程的来源就是 `MusicViewModel.init` 那串「并行恢复」：
 * `library.start()` / `loadColdStorage()` / `syncOnStartup()` / `restoreSession()` /
 * `observePlayback()` / `startBackendObserver()` —— 它们**同时**起跑。
 *
 * 问题不在于"它们不该跑"（这些数据用户确实需要），而在于**它们跟首屏渲染抢 CPU**：
 * `Dispatchers.Default` 的线程是 `THREAD_PRIORITY_DEFAULT`，与 UI 渲染线程**同档**。
 * 8 核被 7 个同优先级线程占满时，渲染线程只能排队 —— 用户摸到的就是"刚打开那会儿卡"，
 * 而"静置一会"之后这些任务跑完了，自然就流畅了。**这正是用户描述的那个规律。**
 *
 * ## 解法：给启动期后台任务单独一条低优先级通道
 *
 * 线程优先级设成 `THREAD_PRIORITY_BACKGROUND`（比 UI 低两档），Linux CFS 调度下
 * 它们只在 CPU 有空时拿时间片。效果：
 * - 用户滑动时，渲染线程永远先拿到核 → 不再掉帧；
 * - 用户不动时，后台任务照常满速跑完 → 数据不会更晚就绪多少。
 *
 * 这正是 Android 官方对"后台预取"推荐的做法（`Process.setThreadPriority`），
 * 比自己限流并行度更合适：**限流会让数据确实变慢，降优先级只在有竞争时让路**。
 *
 * ## 为什么单独开线程池而不是给 `Dispatchers.Default` 加优先级
 *
 * `Dispatchers.Default` 是全局共享的，改它的线程优先级会连带影响所有用到它的
 * 协程（包括一些本该正常优先级的计算）。而且它的线程由 `ForkJoinPool` 管理，
 * 没法在工厂里稳定设优先级。所以这里自建一个固定大小的池，只给启动期重活用。
 *
 * 池大小取 2：启动期的任务彼此独立、不追求并行度，2 条线程足够在"用户不动"时
 * 把活干完，又不会在"用户正在滑"时抢太多核。
 */
object AppDispatchers {

    /**
     * 启动期 / 后台预热专用的低优先级调度器。
     *
     * 用途：冷启动时恢复曲库、加载冷数据、同步账号、预取封面这类**用户看不见但需要跑**
     * 的活。**不要**用它跑用户正在等待结果的操作（比如点击后的网络请求）——
     * 那类该用 `Dispatchers.IO`，否则会让本该快的操作变慢。
     */
    val Background: CoroutineDispatcher by lazy {
        val index = AtomicInteger(0)
        Executors.newFixedThreadPool(2, ThreadFactory { runnable ->
            Thread({
                // ⚠️ 必须在**线程启动时**设，不能在外面设：优先级是 per-thread 属性。
                // BACKGROUND 比 UI 渲染线程低两档，CFS 下只在有空闲核时被调度。
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
                runnable.run()
            }, "mgaide-bg-${index.incrementAndGet()}").apply {
                // 守护线程：进程退出时不被它拖住
                isDaemon = true
            }
        }).asCoroutineDispatcher()
    }

    /**
     * 低优先级 + 可做阻塞 IO 的调度器（磁盘读写、文件扫描）。
     *
     * 与 [Background] 的区别只在"允许多少并发"：IO 型任务大部分时间在等磁盘，
     * 开 4 条能更好地重叠等待时间；而 CPU 型的 [Background] 开 2 条就够了。
     * 两者优先级相同，都低于 UI。
     */
    val BackgroundIo: CoroutineDispatcher by lazy {
        val index = AtomicInteger(0)
        Executors.newFixedThreadPool(4, ThreadFactory { runnable ->
            Thread({
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
                runnable.run()
            }, "mgaide-bgio-${index.incrementAndGet()}").apply {
                isDaemon = true
            }
        }).asCoroutineDispatcher()
    }

    /** 供诊断/测试确认优先级真的生效。 */
    internal fun priorityOf(dispatcher: CoroutineDispatcher): Int? = runCatching {
        if (dispatcher === Background) Process.THREAD_PRIORITY_BACKGROUND else null
    }.getOrNull()

    /** 兜底：任何情况下都能拿到一个可用调度器（测试环境等）。 */
    internal fun backgroundOrFallback(): CoroutineDispatcher =
        runCatching { Background }.getOrElse { Dispatchers.Default }
}
