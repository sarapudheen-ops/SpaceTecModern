package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DiagnosticReportEntity
import java.util.Date
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticReportDao {

    @Query("SELECT * FROM diagnostic_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT * FROM diagnostic_reports WHERE reportId = :reportId")
    suspend fun getReportById(reportId: String): DiagnosticReportEntity?

    @Query("SELECT * FROM diagnostic_reports WHERE vin = :vin ORDER BY timestamp DESC")
    fun getReportsByVin(vin: String): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT * FROM diagnostic_reports WHERE vehicleId = :vehicleId ORDER BY timestamp DESC")
    fun getReportsByVehicle(vehicleId: String): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT * FROM diagnostic_reports WHERE customer_id = :customerId ORDER BY timestamp DESC")
    fun getReportsByCustomer(customerId: String): Flow<List<DiagnosticReportEntity>>

    @Query(
        "SELECT * FROM diagnostic_reports WHERE timestamp >= :startDate AND timestamp <= :endDate ORDER BY timestamp DESC"
    )
    fun getReportsByDateRange(startDate: Date, endDate: Date): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT * FROM diagnostic_reports WHERE is_synced = 0")
    suspend fun getUnsyncedReports(): List<DiagnosticReportEntity>

    @Query("SELECT * FROM diagnostic_reports WHERE report_status = :status ORDER BY timestamp DESC")
    fun getReportsByStatus(status: String): Flow<List<DiagnosticReportEntity>>

    @Query("SELECT COUNT(*) FROM diagnostic_reports")
    suspend fun getTotalReportCount(): Int

    @Query("SELECT COUNT(*) FROM diagnostic_reports WHERE timestamp >= :startDate")
    suspend fun getReportCountSince(startDate: Date): Int

    @Query("SELECT COUNT(DISTINCT vin) FROM diagnostic_reports")
    suspend fun getUniqueVehicleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: DiagnosticReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<DiagnosticReportEntity>)

    @Update
    suspend fun updateReport(report: DiagnosticReportEntity)

    @Query("UPDATE diagnostic_reports SET is_synced = 1, sync_timestamp = :syncTimestamp WHERE reportId = :reportId")
    suspend fun markAsSynced(reportId: String, syncTimestamp: Date)

    @Query("UPDATE diagnostic_reports SET report_status = :status WHERE reportId = :reportId")
    suspend fun updateReportStatus(reportId: String, status: String)

    @Query("UPDATE diagnostic_reports SET pdf_path = :pdfPath WHERE reportId = :reportId")
    suspend fun updatePdfPath(reportId: String, pdfPath: String)

    @Query("UPDATE diagnostic_reports SET notes = :notes WHERE reportId = :reportId")
    suspend fun updateNotes(reportId: String, notes: String)

    @Delete
    suspend fun deleteReport(report: DiagnosticReportEntity)

    @Query("DELETE FROM diagnostic_reports WHERE reportId = :reportId")
    suspend fun deleteReportById(reportId: String)

    @Query("DELETE FROM diagnostic_reports WHERE timestamp < :beforeDate")
    suspend fun deleteOldReports(beforeDate: Date)

    @Query("DELETE FROM diagnostic_reports")
    suspend fun deleteAllReports()

    // Search functionality
    @Query(
        """
        SELECT * FROM diagnostic_reports 
        WHERE vin LIKE '%' || :query || '%' 
        OR technician_name LIKE '%' || :query || '%'
        OR notes LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """
    )
    fun searchReports(query: String): Flow<List<DiagnosticReportEntity>>

    // Statistics queries
    @Query(
        """
        SELECT scan_type, COUNT(*) as count 
        FROM diagnostic_reports 
        GROUP BY scan_type
    """
    )
    suspend fun getReportCountByScanType(): List<ScanTypeCount>

    @Query(
        """
        SELECT DATE(timestamp / 1000, 'unixepoch') as date, COUNT(*) as count
        FROM diagnostic_reports
        WHERE timestamp >= :startDate
        GROUP BY date
        ORDER BY date
    """
    )
    suspend fun getDailyReportCount(startDate: Date): List<DailyReportCount>

    data class ScanTypeCount(
        val scan_type: String,
        val count: Int
    )

    data class DailyReportCount(
        val date: String,
        val count: Int
    )
}
