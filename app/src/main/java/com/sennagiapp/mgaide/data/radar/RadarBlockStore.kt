package com.sennagiapp.mgaide.data.radar

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 雷达屏蔽用户（双向）：
 * - 本机屏蔽：被屏蔽的 uid 不进入本机的附近列表 / 私聊列表 / 记录页 / 发现通知 / 捕获记录，
 *   同时拒绝其发来的私聊消息；本机每轮雷达把「已屏蔽你」单播告知对端（[RadarUdpChannel.sendBlockNotice]），
 *   对端收到后同样不再展示本机 —— 这才构成真正的双向不可见。
 * - 对端屏蔽：对端告知本机「已屏蔽你」的 uid（[notePeerBlockedMe]），本机同步隐藏对方。
 *
 * 本机名单持久化于 radar_prefs 的 blocked_radar_users（JSON 数组）；
 * 对端屏蔽名单只存在于运行期（对端每轮雷达重发通知，超时即失效），不落盘。
 */
object RadarBlockStore {

    private const val KEY = "blocked_radar_users"

    /** 对端屏蔽通知的存活时长：对端每轮雷达（约 3s）都会重发，超过该时长视为通知失效 */
    private const val PEER_BLOCK_TTL_MS = 20_000L

    /**
     * BLE 扫描响应里能塞下的屏蔽指纹条数。
     * 扫描响应数据区约 27 字节，每条指纹 4 字符 + 逗号 → 5 条刚好 24 字节。
     * 取名单**末尾**（最近屏蔽的）若干条：刚拉黑的人最可能就在旁边。
     */
    private const val MAX_BLE_TOKENS = 5

    /** 指纹字符表：62 个字母数字，天然不含广播分隔符 '|' 和 ',' */
    private const val TOKEN_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    /**
     * 空名单哨兵。必须**始终**广播 a010 服务数据（哪怕名单为空），否则对端无法区分：
     *   - 「对方正在广播且名单里没有我」= 已解除屏蔽 → 可以立刻恢复显示
     *   - 「对方压根没广播 a010」= 旧版本 / 不在范围 → 只能靠 TTL 兜底
     * 少了这个哨兵，解除屏蔽就只能等 20 秒 TTL 过期，这是"关了开关对方界面一直不变"的根因之一。
     */
    const val BLE_EMPTY_SENTINEL = "-"

    /** 内存镜像：屏蔽名单页 / 雷达设置入口摘要订阅它，屏蔽或解除后实时刷新 */
    private val _blocked = MutableStateFlow<Set<String>>(emptySet())
    val blocked: StateFlow<Set<String>> = _blocked

    /** 对端屏蔽了本机的 uid 集合（运行期从局域网通知学到） */
    private val _blockedByPeers = MutableStateFlow<Set<String>>(emptySet())
    val blockedByPeers: StateFlow<Set<String>> = _blockedByPeers

    // 对端屏蔽通知的最近一次到达时间（uid -> 时间戳），用于超时清除
    private val peerBlockSeenAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

    // 首次访问时把磁盘名单载入内存镜像：isBlocked 会被 BLE 扫描结果高频调用，
    // 不能每次都读盘 + 反序列化
    @Volatile private var mirrorLoaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("radar_prefs", Context.MODE_PRIVATE)

    private fun ensureMirror(context: Context) {
        if (mirrorLoaded) return
        mirrorLoaded = true
        load(context)
    }

    fun load(context: Context): Set<String> {
        val set = runCatching {
            val raw = prefs(context).getString(KEY, null) ?: return@runCatching emptySet()
            val type = object : com.google.gson.reflect.TypeToken<Set<String>>() {}.type
            AppJson.gson.fromJson<Set<String>>(raw, type).orEmpty()
        }.getOrDefault(emptySet())
        mirrorLoaded = true
        _blocked.value = set
        return set
    }

    fun save(context: Context, blocked: Set<String>) {
        prefs(context).edit().putString(KEY, AppJson.gson.toJson(blocked)).apply()
        mirrorLoaded = true
        _blocked.value = blocked
    }

