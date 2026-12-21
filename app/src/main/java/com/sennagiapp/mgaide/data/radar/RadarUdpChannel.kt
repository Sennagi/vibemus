package com.sennagiapp.mgaide.data.radar

import android.content.Context
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 雷达局域网 UDP 广播通道
 *
 * 与 BLE 通道并行的第二发现通道：双方连同一路由器/热点（同网段）时，
 * 每 3s 向本机所有网络接口的 IPv4 广播地址发短包，同网段的其他 MGAide
 * 收包即视为发现。双方都在广播，双向自然发现，无需回包。
 *
 * 包格式（UTF-8，≤256B）：MGAIDE_RADAR_V1|<fullUid>|<asciiName>|<adminFlag>
 * 端口 38210（避开 LanSyncTransport 的 38200）
 */
object RadarUdpChannel {

    private const val PORT = 38210
    private const val MAGIC = "MGAIDE_RADAR_V1"
    private const val SEND_INTERVAL_MS = 3000L
    private const val MAX_PACKET_SIZE = 256

    // 屏蔽通知：单播告知对端「本机已屏蔽你」，对端据此不再展示本机（双向不可见）
    private const val BLOCK_MAGIC = "MGAIDE_RADAR_BLOCK"

    /** 解除屏蔽单播：对端收到后立刻恢复本机可见（否则只能等 20s TTL 过期） */
    private const val UNBLOCK_MAGIC = "MGAIDE_RADAR_UNBLOCK"

    private var appContext: Context? = null
    private var sendJob: Job? = null
    private var recvJob: Job? = null
    private var recvSocket: DatagramSocket? = null

    // 广播/组播收包在部分机型 WiFi 驱动层被过滤，必须持有组播锁才能收到对方的发现包
    private var multicastLock: android.net.wifi.WifiManager.MulticastLock? = null

    // 擦肩留言提供者（随广播包发送，改动后由 RadarScanner 重启通道刷新）
    private var greetingProvider: (() -> String?)? = null

    // 诊断计数（雷达页展示用）
    @Volatile var sentCount: Int = 0
    @Volatile var receivedCount: Int = 0

    // 由 RadarScanner 注入，收到广播时回调（线程：IO）
    var onDeviceFound: ((fullUid: String, asciiName: String, isAdmin: Boolean, geo: RadarScanner.RadarGeo?, greeting: String?, host: String?) -> Unit)? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private var geoProvider: (() -> RadarScanner.RadarGeo?)? = null

