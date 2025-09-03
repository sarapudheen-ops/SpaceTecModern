package com.spacetec.diagnostic.auth

import com.spacetec.diagnostic.auth.models.*
import java.util.Date

object AuthService {

    private val users = mutableListOf<User>()
    private val sessions = mutableListOf<Session>()
    private val securitySettings = SecuritySettings()

    init {
        // Add a default admin user
        users.add(
            User(
                id = "admin",
                username = "admin",
                email = "admin@spacetec.com",
                firstName = "Admin",
                lastName = "User",
                role = UserRole.ADMIN
            )
        )
    }

    fun login(request: LoginRequest): AuthResponse {
        val user = users.find { it.username == request.username }
            ?: return AuthResponse(false, "User not found")

        if (!user.isActive) {
            return AuthResponse(false, "User is inactive")
        }

        // Simplified password check for example purposes
        // In a real system, use hashed passwords and check with hashing algorithm
        if (request.password != "password") {
            return AuthResponse(false, "Invalid password")
        }

        val session = createSession(user)
        return AuthResponse(true, "Login successful", user, session.token, session.refreshToken, session.expiresAt)
    }

    fun register(request: RegisterRequest): AuthResponse {
        if (users.any { it.username == request.username }) {
            return AuthResponse(false, "Username already exists")
        }

        if (request.password != request.confirmPassword) {
            return AuthResponse(false, "Passwords do not match")
        }

        val passwordErrors = securitySettings.passwordPolicy.validate(request.password)
        if (passwordErrors.isNotEmpty()) {
            return AuthResponse(false, passwordErrors.joinToString(", "))
        }

        val user = User(
            id = request.username,
            username = request.username,
            email = request.email,
            firstName = request.firstName,
            lastName = request.lastName,
            role = UserRole.TECHNICIAN
        )

        users.add(user)
        return AuthResponse(true, "Registration successful", user)
    }

    fun logout(token: String): AuthResponse {
        val session = sessions.find { it.token == token }
            ?: return AuthResponse(false, "Session not found")

        sessions.remove(session)
        return AuthResponse(true, "Logout successful")
    }

    private fun createSession(user: User): Session {
        val session = Session(
            id = user.id + "-session",
            userId = user.id,
            token = generateToken(),
            refreshToken = generateToken(),
            createdAt = Date(),
            expiresAt = Date(System.currentTimeMillis() + securitySettings.sessionTimeoutMinutes * 60000)
        )

        sessions.add(session)
        return session
    }

    private fun generateToken(): String {
        return java.util.UUID.randomUUID().toString()
    }
}
