package com.spacetec.diagnostic.services.tpms

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for TPMS data persistence and history management
 */
@Singleton
class TpmsRepository @Inject constructor(
    private val context: Context,
    private val gson: Gson
) {
    companion object {
        private const val PREFS_NAME = "tpms_data"
        private const val KEY_SENSOR_HISTORY = "sensor_history"
        private const val KEY_VEHICLE_CONFIGS = "vehicle_configs"
        private const val KEY_ALERT_SETTINGS = "alert_settings"
        private const val MAX_HISTORY_SIZE = 1000
    }

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    data class SensorHistoryEntry(
        val sensorId: String,
        val position: TpmsService.WheelPosition,
        val pressure: Float,
        val temperature: Float,
        val batteryVoltage: Float,
        val timestamp: Date
    )

    data class AlertSettings(
        val lowPressureEnabled: Boolean = true,
        val highPressureEnabled: Boolean = true,
        val temperatureEnabled: Boolean = true,
        val batteryLowEnabled: Boolean = true,
        val lowPressureThreshold: Float = 25.0f, // PSI
        val highPressureThreshold: Float = 45.0f, // PSI
        val temperatureThreshold: Float = 70.0f, // Celsius
        val batteryThreshold: Float = 2.5f // Volts
    )

    /**
     * Save sensor reading to history
     */
    suspend fun saveSensorReading(
        sensorId: String,
        position: TpmsService.WheelPosition,
        reading: TpmsService.TpmsReading
    ) = withContext(Dispatchers.IO) {
        val history = getSensorHistory().toMutableList()

        val entry = SensorHistoryEntry(
            sensorId = sensorId,
            position = position,
            pressure = reading.pressure,
            temperature = reading.temperature,
            batteryVoltage = reading.batteryVoltage,
            timestamp = reading.timestamp
        )

        history.add(0, entry) // Add to beginning

        // Trim history if too large
        if (history.size > MAX_HISTORY_SIZE) {
            history.subList(MAX_HISTORY_SIZE, history.size).clear()
        }

        val json = gson.toJson(history)
        prefs.edit().putString(KEY_SENSOR_HISTORY, json).apply()
    }

    /**
     * Get sensor history
     */
    suspend fun getSensorHistory(): List<SensorHistoryEntry> = withContext(Dispatchers.IO) {
        val json = prefs.getString(KEY_SENSOR_HISTORY, null) ?: return@withContext emptyList()

        val type = object : TypeToken<List<SensorHistoryEntry>>() {}.type
        return@withContext try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Get sensor history for specific position
     */
    suspend fun getSensorHistoryForPosition(
        position: TpmsService.WheelPosition,
        limit: Int = 100
    ): List<SensorHistoryEntry> = withContext(Dispatchers.IO) {
        getSensorHistory()
            .filter { it.position == position }
            .take(limit)
    }

    /**
     * Save vehicle configuration
     */
    suspend fun saveVehicleConfig(
        vin: String,
        config: TpmsService.VehicleTpmsConfig
    ) = withContext(Dispatchers.IO) {
        val configs = getVehicleConfigs().toMutableMap()
        configs[vin] = config

        val json = gson.toJson(configs)
        prefs.edit().putString(KEY_VEHICLE_CONFIGS, json).apply()
    }

    /**
     * Get vehicle configuration
     */
    suspend fun getVehicleConfig(vin: String): TpmsService.VehicleTpmsConfig? = withContext(Dispatchers.IO) {
        getVehicleConfigs()[vin]
    }

    /**
     * Get all vehicle configurations
     */
    private suspend fun getVehicleConfigs(): Map<String, TpmsService.VehicleTpmsConfig> = withContext(Dispatchers.IO) {
        val json = prefs.getString(KEY_VEHICLE_CONFIGS, null) ?: return@withContext emptyMap()

        val type = object : TypeToken<Map<String, TpmsService.VehicleTpmsConfig>>() {}.type
        return@withContext try {
            gson.fromJson(json, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /**
     * Save alert settings
     */
    suspend fun saveAlertSettings(settings: AlertSettings) = withContext(Dispatchers.IO) {
        val json = gson.toJson(settings)
        prefs.edit().putString(KEY_ALERT_SETTINGS, json).apply()
    }

    /**
     * Get alert settings
     */
    suspend fun getAlertSettings(): AlertSettings = withContext(Dispatchers.IO) {
        val json = prefs.getString(KEY_ALERT_SETTINGS, null) ?: return@withContext AlertSettings()

        return@withContext try {
            gson.fromJson(json, AlertSettings::class.java) ?: AlertSettings()
        } catch (e: Exception) {
            AlertSettings()
        }
    }

    /**
     * Check if reading triggers any alerts
     */
    suspend fun checkAlerts(
        reading: TpmsService.TpmsReading,
        settings: AlertSettings? = null
    ): List<TpmsAlert> = withContext(Dispatchers.IO) {
        val alertSettings = settings ?: getAlertSettings()
        val alerts = mutableListOf<TpmsAlert>()

        if (alertSettings.lowPressureEnabled && reading.pressure < alertSettings.lowPressureThreshold) {
            alerts.add(
                TpmsAlert(
                    type = AlertType.LOW_PRESSURE,
                    sensorId = reading.sensorId,
                    value = reading.pressure,
                    threshold = alertSettings.lowPressureThreshold,
                    message = "Low tire pressure: ${reading.pressure} PSI"
                )
            )
        }

        if (alertSettings.highPressureEnabled && reading.pressure > alertSettings.highPressureThreshold) {
            alerts.add(
                TpmsAlert(
                    type = AlertType.HIGH_PRESSURE,
                    sensorId = reading.sensorId,
                    value = reading.pressure,
                    threshold = alertSettings.highPressureThreshold,
                    message = "High tire pressure: ${reading.pressure} PSI"
                )
            )
        }

        if (alertSettings.temperatureEnabled && reading.temperature > alertSettings.temperatureThreshold) {
            alerts.add(
                TpmsAlert(
                    type = AlertType.HIGH_TEMPERATURE,
                    sensorId = reading.sensorId,
                    value = reading.temperature,
                    threshold = alertSettings.temperatureThreshold,
                    message = "High tire temperature: ${reading.temperature}°C"
                )
            )
        }

        if (alertSettings.batteryLowEnabled && reading.batteryVoltage < alertSettings.batteryThreshold) {
            alerts.add(
                TpmsAlert(
                    type = AlertType.LOW_BATTERY,
                    sensorId = reading.sensorId,
                    value = reading.batteryVoltage,
                    threshold = alertSettings.batteryThreshold,
                    message = "Low sensor battery: ${reading.batteryVoltage}V"
                )
            )
        }

        return@withContext alerts
    }

    /**
     * Get pressure trend for a sensor
     */
    suspend fun getPressureTrend(
        position: TpmsService.WheelPosition,
        hours: Int = 24
    ): PressureTrend = withContext(Dispatchers.IO) {
        val cutoffTime = Date(System.currentTimeMillis() - (hours * 60 * 60 * 1000))
        val history = getSensorHistoryForPosition(position)
            .filter { it.timestamp.after(cutoffTime) }
            .sortedBy { it.timestamp }

        if (history.size < 2) {
            return@withContext PressureTrend.STABLE
        }

        val firstPressure = history.first().pressure
        val lastPressure = history.last().pressure
        val difference = lastPressure - firstPressure

        return@withContext when {
            difference > 2.0f -> PressureTrend.INCREASING
            difference < -2.0f -> PressureTrend.DECREASING
            else -> PressureTrend.STABLE
        }
    }

    /**
     * Calculate average pressure loss rate
     */
    suspend fun calculatePressureLossRate(
        position: TpmsService.WheelPosition,
        days: Int = 30
    ): Float? = withContext(Dispatchers.IO) {
        val cutoffTime = Date(System.currentTimeMillis() - (days * 24 * 60 * 60 * 1000L))
        val history = getSensorHistoryForPosition(position)
            .filter { it.timestamp.after(cutoffTime) }
            .sortedBy { it.timestamp }

        if (history.size < 2) {
            return@withContext null
        }

        val firstEntry = history.first()
        val lastEntry = history.last()

        val pressureDiff = lastEntry.pressure - firstEntry.pressure
        val timeDiffDays = (lastEntry.timestamp.time - firstEntry.timestamp.time) / (1000 * 60 * 60 * 24).toFloat()

        return@withContext if (timeDiffDays > 0) {
            pressureDiff / timeDiffDays // PSI per day
        } else {
            null
        }
    }

    /**
     * Clear all history
     */
    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_SENSOR_HISTORY).apply()
    }

    enum class AlertType {
        LOW_PRESSURE,
        HIGH_PRESSURE,
        HIGH_TEMPERATURE,
        LOW_BATTERY,
        RAPID_PRESSURE_LOSS,
        SENSOR_FAULT
    }

    data class TpmsAlert(
        val type: AlertType,
        val sensorId: String,
        val value: Float,
        val threshold: Float,
        val message: String,
        val timestamp: Date = Date()
    )

    enum class PressureTrend {
        INCREASING,
        DECREASING,
        STABLE
    }
}
