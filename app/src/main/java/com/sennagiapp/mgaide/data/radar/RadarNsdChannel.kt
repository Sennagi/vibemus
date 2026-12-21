package com.sennagiapp.mgaide.data.radar

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap

/**
 * 雷达 NSD/mDNS 通道
 *
 * 与 BLE、UDP 通道并行的第三发现通道：双方连任意同一路由器/热点即可互相发现
 * （系统级 mDNS 服务发现，不依赖同网段广播权限，部分 ROM 上比 UDP 广播更可靠）。
 *
 * 服务类型：_mgaide-radar._udp.
 * 服务名：MGAide-<fullUid 短 5 位>
 * TXT 记录：uid=<fullUid>、name=<urlEncode 昵称>、admin=<0/1>
 */
object RadarNsdChannel {

    private const val SERVICE_TYPE = "_mgaide-radar._udp."
    private const val SERVICE_NAME_PREFIX = "MGAide-"

    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    // 已解析的服务名 -> fullUid（resolve 去重）
    private val resolving = ConcurrentHashMap<String, Boolean>()

    // Android 的 resolveService 同一时刻只允许一个在途：发现的服务先进队列，串行取出解析；
    // 失败按次数重试（onServiceFound 对已知服务不会再次回调，失败不重试就永远丢失该设备）
    // 诊断计数（雷达页展示用）：解析成功数
    @Volatile var resolvedCount: Int = 0

    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private val resolveAttempts = ConcurrentHashMap<String, Int>()
    private var resolveInFlight = false

    // 由 RadarScanner 注入，发现/丢失时回调（线程：NsdManager 内部线程）
    var onDeviceFound: ((fullUid: String, name: String?, isAdmin: Boolean, geo: RadarScanner.RadarGeo?, greeting: String?, host: String?) -> Unit)? = null

    fun initialize(context: Context) {
        if (nsdManager == null) {
            nsdManager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
        }
    }

    private var geoProvider: (() -> RadarScanner.RadarGeo?)? = null

    private var greetingProvider: (() -> String?)? = null