    fun start(myUid: String?, myName: String?, isAdmin: Boolean, geoProvider: (() -> RadarScanner.RadarGeo?)? = null, greetingProvider: (() -> String?)? = null) {
        this.greetingProvider = greetingProvider
        this.geoProvider = geoProvider
        val fullUid = (myUid ?: "").filter { it.isLetterOrDigit() }
        if (fullUid.isEmpty()) return
        // 雷达 UDP 载荷为 UTF-8：不过滤中文（与 BLE 广播的 ASCII 限制不同），
        // 截断到 16 字符防止包体过大
        val asciiName = (myName ?: "").take(16)
        val adminFlag = if (isAdmin) "1" else "0"
        // 坐标取 5 位小数（约 1.1m 网格），方向解算在 10m+ 距离下误差可忽略
        val geoText = geoProvider?.invoke()
            ?.let { String.format("%.5f|%.5f", it.lat, it.lon) }
            .orEmpty()
        val greetingText = greetingProvider?.invoke().orEmpty()
        val fields = mutableListOf(MAGIC, fullUid, asciiName, adminFlag)
        if (geoText.isNotBlank()) fields.add(geoText)
        if (greetingText.isNotBlank()) fields.add(greetingText)
        val payload = fields.joinToString("|").toByteArray(Charsets.UTF_8)
            .let { if (it.size > MAX_PACKET_SIZE) it.copyOf(MAX_PACKET_SIZE) else it }

        stop()

        // 接收广播包需要组播锁（部分机型驱动层默认过滤广播包）
        runCatching {
            val wifi = appContext?.applicationContext?.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            val lock = wifi?.createMulticastLock("MGAIDE_RADAR_UDP")
            lock?.setReferenceCounted(false)
            lock?.acquire()
            multicastLock = lock
        }

        // 发送循环：每 3s 向所有接口广播地址发包
        sendJob = CoroutineScope(Dispatchers.IO).launch {
            val sendSocket = DatagramSocket().apply { broadcast = true }
            try {
                while (isActive) {
                    for (target in broadcastTargets()) {
                        runCatching {
                            sendSocket.send(DatagramPacket(payload, payload.size, target, PORT))
                            sentCount++
                        }
                    }
                    kotlinx.coroutines.delay(SEND_INTERVAL_MS)
                }
            } catch (e: Exception) {
                android.util.Log.d("RadarUdp", "发送循环退出: ${e.message}")
            } finally {
                runCatching { sendSocket.close() }
            }
        }

        // 接收循环：常驻收包
        recvJob = CoroutineScope(Dispatchers.IO).launch {
            val socket = DatagramSocket(null).apply {
                reuseAddress = true
                bind(java.net.InetSocketAddress(PORT))
            }
            recvSocket = socket
            val buf = ByteArray(MAX_PACKET_SIZE)
            try {
                while (isActive) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                    } catch (e: SocketTimeoutException) {
                        continue
                    }
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    receivedCount++
                    // 屏蔽通知（单播）：对端告知「已屏蔽本机」→ 本机同步隐藏对方
                    if (text.startsWith(BLOCK_MAGIC)) {
                        val peerUid = text.removePrefix(BLOCK_MAGIC).trimStart('|').trim()
                        RadarBlockStore.notePeerBlockedMe(peerUid)
                        continue
                    }
                    // 解除屏蔽通知（单播）：立刻恢复可见
                    if (text.startsWith(UNBLOCK_MAGIC)) {
                        val peerUid = text.removePrefix(UNBLOCK_MAGIC).trimStart('|').trim()
                        RadarBlockStore.clearPeerBlock(peerUid)
                        continue
                    }
                    parseAndReport(text, packet.address.hostAddress)
                }
            } catch (e: Exception) {
                android.util.Log.d("RadarUdp", "接收循环退出: ${e.message}")
            } finally {
                runCatching { socket.close() }
                recvSocket = null
            }
        }
    }

    fun stop() {
        sendJob?.cancel()
        sendJob = null
        recvJob?.cancel()
        recvJob = null
        recvSocket?.let { runCatching { it.close() } }
        recvSocket = null
        runCatching { if (multicastLock?.isHeld == true) multicastLock?.release() }
        multicastLock = null
        geoProvider = null
        greetingProvider = null
    }

    /**
     * 单播屏蔽通知：把「本机已屏蔽你」直接告诉对端（对端按 uid 判定后不再展示本机）。
     * 对端只在雷达运行期间接收，因此由 RadarScanner 每轮扫描重发一次即可（丢失无影响）。
     */
    fun sendBlockNotice(host: String, myUid: String) {
        val target = host.takeIf { it.isNotBlank() } ?: return
        val uid = myUid.filter { it.isLetterOrDigit() }
        if (uid.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val payload = "$BLOCK_MAGIC|$uid".toByteArray(Charsets.UTF_8)
                DatagramSocket().use { socket ->
                    socket.send(DatagramPacket(payload, payload.size, InetAddress.getByName(target), PORT))
                }
            }
        }
    }

    /**
     * 单播「已解除屏蔽」：把本机不再屏蔽对端的事实立刻告诉它。
     *
     * 屏蔽是「周期性心跳」，解除是「一次性事件」——只靠心跳停止的话对端要等 TTL（20s）才知道，
     * 所以解除必须显式发一条负向通知。发送方会连发若干轮以容忍丢包。
     */
    fun sendUnblockNotice(host: String, myUid: String) {
        val target = host.takeIf { it.isNotBlank() } ?: return
        val uid = myUid.filter { it.isLetterOrDigit() }
        if (uid.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val payload = "$UNBLOCK_MAGIC|$uid".toByteArray(Charsets.UTF_8)
                DatagramSocket().use { socket ->
                    socket.send(DatagramPacket(payload, payload.size, InetAddress.getByName(target), PORT))
                }
            }
        }
    }

    /** 解析广播包内容并上报（排除格式不符的包）；坐标可空，兼容旧版本包 */
    private fun parseAndReport(text: String, host: String?) {
        val parts = text.split("\\|".toRegex())
        if (parts.size < 4 || parts[0] != MAGIC) return
        val fullUid = parts[1]
        val asciiName = parts[2]
        val isAdmin = parts[3] == "1"
        if (fullUid.isBlank()) return
        val geo = if (parts.size >= 6) {
            val lat = parts[4].toDoubleOrNull()
            val lon = parts[5].toDoubleOrNull()
            if (lat != null && lon != null) RadarScanner.RadarGeo(lat, lon) else null
        } else null
        val greeting = if (parts.size >= 7) parts[6].take(48) else null
        onDeviceFound?.invoke(fullUid, asciiName, isAdmin, geo, greeting, host)
    }

    /**
     * 计算本机所有网络接口的 IPv4 广播地址
     * （与 LanSyncTransport.broadcastTargets 同算法，此处独立实现）
     */
    private fun broadcastTargets(): List<InetAddress> {
        val out = LinkedHashSet<InetAddress>()
        runCatching {
            val it = NetworkInterface.getNetworkInterfaces()
            while (it.hasMoreElements()) {
                val ni = it.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                for (ia in ni.interfaceAddresses) {
                    val b = ia.broadcast
                    if (b is Inet4Address) {
                        out.add(b)
                        continue
                    }
                    // 无显式 broadcast 时按前缀长度推算
                    val addr = ia.address
                    val prefix = ia.networkPrefixLength.toInt()
                    if (addr is Inet4Address && prefix in 1..32) {
                        val raw = addr.address
                        val ip = (raw[0].toInt() and 0xFF shl 24) or
                            (raw[1].toInt() and 0xFF shl 16) or
                            (raw[2].toInt() and 0xFF shl 8) or
                            (raw[3].toInt() and 0xFF)
                        val mask = if (prefix == 32) -1 else (-1 shl (32 - prefix))
                        val broadcast = ip or mask.inv()
                        val bb = byteArrayOf(
                            ((broadcast ushr 24) and 0xFF).toByte(),
                            ((broadcast ushr 16) and 0xFF).toByte(),
                            ((broadcast ushr 8) and 0xFF).toByte(),
                            (broadcast and 0xFF).toByte(),
                        )
                        runCatching {
                            val byAddr = InetAddress.getByAddress(bb)
                            if (byAddr is Inet4Address) out.add(byAddr)
                        }
                    }
                }
            }
        }
        return out.toList()
    }
}
