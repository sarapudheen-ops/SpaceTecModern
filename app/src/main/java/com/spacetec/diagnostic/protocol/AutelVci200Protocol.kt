package com.spacetec.diagnostic.protocol

import android.util.Log
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class AutelVci200Protocol : DiagnosticProtocol {
    private val TAG = "AutelVci200Protocol"
    private val _isConnected = MutableStateFlow(false)
    private var communicationChannel: CommunicationChannel? = null

    // Autel VCI-200 specific constants
    private val AUTEL_PASSWORD = "Aut3lS3cK3y2023!".toByteArray()
    private val CHALLENGE_LENGTH = 8
    private val HMAC_ALGORITHM = "HmacSHA256"

    override val protocolType: ProtocolType = ProtocolType.CAN

    // Communication channel interface
    interface CommunicationChannel {
        suspend fun send(data: ByteArray)
        suspend fun receive(): ByteArray
    }

    override suspend fun connect() {
        try {
            // 1. Send initialization command
            sendRawCommand(byteArrayOf(0x01, 0xA0.toByte()))

            // 2. Receive challenge
            val challenge = receiveResponse(10) // 8 bytes challenge + 2 bytes header

            // 3. Generate response with HMAC
            val hmac = generateHmac(challenge.copyOfRange(2, 10)) // Skip header
            val response = ByteArray(26) // 2 header + 16 password + 8 HMAC
            response[0] = 0x01
            response[1] = 0xA1.toByte()
            System.arraycopy(AUTEL_PASSWORD, 0, response, 2, 16)
            System.arraycopy(hmac, 0, response, 18, 8)

            // 4. Send authentication response
            sendRawCommand(response)

            // 5. Verify authentication result
            val authResult = receiveResponse(4)
            if (authResult[1] == 0x01.toByte() && authResult[2] == 0x00.toByte()) {
                _isConnected.value = true
                Log.d(TAG, "Successfully authenticated with Autel VCI-200")
            } else {
                throw Exception("Authentication failed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection error", e)
            throw e
        }
    }

    override suspend fun disconnect() {
        communicationChannel = null
        _isConnected.value = false
    }

    override fun isConnected(): Boolean = _isConnected.value

    override suspend fun sendRequest(request: ByteArray): ByteArray {
        if (!isConnected()) {
            throw IllegalStateException("Not connected to VCI device")
        }

        // Add protocol header if needed
        val dataToSend = when (request[0]) {
            0x03.toByte() -> byteArrayOf(0x01, 0x03.toByte()) + request.drop(1) // Read DTCs
            0x04.toByte() -> byteArrayOf(0x01, 0x04.toByte()) // Clear DTCs
            else -> request
        }

        sendRawCommand(dataToSend)
        return receiveResponse(1024) // Adjust buffer size as needed
    }

    override fun startMonitoring() = flow<ByteArray> {
        // Implement if needed for real-time monitoring
    }

    override fun stopMonitoring() {
        // Implement if needed
    }

    override fun setParameters(params: Map<String, Any>) {
        // Set any protocol-specific parameters
    }

    private fun generateHmac(challenge: ByteArray): ByteArray {
        val hmac = Mac.getInstance(HMAC_ALGORITHM)
        val keySpec = SecretKeySpec(AUTEL_PASSWORD, HMAC_ALGORITHM)
        hmac.init(keySpec)
        return hmac.doFinal(challenge).copyOf(8) // Use first 8 bytes of HMAC
    }

    private suspend fun sendRawCommand(data: ByteArray) {
        communicationChannel?.send(data) ?: throw IllegalStateException("Not connected")
    }

    private suspend fun receiveResponse(timeoutMs: Long = 5000): ByteArray {
        return communicationChannel?.receive() ?: throw IllegalStateException("Not connected")
    }

    // Set the communication channel (Bluetooth, USB, etc.)
    fun setCommunicationChannel(channel: CommunicationChannel) {
        this.communicationChannel = channel
    }
}
