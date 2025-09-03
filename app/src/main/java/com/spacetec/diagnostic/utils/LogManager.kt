package com.spacetec.diagnostic.utils

import android.content.Context
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

object LogManager {

    enum class LogLevel {
        DEBUG, INFO, WARNING, ERROR, USB_DATA
    }

    data class LogEntry(
        val timestamp: Long = System.currentTimeMillis(),
        val level: LogLevel,
        val tag: String,
        val message: String,
        val data: String? = null
    ) {
        fun getFormattedTime(): String {
            return SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(timestamp))
        }
    }

    private const val MAX_LOG_ENTRIES = 1000
    private val logQueue = ConcurrentLinkedQueue<LogEntry>()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs = _logs.asStateFlow()

    private val _isLoggingEnabled = MutableStateFlow(true)
    val isLoggingEnabled = _isLoggingEnabled.asStateFlow()

    private var logFile: File? = null
    private var fileWriter: FileWriter? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    fun log(level: LogLevel, tag: String, message: String, data: String? = null) {
        if (!_isLoggingEnabled.value) return

        val entry = LogEntry(level = level, tag = tag, message = message, data = data)

        // Add to queue
        logQueue.offer(entry)

        // Maintain max size
        while (logQueue.size > MAX_LOG_ENTRIES) {
            logQueue.poll()
        }

        // Update flow
        _logs.value = logQueue.toList()

        // Also log to Android logcat
        when (level) {
            LogLevel.DEBUG -> android.util.Log.d(tag, message)
            LogLevel.INFO -> android.util.Log.i(tag, message)
            LogLevel.WARNING -> android.util.Log.w(tag, message)
            LogLevel.ERROR -> android.util.Log.e(tag, message)
            LogLevel.USB_DATA -> android.util.Log.v("USB_$tag", message)
        }

        // Write to file
        writeToFile(entry)
    }

    fun debug(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)
    fun info(tag: String, message: String) = log(LogLevel.INFO, tag, message)
    fun warning(tag: String, message: String) = log(LogLevel.WARNING, tag, message)
    fun error(tag: String, message: String) = log(LogLevel.ERROR, tag, message)
    fun usbData(tag: String, message: String, data: String? = null) = log(LogLevel.USB_DATA, tag, message, data)

    fun clear() {
        logQueue.clear()
        _logs.value = emptyList()
    }

    fun setLoggingEnabled(enabled: Boolean) {
        _isLoggingEnabled.value = enabled
    }

    fun exportLogs(): String {
        val builder = StringBuilder()
        builder.append("SpaceTec Diagnostic Logs - ${Date()}\n")
        builder.append("=".repeat(80) + "\n\n")

        logQueue.forEach { entry ->
            builder.append("[${entry.getFormattedTime()}] ")
            builder.append("[${entry.level}] ")
            builder.append("${entry.tag}: ${entry.message}")
            if (entry.data != null) {
                builder.append("\nData: ${entry.data}")
            }
            builder.append("\n")
        }

        return builder.toString()
    }

    fun filterLogs(level: LogLevel? = null, tag: String? = null): List<LogEntry> {
        return logQueue.filter { entry ->
            (level == null || entry.level == level) &&
                (tag == null || entry.tag.contains(tag, ignoreCase = true))
        }
    }

    fun initializeFileLogging(context: Context) {
        try {
            val logsDir = File(context.filesDir, "logs")
            if (!logsDir.exists()) {
                logsDir.mkdirs()
            }

            val fileName = "spacetec_log_${dateFormat.format(Date())}.txt"
            logFile = File(logsDir, fileName)

            // Append to existing file or create new
            fileWriter = FileWriter(logFile, true)

            // Write header if file is new
            if (logFile?.length() == 0L) {
                fileWriter?.write("SpaceTec Diagnostic Log - ${Date()}\n")
                fileWriter?.write("=".repeat(80) + "\n\n")
                fileWriter?.flush()
            }

            info("LogManager", "File logging initialized: ${logFile?.absolutePath}")
        } catch (e: Exception) {
            android.util.Log.e("LogManager", "Failed to initialize file logging", e)
        }
    }

    private fun writeToFile(entry: LogEntry) {
        try {
            fileWriter?.let { writer ->
                val logLine = "[${timeFormat.format(Date(entry.timestamp))}] [${entry.level}] ${entry.tag}: ${entry.message}\n"
                writer.write(logLine)
                if (entry.data != null) {
                    writer.write("  Data: ${entry.data}\n")
                }
                writer.flush()
            }
        } catch (e: Exception) {
            android.util.Log.e("LogManager", "Failed to write to log file", e)
        }
    }

    suspend fun getLogFiles(context: Context): List<File> = withContext(Dispatchers.IO) {
        val logsDir = File(context.filesDir, "logs")
        if (logsDir.exists()) {
            logsDir.listFiles { file -> file.name.endsWith(".txt") }?.toList() ?: emptyList()
        } else {
            emptyList()
        }
    }

    suspend fun readLogFile(file: File): String = withContext(Dispatchers.IO) {
        try {
            file.readText()
        } catch (e: Exception) {
            "Error reading log file: ${e.message}"
        }
    }

    suspend fun deleteLogFile(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            file.delete()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteOldLogs(context: Context, daysToKeep: Int = 7) = withContext(Dispatchers.IO) {
        val logsDir = File(context.filesDir, "logs")
        if (logsDir.exists()) {
            val cutoffTime = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)
            logsDir.listFiles { file -> file.name.endsWith(".txt") && file.lastModified() < cutoffTime }?.forEach { file ->
                file.delete()
            }
        }
    }

    fun closeFileLogging() {
        try {
            fileWriter?.close()
            fileWriter = null
            logFile = null
        } catch (e: Exception) {
            android.util.Log.e("LogManager", "Error closing log file", e)
        }
    }
}
