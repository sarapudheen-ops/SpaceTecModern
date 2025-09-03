package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.DiagnosticFeatureAdapter
import com.spacetec.diagnostic.advanced.AdvancedDiagnosticActivity
import com.spacetec.diagnostic.databinding.ActivityDiagnosticBinding
import com.spacetec.diagnostic.models.DTCResult
import com.spacetec.diagnostic.models.DiagnosticFeature
import com.spacetec.diagnostic.reports.generators.ReportGeneratorFactory
import com.spacetec.diagnostic.reports.models.DiagnosticReportData
import com.spacetec.diagnostic.reports.models.ReportFormat
import com.spacetec.diagnostic.services.DiagnosticService
import java.util.Date
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber

class DiagnosticActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var featureAdapter: DiagnosticFeatureAdapter

    private val diagnosticFeatures = listOf(
        DiagnosticFeature("auto_scan", "Auto Scan", "Scan all vehicle ECUs", R.mipmap.ic_launcher),
        DiagnosticFeature("read_codes", "Read Codes", "Read diagnostic trouble codes", R.mipmap.ic_launcher),
        DiagnosticFeature("clear_codes", "Clear Codes", "Clear diagnostic trouble codes", R.mipmap.ic_launcher),
        DiagnosticFeature("live_data", "Live Data", "View real-time sensor data", R.mipmap.ic_launcher),
        DiagnosticFeature("freeze_frame", "Freeze Frame", "View freeze frame data", R.mipmap.ic_launcher),
        DiagnosticFeature("actuator_test", "Actuator Test", "Test vehicle actuators", R.mipmap.ic_launcher),
        DiagnosticFeature("service_functions", "Service Functions", "Perform service resets", R.mipmap.ic_launcher),
        DiagnosticFeature("vehicle_info", "Vehicle Info", "View vehicle information", R.mipmap.ic_launcher),
        DiagnosticFeature("report", "Diagnostic Report", "Generate diagnostic report", R.mipmap.ic_launcher),
        DiagnosticFeature(
            "advanced_diagnosis",
            "Advanced Diagnostics",
            "AI-powered guided diagnostics",
            R.mipmap.ic_launcher
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticBinding.inflate(layoutInflater)
        setContentView(binding.root)

        diagnosticService = DiagnosticService.getInstance(this)
        setupToolbar()
        setupFeatureGrid()
        observeDiagnosticState()

        if (!diagnosticService.isConnected()) {
            showConnectionRequiredDialog()
        }
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Diagnostic Functions"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupFeatureGrid() {
        featureAdapter = DiagnosticFeatureAdapter { feature ->
            handleFeatureClick(feature)
        }
        featureAdapter.submitList(diagnosticFeatures)

        binding.recyclerViewFeatures.apply {
            layoutManager = GridLayoutManager(this@DiagnosticActivity, 3)
            adapter = featureAdapter
        }
    }

    private fun observeDiagnosticState() {
        diagnosticService.connectionState
            .onEach { state -> updateConnectionStatus(state) }
            .launchIn(lifecycleScope)

        diagnosticService.currentVehicle
            .onEach { vehicle ->
                if (vehicle != null) {
                    binding.textVehicleInfo.text = "${vehicle.make} ${vehicle.model} ${vehicle.year}"
                    binding.textVin.text = "VIN: ${vehicle.vin}"
                    binding.cardVehicleInfo.visibility = View.VISIBLE
                } else {
                    binding.cardVehicleInfo.visibility = View.GONE
                }
            }
            .launchIn(lifecycleScope)
    }

    private fun updateConnectionStatus(state: DiagnosticService.ConnectionState) {
        when (state) {
            is DiagnosticService.ConnectionState.Connected -> {
                binding.textConnectionStatus.text = "Connected to ${state.deviceName}"
                binding.imageConnectionStatus.setImageResource(R.drawable.diag_selector_vci_on1)
                identifyVehicle()
            }
            is DiagnosticService.ConnectionState.Connecting -> {
                binding.textConnectionStatus.text = "Connecting..."
                binding.imageConnectionStatus.setImageResource(R.drawable.diag_selector_vci_off1)
            }
            is DiagnosticService.ConnectionState.Disconnected -> {
                binding.textConnectionStatus.text = "Disconnected"
                binding.imageConnectionStatus.setImageResource(R.drawable.diag_selector_vci_off1)
            }
            is DiagnosticService.ConnectionState.Error -> {
                binding.textConnectionStatus.text = "Connection Error"
                binding.imageConnectionStatus.setImageResource(R.drawable.diag_selector_vci_off1)
            }
        }
    }

    private fun handleFeatureClick(feature: DiagnosticFeature) {
        if (!diagnosticService.isConnected()) {
            showConnectionRequiredDialog()
            return
        }

        when (feature.id) {
            "auto_scan" -> launchAutoScan()
            "read_codes" -> launchReadCodes()
            "clear_codes" -> launchClearCodes()
            "live_data" -> launchLiveData()
            "freeze_frame" -> launchFreezeFrame()
            "actuator_test" -> launchActuatorTest()
            "service_functions" -> launchServiceFunctions()
            "vehicle_info" -> launchVehicleInfo()
            "report" -> generateReport()
            "advanced_diagnosis" -> launchAdvancedDiagnostics()
        }
    }

    private fun identifyVehicle() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                diagnosticService.identifyVehicle()
            } catch (e: Exception) {
                Toast.makeText(this@DiagnosticActivity, "Failed to identify vehicle: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun launchAutoScan() {
        startActivity(AutoScanActivity.newIntent(this))
    }

    private fun launchReadCodes() {
        startActivity(ReadCodesActivity.newIntent(this))
    }

    private fun launchClearCodes() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Clear Codes")
            .setMessage("Are you sure you want to clear all diagnostic trouble codes?")
            .setPositiveButton("Clear") { _, _ -> clearCodes() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun clearCodes() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val clearedCount = diagnosticService.clearDTCs()
                Toast.makeText(this@DiagnosticActivity, "Cleared $clearedCount codes successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@DiagnosticActivity, "Failed to clear codes: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun launchLiveData() {
        startActivity(LiveDataActivity.newIntent(this))
    }

    private fun launchFreezeFrame() {
        startActivity(FreezeFrameActivity.newIntent(this))
    }

    private fun launchActuatorTest() {
        startActivity(ActuatorTestActivity.newIntent(this))
    }

    private fun launchServiceFunctions() {
        startActivity(Intent(this, ServiceFunctionsActivity::class.java))
    }

    private fun launchVehicleInfo() {
        startActivity(VehicleInfoActivity.newIntent(this))
    }

    private fun generateReport() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val vehicleInfo = diagnosticService.getVehicleInfo()
                val dtcResults = diagnosticService.readDTCs()
                val liveData = diagnosticService.getCurrentLiveDataSnapshot()

                val reportData = DiagnosticReportData(
                    vehicleInfo = vehicleInfo?.let {
                        com.spacetec.diagnostic.reports.models.VehicleInfo(
                            vin = it.vin,
                            make = it.make,
                            model = it.model,
                            year = it.year,
                            engine = it.engine,
                            transmission = it.transmission,
                            mileage = 0,
                            licenseNumber = null
                        )
                    },
                    dtcCodes = dtcResults.map { dtc ->
                        DTCResult(
                            code = dtc.code,
                            description = dtc.description,
                            status = dtc.status.name,
                            module = dtc.module,
                            severity = dtc.severity,
                            freezeFrameData = emptyMap()
                        )
                    },
                    liveDataSnapshot = liveData,
                    scanDate = Date(),
                    technicianName = "Current User"
                )

                val reportGenerator = ReportGeneratorFactory.getGenerator(ReportFormat.PDF, this@DiagnosticActivity)
                val reportFile = reportGenerator.generateReport(
                    reportData,
                    "${vehicleInfo?.vin ?: "Unknown"}_${System.currentTimeMillis()}.pdf"
                )

                MaterialAlertDialogBuilder(this@DiagnosticActivity)
                    .setTitle("Diagnostic Report Generated")
                    .setMessage("Report saved successfully!\n\nFile: ${reportFile.name}")
                    .setPositiveButton("Share") { _, _ -> shareReport(reportFile) }
                    .setNegativeButton("View") { _, _ -> viewReport(reportFile) }
                    .setNeutralButton("Close", null)
                    .show()
            } catch (e: Exception) {
                Timber.e(e, "Failed to generate report")
                Toast.makeText(this@DiagnosticActivity, "Failed to generate report: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun shareReport(reportFile: java.io.File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", reportFile)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Diagnostic Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(shareIntent, "Share Report"))
    }

    private fun viewReport(reportFile: java.io.File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", reportFile)

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            startActivity(viewIntent)
        } catch (e: android.content.ActivityNotFoundException) {
            Toast.makeText(this, "No PDF viewer found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchAdvancedDiagnostics() {
        startActivity(Intent(this, AdvancedDiagnosticActivity::class.java))
    }

    private fun showConnectionRequiredDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Connection Required")
            .setMessage("Please connect to a diagnostic device first")
            .setPositiveButton("Connect") { _, _ -> finish() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
