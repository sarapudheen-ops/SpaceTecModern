package com.spacetec.diagnostic.obd11.activities

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11ControlUnitsBinding
import com.spacetec.diagnostic.obd11.adapters.ControlUnitsAdapter
import com.spacetec.diagnostic.obd11.models.ControlUnit
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11ControlUnitsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11ControlUnitsBinding
    private lateinit var controlUnitsAdapter: ControlUnitsAdapter
    private val controlUnits = mutableListOf<ControlUnit>()
    private lateinit var vciManager: VCIManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11ControlUnitsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupViews()
        setupRecyclerView()
        
        vciManager = VCIManager.getInstance(this)
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Control Units Browser"
        }
    }
    
    private fun setupViews() {
        binding.btnScanControlUnits.setOnClickListener {
            scanForControlUnits()
        }
        
        binding.swipeRefreshLayout.setOnRefreshListener {
            scanForControlUnits()
        }
    }
    
    private fun setupRecyclerView() {
        controlUnitsAdapter = ControlUnitsAdapter(controlUnits) { controlUnit ->
            openControlUnitDetails(controlUnit)
        }
        
        binding.rvControlUnits.apply {
            layoutManager = LinearLayoutManager(this@OBD11ControlUnitsActivity)
            adapter = controlUnitsAdapter
        }
    }
    
    private fun scanForControlUnits() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    binding.swipeRefreshLayout.isRefreshing = false
                    return@launch
                }
                
                showProgress(true)
                
                // Scan for control units
                val foundUnits = performControlUnitScan()
                
                // Update UI
                withContext(Dispatchers.Main) {
                    controlUnits.clear()
                    controlUnits.addAll(foundUnits)
                    controlUnitsAdapter.notifyDataSetChanged()
                    
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    
                    if (controlUnits.isEmpty()) {
                        binding.emptyState.visibility = View.VISIBLE
                        binding.rvControlUnits.visibility = View.GONE
                    } else {
                        binding.emptyState.visibility = View.GONE
                        binding.rvControlUnits.visibility = View.VISIBLE
                    }
                }
                
            } catch (e: Exception) {
                Timber.e(e, "Error scanning control units")
                withContext(Dispatchers.Main) {
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    showError("Scan failed: ${e.message}")
                }
            }
        }
    }
    
    private suspend fun performControlUnitScan(): List<ControlUnit> = withContext(Dispatchers.IO) {
        val foundUnits = mutableListOf<ControlUnit>()
        
        // Common VAG control unit addresses
        val ecuAddresses = listOf(
            0x01 to "Engine",
            0x02 to "Transmission",
            0x03 to "ABS Brakes",
            0x08 to "HVAC",
            0x09 to "Central Electronics",
            0x15 to "Airbag",
            0x17 to "Instrument Cluster",
            0x19 to "CAN Gateway",
            0x25 to "Immobilizer",
            0x44 to "Steering Assist",
            0x55 to "Headlight Range",
            0x56 to "Radio",
            0x5F to "Information Electronics",
            0x76 to "Parking Assist",
            0x77 to "Telephone"
        )
        
        for ((address, name) in ecuAddresses) {
            try {
                val response = queryControlUnit(address)
                if (response != null) {
                    foundUnits.add(
                        ControlUnit(
                            address = String.format("%02X", address),
                            name = name,
                            partNumber = response.partNumber,
                            softwareVersion = response.softwareVersion,
                            hardwareVersion = response.hardwareVersion,
                            hasErrors = response.dtcCount > 0,
                            dtcCount = response.dtcCount
                        )
                    )
                }
            } catch (e: Exception) {
                Timber.d("No response from ECU at address ${String.format("%02X", address)}")
            }
        }
        
        foundUnits
    }
    
    private suspend fun queryControlUnit(address: Int): ECUResponse? {
        return try {
            // Send identification request
            val request = byteArrayOf(
                0x22.toByte(), // Read Data By Identifier
                0xF1.toByte(), // ECU identification
                0x87.toByte()  // Part number
            )
            
            val response = vciManager.sendRequest(request)
            
            if (response.isNotEmpty() && response[0] == 0x62.toByte()) {
                // Parse response
                parseECUResponse(response)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    private fun parseECUResponse(response: ByteArray): ECUResponse {
        // Simplified parsing - actual implementation would parse VW/Audi specific format
        return ECUResponse(
            partNumber = "1K0 907 530 AD",
            softwareVersion = "0020",
            hardwareVersion = "H01",
            dtcCount = 0 // Would need separate DTC query
        )
    }
    
    private fun openControlUnitDetails(controlUnit: ControlUnit) {
        val intent = Intent(this, OBD11ECUActivity::class.java).apply {
            putExtra("ecu_address", controlUnit.address)
            putExtra("ecu_name", controlUnit.name)
            putExtra("ecu_part_number", controlUnit.partNumber)
        }
        startActivity(intent)
    }
    
    private fun showProgress(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnScanControlUnits.isEnabled = !show
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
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
    
    data class ECUResponse(
        val partNumber: String,
        val softwareVersion: String,
        val hardwareVersion: String,
        val dtcCount: Int
    )
}
