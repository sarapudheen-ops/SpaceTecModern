package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DiagnosticSessionEntity
import com.spacetec.diagnostic.database.relations.SessionWithDtcs
import java.util.Date
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticSessionDao {
    @Query("SELECT * FROM diagnostic_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<DiagnosticSessionEntity>>

    @Query("SELECT * FROM diagnostic_sessions WHERE vehicleVin = :vin ORDER BY startTime DESC")
    fun getSessionsForVehicle(vin: String): Flow<List<DiagnosticSessionEntity>>

    @Query("SELECT * FROM diagnostic_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): DiagnosticSessionEntity?

    @Query("SELECT * FROM diagnostic_sessions WHERE status = :status ORDER BY startTime DESC")
    fun getSessionsByStatus(status: String): Flow<List<DiagnosticSessionEntity>>

    @Insert
    suspend fun insertSession(session: DiagnosticSessionEntity): Long

    @Update
    suspend fun updateSession(session: DiagnosticSessionEntity)

    @Query("UPDATE diagnostic_sessions SET status = :status, endTime = :endTime WHERE id = :sessionId")
    suspend fun updateSessionStatus(sessionId: Long, status: String, endTime: Date)

    @Delete
    suspend fun deleteSession(session: DiagnosticSessionEntity)

    @Transaction
    @Query("SELECT * FROM diagnostic_sessions WHERE id = :sessionId")
    suspend fun getSessionWithDtcs(sessionId: Long): SessionWithDtcs?
}
