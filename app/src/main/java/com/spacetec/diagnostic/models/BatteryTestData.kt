package com.spacetec.diagnostic.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue

@Parcelize
data class BatteryInfo(
    val voltage: Double,
    val temperature: Double,
    val internalResistance: Double,
    val capacity: Double,
    val health: String,
    val type: String = "Lead-Acid",
    val manufactureDate: String? = null,
    val serialNumber: String? = null
) : Parcelable

@Parcelize
data class BatteryTestResult(
    val testType: String,
    val result: TestResult,
    val voltage: Double,
    val current: Double,
    val temperature: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val recommendations: List<String> = emptyList(),
    val details: @RawValue Map<String, Any> = emptyMap()
) : Parcelable

@Parcelize
data class LithiumBatteryData(
    val cellVoltages: List<Double>,
    val balancingStatus: String,
    val chargeLevel: Double,
    val cycleCount: Int,
    val maxTemperature: Double,
    val minTemperature: Double
) : Parcelable

@Parcelize
data class ChargingSystemResult(
    val alternatorVoltage: Double,
    val chargingCurrent: Double,
    val beltTension: String,
    val regulatorStatus: String,
    val result: TestResult,
    val recommendations: List<String> = emptyList()
) : Parcelable

@Parcelize
data class StartingSystemResult(
    val crankingVoltage: Double,
    val startCurrent: Double,
    val result: TestResult,
    val recommendations: List<String> = emptyList()
) : Parcelable

enum class BatteryTestType {
    QUICK_TEST,
    COMPREHENSIVE_TEST,
    LOAD_TEST,
    LITHIUM_TEST,
    CHARGING_SYSTEM_TEST,
    STARTING_SYSTEM_TEST
}
