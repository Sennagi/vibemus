package com.sennagiapp.mgaide.data.network

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.sennagiapp.mgaide.utils.AppIntegrity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.PrivateKey
import java.security.Signature
import java.util.Base64
import java.util.UUID
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 毛怪小镇 Gateway 开放接口客户端（对接 openapi.yaml 规范）。
 *
 * 鉴权为 RSA-SHA256 应用层签名：
 *   规范串 = HTTP_METHOD\nURL_PATH\nQUERY_STRING\nTIMESTAMP\nNONCE\nBODY_SHA256_HEX
 *   （严格单换行分隔；GET / 空请求体时 BODY 段留空），签名结果 Base64 后放入
 *   X-CL-Signature / X-GW-Signature 请求头，同时携带 Client-ID / Timestamp / Nonce。
 * 服务端允许 ±5 分钟时间偏差，Nonce 单次有效（每次请求现生成）。
 */
object TownGatewayClient {

    /** 网关地址：按甲方 openapi.yaml v2.1.0 的 servers 定义（旧版为 api-mgaide.mgtown.cn） */
    private const val BASE_URL = "https://userdata.mgtown.cn"
    private const val CLIENT_ID = "cl_4df313e77a264957"

    /** 自校验失败/密钥不可用时的统一文案：不暴露真因，避免给改包者当路标 */
    private const val UNAVAILABLE_MESSAGE = "网络异常，请稍后重试"

    /**
     * 网关签名私钥：从 assets/town_gw.dat 读取（见 [TownSigningKey]），dex 里不再保留明文 PEM。
     * 必须在 Application.onCreate 里先调用 [init]，否则请求会统一按“网络异常”失败。
     */
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val gson = AppJson.gson
    private val client = AppHttp.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val privateKey: PrivateKey by lazy {
        val context = appContext ?: error("TownGatewayClient.init() 未调用")
        TownSigningKey.get(context) ?: error("网关签名密钥不可用")
    }

    /** 查询结果：成功时 [data] 非空；失败时 [errorCode]/[message] 说明原因 */
    data class QueryResult(
        val data: TownPlayerData? = null,
        val errorCode: Int? = null,
        val message: String? = null,
        /**
         * 是否走了"分模块降级"路径：聚合接口失败、由各子模块独立拉取拼装而来。
         * UI 据此提示"部分数据可能不完整"，避免用户以为是完整聚合结果。
         */
        val degraded: Boolean = false,
    ) {
        val isSuccess: Boolean get() = data != null
    }

    // ==================== 通用签名请求 ====================

