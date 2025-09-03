package com.spacetec.diagnostic.reports.generators

import android.content.Context
import android.os.Environment
import com.spacetec.diagnostic.reports.models.DiagnosticReportData
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class PDFReportGeneratorImpl(private val context: Context?) : ReportGenerator {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun generateReport(data: DiagnosticReportData, fileName: String): File {
        // For now, generate a simple text report that can be converted to PDF later
        // In production, use proper PDF library like iTextPDF

        val reportDir = File(context?.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "DiagnosticReports")
        if (!reportDir.exists()) {
            reportDir.mkdirs()
        }

        val reportFile = File(reportDir, fileName.replace(".pdf", ".txt"))

        FileWriter(reportFile).use { writer ->
            writer.appendLine("=== DIAGNOSTIC REPORT ===")
            writer.appendLine()
            writer.appendLine("Report Date: ${dateFormat.format(data.scanDate)}")
            writer.appendLine("Technician: ${data.technicianName}")

            data.shopName?.let { writer.appendLine("Shop: $it") }
            data.shopAddress?.let { writer.appendLine("Address: $it") }
            data.shopPhone?.let { writer.appendLine("Phone: $it") }

            writer.appendLine()
            writer.appendLine("=== VEHICLE INFORMATION ===")
            data.vehicleInfo?.let { vehicle ->
                writer.appendLine("VIN: ${vehicle.vin}")
                writer.appendLine("Make: ${vehicle.make}")
                writer.appendLine("Model: ${vehicle.model}")
                writer.appendLine("Year: ${vehicle.year}")
                writer.appendLine("Engine: ${vehicle.engine}")
                writer.appendLine("Mileage: ${vehicle.mileage ?: 0} km")
            }

            writer.appendLine()
            writer.appendLine("=== DIAGNOSTIC TROUBLE CODES ===")
            if (data.dtcCodes.isEmpty()) {
                writer.appendLine("No trouble codes found.")
            } else {
                data.dtcCodes.forEach { dtc ->
                    writer.appendLine("Code: ${dtc.code}")
                    writer.appendLine("Description: ${dtc.description}")
                    writer.appendLine("Status: ${dtc.status}")
                    writer.appendLine("Module: ${dtc.module}")
                    writer.appendLine()
                }
            }

            writer.appendLine("=== LIVE DATA SNAPSHOT ===")
            data.liveDataSnapshot?.forEach { item ->
                writer.appendLine("${item.name}: ${item.value} ${item.unit}")
            }

            data.notes?.let {
                writer.appendLine()
                writer.appendLine("=== NOTES ===")
                writer.appendLine(it)
            }

            writer.appendLine()
            writer.appendLine("=== END OF REPORT ===")
        }

        return reportFile
    }
}
