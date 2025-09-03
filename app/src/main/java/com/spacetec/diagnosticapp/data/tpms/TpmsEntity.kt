package com.spacetec.diagnosticapp.data.tpms

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Entity representing a TPMS (Tire Pressure Monitoring System) reading
 */
@Entity(tableName = "tpms_readings")
data class TpmsReading(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sensorId: String,
    val position: TirePosition,
    val pressure: Float, // in PSI
    val temperature: Float, // in Celsius
    val batteryLevel: Float, // percentage 0-100
    val timestamp: Date,
    val vehicleId: String? = null,
    val isLowPressure: Boolean = false,
    val isHighPressure: Boolean = false,
    val isHighTemperature: Boolean = false,
    val isLowBattery: Boolean = false
)

/**
 * Entity representing TPMS sensor configuration
 */
@Entity(tableName = "tpms_sensors")
data class TpmsSensor(
    @PrimaryKey
    val sensorId: String,
    val position: TirePosition,
    val vehicleId: String,
    val manufactureDate: Date? = null,
    val lastReplacedDate: Date? = null,
    val isActive: Boolean = true
)

/**
 * Entity representing TPMS configuration settings
 */
@Entity(tableName = "tpms_configurations")
data class TpmsConfiguration(
    @PrimaryKey
    val vehicleId: String,
    val minPressurePsi: Float = 30.0f,
    val maxPressurePsi: Float = 35.0f,
    val maxTemperatureCelsius: Float = 60.0f,
    val lowBatteryThreshold: Float = 20.0f,
    val pressureUnit: PressureUnit = PressureUnit.PSI,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val lastUpdated: Date
)

/**
 * Entity representing TPMS alert history
 */
@Entity(tableName = "tpms_alerts")
data class TpmsAlert(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sensorId: String,
    val alertType: AlertType,
    val alertMessage: String,
    val alertValue: Float,
    val timestamp: Date,
    val isAcknowledged: Boolean = false,
    val acknowledgedAt: Date? = null
)

/**
 * Enum for tire positions
 */
enum class TirePosition {
    FRONT_LEFT,
    FRONT_RIGHT,
    REAR_LEFT,
    REAR_RIGHT,
    SPARE
}

/**
 * Enum for pressure units
 */
enum class PressureUnit {
    PSI,
    BAR,
    KPA
}

/**
 * Enum for temperature units
 */
enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT
}

/**
 * Enum for alert types
 */
enum class AlertType {
    LOW_PRESSURE,
    HIGH_PRESSURE,
    HIGH_TEMPERATURE,
    LOW_BATTERY,
    SENSOR_FAULT,
    RAPID_PRESSURE_LOSS
}
