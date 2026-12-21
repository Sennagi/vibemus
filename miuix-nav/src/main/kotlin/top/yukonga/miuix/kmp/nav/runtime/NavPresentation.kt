// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package top.yukonga.miuix.kmp.nav.runtime

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import top.yukonga.miuix.kmp.nav.core.NavEntry
import top.yukonga.miuix.kmp.nav.transition.NavGesture
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettle
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import kotlin.time.TimeSource

/** Epsilon around zero within which an entry is treated as the steady-state top. */
private const val TOP_EPSILON = 1e-3f

/** Mutable [NavSettle] backing: per-settle constants plus a per-frame elapsed stamp. */
internal class NavSettleState(
    override val phase: NavSettlePhase,
    override val releaseVelocity: Float,
) : NavSettle {
    override var elapsedMillis: Float by mutableFloatStateOf(0f)
}

/** Anything that can hold the published settle context ([NavPresentation]; a swipe-local holder). */
internal interface NavSettleSink {
    var settle: NavSettle?

    /**
     * Hand-off slot for a gesture-release velocity (depth-units/sec): the renderer's next
     * retarget consumes it exactly once and owns the commit settle. The swipe recognizer routes
     * its commit through here instead of racing the renderer's UNDISPATCHED retarget effect with
     * its own launched settle (which the post-pop disable would cancel anyway).
     */
    var pendingSettleVelocity: Float
}

/**
 * Publishes a [NavSettleState] for the duration of [body], stamping wall-clock elapsed through
 * the provided `onFrame` hook (call it from the settle's per-frame block so the stamp lands in
 * the same frame as the value). The identity-guarded finally never clears a NEWER settle's
 * context: an interrupted settle's coroutine may unwind after its replacement already published.
 */
internal suspend fun NavSettleSink.trackSettle(
    phase: NavSettlePhase,
    releaseVelocity: Float,
    body: suspend (onFrame: () -> Unit) -> Unit,
) {
    val state = NavSettleState(phase = phase, releaseVelocity = releaseVelocity)
    val start = TimeSource.Monotonic.markNow()
    settle = state
    try {
        body { state.elapsedMillis = start.elapsedNow().inWholeMilliseconds.toFloat() }
    } finally {
        if (settle === state) settle = null
    }
}

/**
 * Relative depth of an entry: `animatedTop - entryIndex` (design spec §4.1).
 *
 * The single shared driver `animatedTop` converges to `new.lastIndex`; every entry's visuals are
 * a pure function of this value. The name `relativeDepth` (alias `d`) is contract-fixed.
 */
internal fun relativeDepth(animatedTop: Float, entryIndex: Int): Float = animatedTop - entryIndex

/**
 * Maps a [relativeDepth] to a [NavRole] (design spec §4.1 / §6.1).
 *
 * - `|d| ≤ TOP_EPSILON` -> [NavRole.Top] (steady-state top, jitter-tolerant);
 * - `d > TOP_EPSILON` -> [NavRole.Covered] (below the top, possibly culled by [isVisibleAt]);
 * - `d < -TOP_EPSILON` -> [NavRole.Outgoing] when [isRemoving], else [NavRole.Incoming].
 *
 * Boundary ownership: the transition between layers `i` and `i-1` is governed by the upper
 * entry `i`; this classification feeds NavDisplay's choice of the governing transition (§4.3).
 */
internal fun roleFor(relativeDepth: Float, isRemoving: Boolean): NavRole = when {
    relativeDepth > TOP_EPSILON -> NavRole.Covered
    relativeDepth < -TOP_EPSILON -> if (isRemoving) NavRole.Outgoing else NavRole.Incoming
    else -> NavRole.Top
}

/**
 * Visibility window: an entry renders iff `-1 < relativeDepth <= opaqueDepth`.
 *
 * Entries with `d <= -1` are unloaded (fully past the leading edge); entries with
 * `d > opaqueDepth` are culled (fully occluded by an upper opaque layer). Modal-style
 * transitions raise [opaqueDepth] above 1 to keep the lower layer visible.
 *
 * Note: visibility is the authority for whether an entry renders. An entry at exactly `d == -1`
 * is culled here even though [roleFor] would still classify it as [NavRole.Incoming]/
 * [NavRole.Outgoing]; its role is simply never acted upon once it is invisible.
 */
