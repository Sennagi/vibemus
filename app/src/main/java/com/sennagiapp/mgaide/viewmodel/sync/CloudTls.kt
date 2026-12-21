package com.sennagiapp.mgaide.viewmodel.sync

import android.content.SharedPreferences
import android.util.Base64
import com.sennagiapp.mgaide.data.network.AppHttp
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 云同步的传输层安全（2026-12-08）。
 *
 * ## 为什么是自签 + 固定指纹
 *
 * 服务端只有裸 IP、没有域名，Let's Encrypt 不给 IP 签证书（它只签 DNS 名）。
 * 但「没有证书 ⇒ 继续用明文 HTTP」是不可接受的：同步载荷里有收藏、完整听歌历史、
 * 雷达私聊记录，任何人中间人抓包就能全拿走。
 *
 * 所以走**自签证书 + 公钥指纹固定**：
 * - 服务端自签一张 `CN/SAN = IP` 的证书；
 * - 客户端把那张证书的公钥 SHA-256（SPKI pin）编进 APK；
 * - 握手时自己算服务端证书公钥的哈希并与 pin 比对，对不上就断开 ——
 *   中间人换一张证书，哈希必然失配。
 *
 * ⚠️ 公钥固定做在自定义 [X509TrustManager] 里，**不用** OkHttp 的
 * `CertificatePinner`：后者读的是 `SSLSession.peerCertificates`，而自签场景下
 * 那个链是空的（真机日志里 `Peer certificate chain:` 后面一条证书都没有），
 * 于是恒抛 `Certificate pinning failure`。详见 [trustManager] 的注释。
 *
 * ## token
 *
 * TLS 只解决「传输不被窃听」，不解决「服务端凭什么相信你是这个 uid」。
 * 没有第三方登录可作信任源，所以用 APP_SECRET 换服务端签发的随机 token，
 * 之后所有请求带 `Authorization: Bearer`，**uid 由服务端从 token 反查**。
 * 客户端不再在请求里自报 uid，改别人 uid 也读不到东西。
 */
internal object CloudTls {

    /**
     * 服务端证书的公钥指纹（SPKI SHA-256，base64）。
     *
     * 换取指纹：`openssl x509 -in mgaide.crt -pubkey -noout |
     *   openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | base64`
     *
     * ⚠️ 换服务器 / 重签证书时**必须同步更新这里**，否则所有老版本会连不上。
     * 为降低这个风险，同时保留一张备用 pin 的位置（轮换期可同时信任两把）。
     */
    private const val SPKI_PIN = "sha256/TBkMn6Pgaz5xW+H8olyx6BwU5uUtWzQK0A9ebf9zjAk="

    /** 轮换期备用 pin，空串表示没有。 */
    private const val SPKI_PIN_BACKUP = ""

    /**
     * 服务端地址（仅作文档/排查用）。
     *
     * ⚠️ 实际生效的地址由 [CloudEndpoint.currentBaseUrl] 决定（网盘 `ipcha.json` 可改）。
     * 这里**不参与**任何信任判断 —— 公钥固定比对的是证书本身，与 host 无关，
     * 所以换 IP 只要证书不变就不用动代码。
     */
    const val PIN_HOST = "8.138.166.90"

