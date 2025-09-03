package com.spacetec.diagnostic.core.error

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

/**
 * Comprehensive error handler with automatic retry mechanisms,
 * error tracking, and graceful degradation strategies.
 */
@Singleton
class ErrorHandler @Inject constructor(@ApplicationContext private val context: Context) {

    data class ErrorInfo(
        val error: Throwable,
        val context: String,
        val timestamp: Long = System.currentTimeMillis(),
        val retryCount: Int = 0,
        val isRecoverable: Boolean = true
    )

    data class ErrorState(
        val recentErrors: List<ErrorInfo> = emptyList(),
        val errorCount: Map<String, Int> = emptyMap(),
        val isInDegradedMode: Boolean = false
    )

    private val _errorState = MutableStateFlow(ErrorState())
    val errorState: StateFlow<ErrorState> = _errorState

    private val errorCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val retryHandlers = ConcurrentHashMap<String, RetryPolicy>()
    private val errorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val MAX_RECENT_ERRORS = 50
        private const val ERROR_THRESHOLD_FOR_DEGRADED_MODE = 10
        private const val ERROR_TIME_WINDOW_MS = 60_000L // 1 minute
    }

    fun initialize() {
        setupDefaultRetryPolicies()
        startErrorMonitoring()
        Timber.d("ErrorHandler initialized")
    }

    /**
     * Handle an error with automatic retry and recovery mechanisms
     */
    suspend fun <T> handleError(
        operation: String,
        error: Throwable,
        fallback: (suspend () -> T)? = null,
        onError: ((Throwable) -> Unit)? = null
    ): T? {
        Timber.e(error, "Error in $operation")

        // Track the error
        trackError(operation, error)

        // Notify error callback
        onError?.invoke(error)

        // Check if we should enter degraded mode
        checkDegradedMode()

        // Try recovery strategies
        val recovered = tryRecovery(operation, error)
        if (recovered != null) {
            @Suppress("UNCHECKED_CAST")
            return recovered as? T
        }

        // Use fallback if available
        return fallback?.invoke()
    }

    /**
     * Execute an operation with automatic retry on failure
     */
    suspend fun <T> withRetry(
        operation: String,
        retryPolicy: RetryPolicy = getRetryPolicy(operation),
        block: suspend () -> T
    ): Result<T> {
        var lastError: Throwable? = null
        var attempt = 0

        while (attempt <= retryPolicy.maxRetries) {
            try {
                return Result.success(block())
            } catch (e: Exception) {
                lastError = e
                attempt++

                if (attempt > retryPolicy.maxRetries) {
                    break
                }

                val delay = retryPolicy.getDelay(attempt)
                Timber.w("Retry attempt $attempt for $operation after ${delay}ms")
                delay(delay)

                // Check if we should continue retrying
                if (!retryPolicy.shouldRetry(e, attempt)) {
                    break
                }
            }
        }

        // Track failed operation
        trackError(operation, lastError ?: Exception("Unknown error"))
        return Result.failure(lastError ?: Exception("Operation failed after $attempt attempts"))
    }

    /**
     * Register a custom retry policy for specific operations
     */
    fun registerRetryPolicy(operation: String, policy: RetryPolicy) {
        retryHandlers[operation] = policy
    }

    private fun trackError(operation: String, error: Throwable) {
        val errorInfo = ErrorInfo(
            error = error,
            context = operation,
            isRecoverable = isRecoverableError(error)
        )

        // Update error count
        errorCounts.getOrPut(operation) { AtomicInteger(0) }.incrementAndGet()

        // Update state
        _errorState.value = _errorState.value.copy(
            recentErrors = (_errorState.value.recentErrors + errorInfo).takeLast(MAX_RECENT_ERRORS),
            errorCount = errorCounts.mapValues { it.value.get() }
        )
    }

    private fun checkDegradedMode() {
        val recentErrorCount = _errorState.value.recentErrors
            .filter { System.currentTimeMillis() - it.timestamp < ERROR_TIME_WINDOW_MS }
            .size

        val shouldEnterDegradedMode = recentErrorCount >= ERROR_THRESHOLD_FOR_DEGRADED_MODE

        if (shouldEnterDegradedMode != _errorState.value.isInDegradedMode) {
            _errorState.value = _errorState.value.copy(isInDegradedMode = shouldEnterDegradedMode)

            if (shouldEnterDegradedMode) {
                Timber.w("Entering degraded mode due to high error rate")
                notifyDegradedMode()
            } else {
                Timber.i("Exiting degraded mode")
            }
        }
    }

    private suspend fun tryRecovery(operation: String, error: Throwable): Any? {
        return when {
            error is NetworkException -> handleNetworkError(operation)
            error is SecurityException -> handleSecurityError(operation)
            error is OutOfMemoryError -> handleMemoryError(operation)
            else -> null
        }
    }

    private suspend fun handleNetworkError(operation: String): Any? {
        // Wait for network to be available
        // NetworkMonitor will handle this
        return null
    }

    private suspend fun handleSecurityError(operation: String): Any? {
        // Re-authenticate if needed
        return null
    }

    private suspend fun handleMemoryError(operation: String): Any? {
        // Clear caches and retry
        System.gc()
        return null
    }

    private fun isRecoverableError(error: Throwable): Boolean {
        return when (error) {
            is NetworkException -> true
            is SecurityException -> true
            is IllegalStateException -> true
            is OutOfMemoryError -> true
            else -> false
        }
    }

    private fun getRetryPolicy(operation: String): RetryPolicy {
        return retryHandlers[operation] ?: when {
            operation.contains("network", ignoreCase = true) -> RetryPolicy.NETWORK
            operation.contains("bluetooth", ignoreCase = true) -> RetryPolicy.BLUETOOTH
            operation.contains("database", ignoreCase = true) -> RetryPolicy.DATABASE
            else -> RetryPolicy.DEFAULT
        }
    }

    private fun setupDefaultRetryPolicies() {
        // Network operations
        registerRetryPolicy("network_request", RetryPolicy.NETWORK)

        // Bluetooth operations
        registerRetryPolicy("bluetooth_connect", RetryPolicy.BLUETOOTH)

        // Database operations
        registerRetryPolicy("database_query", RetryPolicy.DATABASE)

        // VCI operations
        registerRetryPolicy("vci_command", RetryPolicy.VCI)
    }

    private fun startErrorMonitoring() {
        errorScope.launch {
            while (isActive) {
                delay(60_000L) // Check every minute
                cleanupOldErrors()
            }
        }
    }

    private fun cleanupOldErrors() {
        val cutoffTime = System.currentTimeMillis() - 3600_000L // 1 hour
        _errorState.value = _errorState.value.copy(
            recentErrors = _errorState.value.recentErrors.filter { it.timestamp > cutoffTime }
        )
    }

    private fun notifyDegradedMode() {
        // Notify user about degraded mode
        // This could show a notification or update UI
    }

    fun clearErrors() {
        errorCounts.clear()
        _errorState.value = ErrorState()
    }

    fun getErrorReport(): String {
        val state = _errorState.value
        return buildString {
            appendLine("Error Report")
            appendLine("============")
            appendLine("Total errors: ${state.recentErrors.size}")
            appendLine("Degraded mode: ${state.isInDegradedMode}")
            appendLine("\nError counts by operation:")
            state.errorCount.forEach { (operation, count) ->
                appendLine("  $operation: $count")
            }
            appendLine("\nRecent errors:")
            state.recentErrors.takeLast(10).forEach { error ->
                appendLine("  ${error.context}: ${error.error.message}")
            }
        }
    }
}

