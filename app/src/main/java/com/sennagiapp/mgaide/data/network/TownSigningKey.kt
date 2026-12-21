package com.sennagiapp.mgaide.data.network

import android.content.Context
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.spec.PKCS8EncodedKeySpec

/**
 * 网关签名私钥（PKCS#8 DER），存放在 assets/town_gw.dat（原始 DER，未加密）。
 *
 * 为什么不写进 dex：字符串常量在 classes.dex 里是明文，`strings` 一扫就能拿到整段 PEM。
 * 放进 assets 之后，`strings classes.dex` 里不再出现任何密钥材料；运行时再从 assets 读出来。
 *
 * ⚠️ 这只是提高静态提取的门槛，不是加密：只要 App 还能签名，进程里就必然存在可用的私钥，
 * 动态调试（Frida hook Signature.initSign 等）照样能拿到。真正的约束必须在服务端。
 *
 * 2026-12-16 加固：去掉了旧的「版本字节 + XOR 掩码」包装。掩码种子是写在 dex 里的字符串常量，
 * 反编译一眼就能看到，等于没有；换成原始 DER 后至少 `strings` 扫 dex 拿不到任何东西。
 */
internal object TownSigningKey {

    private const val ASSET = "town_gw.dat"

    @Volatile
    private var cached: PrivateKey? = null

    fun get(context: Context): PrivateKey? {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val key = runCatching { decode(read(context)) }.getOrNull()
            if (key != null) cached = key
            return key
        }
    }

    private fun read(context: Context): ByteArray =
        context.assets.open(ASSET).use { it.readBytes() }

    private fun decode(der: ByteArray): PrivateKey {
        require(der.isNotEmpty()) { "empty key blob" }
        return KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(der))
    }
}