    /**
     * 只信任「公钥指纹等于 [SPKI_PIN]」那张证书的 [X509TrustManager]。
     *
     * ## 为什么必须有它
     *
     * `CertificatePinner` **不是** TrustManager 的替代品，它是**叠加**在信任链校验之后的
     * 附加检查（OkHttp 源码里先 `trustManager.checkServerTrusted(...)`，通过了才比对 pin）。
     * 我们的证书是自签的、不在系统 CA 里，Android 的默认 TrustManager 在第一步就抛
     * `SSLHandshakeException: Trust anchor for certification path not found` ——
     * pinner 根本没机会执行。
     *
     * ## 为什么 pin 只能做在这一层（真机实测结论）
     *
     * 第一版是「自定义 TrustManager 全放行 + 保留 `CertificatePinner`」，真机日志：
     *
     * ```
     * SSLPeerUnverifiedException: Certificate pinning failure!
     *   Peer certificate chain:
     *   Pinned certificates for 8.138.166.90:
     *     sha256/TBkMn6Pgaz5xW+H8olyx6BwU5uUtWzQK0A9ebf9zjAk=
     * ```
     *
     * `Peer certificate chain:` 后面**一条证书都没有**。原因：pinner 读的是
     * `SSLSession.peerCertificates`，而这个值由 Conscrypt 在「信任校验成功」之后填充；
     * 我们自己的 TrustManager 不走标准 PKIX 验证，Conscrypt 就不认为会话已认证，
     * 于是链为空 → pinner 拿不到任何公钥 → 必然失配。
     *
     * 结论：**自签证书 + OkHttp CertificatePinner 这条路走不通**，两者在
     * Android 上是互斥的。公钥固定只能做在 TrustManager 里。
     *
     * ## 为什么不是「全放行」
     *
     * 写成 `checkServerTrusted = Unit` 最省事，但那样这个 client 对**任何** https 主机
     * 都不再校验证书。所以这里自己算一遍 SPKI SHA-256 并与 [acceptedPins] 比对，
     * 不匹配直接抛 [CertificateException] —— 效果等价于「只信任这一张证书」。
     */
    private val trustManager: X509TrustManager by lazy {
        object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                    ?: throw CertificateException("服务端没有提供证书")
                val actual = pinSpkiSha256(leaf)
                if (actual !in acceptedPins) {
                    throw CertificateException(
                        "服务端证书公钥指纹失配（可能是中间人，或服务器重签过证书）: $actual"
                    )
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
    }

    /** 参与信任判断的 pin 集合（主 + 备用）。 */
    private val acceptedPins: List<String> by lazy {
        listOfNotNull(
            SPKI_PIN.takeIf { it.isNotBlank() },
            SPKI_PIN_BACKUP.takeIf { it.isNotBlank() },
        )
    }

    /** 计算证书公钥的 SPKI SHA-256（`sha256/<base64>`），与 openssl 口径一致。 */
    private fun pinSpkiSha256(cert: X509Certificate): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.publicKey.encoded)
        return "sha256/" + Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    /**
     * 构建带公钥固定的 client。
     *
     * 公钥固定做在 [trustManager] 里，**不用** OkHttp 的 `CertificatePinner` ——
     * 原因见 [trustManager] 的注释（自签 + pinner 在 Android 上互斥，
     * pinner 会拿到空证书链从而恒失败，这是真机日志确认过的）。
     *
     * `followRedirects(false)` 是这套配置里最容易忽略、后果最严重的一项：
     * OkHttp 跟随 301/302 时会把 **POST 降级成 GET 并丢掉 body**。我们的服务端
     * 80 端口整站 301 到 https，一旦地址解析出错（`http://` + 80），
     * `auth/token` 就变成一个不带 POST body 的 GET —— 服务端回 400，
     * 客户端只看到「取不到 token」，而**日志里没有任何错误**。
     * 宁可让这次请求直接失败，也不要静默丢 body。
     */
    fun buildClient(timeoutSeconds: Long = 25L, followRedirects: Boolean = false): OkHttpClient {
        val builder = AppHttp.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .callTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .followRedirects(followRedirects)
            .followSslRedirects(followRedirects)

        // 自签证书：替换掉系统 TrustManager，公钥固定在这一层完成。
        //
        // ⚠️ 这里**不设**自定义 hostnameVerifier。服务端证书的 SAN 里带了
        // `IP Address:8.138.166.90`（见 openssl x509 -ext subjectAltName），
        // OkHttp 的标准校验对含 IP SAN 的证书是能通过的；而一旦设成
        // `{ _, _ -> true }`，等于把整个 client 的域名校验永久废掉。
        runCatching {
            val ctx = SSLContext.getInstance("TLS")
            ctx.init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
            builder.sslSocketFactory(ctx.socketFactory, trustManager)
        }.onFailure {
            android.util.Log.w("MgaideSync", "安装自签证书信任失败: ${it.message}")
        }

        return builder.build()
    }
}

/**
 * token 的获取与持久化。
 *
 * 流程：有缓存且未过期 → 直接用；否则用 [APP_SECRET] 换一个并落盘。
 * 换 token 失败（离线 / 服务端没配 secret）时返回 null，调用方按「这次不同步」处理，
 * **不能**退回无鉴权请求 —— 服务端已经不再接受无鉴权写入。
 */
