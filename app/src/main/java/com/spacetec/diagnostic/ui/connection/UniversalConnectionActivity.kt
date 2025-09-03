package com.spacetec.diagnostic.ui.connection

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.bluetooth.UniversalBluetoothManager
import com.spacetec.diagnostic.bluetooth.UniversalBluetoothManager.*

class UniversalConnectionActivity : AppCompatActivity(), ConnectionListener {
    
    private lateinit var bluetoothManager: UniversalBluetoothManager
    private lateinit var deviceAdapter: UniversalDeviceAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var scanButton: Button
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    
    private val discoveredDevices = mutableListOf<DiscoveredDevice>()
    
    private val enableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            checkPermissionsAndStart()
        } else {
            showError("Bluetooth is required for scanner connection")
        }
    }
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            startScanning()
        } else {
            showError("Bluetooth permissions are required")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_universal_connection)
        
        initViews()
        setupRecyclerView()
        
        bluetoothManager = UniversalBluetoothManager(this)
        bluetoothManager.setConnectionListener(this)
        
        checkBluetoothSupport()
    }
    
    private fun initViews() {
        recyclerView = findViewById(R.id.devicesRecyclerView)
        scanButton = findViewById(R.id.scanButton)
        statusText = findViewById(R.id.statusText)
        progressBar = findViewById(R.id.progressBar)
        
        scanButton.setOnClickListener {
            if (bluetoothManager.isConnected()) {
                bluetoothManager.disconnect()
            } else {
                checkPermissionsAndStart()
            }
        }
        
        findViewById<Button>(R.id.refreshButton).setOnClickListener {
            refreshDevices()
        }
    }
    
    private fun setupRecyclerView() {
        deviceAdapter = UniversalDeviceAdapter(discoveredDevices) { device ->
            connectToDevice(device)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = deviceAdapter
    }
    
    private fun checkBluetoothSupport() {
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter == null) {
            showError("Bluetooth not supported on this device")
            return
        }
        
        if (!bluetoothAdapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            enableBluetoothLauncher.launch(enableBtIntent)
        } else {
            checkPermissionsAndStart()
        }
    }
    
    private fun checkPermissionsAndStart() {
        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        
        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
        
        if (missingPermissions.isNotEmpty()) {
            permissionLauncher.launch(missingPermissions)
        } else {
            startScanning()
        }
    }
    
    private fun startScanning() {
        discoveredDevices.clear()
        deviceAdapter.notifyDataSetChanged()
        
        showProgress("Scanning for diagnostic scanners...")
        scanButton.text = "Stop Scan"
        
        bluetoothManager.startDiscovery()
        
        // Auto-stop scan after 30 seconds
        scanButton.postDelayed({
            if (!bluetoothManager.isConnected()) {
                stopScanning()
            }
        }, 30000)
    }
    
    private fun stopScanning() {
        bluetoothManager.stopDiscovery()
        hideProgress()
        scanButton.text = "Scan for Devices"
        updateStatus("Scan completed. Found ${discoveredDevices.size} compatible devices.")
    }
    
    private fun refreshDevices() {
        if (!bluetoothManager.isConnected()) {
            startScanning()
        }
    }
    
    private fun connectToDevice(device: DiscoveredDevice) {
        showProgress("Connecting to ${device.device.name}...")
        
        Thread {
            val success = bluetoothManager.connectToDevice(device)
            runOnUiThread {
                if (!success) {
                    hideProgress()
                    showError("Failed to connect to ${device.device.name}")
                }
            }
        }.start()
    }
    
    // ConnectionListener implementation
    override fun onDeviceDiscovered(device: DiscoveredDevice) {
        runOnUiThread {
            if (!discoveredDevices.any { it.device.address == device.device.address }) {
                discoveredDevices.add(device)
                deviceAdapter.notifyItemInserted(discoveredDevices.size - 1)
                updateStatus("Found: ${device.device.name} (${device.deviceType})")
            }
        }
    }
    
    override fun onConnected(device: DiscoveredDevice, connectionType: ConnectionType) {
        runOnUiThread {
            hideProgress()
            scanButton.text = "Disconnect"
            updateStatus("Connected to ${device.device.name} via ${connectionType.name}")
            
            // Save connection for app use
            saveConnectedDevice(device, connectionType)
            
            // Return to main activity or show success
            setResult(RESULT_OK)
            finish()
        }
    }
    
    override fun onDisconnected() {
        runOnUiThread {
            hideProgress()
            scanButton.text = "Scan for Devices"
            updateStatus("Disconnected from scanner")
        }
    }
    
    override fun onDataReceived(data: ByteArray) {
        // Handle incoming data if needed during connection
        val dataString = String(data).trim()
        runOnUiThread {
            updateStatus("Received: $dataString")
        }
    }
    
    override fun onError(error: String) {
        runOnUiThread {
            hideProgress()
            showError(error)
        }
    }
    
    private fun saveConnectedDevice(device: DiscoveredDevice, connectionType: ConnectionType) {
        val prefs = getSharedPreferences("scanner_connection", MODE_PRIVATE)
        prefs.edit().apply {
            putString("device_name", device.device.name)
            putString("device_address", device.device.address)
            putString("device_type", device.deviceType)
            putString("connection_type", connectionType.name)
            putStringSet("supported_protocols", device.supportedProtocols.toSet())
            apply()
        }
    }
    
    private fun showProgress(message: String) {
        progressBar.visibility = View.VISIBLE
        updateStatus(message)
    }
    
    private fun hideProgress() {
        progressBar.visibility = View.GONE
    }
    
    private fun updateStatus(message: String) {
        statusText.text = message
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        updateStatus("Error: $message")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        bluetoothManager.stopDiscovery()
        if (bluetoothManager.isConnected()) {
            bluetoothManager.disconnect()
        }
    }
}

