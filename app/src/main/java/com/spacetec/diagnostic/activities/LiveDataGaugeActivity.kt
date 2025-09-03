package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ArrayAdapter
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd.OBD2PIDs
import com.spacetec.diagnostic.services.DiagnosticService
import com.spacetec.diagnostic.utils.DataLogger
import com.spacetec.diagnostic.views.AwesomeSpeedometer
import com.spacetec.diagnostic.views.DeluxeSpeedView
import com.spacetec.diagnostic.views.GaugeView
import com.spacetec.diagnostic.views.ProgressiveGauge
import com.spacetec.diagnostic.views.RaySpeedometer
import com.spacetec.diagnostic.views.SpeedView
import com.spacetec.diagnostic.views.TubeSpeedometer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LiveDataGaugeActivity : AppCompatActivity() {

    private lateinit var diagnosticService: DiagnosticService
    private lateinit var gaugeContainer: GridLayout
    private lateinit var dataLogger: DataLogger

    private val activeGauges = mutableMapOf<Int, GaugeWidget>()
    private var dataStreamJob: Job? = null
    private var isLogging = false

    // Common PIDs for gauges
    private val availablePIDs = listOf(
        OBD2PIDs.StandardPID.ENGINE_RPM,
        OBD2PIDs.StandardPID.VEHICLE_SPEED,
        OBD2PIDs.StandardPID.COOLANT_TEMP,
        OBD2PIDs.StandardPID.ENGINE_LOAD,
        OBD2PIDs.StandardPID.THROTTLE_POSITION,
        OBD2PIDs.StandardPID.INTAKE_AIR_TEMP,
        OBD2PIDs.StandardPID.MAF_FLOW_RATE,
        OBD2PIDs.StandardPID.FUEL_LEVEL,
        OBD2PIDs.StandardPID.INTAKE_MANIFOLD_PRESSURE,
        OBD2PIDs.StandardPID.TIMING_ADVANCE,
        OBD2PIDs.StandardPID.FUEL_PRESSURE,
        OBD2PIDs.StandardPID.ABSOLUTE_BAROMETRIC_PRESSURE,
        OBD2PIDs.StandardPID.CONTROL_MODULE_VOLTAGE,
        OBD2PIDs.StandardPID.AMBIENT_AIR_TEMP,
        OBD2PIDs.StandardPID.ENGINE_OIL_TEMP,
        OBD2PIDs.StandardPID.FUEL_RAIL_PRESSURE
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live_data_gauge)

        supportActionBar?.title = "Live Data Gauges"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        diagnosticService = DiagnosticService.getInstance()
        dataLogger = DataLogger(this)

        setupViews()
        setupDefaultGauges()
    }

    private fun setupViews() {
        gaugeContainer = findViewById(R.id.gaugeContainer)

        findViewById<MaterialButton>(R.id.btnAddGauge).setOnClickListener {
            showAddGaugeDialog()
        }

        findViewById<MaterialButton>(R.id.btnStartStop).setOnClickListener {
            toggleDataStream()
        }

        findViewById<MaterialButton>(R.id.btnStartLogging).setOnClickListener {
            toggleLogging()
        }
    }

    private fun setupDefaultGauges() {
        // Add 4 default gauges
        addGauge(OBD2PIDs.StandardPID.ENGINE_RPM, GaugeType.AWESOME_SPEEDOMETER)
        addGauge(OBD2PIDs.StandardPID.VEHICLE_SPEED, GaugeType.DELUXE_SPEED_VIEW)
        addGauge(OBD2PIDs.StandardPID.COOLANT_TEMP, GaugeType.TUBE_SPEEDOMETER)
        addGauge(OBD2PIDs.StandardPID.ENGINE_LOAD, GaugeType.PROGRESSIVE_GAUGE)
    }

    private fun addGauge(pid: OBD2PIDs.StandardPID, type: GaugeType) {
        if (activeGauges.size >= 8) {
            Toast.makeText(this, "Maximum 8 gauges allowed", Toast.LENGTH_SHORT).show()
            return
        }

        val gaugeWidget = GaugeWidget(this, pid, type)
        activeGauges[pid.pid] = gaugeWidget

        // Add to grid layout
        val params = GridLayout.LayoutParams().apply {
            width = 0
            height = GridLayout.LayoutParams.WRAP_CONTENT
            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            setMargins(8, 8, 8, 8)
        }

        gaugeContainer.addView(gaugeWidget.getView(), params)
    }

    private fun toggleDataStream() {
        if (dataStreamJob?.isActive == true) {
            stopDataStream()
        } else {
            startDataStream()
        }
    }

    private fun startDataStream() {
        if (!diagnosticService.isConnected()) {
            Toast.makeText(this, "Not connected to OBD2 adapter", Toast.LENGTH_SHORT).show()
            return
        }

        findViewById<MaterialButton>(R.id.btnStartStop).text = "Stop"

        dataStreamJob = lifecycleScope.launch {
            val pids = activeGauges.keys.toList()

            while (true) {
                try {
                    // Read all PIDs
                    for (pid in pids) {
                        val response = diagnosticService.readPID(pid.toString())
                        response?.let { data ->
                            val pidDef = OBD2PIDs.getPIDById(pid)
                            pidDef?.let {
                                // Convert string response to ByteArray
                                val dataBytes = try {
                                    data.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                                } catch (e: Exception) {
                                    // If conversion fails, use raw string as fallback
                                    data.toByteArray()
                                }
                                val value = it.formula(dataBytes)
                                activeGauges[pid]?.updateValue(value.toFloat())

                                // Log data if logging is active
                                if (isLogging) {
                                    dataLogger.logData(pid, value)
                                }
                            }
                        }
                    }

                    delay(100) // 10Hz update rate
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun stopDataStream() {
        dataStreamJob?.cancel()
        dataStreamJob = null
        findViewById<MaterialButton>(R.id.btnStartStop).text = "Start"
    }

    private fun toggleLogging() {
        if (isLogging) {
            stopLogging()
        } else {
            startLogging()
        }
    }

    private fun startLogging() {
        isLogging = true
        dataLogger.startSession()
        findViewById<MaterialButton>(R.id.btnStartLogging).text = "Stop Logging"
        Toast.makeText(this, "Data logging started", Toast.LENGTH_SHORT).show()
    }

    private fun stopLogging() {
        isLogging = false
        dataLogger.stopSession()
        findViewById<MaterialButton>(R.id.btnStartLogging).text = "Start Logging"

        // Show export options
        showExportDialog()
    }

    private fun showAddGaugeDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_gauge, null)
        val pidSpinner = dialogView.findViewById<Spinner>(R.id.spinnerPID)
        val typeSpinner = dialogView.findViewById<Spinner>(R.id.spinnerGaugeType)

        // Setup PID spinner
        val pidNames = availablePIDs.map { it.name }
        pidSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, pidNames)

        // Setup gauge type spinner
        val gaugeTypes = GaugeType.values().map { it.displayName }
        typeSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, gaugeTypes)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Add Gauge")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val selectedPID = availablePIDs[pidSpinner.selectedItemPosition]
                val selectedType = GaugeType.values()[typeSpinner.selectedItemPosition]

                if (activeGauges.containsKey(selectedPID.pid)) {
                    Toast.makeText(this, "${selectedPID.name} already displayed", Toast.LENGTH_SHORT).show()
                } else {
                    addGauge(selectedPID, selectedType)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showExportDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Export Data")
            .setMessage("Choose export format:")
            .setPositiveButton("CSV") { _, _ ->
                val file = dataLogger.exportToCSV()
                Toast.makeText(this, "Data exported to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("JSON") { _, _ ->
                val file = dataLogger.exportToJSON()
                Toast.makeText(this, "Data exported to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_gauge, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_clear_gauges -> {
                clearAllGauges()
                true
            }
            R.id.action_gauge_settings -> {
                showGaugeSettings()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun clearAllGauges() {
        stopDataStream()
        activeGauges.clear()
        gaugeContainer.removeAllViews()
    }

    private fun showGaugeSettings() {
        // TODO: Implement gauge customization settings
        Toast.makeText(this, "Gauge settings coming soon", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopDataStream()
        if (isLogging) {
            stopLogging()
        }
    }

    /**
     * Gauge widget wrapper
     */
    inner class GaugeWidget(
        private val context: android.content.Context,
        private val pid: OBD2PIDs.StandardPID,
        private val type: GaugeType
    ) {
        private val cardView: MaterialCardView = MaterialCardView(context)
        private val gauge: GaugeView
        private val titleText: TextView
        private val valueText: TextView

        init {
            // Create card layout
            cardView.apply {
                radius = 12f
                cardElevation = 4f
                setContentPadding(16, 16, 16, 16)
            }

            // Create layout
            val layout = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }

            // Create gauge based on type
            gauge = when (type) {
                GaugeType.SPEED_VIEW -> SpeedView(context)
                GaugeType.AWESOME_SPEEDOMETER -> AwesomeSpeedometer(context)
                GaugeType.RAY_SPEEDOMETER -> RaySpeedometer(context)
                GaugeType.DELUXE_SPEED_VIEW -> DeluxeSpeedView(context)
                GaugeType.TUBE_SPEEDOMETER -> TubeSpeedometer(context)
                GaugeType.PROGRESSIVE_GAUGE -> ProgressiveGauge(context)
            }

            // Configure gauge
            gauge.apply {
                speedTextSize = 0f // Hide built-in text
                unitTextSize = 0f
                setMinMaxSpeed(pid.min.toFloat(), pid.max.toFloat())
                unit = pid.units

                // Set appropriate sections based on PID
                when (pid) {
                    OBD2PIDs.StandardPID.ENGINE_RPM -> {
                        clearSections()
                        addSections(
                            com.spacetec.diagnostic.views.GaugeView.Section(0f, 0.6f, 0xFF00FF00.toInt()),
                            com.spacetec.diagnostic.views.GaugeView.Section(0.6f, 0.8f, 0xFFFFFF00.toInt()),
                            com.spacetec.diagnostic.views.GaugeView.Section(0.8f, 1f, 0xFFFF0000.toInt())
                        )
                    }
                    OBD2PIDs.StandardPID.COOLANT_TEMP -> {
                        clearSections()
                        addSections(
                            com.spacetec.diagnostic.views.GaugeView.Section(0f, 0.3f, 0xFF0000FF.toInt()),
                            com.spacetec.diagnostic.views.GaugeView.Section(0.3f, 0.7f, 0xFF00FF00.toInt()),
                            com.spacetec.diagnostic.views.GaugeView.Section(0.7f, 1f, 0xFFFF0000.toInt())
                        )
                    }
                    else -> {
                        // Default sections
                    }
                }
            }

            // Create text views
            titleText = TextView(context).apply {
                text = pid.name
                textSize = 16f
                setTextColor(0xFF000000.toInt())
                gravity = android.view.Gravity.CENTER
            }

            valueText = TextView(context).apply {
                text = "-- ${pid.units}"
                textSize = 24f
                setTextColor(0xFF000000.toInt())
                gravity = android.view.Gravity.CENTER
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            // Add close button
            val closeButton = com.google.android.material.button.MaterialButton(
                context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "✕"
                setOnClickListener {
                    removeGauge()
                }
            }

            // Assemble layout
            layout.addView(titleText)
            layout.addView(
                gauge,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    350
                )
            )
            layout.addView(valueText)
            layout.addView(
                closeButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = android.view.Gravity.CENTER
                }
            )

            cardView.addView(layout)
        }

        fun getView(): View = cardView

        fun updateValue(value: Float) {
            gauge.speedTo(value)
            valueText.text = String.format("%.1f %s", value, pid.units)
        }

        private fun removeGauge() {
            activeGauges.remove(pid.pid)
            gaugeContainer.removeView(cardView)
        }
    }

    enum class GaugeType(val displayName: String) {
        SPEED_VIEW("Classic Gauge"),
        AWESOME_SPEEDOMETER("Awesome Speedometer"),
        RAY_SPEEDOMETER("Ray Speedometer"),
        DELUXE_SPEED_VIEW("Deluxe Gauge"),
        TUBE_SPEEDOMETER("Tube Speedometer"),
        PROGRESSIVE_GAUGE("Progressive Gauge")
    }
}
