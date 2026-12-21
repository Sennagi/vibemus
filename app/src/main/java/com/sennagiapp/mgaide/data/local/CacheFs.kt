package com.sennagiapp.mgaide.data.local

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/** 缓存条目里的固定文件名（与 [SongCache] 的约定一致）。 */
internal const val CACHE_META_FILE = "meta.json"

/** 临时文件后缀：原子写入用；扫描与"按逻辑名找文件"都要跳过它们。 */
internal const val CACHE_TMP_SUFFIX = ".tmp"

/**
 * 逻辑文件名 → 目录里**实际**的文件名。
 *
 * ⚠️ 有些 provider 会按 MIME 给文件名**补后缀**：`.lrc` 没有注册的 MIME，我们用文本 MIME 写它时，
 * 实测（小米/HyperOS 的文件管理）落成了 `lyrics.lrc.txt`。于是"按名字找文件"必须容忍这种形态 ——
 * 否则刚写进去的文件自己读不出来：搬运时表现为"条目搬运失败"，而目标目录里文件一个不少
 *（2026-09-22 用户实拍截图：audio.flac / meta.json / lyrics.lrc.txt 都在）。
 *
 * 匹配规则：全等，或"逻辑名 + 后缀"。**刻意排除临时文件**（`x.lrc.tmp*`），
 * 否则中途残留的 tmp 会被当成正片。
 */
internal fun <T> Map<String, T>.resolveLogicalName(logical: String): String? =
    if (containsKey(logical)) {
        logical
    } else {
        keys.firstOrNull { it.startsWith("$logical.") && !it.startsWith("$logical$CACHE_TMP_SUFFIX") }
    }

/** 同上，取字节数；解析不到记 0。 */
internal fun Map<String, Long>.logicalSize(logical: String): Long =
    resolveLogicalName(logical)?.let { this[it] } ?: 0L

/** 一个缓存条目目录的内容：文件名 → 字节数 + meta.json 的时间（列表按它排序）。 */
internal data class EntryFiles(
    val name: String,
    val files: Map<String, Long>,
    val metaModified: Long = 0L,
)

/** SAF 侧的文档句柄：同一次 children 查询把 uri / 大小 / 时间一起拿回来，避免逐文件再查。 */
private data class CachedDoc(val uri: Uri, val size: Long, val lastModified: Long)

private data class DocEntry(
    val docId: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val mime: String,
) {
    val isDir: Boolean get() = mime == DocumentsContract.Document.MIME_TYPE_DIR
}

/**
 * 缓存条的**文件访问后端**。
 *
 * 两种实现，语义必须完全一致：
 *  - [FileCacheFs]：默认根，走 `java.io.File`（应用内部存储）。
 *  - [SafCacheFs]：用户用系统目录选择器指定的目录，走 `DocumentsContract`。
 *
 * ⚠️ 为什么 SAF 之后不能继续用 `File`：Android 11+ 分区存储下，SAF 授权**只给 content URI 的访问权**，
 * 不还原文件系统路径权限 —— 拿 `/storage/emulated/0/xxx` 去 `File.write` 依旧 EACCES。
 * 所以这里把"目录/文件的增删读写"整层抽象出来，上层（[SongCache]）不再碰 `File`。
 *
 * 对外统一暴露 **Uri**（[fileUri]），播放器与图片加载都能直接消费，
 * 不再有"File 还是 content URI"的分叉。
 */
internal interface CacheFs {

    /** 是否 SAF 后端。仅用于展示与少量分支判断，逻辑上不应有别的差异。 */
    val isSaf: Boolean

    /** 展示用：当前根的人类可读位置。 */
    val label: String

    /** 目录本身是否可用（SAF 根被删掉/撤权后为 false）。 */
    fun exists(): Boolean

    /** 列出全部条目目录（含各自文件清单与时间）。 */
    fun listEntries(): List<EntryFiles>

