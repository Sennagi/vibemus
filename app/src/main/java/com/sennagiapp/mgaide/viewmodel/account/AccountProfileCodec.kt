package com.sennagiapp.mgaide.viewmodel.account

import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.CardProfile

internal fun decodeAccountProfile(raw: String): MgUserProfile? {
    return runCatching {
        val el = JsonParser.parseString(raw)
        if (!el.isJsonObject) return@runCatching null
        val obj = el.asJsonObject
        // 兼容旧数据：uid 可能是数字或字符串
        val uidEl = obj.get("uid")
        val uid = when {
            uidEl == null || uidEl.isJsonNull -> return@runCatching null
            uidEl.isJsonPrimitive -> {
                val p = uidEl.asJsonPrimitive
                when {
                    p.isString -> p.asString.trim()
                    p.isNumber -> p.asLong.toString()
                    else -> return@runCatching null
                }
            }
            else -> return@runCatching null
        }
        val username = obj.get("username")?.asString?.trim().orEmpty()
        if (username.isEmpty()) return@runCatching null
        val avatarUrl = obj.get("avatarUrl")?.asString?.trim().takeIf { !it.isNullOrEmpty() }
        // 预置账户 UID 迁移：旧数字 UID 转换为新字符串 UID
        val migratedUid = when (uid) {
            "0" -> "Dev000"
            "2587196291" -> "Dev007"
            else -> uid
        }
        MgUserProfile(uid = migratedUid, username = username, avatarUrl = avatarUrl)
    }.getOrNull()
}

internal fun decodeCardProfile(raw: String): CardProfile {
    return runCatching {
        val el = JsonParser.parseString(raw)
        if (!el.isJsonObject) return@runCatching CardProfile()
        val obj = el.asJsonObject
        val residence = obj.get("residence")?.asString?.trim().orEmpty()
        // 兜底文案（及其被 10 字编辑上限截断的残缺变体）一旦串进数据会一直显示残缺句，视同未填写
        val message = obj.get("message")?.asString?.trim().orEmpty()
            .takeUnless { it.startsWith("这只毛怪很懒") } ?: ""
        val cardStyle = obj.get("cardStyle")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0
        val webCardId = obj.get("webCardId")
            ?.takeIf { it.isJsonPrimitive }
            ?.asString
            ?.trim()
            .takeIf { !it.isNullOrBlank() }
        CardProfile(
            residence = residence,
            message = message,
            cardStyle = cardStyle,
            webCardId = webCardId
        )
    }.getOrElse { CardProfile() }
}
