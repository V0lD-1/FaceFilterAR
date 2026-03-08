package com.app.facefitar.data.model

data class User(
    val uid: String,
    val email: String?,
    val displayName: String? = null
)
