package com.spacetec.diagnostic.database

import android.content.Context
import com.spacetec.diagnostic.database.models.*
import com.spacetec.diagnostic.database.repository.*
import com.spacetec.diagnostic.database.utils.DatabaseUtils
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Main database manager that provides high-level operations for the diagnostic system
 */
@Singleton
class DatabaseManager @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val diagnosticHistoryRepository: DiagnosticHistoryRepository,
    private val dtcHistoryRepository: DTCHistoryRepository,
    private val repairHistoryRepository: RepairHistoryRepository,
    private val vehicleProfileRepository: VehicleProfileRepository,
    private val databaseUtils: DatabaseUtils
) {

    /**
     * Vehicle management operations
     */

    fun getAllVehicles(): Flow<List<VehicleInfo>> {
        return vehicleRepository.getAllVehicles()
            .map { entities -> entities.map { VehicleInfo.fromEntity(it) } }
    }

    suspend fun addVehicle(vehicleInfo: VehicleInfo): Result<Unit> {
        return try {
            vehicleRepository.insertVehicle(vehicleInfo.toEntity())
            Timber.d("Vehicle added successfully: ${vehicleInfo.vin}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to add vehicle: ${vehicleInfo.vin}")
            Result.failure(e)
        }
    }

    suspend fun updateVehicle(vehicleInfo: VehicleInfo): Result<Unit> {
        return try {
            vehicleRepository.updateVehicle(vehicleInfo.toEntity())
            Timber.d("Vehicle updated successfully: ${vehicleInfo.vin}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to update vehicle: ${vehicleInfo.vin}")
            Result.failure(e)
        }
    }

    suspend fun getVehicleByVin(vin: String): VehicleInfo? {
        return vehicleRepository.getVehicleByVin(vin)?.let { VehicleInfo.fromEntity(it) }
    }

    fun getVehicleByVinFlow(vin: String): Flow<VehicleInfo?> {
        return vehicleRepository.getVehicleByVinFlow(vin)
            .map { it?.let { entity -> VehicleInfo.fromEntity(entity) } }
    }

    suspend fun deleteVehicle(vin: String): Result<Unit> {
        return try {
            vehicleRepository.deleteVehicleByVin(vin)
            Timber.d("Vehicle deleted successfully: $vin")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete vehicle: $vin")
            Result.failure(e)
        }
    }

    /**
     * Diagnostic session management
     */

    suspend fun startDiagnosticSession(
        vehicleVin: String,
        sessionType: String,
        technician: String?,
        mileage: Int?
    ): Result<String> {
        return try {
            val sessionId = UUID.randomUUID().toString()
            val entity = com.spacetec.diagnostic.database.entities.DiagnosticHistoryEntity(
                id = sessionId,
                vehicleVin = vehicleVin,
                sessionType = sessionType,
                technician = technician,
                mileage = mileage,
                timestamp = Date(),
                createdAt = Date()
            )

            diagnosticHistoryRepository.insertDiagnosticHistory(entity)

            // Update vehicle's last diagnostic date
            vehicleRepository.updateLastDiagnosticDate(vehicleVin, Date())

            Timber.d("Diagnostic session started: $sessionId for vehicle: $vehicleVin")
            Result.success(sessionId)
        } catch (e: Exception) {
            Timber.e(e, "Failed to start diagnostic session for vehicle: $vehicleVin")
            Result.failure(e)
        }
    }

    suspend fun completeDiagnosticSession(
        sessionId: String,
        summary: String?,
        dtcCount: Int,
        activeErrorsCount: Int,
        pendingErrorsCount: Int,
        historyErrorsCount: Int,
        testsPerformed: List<String>?,
        recommendations: List<String>?,
        severity: String,
        startTime: Date
    ): Result<Unit> {
        return try {
            val session = diagnosticHistoryRepository.getDiagnosticHistoryById(sessionId)
                ?: return Result.failure(Exception("Diagnostic session not found: $sessionId"))

            val duration = System.currentTimeMillis() - startTime.time
            val testsJson = testsPerformed?.let { com.google.gson.Gson().toJson(it) }
            val recommendationsJson = recommendations?.let { com.google.gson.Gson().toJson(it) }

            val updatedSession = session.copy(
                summary = summary,
                dtcCount = dtcCount,
                activeErrorsCount = activeErrorsCount,
                pendingErrorsCount = pendingErrorsCount,
                historyErrorsCount = historyErrorsCount,
                testsPerformed = testsJson,
                recommendations = recommendationsJson,
                severity = severity,
                duration = duration
            )

            diagnosticHistoryRepository.updateDiagnosticHistory(updatedSession)

            Timber.d("Diagnostic session completed: $sessionId")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to complete diagnostic session: $sessionId")
            Result.failure(e)
        }
    }

    fun getDiagnosticHistoryByVin(vin: String): Flow<List<DiagnosticSessionInfo>> {
        return diagnosticHistoryRepository.getDiagnosticHistoryByVin(vin)
            .map { entities -> entities.map { DiagnosticSessionInfo.fromEntity(it) } }
    }

    /**
     * DTC management
     */

    suspend fun addDTCRecord(
        vehicleVin: String,
        diagnosticHistoryId: String,
        dtcCode: String,
        description: String,
        status: String,
        module: String,
        moduleAddress: String,
        freezeFrameData: Map<String, Any>? = null,
        isCritical: Boolean = false,
        isEmissionRelated: Boolean = false,
        repairProcedure: String? = null,
        estimatedCost: Double? = null
    ): Result<Unit> {
        return try {
            // Check if DTC already exists for this vehicle
            val existingDTCs = dtcHistoryRepository.getDTCHistoryByVinAndCode(vehicleVin, dtcCode)
            val existingList = existingDTCs.first()

            if (existingList.isNotEmpty()) {
                // Update occurrence count
                dtcHistoryRepository.incrementOccurrenceCount(vehicleVin, dtcCode, Date())
                return Result.success(Unit)
            }

            // Create new DTC record
            val dtcEntity = com.spacetec.diagnostic.database.entities.DTCHistoryEntity(
                id = UUID.randomUUID().toString(),
                vehicleVin = vehicleVin,
                diagnosticHistoryId = diagnosticHistoryId,
                dtcCode = dtcCode,
                description = description,
                status = status,
                module = module,
                moduleAddress = moduleAddress,
                freezeFrameData = freezeFrameData?.let { com.google.gson.Gson().toJson(it) },
                isCritical = isCritical,
                isEmissionRelated = isEmissionRelated,
                repairProcedure = repairProcedure,
                estimatedCost = estimatedCost,
                timestamp = Date(),
                createdAt = Date()
            )

            dtcHistoryRepository.insertDTCHistory(dtcEntity)

            Timber.d("DTC record added: $dtcCode for vehicle: $vehicleVin")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to add DTC record: $dtcCode for vehicle: $vehicleVin")
            Result.failure(e)
        }
    }

    suspend fun clearDTC(vehicleVin: String, dtcCode: String): Result<Unit> {
        return try {
            dtcHistoryRepository.updateDTCStatus(vehicleVin, dtcCode, "CLEARED")
            Timber.d("DTC cleared: $dtcCode for vehicle: $vehicleVin")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to clear DTC: $dtcCode for vehicle: $vehicleVin")
            Result.failure(e)
        }
    }

    fun getDTCHistoryByVin(vin: String): Flow<List<DTCInfo>> {
        return dtcHistoryRepository.getDTCHistoryByVin(vin)
            .map { entities -> entities.map { DTCInfo.fromEntity(it) } }
    }

    fun getActiveDTCsByVin(vin: String): Flow<List<DTCInfo>> {
        return dtcHistoryRepository.getDTCHistoryByVinAndStatus(vin, "ACTIVE")
            .map { entities -> entities.map { DTCInfo.fromEntity(it) } }
    }

    fun getCriticalDTCsByVin(vin: String): Flow<List<DTCInfo>> {
        return dtcHistoryRepository.getCriticalDTCHistoryByVin(vin)
            .map { entities -> entities.map { DTCInfo.fromEntity(it) } }
    }

    /**
     * Repair history management
     */

    suspend fun addRepairRecord(
        vehicleVin: String,
        repairType: String,
        description: String,
        technician: String? = null,
        shopName: String? = null,
        dtcCodes: List<String>? = null,
        partsUsed: List<String>? = null,
        laborHours: Double? = null,
        partsCost: Double? = null,
        laborCost: Double? = null,
        warranty: String? = null,
        mileage: Int? = null,
        notes: String? = null,
        diagnosticHistoryId: String? = null
    ): Result<String> {
        return try {
            val repairId = UUID.randomUUID().toString()
            val totalCost = (partsCost ?: 0.0) + (laborCost ?: 0.0)

            val repairEntity = com.spacetec.diagnostic.database.entities.RepairHistoryEntity(
                id = repairId,
                vehicleVin = vehicleVin,
                diagnosticHistoryId = diagnosticHistoryId,
                repairType = repairType,
                description = description,
                dtcCodes = dtcCodes?.let { com.google.gson.Gson().toJson(it) },
                partsUsed = partsUsed?.let { com.google.gson.Gson().toJson(it) },
                laborHours = laborHours,
                partsCost = partsCost,
                laborCost = laborCost,
                totalCost = totalCost,
                technician = technician,
                shopName = shopName,
                warranty = warranty,
                mileage = mileage,
                notes = notes,
                status = "COMPLETED",
                repairDate = Date(),
                createdAt = Date(),
                updatedAt = Date()
            )

            repairHistoryRepository.insertRepairHistory(repairEntity)

            Timber.d("Repair record added: $repairId for vehicle: $vehicleVin")
            Result.success(repairId)
        } catch (e: Exception) {
            Timber.e(e, "Failed to add repair record for vehicle: $vehicleVin")
            Result.failure(e)
        }
    }

    fun getRepairHistoryByVin(vin: String): Flow<List<RepairInfo>> {
        return repairHistoryRepository.getRepairHistoryByVin(vin)
            .map { entities -> entities.map { RepairInfo.fromEntity(it) } }
    }

    suspend fun getRepairStatistics(vin: String): RepairStatistics {
        return withContext(Dispatchers.IO) {
            val count = repairHistoryRepository.getRepairHistoryCountByVin(vin)
            val totalCost = repairHistoryRepository.getTotalRepairCostByVin(vin) ?: 0.0
            val averageCost = repairHistoryRepository.getAverageRepairCostByVin(vin) ?: 0.0

            RepairStatistics(
                totalRepairs = count,
                totalCost = totalCost,
                averageCost = averageCost
            )
        }
    }

    /**
     * Vehicle dashboard info
     */

    suspend fun getVehicleDashboardInfo(vin: String): VehicleDashboardInfo? {
        return withContext(Dispatchers.IO) {
            val vehicle = getVehicleByVin(vin) ?: return@withContext null

            val diagnosticCount = diagnosticHistoryRepository.getDiagnosticHistoryCountByVin(vin)
            val dtcCount = dtcHistoryRepository.getDTCHistoryCountByVin(vin)
            val activeDTCCount = dtcHistoryRepository.getDTCCountByVinAndStatus(vin, "ACTIVE")
            val repairCount = repairHistoryRepository.getRepairHistoryCountByVin(vin)
            val totalRepairCost = repairHistoryRepository.getTotalRepairCostByVin(vin) ?: 0.0

            // Get recent diagnostic summary
            val recentDiagnostics = diagnosticHistoryRepository.getRecentDiagnosticHistoryByVin(vin, 1).first()
            val recent = recentDiagnostics.firstOrNull()
            val lastDiagnosticSummary = recent?.summary
            val lastDiagnosticDate = recent?.timestamp

            // Get recent repair date
            val recentRepairs = repairHistoryRepository.getRecentRepairHistoryByVin(vin, 1).first()
            val lastRepairDate = recentRepairs.firstOrNull()?.repairDate

            // Get critical issues
            val criticalIssues = getCriticalDTCsByVin(vin).first()

            // Get pending repairs
            val pendingRepairEntities = repairHistoryRepository.getRepairHistoryByVinAndStatus(vin, "PENDING").first()
            val pendingRepairs = pendingRepairEntities.map { RepairInfo.fromEntity(it) }

            VehicleDashboardInfo(
                vehicle = vehicle,
                totalDiagnosticSessions = diagnosticCount,
                totalDTCs = dtcCount,
                activeDTCs = activeDTCCount,
                totalRepairs = repairCount,
                totalRepairCost = totalRepairCost,
                lastDiagnosticSummary = lastDiagnosticSummary,
                lastDiagnosticDate = lastDiagnosticDate,
                lastRepairDate = lastRepairDate,
                criticalIssues = criticalIssues,
                pendingRepairs = pendingRepairs
            )
        }
    }

    /**
     * Database maintenance and utilities
     */

    suspend fun performMaintenance(): Result<Unit> {
        return try {
            databaseUtils.performDatabaseMaintenance()
            Timber.d("Database maintenance completed successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Database maintenance failed")
            Result.failure(e)
        }
    }

    suspend fun backupDatabase(context: Context): Result<String> {
        return try {
            val backupFile = databaseUtils.createBackupFilename(context)
            val success = databaseUtils.backupDatabase(context, backupFile)
            if (success) {
                Timber.d("Database backup completed: ${backupFile.absolutePath}")
                Result.success(backupFile.absolutePath)
            } else {
                Result.failure(Exception("Database backup failed"))
            }
        } catch (e: Exception) {
            Timber.e(e, "Database backup failed")
            Result.failure(e)
        }
    }

    suspend fun getDatabaseStatistics(): DatabaseUtils.DatabaseStatistics {
        return databaseUtils.getDatabaseStatistics()
    }

    suspend fun checkDatabaseHealth(): DatabaseUtils.DatabaseHealthReport {
        return databaseUtils.checkDatabaseHealth()
    }

    /**
     * Data classes
     */

    data class RepairStatistics(
        val totalRepairs: Int,
        val totalCost: Double,
        val averageCost: Double
    )
}
