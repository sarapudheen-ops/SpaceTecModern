package com.spacetec.diagnostic.vci

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.spacetec.diagnostic.protocol.*
import com.spacetec.diagnostic.utils.LogManager
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Main manager class for vehicle communication interface
 * Handles connection to different types of VCIs and provides a unified interface
 * for diagnostic operations
 */
class VCIManager(private val context: Context) {

    private val connectionRetryManager = ConnectionRetryManager()

    // Public access to retry manager states
    val connectionRetryStats = connectionRetryManager.connectionStats
    val isRetrying = connectionRetryManager.isRetrying

    enum class ConnectionState { DISCONNECTED, CONNECTING, CONNECTED, ERROR, RECONNECTING }

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState = _connectionState.asStateFlow()

    private var currentProtocol: DiagnosticProtocol? = null
    private var currentDevice: Any? = null
    private var currentProtocolType: ProtocolType = ProtocolType.CAN
    private var currentAdapter: Any? = null

    // Device capabilities
    private val supportedProtocols = EnumSet.of(
        ProtocolType.CAN,
        ProtocolType.ISO15765,
        ProtocolType.ISO14230,
        ProtocolType.ISO9141,
        ProtocolType.J1850PWM,
        ProtocolType.J1850VPW
    )

    /**
     * Scan for available USB devices that could be diagnostic interfaces
     */
    fun scanForUsbDevices(): List<UsbDevice> {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val devices = usbManager.deviceList.values.toList()
        LogManager.info("VCIManager", "Scanning for USB devices: found ${devices.size} devices")
        devices.forEach { device ->
            LogManager.debug(
                "VCIManager",
                "USB Device: ${device.deviceName}, " +
                    "VID: ${device.vendorId.toString(16)}, PID: ${device.productId.toString(16)}"
            )
        }
        return devices
    }

    /**
     * Get list of supported protocols
     */
    fun getSupportedProtocols(): List<ProtocolType> {
        return ProtocolFactory.getSupportedProtocols()
    }

    /**
     // Check if a specific protocol is supported
     */
    fun isProtocolSupported(protocol: ProtocolType): Boolean {
        return supportedProtocols.contains(protocol)
    }

    /**
     * Configure retry policy for connections
     */
    fun configureRetryPolicy(
        maxRetries: Int = 3,
        initialDelayMs: Long = 1000,
        maxDelayMs: Long = 30000,
        backoffMultiplier: Double = 2.0,
        enableAutoReconnect: Boolean = true
    ) {
        connectionRetryManager.updateRetryPolicy(
            ConnectionRetryManager.RetryPolicy(
                maxRetries = maxRetries,
                initialDelayMs = initialDelayMs,
                maxDelayMs = maxDelayMs,
                backoffMultiplier = backoffMultiplier,
                enableAutoReconnect = enableAutoReconnect
            )
        )
    }

    /**
     * Get connection success rate
     */
    fun getConnectionSuccessRate(): Float = connectionRetryManager.getSuccessRate()

    /**
     * Reset connection statistics
     */
    fun resetConnectionStats() = connectionRetryManager.resetStats()

    /**
     * Connect to a device with the specified protocol
     */
    suspend fun connect(
        device: Any,
        protocol: ProtocolType = ProtocolType.CAN,
        params: Map<String, Any> = emptyMap()
    ): Boolean = withContext(Dispatchers.IO) {
        _connectionState.value = ConnectionState.CONNECTING
        LogManager.info("VCIManager", "Starting connection to device: $device with protocol: $protocol")

        try {
            // Disconnect from current device if connected
            disconnect()

            // Create and initialize protocol
            val protocolImpl = ProtocolFactory.createProtocol(protocol).apply {
                setParameters(params)
            }

            // Connect using the protocol
            protocolImpl.connect()

            // Update state
            currentProtocol = protocolImpl
            currentDevice = device
            currentProtocolType = protocol

            _connectionState.value = ConnectionState.CONNECTED
            LogManager.info("VCIManager", "Successfully connected to device using $protocol")
            true
        } catch (e: Exception) {
            LogManager.error("VCIManager", "Connection error: ${e.message}")
            _connectionState.value = ConnectionState.ERROR
            false
        }
    }

    /**
     * Detect scanner type
     */
    fun detectScannerType(device: Any): ScannerType {
        return when {
            isOBDLinkDevice(device) -> ScannerType.OBDLINK
            isELM327Device(device) -> ScannerType.ELM327
            isJ2534Device(device) -> ScannerType.J2534
            isAutelDevice(device) -> ScannerType.AUTEL
            else -> ScannerType.GENERIC_OBD2
        }
    }

