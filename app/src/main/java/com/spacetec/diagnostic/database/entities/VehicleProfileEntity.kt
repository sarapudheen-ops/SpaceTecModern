package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "vehicle_profiles",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vin"],
            childColumns = ["vehicleVin"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleVin"])]
)
data class VehicleProfileEntity(
    @PrimaryKey
    val id: String,
    val vehicleVin: String,
    val profileName: String,
    val ecuConfiguration: String, // JSON string of ECU configuration
    val supportedProtocols: String, // JSON array of supported protocols
    val pinConfiguration: String? = null, // JSON string of pin configuration
    val diagnosticCapabilities: String? = null, // JSON string of diagnostic capabilities
    val communicationSettings: String? = null, // JSON string of communication settings
    val customParameters: String? = null, // JSON string of custom parameters
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)
