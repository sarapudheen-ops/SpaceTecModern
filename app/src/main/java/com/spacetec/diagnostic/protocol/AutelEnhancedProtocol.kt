package com.spacetec.diagnostic.protocol

import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/**
 * Enhanced Autel protocol implementation with extended diagnostic capabilities
 * Based on analysis of decompiled Maxi app and native library references
 */
class AutelEnhancedProtocol : DiagnosticProtocol {
    private val TAG = "AutelEnhancedProtocol"
    private val _isConnected = MutableStateFlow(false)
    private var communicationChannel: CommunicationChannel? = null
    private var sessionId: Int = 0

    // Protocol constants based on Maxi app analysis
    companion object {
        // Command types
        const val CMD_INIT = 0x01
        const val CMD_AUTH = 0xA0.toByte()
        const val CMD_DIAG = 0x02
        const val CMD_VIN = 0x09
        const val CMD_LIVE_DATA = 0x21
        const val CMD_ACTUATOR = 0x30
        const val CMD_CODING = 0x31
        const val CMD_ADAPTATION = 0x32

        // Response codes
        const val RESP_OK = 0x00
        const val RESP_ERROR = 0xFF.toByte()
        const val RESP_BUSY = 0x78

        // Protocol versions
        const val PROTOCOL_V1 = 0x01
        const val PROTOCOL_V2 = 0x02

        // Buffer sizes
        const val MAX_PACKET_SIZE = 4096
        const val HEADER_SIZE = 8
    }

    // Enhanced authentication parameters
    private val AUTEL_PASSWORD = "Aut3lS3cK3y2023!".toByteArray()
    private val DEVICE_ID = "MaxiVCI200"
    private val HMAC_ALGORITHM = "HmacSHA256"

    override val protocolType: ProtocolType = ProtocolType.CAN

    interface CommunicationChannel {
        suspend fun send(data: ByteArray)
        suspend fun receive(): ByteArray
        suspend fun receiveWithTimeout(timeoutMs: Long): ByteArray?
    }

    data class DiagnosticMessage(
        val command: Byte,
        val subCommand: Byte = 0x00,
        val data: ByteArray = byteArrayOf(),
        val targetECU: Byte = 0x00
    )

