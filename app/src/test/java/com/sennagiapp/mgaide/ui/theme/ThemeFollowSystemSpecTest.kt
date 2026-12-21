package com.sennagiapp.mgaide.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 「夜间模式必须实时跟随系统」的护栏（2026-12-09 用户「系统切换到夜间模式时，
 * 应用没法跟随立刻切换了，需要重启才更替」）。
 *
 * ## 为什么会有这个问题
 *
 * `MainActivity` 声明了 `configChanges="…|uiMode"`（为了自己处理旋转与深色，不重建）。
 * 自己接管 `uiMode` 之后，**Compose 的 `isSystemInDarkTheme()` 不再刷新** ——
 * 它读的是组合期的 `LocalConfiguration`，而系统不再向 Compose 重发这份快照。
 * 旋转有 `containerSize` 翻转当几何信号兜底，深色没有这样的信号，于是永远停在
 * 启动那一刻的值，只能重启。
 *
 * 解法：[rememberSystemDarkTheme] 绕开 Compose 快照、直接读 `Resources` 的 uiMode，
 * 再由 `MainActivity.onConfigurationChanged` bump 的 [LocalSystemUiModeTick] 当失效信号。
 *
 * ⚠️ 这条测试断言的是**源码文本**：单测是纯 JVM，没有真实的配置变化可模拟。
 * 文本护栏足够拦住「谁又把它改回 isSystemInDarkTheme」这一类静默退化 ——
 * 这类 bug 编译照样过、跑起来也没报错，只有用户切夜间模式时才暴露。
 */
class ThemeFollowSystemSpecTest {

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
    fun `主题默认深浅必须走实时版而不是 Compose 快照`() {
        val src = assertSource("src/main/java/com/sennagiapp/mgaide/ui/theme/Theme.kt")
        // MGAideTheme 的 darkTheme 默认值
        val fn = src.substringAfter("fun MGAideTheme(").substringBefore(") {")
        assertTrue(
            "MGAideTheme 的 darkTheme 默认值必须是 rememberSystemDarkTheme() —— " +
                "isSystemInDarkTheme() 在自理 uiMode 的 Activity 上不刷新，夜间模式要重启才生效",
            fn.contains("rememberSystemDarkTheme()"),
        )
        assertFalse(
            "MGAideTheme 的 darkTheme 默认值不许再用 isSystemInDarkTheme()",
            fn.contains("darkTheme: Boolean = isSystemInDarkTheme()"),
        )
        // rememberEffectiveDarkTheme 的 FollowSystem 分支同理
        val effective = src.substringAfter("fun rememberEffectiveDarkTheme()").substringBefore("/**")
        assertTrue(
            "rememberEffectiveDarkTheme 的 FollowSystem 分支必须读 rememberSystemDarkTheme()",
            effective.contains("rememberSystemDarkTheme()"),
        )
    }

    @Test
    fun `失效信号必须由 onConfigurationChanged 主动触发`() {
        val src = assertSource("src/main/java/com/sennagiapp/mgaide/MainActivity.kt")
        val onConfig = src.substringAfter("override fun onConfigurationChanged").substringBefore("fun ")
        assertTrue(
            "onConfigurationChanged 必须 bump systemUiModeTick —— 系统切夜间模式时" +
                "Compose 收不到新配置，只能靠这个信号让 rememberSystemDarkTheme 重算",
            onConfig.contains("systemUiModeTick.intValue++"),
        )
        assertTrue(
            "onConfigurationChanged 里必须重刷系统栏图标（applyThemeAwareSystemBars 直接读 Resources）",
            onConfig.contains("applyThemeAwareSystemBars()"),
        )
        assertTrue(
            "tick 必须经 LocalSystemUiModeTick 下发，否则没人读得到",
            src.contains("LocalSystemUiModeTick provides systemUiModeTick.intValue"),
        )
    }

