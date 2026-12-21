package com.sennagiapp.mgaide.data.account

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.AppHttp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * 一个预置账号（来自网盘 DevU.json）。
 *
 * 字段语义按用户口径（2026-12-18 更新）：`UID` → 登录 UID，`title` → 用户名，
 * `psw` → 密码，`pfp` → 头像地址。
 * 兼容旧版字段：密码 `artist`、头像 `avatarUrl` / `avatar`（远端没写 `pfp` 时按旧键取）。
 */
internal data class PresetAccount(
    val uid: String,
    val title: String,
    val password: String,
    val avatarUrl: String? = null,
)

/**
 * 预置账号（2026-12-16 用户要求「改成读取远端 DevU.json，不内置在程序里」）。
 *
 * 内置硬编码的管理员/LiHuuu 账号已移除：账号列表统一从 [PRESET_ACCOUNTS_URL] 拉取，
 * 成功拉到的原文缓存到 [PrefsFiles.PresetAccounts]，离线时回退缓存。
 * 启动时 [refresh] 刷新缓存，登录时 [resolve] 直接读缓存（缓存为空才现拉）。
 *
 * 放在 data 层：雷达 / 附近设备只读缓存展示预置账号昵称头像，不需反向依赖 viewmodel。
 */
internal object PresetAccounts {

    /** 网盘上的预置账号配置文件。 */
    const val PRESET_ACCOUNTS_URL =
        "https://cdn.lightxi.com/cloudreve/uploads/2026/12/16/cdJwXnN0_DevU.json"

    private const val PREF_ACCOUNTS_JSON = "accounts_json"
    private const val FETCH_TIMEOUT_SECONDS = 5L

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PrefsFiles.PresetAccounts, Context.MODE_PRIVATE)

    /**
     * 解析远端 JSON 数组：[{ "UID": "...", "pfp": "...", "title": "...", "psw": "..." }]。
     * 结构不合法或字段缺失的条目直接丢弃，不会影响其它账号。
     * 密码优先读 `psw`（旧版键 `artist` 兼容）；头像优先读 `pfp`（旧版 `avatarUrl` / `avatar` 兼容）。
     */
    fun parse(raw: String?): List<PresetAccount> {
        val text = raw?.trim()?.removePrefix("\uFEFF").orEmpty()
        if (text.isEmpty()) return emptyList()
        return runCatching {
            val root = JsonParser.parseString(text)
            if (!root.isJsonArray) return emptyList()
            root.asJsonArray.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val obj = el.asJsonObject
                fun str(vararg keys: String): String {
                    for (k in keys) {
                        val v = obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                        if (!v.isNullOrEmpty()) return v
                    }
                    return ""
                }
                val uid = str("UID")
                val title = str("title")
                val password = str("psw", "artist")
                if (uid.isEmpty() || title.isEmpty() || password.isEmpty()) return@mapNotNull null
                val remoteAvatar = str("pfp", "avatarUrl", "avatar").takeIf { it.isNotEmpty() }
                PresetAccount(
                    uid = uid,
                    title = title,
                    password = password,
                    avatarUrl = remoteAvatar ?: defaultAvatarFor(title),
                )
            }
        }.getOrElse { emptyList() }
    }

    /** 远端 JSON 没有头像字段时，按用户名保留原有的两个预置头像兜底，避免头像变空。 */
    private fun defaultAvatarFor(title: String): String? = when {
        title == "管理员" -> "https://cdn.lightxi.com/cloudreve/uploads/2026/01/15/ffyYzxDk_icon_or.png"
        title.equals("LiHuuu", ignoreCase = true) ->
            "https://q1.qlogo.cn/g?b=qq&nk=2587196291&s=640"
        else -> null
    }

    fun loadCached(context: Context): List<PresetAccount> =
        parse(prefs(context).getString(PREF_ACCOUNTS_JSON, null))

    /** 内置/旧版预置账号的固定 UID（Dev000 管理员、Dev001/Dev007 LiHuuu）。 */
    private val PRESET_UIDS = setOf("Dev000", "Dev001", "Dev007")

    /** UID 是否属于预置账号命名空间（非 2550505 毛吧真实账号）。 */
    fun isPresetUid(uid: String?): Boolean {
        val clean = uid?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return PRESET_UIDS.any { it.equals(clean, ignoreCase = true) }
    }

    /** 雷达 / 附近设备展示用：按 UID 取缓存的预置账号（兼容旧版 LiHuuu 的 Dev007）。 */
    fun findByUid(context: Context, uid: String?): PresetAccount? {
        val clean = uid?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val list = loadCached(context)
        return list.firstOrNull { it.uid.equals(clean, ignoreCase = true) }
            ?: if (clean.equals("Dev007", ignoreCase = true)) {
                list.firstOrNull { it.title.equals("Lihuuu", ignoreCase = true) }
            } else {
                null
            }
    }

    private suspend fun fetchRaw(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(PRESET_ACCOUNTS_URL).get().build()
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
    }

    /** 拉远端刷新缓存；失败或内容为空时保留旧缓存。 */
    suspend fun refresh(context: Context): List<PresetAccount> {
        val raw = fetchRaw()
        if (!raw.isNullOrBlank()) {
            val parsed = parse(raw)
            if (parsed.isNotEmpty()) {
                prefs(context).edit().putString(PREF_ACCOUNTS_JSON, raw).apply()
                return parsed
            }
        }
        return loadCached(context)
    }

    /** 登录/指令用：优先用缓存（启动时已后台刷新），缓存为空才现拉远端。 */
    suspend fun loadForLogin(context: Context): List<PresetAccount> {
        val cached = loadCached(context)
        return if (cached.isNotEmpty()) cached else refresh(context)
    }

    /** 按用户名或 UID 匹配预置账号，密码须与远端 `artist` 完全一致。 */
    fun match(accounts: List<PresetAccount>, account: String, password: String): PresetAccount? {
        val a = account.trim()
        if (a.isEmpty() || password.isEmpty()) return null
        return accounts.firstOrNull { acc ->
            (acc.uid.equals(a, ignoreCase = true) || acc.title.equals(a, ignoreCase = true)) &&
                acc.password == password
        }
    }

    suspend fun resolve(context: Context, account: String, password: String): PresetAccount? =
        match(loadForLogin(context), account, password)

    /** 管理员账号（沿用 UID Dev000 / 用户名「管理员」作为管理身份标识）。 */
    suspend fun resolveAdmin(context: Context): PresetAccount? =
        loadForLogin(context).firstOrNull { it.uid == "Dev000" || it.title == "管理员" }

    /**
     * 账号栏「开发者指令」：输入管理员预置账号的密码即开启开发者模式并登录管理员。
     * 指令值从远端配置读取，代码里不再硬编码密码。
     */
    suspend fun isAdminAccessCommand(context: Context, input: String): Boolean {
        val text = input.trim()
        if (text.isEmpty()) return false
        return resolveAdmin(context)?.password == text
    }
}