    /** 某条目目录的文件清单；目录不存在返回 null。 */
    fun entryFiles(name: String): Map<String, Long>?

    /** 某条目目录占用的字节数；目录不存在返回 0。 */
    fun entryDirSize(name: String): Long

    fun createEntry(name: String): Boolean

    fun deleteEntry(name: String): Boolean

    /** 文件的可消费 Uri；文件不存在（或为空）返回 null。 */
    fun fileUri(name: String, fileName: String): Uri?

    fun fileSize(name: String, fileName: String): Long

    fun openInput(name: String, fileName: String): InputStream?

    fun readText(name: String, fileName: String): String?

    /** 覆盖写入文本（与默认后端的 `File.writeText` 同语义，不做原子改名）。 */
    fun writeText(name: String, fileName: String, text: String): Boolean

    /**
     * 以给定文件名写入（不保证原子性），用于搬运。
     * ⚠️ 会消费掉 [input]。
     */
    fun writeRaw(name: String, fileName: String, input: InputStream, mime: String): Boolean

    /**
     * 原子写入：先写 `文件名.tmp`，完整后删旧、改名。
     * 播放缓存的音频必须走这条 —— "扫描到的音频一定完整"是缓存口径的前提。
     * ⚠️ 会消费掉 [input]。
     */
    fun writeAtomically(name: String, fileName: String, input: InputStream, mime: String): Boolean

    fun deleteFile(name: String, fileName: String): Boolean

    /** 删除目录下所有以 [prefix] 开头的文件（作废音频用）。 */
    fun deleteFilesWithPrefix(name: String, prefix: String): Boolean

    /**
     * 缓存被整体搬走之后收尾：条目已清空才删掉根目录本身。
     * 默认根永远留着（`deleted_keys.txt` 在里面，且它本来就是应用私有目录），
     * 只对 SAF 侧我们自建的 [CacheStorage.SAF_FOLDER] 有意义。
     */
    fun deleteRootIfEmpty(): Boolean

    fun totalSize(): Long
}

// ══════════════════════════════════════════════════════════════════════════════
// 默认后端：应用内部存储
// ══════════════════════════════════════════════════════════════════════════════

internal class FileCacheFs(private val root: File) : CacheFs {

    override val isSaf: Boolean = false
    override val label: String = root.absolutePath

    private fun dir(name: String) = File(root, name)
    private fun file(name: String, fileName: String) = File(dir(name), fileName)

    override fun exists(): Boolean = root.isDirectory

    override fun listEntries(): List<EntryFiles> =
        root.listFiles()?.filter { it.isDirectory }?.mapNotNull { d ->
            val files = d.listFiles()?.filter { it.isFile }?.associate { it.name to it.length() }
                ?: return@mapNotNull null
            EntryFiles(d.name, files, File(d, CACHE_META_FILE).lastModified())
        } ?: emptyList()

    override fun entryFiles(name: String): Map<String, Long>? {
        val dir = dir(name)
        if (!dir.isDirectory) return null
        return dir.listFiles()?.filter { it.isFile }?.associate { it.name to it.length() } ?: emptyMap()
    }

    override fun entryDirSize(name: String): Long =
        entryFiles(name)?.values?.sum() ?: 0L

    override fun createEntry(name: String): Boolean {
        val dir = dir(name)
        return dir.isDirectory || dir.mkdirs()
    }

    override fun deleteEntry(name: String): Boolean {
        val dir = dir(name)
        if (!dir.exists()) return false
        return runCatching { dir.deleteRecursively() }.getOrDefault(false)
    }

    override fun fileUri(name: String, fileName: String): Uri? {
        val f = file(name, fileName)
        return if (f.isFile && f.length() > 0) Uri.fromFile(f) else null
    }

    override fun fileSize(name: String, fileName: String): Long =
        file(name, fileName).takeIf { it.isFile }?.length() ?: 0L

