package com.spacetec.diagnostic.reports.generators

import android.content.Context
import com.spacetec.diagnostic.reports.models.ReportFormat

object ReportGeneratorFactory {

    fun getGenerator(format: ReportFormat, context: Context? = null): ReportGenerator {
        return when (format) {
            ReportFormat.PDF -> PDFReportGeneratorImpl(context)
            ReportFormat.EXCEL -> ExcelReportGenerator()
            ReportFormat.TEXT -> TextReportGenerator()
            ReportFormat.JSON -> JsonReportGenerator()
        }
    }
}
