package com.spacetec.diagnostic.reports.generators

import android.content.Context
import com.itextpdf.text.*
import com.itextpdf.text.pdf.*
import com.spacetec.diagnostic.reports.models.*
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class PDFReportGenerator @Inject constructor(
    private val context: Context
) {

    private val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    fun generateReport(
        report: DiagnosticReport,
        template: ReportTemplate,
        outputPath: String
    ): Boolean {
        try {
            val document = Document(PageSize.A4, 36f, 36f, 54f, 54f)
            val writer = PdfWriter.getInstance(document, FileOutputStream(outputPath))

            // Set up document properties
            document.addTitle("Diagnostic Report - ${report.vehicleInfo.make} ${report.vehicleInfo.model}")
            document.addAuthor(report.technician.name)
            document.addSubject("Vehicle Diagnostic Report")
            document.addCreator("SpaceTec Diagnostic System")

            // Add header and footer
            val headerFooter = HeaderFooterPageEvent(template.headerConfig, template.footerConfig, report.shopInfo)
            writer.pageEvent = headerFooter

            document.open()

            // Generate report sections based on template
            template.sections.sortedBy { it.order }.forEach { section ->
                if (section.isVisible) {
                    generateSection(document, section, report, template.styling)
                }
            }

            document.close()
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    private fun generateSection(
        document: Document,
        section: ReportSection,
        report: DiagnosticReport,
        styling: ReportStyling
    ) {
        when (section.type) {
            SectionType.VEHICLE_INFO -> generateVehicleInfoSection(document, report.vehicleInfo, styling)
            SectionType.DIAGNOSTIC_SESSION -> generateDiagnosticSessionSection(
                document,
                report.diagnosticSession,
                styling
            )
            SectionType.TEST_RESULTS -> generateTestResultsSection(document, report.testResults, styling)
            SectionType.DTC_RESULTS -> generateDTCResultsSection(document, report.dtcResults, styling)
            SectionType.RECOMMENDATIONS -> generateRecommendationsSection(document, report.recommendations, styling)
            SectionType.FREEZE_FRAME_DATA -> generateFreezeFrameSection(document, report.dtcResults, styling)
            SectionType.TECHNICIAN_NOTES -> generateTechnicianNotesSection(document, report.technician, styling)
            SectionType.SIGNATURE -> generateSignatureSection(document, report.technician, styling)
            else -> { /* Handle other section types */ }
        }
    }

    private fun generateVehicleInfoSection(document: Document, vehicleInfo: VehicleInfo, styling: ReportStyling) {
        val sectionTitle = createSectionTitle("Vehicle Information", styling)
        document.add(sectionTitle)

        val table = PdfPTable(2)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(1f, 2f))

        addTableRow(table, "VIN:", vehicleInfo.vin, styling)
        addTableRow(table, "Make:", vehicleInfo.make, styling)
        addTableRow(table, "Model:", vehicleInfo.model, styling)
        addTableRow(table, "Year:", vehicleInfo.year.toString(), styling)
        addTableRow(table, "Engine:", vehicleInfo.engine, styling)

        vehicleInfo.transmission?.let {
            addTableRow(table, "Transmission:", it, styling)
        }

        vehicleInfo.mileage?.let {
            addTableRow(table, "Mileage:", "$it miles", styling)
        }

        vehicleInfo.licenseNumber?.let {
            addTableRow(table, "License:", it, styling)
        }

        vehicleInfo.ownerName?.let {
            addTableRow(table, "Owner:", it, styling)
        }

        vehicleInfo.ownerPhone?.let {
            addTableRow(table, "Phone:", it, styling)
        }

        document.add(table)
        document.add(Paragraph(" "))
    }

    private fun generateDiagnosticSessionSection(document: Document, session: DiagnosticSession, styling: ReportStyling) {
        val sectionTitle = createSectionTitle("Diagnostic Session", styling)
        document.add(sectionTitle)

        val table = PdfPTable(2)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(1f, 2f))

        addTableRow(table, "Session ID:", session.sessionId, styling)
        addTableRow(table, "Start Time:", dateFormat.format(session.startTime), styling)
        addTableRow(table, "End Time:", dateFormat.format(session.endTime), styling)
        addTableRow(table, "Duration:", formatDuration(session.duration), styling)
        addTableRow(table, "Session Type:", session.sessionType, styling)
        addTableRow(table, "Protocol:", session.protocol, styling)

        session.scannerModel?.let {
            addTableRow(table, "Scanner Model:", it, styling)
        }

        session.softwareVersion?.let {
            addTableRow(table, "Software Version:", it, styling)
        }

        document.add(table)
        document.add(Paragraph(" "))
    }

    private fun generateTestResultsSection(document: Document, testResults: List<TestResult>, styling: ReportStyling) {
        if (testResults.isEmpty()) return

        val sectionTitle = createSectionTitle("Test Results", styling)
        document.add(sectionTitle)

        val table = PdfPTable(5)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(2f, 1.5f, 1f, 1f, 1f))

        // Add header
        addTableHeader(table, arrayOf("Test Name", "Module", "Result", "Value", "Status"), styling)

        testResults.forEach { test ->
            val resultCell = PdfPCell(Phrase(test.result, createFont(styling.fontSize)))
            resultCell.backgroundColor = getResultColor(test.result)

            val statusCell = PdfPCell(Phrase(test.severity, createFont(styling.fontSize)))
            statusCell.backgroundColor = getSeverityColor(test.severity)

            table.addCell(PdfPCell(Phrase(test.testName, createFont(styling.fontSize))))
            table.addCell(PdfPCell(Phrase(test.module, createFont(styling.fontSize))))
            table.addCell(resultCell)
            table.addCell(PdfPCell(Phrase(test.value ?: "N/A", createFont(styling.fontSize))))
            table.addCell(statusCell)
        }

        document.add(table)
        document.add(Paragraph(" "))
    }

    private fun generateDTCResultsSection(document: Document, dtcResults: List<DTCResult>, styling: ReportStyling) {
        if (dtcResults.isEmpty()) return

        val sectionTitle = createSectionTitle("Diagnostic Trouble Codes", styling)
        document.add(sectionTitle)

        val table = PdfPTable(5)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(1f, 2f, 1f, 1f, 1f))

        // Add header
        addTableHeader(table, arrayOf("Code", "Description", "Module", "Status", "Critical"), styling)

        dtcResults.forEach { dtc ->
            val statusCell = PdfPCell(Phrase(dtc.status, createFont(styling.fontSize)))
            statusCell.backgroundColor = getDTCStatusColor(dtc.status)

            val criticalCell = PdfPCell(Phrase(if (dtc.isCritical) "Yes" else "No", createFont(styling.fontSize)))
            criticalCell.backgroundColor = if (dtc.isCritical) BaseColor.RED else BaseColor.WHITE

            table.addCell(PdfPCell(Phrase(dtc.code, createFont(styling.fontSize))))
            table.addCell(PdfPCell(Phrase(dtc.description, createFont(styling.fontSize))))
            table.addCell(PdfPCell(Phrase(dtc.module, createFont(styling.fontSize))))
            table.addCell(statusCell)
            table.addCell(criticalCell)
        }

        document.add(table)
        document.add(Paragraph(" "))
    }

    private fun generateRecommendationsSection(
        document: Document,
        recommendations: List<Recommendation>,
        styling: ReportStyling
    ) {
        if (recommendations.isEmpty()) return

        val sectionTitle = createSectionTitle("Recommendations", styling)
        document.add(sectionTitle)

        recommendations.forEach { recommendation ->
            val priorityColor = when (recommendation.priority) {
                "HIGH" -> BaseColor.RED
                "MEDIUM" -> BaseColor.ORANGE
                "LOW" -> BaseColor.GREEN
                else -> BaseColor.GRAY
            }

            val priorityParagraph = Paragraph()
            priorityParagraph.add(
                Chunk("Priority: ${recommendation.priority}", createFont(styling.fontSize, priorityColor))
            )
            priorityParagraph.add(Chunk(" | Category: ${recommendation.category}", createFont(styling.fontSize)))

            document.add(priorityParagraph)
            document.add(Paragraph(recommendation.description, createFont(styling.fontSize)))

            recommendation.estimatedCost?.let { cost ->
                document.add(Paragraph("Estimated Cost: $${String.format("%.2f", cost)}", createFont(styling.fontSize)))
            }

            document.add(Paragraph(" "))
        }
    }

    private fun generateFreezeFrameSection(document: Document, dtcResults: List<DTCResult>, styling: ReportStyling) {
        val dtcsWithFreezeFrame = dtcResults.filter { it.freezeFrameData != null && it.freezeFrameData.isNotEmpty() }
        if (dtcsWithFreezeFrame.isEmpty()) return

        val sectionTitle = createSectionTitle("Freeze Frame Data", styling)
        document.add(sectionTitle)

        dtcsWithFreezeFrame.forEach { dtc ->
            val dtcTitle = Paragraph("DTC: ${dtc.code}", createFont(styling.fontSize + 2, BaseColor.DARK_GRAY))
            document.add(dtcTitle)

            val table = PdfPTable(2)
            table.widthPercentage = 100f
            table.setWidths(floatArrayOf(1f, 1f))

            dtc.freezeFrameData!!.forEach { (key, value) ->
                addTableRow(table, key, value, styling)
            }

            document.add(table)
            document.add(Paragraph(" "))
        }
    }

    private fun generateTechnicianNotesSection(document: Document, technician: TechnicianInfo, styling: ReportStyling) {
        val sectionTitle = createSectionTitle("Technician Information", styling)
        document.add(sectionTitle)

        val table = PdfPTable(2)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(1f, 2f))

        addTableRow(table, "Name:", technician.name, styling)
        technician.certification?.let {
            addTableRow(table, "Certification:", it, styling)
        }
        technician.licenseNumber?.let {
            addTableRow(table, "License:", it, styling)
        }
        technician.email?.let {
            addTableRow(table, "Email:", it, styling)
        }
        technician.phone?.let {
            addTableRow(table, "Phone:", it, styling)
        }

        document.add(table)
        document.add(Paragraph(" "))
    }

    private fun generateSignatureSection(document: Document, technician: TechnicianInfo, styling: ReportStyling) {
        val sectionTitle = createSectionTitle("Signature", styling)
        document.add(sectionTitle)

        val signatureTable = PdfPTable(2)
        signatureTable.widthPercentage = 100f
        signatureTable.setWidths(floatArrayOf(1f, 1f))

        // Technician signature
        val techSignatureCell = PdfPCell()
        techSignatureCell.minimumHeight = 50f
        techSignatureCell.addElement(Paragraph("Technician Signature", createFont(styling.fontSize)))
        techSignatureCell.addElement(Paragraph(" "))
        techSignatureCell.addElement(Paragraph("_________________________", createFont(styling.fontSize)))
        techSignatureCell.addElement(Paragraph(technician.name, createFont(styling.fontSize - 2)))
        techSignatureCell.addElement(
            Paragraph("Date: ${shortDateFormat.format(Date())}", createFont(styling.fontSize - 2))
        )

        // Customer signature
        val customerSignatureCell = PdfPCell()
        customerSignatureCell.minimumHeight = 50f
        customerSignatureCell.addElement(Paragraph("Customer Signature", createFont(styling.fontSize)))
        customerSignatureCell.addElement(Paragraph(" "))
        customerSignatureCell.addElement(Paragraph("_________________________", createFont(styling.fontSize)))
        customerSignatureCell.addElement(
            Paragraph("Date: ${shortDateFormat.format(Date())}", createFont(styling.fontSize - 2))
        )

        signatureTable.addCell(techSignatureCell)
        signatureTable.addCell(customerSignatureCell)

        document.add(signatureTable)
    }

    // Helper methods
    private fun createSectionTitle(title: String, styling: ReportStyling): Paragraph {
        val font = createFont(styling.fontSize + 4, BaseColor.DARK_GRAY)
        font.style = Font.BOLD
        val paragraph = Paragraph(title, font)
        paragraph.spacingBefore = 10f
        paragraph.spacingAfter = 10f
        return paragraph
    }

    private fun createFont(size: Int, color: BaseColor = BaseColor.BLACK): Font {
        return Font(Font.FontFamily.HELVETICA, size.toFloat(), Font.NORMAL, color)
    }

    private fun addTableRow(table: PdfPTable, label: String, value: String, styling: ReportStyling) {
        val labelCell = PdfPCell(Phrase(label, createFont(styling.fontSize, BaseColor.DARK_GRAY)))
        labelCell.backgroundColor = BaseColor.LIGHT_GRAY
        table.addCell(labelCell)
        table.addCell(PdfPCell(Phrase(value, createFont(styling.fontSize))))
    }

    private fun addTableHeader(table: PdfPTable, headers: Array<String>, styling: ReportStyling) {
        headers.forEach { header ->
            val cell = PdfPCell(Phrase(header, createFont(styling.fontSize, BaseColor.WHITE)))
            cell.backgroundColor = BaseColor.DARK_GRAY
            table.addCell(cell)
        }
    }

    private fun getResultColor(result: String): BaseColor {
        return when (result.uppercase()) {
            "PASS" -> BaseColor.GREEN
            "FAIL" -> BaseColor.RED
            "INCOMPLETE" -> BaseColor.ORANGE
            else -> BaseColor.WHITE
        }
    }

    private fun getSeverityColor(severity: String): BaseColor {
        return when (severity.uppercase()) {
            "CRITICAL" -> BaseColor.RED
            "ERROR" -> BaseColor.ORANGE
            "WARNING" -> BaseColor.YELLOW
            else -> BaseColor.WHITE
        }
    }

    private fun getDTCStatusColor(status: String): BaseColor {
        return when (status.uppercase()) {
            "ACTIVE" -> BaseColor.RED
            "PENDING" -> BaseColor.ORANGE
            "PERMANENT" -> BaseColor.MAGENTA
            "CLEARED" -> BaseColor.GREEN
            else -> BaseColor.WHITE
        }
    }

    private fun formatDuration(duration: Long): String {
        val minutes = duration / 60000
        val seconds = (duration % 60000) / 1000
        return "${minutes}m ${seconds}s"
    }
}

