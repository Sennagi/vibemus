package com.sennagiapp.mgaide.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 横屏底栏护栏。
 *
 * 两轮用户口径叠加：
 *  ① 2026-12-10 第一轮「其实横屏时是左图标右名称的，不是直接延续竖屏的」（附小米相册横屏截图）
 *     —— 形态必须横排、宽度跟随文案。
 *  ② 2026-12-10 第二轮「你这是自己自绘的底栏。你要拿原本左下角那个 miuix 的底栏出来改造一下
 *     位置就行了，你自绘没动画根本不对」
 *     —— **不许丢掉 miuix 底栏的动画**。我上一版只用一个 Animatable 推 left+width，
 *     把双 edge 拉伸、按下预览、拖动跟随、填色淡入、按压缩放全丢了，手感完全不同。
 *
 * 所以这组护栏同时钉两件事：形态（横排 + 跟随文案）与动画（必须复用 miuix 的规格）。
 * 这两个都已经各错过一次，注释挡不住，只能上断言。
 */
class LandscapeBottomBarFormTest {

    private val source: String by lazy {
        File("src/main/java/com/sennagiapp/mgaide/ui/components/MgLandscapeBottomBar.kt").readText()
    }

    /** 去注释后的源码：注释里会引用被否掉的写法，直接搜会误命中。 */
    private val code: String by lazy {
        source.lines()
            .filterNot { line ->
                val t = line.trimStart()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
            }
            .joinToString("\n")
    }

    private fun barBody(): String {
        val start = code.indexOf("private fun LandscapeGlassBar(")
        assertTrue("找不到 LandscapeGlassBar", start >= 0)
        return code.substring(start, code.indexOf("\n}\n", start))
    }

    private fun itemBody(): String {
        val start = code.indexOf("private fun LandscapeBarItem(")
        assertTrue("找不到 LandscapeBarItem", start >= 0)
        return code.substring(start, code.indexOf("\n}\n", start))
    }

    // ────────────────────────── 形态 ──────────────────────────

    @Test
    fun `横屏胶囊不许直接复用竖屏的 GlassNavigationBar`() {
        assertFalse(
            "复用 GlassNavigationBar 只会得到竖排四格均分 —— 那是竖屏形态。" +
                "要的是「拿它改造」（对齐它的动画，只换排列方向与宽度策略）",
            code.contains("GlassNavigationBar("),
        )
    }

    @Test
    fun `tab 内部必须是 Row 且图标在文字之前`() {
        val body = itemBody()
        assertTrue("tab 必须是横排（Row）", body.contains("Row("))
        val iconAt = body.indexOf("imageVector = item.icon")
        val labelAt = body.indexOf("text = item.label")
        assertTrue("图标与文字都必须出现", iconAt >= 0 && labelAt >= 0)
        assertTrue("图标必须在文字之前（左图标右名称）", iconAt < labelAt)
    }

    @Test
    fun `胶囊宽度跟随内容而不是固定均分`() {
        val body = barBody()
        assertTrue(
            "胶囊必须 wrapContentWidth（宽度由文案撑开），不能 fillMaxWidth",
            body.contains("wrapContentWidth()"),
        )
        assertTrue(
            "宽度上限必须存在（四语文案最长时不能顶到屏幕中间）",
            body.contains("widthIn(max = maxWidth)"),
        )
    }

    // ────────────────────────── 动画（第二轮批评的核心） ──────────────────────────

    @Test
    fun `指示块必须是双 edge 两条 Animatable 而不是 left 加 width`() {
        val body = barBody()
        assertTrue(
            "必须有 left / right 两条边各一个 Animatable —— " +
                "两条边用不同刚度的弹簧，移动时胶囊会被拉长再回缩，这是 miuix 底栏最显眼的手感。" +
                "只推 left+width 是整块平移，手感完全不同（2026-12-10 用户「没动画根本不对」）",
            body.contains("val left = remember { Animatable(0f) }") &&
                body.contains("val right = remember { Animatable(0f) }"),
        )
        assertTrue(
            "两条边必须用 miuix 的 edgeSpring（leading/trailing 刚度不同）",
            body.contains("GlassMotion.edgeSpring("),
        )
        assertTrue(
            "必须分别 launch 两条边的 animateTo（共用 Animatable 保留速度，连点不顿）",
            body.contains("scope.launch { left.animateTo(") &&
                body.contains("scope.launch { right.animateTo("),
        )
    }

