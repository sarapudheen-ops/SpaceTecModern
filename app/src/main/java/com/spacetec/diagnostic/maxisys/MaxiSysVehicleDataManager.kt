package com.spacetec.diagnostic.maxisys

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.models.*
import com.spacetec.diagnostic.odis.VehiclePlatformManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * MaxiSys Vehicle Data Manager
 * Integrates with MaxiSys diagnostic system to extract comprehensive vehicle data
 */
class MaxiSysVehicleDataManager(private val context: Context) {

    companion object {
        private const val TAG = "MaxiSysVehicleDataManager"
        private const val MAXISYS_SESSION_PATH = "/storage/emulated/0/AutelDiagnostics/Sessions/"
        private const val MAXISYS_VEHICLE_DB_PATH = "/storage/emulated/0/AutelDiagnostics/VehicleData/"
        private const val MAXISYS_REPORTS_PATH = "/storage/emulated/0/AutelDiagnostics/Reports/"
    }

    data class MaxiSysVehicleData(
        val vin: String,
        val vehicleInfo: VehicleInfo,
        val diagnosticData: DiagnosticData,
        val sessionData: SessionData,
        val platformInfo: PlatformInfo? = null
    )

    data class VehicleInfo(
        val manufacturer: String,
        val brand: String,
        val model: String,
        val modelYear: Int,
        val engineType: String,
        val transmission: String,
        val marketRegion: String,
        val manufacturingPlant: String,
        val vehicleSpecs: Map<String, String>
    )

    data class DiagnosticData(
        val dtcCodes: List<MaxiSysDTC>,
        val liveDataParameters: List<LiveDataParameter>,
        val freezeFrameData: List<FreezeFrameData>,
        val readinessMonitors: Map<String, ReadinessStatus>,
        val milStatus: String,
        val ecuModules: List<ECUModule>
    )

    data class SessionData(
        val sessionId: String,
        val timestamp: Date,
        val protocolUsed: String,
        val baudRate: String,
        val connectionQuality: String,
        val responseTime: Long,
        val scanDuration: Long,
        val customerInfo: Map<String, String>?
    )

    data class PlatformInfo(
        val platformCode: String,
        val platformDescription: String,
        val supportedServices: List<String>,
        val odisIntegration: Boolean
    )

    data class MaxiSysDTC(
        val code: String,
        val description: String,
        val status: String,
        val module: String,
        val severity: String,
        val freezeFrame: Map<String, String>?,
        val recommendations: List<String>
    )

    data class LiveDataParameter(
        val pid: String,
        val name: String,
        val value: String,
        val unit: String,
        val minValue: String?,
        val maxValue: String?,
        val normalRange: String?,
        val status: String
    )

    data class FreezeFrameData(
        val dtcCode: String,
        val frameNumber: Int,
        val parameters: Map<String, String>,
        val timestamp: Date
    )

    data class ECUModule(
        val name: String,
        val address: String,
        val protocol: String,
        val firmwareVersion: String?,
        val hardwareVersion: String?,
        val status: String,
        val supportedFunctions: List<String>
    )

    private val platformManager = VehiclePlatformManager(context)

