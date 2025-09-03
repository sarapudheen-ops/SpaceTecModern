package com.spacetec.vcimanager.core.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "diagnostic_sessions")
data class DiagnosticSessionEntity(
    @PrimaryKey
    val id: String,
    val vehicleId: String,
    val userId: String,
    val sessionType: String, // SCAN, LIVE_DATA, ACTUATOR_TEST, etc.
    val startTime: Date,
    val endTime: Date?,
    val status: String, // IN_PROGRESS, COMPLETED, FAILED
    val dtcCount: Int?,
    val results: String?, // JSON string of diagnostic results
    val notes: String?,
    val createdAt: Date,
    val syncedAt: Date?
)
