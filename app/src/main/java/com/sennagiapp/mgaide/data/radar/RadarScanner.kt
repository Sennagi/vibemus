package com.sennagiapp.mgaide.data.radar

import android.Manifest
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.hardware.SensorManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.*
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.radar.RadarBlockStore
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import androidx.core.app.NotificationCompat
import android.app.Notification
import android.app.NotificationManager
import com.sennagiapp.mgaide.service.RadarService
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 雷达扫描引擎：发现附近用户
 * - 本机同时「广播 + 扫描」，打开雷达页即可与其他开着雷达/名片交换的设备互相发现
 * - 广播/解析协议与 NearbyCardTransport 首页通道完全一致："$fullUid|$asciiName|0|$adminFlag"
 * - 扫描采用无过滤 + 手动解析服务数据（与名片交换首页扫描相同，兼容性最好）
 */
object RadarScanner {

    // List and chat destinations may overlap during navigation animations. Each page owns
    // a lease, so disposing the list cannot close the chat listener underneath the chat page.
    private val pageOwners = mutableSetOf<Any>()
    private val pageHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var pendingPageStop: Runnable? = null

    fun retainPage(context: Context): Any {
        pendingPageStop?.let { pageHandler.removeCallbacks(it) }
        pendingPageStop = null
        initialize(context)
        val owner = Any()
        pageOwners.add(owner)
        return owner
    }

    fun releasePage(owner: Any) {
        pageOwners.remove(owner)
        if (pageOwners.isNotEmpty()) return
        val stop = Runnable {
            pendingPageStop = null
            if (pageOwners.isNotEmpty()) return@Runnable
            val ctx = appContext ?: return@Runnable
            if (RadarPrefs.isPersistent(ctx)) {
                RadarService.start(ctx, currentMyUid, currentMyName, currentIsAdmin)
            } else {
                stopScan()
            }
        }
        pendingPageStop?.let { pageHandler.removeCallbacks(it) }
        pendingPageStop = stop
        // Allow the destination's effect to acquire its lease when navigation disposes first.
        pageHandler.postDelayed(stop, 750)
    }

    data class RadarUser(
        val deviceId: String,
        val name: String,
        val avatarUrl: String,
        val distanceMeters: Double, // 米，BLE 为估算值
        val distanceText: String,
        val technologies: List<String>, // ["BLE"]
        val rssi: Int = 0, // dBm（平滑后）
        val isAdmin: Boolean = false,
        val lastSeenAt: Long = 0L,
        val trend: RadarTrend = RadarTrend.Steady, // 距离变化趋势（热冷指示）
        val greeting: String? = null, // 对方擦肩留言（广播携带）
        val hostAddress: String? = null, // 局域网地址（私聊用，仅 UDP/NSD 通道发现时存在）
    ) {
        val displayDistance: String
            get() = when {
                distanceText.isNotBlank() -> distanceText
                distanceMeters < 1 -> "<1m"
                distanceMeters < 10 -> String.format("%.1fm", distanceMeters)
                else -> "${distanceMeters.toInt()}m"
            }
    }

    // ⚠️ 线程安全契约：本类的共享集合会被多个线程并发访问——
    //   写方：BLE 扫描回调 / UDP 接收线程 / NSD 回调（estimateDistanceFromRssi、onChannelDeviceFound）、
    //         头像查询协程（profileCache / fetchFailedAt / fetchingAvatarUids）；
    //   读方：雷达扫描循环线程（performScan → computeDirection / notifyPeerBlockStates）。
    // 普通 MutableList/MutableMap 在「一边遍历一边被另一线程写入」时抛
    // ConcurrentModificationException（8.5.021 实测闪退：回调线程 append 方向采样桶时，
    // 扫描循环正在对该桶做 averageOfDouble 遍历）。**新增共享集合一律用并发容器**。
    // 每设备的 RSSI 观测历史（deviceId -> 最近样本列表），用于中值滤波
    private val rssiHistory = java.util.concurrent.ConcurrentHashMap<String, ArrayDeque<Int>>()
    // 每设备 EMA 平滑后的 RSSI（deviceId -> dBm）
    private val smoothedRssi = java.util.concurrent.ConcurrentHashMap<String, Double>()
    // 每设备平滑后的估算距离（deviceId -> 米）
    private val smoothedDistance = java.util.concurrent.ConcurrentHashMap<String, Double>()

    private const val RSSI_HISTORY_MAX = 5          // 中值滤波窗口
    private const val EMA_ALPHA = 0.3               // EMA 平滑系数（约 2-3 个广播周期收敛）

    // 对数路径损耗模型：d = 10^((RSSI_AT_1M - RSSI) / (10 * PATH_LOSS_N))
    // 依实机实测校准（2026-09）：模型输出约为真实距离 2 倍，整体乘 0.5 修正系数
    private const val RSSI_AT_1M = -55.0            // 1m 处参考 RSSI（dBm）
    private const val PATH_LOSS_N = 2.5             // 路径损耗指数（2.0=自由空间，室内有遮挡更高）
    private const val DISTANCE_CALIBRATION = 0.5    // 实测校准系数：显示值 ≈ 2×真实距离，整体减半
    private const val MIN_DISTANCE_M = 0.3
    private const val MAX_DISTANCE_M = 50.0

    private val _radarUsers = MutableStateFlow<List<RadarUser>>(emptyList())
    val radarUsers: StateFlow<List<RadarUser>> = _radarUsers.asStateFlow()

    // ===== 定向擦肩留言 BLE 投递：uid -> 最近一次广播的 BluetoothDevice =====
    // RadarUser 只存 uid；BleGreetingTransport.connectGatt 需要原始 BluetoothDevice，
    // 扫描回调里此处补挂缓存，广播每轮到达即覆盖为最新（规避对端 RPA 地址轮换）
    private val bleDevices = java.util.concurrent.ConcurrentHashMap<String, android.bluetooth.BluetoothDevice>()
    private val _blePeers = MutableStateFlow<Set<String>>(emptySet())
    private val peerBlockTokens = java.util.concurrent.ConcurrentHashMap<String, String>()
    val blePeers: StateFlow<Set<String>> = _blePeers.asStateFlow()

    private fun registerBleDevice(uid: String, device: android.bluetooth.BluetoothDevice?) {
        if (uid.isBlank() || device == null) return
        if (bleDevices.put(uid, device) == null) {
            _blePeers.value = bleDevices.keys.toSet()
        }
    }

    /** 定向留言 BLE 投递用：取该 uid 最近一次广播的 BluetoothDevice（雷达扫描期间持续刷新） */
    fun bleDeviceFor(uid: String): android.bluetooth.BluetoothDevice? = bleDevices[uid]

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    /**
     * 局域网在线对端（uid -> hostAddress），随每轮扫描刷新。
     * 私聊页据此实时判断「对方是否仍可达」——对方离开后要立刻禁用输入框，
     * 而不是拿路由带入的静态 host 一直亮着（那会让用户以为还能发）。
     * 与 `_radarUsers` 同源，但做成独立 Map 便于挂 `distinctUntilChanged` 收集。
     */
    private val _onlinePeers = MutableStateFlow<Map<String, String>>(emptyMap())
    val onlinePeers: StateFlow<Map<String, String>> = _onlinePeers.asStateFlow()

    // 扫描异常/不可用提示（null 表示正常），UI 展示用
    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    // 距离变化趋势
    enum class RadarTrend { Approaching, Steady, Receding }

    // 方向估算结果：headingDeg 为对方所在方位角（0=正北，顺时针），confidence 0-1
    data class RadarDirection(
        val deviceId: String,
        val headingDeg: Float,
        val confidence: Float,
        val source: String = "扫描" // "GPS" = 双方坐标解算的精确方位；"扫描" = 旋转扫描估算
    )

    // 各通道诊断计数（雷达页展示，定位发现不通在哪条通道）
    data class ChannelStats(
        val bleResults: Int = 0,
        val udpSent: Int = 0,
        val udpReceived: Int = 0,
        val nsdResolved: Int = 0
    )
    private val _channelStats = MutableStateFlow(ChannelStats())
    val channelStats: StateFlow<ChannelStats> = _channelStats.asStateFlow()
    @Volatile private var bleResultCount = 0

    private var appContext: Context? = null
    private var scanJob: Job? = null

    // 当前用户 uid（用于排除自己），startScan 时设置
    @Volatile
    private var currentMyUid: String? = null
    @Volatile
    private var currentMyName: String? = null
    @Volatile
    private var currentIsAdmin = false

    // BLE 扫描/广播相关
    private var bluetoothAdapter: android.bluetooth.BluetoothAdapter? = null
    private var scanCallback: ScanCallback? = null
    private var filteredScanCallback: ScanCallback? = null
    private var radarAdvertiseCallback: AdvertiseCallback? = null
    // 最近一次 BLE 广播到达时间：扫描活性看门狗的依据（部分 ROM 会无错误地悄悄停掉扫描）
    @Volatile private var lastBleResultAt = 0L

    private const val SCAN_INTERVAL_MS = 3000L
    // 超过该时长未再次出现的结果视为已离开
    private const val ENTRY_STALE_MS = 15000L
    // BLE 扫描活性看门狗：该时长内没有任何广播到达就重启扫描
    private const val BLE_SCAN_WATCHDOG_MS = 30_000L

    // 广播启动失败的最多连续重试次数（退避 400/800/1200ms），超出后交给每轮扫描看门狗
    private const val ADVERTISE_MAX_RETRY = 3
    // 广播看门狗：距上次尝试超过该时长仍没起来，就在扫描轮里再补一次
    private const val ADVERTISE_WATCHDOG_COOLDOWN_MS = 5_000L
    // AdvertiseCallback 里属于"双包不被支持"的错误码：1=包太大 2=广告位被占 5=能力不支持
    private val SCAN_RESPONSE_FATAL_CODES = setOf(1, 2, 5)
    // 「已解除屏蔽」单播补发轮数（每轮 = 一次 performScan ≈ 3s）
    private const val UNBLOCK_NOTICE_ROUNDS = 5

