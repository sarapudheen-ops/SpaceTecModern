package com.spacetec.diagnosticapp.data.tpms

import androidx.room.*
import java.util.Date
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for TPMS-related database operations
 */
@Dao
interface TpmsDao {

    // TPMS Readings operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: TpmsReading): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<TpmsReading>)

    @Query("SELECT * FROM tpms_readings WHERE sensorId = :sensorId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestReadingBySensor(sensorId: String): TpmsReading?

    @Query("SELECT * FROM tpms_readings WHERE vehicleId = :vehicleId ORDER BY timestamp DESC")
    fun getReadingsByVehicle(vehicleId: String): Flow<List<TpmsReading>>

    @Query(
        "SELECT * FROM tpms_readings WHERE vehicleId = :vehicleId AND timestamp BETWEEN :startDate AND :endDate ORDER BY timestamp DESC"
    )
    suspend fun getReadingsByVehicleAndDateRange(vehicleId: String, startDate: Date, endDate: Date): List<TpmsReading>

    @Query(
        "SELECT * FROM tpms_readings WHERE position = :position AND vehicleId = :vehicleId ORDER BY timestamp DESC LIMIT :limit"
    )
    suspend fun getReadingsByPosition(position: TirePosition, vehicleId: String, limit: Int = 100): List<TpmsReading>

    @Query("DELETE FROM tpms_readings WHERE timestamp < :beforeDate")
    suspend fun deleteOldReadings(beforeDate: Date): Int

    // TPMS Sensors operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensor(sensor: TpmsSensor)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensors(sensors: List<TpmsSensor>)

    @Update
    suspend fun updateSensor(sensor: TpmsSensor)

    @Query("SELECT * FROM tpms_sensors WHERE vehicleId = :vehicleId AND isActive = 1")
    fun getActiveSensorsByVehicle(vehicleId: String): Flow<List<TpmsSensor>>

    @Query("SELECT * FROM tpms_sensors WHERE sensorId = :sensorId")
    suspend fun getSensorById(sensorId: String): TpmsSensor?

    @Query("UPDATE tpms_sensors SET isActive = :isActive WHERE sensorId = :sensorId")
    suspend fun updateSensorStatus(sensorId: String, isActive: Boolean)

    // TPMS Configuration operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfiguration(configuration: TpmsConfiguration)

    @Query("SELECT * FROM tpms_configurations WHERE vehicleId = :vehicleId")
    suspend fun getConfiguration(vehicleId: String): TpmsConfiguration?

    @Query("SELECT * FROM tpms_configurations WHERE vehicleId = :vehicleId")
    fun getConfigurationFlow(vehicleId: String): Flow<TpmsConfiguration?>

    @Update
    suspend fun updateConfiguration(configuration: TpmsConfiguration)

    // TPMS Alerts operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: TpmsAlert): Long

    @Query("SELECT * FROM tpms_alerts WHERE isAcknowledged = 0 ORDER BY timestamp DESC")
    fun getUnacknowledgedAlerts(): Flow<List<TpmsAlert>>

    @Query("SELECT * FROM tpms_alerts WHERE sensorId = :sensorId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getAlertsBySensor(sensorId: String, limit: Int = 50): List<TpmsAlert>

    @Query("UPDATE tpms_alerts SET isAcknowledged = 1, acknowledgedAt = :acknowledgedAt WHERE id = :alertId")
    suspend fun acknowledgeAlert(alertId: Long, acknowledgedAt: Date)

    @Query("SELECT COUNT(*) FROM tpms_alerts WHERE isAcknowledged = 0")
    fun getUnacknowledgedAlertCount(): Flow<Int>

    @Query("DELETE FROM tpms_alerts WHERE timestamp < :beforeDate")
    suspend fun deleteOldAlerts(beforeDate: Date): Int

    // Complex queries
    @Query(
        """
        SELECT r.* FROM tpms_readings r
        INNER JOIN (
            SELECT sensorId, MAX(timestamp) as maxTime
            FROM tpms_readings
            WHERE vehicleId = :vehicleId
            GROUP BY sensorId
        ) latest ON r.sensorId = latest.sensorId AND r.timestamp = latest.maxTime
        WHERE r.vehicleId = :vehicleId
    """
    )
    fun getLatestReadingsForAllSensors(vehicleId: String): Flow<List<TpmsReading>>

    @Query(
        """
        SELECT AVG(pressure) as avgPressure FROM tpms_readings
        WHERE sensorId = :sensorId
        AND timestamp BETWEEN :startDate AND :endDate
    """
    )
    suspend fun getAveragePressure(sensorId: String, startDate: Date, endDate: Date): Float?

    @Query(
        """
        SELECT COUNT(*) FROM tpms_alerts
        WHERE alertType = :alertType
        AND timestamp BETWEEN :startDate AND :endDate
    """
    )
    suspend fun getAlertCountByType(alertType: AlertType, startDate: Date, endDate: Date): Int

    @Transaction
    suspend fun insertReadingWithAlertCheck(reading: TpmsReading, configuration: TpmsConfiguration): Long {
        val readingId = insertReading(reading)

        // Check for alerts
        val alerts = mutableListOf<TpmsAlert>()

        if (reading.pressure < configuration.minPressurePsi) {
            alerts.add(
                TpmsAlert(
                    sensorId = reading.sensorId,
                    alertType = AlertType.LOW_PRESSURE,
                    alertMessage = "Low pressure detected: ${reading.pressure} PSI",
                    alertValue = reading.pressure,
                    timestamp = reading.timestamp
                )
            )
        }

        if (reading.pressure > configuration.maxPressurePsi) {
            alerts.add(
                TpmsAlert(
                    sensorId = reading.sensorId,
                    alertType = AlertType.HIGH_PRESSURE,
                    alertMessage = "High pressure detected: ${reading.pressure} PSI",
                    alertValue = reading.pressure,
                    timestamp = reading.timestamp
                )
            )
        }

        if (reading.temperature > configuration.maxTemperatureCelsius) {
            alerts.add(
                TpmsAlert(
                    sensorId = reading.sensorId,
                    alertType = AlertType.HIGH_TEMPERATURE,
                    alertMessage = "High temperature detected: ${reading.temperature}°C",
                    alertValue = reading.temperature,
                    timestamp = reading.timestamp
                )
            )
        }

        if (reading.batteryLevel < configuration.lowBatteryThreshold) {
            alerts.add(
                TpmsAlert(
                    sensorId = reading.sensorId,
                    alertType = AlertType.LOW_BATTERY,
                    alertMessage = "Low battery detected: ${reading.batteryLevel}%",
                    alertValue = reading.batteryLevel,
                    timestamp = reading.timestamp
                )
            )
        }

        alerts.forEach { insertAlert(it) }

        return readingId
    }
}
