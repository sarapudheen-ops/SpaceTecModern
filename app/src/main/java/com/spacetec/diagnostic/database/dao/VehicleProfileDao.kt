package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.VehicleProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleProfileDao {

    @Query("SELECT * FROM vehicle_profiles ORDER BY profileName")
    fun getAllVehicleProfiles(): Flow<List<VehicleProfileEntity>>

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin ORDER BY profileName")
    fun getVehicleProfilesByVin(vin: String): Flow<List<VehicleProfileEntity>>

    @Query("SELECT * FROM vehicle_profiles WHERE id = :id")
    suspend fun getVehicleProfileById(id: String): VehicleProfileEntity?

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin AND isDefault = 1")
    suspend fun getDefaultVehicleProfile(vin: String): VehicleProfileEntity?

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin AND isDefault = 1")
    fun getDefaultVehicleProfileFlow(vin: String): Flow<VehicleProfileEntity?>

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin AND isActive = 1 ORDER BY profileName")
    fun getActiveVehicleProfiles(vin: String): Flow<List<VehicleProfileEntity>>

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin AND profileName = :profileName")
    suspend fun getVehicleProfileByName(vin: String, profileName: String): VehicleProfileEntity?

    @Query("SELECT COUNT(*) FROM vehicle_profiles WHERE vehicleVin = :vin")
    suspend fun getVehicleProfileCountByVin(vin: String): Int

    @Query("SELECT * FROM vehicle_profiles WHERE vehicleVin = :vin AND profileName LIKE '%' || :query || '%'")
    fun searchVehicleProfiles(vin: String, query: String): Flow<List<VehicleProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicleProfile(profile: VehicleProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicleProfiles(profiles: List<VehicleProfileEntity>)

    @Update
    suspend fun updateVehicleProfile(profile: VehicleProfileEntity)

    @Delete
    suspend fun deleteVehicleProfile(profile: VehicleProfileEntity)

    @Query("DELETE FROM vehicle_profiles WHERE id = :id")
    suspend fun deleteVehicleProfileById(id: String)

    @Query("DELETE FROM vehicle_profiles WHERE vehicleVin = :vin")
    suspend fun deleteVehicleProfilesByVin(vin: String)

    @Query("UPDATE vehicle_profiles SET isDefault = 0 WHERE vehicleVin = :vin")
    suspend fun clearDefaultProfiles(vin: String)

    @Query("UPDATE vehicle_profiles SET isActive = :isActive WHERE id = :id")
    suspend fun setProfileActive(id: String, isActive: Boolean)

    @Transaction
    suspend fun setDefaultProfile(vin: String, profileId: String) {
        clearDefaultProfiles(vin)
        val profile = getVehicleProfileById(profileId)
        profile?.let {
            updateVehicleProfile(it.copy(isDefault = true))
        }
    }
}
