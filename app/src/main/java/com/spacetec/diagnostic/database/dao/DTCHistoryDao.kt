package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DTCHistoryEntity
import java.util.Date
import kotlinx.coroutines.flow.Flow

@Dao
interface DTCHistoryDao {

    @Query("SELECT * FROM dtc_history ORDER BY timestamp DESC")
    fun getAllDTCHistory(): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin ORDER BY timestamp DESC")
    fun getDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE id = :id")
    suspend fun getDTCHistoryById(id: String): DTCHistoryEntity?

    @Query("SELECT * FROM dtc_history WHERE diagnosticHistoryId = :diagnosticHistoryId ORDER BY timestamp DESC")
    fun getDTCHistoryByDiagnosticHistoryId(diagnosticHistoryId: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE dtcCode = :dtcCode ORDER BY timestamp DESC")
    fun getDTCHistoryByCode(dtcCode: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin AND dtcCode = :dtcCode ORDER BY timestamp DESC")
    fun getDTCHistoryByVinAndCode(vin: String, dtcCode: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE status = :status ORDER BY timestamp DESC")
    fun getDTCHistoryByStatus(status: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin AND status = :status ORDER BY timestamp DESC")
    fun getDTCHistoryByVinAndStatus(vin: String, status: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE module = :module ORDER BY timestamp DESC")
    fun getDTCHistoryByModule(module: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE isCritical = 1 ORDER BY timestamp DESC")
    fun getCriticalDTCHistory(): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin AND isCritical = 1 ORDER BY timestamp DESC")
    fun getCriticalDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE isEmissionRelated = 1 ORDER BY timestamp DESC")
    fun getEmissionRelatedDTCHistory(): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin AND isEmissionRelated = 1 ORDER BY timestamp DESC")
    fun getEmissionRelatedDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>>

    @Query("SELECT DISTINCT dtcCode FROM dtc_history WHERE vehicleVin = :vin ORDER BY dtcCode")
    fun getUniqueDTCCodesByVin(vin: String): Flow<List<String>>

    @Query("SELECT DISTINCT module FROM dtc_history WHERE vehicleVin = :vin ORDER BY module")
    fun getUniqueModulesByVin(vin: String): Flow<List<String>>

    @Query(
        "SELECT * FROM dtc_history WHERE vehicleVin = :vin AND timestamp >= :startDate AND timestamp <= :endDate ORDER BY timestamp DESC"
    )
    fun getDTCHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history WHERE vehicleVin = :vin ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDTCHistoryByVin(vin: String, limit: Int = 10): Flow<List<DTCHistoryEntity>>

    @Query("SELECT * FROM dtc_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDTCHistory(limit: Int = 10): Flow<List<DTCHistoryEntity>>

    @Query("SELECT COUNT(*) FROM dtc_history WHERE vehicleVin = :vin")
    suspend fun getDTCHistoryCountByVin(vin: String): Int

    @Query("SELECT COUNT(*) FROM dtc_history WHERE vehicleVin = :vin AND dtcCode = :dtcCode")
    suspend fun getDTCOccurrenceCount(vin: String, dtcCode: String): Int

    @Query("SELECT COUNT(*) FROM dtc_history WHERE vehicleVin = :vin AND status = :status")
    suspend fun getDTCCountByVinAndStatus(vin: String, status: String): Int

    @Query("SELECT COUNT(*) FROM dtc_history WHERE vehicleVin = :vin AND isCritical = 1")
    suspend fun getCriticalDTCCountByVin(vin: String): Int

    @Query(
        "SELECT * FROM dtc_history WHERE vehicleVin = :vin AND (dtcCode LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR module LIKE '%' || :query || '%')"
    )
    fun searchDTCHistory(vin: String, query: String): Flow<List<DTCHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDTCHistory(dtcHistory: DTCHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDTCHistories(dtcHistories: List<DTCHistoryEntity>)

    @Update
    suspend fun updateDTCHistory(dtcHistory: DTCHistoryEntity)

    @Delete
    suspend fun deleteDTCHistory(dtcHistory: DTCHistoryEntity)

    @Query("DELETE FROM dtc_history WHERE id = :id")
    suspend fun deleteDTCHistoryById(id: String)

    @Query("DELETE FROM dtc_history WHERE vehicleVin = :vin")
    suspend fun deleteDTCHistoryByVin(vin: String)

    @Query("DELETE FROM dtc_history WHERE diagnosticHistoryId = :diagnosticHistoryId")
    suspend fun deleteDTCHistoryByDiagnosticHistoryId(diagnosticHistoryId: String)

    @Query("DELETE FROM dtc_history WHERE timestamp < :date")
    suspend fun deleteOldDTCHistory(date: Date)

    @Query(
        "UPDATE dtc_history SET occurrenceCount = occurrenceCount + 1, lastOccurrence = :date WHERE vehicleVin = :vin AND dtcCode = :dtcCode"
    )
    suspend fun incrementOccurrenceCount(vin: String, dtcCode: String, date: Date)

    @Query("UPDATE dtc_history SET status = :status WHERE vehicleVin = :vin AND dtcCode = :dtcCode")
    suspend fun updateDTCStatus(vin: String, dtcCode: String, status: String)
}
