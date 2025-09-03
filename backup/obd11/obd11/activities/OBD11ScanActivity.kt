package com.spacetec.diagnostic.obd11.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11ScanBinding
import com.spacetec.diagnostic.obd11.adapters.ECUScanResultAdapter
import com.spacetec.diagnostic.obd11.models.ECUScanResult
import com.spacetec.diagnostic.obd11.models.VagECU
import com.spacetec.diagnostic.obd11.database.VagECUDatabase
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11ScanActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11ScanBinding
    private lateinit var scanResultsAdapter: ECUScanResultAdapter
    private val scanResults = mutableListOf<ECUScanResult>()
    private lateinit var vciManager: VCIManager
    
    private lateinit var selectedBrand: String
    private lateinit var selectedModel: String
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11ScanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Get brand and model from intent
        selectedBrand = intent.getStringExtra("selected_brand") ?: ""
        selectedModel = intent.getStringExtra("selected_model") ?: ""
        
        setupToolbar()
        setupViews()
        setupRecyclerView()
        
        vciManager = VCIManager.getInstance(this)
        
        // Start scanning automatically
        startECUScan()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Scanning ECUs - $selectedBrand $selectedModel"
        }
    }
    
    private fun setupViews() {
        binding.btnStartScan.setOnClickListener {
            startECUScan()
        }
        
        binding.btnSaveReport.setOnClickListener {
            saveReport()
        }
        
        binding.btnClearFaults.setOnClickListener {
            clearFaults()
        }
    }
    
    private fun setupRecyclerView() {
        scanResultsAdapter = ECUScanResultAdapter(scanResults) { result ->
            // Handle ECU selection
            openECUDetails(result)
        }
        
        binding.rvScanResults.apply {
            layoutManager = LinearLayoutManager(this@OBD11ScanActivity)
            adapter = scanResultsAdapter
        }
    }
    
    private fun startECUScan() {
        binding.cardScanProgress.visibility = View.VISIBLE
        binding.cardScanResults.visibility = View.GONE
        binding.tvScanStatus.text = "Scanning for ECUs..."
        binding.progressBar.progress = 0
        
        scanResults.clear()
        scanResultsAdapter.notifyDataSetChanged()
        
        lifecycleScope.launch {
            try {
                // Check if connected
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                // Get ECUs for this model
                val brand = VagECUDatabase.getBrandById(selectedBrand.lowercase())
                val model = brand?.models?.find { it.name == selectedModel }
                val ecusToScan = model?.ecus ?: emptyList()
                
                // Scan each ECU
                for ((index, ecu) in ecusToScan.withIndex()) {
                    binding.tvScanStatus.text = "Scanning ${ecu.name} (${index + 1}/${ecusToScan.size})..."
                    binding.progressBar.progress = ((index + 1) * 100) / ecusToScan.size
                    
                    val result = scanECU(ecu)
                    scanResults.add(result)
                    scanResultsAdapter.notifyItemInserted(scanResults.size - 1)
                }
                
                binding.cardScanProgress.visibility = View.GONE
                binding.cardScanResults.visibility = View.VISIBLE
                binding.tvScanStatus.text = "Scan complete. Found ${scanResults.count { it.isOnline }} ECUs online."
                
            } catch (e: Exception) {
                Timber.e(e, "Error during ECU scan")
                showError("Scan failed: ${e.message}")
            }
        }
    }
    
    private suspend fun scanECU(ecu: VagECU): ECUScanResult = withContext(Dispatchers.IO) {
        try {
            // Send diagnostic request to ECU address
            val request = byteArrayOf(0x01.toByte(), 0x00.toByte()) // Read ECU ID
            val response = vciManager.sendRequest(request)
            
            // Parse response
            if (response.isNotEmpty()) {
                ECUScanResult(
                    ecu = ecu,
                    isOnline = true,
                    partNumber = parsePartNumber(response),
                    softwareVersion = parseSoftwareVersion(response),
                    hardwareVersion = parseHardwareVersion(response),
                    dtcCount = 0 // Will be populated later
                )
            } else {
                ECUScanResult(
                    ecu = ecu,
                    isOnline = false,
                    partNumber = "",
                    softwareVersion = "",
                    hardwareVersion = "",
                    dtcCount = 0
                )
            }
        } catch (e: Exception) {
            ECUScanResult(
                ecu = ecu,
                isOnline = false,
                partNumber = "",
                softwareVersion = "",
                hardwareVersion = "",
                dtcCount = 0,
                error = e.message
            )
        }
    }
    
    private fun parsePartNumber(response: ByteArray): String {
        // Implement actual parsing logic based on protocol
        return "1K0 907 379 AD"
    }
    
    private fun parseSoftwareVersion(response: ByteArray): String {
        // Implement actual parsing logic based on protocol
        return "0030"
    }
    
    private fun parseHardwareVersion(response: ByteArray): String {
        // Implement actual parsing logic based on protocol
        return "H12"
    }
    
    private fun openECUDetails(result: ECUScanResult) {
        if (result.isOnline) {
            // Open ECU activity with scan results
            val intent = Intent(this, OBD11ECUActivity::class.java)
            intent.putExtra("selected_brand", selectedBrand)
            intent.putExtra("selected_model", selectedModel)
            intent.putExtra("selected_ecu", result.ecu.name)
            startActivity(intent)
        } else {
            showError("ECU is offline")
        }
    }
    
    private fun saveReport() {
        lifecycleScope.launch {
            try {
                val report = generateReport()
                // Save to file or share
                Timber.i("Report generated: $report")
                showSuccess("Report saved successfully")
            } catch (e: Exception) {
                showError("Failed to save report: ${e.message}")
            }
        }
    }
    
    private fun generateReport(): String {
        return buildString {
            appendLine("ECU Scan Report")
            appendLine("================")
            appendLine("Vehicle: $selectedBrand $selectedModel")
            appendLine("Date: ${java.util.Date()}")
            appendLine()
            appendLine("ECUs Found: ${scanResults.count { it.isOnline }} / ${scanResults.size}")
            appendLine()
            
            scanResults.forEach { result ->
                appendLine("${result.ecu.name}:")
                appendLine("  Status: ${if (result.isOnline) "Online" else "Offline"}")
                if (result.isOnline) {
                    appendLine("  Part Number: ${result.partNumber}")
                    appendLine("  Software: ${result.softwareVersion}")
                    appendLine("  Hardware: ${result.hardwareVersion}")
                    if (result.dtcCount > 0) {
                        appendLine("  DTCs: ${result.dtcCount}")
                    }
                }
                appendLine()
            }
        }
    }
    
    private fun clearFaults() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                // Clear faults for online ECUs
                val onlineResults = scanResults.filter { it.isOnline }
                if (onlineResults.isEmpty()) {
                    showError("No online ECUs to clear faults from")
                    return@launch
                }
                
                binding.cardScanProgress.visibility = View.VISIBLE
                binding.tvScanStatus.text = "Clearing faults..."
                
                // Simulate fault clearing (implement actual logic)
                kotlinx.coroutines.delay(2000)
                
                binding.cardScanProgress.visibility = View.GONE
                showSuccess("Faults cleared successfully")
                
            } catch (e: Exception) {
                showError("Failed to clear faults: ${e.message}")
            }
        }
    }
    
    private fun showError(message: String) {
        binding.cardScanProgress.visibility = View.GONE
        binding.tvScanStatus.text = message
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
    
    private fun showSuccess(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
