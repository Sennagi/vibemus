package com.sennagiapp.mgaide.viewmodel.sync

import android.content.SharedPreferences
import com.sennagiapp.mgaide.BuildConfig
import com.sennagiapp.mgaide.data.network.AppHttp
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * `ipcha.json` 里的云端策略（2026-12-16 用户口径）。
 *
 * - [maintenanceUntilMs]：`停机维护` 配置的截止时刻（`年.月.日.时:分` 按本机时区解析）。
 *   在它之前不向云端上传同步数据，其余云服务正常；届时弹窗提示「服务器维护中」。
 * - [minVersion]：`强制升级` 配置的最低版本号；本机版本低于它时强制进入更新页。
 */
internal data class CloudPolicy(
    val maintenanceUntilMs: Long? = null,
    val minVersion: String? = null,
)

/**
 * 云端同步服务端地址的运行时解析（2026-12-07 用户口径
 * 「至于 ip 更换，我是想着和现在音频的 json 一样，通过网盘云文档来控制」）。
 *
 * 硬编码在 `BuildConfig.CLOUD_SYNC_BASE_URL` 里的地址有个致命问题：**换服务器 IP 就得发版**，
 * 而已经装出去的老版本不会更新 —— 它们会永远指向那个已经死掉的地址。改成从网盘（CDN）
 * 拉一份 `ipcha.json`，地址就变成可远程改的配置，换 IP 时覆盖 JSON 即可。
 *
 * 三级解析（优先级从高到低）：
 *  1. 本次进程内已拿到的远端地址
 *  2. 上次成功解析、已落盘的缓存（`PrefsFiles.CloudSync` 的 [PREF_HOST]）
 *  3. `BuildConfig.CLOUD_SYNC_BASE_URL`（编进 APK 的兜底，保证首启/离线也能用）
 *
 * 网盘文件格式（JS 字面量，**不是合法 JSON**）：
 * ```json
 * { ip: "255.0.0.0:12445" }
 * ```
 * `ip` 的键名没有引号，严格 JSON 解析器会直接抛异常，所以走 [extractEndpointHost] 手抠。
 * `255.0.0.0` 是广播地址、永远连不上，用它表示「还没填真实地址」，必须回退。
 */
internal object CloudEndpoint {

    /** 网盘上的地址配置文件。换 IP 时只需在网盘覆盖这个文件。 */
    const val ENDPOINT_JSON_URL =
        "https://cdn.lightxi.com/cloudreve/uploads/2026/12/07/SRvk9zIu_ipcha.json"

    /** 落盘键：上次成功解析出的 `host:port`。 */
    const val PREF_HOST = "endpoint_host"

    /** 落盘键：这个 host 拿到的时间（排查用，不参与逻辑）。 */
    const val PREF_HOST_AT = "endpoint_host_at"

    /** 落盘键：停机维护截止时刻（毫秒时间戳）。 */
    const val PREF_MAINTENANCE_UNTIL = "cloud_maintenance_until"

    /** 落盘键：强制升级最低版本号。 */
    const val PREF_MIN_VERSION = "cloud_min_version"

    /** `ipcha.json` 里停机维护时间的键名。 */
    const val KEY_MAINTENANCE = "停机维护"

    /** `ipcha.json` 里强制升级最低版本的键名。 */
    const val KEY_FORCE_UPDATE = "强制升级"

    /**
     * 拼 URL 用的 scheme。
     *
     * 2026-12-08 起服务端上了 TLS：**没有域名**，拿不到 Let's Encrypt 证书，
     * 所以用自签证书 + 客户端固定公钥指纹（见 [CloudTls]）。自签证书不被系统
     * 信任链认可，但客户端会自己算服务端证书公钥的哈希并与编进 APK 的 pin 比对，
     * 中间人换证书必然失配。
     *
     * 只有本机调试（127.0.0.1 / localhost）才允许退回 http —— 那边没有证书。
     */
    private fun schemeFor(hostPort: String): String {
        val host = hostPort.substringBefore(':').trim()
        val loopback = host == "127.0.0.1" || host == "localhost" || host == "10.0.2.2"
        return if (loopback) "http://" else "https://"
    }