    @Test
    fun `实时版必须真的读 Resources 而不是复用 Compose 快照`() {
        val src = assertSource("src/main/java/com/sennagiapp/mgaide/ui/theme/Theme.kt")
        val fn = src.substringAfter("fun rememberSystemDarkTheme()").substringBefore("fun rememberEffectiveDarkTheme")
        assertTrue(
            "rememberSystemDarkTheme 必须读 resources.configuration.uiMode —— " +
                "这正是它绕开 Compose 快照、能实时刷新的原因",
            fn.contains("resources.configuration.uiMode"),
        )
        assertTrue(
            "必须读 LocalSystemUiModeTick 作为失效信号，否则 uiMode 变了本组合不会重算",
            fn.contains("LocalSystemUiModeTick.current"),
        )
    }

    @Test
    fun `播放界面接管系统栏期间其它页面必须让位`() {
        // 2026-12-09 用户「系统浅色 + 播放界面局部深色，展开后正常，切换下一首又变回
        // 深色模式状态栏」：根因是 HomeScreen / 子页按**全局**深浅写状态栏图标，
        // 播放页按**局部**深浅写，两者不存在共同值 —— 切歌让 HomeScreen 重组就抢回去。
        //
        // 2026-12-12 用户「播放界面单独切换成深色模式时，还是会有切换到下一首歌后，
        // 系统状态栏又变回浅色模式」：上面那版门**从未生效** —— 原来靠
        // `CompositionLocalProvider(LocalPlayerOwnsSystemBars provides true)`，
        // 但 FullScreenPlayerOverlay 与 NavDisplay（HomeScreen 在其中）是兄弟节点，
        // CompositionLocal 只向下传，HomeScreen 恒读到默认 false。
        // 改成顶层单例 PlayerSystemBars.owns 后，谁都能读到同一个值。
        val theme = assertSource("src/main/java/com/sennagiapp/mgaide/ui/theme/Theme.kt")
        assertTrue(
            "必须有顶层单例 PlayerSystemBars —— CompositionLocal 传不过兄弟节点，" +
                "而 applyThemeAwareSystemBars 又不在组合作用域，只有单例两边都够得着",
            theme.contains("object PlayerSystemBars"),
        )
        assertTrue(
            "PlayerSystemBars.owns 必须是 mutableStateOf，页面读它才能跟着重组",
            theme.contains("val owns = androidx.compose.runtime.mutableStateOf(false)"),
        )
        val player = assertSource("src/main/java/com/sennagiapp/mgaide/ui/home/PlayerOverlayScreen.kt")
        assertTrue(
            "播放界面必须在进入时把 PlayerSystemBars.owns 置 true（DisposableEffect 里写 .value = true）",
            player.contains("playerOwnsBars.value = true"),
        )
        assertTrue(
            "播放界面退出时必须把 PlayerSystemBars.owns 复位成 false",
            player.contains("playerOwnsBars.value = false"),
        )
        assertFalse(
            "不许再用 CompositionLocalProvider provides true 这种跨兄弟节点无效的写法",
            player.contains("LocalPlayerOwnsSystemBars provides true"),
        )
        // Activity 层的 applyThemeAwareSystemBars 拿不到 CompositionLocal，必须读单例
        val style = assertSource("src/main/java/com/sennagiapp/mgaide/ui/theme/AppStyleUtils.kt")
        assertTrue(
            "applyThemeAwareSystemBars 必须读 PlayerSystemBars.owns.value 提前让位 —— " +
                "它在 Activity 层调用，不在任何组合作用域里，读不到 CompositionLocal",
            style.contains("PlayerSystemBars.owns.value"),
        )
        // 会写状态栏的页面级节点，都必须先读门
        val writers = listOf(
            "src/main/java/com/sennagiapp/mgaide/ui/home/HomeScreen.kt",
            "src/main/java/com/sennagiapp/mgaide/ui/home/AlbumDetailScreen.kt",
            "src/main/java/com/sennagiapp/mgaide/ui/home/FavoritesDetailScreen.kt",
        )
        for (path in writers) {
            val src = assertSource(path)
            assertTrue(
                "$path 写状态栏前必须读 LocalPlayerOwnsSystemBars —— 否则会跟播放页抢着写，" +
                    "用户在播放界面里看到的图标颜色会随切歌乱跳",
                src.contains("LocalPlayerOwnsSystemBars.current"),
            )
        }
    }
}
