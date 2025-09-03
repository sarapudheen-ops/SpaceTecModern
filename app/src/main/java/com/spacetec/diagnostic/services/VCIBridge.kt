package com.spacetec.diagnostic.services

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.vci.JNI_Entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Bridge class to connect AutelBluetoothService with JNI native libraries
 * This enables real device communication through Autel's proprietary protocols
 */
class VCIBridge(private val context: Context) {

    companion object {
        private const val TAG = "VCIBridge"
    }

    private val bluetoothService = AutelBluetoothService(context)
    private var isJniConnected = false
    private var mainListener: AutelBluetoothService.ConnectionListener? = null

    /**
     * Initialize the bridge and connect Bluetooth service with JNI
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            // Set up Bluetooth service listener to bridge data to JNI
            mainListener = object : AutelBluetoothService.ConnectionListener {
                override fun onConnected(device: BluetoothDevice) {
                    Log.d(TAG, "Bluetooth connected to: ${device.name}")
                    // When Bluetooth connects, establish JNI connection
                    connectJNI(device)
                }

                override fun onDisconnected() {
                    Log.d(TAG, "Bluetooth disconnected")
                    // Disconnect JNI when Bluetooth disconnects
                    disconnectJNI()
                }

                override fun onDeviceFound(device: BluetoothDevice) {
                    Log.d(TAG, "Device found: ${device.name}")
                }

                override fun onDataReceived(data: ByteArray) {
                    // Bridge received data to JNI if needed
                    Log.d(TAG, "Data received: ${data.size} bytes")
                }

                override fun onError(error: String) {
                    Log.e(TAG, "Bluetooth error: $error")
                }
            }
            bluetoothService.setConnectionListener(mainListener)

            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize VCI Bridge", e)
            false
        }
    }

    /**
     * Connect to device using both Bluetooth and JNI
     */
    suspend fun connectToDevice(devicePath: String? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            // First establish Bluetooth connection
            val bluetoothConnected = if (devicePath == null) {
                // Use quick connect for known device
                bluetoothService.quickConnect()
            } else {
                // Connect to specific device if provided
                bluetoothService.startDiscovery()
            }

            if (!bluetoothConnected) {
                Log.e(TAG, "Bluetooth connection failed")
                return@withContext false
            }

            // Wait for Bluetooth to be fully connected
            var retries = 0
            while (!bluetoothService.isConnected() && retries < 50) {
                kotlinx.coroutines.delay(100)
                retries++
            }

            if (!bluetoothService.isConnected()) {
                Log.e(TAG, "Bluetooth connection timeout")
                return@withContext false
            }

            // Now establish JNI connection
            bluetoothService.getConnectedDevice()?.let { device ->
                return@withContext connectJNI(device)
            }

            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to device", e)
            false
        }
    }

    /**
     * Connect JNI with the Bluetooth device
     */
    private fun connectJNI(device: BluetoothDevice): Boolean {
        return try {
            Log.d(TAG, "Connecting JNI to device: ${device.name}")

            // Use the actual JNI connection
            val result = JNI_Entry.JniConnect(device, true)
            isJniConnected = result == 0

            if (isJniConnected) {
                Log.i(TAG, "JNI connected successfully")

                // Get device info
                val firmwareVersion = JNI_Entry.JniGetVCIInfoFirmwareVersion()
                val firmwareId = JNI_Entry.JniGetVCIInfoFirmwareID()
                Log.i(TAG, "Device firmware: $firmwareVersion (ID: $firmwareId)")
            } else {
                Log.e(TAG, "JNI connection failed with code: $result")
            }

            isJniConnected
        } catch (e: Exception) {
            Log.e(TAG, "JNI connection error", e)
            false
        }
    }

    /**
     * Disconnect JNI
     */
    private fun disconnectJNI() {
        if (isJniConnected) {
            try {
                JNI_Entry.JniDisconnect()
                isJniConnected = false
                Log.i(TAG, "JNI disconnected")
            } catch (e: Exception) {
                Log.e(TAG, "JNI disconnect error", e)
            }
        }
    }

    /**
     * Send OBD command through the proper channel
     */
    suspend fun sendOBDCommand(command: String): String = withContext(Dispatchers.IO) {
        if (!isConnected()) {
            return@withContext "NOT CONNECTED"
        }

        try {
            // Use JNI for proper protocol handling if connected
            if (isJniConnected) {
                Log.d(TAG, "Sending OBD command via JNI: $command")

                // Format command for J2534
                val formattedCommand = formatOBDCommand(command)

                // Send through JNI and get response
                // For now, fall back to Bluetooth until we verify the correct JNI method
                Log.d(TAG, "JNI command formatting complete, using Bluetooth for transmission")
            }

            // Fallback to Bluetooth with proper response handling
            return@withContext sendViaBluetoothWithResponse(command)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send OBD command", e)
            "NO DATA"
        }
    }

    /**
     * Format OBD command for J2534 transmission
     */
    private fun formatOBDCommand(command: String): ByteArray {
        // Remove spaces and convert to byte array
        val cleanCommand = command.replace(" ", "")
        val bytes = mutableListOf<Byte>()

        // Add ISO 15765 header if needed
        if (cleanCommand.length <= 2) {
            // Single byte command, add padding
            bytes.add(cleanCommand.toInt(16).toByte())
        } else {
            // Multi-byte command
            for (i in cleanCommand.indices step 2) {
                val hex = cleanCommand.substring(i, minOf(i + 2, cleanCommand.length))
                bytes.add(hex.toInt(16).toByte())
            }
        }

        return bytes.toByteArray()
    }

    /**
     * Parse J2534 response to OBD format
     */
    private fun parseJ2534Response(response: ByteArray, originalCommand: String): String {
        if (response.isEmpty()) return "NO DATA"

        // Convert response bytes to hex string
        val hexResponse = response.joinToString("") { "%02X".format(it) }

        // Parse based on command mode
        val mode = originalCommand.take(2)
        val responseMode = (mode.toIntOrNull(16) ?: 0) + 0x40

        // Format as standard OBD response
        return "%02X".format(responseMode) + " " + hexResponse.substring(2)
    }

    /**
     * Send command via Bluetooth and wait for actual response
     */
    private suspend fun sendViaBluetoothWithResponse(command: String): String {
        val responseCollector = StringBuilder()
        var responseComplete = false

        val temporaryListener = object : AutelBluetoothService.ConnectionListener {
            override fun onConnected(device: BluetoothDevice) {
                // JNI connection is handled by the main listener
            }

            override fun onDisconnected() {
                // JNI disconnection is handled by the main listener
                responseComplete = true
            }

            override fun onDeviceFound(device: BluetoothDevice) {}

            override fun onDataReceived(data: ByteArray) {
                val hexData = data.joinToString("") { "%02X".format(it) }
                responseCollector.append(hexData)
                if (hexData.contains(">") || responseCollector.toString().length >= getExpectedResponseLength(command)) {
                    responseComplete = true
                }
            }

            override fun onError(error: String) {
                Log.e(TAG, "Bluetooth error during OBD command: $error")
                responseComplete = true
            }
        }

        try {
            bluetoothService.setConnectionListener(temporaryListener)

            val success = bluetoothService.sendOBDCommand(command)
            if (!success) {
                return "NO DATA"
            }

            val startTime = System.currentTimeMillis()
            while (!responseComplete && (System.currentTimeMillis() - startTime) < 5000) { // Increased timeout
                delay(100)
            }

            val response = responseCollector.toString()
            return if (response.isNotEmpty()) {
                formatOBDResponse(response, command)
            } else {
                "NO DATA"
            }
        } finally {
            mainListener?.let { bluetoothService.setConnectionListener(it) }
        }
    }

    /**
     * Get expected response length based on command
     */
    private fun getExpectedResponseLength(command: String): Int {
        val mode = command.take(2)
        return when (mode) {
            "01" -> 8 // Mode 01 responses
            "02" -> 8 // Freeze frame
            "03", "07", "0A" -> 6 // DTC responses
            "09" -> when (command) {
                "0902" -> 40 // VIN response
                else -> 8
            }
            else -> 8
        } * 2 // Convert to hex string length
    }

    /**
     * Format raw response to standard OBD format
     */
    private fun formatOBDResponse(rawResponse: String, command: String): String {
        // Remove any protocol headers and format
        val cleanResponse = rawResponse.replace(">", "").trim()

        // Add proper spacing for readability
        return cleanResponse.chunked(2).joinToString(" ")
    }

    /**
     * Disconnect all connections
     */
    fun disconnect() {
        disconnectJNI()
        bluetoothService.disconnect()
    }

    /**
     * Check if fully connected (both Bluetooth and JNI)
     */
    fun isConnected(): Boolean {
        return bluetoothService.isConnected() && isJniConnected
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        disconnect()
        bluetoothService.cleanup()
    }
}
