package com.spacetec.diagnostic.vci

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.spacetec.diagnostic.protocol.ProtocolType
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Generic OBD adapter for basic OBD-II functionality
 */
class GenericOBDAdapter(private val bluetoothDevice: BluetoothDevice? = null) : BaseVCIAdapter() {
    override val name: String = "Generic OBD-II"

    override val supportedProtocols: List<ProtocolType> = listOf(
        ProtocolType.AUTO,
        ProtocolType.ISO9141,
        ProtocolType.ISO14230,
        ProtocolType.ISO15765,
        ProtocolType.J1850PWM,
        ProtocolType.J1850VPW,
        ProtocolType.CAN
    )

    private var currentProtocol: ProtocolType = ProtocolType.AUTO
    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    companion object {
        // Standard UUID for SPP (Serial Port Profile)
        private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val RESPONSE_TIMEOUT_MS = 2000L
        private const val BUFFER_SIZE = 1024
    }

    override suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (bluetoothDevice == null) {
                Timber.e("No Bluetooth device provided")
                return@withContext false
            }

            // Create Bluetooth socket
            bluetoothSocket = bluetoothDevice.createRfcommSocketToServiceRecord(SPP_UUID)

            // Connect to the device
            bluetoothSocket?.connect()

            // Get input and output streams
            inputStream = bluetoothSocket?.inputStream
            outputStream = bluetoothSocket?.outputStream

            // Initialize the OBD adapter
            initializeAdapter()

            _connectionState.value = true
            Timber.d("GenericOBDAdapter connected to ${bluetoothDevice.name}")
            true
        } catch (e: IOException) {
            Timber.e(e, "Failed to connect GenericOBDAdapter")
            disconnect()
            false
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            inputStream?.close()
            outputStream?.close()
            bluetoothSocket?.close()

            inputStream = null
            outputStream = null
            bluetoothSocket = null

            _connectionState.value = false
            Timber.d("GenericOBDAdapter disconnected")
        } catch (e: IOException) {
            Timber.e(e, "Error during GenericOBDAdapter disconnect")
        }
    }

    override suspend fun send(data: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            throw IllegalStateException("Adapter not connected")
        }

        try {
            val command = String(data)
            Timber.d("Sending command: $command")

            // Send command to OBD adapter
            outputStream?.write((command + "\r").toByteArray())
            outputStream?.flush()

            // Read response
            val response = readResponse()
            Timber.d("Received response: $response")

            // Parse and return response as byte array
            parseOBDResponse(response)
        } catch (e: IOException) {
            Timber.e(e, "Error during OBD communication")
            throw e
        }
    }

    private suspend fun initializeAdapter() = withContext(Dispatchers.IO) {
        // Reset adapter
        sendCommand("ATZ")
        delay(1000)

        // Echo off
        sendCommand("ATE0")

        // Set protocol to auto
        sendCommand("ATSP0")

        // Line feed off
        sendCommand("ATL0")

        // Spaces off
        sendCommand("ATS0")

        // Headers off
        sendCommand("ATH0")

        // Adaptive timing auto
        sendCommand("ATAT1")
    }

    private suspend fun sendCommand(command: String): String = withContext(Dispatchers.IO) {
        outputStream?.write((command + "\r").toByteArray())
        outputStream?.flush()
        readResponse()
    }

    private suspend fun readResponse(): String = withContext(Dispatchers.IO) {
        val buffer = ByteArray(BUFFER_SIZE)
        val response = StringBuilder()
        var bytesRead: Int
        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < RESPONSE_TIMEOUT_MS) {
            if (inputStream?.available() ?: 0 > 0) {
                bytesRead = inputStream?.read(buffer) ?: 0
                if (bytesRead > 0) {
                    response.append(String(buffer, 0, bytesRead))
                    if (response.contains(">")) {
                        break
                    }
                }
            }
            delay(10)
        }

        response.toString().trim().replace(">", "")
    }

    private fun parseOBDResponse(response: String): ByteArray {
        // Remove spaces and convert hex string to byte array
        val cleanResponse = response.replace(" ", "").replace("\n", "").replace("\r", "")

        // Check for error responses
        if (cleanResponse.contains("NODATA") || cleanResponse.contains("ERROR") || cleanResponse.contains("?") || cleanResponse.contains(
                "UNABLE"
            )
        ) {
            return byteArrayOf()
        }

        // Convert hex string to byte array
        return try {
            cleanResponse.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } catch (e: Exception) {
            Timber.e(e, "Failed to parse OBD response: $cleanResponse")
            byteArrayOf()
        }
    }

    override suspend fun setProtocol(protocol: ProtocolType): Boolean {
        if (super.setProtocol(protocol)) {
            currentProtocol = protocol
            return true
        }
        return false
    }

    override fun getCurrentProtocolType(): ProtocolType {
        return currentProtocol
    }
}
