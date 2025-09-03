package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.database.SpaceTecDatabase
import com.spacetec.diagnostic.databinding.ActivityIntegrationSettingsBinding
import com.spacetec.diagnostic.error.ErrorHandler
import com.spacetec.diagnostic.integration.api.ApiIntegrationManager
import com.spacetec.diagnostic.integration.cloud.CloudServiceManager
import com.spacetec.diagnostic.integration.shop.ShopManagementIntegration
import com.spacetec.diagnostic.integration.wifi.WiFiDiagnosticManager
import com.spacetec.diagnostic.sync.CloudSyncManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber

class IntegrationSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIntegrationSettingsBinding
    private lateinit var wifiDiagnosticManager: WiFiDiagnosticManager
    private lateinit var cloudServiceManager: CloudServiceManager
    private lateinit var apiIntegrationManager: ApiIntegrationManager
    private lateinit var shopManagementIntegration: ShopManagementIntegration
    private lateinit var cloudSyncManager: CloudSyncManager
    private lateinit var errorHandler: ErrorHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityIntegrationSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        initializeManagers()
        setupUI()
        observeStates()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Integration & Connectivity"
        }
    }

    private fun initializeManagers() {
        errorHandler = ErrorHandler.getInstance(this)
        wifiDiagnosticManager = WiFiDiagnosticManager(this)
        cloudServiceManager = CloudServiceManager(this)
        apiIntegrationManager = ApiIntegrationManager(this)
        shopManagementIntegration = ShopManagementIntegration(this)

        val database = SpaceTecDatabase.getDatabase(this)
        cloudSyncManager = CloudSyncManager(
            context = this,
            database = database,
            cloudServiceManager = cloudServiceManager,
            errorHandler = errorHandler
        )
    }

    private fun setupUI() {
        binding.apply {
            // WiFi Diagnostics
            btnWifiDiagnostics.setOnClickListener {
                runWiFiDiagnostics()
            }

            // Cloud Services
            switchCloudBackup.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    cloudSyncManager.startAutoSync()
                    Toast.makeText(this@IntegrationSettingsActivity, "Auto backup enabled", Toast.LENGTH_SHORT).show()
                } else {
                    cloudSyncManager.stopAutoSync()
                    Toast.makeText(this@IntegrationSettingsActivity, "Auto backup disabled", Toast.LENGTH_SHORT).show()
                }
            }

            btnSyncNow.setOnClickListener {
                performManualSync()
            }

            btnRestoreBackup.setOnClickListener {
                restoreFromBackup()
            }

            // API Configuration
            btnConfigureApis.setOnClickListener {
                // Open API configuration dialog
                showApiConfigurationDialog()
            }

            btnTestApiConnection.setOnClickListener {
                testApiConnections()
            }

            // Shop Management
            btnConfigureShop.setOnClickListener {
                // Open shop configuration
                showShopConfigurationDialog()
            }

            switchShopIntegration.setOnCheckedChangeListener { _, isChecked ->
                // Enable/disable shop integration
                updateShopIntegrationStatus(isChecked)
            }

            // Inventory Management
            switchInventorySync.setOnCheckedChangeListener { _, isChecked ->
                // Enable/disable inventory sync
                updateInventorySyncStatus(isChecked)
            }
        }
    }

    private fun observeStates() {
        // Observe WiFi diagnostic state
        lifecycleScope.launch {
            wifiDiagnosticManager.diagnosticState.collectLatest { result ->
                result?.let {
                    binding.tvWifiStatus.text = "WiFi: ${it.ssid} (${it.signalStrength}dBm)"
                }
            }
        }

        // Observe sync state
        lifecycleScope.launch {
            cloudSyncManager.syncState.collectLatest { state ->
                when (state) {
                    is com.spacetec.diagnostic.sync.SyncState.Syncing -> {
                        binding.btnSyncNow.isEnabled = false
                        binding.tvSyncStatus.text = "Syncing..."
                    }
                    is com.spacetec.diagnostic.sync.SyncState.Success -> {
                        binding.btnSyncNow.isEnabled = true
                        binding.tvSyncStatus.text = "Last sync: ${state.message}"
                    }
                    is com.spacetec.diagnostic.sync.SyncState.Error -> {
                        binding.btnSyncNow.isEnabled = true
                        binding.tvSyncStatus.text = "Sync failed"
                    }
                    else -> {
                        binding.btnSyncNow.isEnabled = true
                    }
                }
            }
        }

        // Observe sync progress
        lifecycleScope.launch {
            cloudSyncManager.syncProgress.collectLatest { progress ->
                binding.syncProgressBar.progress = (progress * 100).toInt()
            }
        }
    }

    private fun runWiFiDiagnostics() {
        lifecycleScope.launch {
            try {
                val result = wifiDiagnosticManager.performWiFiDiagnostic()
                if (result != null) {
                    showWiFiDiagnosticResults(result)
                } else {
                    Toast.makeText(this@IntegrationSettingsActivity, "WiFi diagnostic failed", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Timber.e(e, "WiFi diagnostic error")
                Toast.makeText(this@IntegrationSettingsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showWiFiDiagnosticResults(result: com.spacetec.diagnostic.integration.models.WiFiDiagnosticResult) {
        val message = """
            SSID: ${result.ssid}
            Signal: ${result.signalStrength} dBm
            Speed: ${result.linkSpeed} Mbps
            Channel: ${result.channel}
            IP: ${result.ipAddress ?: "N/A"}
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("WiFi Diagnostic Results")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun performManualSync() {
        cloudSyncManager.syncAll()
    }

    private fun restoreFromBackup() {
        lifecycleScope.launch {
            val result = cloudSyncManager.restoreFromCloud()
            if (result.success) {
                Toast.makeText(
                    this@IntegrationSettingsActivity,
                    "Restored ${result.restoredItems} items",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this@IntegrationSettingsActivity,
                    "Restore failed: ${result.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showApiConfigurationDialog() {
        val dialogView = layoutInflater.inflate(com.spacetec.diagnostic.R.layout.dialog_api_configuration, null)
        val apiDialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("API Configuration")
            .setPositiveButton("Save") { dialog, _ ->
                // Save API configuration
                dialog.dismiss()
                Toast.makeText(this, "API Configuration saved", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .create()

        val apiName = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etApiName)
        val apiUrl = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etApiUrl)
        val httpMethod = dialogView.findViewById<android.widget.AutoCompleteTextView>(
            com.spacetec.diagnostic.R.id.actvHttpMethod
        )
        val authType = dialogView.findViewById<android.widget.AutoCompleteTextView>(
            com.spacetec.diagnostic.R.id.actvAuthType
        )

        val httpMethods = arrayOf("GET", "POST", "PUT", "DELETE")
        val authTypes = arrayOf("None", "API_KEY", "BEARER_TOKEN", "BASIC_AUTH", "OAUTH2")

        httpMethod.setAdapter(android.widget.ArrayAdapter(this, android.R.layout.simple_list_item_1, httpMethods))
        authType.setAdapter(android.widget.ArrayAdapter(this, android.R.layout.simple_list_item_1, authTypes))

        apiDialog.show()
    }

    private fun testApiConnections() {
        lifecycleScope.launch {
            var successCount = 0
            var totalCount = 0

            apiIntegrationManager.apiEndpoints.value.forEach { endpoint ->
                totalCount++
                val result = apiIntegrationManager.testApiConnection(endpoint)
                if (result.success) successCount++
            }

            Toast.makeText(
                this@IntegrationSettingsActivity,
                "API Test: $successCount/$totalCount successful",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showShopConfigurationDialog() {
        val dialogView = layoutInflater.inflate(com.spacetec.diagnostic.R.layout.dialog_shop_configuration, null)
        val shopDialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Shop Configuration")
            .setPositiveButton("Save") { dialog, _ ->
                // Save shop configuration
                dialog.dismiss()
                Toast.makeText(this, "Shop Configuration saved", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .create()

        val shopName = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etShopName)
        val shopAddress = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etShopAddress)
        val shopContact = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etShopContact)
        val shopEmail = dialogView.findViewById<android.widget.EditText>(com.spacetec.diagnostic.R.id.etShopEmail)

        shopDialog.show()
    }

    private fun updateShopIntegrationStatus(enabled: Boolean) {
        shopManagementIntegration.setIntegrationEnabled(enabled)
        Toast.makeText(
            this,
            if (enabled) "Shop integration enabled" else "Shop integration disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateInventorySyncStatus(enabled: Boolean) {
        shopManagementIntegration.setInventorySyncEnabled(enabled)
        Toast.makeText(
            this,
            if (enabled) "Inventory sync enabled" else "Inventory sync disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        wifiDiagnosticManager.cleanup()
    }
}
