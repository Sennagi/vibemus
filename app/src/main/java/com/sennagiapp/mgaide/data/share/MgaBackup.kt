package com.sennagiapp.mgaide.data.share

import com.google.gson.Gson
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * `.mgaback` —— MGAide 自研的「可共享数据」加密压缩包。
 *
 * 二进制布局：
 * ```
 * [0..6]   magic "MGABACK"（ASCII 7 字节）—— 非本包文件在魔数处即被识别
 * [7..10]  容器版本 int（大端）—— 容器布局本身演进时 +1，旧 App 读到更高版本直接要求升级
 * [11..]   加密体 = salt(16) || iv(12) || AES/GCM 密文
 *          明文 = gzip(JSON) [MgaBackup.Payload]
 * ```
 * - 密钥由包内固定种子 + 每文件随机 salt 经 PBKDF2WithHmacSHA256 派生（离线对称，
 *   种子随包内置 ⇒ 只有 MGAide 能解），GCM 认证标签同时承担「被破坏/被篡改」的完整性校验。
 * - [Payload.dataVersion]/[Payload.dataType] 是给未来的扩展位：导入能力增强后旧 App
 *   收到新版本/新类型的数据包时，按 [Payload.minAppVersion]（导出方 App 版本）提示升级。
 *
 * 容器不承载业务字段；所有业务语义（归属 UID、数据集合）都在加密体内的 JSON 里。
 */
object MgaBackup {

    const val FILE_EXTENSION = ".mgaback"

    /** 导出数据类型：某账号与他人交互记录的整包（名片 + 雷达私聊 + 擦肩留言） */
    const val DATA_TYPE_USER_SHARE = "user_share"

    private val MAGIC = "MGABACK".toByteArray(Charsets.US_ASCII)
    private const val CONTAINER_VERSION = 1

    /** 当前 App 能解析的数据结构版本（未来增强导入能力时提升，并在解码处按需兼容旧版） */
    private const val SUPPORTED_DATA_VERSION = 2

    // 包内固定密钥种子：离线对称加密，随包内置 ⇒ 只有 MGAide 能还原
    private const val KEY_SEED = "MGAide.mgaback::senna::v1"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    private val gson = AppJson.gson

    /**
     * 随包流转的私聊媒体字节（v2 起）。
     * [file] = 消息正文里的 `[img:<file>]` / `[voice:<file>:秒]` / `[file:<file>:名]` 引用名
     * （内容 md5 命名），导入方经 storeMedia 落盘为同名文件后引用自然生效。
     */
    data class MediaEntry(val file: String, val ext: String, val dataB64: String)

    /** 加密体内的业务载荷（Gson 反序列化目标；字段全部可空容错，缺字段按损坏处理） */
    data class Payload(
        val dataVersion: Int = 0,
        val dataType: String = "",
        val minAppVersion: String = "",
        val exportedAt: Long = 0L,
        // 数据归属方（= 导出包名里的 UIDxxx）：导入时必须与当前登录账号一致
        val uid: String = "",
        val name: String = "",
        val avatar: String? = null,
        // ── 导出方（"我"）的身份与当下面貌：导入方做视角镜像时，记录的"对方"就是他们 ──
        val ownerUid: String = "",
        val ownerName: String = "",
        val ownerAvatar: String? = null,
        /** 导出方当前名片：交换当时"我给对方看的名片"未随记录记录时的兜底卡面 */
        val ownerCard: IdentityCard? = null,
        /** 导出方当前擦肩留言：捕获记录未记录当时留言时的兜底 */
        val ownerGreeting: String? = null,
        val cards: List<IdentityCard> = emptyList(),
        val messages: List<RadarChat.ChatMessage> = emptyList(),
        val captures: List<RadarCaptureRecord> = emptyList(),
        /** 私聊媒体字节（v2）：图片/语音/文件，随消息引用名一起流转 */
        val media: List<MediaEntry> = emptyList(),
    )

