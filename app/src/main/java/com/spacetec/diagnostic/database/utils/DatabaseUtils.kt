package com.spacetec.diagnostic.database.utils

import android.content.Context
import androidx.room.Room
import com.spacetec.diagnostic.database.SpaceTecDatabase
import com.spacetec.diagnostic.database.repository.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

@Singleton
class DatabaseUtils @Inject constructor(
    private val database: SpaceTecDatabase,
    private val vehicleRepository: VehicleRepository,
    private val diagnosticHistoryRepository: DiagnosticHistoryRepository,
    private val dtcHistoryRepository: DTCHistoryRepository,
    private val repairHistoryRepository: RepairHistoryRepository
) {

    /**
     * Database maintenance operations
     */

    suspend fun performDatabaseMaintenance() = withContext(Dispatchers.IO) {
        try {
            Timber.d("Starting database maintenance")

            // Clean up old records (older than 2 years)
            val cutoffDate = Calendar.getInstance().apply {
                add(Calendar.YEAR, -2)
            }.time

            cleanupOldRecords(cutoffDate)

            // Optimize database
            optimizeDatabase()

            Timber.d("Database maintenance completed successfully")
        } catch (e: Exception) {
            Timber.e(e, "Error during database maintenance")
            throw e
        }
    }

    private suspend fun cleanupOldRecords(cutoffDate: Date) {
        diagnosticHistoryRepository.deleteOldDiagnosticHistory(cutoffDate)
        dtcHistoryRepository.deleteOldDTCHistory(cutoffDate)
        repairHistoryRepository.deleteOldRepairHistory(cutoffDate)
    }

    private suspend fun optimizeDatabase() {
        database.openHelper.writableDatabase.execSQL("VACUUM")
        database.openHelper.writableDatabase.execSQL("ANALYZE")
    }

    /**
     * Database backup and restore operations
     */

    suspend fun backupDatabase(context: Context, backupFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            Timber.d("Starting database backup to: ${backupFile.absolutePath}")

            // Close database connections
            database.close()

            // Get the database file
            val dbFile = context.getDatabasePath("spacetec_diagnostic_database")

            if (!dbFile.exists()) {
                Timber.w("Database file does not exist")
                return@withContext false
            }

            // Create backup directory if it doesn't exist
            backupFile.parentFile?.mkdirs()

            // Copy database file
            FileInputStream(dbFile).use { input ->
                FileOutputStream(backupFile).use { output ->
                    input.copyTo(output)
                }
            }

            Timber.d("Database backup completed successfully")
            true
        } catch (e: Exception) {
            Timber.e(e, "Error during database backup")
            false
        }
    }

    suspend fun restoreDatabase(context: Context, backupFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!backupFile.exists()) {
                Timber.w("Backup file does not exist: ${backupFile.absolutePath}")
                return@withContext false
            }

            Timber.d("Starting database restore from: ${backupFile.absolutePath}")

            // Close database connections
            database.close()

            // Get the database file
            val dbFile = context.getDatabasePath("spacetec_diagnostic_database")

            // Create a backup of current database
            val currentBackupFile = File(dbFile.parent, "${dbFile.name}.backup.${System.currentTimeMillis()}")
            if (dbFile.exists()) {
                dbFile.copyTo(currentBackupFile)
            }

            // Restore from backup
            FileInputStream(backupFile).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }

            // Verify the restored database
            val restoredDb = Room.databaseBuilder(
                context.applicationContext,
                SpaceTecDatabase::class.java,
                "spacetec_diagnostic_database"
            ).build()

            // Test the database
            val vehicleCount = restoredDb.vehicleDao().getVehicleCount()
            restoredDb.close()

            Timber.d("Database restore completed successfully. Vehicle count: $vehicleCount")
            true
        } catch (e: Exception) {
            Timber.e(e, "Error during database restore")
            false
        }
    }

    /**
     * Database statistics and health checks
     */

    suspend fun getDatabaseStatistics(): DatabaseStatistics = withContext(Dispatchers.IO) {
        try {
            val vehicleCount = vehicleRepository.getVehicleCount()
            val diagnosticCount = diagnosticHistoryRepository.getDiagnosticHistoryCount()
            val dtcCount = dtcHistoryRepository.getDTCHistoryCountByVin("")
            val repairCount = repairHistoryRepository.getRepairHistoryCountByVin("")

            // Get database file size
            val dbFile = database.openHelper.writableDatabase.path
            val dbSize = File(dbFile).length()

            DatabaseStatistics(
                vehicleCount = vehicleCount,
                diagnosticHistoryCount = diagnosticCount,
                dtcHistoryCount = dtcCount,
                repairHistoryCount = repairCount,
                databaseSizeBytes = dbSize,
                lastMaintenanceDate = null // This could be stored in preferences
            )
        } catch (e: Exception) {
            Timber.e(e, "Error getting database statistics")
            DatabaseStatistics()
        }
    }

    suspend fun checkDatabaseHealth(): DatabaseHealthReport = withContext(Dispatchers.IO) {
        val issues = mutableListOf<String>()
        var isHealthy = true

        try {
            // Check database connectivity
            database.vehicleDao().getVehicleCount()

            // Check for data integrity issues
            val vehicleCount = vehicleRepository.getVehicleCount()
            if (vehicleCount == 0) {
                issues.add("No vehicles found in database")
            }

            // Check for orphaned records
            // This would require more complex queries to check foreign key relationships

            // Check database size
            val dbFile = database.openHelper.writableDatabase.path
            val dbSize = File(dbFile).length()
            val maxSize = 500 * 1024 * 1024 // 500MB

            if (dbSize > maxSize) {
                issues.add("Database size is large (${dbSize / (1024 * 1024)}MB). Consider maintenance.")
                isHealthy = false
            }
        } catch (e: Exception) {
            issues.add("Database connection error: ${e.message}")
            isHealthy = false
        }

        DatabaseHealthReport(
            isHealthy = isHealthy,
            issues = issues,
            checkDate = Date()
        )
    }

    /**
     * Export data to JSON for external analysis
     */

    suspend fun exportVehicleData(vin: String): VehicleExportData = withContext(Dispatchers.IO) {
        val vehicle = vehicleRepository.getVehicleByVin(vin)
        val diagnosticHistory = diagnosticHistoryRepository.getDiagnosticHistoryByVin(vin)
        val dtcHistory = dtcHistoryRepository.getDTCHistoryByVin(vin)
        val repairHistory = repairHistoryRepository.getRepairHistoryByVin(vin)

        VehicleExportData(
            vehicle = vehicle,
            diagnosticHistory = diagnosticHistory,
            dtcHistory = dtcHistory,
            repairHistory = repairHistory,
            exportDate = Date()
        )
    }

    /**
     * Data classes for database utilities
     */

    data class DatabaseStatistics(
        val vehicleCount: Int = 0,
        val diagnosticHistoryCount: Int = 0,
        val dtcHistoryCount: Int = 0,
        val repairHistoryCount: Int = 0,
        val databaseSizeBytes: Long = 0L,
        val lastMaintenanceDate: Date? = null
    ) {
        val databaseSizeMB: Double
            get() = databaseSizeBytes / (1024.0 * 1024.0)
    }

    data class DatabaseHealthReport(
        val isHealthy: Boolean,
        val issues: List<String>,
        val checkDate: Date
    )

    data class VehicleExportData(
        val vehicle: com.spacetec.diagnostic.database.entities.VehicleEntity?,
        val diagnosticHistory: kotlinx.coroutines.flow.Flow<List<com.spacetec.diagnostic.database.entities.DiagnosticHistoryEntity>>,
        val dtcHistory: kotlinx.coroutines.flow.Flow<List<com.spacetec.diagnostic.database.entities.DTCHistoryEntity>>,
        val repairHistory: kotlinx.coroutines.flow.Flow<List<com.spacetec.diagnostic.database.entities.RepairHistoryEntity>>,
        val exportDate: Date
    )

    /**
     * Create automatic backup filename
     */

    fun createBackupFilename(context: Context): File {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())
        val timestamp = dateFormat.format(Date())
        val backupDir = File(context.filesDir, "database_backups")
        backupDir.mkdirs()
        return File(backupDir, "spacetec_backup_$timestamp.db")
    }
}
