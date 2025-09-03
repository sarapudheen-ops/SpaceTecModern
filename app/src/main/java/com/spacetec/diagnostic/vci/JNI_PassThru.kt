package com.spacetec.diagnostic.vci

/**
 * JNI PassThru interface for OBD2 communication
 * Based on J2534 PassThru standard used by Autel devices
 */
object JNI_PassThru {

    // J2534 Protocol IDs matching the C++ implementation
    const val J1850VPW = 0x01
    const val J1850PWM = 0x02
    const val ISO9141 = 0x03
    const val ISO14230 = 0x04
    const val CAN = 0x05
    const val ISO15765 = 0x06

    // J2534 Error Codes
    const val STATUS_NOERROR = 0x00
    const val ERR_DEVICE_NOT_CONNECTED = 0x08
    const val ERR_TIMEOUT = 0x09

    // Message structure for PassThru
    data class PassThruMsg(
        val protocolID: Int,
        val rxStatus: Int = 0,
        val txFlags: Int = 0,
        val timestamp: Int = 0,
        val data: ByteArray
    )

    /**
     * Open connection to a specific channel
     * @param protocolID The protocol to use (e.g., ISO15765 for CAN)
     * @param flags Connection flags
     * @param baudrate Baud rate (usually 500000 for CAN)
     * @return Channel ID or -1 on error
     */
    external fun PassThruConnect(protocolID: Int, flags: Int, baudrate: Int): Int

    /**
     * Disconnect from a channel
     * @param channelID The channel to disconnect
     * @return 0 on success, error code otherwise
     */
    external fun PassThruDisconnect(channelID: Int): Int

    /**
     * Write messages to the device
     * @param channelID The channel to write to
     * @param msgData The message data as byte array
     * @param timeout Timeout in milliseconds
     * @return Number of messages written or -1 on error
     */
    external fun PassThruWriteMsgs(channelID: Int, msgData: ByteArray, timeout: Int): Int

    /**
     * Read messages from the device
     * @param channelID The channel to read from
     * @param numMsgs Number of messages to read
     * @param timeout Timeout in milliseconds
     * @return Array of message data or null on error
     */
    external fun PassThruReadMsgs(channelID: Int, numMsgs: Int, timeout: Int): Array<ByteArray>?

    /**
     * Start a message filter
     * @param channelID The channel ID
     * @param filterType Filter type (PASS_FILTER, BLOCK_FILTER, etc.)
     * @param maskMsg Mask message data
     * @param patternMsg Pattern message data
     * @return Filter ID or -1 on error
     */
    external fun PassThruStartMsgFilter(
        channelID: Int,
        filterType: Int,
        maskMsg: ByteArray?,
        patternMsg: ByteArray?
    ): Int

    /**
     * Stop a message filter
     * @param channelID The channel ID
     * @param filterID The filter ID to stop
     * @return 0 on success, error code otherwise
     */
    external fun PassThruStopMsgFilter(channelID: Int, filterID: Int): Int

    /**
     * Set configuration parameter
     * @param channelID The channel ID
     * @param parameter Parameter ID
     * @param value Parameter value
     * @return 0 on success, error code otherwise
     */
    external fun PassThruIoctl(channelID: Int, parameter: Int, value: Int): Int

    /**
     * Get last error description
     * @return Error description string
     */
    external fun PassThruGetLastError(): String

    /**
     * Helper function to send OBD2 command and get response
     * This is a higher-level function that handles the PassThru protocol
     * @param channelID The channel ID
     * @param command OBD2 command as hex string (e.g., "0100" for supported PIDs)
     * @param timeout Timeout in milliseconds
     * @return Response as hex string or null on error
     */
    external fun sendOBDCommand(channelID: Int, command: String, timeout: Int = 200): String?

    /**
     * Helper function to clear DTCs using proper UDS protocol
     * @param channelID The channel ID
     * @return true if successful
     */
    external fun clearDTCs(channelID: Int): Boolean

    /**
     * Helper function to read VIN
     * @param channelID The channel ID
     * @return VIN string or null on error
     */
    external fun readVIN(channelID: Int): String?
}