    sealed class DecodeResult {
        /** 解码成功，payload 已通过完整性校验（GCM 标签） */
        data class Success(val payload: Payload) : DecodeResult()

        /** 不是本 app 的数据包（魔数/长度对不上） */
        data object NotOurPackage : DecodeResult()

        /** 数据被破坏或篡改（GCM 校验失败 / 解压失败 / 解析失败） */
        data object Corrupted : DecodeResult()

        /** 数据版本超出本 App 支持范围；[requiredVersion] 为最低要求版本（未知时为空串） */
        data class NeedsNewerApp(val requiredVersion: String) : DecodeResult()
    }

    /** 编码为 .mgaback 字节。minAppVersion 缺省时写入当前 App 版本。 */
    fun encode(payload: Payload): ByteArray {
        val resolved = if (payload.minAppVersion.isBlank()) {
            payload.copy(minAppVersion = BuildConfig.VERSION_NAME)
        } else {
            payload
        }
        val json = gson.toJson(resolved)
        val compressed = gzip(json.toByteArray(Charsets.UTF_8))
        val encrypted = encrypt(compressed)
        val out = ByteArrayOutputStream(MAGIC.size + 4 + encrypted.size)
        out.write(MAGIC)
        writeIntBE(out, CONTAINER_VERSION)
        out.write(encrypted)
        return out.toByteArray()
    }

    private fun writeIntBE(out: ByteArrayOutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun readIntBE(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    /**
     * 解码 .mgaback 字节。按「魔数 → 容器版本 → 解密（完整性）→ 解压 → 解析 → 数据版本/类型」
     * 逐级校验，任何一级不过都返回对应 [DecodeResult]，不抛异常。
     */
    fun decode(bytes: ByteArray): DecodeResult {
        // 最小长度：magic + 容器版本 + salt + iv + GCM tag（密文最少 1 字节）
        if (bytes.size < MAGIC.size + 4 + SALT_LEN + IV_LEN + 16) return DecodeResult.NotOurPackage
        if (!bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) return DecodeResult.NotOurPackage
        val container = readIntBE(bytes, MAGIC.size)
        if (container > CONTAINER_VERSION) {
            // 容器本身更新：payload 还解不开，给不出精确的最低版本号（返回空串由 UI 兜底文案）
            return DecodeResult.NeedsNewerApp("")
        }
        val plain = runCatching { decrypt(bytes) }.getOrElse { return DecodeResult.Corrupted }
        val json = runCatching { gunzip(plain).toString(Charsets.UTF_8) }.getOrElse { return DecodeResult.Corrupted }
        val payload = runCatching { gson.fromJson(json, Payload::class.java) }.getOrNull()
            ?: return DecodeResult.Corrupted
        if (payload.uid.isBlank() || payload.dataVersion <= 0) return DecodeResult.Corrupted
        if (payload.dataVersion > SUPPORTED_DATA_VERSION || payload.dataType != DATA_TYPE_USER_SHARE) {
            // 未来的数据结构 / 数据类型：本 App 不认识，按导出方声明的最低版本要求升级
            return DecodeResult.NeedsNewerApp(payload.minAppVersion)
        }
        return DecodeResult.Success(payload)
    }

    // ── 加密：PBKDF2 派生密钥 + AES/GCM；blob = salt || iv || ciphertext（含认证标签）──

    private fun encrypt(plain: ByteArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plain)
        return salt + iv + ct
    }

    private fun decrypt(bytes: ByteArray): ByteArray {
        val body = bytes.copyOfRange(MAGIC.size + 4, bytes.size)
        val salt = body.copyOfRange(0, SALT_LEN)
        val iv = body.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ct = body.copyOfRange(SALT_LEN + IV_LEN, body.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ct)
    }

    private fun deriveKey(salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(KEY_SEED.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(key, "AES")
    }

    private fun gzip(plain: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(plain.size / 2 + 64)
        GZIPOutputStream(out).use { it.write(plain) }
        return out.toByteArray()
    }

    private fun gunzip(compressed: ByteArray): ByteArray =
        GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
}