/**
 * Retry policy configuration
 */
data class RetryPolicy(
    val maxRetries: Int,
    val baseDelayMs: Long,
    val maxDelayMs: Long = 30_000L,
    val backoffMultiplier: Float = 2f,
    val shouldRetry: (Throwable, Int) -> Boolean = { _, attempt -> attempt <= maxRetries }
) {
    fun getDelay(attempt: Int): Long {
        val delay = (baseDelayMs * Math.pow(backoffMultiplier.toDouble(), (attempt - 1).toDouble())).toLong()
        return minOf(delay, maxDelayMs)
    }

    companion object {
        val DEFAULT = RetryPolicy(
            maxRetries = 3,
            baseDelayMs = 1000L
        )

        val NETWORK = RetryPolicy(
            maxRetries = 5,
            baseDelayMs = 2000L,
            shouldRetry = { error, _ ->
                error is NetworkException || error.cause is NetworkException
            }
        )

        val BLUETOOTH = RetryPolicy(
            maxRetries = 3,
            baseDelayMs = 3000L,
            maxDelayMs = 15_000L
        )

        val DATABASE = RetryPolicy(
            maxRetries = 2,
            baseDelayMs = 500L,
            maxDelayMs = 5_000L
        )

        val VCI = RetryPolicy(
            maxRetries = 3,
            baseDelayMs = 2000L,
            maxDelayMs = 10_000L
        )
    }
}

// Custom exception types
class NetworkException(message: String, cause: Throwable? = null) : Exception(message, cause)
class BluetoothException(message: String, cause: Throwable? = null) : Exception(message, cause)
class VCIException(message: String, cause: Throwable? = null) : Exception(message, cause)
