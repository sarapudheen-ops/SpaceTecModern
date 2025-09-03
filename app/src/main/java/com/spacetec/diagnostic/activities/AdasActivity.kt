package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.AdasSystemAdapter
import com.spacetec.diagnostic.services.adas.AdasService
import com.spacetec.diagnostic.services.adas.AdasService.Companion.CalibrationType
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Activity for ADAS (Advanced Driver Assistance Systems) diagnostics and calibration
 */
@AndroidEntryPoint
class AdasActivity : AppCompatActivity() {

    @Inject
    lateinit var adasService: AdasService

    // UI Components
    private lateinit var tabLayout: TabLayout
    private lateinit var contentContainer: FrameLayout
    private lateinit var progressBar: ProgressBar

    // Tab Views
    private lateinit var systemsView: View
    private lateinit var calibrationView: View
    private lateinit var measurementView: View
    private lateinit var diagnosticsView: View

    // Systems Tab
    private lateinit var systemsRecyclerView: RecyclerView
    private lateinit var systemsAdapter: AdasSystemAdapter
    private lateinit var noSystemsText: TextView

    // Calibration Tab
    private lateinit var calibrationSystemSpinner: Spinner
    private lateinit var calibrationTypeSpinner: Spinner
    private lateinit var startCalibrationButton: Button
    private lateinit var calibrationProgressCard: MaterialCardView
    private lateinit var calibrationProgressBar: ProgressBar
    private lateinit var calibrationStepText: TextView
    private lateinit var calibrationMessageText: TextView
    private lateinit var calibrationPercentageText: TextView

    // Measurement Tab
    private lateinit var measurementSensorSpinner: Spinner
    private lateinit var measurementTypeSpinner: Spinner
    private lateinit var performMeasurementButton: Button
    private lateinit var measurementResultCard: MaterialCardView
    private lateinit var measurementValueText: TextView
    private lateinit var measurementUnitText: TextView
    private lateinit var measurementStatusText: TextView
    private lateinit var measurementSpecText: TextView

