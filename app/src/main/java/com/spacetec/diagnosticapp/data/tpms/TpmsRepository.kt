package com.spacetec.diagnosticapp.data.tpms

import java.util.Calendar
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository for managing TPMS data operations
 * Provides a clean API for the presentation layer
 */
@Singleton
class TpmsRepository @Inject constructor(
    private val tpmsDao: TpmsDao
) {

    // Reading operations
    suspend fun insertReading(reading: TpmsReading): Long = withContext(Dispatchers.IO) {
        tpmsDao.insertReading(reading)
    }

    suspend fun insertReadings(readings: List<TpmsReading>) = withContext(Dispatchers.IO) {
        tpmsDao.insertReadings(readings)
    }

    suspend fun insertReadingWithAlerts(reading: TpmsReading, vehicleId: String): Long = withContext(Dispatchers.IO) {
        val configuration = tpmsDao.getConfiguration(vehicleId)
            ?: throw IllegalStateException("No configuration found for vehicle: $vehicleId")

        tpmsDao.insertReadingWithAlertCheck(reading, configuration)
    }

    suspend fun getLatestReadingBySensor(sensorId: String): TpmsReading? = withContext(Dispatchers.IO) {
        tpmsDao.getLatestReadingBySensor(sensorId)
    }

    fun getReadingsByVehicle(vehicleId: String): Flow<List<TpmsReading>> {
        return tpmsDao.getReadingsByVehicle(vehicleId)
    }

    suspend fun getReadingHistory(
        vehicleId: String,
        days: Int = 7
    ): List<TpmsReading> = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        val endDate = calendar.time
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val startDate = calendar.time

        tpmsDao.getReadingsByVehicleAndDateRange(vehicleId, startDate, endDate)
    }

    suspend fun getReadingsByPosition(
        position: TirePosition,
        vehicleId: String,
        limit: Int = 100
    ): List<TpmsReading> = withContext(Dispatchers.IO) {
        tpmsDao.getReadingsByPosition(position, vehicleId, limit)
    }

    fun getLatestReadingsForAllSensors(vehicleId: String): Flow<List<TpmsReading>> {
        return tpmsDao.getLatestReadingsForAllSensors(vehicleId)
    }

    // Sensor operations
    suspend fun insertSensor(sensor: TpmsSensor) = withContext(Dispatchers.IO) {
        tpmsDao.insertSensor(sensor)
    }

    suspend fun insertSensors(sensors: List<TpmsSensor>) = withContext(Dispatchers.IO) {
        tpmsDao.insertSensors(sensors)
    }

    suspend fun updateSensor(sensor: TpmsSensor) = withContext(Dispatchers.IO) {
        tpmsDao.updateSensor(sensor)
    }

    fun getActiveSensors(vehicleId: String): Flow<List<TpmsSensor>> {
        return tpmsDao.getActiveSensorsByVehicle(vehicleId)
    }

    suspend fun getSensorById(sensorId: String): TpmsSensor? = withContext(Dispatchers.IO) {
        tpmsDao.getSensorById(sensorId)
    }

    suspend fun deactivateSensor(sensorId: String) = withContext(Dispatchers.IO) {
        tpmsDao.updateSensorStatus(sensorId, false)
    }

    suspend fun activateSensor(sensorId: String) = withContext(Dispatchers.IO) {
        tpmsDao.updateSensorStatus(sensorId, true)
    }

    // Configuration operations
    suspend fun insertConfiguration(configuration: TpmsConfiguration) = withContext(Dispatchers.IO) {
        tpmsDao.insertConfiguration(configuration)
    }

    suspend fun getConfiguration(vehicleId: String): TpmsConfiguration? = withContext(Dispatchers.IO) {
        tpmsDao.getConfiguration(vehicleId)
    }

    fun getConfigurationFlow(vehicleId: String): Flow<TpmsConfiguration?> {
        return tpmsDao.getConfigurationFlow(vehicleId)
    }

    suspend fun updateConfiguration(configuration: TpmsConfiguration) = withContext(Dispatchers.IO) {
        tpmsDao.updateConfiguration(configuration.copy(lastUpdated = Date()))
    }

    suspend fun createDefaultConfiguration(vehicleId: String) = withContext(Dispatchers.IO) {
        val defaultConfig = TpmsConfiguration(
            vehicleId = vehicleId,
            minPressurePsi = 30.0f,
            maxPressurePsi = 35.0f,
            maxTemperatureCelsius = 60.0f,
            lowBatteryThreshold = 20.0f,
            pressureUnit = PressureUnit.PSI,
            temperatureUnit = TemperatureUnit.CELSIUS,
            lastUpdated = Date()
        )
        tpmsDao.insertConfiguration(defaultConfig)
    }

    // Alert operations
    suspend fun insertAlert(alert: TpmsAlert): Long = withContext(Dispatchers.IO) {
        tpmsDao.insertAlert(alert)
    }

    fun getUnacknowledgedAlerts(): Flow<List<TpmsAlert>> {
        return tpmsDao.getUnacknowledgedAlerts()
    }

    fun getUnacknowledgedAlertCount(): Flow<Int> {
        return tpmsDao.getUnacknowledgedAlertCount()
    }

    suspend fun getAlertsBySensor(sensorId: String, limit: Int = 50): List<TpmsAlert> = withContext(Dispatchers.IO) {
        tpmsDao.getAlertsBySensor(sensorId, limit)
    }

    suspend fun acknowledgeAlert(alertId: Long) = withContext(Dispatchers.IO) {
        tpmsDao.acknowledgeAlert(alertId, Date())
    }

    suspend fun acknowledgeAllAlerts(alerts: List<TpmsAlert>) = withContext(Dispatchers.IO) {
        val currentTime = Date()
        alerts.forEach { alert ->
            tpmsDao.acknowledgeAlert(alert.id, currentTime)
        }
    }

    // Analytics operations
    suspend fun getAveragePressure(
        sensorId: String,
        days: Int = 7
    ): Float? = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        val endDate = calendar.time
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val startDate = calendar.time

        tpmsDao.getAveragePressure(sensorId, startDate, endDate)
    }

    suspend fun getAlertStatistics(days: Int = 30): Map<AlertType, Int> = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        val endDate = calendar.time
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val startDate = calendar.time

        val stats = mutableMapOf<AlertType, Int>()
        AlertType.values().forEach { alertType ->
            stats[alertType] = tpmsDao.getAlertCountByType(alertType, startDate, endDate)
        }
        stats
    }

    // Maintenance operations
    suspend fun cleanupOldData(daysToKeep: Int = 90) = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysToKeep)
        val cutoffDate = calendar.time

        val deletedReadings = tpmsDao.deleteOldReadings(cutoffDate)
        val deletedAlerts = tpmsDao.deleteOldAlerts(cutoffDate)

        CleanupResult(deletedReadings, deletedAlerts)
    }

    // Unit conversion utilities
    fun convertPressure(value: Float, from: PressureUnit, to: PressureUnit): Float {
        return when {
            from == to -> value
            from == PressureUnit.PSI && to == PressureUnit.BAR -> value * 0.0689476f
            from == PressureUnit.PSI && to == PressureUnit.KPA -> value * 6.89476f
            from == PressureUnit.BAR && to == PressureUnit.PSI -> value * 14.5038f
            from == PressureUnit.BAR && to == PressureUnit.KPA -> value * 100f
            from == PressureUnit.KPA && to == PressureUnit.PSI -> value * 0.145038f
            from == PressureUnit.KPA && to == PressureUnit.BAR -> value * 0.01f
            else -> value
        }
    }

    fun convertTemperature(value: Float, from: TemperatureUnit, to: TemperatureUnit): Float {
        return when {
            from == to -> value
            from == TemperatureUnit.CELSIUS && to == TemperatureUnit.FAHRENHEIT -> (value * 9 / 5) + 32
            from == TemperatureUnit.FAHRENHEIT && to == TemperatureUnit.CELSIUS -> (value - 32) * 5 / 9
            else -> value
        }
    }

    // Data validation
    fun validateReading(reading: TpmsReading): ValidationResult {
        val errors = mutableListOf<String>()

        if (reading.pressure < 0 || reading.pressure > 100) {
            errors.add("Pressure value out of range: ${reading.pressure}")
        }

        if (reading.temperature < -40 || reading.temperature > 125) {
            errors.add("Temperature value out of range: ${reading.temperature}")
        }

        if (reading.batteryLevel < 0 || reading.batteryLevel > 100) {
            errors.add("Battery level out of range: ${reading.batteryLevel}")
        }

        return if (errors.isEmpty()) {
            ValidationResult.Success
        } else {
            ValidationResult.Error(errors)
        }
    }

    // Data classes for results
    data class CleanupResult(
        val deletedReadings: Int,
        val deletedAlerts: Int
    )

    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val errors: List<String>) : ValidationResult()
    }
}
