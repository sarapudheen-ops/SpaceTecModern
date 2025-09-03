package com.spacetec.diagnostic.models

import java.util.Date

// Vehicle Information
data class Vehicle(
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engine: String,
    val transmission: String? = null,
    val driveType: String? = null,
    val mileage: Int? = null
)

// ECU Information
data class ECU(
    val id: String,
    val name: String,
    val address: String,
    val protocol: String? = null,
    var status: ECUStatus = ECUStatus.INACTIVE,
    var dtcCount: Int = 0,
    val softwareVersion: String? = null,
    val hardwareVersion: String? = null
)

enum class ECUStatus {
    ACTIVE, INACTIVE, ERROR, WARNING, UNKNOWN
}

// Diagnostic Trouble Codes (DTCs)
data class DTC(
    val code: String,
    val description: String,
    val status: DTCStatus,
    val module: String,
    val moduleAddress: String,
    val severity: String = "INFO",
    val freezeFrameData: Map<String, String>? = null,
    val timestamp: Date = Date()
)

enum class DTCStatus {
    ACTIVE, PENDING, PERMANENT, CLEARED, HISTORY
}

// Live Data
data class LiveDataItem(
    val pid: String,
    val name: String,
    val value: String,
    val unit: String,
    val min: Double? = null,
    val max: Double? = null,
    val normalRange: ClosedFloatingPointRange<Double>? = null
)

data class LiveDataGroup(
    val name: String,
    val items: List<LiveDataItem>
)

// Actuator Test
data class ActuatorTest(
    val id: String,
    val name: String,
    val description: String,
    val module: String,
    val parameters: List<TestParameter> = emptyList()
)

data class TestParameter(
    val name: String,
    val type: ParameterType,
    val min: Double? = null,
    val max: Double? = null,
    val options: List<String>? = null,
    val defaultValue: Any? = null
)

enum class ParameterType {
    BOOLEAN, INTEGER, FLOAT, STRING, SELECTION
}

// Service Functions
data class ServiceFunction(
    val id: String,
    val name: String,
    val description: String,
    val module: String,
    val category: ServiceCategory,
    val requiresAuthentication: Boolean = false
)

enum class ServiceCategory {
    RESET, ADAPTATION, CODING, PROGRAMMING, CALIBRATION, SPECIAL_FUNCTION
}

// Diagnostic Report
data class DiagnosticReport(
    val vehicle: Vehicle,
    val timestamp: Date,
    val technician: String? = null,
    val scanResults: ScanResults,
    val performedTests: List<PerformedTest> = emptyList(),
    val recommendations: List<String> = emptyList()
)

data class ScanResults(
    val dtcs: List<DTC>,
    val ecus: List<ECU>,
    val systemStatus: Map<String, Boolean>,
    val readinessMonitors: Map<String, ReadinessStatus>
)

data class PerformedTest(
    val name: String,
    val result: TestResult,
    val data: Map<String, Any> = emptyMap(),
    val timestamp: Date = Date()
)

enum class TestResult {
    PASS, FAIL, INCOMPLETE, ERROR, SUCCESS, FAILURE
}

enum class ReadinessStatus {
    READY, NOT_READY, NOT_SUPPORTED
}

// Communication Protocols
enum class Protocol {
    ISO9141_2,
    ISO14230_4_KWP2000,
    ISO15765_4_CAN,
    SAE_J1850_PWM,
    SAE_J1850_VPW,
    CAN_J1939,
    ISO14229_UDS,
    UNKNOWN
}

// Diagnostic Session
data class DiagnosticSession(
    val id: String,
    val vehicle: Vehicle,
    val startTime: Date,
    val protocol: Protocol,
    val isActive: Boolean = true
)

// Diagnostic Feature for UI
data class DiagnosticFeature(
    val id: String,
    val title: String,
    val description: String,
    val iconResId: Int,
    val requiresConnection: Boolean = true
)

// Additional models for advanced diagnostic features
data class VehicleInfo(
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engine: String,
    val transmission: String? = null,
    val driveType: String? = null
)

data class DiagnosticCode(
    val code: String,
    val description: String,
    val status: String,
    val module: String,
    val ecuAddress: String
)

data class LiveDataParameter(
    val pid: String,
    val name: String,
    val value: String,
    val unit: String,
    val min: Double? = null,
    val max: Double? = null
)

// Extension function to convert Vehicle to VehicleInfo
fun Vehicle.toVehicleInfo(): VehicleInfo {
    return VehicleInfo(
        vin = this.vin,
        make = this.make,
        model = this.model,
        year = this.year,
        engine = this.engine,
        transmission = this.transmission,
        driveType = this.driveType
    )
}

// DTCResult for compatibility with report models
data class DTCResult(
    val code: String,
    val description: String,
    val status: String,
    val module: String,
    val severity: String = "INFO",
    val freezeFrameData: Map<String, String> = emptyMap()
)

// Extension function to convert DTC to DTCResult
fun DTC.toDTCResult(): DTCResult {
    return DTCResult(
        code = this.code,
        description = this.description,
        status = this.status.name,
        module = this.module,
        severity = this.severity,
        freezeFrameData = this.freezeFrameData ?: emptyMap()
    )
}
