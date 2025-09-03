package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "diagnostic_history",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vin"],
            childColumns = ["vehicleVin"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleVin"]), Index(value = ["timestamp"])]
)
data class DiagnosticHistoryEntity(
    @PrimaryKey
    val id: String,
    val vehicleVin: String,
    val sessionType: String, // DIAGNOSTIC, MAINTENANCE, INSPECTION, etc.
    val technician: String? = null,
    val mileage: Int? = null,
    val summary: String? = null,
    val dtcCount: Int = 0,
    val activeErrorsCount: Int = 0,
    val pendingErrorsCount: Int = 0,
    val historyErrorsCount: Int = 0,
    val testsPerformed: String? = null, // JSON string of performed tests
    val recommendations: String? = null, // JSON string of recommendations
    val severity: String = "INFO", // INFO, WARNING, ERROR, CRITICAL
    val duration: Long = 0L, // Duration in milliseconds
    val timestamp: Date = Date(),
    val createdAt: Date = Date()
)
