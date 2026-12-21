package com.sennagiapp.mgaide.data.model

import android.content.Context
import android.os.Build
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.Serializable
import com.sennagiapp.mgaide.data.local.AppJson

data class DishItem(
    val name: String,
    val category: String,
    val imageUrl: String,
    val kind: String?,
    val starRating: Int?,
    val images: List<String> = emptyList(),
    val intro: String = "",
    val businessHours: String = "",
    val address: String = "",
    val prices: List<PriceItem> = emptyList(),
    val phones: List<String> = emptyList(),
    val navLinks: List<NavLink> = emptyList(),
    val reviews: List<String> = emptyList(),
    val nearbyShops: List<DishItem> = emptyList(),
    val shopId: String = "",
    /**
     * 店名里携带的状态标签（2026-10-30）：空 = 正常营业；
     * "关闭" = 店名带 [关闭]（灰显 + 封面黑白，仍可点进详情）；
     * "原店已关" = 店名带 [原店已关]（同上，且详情页地址下方多一行强调色小字 *原店已关）。
     * 标签只作信号，不会出现在任何展示标题里（解析时已从 name 剥离）。
     * 用可空类型：旧存档/旧书签里的 itemJson 没有这个字段，Gson 会塞 null。
     */
    val closedTag: String? = ""
) : Serializable

data class PriceItem(
    val name: String,
    val price: String
) : Serializable

data class NavLink(
    val amap: String,
    val baidu: String
) : Serializable

data class SnackItem(
    val name: String,
    val imageUrl: String,
    val posterUrl: String = "",
    val intro: String = "",
    val reviews: List<String> = emptyList(),
    val shops: List<DishItem> = emptyList(),
    val mgShops: List<DishItem> = emptyList()
) : Serializable

data class XiamenMarkedStore(
    val shopId: String = "",
    val favorite: Boolean = false,
    val checkedIn: Boolean = false,
    val updatedAt: Long = 0L
) : Serializable

data class XiamenMarkDelete(
    val key: String,
    val deletedAt: Long
) : Serializable

object XiamenMarksStore {
    private const val FileName = "xiamen_marks.json"
    private const val DeletesFileName = "xiamen_marks_deleted.json"
    private val gson = AppJson.gson
    private val deletesType = object : TypeToken<List<XiamenMarkDelete>>() {}.type
    private val legacyType = object : TypeToken<List<LegacyXiamenMarkedStore>>() {}.type

    private data class LegacyXiamenMarkedStore(
        val key: String = "",
        val item: DishItem? = null,
        val favorite: Boolean = false,
        val checkedIn: Boolean = false,
        val updatedAt: Long = 0L
    )

    fun stableKey(item: DishItem): String {
        val n = item.name.trim()
        val a = item.address.trim()
        return if (a.isBlank()) n else "$n|$a"
    }

    fun markKeyFromStoreName(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace("（", "(")
            .replace("）", ")")
            .replace(Regex("\\s+"), "")
            .replace(Regex("[·•・]"), "")
    }

    private fun storeNameFromLegacyKey(key: String): String {
        return key.trim().split('|', limit = 2).firstOrNull()?.trim().orEmpty()
    }

    fun load(context: Context): List<XiamenMarkedStore> {
        val file = File(context.filesDir, FileName)
        if (!file.exists()) return emptyList()
        val json = runCatching { file.readText() }.getOrNull().orEmpty()
        if (json.isBlank()) return emptyList()
        fun boolOrFalse(obj: JsonObject, key: String): Boolean {
            val el = obj.get(key) ?: return false
            if (!el.isJsonPrimitive) return false
            val p = el.asJsonPrimitive
            return when {
                p.isBoolean -> p.asBoolean
                p.isString -> p.asString.trim().equals("true", ignoreCase = true)
                else -> false
            }
        }
        fun longOrZero(obj: JsonObject, key: String): Long {
            val el = obj.get(key) ?: return 0L
            if (!el.isJsonPrimitive) return 0L
            val p = el.asJsonPrimitive
            return when {
                p.isNumber -> runCatching { p.asLong }.getOrNull() ?: 0L
                p.isString -> p.asString.trim().toLongOrNull() ?: 0L
                else -> 0L
            }
        }
        fun stringOrBlank(obj: JsonObject, key: String): String {
            val el = obj.get(key) ?: return ""
            if (!el.isJsonPrimitive) return ""
            val s = el.asString?.trim().orEmpty()
            return s
        }
        fun shopIdFromJsonObject(obj: JsonObject): String {
            val direct = stringOrBlank(obj, "shopId").ifBlank { stringOrBlank(obj, "shopid") }.ifBlank { stringOrBlank(obj, "id") }
            if (direct.isNotBlank()) return direct
            val legacyKey = stringOrBlank(obj, "key")
            if (legacyKey.isNotBlank()) return legacyKey
            val legacyName = stringOrBlank(obj, "storeName")
            if (legacyName.isNotBlank()) return markKeyFromStoreName(legacyName)
            return ""
        }
        fun parseArray(arr: JsonArray): List<XiamenMarkedStore> {
            return arr.mapNotNull { el ->
                val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val shopId = shopIdFromJsonObject(obj).trim()
                if (shopId.isBlank()) return@mapNotNull null
                XiamenMarkedStore(
                    shopId = shopId,
                    favorite = boolOrFalse(obj, "favorite"),
                    checkedIn = boolOrFalse(obj, "checkedIn"),
                    updatedAt = longOrZero(obj, "updatedAt")
                )
            }
                .distinctBy { it.shopId }
                .sortedByDescending { it.updatedAt }
        }
        val rootEl = runCatching { JsonParser().parse(json.trim()) }.getOrNull()
        val normalized = rootEl
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.let(::parseArray)
            .orEmpty()
        if (normalized.isNotEmpty()) return normalized

        val legacy = runCatching { gson.fromJson<List<LegacyXiamenMarkedStore>>(json, legacyType) }.getOrNull().orEmpty()
        return legacy
            .asSequence()
            .map { raw ->
                val name = raw.item?.name?.trim().orEmpty().ifBlank { storeNameFromLegacyKey(raw.key) }
                val shopId = markKeyFromStoreName(name)
                if (shopId.isBlank()) return@map null
                XiamenMarkedStore(
                    shopId = shopId,
                    favorite = raw.favorite,
                    checkedIn = raw.checkedIn,
                    updatedAt = raw.updatedAt
                )
            }
            .filterNotNull()
            .distinctBy { it.shopId }
            .sortedByDescending { it.updatedAt }
            .toList()
    }

