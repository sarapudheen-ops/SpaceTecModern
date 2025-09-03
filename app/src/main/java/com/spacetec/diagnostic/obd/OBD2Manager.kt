package com.spacetec.diagnostic.obd

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.PrintWriter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class OBD2Manager(private val device: BluetoothDevice) {
    companion object {
        private const val TAG = "OBD2Manager"
        private const val SPP_UUID = "00001101-0000-1000-8000-00805F9B34FB"
    }

    private var socket: BluetoothSocket? = null
    private var reader: BufferedReader? = null
    private var writer: PrintWriter? = null
    private var outStream: OutputStream? = null
    private val uuid: UUID = UUID.fromString(SPP_UUID) // Standard SPP UUID

    // Store last error for debugging
    var lastError: String? = null
        private set

    var connectionState: ConnectionState = ConnectionState.DISCONNECTED
        private set

    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        ERROR
    }

    suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        connectionState = ConnectionState.CONNECTING
        lastError = null

        Log.d(TAG, "Starting connection to device: ${device.name} (${device.address})")

        try {
            // First, try the standard connection method
            Log.d(TAG, "Attempting standard RFCOMM connection...")
            socket = device.createRfcommSocketToServiceRecord(uuid)
            socket?.connect()

            Log.d(TAG, "Socket connected successfully")

            // Set up I/O streams
            reader = BufferedReader(InputStreamReader(socket?.inputStream))
            outStream = socket?.outputStream
            writer = PrintWriter(outStream!!, true)

            Log.d(TAG, "I/O streams initialized")

            // Initialize ELM327
            if (!initializeELM327()) {
                throw Exception("Failed to initialize ELM327")
            }

            connectionState = ConnectionState.CONNECTED
            Log.i(TAG, "Successfully connected to OBD2 device")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Standard connection failed: ${e.message}")
            lastError = "Connection failed: ${e.message}"

            // Try alternative connection method using reflection
            try {
                Log.d(TAG, "Attempting alternative connection method...")
                socket?.close()

                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.java)
                socket = method.invoke(device, 1) as BluetoothSocket
                socket?.connect()

                Log.d(TAG, "Alternative connection successful")

                // Set up I/O streams
                reader = BufferedReader(InputStreamReader(socket?.inputStream))
                outStream = socket?.outputStream
                writer = PrintWriter(outStream!!, true)

                // Initialize ELM327
                if (!initializeELM327()) {
                    throw Exception("Failed to initialize ELM327")
                }

                connectionState = ConnectionState.CONNECTED
                Log.i(TAG, "Successfully connected using alternative method")
                return@withContext true
            } catch (e2: Exception) {
                Log.e(TAG, "Alternative connection also failed: ${e2.message}")
                lastError = "All connection methods failed: ${e2.message}"
                connectionState = ConnectionState.ERROR
                disconnect()
                return@withContext false
            }
        }
    }

    private suspend fun initializeELM327(): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Initializing ELM327...")

            // Reset ELM327
            val resetResponse = sendATCommand("Z", 2000) // ATZ = Reset, wait 2 seconds
            Log.d(TAG, "Reset response: $resetResponse")

            // Turn off echo
            val echoResponse = sendATCommand("E0", 500) // Echo Off
            Log.d(TAG, "Echo off response: $echoResponse")

            // Turn off line feeds
            val lineFeedResponse = sendATCommand("L0", 500) // Line feeds off
            Log.d(TAG, "Line feed off response: $lineFeedResponse")

            // Turn off spaces
            val spacesResponse = sendATCommand("S0", 500) // Spaces off
            Log.d(TAG, "Spaces off response: $spacesResponse")

            // Set protocol to auto
            val protocolResponse = sendATCommand("SP0", 1000) // Protocol auto
            Log.d(TAG, "Protocol auto response: $protocolResponse")

            // Test with a simple command
            val testResponse = sendOBD2Command("0100", 2000) // Get supported PIDs
            Log.d(TAG, "Test command response: $testResponse")

            if (testResponse == null || testResponse.contains("UNABLE TO CONNECT")) {
                throw Exception("Unable to establish OBD2 communication")
            }

            Log.i(TAG, "ELM327 initialization successful")
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "ELM327 initialization failed: ${e.message}")
            lastError = "Initialization failed: ${e.message}"
            return@withContext false
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        Log.d(TAG, "Disconnecting...")
        try {
            writer?.close()
            reader?.close()
            outStream?.close()
            socket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error during disconnect: ${e.message}")
        }
        writer = null
        reader = null
        outStream = null
        socket = null
        connectionState = ConnectionState.DISCONNECTED
        Log.i(TAG, "Disconnected")
    }

    private suspend fun sendATCommand(command: String, delayMs: Long = 200): String? = withContext(Dispatchers.IO) {
        try {
            Log.v(TAG, "Sending AT command: AT$command")
            writer?.print("AT$command\r")
            writer?.flush()

            delay(delayMs) // Wait for response

            val response = readResponse()
            Log.v(TAG, "AT response: $response")
            return@withContext response
        } catch (e: Exception) {
            Log.e(TAG, "Error sending AT command 'AT$command': ${e.message}")
            lastError = "AT command failed: ${e.message}"
            return@withContext null
        }
    }

    suspend fun sendOBD2Command(cmd: String, timeoutMs: Long = 500): String? = withContext(Dispatchers.IO) {
        try {
            Log.v(TAG, "Sending OBD2 command: $cmd")
            writer?.print("$cmd\r")
            writer?.flush()

            delay(timeoutMs) // Wait for response

            val response = readResponse()
            Log.v(TAG, "OBD2 response: $response")
            return@withContext response
        } catch (e: Exception) {
            Log.e(TAG, "Error sending OBD2 command '$cmd': ${e.message}")
            lastError = "OBD2 command failed: ${e.message}"
            return@withContext null
        }
    }

    private fun readResponse(): String {
        val response = StringBuilder()
        try {
            while (reader?.ready() == true) {
                val char = reader?.read() ?: break
                if (char == -1) break

                val c = char.toChar()
                if (c == '>') {
                    break // End of response
                }
                response.append(c)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading response: ${e.message}")
        }
        return response.toString().trim()
    }

    // Convenience methods for common OBD2 commands
    suspend fun getSupportedPIDs(): String? = sendOBD2Command("0100")
    suspend fun getVIN(): String? = sendOBD2Command("0902")
    suspend fun getDTCs(): String? = sendOBD2Command("03")
    suspend fun clearDTCs(): String? = sendOBD2Command("04")
    suspend fun getEngineRPM(): String? = sendOBD2Command("010C")
    suspend fun getVehicleSpeed(): String? = sendOBD2Command("010D")
    suspend fun getCoolantTemp(): String? = sendOBD2Command("0105")
    suspend fun getFuelLevel(): String? = sendOBD2Command("012F")

    fun isConnected(): Boolean = connectionState == ConnectionState.CONNECTED
}
