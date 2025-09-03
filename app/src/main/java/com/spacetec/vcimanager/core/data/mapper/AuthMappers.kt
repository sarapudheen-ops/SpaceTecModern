package com.spacetec.vcimanager.core.data.mapper

import com.spacetec.vcimanager.core.data.local.entities.UserEntity
import com.spacetec.vcimanager.core.data.network.model.LoginResponse
import com.spacetec.vcimanager.core.data.network.model.RefreshTokenResponse
import com.spacetec.vcimanager.core.data.network.model.UserResponse
import com.spacetec.vcimanager.core.domain.model.AuthToken
import com.spacetec.vcimanager.core.domain.model.User
import com.spacetec.vcimanager.core.domain.model.UserRole
import java.util.Date

/**
 * Extension functions for mapping between network models and domain models
 */

fun LoginResponse.toDomainModels(): Pair<User, AuthToken> {
    val user = user.toDomain()
    val authToken = AuthToken(
        accessToken = accessToken,
        refreshToken = refreshToken,
        tokenType = tokenType,
        expiresAt = Date(System.currentTimeMillis() + (expiresIn * 1000)),
        refreshExpiresAt = Date(System.currentTimeMillis() + (expiresIn * 1000 * 2)) // Assuming refresh token expires in double time
    )
    return Pair(user, authToken)
}

fun RefreshTokenResponse.toDomain(): AuthToken {
    return AuthToken(
        accessToken = accessToken,
        refreshToken = "", // Refresh token response doesn't include new refresh token
        tokenType = tokenType,
        expiresAt = Date(System.currentTimeMillis() + (expiresIn * 1000)),
        refreshExpiresAt = Date(System.currentTimeMillis() + (expiresIn * 1000 * 2)) // Assuming refresh token expires in double time
    )
}

fun UserResponse.toDomain(): User {
    return User(
        id = id,
        email = email,
        name = "$firstName $lastName",
        role = UserRole.valueOf(role.uppercase()),
        profilePictureUrl = profileImageUrl,
        phoneNumber = null,
        isActive = isActive,
        createdAt = Date(), // TODO: Parse from createdAt string
        updatedAt = Date(), // TODO: Parse from updatedAt string
        lastLoginAt = null
    )
}

fun User.toEntity(): UserEntity {
    return UserEntity(
        id = id,
        username = email.substringBefore('@'), // Generate username from email
        email = email,
        role = role.name,
        isActive = isActive,
        isCurrentUser = true, // Assuming this is for the current user
        lastLogin = lastLoginAt,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun UserEntity.toDomain(): User {
    return User(
        id = id,
        email = email,
        name = username, // Use username as name for now
        role = UserRole.valueOf(role),
        profilePictureUrl = null,
        phoneNumber = null,
        isActive = isActive,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastLoginAt = lastLogin
    )
}
