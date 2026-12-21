package com.sennagiapp.mgaide.data.model

/** Stored in mg_auth/mg_profile and exchanged by account sync. */
data class MgUserProfile(
    val uid: String,
    val username: String,
    val avatarUrl: String?
)
