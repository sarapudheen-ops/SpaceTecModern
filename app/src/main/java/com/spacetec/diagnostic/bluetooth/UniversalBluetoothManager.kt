package com.spacetec.diagnostic.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Universal Bluetooth Manager for all OBD2/Diagnostic scanners
 * Supports: Autel, Launch, Bosch, Snap-on, Generic ELM327, etc.
 */
class UniversalBluetoothManager(private val context: Context) {
    
    companion object {
        private const val TAG = "UniversalBluetooth"
        
        // Standard UUIDs
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
        val OBD_SERVICE_UUID: UUID = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
        val OBD_CHAR_UUID: UUID = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
        
        // Device patterns for all major brands
        val DEVICE_PATTERNS = mapOf(
            "autel" to listOf("autel", "vci", "maxisys", "maxi", "cfj", "ms906", "ms908", "ms919", "mk808"),
            "launch" to listOf("launch", "x431", "creader", "crp", "dbscar"),
            "bosch" to listOf("bosch", "kts", "dcm", "esi"),
            "snapon" to listOf("snap", "modis", "solus", "ethos", "zeus"),
            "elm327" to listOf("elm327", "obd", "obdii", "bluetooth", "mini", "super"),
            "foxwell" to listOf("foxwell", "nt", "gt80", "i70"),
            "ancel" to listOf("ancel", "ad", "fx", "bd"),
            "innova" to listOf("innova", "carscan", "fixassist"),
            "bluedriver" to listOf("bluedriver", "lemur"),
            "torque" to listOf("torque", "obd2", "bluetooth"),
            "generic" to listOf("obd", "scan", "diag", "auto", "car", "vehicle")
        )
    }

    private val bluetoothManager: BluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val bluetoothLeScanner: BluetoothLeScanner? = bluetoothAdapter?.bluetoothLeScanner
    
    private var classicSocket: BluetoothSocket? = null
    private var bleGatt: BluetoothGatt? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private var isConnected = false
    private var connectionType = ConnectionType.NONE
    
    private val discoveredDevices = ConcurrentHashMap<String, DiscoveredDevice>()
    private var connectionListener: ConnectionListener? = null
    private var scanCallback: BleScanCallback? = null
    
    enum class ConnectionType { NONE, CLASSIC, BLE }
    
    data class DiscoveredDevice(
        val device: BluetoothDevice,
        val deviceType: String,
        val rssi: Int = 0,
        val isConnectable: Boolean = true,
        val supportedProtocols: List<String> = emptyList()
    )
    
    interface ConnectionListener {
        fun onDeviceDiscovered(device: DiscoveredDevice)
        fun onConnected(device: DiscoveredDevice, connectionType: ConnectionType)
        fun onDisconnected()
        fun onDataReceived(data: ByteArray)
        fun onError(error: String)
    }

    fun setConnectionListener(listener: ConnectionListener) {
        this.connectionListener = listener
    }

    /**
     * Check required permissions for Android version
     */
    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Start comprehensive device discovery (Classic + BLE)
     */
    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (!hasRequiredPermissions()) {
            connectionListener?.onError("Missing Bluetooth permissions")
            return
        }

        discoveredDevices.clear()
        
        // Scan paired devices first
        scanPairedDevices()
        
        // Start Classic Bluetooth discovery
        startClassicDiscovery()
        
