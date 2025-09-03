package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "repair_history",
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
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["vehicleVin"]),
        Index(value = ["diagnosticHistoryId"]),
        Index(value = ["repairDate"])
    ]
)
data class RepairHistoryEntity(
    @PrimaryKey
    val id: String,
    val vehicleVin: String,
    val diagnosticHistoryId: String? = null,
    val repairType: String, // DIAGNOSTIC, MAINTENANCE, REPAIR, WARRANTY, etc.
    val description: String,
    val dtcCodes: String? = null, // JSON array of related DTC codes
    val partsUsed: String? = null, // JSON array of parts used
    val laborHours: Double? = null,
    val partsCost: Double? = null,
    val laborCost: Double? = null,
    val totalCost: Double? = null,
    val technician: String? = null,
    val shopName: String? = null,
    val warranty: String? = null,
    val mileage: Int? = null,
    val notes: String? = null,
    val status: String = "COMPLETED", // PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    val repairDate: Date = Date(),
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)
