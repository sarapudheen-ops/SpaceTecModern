package com.spacetec.vcimanager.core.domain.model

import java.util.Date

data class User(
    val id: String,
    val email: String,
    val name: String,
    val role: UserRole,
    val profilePictureUrl: String? = null,
    val phoneNumber: String? = null,
    val isActive: Boolean = true,
    val createdAt: Date,
    val updatedAt: Date,
    val lastLoginAt: Date? = null
)

enum class UserRole {
    ADMIN,
    OPERATOR,
    VIEWER
}
