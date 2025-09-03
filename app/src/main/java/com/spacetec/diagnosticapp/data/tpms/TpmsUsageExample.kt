package com.spacetec.diagnosticapp.data.tpms

import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first

/**
 * Example usage of TPMS Repository
 * This demonstrates how to use the TPMS database in ViewModels or Use Cases
 */
class TpmsUsageExample @Inject constructor(
    private val tpmsRepository: TpmsRepository
) {

    /**
     * Example: Setting up a new vehicle with TPMS sensors
     */
    suspend fun setupNewVehicle(vehicleId: String) {
        // Create default configuration
        tpmsRepository.createDefaultConfiguration(vehicleId)

        // Add sensors for all four tires
        val sensors = listOf(
            TpmsSensor(
                sensorId = "SENSOR_FL_$vehicleId",
                position = TirePosition.FRONT_LEFT,
                vehicleId = vehicleId,
                manufactureDate = Date(),
                isActive = true
            ),
            TpmsSensor(
                sensorId = "SENSOR_FR_$vehicleId",
                position = TirePosition.FRONT_RIGHT,
                vehicleId = vehicleId,
                manufactureDate = Date(),
                isActive = true
            ),
            TpmsSensor(
                sensorId = "SENSOR_RL_$vehicleId",
                position = TirePosition.REAR_LEFT,
                vehicleId = vehicleId,
                manufactureDate = Date(),
                isActive = true
            ),
            TpmsSensor(
                sensorId = "SENSOR_RR_$vehicleId",
                position = TirePosition.REAR_RIGHT,
                vehicleId = vehicleId,
                manufactureDate = Date(),
                isActive = true
            )
        )

        tpmsRepository.insertSensors(sensors)
    }

    /**
     * Example: Recording a new TPMS reading
     */
    suspend fun recordReading(
        sensorId: String,
        vehicleId: String,
        pressure: Float,
        temperature: Float,
        batteryLevel: Float
    ) {
        val reading = TpmsReading(
            sensorId = sensorId,
            position = TirePosition.FRONT_LEFT, // This should be determined from sensor
            pressure = pressure,
            temperature = temperature,
            batteryLevel = batteryLevel,
            timestamp = Date(),
            vehicleId = vehicleId,
            isLowPressure = pressure < 30.0f,
            isHighPressure = pressure > 35.0f,
            isHighTemperature = temperature > 60.0f,
            isLowBattery = batteryLevel < 20.0f
        )

        // Insert reading with automatic alert generation
        tpmsRepository.insertReadingWithAlerts(reading, vehicleId)
    }

    /**
     * Example: Monitoring real-time TPMS data
     */
    suspend fun monitorVehicleTpms(vehicleId: String) {
        // Monitor latest readings for all sensors
        tpmsRepository.getLatestReadingsForAllSensors(vehicleId)
            .collect { readings ->
                readings.forEach { reading ->
                    println("Sensor ${reading.sensorId}: ${reading.pressure} PSI, ${reading.temperature}°C")
                }
            }

        // Monitor unacknowledged alerts
        tpmsRepository.getUnacknowledgedAlerts()
            .collect { alerts ->
                alerts.forEach { alert ->
                    println("Alert: ${alert.alertType} - ${alert.alertMessage}")
                }
            }
    }

    /**
     * Example: Getting analytics data
     */
    suspend fun getVehicleAnalytics(vehicleId: String) {
        // Get 7-day reading history
        val history = tpmsRepository.getReadingHistory(vehicleId, 7)

        // Get alert statistics for the last 30 days
        val alertStats = tpmsRepository.getAlertStatistics(30)
        alertStats.forEach { (alertType, count) ->
            println("$alertType: $count alerts in last 30 days")
        }

        // Get average pressure for a specific sensor
        val sensors = tpmsRepository.getActiveSensors(vehicleId).first()
        sensors.forEach { sensor ->
            val avgPressure = tpmsRepository.getAveragePressure(sensor.sensorId, 7)
            println("Sensor ${sensor.sensorId} average pressure: $avgPressure PSI")
        }
    }

    /**
     * Example: Updating configuration with different units
     */
    suspend fun updateConfigurationUnits(vehicleId: String, pressureUnit: PressureUnit) {
        val currentConfig = tpmsRepository.getConfiguration(vehicleId)
        currentConfig?.let { config ->
            // Convert thresholds to new unit
            val minPressure = tpmsRepository.convertPressure(
                config.minPressurePsi,
                PressureUnit.PSI,
                pressureUnit
            )
            val maxPressure = tpmsRepository.convertPressure(
                config.maxPressurePsi,
                PressureUnit.PSI,
                pressureUnit
            )

            // Update configuration
            val updatedConfig = config.copy(
                pressureUnit = pressureUnit,
                minPressurePsi = minPressure,
                maxPressurePsi = maxPressure,
                lastUpdated = Date()
            )

            tpmsRepository.updateConfiguration(updatedConfig)
        }
    }

    /**
     * Example: Performing maintenance cleanup
     */
    suspend fun performMaintenanceCleanup() {
        // Clean up data older than 90 days
        val result = tpmsRepository.cleanupOldData(90)
        println("Cleanup complete: ${result.deletedReadings} readings and ${result.deletedAlerts} alerts deleted")
    }

    /**
     * Example: Validating incoming TPMS data
     */
    fun validateIncomingReading(reading: TpmsReading): Boolean {
        return when (val result = tpmsRepository.validateReading(reading)) {
            is TpmsRepository.ValidationResult.Success -> {
                println("Reading is valid")
                true
            }
            is TpmsRepository.ValidationResult.Error -> {
                println("Validation errors: ${result.errors.joinToString()}")
                false
            }
        }
    }
}
