package com.sennagiapp.mgaide.data.security

import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 凭据加解封（通用版）。
 *
 * AES-256-GCM，密钥由 Android Keystore 托管（`getKey` 永不导出明文），
 * 密文按 `base64(iv || ciphertext+tag)` 落 SharedPreferences。
 *
 * 2026-12-14 从 `BiliAuth.kt` 的 private `BiliVault` 抽出：抖音接入（2026-12-14 用户
 * 「抖音接入用方案1」）需要同样口径保存 Cookie，各平台用各自的 [alias] 隔离密钥，
 * 互不影响；换 alias 等于换一把新钥匙。
 *
 * 注意：Keystore 密钥会随「清除锁屏 / 恢复出厂 / 换机」失效，此时 [open] 解不出来
 * → 调用方拿到 null，按未登录处理即可。
 */
internal object CredentialVault {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    private fun key(alias: String): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun seal(alias: String, plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key(alias))
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(cipher.iv + body, Base64.NO_WRAP)
    }.getOrNull()

    fun open(alias: String, token: String?): String? {
        if (token.isNullOrBlank()) return null
        return runCatching {
            val raw = Base64.decode(token, Base64.NO_WRAP)
            if (raw.size <= IV_BYTES) return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                key(alias),
                GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES),
            )
            String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
        }.getOrNull()
    }
}
