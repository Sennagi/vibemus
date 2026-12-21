package com.sennagiapp.mgaide.data.backup

import android.content.Context
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.mine.MineWidgetLayoutDoc
import com.sennagiapp.mgaide.data.mine.MineWidgetLayoutSync
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.model.PlaybackRecord
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 本质数据迁移包：`MgaideBackup_<时间戳>.zip`（2026-11-25 用户
 * 「能否做一个导出本质数据.zip，然后在另一个设备上导入进去做到数据手动迁移」）。
 *
 * 为什么不复用 `.mgaback`：
 *  · `.mgaback` 是**分享**用的（某个账号与别人交互的记录整包、AES/GCM 加密、只有 MGAide 能解）；
 *  · 这次要的是**自用迁移**：把自己这台机器的音乐数据与偏好整包搬到另一台，
 *    而且要能解压出来看、能手动挑（用户点名要 `.zip`）。
 * 所以这里就是普通 zip，里面是明文 JSON，压缩包里还附 manifest 说明每个文件是什么。
 *
 * 包内结构（v1）：
 * ```
 * manifest.json          格式版本 / 导出时间 / 各文件说明与计数
 * favorites.json         音乐收藏
 * fm_favorites.json      音乐收藏（FM）
 * quku.json              曲库快照
 * live.json              线下 Live
 * slice.json             直播切片
 * material.json          语音素材
 * playback_history.json  播放明细（歌 + 时间戳 + 收听毫秒）
 * listening_history.json 听歌时长（天 → 毫秒）
 * mine_widgets.json      「我的」页小部件布局
 * radar.json             雷达私聊 / 擦肩留言
 * prefs.json             偏好设置（危险项已过滤，见 [SKIP_PREF_FILES]）
 * ```
 * **不打包**封面/音频缓存与数据库二进制：前者按需重新下载即可，后者在运行中直接换文件
 * 极易损坏 Room 的 -wal/-shm，风险远大于收益；真正的「本质数据」都是上面这些 JSON。
 *
 * 导入是**合并**语义：收藏 / 播放明细 / 听歌时长按并集去重，曲库各档只在本地为空时整包写入，
 * 小部件布局与偏好按包内值覆盖 —— 两台机器不会互相丢数据。
 */
object MgaideBackup {

    const val FORMAT_VERSION = 1
    const val FILE_PREFIX = "MgaideBackup_"

    private val gson = AppJson.gson

    /**
     * 不导出的 prefs 文件：本机身份 / 凭证 / 瞬态。
     * 跨机器搬运只会互相顶掉（同步凭证尤其：搬过去两台设备抢同一个远端）或泄露隐私。
     */
    private val SKIP_PREF_FILES = setOf(
        "cloud_sync",
        "webdav_sync",
        "lan_sync",
        "donation_bind",
        "app_usage_stats",
    )

    /** 包内条目 → 中文说明（写进 manifest，方便用户自己解开看）。 */
    private val ENTRY_DOCS = linkedMapOf(
        "favorites.json" to "音乐收藏",
        "fm_favorites.json" to "音乐收藏（FM）",
        "quku.json" to "曲库快照",
        "live.json" to "线下 Live",
        "slice.json" to "直播切片",
        "material.json" to "语音素材",
        "playback_history.json" to "播放明细",
        "listening_history.json" to "听歌时长（按天）",
        "mine_widgets.json" to "「我的」页小部件布局",
        "radar.json" to "雷达私聊与擦肩留言",
        "prefs.json" to "偏好设置（已过滤本机凭证）",
    )

    data class ExportResult(val file: File, val written: List<String>, val skipped: List<String>)

    data class ImportResult(
        val ok: Boolean,
        val message: String,
        val detail: Map<String, Int> = emptyMap(),
    )

    // ── 导出 ──────────────────────────────────────────────────────────────

    /**
     * 把当前机器的数据整包导出到 [outDir]。**必须后台线程调用**（读列表 + 打包 zip）。
     */
    internal fun export(context: Context, music: BackupMusicSnapshot, outDir: File): ExportResult =
        write(outDir, music, runCatching { MineWidgetLayoutSync.buildDoc(context) }.getOrNull(),
            RadarBundle(
                chats = runCatching { RadarChat.exportHistory(context) }.getOrDefault(emptyMap()),
                captures = runCatching { RadarCaptureStore.load(context) }.getOrDefault(emptyList()),
            ), dumpPrefs(context))

