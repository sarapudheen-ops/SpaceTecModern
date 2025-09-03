package com.spacetec.diagnostic.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.spacetec.diagnostic.auth.models.*
import java.util.*
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

class AuthManager private constructor(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "auth_prefs"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

        @Volatile
        private var INSTANCE: AuthManager? = null

        fun getInstance(context: Context): AuthManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val securitySettings = SecuritySettings()
    private val passwordPolicy = PasswordPolicy()

    // Encrypted shared preferences for secure storage
    private val encryptedPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // In-memory storage (in production, use Room database)
    private val users = mutableMapOf<String, User>()
    private val sessions = mutableMapOf<String, Session>()
    private val loginAttempts = mutableMapOf<String, LoginAttempt>()

    // Authentication state
    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        initializeDefaultUsers()
        restoreSession()
    }

    private fun initializeDefaultUsers() {
        // Default admin user
        val adminUser = User(
            id = "admin",
            username = "admin",
            email = "admin@spacetec.com",
            firstName = "System",
            lastName = "Administrator",
            role = UserRole.ADMIN
        )
        users[adminUser.id] = adminUser
        storePasswordHash(adminUser.username, "assdf4321")

        // Default technician user
        val techUser = User(
            id = "tech",
            username = "tech",
            email = "tech@spacetec.com",
            firstName = "Test",
            lastName = "Technician",
            role = UserRole.TECHNICIAN
        )
        users[techUser.id] = techUser
        storePasswordHash(techUser.username, "password")
    }

    private fun restoreSession() {
        val token = encryptedPrefs.getString(KEY_TOKEN, null)
        val userId = encryptedPrefs.getString(KEY_USER_ID, null)
        val rememberMe = encryptedPrefs.getBoolean(KEY_REMEMBER_ME, false)

        if (token != null && userId != null && rememberMe) {
            val session = sessions[token]
            if (session != null && session.isActive && session.expiresAt.after(Date())) {
                val user = users[userId]
                if (user != null) {
                    _currentUser.value = user
                    _authState.value = AuthState.Authenticated(user)
                    Timber.d("Session restored for user: ${user.username}")
                }
            } else {
                clearSession()
            }
        }
    }

    suspend fun login(request: LoginRequest): AuthResponse {
        try {
            // Developer mode bypass for testing
            if (request.username == "dev" && request.password == "spacetec2024") {
                val devUser = User(
                    id = "dev",
                    username = "dev",
                    email = "dev@spacetec.com",
                    firstName = "Developer",
                    lastName = "Mode",
                    role = UserRole.ADMIN
                )
                _currentUser.value = devUser
                _authState.value = AuthState.Authenticated(devUser)
                val session = createSession(devUser)
                return AuthResponse(
                    success = true,
                    message = "Developer mode activated",
                    user = devUser,
                    token = session.token,
                    refreshToken = session.refreshToken,
                    expiresAt = session.expiresAt
                )
            }

            // Check for lockout
            if (isAccountLocked(request.username)) {
                return AuthResponse(false, "Account is temporarily locked. Please try again later.")
            }

            // Find user
            val user = users.values.find { it.username == request.username }
                ?: return handleFailedLogin(request.username, "Invalid username or password")

            // Check if user is active
            if (!user.isActive) {
                return AuthResponse(false, "Account is inactive. Please contact administrator.")
            }

            // Verify password (simplified - in production use proper hashing)
            if (!verifyPassword(request.password, user.username)) {
                return handleFailedLogin(request.username, "Invalid username or password")
            }

            // Clear failed attempts
            loginAttempts.remove(request.username)

            // Create session
            val session = createSession(user)

            // Store session if remember me is enabled
            if (request.rememberMe) {
                storeSession(session, user)
            }

            // Update user last login
            val updatedUser = user.copy(lastLoginAt = Date())
            users[user.id] = updatedUser

            // Update auth state
            _currentUser.value = updatedUser
            _authState.value = AuthState.Authenticated(updatedUser)

            Timber.i("User logged in successfully: ${user.username}")

            return AuthResponse(
                success = true,
                message = "Login successful",
                user = updatedUser,
                token = session.token,
                refreshToken = session.refreshToken,
                expiresAt = session.expiresAt
            )
        } catch (e: Exception) {
            Timber.e(e, "Login error")
            return AuthResponse(false, "Login failed due to system error")
        }
    }

    suspend fun register(request: RegisterRequest): AuthResponse {
        try {
            // Validate input
            if (request.password != request.confirmPassword) {
                return AuthResponse(false, "Passwords do not match")
            }

            // Check if username already exists
            if (users.values.any { it.username == request.username }) {
                return AuthResponse(false, "Username already exists")
            }

            // Check if email already exists
            if (users.values.any { it.email == request.email }) {
                return AuthResponse(false, "Email already registered")
            }

            // Validate password policy
            val passwordErrors = passwordPolicy.validate(request.password)
            if (passwordErrors.isNotEmpty()) {
                return AuthResponse(false, passwordErrors.first())
            }

            // Create new user
            val user = User(
                id = UUID.randomUUID().toString(),
                username = request.username,
                email = request.email,
                firstName = request.firstName,
                lastName = request.lastName,
                role = UserRole.TECHNICIAN, // Default role
                phoneNumber = request.phoneNumber,
                shopId = request.shopCode
            )

            users[user.id] = user

            // Store password hash (simplified)
            storePasswordHash(user.username, request.password)

            Timber.i("User registered successfully: ${user.username}")

            return AuthResponse(
                success = true,
                message = "Registration successful",
                user = user
            )
        } catch (e: Exception) {
            Timber.e(e, "Registration error")
            return AuthResponse(false, "Registration failed due to system error")
        }
    }

    fun logout() {
        val currentToken = encryptedPrefs.getString(KEY_TOKEN, null)
        if (currentToken != null) {
            sessions.remove(currentToken)
        }

        clearSession()
        _currentUser.value = null
        _authState.value = AuthState.Unauthenticated

        Timber.i("User logged out")
    }

    fun hasPermission(permission: Permission): Boolean {
        val user = _currentUser.value ?: return false
        return user.role.permissions.contains(permission)
    }

    fun requirePermission(permission: Permission): Boolean {
        if (!hasPermission(permission)) {
            throw SecurityException("Access denied. Required permission: $permission")
        }
        return true
    }

    fun isAuthenticated(): Boolean {
        // Check if authenticated and session is still valid
        if (_authState.value is AuthState.Authenticated) {
            val token = encryptedPrefs.getString(KEY_TOKEN, null)
            if (token != null) {
                val session = sessions[token]
                if (session != null && session.isActive && session.expiresAt.after(Date())) {
                    return true
                } else {
                    // Session expired, auto-logout
                    logout()
                    return false
                }
            }
        }
        return false
    }

    fun getCurrentUser(): User? {
        return _currentUser.value
    }

    fun changePassword(request: ChangePasswordRequest): AuthResponse {
        val user = _currentUser.value ?: return AuthResponse(false, "Not authenticated")

        if (!verifyPassword(request.currentPassword, user.username)) {
            return AuthResponse(false, "Current password is incorrect")
        }

        if (request.newPassword != request.confirmPassword) {
            return AuthResponse(false, "New passwords do not match")
        }

        val passwordErrors = passwordPolicy.validate(request.newPassword)
        if (passwordErrors.isNotEmpty()) {
            return AuthResponse(false, passwordErrors.first())
        }

        storePasswordHash(user.username, request.newPassword)

        return AuthResponse(true, "Password changed successfully")
    }

    private fun createSession(user: User): Session {
        val sessionId = UUID.randomUUID().toString()
        val token = generateSecureToken()
        val refreshToken = generateSecureToken()

        val session = Session(
            id = sessionId,
            userId = user.id,
            token = token,
            refreshToken = refreshToken,
            createdAt = Date(),
            expiresAt = Date(System.currentTimeMillis() + securitySettings.sessionTimeoutMinutes * 60000),
            deviceInfo = getDeviceInfo()
        )

        sessions[token] = session
        return session
    }

    private fun storeSession(session: Session, user: User) {
        encryptedPrefs.edit().apply {
            putString(KEY_TOKEN, session.token)
            putString(KEY_REFRESH_TOKEN, session.refreshToken)
            putString(KEY_USER_ID, user.id)
            putBoolean(KEY_REMEMBER_ME, true)
            apply()
        }
    }

    private fun clearSession() {
        encryptedPrefs.edit().apply {
            remove(KEY_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_ID)
            remove(KEY_REMEMBER_ME)
            apply()
        }
    }

    private fun generateSecureToken(): String {
        val tokenBytes = ByteArray(32)
        Random.nextBytes(tokenBytes)
        return Base64.getEncoder().encodeToString(tokenBytes)
    }

    private fun verifyPassword(password: String, username: String): Boolean {
        // Simplified password verification
        // In production, use proper password hashing like bcrypt
        val storedHash = encryptedPrefs.getString("password_$username", null)
        return storedHash == hashPassword(password)
    }

    private fun storePasswordHash(username: String, password: String) {
        val hash = hashPassword(password)
        encryptedPrefs.edit().putString("password_$username", hash).apply()
    }

    private fun hashPassword(password: String): String {
        // Using PBKDF2 for better security
        val salt = "SpaceTec2024Salt" // In production, use random salt per user
        val iterations = 10000
        val keyLength = 256

        val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt.toByteArray(), iterations, keyLength)
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(hash)
    }

    private fun isAccountLocked(username: String): Boolean {
        val attempt = loginAttempts[username] ?: return false
        return attempt.count >= securitySettings.maxLoginAttempts && attempt.lastAttempt.after(
            Date(System.currentTimeMillis() - securitySettings.lockoutDurationMinutes * 60000)
        )
    }

    private fun handleFailedLogin(username: String, message: String): AuthResponse {
        val attempt = loginAttempts[username] ?: LoginAttempt(username, 0, Date())
        val updatedAttempt = attempt.copy(
            count = attempt.count + 1,
            lastAttempt = Date()
        )
        loginAttempts[username] = updatedAttempt

        return AuthResponse(false, message)
    }

    private fun getDeviceInfo(): DeviceInfo {
        return DeviceInfo(
            deviceId = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            ),
            deviceName = android.os.Build.MODEL,
            osVersion = android.os.Build.VERSION.RELEASE,
            appVersion = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            } catch (e: Exception) {
                "Unknown"
            }
        )
    }
}

sealed class AuthState {
    object Unauthenticated : AuthState()
    data class Authenticated(val user: User) : AuthState()
    object Loading : AuthState()
    data class Error(val message: String) : AuthState()
}

private data class LoginAttempt(
    val username: String,
    val count: Int,
    val lastAttempt: Date
)
