package com.spacetec.diagnostic.database.repository

import com.spacetec.diagnostic.database.dao.VehicleDao
import com.spacetec.diagnostic.database.entities.VehicleEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class VehicleRepository @Inject constructor(
    private val vehicleDao: VehicleDao
) {

    fun getAllVehicles(): Flow<List<VehicleEntity>> = vehicleDao.getAllVehicles()

    suspend fun getVehicleByVin(vin: String): VehicleEntity? = vehicleDao.getVehicleByVin(vin)

    fun getVehicleByVinFlow(vin: String): Flow<VehicleEntity?> = vehicleDao.getVehicleByVinFlow(vin)

    fun getVehiclesByMake(make: String): Flow<List<VehicleEntity>> = vehicleDao.getVehiclesByMake(make)

    fun getVehiclesByMakeAndModel(make: String, model: String): Flow<List<VehicleEntity>> = vehicleDao.getVehiclesByMakeAndModel(
        make,
        model
    )

    fun getVehiclesByYearRange(startYear: Int, endYear: Int): Flow<List<VehicleEntity>> = vehicleDao.getVehiclesByYearRange(
        startYear,
        endYear
    )

    fun getAllMakes(): Flow<List<String>> = vehicleDao.getAllMakes()

    fun getModelsByMake(make: String): Flow<List<String>> = vehicleDao.getModelsByMake(make)

    fun getYearsByMakeAndModel(make: String, model: String): Flow<List<Int>> = vehicleDao.getYearsByMakeAndModel(
        make,
        model
    )

    fun searchVehicles(query: String): Flow<List<VehicleEntity>> = vehicleDao.searchVehicles(query)

    suspend fun getVehicleCount(): Int = vehicleDao.getVehicleCount()

    fun getRecentlyDiagnosedVehicles(limit: Int = 10): Flow<List<VehicleEntity>> = vehicleDao.getRecentlyDiagnosedVehicles(
        limit
    )

    suspend fun insertVehicle(vehicle: VehicleEntity) = vehicleDao.insertVehicle(vehicle)

    suspend fun insertVehicles(vehicles: List<VehicleEntity>) = vehicleDao.insertVehicles(vehicles)

    suspend fun updateVehicle(vehicle: VehicleEntity) = vehicleDao.updateVehicle(vehicle)

    suspend fun deleteVehicle(vehicle: VehicleEntity) = vehicleDao.deleteVehicle(vehicle)

    suspend fun deleteVehicleByVin(vin: String) = vehicleDao.deleteVehicleByVin(vin)

    suspend fun updateLastDiagnosticDate(vin: String, date: java.util.Date) = vehicleDao.updateLastDiagnosticDate(
        vin,
        date
    )

    suspend fun updateMileage(vin: String, mileage: Int) = vehicleDao.updateMileage(vin, mileage)

    suspend fun updateNotes(vin: String, notes: String) = vehicleDao.updateNotes(vin, notes)
}