    fun save(context: Context, list: List<XiamenMarkedStore>, updatedAt: Long? = null) {
        val file = File(context.filesDir, FileName)
        val json = runCatching { gson.toJson(list) }.getOrElse { "[]" }
        val dir = file.parentFile ?: return
        val tmp = File(dir, "${file.name}.tmp")
        val bak = File(dir, "${file.name}.bak")
        runCatching { tmp.writeText(json) }
        runCatching { if (bak.exists()) bak.delete() }
        if (file.exists()) {
            runCatching { file.renameTo(bak) }
        }
        if (!tmp.renameTo(file)) {
            if (bak.exists() && !file.exists()) {
                runCatching { bak.renameTo(file) }
            }
            runCatching { file.writeText(json) }
        }
        val t = updatedAt
            ?: list.maxOfOrNull { it.updatedAt }?.takeIf { it > 0L }
            ?: System.currentTimeMillis()
        if (t > 0L) {
            runCatching { file.setLastModified(t) }
            runCatching { bak.setLastModified(t) }
        }
    }

    fun updatedAtOrZero(context: Context): Long = File(context.filesDir, FileName).lastModified()

    internal fun setPrimaryUpdatedAt(context: Context, updatedAt: Long) {
        File(context.filesDir, FileName).setLastModified(updatedAt)
    }

    internal fun removeMarksFile(context: Context) {
        runCatching { File(context.filesDir, FileName).delete() }
    }

    fun deletesUpdatedAtOrZero(context: Context): Long {
        val file = File(context.filesDir, DeletesFileName)
        return file.takeIf { it.exists() }?.lastModified() ?: 0L
    }