        // Start BLE discovery
        startBleDiscovery()
    }

    @SuppressLint("MissingPermission")
    private fun scanPairedDevices() {
        bluetoothAdapter?.bondedDevices?.forEach { device ->
            val deviceType = identifyDeviceType(device.name ?: "")
            if (deviceType != "unknown") {
                val discoveredDevice = DiscoveredDevice(
                    device = device,
                    deviceType = deviceType,
                    isConnectable = true,
                    supportedProtocols = getSupportedProtocols(deviceType)
                )
                discoveredDevices[device.address] = discoveredDevice
                connectionListener?.onDeviceDiscovered(discoveredDevice)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startClassicDiscovery() {
        if (bluetoothAdapter?.isDiscovering == true) {
            bluetoothAdapter.cancelDiscovery()
        }
        bluetoothAdapter?.startDiscovery()
    }

    private fun startBleDiscovery() {
        scanCallback = BleScanCallback()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        
        bluetoothLeScanner?.startScan(null, settings, scanCallback)
        
        // Stop BLE scan after 30 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            stopBleDiscovery()
        }, 30000)
    }

    private fun stopBleDiscovery() {
        scanCallback?.let { bluetoothLeScanner?.stopScan(it) }
    }

    /**
     * Identify device type from name patterns
     */
    private fun identifyDeviceType(deviceName: String): String {
        val name = deviceName.lowercase()
        
        DEVICE_PATTERNS.forEach { (type, patterns) ->
            if (patterns.any { pattern -> name.contains(pattern) }) {
                return type
            }
        }
        
        // Check for generic OBD patterns
        if (name.matches(Regex(".*obd.*|.*elm.*|.*scan.*|.*diag.*"))) {
            return "generic"
        }
        
        return "unknown"
    }

    /**
     * Get supported protocols for device type
     */
    private fun getSupportedProtocols(deviceType: String): List<String> {
        return when (deviceType) {
            "autel" -> listOf("OBD2", "J2534", "DoIP", "CAN", "KWP2000", "ISO9141")
            "launch" -> listOf("OBD2", "CAN", "KWP2000", "ISO9141", "J1850")
            "bosch" -> listOf("OBD2", "DoIP", "CAN", "KWP2000", "UDS")
            "snapon" -> listOf("OBD2", "J2534", "CAN", "KWP2000", "ISO9141")
            "elm327" -> listOf("OBD2", "CAN", "ISO9141", "KWP2000", "J1850")
            else -> listOf("OBD2")
        }
    }

    /**
     * Connect to device with automatic protocol detection
     */
    @SuppressLint("MissingPermission")
    fun connectToDevice(discoveredDevice: DiscoveredDevice): Boolean {
        disconnect() // Ensure clean state
        
        return when {
            // Try BLE first for modern devices
            discoveredDevice.deviceType in listOf("autel", "launch", "bosch") -> {
                connectBle(discoveredDevice) || connectClassic(discoveredDevice)
            }
            // Classic for ELM327 and older devices
            else -> {
                connectClassic(discoveredDevice) || connectBle(discoveredDevice)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectClassic(discoveredDevice: DiscoveredDevice): Boolean {
        try {
            classicSocket = discoveredDevice.device.createRfcommSocketToServiceRecord(SPP_UUID)
            classicSocket?.connect()
            
            inputStream = classicSocket?.inputStream
            outputStream = classicSocket?.outputStream
            
            isConnected = true
            connectionType = ConnectionType.CLASSIC
            
            startDataListening()
            initializeDevice(discoveredDevice.deviceType)
            
            connectionListener?.onConnected(discoveredDevice, ConnectionType.CLASSIC)
            Log.i(TAG, "Classic connection successful: ${discoveredDevice.device.name}")
            return true
            
        } catch (e: IOException) {
            Log.w(TAG, "Classic connection failed: ${e.message}")
            
            // Try reflection method for stubborn devices
            return tryReflectionConnection(discoveredDevice)
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryReflectionConnection(discoveredDevice: DiscoveredDevice): Boolean {
        try {
            val method = discoveredDevice.device.javaClass.getMethod("createRfcommSocket", Int::class.java)
            classicSocket = method.invoke(discoveredDevice.device, 1) as BluetoothSocket
            classicSocket?.connect()
            
            inputStream = classicSocket?.inputStream
            outputStream = classicSocket?.outputStream
            
            isConnected = true
            connectionType = ConnectionType.CLASSIC
            
            startDataListening()
            initializeDevice(discoveredDevice.deviceType)
            
            connectionListener?.onConnected(discoveredDevice, ConnectionType.CLASSIC)
            Log.i(TAG, "Reflection connection successful: ${discoveredDevice.device.name}")
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "Reflection connection failed: ${e.message}")
            return false
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectBle(discoveredDevice: DiscoveredDevice): Boolean {
        bleGatt = discoveredDevice.device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        Log.i(TAG, "BLE connected, discovering services...")
                        gatt?.discoverServices()
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        Log.i(TAG, "BLE disconnected")
                        isConnected = false
                        connectionListener?.onDisconnected()
                    }
                }
            }
            
            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    isConnected = true
                    connectionType = ConnectionType.BLE
                    connectionListener?.onConnected(discoveredDevice, ConnectionType.BLE)
                    Log.i(TAG, "BLE services discovered")
                }
            }
            
            override fun onCharacteristicChanged(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?) {
                characteristic?.value?.let { data ->
                    connectionListener?.onDataReceived(data)
                }
            }
        })
        
        return bleGatt != null
    }

    /**
     * Initialize device with appropriate commands
     */
    private fun initializeDevice(deviceType: String) {
        when (deviceType) {
            "autel" -> initializeAutel()
            "launch" -> initializeLaunch()
            "elm327", "generic" -> initializeElm327()
            else -> initializeGeneric()
        }
    }

    private fun initializeAutel() {
        val commands = listOf("ATZ", "ATE0", "ATL0", "ATH1", "ATSP0", "0100")
        sendInitCommands(commands)
    }

    private fun initializeLaunch() {
        val commands = listOf("ATZ", "ATE0", "ATL0", "ATSP0", "0100")
        sendInitCommands(commands)
    }

    private fun initializeElm327() {
        val commands = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP0", "0100")
        sendInitCommands(commands)
    }

    private fun initializeGeneric() {
        val commands = listOf("ATZ", "ATE0", "0100")
        sendInitCommands(commands)
    }

    private fun sendInitCommands(commands: List<String>) {
        Thread {
            commands.forEach { command ->
                sendCommand(command)
                Thread.sleep(100)
            }
        }.start()
    }

    /**
     * Send command to connected device
     */
    fun sendCommand(command: String): Boolean {
        if (!isConnected) return false
        
        return when (connectionType) {
            ConnectionType.CLASSIC -> sendClassicCommand(command)
            ConnectionType.BLE -> sendBleCommand(command)
            ConnectionType.NONE -> false
        }
    }

    private fun sendClassicCommand(command: String): Boolean {
        return try {
            val data = "$command\r".toByteArray()
            outputStream?.write(data)
            outputStream?.flush()
            true
        } catch (e: IOException) {
            Log.e(TAG, "Failed to send classic command: ${e.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendBleCommand(command: String): Boolean {
        val service = bleGatt?.getService(OBD_SERVICE_UUID)
        val characteristic = service?.getCharacteristic(OBD_CHAR_UUID)
        
        return if (characteristic != null) {
            characteristic.value = command.toByteArray()
            bleGatt?.writeCharacteristic(characteristic) ?: false
        } else {
            false
        }
    }

    private fun startDataListening() {
        if (connectionType == ConnectionType.CLASSIC) {
            Thread {
                val buffer = ByteArray(1024)
                while (isConnected && inputStream != null) {
                    try {
                        val bytesRead = inputStream?.read(buffer) ?: 0
                        if (bytesRead > 0) {
                            val data = buffer.copyOf(bytesRead)
                            Handler(Looper.getMainLooper()).post {
                                connectionListener?.onDataReceived(data)
                            }
                        }
                    } catch (e: IOException) {
                        Log.e(TAG, "Data reading failed: ${e.message}")
                        break
                    }
                }
            }.start()
        }
    }

    /**
     * Disconnect from current device
     */
    @SuppressLint("MissingPermission")
    fun disconnect() {
        isConnected = false
        
        try {
            inputStream?.close()
            outputStream?.close()
            classicSocket?.close()
            bleGatt?.disconnect()
            bleGatt?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error during disconnect: ${e.message}")
        }
        
        inputStream = null
        outputStream = null
        classicSocket = null
        bleGatt = null
        connectionType = ConnectionType.NONE
        
        connectionListener?.onDisconnected()
    }

    fun stopDiscovery() {
        bluetoothAdapter?.cancelDiscovery()
        stopBleDiscovery()
    }

    fun getDiscoveredDevices(): List<DiscoveredDevice> {
        return discoveredDevices.values.toList()
    }

    fun isConnected(): Boolean = isConnected
    fun getConnectionType(): ConnectionType = connectionType

    private inner class BleScanCallback : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.let { scanResult ->
                val device = scanResult.device
                val deviceName = device.name ?: return
                val deviceType = identifyDeviceType(deviceName)
                
                if (deviceType != "unknown") {
                    val discoveredDevice = DiscoveredDevice(
                        device = device,
                        deviceType = deviceType,
                        rssi = scanResult.rssi,
                        isConnectable = scanResult.isConnectable,
                        supportedProtocols = getSupportedProtocols(deviceType)
                    )
                    
                    discoveredDevices[device.address] = discoveredDevice
                    connectionListener?.onDeviceDiscovered(discoveredDevice)
                }
            }
        }
    }
}