// Device Adapter
class UniversalDeviceAdapter(
    private val devices: List<DiscoveredDevice>,
    private val onDeviceClick: (DiscoveredDevice) -> Unit
) : RecyclerView.Adapter<UniversalDeviceAdapter.DeviceViewHolder>() {
    
    class DeviceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val deviceName: TextView = view.findViewById(R.id.deviceName)
        val deviceType: TextView = view.findViewById(R.id.deviceType)
        val deviceAddress: TextView = view.findViewById(R.id.deviceAddress)
        val signalStrength: TextView = view.findViewById(R.id.signalStrength)
        val supportedProtocols: TextView = view.findViewById(R.id.supportedProtocols)
        val connectButton: Button = view.findViewById(R.id.connectButton)
    }
    
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): DeviceViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_universal_device, parent, false)
        return DeviceViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = devices[position]
        
        holder.deviceName.text = device.device.name ?: "Unknown Device"
        holder.deviceType.text = device.deviceType.uppercase()
        holder.deviceAddress.text = device.device.address
        
        if (device.rssi != 0) {
            holder.signalStrength.text = "${device.rssi} dBm"
            holder.signalStrength.visibility = View.VISIBLE
        } else {
            holder.signalStrength.visibility = View.GONE
        }
        
        holder.supportedProtocols.text = "Protocols: ${device.supportedProtocols.joinToString(", ")}"
        
        holder.connectButton.setOnClickListener {
            onDeviceClick(device)
        }
        
        // Color code by device type
        val backgroundColor = when (device.deviceType) {
            "autel" -> android.graphics.Color.parseColor("#E3F2FD")
            "launch" -> android.graphics.Color.parseColor("#F3E5F5")
            "bosch" -> android.graphics.Color.parseColor("#E8F5E8")
            "snapon" -> android.graphics.Color.parseColor("#FFF3E0")
            "elm327" -> android.graphics.Color.parseColor("#F5F5F5")
            else -> android.graphics.Color.parseColor("#FAFAFA")
        }
        holder.itemView.setBackgroundColor(backgroundColor)
    }
    
    override fun getItemCount() = devices.size
}
