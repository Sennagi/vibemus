package com.sennagiapp.mgaide.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 评论发布目标平台的判定（2026-12-08）。
 *
 * 起因：用户反馈「回复哔哩哔哩的评论，但是我只登录了哔哩哔哩，没登录网易云时会让我
 * 登录网易云，没法直接回复」。
 *
 * 根因是**登录门与提交逻辑各算了一遍目标平台**，而登录门那份漏了回复模式：
 * 它只看两个开关（默认都开），于是没登录的网易云也被算作"待登录平台"，
 * 整个输入框被顶掉换成「登录网易云音乐」按钮。
 *
 * 这组测试锁死"回复模式只发一个平台"这条约定 —— 它是修复的关键，
 * 一旦有人再把开关混进来，下面第 1、2 条会立刻失败。
 */
class CommentTargetsTest {

    @Test
    fun `回复模式下只发被回复评论所在平台`() {
        // 回复 B 站评论：哪怕网易云开关也开着、哪怕没登录，目标列表里只有 B 站
        assertEquals(listOf(0), commentTargets(replyPlatform = 0, biliEnabled = true, neteaseEnabled = true))
        assertEquals(listOf(1), commentTargets(replyPlatform = 1, biliEnabled = true, neteaseEnabled = true))
    }

    @Test
    fun `回复模式不受两个平台开关影响`() {
        // 回复 B 站评论时把两个开关都关掉，目标仍是 B 站 ——
        // 回复模式整组开关在 UI 上是隐藏的，它们的值不该参与判定
        assertEquals(listOf(0), commentTargets(replyPlatform = 0, biliEnabled = false, neteaseEnabled = false))
        assertEquals(listOf(1), commentTargets(replyPlatform = 1, biliEnabled = false, neteaseEnabled = false))
    }

    @Test
    fun `普通模式下按两个开关取交集`() {
        assertEquals(listOf(0, 1), commentTargets(replyPlatform = null, biliEnabled = true, neteaseEnabled = true))
        assertEquals(listOf(0), commentTargets(replyPlatform = null, biliEnabled = true, neteaseEnabled = false))
        assertEquals(listOf(1), commentTargets(replyPlatform = null, biliEnabled = false, neteaseEnabled = true))
    }

    @Test
    fun `普通模式两个开关都关时为空`() {
        // 空列表由调用方提示"先点亮至少一个平台"，这里只保证判定不返回脏值
        val targets = commentTargets(replyPlatform = null, biliEnabled = false, neteaseEnabled = false)
        assertTrue(targets.isEmpty())
    }

    @Test
    fun `回复模式的平台永远只有一个`() {
        // 回归防线：任何回复都只该产生一个目标平台。
        // 若将来有人新增平台（例如第三个社区），这条会强制他先想清楚"回复要不要跨平台"。
        for (platform in listOf(0, 1)) {
            assertEquals(1, commentTargets(replyPlatform = platform, biliEnabled = true, neteaseEnabled = true).size)
        }
    }
}
