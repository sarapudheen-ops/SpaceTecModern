package com.spacetec.diagnostic.reports.generators

import com.spacetec.diagnostic.reports.models.DiagnosticReportData
import java.io.File

interface ReportGenerator {
    fun generateReport(data: DiagnosticReportData, fileName: String): File
}
