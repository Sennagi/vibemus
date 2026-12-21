package com.sennagiapp.mgaide.viewmodel.account

import com.google.gson.JsonElement

internal fun mgFindUid(root: JsonElement?): String? {
    val preferredKeys = listOf("uid", "userId", "user_id", "userid", "id")

    fun tryString(v: JsonElement?): String? {
        if (v == null || v.isJsonNull) return null
        return when {
            v.isJsonPrimitive -> {
                val p = v.asJsonPrimitive
                when {
                    p.isNumber -> p.asLong.toString()
                    p.isString -> p.asString.trim().takeIf { it.isNotEmpty() }
                    else -> null
                }
            }
            else -> null
        }
    }

    val visited = java.util.IdentityHashMap<Any, Boolean>()

    fun walk(node: JsonElement?, depth: Int): String? {
        if (node == null || node.isJsonNull) return null
        if (depth > 7) return null

        if (node.isJsonObject) {
            val obj = node.asJsonObject
            if (visited.put(obj, true) != null) return null

            for (k in preferredKeys) {
                tryString(obj.get(k))?.let { return it }
            }
            for ((_, v) in obj.entrySet()) {
                walk(v, depth + 1)?.let { return it }
            }
            return null
        }

        if (node.isJsonArray) {
            val arr = node.asJsonArray
            if (visited.put(arr, true) != null) return null
            for (it in arr) {
                walk(it, depth + 1)?.let { return it }
            }
            return null
        }

        return null
    }

    return walk(root, 0)
}

internal fun mgFindFirstString(root: JsonElement?, keys: Set<String>): String? {
    fun tryString(v: JsonElement?): String? {
        if (v == null || v.isJsonNull) return null
        if (!v.isJsonPrimitive) return null
        val p = v.asJsonPrimitive
        if (!p.isString) return null
        return p.asString.trim().takeIf { it.isNotEmpty() }
    }

    val visited = java.util.IdentityHashMap<Any, Boolean>()

    fun walk(node: JsonElement?, depth: Int): String? {
        if (node == null || node.isJsonNull) return null
        if (depth > 7) return null

        if (node.isJsonObject) {
            val obj = node.asJsonObject
            if (visited.put(obj, true) != null) return null

            for (k in keys) {
                tryString(obj.get(k))?.let { return it }
            }
            for ((_, v) in obj.entrySet()) {
                walk(v, depth + 1)?.let { return it }
            }
            return null
        }

        if (node.isJsonArray) {
            val arr = node.asJsonArray
            if (visited.put(arr, true) != null) return null
            for (it in arr) {
                walk(it, depth + 1)?.let { return it }
            }
            return null
        }

        return null
    }

    return walk(root, 0)
}

internal fun mgNormalizeAvatarUrl(raw: String?): String? {
    val v = raw?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
    if (v.startsWith("http://", true) || v.startsWith("https://", true)) return v
    return "https://2550505.com" + (if (v.startsWith("/")) v else "/$v")
}
