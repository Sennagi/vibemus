package com.sennagiapp.mgaide.data.local

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.ByteArrayInputStream
import java.io.File

/**
 * 播放缓存的**根位置**。
 *
 * 默认在应用内部存储（`filesDir/song_cache`：卸载即清、不需要任何权限）；
 * 用户也可以在「缓存歌曲管理 → 缓存路径」用系统目录选择器（SAF）指定一个外部目录，
 * 缓存条目就落在该目录下我们自建的 [SAF_FOLDER] 子目录里 —— 不往用户自己的目录里
 * 直接撒一堆 sha256 名字的文件夹。
 *
 * ## 为什么"选中即切换"不成立
 * 换根意味着已有缓存要整体搬过去。所以状态分两层：
 *  - **active**：当前真正在用的根（读写都走它）；
 *  - **pending**：已经选好、但数据还没搬完的目标。
 * 搬运成功才 `commitPending()` 把 active 换成 pending —— 中途失败/被杀，
 * active 仍是旧根，数据完整、播放不受影响，下次启动继续搬。
 *
 * ## 留痕文件不跟着搬
 * `deleted_keys.txt` 是应用自己的状态（用户删过哪些条目），不是缓存内容，
 * 固定放在内部存储的 [defaultRoot] 下，换根不影响它。
 */
object CacheStorage {

    private const val TAG = "MGAideCacheStorage"
    private const val PREFS = "cache_storage"

    private const val KEY_ACTIVE_TREE = "active_tree_uri"
    private const val KEY_ACTIVE_DOC = "active_entry_doc_id"

    private const val KEY_PENDING_KIND = "pending_kind"
    private const val KEY_PENDING_TREE = "pending_tree_uri"
    private const val KEY_PENDING_DOC = "pending_entry_doc_id"

    /** 上次搬运失败的目标签名：同一个目标失败过就不再自动重试，免得每次启动都空搬一遍。 */
    private const val KEY_PENDING_FAILED = "pending_failed_sig"

    internal const val KIND_SAF = "saf"
    internal const val KIND_DEFAULT = "default"

    /** 用户选定目录下真正承载缓存的子目录名。 */
    /**
     * 用户选定目录下真正承载缓存的子目录名（2026-10-24 用户口径：**带英文句号前缀**，
     * 点开头的隐藏目录约定——本地播放器按文件扫描时普遍跳过，不再骚扰用户的其他播放器）。
     * 旧名 [LEGACY_SAF_FOLDER] 的目录由 CacheFs 在启动定位时自动迁入新目录。
     */
    const val SAF_FOLDER = ".MGAideCache"

    /** 旧版缓存子目录名（不带点）：启动时若存在则整体迁移到新目录后删除。 */
    const val LEGACY_SAF_FOLDER = "MGAideCache"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 默认根（应用内部存储）。留痕文件也固定在这里，不随根搬走。 */
    fun defaultRoot(context: Context): File = File(context.applicationContext.filesDir, "song_cache")

    // ── 当前根 ──────────────────────────────────────────────────────────────

    fun activeTreeUri(context: Context): Uri? =
        prefs(context).getString(KEY_ACTIVE_TREE, null)
            ?.takeIf { it.isNotBlank() }
            ?.let(Uri::parse)

    fun activeEntryDocId(context: Context): String? =
        prefs(context).getString(KEY_ACTIVE_DOC, null)?.takeIf { it.isNotBlank() }

    /** 是否已经改过路径（= 当前根是 SAF 目录）。 */
    fun hasSelection(context: Context): Boolean = activeTreeUri(context) != null

    /** 当前根的展示路径；默认根返回 null（UI 显示"默认"）。 */
    fun activeDisplayPath(context: Context): String? {
        val tree = activeTreeUri(context) ?: return null
        return resolveDisplayPath(tree, activeEntryDocId(context)) ?: tree.toString()
    }

    // ── 待搬运目标 ──────────────────────────────────────────────────────────

    fun pendingKind(context: Context): String? =
        prefs(context).getString(KEY_PENDING_KIND, null)?.takeIf { it.isNotBlank() }

    fun pendingTreeUri(context: Context): Uri? =
        prefs(context).getString(KEY_PENDING_TREE, null)
            ?.takeIf { it.isNotBlank() }
            ?.let(Uri::parse)