    // Diagnostics Tab
    private lateinit var diagnosticsSystemSpinner: Spinner
    private lateinit var runDiagnosticsButton: Button
    private lateinit var diagnosticsResultCard: MaterialCardView
    private lateinit var healthStatusText: TextView
    private lateinit var issuesRecyclerView: RecyclerView
    private lateinit var recommendationsRecyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_adas)

        setupViews()
        setupTabs()
        initializeService()
        observeServiceState()
    }

    private fun setupViews() {
        // Main UI
        tabLayout = findViewById(R.id.tabLayout)
        contentContainer = findViewById(R.id.contentContainer)
        progressBar = findViewById(R.id.progressBar)

        // Inflate tab views
        systemsView = layoutInflater.inflate(R.layout.fragment_adas_systems, contentContainer, false)
        calibrationView = layoutInflater.inflate(R.layout.fragment_adas_calibration, contentContainer, false)
        measurementView = layoutInflater.inflate(R.layout.fragment_adas_measurement, contentContainer, false)
        diagnosticsView = layoutInflater.inflate(R.layout.fragment_adas_diagnostics, contentContainer, false)

        // Setup each tab's views
        setupSystemsTab()
        setupCalibrationTab()
        setupMeasurementTab()
        setupDiagnosticsTab()

        // Show first tab by default
        contentContainer.removeAllViews()
        contentContainer.addView(systemsView)
    }

    private fun setupSystemsTab() {
        systemsRecyclerView = systemsView.findViewById(R.id.systemsRecyclerView)
        noSystemsText = systemsView.findViewById(R.id.noSystemsText)

        systemsAdapter = AdasSystemAdapter { system ->
            // Handle system click
            showSystemDetails(system)
        }

        systemsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@AdasActivity)
            adapter = systemsAdapter
        }
    }

    private fun setupCalibrationTab() {
        calibrationSystemSpinner = calibrationView.findViewById(R.id.calibrationSystemSpinner)
        calibrationTypeSpinner = calibrationView.findViewById(R.id.calibrationTypeSpinner)
        startCalibrationButton = calibrationView.findViewById(R.id.startCalibrationButton)
        calibrationProgressCard = calibrationView.findViewById(R.id.calibrationProgressCard)
        calibrationProgressBar = calibrationView.findViewById(R.id.calibrationProgressBar)
        calibrationStepText = calibrationView.findViewById(R.id.calibrationStepText)
        calibrationMessageText = calibrationView.findViewById(R.id.calibrationMessageText)
        calibrationPercentageText = calibrationView.findViewById(R.id.calibrationPercentageText)

        // Setup calibration type spinner
        val calibrationTypes = CalibrationType.values().map { it.name.replace("_", " ") }
        calibrationTypeSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            calibrationTypes
        )

        startCalibrationButton.setOnClickListener {
            startCalibration()
        }
    }

    private fun setupMeasurementTab() {
        measurementSensorSpinner = measurementView.findViewById(R.id.measurementSensorSpinner)
        measurementTypeSpinner = measurementView.findViewById(R.id.measurementTypeSpinner)
        performMeasurementButton = measurementView.findViewById(R.id.performMeasurementButton)
        measurementResultCard = measurementView.findViewById(R.id.measurementResultCard)
        measurementValueText = measurementView.findViewById(R.id.measurementValueText)
        measurementUnitText = measurementView.findViewById(R.id.measurementUnitText)
        measurementStatusText = measurementView.findViewById(R.id.measurementStatusText)
        measurementSpecText = measurementView.findViewById(R.id.measurementSpecText)

        // Setup measurement type spinner
        val measurementTypes = listOf(
            "mounting_angle",
            "mounting_height",
            "signal_strength",
            "voltage",
            "temperature"
        )
        measurementTypeSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            measurementTypes
        )

        performMeasurementButton.setOnClickListener {
            performMeasurement()
        }
    }

    private fun setupDiagnosticsTab() {
        diagnosticsSystemSpinner = diagnosticsView.findViewById(R.id.diagnosticsSystemSpinner)
        runDiagnosticsButton = diagnosticsView.findViewById(R.id.runDiagnosticsButton)
        diagnosticsResultCard = diagnosticsView.findViewById(R.id.diagnosticsResultCard)
        healthStatusText = diagnosticsView.findViewById(R.id.healthStatusText)
        issuesRecyclerView = diagnosticsView.findViewById(R.id.issuesRecyclerView)
        recommendationsRecyclerView = diagnosticsView.findViewById(R.id.recommendationsRecyclerView)

        issuesRecyclerView.layoutManager = LinearLayoutManager(this)
        recommendationsRecyclerView.layoutManager = LinearLayoutManager(this)

        runDiagnosticsButton.setOnClickListener {
            runDiagnostics()
        }
    }

    private fun setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Systems"))
        tabLayout.addTab(tabLayout.newTab().setText("Calibration"))
        tabLayout.addTab(tabLayout.newTab().setText("Measurement"))
        tabLayout.addTab(tabLayout.newTab().setText("Diagnostics"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                contentContainer.removeAllViews()
                when (tab.position) {
                    0 -> contentContainer.addView(systemsView)
                    1 -> contentContainer.addView(calibrationView)
                    2 -> contentContainer.addView(measurementView)
                    3 -> contentContainer.addView(diagnosticsView)
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun initializeService() {
        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE

            val initialized = adasService.initialize()

            if (initialized) {
                Toast.makeText(this@AdasActivity, "ADAS Service initialized", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@AdasActivity, "Failed to initialize ADAS Service", Toast.LENGTH_LONG).show()
            }

            progressBar.visibility = View.GONE
        }
    }

    private fun observeServiceState() {
        lifecycleScope.launch {
            adasService.adasSystems.collectLatest { systems ->
                updateSystemsList(systems)
                updateSpinners(systems)
            }
        }

        lifecycleScope.launch {
            adasService.calibrationInProgress.collectLatest { inProgress ->
                startCalibrationButton.isEnabled = !inProgress
                calibrationProgressCard.visibility = if (inProgress) View.VISIBLE else View.GONE
            }
        }
    }

    private fun updateSystemsList(systems: List<AdasService.AdasSystem>) {
        if (systems.isEmpty()) {
            systemsRecyclerView.visibility = View.GONE
            noSystemsText.visibility = View.VISIBLE
        } else {
            systemsRecyclerView.visibility = View.VISIBLE
            noSystemsText.visibility = View.GONE
            systemsAdapter.submitList(systems)
        }
    }

    private fun updateSpinners(systems: List<AdasService.AdasSystem>) {
        val systemNames = systems.map { it.name }

        // Update calibration system spinner
        calibrationSystemSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            systemNames
        )

        // Update diagnostics system spinner
        diagnosticsSystemSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            systemNames
        )

        // Update measurement sensor spinner
        val sensorTypes = systems.flatMap { it.sensors }
            .map { "${it.type} - ${it.location}" }
            .distinct()

        measurementSensorSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            sensorTypes
        )
    }

    private fun showSystemDetails(system: AdasService.AdasSystem) {
        val details = StringBuilder()
        details.appendLine("System: ${system.name}")
        details.appendLine("Active: ${system.isActive}")
        details.appendLine("Calibration Required: ${system.requiresCalibration}")
        details.appendLine("Last Calibration: ${system.lastCalibrationDate ?: "Never"}")
        details.appendLine("\nSensors:")

        system.sensors.forEach { sensor ->
            details.appendLine("- ${sensor.type} at ${sensor.location}")
            details.appendLine("  Status: ${if (sensor.status.isOperational) "OK" else "FAULT"}")
            details.appendLine("  Calibrated: ${sensor.calibrationStatus.isCalibrated}")
        }

        if (system.dtcCodes.isNotEmpty()) {
            details.appendLine("\nDTC Codes:")
            system.dtcCodes.forEach { dtc ->
                details.appendLine("- $dtc")
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("System Details")
            .setMessage(details.toString())
            .setPositiveButton("OK", null)
            .show()
    }

    private fun startCalibration() {
        val selectedSystemIndex = calibrationSystemSpinner.selectedItemPosition
        val selectedTypeIndex = calibrationTypeSpinner.selectedItemPosition

        if (selectedSystemIndex < 0 || selectedTypeIndex < 0) {
            Toast.makeText(this, "Please select system and calibration type", Toast.LENGTH_SHORT).show()
            return
        }

        val systems = adasService.adasSystems.value
        if (selectedSystemIndex >= systems.size) return

        val systemType = systems[selectedSystemIndex].type
        val calibrationType = CalibrationType.values()[selectedTypeIndex]

        // Show procedure first
        val procedure = adasService.getCalibrationProcedure(
            systemType,
            "Generic", // Would get from vehicle info
            "Model",
            2023
        )

        showCalibrationProcedure(procedure) {
            // Start calibration after user confirms
            lifecycleScope.launch {
                adasService.startCalibration(systemType, calibrationType).collectLatest { progress ->
                    updateCalibrationProgress(progress)
                }
            }
        }
    }

    private fun showCalibrationProcedure(
        procedure: AdasService.CalibrationProcedure,
        onConfirm: () -> Unit
    ) {
        val procedureText = StringBuilder()
        procedureText.appendLine("Calibration Type: ${procedure.calibrationType}")
        procedureText.appendLine("Estimated Time: ${procedure.estimatedTime} minutes")
        procedureText.appendLine("\nRequired Tools:")
        procedure.requiredTools.forEach { tool ->
            procedureText.appendLine("• $tool")
        }
        procedureText.appendLine("\nSteps:")
        procedure.steps.forEach { step ->
            procedureText.appendLine("${step.stepNumber}. ${step.instruction}")
            if (step.critical) {
                procedureText.appendLine("   ⚠️ CRITICAL STEP")
            }
            step.measurements?.forEach { (key, value) ->
                procedureText.appendLine("   - $key: $value")
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Calibration Procedure")
            .setMessage(procedureText.toString())
            .setPositiveButton("Start") { _, _ -> onConfirm() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateCalibrationProgress(progress: AdasService.CalibrationProgress) {
        calibrationProgressBar.progress = progress.percentage
        calibrationStepText.text = "Step ${progress.step} of ${progress.totalSteps}"
        calibrationMessageText.text = progress.message
        calibrationPercentageText.text = "${progress.percentage}%"

        if (progress.percentage == 100) {
            lifecycleScope.launch {
                kotlinx.coroutines.delay(2000)
                Toast.makeText(this@AdasActivity, "Calibration completed!", Toast.LENGTH_LONG).show()
                calibrationProgressCard.visibility = View.GONE
            }
        }
    }

    private fun performMeasurement() {
        val selectedSensorIndex = measurementSensorSpinner.selectedItemPosition
        val measurementType = measurementTypeSpinner.selectedItem as String

        if (selectedSensorIndex < 0) {
            Toast.makeText(this, "Please select a sensor", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE

            try {
                // For demo, using first sensor type from selected system
                val systems = adasService.adasSystems.value
                if (systems.isNotEmpty()) {
                    val sensorType = systems.firstOrNull()?.sensors?.firstOrNull()?.type
                        ?: AdasService.Companion.SensorType.FRONT_CAMERA

                    val measurement = adasService.performMeasurement(sensorType, measurementType)
                    displayMeasurementResult(measurement)
                }
            } catch (e: Exception) {
                Toast.makeText(this@AdasActivity, "Measurement failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun displayMeasurementResult(measurement: AdasService.AdasMeasurement) {
        measurementResultCard.visibility = View.VISIBLE
        measurementValueText.text = String.format("%.2f", measurement.value)
        measurementUnitText.text = measurement.unit

        if (measurement.isWithinSpec) {
            measurementStatusText.text = "✓ Within Specification"
            measurementStatusText.setTextColor(getColor(android.R.color.holo_green_dark))
        } else {
            measurementStatusText.text = "✗ Out of Specification"
            measurementStatusText.setTextColor(getColor(android.R.color.holo_red_dark))
        }

        if (measurement.minSpec != null && measurement.maxSpec != null) {
            measurementSpecText.text = "Spec: ${measurement.minSpec} - ${measurement.maxSpec} ${measurement.unit}"
            measurementSpecText.visibility = View.VISIBLE
        } else {
            measurementSpecText.visibility = View.GONE
        }
    }

    private fun runDiagnostics() {
        val selectedSystemIndex = diagnosticsSystemSpinner.selectedItemPosition
        if (selectedSystemIndex < 0) {
            Toast.makeText(this, "Please select a system", Toast.LENGTH_SHORT).show()
            return
        }

        val systems = adasService.adasSystems.value
        if (selectedSystemIndex >= systems.size) return

        val systemType = systems[selectedSystemIndex].type

        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE

            try {
                val healthReport = adasService.checkSystemHealth(systemType)
                displayDiagnosticsResult(healthReport)
            } catch (e: Exception) {
                Toast.makeText(this@AdasActivity, "Diagnostics failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun displayDiagnosticsResult(report: AdasService.SystemHealthReport) {
        diagnosticsResultCard.visibility = View.VISIBLE

        when (report.overallHealth) {
            AdasService.HealthStatus.GOOD -> {
                healthStatusText.text = "✓ System Health: GOOD"
                healthStatusText.setTextColor(getColor(android.R.color.holo_green_dark))
            }
            AdasService.HealthStatus.WARNING -> {
                healthStatusText.text = "⚠ System Health: WARNING"
                healthStatusText.setTextColor(getColor(android.R.color.holo_orange_dark))
            }
            AdasService.HealthStatus.CRITICAL -> {
                healthStatusText.text = "✗ System Health: CRITICAL"
                healthStatusText.setTextColor(getColor(android.R.color.holo_red_dark))
            }
            AdasService.HealthStatus.NOT_AVAILABLE -> {
                healthStatusText.text = "? System Health: NOT AVAILABLE"
                healthStatusText.setTextColor(getColor(android.R.color.darker_gray))
            }
        }

        // Display issues
        issuesRecyclerView.adapter = SimpleTextAdapter(report.issues)

        // Display recommendations
        recommendationsRecyclerView.adapter = SimpleTextAdapter(report.recommendations)
    }

    // Simple adapter for text lists
    private class SimpleTextAdapter(private val items: List<String>) : RecyclerView.Adapter<SimpleTextAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val textView: TextView = view.findViewById(android.R.id.text1)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_1, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.textView.text = "• ${items[position]}"
        }

        override fun getItemCount() = items.size
    }
}
