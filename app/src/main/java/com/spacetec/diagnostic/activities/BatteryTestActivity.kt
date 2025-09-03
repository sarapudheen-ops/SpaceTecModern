package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.BatteryFunctionAdapter
import com.spacetec.diagnostic.adapters.BatteryInfoAdapter
import com.spacetec.diagnostic.databinding.ActivityBatteryTestBinding
import com.spacetec.diagnostic.models.BatteryFunction
import com.spacetec.diagnostic.services.battery.BatteryTestingService
import com.spacetec.diagnostic.viewmodels.BatteryTestViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BatteryTestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBatteryTestBinding
    private val viewModel: BatteryTestViewModel by viewModels()

    @Inject
    lateinit var batteryTestingService: BatteryTestingService

    private lateinit var batteryInfoAdapter: BatteryInfoAdapter
    private lateinit var functionAdapter: BatteryFunctionAdapter

    private var progressDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBatteryTestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerViews()
        setupObservers()
        setupClickListeners()

        lifecycleScope.launch {
            batteryTestingService.initialize()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Battery Testing"
        }
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupRecyclerViews() {
        batteryInfoAdapter = BatteryInfoAdapter()
        binding.recyclerViewBatteryInfo.apply {
            layoutManager = LinearLayoutManager(this@BatteryTestActivity)
            adapter = batteryInfoAdapter
        }

        functionAdapter = BatteryFunctionAdapter { function ->
            handleFunctionClick(function)
        }
        binding.recyclerViewFunctions.apply {
            layoutManager = GridLayoutManager(this@BatteryTestActivity, 2)
            adapter = functionAdapter
        }

        val functions = listOf(
            BatteryFunction("detect", "Detect Battery", R.drawable.ic_search, "Auto-detect battery type"),
            BatteryFunction(
                "comprehensive",
                "Comprehensive Test",
                R.drawable.ic_battery_test,
                "Full battery health analysis"
            ),
            BatteryFunction("lithium", "Lithium Battery Test", R.drawable.ic_battery_lithium, "Test lithium batteries"),
            BatteryFunction("charging", "Charging System", R.drawable.ic_charging, "Test alternator and charging"),
            BatteryFunction("starting", "Starting System", R.drawable.ic_engine_start, "Test starter motor"),
            BatteryFunction("report", "Generate Report", R.drawable.ic_report, "Create test report")
        )
        functionAdapter.submitList(functions)
    }

    private fun setupObservers() {
        batteryTestingService.currentBatteryInfo.onEach { batteryInfo ->
            if (batteryInfo != null) {
                updateBatteryDisplay(batteryInfo)
            }
        }.launchIn(lifecycleScope)

        batteryTestingService.testProgress.onEach { progress ->
            updateProgress(progress)
        }.launchIn(lifecycleScope)
    }

    private fun setupClickListeners() {
        binding.fabMockMode.setOnClickListener {
            toggleMockMode()
        }
    }

    private fun handleFunctionClick(function: BatteryFunction) {
        when (function.id) {
            "detect" -> detectBattery()
            "comprehensive" -> startComprehensiveTest()
            "lithium" -> startLithiumTest()
            "charging" -> startChargingSystemTest()
            "starting" -> startStartingSystemTest()
            "report" -> generateReport()
        }
    }

    private fun detectBattery() {
        lifecycleScope.launch {
            showProgressDialog("Detecting battery...")
            try {
                val batteryInfo = batteryTestingService.detectBattery()
                dismissProgressDialog()
                if (batteryInfo != null) {
                    showSuccessMessage("Battery detected successfully")
                } else {
                    showErrorMessage("Failed to detect battery")
                }
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Error: ${e.message}")
            }
        }
    }

    private fun startComprehensiveTest() {
        if (batteryTestingService.currentBatteryInfo.value == null) {
            showErrorMessage("Please detect battery first")
            return
        }
        lifecycleScope.launch {
            showProgressDialog("Running comprehensive test...")
            try {
                val result = batteryTestingService.performComprehensiveTest()
                dismissProgressDialog()
                showTestResultDialog(result)
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Test failed: ${e.message}")
            }
        }
    }

    private fun startLithiumTest() {
        val currentBattery = batteryTestingService.currentBatteryInfo.value
        if (currentBattery == null || !currentBattery.type.name.contains("LITHIUM")) {
            showErrorMessage("Please detect a lithium battery first")
            return
        }

        lifecycleScope.launch {
            showProgressDialog("Testing lithium battery...")
            try {
                val result = batteryTestingService.performLithiumBatteryTest()
                dismissProgressDialog()
                if (result != null) {
                    showLithiumTestResultDialog(result)
                } else {
                    showErrorMessage("Failed to get lithium test results.")
                }
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Test failed: ${e.message}")
            }
        }
    }

    private fun startChargingSystemTest() {
        lifecycleScope.launch {
            showProgressDialog("Testing charging system...")
            try {
                val result = batteryTestingService.performChargingSystemTest()
                dismissProgressDialog()
                showChargingTestResultDialog(result)
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Test failed: ${e.message}")
            }
        }
    }

    private fun startStartingSystemTest() {
        lifecycleScope.launch {
            showProgressDialog("Testing starting system...")
            try {
                val result = batteryTestingService.performStartingSystemTest()
                dismissProgressDialog()
                showStartingTestResultDialog(result)
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Test failed: ${e.message}")
            }
        }
    }

    private fun generateReport() {
        lifecycleScope.launch {
            showProgressDialog("Generating report...")
            try {
                val report = batteryTestingService.generateReport()
                dismissProgressDialog()
                val intent = Intent(this@BatteryTestActivity, BatteryReportActivity::class.java).apply {
                    putExtra("report", report)
                }
                startActivity(intent)
            } catch (e: Exception) {
                dismissProgressDialog()
                showErrorMessage("Failed to generate report: ${e.message}")
            }
        }
    }

    private fun updateBatteryDisplay(batteryInfo: BatteryTestingService.BatteryInfo) {
        val infoItems = mutableListOf<Pair<String, String>>().apply {
            add("Type" to batteryInfo.type.name)
            add("Voltage" to "${batteryInfo.voltage}V")
            add("Capacity" to "${batteryInfo.capacity}Ah")
            add("Standard" to batteryInfo.standard.name)
            batteryInfo.temperature.let { add("Temperature" to "$it°C") }
            batteryInfo.internalResistance?.let { add("Internal Resistance" to "${it}mΩ") }
            batteryInfo.stateOfCharge?.let { add("State of Charge" to "$it%") }
        }
        batteryInfoAdapter.submitList(infoItems)

        binding.batteryStatusCard.visibility = View.VISIBLE
        binding.textBatteryStatus.text = "Battery Connected"
        binding.imageBatteryStatus.setImageResource(
            if (batteryInfo.type.name.contains("LITHIUM")) {
                R.drawable.ic_battery_lithium
            } else if (batteryInfo.type.name.contains("LEAD_ACID")) {
                R.drawable.ic_battery_lead_acid
            } else {
                R.drawable.ic_battery_unknown
            }
        )
    }

    private fun updateProgress(progress: Float) {
        if (progress > 0 && progress < 100) {
            progressDialog?.setMessage("Testing... ${progress.toInt()}%")
        }
    }

    private fun toggleMockMode() {
        val newState = !batteryTestingService.isMockMode
        batteryTestingService.isMockMode = newState
        binding.fabMockMode.setImageResource(if (newState) R.drawable.ic_mock_on else R.drawable.ic_mock_off)
        showSuccessMessage(if (newState) "Mock mode enabled" else "Mock mode disabled")
    }

    private fun showTestResultDialog(result: BatteryTestingService.BatteryTestResult) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Test Results")
            .setMessage(
                buildString {
                    appendLine("Health Status: ${result.healthStatus}")
                    result.stateOfHealth?.let { appendLine("State of Health: $it%") }
                    result.voltage?.let { appendLine("Voltage: ${it}V") }
                    result.internalResistance?.let { appendLine("Internal Resistance: ${it}mΩ") }
                    if (result.recommendations.isNotEmpty()) {
                        appendLine()
                        appendLine("Recommendations:")
                        result.recommendations.forEach { appendLine("• $it") }
                    }
                }
            )
            .setPositiveButton("OK", null)
            .setNeutralButton("Save Report") { _, _ -> generateReport() }
            .show()
    }

    private fun showLithiumTestResultDialog(result: BatteryTestingService.LithiumBatteryData) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Lithium Battery Test Results")
            .setMessage(
                buildString {
                    appendLine("Cell Count: ${result.cellCount}")
                    appendLine("Total Voltage: ${result.totalVoltage}V")
                    appendLine("Min Cell Voltage: ${result.minCellVoltage}V")
                    appendLine("Max Cell Voltage: ${result.maxCellVoltage}V")
                    appendLine("Voltage Difference: ${result.voltageDifference}V")
                    appendLine()
                    appendLine("Cell Voltages:")
                    result.cellVoltages.forEachIndexed { index, voltage ->
                        appendLine("Cell ${index + 1}: ${voltage}V")
                    }
                }
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showChargingTestResultDialog(result: BatteryTestingService.ChargingSystemResult) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Charging System Test Results")
            .setMessage(
                buildString {
                    appendLine("Status: ${if (result.isNormal) "NORMAL" else "ABNORMAL"}")
                    appendLine("No Load Voltage: ${result.noLoadVoltage}V")
                    appendLine("Load Voltage: ${result.loadVoltage}V")
                    appendLine("Ripple Voltage: ${result.rippleVoltage}V")
                    result.diodeTest?.let { appendLine("Diode Test: $it") }
                }
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showStartingTestResultDialog(result: BatteryTestingService.StartingSystemResult) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Starting System Test Results")
            .setMessage(
                buildString {
                    appendLine("Status: ${if (result.isNormal) "NORMAL" else "ABNORMAL"}")
                    appendLine("Starting Voltage: ${result.startingVoltage}V")
                    appendLine("Starting Current: ${result.startingCurrent}A")
                    appendLine("Starting Time: ${result.startingTime}ms")
                }
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showProgressDialog(message: String) {
        progressDialog = MaterialAlertDialogBuilder(this)
            .setMessage(message)
            .setCancelable(false)
            .create()
        progressDialog?.show()
    }

    private fun dismissProgressDialog() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    private fun showSuccessMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setBackgroundTint(getColor(android.R.color.holo_green_dark))
            .show()
    }

    private fun showErrorMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(getColor(android.R.color.holo_red_dark))
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        progressDialog?.dismiss()
    }
}
