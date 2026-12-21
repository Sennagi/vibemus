package com.sennagiapp.mgaide.data.sync

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 设备名册（2026-11-14 用户需求：年度总结要显示设备名）。
 *
 * 为什么需要单独一张表：听歌事件里只存采集设备 **id**
 * （[com.sennagiapp.mgaide.data.history.PlayEventStore.deviceId]，采集时写一次、之后永不改写），
 * 名字不随事件走 —— 否则用户改一次设备名，要么历史全量重写，要么榜上永远显示旧名。
 * 所以维护一张 `id → (名字, 类型)` 的映射：各端同步载荷里带到就登记，读侧按 id 查名字。
 *
 * 名字来源：局域网/云端载荷顶层的 `device`（对端推送方身份）、WebDAV 信封头 `dev`、
 * 本机 [DeviceIdentity]。同一 id 后到的名字（用户改名后同步）直接覆盖 ——
 * 设备榜显示"这台设备现在叫什么"。
 *
 * 存储放在**独立 prefs**（`mgaide_device_directory`，登出不清）：与 [DeviceIdentity] 同口径，
 * 这是"这台机器见过哪些设备"，不是某个账号的数据；清掉会让年度总结里的旧设备重新变得不可读。
 */
object DeviceDirectory {

    private const val PrefsName = "mgaide_device_directory"
    private const val KeyEntries = "entries_json"
    /** 名册上限：设备数量本来就少，挡住异常载荷把 prefs 写爆 */
    private const val MAX_ENTRIES = 64

    private val gson = AppJson.gson
    private val lock = Any()

    data class Entry(
        val id: String,
        val name: String = "",
        val kind: String = "",
        /** 最近一次见到这台设备的时间（本机时间，仅用于排序/排查） */
        val seenAt: Long = 0L,
        /**
         * 这个名字的**来源时间**（2026-12-06）：同步文件里那份载荷何时写的。
         *
         * 为什么需要它：设备改名后，云端会同时存在这台机器的**新旧两份文件**
         * （同一 `devId`，旧文件头写旧名、新文件头写新名）。同步时逐份 record，
         * 谁后到谁覆盖 —— 目录顺序一变，榜上名字就在新旧之间来回翻转。
         * 真机实例：同一 UUID 的文件里，一份头写 `Xiaomi 15`、一份写 `Xiaomi 18 Pro`，
         * 平板显示前者、手机显示后者。
         *
         * 有了时间就能只认**最新的那份**：名字跟着设备走，不跟着文件到达顺序走。
         * 0 = 老数据没有来源时间（那时只能按到达顺序覆盖，保留旧行为）。
         */
        val nameAt: Long = 0L,
    )

    /**
     * 登记一台设备。名字/类型传空不覆盖已有值（旧载荷只给 id 时别把好名字擦掉）。
     * [context] 为 null 时静默忽略（解析侧可能没有 Context）。
     *
     * @param sourceAt 这份载荷的写入时间（WebDAV 用文件 lastModified；局域网用对端上报）。
     *   传 0 = 未知，此时按到达顺序覆盖（老行为）。
     */
    fun record(
        context: Context?,
        id: String?,
        name: String?,
        kind: String?,
        sourceAt: Long = 0L,
    ) {
        val ctx = context?.applicationContext ?: return
        val key = id?.trim().orEmpty()
        if (key.isBlank()) return
        val safeName = name?.trim().orEmpty()
        val safeKind = kind?.trim().orEmpty()
        val entries = load(ctx).toMutableMap()
        val prev = entries[key]
        if (prev != null && safeName.isBlank() && safeKind.isBlank()) {
            // 只有 id：刷新一次时间就够了，不值得写盘
            if (System.currentTimeMillis() - prev.seenAt < 60_000L) return
        }
        entries[key] = mergeEntry(
            prev = prev,
            id = key,
            name = safeName,
            kind = safeKind,
            sourceAt = sourceAt,
            now = System.currentTimeMillis(),
        )
        save(ctx, entries)
    }

    /**
     * 名册合并的纯规则（可单测）：
     * - 同一台设备的**旧文件**比名册里记的更旧 → 只刷 seenAt，不改名字/类型；
     * - 名字没变 → 保留原 nameAt（不往前推）；
     * - 名字变了 → nameAt 取这次来源时间。
     */
    internal fun mergeEntry(
        prev: Entry?,
        id: String,
        name: String,
        kind: String,
        sourceAt: Long,
        now: Long,
    ): Entry {
        // 旧文件不能拿它的（旧）名字覆盖新名字：只更新 seenAt（这台设备还在）
        val stale = prev != null &&
            sourceAt > 0L &&
            prev.nameAt > 0L &&
            sourceAt < prev.nameAt
        if (stale) return prev.copy(seenAt = now)
        return Entry(
            id = id,
            name = name.ifBlank { prev?.name.orEmpty() },
            kind = kind.ifBlank { prev?.kind.orEmpty() },
            seenAt = now,
            nameAt = when {
                name.isBlank() -> prev?.nameAt ?: 0L
                prev == null || prev.name != name -> sourceAt
                else -> prev.nameAt
            },
        )
    }

    /** 按 id 查名字；没有记录或名字为空（只见过 id）返回 null，调用方自备兜底文案 */
    fun nameOf(context: Context?, id: String?): String? {
        val key = id?.trim().orEmpty()
        if (key.isBlank()) return null
        return load(context?.applicationContext ?: return null)[key]?.name?.takeIf { it.isNotBlank() }
    }

    /** 按 id 查设备类型（phone/tablet/watch/desktop/other），未知返回 null */
    fun kindOf(context: Context?, id: String?): String? {
        val key = id?.trim().orEmpty()
        if (key.isBlank()) return null
        return load(context?.applicationContext ?: return null)[key]?.kind?.takeIf { it.isNotBlank() }
    }

    /** 全部设备（按最近见到时间降序） */
    fun all(context: Context?): List<Entry> {
        val ctx = context?.applicationContext ?: return emptyList()
        return load(ctx).values.sortedByDescending { it.seenAt }
    }

    private fun load(context: Context): Map<String, Entry> {
        val raw = runCatching {
            context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
                .getString(KeyEntries, null)
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, Entry>>() {}.type
            val parsed: Map<String, Entry>? = gson.fromJson(raw, type)
            parsed.orEmpty().filterKeys { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    private fun save(context: Context, entries: MutableMap<String, Entry>) {
        synchronized(lock) {
            val trimmed = if (entries.size <= MAX_ENTRIES) {
                entries
            } else {
                entries.entries
                    .sortedByDescending { it.value.seenAt }
                    .take(MAX_ENTRIES)
                    .associateTo(LinkedHashMap()) { it.key to it.value }
            }
            runCatching {
                context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KeyEntries, gson.toJson(trimmed))
                    .apply()
            }
        }
    }
}
