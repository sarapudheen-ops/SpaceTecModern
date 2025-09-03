package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityObd11OneClickAppsBinding
import com.spacetec.diagnostic.obd11.adapters.OneClickAppsAdapter
import com.spacetec.diagnostic.obd11.models.OneClickApp
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.launch
import timber.log.Timber

class OBD11OneClickAppsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11OneClickAppsBinding
    private lateinit var oneClickAppsAdapter: OneClickAppsAdapter
    private val oneClickApps = mutableListOf<OneClickApp>()
    private lateinit var vciManager: VCIManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11OneClickAppsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        loadOneClickApps()
        
        vciManager = VCIManager.getInstance(this)
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "One-Click Apps"
        }
    }
    
    private fun setupRecyclerView() {
        oneClickAppsAdapter = OneClickAppsAdapter(oneClickApps) { app ->
            handleAppClick(app)
        }
        
        binding.rvOneClickApps.apply {
            layoutManager = GridLayoutManager(this@OBD11OneClickAppsActivity, 2)
            adapter = oneClickAppsAdapter
        }
    }
    
    private fun loadOneClickApps() {
        // Load popular one-click apps
        oneClickApps.clear()
        oneClickApps.addAll(
            listOf(
                OneClickApp(
                    id = "oca_001",
                    name = "Coming Home Lights",
                    description = "Enable exterior lights to stay on after locking",
                    icon = R.drawable.ic_visibility,
                    category = "Lighting",
                    ecuAddress = "09",
                    codingAddress = 0x00,
                    bitPosition = 1
                ),
                OneClickApp(
                    id = "oca_002",
                    name = "Needle Sweep",
                    description = "Enable gauge needle sweep on startup",
                    icon = R.drawable.ic_gauge,
                    category = "Display",
                    ecuAddress = "17",
                    codingAddress = 0x10,
                    bitPosition = 4
                ),
                OneClickApp(
                    id = "oca_003",
                    name = "Comfort Blinkers",
                    description = "Enable 3-blink comfort turn signals",
                    icon = R.drawable.ic_refresh,
                    category = "Comfort",
                    ecuAddress = "09",
                    codingAddress = 0x01,
                    bitPosition = 2
                ),
                OneClickApp(
                    id = "oca_004",
                    name = "Auto Lock",
                    description = "Lock doors when driving above 15 km/h",
                    icon = R.drawable.ic_security,
                    category = "Safety",
                    ecuAddress = "09",
                    codingAddress = 0x00,
                    bitPosition = 0
                ),
                OneClickApp(
                    id = "oca_005",
                    name = "Lap Timer",
                    description = "Enable lap timer in sport displays",
                    icon = R.drawable.ic_dashboard,
                    category = "Performance",
                    ecuAddress = "17",
                    codingAddress = 0x10,
                    bitPosition = 3
                ),
                OneClickApp(
                    id = "oca_006",
                    name = "Cornering Lights",
                    description = "Enable fog lights when turning",
                    icon = R.drawable.ic_visibility,
                    category = "Lighting",
                    ecuAddress = "09",
                    codingAddress = 0x01,
                    bitPosition = 0
                ),
                OneClickApp(
                    id = "oca_007",
                    name = "Battery Percentage",
                    description = "Show exact battery percentage",
                    icon = R.drawable.ic_gauge,
                    category = "Display",
                    ecuAddress = "17",
                    codingAddress = 0x15,
                    bitPosition = 6
                ),
                OneClickApp(
                    id = "oca_008",
                    name = "Start/Stop Memory",
                    description = "Remember last Start/Stop setting",
                    icon = R.drawable.ic_engine,
                    category = "Engine",
                    ecuAddress = "19",
                    codingAddress = 0x20,
                    bitPosition = 1
                )
            )
        )
        
        oneClickAppsAdapter.notifyDataSetChanged()
    }
    
    private fun handleAppClick(app: OneClickApp) {
        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle(app.name)
            .setMessage("${app.description}\n\nApply this modification?")
            .setPositiveButton("Apply") { _, _ ->
                applyOneClickApp(app)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun applyOneClickApp(app: OneClickApp) {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                // Show progress
                showProgress("Applying ${app.name}...")
                
                // Apply the modification
                val success = performOneClickCoding(app)
                
                hideProgress()
                
                if (success) {
                    showSuccess("${app.name} applied successfully!")
                } else {
                    showError("Failed to apply ${app.name}")
                }
                
            } catch (e: Exception) {
                hideProgress()
                Timber.e(e, "Error applying one-click app")
                showError("Error: ${e.message}")
            }
        }
    }
    
    private suspend fun performOneClickCoding(app: OneClickApp): Boolean {
        return try {
            // Build and send coding request
            val request = buildCodingRequest(app)
            val response = vciManager.sendRequest(request)
            
            // Check if successful
            isResponseSuccessful(response)
        } catch (e: Exception) {
            Timber.e(e, "Error performing one-click coding")
            false
        }
    }
    
    private fun buildCodingRequest(app: OneClickApp): ByteArray {
        // Build UDS request for coding
        return byteArrayOf(
            0x2E.toByte(), // Write Data By Identifier
            (app.codingAddress shr 8).toByte(),
            (app.codingAddress and 0xFF).toByte(),
            0x01.toByte() // Enable the feature
        )
    }
    
    private fun isResponseSuccessful(response: ByteArray): Boolean {
        return response.isNotEmpty() && response[0] == 0x6E.toByte()
    }
    
    private fun showProgress(message: String) {
        runOnUiThread {
            binding.progressBar.visibility = android.view.View.VISIBLE
            binding.tvProgress.visibility = android.view.View.VISIBLE
            binding.tvProgress.text = message
        }
    }
    
    private fun hideProgress() {
        runOnUiThread {
            binding.progressBar.visibility = android.view.View.GONE
            binding.tvProgress.visibility = android.view.View.GONE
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