    /** 拉取配置的超时。CDN 抖动时不能拖住同步，5 秒足够。 */
    private const val FETCH_TIMEOUT_SECONDS = 5L

    /** 两次拉取的最小间隔。成功或失败都会记时间，避免每次同步都打一遍 CDN。 */
    private const val TTL_MS = 10 * 60 * 1000L

    /** 进程内最终生效的 base（含 `http://`，不含路径）。null = 还没定过。 */
    @Volatile
    private var resolvedBase: String? = null

    private val _policy = MutableStateFlow(CloudPolicy())

    /** 当前生效的云端策略（维护截止时间 / 强制升级最低版本），Compose 可直接订阅。 */
    val policy: StateFlow<CloudPolicy> = _policy.asStateFlow()

    /** 当前策略快照（非 Compose 场景用）。 */
    fun currentPolicy(): CloudPolicy = _policy.value

    /**
     * 启动时把落盘的策略灌进内存，保证离线/弱网时也能立即拦住强制升级或显示维护提示。
     *
     * 只补空：远端已经拉过并更新过的值不会被旧缓存覆盖。
     */
    fun seedPolicyFromCache(prefs: SharedPreferences) {
        if (_policy.value != CloudPolicy()) return
        val until = prefs.getLong(PREF_MAINTENANCE_UNTIL, 0L).takeIf { it > 0L }
        val minVersion = prefs.getString(PREF_MIN_VERSION, null)?.trim()?.takeIf { it.isNotEmpty() }
        if (until == null && minVersion == null) return
        _policy.value = CloudPolicy(maintenanceUntilMs = until, minVersion = minVersion)
    }

