package com.spacetec.diagnostic.utils

import android.content.Context
import android.os.Environment
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.spacetec.diagnostic.obd.OBD2PIDs
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import timber.log.Timber

/**
 * Data logger for OBD2 diagnostic data
 * Supports CSV and JSON export formats
 */
class DataLogger(private val context: Context) {

    private var currentSession: LogSession? = null
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    private val timestampFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    data class LogSession(
        val sessionId: String = UUID.randomUUID().toString(),
        val startTime: Long = System.currentTimeMillis(),
        var endTime: Long? = null,
        val vehicleInfo: VehicleInfo? = null,
        val dataPoints: MutableList<DataPoint> = mutableListOf()
    )

    data class VehicleInfo(
        val vin: String? = null,
        val make: String? = null,
        val model: String? = null,
        val year: Int? = null
    )

    data class DataPoint(
        val timestamp: Long = System.currentTimeMillis(),
        val pid: Int,
        val pidName: String,
        val value: Double,
        val unit: String,
        val rawBytes: String? = null
    )

    fun startSession(vehicleInfo: VehicleInfo? = null) {
        if (currentSession != null) {
            Timber.w("Previous session not properly closed, closing now")
            stopSession()
        }

        currentSession = LogSession(vehicleInfo = vehicleInfo)
        Timber.i("Started new logging session: ${currentSession?.sessionId}")
    }

    fun stopSession() {
        currentSession?.let { session ->
            session.endTime = System.currentTimeMillis()
            saveSession(session)
            Timber.i("Stopped logging session: ${session.sessionId}")
        }
        currentSession = null
    }

    fun logData(pid: Int, value: Double, rawBytes: ByteArray? = null) {
        val session = currentSession ?: run {
            Timber.w("No active session, starting new one")
            startSession()
            currentSession!!
        }

        val pidDef = OBD2PIDs.getPIDById(pid)
        val dataPoint = DataPoint(
            pid = pid,
            pidName = pidDef?.name ?: "Unknown PID",
            value = value,
            unit = pidDef?.units ?: "",
            rawBytes = rawBytes?.joinToString(" ") { "%02X".format(it) }
        )

        session.dataPoints.add(dataPoint)
    }

    fun logCustomPID(pidName: String, value: Double, unit: String) {
        val session = currentSession ?: run {
            startSession()
            currentSession!!
        }

        val dataPoint = DataPoint(
            pid = -1, // Custom PID
            pidName = pidName,
            value = value,
            unit = unit
        )

        session.dataPoints.add(dataPoint)
    }

    fun exportToCSV(): File {
        val session = currentSession?.copy() ?: getLastSession()
        val fileName = "obd2_log_${dateFormatter.format(Date(session.startTime))}.csv"
        val file = File(getLogsDirectory(), fileName)

        FileWriter(file).use { writer ->
            // Write header
            writer.append("Timestamp,PID,Name,Value,Unit,Raw Bytes\n")

            // Write vehicle info if available
            session.vehicleInfo?.let { info ->
                writer.append("# Vehicle Info\n")
                writer.append("# VIN: ${info.vin ?: "Unknown"}\n")
                writer.append("# Make: ${info.make ?: "Unknown"}\n")
                writer.append("# Model: ${info.model ?: "Unknown"}\n")
                writer.append("# Year: ${info.year ?: "Unknown"}\n")
                writer.append("#\n")
            }

            // Write data points
            session.dataPoints.forEach { point ->
                writer.append("${timestampFormatter.format(Date(point.timestamp))},")
                writer.append("${point.pid},")
                writer.append("\"${point.pidName}\",")
                writer.append("${point.value},")
                writer.append("${point.unit},")
                writer.append("${point.rawBytes ?: ""}\n")
            }
        }

        Timber.i("Exported session to CSV: ${file.absolutePath}")
        return file
    }

    fun exportToJSON(): File {
        val session = currentSession?.copy() ?: getLastSession()
        val fileName = "obd2_log_${dateFormatter.format(Date(session.startTime))}.json"
        val file = File(getLogsDirectory(), fileName)

        FileWriter(file).use { writer ->
            gson.toJson(session, writer)
        }

        Timber.i("Exported session to JSON: ${file.absolutePath}")
        return file
    }

