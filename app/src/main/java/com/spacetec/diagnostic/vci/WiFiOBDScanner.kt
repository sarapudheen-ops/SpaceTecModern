package com.spacetec.diagnostic.vci

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Helper class for discovering WiFi OBD2 adapters
 */
class WiFiOBDScanner(private val context: Context) {

    companion object {
        private const val TAG = "WiFiOBDScanner"
        private const val SCAN_TIMEOUT_MS = 500
        private const val CONNECTION_TEST_TIMEOUT_MS = 2000
    }

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    /**
     * Check if connected to WiFi
     */
    fun isWifiConnected(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /**
     * Get current WiFi network name
     */
    fun getCurrentWifiSSID(): String? {
        return if (isWifiConnected()) {
            wifiManager.connectionInfo?.ssid?.replace("\"", "")
        } else {
            null
        }
    }

    /**
     * Scan for OBD2 adapters on common IPs and ports
     */
    suspend fun scanForAdapters(): List<WiFiDevice> = withContext(Dispatchers.IO) {
        if (!isWifiConnected()) {
            Log.w(TAG, "Not connected to WiFi")
            return@withContext emptyList()
        }

        val foundDevices = mutableListOf<WiFiDevice>()

        // Scan common OBD2 WiFi adapter IPs
        for (ip in WiFiAdapterDefaults.COMMON_IPS) {
            for (port in WiFiAdapterDefaults.COMMON_PORTS) {
                if (isOBD2DeviceAtAddress(ip, port)) {
                    Log.d(TAG, "Found OBD2 device at $ip:$port")

                    val deviceName = identifyDevice(ip, port)
                    foundDevices.add(
                        WiFiDevice(
                            name = deviceName,
                            ipAddress = ip,
                            port = port
                        )
                    )
                }
            }
        }

        // Also try to detect based on WiFi SSID patterns
        val ssid = getCurrentWifiSSID()
        if (ssid != null) {
            val suggestedDevice = suggestDeviceFromSSID(ssid)
            if (suggestedDevice != null && !foundDevices.any { it.ipAddress == suggestedDevice.ipAddress && it.port == suggestedDevice.port }) {
                if (isOBD2DeviceAtAddress(suggestedDevice.ipAddress, suggestedDevice.port)) {
                    foundDevices.add(suggestedDevice)
                }
            }
        }

        foundDevices
    }

    /**
     * Quick scan - only check most common configurations
     */
    suspend fun quickScan(): WiFiDevice? = withContext(Dispatchers.IO) {
        if (!isWifiConnected()) return@withContext null

        // Check most common configuration first
        if (isOBD2DeviceAtAddress("192.168.0.10", 35000)) {
            return@withContext WiFiDevice(
                name = "OBD2 WiFi Adapter",
                ipAddress = "192.168.0.10",
                port = 35000
            )
        }

        // Check based on SSID
        val ssid = getCurrentWifiSSID()
        if (ssid != null) {
            val suggestedDevice = suggestDeviceFromSSID(ssid)
            if (suggestedDevice != null && isOBD2DeviceAtAddress(suggestedDevice.ipAddress, suggestedDevice.port)) {
                return@withContext suggestedDevice
            }
        }

        null
    }

    /**
     * Test if there's an OBD2 device at the given address
     */
    private suspend fun isOBD2DeviceAtAddress(ip: String, port: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val socket = Socket()
            socket.soTimeout = SCAN_TIMEOUT_MS

            val address = InetSocketAddress(InetAddress.getByName(ip), port)
            socket.connect(address, SCAN_TIMEOUT_MS)

            // Try to send ATZ command to verify it's an OBD2 device
            val output = socket.getOutputStream()
            val input = socket.getInputStream()

            output.write("ATZ\r".toByteArray())
            output.flush()

            // Wait a bit for response
            delay(200)

            // Check if we get any response
            val available = input.available()
            socket.close()

            available > 0
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Try to identify the specific device type
     */
    private suspend fun identifyDevice(ip: String, port: Int): String = withContext(Dispatchers.IO) {
        try {
            val socket = Socket()
            socket.soTimeout = CONNECTION_TEST_TIMEOUT_MS

            val address = InetSocketAddress(InetAddress.getByName(ip), port)
            socket.connect(address, CONNECTION_TEST_TIMEOUT_MS)

            val output = socket.getOutputStream()
            val input = socket.getInputStream()

            // Send ATI command to get device info
            output.write("ATI\r".toByteArray())
            output.flush()

            delay(500)

            val buffer = ByteArray(1024)
            val bytesRead = input.read(buffer)
            socket.close()

            if (bytesRead > 0) {
                val response = String(buffer, 0, bytesRead)
                return@withContext when {
                    response.contains("OBDLink") -> "OBDLink WiFi"
                    response.contains("STN") -> "OBDLink Compatible"
                    response.contains("ELM327") -> "ELM327 WiFi"
                    response.contains("VEEPEAK") -> "Veepeak WiFi"
                    response.contains("Vgate") -> "Vgate iCar"
                    else -> "Generic OBD2 WiFi"
                }
            }

            "Unknown OBD2 WiFi"
        } catch (e: Exception) {
            "OBD2 WiFi Adapter"
        }
    }

    /**
     * Suggest device configuration based on WiFi SSID
     */
    private fun suggestDeviceFromSSID(ssid: String): WiFiDevice? {
        val upperSSID = ssid.uppercase()

        return when {
            upperSSID.contains("OBDII") || upperSSID.contains("OBD2") -> {
                WiFiDevice("ELM327 WiFi", "192.168.0.10", 35000)
            }
            upperSSID.contains("WIFI_OBD") || upperSSID.contains("WIFI-OBD") -> {
                WiFiDevice("Generic WiFi OBD", "192.168.255.1", 35000)
            }
            upperSSID.contains("V-LINK") || upperSSID.contains("VLINK") -> {
                WiFiDevice("V-Link WiFi", "192.168.0.10", 35000)
            }
            upperSSID.contains("OBDLINK") -> {
                WiFiDevice("OBDLink WiFi", "192.168.0.10", 35000)
            }
            upperSSID.contains("VEEPEAK") -> {
                WiFiDevice("Veepeak WiFi", "192.168.0.10", 35000)
            }
            upperSSID.contains("ICAR") -> {
                WiFiDevice("Vgate iCar", "192.168.0.10", 35000)
            }
            else -> null
        }
    }

    /**
     * Get device by known configuration
     */
    fun getKnownDevice(name: String): WiFiDevice? {
        return WiFiAdapterDefaults.COMMON_ADAPTERS[name]
    }

    /**
     * Test connection to a specific device
     */
    suspend fun testConnection(device: WiFiDevice): Boolean = withContext(Dispatchers.IO) {
        isOBD2DeviceAtAddress(device.ipAddress, device.port)
    }
}
