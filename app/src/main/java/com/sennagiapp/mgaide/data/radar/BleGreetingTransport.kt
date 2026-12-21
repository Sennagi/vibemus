package com.sennagiapp.mgaide.data.radar

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * 定向擦肩留言的 BLE 单次投递通道（无局域网时的送达路径）。
 *
 * 与已删除的 BleChatTransport（v1 蓝牙直聊）的关键区别：
 * - 服务端雷达期常驻（RadarChat.startServer → [ensureServer]），但**无状态、无 notify、无 CCCD**：
 *   只被动接收一次写入，行收全后交给 RadarChat.handleIncomingChatLine——
 *   `[hello:]` 拦截、进聊天记录、通知全部复用现有管线；
 * - 客户端是**单次事务**：connectGatt → MTU → 发现服务 → 分块写完整行 → disconnect。
 *   只有留言发送方主动发起连接，双方不会同时互连、无常驻链路，
 *   v1 的互踢风暴（双端同时 connectGatt 互踢）天然不存在。
 * - v1 教训：ensureServer 必须有真实调用点（RadarChat.startServer）且以
 *   onServiceAdded 日志佐证服务端就绪。
 *
 * 服务/特征复用 a011/a012（BleChatTransport 已删，grep 0000a0 无冲突；
 * a000 雷达广播 / a001+a002 名片交换 GATT / a010 屏蔽指纹，均已占用）。
 * 行协议与 TCP 完全一致：`MAGIC|uid|name|[hello:内容]`，以 \n 作为行结束标记
 * （分块写入按此判定收全；uid/name 内不含 \n，RadarChat 侧已做转义）。
 */
object BleGreetingTransport {

    private val SERVICE_UUID: UUID = UUID.fromString("0000a011-0000-1000-8000-00805f9b34fb")
    private val CHAR_UUID: UUID = UUID.fromString("0000a012-0000-1000-8000-00805f9b34fb")

    private const val TAG = "BleGreeting"
    private const val REQUEST_MTU = 517
    private const val SEND_TIMEOUT_MS = 15_000L

    /** 最近一次发送失败的可读原因（供 RadarChat.lastSendError 透传到 UI toast） */
    var lastError: String? = null
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var appContext: Context? = null
    private var gattServer: BluetoothGattServer? = null
    private val serverRx = ConcurrentHashMap<String, ByteArrayOutputStream>()

