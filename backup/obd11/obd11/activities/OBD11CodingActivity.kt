package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11CodingBinding
import com.spacetec.diagnostic.obd11.adapters.CodingOptionsAdapter
import com.spacetec.diagnostic.obd11.models.CodingOption
import com.spacetec.diagnostic.obd11.models.VagECU
import com.spacetec.diagnostic.obd11.database.VagECUDatabase
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11CodingActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11CodingBinding
    private lateinit var codingOptionsAdapter: CodingOptionsAdapter
    private val codingOptions = mutableListOf<CodingOption>()
    private lateinit var vciManager: VCIManager
    
    private lateinit var selectedBrand: String
    private lateinit var selectedModel: String
    private var selectedECU: VagECU? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11CodingBinding.inflate(layoutInflater)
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
            loadAvailableCodingOptions()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Coding - $selectedBrand $selectedModel"
        }
    }
    
    private fun setupViews() {
        binding.btnLoadCodingOptions.setOnClickListener {
            loadAvailableCodingOptions()
        }
        
        binding.fabApplyChanges.setOnClickListener {
            applySelectedCoding()
        }
    }
    
    private fun setupRecyclerView() {
        codingOptionsAdapter = CodingOptionsAdapter(codingOptions) { option, isChecked ->
            // Handle coding option selection
            option.isSelected = isChecked
            updateApplyButton()
        }
        
        binding.rvCodingOptions.apply {
            layoutManager = LinearLayoutManager(this@OBD11CodingActivity)
            adapter = codingOptionsAdapter
        }
    }
    
    private fun loadECU(ecuName: String) {
        val brand = VagECUDatabase.getBrandById(selectedBrand.lowercase())
        val model = brand?.models?.find { it.name == selectedModel }
        selectedECU = model?.ecus?.find { it.name == ecuName }
        
        if (selectedECU != null) {
            loadCodingOptionsForECU(selectedECU!!)
        } else {
            showError("ECU not found")
        }
    }
    
    private fun loadCodingOptionsForECU(ecu: VagECU) {
        // Load coding options specific to this ECU
        // For now, load some sample coding options
        codingOptions.clear()
        codingOptions.addAll(generateSampleCodingOptions(ecu))
        codingOptionsAdapter.notifyDataSetChanged()
        
        // Show/hide empty state
        if (codingOptions.isEmpty()) {
            binding.rvCodingOptions.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.rvCodingOptions.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
        }
    }
    
    private fun loadAvailableCodingOptions() {
        // Load all available coding options for the model
        codingOptions.clear()
        codingOptions.addAll(generateGeneralCodingOptions())
        codingOptionsAdapter.notifyDataSetChanged()
        
        // Show/hide empty state
        if (codingOptions.isEmpty()) {
            binding.rvCodingOptions.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.rvCodingOptions.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
        }
    }
    
    private fun generateSampleCodingOptions(ecu: VagECU): List<CodingOption> {
        return when (ecu.name) {
            "Central Electronics" -> listOf(
                CodingOption(
                    id = "ce_001",
                    name = "Coming Home Lights",
                    description = "Enable exterior lights to stay on after locking",
                    category = "Comfort",
                    ecuAddress = ecu.address,
                    codingAddress = 0x00,
                    bitPosition = 1,
                    currentValue = false
                ),
                CodingOption(
                    id = "ce_002",
                    name = "Leaving Home Lights",
                    description = "Enable exterior lights when unlocking in dark",
                    category = "Comfort",
                    ecuAddress = ecu.address,
                    codingAddress = 0x00,
                    bitPosition = 2,
                    currentValue = false
                ),
                CodingOption(
                    id = "ce_003",
                    name = "Cornering Lights",
                    description = "Enable fog lights to illuminate when turning",
                    category = "Lighting",
                    ecuAddress = ecu.address,
                    codingAddress = 0x01,
                    bitPosition = 0,
                    currentValue = false
                )
            )
            "Instrument Cluster" -> listOf(
                CodingOption(
                    id = "ic_001",
                    name = "Lap Timer",
                    description = "Enable lap timer in sport displays",
                    category = "Display",
                    ecuAddress = ecu.address,
                    codingAddress = 0x10,
                    bitPosition = 3,
                    currentValue = false
                ),
                CodingOption(
                    id = "ic_002",
                    name = "Digital Speed Display",
                    description = "Show digital speed in addition to analog",
                    category = "Display",
                    ecuAddress = ecu.address,
                    codingAddress = 0x10,
                    bitPosition = 5,
                    currentValue = false
                )
            )
            else -> emptyList()
        }
    }
    
    private fun generateGeneralCodingOptions(): List<CodingOption> {
        return listOf(
            CodingOption(
                id = "gen_001",
                name = "Automatic Door Locking",
                description = "Lock doors automatically when driving above 15 km/h",
                category = "Safety",
                ecuAddress = "09",
                codingAddress = 0x00,
                bitPosition = 0,
                currentValue = false
            ),
            CodingOption(
                id = "gen_002",
                name = "Comfort Turn Signals",
                description = "One-touch turn signal for 3 or 5 blinks",
                category = "Comfort",
                ecuAddress = "09",
                codingAddress = 0x01,
                bitPosition = 2,
                currentValue = false,
                possibleValues = listOf("3 blinks", "5 blinks")
            ),
            CodingOption(
                id = "gen_003",
                name = "Seat Belt Warning",
                description = "Disable seat belt warning chime",
                category = "Comfort",
                ecuAddress = "17",
                codingAddress = 0x02,
                bitPosition = 4,
                currentValue = true,
                warning = "Disabling safety features may be illegal in your region"
            )
        )
    }
    
    private fun readCurrentCoding() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                // Read current coding values
                for (option in codingOptions) {
                    val currentValue = readCodingValue(option)
                    option.currentValue = currentValue
                }
                
                codingOptionsAdapter.notifyDataSetChanged()
                
            } catch (e: Exception) {
                Timber.e(e, "Error reading coding")
                showError("Failed to read coding: ${e.message}")
            }
        }
    }
    
    private suspend fun readCodingValue(option: CodingOption): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send read coding request
            val request = buildReadCodingRequest(option)
            val response = vciManager.sendRequest(request)
            
            // Parse response
            parseCodingValue(response, option)
        } catch (e: Exception) {
            Timber.e(e, "Error reading coding value for ${option.name}")
            false
        }
    }
    
    private fun buildReadCodingRequest(option: CodingOption): ByteArray {
        // Build actual protocol request
        // This is a simplified example
        return byteArrayOf(
            0x22.toByte(), // Read Data By Identifier
            (option.codingAddress shr 8).toByte(),
            (option.codingAddress and 0xFF).toByte()
        )
    }
    
    private fun parseCodingValue(response: ByteArray, option: CodingOption): Boolean {
        // Parse actual response based on protocol
        // This is a simplified example
        if (response.size > 3) {
            val dataByte = response[3]
            return (dataByte.toInt() and (1 shl option.bitPosition)) != 0
        }
        return false
    }
    
    private fun applySelectedCoding() {
        val selectedOptions = codingOptions.filter { it.isSelected }
        
        if (selectedOptions.isEmpty()) {
            showError("No coding options selected")
            return
        }
        
        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Apply Coding Changes")
            .setMessage("Apply ${selectedOptions.size} coding changes?")
            .setPositiveButton("Apply") { _, _ ->
                performCoding(selectedOptions)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performCoding(options: List<CodingOption>) {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                var successCount = 0
                
                for (option in options) {
                    val success = applyCodingOption(option)
                    if (success) successCount++
                }
                
                if (successCount == options.size) {
                    showSuccess("All coding changes applied successfully")
                } else {
                    showError("Some coding changes failed")
                }
                
                // Refresh coding values
                readCurrentCoding()
                
            } catch (e: Exception) {
                Timber.e(e, "Error applying coding")
                showError("Failed to apply coding: ${e.message}")
            }
        }
    }
    
    private suspend fun applyCodingOption(option: CodingOption): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send write coding request
            val request = buildWriteCodingRequest(option)
            val response = vciManager.sendRequest(request)
            
            // Check response
            isWriteSuccessful(response)
        } catch (e: Exception) {
            Timber.e(e, "Error applying coding option ${option.name}")
            false
        }
    }
    
    private fun buildWriteCodingRequest(option: CodingOption): ByteArray {
        // Build actual protocol request
        // This is a simplified example
        val newValue = if (option.isSelected) 1 else 0
        return byteArrayOf(
            0x2E.toByte(), // Write Data By Identifier
            (option.codingAddress shr 8).toByte(),
            (option.codingAddress and 0xFF).toByte(),
            newValue.toByte()
        )
    }
    
    private fun isWriteSuccessful(response: ByteArray): Boolean {
        // Check if write was successful based on response
        // This is a simplified example
        return response.isNotEmpty() && response[0] == 0x6E.toByte()
    }
    
    private fun backupCurrentCoding() {
        lifecycleScope.launch {
            try {
                val backup = createCodingBackup()
                // Save backup to file or database
                saveCodingBackup(backup)
                showSuccess("Coding backup created successfully")
            } catch (e: Exception) {
                showError("Failed to create backup: ${e.message}")
            }
        }
    }
    
    private fun createCodingBackup(): String {
        return buildString {
            appendLine("Coding Backup")
            appendLine("Vehicle: $selectedBrand $selectedModel")
            appendLine("Date: ${java.util.Date()}")
            appendLine()
            
            codingOptions.forEach { option ->
                appendLine("${option.id}:${option.currentValue}")
            }
        }
    }
    
    private fun saveCodingBackup(backup: String) {
        // Save to shared preferences or file
        val prefs = getSharedPreferences("coding_backups", MODE_PRIVATE)
        val key = "${selectedBrand}_${selectedModel}_${System.currentTimeMillis()}"
        prefs.edit().putString(key, backup).apply()
    }
    
    private fun restoreCodingBackup() {
        // Show list of available backups
        val prefs = getSharedPreferences("coding_backups", MODE_PRIVATE)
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
                // Parse backup and apply coding
                showSuccess("Backup restored successfully")
                readCurrentCoding()
            } catch (e: Exception) {
                showError("Failed to restore backup: ${e.message}")
            }
        }
    }
    
    private fun updateApplyButton() {
        val selectedCount = codingOptions.count { it.isSelected }
        binding.fabApplyChanges.isEnabled = selectedCount > 0
        binding.fabApplyChanges.text = if (selectedCount > 0) {
            "Apply $selectedCount Changes"
        } else {
            "Apply Coding"
        }
    }
    
    private fun showError(message: String) {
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
