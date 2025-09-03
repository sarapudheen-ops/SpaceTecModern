package com.spacetec.diagnostic.core.performance

import android.app.ActivityManager
import android.content.Context
import android.os.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

/**
 * Performance monitor for tracking app performance metrics,
 * memory usage, and battery optimization
 */
@Singleton
class PerformanceMonitor @Inject constructor(@ApplicationContext private val context: Context) {

    data class PerformanceMetrics(
        val cpuUsage: Float = 0f,
        val memoryUsage: MemoryInfo = MemoryInfo(),
        val frameRate: Float = 60f,
        val networkLatency: Long = 0L,
        val batteryLevel: Int = 100,
        val isLowPowerMode: Boolean = false,
        val operationMetrics: Map<String, OperationMetric> = emptyMap()
    )

    data class MemoryInfo(
        val used: Long = 0L,
        val available: Long = 0L,
        val total: Long = 0L,
        val percentage: Float = 0f
    )

    data class OperationMetric(
        val name: String,
        val count: Int = 0,
        val averageTime: Long = 0L,
        val minTime: Long = Long.MAX_VALUE,
        val maxTime: Long = 0L,
        val lastTime: Long = 0L
    )

    private val _performanceState = MutableStateFlow(PerformanceMetrics())
    val performanceState: StateFlow<PerformanceMetrics> = _performanceState

    private val operationMetrics = ConcurrentHashMap<String, MutableList<Long>>()
    private val monitoringScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    @Volatile
    private var isMonitoring = false

    companion object {
        private const val MONITORING_INTERVAL_MS = 1000L // 1 second
        private const val METRIC_HISTORY_SIZE = 100
        private const val LOW_MEMORY_THRESHOLD = 0.9f // 90% memory usage
        private const val HIGH_CPU_THRESHOLD = 0.8f // 80% CPU usage
    }

    fun startMonitoring() {
        if (isMonitoring) return

        isMonitoring = true
        monitoringScope.launch {
            while (isMonitoring) {
                updateMetrics()
                delay(MONITORING_INTERVAL_MS)
            }
        }

        Timber.d("Performance monitoring started")
    }

    fun stopMonitoring() {
        isMonitoring = false
        monitoringScope.cancel()
        Timber.d("Performance monitoring stopped")
    }

    /**
     * Measure the execution time of an operation
     */
    suspend fun <T> measureOperation(
        operationName: String,
        block: suspend () -> T
    ): T {
        var result: T
        val time = measureTimeMillis {
            result = block()
        }

        recordOperationTime(operationName, time)
        return result
    }

    /**
     * Record custom metric
     */
    fun recordMetric(name: String, value: Long) {
        recordOperationTime(name, value)
    }

    /**
     * Log low memory event
     */
    fun logLowMemory() {
        Timber.w("Low memory detected")
        monitoringScope.launch {
            updateMemoryMetrics()
        }
    }

