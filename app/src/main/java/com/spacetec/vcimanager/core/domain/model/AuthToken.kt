package com.spacetec.vcimanager.core.domain.model

import java.util.Date

data class AuthToken(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresAt: Date,
    val refreshExpiresAt: Date
)
