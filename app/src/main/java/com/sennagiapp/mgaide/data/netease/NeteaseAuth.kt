package com.sennagiapp.mgaide.data.netease

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 网易云音乐登录态。
 *
 * 只保存扫码登录拿到的 MUSIC_U（等价于密码）与 __csrf（写操作校验用）；
 * 昵称 / UID / 头像是展示用，明文存即可。
 * 凭据落盘一律过 [NeteaseVault]（Android Keystore 里的 AES-GCM 密钥），明文只在内存里存在。
 *
 * [cookies] 是登录期服务端下发的整罐 Cookie（MUSIC_U / __csrf / NMTID / …）：
 * 播放日志上报要连整罐一起发，服务端据此把日志归属到账号与设备，
 * 只塞 MUSIC_U 有可能被静默丢弃。
 *
 * Keystore 密钥随「清除锁屏 / 恢复出厂 / 换机」失效时 [session] 返回 null，
 * 界面自然退回登录入口，不需要额外兜底分支。
 */
data class NeteaseSession(
    val musicU: String,
    val csrf: String = "",
    val uid: String = "",
    val nickname: String = "",
    val avatarUrl: String = "",
    val cookies: String = "",
) {
    val isValid: Boolean
        get() = musicU.isNotBlank()
}

object NeteaseAuth {

    private const val PREFS = "netease_auth"
    private const val KEY_MUSIC_U = "music_u"
    private const val KEY_CSRF = "csrf"
    private const val KEY_UID = "uid"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR = "avatar"
    private const val KEY_COOKIES = "cookies"

    /**
     * 进程内的登录态缓存。
     *
     * 播放进度循环 250ms 问一次登录态，每次都要过 Keystore 解三条密文 —— 那条循环是
     * 播放页最热的路径。登录 / 退出 / 刷新 Cookie 都走 [save] / [clear]，缓存跟着一起改，
     * 不会读到过期值。
     */
    @Volatile
    private var cached: NeteaseSession? = null

    @Volatile
    private var cachedLoaded = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun session(context: Context): NeteaseSession? {
        if (cachedLoaded) return cached
        synchronized(this) {
            if (cachedLoaded) return cached
            cached = read(context)
            cachedLoaded = true
            return cached
        }
    }

    private fun read(context: Context): NeteaseSession? {
        val p = prefs(context)
        val musicU = NeteaseVault.open(p.getString(KEY_MUSIC_U, null))
            ?.takeIf { it.isNotBlank() } ?: return null
        return NeteaseSession(
            musicU = musicU,
            csrf = NeteaseVault.open(p.getString(KEY_CSRF, null)).orEmpty(),
            uid = p.getString(KEY_UID, null).orEmpty(),
            nickname = p.getString(KEY_NICKNAME, null).orEmpty(),
            avatarUrl = p.getString(KEY_AVATAR, null).orEmpty(),
            cookies = NeteaseVault.open(p.getString(KEY_COOKIES, null)).orEmpty(),
        ).takeIf { it.isValid }
    }

    fun isLoggedIn(context: Context): Boolean = session(context) != null

    /** 盘上还有没有凭据密文（Keystore 解不出来时也仍为 true，用来区分「没登录」和「登录失效」）。 */
    fun hasStoredCredential(context: Context): Boolean =
        prefs(context).contains(KEY_MUSIC_U)

    fun save(context: Context, session: NeteaseSession) {
        prefs(context).edit()
            .putString(KEY_MUSIC_U, NeteaseVault.seal(session.musicU))
            .putString(KEY_CSRF, NeteaseVault.seal(session.csrf))
            .putString(KEY_UID, session.uid)
            .putString(KEY_NICKNAME, session.nickname)
            .putString(KEY_AVATAR, session.avatarUrl)
            .putString(KEY_COOKIES, NeteaseVault.seal(session.cookies))
            .commit()
        cached = session
        cachedLoaded = true
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("netease")
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().commit()
        cached = null
        cachedLoaded = true
    }
}

/**
 * 网易云登录失效事件通知器（服务端作废 / Keystore 解不出来时触发）。
 *
 * 2026-12-15 用户「之前那个弹窗式提醒就不要了」：不再弹窗，改为登记进
 * [com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry]，由动态页列表顶部的失效平台卡片展示；
 * 与用户主动退出（[NeteaseAuth.clear]）分离，避免手动退出也被当成失效。
 */
object NeteaseLoginExpiredNotifier {
    fun notifyExpired() {
        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("netease")
    }
}

/**
 * 凭据加解封。AES-256-GCM，密钥由 Android Keystore 托管，密文按 base64(iv || ciphertext+tag) 落盘。
 */
private object NeteaseVault {

    private const val ALIAS = "mgaide_netease_auth_v1"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun seal(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(cipher.iv + body, Base64.NO_WRAP)
    }.getOrNull()

    fun open(token: String?): String? {
        if (token.isNullOrBlank()) return null
        return runCatching {
            val raw = Base64.decode(token, Base64.NO_WRAP)
            if (raw.size <= IV_BYTES) return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                key(),
                GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES),
            )
            String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
        }.getOrNull()
    }
}
