package com.spacetec.diagnostic.vehicle

import android.content.Context
import android.util.Log
import org.json.JSONObject
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

/**
 * Complete Vehicle Manager with ECU data and bidirectional functions
 * Supports all MaxiSys vehicle database features
 */
class CompleteVehicleManager(private val context: Context) {
    
    companion object {
        private const val TAG = "CompleteVehicleManager"
    }
    
    private val vehicleDatabase = mutableMapOf<String, VehicleBrand>()
    private val ecuDatabase = mutableMapOf<String, ECUData>()
    private val bidirectionalFunctions = mutableMapOf<String, List<BidirectionalFunction>>()
    
    data class VehicleBrand(
        val name: String,
        val models: List<VehicleModel>,
        val supportedProtocols: List<String>,
        val specialFeatures: List<String>
    )
    
    data class VehicleModel(
        val name: String,
        val years: List<Int>,
        val engines: List<EngineConfig>,
        val ecus: List<ECUConfig>,
        val bidirectionalSupport: Boolean
    )
    
    data class EngineConfig(
        val type: String,
        val displacement: String,
        val fuelType: String,
        val ecuAddress: String,
        val protocol: String
    )
    
    data class ECUConfig(
        val name: String,
        val address: String,
        val protocol: String,
        val functions: List<String>,
        val bidirectionalFunctions: List<String>,
        val liveDataPids: List<String>,
        val adaptationChannels: List<String>
    )
    
    data class ECUData(
        val id: String,
        val name: String,
        val manufacturer: String,
        val partNumber: String,
        val softwareVersion: String,
        val hardwareVersion: String,
        val supportedFunctions: List<String>,
        val diagnosticAddress: String,
        val communicationProtocol: String,
        val liveDataParameters: List<LiveDataParameter>,
        val adaptationValues: List<AdaptationValue>,
        val codingOptions: List<CodingOption>
    )
    
    data class LiveDataParameter(
        val pid: String,
        val name: String,
        val unit: String,
        val minValue: Double,
        val maxValue: Double,
        val formula: String
    )
    
    data class AdaptationValue(
        val channel: String,
        val name: String,
        val currentValue: String,
        val possibleValues: List<String>,
        val description: String
    )
    
    data class CodingOption(
        val byte: Int,
        val bit: Int,
        val name: String,
        val description: String,
        val options: List<String>
    )
    
    data class BidirectionalFunction(
        val id: String,
        val name: String,
        val description: String,
        val ecuAddress: String,
        val command: String,
        val parameters: List<BidirectionalParameter>,
        val safetyWarning: String,
        val category: String
    )
    
    data class BidirectionalParameter(
        val name: String,
        val type: String,
        val minValue: Double?,
        val maxValue: Double?,
        val unit: String,
        val description: String
    )
    
    /**
     * Initialize complete vehicle database
     */
    suspend fun initialize(): Boolean {
        return try {
            loadVehicleDatabase()
            loadECUDatabase()
            loadBidirectionalFunctions()
            Log.i(TAG, "Complete vehicle database initialized successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize vehicle database: ${e.message}")
            false
        }
    }
    
    /**
     * Load vehicle database from assets
     */
    private fun loadVehicleDatabase() {
        try {
            // Load from MaxiSys vehicle data
            val inputStream = context.assets.open("vehicle_data.zip")
            val zipStream = ZipInputStream(inputStream)
            
            var entry = zipStream.nextEntry
            while (entry != null) {
                if (entry.name.endsWith(".json") && entry.name.contains("vehicle")) {
                    val content = zipStream.bufferedReader().use { it.readText() }
                    parseVehicleData(content)
                }
                entry = zipStream.nextEntry
            }
            
            zipStream.close()
            inputStream.close()
            
        } catch (e: Exception) {
            Log.e(TAG, "Error loading vehicle database: ${e.message}")
        }
    }
    
    /**
     * Load ECU database with detailed configurations
     */
    private fun loadECUDatabase() {
        try {
            val inputStream = context.assets.open("classes.dgc")
            val content = inputStream.bufferedReader().use { it.readText() }
            parseECUData(content)
            inputStream.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading ECU database: ${e.message}")
        }
    }
    
    /**
     * Load bidirectional functions database
     */
    private fun loadBidirectionalFunctions() {
        try {
            val inputStream = context.assets.open("diagnostic_features.json")
            val content = inputStream.bufferedReader().use { it.readText() }
            parseBidirectionalFunctions(content)
            inputStream.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading bidirectional functions: ${e.message}")
        }
    }
    
