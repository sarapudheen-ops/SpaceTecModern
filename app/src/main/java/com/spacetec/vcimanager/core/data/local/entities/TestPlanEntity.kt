package com.spacetec.vcimanager.core.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "test_plans")
data class TestPlanEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
    val vehicleId: String?,
    val systemCategory: String, // Engine, Transmission, ABS, etc.
    val testSteps: String, // JSON string of test steps
    val requiredTools: String?, // JSON string of required tools
    val estimatedDuration: Int?, // in minutes
    val isCustom: Boolean,
    val createdBy: String,
    val createdAt: Date,
    val updatedAt: Date,
    val syncedAt: Date?
)
