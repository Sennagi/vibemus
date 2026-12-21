package com.sennagiapp.mgaide.data.xiamen

import android.content.Context
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.model.XiamenMarksStore

private fun normalizeAddress(raw: String): String {
    return raw.trim()
        .lowercase()
        .replace("（", "(")
        .replace("）", ")")
        .replace(Regex("\\s+"), "")
        .replace("号", "")
}

internal data class XiamenStoreIndex(
    val byNameKey: Map<String, String>,
    val byNameAddressKey: Map<String, String>
)

internal fun buildXiamenStoreIndex(stores: List<DishItem>): XiamenStoreIndex {
    val byNameKey = stores
        .asSequence()
        .mapNotNull { item ->
            val id = item.shopId.trim()
            val key = XiamenMarksStore.markKeyFromStoreName(item.name)
            if (id.isBlank() || key.isBlank()) null else key to id
        }
        .distinctBy { it.first }
        .toMap()
    val byNameAddressKey = stores
        .asSequence()
        .mapNotNull { item ->
            val id = item.shopId.trim()
            val nameKey = XiamenMarksStore.markKeyFromStoreName(item.name)
            val addressKey = normalizeAddress(item.address)
            if (id.isBlank() || nameKey.isBlank() || addressKey.isBlank()) null
            else "$nameKey|$addressKey" to id
        }
        .distinctBy { it.first }
        .toMap()
    return XiamenStoreIndex(byNameKey = byNameKey, byNameAddressKey = byNameAddressKey)
}

internal fun XiamenStoreIndex.resolveDish(item: DishItem): String? {
    val direct = item.shopId.trim()
    if (direct.isNotBlank()) return direct
    val nameKey = XiamenMarksStore.markKeyFromStoreName(item.name)
    val addressKey = normalizeAddress(item.address)
    val nameAddressKey = if (nameKey.isBlank() || addressKey.isBlank()) "" else "$nameKey|$addressKey"
    val resolvedByAddress = if (nameAddressKey.isBlank()) null else byNameAddressKey[nameAddressKey]
    if (!resolvedByAddress.isNullOrBlank()) return resolvedByAddress
    return byNameKey[nameKey]
}

internal fun XiamenStoreIndex.resolveLegacyKey(rawKey: String): String {
    val raw = rawKey.trim()
    if (raw.isBlank()) return ""
    val direct = byNameAddressKey[raw] ?: byNameKey[raw]
    if (!direct.isNullOrBlank()) return direct

    val parts = raw.split('|', limit = 2)
    val name = parts.first().trim()
    if (name.isNotBlank()) {
        val nameKey = XiamenMarksStore.markKeyFromStoreName(name)
        val byName = byNameKey[nameKey]
        if (!byName.isNullOrBlank()) return byName

        val address = parts.getOrNull(1)?.trim().orEmpty()
        if (address.isNotBlank()) {
            val nameAddressKey = "${XiamenMarksStore.markKeyFromStoreName(name)}|${normalizeAddress(address)}"
            val byNameAddress = byNameAddressKey[nameAddressKey]
            if (!byNameAddress.isNullOrBlank()) return byNameAddress
        }
    }

    val normalizedNameKey = XiamenMarksStore.markKeyFromStoreName(raw)
    val normalizedByName = byNameKey[normalizedNameKey]
    if (!normalizedByName.isNullOrBlank()) return normalizedByName

    if (parts.size == 2) {
        val nameAddressKey = "${XiamenMarksStore.markKeyFromStoreName(parts[0])}|${normalizeAddress(parts[1])}"
        val normalizedByNameAddress = byNameAddressKey[nameAddressKey]
        if (!normalizedByNameAddress.isNullOrBlank()) return normalizedByNameAddress
    }

    return raw
}

internal fun XiamenStoreIndex.normalizeIds(list: List<String>): List<String> {
    return list.asSequence()
        .map { resolveLegacyKey(it).trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()
}

internal fun XiamenStoreIndex.normalizeMarks(list: List<XiamenMarkedStore>): List<XiamenMarkedStore> {
    return list.asSequence()
        .mapNotNull { marked ->
            val raw = marked.shopId.trim()
            if (raw.isBlank()) return@mapNotNull null
            val resolved = resolveLegacyKey(raw)
            if (resolved == raw) marked else marked.copy(shopId = resolved)
        }
        .distinctBy { it.shopId }
        .sortedByDescending { it.updatedAt }
        .toList()
}

internal fun XiamenStoreIndex.normalizeDeletes(list: List<XiamenMarkDelete>): List<XiamenMarkDelete> {
    val mapped = list.mapNotNull { del ->
        val raw = del.key.trim()
        if (raw.isBlank()) null
        else XiamenMarkDelete(key = resolveLegacyKey(raw), deletedAt = del.deletedAt)
    }
    return XiamenMarksStore.mergeDeletes(emptyList(), mapped)
}

private const val INDEX_KEY = "store_id_index_json"

internal fun XiamenStoreIndex.cache(context: Context) {
    if (byNameKey.isEmpty() && byNameAddressKey.isEmpty()) return
    val json = AppJson.gson.toJson(mapOf("byNameKey" to byNameKey, "byNameAddressKey" to byNameAddressKey))
    context.getSharedPreferences(PrefsFiles.XiamenProgress, Context.MODE_PRIVATE).edit().putString(INDEX_KEY, json).apply()
}

internal fun cachedXiamenStoreIndex(context: Context): XiamenStoreIndex? {
    val prefs = context.getSharedPreferences(PrefsFiles.XiamenProgress, Context.MODE_PRIVATE)
    val raw = prefs.getString(INDEX_KEY, null)?.trim().orEmpty()
    if (raw.isBlank()) return null
    return decodeXiamenStoreIndex(raw)
}

internal fun decodeXiamenStoreIndex(raw: String): XiamenStoreIndex? {
    val el = runCatching { JsonParser.parseString(raw) }.getOrNull() ?: return null
    val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return null
    fun parseMap(key: String): Map<String, String> {
        val mObj = obj.get(key)?.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyMap()
        return mObj.entrySet()
            .mapNotNull { e ->
                val v = e.value?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                if (e.key.isBlank() || v.isBlank()) null else e.key to v
            }
            .toMap()
    }
    val byNameKey = parseMap("byNameKey")
    val byNameAddressKey = parseMap("byNameAddressKey")
    if (byNameKey.isEmpty() && byNameAddressKey.isEmpty()) return null
    return XiamenStoreIndex(byNameKey = byNameKey, byNameAddressKey = byNameAddressKey)
}
