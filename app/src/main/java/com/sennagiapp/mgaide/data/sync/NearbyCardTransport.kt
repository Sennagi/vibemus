package com.sennagiapp.mgaide.data.sync

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.app.ActivityCompat
import com.sennagiapp.mgaide.data.local.sanitizeExchangedCardMessage
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 近距离名片交换传输管理器
 *
 * 方案：BLE广播发现设备 + BLE GATT传输名片数据
 *
 * 核心思路：
 * 1. BLE广播传递设备ID、名称、确认状态
 * 2. 双方确认后，通过BLE GATT连接传输名片
 *    - 不需要配对！BLE GATT可以直接连接
 *    - 不需要统一WiFi网络！纯蓝牙传输
 * 3. 使用WRITE_NO_RESPONSE模式提高传输速度
 * 4. 使用长特征值支持大数据传输
 */
object NearbyCardTransport {

    // BLE UUIDs
    private val SERVICE_UUID = UUID.fromString("0000a001-0000-1000-8000-00805f9b34fb")
    private val CHARACTERISTIC_UUID = UUID.fromString("0000a002-0000-1000-8000-00805f9b34fb")
    private val ADVERTISE_UUID = ParcelUuid.fromString("0000a000-0000-1000-8000-00805f9b34fb")

    // GATT 超时
    private const val GATT_TIMEOUT = 15000L

    // 应用层分段传输：数据前 4 字节为大端 INT，表示后续 JSON 字节长度
    private const val PACKET_LENGTH_HEADER_SIZE = 4

    private var appContext: Context? = null

    data class NearbyDevice(
        val deviceId: String,
        val deviceName: String,
        val deviceAddress: String,
        val avatarUrl: String = "",
        val isAdmin: Boolean = false,
        val rssi: Int = 0,
        val isSelected: Boolean = false,
        val localLocked: Boolean = false,
        val remoteLocked: Boolean = false,
        val lastSeenAt: Long = System.currentTimeMillis(),
        val firstSeenAt: Long = System.currentTimeMillis()
    )

    /**
     * 主页通道上的一条憨币转账指令。
     * status：request=对方发起 / done=对方已扣款 / fail=对方交易未完成
     */
    data class HomeTransferSignal(
        val status: String,
        val orderId: String,
        val fromUid: String = "",
        val fromName: String = "",
        val amount: String = "",
        val reason: String = "",
        val deviceAddress: String = "",
    )

    // 转账指令统一前缀：与名片 JSON（{ 开头）在同一特征值上互不冲突
    private const val TRANSFER_COMMAND_PREFIX = "CMD:TRANSFER"

    // 状态管理
    private val _discoveredDevices = MutableStateFlow<List<NearbyDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<NearbyDevice>> = _discoveredDevices.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _exchangeState = MutableStateFlow<ExchangeState>(ExchangeState.Idle)
    val exchangeState: StateFlow<ExchangeState> = _exchangeState.asStateFlow()

    private val _bothConfirmedEvent = MutableStateFlow<String?>(null)
    val bothConfirmedEvent: StateFlow<String?> = _bothConfirmedEvent.asStateFlow()

    private val _cardReceivedEvent = MutableStateFlow<IdentityCard?>(null)
    val cardReceivedEvent: StateFlow<IdentityCard?> = _cardReceivedEvent.asStateFlow()

    // 靠近交换弹窗是否打开（用于通知首页停止检测）
    private val _isExchangeSheetOpen = MutableStateFlow(false)
    val isExchangeSheetOpen: StateFlow<Boolean> = _isExchangeSheetOpen.asStateFlow()

    fun setExchangeSheetOpen(isOpen: Boolean) {
        _isExchangeSheetOpen.value = isOpen
        android.util.Log.d("NearbyCard", "弹窗状态变化: isOpen=$isOpen")
    }

    sealed class ExchangeState {
        object Idle : ExchangeState()
        object Discovering : ExchangeState()
        object Connecting : ExchangeState()
        object Exchanging : ExchangeState()
        object Success : ExchangeState()
        data class Error(val message: String) : ExchangeState()
    }

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothManager: BluetoothManager? = null

    private var advertiseCallback: AdvertiseCallback? = null
    private var scanCallback: ScanCallback? = null

    // GATT服务器
    private var gattServer: BluetoothGattServer? = null
    private var gattServerCallback: BluetoothGattServerCallback? = null

    private var currentDeviceId: String = ""
    private var currentDeviceName: String = ""
    private var currentAvatarUrl: String = ""
    private var currentIsAdmin: Boolean = false
    private var myConfirmStatus: Boolean = false

    // 等待被读取的命令响应（如 LOCK_ACK），支持手表主动发起时读取
    private var pendingCommandResponse: String? = null
    private var pendingCommandToken: String? = null

    private var exchangeInProgress = false

    // 已发送过名片的设备地址集合，防止对同一设备重复发送
    private val sentCardDevices = mutableSetOf<String>()

    private val confirmedDeviceStates = mutableMapOf<String, Pair<Boolean, Boolean>>()
    private val receivedCardIds = mutableSetOf<String>()

    // 防止短时间内重复弹出确认弹窗
    private var lastCardReceivedTime = 0L
    private const val CARD_RECEIVED_COOLDOWN_MS = 3000L // 3秒内不重复弹窗

    // 设备超时检查
    private var deviceTimeoutJob: Job? = null
    private const val DEVICE_TIMEOUT_MS = 6000L // 6秒未检测到则移除

    // 广播刷新任务（某些系统会自动停止长时间广播，定期刷新确保可持续被发现）
    private var advertiseRefreshJob: Job? = null
    private const val ADVERTISE_REFRESH_INTERVAL_MS = 60000L // 每60秒刷新一次广播
    private const val AVATAR_FETCH_RETRY_MS = 60000L // 头像拉取失败后 60 秒内不重复请求

    // RSSI 自动交换机制
    // RSSI 阈值：-35dBm 表示设备紧贴（几乎接触），-40dBm 表示设备贴近（约 0-5cm）
    private val RSSI_AUTO_EXCHANGE_THRESHOLD = -38
    // 连续检测到强信号的次数阈值（避免偶发信号波动导致误触发）
    private val RSSI_SIGNAL_COUNT_THRESHOLD = 2
    // 同一设备自动交换冷却时间（毫秒）
    private val AUTO_EXCHANGE_COOLDOWN_MS = 8000L
    // 记录设备连续强信号计数
    private val deviceSignalCount = mutableMapOf<String, Int>()
    // 记录设备上次自动交换时间
    private val lastAutoExchangeTime = mutableMapOf<String, Long>()
    // 自动交换事件（设备地址）
    private val _autoExchangeEvent = MutableStateFlow<String?>(null)
    val autoExchangeEvent: StateFlow<String?> = _autoExchangeEvent.asStateFlow()

    // ==================== 主页背景检测机制 ====================
    // 主页背景检测与弹窗页使用相同UUID，确保手机首页和手表能互通
    private val HOME_ADVERTISE_UUID = ADVERTISE_UUID
    private val HOME_SERVICE_UUID = SERVICE_UUID
    private val HOME_CHARACTERISTIC_UUID = CHARACTERISTIC_UUID

    // 主页检测：无距离限制、不加等待时长——当前信号最强（最近）的设备立刻触发自动交换
    // （同设备再次交换由 HOME_REEXCHANGE_BLOCK_MS 屏蔽，双方同款逻辑 → 相互屏蔽）
    private val HOME_REEXCHANGE_BLOCK_MS = 2000L
    // 主页检测设备超时：必须大于「hold 时长 + 发送耗时」，否则触发瞬间设备已被移出列表，
    // UI 侧找不到设备会静默跳过（表现为「同一个距离有时没反应」）
    private val HOME_DEVICE_TIMEOUT_MS = 6000L
    // 最强设备候选切换滞后（dBm）：新设备要比当前候选强这么多才夺权，
    // 否则两台设备 rssi 抖动会让 hold 计时反复重置，谁都等不满时长
    private val HOME_CANDIDATE_HYSTERESIS_DB = 8

    // 主页检测状态
    private val _homeDiscoveredDevices = MutableStateFlow<List<NearbyDevice>>(emptyList())
    val homeDiscoveredDevices: StateFlow<List<NearbyDevice>> = _homeDiscoveredDevices.asStateFlow()

    private val _isHomeDetecting = MutableStateFlow(false)
    val isHomeDetecting: StateFlow<Boolean> = _isHomeDetecting.asStateFlow()

    // 主页强信号触发事件（直接带设备快照：列表会因超时清空，只带地址会让 UI 找不到设备而静默跳过）
    private val _homeStrongSignalEvent = MutableStateFlow<NearbyDevice?>(null)
    val homeStrongSignalEvent: StateFlow<NearbyDevice?> = _homeStrongSignalEvent.asStateFlow()

    // 设备快照缓存：仅按地址留一份最新设备信息，供设备已从列表清掉后仍能发起发送
    private val homeDeviceSnapshots = mutableMapOf<String, NearbyDevice>()

    // 主页检测收到的名片事件（独立于 cardReceivedEvent，避免与 MineScreen 冲突）
    private val _homeCardReceivedEvent = MutableStateFlow<IdentityCard?>(null)
    val homeCardReceivedEvent: StateFlow<IdentityCard?> = _homeCardReceivedEvent.asStateFlow()

    // 主页通道收到的憨币转账指令（接收方 UI 监听这个弹窗）
    private val _homeTransferSignal = MutableStateFlow<HomeTransferSignal?>(null)
    val homeTransferSignal: StateFlow<HomeTransferSignal?> = _homeTransferSignal.asStateFlow()

    // 主页 GATT 服务器待回读的命令响应（与名片弹窗通道同款机制），按发起方地址挂，避免串台
    private var homePendingCommandAddress: String? = null
    private var homePendingCommandResponse: String? = null

    /** 取走（并清空）挂在该地址上的转账 ACK；地址不匹配或没有待回读响应时返回 null */
    private fun transferAckBytes(address: String?): ByteArray? {
        val pending = homePendingCommandResponse ?: return null
        if (address == null || homePendingCommandAddress != address) return null
        homePendingCommandResponse = null
        homePendingCommandAddress = null
        return pending.toByteArray(Charsets.UTF_8)
    }

    private var homeScanCallback: ScanCallback? = null
    private var homeGattServer: BluetoothGattServer? = null
    private var homeGattServerCallback: BluetoothGattServerCallback? = null
    private var homeAdvertiseCallback: AdvertiseCallback? = null
    private var homeDeviceTimeoutJob: Job? = null
    private var homeAdvertiseRefreshJob: Job? = null

    // 同设备交换屏蔽（deviceAddress -> 上次触发/完成交换的时间）：交换后 2s 内不重复交换
    private val lastHomeExchangeAt = mutableMapOf<String, Long>()

    // 确认交换弹窗展示期间暂停本机广播与自动触发，确认/关闭后恢复
    @Volatile
    private var homeExchangePaused = false

    // 主页通道拥有者：小镇助手页只广播在线状态，名片交换/憨币交易等待弹窗需要扫描。
    // 页面切换时新旧页面的启动/停止顺序不确定，用拥有者集合做引用计数，
    // 先退出的一方只注销自己，不会把仍在使用的通道一起关掉。
    private val homeDetectionOwners = mutableSetOf<String>()
    private val homeExchangeOwners = mutableSetOf<String>()

    // 当前最强信号设备（持续识别计时目标），最强者变化时重置计时
    private var homeStrongCandidateAddress: String? = null
    private var homeStrongSignalHoldJob: Job? = null

    // 缓存名片供主页GATT服务器使用
    private var homeCachedMyCard: IdentityCard? = null

    private val httpClient = AppHttp.client
    // 记录正在获取头像的UID，避免重复请求
    private val fetchingAvatarUids = mutableSetOf<String>()
    private val avatarFetchAttemptAt = mutableMapOf<String, Long>()

    fun initialize(context: Context) {
        appContext = context.applicationContext
        bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bluetoothAdapter = bluetoothManager?.adapter
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
    }

