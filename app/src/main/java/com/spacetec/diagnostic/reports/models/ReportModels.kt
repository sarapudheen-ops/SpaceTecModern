package com.spacetec.diagnostic.reports.models

import java.util.Date

data class DiagnosticReport(
    val id: String,
    val vehicleInfo: VehicleInfo,
    val diagnosticSession: DiagnosticSession,
    val testResults: List<TestResult>,
    val dtcResults: List<DTCResult>,
    val recommendations: List<Recommendation>,
    val technician: TechnicianInfo,
    val shopInfo: ShopInfo,
    val timestamp: Date = Date()
)

data class VehicleInfo(
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engine: String,
    val transmission: String? = null,
    val mileage: Int? = null,
    val licenseNumber: String? = null,
    val ownerName: String? = null,
    val ownerPhone: String? = null
)

data class DiagnosticSession(
    val sessionId: String,
    val startTime: Date,
    val endTime: Date,
    val duration: Long, // in milliseconds
    val sessionType: String, // DIAGNOSTIC, MAINTENANCE, INSPECTION
    val protocol: String,
    val scannerModel: String? = null,
    val softwareVersion: String? = null
)

data class TestResult(
    val testName: String,
    val testType: String, // ACTUATOR, LIVE_DATA, SERVICE_FUNCTION, etc.
    val module: String,
    val result: String, // PASS, FAIL, INCOMPLETE, NOT_TESTED
    val value: String? = null,
    val unit: String? = null,
    val normalRange: String? = null,
    val description: String? = null,
    val severity: String = "INFO" // INFO, WARNING, ERROR, CRITICAL
)

data class DTCResult(
    val code: String,
    val description: String,
    val status: String, // ACTIVE, PENDING, PERMANENT, CLEARED, HISTORY
    val module: String,
    val moduleAddress: String,
    val isCritical: Boolean = false,
    val isEmissionRelated: Boolean = false,
    val freezeFrameData: Map<String, String>? = null,
    val occurrenceCount: Int = 1,
    val firstOccurrence: Date? = null,
    val repairProcedure: String? = null
)

data class Recommendation(
    val priority: String, // HIGH, MEDIUM, LOW
    val category: String, // REPAIR, MAINTENANCE, INSPECTION
    val description: String,
    val estimatedCost: Double? = null,
    val urgency: String = "NORMAL", // IMMEDIATE, URGENT, NORMAL, SCHEDULED
    val relatedDTCs: List<String> = emptyList()
)

data class TechnicianInfo(
    val name: String,
    val certification: String? = null,
    val licenseNumber: String? = null,
    val email: String? = null,
    val phone: String? = null
)

data class ShopInfo(
    val name: String,
    val address: String,
    val phone: String,
    val email: String? = null,
    val website: String? = null,
    val logo: ByteArray? = null
)

// Report Template Configuration
data class ReportTemplate(
    val id: String,
    val name: String,
    val description: String,
    val sections: List<ReportSection>,
    val headerConfig: HeaderConfig,
    val footerConfig: FooterConfig,
    val styling: ReportStyling
)

data class ReportSection(
    val id: String,
    val title: String,
    val type: SectionType,
    val isVisible: Boolean = true,
    val order: Int,
    val config: Map<String, Any> = emptyMap()
)

enum class SectionType {
    VEHICLE_INFO,
    DIAGNOSTIC_SESSION,
    TEST_RESULTS,
    DTC_RESULTS,
    RECOMMENDATIONS,
    FREEZE_FRAME_DATA,
    CHARTS_GRAPHS,
    TECHNICIAN_NOTES,
    SIGNATURE
}

data class HeaderConfig(
    val showLogo: Boolean = true,
    val showShopInfo: Boolean = true,
    val showDate: Boolean = true,
    val showPageNumbers: Boolean = true,
    val customText: String? = null
)

data class FooterConfig(
    val showDisclaimer: Boolean = true,
    val showContactInfo: Boolean = true,
    val showCertification: Boolean = true,
    val customText: String? = null
)

data class ReportStyling(
    val primaryColor: String = "#1976D2",
    val secondaryColor: String = "#424242",
    val accentColor: String = "#FF5722",
    val fontFamily: String = "Roboto",
    val fontSize: Int = 12,
    val showGridLines: Boolean = true,
    val compactMode: Boolean = false
)

// Export Configuration
data class ExportConfig(
    val format: ExportFormat,
    val fileName: String,
    val includeImages: Boolean = true,
    val includeCharts: Boolean = true,
    val compression: CompressionLevel = CompressionLevel.MEDIUM,
    val password: String? = null
)

enum class ExportFormat {
    PDF,
    HTML,
    EXCEL,
    CSV,
    JSON
}

enum class CompressionLevel {
    NONE,
    LOW,
    MEDIUM,
    HIGH
}

// Print Configuration
data class PrintConfig(
    val paperSize: PaperSize = PaperSize.A4,
    val orientation: Orientation = Orientation.PORTRAIT,
    val margins: Margins = Margins(),
    val colorMode: ColorMode = ColorMode.COLOR,
    val copies: Int = 1,
    val duplex: Boolean = false
)

enum class PaperSize {
    A4, A5, LETTER, LEGAL
}

enum class Orientation {
    PORTRAIT, LANDSCAPE
}

data class Margins(
    val top: Float = 20f,
    val bottom: Float = 20f,
    val left: Float = 20f,
    val right: Float = 20f
)

enum class ColorMode {
    COLOR, GRAYSCALE, BLACK_AND_WHITE
}
