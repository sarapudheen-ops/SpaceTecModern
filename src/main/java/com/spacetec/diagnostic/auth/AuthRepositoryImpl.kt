package com.spacetec.diagnostic.auth

import com.spacetec.diagnostic.api.AuthApi
import com.spacetec.diagnostic.data.UserDao
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val userDao: UserDao,
    private val preferencesManager: PreferencesManager
) : AuthRepository {

    override suspend fun registerUser(registerRequest: RegisterRequest): Result<User> {
        return try {
            val response = authApi.registerUser(registerRequest)
            if (response.isSuccessful) {
                response.body()?.let { user ->
                    userDao.insert(user)
                    Result.Success(user)
                } ?: Result.Error("Registration failed: Empty response")
            } else {
                Result.Error("Registration failed: ${response.message()}")
            }
        } catch (e: Exception) {
            Result.Error("Registration failed: ${e.message}")
        }
    }

    override suspend fun loginUser(loginRequest: LoginRequest): Result<User> {
        return try {
            val response = authApi.loginUser(loginRequest)
            if (response.isSuccessful) {
                response.body()?.let { user ->
                    userDao.insert(user)
                    Result.Success(user)
                } ?: Result.Error("Login failed: Empty response")
            } else {
                Result.Error("Login failed: ${response.message()}")
            }
        } catch (e: Exception) {
            Result.Error("Login failed: ${e.message}")
        }
    }

    // Additional methods such as logout, etc.
}