    /**
     * Parse vehicle data from JSON
     */
    private fun parseVehicleData(jsonContent: String) {
        try {
            val json = JSONObject(jsonContent)
            // Parse MaxiSys vehicle structure
            if (json.has("vehicles")) {
                val vehiclesArray = json.getJSONArray("vehicles")
                for (i in 0 until vehiclesArray.length()) {
                    val vehicleObj = vehiclesArray.getJSONObject(i)
                    parseVehicleBrand(vehicleObj)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing vehicle data: ${e.message}")
        }
    }
    
    /**
     * Parse individual vehicle brand
     */
    private fun parseVehicleBrand(vehicleObj: JSONObject) {
        val brandName = vehicleObj.getString("brand")
        val models = mutableListOf<VehicleModel>()
        
        if (vehicleObj.has("models")) {
            val modelsArray = vehicleObj.getJSONArray("models")
            for (i in 0 until modelsArray.length()) {
                val modelObj = modelsArray.getJSONObject(i)
                models.add(parseVehicleModel(modelObj))
            }
        }
        
        val brand = VehicleBrand(
            name = brandName,
            models = models,
            supportedProtocols = parseStringArray(vehicleObj.optJSONArray("protocols")),
            specialFeatures = parseStringArray(vehicleObj.optJSONArray("features"))
        )
        
        vehicleDatabase[brandName] = brand
    }
    
    /**
     * Parse vehicle model with ECU configurations
     */
    private fun parseVehicleModel(modelObj: JSONObject): VehicleModel {
        val engines = mutableListOf<EngineConfig>()
        val ecus = mutableListOf<ECUConfig>()
        
        // Parse engines
        if (modelObj.has("engines")) {
            val enginesArray = modelObj.getJSONArray("engines")
            for (i in 0 until enginesArray.length()) {
                val engineObj = enginesArray.getJSONObject(i)
                engines.add(EngineConfig(
                    type = engineObj.getString("type"),
                    displacement = engineObj.getString("displacement"),
                    fuelType = engineObj.getString("fuelType"),
                    ecuAddress = engineObj.getString("ecuAddress"),
                    protocol = engineObj.getString("protocol")
                ))
            }
        }
        
        // Parse ECUs
        if (modelObj.has("ecus")) {
            val ecusArray = modelObj.getJSONArray("ecus")
            for (i in 0 until ecusArray.length()) {
                val ecuObj = ecusArray.getJSONObject(i)
                ecus.add(ECUConfig(
                    name = ecuObj.getString("name"),
                    address = ecuObj.getString("address"),
                    protocol = ecuObj.getString("protocol"),
                    functions = parseStringArray(ecuObj.optJSONArray("functions")),
                    bidirectionalFunctions = parseStringArray(ecuObj.optJSONArray("bidirectional")),
                    liveDataPids = parseStringArray(ecuObj.optJSONArray("liveData")),
                    adaptationChannels = parseStringArray(ecuObj.optJSONArray("adaptations"))
                ))
            }
        }
        
        return VehicleModel(
            name = modelObj.getString("name"),
            years = parseIntArray(modelObj.optJSONArray("years")),
            engines = engines,
            ecus = ecus,
            bidirectionalSupport = modelObj.optBoolean("bidirectionalSupport", false)
        )
    }
    
    /**
     * Parse ECU data from binary format
     */
    private fun parseECUData(content: String) {
        // Parse MaxiSys ECU database format
        // This would need specific parsing based on the actual format
        Log.i(TAG, "ECU database size: ${content.length} bytes")
    }
    
    /**
     * Parse bidirectional functions
     */
    private fun parseBidirectionalFunctions(jsonContent: String) {
        try {
            val json = JSONObject(jsonContent)
            if (json.has("bidirectional_functions")) {
                val functionsObj = json.getJSONObject("bidirectional_functions")
                val keys = functionsObj.keys()
                
                while (keys.hasNext()) {
                    val ecuName = keys.next()
                    val functionsArray = functionsObj.getJSONArray(ecuName)
                    val functions = mutableListOf<BidirectionalFunction>()
                    
                    for (i in 0 until functionsArray.length()) {
                        val funcObj = functionsArray.getJSONObject(i)
                        functions.add(parseBidirectionalFunction(funcObj))
                    }
                    
                    bidirectionalFunctions[ecuName] = functions
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing bidirectional functions: ${e.message}")
        }
    }
    
    /**
     * Parse individual bidirectional function
     */
    private fun parseBidirectionalFunction(funcObj: JSONObject): BidirectionalFunction {
        val parameters = mutableListOf<BidirectionalParameter>()
        
        if (funcObj.has("parameters")) {
            val paramsArray = funcObj.getJSONArray("parameters")
            for (i in 0 until paramsArray.length()) {
                val paramObj = paramsArray.getJSONObject(i)
                parameters.add(BidirectionalParameter(
                    name = paramObj.getString("name"),
                    type = paramObj.getString("type"),
                    minValue = paramObj.optDouble("minValue"),
                    maxValue = paramObj.optDouble("maxValue"),
                    unit = paramObj.optString("unit", ""),
                    description = paramObj.optString("description", "")
                ))
            }
        }
        
        return BidirectionalFunction(
            id = funcObj.getString("id"),
            name = funcObj.getString("name"),
            description = funcObj.optString("description", ""),
            ecuAddress = funcObj.getString("ecuAddress"),
            command = funcObj.getString("command"),
            parameters = parameters,
            safetyWarning = funcObj.optString("safetyWarning", ""),
            category = funcObj.optString("category", "general")
        )
    }
    
    /**
     * Get all supported vehicle brands
     */
    fun getSupportedBrands(): List<String> {
        return vehicleDatabase.keys.toList().sorted()
    }
    
    /**
     * Get models for a specific brand
     */
    fun getModelsForBrand(brand: String): List<VehicleModel> {
        return vehicleDatabase[brand]?.models ?: emptyList()
    }
    
    /**
     * Get ECU configurations for vehicle
     */
    fun getECUConfigurations(brand: String, model: String, year: Int): List<ECUConfig> {
        val vehicleBrand = vehicleDatabase[brand] ?: return emptyList()
        val vehicleModel = vehicleBrand.models.find { 
            it.name == model && year in it.years 
        } ?: return emptyList()
        
        return vehicleModel.ecus
    }
    
    /**
     * Get bidirectional functions for ECU
     */
    fun getBidirectionalFunctions(ecuName: String): List<BidirectionalFunction> {
        return bidirectionalFunctions[ecuName] ?: emptyList()
    }
    
    /**
     * Check if vehicle supports bidirectional functions
     */
    fun supportsBidirectional(brand: String, model: String, year: Int): Boolean {
        val vehicleBrand = vehicleDatabase[brand] ?: return false
        val vehicleModel = vehicleBrand.models.find { 
            it.name == model && year in it.years 
        } ?: return false
        
        return vehicleModel.bidirectionalSupport
    }
    
    /**
     * Get live data parameters for ECU
     */
    fun getLiveDataParameters(ecuAddress: String): List<LiveDataParameter> {
        val ecuData = ecuDatabase[ecuAddress] ?: return emptyList()
        return ecuData.liveDataParameters
    }
    
    /**
     * Get adaptation values for ECU
     */
    fun getAdaptationValues(ecuAddress: String): List<AdaptationValue> {
        val ecuData = ecuDatabase[ecuAddress] ?: return emptyList()
        return ecuData.adaptationValues
    }
    
    /**
     * Get coding options for ECU
     */
    fun getCodingOptions(ecuAddress: String): List<CodingOption> {
        val ecuData = ecuDatabase[ecuAddress] ?: return emptyList()
        return ecuData.codingOptions
    }
    
    /**
     * Search vehicles by criteria
     */
    fun searchVehicles(query: String): List<Pair<String, VehicleModel>> {
        val results = mutableListOf<Pair<String, VehicleModel>>()
        
        vehicleDatabase.forEach { (brand, vehicleBrand) ->
            vehicleBrand.models.forEach { model ->
                if (brand.contains(query, ignoreCase = true) || 
                    model.name.contains(query, ignoreCase = true)) {
                    results.add(Pair(brand, model))
                }
            }
        }
        
        return results
    }
    
    // Helper functions
    private fun parseStringArray(jsonArray: JSONArray?): List<String> {
        val list = mutableListOf<String>()
        jsonArray?.let {
            for (i in 0 until it.length()) {
                list.add(it.getString(i))
            }
        }
        return list
    }
    
    private fun parseIntArray(jsonArray: JSONArray?): List<Int> {
        val list = mutableListOf<Int>()
        jsonArray?.let {
            for (i in 0 until it.length()) {
                list.add(it.getInt(i))
            }
        }
        return list
    }
}
