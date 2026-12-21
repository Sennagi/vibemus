package com.sennagiapp.mgaide.data.radar

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sennagiapp.mgaide.MGAideApplication
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 雷达私聊：仅限同一局域网，收发统一走 TCP，接收统一进入 append()。
 * - 局域网 TCP：随雷达扫描启动，监听 38212，收"MGAIDE_CHAT|fromUid|fromName|text"
 * 应用退后台时收到消息发系统通知（pendingOpenPeer 供雷达页点击直达会话）。
 */
object RadarChat {

    const val PORT = 38212
    private const val MAGIC = "MGAIDE_CHAT"
    private const val TEXT_MAX = 200

    /**
     * 富消息（图片/语音）的 base64 上限：LAN 内 Socket 单行传输几百 KB 毫秒级，
     * 上限 1.5MB 防滥用（约对应 1280px JPEG 或 4 分钟 AAC 语音）。
     */
    private const val MAX_PAYLOAD_B64 = 1_500_000

    // ── 消息正文标记（text 字段内嵌，向后兼容：旧版本把标记当普通文本显示）──
    // 表情 [emo:pid]         pid = 图库「表情包」条目 pid，收发双方各自从云端图库解析出图片 URL
    // 图片 [img:base64]      发送时内嵌 base64；接收方解码存本地文件后改存 [img:<file>]（md5 命名，同名复用）
    // 语音 [voice:base64:秒] 同图片；秒数供气泡在解码前显示时长
    // 文件 [file:base64:b64名] 文件名也 base64（字母表无冒号/竖线/方括号，单行传输安全）；
    //                          接收方落盘后改存 [file:<file>:b64名]
    private val EMOJI_REGEX = Regex("""^\[emo:([^]\s]{1,64})]$""")
    private val IMAGE_RX_B64 = Regex("""^\[img:([A-Za-z0-9+/=]*)]$""")
    private val IMAGE_RX_FILE = Regex("""^\[img:([A-Za-z0-9_-]{1,64}\.[A-Za-z0-9]{1,8})]$""")
    private val VOICE_RX_B64 = Regex("""^\[voice:([A-Za-z0-9+/=]*):(\d{1,4})]$""")
    private val VOICE_RX_FILE = Regex("""^\[voice:([A-Za-z0-9_-]{1,64}\.[A-Za-z0-9]{1,8}):(\d{1,4})]$""")
    private val FILE_RX_B64 = Regex("""^\[file:([A-Za-z0-9+/=]*):([A-Za-z0-9+/=]{1,256})]$""")
    private val FILE_RX_FILE = Regex("""^\[file:([A-Za-z0-9_-]{1,64}\.[A-Za-z0-9]{1,8}):([A-Za-z0-9+/=]{1,256})]$""")

    // 远端占位标记（云同步/局域网同步把媒体消息占位化后写入对方设备的历史）：
    // 只保留 UI 表现所需的数据（语音秒数/文件名），不含任何媒体字节——点击由 UI 提示「来自其它设备」
    private val REMOTE_IMG_REGEX = Regex("""^\[remoteimg]$""")
    private val REMOTE_VOICE_REGEX = Regex("""^\[remotevoice:(\d{1,4})]$""")
    private val REMOTE_FILE_REGEX = Regex("""^\[remotefile:([A-Za-z0-9+/=]{1,256})]$""")

    /** 消息种类（UI 渲染与列表摘要共用） */
    sealed class MsgBody {
        data class Text(val text: String) : MsgBody()
        data class Emoji(val pid: String) : MsgBody()
        data class Image(val file: String?, val b64: String?) : MsgBody()
        data class Voice(val file: String?, val b64: String?, val seconds: Int) : MsgBody()
        data class File(val file: String?, val b64: String?, val nameB64: String) : MsgBody()
        // 同步占位：媒体数据不在本机，UI 只还原外观
        data class RemoteImage(val placeholder: Boolean = true) : MsgBody()
        data class RemoteVoice(val seconds: Int) : MsgBody()
        data class RemoteFile(val nameB64: String) : MsgBody()
    }

    /** 文件名 b64 → 原文件名（解码失败退「文件」） */
    fun fileName(nameB64: String): String = runCatching {
        android.util.Base64.decode(nameB64, android.util.Base64.NO_WRAP).toString(Charsets.UTF_8)
    }.getOrNull()?.takeIf { it.isNotBlank() && it.length <= 255 } ?: "文件"

    /** 原文件名 → 扩展名（非法字符过滤，无后缀退 bin） */
    fun fileExt(name: String): String =
        name.substringAfterLast('.', "").take(8).filter { it.isLetterOrDigit() }.ifBlank { "bin" }

    fun parseBody(text: String): MsgBody = when {
        EMOJI_REGEX.matches(text) -> MsgBody.Emoji(EMOJI_REGEX.find(text)!!.groupValues[1])
        IMAGE_RX_FILE.matches(text) -> MsgBody.Image(IMAGE_RX_FILE.find(text)!!.groupValues[1], null)
        IMAGE_RX_B64.matches(text) -> MsgBody.Image(null, IMAGE_RX_B64.find(text)!!.groupValues[1])
        VOICE_RX_FILE.matches(text) -> MsgBody.Voice(VOICE_RX_FILE.find(text)!!.groupValues[1], null, VOICE_RX_FILE.find(text)!!.groupValues[2].toInt())
        VOICE_RX_B64.matches(text) -> MsgBody.Voice(null, VOICE_RX_B64.find(text)!!.groupValues[1], VOICE_RX_B64.find(text)!!.groupValues[2].toInt())
        FILE_RX_FILE.matches(text) -> FILE_RX_FILE.find(text)!!.groupValues.let { MsgBody.File(it[1], null, it[2]) }
        FILE_RX_B64.matches(text) -> FILE_RX_B64.find(text)!!.groupValues.let { MsgBody.File(null, it[1], it[2]) }
        REMOTE_IMG_REGEX.matches(text) -> MsgBody.RemoteImage()
        REMOTE_VOICE_REGEX.matches(text) -> MsgBody.RemoteVoice(REMOTE_VOICE_REGEX.find(text)!!.groupValues[1].toInt())
        REMOTE_FILE_REGEX.matches(text) -> MsgBody.RemoteFile(REMOTE_FILE_REGEX.find(text)!!.groupValues[1])
        else -> MsgBody.Text(text)
    }

    /** 列表/通知用的一行摘要 */
    fun summarize(text: String): String = when (val b = parseBody(text)) {
        is MsgBody.Text -> b.text
        is MsgBody.Emoji -> "[表情]"
        is MsgBody.Image -> "[图片]"
        is MsgBody.Voice -> "[语音]${b.seconds}s"
        is MsgBody.File -> "[文件] ${fileName(b.nameB64)}"
        is MsgBody.RemoteImage -> "[图片]"
        is MsgBody.RemoteVoice -> "[语音]${b.seconds}s"
        is MsgBody.RemoteFile -> "[文件] ${fileName(b.nameB64)}"
    }

    // ── 媒体文件（filesDir/radar_chat_media）：图片/语音落盘，消息里只存文件名 ──

    fun mediaDir(context: Context) =
        java.io.File(context.applicationContext.filesDir, "radar_chat_media").apply { mkdirs() }