    private fun isELM327Device(device: Any): Boolean {
        return when (device) {
            is BluetoothDevice -> {
                val name = device.name?.uppercase() ?: ""
                val address = device.address?.uppercase() ?: ""
                name.contains("ELM327") || name.contains("OBD") || name.contains("OBDII") || name.contains("VLINK") ||
                    // Check for common ELM327 MAC address prefixes
                    address.startsWith("00:1D:A5") || // Common ELM327 prefix
                    address.startsWith("00:0D:18") || // Another common prefix
                    address.startsWith("AA:BB:CC") // Some clones use this
            }
            is UsbDevice -> {
                // Check USB vendor/product IDs for known ELM327 adapters
                val vendorId = device.vendorId
                val productId = device.productId
                (vendorId == 0x0403 && productId == 0x6001) || // FTDI chip
                    (vendorId == 0x067B && productId == 0x2303) || // Prolific chip
                    (vendorId == 0x1A86 && productId == 0x7523) // CH340 chip
            }
            else -> false
        }
    }

    private fun isJ2534Device(device: Any): Boolean {
        return when (device) {
            is UsbDevice -> {
                val vendorId = device.vendorId
                val productId = device.productId
                // Check for known J2534 device vendor/product IDs
                (vendorId == 0x0B93 && productId == 0x0003) || // Drew Technologies
                    (vendorId == 0x1248) || // Snap-on
                    (vendorId == 0x0644) || // Teledyne
                    (vendorId == 0x1C0C) // Bosch
            }
            is BluetoothDevice -> {
                val name = device.name?.uppercase() ?: ""
                name.contains("J2534") || name.contains("PASSTHRU") ||
                    name.contains("VCI") || name.contains("MVCI")
            }
            else -> false
        }
    }

    private fun isAutelDevice(device: Any): Boolean {
        return when (device) {
            is BluetoothDevice -> {
                val name = device.name?.uppercase() ?: ""
                val address = device.address?.uppercase() ?: ""
                name.contains("AUTEL") || name.contains("MAXISYS") ||
                    name.contains("MAXICOM") || name.contains("MAXIGO") ||
                    name.contains("MAXICHECK") || name.contains("MAXIDIAG") ||
                    // Check for Autel MAC address prefixes
                    address.startsWith("00:04:3E") || // Autel prefix
                    address.startsWith("F0:E7:7E") // Another Autel prefix
            }
            is UsbDevice -> {
                val vendorId = device.vendorId
                // Autel USB vendor ID
                vendorId == 0x16D0 || vendorId == 0x1A86
            }
            else -> false
        }
    }

    private fun isOBDLinkDevice(device: Any): Boolean {
        return when (device) {
            is BluetoothDevice -> {
                val name = device.name?.uppercase() ?: ""
                name.contains("OBDLINK") || name.contains("STN") ||
                    name.contains("MX WIFI") || name.contains("MX+") ||
                    name.contains("LX") || name.contains("SX")
            }
            is WiFiDevice -> {
                val name = device.name.uppercase()
                name.contains("OBDLINK") || name.contains("MX")
            }
            is UsbDevice -> {
                // OBDLink USB devices typically use FTDI chips
                val vendorId = device.vendorId
                val productId = device.productId
                (vendorId == 0x0403) // FTDI vendor ID
            }
            else -> false
        }
    }

    /**
     * Universal connection method
     */
    suspend fun universalConnect(device: Any, protocol: ProtocolType = ProtocolType.AUTO): Boolean = withContext(
        Dispatchers.IO
    ) {
        val result = connectionRetryManager.executeWithRetry(
            operation = {
                _connectionState.value = ConnectionState.CONNECTING
                currentDevice = device

                currentAdapter = when (detectScannerType(device)) {
                    ScannerType.OBDLINK -> OBDLinkAdapter()
                    ScannerType.ELM327 -> ELM327Adapter()
                    ScannerType.J2534 -> J2534Adapter()
                    ScannerType.AUTEL -> AutelAdapter(device as BluetoothDevice)
                    else -> GenericOBDAdapter()
                }

                val connected = when (currentAdapter) {
                    is OBDLinkAdapter -> (currentAdapter as OBDLinkAdapter).connect(device, protocol)
                    is ELM327Adapter -> (currentAdapter as ELM327Adapter).connect(device, protocol)
                    is J2534Adapter -> (currentAdapter as J2534Adapter).connect(device, protocol)
                    is AutelAdapter -> {
                        (currentAdapter as AutelAdapter).setProtocol(protocol)
                        (currentAdapter as AutelAdapter).connect()
                    }
                    is GenericOBDAdapter -> {
                        (currentAdapter as GenericOBDAdapter).setProtocol(protocol)
                        (currentAdapter as GenericOBDAdapter).connect()
                    }
                    else -> false
                }

                if (connected) {
                    _connectionState.value = ConnectionState.CONNECTED
                    startAutoReconnectMonitoring()
                    true
                } else {
                    _connectionState.value = ConnectionState.ERROR
                    throw Exception("Failed to establish connection")
                }
            },
            onRetry = { attempt, delayMs ->
                LogManager.info("VCIManager", "Connection attempt $attempt failed, retrying in ${delayMs}ms")
                _connectionState.value = ConnectionState.CONNECTING
            }
        )

        return@withContext result.getOrElse {
            _connectionState.value = ConnectionState.ERROR
            false
        }
    }

