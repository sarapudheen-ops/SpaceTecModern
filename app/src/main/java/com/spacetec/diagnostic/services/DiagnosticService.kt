package com.spacetec.diagnostic.services

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.data.DTCDatabase
import com.spacetec.diagnostic.data.VehicleDataManager
import com.spacetec.diagnostic.maxisys.MaxiSysVehicleDataManager
import com.spacetec.diagnostic.models.*
import com.spacetec.diagnostic.odis.VehiclePlatformManager
import com.spacetec.diagnostic.vci.JNI_Entry
import com.spacetec.diagnostic.vci.JNI_PassThru
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DiagnosticService private constructor(private val context: Context) {
    // --- ODIS/CP extensions for real protocol entry---
    suspend fun securityAccess(ecu: String, pin: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send security access request (Service 0x27)
            val seedRequest = "27${if (ecu == "engine") "01" else "03"}"
            val seedResponse = sendOBDCommand(seedRequest)

            if (seedResponse.startsWith("67")) {
                // Extract seed from response
                val seed = seedResponse.substring(4)

                // Calculate key from seed and pin
                val key = calculateSecurityKey(seed, pin)

                // Send key (Service 0x27 with key)
                val keyRequest = "27${if (ecu == "engine") "02" else "04"}$key"
                val keyResponse = sendOBDCommand(keyRequest)

                return@withContext keyResponse.startsWith("67")
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Security access failed for ECU: $ecu", e)
            false
        }
    }
    suspend fun adaptComponent(ecu: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send adaptation request (Service 0x2C)
            val adaptRequest = "2C${getECUAddressByName(ecu)}01"
            val adaptResponse = sendOBDCommand(adaptRequest)

            if (adaptResponse.startsWith("6C")) {
                // Adaptation successful
                Log.i(TAG, "Component adaptation successful for ECU: $ecu")
                return@withContext true
            }

            Log.w(TAG, "Component adaptation failed for ECU: $ecu")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error adapting component for ECU: $ecu", e)
            false
        }
    }

    suspend fun readLiveData(ecu: String, pid: String): String = withContext(Dispatchers.IO) {
        try {
            // Send live data request (Service 0x22)
            val dataRequest = "22${getECUAddressByName(ecu)}$pid"
            val dataResponse = sendOBDCommand(dataRequest)

            if (dataResponse.startsWith("62")) {
                // Parse live data response
                val dataValue = dataResponse.substring(6) // Skip service ID and PID
                return@withContext parseHexValue(dataValue)
            }

            "N/A"
        } catch (e: Exception) {
            Log.e(TAG, "Error reading live data for ECU: $ecu, PID: $pid", e)
            "Error"
        }
    }

    suspend fun runActuatorTest(ecu: String, actuator: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Send actuator test command (Service 0x31)
            val testRequest = "31${getECUAddressByName(ecu)}${getActuatorId(actuator)}"
            val testResponse = sendOBDCommand(testRequest)

            if (testResponse.startsWith("71")) {
                Log.i(TAG, "Actuator test successful for ECU: $ecu, Actuator: $actuator")
                return@withContext true
            }

            Log.w(TAG, "Actuator test failed for ECU: $ecu, Actuator: $actuator")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error running actuator test for ECU: $ecu, Actuator: $actuator", e)
            false
        }
    }

    // ---
    companion object {
        private const val TAG = "DiagnosticService"

        @Volatile
        private var INSTANCE: DiagnosticService? = null

        fun getInstance(context: Context): DiagnosticService {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DiagnosticService(context.applicationContext).also {
                    INSTANCE = it
                    it.initialize()
                }
            }
        }

        fun getInstance(): DiagnosticService {
            return INSTANCE ?: throw IllegalStateException("DiagnosticService not initialized. Call getInstance(context) first.")
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val vehicleDataManager = VehicleDataManager(context)
    private val platformManager = VehiclePlatformManager(context)
    private val maxiSysDataManager = MaxiSysVehicleDataManager(context)
    private var channelID: Int = -1 // J2534 channel ID for OBD communication

    // State flows for live updates
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    private val _currentVehicle = MutableStateFlow<Vehicle?>(null)
    val currentVehicle: StateFlow<Vehicle?> = _currentVehicle

    private val _dtcList = MutableStateFlow<List<DTC>>(emptyList())
    val dtcList: StateFlow<List<DTC>> = _dtcList

    private val _ecuList = MutableStateFlow<List<ECU>>(emptyList())
    val ecuList: StateFlow<List<ECU>> = _ecuList

    private val _liveData = MutableStateFlow<Map<String, LiveDataItem>>(emptyMap())
    val liveData: StateFlow<Map<String, LiveDataItem>> = _liveData

    private var isLiveDataStreaming = false
    private var liveDataJob: Job? = null

    // Removed simulation mode - only real hardware connections allowed

    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        data class Connected(val deviceName: String) : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    private fun initialize() {
        scope.launch {
            try {
                vehicleDataManager.initialize()
                Log.i(TAG, "DiagnosticService initialized successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize DiagnosticService", e)
            }
        }
    }

    // Initialize connection to VCI device
    suspend fun connectToDevice(devicePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            _connectionState.value = ConnectionState.Connecting

            // Connect using JNI
            val result = JNI_Entry.JniConnect(devicePath, true) == 0
            if (result) {
                // Open J2534 channel for OBD communication
                channelID = JNI_PassThru.PassThruConnect(
                    JNI_PassThru.ISO15765, // Default to CAN protocol
                    0, // No special flags
                    500000 // 500 kbaud for CAN
                )

                if (channelID >= 0) {
                    _connectionState.value = ConnectionState.Connected(devicePath)
                    Log.i(TAG, "Successfully connected to device: $devicePath, Channel ID: $channelID")

                    // Get device info
                    val deviceInfo = JNI_Entry.JniGetVCIInfoFirmwareVersion()
                    Log.i(TAG, "Device info: $deviceInfo")
                } else {
                    Log.e(TAG, "Failed to open J2534 channel")
                    JNI_Entry.JniDisconnect()
                    return@withContext false
                }
            } else {
                _connectionState.value = ConnectionState.Error("Failed to connect")
                Log.e(TAG, "Failed to connect to device: $devicePath")
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to device", e)
            _connectionState.value = ConnectionState.Error(e.message ?: "Unknown error")
            false
        }
    }

    // Disconnect from device
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            stopLiveDataStream()

            // Close J2534 channel if open
            if (channelID >= 0) {
                JNI_PassThru.PassThruDisconnect(channelID)
                channelID = -1
            }

            JNI_Entry.JniDisconnect()
            _connectionState.value = ConnectionState.Disconnected
            _currentVehicle.value = null
            _dtcList.value = emptyList()
            _ecuList.value = emptyList()
            _liveData.value = emptyMap()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting device", e)
        }
    }

    // Read vehicle information
    suspend fun readVehicleInfo(): Vehicle? = withContext(Dispatchers.IO) {
        try {
            // Read actual VIN from vehicle using J2534
            val vin = readVIN() ?: return@withContext null
            val vehicleData = decodeVIN(vin)

            val vehicle = Vehicle(
                vin = vin,
                make = vehicleData["make"] ?: "Unknown",
                model = vehicleData["model"] ?: "Unknown",
                year = vehicleData["year"]?.toIntOrNull() ?: 0,
                engine = vehicleData["engine"] ?: "Unknown",
                transmission = vehicleData["transmission"],
                driveType = vehicleData["driveType"]
            )

            _currentVehicle.value = vehicle
            vehicle
        } catch (e: Exception) {
            Log.e(TAG, "Error reading vehicle info", e)
            null
        }
    }

    // Scan all ECUs
    suspend fun scanECUs(): List<ECU> = withContext(Dispatchers.IO) {
        try {
            val ecus = mutableListOf<ECU>()

            // Standard OBD2 ECU addresses to scan
            val ecuAddresses = listOf(
                "01" to "Engine Control Module",
                "02" to "Transmission Control Module",
                "03" to "ABS/Brake Control Module",
                "04" to "Airbag Control Module",
                "15" to "Airbag Control Module",
                "16" to "Steering Angle Sensor",
                "17" to "Instrument Cluster",
                "19" to "CAN Gateway",
                "25" to "Immobilizer",
                "44" to "Steering Assist",
                "55" to "Headlight Control Module",
                "56" to "Radio",
                "5F" to "Information Electronics",
                "60" to "Driver Door Module",
                "61" to "Battery Management",
                "62" to "Passenger Door Module"
            )

            ecuAddresses.forEach { (address, name) ->
                val ecu = scanECU(address, name)
                if (ecu != null) {
                    ecus.add(ecu)
                }
            }

            _ecuList.value = ecus
            ecus
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning ECUs", e)
            emptyList()
        }
    }

    // Read diagnostic trouble codes
    suspend fun readDTCs(clearDTCs: Boolean = false): List<DTC> = withContext(Dispatchers.IO) {
        try {
            if (clearDTCs) {
                // Send clear DTCs command
                sendOBDCommand("04") // Mode 04: Clear DTCs
            }

            val dtcs = mutableListOf<DTC>()

            // Read stored DTCs (Mode 03)
            val storedDTCs = readDTCsForMode("03", DTCStatus.ACTIVE)
            dtcs.addAll(storedDTCs)

            // Read pending DTCs (Mode 07)
            val pendingDTCs = readDTCsForMode("07", DTCStatus.PENDING)
            dtcs.addAll(pendingDTCs)

            // Read permanent DTCs (Mode 0A)
            val permanentDTCs = readDTCsForMode("0A", DTCStatus.PERMANENT)
            dtcs.addAll(permanentDTCs)

            _dtcList.value = dtcs
            dtcs
        } catch (e: Exception) {
            Log.e(TAG, "Error reading DTCs", e)
            emptyList()
        }
    }

    // Start live data streaming
    suspend fun startLiveDataStream(pids: List<String> = getDefaultPIDs()) {
        if (isLiveDataStreaming) return

        isLiveDataStreaming = true
        liveDataJob = scope.launch {
            while (isLiveDataStreaming && isActive) {
                val data = mutableMapOf<String, LiveDataItem>()

                pids.forEach { pid ->
                    try {
                        val value = readLiveDataPID(pid)
                        if (value != null) {
                            data[pid] = value
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error reading PID: $pid", e)
                    }
                }

                _liveData.value = data
                delay(100) // Update rate: 10Hz
            }
        }
    }

    // Stop live data streaming
    fun stopLiveDataStream() {
        isLiveDataStreaming = false
        liveDataJob?.cancel()
        liveDataJob = null
    }

    // Perform actuator test
    suspend fun performActuatorTest(test: ActuatorTest, parameters: Map<String, Any>): TestResult = withContext(
        Dispatchers.IO
    ) {
        try {
            // Build command based on test and parameters
            val command = buildActuatorCommand(test, parameters)
            val response = sendOBDCommand(command)

            // Parse response to determine test result
            if (response.contains("OK") || response.contains("7F")) {
                TestResult.PASS
            } else {
                TestResult.FAIL
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error performing actuator test: ${test.name}", e)
            TestResult.ERROR
        }
    }

    // Perform service function
    suspend fun performServiceFunction(function: ServiceFunction, parameters: Map<String, Any> = emptyMap()): Boolean = withContext(
        Dispatchers.IO
    ) {
        try {
            when (function.category) {
                ServiceCategory.RESET -> performReset(function, parameters)
                ServiceCategory.ADAPTATION -> performAdaptation(function, parameters)
                ServiceCategory.CODING -> performCoding(function, parameters)
                ServiceCategory.CALIBRATION -> performCalibration(function, parameters)
                else -> false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error performing service function: ${function.name}", e)
            false
        }
    }

    /**
     * Get platform-specific diagnostic services for current vehicle
     */
    fun getPlatformServices(): List<VehiclePlatformManager.DiagnosticService> {
        val vehicle = _currentVehicle.value ?: return emptyList()
        val platform = platformManager.identifyPlatformFromVIN(vehicle.vin)
        return platform?.let { platformManager.getAvailableServices(it) } ?: emptyList()
    }

    /**
     * Get vehicle platform information
     */
    fun getVehiclePlatform(): VehiclePlatformManager.VehiclePlatform? {
        val vehicle = _currentVehicle.value ?: return null
        return platformManager.identifyPlatformFromVIN(vehicle.vin)
    }

    /**
     * Search for platforms by vehicle model
     */
    fun searchPlatforms(vehicleModel: String): List<VehiclePlatformManager.VehiclePlatform> {
        return platformManager.searchPlatformsByVehicle(vehicleModel)
    }

    /**
     * Get all platforms for a specific manufacturer
     */
    fun getManufacturerPlatforms(manufacturer: String): List<VehiclePlatformManager.VehiclePlatform> {
        return platformManager.getPlatformsForManufacturer(manufacturer)
    }

    /**
     * Get MaxiSys vehicle data for current vehicle
     */
    suspend fun getMaxiSysVehicleData(): MaxiSysVehicleDataManager.MaxiSysVehicleData? {
        val vehicle = _currentVehicle.value ?: return null
        return maxiSysDataManager.getVehicleDataByVIN(vehicle.vin)
    }

    /**
     * Get MaxiSys vehicle data by VIN
     */
    suspend fun getMaxiSysVehicleDataByVIN(vin: String): MaxiSysVehicleDataManager.MaxiSysVehicleData? {
        return maxiSysDataManager.getVehicleDataByVIN(vin)
    }

    /**
     * Get recent MaxiSys diagnostic sessions
     */
    suspend fun getRecentMaxiSysSessions(limit: Int = 50): List<MaxiSysVehicleDataManager.SessionData> {
        return maxiSysDataManager.getRecentSessions(limit)
    }

    /**
     * Import vehicle data from MaxiSys database
     */
    suspend fun importMaxiSysVehicleDatabase(): List<Vehicle> {
        return maxiSysDataManager.importMaxiSysVehicleDatabase()
    }

    /**
     * Extract all available vehicle data from MaxiSys
     */
    suspend fun extractAllMaxiSysVehicleData(): List<MaxiSysVehicleDataManager.MaxiSysVehicleData> {
        return maxiSysDataManager.extractAllVehicleData()
    }

    /**
     * Check if diagnostic service is connected
     */
    fun isConnected(): Boolean {
        return _connectionState.value is ConnectionState.Connected
    }

    /**
     * Get vehicle information
     */
    suspend fun getVehicleInfo(): com.spacetec.diagnostic.reports.models.VehicleInfo? = withContext(Dispatchers.IO) {
        val vehicle = _currentVehicle.value ?: return@withContext null

        com.spacetec.diagnostic.reports.models.VehicleInfo(
            vin = vehicle.vin,
            make = vehicle.make,
            model = vehicle.model,
            year = vehicle.year,
            engine = vehicle.engine ?: "Unknown",
            transmission = vehicle.transmission,
            mileage = vehicle.mileage,
            licenseNumber = null,
            ownerName = null,
            ownerPhone = null
        )
    }

    /**
     * Get current snapshot of live data
     */
    suspend fun getCurrentLiveDataSnapshot(): List<LiveDataItem>? = withContext(Dispatchers.IO) {
        val currentData = _liveData.value
        if (currentData.isEmpty()) {
            // Read common PIDs for snapshot
            val snapshot = mutableListOf<LiveDataItem>()

            // Engine data
            snapshot.add(LiveDataItem("01", "Engine Speed", readPIDValue("010C"), "RPM", 0.0, 8000.0))
            snapshot.add(LiveDataItem("02", "Vehicle Speed", readPIDValue("010D"), "km/h", 0.0, 255.0))
            snapshot.add(LiveDataItem("03", "Coolant Temperature", readPIDValue("0105"), "°C", -40.0, 215.0))
            snapshot.add(LiveDataItem("04", "Fuel Level", readPIDValue("012F"), "%", 0.0, 100.0))
            snapshot.add(LiveDataItem("05", "Battery Voltage", readBatteryVoltage().toString(), "V", 0.0, 20.0))

            snapshot
        } else {
            currentData.values.toList()
        }
    }

    /**
     * Execute a service function
     */
    suspend fun executeServiceFunction(functionId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            when (functionId) {
                "oil_reset" -> performOilReset()
                "dpf_regen" -> performDPFRegeneration()
                "throttle_adapt" -> performThrottleAdaptation()
                "brake_bleed" -> performBrakeBleeding()
                "steering_angle" -> performSteeringAngleCalibration()
                "battery_register" -> performBatteryRegistration()
                "injector_coding" -> performInjectorCoding()
                "tpms_reset" -> performTPMSReset()
                else -> {
                    Log.w(TAG, "Unknown service function: $functionId")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing service function: $functionId", e)
            false
        }
    }

    // Service function implementations
    private suspend fun performOilReset(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - Oil Service Reset
        val response = sendOBDCommand("3101FF00")
        response.startsWith("71")
    }

    private suspend fun performDPFRegeneration(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - DPF Regeneration
        val response = sendOBDCommand("3101DF00")
        response.startsWith("71")
    }

    private suspend fun performThrottleAdaptation(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - Throttle Body Adaptation
        val response = sendOBDCommand("3101TB00")
        response.startsWith("71")
    }

    private suspend fun performBrakeBleeding(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - ABS Brake Bleed
        val response = sendOBDCommand("3101AB00")
        response.startsWith("71")
    }

    private suspend fun performSteeringAngleCalibration(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - Steering Angle Sensor Calibration
        val response = sendOBDCommand("3101SA00")
        response.startsWith("71")
    }

    private suspend fun performBatteryRegistration(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - Battery Registration
        val response = sendOBDCommand("3101BR00")
        response.startsWith("71")
    }

    private suspend fun performInjectorCoding(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - Injector Coding
        val response = sendOBDCommand("3101IC00")
        response.startsWith("71")
    }

    private suspend fun performTPMSReset(): Boolean = withContext(Dispatchers.IO) {
        // Service 31 01 - TPMS Reset
        val response = sendOBDCommand("3101TP00")
        response.startsWith("71")
    }

    private suspend fun readBatteryVoltage(): Float? = withContext(Dispatchers.IO) {
        try {
            val response = sendOBDCommand("0142")
            if (response != "NO DATA") {
                val voltage = response.toIntOrNull(16) ?: return@withContext null
                return@withContext voltage / 1000f
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun readCalibrationId(): String? = withContext(Dispatchers.IO) {
        try {
            val response = sendOBDCommand("0904")
            if (response != "NO DATA") {
                return@withContext response
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun readSoftwareVersion(): String? = withContext(Dispatchers.IO) {
        try {
            val response = sendOBDCommand("0906")
            if (response != "NO DATA") {
                return@withContext response
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun readPIDValue(pid: String): String = withContext(Dispatchers.IO) {
        try {
            val response = sendOBDCommand(pid)
            if (response != "NO DATA") {
                // Parse based on PID
                when (pid) {
                    "010C" -> { // Engine RPM
                        val value = response.toIntOrNull(16) ?: return@withContext "0"
                        (value / 4).toString()
                    }
                    "010D" -> { // Vehicle Speed
                        response.toIntOrNull(16)?.toString() ?: "0"
                    }
                    "0105" -> { // Coolant Temperature
                        val value = response.toIntOrNull(16) ?: return@withContext "0"
                        (value - 40).toString()
                    }
                    "012F" -> { // Fuel Level
                        val value = response.toIntOrNull(16) ?: return@withContext "0"
                        ((value * 100) / 255).toString()
                    }
                    else -> response
                }
            } else {
                "0"
            }
        } catch (e: Exception) {
            "0"
        }
    }

    /**
     * Read PID value (alias for readPIDValue)
     */
    suspend fun readPID(pid: String): String? {
        return try {
            readPIDValue(pid)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Identify vehicle information automatically
     */
    suspend fun identifyVehicle(): Vehicle? {
        return readVehicleInfo()
    }

    /**
     * Read diagnostic codes (alias for readDTCs)
     */
    suspend fun readDiagnosticCodes(): List<DiagnosticCode> = withContext(Dispatchers.IO) {
        val dtcs = readDTCs()
        dtcs.map { dtc ->
            DiagnosticCode(
                code = dtc.code,
                description = dtc.description,
                status = dtc.status.name,
                module = dtc.module,
                ecuAddress = dtc.moduleAddress ?: ""
            )
        }
    }

    /**
     * Get live data parameters
     */
    suspend fun getLiveData(): List<LiveDataParameter> = withContext(Dispatchers.IO) {
        val liveDataMap = _liveData.value
        liveDataMap.map { (pid, item) ->
            LiveDataParameter(
                pid = pid,
                name = item.name,
                value = item.value,
                unit = item.unit,
                min = item.min,
                max = item.max
            )
        }
    }

    /**
     * Generate comprehensive diagnostic report with MaxiSys data
     */
    suspend fun generateMaxiSysReport(): String? {
        val maxiSysData = getMaxiSysVehicleData() ?: return null
        return maxiSysDataManager.generateDiagnosticReport(maxiSysData)
    }

    // Generate diagnostic report
    suspend fun generateDiagnosticReport(technician: String? = null): DiagnosticReport = withContext(Dispatchers.IO) {
        val vehicle = _currentVehicle.value ?: throw IllegalStateException("No vehicle connected")
        val dtcs = _dtcList.value
        val ecus = _ecuList.value

        val systemStatus = mutableMapOf<String, Boolean>()
        val readinessMonitors = mutableMapOf<String, ReadinessStatus>()

        // Read system status and readiness monitors
        val monitorStatus = readReadinessMonitors()
        readinessMonitors.putAll(monitorStatus)

        // Determine system status based on DTCs
        systemStatus["Engine"] = dtcs.none { it.module == "Engine" && it.status == DTCStatus.ACTIVE }
        systemStatus["Transmission"] = dtcs.none { it.module == "Transmission" && it.status == DTCStatus.ACTIVE }
        systemStatus["ABS"] = dtcs.none { it.module == "ABS" && it.status == DTCStatus.ACTIVE }
        systemStatus["Airbag"] = dtcs.none { it.module == "Airbag" && it.status == DTCStatus.ACTIVE }

        val recommendations = generateRecommendations(dtcs, readinessMonitors)

        DiagnosticReport(
            vehicle = vehicle,
            timestamp = Date(),
            technician = technician,
            scanResults = ScanResults(
                dtcs = dtcs,
                ecus = ecus,
                systemStatus = systemStatus,
                readinessMonitors = readinessMonitors
            ),
            recommendations = recommendations
        )
    }

    // Private helper methods

    suspend fun readVIN(): String? = withContext(Dispatchers.IO) {
        try {
            // First try using JNI_PassThru helper function
            val vinFromJNI = JNI_PassThru.readVIN(channelID)
            if (vinFromJNI != null && vinFromJNI.length == 17) {
                return@withContext vinFromJNI
            }

            // Fallback to standard OBD2 Mode 09 PID 02
            val response = sendOBDCommand("0902")
            if (response == "NO DATA" || response.isEmpty()) {
                Log.w(TAG, "No VIN response from standard OBD2 command")
                // Try extended VIN reading for newer vehicles
                return@withContext readExtendedVIN()
            }

            parseVINResponse(response)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading VIN", e)
            null
        }
    }

    private suspend fun readExtendedVIN(): String? = withContext(Dispatchers.IO) {
        // Some vehicles require multiple requests to get full VIN
        val vinParts = mutableListOf<String>()

        // Try reading VIN in parts (some vehicles send it in multiple frames)
        for (i in 0..2) {
            val cmd = String.format("0902%02X", i)
            val response = sendOBDCommand(cmd)
            if (response != "NO DATA" && response.length > 6) {
                val part = parseVINResponse(response)
                if (part != null) {
                    vinParts.add(part)
                }
            }
        }

        // Combine VIN parts
        val fullVIN = vinParts.joinToString("")
        if (fullVIN.length == 17) fullVIN else null
    }

    fun decodeVIN(vin: String): Map<String, String> {
        // Enhanced VIN decoding using ODIS Platform Manager
        val odisDecoding = platformManager.decodeVINWithPlatform(vin)

        // If ODIS platform manager provides information, use it
        if (odisDecoding.containsKey("Platform Code") && odisDecoding["Platform Code"] != "Unknown") {
            return odisDecoding
        }

        // Fallback to basic VIN decoding
        val makes = vehicleDataManager.getSupportedMakes()

        // Basic VIN decoding - in reality would use more sophisticated logic
        val year = if (vin.length >= 10) {
            val yearCode = vin[9]
            when (yearCode) {
                'K' -> "2019"
                'L' -> "2020"
                'M' -> "2021"
                'N' -> "2022"
                'P' -> "2023"
                'R' -> "2024"
                else -> "2020"
            }
        } else {
            "2020"
        }

        // WMI (World Manufacturer Identifier) - first 3 characters
        val wmi = if (vin.length >= 3) vin.substring(0, 3) else ""
        val make = when {
            wmi.startsWith("1HG") || wmi.startsWith("JHM") -> "Honda"
            wmi.startsWith("1N") || wmi.startsWith("1F") -> "Ford"
            wmi.startsWith("1G") -> "GM"
            wmi.startsWith("2T") || wmi.startsWith("4T") || wmi.startsWith("JT") -> "Toyota"
            wmi.startsWith("WBA") || wmi.startsWith("WBS") -> "BMW"
            wmi.startsWith("WDB") || wmi.startsWith("WDD") -> "Mercedes-Benz"
            wmi.startsWith("WAU") || wmi.startsWith("WA1") -> "Audi"
            wmi.startsWith("KM") -> "Hyundai"
            wmi.startsWith("KN") -> "Kia"
            else -> makes.firstOrNull() ?: "Unknown"
        }

        val models = vehicleDataManager.getModelsForMake(make)

        return mapOf(
            "make" to make,
            "model" to (models.firstOrNull() ?: "Unknown Model"),
            "year" to year,
            "engine" to "2.5L 4-Cylinder", // Would be decoded from VDS
            "transmission" to "Automatic",
            "driveType" to "FWD"
        )
    }

    private suspend fun scanECU(address: String, name: String): ECU? = suspendCoroutine { cont ->
        try {
            // Attempt to communicate with ECU
            val response = sendOBDCommand("01$address")
            if (response.isNotEmpty() && !response.contains("NO DATA")) {
                val ecu = ECU(
                    id = address,
                    name = name,
                    address = "0x$address",
                    protocol = detectProtocol(response),
                    status = ECUStatus.ACTIVE
                )
                cont.resume(ecu)
            } else {
                cont.resume(null)
            }
        } catch (e: Exception) {
            cont.resume(null)
        }
    }

    private fun readDTCsForMode(mode: String, status: DTCStatus): List<DTC> {
        val dtcs = mutableListOf<DTC>()
        val response = sendOBDCommand(mode)

        // Parse DTC response
        // Format: [Mode][Number of DTCs][DTC1 High][DTC1 Low]...
        if (response.length >= 6) {
            val dtcCount = response.substring(2, 4).toIntOrNull(16) ?: 0
            var index = 4

            for (i in 0 until dtcCount) {
                if (index + 4 <= response.length) {
                    val dtcCode = parseDTCCode(response.substring(index, index + 4))
                    val description = getDTCDescription(dtcCode)

                    dtcs.add(
                        DTC(
                            code = dtcCode,
                            description = description,
                            status = status,
                            module = "Engine", // Would be determined by the responding ECU
                            moduleAddress = "0x01",
                            timestamp = Date()
                        )
                    )

                    index += 4
                }
            }
        }

        return dtcs
    }

    private fun parseDTCCode(hex: String): String {
        if (hex.length < 4) return "Unknown"

        val firstByte = hex.substring(0, 2).toIntOrNull(16) ?: 0
        val secondByte = hex.substring(2, 4)

        val prefix = when ((firstByte shr 6) and 0x03) {
            0 -> "P0" // Powertrain
            1 -> "P1" // Manufacturer specific
            2 -> "P2" // Generic
            3 -> "P3" // Generic
            else -> "U" // Unknown
        }

        return "$prefix$secondByte"
    }

    private fun getDTCDescription(code: String): String {
        // Use DTCDatabase for detailed descriptions
        val dtcInfo = DTCDatabase.getDTCInfo(code)
        return dtcInfo?.description ?: vehicleDataManager.getDTCDefinition(code)?.description ?: "Unknown fault code: $code"
    }

    private fun getDefaultPIDs(): List<String> {
        return listOf(
            "0C", // Engine RPM
            "0D", // Vehicle Speed
            "05", // Engine Coolant Temperature
            "0F", // Intake Air Temperature
            "11", // Throttle Position
            "04", // Calculated Engine Load
            "10", // MAF Air Flow Rate
            "33", // Barometric Pressure
            "0B", // Intake Manifold Pressure
            "1F", // Run Time Since Engine Start
            "2F", // Fuel Tank Level Input
            "46", // Ambient Air Temperature
            "5C", // Engine Oil Temperature
            "0E", // Timing Advance
            "42" // Control Module Voltage
        )
    }

    private suspend fun readLiveDataPID(pid: String): LiveDataItem? = suspendCoroutine { cont ->
        try {
            val response = sendOBDCommand("01$pid")
            val item = parsePIDResponse(pid, response)
            cont.resume(item)
        } catch (e: Exception) {
            cont.resume(null)
        }
    }

    private fun parsePIDResponse(pid: String, response: String): LiveDataItem? {
        // Parse based on PID type
        return when (pid) {
            "0C" -> { // Engine RPM
                val value = parseNumericResponse(response, 2)?.let { it / 4.0 }
                LiveDataItem(pid, "Engine RPM", value?.toString() ?: "0", "RPM", 0.0, 8000.0)
            }
            "0D" -> { // Vehicle Speed
                val value = parseNumericResponse(response, 1)
                LiveDataItem(pid, "Vehicle Speed", value?.toString() ?: "0", "km/h", 0.0, 255.0)
            }
            "05" -> { // Engine Coolant Temperature
                val value = parseNumericResponse(response, 1)?.minus(40)
                LiveDataItem(pid, "Coolant Temp", value?.toString() ?: "0", "°C", -40.0, 215.0, 70.0..105.0)
            }
            else -> null
        }
    }

    private fun parseNumericResponse(response: String, bytes: Int): Int? {
        if (response.length < 4 + bytes * 2) return null
        return response.substring(4, 4 + bytes * 2).toIntOrNull(16)
    }

    private fun detectProtocol(response: String): String {
        // Simple protocol detection based on response format
        return "ISO 15765-4 (CAN)"
    }

    private fun sendOBDCommand(command: String): String {
        // Use J2534 PassThru to send actual OBD commands
        if (channelID < 0) {
            Log.e(TAG, "No J2534 channel open")
            return "NO DATA"
        }

        return try {
            // Send command through J2534 PassThru
            val response = JNI_PassThru.sendOBDCommand(channelID, command, 200)
            response ?: "NO DATA"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send OBD command: $command", e)
            "NO DATA"
        }
    }

    private fun parseVINResponse(response: String): String? {
        try {
            // Remove spaces and validate response
            val cleanResponse = response.replace(" ", "")

            // Check for valid response header (49 02 = Mode 09 PID 02 response)
            if (!cleanResponse.startsWith("4902") || cleanResponse.length < 38) {
                Log.w(TAG, "Invalid VIN response format: $response")
                return null
            }

            // Skip header (4902) and message count byte
            val dataStart = if (cleanResponse[4].isDigit()) 6 else 4
            val vinHex = cleanResponse.substring(dataStart)

            // Convert hex to ASCII characters
            val vin = vinHex.chunked(2)
                .mapNotNull { hex ->
                    hex.toIntOrNull(16)?.let { code ->
                        // Filter out padding and invalid characters
                        if (code in 0x20..0x7E) code.toChar() else null
                    }
                }
                .joinToString("")
                .trim()

            // Validate VIN format (17 alphanumeric characters)
            return if (vin.matches(Regex("[A-HJ-NPR-Z0-9]{17}"))) {
                vin
            } else {
                Log.w(TAG, "Invalid VIN format: $vin")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing VIN response", e)
            return null
        }
    }

    private fun buildActuatorCommand(test: ActuatorTest, parameters: Map<String, Any>): String {
        // Build actuator test command based on test type
        return "30${test.id}" // Simplified command format
    }

    private fun performReset(function: ServiceFunction, parameters: Map<String, Any>): Boolean {
        // Perform various reset functions
        return when (function.id) {
            "oil_reset" -> sendOBDCommand("04") == "44"
            "tpms_reset" -> sendOBDCommand("3101FF00").contains("71")
            else -> false
        }
    }

    private fun performAdaptation(function: ServiceFunction, parameters: Map<String, Any>): Boolean {
        // Perform adaptation procedures
        val adaptCommand = when (function.id) {
            "throttle_adapt" -> "3101AD00"
            "steering_angle" -> "3101AE00"
            else -> return false
        }
        return sendOBDCommand(adaptCommand).contains("71")
    }

    private fun performCoding(function: ServiceFunction, parameters: Map<String, Any>): Boolean {
        // Perform coding functions
        val codingValue = parameters["value"] as? String ?: return false
        val codingCommand = "3E${function.id}$codingValue"
        return sendOBDCommand(codingCommand).contains("7E")
    }

    private fun performCalibration(function: ServiceFunction, parameters: Map<String, Any>): Boolean {
        // Perform calibration procedures
        val calibCommand = when (function.id) {
            "tpms_relearn" -> "3101C000"
            "abs_bleed" -> "3101C100"
            else -> return false
        }
        return sendOBDCommand(calibCommand).contains("71")
    }

    private fun readReadinessMonitors(): Map<String, ReadinessStatus> {
        val monitors = mutableMapOf<String, ReadinessStatus>()

        // Read monitor status (Mode 01 PID 01)
        val response = sendOBDCommand("0101")

        // Parse the actual response
        if (response.startsWith("41") && response.length >= 10) {
            // Response format: 41 01 XX YY ZZ WW
            // Where XX contains MIL status and DTC count
            // YY, ZZ, WW contain monitor status bits

            val data = response.replace(" ", "").substring(4)
            if (data.length >= 6) {
                val byte2 = data.substring(2, 4).toIntOrNull(16) ?: 0
                val byte3 = data.substring(4, 6).toIntOrNull(16) ?: 0

                // Byte 2 (B) - Spark ignition monitors
                if (byte2 and 0x01 != 0) { // Bit 0
                    // Compression ignition - different monitor set
                    monitors["NMHC Catalyst"] = if (byte3 and 0x01 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["NOx/SCR Monitor"] = if (byte3 and 0x02 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Boost Pressure"] = if (byte3 and 0x08 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Exhaust Gas Sensor"] = if (byte3 and 0x20 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["PM Filter Monitor"] = if (byte3 and 0x40 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["EGR/VVT System"] = if (byte3 and 0x80 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                } else {
                    // Spark ignition monitors
                    monitors["Catalyst"] = if (byte3 and 0x01 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Heated Catalyst"] = if (byte3 and 0x02 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Evaporative System"] = if (byte3 and 0x04 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Secondary Air System"] = if (byte3 and 0x08 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["A/C Refrigerant"] = if (byte3 and 0x10 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Oxygen Sensor"] = if (byte3 and 0x20 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["Oxygen Sensor Heater"] = if (byte3 and 0x40 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                    monitors["EGR System"] = if (byte3 and 0x80 == 0) ReadinessStatus.READY else ReadinessStatus.NOT_READY
                }

                // Check if monitors are supported (bit 1 = supported)
                val supportByte = byte2
                if (supportByte and 0x08 == 0) monitors["Secondary Air System"] = ReadinessStatus.NOT_SUPPORTED
                if (supportByte and 0x10 == 0) monitors["A/C Refrigerant"] = ReadinessStatus.NOT_SUPPORTED
                if (supportByte and 0x80 == 0) monitors["EGR System"] = ReadinessStatus.NOT_SUPPORTED
            }
        } else {
            // If we can't parse the response, return error state
            Log.e(TAG, "Invalid readiness monitor response: $response")
            monitors["Error"] = ReadinessStatus.NOT_SUPPORTED
        }

        return monitors
    }

    private fun generateRecommendations(dtcs: List<DTC>, monitors: Map<String, ReadinessStatus>): List<String> {
        val recommendations = mutableListOf<String>()

        // Based on DTCs
        dtcs.forEach { dtc ->
            when (dtc.code) {
                "P0171" -> recommendations.add("Check for vacuum leaks, clean MAF sensor")
                "P0300" -> recommendations.add("Check spark plugs and ignition coils")
                "P0420" -> recommendations.add("Inspect catalytic converter efficiency")
            }
        }

        // Based on readiness monitors
        monitors.filter { it.value == ReadinessStatus.NOT_READY }.forEach { (monitor, _) ->
            recommendations.add("Complete drive cycle to set $monitor monitor")
        }

        return recommendations
    }

    // Read freeze frame data for a specific DTC
    suspend fun readFreezeFrameData(dtcCode: String): Map<String, String> = withContext(Dispatchers.IO) {
        val freezeFrameData = mutableMapOf<String, String>()

        try {
            // Mode 02: Request freeze frame data
            // Format: 02 PID DTC_Frame_Number
            val pidsToRead = listOf(
                "02", "03", "04", "05", "06", "07", "08", "09",
                "0A", "0B", "0C", "0D", "0E", "0F", "10", "11"
            )

            for (pid in pidsToRead) {
                val command = "02$pid"
                val response = sendOBDCommand(command)

                if (response.startsWith("42") && response.length >= 6) {
                    val value = parseFreezeFrameResponse(pid, response)
                    if (value != null) {
                        freezeFrameData[pid] = value
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading freeze frame data", e)
        }

        freezeFrameData
    }

    private fun parseFreezeFrameResponse(pid: String, response: String): String? {
        // Similar to live data parsing but for freeze frame
        return when (pid) {
            "04" -> { // Engine Load
                val value = parseNumericResponse(response, 1)?.times(100.0)?.div(255)
                value?.let { "%.1f".format(it) }
            }
            "05" -> { // Coolant Temp
                val value = parseNumericResponse(response, 1)?.minus(40)
                value?.toString()
            }
            "0C" -> { // Engine RPM
                val value = parseNumericResponse(response, 2)?.div(4.0)
                value?.let { "%.0f".format(it) }
            }
            "0D" -> { // Vehicle Speed
                parseNumericResponse(response, 1)?.toString()
            }
            else -> null
        }
    }

    fun cleanup() {
        scope.cancel()
    }

    fun isLiveDataStreaming(): Boolean {
        return isLiveDataStreaming
    }

    suspend fun clearDTCs(): Int = withContext(Dispatchers.IO) {
        try {
            val currentDTCs = _dtcList.value.size

            // Send clear DTCs command (Mode 04)
            val response = sendOBDCommand("04")

            if (response.startsWith("44")) {
                // Successfully cleared
                _dtcList.value = emptyList()
                return@withContext currentDTCs
            }

            0
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing DTCs", e)
            0
        }
    }

    // Read DTCs for a specific ECU
    suspend fun readDTCsForECU(ecuAddress: String): List<DTC> = withContext(Dispatchers.IO) {
        try {
            val dtcs = mutableListOf<DTC>()

            // ECU-specific DTC request modes
            val modes = listOf("03", "07", "0A") // Stored, Pending, Permanent
            val statuses = listOf(DTCStatus.ACTIVE, DTCStatus.PENDING, DTCStatus.PERMANENT)

            modes.zip(statuses).forEach { (mode, status) ->
                // For ECU-specific requests, we need to use the proper addressing
                val response = sendECUSpecificCommand(ecuAddress, mode)

                if (response != "NO DATA" && response.length >= 6) {
                    val ecuDtcs = parseDTCsForECU(response, status, ecuAddress)
                    dtcs.addAll(ecuDtcs)
                }
            }

            dtcs
        } catch (e: Exception) {
            Log.e(TAG, "Error reading DTCs for ECU $ecuAddress", e)
            emptyList()
        }
    }

    // Send command to specific ECU
    private fun sendECUSpecificCommand(ecuAddress: String, mode: String): String {
        // For ECU-specific commands, we may need to use different addressing
        // This depends on the vehicle protocol (CAN, K-Line, etc.)
        return sendOBDCommand(mode) // For now, use standard OBD command
    }

    // Parse DTCs specifically for an ECU
    private fun parseDTCsForECU(response: String, status: DTCStatus, ecuAddress: String): List<DTC> {
        val dtcs = mutableListOf<DTC>()

        try {
            val cleanResponse = response.replace(" ", "")
            if (cleanResponse.length < 6) return dtcs

            // Extract DTC count (byte 2 of response)
            val dtcCountIndex = if (cleanResponse.startsWith("43")) 2 else if (cleanResponse.startsWith("47")) 2 else 2
            val dtcCount = cleanResponse.substring(dtcCountIndex, dtcCountIndex + 2).toIntOrNull(16) ?: 0

            var index = dtcCountIndex + 2
            for (i in 0 until dtcCount) {
                if (index + 4 <= cleanResponse.length) {
                    val dtcCode = parseDTCCode(cleanResponse.substring(index, index + 4))
                    if (dtcCode != "Unknown") {
                        dtcs.add(
                            DTC(
                                code = dtcCode,
                                description = getDTCDescription(dtcCode),
                                status = status,
                                module = getECUNameByAddress(ecuAddress),
                                moduleAddress = "0x$ecuAddress",
                                timestamp = Date()
                            )
                        )
                    }
                    index += 4
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing ECU DTCs", e)
        }

        return dtcs
    }

    // Get ECU name by address
    private fun getECUNameByAddress(address: String): String {
        return when (address.uppercase()) {
            "01", "7E0" -> "Engine Control Module"
            "02", "7E1" -> "Transmission Control Module"
            "03", "7E2" -> "ABS/Brake Control Module"
            "04", "15", "7E4" -> "Airbag Control Module"
            "16" -> "Steering Angle Sensor"
            "17" -> "Instrument Cluster"
            "19" -> "CAN Gateway"
            "25" -> "Immobilizer"
            "44" -> "Steering Assist"
            "55" -> "Headlight Control Module"
            "56" -> "Radio"
            "5F" -> "Information Electronics"
            "60" -> "Driver Door Module"
            "61" -> "Battery Management"
            "62" -> "Passenger Door Module"
            else -> "Module $address"
        }
    }

    private fun calculateSecurityKey(seed: String, pin: String): String {
        // Simple security key calculation (in reality this would be manufacturer-specific)
        return try {
            val seedBytes = seed.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val pinBytes = pin.toByteArray()

            // XOR seed with pin bytes
            val keyBytes = seedBytes.mapIndexed { index, byte ->
                (byte.toInt() xor pinBytes[index % pinBytes.size].toInt()).toByte()
            }.toByteArray()

            // Convert back to hex string
            keyBytes.joinToString("") { "%02X".format(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating security key", e)
            "00000000" // Default key
        }
    }

    private fun getECUAddressByName(ecuName: String): String {
        return when (ecuName.lowercase()) {
            "engine" -> "7E0"
            "transmission" -> "7E1"
            "abs", "brake" -> "7E2"
            "airbag" -> "7E4"
            "immobilizer" -> "7E5"
            "gateway" -> "7E6"
            else -> "7E0" // Default to engine
        }
    }

    private fun getActuatorId(actuatorName: String): String {
        return when (actuatorName.lowercase()) {
            "fuel_pump" -> "01"
            "ignition_coil" -> "02"
            "injector" -> "03"
            "throttle" -> "04"
            "egr_valve" -> "05"
            "wastegate" -> "06"
            "fan" -> "07"
            "relay" -> "08"
            else -> "01" // Default actuator
        }
    }

    private fun parseHexValue(hexValue: String): String {
        return try {
            val intValue = hexValue.toInt(16)
            intValue.toString()
        } catch (e: Exception) {
            hexValue // Return original if parsing fails
        }
    }
}
