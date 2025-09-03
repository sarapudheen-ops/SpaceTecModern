package com.spacetec.diagnostic.obd11.models

data class ControlUnit(
    val address: String,
    val name: String,
    val partNumber: String = "",
    val softwareVersion: String = "",
    val hardwareVersion: String = "",
    val hasErrors: Boolean = false,
    val dtcCount: Int = 0,
    val isOnline: Boolean = true,
    val supportsLongCoding: Boolean = false,
    val supportsAdaptation: Boolean = false
)