    fun pendingEntryDocId(context: Context): String? =
        prefs(context).getString(KEY_PENDING_DOC, null)?.takeIf { it.isNotBlank() }

    /** 搬运目标位置的展示路径：SAF 目标给路径，回默认给 null。 */
    fun pendingDisplayPath(context: Context): String? {
        if (pendingKind(context) != KIND_SAF) return null
        val tree = pendingTreeUri(context) ?: return null
        return resolveDisplayPath(tree, pendingEntryDocId(context)) ?: tree.toString()
    }

    fun markPendingSaf(context: Context, treeUri: Uri, entryDocId: String?) {
        prefs(context).edit()
            .putString(KEY_PENDING_KIND, KIND_SAF)
            .putString(KEY_PENDING_TREE, treeUri.toString())
            .putString(KEY_PENDING_DOC, entryDocId)
            .remove(KEY_PENDING_FAILED) // 新目标，之前那次的失败记录作废
            .apply()
    }

    fun markPendingDefault(context: Context) {
        prefs(context).edit()
            .putString(KEY_PENDING_KIND, KIND_DEFAULT)
            .remove(KEY_PENDING_TREE)
            .remove(KEY_PENDING_DOC)
            .remove(KEY_PENDING_FAILED)
            .apply()
    }

    /** 当前待搬运目标的签名（哪种根 + 具体位置）。 */
    fun pendingSignature(context: Context): String? {
        val kind = pendingKind(context) ?: return null
        val p = prefs(context)
        return "$kind|${p.getString(KEY_PENDING_TREE, null)}|${p.getString(KEY_PENDING_DOC, null)}"
    }

    /** 这个目标上次已经失败过（同一个目标不重复自动重试）。 */
    fun pendingAlreadyFailed(context: Context): Boolean {
        val sig = pendingSignature(context) ?: return false
        return prefs(context).getString(KEY_PENDING_FAILED, null) == sig
    }

    fun markPendingFailed(context: Context) {
        val sig = pendingSignature(context) ?: return
        prefs(context).edit().putString(KEY_PENDING_FAILED, sig).apply()
    }

    fun clearPendingFailed(context: Context) {
        prefs(context).edit().remove(KEY_PENDING_FAILED).apply()
    }

    /** 搬运成功后调用：pending 转正为 active，并清空 pending。 */
    fun commitPending(context: Context) {
        val kind = pendingKind(context)
        val editor = prefs(context).edit()
        when (kind) {
            KIND_SAF -> editor
                .putString(KEY_ACTIVE_TREE, prefs(context).getString(KEY_PENDING_TREE, null))
                .putString(KEY_ACTIVE_DOC, prefs(context).getString(KEY_PENDING_DOC, null))

            else -> editor
                .remove(KEY_ACTIVE_TREE)
                .remove(KEY_ACTIVE_DOC)
        }
        editor
            .remove(KEY_PENDING_KIND)
            .remove(KEY_PENDING_TREE)
            .remove(KEY_PENDING_DOC)
            .remove(KEY_PENDING_FAILED)
            .apply()
    }

    /** 放弃待搬运目标（不动 active）。 */
    fun clearPending(context: Context) {
        prefs(context).edit()
            .remove(KEY_PENDING_KIND)
            .remove(KEY_PENDING_TREE)
            .remove(KEY_PENDING_DOC)
            .remove(KEY_PENDING_FAILED)
            .apply()
    }

    /**
     * 迁移后更新记住的条目根 docId（旧版 MGAideCache → 隐藏目录）。
     * 不更新的话下次启动 [currentFs] 会拿着旧 docId（还活着）直接命中，
     * 探测/迁移逻辑永远走不到 —— 这正是"升级后歌曲还留在 MGAideCache"的根因。
     */
    internal fun updateActiveDocId(context: Context, docId: String) {
        prefs(context).edit().putString(KEY_ACTIVE_DOC, docId).apply()
    }

