package com.sennagiapp.mgaide.ui.components.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 播放界面过渡状态机的不变式。
 *
 * 这些行为以前由「两个布尔量 + 各自的 Animatable」表达，散落在 NavGraph 与 HomeScreen 里，
 * 根本没法单独验证（连"中间态"都不存在）。换成单一 progress 之后，它们成了纯粹的状态转移，
 * 可以直接锁死 —— 这也正是这套改造最实际的收益之一。
 */
class PlayerSheetTransitionStateTest {

    private val screenHeight = 2000f

    @Test
    fun open_setsTargetAndBumpsGeneration() {
        val s = PlayerSheetTransitionState()
        assertEquals(0, s.animationRequest)
        s.open()
        assertTrue(s.targetOpen)
        assertEquals(1, s.animationRequest)
        // 幂等：重复 open 不得再触发一次动画，否则会打断正在跑的展开动画
        s.open()
        assertEquals(1, s.animationRequest)
    }

    @Test
    fun close_onlyBumpsWhenActuallyOpen() {
        val s = PlayerSheetTransitionState()
        s.close()
        assertEquals(0, s.animationRequest)
        s.open()
        s.close()
        assertFalse(s.targetOpen)
        assertEquals(2, s.animationRequest)
    }

    @Test
    fun drag_upMotionIncreasesProgress_andClampsAtBothEnds() {
        val s = PlayerSheetTransitionState()
        s.beginDrag(fromMini = true)
        assertTrue(s.isDragging)
        // 手指上滑时 delta 为负 → progress 增加
        s.dragBy(-500f, screenHeight)
        assertEquals(0.25f, s.progress, 1e-4f)
        s.dragBy(-100000f, screenHeight)
        assertEquals(1f, s.progress, 1e-4f)
        s.dragBy(100000f, screenHeight)
        assertEquals(0f, s.progress, 1e-4f)
    }

    @Test
    fun drag_startedFromMiniIsRecorded() {
        val s = PlayerSheetTransitionState()
        s.beginDrag(fromMini = true)
        assertEquals(PlayerInputOwner.MINI, s.inputOwner)
        s.endDrag(0f, screenHeight)
        s.beginDrag(fromMini = false)
        assertEquals(PlayerInputOwner.FULL, s.inputOwner)
    }

    @Test
    fun endDrag_flingDecidesOwnerOverPosition() {
        val s = PlayerSheetTransitionState()
        s.beginDrag(fromMini = true)
        // 只走到 20%，但向上甩得足够快 → 仍然判定为"展开"
        s.dragBy(-400f, screenHeight)
        assertEquals(0.2f, s.progress, 1e-4f)
        s.endDrag(velocityPxPerSec = -1200f, screenHeightPx = screenHeight)
        assertTrue(s.targetOpen)
        assertFalse(s.isDragging)
    }

    @Test
    fun endDrag_withoutFling_fallsBackToHalfwayRule() {
        val s = PlayerSheetTransitionState()
        s.open()
        s.progress = 1f
        s.beginDrag(fromMini = false)
        // 从铺满（1f）往下拖到 0.4：不到一半，且没有向下甩动 → 收回
        s.dragBy(1200f, screenHeight)
        assertEquals(0.4f, s.progress, 1e-4f)
        s.endDrag(0f, screenHeight)
        assertFalse(s.targetOpen)

        // 停在 0.6（已过半）→ 继续展开
        s.beginDrag(fromMini = false)
        s.dragBy(-400f, screenHeight)
        assertEquals(0.6f, s.progress, 1e-4f)
        s.endDrag(0f, screenHeight)
        assertTrue(s.targetOpen)
    }

    @Test
    fun endDrag_ignoredWhenNotDragging() {
        val s = PlayerSheetTransitionState()
        val before = s.animationRequest
        s.endDrag(-3000f, screenHeight)
        // 没有 beginDrag 就收到拖拽结束（draggable 的 onDragStopped 总是会回调），
        // 不得产生任何状态变化 —— 否则会出现"手指没动却自己弹开"
        assertEquals(before, s.animationRequest)
        assertFalse(s.targetOpen)
    }

    @Test
    fun fullMounted_coversWholeTransitionWindow() {
        val s = PlayerSheetTransitionState()
        assertFalse(s.fullMounted)
        s.open()
        assertTrue(s.fullMounted)
        // 过渡中间：必须保持挂载，否则图层会被销毁、合成器无内容可画
        s.progress = 0.5f
        assertTrue(s.fullMounted)
        // 8.6.685 起不再卸载：首次打开后宿主**永久常驻**（对齐 Melox 的 hasBeenShown）。
        // 收起归零后仍然挂载 —— 这正是「展开不用每次从零重建」的前提。
        s.close()
        s.progress = 0f
        assertTrue(s.fullMounted)
    }