    override suspend fun connect() {
        try {
            // Step 1: Protocol negotiation
            val initPacket = buildPacket(CMD_INIT.toByte(), byteArrayOf(PROTOCOL_V2.toByte()))
            sendRawCommand(initPacket)

            val initResponse = receiveResponse(16)
            val protocolVersion = initResponse[2]
            Log.d(TAG, "Negotiated protocol version: $protocolVersion")

            // Step 2: Enhanced authentication
            val authRequest = buildPacket(CMD_AUTH, byteArrayOf(0x01.toByte())) // Request challenge
            sendRawCommand(authRequest)

            val challengeResponse = receiveResponse(32)
            val challenge = challengeResponse.copyOfRange(8, 24) // 16-byte challenge

            // Step 3: Generate enhanced response
            val authData = ByteBuffer.allocate(64).apply {
                order(ByteOrder.LITTLE_ENDIAN)
                put(DEVICE_ID.toByteArray().copyOf(16)) // Device ID
                put(AUTEL_PASSWORD.copyOf(16)) // Password
                put(generateHmac(challenge, AUTEL_PASSWORD)) // HMAC
                putInt(System.currentTimeMillis().toInt()) // Timestamp
                putInt(0x12345678) // Magic number
            }.array()

            val authResponse = buildPacket(CMD_AUTH, authData, subCommand = 0x02.toByte())
            sendRawCommand(authResponse)

            // Step 4: Verify authentication
            val authResult = receiveResponse(16)
            if (authResult[8] == RESP_OK.toByte()) {
                sessionId = ByteBuffer.wrap(authResult, 12, 4).order(ByteOrder.LITTLE_ENDIAN).int
                _isConnected.value = true
                Log.d(TAG, "Successfully authenticated with session ID: $sessionId")
            } else {
                throw Exception("Authentication failed with code: ${authResult[8]}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection error", e)
            _isConnected.value = false
            throw e
        }
    }

    override suspend fun disconnect() {
        try {
            if (isConnected()) {
                val disconnectPacket = buildPacket(CMD_INIT.toByte(), byteArrayOf(0xFF.toByte()))
                sendRawCommand(disconnectPacket)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Disconnect error", e)
        } finally {
            communicationChannel = null
            _isConnected.value = false
            sessionId = 0
        }
    }

    override fun isConnected(): Boolean = _isConnected.value

    override suspend fun sendRequest(request: ByteArray): ByteArray {
        if (!isConnected()) {
            throw IllegalStateException("Not connected to VCI device")
        }

        val diagnosticMessage = when (request[0]) {
            0x01.toByte() -> DiagnosticMessage(CMD_DIAG.toByte(), 0x01.toByte(), request) // Mode 01 - Live data
            0x03.toByte() -> DiagnosticMessage(CMD_DIAG.toByte(), 0x03.toByte(), request) // Mode 03 - DTCs
            0x04.toByte() -> DiagnosticMessage(CMD_DIAG.toByte(), 0x04.toByte(), request) // Mode 04 - Clear DTCs
            0x09.toByte() -> DiagnosticMessage(CMD_VIN.toByte(), 0x02.toByte(), request) // Mode 09 - VIN
            else -> DiagnosticMessage(CMD_DIAG.toByte(), request[0], request.drop(1).toByteArray())
        }

        val packet = buildDiagnosticPacket(diagnosticMessage)
        sendRawCommand(packet)

        return receiveDiagnosticResponse()
    }

    // Enhanced diagnostic functions
    suspend fun readLiveData(pids: List<Int>): Map<Int, ByteArray> {
        val results = mutableMapOf<Int, ByteArray>()

        for (pid in pids) {
            val request = ByteBuffer.allocate(4).apply {
                order(ByteOrder.BIG_ENDIAN)
                put(0x01.toByte()) // Mode 01
                put(pid.toByte())
            }.array()

            val response = sendRequest(request)
            if (response.size > 2 && response[0] == 0x41.toByte()) {
                results[pid] = response.copyOfRange(2, response.size)
            }
        }

        return results
    }

    suspend fun performActuatorTest(actuatorId: Int, value: Int): Boolean {
        val request = ByteBuffer.allocate(8).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            putInt(actuatorId)
            putInt(value)
        }.array()

        val message = DiagnosticMessage(CMD_ACTUATOR.toByte(), 0x01.toByte(), request)
        val packet = buildDiagnosticPacket(message)
        sendRawCommand(packet)

        val response = receiveDiagnosticResponse()
        return response.isNotEmpty() && response[0] == RESP_OK.toByte()
    }

    suspend fun readECUInfo(): Map<String, String> {
        val info = mutableMapOf<String, String>()

        // Read various ECU information
        val commands = mapOf(
            "VIN" to byteArrayOf(0x09, 0x02),
            "ECU_ID" to byteArrayOf(0x1A, 0x90.toByte()),
            "SOFTWARE_VERSION" to byteArrayOf(0x1A, 0x94.toByte()),
            "HARDWARE_VERSION" to byteArrayOf(0x1A, 0x95.toByte())
        )

        for ((key, cmd) in commands) {
            try {
                val response = sendRequest(cmd)
                if (response.size > 2) {
                    info[key] = response.drop(2).toByteArray().toString(Charsets.UTF_8).trim()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read $key", e)
            }
        }

        return info
    }

    override fun startMonitoring() = flow<ByteArray> {
        while (isConnected()) {
            try {
                val data = communicationChannel?.receiveWithTimeout(100)
                if (data != null && data.isNotEmpty()) {
                    emit(data)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Monitoring error", e)
            }
        }
    }

    override fun stopMonitoring() {
        // Monitoring stops when flow is cancelled
    }

    override fun setParameters(params: Map<String, Any>) {
        // Handle protocol-specific parameters
        params["timeout"]?.let { // Set communication timeout
        }
        params["retry_count"]?.let {
            // Set retry count
        }
    }

    private fun buildPacket(
        command: Byte,
        data: ByteArray,
        subCommand: Byte = 0x00,
        flags: Byte = 0x00
    ): ByteArray {
        return ByteBuffer.allocate(HEADER_SIZE + data.size).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            put(0x55.toByte()) // Start marker
            put(command)
            put(subCommand)
            put(flags)
            putShort(data.size.toShort())
            putShort(calculateChecksum(data).toShort())
            put(data)
        }.array()
    }

    private fun buildDiagnosticPacket(message: DiagnosticMessage): ByteArray {
        val diagData = ByteBuffer.allocate(4 + message.data.size).apply {
            put(message.targetECU)
            put(message.command)
            put(message.subCommand)
            put(message.data.size.toByte())
            put(message.data)
        }.array()

        return buildPacket(CMD_DIAG.toByte(), diagData, flags = 0x01.toByte())
    }

    private suspend fun sendRawCommand(data: ByteArray) {
        communicationChannel?.send(data) ?: throw IllegalStateException("Not connected")
    }

    private suspend fun receiveResponse(expectedSize: Int): ByteArray {
        val response = communicationChannel?.receive() ?: throw IllegalStateException("Not connected")

        // Validate response
        if (response.size < HEADER_SIZE) {
            throw Exception("Invalid response size: ${response.size}")
        }

        val marker = response[0]
        if (marker != 0x55.toByte()) {
            throw Exception("Invalid start marker: $marker")
        }

        return response
    }

    private suspend fun receiveDiagnosticResponse(): ByteArray {
        val response = receiveResponse(MAX_PACKET_SIZE)

        // Extract diagnostic data from packet
        if (response.size > HEADER_SIZE) {
            val dataSize = ByteBuffer.wrap(response, 4, 2)
                .order(ByteOrder.LITTLE_ENDIAN).short.toInt()

            if (response.size >= HEADER_SIZE + dataSize) {
                return response.copyOfRange(HEADER_SIZE, HEADER_SIZE + dataSize)
            }
        }

        return byteArrayOf()
    }

    private fun generateHmac(data: ByteArray, key: ByteArray): ByteArray {
        val hmac = Mac.getInstance(HMAC_ALGORITHM)
        val keySpec = SecretKeySpec(key, HMAC_ALGORITHM)
        hmac.init(keySpec)
        return hmac.doFinal(data).copyOf(32) // Use full HMAC
    }

    private fun calculateChecksum(data: ByteArray): Int {
        return data.fold(0) { acc, byte -> acc + (byte.toInt() and 0xFF) } and 0xFFFF
    }

    fun setCommunicationChannel(channel: CommunicationChannel) {
        this.communicationChannel = channel
    }
}