    /**
     * 执行一次签名请求。
     *
     * 规范串（openapi.yaml 第二节）：
     * ```
     * <METHOD>\n<URL_PATH>\n<QUERY_STRING>\n<TIMESTAMP>\n<NONCE>\n<BODY_SHA256_HEX>
     * ```
     * - `QUERY_STRING`：无查询参数时留空（本文件所有端点都是纯 path，故恒为 ""）
     * - `BODY_SHA256_HEX`：GET / 空请求体时留空；POST 时对**原始 body 字节**做 SHA-256 再转小写 hex
     *
     * 只有 body 参与签名（不含 header），因此每次请求都要现生成 timestamp/nonce —— Nonce 单次有效。
     */
    private fun call(
        method: String,
        path: String,
        bodyJson: String? = null,
    ): GatewayRawResult {
        val context = appContext
        if (context == null || !AppIntegrity.isTrusted(context)) {
            return GatewayRawResult(httpCode = -1, body = "", transportError = UNAVAILABLE_MESSAGE)
        }
        val timestamp = System.currentTimeMillis().toString()
        val nonce = UUID.randomUUID().toString().replace("-", "")
        val bodyBytes = bodyJson?.toByteArray(Charsets.UTF_8)
        val bodyHex = bodyBytes?.let { sha256Hex(it) } ?: ""
        // 密钥缺失/资源损坏时不要抛到 UI 线程上：统一退化成普通的"网络异常"
        val signature = runCatching {
            sign(method, path, "", timestamp, nonce, bodyHex)
        }.getOrElse {
            return GatewayRawResult(httpCode = -1, body = "", transportError = UNAVAILABLE_MESSAGE)
        }

        val builder = okhttp3.Request.Builder()
            .url(BASE_URL + path)
            // 新旧两套头名同时携带（openapi 标注等价，部署版本不一也能通过）
            .header("X-GW-Client-Id", CLIENT_ID)
            .header("X-GW-Timestamp", timestamp)
            .header("X-GW-Nonce", nonce)
            .header("X-GW-Signature", signature)
            .header("X-CL-Client-Id", CLIENT_ID)
            .header("X-CL-Timestamp", timestamp)
            .header("X-CL-Nonce", nonce)
            .header("X-CL-Signature", signature)

        when (method.uppercase()) {
            "GET" -> builder.get()
            else -> builder.post(
                (bodyBytes ?: ByteArray(0)).toRequestBody(
                    "application/json; charset=utf-8".toMediaType()
                )
            )
        }

        return runCatching {
            client.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                GatewayRawResult(httpCode = resp.code, body = text)
            }
        }.getOrElse {
            val message = when (it) {
                is java.net.UnknownHostException ->
                    "无法连接服务器：网关域名解析失败（服务端网关未上线或 DNS 未配置）"
                is java.net.SocketTimeoutException -> "连接超时，请检查网络后重试"
                else -> it.message?.takeIf { m -> m.isNotBlank() } ?: "网络异常"
            }
            GatewayRawResult(httpCode = -1, body = "", transportError = message)
        }
    }

    /** SHA-256 → 小写 hex */
    private fun sha256Hex(bytes: ByteArray): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /** 规范串签名：SHA256withRSA + Base64 */
    private fun sign(
        method: String,
        path: String,
        query: String,
        timestamp: String,
        nonce: String,
        bodySha256Hex: String,
    ): String {
        val canonical = "$method\n$path\n$query\n$timestamp\n$nonce\n$bodySha256Hex"
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(privateKey)
        signature.update(canonical.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(signature.sign())
    }

    /** 解析统一响应信封 `{code,message,data}`；data 用调用方给的类型反序列化 */
    private fun <T> parse(raw: GatewayRawResult, clazz: Class<T>): T? {
        if (raw.transportError != null) return null
        return runCatching { gson.fromJson(raw.body, clazz) }.getOrNull()
    }

    /** 把信封里的 code/message 归一化成可读错误 */
    private fun envelopeError(raw: GatewayRawResult, fallback: String): String {
        raw.transportError?.let { return it }
        val env = runCatching { gson.fromJson(raw.body, TownEnvelope::class.java) }.getOrNull()
        val code = env?.code ?: -1
        val msg = env?.message?.takeIf { it.isNotBlank() }
        // 网关未上线/路径不对时可能返回 HTML 或空 body，此时 code 解析为 null
        if (env == null) return "响应解析失败（HTTP ${raw.httpCode}）"
        return buildString {
            append(msg ?: fallback)
            if (code > 0) append("（错误码 $code）")
        }
    }

    // ==================== 只读端点 ====================

    /**
     * 按毛吧 ID 查询绑定的 Minecraft 玩家数据（资料 / 余额 / 家园 / **称号**）。
     *
     * 先打聚合接口 `GET /api/v1/players/by-mgclub/{id}`；若聚合失败
     *（典型：服务端 `50000 组装玩家资料失败` —— 某个子模块取数异常导致整体聚合崩掉），
     * 自动**回退到分模块独立查询再本地拼装**。
     *
     * 为什么这么设计：规范明确提供了"模块细分独立查询"，且各子模块是解耦的 ——
     * 聚合接口一挂，用户就完全看不到数据太可惜；而分模块拉取能把"只有称号服务挂了"
     * 这种情况降级成"其它模块照常显示"。这也正是规范里强调解耦的用意。
     */
    suspend fun queryPlayer(mgclubId: String): QueryResult = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext QueryResult(errorCode = 40001, message = "请输入毛吧 ID")

        val raw = call("GET", "/api/v1/players/by-mgclub/$id")
        val parsed = parse(raw, TownPlayerResponse::class.java)
        if (parsed != null && parsed.code == 0 && parsed.data != null) {
            return@withContext QueryResult(data = parsed.data)
        }

        val aggregateError = envelopeError(raw, "查询失败")
        val aggregateCode = parsed?.code

        // 聚合失败 → 分模块兜底（并发拉取，任一模块失败不影响其它模块）
        val fallback = queryPlayerByModules(id)
        if (fallback != null) {
            return@withContext QueryResult(
                data = fallback,
                // 保留聚合错误码用于提示"数据来自分模块降级"，但 data 非空即视为成功
                errorCode = aggregateCode,
                message = null,
                degraded = true,
            )
        }

        QueryResult(errorCode = aggregateCode ?: -1, message = aggregateError)
    }

    /**
     * 分模块拉取并本地拼装（聚合接口不可用时的兜底路径）。
     * 全部模块都拿不到时返回 null，让上层照常报错。
     */
    private suspend fun queryPlayerByModules(id: String): TownPlayerData? = coroutineScope {
        // 并发拉取四个模块：串行会慢到 4 倍往返时间
        val mcDeferred = async { queryMinecraft(id) }
        val balanceDeferred = async { queryBalance(id) }
        val homesDeferred = async { queryHomes(id) }
        val prefixesDeferred = async { queryPrefixes(id) }

        val mc = mcDeferred.await()
        val balance = balanceDeferred.await()
        val homes = homesDeferred.await()
        val prefixes = prefixesDeferred.await()

        // 一个都没拿到 = 确实查不到这个玩家（或网关整体不可用），交给上层报错
        if (mc == null && balance == null && homes == null && prefixes == null) {
            return@coroutineScope null
        }

        TownPlayerData(
            minecraft = mc,
            economy = balance,
            huskhomes = homes,
            prefix = prefixes,
        )
    }

    /** 仅查询 MC 基础资料：`GET .../{id}/minecraft` */
    suspend fun queryMinecraft(mgclubId: String): TownMinecraftInfo? = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext null
        val raw = call("GET", "/api/v1/players/by-mgclub/$id/minecraft")
        parse(raw, TownMinecraftResponse::class.java)?.takeIf { it.code == 0 }?.data
    }

    /**
     * 只判断该毛吧 ID 是否已绑定小镇玩家（不拉完整资料）。
     * 已绑定 → true；网关 40401「未找到该 mgclub id 绑定的玩家」→ false；
     * 网络/其它异常 → null（交给调用方保留上次结论）。
     */
    suspend fun queryAccountBinding(mgclubId: String): Boolean? = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext false
        val raw = call("GET", "/api/v1/players/by-mgclub/$id/minecraft")
        if (raw.transportError != null) return@withContext null
        val parsed = runCatching { gson.fromJson(raw.body, TownMinecraftResponse::class.java) }.getOrNull()
            ?: return@withContext null
        when {
            parsed.code == 0 -> parsed.data != null
            parsed.code == 40401 -> false
            else -> null
        }
    }

    /** 仅查询经济余额：`GET .../{id}/balance` */
    suspend fun queryBalance(mgclubId: String): TownEconomyInfo? = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext null
        val raw = call("GET", "/api/v1/players/by-mgclub/$id/balance")
        parse(raw, TownBalanceResponse::class.java)?.takeIf { it.code == 0 }?.data
    }

    /** 仅查询家园坐标：`GET .../{id}/homes` */
    suspend fun queryHomes(mgclubId: String): TownHuskHomesInfo? = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext null
        val raw = call("GET", "/api/v1/players/by-mgclub/$id/homes")
        parse(raw, TownHomesResponse::class.java)?.takeIf { it.code == 0 }?.data
    }

    /** 查询玩家称号（佩戴中 + 已解锁）：`GET .../{id}/prefixes` */
    suspend fun queryPrefixes(mgclubId: String): TownPlayerPrefixes? = withContext(Dispatchers.IO) {
        val id = mgclubId.trim()
        if (id.isEmpty()) return@withContext null
        val raw = call("GET", "/api/v1/players/by-mgclub/$id/prefixes")
        parse(raw, TownPrefixesResponse::class.java)?.takeIf { it.code == 0 }?.data
    }

    // ==================== 憨币交易（P2P 玩家转账） ====================

    /**
     * 玩家之间对等转账憨币：`POST .../{id}/transfers`（路径里的 id 必须是付款方自己）。
     *
     * 服务端会校验余额、双方 OAuth2 绑定、单笔上限、在线距离与冷却时间，
     * 失败时返回业务错误信封（400/403/404/429），这里统一转成可读文案。
     * `order_id` 幂等：同一订单号重试不会重复扣款。
     */
    suspend fun transferCoin(
        mgclubId: String,
        recipientId: String,
        amount: String,
        reason: String? = null,
        orderId: String = newPeerTransferOrderId(),
    ): PeerTransferOutcome = withContext(Dispatchers.IO) {
        val sender = mgclubId.trim()
        val recipient = recipientId.trim()
        val amountValue = runCatching { java.math.BigDecimal(amount.trim()) }.getOrNull()
        when {
            sender.isEmpty() -> return@withContext PeerTransferOutcome(false, "请先登录毛怪俱乐部账号")
            recipient.isEmpty() -> return@withContext PeerTransferOutcome(false, "请输入收款方毛吧 ID")
            recipient == sender -> return@withContext PeerTransferOutcome(false, "不能给自己转账")
            amountValue == null || amountValue <= java.math.BigDecimal.ZERO ->
                return@withContext PeerTransferOutcome(false, "请输入正确的憨币数量")
        }
        val body = gson.toJson(buildMap {
            put("recipient_id", recipient)
            put("amount", amountValue.stripTrailingZeros().toPlainString())
            put("order_id", orderId)
            reason?.trim()?.takeIf { it.isNotEmpty() }?.let { put("reason", it) }
        })
        val raw = call("POST", "/api/v1/players/by-mgclub/$sender/transfers", body)
        raw.transportError?.let { return@withContext PeerTransferOutcome(false, it) }
        val envelope = parse(raw, TownPeerTransferResponse::class.java)
        if (raw.httpCode == 200 && envelope?.code == 0) {
            PeerTransferOutcome(ok = true, data = envelope.data)
        } else {
            PeerTransferOutcome(ok = false, message = envelopeError(raw, "转账失败"))
        }
    }

    private fun newPeerTransferOrderId(): String =
        "p2p-" + System.currentTimeMillis() + "-" +
            UUID.randomUUID().toString().replace("-", "").take(6)
}

