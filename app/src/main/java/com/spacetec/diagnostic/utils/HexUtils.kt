package com.spacetec.diagnostic.utils

object HexUtils {
    fun bytesToHex(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size): String {
        val sb = StringBuilder()
        for (i in offset until (offset + length).coerceAtMost(bytes.size)) {
            sb.append(String.format("%02X", bytes[i].toInt() and 0xFF))
        }
        return sb.toString()
    }

    fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    fun hexToAscii(hex: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < hex.length) {
            val str = hex.substring(i, i + 2)
            sb.append(str.toInt(16).toChar())
            i += 2
        }
        return sb.toString()
    }

    fun asciiToHex(ascii: String): String {
        val chars = ascii.toCharArray()
        val hex = StringBuilder()
        for (aChar in chars) {
            hex.append(String.format("%02X", aChar.code))
        }
        return hex.toString()
    }

    fun isHex(hex: String): Boolean {
        val hexPattern = "^[0-9A-Fa-f]+"
        return hex.matches(hexPattern.toRegex())
    }

    fun hexStringToBytes(hex: String): ByteArray {
        // Same as hexToBytes but handles spaces
        val cleanHex = hex.replace(" ", "")
        return hexToBytes(cleanHex)
    }

    fun hexStringToByteArray(hex: String): ByteArray {
        // Alias for hexStringToBytes
        return hexStringToBytes(hex)
    }

    fun bytesToInt(bytes: ByteArray, offset: Int = 0, length: Int = 2): Int {
        var result = 0
        for (i in 0 until length.coerceAtMost(bytes.size - offset)) {
            result = (result shl 8) or (bytes[offset + i].toInt() and 0xFF)
        }
        return result
    }

    fun byteArrayToHexString(bytes: ByteArray): String {
        return bytesToHex(bytes)
    }
}
