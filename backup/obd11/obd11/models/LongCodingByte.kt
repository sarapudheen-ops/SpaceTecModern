package com.spacetec.diagnostic.obd11.models

data class LongCodingByte(
    val index: Int,
    var value: Int,
    val bits: List<Bit>
) {
    data class Bit(
        val position: Int,
        var value: Boolean,
        val description: String = ""
    )
}
