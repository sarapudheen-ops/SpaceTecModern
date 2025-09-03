package com.spacetec.diagnostic.database.entities

import androidx.room.*
import java.util.Date

@Entity(
    tableName = "diagnostic_reports",
    indices = [
        Index(value = ["vin"]),
        Index(value = ["vehicleId"]),
        Index(value = ["timestamp"])
    ]
)
@TypeConverters(com.spacetec.diagnostic.database.converters.DatabaseConverters::class)
data class DiagnosticReportEntity(
    @PrimaryKey
    val reportId: String,

    @ColumnInfo(name = "vin")
    val vin: String,

    @ColumnInfo(name = "vehicleId")
    val vehicleId: String?,

    @ColumnInfo(name = "timestamp")
    val timestamp: Date,

    @ColumnInfo(name = "technician_id")
    val technicianId: String?,

    @ColumnInfo(name = "technician_name")
    val technicianName: String?,

    @ColumnInfo(name = "scan_type")
    val scanType: String, // QUICK, FULL, SYSTEM_SPECIFIC

    @ColumnInfo(name = "dtc_count")
    val dtcCount: Int,

    @ColumnInfo(name = "dtc_codes")
    val dtcCodes: List<String>,

    @ColumnInfo(name = "ecu_data")
    val ecuData: String, // JSON string of ECU data

    @ColumnInfo(name = "live_data")
    val liveData: String?, // JSON string of live data snapshots

    @ColumnInfo(name = "freeze_frame_data")
    val freezeFrameData: String?, // JSON string of freeze frame data

    @ColumnInfo(name = "recommendations")
    val recommendations: List<String>,

    @ColumnInfo(name = "notes")
    val notes: String?,

    @ColumnInfo(name = "shop_id")
    val shopId: String?,

    @ColumnInfo(name = "customer_id")
    val customerId: String?,

    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,

    @ColumnInfo(name = "sync_timestamp")
    val syncTimestamp: Date? = null,

    @ColumnInfo(name = "report_status")
    val reportStatus: String = "DRAFT", // DRAFT, COMPLETED, SENT

    @ColumnInfo(name = "pdf_path")
    val pdfPath: String? = null
)
