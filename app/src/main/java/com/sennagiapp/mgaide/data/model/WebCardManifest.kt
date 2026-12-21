package com.sennagiapp.mgaide.data.model

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName

data class WebCardManifest(
    @SerializedName("schemaVersion") val schemaVersion: Int = 1,
    @SerializedName("style") val style: Int? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("author") val author: String? = null,
    @SerializedName("finish") val finish: String? = null,
    @SerializedName("baseImage") val baseImage: String? = null,
    @SerializedName("layers") val layers: List<WebCardLayer?>? = null,
    @SerializedName("codes") val codes: List<WebCardCodeItem>? = null
)

data class WebCardLayer(
    @SerializedName("color") val color: String? = null,
    @SerializedName("rgb") val rgb: List<Int>? = null,
    @SerializedName("image") val image: String? = null,
    @SerializedName("craft") val craft: String? = null,
    @SerializedName("translucent") val translucent: Boolean? = null,
    @SerializedName("dim") val dim: Boolean? = null,
    @SerializedName("mainpic") val mainpic: Boolean? = null
)

data class WebCardCodeItem(
    @SerializedName("date") val date: String? = null,
    @SerializedName("code") val code: String? = null
)

fun parseWebCardManifestOrNull(rawJson: String?, gson: Gson, style: Int? = null): WebCardManifest? {
    val raw = rawJson?.trim().orEmpty()
    if (raw.isBlank()) return null
    val root: JsonElement = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return null
    return when {
        root.isJsonObject -> runCatching { gson.fromJson(root, WebCardManifest::class.java) }.getOrNull()
        root.isJsonArray -> {
            val arr = root.asJsonArray
            if (arr.size() <= 0) return null
            val candidates = arr.mapNotNull { el -> runCatching { el.asJsonObject }.getOrNull() }
            val picked = if (style != null) {
                candidates.firstOrNull { obj -> obj.get("style")?.let { runCatching { it.asInt }.getOrNull() } == style }
            } else {
                null
            } ?: candidates.firstOrNull()
            picked?.let { runCatching { gson.fromJson(it, WebCardManifest::class.java) }.getOrNull() }
        }
        else -> null
    }
}

/**
 * Extract a single manifest (and its raw JSON) by manifest id from:
 * - a manifest object
 * - an array of manifests
 * - a catalog object: { "cards": [ { "manifest": {...} } | {...}, ... ] }
 *
 * This intentionally does not depend on "style", since style may be omitted in newer schemas.
 */
fun parseWebCardManifestWithRawByIdOrNull(rawJson: String?, gson: Gson, id: String): Pair<WebCardManifest, String>? {
    val raw = rawJson?.trim().orEmpty()
    val targetId = id.trim()
    if (raw.isBlank() || targetId.isBlank()) return null

    val root: JsonElement = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return null

    fun pickFromObj(obj: com.google.gson.JsonObject): Pair<WebCardManifest, String>? {
        val mid = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
        if (mid != targetId) return null
        val oneRaw = gson.toJson(obj)
        val manifest = runCatching { gson.fromJson(obj, WebCardManifest::class.java) }.getOrNull() ?: return null
        return manifest to oneRaw
    }

    fun pickFromArray(arr: com.google.gson.JsonArray): Pair<WebCardManifest, String>? {
        for (el in arr) {
            val obj = runCatching { el.asJsonObject }.getOrNull() ?: continue
            val manifestObj = obj.get("manifest")?.let { runCatching { it.asJsonObject }.getOrNull() } ?: obj
            val picked = pickFromObj(manifestObj)
            if (picked != null) return picked
        }
        return null
    }

    return when {
        root.isJsonObject -> {
            val obj = root.asJsonObject
            // Catalog object form.
            val cards = obj.getAsJsonArray("cards")
            if (cards != null) pickFromArray(cards) else pickFromObj(obj)
        }
        root.isJsonArray -> pickFromArray(root.asJsonArray)
        else -> null
    }
}

fun craftToFinishId(craft: String?): String? {
    val v = craft?.trim().orEmpty()
    if (v.isBlank()) return null
    val lower = v.lowercase()
    if (lower == "null" || lower == "none" || lower == "nil" || lower == "undefined") return null
    return when (v) {
        "亮银" -> "silver"
        "素面镭射" -> "laser_plain"
        "细闪" -> "fine_glitter"
        "拉丝银葱" -> "brushed_silver"
        "玻璃碎闪" -> "glass_glitter"
        "全息", "镭射", "镭射膜", "幻彩" -> "holo"
        else -> lower
    }
}

fun finishIdToCraftName(finishId: String?): String? {
    val v = finishId?.trim().orEmpty()
    if (v.isBlank()) return null
    return when (v.lowercase()) {
        "silver", "silver_v1" -> "亮银"
        "laser_plain", "laser_plain_v1" -> "素面镭射"
        "fine_glitter", "fine_glitter_v1" -> "细闪"
        "brushed_silver", "brushed_silver_v1" -> "拉丝银葱"
        "glass_glitter", "glass_glitter_v1" -> "玻璃碎闪"
        "holo", "holo_v1" -> "全息"
        "glossy", "glossy_v1" -> "亮膜"
        else -> v
    }
}

fun WebCardManifest.resolvePrimaryCraftId(): String? {
    val fromFinish = finish?.trim().orEmpty()
    if (fromFinish.isNotEmpty()) return craftToFinishId(fromFinish)
    val list = layers ?: return null
    for (i in list.indices.reversed()) {
        val c = list[i]?.craft?.trim().orEmpty()
        val id = craftToFinishId(c)
        if (!id.isNullOrBlank() && id != "web") return id
    }
    return null
}

fun WebCardManifest.resolvePrimaryImageUrl(): String? {
    val layerMain = layers?.firstOrNull { it?.mainpic == true && it.image?.isNotBlank() == true }?.image?.trim()
    val layerImage = layers?.firstOrNull { it?.image?.isNotBlank() == true }?.image?.trim()
    val explicit = baseImage?.trim().takeIf { !it.isNullOrBlank() }
    return layerMain ?: layerImage ?: explicit
}
