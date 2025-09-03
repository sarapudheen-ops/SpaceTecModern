package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.RepairHistoryEntity
import java.util.Date
import kotlinx.coroutines.flow.Flow

@Dao
interface RepairHistoryDao {

    @Query("SELECT * FROM repair_history ORDER BY repairDate DESC")
    fun getAllRepairHistory(): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE vehicleVin = :vin ORDER BY repairDate DESC")
    fun getRepairHistoryByVin(vin: String): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE id = :id")
    suspend fun getRepairHistoryById(id: String): RepairHistoryEntity?

    @Query(
        "SELECT * FROM repair_history WHERE vehicleVin = :vin AND repairDate >= :startDate AND repairDate <= :endDate ORDER BY repairDate DESC"
    )
    fun getRepairHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE repairType = :repairType ORDER BY repairDate DESC")
    fun getRepairHistoryByType(repairType: String): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE technician = :technician ORDER BY repairDate DESC")
    fun getRepairHistoryByTechnician(technician: String): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE status = :status ORDER BY repairDate DESC")
    fun getRepairHistoryByStatus(status: String): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE vehicleVin = :vin AND status = :status ORDER BY repairDate DESC")
    fun getRepairHistoryByVinAndStatus(vin: String, status: String): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history WHERE vehicleVin = :vin ORDER BY repairDate DESC LIMIT :limit")
    fun getRecentRepairHistoryByVin(vin: String, limit: Int = 10): Flow<List<RepairHistoryEntity>>

    @Query("SELECT * FROM repair_history ORDER BY repairDate DESC LIMIT :limit")
    fun getRecentRepairHistory(limit: Int = 10): Flow<List<RepairHistoryEntity>>

    @Query("SELECT COUNT(*) FROM repair_history WHERE vehicleVin = :vin")
    suspend fun getRepairHistoryCountByVin(vin: String): Int

    @Query("SELECT SUM(totalCost) FROM repair_history WHERE vehicleVin = :vin")
    suspend fun getTotalRepairCostByVin(vin: String): Double?

    @Query("SELECT AVG(totalCost) FROM repair_history WHERE vehicleVin = :vin")
    suspend fun getAverageRepairCostByVin(vin: String): Double?

    @Query(
        "SELECT * FROM repair_history WHERE vehicleVin = :vin AND (description LIKE '%' || :query || '%' OR technician LIKE '%' || :query || '%' OR shopName LIKE '%' || :query || '%')"
    )
    fun searchRepairHistory(vin: String, query: String): Flow<List<RepairHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairHistory(repairHistory: RepairHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairHistories(repairHistories: List<RepairHistoryEntity>)

    @Update
    suspend fun updateRepairHistory(repairHistory: RepairHistoryEntity)

    @Delete
    suspend fun deleteRepairHistory(repairHistory: RepairHistoryEntity)

    @Query("DELETE FROM repair_history WHERE id = :id")
    suspend fun deleteRepairHistoryById(id: String)

    @Query("DELETE FROM repair_history WHERE vehicleVin = :vin")
    suspend fun deleteRepairHistoryByVin(vin: String)

    @Query("DELETE FROM repair_history WHERE repairDate < :date")
    suspend fun deleteOldRepairHistory(date: Date)
}
