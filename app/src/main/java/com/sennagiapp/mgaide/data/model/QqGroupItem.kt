package com.sennagiapp.mgaide.data.model

import com.google.gson.annotations.SerializedName

data class QqGroupItem(
    @SerializedName("群名") val name: String? = null,
    @SerializedName("分类") val category: String? = null,
    @SerializedName("群链接") val groupLink: String? = null,
    @SerializedName("群头像图片链接") val avatarUrl: String? = null,
    @SerializedName("置顶序号") val pinOrder: Int? = null,
    @SerializedName("上架序号") val shelfOrder: Int? = null,
    @SerializedName("群简介") val description: String? = null,
    @SerializedName("tag") val tags: List<String>? = null
) {
    fun cleanedName(): String = name?.trim().orEmpty()

    fun cleanedCategory(): String = category?.trim().orEmpty()

    fun cleanedDescription(): String = description?.trim().orEmpty()

    fun cleanedTags(): List<String> = tags.orEmpty().map { it.trim() }.filter { it.isNotBlank() }

    fun cleanedAvatarUrl(): String? {
        fun extractGroupId(text: String?): String? {
            val raw = text?.trim().orEmpty()
            if (raw.isEmpty()) return null

            val fromQuery = runCatching {
                val uri = android.net.Uri.parse(raw)
                val preferredKeys = listOf("gc", "groupuin", "groupId", "gid", "group_id", "group")
                for (k in preferredKeys) {
                    val v = uri.getQueryParameter(k)?.trim()
                    if (!v.isNullOrBlank() && v.all { it.isDigit() }) return@runCatching v
                }
                null
            }.getOrNull()
            if (!fromQuery.isNullOrBlank()) return fromQuery

            val digits = Regex("\\b\\d{5,12}\\b").find(raw)?.value
            return digits
        }

        fun buildGroupAvatarUrl(groupId: String): String {
            val id = groupId.trim()
            return "https://p.qlogo.cn/gh/$id/$id/100"
        }

        val groupId = extractGroupId(groupLink) ?: extractGroupId(description) ?: extractGroupId(avatarUrl)
        return groupId?.let { buildGroupAvatarUrl(it) }
    }

    fun cleanedGroupLink(): String? {
        val raw = groupLink?.replace("`", "")?.trim()
        return raw?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
    }
}