    @Test
    fun `按下必须预览且松手才提交`() {
        val body = barBody()
        assertTrue(
            "必须有按住状态（pressedIndexState）—— 按下把指示块移到该格做预览",
            body.contains("pressedIndexState"),
        )
        assertTrue(
            "必须有拖动状态，拖动期间不许被归位 effect 抢走",
            body.contains("dragging") && body.contains("if (dragging.value) return"),
        )
        assertTrue(
            "松手（changedToUp）才调 onItemClick 提交 —— 取消手势不触发回调（原生行为）",
            body.contains("changedToUp()") && body.contains("onItemClick(items[current].id)"),
        )
        assertTrue(
            "拖动必须用 touchSlop 判据，不能一按下就当拖动",
            body.contains("touchSlop"),
        )
        assertTrue(
            "松手后必须 bump settleGeneration 触发归位",
            body.contains("settleGeneration++"),
        )
    }

    @Test
    fun `按压缩放与填色淡入必须取自 miuix`() {
        val body = barBody()
        assertTrue(
            "按压缩放必须用 miuix 的 glassPressScale（按短边算的固定像素内缩，小面缩放更多）",
            body.contains("glassPressScale("),
        )
        assertTrue(
            "缩放弹簧必须用 GlassMotion.pressDown / pressUp",
            body.contains("GlassMotion.pressDown()") && body.contains("GlassMotion.pressUp()"),
        )
        assertTrue(
            "指示块填色淡入必须用 GlassMotion.navPressEnter / navPressExit",
            body.contains("GlassMotion.navPressEnter()") && body.contains("GlassMotion.navPressExit()"),
        )
        assertTrue(
            "按下态填色必须用 GlassNavigationBarDefaults.indicatorPressedColor()",
            body.contains("GlassNavigationBarDefaults.indicatorPressedColor()"),
        )
    }

    @Test
    fun `文字颜色与按压缩放必须走 miuix 曲线`() {
        val body = itemBody()
        assertTrue(
            "图标/文字颜色必须用 GlassMotion.navContent() 淡变（150ms 贝塞尔），不能硬切",
            body.contains("GlassMotion.navContent()"),
        )
        assertTrue(
            "按下整格 alpha 必须降到 GlassNavigationBarDefaults.PressedAlpha",
            body.contains("GlassNavigationBarDefaults.PressedAlpha"),
        )
        assertTrue(
            "alpha 动画必须用 navContentFloat()",
            body.contains("GlassMotion.navContentFloat()"),
        )
    }

    // ────────────────────────── 位置 ──────────────────────────

    @Test
    fun `指示块位置必须由实测 bounds 决定而不是等宽推算`() {
        val body = barBody()
        assertTrue(
            "各格不等宽（宽度跟随文案），指示块目标必须取实测 bounds，" +
                "不能像原生那样用 index * slotWidth 推算",
            body.contains("itemBounds[selectedIndex]"),
        )
        assertTrue(
            "bounds 由每格 onGloballyPositioned 上报",
            code.contains("onGloballyPositioned"),
        )
    }

