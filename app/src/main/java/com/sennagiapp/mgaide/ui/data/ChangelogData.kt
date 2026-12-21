package com.sennagiapp.mgaide.ui.data

data class ChangelogEntry(
    val version: String,
    val date: String,
    val changes: List<String>
)
val changelogData = listOf(
    ChangelogEntry(
        version = "v1.0.0",
        date = "2026-08-07",
        changes = listOf(
            "初始版本发布",
            "基础功能完善"
        )
    )
)