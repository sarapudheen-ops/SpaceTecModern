package com.spacetec.diagnostic.protocol

import kotlinx.coroutines.flow.Flow

/**
 * Base interface for all diagnostic protocols
 */
interface DiagnosticProtocol {
    /**
     * Protocol type (e.g., CAN, K-Line, etc.)
     */
    val protocolType: ProtocolType

    /**
     * Connect to the vehicle
     */
    suspend fun connect()

    /**
     * Disconnect from the vehicle
     */
    suspend fun disconnect()

    /**
     * Check if connected to the vehicle
     */
    fun isConnected(): Boolean

    /**
     * Send a diagnostic request and get the response
     */
    suspend fun sendRequest(request: ByteArray): ByteArray

    /**
     * Start monitoring for messages
     */
    fun startMonitoring(): Flow<ByteArray>

    /**
     * Stop monitoring for messages
     */
    fun stopMonitoring()

    /**
     * Set communication parameters
     */
    fun setParameters(params: Map<String, Any>)
}

/**
 * Common diagnostic service IDs
 */
object DiagnosticServiceIds {
    // Standard OBD-II services
    const val CURRENT_DATA = 0x01
    const val FREEZE_FRAME = 0x02
    const val STORED_DTC = 0x03
    const val CLEAR_DTC = 0x04
    const val O2_SENSOR_TEST = 0x05
    const val NON_CAN_TEST_RESULTS = 0x06
    const val PENDING_DTC = 0x07
    const val CONTROL_OPERATION = 0x08
    const val VEHICLE_INFORMATION = 0x09

    // UDS services
    const val DIAGNOSTIC_SESSION_CONTROL = 0x10
    const val ECU_RESET = 0x11
    const val SECURITY_ACCESS = 0x27
    const val COMMUNICATION_CONTROL = 0x28
    const val TESTER_PRESENT = 0x3E
    const val ACCESS_TIMING_PARAMETER = 0x83
    const val SECURED_DATA_TRANSMISSION = 0x84
    const val CONTROL_DTC_SETTING = 0x85
    const val RESPONSE_ON_EVENT = 0x86
    const val LINK_CONTROL = 0x87
    const val READ_DATA_BY_IDENTIFIER = 0x22
    const val READ_MEMORY_BY_ADDRESS = 0x23
    const val READ_SCALING_DATA_BY_IDENTIFIER = 0x24
    const val READ_DATA_BY_PERIODIC_IDENTIFIER = 0x2A
    const val DYNAMICALLY_DEFINE_DATA_IDENTIFIER = 0x2C
    const val WRITE_DATA_BY_IDENTIFIER = 0x2E
    const val WRITE_MEMORY_BY_ADDRESS = 0x3D
    const val CLEAR_DIAGNOSTIC_INFORMATION = 0x14
    const val READ_DTC_INFORMATION = 0x19
    const val INPUT_OUTPUT_CONTROL_BY_IDENTIFIER = 0x2F
    const val ROUTINE_CONTROL = 0x31
    const val REQUEST_DOWNLOAD = 0x34
    const val REQUEST_UPLOAD = 0x35
    const val TRANSFER_DATA = 0x36
    const val REQUEST_TRANSFER_EXIT = 0x37
    const val REQUEST_FILE_TRANSFER = 0x38
}

/**
 * Common negative response codes
 */
object NegativeResponseCodes {
    const val POSITIVE_RESPONSE = 0x00
    const val GENERAL_REJECT = 0x10
    const val SERVICE_NOT_SUPPORTED = 0x11
    const val SUB_FUNCTION_NOT_SUPPORTED = 0x12
    const val INVALID_FORMAT = 0x13
    const val TOO_MANY_REQUESTS = 0x14
    const val INVALID_RESPONSE = 0x15
    const val REQUEST_OUT_OF_RANGE = 0x31
    const val SECURITY_ACCESS_DENIED = 0x33
    const val INVALID_KEY = 0x35
    const val EXCEEDED_ATTEMPTS = 0x36
    const val TIMEOUT = 0x78
}
