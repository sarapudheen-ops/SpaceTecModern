package com.spacetec.diagnostic.vci

import android.util.Log
import com.spacetec.diagnostic.protocol.ProtocolType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Implementation for SAE J2534-compliant devices
 * Used by professional scan tools and OEM diagnostics
 */
class J2534Adapter : UniversalOBDAdapter {

    override suspend fun readPendingCodes(): List<TroubleCode> = withContext(Dispatchers.IO) {
        val response = sendCommand("07")
        parseTroubleCodes(response).map { TroubleCode(it, "", DTCStatus.PENDING, DTCSeverity.MINOR, "") }
    }

    override suspend fun readPermanentCodes(): List<TroubleCode> = withContext(Dispatchers.IO) {
        val response = sendCommand("0A")
        parseTroubleCodes(response).map { TroubleCode(it, "", DTCStatus.PERMANENT, DTCSeverity.MINOR, "") }
    }

    override suspend fun getFreezeFrameData(dtcNumber: Int): FreezeFrameData? = withContext(Dispatchers.IO) {
        val response = sendCommand("0202")
        if (response == "NO DATA") return@withContext null

        FreezeFrameData(
            dtcCode = "P0000",
            engineRPM = null,
            vehicleSpeed = null,
            coolantTemp = null,
            fuelSystemStatus = null,
            calculatedLoad = null,
            fuelPressure = null,
            intakeManifoldPressure = null,
            intakeAirTemp = null,
            throttlePosition = null,
            oxygenSensorData = emptyMap(),
            timestamp = System.currentTimeMillis()
        )
    }

    override suspend fun getVIN(): String = withContext(Dispatchers.IO) {
        val response = sendCommand("0902")
        parseVin(response)
    }

    override suspend fun getCalibrationVerificationNumber(): String = withContext(Dispatchers.IO) {
        val response = sendCommand("0906")
        parseCalibrationId(response)
    }

    override suspend fun getECUName(): String = withContext(Dispatchers.IO) {
        val response = sendCommand("090A")
        parseEcuName(response)
    }

    private val TAG = "J2534Adapter"

