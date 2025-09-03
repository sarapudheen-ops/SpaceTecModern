package com.spacetec.vcimanager.core.domain.repository

import com.spacetec.vcimanager.core.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(email: String, password: String, name: String): Result<User>
    suspend fun logout(): Result<Unit>
    suspend fun refreshToken(): Result<String>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun getCurrentUser(): User?
    fun isLoggedIn(): Flow<Boolean>
    suspend fun updateProfile(user: User): Result<User>
    suspend fun deleteAccount(): Result<Unit>
}
