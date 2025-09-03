package com.spacetec.diagnostic.visualization.activities

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.GridLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityDataVisualizationDashboardBinding
import com.spacetec.diagnostic.services.DiagnosticService
import com.spacetec.diagnostic.vci.VCIManager
import com.spacetec.diagnostic.visualization.models.*
import com.spacetec.diagnostic.visualization.views.*
import java.util.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DataVisualizationDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDataVisualizationDashboardBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var vciManager: VCIManager

    private val dashboardWidgets = mutableListOf<DashboardWidgetV2>()
    private val widgetViews = mutableMapOf<String, View>()

    private val addWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val widget = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra("widget", DashboardWidgetV2::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra<DashboardWidgetV2>("widget")
            }
            widget?.let {
                dashboardWidgets.add(it)
                addWidgetToGrid(it)
            }
        }
    }

    // Data flows for real-time updates
    private val _liveDataFlow = MutableStateFlow<Map<String, Float>>(emptyMap())
    val liveDataFlow: StateFlow<Map<String, Float>> = _liveDataFlow.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDataVisualizationDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        diagnosticService = DiagnosticService.getInstance(this)
        vciManager = VCIManager(this)

        setupToolbar()
        setupDashboard()
        setupDataStreaming()
        setupControlPanel()
    }

    private fun setupToolbar() {
        // Toolbar is included in the layout, but we need to check if it exists
        // For now, skip toolbar setup if not available
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Data Visualization Dashboard"
        }
    }

    private fun setupDashboard() {
        // Create default dashboard layout
        createDefaultWidgets()

        // Add widgets to the dashboard
        dashboardWidgets.forEach { widget ->
            addWidgetToGrid(widget)
        }
    }

    private fun createDefaultWidgets() {
        // Engine RPM Gauge
        dashboardWidgets.add(
            DashboardWidgetV2(
                id = "rpm_gauge",
                type = WidgetType.GAUGE,
                title = "Engine RPM",
                position = WidgetPosition(0, 0),
                size = WidgetSize(2, 2),
                config = WidgetConfig.GaugeConfig(
                    parameter = "0C",
                    minValue = 0f,
                    maxValue = 7000f,
                    threshold = 5000f,
                    unit = "RPM"
                )
            )
        )

        // Speed Gauge
        dashboardWidgets.add(
            DashboardWidgetV2(
                id = "speed_gauge",
                type = WidgetType.GAUGE,
                title = "Vehicle Speed",
                position = WidgetPosition(0, 2),
                size = WidgetSize(2, 2),
                config = WidgetConfig.GaugeConfig(
                    parameter = "0D",
                    minValue = 0f,
                    maxValue = 200f,
                    threshold = 120f,
                    unit = "km/h"
                )
            )
        )

        // Multi-parameter Line Chart
        dashboardWidgets.add(
            DashboardWidgetV2(
                id = "multi_line_chart",
                type = WidgetType.LINE_CHART,
                title = "Engine Parameters",
                position = WidgetPosition(2, 0),
                size = WidgetSize(4, 3),
                config = WidgetConfig.LineChartConfig(
                    parameters = listOf("05", "0F", "11"), // Coolant, Intake Air, Throttle
                    timeWindow = 60000,
                    showLegend = true
                )
            )
        )

        // Temperature Display
        dashboardWidgets.add(
            DashboardWidgetV2(
                id = "coolant_temp",
                type = WidgetType.NUMBER_DISPLAY,
                title = "Coolant Temp",
                position = WidgetPosition(0, 4),
                size = WidgetSize(1, 1),
                config = WidgetConfig.NumberDisplayConfig(
                    parameter = "05",
                    format = "%.0f°C",
                    showTrend = true
                )
            )
        )

        // Status Indicators
        dashboardWidgets.add(
            DashboardWidgetV2(
                id = "engine_status",
                type = WidgetType.STATUS_INDICATOR,
                title = "Engine Status",
                position = WidgetPosition(1, 4),
                size = WidgetSize(1, 1),
                config = WidgetConfig.StatusIndicatorConfig(
                    parameter = "engine_status",
                    thresholds = mapOf(
                        0f to "normal",
                        1f to "warning",
                        2f to "critical"
                    ),
                    colors = mapOf(
                        "normal" to Color.GREEN,
                        "warning" to Color.YELLOW,
                        "critical" to Color.RED
                    )
                )
            )
        )
    }

    private fun addWidgetToGrid(widget: DashboardWidgetV2) {
        val widgetView = when (widget.type) {
            WidgetType.GAUGE -> createGaugeWidget(widget)
            WidgetType.LINE_CHART -> createLineChartWidget(widget)
            WidgetType.NUMBER_DISPLAY -> createNumberDisplayWidget(widget)
            WidgetType.STATUS_INDICATOR -> createStatusIndicatorWidget(widget)
            else -> null
        }

        widgetView?.let { view ->
            val layoutParams = GridLayout.LayoutParams().apply {
                rowSpec = GridLayout.spec(widget.position.row, widget.size.height)
                columnSpec = GridLayout.spec(widget.position.column, widget.size.width)
                width = 0
                height = 0
                setMargins(8, 8, 8, 8)
            }

            binding.dashboardGrid.addView(view, layoutParams)
            widgetViews[widget.id] = view
        }
    }

    private fun createGaugeWidget(widget: DashboardWidgetV2): View? {
        val config = widget.config as? WidgetConfig.GaugeConfig ?: return null
        return GaugeWidgetView(this).apply {
            setupGauge(
                title = widget.title,
                minValue = config.minValue,
                maxValue = config.maxValue,
                threshold = config.threshold,
                unit = config.unit
            )
        }
    }

    private fun createLineChartWidget(widget: DashboardWidgetV2): View? {
        val config = widget.config as? WidgetConfig.LineChartConfig ?: return null
        return LineChartWidgetView(this).apply {
            setupChart(
                title = widget.title,
                parameters = config.parameters,
                timeWindow = config.timeWindow,
                showLegend = config.showLegend
            )
        }
    }

    private fun createNumberDisplayWidget(widget: DashboardWidgetV2): View? {
        val config = widget.config as? WidgetConfig.NumberDisplayConfig ?: return null
        return NumberDisplayWidgetView(this).apply {
            setupDisplay(
                title = widget.title,
                format = config.format,
                showTrend = config.showTrend
            )
        }
    }

    private fun createStatusIndicatorWidget(widget: DashboardWidgetV2): View? {
        val config = widget.config as? WidgetConfig.StatusIndicatorConfig ?: return null
        return StatusIndicatorWidgetView(this).apply {
            setupIndicator(
                title = widget.title,
                thresholds = config.thresholds,
                colors = config.colors
            )
        }
    }

    private fun setupDataStreaming() {
        // Start collecting live data
        lifecycleScope.launch {
            diagnosticService.liveData.collect { dataMap ->
                val floatMap = dataMap.mapValues { (_, item) ->
                    item.value.toFloatOrNull() ?: 0f
                }
                _liveDataFlow.value = floatMap
                updateWidgets(floatMap)
            }
        }

        // Start live data stream if connected
        if (vciManager.isConnected()) {
            startDataStream()
        }
    }

    private fun updateWidgets(data: Map<String, Float>) {
        dashboardWidgets.forEach { widget ->
            widgetViews[widget.id]?.let { view ->
                when (widget.type) {
                    WidgetType.GAUGE -> {
                        val config = widget.config as? WidgetConfig.GaugeConfig
                        val value = data[config?.parameter] ?: 0f
                        (view as? GaugeWidgetView)?.updateValue(value)
                    }
                    WidgetType.LINE_CHART -> {
                        val config = widget.config as? WidgetConfig.LineChartConfig
                        val values = config?.parameters?.associate { param ->
                            param to (data[param] ?: 0f)
                        } ?: emptyMap()
                        (view as? LineChartWidgetView)?.updateData(values)
                    }
                    WidgetType.NUMBER_DISPLAY -> {
                        val config = widget.config as? WidgetConfig.NumberDisplayConfig
                        val value = data[config?.parameter] ?: 0f
                        (view as? NumberDisplayWidgetView)?.updateValue(value)
                    }
                    WidgetType.STATUS_INDICATOR -> {
                        // Status indicators might use different logic
                        (view as? StatusIndicatorWidgetView)?.updateStatus("normal")
                    }
                    else -> {}
                }
            }
        }
    }

    private fun setupControlPanel() {
        // Time range selector
        binding.chipGroupTimeRange.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val checkedChip = findViewById<Chip>(checkedIds.first())
                val timeRange = when (checkedChip.text.toString()) {
                    "1 min" -> 60000L
                    "5 min" -> 300000L
                    "15 min" -> 900000L
                    "30 min" -> 1800000L
                    "1 hour" -> 3600000L
                    else -> 60000L
                }
                updateTimeRange(timeRange)
            }
        }

        // Add widget button
        binding.fabAddWidget.setOnClickListener {
            showAddWidgetDialog()
        }

        // Export button
        binding.btnExport.setOnClickListener {
            exportDashboard()
        }

        // Settings button
        binding.btnSettings.setOnClickListener {
            showDashboardSettings()
        }
    }

    private fun startDataStream() {
        lifecycleScope.launch {
            val parameters = dashboardWidgets.flatMap { widget ->
                when (val config = widget.config) {
                    is WidgetConfig.GaugeConfig -> listOf(config.parameter)
                    is WidgetConfig.LineChartConfig -> config.parameters
                    is WidgetConfig.NumberDisplayConfig -> listOf(config.parameter)
                    is WidgetConfig.StatusIndicatorConfig -> listOf(config.parameter)
                }
            }.distinct()

            diagnosticService.startLiveDataStream(parameters)
        }
    }

    private fun updateTimeRange(millis: Long) {
        widgetViews.values.forEach { view ->
            (view as? LineChartWidgetView)?.setTimeWindow(millis)
        }
    }

    private fun showAddWidgetDialog() {
        // Implementation for adding new widgets
        val intent = Intent(this, com.spacetec.diagnostic.ui.widgets.WidgetConfigurationActivity::class.java)
        addWidgetLauncher.launch(intent)
    }

    private fun exportDashboard() {
        // Export dashboard data to CSV or image
        lifecycleScope.launch {
            // Implementation for export functionality
        }
    }

    private fun showDashboardSettings() {
        val intent = Intent(this, com.spacetec.diagnostic.ui.settings.DashboardSettingsActivity::class.java)
        startActivity(intent)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_fullscreen -> {
                toggleFullscreen()
                true
            }
            R.id.action_refresh -> {
                refreshDashboard()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun toggleFullscreen() {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

        if (supportActionBar?.isShowing == true) {
            supportActionBar?.hide()
            binding.controlPanel.visibility = View.GONE
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            supportActionBar?.show()
            binding.controlPanel.visibility = View.VISIBLE
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun refreshDashboard() {
        // Clear and reload all widget data
        widgetViews.values.forEach { view ->
            when (view) {
                is LineChartWidgetView -> view.clearData()
                is GaugeWidgetView -> view.updateValue(0f)
                is NumberDisplayWidgetView -> view.updateValue(0f)
            }
        }
        startDataStream()
    }

    // Removed deprecated onActivityResult - now using Activity Result API

    override fun onDestroy() {
        super.onDestroy()
        diagnosticService.stopLiveDataStream()
    }

    companion object {
        private const val REQUEST_ADD_WIDGET = 1001
    }
}
