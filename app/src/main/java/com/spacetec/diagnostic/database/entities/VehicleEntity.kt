package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "vehicles",
    indices = [Index("vin", unique = true)]
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engine: String,
    val transmission: String? = null,
    val driveType: String? = null,
    val mileage: Int? = null,
    val fuelType: String? = null,
    val color: String? = null,
    val licenseNumber: String? = null,
    val ownerName: String? = null,
    val ownerPhone: String? = null,
    val ownerEmail: String? = null,
    val notes: String? = null,
    val lastDiagnosticDate: Date? = null,
    val isDefault: Boolean = false,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)