    /**
     * 指示块**必须**外扩 `IndicatorOverhang`（5dp），且**只**外扩在指示块这一侧。
     *
     * ## 这条断言在 2026-12-10 被反转过一次，两次都错过
     *
     * 8.6.710 的写法是「格子 padding 叠 overhang（17+5=22dp）＋ 指示块再外扩 overhang」，
     * 双重计算 → 指示块宽 119dp（理论 108dp），用户「滑块的边距 4 个都好像对不准」。
     *
     * 8.6.711 我把它整个删了，指示块正好盖住格子边界。结果左右留
     * `ContentPaddingHorizontal` = 8dp、上下留 `IndicatorPaddingVertical` = 3dp ——
     * **四个方向不等距**。用户「是不是因为太宽了，左右边距在第一个和最后一个项目
     * 来看还是有问题」（附 1600×2133 截图）。
     *
     * 实测证实（胶囊高 462px，1dp 视觉 = 10.97px）：
     *  · 首项指示块左缘 → 胶囊左缘 = 64px = 5.8dp 视觉
     *  · 末项指示块右缘 → 胶囊右缘 = 73px = 6.7dp 视觉
     *  · 指示块上/下留白 = 20px = 1.8dp 视觉
     * 左右 6dp、上下 2dp —— 在胶囊圆端处最刺眼。**根因不是胶囊太宽。**
     *
     * 原生公式（miuix 0.9.5-beta03 `GlassNavigationBar.kt:313`）：
     * ```
     * targetLeft  = contentStart - overhang + index * slotWidth
     * targetRight = contentStart + overhang + (index + 1) * slotWidth
     * ```
     * 首格左缘 = 8 − 5 = 3dp，与上下 3dp 一致。**四向等距才是 miuix 的本意。**
     *
     * 几何佐证：胶囊圆角半径 27dp、指示块半高 24dp，左缘取 3dp 时指示块的
     * 圆角圆心正好落在胶囊圆角圆心上 —— 两段圆弧同心。删掉 overhang 就破坏了这个关系。
     *
     * ## 结论：overhang 只能有一份，且只作用在指示块上
     *
     *  · 格子 padding 用 `LandscapeBarItemHorizontalPadding`（17dp），**不叠** overhang；
     *  · 指示块 `targetLeft = rect.left - overhang` / `targetRight = rect.right + overhang`。
     */
    @Test
    fun `指示块必须外扩 overhang 但格子 padding 不许叠`() {
        assertTrue(
            "指示块必须比格子两侧各外扩 IndicatorOverhang —— 原生公式是 " +
                "contentStart - overhang，首格左缘 = 8 - 5 = 3dp，与上下 IndicatorPaddingVertical " +
                "3dp 等距。不外扩就变成左右 8dp / 上下 3dp，首尾项在胶囊圆端处留白明显偏大",
            code.contains("val targetLeft = rect.left - overhang") &&
                code.contains("val targetRight = rect.right + overhang"),
        )
        assertTrue(
            "overhang 必须取自 miuix 的 IndicatorOverhang，不许写死",
            code.contains("GlassNavigationBarDefaults.IndicatorOverhang.toPx()"),
        )
        assertTrue(
            "按下预览与拖动跟随也必须用同一个外扩量 —— 否则按下瞬间指示块会缩一下",
            code.contains("bounds[current].left - overhang") &&
                code.contains("bounds[current].right + overhang"),
        )
        assertFalse(
            "格子 padding 不许叠 overhang —— 那是 8.6.710 的双重计算（每侧 22dp + 指示块再外扩 5dp，" +
                "实测宽 119dp vs 理论 108dp）",
            code.contains("LandscapeBarItemHorizontalPadding + overhang") ||
                code.contains("IndicatorOverhang + LandscapeBarItemHorizontalPadding"),
        )
    }

    /**
     * 2026-12-10 用户「滑块的边距 4 个都好像对不准」。
     *
     * 根因：指示块画在胶囊 Box 里，而每格外面套着 `Row.padding(horizontal = 8dp)`。
     * `Modifier.padding` 会插入布局节点，`boundsInParent()` 报的是「相对那个 padding
     * 节点」的坐标 —— 比 Box 坐标系少掉 8dp。实测指示块中心比内容中心偏左 8.2dp，
     * 与 ContentPaddingHorizontal 的值完全吻合。
     *
     * 正解：用胶囊自己的 LayoutCoordinates 调 `localBoundingBoxOf` 换算，
     * 中间隔几层 padding 都不受影响。
     */
    @Test
    fun `每格边界必须换算到胶囊坐标系而不是 boundsInParent`() {
        assertFalse(
            "不许再用 boundsInParent() —— 它相对的是最近的 padding 节点，不是胶囊 Box。" +
                "Row.padding(8dp) 会让指示块整体偏左 8dp（实测 8.2dp）",
            code.contains("boundsInParent()"),
        )
        assertTrue(
            "必须用 localBoundingBoxOf 把每格换算到胶囊坐标系",
            code.contains("localBoundingBoxOf("),
        )
        assertTrue(
            "必须采集胶囊自身的 LayoutCoordinates",
            code.contains("onGloballyPositioned { barCoords = it }"),
        )
    }

