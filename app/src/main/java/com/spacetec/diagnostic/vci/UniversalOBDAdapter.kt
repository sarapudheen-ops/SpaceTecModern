package com.spacetec.diagnostic.vci

import com.spacetec.diagnostic.protocol.ProtocolType
import kotlinx.coroutines.flow.StateFlow

/**
 * Enhanced Universal interface for OBD2 scanners with professional features
 */
interface UniversalOBDAdapter {
    // Connection Management
    suspend fun connect(device: Any, protocol: ProtocolType = ProtocolType.AUTO): Boolean
    suspend fun disconnect()
    fun isConnected(): Boolean
    fun getConnectionState(): StateFlow<ConnectionState>
    fun getConnectionInfo(): ConnectionInfo

    // Protocol Management
    fun setProtocol(protocol: ProtocolType)
    fun getProtocol(): ProtocolType
    fun getSupportedProtocols(): List<ProtocolType>
    fun autoDetectProtocol(): ProtocolType?

    // Basic OBD Commands
    suspend fun sendCommand(command: String): String
    suspend fun sendRawCommand(data: ByteArray): ByteArray

    // Diagnostic Functions
    suspend fun getSupportedPIDs(): List<Int>
    suspend fun readLiveData(pid: Int): LiveDataResponse
    suspend fun readMultipleLiveData(pids: List<Int>): Map<Int, LiveDataResponse>
    suspend fun readTroubleCodes(): List<TroubleCode>
    suspend fun readPendingCodes(): List<TroubleCode>
    suspend fun readPermanentCodes(): List<TroubleCode>
    suspend fun clearTroubleCodes(): Boolean
    suspend fun getFreezeFrameData(dtcNumber: Int = 0): FreezeFrameData?

    // Vehicle Information
    suspend fun getVehicleInfo(): VehicleInfo
    suspend fun getVIN(): String
    suspend fun getCalibrationId(): String
    suspend fun getCalibrationVerificationNumber(): String
    suspend fun getECUName(): String

    // Advanced Features
    suspend fun performSecurityAccess(level: Int, seed: ByteArray? = null): Boolean
    suspend fun readDataByIdentifier(identifier: Int): ByteArray
    suspend fun writeDataByIdentifier(identifier: Int, data: ByteArray): Boolean
    suspend fun readMemoryByAddress(address: Int, size: Int): ByteArray
    suspend fun writeMemoryByAddress(address: Int, data: ByteArray): Boolean
    suspend fun requestUpload(address: Int, size: Int): Boolean
    suspend fun requestDownload(address: Int, size: Int): Boolean
    suspend fun transferData(data: ByteArray): Boolean
    suspend fun routineControl(routineId: Int, option: RoutineOption, data: ByteArray = byteArrayOf()): RoutineResult

    // Monitoring and Streaming
    fun startLiveDataStream(pids: List<Int>, intervalMs: Long = 100): StateFlow<Map<Int, LiveDataResponse>>
    fun stopLiveDataStream()
    fun startDTCMonitoring(intervalMs: Long = 1000): StateFlow<List<TroubleCode>>
    fun stopDTCMonitoring()

    // Adapter Information
    fun getAdapterInfo(): AdapterInfo
    fun getAdapterCapabilities(): AdapterCapabilities
    fun getAdapterVersion(): String
    fun updateFirmware(firmwareData: ByteArray): Boolean

    // Configuration
    fun setHeader(header: ByteArray)
    fun setCanFilter(filter: CanFilter)
    fun setBaudRate(baudRate: Int)
    fun setTimeout(timeoutMs: Int)
    fun setEcho(enabled: Boolean)
    fun setLineFeeds(enabled: Boolean)
    fun setSpaces(enabled: Boolean)
    fun setAdaptiveTiming(enabled: Boolean)
    fun getConfiguration(): AdapterConfiguration
}

// Data Classes
data class ConnectionInfo(
    val deviceName: String,
    val deviceAddress: String,
    val connectionType: ConnectionType,
    val protocol: ProtocolType,
    val baudRate: Int,
    val signalStrength: Int? = null,
    val latencyMs: Long? = null
)

data class LiveDataResponse(
    val pid: Int,
    val value: Double,
    val unit: String,
    val rawData: ByteArray,
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as LiveDataResponse
        return pid == other.pid && value == other.value && unit == other.unit && rawData.contentEquals(other.rawData)
    }

    override fun hashCode(): Int {
        var result = pid
        result = 31 * result + value.hashCode()
        result = 31 * result + unit.hashCode()
        result = 31 * result + rawData.contentHashCode()
        return result
    }
}