    /**
     * Extract vehicle data from MaxiSys session files
     */
    suspend fun extractVehicleDataFromSession(sessionId: String): MaxiSysVehicleData? = withContext(Dispatchers.IO) {
        try {
            val sessionFile = File(MAXISYS_SESSION_PATH, "$sessionId.json")
            if (!sessionFile.exists()) {
                Log.e(TAG, "Session file not found: $sessionId")
                return@withContext null
            }

            val sessionContent = sessionFile.readText()
            val sessionJson = JSONObject(sessionContent)

            // Extract basic vehicle information
            val vehicleInfo = extractVehicleInfo(sessionJson)
            val diagnosticData = extractDiagnosticData(sessionJson)
            val sessionData = extractSessionData(sessionJson, sessionId)

            // Get platform information using ODIS integration
            val platformInfo = vehicleInfo.let { info ->
                val vin = sessionJson.optString("vin")
                if (vin.isNotEmpty()) {
                    val platform = platformManager.identifyPlatformFromVIN(vin)
                    platform?.let {
                        PlatformInfo(
                            platformCode = it.code,
                            platformDescription = it.description,
                            supportedServices = it.diagnosticServices.map { service -> service.name },
                            odisIntegration = true
                        )
                    }
                } else {
                    null
                }
            }

            MaxiSysVehicleData(
                vin = sessionJson.optString("vin", ""),
                vehicleInfo = vehicleInfo,
                diagnosticData = diagnosticData,
                sessionData = sessionData,
                platformInfo = platformInfo
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting vehicle data from session: $sessionId", e)
            null
        }
    }

    /**
     * Extract all available vehicle data from MaxiSys database
     */
    suspend fun extractAllVehicleData(): List<MaxiSysVehicleData> = withContext(Dispatchers.IO) {
        val vehicleDataList = mutableListOf<MaxiSysVehicleData>()

        try {
            val sessionDir = File(MAXISYS_SESSION_PATH)
            if (!sessionDir.exists()) {
                Log.w(TAG, "MaxiSys session directory not found")
                return@withContext emptyList()
            }

            val sessionFiles = sessionDir.listFiles { file -> file.extension == "json" }
            sessionFiles?.forEach { file ->
                val sessionId = file.nameWithoutExtension
                val vehicleData = extractVehicleDataFromSession(sessionId)
                vehicleData?.let { vehicleDataList.add(it) }
            }

            Log.i(TAG, "Extracted vehicle data from ${vehicleDataList.size} sessions")
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting all vehicle data", e)
        }

        vehicleDataList
    }

    /**
     * Get vehicle data for specific VIN
     */
    suspend fun getVehicleDataByVIN(vin: String): MaxiSysVehicleData? = withContext(Dispatchers.IO) {
        try {
            val allData = extractAllVehicleData()
            allData.find { it.vin == vin }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting vehicle data for VIN: $vin", e)
            null
        }
    }

    /**
     * Get recent diagnostic sessions
     */
    suspend fun getRecentSessions(limit: Int = 50): List<SessionData> = withContext(Dispatchers.IO) {
        val sessions = mutableListOf<SessionData>()

        try {
            val sessionDir = File(MAXISYS_SESSION_PATH)
            if (!sessionDir.exists()) return@withContext emptyList()

            val sessionFiles = sessionDir.listFiles { file -> file.extension == "json" }
                ?.sortedByDescending { it.lastModified() }
                ?.take(limit)

            sessionFiles?.forEach { file ->
                try {
                    val sessionJson = JSONObject(file.readText())
                    val sessionData = extractSessionData(sessionJson, file.nameWithoutExtension)
                    sessions.add(sessionData)
                } catch (e: Exception) {
                    Log.e(TAG, "Error reading session file: ${file.name}", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting recent sessions", e)
        }

        sessions
    }

    /**
     * Import MaxiSys vehicle database
     */
    suspend fun importMaxiSysVehicleDatabase(): List<Vehicle> = withContext(Dispatchers.IO) {
        val vehicles = mutableListOf<Vehicle>()

        try {
            val vehicleDbFile = File(MAXISYS_VEHICLE_DB_PATH, "vehicle_database.json")
            if (!vehicleDbFile.exists()) {
                Log.w(TAG, "MaxiSys vehicle database not found")
                return@withContext emptyList()
            }

            val dbContent = vehicleDbFile.readText()
            val dbJson = JSONObject(dbContent)

            val vehiclesArray = dbJson.optJSONArray("vehicles")
            vehiclesArray?.let { array ->
                for (i in 0 until array.length()) {
                    val vehicleJson = array.getJSONObject(i)
                    val vehicle = parseVehicleFromJson(vehicleJson)
                    vehicles.add(vehicle)
                }
            }

            Log.i(TAG, "Imported ${vehicles.size} vehicles from MaxiSys database")
        } catch (e: Exception) {
            Log.e(TAG, "Error importing MaxiSys vehicle database", e)
        }

        vehicles
    }

    /**
     * Generate comprehensive diagnostic report
     */
    suspend fun generateDiagnosticReport(vehicleData: MaxiSysVehicleData): String = withContext(Dispatchers.IO) {
        val report = StringBuilder()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        report.append("=== MaxiSys Diagnostic Report ===\n")
        report.append("Generated: ${dateFormat.format(Date())}\n\n")

        // Vehicle Information
        report.append("=== Vehicle Information ===\n")
        report.append("VIN: ${vehicleData.vin}\n")
        report.append("Manufacturer: ${vehicleData.vehicleInfo.manufacturer}\n")
        report.append("Brand: ${vehicleData.vehicleInfo.brand}\n")
        report.append("Model: ${vehicleData.vehicleInfo.model}\n")
        report.append("Year: ${vehicleData.vehicleInfo.modelYear}\n")
        report.append("Engine: ${vehicleData.vehicleInfo.engineType}\n")
        report.append("Transmission: ${vehicleData.vehicleInfo.transmission}\n")
        report.append("Market Region: ${vehicleData.vehicleInfo.marketRegion}\n\n")

        // Platform Information (if available)
        vehicleData.platformInfo?.let { platform ->
            report.append("=== Platform Information ===\n")
            report.append("Platform Code: ${platform.platformCode}\n")
            report.append("Description: ${platform.platformDescription}\n")
            report.append("ODIS Integration: ${platform.odisIntegration}\n")
            report.append("Supported Services: ${platform.supportedServices.joinToString(", ")}\n\n")
        }

        // Session Information
        report.append("=== Session Information ===\n")
        report.append("Session ID: ${vehicleData.sessionData.sessionId}\n")
        report.append("Timestamp: ${dateFormat.format(vehicleData.sessionData.timestamp)}\n")
        report.append("Protocol: ${vehicleData.sessionData.protocolUsed}\n")
        report.append("Baud Rate: ${vehicleData.sessionData.baudRate}\n")
        report.append("Connection Quality: ${vehicleData.sessionData.connectionQuality}\n")
        report.append("Response Time: ${vehicleData.sessionData.responseTime}ms\n")
        report.append("Scan Duration: ${vehicleData.sessionData.scanDuration}ms\n\n")

        // Diagnostic Data
        report.append("=== Diagnostic Results ===\n")
        report.append("DTC Codes Found: ${vehicleData.diagnosticData.dtcCodes.size}\n")
        report.append("ECU Modules: ${vehicleData.diagnosticData.ecuModules.size}\n")
        report.append("MIL Status: ${vehicleData.diagnosticData.milStatus}\n\n")

        // DTC Codes
        if (vehicleData.diagnosticData.dtcCodes.isNotEmpty()) {
            report.append("=== Diagnostic Trouble Codes ===\n")
            vehicleData.diagnosticData.dtcCodes.forEach { dtc ->
                report.append("Code: ${dtc.code}\n")
                report.append("Description: ${dtc.description}\n")
                report.append("Module: ${dtc.module}\n")
                report.append("Status: ${dtc.status}\n")
                report.append("Severity: ${dtc.severity}\n")
                if (dtc.recommendations.isNotEmpty()) {
                    report.append("Recommendations: ${dtc.recommendations.joinToString("; ")}\n")
                }
                report.append("\n")
            }
        }

        // Live Data Summary
        if (vehicleData.diagnosticData.liveDataParameters.isNotEmpty()) {
            report.append("=== Live Data Summary ===\n")
            vehicleData.diagnosticData.liveDataParameters.take(10).forEach { param ->
                report.append("${param.name}: ${param.value} ${param.unit}\n")
            }
            report.append("\n")
        }

        // ECU Modules
        if (vehicleData.diagnosticData.ecuModules.isNotEmpty()) {
            report.append("=== ECU Modules ===\n")
            vehicleData.diagnosticData.ecuModules.forEach { ecu ->
                report.append("Module: ${ecu.name}\n")
                report.append("Address: ${ecu.address}\n")
                report.append("Protocol: ${ecu.protocol}\n")
                report.append("Status: ${ecu.status}\n")
                ecu.firmwareVersion?.let { report.append("Firmware: $it\n") }
                report.append("\n")
            }
        }

        report.toString()
    }

    // Private helper methods

    private fun extractVehicleInfo(sessionJson: JSONObject): VehicleInfo {
        val vehicleInfoJson = sessionJson.optJSONObject("vehicle_information") ?: JSONObject()

        return VehicleInfo(
            manufacturer = vehicleInfoJson.optString("manufacturer", "Unknown"),
            brand = vehicleInfoJson.optString("brand", "Unknown"),
            model = vehicleInfoJson.optString("model", "Unknown"),
            modelYear = vehicleInfoJson.optInt("model_year", 0),
            engineType = vehicleInfoJson.optString("engine_type", "Unknown"),
            transmission = vehicleInfoJson.optString("transmission_type", "Unknown"),
            marketRegion = vehicleInfoJson.optString("market_region", "Unknown"),
            manufacturingPlant = vehicleInfoJson.optString("manufacturing_plant", "Unknown"),
            vehicleSpecs = parseKeyValueMap(vehicleInfoJson.optJSONObject("vehicle_specs"))
        )
    }

    private fun extractDiagnosticData(sessionJson: JSONObject): DiagnosticData {
        val diagnosticJson = sessionJson.optJSONObject("diagnostic_data") ?: JSONObject()

        return DiagnosticData(
            dtcCodes = parseDTCCodes(diagnosticJson.optJSONArray("dtc_codes")),
            liveDataParameters = parseLiveDataParameters(diagnosticJson.optJSONArray("live_data")),
            freezeFrameData = parseFreezeFrameData(diagnosticJson.optJSONArray("freeze_frame")),
            readinessMonitors = parseReadinessMonitors(diagnosticJson.optJSONObject("readiness_monitors")),
            milStatus = diagnosticJson.optString("mil_status", "Unknown"),
            ecuModules = parseECUModules(diagnosticJson.optJSONArray("ecu_modules"))
        )
    }

    private fun extractSessionData(sessionJson: JSONObject, sessionId: String): SessionData {
        val sessionInfoJson = sessionJson.optJSONObject("session_info") ?: JSONObject()

        return SessionData(
            sessionId = sessionId,
            timestamp = parseTimestamp(sessionInfoJson.optString("timestamp")),
            protocolUsed = sessionInfoJson.optString("protocol_used", "Unknown"),
            baudRate = sessionInfoJson.optString("baud_rate", "Unknown"),
            connectionQuality = sessionInfoJson.optString("connection_quality", "Unknown"),
            responseTime = sessionInfoJson.optLong("response_time", 0),
            scanDuration = sessionInfoJson.optLong("scan_duration", 0),
            customerInfo = parseKeyValueMap(sessionInfoJson.optJSONObject("customer_info"))
        )
    }

    private fun parseDTCCodes(codesArray: JSONArray?): List<MaxiSysDTC> {
        val dtcCodes = mutableListOf<MaxiSysDTC>()

        codesArray?.let { array ->
            for (i in 0 until array.length()) {
                val codeJson = array.getJSONObject(i)
                val dtc = MaxiSysDTC(
                    code = codeJson.optString("code", ""),
                    description = codeJson.optString("description", ""),
                    status = codeJson.optString("status", ""),
                    module = codeJson.optString("module", ""),
                    severity = codeJson.optString("severity", ""),
                    freezeFrame = parseKeyValueMap(codeJson.optJSONObject("freeze_frame")),
                    recommendations = parseStringArray(codeJson.optJSONArray("recommendations"))
                )
                dtcCodes.add(dtc)
            }
        }

        return dtcCodes
    }

    private fun parseLiveDataParameters(dataArray: JSONArray?): List<LiveDataParameter> {
        val parameters = mutableListOf<LiveDataParameter>()

        dataArray?.let { array ->
            for (i in 0 until array.length()) {
                val paramJson = array.getJSONObject(i)
                val param = LiveDataParameter(
                    pid = paramJson.optString("pid", ""),
                    name = paramJson.optString("name", ""),
                    value = paramJson.optString("value", ""),
                    unit = paramJson.optString("unit", ""),
                    minValue = paramJson.optString("min_value"),
                    maxValue = paramJson.optString("max_value"),
                    normalRange = paramJson.optString("normal_range"),
                    status = paramJson.optString("status", "")
                )
                parameters.add(param)
            }
        }

        return parameters
    }

    private fun parseFreezeFrameData(frameArray: JSONArray?): List<FreezeFrameData> {
        val freezeFrames = mutableListOf<FreezeFrameData>()

        frameArray?.let { array ->
            for (i in 0 until array.length()) {
                val frameJson = array.getJSONObject(i)
                val frame = FreezeFrameData(
                    dtcCode = frameJson.optString("dtc_code", ""),
                    frameNumber = frameJson.optInt("frame_number", 0),
                    parameters = parseKeyValueMap(frameJson.optJSONObject("parameters")),
                    timestamp = parseTimestamp(frameJson.optString("timestamp"))
                )
                freezeFrames.add(frame)
            }
        }

        return freezeFrames
    }

    private fun parseReadinessMonitors(monitorsJson: JSONObject?): Map<String, ReadinessStatus> {
        val monitors = mutableMapOf<String, ReadinessStatus>()

        monitorsJson?.let { json ->
            json.keys().forEach { key ->
                val status = json.optString(key, "NOT_SUPPORTED")
                monitors[key] = when (status.uppercase()) {
                    "READY" -> ReadinessStatus.READY
                    "NOT_READY" -> ReadinessStatus.NOT_READY
                    else -> ReadinessStatus.NOT_SUPPORTED
                }
            }
        }

        return monitors
    }

    private fun parseECUModules(modulesArray: JSONArray?): List<ECUModule> {
        val modules = mutableListOf<ECUModule>()

        modulesArray?.let { array ->
            for (i in 0 until array.length()) {
                val moduleJson = array.getJSONObject(i)
                val module = ECUModule(
                    name = moduleJson.optString("name", ""),
                    address = moduleJson.optString("address", ""),
                    protocol = moduleJson.optString("protocol", ""),
                    firmwareVersion = moduleJson.optString("firmware_version"),
                    hardwareVersion = moduleJson.optString("hardware_version"),
                    status = moduleJson.optString("status", ""),
                    supportedFunctions = parseStringArray(moduleJson.optJSONArray("supported_functions"))
                )
                modules.add(module)
            }
        }

        return modules
    }

    private fun parseVehicleFromJson(vehicleJson: JSONObject): Vehicle {
        return Vehicle(
            vin = vehicleJson.optString("vin", ""),
            make = vehicleJson.optString("make", ""),
            model = vehicleJson.optString("model", ""),
            year = vehicleJson.optInt("year", 0),
            engine = vehicleJson.optString("engine", ""),
            transmission = vehicleJson.optString("transmission"),
            driveType = vehicleJson.optString("drive_type")
        )
    }

    private fun parseKeyValueMap(json: JSONObject?): Map<String, String> {
        val map = mutableMapOf<String, String>()

        json?.let { obj ->
            obj.keys().forEach { key ->
                map[key] = obj.optString(key, "")
            }
        }

        return map
    }

    private fun parseStringArray(array: JSONArray?): List<String> {
        val list = mutableListOf<String>()

        array?.let { arr ->
            for (i in 0 until arr.length()) {
                list.add(arr.optString(i, ""))
            }
        }

        return list
    }

    private fun parseTimestamp(timestampStr: String): Date {
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            format.parse(timestampStr) ?: Date()
        } catch (e: Exception) {
            Date()
        }
    }
}
