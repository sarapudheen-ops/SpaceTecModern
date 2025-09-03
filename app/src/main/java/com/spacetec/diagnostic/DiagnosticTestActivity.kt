package com.spacetec.diagnostic

import android.bluetooth.BluetoothDevice
import android.hardware.usb.UsbDevice
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.vci.JNI_Entry
import kotlinx.coroutines.*

class DiagnosticTestActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var infoText: TextView
    private lateinit var connectButton: Button
    private lateinit var disconnectButton: Button
    private lateinit var getInfoButton: Button
    private lateinit var checkConnectionButton: Button

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diagnostic_test)

        initViews()
        setupListeners()

        // Get the device from intent if available
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("bluetooth_device", BluetoothDevice::class.java)
                ?: intent.getParcelableExtra("usb_device", UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<BluetoothDevice>("bluetooth_device")
                ?: @Suppress("DEPRECATION")
                intent.getParcelableExtra<UsbDevice>("usb_device")
        }

        if (device != null) {
            appendStatus("Device found: ${getDeviceName(device)}")
            connectButton.isEnabled = true
        } else {
            appendStatus("No device provided. Using test mode.")
            connectButton.isEnabled = false
        }
    }

    private fun initViews() {
        statusText = findViewById(R.id.statusText)
        infoText = findViewById(R.id.infoText)
        connectButton = findViewById(R.id.connectButton)
        disconnectButton = findViewById(R.id.disconnectButton)
        getInfoButton = findViewById(R.id.getInfoButton)
        checkConnectionButton = findViewById(R.id.checkConnectionButton)

        // Initial button states
        disconnectButton.isEnabled = false
        getInfoButton.isEnabled = false
    }

    private fun setupListeners() {
        connectButton.setOnClickListener {
            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra("bluetooth_device", BluetoothDevice::class.java)
                    ?: intent.getParcelableExtra("usb_device", UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<BluetoothDevice>("bluetooth_device")
                    ?: @Suppress("DEPRECATION")
                    intent.getParcelableExtra<UsbDevice>("usb_device")
            }

            if (device != null) {
                connectToDevice(device)
            }
        }

        disconnectButton.setOnClickListener {
            disconnectDevice()
        }

        getInfoButton.setOnClickListener {
            getVCIInfo()
        }

        checkConnectionButton.setOnClickListener {
            checkConnection()
        }
    }

    private fun connectToDevice(device: Any) {
        scope.launch {
            appendStatus("Connecting to ${getDeviceName(device)}...")

            val result = withContext(Dispatchers.IO) {
                try {
                    JNI_Entry.JniConnect(device, true)
                } catch (e: Exception) {
                    appendStatus("Connection error: ${e.message}")
                    -1
                }
            }

            if (result == 0) {
                appendStatus("✓ Connected successfully!")
                connectButton.isEnabled = false
                disconnectButton.isEnabled = true
                getInfoButton.isEnabled = true

                // Check VCI type
                val vciType = withContext(Dispatchers.IO) {
                    JNI_Entry.JniGetVCIConnectedUsed()
                }
                appendStatus("VCI Type: $vciType")
            } else {
                appendStatus("✗ Connection failed with code: $result")
                showToast("Connection failed")
            }
        }
    }

    private fun disconnectDevice() {
        scope.launch {
            appendStatus("Disconnecting...")

            withContext(Dispatchers.IO) {
                try {
                    JNI_Entry.JniDisconnect()
                } catch (e: Exception) {
                    appendStatus("Disconnect error: ${e.message}")
                }
            }

            appendStatus("✓ Disconnected")
            connectButton.isEnabled = true
            disconnectButton.isEnabled = false
            getInfoButton.isEnabled = false
            infoText.text = ""
        }
    }

    private fun getVCIInfo() {
        scope.launch {
            appendStatus("Getting VCI information...")

            val info = withContext(Dispatchers.IO) {
                try {
                    buildString {
                        appendLine("=== VCI Information ===")
                        appendLine("Firmware ID: ${JNI_Entry.JniGetVCIInfoFirmwareID()}")
                        appendLine("Firmware Version: ${JNI_Entry.JniGetVCIInfoFirmwareVersion()}")
                        appendLine("OS Version: ${JNI_Entry.JniGetVCIOSVersion()}")
                        appendLine("PassThru Version: ${JNI_Entry.JniGetVCIInfoPassthruVersion()}")
                        appendLine("WiFi Zone Code: ${JNI_Entry.JniGetWifiZoneCode()}")
                    }
                } catch (e: Exception) {
                    "Error getting VCI info: ${e.message}"
                }
            }

            infoText.text = info
            appendStatus("✓ VCI info retrieved")
        }
    }

    private fun checkConnection() {
        scope.launch {
            val isConnected = withContext(Dispatchers.IO) {
                try {
                    JNI_Entry.JniIsJ2534Connected()
                } catch (e: Exception) {
                    appendStatus("Check connection error: ${e.message}")
                    0
                }
            }

            if (isConnected == 1) {
                appendStatus("✓ J2534 is connected")
                showToast("J2534 Connected")
            } else {
                appendStatus("✗ J2534 is not connected")
                showToast("J2534 Not Connected")
            }
        }
    }

    private fun getDeviceName(device: Any): String {
        return when (device) {
            is BluetoothDevice -> device.name ?: device.address
            is UsbDevice -> device.deviceName
            else -> "Unknown Device"
        }
    }

    private fun appendStatus(message: String) {
        runOnUiThread {
            val current = statusText.text.toString()
            statusText.text = if (current.isEmpty()) {
                message
            } else {
                "$current\n$message"
            }

            // Auto-scroll to bottom
            statusText.post {
                val scrollAmount = statusText.layout?.getLineTop(statusText.lineCount) ?: 0
                val scrollTarget = scrollAmount - statusText.height
                if (scrollTarget > 0) {
                    statusText.scrollTo(0, scrollTarget)
                }
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()

        // Ensure disconnection on destroy
        try {
            JNI_Entry.JniDisconnect()
        } catch (e: Exception) {
            // Ignore errors on cleanup
        }
    }
}
