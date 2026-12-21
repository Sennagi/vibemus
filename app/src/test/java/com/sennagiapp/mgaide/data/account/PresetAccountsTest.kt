package com.sennagiapp.mgaide.data.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 预置账号外置（2026-12-16）：远端 DevU.json 解析与登录匹配。
 *
 * 账号列表与密码都在网盘配置里，代码里不允许再有内置预置账号。
 * 2026-12-18 用户更新了远端字段：`UID` / `pfp`（头像）/ `title` / `psw`（密码）。
 */
class PresetAccountsTest {

    /** 2026-12-18 远端实际结构（头像 URL 截短，仅保留主机与路径特征）。 */
    private val realJson = """
        [
            { "UID": "Dev000", "pfp": "https://cdn.lightxi.com/orange.png", "title": "管理员", "psw": "Senfox255@" },
            { "UID": "Dev001", "pfp": "https://q1.qlogo.cn/g?b=qq&nk=1&s=640", "title": "LiHuuu", "psw": "SenDev007" }
        ]
    """.trimIndent()

    @Test
    fun `parse real json yields both accounts with remote avatars`() {
        val list = PresetAccounts.parse(realJson)
        assertEquals(2, list.size)
        assertEquals("Dev000", list[0].uid)
        assertEquals("管理员", list[0].title)
        assertEquals("Senfox255@", list[0].password)
        // 头像以远端 pfp 为准，不再退回内置默认图
        assertEquals("https://cdn.lightxi.com/orange.png", list[0].avatarUrl)
        assertEquals("Dev001", list[1].uid)
        assertEquals("LiHuuu", list[1].title)
        assertEquals("SenDev007", list[1].password)
        assertEquals("https://q1.qlogo.cn/g?b=qq&nk=1&s=640", list[1].avatarUrl)
    }

    @Test
    fun `parse keeps legacy artist and avatar keys working`() {
        val legacy = """
            [
                { "UID": "Dev000", "title": "管理员", "artist": "Senfox255@", "avatarUrl": "https://x/legacy.png" },
                { "UID": "Dev001", "title": "LiHuuu", "artist": "SenDev007" }
            ]
        """.trimIndent()
        val list = PresetAccounts.parse(legacy)
        assertEquals(2, list.size)
        assertEquals("Senfox255@", list[0].password)
        assertEquals("https://x/legacy.png", list[0].avatarUrl)
        // 旧版无头像字段：仍按用户名兜底默认头像
        assertEquals("SenDev007", list[1].password)
        assertTrue(list[1].avatarUrl.orEmpty().contains("qlogo"))
    }

    @Test
    fun `psw wins over artist when both present`() {
        val raw = """[{ "UID": "Dev000", "title": "管理员", "psw": "new", "artist": "old" }]"""
        assertEquals("new", PresetAccounts.parse(raw).single().password)
    }

    @Test
    fun `parse tolerates bom, bad entries and unknown avatar fields`() {
        val raw = "\uFEFF" + """[
            { "UID": "A1", "title": "甲", "psw": "pw", "pfp": "https://x/a.png" },
            { "UID": "", "title": "缺uid", "psw": "pw" },
            { "UID": "B2", "title": "缺密码" },
            "not-an-object"
        ]"""
        val list = PresetAccounts.parse(raw)
        assertEquals(1, list.size)
        assertEquals("A1", list[0].uid)
        assertEquals("https://x/a.png", list[0].avatarUrl)
        assertTrue(PresetAccounts.parse("").isEmpty())
        assertTrue(PresetAccounts.parse("{}").isEmpty())
        assertTrue(PresetAccounts.parse("not json").isEmpty())
        assertTrue(PresetAccounts.parse(null).isEmpty())
    }

    @Test
    fun `match by uid or title ignoring case`() {
        val list = PresetAccounts.parse(realJson)
        assertEquals("Dev001", PresetAccounts.match(list, "Dev001", "SenDev007")?.uid)
        assertEquals("Dev001", PresetAccounts.match(list, "lihuuu", "SenDev007")?.uid)
        assertEquals("Dev001", PresetAccounts.match(list, " LIHUUU ", "SenDev007")?.uid)
        assertEquals("Dev000", PresetAccounts.match(list, "管理员", "Senfox255@")?.uid)
        // 密码必须完全一致
        assertNull(PresetAccounts.match(list, "管理员", "wrong"))
        assertNull(PresetAccounts.match(list, "", "Senfox255@"))
        assertNull(PresetAccounts.match(list, "管理员", ""))
        assertNull(PresetAccounts.match(list, "不存在", "Senfox255@"))
    }

    @Test
    fun `preset uid check distinguishes real maoba accounts`() {
        assertTrue(PresetAccounts.isPresetUid("Dev000"))
        assertTrue(PresetAccounts.isPresetUid(" dev007 "))
        assertTrue(PresetAccounts.isPresetUid("Dev001"))
        assertFalse(PresetAccounts.isPresetUid("2587196291"))
        assertFalse(PresetAccounts.isPresetUid(""))
        assertFalse(PresetAccounts.isPresetUid(null))
    }

    @Test
    fun `legacy Dev007 resolves to LiHuuu preset`() {
        val list = PresetAccounts.parse(realJson)
        assertEquals("LiHuuu", list.firstOrNull { it.title.equals("Lihuuu", ignoreCase = true) }?.title)
    }
}
