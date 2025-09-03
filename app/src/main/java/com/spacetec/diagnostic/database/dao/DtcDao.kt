package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DtcEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DtcDao {
    @Query("SELECT * FROM dtc_codes WHERE sessionId = :sessionId ORDER BY severity, detectedAt DESC")
    fun getDtcsForSession(sessionId: Long): Flow<List<DtcEntity>>

    @Query("SELECT * FROM dtc_codes WHERE sessionId = :sessionId AND status = :status")
    fun getDtcsByStatus(sessionId: Long, status: String): Flow<List<DtcEntity>>

    @Query("SELECT * FROM dtc_codes WHERE code = :code ORDER BY detectedAt DESC LIMIT 1")
    suspend fun getMostRecentDtcByCode(code: String): DtcEntity?

    @Insert
    suspend fun insertDtc(dtc: DtcEntity)

    @Insert
    suspend fun insertDtcs(dtcs: List<DtcEntity>)

    @Update
    suspend fun updateDtc(dtc: DtcEntity)

    @Delete
    suspend fun deleteDtc(dtc: DtcEntity)

    @Query("DELETE FROM dtc_codes WHERE sessionId = :sessionId")
    suspend fun deleteDtcsForSession(sessionId: Long)

    @Query("SELECT DISTINCT system FROM dtc_codes WHERE sessionId = :sessionId")
    suspend fun getAffectedSystemsForSession(sessionId: Long): List<String>

    @Query("SELECT COUNT(*) FROM dtc_codes WHERE sessionId = :sessionId AND severity = :severity")
    suspend fun getDtcCountBySeverity(sessionId: Long, severity: String): Int
}
