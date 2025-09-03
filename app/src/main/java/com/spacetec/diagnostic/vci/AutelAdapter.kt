package com.spacetec.diagnostic.vci

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.spacetec.diagnostic.protocol.AutelVci200Protocol
import com.spacetec.diagnostic.protocol.ProtocolType
import java.io.IOException
import java.util.*
import kotlinx.coroutines.*

class AutelAdapter(private val device: BluetoothDevice) : BaseVCIAdapter() {
    override val name: String = "Autel MaxiVCI200"
    private val protocol = AutelVci200Protocol()
    private var socket: BluetoothSocket? = null
    private var inputStream = lazy { socket?.inputStream }
    private var outputStream = lazy { socket?.outputStream }

    override val supportedProtocols: List<ProtocolType> = listOf(
        ProtocolType.CAN,
        ProtocolType.ISO15765,
        ProtocolType.ISO14230,
        ProtocolType.ISO9141,
        ProtocolType.J1850VPW,
        ProtocolType.J1850PWM
    )

    override suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            // Standard SPP UUID
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

            // Wrap Bluetooth operations in try-catch for permission issues
            try {
                socket = device.createRfcommSocketToServiceRecord(uuid)
            } catch (e: SecurityException) {
                Log.e("AutelAdapter", "Missing BLUETOOTH_CONNECT permission", e)
                return@withContext false
            }

            // Cancel discovery to speed up connection
            try {
                val bluetoothAdapter = device.javaClass.getMethod("getAdapter").invoke(null) as android.bluetooth.BluetoothAdapter
                bluetoothAdapter.cancelDiscovery()
            } catch (e: SecurityException) {
                Log.w("AutelAdapter", "Cannot cancel discovery - missing permission", e)
                // Continue anyway, not critical
            }

            // Connect to the device
            try {
                socket?.connect()
            } catch (e: SecurityException) {
                Log.e("AutelAdapter", "Missing BLUETOOTH_CONNECT permission for connection", e)
                return@withContext false
            }

            // Set up communication channel
            val channel = object : AutelVci200Protocol.CommunicationChannel {
                override suspend fun send(data: ByteArray) {
                    outputStream.value?.write(data)
                    outputStream.value?.flush()
                }

                override suspend fun receive(): ByteArray {
                    val buffer = ByteArray(1024)
                    val bytesRead = inputStream.value?.read(buffer) ?: 0
                    return buffer.copyOf(bytesRead)
                }
            }

            protocol.setCommunicationChannel(channel)
            protocol.connect()
            true
        } catch (e: IOException) {
            Log.e("AutelAdapter", "Connection error", e)
            disconnect()
            false
        } catch (e: Exception) {
            Log.e("AutelAdapter", "Unexpected error", e)
            disconnect()
            false
        }
    }

    override suspend fun disconnect() {
        try {
            protocol.disconnect()
            socket?.close()
        } catch (e: IOException) {
            Log.e("AutelAdapter", "Error disconnecting", e)
        } finally {
            socket = null
        }
    }

    override suspend fun send(data: ByteArray): ByteArray {
        return protocol.sendRequest(data)
    }

    // Helper functions for common operations
    suspend fun readDTCs(): List<String> {
        val request = byteArrayOf(0x03.toByte()) // Mode 03 - Read DTCs
        val response = send(request)
        return parseDTCs(response)
    }

    suspend fun clearDTCs(): Boolean {
        val request = byteArrayOf(0x04.toByte()) // Mode 04 - Clear DTCs
        val response = send(request)
        return response.isNotEmpty() && response[0] == 0x44.toByte()
    }

    private fun parseDTCs(response: ByteArray): List<String> {
        if (response.isEmpty() || response[0] != 0x43.toByte()) {
            return emptyList()
        }

        val dtcs = mutableListOf<String>()
        val dtcCount = (response.size - 1) / 2 // Each DTC is 2 bytes

        for (i in 0 until dtcCount) {
            val offset = 1 + (i * 2)
            if (offset + 1 >= response.size) break

            val firstByte = response[offset].toInt() and 0xFF
            val secondByte = response[offset + 1].toInt() and 0xFF

            // Parse DTC type
            val type = when (firstByte and 0xC0) {
                0x00 -> "P"
                0x40 -> "C"
                0x80 -> "B"
                0xC0 -> "U"
                else -> "P"
            }

            // Parse DTC code
            val code = ((firstByte and 0x3F) shl 8) or secondByte
            dtcs.add("$type${String.format("%04X", code)}")
        }

        return dtcs
    }
}