internal object CloudAuth {

    /**
     * 编译进 APK 的共享密钥。
     *
     * ⚠️ 反编译可取出。这是「没有真正账号体系」下的折中：它把门槛从
     * 「知道一个 uid 就能读写」抬到「逆向 App」，并且 token 可在服务端单独吊销。
     * 要更强的保证必须接真正的账号后端，不是客户端能单方面解决的。
     */
    /**
     * 编译期密文（加固 2026-12-16）。
     *
     * 旧写法把 secret 作为编译期常量直接写进 dex，`strings classes.dex | grep` 就能拿到。
     * 现在 dex 里存的是逐字节异或过的密文，运行时再按同一掩码还原，
     * 反编译者需要跟着这段逻辑走一遍才能拿到原文。
     */
    private val APP_SECRET_CIPHER = byteArrayOf(
        0x52, 0x0e, 0x5a, 0x52, 0x0f, 0x58, 0x58, 0x52, 0x09, 0x5c, 0x0d, 0x5d,
        0x5b, 0x58, 0x5f, 0x09, 0x52, 0x0f, 0x5e, 0x53, 0x0d, 0x5c, 0x09, 0x0d,
        0x0f, 0x58, 0x08, 0x5d, 0x5d, 0x58, 0x53, 0x5b, 0x53, 0x5c, 0x5c, 0x0e,
        0x5e, 0x0e, 0x52, 0x5e, 0x0a, 0x53, 0x52, 0x5e, 0x58, 0x5f, 0x0a, 0x0f,
        0x0e, 0x5d, 0x5e, 0x59, 0x09, 0x09, 0x52, 0x5e, 0x0d, 0x0f, 0x08, 0x53,
        0x5d, 0x0a, 0x52, 0x52,
    )

    /** 运行时解码后的共享密钥。 */
    private val APP_SECRET: String by lazy {
        val out = ByteArray(APP_SECRET_CIPHER.size)
        for (i in APP_SECRET_CIPHER.indices) {
            out[i] = (APP_SECRET_CIPHER[i].toInt() xor APP_SECRET_MASK).toByte()
        }
        String(out, Charsets.UTF_8)
    }

    private const val APP_SECRET_MASK = 0x6b

    private const val PREF_TOKEN = "cloud_token"
    private const val PREF_TOKEN_EXPIRES = "cloud_token_expires_at"
    private const val PREF_TOKEN_UID = "cloud_token_uid"

    /** 提前 1 天视为过期，避免「刚拿到就过期」的边界。 */
    private const val EXPIRY_SKEW_MS = 24 * 60 * 60 * 1000L

    /**
     * 应用上下文：由 [MusicCloudSync] / 同步入口在首次取 token 前注入（[setContext]）。
     * 为 null 时跳过安装包校验（仅单测等非 App 进程会出现）。
     */
    @Volatile
    private var prefsContext: android.content.Context? = null

    fun setContext(context: android.content.Context?) {
        prefsContext = context?.applicationContext
    }

    private val mutex = Mutex()

    /**
     * 换 token 用的 client。
     *
     * ⚠️ **必须**走 [CloudTls.buildClient]，不能用裸 `AppHttp.newBuilder()`：
     * 之前这里是裸 client（无 pin、无自签 TrustManager、跟随重定向），
     * 结果是 `auth/token` 先被系统信任链拒掉或者被 301 降级成空 GET ——
     * token 永远拿不到，`cloudPull` / `cloudPush` 全部返回 null，
     * 表现就是「新登录拉不下来数据」，而且日志里只有一句「取不到 token」。
     */
    private val http by lazy { CloudTls.buildClient(15L) }

