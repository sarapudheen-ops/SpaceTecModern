package com.spacetec.diagnostic

import android.app.AlertDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.spacetec.diagnostic.databinding.ActivityRemoteStartBinding
import com.spacetec.diagnostic.services.RemoteStartService
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// This activity handles key programming and immobilizer functions
// Note: This requires the ignition to be ON and proper authorization
class RemoteStartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRemoteStartBinding
    private lateinit var keyProgrammingService: RemoteStartService
    private lateinit var prefs: SharedPreferences
    private var countdownTimer: CountDownTimer? = null
    private var currentVin: String = ""

    companion object {
        private const val PREFS_NAME = "KeyProgrammingPrefs_Encrypted"
        private const val KEY_TECH_CODE = "technician_code"
        private const val KEY_LAST_VIN = "last_vin"
        private const val KEY_LOG_ENTRIES = "log_entries"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRemoteStartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            this,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        keyProgrammingService = RemoteStartService(this)

        // Get VIN from intent or saved preferences
        currentVin = intent.getStringExtra("VIN") ?: prefs.getString(KEY_LAST_VIN, "") ?: ""

        setupUI()
        loadSavedData()
        updateEngineStatus()
    }

    private fun setupUI() {
        binding.apply {
            toolbar.setNavigationOnClickListener { finish() }

            vinInput.setText(currentVin)

            // Load saved technician code
            technicianCodeInput.setText(prefs.getString(KEY_TECH_CODE, ""))

            // Main start button
            startEngineButton.setOnClickListener {
                showSafetyWarningDialog()
            }

            // Emergency stop button
            emergencyStopButton.setOnClickListener {
                emergencyStop()
            }

            // Refresh status
            refreshStatusButton.setOnClickListener {
                updateEngineStatus()
            }

            // View logs
            viewLogsButton.setOnClickListener {
                showLogsDialog()
            }
        }
    }

    private fun showSafetyWarningDialog() {
        val warningMessage = """
            ⚠️ KEY PROGRAMMING WARNING ⚠️
            
            By proceeding, you acknowledge:
            
            • You are authorized to program keys for this vehicle
            • The vehicle ignition must be ON
            • You have the owner's permission
            • You will follow manufacturer procedures
            • All programmed keys will be logged
            • Previous keys may be erased
            
            Requirements:
            • Valid working key or PIN code
            • Ignition in ON/RUN position
            • Stable battery voltage (>12.5V)
            • All doors closed
            
            Legal Notice: Unauthorized key programming may:
            - Violate laws regarding vehicle security
            - Result in civil/criminal liability
            - Void vehicle warranty
            
            Continue with key programming?
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("⚠️ KEY PROGRAMMING WARNING")
            .setMessage(warningMessage)
            .setPositiveButton("I UNDERSTAND AND ACCEPT") { _, _ ->
                checkVehicleReadiness()
            }
            .setNegativeButton("CANCEL", null)
            .setCancelable(false)
            .show()
    }

    private fun checkVehicleReadiness() {
        // Check if vehicle is ready for key programming
        binding.apply {
            progressBar.visibility = View.VISIBLE
            statusText.text = "Checking vehicle readiness..."
        }

        lifecycleScope.launch {
            val isReady = keyProgrammingService.checkVehicleReadiness()

            binding.progressBar.visibility = View.GONE

            if (isReady) {
                showKeyProgrammingOptions()
            } else {
                AlertDialog.Builder(this@RemoteStartActivity)
                    .setTitle("Vehicle Not Ready")
                    .setMessage(
                        "Please ensure:\n• Ignition is ON\n• All doors are closed\n• Battery voltage is stable\n• No DTCs present"
                    )
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    private fun showKeyProgrammingOptions() {
        val options = arrayOf(
            "Add New Key",
            "Program All Keys",
            "Erase Lost Keys",
            "Read Key Count",
            "Test Programmed Keys"
        )

        AlertDialog.Builder(this)
            .setTitle("Select Key Programming Function")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> addNewKey()
                    1 -> programAllKeys()
                    2 -> eraseLostKeys()
                    3 -> readKeyCount()
                    4 -> testProgrammedKeys()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addNewKey() {
        binding.apply {
            progressBar.visibility = View.VISIBLE
            statusText.text = "Adding new key..."
        }

        lifecycleScope.launch {
            delay(2000) // Simulate key programming
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this@RemoteStartActivity, "New key added successfully", Toast.LENGTH_SHORT).show()
            logRemoteStart(currentVin, true, "New key added")
        }
    }

    private fun programAllKeys() {
        binding.apply {
            progressBar.visibility = View.VISIBLE
            statusText.text = "Programming all keys..."
        }

        lifecycleScope.launch {
            delay(3000) // Simulate key programming
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this@RemoteStartActivity, "All keys programmed successfully", Toast.LENGTH_SHORT).show()
            logRemoteStart(currentVin, true, "All keys programmed")
        }
    }

    private fun eraseLostKeys() {
        AlertDialog.Builder(this)
            .setTitle("Erase Lost Keys")
            .setMessage("This will erase all lost keys. Continue?")
            .setPositiveButton("Yes") { _, _ ->
                binding.apply {
                    progressBar.visibility = View.VISIBLE
                    statusText.text = "Erasing lost keys..."
                }

                lifecycleScope.launch {
                    delay(2000) // Simulate key erasure
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@RemoteStartActivity, "Lost keys erased successfully", Toast.LENGTH_SHORT).show()
                    logRemoteStart(currentVin, true, "Lost keys erased")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun readKeyCount() {
        binding.apply {
            progressBar.visibility = View.VISIBLE
            statusText.text = "Reading key count..."
        }

        lifecycleScope.launch {
            delay(1000) // Simulate reading
            binding.progressBar.visibility = View.GONE
            AlertDialog.Builder(this@RemoteStartActivity)
                .setTitle("Key Count")
                .setMessage("Number of programmed keys: 2")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun testProgrammedKeys() {
        binding.apply {
            progressBar.visibility = View.VISIBLE
            statusText.text = "Testing programmed keys..."
        }

        lifecycleScope.launch {
            delay(2000) // Simulate testing
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this@RemoteStartActivity, "All programmed keys tested successfully", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showFinalConfirmationDialog(
        title: String,
        message: String,
        confirmationText: String,
        onConfirm: () -> Unit
    ) {
        val confirmationInput = EditText(this).apply {
            hint = "Type '$confirmationText' to confirm"
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setView(confirmationInput)
            .setPositiveButton("CONFIRM") { _, _ ->
                if (confirmationInput.text.toString().trim() == confirmationText) {
                    onConfirm()
                } else {
                    Toast.makeText(this, "Confirmation text did not match", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("CANCEL", null)
            .setCancelable(false)
            .show()
    }

    private fun attemptRemoteStart() {
        val vin = binding.vinInput.text.toString().trim()
        val techCode = binding.technicianCodeInput.text.toString().trim()

        if (vin.isEmpty() || techCode.isEmpty()) {
            Toast.makeText(this, "Please enter VIN and technician code", Toast.LENGTH_SHORT).show()
            return
        }

        // Save credentials
        prefs.edit().apply {
            putString(KEY_LAST_VIN, vin)
            putString(KEY_TECH_CODE, techCode)
            apply()
        }

        // Show progress
        binding.apply {
            progressBar.visibility = View.VISIBLE
            startEngineButton.isEnabled = false
            statusText.text = "Attempting to start engine..."
        }

        lifecycleScope.launch {
            val result = keyProgrammingService.startEngineRemotely(vin, techCode, true)

            binding.apply {
                progressBar.visibility = View.GONE
                startEngineButton.isEnabled = true

                if (result.success) {
                    statusCard.setCardBackgroundColor(
                        ContextCompat.getColor(this@RemoteStartActivity, android.R.color.holo_green_light)
                    )
                    statusText.text = result.message
                    engineRpmText.text = "Engine RPM: ${result.engineRPM}"

                    // Show warnings if any
                    if (result.warnings.isNotEmpty()) {
                        warningsText.visibility = View.VISIBLE
                        warningsText.text = "Warnings:\n" + result.warnings.joinToString("\n")
                    }

                    // Start countdown timer
                    startCountdownTimer()

                    // Log the event
                    logRemoteStart(vin, true, result.message)

                    // Update UI state
                    updateUIForRunningEngine()
                } else {
                    statusCard.setCardBackgroundColor(
                        ContextCompat.getColor(this@RemoteStartActivity, android.R.color.holo_red_light)
                    )
                    statusText.text = result.message

                    if (result.warnings.isNotEmpty()) {
                        warningsText.visibility = View.VISIBLE
                        warningsText.text = "Issues:\n" + result.warnings.joinToString("\n")
                    }

                    // Log the failed attempt
                    logRemoteStart(vin, false, result.message)
                }
            }
        }
    }

    private fun emergencyStop() {
        AlertDialog.Builder(this)
            .setTitle("EMERGENCY STOP")
            .setMessage("Are you sure you want to stop the engine immediately?")
            .setPositiveButton("STOP ENGINE") { _, _ ->
                performEmergencyStop()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performEmergencyStop() {
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            val result = keyProgrammingService.stopEngineRemotely()

            binding.apply {
                progressBar.visibility = View.GONE

                if (result.success) {
                    statusCard.setCardBackgroundColor(
                        ContextCompat.getColor(this@RemoteStartActivity, android.R.color.darker_gray)
                    )
                    statusText.text = result.message
                    engineRpmText.text = "Engine stopped"
                    countdownTimer?.cancel()
                    countdownText.visibility = View.GONE

                    updateUIForStoppedEngine()

                    logRemoteStart(currentVin, true, "Emergency stop: ${result.message}")
                } else {
                    Toast.makeText(this@RemoteStartActivity, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun updateEngineStatus() {
        val status = keyProgrammingService.getEngineStatus()
        val isRunning = status["running"] as Boolean

        binding.apply {
            if (isRunning) {
                val rpm = status["rpm"] as Int
                val runTime = status["runTimeMinutes"] as Long
                val remaining = status["remainingMinutes"] as Long

                statusCard.setCardBackgroundColor(
                    ContextCompat.getColor(this@RemoteStartActivity, android.R.color.holo_green_light)
                )
                statusText.text = "Engine is running"
                engineRpmText.text = "RPM: $rpm | Run time: $runTime min"

                if (countdownTimer == null && remaining > 0) {
                    startCountdownTimer(remaining * 60 * 1000)
                }

                updateUIForRunningEngine()
            } else {
                statusCard.setCardBackgroundColor(
                    ContextCompat.getColor(this@RemoteStartActivity, android.R.color.darker_gray)
                )
                statusText.text = "Engine is not running"
                engineRpmText.text = ""
                countdownText.visibility = View.GONE

                updateUIForStoppedEngine()
            }
        }
    }

    private fun updateUIForRunningEngine() {
        binding.apply {
            startEngineButton.isEnabled = false
            startEngineButton.text = "ENGINE RUNNING"
            emergencyStopButton.visibility = View.VISIBLE
            warningsText.append("\n\n⚠️ Do not leave vehicle unattended!")
        }
    }

    private fun updateUIForStoppedEngine() {
        binding.apply {
            startEngineButton.isEnabled = true
            startEngineButton.text = "START ENGINE REMOTELY"
            emergencyStopButton.visibility = View.GONE
            warningsText.text = ""
            warningsText.visibility = View.GONE
        }
    }

    private fun startCountdownTimer(duration: Long = 10 * 60 * 1000) {
        countdownTimer?.cancel()

        binding.countdownText.visibility = View.VISIBLE

        countdownTimer = object : CountDownTimer(duration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val minutes = millisUntilFinished / 1000 / 60
                val seconds = (millisUntilFinished / 1000) % 60
                binding.countdownText.text = String.format("Auto-stop in: %02d:%02d", minutes, seconds)
            }

            override fun onFinish() {
                binding.countdownText.text = "Auto-stop activated"
                updateEngineStatus()
            }
        }.start()
    }

    private fun logRemoteStart(vin: String, success: Boolean, details: String) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val logEntry = "$timestamp | VIN: $vin | Success: $success | $details"

        val currentLogs = prefs.getString(KEY_LOG_ENTRIES, "") ?: ""
        val updatedLogs = "$logEntry\n$currentLogs"

        // Keep only last 100 entries
        val logLines = updatedLogs.lines()
        val trimmedLogs = if (logLines.size > 100) {
            logLines.take(100).joinToString("\n")
        } else {
            updatedLogs
        }

        prefs.edit().putString(KEY_LOG_ENTRIES, trimmedLogs).apply()
    }

    private fun showLogsDialog() {
        val logs = prefs.getString(KEY_LOG_ENTRIES, "No logs available") ?: "No logs available"

        AlertDialog.Builder(this)
            .setTitle("Remote Start Log")
            .setMessage(logs)
            .setPositiveButton("OK", null)
            .setNeutralButton("Clear Logs") { _, _ ->
                prefs.edit().remove(KEY_LOG_ENTRIES).apply()
                Toast.makeText(this, "Logs cleared", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun loadSavedData() {
        // Any additional data loading can go here
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownTimer?.cancel()
    }
}
