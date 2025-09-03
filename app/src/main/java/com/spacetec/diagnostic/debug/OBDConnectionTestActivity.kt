package com.spacetec.diagnostic.debug

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.protocol.ProtocolType
import com.spacetec.diagnostic.vci.ELM327Adapter
import kotlinx.coroutines.launch

class OBDConnectionTestActivity : AppCompatActivity() {

    private lateinit var statusTextView: TextView
    private lateinit var logTextView: TextView
    private lateinit var deviceSpinner: Spinner
    private lateinit var protocolSpinner: Spinner
    private lateinit var connectButton: Button
    private lateinit var testCommandsButton: Button
    private lateinit var progressBar: ProgressBar

    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private val pairedDevices = mutableListOf<BluetoothDevice>()
    private var elm327Adapter: ELM327Adapter? = null

    private val logBuilder = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obd_connection_test)

        setupViews()
        checkPermissions()
        loadPairedDevices()
        setupSpinners()
    }

    private fun setupViews() {
        statusTextView = findViewById(R.id.tvConnectionStatus)
        logTextView = findViewById(R.id.tvConnectionLog)
        deviceSpinner = findViewById(R.id.spinnerDevices)
        protocolSpinner = findViewById(R.id.spinnerProtocol)
        connectButton = findViewById(R.id.btnConnect)
        testCommandsButton = findViewById(R.id.btnTestCommands)
        progressBar = findViewById(R.id.progressBar)

        connectButton.setOnClickListener { connectToDevice() }
        testCommandsButton.setOnClickListener { runTestCommands() }
        testCommandsButton.isEnabled = false
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val permissions = arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )

            if (permissions.any { ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
                ActivityCompat.requestPermissions(this, permissions, 1)
            }
        }
    }

    private fun loadPairedDevices() {
        try {
            pairedDevices.clear()
            bluetoothAdapter?.bondedDevices?.forEach { device ->
                pairedDevices.add(device)
            }
            log("Found ${pairedDevices.size} paired devices")
        } catch (e: SecurityException) {
            log("Permission denied: ${e.message}")
        }
    }

    private fun setupSpinners() {
        // Device spinner
        val deviceNames = pairedDevices.map { "${it.name} (${it.address})" }
        val deviceAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, deviceNames)
        deviceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        deviceSpinner.adapter = deviceAdapter

        // Protocol spinner
        val protocols = listOf(
            "AUTO",
            "ISO 9141-2",
            "ISO 14230-4 (KWP 5BAUD)",
            "ISO 14230-4 (KWP FAST)",
            "ISO 15765-4 (CAN)",
            "SAE J1850 PWM",
            "SAE J1850 VPW"
        )
        val protocolAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, protocols)
        protocolAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        protocolSpinner.adapter = protocolAdapter
    }

    private fun connectToDevice() {
        val selectedIndex = deviceSpinner.selectedItemPosition
        if (selectedIndex < 0 || selectedIndex >= pairedDevices.size) {
            showStatus("No device selected")
            return
        }

        val device = pairedDevices[selectedIndex]
        val protocol = when (protocolSpinner.selectedItemPosition) {
            1 -> ProtocolType.ISO9141
            2 -> ProtocolType.ISO14230
            3 -> ProtocolType.ISO14230
            4 -> ProtocolType.ISO15765
            5 -> ProtocolType.J1850PWM
            6 -> ProtocolType.J1850VPW
            else -> ProtocolType.AUTO
        }

        lifecycleScope.launch {
            showProgress(true)
            showStatus("Connecting to ${device.name}...")
            log("\n=== Starting connection to ${device.name} (${device.address}) ===")
            log("Selected protocol: $protocol")

            elm327Adapter = ELM327Adapter()

            try {
                val connected = elm327Adapter?.connect(device, protocol) ?: false

                if (connected) {
                    showStatus("Connected to ${device.name}")
                    log("✓ Connection successful!")
                    testCommandsButton.isEnabled = true

                    // Get adapter info
                    val adapterInfo = elm327Adapter?.getAdapterInfo()
                    log("Adapter: ${adapterInfo?.name} ${adapterInfo?.firmwareVersion}")
                } else {
                    showStatus("Connection failed")
                    log("✗ Connection failed")
                    testCommandsButton.isEnabled = false
                }
            } catch (e: Exception) {
                showStatus("Error: ${e.message}")
                log("✗ Exception: ${e.message}")
                e.printStackTrace()
                testCommandsButton.isEnabled = false
            } finally {
                showProgress(false)
            }
        }
    }

    private fun runTestCommands() {
        lifecycleScope.launch {
            showProgress(true)
            log("\n=== Running test commands ===")

            try {
                // Test 1: Get supported PIDs
                log("\n1. Getting supported PIDs (0100)...")
                val pids = elm327Adapter?.sendCommand("0100")
                log("Response: $pids")

                // Test 2: Get VIN
                log("\n2. Getting VIN (0902)...")
                val vin = elm327Adapter?.sendCommand("0902")
                log("Response: $vin")

                // Test 3: Get current DTCs
                log("\n3. Getting current DTCs (03)...")
                val dtcs = elm327Adapter?.sendCommand("03")
                log("Response: $dtcs")

                // Test 4: Get engine RPM
                log("\n4. Getting engine RPM (010C)...")
                val rpm = elm327Adapter?.sendCommand("010C")
                log("Response: $rpm")

                // Test 5: Get vehicle speed
                log("\n5. Getting vehicle speed (010D)...")
                val speed = elm327Adapter?.sendCommand("010D")
                log("Response: $speed")

                // Test 6: Get coolant temperature
                log("\n6. Getting coolant temperature (0105)...")
                val temp = elm327Adapter?.sendCommand("0105")
                log("Response: $temp")

                // Test 7: Protocol detection
                log("\n7. Getting current protocol (ATDP)...")
                val protocol = elm327Adapter?.sendCommand("ATDP")
                log("Response: $protocol")

                log("\n=== Test commands completed ===")
                showStatus("Tests completed - check log")
            } catch (e: Exception) {
                log("\n✗ Error during tests: ${e.message}")
                showStatus("Test error: ${e.message}")
            } finally {
                showProgress(false)
            }
        }
    }

    private fun log(message: String) {
        logBuilder.appendLine(message)
        runOnUiThread {
            logTextView.text = logBuilder.toString()
            // Auto-scroll to bottom
            val scrollView = logTextView.parent as? ScrollView
            scrollView?.post {
                scrollView.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun showStatus(status: String) {
        runOnUiThread {
            statusTextView.text = status
        }
    }

    private fun showProgress(show: Boolean) {
        runOnUiThread {
            progressBar.visibility = if (show) View.VISIBLE else View.GONE
            connectButton.isEnabled = !show
            testCommandsButton.isEnabled = !show && elm327Adapter?.isConnected() == true
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch {
            elm327Adapter?.disconnect()
        }
    }
}