    internal fun write(
        outDir: File, music: BackupMusicSnapshot, widgetDoc: MineWidgetLayoutDoc?,
        radar: RadarBundle, prefs: Map<String, Map<String, String>>,
    ): ExportResult {
        outDir.mkdirs()
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val out = File(outDir, "$FILE_PREFIX$stamp.zip")
        val written = ArrayList<String>()
        val skipped = ArrayList<String>()
        val counts = LinkedHashMap<String, Int>()
        val texts = LinkedHashMap<String, String>()

        fun put(name: String, count: Int, value: Any?) {
            if (count <= 0 || value == null) {
                skipped += name
                return
            }
            counts[name] = count
            written += name
            texts[name] = gson.toJson(value)
        }

        put("favorites.json", music.favorites.size, music.favorites)
        put("fm_favorites.json", music.fmFavorites.size, music.fmFavorites)
        put("quku.json", music.quku.size, music.quku)
        put("live.json", music.live.size, music.live)
        put("slice.json", music.slice.size, music.slice)
        put("material.json", music.material.size, music.material)
        put("playback_history.json", music.playback.size, music.playback)
        put("listening_history.json", music.listening.size, music.listening)

        put("mine_widgets.json", if (widgetDoc == null) 0 else 1, widgetDoc)

        put(
            "radar.json",
            radar.chats.values.sumOf { it.size } + radar.captures.size,
            radar,
        )

        put("prefs.json", prefs.size, prefs)

        val manifest = Manifest(
            formatVersion = FORMAT_VERSION,
            exportedAt = System.currentTimeMillis(),
            appVersion = com.sennagiapp.mgaide.BuildConfig.VERSION_NAME,
            entries = ENTRY_DOCS,
            counts = counts,
            skipped = skipped,
        )

        ZipOutputStream(out.outputStream().buffered()).use { zip ->
            fun putEntry(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            putEntry("manifest.json", gson.toJson(manifest))
            texts.forEach { (name, json) -> putEntry(name, json) }
        }
        return ExportResult(out, written, skipped)
    }

    /** 各 prefs 文件 → (key → 值)；跳过 [SKIP_PREF_FILES]。 */
    private fun dumpPrefs(context: Context): Map<String, Map<String, String>> {
        val result = LinkedHashMap<String, Map<String, String>>()
        val files = runCatching {
            File(context.applicationInfo.dataDir, "shared_prefs").listFiles()?.toList().orEmpty()
        }.getOrDefault(emptyList())
        files.forEach { file ->
            val fileName = file.name.removeSuffix(".xml")
            if (fileName.startsWith("_") || fileName in SKIP_PREF_FILES) return@forEach
            val values = LinkedHashMap<String, String>()
            runCatching {
                context.getSharedPreferences(fileName, Context.MODE_PRIVATE).all.forEach { (k, v) ->
                    if (k != null && v != null) values[k] = v.toString()
                }
            }
            if (values.isNotEmpty()) result[fileName] = values
        }
        return result
    }

    // ── 导入 ──────────────────────────────────────────────────────────────

    /** 从 [zipFile] 合并导入。**必须后台线程调用**。 */
    fun import(context: Context, target: BackupMergeTarget, zipFile: File): ImportResult =
        restore(zipFile, target, { MineWidgetLayoutSync.applyDoc(context, it) }, { restorePrefs(context, it) })

    internal fun restore(
        zipFile: File, target: BackupMergeTarget, applyWidgets: (MineWidgetLayoutDoc) -> Boolean,
        applyPrefs: (Map<*, *>) -> Int,
    ): ImportResult {
        val detail = LinkedHashMap<String, Int>()
        val texts = LinkedHashMap<String, String>()
        try {
            ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.endsWith(".db")) {
                        texts[name] = zip.readBytes().toString(Charsets.UTF_8)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (t: Throwable) {
            return ImportResult(false, "无法读取该文件：${t.message ?: t::class.java.simpleName}")
        }

        val manifest = texts["manifest.json"]?.let {
            runCatching { gson.fromJson(it, Manifest::class.java) }.getOrNull()
        } ?: return ImportResult(false, "这不是 MGAide 的导出包（缺少 manifest.json）")
        if (manifest.formatVersion > FORMAT_VERSION) {
            return ImportResult(false, "包的格式版本比当前 App 新，请先升级 App")
        }

        fun <T> read(name: String, cls: Class<T>): T? =
            texts[name]?.let { runCatching { gson.fromJson(it, cls) }.getOrNull() }

        // ① 收藏 / FM 收藏：并集去重
        read("favorites.json", Array<MusicItem>::class.java)?.let { list ->
            detail["收藏"] = target.importFavoritesMerge(list.toList(), fm = false)
        }
        read("fm_favorites.json", Array<MusicItem>::class.java)?.let { list ->
            detail["收藏(FM)"] = target.importFavoritesMerge(list.toList(), fm = true)
        }

        // ② 曲库各档：本地为空才整包写入（本地已有内容时不覆盖）
        read("quku.json", Array<MusicItem>::class.java)?.let { list ->
            if (target.importLibraryIfEmpty(BackupLibrary.Quku, list.toList())) {
                detail["曲库"] = list.size
            }
        }
        read("live.json", Array<MusicItem>::class.java)?.let { list ->
            if (target.importLibraryIfEmpty(BackupLibrary.Live, list.toList())) {
                detail["线下Live"] = list.size
            }
        }
        read("slice.json", Array<MusicItem>::class.java)?.let { list ->
            if (target.importLibraryIfEmpty(BackupLibrary.Slice, list.toList())) {
                detail["直播切片"] = list.size
            }
        }
        read("material.json", Array<MusicItem>::class.java)?.let { list ->
            if (target.importLibraryIfEmpty(BackupLibrary.Material, list.toList())) {
                detail["语音素材"] = list.size
            }
        }

        // ③ 播放明细 / 听歌时长：并集（事件去重、按天取大）
        read("playback_history.json", Array<PlaybackRecord>::class.java)?.let { list ->
            detail["播放明细"] = target.importPlaybackHistoryMerge(list.toList())
        }
        read("listening_history.json", java.util.LinkedHashMap::class.java)?.let { raw ->
            val map = LinkedHashMap<String, Long>()
            raw.forEach { (k, v) ->
                val key = k?.toString() ?: return@forEach
                val value = (v as? Number)?.toLong() ?: return@forEach
                map[key] = value
            }
            detail["听歌时长"] = target.importListeningHistoryMerge(map)
        }

        // ④ 小部件布局 / 雷达
        read("mine_widgets.json", MineWidgetLayoutDoc::class.java)?.let { doc ->
            if (applyWidgets(doc)) detail["小部件布局"] = 1
        }
        read("radar.json", RadarBundle::class.java)?.let { bundle ->
            detail["雷达"] = target.importRadarMerge(bundle.chats, bundle.captures)
        }

        // ⑤ 偏好：逐键覆盖（不清空本地其它键）
        read("prefs.json", java.util.LinkedHashMap::class.java)?.let { raw ->
            detail["偏好项"] = applyPrefs(raw)
        }

        val summary = detail.entries.joinToString("、") { "${it.key} ${it.value}" }
        return ImportResult(
            ok = true,
            message = if (summary.isBlank()) {
                "包里没有可导入的内容"
            } else {
                "导入完成：$summary"
            },
            detail = detail,
        )
    }

    private fun restorePrefs(context: Context, raw: Map<*, *>): Int {
        var applied = 0
        raw.forEach { (fileKey, value) ->
            val fileName = fileKey?.toString() ?: return@forEach
            if (fileName in SKIP_PREF_FILES) return@forEach
            @Suppress("UNCHECKED_CAST")
            val kv = value as? Map<String, Any?> ?: return@forEach
            val editor = context.getSharedPreferences(fileName, Context.MODE_PRIVATE).edit()
            kv.forEach { (k, v) -> if (k != null && v != null) editor.putString(k, v.toString()) }
            editor.apply()
            applied += kv.size
        }
        return applied
    }

    // ── 包内结构 ──────────────────────────────────────────────────────────

    data class Manifest(
        val formatVersion: Int = 0,
        val exportedAt: Long = 0L,
        val appVersion: String = "",
        val entries: Map<String, String> = emptyMap(),
        val counts: Map<String, Int> = emptyMap(),
        val skipped: List<String> = emptyList(),
    )

    data class RadarBundle(
        val chats: Map<String, List<RadarChat.ChatMessage>> = emptyMap(),
        val captures: List<RadarCaptureRecord> = emptyList(),
    )

    /** 快速判断是不是本 App 的导出包（选文件后先照一眼，避免选错）。 */
    fun looksLikePackage(file: File): Boolean = runCatching {
        ZipInputStream(file.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "manifest.json") return@use true
                zip.closeEntry()
                entry = zip.nextEntry
            }
            false
        }
    }.getOrDefault(false)
}
