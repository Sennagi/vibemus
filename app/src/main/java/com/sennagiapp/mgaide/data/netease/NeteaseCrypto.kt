package com.sennagiapp.mgaide.data.netease

import android.util.Base64
import java.math.BigInteger
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 网易云 Web 端 WEAPI / 客户端 EAPI 加密。
 *
 * WEAPI 与网页版同一套：两层 AES-CBC + 一次 RSA
 *  - params = Base64(AES-CBC(随机 key, Base64(AES-CBC(固定 key, 明文))))
 *  - encSecKey = RSA(倒序后的随机 key)，服务端靠它解出随机 key
 *
 * 固定 key / IV / 公钥都是网易云的公开常量，服务端不校验来源，格式对就能通。
 */
object NeteaseCrypto {

    data class WeApi(val params: String, val encSecKey: String)

    private const val PRESET_KEY = "0CoJUm6Qyw8W8jud"
    private const val IV = "0102030405060708"
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private const val RSA_EXPONENT = "010001"
    private const val RSA_MODULUS =
        "00e0b509f6259df8642dbc35662901477df22677ec152b5ff68ace615bb7b725152b3ab17a876aea8a5aa76d2e417629ec4ee341f56135fccf695280104e0312ecbda92557c93870114af6c9d05c4f7f0c3685b7a46bee255932575cce10b424d813cfe4875d3e82047b97ddef52741d546b8e289dc6935b3ece0462db0a22b8e7"

    fun encrypt(plain: String): WeApi {
        val key = randomKey(16)
        val inner = aesCbcEncrypt(PRESET_KEY.toByteArray(), plain.toByteArray(Charsets.UTF_8))
        val outer = aesCbcEncrypt(
            key.toByteArray(),
            Base64.encodeToString(inner, Base64.NO_WRAP).toByteArray(Charsets.UTF_8),
        )
        return WeApi(
            params = Base64.encodeToString(outer, Base64.NO_WRAP),
            encSecKey = rsaEncrypt(key),
        )
    }

    private fun aesCbcEncrypt(key: ByteArray, data: ByteArray): ByteArray =
        Cipher.getInstance("AES/CBC/PKCS5Padding").run {
            init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(key, "AES"),
                IvParameterSpec(IV.toByteArray()),
            )
            doFinal(data)
        }

    /** 网易云要求明文倒序后再 RSA，公钥指数固定 65537。 */
    private fun rsaEncrypt(text: String): String {
        val value = BigInteger(1, text.reversed().toByteArray(Charsets.UTF_8)).modPow(
            BigInteger(RSA_EXPONENT, 16),
            BigInteger(RSA_MODULUS, 16),
        )
        return value.toString(16).padStart(256, '0')
    }

    private fun randomKey(length: Int): String {
        val alphabet = ('a'..'z') + ('A'..'Z') + ('0'..'9')
        return (1..length).map { alphabet.random() }.joinToString("")
    }

    // ── EAPI ──────────────────────────────────────────────────────────────

    /**
     * 客户端日志（clientlog）用的 EAPI：单层 AES-ECB + 明文里夹一段 md5 校验。
     *
     * 和 WEAPI 完全不是一套 —— 服务端拿 `params` 解密后先核对 url 与 md5，
     * 对不上就直接丢弃，所以这三段必须逐字一致：
     * `url-36cd479b6b5-业务JSON-36cd479b6b5-md5("nobody"+url+"use"+业务JSON+"md5forencrypt")`
     */
    fun eapi(path: String, plain: String): String {
        val digest = MessageDigest.getInstance("MD5")
            .digest("nobody${path}use${plain}md5forencrypt".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val data = "$path-36cd479b6b5-$plain-36cd479b6b5-$digest"
        return Cipher.getInstance("AES/ECB/PKCS5Padding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(EAPI_KEY.toByteArray(), "AES"))
            doFinal(data.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
    }
}
