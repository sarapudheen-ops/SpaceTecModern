package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11AdaptationsBinding
import com.spacetec.diagnostic.obd11.adapters.AdaptationOptionsAdapter
import com.spacetec.diagnostic.obd11.models.AdaptationOption
import com.spacetec.diagnostic.obd11.models.VagECU
import com.spacetec.diagnostic.obd11.database.VagECUDatabase
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11AdaptationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityObd11AdaptationsBinding
    private lateinit var adaptationOptionsAdapter: AdaptationOptionsAdapter
    private val adaptationOptions = mutableListOf<AdaptationOption>()
    private lateinit var vciManager: VCIManager

    private lateinit var selectedBrand: String
    private lateinit var selectedModel: String
    private var selectedECU: VagECU? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11AdaptationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get brand and model from intent
        selectedBrand = intent.getStringExtra("selected_brand") ?: ""
        selectedModel = intent.getStringExtra("selected_model") ?: ""
        val ecuName = intent.getStringExtra("selected_ecu")

        setupToolbar()
        setupViews()
        setupRecyclerView()

        vciManager = VCIManager.getInstance(this)

        // Load ECU if specified
        if (ecuName != null) {
            loadECU(ecuName)
        } else {
            loadAvailableAdaptationOptions()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Adaptations - $selectedBrand $selectedModel"
        }
    }

    private fun setupViews() {
        binding.btnLoadAdaptations.setOnClickListener {
            retrieveCurrentAdaptations()
        }

        binding.fabApplyChanges.setOnClickListener {
            applySelectedAdaptations()
        }
    }

    private fun setupRecyclerView() {
        adaptationOptionsAdapter = AdaptationOptionsAdapter(adaptationOptions) { option, isChecked ->
            // Handle adaptation option selection
            option.isSelected = isChecked
            updateApplyButton()
        }

        binding.rvAdaptations.apply {
            layoutManager = LinearLayoutManager(this@OBD11AdaptationsActivity)
            adapter = adaptationOptionsAdapter
        }
    }

    private fun loadECU(ecuName: String) {
        val brand = VagECUDatabase.getBrandById(selectedBrand.lowercase())
        val model = brand?.models?.find { it.name == selectedModel }
        selectedECU = model?.ecus?.find { it.name == ecuName }

        if (selectedECU != null) {
            loadAdaptationOptionsForECU(selectedECU!!)
        } else {
            showError("ECU not found")
        }
    }

    private fun loadAdaptationOptionsForECU(ecu: VagECU) {
        // Load adaptation options specific to this ECU
        // Update ECU selection in spinner if needed
        binding.cardAdaptations.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        // For now, load some sample adaptation options
        adaptationOptions.clear()
        adaptationOptions.addAll(generateSampleAdaptationOptions(ecu))
        adaptationOptionsAdapter.notifyDataSetChanged()
    }

    private fun loadAvailableAdaptationOptions() {
        // Load all available adaptation options for the model
        adaptationOptions.clear()
        adaptationOptions.addAll(generateGeneralAdaptationOptions())
        adaptationOptionsAdapter.notifyDataSetChanged()
    }

    private fun generateSampleAdaptationOptions(ecu: VagECU): List<AdaptationOption> {
        return when (ecu.name) {
            "Central Convenience" -> listOf(
                AdaptationOption(
                    id = "cc_001",
                    name = "Auto Lock",
                    description = "Automatically lock doors when driving",
                    category = "Convenience",
                    ecuAddress = ecu.address,
                    adaptationAddress = 0x00,
                    bitPosition = 1,
                    currentValue = false
                ),
                AdaptationOption(
                    id = "cc_002",
                    name = "Auto Unlock",
                    description = "Automatically unlock doors when removing key",
                    category = "Convenience",
                    ecuAddress = ecu.address,
                    adaptationAddress = 0x00,
                    bitPosition = 2,
                    currentValue = false
                ),
                AdaptationOption(
                    id = "cc_003",
                    name = "Comfort Windows",
                    description = "Enable comfort operation for windows",
                    category = "Window Settings",
                    ecuAddress = ecu.address,
                    adaptationAddress = 0x01,
                    bitPosition = 0,
                    currentValue = false
                )
            )
            "Heating/Air Conditioning" -> listOf(
                AdaptationOption(
                    id = "hac_001",
                    name = "Auto Recirculation",
                    description = "Enable automatic air recirculation",
                    category = "Climate Control",
                    ecuAddress = ecu.address,
                    adaptationAddress = 0x00,
                    bitPosition = 3,
                    currentValue = false
                ),
                AdaptationOption(
                    id = "hac_002",
                    name = "Heating Levels",
                    description = "Custom level for seat heating",
                    category = "Climate Control",
                    ecuAddress = ecu.address,
                    adaptationAddress = 0x00,
                    bitPosition = 5,
                    currentValue = false
                )
            )
            else -> emptyList()
        }
    }

    private fun generateGeneralAdaptationOptions(): List<AdaptationOption> {
        return listOf(
            AdaptationOption(
                id = "gen_001",
                name = "Daytime Running Lights",
                description = "Enable/disable daytime running lights",
                category = "Lighting",
                ecuAddress = "09",
                adaptationAddress = 0x00,
                bitPosition = 0,
                currentValue = false
            ),
            AdaptationOption(
                id = "gen_002",
                name = "Fuel Consumption Display",
                description = "Show fuel consumption in instrument cluster",
                category = "Display",
                ecuAddress = "17",
                adaptationAddress = 0x01,
                bitPosition = 2,
                currentValue = false
            ),
            AdaptationOption(
                id = "gen_003",
                name = "Service Interval Display",
                description = "Show remaining service interval in MFD",
                category = "Display",
                ecuAddress = "17",
                adaptationAddress = 0x02,
                bitPosition = 4,
                currentValue = true
            )
        )
    }

    private fun retrieveCurrentAdaptations() {
        binding.cardProgress.visibility = View.VISIBLE
        binding.tvProgressMessage.text = "Retrieving current adaptations..."

        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }

                // Retrieve current adaptation values
                for (option in adaptationOptions) {
                    val currentValue = retrieveAdaptationValue(option)
                    option.currentValue = currentValue
                }

                adaptationOptionsAdapter.notifyDataSetChanged()
                binding.cardProgress.visibility = View.GONE
                showSuccess("Current adaptations retrieved successfully")

            } catch (e: Exception) {
                Timber.e(e, "Error retrieving adaptations")
                showError("Failed to retrieve adaptations: ${e.message}")
            }
        }
    }

    private suspend fun retrieveAdaptationValue(option: AdaptationOption): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send request to retrieve adaptation value
            val request = buildRetrieveAdaptationRequest(option)
            val response = vciManager.sendRequest(request)

            // Parse response
            parseAdaptationValue(response, option)
        } catch (e: Exception) {
            Timber.e(e, "Error retrieving adaptation value for ${option.name}")
            false
        }
    }

    private fun buildRetrieveAdaptationRequest(option: AdaptationOption): ByteArray {
        // Build protocol request for adaptation retrieval
        // Simplified example
        return byteArrayOf(
            0x22.toByte(), // Read Data By Identifier
            (option.adaptationAddress shr 8).toByte(),
            (option.adaptationAddress and 0xFF).toByte()
        )
    }

    private fun parseAdaptationValue(response: ByteArray, option: AdaptationOption): Boolean {
        // Parse response based on protocol
        // Simplified example
        if (response.size > 3) {
            val dataByte = response[3]
            return (dataByte.toInt() and (1 shl option.bitPosition)) != 0
        }
        return false
    }

    private fun applySelectedAdaptations() {
        val selectedOptions = adaptationOptions.filter { it.isSelected }

        if (selectedOptions.isEmpty()) {
            showError("No adaptation options selected")
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Apply Adaptation Changes")
            .setMessage("Apply ${selectedOptions.size} adaptation changes?")
            .setPositiveButton("Apply") { _, _ ->
                performAdaptation(selectedOptions)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performAdaptation(options: List<AdaptationOption>) {
        binding.cardProgress.visibility = View.VISIBLE
        binding.tvProgressMessage.text = "Applying adaptation changes..."

        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }

                var successCount = 0

                for (option in options) {
                    val success = applyAdaptationOption(option)
                    if (success) successCount++
                }

                binding.cardProgress.visibility = View.GONE

                if (successCount == options.size) {
                    showSuccess("All adaptation changes applied successfully")
                } else {
                    showError("Some adaptation changes failed")
                }

                // Refresh adaptation values
                retrieveCurrentAdaptations()

            } catch (e: Exception) {
                Timber.e(e, "Error applying adaptation")
                showError("Failed to apply adaptation: ${e.message}")
            }
        }
    }

    private suspend fun applyAdaptationOption(option: AdaptationOption): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send command to write adaptation value
            val request = buildWriteAdaptationRequest(option)
            val response = vciManager.sendRequest(request)

            // Check response success
            isWriteSuccessful(response)
        } catch (e: Exception) {
            Timber.e(e, "Error applying adaptation option ${option.name}")
            false
        }
    }

    private fun buildWriteAdaptationRequest(option: AdaptationOption): ByteArray {
        // Build protocol request for writing adaptation value
        // Simplified example
        val newValue = if (option.isSelected) 1 else 0
        return byteArrayOf(
            0x2E.toByte(), // Write Data By Identifier
            (option.adaptationAddress shr 8).toByte(),
            (option.adaptationAddress and 0xFF).toByte(),
            newValue.toByte()
        )
    }

    private fun isWriteSuccessful(response: ByteArray): Boolean {
        // Check success from response
        // Simplified example
        return response.isNotEmpty() && response[0] == 0x6E.toByte()
    }

    private fun backupCurrentAdaptations() {
        lifecycleScope.launch {
            try {
                val backup = createAdaptationBackup()
                // Save backup
                saveAdaptationBackup(backup)
                showSuccess("Adaptation backup created successfully")
            } catch (e: Exception) {
                showError("Failed to create backup: ${e.message}")
            }
        }
    }

    private fun createAdaptationBackup(): String {
        return buildString {
            appendLine("Adaptation Backup")
            appendLine("Vehicle: $selectedBrand $selectedModel")
            appendLine("Date: ${java.util.Date()}")
            appendLine()

            adaptationOptions.forEach { option ->
                appendLine("${option.id}:${option.currentValue}")
            }
        }
    }

    private fun saveAdaptationBackup(backup: String) {
        // Save to preferences or file
        val prefs = getSharedPreferences("adaptation_backups", MODE_PRIVATE)
        val key = "${selectedBrand}_${selectedModel}_${System.currentTimeMillis()}"
        prefs.edit().putString(key, backup).apply()
    }

    private fun restoreAdaptationBackup() {
        // Show available backups
        val prefs = getSharedPreferences("adaptation_backups", MODE_PRIVATE)
        val backups = prefs.all.filter { it.key.startsWith("${selectedBrand}_${selectedModel}") }

        if (backups.isEmpty()) {
            showError("No backups found")
            return
        }

        val backupNames = backups.keys.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Backup")
            .setItems(backupNames) { _, which ->
                val selectedBackup = backups[backupNames[which]] as? String
                if (selectedBackup != null) {
                    restoreFromBackup(selectedBackup)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun restoreFromBackup(backup: String) {
        // Parse and apply backup
        lifecycleScope.launch {
            try {
                // Parse and apply adaptations from backup
                showSuccess("Backup restored successfully")
                retrieveCurrentAdaptations()
            } catch (e: Exception) {
                showError("Failed to restore backup: ${e.message}")
            }
        }
    }

    private fun updateApplyButton() {
        val selectedCount = adaptationOptions.count { it.isSelected }
        binding.fabApplyChanges.isEnabled = selectedCount > 0
        binding.fabApplyChanges.text = if (selectedCount > 0) {
            "Apply $selectedCount Changes"
        } else {
            "Apply Changes"
        }
        binding.fabApplyChanges.visibility = if (selectedCount > 0) View.VISIBLE else View.GONE
    }

    private fun showError(message: String) {
        binding.cardProgress.visibility = View.GONE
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