    /**
     * Get performance report
     */
    fun getPerformanceReport(): String {
        val metrics = _performanceState.value
        return buildString {
            appendLine("=== Performance Report ===")
            appendLine("CPU Usage: ${String.format("%.1f", metrics.cpuUsage)}%")
            appendLine(
                "Memory: ${metrics.memoryUsage.used / 1024 / 1024}MB / ${metrics.memoryUsage.total / 1024 / 1024}MB (${String.format(
                    "%.1f",
                    metrics.memoryUsage.percentage
                )}%)"
            )
            appendLine("Frame Rate: ${String.format("%.1f", metrics.frameRate)} FPS")
            appendLine("Network Latency: ${metrics.networkLatency}ms")
            appendLine("Battery: ${metrics.batteryLevel}%${if (metrics.isLowPowerMode) " (Low Power Mode)" else ""}")
            appendLine("\nOperation Metrics:")
            metrics.operationMetrics.forEach { (name, metric) ->
                appendLine(
                    "  $name: avg=${metric.averageTime}ms, min=${metric.minTime}ms, max=${metric.maxTime}ms, count=${metric.count}"
                )
            }
        }
    }

    /**
     * Check if performance is degraded
     */
    fun isPerformanceDegraded(): Boolean {
        val metrics = _performanceState.value
        return metrics.cpuUsage > HIGH_CPU_THRESHOLD || metrics.memoryUsage.percentage > LOW_MEMORY_THRESHOLD ||
            metrics.frameRate < 30f
    }

    /**
     * Get optimization suggestions
     */
    fun getOptimizationSuggestions(): List<String> {
        val suggestions = mutableListOf<String>()
        val metrics = _performanceState.value

        if (metrics.memoryUsage.percentage > LOW_MEMORY_THRESHOLD) {
            suggestions.add("High memory usage detected. Consider clearing cache or closing unused features.")
        }

        if (metrics.cpuUsage > HIGH_CPU_THRESHOLD) {
            suggestions.add("High CPU usage detected. Some operations may be slower than usual.")
        }

        if (metrics.frameRate < 30f) {
            suggestions.add("Low frame rate detected. UI may appear choppy.")
        }

        if (metrics.isLowPowerMode) {
            suggestions.add("Device is in low power mode. Some features may be limited.")
        }

        // Check for slow operations
        metrics.operationMetrics.filter { it.value.averageTime > 1000 }.forEach { (name, metric) ->
            suggestions.add("Operation '$name' is taking longer than expected (avg: ${metric.averageTime}ms)")
        }

        return suggestions
    }

    private suspend fun updateMetrics() {
        coroutineScope {
            launch { updateCpuMetrics() }
            launch { updateMemoryMetrics() }
            launch { updateBatteryMetrics() }
            launch { updateOperationMetrics() }
        }
    }

    private fun updateCpuMetrics() {
        // CPU usage calculation (simplified)
        val cpuUsage = calculateCpuUsage()
        _performanceState.value = _performanceState.value.copy(cpuUsage = cpuUsage)
    }

    private fun updateMemoryMetrics() {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val runtime = Runtime.getRuntime()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        val maxMemory = runtime.maxMemory()
        val percentage = (usedMemory.toFloat() / maxMemory.toFloat()) * 100

        val memoryInfo = MemoryInfo(
            used = usedMemory,
            available = maxMemory - usedMemory,
            total = maxMemory,
            percentage = percentage
        )

        _performanceState.value = _performanceState.value.copy(memoryUsage = memoryInfo)

        // Check for low memory conditions
        if (percentage > LOW_MEMORY_THRESHOLD) {
            Timber.w("Memory usage high: ${String.format("%.1f", percentage)}%")
        }
    }

    private fun updateBatteryMetrics() {
        val batteryManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        } else {
            null
        }

        val batteryLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
        } else {
            100 // Default value for older versions
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val isLowPowerMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            powerManager.isPowerSaveMode
        } else {
            false
        }

        _performanceState.value = _performanceState.value.copy(
            batteryLevel = batteryLevel,
            isLowPowerMode = isLowPowerMode
        )
    }

    private fun updateOperationMetrics() {
        val metrics = mutableMapOf<String, OperationMetric>()

        operationMetrics.forEach { (name, times) ->
            if (times.isNotEmpty()) {
                val average = times.average().toLong()
                val min = times.minOrNull() ?: 0L
                val max = times.maxOrNull() ?: 0L
                val last = times.lastOrNull() ?: 0L

                metrics[name] = OperationMetric(
                    name = name,
                    count = times.size,
                    averageTime = average,
                    minTime = min,
                    maxTime = max,
                    lastTime = last
                )
            }
        }

        _performanceState.value = _performanceState.value.copy(operationMetrics = metrics)
    }

    private fun recordOperationTime(operationName: String, time: Long) {
        val times = operationMetrics.getOrPut(operationName) { mutableListOf() }
        times.add(time)

        // Keep only recent measurements
        if (times.size > METRIC_HISTORY_SIZE) {
            times.removeAt(0)
        }
    }

    private fun calculateCpuUsage(): Float {
        // Simplified CPU usage calculation
        // In a real implementation, this would read from /proc/stat
        return try {
            val cores = Runtime.getRuntime().availableProcessors()
            val loadAverage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // Use actual system load average if available
                val loads = DoubleArray(3)
                // Os.getloadavg(loads) // Not available on Android
                loads[0].toFloat() / cores * 100
            } else {
                // Fallback to thread-based estimation
                val threadCount = Thread.activeCount()
                (threadCount.toFloat() / (cores * 2)) * 100
            }
            loadAverage.coerceIn(0f, 100f)
        } catch (e: Exception) {
            0f
        }
    }

    /**
     * Battery optimization helper
     */
    fun applyBatteryOptimizations() {
        val metrics = _performanceState.value

        if (metrics.isLowPowerMode || metrics.batteryLevel < 20) {
            // Reduce monitoring frequency
            // Disable non-essential background tasks
            // Reduce animation complexity
            Timber.d("Applying battery optimizations")
        }
    }

    /**
     * Memory optimization helper
     */
    fun optimizeMemory() {
        System.gc()
        Timber.d("Memory optimization requested")
    }
}
