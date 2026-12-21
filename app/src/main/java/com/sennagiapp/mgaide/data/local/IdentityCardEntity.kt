package com.sennagiapp.mgaide.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sennagiapp.mgaide.data.model.IdentityCard

@Entity(
    tableName = "exchanged_cards",
    indices = [
        Index(value = ["card_id", "exchange_date"], unique = true)
    ]
)
data class IdentityCardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "card_id")
    val cardId: String,

    val name: String,

    val avatar: String,

    val signature: String,

    @ColumnInfo(name = "exchange_date")
    val exchangeDate: Long,

    @ColumnInfo(name = "card_style")
    val cardStyle: Int? = null,

    @ColumnInfo(name = "background_gradient")
    val backgroundGradient: String? = null,

    @ColumnInfo(name = "background_image_url")
    val backgroundImageUrl: String? = null,

    val message: String? = null,

    val residence: String? = null,

    @ColumnInfo(name = "exchange_city")
    val exchangeCity: String? = null,

    @ColumnInfo(name = "exchange_latitude")
    val exchangeLatitude: Double? = null,

    @ColumnInfo(name = "exchange_longitude")
    val exchangeLongitude: Double? = null,

    @ColumnInfo(name = "web_card_id")
    val webCardId: String? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    /** 交换发生时「我给对方看的名片」快照（JSON），见 [com.sennagiapp.mgaide.data.model.IdentityCard.myCardJson] */
    @ColumnInfo(name = "my_card_json")
    val myCardJson: String? = null
)

/**
 * 历史遗留的「未留言」占位文案。
 *
 * 早期名片背面在未留言时直接显示这句兜底文案，而它同时被当作真实留言参与了名片交换：
 * 传输层 `cardToJson` 会用 `.take(10)` 截断留言，于是这句 14 字的兜底被截成
 * 「这只毛怪很懒，没有给」存进了接收方的交换记录里，且因为是非空字符串，
 * 背面的 `ifBlank` 兜底再也不会触发，导致旧文案以「真实留言」的形式长期残留。
 *
 * 这里在读取时统一清洗成 null（等价于未留言），由 UI 侧统一渲染「未留言」。
 */
private val legacyBlankMessageMarkers = listOf(
    "这只毛怪很懒，没有给你留言呢",
    "这只毛怪很懒，没有给",
    // 电脑端旧版交换时的占位文案（写进 signature 随交换跨端传播，入库成"真实留言"）
    "来自毛怪助手的交换",
    // 传输层 .take(10) 截断过的变体
    "来自毛怪助手的交"
)

internal fun sanitizeExchangedCardMessage(raw: String?): String? {
    val trimmed = raw?.trim() ?: return null
    if (trimmed.isEmpty()) return null
    if (legacyBlankMessageMarkers.any { it == trimmed }) return null
    return trimmed
}

fun IdentityCardEntity.toModel(): IdentityCard = IdentityCard(
    id = cardId,
    name = name,
    avatar = avatar,
    // signature 同样清洗：PC 端把留言写在 signature 里，旧占位文案会从这里漏出来
    //（展示口径是 message 优先、为空回落 signature）
    signature = sanitizeExchangedCardMessage(signature).orEmpty(),
    exchangeDate = exchangeDate,
    cardStyle = cardStyle,
    backgroundGradient = backgroundGradient?.split(",")?.filter { it.isNotBlank() },
    backgroundImageUrl = backgroundImageUrl,
    message = sanitizeExchangedCardMessage(message),
    residence = residence,
    exchangeCity = exchangeCity,
    exchangeLatitude = exchangeLatitude,
    exchangeLongitude = exchangeLongitude,
    webCardId = webCardId,
    dbId = id,
    myCardJson = myCardJson
)

fun IdentityCard.toEntity(): IdentityCardEntity = IdentityCardEntity(
    id = dbId,
    cardId = id,
    name = name,
    avatar = avatar,
    signature = sanitizeExchangedCardMessage(signature).orEmpty(),
    exchangeDate = exchangeDate,
    cardStyle = cardStyle,
    backgroundGradient = backgroundGradient?.joinToString(","),
    backgroundImageUrl = backgroundImageUrl,
    // 同样清洗，避免旧占位文案被再次写回库
    message = sanitizeExchangedCardMessage(message),
    residence = residence,
    exchangeCity = exchangeCity,
    exchangeLatitude = exchangeLatitude,
    exchangeLongitude = exchangeLongitude,
    webCardId = webCardId,
    myCardJson = myCardJson
)
