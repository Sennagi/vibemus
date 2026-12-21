package com.sennagiapp.mgaide.ui.dynamic

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 近期页单图布局护栏（2026-12-09 用户「控件之间冲突覆盖了，只有哔哩哔哩的视频封面会这样」）。
 *
 * 症状：图片画出自己的布局边界，压住上方作者名、又被下方操作行压住。
 * 根因：`fillMaxWidth()` → `heightIn(max)` → `aspectRatio(ratio)` 这条链里，
 * `fillMaxWidth` 把 `minWidth` 钉成整宽后，`aspectRatio` 按高度上限反推的宽度小于
 * `minWidth`，协商失败 → fallback 成 `maxWidth × maxHeight`，**高度上限失效**。
 * 竖图（ratio < 1）必踩；憨社多图走九宫格所以没暴露。
 *
 * 正确做法：父级量宽 → 自己算出确定高度 → 上限用 `coerceAtMost` 压死。
 * 这个 bug 已经因为「回滚整文件」复发过一次，所以用源码断言钉住写法。
 */
class DynamicScreenSingleImageTest {

    private val source: String by lazy {
        File("src/main/java/com/sennagiapp/mgaide/ui/dynamic/DynamicScreen.kt").readText()
    }

    /** 去注释后的源码：注释里会引用错误写法，直接搜会误命中。 */
    private val code: String by lazy {
        source.lines()
            .filterNot { line ->
                val t = line.trimStart()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
            }
            .joinToString("\n")
    }

    /** SingleImage 函数体起点：可见性不限（2026-12-14 起为 internal，供帖子详情页复用），护栏只钉写法。 */
    private fun singleImageBody(): String {
        val start = code.indexOf("fun SingleImage(")
        assertTrue("找不到 SingleImage 函数", start >= 0)
        return code.substring(start, code.indexOf("\n}", start))
    }

    @Test
    fun `单图不许用 aspectRatio 做尺寸协商`() {
        val body = singleImageBody()

        assertTrue(
            "SingleImage 里不许出现 aspectRatio —— fillMaxWidth 会把 minWidth 钉死，" +
                "aspectRatio 协商失败后会 fallback 成 maxWidth×maxHeight，高度上限失效，" +
                "图片就会画到卡片外面压住相邻控件",
            !body.contains("aspectRatio("),
        )
    }

    @Test
    fun `单图高度必须显式算出并用 coerceAtMost 压上限`() {
        val body = singleImageBody()

        assertTrue(
            "SingleImage 必须用父级宽度自己算高度（boxWidth / ratio）",
            body.contains("boxWidth / ratio"),
        )
        assertTrue(
            "单图高度必须用 coerceAtMost(SingleImageMaxHeight) 压死上限，" +
                "否则竖长图会把卡片撑到两三屏高",
            body.contains("coerceAtMost(SingleImageMaxHeight)"),
        )
        assertTrue(
            "单图必须用固定高度的容器（Modifier.height(boxHeight)）承载，" +
                "图片自己 fillMaxSize + Fit 进去，不参与尺寸协商",
            body.contains("height(boxHeight)"),
        )
    }

    @Test
    fun `图片容器必须有确定高度`() {
        val body = singleImageBody()

        // 关键点：图片自身的 modifier 不能带 aspectRatio / heightIn 这类「协商型」修饰符
        assertTrue("图片应当 fillMaxSize 填进已定高的盒子", body.contains("Modifier.fillMaxSize()"))
        // fillMaxSize 之后的链上不该再出现尺寸协商
        val tail = body.substringAfter("Modifier.fillMaxSize()", "")
        assertTrue(
            "图片自己的修饰符链上不该再有尺寸协商（实际：${tail.take(80)}）",
            !tail.substringBefore("\n").contains("aspectRatio"),
        )
    }
}
