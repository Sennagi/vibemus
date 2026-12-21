package com.sennagiapp.mgaide.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 底栏实测高度护栏（2026-12-10 用户「底栏好像被往下压了……重启一下又正常了，
 * 你加固一下，可能是被别的控件影响了」）。
 *
 * 症状：底栏 / mini 播放器被永久推歪，重启即恢复。
 * 根因：`MgBottomBar` 用 `positionInWindow()` 实测「上沿到窗口底」，mini 的下边距
 * 直接吃这个值。测量那一刻底栏正被别的机制挪动（编辑态下沉 80dp、搜索 dock 收起、
 * morph 冻结、转屏 insets 归零），测到的就是一个与真实布局无关的数，
 * 而且**不会自己恢复** —— 重启后第一次测量才是干净的。
 *
 * 修法：实测值只当候选，落在设计值 ±24dp 内才采纳，否则沿用上一次可信值。
 */
class BottomBarHeightGuardTest {

    private val navBar = 24.dp

    /**
     * 胶囊高度。写死 54dp 而不是引用 `GlassNavigationBarDefaults.Height` ——
     * miuix 是 Java 21 目标（class 65），单测 JVM 是 17，引用它直接
     * UnsupportedClassVersionError。这里断言的是算法，不是那个常量。
     */
    private val capsule = 54.dp
    private val design = designBottomBarHeight(capsule, navBar) // 54 + 24 = 78dp

    @Test
    fun `设计值就是胶囊高度加导航条 inset`() {
        assertEquals(78f, design.value, 0.01f)
    }

    @Test
    fun `正常实测值必须被采纳`() {
        assertTrue(isPlausibleBottomBarHeight(design, capsule, navBar))
        // 字重/圆角带来的几 dp 抖动属于正常
        assertTrue(isPlausibleBottomBarHeight(design - 2.dp, capsule, navBar))
        assertTrue(isPlausibleBottomBarHeight(design + 3.dp, capsule, navBar))
    }

    @Test
    fun `编辑态下沉导致的偏大值必须被拒绝`() {
        // 底栏整体下沉出屏幕时，实测会掉到 0（上沿贴到窗口底）
        assertFalse(isPlausibleBottomBarHeight(0.dp, capsule, navBar))
        // 下沉 80dp 的中间态
        assertFalse(isPlausibleBottomBarHeight(design - 80.dp, capsule, navBar))
    }

    @Test
    fun `inset 归零导致的偏小值必须被拒绝`() {
        // 转屏瞬间 navigationBars inset 会短暂变 0，此时上沿到窗口底 = 54
        assertFalse(isPlausibleBottomBarHeight(54.dp, capsule, navBar))
        // 三键导航（inset 48dp）归零同理
        assertFalse(isPlausibleBottomBarHeight(54.dp, capsule, 48.dp))
    }

    @Test
    fun `导航条 inset 归零必须沿用上一次的非零值`() {
        // 见过 24dp 之后，任何 0 都不采纳 —— 否则底栏会贴到屏幕底边
        assertEquals(24.dp, stableNavBarInset(24.dp, 0.dp))
        assertEquals(48.dp, stableNavBarInset(48.dp, 0.dp))
        // 首帧就是 0（还没拿到 inset）时只能先给 0，等下一次非零
        assertEquals(0.dp, stableNavBarInset(0.dp, 0.dp))
        // 真实变化（手势 ↔ 三键切换）必须放行
        assertEquals(48.dp, stableNavBarInset(24.dp, 48.dp))
        assertEquals(24.dp, stableNavBarInset(48.dp, 24.dp))
    }

    @Test
    fun `morph 冻结期报出的屏幕外坐标必须被拒绝`() {
        // 冻结/位移期间 positionInWindow 会给出负值或超出窗口的高值
        assertFalse(isPlausibleBottomBarHeight((-40).dp, capsule, navBar))
        assertFalse(isPlausibleBottomBarHeight(4000.dp, capsule, navBar))
    }

    @Test
    fun `NaN 必须被拒绝`() {
        assertFalse(isPlausibleBottomBarHeight(Float.NaN.dp, capsule, navBar))
    }

    @Test
    fun `不可信时原样沿用上一次可信值`() {
        val good = design + 1.dp
        assertEquals(good, acceptBottomBarHeight(good, 0.dp, capsule, navBar))
        assertEquals(good, acceptBottomBarHeight(good, 4000.dp, capsule, navBar))
        assertEquals(good, acceptBottomBarHeight(good, Float.NaN.dp, capsule, navBar))
    }

    @Test
    fun `可信时立刻采纳新值`() {
        val previous = design
        val next = design + 4.dp
        assertEquals(next, acceptBottomBarHeight(previous, next, capsule, navBar))
    }

    @Test
    fun `容差边界是闭区间`() {
        assertTrue(isPlausibleBottomBarHeight(design - BottomBarHeightTolerance, capsule, navBar))
        assertTrue(isPlausibleBottomBarHeight(design + BottomBarHeightTolerance, capsule, navBar))
        assertFalse(
            isPlausibleBottomBarHeight(design - BottomBarHeightTolerance - 1.dp, capsule, navBar),
        )
        assertFalse(
            isPlausibleBottomBarHeight(design + BottomBarHeightTolerance + 1.dp, capsule, navBar),
        )
    }

    /**
     * 2026-12-19 用户截图「不同比例下 mini 播放器底距不同，这位用户的就贴到底栏了」。
     *
     * 根因：部分全面屏 ROM 的 navigationBars bottom inset 为 0 或小于 24dp，而 miuix rc06
     * 的 GlassNavigationBar 底距是 `max(24dp, inset)`。此前设计值按 `54 + inset` 算，
     * 真实测量值（54 + 24）与设计值差出 24dp > 容差 16dp，被判为「不可信」而一直沿用
     * 偏小的初值 —— mini 播放器的 8dp 间距被吃掉，直接叠在胶囊上。
     */
    @Test
    fun `导航条 inset 小于官方最小底距时设计值必须兜底 24dp`() {
        // inset = 0（隐藏手势条的 ROM）
        assertEquals(78f, designBottomBarHeight(capsule, 0.dp).value, 0.01f)
        // inset = 16dp（仅手势提示线）
        assertEquals(78f, designBottomBarHeight(capsule, 16.dp).value, 0.01f)
        // inset = 24dp 恰好等于兜底
        assertEquals(78f, designBottomBarHeight(capsule, 24.dp).value, 0.01f)
        // inset = 48dp（三键）仍按真实 inset 走
        assertEquals(102f, designBottomBarHeight(capsule, 48.dp).value, 0.01f)
    }

    @Test
    fun `inset 为 0 的机型真实测量值必须被采纳而不是拒绝`() {
        // 真实布局：54 + max(24, 0) = 78dp。旧口径设计值 54 → 差 24 被拒 → mini 贴底。
        assertTrue(isPlausibleBottomBarHeight(78.dp, capsule, 0.dp))
        // 扣掉 nudge 后的可见上沿（76dp）同样可信
        assertTrue(isPlausibleBottomBarHeight(76.dp, capsule, 0.dp))
        // 编辑态下沉等异常值仍被拒绝
        assertFalse(isPlausibleBottomBarHeight(54.dp, capsule, 0.dp))
    }
}
