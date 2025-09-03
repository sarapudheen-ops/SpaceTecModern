package com.spacetec.diagnostic.vci

import com.spacetec.diagnostic.protocol.ProtocolType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Base class for all VCI (Vehicle Communication Interface) adapters
 */
abstract class BaseVCIAdapter {
    /**
     * Name of the VCI adapter
     */
    abstract val name: String

    /**
     * List of supported protocols
     */
    abstract val supportedProtocols: List<ProtocolType>

    /**
     * Connection state
     */
    protected val _connectionState = MutableStateFlow(false)
    val connectionState: StateFlow<Boolean> = _connectionState

    /**
     * Connect to the VCI adapter
     */
    abstract suspend fun connect(): Boolean

    /**
     * Disconnect from the VCI adapter
     */
    abstract suspend fun disconnect()

    /**
     * Send data to the vehicle and receive response
     */
    abstract suspend fun send(data: ByteArray): ByteArray

    /**
     * Check if the adapter is connected
     */
    fun isConnected(): Boolean = _connectionState.value

    /**
     * Set protocol type
     */
    open suspend fun setProtocol(protocol: ProtocolType): Boolean {
        return supportedProtocols.contains(protocol)
    }

    /**
     * Get current protocol type
     */
    open fun getCurrentProtocolType(): ProtocolType {
        return ProtocolType.AUTO
    }
}
