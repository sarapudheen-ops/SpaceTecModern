package com.spacetec.diagnostic.vci

import com.spacetec.diagnostic.utils.LogManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages connection retries and auto-reconnection for VCI devices
 */
class ConnectionRetryManager {

    data class RetryPolicy(
        val maxRetries: Int = 3,
        val initialDelayMs: Long = 1000,
        val maxDelayMs: Long = 30000,
        val backoffMultiplier: Double = 2.0,
        val enableAutoReconnect: Boolean = true
    )

    data class ConnectionStats(
        val totalAttempts: Int = 0,
        val successfulConnections: Int = 0,
        val failedConnections: Int = 0,
        val lastConnectionTime: Long = 0,
        val lastFailureTime: Long = 0,
        val lastFailureReason: String? = null
    )

    private val _retryPolicy = MutableStateFlow(RetryPolicy())
    val retryPolicy: StateFlow<RetryPolicy> = _retryPolicy.asStateFlow()

    private val _connectionStats = MutableStateFlow(ConnectionStats())
    val connectionStats: StateFlow<ConnectionStats> = _connectionStats.asStateFlow()

    private val _isRetrying = MutableStateFlow(false)
    val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    private var retryJob: Job? = null
    private var reconnectJob: Job? = null

    companion object {
        private const val TAG = "ConnectionRetryManager"
    }

    /**
     * Update retry policy
     */
    fun updateRetryPolicy(policy: RetryPolicy) {
        _retryPolicy.value = policy
    }

    /**
     * Execute connection with retry logic
     */
    suspend fun <T> executeWithRetry(
        operation: suspend () -> T,
        onRetry: (attempt: Int, delayMs: Long) -> Unit = { _, _ -> }
    ): Result<T> = withContext(Dispatchers.IO) {
        val policy = _retryPolicy.value
        var currentDelay = policy.initialDelayMs
        var lastException: Exception? = null

        _isRetrying.value = true

        try {
            repeat(policy.maxRetries + 1) { attempt ->
                updateStats { copy(totalAttempts = totalAttempts + 1) }

                try {
                    val result = operation()
                    updateStats {
                        copy(
                            successfulConnections = successfulConnections + 1,
                            lastConnectionTime = System.currentTimeMillis()
                        )
                    }
                    LogManager.info(TAG, "Connection successful on attempt ${attempt + 1}")
                    return@withContext Result.success(result)
                } catch (e: Exception) {
                    lastException = e
                    LogManager.error(TAG, "Connection attempt ${attempt + 1} failed: ${e.message}")

                    updateStats {
                        copy(
                            failedConnections = failedConnections + 1,
                            lastFailureTime = System.currentTimeMillis(),
                            lastFailureReason = e.message
                        )
                    }

                    if (attempt < policy.maxRetries) {
                        val delayToUse = minOf(currentDelay, policy.maxDelayMs)
                        onRetry(attempt + 1, delayToUse)
                        LogManager.info(TAG, "Retrying in ${delayToUse}ms...")
                        delay(delayToUse)
                        currentDelay = (currentDelay * policy.backoffMultiplier).toLong()
                    }
                }
            }

            LogManager.error(TAG, "All connection attempts failed")
            return@withContext Result.failure(
                lastException ?: Exception("Connection failed after ${policy.maxRetries + 1} attempts")
            )
        } finally {
            _isRetrying.value = false
        }
    }

    /**
     * Start auto-reconnection monitoring
     */
    fun startAutoReconnect(
        checkInterval: Long = 5000,
        isConnected: () -> Boolean,
        reconnect: suspend () -> Boolean
    ) {
        if (!_retryPolicy.value.enableAutoReconnect) {
            LogManager.info(TAG, "Auto-reconnect is disabled")
            return
        }

        stopAutoReconnect()

        reconnectJob = CoroutineScope(Dispatchers.IO).launch {
            LogManager.info(TAG, "Starting auto-reconnect monitoring")

            while (isActive) {
                delay(checkInterval)

                if (!isConnected() && !_isRetrying.value) {
                    LogManager.info(TAG, "Connection lost, attempting auto-reconnect")

                    executeWithRetry(
                        operation = { reconnect() },
                        onRetry = { attempt, delay ->
                            LogManager.info(TAG, "Auto-reconnect attempt $attempt in ${delay}ms")
                        }
                    )
                }
            }
        }
    }

    /**
     * Stop auto-reconnection monitoring
     */
    fun stopAutoReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        LogManager.info(TAG, "Stopped auto-reconnect monitoring")
    }

    /**
     * Cancel any ongoing retry attempts
     */
    fun cancelRetries() {
        retryJob?.cancel()
        retryJob = null
        _isRetrying.value = false
        LogManager.info(TAG, "Cancelled retry attempts")
    }

    /**
     * Reset connection statistics
     */
    fun resetStats() {
        _connectionStats.value = ConnectionStats()
    }

    /**
     * Get connection success rate
     */
    fun getSuccessRate(): Float {
        val stats = _connectionStats.value
        return if (stats.totalAttempts > 0) {
            stats.successfulConnections.toFloat() / stats.totalAttempts.toFloat()
        } else {
            0f
        }
    }

    private fun updateStats(update: ConnectionStats.() -> ConnectionStats) {
        _connectionStats.value = _connectionStats.value.update()
    }
}
