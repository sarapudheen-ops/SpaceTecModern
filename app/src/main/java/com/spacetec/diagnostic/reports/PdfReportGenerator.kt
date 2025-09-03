package com.spacetec.diagnostic.reports

import android.content.Context
import com.itextpdf.text.Document
import com.itextpdf.text.DocumentException
import com.itextpdf.text.Element
import com.itextpdf.text.Font
import com.itextpdf.text.Paragraph
import com.itextpdf.text.pdf.PdfWriter
import com.spacetec.diagnostic.database.entities.DiagnosticReportEntity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class PdfReportGenerator(private val context: Context) {

    private val titleFont = Font(Font.FontFamily.TIMES_ROMAN, 18f, Font.BOLD)
    private val subFont = Font(Font.FontFamily.TIMES_ROMAN, 16f, Font.BOLD)
    private val smallBold = Font(Font.FontFamily.TIMES_ROMAN, 12f, Font.BOLD)
    private val normalFont = Font(Font.FontFamily.TIMES_ROMAN, 12f, Font.NORMAL)

    fun generatePdf(report: DiagnosticReportEntity, outputDir: File): File? {
        val pdfFile = File(outputDir, "Diagnostic_Report_${report.timestamp.time}.pdf")

        try {
            val document = Document()
            PdfWriter.getInstance(document, FileOutputStream(pdfFile))
            document.open()
            addTitlePage(document, report)
            document.close()
            return pdfFile
        } catch (e: DocumentException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return null
    }

    @Throws(DocumentException::class)
    private fun addTitlePage(document: Document, report: DiagnosticReportEntity) {
        val title = Paragraph("Diagnostic Report", titleFont).apply {
            alignment = Element.ALIGN_CENTER
        }
        addEmptyLine(title, 2)
        document.add(title)

        val subTitle = Paragraph("Vehicle VIN: ${report.vin}", subFont)
        addEmptyLine(subTitle, 1)
        document.add(subTitle)

        document.add(Paragraph("Technician: ${report.technicianName ?: "N/A"}", normalFont))
        document.add(Paragraph("Date: ${report.timestamp}", normalFont))

        val emptyPara = Paragraph()
        addEmptyLine(emptyPara, 2)
        document.add(emptyPara)

        document.add(Paragraph("DTC Count: ${report.dtcCount}", smallBold))
        document.add(Paragraph("DTC Codes: ${report.dtcCodes.joinToString(", ")}", normalFont))

        val emptyPara2 = Paragraph()
        addEmptyLine(emptyPara2, 1)
        document.add(emptyPara2)
        document.add(Paragraph("Notes:", smallBold))
        document.add(Paragraph(report.notes ?: "No additional notes.", normalFont))

        document.newPage()
    }

    private fun addEmptyLine(paragraph: Paragraph, number: Int) {
        for (i in 0 until number) {
            paragraph.add(Paragraph(" "))
        }
    }
}
