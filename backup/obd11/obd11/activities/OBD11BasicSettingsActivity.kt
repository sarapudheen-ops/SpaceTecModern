package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11BasicSettingsBinding
import com.spacetec.diagnostic.obd11.adapters.BasicSettingsAdapter
import com.spacetec.diagnostic.obd11.models.BasicSetting
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11BasicSettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11BasicSettingsBinding
    private lateinit var basicSettingsAdapter: BasicSettingsAdapter
    private val basicSettings = mutableListOf<BasicSetting>()
    private lateinit var vciManager: VCIManager
    
    private var selectedEcuAddress: String = ""
    private var selectedEcuName: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11BasicSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupViews()
        setupRecyclerView()
        
        vciManager = VCIManager.getInstance(this)
        
        // Get ECU info from intent
        selectedEcuAddress = intent.getStringExtra("ecu_address") ?: ""
        selectedEcuName = intent.getStringExtra("ecu_name") ?: "ECU"
        
        loadBasicSettings()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Basic Settings"
            subtitle = selectedEcuName
        }
    }
    
    private fun setupViews() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            loadBasicSettings()
        }
    }
    
    private fun setupRecyclerView() {
        basicSettingsAdapter = BasicSettingsAdapter(basicSettings) { setting ->
            performBasicSetting(setting)
        }
        
        binding.rvBasicSettings.apply {
            layoutManager = LinearLayoutManager(this@OBD11BasicSettingsActivity)
            adapter = basicSettingsAdapter
        }
    }
    
    private fun loadBasicSettings() {
        lifecycleScope.launch {
            try {
                showProgress(true)
                
                val settings = getBasicSettingsForECU()
                
                withContext(Dispatchers.Main) {
                    basicSettings.clear()
                    basicSettings.addAll(settings)
                    basicSettingsAdapter.notifyDataSetChanged()
                    
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    
                    updateEmptyState()
                }
                
            } catch (e: Exception) {
                Timber.e(e, "Error loading basic settings")
                withContext(Dispatchers.Main) {
                    showProgress(false)
                    binding.swipeRefreshLayout.isRefreshing = false
                    showError("Failed to load settings: ${e.message}")
                }
            }
        }
    }
    
    private suspend fun getBasicSettingsForECU(): List<BasicSetting> = withContext(Dispatchers.IO) {
        // In a real implementation, this would load settings based on ECU type
        when (selectedEcuAddress) {
            "09" -> { // Central Electronics
                listOf(
                    BasicSetting(
                        id = "bs_001",
                        name = "Window Calibration",
                        description = "Calibrate power windows after battery disconnect",
                        category = "Comfort",
                        channel = 1,
                        procedure = "1. Start adaptation\n2. Operate each window up and down completely\n3. Complete adaptation"
                    ),
                    BasicSetting(
                        id = "bs_002",
                        name = "Remote Control Adaptation",
                        description = "Program new remote control keys",
                        category = "Security",
                        channel = 2,
                        procedure = "1. Start adaptation\n2. Press unlock on each remote\n3. Complete adaptation"
                    ),
                    BasicSetting(
                        id = "bs_003",
                        name = "Wiper Service Position",
                        description = "Move wipers to service position",
                        category = "Maintenance",
                        channel = 3,
                        procedure = "1. Start adaptation\n2. Wipers will move to vertical position\n3. Complete when finished"
                    )
                )
            }
            "44" -> { // Steering Assist
                listOf(
                    BasicSetting(
                        id = "bs_004",
                        name = "Steering Angle Calibration",
                        description = "Calibrate steering angle sensor",
                        category = "Chassis",
                        channel = 1,
                        procedure = "1. Center steering wheel\n2. Start calibration\n3. Turn wheel lock to lock\n4. Center wheel again"
                    ),
                    BasicSetting(
                        id = "bs_005",
                        name = "Steering Limit Stop",
                        description = "Learn steering mechanical limits",
                        category = "Chassis",
                        channel = 2,
                        procedure = "1. Start adaptation\n2. Turn wheel fully left\n3. Turn wheel fully right\n4. Center wheel"
                    )
                )
            }
            "03" -> { // ABS
                listOf(
                    BasicSetting(
                        id = "bs_006",
                        name = "Brake Bleeding",
                        description = "Activate ABS pump for brake bleeding",
                        category = "Maintenance",
                        channel = 1,
                        procedure = "1. Connect brake bleeder\n2. Start function\n3. Bleed each wheel as prompted\n4. Complete when finished"
                    ),
                    BasicSetting(
                        id = "bs_007",
                        name = "Steering Angle Reset",
                        description = "Reset steering angle after alignment",
                        category = "Chassis",
                        channel = 2,
                        procedure = "1. Ensure wheels are straight\n2. Start reset\n3. Drive straight for 50m at >20km/h"
                    )
                )
            }
            else -> {
                listOf(
                    BasicSetting(
                        id = "bs_default",
                        name = "ECU Reset",
                        description = "Reset ECU to default settings",
                        category = "System",
                        channel = 0,
                        procedure = "1. Start reset\n2. Wait for completion\n3. Cycle ignition"
                    )
                )
            }
        }
    }
    
    private fun performBasicSetting(setting: BasicSetting) {
        AlertDialog.Builder(this)
            .setTitle(setting.name)
            .setMessage("${setting.description}\n\nProcedure:\n${setting.procedure}\n\nStart this basic setting?")
            .setPositiveButton("Start") { _, _ ->
                executeBasicSetting(setting)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun executeBasicSetting(setting: BasicSetting) {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                showProgress(true, "Executing ${setting.name}...")
                
                // Start basic setting
                val success = startBasicSetting(setting)
                
                if (success) {
                    withContext(Dispatchers.Main) {
                        showBasicSettingDialog(setting)
                    }
                } else {
                    showError("Failed to start basic setting")
                }
                
                showProgress(false)
                
            } catch (e: Exception) {
                Timber.e(e, "Error executing basic setting")
                showProgress(false)
                showError("Error: ${e.message}")
            }
        }
    }
    
    private suspend fun startBasicSetting(setting: BasicSetting): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send basic setting activation command
            val request = byteArrayOf(
                0x04.toByte(), // Basic Settings/Actuator Test
                setting.channel.toByte()
            )
            
            val response = vciManager.sendRequest(request)
            
            // Check if activation was successful
            response.isNotEmpty() && response[0] == 0x44.toByte()
        } catch (e: Exception) {
            Timber.e(e, "Error starting basic setting")
            false
        }
    }
    
    private fun showBasicSettingDialog(setting: BasicSetting) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("${setting.name} Active")
            .setMessage("Follow the procedure:\n${setting.procedure}\n\nThe setting will remain active until you press Stop.")
            .setPositiveButton("Stop") { dialog, _ ->
                stopBasicSetting(setting)
                dialog.dismiss()
            }
            .setCancelable(false)
            .create()
        
        dialog.show()
    }
    
    private fun stopBasicSetting(setting: BasicSetting) {
        lifecycleScope.launch {
            try {
                val stopped = stopBasicSettingExecution(setting)
                if (stopped) {
                    showSuccess("Basic setting completed")
                } else {
                    showError("Failed to stop basic setting properly")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error stopping basic setting")
                showError("Error: ${e.message}")
            }
        }
    }
    
    private suspend fun stopBasicSettingExecution(setting: BasicSetting): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send stop command
            val request = byteArrayOf(
                0x04.toByte(), // Basic Settings
                0x00.toByte()  // Stop/Exit
            )
            
            val response = vciManager.sendRequest(request)
            
            response.isNotEmpty() && response[0] == 0x44.toByte()
        } catch (e: Exception) {
            Timber.e(e, "Error stopping basic setting")
            false
        }
    }
    
    private fun updateEmptyState() {
        if (basicSettings.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvBasicSettings.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvBasicSettings.visibility = View.VISIBLE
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
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    
    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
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
