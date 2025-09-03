package com.spacetec.diagnostic.ui.visualization

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.databinding.ActivityCar3dVisualizationBinding
import com.spacetec.diagnostic.models.DTC
import com.spacetec.diagnostic.models.DTCStatus
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Car3DVisualizationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCar3dVisualizationBinding
    private lateinit var vciManager: VCIManager

    // Component mapping for DTC codes to visual components
    private val componentMapping = mapOf(
        // Engine related
        "P0171" to CarComponent.MAF_SENSOR,
        "P0172" to CarComponent.MAF_SENSOR,
        "P0101" to CarComponent.MAF_SENSOR,
        "P0102" to CarComponent.MAF_SENSOR,
        "P0103" to CarComponent.MAF_SENSOR,

        // Oil pressure
        "P0520" to CarComponent.OIL_PRESSURE_SENSOR,
        "P0521" to CarComponent.OIL_PRESSURE_SENSOR,
        "P0522" to CarComponent.OIL_PRESSURE_SENSOR,
        "P0523" to CarComponent.OIL_PRESSURE_SENSOR,

        // Coolant temperature
        "P0115" to CarComponent.COOLANT_TEMP_SENSOR,
        "P0116" to CarComponent.COOLANT_TEMP_SENSOR,
        "P0117" to CarComponent.COOLANT_TEMP_SENSOR,
        "P0118" to CarComponent.COOLANT_TEMP_SENSOR,

        // Oxygen sensors
        "P0130" to CarComponent.O2_SENSOR_FRONT,
        "P0131" to CarComponent.O2_SENSOR_FRONT,
        "P0132" to CarComponent.O2_SENSOR_FRONT,
        "P0136" to CarComponent.O2_SENSOR_REAR,
        "P0137" to CarComponent.O2_SENSOR_REAR,

        // Transmission
        "P0700" to CarComponent.TRANSMISSION,
        "P0715" to CarComponent.TRANSMISSION,
        "P0720" to CarComponent.TRANSMISSION,

        // ABS
        "C0035" to CarComponent.ABS_FRONT_LEFT,
        "C0040" to CarComponent.ABS_FRONT_RIGHT,
        "C0045" to CarComponent.ABS_REAR_LEFT,
        "C0050" to CarComponent.ABS_REAR_RIGHT,

        // Battery/Charging
        "P0562" to CarComponent.BATTERY,
        "P0563" to CarComponent.BATTERY,
        "P0620" to CarComponent.ALTERNATOR,
        "P0621" to CarComponent.ALTERNATOR
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCar3dVisualizationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        vciManager = VCIManager(this)

        setupVisualization()
        setupToolbar()
        setupControls()

        // Check connection status
        if (vciManager.isConnected()) {
            showConnectedState()
            loadDiagnosticData()
        } else {
            showDisconnectedState()
        }
    }

    private fun setupVisualization() {
        val car3dView = binding.car3dView

        // Setup component click listener
        car3dView.setOnComponentClickListener { component ->
            showComponentDetails(component)
        }

        // Initialize with current connection state
        if (vciManager.isConnected()) {
            car3dView.showScannerConnected()
        } else {
            car3dView.showScannerDisconnected()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Vehicle Diagnostics X-Ray"
        }
        binding.toolbar.setNavigationOnClickListener { onBackPressed() }
    }

    private fun setupControls() {
        val car3dView = binding.car3dView

        // Rotation controls
        binding.btnRotateLeft.setOnClickListener {
            car3dView.rotateCamera(-30f)
        }

        binding.btnRotateRight.setOnClickListener {
            car3dView.rotateCamera(30f)
        }

        // View mode controls
        binding.chipExterior.setOnClickListener {
            car3dView.setViewMode(ViewMode.EXTERIOR)
        }

        binding.chipEngine.setOnClickListener {
            car3dView.setViewMode(ViewMode.ENGINE_BAY)
        }

        binding.chipInterior.setOnClickListener {
            car3dView.setViewMode(ViewMode.INTERIOR)
        }

        binding.chipUndercarriage.setOnClickListener {
            car3dView.setViewMode(ViewMode.UNDERCARRIAGE)
        }

        // Refresh button
        binding.btnRefresh.setOnClickListener {
            loadDiagnosticData()
        }
    }

    private fun showConnectedState() {
        binding.connectionStatus.apply {
            text = "Scanner Connected"
            setBackgroundColor(getColor(android.R.color.holo_green_dark))
        }
        binding.car3dView.showScannerConnected()
    }

    private fun showDisconnectedState() {
        binding.connectionStatus.apply {
            text = "Scanner Disconnected"
            setBackgroundColor(getColor(android.R.color.holo_red_dark))
        }
        binding.car3dView.showScannerDisconnected()
    }

    private fun loadDiagnosticData() {
        binding.progressBar.visibility = View.VISIBLE
        binding.statusText.text = "Scanning vehicle systems..."

        lifecycleScope.launch {
            try {
                // Simulate reading DTCs from all systems
                val dtcs = mutableListOf<DTC>()

                // Read from different modules
                val modules = listOf("ECM", "TCM", "ABS", "BCM", "SRS")
                for (module in modules) {
                    binding.statusText.text = "Scanning $module..."
                    // In real implementation, this would read actual DTCs
                    // For now, we'll simulate some DTCs
                    delay(500)
                }

                // Example DTCs for demonstration
                dtcs.add(DTC("P0171", "System Too Lean Bank 1", DTCStatus.ACTIVE, "ECM", "0x01"))
                dtcs.add(DTC("P0522", "Engine Oil Pressure Sensor/Switch Low", DTCStatus.ACTIVE, "ECM", "0x01"))
                dtcs.add(DTC("C0035", "Left Front Wheel Speed Sensor Circuit", DTCStatus.PENDING, "ABS", "0x03"))

                // Update visualization with DTCs
                updateVisualizationWithDTCs(dtcs)

                binding.progressBar.visibility = View.GONE
                binding.statusText.text = "Found ${dtcs.size} issue(s)"
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                binding.statusText.text = "Error: ${e.message}"
            }
        }
    }

    private fun updateVisualizationWithDTCs(dtcs: List<DTC>) {
        val car3dView = binding.car3dView

        // Clear previous highlights
        car3dView.clearAlerts()

        // Highlight components based on DTCs
        for (dtc in dtcs) {
            val component = componentMapping[dtc.code]
            if (component != null) {
                val severity = when (dtc.status) {
                    DTCStatus.ACTIVE -> AlertSeverity.HIGH
                    DTCStatus.PENDING -> AlertSeverity.MEDIUM
                    DTCStatus.PERMANENT -> AlertSeverity.CRITICAL
                    DTCStatus.HISTORY -> AlertSeverity.LOW
                    else -> AlertSeverity.LOW
                }
                car3dView.highlightComponent(component, severity, dtc.description)
            }
        }

        // Update info panel
        updateInfoPanel(dtcs)
    }

    private fun updateInfoPanel(dtcs: List<DTC>) {
        val criticalCount = dtcs.count { it.status == DTCStatus.PERMANENT }
        val warningCount = dtcs.count { it.status == DTCStatus.ACTIVE }
        val pendingCount = dtcs.count { it.status == DTCStatus.PENDING }

        binding.criticalIssuesCount.text = criticalCount.toString()
        binding.warningIssuesCount.text = warningCount.toString()
        binding.pendingIssuesCount.text = pendingCount.toString()
    }

    private fun showComponentDetails(component: CarComponent) {
        val details = mapOf("Component" to component.name, "Status" to "OK", "Voltage" to "12.5V")

        ComponentDetailsDialog(this, component, details).show()
    }
}

enum class CarComponent {
    // Engine components
    ENGINE_BLOCK,
    MAF_SENSOR,
    THROTTLE_BODY,
    FUEL_INJECTORS,
    SPARK_PLUGS,
    OIL_PRESSURE_SENSOR,
    COOLANT_TEMP_SENSOR,
    O2_SENSOR_FRONT,
    O2_SENSOR_REAR,

    // Transmission
    TRANSMISSION,

    // Suspension & Brakes
    ABS_FRONT_LEFT,
    ABS_FRONT_RIGHT,
    ABS_REAR_LEFT,
    ABS_REAR_RIGHT,
    BRAKE_PADS_FRONT,
    BRAKE_PADS_REAR,

    // Electrical
    BATTERY,
    ALTERNATOR,
    STARTER_MOTOR,

    // Body
    AIRBAG_DRIVER,
    AIRBAG_PASSENGER,
    DOOR_MODULE_FL,
    DOOR_MODULE_FR,
    DOOR_MODULE_RL,
    DOOR_MODULE_RR
}

enum class ViewMode {
    EXTERIOR,
    ENGINE_BAY,
    INTERIOR,
    UNDERCARRIAGE
}

enum class AlertSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
