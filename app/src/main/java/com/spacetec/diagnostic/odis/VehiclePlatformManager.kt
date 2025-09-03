package com.spacetec.diagnostic.odis

import android.content.Context
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject

/**
 * Vehicle Platform Manager based on ODIS Engineering 14.1 analysis
 * Manages vehicle platform identification and diagnostic service mapping
 */
class VehiclePlatformManager(private val context: Context) {

    data class VehiclePlatform(
        val code: String,
        val description: String,
        val vehicles: List<String>,
        val years: List<Int>,
        val regions: List<String>,
        val diagnosticServices: List<DiagnosticService>
    )

    data class DiagnosticService(
        val name: String,
        val id: String,
        val protocols: List<String>
    )

    data class ManufacturerConfig(
        val manufacturer: String,
        val platforms: List<VehiclePlatform>
    )

    companion object {
        private const val ASSETS_CONFIG_PATH = "odi_configurations"

        // Platform identification patterns from ODIS analysis
        private val PLATFORM_PATTERNS = mapOf(
            "AU21X" to listOf("A1", "Q3"),
            "AU27X" to listOf("A1"),
            "AU35X" to listOf("A3", "TT", "R8"),
            "AU37X" to listOf("A3", "Q2", "TT", "Q3"),
            "AU38X" to listOf("A3", "Q6"),
            "AU48X" to listOf("A4", "A5", "Q5"),
            "AU49X" to listOf("A4", "A5", "Q5"),
            "AU56X" to listOf("A6", "Q7"),
            "AU57X" to listOf("A6", "A7"),
            "AU58X" to listOf("Q8", "A6", "A7", "e-tron", "e-tron GT"),
            "AU64X" to listOf("A8"),
            "AU65X" to listOf("A8"),
            "AU73X" to listOf("Q7"),
            "AU724" to listOf("R8"),
            "AUE31" to listOf("Q4", "Q5 e-tron"),
            "AUE41" to listOf("Q6 e-tron")
        )

        // VIN-based manufacturer identification
        private val VIN_MANUFACTURER_CODES = mapOf(
            "WAU" to "AUDI",
            "WVW" to "VOLKSWAGEN",
            "WBA" to "BMW",
            "WBS" to "BMW",
            "WDD" to "MERCEDES-BENZ",
            "WME" to "MERCEDES-BENZ",
            "TMB" to "SKODA",
            "VSS" to "SEAT"
        )
    }

    private val manufacturerConfigs = mutableMapOf<String, ManufacturerConfig>()

    init {
        loadManufacturerConfigurations()
    }

