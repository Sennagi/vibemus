package com.sennagiapp.mgaide.data.model

import java.io.Serializable

data class MarketResourceItem(
    val title: String,
    val date: String,
    val version: String,
    val author: String,
    val workicon: String,
    val previewImages: List<String>,
    val downloadUrl: String,
    val jumplink: String,
    val source: String?,
    val morelink: String?,
    val description: String,
    val type: String,
    val tags: List<String>,
    val packname: String?
) : Serializable
