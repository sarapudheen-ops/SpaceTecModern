package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.TpmsFunctionAdapter
import com.spacetec.diagnostic.adapters.TpmsSensorAdapter
import com.spacetec.diagnostic.databinding.ActivityTpmsBinding
import com.spacetec.diagnostic.models.TpmsFunction
import com.spacetec.diagnostic.services.DiagnosticService
import com.spacetec.diagnostic.services.tpms.TpmsReportGenerator
import com.spacetec.diagnostic.services.tpms.TpmsRepository
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Main TPMS Activity for tire pressure monitoring system operations
 * Features:
 * - Navigation to different TPMS functions
 * - Vehicle selection and TPMS profile loading
 * - Real-time sensor status display
 * - Integration with diagnostic session management
 * - Error handling and user feedback
 */
@AndroidEntryPoint
class TpmsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTpmsBinding

    @Inject
    lateinit var tpmsService: TpmsService

    @Inject
    lateinit var tpmsRepository: TpmsRepository

    private lateinit var diagnosticService: DiagnosticService
    private lateinit var sensorAdapter: TpmsSensorAdapter
    private lateinit var functionAdapter: TpmsFunctionAdapter

    private var currentVehicleConfig: TpmsService.VehicleTpmsConfig? = null
    private var isMonitoring = false

    // TPMS Functions available
    private val tpmsFunctions = listOf(
        TpmsFunction(
            id = "activate_sensors",
            title = "Activate Sensors",
            description = "Activate and detect TPMS sensors",
            iconResId = R.drawable.ic_activate_sensor
        ),
        TpmsFunction(
            id = "program_sensor",
            title = "Program Sensor",
            description = "Program new TPMS sensor",
            iconResId = R.drawable.ic_program_sensor
        ),
        TpmsFunction(
            id = "relearn_mode",
            title = "Relearn Mode",
            description = "Trigger TPMS relearn procedure",
            iconResId = R.drawable.ic_relearn
        ),
        TpmsFunction(
            id = "sensor_diagnostics",
            title = "Sensor Diagnostics",
            description = "Diagnose sensor issues",
            iconResId = R.drawable.ic_diagnostics
        ),
        TpmsFunction(
            id = "pressure_history",
            title = "Pressure History",
            description = "View pressure trends and history",
            iconResId = R.drawable.ic_history
        ),
        TpmsFunction(
            id = "alert_settings",
            title = "Alert Settings",
            description = "Configure pressure alerts",
            iconResId = R.drawable.ic_settings
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTpmsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        diagnosticService = DiagnosticService.getInstance(this)

        setupToolbar()
        setupViews()
        setupAdapters()
        observeStates()

        // Check connection status
        checkConnectionAndLoadVehicle()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "TPMS Functions"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupViews() {
        // Setup tile click listeners for dashboard
        binding.tileSensorStatus?.setOnClickListener {
            navigateToSensorStatus()
        }

        binding.tileActivation?.setOnClickListener {
            navigateToActivation()
        }

        binding.tileProgramming?.setOnClickListener {
            navigateToProgramming()
        }

        binding.tileRelearn?.setOnClickListener {
            navigateToRelearn()
        }
    }

    private fun navigateToSensorStatus() {
        // Navigate to sensor status fragment or activity
        launchSensorDiagnostics()
    }

    private fun navigateToActivation() {
        launchActivateSensors()
    }

    private fun navigateToProgramming() {
        launchProgramSensor()
    }

    private fun navigateToRelearn() {
        launchRelearnMode()
    }

    private fun setupAdapters() {
        // Dashboard approach - no recyclers in main layout
        // Adapters will be used in fragment views
    }

    private fun observeStates() {
        // Observe connection state
        diagnosticService.connectionState
            .onEach { state ->
                updateConnectionUI(state)
            }
            .launchIn(lifecycleScope)

        // Observe current vehicle
        diagnosticService.currentVehicle
            .onEach { vehicle ->
                vehicle?.let {
                    loadVehicleTpmsConfig(it.vin)
                    updateVehicleUI(it)
                }
            }
            .launchIn(lifecycleScope)

        // Observe TPMS sensors
        tpmsService.activeSensors
            .onEach { sensors ->
                updateSensorList(sensors)
            }
            .launchIn(lifecycleScope)

        // Observe sensor readings
        tpmsService.lastReadings
            .onEach { readings ->
                updateSensorReadings(readings)
            }
            .launchIn(lifecycleScope)

        // Observe scanning state
        tpmsService.isScanning
            .onEach { scanning ->
                updateScanningUI(scanning)
            }
            .launchIn(lifecycleScope)
    }

    private fun checkConnectionAndLoadVehicle() {
        if (!diagnosticService.isConnected()) {
            showConnectionRequiredDialog()
        } else {
            // Load vehicle TPMS configuration
            lifecycleScope.launch {
                diagnosticService.currentVehicle.value?.let { vehicle ->
                    loadVehicleTpmsConfig(vehicle.vin)
                }
            }
        }
    }

    private fun loadVehicleTpmsConfig(vin: String) {
        lifecycleScope.launch {
            try {
                // First try to load saved config
                var config = tpmsRepository.getVehicleConfig(vin)

                if (config == null) {
                    // If not found, get from OBD
                    showProgressDialog("Loading vehicle TPMS configuration...")

                    // Get OBD data for vehicle
                    val obdData = mapOf(
                        "VIN" to vin,
                        "MAKE" to (diagnosticService.currentVehicle.value?.make ?: ""),
                        "MODEL" to (diagnosticService.currentVehicle.value?.model ?: ""),
                        "YEAR" to (diagnosticService.currentVehicle.value?.year?.toString() ?: "")
                    )

                    config = tpmsService.getVehicleTpmsConfig(obdData)

                    // Save config if found
                    config?.let {
                        tpmsRepository.saveVehicleConfig(vin, it)
                    }

                    hideProgressDialog()
                }

                currentVehicleConfig = config
                updateVehicleConfigUI(config)

                // Load any existing sensors
                loadExistingSensors()
            } catch (e: Exception) {
                hideProgressDialog()
                Timber.e(e, "Error loading TPMS configuration")
                showError("Failed to load TPMS configuration: ${e.message}")
            }
        }
    }

    private fun loadExistingSensors() {
        // For testing, generate mock data
        if (tpmsService.activeSensors.value.isEmpty()) {
            tpmsService.generateTestData()
        }
    }

    private fun handleFunctionClick(function: TpmsFunction) {
        if (!diagnosticService.isConnected()) {
            showConnectionRequiredDialog()
            return
        }

        when (function.id) {
            "activate_sensors" -> launchActivateSensors()
            "program_sensor" -> launchProgramSensor()
            "relearn_mode" -> launchRelearnMode()
            "sensor_diagnostics" -> launchSensorDiagnostics()
            "pressure_history" -> launchPressureHistory()
            "alert_settings" -> launchAlertSettings()
        }
    }

    private fun launchActivateSensors() {
        val intent = Intent(this, TpmsActivateActivity::class.java)
        currentVehicleConfig?.let {
            intent.putExtra("frequency", it.frequency)
        }
        startActivity(intent)
    }

    private fun launchProgramSensor() {
        val intent = Intent(this, TpmsProgramActivity::class.java)
        startActivity(intent)
    }

    private fun launchRelearnMode() {
        MaterialAlertDialogBuilder(this)
            .setTitle("TPMS Relearn Mode")
            .setMessage(
                "This will trigger the vehicle's TPMS relearn procedure. Make sure all sensors are properly installed.\n\nContinue?"
            )
            .setPositiveButton("Start") { _, _ ->
                triggerRelearnMode()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun triggerRelearnMode() {
        lifecycleScope.launch {
            try {
                showProgressDialog("Triggering TPMS relearn mode...")

                val success = tpmsService.triggerRelearnMode(diagnosticService)

                hideProgressDialog()

                if (success) {
                    showSuccess("TPMS relearn mode activated. Follow vehicle instructions.")
                } else {
                    showError("Failed to trigger relearn mode")
                }
            } catch (e: Exception) {
                hideProgressDialog()
                Timber.e(e, "Error triggering relearn mode")
                showError("Error: ${e.message}")
            }
        }
    }

    private fun launchSensorDiagnostics() {
        val intent = Intent(this, TpmsDiagnosticsActivity::class.java)
        startActivity(intent)
    }

    private fun launchPressureHistory() {
        val intent = Intent(this, TpmsHistoryActivity::class.java)
        startActivity(intent)
    }

    private fun launchAlertSettings() {
        val intent = Intent(this, TpmsSettingsActivity::class.java)
        startActivity(intent)
    }

    private fun toggleMonitoring() {
        if (isMonitoring) {
            stopMonitoring()
        } else {
            startMonitoring()
        }
    }

    private fun startMonitoring() {
        isMonitoring = true
        // FAB monitor not available in this layout

        lifecycleScope.launch {
            try {
                tpmsService.startSensorReading()
                    .onEach { reading ->
                        // Check for alerts
                        val alerts = tpmsRepository.checkAlerts(reading)
                        alerts.forEach { alert ->
                            showAlert(alert)
                        }

                        // Save reading to history
                        val sensor = tpmsService.activeSensors.value.find { it.id == reading.sensorId }
                        sensor?.let {
                            tpmsRepository.saveSensorReading(reading.sensorId, it.position, reading)
                        }
                    }
                    .launchIn(lifecycleScope)
            } catch (e: Exception) {
                Timber.e(e, "Error starting monitoring")
                showError("Failed to start monitoring: ${e.message}")
                stopMonitoring()
            }
        }
    }

    private fun stopMonitoring() {
        isMonitoring = false
        // FAB monitor not available in this layout
        tpmsService.stopSensorReading()
    }

    private fun refreshSensors() {
        lifecycleScope.launch {
            // Swipe refresh not available in this layout

            try {
                // Activate all sensors
                val frequency = currentVehicleConfig?.frequency ?: TpmsService.FREQUENCY_433_MHZ
                val results = tpmsService.activateAllSensors(frequency)

                var successCount = 0
                results.forEach { (position, result) ->
                    if (result.success) {
                        successCount++
                    }
                }

                showSuccess("Activated $successCount of ${results.size} sensors")
            } catch (e: Exception) {
                Timber.e(e, "Error refreshing sensors")
                showError("Failed to refresh sensors: ${e.message}")
            }
        }
    }

    private fun showSensorDetails(sensor: TpmsService.TpmsSensor) {
        val reading = tpmsService.lastReadings.value[sensor.id]
        val dateFormat = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())

        val message = StringBuilder().apply {
            appendLine("Sensor ID: ${sensor.id}")
            appendLine("Position: ${sensor.position.name.replace("_", " ")}")
            appendLine("Type: ${sensor.type.name.replace("_", " ")}")
            appendLine("Frequency: ${sensor.frequency} MHz")
            appendLine()
            reading?.let {
                appendLine("Pressure: ${it.pressure} PSI")
                appendLine("Temperature: ${it.temperature}°C")
                appendLine("Battery: ${it.batteryVoltage}V")
                appendLine("Signal: ${it.signalStrength}%")
                appendLine("Last Update: ${dateFormat.format(it.timestamp)}")
            } ?: appendLine("No recent reading available")
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Sensor Details")
            .setMessage(message.toString())
            .setPositiveButton("OK", null)
            .setNeutralButton("History") { _, _ ->
                showSensorHistory(sensor)
            }
            .show()
    }

    private fun showSensorHistory(sensor: TpmsService.TpmsSensor) {
        lifecycleScope.launch {
            val history = tpmsRepository.getSensorHistoryForPosition(sensor.position, 50)

            if (history.isEmpty()) {
                showInfo("No history available for this sensor")
                return@launch
            }

            // Launch history activity with sensor position
            val intent = Intent(this@TpmsActivity, TpmsHistoryActivity::class.java).apply {
                putExtra("position", sensor.position.name)
            }
            startActivity(intent)
        }
    }

    private fun updateConnectionUI(state: DiagnosticService.ConnectionState) {
        // Connection status views not available in dashboard layout
        // Could update dashboard tiles or show status in status bar
    }

    private fun updateVehicleUI(vehicle: com.spacetec.diagnostic.models.Vehicle) {
        // Vehicle info views not available in dashboard layout
        // Could update title or show info elsewhere
        supportActionBar?.subtitle = "${vehicle.make} ${vehicle.model} ${vehicle.year}"
    }

    private fun updateVehicleConfigUI(config: TpmsService.VehicleTpmsConfig?) {
        // TPMS config views not available in dashboard layout
        // Store config for later use in functions
    }

    private fun updateSensorList(sensors: List<TpmsService.TpmsSensor>) {
        // Update active sensor count in status TextView
        val activeSensors = sensors.size
        val statusTextView = findViewById<android.widget.TextView>(R.id.tvActiveSensors)
        statusTextView?.text = "$activeSensors / 4"
    }

    private fun updateSensorReadings(readings: Map<String, TpmsService.TpmsReading>) {
        // Adapter will automatically update through sensor list
        sensorAdapter.updateReadings(readings)
    }

    private fun updateScanningUI(scanning: Boolean) {
        // Progress scanning view not available in dashboard layout
        // Could show progress in snackbar or update tiles
    }

    private fun showAlert(alert: TpmsRepository.TpmsAlert) {
        val iconRes = when (alert.type) {
            TpmsRepository.AlertType.LOW_PRESSURE -> R.drawable.ic_low_pressure
            TpmsRepository.AlertType.HIGH_PRESSURE -> R.drawable.ic_high_pressure
            TpmsRepository.AlertType.HIGH_TEMPERATURE -> R.drawable.ic_temperature
            TpmsRepository.AlertType.LOW_BATTERY -> R.drawable.ic_battery_low
            else -> R.drawable.ic_warning
        }

        Snackbar.make(binding.root, alert.message, Snackbar.LENGTH_LONG)
            .setAction("Details") {
                showAlertDetails(alert)
            }
            .show()
    }

    private fun showAlertDetails(alert: TpmsRepository.TpmsAlert) {
        MaterialAlertDialogBuilder(this)
            .setTitle("TPMS Alert")
            .setMessage(
                """
                Type: ${alert.type.name.replace("_", " ")}
                Sensor: ${alert.sensorId}
                Current Value: ${alert.value}
                Threshold: ${alert.threshold}
                
                ${alert.message}
                """.trimIndent()
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showConnectionRequiredDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Connection Required")
            .setMessage("Please connect to a vehicle to use TPMS functions.")
            .setPositiveButton("Connect") { _, _ ->
                // Launch connection activity
                val intent = Intent(this, com.spacetec.diagnostic.ui.ConnectionActivity::class.java)
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel") { _, _ ->
                finish()
            }
            .show()
    }

    private var progressDialog: androidx.appcompat.app.AlertDialog? = null

    private fun showProgressDialog(message: String) {
        progressDialog = MaterialAlertDialogBuilder(this)
            .setMessage(message)
            .setCancelable(false)
            .create()
        progressDialog?.show()
    }

    private fun hideProgressDialog() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(getColor(R.color.error))
            .show()
    }

    private fun showSuccess(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setBackgroundTint(getColor(R.color.success))
            .show()
    }

    private fun showInfo(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_tpms, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            R.id.action_generate_report -> {
                generateReport()
                true
            }
            R.id.action_help -> {
                showHelp()
                true
            }
            R.id.action_settings -> {
                launchAlertSettings()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun generateReport() {
        val sensors = tpmsService.activeSensors.value
        if (sensors.isEmpty()) {
            showError("No sensor data available to generate report")
            return
        }

        val vehicle = diagnosticService.currentVehicle.value
        if (vehicle == null) {
            showError("No vehicle information available")
            return
        }

        lifecycleScope.launch {
            try {
                showProgressDialog("Generating TPMS report...")

                val reportGenerator = TpmsReportGenerator(this@TpmsActivity)

                // Prepare vehicle info
                val vehicleInfo = TpmsReportGenerator.VehicleInfo(
                    make = vehicle.make,
                    model = vehicle.model,
                    year = vehicle.year,
                    vin = vehicle.vin,
                    licensePlate = "", // Vehicle model doesn't have licensePlate
                    mileage = vehicle.mileage ?: 0
                )

                // Prepare sensor data
                val sensorData = sensors.mapNotNull { sensor ->
                    tpmsService.lastReadings.value[sensor.id]?.let { reading ->
                        TpmsReportGenerator.TpmsSensorData(
                            position = mapToReportPosition(sensor.position.toString()),
                            sensorId = sensor.id,
                            pressure = reading.pressure,
                            temperature = reading.temperature,
                            batteryStatus = mapToReportBatteryStatus(getBatteryStatus(sensor.batteryVoltage)),
                            signalStrength = getSignalStrength(reading),
                            lastUpdate = reading.timestamp
                        )
                    }
                }

                // Get technician name from preferences
                val prefs = PreferenceManager.getDefaultSharedPreferences(this@TpmsActivity)
                val technician = prefs.getString("technician_name", "Unknown") ?: "Unknown"

                // Generate notes
                val notes = buildString {
                    currentVehicleConfig?.let {
                        append("Vehicle TPMS Configuration:\n")
                        append("Frequency: ${it.frequency}\n")
                        append("Protocol: ${it.protocol}\n")
                        append("Relearn Type: ${it.protocol}\n")
                    }
                }

                // Generate the report
                val reportFile = reportGenerator.generateReport(
                    sensorData = sensorData,
                    vehicleInfo = vehicleInfo,
                    technician = technician,
                    notes = notes
                )

                hideProgressDialog()

                // Show options for the generated report
                showReportOptions(reportFile)
            } catch (e: Exception) {
                hideProgressDialog()
                Timber.e(e, "Error generating TPMS report")
                showError("Failed to generate report: ${e.message}")
            }
        }
    }

    private fun mapToReportPosition(position: String): TpmsReportGenerator.SensorPosition {
        return when (position.uppercase()) {
            "FL", "FRONT_LEFT" -> TpmsReportGenerator.SensorPosition.FRONT_LEFT
            "FR", "FRONT_RIGHT" -> TpmsReportGenerator.SensorPosition.FRONT_RIGHT
            "RL", "REAR_LEFT" -> TpmsReportGenerator.SensorPosition.REAR_LEFT
            "RR", "REAR_RIGHT" -> TpmsReportGenerator.SensorPosition.REAR_RIGHT
            "SPARE" -> TpmsReportGenerator.SensorPosition.SPARE
            else -> TpmsReportGenerator.SensorPosition.FRONT_LEFT
        }
    }

    private fun getBatteryStatus(voltage: Float): String {
        return when {
            voltage >= 3.0f -> "GOOD"
            voltage >= 2.5f -> "LOW"
            else -> "CRITICAL"
        }
    }

    private fun getSignalStrength(reading: TpmsService.TpmsReading): Int {
        // Calculate signal strength based on reading data
        // This is a simplified calculation
        return reading.signalStrength // TpmsReading already has signalStrength
    }

    private fun mapToReportBatteryStatus(status: String?): TpmsReportGenerator.BatteryStatus {
        return when (status?.uppercase()) {
            "GOOD", "OK" -> TpmsReportGenerator.BatteryStatus.GOOD
            "LOW" -> TpmsReportGenerator.BatteryStatus.LOW
            "CRITICAL" -> TpmsReportGenerator.BatteryStatus.CRITICAL
            else -> TpmsReportGenerator.BatteryStatus.UNKNOWN
        }
    }

    private fun showReportOptions(file: File) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Report Generated")
            .setMessage("TPMS report has been generated successfully.\n\nFile: ${file.name}")
            .setPositiveButton("View") { _, _ ->
                viewReport(file)
            }
            .setNeutralButton("Share") { _, _ ->
                shareReport(file)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun viewReport(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }

            startActivity(Intent.createChooser(intent, "View Report"))
        } catch (e: Exception) {
            showError("No PDF viewer found")
        }
    }

    private fun shareReport(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "TPMS Service Report")
                putExtra(Intent.EXTRA_TEXT, "Please find attached the TPMS service report.")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }

            startActivity(Intent.createChooser(intent, "Share Report"))
        } catch (e: Exception) {
            showError("Failed to share report")
        }
    }

    private fun showHelp() {
        MaterialAlertDialogBuilder(this)
            .setTitle("TPMS Help")
            .setMessage(
                """
                TPMS (Tire Pressure Monitoring System) Functions:
                
                • Activate Sensors - Detect and activate TPMS sensors
                • Program Sensor - Program new sensors to vehicle
                • Relearn Mode - Trigger vehicle's TPMS relearn procedure
                • Sensor Diagnostics - Diagnose sensor issues
                • Pressure History - View pressure trends over time
                • Alert Settings - Configure pressure and temperature alerts
                
                Tap on any sensor to view detailed information.
                Use the monitor button to start real-time monitoring.
                """.trimIndent()
            )
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
        if (isMonitoring) {
            stopMonitoring()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        progressDialog?.dismiss()
    }
}
