package com.spacetec.diagnostic.database.repository

import com.spacetec.diagnostic.database.dao.VehicleProfileDao
import com.spacetec.diagnostic.database.entities.VehicleProfileEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class VehicleProfileRepository @Inject constructor(
    private val vehicleProfileDao: VehicleProfileDao
) {

    fun getAllVehicleProfiles(): Flow<List<VehicleProfileEntity>> = vehicleProfileDao.getAllVehicleProfiles()

    fun getVehicleProfilesByVin(vin: String): Flow<List<VehicleProfileEntity>> = vehicleProfileDao.getVehicleProfilesByVin(
        vin
    )

    suspend fun getVehicleProfileById(id: String): VehicleProfileEntity? = vehicleProfileDao.getVehicleProfileById(id)

    suspend fun getDefaultVehicleProfile(vin: String): VehicleProfileEntity? = vehicleProfileDao.getDefaultVehicleProfile(
        vin
    )

    fun getDefaultVehicleProfileFlow(vin: String): Flow<VehicleProfileEntity?> = vehicleProfileDao.getDefaultVehicleProfileFlow(
        vin
    )

    fun getActiveVehicleProfiles(vin: String): Flow<List<VehicleProfileEntity>> = vehicleProfileDao.getActiveVehicleProfiles(
        vin
    )

    suspend fun getVehicleProfileByName(vin: String, profileName: String): VehicleProfileEntity? = vehicleProfileDao.getVehicleProfileByName(
        vin,
        profileName
    )

    suspend fun getVehicleProfileCountByVin(vin: String): Int = vehicleProfileDao.getVehicleProfileCountByVin(vin)

    fun searchVehicleProfiles(vin: String, query: String): Flow<List<VehicleProfileEntity>> = vehicleProfileDao.searchVehicleProfiles(
        vin,
        query
    )

    suspend fun insertVehicleProfile(profile: VehicleProfileEntity) = vehicleProfileDao.insertVehicleProfile(profile)

    suspend fun insertVehicleProfiles(profiles: List<VehicleProfileEntity>) = vehicleProfileDao.insertVehicleProfiles(
        profiles
    )

    suspend fun updateVehicleProfile(profile: VehicleProfileEntity) = vehicleProfileDao.updateVehicleProfile(profile)

    suspend fun deleteVehicleProfile(profile: VehicleProfileEntity) = vehicleProfileDao.deleteVehicleProfile(profile)

    suspend fun deleteVehicleProfileById(id: String) = vehicleProfileDao.deleteVehicleProfileById(id)

    suspend fun deleteVehicleProfilesByVin(vin: String) = vehicleProfileDao.deleteVehicleProfilesByVin(vin)

    suspend fun clearDefaultProfiles(vin: String) = vehicleProfileDao.clearDefaultProfiles(vin)

    suspend fun setProfileActive(id: String, isActive: Boolean) = vehicleProfileDao.setProfileActive(id, isActive)

    suspend fun setDefaultProfile(vin: String, profileId: String) = vehicleProfileDao.setDefaultProfile(vin, profileId)
}
