package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "dtc_history",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vin"],
            childColumns = ["vehicleVin"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DiagnosticHistoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["diagnosticHistoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vehicleVin"]),
        Index(value = ["diagnosticHistoryId"]),
        Index(value = ["dtcCode"]),
        Index(value = ["timestamp"])
    ]
)
data class DTCHistoryEntity(
    @PrimaryKey
    val id: String,
    val vehicleVin: String,
    val diagnosticHistoryId: String,
    val dtcCode: String,
    val description: String,
    val status: String, // ACTIVE, PENDING, PERMANENT, CLEARED, HISTORY
    val module: String,
    val moduleAddress: String,
    val freezeFrameData: String? = null, // JSON string of freeze frame data
    val occurrenceCount: Int = 1,
    val firstOccurrence: Date = Date(),
    val lastOccurrence: Date = Date(),
    val isCritical: Boolean = false,
    val isEmissionRelated: Boolean = false,
    val repairProcedure: String? = null,
    val estimatedCost: Double? = null,
    val timestamp: Date = Date(),
    val createdAt: Date = Date()
)
