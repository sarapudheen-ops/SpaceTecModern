package com.spacetec.vcimanager.core.data.network.api

import com.spacetec.vcimanager.core.data.network.model.LoginRequest
import com.spacetec.vcimanager.core.data.network.model.LoginResponse
import com.spacetec.vcimanager.core.data.network.model.RefreshTokenRequest
import com.spacetec.vcimanager.core.data.network.model.RefreshTokenResponse
import com.spacetec.vcimanager.core.data.network.model.RegisterRequest
import com.spacetec.vcimanager.core.data.network.model.UserResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Unit

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): RefreshTokenResponse

    @GET("auth/user")
    suspend fun getCurrentUser(@Header("Authorization") token: String): UserResponse

    @PUT("auth/user")
    suspend fun updateUser(
        @Header("Authorization") token: String,
        @Body user: UserResponse
    ): UserResponse

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): LoginResponse

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body email: String): Unit

    @POST("auth/reset-password")
    suspend fun resetPassword(
        @Body token: String,
        @Body newPassword: String
    ): Unit
}
