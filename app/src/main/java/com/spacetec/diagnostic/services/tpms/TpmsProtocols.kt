package com.spacetec.diagnostic.services.tpms

/**
 * TPMS Communication Protocols and Data Structures
 */
object TpmsProtocols {

    /**
     * Common TPMS message formats
     */
    sealed class TpmsMessage {
        abstract val messageId: Byte
        abstract val length: Int

        data class ActivationRequest(
            val frequency: Float,
            val duration: Int = 5000 // milliseconds
        ) : TpmsMessage() {
            override val messageId: Byte = 0x01
            override val length: Int = 6
        }

        data class SensorResponse(
            val sensorId: ByteArray,
            val pressure: Float,
            val temperature: Float,
            val battery: Float,
            val flags: Byte
        ) : TpmsMessage() {
            override val messageId: Byte = 0x02
            override val length: Int = 12
        }

        data class ProgrammingCommand(
            val targetId: ByteArray,
            val newId: ByteArray,
            val protocol: Byte,
            val checksum: Byte
        ) : TpmsMessage() {
            override val messageId: Byte = 0x03
            override val length: Int = 10
        }
    }

    /**
     * TPMS Frame structure for RF communication
     */
    data class TpmsFrame(
        val preamble: ByteArray = byteArrayOf(0xAA.toByte(), 0xAA.toByte()),
        val sync: ByteArray = byteArrayOf(0x2D.toByte(), 0xD4.toByte()),
        val data: ByteArray,
        val crc: ByteArray
    ) {
        fun toByteArray(): ByteArray {
            return preamble + sync + data + crc
        }
    }

    /**
     * OBD commands for TPMS operations
     */
    object ObdCommands {
        // Standard TPMS PIDs
        const val TPMS_STATUS = "01 70"
        const val TPMS_PRESSURE_FL = "01 71"
        const val TPMS_PRESSURE_FR = "01 72"
        const val TPMS_PRESSURE_RL = "01 73"
        const val TPMS_PRESSURE_RR = "01 74"
        const val TPMS_PRESSURE_SPARE = "01 75"

        // Manufacturer-specific commands
        object GM {
            const val RELEARN_MODE = "20 01 00"
            const val SENSOR_IDS = "22 C0 40"
        }

        object Ford {
            const val TRAIN_MODE = "10 03"
            const val READ_SENSORS = "22 F0 90"
        }

        object Toyota {
            const val INIT_TPMS = "30 01 0A"
            const val SENSOR_DATA = "21 40"
        }

        object Honda {
            const val CALIBRATE = "AA 01 06 00"
            const val SENSOR_INFO = "21 A0"
        }
    }

    /**
     * CRC calculation for TPMS frames
     */
    object CrcCalculator {
        private const val CRC8_POLY = 0x07
        private const val CRC16_POLY = 0x1021

        fun calculateCrc8(data: ByteArray): Byte {
            var crc = 0xFF

            for (byte in data) {
                crc = crc xor (byte.toInt() and 0xFF)

                for (i in 0..7) {
                    if ((crc and 0x80) != 0) {
                        crc = ((crc shl 1) xor CRC8_POLY) and 0xFF
                    } else {
                        crc = (crc shl 1) and 0xFF
                    }
                }
            }

            return crc.toByte()
        }

        fun calculateCrc16(data: ByteArray): ByteArray {
            var crc = 0xFFFF

            for (byte in data) {
                crc = crc xor ((byte.toInt() and 0xFF) shl 8)

                for (i in 0..7) {
                    if ((crc and 0x8000) != 0) {
                        crc = ((crc shl 1) xor CRC16_POLY) and 0xFFFF
                    } else {
                        crc = (crc shl 1) and 0xFFFF
                    }
                }
            }

            return byteArrayOf(
                ((crc shr 8) and 0xFF).toByte(),
                (crc and 0xFF).toByte()
            )
        }
    }

    /**
     * Manchester encoding/decoding for TPMS data
     */
    object ManchesterCodec {
        fun encode(data: ByteArray): ByteArray {
            val encoded = mutableListOf<Byte>()

            for (byte in data) {
                var encodedByte = 0
                var bitPosition = 0

                for (i in 7 downTo 0) {
                    val bit = (byte.toInt() shr i) and 1
                    if (bit == 1) {
                        // 1 = low-to-high transition
                        encodedByte = encodedByte or (0b01 shl bitPosition)
                    } else {
                        // 0 = high-to-low transition
                        encodedByte = encodedByte or (0b10 shl bitPosition)
                    }
                    bitPosition += 2

                    if (bitPosition >= 8) {
                        encoded.add(encodedByte.toByte())
                        encodedByte = 0
                        bitPosition = 0
                    }
                }
            }

            return encoded.toByteArray()
        }

        fun decode(data: ByteArray): ByteArray {
            val decoded = mutableListOf<Byte>()
            var decodedByte = 0
            var bitPosition = 7

            for (i in data.indices step 2) {
                if (i + 1 < data.size) {
                    val pair = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)

                    for (j in 14 downTo 0 step 2) {
                        val transition = (pair shr j) and 0b11
                        val bit = when (transition) {
                            0b01 -> 1 // low-to-high = 1
                            0b10 -> 0 // high-to-low = 0
                            else -> continue // Invalid transition
                        }

                        decodedByte = decodedByte or (bit shl bitPosition)
                        bitPosition--

                        if (bitPosition < 0) {
                            decoded.add(decodedByte.toByte())
                            decodedByte = 0
                            bitPosition = 7
                        }
                    }
                }
            }

            return decoded.toByteArray()
        }
    }

    /**
     * FSK (Frequency Shift Keying) modulation parameters
     */
    object FskParameters {
        data class FskConfig(
            val centerFrequency: Float,
            val deviation: Float,
            val baudRate: Int
        )

        val TPMS_315_CONFIG = FskConfig(
            centerFrequency = 315.0f,
            deviation = 50.0f, // ±50 kHz
            baudRate = 9600
        )

        val TPMS_433_CONFIG = FskConfig(
            centerFrequency = 433.92f,
            deviation = 50.0f, // ±50 kHz
            baudRate = 9600
        )
    }

    /**
     * Sensor manufacturer codes
     */
    enum class SensorManufacturer(val code: Byte, val displayName: String) {
        SCHRADER(0x01, "Schrader"),
        CONTINENTAL(0x02, "Continental/VDO"),
        PACIFIC(0x03, "Pacific"),
        TRW(0x04, "TRW"),
        BENDIX(0x05, "Bendix"),
        DENSO(0x06, "Denso"),
        ALPS(0x07, "Alps"),
        SIEMENS(0x08, "Siemens"),
        BOSCH(0x09, "Bosch"),
        HELLA(0x0A, "Hella"),
        UNKNOWN(0xFF.toByte(), "Unknown");

        companion object {
            fun fromCode(code: Byte): SensorManufacturer {
                return values().find { it.code == code } ?: UNKNOWN
            }
        }
    }
}