    // 缓存 BLE 扫描结果（deviceId -> RadarUser）
    // 并发容器：BLE 扫描回调线程写、扫描循环线程读/剔除（见上方线程安全契约）
    private val cachedScanResults = java.util.concurrent.ConcurrentHashMap<String, RadarUser>()

    // ===== 指向估算（旋转扫描）：罗盘朝向分桶记录各设备 RSSI =====
    private const val HEADING_BINS = 12              // 30°/桶
    private const val BIN_SAMPLE_CAP = 8             // 每桶样本上限
    private const val DIRECTION_MIN_BINS = 3         // 至少覆盖 3 个桶才给方向
    private const val DIRECTION_CONTRAST_DB = 8.0    // 最强桶高出全局均值该分贝数才认为可信
    private const val TREND_DELTA_M = 0.3            // 趋势判定阈值（米）

    // 方向采样桶：桶内样本必须用 CopyOnWriteArrayList —— 回调线程 append 的同时，
    // 扫描循环的 computeDirection 会在 averageOfDouble 里遍历它（闪退根因）。
    // 每桶样本数 ≤ BIN_SAMPLE_CAP(8)，写时复制的代价可忽略。
    private val directionBins =
        java.util.concurrent.ConcurrentHashMap<String, Array<MutableList<Double>>>()
    private val deviceTrend = java.util.concurrent.ConcurrentHashMap<String, RadarTrend>()
    private val distanceHistory =
        java.util.concurrent.ConcurrentHashMap<String, ArrayDeque<Pair<Long, Double>>>()

    private var sensorManager: android.hardware.SensorManager? = null
    private var headingListener: android.hardware.SensorEventListener? = null

    // 手机当前朝向（方位角，0=正北，顺时针），无磁力计/未注册时为 -1
    private val _phoneHeading = MutableStateFlow(-1f)
    val phoneHeading: StateFlow<Float> = _phoneHeading.asStateFlow()

    // 指向估算结果（指向最近的设备）
    private val _radarDirection = MutableStateFlow<RadarDirection?>(null)
    val radarDirection: StateFlow<RadarDirection?> = _radarDirection.asStateFlow()

    @Volatile private var lastHeadingDeg = 0f
    @Volatile private var hasHeading = false

    // ===== GPS 坐标（WGS-84）：随 UDP/NSD 通道广播，双方已知坐标时用 atan2 算精确方位 =====
    data class RadarGeo(val lat: Double, val lon: Double)

    @Volatile private var myGeo: RadarGeo? = null
    private val peerGeo = java.util.concurrent.ConcurrentHashMap<String, RadarGeo>()
    private val peerHost = java.util.concurrent.ConcurrentHashMap<String, String>()
    private var locationListener: android.location.LocationListener? = null

    // 各设备已命中的通道标签集合（deviceId -> {"BLE","NSD","UDP"}），多通道合并
    private val deviceTechnologies =
        java.util.concurrent.ConcurrentHashMap<String, MutableSet<String>>()

