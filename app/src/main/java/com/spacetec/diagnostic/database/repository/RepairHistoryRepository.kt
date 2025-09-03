package com.spacetec.diagnostic.database.repository

import com.spacetec.diagnostic.database.dao.RepairHistoryDao
import com.spacetec.diagnostic.database.entities.RepairHistoryEntity
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class RepairHistoryRepository @Inject constructor(
    private val repairHistoryDao: RepairHistoryDao
) {

    fun getAllRepairHistory(): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getAllRepairHistory()

    fun getRepairHistoryByVin(vin: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByVin(
        vin
    )

    suspend fun getRepairHistoryById(id: String): RepairHistoryEntity? = repairHistoryDao.getRepairHistoryById(id)

    fun getRepairHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByVinAndDateRange(
        vin,
        startDate,
        endDate
    )

    fun getRepairHistoryByType(repairType: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByType(
        repairType
    )

    fun getRepairHistoryByTechnician(technician: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByTechnician(
        technician
    )

    fun getRepairHistoryByStatus(status: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByStatus(
        status
    )

    fun getRepairHistoryByVinAndStatus(vin: String, status: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRepairHistoryByVinAndStatus(
        vin,
        status
    )

    fun getRecentRepairHistoryByVin(vin: String, limit: Int = 10): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRecentRepairHistoryByVin(
        vin,
        limit
    )

    fun getRecentRepairHistory(limit: Int = 10): Flow<List<RepairHistoryEntity>> = repairHistoryDao.getRecentRepairHistory(
        limit
    )

    suspend fun getRepairHistoryCountByVin(vin: String): Int = repairHistoryDao.getRepairHistoryCountByVin(vin)

    suspend fun getTotalRepairCostByVin(vin: String): Double? = repairHistoryDao.getTotalRepairCostByVin(vin)

    suspend fun getAverageRepairCostByVin(vin: String): Double? = repairHistoryDao.getAverageRepairCostByVin(vin)

    fun searchRepairHistory(vin: String, query: String): Flow<List<RepairHistoryEntity>> = repairHistoryDao.searchRepairHistory(
        vin,
        query
    )

    suspend fun insertRepairHistory(repairHistory: RepairHistoryEntity) = repairHistoryDao.insertRepairHistory(
        repairHistory
    )

    suspend fun insertRepairHistories(repairHistories: List<RepairHistoryEntity>) = repairHistoryDao.insertRepairHistories(
        repairHistories
    )

    suspend fun updateRepairHistory(repairHistory: RepairHistoryEntity) = repairHistoryDao.updateRepairHistory(
        repairHistory
    )

    suspend fun deleteRepairHistory(repairHistory: RepairHistoryEntity) = repairHistoryDao.deleteRepairHistory(
        repairHistory
    )

    suspend fun deleteRepairHistoryById(id: String) = repairHistoryDao.deleteRepairHistoryById(id)

    suspend fun deleteRepairHistoryByVin(vin: String) = repairHistoryDao.deleteRepairHistoryByVin(vin)

    suspend fun deleteOldRepairHistory(date: Date) = repairHistoryDao.deleteOldRepairHistory(date)
}