    fun loadDeletes(context: Context): List<XiamenMarkDelete> {
        val file = File(context.filesDir, DeletesFileName)
        if (!file.exists()) return emptyList()
        val json = runCatching { file.readText() }.getOrNull().orEmpty()
        if (json.isBlank()) return emptyList()
        return runCatching { gson.fromJson<List<XiamenMarkDelete>>(json, deletesType) }
            .getOrNull()
            .orEmpty()
            .asSequence()
            .filter { it.key.isNotBlank() && it.deletedAt > 0L }
            .groupBy { it.key }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.deletedAt } }
            .sortedByDescending { it.deletedAt }
            .take(1200)
            .toList()
    }

    fun saveDeletes(context: Context, list: List<XiamenMarkDelete>, updatedAt: Long? = null) {
        val file = File(context.filesDir, DeletesFileName)
        val json = runCatching { gson.toJson(list) }.getOrElse { "[]" }
        val dir = file.parentFile ?: return
        val tmp = File(dir, "${file.name}.tmp")
        val bak = File(dir, "${file.name}.bak")
        runCatching { tmp.writeText(json) }
        runCatching { if (bak.exists()) bak.delete() }
        if (file.exists()) {
            runCatching { file.renameTo(bak) }
        }
        if (!tmp.renameTo(file)) {
            if (bak.exists() && !file.exists()) {
                runCatching { bak.renameTo(file) }
            }
            runCatching { file.writeText(json) }
        }
        val t = updatedAt ?: return
        if (t > 0L) {
            runCatching { file.setLastModified(t) }
            runCatching { bak.setLastModified(t) }
        }
    }

    fun mergeDeletes(local: List<XiamenMarkDelete>, remote: List<XiamenMarkDelete>): List<XiamenMarkDelete> {
        return (local + remote)
            .asSequence()
            .filter { it.key.isNotBlank() && it.deletedAt > 0L }
            .groupBy { it.key }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.deletedAt } }
            .sortedByDescending { it.deletedAt }
            .take(1200)
            .toList()
    }

    fun applyDeletes(list: List<XiamenMarkedStore>, deletes: List<XiamenMarkDelete>): List<XiamenMarkedStore> {
        if (list.isEmpty() || deletes.isEmpty()) return list
        val deletedAtByKey = deletes.associate { it.key to it.deletedAt }
        return list.filter { marked ->
            val t = deletedAtByKey[marked.shopId] ?: return@filter true
            marked.updatedAt > t
        }
    }

    private fun recordDelete(context: Context, key: String, deletedAt: Long) {
        val current = loadDeletes(context)
        val merged = mergeDeletes(current, listOf(XiamenMarkDelete(key = key, deletedAt = deletedAt)))
        saveDeletes(context, merged, updatedAt = deletedAt)
    }

    private fun clearDelete(context: Context, key: String, updatedAt: Long) {
        val current = loadDeletes(context)
        if (current.none { it.key == key }) return
        val next = current.filterNot { it.key == key }
        saveDeletes(context, next, updatedAt = updatedAt)
    }

    fun update(
        context: Context,
        item: DishItem,
        favorite: Boolean? = null,
        checkedIn: Boolean? = null
    ): List<XiamenMarkedStore> {
        val list = load(context).toMutableList()
        val shopId = item.shopId.trim()
        if (shopId.isBlank()) return list.sortedByDescending { it.updatedAt }
        val idx = list.indexOfFirst { it.shopId == shopId }
        val current = if (idx >= 0) list[idx] else null
        val nextFavorite = favorite ?: current?.favorite ?: false
        val nextCheckedIn = checkedIn ?: current?.checkedIn ?: false
        val nextUpdatedAt = System.currentTimeMillis()
        if (!nextFavorite && !nextCheckedIn) {
            if (idx >= 0) list.removeAt(idx)
            recordDelete(context, key = shopId, deletedAt = nextUpdatedAt)
            save(context, list.sortedByDescending { it.updatedAt }, updatedAt = nextUpdatedAt)
            return list.sortedByDescending { it.updatedAt }
        }
        clearDelete(context, key = shopId, updatedAt = nextUpdatedAt)
        val next = XiamenMarkedStore(
            shopId = shopId,
            favorite = nextFavorite,
            checkedIn = nextCheckedIn,
            updatedAt = nextUpdatedAt
        )
        if (idx >= 0) list[idx] = next else list.add(next)
        val normalized = list.distinctBy { it.shopId }.sortedByDescending { it.updatedAt }
        save(context, normalized, updatedAt = nextUpdatedAt)
        return normalized
    }
}

object XiamenNavPreferenceStore {
    fun get(context: Context): Int = NavPreferenceStore.get(context)

    fun set(context: Context, index: Int) = NavPreferenceStore.set(context, index)
}

object NavPreferenceStore {
    private const val PrefsName = "nav_preference"
    private const val KeyIndex = "nav_pref_index"

    private const val LegacyPrefsName = "xiamen_nav_preference"

    fun get(context: Context): Int {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        if (!prefs.contains(KeyIndex)) {
            val legacy = context.getSharedPreferences(LegacyPrefsName, Context.MODE_PRIVATE)
            if (legacy.contains(KeyIndex)) {
                val migrated = legacy.getInt(KeyIndex, 0).coerceIn(0, 2)
                prefs.edit().putInt(KeyIndex, migrated).apply()
                return migrated
            }
        }
        return prefs.getInt(KeyIndex, 0).coerceIn(0, 2)
    }

    fun set(context: Context, index: Int) {
        context
            .getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            .edit()
            .putInt(KeyIndex, index.coerceIn(0, 2))
            .apply()
    }
}

/**
 * 反馈上传通知样式设置
 * 0 = 自动检测（Android 16+ 实况通知，低于则普通通知）
 * 1 = 普通通知
 * 2 = 实况通知（仅 Android 16+）
 */
object FeedbackNotificationPreferenceStore {
    private const val PrefsName = "feedback_notification_preference"
    private const val KeyStyle = "notification_style"

    fun get(context: Context): Int {
        return context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            .getInt(KeyStyle, 0)
            .coerceIn(0, 2)
    }

    fun set(context: Context, style: Int) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            .edit()
            .putInt(KeyStyle, style.coerceIn(0, 2))
            .apply()
    }

    /**
     * 获取实际使用的通知样式（解析"自动"选项）
     */
    fun getEffectiveStyle(context: Context): Int {
        val saved = get(context)
        return if (saved == 0) {
            // 自动检测
            if (Build.VERSION.SDK_INT >= 36) 2 else 1
        } else {
            saved
        }
    }
}
