package com.spacetec.diagnostic.obd.models

import java.util.Date

// Mode 06 - Test Results, Oxygen Sensor Monitoring
data class Mode06Data(
    val testId: Int,
    val testResults: List<OxygenSensorTest>,
    val timestamp: Date
)

data class OxygenSensorTest(
    val testId: Int,
    val bank: Int,
    val sensor: Int,
    val testValue: Int,
    val minValue: Int,
    val maxValue: Int,
    val unit: String,
    val status: String // PASS, FAIL, UNKNOWN
)

// Mode 08 - Control of On-board Systems
data class Mode08Data(
    val testId: Int,
    val controlSystems: List<ControlSystemTest>,
    val timestamp: Date
)

data class ControlSystemTest(
    val testId: Int,
    val name: String,
    val systemCode: String,
    var result: String = "",
    var isSupported: Boolean = false,
    var isActive: Boolean = false
)

// Mode 09 - Vehicle Information
data class Mode09Data(
    val pid: Int,
    val vehicleInfo: Map<String, String>,
    val timestamp: Date
)

// Enhanced Diagnostic Protocols
enum class EnhancedProtocol {
    UDS, // Unified Diagnostic Services (ISO 14229)
    KWP2000, // Keyword Protocol 2000 (ISO 14230)
    J1939, // SAE J1939 (Heavy Duty)
    CAN_TP // CAN Transport Protocol (ISO-TP)
}

data class EnhancedDiagnosticData(
    val protocol: EnhancedProtocol,
    val serviceId: Int,
    val serviceName: String,
    val response: String,
    val timestamp: Date
)

// UDS Services
data class UDSService(
    val serviceId: Int,
    val serviceName: String
)

// KWP2000 Services
data class KWPService(
    val serviceId: Int,
    val serviceName: String
)

// J1939 Messages
data class J1939Message(
    val pgn: Int,
    val description: String
)

// CAN-TP Services
data class CANTPService(
    val serviceId: Int,
    val serviceName: String
)

// Manufacturer-specific PIDs
enum class VehicleManufacturer {
    FORD,
    GM,
    CHRYSLER,
    TOYOTA,
    HONDA,
    NISSAN,
    BMW,
    MERCEDES,
    AUDI,
    VOLKSWAGEN,
    HYUNDAI,
    KIA,
    MAZDA,
    MITSUBISHI,
    SUBARU,
    VOLVO,
    JAGUAR,
    LAND_ROVER,
    PORSCHE,
    MINI,
    TESLA,
    UNKNOWN
}

data class ManufacturerPID(
    val id: String,
    val name: String,
    val command: String,
    val unit: String,
    val description: String = "",
    val dataType: String = "INT",
    val scaling: Double = 1.0,
    val offset: Double = 0.0
)

data class ManufacturerPIDData(
    val manufacturer: VehicleManufacturer,
    val pid: ManufacturerPID,
    val value: String,
    val timestamp: Date
)

// Enhanced OBD Data Types
data class OBDMonitoringData(
    val mode06Data: List<Mode06Data> = emptyList(),
    val mode08Data: List<Mode08Data> = emptyList(),
    val mode09Data: List<Mode09Data> = emptyList(),
    val enhancedData: List<EnhancedDiagnosticData> = emptyList(),
    val manufacturerData: List<ManufacturerPIDData> = emptyList(),
    val timestamp: Date = Date()
)

// Test Results for Mode 06
data class CatalystTest(
    val testId: Int,
    val bank: Int,
    val efficiency: Double,
    val threshold: Double,
    val status: String
)

data class OxygenSensorHeaterTest(
    val testId: Int,
    val bank: Int,
    val sensor: Int,
    val resistance: Double,
    val current: Double,
    val status: String
)

data class EGRFlowTest(
    val testId: Int,
    val flowRate: Double,
    val expectedFlow: Double,
    val status: String
)

data class EvapSystemTest(
    val testId: Int,
    val pressure: Double,
    val leakDetected: Boolean,
    val status: String
)

