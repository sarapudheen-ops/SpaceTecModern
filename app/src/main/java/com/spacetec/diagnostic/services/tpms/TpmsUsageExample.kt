package com.spacetec.diagnostic.services.tpms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Example ViewModel demonstrating TPMS Service usage
 * This shows how to integrate the TPMS service in your UI layer
 */
@HiltViewModel
class TpmsViewModel @Inject constructor(
    private val tpmsService: TpmsService,
    private val tpmsRepository: TpmsRepository
) : ViewModel() {

    // UI State
    data class TpmsUiState(
        val isScanning: Boolean = false,
        val activeSensors: List<TpmsService.TpmsSensor> = emptyList(),
        val currentReadings: Map<String, TpmsService.TpmsReading> = emptyMap(),
        val alerts: List<TpmsRepository.TpmsAlert> = emptyList(),
        val selectedFrequency: Float = TpmsService.FREQUENCY_433_MHZ,
        val error: String? = null
    )

    private val _uiState = MutableStateFlow(TpmsUiState())
    val uiState: StateFlow<TpmsUiState> = _uiState.asStateFlow()

    init {
        // Observe active sensors
        viewModelScope.launch {
            tpmsService.activeSensors.collect { sensors ->
                _uiState.value = _uiState.value.copy(activeSensors = sensors)
            }
        }

        // Observe current readings
        viewModelScope.launch {
            tpmsService.lastReadings.collect { readings ->
                _uiState.value = _uiState.value.copy(currentReadings = readings)

                // Check for alerts
                checkAlerts(readings.values.toList())
            }
        }

        // Observe scanning state
        viewModelScope.launch {
            tpmsService.isScanning.collect { isScanning ->
                _uiState.value = _uiState.value.copy(isScanning = isScanning)
            }
        }
    }

    /**
     * Example: Activate all sensors
     */
    fun activateAllSensors() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(error = null)

                val results = tpmsService.activateAllSensors(
                    frequency = _uiState.value.selectedFrequency,
                    includeSpare = false
                )

                // Log results
                results.forEach { (position, result) ->
                    if (result.success) {
                        println("Successfully activated sensor at $position: ${result.sensorId}")
                    } else {
                        println("Failed to activate sensor at $position: ${result.errorMessage}")
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to activate sensors: ${e.message}"
                )
            }
        }
    }

    /**
     * Example: Start continuous sensor reading
     */
    fun startSensorReading() {
        viewModelScope.launch {
            try {
                tpmsService.startSensorReading().collect { reading ->
                    // Save reading to history
                    val sensor = _uiState.value.activeSensors.find { it.id == reading.sensorId }
                    sensor?.let {
                        tpmsRepository.saveSensorReading(
                            sensorId = reading.sensorId,
                            position = it.position,
                            reading = reading
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error reading sensors: ${e.message}"
                )
            }
        }
    }

    /**
     * Example: Stop sensor reading
     */
    fun stopSensorReading() {
        tpmsService.stopSensorReading()
    }

    /**
     * Example: Program a new sensor
     */
    fun programNewSensor(position: TpmsService.WheelPosition) {
        viewModelScope.launch {
            try {
                // Get vehicle config (mock in this example)
                val vehicleConfig = tpmsService.getVehicleTpmsConfig(
                    mapOf("VIN" to "1HGCM82633A123456")
                )

                vehicleConfig?.let { config ->
                    val success = tpmsService.programSensor(
                        sensorId = "NEW-SENSOR-001",
                        position = position,
                        vehicleConfig = config
                    )

                    if (success) {
                        println("Successfully programmed new sensor")
                    } else {
                        _uiState.value = _uiState.value.copy(
                            error = "Failed to program sensor"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error programming sensor: ${e.message}"
                )
            }
        }
    }

    /**
     * Example: Decode raw TPMS data
     */
    fun decodeRawData(rawData: ByteArray) {
        val reading = tpmsService.decodeTpmsData(rawData)
        reading?.let {
            println("Decoded TPMS data: $it")
        }
    }

    /**
     * Example: Enable mock mode for testing
     */
    fun enableMockMode() {
        tpmsService.setMockMode(true)
        tpmsService.generateTestData()
    }

    /**
     * Example: Update alert settings
     */
    fun updateAlertSettings(settings: TpmsRepository.AlertSettings) {
        viewModelScope.launch {
            tpmsRepository.saveAlertSettings(settings)
        }
    }

    /**
     * Example: Get pressure trend
     */
    fun checkPressureTrend(position: TpmsService.WheelPosition) {
        viewModelScope.launch {
            val trend = tpmsRepository.getPressureTrend(position, hours = 24)
            println("Pressure trend for $position: $trend")

            val lossRate = tpmsRepository.calculatePressureLossRate(position, days = 7)
            lossRate?.let {
                println("Average pressure loss rate: $it PSI/day")
            }
        }
    }

    private suspend fun checkAlerts(readings: List<TpmsService.TpmsReading>) {
        val allAlerts = mutableListOf<TpmsRepository.TpmsAlert>()

        readings.forEach { reading ->
            val alerts = tpmsRepository.checkAlerts(reading)
            allAlerts.addAll(alerts)
        }

        _uiState.value = _uiState.value.copy(alerts = allAlerts)
    }

    /**
     * Example: Set frequency for sensor activation
     */
    fun setFrequency(frequency: Float) {
        _uiState.value = _uiState.value.copy(selectedFrequency = frequency)
    }

    /**
     * Example: Get sensor history for a position
     */
    fun getSensorHistory(position: TpmsService.WheelPosition) {
        viewModelScope.launch {
            val history = tpmsRepository.getSensorHistoryForPosition(position, limit = 50)
            println("History for $position: ${history.size} entries")

            // You can use this history data to display charts or trends
            history.forEach { entry ->
                println("${entry.timestamp}: ${entry.pressure} PSI, ${entry.temperature}°C")
            }
        }
    }
}
