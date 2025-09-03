package com.spacetec.diagnostic.obd11.models

import com.spacetec.diagnostic.obd11.models.VagECU

data class ECUScanResult(
    val ecu: VagECU,
    val isOnline: Boolean,
    val partNumber: String,
    val softwareVersion: String,
    val hardwareVersion: String,
    val dtcCount: Int,
    val error: String? = null
)

data class CodingOption(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val ecuAddress: String,
    val codingAddress: Int,
    val bitPosition: Int,
    var currentValue: Boolean,
    var isSelected: Boolean = false,
    val possibleValues: List<String>? = null,
    val warning: String? = null
)

data class AdaptationOption(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val ecuAddress: String,
    val adaptationAddress: Int,
    val bitPosition: Int,
    var currentValue: Boolean,
    var isSelected: Boolean = false
)
