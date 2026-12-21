package com.sennagiapp.mgaide.data.model

import kotlinx.serialization.Serializable

@Serializable
data class IdentityCard(
    val id: String,
    val name: String,
    val avatar: String, // Url or Base64 or Resource ID string
    val signature: String,
    val exchangeDate: Long,
    val cardStyle: Int? = null,
    val backgroundGradient: List<String>? = null,
    val backgroundImageUrl: String? = null,
    val message: String? = null,
    val residence: String? = null,
    val exchangeCity: String? = null,
    val exchangeLatitude: Double? = null,
    val exchangeLongitude: Double? = null,
    val webCardId: String? = null, // 用于标识具体的 Web 卡面
    val dbId: Long = 0, // 数据库主键，用于更新记录
    // 交换发生时「我给对方看的名片」快照（JSON）：对方导入我导出的数据包时，
    // 对方列表里应显示我的名片而不是对方自己的名片 —— 当时没记录就只能退"我当前在用的卡面"。
    val myCardJson: String? = null
)
