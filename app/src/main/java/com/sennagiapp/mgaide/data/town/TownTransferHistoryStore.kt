package com.sennagiapp.mgaide.data.town

import com.sennagiapp.mgaide.data.local.PrefsFiles
import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson

/** 一笔已完成的憨币转账记录（网关没有流水接口，只能本地留存）。 */
internal data class TownTransferRecord(
    val orderId: String? = null,
    val recipientId: String = "",
    val recipientName: String? = null,
    val amount: String = "",
    val currency: String = "憨币",
    val reason: String? = null,
    val timestampMs: Long = 0L,
    // true = 收入（收款方在收到 DONE 指令后写入）；缺省 false = 转出
    val incoming: Boolean = false,
    // 对方头像（写入时尽力截取，旧记录为空，展示时再按 UID 补查）
    val avatarUrl: String = "",
    // 这笔交易完成后的本机余额，用于列表里展示「余额 xxx」
    val balanceAfter: String? = null,
) {
    /**
     * 同步去重键（2026-11-14 加进 WebDAV/局域网同步）。
     *
     * 没有本地主键：网关回单号时才写 [orderId]，多数记录只有「时间 + 对方 + 金额」，
     * 所以有单号按单号去重，没有就按这三项合成一个稳定键（同一秒同一笔不会被拆成两条）。
     */
    internal fun dedupeKey(): String {
        val order = orderId?.trim().orEmpty()
        if (order.isNotEmpty()) return "o:$order"
        return "t:$timestampMs|${recipientId.trim()}|${amount.trim()}|$incoming"
    }
}

/**
 * 憨币转账记录本地存储：按本机 UID 分桶，最近的排在最前。
 *
 * 网关只提供余额与单笔转账，没有历史流水查询，所以「近期交易」由双方各自本地记录：
 * 发起方在扣款成功后写转出，收款方在收到蓝牙 DONE 指令后写收入。
 *
 * ## 同步（2026-11-14）
 *
 * 这类记录本质是 append-only 的事件，没有「整份覆盖」的语义（两台设备各自记了不同的笔），
 * 所以同步用**并集去重**而不是时间戳 LWW：远端记录并进来，按 [TownTransferRecord.timestampMs]
 * 倒序保留最近 [MaxRecords] 条。注意 [MaxRecords] 是截断上限 —— 并集后只留最新的 20 笔。
 */
internal object TownTransferHistoryStore {
    private const val MaxRecords = 20
    private const val UpdatedAtSuffix = ":updated_at"

    private val gson = AppJson.gson
    private val listType = object : TypeToken<List<TownTransferRecord>>() {}.type

    fun load(context: Context, uid: String): List<TownTransferRecord> {
        val id = uid.trim()
        if (id.isEmpty()) return emptyList()
        val raw = prefs(context).getString(id, null) ?: return emptyList()
        return runCatching {
            gson.fromJson<List<TownTransferRecord>>(raw, listType) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun append(context: Context, uid: String, record: TownTransferRecord) {
        val id = uid.trim()
        if (id.isEmpty()) return
        val updated = (listOf(record) + load(context, id)).take(MaxRecords)
        runCatching {
            prefs(context).edit().apply {
                putString(id, gson.toJson(updated))
                // 盖戳给同步用（本机最后一次改动时刻）；以记录时间兜底，避免本机时钟回拨
                putLong(id + UpdatedAtSuffix, maxOf(System.currentTimeMillis(), record.timestampMs))
                apply()
            }
        }
    }

    /**
     * 本机这份流水的最后改动时刻。
     *
     * 旧版本写入的记录没有盖戳，用记录里最大的 [TownTransferRecord.timestampMs] 兜底 ——
     * 否则 `0` 会让同步侧误判成「本机没有数据」。
     */
    fun loadUpdatedAt(context: Context, uid: String): Long {
        val id = uid.trim()
        if (id.isEmpty()) return 0L
        val stamped = runCatching { prefs(context).getLong(id + UpdatedAtSuffix, 0L) }.getOrDefault(0L)
        val latestRecord = load(context, id).maxOfOrNull { it.timestampMs } ?: 0L
        return maxOf(stamped, latestRecord)
    }

    /**
     * 同步导入：把远端记录并进本地（并集去重 + 时间倒序 + 截断到 [MaxRecords]）。
     *
     * 返回是否真的改写了本地数据（调用方据此决定要不要通知小镇页刷新）。
     */
    fun mergeRemote(context: Context, uid: String, remote: List<TownTransferRecord>): Boolean {
        val id = uid.trim()
        if (id.isEmpty() || remote.isEmpty()) return false
        val local = load(context, id)
        val merged = mergeRecords(local, remote)
        if (merged == local) return false
        runCatching {
            prefs(context).edit().apply {
                putString(id, gson.toJson(merged))
                putLong(id + UpdatedAtSuffix, System.currentTimeMillis())
                apply()
            }
        }
        return true
    }

    /** 并集去重 + 按时间倒序（稳定排序）+ 截断。同一秒的多笔保持各自原顺序。 */
    fun mergeRecords(
        local: List<TownTransferRecord>,
        remote: List<TownTransferRecord>,
    ): List<TownTransferRecord> {
        val seen = HashSet<String>(local.size + remote.size)
        val union = ArrayList<TownTransferRecord>(local.size + remote.size)
        (local + remote).forEach { record ->
            if (seen.add(record.dedupeKey())) union.add(record)
        }
        return union.sortedByDescending { it.timestampMs }.take(MaxRecords)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PrefsFiles.TownTransferHistory, Context.MODE_PRIVATE)
}
