package com.spacetec.diagnostic.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spacetec.diagnostic.services.battery.BatteryTestingService
import com.spacetec.diagnostic.services.battery.BatteryTestingService.BatteryInfo
import com.spacetec.diagnostic.services.battery.BatteryTestingService.BatteryTestResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class BatteryTestViewModel @Inject constructor(
    private val batteryTestingService: BatteryTestingService
) : ViewModel() {

    data class BatteryTestState(
        val isLoading: Boolean = false,
        val batteryInfo: BatteryInfo? = null,
        val testResult: BatteryTestResult? = null,
        val error: String? = null,
        val testHistory: List<BatteryTestResult> = emptyList()
    )

    private val _state = MutableStateFlow(BatteryTestState())
    val state: StateFlow<BatteryTestState> = _state.asStateFlow()

    val currentBatteryInfo = batteryTestingService.currentBatteryInfo
    val testProgress = batteryTestingService.testProgress

    init {
        // Observe battery info changes
        viewModelScope.launch {
            batteryTestingService.currentBatteryInfo.collect { batteryInfo ->
                _state.value = _state.value.copy(batteryInfo = batteryInfo)
            }
        }
    }

    fun detectBattery() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val batteryInfo = batteryTestingService.detectBattery()
                if (batteryInfo == null) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = "Failed to detect battery"
                    )
                } else {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        batteryInfo = batteryInfo
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun performComprehensiveTest() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val batteryInfo = _state.value.batteryInfo ?: throw IllegalStateException("No battery detected")

                val result = batteryTestingService.performComprehensiveTest()

                _state.value = _state.value.copy(
                    isLoading = false,
                    testResult = result
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun toggleMockMode() {
        batteryTestingService.isMockMode = !batteryTestingService.isMockMode
    }
}