    @Test
    fun hasBeenShown_sticksAfterFirstOpen() {
        // 常驻标记只能由「打开」置真，且**不可回退**：一旦为真，close 也不清除。
        // 若被清除，收起态就会卸载宿主，下次展开又回到"重组 + 重解码 + 重录图层"的老路。
        val s = PlayerSheetTransitionState()
        assertFalse(s.hasBeenShown)
        s.progress = 0.5f
        assertFalse("过渡中但没打开过，不该算已展示", s.hasBeenShown)
        s.open()
        assertTrue(s.hasBeenShown)
        s.close()
        s.progress = 0f
        assertTrue("收起后必须保持常驻标记", s.hasBeenShown)
        assertTrue(s.fullMounted)
    }

    @Test
    fun visibleAtRest_falseWhenCollapsedOrDragging() {
        // 自驱动背景动画（流光/彩色流光/Ken Burns）的唯一开关。
        // 常驻后收起态仍在组合树里，判据若不为假，这些 30/60fps 循环会在看不见的地方一直跑。
        val s = PlayerSheetTransitionState()
        assertFalse("收起态不可见", s.visibleAtRest)
        s.open()
        s.progress = 1f
        assertTrue("铺满且静止才可见", s.visibleAtRest)
        s.progress = 0.5f
        assertFalse("过渡中不算", s.visibleAtRest)
    }

    @Test
    fun needsCollapsedLayerFill_onlyUntilFullLayersRecorded() {
        // 收起态补录：只补到两路 FULL 图层录好为止，之后停止 ——
        // 若判据一直为真，收起态会每帧重录两块整屏图层（比不改还糟）。
        // ⚠️ 不能用 layeredReady 作判据：它还要求 MINI_CONTENT 已录，
        // 而收起态迷你内容层同样不录 ⇒ 会永远为真。
        val s = PlayerSheetTransitionState()
        s.open()
        s.progress = 1f
        s.close()
        s.progress = 0f
        assertTrue("刚收起、两路还没录", s.needsCollapsedLayerFill)
        s.markRecorded(
            com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole.FULL_BACKGROUND,
            androidx.compose.ui.unit.IntSize(1080, 2400),
        )
        assertTrue("只录好一路仍要继续补", s.needsCollapsedLayerFill)
        s.markRecorded(
            com.sennagiapp.mgaide.ui.components.playback.PlayerSheetLayerRole.FULL_CONTENT,
            androidx.compose.ui.unit.IntSize(1080, 2400),
        )
        assertFalse("两路都录好就停", s.needsCollapsedLayerFill)
    }

    @Test
    fun isStill_onlyAtBothEnds() {
        val s = PlayerSheetTransitionState()
        assertTrue(s.isStill)
        s.progress = 0.5f
        assertFalse(s.isStill)
        s.progress = 1f
        assertTrue(s.isStill)
    }

    @Test
    fun openAndClose_discardPendingFlingVelocity() {
        // 拖拽甩到一半松手会往状态里塞一个速度；此后任何一次程序化 open/close
        // 都必须从静止起手 —— 否则弹簧会带着那个大初速度直接冲到终点，
        // 表现出来就是"点击以后没有动画，播放界面直接出现"。
        val s = PlayerSheetTransitionState()
        s.beginDrag(fromMini = true)
        s.dragBy(-400f, screenHeight)
        s.endDrag(velocityPxPerSec = -6000f, screenHeightPx = screenHeight)
        assertTrue("甩动速度应当已注入", abs(s.pendingVelocity) > 0.01f)

        s.close()
        assertEquals(0f, s.pendingVelocity, 1e-6f)

        s.beginDrag(fromMini = false)
        s.dragBy(400f, screenHeight)
        s.endDrag(velocityPxPerSec = 6000f, screenHeightPx = screenHeight)
        assertTrue(abs(s.pendingVelocity) > 0.01f)
        s.open()
        assertEquals(0f, s.pendingVelocity, 1e-6f)
    }

    @Test
    fun injectedVelocity_isClamped() {
        // 速度按整屏高度归一化后偶发很大的值，直接喂给弹簧会退化成瞬移
        val s = PlayerSheetTransitionState()
        s.beginDrag(fromMini = true)
        s.dragBy(-400f, screenHeight)
        s.endDrag(velocityPxPerSec = -60000f, screenHeightPx = screenHeight)
        assertTrue(
            "注入弹簧的速度必须被夹紧",
            abs(s.pendingVelocity) <= PlayerSheetTransitionState.MAX_SETTLE_VELOCITY + 1e-6f,
        )
    }
}
