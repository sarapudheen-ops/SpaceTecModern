package com.spacetec.diagnostic.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import com.spacetec.diagnostic.data.repository.VehicleDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(
    application: Application,
    private val vehicleDataRepository: VehicleDataRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState

    private val prefs = PreferenceManager.getDefaultSharedPreferences(application)

    init {
        loadDashboardConfig()
        startDataUpdates()
    }

    fun loadDashboardConfig() {
        val showGrid = prefs.getBoolean("show_grid", true)
        val gridColumns = prefs.getString("grid_columns", "2")?.toIntOrNull() ?: 2
        val refreshInterval = prefs.getString("refresh_interval", "1000")?.toLongOrNull() ?: 1000L

        _uiState.value = DashboardUiState.Success(
            showGrid = showGrid,
            gridColumns = gridColumns,
            refreshInterval = refreshInterval,
            widgets = emptyList() // Will be populated from database
        )
    }

    private fun startDataUpdates() {
        viewModelScope.launch {
            vehicleDataRepository.observeVehicleData().collectLatest { vehicleData ->
                // Update UI state with new data
                val currentState = _uiState.value
                if (currentState is DashboardUiState.Success) {
                    _uiState.value = currentState.copy(
                        // Update widgets with new data
                        widgets = currentState.widgets.map { widget ->
                            // Update widget data here based on vehicleData
                            widget
                        }
                    )
                }
            }
        }
    }

    fun addWidget(widgetType: DashboardWidget.WidgetType) {
        val currentState = _uiState.value
        if (currentState is DashboardUiState.Success) {
            val newWidget = when (widgetType) {
                DashboardWidget.WidgetType.CHART -> createDefaultLineChartWidget()
                DashboardWidget.WidgetType.GAUGE -> createDefaultGaugeWidget()
                DashboardWidget.WidgetType.NUMERIC -> createDefaultNumberWidget()
                DashboardWidget.WidgetType.TEXT -> createDefaultNumberWidget() // Use number widget for status
                else -> createDefaultGaugeWidget()
            }

            _uiState.value = currentState.copy(
                widgets = currentState.widgets + newWidget
            )

            // Save to database
            viewModelScope.launch {
                vehicleDataRepository.saveWidget(newWidget)
            }
        }
    }

    private fun createDefaultLineChartWidget(): DashboardWidget {
        return DashboardWidget(
            id = System.currentTimeMillis().toInt(),
            widgetType = DashboardWidget.WidgetType.CHART,
            dataSource = "rpm",
            label = "RPM",
            unit = "rpm",
            minValue = 0f,
            maxValue = 8000f,
            position = 0,
            size = "1x1"
        )
    }

    private fun createDefaultGaugeWidget(): DashboardWidget {
        return DashboardWidget(
            id = System.currentTimeMillis().toInt(),
            widgetType = DashboardWidget.WidgetType.GAUGE,
            dataSource = "speed",
            label = "Speed",
            unit = "km/h",
            minValue = 0f,
            maxValue = 200f,
            position = 1,
            size = "1x1"
        )
    }

    private fun createDefaultNumberWidget(): DashboardWidget {
        return DashboardWidget(
            id = System.currentTimeMillis().toInt(),
            widgetType = DashboardWidget.WidgetType.NUMERIC,
            dataSource = "coolant_temp",
            label = "Coolant Temperature",
            unit = "°C",
            minValue = -40f,
            maxValue = 120f,
            position = 2,
            size = "1x1"
        )
    }

    fun removeWidget(widgetId: Int) {
        val currentState = _uiState.value
        if (currentState is DashboardUiState.Success) {
            _uiState.value = currentState.copy(
                widgets = currentState.widgets.filter { it.id != widgetId }
            )

            // Remove from database
            viewModelScope.launch {
                vehicleDataRepository.deleteWidget(widgetId)
            }
        }
    }

    fun updateWidget(widget: DashboardWidget) {
        val currentState = _uiState.value
        if (currentState is DashboardUiState.Success) {
            _uiState.value = currentState.copy(
                widgets = currentState.widgets.map { if (it.id == widget.id) widget else it }
            )

            // Update in database
            viewModelScope.launch {
                vehicleDataRepository.updateWidget(widget)
            }
        }
    }
}

sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
    data class Success(
        val showGrid: Boolean,
        val gridColumns: Int,
        val refreshInterval: Long,
        val widgets: List<DashboardWidget>
    ) : DashboardUiState()
}

// DashboardWidget class is defined in a separate file
