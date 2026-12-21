package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson

/** 用户在「选择收账人」里自行添加的预置收款人（毛吧 UID + 玩家名 + 头像）。 */
internal data class TownRecipientContact(
    val uid: String = "",
    val name: String = "",
    val avatarUrl: String = "",
)

/**
 * 预置收账人本地存储：按本机 UID 分桶，添加时已通过小镇网关验证存在。
 * 网关玩家资料没有头像，头像从 2550505.com 尽力补齐，取不到留空走首字占位。
 */
internal object TownRecipientStore {
    private const val PrefsName = "town_recipients"
    private const val MaxContacts = 30

    private val gson = AppJson.gson
    private val listType = object : TypeToken<List<TownRecipientContact>>() {}.type

    fun load(context: Context, uid: String): List<TownRecipientContact> {
        val id = uid.trim()
        if (id.isEmpty()) return emptyList()
        val raw = prefs(context).getString(id, null) ?: return emptyList()
        return runCatching {
            gson.fromJson<List<TownRecipientContact>>(raw, listType).orEmpty()
                .filter { it.uid.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    /** 同 UID 先去重再置顶，避免重复添加出现两份 */
    fun append(context: Context, uid: String, contact: TownRecipientContact) {
        val id = uid.trim()
        if (id.isEmpty() || contact.uid.isBlank()) return
        val updated = (listOf(contact) + load(context, id).filterNot { it.uid == contact.uid })
            .take(MaxContacts)
        runCatching {
            prefs(context).edit().putString(id, gson.toJson(updated)).apply()
        }
    }

    fun remove(context: Context, uid: String, contactUid: String) {
        val id = uid.trim()
        val target = contactUid.trim()
        if (id.isEmpty() || target.isEmpty()) return
        val updated = load(context, id).filterNot { it.uid == target }
        runCatching {
            prefs(context).edit().putString(id, gson.toJson(updated)).apply()
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
}
