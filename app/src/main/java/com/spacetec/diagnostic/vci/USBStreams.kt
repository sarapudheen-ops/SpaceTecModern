package com.spacetec.diagnostic.vci

import com.hoho.android.usbserial.driver.UsbSerialPort
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Custom InputStream wrapper for USB Serial Port
 */
class USBInputStream(private val port: UsbSerialPort) : InputStream() {
    private val buffer = ByteArray(1024)
    private var bufferIndex = 0
    private var bufferLength = 0

    override fun read(): Int {
        if (bufferIndex >= bufferLength) {
            // Read more data from USB
            bufferLength = port.read(buffer, 1000) // 1 second timeout
            if (bufferLength <= 0) {
                return -1 // EOF
            }
            bufferIndex = 0
        }
        return buffer[bufferIndex++].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0

        // Try to read directly from port
        val bytesRead = port.read(b, 1000)
        return if (bytesRead > 0) bytesRead else -1
    }

    override fun available(): Int {
        return bufferLength - bufferIndex
    }

    override fun close() {
        // Port is closed by the adapter
    }
}

/**
 * Custom OutputStream wrapper for USB Serial Port
 */
class USBOutputStream(private val port: UsbSerialPort) : OutputStream() {
    override fun write(b: Int) {
        val buffer = byteArrayOf(b.toByte())
        write(buffer, 0, 1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        if (len == 0) return

        val timeout = 1000 // 1 second timeout
        var written = 0

        while (written < len) {
            val remaining = len - written
            val dataToWrite = b.copyOfRange(off + written, off + written + remaining)
            val bytesWritten = port.write(dataToWrite, timeout)
            if (bytesWritten <= 0) {
                throw IOException("Failed to write to USB port")
            }
            written += bytesWritten
        }
    }

    override fun flush() {
        // USB serial doesn't need flushing
    }

    override fun close() {
        // Port is closed by the adapter
    }
}