data class TroubleCode(
    val code: String,
    val description: String,
    val status: DTCStatus,
    val severity: DTCSeverity,
    val system: String,
    val freezeFrameAvailable: Boolean = false,
    val monitorStatus: Map<String, Boolean> = emptyMap()
)

data class FreezeFrameData(
    val dtcCode: String,
    val engineRPM: Int?,
    val vehicleSpeed: Int?,
    val coolantTemp: Int?,
    val fuelSystemStatus: String?,
    val calculatedLoad: Double?,
    val fuelPressure: Int?,
    val intakeManifoldPressure: Int?,
    val intakeAirTemp: Int?,
    val throttlePosition: Double?,
    val oxygenSensorData: Map<Int, Double>,
    val timestamp: Long
)

data class VehicleInfo(
    val vin: String,
    val make: String? = null,
    val model: String? = null,
    val year: Int? = null,
    val engineType: String? = null,
    val displacement: Double? = null,
    val fuelType: String? = null,
    val transmissionType: String? = null,
    val ecuInfo: Map<String, ECUInfo> = emptyMap()
)

data class ECUInfo(
    val name: String,
    val partNumber: String? = null,
    val softwareVersion: String? = null,
    val hardwareVersion: String? = null,
    val serialNumber: String? = null,
    val manufacturer: String? = null
)

data class AdapterInfo(
    val name: String,
    val manufacturer: String,
    val model: String,
    val serialNumber: String,
    val firmwareVersion: String,
    val hardwareVersion: String,
    val supportedProtocols: List<ProtocolType>
)

data class AdapterCapabilities(
    val canBus: Boolean = false,
    val kLine: Boolean = false,
    val jLine: Boolean = false,
    val swCan: Boolean = false,
    val msCan: Boolean = false,
    val hsCan: Boolean = false,
    val canFd: Boolean = false,
    val doip: Boolean = false,
    val flexRay: Boolean = false,
    val most: Boolean = false,
    val lin: Boolean = false,
    val ethernet: Boolean = false,
    val j1939: Boolean = false,
    val j1708: Boolean = false,
    val iso14230: Boolean = false,
    val iso9141: Boolean = false,
    val j1850pwm: Boolean = false,
    val j1850vpw: Boolean = false,
    val maxBaudRate: Int = 0,
    val voltageReading: Boolean = false,
    val currentReading: Boolean = false,
    val resistanceReading: Boolean = false,
    val oscilloscope: Boolean = false,
    val signalGenerator: Boolean = false,
    val programmingVoltage: Boolean = false
)

data class AdapterConfiguration(
    val protocol: ProtocolType,
    val baudRate: Int,
    val header: ByteArray?,
    val canFilter: CanFilter?,
    val timeout: Int,
    val echo: Boolean,
    val lineFeeds: Boolean,
    val spaces: Boolean,
    val adaptiveTiming: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AdapterConfiguration
        return protocol == other.protocol && baudRate == other.baudRate && header?.contentEquals(
            other.header ?: byteArrayOf()
        ) ?: (other.header == null)
    }

    override fun hashCode(): Int {
        var result = protocol.hashCode()
        result = 31 * result + baudRate
        result = 31 * result + (header?.contentHashCode() ?: 0)
        return result
    }
}

data class CanFilter(
    val id: Int,
    val mask: Int,
    val extended: Boolean = false
)

data class RoutineResult(
    val routineId: Int,
    val status: RoutineStatus,
    val results: ByteArray? = null,
    val progress: Int? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as RoutineResult
        return routineId == other.routineId && status == other.status && results?.contentEquals(
            other.results ?: byteArrayOf()
        ) ?: (other.results == null)
    }

    override fun hashCode(): Int {
        var result = routineId
        result = 31 * result + status.hashCode()
        result = 31 * result + (results?.contentHashCode() ?: 0)
        return result
    }
}

// Enums
enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR,
    TIMEOUT
}

enum class ConnectionType {
    BLUETOOTH,
    USB,
    WIFI,
    ETHERNET,
    SERIAL
}

enum class DTCStatus {
    ACTIVE,
    PENDING,
    PERMANENT,
    HISTORY,
    CLEARED
}

enum class DTCSeverity {
    MINOR,
    MODERATE,
    SEVERE,
    CRITICAL
}

enum class RoutineOption {
    START,
    STOP,
    REQUEST_RESULTS
}

enum class RoutineStatus {
    IDLE,
    RUNNING,
    COMPLETED_SUCCESS,
    COMPLETED_FAILURE,
    STOPPED,
    IN_PROGRESS
}