    fun exportToCustomFormat(formatter: (LogSession) -> String, extension: String): File {
        val session = currentSession?.copy() ?: getLastSession()
        val fileName = "obd2_log_${dateFormatter.format(Date(session.startTime))}.$extension"
        val file = File(getLogsDirectory(), fileName)

        FileWriter(file).use { writer ->
            writer.write(formatter(session))
        }

        return file
    }

    fun getSessions(): List<LogSession> {
        val sessions = mutableListOf<LogSession>()
        val logsDir = getLogsDirectory()

        logsDir.listFiles { file ->
            file.extension == "json"
        }?.forEach { file ->
            try {
                val session = gson.fromJson(file.readText(), LogSession::class.java)
                sessions.add(session)
            } catch (e: Exception) {
                Timber.e(e, "Failed to load session from ${file.name}")
            }
        }

        return sessions.sortedByDescending { it.startTime }
    }

    fun deleteSession(sessionId: String) {
        val logsDir = getLogsDirectory()
        logsDir.listFiles { file ->
            file.name.contains(sessionId)
        }?.forEach { file ->
            file.delete()
            Timber.i("Deleted session file: ${file.name}")
        }
    }

    fun getSessionStatistics(session: LogSession): SessionStatistics {
        val duration = (session.endTime ?: System.currentTimeMillis()) - session.startTime
        val pidGroups = session.dataPoints.groupBy { it.pid }

        val pidStats = pidGroups.map { (pid, points) ->
            val values = points.map { it.value }
            PIDStatistics(
                pid = pid,
                pidName = points.firstOrNull()?.pidName ?: "Unknown",
                count = points.size,
                min = values.minOrNull() ?: 0.0,
                max = values.maxOrNull() ?: 0.0,
                average = values.average(),
                unit = points.firstOrNull()?.unit ?: ""
            )
        }

        return SessionStatistics(
            sessionId = session.sessionId,
            duration = duration,
            totalDataPoints = session.dataPoints.size,
            pidStatistics = pidStats
        )
    }

    data class SessionStatistics(
        val sessionId: String,
        val duration: Long,
        val totalDataPoints: Int,
        val pidStatistics: List<PIDStatistics>
    )

    data class PIDStatistics(
        val pid: Int,
        val pidName: String,
        val count: Int,
        val min: Double,
        val max: Double,
        val average: Double,
        val unit: String
    )

    private fun saveSession(session: LogSession) {
        val fileName = "session_${session.sessionId}.json"
        val file = File(getLogsDirectory(), fileName)

        FileWriter(file).use { writer ->
            gson.toJson(session, writer)
        }

        Timber.i("Saved session to: ${file.absolutePath}")
    }

    private fun getLastSession(): LogSession {
        return getSessions().firstOrNull() ?: LogSession()
    }

    private fun getLogsDirectory(): File {
        val logsDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
            "OBD2_Logs"
        )

        if (!logsDir.exists()) {
            logsDir.mkdirs()
        }

        return logsDir
    }

    /**
     * Export session data in Torque Pro compatible CSV format
     */
    fun exportToTorqueFormat(session: LogSession = currentSession ?: getLastSession()): File {
        val fileName = "torque_log_${dateFormatter.format(Date(session.startTime))}.csv"
        val file = File(getLogsDirectory(), fileName)

        FileWriter(file).use { writer ->
            // Torque Pro format header
            writer.append("GPS Time,Device Time,")

            // Add PID headers
            val pids = session.dataPoints.map { it.pid }.distinct()
            pids.forEach { pid ->
                val pidDef = OBD2PIDs.getPIDById(pid)
                writer.append("${pidDef?.name ?: "PID_$pid"},")
            }
            writer.append("\n")

            // Group data by timestamp
            val timeGroups = session.dataPoints.groupBy { it.timestamp }

            timeGroups.forEach { (timestamp, points) ->
                writer.append("${timestampFormatter.format(Date(timestamp))},")
                writer.append("$timestamp,")

                // Write values for each PID
                pids.forEach { pid ->
                    val value = points.find { it.pid == pid }?.value
                    writer.append("${value ?: ""},")
                }
                writer.append("\n")
            }
        }

        return file
    }
}