    override fun openInput(name: String, fileName: String): InputStream? {
        val f = file(name, fileName)
        if (!f.isFile) return null
        return runCatching { f.inputStream() }.getOrNull()
    }

    override fun readText(name: String, fileName: String): String? {
        val f = file(name, fileName)
        if (!f.isFile) return null
        return runCatching { f.readText() }.getOrNull()
    }

    override fun writeText(name: String, fileName: String, text: String): Boolean {
        if (!createEntry(name)) return false
        return runCatching {
            file(name, fileName).writeText(text)
            true
        }.getOrDefault(false)
    }

    override fun writeRaw(name: String, fileName: String, input: InputStream, mime: String): Boolean {
        if (!createEntry(name)) return false
        return runCatching {
            file(name, fileName).outputStream().use { out -> input.copyTo(out, 64 * 1024) }
            fileSize(name, fileName) > 0L
        }.getOrDefault(false)
    }

    override fun writeAtomically(name: String, fileName: String, input: InputStream, mime: String): Boolean {
        if (!createEntry(name)) return false
        val tmp = file(name, "$fileName.tmp")
        val target = file(name, fileName)
        return try {
            tmp.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
            if (tmp.length() <= 0L) {
                tmp.delete()
                return false
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.delete()
                false
            } else {
                true
            }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            false
        }
    }

    override fun deleteFile(name: String, fileName: String): Boolean =
        runCatching { file(name, fileName).delete() }.getOrDefault(false)

    override fun deleteFilesWithPrefix(name: String, prefix: String): Boolean {
        val dir = dir(name)
        if (!dir.isDirectory) return false
        var removed = false
        dir.listFiles()?.forEach { if (it.name.startsWith(prefix) && it.delete()) removed = true }
        return removed
    }

    /** 默认根不删：里面还有 deleted_keys.txt，而且它本来就是应用私有目录。 */
    override fun deleteRootIfEmpty(): Boolean = false

    override fun totalSize(): Long =
        runCatching { root.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
}

// ══════════════════════════════════════════════════════════════════════════════
// SAF 后端：用户选定的目录（内部再套一层 MGAideCache）
// ══════════════════════════════════════════════════════════════════════════════

internal class SafCacheFs private constructor(
    private val resolver: ContentResolver,
    private val treeUri: Uri,
    private val entryRootDocId: String,
) : CacheFs {

    override val isSaf: Boolean = true

    private val entryRootUri: Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, entryRootDocId)

    /** 条目名 → 目录 docId（省掉重复的 children 查询） */
    private val dirCache = ConcurrentHashMap<String, String>()

    /**
     * 条目名 → (文件名 → 句柄)。
     * ⚠️ 必须缓存：`fileUri` 会在列表逐行渲染里被调用（封面"本地优先"），
     * 每次都打 provider 查询会让滚动直接卡死。这里一次 children 查询把名字/大小/时间一起拿回来。
     */
    private val fileCache = ConcurrentHashMap<String, Map<String, CachedDoc>>()

    override val label: String
        get() = CacheStorage.resolveDisplayPath(treeUri, entryRootDocId) ?: treeUri.toString()

    /** 条目根的 documentId：选定路径时记进偏好，省掉下次的 children 查询。 */
    val entryDocId: String get() = entryRootDocId

    /** 用户选中的树的 URI（不含我们自建的子目录）。 */
    val tree: Uri get() = treeUri

    // ── 定位 ────────────────────────────────────────────────────────────────

