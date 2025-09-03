package com.spacetec.diagnostic.vci

/**
 * Data classes for different OBD device connection types
 */

/**
 * Represents a WiFi OBD2 adapter device
 */
data class WiFiDevice(
    val name: String,
    val ipAddress: String,
    val port: Int = 35000,
    val macAddress: String? = null
)

/**
 * Scanner types for auto-detection
 */
enum class ScannerType {
    ELM327, // Most common generic adapter
    OBDLINK, // OBDLink MX+, MX, LX, etc.
    STN1110, // Enhanced ELM327 compatible
    STN2120, // Advanced STN chip
    J2534, // Professional PassThru devices
    AUTEL, // Autel MaxiSys, MaxiCOM, etc.
    LAUNCH, // Launch X431 series
    SNAP_ON, // Snap-on diagnostic tools
    BOSCH, // Bosch KTS series
    GENERIC_OBD2, // Unknown generic adapter
    TACTRIX, // Tactrix OpenPort
    MONGOOSE, // Drew Technologies Mongoose
    VCI_NANO, // VCI Nano for VAG
    VCDS, // Ross-Tech VCDS
    FORSCAN // FORScan ELM327
}

/**
 * Common WiFi OBD2 adapter configurations
 */
object WiFiAdapterDefaults {
    val COMMON_ADAPTERS = mapOf(
        "OBDLink MX WiFi" to WiFiDevice("OBDLink MX WiFi", "192.168.0.10", 35000),
        "VEEPEAK WiFi" to WiFiDevice("VEEPEAK WiFi", "192.168.0.10", 35000),
        "Carista WiFi" to WiFiDevice("Carista WiFi", "192.168.0.10", 35000),
        "Konnwei WiFi" to WiFiDevice("Konnwei WiFi", "192.168.0.10", 35000),
        "ELM327 WiFi V1.5" to WiFiDevice("ELM327 WiFi", "192.168.255.1", 35000),
        "Vgate iCar WiFi" to WiFiDevice("Vgate iCar", "192.168.0.10", 35000)
    )

    val COMMON_PORTS = listOf(35000, 5000, 23)
    val COMMON_IPS = listOf(
        "192.168.0.10",
        "192.168.255.1",
        "192.168.1.10",
        "192.168.4.1",
        "10.10.10.10"
    )
}

/**
 * Adapter capabilities extension
 */
data class ExtendedAdapterCapabilities(
    val base: AdapterCapabilities,
    // Advanced features
    val supportsMSCAN: Boolean = false,
    val supportsSWCAN: Boolean = false,
    val supportsCANFD: Boolean = false,
    val supportsDoIP: Boolean = false,
    val supportsFlexRay: Boolean = false,
    val supportsMOST: Boolean = false,
    val supportsLIN: Boolean = false,
    val supportsEthernet: Boolean = false,
    // Performance features
    val maxDataRate: Int = 0,
    val multiFrameSupport: Boolean = true,
    val simultaneousPIDRequests: Int = 1,
    val bufferSize: Int = 1024,
    // Special features
    val batteryVoltageMonitoring: Boolean = false,
    val dataLogging: Boolean = false,
    val firmwareUpdateable: Boolean = false,
    val customPIDSupport: Boolean = true
)

/**
 * OBDLink specific features
 */
interface OBDLinkFeatures {
    suspend fun getBatteryVoltage(): Double
    suspend fun setDataLogging(enabled: Boolean)
    suspend fun getAdapterTemperature(): Double
    suspend fun sleepMode(enabled: Boolean)
    suspend fun setLowPowerMode(enabled: Boolean)
    suspend fun getSignalQuality(): Int
}

/**
 * STN1110/2120 specific features
 */
interface STNFeatures {
    suspend fun setCANAutoFormat(enabled: Boolean)
    suspend fun setCANExtendedAddress(enabled: Boolean)
    suspend fun setISO9141Keywords(keyword1: Byte, keyword2: Byte)
    suspend fun programUserDefined(commands: List<String>)
    suspend fun getVoltageMeasurement(channel: Int): Double
}
