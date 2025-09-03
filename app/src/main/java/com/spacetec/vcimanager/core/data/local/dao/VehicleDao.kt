package com.spacetec.vcimanager.core.data.local.dao

import androidx.room.*
import com.spacetec.vcimanager.core.data.local.entities.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId")
    suspend fun getVehicleById(vehicleId: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE userId = :userId")
    fun getVehiclesByUserId(userId: Long): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE isActive = 1")
    fun getActiveVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE vin = :vin LIMIT 1")
    suspend fun getVehicleByVin(vin: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicles(vehicles: List<VehicleEntity>): List<Long>

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE id = :vehicleId")
    suspend fun deleteVehicleById(vehicleId: Long)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAllVehicles()

    @Query("UPDATE vehicles SET lastConnectedAt = :timestamp WHERE id = :vehicleId")
    suspend fun updateLastConnectedTime(vehicleId: Long, timestamp: Long)

    @Query("UPDATE vehicles SET isActive = :isActive WHERE id = :vehicleId")
    suspend fun updateVehicleActiveStatus(vehicleId: Long, isActive: Boolean)

    @Transaction
    suspend fun replaceAllVehicles(vehicles: List<VehicleEntity>) {
        deleteAllVehicles()
        insertVehicles(vehicles)
    }
}
