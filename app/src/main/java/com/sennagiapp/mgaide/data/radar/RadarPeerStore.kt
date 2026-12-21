package com.sennagiapp.mgaide.data.radar

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 雷达对端档案缓存：uid → 昵称/头像，落盘持久化。
 * 聊天记录本身只含文本昵称、不含头像，对方离线后若仅靠消息推导会丢失昵称
 * （只发未收时无从得知）且永远没有头像；此处在发现用户、拉取到服务器资料、
 * 收到私信时增量 upsert，私聊历史会话据此渲染离线对方。
 */
data class RadarPeerProfile(
    val uid: String,
    val name: String = "",
    val avatarUrl: String = "",
    val updatedAt: Long = 0L,
    val remark: String? = null  // 用户设置的备注：显示优先级高于 name，消息 upsert 不会覆盖
)

object RadarPeerStore {

    private const val FILE = "radar_peer_profiles.json"
    private val gson = AppJson.gson

    // 响应式档案表：备注保存后所有观察者（附近/私聊/记录列表、聊天标题）实时刷新
    private val _profiles = kotlinx.coroutines.flow.MutableStateFlow<Map<String, RadarPeerProfile>>(emptyMap())
    val profiles: kotlinx.coroutines.flow.StateFlow<Map<String, RadarPeerProfile>> = _profiles
    @Volatile private var loaded = false

    private fun file(context: Context) =
        java.io.File(context.applicationContext.filesDir, FILE)