    /**
     * Disconnect from the current device
     */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            currentProtocol?.disconnect()
            when (currentAdapter) {
                is OBDLinkAdapter -> (currentAdapter as OBDLinkAdapter).disconnect()
                is ELM327Adapter -> (currentAdapter as ELM327Adapter).disconnect()
                is J2534Adapter -> (currentAdapter as J2534Adapter).disconnect()
                is AutelAdapter -> (currentAdapter as AutelAdapter).disconnect()
                is GenericOBDAdapter -> (currentAdapter as GenericOBDAdapter).disconnect()
            }
        } catch (e: Exception) {
            LogManager.error("VCIManager", "Error during disconnect: ${e.message}")
            throw e
        } finally {
            currentProtocol = null
            currentDevice = null
            currentAdapter = null
            _connectionState.value = ConnectionState.DISCONNECTED
            connectionRetryManager.stopAutoReconnect()
        }
    }

    /**
     * Start monitoring for auto-reconnection
     */
    private fun startAutoReconnectMonitoring() {
        connectionRetryManager.startAutoReconnect(
            checkInterval = 5000,
            isConnected = { isConnected() },
            reconnect = {
                _connectionState.value = ConnectionState.RECONNECTING
                currentDevice?.let { device ->
                    universalConnect(device, currentProtocolType)
                } ?: false
            }
        )
    }

    /**
     * Get the firmware version of the connected device
     */
    fun getFirmwareVersion(): String {
        return if (isConnected()) {
            try {
                when (currentAdapter) {
                    is ELM327Adapter -> {
                        // Send ATI command to get version info
                        val response = runBlocking {
                            (currentAdapter as ELM327Adapter).sendCommand("ATI")
                        }
                        response ?: "Unknown"
                    }
                    is J2534Adapter -> {
                        // Use J2534 API to get firmware version
                        val firmwareId = JNI_Entry.JniGetVCIInfoFirmwareID()
                        val firmwareVersion = JNI_Entry.JniGetVCIInfoFirmwareVersion()
                        "$firmwareId v$firmwareVersion"
                    }
                    is AutelAdapter -> {
                        // Get Autel device firmware version
                        val firmwareVersion = JNI_Entry.JniGetVCIInfoFirmwareVersion()
                        "Autel v$firmwareVersion"
                    }
                    else -> "Generic OBD v1.0"
                }
            } catch (e: Exception) {
                LogManager.error("VCIManager", "Failed to get firmware version: ${e.message}")
                "Error: ${e.message}"
            }
        } else {
            "Not Connected"
        }
    }

    /**
     * Check if a device is currently connected
     */
    fun isConnected(): Boolean {
        return currentProtocol?.isConnected() ?: false
    }

    /**
     * Send a diagnostic request and get the response
     */
    suspend fun sendRequest(request: ByteArray): ByteArray {
        return currentProtocol?.sendRequest(request) ?: throw IllegalStateException("Not connected to any device")
    }

    /**
     * Start monitoring for incoming messages
     */
    fun startMonitoring() = currentProtocol?.startMonitoring()
        ?: throw IllegalStateException("Not connected to any device")

    /**
     * Stop monitoring for messages
     */
    fun stopMonitoring() {
        currentProtocol?.stopMonitoring()
    }

    /**
     * Get the currently connected device
     */
    fun getConnectedDevice(): Any? = currentDevice

    /**
     * Get the currently connected BluetoothDevice for OBD2Manager - or null if not connected/BT
     */
    fun getActiveBluetoothDevice(): android.bluetooth.BluetoothDevice? {
        return currentDevice as? android.bluetooth.BluetoothDevice
    }

    /**
     * Get the current protocol type
     */
    fun getCurrentProtocolType(): ProtocolType = currentProtocolType

    /**
     * Set protocol parameters
     */
    fun setProtocolParameters(params: Map<String, Any>) {
        currentProtocol?.setParameters(params)
    }

    /**
     * Get protocol parameters
     */
    fun getProtocolParameters(): Map<String, Any> {
        return if (currentProtocol != null) {
            mapOf(
                "protocol_type" to currentProtocolType.name,
                "is_connected" to isConnected(),
                "adapter_type" to (currentAdapter?.javaClass?.simpleName ?: "Unknown"),
                "device_name" to (currentDevice?.toString() ?: "No device"),
                "baud_rate" to when (currentProtocolType) {
                    ProtocolType.ISO9141 -> 10400
                    ProtocolType.ISO14230 -> 10400
                    ProtocolType.J1850PWM -> 41600
                    ProtocolType.J1850VPW -> 10400
                    ProtocolType.CAN -> 500000
                    ProtocolType.ISO15765 -> 500000
                    else -> 0
                },
                "header_bytes" to when (currentProtocolType) {
                    ProtocolType.ISO9141, ProtocolType.ISO14230 -> 3
                    ProtocolType.J1850PWM, ProtocolType.J1850VPW -> 3
                    ProtocolType.CAN, ProtocolType.ISO15765 -> 4
                    else -> 0
                }
            )
        } else {
            emptyMap()
        }
    }

    /**
     * Execute a diagnostic service
     */
    suspend fun executeService(serviceId: Int, data: ByteArray = byteArrayOf()): ByteArray {
        val request = byteArrayOf(serviceId.toByte()) + data
        return sendRequest(request)
    }

    /**
     * Read diagnostic trouble codes (DTCs)
     */
    suspend fun readDTCs(): List<String> {
        val response = executeService(DiagnosticServiceIds.READ_DTC_INFORMATION)
        return parseDTCResponse(response)
    }

    private fun parseDTCResponse(response: ByteArray): List<String> {
        val dtcs = mutableListOf<String>()

        if (response.size < 3) return dtcs

        // Check if positive response (0x59 for service 0x19)
        if (response[0] != 0x59.toByte()) return dtcs

        // Parse based on sub-function
        val subFunction = response[1]

        when (subFunction.toInt() and 0xFF) {
            0x02 -> { // Report DTC by status mask
                // Skip header bytes
                var index = 3
                while (index + 3 < response.size) {
                    val dtcHigh = response[index].toInt() and 0xFF
                    val dtcLow = response[index + 1].toInt() and 0xFF
                    val status = response[index + 2].toInt() and 0xFF

                    if (dtcHigh == 0 && dtcLow == 0) break

                    val dtcCode = decodeDTC(dtcHigh, dtcLow)
                    if (dtcCode.isNotEmpty()) {
                        dtcs.add(dtcCode)
                    }
                    index += 4 // Move to next DTC
                }
            }
        }

        return dtcs
    }

    private fun decodeDTC(high: Int, low: Int): String {
        if (high == 0 && low == 0) return ""

        // Decode DTC prefix
        val prefix = when ((high shr 6) and 0x03) {
            0 -> "P" // Powertrain
            1 -> "C" // Chassis
            2 -> "B" // Body
            3 -> "U" // Network
            else -> "P"
        }

        // Decode the numeric part
        val digit1 = (high shr 4) and 0x03
        val digit2 = high and 0x0F
        val digit3 = (low shr 4) and 0x0F
        val digit4 = low and 0x0F

        return String.format("%s%01X%01X%01X%01X", prefix, digit1, digit2, digit3, digit4)
    }

    /**
     * Clear diagnostic trouble codes (DTCs)
     */
    suspend fun clearDTCs(): Boolean {
        val response = executeService(DiagnosticServiceIds.CLEAR_DIAGNOSTIC_INFORMATION)
        // Check if successful (first byte is service ID + 0x40, second byte is 0x00 for success)
        return response.isNotEmpty() && response[0] == (DiagnosticServiceIds.CLEAR_DIAGNOSTIC_INFORMATION + 0x40).toByte() &&
            (response.getOrNull(1)?.toInt() ?: 0x00) == 0x00
    }

    /**
     * Read data by identifier
     */
    suspend fun readDataByIdentifier(identifier: Int): ByteArray {
        val request = byteArrayOf(
            DiagnosticServiceIds.READ_DATA_BY_IDENTIFIER.toByte(),
            (identifier shr 8).toByte(),
            identifier.toByte()
        )
        return sendRequest(request)
    }

    /**
     * Write data by identifier
     */
    suspend fun writeDataByIdentifier(identifier: Int, data: ByteArray): Boolean {
        val request = byteArrayOf(
            DiagnosticServiceIds.WRITE_DATA_BY_IDENTIFIER.toByte(),
            (identifier shr 8).toByte(),
            identifier.toByte()
        ) + data

        val response = sendRequest(request)
        return response.isNotEmpty() && response[0] == (DiagnosticServiceIds.WRITE_DATA_BY_IDENTIFIER + 0x40).toByte()
    }

    /**
     * Get supported features
     */
    fun getSupportedFeatures(): Set<Feature> {
        return FeatureDetector.detectSupportedFeatures()
    }

    // Removed offline mode - only real hardware connections allowed

    /**
     * Perform service function
     */
    suspend fun performServiceFunction(functionId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val command = when (functionId) {
                // Oil service functions
                "oil_reset" -> "31010E00"
                "service_interval_reset" -> "31010F00"

                // DPF functions
                "dpf_regeneration" -> "310118FF"

                // Battery functions
                "battery_registration" -> "310119FF"

                // Throttle functions
                "throttle_adaptation" -> "31011AFF"

                // Steering functions
                "steering_angle_reset" -> "31011BFF"

                // TPMS functions
                "tpms_reset" -> "31011CFF"
                "tpms_relearn" -> "31011DFF"
                "tpms_sensor_programming" -> "31011EFF"
                "tpms_activation" -> "31011FFF"
                "tpms_sensor_test" -> "310120FF"
                "tpms_placard_reset" -> "310121FF"
                "tpms_trigger_test" -> "310122FF"
                "tpms_sensor_clone" -> "310123FF"
                "tpms_system_test" -> "310124FF"
                "tpms_maintenance_reset" -> "310125FF"

                // Brake functions
                "brake_pad_reset" -> "310126FF"

                // AdBlue functions
                "adblue_reset" -> "310127FF"

                // Transmission functions
                "transmission_adaptation" -> "310128FF"

                // ADAS functions
                "camera_calibration" -> "310129FF"
                "radar_calibration" -> "31012AFF"
                "ldw_reset" -> "31012BFF"
                "bsm_reset" -> "31012CFF"
                "acc_reset" -> "31012DFF"
                "parking_sensor_calibration" -> "31012EFF"
                "360_camera_calibration" -> "31012FFF"
                "fcw_reset" -> "310130FF"
                "aeb_reset" -> "310131FF"
                "tsr_reset" -> "310132FF"

                else -> return@withContext false
            }

            // Send command and check response
            val response = sendRequest(command.toByteArray())
            return@withContext response.isNotEmpty() && response[0] == 0x71.toByte()
        } catch (e: Exception) {
            return@withContext false
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: VCIManager? = null

        fun getInstance(context: Context): VCIManager {
            return INSTANCE ?: synchronized(this) {
                val instance = VCIManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }

        // Protocol service IDs based on ISO 14229-1 (UDS)
        object DiagnosticServiceIds {
            const val DIAGNOSTIC_SESSION_CONTROL = 0x10
            const val ECU_RESET = 0x11
            const val CLEAR_DIAGNOSTIC_INFORMATION = 0x14
            const val READ_DTC_INFORMATION = 0x19
            const val READ_DATA_BY_IDENTIFIER = 0x22
            const val READ_MEMORY_BY_ADDRESS = 0x23
            const val READ_SCALING_DATA_BY_IDENTIFIER = 0x24
            const val SECURITY_ACCESS = 0x27
            const val COMMUNICATION_CONTROL = 0x28
            const val READ_DATA_BY_PERIODIC_IDENTIFIER = 0x2A
            const val DYNAMICALLY_DEFINE_DATA_IDENTIFIER = 0x2C
            const val WRITE_DATA_BY_IDENTIFIER = 0x2E
            const val INPUT_OUTPUT_CONTROL_BY_IDENTIFIER = 0x2F
            const val ROUTINE_CONTROL = 0x31
            const val REQUEST_DOWNLOAD = 0x34
            const val REQUEST_UPLOAD = 0x35
            const val TRANSFER_DATA = 0x36
            const val REQUEST_TRANSFER_EXIT = 0x37
            const val WRITE_MEMORY_BY_ADDRESS = 0x3D
            const val TESTER_PRESENT = 0x3E
            const val ACCESS_TIMING_PARAMETER = 0x83
            const val SECURED_DATA_TRANSMISSION = 0x84
            const val CONTROL_DTC_SETTING = 0x85
            const val RESPONSE_ON_EVENT = 0x86
            const val LINK_CONTROL = 0x87
        }
    }
}