    /** 当前是否处于停机维护期（截止时刻之前）。 */
    fun isMaintenanceActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = _policy.value.maintenanceUntilMs ?: return false
        return nowMs < until
    }

    /** 本机版本是否低于强制升级要求的最低版本。 */
    fun requiresForceUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
        policy: CloudPolicy = _policy.value,
    ): Boolean = isVersionLower(currentVersion, policy.minVersion)

    /**
     * 从 `ipcha.json` 里抠某个中文键对应的字符串值。
     *
     * 配置是 JS 字面量风格（允许尾逗号、键可能不带引号），不能用严格 JSON 解析器。
     * 例如 `"停机维护": "2026.12.16.9:30",`、`强制升级: "8.6.000"` 都要能读出来。
     */
    fun extractStringValue(raw: String?, key: String): String? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank() || key.isEmpty()) return null
        val keyMatch = Regex("""["']?${Regex.escape(key)}["']?\s*:""").find(text) ?: return null
        val rest = text.substring(keyMatch.range.last + 1)
        val valueMatch = Regex("""["']([^"']*)["']""").find(rest)
            ?: Regex("""([^\s,}]+)""").find(rest)
            ?: return null
        return valueMatch.groupValues[1].trim()
    }

    /** 解析 `年.月.日.时:分`（如 `2026.12.16.9:30`）为毫秒时间戳；格式不合法返回 null。 */
    fun parseMaintenanceTime(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        val match = Regex("""^(\d{4})\.(\d{1,2})\.(\d{1,2})\.(\d{1,2}):(\d{1,2})$""")
            .matchEntire(text) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        val hour = match.groupValues[4].toIntOrNull() ?: return null
        val minute = match.groupValues[5].toIntOrNull() ?: return null
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59) {
            return null
        }
        return runCatching {
            Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(year, month - 1, day, hour, minute, 0)
            }.timeInMillis
        }.getOrNull()
    }

    /** 把 `ipcha.json` 文本解析成 [CloudPolicy]；缺失或写坏的字段按「未配置」处理。 */
    fun extractPolicy(raw: String?): CloudPolicy {
        val until = parseMaintenanceTime(extractStringValue(raw, KEY_MAINTENANCE))
        val minVersion = extractStringValue(raw, KEY_FORCE_UPDATE)
            ?.takeIf { parseVersionSegments(it) != null }
        return CloudPolicy(maintenanceUntilMs = until, minVersion = minVersion)
    }

    /** 版本号按 `.` 分段为整数；接受 `8.6.000`、`v8.6.1`；不合法返回 null。 */
    fun parseVersionSegments(raw: String?): List<Int>? {
        val text = raw?.trim().orEmpty().removePrefix("v").removePrefix("V")
        if (text.isEmpty()) return null
        val parts = text.split('.')
        if (parts.any { it.isEmpty() || it.any { ch -> !ch.isDigit() } }) return null
        return parts.map { it.toIntOrNull() ?: return null }
    }

    /** 逐段数值比较版本号：`current < minimum` 时为 true（缺失段按 0 算）。 */
    fun isVersionLower(current: String, minimum: String?): Boolean {
        val c = parseVersionSegments(current) ?: return false
        val m = parseVersionSegments(minimum) ?: return false
        val limit = maxOf(c.size, m.size)
        for (i in 0 until limit) {
            val a = c.getOrElse(i) { 0 }
            val b = m.getOrElse(i) { 0 }
            if (a != b) return a < b
        }
        return false
    }

    /** 维护截止时刻的展示文案，如 `2026年12月16日 09:30`。 */
    fun formatMaintenanceTime(untilMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = untilMs }
        return String.format(
            Locale.US,
            "%04d年%02d月%02d日 %02d:%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
        )
    }

    // ── 纯函数（可单测） ──────────────────────────────────────────────

    /**
     * 抠出 `ip` 键后面的**原始值**（未校验）。
     *
     * 不用 JSON 解析器：这份文件是 `{ ip:"255.0.0.0:12445" }`，键名不带引号。
     * 这里提取第一个 `ip` key 后面的字符串字面量 —— 对 `{ "ip": "..." }`（标准 JSON）
     * 同样成立，两种写法都能过。
     *
     * @return 原样值（可能为空串）；没有 `ip` 键时返回 null。
     */
    fun extractRawIpValue(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return null

        // 要求 key 后面紧跟冒号，避免匹配到值里出现的 ip 字样（如 "myip": 或 url 里的 /ip/）。
        val keyMatch = Regex("""["']?\bip\b["']?\s*:""", RegexOption.IGNORE_CASE)
            .find(text) ?: return null
        val rest = text.substring(keyMatch.range.last + 1)

        // 优先取带引号的值；没有引号则取到逗号/右括号/行尾为止的裸值。
        val valueMatch = Regex("""["']([^"']*)["']""").find(rest)
            ?: Regex("""([^\s,}]+)""").find(rest)
            ?: return null

        return valueMatch.groupValues[1]
    }

    /**
     * 从远端 JSON 文本里抠出 `host:port`。
     *
     * @return 合法 `host:port`；内容缺失、格式不对、或等于占位地址时返回 null。
     */
    fun extractEndpointHost(raw: String?): String? = normalizeHost(extractRawIpValue(raw))

    /**
     * 校验并规范化 `host:port`。
     *
     * 只接受带端口的形式（不带端口拼不出可用 URL，宁可回退也不要猜）。
     * 顺带容忍对方写成 `http://host:port/` 这种完整 URL。
     */
    fun normalizeHost(raw: String?): String? {
        val text = raw?.trim()
            ?.removePrefix("http://")
            ?.removePrefix("https://")
            ?.trimEnd('/')
            .orEmpty()
        if (text.isBlank()) return null

        val sep = text.lastIndexOf(':')
        if (sep <= 0 || sep == text.lastIndex) return null

        val host = text.substring(0, sep).trim()
        val port = text.substring(sep + 1).trim().toIntOrNull() ?: return null
        if (host.isBlank()) return null
        if (port !in 1..65535) return null
        // host 里出现路径/查询串说明这份配置写坏了
        if (host.any { it == '/' || it == '?' || it == '#' || it == ' ' }) return null
        if (isPlaceholderHost(host)) return null

        return "$host:$port"
    }

    /**
     * 占位地址判定。
     *
     * `255.0.0.0` / `255.255.255.255` 是广播地址、`0.0.0.0` 是「未指定」，都不可能作为
     * 服务端连上 —— 网盘上那个 `255.0.0.0:12445` 就是模板占位，表示「还没填真实地址」。
     * 遇到它们必须回退到 BuildConfig，而不是拿它去请求。
     */
    fun isPlaceholderHost(host: String?): Boolean {
        val h = host?.trim()?.lowercase().orEmpty()
        if (h.isBlank()) return true
        return h == "255.0.0.0" ||
            h == "255.255.255.255" ||
            h == "0.0.0.0" ||
            h.startsWith("255.255.255.") ||
            h == "example.com" ||
            h == "localhost" ||
            h == "127.0.0.1"
    }

    /** `host:port` → `https://host:port`（本机调试走 http）；非法值返回 null。 */
    fun toBaseUrl(host: String?): String? {
        val h = normalizeHost(host) ?: return null
        return schemeFor(h) + h
    }

    /**
     * 把 `BuildConfig` 里的**历史地址**统一升成 https（2026-12-08）。
     *
     * `local.properties` 里写的是 `http://8.138.166.90`（服务端上 TLS 之前的旧值，无端口）。
     * 直接拿它拼 URL 会打到 80 端口，而 80 现在整站 `return 301 https://...` ——
     * **POST 被 301 重定向时 OkHttp 会退化成 GET 且丢掉 body**，于是 `auth/token`
     * 变成一个不带凭据的 GET，必然拿不到 token，后续 pull/push 全断。
     * 新装机没有 `endpoint_host` 缓存，`resolvedBase` 为 null，必然走到这条兜底 ——
     * 这就是「全新登录永远拉不下来数据」的直接原因。
     *
     * 这里不能复用 [toBaseUrl]：它要求 `host:port`，对无端口的裸 IP 返回 null。
     *
     * 规则：
     * - 本机调试地址（127.0.0.1 / localhost / 10.0.2.2）保持原样 —— 那边没有证书；
     * - `http://` 且**没有**显式端口 → `https://`（80 → 443）；
     * - `http://` 且显式写了 80 → 去掉端口（https 默认 443 就是它要的）；
     * - 其它显式端口（如 `:8080`）→ 保留端口，只换 scheme；
     * - 已经是 `https://` 或没有 scheme → 补齐 `https://`。
     */
    fun ensureTlsScheme(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return ""

        val hasHttps = text.startsWith("https://")
        val hasHttp = text.startsWith("http://")
        // 先剥离 scheme，再裁尾斜杠 —— 反过来会把 "http://" 的 "//" 一起裁掉
        val body = when {
            hasHttps -> text.removePrefix("https://")
            hasHttp -> text.removePrefix("http://")
            else -> text
        }.trimEnd('/')
        if (body.isBlank()) return ""

        // 只取 authority 部分参与判断，路径原样保留
        val authority = body.substringBefore('/')
        val path = body.removePrefix(authority)
        val host = authority.substringBefore(':').trim()
        if (host.isBlank()) return ""

        if (host == "127.0.0.1" || host == "localhost" || host == "10.0.2.2") {
            // 本机后端没有证书，强制 https 只会让它连不上
            return (if (hasHttps) "https://" else "http://") + body
        }

        val portPart = authority.substringAfter(':', "")
        val keepPort = when {
            portPart.isBlank() -> ""
            portPart == "80" || portPart == "443" -> ""     // 两个默认端口都不用写
            else -> ":$portPart"
        }
        return "https://$host$keepPort$path"
    }

    // ── 进程内状态（三级优先级就靠这几个函数落地） ──────────────────

    /**
     * 取当前生效的 base：远端 > 缓存 > `BuildConfig` 兜底。
     *
     * **每次请求都调这个**，别在启动时算一次存到局部变量 ——
     * 远端地址一刷新就要立即对新请求生效，不必重启。
     */
    fun currentBaseUrl(): String {
        resolvedBase?.let { return it }
        return ensureTlsScheme(BuildConfig.CLOUD_SYNC_BASE_URL)
    }

    /** 启动时把落盘缓存灌进来（没有就什么都不做，继续用 BuildConfig）。 */
    fun seedFromCache(cachedHost: String?) {
        if (resolvedBase != null) return
        toBaseUrl(cachedHost)?.let { resolvedBase = it }
    }

    /** 远端地址解析成功：立即生效。 */
    fun applyRemoteHost(host: String) {
        toBaseUrl(host)?.let { resolvedBase = it }
    }

    /**
     * 从网盘拉地址并落盘。
     *
     * 设计约束：
     * - **失败必须静默**。这只是一份可选的覆盖配置，拉不到就继续用旧地址，
     *   绝不能让同步因为「配置文件挂了」而整体失败。
     * - **不能拖慢同步**。CDN 抖动时最多等 [FETCH_TIMEOUT_SECONDS] 秒就放弃 ——
     *   用的是独立的短超时 client，不跟同步共用那个 25 秒的。
     * - **不必每次都拉**。[TTL_MS] 内已经成功拉过就跳过，免得每次同步都多一次网络往返。
     *
     * @param force 忽略 [TTL_MS] 强制拉一次。启动时用它把「是否停机维护」尽早定下来 ——
     *   用户没登录就不会触发同步，靠同步那条路径探测不到维护状态。
     * @return 解析并生效的新 host；跳过或失败返回 null。
     */
    suspend fun refresh(
        prefs: SharedPreferences,
        force: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val lastAt = prefs.getLong(PREF_HOST_AT, 0L)
        if (!force && lastAt > 0L && nowMs - lastAt in 0 until TTL_MS) return@withContext null

        val raw = runCatching {
            val request = Request.Builder().url(ENDPOINT_JSON_URL).get().build()
            AppHttp.newBuilder()
                .connectTimeout(FETCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(FETCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .callTimeout(FETCH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
                .newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                }
        }.getOrNull()

        // 2026-12-16：ipcha.json 新增 `停机维护` / `强制升级` 两个策略字段。
        // 只要这次请求拿到了响应体（raw != null）就以它为准更新策略并把缓存落盘；
        // 请求失败（raw == null）保留上一次策略，不能因为网络抖动就把维护/升级要求清掉。
        // 注意策略必须在 host 解析之前处理：新配置可能只写策略、不写 ip。
        if (raw != null) {
            val nextPolicy = extractPolicy(raw)
            if (_policy.value != nextPolicy) {
                _policy.value = nextPolicy
            }
            val policyEditor = prefs.edit()
            if (nextPolicy.maintenanceUntilMs != null) {
                policyEditor.putLong(PREF_MAINTENANCE_UNTIL, nextPolicy.maintenanceUntilMs)
            } else {
                policyEditor.remove(PREF_MAINTENANCE_UNTIL)
            }
            if (nextPolicy.minVersion != null) {
                policyEditor.putString(PREF_MIN_VERSION, nextPolicy.minVersion)
            } else {
                policyEditor.remove(PREF_MIN_VERSION)
            }
            policyEditor.apply()
        }

        // 拉到了但内容是占位（255.0.0.0）：记录尝试时间，等 TTL 过了再试，别每次同步都打一遍。
        val host = extractEndpointHost(raw)

        if (host == null) {
            prefs.edit().putLong(PREF_HOST_AT, nowMs).apply()
            return@withContext null
        }
        val nextBase = toBaseUrl(host) ?: return@withContext null

        val previous = prefs.getString(PREF_HOST, null)
        if (nextBase != resolvedBase || host != previous) {
            resolvedBase = nextBase
        }
        prefs.edit()
            .putString(PREF_HOST, host)
            .putLong(PREF_HOST_AT, nowMs)
            .apply()
        host
    }

    /** 测试用：清掉进程内缓存。 */
    internal fun resetForTest() {
        resolvedBase = null
        _policy.value = CloudPolicy()
    }
}