// Enhanced Protocol Data
data class UDSSecurityAccess(
    val level: Int,
    val seed: ByteArray,
    val key: ByteArray,
    val status: String
)

data class UDSRoutineControl(
    val routineId: Int,
    val routineName: String,
    val controlType: String, // START, STOP, REQUEST_RESULTS
    val result: String
)

data class KWPDynamicDefineDataIdentifier(
    val identifier: Int,
    val memoryAddress: Int,
    val memorySize: Int,
    val data: ByteArray
)

data class J1939DiagnosticMessage(
    val pgn: Int,
    val source: Int,
    val destination: Int,
    val priority: Int,
    val data: ByteArray,
    val timestamp: Date
)

// Vehicle-specific diagnostic data
data class HybridSystemData(
    val batterySOC: Double,
    val batteryTemperature: Double,
    val motorRPM: Int,
    val inverterTemperature: Double,
    val energyFlow: String,
    val regenStatus: String
)

data class TurbochargerData(
    val boostPressure: Double,
    val actuatorPosition: Double,
    val compressorRPM: Int,
    val wastegatePosition: Double,
    val intercoolerTemperature: Double
)

data class TransmissionData(
    val fluidTemperature: Double,
    val pressure: Double,
    val currentGear: Int,
    val torqueConverterStatus: String,
    val shiftSolenoidStatus: Map<String, Boolean>
)

data class EmissionSystemData(
    val dpfSootLoad: Double,
    val dpfRegenStatus: String,
    val scr_adblueLevel: Double,
    val noxSensorReading: Double,
    val egr_position: Double,
    val catalystEfficiency: Double
)

// Error handling for advanced features
data class AdvancedOBDError(
    val errorCode: String,
    val description: String,
    val mode: String, // MODE_06, MODE_08, MODE_09, UDS, KWP2000, J1939, CAN_TP
    val timestamp: Date
)

// Configuration for advanced features
data class AdvancedOBDConfig(
    val enableMode06: Boolean = true,
    val enableMode08: Boolean = true,
    val enableMode09: Boolean = true,
    val enableUDS: Boolean = true,
    val enableKWP2000: Boolean = true,
    val enableJ1939: Boolean = false,
    val enableCANTP: Boolean = true,
    val enableManufacturerPIDs: Boolean = true,
    val preferredProtocol: EnhancedProtocol = EnhancedProtocol.UDS,
    val requestTimeout: Long = 5000L,
    val maxRetries: Int = 3
)

// Session management for advanced diagnostics
data class AdvancedDiagnosticSession(
    val sessionId: String,
    val protocol: EnhancedProtocol,
    val manufacturer: VehicleManufacturer,
    val ecuAddress: Int,
    val securityLevel: Int,
    val isActive: Boolean,
    val startTime: Date,
    val lastActivity: Date
)

// Performance monitoring
data class PerformanceMonitoring(
    val monitorName: String,
    val currentValue: Double,
    val minValue: Double,
    val maxValue: Double,
    val testCount: Int,
    val passCount: Int,
    val failCount: Int,
    val unit: String,
    val status: String
)

// Service readiness indicators
data class ServiceReadiness(
    val serviceName: String,
    val isReady: Boolean,
    val completionStatus: String,
    val testsSinceLastReset: Int,
    val drivingCyclesSinceLastReset: Int
)

// Advanced PID categories
enum class PIDCategory {
    FUEL_SYSTEM,
    IGNITION_SYSTEM,
    EMISSIONS,
    TRANSMISSION,
    HVAC,
    ELECTRICAL,
    BODY_CONTROL,
    CHASSIS,
    HYBRID_ELECTRIC,
    TURBO_SUPERCHARGER,
    EXHAUST_AFTERTREATMENT,
    SECURITY,
    NETWORK,
    MANUFACTURING
}

data class CategorizedPID(
    val pid: ManufacturerPID,
    val category: PIDCategory,
    val subcategory: String,
    val importance: Int, // 1-5 scale
    val refreshRate: Long // milliseconds
)
