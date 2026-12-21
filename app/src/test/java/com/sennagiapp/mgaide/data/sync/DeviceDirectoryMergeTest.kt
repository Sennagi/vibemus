package com.sennagiapp.mgaide.data.sync

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 设备名册合并规则（2026-12-06 用户反馈：「手机这里我看到是 18Pro 了，但是平板那还是两个 15」）。
 *
 * 根因：设备改名后云端同时留着这台机器的**新旧两份文件**（同一 devId）。同步时逐份
 * 登记，原来谁后到谁覆盖 —— 目录顺序一变，榜上名字就在新旧之间翻转。
 * 改成按载荷写入时间比较，只认最新的那个名字。
 */
class DeviceDirectoryMergeTest {

    private val id = "446b1ce6-b94b-42f2-8a3e-6315f03e3443"
    private val old = 1_790_000_000_000L
    private val new = 1_800_000_000_000L
    private val now = 1_900_000_000_000L

    @Test
    fun `首次登记写入名字与来源时间`() {
        val e = DeviceDirectory.mergeEntry(null, id, "Xiaomi 15", "phone", old, now)
        assertEquals("Xiaomi 15", e.name)
        assertEquals("phone", e.kind)
        assertEquals(old, e.nameAt)
        assertEquals(now, e.seenAt)
    }

    @Test
    fun `新文件的名字能覆盖旧名字`() {
        val first = DeviceDirectory.mergeEntry(null, id, "Xiaomi 15", "phone", old, now)
        val after = DeviceDirectory.mergeEntry(first, id, "Xiaomi 18 Pro", "phone", new, now + 1)
        assertEquals("Xiaomi 18 Pro", after.name)
        assertEquals(new, after.nameAt)
    }

    @Test
    fun `旧文件后到不会把新名字改回去`() {
        // 关键场景：名册已是新名，同步时旧文件（lastModified 更早）后到达
        val current = DeviceDirectory.Entry(id, "Xiaomi 18 Pro", "phone", now, new)
        val after = DeviceDirectory.mergeEntry(current, id, "Xiaomi 15", "phone", old, now + 1)
        assertEquals("Xiaomi 18 Pro", after.name)
        assertEquals(new, after.nameAt)
        // 但设备还"在"，seenAt 要刷新
        assertEquals(now + 1, after.seenAt)
    }

    @Test
    fun `名字没变时不推进来源时间`() {
        val prev = DeviceDirectory.Entry(id, "Xiaomi 15", "phone", now, old)
        // 同一份文件（同时间）再来一次
        val same = DeviceDirectory.mergeEntry(prev, id, "Xiaomi 15", "phone", old, now + 5)
        assertEquals(old, same.nameAt)
        // 更晚写的文件，但名字仍是同一个 → 时间保持不动
        val later = DeviceDirectory.mergeEntry(prev, id, "Xiaomi 15", "phone", new, now + 6)
        assertEquals(old, later.nameAt)
    }

    @Test
    fun `来源时间未知时退化为按到达顺序覆盖`() {
        // sourceAt=0 = 老数据没有时间戳，只能沿用旧行为
        val prev = DeviceDirectory.Entry(id, "Xiaomi 18 Pro", "phone", now, new)
        val after = DeviceDirectory.mergeEntry(prev, id, "Xiaomi 15", "phone", 0L, now + 1)
        assertEquals("Xiaomi 15", after.name)
    }

    @Test
    fun `名册里没有来源时间时也按到达顺序覆盖`() {
        // nameAt=0 = 升级前写的老记录，没法判断新旧，只能信后到的
        val prev = DeviceDirectory.Entry(id, "Xiaomi 15", "phone", now, 0L)
        val after = DeviceDirectory.mergeEntry(prev, id, "Xiaomi 18 Pro", "phone", new, now + 1)
        assertEquals("Xiaomi 18 Pro", after.name)
        assertEquals(new, after.nameAt)
    }

    @Test
    fun `空名字不清掉已有名字`() {
        val prev = DeviceDirectory.Entry(id, "REDMI K Pad", "tablet", now, old)
        val after = DeviceDirectory.mergeEntry(prev, id, "", "", new, now + 1)
        assertEquals("REDMI K Pad", after.name)
        assertEquals("tablet", after.kind)
        assertEquals(old, after.nameAt)
    }
}