/** 原始 HTTP 结果（未解析业务信封） */
@PublishedApi
internal data class GatewayRawResult(
    val httpCode: Int,
    val body: String,
    val transportError: String? = null,
)

// ── 响应模型（openapi.yaml components/schemas 对应）─────────────────────────

data class TownPlayerResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownPlayerData? = null
)

data class TownPlayerData(
    val minecraft: TownMinecraftInfo? = null,
    val economy: TownEconomyInfo? = null,
    val huskhomes: TownHuskHomesInfo? = null,
    /** v2.1.0 新增：称号模块（佩戴中 + 已解锁） */
    val prefix: TownPlayerPrefixes? = null
)

data class TownMinecraftInfo(
    val uuid: String? = null,
    val username: String? = null,
    val online: Boolean = false,
    @SerializedName("linked_at") val linkedAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class TownEconomyInfo(
    val available: Boolean = false,
    val balance: Double = 0.0,
    val currency: String? = null,
    val formatted: String? = null,
    val provider: String? = null
)

data class TownHuskHomesInfo(
    val available: Boolean = false,
    @SerializedName("homes_count") val homesCount: Int = 0,
    val homes: List<TownHomeEntry> = emptyList()
)

data class TownHomeEntry(
    val name: String? = null,
    val server: String? = null,
    val world: String? = null,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
    @SerializedName("is_public") val isPublic: Boolean = false
)

// ── 称号系统（openapi.yaml PrefixModel / PlayerPrefixesResponse）──

/**
 * 称号模型。
 *
 * ⚠️ 字段里带文本样式标记（`raw_prefix` 是带 `<gradient>`/`<gold>` 的 MiniMessage 串，
 * `display_name` 是 legacy `&`/`<color>` 串），**不要在 UI 里直接渲染**：
 * 那是给 MC 客户端解析的，Android 侧要么剥标记、要么用 [plainName]。
 */
data class TownPrefixModel(
    val id: String? = null,
    /** 原始前缀串（含 MiniMessage 标记），展示前需剥标记 */
    @SerializedName("raw_prefix") val rawPrefix: String? = null,
    /** 展示名（含 legacy 颜色标记） */
    @SerializedName("display_name") val displayName: String? = null,
    val icon: String? = null,
    @SerializedName("custom_model_data") val customModelData: Int = 0,
    val weight: Int = 0,
    val description: List<String> = emptyList()
) {
    /** 剥掉颜色/格式标记后的纯文本名，供 Android UI 显示 */
    val plainName: String
        get() = (displayName ?: rawPrefix ?: id.orEmpty())
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("§."), "")
            .trim()
}

