package com.spacetec.diagnostic.error

import android.content.Context
import android.widget.Toast
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

/**
 * Central error handling system for the SpaceTec application
 */
class ErrorHandler(private val context: Context) {

    private val _errorState = MutableStateFlow<ErrorState?>(null)
    val errorState: StateFlow<ErrorState?> = _errorState

    private val _errorHistory = MutableStateFlow<List<ErrorEvent>>(emptyList())
    val errorHistory: StateFlow<List<ErrorEvent>> = _errorHistory

    companion object {
        const val MAX_ERROR_HISTORY = 100

        @Volatile
        private var INSTANCE: ErrorHandler? = null

        fun getInstance(context: Context): ErrorHandler {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ErrorHandler(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    /**
     * Global coroutine exception handler
     */
    val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        handleError(
            AppError.UnknownError(
                message = exception.message ?: "Unknown coroutine error",
                cause = exception
            )
        )
    }

    /**
     * Handle application errors
     */
    fun handleError(error: AppError, showToast: Boolean = true) {
        Timber.e(error.cause, error.message)

        val errorEvent = ErrorEvent(
            id = UUID.randomUUID().toString(),
            error = error,
            timestamp = Date(),
            stackTrace = error.cause?.stackTraceToString()
        )

        // Add to history
        _errorHistory.value = (_errorHistory.value + errorEvent).takeLast(MAX_ERROR_HISTORY)

        // Update current error state
        _errorState.value = ErrorState(
            error = error,
            isRecoverable = error.isRecoverable,
            action = error.userAction
        )

        // Show user notification if needed
        if (showToast && error.userMessage != null) {
            showErrorToast(error.userMessage)
        }

        // Log to analytics/crash reporting
        logErrorToAnalytics(errorEvent)

        // Perform recovery action if available
        error.recoveryAction?.invoke()
    }

    /**
     * Clear current error state
     */
    fun clearError() {
        _errorState.value = null
    }

    /**
     * Retry last failed operation
     */
    fun retry() {
        _errorState.value?.error?.retryAction?.invoke()
    }

    private fun showErrorToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    private fun logErrorToAnalytics(errorEvent: ErrorEvent) {
        // In production, log to Firebase Crashlytics or similar
        Timber.d("Error logged: ${errorEvent.error.errorCode} - ${errorEvent.error.message}")
    }

    /**
     * Get error statistics
     */
    fun getErrorStatistics(): ErrorStatistics {
        val errors = _errorHistory.value
        val now = Date()
        val last24Hours = Date(now.time - 24 * 60 * 60 * 1000)

        return ErrorStatistics(
            totalErrors = errors.size,
            errorsLast24Hours = errors.count { it.timestamp.after(last24Hours) },
            errorsByType = errors.groupBy { it.error::class.simpleName ?: "Unknown" }
                .mapValues { it.value.size },
            mostCommonError = errors.groupBy { it.error.errorCode }
                .maxByOrNull { it.value.size }?.key
        )
    }
}

/**
 * Current error state
 */
data class ErrorState(
    val error: AppError,
    val isRecoverable: Boolean,
    val action: ErrorAction?
)

/**
 * Error event for history tracking
 */
data class ErrorEvent(
    val id: String,
    val error: AppError,
    val timestamp: Date,
    val stackTrace: String?
)

/**
 * Error statistics
 */
data class ErrorStatistics(
    val totalErrors: Int,
    val errorsLast24Hours: Int,
    val errorsByType: Map<String, Int>,
    val mostCommonError: String?
)

/**
 * Base class for all application errors
 */
sealed class AppError(
    val errorCode: String,
    val message: String,
    val userMessage: String? = null,
    val cause: Throwable? = null,
    val isRecoverable: Boolean = true,
    val userAction: ErrorAction? = null,
    val retryAction: (() -> Unit)? = null,
    val recoveryAction: (() -> Unit)? = null
) {

    // Network Errors
    class NetworkError(
        message: String,
        cause: Throwable? = null,
        retryAction: (() -> Unit)? = null
    ) : AppError(
        errorCode = "NETWORK_ERROR",
        message = message,
        userMessage = "Network connection error. Please check your internet connection.",
        cause = cause,
        isRecoverable = true,
        userAction = ErrorAction.RETRY,
        retryAction = retryAction
    )

    // Bluetooth Errors
    class BluetoothError(
        message: String,
        val deviceAddress: String? = null
    ) : AppError(
        errorCode = "BLUETOOTH_ERROR",
        message = message,
        userMessage = "Bluetooth connection error. Please check your device.",
        isRecoverable = true,
        userAction = ErrorAction.RECONNECT
    )

    // VCI Errors
    class VCIError(
        message: String,
        val vciType: String? = null
    ) : AppError(
        errorCode = "VCI_ERROR",
        message = message,
        userMessage = "Vehicle interface error. Please reconnect your diagnostic tool.",
        isRecoverable = true,
        userAction = ErrorAction.RECONNECT
    )

    // Database Errors
    class DatabaseError(
        message: String,
        cause: Throwable? = null
    ) : AppError(
        errorCode = "DATABASE_ERROR",
        message = message,
        userMessage = "Data storage error. Please try again.",
        cause = cause,
        isRecoverable = true
    )

    // Authentication Errors
    class AuthenticationError(
        message: String,
        val authType: String? = null
    ) : AppError(
        errorCode = "AUTH_ERROR",
        message = message,
        userMessage = "Authentication failed. Please log in again.",
        isRecoverable = true,
        userAction = ErrorAction.LOGIN
    )

    // Validation Errors
    class ValidationError(
        message: String,
        val field: String? = null
    ) : AppError(
        errorCode = "VALIDATION_ERROR",
        message = message,
        userMessage = message,
        isRecoverable = true
    )

    // Permission Errors
    class PermissionError(
        message: String,
        val permission: String
    ) : AppError(
        errorCode = "PERMISSION_ERROR",
        message = message,
        userMessage = "Permission required: $permission",
        isRecoverable = true,
        userAction = ErrorAction.GRANT_PERMISSION
    )

    // File System Errors
    class FileSystemError(
        message: String,
        val path: String? = null
    ) : AppError(
        errorCode = "FILE_ERROR",
        message = message,
        userMessage = "File operation failed. Please check storage permissions.",
        isRecoverable = true
    )

    // API Errors
    class ApiError(
        message: String,
        val statusCode: Int? = null,
        val endpoint: String? = null
    ) : AppError(
        errorCode = "API_ERROR_$statusCode",
        message = message,
        userMessage = when (statusCode) {
            401 -> "Unauthorized. Please log in again."
            403 -> "Access denied. You don't have permission for this action."
            404 -> "Resource not found."
            429 -> "Too many requests. Please try again later."
            500 -> "Server error. Please try again later."
            else -> "Connection error. Please try again."
        },
        isRecoverable = statusCode != 401 && statusCode != 403
    )

    // Vehicle Communication Errors
    class VehicleCommunicationError(
        message: String,
        val protocol: String? = null,
        val ecuAddress: String? = null
    ) : AppError(
        errorCode = "VEHICLE_COMM_ERROR",
        message = message,
        userMessage = "Unable to communicate with vehicle. Please check connection.",
        isRecoverable = true,
        userAction = ErrorAction.RECONNECT
    )

    // Unknown Errors
    class UnknownError(
        message: String,
        cause: Throwable? = null
    ) : AppError(
        errorCode = "UNKNOWN_ERROR",
        message = message,
        userMessage = "An unexpected error occurred. Please try again.",
        cause = cause,
        isRecoverable = false
    )
}

/**
 * Suggested user actions for errors
 */
enum class ErrorAction {
    RETRY,
    RECONNECT,
    LOGIN,
    GRANT_PERMISSION,
    CONTACT_SUPPORT,
    RESTART_APP
}

/**
 * Extension functions for error handling
 */
suspend fun <T> safeCall(
    errorHandler: ErrorHandler,
    showToast: Boolean = true,
    call: suspend () -> T
): Result<T> {
    return try {
        Result.success(call())
    } catch (e: Exception) {
        val error = when (e) {
            is java.net.UnknownHostException,
            is java.net.ConnectException,
            is java.net.SocketTimeoutException -> {
                AppError.NetworkError(
                    message = e.message ?: "Network error",
                    cause = e
                )
            }
            is SecurityException -> {
                AppError.PermissionError(
                    message = e.message ?: "Permission denied",
                    permission = "Unknown"
                )
            }
            else -> {
                AppError.UnknownError(
                    message = e.message ?: "Unknown error",
                    cause = e
                )
            }
        }
        errorHandler.handleError(error, showToast)
        Result.failure(e)
    }
}
