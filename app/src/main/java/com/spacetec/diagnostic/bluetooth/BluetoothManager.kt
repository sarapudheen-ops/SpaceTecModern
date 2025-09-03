package com.spacetec.diagnostic.bluetooth

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Helper class for managing Bluetooth operations
 */
class BluetoothManager(private val context: Context) {
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bluetoothManager?.adapter
    }

    private var onDeviceSelected: ((BluetoothDevice) -> Unit)? = null

    /**
     * Check if Bluetooth is supported on this device
     */
    fun isBluetoothSupported(): Boolean {
        return bluetoothAdapter != null
    }

    /**
     * Check if Bluetooth is enabled
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    /**
     * Request to enable Bluetooth
     */
    fun requestEnableBluetooth(activity: Activity) {
        if (!isBluetoothEnabled()) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            activity.startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
        }
    }

    /**
     * Check and request required permissions
     */
    fun checkAndRequestPermissions(activity: AppCompatActivity, onGranted: () -> Unit) {
        val requiredPermissions = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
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

        val permissionsToRequest = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (permissionsToRequest.isNotEmpty()) {
            val requestPermissionLauncher = activity.registerForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                if (permissions.all { it.value }) {
                    onGranted()
                } else {
                    // Handle permission denied
                }
            }

            requestPermissionLauncher.launch(permissionsToRequest)
        } else {
            onGranted()
        }
    }

    /**
     * Get list of paired devices
     */
    fun getPairedDevices(): List<BluetoothDevice> {
        return if (hasPermissions()) {
            bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        } else {
            emptyList()
        }
    }

    /**
     * Get list of Autel/Maxisys devices from paired devices
     */
    fun getAutelDevices(): List<BluetoothDevice> {
        return getPairedDevices().filter { device ->
            isAutelDevice(device)
        }
    }

    /**
     * Check if a device is an Autel/Maxisys device
     */
    private fun isAutelDevice(device: BluetoothDevice): Boolean {
        val deviceName = device.name?.lowercase() ?: return false

        return deviceName.contains("autel") ||
            deviceName.contains("vci") ||
            deviceName.contains("maxisys") ||
            deviceName.contains("maxi") ||
            deviceName.contains("cfj") ||
            deviceName.contains("ms") ||
            deviceName.startsWith("maxicfjelac") ||
            deviceName.contains("ms906") ||
            deviceName.contains("ms908") ||
            deviceName.contains("ms919") ||
            deviceName.contains("ms906bt") ||
            deviceName.contains("ms908p") ||
            deviceName.contains("mk808") ||
            deviceName.contains("mk906") ||
            deviceName.contains("mk908p")
    }

    /**
     * Start device discovery
     */
    fun startDiscovery(onDeviceFound: (BluetoothDevice) -> Unit): Boolean {
        if (!hasPermissions()) {
            return false
        }

        if (bluetoothAdapter?.isDiscovering == true) {
            bluetoothAdapter?.cancelDiscovery()
        }

        return bluetoothAdapter?.startDiscovery() ?: false
    }

    /**
     * Stop device discovery
     */
    fun stopDiscovery(): Boolean {
        return bluetoothAdapter?.cancelDiscovery() ?: false
    }

    /**
     * Get all available devices (paired + discovered)
     */
    fun getAllAvailableDevices(): List<BluetoothDevice> {
        val devices = mutableListOf<BluetoothDevice>()
        devices.addAll(getPairedDevices())
        return devices.distinctBy { it.address }
    }

    /**
     * Search for specific device by name
     */
    fun findDeviceByName(deviceName: String): BluetoothDevice? {
        return getPairedDevices().find { device ->
            device.name?.contains(deviceName, ignoreCase = true) == true
        }
    }

    /**
     * Check if we have all required permissions
     */
    private fun hasPermissions(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    companion object {
        private const val REQUEST_ENABLE_BT = 1
        private const val PERMISSION_REQUEST_CODE = 100
    }
}
