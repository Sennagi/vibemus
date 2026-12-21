package com.sennagiapp.mgaide.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream

/**
 * 缓存路径相关的纯逻辑护栏：
 *  - 卡片副标题的三态文案（`默认` / `移动缓存中 xx%` / 新路径地址）
 *  - SAF 的 documentId → 用户看得懂的路径
 *  - SAF 建文件时的 MIME 推断（决定扩展名会不会被 provider 改掉）
 *  - provider 给文件名补后缀之后的"按逻辑名找文件"（2026-09-22 搬运失败的根因）
 *  - 条目目录名的稳定性（它是"这首歌的缓存"的唯一句柄）
 */
class CachePathSpecTest {

    // ── 副标题 ─────────────────────────────────────────────────────────────

    @Test
    fun `没改过路径时副标题是默认`() {
        assertEquals("默认", cachePathSubtitle(CacheMoveState.Idle, displayPath = null))
    }

    @Test
    fun `改过路径就显示新路径地址`() {
        val path = "/storage/emulated/0/Music/MGAideCache"
        assertEquals(path, cachePathSubtitle(CacheMoveState.Idle, displayPath = path))
        assertEquals(path, cachePathSubtitle(CacheMoveState.Done, displayPath = path))
    }

    @Test
    fun `搬运中显示百分比`() {
        assertEquals("移动缓存中 0%", cachePathSubtitle(CacheMoveState.Moving(0f), null))
        assertEquals("移动缓存中 20%", cachePathSubtitle(CacheMoveState.Moving(0.2f), null))
        assertEquals("移动缓存中 100%", cachePathSubtitle(CacheMoveState.Moving(1f), null))
    }

    @Test
    fun `百分比要夹紧到 0-100`() {
        assertEquals("移动缓存中 0%", cachePathSubtitle(CacheMoveState.Moving(-1f), null))
        assertEquals("移动缓存中 100%", cachePathSubtitle(CacheMoveState.Moving(2f), null))
    }

    @Test
    fun `搬运中压掉路径，失败回落当前位置`() {
        // 搬运期间副标题必须是"移动缓存中"：这时 active 根还是旧的，显示路径会骗人
        assertEquals(
            "移动缓存中 50%",
            cachePathSubtitle(CacheMoveState.Moving(0.5f), "/x/MGAideCache"),
        )
        // 失败回落"当前事实"（错误由页面 toast 承载），路径为 null 时回落"默认"
        assertEquals("/x/MGAideCache", cachePathSubtitle(CacheMoveState.Failed("boom"), "/x/MGAideCache"))
        assertEquals("默认", cachePathSubtitle(CacheMoveState.Failed("boom"), null))
    }

    // ── documentId → 路径 ──────────────────────────────────────────────────

    @Test
    fun `主存储卷还原成用户看得懂的路径`() {
        assertEquals(
            "/storage/emulated/0/Music/MGAideCache",
            CacheStorage.resolveDisplayPathFromDocId("primary:Music/MGAideCache"),
        )
        assertEquals("/storage/emulated/0", CacheStorage.resolveDisplayPathFromDocId("primary:"))
    }

    @Test
    fun `可移动存储卷带上卷号`() {
        assertEquals(
            "/storage/1A2B-3C4D/MGAideCache",
            CacheStorage.resolveDisplayPathFromDocId("1A2B-3C4D:MGAideCache"),
        )
    }

    @Test
    fun `raw 形式本身就是绝对路径`() {
        assertEquals(
            "/storage/emulated/0/x",
            CacheStorage.resolveDisplayPathFromDocId("raw:/storage/emulated/0/x"),
        )
    }

    @Test
    fun `解析不了的 provider 返回 null`() {
        // 云盘的 documentId 不是文件系统路径。宁可回落到展示 URI，也不要编一个假路径出来
        assertNull(CacheStorage.resolveDisplayPathFromDocId("home:whatever"))
        assertNull(CacheStorage.resolveDisplayPathFromDocId(null))
        assertNull(CacheStorage.resolveDisplayPathFromDocId(""))
        assertNull(CacheStorage.resolveDisplayPathFromDocId("nocolon"))
    }

    // ── MIME ───────────────────────────────────────────────────────────────

    @Test
    fun `MIME 要与扩展名对齐`() {
        // SAF createDocument 会拿 MIME 和 displayName 对齐；给错了，provider 可能给文件名加后缀，
        // 我们的 audio.mp3 / cover.img 命名约定就失效了（选定目录时的探针会因此拒掉该位置）
        assertEquals("audio/mpeg", mimeForFileName("audio.mp3"))
        assertEquals("audio/flac", mimeForFileName("audio.flac"))
        assertEquals("audio/mp4", mimeForFileName("audio.m4a"))
        assertEquals("audio/ogg", mimeForFileName("audio.opus"))
        assertEquals("application/json", mimeForFileName("meta.json"))
        assertEquals("text/plain", mimeForFileName("note.txt"))
        // ⚠️ `.lrc` 没有注册的 MIME。给它文本 MIME 时实测（小米/HyperOS 的文件管理）
        // 会把 `lyrics.lrc` 存成 `lyrics.lrc.txt` —— 于是给通用值，落盘名字才干净
        assertEquals("application/octet-stream", mimeForFileName("lyrics.lrc"))
        // 未知扩展名同样给通用值，且**不带**能触发改名的偏好
        assertEquals("application/octet-stream", mimeForFileName("cover.img"))
        assertEquals("application/octet-stream", mimeForFileName("noext"))
    }

