package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.adapters.ECUAdapter
import com.spacetec.diagnostic.databinding.ActivityAutoScanBinding
import com.spacetec.diagnostic.models.ECU
import com.spacetec.diagnostic.models.ECUStatus
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class AutoScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAutoScanBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var ecuAdapter: ECUAdapter

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, AutoScanActivity::class.java)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAutoScanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        diagnosticService = DiagnosticService.getInstance(this)

        setupUI()
        observeECUs()
        checkConnectionAndScan()
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Auto Scan"
        }

        ecuAdapter = ECUAdapter { ecu ->
            // Handle ECU click - show DTCs for that ECU
            showECUDetails(ecu)
        }

        binding.recyclerViewEcus.apply {
            layoutManager = LinearLayoutManager(this@AutoScanActivity)
            adapter = ecuAdapter
        }

        binding.buttonRescan.setOnClickListener {
            startAutoScan()
        }

        binding.buttonStopScan.setOnClickListener {
            stopScan()
        }

        binding.buttonClearAll.setOnClickListener {
            clearAllDTCs()
        }
    }

    private fun observeECUs() {
        diagnosticService.ecuList
            .onEach { ecus ->
                ecuAdapter.submitList(ecus)
                updateScanSummary(ecus)
            }
            .launchIn(lifecycleScope)
    }

    private fun checkConnectionAndScan() {
        if (!diagnosticService.isConnected()) {
            binding.apply {
                progressBar.visibility = View.GONE
                textScanStatus.text = "Not connected to vehicle"
                buttonRescan.isEnabled = false
                layoutNoConnection.visibility = View.VISIBLE
                recyclerViewEcus.visibility = View.GONE
            }
        } else {
            binding.layoutNoConnection.visibility = View.GONE
            binding.recyclerViewEcus.visibility = View.VISIBLE
            startAutoScan()
        }
    }

    private fun startAutoScan() {
        lifecycleScope.launch {
            binding.apply {
                progressBar.visibility = View.VISIBLE
                buttonRescan.isEnabled = false
                buttonStopScan.visibility = View.VISIBLE
                textScanStatus.text = "Initializing scan..."
                cardSummary.visibility = View.GONE
            }

            try {
                // Clear previous results
                ecuAdapter.submitList(emptyList())

                // Start scanning all ECUs
                binding.textScanStatus.text = "Scanning ECUs..."
                val ecus = diagnosticService.scanECUs()

                if (ecus.isEmpty()) {
                    binding.textScanStatus.text = "No ECUs found"
                    return@launch
                }

                binding.textScanStatus.text = "Found ${ecus.size} ECUs, reading DTCs..."

                // Scan each ECU for DTCs
                var totalDTCs = 0
                var currentEcu = 0

                for (ecu in ecus) {
                    currentEcu++
                    binding.textScanStatus.text = "Scanning ${ecu.name} ($currentEcu/${ecus.size})..."

                    try {
                        val dtcs = diagnosticService.readDTCsForECU(ecu.address.removePrefix("0x"))
                        ecu.dtcCount = dtcs.size
                        totalDTCs += dtcs.size

                        // Update the ECU status based on DTCs
                        ecu.status = when {
                            dtcs.isEmpty() -> ECUStatus.ACTIVE
                            dtcs.any { it.status == com.spacetec.diagnostic.models.DTCStatus.ACTIVE } -> ECUStatus.ERROR
                            else -> ECUStatus.WARNING
                        }
                    } catch (e: Exception) {
                        ecu.status = ECUStatus.INACTIVE
                    }

                    // Update the list after each ECU is scanned
                    ecuAdapter.notifyItemChanged(currentEcu - 1)
                }

                binding.textScanStatus.text = "Scan complete"
                binding.cardSummary.visibility = View.VISIBLE
                updateScanSummary(ecus)
            } catch (e: Exception) {
                binding.textScanStatus.text = "Scan failed: ${e.message}"
            } finally {
                binding.apply {
                    progressBar.visibility = View.GONE
                    buttonRescan.isEnabled = true
                    buttonStopScan.visibility = View.GONE
                }
            }
        }
    }

    private fun stopScan() {
        // Cancel the scan coroutine if needed
        binding.apply {
            progressBar.visibility = View.GONE
            buttonRescan.isEnabled = true
            buttonStopScan.visibility = View.GONE
            textScanStatus.text = "Scan stopped"
        }
    }

    private fun updateScanSummary(ecus: List<ECU>) {
        val activeCount = ecus.count { it.status == ECUStatus.ACTIVE }
        val errorCount = ecus.count { it.status == ECUStatus.ERROR }
        val warningCount = ecus.count { it.status == ECUStatus.WARNING }
        val totalDTCs = ecus.sumOf { it.dtcCount }

        binding.apply {
            textEcuSummary.text = "${ecus.size} ECUs Total"
            textActiveEcus.text = "$activeCount Active"
            textErrorEcus.text = "$errorCount with Errors"
            textWarningEcus.text = "$warningCount with Warnings"
            textTotalDtcs.text = "$totalDTCs DTCs Found"

            // Enable clear all button if there are DTCs
            buttonClearAll.isEnabled = totalDTCs > 0
        }
    }

    private fun showECUDetails(ecu: ECU) {
        // Navigate to ECU details or show in a dialog
        val intent = ReadCodesActivity.newIntent(this).apply {
            putExtra("ecu_address", ecu.address)
            putExtra("ecu_name", ecu.name)
        }
        startActivity(intent)
    }

    private fun clearAllDTCs() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Clear All DTCs")
            .setMessage("Are you sure you want to clear all diagnostic trouble codes from all ECUs?")
            .setPositiveButton("Clear All") { _, _ ->
                lifecycleScope.launch {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.textScanStatus.text = "Clearing all DTCs..."

                    try {
                        val clearedCount = diagnosticService.clearDTCs()
                        binding.textScanStatus.text = "Cleared $clearedCount DTCs"
                        // Rescan after clearing
                        startAutoScan()
                    } catch (e: Exception) {
                        binding.textScanStatus.text = "Failed to clear DTCs"
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
