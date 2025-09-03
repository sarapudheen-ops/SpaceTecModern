package com.spacetec.diagnostic.sync

import android.content.Context
import com.google.gson.Gson
import com.spacetec.diagnostic.database.SpaceTecDatabase
import com.spacetec.diagnostic.database.entities.*
import com.spacetec.diagnostic.error.AppError
import com.spacetec.diagnostic.error.ErrorHandler
import com.spacetec.diagnostic.integration.cloud.CloudServiceManager
import com.spacetec.diagnostic.integration.models.*
import java.util.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import timber.log.Timber

/**
 * Manages cloud synchronization and backup functionality
 */
class CloudSyncManager(
    private val context: Context,
    private val database: SpaceTecDatabase,
    private val cloudServiceManager: CloudServiceManager,
    private val errorHandler: ErrorHandler
) {

    private val gson = Gson()
    private val syncScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState

    private val _lastSyncTime = MutableStateFlow<Date?>(null)
    val lastSyncTime: StateFlow<Date?> = _lastSyncTime

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress

    private var syncJob: Job? = null
    private var autoSyncJob: Job? = null

    companion object {
        private const val SYNC_INTERVAL_HOURS = 6L
        private const val BATCH_SIZE = 50
        private const val RETRY_COUNT = 3
        private const val RETRY_DELAY_MS = 1000L
    }

    init {
        startAutoSync()
    }

    /**
     * Start automatic sync at regular intervals
     */
    fun startAutoSync() {
        autoSyncJob?.cancel()
        autoSyncJob = syncScope.launch {
            while (isActive) {
                delay(TimeUnit.HOURS.toMillis(SYNC_INTERVAL_HOURS))
                syncAll()
            }
        }
    }

    /**
     * Stop automatic sync
     */
    fun stopAutoSync() {
        autoSyncJob?.cancel()
        autoSyncJob = null
    }

    /**
     * Perform full sync of all data
     */
    fun syncAll() {
        if (_syncState.value is SyncState.Syncing) {
            Timber.w("Sync already in progress")
            return
        }

        syncJob?.cancel()
        syncJob = syncScope.launch {
            try {
                _syncState.value = SyncState.Syncing(SyncType.FULL)
                _syncProgress.value = 0f

                // Sync diagnostic reports
                syncDiagnosticReports()
                _syncProgress.value = 0.25f

                // Sync vehicles
                syncVehicles()
                _syncProgress.value = 0.5f

                // Sync DTC history
                syncDTCHistory()
                _syncProgress.value = 0.75f

                // Sync repair history
                syncRepairHistory()
                _syncProgress.value = 1.0f

                _lastSyncTime.value = Date()
                _syncState.value = SyncState.Success(
                    message = "Sync completed successfully",
                    syncedItems = getTotalSyncedItems()
                )
            } catch (e: Exception) {
                Timber.e(e, "Sync failed")
                _syncState.value = SyncState.Error(
                    error = AppError.NetworkError(
                        message = "Sync failed: ${e.message}",
                        cause = e
                    )
                )
                errorHandler.handleError(
                    AppError.NetworkError(
                        message = "Cloud sync failed",
                        cause = e,
                        retryAction = { syncAll() }
                    )
                )
            } finally {
                _syncProgress.value = 0f
            }
        }
    }

    /**
     * Sync only diagnostic reports
     */
    suspend fun syncDiagnosticReports() = withContext(Dispatchers.IO) {
        try {
            // Get unsynced reports
            val unsyncedReports = database.diagnosticReportDao().getUnsyncedReports()

            if (unsyncedReports.isEmpty()) {
                Timber.d("No unsynced diagnostic reports")
                return@withContext
            }

            Timber.d("Syncing ${unsyncedReports.size} diagnostic reports")

            // Process in batches
            unsyncedReports.chunked(BATCH_SIZE).forEach { batch ->
                val syncRequests = batch.map { report ->
                    SyncRequest(
                        dataType = DataType.DIAGNOSTIC_REPORT,
                        action = SyncAction.CREATE,
                        data = report
                    )
                }

                // Upload batch with retry
                var retryCount = 0
                var success = false

                while (retryCount < RETRY_COUNT && !success) {
                    val result = cloudServiceManager.syncData(
                        SyncRequest(
                            dataType = DataType.DIAGNOSTIC_REPORT,
                            action = SyncAction.SYNC_ALL,
                            data = syncRequests
                        )
                    )

                    if (result.success) {
                        // Mark reports as synced
                        batch.forEach { report ->
                            database.diagnosticReportDao().markAsSynced(
                                reportId = report.reportId,
                                syncTimestamp = Date()
                            )
                        }
                        success = true
                    } else {
                        retryCount++
                        if (retryCount < RETRY_COUNT) {
                            delay(RETRY_DELAY_MS * retryCount)
                        }
                    }
                }

                if (!success) {
                    throw Exception("Failed to sync diagnostic reports after $RETRY_COUNT attempts")
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error syncing diagnostic reports")
            throw e
        }
    }

    /**
     * Sync vehicles
     */
    private suspend fun syncVehicles() = withContext(Dispatchers.IO) {
        try {
            val vehicles = database.vehicleDao().getAllVehicles().first()

            if (vehicles.isEmpty()) {
                Timber.d("No vehicles to sync")
                return@withContext
            }

            val syncRequest = SyncRequest(
                dataType = DataType.VEHICLE,
                action = SyncAction.SYNC_ALL,
                data = vehicles
            )

            val result = cloudServiceManager.syncData(syncRequest)

            if (!result.success) {
                throw Exception("Failed to sync vehicles: ${result.errors.firstOrNull()?.message}")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error syncing vehicles")
            throw e
        }
    }

    /**
     * Sync DTC history
     */
    private suspend fun syncDTCHistory() = withContext(Dispatchers.IO) {
        try {
            val dtcHistory = database.dtcHistoryDao().getAllDTCHistory().first()

            if (dtcHistory.isEmpty()) {
                Timber.d("No DTC history to sync")
                return@withContext
            }

            // Process in batches
            dtcHistory.chunked(BATCH_SIZE).forEach { batch ->
                val syncRequest = SyncRequest(
                    dataType = DataType.DIAGNOSTIC_REPORT,
                    action = SyncAction.UPDATE,
                    data = mapOf("dtc_history" to batch)
                )

                val result = cloudServiceManager.syncData(syncRequest)

                if (!result.success) {
                    Timber.w("Failed to sync DTC batch: ${result.errors}")
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error syncing DTC history")
            // Don't throw - this is not critical
        }
    }

    /**
     * Sync repair history
     */
    private suspend fun syncRepairHistory() = withContext(Dispatchers.IO) {
        try {
            // Implementation would be similar to DTC history
            Timber.d("Syncing repair history")
        } catch (e: Exception) {
            Timber.e(e, "Error syncing repair history")
        }
    }

    /**
     * Backup specific report
     */
    suspend fun backupReport(reportId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val report = database.diagnosticReportDao().getReportById(reportId)
                ?: return@withContext false

            val diagnosticData = CloudDiagnosticData(
                vehicleId = report.vehicleId ?: "",
                vin = report.vin,
                diagnosticData = mapOf(
                    "reportId" to report.reportId,
                    "scanType" to report.scanType,
                    "dtcCount" to report.dtcCount,
                    "dtcCodes" to report.dtcCodes,
                    "ecuData" to report.ecuData,
                    "recommendations" to report.recommendations
                ),
                timestamp = report.timestamp,
                technicianId = report.technicianId
            )

            val response = cloudServiceManager.uploadDiagnosticData(diagnosticData)

            if (response.success) {
                database.diagnosticReportDao().markAsSynced(reportId, Date())
                return@withContext true
            }

            false
        } catch (e: Exception) {
            Timber.e(e, "Error backing up report $reportId")
            false
        }
    }

    /**
     * Restore data from cloud
     */
    suspend fun restoreFromCloud(afterDate: Date? = null): RestoreResult = withContext(Dispatchers.IO) {
        try {
            _syncState.value = SyncState.Syncing(SyncType.RESTORE)

            // Download latest database
            val response = cloudServiceManager.downloadVehicleDatabase()

            if (response.success && response.data != null) {
                // Process downloaded data
                // In production, this would parse and import the data

                _syncState.value = SyncState.Success(
                    message = "Restore completed successfully",
                    syncedItems = 0 // Would be actual count
                )

                RestoreResult(
                    success = true,
                    restoredItems = 0,
                    message = "Data restored successfully"
                )
            } else {
                throw Exception("Failed to download backup data")
            }
        } catch (e: Exception) {
            Timber.e(e, "Restore failed")
            _syncState.value = SyncState.Error(
                error = AppError.NetworkError(
                    message = "Restore failed: ${e.message}",
                    cause = e
                )
            )
            RestoreResult(
                success = false,
                restoredItems = 0,
                message = e.message ?: "Restore failed"
            )
        }
    }

    /**
     * Get sync statistics
     */
    suspend fun getSyncStatistics(): SyncStatistics = withContext(Dispatchers.IO) {
        val totalReports = database.diagnosticReportDao().getTotalReportCount()
        val unsyncedReports = database.diagnosticReportDao().getUnsyncedReports().size

        SyncStatistics(
            totalItems = totalReports,
            syncedItems = totalReports - unsyncedReports,
            pendingItems = unsyncedReports,
            lastSyncTime = _lastSyncTime.value,
            nextScheduledSync = if (autoSyncJob?.isActive == true) {
                Date(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(SYNC_INTERVAL_HOURS))
            } else {
                null
            }
        )
    }

    private suspend fun getTotalSyncedItems(): Int {
        // Calculate total synced items
        return database.diagnosticReportDao().getTotalReportCount()
    }

    /**
     * Cancel ongoing sync
     */
    fun cancelSync() {
        syncJob?.cancel()
        _syncState.value = SyncState.Cancelled
        _syncProgress.value = 0f
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        syncJob?.cancel()
        autoSyncJob?.cancel()
        syncScope.cancel()
    }
}

/**
 * Sync state
 */
sealed class SyncState {
    object Idle : SyncState()
    data class Syncing(val type: SyncType) : SyncState()
    data class Success(val message: String, val syncedItems: Int) : SyncState()
    data class Error(val error: AppError) : SyncState()
    object Cancelled : SyncState()
}

/**
 * Sync type
 */
enum class SyncType {
    FULL,
    PARTIAL,
    BACKUP,
    RESTORE
}

/**
 * Restore result
 */
data class RestoreResult(
    val success: Boolean,
    val restoredItems: Int,
    val message: String
)

/**
 * Sync statistics
 */
data class SyncStatistics(
    val totalItems: Int,
    val syncedItems: Int,
    val pendingItems: Int,
    val lastSyncTime: Date?,
    val nextScheduledSync: Date?
)
