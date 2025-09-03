package com.spacetec.diagnostic.auth.models

import java.util.Date

/**
 * User data model for authentication
 */
data class User(
    val id: String,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: UserRole,
    val isActive: Boolean = true,
    val createdAt: Date = Date(),
    val lastLoginAt: Date? = null,
    val profileImageUrl: String? = null,
    val phoneNumber: String? = null,
    val shopId: String? = null,
    val certifications: List<String> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

/**
 * User roles for access control
 */
enum class UserRole(val displayName: String, val permissions: Set<Permission>) {
    TECHNICIAN(
        "Technician",
        setOf(
            Permission.DIAGNOSTIC_READ,
            Permission.DIAGNOSTIC_WRITE,
            Permission.VEHICLE_READ,
            Permission.VEHICLE_WRITE,
            Permission.REPORT_READ,
            Permission.REPORT_WRITE
        )
    ),
    SENIOR_TECHNICIAN(
        "Senior Technician",
        setOf(
            Permission.DIAGNOSTIC_READ,
            Permission.DIAGNOSTIC_WRITE,
            Permission.VEHICLE_READ,
            Permission.VEHICLE_WRITE,
            Permission.REPORT_READ,
            Permission.REPORT_WRITE,
            Permission.ADVANCED_DIAGNOSTIC,
            Permission.SECURITY_ACCESS
        )
    ),
    SHOP_MANAGER(
        "Shop Manager",
        setOf(
            Permission.DIAGNOSTIC_READ,
            Permission.DIAGNOSTIC_WRITE,
            Permission.VEHICLE_READ,
            Permission.VEHICLE_WRITE,
            Permission.REPORT_READ,
            Permission.REPORT_WRITE,
            Permission.ADVANCED_DIAGNOSTIC,
            Permission.SECURITY_ACCESS,
            Permission.USER_MANAGEMENT,
            Permission.SHOP_SETTINGS
        )
    ),
    ADMIN("Administrator", Permission.values().toSet())
}

/**
 * System permissions
 */
enum class Permission {
    DIAGNOSTIC_READ,
    DIAGNOSTIC_WRITE,
    VEHICLE_READ,
    VEHICLE_WRITE,
    REPORT_READ,
    REPORT_WRITE,
    ADVANCED_DIAGNOSTIC,
    SECURITY_ACCESS,
    USER_MANAGEMENT,
    SHOP_SETTINGS,
    SYSTEM_ADMIN
}

/**
 * User preferences
 */
data class UserPreferences(
    val theme: Theme = Theme.LIGHT,
    val language: String = "en",
    val autoSaveReports: Boolean = true,
    val enableNotifications: Boolean = true,
    val defaultVehicleBrand: String? = null,
    val showAdvancedFeatures: Boolean = false,
    val measurementUnit: MeasurementUnit = MeasurementUnit.METRIC
)

enum class Theme {
    LIGHT, DARK, SYSTEM
}

enum class MeasurementUnit {
    METRIC, IMPERIAL
}

/**
 * Authentication request models
 */
data class LoginRequest(
    val username: String,
    val password: String,
    val rememberMe: Boolean = false
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val confirmPassword: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String? = null,
    val shopCode: String? = null
)

data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)

data class ForgotPasswordRequest(
    val email: String
)

data class ResetPasswordRequest(
    val token: String,
    val newPassword: String,
    val confirmPassword: String
)

/**
 * Authentication response models
 */
data class AuthResponse(
    val success: Boolean,
    val message: String,
    val user: User? = null,
    val token: String? = null,
    val refreshToken: String? = null,
    val expiresAt: Date? = null
)

data class Session(
    val id: String,
    val userId: String,
    val token: String,
    val refreshToken: String,
    val createdAt: Date,
    val expiresAt: Date,
    val isActive: Boolean = true,
    val deviceInfo: DeviceInfo? = null
)

data class DeviceInfo(
    val deviceId: String,
    val deviceName: String,
    val osVersion: String,
    val appVersion: String,
    val lastIpAddress: String? = null
)

/**
 * Password policy
 */
data class PasswordPolicy(
    val minLength: Int = 8,
    val requireUppercase: Boolean = true,
    val requireLowercase: Boolean = true,
    val requireNumbers: Boolean = true,
    val requireSpecialChars: Boolean = true,
    val maxLength: Int = 128
) {
    fun validate(password: String): List<String> {
        val errors = mutableListOf<String>()

        if (password.length < minLength) {
            errors.add("Password must be at least $minLength characters long")
        }

        if (password.length > maxLength) {
            errors.add("Password must not exceed $maxLength characters")
        }

        if (requireUppercase && !password.any { it.isUpperCase() }) {
            errors.add("Password must contain at least one uppercase letter")
        }

        if (requireLowercase && !password.any { it.isLowerCase() }) {
            errors.add("Password must contain at least one lowercase letter")
        }

        if (requireNumbers && !password.any { it.isDigit() }) {
            errors.add("Password must contain at least one number")
        }

        if (requireSpecialChars && !password.any { !it.isLetterOrDigit() }) {
            errors.add("Password must contain at least one special character")
        }

        return errors
    }
}

/**
 * Security settings
 */
data class SecuritySettings(
    val passwordPolicy: PasswordPolicy = PasswordPolicy(),
    val sessionTimeoutMinutes: Int = 60,
    val maxLoginAttempts: Int = 5,
    val lockoutDurationMinutes: Int = 30,
    val requireTwoFactor: Boolean = false,
    val allowRememberMe: Boolean = true,
    val forcePasswordChange: Boolean = false
)
