package com.sennagiapp.mgaide.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「写只写自己，读要读所有」（2026-12-06 用户规则）的归属判据单测。
 *
 * 这条规则的价值在于：读侧合并全设备数据后，上传侧不能把别人的历史再转手写一遍，
 * 否则每台新设备同步一次云端就多一份几乎相同的整包。
 */
class DeviceOwnershipTest {

    private val local = "dev-phone-001"

    @Test
    fun `本机采集的事件算自己`() {
        assertTrue(DeviceOwnership.isOwn("dev-phone-001", local))
    }

    @Test
    fun `他机采集的事件不算自己`() {
        assertFalse(DeviceOwnership.isOwn("dev-tablet-999", local))
    }

    @Test
    fun `空来源算本机`() {
        // 老版本/老数据没带来源。来源在导入时「只补空不覆盖」，只有本机采集才可能留空，
        // 所以空来源一定产生在本机 —— 排除掉会让老用户的历史从云端消失。
        assertTrue(DeviceOwnership.isOwn(null, local))
        assertTrue(DeviceOwnership.isOwn("", local))
        assertTrue(DeviceOwnership.isOwn("   ", local))
    }

    @Test
    fun `本机 id 缺失时全放行`() {
        // 拿不到本机 id 就一律判「他机」会把本机历史整批丢掉 —— 宁可变回旧行为
        assertTrue(DeviceOwnership.isOwn("dev-tablet-999", null))
        assertTrue(DeviceOwnership.isOwn("dev-tablet-999", ""))
    }

    @Test
    fun `设备 id 比较忽略大小写与首尾空白`() {
        assertTrue(DeviceOwnership.isOwn("  DEV-Phone-001  ", local))
    }

    @Test
    fun `ownOnly 只留本机条目并保持原顺序`() {
        val items = listOf(
            "a" to "dev-phone-001",
            "b" to "dev-tablet-999",
            "c" to "",
            "d" to "dev-watch-777",
            "e" to "dev-phone-001",
        )
        val kept = DeviceOwnership.ownOnly(items, local) { it.second }
        assertEquals(listOf("a", "c", "e"), kept.map { it.first })
    }

    @Test
    fun `ownOnly 对空列表安全`() {
        assertEquals(emptyList<String>(), DeviceOwnership.ownOnly(emptyList<String>(), local) { null })
    }
}