    fun start(myUid: String?, myName: String?, isAdmin: Boolean, geoProvider: (() -> RadarScanner.RadarGeo?)? = null, greetingProvider: (() -> String?)? = null) {
        this.greetingProvider = greetingProvider
        this.geoProvider = geoProvider
        val manager = nsdManager ?: return
        stop()

        val fullUid = (myUid ?: "").filter { it.isLetterOrDigit() }
        if (fullUid.isEmpty()) return
        val shortUid = fullUid.takeLast(5)
        val adminFlag = if (isAdmin) "1" else "0"

        // 1. 注册本机服务（让别人发现自己）
        val regListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                android.util.Log.d("RadarNsd", "NSD 注册成功: ${serviceInfo.serviceName}")
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                android.util.Log.e("RadarNsd", "NSD 注册失败: $errorCode")
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = SERVICE_NAME_PREFIX + shortUid
            serviceType = SERVICE_TYPE
            port = 38211 // 仅发现用，不建立连接；部分 ROM 拒绝端口 0 的注册，用占位端口
            setAttribute("uid", fullUid)
            setAttribute("name", java.net.URLEncoder.encode(myName ?: "", "UTF-8"))
            setAttribute("admin", adminFlag)
            geoProvider?.invoke()?.let { geo ->
                setAttribute("lat", String.format("%.5f", geo.lat))
                setAttribute("lon", String.format("%.5f", geo.lon))
            }
            greetingProvider?.invoke()?.takeIf { it.isNotBlank() }?.let { greeting ->
                setAttribute("greeting", java.net.URLEncoder.encode(greeting, "UTF-8"))
            }
        }
        registrationListener = regListener
        runCatching { manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, regListener) }
            .onFailure { android.util.Log.e("RadarNsd", "NSD registerService 异常: ${it.message}") }

        // 2. 发现别人的服务
        val discListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                android.util.Log.d("RadarNsd", "NSD 发现已启动")
            }

            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                android.util.Log.e("RadarNsd", "NSD 启动发现失败: $errorCode")
                discoveryListener = null
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val name = serviceInfo.serviceName
                // 只处理 MGAide 雷达服务；排除自己（服务名带自己短 uid）
                if (!name.startsWith(SERVICE_NAME_PREFIX)) return
                if (name == SERVICE_NAME_PREFIX + shortUid) return
                if (resolving.putIfAbsent(name, true) != null) return
                synchronized(resolveQueue) { resolveQueue.addLast(serviceInfo) }
                drainResolveQueue(manager)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                // 服务丢失时由 RadarScanner 的 15s 过期机制自然剔除，无需主动上报
            }
        }
        discoveryListener = discListener
        runCatching { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discListener) }
            .onFailure { android.util.Log.e("RadarNsd", "NSD discoverServices 异常: ${it.message}") }
    }

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
            resolveInFlight = false
            val attempts = (resolveAttempts[info.serviceName] ?: 0) + 1
            resolveAttempts[info.serviceName] = attempts
            if (attempts <= 2) {
                // 常见失败原因是有另一个 resolve 在途：稍等片刻重试
                val manager = nsdManager
                if (manager != null) {
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        synchronized(resolveQueue) { resolveQueue.addLast(info) }
                        drainResolveQueue(manager)
                    }, 300L)
                } else {
                    resolving.remove(info.serviceName)
                }
            } else {
                resolving.remove(info.serviceName)
                resolveAttempts.remove(info.serviceName)
                val manager = nsdManager
                if (manager != null) drainResolveQueue(manager)
            }
        }

        override fun onServiceResolved(info: NsdServiceInfo) {
            resolveInFlight = false
            resolving.remove(info.serviceName)
            resolveAttempts.remove(info.serviceName)
            val manager = nsdManager
            val attrs = info.attributes
            val fullUid = attrs["uid"]?.let { String(it, Charsets.UTF_8) }
            if (manager == null) return
            if (fullUid.isNullOrBlank()) {
                drainResolveQueue(manager)
                return
            }
            val encodedName = attrs["name"]?.let { String(it, Charsets.UTF_8) }
            val nickname = encodedName?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }
            val isAdmin = attrs["admin"]?.let { String(it, Charsets.UTF_8) } == "1"
            val geo = if (attrs["lat"] != null && attrs["lon"] != null) {
                val lat = attrs["lat"]?.let { String(it, Charsets.UTF_8).toDoubleOrNull() }
                val lon = attrs["lon"]?.let { String(it, Charsets.UTF_8).toDoubleOrNull() }
                if (lat != null && lon != null) RadarScanner.RadarGeo(lat, lon) else null
            } else null
            val greeting = attrs["greeting"]?.let { bytes ->
                runCatching { java.net.URLDecoder.decode(String(bytes, Charsets.UTF_8), "UTF-8") }.getOrNull()
            }
            if (fullUid.isNotBlank()) {
                resolvedCount++
                onDeviceFound?.invoke(fullUid, nickname, isAdmin, geo, greeting, info.host?.hostAddress)
            }
            drainResolveQueue(manager)
        }
    }

    /** 串行取出队列中的下一个服务发起解析（resolveService 同时只允许一个在途） */
    private fun drainResolveQueue(manager: NsdManager) {
        if (resolveInFlight) return
        val next = synchronized(resolveQueue) { resolveQueue.removeFirstOrNull() } ?: return
        resolveInFlight = true
        runCatching { manager.resolveService(next, resolveListener) }
            .onFailure {
                resolveInFlight = false
                resolving.remove(next.serviceName)
                drainResolveQueue(manager)
            }
    }

    fun stop() {
        val manager = nsdManager ?: return
        registrationListener?.let { l -> runCatching { manager.unregisterService(l) } }
        registrationListener = null
        discoveryListener?.let { l -> runCatching { manager.stopServiceDiscovery(l) } }
        discoveryListener = null
        synchronized(resolveQueue) { resolveQueue.clear() }
        resolveAttempts.clear()
        resolving.clear()
        resolveInFlight = false
        geoProvider = null
        greetingProvider = null
    }
}
