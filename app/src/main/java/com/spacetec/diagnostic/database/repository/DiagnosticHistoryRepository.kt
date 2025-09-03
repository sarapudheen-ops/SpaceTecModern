package com.spacetec.diagnostic.database.repository

import com.spacetec.diagnostic.database.dao.DiagnosticHistoryDao
import com.spacetec.diagnostic.database.entities.DiagnosticHistoryEntity
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class DiagnosticHistoryRepository @Inject constructor(
    private val diagnosticHistoryDao: DiagnosticHistoryDao
) {

    fun getAllDiagnosticHistory(): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getAllDiagnosticHistory()

    fun getDiagnosticHistoryByVin(vin: String): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryByVin(
        vin
    )

    suspend fun getDiagnosticHistoryById(id: String): DiagnosticHistoryEntity? = diagnosticHistoryDao.getDiagnosticHistoryById(
        id
    )

    fun getDiagnosticHistoryByIdFlow(id: String): Flow<DiagnosticHistoryEntity?> = diagnosticHistoryDao.getDiagnosticHistoryByIdFlow(
        id
    )

    fun getDiagnosticHistoryByVinAndDateRange(vin: String, startDate: Date, endDate: Date): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryByVinAndDateRange(
        vin,
        startDate,
        endDate
    )

    fun getDiagnosticHistoryBySeverity(severity: String): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryBySeverity(
        severity
    )

    fun getDiagnosticHistoryBySessionType(sessionType: String): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryBySessionType(
        sessionType
    )

    fun getDiagnosticHistoryByTechnician(technician: String): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryByTechnician(
        technician
    )

    fun getDiagnosticHistoryWithDTCs(): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryWithDTCs()

    fun getDiagnosticHistoryWithActiveErrors(): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getDiagnosticHistoryWithActiveErrors()

    fun getRecentDiagnosticHistoryByVin(vin: String, limit: Int = 10): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getRecentDiagnosticHistoryByVin(
        vin,
        limit
    )

    fun getRecentDiagnosticHistory(limit: Int = 10): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.getRecentDiagnosticHistory(
        limit
    )

    suspend fun getDiagnosticHistoryCountByVin(vin: String): Int = diagnosticHistoryDao.getDiagnosticHistoryCountByVin(
        vin
    )

    suspend fun getDiagnosticHistoryCount(): Int = diagnosticHistoryDao.getDiagnosticHistoryCount()

    suspend fun getAverageDiagnosticDuration(vin: String): Double? = diagnosticHistoryDao.getAverageDiagnosticDuration(
        vin
    )

    suspend fun getTotalDTCCount(vin: String): Int? = diagnosticHistoryDao.getTotalDTCCount(vin)

    fun searchDiagnosticHistory(vin: String, query: String): Flow<List<DiagnosticHistoryEntity>> = diagnosticHistoryDao.searchDiagnosticHistory(
        vin,
        query
    )

    suspend fun insertDiagnosticHistory(history: DiagnosticHistoryEntity) = diagnosticHistoryDao.insertDiagnosticHistory(
        history
    )

    suspend fun insertDiagnosticHistories(histories: List<DiagnosticHistoryEntity>) = diagnosticHistoryDao.insertDiagnosticHistories(
        histories
    )

    suspend fun updateDiagnosticHistory(history: DiagnosticHistoryEntity) = diagnosticHistoryDao.updateDiagnosticHistory(
        history
    )

    suspend fun deleteDiagnosticHistory(history: DiagnosticHistoryEntity) = diagnosticHistoryDao.deleteDiagnosticHistory(
        history
    )

    suspend fun deleteDiagnosticHistoryById(id: String) = diagnosticHistoryDao.deleteDiagnosticHistoryById(id)

    suspend fun deleteDiagnosticHistoryByVin(vin: String) = diagnosticHistoryDao.deleteDiagnosticHistoryByVin(vin)

    suspend fun deleteOldDiagnosticHistory(date: Date) = diagnosticHistoryDao.deleteOldDiagnosticHistory(date)
}
