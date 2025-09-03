package com.spacetec.diagnostic.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityConnectionBinding
import com.spacetec.diagnostic.services.AutelBluetoothService
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
class ConnectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConnectionBinding
    private lateinit var vciManager: VCIManager
    private lateinit var deviceAdapter: DeviceAdapter
    private lateinit var autelBluetoothService: AutelBluetoothService
    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private val bluetoothLeScanner by lazy { bluetoothAdapter?.bluetoothLeScanner }
    private val devices = mutableListOf<DeviceInfo>()
    private var useAutelService = false

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.BLUETOOTH_SCAN] == true) {
            startBluetoothScan()
        } else {
            Toast.makeText(this, "Bluetooth permissions are required", Toast.LENGTH_LONG).show()
        }
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    Toast.makeText(context, "USB device attached. Connecting...", Toast.LENGTH_SHORT).show()
                    checkForAutoConnectUsbDevice()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    Toast.makeText(context, "USB device detached", Toast.LENGTH_SHORT).show()
                    lifecycleScope.launch {
                        vciManager.disconnect()
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConnectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        vciManager = VCIManager(this)

        autelBluetoothService = AutelBluetoothService(this)
        setupAutelServiceListener()

        setupUI()
        registerReceivers()
        checkForAutoConnectUsbDevice()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(usbReceiver)
        stopBluetoothScan()
        autelBluetoothService.cleanup()
    }

    private fun setupAutelServiceListener() {
        autelBluetoothService.setConnectionListener(object : AutelBluetoothService.ConnectionListener {
            override fun onConnected(device: BluetoothDevice) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.textViewStatus.text = "Connected to ${device.name}"
                    Toast.makeText(this@ConnectionActivity, "Connected to Autel device", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            override fun onDisconnected() {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.textViewStatus.text = "Disconnected"
                }
            }

            override fun onDeviceFound(device: BluetoothDevice) {
                runOnUiThread {
                    if (!devices.any { it is DeviceInfo.Bluetooth && it.device.address == device.address }) {
                        devices.add(DeviceInfo.Bluetooth(device))
                        deviceAdapter.submitList(devices.toList())
                    }
                }
            }

            override fun onDataReceived(data: ByteArray) {
                runOnUiThread {
                    Toast.makeText(this@ConnectionActivity, "Received ${data.size} bytes", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onError(error: String) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@ConnectionActivity, "Autel Error: $error", Toast.LENGTH_LONG).show()
                }
            }
        })
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressed() }

        deviceAdapter = DeviceAdapter { deviceInfo ->
            when (deviceInfo) {
                is DeviceInfo.Bluetooth -> connectToDevice(deviceInfo.device)
                is DeviceInfo.Usb -> connectToDevice(deviceInfo.device) // Allow manual click
            }
        }

        binding.recyclerViewDevices.apply {
            layoutManager = LinearLayoutManager(this@ConnectionActivity)
            adapter = deviceAdapter
        }
    }

    private fun checkForAutoConnectUsbDevice() {
        val usbDevices = vciManager.scanForUsbDevices()
        val officialVci = usbDevices.find { it.vendorId == 0xa5a5 && it.productId == 0x2543 }
        if (officialVci != null) {
            Toast.makeText(this, "Official VCI found. Connecting...", Toast.LENGTH_SHORT).show()
            connectToDevice(officialVci)
        } else {
            checkAndRequestBluetoothPermissions()
        }
    }

    private fun checkAndRequestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        } else {
            startBluetoothScan()
        }
    }

    private fun startBluetoothScan() {
        if (bluetoothAdapter?.isEnabled != true) {
            Toast.makeText(this, "Please enable Bluetooth", Toast.LENGTH_SHORT).show()
            binding.progressBar.visibility = View.GONE
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        devices.clear()
        deviceAdapter.notifyDataSetChanged()

        if (useAutelService) {
            binding.textViewStatus.text = "Scanning for Autel devices (SPP)..."
            autelBluetoothService.startDiscovery()
        } else {
            binding.textViewStatus.text = "Scanning for Bluetooth LE devices..."
            bluetoothLeScanner?.startScan(leScanCallback)
        }
    }

    private fun stopBluetoothScan() {
        bluetoothLeScanner?.stopScan(leScanCallback)
        binding.progressBar.visibility = View.GONE
    }

    private val leScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            val device = result.device
            if (device.name != null &&
                !devices.any { it is DeviceInfo.Bluetooth && it.device.address == device.address }
            ) {
                devices.add(DeviceInfo.Bluetooth(device))
                deviceAdapter.submitList(devices.toList())
            }
        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Toast.makeText(this@ConnectionActivity, "Scan failed: $errorCode", Toast.LENGTH_SHORT).show()
            binding.progressBar.visibility = View.GONE
        }
    }

    private fun connectToDevice(device: Any) {
        lifecycleScope.launch {
            stopBluetoothScan()
            when (device) {
                is UsbDevice -> {
                    val success = vciManager.connect(device)
                    if (success) {
                        Toast.makeText(this@ConnectionActivity, "Connected to VCI", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this@ConnectionActivity, "Failed to connect", Toast.LENGTH_SHORT).show()
                    }
                }
                is BluetoothDevice -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.textViewStatus.text = "Connecting to ${device.name}..."

                    val success = vciManager.universalConnect(
                        device,
                        com.spacetec.diagnostic.protocol.ProtocolType.AUTO
                    )

                    if (success) {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this@ConnectionActivity, "Connected to ${device.name}", Toast.LENGTH_SHORT).show()
                        binding.textViewStatus.text = "Connected: ${device.name}"

                        val prefs = getSharedPreferences("spacetec_prefs", Context.MODE_PRIVATE)
                        prefs.edit().putString("last_connected_device", device.address).apply()

                        setResult(RESULT_OK)
                        finish()
                    } else {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this@ConnectionActivity, "Failed to connect", Toast.LENGTH_LONG).show()
                        binding.textViewStatus.text = "Connection failed"
                    }
                }
                else -> {
                    Toast.makeText(this@ConnectionActivity, "Unknown device type", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun registerReceivers() {
        IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }.also { filter ->
            registerReceiver(usbReceiver, filter)
        }
    }
}
