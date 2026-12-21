package com.sennagiapp.mgaide.data.network

import com.sennagiapp.mgaide.data.model.MarketResourceItem
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.QqGroupItem
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import java.util.Locale

interface ApiService {
    @GET("2026/01/28/NKsF18iX_MarketResources.json")
    suspend fun getMarketResources(): List<MarketResourceItem>

    @GET("2025/11/01/wOOe3Tip_Quku.json")
    suspend fun getMusicList(): List<MusicItem>

    @GET("2025/11/18/usoAfCjR_mus%20live.json")
    suspend fun getLiveList(): List<MusicItem>

    @GET("2025/11/18/kZOaJxZX_mus%20zb.json")
    suspend fun getSliceList(): List<MusicItem>

    @GET("2025/11/18/fB6dFqRM_mus%20sc.json")
    suspend fun getMaterialList(): List<MusicItem>

    @GET("2026/01/15/Vq8KhXmd_QQGroup.json")
    suspend fun getQqGroupList(): List<QqGroupItem>

    @GET("2026/01/31/KmkeJOVK_trpic.json")
    suspend fun getWallpaperCollection(): List<CloudWallpaperItem>

    @GET("2025/08/12/E2pmmfYq_donations.json")
    suspend fun getDonations(): DonationResponse
}

data class CloudWallpaperItem(
    @SerializedName("pid") val pid: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("author") val author: String? = null,
    @SerializedName("tag") val tag: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("sourcelink") val sourcelink: String? = null,
    @SerializedName("preview_link") val previewLink: String? = null,
    @SerializedName("link") val link: JsonElement? = null,
    @SerializedName("date") val date: String? = null
)

fun CloudWallpaperItem.linkList(): List<String> {
    val element = link ?: return emptyList()
    return when {
        element.isJsonArray -> element.asJsonArray.mapNotNull { it.asStringOrNull() }.filter { it.isNotBlank() }
        element.isJsonPrimitive -> listOfNotNull(element.asStringOrNull()).filter { it.isNotBlank() }
        else -> emptyList()
    }
}

fun CloudWallpaperItem.primaryLink(): String? = linkList().firstOrNull()

private fun JsonElement.asStringOrNull(): String? {
    if (!isJsonPrimitive) return null
    val p = asJsonPrimitive
    if (!p.isString) return null
    return p.asString
}

data class DonationResponse(
    @SerializedName("donations") val donations: Map<String, Map<String, List<DonationEntry>>> = emptyMap()
)

data class DonationEntry(
    @SerializedName("name") val name: String = "",
    @SerializedName("amount") val amount: Any? = 0.0,  // 支持 Double, Int, String 或 null
    @SerializedName("type") val type: String = "金钱",  // 金钱 或 实物
    @SerializedName("giftName") val giftName: String? = null
) {
    fun getAmountAsDouble(): Double {
        return when (amount) {
            is Double -> amount
            is Int -> amount.toDouble()
            is String -> {
                // 处理可能的 "null" 字符串或其他非数字值
                try {
                    if (amount == "null" || amount.isBlank()) 0.0 else amount.toDouble()
                } catch (e: NumberFormatException) {
                    0.0
                }
            }
            is Long -> amount.toDouble()
            null -> 0.0
            else -> {
                try {
                    amount.toString().toDouble()
                } catch (e: Exception) {
                    0.0
                }
            }
        }
    }

    fun isMoneyType(): Boolean = type == "金钱"
    
    fun getRightDisplayText(): String = when {
        isMoneyType() -> String.format(Locale.US, "%.2f 元", getAmountAsDouble())
        !giftName.isNullOrBlank() -> giftName
        else -> ""
    }
}
