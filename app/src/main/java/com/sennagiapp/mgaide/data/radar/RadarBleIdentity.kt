package com.sennagiapp.mgaide.data.radar

/**
 * 广播里携带的同伴身份（安卓走 Service Data，iOS 走 Local Name）。
 *
 * 两种广播的差别是 iOS 单向发现的关键：CoreBluetooth 的 peripheral 只能广播
 * **Service UUID + Local Name**，而且会把 128 位 Service UUID 塞进只有 Apple 设备
 * 能读的 overflow 区 —— Android 的 ScanRecord 里通常只剩 Local Name，
 * `scanRecord.serviceUuids` 是空的。所以安卓这边**不能**拿"必须出现服务 UUID"
 * 当门槛，否则永远扫不到 iOS（而 iOS 按服务 UUID 扫描能扫到安卓，就成了单向）。
 */
internal data class RadarBleIdentity(
    val uid: String,
    val name: String,
    val isAdmin: Boolean,
    /** 该广播被 BLE 31 字节上限截断过：昵称/管理员位可能残缺，昵称以服务端资料为准 */
    val truncated: Boolean = false
) {
    companion object {
        // 登录用户是数字 uid，未登录是"A"+11 位十六进制（RadarPrefs.resolveRadarUid）
        private val UID_PATTERN = Regex("[A-Za-z0-9]{4,24}")
        private val FLAGS = setOf("0", "1")
        /**
         * 认定"残缺包"的最小字节数。短包根本塞不满 31 字节、不可能被截断，
         * 因此只有够长的包才按截断处理 —— 否则 "Alexa|Speaker" 这类普通设备名
         * 会被误认成同伴。
         */
        private const val TRUNCATED_MIN_BYTES = 18

        fun fromAdvertisement(serviceData: ByteArray?, localName: String?): RadarBleIdentity? {
            // 安卓自己的 Service Data：可信通道，格式必须完整
            serviceData?.takeIf { it.isNotEmpty() }?.let { raw ->
                parse(String(raw, Charsets.UTF_8), trusted = true)?.let { return it }
            }
            // iOS 的 Local Name：不要求服务 UUID（见类注释），靠 payload 形状判定
            return localName?.let { parse(it, trusted = false) }
        }

        private fun parse(payload: String, trusted: Boolean): RadarBleIdentity? {
            val parts = payload.split('|')
            if (parts.size !in 2..4) return null
            val uid = parts[0]
            if (!UID_PATTERN.matches(uid)) return null
            val name = parts.getOrNull(1) ?: return null
            if (name.any { it.code < 32 }) return null

            val flagsValid = parts.size >= 3 &&
                parts[2] in FLAGS &&
                (parts.size == 3 || parts[3] in FLAGS)
            if (flagsValid) return RadarBleIdentity(uid, name, parts.getOrNull(3) == "1")

            // 残缺包：iOS 侧昵称取的是 prefix(12) **字符**，中文昵称 12 字 ≈ 36 字节，
            // 远超广播包上限，尾部 "|0|1" 必然被切掉（昵称本身也可能被切半）。
            // uid 在最前面、一定完整 —— 先认人，昵称交给服务端资料补全。
            if (trusted) return null
            if (payload.toByteArray(Charsets.UTF_8).size < TRUNCATED_MIN_BYTES) return null
            if (name.isBlank()) return null
            return RadarBleIdentity(uid, name, false, truncated = true)
        }
    }
}