    fun mediaFile(context: Context, name: String) =
        java.io.File(mediaDir(context), name).takeIf { it.isFile }

    /** base64 → 落盘（md5 命名，同一张图/语音只存一份）；失败返回 null */
    fun storeMedia(context: Context, b64: String, ext: String): String? {
        return runCatching {
            val bytes = android.util.Base64.decode(b64, android.util.Base64.NO_WRAP or android.util.Base64.DEFAULT)
            val digest = java.security.MessageDigest.getInstance("MD5").digest(bytes)
            val safeName = digest.joinToString("") { "%02x".format(it) } + "." + ext
            val f = java.io.File(mediaDir(context), safeName)
            if (!f.exists() || f.length() != bytes.size.toLong()) {
                f.writeBytes(bytes)
            }
            f.name
        }.getOrNull()
    }

    data class ChatMessage(
        val fromUid: String,
        val fromName: String,
        val text: String,
        val at: Long,
        val mine: Boolean,
        // 通道隔离：null/"lan"=局域网私聊，"ble"=蓝牙定向留言——两个页面各看各的记录
        // （String? 兼容旧 JSON：Gson 反序列化缺字段为 null，按 LAN 处理）
        val channel: String? = null
    )

    data class Peer(val uid: String, val name: String, val host: String)

    private val _messages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val messages: StateFlow<Map<String, List<ChatMessage>>> = _messages.asStateFlow()

    // 后台私聊通知点击后待直达的会话（peerUid to peerName），雷达页消费后置空
    private val _pendingOpenPeer = MutableStateFlow<Pair<String, String>?>(null)
    val pendingOpenPeer: StateFlow<Pair<String, String>?> = _pendingOpenPeer.asStateFlow()

    /** 雷达页取走待直达会话（原子读取并清空） */
    fun consumePendingOpenPeer(): Pair<String, String>? {
        val v = _pendingOpenPeer.value ?: return null
        _pendingOpenPeer.value = null
        return v
    }

    // ══════ 媒体传输进度气泡（发送/接收两侧「半透 → 从左往右填充实色」的数据源） ══════

    /** 传输类型：镜像五种消息气泡（TEXT/EMOJI 供文字/表情发送中的 ghost 气泡用） */
    enum class TransferKind { TEXT, EMOJI, IMAGE, VOICE, FILE }

    /**
     * 一条进行中的媒体传输。progress 由传输协程推进（0f~1f），
     * UI 侧 collect 后再补间，IO 线程高频更新不直接打重组。
     */
    class TransferBubble(
        val key: String,
        val peerUid: String,
        val kind: TransferKind,
        val label: String,
        val sizeBytes: Long,
        val seconds: Int,
        /** 发送侧本地预览模型（如图片 uri），ghost 气泡用它直接显示真图 */
        val localModel: String?,
        val mine: Boolean,
        val progress: MutableStateFlow<Float>
    )

    private val _transferBubbles = MutableStateFlow<List<TransferBubble>>(emptyList())
    val transferBubbles: StateFlow<List<TransferBubble>> = _transferBubbles.asStateFlow()

    /** 开始一条传输气泡（同 key 幂等返回既有实例；key 用 nanoTime 生成即天然唯一） */
    fun beginTransfer(
        key: String,
        peerUid: String,
        kind: TransferKind,
        label: String,
        sizeBytes: Long = 0L,
        seconds: Int = 0,
        localModel: String? = null,
        mine: Boolean
    ): TransferBubble {
        _transferBubbles.value.firstOrNull { it.key == key }?.let { return it }
        val bubble = TransferBubble(
            key = key, peerUid = peerUid, kind = kind, label = label,
            sizeBytes = sizeBytes, seconds = seconds, localModel = localModel,
            mine = mine, progress = MutableStateFlow(0f)
        )
        _transferBubbles.update { it + bubble }
        return bubble
    }

    /** 推进进度（0f~1f，只进不退防乱序回跳） */
    fun updateTransferProgress(bubble: TransferBubble, value: Float) {
        bubble.progress.value = bubble.progress.value.coerceAtLeast(value.coerceIn(0f, 1f))
    }

    /** 结束并移除传输气泡（成功/失败两条路都必须调到） */
    fun endTransfer(bubble: TransferBubble) {
        // ghost→真实消息交接标记：ghost 填满（progress≥1f）后才移除的，说明它已完整表达了
        // 气泡外观与进度；真实消息落列表时不再播「下方升起」入场动画——否则用户会看到
        // ghost 和真实消息先后出现，一眼就是两个东西。失败路径（progress<1f）不标记。
        if (bubble.progress.value >= 1f) {
            recentGhostHandoffs.getOrPut(bubble.peerUid) { java.util.concurrent.ConcurrentLinkedQueue() }
                .add(System.currentTimeMillis())
        }
        _transferBubbles.update { list -> list.filterNot { it.key == bubble.key } }
    }

    // ghost→真实消息交接时间戳：每条交接入队一条，读取端只消费 2 秒内的新鲜记录
    private val recentGhostHandoffs =
        java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentLinkedQueue<Long>>()

    /** 消费该会话一条新鲜（<2s）的 ghost 交接记录；无或已过期返回 false */
    fun consumeRecentGhostHandoff(peerUid: String): Boolean {
        val q = recentGhostHandoffs[peerUid] ?: return false
        while (true) {
            val head = q.peek() ?: return false
            if (System.currentTimeMillis() - head > 2000) {
                q.poll()
                continue
            }
            q.poll()
            return true
        }
    }

    // HTTP 大文件接收回执：真实进度的填充已由 ghost 气泡表达，真实消息落列表时不再重播
    // 「左→右填实」动画。每条消息入队一条时间戳，读取端只消费 2 秒内的新鲜记录。
    private val recentHttpReceipts =
        java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentLinkedQueue<Long>>()

    /** 记录「刚经 HTTP 收到一个文件」（append 前调用） */
    private fun markHttpReceipt(peerUid: String) {
        recentHttpReceipts.getOrPut(peerUid) { java.util.concurrent.ConcurrentLinkedQueue() }
            .add(System.currentTimeMillis())
    }

    /** 消费该会话一条新鲜（<2s）的 HTTP 接收回执；无或已过期返回 false */
    fun consumeRecentHttpReceipt(peerUid: String): Boolean {
        val q = recentHttpReceipts[peerUid] ?: return false
        while (true) {
            val head = q.peek() ?: return false
            if (System.currentTimeMillis() - head > 2000) {
                q.poll()
                continue
            }
            q.poll()
            return true
        }
    }

    private var appContext: Context? = null
    private val gson = AppJson.gson
    private val notifyScope = CoroutineScope(Dispatchers.IO)
    private val httpClient by lazy { AppHttp.client }
    // 对端圆形头像缓存（uid → Bitmap），私信通知 largeIcon 用
    private val avatarCache = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

    // 持久化：files/radar_chat_history.json（Map<peerUid, List<ChatMessage>>）
    private fun historyFile(context: Context) =
        java.io.File(context.applicationContext.filesDir, "radar_chat_history.json")

    @Volatile private var historyLoaded = false

