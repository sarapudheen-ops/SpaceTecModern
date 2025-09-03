package com.spacetec.diagnostic.database.repository

import com.spacetec.diagnostic.database.dao.DTCHistoryDao
import com.spacetec.diagnostic.database.entities.DTCHistoryEntity
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class DTCHistoryRepository @Inject constructor(
    private val dtcHistoryDao: DTCHistoryDao
) {

    fun getAllDTCHistory(): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getAllDTCHistory()

    fun getDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByVin(vin)

    suspend fun getDTCHistoryById(id: String): DTCHistoryEntity? = dtcHistoryDao.getDTCHistoryById(id)

    fun getDTCHistoryByDiagnosticHistoryId(diagnosticHistoryId: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByDiagnosticHistoryId(
        diagnosticHistoryId
    )

    fun getDTCHistoryByCode(dtcCode: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByCode(dtcCode)

    fun getDTCHistoryByVinAndCode(vin: String, dtcCode: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByVinAndCode(
        vin,
        dtcCode
    )

    fun getDTCHistoryByStatus(status: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByStatus(
        status
    )

    fun getDTCHistoryByVinAndStatus(vin: String, status: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByVinAndStatus(
        vin,
        status
    )

    fun getDTCHistoryByModule(module: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByModule(
        module
    )

    fun getCriticalDTCHistory(): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getCriticalDTCHistory()

    fun getCriticalDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getCriticalDTCHistoryByVin(
        vin
    )

    fun getEmissionRelatedDTCHistory(): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getEmissionRelatedDTCHistory()

    fun getEmissionRelatedDTCHistoryByVin(vin: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getEmissionRelatedDTCHistoryByVin(
        vin
    )

    fun getUniqueDTCCodesByVin(vin: String): Flow<List<String>> = dtcHistoryDao.getUniqueDTCCodesByVin(vin)

    fun getUniqueModulesByVin(vin: String): Flow<List<String>> = dtcHistoryDao.getUniqueModulesByVin(vin)

    fun getDTCHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getDTCHistoryByVinAndDateRange(
        vin,
        startDate,
        endDate
    )

    fun getRecentDTCHistoryByVin(vin: String, limit: Int = 10): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getRecentDTCHistoryByVin(
        vin,
        limit
    )

    fun getRecentDTCHistory(limit: Int = 10): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.getRecentDTCHistory(limit)

    suspend fun getDTCHistoryCountByVin(vin: String): Int = dtcHistoryDao.getDTCHistoryCountByVin(vin)

    suspend fun getDTCOccurrenceCount(vin: String, dtcCode: String): Int = dtcHistoryDao.getDTCOccurrenceCount(
        vin,
        dtcCode
    )

    suspend fun getDTCCountByVinAndStatus(vin: String, status: String): Int = dtcHistoryDao.getDTCCountByVinAndStatus(
        vin,
        status
    )

    suspend fun getCriticalDTCCountByVin(vin: String): Int = dtcHistoryDao.getCriticalDTCCountByVin(vin)

    fun searchDTCHistory(vin: String, query: String): Flow<List<DTCHistoryEntity>> = dtcHistoryDao.searchDTCHistory(
        vin,
        query
    )

    suspend fun insertDTCHistory(dtcHistory: DTCHistoryEntity) = dtcHistoryDao.insertDTCHistory(dtcHistory)

    suspend fun insertDTCHistories(dtcHistories: List<DTCHistoryEntity>) = dtcHistoryDao.insertDTCHistories(
        dtcHistories
    )

    suspend fun updateDTCHistory(dtcHistory: DTCHistoryEntity) = dtcHistoryDao.updateDTCHistory(dtcHistory)

    suspend fun deleteDTCHistory(dtcHistory: DTCHistoryEntity) = dtcHistoryDao.deleteDTCHistory(dtcHistory)

    suspend fun deleteDTCHistoryById(id: String) = dtcHistoryDao.deleteDTCHistoryById(id)

    suspend fun deleteDTCHistoryByVin(vin: String) = dtcHistoryDao.deleteDTCHistoryByVin(vin)

    suspend fun deleteDTCHistoryByDiagnosticHistoryId(diagnosticHistoryId: String) = dtcHistoryDao.deleteDTCHistoryByDiagnosticHistoryId(
        diagnosticHistoryId
    )

    suspend fun deleteOldDTCHistory(date: Date) = dtcHistoryDao.deleteOldDTCHistory(date)

    suspend fun incrementOccurrenceCount(vin: String, dtcCode: String, date: Date) = dtcHistoryDao.incrementOccurrenceCount(
        vin,
        dtcCode,
        date
    )

    suspend fun updateDTCStatus(vin: String, dtcCode: String, status: String) = dtcHistoryDao.updateDTCStatus(
        vin,
        dtcCode,
        status
    )
}
