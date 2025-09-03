package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DiagnosticHistoryEntity
import java.util.Date
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticHistoryDao {

    @Query("SELECT * FROM diagnostic_history ORDER BY timestamp DESC")
    fun getAllDiagnosticHistory(): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE vehicleVin = :vin ORDER BY timestamp DESC")
    fun getDiagnosticHistoryByVin(vin: String): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE id = :id")
    suspend fun getDiagnosticHistoryById(id: String): DiagnosticHistoryEntity?

    @Query("SELECT * FROM diagnostic_history WHERE id = :id")
    fun getDiagnosticHistoryByIdFlow(id: String): Flow<DiagnosticHistoryEntity?>

    @Query(
        "SELECT * FROM diagnostic_history WHERE vehicleVin = :vin AND timestamp >= :startDate AND timestamp <= :endDate ORDER BY timestamp DESC"
    )
    fun getDiagnosticHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE severity = :severity ORDER BY timestamp DESC")
    fun getDiagnosticHistoryBySeverity(severity: String): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE sessionType = :sessionType ORDER BY timestamp DESC")
    fun getDiagnosticHistoryBySessionType(sessionType: String): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE technician = :technician ORDER BY timestamp DESC")
    fun getDiagnosticHistoryByTechnician(technician: String): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE dtcCount > 0 ORDER BY timestamp DESC")
    fun getDiagnosticHistoryWithDTCs(): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE activeErrorsCount > 0 ORDER BY timestamp DESC")
    fun getDiagnosticHistoryWithActiveErrors(): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history WHERE vehicleVin = :vin ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDiagnosticHistoryByVin(vin: String, limit: Int = 10): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT * FROM diagnostic_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDiagnosticHistory(limit: Int = 10): Flow<List<DiagnosticHistoryEntity>>

    @Query("SELECT COUNT(*) FROM diagnostic_history WHERE vehicleVin = :vin")
    suspend fun getDiagnosticHistoryCountByVin(vin: String): Int

    @Query("SELECT COUNT(*) FROM diagnostic_history")
    suspend fun getDiagnosticHistoryCount(): Int

    @Query("SELECT AVG(duration) FROM diagnostic_history WHERE vehicleVin = :vin")
    suspend fun getAverageDiagnosticDuration(vin: String): Double?

    @Query("SELECT SUM(dtcCount) FROM diagnostic_history WHERE vehicleVin = :vin")
    suspend fun getTotalDTCCount(vin: String): Int?

    @Query(
        "SELECT * FROM diagnostic_history WHERE vehicleVin = :vin AND summary LIKE '%' || :query || '%' OR technician LIKE '%' || :query || '%'"
    )
    fun searchDiagnosticHistory(vin: String, query: String): Flow<List<DiagnosticHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnosticHistory(history: DiagnosticHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnosticHistories(histories: List<DiagnosticHistoryEntity>)

    @Update
    suspend fun updateDiagnosticHistory(history: DiagnosticHistoryEntity)

    @Delete
    suspend fun deleteDiagnosticHistory(history: DiagnosticHistoryEntity)

    @Query("DELETE FROM diagnostic_history WHERE id = :id")
    suspend fun deleteDiagnosticHistoryById(id: String)

    @Query("DELETE FROM diagnostic_history WHERE vehicleVin = :vin")
    suspend fun deleteDiagnosticHistoryByVin(vin: String)

    @Query("DELETE FROM diagnostic_history WHERE timestamp < :date")
    suspend fun deleteOldDiagnosticHistory(date: Date)
}