    private fun getLastKnownLocation(): Location? {
        val ctx = appContext ?: return null
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return runCatching {
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
    }

    private var isProximityMode = false

    // 靠近模式 RSSI 阈值：-35dBm 表示设备贴得很近
    private val PROXIMITY_RSSI_THRESHOLD = -35
    private val PROXIMITY_SIGNAL_COUNT_THRESHOLD = 2
    private val PROXIMITY_AUTO_EXCHANGE_COOLDOWN_MS = 8000L

    fun startDiscovery(context: Context, deviceId: String, deviceName: String, avatarUrl: String = "", isAdmin: Boolean = false, proximityMode: Boolean = false) {
        appContext = context.applicationContext
        this.isProximityMode = proximityMode
        android.util.Log.d("NearbyCard", "=== 开始发现流程 ===")
        android.util.Log.d("NearbyCard", "设备ID: $deviceId, 设备名: $deviceName, 管理员=$isAdmin, 靠近模式=$proximityMode")

        // 确保停止首页通道，避免GATT服务器UUID冲突（两者共用a000/a001/a002）
        if (_isHomeDetecting.value) {
            android.util.Log.d("NearbyCard", "停止首页通道以避免UUID冲突")
            forceStopHomeDetection()
        }

        currentDeviceId = deviceId
        currentDeviceName = deviceName
        currentAvatarUrl = avatarUrl
        currentIsAdmin = isAdmin

        _isDiscovering.value = true
        _discoveredDevices.value = emptyList()
        _exchangeState.value = ExchangeState.Discovering
        exchangeInProgress = false
        receivedCardIds.clear()
        sentCardDevices.clear()

        if (bluetoothAdapter == null) {
            initialize(context)
        }

        startGattServer(context)
        startBleAdvertising(context, deviceId, deviceName, false)
        startBleScan(context)

        // 启动设备超时检查任务
        startDeviceTimeoutChecker()

        // 启动广播刷新任务，确保广播持续进行
        startAdvertiseRefresh(context)

        // 扫描持续进行，直到用户离开页面调用 stopDiscovery()
        android.util.Log.d("NearbyCard", "=== 持续扫描已启动，不会自动停止 ===")
    }

    /**
     * 启动广播刷新任务
     * 某些Android系统会在长时间广播后自动停止广播，定期刷新确保可持续被发现
     */
    private fun startAdvertiseRefresh(context: Context) {
        advertiseRefreshJob?.cancel()
        advertiseRefreshJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                delay(ADVERTISE_REFRESH_INTERVAL_MS)
                if (_isDiscovering.value) {
                    android.util.Log.d("NearbyCard", "刷新BLE广播...")
                    updateAdvertising(context)
                }
            }
        }
    }

    /**
     * 启动设备超时检查任务
     * 定期检查已发现设备，如果超过 DEVICE_TIMEOUT_MS 未收到信号则移除
     */
    private fun startDeviceTimeoutChecker() {
        deviceTimeoutJob?.cancel()
        deviceTimeoutJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                delay(2000L) // 每2秒检查一次
                val now = System.currentTimeMillis()
                val beforeCount = _discoveredDevices.value.size
                val filtered = _discoveredDevices.value.filter { device ->
                    val elapsed = now - device.lastSeenAt
                    // 已锁定或正在交换的设备保留，避免 GATT 连接期间扫描暂停导致锁定 UI 消失
                    val keep = elapsed <= DEVICE_TIMEOUT_MS || device.localLocked || device.remoteLocked
                    if (!keep) {
                        android.util.Log.d("NearbyCard", "设备超时移除: ${device.deviceName} (未检测到 ${elapsed}ms)")
                    }
                    keep
                }
                if (filtered.size != beforeCount) {
                    _discoveredDevices.value = filtered
                    android.util.Log.d("NearbyCard", "设备列表更新: $beforeCount -> ${filtered.size}")
                }
            }
        }
    }

    fun stopDiscovery() {
        android.util.Log.d("NearbyCard", "=== 停止弹窗页通道 ===")
        _isDiscovering.value = false
        _exchangeState.value = ExchangeState.Idle

        stopBleAdvertising()
        stopBleScan()
        stopGattServer()

        // 停止设备超时检查任务
        deviceTimeoutJob?.cancel()
        deviceTimeoutJob = null

        // 停止广播刷新任务
        advertiseRefreshJob?.cancel()
        advertiseRefreshJob = null

        exchangeInProgress = false
        myConfirmStatus = false
        isProximityMode = false
        receivedCardIds.clear()
        sentCardDevices.clear()
        deviceSignalCount.clear()
        lastAutoExchangeTime.clear()
        _autoExchangeEvent.value = null
        _discoveredDevices.value = emptyList()
        confirmedDeviceStates.clear()

        android.util.Log.d("NearbyCard", "弹窗页通道已完全停止，设备列表已清空")
    }

    fun setLocalLocked(context: Context, deviceAddress: String, locked: Boolean) {
        val device = _discoveredDevices.value.find { it.deviceAddress == deviceAddress }
        if (device != null) {
            confirmedDeviceStates[device.deviceId] = Pair(locked, device.remoteLocked)
        }
        _discoveredDevices.value = _discoveredDevices.value.map {
            if (it.deviceAddress == deviceAddress) {
                it.copy(localLocked = locked)
            } else it
        }

        if (locked) {
            myConfirmStatus = true
            updateAdvertising(context)
        }

        checkAndExecuteExchange(context, deviceAddress)
    }

    fun setRemoteLocked(deviceAddress: String, locked: Boolean) {
        val device = _discoveredDevices.value.find { it.deviceAddress == deviceAddress }
        if (device != null) {
            confirmedDeviceStates[device.deviceId] = Pair(device.localLocked, locked)
        }
        _discoveredDevices.value = _discoveredDevices.value.map {
            if (it.deviceAddress == deviceAddress) {
                it.copy(remoteLocked = locked)
            } else it
        }
        checkAndExecuteExchange(null, deviceAddress)
    }

    private fun checkAndExecuteExchange(context: Context?, deviceAddress: String) {
        val device = _discoveredDevices.value.find { it.deviceAddress == deviceAddress }
        if (device != null && device.localLocked && device.remoteLocked) {
            android.util.Log.d("NearbyCard", "双方都锁定了，开始主动写入自己名片（对称双向交换）")
            // 对称双向：本端立即主动 GATT 连接对端写入自己的名片
            // 对端也会独立做同样的事，两条流互不依赖
            sendMyCardToDevice(deviceAddress)
        }
    }

    // 缓存我的名片，用于服务器回传
    private var cachedMyCard: IdentityCard? = null

    fun setMyCard(card: IdentityCard) {
        cachedMyCard = card
    }

    /**
     * 主动发起一次可靠的名片交换（V2 流程）。
     * 手机点击手表头像时调用：先本地锁定，然后 GATT 连接手表发送 LOCK 命令，
     * 读取 LOCK_ACK 确认手表已锁定后，再发送名片 JSON。
     *
     * 成功返回时只表示名片已发送，手表是否接受由后续 cardReceivedEvent/对方 UI 决定。
     */
    suspend fun initiateExchange(context: Context, targetDevice: NearbyDevice, myCard: IdentityCard): Result<Unit> = withContext(Dispatchers.IO) {
        appContext = context.applicationContext
        try {
            android.util.Log.d("NearbyCard", "=== initiateExchange 开始: ${targetDevice.deviceName} ===")

            // 1. 本地先锁定，并立即刷新广播让手表（理论上）能扫描到手机锁定状态
            setLocalLocked(context, targetDevice.deviceAddress, true)

            val device = bluetoothAdapter?.getRemoteDevice(targetDevice.deviceAddress)
                ?: return@withContext Result.failure(Exception("无法获取蓝牙设备"))

            cachedMyCard = myCard
            _exchangeState.value = ExchangeState.Connecting

            // 2. GATT 连接 -> LOCK -> read ACK -> write card
            exchangeInProgress = true
            val token = java.util.UUID.randomUUID().toString().take(8)
            val result = performGattLockAndSend(context, device, myCard, token)

            if (result.isFailure) {
                _exchangeState.value = ExchangeState.Error(result.exceptionOrNull()?.message ?: "发送失败")
                // 发送失败时解除本地锁定，让用户可以重试
                exchangeInProgress = false
                setLocalLocked(context, targetDevice.deviceAddress, false)
            } else {
                _exchangeState.value = ExchangeState.Success
                // 名片已送达，解除双方锁定状态，避免手机端一直显示"交换中"
                resetDeviceState(context, targetDevice.deviceAddress)
                // 短暂展示成功后回到 Idle，方便下次交换
                CoroutineScope(Dispatchers.IO).launch {
                    delay(1500)
                    _exchangeState.value = ExchangeState.Idle
                    exchangeInProgress = false
                }
            }
            result
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "initiateExchange 异常: ${e.message}")
            _exchangeState.value = ExchangeState.Error(e.message ?: "异常")
            Result.failure(e)
        }
    }

    /**
     * 发送名片（BLE GATT方式）
     * 双方确认后，通过BLE GATT连接传输名片
     * 策略：地址小的先作为客户端发起连接，发送名片后读取对方回传的名片
     */
    suspend fun sendCardViaGatt(context: Context, targetDevice: NearbyDevice, myCard: IdentityCard): Result<Unit> = withContext(Dispatchers.IO) {
        appContext = context.applicationContext
        try {
            android.util.Log.d("NearbyCard", "=== BLE GATT发送名片给 ${targetDevice.deviceName} ===")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return@withContext Result.failure(Exception("缺少蓝牙连接权限"))
                }
            }

            val device = bluetoothAdapter?.getRemoteDevice(targetDevice.deviceAddress)
                ?: return@withContext Result.failure(Exception("无法获取蓝牙设备"))

            // 缓存名片供服务器使用
            cachedMyCard = myCard

            _exchangeState.value = ExchangeState.Connecting
            exchangeInProgress = true

            // 使用统一的GATT回调进行连接、发现服务、写入数据、读取回传
            val result = performGattExchange(context, device, myCard)

            if (result.isSuccess) {
                _exchangeState.value = ExchangeState.Success
                // 不在这里清除锁定状态，保留到用户确认交换后再清除
                // 短暂展示成功后回到 Idle，方便下次交换
                CoroutineScope(Dispatchers.IO).launch {
                    delay(1500)
                    _exchangeState.value = ExchangeState.Idle
                    exchangeInProgress = false
                }
            } else {
                _exchangeState.value = ExchangeState.Error(result.exceptionOrNull()?.message ?: "未知错误")
                exchangeInProgress = false
            }
            result

        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "BLE GATT发送异常: ${e.message}")
            _exchangeState.value = ExchangeState.Error(e.message ?: "异常")
            exchangeInProgress = false
            Result.failure(e)
        }
    }

    /**
     * 执行完整的GATT交换流程：连接 -> 发现服务 -> 写入数据 -> 读取回传
     */
    private suspend fun performGattExchange(context: Context, device: BluetoothDevice, myCard: IdentityCard): Result<Unit> = suspendCancellableCoroutine { continuation ->
        var gattConnection: BluetoothGatt? = null
        var writeCompleted = false
        var negotiatedMtu = 23
        val readBuffer = ByteArrayOutputStream()
        var pendingWriteResult: CompletableDeferred<Boolean>? = null

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT已连接，开始发现服务...")
                    gattConnection = gatt
                    // 请求更大的MTU
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        gatt?.requestMtu(512)
                    } else {
                        gatt?.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT连接断开, status=$status")
                    gatt?.close()
                    if (!writeCompleted && continuation.isActive) {
                        continuation.resume(Result.failure(Exception("GATT连接断开: status=$status")))
                    }
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                android.util.Log.d("NearbyCard", "MTU已协商: $mtu")
                negotiatedMtu = mtu
                gatt?.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    android.util.Log.d("NearbyCard", "服务发现成功")

                    val service = gatt?.getService(SERVICE_UUID)
                    val characteristic = service?.getCharacteristic(CHARACTERISTIC_UUID)

                    if (characteristic != null && gatt != null) {
                        android.util.Log.d("NearbyCard", "找到特征值，准备发送数据...")
                        CoroutineScope(Dispatchers.IO).launch {
                            val success = sendCardData(
                                gatt,
                                characteristic,
                                myCard,
                                negotiatedMtu
                            ) {
                                val deferred = CompletableDeferred<Boolean>()
                                pendingWriteResult = deferred
                                deferred.await()
                            }
                            if (success) {
                                writeCompleted = true
                                readBuffer.reset()
                                val readResult = gatt.readCharacteristic(characteristic)
                                android.util.Log.d("NearbyCard", "分段写入完成，读取特征值请求: $readResult")
                            } else {
                                if (continuation.isActive) {
                                    continuation.resume(Result.failure(Exception("写入失败")))
                                }
                                gatt.disconnect()
                            }
                        }
                    } else {
                        android.util.Log.e("NearbyCard", "找不到目标特征值")
                        gatt?.disconnect()
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(Exception("连接超时")))
                        }
                    }
                } else {
                    android.util.Log.e("NearbyCard", "服务发现失败: status=$status")
                    gatt?.disconnect()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("服务发现失败: $status")))
                    }
                }
            }

            override fun onCharacteristicWrite(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                val deferred = pendingWriteResult
                pendingWriteResult = null
                if (deferred != null) {
                    deferred.complete(status == BluetoothGatt.GATT_SUCCESS)
                    return
                }
                // 兜底：没有等待中的 continuation 时按旧逻辑处理
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    android.util.Log.e("NearbyCard", "特征值写入失败: status=$status")
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("写入失败: status=$status")))
                    }
                    gatt?.disconnect()
                }
            }

            private fun finishReadSuccess(data: String) {
                try {
                    val card = parseCardFromJson(data)
                    android.util.Log.d("NearbyCard", "解析到回传名片: ${card.name}，触发弹窗")
                    CoroutineScope(Dispatchers.Main).launch {
                        handleIncomingData(data)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("NearbyCard", "解析回传数据失败: ${e.message}")
                }
                if (continuation.isActive) {
                    continuation.resume(Result.success(Unit))
                }
                CoroutineScope(Dispatchers.IO).launch {
                    delay(500)
                    gattConnection?.disconnect()
                }
            }

            override fun onCharacteristicRead(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && characteristic != null) {
                    val value = characteristic.value
                    if (value != null && value.isNotEmpty()) {
                        readBuffer.write(value)
                        android.util.Log.d("NearbyCard", "读取到对方回传数据块 (${value.size} bytes, 累计${readBuffer.size()} bytes)")

                        val parsed = tryParsePacketFromBuffer(readBuffer.toByteArray())
                        if (parsed != null) {
                            val (json, remaining) = parsed
                            readBuffer.reset()
                            readBuffer.write(remaining)
                            finishReadSuccess(json)
                            return
                        }

                        // Legacy/raw JSON 回退（iOS 设备直接返回原始 JSON，无 4 字节长度头）
                        val rawBuffer = readBuffer.toByteArray()
                        if (looksLikeLegacyOrCommand(rawBuffer)) {
                            val rawString = String(rawBuffer, Charsets.UTF_8)
                            try {
                                org.json.JSONObject(rawString) // 验证 JSON 完整性
                                readBuffer.reset()
                                finishReadSuccess(rawString)
                                return
                            } catch (e: Exception) {
                                android.util.Log.d("NearbyCard", "原始JSON尚未收齐 (${rawBuffer.size} bytes)，继续读取")
                            }
                        }

                        // 没收齐，继续读取
                        gatt?.readCharacteristic(characteristic)
                        return
                    }
                }

                // 读取失败或空数据，仍然 resume 避免挂死
                if (continuation.isActive) {
                    continuation.resume(Result.success(Unit))
                }
                CoroutineScope(Dispatchers.IO).launch {
                    delay(500)
                    gatt?.disconnect()
                }
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, gattCallback)
            }
        } catch (e: Exception) {
            if (continuation.isActive) {
                continuation.resume(Result.failure(Exception("连接GATT失败: ${e.message}")))
            }
        }

        // 超时处理：覆盖写入与读取全流程
        CoroutineScope(Dispatchers.IO).launch {
            delay(15000)
            if (continuation.isActive) {
                android.util.Log.e("NearbyCard", "GATT交换超时")
                gattConnection?.disconnect()
                continuation.resume(Result.failure(Exception("GATT交换超时")))
            }
        }
    }

    /**
     * 执行 LOCK -> read ACK -> write card 的完整 GATT 流程
     */
    private suspend fun performGattLockAndSend(context: Context, device: BluetoothDevice, myCard: IdentityCard, token: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        var gattConnection: BluetoothGatt? = null
        var state = 0 // 0=连接, 1=等待服务发现, 2=等待MTU, 3=LOCK已写入等待ACK, 4=ACK已读等待名片写入完成, 5=完成
        val timeoutJob = CoroutineScope(Dispatchers.IO).launch {
            delay(GATT_TIMEOUT)
            if (continuation.isActive) {
                android.util.Log.e("NearbyCard", "performGattLockAndSend 超时")
                gattConnection?.disconnect()
                gattConnection?.close()
                continuation.resume(Result.failure(Exception("GATT交换超时")))
            }
        }

        fun cleanup() {
            timeoutJob.cancel()
            gattConnection?.close()
        }

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT已连接，请求MTU...")
                    gattConnection = gatt
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        gatt?.requestMtu(512)
                    } else {
                        gatt?.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT连接断开, status=$status, state=$state")
                    if (continuation.isActive) {
                        if (state < 5) {
                            continuation.resume(Result.failure(Exception("GATT连接断开: status=$status")))
                        }
                    }
                    cleanup()
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                android.util.Log.d("NearbyCard", "MTU协商: mtu=$mtu, status=$status")
                gatt?.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS || gatt == null) {
                    if (continuation.isActive) continuation.resume(Result.failure(Exception("服务发现失败: $status")))
                    cleanup()
                    return
                }
                val service = gatt.getService(SERVICE_UUID)
                val characteristic = service?.getCharacteristic(CHARACTERISTIC_UUID)
                if (characteristic == null) {
                    if (continuation.isActive) continuation.resume(Result.failure(Exception("找不到目标特征值")))
                    cleanup()
                    return
                }

                state = 1
                // 发送 LOCK 命令
                val lockCmd = "CMD:LOCK|$token".toByteArray(Charsets.UTF_8)
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                characteristic.value = lockCmd
                android.util.Log.d("NearbyCard", "发送 LOCK 命令: token=$token")
                val ok = gatt.writeCharacteristic(characteristic)
                if (!ok) {
                    if (continuation.isActive) continuation.resume(Result.failure(Exception("写入LOCK失败")))
                    cleanup()
                }
            }

            override fun onCharacteristicWrite(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    android.util.Log.e("NearbyCard", "写入失败: status=$status, state=$state")
                    if (continuation.isActive) continuation.resume(Result.failure(Exception("写入失败: $status")))
                    cleanup()
                    return
                }
                when (state) {
                    1 -> {
                        // LOCK 写入成功，等待读取 ACK
                        state = 2
                        android.util.Log.d("NearbyCard", "LOCK 写入成功，准备读取 ACK")
                        gatt?.readCharacteristic(characteristic)
                    }
                    4 -> {
                        // 名片 JSON 写入成功
                        state = 5
                        android.util.Log.d("NearbyCard", "名片 JSON 写入成功")
                        if (continuation.isActive) continuation.resume(Result.success(Unit))
                        cleanup()
                    }
                }
            }

            override fun onCharacteristicRead(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS || characteristic == null) {
                    android.util.Log.e("NearbyCard", "读取失败: status=$status")
                    if (continuation.isActive) continuation.resume(Result.failure(Exception("读取失败: $status")))
                    cleanup()
                    return
                }
                val data = characteristic.value?.let { String(it, Charsets.UTF_8) } ?: ""
                android.util.Log.d("NearbyCard", "读取到数据 (${data.length}字符): ${data.take(100)}, state=$state")

                if (state == 2) {
                    if (data == "CMD:LOCK_ACK|$token") {
                        // ACK 匹配，发送名片 JSON
                        state = 4
                        val cardJson = cardToJson(myCard)
                        characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        characteristic.value = cardJson.toByteArray(Charsets.UTF_8)
                        android.util.Log.d("NearbyCard", "收到 LOCK_ACK，发送名片 JSON")
                        val ok = gatt?.writeCharacteristic(characteristic)
                        if (ok != true) {
                            if (continuation.isActive) continuation.resume(Result.failure(Exception("写入名片失败")))
                            cleanup()
                        }
                    } else {
                        android.util.Log.e("NearbyCard", "ACK 不匹配: $data")
                        if (continuation.isActive) continuation.resume(Result.failure(Exception("手表未确认锁定")))
                        cleanup()
                    }
                }
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, gattCallback)
            }
        } catch (e: Exception) {
            if (continuation.isActive) continuation.resume(Result.failure(Exception("连接GATT失败: ${e.message}")))
            cleanup()
        }
    }

    /**
     * 发送名片数据到GATT特征值（应用层分段写入）。
     * 数据格式：[4字节长度头][JSON数据]。
     *
     * @param awaitWrite 挂起函数，等待单次 writeCharacteristic 完成并返回是否成功。
     */
    private suspend fun sendCardData(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        myCard: IdentityCard,
        negotiatedMtu: Int,
        awaitWrite: suspend () -> Boolean
    ): Boolean {
        val cardJson = cardToJson(myCard)
        val cardBytes = cardJson.toByteArray(Charsets.UTF_8)
        return sendRawJsonBytes(gatt, characteristic, cardBytes, negotiatedMtu, awaitWrite)
    }

    private suspend fun sendCardBytes(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        cardBytes: ByteArray,
        negotiatedMtu: Int,
        awaitWrite: suspend () -> Boolean
    ): Boolean {
        return sendRawJsonBytes(gatt, characteristic, cardBytes, negotiatedMtu, awaitWrite)
    }

    /**
     * 直接写入完整 JSON（不加 4 字节长度头），兼容 iOS。
     * iOS CoreBluetooth 期望一次性收到完整 JSON。
     */
    private suspend fun sendRawJsonBytes(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        jsonBytes: ByteArray,
        negotiatedMtu: Int,
        awaitWrite: suspend () -> Boolean
    ): Boolean {
        val mtu = negotiatedMtu.coerceAtLeast(23)
        val maxWriteSize = (mtu - 3).coerceAtLeast(20)
        // 数据不超过单个 GATT 写入大小：一次写入完整 JSON（兼容 iOS）
        if (jsonBytes.size <= maxWriteSize) {
            characteristic.value = jsonBytes
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            android.util.Log.d("NearbyCard", "写入名片JSON (${jsonBytes.size} bytes, 单次写入)")
            if (!gatt.writeCharacteristic(characteristic)) {
                android.util.Log.e("NearbyCard", "writeCharacteristic 返回 false")
                return false
            }
            return awaitWrite()
        }
        // 数据较大时使用分段写入（仅 Android 间兼容，iOS 端需自行处理）
        android.util.Log.d("NearbyCard", "名片JSON较大 (${jsonBytes.size} bytes), 使用分段写入")
        return writePacketInChunks(gatt, characteristic, jsonBytes, negotiatedMtu, awaitWrite)
    }

    private suspend fun writePacketInChunks(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        packet: ByteArray,
        negotiatedMtu: Int,
        awaitWrite: suspend () -> Boolean
    ): Boolean {
        val mtu = negotiatedMtu.coerceAtLeast(23)
        val chunkSize = (mtu - 3).coerceAtMost(512).coerceAtLeast(20)
        var offset = 0
        while (offset < packet.size) {
            val end = minOf(offset + chunkSize, packet.size)
            val chunk = packet.copyOfRange(offset, end)
            characteristic.value = chunk
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            android.util.Log.d("NearbyCard", "写入数据块 ${chunk.size} bytes, offset=$offset, total=${packet.size}")
            if (!gatt.writeCharacteristic(characteristic)) {
                android.util.Log.e("NearbyCard", "writeCharacteristic 返回 false")
                return false
            }
            if (!awaitWrite()) {
                android.util.Log.e("NearbyCard", "数据块写入失败")
                return false
            }
            offset += chunk.size
        }
        android.util.Log.d("NearbyCard", "分段写入完成，共 ${packet.size} bytes")
        return true
    }

    /**
     * 主动 GATT 连接对端设备并写入自身名片。
     * 新方案：对称双向交换，两端各自独立调用此函数，互不依赖。
     * 用 sentCardDevices 集合防止对同一设备重复发送。
     */
    private fun sendMyCardToDevice(deviceAddress: String) {
        // 防止对同一设备重复发送
        if (deviceAddress in sentCardDevices) {
            android.util.Log.d("NearbyCard", "sendMyCardToDevice: 已向 $deviceAddress 发送过名片，跳过")
            return
        }
        val context = appContext ?: run {
            android.util.Log.e("NearbyCard", "sendMyCardToDevice: appContext 为空")
            return
        }
        val adapter = bluetoothAdapter ?: run {
            android.util.Log.e("NearbyCard", "sendMyCardToDevice: bluetoothAdapter 为空")
            return
        }
        val btDevice = adapter.getRemoteDevice(deviceAddress)
        val myCard = cachedMyCard ?: run {
            android.util.Log.e("NearbyCard", "sendMyCardToDevice: cachedMyCard 为空")
            return
        }

        sentCardDevices.add(deviceAddress)
        android.util.Log.d("NearbyCard", "开始主动写入自身名片给: $deviceAddress")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        android.util.Log.e("NearbyCard", "sendMyCardToDevice: 缺少蓝牙连接权限")
                        return@launch
                    }
                }

                val cardJson = cardToJson(myCard)
                val cardBytes = cardJson.toByteArray(Charsets.UTF_8)
                android.util.Log.d("NearbyCard", "主动写入名片JSON大小: ${cardBytes.size} bytes")

                val result = performGattWriteOnly(context, btDevice, cardBytes)
                if (result.isFailure) {
                    android.util.Log.e("NearbyCard", "主动写入名片失败: ${result.exceptionOrNull()?.message}")
                    // 写入失败允许重试
                    sentCardDevices.remove(deviceAddress)
                } else {
                    android.util.Log.d("NearbyCard", "主动写入名片成功")
                }
            } catch (e: Exception) {
                android.util.Log.e("NearbyCard", "sendMyCardToDevice 异常: ${e.message}")
                sentCardDevices.remove(deviceAddress)
            }
        }
    }

    /**
     * GATT Client 仅写入名片 JSON，不依赖 LOCK/ACK 流程，用于回传。
     */
   suspend fun performGattWriteOnly(context: Context, device: BluetoothDevice, cardBytes: ByteArray): Result<Unit> = suspendCancellableCoroutine { continuation ->
        var gattConnection: BluetoothGatt? = null
        var negotiatedMtu = 23
        var pendingWriteResult: CompletableDeferred<Boolean>? = null
        val timeoutJob = CoroutineScope(Dispatchers.IO).launch {
            delay(8000)
            if (continuation.isActive) {
                gattConnection?.disconnect()
                gattConnection?.close()
                continuation.resume(Result.failure(Exception("回传名片超时")))
            }
        }

        fun cleanup() {
            timeoutJob.cancel()
        }

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                android.util.Log.d("NearbyCard", "回传GATT连接状态: state=$newState, status=$status")
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gattConnection = gatt
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        gatt?.requestMtu(512)
                    } else {
                        gatt?.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt?.close()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("回传连接断开: status=$status")))
                    }
                    cleanup()
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                android.util.Log.d("NearbyCard", "回传MTU协商: mtu=$mtu")
                negotiatedMtu = mtu
                gatt?.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("回传服务发现失败: $status")))
                    }
                    cleanup()
                    gatt?.disconnect()
                    return
                }
                val characteristic = gatt?.getService(SERVICE_UUID)?.getCharacteristic(CHARACTERISTIC_UUID)
                if (characteristic == null || gatt == null) {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("回传: 未找到特征值")))
                    }
                    cleanup()
                    gatt?.disconnect()
                    return
                }
                CoroutineScope(Dispatchers.IO).launch {
                    val success = sendCardBytes(
                        gatt,
                        characteristic,
                        cardBytes,
                        negotiatedMtu
                    ) {
                        val deferred = CompletableDeferred<Boolean>()
                        pendingWriteResult = deferred
                        deferred.await()
                    }
                    if (success) {
                        if (continuation.isActive) {
                            continuation.resume(Result.success(Unit))
                        }
                    } else {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(Exception("回传写入失败")))
                        }
                    }
                    cleanup()
                    gatt.disconnect()
                }
            }

            override fun onCharacteristicWrite(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                val deferred = pendingWriteResult
                pendingWriteResult = null
                if (deferred != null) {
                    deferred.complete(status == BluetoothGatt.GATT_SUCCESS)
                    return
                }
                // 兜底
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    if (continuation.isActive) {
                        continuation.resume(Result.success(Unit))
                    }
                } else {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("回传写入失败: $status")))
                    }
                }
                cleanup()
                gatt?.disconnect()
            }
        }

        try {
            gattConnection = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) {
            cleanup()
            continuation.resume(Result.failure(e))
        }
    }

    // ==================== GATT服务器 ====================

    private fun startGattServer(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val manager = bluetoothManager ?: return

        val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        val characteristic = BluetoothGattCharacteristic(
            CHARACTERISTIC_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_WRITE or BluetoothGattCharacteristic.PERMISSION_READ
        )
        service.addCharacteristic(characteristic)

        gattServerCallback = object : BluetoothGattServerCallback() {
            private val preparedWriteBuffers = mutableMapOf<String, ByteArrayOutputStream>()
            private val incomingCardBuffers = mutableMapOf<String, ByteArrayOutputStream>()

            override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT服务器: 设备已连接 ${device?.address}")
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    android.util.Log.d("NearbyCard", "GATT服务器: 设备已断开 ${device?.address}")
                    device?.address?.let {
                        preparedWriteBuffers.remove(it)
                        incomingCardBuffers.remove(it)
                    }
                }
            }

            private fun tryHandleIncomingCardBytes(buffer: ByteArray, device: BluetoothDevice?) {
                // 优先尝试新格式 [4字节长度头][JSON]
                val parsed = tryParsePacketFromBuffer(buffer)
                if (parsed != null) {
                    val (json, _) = parsed
                    android.util.Log.d("NearbyCard", "GATT服务器: 解析新格式名片 (${json.length}字符)")
                    handleIncomingData(json, device)
                    return
                }
                // 兼容旧格式：直接 JSON 或 CMD 命令
                if (looksLikeLegacyOrCommand(buffer)) {
                    val data = String(buffer, Charsets.UTF_8)
                    android.util.Log.d("NearbyCard", "GATT服务器收到数据 (${data.length}字符): ${data.take(100)}")
                    handleIncomingData(data, device)
                }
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
                if (characteristic?.uuid == CHARACTERISTIC_UUID && value != null) {
                    val key = device?.address ?: "unknown"
                    if (preparedWrite) {
                        // 累积分段写入数据（先按原始 bytes 累积，避免 UTF-8 字符被分段截断）
                        val stream = preparedWriteBuffers.getOrPut(key) { ByteArrayOutputStream() }
                        stream.write(value)
                        android.util.Log.d("NearbyCard", "GATT服务器: 系统分段写入 (${value.size} bytes, offset=$offset, 累计=${stream.size()} bytes)")
                    } else {
                        // 应用层分段写入：按设备地址累积，收齐后解析
                        val stream = incomingCardBuffers.getOrPut(key) { ByteArrayOutputStream() }
                        stream.write(value)
                        val buffer = stream.toByteArray()
                        val parsed = tryParsePacketFromBuffer(buffer)
                        if (parsed != null) {
                            val (json, remaining) = parsed
                            android.util.Log.d("NearbyCard", "GATT服务器: 应用层分段名片收齐 (${json.length}字符)")
                            handleIncomingData(json, device)
                            stream.reset()
                            stream.write(remaining)
                            if (stream.size() == 0) incomingCardBuffers.remove(key)
                        } else if (looksLikeLegacyOrCommand(buffer)) {
                            // 兼容旧格式/iOS：直接 JSON 或 CMD 命令
                            val data = String(buffer, Charsets.UTF_8)
                            // 验证数据完整性（分段写入时可能不完整）
                            val isComplete = data.startsWith("CMD:") || try {
                                org.json.JSONObject(data); true
                            } catch (e: Exception) { false }
                            if (isComplete) {
                                android.util.Log.d("NearbyCard", "GATT服务器收到数据 (${data.length}字符): ${data.take(100)}")
                                handleIncomingData(data, device)
                                incomingCardBuffers.remove(key)
                            }
                            // JSON 不完整时继续累积，不处理
                        }
                    }

                    if (responseNeeded) {
                        gattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                    }
                }
            }

            override fun onExecuteWrite(device: BluetoothDevice?, requestId: Int, execute: Boolean) {
                if (execute) {
                    val key = device?.address ?: "unknown"
                    val stream = preparedWriteBuffers[key]
                    if (stream != null) {
                        val buffer = stream.toByteArray()
                        tryHandleIncomingCardBytes(buffer, device)
                        preparedWriteBuffers.remove(key)
                    }
                } else {
                    device?.address?.let { preparedWriteBuffers.remove(it) }
                }
                gattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, 0, byteArrayOf())
            }

            override fun onCharacteristicReadRequest(
                device: BluetoothDevice?,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic?
            ) {
                if (characteristic?.uuid == CHARACTERISTIC_UUID) {
                    // 优先返回命令响应（如 LOCK_ACK），否则返回手机名片 JSON
                    val response = pendingCommandResponse
                    val respBytes = if (response != null) {
                        pendingCommandResponse = null
                        response.toByteArray(Charsets.UTF_8)
                    } else {
                        val myCard = cachedMyCard
                        if (myCard != null) {
                            cardToJson(myCard).toByteArray(Charsets.UTF_8)
                        } else byteArrayOf()
                    }
                    val chunkSize = 509
                    val chunk = if (offset < respBytes.size) {
                        respBytes.copyOfRange(offset, minOf(offset + chunkSize, respBytes.size))
                    } else byteArrayOf()
                    gattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, offset, chunk)
                    android.util.Log.d("NearbyCard", "GATT服务器: 返回数据 (${respBytes.size} bytes, offset=$offset)")
                }
            }
        }

        gattServer = manager.openGattServer(context, gattServerCallback)
        gattServer?.addService(service)
        android.util.Log.d("NearbyCard", "GATT服务器已启动")
    }

    private fun stopGattServer() {
        gattServer?.close()
        gattServer = null
        gattServerCallback = null
    }

    private fun handleIncomingData(data: String, device: BluetoothDevice? = null) {
        // 处理来自手表的命令
        if (data.startsWith("CMD:")) {
            val command = data.removePrefix("CMD:")
            val parts = command.split("\\|".toRegex())
            when (parts.getOrNull(0)) {
                "LOCK" -> {
                    // 手表端请求锁定；手机标记对端已锁定（remoteLocked=true）
                    // 手机本地是否锁定由用户点击触发（对称双向交换）
                    val token = parts.getOrNull(1) ?: ""
                    pendingCommandToken = token
                    pendingCommandResponse = "CMD:LOCK_ACK|$token"
                    if (device != null) {
                        _discoveredDevices.value = _discoveredDevices.value.map {
                            if (it.deviceAddress == device.address) it.copy(remoteLocked = true)
                            else it
                        }
                        confirmedDeviceStates[device.address] = Pair(
                            confirmedDeviceStates[device.address]?.first ?: false,
                            true
                        )
                        android.util.Log.d("NearbyCard", "收到手表 LOCK 请求, token=$token, 标记对端已锁定")
                        // 检查是否可以触发交换（如果本地也已锁定）
                        checkAndExecuteExchange(null, device.address)
                    }
                    return
                }
                "UNLOCK" -> {
                    if (device != null) {
                        _discoveredDevices.value = _discoveredDevices.value.map {
                            if (it.deviceAddress == device.address) it.copy(remoteLocked = false)
                            else it
                        }
                    }
                    if (myConfirmStatus) {
                        myConfirmStatus = false
                    }
                    return
                }
            }
        }

        // 检查是否是确认信号（兼容旧版本）
        if (data.startsWith("CONFIRM|")) {
            val parts = data.split("\\|".toRegex())
            if (parts.size >= 2) {
                val fromDeviceId = parts[1]
                android.util.Log.d("NearbyCard", "收到确认信号，来自: $fromDeviceId")
                // 更新对方锁定状态
                val dev = _discoveredDevices.value.find { it.deviceId == fromDeviceId }
                if (dev != null) {
                    setRemoteLocked(dev.deviceAddress, true)
                }
            }
            return
        }

        // 尝试解析为名片
        try {
            val card = parseCardFromJson(data)

            // 防止短时间内重复弹窗（冷却时间检查）
            val now = System.currentTimeMillis()
            if (now - lastCardReceivedTime < CARD_RECEIVED_COOLDOWN_MS) {
                android.util.Log.d("NearbyCard", "收到名片: ${card.name}，但在冷却时间内，不重复弹窗")
                return
            }
            lastCardReceivedTime = now

            _cardReceivedEvent.value = card
            android.util.Log.d("NearbyCard", "收到名片: ${card.name}，触发弹窗")
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "解析数据失败: ${e.message}")
        }
    }

    // ==================== BLE 广播 ====================

    /**
     * 处理主页 GATT 服务器收到的数据：憨币转账指令或名片 JSON。
     * 转账指令只做"通知对方 UI"，钱仍然由发起方走服务器扣款。
     */
    private fun handleHomeIncomingData(data: String, device: BluetoothDevice? = null) {
        if (data.startsWith(TRANSFER_COMMAND_PREFIX)) {
            handleIncomingTransferCommand(data, device)
            return
        }
        try {
            val card = parseCardFromJson(data)
            // 收到名片=交换完成：对发送方设备挂 2s 再交换屏蔽（与发起方同款 → 相互屏蔽）
            device?.address?.let { lastHomeExchangeAt[it] = System.currentTimeMillis() }
            _homeCardReceivedEvent.value = card
            android.util.Log.d("NearbyCard", "主页GATT收到名片: ${card.name}")
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "主页GATT解析失败: ${e.message}")
        }
    }

    /**
     * 转账指令格式：`CMD:TRANSFER|<REQ|DONE|FAIL|ACK>|<订单号>[|<发起方UID>|<名称>|<数量>|<备注>]`
     * REQ 会挂上 ACK 供发起方回读，作为"对方已收到请求"的握手成功标志。
     */
    private fun handleIncomingTransferCommand(data: String, device: BluetoothDevice?) {
        val parts = data.split("|")
        val kind = parts.getOrNull(1)
        val orderId = parts.getOrNull(2).orEmpty()
        if (orderId.isEmpty() || kind == null) return
        when (kind) {
            "REQ" -> {
                homePendingCommandAddress = device?.address
                homePendingCommandResponse = buildTransferAck(orderId)
                val signal = HomeTransferSignal(
                    status = "request",
                    orderId = orderId,
                    fromUid = parts.getOrNull(3).orEmpty(),
                    fromName = parts.getOrNull(4).orEmpty(),
                    amount = parts.getOrNull(5).orEmpty(),
                    reason = parts.getOrNull(6).orEmpty(),
                    deviceAddress = device?.address.orEmpty(),
                )
                // 同一订单重复送达（发起方重试）只回 ACK，不再重新弹窗
                if (_homeTransferSignal.value?.orderId != orderId) {
                    _homeTransferSignal.value = signal
                }
                android.util.Log.d("NearbyCard", "[HOME] 收到转账请求: ${signal.fromUid} 本机 ${signal.amount} (orderId=$orderId)")
            }

            "DONE", "FAIL" -> {
                val current = _homeTransferSignal.value
                if (current != null && current.orderId == orderId) {
                    _homeTransferSignal.value = current.copy(
                        status = if (kind == "DONE") "done" else "fail"
                    )
                    android.util.Log.d("NearbyCard", "[HOME] 转账 $kind: orderId=$orderId")
                }
            }

            else -> android.util.Log.d("NearbyCard", "[HOME] 未识别的转账指令: $data")
        }
    }

    private fun updateAdvertising(context: Context) {
        stopBleAdvertising()

        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
        if (!hasPermission) return

        val advertiser = adapter.bluetoothLeAdvertiser ?: return

        // 广播传完整UID（用于获取头像），名称截短到12字符
        // 注意：128位UUID的TLV头占19字节，service data的TLV头也占19字节，
        // 两者放同一包必然超过31字节限制导致广播失败。
        // 因此拆成主包(放UUID)+扫描响应(放service data)，与手表端一致。
        val fullUid = currentDeviceId.filter { it.isLetterOrDigit() }.take(13)
        // 广播只传UID，用户名由接收端本地判断；扫描响应数据需<=12字节，
        // 所以名称只能用ASCII且尽可能短
        val asciiName = when {
            currentIsAdmin -> "Admin"
            else -> currentDeviceName.filter { it.code in 32..126 }.take(12)
        }
        val confirmFlag = if (myConfirmStatus) "1" else "0"
        val adminFlag = if (currentIsAdmin) "1" else "0"
        // 广播格式: UID|名称|确认|管理员
        // 头像不通过广播传（太长），通过UID从服务器获取
        // 扫描响应限制：service data TLV头19字节，数据最多12字节
        // "UID|名称|0|0" 需控制总长<=12字节，所以这里UID和名称都要尽量短
        val shortUid = fullUid.take(8)
        // 名称优先取短缩写，确保总数据<=12字节：UID(<=8)+'|'+name+'|'+1+'|'+1 <=12
        val maxNameBytes = (12 - shortUid.length - 5).coerceAtLeast(1)
        var shortName = "?"
        var candidate = ""
        for (ch in asciiName) {
            val next = candidate + ch
            if (next.toByteArray(Charsets.UTF_8).size > maxNameBytes) break
            candidate = next
        }
        if (candidate.isNotEmpty()) shortName = candidate
        val deviceData = "$shortUid|$shortName|$confirmFlag|$adminFlag".toByteArray(Charsets.UTF_8)
        android.util.Log.d("NearbyCard", "广播数据长度: ${deviceData.size} bytes, 内容: $shortUid|$shortName|$confirmFlag|$adminFlag")

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .setTimeout(0)
            .build()

        // 主包放service UUID，扫描响应放service data，避免单包超31字节
        val advData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .addServiceUuid(ADVERTISE_UUID)
            .build()

        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .addServiceData(ADVERTISE_UUID, deviceData)
            .build()

        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                android.util.Log.d("NearbyCard", "广播更新成功 (主包+扫描响应, confirmFlag=$confirmFlag)")
            }

            override fun onStartFailure(errorCode: Int) {
                val reason = when (errorCode) {
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "数据太大"
                    ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "广播实例已满"
                    ADVERTISE_FAILED_ALREADY_STARTED -> "已在广播"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "内部错误"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "不支持BLE外设广播"
                    else -> "未知错误($errorCode)"
                }
                android.util.Log.e("NearbyCard", "广播更新失败: $errorCode ($reason)")
            }
        }

        try {
            advertiser.startAdvertising(settings, advData, scanResponse, advertiseCallback!!)
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "广播异常: ${e.message}")
        }
    }

    private fun startBleAdvertising(context: Context, deviceId: String, deviceName: String, confirmed: Boolean) {
        updateAdvertising(context)
    }

    private fun stopBleAdvertising() {
        advertiseCallback?.let { callback ->
            bluetoothAdapter?.bluetoothLeAdvertiser?.stopAdvertising(callback)
        }
        advertiseCallback = null
    }

    // ==================== BLE 扫描 ====================

    private fun startBleScan(context: Context) {
        android.util.Log.d("NearbyCard", "开始启动BLE扫描...")

        val adapter = bluetoothAdapter
        if (adapter == null) {
            android.util.Log.e("NearbyCard", "蓝牙适配器为空")
            return
        }
        if (!adapter.isEnabled) {
            android.util.Log.e("NearbyCard", "蓝牙未开启")
            return
        }

        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }

        if (!hasPermission) {
            android.util.Log.e("NearbyCard", "缺少蓝牙扫描权限")
            return
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            android.util.Log.e("NearbyCard", "无法获取BLE扫描器")
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .setReportDelay(0)
            .build()

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result?.let { processScanResult(context, it) }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { processScanResult(context, it) }
            }

            override fun onScanFailed(errorCode: Int) {
                android.util.Log.e("NearbyCard", "BLE扫描失败，错误码: $errorCode")
            }
        }

        try {
            scanner.startScan(null, settings, scanCallback!!)
            android.util.Log.d("NearbyCard", "BLE扫描已启动")
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "BLE扫描启动异常: ${e.message}")
        }
    }

    private fun stopBleScan() {
        scanCallback?.let { callback ->
            try {
                bluetoothLeScanner?.stopScan(callback)
            } catch (e: Exception) {}
        }
        scanCallback = null
    }

    private fun processScanResult(context: Context, result: ScanResult) {
        val device = result.device
        val rssi = result.rssi

        val deviceAddress = try {
            device.address
        } catch (e: SecurityException) {
            null
        } ?: device.hashCode().toString()

        val scanRecord = result.scanRecord ?: return

        // 调试：打印所有收到的服务UUID
        val serviceUuids = scanRecord.serviceUuids
        android.util.Log.d("NearbyCard", "[弹窗页扫描] 收到设备广播, RSSI=$rssi, UUIDs=$serviceUuids")

        val serviceData = scanRecord.getServiceData(ADVERTISE_UUID)

        // 缓存 device.name 到局部变量，避免多次调用 BluetoothDevice.getName()
        // 该方法每次调用都会查询蓝牙服务，可能在检查与使用之间返回值变化导致 NPE
        val deviceName = try { device.name } catch (e: SecurityException) { null }
        val dataString = when {
            serviceData != null && serviceData.isNotEmpty() -> {
                android.util.Log.d("NearbyCard", "[弹窗页扫描] 匹配到 ADVERTISE_UUID 服务数据")
                serviceData.toString(Charsets.UTF_8)
            }
            !deviceName.isNullOrBlank() && deviceName != "null" -> {
                android.util.Log.d("NearbyCard", "[弹窗页扫描] iOS 回退: 使用 LocalName=$deviceName")
                deviceName
            }
            else -> null
        } ?: return

        val parts = dataString.split("\\|".toRegex())

        if (parts.size >= 3) {
            val fullUid = parts[0]
            val shortName = parts[1]
            val remoteLocked = parts[2] == "1"
            // 解析管理员标识（如果有）
            val remoteIsAdmin = if (parts.size >= 4) parts[3] == "1" else false
            // 头像不通过广播传，通过UID从服务器获取

            // 过滤自己：完整UID匹配、后5位匹配、或前8位匹配（与广播截断一致）
            val myFullUid = currentDeviceId.filter { it.isLetterOrDigit() }
            val myShortUid = currentDeviceId.takeLast(5).filter { it.isLetterOrDigit() }
            val myPrefixUid = myFullUid.take(8)
            if (fullUid == myFullUid || fullUid == myShortUid || fullUid == myPrefixUid) {
                return
            }

            val currentList = _discoveredDevices.value.toMutableList()

            var existingIndex = currentList.indexOfFirst { it.deviceId == fullUid }
            if (existingIndex < 0) {
                existingIndex = currentList.indexOfFirst { it.deviceAddress == deviceAddress }
            }

            val now = System.currentTimeMillis()
            val presetAccount = com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(context, fullUid)
            var remoteLockChanged = false
            if (existingIndex >= 0) {
                val existingDevice = currentList[existingIndex]
                val newRemoteLocked = remoteLocked || existingDevice.remoteLocked

                if (newRemoteLocked != existingDevice.remoteLocked) {
                    android.util.Log.d("NearbyCard", "*** [$shortName] 锁定状态变化 ***")
                    remoteLockChanged = true
                }

                // RSSI 平滑处理（EMA 指数移动平均），避免信号波动导致列表跳动
                val smoothedRssi = (existingDevice.rssi * 0.7f + rssi * 0.3f).toInt()

                // 更新时保留已有的用户名（可能是从API获取的完整名），不覆盖为截断名
                currentList[existingIndex] = existingDevice.copy(
                    deviceId = fullUid,
                    deviceAddress = deviceAddress,
                    isAdmin = remoteIsAdmin || existingDevice.isAdmin,
                    rssi = smoothedRssi,
                    localLocked = existingDevice.localLocked,
                    remoteLocked = newRemoteLocked,
                    lastSeenAt = now
                )
            } else {
                // 预置账号（来自远端 DevU.json）固定用户名和头像，不走API
                val initialName = when {
                    remoteIsAdmin -> presetAccount?.title?.takeIf { it.isNotBlank() } ?: "管理员"
                    presetAccount != null -> presetAccount.title
                    else -> shortName
                }
                val initialAvatar = when {
                    remoteIsAdmin -> presetAccount?.avatarUrl
                        ?: "https://cdn.lightxi.com/cloudreve/uploads/2026/01/15/ffyYzxDk_icon_or.png"
                    presetAccount != null -> presetAccount.avatarUrl.orEmpty()
                    else -> ""
                }
                currentList.add(NearbyDevice(
                    deviceId = fullUid,
                    deviceName = initialName,
                    deviceAddress = deviceAddress,
                    avatarUrl = initialAvatar,
                    isAdmin = remoteIsAdmin,
                    rssi = rssi,
                    localLocked = false,
                    remoteLocked = remoteLocked,
                    lastSeenAt = now
                ))
                android.util.Log.d("NearbyCard", "发现: $shortName (UID=$fullUid), 管理员=$remoteIsAdmin, 预置=${presetAccount != null}, 锁定=$remoteLocked")
                // 非预置账号才通过UID获取用户信息和头像
                if (!remoteIsAdmin && presetAccount == null) {
                    fetchUserInfoByUid(fullUid)
                }
            }
            // 不按 RSSI 排序，保持首次发现顺序，避免列表频繁跳动
            _discoveredDevices.value = currentList

            // 远端锁定状态变化时重新检查交换条件
            // 修复手表被动锁定场景：手表扫描到手机锁定后自动锁定，
            // 手机扫描到手表锁定后需重新检查是否双方都已锁定以触发 GATT 交换
            if (remoteLockChanged) {
                checkAndExecuteExchange(context, deviceAddress)
            }

            // RSSI 自动交换检测
            checkAndTriggerAutoExchange(deviceAddress, rssi)
        }
    }

    /**
     * 检测 RSSI 信号强度，当设备足够近时自动触发交换。
     * 靠近模式使用更严格阈值（-30dBm），蓝牙交换模式保持原阈值（-38dBm）。
     */
    private fun checkAndTriggerAutoExchange(deviceAddress: String, rssi: Int) {
        val threshold = if (isProximityMode) PROXIMITY_RSSI_THRESHOLD else RSSI_AUTO_EXCHANGE_THRESHOLD
        val countThreshold = if (isProximityMode) PROXIMITY_SIGNAL_COUNT_THRESHOLD else RSSI_SIGNAL_COUNT_THRESHOLD
        val cooldown = if (isProximityMode) PROXIMITY_AUTO_EXCHANGE_COOLDOWN_MS else AUTO_EXCHANGE_COOLDOWN_MS

        if (rssi >= threshold) {
            val count = (deviceSignalCount[deviceAddress] ?: 0) + 1
            deviceSignalCount[deviceAddress] = count

            val lastTime = lastAutoExchangeTime[deviceAddress] ?: 0L
            val now = System.currentTimeMillis()
            if (now - lastTime < cooldown) {
                return // 冷却中
            }

            if (count >= countThreshold) {
                android.util.Log.d("NearbyCard", "[RSSI] 设备 $deviceAddress 信号强 ($rssi dBm)，连续 $count 次，触发自动交换")
                lastAutoExchangeTime[deviceAddress] = now
                deviceSignalCount[deviceAddress] = 0
                _autoExchangeEvent.value = deviceAddress
            }
        } else {
            // 信号弱，重置计数
            deviceSignalCount[deviceAddress] = 0
        }
    }

    fun clearAutoExchangeEvent() {
        _autoExchangeEvent.value = null
    }

    // ==================== 主页背景检测方法 ====================

    fun setHomeCard(card: IdentityCard) {
        homeCachedMyCard = card
    }

    fun startHomeDetection(
        context: Context,
        deviceId: String,
        deviceName: String,
        avatarUrl: String = "",
        isAdmin: Boolean = false,
        owner: String = "default",
        /** false = 只广播自己的 UID（小镇助手页在线状态），不触发名片自动交换 */
        triggerExchange: Boolean = true,
        /** false = 只广播不扫描（小镇助手页仅需被交易方发现） */
        scanEnabled: Boolean = true,
        /** true = 即使不做名片交换也开 GATT 服务器，用来接收憨币转账指令 */
        hostCommands: Boolean = false,
    ) {
        appContext = context.applicationContext
        android.util.Log.d("NearbyCard", "=== 启动主页背景检测 (owner=$owner, exchange=$triggerExchange, scan=$scanEnabled) ===")
        android.util.Log.d("NearbyCard", "使用 UUID: $HOME_ADVERTISE_UUID")

        // 确保停止弹窗页通道，避免干扰
        if (_isDiscovering.value) {
            android.util.Log.d("NearbyCard", "停止弹窗页通道以避免干扰")
            stopDiscovery()
        }

        val alreadyRunning = _isHomeDetecting.value
        homeDetectionOwners.add(owner)
        if (triggerExchange) homeExchangeOwners.add(owner) else homeExchangeOwners.remove(owner)

        currentDeviceId = deviceId
        currentDeviceName = deviceName
        currentAvatarUrl = avatarUrl
        currentIsAdmin = isAdmin

        _isHomeDetecting.value = true
        _homeStrongSignalEvent.value = null

        if (bluetoothAdapter == null) {
            initialize(context)
        }

        // 已在运行（另一个页面先申请了通道）：保留原扫描/广播，按新拥有者补齐扫描能力，
        // 不能整段重启，否则会把先申请者的设备快照和 GATT 服务清掉
        if (alreadyRunning) {
            if (scanEnabled) {
                startHomeScanIfNeeded(context, withGattServer = triggerExchange || hostCommands)
            }
            ensureHomeGattServer(context, needed = triggerExchange || hostCommands)
            updateHomeAdvertising(context)
            return
        }

        if (scanEnabled) {
            _homeCardReceivedEvent.value = null
            // 只有名片交换需要接收名片；小镇助手在线状态、憨币交易等待只扫描不接名片
        }
        ensureHomeGattServer(context, needed = triggerExchange || hostCommands)
        startHomeBleAdvertising(context)
        if (scanEnabled) {
            startHomeBleScan(context)
            startHomeDeviceTimeoutChecker()
        } else {
            _homeDiscoveredDevices.value = emptyList()
        }
        startHomeAdvertiseRefresh(context)

        android.util.Log.d("NearbyCard", "=== 首页通道扫描已启动，UUID=$HOME_ADVERTISE_UUID ===")
    }

    /** 需要接收转账指令/名片时确保主页 GATT 服务器已开（已开则不重复开） */
    private fun ensureHomeGattServer(context: Context, needed: Boolean) {
        if (!needed || homeGattServer != null) return
        _homeCardReceivedEvent.value = null
        startHomeGattServer(context)
    }

    /** 已启动的主页通道缺少扫描能力时补齐（小镇助手页先广播，交易等待弹窗再需要扫描） */
    private fun startHomeScanIfNeeded(context: Context, withGattServer: Boolean) {
        if (withGattServer && homeGattServer == null) {
            _homeCardReceivedEvent.value = null
            startHomeGattServer(context)
        }
        if (homeScanCallback != null) return
        startHomeBleScan(context)
        startHomeDeviceTimeoutChecker()
    }

    /**
     * 注销一个拥有者。仍有其他页面在使用通道时只注销自己，保持广播/扫描继续。
     */
    fun stopHomeDetection(owner: String = "default") {
        homeDetectionOwners.remove(owner)
        homeExchangeOwners.remove(owner)
        if (homeDetectionOwners.isNotEmpty()) {
            if (homeExchangeOwners.isEmpty()) _homeStrongSignalEvent.value = null
            android.util.Log.d("NearbyCard", "首页通道仍被 ${homeDetectionOwners.size} 个页面使用，仅注销 owner=$owner")
            return
        }
        stopHomeDetectionInternal()
    }

    /** 名片交换弹窗启动时会抢占通道，需要无视引用计数直接关停 */
    private fun forceStopHomeDetection() {
        homeDetectionOwners.clear()
        homeExchangeOwners.clear()
        stopHomeDetectionInternal()
    }

    private fun stopHomeDetectionInternal() {
        android.util.Log.d("NearbyCard", "=== 停止首页通道 ===")
        _isHomeDetecting.value = false

        stopHomeBleAdvertising()
        stopHomeBleScan()
        stopHomeGattServer()

        homeDeviceTimeoutJob?.cancel()
        homeDeviceTimeoutJob = null
        homeAdvertiseRefreshJob?.cancel()
        homeAdvertiseRefreshJob = null

        lastHomeExchangeAt.clear()
        homeDeviceSnapshots.clear()
        homeStrongSignalHoldJob?.cancel()
        homeStrongSignalHoldJob = null
        homeStrongCandidateAddress = null
        homeExchangePaused = false
        _homeStrongSignalEvent.value = null
        _homeDiscoveredDevices.value = emptyList()
        _homeTransferSignal.value = null
        homePendingCommandResponse = null
        homePendingCommandAddress = null

        android.util.Log.d("NearbyCard", "首页通道已完全停止，设备列表已清空")
    }

    fun clearHomeStrongSignalEvent() {
        _homeStrongSignalEvent.value = null
    }

    fun clearHomeCardReceivedEvent() {
        _homeCardReceivedEvent.value = null
    }

    fun clearHomeTransferSignal() {
        _homeTransferSignal.value = null
    }

    private fun startHomeAdvertiseRefresh(context: Context) {
        homeAdvertiseRefreshJob?.cancel()
        homeAdvertiseRefreshJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                delay(ADVERTISE_REFRESH_INTERVAL_MS)
                if (_isHomeDetecting.value) {
                    android.util.Log.d("NearbyCard", "刷新主页BLE广播...")
                    updateHomeAdvertising(context)
                }
            }
        }
    }

    private fun startHomeDeviceTimeoutChecker() {
        homeDeviceTimeoutJob?.cancel()
        homeDeviceTimeoutJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                delay(2000L)
                val now = System.currentTimeMillis()
                val beforeCount = _homeDiscoveredDevices.value.size
                val filtered = _homeDiscoveredDevices.value.filter { device ->
                    val elapsed = now - device.lastSeenAt
                    val keep = elapsed <= HOME_DEVICE_TIMEOUT_MS
                    keep
                }
                if (filtered.size != beforeCount) {
                    _homeDiscoveredDevices.value = filtered
                }
            }
        }
    }

    private fun startHomeGattServer(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val manager = bluetoothManager ?: return

        val service = BluetoothGattService(HOME_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        val characteristic = BluetoothGattCharacteristic(
            HOME_CHARACTERISTIC_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_WRITE or BluetoothGattCharacteristic.PERMISSION_READ
        )
        service.addCharacteristic(characteristic)

        homeGattServerCallback = object : BluetoothGattServerCallback() {
            private val preparedWriteBuffers = mutableMapOf<String, ByteArrayOutputStream>()
            private val incomingCardBuffers = mutableMapOf<String, ByteArrayOutputStream>()

            override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    device?.address?.let {
                        preparedWriteBuffers.remove(it)
                        incomingCardBuffers.remove(it)
                    }
                }
            }

            private fun tryHandleHomeIncomingBytes(buffer: ByteArray, device: BluetoothDevice?) {
                val parsed = tryParsePacketFromBuffer(buffer)
                if (parsed != null) {
                    val (json, _) = parsed
                    android.util.Log.d("NearbyCard", "主页GATT: 解析新格式名片 (${json.length}字符)")
                    handleHomeIncomingData(json, device)
                    return
                }
                if (looksLikeLegacyOrCommand(buffer)) {
                    val data = String(buffer, Charsets.UTF_8)
                    handleHomeIncomingData(data, device)
                }
            }

            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice?, requestId: Int,
                characteristic: BluetoothGattCharacteristic?, preparedWrite: Boolean,
                responseNeeded: Boolean, offset: Int, value: ByteArray?
            ) {
                if (characteristic?.uuid == HOME_CHARACTERISTIC_UUID && value != null) {
                    val key = device?.address ?: "unknown"
                    if (preparedWrite) {
                        // 累积分段写入数据（先按原始 bytes 累积，避免 UTF-8 字符被分段截断）
                        val stream = preparedWriteBuffers.getOrPut(key) { ByteArrayOutputStream() }
                        stream.write(value)
                        android.util.Log.d("NearbyCard", "主页GATT: 系统分段写入 (${value.size} bytes, offset=$offset, 累计=${stream.size()} bytes)")
                    } else {
                        // 应用层分段写入：按设备地址累积，收齐后解析
                        val stream = incomingCardBuffers.getOrPut(key) { ByteArrayOutputStream() }
                        stream.write(value)
                        val buffer = stream.toByteArray()
                        val parsed = tryParsePacketFromBuffer(buffer)
                        if (parsed != null) {
                            val (json, remaining) = parsed
                            android.util.Log.d("NearbyCard", "主页GATT: 应用层分段名片收齐 (${json.length}字符)")
                            handleHomeIncomingData(json, device)
                            stream.reset()
                            stream.write(remaining)
                            if (stream.size() == 0) incomingCardBuffers.remove(key)
                        } else if (looksLikeLegacyOrCommand(buffer)) {
                            // 兼容旧格式/iOS：直接 JSON 或转账指令
                            val data = String(buffer, Charsets.UTF_8)
                            // 验证数据完整性（分段写入时可能不完整；指令本身一次写入就是完整一条）
                            val isComplete = isCompleteTransferCommand(data) || try {
                                org.json.JSONObject(data); true
                            } catch (e: Exception) { false }
                            if (isComplete) {
                                handleHomeIncomingData(data, device)
                                incomingCardBuffers.remove(key)
                            }
                            // JSON 不完整时继续累积，不处理
                        }
                    }
                    if (responseNeeded) {
                        homeGattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                    }
                }
            }

            override fun onExecuteWrite(device: BluetoothDevice?, requestId: Int, execute: Boolean) {
                if (execute) {
                    val key = device?.address ?: "unknown"
                    val stream = preparedWriteBuffers[key]
                    if (stream != null) {
                        val buffer = stream.toByteArray()
                        tryHandleHomeIncomingBytes(buffer, device)
                        preparedWriteBuffers.remove(key)
                    }
                } else {
                    device?.address?.let { preparedWriteBuffers.remove(it) }
                }
                homeGattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, 0, byteArrayOf())
            }

            override fun onCharacteristicReadRequest(
                device: BluetoothDevice?, requestId: Int,
                offset: Int, characteristic: BluetoothGattCharacteristic?
            ) {
                if (characteristic?.uuid == HOME_CHARACTERISTIC_UUID) {
                    // 优先回读命令响应（转账 ACK），否则回名片 JSON
                    val packet = transferAckBytes(device?.address) ?: run {
                        val myCard = homeCachedMyCard
                        if (myCard != null) cardToJson(myCard).toByteArray(Charsets.UTF_8) else byteArrayOf()
                    }
                    val chunkSize = 509
                    val chunk = if (offset < packet.size) {
                        packet.copyOfRange(offset, minOf(offset + chunkSize, packet.size))
                    } else byteArrayOf()
                    homeGattServer?.sendResponse(device!!, requestId, BluetoothGatt.GATT_SUCCESS, offset, chunk)
                }
            }
        }

        homeGattServer = manager.openGattServer(context, homeGattServerCallback)
        homeGattServer?.addService(service)
        android.util.Log.d("NearbyCard", "主页GATT服务器已启动")
    }

    private fun stopHomeGattServer() {
        homeGattServer?.close()
        homeGattServer = null
        homeGattServerCallback = null
    }

    private fun updateHomeAdvertising(context: Context) {
        stopHomeBleAdvertising()

        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
        if (!hasPermission) return

        val advertiser = adapter.bluetoothLeAdvertiser ?: return

        val fullUid = currentDeviceId.filter { it.isLetterOrDigit() }
        val asciiName = when {
            currentIsAdmin -> "管理员"
            else -> currentDeviceName.filter { it.code in 32..126 }.take(12)
        }
        val adminFlag = if (currentIsAdmin) "1" else "0"
        val deviceData = "$fullUid|$asciiName|0|$adminFlag".toByteArray(Charsets.UTF_8)

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .setTimeout(0)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(HOME_ADVERTISE_UUID)
            .addServiceData(HOME_ADVERTISE_UUID, deviceData)
            .build()

        homeAdvertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                android.util.Log.d("NearbyCard", "主页广播更新成功")
            }
            override fun onStartFailure(errorCode: Int) {
                android.util.Log.e("NearbyCard", "主页广播更新失败, code=$errorCode")
            }
        }

        try {
            advertiser.startAdvertising(settings, data, homeAdvertiseCallback!!)
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "主页广播异常: ${e.message}")
        }
    }

    private fun startHomeBleAdvertising(context: Context) {
        updateHomeAdvertising(context)
    }

    private fun stopHomeBleAdvertising() {
        homeAdvertiseCallback?.let { callback ->
            bluetoothAdapter?.bluetoothLeAdvertiser?.stopAdvertising(callback)
        }
        homeAdvertiseCallback = null
    }

    private fun startHomeBleScan(context: Context) {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
        if (!hasPermission) return

        val scanner = adapter.bluetoothLeScanner ?: return

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .setReportDelay(0)
            .build()

        homeScanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result?.let { processHomeScanResult(context, it) }
            }
            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { processHomeScanResult(context, it) }
            }
            override fun onScanFailed(errorCode: Int) {
                android.util.Log.e("NearbyCard", "主页BLE扫描失败，错误码: $errorCode")
            }
        }

        try {
            scanner.startScan(null, settings, homeScanCallback!!)
            android.util.Log.d("NearbyCard", "主页BLE扫描已启动")
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "主页BLE扫描启动异常: ${e.message}")
        }
    }

    private fun stopHomeBleScan() {
        homeScanCallback?.let { callback ->
            try {
                bluetoothLeScanner?.stopScan(callback)
            } catch (e: Exception) {}
        }
        homeScanCallback = null
    }

    private fun processHomeScanResult(context: Context, result: ScanResult) {
        val device = result.device
        val rssi = result.rssi

        val deviceAddress = try {
            device.address
        } catch (e: SecurityException) {
            null
        } ?: device.hashCode().toString()

        val scanRecord = result.scanRecord ?: return

        // 调试：打印所有收到的服务UUID
        val serviceUuids = scanRecord.serviceUuids
        android.util.Log.d("NearbyCard", "[首页扫描] 收到设备广播, RSSI=$rssi, UUIDs=$serviceUuids")

        val serviceData = scanRecord.getServiceData(HOME_ADVERTISE_UUID)

        // 缓存 device.name 到局部变量，避免多次调用 BluetoothDevice.getName()
        // 该方法每次调用都会查询蓝牙服务，可能在检查与使用之间返回值变化导致 NPE
        val deviceName = try { device.name } catch (e: SecurityException) { null }
        val dataString = when {
            serviceData != null && serviceData.isNotEmpty() -> {
                android.util.Log.d("NearbyCard", "[首页扫描] 匹配到 HOME_ADVERTISE_UUID 服务数据")
                serviceData.toString(Charsets.UTF_8)
            }
            !deviceName.isNullOrBlank() && deviceName != "null" -> {
                android.util.Log.d("NearbyCard", "[首页扫描] iOS 回退: 使用 LocalName=$deviceName")
                deviceName
            }
            else -> null
        } ?: return

        val parts = dataString.split("\\|".toRegex())

        if (parts.size >= 3) {
            val fullUid = parts[0]
            val shortName = parts[1]
            val remoteIsAdmin = if (parts.size >= 4) parts[3] == "1" else false

            val myFullUid = currentDeviceId.filter { it.isLetterOrDigit() }
            val myShortUid = currentDeviceId.takeLast(5).filter { it.isLetterOrDigit() }
            if (fullUid == myFullUid || fullUid == myShortUid) {
                return
            }

            val currentList = _homeDiscoveredDevices.value.toMutableList()
            var existingIndex = currentList.indexOfFirst { it.deviceId == fullUid }
            if (existingIndex < 0) {
                existingIndex = currentList.indexOfFirst { it.deviceAddress == deviceAddress }
            }

            val now = System.currentTimeMillis()
            val presetAccount = com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(context, fullUid)
            if (existingIndex >= 0) {
                val existingDevice = currentList[existingIndex]
                currentList[existingIndex] = existingDevice.copy(
                    deviceId = fullUid,
                    deviceAddress = deviceAddress,
                    isAdmin = remoteIsAdmin || existingDevice.isAdmin,
                    rssi = rssi,
                    lastSeenAt = now
                )
                // 首次拉取失败/新增时没触发到，这里按节流继续补头像
                if (!remoteIsAdmin && presetAccount == null && existingDevice.avatarUrl.isBlank()) {
                    fetchUserInfoByUid(fullUid)
                }
            } else {
                val initialName = when {
                    remoteIsAdmin -> presetAccount?.title?.takeIf { it.isNotBlank() } ?: "管理员"
                    presetAccount != null -> presetAccount.title
                    else -> shortName
                }
                val initialAvatar = when {
                    remoteIsAdmin -> presetAccount?.avatarUrl
                        ?: "https://cdn.lightxi.com/cloudreve/uploads/2026/01/15/ffyYzxDk_icon_or.png"
                    presetAccount != null -> presetAccount.avatarUrl.orEmpty()
                    else -> ""
                }
                currentList.add(NearbyDevice(
                    deviceId = fullUid,
                    deviceName = initialName,
                    deviceAddress = deviceAddress,
                    avatarUrl = initialAvatar,
                    isAdmin = remoteIsAdmin,
                    rssi = rssi,
                    localLocked = false,
                    remoteLocked = false,
                    lastSeenAt = now
                ))
                if (!remoteIsAdmin && presetAccount == null) {
                    fetchUserInfoByUid(fullUid)
                }
            }
            _homeDiscoveredDevices.value = currentList.sortedByDescending { it.rssi }
            // 留一份最新设备快照：列表会因超时被清空，触发交换时仍需要设备信息
            _homeDiscoveredDevices.value.firstOrNull { it.deviceAddress == deviceAddress }
                ?.let { homeDeviceSnapshots[deviceAddress] = it }

            // 主页强信号检测
            checkHomeStrongSignal(deviceAddress, rssi)
        }
    }

    private fun checkHomeStrongSignal(deviceAddress: String, rssi: Int) {
        // 小镇助手页只做在线广播，不触发名片自动交换
        if (homeExchangeOwners.isEmpty()) return
        // 确认交换弹窗展示期间暂停自动触发
        if (homeExchangePaused) return

        // 同设备交换后 2s 内不重复交换（触发时与交换成功时都会盖章；双方同款逻辑 → 相互屏蔽）
        val now = System.currentTimeMillis()
        if (now - (lastHomeExchangeAt[deviceAddress] ?: 0L) < HOME_REEXCHANGE_BLOCK_MS) return

        // 距离不再限制，只认当前信号最强（最近）的设备，成为候选后立刻触发，不等计时。
        // 候选切换仍带滞后：只有原候选已从列表消失、或新设备明显更强时才夺权，
        // 否则两台设备 rssi 抖动会来回抢触发
        if (homeStrongCandidateAddress != deviceAddress) {
            val candidateDevice = homeStrongCandidateAddress?.let { addr ->
                _homeDiscoveredDevices.value.firstOrNull { it.deviceAddress == addr }
            }
            if (candidateDevice != null && rssi <= candidateDevice.rssi + HOME_CANDIDATE_HYSTERESIS_DB) return
            homeStrongCandidateAddress = deviceAddress
            // 触发即挂 2s 屏蔽：双方几乎同时满足条件时也只会各触发一条 GATT 流
            lastHomeExchangeAt[deviceAddress] = now
            homeStrongSignalHoldJob = CoroutineScope(Dispatchers.IO).launch {
                try {
                    // 保留少量随机延迟，避免双方同时连接对方
                    delay((Math.random() * 300).toLong())
                    if (homeExchangePaused) return@launch
                    if (homeStrongCandidateAddress != deviceAddress) return@launch
                    // 用快照而不是现场查列表：设备可能刚好被超时清理掉
                    val snapshot = homeDeviceSnapshots[deviceAddress]
                        ?: _homeDiscoveredDevices.value.firstOrNull { it.deviceAddress == deviceAddress }
                        ?: return@launch
                    android.util.Log.d("NearbyCard", "[HOME] 最近设备 $deviceAddress (${rssi}dBm) 立即触发主页交换")
                    // 先置空再赋值：StateFlow 相同值不重发，若上一次事件在 UI 未组合时被滞留，
                    // 直接赋同值会让这一次永远送不到（表现为「有时完全没反应」）
                    _homeStrongSignalEvent.value = null
                    _homeStrongSignalEvent.value = snapshot
                } finally {
                    // 触发后释放候选位：同设备再触发由 2s 屏蔽挡，其他设备可立即成为候选
                    if (homeStrongCandidateAddress == deviceAddress) {
                        homeStrongCandidateAddress = null
                        homeStrongSignalHoldJob = null
                    }
                }
            }
        }
    }

    /**
     * 确认交换弹窗展示期间调用：停止本机广播并暂停自动触发/发送。
     */
    fun pauseHomeExchange() {
        homeExchangePaused = true
        homeStrongSignalHoldJob?.cancel()
        homeStrongSignalHoldJob = null
        homeStrongCandidateAddress = null
        appContext?.let { stopHomeBleAdvertising() }
        android.util.Log.d("NearbyCard", "[HOME] 确认弹窗展示中：暂停广播与自动触发")
    }

    /**
     * 确认交换（或关闭弹窗）后调用：恢复广播与自动触发。
     */
    fun resumeHomeExchange() {
        if (!homeExchangePaused) return
        homeExchangePaused = false
        appContext?.let { updateHomeAdvertising(it) }
        android.util.Log.d("NearbyCard", "[HOME] 交换流程结束：恢复广播与自动触发")
    }

    /**
     * 主页直接发送名片（无需双方确认，信号足够强就直接交换）
     */
    suspend fun sendHomeCardViaGatt(context: Context, targetDevice: NearbyDevice, myCard: IdentityCard): Result<Unit> = withContext(Dispatchers.IO) {
        appContext = context.applicationContext
        // 确认交换弹窗展示期间不发送信号
        if (homeExchangePaused) {
            android.util.Log.d("NearbyCard", "[HOME] 弹窗展示中，跳过主页名片发送")
            return@withContext Result.failure(Exception("交换已暂停"))
        }
        try {
            android.util.Log.d("NearbyCard", "=== 主页GATT发送名片给 ${targetDevice.deviceName} ===")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    return@withContext Result.failure(Exception("缺少蓝牙连接权限"))
                }
            }

            val device = bluetoothAdapter?.getRemoteDevice(targetDevice.deviceAddress)
                ?: return@withContext Result.failure(Exception("无法获取蓝牙设备"))

            homeCachedMyCard = myCard

            val result = performHomeGattExchange(context, device, myCard)
            // 交换成功即对同设备挂 2s 再交换屏蔽
            result.onSuccess {
                lastHomeExchangeAt[targetDevice.deviceAddress] = System.currentTimeMillis()
            }
            result
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "主页GATT发送异常: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * 通过主页通道向附近设备发一条指令（憨币转账），可选回读对方响应。
     *
     * 与名片交换走同一个 GATT 服务但完全独立的链路：不写名片、不产生
     * homeCardReceivedEvent，所以转账握手不会污染名片交换的记录与弹窗。
     */
    suspend fun sendHomeCommand(
        context: Context,
        targetAddress: String,
        payload: String,
        awaitResponse: Boolean,
        timeoutMs: Long = 8000L,
    ): Result<String?> = withContext(Dispatchers.IO) {
        appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext Result.failure(Exception("缺少蓝牙连接权限"))
        }
        val device = bluetoothAdapter?.takeIf { it.isEnabled }?.getRemoteDevice(targetAddress)
            ?: return@withContext Result.failure(Exception("无法获取蓝牙设备"))
        runCatching { performHomeGattCommand(context, device, payload, awaitResponse, timeoutMs) }
            .getOrElse { Result.failure(Exception("指令发送异常: ${it.message}")) }
    }

    private suspend fun performHomeGattCommand(
        context: Context,
        device: BluetoothDevice,
        payload: String,
        awaitResponse: Boolean,
        timeoutMs: Long,
    ): Result<String?> = suspendCancellableCoroutine { continuation ->
        var gattConnection: BluetoothGatt? = null
        var negotiatedMtu = 23
        var pendingWriteResult: CompletableDeferred<Boolean>? = null
        var finished = false

        fun finish(result: Result<String?>) {
            if (finished) return
            finished = true
            if (continuation.isActive) continuation.resume(result)
            CoroutineScope(Dispatchers.IO).launch {
                delay(200)
                runCatching { gattConnection?.disconnect() }
            }
        }

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        gattConnection = gatt
                        gatt?.requestMtu(512)
                    }

                    BluetoothProfile.STATE_DISCONNECTED -> {
                        runCatching { gatt?.close() }
                        finish(Result.failure(Exception("GATT连接断开")))
                    }
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                negotiatedMtu = mtu
                gatt?.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                val characteristic = gatt?.getService(HOME_SERVICE_UUID)
                    ?.getCharacteristic(HOME_CHARACTERISTIC_UUID)
                if (gatt == null || characteristic == null) {
                    finish(Result.failure(Exception("对方没有开放名片服务")))
                    return
                }
                CoroutineScope(Dispatchers.IO).launch {
                    val written = sendRawJsonBytes(
                        gatt,
                        characteristic,
                        payload.toByteArray(Charsets.UTF_8),
                        negotiatedMtu,
                    ) {
                        val deferred = CompletableDeferred<Boolean>()
                        pendingWriteResult = deferred
                        deferred.await()
                    }
                    when {
                        !written -> finish(Result.failure(Exception("指令写入失败")))
                        !awaitResponse -> finish(Result.success(null))
                        else -> gatt.readCharacteristic(characteristic)
                    }
                }
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt?,
                characteristic: BluetoothGattCharacteristic?,
                status: Int
            ) {
                val deferred = pendingWriteResult
                pendingWriteResult = null
                deferred?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt?,
                characteristic: BluetoothGattCharacteristic?,
                status: Int
            ) {
                val value = characteristic?.value
                if (status == BluetoothGatt.GATT_SUCCESS && value != null && value.isNotEmpty()) {
                    finish(Result.success(String(value, Charsets.UTF_8)))
                } else {
                    finish(Result.failure(Exception("对方没有响应")))
                }
            }
        }

        try {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) {
            finish(Result.failure(Exception("连接GATT失败")))
        }

        CoroutineScope(Dispatchers.IO).launch {
            delay(timeoutMs)
            if (!finished) {
                runCatching { gattConnection?.disconnect() }
                finish(Result.failure(Exception("握手超时")))
            }
        }
    }

    private suspend fun performHomeGattExchange(context: Context, device: BluetoothDevice, myCard: IdentityCard): Result<Unit> = suspendCancellableCoroutine { continuation ->
        var gattConnection: BluetoothGatt? = null
        var writeCompleted = false
        var negotiatedMtu = 23
        val readBuffer = ByteArrayOutputStream()
        var pendingWriteResult: CompletableDeferred<Boolean>? = null

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gattConnection = gatt
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        gatt?.requestMtu(512)
                    } else {
                        gatt?.discoverServices()
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt?.close()
                    if (!writeCompleted && continuation.isActive) {
                        continuation.resume(Result.failure(Exception("GATT连接断开")))
                    }
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                negotiatedMtu = mtu
                gatt?.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    val service = gatt?.getService(HOME_SERVICE_UUID)
                    val characteristic = service?.getCharacteristic(HOME_CHARACTERISTIC_UUID)
                    if (characteristic != null && gatt != null) {
                        CoroutineScope(Dispatchers.IO).launch {
                            val success = sendCardData(
                                gatt,
                                characteristic,
                                myCard,
                                negotiatedMtu
                            ) {
                                val deferred = CompletableDeferred<Boolean>()
                                pendingWriteResult = deferred
                                deferred.await()
                            }
                            if (success) {
                                writeCompleted = true
                                readBuffer.reset()
                                gatt.readCharacteristic(characteristic)
                            } else {
                                if (continuation.isActive) {
                                    continuation.resume(Result.failure(Exception("写入失败")))
                                }
                                gatt.disconnect()
                            }
                        }
                    } else {
                        gatt?.disconnect()
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(Exception("找不到特征值")))
                        }
                    }
                } else {
                    gatt?.disconnect()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("服务发现失败")))
                    }
                }
            }

            override fun onCharacteristicWrite(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                val deferred = pendingWriteResult
                pendingWriteResult = null
                if (deferred != null) {
                    deferred.complete(status == BluetoothGatt.GATT_SUCCESS)
                    return
                }
                // 兜底
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("写入失败")))
                    }
                    gatt?.disconnect()
                }
            }

            private fun finishReadSuccess(data: String) {
                try {
                    val card = parseCardFromJson(data)
                    _homeCardReceivedEvent.value = card
                    android.util.Log.d("NearbyCard", "主页读取到对方名片: ${card.name}")
                } catch (e: Exception) {
                    android.util.Log.e("NearbyCard", "主页解析回传数据失败: ${e.message}")
                }
                if (continuation.isActive) {
                    continuation.resume(Result.success(Unit))
                }
                CoroutineScope(Dispatchers.IO).launch {
                    delay(500)
                    gattConnection?.disconnect()
                }
            }

            override fun onCharacteristicRead(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && characteristic != null) {
                    val value = characteristic.value
                    if (value != null && value.isNotEmpty()) {
                        readBuffer.write(value)
                        android.util.Log.d("NearbyCard", "主页读取到数据块 (${value.size} bytes, 累计${readBuffer.size()} bytes)")

                        val parsed = tryParsePacketFromBuffer(readBuffer.toByteArray())
                        if (parsed != null) {
                            val (json, remaining) = parsed
                            readBuffer.reset()
                            readBuffer.write(remaining)
                            finishReadSuccess(json)
                            return
                        }

                        // Legacy/raw JSON 回退（iOS 设备直接返回原始 JSON，无 4 字节长度头）
                        val rawBuffer = readBuffer.toByteArray()
                        if (looksLikeLegacyOrCommand(rawBuffer)) {
                            val rawString = String(rawBuffer, Charsets.UTF_8)
                            try {
                                org.json.JSONObject(rawString) // 验证 JSON 完整性
                                readBuffer.reset()
                                finishReadSuccess(rawString)
                                return
                            } catch (e: Exception) {
                                android.util.Log.d("NearbyCard", "主页原始JSON尚未收齐 (${rawBuffer.size} bytes)，继续读取")
                            }
                        }

                        // 没收齐，继续读取
                        gatt?.readCharacteristic(characteristic)
                        return
                    }
                }
                // 读取失败或空数据，仍然 resume 避免挂死
                if (continuation.isActive) {
                    continuation.resume(Result.success(Unit))
                }
                CoroutineScope(Dispatchers.IO).launch {
                    delay(500)
                    gatt?.disconnect()
                }
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, gattCallback)
            }
        } catch (e: Exception) {
            if (continuation.isActive) {
                continuation.resume(Result.failure(Exception("连接GATT失败")))
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            delay(15000)
            if (!writeCompleted && continuation.isActive) {
                gattConnection?.disconnect()
                continuation.resume(Result.failure(Exception("GATT交换超时")))
            }
        }
    }

    // ==================== 工具方法 ====================

    private fun cardToJson(card: IdentityCard): String {
        val safeAvatar = if (card.avatar.length > 1000) "" else card.avatar
        // 交换名片时只传 10 个字，超出部分不显示。
        // 空白（含历史遗留的「未留言」占位文案）统一传 null，让接收方按未留言渲染，
        // 避免占位文案被截断后当成真实留言存进交换记录。
        val normalizedMessage = sanitizeExchangedCardMessage(card.message)
        val safeMessage = normalizedMessage?.take(10)
        val location = getLastKnownLocation()
        val cardWithLocation = if (location != null) {
            val city = resolveExchangeCityFromLocation(location)
                ?: card.exchangeCity?.takeIf { it.isNotBlank() }
            android.util.Log.d("NearbyCard", "cardToJson: 附带定位 lat=${location.latitude}, lng=${location.longitude}, city=$city")
            card.copy(
                avatar = safeAvatar,
                message = safeMessage,
                exchangeCity = city,
                exchangeLatitude = location.latitude,
                exchangeLongitude = location.longitude
            )
        } else {
            android.util.Log.d("NearbyCard", "cardToJson: 无定位信息（appContext=${appContext != null}）")
            card.copy(avatar = safeAvatar, message = safeMessage)
        }
        return AppJson.gson.toJson(cardWithLocation)
    }

    /**
     * 把名片 JSON 打包成 [4字节长度头][JSON数据] 格式，用于应用层分段传输。
     */
    private fun cardJsonToPacket(cardJson: String): ByteArray {
        val jsonBytes = cardJson.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(PACKET_LENGTH_HEADER_SIZE + jsonBytes.size)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(jsonBytes.size)
            .put(jsonBytes)
            .array()
    }

    /**
     * 从累积缓冲区中尝试解析出一个完整名片 JSON。
     * 返回解析出的 JSON 字符串和剩余未解析字节，如果没有收齐则返回 null。
     */
    private fun tryParsePacketFromBuffer(buffer: ByteArray): Pair<String, ByteArray>? {
        if (buffer.size < PACKET_LENGTH_HEADER_SIZE) return null
        val jsonLength = ByteBuffer.wrap(buffer, 0, PACKET_LENGTH_HEADER_SIZE)
            .order(ByteOrder.BIG_ENDIAN)
            .int
        if (jsonLength < 0 || jsonLength > 10 * 1024 * 1024) return null
        val totalLength = PACKET_LENGTH_HEADER_SIZE + jsonLength
        if (buffer.size < totalLength) return null
        val jsonBytes = buffer.copyOfRange(PACKET_LENGTH_HEADER_SIZE, totalLength)
        val remaining = if (buffer.size > totalLength) buffer.copyOfRange(totalLength, buffer.size) else byteArrayOf()
        return String(jsonBytes, Charsets.UTF_8) to remaining
    }

    /**
     * 判断缓冲区中的数据是否是旧格式（JSON 对象/数组）或命令（CMD:）。
     * 新格式以 4 字节长度头开头，首字节通常不是 JSON 起始字符。
     */
    private fun looksLikeLegacyOrCommand(buffer: ByteArray): Boolean {
        if (buffer.isEmpty()) return false
        val first = buffer[0].toInt().toChar()
        return first == '{' || first == '[' || first == 'C' ||
            String(buffer, Charsets.UTF_8).startsWith("CMD:")
    }

    /** 转账指令是否收齐：REQ 带订单号+发起方信息，DONE/FAIL/ACK 只带订单号 */
    private fun isCompleteTransferCommand(text: String): Boolean {
        if (!text.startsWith(TRANSFER_COMMAND_PREFIX)) return false
        val parts = text.split("|")
        return when (parts.getOrNull(1)) {
            "REQ" -> parts.size >= 7
            "DONE", "FAIL", "ACK" -> parts.size >= 3
            else -> false
        }
    }

    /** 发起方用的转账请求指令 */
    fun buildTransferRequest(
        orderId: String,
        uid: String,
        name: String,
        amount: String,
        reason: String,
    ): String = listOf(
        TRANSFER_COMMAND_PREFIX, "REQ",
        orderId.commandField(16), uid.commandField(16), name.commandField(16),
        amount.commandField(16), reason.commandField(30)
    ).joinToString("|")

    /** 发起方通知对方交易结果（done=已扣款 / fail=未完成） */
    fun buildTransferNotify(kind: String, orderId: String): String =
        "$TRANSFER_COMMAND_PREFIX|$kind|${orderId.commandField(16)}"

    /** 接收方回读给发起方的握手响应 */
    fun buildTransferAck(orderId: String): String =
        "$TRANSFER_COMMAND_PREFIX|ACK|${orderId.commandField(16)}"

    /** 指令字段以 | 分隔，值里不能出现分隔符；备注与表单上限一致（30 字），过长靠分段写入累积，不影响完整性 */
    private fun String.commandField(maxLen: Int) = replace("|", "").trim().take(maxLen)

    private fun resolveExchangeCityFromLocation(location: Location): String? {
        val context = appContext ?: return null
        if (!Geocoder.isPresent()) return null
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var city: String? = null
                val latch = CountDownLatch(1)
                geocoder.getFromLocation(
                    location.latitude,
                    location.longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            city = extractCityName(addresses)
                            latch.countDown()
                        }

                        override fun onError(errorMessage: String?) {
                            android.util.Log.w("NearbyCard", "Geocoder error: $errorMessage")
                            latch.countDown()
                        }
                    }
                )
                latch.await(3, TimeUnit.SECONDS)
                city
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                extractCityName(addresses)
            }
        } catch (e: Exception) {
            android.util.Log.e("NearbyCard", "反编码交换城市失败", e)
            null
        }
    }

    private fun extractCityName(addresses: List<Address>?): String? {
        return addresses?.firstOrNull()?.let { addr ->
            // 优先使用系统拼接好的完整地址行，去掉国家前缀
            addr.getAddressLine(0)?.takeIf { it.isNotBlank() }?.let { line0 ->
                addr.countryName?.takeIf { it.isNotBlank() }?.let { country ->
                    line0.removePrefix(country).trim()
                } ?: line0.trim()
            }?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(
                    addr.adminArea?.takeIf { it.isNotBlank() },
                    addr.locality?.takeIf { it.isNotBlank() },
                    addr.subLocality?.takeIf { it.isNotBlank() },
                    addr.thoroughfare?.takeIf { it.isNotBlank() }
                ).joinToString(" ").takeIf { it.isNotBlank() }
                ?: addr.locality?.takeIf { it.isNotBlank() }
                ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                ?: addr.adminArea?.takeIf { it.isNotBlank() }
        }
    }

    private fun parseCardFromJson(json: String): IdentityCard {
        return AppJson.gson.fromJson(json, IdentityCard::class.java)
    }

    fun clearBothConfirmedEvent() {
        _bothConfirmedEvent.value = null
    }

    fun clearCardReceivedEvent() {
        _cardReceivedEvent.value = null
    }

    fun updateDeviceAvatar(deviceName: String, deviceIdSuffix: String, avatarUrl: String) {
        _discoveredDevices.value = _discoveredDevices.value.map { device ->
            if (device.deviceName == deviceName || device.deviceId == deviceIdSuffix) {
                device.copy(avatarUrl = avatarUrl)
            } else device
        }
    }

    fun resetDeviceState(context: Context? = null, deviceAddress: String) {
        val device = _discoveredDevices.value.find { it.deviceAddress == deviceAddress }
        if (device != null) {
            confirmedDeviceStates.remove(device.deviceId)
        }
        _discoveredDevices.value = _discoveredDevices.value.map {
            if (it.deviceAddress == deviceAddress) {
                it.copy(localLocked = false, remoteLocked = false, isSelected = false)
            } else it
        }
        _exchangeState.value = ExchangeState.Idle
        exchangeInProgress = false
        myConfirmStatus = false
        receivedCardIds.clear()
        context?.let { updateAdvertising(it) }
    }

    /**
     * 清除所有设备的锁定状态（用户确认交换后调用）
     */
    fun clearAllLockStates(context: Context? = null) {
        _discoveredDevices.value = _discoveredDevices.value.map {
            it.copy(localLocked = false, remoteLocked = false, isSelected = false)
        }
        confirmedDeviceStates.clear()
        _exchangeState.value = ExchangeState.Idle
        exchangeInProgress = false
        myConfirmStatus = false
        context?.let { updateAdvertising(it) }
    }

    fun hasRequiredPermissions(context: Context): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        return permissions.all {
            ActivityCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    // ==================== 通过UID获取毛怪俱乐部头像 ====================

    fun fetchUserInfoByUid(uid: String) {
        if (uid.isBlank() || uid in fetchingAvatarUids) return
        val now = System.currentTimeMillis()
        if (now - (avatarFetchAttemptAt[uid] ?: 0L) < AVATAR_FETCH_RETRY_MS) return
        avatarFetchAttemptAt[uid] = now
        fetchingAvatarUids.add(uid)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (avatarUrl, nickname) = fetchMgUserInfo(uid)
                if (!avatarUrl.isNullOrBlank() || !nickname.isNullOrBlank()) {
                    // 标准发现列表与主页通道列表（小镇助手页）各存一份，两个都要更新；
                    // 只更新 _discoveredDevices 会让小镇助手页收到的头像一直空白
                    _discoveredDevices.value = _discoveredDevices.value.map { device ->
                        if (device.deviceId == uid) {
                            device.copy(
                                avatarUrl = avatarUrl ?: device.avatarUrl,
                                deviceName = nickname ?: device.deviceName
                            )
                        } else device
                    }
                    _homeDiscoveredDevices.value = _homeDiscoveredDevices.value.map { device ->
                        if (device.deviceId == uid) {
                            device.copy(
                                avatarUrl = avatarUrl ?: device.avatarUrl,
                                deviceName = nickname ?: device.deviceName
                            )
                        } else device
                    }
                    for (address in homeDeviceSnapshots.keys.toList()) {
                        val device = homeDeviceSnapshots[address] ?: continue
                        if (device.deviceId == uid) {
                            homeDeviceSnapshots[address] = device.copy(
                                avatarUrl = avatarUrl ?: device.avatarUrl,
                                deviceName = nickname ?: device.deviceName
                            )
                        }
                    }
                    android.util.Log.d("NearbyCard", "获取到UID=$uid 信息: 头像=$avatarUrl, 昵称=$nickname")
                }
            } catch (e: Exception) {
                android.util.Log.e("NearbyCard", "获取用户信息失败 UID=$uid: ${e.message}")
            } finally {
                fetchingAvatarUids.remove(uid)
            }
        }
    }

    private suspend fun fetchMgUserInfo(uid: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val url = "https://2550505.com/post/user/list?uid=$uid&page=1&size=1"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        val resp = httpClient.newCall(req).execute()
        val bodyStr = resp.body?.string().orEmpty()

        if (!resp.isSuccessful) return@withContext Pair(null, null)

        val trimmedBody = bodyStr.trim()
        if (!trimmedBody.startsWith("{")) return@withContext Pair(null, null)

        val root = JsonParser().parse(trimmedBody)
        if (!root.isJsonObject) return@withContext Pair(null, null)
        val rootObj = root.asJsonObject

        val code = rootObj.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
        if (code != 0) return@withContext Pair(null, null)

        // API返回 {"code":0,"list":[...]}，直接从根对象获取list
        val list = rootObj.getAsJsonArray("list")
        val firstPost = list?.firstOrNull()?.asJsonObject

        // 从 user/author 对象获取信息
        val userObj = firstPost?.getAsJsonObject("user")
            ?: firstPost?.getAsJsonObject("author")

        var avatarUrl: String? = null
        var nickname: String? = null

        if (userObj != null) {
            avatarUrl = findFirstString(userObj, setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head"))
            nickname = findFirstString(userObj, setOf("nickname", "name", "username", "nick", "userName", "user_name"))
        }

        // 如果还是没找到，尝试在根对象中搜索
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

    private fun normalizeAvatarUrl(raw: String?): String? {
        val v = raw?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        if (v.startsWith("http://", true) || v.startsWith("https://", true)) return v
        return "https://2550505.com" + (if (v.startsWith("/")) v else "/$v")
    }
}
