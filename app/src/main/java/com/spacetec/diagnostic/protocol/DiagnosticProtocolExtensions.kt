package com.spacetec.diagnostic.protocol

import com.spacetec.diagnostic.utils.HexUtils

/**
 * Extension functions for DiagnosticProtocol interface
 */

/**
 * Send a command string (hex format) and receive a response string
 */
suspend fun DiagnosticProtocol.sendCommand(command: String): String {
    // Convert hex string command to byte array
    val commandBytes = HexUtils.hexStringToByteArray(command.replace(" ", ""))

    // Send request and get response
    val responseBytes = sendRequest(commandBytes)

    // Convert response bytes to hex string
    return HexUtils.bytesToHex(responseBytes)
}

/**
 * Send a formatted OBD command (with mode and PID) and get response
 */
suspend fun DiagnosticProtocol.sendOBDCommand(mode: Int, pid: Int): String {
    val command = String.format("%02X%02X", mode, pid)
    return sendCommand(command)
}

/**
 * Send multi-byte command
 */
suspend fun DiagnosticProtocol.sendMultiByteCommand(bytes: ByteArray): ByteArray {
    return sendRequest(bytes)
}