/**
 * 下层保留窗口：顶层之下还额外保持组合的层数。
 *
 * 上游实现是 `relativeDepth > -1f` —— 只保留**顶层 + 它正下方一层**。快速连续返回时，
 * 转场动画从「深度 2」一口气插值到「深度 0」，前半程首页的相对深度一直 < -1，
 * 整棵不参与组合 —— 用户看到的就是内容区空白一帧，直到动画过半才重新组合长回来
 *（2026-11-26 用户反馈「我的页 → 设置 → 二级页 → 快速退回，内容消失一秒；
 *  在二级页等一会再返回就正常」，时序截图证实空白正是转场进行到一半的画面）。
 *
 * 放宽到 4 层：常见子页面栈深度 ≤3，首页因此在整个转场期间保持组合，
 * 返回不再闪空。代价是被盖住的页面多留几页静态组合（不重组、不绘制），可接受。
 */
private const val KEEP_ALIVE_BELOW_TOP = 4f

/**
 * 上限容差：浮点过冲余量。
 *
 * 2026-11-26 实测日志（MGAide「我的」页快速返回空白）：
 *   top=1.0        → Home d=1.0        vis=true   ✅
 *   top=1.0078528  → Home d=1.0078528  vis=false  ❌ ← 整棵 Home 被踢出组合，画面空白
 *   top=0.9972603  → Home d=0.9972603  vis=true   ✅
 *
 * 动画 settle 时 `animatedTop` 会越过目标值一丁点（0.0078 这种量级），而
 * `opaqueDepth` 恒为 1.0，于是 `d <= opaqueDepth` 在这一帧失败 —— 页面被裁掉、
 * 重组、再回来。用户看到的就是「内容消失一秒」。慢速返回时过冲发生在别的位置，
 * 所以不会命中。
 *
 * 给上限留 0.05 的容差即可吸收同类过冲（相当于半帧的动画量级），
 * 不影响「真正被蒙住就裁掉」的语义。
 */
private const val OCCLUSION_EPSILON = 0.05f

internal fun isVisibleAt(relativeDepth: Float, opaqueDepth: Float): Boolean =
    relativeDepth > -(1f + KEEP_ALIVE_BELOW_TOP) &&
        relativeDepth <= opaqueDepth + OCCLUSION_EPSILON

/**
 * Core driver of the whole navigation stack (spec §4.1 / §7.1).
 *
 * Holds the single driving float [animatedTop] and the live presentation set ([presented] = the
 * current back-stack entries UNION the entries still leaving). There is exactly one owner of both
 * the float and the set.
 *
 * @param initialTopIndex the initial value of [animatedTop] (the top index of the initial back stack).
 */
@Stable
internal class NavPresentation(initialTopIndex: Float) : NavSettleSink {
    /**
     * The single driving float for the whole stack (spec §4.1 / §7.1 dual-mode driver).
     *
     * `snapToFinger` during a gesture (1:1, no interpolator); `settleTo` on settle/normal (the shared
     * spring). The renderer reads it lazily inside `graphicsLayer { }` blocks for zero-recomposition
     * per-frame visuals; both extensions live in `runtime/NavDriver.kt`.
     */
    val animatedTop: Animatable<Float, AnimationVector1D> = Animatable(initialTopIndex)

    // Presentation set = current back-stack entries UNION entries still leaving (relative depth > -1).
    private val _presented = mutableStateListOf<NavEntry<*>>()

    /**
     * Entries currently presented, in insertion (append-only) order — NOT stack order after a
     * back-stack reorder; readers needing stack order sort by the index map. Includes leaving entries.
     */
    val presented: List<NavEntry<*>> get() = _presented

    /** Last classified stack mutation; surfaced to the transition scope via `change`. */
    var change: NavChange by mutableStateOf(NavChange.None)
        private set