    /** 本机屏蔽名单快照（内存镜像，无磁盘 IO） */
    fun snapshot(context: Context): Set<String> {
        ensureMirror(context)
        return _blocked.value
    }

    fun isBlocked(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        ensureMirror(context)
        return uid in _blocked.value
    }

    /** 对端是否屏蔽了本机（对方主动拉黑，本机同步不可见） */
    fun isBlockedByPeer(uid: String): Boolean {
        if (uid.isBlank()) return false
        prunePeerBlocks()
        return uid in _blockedByPeers.value
    }

    /** 综合判定：本机屏蔽或对端屏蔽，任一成立即视为「互相不可见」 */
    fun isHidden(context: Context, uid: String): Boolean =
        uid.isNotBlank() && (isBlocked(context, uid) || isBlockedByPeer(uid))

    /** 收到对端的「已屏蔽你」通知：记录到达时间并刷新集合 */
    fun notePeerBlockedMe(peerUid: String) {
        if (peerUid.isBlank()) return
        peerBlockSeenAt[peerUid] = System.currentTimeMillis()
        prunePeerBlocks()
    }

    /**
     * 收到对端的「已解除屏蔽」通知（BLE 广播里指纹消失 / 局域网 UNBLOCK 单播）：
     * 立刻恢复对方可见，不必等 TTL 过期。
     */
    fun clearPeerBlock(peerUid: String) {
        if (peerUid.isBlank()) return
        if (peerBlockSeenAt.remove(peerUid) != null) prunePeerBlocks()
    }

    /** 清理超时未复现的对端屏蔽通知，并同步 StateFlow */
    private fun prunePeerBlocks() {
        val now = System.currentTimeMillis()
        peerBlockSeenAt.entries.removeAll { now - it.value > PEER_BLOCK_TTL_MS }
        val next = peerBlockSeenAt.keys.toSet()
        if (next != _blockedByPeers.value) _blockedByPeers.value = next
    }

    /** 雷达停止时清空对端屏蔽集合（下次启动重新学习） */
    fun clearPeerBlocks() {
        peerBlockSeenAt.clear()
        if (_blockedByPeers.value.isNotEmpty()) _blockedByPeers.value = emptySet()
    }

    /**
     * uid → 4 字符指纹（62^4 ≈ 1470 万种取值，附近设备量级下碰撞可忽略）。
     *
     * 为什么用指纹而不是明文 uid：BLE 广播是**公开**的，任何设备都能扫到。
     * 明文等于当众广播"我屏蔽了谁"；指纹只有持有该 uid 的人才能认出自己，
     * 第三人要反查必须先枚举出对方 uid，隐私上安全得多。
     */
    fun uidToken(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }
        if (clean.isEmpty()) return ""
        // FNV-1a 32bit（Int 溢出按位回绕，正是 FNV 需要的语义）
        var h = -0x7ee3623b // offset basis 0x811C9DC5
        for (c in clean) {
            h = h xor c.code
            h *= 0x01000193 // prime 16777619
        }
        var x = h.toLong() and 0xFFFFFFFFL
        val sb = StringBuilder(4)
        repeat(4) {
            sb.append(TOKEN_ALPHABET[(x % 62).toInt()])
            x /= 62
        }
        return sb.toString()
    }

    /**
     * 需要放进 BLE 扫描响应的屏蔽指纹串（逗号分隔）；名单为空返回哨兵 [BLE_EMPTY_SENTINEL]。
     * 永远非空 —— 见哨兵注释：对端要靠"收到但没我"来判定解除。
     */
    fun bleBlockTokens(context: Context): String {
        val list = snapshot(context).toList()
        val tokens = list.takeLast(MAX_BLE_TOKENS).map { uidToken(it) }.filter { it.isNotEmpty() }
        return if (tokens.isEmpty()) BLE_EMPTY_SENTINEL else tokens.joinToString(",")
    }

    /** 屏蔽用户（幂等），返回更新后的集合 */
    fun block(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return load(context)
        val next = load(context) + uid
        save(context, next)
        return next
    }

    /** 取消屏蔽（幂等），返回更新后的集合 */
    fun unblock(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return load(context)
        val next = load(context) - uid
        save(context, next)
        return next
    }
}
