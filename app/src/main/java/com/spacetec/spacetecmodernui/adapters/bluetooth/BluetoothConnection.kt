package com.spacetec.spacetecmodernui.adapters.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.util.Log
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*

/**
 * Enhanced Bluetooth connection handler for Autel and other adapters
 * Provides robust connection management, data streaming, and error handling
 */
class BluetoothConnection(
    private val deviceAddress: String
) {
    companion object {
        private const val TAG = "BluetoothConnection"
        private val RFCOMM_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val BUFFER_SIZE = 4096
        private const val RECONNECT_DELAY_MS = 2000L
        private const val MAX_RECONNECT_ATTEMPTS = 3
        private const val CONNECTION_TIMEOUT_MS = 10000L
    }

    private var bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var readingJob: Job? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _dataFlow = MutableSharedFlow<ByteArray>(
        replay = 0,
        extraBufferCapacity = 100,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val dataFlow: SharedFlow<ByteArray> = _dataFlow.asSharedFlow()

    private val sendQueue = ConcurrentLinkedQueue<ByteArray>()
    private var sendJob: Job? = null

    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        RECONNECTING,
        ERROR
    }

    data class ConnectionError(
        val message: String,
        val cause: Throwable? = null,
        val isRecoverable: Boolean = true
    )

    private val _errorFlow = MutableSharedFlow<ConnectionError>()
    val errorFlow: SharedFlow<ConnectionError> = _errorFlow.asSharedFlow()

    /**
     * Connect to the Bluetooth device with automatic retry
     */
    suspend fun connect(): Boolean = withContext(Dispatchers.IO) {
        if (_connectionState.value == ConnectionState.CONNECTED) {
            Log.d(TAG, "Already connected to $deviceAddress")
            return@withContext true
        }

        _connectionState.value = ConnectionState.CONNECTING

        var attempts = 0
        while (attempts < MAX_RECONNECT_ATTEMPTS) {
            try {
                val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    _errorFlow.emit(ConnectionError("Bluetooth device not found", isRecoverable = false))
                    _connectionState.value = ConnectionState.ERROR
                    return@withContext false
                }

                Log.d(TAG, "Attempting to connect to ${device.name} (${device.address})")

                bluetoothSocket = device.createRfcommSocketToServiceRecord(RFCOMM_UUID)

                // Connect with timeout
                withTimeout(CONNECTION_TIMEOUT_MS) {
                    bluetoothSocket?.connect()
                }

                inputStream = bluetoothSocket?.inputStream
                outputStream = bluetoothSocket?.outputStream

                _connectionState.value = ConnectionState.CONNECTED
                Log.i(TAG, "Successfully connected to ${device.name}")

                startReading()
                startSending()

                return@withContext true
            } catch (e: Exception) {
                Log.e(TAG, "Connection attempt ${attempts + 1} failed", e)
                attempts++
                closeResources()

                if (attempts < MAX_RECONNECT_ATTEMPTS) {
                    _connectionState.value = ConnectionState.RECONNECTING
                    delay(RECONNECT_DELAY_MS)
                } else {
                    _errorFlow.emit(ConnectionError("Failed to connect after $attempts attempts", e))
                    _connectionState.value = ConnectionState.ERROR
                }
            }
        }

        return@withContext false
    }

    /**
     * Disconnect from the device
     */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        Log.d(TAG, "Disconnecting from $deviceAddress")

        readingJob?.cancel()
        sendJob?.cancel()

        closeResources()

        _connectionState.value = ConnectionState.DISCONNECTED
    }

    /**
     * Send data to the connected device
     */
    suspend fun send(data: ByteArray): Boolean {
        if (_connectionState.value != ConnectionState.CONNECTED) {
            Log.w(TAG, "Cannot send data - not connected")
            return false
        }

        sendQueue.offer(data)
        return true
    }

    /**
     * Send data and wait for response with timeout
     */
    suspend fun sendAndReceive(
        data: ByteArray,
        responseValidator: (ByteArray) -> Boolean,
        timeoutMs: Long = 5000
    ): ByteArray? = withContext(Dispatchers.IO) {
        if (!send(data)) {
            return@withContext null
        }

        try {
            withTimeout(timeoutMs) {
                dataFlow.first { responseValidator(it) }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Timeout waiting for response")
            null
        }
    }

    /**
     * Start reading data from the device
     */
    private fun startReading() {
        readingJob = scope.launch {
            val buffer = ByteArray(BUFFER_SIZE)
            var messageBuffer = ByteArray(0)

            while (isActive && _connectionState.value == ConnectionState.CONNECTED) {
                try {
                    val bytesRead = inputStream?.read(buffer) ?: -1

                    if (bytesRead > 0) {
                        val newData = buffer.copyOf(bytesRead)
                        messageBuffer += newData

                        // Process complete messages
                        val result = extractMessages(messageBuffer)
                        result.messages.forEach { message ->
                            scope.launch {
                                _dataFlow.emit(message)
                            }
                        }

                        // Keep any remaining partial message
                        messageBuffer = result.remainder
                    } else if (bytesRead == -1) {
                        Log.w(TAG, "End of stream reached")
                        handleDisconnection()
                        break
                    }
                } catch (e: IOException) {
                    Log.e(TAG, "Error reading data", e)
                    handleDisconnection()
                    break
                }
            }
        }
    }

    /**
     * Start sending queued data
     */
    private fun startSending() {
        sendJob = scope.launch {
            while (isActive && _connectionState.value == ConnectionState.CONNECTED) {
                try {
                    val data = sendQueue.poll()
                    if (data != null) {
                        outputStream?.write(data)
                        outputStream?.flush()

                        Log.d(TAG, "Sent ${data.size} bytes")
                    } else {
                        delay(10) // Small delay when queue is empty
                    }
                } catch (e: IOException) {
                    Log.e(TAG, "Error sending data", e)
                    handleDisconnection()
                    break
                }
            }
        }
    }

    /**
     * Extract complete messages from buffer
     * This implementation assumes messages are delimited by specific patterns
     * Override this for protocol-specific message parsing
     */
    private fun extractMessages(buffer: ByteArray): MessageExtractionResult {
        val messages = mutableListOf<ByteArray>()
        var currentPos = 0

        // Simple implementation - look for message boundaries
        // For Autel protocol, messages typically start with specific headers
        while (currentPos < buffer.size) {
            // Look for message start pattern (e.g., 0xAA 0x55 for Autel)
            val headerIndex = findMessageHeader(buffer, currentPos)
            if (headerIndex == -1) break

            // Try to extract complete message
            val messageEnd = findMessageEnd(buffer, headerIndex)
            if (messageEnd == -1) {
                // Incomplete message, keep in buffer
                break
            }

            val message = buffer.copyOfRange(headerIndex, messageEnd + 1)
            messages.add(message)
            currentPos = messageEnd + 1
        }

        val remainder = if (currentPos < buffer.size) {
            buffer.copyOfRange(currentPos, buffer.size)
        } else {
            ByteArray(0)
        }

        return MessageExtractionResult(messages, remainder)
    }

    private fun findMessageHeader(buffer: ByteArray, startPos: Int): Int {
        // Look for Autel message header pattern (0xAA 0x55)
        for (i in startPos until buffer.size - 1) {
            if (buffer[i] == 0xAA.toByte() && buffer[i + 1] == 0x55.toByte()) {
                return i
            }
        }
        return -1
    }

    private fun findMessageEnd(buffer: ByteArray, headerPos: Int): Int {
        // For Autel protocol, parse length field to find message end
        if (headerPos + 4 >= buffer.size) return -1

        val length = (buffer[headerPos + 2].toInt() and 0xFF) or ((buffer[headerPos + 3].toInt() and 0xFF) shl 8)

        val messageEnd = headerPos + 4 + length
        return if (messageEnd <= buffer.size) messageEnd - 1 else -1
    }

    private data class MessageExtractionResult(
        val messages: List<ByteArray>,
        val remainder: ByteArray
    )

    /**
     * Handle disconnection and attempt reconnection if appropriate
     */
    private suspend fun handleDisconnection() {
        if (_connectionState.value == ConnectionState.CONNECTED) {
            _connectionState.value = ConnectionState.RECONNECTING

            closeResources()

            // Attempt to reconnect
            scope.launch {
                delay(RECONNECT_DELAY_MS)
                if (_connectionState.value == ConnectionState.RECONNECTING) {
                    connect()
                }
            }
        }
    }

    /**
     * Close all resources
     */
    private fun closeResources() {
        try {
            inputStream?.close()
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: IOException) {
            Log.e(TAG, "Error closing resources", e)
        } finally {
            inputStream = null
            outputStream = null
            bluetoothSocket = null
        }
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        scope.cancel()
        closeResources()
    }

    /**
     * Check if currently connected
     */
    fun isConnected(): Boolean {
        return _connectionState.value == ConnectionState.CONNECTED
    }

    /**
     * Extension function to convert ByteArray to hex string for debugging
     */
    private fun ByteArray.toHexString(): String {
        return joinToString(" ") { "%02X".format(it) }
    }
}