/** 玩家称号集合：`GET .../{id}/prefixes` 的 data */
data class TownPlayerPrefixes(
    val available: Boolean = false,
    @SerializedName("active_prefix") val activePrefix: TownPrefixModel? = null,
    @SerializedName("owned_prefixes") val ownedPrefixes: List<TownPrefixModel> = emptyList(),
    @SerializedName("owned_count") val ownedCount: Int = 0
)

// ── 统一响应信封 & 各独立端点的响应 ──────────────────────────────────────────

/** 只取 code/message 的信封（错误详情用） */
data class TownEnvelope(
    val code: Int = -1,
    val message: String? = null
)

data class TownMinecraftResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownMinecraftInfo? = null
)

data class TownBalanceResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownEconomyInfo? = null
)

data class TownHomesResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownHuskHomesInfo? = null
)

data class TownPrefixesResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownPlayerPrefixes? = null
)

// ── 憨币交易（openapi.yaml PeerTransferRequest / PeerTransferResponse）────────

/** P2P 转账结果：成功时 [data] 带双方交易后余额 */
data class PeerTransferOutcome(
    val ok: Boolean,
    val message: String? = null,
    val data: TownPeerTransferData? = null,
)

data class TownPeerTransferResponse(
    val code: Int = -1,
    val message: String? = null,
    val data: TownPeerTransferData? = null
)

data class TownPeerTransferData(
    @SerializedName("sender_id") val senderId: String? = null,
    @SerializedName("recipient_id") val recipientId: String? = null,
    @SerializedName("sender_username") val senderUsername: String? = null,
    @SerializedName("recipient_username") val recipientUsername: String? = null,
    val amount: String? = null,
    @SerializedName("sender_balance") val senderBalance: String? = null,
    @SerializedName("recipient_balance") val recipientBalance: String? = null,
    val currency: String? = null,
    @SerializedName("order_id") val orderId: String? = null,
    val provider: String? = null
)

/**
 * 憨币余额变更的进程级通知。
 *
 * 转账成功后自增版本号，小镇助手首页的玩家卡把它作为刷新 key，
 * 退回首页时能立刻看到新余额（否则 LaunchedEffect(uid) 不会重跑）。
 */
object TownBalanceEvents {
    private val _version = kotlinx.coroutines.flow.MutableStateFlow(0)
    val version: kotlinx.coroutines.flow.StateFlow<Int> = _version.asStateFlow()

    fun notifyChanged() {
        _version.value += 1
    }
}