    /**
     * Live predictive-back gesture context, surfaced to transitions via
     * [top.yukonga.miuix.kmp.nav.transition.NavTransitionScope.gesture]. Snapshot state read
     * inside deferred `graphicsLayer { }` blocks, so per-event updates invalidate draw only.
     *
     * Ownership: the gesture layers (swipe dismiss / predictive back) write it per event. On
     * release the last value is **kept frozen through the settle** — clearing at lift would snap
     * a touch-following transform origin back to center mid-animation — and cleared when the
     * settle resolves (cancel settles back, or the leaving entry unloads on commit).
     */
    var gesture: NavGesture? by mutableStateOf(null)

    /**
     * Threshold-level flag for "a gesture currently owns the float". [gesture] is replaced per
     * event (a fresh [NavGesture] each move), so composition-time readers must subscribe to this
     * derived flag instead: it flips only at gesture start and at gesture resolution.
     */
    val gestureActive: Boolean by derivedStateOf { gesture != null }

    /**
     * Published settle context (see [NavSettle]); written by [trackSettle] around every
     * renderer/gesture-release settle, surfaced to transitions via the scope. Snapshot state:
     * phase/velocity change per settle, elapsed per frame (deferred reads only).
     */
    override var settle: NavSettle? by mutableStateOf(null)

    /**
     * Release velocity (depth-units per second, negative toward pop) estimated from the
     * predictive-back event stream, handed to the renderer's next settle so a flung system back
     * commits with momentum (the reference feeds the gesture velocity into its post-commit
     * spring). Plain (non-snapshot) bookkeeping: written by the gesture layers (predictive back
     * and the edge swipe's commit hand-off), consumed exactly once by the settle launch, cleared
     * on cancel.
     */
    override var pendingSettleVelocity: Float = 0f

    /**
     * Merges the freshly-built [currentEntries] (one per current back-stack key) into the presentation
     * set, preserving leaving entries (flagged via [NavEntry.presentation]'s `isRemoving`) until they
     * are unloaded at relative depth <= -1. [change] is the classification computed by
     * `navReconcile`. Surviving instances are reused so `movableContentOf` identity is preserved, but they
     * adopt the fresh registration payload ([NavEntry.adoptFrom]) so a rebuilt entry provider
     * refreshes live entries instead of leaving them pinned to first-push captures.
     *
     * A [NavChange.None] classification (identical key lists — the reconcile re-ran because the
     * provider changed, not the stack) keeps the previous [change]: an in-flight transition keeps
     * reading the classification that started it.
     */
    fun reconcile(currentEntries: List<NavEntry<*>>, change: NavChange) {
        if (change != NavChange.None) this.change = change
        val currentKeys = currentEntries.mapTo(HashSet(currentEntries.size)) { it.contentKey }
        // Entries that fell off the back stack become "leaving" but stay rendered.
        _presented.forEach { e ->
            if (e.contentKey !in currentKeys) {
                e.presentation = e.presentation.copy(isRemoving = true)
            }
        }
        // Insert newly added current entries (keep existing instances for movableContent identity).
        val presentedKeys = _presented.mapTo(HashSet(_presented.size)) { it.contentKey }
        currentEntries.forEach { e ->
            if (e.contentKey !in presentedKeys) {
                e.presentation = e.presentation.copy(isRemoving = false)
                _presented.add(e)
            } else {
                // Reuse existing instance; clear any stale leaving flag (re-push of same key) and
                // adopt the freshly built registration payload (route key / content / metadata).
                val existing = _presented.first { it.contentKey == e.contentKey }
                existing.presentation = existing.presentation.copy(isRemoving = false)
                existing.adoptFrom(e)
            }
        }
    }

    /** Removes a fully-left entry (relative depth <= -1). Caller releases its per-entry state scopes. */
    fun unload(entry: NavEntry<*>) {
        _presented.remove(entry)
    }
}

/**
 * Remembers a [NavPresentation] across recompositions, seeded with [initialTopIndex].
 *
 * The presentation owns the single driving float and outlives individual recompositions, so it is
 * created once via [remember] and never rebuilt.
 */
@Composable
internal fun rememberNavPresentation(initialTopIndex: Int): NavPresentation = remember { NavPresentation(initialTopIndex.toFloat()) }
