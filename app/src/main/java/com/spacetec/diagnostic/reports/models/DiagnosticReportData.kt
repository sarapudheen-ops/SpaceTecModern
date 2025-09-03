package com.spacetec.diagnostic.reports.models

import com.spacetec.diagnostic.models.LiveDataItem
import java.util.Date

data class DiagnosticReportData(
    val vehicleInfo: com.spacetec.diagnostic.reports.models.VehicleInfo?,
    val dtcCodes: List<com.spacetec.diagnostic.models.DTCResult>,
    val liveDataSnapshot: List<LiveDataItem>?,
    val scanDate: Date,
    val technicianName: String,
    val shopName: String? = null,
    val shopAddress: String? = null,
    val shopPhone: String? = null,
    val notes: String? = null
)