    private fun childUriOf(docId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

    private fun childrenOf(dirDocId: String): List<DocEntry> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val out = ArrayList<DocEntry>()
        runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                    val modified = if (cursor.isNull(4)) 0L else cursor.getLong(4)
                    out.add(DocEntry(docId, name, size, modified, mime))
                }
            }
        }.onFailure { Log.w(TAG, "children 查询失败: ${it.message}") }
        return out
    }

    private fun docExists(docId: String): Boolean = runCatching {
        resolver.query(
            childUriOf(docId),
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
            null, null, null,
        )?.use { it.moveToFirst() } ?: false
    }.getOrDefault(false)

    private fun dirDocId(name: String): String? {
        dirCache[name]?.let { return it }
        val found = childrenOf(entryRootDocId).firstOrNull { it.name == name && it.isDir }?.docId
            ?: return null
        dirCache[name] = found
        return found
    }

    /** 确保条目目录存在，返回其 docId。 */
    private fun ensureDirDocId(name: String): String? {
        dirDocId(name)?.let { return it }
        if (!createEntry(name)) return null
        return dirDocId(name)
    }

    private fun cachedDocs(name: String): Map<String, CachedDoc>? {
        fileCache[name]?.let { return it }
        val dirDoc = dirDocId(name) ?: return null
        val map = docsOf(dirDoc).associate { it.name to CachedDoc(childUriOf(it.docId), it.size, it.lastModified) }
        fileCache[name] = map
        return map
    }

    private fun docsOf(dirDocId: String): List<DocEntry> =
        childrenOf(dirDocId).filter { !it.isDir }

    /**
     * 按**逻辑文件名**取句柄。
     * ⚠️ 不能拿名字直接查表 —— provider 可能补过后缀（`lyrics.lrc` → `lyrics.lrc.txt`），
     * 见 [resolveLogicalName]。
     */
    private fun doc(name: String, fileName: String): CachedDoc? {
        val docs = cachedDocs(name) ?: return null
        val actual = docs.resolveLogicalName(fileName) ?: return null
        return docs[actual]
    }

    private fun documentSize(uri: Uri): Long = runCatching {
        resolver.query(
            uri,
            arrayOf(DocumentsContract.Document.COLUMN_SIZE),
            null, null, null,
        )?.use { if (it.moveToFirst()) it.getLong(0) else 0L } ?: 0L
    }.getOrDefault(0L)

    // ── CacheFs ─────────────────────────────────────────────────────────────

    override fun exists(): Boolean = docExists(entryRootDocId)

    override fun listEntries(): List<EntryFiles> =
        childrenOf(entryRootDocId).filter { it.isDir }.mapNotNull { dir ->
            val docs = docsOf(dir.docId)
            val files = docs.associate { it.name to it.size }
            val modified = files.resolveLogicalName(CACHE_META_FILE)
                ?.let { meta -> docs.firstOrNull { it.name == meta }?.lastModified } ?: 0L
            EntryFiles(dir.name, files, modified)
        }

    override fun entryFiles(name: String): Map<String, Long>? =
        cachedDocs(name)?.mapValues { it.value.size }

    override fun entryDirSize(name: String): Long =
        cachedDocs(name)?.values?.sumOf { it.size } ?: 0L

    override fun createEntry(name: String): Boolean {
        if (dirDocId(name) != null) return true
        val created = runCatching {
            DocumentsContract.createDocument(resolver, entryRootUri, MIME_DIR, name)
        }.getOrNull() ?: return false
        val docId = runCatching { DocumentsContract.getDocumentId(created) }.getOrNull() ?: return false
        dirCache[name] = docId
        return true
    }

    override fun deleteEntry(name: String): Boolean {
        val dirDoc = dirDocId(name) ?: return false
        val ok = runCatching {
            DocumentsContract.deleteDocument(resolver, childUriOf(dirDoc))
        }.getOrDefault(false)
        dirCache.remove(name)
        fileCache.remove(name)
        return ok
    }

    override fun fileUri(name: String, fileName: String): Uri? {
        val doc = doc(name, fileName) ?: return null
        return if (doc.size > 0L) doc.uri else null
    }

    override fun fileSize(name: String, fileName: String): Long =
        doc(name, fileName)?.size ?: 0L

    override fun openInput(name: String, fileName: String): InputStream? {
        val uri = doc(name, fileName)?.uri ?: return null
        return runCatching { resolver.openInputStream(uri) }.getOrNull()
    }

    override fun readText(name: String, fileName: String): String? =
        openInput(name, fileName)?.use { it.readBytes().toString(Charsets.UTF_8) }

    override fun writeText(name: String, fileName: String, text: String): Boolean {
        val dirDoc = ensureDirDocId(name) ?: return false
        fileCache.remove(name)
        return runCatching {
            // 已存在就原地截断重写（与默认后端的 File.writeText 语义一致）。
            // ⚠️ 按逻辑名找：上一轮写进去的可能已被 provider 补过后缀（lyrics.lrc.txt），
            // 直接比名字会找不到，于是又建一个新文件、旧的那个永远留着。
            val listed = docsOf(dirDoc).associateBy { it.name }
            val existing = listed.resolveLogicalName(fileName)
                ?.let { listed.getValue(it).docId }?.let(::childUriOf)
            // ⚠️ MIME 按文件名推，**别写死 text/plain**：`.lrc` 没有注册的 MIME，
            // 给文本 MIME 时实测会被 provider 补成 `lyrics.lrc.txt`。
            val created = DocumentsContract.createDocument(
                resolver, childUriOf(dirDoc), mimeForFileName(fileName), fileName,
            )
            val uri = existing ?: created ?: return@runCatching false
            val ok = resolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
            fileCache.remove(name)
            ok
        }.getOrDefault(false)
    }

    override fun writeRaw(name: String, fileName: String, input: InputStream, mime: String): Boolean {
        val dirDoc = ensureDirDocId(name) ?: return false
        val dirUri = childUriOf(dirDoc)
        // 同名先删，避免 provider 自动加 " (1)" 后缀。
        // ⚠️ 按逻辑名匹配：上一次写进去的可能已被补后缀（lyrics.lrc.txt）
        val listed = docsOf(dirDoc).associateBy { it.name }
        listed.resolveLogicalName(fileName)?.let { actual ->
            runCatching {
                DocumentsContract.deleteDocument(resolver, childUriOf(listed.getValue(actual).docId))
            }
        }
        val uri = runCatching {
            DocumentsContract.createDocument(resolver, dirUri, mime, fileName)
        }.getOrNull() ?: return false
        val ok = runCatching {
            resolver.openOutputStream(uri, "wt")?.use { out -> input.copyTo(out, 64 * 1024); out.flush() }
            true
        }.getOrDefault(false)
        fileCache.remove(name)
        return ok && documentSize(uri) > 0L
    }

    override fun writeAtomically(name: String, fileName: String, input: InputStream, mime: String): Boolean {
        val dirDoc = ensureDirDocId(name) ?: return false
        val dirUri = childUriOf(dirDoc)
        val tmpName = "$fileName.tmp"
        var docs = docsOf(dirDoc)
        // 残留 tmp 先清理。⚠️ 按前缀匹配：provider 也可能给 tmp 补后缀（audio.flac.tmp.flac）
        docs.firstOrNull { it.name.startsWith(tmpName) }
            ?.let { runCatching { DocumentsContract.deleteDocument(resolver, childUriOf(it.docId)) } }

        val tmpUri = runCatching {
            DocumentsContract.createDocument(resolver, dirUri, mime, tmpName)
        }.getOrNull() ?: return false

        val written = runCatching {
            resolver.openOutputStream(tmpUri, "wt")?.use { out ->
                input.copyTo(out, 64 * 1024)
                out.flush()
            }
            true
        }.getOrDefault(false)
        fileCache.remove(name)

        if (!written || documentSize(tmpUri) <= 0L) {
            runCatching { DocumentsContract.deleteDocument(resolver, tmpUri) }
            return false
        }

        // 删掉旧的目标文件后改名（provider 对已存在的同名文档改名会失败）
        docs = docsOf(dirDoc)
        val listed = docs.associateBy { it.name }
        listed.resolveLogicalName(fileName)?.let { actual ->
            runCatching {
                DocumentsContract.deleteDocument(resolver, childUriOf(listed.getValue(actual).docId))
            }
        }
        val renamed = runCatching {
            DocumentsContract.renameDocument(resolver, tmpUri, fileName)
        }.getOrNull()
        fileCache.remove(name)

        if (renamed == null) {
            Log.w(TAG, "SAF rename 失败（provider 不支持？）：$fileName")
            runCatching { DocumentsContract.deleteDocument(resolver, tmpUri) }
            return false
        }
        return documentSize(renamed) > 0L
    }

    override fun deleteFile(name: String, fileName: String): Boolean {
        val uri = doc(name, fileName)?.uri ?: return false
        val ok = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
        fileCache.remove(name)
        return ok
    }

    override fun deleteFilesWithPrefix(name: String, prefix: String): Boolean {
        val map = cachedDocs(name) ?: return false
        var removed = false
        map.filterKeys { it.startsWith(prefix) }.forEach { (_, doc) ->
            if (runCatching { DocumentsContract.deleteDocument(resolver, doc.uri) }.getOrDefault(false)) {
                removed = true
            }
        }
        fileCache.remove(name)
        return removed
    }

    /** 条目清空后删掉我们自建的 MGAideCache 目录本身。 */
    override fun deleteRootIfEmpty(): Boolean {
        if (childrenOf(entryRootDocId).isNotEmpty()) return false
        val ok = runCatching {
            DocumentsContract.deleteDocument(resolver, entryRootUri)
        }.getOrDefault(false)
        if (ok) dirCache.clear()
        return ok
    }

    override fun totalSize(): Long = listEntries().sumOf { it.files.values.sum() }

    companion object {
        private const val TAG = "MGAideCacheFs"
        private const val MIME_DIR = DocumentsContract.Document.MIME_TYPE_DIR

        /** 旧目录迁移的扫描轮数上限（迁移期间可能有新缓存写进旧目录，防死循环）。 */
        private const val MAX_LEGACY_MIGRATION_PASSES = 5

        /**
         * 直接构造一个指向 [cachedDocId]（缺省用树根）的后端，**不做任何可用性保证**：
         * 路径暂时够不着（SD 卡拔出 / 目录暂时看不见）时用它兜底 —— 读写走 runCatching
         * 自然失败 = 停止缓存，配置保留，等介质回来路径自动恢复。
         */
        fun raw(context: Context, treeUri: Uri, cachedDocId: String?): SafCacheFs {
            val resolver = context.applicationContext.contentResolver
            val docId = cachedDocId?.takeIf { it.isNotBlank() }
                ?: DocumentsContract.getTreeDocumentId(treeUri)
            return SafCacheFs(resolver, treeUri, docId)
        }

        /**
         * 构建 SAF 后端。会确保 [CacheStorage.SAF_FOLDER] 子目录存在（不存在就创建），
         * 失败即抛异常，由 [CacheStorage.currentFs] 决定如何兜底。
         *
         * ⚠️ 旧版目录（[CacheStorage.LEGACY_SAF_FOLDER]，不带点）迁移**必须先于**
         * "记住的 docId 还活着就直接返回"的短路 —— 否则升级后记住的仍是旧目录 docId
         * （它一直存在），迁移代码永远走不到，用户会一直看到裸露的 MGAideCache
         *（2026-10-28 用户反馈"装上新版后还是发现有歌曲在 MGAideCache"）。
         *
         * @param cachedDocId 上次记住的条目根 docId，可省一次 children 查询；失效会自动重找。
         */
        fun of(context: Context, treeUri: Uri, cachedDocId: String?): SafCacheFs {
            val resolver = context.applicationContext.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val probe = SafCacheFs(resolver, treeUri, treeDocId)
            val rootChildren = probe.childrenOf(probe.entryRootDocId)

            fun findChild(name: String): String? =
                rootChildren.firstOrNull { it.name == name && it.isDir }?.docId

            fun createHidden(): SafCacheFs {
                val created = DocumentsContract.createDocument(
                    resolver,
                    probe.entryRootUri,
                    MIME_DIR,
                    CacheStorage.SAF_FOLDER,
                ) ?: throw IllegalStateException("无法在所选目录下创建 ${CacheStorage.SAF_FOLDER}")
                return SafCacheFs(resolver, treeUri, DocumentsContract.getDocumentId(created))
            }

            // ── 旧版目录 → 隐藏目录的一次性迁移（先于一切短路）──
            val legacyDocId = findChild(CacheStorage.LEGACY_SAF_FOLDER)
            if (legacyDocId != null) {
                val hiddenDocId = findChild(CacheStorage.SAF_FOLDER)
                val newFs = if (hiddenDocId != null) SafCacheFs(resolver, treeUri, hiddenDocId) else createHidden()
                val legacyFs = SafCacheFs(resolver, treeUri, legacyDocId)
                val migrated = runCatching { migrateLegacyInto(resolver, treeUri, legacyFs, newFs) }
                    .onFailure { Log.w(TAG, "旧目录迁移异常：${it.message}") }
                    .getOrDefault(false)
                if (migrated) {
                    // 记住的条目根从旧目录换成隐藏目录，下次启动不再重探
                    CacheStorage.updateActiveDocId(context, newFs.entryDocId)
                    return newFs
                }
                // 迁移有失败：本次继续用旧目录干活（数据完整、不中断缓存），下次启动接着迁
                if (cachedDocId == legacyDocId) return legacyFs
            }

            if (!cachedDocId.isNullOrBlank()) {
                val fs = SafCacheFs(resolver, treeUri, cachedDocId)
                if (fs.exists()) return fs
            }

            // 找已经建过的隐藏目录，没有就建一个
            val existing = findChild(CacheStorage.SAF_FOLDER)
            if (existing != null) return SafCacheFs(resolver, treeUri, existing)
            return createHidden()
        }

        /**
         * 把旧版 MGAideCache 的条目整体迁入隐藏目录：逐条目复制（[copyEntryTo] 含
         * 断点续搬 + 字节数校验），**校验通过才删源条目**；全部迁完才删旧目录本身。
         * 多轮扫描：迁移期间用户还在听歌，新缓存会继续写进旧目录。
         * 任一条目失败 → 保留旧目录与该条目（数据完整），返回 false 待下次启动重试。
         *
         * @return true = 全部迁完且旧目录已删除；false = 有失败，旧目录保留。
         */
        private fun migrateLegacyInto(
            resolver: android.content.ContentResolver,
            treeUri: Uri,
            legacyFs: SafCacheFs,
            newFs: SafCacheFs,
        ): Boolean {
            var allOk = true
            var pass = 0
            while (pass < MAX_LEGACY_MIGRATION_PASSES) {
                val entries = legacyFs.listEntries()
                if (entries.isEmpty()) break
                for (entry in entries) {
                    val reason = legacyFs.copyEntryTo(entry.name, newFs)
                    if (reason == null) {
                        legacyFs.deleteEntry(entry.name)
                    } else {
                        // ⚠️ 复制失败绝不能删源条目（旧实现无视失败原因照删，等于丢缓存）
                        allOk = false
                        Log.w(TAG, "旧目录条目迁移失败（保留待下次重试）：${entry.name.take(8)}…：$reason")
                    }
                }
                pass++
                if (!allOk) break
            }
            if (!allOk) return false
            // 旧目录清空后删除自身
            val deleted = runCatching {
                DocumentsContract.deleteDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, legacyFs.entryDocId),
                )
            }.getOrDefault(false)
            if (!deleted) Log.w(TAG, "旧目录删除失败（不影响使用，可手动删）")
            return true
        }
    }
}