    fun init(context: Context) {
        appContext = context.applicationContext
        // 历史恢复必须异步：init 在 startScan（主线程）里被调，同步 readText + Gson 全量解析
        // 会让历史一大（或被异常路径写入完整 base64 载荷）时进雷达页整页卡死
        if (historyLoaded) return
        historyLoaded = true
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val loaded = readHistoryFromDisk(context)?.let(::sanitizeHistory) ?: return@runCatching
                // 与进程内已产生的新消息按会话拼接去重（异步载入期间可能已有新消息进内存）
                val live = _messages.value
                _messages.value = loaded.mapValues { (uid, list) ->
                    (list + live[uid].orEmpty()).distinctBy { it.at }
                } + live.filterKeys { it !in loaded }
            }
        }
    }

    /** 磁盘历史读取（init 载入与同步导出共用）；无文件返回 null */
    private fun readHistoryFromDisk(context: Context): Map<String, List<ChatMessage>>? = runCatching {
        val f = historyFile(context)
        if (!f.exists()) return@runCatching null
        val type = object : com.google.gson.reflect.TypeToken<Map<String, List<ChatMessage>>>() {}.type
        gson.fromJson<Map<String, List<ChatMessage>>>(f.readText(), type)
    }.getOrNull()

    /** 兜底清洗：完整 base64 载荷不允许进历史（合法存储引用/文本都远小于 2048 字符） */
    private fun sanitizeHistory(map: Map<String, List<ChatMessage>>): Map<String, List<ChatMessage>> =
        map.mapValues { (_, list) -> list.filter { it.text.length <= 2048 } }.filterValues { it.isNotEmpty() }

    /**
     * 整包导入合并（2026-11-25 用户「能否做一个导出本质数据.zip，然后在另一个设备上导入进去
     * 做到数据手动迁移」）：与磁盘历史按会话 uid 并集、消息按 [ChatMessage.at] 去重，
     * 合并后立刻落盘。返回新增消息条数。
     */
    fun mergeImported(context: Context, imported: Map<String, List<ChatMessage>>): Int {
        if (imported.isEmpty()) return 0
        val base = readHistoryFromDisk(context) ?: _messages.value
        var added = 0
        val merged = base.toMutableMap()
        imported.forEach { (uid, list) ->
            val olds = merged[uid].orEmpty()
            val existing = olds.map { it.at }.toHashSet()
            val fresh = list.filter { it.at !in existing }
            if (fresh.isNotEmpty()) {
                added += fresh.size
                merged[uid] = (olds + fresh).sortedBy { it.at }
            }
        }
        if (added == 0) return 0
        _messages.value = sanitizeHistory(merged)
        appContext = context.applicationContext
        persist(appContext)
        return added
    }

    /** 导出当前全部会话（优先磁盘，磁盘没有就取内存）。 */
    fun exportHistory(context: Context): Map<String, List<ChatMessage>> =
        sanitizeHistory(readHistoryFromDisk(context) ?: _messages.value)

    private fun persist(context: Context?) {
        val ctx = appContext ?: context ?: return
        // append 可能由蓝牙 binder 线程回调，磁盘写入转 IO
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { historyFile(ctx).writeText(gson.toJson(_messages.value)) }
        }
    }

    private var serverScope: CoroutineScope? = null
    private var serverSocket: ServerSocket? = null
    private val serverLock = Any()
    @Volatile private var myUid: String = ""
    @Volatile private var myName: String = ""
    // 最近一次发送失败的原因（UI 排查用）
    @Volatile var lastSendError: String? = null
    // 最近一次服务端端口绑定失败原因（排查用；null = 正常监听或尚未启动）
    @Volatile var lastBindError: String? = null

    /** 追加一条消息到指定会话（对端 uid 为键，按时间升序），并持久化；后台收到消息时发通知 */
    fun append(peerUid: String, msg: ChatMessage) {
        // 防御：落盘失败等异常路径会把完整 base64 原文当正文写进历史（JSON 膨胀 →
        // 启动/进雷达页卡死），超长一律降级为类型占位
        val safe = if (msg.text.length <= 2048) msg else msg.copy(
            text = when {
                msg.text.startsWith("[file:") -> "[文件]"
                msg.text.startsWith("[img:") -> "[图片]"
                msg.text.startsWith("[voice:") -> "[语音]"
                else -> "[消息]"
            }
        )
        _messages.update { current -> current + (peerUid to (current[peerUid].orEmpty() + safe)) }
        persist(null)
        if (!safe.mine) {
            // 对端档案持久化：只发未收的会话也能记住对方昵称
            appContext?.let { RadarPeerStore.upsert(it, peerUid, safe.fromName, null) }
            notifyIncomingIfNeeded(peerUid, safe)
        }
    }

    fun historyFor(peerUid: String): List<ChatMessage> =
        _messages.value[peerUid].orEmpty()

    /** 清除指定对端的对话记录并持久化 */
    fun clearHistory(peerUid: String) {
        _messages.value = _messages.value - peerUid
        persist(null)
    }

    /** 清空全部会话并持久化（退出账号换登录时防止雷达页数据叠加） */
    fun clearAll() {
        _messages.value = emptyMap()
        _pendingOpenPeer.value = null
        persist(null)
    }

    /** 删除指定会话中的一条消息（按时间戳定位，与列表 key 同一标识），并持久化 */
    fun delete(peerUid: String, at: Long) {
        val list = _messages.value[peerUid].orEmpty()
        val next = list.filterNot { it.at == at }
        if (next.size == list.size) return
        _messages.value = _messages.value + (peerUid to next)
        persist(null)
    }

    // ── 云同步/局域网同步：聊天记录导出与合并 ──
    // 只同步文字与表情（全功能可用）；图片/语音/文件改写为远端占位协议——
    // UI 外观一致（语音有时长、文件有名字、图片显示专用提示图），但媒体数据不在本机，
    // 点击由 UI 提示「该消息来自其它设备，无法查看」。

    /** 单条消息 → 可同步版本：媒体占位化（丢弃 b64/文件引用，保留 UI 表现数据） */
    fun sanitizeForSync(msg: ChatMessage): ChatMessage = when (val b = parseBody(msg.text)) {
        is MsgBody.Image -> msg.copy(text = "[remoteimg]")
        is MsgBody.Voice -> msg.copy(text = "[remotevoice:${b.seconds.coerceIn(1, 9999)}]")
        is MsgBody.File -> msg.copy(text = "[remotefile:${b.nameB64}]")
        else -> msg
    }

    /**
     * 导出全部会话的可同步历史（磁盘与内存取并集；媒体已占位化）。
     *
     * 2026-12-19 修复「蓝牙页和局域网页同步不到历史记录」：原实现是
     * `readHistoryFromDisk(context) ?: _messages.value` —— 磁盘存在时**只信磁盘**，
     * 内存里刚合并/刚收到的消息（persist 异步写盘还没落地）会被磁盘的旧版本盖掉；
     * 磁盘不存在时才退回内存。改为两份取并集（按 uid、按 `at` 去重），
     * 与 [init] 载入时的合并口径一致。
     */
    fun exportForSync(context: Context): Map<String, List<ChatMessage>> {
        val disk = readHistoryFromDisk(context).orEmpty()
        val live = _messages.value
        return (disk.keys + live.keys).associateWith { uid ->
            (disk[uid].orEmpty() + live[uid].orEmpty())
                .distinctBy { it.at }
                .sortedBy { it.at }
        }.filterValues { it.isNotEmpty() }
            .mapValues { (_, list) -> list.map(::sanitizeForSync) }
    }

    /**
     * 合并同步来的历史：按会话并集、`at` 时间戳去重。
     * **本地消息优先**（distinctBy 保留先出现者）：本机的真实媒体消息不得被远端占位降级；
     * 远端本机没有的消息（无论占位与否）按时间插入。
     *
     * 2026-12-19 修复「蓝牙页和局域网页同步不到历史记录」：
     * ① 原实现只有 `fun`（内部另起 `CoroutineScope(IO).launch` 后立刻返回）——
     *    `applyRadarSync` 不等它跑完，同一轮同步随后 `buildRadarSyncPart()` 导出时
     *    刚拉下来的聊天还没并进内存/磁盘 → 推上去的载荷 `radar.chat` 为空，
     *    **反过来把云端已有的聊天记录覆盖没了**。改为 `suspend`，由调用方（已在 IO 线程）
     *    等它完成后再继续。
     * ② 原实现落盘用 `persist(null)`，而 `persist` 依赖 `appContext ?: context`；
     *    `appContext` 只在 [init]（雷达页开扫 / 分享数据页）里赋值，**新设备从没进过雷达页就同步**时
     *    它是 null → 整个 persist 静默 return → 合并结果只在内存、进程一重启就没了，
     *    下一次推送又是空 chat 覆盖云端。这里合并完立刻用显式 context 同步写盘。
     */
    suspend fun applyFromSync(context: Context, remote: Map<String, List<ChatMessage>>) {
        if (remote.isEmpty()) return
        withContext(Dispatchers.IO) {
            appContext = context.applicationContext
            val disk = readHistoryFromDisk(context) ?: emptyMap()
            val live = _messages.value
            val merged = (disk.keys + live.keys + remote.keys).associateWith { uid ->
                (disk[uid].orEmpty() + live[uid].orEmpty() + remote[uid].orEmpty())
                    .distinctBy { it.at }
                    .sortedBy { it.at }
            }.filterValues { it.isNotEmpty() }
            if (merged == live && merged == disk) return@withContext
            _messages.value = merged
            // 同步写盘（不走异步 persist）：紧随其后的打包推送必须能导出刚合并的数据
            runCatching { historyFile(context).writeText(gson.toJson(merged)) }
        }
    }

    /** 是否为同步占位消息（[remoteimg]/[remotevoice]/[remotefile]）——媒体数据不在本机 */
    private fun isRemotePlaceholder(text: String): Boolean =
        REMOTE_IMG_REGEX.matches(text) || REMOTE_VOICE_REGEX.matches(text) || REMOTE_FILE_REGEX.matches(text)

    /**
     * 备份包（.mgaback）导入合并：与 [applyFromSync] 同为按 `at` 并集，但合并选择器不同——
     * **真实媒体优先于占位**：本地某条已是云同步占位、而备份包带来同一条的真实媒体字节时，
     * 升级为真实消息（其余情况本地优先，本机真实媒体永不降级）。
     * 单会话版（备份包按对方 UID 组织，一次只并一个会话）。
     */
    fun applyFromBackup(context: Context, peerUid: String, remote: List<ChatMessage>) {
        if (remote.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            val disk = readHistoryFromDisk(context) ?: emptyMap()
            val live = _messages.value
            val localByKey = (disk[peerUid].orEmpty() + live[peerUid].orEmpty())
                .associateBy { it.at }
            val remoteByKey = remote.associateBy { it.at }
            val mergedPeer = (localByKey.keys + remoteByKey.keys).map { at ->
                val local = localByKey[at]
                val remoteMsg = remoteByKey[at]
                when {
                    local == null -> remoteMsg
                    remoteMsg == null -> local
                    // 本地是占位、包里是真实媒体 → 升级；其余本地优先
                    isRemotePlaceholder(local.text) && !isRemotePlaceholder(remoteMsg.text) -> remoteMsg
                    else -> local
                }
            }.filterNotNull().sortedBy { it.at }
            val merged = live + (peerUid to mergedPeer)
            if (merged == live) return@launch
            _messages.value = merged
            // 显式传 context：appContext 可能还没被 init() 赋值（见 applyFromSync 注释）
            persist(context)
        }
    }

    /**
     * 备份包（.mgaback）导出：与 [exportForSync] 的区别是**不做媒体占位化**——
     * 消息保留 `[img:<file>]` 等真实引用，媒体字节由导出方随包携带（见数据包 media 分区）。
     * 磁盘为准、内存中尚未落盘的消息并入（去重按 `at`）。
     */
    fun exportForBackup(context: Context): Map<String, List<ChatMessage>> {
        val disk = readHistoryFromDisk(context) ?: emptyMap()
        val live = _messages.value
        return (disk.keys + live.keys).associateWith { uid ->
            (disk[uid].orEmpty() + live[uid].orEmpty())
                .distinctBy { it.at }
                .sortedBy { it.at }
        }.filterValues { it.isNotEmpty() }
    }

    /** 随雷达扫描启动/停止（持续雷达下进程存活期间常驻）；须在协程内调用（内部有互斥挂起） */
    suspend fun startServer(context: Context, uid: String, name: String) {
        // 定向留言的 BLE 服务端同步就绪（无 IP 时对方靠 GATT 单次写入送达留言）
        BleGreetingTransport.ensureServer(context)
        // 互斥锁保护：消除"跳过判断读 serverSocket"与"异步绑定写 serverSocket"之间的竞态
        synchronized(serverLock) {
            // 已在监听且身份未变：跳过重启（快速进出雷达页时避免竞态关闭新 socket）
            if (serverScope?.isActive == true && myUid == uid) {
                myName = name
                return
            }
            myUid = uid
            myName = name
            startServerInternalLocked()
        }
    }

    /**
     * 须在 serverLock 锁内调用。
     * IO 协程绑定端口后，持锁校验所属 scope 再发布 socket；已停止的旧协程必须关闭
     * 自己的 socket，不能覆盖新会话。绑定失败保留错误并最多重试 3 次。
     */
    private fun startServerInternalLocked() {
        stopServerLocked()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        serverScope = scope
        scope.launch {
            var server: ServerSocket? = null
            var bindError: String? = null
            // 重试 3 次（间隔 2s）：覆盖前一个实例 TIME_WAIT、服务重启竞态等瞬态占用
            repeat(3) { attempt ->
                if (server != null) return@repeat
                if (!isActive) return@launch
                val s = ServerSocket()
                try {
                    s.reuseAddress = true
                    s.bind(InetSocketAddress(PORT))
                    server = s
                    lastBindError = null
                } catch (e: Exception) {
                    runCatching { s.close() }
                    bindError = e.javaClass.simpleName + (e.message?.let { m -> ": $m" } ?: "")
                    android.util.Log.e("RadarChat", "聊天服务端绑定 $PORT 失败(第${attempt + 1}次): $bindError", e)
                    if (attempt < 2) delay(2_000)
                }
            }
            val bound = server
            if (bound == null) {
                synchronized(serverLock) {
                    if (serverScope === scope) { lastBindError = bindError; serverScope = null }
                }
                return@launch
            }
            synchronized(serverLock) {
                if (serverScope !== scope || !scope.isActive) {
                    runCatching { bound.close() }
                    return@launch
                }
                serverSocket = bound
            }
            android.util.Log.d("RadarChat", "聊天服务端已监听 $PORT")
            while (isActive) {
                val client = runCatching { bound.accept() }.getOrNull() ?: break
                android.util.Log.d("RadarChat", "聊天服务端收到连接: " + (client.inetAddress?.hostAddress ?: "?"))
                scope.launch {
                    runCatching {
                        client.use { s ->
                            s.soTimeout = 30_000
                            // 字节级首行读取：HTTP 文件上传的 body 是二进制，字符流 BufferedReader
                            // 会预读缓冲吃掉 body 头部字节，必须按字节精确定位行尾
                            val buffered = java.io.BufferedInputStream(s.getInputStream(), 8 * 1024)
                            // 首行可能是 1.5MB 级的富消息 payload，必须放开截断上限（默认 8192
                            // 会把 [img:b64] 截断 → 解析失败 → 对端显示「[图片]」占位）
                            val firstRaw = readAsciiLine(buffered, maxLen = MAX_PAYLOAD_B64 + 4096) ?: return@use
                            if (firstRaw.startsWith("POST")) {
                                handleHttpFileUpload(s, buffered)
                                return@use
                            }
                            // 消息行是 UTF-8：readAsciiLine 按 Latin-1 字节恒等映射，这里还原
                            val line = firstRaw.toByteArray(Charsets.ISO_8859_1).toString(Charsets.UTF_8).trim()
                            handleIncomingChatLine(line)
                        }
                    }
                }
            }
        }
    }

    /** 更新发送方身份（登录/登出切换时同步；服务端不重启） */
    fun updateIdentity(uid: String, name: String) {
        myUid = uid
        myName = name
    }

    fun stopServer() {
        BleGreetingTransport.shutdown()
        synchronized(serverLock) { stopServerLocked() }
    }

    private fun stopServerLocked() {
        serverScope?.cancel()
        serverScope = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    /**
     * 发送消息（仅局域网 TCP 直发）。
     * 成功后本地追加一条已发送记录。必须为挂起函数：Socket 网络操作禁止在主线程执行
     * （会抛 NetworkOnMainThreadException 且其 message 为 null，UI 上只显示"未知错误"），
     * 此处强制切 IO 线程。
     */
    suspend fun send(peer: Peer, text: String): Boolean {
        val body = text.trim().take(TEXT_MAX).replace("|", " ").replace("\r", " ").replace("\n", " ")
        if (body.isBlank()) return false
        if (peer.host.isBlank()) {
            lastSendError = "对方不可达：无局域网地址"
            return false
        }
        val ok = sendViaTcp(peer, body)
        if (ok) appendMine(peer, body)
        return ok
    }

    /**
     * 发送富消息 payload（`[img:base64]` / `[voice:base64:秒]`，base64 标准字母表
     * 不含 `|` 与换行，单行传输安全）。不做 200 字截断；本机侧消息以落盘文件名保存。
     */
    suspend fun sendPayload(peer: Peer, payload: String, mineText: String): Boolean {
        if (payload.isBlank() || payload.length > MAX_PAYLOAD_B64 + 512) {
            lastSendError = "内容超出大小限制"
            return false
        }
        if (peer.host.isBlank()) {
            lastSendError = "对方不可达：无局域网地址"
            return false
        }
        val ok = sendViaTcp(peer, payload)
        if (ok) {
            append(
                peer.uid,
                ChatMessage(
                    fromUid = myUid,
                    fromName = myName,
                    text = mineText,
                    at = System.currentTimeMillis(),
                    mine = true,
                    channel = "lan"
                )
            )
        }
        return ok
    }

    // ── 定向擦肩留言（蓝牙页专属）：`[hello:内容]` 行内标记，复用同一 TCP 通道 ──
    // 与普通私聊消息同一记录管线（私聊详情页可见、通知由 append 统一触发），
    // 不影响 RadarPrefs 里随广播走的原擦肩留言。

    /** 定向擦肩留言：文字 ≤24 字、表情/语音传 payload 原样；成功后两侧各落一条聊天记录（ble 通道）。
     *  送达双通道：有局域网地址走 TCP；无 IP 或 TCP 不通时降级 BLE 单次投递
     *  （蓝牙 tab 的本意——物理邻近即可发，见 [BleGreetingTransport]）。
     *  [onProgress] 透传 BLE 分块写进度（0f~1f），文字/表情瞬时无需关心。 */
    suspend fun sendGreeting(peer: Peer, body: String, onProgress: ((Float) -> Unit)? = null): Boolean {
        val raw = body.trim()
        if (raw.isBlank()) return false
        val isEmoji = raw.startsWith("[emo:") && raw.endsWith("]")
        val isVoice = raw.startsWith("[voice:") && raw.endsWith("]")
        // 语音 payload 先落盘（md5 文件名），本机记录不存完整 base64（append 的 2048 上限会降级成占位）
        val text = when {
            isEmoji || isVoice -> raw
            else -> raw.replace("|", " ").replace("\n", " ").take(24)
        }
        if (text.isBlank()) return false
        var ok = false
        if (peer.host.isNotBlank()) {
            ok = sendViaTcp(peer, "[hello:$text]")
            onProgress?.invoke(1f)
        }
        if (!ok) {
            // TCP 不可达（无 IP / 不同网段 / 连接失败）：降级 BLE。TCP 的失败文案清掉，以 BLE 结果为准
            lastSendError = null
            val line = "$MAGIC|${myUid.take(80)}|${myName.take(48).replace("|", " ").replace("\r", " ").replace("\n", " ")}|[hello:$text]"
            ok = BleGreetingTransport.sendLine(peer.uid, line, onProgress)
            if (!ok) lastSendError = BleGreetingTransport.lastError ?: "蓝牙留言发送失败"
        }
        if (ok) {
            val mineText = if (isVoice) {
                val voice = parseBody(text) as? MsgBody.Voice
                val stored = voice?.let { v -> appContext?.let { storeMedia(it, v.b64.orEmpty(), "m4a") } }
                if (voice != null && stored != null) "[voice:$stored:${voice.seconds}]"
                else "[语音]${voice?.seconds ?: 0}s"
            } else text
            appendMine(peer, mineText, channel = "ble")
        }
        return ok
    }

    private suspend fun sendViaTcp(peer: Peer, body: String): Boolean {
        return runCatching {
            withContext(Dispatchers.IO) {
                Socket().use { s ->
                    s.soTimeout = 8_000
                    s.connect(InetSocketAddress(peer.host, PORT), 5_000)
                    val out = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                    out.write("$MAGIC|${myUid.take(80)}|${myName.take(48).replace("|", " ").replace("\r", " ").replace("\n", " ")}|$body\n")
                    out.flush()
                }
            }
            lastSendError = null
            android.util.Log.d("RadarChat", "私聊消息已发送至 ${peer.host}:38212")
            true
        }.onFailure {
            val reason = when (it) {
                is java.net.ConnectException -> "连接被拒（对方雷达未运行或版本过旧）"
                is java.net.SocketTimeoutException -> "连接超时（不在同一网络或被隔离）"
                is java.net.NoRouteToHostException -> "无法路由（不同网段）"
                is SecurityException -> "被本地网络权限拦截"
                else -> it.javaClass.simpleName + (it.message?.let { m -> ": $m" } ?: "")
            }
            android.util.Log.e("RadarChat", "私聊发送失败 (${peer.host}:38212): $reason", it)
            lastSendError = reason
        }.getOrDefault(false)
    }

    private fun appendMine(peer: Peer, body: String, channel: String? = "lan") {
        append(
            peer.uid,
            ChatMessage(
                fromUid = myUid,
                fromName = myName,
                text = body,
                at = System.currentTimeMillis(),
                mine = true,
                channel = channel
            )
        )
    }

    /**
     * 处理一条完整聊天行（TCP 唯一入口）：`MAGIC|uid|name|body`。
     * 在服务端 accept 循环里调用。
     */
    /** 自动擦肩留言行（BLE 单蓝牙投递）：MAGIC|uid|name|[autogreet:内容] */
    fun autoGreetLine(uid: String, name: String, text: String): String {
        val safeName = name.take(48).replace("|", " ").replace("\r", " ").replace("\n", " ")
        val safeText = text.take(80).replace("|", " ").replace("\r", " ").replace("\n", " ")
        return "$MAGIC|${uid.take(80)}|${safeName}|[autogreet:$safeText]"
    }

    fun handleIncomingChatLine(line: String) {
        // limit=4：富消息 payload（base64）里即使意外含 | 也归入第 4 段不丢内容
        val parts = line.split("\\|".toRegex(), limit = 4)
        if (parts.size < 4 || parts[0] != MAGIC) return
        val fromUid = parts[1].take(80)
        val fromName = parts[2].take(48)
        // 普通文本截 200；图片/语音 payload 是 base64（数百 KB），只按
        // 标记形状识别后原样保留——接收方落盘后消息里改存文件名
        val raw = parts[3]
        val isRich = raw.startsWith("[img:") || raw.startsWith("[voice:") || raw.startsWith("[file:")
        val text = if (isRich) raw.take(MAX_PAYLOAD_B64 + 512) else raw.take(TEXT_MAX)
        android.util.Log.d("RadarChat", "收到私聊消息 from=" + fromUid + ": " + (if (isRich) "<payload " + raw.length + "B>" else text))
        // 屏蔽生效：被屏蔽（本机屏蔽或对端屏蔽本机）的 uid 发来的消息直接丢弃
        val blockedSender = appContext?.let { RadarBlockStore.isHidden(it, fromUid) } == true
        if (blockedSender) {
            android.util.Log.d("RadarChat", "已屏蔽用户的消息被丢弃 from=" + fromUid)
        }
        // 自动擦肩留言（`[autogreet:内容]`，BLE 单蓝牙发现时投递）：
        // 不走私聊 append，走与 UDP/NSD 路径完全相同的"发现毛怪"管线（通知+擦肩记录）
        if (raw.startsWith("[autogreet:") && raw.endsWith("]")) {
            val inner = raw.removePrefix("[autogreet:").removeSuffix("]").take(80)
            if (fromUid.isNotBlank() && inner.isNotBlank() && fromUid != myUid && !blockedSender) {
                appContext?.let { ctx ->
                    android.util.Log.d("RadarChat", "收到自动擦肩留言 from=$fromUid: $inner")
                    // 走 RadarScanner.onChannelDeviceFound 同管线：更新附近列表+通知+擦肩记录
                    // greeting 传对方设置的留言（inner），通知文本自然变为"名字：留言"
                    com.sennagiapp.mgaide.data.radar.RadarScanner.onChannelDeviceFound(
                        fullUid = fromUid,
                        name = fromName,
                        isAdmin = false,
                        tech = "BLE",
                        geo = null,
                        greeting = inner,
                        host = null
                    )
                }
            }
            return
        }
        // 定向擦肩留言（`[hello:内容]`）：进私聊记录（ble 通道，只出现在蓝牙私聊页），
        // 通知由 append 的标准管线统一触发（前台抑制/直达会话/开关判定与普通私聊一致）。
        // 内容可为文字（≤24 字）、`[emo:pid]`、`[voice:b64:秒]`（语音落盘后存文件名）
        if (raw.startsWith("[hello:")) {
            // 行格式：`...|[hello:定向留言内容]`（旧版）或 `...|[hello:内容]|发送方雷达设置擦肩留言`（新版）。
            // 内容/留言本身不含 |（发送侧已转义），按第一个 | 切开
            val helloPart = raw.substringBefore('|')
            val carriedGreeting = raw.substringAfter('|', "").trim().take(80)
            val inner = helloPart.removePrefix("[hello:").removeSuffix("]")
            if (fromUid.isNotBlank() && inner.isNotBlank() && fromUid != myUid && !blockedSender) {
                // 捕获记录（uid + 地址，2026-10-24：城市取已反编码缓存）；
                // 2026-11-06 补坐标兜底：擦肩留言路径原先不落坐标，记录页"只有时间没地址"
                appContext?.let { ctx ->
                    CoroutineScope(Dispatchers.IO).launch {
                        val lastGeo = RadarPrefs.getLastGeo(ctx)
                        RadarCaptureStore.record(
                            ctx, fromUid, lastGeo?.city,
                            lastGeo?.latitude, lastGeo?.longitude,
                        )
                    }
                }
                val bodyText = if (inner.startsWith("[voice:") && inner.endsWith("]")) {
                    val parsed = parseBody(inner)
                    val stored = (parsed as? MsgBody.Voice)?.let { v ->
                        appContext?.let { storeMedia(it, v.b64.orEmpty(), "m4a") }
                    }
                    if (parsed is MsgBody.Voice && stored != null) "[voice:$stored:${parsed.seconds}]"
                    else "[语音]${(parsed as? MsgBody.Voice)?.seconds ?: 0}s"
                } else inner.take(80)
                append(
                    fromUid,
                    ChatMessage(
                        fromUid = fromUid,
                        fromName = fromName,
                        text = bodyText,
                        at = System.currentTimeMillis(),
                        mine = false,
                        channel = "ble"
                    )
                )
            }
            return
        }
        if (fromUid.isNotBlank() && text.isNotBlank() && fromUid != myUid && !blockedSender) {
            // 富消息立刻落盘：消息记录里只保存本地文件名，历史 JSON 不膨胀
            val stored = if (isRich) {
                val ctx = appContext
                val parsed = parseBody(text)
                when (parsed) {
                    is MsgBody.Image -> ctx?.let { storeMedia(it, parsed.b64.orEmpty(), "jpg") }
                        ?.let { "[img:$it]" }
                    is MsgBody.Voice -> ctx?.let { storeMedia(it, parsed.b64.orEmpty(), "m4a") }
                        ?.let { "[voice:$it:${parsed.seconds}]" }
                    is MsgBody.File -> ctx?.let {
                        storeMedia(it, parsed.b64.orEmpty(), fileExt(fileName(parsed.nameB64)))
                    }?.let { "[file:$it:${parsed.nameB64}]" }
                    else -> null
                }
            } else null
            if (isRich && stored == null) {
                // 富消息解析/落盘失败会触发 append 的 >2048 降级成占位文本，
                // 留痕定位（历史上 readAsciiLine 的 8192 截断就是从这里炸的）
                android.util.Log.w(
                    "RadarChat",
                    "富消息落盘失败 len=" + text.length + " head=" + text.take(12)
                )
            }
            append(
                fromUid,
                ChatMessage(
                    fromUid = fromUid,
                    fromName = fromName,
                    text = stored ?: text,
                    at = System.currentTimeMillis(),
                    mine = false,
                    channel = "lan"
                )
            )
        }
    }

    // ===== 后台收到消息的系统通知（蓝牙/局域网通道统一在 append 触发）=====

    private const val ChatNotifyChannelId = "radar_chat"

    private fun ensureChatChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(ChatNotifyChannelId) != null) return
        nm.createNotificationChannel(
            NotificationChannel(ChatNotifyChannelId, "私聊消息", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    private fun notifyIncomingIfNeeded(peerUid: String, msg: ChatMessage) {
        val ctx = appContext ?: return
        val app = ctx as? MGAideApplication ?: return
        if (app.isAppForeground) return // 前台时聊天页/雷达页自己渲染
        if (!RadarPrefs.isNotificationEnabled(ctx)) return // 尊重雷达通知总开关
        runCatching {
            ensureChatChannel(ctx)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            // 对方名称：消息内昵称优先，退到对端档案
            val peerName = msg.fromName.ifBlank { null }
                ?: RadarPeerStore.load(ctx)[peerUid]?.name?.takeIf { it.isNotBlank() }
                ?: "对方"
            // 记录待直达会话：雷达页在应用回前台后自动打开该聊天
            _pendingOpenPeer.value = peerUid to peerName
            val notifyId = "radar_chat_$peerUid".hashCode()
            val contentIntent = android.app.PendingIntent.getActivity(
                ctx,
                ("chat_$peerUid").hashCode(),
                ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            fun post(avatar: Bitmap?) {
                val builder = NotificationCompat.Builder(ctx, ChatNotifyChannelId)
                    .setSmallIcon(android.R.drawable.stat_notify_chat)
                    // 安卓通知规范：标题=对方用户名，副文本=消息摘要（图片/语音显示类型）
                    .setContentTitle(peerName)
                    .setContentText(summarize(msg.text))
                    .setContentIntent(contentIntent)
                    .setAutoCancel(true)
                avatar?.let { builder.setLargeIcon(it) }
                nm.notify(notifyId, builder.build())
            }

            post(avatarCache[peerUid])

            // 头像异步补齐：取到圆形头像后以同 id 重发，通知原地更新（已被划掉则不再重发）
            if (avatarCache.containsKey(peerUid)) return
            notifyScope.launch {
                val bitmap = fetchCircularAvatar(ctx, peerUid) ?: return@launch
                avatarCache[peerUid] = bitmap
                val stillActive = runCatching {
                    Build.VERSION.SDK_INT < 23 || nm.activeNotifications.any { it.id == notifyId }
                }.getOrDefault(true)
                if (stillActive) runCatching { post(bitmap) }
            }
        }
    }

    /** 拉取对端头像并圆形裁剪（降采样到 128px，largeIcon 够用）；失败返回 null */
    private fun fetchCircularAvatar(ctx: Context, peerUid: String): Bitmap? {
        val url = RadarPeerStore.load(ctx)[peerUid]?.avatarUrl?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val src = resp.body?.byteStream()?.use { BitmapFactory.decodeStream(it) } ?: return@use null
                val side = minOf(src.width, src.height)
                val square = Bitmap.createBitmap(
                    src, (src.width - side) / 2, (src.height - side) / 2, side, side
                )
                val scaled = Bitmap.createScaledBitmap(square, 128, 128, true)
                if (scaled !== square) square.recycle()
                if (src !== square && src !== scaled) src.recycle()

                val out = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(out)
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            canvas.drawCircle(64f, 64f, 64f, paint)
            paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            scaled.recycle()
            out
        }
    }.getOrNull()
    }

    // ===== 大文件直传（HTTP POST 流式：接收端 ServerSocket 边收边写盘，
    // 发送端裸 Socket 手写 HTTP 请求，内存占用与文件大小无关）=====

    /** 防御上限：Content-Length 异常值直接拒绝（正常由发送端 file.length() 决定） */
    private const val MAX_HTTP_FILE_BYTES = 4L * 1024 * 1024 * 1024

    /**
     * ASCII 行读取（字节级、不预读超出行内容）。
     * Latin-1 逐字节映射保证字节恒等；消息行的 UTF-8 由调用方还原。
     *
     * @param maxLen 行长上限（超出部分继续消费但不保留）。HTTP 头行默认 8192 足够；
     * 聊天消息行承载最长 1.5MB 的 base64 富消息 payload，必须传大值——
     * 此前无参版本把消息行截到 8192，正则匹配失败 → storeMedia 返回 null →
     * append 触发 >2048 防御降级，对端所有图/语音/小文件都显示成「[图片]」占位。
     */
    private fun readAsciiLine(input: java.io.InputStream, maxLen: Int = 8192): String? {
        val sb = StringBuilder(96)
        while (true) {
            val b = input.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) return sb.toString().trimEnd('\r')
            if (sb.length >= maxLen) throw java.io.IOException("消息行超过长度限制")
            sb.append(b.toChar())
        }
    }

    /** 处理 POST /file 大文件上传：读 header → 流式写盘（边算 MD5）→ 回 200 → 追加会话消息 */
    private suspend fun handleHttpFileUpload(s: Socket, input: java.io.InputStream) {
        val ctx = appContext ?: return
        var contentLength = -1L
        var fromUid = ""
        var fileNameB64 = ""
        var fromNameB64 = ""
        while (true) {
            val line = readAsciiLine(input) ?: return
            if (line.isEmpty()) break
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val value = line.substring(idx + 1).trim()
            when (line.substring(0, idx).trim().lowercase()) {
                "content-length" -> contentLength = value.toLongOrNull() ?: -1L
                "x-mgaide-uid" -> fromUid = value
                "x-mgaide-name" -> fromNameB64 = value
                "x-mgaide-file-name" -> fileNameB64 = value
            }
        }
        fun respond(code: String) {
            runCatching {
                s.getOutputStream().write("HTTP/1.1 $code\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                s.getOutputStream().flush()
            }
        }
        val valid = contentLength in 0..MAX_HTTP_FILE_BYTES &&
            fromUid.isNotBlank() && fileNameB64.isNotBlank() && fromUid != myUid
        if (!valid) {
            android.util.Log.d("RadarChat", "大文件上传请求无效 len=$contentLength uid=$fromUid")
            respond("400 Bad Request")
            return
        }
        if (RadarBlockStore.isHidden(ctx, fromUid)) {
            android.util.Log.d("RadarChat", "已屏蔽用户的大文件上传被丢弃 from=$fromUid")
            respond("403 Forbidden")
            return
        }
        // 接收侧进度气泡：本端同样显示「半透 → 从左往右填充实色」，随写盘推进
        val bubble = beginTransfer(
            key = "recv-file-" + System.nanoTime(),
            peerUid = fromUid,
            kind = TransferKind.FILE,
            label = fileName(fileNameB64),
            sizeBytes = contentLength,
            mine = false
        )
        // 流式写盘：64KB 缓冲边收边写边算 MD5，内存占用恒定
        val tmp = java.io.File.createTempFile("radar_up", ".tmp", mediaDir(ctx))
        val md5 = java.security.MessageDigest.getInstance("MD5")
        var written = 0L
        try {
            java.io.FileOutputStream(tmp).use { out ->
                val buf = ByteArray(64 * 1024)
                val total = contentLength.coerceAtLeast(1L)
                var lastPct = 0
                var remaining = contentLength
                while (remaining > 0) {
                    val n = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
                    if (n < 0) throw java.io.IOException("连接在传输完成前关闭")
                    md5.update(buf, 0, n)
                    out.write(buf, 0, n)
                    remaining -= n
                    written += n
                    // ≥1% 节流上报，与发送侧同节奏
                    val pct = ((written * 100) / total).toInt()
                    if (pct > lastPct) {
                        lastPct = pct
                        updateTransferProgress(bubble, written.toFloat() / total)
                    }
                }
            }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            android.util.Log.e("RadarChat", "大文件接收失败 written=$written", e)
            endTransfer(bubble)
            respond("500 Internal Server Error")
            return
        }
        val digest = md5.digest().joinToString("") { "%02x".format(it) }
        val ext = fileExt(fileName(fileNameB64))
        val dest = java.io.File(mediaDir(ctx), "$digest.$ext")
        if (dest.exists() && dest.length() == written) {
            tmp.delete() // 同一文件已存在（md5 去重）
        } else if (!tmp.renameTo(dest)) {
            runCatching { tmp.copyTo(dest, overwrite = true) }
            runCatching { tmp.delete() }
        }
        respond("200 OK")
        android.util.Log.d("RadarChat", "大文件接收完成 $written B -> ${dest.name}")
        // 响应已先回（发送端不受本端 UI 时序影响）；ghost 填满停留一拍后再移除并落真实消息
        updateTransferProgress(bubble, 1f)
        delay(320)
        endTransfer(bubble)
        markHttpReceipt(fromUid)
        append(
            fromUid,
            ChatMessage(
                fromUid = fromUid,
                fromName = fileName(fromNameB64),
                text = "[file:${dest.name}:$fileNameB64]",
                at = System.currentTimeMillis(),
                mine = false
            )
        )
    }

    /**
     * HTTP POST 流式直传大文件（>1MB；≤1MB 仍走原 b64 行协议以兼容旧版本）。
     * 用裸 Socket 手写 HTTP 请求而非 OkHttp：Android 9+ 默认禁止明文 http://，
     * cleartext 政策只约束 HTTP 栈——OkHttp 会直接抛 UnknownServiceException
     * （CLEARTEXT communication not permitted），裸 TCP 不受此限。网络安全配置
     * 保持 strict（NSC 不支持 IP 段，动态局域网 IP 无法白名单，不放行全局明文）。
     * 成功后本地追加一条已发送记录。
     */
    suspend fun sendLargeFile(peer: Peer, file: java.io.File, nameB64: String): Boolean {
        if (peer.host.isBlank()) {
            lastSendError = "对方不可达：无局域网地址"
            return false
        }
        // 发送侧进度气泡：立即显示（连接/传输全程可见），成功后停留一拍再切真实消息
        val bubble = beginTransfer(
            key = "send-file-" + System.nanoTime(),
            peerUid = peer.uid,
            kind = TransferKind.FILE,
            label = fileName(nameB64),
            sizeBytes = file.length(),
            mine = true
        )
        val nameHeader = myName.take(48).toByteArray(Charsets.UTF_8).let {
            android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP)
        }
        val ok = runCatching {
            java.net.Socket().use { sock ->
                sock.connect(java.net.InetSocketAddress(peer.host, PORT), 5000)
                sock.soTimeout = 30_000
                val out = sock.getOutputStream()
                // 请求头全 ASCII（X-Mgaide-* 均为 base64），与接收端 readAsciiLine 解析对称；
                // Connection: close——接收端回完响应即关，无需保活
                val head = buildString {
                    append("POST /file HTTP/1.1\r\n")
                    append("Host: ${peer.host}:$PORT\r\n")
                    append("X-Mgaide-Uid: ${myUid.take(80)}\r\n")
                    append("X-Mgaide-Name: $nameHeader\r\n")
                    append("X-Mgaide-File-Name: $nameB64\r\n")
                    append("Content-Type: application/octet-stream\r\n")
                    append("Content-Length: ${file.length()}\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(head.toByteArray(Charsets.ISO_8859_1))
                // 流式写请求体：64KB 分块，内存占用恒定；逐块上报真实字节进度（≥1% 节流）
                val total = file.length().coerceAtLeast(1L)
                var sentBytes = 0L
                var lastPct = 0
                file.inputStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        sentBytes += n
                        val pct = ((sentBytes * 100) / total).toInt()
                        if (pct > lastPct) {
                            lastPct = pct
                            updateTransferProgress(bubble, sentBytes.toFloat() / total)
                        }
                    }
                    out.flush()
                }
                // 响应：状态行 + 头部到空行即止（接收端回包无 body，回完即关连接）
                val input = sock.getInputStream()
                val statusLine = readAsciiLine(input) ?: throw java.io.IOException("对方无响应")
                val code = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 0
                while (true) {
                    val line = readAsciiLine(input) ?: break
                    if (line.isEmpty()) break
                }
                when (code) {
                    200 -> true
                    400 -> { lastSendError = "对方拒绝接收（参数无效或版本过旧）"; false }
                    403 -> { lastSendError = "对方已屏蔽你"; false }
                    else -> { lastSendError = "对方返回错误 $code"; false }
                }
            }
        }.onFailure {
            lastSendError = when (it) {
                is java.net.ConnectException -> "连接被拒（对方雷达未运行或版本过旧）"
                is java.net.SocketTimeoutException -> "连接超时（不在同一网络或被隔离）"
                is SecurityException -> "被本地网络权限拦截"
                else -> it.javaClass.simpleName + (it.message?.let { m -> ": $m" } ?: "")
            }
        }.getOrDefault(false)
        if (ok) {
            // ghost 实色填满后停留一拍再移除并落真实消息，避免「进度消失 → 消息出现」的闪断
            updateTransferProgress(bubble, 1f)
            delay(320)
            endTransfer(bubble)
            append(
                peer.uid,
                ChatMessage(
                    fromUid = myUid,
                    fromName = myName,
                    text = "[file:${file.name}:$nameB64]",
                    at = System.currentTimeMillis(),
                    mine = true,
                    channel = "lan"
                )
            )
        } else {
            endTransfer(bubble)
        }
        return ok
    }

    /** SAF uri → 流式拷贝落盘（边算 MD5，内存占用恒定）；失败返回 null */
    fun storeMediaFromUri(context: Context, uri: android.net.Uri, ext: String): String? {
        return runCatching {
            val md5 = java.security.MessageDigest.getInstance("MD5")
            val tmp = java.io.File.createTempFile("radar_in", ".tmp", mediaDir(context))
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    java.io.FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            md5.update(buf, 0, n)
                            out.write(buf, 0, n)
                        }
                    }
                } ?: run { tmp.delete(); return null }
                val digest = md5.digest().joinToString("") { "%02x".format(it) }
                val dest = java.io.File(mediaDir(context), "$digest.$ext")
                if (dest.exists() && dest.length() == tmp.length()) {
                    tmp.delete()
                } else if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest.name
            } catch (e: Exception) {
                runCatching { tmp.delete() }
                throw e
            }
        }.getOrNull()
    }
}