    // ── provider 补后缀后的名字解析 ─────────────────────────────────────────

    @Test
    fun `provider 补过后缀的文件名还能被找回`() {
        // 2026-09-22 事故现场：目标目录里 audio.flac / meta.json / lyrics.lrc.txt 一个不少，
        // 搬运却报"条目搬运失败" —— 因为它在按 `lyrics.lrc` 这个字面名字找文件。
        val files = mapOf("audio.flac" to 10L, "lyrics.lrc.txt" to 20L, "meta.json" to 30L)
        assertEquals("lyrics.lrc.txt", files.resolveLogicalName("lyrics.lrc"))
        assertEquals(20L, files.logicalSize("lyrics.lrc"))
        assertEquals("meta.json", files.resolveLogicalName("meta.json"))
        assertEquals(30L, files.logicalSize("meta.json"))
        assertNull("找不到就是找不到，不能瞎指一个", files.resolveLogicalName("cover.img"))
        assertEquals(0L, files.logicalSize("cover.img"))
    }

    @Test
    fun `残留的临时文件不会被当成正片`() {
        // 原子写入的临时文件也可能被补后缀（audio.flac.tmp.flac）；
        // 把它当成音频就等于把"扫到的音频一定完整"这个前提带坏
        val files = mapOf("audio.flac.tmp.flac" to 5L)
        assertNull(files.resolveLogicalName("audio.flac"))
        assertEquals(0L, files.logicalSize("audio.flac"))
    }

    @Test
    fun `搬运认逻辑名，旧的后缀名会被替换而不是并存`() {
        val src = tempRoot("mig-src")
        val dst = tempRoot("mig-dst")
        val entry = "abc123"
        val out = File(src, entry).apply { mkdirs() }
        val audioBytes = ByteArray(64) { it.toByte() }
        File(out, "audio.flac").writeBytes(audioBytes)
        File(out, "lyrics.lrc").writeText("[00:01.00]hi")

        // 目标侧模拟上一轮留下的现场：歌词是 provider 补过后缀的名字，且内容已经旧了
        val target = FileCacheFs(dst)
        target.createEntry(entry)
        target.writeRaw(
            entry, "lyrics.lrc.txt",
            ByteArrayInputStream("old".toByteArray()), "text/plain",
        )

        val reason = FileCacheFs(src).copyEntryTo(entry, target)
        assertNull("补过后缀的名字必须被认出来，不该判失败：$reason", reason)
        val copied = target.entryFiles(entry).orEmpty()
        assertEquals("歌词要按逻辑名解析到", File(out, "lyrics.lrc").length(), copied.logicalSize("lyrics.lrc"))
        assertEquals("旧的后缀名必须被替换掉，不能并存", 2, copied.size)
        assertEquals(audioBytes.size.toLong(), copied.logicalSize("audio.flac"))
        src.deleteRecursively()
        dst.deleteRecursively()
    }

    @Test
    fun `搬运失败要把目标侧的半成品清掉`() {
        val src = tempRoot("fail-src")
        val dst = tempRoot("fail-dst")
        val entry = "def456"
        File(src, entry).apply { mkdirs() }
        File(File(src, entry), "audio.flac").writeBytes(ByteArray(32))

        // 写必失败：模拟"搬了一半写不进去了"
        val reason = FileCacheFs(src).copyEntryTo(entry, AlwaysFailWriteFs(FileCacheFs(dst)))
        assertNotNull("写不进去就得给出原因", reason)
        assertNull(
            "半成品不能留在用户选的目录里（源还在，下轮重来即可）",
            FileCacheFs(dst).entryFiles(entry),
        )
        src.deleteRecursively()
        dst.deleteRecursively()
    }

    private fun tempRoot(tag: String): File =
        File(System.getProperty("java.io.tmpdir"), "$tag-${System.nanoTime()}").apply { mkdirs() }

    // ── 条目目录名 ──────────────────────────────────────────────────────────

    @Test
    fun `条目目录名是 stableKey 的 sha256`() {
        val name = SongCache.entryDirName("abc#1")
        assertEquals(64, name.length)
        assertTrue("必须是纯 hex", name.matches(Regex("[0-9a-f]{64}")))
        assertEquals("同一个 key 必须稳定", name, SongCache.entryDirName("abc#1"))
        assertTrue("不同 key 不能撞", name != SongCache.entryDirName("abc#2"))
    }
}

/** 写入必定失败的包壳后端：验证"搬运失败要清掉目标侧的半成品"。 */
private class AlwaysFailWriteFs(inner: CacheFs) : CacheFs by inner {
    override fun writeRaw(name: String, fileName: String, input: InputStream, mime: String): Boolean = false

    override fun writeAtomically(name: String, fileName: String, input: InputStream, mime: String): Boolean =
        false

    override fun writeText(name: String, fileName: String, text: String): Boolean = false
}