    // 已发起过头像请求的 uid，避免重复请求（多协程并发，须用线程安全集合）
    private val fetchingAvatarUids: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())
    // 当日发现去重：uid -> 最后一次「通知+记录」的日期键（yyyyMMdd）。
    // 同一天内重复发现不重复通知/不重复写捕获记录，仅更新附近列表；
    // 记录页长按记录可授权「允许今日再次通知」（allowAgainMap，20 秒后生效）
    private val captureDayMap = java.util.concurrent.ConcurrentHashMap<String, Int>()

    /** 清空内存侧当日去重（开启"应用内也通知"时随持久化表一起清，附近用户重新触发通知） */
    fun clearCaptureDedupe() {
        captureDayMap.clear()
    }

    private val allowAgainMap = java.util.concurrent.ConcurrentHashMap<String, Long>()
    // NSD 会周期性重播同一服务：对同一 uid 的通道上报限频，否则解析+查询+UI 重组形成风暴
    private val lastChannelReportAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    // 头像/昵称查询失败的 uid 冷却（服务端 403 等故障时禁止每秒多次重试）
    private val fetchFailedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private const val FETCH_FAIL_COOLDOWN_MS = 60_000L

    // 服务端查询结果缓存（uid -> avatarUrl to nickname），
    // 独立于扫描缓存：BLE 广播持续到达会不断重建 RadarUser，
    // 若直接回填扫描缓存会被下一个广播包覆盖，导致头像永远显示不出
    private val profileCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, String>>()

    private val httpClient = AppHttp.client
    private val gson = com.google.gson.GsonBuilder().create()

    // 与 NearbyCardTransport 广播相同的服务 UUID（该常量为 private，此处保持一致定义）
    private val RADAR_ADVERTISE_UUID = ParcelUuid.fromString("0000a000-0000-1000-8000-00805f9b34fb")

    /**
     * 屏蔽指纹专用 UUID：只出现在**扫描响应**里。
     * 必须与主广播的 service data 用不同 UUID —— ScanRecord 按 UUID 取 service data，
     * 同 UUID 会相互覆盖，把身份证（uid|name|0|admin）顶掉。
     * 取 a010：a000 是雷达/名片交换广播、a001 是名片交换 GATT 服务、a002 是其特征，均已占用。
     */
    private val RADAR_BLOCK_UUID = ParcelUuid.fromString("0000a010-0000-1000-8000-00805f9b34fb")

    /**
     * 雷达已发现过的 UID 运行期快照：扫描缓存（cachedScanResults，含 BLE/UDP/NSD 合并）+ 云资料
     * 已查询过的 profileCache + BLE 设备表。给年度总结「有多少位同好」做来源并集，
     * 避免那些还没解析到头像/昵称、尚未落到对端档案里的蓝牙发现被漏计。
     */
    fun discoveredUidsSnapshot(): Set<String> {
        val out = LinkedHashSet<String>()
        synchronized(cachedScanResults) { out.addAll(cachedScanResults.keys) }
        out.addAll(profileCache.keys)
        out.addAll(bleDevices.keys)
        return out
    }

    /** 是否可用「主包 + 扫描响应」双包；机型拒绝且是能力问题时永久降级单包 */
    private var scanResponseSupported = true

    /** 广播是否真的在跑（onStartSuccess 置位）。performScan 每轮做看门狗检查 */
    @Volatile private var advertisingActive = false

    /** 广播启动/重启连续失败次数 + 最近一次尝试时刻（看门狗冷却用） */
    private var advertiseAttempt = 0
    private var lastAdvertiseAttemptAt = 0L

    /** 屏蔽名单变化监听：名单改动后立刻重建广播，无需等下次开雷达 */
    private var blockWatchJob: Job? = null

    /**
     * 刚被解除屏蔽的 uid → 还要重发几轮 UNBLOCK 单播。
     * 屏蔽是周期性心跳（对端超时才失效），解除是一次性事件，必须主动补发几轮抗丢包。
     */
    private val recentlyUnblocked = java.util.concurrent.ConcurrentHashMap<String, Int>()

    fun initialize(context: Context) {
        appContext = context.applicationContext
        runCatching {
            captureDayMap.putAll(RadarPrefs.getCaptureDayMap(context.applicationContext))
            allowAgainMap.putAll(RadarPrefs.getAllowAgainMap(context.applicationContext))
        }
        val bluetoothManager = context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        bluetoothAdapter = bluetoothManager?.adapter
        if (sensorManager == null) {
            sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
        }
    }

    /**
     * 注册旋转矢量传感器监听手机朝向（方位角 0=正北）。
     * 指向估算依赖它给每个 RSSI 样本打上"当时朝向"的标签。
     */
    private fun startHeadingSensor() {
        val sm = sensorManager ?: return
        val sensor = sm.getDefaultSensor(android.hardware.Sensor.TYPE_ROTATION_VECTOR) ?: return
        stopHeadingSensor()
        val listener = object : android.hardware.SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientationOut = FloatArray(3)
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationOut)
                val azimuthDeg = ((Math.toDegrees(orientationOut[0].toDouble()) + 360.0) % 360.0)
                lastHeadingDeg = azimuthDeg.toFloat()
                hasHeading = true
                _phoneHeading.value = lastHeadingDeg
            }
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
        }
        headingListener = listener
        runCatching { sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME) }
    }

    private fun stopHeadingSensor() {
        headingListener?.let { l ->
            runCatching { sensorManager?.unregisterListener(l) }
        }
        headingListener = null
    }

    /**
     * 开始雷达（广播 + 扫描）
     * @param myUid 当前用户完整 uid，用于排除自己
     * @param myName 当前用户昵称（广播给其他设备展示）
     * @param isAdmin 当前用户是否管理员
     */
    fun startScan(myUid: String?, myName: String?, isAdmin: Boolean) {
        if (_isScanning.value) return

        appContext ?: return
        currentMyUid = myUid
        currentMyName = myName
        currentIsAdmin = isAdmin

        _isScanning.value = true
        _scanError.value = null
        _radarUsers.value = emptyList()
        _onlinePeers.value = emptyMap()
        // 与其它访问点共用同一把监视器：避免"读取/合并正进行时被清空"
        synchronized(cachedScanResults) { cachedScanResults.clear() }
        bleDevices.clear()
        _blePeers.value = emptySet()
        synchronized(deviceTechnologies) { deviceTechnologies.clear() }
        peerGeo.clear()
        fetchingAvatarUids.clear()
        fetchFailedAt.clear()
        lastChannelReportAt.clear()
        rssiHistory.clear()
        smoothedRssi.clear()
        smoothedDistance.clear()
        directionBins.clear()
        deviceTrend.clear()
        distanceHistory.clear()
        _radarDirection.value = null
        hasHeading = false
        startHeadingSensor()
        // profileCache 有意保留：重新进入雷达页无需重新请求服务端头像

        startRadarAdvertising(myUid, myName, isAdmin)
        startBleScanInternal()

        // 屏蔽名单变化 → 立刻重建广播并安排「解除」单播：
        // 否则"刚拉黑/刚解除"要等下次开启雷达才写进广播，对方在这期间仍会看到（或一直看不到）本机
        blockWatchJob?.cancel()
        blockWatchJob = CoroutineScope(Dispatchers.IO).launch {
            var prev: Set<String>? = null
            RadarBlockStore.blocked.collect { cur ->
                val old = prev
                prev = cur
                if (old == null || old == cur) return@collect // 首帧只作基线
                // 新拉黑的：清掉可能残留的待解除通知
                (cur - old).forEach { recentlyUnblocked.remove(it) }
                // 刚解除的：进入待通知队列（局域网 UNBLOCK 单播，补发数轮抗丢包）。
                // BLE 侧不用额外动作：广播重建后指纹消失，对端自己就能判定解除
                (old - cur).forEach { recentlyUnblocked[it] = UNBLOCK_NOTICE_ROUNDS }
                android.util.Log.d("RadarScanner", "屏蔽名单变化 ${old.size}->${cur.size}，重建雷达广播")
                if (_isScanning.value) refreshAdvertising()
            }
        }

        // 并行启用局域网发现通道：UDP 广播 + NSD/mDNS（均静默失败，不影响 BLE）
        RadarUdpChannel.initialize(appContext!!)
        RadarNsdChannel.initialize(appContext!!)
        RadarUdpChannel.onDeviceFound = { uid, asciiName, admin, geo, greeting, host ->
            onChannelDeviceFound(uid, asciiName, admin, "UDP", geo, greeting, host)
        }
        RadarNsdChannel.onDeviceFound = { uid, nsdName, admin, geo, greeting, host ->
            onChannelDeviceFound(uid, nsdName, admin, "NSD", geo, greeting, host)
        }
        RadarChat.init(appContext!!)
        CoroutineScope(Dispatchers.IO).launch {
            RadarChat.startServer(appContext!!, myUid.orEmpty(), myName ?: "")
        }
        startLocationUpdates()
        RadarUdpChannel.start(myUid, myName, isAdmin, { myGeo })
        RadarNsdChannel.start(myUid, myName, isAdmin, { myGeo })

        scanJob?.cancel()
        scanJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                performScan()
                delay(SCAN_INTERVAL_MS)
            }
        }
    }

    /**
     * 停止雷达
     */
    fun stopScan() {
        _isScanning.value = false
        // 在线对端表随扫描停止清空：私聊页据此把输入框切回不可用
        _onlinePeers.value = emptyMap()
        // 定向留言的 device 缓存一并清掉（服务端由 RadarChat.stopServer → BleGreetingTransport 关闭）
        bleDevices.clear()
        _blePeers.value = emptySet()
        scanJob?.cancel()
        scanJob = null
        RadarUdpChannel.stop()
        RadarNsdChannel.stop()
        RadarChat.stopServer()
        stopBleScan()
        stopRadarAdvertising()
        blockWatchJob?.cancel()
        blockWatchJob = null
        stopHeadingSensor()
        stopLocationUpdates()
        _radarDirection.value = null
        // 对端屏蔽集合是运行期学到的，雷达停下后清掉，下次启动重新学习
        RadarBlockStore.clearPeerBlocks()
        // 运行期状态一起收掉：待解除通知队列 + 广播存活标记
        recentlyUnblocked.clear()
        advertisingActive = false
        advertiseAttempt = 0
    }

    /**
     * 多通道桥接：NSD/UDP 通道发现设备时由通道回调进入。
     * 与 BLE 结果写同一 cachedScanResults（键=fullUid），合并 technologies；
     * 无 RSSI 通道距离沿用已有条目的 BLE 估算，首次出现则显示「同网络」。
     */
    internal fun onChannelDeviceFound(
        fullUid: String,
        name: String?,
        isAdmin: Boolean,
        tech: String,
        geo: RadarGeo?,
        // ⚠️ 已弃用（2026-10-24 擦肩留言移除）：UDP/NSD 通道层对旧版本广播仍解析出留言，
        // 保留参数兼容签名但不再使用（记录/通知均已 uid-only）
        @Suppress("UNUSED_PARAMETER") greeting: String?,
        host: String?
    ) {
        val myUidClean = currentMyUid?.filter { it.isLetterOrDigit() }
        if (myUidClean != null && fullUid == myUidClean) return
        if (fullUid.isBlank()) return
        if (geo != null) peerGeo[fullUid] = geo
        if (!host.isNullOrBlank()) peerHost[fullUid] = host
        // 双向屏蔽：被屏蔽（本机屏蔽或对端屏蔽本机）的 uid 不进入附近列表/通知/捕获记录
        val ctx0 = appContext
        if (ctx0 != null && RadarBlockStore.isHidden(ctx0, fullUid)) return
        // 限频：同一 uid 2.5s 内的重复上报直接忽略（NSD 周期重播/UDP 3s 广播会高频触发）
        val nowMs = System.currentTimeMillis()
        if (nowMs - (lastChannelReportAt[fullUid] ?: 0L) < 2_500L) return
        lastChannelReportAt[fullUid] = nowMs

        val techSet = synchronized(deviceTechnologies) {
            deviceTechnologies.getOrPut(fullUid) { mutableSetOf() }.add(tech)
            deviceTechnologies[fullUid]!!.toSet().toList()
        }

        val hasProfile = profileCache.containsKey(fullUid)
        // 雷达通知 + 捕获记录：同一 uid 每天只触发一次；当天重复发现仅更新附近列表。
        // 记录页长按记录可「允许今日再次通知」（授权 20 秒后由 performScan 清除当日去重）
        val shouldNotify = captureDayMap[fullUid] != todayKey()
        var resolvedName: String? = null
        var resolvedAvatar: String? = null
        synchronized(cachedScanResults) {
            val existing = cachedScanResults[fullUid]
            val cached = profileCache[fullUid]
            // ⚠️ 广播名会截断（UDP take(16)/BLE 9~13B），不能当权威（2026-10-24 用户口径：
            // 杜绝昵称传输依赖，解析不出用 UID）。优先级：云资料缓存 → 预设 → 对端档案全名
            // → 历史条目里的非截断名 → 广播名（仅无任何本地参考时）→ UID 兜底。
            // 广播名若与本地全名前缀一致即为截断值，弃用。
            val profileName = appContext?.let { RadarPeerStore.load(it)[fullUid] }?.let {
                it.remark?.takeIf { r -> r.isNotBlank() } ?: it.name.takeIf { n -> n.isNotBlank() }
            }
            val broadcastName = name?.takeIf { it.isNotBlank() }
            val truncated = broadcastName != null && profileName != null &&
                profileName.length > broadcastName.length &&
                profileName.startsWith(broadcastName)
            val finalNameCandidate: String? = cached?.second
                ?: presetNameFor(fullUid, isAdmin)
                ?: profileName
                ?: existing?.name?.takeIf { it != "同网络用户" && it != broadcastName }
                ?: if (truncated) null else broadcastName
            val finalName: String = finalNameCandidate ?: fullUid
            val finalAvatar = cached?.first
                ?: presetAvatarFor(fullUid, isAdmin)
                ?: existing?.avatarUrl
                ?: ""
            cachedScanResults[fullUid] = RadarUser(
                deviceId = fullUid,
                name = finalName,
                avatarUrl = finalAvatar,
                distanceMeters = existing?.distanceMeters ?: 0.0,
                distanceText = existing?.distanceText ?: "同网络",
                technologies = techSet,
                rssi = existing?.rssi ?: 0,
                isAdmin = isAdmin || (existing?.isAdmin ?: false),
                lastSeenAt = System.currentTimeMillis(),
                trend = deviceTrend[fullUid] ?: RadarTrend.Steady,
                hostAddress = host ?: existing?.hostAddress,
            )
            resolvedName = finalName
            resolvedAvatar = finalAvatar
        }
        // 对端档案持久化：私聊历史会话在对方离线时仍能显示昵称与头像（占位名不落盘）
        appContext?.let {
            RadarPeerStore.upsert(
                it,
                fullUid,
                resolvedName?.takeIf { n -> n != "同网络用户" },
                resolvedAvatar?.takeIf { a -> a.isNotBlank() }
            )
        }
        if (shouldNotify) {
            captureDayMap[fullUid] = todayKey()
            appContext?.let { RadarPrefs.setCaptureDay(it, fullUid, captureDayMap[fullUid]!!) }
            val captureGeo = geo
                CoroutineScope(Dispatchers.IO).launch {
                    appContext?.let { ctx ->
                        // 城市取已反编码缓存（雷达定位时写入 RadarPrefs 并由 Geocoder 补地址）；
                        // 坐标优先对端广播 geo，没有则落本机最近定位（兜底"只有时间没地址"）
                        val lastGeo = RadarPrefs.getLastGeo(ctx)
                        val cachedCity = lastGeo?.city
                        RadarCaptureStore.record(
                            ctx, fullUid, cachedCity,
                            captureGeo?.lat ?: lastGeo?.latitude,
                            captureGeo?.lon ?: lastGeo?.longitude,
                        )
                    }
                }
            maybePostDiscoveryNotification(fullUid, resolvedName)
        }
        if (!hasProfile) fetchUserInfoByUid(fullUid)
    }

    /** 发现提醒（2026-10-24 大减法口径，统一格式：标题「发现毛怪」+ 文本「{名字|UID}在你的附近」）：
     *  - 应用**前台** → **Toast**（主线程发出；不受渠道重要级/
     *    悬浮通知权限/POST_NOTIFICATIONS 授权影响，任意页面全局可见）——应用内通知已常态化
     *    （2026-12-16 用户「把应用内也通知常态化，不需要开关了」），不再受开关控制；
     *  - 应用**后台** → 系统通知（radar_discovery_v2 高优先级渠道横幅）。
     *  显示名解析优先级：对端档案（备注/昵称）→ 通道广播名 → **UID 兜底**
     *  （云资料由 fetchUserInfoByUid 异步拉取，下次发现即带昵称）。 */
    private fun maybePostDiscoveryNotification(uid: String, name: String?) {
        val ctx = appContext ?: return
        val app = ctx as? MGAideApplication
        val inForeground = app != null && app.isAppForeground
        if (!RadarPrefs.isNotificationEnabled(ctx)) return
        // ⚠️ isPersistent 只限制**后台系统通知**（页面模式雷达退到后台本来就不扫）；
        // 前台 Toast 与页面模式无关——此前一刀切 return 导致局域网（未开持续雷达）前台也不弹（2026-10-24 修复）
        if (!inForeground && !RadarPrefs.isPersistent(ctx)) return

        // 解析优先级：对端档案（本地全名）→ 云资料缓存 → 通道广播名（截断值）→ UID。
        // 本地全命中 → 立即发；未命中 → 异步拉云资料（服务端按 UID 可查任意用户昵称），
        // 拉到后**再发**（延迟 <1s，蓝牙截断名"千凪Sen"由此变全名"千凪Sennagi"）；
        // 拉不到（未注册/网络差）→ 用现有名字立即发，不因解析失败吞提醒。
        val profileName = RadarPeerStore.load(ctx)[uid]?.let { profile ->
            profile.remark?.takeIf { it.isNotBlank() } ?: profile.name.takeIf { it.isNotBlank() }
        }
        val cloudName = profileCache[uid]?.second?.takeIf { it.isNotBlank() }
        val fallbackName = name?.takeIf { it.isNotBlank() } ?: uid
        val resolvedNow = profileName ?: cloudName
        if (resolvedNow != null) {
            dispatchDiscoveryAlert(ctx, inForeground, uid, resolvedNow)
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            val fetched = runCatching { fetchMgUserInfo(uid).second?.takeIf { it.isNotBlank() } }
                .getOrNull()
            dispatchDiscoveryAlert(ctx, inForeground, uid, fetched ?: fallbackName)
        }
    }

    /** 发出发现提醒（前台 Toast / 后台系统通知）——解析完成后统一从这里走 */
    private fun dispatchDiscoveryAlert(ctx: Context, inForeground: Boolean, uid: String, displayName: String) {
        val text = "${displayName}在你的附近"

        // 应用前台 → Toast（⚠️ 必须主线程发：worker 线程发 Toast 会因无 Looper 抛异常被吞）
        if (inForeground) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                runCatching {
                    android.widget.Toast.makeText(ctx, "发现毛怪 · $text", android.widget.Toast.LENGTH_LONG).show()
                }
            }
            return
        }

        // 应用后台 → 系统通知
        runCatching {
            RadarService.ensureDiscoveryChannel(ctx)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val openIntent = android.app.PendingIntent.getActivity(
                ctx,
                uid.hashCode(),
                ctx.packageManager.getLaunchIntentForPackage(ctx.packageName),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val notification = if (RadarPrefs.getNotificationStyle(ctx) == RadarPrefs.NOTIFICATION_STYLE_LIVE && Build.VERSION.SDK_INT >= 36) {
                val builder = Notification.Builder(ctx, RadarService.DiscoveryChannelId)
                    .setContentTitle("发现毛怪")
                    .setContentText(text)
                    .setSmallIcon(com.sennagiapp.mgaide.R.drawable.mgicon_silhouette)
                    .setColor(0xFFFFB86A.toInt())
                    .setContentIntent(openIntent)
                    .setOngoing(true)
                    .setAutoCancel(true)
                builder.extras.putBoolean("android.requestPromotedOngoing", true)
                runCatching {
                    val m = builder.javaClass.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    m.invoke(builder, true)
                }.getOrNull()
                builder.build()
            } else {
                NotificationCompat.Builder(ctx, RadarService.DiscoveryChannelId)
                    .setSmallIcon(com.sennagiapp.mgaide.R.drawable.mgicon_silhouette)
                    .setColor(0xFFFFB86A.toInt())
                    .setContentTitle("发现毛怪")
                    .setContentText(text)
                    .setContentIntent(openIntent)
                    .setAutoCancel(true)
                    .build()
            }
            nm.notify("radar_$uid".hashCode(), notification)
        }
    }

    /** 日期键：yyyyMMdd（本地时区），当日去重判定用 */
    private fun todayKey(): Int {
        val c = java.util.Calendar.getInstance()
        return c.get(java.util.Calendar.YEAR) * 10000 +
            (c.get(java.util.Calendar.MONTH) + 1) * 100 +
            c.get(java.util.Calendar.DAY_OF_MONTH)
    }

    /** 消费到期的「允许今日再次通知」授权：清除该 uid 当日去重，并**立即**补发一次捕获
     *  （对方仍在附近时直接通知+记录，不再等下一轮广播/心跳——此前要等 3s 扫描轮循
     *  恰好碰到广播到达才触发，前台时还会被通知抑制，表现为"点了没反应"） */
    private fun processAllowAgainQueue() {
        val ctx = appContext ?: return
        if (allowAgainMap.isEmpty()) return
        val now = System.currentTimeMillis()
        val dueUids = allowAgainMap.entries.filter { it.value <= now }.map { it.key }
        dueUids.forEach { uid ->
            allowAgainMap.remove(uid)
            captureDayMap.remove(uid)
            RadarPrefs.removeCaptureDay(ctx, uid)
            RadarPrefs.removeAllowAgain(ctx, uid)
            // 对方仍在附近（15s 内见过广播）→ 立即补发一次捕获：记录 + 提醒（2026-10-24 简化后
            // 通知/记录都是 uid-only，不存在"等留言"的前置，蓝牙/局域网同一路径）
            val user = synchronized(cachedScanResults) { cachedScanResults[uid] }
            if (user != null && now - user.lastSeenAt <= ENTRY_STALE_MS) {
                captureDayMap[uid] = todayKey()
                RadarPrefs.setCaptureDay(ctx, uid, captureDayMap[uid]!!)
                CoroutineScope(Dispatchers.IO).launch {
                    appContext?.let { ctx ->
                        val lastGeo = RadarPrefs.getLastGeo(ctx)
                        val cachedCity = lastGeo?.city
                        // myGeo 未就绪（冷启动首帧前）时落本机最近定位兜底
                        RadarCaptureStore.record(
                            ctx, uid, cachedCity,
                            myGeo?.lat ?: lastGeo?.latitude,
                            myGeo?.lon ?: lastGeo?.longitude,
                        )
                    }
                }
                maybePostDiscoveryNotification(uid, user.name)
            }
        }
    }

    /** 记录页授权「允许今日再次通知」：20 秒后生效（performScan 轮询消费） */
    fun allowNotifyAgain(uid: String, effectiveAtMs: Long) {
        if (uid.isBlank()) return
        allowAgainMap[uid] = effectiveAtMs
        appContext?.let { RadarPrefs.setAllowAgainAt(it, uid, effectiveAtMs) }
    }

    private fun performScan() {
        processAllowAgainQueue()
        val now = System.currentTimeMillis()
        val staleIds = mutableListOf<String>()
        val users = synchronized(cachedScanResults) {
            cachedScanResults.values.toList()
        }

        // 过滤超时未更新的结果
        users.forEach { user ->
            if (now - user.lastSeenAt > ENTRY_STALE_MS) {
                staleIds.add(user.deviceId)
            }
        }
        // 屏蔽名单：本机屏蔽的（含屏蔽前已进入缓存的）与「对端屏蔽本机」的条目一并剔除，
        // 让附近 / 私聊 / 记录任一处都看不到；同时把「已屏蔽你」通知重发给对端
        appContext?.let { ctx ->
            users.forEach { user ->
                if (user.deviceId !in staleIds && RadarBlockStore.isHidden(ctx, user.deviceId)) {
                    staleIds.add(user.deviceId)
                }
            }
            notifyPeerBlockStates(ctx)
        }
        if (staleIds.isNotEmpty()) {
            synchronized(cachedScanResults) {
                staleIds.forEach { cachedScanResults.remove(it) }
            }
            // 同步清理该设备的滤波状态，避免下次出现时带着旧数据
            staleIds.forEach { id ->
                rssiHistory.remove(id)
                smoothedRssi.remove(id)
                smoothedDistance.remove(id)
                directionBins.remove(id)
                deviceTrend.remove(id)
                distanceHistory.remove(id)
                peerGeo.remove(id)
                synchronized(deviceTechnologies) { deviceTechnologies.remove(id) }
            }
        }

        // 广播看门狗：广播因任何原因没起来（重启失败/被系统掐掉）时补一次。
        // 没有它，一次重启失败就等于"本机从所有人的雷达里永久消失"，界面上还完全看不出来
        if (!advertisingActive && now - lastAdvertiseAttemptAt > ADVERTISE_WATCHDOG_COOLDOWN_MS) {
            // 蓝牙关闭时 lastAdvertiseAttemptAt 保持 0，这里只静默轮询，不刷日志
            if (lastAdvertiseAttemptAt != 0L) android.util.Log.w("RadarScanner", "广播未激活，看门狗重启")
            startRadarAdvertising(currentMyUid, currentMyName, currentIsAdmin)
        }

        // BLE 扫描活性看门狗：部分 ROM 会在无错误、无回调的情况下悄悄停掉扫描——
        // 表现为雷达页一直刷不出新对端，只有退出页面重进（重走 startScan）才恢复。
        // 30 秒没有任何广播到达就重启扫描，与广播看门狗同款思路
        if (_isScanning.value && lastBleResultAt != 0L && now - lastBleResultAt > BLE_SCAN_WATCHDOG_MS) {
            android.util.Log.w("RadarScanner", "BLE 扫描 ${BLE_SCAN_WATCHDOG_MS / 1000}s 无结果，看门狗重启扫描")
            lastBleResultAt = now // 先重置再重启：重启后仍无结果则 30s 后会再次尝试
            stopBleScan()
            startBleScanInternal()
        }

        // 按距离排序
        val visibleUsers = (users - staleIds.let { ids -> users.filter { it.deviceId in ids } }.toSet())
            .sortedBy { it.distanceMeters }
        _radarUsers.value = visibleUsers
        // 在线对端表（私聊页实时判可达用）：只保留有局域网地址的
        _onlinePeers.value = visibleUsers
            .mapNotNull { u -> u.hostAddress?.takeIf { it.isNotBlank() }?.let { u.deviceId to it } }
            .toMap()

        // 指向估算：指向最近的有 BLE 距离数据的设备
        val nearest = _radarUsers.value.firstOrNull { it.distanceText.isBlank() }
        _radarDirection.value = if (nearest != null) computeDirection(nearest.deviceId) else null

        // 应用在前台期间持续清空发现通知冷却表：前台发现了也不会占掉后台的通知额度，
        // 刷新通道诊断计数
        _channelStats.value = ChannelStats(
            bleResults = bleResultCount,
            udpSent = RadarUdpChannel.sentCount,
            udpReceived = RadarUdpChannel.receivedCount,
            nsdResolved = RadarNsdChannel.resolvedCount
        )
    }

    /**
     * 把本机对某 uid 的屏蔽状态单播告知对端（局域网）：对端据此不再展示本机。
     *
     * - 仍在屏蔽的：靠每轮心跳维持（对端 TTL 20s，丢几轮也不影响）；
     * - 刚解除的：一次性事件，必须主动重发 [UNBLOCK_NOTICE_ROUNDS] 轮，否则对端要等 TTL 才知道。
     */
    private fun notifyPeerBlockStates(ctx: Context) {
        val myUid = currentMyUid ?: return

        RadarBlockStore.snapshot(ctx).forEach { uid ->
            val host = peerHost[uid] ?: return@forEach
            RadarUdpChannel.sendBlockNotice(host, myUid)
        }

        if (recentlyUnblocked.isEmpty()) return
        val iterator = recentlyUnblocked.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            peerHost[entry.key]?.let { RadarUdpChannel.sendUnblockNotice(it, myUid) }
            val left = entry.value - 1
            if (left <= 0) iterator.remove() else entry.setValue(left)
        }
    }

    /**
     * BLE 扫描：无过滤启动 ScanCallback 并解析服务数据填充 cachedScanResults
     */
    private fun startBleScanInternal() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            // 蓝牙不可用不影响 UDP/NSD 局域网通道：同 Wi-Fi 下仍可互相发现
            _scanError.value = "蓝牙未开启：仅局域网通道可用（需与对方在同一 Wi-Fi）"
            return
        }
        if (!hasBluetoothPermission()) {
            _scanError.value = "缺少蓝牙权限，请到系统设置授权"
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _scanError.value = "蓝牙扫描器不可用"
            return
        }
        val myUidSnapshot = currentMyUid

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleBleScanResult(result, myUidSnapshot)
            }

            override fun onScanFailed(errorCode: Int) {
                android.util.Log.e("RadarScanner", "BLE scan failed: $errorCode")
                // 错误码 2（注册失败）通常是此前进程带扫描崩溃泄漏了协议栈注册，开关一次蓝牙即恢复
                _scanError.value = when (errorCode) {
                    2 -> "BLE 注册失败：请关闭再打开一次蓝牙后重试"
                    1 -> "BLE 扫描已在进行中"
                    else -> "BLE 扫描启动失败（错误码 $errorCode）"
                }
            }
        }

        stopBleScan()
        scanCallback = callback
        try {
            // 与名片交换首页扫描一致：null 过滤器 + 手动解析，兼容性最好
            scanner.startScan(null, settings, callback)
        } catch (e: Exception) {
            android.util.Log.e("RadarScanner", "BLE startScan exception", e)
            _scanError.value = "BLE 扫描启动异常：${e.message}"
        }

        // 息屏硬件过滤扫描：无过滤扫描在息屏后会被系统整体停掉（Android 8.1+），
        // 按 a000 服务 UUID 的硬件过滤扫描可持续后台跑（芯片卸载），保住持续雷达的后台发现
        val filteredSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
            .build()
        val filteredCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                handleBleScanResult(result, myUidSnapshot)
            }

            override fun onScanFailed(errorCode: Int) {
                android.util.Log.e("RadarScanner", "BLE filtered scan failed: $errorCode")
            }
        }
        try {
            // ⚠ Windows 端（v0.5.1+）的广播只带 0x16 Service Data、不带 Service UUID 列表
            //   （WinRT publisher 对 ServiceUuids 抛 E_INVALIDARG，见 Windows RadarBleService）。
            //   过滤器因此要同时匹配两种形态：Service UUID 列表（安卓互发现）+
            //   Service Data（Windows 电脑）。setServiceData 空数据 = 匹配该 UUID 的任意载荷。
            scanner.startScan(
                listOf(
                    ScanFilter.Builder().setServiceUuid(RADAR_ADVERTISE_UUID).build(),
                    ScanFilter.Builder().setServiceData(RADAR_ADVERTISE_UUID, byteArrayOf()).build(),
                ),
                filteredSettings,
                filteredCallback
            )
            filteredScanCallback = filteredCallback
        } catch (e: Exception) {
            android.util.Log.e("RadarScanner", "BLE filtered startScan exception", e)
        }
    }

    /** 无过滤/过滤两条扫描共用的结果处理：解析 + 缓存 RadarUser */
    private fun handleBleScanResult(result: ScanResult, myUidSnapshot: String?) {
        bleResultCount++
        lastBleResultAt = System.currentTimeMillis()
        val user = buildRadarUserFromScanResult(result, myUidSnapshot, RADAR_ADVERTISE_UUID) ?: return
        synchronized(cachedScanResults) {
            cachedScanResults[user.deviceId] = user
        }
        // 定向留言 BLE 投递用：缓存最近一次广播的 BluetoothDevice（connectGatt 需要原始对象）
        registerBleDevice(user.deviceId, result.device)
        // 异步补全头像/昵称（从毛怪俱乐部服务端按 UID 查询）
        fetchUserInfoByUid(user.deviceId)
        // 单蓝牙模式：与 UDP/NSD 路径对齐——发现新对端时走同一条"发现毛怪"管线（通知+捕获记录），
        // 走 onChannelDeviceFound（内含当日去重 / 屏蔽过滤 / 通知前景抑制，与网络路径行为一致）
        onChannelDeviceFound(
            fullUid = user.deviceId,
            name = user.name,
            isAdmin = user.isAdmin,
            tech = "BLE",
            geo = null,
            greeting = null,
            host = null
        )
    }

    /** 对端屏蔽指纹命中本机 = 对方屏蔽了本机（与扫描回调同判定口径） */
    private fun isHiddenByPeer(peerUid: String): Boolean {
        val tokens = peerBlockTokens[peerUid] ?: return false
        val myFingerprint = RadarBlockStore.bleBlockTokens(appContext ?: return false)
        if (myFingerprint == RadarBlockStore.BLE_EMPTY_SENTINEL) return false
        return tokens.split('|').any { it.isNotBlank() && it == myFingerprint }
    }

    private fun stopBleScan() {
        val cb = scanCallback
        if (cb != null) {
            try {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
            } catch (e: Exception) {
                // ignore
            }
            scanCallback = null
        }
        val fcb = filteredScanCallback
        if (fcb != null) {
            try {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(fcb)
            } catch (e: Exception) {
                // ignore
            }
            filteredScanCallback = null
        }
    }

    /**
     * 本机广播：让其他开着雷达/名片交换的设备发现本机
     * 广播数据格式与 NearbyCardTransport 完全一致
     */
    private fun startRadarAdvertising(myUid: String?, myName: String?, isAdmin: Boolean) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) return
        if (!hasAdvertisePermission()) return

        val advertiser = adapter.bluetoothLeAdvertiser ?: return
        val fullUid = (myUid ?: "").filter { it.isLetterOrDigit() }.take(10)
        if (fullUid.isEmpty()) return

        // ⚠️ 中文名支持（2026-10-24 用户反馈"千凪Sennagi"只剩"Sennagi"）：旧实现
        // filter { it.code in 32..126 } 会把非 ASCII（中文）整段滤掉——那是 31 字节
        // 广播上限下的粗暴压缩。实际预算：payload = 31 − Flags(3) − Service UUID AD(5)
        // − Service Data 头(5) = 18 字节，扣 uid 与分隔符后给名字 9~13 字节——
        // "千凪Sennagi"(UTF-8 13B) 恰好装得下。按 UTF-8 字节逐字符累积截断
        // （不切断多字节字符），并过滤会破坏 "uid|name|0|admin" 格式的分隔符。
        val nameBudget = (18 - fullUid.toByteArray(Charsets.UTF_8).size - 4).coerceIn(0, 13)
        val sanitizedName = (myName ?: "")
            .replace("|", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .filter { it.code >= 32 }
        val nameBuilder = StringBuilder()
        var nameBytesUsed = 0
        for (ch in sanitizedName) {
            val charBytes = ch.toString().toByteArray(Charsets.UTF_8).size
            if (nameBytesUsed + charBytes > nameBudget) break
            nameBuilder.append(ch)
            nameBytesUsed += charBytes
        }
        val adminFlag = if (isAdmin) "1" else "0"
        val deviceData = "$fullUid|$nameBuilder|0|$adminFlag".toByteArray(Charsets.UTF_8)

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            // 可连接广播：名片交换（NearbyCardTransport）需要对端能 connectGatt 直接连过来；
            // 非连接广播（ADV_NONCONN_IND）会直接忽略连接请求
            .setConnectable(true)
            .setTimeout(0)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(RADAR_ADVERTISE_UUID)
            .addServiceData(RADAR_ADVERTISE_UUID, deviceData)
            .build()

        // 屏蔽指纹走扫描响应（独立的第二个 31 字节包），**永远带**（名单为空时带哨兵 "-"）：
        // 主包字节与旧版完全一致，彻底避免 ADVERTISE_FAILED_DATA_TOO_LARGE（主包已接近上限）；
        // 而"永远带"才能让对端区分「已解除」与「没收到广播」——见 RadarBlockStore.BLE_EMPTY_SENTINEL。
        val blockTokens = appContext?.let { RadarBlockStore.bleBlockTokens(it) }
            ?: RadarBlockStore.BLE_EMPTY_SENTINEL
        val blockScanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .addServiceData(RADAR_BLOCK_UUID, blockTokens.toByteArray(Charsets.UTF_8))
            .build()

        stopRadarAdvertising()
        advertisingActive = false
        val useScanResponse = scanResponseSupported
        radarAdvertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                advertisingActive = true
                advertiseAttempt = 0
                android.util.Log.d("RadarScanner", "雷达广播启动成功（屏蔽指纹: $blockTokens）")
            }

            override fun onStartFailure(errorCode: Int) {
                advertisingActive = false
                // 1=包太大 2=广告位被占 5=能力不支持 → 是"双包"本身的问题，永久降级单包；
                // 3=ALREADY_STARTED（stop 还没落地）4=内部错误 → 时序问题，保留双包重试
                if (useScanResponse && errorCode in SCAN_RESPONSE_FATAL_CODES) {
                    scanResponseSupported = false
                    android.util.Log.w("RadarScanner", "机型不支持双包广播($errorCode)，永久降级单包")
                }
                android.util.Log.w("RadarScanner", "雷达广播启动失败 code=$errorCode，准备重试")
                scheduleAdvertiseRetry(myUid, myName, isAdmin)
            }
        }
        lastAdvertiseAttemptAt = System.currentTimeMillis()
        try {
            if (useScanResponse) {
                advertiser.startAdvertising(settings, data, blockScanResponse, radarAdvertiseCallback)
            } else {
                advertiser.startAdvertising(settings, data, radarAdvertiseCallback)
            }
        } catch (e: Exception) {
            android.util.Log.e("RadarScanner", "雷达广播异常", e)
            advertisingActive = false
            scheduleAdvertiseRetry(myUid, myName, isAdmin)
        }
    }

    /**
     * 广播启动失败时带退避重试。
     *
     * **这一步不能省**：`stopAdvertising()` 是异步落地的，紧接着 `startAdvertising` 在不少机型上
     * 会返回 `ADVERTISE_FAILED_ALREADY_STARTED(3)`。若不重试，本机广播会彻底哑掉 ——
     * 别人从此永远扫不到本机，且完全看不出错（"关了屏蔽开关对方还是一直看不到我"就是这么来的）。
     */
    private fun scheduleAdvertiseRetry(myUid: String?, myName: String?, isAdmin: Boolean) {
        if (!_isScanning.value) return
        if (advertiseAttempt >= ADVERTISE_MAX_RETRY) {
            android.util.Log.e("RadarScanner", "广播重试 $advertiseAttempt 次仍失败，交给每轮扫描看门狗")
            advertiseAttempt = 0
            return
        }
        advertiseAttempt++
        val backoff = 400L * advertiseAttempt
        CoroutineScope(Dispatchers.IO).launch {
            delay(backoff)
            if (_isScanning.value && !advertisingActive) startRadarAdvertising(myUid, myName, isAdmin)
        }
    }

    /**
     * 屏蔽名单变化后重建广播（用户刚拉黑/解除时不必等下次开启雷达）。
     * 先停再起之间留 300ms，降低 ADVERTISE_FAILED_ALREADY_STARTED 概率（失败也有重试兜底）。
     */
    fun refreshAdvertising() {
        if (!_isScanning.value) return
        val uid = currentMyUid
        val name = currentMyName
        val admin = currentIsAdmin
        CoroutineScope(Dispatchers.IO).launch {
            delay(300)
            if (_isScanning.value) startRadarAdvertising(uid, name, admin)
        }
    }

    private fun stopRadarAdvertising() {
        val cb = radarAdvertiseCallback
        if (cb != null) {
            try {
                bluetoothAdapter?.bluetoothLeAdvertiser?.stopAdvertising(cb)
            } catch (e: Exception) {
                // ignore
            }
            radarAdvertiseCallback = null
        }
    }

    private fun hasBluetoothPermission(): Boolean {
        val ctx = appContext ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun hasAdvertisePermission(): Boolean {
        val ctx = appContext ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
    }

    // 预置账号（管理员/LiHuuu 等）的昵称头像以远端 DevU.json 缓存为准，不再硬编码账号
    private fun presetAccountFor(fullUid: String): com.sennagiapp.mgaide.data.account.PresetAccount? {
        val ctx = appContext ?: return null
        return runCatching {
            com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(ctx, fullUid)
        }.getOrNull()
    }

    private fun presetAvatarFor(fullUid: String, isAdmin: Boolean): String? =
        presetAccountFor(fullUid)?.avatarUrl
            ?: if (isAdmin) "https://cdn.lightxi.com/cloudreve/uploads/2026/01/15/ffyYzxDk_icon_or.png" else null

    private fun presetNameFor(fullUid: String, isAdmin: Boolean): String? =
        presetAccountFor(fullUid)?.title ?: if (isAdmin) "管理员" else null

    // ── iOS 单向发现的现场诊断 ────────────────────────────────────────────────
    // iOS 广播的可见内容因机型/系统版本/前后台而异，光看代码猜不准，必须能现场看到
    // "安卓到底收到了什么"。两条日志都按设备/uid 节流，避免刷屏。
    private val unrecognizedLogAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val identifiedLogAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private const val UNRECOGNIZED_LOG_COOLDOWN_MS = 30_000L
    private const val IDENTIFIED_LOG_COOLDOWN_MS = 60_000L

    /** 带了本地名但没被认成同伴的广播：现场核对 iOS 广播格式用 */
    private fun logUnrecognizedAdvertisement(
        scanResult: android.bluetooth.le.ScanResult,
        scanRecord: android.bluetooth.le.ScanRecord
    ) {
        val name = scanRecord.deviceName
        // 绝大多数 BLE 设备没有本地名，这类直接跳过，只记"看起来像我们的人"
        if (name.isNullOrBlank()) return
        val addr = scanResult.device?.address.orEmpty()
        val now = System.currentTimeMillis()
        if (now - (unrecognizedLogAt[addr] ?: 0L) < UNRECOGNIZED_LOG_COOLDOWN_MS) return
        unrecognizedLogAt[addr] = now
        android.util.Log.d(
            "RadarScanner",
            "未识别广播: name=$name uuids=${scanRecord.serviceUuids} " +
                "svcData=${scanRecord.serviceData?.keys} addr=$addr"
        )
    }

    /** 认出同伴：区分安卓 Service Data / iOS Local Name 两条来源，便于核对 iOS 端是否真的在广播 */
    private fun noteIdentifiedPeer(
        scanRecord: android.bluetooth.le.ScanRecord,
        identity: RadarBleIdentity
    ) {
        val now = System.currentTimeMillis()
        if (now - (identifiedLogAt[identity.uid] ?: 0L) < IDENTIFIED_LOG_COOLDOWN_MS) return
        identifiedLogAt[identity.uid] = now
        val source = if (scanRecord.getServiceData(RADAR_ADVERTISE_UUID) != null) "ServiceData" else "LocalName"
        android.util.Log.d(
            "RadarScanner",
            "识别同伴: uid=${identity.uid} source=$source truncated=${identity.truncated} " +
                "uuids=${scanRecord.serviceUuids}"
        )
    }

    /**
     * 从 BLE ScanResult 构建 RadarUser
     * 接受 MGAide Service Data，以及携带服务 UUID 的 iOS Local Name 广播。
     * @param myUid 当前用户完整 uid，用于排除自己
     */
    fun buildRadarUserFromScanResult(
        scanResult: ScanResult,
        myUid: String?,
        advertiseUuid: ParcelUuid
    ): RadarUser? {
        val rssi = scanResult.rssi
        val scanRecord = scanResult.scanRecord ?: return null

        val identity = RadarBleIdentity.fromAdvertisement(
            serviceData = scanRecord.getServiceData(advertiseUuid),
            // iOS 只广播 Local Name（Service UUID 在 Apple 私有 overflow 区，安卓读不到），
            // 因此这里不能要求出现服务 UUID，见 RadarBleIdentity 的注释
            localName = scanRecord.deviceName
        )
        if (identity == null) {
            logUnrecognizedAdvertisement(scanResult, scanRecord)
            return null
        }
        val fullUid = identity.uid
        val shortName = identity.name
        val remoteIsAdmin = identity.isAdmin
        noteIdentifiedPeer(scanRecord, identity)

        // 排除自己
        val myUidClean = myUid?.filter { it.isLetterOrDigit() }
        val myShortUid = myUid?.takeLast(5)?.filter { it.isLetterOrDigit() }
        if (myUidClean != null && (fullUid == myUidClean || (myShortUid != null && fullUid == myShortUid))) return null

        // 对端在扫描响应里广播的屏蔽指纹：命中本机指纹 = 对方屏蔽了本机，本机同步隐藏对方。
        // 必须在 isHidden 判定之前处理：即使本机也屏蔽了对方（双向屏蔽），这条通知仍需续期。
        applyPeerBlockTokens(scanRecord, fullUid, myUid)
        // 记录对端屏蔽指纹（单蓝牙自动投递前用于避免打扰已屏蔽本机的对端）
        scanRecord.getServiceData(RADAR_BLOCK_UUID)?.let { bytes ->
            peerBlockTokens[fullUid] = String(bytes, Charsets.UTF_8)
        }

        // 屏蔽名单（本机屏蔽 / 对端屏蔽）：直接丢弃，不进附近/私聊/记录/通知
        // 放在这里（解析出 uid 之后、任何副作用之前）保证不会有旁路残留
        appContext?.let { if (RadarBlockStore.isHidden(it, fullUid)) return null }

        // 优先使用服务端已缓存的昵称/头像（广播名是 ASCII 截断名，头像广播里没有）
        val cached = profileCache[fullUid]
        val existing = synchronized(cachedScanResults) { cachedScanResults[fullUid] }

        // 名字合并保护：BLE 广播名是 ASCII 过滤的，若已有条目带中文名（NSD/UDP 通道写入），
        // 不用 ASCII 名覆盖
        val existingName = existing?.name
        val betterName = if (existingName?.any { it.code > 126 } == true) existingName else null
        val finalName = when {
            cached != null -> cached.second
            betterName != null -> betterName
            else -> presetNameFor(fullUid, remoteIsAdmin) ?: shortName
        }

        val finalAvatar = when {
            cached != null -> cached.first
            else -> presetAvatarFor(fullUid, remoteIsAdmin) ?: existing?.avatarUrl ?: ""
        }

        // 服务端无缓存时异步查询头像/昵称，下次广播到达即会带上
        if (cached == null) {
            fetchUserInfoByUid(fullUid)
        }

        // 合并本设备已命中的所有通道标签（BLE + NSD/UDP）
        val techSet = synchronized(deviceTechnologies) {
            deviceTechnologies.getOrPut(fullUid) { mutableSetOf() }.add("BLE")
            deviceTechnologies[fullUid]!!.toSet().toList()
        }

        return RadarUser(
            deviceId = fullUid,
            name = finalName,
            avatarUrl = finalAvatar,
            distanceMeters = estimateDistanceFromRssi(fullUid, rssi),
            distanceText = "",
            technologies = techSet,
            rssi = smoothedRssi[fullUid]?.toInt() ?: rssi,
            isAdmin = remoteIsAdmin,
            lastSeenAt = System.currentTimeMillis(),
            trend = deviceTrend[fullUid] ?: RadarTrend.Steady,
            // BLE 重建不抹掉 UDP/NSD 写入的擦肩留言（定向留言补发/捕获都依赖缓存里的这条）
            greeting = existing?.greeting,
            hostAddress = existing?.hostAddress, // BLE 重建不抹掉 UDP/NSD 记录的对方 IP
        )
    }

    /**
     * 处理对端扫描响应里的屏蔽指纹（BLE 版「已屏蔽你 / 已解除屏蔽」通知）。
     *
     * 与 [RadarUdpChannel.sendBlockNotice] / [RadarUdpChannel.sendUnblockNotice] 互补：
     * - 同 Wi-Fi 时走 UDP 单播，可靠；
     * - 只有 BLE（不同 Wi-Fi / 无网络）时走这里。BLE 广播无法定向，只能靠"指纹表里有没有我"表达。
     *
     * **解除是实时的**：对端永远广播 a010（名单为空时是哨兵），所以本机收到它的广播却发现自己不在
     * 指纹表里，就等于对端明确解除了屏蔽 —— 不必等 20 秒 TTL。收到 null（对端没广播 a010 = 旧版本
     * 或不在范围）时什么都不做，避免误清。
     *
     * 两条路径都只是**客户端自觉**：改过的客户端可以无视，和 UDP 那条同级。
     */
    private fun applyPeerBlockTokens(scanRecord: android.bluetooth.le.ScanRecord, peerUid: String, myUid: String?) {
        val raw = scanRecord.getServiceData(RADAR_BLOCK_UUID) ?: return
        if (raw.isEmpty()) return
        val text = String(raw, Charsets.UTF_8)
        // 哨兵 = 对端名单为空，直接解除
        if (text == RadarBlockStore.BLE_EMPTY_SENTINEL) {
            RadarBlockStore.clearPeerBlock(peerUid)
            return
        }
        val myToken = RadarBlockStore.uidToken(myUid.orEmpty())
        if (myToken.isEmpty()) return
        if (text.split(',').any { it.trim() == myToken }) {
            RadarBlockStore.notePeerBlockedMe(peerUid)
        } else {
            // 对端正在广播、名单里却没有我 → 已解除屏蔽
            RadarBlockStore.clearPeerBlock(peerUid)
        }
    }

    /**
     * RSSI 平滑 + 连续距离估算
     *
     * 两层处理：
     * 1. 中值滤波：取最近 5 个样本的中值，滤掉单帧尖刺（人体走动/反射引起 ±10dB 突跳）
     * 2. EMA 平滑：α=0.3 指数移动平均，进一步压制抖动且保持响应速度
     *
     * 距离换算用对数路径损耗模型，参数按实机实测校准（原分档模型偏大约 2 倍）。
     */
    private fun estimateDistanceFromRssi(deviceId: String, rssi: Int): Double {
        if (rssi == 0 || rssi == 127) return smoothedDistance[deviceId] ?: MAX_DISTANCE_M

        // 1. 中值滤波（该 deque 会被 BLE/UDP/NSD 多条回调线程同时读写，
        //    ArrayDeque 非线程安全：addLast 与 sorted 并发会抛 ConcurrentModificationException）
        val history = rssiHistory.getOrPut(deviceId) { ArrayDeque() }
        val median = synchronized(history) {
            history.addLast(rssi)
            while (history.size > RSSI_HISTORY_MAX) history.removeFirst()
            history.sorted()[history.size / 2]
        }

        // 2. EMA 平滑
        val prev = smoothedRssi[deviceId]
        val ema = if (prev == null) median.toDouble() else prev * (1 - EMA_ALPHA) + median * EMA_ALPHA
        smoothedRssi[deviceId] = ema

        // 3. 对数路径损耗模型换算距离 + 实测校准系数
        val distance = (Math.pow(10.0, (RSSI_AT_1M - ema) / (10.0 * PATH_LOSS_N)) * DISTANCE_CALIBRATION)
            .coerceIn(MIN_DISTANCE_M, MAX_DISTANCE_M)
        smoothedDistance[deviceId] = distance

        // 4. 指向估算采样：把该样本按"当时手机朝向"记入对应罗盘桶
        if (hasHeading) {
            val bins = directionBins.getOrPut(deviceId) {
                // 写时复制：扫描循环线程会并发遍历这些桶做平均（见声明处说明）
                Array(HEADING_BINS) { java.util.concurrent.CopyOnWriteArrayList<Double>() }
            }
            val bin = ((lastHeadingDeg % 360f + 360f) % 360f / (360f / HEADING_BINS)).toInt()
                .coerceIn(0, HEADING_BINS - 1)
            val list = bins[bin]
            list.add(ema)
            // MutableList.removeFirst() 在 Kotlin 2.x 编译为 java.util.List 的 Java 21 方法，
            // Android 11 等旧核心库没有它（NoSuchMethodError 闪退），必须用 removeAt(0)
            while (list.size > BIN_SAMPLE_CAP) list.removeAt(0)
        }

        // 5. 趋势：与 4-8 秒前的距离比较（热冷指示）；deque 同样跨线程，加锁保护
        val distHist = distanceHistory.getOrPut(deviceId) { ArrayDeque() }
        val now = System.currentTimeMillis()
        val oldSample = synchronized(distHist) {
            distHist.addLast(now to distance)
            while (distHist.size > 24 || (distHist.isNotEmpty() && now - distHist.first().first > 20_000)) {
                distHist.removeFirst()
            }
            distHist.firstOrNull { now - it.first >= 4_000 }
        }
        deviceTrend[deviceId] = when {
            oldSample == null || abs(oldSample.second - distance) < TREND_DELTA_M -> RadarTrend.Steady
            oldSample.second > distance -> RadarTrend.Approaching
            else -> RadarTrend.Receding
        }

        return distance
    }

    /** 广播身份等内容变化后重启局域网通道（BLE 广播不受影响） */
    fun refreshChannels() {
        if (!_isScanning.value) return
        val uid = currentMyUid ?: return
        RadarUdpChannel.stop()
        RadarNsdChannel.stop()
        RadarUdpChannel.start(uid, currentMyName, currentIsAdmin, { myGeo })
        RadarNsdChannel.start(uid, currentMyName, currentIsAdmin, { myGeo })
    }

    /**
     * 雷达广播身份刷新（登录/登出时调用）：更新 uid/昵称并重启局域网通道。
     * 雷达未在运行时仅记录身份，下次 startScan 生效。
     */
    fun updateRadarIdentity(uid: String, name: String?, isAdmin: Boolean) {
        currentMyUid = uid
        currentMyName = name
        currentIsAdmin = isAdmin
        // 私聊发送方身份同步（服务端不重启）
        RadarChat.updateIdentity(uid, name ?: "")
        if (!_isScanning.value) return
        RadarUdpChannel.stop()
        RadarNsdChannel.stop()
        RadarUdpChannel.start(uid, name, isAdmin, { myGeo })
        RadarNsdChannel.start(uid, name, isAdmin, { myGeo })
    }

    fun trendFor(deviceId: String): RadarTrend = deviceTrend[deviceId] ?: RadarTrend.Steady

    // ===== GPS 定位：雷达页打开期间监听（5s 间隔），未授权定位/未开定位服务时静默跳过 =====
    private fun hasFineLocationPermission(): Boolean {
        val ctx = appContext ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private var lastCityResolveAtMs = 0L

    private var lastCityResolveKey = ""

    /**
     * 缓存地址缺细节时用 Geocoder 反编码补一次（后台线程，成功写回 RadarPrefs）。
     * 2026-11-06 修"记录只有时间没有地址"时只取了 Address.locality，把 10-24 之前
     * 「广东省广州市荔湾区…」的街道级完整地址降级成了「广州市」；现在按旧版
     * getAddressLine(0) 口径恢复，并且已写进缓存的市级地址也会被重新反编码升级一次。
     * 节流：全局 10s 下限、同坐标 30s 内不重复。
     */
    private fun resolveCityIfBlank(ctx: Context, latitude: Double, longitude: Double) {
        val last = RadarPrefs.getLastGeo(ctx) ?: return
        // 只有街道级完整地址才跳过；空地址 / 只到市级（旧缓存）都要重编
        if (!RadarCaptureStore.isRoughAddress(last.city)) return
        val now = System.currentTimeMillis()
        if (now - lastCityResolveAtMs < 10_000L) return
        val key = "%.4f,%.4f".format(latitude, longitude)
        if (key == lastCityResolveKey && now - lastCityResolveAtMs < 30_000L) return
        lastCityResolveAtMs = now
        lastCityResolveKey = key
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val address = RadarCaptureStore.resolveDetailedAddress(ctx, latitude, longitude)
                if (!address.isNullOrBlank()) {
                    RadarPrefs.setLastGeo(ctx, latitude, longitude, address)
                }
            }
        }
    }

    private fun startLocationUpdates() {
        val ctx = appContext ?: return
        if (!hasFineLocationPermission()) return
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return
        if (!lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) &&
            !lm.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
        ) return
        stopLocationUpdates()
        val listener = android.location.LocationListener { loc ->
            if (loc.latitude != 0.0 || loc.longitude != 0.0) {
                myGeo = RadarGeo(loc.latitude, loc.longitude)
                // 顺手刷新「本机最近一次定位」缓存（内部按移动距离节流，<200m 不写盘）：
                // 记录页/名片都靠它兜底，避免出现「只有时间没有地址」的条目
                RadarPrefs.updateLastGeoFix(ctx, loc.latitude, loc.longitude)
                // 地址被清空（首次定位/异地移动）时用 Geocoder 反编码补回
                resolveCityIfBlank(ctx, loc.latitude, loc.longitude)
            }
        }
        locationListener = listener
        runCatching {
            var registered = false
            for (provider in listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)) {
                if (!lm.isProviderEnabled(provider)) continue
                runCatching {
                    lm.requestLocationUpdates(provider, 5_000L, 1f, listener)
                    registered = true
                }
            }
            if (registered) {
                val last = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                last?.let {
                    if (it.latitude != 0.0 || it.longitude != 0.0) {
                        myGeo = RadarGeo(it.latitude, it.longitude)
                        RadarPrefs.updateLastGeoFix(ctx, it.latitude, it.longitude)
                        // 冷启动兜底定位同样补地址
                        resolveCityIfBlank(ctx, it.latitude, it.longitude)
                    }
                }
            }
        }
    }

    private fun stopLocationUpdates() {
        val lm = appContext?.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
        locationListener?.let { l ->
            runCatching { lm?.removeUpdates(l) }
        }
        locationListener = null
    }

    /** 两点间初始方位角（0=正北，顺时针），小距离下用平面近似足够 */
    private fun initialBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rad = Math.PI / 180.0
        val lat1r = lat1 * rad
        val lat2r = lat2 * rad
        val dLon = (lon2 - lon1) * rad
        val y = kotlin.math.sin(dLon) * kotlin.math.cos(lat2r)
        val x = kotlin.math.cos(lat1r) * kotlin.math.sin(lat2r) -
            kotlin.math.sin(lat1r) * kotlin.math.cos(lat2r) * kotlin.math.cos(dLon)
        return ((Math.atan2(y, x) / rad) + 360.0) % 360.0
    }

    /**
     * 旋转扫描方向估算：对每设备的"朝向桶 RSSI"求最强桶。
     * 覆盖桶数不足、或最强桶对比全局均值提升不明显时返回 null（置信度不够，不乱指）。
     */
    private fun computeDirection(deviceId: String): RadarDirection? {
        // GPS 优先：双方坐标已知时 atan2 给出精确方位，无需旋转扫描
        val my = myGeo
        val peer = peerGeo[deviceId]
        if (my != null && peer != null) {
            val bearing = initialBearing(my.lat, my.lon, peer.lat, peer.lon)
            return RadarDirection(deviceId, bearing.toFloat(), 1f, "GPS")
        }
        val bins = directionBins[deviceId] ?: return null
        var bestBin = -1
        var bestMean = -200.0
        var weightedSum = 0.0
        var sampleTotal = 0
        var coveredBins = 0
        for (bin in 0 until HEADING_BINS) {
            val list = bins[bin]
            if (list.size < 2) continue
            coveredBins++
            val mean = list.average()
            weightedSum += mean * list.size
            sampleTotal += list.size
            if (mean > bestMean) {
                bestMean = mean
                bestBin = bin
            }
        }
        if (bestBin < 0 || coveredBins < DIRECTION_MIN_BINS || sampleTotal < 8) return null
        val overall = if (sampleTotal > 0) weightedSum / sampleTotal else bestMean
        val contrast = (bestMean - overall).coerceAtLeast(0.0)
        val contrastScore = (contrast / DIRECTION_CONTRAST_DB).coerceIn(0.0, 1.0)
        val coverageScore = (coveredBins.toDouble() / DIRECTION_MIN_BINS).coerceIn(0.0, 1.0)
        val confidence = (contrastScore * 0.7 + coverageScore * 0.3).toFloat()
        if (confidence < 0.2f) return null
        val headingDeg = bestBin * (360f / HEADING_BINS) + (180f / HEADING_BINS)
        return RadarDirection(deviceId, headingDeg, confidence, "扫描")
    }

    // ==================== 通过UID获取毛怪俱乐部头像/昵称 ====================

    /**
     * 按 UID 从毛怪俱乐部服务端查询头像与昵称，回填雷达列表
     * 协议与 NearbyCardTransport.fetchMgUserInfo 相同：
     * GET https://2550505.com/post/user/list?uid=$uid&page=1&size=1
     */
    internal fun fetchUserInfoByUid(uid: String) {
        if (uid.isBlank() || uid in fetchingAvatarUids) return
        // 查询失败冷却：服务端故障（如整站 403）时避免每秒多次重试
        if (System.currentTimeMillis() - (fetchFailedAt[uid] ?: 0L) < FETCH_FAIL_COOLDOWN_MS) return
        fetchingAvatarUids.add(uid)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (avatarUrl, nickname) = fetchMgUserInfo(uid)
                if (!avatarUrl.isNullOrBlank() || !nickname.isNullOrBlank()) {
                    // 对端档案持久化（离线会话显示用）
                    appContext?.let { RadarPeerStore.upsert(it, uid, nickname, avatarUrl) }
                    // 写入独立缓存；BLE 广播持续到达时 buildRadarUser 会读取该缓存重建条目
                    if (!avatarUrl.isNullOrBlank() && !nickname.isNullOrBlank()) {
                        profileCache[uid] = Pair(avatarUrl, nickname)
                    }
                    synchronized(cachedScanResults) {
                        val existing = cachedScanResults[uid]
                        if (existing != null) {
                            cachedScanResults[uid] = existing.copy(
                                avatarUrl = avatarUrl ?: existing.avatarUrl,
                                name = nickname ?: existing.name,
                            )
                        }
                    }
                    android.util.Log.d("RadarScanner", "获取到UID=$uid 信息: 头像=$avatarUrl, 昵称=$nickname")
                }
            } catch (e: Exception) {
                android.util.Log.e("RadarScanner", "获取用户信息失败 UID=$uid: ${e.message}")
                fetchFailedAt[uid] = System.currentTimeMillis()
            } finally {
                fetchingAvatarUids.remove(uid)
            }
        }
    }

    /** 按 UID 查 2550505.com 的头像/昵称；雷达回填与账号页「用户模拟」共用 */
    internal suspend fun fetchMgUserInfo(uid: String): Pair<String?, String?> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val url = "https://2550505.com/post/user/list?uid=$uid&page=1&size=1"
        val req = okhttp3.Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        val resp = httpClient.newCall(req).execute()
        val bodyStr = resp.body?.string().orEmpty()

        if (!resp.isSuccessful) {
            // 403/5xx 等不再静默：服务端封锁或接口变更时日志可见
            android.util.Log.e("RadarScanner", "获取用户信息失败 UID=$uid: HTTP ${resp.code}")
            fetchFailedAt[uid] = System.currentTimeMillis()
            return@withContext Pair(null, null)
        }

        val trimmedBody = bodyStr.trim()
        if (!trimmedBody.startsWith("{")) {
            android.util.Log.e("RadarScanner", "获取用户信息失败 UID=$uid: 非 JSON 响应")
            fetchFailedAt[uid] = System.currentTimeMillis()
            return@withContext Pair(null, null)
        }

        val root = com.google.gson.JsonParser().parse(trimmedBody)
        if (!root.isJsonObject) return@withContext Pair(null, null)
        val rootObj = root.asJsonObject

        val code = rootObj.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
        if (code != 0) return@withContext Pair(null, null)

        val list = rootObj.getAsJsonArray("list")
        val firstPost = list?.firstOrNull()?.asJsonObject

        val userObj = firstPost?.getAsJsonObject("user")
            ?: firstPost?.getAsJsonObject("author")

        var avatarUrl: String? = null
        var nickname: String? = null

        if (userObj != null) {
            avatarUrl = findFirstString(userObj, setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head"))
            nickname = findFirstString(userObj, setOf("nickname", "name", "username", "nick", "userName", "user_name"))
        }

        if (avatarUrl.isNullOrBlank()) {
            avatarUrl = findFirstString(rootObj, setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head"))
        }
        if (nickname.isNullOrBlank()) {
            nickname = findFirstString(rootObj, setOf("nickname", "name", "username", "nick", "userName", "user_name"))
        }

        Pair(avatarUrl?.let { normalizeAvatarUrl(it) }, nickname)
    }

    private fun findFirstString(root: com.google.gson.JsonObject, keys: Set<String>): String? {
        for (key in keys) {
            val el = root.get(key)
            if (el != null && el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                val value = el.asString.trim()
                if (value.isNotBlank()) return value
            }
        }
        return null
    }

    private fun normalizeAvatarUrl(raw: String?): String? =
        normalizeRadarAvatarUrl(raw).ifBlank { null }
}
