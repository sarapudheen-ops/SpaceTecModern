package com.spacetec.diagnostic.obd11.models

data class BasicSetting(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val channel: Int,
    val procedure: String,
    val warningMessage: String = "",
    val requiresIgnitionOn: Boolean = true,
    val requiresEngineOff: Boolean = true
)