    /**
     * 取一个可用 token。同一个 uid 并发调用只会换一次。
     *
     * @return token 明文；换不到返回 null（调用方据此跳过本次同步）
     */
    suspend fun tokenFor(prefs: SharedPreferences, uid: String): String? {
        if (uid.isBlank()) return null
        // 加固（2026-12-16）：先过安装包校验，再碰缓存/网络。
        val appContext = prefsContext
        if (appContext != null && !com.sennagiapp.mgaide.utils.AppIntegrity.isTrusted(appContext)) {
            android.util.Log.w("MgaideSync", "取 token 拒绝：安装包校验未通过")
            return null
        }
        cached(prefs, uid)?.let { return it }
        return mutex.withLock {
            // 双重检查：等锁期间别的协程可能已经换好了
            cached(prefs, uid)?.let { return@withLock it }
            fetch(prefs, uid)
        }
    }

    private fun cached(prefs: SharedPreferences, uid: String): String? {
        val token = prefs.getString(PREF_TOKEN, null)?.trim().orEmpty()
        if (token.isBlank()) return null
        if (prefs.getString(PREF_TOKEN_UID, null) != uid) return null
        val expires = prefs.getLong(PREF_TOKEN_EXPIRES, 0L)
        if (expires in 1..(System.currentTimeMillis() + EXPIRY_SKEW_MS)) return null
        return token
    }

    private suspend fun fetch(prefs: SharedPreferences, uid: String): String? =
        withContext(Dispatchers.IO) {
            // 加固（2026-12-16）：二次打包/调试环境直接拒绝换取 token。
            // 云同步的 uid 由 token 反查，token 换不到 ⇒ 改包版拿不到任何账号数据。
            val appContext = prefsContext
            if (appContext != null && !com.sennagiapp.mgaide.utils.AppIntegrity.isTrusted(appContext)) {
                android.util.Log.w("MgaideSync", "换 token 拒绝：安装包校验未通过")
                return@withContext null
            }
            val urls = cloudApiCandidates("auth/token")
            if (urls.isEmpty()) {
                android.util.Log.w("MgaideSync", "换 token 失败: 云端地址为空（currentBaseUrl 返回空）")
                return@withContext null
            }
            val body = com.sennagiapp.mgaide.data.local.AppJson.gson
                .toJson(mapOf("uid" to uid, "secret" to APP_SECRET))
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            var lastError: String? = null
            for (url in urls) {
                val ok = runCatching {
                    val req = Request.Builder().url(url).post(body).build()
                    http.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            // 把状态码与响应体带出来：换 token 失败是同步链路的死结，
                            // 只留一句「拿不到 token」在真机上根本查不出原因。
                            lastError = "HTTP ${resp.code} @ $url: " +
                                resp.body?.string().orEmpty().take(200)
                            return@use null
                        }
                        val raw = resp.body?.string().orEmpty()
                        if (raw.isBlank()) {
                            lastError = "空响应体 @ $url"
                            return@use null
                        }
                        val obj = com.sennagiapp.mgaide.data.local.AppJson.gson
                            .fromJson(raw, Map::class.java) ?: run {
                            lastError = "响应不是合法 JSON @ $url: ${raw.take(200)}"
                            return@use null
                        }
                        val token = (obj["token"] as? String)?.trim().orEmpty()
                        if (token.isBlank()) {
                            lastError = "响应里没有 token 字段 @ $url: ${raw.take(200)}"
                            return@use null
                        }
                        val expires = (obj["expiresAt"] as? Number)?.toLong() ?: 0L
                        token to expires
                    }
                }.getOrElse { e ->
                    // TLS 握手失败会落到这里（自签证书没被信任 / pin 失配 / 域名不对）
                    lastError = "${e.javaClass.simpleName}: ${e.message} @ $url"
                    null
                } ?: continue

                android.util.Log.i("MgaideSync", "换 token 成功 @ $url")
                prefs.edit()
                    .putString(PREF_TOKEN, ok.first)
                    .putLong(PREF_TOKEN_EXPIRES, ok.second)
                    .putString(PREF_TOKEN_UID, uid)
                    .apply()
                return@withContext ok.first
            }
            android.util.Log.w("MgaideSync", "换 token 全部候选地址失败: ${lastError ?: "未知"}")
            null
        }

    /** 登出 / 换号时清掉，避免把上一个账号的 token 带到下一个账号。 */
    fun clear(prefs: SharedPreferences) {
        prefs.edit()
            .remove(PREF_TOKEN)
            .remove(PREF_TOKEN_EXPIRES)
            .remove(PREF_TOKEN_UID)
            .apply()
    }
}
