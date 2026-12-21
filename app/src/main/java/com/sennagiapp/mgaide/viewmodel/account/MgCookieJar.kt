package com.sennagiapp.mgaide.viewmodel.account

import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

@androidx.annotation.Keep
private data class MgCookieSurrogate(
    val name: String,
    val value: String,
    val expiresAt: Long,
    val domain: String,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean,
    val persistent: Boolean
)

internal class MgCookieJar(
    private val prefs: android.content.SharedPreferences,
    private val gson: Gson
) : CookieJar {
    private val key = "mg_cookies"
    private var cached: MutableList<Cookie> = load()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        // 按 name|domain|path 去重，新响应中的 Cookie 覆盖旧值：
        // 之前的 distinctBy 保留第一个（旧的）导致登录时新会话 Cookie 被丢弃，
        // 退出登录后重新登录会一直携带已失效的旧会话，表现为无法登录。
        val merged = LinkedHashMap<String, Cookie>()
        (cached + cookies)
            .asSequence()
            .filter { it.expiresAt >= now }
            .forEach { merged["${it.name}|${it.domain}|${it.path}"] = it }
        cached = merged.values.toMutableList()
        persist()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val filtered = cached
            .asSequence()
            .filter { it.expiresAt >= now }
            .filter { it.matches(url) }
            .toList()
        if (filtered.size != cached.size) {
            cached = cached.filter { it.expiresAt >= now }.toMutableList()
            persist()
        }
        return filtered
    }

    fun clear() {
        cached.clear()
        prefs.edit().remove(key).apply()
    }

    private fun load(): MutableList<Cookie> {
        val raw = prefs.getString(key, null) ?: return mutableListOf()
        return runCatching {
            val element = JsonParser.parseString(raw)
            if (!element.isJsonArray) return@runCatching mutableListOf()
            element.asJsonArray.mapNotNull { it.asJsonObject.toCookieOrNull() }.toMutableList()
        }.getOrElse { mutableListOf() }
    }

    private fun persist() {
        val json = runCatching {
            gson.toJson(cached.map { it.toSurrogate() })
        }.getOrElse { "[]" }
        prefs.edit().putString(key, json).apply()
    }

    private fun Cookie.toSurrogate(): MgCookieSurrogate {
        return MgCookieSurrogate(
            name = name,
            value = value,
            expiresAt = expiresAt,
            domain = domain,
            path = path,
            secure = secure,
            httpOnly = httpOnly,
            hostOnly = hostOnly,
            persistent = persistent
        )
    }

    private fun com.google.gson.JsonObject.toCookieOrNull(): Cookie? {
        return runCatching {
            val name = get("name")?.asString ?: return@runCatching null
            val value = get("value")?.asString ?: return@runCatching null
            val expiresAt = get("expiresAt")?.asLong ?: Long.MAX_VALUE
            val domain = get("domain")?.asString ?: return@runCatching null
            val path = get("path")?.asString ?: "/"
            val secure = get("secure")?.asBoolean ?: false
            val httpOnly = get("httpOnly")?.asBoolean ?: false
            val hostOnly = get("hostOnly")?.asBoolean ?: false
            val persistent = get("persistent")?.asBoolean ?: true

            val builder = Cookie.Builder()
                .name(name)
                .value(value)
                .path(path)

            if (hostOnly) {
                builder.hostOnlyDomain(domain)
            } else {
                builder.domain(domain)
            }

            if (persistent) {
                builder.expiresAt(expiresAt)
            }
            if (secure) builder.secure()
            if (httpOnly) builder.httpOnly()

            builder.build()
        }.getOrNull()
    }
}
