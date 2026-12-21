package com.sennagiapp.mgaide.data.webdav

import com.sennagiapp.mgaide.data.local.AppJson
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@androidx.annotation.Keep
internal data class WebDavEncryptedBlob(
    val v: Int,
    val alg: String,
    val iter: Int,
    val salt: String,
    val iv: String,
    val ct: String,
    /**
     * 1 = 明文在加密前做了 gzip（2026-10-29）。
     * 坚果云 WebDAV 单次 PUT 上限约 2MB，同步文件涨到 2.9MB 后每轮 403；
     * 明文 JSON 重复字段极多，gzip 后只剩 20%~30%。0/缺省 = 旧格式，直接读。
     */
    val z: Int = 0
)

internal object WebDavCodec {
    fun encode(plainJson: String, seed: String): String {
        val iter = 120_000
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val iv = ByteArray(12).apply { SecureRandom().nextBytes(this) }

        val key = run {
            val spec = PBEKeySpec(seed.toCharArray(), salt, iter, 256)
            val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val raw = f.generateSecret(spec).encoded
            SecretKeySpec(raw, "AES")
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        // 2026-10-29：先 gzip 再加密。坚果云 WebDAV 单次 PUT 上限约 2MB，
        // 同步文件涨到 2.9MB 后每轮都 403（实测 3MB 必失败、1.8MB 正常）；
        // 明文 JSON 重复字段极多，gzip 后只剩 20%~30%，留足余量。
        val rawBytes = plainJson.toByteArray(Charsets.UTF_8)
        val useZip = rawBytes.size >= 64 * 1024
        val packed = if (useZip) gzipBytes(rawBytes) else rawBytes
        val ct = cipher.doFinal(packed)

        val b64 = Base64.getEncoder()
        val blob = WebDavEncryptedBlob(
            v = 2,
            alg = "A256GCM+PBKDF2-SHA256+WEBDAV-CRED",
            iter = iter,
            salt = b64.encodeToString(salt),
            iv = b64.encodeToString(iv),
            ct = b64.encodeToString(ct),
            z = if (useZip) 1 else 0
        )
        return AppJson.gson.toJson(blob)
    }

    fun decode(blob: WebDavEncryptedBlob, cryptoSeedV2: String?, legacySeedV1: String?): String {
        val seed = when (blob.v) {
            2 -> cryptoSeedV2 ?: error("Missing credential seed")
            1 -> legacySeedV1 ?: cryptoSeedV2 ?: error("Missing legacy seed")
            else -> error("Unsupported version")
        }
        if (blob.v == 2 && !blob.alg.equals("A256GCM+PBKDF2-SHA256+WEBDAV-CRED", ignoreCase = true)) {
            error("Unsupported algorithm")
        }
        if (blob.v == 1 && !blob.alg.equals("A256GCM+PBKDF2-SHA256", ignoreCase = true)) {
            error("Unsupported algorithm")
        }

        val b64 = Base64.getDecoder()
        val salt = b64.decode(blob.salt)
        val iv = b64.decode(blob.iv)
        val ct = b64.decode(blob.ct)

        val key = run {
            val spec = PBEKeySpec(seed.toCharArray(), salt, blob.iter, 256)
            val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val raw = f.generateSecret(spec).encoded
            SecretKeySpec(raw, "AES")
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ct)
        val bytes = if (blob.z == 1) gunzipBytes(plain) else plain
        return bytes.toString(Charsets.UTF_8)
    }

    /** gzip 压缩（WebDAV 同步文件规避坚果云 2MB 单次 PUT 限制）。 */
    private fun gzipBytes(raw: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(out).use { it.write(raw) }
        return out.toByteArray()
    }

    private fun gunzipBytes(raw: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPInputStream(raw.inputStream()).use { it.copyTo(out) }
        return out.toByteArray()
    }
}
