package com.spacetec.diagnostic.vci

import android.util.Log
import com.spacetec.diagnostic.protocol.ProtocolType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * OBDLink adapter implementation with advanced features
 * Supports OBDLink MX+, MX WiFi, LX, SX, and other OBDLink products
 */
class OBDLinkAdapter : ELM327Adapter(), OBDLinkFeatures {

    companion object {
        private const val TAG = "OBDLinkAdapter"

        // OBDLink specific AT commands
        private const val CMD_BATTERY_VOLTAGE = "ATRV"
        private const val CMD_SLEEP_MODE = "ATSM"
        private const val CMD_LOW_POWER = "ATLP"
        private const val CMD_TEMPERATURE = "ATCT"
        private const val CMD_DEVICE_ID = "ATI"
        private const val CMD_FIRMWARE_VERSION = "AT@1"
        private const val CMD_SIGNAL_QUALITY = "ATCS"

        // STN specific commands (OBDLink uses STN chips)
        private const val CMD_AUTO_FORMAT = "STCAF"
        private const val CMD_EXTENDED_ADDR = "STCEA"
        private const val CMD_PROGRAM_PARAM = "STPX"
        private const val CMD_VOLTAGE_MEASURE = "STMV"
    }

    private var isSTNChip = false
    private var deviceModel = ""

    override fun getAdapterInfo(): AdapterInfo {
        return AdapterInfo(
            name = "OBDLink",
            manufacturer = "ScanTool.net",
            model = deviceModel.ifEmpty { "OBDLink MX+" },
            serialNumber = "UNKNOWN",
            firmwareVersion = "2.0+",
            hardwareVersion = "1.0",
            supportedProtocols = getSupportedProtocols()
        )
    }

    override fun getAdapterCapabilities(): AdapterCapabilities {
        return AdapterCapabilities(
            canBus = true,
            kLine = true,
            jLine = false,
            swCan = true, // OBDLink MX+ supports SW-CAN
            msCan = true, // OBDLink MX+ supports MS-CAN
            hsCan = true,
            canFd = false,
            doip = false,
            flexRay = false,
            most = false,
            lin = false,
            ethernet = false,
            j1939 = true, // Professional models support J1939
            j1708 = false,
            iso14230 = true,
            iso9141 = true,
            j1850pwm = true,
            j1850vpw = true,
            maxBaudRate = 2000000, // OBDLink MX+ supports up to 2Mbps
            voltageReading = true, // Battery voltage monitoring
            currentReading = false,
            resistanceReading = false,
            oscilloscope = false,
            signalGenerator = false,
            programmingVoltage = false
        )
    }

    override suspend fun connect(device: Any, protocol: ProtocolType): Boolean = withContext(Dispatchers.IO) {
        val connected = super.connect(device, protocol)

        if (connected) {
            // Detect if this is an STN-based OBDLink device
            detectOBDLinkModel()
        }

        return@withContext connected
    }

