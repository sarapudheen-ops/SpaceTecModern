package com.spacetec.diagnostic.reports.templates

import android.content.Context
import com.spacetec.diagnostic.reports.models.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportTemplateManager @Inject constructor(
    private val context: Context
) {

    fun getDefaultTemplate(): ReportTemplate {
        return ReportTemplate(
            id = "default",
            name = "Standard Diagnostic Report",
            description = "Default template for diagnostic reports",
            sections = listOf(
                ReportSection("vehicle_info", "Vehicle Information", SectionType.VEHICLE_INFO, true, 1),
                ReportSection("diagnostic_session", "Diagnostic Session", SectionType.DIAGNOSTIC_SESSION, true, 2),
                ReportSection("dtc_results", "Diagnostic Trouble Codes", SectionType.DTC_RESULTS, true, 3),
                ReportSection("test_results", "Test Results", SectionType.TEST_RESULTS, true, 4),
                ReportSection("freeze_frame", "Freeze Frame Data", SectionType.FREEZE_FRAME_DATA, true, 5),
                ReportSection("recommendations", "Recommendations", SectionType.RECOMMENDATIONS, true, 6),
                ReportSection("technician_notes", "Technician Information", SectionType.TECHNICIAN_NOTES, true, 7),
                ReportSection("signature", "Signature", SectionType.SIGNATURE, true, 8)
            ),
            headerConfig = HeaderConfig(
                showLogo = true,
                showShopInfo = true,
                showDate = true,
                showPageNumbers = true
            ),
            footerConfig = FooterConfig(
                showDisclaimer = true,
                showContactInfo = true,
                showCertification = true
            ),
            styling = ReportStyling()
        )
    }

    fun getBasicTemplate(): ReportTemplate {
        return ReportTemplate(
            id = "basic",
            name = "Basic Diagnostic Report",
            description = "Simplified template for basic diagnostic reports",
            sections = listOf(
                ReportSection("vehicle_info", "Vehicle Information", SectionType.VEHICLE_INFO, true, 1),
                ReportSection("dtc_results", "Diagnostic Trouble Codes", SectionType.DTC_RESULTS, true, 2),
                ReportSection("recommendations", "Recommendations", SectionType.RECOMMENDATIONS, true, 3),
                ReportSection("signature", "Signature", SectionType.SIGNATURE, true, 4)
            ),
            headerConfig = HeaderConfig(
                showLogo = true,
                showShopInfo = true,
                showDate = true,
                showPageNumbers = false
            ),
            footerConfig = FooterConfig(
                showDisclaimer = false,
                showContactInfo = true,
                showCertification = false
            ),
            styling = ReportStyling(compactMode = true)
        )
    }

    fun getDetailedTemplate(): ReportTemplate {
        return ReportTemplate(
            id = "detailed",
            name = "Detailed Diagnostic Report",
            description = "Comprehensive template with all available sections",
            sections = listOf(
                ReportSection("vehicle_info", "Vehicle Information", SectionType.VEHICLE_INFO, true, 1),
                ReportSection("diagnostic_session", "Diagnostic Session", SectionType.DIAGNOSTIC_SESSION, true, 2),
                ReportSection("dtc_results", "Diagnostic Trouble Codes", SectionType.DTC_RESULTS, true, 3),
                ReportSection("test_results", "Test Results", SectionType.TEST_RESULTS, true, 4),
                ReportSection("freeze_frame", "Freeze Frame Data", SectionType.FREEZE_FRAME_DATA, true, 5),
                ReportSection("charts_graphs", "Charts & Graphs", SectionType.CHARTS_GRAPHS, true, 6),
                ReportSection("recommendations", "Recommendations", SectionType.RECOMMENDATIONS, true, 7),
                ReportSection("technician_notes", "Technician Information", SectionType.TECHNICIAN_NOTES, true, 8),
                ReportSection("signature", "Signature", SectionType.SIGNATURE, true, 9)
            ),
            headerConfig = HeaderConfig(
                showLogo = true,
                showShopInfo = true,
                showDate = true,
                showPageNumbers = true,
                customText = "Detailed Vehicle Diagnostic Report"
            ),
            footerConfig = FooterConfig(
                showDisclaimer = true,
                showContactInfo = true,
                showCertification = true,
                customText = "This report contains comprehensive diagnostic information"
            ),
            styling = ReportStyling(
                primaryColor = "#2196F3",
                secondaryColor = "#607D8B",
                accentColor = "#FF9800",
                showGridLines = true,
                compactMode = false
            )
        )
    }

    fun getCustomTemplate(
        templateId: String,
        templateName: String,
        selectedSections: List<SectionType>,
        headerConfig: HeaderConfig,
        footerConfig: FooterConfig,
        styling: ReportStyling
    ): ReportTemplate {
        val sections = selectedSections.mapIndexed { index, sectionType ->
            ReportSection(
                id = sectionType.name.lowercase(),
                title = sectionType.name.replace("_", " ").lowercase()
                    .split(" ")
                    .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } },
                type = sectionType,
                isVisible = true,
                order = index + 1
            )
        }

        return ReportTemplate(
            id = templateId,
            name = templateName,
            description = "Custom template created by user",
            sections = sections,
            headerConfig = headerConfig,
            footerConfig = footerConfig,
            styling = styling
        )
    }

    fun getAllTemplates(): List<ReportTemplate> {
        return listOf(
            getDefaultTemplate(),
            getBasicTemplate(),
            getDetailedTemplate()
        )
    }

    fun getTemplateById(templateId: String): ReportTemplate? {
        return getAllTemplates().find { it.id == templateId }
    }

    fun validateTemplate(template: ReportTemplate): Boolean {
        return template.sections.isNotEmpty() && template.sections.all { it.title.isNotBlank() } &&
            template.name.isNotBlank()
    }

    fun createPreviewContent(template: ReportTemplate): String {
        val sections = template.sections.sortedBy { it.order }
            .filter { it.isVisible }
            .joinToString(", ") { it.title }

        return """
            Template: ${template.name}
            Description: ${template.description}
            Sections: $sections
            Header: ${if (template.headerConfig.showShopInfo) "Shop Info" else ""}${if (template.headerConfig.showDate) ", Date" else ""}${if (template.headerConfig.showPageNumbers) ", Page Numbers" else ""}
            Footer: ${if (template.footerConfig.showDisclaimer) "Disclaimer" else ""}${if (template.footerConfig.showContactInfo) ", Contact Info" else ""}
            Styling: ${template.styling.primaryColor}
        """.trimIndent()
    }
}
