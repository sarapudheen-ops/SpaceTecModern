package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "diagnostic_sessions",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vin"],
            childColumns = ["vehicleVin"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DiagnosticSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleVin: String,
    val sessionType: String, // QUICK_SCAN, FULL_SCAN, SPECIFIC_SYSTEM
    val startTime: Date,
    val endTime: Date? = null,
    val status: String, // IN_PROGRESS, COMPLETED, FAILED
    val technician: String? = null,
    val notes: String? = null,
    val createdAt: Date = Date()
)
