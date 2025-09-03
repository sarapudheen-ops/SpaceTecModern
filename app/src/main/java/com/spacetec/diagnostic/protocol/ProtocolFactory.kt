package com.spacetec.diagnostic.protocol

import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Factory class for creating protocol instances
 */
object ProtocolFactory {
    /**
     * Create a new protocol instance
     * @param type The protocol type to create
     * @return A new protocol instance
     */
    fun createProtocol(type: ProtocolType): DiagnosticProtocol {
        return when (type) {
            ProtocolType.CAN, ProtocolType.CAN_EXT, ProtocolType.ISO15765 -> CanProtocol()
            ProtocolType.ISO14230 -> KWP2000Protocol()
            ProtocolType.ISO9141 -> Iso9141Protocol()
            ProtocolType.J1850PWM -> J1850PwmProtocol()
            ProtocolType.J1850VPW -> J1850VpwProtocol()
            ProtocolType.J1939 -> J1939Protocol()
            ProtocolType.J1708 -> J1708Protocol()
            ProtocolType.ISO_TP -> IsoTpProtocol()
            ProtocolType.AUTO -> throw IllegalArgumentException("AUTO protocol must be resolved first")
            ProtocolType.NONE -> throw IllegalArgumentException("No protocol selected")
        }.also {
            // Apply default parameters
            val defaultParams = getDefaultParameters(type)
            if (defaultParams.isNotEmpty()) {
                it.setParameters(defaultParams)
            }
        }
    }

    /**
     * Get default parameters for a protocol
     */
    private fun getDefaultParameters(type: ProtocolType): Map<String, Any> {
        return when (type) {
            ProtocolType.CAN, ProtocolType.CAN_EXT, ProtocolType.ISO15765 -> mapOf(
                "baudrate" to 500000,
                "id_type" to if (type == ProtocolType.CAN_EXT) "extended" else "standard",
                "block_size" to 8,
                "separation_time" to 0,
                "padding_byte" to 0xAA.toByte()
            )
            ProtocolType.ISO14230 -> mapOf(
                "baudrate" to 10400,
                "fast_init" to true
            )
            ProtocolType.ISO9141 -> mapOf(
                "baudrate" to 10400,
                "k_line" to true,
                "l_line" to false
            )
            ProtocolType.J1850PWM -> mapOf(
                "baudrate" to 41600
            )
            ProtocolType.J1850VPW -> mapOf(
                "baudrate" to 10400
            )
            ProtocolType.J1939 -> mapOf(
                "baudrate" to 250000
            )
            ProtocolType.J1708 -> mapOf(
                "baudrate" to 9600
            )
            ProtocolType.ISO_TP -> mapOf(
                "baudrate" to 500000
            )
            ProtocolType.AUTO, ProtocolType.NONE -> emptyMap()
        }
    }

    /**
     * Get all supported protocols
     */
    fun getSupportedProtocols(): List<ProtocolType> {
        return ProtocolType.values().toList()
    }

    /**
     * Get protocol by name
     */
    fun getProtocolByName(name: String): ProtocolType? {
        return ProtocolType.values().find { it.name.equals(name, ignoreCase = true) }
    }
}

// Placeholder protocol implementations (to be implemented as needed)
class Iso9141Protocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.ISO9141
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}

class J1850PwmProtocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.J1850PWM
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}

class J1850VpwProtocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.J1850VPW
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}

class J1708Protocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.J1708
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}

class IsoTpProtocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.ISO_TP
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}

class J1939Protocol : DiagnosticProtocol {
    override val protocolType: ProtocolType = ProtocolType.J1939
    override suspend fun connect() {}
    override suspend fun disconnect() {}
    override fun isConnected(): Boolean = false
    override suspend fun sendRequest(request: ByteArray): ByteArray = byteArrayOf()
    override fun startMonitoring() = MutableSharedFlow<ByteArray>()
    override fun stopMonitoring() {}
    override fun setParameters(params: Map<String, Any>) {}
}