    /**
     * Load manufacturer configurations from assets
     */
    private fun loadManufacturerConfigurations() {
        try {
            val configFiles = context.assets.list(ASSETS_CONFIG_PATH) ?: return

            for (configFile in configFiles) {
                if (configFile.endsWith(".json")) {
                    val configContent = context.assets.open("$ASSETS_CONFIG_PATH/$configFile")
                        .bufferedReader().use { it.readText() }

                    val config = parseManufacturerConfig(configContent)
                    manufacturerConfigs[config.manufacturer] = config
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /**
     * Parse manufacturer configuration from JSON
     */
    private fun parseManufacturerConfig(jsonContent: String): ManufacturerConfig {
        val jsonObj = JSONObject(jsonContent)
        val manufacturer = jsonObj.getString("manufacturer")
        val platforms = mutableListOf<VehiclePlatform>()

        val platformsArray = jsonObj.getJSONArray("platforms")
        for (i in 0 until platformsArray.length()) {
            val platformObj = platformsArray.getJSONObject(i)

            val code = platformObj.getString("code")
            val description = platformObj.getString("description")
            val vehicles = jsonArrayToStringList(platformObj.getJSONArray("vehicles"))
            val years = jsonArrayToIntList(platformObj.getJSONArray("years"))
            val regions = jsonArrayToStringList(platformObj.getJSONArray("regions"))

            val diagnosticServices = mutableListOf<DiagnosticService>()
            val servicesArray = platformObj.getJSONArray("diagnostic_services")
            for (j in 0 until servicesArray.length()) {
                val serviceObj = servicesArray.getJSONObject(j)
                val serviceName = serviceObj.getString("name")
                val serviceId = serviceObj.getString("id")
                val protocols = jsonArrayToStringList(serviceObj.getJSONArray("protocols"))

                diagnosticServices.add(DiagnosticService(serviceName, serviceId, protocols))
            }

            platforms.add(VehiclePlatform(code, description, vehicles, years, regions, diagnosticServices))
        }

        return ManufacturerConfig(manufacturer, platforms)
    }

    /**
     * Identify vehicle platform from VIN
     */
    fun identifyPlatformFromVIN(vin: String): VehiclePlatform? {
        if (vin.length != 17) return null

        // Extract manufacturer from VIN
        val wmi = vin.substring(0, 3)
        val manufacturer = VIN_MANUFACTURER_CODES[wmi] ?: return null

        // Get manufacturer config
        val config = manufacturerConfigs[manufacturer] ?: return null

        // Extract model year and model info
        val modelYear = decodeModelYear(vin[9])
        val modelInfo = extractModelInfo(vin)

        // Find matching platform
        return config.platforms.find { platform ->
            platform.years.contains(modelYear) && platform.vehicles.any { vehicle ->
                modelInfo.contains(
                    vehicle,
                    ignoreCase = true
                )
            }
        }
    }

    /**
     * Get available diagnostic services for a platform
     */
    fun getAvailableServices(platform: VehiclePlatform): List<DiagnosticService> {
        return platform.diagnosticServices
    }

    /**
     * Get all platforms for a manufacturer
     */
    fun getPlatformsForManufacturer(manufacturer: String): List<VehiclePlatform> {
        return manufacturerConfigs[manufacturer]?.platforms ?: emptyList()
    }

    /**
     * Search platforms by vehicle model
     */
    fun searchPlatformsByVehicle(vehicleModel: String): List<VehiclePlatform> {
        val results = mutableListOf<VehiclePlatform>()

        manufacturerConfigs.values.forEach { config ->
            config.platforms.forEach { platform ->
                if (platform.vehicles.any { it.contains(vehicleModel, ignoreCase = true) }) {
                    results.add(platform)
                }
            }
        }

        return results
    }

    /**
     * Get platform configuration for diagnostic operations
     */
    fun getPlatformConfig(platformCode: String): VehiclePlatform? {
        manufacturerConfigs.values.forEach { config ->
            config.platforms.forEach { platform ->
                if (platform.code == platformCode) {
                    return platform
                }
            }
        }
        return null
    }

    /**
     * Decode model year from VIN character
     */
    private fun decodeModelYear(yearChar: Char): Int {
        return when (yearChar) {
            'A' -> 2010
            'B' -> 2011
            'C' -> 2012
            'D' -> 2013
            'E' -> 2014
            'F' -> 2015
            'G' -> 2016
            'H' -> 2017
            'J' -> 2018
            'K' -> 2019
            'L' -> 2020
            'M' -> 2021
            'N' -> 2022
            'P' -> 2023
            else -> 2020 // Default fallback
        }
    }

    /**
     * Extract model information from VIN
     */
    private fun extractModelInfo(vin: String): String {
        // Basic model extraction logic - can be enhanced
        val vds = vin.substring(3, 9)
        return vds
    }

    /**
     * Helper functions for JSON parsing
     */
    private fun jsonArrayToStringList(jsonArray: JSONArray): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getString(i))
        }
        return list
    }

    private fun jsonArrayToIntList(jsonArray: JSONArray): List<Int> {
        val list = mutableListOf<Int>()
        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getInt(i))
        }
        return list
    }

    /**
     * Enhanced VIN decoding with ODIS platform mapping
     */
    fun decodeVINWithPlatform(vin: String): Map<String, String> {
        val result = mutableMapOf<String, String>()

        if (vin.length == 17) {
            val wmi = vin.substring(0, 3)
            val manufacturer = VIN_MANUFACTURER_CODES[wmi] ?: "Unknown"
            val modelYear = decodeModelYear(vin[9])
            val platform = identifyPlatformFromVIN(vin)

            result["VIN"] = vin
            result["Manufacturer"] = manufacturer
            result["Model Year"] = modelYear.toString()
            result["Platform Code"] = platform?.code ?: "Unknown"
            result["Platform Description"] = platform?.description ?: "Unknown"
            result["Supported Vehicles"] = platform?.vehicles?.joinToString(", ") ?: "Unknown"
            result["Diagnostic Services"] = platform?.diagnosticServices?.size?.toString() ?: "0"
        }

        return result
    }
}
