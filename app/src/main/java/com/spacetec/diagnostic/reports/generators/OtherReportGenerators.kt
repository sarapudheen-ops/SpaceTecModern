package com.spacetec.diagnostic.reports.generators

import com.google.gson.GsonBuilder
import com.spacetec.diagnostic.reports.models.DiagnosticReportData
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook

class ExcelReportGenerator : ReportGenerator {
    override fun generateReport(data: DiagnosticReportData, fileName: String): File {
        val workbook = XSSFWorkbook()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        // Create Summary Sheet
        val summarySheet = workbook.createSheet("Summary")
        var rowNum = 0

        // Title
        val titleRow = summarySheet.createRow(rowNum++)
        titleRow.createCell(0).setCellValue("Vehicle Diagnostic Report")

        // Vehicle Info
        if (data.vehicleInfo != null) {
            summarySheet.createRow(rowNum++).createCell(0).setCellValue("Vehicle Information")
            summarySheet.createRow(rowNum++).apply {
                createCell(0).setCellValue("VIN:")
                createCell(1).setCellValue(data.vehicleInfo.vin)
            }
            summarySheet.createRow(rowNum++).apply {
                createCell(0).setCellValue("Make:")
                createCell(1).setCellValue(data.vehicleInfo.make)
            }
            summarySheet.createRow(rowNum++).apply {
                createCell(0).setCellValue("Model:")
                createCell(1).setCellValue(data.vehicleInfo.model)
            }
            summarySheet.createRow(rowNum++).apply {
                createCell(0).setCellValue("Year:")
                createCell(1).setCellValue(data.vehicleInfo.year.toString())
            }
        }

        // DTCs Sheet
        if (data.dtcCodes.isNotEmpty()) {
            val dtcSheet = workbook.createSheet("Fault Codes")
            var dtcRow = 0

            // Headers
            val headerRow = dtcSheet.createRow(dtcRow++)
            headerRow.createCell(0).setCellValue("Code")
            headerRow.createCell(1).setCellValue("Description")
            headerRow.createCell(2).setCellValue("Module")

            // Data
            data.dtcCodes.forEach { dtc ->
                val row = dtcSheet.createRow(dtcRow++)
                row.createCell(0).setCellValue(dtc.code)
                row.createCell(1).setCellValue(dtc.description)
                row.createCell(2).setCellValue(dtc.module)
            }

            // Auto-size columns
            for (i in 0..2) {
                dtcSheet.autoSizeColumn(i)
            }
        }

        // Live Data Sheet
        if (!data.liveDataSnapshot.isNullOrEmpty()) {
            val liveDataSheet = workbook.createSheet("Live Data")
            var liveDataRow = 0

            // Headers
            val headerRow = liveDataSheet.createRow(liveDataRow++)
            headerRow.createCell(0).setCellValue("Parameter")
            headerRow.createCell(1).setCellValue("Value")
            headerRow.createCell(2).setCellValue("Unit")

            // Data
            data.liveDataSnapshot.forEach { param ->
                val row = liveDataSheet.createRow(liveDataRow++)
                row.createCell(0).setCellValue(param.name)
                row.createCell(1).setCellValue(param.value)
                row.createCell(2).setCellValue(param.unit)
            }

            // Auto-size columns
            for (i in 0..2) {
                liveDataSheet.autoSizeColumn(i)
            }
        }

        // Write to file
        val file = File(fileName)
        FileOutputStream(file).use { fos ->
            workbook.write(fos)
        }
        workbook.close()

        return file
    }
}