    @Test
    fun `首帧直接就位不许从 0 滑过来`() {
        val body = barBody()
        assertTrue(
            "首帧必须 snapTo 就位 —— 否则冷启动会看到一次从屏幕左边滑过来的横滑",
            body.contains("left.snapTo(targetLeft)") && body.contains("right.snapTo(targetRight)"),
        )
    }

    // ────────────────────────── 材质与交互口径 ──────────────────────────

    @Test
    fun `材质取色必须与竖屏底栏同源`() {
        val body = barBody()
        assertTrue(
            "玻璃材质必须取 GlassNavigationBarDefaults.material()（与竖屏底栏同一套）",
            body.contains("GlassNavigationBarDefaults.material()"),
        )
        assertTrue(
            "描边必须取 GlassNavigationBarDefaults.stroke()",
            body.contains("GlassNavigationBarDefaults.stroke()"),
        )
        assertTrue(
            "指示块底色必须取 GlassNavigationBarDefaults.indicatorColor()",
            body.contains("GlassNavigationBarDefaults.indicatorColor()"),
        )
    }

    @Test
    fun `tab 不许挂 clickable 抢外层手势`() {
        val body = itemBody()
        assertFalse(
            "每格不许挂 clickable —— 它会抢先消费 up 事件，外层 pointerInput 的 " +
                "`change.isConsumed` 一断，按下预览和拖动就全失效。" +
                "原生 GlassNavigationBarItemContent 也是只给 semantics + focusable",
            body.contains(".clickable("),
        )
        assertTrue(
            "点击语义走 semantics 的 onClick（无障碍/键盘仍可用）",
            body.contains("onClick {"),
        )
        assertTrue("必须 focusable（键盘可达）", body.contains("focusable()"))
    }

    // ────────────────────────── 尺寸（2026-12-10 像素级对比） ──────────────────────────

    /**
     * 像素实测结论（两张截图同宽 2436，且两边胶囊高度几乎相同 —— 我们 124px、
     * 小米 122px，所以 px 可直接比）：
     *  · 图标：我们 39px（占胶囊 31%）vs 小米 60px（占 49%）—— 我们小了 35%
     *  · 文字：我们 31px（25%）vs 小米 27px（22%）—— 我们大了 15%
     *  · 图标/文字比：我们 1.26 vs 小米 2.22 —— 横排时图标必须占主导
     *
     * 小米的 60/122 = 49% 正好等于 miuix 原生 `IconSize 25dp / Height 54dp`（46%），
     * 说明小米用的就是标准 25dp 图标；而我们的 22dp 还被 contentScale(0.78) 缩到 17.2dp。
     * 所以图标设计值取 `25 / 0.78 ≈ 32dp`。
     */
    @Test
    fun `图标尺寸必须还原到 miuix 标准 25dp 的视觉大小`() {
        // 常量定义在文件尾部、函数体之外，所以用整份 code 而不是 barBody()
        val body = code
        assertTrue(
            "图标设计值必须是 32.dp —— 它乘 contentScale(0.78) 后视觉正好 25dp，" +
                "与 miuix 原生 IconSize 一致。22dp 会被缩成 17.2dp，横排时图标明显偏小" +
                "（像素实测只有小米的 65%）",
            body.contains("private val LandscapeBarIconSize = 32.dp"),
        )
        assertTrue(
            "图标/文字比必须接近小米的 2.22，不能停在 1.26（图标不占主导）",
            body.contains("private val LandscapeBarLabelSize = 13.sp"),
        )
    }

    @Test
    fun `宽度上限必须容得下四语最长文案`() {
        val body = code
        assertTrue(
            "上限必须是 500.dp：图标加大 + 内边距加宽后，日文四格约 564dp，" +
                "500dp 视觉 390dp 加右下角 364dp 共 754dp，仍在 776dp 可用宽内；" +
                "原来 380dp 连中文都只剩 4dp 余量",
            body.contains("private val LandscapeBarMaxWidth = 500.dp"),
        )
    }

    @Test
    fun `tab 左右内边距必须对齐小米`() {
        val body = code
        assertTrue(
            "内边距必须是 17.dp：外层 18 + 内容 8 + 17 = 43dp 设计，" +
                "对齐小米实测的 33.7dp 视觉；原 13dp 只有 30.4dp 视觉，图标贴边太近",
            body.contains("private val LandscapeBarItemHorizontalPadding = 17.dp"),
        )
    }
}
