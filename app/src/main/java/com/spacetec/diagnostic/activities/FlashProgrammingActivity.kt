package com.spacetec.diagnostic.activities

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityFlashProgrammingBinding
import kotlinx.coroutines.*

class FlashProgrammingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFlashProgrammingBinding
    private var selectedECU: ECUFlashInfo? = null
    private var selectedFile: Uri? = null
    private val flashScope = CoroutineScope(Dispatchers.Main + Job())

    data class ECUFlashInfo(
        val name: String,
        val currentVersion: String,
        val partNumber: String,
        val flashCapable: Boolean,
        val protocol: String,
        val address: String
    )

    data class FlashFile(
        val name: String,
        val version: String,
        val checksum: String,
        val size: Long,
        val ecuCompatibility: List<String>
    )

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedFile = it
            validateFlashFile(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFlashProgrammingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadAvailableECUs()
    }

    private fun setupUI() {
        binding.apply {
            btnSelectFile.setOnClickListener {
                selectFlashFile()
            }

            btnStartFlash.setOnClickListener {
                if (selectedECU != null && selectedFile != null) {
                    showFlashConfirmationDialog()
                } else {
                    Toast.makeText(
                        this@FlashProgrammingActivity,
                        "Please select ECU and flash file first",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            btnReadECU.setOnClickListener {
                selectedECU?.let { readECUInfo(it) }
            }

            btnBackupECU.setOnClickListener {
                selectedECU?.let { backupECU(it) }
            }
        }
    }

    private fun loadAvailableECUs() {
        val ecuList = listOf(
            ECUFlashInfo(
                "01-Engine Control Module",
                "SW: 8V0 906 259 H",
                "8V0906259H",
                true,
                "UDS",
                "0x01"
            ),
            ECUFlashInfo(
                "02-Transmission Control",
                "SW: 0CW 300 051 E",
                "0CW300051E",
                true,
                "UDS",
                "0x02"
            ),
            ECUFlashInfo(
                "09-Central Electronics",
                "SW: 5Q0 937 084 CK",
                "5Q0937084CK",
                true,
                "UDS",
                "0x09"
            ),
            ECUFlashInfo(
                "19-Gateway",
                "SW: 7N0 907 530 Q",
                "7N0907530Q",
                true,
                "KWP2000",
                "0x19"
            ),
            ECUFlashInfo(
                "5F-Information System",
                "SW: 5G0 035 020 F",
                "5G0035020F",
                true,
                "UDS",
                "0x5F"
            ),
            ECUFlashInfo(
                "A5-Front Camera",
                "SW: 5Q0 980 653 E",
                "5Q0980653E",
                false,
                "UDS",
                "0xA5"
            )
        )

        binding.ecuRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.ecuRecyclerView.adapter = ECUFlashAdapter(ecuList) { ecu ->
            selectECU(ecu)
        }
    }

    private fun selectECU(ecu: ECUFlashInfo) {
        selectedECU = ecu
        binding.selectedECUText.text = """
            Selected ECU: ${ecu.name}
            Current Version: ${ecu.currentVersion}
            Part Number: ${ecu.partNumber}
            Protocol: ${ecu.protocol}
            Flash Capable: ${if (ecu.flashCapable) "Yes" else "No"}
        """.trimIndent()

        if (!ecu.flashCapable) {
            Toast.makeText(
                this,
                "This ECU does not support flash programming",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun selectFlashFile() {
        filePickerLauncher.launch("*/*")
    }

    private fun validateFlashFile(uri: Uri) {
        // In real implementation, validate file format, checksum, compatibility
        binding.selectedFileText.text = """
            Selected File: ${uri.lastPathSegment}
            Status: Validation pending...
        """.trimIndent()

        // Simulate validation
        flashScope.launch {
            binding.flashProgress.isIndeterminate = true
            delay(2000) // Simulate validation time

            binding.selectedFileText.text = """
                Selected File: ${uri.lastPathSegment}
                Status: Valid flash file
                Version: SW: 8V0 906 259 J (newer)
                Size: 2.4 MB
                Checksum: OK
            """.trimIndent()
            binding.flashProgress.isIndeterminate = false
        }
    }

    private fun showFlashConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Flash Programming Confirmation")
            .setMessage(
                """
                ECU: ${selectedECU?.name}
                Current: ${selectedECU?.currentVersion}
                New Version: SW: 8V0 906 259 J
                
                WARNING: This process will update the ECU firmware.
                - Do not disconnect power during flashing
                - Keep engine running if required
                - Process takes 5-15 minutes
                
                Continue with flash programming?
                """.trimIndent()
            )
            .setPositiveButton("Start Flash") { _, _ ->
                startFlashProgramming()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startFlashProgramming() {
        binding.apply {
            btnStartFlash.isEnabled = false
            btnSelectFile.isEnabled = false
            flashProgress.progress = 0
            flashStatusText.text = "Initializing flash sequence..."
        }

        flashScope.launch {
            try {
                // Step 1: Enter programming session
                updateFlashStatus("Entering programming session...", 10)
                delay(1000)

                // Step 2: Security access
                updateFlashStatus("Performing security access...", 20)
                delay(1500)

                // Step 3: Erase flash memory
                updateFlashStatus("Erasing flash memory...", 30)
                delay(2000)

                // Step 4: Download flash data
                for (i in 4..9) {
                    updateFlashStatus("Downloading block $i of 10...", 30 + (i * 6))
                    delay(1000)
                }

                // Step 5: Verify checksum
                updateFlashStatus("Verifying checksum...", 95)
                delay(1500)

                // Step 6: Reset ECU
                updateFlashStatus("Resetting ECU...", 100)
                delay(1000)

                // Success
                showFlashSuccess()
            } catch (e: Exception) {
                showFlashError(e.message ?: "Unknown error")
            } finally {
                binding.btnStartFlash.isEnabled = true
                binding.btnSelectFile.isEnabled = true
            }
        }
    }

    private suspend fun updateFlashStatus(status: String, progress: Int) {
        withContext(Dispatchers.Main) {
            binding.flashStatusText.text = status
            binding.flashProgress.progress = progress
        }
    }

    private fun showFlashSuccess() {
        AlertDialog.Builder(this)
            .setTitle("Flash Programming Successful")
            .setMessage(
                """
                ECU successfully updated!
                
                New Version: SW: 8V0 906 259 J
                
                Please cycle ignition and clear any fault codes.
                """.trimIndent()
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showFlashError(error: String) {
        AlertDialog.Builder(this)
            .setTitle("Flash Programming Failed")
            .setMessage("Error: $error\n\nPlease check connection and try again.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun readECUInfo(ecu: ECUFlashInfo) {
        flashScope.launch {
            binding.flashProgress.isIndeterminate = true
            binding.flashStatusText.text = "Reading ECU information..."

            delay(1500) // Simulate read time

            val info = """
                ECU Information:
                
                Part Number: ${ecu.partNumber}
                Software Version: ${ecu.currentVersion}
                Hardware Version: H03
                Coding: 0012345
                Workshop Code: WSC 12345
                
                Flash Counter: 2
                Programming Date: 2023-05-15
                
                Calibration Data:
                - Engine Type: CJSA
                - Market: ROW
                - Transmission: Automatic
            """.trimIndent()

            binding.flashProgress.isIndeterminate = false
            binding.flashStatusText.text = ""

            AlertDialog.Builder(this@FlashProgrammingActivity)
                .setTitle("ECU Information")
                .setMessage(info)
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun backupECU(ecu: ECUFlashInfo) {
        flashScope.launch {
            binding.flashProgress.progress = 0
            binding.flashStatusText.text = "Creating ECU backup..."

            // Simulate backup process
            for (i in 1..10) {
                delay(500)
                binding.flashProgress.progress = i * 10
                binding.flashStatusText.text = "Reading block $i of 10..."
            }

            binding.flashStatusText.text = "Backup completed!"

            AlertDialog.Builder(this@FlashProgrammingActivity)
                .setTitle("Backup Complete")
                .setMessage(
                    """
                    ECU backup saved successfully!
                    
                    File: ${ecu.partNumber}_backup_${System.currentTimeMillis()}.bin
                    Size: 2.4 MB
                    Location: /storage/emulated/0/SpaceTec/Backups/
                    """.trimIndent()
                )
                .setPositiveButton("OK", null)
                .show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        flashScope.cancel()
    }

    // Adapter for ECU list
    inner class ECUFlashAdapter(
        private val ecuList: List<ECUFlashInfo>,
        private val onItemClick: (ECUFlashInfo) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<ECUFlashAdapter.ViewHolder>() {

        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val nameText: android.widget.TextView = view.findViewById(android.R.id.text1)
            val infoText: android.widget.TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val ecu = ecuList[position]
            holder.nameText.text = ecu.name
            holder.infoText.text = "${ecu.partNumber} - ${ecu.currentVersion}"
            holder.itemView.setOnClickListener { onItemClick(ecu) }

            // Change background color if not flash capable
            if (!ecu.flashCapable) {
                holder.itemView.alpha = 0.5f
            }
        }

        override fun getItemCount() = ecuList.size
    }
}
