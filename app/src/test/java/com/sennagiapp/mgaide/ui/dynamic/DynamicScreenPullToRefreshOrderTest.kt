package com.sennagiapp.mgaide.ui.dynamic

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 动态页下拉刷新的层级顺序护栏（2026-12-09 用户「下拉刷新你也没做」）。
 *
 * 这个 bug 已经踩过两次（MineScreen 8.6.x、动态页 8.6.704），两次根因完全相同，
 * 所以用源码断言把它钉住 —— 光靠注释挡不住后人重排修饰符。
 *
 * **原理**：nestedScroll 的 `onPostScroll` 分发方向是**从内到外**。
 * `BounceOverscroll` 的实现是 `return available`，即「这段位移我吃了」。
 * 于是它挂在谁身上，谁**下游（更外层）**就再也收不到位移：
 *
 *   ✗ 错误：PullToRefresh(外) > bounceOverscroll(中) > 滚动容器(内)
 *            → 回弹层先吃掉 → PullToRefresh 收到 0 → 刷新头永不出现
 *   ✓ 正确：bounceOverscroll(外) > PullToRefresh(中) > 滚动容器(内)
 *            → 刷新头先取走 → 剩下的才回弹
 *
 * 断言方式：在源码里 `bounceOverscroll()` 必须先于 `PullToRefresh(` 出现
 * （修饰符链在上、组件在下），且不能再出现在滚动容器的同一修饰符链上。
 *
 * 2026-12-11 更新：滚动容器从 `Column + verticalScroll(scrollState)` 换成
 * `LazyVerticalStaggeredGrid`（用户「看得越往下就越卡，前面的内容占用太高了，
 * 没有及时释放」）。语义不变，断言目标跟着换。
 */
class DynamicScreenPullToRefreshOrderTest {

    private val source: String by lazy {
        // 单测工作目录是模块根（app/），源码相对路径固定
        File("src/main/java/com/sennagiapp/mgaide/ui/dynamic/DynamicScreen.kt")
            .readText()
    }

    /**
     * 去掉注释行后的源码。
     *
     * 必须去注释：本文件里就有一大段解释「错误顺序 PullToRefresh(外) → bounceOverscroll(中)」
     * 的注释，直接 `indexOf` 会命中注释里的字样，断言就失去意义了。
     */
    private val code: String by lazy {
        source.lines()
            .filterNot { line ->
                val t = line.trimStart()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
            }
            .joinToString("\n")
    }

    @Test
    fun `回弹层必须挂在 PullToRefresh 外面`() {
        val bounceIdx = code.indexOf(".bounceOverscroll()")
        val pullIdx = code.indexOf("PullToRefresh(")

        assertTrue("源码里找不到 bounceOverscroll 调用", bounceIdx >= 0)
        assertTrue("源码里找不到 PullToRefresh 调用", pullIdx >= 0)
        assertTrue(
            "bounceOverscroll 必须出现在 PullToRefresh 之前（= 挂在它外层），" +
                "否则它的 return available 会吃掉下拉位移，刷新头永远不出现",
            bounceIdx < pullIdx,
        )
    }

    @Test
    fun `回弹层不能和滚动容器挂在同一条修饰符链上`() {
        // 找到滚动容器那一行，往上回溯同一条 modifier 链（连续的 .xxx() 行），
        // 链上不许出现 bounceOverscroll。
        val lines = code.lines()
        val vsIdx = lines.indexOfFirst { it.contains("LazyVerticalStaggeredGrid(") }
        assertTrue("源码里找不到 LazyVerticalStaggeredGrid(", vsIdx >= 0)

        val chain = mutableListOf<String>()
        var i = vsIdx
        while (i >= 0) {
            val line = lines[i].trim()
            // 只在连续的修饰符行里回溯：以 . 开头、或以 Modifier 开头
            val isModifierLine = line.startsWith(".") || line.startsWith("modifier = Modifier")
            if (!isModifierLine && i != vsIdx) break
            chain += line
            if (line.startsWith("modifier = Modifier")) break
            i--
        }

        assertTrue(
            "bounceOverscroll 不能出现在滚动容器的修饰符链上（实际链：$chain）——" +
                "它会先吃掉位移，PullToRefresh 收不到",
            chain.none { it.contains("bounceOverscroll") },
        )
    }
}
