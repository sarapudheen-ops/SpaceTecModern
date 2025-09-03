package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityObd11FaultCodesBinding
import com.spacetec.diagnostic.obd11.adapters.FaultCodesAdapter
import com.spacetec.diagnostic.obd11.models.FaultCode
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11FaultCodesActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11FaultCodesBinding
    private lateinit var faultCodesAdapter: FaultCodesAdapter
    private val allFaultCodes = mutableListOf<FaultCode>()
    private val displayedFaultCodes = mutableListOf<FaultCode>()
    private lateinit var vciManager: VCIManager
    
    private var currentFilter = FaultCodeFilter.ALL
    
    enum class FaultCodeFilter {
        ALL, ACTIVE, PENDING, PERMANENT, HISTORY
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11FaultCodesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupTabs()
        setupRecyclerView()
        setupViews()
        
        vciManager = VCIManager.getInstance(this)
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Fault Codes Scanner"
        }
    }
    
    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> filterFaultCodes(FaultCodeFilter.ALL)
                    1 -> filterFaultCodes(FaultCodeFilter.ACTIVE)
                    2 -> filterFaultCodes(FaultCodeFilter.PENDING)
                    3 -> filterFaultCodes(FaultCodeFilter.PERMANENT)
                    4 -> filterFaultCodes(FaultCodeFilter.HISTORY)
                }
            }
            
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }
    
    private fun setupRecyclerView() {
        faultCodesAdapter = FaultCodesAdapter(displayedFaultCodes) { faultCode ->
            showFaultCodeDetails(faultCode)
        }
        
        binding.rvFaultCodes.apply {
            layoutManager = LinearLayoutManager(this@OBD11FaultCodesActivity)
            adapter = faultCodesAdapter
        }
    }
    
    private fun setupViews() {
        binding.btnScanFaults.setOnClickListener {
            scanForFaultCodes()
        }
        
        binding.swipeRefreshLayout.setOnRefreshListener {
            scanForFaultCodes()
        }
    }
    
    private fun scanForFaultCodes() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    binding.swipeRefreshLayout.isRefreshing = false
                    return@launch
                }
                
                showProgress(true, "Scanning for fault codes...")
                
                // Clear existing codes
                allFaultCodes.clear()
                
                // Scan all ECUs for fault codes
                val faultCodes = performFullSystemScan()
                
                withContext(Dispatchers.Main) {
                    allFaultCodes.addAll(faultCodes)
                    filterFaultCodes(currentFilter)
                    
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    
                    updateSummary()
                    
                    if (allFaultCodes.isEmpty()) {
                        showSuccess("No fault codes found!")
                    }
                }
                
            } catch (e: Exception) {
                Timber.e(e, "Error scanning fault codes")
                withContext(Dispatchers.Main) {
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    showError("Scan failed: ${e.message}")
                }
            }
        }
    }
    
    private suspend fun performFullSystemScan(): List<FaultCode> = withContext(Dispatchers.IO) {
        val foundCodes = mutableListOf<FaultCode>()
        
        // Common ECU addresses to scan
        val ecuList = listOf(
            0x01 to "Engine",
            0x02 to "Transmission",
            0x03 to "ABS",
            0x08 to "HVAC",
            0x09 to "Central Electronics",
            0x15 to "Airbag",
            0x17 to "Instrument Cluster",
            0x19 to "CAN Gateway",
            0x44 to "Steering Assist",
            0x55 to "Headlight Range"
        )
        
        for ((address, ecuName) in ecuList) {
            try {
                val codes = scanECUForCodes(address, ecuName)
                foundCodes.addAll(codes)
            } catch (e: Exception) {
                Timber.d("No response from $ecuName ECU")
            }
        }
        
        foundCodes
    }
    
    private suspend fun scanECUForCodes(ecuAddress: Int, ecuName: String): List<FaultCode> {
        val codes = mutableListOf<FaultCode>()
        
        // Request DTCs
        val request = byteArrayOf(
            0x19.toByte(), // Read DTC Information
            0x02.toByte(), // Report DTC by status mask
            0xFF.toByte()  // All DTCs
        )
        
        val response = vciManager.sendRequest(request)
        
        if (response.isNotEmpty() && response[0] == 0x59.toByte()) {
            // Parse DTCs from response
            val dtcData = response.drop(3) // Skip header
            
            for (i in dtcData.indices step 4) {
                if (i + 3 < dtcData.size) {
                    val dtcHigh = dtcData[i]
                    val dtcLow = dtcData[i + 1]
                    val status = dtcData[i + 2]
                    
                    val code = parseDTCCode(dtcHigh, dtcLow)
                    val faultCode = FaultCode(
                        code = code,
                        description = getDTCDescription(code),
                        ecuName = ecuName,
                        ecuAddress = String.format("%02X", ecuAddress),
                        status = parseDTCStatus(status),
                        isActive = (status.toInt() and 0x01) != 0,
                        isPending = (status.toInt() and 0x04) != 0,
                        isPermanent = (status.toInt() and 0x08) != 0,
                        isHistory = (status.toInt() and 0x10) != 0,
                        freezeFrameAvailable = (status.toInt() and 0x02) != 0
                    )
                    
                    codes.add(faultCode)
                }
            }
        }
        
        return codes
    }
    
    private fun parseDTCCode(high: Byte, low: Byte): String {
        val prefix = when ((high.toInt() shr 6) and 0x03) {
            0 -> "P"
            1 -> "C"
            2 -> "B"
            3 -> "U"
            else -> "P"
        }
        
        val code = String.format("%02X%02X", high.toInt() and 0x3F, low.toInt() and 0xFF)
        return "$prefix$code"
    }
    
    private fun parseDTCStatus(status: Byte): String {
        val statusList = mutableListOf<String>()
        
        if ((status.toInt() and 0x01) != 0) statusList.add("Active")
        if ((status.toInt() and 0x04) != 0) statusList.add("Pending")
        if ((status.toInt() and 0x08) != 0) statusList.add("Permanent")
        if ((status.toInt() and 0x10) != 0) statusList.add("History")
        
        return statusList.joinToString(", ")
    }
    
    private fun getDTCDescription(code: String): String {
        // In a real implementation, this would look up from a DTC database
        return when (code) {
            "P0300" -> "Random/Multiple Cylinder Misfire Detected"
            "P0301" -> "Cylinder 1 Misfire Detected"
            "P0171" -> "System Too Lean (Bank 1)"
            "P0420" -> "Catalyst System Efficiency Below Threshold"
            "C1234" -> "Left Front Wheel Speed Sensor"
            "B1234" -> "Driver Door Ajar"
            "U0100" -> "Lost Communication With ECM/PCM"
            else -> "DTC: $code"
        }
    }
    
    private fun filterFaultCodes(filter: FaultCodeFilter) {
        currentFilter = filter
        displayedFaultCodes.clear()
        
        when (filter) {
            FaultCodeFilter.ALL -> displayedFaultCodes.addAll(allFaultCodes)
            FaultCodeFilter.ACTIVE -> displayedFaultCodes.addAll(allFaultCodes.filter { it.isActive })
            FaultCodeFilter.PENDING -> displayedFaultCodes.addAll(allFaultCodes.filter { it.isPending })
            FaultCodeFilter.PERMANENT -> displayedFaultCodes.addAll(allFaultCodes.filter { it.isPermanent })
            FaultCodeFilter.HISTORY -> displayedFaultCodes.addAll(allFaultCodes.filter { it.isHistory })
        }
        
        faultCodesAdapter.notifyDataSetChanged()
        updateEmptyState()
    }
    
    private fun showFaultCodeDetails(faultCode: FaultCode) {
        val details = buildString {
            appendLine("Code: ${faultCode.code}")
            appendLine("Description: ${faultCode.description}")
            appendLine("ECU: ${faultCode.ecuName} (${faultCode.ecuAddress})")
            appendLine("Status: ${faultCode.status}")
            
            if (faultCode.freezeFrameAvailable) {
                appendLine("\nFreeze Frame data available")
            }
            
            appendLine("\nPossible causes:")
            appendLine("• Check related sensors and wiring")
            appendLine("• Verify component operation")
            appendLine("• Consult service manual for specific diagnostics")
        }
        
        AlertDialog.Builder(this)
            .setTitle("Fault Code Details")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .setNeutralButton("Clear Code") { _, _ ->
                clearFaultCode(faultCode)
            }
            .show()
    }
    
    private fun clearFaultCode(faultCode: FaultCode) {
        AlertDialog.Builder(this)
            .setTitle("Clear Fault Code")
            .setMessage("Clear ${faultCode.code} from ${faultCode.ecuName}?")
            .setPositiveButton("Clear") { _, _ ->
                performClearCode(faultCode)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performClearCode(faultCode: FaultCode) {
        lifecycleScope.launch {
            try {
                showProgress(true, "Clearing fault code...")
                
                val ecuAddress = faultCode.ecuAddress.toInt(16)
                val cleared = clearDTCFromECU(ecuAddress)
                
                showProgress(false)
                
                if (cleared) {
                    showSuccess("Fault code cleared successfully")
                    // Rescan to update list
                    scanForFaultCodes()
                } else {
                    showError("Failed to clear fault code")
                }
                
            } catch (e: Exception) {
                showProgress(false)
                Timber.e(e, "Error clearing fault code")
                showError("Error: ${e.message}")
            }
        }
    }
    
    private suspend fun clearDTCFromECU(ecuAddress: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = byteArrayOf(
                0x14.toByte(), // Clear Diagnostic Information
                0xFF.toByte(), // Group of DTC
                0xFF.toByte(),
                0xFF.toByte()
            )
            
            val response = vciManager.sendRequest(request)
            
            response.isNotEmpty() && response[0] == 0x54.toByte()
        } catch (e: Exception) {
            Timber.e(e, "Error clearing DTC")
            false
        }
    }
    
    private fun updateSummary() {
        val activeCount = allFaultCodes.count { it.isActive }
        val totalCount = allFaultCodes.size
        
        binding.tvSummary.text = when {
            totalCount == 0 -> "No fault codes found"
            activeCount > 0 -> "$activeCount active fault codes out of $totalCount total"
            else -> "$totalCount fault codes found (none active)"
        }
        
        binding.tvSummary.visibility = View.VISIBLE
    }
    
    private fun updateEmptyState() {
        if (displayedFaultCodes.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvFaultCodes.visibility = View.GONE
            
            binding.tvEmptyMessage.text = when (currentFilter) {
                FaultCodeFilter.ALL -> "No fault codes found"
                FaultCodeFilter.ACTIVE -> "No active fault codes"
                FaultCodeFilter.PENDING -> "No pending fault codes"
                FaultCodeFilter.PERMANENT -> "No permanent fault codes"
                FaultCodeFilter.HISTORY -> "No historical fault codes"
            }
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvFaultCodes.visibility = View.VISIBLE
        }
    }
    
    private fun showProgress(show: Boolean, message: String = "") {
        runOnUiThread {
            binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
            if (show && message.isNotEmpty()) {
                binding.tvProgress.visibility = View.VISIBLE
                binding.tvProgress.text = message
            } else {
                binding.tvProgress.visibility = View.GONE
            }
            binding.btnScanFaults.isEnabled = !show
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    
    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_fault_codes, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_clear_all -> {
                clearAllFaultCodes()
                true
            }
            R.id.action_export -> {
                exportFaultCodes()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun clearAllFaultCodes() {
        if (allFaultCodes.isEmpty()) {
            showError("No fault codes to clear")
            return
        }
        
        AlertDialog.Builder(this)
            .setTitle("Clear All Fault Codes")
            .setMessage("Clear all ${allFaultCodes.size} fault codes from all ECUs?")
            .setPositiveButton("Clear All") { _, _ ->
                performClearAllCodes()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performClearAllCodes() {
        lifecycleScope.launch {
            try {
                showProgress(true, "Clearing all fault codes...")
                
                var clearedCount = 0
                val ecuAddresses = allFaultCodes.map { it.ecuAddress }.distinct()
                
                for (address in ecuAddresses) {
                    val ecuAddress = address.toInt(16)
                    if (clearDTCFromECU(ecuAddress)) {
                        clearedCount++
                    }
                }
                
                showProgress(false)
                
                if (clearedCount > 0) {
                    showSuccess("Cleared fault codes from $clearedCount ECUs")
                    scanForFaultCodes()
                } else {
                    showError("Failed to clear fault codes")
                }
                
            } catch (e: Exception) {
                showProgress(false)
                Timber.e(e, "Error clearing all codes")
                showError("Error: ${e.message}")
            }
        }
    }
    
    private fun exportFaultCodes() {
        if (allFaultCodes.isEmpty()) {
            showError("No fault codes to export")
            return
        }
        
        // TODO: Implement export functionality
        showSuccess("Export feature coming soon")
    }
}