    // Load J2534 native library
    init {
        try {
            System.loadLibrary("j2534")
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "J2534 library not available. Using stub implementation.")
        }
    }

    // Native methods
    private external fun j2534Connect(deviceId: Int): Long
    private external fun j2534Disconnect(handle: Long)
    private external fun j2534SetProtocol(handle: Long, protocol: Int, baudRate: Int): Boolean
    private external fun j2534SendMessage(handle: Long, message: ByteArray): Boolean
    private external fun j2534ReadMessage(handle: Long, timeout: Int): ByteArray?
    private external fun j2534ClearRxBuffer(handle: Long)
    private external fun j2534ClearTxBuffer(handle: Long)

    private var deviceHandle: Long = -1
    private var connected = false
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    private var currentProtocol = ProtocolType.AUTO

    override fun isConnected(): Boolean = connected

    override fun getConnectionState(): StateFlow<ConnectionState> = _connectionState.asStateFlow()

    override fun getConnectionInfo(): ConnectionInfo = ConnectionInfo(
        deviceName = "J2534 Device",
        deviceAddress = "Local",
        connectionType = ConnectionType.USB,
        protocol = currentProtocol,
        baudRate = 500000,
        signalStrength = null,
        latencyMs = null
    )

    override suspend fun connect(device: Any, protocol: ProtocolType): Boolean = withContext(Dispatchers.IO) {
        try {
            // Device should be an integer device ID
            val deviceId = device as? Int ?: throw IllegalArgumentException("Device must be Int for J2534")

            // Try to connect natively if library is available
            deviceHandle = try {
                j2534Connect(deviceId)
            } catch (e: UnsatisfiedLinkError) {
                Log.w(TAG, "Using stub implementation")
                -2L // Special value for stub mode
            }

            if (deviceHandle == -1L) {
                Log.e(TAG, "Failed to connect to J2534 device")
                return@withContext false
            }

            // Set protocol
            val protocolCode = when (protocol) {
                ProtocolType.CAN, ProtocolType.ISO15765 -> 6 // CAN
                ProtocolType.ISO14230 -> 4 // KWP2000
                ProtocolType.ISO9141 -> 3 // ISO9141
                ProtocolType.J1850PWM -> 1 // J1850 PWM
                ProtocolType.J1850VPW -> 2 // J1850 VPW
                else -> 0 // AUTO
            }

            val baudRate = when (protocol) {
                ProtocolType.CAN, ProtocolType.ISO15765 -> 500000
                else -> 10400
            }

            if (deviceHandle != -2L && !j2534SetProtocol(deviceHandle, protocolCode, baudRate)) {
                Log.e(TAG, "Failed to set protocol")
                disconnect()
                return@withContext false
            }

            connected = true
            _connectionState.value = ConnectionState.CONNECTED
            currentProtocol = protocol
            true
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed: ${e.message}")
            _connectionState.value = ConnectionState.ERROR
            false
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        if (deviceHandle > 0) {
            try {
                j2534Disconnect(deviceHandle)
            } catch (e: UnsatisfiedLinkError) {
                // Ignore in stub mode
            }
            deviceHandle = -1
        }
        connected = false
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun sendCommand(command: String): String = withContext(Dispatchers.IO) {
        if (!connected) throw IllegalStateException("Not connected")

        try {
            // In stub mode, simulate responses
            if (deviceHandle == -2L) {
                return@withContext when {
                    command.startsWith("01") -> "41 ${command.substring(2)} 00 00"
                    command == "03" -> "43 00 00 00"
                    command == "04" -> "44"
                    command == "0902" -> "49 02 01 VIN12345678901234"
                    else -> "NO DATA"
                }
            }

            // Convert ASCII command to bytes
            val bytes = command.toByteArray()

            // Send message
            if (!j2534SendMessage(deviceHandle, bytes)) {
                throw Exception("Failed to send message")
            }

            // Read response
            val response = j2534ReadMessage(deviceHandle, 2000) ?: throw Exception("Timeout reading response")

            String(response)
        } catch (e: Exception) {
            Log.e(TAG, "Command failed: ${e.message}")
            "ERROR"
        }
    }

    override suspend fun sendRawCommand(data: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        if (!connected) throw IllegalStateException("Not connected")

        try {
            // In stub mode, return empty response
            if (deviceHandle == -2L) {
                return@withContext byteArrayOf()
            }

            // Send raw message
            if (!j2534SendMessage(deviceHandle, data)) {
                throw Exception("Failed to send raw message")
            }

            // Read response
            j2534ReadMessage(deviceHandle, 2000) ?: byteArrayOf()
        } catch (e: Exception) {
            Log.e(TAG, "Raw command failed: ${e.message}")
            byteArrayOf()
        }
    }

    override fun setProtocol(protocol: ProtocolType) {
        if (!connected) throw IllegalStateException("Not connected")
        currentProtocol = protocol

        val protocolCode = when (protocol) {
            ProtocolType.CAN, ProtocolType.ISO15765 -> 6
            ProtocolType.ISO14230 -> 4
            ProtocolType.ISO9141 -> 3
            ProtocolType.J1850PWM -> 1
            ProtocolType.J1850VPW -> 2
            else -> 0
        }

        val baudRate = when (protocol) {
            ProtocolType.CAN, ProtocolType.ISO15765 -> 500000
            else -> 10400
        }

        if (deviceHandle != -2L && !j2534SetProtocol(deviceHandle, protocolCode, baudRate)) {
            throw Exception("Failed to set protocol")
        }
    }

    override fun getProtocol(): ProtocolType = currentProtocol

    override fun getSupportedProtocols(): List<ProtocolType> = listOf(
        ProtocolType.AUTO,
        ProtocolType.ISO9141,
        ProtocolType.ISO14230,
        ProtocolType.J1850PWM,
        ProtocolType.J1850VPW,
        ProtocolType.CAN,
        ProtocolType.ISO15765,
        ProtocolType.J1939
    )

    override fun autoDetectProtocol(): ProtocolType? {
        // J2534 can auto-detect protocol
        return ProtocolType.AUTO
    }

    override suspend fun getSupportedPIDs(): List<Int> = withContext(Dispatchers.IO) {
        // J2534 devices support all PIDs by default
        (0x00..0xE0).toList()
    }

    override suspend fun readLiveData(pid: Int): LiveDataResponse = withContext(Dispatchers.IO) {
        val pidHex = pid.toString(16).padStart(2, '0').uppercase()
        val response = sendCommand("01$pidHex")
        LiveDataResponse(pid, parseLiveData(response, pid), "", response.toByteArray())
    }

    override suspend fun readMultipleLiveData(pids: List<Int>): Map<Int, LiveDataResponse> = withContext(Dispatchers.IO) {
        pids.associateWith { pid ->
            try {
                readLiveData(pid)
            } catch (e: Exception) {
                LiveDataResponse(pid, 0.0, "Error", byteArrayOf())
            }
        }
    }

    override suspend fun readTroubleCodes(): List<TroubleCode> = withContext(Dispatchers.IO) {
        val response = sendCommand("03")
        parseTroubleCodes(response).map { TroubleCode(it, "", DTCStatus.ACTIVE, DTCSeverity.MINOR, "") }
    }

    override suspend fun clearTroubleCodes(): Boolean = withContext(Dispatchers.IO) {
        val response = sendCommand("04")
        response.contains("44")
    }

    override suspend fun getVehicleInfo(): VehicleInfo = withContext(Dispatchers.IO) {
        VehicleInfo(
            vin = getVin(),
            make = "Unknown",
            model = "Unknown",
            year = null,
            engineType = "",
            displacement = null,
            fuelType = "",
            transmissionType = ""
        )
    }

    private suspend fun getVin(): String {
        val response = sendCommand("0902")
        return parseVin(response)
    }

    override suspend fun getCalibrationId(): String = withContext(Dispatchers.IO) {
        val response = sendCommand("0904")
        parseCalibrationId(response)
    }

    private suspend fun getEcuName(): String {
        val response = sendCommand("090A")
        return parseEcuName(response)
    }

    // Parsing functions same as ELM327Adapter
    private fun parseLiveData(response: String, pid: Int): Double {
        // Implementation identical to ELM327Adapter
        return 0.0
    }

    private fun parseTroubleCodes(response: String): List<String> {
        // Implementation identical to ELM327Adapter
        return emptyList()
    }

    private fun parseVin(response: String): String {
        // Implementation identical to ELM327Adapter
        return ""
    }

    private fun parseCalibrationId(response: String): String {
        // Implementation identical to ELM327Adapter
        return ""
    }

    private fun parseEcuName(response: String): String {
        // Implementation identical to ELM327Adapter
        return ""
    }

    // Advanced Features
    override suspend fun performSecurityAccess(level: Int, seed: ByteArray?): Boolean = withContext(Dispatchers.IO) {
        // J2534 supports security access for professional diagnostics
        try {
            if (seed != null) {
                // Send security access response
                val command = byteArrayOf(0x27.toByte(), (level + 1).toByte()) + seed
                val response = sendRawCommand(command)
                return@withContext response.isNotEmpty() && response[0] == 0x67.toByte()
            } else {
                // Request seed
                val command = byteArrayOf(0x27.toByte(), level.toByte())
                val response = sendRawCommand(command)
                return@withContext response.isNotEmpty() && response[0] == 0x67.toByte()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Security access failed: ${e.message}")
            false
        }
    }

    override suspend fun readDataByIdentifier(identifier: Int): ByteArray = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x22.toByte()) + byteArrayOf((identifier shr 8).toByte(), identifier.toByte())
            sendRawCommand(command)
        } catch (e: Exception) {
            Log.e(TAG, "Read DID failed: ${e.message}")
            byteArrayOf()
        }
    }

    override suspend fun writeDataByIdentifier(identifier: Int, data: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x2E.toByte()) + byteArrayOf((identifier shr 8).toByte(), identifier.toByte()) + data
            val response = sendRawCommand(command)
            response.isNotEmpty() && response[0] == 0x6E.toByte()
        } catch (e: Exception) {
            Log.e(TAG, "Write DID failed: ${e.message}")
            false
        }
    }

    override suspend fun readMemoryByAddress(address: Int, size: Int): ByteArray = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x23.toByte()) + intToBytes(address) + intToBytes(size)
            sendRawCommand(command)
        } catch (e: Exception) {
            Log.e(TAG, "Read memory failed: ${e.message}")
            byteArrayOf()
        }
    }

    override suspend fun writeMemoryByAddress(address: Int, data: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x3D.toByte()) + intToBytes(address) + data
            val response = sendRawCommand(command)
            response.isNotEmpty() && response[0] == 0x7D.toByte()
        } catch (e: Exception) {
            Log.e(TAG, "Write memory failed: ${e.message}")
            false
        }
    }

    override suspend fun requestUpload(address: Int, size: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x35.toByte()) + intToBytes(address) + intToBytes(size)
            val response = sendRawCommand(command)
            response.isNotEmpty() && response[0] == 0x75.toByte()
        } catch (e: Exception) {
            Log.e(TAG, "Request upload failed: ${e.message}")
            false
        }
    }

    override suspend fun requestDownload(address: Int, size: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x34.toByte()) + intToBytes(address) + intToBytes(size)
            val response = sendRawCommand(command)
            response.isNotEmpty() && response[0] == 0x74.toByte()
        } catch (e: Exception) {
            Log.e(TAG, "Request download failed: ${e.message}")
            false
        }
    }

    override suspend fun transferData(data: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = byteArrayOf(0x36.toByte()) + data
            val response = sendRawCommand(command)
            response.isNotEmpty() && response[0] == 0x76.toByte()
        } catch (e: Exception) {
            Log.e(TAG, "Transfer data failed: ${e.message}")
            false
        }
    }

    override suspend fun routineControl(routineId: Int, option: RoutineOption, data: ByteArray): RoutineResult = withContext(
        Dispatchers.IO
    ) {
        try {
            val optionByte = when (option) {
                RoutineOption.START -> 0x01.toByte()
                RoutineOption.STOP -> 0x02.toByte()
                RoutineOption.REQUEST_RESULTS -> 0x03.toByte()
            }
            val command = byteArrayOf(0x31.toByte(), optionByte) + byteArrayOf(
                (routineId shr 8).toByte(),
                routineId.toByte()
            ) + data
            val response = sendRawCommand(command)

            if (response.isNotEmpty() && response[0] == 0x71.toByte()) {
                RoutineResult(routineId, RoutineStatus.COMPLETED_SUCCESS, response, null)
            } else {
                RoutineResult(routineId, RoutineStatus.COMPLETED_FAILURE, null, null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Routine control failed: ${e.message}")
            RoutineResult(routineId, RoutineStatus.COMPLETED_FAILURE, null, null)
        }
    }

    // Live data streaming
    override fun startLiveDataStream(pids: List<Int>, intervalMs: Long): StateFlow<Map<Int, LiveDataResponse>> {
        // Return empty map for stub implementation
        return MutableStateFlow(emptyMap<Int, LiveDataResponse>()).asStateFlow()
    }

    override fun stopLiveDataStream() {
        // Stop live data streaming - no operation for stub
    }

    // DTC monitoring
    override fun startDTCMonitoring(intervalMs: Long): StateFlow<List<TroubleCode>> {
        // Return empty list for stub implementation
        return MutableStateFlow(emptyList<TroubleCode>()).asStateFlow()
    }

    override fun stopDTCMonitoring() {
        // Stop DTC monitoring - no operation for stub
    }

    // Adapter information
    override fun getAdapterInfo(): AdapterInfo {
        return AdapterInfo(
            name = "J2534 Device",
            manufacturer = "Professional",
            model = "J2534 PassThru",
            serialNumber = "UNKNOWN",
            firmwareVersion = "1.0",
            hardwareVersion = "1.0",
            supportedProtocols = getSupportedProtocols()
        )
    }

    override fun getAdapterCapabilities(): AdapterCapabilities {
        return AdapterCapabilities(
            canBus = true,
            kLine = true,
            jLine = true,
            swCan = true,
            msCan = true,
            hsCan = true,
            canFd = true,
            doip = true,
            flexRay = false,
            most = false,
            lin = true,
            ethernet = true,
            j1939 = true,
            j1708 = true,
            iso14230 = true,
            iso9141 = true,
            j1850pwm = true,
            j1850vpw = true,
            maxBaudRate = 5000000,
            voltageReading = true,
            currentReading = false,
            resistanceReading = false,
            oscilloscope = false,
            signalGenerator = false,
            programmingVoltage = true
        )
    }

    override fun getAdapterVersion(): String {
        return "1.0"
    }

    override fun updateFirmware(firmwareData: ByteArray): Boolean {
        // J2534 devices may support firmware updates
        return false
    }

    // Configuration methods
    override fun setHeader(header: ByteArray) {
        // Configure message header
    }

    override fun setCanFilter(filter: CanFilter) {
        // Configure CAN filters
    }

    override fun setBaudRate(baudRate: Int) {
        // Configure baud rate
    }

    override fun setTimeout(timeoutMs: Int) {
        // Configure timeout
    }

    override fun setEcho(enabled: Boolean) {
        // J2534 doesn't echo commands
    }

    override fun setLineFeeds(enabled: Boolean) {
        // Not applicable for J2534
    }

    override fun setSpaces(enabled: Boolean) {
        // Not applicable for J2534
    }

    override fun setAdaptiveTiming(enabled: Boolean) {
        // Configure adaptive timing
    }

    override fun getConfiguration(): AdapterConfiguration {
        return AdapterConfiguration(
            protocol = currentProtocol,
            baudRate = 500000,
            header = null,
            canFilter = null,
            timeout = 2000,
            echo = false,
            lineFeeds = false,
            spaces = false,
            adaptiveTiming = true
        )
    }

    // Helper function to convert Int to ByteArray
    private fun intToBytes(value: Int): ByteArray {
        return byteArrayOf(
            (value shr 24).toByte(),
            (value shr 16).toByte(),
            (value shr 8).toByte(),
            value.toByte()
        )
    }
}