    fun releasePermission(context: Context, treeUri: Uri) {
        runCatching {
            context.applicationContext.contentResolver.releasePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    // ── 后端 ────────────────────────────────────────────────────────────────

    private data class Memo(val signal: String, val fs: CacheFs)

    /**
     * 当前根后端的记忆化。
     *
     * ⚠️ 不是优化而是**必须**：`currentFs` 的调用点是"逐首歌"的（播放列表构建时逐条问
     * `hasAudio`、列表逐行取封面），而 SAF 后端每次构建至少要打一次 provider 查询。
     * 失效条件直接绑在活跃根的偏好值上 —— 换根（commitPending / 退回默认）会改这两个键，
     * signal 一变自然重建，不需要额外的失效通知。
     */
    @Volatile private var memo: Memo? = null

    /**
     * 当前活跃根的后端。
     *
     * ⚠️ SAF 根**暂时不可用**（SD 卡拔出 / 目录暂时看不见）时**不再退回默认根、不清配置**：
     * 退回意味着缓存继续写进内部存储，用户选的路径形同虚设。这里改为返回一个"够不着"的
     * SAF 后端，读写自然失败 = **停止缓存**，等介质插回来路径自动恢复；页面上路径标红提示。
     * SD 卡插拔随时可能翻转，所以失败分支**不写记忆化** —— 每次调用都重探，卡回来的
     * 下一次调用就能拿到健康后端。
     */
    internal fun currentFs(context: Context): CacheFs {
        val p = prefs(context)
        val signal = "${p.getString(KEY_ACTIVE_TREE, null)}|${p.getString(KEY_ACTIVE_DOC, null)}"

        val tree = activeTreeUri(context)
        if (tree == null) {
            val fs = FileCacheFs(defaultRoot(context))
            memo = Memo(signal, fs)
            return fs
        }

        memo?.takeIf { it.signal == signal }?.let { return it.fs }
        return runCatching { SafCacheFs.of(context, tree, activeEntryDocId(context)) }
            .getOrElse { e ->
                Log.w(TAG, "SAF 根不可用，暂停缓存读写（保留配置）：${e.message}")
                SafCacheFs.raw(context, tree, activeEntryDocId(context))
            }
    }

    /**
     * 已配置的 SAF 路径当前是否不可用（SD 卡未插入 / 目录被删 / 撤权）。
     * 没配置过（默认路径）恒为 false。给 UI 标红用；带一次 provider 探测，只在 IO 侧调。
     */
    fun activeMissing(context: Context): Boolean {
        val tree = activeTreeUri(context) ?: return false
        return runCatching {
            val fs = SafCacheFs.of(context.applicationContext, tree, activeEntryDocId(context))
            !fs.exists()
        }.getOrDefault(true)
    }

    /** 待搬运目标的后端；没有待搬运目标时返回 null。 */
    internal fun pendingFs(context: Context): CacheFs? = when (pendingKind(context)) {
        null -> null
        KIND_DEFAULT -> FileCacheFs(defaultRoot(context))
        else -> {
            val tree = pendingTreeUri(context) ?: return null
            runCatching { SafCacheFs.of(context, tree, pendingEntryDocId(context)) }.getOrNull()
        }
    }

    // ── 选定前的可用性校验 ──────────────────────────────────────────────────

    sealed interface SelectResult {
        /** 就是当前根，无需搬运。 */
        data class Ready(val displayPath: String) : SelectResult

        /** 已记下目标，需要搬运。 */
        data class NeedMigration(val displayPath: String) : SelectResult

        /** 该位置不可用（不可写 / 改名 / 回读不一致），原因给用户看。 */
        data class Unsupported(val reason: String) : SelectResult
    }

    /**
     * 校验并选定一个 SAF 目录。会先建好 [SAF_FOLDER] 子目录，再跑一轮读写探针。
     *
     * 探针走的是**生产同款写法**（`writeRaw` + `writeText`，MIME 也从 [mimeForFileName] 取），
     * 验四件事，缺一不可：
     *  ① 二进制文件能写进去并原样读回（搬运走的就是它）；
     *  ② 文本文件同样能写能读（meta.json / lyrics.lrc 走的是 `writeText`）；
     *  ③ **写进去的文件还能按逻辑名找回来** —— provider 允许补后缀（`probe.lrc` →
     *     `probe.lrc.txt`），但不能换成我们解析不出来的名字，那等于写了个黑洞；
     *     ⚠️ 2026-09-22 事故：老探针只测了 `probe.img` + `application/octet-stream`（provider 没动它），
     *     而真实写入用的是 `text/plain` 的 `lyrics.lrc` —— 被补成 `lyrics.lrc.txt` 后读不回来，
     *     搬运当场失败。**探针必须覆盖真实的写入路径**，否则它验的是一个不存在的问题。
     *  ④ 支持 rename（音频的 `.tmp` → 正式名靠它，"扫到的音频一定是完整的"这个前提在它身上）。
     */
    fun selectSaf(context: Context, treeUri: Uri): SelectResult {
        val app = context.applicationContext
        val fs = runCatching { SafCacheFs.of(app, treeUri, null) }
            .getOrElse { return SelectResult.Unsupported("无法在该位置创建 ${SAF_FOLDER} 目录") }

        probe(app, fs)?.let { return SelectResult.Unsupported(it) }

        val docId = (fs as? SafCacheFs)?.entryDocId
        val displayPath = resolveDisplayPath(treeUri, docId) ?: treeUri.toString()

        if (activeTreeUri(app) == treeUri && docId != null && activeEntryDocId(app) == docId) {
            clearPending(app)
            return SelectResult.Ready(displayPath)
        }
        markPendingSaf(app, treeUri, docId)
        return SelectResult.NeedMigration(displayPath)
    }

    internal fun probe(context: Context, fs: CacheFs): String? {
        val probeEntry = ".probe"
        val payload = "probe".toByteArray(Charsets.UTF_8)
        val binaryName = "probe.img"
        val textName = "probe.lrc"
        return try {
            fs.deleteEntry(probeEntry)

            if (!fs.writeRaw(probeEntry, binaryName, ByteArrayInputStream(payload), mimeForFileName(binaryName))) {
                return "该位置不可写"
            }
            if (fs.readText(probeEntry, binaryName) != "probe") return "该位置写入后回读不一致"

            if (!fs.writeText(probeEntry, textName, "probe")) return "该位置无法写入文本文件"
            if (fs.readText(probeEntry, textName) != "probe") return "该位置写入文本后回读不一致"

            val names = fs.entryFiles(probeEntry).orEmpty()
            listOf(binaryName, textName).forEach { logical ->
                if (names.resolveLogicalName(logical) == null) {
                    val actual = names.keys.firstOrNull().orEmpty()
                    return "该位置会改写文件名（$logical → $actual），暂不支持"
                }
            }

            if (!fs.writeAtomically(probeEntry, "probe2.img", ByteArrayInputStream(payload), "application/octet-stream")) {
                return "该位置不支持重命名，无法原子写入"
            }
            null
        } finally {
            runCatching { fs.deleteEntry(probeEntry) }
        }
    }

    // ── 展示路径 ────────────────────────────────────────────────────────────

    fun resolveDisplayPath(treeUri: Uri, entryRootDocId: String?): String? {
        val docId = entryRootDocId?.takeIf { it.isNotBlank() }
            ?: DocumentsContract.getTreeDocumentId(treeUri)
        return resolveDisplayPathFromDocId(docId)
    }

    /**
     * 把 SAF 的 documentId 还原成人类可读的文件系统路径。
     *
     * documentId 的形状由 provider 决定，外部存储（ExternalStorageProvider）的约定是
     * `<volume>:<相对路径>`，例如 `primary:Music/Cache`、`1A2B-3C4D:MGAideCache`，
     * 另外还有 `raw:<绝对路径>` 形式。解析不出来（云盘之类）返回 null，由调用方退回显示 URI。
     */
    internal fun resolveDisplayPathFromDocId(docId: String?): String? {
        val text = docId?.takeIf { it.isNotBlank() } ?: return null
        val colon = text.indexOf(':')
        if (colon <= 0) return text.takeIf { it.startsWith("/") }
        val volume = text.substring(0, colon)
        val rest = text.substring(colon + 1)
        val base = when {
            volume.equals("primary", ignoreCase = true) -> "/storage/emulated/0"
            volume.equals("raw", ignoreCase = true) -> return rest.takeIf { it.isNotBlank() }
            // 可移动存储的卷号形如 `1A2B-3C4D`（4+1+4 = 9 位）
            volume.length == 9 && volume[4] == '-' -> "/storage/$volume"
            else -> return null
        }
        return if (rest.isBlank()) base else "$base/$rest"
    }
}
