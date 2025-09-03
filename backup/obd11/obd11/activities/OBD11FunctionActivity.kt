package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.database.VagECUDatabase
import com.spacetec.diagnostic.obd11.models.ECUFunction
import com.spacetec.diagnostic.obd11.models.ECUFunctionCategory
import com.spacetec.diagnostic.obd11.adapters.ECUFunctionAdapter
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator

class OBD11FunctionActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var functionTitleText: MaterialTextView
    private lateinit var functionDescriptionText: MaterialTextView
    private lateinit var functionRecyclerView: RecyclerView
    private lateinit var executeButton: MaterialButton
    private lateinit var progressIndicator: LinearProgressIndicator
    private lateinit var statusCard: MaterialCardView
    private lateinit var statusText: MaterialTextView
    
    private lateinit var currentFunction: ECUFunction
    private lateinit var functionAdapter: ECUFunctionAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obd11_function)
        
        initializeViews()
        setupToolbar()
        loadFunctionData()
        setupRecyclerView()
        setupListeners()
    }
    
    private fun initializeViews() {
        toolbar = findViewById(R.id.toolbar)
        functionTitleText = findViewById(R.id.functionTitleText)
        functionDescriptionText = findViewById(R.id.functionDescriptionText)
        functionRecyclerView = findViewById(R.id.functionRecyclerView)
        executeButton = findViewById(R.id.executeButton)
        progressIndicator = findViewById(R.id.progressIndicator)
        statusCard = findViewById(R.id.statusCard)
        statusText = findViewById(R.id.statusText)
    }
    
    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "ECU Function"
    }
    
    private fun loadFunctionData() {
        val brandId = intent.getStringExtra("brandId") ?: return
        val modelId = intent.getStringExtra("modelId") ?: return
        val ecuId = intent.getStringExtra("ecuId") ?: return
        val functionId = intent.getStringExtra("functionId") ?: return
        
        val function = VagECUDatabase.getFunctionById(brandId, modelId, ecuId, functionId)
        if (function != null) {
            currentFunction = function
            displayFunctionInfo()
        } else {
            Toast.makeText(this, "Function not found", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    
    private fun displayFunctionInfo() {
        functionTitleText.text = currentFunction.name
        functionDescriptionText.text = currentFunction.description
        
        // Update toolbar title
        supportActionBar?.title = currentFunction.name
        
        // Setup execute button based on function category
        executeButton.text = getExecuteButtonText(currentFunction.category)
        executeButton.setCompoundDrawablesWithIntrinsicBounds(
            getExecuteButtonIcon(currentFunction.category), 0, 0, 0
        )
    }
    
    private fun getExecuteButtonText(category: ECUFunctionCategory): String {
        return when (category) {
            ECUFunctionCategory.BASIC_SETTINGS -> "Open Settings"
            ECUFunctionCategory.CODING -> "Start Coding"
            ECUFunctionCategory.ADAPTATIONS -> "Open Adaptations"
            ECUFunctionCategory.SECURITY_ACCESS -> "Access Security"
            ECUFunctionCategory.LIVE_DATA -> "Start Live Data"
            ECUFunctionCategory.FAULT_CODES -> "Read Fault Codes"
            ECUFunctionCategory.OUTPUT_TESTS -> "Start Output Tests"
            ECUFunctionCategory.SYSTEM_INFO -> "Read System Info"
            ECUFunctionCategory.GUIDED_FUNCTIONS -> "Start Guided Function"
            ECUFunctionCategory.BACKUP_RESTORE -> "Backup/Restore"
        }
    }
    
    private fun getExecuteButtonIcon(category: ECUFunctionCategory): Int {
        return when (category) {
            ECUFunctionCategory.BASIC_SETTINGS -> R.drawable.ic_settings_24
            ECUFunctionCategory.CODING -> R.drawable.ic_code_24
            ECUFunctionCategory.ADAPTATIONS -> R.drawable.ic_tune_24
            ECUFunctionCategory.SECURITY_ACCESS -> R.drawable.ic_security_24
            ECUFunctionCategory.LIVE_DATA -> R.drawable.ic_live_tv_24
            ECUFunctionCategory.FAULT_CODES -> R.drawable.ic_error_24
            ECUFunctionCategory.OUTPUT_TESTS -> R.drawable.ic_test_24
            ECUFunctionCategory.SYSTEM_INFO -> R.drawable.ic_info_24
            ECUFunctionCategory.GUIDED_FUNCTIONS -> R.drawable.ic_build_24
            ECUFunctionCategory.BACKUP_RESTORE -> R.drawable.ic_backup_24
        }
    }
    
    private fun setupRecyclerView() {
        functionAdapter = ECUFunctionAdapter(emptyList()) { function ->
            // Handle sub-function clicks
            executeSubFunction(function)
        }
        
        functionRecyclerView.adapter = functionAdapter
        functionRecyclerView.layoutManager = LinearLayoutManager(this)
    }
    
    private fun setupListeners() {
        executeButton.setOnClickListener {
            executeFunction()
        }
        
        toolbar.setNavigationOnClickListener {
            finish()
        }
    }
    
    private fun executeFunction() {
        showProgress(true)
        updateStatus("Connecting to ECU...")
        
        // Simulate function execution
        executeButton.postDelayed({
            when (currentFunction.category) {
                ECUFunctionCategory.FAULT_CODES -> executeFaultCodes()
                ECUFunctionCategory.LIVE_DATA -> executeLiveData()
                ECUFunctionCategory.CODING -> executeCoding()
                ECUFunctionCategory.BASIC_SETTINGS -> executeBasicSettings()
                ECUFunctionCategory.ADAPTATIONS -> executeAdaptations()
                ECUFunctionCategory.OUTPUT_TESTS -> executeOutputTests()
                ECUFunctionCategory.SYSTEM_INFO -> executeSystemInfo()
                ECUFunctionCategory.SECURITY_ACCESS -> executeSecurityAccess()
                ECUFunctionCategory.GUIDED_FUNCTIONS -> executeGuidedFunction()
                ECUFunctionCategory.BACKUP_RESTORE -> executeBackupRestore()
            }
        }, 2000)
    }
    
    private fun executeFaultCodes() {
        updateStatus("Reading fault codes...")
        
        // Simulate fault code reading
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Found 2 fault codes:\n• P0300 - Random Misfire\n• P0171 - System Too Lean")
            
            // Show fault codes in a dialog or new activity
            Toast.makeText(this, "Fault codes retrieved successfully", Toast.LENGTH_SHORT).show()
        }, 3000)
    }
    
    private fun executeLiveData() {
        updateStatus("Starting live data stream...")
        
        // Simulate live data
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Live data active:\n• RPM: 850\n• Coolant Temp: 90°C\n• Load: 25%")
            
            Toast.makeText(this, "Live data stream started", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeCoding() {
        updateStatus("Reading current coding...")
        
        // Simulate coding
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Current coding loaded. Ready for modifications.")
            
            Toast.makeText(this, "Coding interface ready", Toast.LENGTH_SHORT).show()
        }, 2500)
    }
    
    private fun executeBasicSettings() {
        updateStatus("Loading basic settings...")
        
        // Simulate basic settings
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Basic settings loaded. Adjustments available.")
            
            Toast.makeText(this, "Basic settings ready", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeAdaptations() {
        updateStatus("Loading adaptations...")
        
        // Simulate adaptations
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Adaptations loaded. Channels available for adjustment.")
            
            Toast.makeText(this, "Adaptations ready", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeOutputTests() {
        updateStatus("Starting output tests...")
        
        // Simulate output tests
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Output tests ready. Select components to test.")
            
            Toast.makeText(this, "Output tests initialized", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeSystemInfo() {
        updateStatus("Reading system information...")
        
        // Simulate system info
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("System Info:\n• Part No: 03C 906 016 AE\n• SW: 0001\n• HW: 0001")
            
            Toast.makeText(this, "System information retrieved", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeSecurityAccess() {
        updateStatus("Requesting security access...")
        
        // Simulate security access
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Security access granted. Advanced functions available.")
            
            Toast.makeText(this, "Security access obtained", Toast.LENGTH_SHORT).show()
        }, 3000)
    }
    
    private fun executeGuidedFunction() {
        updateStatus("Starting guided function...")
        
        // Simulate guided function
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Guided function ready. Follow step-by-step instructions.")
            
            Toast.makeText(this, "Guided function started", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeBackupRestore() {
        updateStatus("Preparing backup/restore...")
        
        // Simulate backup/restore
        executeButton.postDelayed({
            showProgress(false)
            updateStatus("Backup/restore ready. Select operation type.")
            
            Toast.makeText(this, "Backup/restore initialized", Toast.LENGTH_SHORT).show()
        }, 2000)
    }
    
    private fun executeSubFunction(function: ECUFunction) {
        Toast.makeText(this, "Executing: ${function.name}", Toast.LENGTH_SHORT).show()
        // Handle sub-function execution
    }
    
    private fun showProgress(show: Boolean) {
        progressIndicator.visibility = if (show) View.VISIBLE else View.GONE
        executeButton.isEnabled = !show
    }
    
    private fun updateStatus(message: String) {
        statusText.text = message
        statusCard.visibility = View.VISIBLE
    }
}
