package com.spacetec.vcimanager.core.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey
    val id: String,
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engineType: String?,
    val fuelType: String?,
    val transmissionType: String?,
    val mileage: Int?,
    val lastServiceDate: Date?,
    val nextServiceDate: Date?,
    val isActive: Boolean,
    val userId: String,
    val createdAt: Date,
    val updatedAt: Date,
    val syncedAt: Date?,
    @ColumnInfo(name = "lastConnectedAt")
    val lastConnectedAt: Long? = null
)
