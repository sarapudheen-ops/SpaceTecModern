package com.spacetec.diagnostic.database.models

import com.spacetec.diagnostic.database.entities.*
import java.util.*

/**
 * UI data models for vehicle information
 */

data class VehicleInfo(
    val id: Long = 0,
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val engine: String,
    val transmission: String?,
    val driveType: String?,
    val mileage: Int?,
    val fuelType: String?,
    val color: String?,
    val licenseNumber: String?,
    val ownerName: String?,
    val ownerPhone: String?,
    val ownerEmail: String?,
    val notes: String?,
    val lastDiagnosticDate: Date?,
    val isDefault: Boolean = false,
    val createdAt: Date,
    val updatedAt: Date
) {
    companion object {
        fun fromEntity(entity: VehicleEntity): VehicleInfo {
            return VehicleInfo(
                id = entity.id,
                vin = entity.vin,
                make = entity.make,
                model = entity.model,
                year = entity.year,
                engine = entity.engine,
                transmission = entity.transmission,
                driveType = entity.driveType,
                mileage = entity.mileage,
                fuelType = entity.fuelType,
                color = entity.color,
                licenseNumber = entity.licenseNumber,
                ownerName = entity.ownerName,
                ownerPhone = entity.ownerPhone,
                ownerEmail = entity.ownerEmail,
                notes = entity.notes,
                lastDiagnosticDate = entity.lastDiagnosticDate,
                isDefault = entity.isDefault,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }
    }

    fun toEntity(): VehicleEntity {
        return VehicleEntity(
            id = id,
            vin = vin,
            make = make,
            model = model,
            year = year,
            engine = engine,
            transmission = transmission,
            driveType = driveType,
            mileage = mileage,
            fuelType = fuelType,
            color = color,
            licenseNumber = licenseNumber,
            ownerName = ownerName,
            ownerPhone = ownerPhone,
            ownerEmail = ownerEmail,
            notes = notes,
            lastDiagnosticDate = lastDiagnosticDate,
            isDefault = isDefault,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    val displayName: String
        get() = "$year $make $model"

    val isRecentlyDiagnosed: Boolean
        get() = lastDiagnosticDate?.let {
            System.currentTimeMillis() - it.time < 7 * 24 * 60 * 60 * 1000 // 7 days
        } ?: false
}

data class DiagnosticSessionInfo(
    val id: String,
    val vehicleVin: String,
    val sessionType: String,
    val technician: String?,
    val mileage: Int?,
    val summary: String?,
    val dtcCount: Int,
    val activeErrorsCount: Int,
    val pendingErrorsCount: Int,
    val historyErrorsCount: Int,
    val testsPerformed: List<String>?,
    val recommendations: List<String>?,
    val severity: String,
    val duration: Long,
    val timestamp: Date,
    val createdAt: Date
) {
    companion object {
        fun fromEntity(entity: DiagnosticHistoryEntity): DiagnosticSessionInfo {
            return DiagnosticSessionInfo(
                id = entity.id,
                vehicleVin = entity.vehicleVin,
                sessionType = entity.sessionType,
                technician = entity.technician,
                mileage = entity.mileage,
                summary = entity.summary,
                dtcCount = entity.dtcCount,
                activeErrorsCount = entity.activeErrorsCount,
                pendingErrorsCount = entity.pendingErrorsCount,
                historyErrorsCount = entity.historyErrorsCount,
                testsPerformed = entity.testsPerformed?.let { parseJsonStringList(it) },
                recommendations = entity.recommendations?.let { parseJsonStringList(it) },
                severity = entity.severity,
                duration = entity.duration,
                timestamp = entity.timestamp,
                createdAt = entity.createdAt
            )
        }

        private fun parseJsonStringList(json: String): List<String>? {
            return try {
                com.google.gson.Gson().fromJson(json, Array<String>::class.java).toList()
            } catch (e: Exception) {
                null
            }
        }
    }

    val durationMinutes: Long
        get() = duration / (1000 * 60)

    val severityColor: String
        get() = when (severity) {
            "CRITICAL" -> "#FF0000"
            "ERROR" -> "#FF6600"
            "WARNING" -> "#FFAA00"
            else -> "#00AA00"
        }

    val hasIssues: Boolean
        get() = activeErrorsCount > 0 || pendingErrorsCount > 0

    val totalErrorCount: Int
        get() = activeErrorsCount + pendingErrorsCount + historyErrorsCount
}

data class DTCInfo(
    val id: String,
    val vehicleVin: String,
    val diagnosticHistoryId: String,
    val dtcCode: String,
    val description: String,
    val status: String,
    val module: String,
    val moduleAddress: String,
    val freezeFrameData: Map<String, Any>?,
    val occurrenceCount: Int,
    val firstOccurrence: Date,
    val lastOccurrence: Date,
    val isCritical: Boolean,
    val isEmissionRelated: Boolean,
    val repairProcedure: String?,
    val estimatedCost: Double?,
    val timestamp: Date,
    val createdAt: Date
) {
    companion object {
        fun fromEntity(entity: DTCHistoryEntity): DTCInfo {
            return DTCInfo(
                id = entity.id,
                vehicleVin = entity.vehicleVin,
                diagnosticHistoryId = entity.diagnosticHistoryId,
                dtcCode = entity.dtcCode,
                description = entity.description,
                status = entity.status,
                module = entity.module,
                moduleAddress = entity.moduleAddress,
                freezeFrameData = entity.freezeFrameData?.let { parseJsonMap(it) },
                occurrenceCount = entity.occurrenceCount,
                firstOccurrence = entity.firstOccurrence,
                lastOccurrence = entity.lastOccurrence,
                isCritical = entity.isCritical,
                isEmissionRelated = entity.isEmissionRelated,
                repairProcedure = entity.repairProcedure,
                estimatedCost = entity.estimatedCost,
                timestamp = entity.timestamp,
                createdAt = entity.createdAt
            )
        }

        private fun parseJsonMap(json: String): Map<String, Any>? {
            return try {
                com.google.gson.Gson().fromJson(json, Map::class.java) as Map<String, Any>
            } catch (e: Exception) {
                null
            }
        }
    }

    val isActive: Boolean
        get() = status == "ACTIVE"

    val isPending: Boolean
        get() = status == "PENDING"

    val isHistorical: Boolean
        get() = status == "HISTORY"

    val statusColor: String
        get() = when (status) {
            "ACTIVE" -> "#FF0000"
            "PENDING" -> "#FFAA00"
            "PERMANENT" -> "#FF6600"
            "CLEARED" -> "#00AA00"
            else -> "#888888"
        }

    val priorityLevel: Int
        get() = when {
            isCritical -> 3
            isEmissionRelated -> 2
            isActive -> 1
            else -> 0
        }

    val daysSinceFirst: Long
        get() = (System.currentTimeMillis() - firstOccurrence.time) / (1000 * 60 * 60 * 24)

    val daysSinceLast: Long
        get() = (System.currentTimeMillis() - lastOccurrence.time) / (1000 * 60 * 60 * 24)
}

data class RepairInfo(
    val id: String,
    val vehicleVin: String,
    val diagnosticHistoryId: String?,
    val repairType: String,
    val description: String,
    val dtcCodes: List<String>?,
    val partsUsed: List<String>?,
    val laborHours: Double?,
    val partsCost: Double?,
    val laborCost: Double?,
    val totalCost: Double?,
    val technician: String?,
    val shopName: String?,
    val warranty: String?,
    val mileage: Int?,
    val notes: String?,
    val status: String,
    val repairDate: Date,
    val createdAt: Date,
    val updatedAt: Date
) {
    companion object {
        fun fromEntity(entity: RepairHistoryEntity): RepairInfo {
            return RepairInfo(
                id = entity.id,
                vehicleVin = entity.vehicleVin,
                diagnosticHistoryId = entity.diagnosticHistoryId,
                repairType = entity.repairType,
                description = entity.description,
                dtcCodes = entity.dtcCodes?.let { parseJsonStringList(it) },
                partsUsed = entity.partsUsed?.let { parseJsonStringList(it) },
                laborHours = entity.laborHours,
                partsCost = entity.partsCost,
                laborCost = entity.laborCost,
                totalCost = entity.totalCost,
                technician = entity.technician,
                shopName = entity.shopName,
                warranty = entity.warranty,
                mileage = entity.mileage,
                notes = entity.notes,
                status = entity.status,
                repairDate = entity.repairDate,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }

        private fun parseJsonStringList(json: String): List<String>? {
            return try {
                com.google.gson.Gson().fromJson(json, Array<String>::class.java).toList()
            } catch (e: Exception) {
                null
            }
        }
    }

    val isCompleted: Boolean
        get() = status == "COMPLETED"

    val isInProgress: Boolean
        get() = status == "IN_PROGRESS"

    val isPending: Boolean
        get() = status == "PENDING"

    val statusColor: String
        get() = when (status) {
            "COMPLETED" -> "#00AA00"
            "IN_PROGRESS" -> "#0066CC"
            "PENDING" -> "#FFAA00"
            "CANCELLED" -> "#888888"
            else -> "#000000"
        }

    val daysSinceRepair: Long
        get() = (System.currentTimeMillis() - repairDate.time) / (1000 * 60 * 60 * 24)

    val hasWarranty: Boolean
        get() = !warranty.isNullOrBlank()

    val formattedCost: String
        get() = totalCost?.let { "$${"%.2f".format(it)}" } ?: "N/A"
}

data class VehicleProfileInfo(
    val id: String,
    val vehicleVin: String,
    val profileName: String,
    val ecuConfiguration: Map<String, Any>?,
    val supportedProtocols: List<String>?,
    val pinConfiguration: Map<String, String>?,
    val diagnosticCapabilities: Map<String, Any>?,
    val communicationSettings: Map<String, String>?,
    val customParameters: Map<String, Any>?,
    val isDefault: Boolean,
    val isActive: Boolean,
    val createdAt: Date,
    val updatedAt: Date
) {
    companion object {
        fun fromEntity(entity: VehicleProfileEntity): VehicleProfileInfo {
            return VehicleProfileInfo(
                id = entity.id,
                vehicleVin = entity.vehicleVin,
                profileName = entity.profileName,
                ecuConfiguration = entity.ecuConfiguration?.let { parseJsonMap(it) },
                supportedProtocols = entity.supportedProtocols?.let { parseJsonStringList(it) },
                pinConfiguration = entity.pinConfiguration?.let { parseJsonStringMap(it) },
                diagnosticCapabilities = entity.diagnosticCapabilities?.let { parseJsonMap(it) },
                communicationSettings = entity.communicationSettings?.let { parseJsonStringMap(it) },
                customParameters = entity.customParameters?.let { parseJsonMap(it) },
                isDefault = entity.isDefault,
                isActive = entity.isActive,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }

        private fun parseJsonMap(json: String): Map<String, Any>? {
            return try {
                com.google.gson.Gson().fromJson(json, Map::class.java) as Map<String, Any>
            } catch (e: Exception) {
                null
            }
        }

        private fun parseJsonStringList(json: String): List<String>? {
            return try {
                com.google.gson.Gson().fromJson(json, Array<String>::class.java).toList()
            } catch (e: Exception) {
                null
            }
        }

        private fun parseJsonStringMap(json: String): Map<String, String>? {
            return try {
                com.google.gson.Gson().fromJson(json, Map::class.java) as Map<String, String>
            } catch (e: Exception) {
                null
            }
        }
    }

    val protocolCount: Int
        get() = supportedProtocols?.size ?: 0

    val hasCustomSettings: Boolean
        get() = !customParameters.isNullOrEmpty()
}

/**
 * Aggregated vehicle information with statistics
 */
data class VehicleDashboardInfo(
    val vehicle: VehicleInfo,
    val totalDiagnosticSessions: Int = 0,
    val totalDTCs: Int = 0,
    val activeDTCs: Int = 0,
    val totalRepairs: Int = 0,
    val totalRepairCost: Double = 0.0,
    val lastDiagnosticSummary: String? = null,
    val lastDiagnosticDate: Date? = null,
    val lastRepairDate: Date? = null,
    val criticalIssues: List<DTCInfo> = emptyList(),
    val pendingRepairs: List<RepairInfo> = emptyList()
) {
    val hasActiveDTCs: Boolean
        get() = activeDTCs > 0

    val hasCriticalIssues: Boolean
        get() = criticalIssues.isNotEmpty()

    val hasPendingRepairs: Boolean
        get() = pendingRepairs.isNotEmpty()

    val needsAttention: Boolean
        get() = hasActiveDTCs || hasCriticalIssues || hasPendingRepairs

    val formattedTotalCost: String
        get() = "$${"%.2f".format(totalRepairCost)}"
}