    /** 首次访问时从磁盘加载（幂等） */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            _profiles.value = loadFromDisk(context)
            loaded = true
        }
    }

    private fun loadFromDisk(context: Context): Map<String, RadarPeerProfile> = runCatching {
        val f = file(context)
        if (!f.exists()) return emptyMap()
        val type = object : TypeToken<Map<String, RadarPeerProfile>>() {}.type
        gson.fromJson<Map<String, RadarPeerProfile>>(f.readText(), type).orEmpty()
    }.getOrDefault(emptyMap())

    /** 兼容旧调用：返回当前档案快照 */
    fun load(context: Context): Map<String, RadarPeerProfile> {
        ensureLoaded(context)
        return _profiles.value
    }

    private fun persist(context: Context, profiles: Map<String, RadarPeerProfile>) {
        runCatching { file(context).writeText(gson.toJson(profiles)) }
    }

    /** 增量更新昵称/头像（传 null/空白表示保持原值）；无变化不落盘 */
    /** 移除指定对端档案（清除对话数据时使用） */
    fun remove(context: Context, uid: String) {
        ensureLoaded(context)
        val next = _profiles.value - uid
        _profiles.value = next
        persist(context, next)
    }

    /** 清空全部对端档案（退出账号换登录时防止雷达页数据叠加） */
    fun clearAll(context: Context) {
        ensureLoaded(context)
        _profiles.value = emptyMap()
        persist(context, emptyMap())
    }

    /**
     * 增量更新昵称/头像（传 null/空白表示保持原值）；不触碰 remark。
     * 即使昵称与头像都没解析出来（蓝牙发现只带 UID）也要建档：档案 key 集合同时是
     * 「雷达发现过的毛怪」名单，年度总结人数据此统计，不能因缺头像/名字漏人。
     */
    fun upsert(context: Context, uid: String, name: String?, avatarUrl: String?) {
        if (uid.isBlank()) return
        ensureLoaded(context)
        val profiles = _profiles.value.toMutableMap()
        val old = profiles[uid]
        val nextName = name?.takeIf { it.isNotBlank() } ?: old?.name.orEmpty()
        val nextAvatar = avatarUrl?.takeIf { it.isNotBlank() } ?: old?.avatarUrl.orEmpty()
        if (old != null && old.name == nextName && old.avatarUrl == nextAvatar) return
        profiles[uid] = RadarPeerProfile(
            uid = uid,
            name = nextName,
            avatarUrl = nextAvatar,
            updatedAt = System.currentTimeMillis(),
            remark = old?.remark
        )
        _profiles.value = profiles
        persist(context, profiles)
    }

    /** 设置备注（独立于昵称：消息/广播更新 name 不会覆盖 remark），实时生效 */
    fun setRemark(context: Context, uid: String, remark: String) {
        if (uid.isBlank()) return
        ensureLoaded(context)
        val profiles = _profiles.value.toMutableMap()
        val old = profiles[uid]
        if (old != null && old.remark == remark) return
        profiles[uid] = RadarPeerProfile(
            uid = uid,
            name = old?.name.orEmpty(),
            avatarUrl = old?.avatarUrl.orEmpty(),
            updatedAt = System.currentTimeMillis(),
            remark = remark
        )
        _profiles.value = profiles
        persist(context, profiles)
        // 备注落盘即盖戳：云同步按「逐条最后写入胜出」合并，没有戳就无法判断谁更新
        bumpRemarkTs(context, uid, System.currentTimeMillis())
    }

    // ── 备注云同步（2026-12-08 用户「雷达页的私聊右上角的设置里面有个备注，有没有做
    // 云同步处理的，没有的话请帮我做上」）──
    //
    // 备注原先只落在 radar_peer_profiles.json，换机/重装就没了。它属于**用户手写**的
    // 数据（不像 name/avatarUrl 是服务器下发的），必须跟着账号走。
    //
    // 时间戳单独存一份 uid → 写入时刻，而不是复用 RadarPeerProfile.updatedAt：
    // 后者被 upsert（昵称/头像更新）和 setRemark 共用，拿它判断「备注谁更新」会被
    // 一次无关的昵称刷新污染 —— 明明是别的设备改了备注，本机收个广播把 updatedAt
    // 推到最新，就再也不会采纳远端的备注了。

    private const val REMARK_TS_FILE = "radar_peer_remark_ts.json"

    private fun remarkTsFile(context: Context) =
        java.io.File(context.applicationContext.filesDir, REMARK_TS_FILE)

    private fun loadRemarkTs(context: Context): MutableMap<String, Long> = runCatching {
        val f = remarkTsFile(context)
        if (!f.exists()) return mutableMapOf()
        val type = object : TypeToken<Map<String, Long>>() {}.type
        gson.fromJson<Map<String, Long>>(f.readText(), type).orEmpty().toMutableMap()
    }.getOrDefault(mutableMapOf())

    private fun persistRemarkTs(context: Context, map: Map<String, Long>) {
        runCatching { remarkTsFile(context).writeText(gson.toJson(map)) }
    }

    private fun bumpRemarkTs(context: Context, uid: String, ts: Long) {
        val map = loadRemarkTs(context)
        map[uid] = ts
        persistRemarkTs(context, map)
    }

    /**
     * 导出可同步的备注：uid → 备注文本 + 逐条时间戳。
     * 空备注（用户清空过）也要带上 —— 清空是一次真实的编辑，必须能同步出去，
     * 所以这里不过滤空字符串，靠时间戳决定谁赢。
     */
    fun exportRemarksForSync(context: Context): Pair<Map<String, String>, Map<String, Long>> {
        ensureLoaded(context)
        val ts = loadRemarkTs(context)
        val out = LinkedHashMap<String, String>()
        val outTs = LinkedHashMap<String, Long>()
        _profiles.value.forEach { (uid, p) ->
            val r = p.remark ?: return@forEach
            out[uid] = r
            outTs[uid] = ts[uid] ?: 0L
        }
        return out to outTs
    }

    /**
     * 合并远端备注：按 uid 逐条比较时间戳，远端**严格更新**才采纳。
     *
     * 返回是否真的写了本地数据（调用方据此决定要不要刷新 UI）。
     * 空字符串是合法值（表示对端清空了备注），会照实写入。
     */
    fun mergeRemarksFromSync(
        context: Context,
        remote: Map<String, String>?,
        remoteTs: Map<String, Long>?,
    ): Boolean {
        if (remote.isNullOrEmpty()) return false
        ensureLoaded(context)
        val localTs = loadRemarkTs(context)
        val profiles = _profiles.value.toMutableMap()
        var changed = false
        remote.forEach { (uid, remark) ->
            if (uid.isBlank()) return@forEach
            val rTs = remoteTs?.get(uid) ?: 0L
            if (rTs <= (localTs[uid] ?: 0L)) return@forEach
            val old = profiles[uid]
            val current = old?.remark ?: ""
            if (current != remark) {
                profiles[uid] = RadarPeerProfile(
                    uid = uid,
                    name = old?.name.orEmpty(),
                    avatarUrl = old?.avatarUrl.orEmpty(),
                    updatedAt = old?.updatedAt ?: 0L,
                    remark = remark,
                )
                changed = true
            }
            localTs[uid] = rTs
        }
        if (changed) {
            _profiles.value = profiles
            persist(context, profiles)
        }
        persistRemarkTs(context, localTs)
        return changed
    }
}
