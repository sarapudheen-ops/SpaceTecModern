package com.spacetec.diagnostic.core

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.vci.UniversalVCIManager
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * Comprehensive Live Data and DTC Manager
 * Handles real-time data streaming and diagnostic trouble code operations
 */
class LiveDataDTCManager(
    private val context: Context,
    private val vciManager: UniversalVCIManager
) {

    companion object {
        private const val TAG = "LiveDataDTCManager"
    }

    data class LiveDataParameter(
        val pid: String,
        val name: String,
        val value: String,
        val unit: String,
        val timestamp: Long = System.currentTimeMillis(),
        val ecuAddress: String = "01"
    )

    data class DTCInfo(
        val code: String,
        val description: String,
        val status: DTCStatus,
        val ecuAddress: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    enum class DTCStatus {
        ACTIVE,
        PENDING,
        PERMANENT,
        HISTORY
    }

    private val _liveDataFlow = MutableStateFlow<List<LiveDataParameter>>(emptyList())
    val liveDataFlow: Flow<List<LiveDataParameter>> = _liveDataFlow

    private val standardPIDs = mapOf(
        "01" to Pair("Monitor Status", ""),
        "03" to Pair("Fuel System Status", ""),
        "04" to Pair("Engine Load", "%"),
        "05" to Pair("Coolant Temperature", "°C"),
        "06" to Pair("Short Term Fuel Trim Bank 1", "%"),
        "07" to Pair("Long Term Fuel Trim Bank 1", "%"),
        "0B" to Pair("Intake Manifold Pressure", "kPa"),
        "0C" to Pair("Engine RPM", "rpm"),
        "0D" to Pair("Vehicle Speed", "km/h"),
        "0E" to Pair("Timing Advance", "°"),
        "0F" to Pair("Intake Air Temperature", "°C"),
        "10" to Pair("MAF Air Flow Rate", "g/s"),
        "11" to Pair("Throttle Position", "%"),
        "1F" to Pair("Run Time Since Start", "s"),
        "21" to Pair("Distance with MIL On", "km"),
        "2F" to Pair("Fuel Tank Level", "%"),
        "33" to Pair("Barometric Pressure", "kPa"),
        "42" to Pair("Control Module Voltage", "V"),
        "43" to Pair("Absolute Load Value", "%"),
        "44" to Pair("Fuel/Air Commanded Equivalence Ratio", ""),
        "45" to Pair("Relative Throttle Position", "%"),
        "46" to Pair("Ambient Air Temperature", "°C"),
        "47" to Pair("Absolute Throttle Position B", "%"),
        "49" to Pair("Accelerator Pedal Position D", "%"),
        "4A" to Pair("Accelerator Pedal Position E", "%"),
        "4C" to Pair("Commanded Throttle Actuator", "%"),
        "5C" to Pair("Engine Oil Temperature", "°C"),
        "5E" to Pair("Engine Fuel Rate", "L/h")
    )

    /**
     * Start live data streaming for specified PIDs
     */
    fun startLiveDataStream(pids: List<String>, intervalMs: Long = 1000): Flow<List<LiveDataParameter>> = flow {
        while (true) {
            try {
                val liveData = readMultiplePIDs(pids)
                _liveDataFlow.value = liveData
                emit(liveData)
                kotlinx.coroutines.delay(intervalMs)
            } catch (e: Exception) {
                Log.e(TAG, "Live data stream error: ${e.message}")
                emit(emptyList())
            }
        }
    }

    /**
     * Read multiple PIDs at once
     */
    suspend fun readMultiplePIDs(pids: List<String>): List<LiveDataParameter> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LiveDataParameter>()

        pids.forEach { pid ->
            try {
                val response = vciManager.sendOBDCommand("01$pid")
                if (response != null && response.startsWith("41")) {
                    val value = parsePIDResponse(pid, response)
                    val pidInfo = standardPIDs[pid] ?: Pair("Unknown PID $pid", "")

                    results.add(
                        LiveDataParameter(
                            pid = pid,
                            name = pidInfo.first,
                            value = value,
                            unit = pidInfo.second
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error reading PID $pid: ${e.message}")
            }
        }

        results
    }

    /**
     * Parse PID response based on PID type
     */
    private fun parsePIDResponse(pid: String, response: String): String {
        return try {
            val data = response.substring(4) // Remove "41XX" prefix

            when (pid) {
                "04" -> { // Engine Load
                    val value = data.substring(0, 2).toInt(16)
                    String.format("%.1f", value * 100.0 / 255.0)
                }
                "05" -> { // Coolant Temperature
                    val value = data.substring(0, 2).toInt(16)
                    (value - 40).toString()
                }
                "0C" -> { // Engine RPM
                    val a = data.substring(0, 2).toInt(16)
                    val b = data.substring(2, 4).toInt(16)
                    ((a * 256 + b) / 4).toString()
                }
                "0D" -> { // Vehicle Speed
                    data.substring(0, 2).toInt(16).toString()
                }
                "0F" -> { // Intake Air Temperature
                    val value = data.substring(0, 2).toInt(16)
                    (value - 40).toString()
                }
                "10" -> { // MAF Air Flow Rate
                    val a = data.substring(0, 2).toInt(16)
                    val b = data.substring(2, 4).toInt(16)
                    String.format("%.2f", (a * 256 + b) / 100.0)
                }
                "11" -> { // Throttle Position
                    val value = data.substring(0, 2).toInt(16)
                    String.format("%.1f", value * 100.0 / 255.0)
                }
                "1F" -> { // Run Time Since Start
                    val a = data.substring(0, 2).toInt(16)
                    val b = data.substring(2, 4).toInt(16)
                    (a * 256 + b).toString()
                }
                "2F" -> { // Fuel Tank Level
                    val value = data.substring(0, 2).toInt(16)
                    String.format("%.1f", value * 100.0 / 255.0)
                }
                "42" -> { // Control Module Voltage
                    val a = data.substring(0, 2).toInt(16)
                    val b = data.substring(2, 4).toInt(16)
                    String.format("%.3f", (a * 256 + b) / 1000.0)
                }
                "46" -> { // Ambient Air Temperature
                    val value = data.substring(0, 2).toInt(16)
                    (value - 40).toString()
                }
                "5C" -> { // Engine Oil Temperature
                    val value = data.substring(0, 2).toInt(16)
                    (value - 40).toString()
                }
                else -> {
                    // Generic hex to decimal conversion
                    data.substring(0, 2).toInt(16).toString()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing PID $pid response: ${e.message}")
            "Error"
        }
    }

    /**
     * Read all diagnostic trouble codes
     */
    suspend fun readAllDTCs(): List<DTCInfo> = withContext(Dispatchers.IO) {
        val allDTCs = mutableListOf<DTCInfo>()

        try {
            // Read stored DTCs (Service 03)
            val storedDTCs = readDTCsByService("03", DTCStatus.ACTIVE)
            allDTCs.addAll(storedDTCs)

            // Read pending DTCs (Service 07)
            val pendingDTCs = readDTCsByService("07", DTCStatus.PENDING)
            allDTCs.addAll(pendingDTCs)

            // Read permanent DTCs (Service 0A)
            val permanentDTCs = readDTCsByService("0A", DTCStatus.PERMANENT)
            allDTCs.addAll(permanentDTCs)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading DTCs: ${e.message}")
        }

        allDTCs
    }

    /**
     * Read DTCs by specific service
     */
    private suspend fun readDTCsByService(service: String, status: DTCStatus): List<DTCInfo> {
        return try {
            val response = vciManager.sendOBDCommand(service)
            if (response != null) {
                parseDTCResponse(response, status)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading DTCs with service $service: ${e.message}")
            emptyList()
        }
    }

    /**
     * Parse DTC response
     */
    private fun parseDTCResponse(response: String, status: DTCStatus): List<DTCInfo> {
        val dtcs = mutableListOf<DTCInfo>()

        try {
            val cleanResponse = response.replace(" ", "").replace("\r", "").replace("\n", "")

            if (cleanResponse.length >= 4) {
                val serviceResponse = cleanResponse.substring(0, 2)
                val numDTCs = cleanResponse.substring(2, 4).toInt(16)

                if (numDTCs > 0) {
                    val dtcData = cleanResponse.substring(4)

                    for (i in 0 until numDTCs) {
                        val startIndex = i * 4
                        if (startIndex + 3 < dtcData.length) {
                            val dtcHex = dtcData.substring(startIndex, startIndex + 4)
                            val dtcCode = formatDTCCode(dtcHex)
                            val description = getDTCDescription(dtcCode)

                            dtcs.add(
                                DTCInfo(
                                    code = dtcCode,
                                    description = description,
                                    status = status,
                                    ecuAddress = "01"
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing DTC response: ${e.message}")
        }

        return dtcs
    }

    /**
     * Format DTC code from hex
     */
    private fun formatDTCCode(hexCode: String): String {
        if (hexCode.length != 4) return hexCode

        val firstDigit = hexCode[0].toString().toInt(16)
        val prefix = when (firstDigit shr 2) {
            0 -> "P0"
            1 -> "P1"
            2 -> "P2"
            3 -> "P3"
            4 -> "B0"
            5 -> "B1"
            6 -> "B2"
            7 -> "B3"
            8 -> "C0"
            9 -> "C1"
            10 -> "C2"
            11 -> "C3"
            12 -> "U0"
            13 -> "U1"
            14 -> "U2"
            15 -> "U3"
            else -> "P0"
        }

        val remaining = (firstDigit and 0x03).toString() + hexCode.substring(1)
        return prefix + remaining
    }

    /**
     * Get DTC description
     */
    private fun getDTCDescription(dtcCode: String): String {
        // Basic DTC descriptions - in a real implementation, this would come from a database
        return when {
            dtcCode.startsWith("P0") -> when (dtcCode) {
                "P0100" -> "Mass or Volume Air Flow Circuit Malfunction"
                "P0101" -> "Mass or Volume Air Flow Circuit Range/Performance Problem"
                "P0102" -> "Mass or Volume Air Flow Circuit Low Input"
                "P0103" -> "Mass or Volume Air Flow Circuit High Input"
                "P0171" -> "System Too Lean (Bank 1)"
                "P0172" -> "System Too Rich (Bank 1)"
                "P0300" -> "Random/Multiple Cylinder Misfire Detected"
                "P0301" -> "Cylinder 1 Misfire Detected"
                "P0302" -> "Cylinder 2 Misfire Detected"
                "P0420" -> "Catalyst System Efficiency Below Threshold (Bank 1)"
                else -> "Powertrain Code - $dtcCode"
            }
            dtcCode.startsWith("B0") -> "Body Code - $dtcCode"
            dtcCode.startsWith("C0") -> "Chassis Code - $dtcCode"
            dtcCode.startsWith("U0") -> "Network Communication Code - $dtcCode"
            else -> "Unknown Code - $dtcCode"
        }
    }

    /**
     * Clear all DTCs
     */
    suspend fun clearAllDTCs(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = vciManager.sendOBDCommand("04")
            response?.startsWith("44") == true
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing DTCs: ${e.message}")
            false
        }
    }

    /**
     * Clear specific DTC (manufacturer specific)
     */
    suspend fun clearSpecificDTC(dtcCode: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            // This is manufacturer specific - example for VAG/Audi
            val response = vciManager.sendOBDCommand("14${dtcCodeToHex(dtcCode)}")
            response?.startsWith("54") == true
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing specific DTC $dtcCode: ${e.message}")
            false
        }
    }

    /**
     * Convert DTC code back to hex
     */
    private fun dtcCodeToHex(dtcCode: String): String {
        // Reverse of formatDTCCode - simplified implementation
        return when {
            dtcCode.startsWith("P0") -> dtcCode.substring(2).padStart(4, '0')
            dtcCode.startsWith("P1") -> "4" + dtcCode.substring(2).padStart(3, '0')
            dtcCode.startsWith("B0") -> "8" + dtcCode.substring(2).padStart(3, '0')
            dtcCode.startsWith("C0") -> "C" + dtcCode.substring(2).padStart(3, '0')
            dtcCode.startsWith("U0") -> "0" + dtcCode.substring(2).padStart(3, '0')
            else -> "0000"
        }
    }

    /**
     * Get freeze frame data for a specific DTC
     */
    suspend fun getFreezeFrameData(dtcCode: String): Map<String, String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = vciManager.sendOBDCommand("02${dtcCodeToHex(dtcCode)}")
            if (response != null && response.startsWith("42")) {
                parseFreezeFrameData(response)
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading freeze frame for $dtcCode: ${e.message}")
            emptyMap()
        }
    }

    /**
     * Parse freeze frame data
     */
    private fun parseFreezeFrameData(response: String): Map<String, String> {
        val freezeData = mutableMapOf<String, String>()

        try {
            // Simplified freeze frame parsing
            val data = response.substring(4)

            // Extract common freeze frame PIDs
            if (data.length >= 8) {
                freezeData["Engine RPM"] = parsePIDResponse("0C", "41" + data.substring(0, 4))
                freezeData["Vehicle Speed"] = parsePIDResponse("0D", "41" + data.substring(4, 6))
                // Add more freeze frame parameters as needed
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing freeze frame data: ${e.message}")
        }

        return freezeData
    }

    /**
     * Get readiness monitors status
     */
    suspend fun getReadinessMonitors(): Map<String, Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = vciManager.sendOBDCommand("0101")
            if (response != null && response.startsWith("4101")) {
                parseReadinessMonitors(response)
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading readiness monitors: ${e.message}")
            emptyMap()
        }
    }

    /**
     * Parse readiness monitors
     */
    private fun parseReadinessMonitors(response: String): Map<String, Boolean> {
        val monitors = mutableMapOf<String, Boolean>()

        try {
            val data = response.substring(4)
            if (data.length >= 8) {
                val byte1 = data.substring(0, 2).toInt(16)
                val byte2 = data.substring(2, 4).toInt(16)
                val byte3 = data.substring(4, 6).toInt(16)
                val byte4 = data.substring(6, 8).toInt(16)

                monitors["MIL Status"] = (byte1 and 0x80) != 0
                monitors["Misfire"] = (byte2 and 0x01) == 0
                monitors["Fuel System"] = (byte2 and 0x02) == 0
                monitors["Components"] = (byte2 and 0x04) == 0
                monitors["Catalyst"] = (byte3 and 0x01) == 0
                monitors["Heated Catalyst"] = (byte3 and 0x02) == 0
                monitors["Evaporative System"] = (byte3 and 0x04) == 0
                monitors["Secondary Air System"] = (byte3 and 0x08) == 0
                monitors["A/C Refrigerant"] = (byte3 and 0x10) == 0
                monitors["Oxygen Sensor"] = (byte3 and 0x20) == 0
                monitors["Oxygen Sensor Heater"] = (byte3 and 0x40) == 0
                monitors["EGR System"] = (byte3 and 0x80) == 0
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing readiness monitors: ${e.message}")
        }

        return monitors
    }
}