/**
 * 跨后端复制一个条目（搬运用）：逐文件读出来写过去，写完校验字节数。
 * 不删源 —— 删源由搬运器在条目级成功后单独做，避免中途失败丢数据。
 *
 * 三条要点：
 *  - **失败就把目标侧的半成品条目删掉**。用户选的目录里不能留下"搬了一半、又没人认领"的垃圾；
 *    源一直都在，下一轮重来即可。
 *  - **断点续搬**：上次中断已搬完的文件（字节数一致）跳过不重复拷 —— 50MB 的音频不该搬第二遍。
 *  - **认文件只按逻辑名**，不比字面名字：provider 可能给名字补后缀（见 [resolveLogicalName]）。
 *
 * @param onBytes 每读到一块就回调一次增量字节数，供进度条使用。
 * @return null 表示成功；否则是失败原因（会拼给用户看）。
 */
internal fun CacheFs.copyEntryTo(
    name: String,
    target: CacheFs,
    onBytes: (Long) -> Unit = {},
): String? {
    val files = entryFiles(name) ?: return null // 源已不存在 → 视为已搬完
    if (!target.createEntry(name)) return "无法在目标位置创建条目目录"

    fun fail(reason: String): String? {
        runCatching { target.deleteEntry(name) }
        return reason
    }

    val existing = target.entryFiles(name).orEmpty()

    for ((fileName, size) in files) {
        if (size > 0L && existing.logicalSize(fileName) == size) continue // 上次已搬完

        val raw = openInput(name, fileName) ?: return fail("读不到源文件 $fileName")
        val ok = CountingInputStream(raw, onBytes)
            .use { target.writeRaw(name, fileName, it, mimeForFileName(fileName)) }
        if (!ok) return fail("写入 $fileName 失败")

        val written = target.fileSize(name, fileName)
        if (size > 0L && written != size) {
            return fail("$fileName 字节数不一致（源 $size / 目标 $written）")
        }
    }

    // 收尾再验一遍：每个逻辑文件都能在目标侧解析出来。
    // 同时清掉旧的后缀变体：目标侧可能残留上一轮 provider 补后缀的 `lyrics.lrc.txt`（内容已旧），
    // 正片写入成功后必须删掉，否则新旧并存 —— 解析虽偏向全等名，但旧文件永远占着空间还会误导人。
    val copied = target.entryFiles(name) ?: return fail("目标条目不可读")
    for (logical in files.keys) {
        val canonical = copied.resolveLogicalName(logical) ?: return fail("目标条目缺少文件")
        for (stale in copied.keys) {
            if (stale != canonical && stale.startsWith("$logical.")) {
                target.deleteFile(name, stale)
            }
        }
    }
    return null
}

/** 按实际读到的字节回调，用来驱动搬运进度。 */
private class CountingInputStream(
    input: InputStream,
    private val onBytes: (Long) -> Unit,
) : java.io.FilterInputStream(input) {
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val read = super.read(b, off, len)
        if (read > 0) onBytes(read.toLong())
        return read
    }
}

/**
 * 按文件名给个像样的 MIME。SAF `createDocument` 会拿它和 displayName 对齐 ——
 * 给错了，provider 可能按 MIME 给文件名补后缀。
 *
 * ⚠️ `.lrc` **刻意**不给 `text/plain`：它没有注册的 MIME，给文本 MIME 时实测（小米/HyperOS
 * 的文件管理）会把 `lyrics.lrc` 存成 `lyrics.lrc.txt`。给不带扩展名偏好的通用值，落盘名字才干净。
 *（就算被补后缀也不会坏 —— 读的时候按逻辑名解析，见 [resolveLogicalName]。）
 */
internal fun mimeForFileName(fileName: String): String {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "mp3" -> "audio/mpeg"
        "m4a", "mp4", "aac" -> "audio/mp4"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg", "opus" -> "audio/ogg"
        "json" -> "application/json"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }
}