    /** 幂等启动服务端；就绪以 onServiceAdded 回调日志为准 */
    fun ensureServer(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (gattServer != null) return
        if (!hasBlePermission(app)) {
            android.util.Log.w(TAG, "服务端启动跳过：缺少蓝牙权限")
            return
        }
        val manager = app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return
        val callback = object : BluetoothGattServerCallback() {

            override fun onServiceAdded(status: Int, service: BluetoothGattService?) {
                android.util.Log.d(TAG, "服务端服务注册 status=$status（0=成功）")
            }

            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice?,
                requestId: Int,
                characteristic: BluetoothGattCharacteristic?,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?
            ) {
                val server = gattServer
                if (characteristic?.uuid == CHAR_UUID && device != null && value != null) {
                    val addr = device.address
                    val stream = serverRx.getOrPut(addr) { ByteArrayOutputStream() }
                    var completeLine: String? = null
                    synchronized(stream) {
                        stream.write(value)
                        // \n 结尾 = 一行收全（分块写的最后一块必然带 \n）
                        if (value.isNotEmpty() && value.last() == '\n'.code.toByte()) {
                            completeLine = String(stream.toByteArray(), Charsets.UTF_8).trimEnd('\n')
                            stream.reset()
                        }
                    }
                    completeLine?.let { line ->
                        android.util.Log.d(TAG, "服务端收到定向留言 from=$addr len=${line.length}")
                        scope.launch { RadarChat.handleIncomingChatLine(line) }
                    }
                }
                if (responseNeeded && device != null && server != null) {
                    runCatching {
                        server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value ?: byteArrayOf())
                    }
                }
            }
        }
        val server = runCatching { manager.openGattServer(app, callback) }.getOrNull()
        if (server == null) {
            android.util.Log.w(TAG, "openGattServer 返回 null（蓝牙关闭或被占用）")
            return
        }
        gattServer = server
        server.clearServices()
        val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        service.addCharacteristic(
            BluetoothGattCharacteristic(
                CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE,
                BluetoothGattCharacteristic.PERMISSION_WRITE
            )
        )
        val added = runCatching { server.addService(service) }.getOrDefault(false)
        android.util.Log.d(TAG, "服务端启动 addService=$added")
    }

    fun shutdown() {
        runCatching { gattServer?.close() }
        gattServer = null
        serverRx.clear()
    }

    /**
     * 单次定向投递：连上对端 → 分块写一行 → 断开。挂起直至写完或超时（15s）。
     * 失败原因写入 [lastError]；[onProgress] 按已写字节比例回调（0f~1f，语音等大 payload 用）。
     */
    suspend fun sendLine(peerUid: String, line: String, onProgress: ((Float) -> Unit)? = null): Boolean {
        lastError = null
        val app = appContext
        if (app == null) {
            lastError = "蓝牙未就绪"
            return false
        }
        // 设备缓存来自雷达扫描回调（RadarScanner.bleDeviceFor），蓝牙 tab 看得到的人一定有
        val device = RadarScanner.bleDeviceFor(peerUid)
        if (device == null) {
            lastError = "对方不在蓝牙范围内"
            return false
        }
        if (!hasBlePermission(app)) {
            lastError = "缺少蓝牙权限"
            return false
        }
        val payload = (line + "\n").toByteArray(Charsets.UTF_8)
        val session = SendSession(payload, onProgress)
        val result = withTimeoutOrNull(SEND_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                session.attach(cont)
                session.gatt = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        device.connectGatt(app, false, session.callback, BluetoothDevice.TRANSPORT_LE)
                    } else {
                        device.connectGatt(app, false, session.callback)
                    }
                }.getOrNull()
                if (session.gatt == null) session.finish(false, "无法发起蓝牙连接")
            }
        }
        if (result == null) {
            // 超时：断开触发回调收尾 close
            lastError = "对方蓝牙无响应"
            runCatching { session.gatt?.disconnect() }
            return false
        }
        if (!result) {
            lastError = session.failReason ?: "蓝牙留言发送失败"
        }
        return result
    }

    /** 客户端单次发送会话：MTU 协商 → 发现服务 → 分块写（每块等回调）→ 断开 */
    private class SendSession(
        private val payload: ByteArray,
        private val onProgress: ((Float) -> Unit)?
    ) {
        var gatt: BluetoothGatt? = null
        private var cont: kotlin.coroutines.Continuation<Boolean>? = null
        private var chatChar: BluetoothGattCharacteristic? = null
        private var negotiatedMtu = 23
        private var chunkIndex = 0
        private var done = false
        var failReason: String? = null
            private set

        fun attach(cont: kotlin.coroutines.Continuation<Boolean>) {
            this.cont = cont
        }

        /** 只允许完成一次；disconnect 触发回调里 close 回收 */
        fun finish(success: Boolean, reason: String?) {
            if (done) return
            done = true
            failReason = reason
            val c = cont
            cont = null
            runCatching { gatt?.disconnect() }
            if (c != null) runCatching { c.resume(success) }
        }

        val callback = object : BluetoothGattCallback() {

            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        android.util.Log.d(TAG, "客户端: GATT 已连接，协商 MTU")
                        g.requestMtu(REQUEST_MTU)
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        runCatching { g.close() }
                        finish(false, failReason ?: "蓝牙连接已断开")
                    }
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) negotiatedMtu = mtu
                android.util.Log.d(TAG, "MTU=$negotiatedMtu（status=$status）")
                g.discoverServices()
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    finish(false, "服务发现失败")
                    return
                }
                val char = g.getService(SERVICE_UUID)?.getCharacteristic(CHAR_UUID)
                if (char == null) {
                    finish(false, "对方未开启蓝牙留言服务")
                    return
                }
                chatChar = char
                writeNext()
            }

            override fun onCharacteristicWrite(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic?,
                status: Int
            ) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    finish(false, "蓝牙写入失败(status=$status)")
                    return
                }
                writeNext()
            }
        }

        fun writeNext() {
            val g = gatt ?: return
            val char = chatChar ?: return
            val chunkSize = (negotiatedMtu - 3).coerceAtLeast(20)
            val from = chunkIndex * chunkSize
            if (from >= payload.size) {
                // 全部写完且服务端已逐块回 ACK → 数据必然已到达，收工
                finish(true, null)
                return
            }
            val to = minOf(from + chunkSize, payload.size)
            val chunk = payload.copyOfRange(from, to)
            val ok = if (Build.VERSION.SDK_INT >= 33) {
                g.writeCharacteristic(char, chunk, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                    BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                char.value = chunk
                @Suppress("DEPRECATION")
                g.writeCharacteristic(char)
            }
            if (ok) {
                chunkIndex++
                onProgress?.invoke((from + (to - from)).toFloat() / payload.size)
            } else {
                finish(false, "蓝牙写入发起失败")
            }
        }
    }

    private fun hasBlePermission(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            ctx.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