// Header and Footer Page Event
class HeaderFooterPageEvent(
    private val headerConfig: HeaderConfig,
    private val footerConfig: FooterConfig,
    private val shopInfo: ShopInfo
) : PdfPageEventHelper() {

    override fun onEndPage(writer: PdfWriter, document: Document) {
        val cb = writer.directContent

        // Header
        if (headerConfig.showShopInfo) {
            val headerTable = PdfPTable(2)
            headerTable.totalWidth = document.pageSize.width - document.leftMargin() - document.rightMargin()
            headerTable.setWidths(floatArrayOf(1f, 1f))

            val shopInfoCell = PdfPCell()
            shopInfoCell.border = Rectangle.NO_BORDER
            shopInfoCell.addElement(Paragraph(shopInfo.name, Font(Font.FontFamily.HELVETICA, 14f, Font.BOLD)))
            shopInfoCell.addElement(Paragraph(shopInfo.address, Font(Font.FontFamily.HELVETICA, 10f)))
            shopInfoCell.addElement(Paragraph(shopInfo.phone, Font(Font.FontFamily.HELVETICA, 10f)))

            val dateCell = PdfPCell()
            dateCell.border = Rectangle.NO_BORDER
            dateCell.horizontalAlignment = Element.ALIGN_RIGHT
            if (headerConfig.showDate) {
                dateCell.addElement(
                    Paragraph(
                        "Report Date: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())}",
                        Font(Font.FontFamily.HELVETICA, 10f)
                    )
                )
            }
            if (headerConfig.showPageNumbers) {
                dateCell.addElement(Paragraph("Page ${writer.pageNumber}", Font(Font.FontFamily.HELVETICA, 10f)))
            }

            headerTable.addCell(shopInfoCell)
            headerTable.addCell(dateCell)

            headerTable.writeSelectedRows(0, -1, document.leftMargin(), document.pageSize.height - 36, cb)
        }

        // Footer
        if (footerConfig.showDisclaimer) {
            val footerY = document.bottomMargin() - 20
            val disclaimerText = "This report is confidential and intended for the vehicle owner and authorized personnel only."

            cb.beginText()
            cb.setFontAndSize(BaseFont.createFont(), 8f)
            cb.showTextAligned(
                Element.ALIGN_CENTER,
                disclaimerText,
                document.pageSize.width / 2,
                footerY,
                0f
            )
            cb.endText()
        }
    }
}
