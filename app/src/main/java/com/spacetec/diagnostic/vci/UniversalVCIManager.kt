package com.spacetec.diagnostic.vci

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.bluetooth.UniversalBluetoothManager

/**
 * Universal VCI Manager integrating native libraries for all scanner types
 */
class UniversalVCIManager(private val context: Context) {
    
    companion object {
        private const val TAG = "UniversalVCI"
        
        // Load all native libraries
        init {
            try {
                // Core libraries
                System.loadLibrary("c++_shared")
                System.loadLibrary("spacetec_core")
                System.loadLibrary("spacetec_comm")
                System.loadLibrary("spacetec_diagnostic")
                
                // Autel specific
                System.loadLibrary("autel_bluetooth")
                System.loadLibrary("AutelXmlProtol")
                System.loadLibrary("MaxiDas")
                System.loadLibrary("MaxiDasV2")
                
                // J2534 PassThru
                System.loadLibrary("j2534")
                System.loadLibrary("passthru")
                
                // Communication protocols
                System.loadLibrary("Comm")
                System.loadLibrary("bluetooth")
                
                Log.i(TAG, "All native libraries loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "Failed to load native libraries: ${e.message}")
            }
        }
    }
    
    // Native method declarations
    external fun initializeVCI(): Boolean
    external fun connectAutel(deviceAddress: String): Boolean
    external fun connectGeneric(deviceAddress: String, protocol: String): Boolean
    external fun sendCommand(command: String): String?
    external fun sendRawData(data: ByteArray): ByteArray?
    external fun disconnect(): Boolean
    external fun getDeviceInfo(): String?
    external fun getSupportedProtocols(): Array<String>
    external fun setProtocol(protocol: String): Boolean
    
    // Autel specific methods
    external fun autelInitialize(): Boolean
    external fun autelSendXmlCommand(xmlCommand: String): String?
    external fun autelGetVehicleInfo(): String?
    external fun autelReadDTC(): String?
    external fun autelClearDTC(): Boolean
    
    // J2534 PassThru methods
    external fun j2534Open(): Boolean
    external fun j2534Connect(protocol: Int, flags: Int): Int
    external fun j2534StartMsgFilter(channelId: Int, filterType: Int, maskMsg: ByteArray, patternMsg: ByteArray): Int
    external fun j2534WriteMsgs(channelId: Int, msgs: Array<ByteArray>): Boolean
    external fun j2534ReadMsgs(channelId: Int, maxMsgs: Int): Array<ByteArray>?
    external fun j2534Disconnect(channelId: Int): Boolean
    external fun j2534Close(): Boolean
    
    private var isInitialized = false
    private var currentDeviceType = ""
    private var currentProtocol = ""
    
    /**
     * Initialize VCI system
     */
    fun initialize(): Boolean {
        if (isInitialized) return true
        
        return try {
            isInitialized = initializeVCI()
            if (isInitialized) {
                Log.i(TAG, "VCI system initialized successfully")
            } else {
                Log.e(TAG, "Failed to initialize VCI system")
            }
            isInitialized
        } catch (e: Exception) {
            Log.e(TAG, "Exception during VCI initialization: ${e.message}")
            false
        }
    }
    
    /**
     * Connect to device based on type
     */
    fun connectToDevice(deviceAddress: String, deviceType: String, protocol: String = "AUTO"): Boolean {
        if (!isInitialized && !initialize()) {
            return false
        }
        
        currentDeviceType = deviceType
        currentProtocol = protocol
        
        return when (deviceType.lowercase()) {
            "autel" -> connectToAutel(deviceAddress)
            "launch", "bosch", "snapon" -> connectToJ2534Device(deviceAddress, protocol)
            "elm327", "generic" -> connectToGenericDevice(deviceAddress, protocol)
            else -> connectToGenericDevice(deviceAddress, protocol)
        }
    }
    
    private fun connectToAutel(deviceAddress: String): Boolean {
        return try {
            val connected = connectAutel(deviceAddress)
            if (connected) {
                autelInitialize()
                Log.i(TAG, "Connected to Autel device: $deviceAddress")
            }
            connected
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to Autel device: ${e.message}")
            false
        }
    }
    
    private fun connectToJ2534Device(deviceAddress: String, protocol: String): Boolean {
        return try {
            val connected = connectGeneric(deviceAddress, protocol)
            if (connected && j2534Open()) {
                Log.i(TAG, "Connected to J2534 device: $deviceAddress")
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to J2534 device: ${e.message}")
            false
        }
    }
    
    private fun connectToGenericDevice(deviceAddress: String, protocol: String): Boolean {
        return try {
            val connected = connectGeneric(deviceAddress, protocol)
            if (connected) {
                Log.i(TAG, "Connected to generic device: $deviceAddress")
            }
            connected
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to generic device: ${e.message}")
            false
        }
    }
    
    /**
     * Send OBD2 command with device-specific handling
     */
    fun sendOBDCommand(command: String): String? {
        return when (currentDeviceType.lowercase()) {
            "autel" -> sendAutelCommand(command)
            "launch", "bosch", "snapon" -> sendJ2534Command(command)
            else -> sendGenericCommand(command)
        }
    }
    
    private fun sendAutelCommand(command: String): String? {
        return try {
            // For Autel, use XML protocol if available
            if (command.startsWith("<?xml")) {
                autelSendXmlCommand(command)
            } else {
                sendCommand(command)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send Autel command: ${e.message}")
            null
        }
    }
    
    private fun sendJ2534Command(command: String): String? {
        return try {
            // Convert OBD command to J2534 message format
            val msgData = command.toByteArray()
            val msgs = arrayOf(msgData)
            
            if (j2534WriteMsgs(1, msgs)) {
                val responses = j2534ReadMsgs(1, 1)
                responses?.firstOrNull()?.let { String(it) }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send J2534 command: ${e.message}")
            null
        }
    }
    
    private fun sendGenericCommand(command: String): String? {
        return try {
            sendCommand(command)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send generic command: ${e.message}")
            null
        }
    }
    
    /**
     * Read diagnostic trouble codes
     */
    fun readDTC(): List<String> {
        return when (currentDeviceType.lowercase()) {
            "autel" -> readAutelDTC()
            else -> readGenericDTC()
        }
    }
    
    private fun readAutelDTC(): List<String> {
        return try {
            val dtcData = autelReadDTC()
            dtcData?.split(",") ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read Autel DTC: ${e.message}")
            emptyList()
        }
    }
    
    private fun readGenericDTC(): List<String> {
        return try {
            val response = sendCommand("03") // Read stored DTCs
            response?.let { parseDTCResponse(it) } ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read generic DTC: ${e.message}")
            emptyList()
        }
    }
    
    private fun parseDTCResponse(response: String): List<String> {
        // Parse standard OBD2 DTC response
        val dtcs = mutableListOf<String>()
        val cleanResponse = response.replace(" ", "").replace("\r", "").replace("\n", "")
        
        if (cleanResponse.startsWith("43")) {
            val dtcData = cleanResponse.substring(2)
            for (i in dtcData.indices step 4) {
                if (i + 3 < dtcData.length) {
                    val dtcCode = dtcData.substring(i, i + 4)
                    if (dtcCode != "0000") {
                        dtcs.add(formatDTCCode(dtcCode))
                    }
                }
            }
        }
        
        return dtcs
    }
    
    private fun formatDTCCode(hexCode: String): String {
        val firstChar = when (hexCode[0]) {
            '0' -> 'P'
            '1' -> 'P'
            '2' -> 'P'
            '3' -> 'P'
            '4' -> 'B'
            '5' -> 'B'
            '6' -> 'B'
            '7' -> 'B'
            '8' -> 'C'
            '9' -> 'C'
            'A' -> 'C'
            'B' -> 'C'
            'C' -> 'U'
            'D' -> 'U'
            'E' -> 'U'
            'F' -> 'U'
            else -> 'P'
        }
        
        return "$firstChar${hexCode.substring(1)}"
    }
    
    /**
     * Clear diagnostic trouble codes
     */
    fun clearDTC(): Boolean {
        return when (currentDeviceType.lowercase()) {
            "autel" -> {
                try {
                    autelClearDTC()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to clear Autel DTC: ${e.message}")
                    false
                }
            }
            else -> {
                try {
                    val response = sendCommand("04") // Clear DTCs
                    response?.contains("44") == true
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to clear generic DTC: ${e.message}")
                    false
                }
            }
        }
    }
    
    /**
     * Get vehicle information
     */
    fun getVehicleInfo(): Map<String, String> {
        return when (currentDeviceType.lowercase()) {
            "autel" -> getAutelVehicleInfo()
            else -> getGenericVehicleInfo()
        }
    }
    
    private fun getAutelVehicleInfo(): Map<String, String> {
        return try {
            val info = autelGetVehicleInfo()
            parseVehicleInfo(info ?: "")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get Autel vehicle info: ${e.message}")
            emptyMap()
        }
    }
    
    private fun getGenericVehicleInfo(): Map<String, String> {
        val info = mutableMapOf<String, String>()
        
        try {
            // VIN
            sendCommand("0902")?.let { response ->
                info["VIN"] = parseVIN(response)
            }
            
            // Calibration ID
            sendCommand("0904")?.let { response ->
                info["Calibration ID"] = response
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get generic vehicle info: ${e.message}")
        }
        
        return info
    }
    
    private fun parseVehicleInfo(info: String): Map<String, String> {
        // Parse Autel-specific vehicle info format
        val result = mutableMapOf<String, String>()
        // Implementation depends on Autel's specific format
        return result
    }
    
    private fun parseVIN(response: String): String {
        // Parse VIN from OBD2 response
        val cleanResponse = response.replace(" ", "").replace("\r", "").replace("\n", "")
        return if (cleanResponse.startsWith("4902")) {
            // Extract VIN from response
            val vinHex = cleanResponse.substring(4)
            hexToAscii(vinHex)
        } else {
            "Unknown"
        }
    }
    
    private fun hexToAscii(hex: String): String {
        val result = StringBuilder()
        for (i in hex.indices step 2) {
            if (i + 1 < hex.length) {
                val hexByte = hex.substring(i, i + 2)
                val decimal = hexByte.toInt(16)
                if (decimal in 32..126) { // Printable ASCII
                    result.append(decimal.toChar())
                }
            }
        }
        return result.toString()
    }
    
    /**
     * Disconnect from current device
     */
    fun disconnectDevice(): Boolean {
        return try {
            when (currentDeviceType.lowercase()) {
                "launch", "bosch", "snapon" -> j2534Close()
                else -> disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to disconnect: ${e.message}")
            false
        } finally {
            currentDeviceType = ""
            currentProtocol = ""
        }
    }
    
    /**
     * Get supported protocols for current device
     */
    fun getSupportedProtocolsList(): List<String> {
        return try {
            getSupportedProtocols().toList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get supported protocols: ${e.message}")
            listOf("OBD2")
        }
    }
    
    /**
     * Check if VCI is ready
     */
    fun isReady(): Boolean = isInitialized
    
    /**
     * Get current device type
     */
    fun getCurrentDeviceType(): String = currentDeviceType
    
    /**
     * Get current protocol
     */
    fun getCurrentProtocol(): String = currentProtocol
}
