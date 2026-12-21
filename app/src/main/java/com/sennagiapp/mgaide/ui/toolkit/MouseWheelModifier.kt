package com.sennagiapp.mgaide.ui.toolkit

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** 滚轮事件通道 */
private sealed interface WheelEvent {
    data class Scroll(val delta: Float) : WheelEvent
    object ConsumeAccumulator : WheelEvent
}

/**
 * 鼠标滚轮适配修饰符
 * - 非线性滚动：滚轮 delta 经过 ease-out 缓动曲线处理
 * - 越界回弹：超出边界时允许小幅 overshoot 然后弹性返回
 */
fun Modifier.mouseWheelScroll(
    scrollState: Any?,
    easeFactor: Float = 0.6f,
    overshootDp: Float = 12f,
    maxDeltaPerFrame: Float = 300f,
): Modifier = composed {
    val overshootPx = with(LocalDensity.current) { overshootDp.dp.toPx() }

    val scrollable = remember(scrollState, overshootPx) {
        MouseWheelScrollable(scrollState, overshootPx)
    }

    this.pointerInput(scrollState) {
        scrollable.detectMouseWheel(this, easeFactor, maxDeltaPerFrame)
    }

    scrollable.handleWheelEvents()
    Modifier
}

class MouseWheelScrollable(
    private val state: Any?,
    private val overshootPx: Float,
) {
    private var pagerAccumulator: Float = 0f
    private val scrollValueField = try {
        ScrollState::class.java.getDeclaredField("value").apply { isAccessible = true }
    } catch (e: Exception) {
        null
    }

    private val eventChannel =
        kotlinx.coroutines.channels.Channel<WheelEvent>(kotlinx.coroutines.channels.Channel.UNLIMITED)

    suspend fun detectMouseWheel(
        scope: PointerInputScope,
        easeFactor: Float,
        maxDeltaPerFrame: Float,
    ) {
        scope.awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: continue
                val posChange = change.positionChange()
                val rawDelta = posChange.y

                if (abs(rawDelta) < 0.5f) {
                    event.changes.forEach { it.consume() }
                    continue
                }

                val easedDelta = rawDelta * easeFactor
                val clampedDelta = easedDelta.coerceIn(-maxDeltaPerFrame, maxDeltaPerFrame)

                val handled = when (val s = state) {
                    is ScrollState -> handleScrollStateDirect(s, clampedDelta)
                    is LazyListState -> {
                        eventChannel.trySend(WheelEvent.Scroll(clampedDelta))
                        true
                    }
                    is PagerState -> handlePagerPointerInput(s, clampedDelta)
                    else -> false
                }

                if (handled) {
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }

    private fun handleScrollStateDirect(state: ScrollState, delta: Float): Boolean {
        val maxScroll = state.maxValue.toFloat()
        if (maxScroll <= 0f) return false

        val current = (scrollValueField?.get(state) as? Number)?.toFloat()
            ?: state.maxValue.toFloat()
        val newScroll = current + delta
        val clampedValue = newScroll.coerceIn(-overshootPx, maxScroll + overshootPx)
        scrollValueField?.set(state, clampedValue)

        return when {
            newScroll < 0 -> {
                scrollValueField?.setInt(state, newScroll.coerceAtLeast(-overshootPx).toInt())
                true
            }
            newScroll > maxScroll + overshootPx -> {
                val newVal = if (current >= maxScroll) {
                    ((newScroll - maxScroll).coerceAtMost(overshootPx) + maxScroll).toInt()
                } else {
                    maxScroll.toInt()
                }
                scrollValueField?.setInt(state, newVal)
                true
            }
            newScroll > maxScroll -> {
                scrollValueField?.setInt(state, maxScroll.toInt())
                true
            }
            else -> {
                scrollValueField?.setInt(state, newScroll.toInt())
                true
            }
        }
    }

    private fun handlePagerPointerInput(ps: PagerState, delta: Float): Boolean {
        pagerAccumulator += delta
        val threshold = 100f
        if (abs(pagerAccumulator) >= threshold) {
            eventChannel.trySend(WheelEvent.Scroll(delta))
            eventChannel.trySend(WheelEvent.ConsumeAccumulator)
            return true
        }
        return false
    }

    @Composable
    fun handleWheelEvents() {
        val eventFlow = eventChannel.receiveAsFlow()
        val accumRef = remember { floatArrayOf(0f) }

        LaunchedEffect(state, eventFlow) {
            accumRef[0] = pagerAccumulator

            eventFlow.collect { event ->
                when (event) {
                    is WheelEvent.Scroll -> {
                        val delta = event.delta
                        when (val s = state) {
                            is LazyListState -> {
                                launch { handleLazyListState(s, delta) }
                            }
                            is PagerState -> {
                                accumRef[0] += delta
                                val threshold = 100f
                                if (abs(accumRef[0]) >= threshold) {
                                    val direction = sign(accumRef[0]).toInt()
                                    val nextPage =
                                        (s.currentPage + direction).coerceIn(0, s.pageCount - 1)
                                    if (nextPage != s.currentPage) {
                                        s.animateScrollToPage(nextPage)
                                    }
                                    accumRef[0] = 0f
                                }
                            }
                            is ScrollState -> { /* handled directly */ }
                        }
                    }
                    WheelEvent.ConsumeAccumulator -> {
                        accumRef[0] = 0f
                    }
                }
            }
        }
    }

    private suspend fun handleLazyListState(lls: LazyListState, delta: Float) {
        val atTop = lls.firstVisibleItemIndex == 0 && lls.firstVisibleItemScrollOffset <= 1f
        val totalItemsCount = lls.layoutInfo.totalItemsCount
        val atBottom = totalItemsCount > 0 && lls.firstVisibleItemIndex >= totalItemsCount - 1

        when {
            atTop -> {
                val overshootOffset = delta.coerceAtLeast(-overshootPx)
                if (totalItemsCount > 0) {
                    lls.scrollToItem(0, overshootOffset.toInt())
                }
            }
            atBottom -> {
                if (totalItemsCount > 0) {
                    lls.scrollToItem(totalItemsCount - 1, 0)
                }
            }
            else -> {
                lls.scroll { delta }
            }
        }
    }
}
