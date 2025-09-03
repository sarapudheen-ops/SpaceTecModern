package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "dtc_codes",
    foreignKeys = [
        ForeignKey(
            entity = DiagnosticSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DtcEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val code: String,
    val description: String,
    val status: String, // ACTIVE, PENDING, STORED, PERMANENT
    val system: String, // ENGINE, TRANSMISSION, ABS, AIRBAG, etc.
    val severity: String, // CRITICAL, WARNING, INFO
    val freezeFrameData: String? = null,
    val possibleCauses: String? = null,
    val suggestedActions: String? = null,
    val detectedAt: Date = Date()
)
