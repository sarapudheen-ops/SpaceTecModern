package com.spacetec.diagnostic.integration.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.spacetec.diagnostic.integration.models.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.Collections
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber

class WiFiDiagnosticManager(private val context: Context) {

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _diagnosticState = MutableStateFlow<WiFiDiagnosticResult?>(null)
    val diagnosticState: StateFlow<WiFiDiagnosticResult?> = _diagnosticState

    private val _networkDiagnostic = MutableStateFlow<NetworkDiagnostic?>(null)
    val networkDiagnostic: StateFlow<NetworkDiagnostic?> = _networkDiagnostic

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        registerNetworkCallback()
    }

    private fun registerNetworkCallback() {
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Timber.d("Network available")
                performDiagnostic()
            }

            override fun onLost(network: Network) {
                Timber.d("Network lost")
                _diagnosticState.value = null
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                performDiagnostic()
            }
        }

        connectivityManager.registerNetworkCallback(networkRequest, networkCallback!!)
    }

    suspend fun performWiFiDiagnostic(): WiFiDiagnosticResult? = withContext(Dispatchers.IO) {
        try {
            val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val networkCapabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
                networkCapabilities?.transportInfo as? WifiInfo
            } else {
                @Suppress("DEPRECATION")
                wifiManager.connectionInfo
            }

            wifiInfo?.let { wifi ->
                val result = WiFiDiagnosticResult(
                    ssid = wifi.ssid?.replace("\"", "") ?: "Unknown",
                    signalStrength = wifi.rssi,
                    frequency = wifi.frequency,
                    channel = frequencyToChannel(wifi.frequency),
                    security = getSecurityType(wifi),
                    linkSpeed = wifi.linkSpeed,
                    macAddress = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        @Suppress("DEPRECATION")
                        wifi.macAddress ?: "02:00:00:00:00:00"
                    } else {
                        "02:00:00:00:00:00" // Privacy protection
                    },
                    ipAddress = getIPAddress(),
                    gateway = getGateway(),
                    dns = getDNSServers(),
                    isConnected = wifi.networkId != -1
                )

                _diagnosticState.value = result
                result
            }
        } catch (e: Exception) {
            Timber.e(e, "Error performing WiFi diagnostic")
            null
        }
    }

    suspend fun performNetworkDiagnostic(): NetworkDiagnostic = withContext(Dispatchers.IO) {
        val networkType = getNetworkType()
        val tests = mutableListOf<NetworkTest>()

        // Connectivity Test
        tests.add(performConnectivityTest())

        // DNS Test
        tests.add(performDNSTest())

        // Ping Test
        tests.add(performPingTest())

        // Bandwidth Test (simplified)
        tests.add(performBandwidthTest())

        // Signal Strength Test
        if (networkType == NetworkType.WIFI) {
            tests.add(performSignalStrengthTest())
        }

        val diagnostic = NetworkDiagnostic(
            type = networkType,
            status = if (isConnected()) NetworkStatus.CONNECTED else NetworkStatus.DISCONNECTED,
            bandwidth = getBandwidth(),
            latency = getLatency(),
            packetLoss = getPacketLoss(),
            diagnosticTests = tests
        )

        _networkDiagnostic.value = diagnostic
        diagnostic
    }

    private fun performConnectivityTest(): NetworkTest {
        return try {
            val activeNetwork = connectivityManager.activeNetwork
            if (activeNetwork != null) {
                NetworkTest("Connectivity", TestResult.PASS, "Connected to network")
            } else {
                NetworkTest("Connectivity", TestResult.FAIL, "No active network")
            }
        } catch (e: Exception) {
            NetworkTest("Connectivity", TestResult.FAIL, "Error: ${e.message}")
        }
    }

    private suspend fun performDNSTest(): NetworkTest = withContext(Dispatchers.IO) {
        return@withContext try {
            val host = "dns.google.com"
            val address = InetAddress.getByName(host)
            NetworkTest("DNS Resolution", TestResult.PASS, "Resolved $host to ${address.hostAddress}")
        } catch (e: Exception) {
            NetworkTest("DNS Resolution", TestResult.FAIL, "Failed to resolve DNS: ${e.message}")
        }
    }

    private suspend fun performPingTest(): NetworkTest = withContext(Dispatchers.IO) {
        return@withContext try {
            val process = Runtime.getRuntime().exec("/system/bin/ping -c 4 8.8.8.8")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }

            val exitValue = process.waitFor()
            if (exitValue == 0) {
                // Parse ping output for average latency
                val avgLatency = parsePingOutput(output.toString())
                NetworkTest("Ping Test", TestResult.PASS, "Average latency: ${avgLatency}ms")
            } else {
                NetworkTest("Ping Test", TestResult.FAIL, "Ping failed")
            }
        } catch (e: Exception) {
            NetworkTest("Ping Test", TestResult.FAIL, "Error: ${e.message}")
        }
    }

    private fun performBandwidthTest(): NetworkTest {
        // Simplified bandwidth test - in production, you'd want to implement a proper speed test
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val bandwidth = capabilities?.linkDownstreamBandwidthKbps?.div(1000) ?: 0

        return when {
            bandwidth > 50 -> NetworkTest("Bandwidth", TestResult.PASS, "Download: ${bandwidth}Mbps")
            bandwidth > 10 -> NetworkTest("Bandwidth", TestResult.WARNING, "Download: ${bandwidth}Mbps (Low)")
            else -> NetworkTest("Bandwidth", TestResult.FAIL, "Download: ${bandwidth}Mbps (Very Low)")
        }
    }

    private fun performSignalStrengthTest(): NetworkTest {
        val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val networkCapabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            networkCapabilities?.transportInfo as? WifiInfo
        } else {
            @Suppress("DEPRECATION")
            wifiManager.connectionInfo
        }

        val rssi = wifiInfo?.rssi ?: -100
        val level = WifiManager.calculateSignalLevel(rssi, 5)

        return when (level) {
            4 -> NetworkTest("Signal Strength", TestResult.PASS, "Excellent (${rssi}dBm)")
            3 -> NetworkTest("Signal Strength", TestResult.PASS, "Good (${rssi}dBm)")
            2 -> NetworkTest("Signal Strength", TestResult.WARNING, "Fair (${rssi}dBm)")
            else -> NetworkTest("Signal Strength", TestResult.FAIL, "Poor (${rssi}dBm)")
        }
    }

    private fun frequencyToChannel(freq: Int): Int {
        return when {
            freq >= 2412 && freq <= 2484 -> (freq - 2412) / 5 + 1
            freq >= 5170 && freq <= 5825 -> (freq - 5170) / 5 + 34
            else -> -1
        }
    }

    private fun getSecurityType(wifiInfo: WifiInfo): String {
        // This is a simplified version - in production, you'd want to scan for available networks
        // and match the SSID to get accurate security information
        return "WPA2" // Default assumption
    }

    private fun getIPAddress(): String? {
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                val addrs = Collections.list(intf.inetAddresses)
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress) {
                        val sAddr = addr.hostAddress
                        val isIPv4 = sAddr?.indexOf(':') ?: -1 < 0
                        if (isIPv4) return sAddr
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error getting IP address")
        }
        return null
    }

    private fun getGateway(): String? {
        // This would require additional implementation to get gateway address
        // For now, returning a common default
        return "192.168.1.1"
    }

    private fun getDNSServers(): List<String> {
        // This would require additional implementation to get actual DNS servers
        // For now, returning common DNS servers
        return listOf("8.8.8.8", "8.8.4.4")
    }

    private fun getNetworkType(): NetworkType {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        return when {
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> NetworkType.WIFI
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> {
                // Simplified - would need telephony manager for accurate detection
                NetworkType.MOBILE_4G
            }
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> NetworkType.ETHERNET
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) == true -> NetworkType.BLUETOOTH
            else -> NetworkType.WIFI
        }
    }

    private fun isConnected(): Boolean {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    private fun getBandwidth(): Int? {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        return capabilities?.linkDownstreamBandwidthKbps?.div(1000)
    }

    private suspend fun getLatency(): Int? = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec("/system/bin/ping -c 1 8.8.8.8")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = reader.readText()
            process.waitFor()
            parsePingOutput(output)
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun getPacketLoss(): Float? = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec("/system/bin/ping -c 10 8.8.8.8")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = reader.readText()
            process.waitFor()
            parsePacketLoss(output)
        } catch (e: Exception) {
            null
        }
    }

    private fun parsePingOutput(output: String): Int? {
        // Parse average latency from ping output
        val regex = Regex("avg = [0-9.]+/([0-9.]+)/")
        val match = regex.find(output)
        return match?.groupValues?.get(1)?.toFloatOrNull()?.roundToInt()
    }

    private fun parsePacketLoss(output: String): Float? {
        // Parse packet loss percentage from ping output
        val regex = Regex("([0-9]+)% packet loss")
        val match = regex.find(output)
        return match?.groupValues?.get(1)?.toFloatOrNull()
    }

    private fun performDiagnostic() {
        // This would trigger a new diagnostic run
        // Implementation depends on your specific requirements
    }

    fun cleanup() {
        networkCallback?.let {
            connectivityManager.unregisterNetworkCallback(it)
        }
    }
}
