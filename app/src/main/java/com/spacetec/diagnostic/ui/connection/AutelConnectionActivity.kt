package com.spacetec.diagnostic.ui.connection

import android.bluetooth.BluetoothDevice
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.bluetooth.BluetoothManager
import com.spacetec.diagnostic.databinding.ActivityAutelConnectionBinding
import com.spacetec.diagnostic.vci.AutelAdapter
import kotlinx.coroutines.launch

class AutelConnectionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAutelConnectionBinding
    private lateinit var bluetoothManager: BluetoothManager
    private var autelAdapter: AutelAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAutelConnectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bluetoothManager = BluetoothManager(this)

        setupUI()
        checkBluetoothAndPermissions()
    }

    private fun setupUI() {
        binding.btnScan.setOnClickListener {
            scanForDevices()
        }

        binding.btnConnect.setOnClickListener {
            val selectedDevice = binding.spinnerDevices.selectedItem as? BluetoothDevice
            selectedDevice?.let { device ->
                connectToDevice(device)
            } ?: run {
                showMessage("Please select a device first")
            }
        }

        binding.btnReadDtcs.setOnClickListener {
            readDTCs()
        }

        binding.btnClearDtcs.setOnClickListener {
            clearDTCs()
        }

        // Initially disable buttons until connected
        updateUIState(false)
    }

    private fun checkBluetoothAndPermissions() {
        if (!bluetoothManager.isBluetoothSupported()) {
            showMessage("Bluetooth is not supported on this device")
            finish()
            return
        }

        if (!bluetoothManager.isBluetoothEnabled()) {
            bluetoothManager.requestEnableBluetooth(this)
        }

        bluetoothManager.checkAndRequestPermissions(this) {
            // Permissions granted, enable scan button
            binding.btnScan.isEnabled = true
        }
    }

    private fun scanForDevices() {
        val autelDevices = bluetoothManager.getAutelDevices()

        if (autelDevices.isNotEmpty()) {
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                autelDevices.map { "${it.name} (${it.address})" }
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }

            binding.spinnerDevices.adapter = adapter
            binding.btnConnect.isEnabled = true

            // If only one device, auto-select it
            if (autelDevices.size == 1) {
                binding.spinnerDevices.setSelection(0)
            }

            showMessage("Found ${autelDevices.size} Autel device(s)")
        } else {
            showMessage("No Autel devices found. Please pair your device first.")
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.btnConnect.isEnabled = false

            try {
                autelAdapter = AutelAdapter(device)
                val connected = autelAdapter?.connect() == true

                if (connected) {
                    showMessage("Connected to ${device.name}")
                    updateUIState(true)
                } else {
                    showMessage("Failed to connect to ${device.name}")
                    updateUIState(false)
                }
            } catch (e: Exception) {
                showMessage("Connection error: ${e.message}")
                e.printStackTrace()
                updateUIState(false)
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnConnect.isEnabled = true
            }
        }
    }

    private fun readDTCs() {
        lifecycleScope.launch {
            try {
                binding.progressBar.visibility = View.VISIBLE
                binding.btnReadDtcs.isEnabled = false

                val dtcs = autelAdapter?.readDTCs() ?: emptyList()
                if (dtcs.isNotEmpty()) {
                    binding.tvStatus.text = "DTCs:\n${dtcs.joinToString("\n")}"
                    showMessage("Found ${dtcs.size} DTC(s)")
                } else {
                    binding.tvStatus.text = "No DTCs found"
                    showMessage("No DTCs found")
                }
            } catch (e: Exception) {
                showMessage("Error reading DTCs: ${e.message}")
                e.printStackTrace()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnReadDtcs.isEnabled = true
            }
        }
    }

    private fun clearDTCs() {
        lifecycleScope.launch {
            try {
                binding.progressBar.visibility = View.VISIBLE
                binding.btnClearDtcs.isEnabled = false

                val success = autelAdapter?.clearDTCs() == true
                if (success) {
                    showMessage("DTCs cleared successfully")
                    binding.tvStatus.text = "DTCs cleared"
                } else {
                    showMessage("Failed to clear DTCs")
                }
            } catch (e: Exception) {
                showMessage("Error clearing DTCs: ${e.message}")
                e.printStackTrace()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnClearDtcs.isEnabled = true
            }
        }
    }

    private fun updateUIState(connected: Boolean) {
        binding.btnReadDtcs.isEnabled = connected
        binding.btnClearDtcs.isEnabled = connected
    }

    private fun showMessage(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch {
            autelAdapter?.disconnect()
        }
    }
}
