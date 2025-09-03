package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {

    @Query("SELECT * FROM vehicles ORDER BY lastDiagnosticDate DESC")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE vin = :vin")
    suspend fun getVehicleByVin(vin: String): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE vin = :vin")
    fun getVehicleByVinFlow(vin: String): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE make = :make ORDER BY model, year")
    fun getVehiclesByMake(make: String): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE make = :make AND model = :model ORDER BY year")
    fun getVehiclesByMakeAndModel(make: String, model: String): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE year >= :startYear AND year <= :endYear ORDER BY year")
    fun getVehiclesByYearRange(startYear: Int, endYear: Int): Flow<List<VehicleEntity>>

    @Query("SELECT DISTINCT make FROM vehicles ORDER BY make")
    fun getAllMakes(): Flow<List<String>>

    @Query("SELECT DISTINCT model FROM vehicles WHERE make = :make ORDER BY model")
    fun getModelsByMake(make: String): Flow<List<String>>

    @Query("SELECT DISTINCT year FROM vehicles WHERE make = :make AND model = :model ORDER BY year")
    fun getYearsByMakeAndModel(make: String, model: String): Flow<List<Int>>

    @Query(
        "SELECT * FROM vehicles WHERE ownerName LIKE '%' || :query || '%' OR licenseNumber LIKE '%' || :query || '%' OR vin LIKE '%' || :query || '%'"
    )
    fun searchVehicles(query: String): Flow<List<VehicleEntity>>

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun getVehicleCount(): Int

    @Query("SELECT * FROM vehicles WHERE lastDiagnosticDate IS NOT NULL ORDER BY lastDiagnosticDate DESC LIMIT :limit")
    fun getRecentlyDiagnosedVehicles(limit: Int = 10): Flow<List<VehicleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicles(vehicles: List<VehicleEntity>)

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE vin = :vin")
    suspend fun deleteVehicleByVin(vin: String)

    @Query("UPDATE vehicles SET lastDiagnosticDate = :date WHERE vin = :vin")
    suspend fun updateLastDiagnosticDate(vin: String, date: java.util.Date)

    @Query("UPDATE vehicles SET mileage = :mileage WHERE vin = :vin")
    suspend fun updateMileage(vin: String, mileage: Int)

    @Query("UPDATE vehicles SET notes = :notes WHERE vin = :vin")
    suspend fun updateNotes(vin: String, notes: String)
}