    private suspend fun detectOBDLinkModel() = withContext(Dispatchers.IO) {
        try {
            // Get device info
            val deviceInfo = sendCommand("ATI")

            when {
                deviceInfo.contains("STN1110") -> {
                    isSTNChip = true
                    deviceModel = "OBDLink MX"
                }
                deviceInfo.contains("STN1130") -> {
                    isSTNChip = true
                    deviceModel = "OBDLink LX"
                }
                deviceInfo.contains("STN1150") || deviceInfo.contains("STN1151") -> {
                    isSTNChip = true
                    deviceModel = "OBDLink MX+"
                }
                deviceInfo.contains("STN1155") -> {
                    isSTNChip = true
                    deviceModel = "OBDLink SX"
                }
                deviceInfo.contains("STN2120") -> {
                    isSTNChip = true
                    deviceModel = "OBDLink HD"
                }
                else -> {
                    deviceModel = "OBDLink Generic"
                }
            }

            Log.i(TAG, "Detected OBDLink model: $deviceModel (STN chip: $isSTNChip)")

            // Enable advanced features if STN chip detected
            if (isSTNChip) {
                enableSTNFeatures()
            } else {
                Log.d(TAG, "Non-STN chip detected, using basic features")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to detect OBDLink model: ${e.message}")
        }
    }

    private suspend fun enableSTNFeatures() = withContext(Dispatchers.IO) {
        try {
            // Enable CAN auto-formatting for easier parsing
            sendCommand("STCAF1")

            // Set optimal timeouts
            sendCommand("STPTO 50") // Program parameter timeout
            sendCommand("AT ST FF") // Max timeout for OBD requests

            // Enable all warning messages
            sendCommand("STWM F")

            Log.i(TAG, "STN features enabled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enable STN features: ${e.message}")
        }
    }

    // OBDLink specific features implementation

    override suspend fun getBatteryVoltage(): Double = withContext(Dispatchers.IO) {
        try {
            val response = sendCommand(CMD_BATTERY_VOLTAGE)
            // Response format: "12.8V"
            val voltage = response.replace("V", "").trim().toDoubleOrNull()
            voltage ?: 0.0
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get battery voltage: ${e.message}")
            0.0
        }
    }

    override suspend fun setDataLogging(enabled: Boolean): Unit = withContext(Dispatchers.IO) {
        try {
            // OBDLink data logging is typically controlled via their app/SDK
            // This is a placeholder for the feature
            Log.d(TAG, "Data logging ${if (enabled) "enabled" else "disabled"}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set data logging: ${e.message}")
        }
    }

    override suspend fun getAdapterTemperature(): Double = withContext(Dispatchers.IO) {
        try {
            if (isSTNChip) {
                val response = sendCommand(CMD_TEMPERATURE)
                // Parse temperature from response
                val temp = response.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
                temp ?: 0.0
            } else {
                0.0 // Not supported on non-STN devices
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get adapter temperature: ${e.message}")
            0.0
        }
    }

    override suspend fun sleepMode(enabled: Boolean): Unit = withContext(Dispatchers.IO) {
        try {
            val cmd = if (enabled) "${CMD_SLEEP_MODE}1" else "${CMD_SLEEP_MODE}0"
            sendCommand(cmd)
            Log.d(TAG, "Sleep mode ${if (enabled) "enabled" else "disabled"}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set sleep mode: ${e.message}")
        }
    }

    override suspend fun setLowPowerMode(enabled: Boolean): Unit = withContext(Dispatchers.IO) {
        try {
            if (isSTNChip) {
                val cmd = if (enabled) "${CMD_LOW_POWER}1" else "${CMD_LOW_POWER}0"
                sendCommand(cmd)
                Log.d(TAG, "Low power mode ${if (enabled) "enabled" else "disabled"}")
            } else {
                Log.d(TAG, "Low power mode not supported on this device")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set low power mode: ${e.message}")
        }
    }

    override suspend fun getSignalQuality(): Int = withContext(Dispatchers.IO) {
        try {
            if (isSTNChip) {
                val response = sendCommand(CMD_SIGNAL_QUALITY)
                // Parse signal quality percentage
                val quality = response.filter { it.isDigit() }.toIntOrNull()
                quality ?: 0
            } else {
                -1 // Not supported
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get signal quality: ${e.message}")
            -1
        }
    }

    // Enhanced features for professional use

    suspend fun setCANFilters(filters: List<CanFilter>) = withContext(Dispatchers.IO) {
        if (!isSTNChip) return@withContext

        try {
            // Clear existing filters
            sendCommand("STFAC")

            // Add new filters
            filters.forEach { filter ->
                val cmd = if (filter.extended) {
                    "STFAP ${filter.id.toString(16)},${filter.mask.toString(16)}"
                } else {
                    "STFCP ${filter.id.toString(16)},${filter.mask.toString(16)}"
                }
                sendCommand(cmd)
            }

            // Enable filters
            sendCommand("STFA")

            Log.d(TAG, "Set ${filters.size} CAN filters")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set CAN filters: ${e.message}")
        }
    }

    suspend fun performJ1939Request(pgn: Int, data: ByteArray = byteArrayOf()): ByteArray = withContext(Dispatchers.IO) {
        if (!deviceModel.contains("HD") && !deviceModel.contains("MX+")) {
            throw UnsupportedOperationException("J1939 only supported on HD and MX+ models")
        }

        try {
            // Format J1939 request
            val pgnHex = pgn.toString(16).padStart(4, '0')
            val dataHex = data.joinToString("") { "%02X".format(it) }
            val response = sendCommand("$pgnHex$dataHex")

            // Parse response
            response.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } catch (e: Exception) {
            Log.e(TAG, "J1939 request failed: ${e.message}")
            byteArrayOf()
        }
    }

    // Multi-ECU simultaneous requests (OBDLink MX+ feature)
    suspend fun readMultipleECUs(pids: List<Int>): Map<Int, List<LiveDataResponse>> = withContext(Dispatchers.IO) {
        if (!deviceModel.contains("MX+")) {
            // Fall back to single ECU mode
            return@withContext mapOf(0 to pids.map { readLiveData(it) })
        }

        try {
            // Enable multi-ECU mode
            sendCommand("STME")

            val results = mutableMapOf<Int, MutableList<LiveDataResponse>>()

            pids.forEach { pid ->
                val pidHex = pid.toString(16).padStart(2, '0')
                val response = sendCommand("01$pidHex")

                // Parse multi-ECU response
                // Format: <ECU_ID>:<DATA>
                response.split(";").forEach { ecuResponse ->
                    if (ecuResponse.contains(":")) {
                        val parts = ecuResponse.split(":")
                        val ecuId = parts[0].toIntOrNull() ?: 0
                        val data = parseLiveData(parts[1], pid)

                        results.getOrPut(ecuId) { mutableListOf() }
                            .add(LiveDataResponse(pid, data, "", byteArrayOf()))
                    }
                }
            }

            // Disable multi-ECU mode
            sendCommand("STMD")

            results
        } catch (e: Exception) {
            Log.e(TAG, "Multi-ECU read failed: ${e.message}")
            emptyMap()
        }
    }

    private fun parseLiveData(response: String, pid: Int): Double {
        // Implementation would parse based on PID
        return 0.0
    }
}
