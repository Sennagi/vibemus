package com.sennagiapp.mgaide.data.local

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 缓存搬运（换个位置放已有缓存）的进行状态。 */
sealed interface CacheMoveState {
    data object Idle : CacheMoveState

    /** 正在搬，[progress] ∈ 0..1。 */
    data class Moving(val progress: Float) : CacheMoveState

    data object Done : CacheMoveState

    data class Failed(val reason: String) : CacheMoveState
}

/**
 * 缓存路径卡片的副标题文案（纯函数，便于单测）。
 *
 * 三种形态按用户口径：
 *  - 搬运中 → `移动缓存中 20%`
 *  - 没改过路径 → `默认`
 *  - 改过 → 新路径地址
 *
 * ⚠️ `Failed` 刻意回落到当前位置而不是报错文案：卡片副标题是"当前事实"，
 * 错误信息由页面弹一次提示承载，不然用户会以为缓存位置坏了。
 */
internal fun cachePathSubtitle(
    state: CacheMoveState,
    displayPath: String?,
    defaultLabel: String = "默认",
    // 占位符走的是字面量 replace，不是 String.format —— `%` 无需转义成 `%%`
    movingFormat: String = "移动缓存中 %d%",
): String = when (state) {
    is CacheMoveState.Moving ->
        movingFormat.replace("%d", (state.progress * 100f).toInt().coerceIn(0, 100).toString())

    else -> displayPath?.takeIf { it.isNotBlank() } ?: defaultLabel
}

/**
 * 把已有缓存从当前根搬到待搬运目标（pending），搬完把 pending 转正。
 *
 * ## 为什么"先搬后切"
 * 切换发生在搬运**彻底成功之后**。中断（失败、进程被杀）时 `active` 仍是旧根 ——
 * 数据完整、播放不受影响；pending 留在偏好里，下次启动自动接着搬
 *（条目级幂等：已经在新位置的条目会被跳过）。
 *
 * ## 续跑
 * [start] 可以在任意时刻重复调用（页面进入、应用启动）。已在跑则忽略；
 * 没有 pending 则什么都不做。
 */
object CacheMigrator {

    private const val TAG = "MGAideCacheMigrator"

    /** 最多扫几轮源目录（搬运期间可能有新缓存写进旧根）。 */
    private const val MAX_PASSES = 5

    /** 独立于页面的作用域：用户退出设置页也继续搬。 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<CacheMoveState>(CacheMoveState.Idle)
    val state: StateFlow<CacheMoveState> = _state.asStateFlow()

    @Volatile private var running: Boolean = false

    fun hasPending(context: Context): Boolean = CacheStorage.pendingKind(context) != null

    /**
     * 启动（或继续）一次搬运。
     *
     * @param force 用户**主动**触发的重试（重新选了目录 / 点了"恢复"）。
     *   非 force 的自动续跑（应用启动、进设置页）遇到**同一个目标上次已经失败**时直接跳过 ——
     *   否则每次冷启动都白搬一遍、还多弹一次错误提示。用户想再试就 force = true。
     * @return 是否真的启动 —— false 表示已经在跑、没有待搬运目标、或这个失败过的目标被跳过。
     */
    fun start(context: Context, force: Boolean = false): Boolean {
        val app = context.applicationContext
        if (running) return false
        if (!hasPending(app)) return false
        if (!force && CacheStorage.pendingAlreadyFailed(app)) return false
        running = true
        scope.launch {
            try {
                _state.value = migrate(app)
            } catch (e: Exception) {
                Log.w(TAG, "搬运失败：${e.message}")
                // 记下"这个目标失败了"，避免每次启动都重来一遍（源数据完好，active 未动）
                CacheStorage.markPendingFailed(app)
                _state.value = CacheMoveState.Failed(e.message ?: "搬运失败")
            } finally {
                running = false
            }
        }
        return true
    }

    /** 用户主动放弃搬运（用于"恢复默认"失败后收尾）。 */
    fun reset() {
        if (!running) _state.value = CacheMoveState.Idle
    }

    private fun migrate(context: Context): CacheMoveState {
        val source = CacheStorage.currentFs(context)
        val target = CacheStorage.pendingFs(context)
            ?: throw IllegalStateException("无法访问目标位置")

        // 本来就在目标位置（例如把默认根又选了一遍）
        if (source.isSaf == target.isSaf && source.label == target.label) {
            CacheStorage.commitPending(context)
            return CacheMoveState.Done
        }

        val sourceTree = (source as? SafCacheFs)?.tree

        // ⚠️ 必须**多轮**扫描：搬运期间 active 根还没切，用户若正在听歌/下载，新缓存会继续
        // 写进旧根。一轮扫完再扫一遍，把期间新增的补上，直到源里没有条目。
        // 轮数上限只用于防"边听边搬"把它变成死循环 —— 正常情况下第二轮就空了。
        var doneBytes = 0L
        var pass = 0
        while (pass < MAX_PASSES) {
            val entries = source.listEntries()
            if (entries.isEmpty()) break

            // 进度按"已搬 + 本轮剩余"动态算，中途新增条目不会让百分比倒退
            val totalBytes = (doneBytes + entries.sumOf { it.files.values.sum() }).coerceAtLeast(1L)
            _state.value = CacheMoveState.Moving(
                (doneBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            )

            for (entry in entries) {
                val size = entry.files.values.sum()
                val base = doneBytes
                val reason = source.copyEntryTo(entry.name, target) { delta ->
                    val p = ((base + delta).toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    _state.value = CacheMoveState.Moving(p)
                }
                if (reason != null) {
                    // 条目名是 stableKey 的 sha256，给用户看前 8 位就够定位了
                    throw IllegalStateException("条目搬运失败：${entry.name.take(8)}…（$reason）")
                }

                val copiedSize = target.entryDirSize(entry.name)
                if (size > 0L && copiedSize != size) {
                    throw IllegalStateException("条目搬运校验失败：${entry.name}")
                }
                // 目标确认无误才删源
                source.deleteEntry(entry.name)
                doneBytes += size
            }
            pass++
        }

        CacheStorage.commitPending(context)
        CacheStorage.clearPendingFailed(context)

        // 源是 SAF 目录时收尾：条目已清空，把空目录删掉并释放授权
        if (sourceTree != null) {
            runCatching { source.deleteRootIfEmpty() }
            CacheStorage.releasePermission(context, sourceTree)
        }
        return CacheMoveState.Done
    }
}
