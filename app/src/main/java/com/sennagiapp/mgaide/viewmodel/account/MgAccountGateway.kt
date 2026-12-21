package com.sennagiapp.mgaide.viewmodel.account

import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.sync.cloudApiCandidates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

internal class MgAccountGateway(
    private val http: OkHttpClient,
    private val cloudHttpClient: OkHttpClient,
) {
    fun authenticate(account: String, password: String): MgUserProfile {
        val jsonMedia = "application/json; charset=utf-8".toMediaType()

        val loginBody = AppJson.gson
            .toJson(mapOf("account" to account, "password" to password))
            .toRequestBody(jsonMedia)

        val loginReq = Request.Builder()
            .url("https://2550505.com/auth/login")
            .post(loginBody)
            .header("Accept", "application/json")
            .build()

        val loginText = http.newCall(loginReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            body
        }

        val loginEl = JsonParser.parseString(loginText)
        if (!loginEl.isJsonObject) error("登录返回不是 JSON 对象")
        val loginObj = loginEl.asJsonObject
        val loginCode = loginObj.get("code")?.asInt ?: -1
        if (loginCode != 0) {
            val msg = loginObj.get("msg")?.asString?.trim().takeIf { !it.isNullOrEmpty() } ?: "登录失败"
            error("$msg（code=$loginCode）")
        }

        val meReq = Request.Builder()
            .url("https://2550505.com/user/info")
            .get()
            .header("Accept", "application/json")
            .build()

        val meText = http.newCall(meReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            body
        }

        val meEl = JsonParser.parseString(meText)
        if (!meEl.isJsonObject) error("用户信息返回不是 JSON 对象")
        val meObj = meEl.asJsonObject
        val meCode = meObj.get("code")?.asInt ?: -1
        if (meCode != 0) {
            val msg = meObj.get("msg")?.asString?.trim().takeIf { !it.isNullOrEmpty() } ?: "获取用户信息失败"
            error("$msg（code=$meCode）")
        }

        val uid = mgFindUid(meObj) ?: mgFindUid(loginObj) ?: error("无法解析 UID")
        val username = mgFindFirstString(
            meObj,
            keys = setOf("nickname", "name", "username", "account", "userName", "user_name", "nick")
        ) ?: "用户$uid"
        val avatarUrl = mgNormalizeAvatarUrl(
            mgFindFirstString(
                meObj,
                keys = setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon")
            )
        )

        return MgUserProfile(
            uid = uid,
            username = username,
            avatarUrl = avatarUrl
        )
    }

    fun logout() {
        val jsonMedia = "application/json; charset=utf-8".toMediaType()
        val body = "{}".toRequestBody(jsonMedia)
        val req = Request.Builder()
            .url("https://2550505.com/auth/loginout")
            .post(body)
            .header("Accept", "application/json")
            .build()
        http.newCall(req).execute().close()
    }

    fun fetchAvatarUrl(uid: String): String? {
        val url = "https://2550505.com/post/user/list?uid=$uid&page=1&size=1"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        val bodyStr = http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("获取用户信息失败: ${resp.code}")
            text
        }

        // 检查返回的是否是 JSON
        val trimmedBody = bodyStr.trim()
        if (!trimmedBody.startsWith("{")) {
            throw IllegalStateException("服务器返回格式错误")
        }

        val root = JsonParser.parseString(trimmedBody)
        if (!root.isJsonObject) throw IllegalStateException("返回数据格式错误")
        val rootObj = root.asJsonObject

        val codeEl = rootObj.get("code")
        val code = if (codeEl != null && !codeEl.isJsonNull && codeEl.isJsonPrimitive) {
            codeEl.asJsonPrimitive.let { if (it.isNumber) it.asInt else -1 }
        } else -1

        if (code != 0) {
            val msgEl = rootObj.get("msg")
            val msg = if (msgEl != null && !msgEl.isJsonNull && msgEl.isJsonPrimitive && msgEl.asJsonPrimitive.isString) {
                msgEl.asJsonPrimitive.asString
            } else "未知错误"
            throw IllegalStateException("获取用户信息失败: $msg")
        }

        // 从返回数据中提取用户信息
        val data = rootObj.getAsJsonObject("data")
        val list = data?.getAsJsonArray("list")
        val firstPost = list?.firstOrNull()?.asJsonObject

        // 尝试从帖子中获取用户信息 - 毛怪俱乐部的数据结构
        // 头像可能在 user.avatar 或 author.avatar 中
        val userObj = firstPost?.getAsJsonObject("user")
            ?: firstPost?.getAsJsonObject("author")

        // 首先尝试从 user/author 对象获取头像
        var avatarUrl: String? = null
        if (userObj != null) {
            avatarUrl = mgNormalizeAvatarUrl(
                mgFindFirstString(
                    userObj,
                    keys = setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head")
                )
            )
        }

        // 如果没找到，尝试在整个 data 中搜索
        if (avatarUrl.isNullOrBlank() && data != null) {
            avatarUrl = mgNormalizeAvatarUrl(
                mgFindFirstString(
                    data,
                    keys = setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head")
                )
            )
        }

        // 如果还是没找到，尝试在根对象中搜索
        if (avatarUrl.isNullOrBlank()) {
            avatarUrl = mgNormalizeAvatarUrl(
                mgFindFirstString(
                    rootObj,
                    keys = setOf("avatar", "avatarUrl", "avatar_url", "headimg", "headImg", "head_img", "photo", "icon", "head")
                )
            )
        }
        return avatarUrl
    }

    suspend fun syncUserToCloud(uid: String, username: String) {
        // 管理员账号跳过云端用户同步
        if (uid == "0" || uid == "00000") return

        withContext(Dispatchers.IO) {
            runCatching {
                val urls = cloudApiCandidates("user/sync")
                if (urls.isEmpty()) return@runCatching

                val payload = mapOf(
                    "uid" to uid,
                    "username" to username
                )
                val body = AppJson.gson.toJson(payload).toRequestBody("application/json".toMediaType())

                var lastEx: Exception? = null
                for (url in urls) {
                    try {
                        val req = Request.Builder().url(url).post(body).build()
                        cloudHttpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) return@withContext
                        }
                    } catch (e: Exception) {
                        lastEx = e
                    }
                }
                lastEx?.printStackTrace()
            }
        }
    }
}