class TextReportGenerator : ReportGenerator {
    override fun generateReport(data: DiagnosticReportData, fileName: String): File {
        val file = File(fileName)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        file.bufferedWriter().use { writer ->
            // Header
            writer.write("=".repeat(80))
            writer.newLine()
            writer.write("VEHICLE DIAGNOSTIC REPORT")
            writer.newLine()
            writer.write("Generated: ${dateFormat.format(data.scanDate)}")
            writer.newLine()
            writer.write("=".repeat(80))
            writer.newLine()
            writer.newLine()

            // Vehicle Information
            if (data.vehicleInfo != null) {
                writer.write("VEHICLE INFORMATION")
                writer.newLine()
                writer.write("-".repeat(40))
                writer.newLine()
                writer.write("VIN: ${data.vehicleInfo.vin}")
                writer.newLine()
                writer.write("Make: ${data.vehicleInfo.make}")
                writer.newLine()
                writer.write("Model: ${data.vehicleInfo.model}")
                writer.newLine()
                writer.write("Year: ${data.vehicleInfo.year}")
                writer.newLine()
                writer.newLine()
            }

            // Diagnostic Summary
            writer.write("DIAGNOSTIC SUMMARY")
            writer.newLine()
            writer.write("-".repeat(40))
            writer.newLine()
            writer.write("Total Fault Codes: ${data.dtcCodes.size}")
            writer.newLine()
            writer.write("Scan Date: ${dateFormat.format(data.scanDate)}")
            writer.newLine()
            writer.newLine()

            // Fault Codes
            if (data.dtcCodes.isNotEmpty()) {
                writer.write("FAULT CODES")
                writer.newLine()
                writer.write("-".repeat(40))
                writer.newLine()

                data.dtcCodes.forEach { dtc ->
                    writer.write("Code: ${dtc.code}")
                    writer.newLine()
                    writer.write("Description: ${dtc.description}")
                    writer.newLine()
                    writer.write("Module: ${dtc.module}")
                    writer.newLine()
                    writer.newLine()
                }
            }

            // Live Data
            if (!data.liveDataSnapshot.isNullOrEmpty()) {
                writer.write("LIVE DATA SNAPSHOT")
                writer.newLine()
                writer.write("-".repeat(40))
                writer.newLine()

                data.liveDataSnapshot.forEach { param ->
                    writer.write("${param.name}: ${param.value} ${param.unit}")
                    writer.newLine()
                }
                writer.newLine()
            }

            // Shop Information
            if (data.shopName != null) {
                writer.write("SHOP INFORMATION")
                writer.newLine()
                writer.write("-".repeat(40))
                writer.newLine()
                writer.write("Shop: ${data.shopName}")
                writer.newLine()
                data.shopAddress?.let { writer.write("Address: $it"); writer.newLine() }
                data.shopPhone?.let { writer.write("Phone: $it"); writer.newLine() }
                writer.newLine()
            }

            // Notes
            if (!data.notes.isNullOrEmpty()) {
                writer.write("NOTES")
                writer.newLine()
                writer.write("-".repeat(40))
                writer.newLine()
                writer.write(data.notes)
                writer.newLine()
                writer.newLine()
            }

            // Footer
            writer.write("=".repeat(80))
            writer.newLine()
            writer.write("Report generated by SpaceTec Diagnostic System")
            writer.newLine()
            writer.write("Technician: ${data.technicianName}")
            writer.newLine()
        }

        return file
    }
}

class JsonReportGenerator : ReportGenerator {
    override fun generateReport(data: DiagnosticReportData, fileName: String): File {
        val gson = GsonBuilder()
            .setPrettyPrinting()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .create()

        val file = File(fileName)
        file.bufferedWriter().use { writer ->
            val jsonData = mapOf(
                "reportType" to "Vehicle Diagnostic Report",
                "version" to "1.0",
                "scanDate" to data.scanDate,
                "technician" to data.technicianName,
                "vehicleInfo" to if (data.vehicleInfo != null) {
                    mapOf(
                        "vin" to data.vehicleInfo.vin,
                        "make" to data.vehicleInfo.make,
                        "model" to data.vehicleInfo.model,
                        "year" to data.vehicleInfo.year
                    )
                } else {
                    null
                },
                "shopInfo" to if (data.shopName != null) {
                    mapOf(
                        "name" to data.shopName,
                        "address" to data.shopAddress,
                        "phone" to data.shopPhone
                    )
                } else {
                    null
                },
                "diagnosticSummary" to mapOf(
                    "totalDTCs" to data.dtcCodes.size
                ),
                "dtcs" to data.dtcCodes.map { dtc ->
                    mapOf(
                        "code" to dtc.code,
                        "description" to dtc.description,
                        "module" to dtc.module
                    )
                },
                "liveDataSnapshot" to data.liveDataSnapshot?.map { param ->
                    mapOf(
                        "name" to param.name,
                        "value" to param.value,
                        "unit" to param.unit
                    )
                },
                "notes" to data.notes
            )

            gson.toJson(jsonData, writer)
        }

        return file
    }
}
