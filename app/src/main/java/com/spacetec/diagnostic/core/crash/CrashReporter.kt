package com.spacetec.diagnostic.core.crash

import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Crash reporter for logging crashes and generating crash reports
 */
@Singleton
class CrashReporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val crashDir = File(context.filesDir, "crashes")
    private val scope = CoroutineScope(Dispatchers.IO)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)

    companion object {
        private const val MAX_CRASH_FILES = 10
        private const val CRASH_FILE_PREFIX = "crash_"
        private const val CRASH_FILE_EXTENSION = ".txt"
    }

    fun initialize() {
        // Create crash directory if it doesn't exist
        if (!crashDir.exists()) {
            crashDir.mkdirs()
        }

        // Clean up old crash files
        cleanupOldCrashFiles()

        Timber.d("CrashReporter initialized")
    }

    /**
     * Log a crash and save it to a file
     */
    fun logCrash(throwable: Throwable) {
        scope.launch {
            try {
                val crashReport = generateCrashReport(throwable)
                saveCrashReport(crashReport)

                // Also log to Timber for immediate debugging
                Timber.e(throwable, "Application crash detected")

                // Send crash report to server if network is available
                uploadCrashReport(crashReport)
            } catch (e: Exception) {
                Timber.e(e, "Failed to log crash")
            }
        }
    }

    /**
     * Generate a detailed crash report
     */
    private fun generateCrashReport(throwable: Throwable): CrashReport {
        val stackTrace = StringWriter().use { sw ->
            PrintWriter(sw).use { pw ->
                throwable.printStackTrace(pw)
                sw.toString()
            }
        }

        return CrashReport(
            timestamp = System.currentTimeMillis(),
            packageName = context.packageName,
            versionName = getVersionName(),
            versionCode = getVersionCode(),
            androidVersion = Build.VERSION.RELEASE,
            androidSdk = Build.VERSION.SDK_INT,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            brand = Build.BRAND,
            threadName = Thread.currentThread().name,
            exceptionName = throwable.javaClass.name,
            message = throwable.message ?: "No message",
            stackTrace = stackTrace,
            availableMemory = getAvailableMemory(),
            totalMemory = getTotalMemory(),
            orientation = context.resources.configuration.orientation,
            screenDensity = context.resources.displayMetrics.density,
            screenSize = "${context.resources.displayMetrics.widthPixels}x${context.resources.displayMetrics.heightPixels}"
        )
    }

    /**
     * Save crash report to file
     */
    private fun saveCrashReport(report: CrashReport) {
        val fileName = "$CRASH_FILE_PREFIX${dateFormat.format(Date(report.timestamp))}$CRASH_FILE_EXTENSION"
        val file = File(crashDir, fileName)

        file.writeText(report.toFormattedString())
        Timber.d("Crash report saved to: ${file.absolutePath}")
    }

    /**
     * Upload crash report to server (if network is available)
     */
    private suspend fun uploadCrashReport(report: CrashReport) {
        // TODO: Implement crash report upload when network is available
        // This would typically send to a crash reporting service
    }

    /**
     * Get all crash reports
     */
    fun getCrashReports(): List<File> {
        return crashDir.listFiles { file ->
            file.name.startsWith(CRASH_FILE_PREFIX) && file.name.endsWith(CRASH_FILE_EXTENSION)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    /**
     * Delete a crash report
     */
    fun deleteCrashReport(file: File): Boolean {
        return file.delete()
    }

    /**
     * Delete all crash reports
     */
    fun deleteAllCrashReports() {
        getCrashReports().forEach { it.delete() }
    }

    /**
     * Clean up old crash files to prevent storage issues
     */
    private fun cleanupOldCrashFiles() {
        val crashFiles = getCrashReports()
        if (crashFiles.size > MAX_CRASH_FILES) {
            crashFiles.drop(MAX_CRASH_FILES).forEach { it.delete() }
        }
    }

    private fun getVersionName(): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getVersionCode(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionCode
            }
        } catch (e: Exception) {
            0
        }
    }

    private fun getAvailableMemory(): Long {
        val runtime = Runtime.getRuntime()
        return runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
    }

    private fun getTotalMemory(): Long {
        return Runtime.getRuntime().maxMemory()
    }

    /**
     * Data class representing a crash report
     */
    data class CrashReport(
        val timestamp: Long,
        val packageName: String,
        val versionName: String,
        val versionCode: Int,
        val androidVersion: String,
        val androidSdk: Int,
        val device: String,
        val brand: String,
        val threadName: String,
        val exceptionName: String,
        val message: String,
        val stackTrace: String,
        val availableMemory: Long,
        val totalMemory: Long,
        val orientation: Int,
        val screenDensity: Float,
        val screenSize: String
    ) {
        fun toFormattedString(): String {
            return buildString {
                appendLine("=== CRASH REPORT ===")
                appendLine("Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestamp))}")
                appendLine("Package: $packageName")
                appendLine("Version: $versionName ($versionCode)")
                appendLine()
                appendLine("=== DEVICE INFO ===")
                appendLine("Android: $androidVersion (API $androidSdk)")
                appendLine("Device: $device")
                appendLine("Brand: $brand")
                appendLine("Screen: $screenSize @ ${screenDensity}x")
                appendLine("Orientation: $orientation")
                appendLine()
                appendLine("=== MEMORY INFO ===")
                appendLine("Available: ${availableMemory / 1024 / 1024} MB")
                appendLine("Total: ${totalMemory / 1024 / 1024} MB")
                appendLine()
                appendLine("=== EXCEPTION INFO ===")
                appendLine("Thread: $threadName")
                appendLine("Exception: $exceptionName")
                appendLine("Message: $message")
                appendLine()
                appendLine("=== STACK TRACE ===")
                appendLine(stackTrace)
            }
        }
    }
}
