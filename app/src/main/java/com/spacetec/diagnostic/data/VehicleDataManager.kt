package com.spacetec.diagnostic.data

import android.content.Context
import android.util.Log
import com.spacetec.diagnostic.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class VehicleDataManager(private val context: Context) {

    companion object {
        private const val TAG = "VehicleDataManager"
    }

    private val vehicleConfigs = mutableMapOf<String, VehicleConfig>()
    private val dtcDefinitions = mutableMapOf<String, DTCDefinition>()
    private var cvLinkData: CVLinkData? = null

    data class VehicleConfig(
        val make: String,
        val model: String,
        val years: List<Int>,
        val engineTypes: List<String>,
        val modules: List<ModuleConfig>,
        val protocols: List<String>
    )

    data class ModuleConfig(
        val name: String,
        val address: String,
        val protocol: String,
        val supportedFunctions: List<String>
    )

    data class DTCDefinition(
        val code: String,
        val description: String,
        val symptoms: List<String>,
        val causes: List<String>,
        val solutions: List<String>
    )

    data class CVLinkData(
        val vehicles: Map<String, List<String>>, // Make -> Models
        val protocols: Map<String, String>,
        val specialFunctions: Map<String, List<String>>
    )

    suspend fun initialize() = withContext(Dispatchers.IO) {
        try {
            loadCVLinkData()
            loadVehicleConfigs()
            loadODIConfigurations()
            loadADASRelations()
            loadImmoData()
            mergeDuplicateBrands()
            Log.i(TAG, "Vehicle data initialized successfully - Total brands: ${cvLinkData?.vehicles?.size ?: 0}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize vehicle data", e)
        }
    }

    private fun loadCVLinkData() {
        val vehicles = mutableMapOf<String, MutableList<String>>()
        val protocols = mutableMapOf<String, String>()

        // First, load all available brand logos to get the complete list
        try {
            val brandImages = context.assets.list("Scan/all_img/basic") ?: emptyArray()
            brandImages.forEach { fileName ->
                if (fileName.endsWith(".png") && !fileName.contains("_")) {
                    val brandName = fileName.removeSuffix(".png")
                    val formattedName = formatBrandName(brandName)
                    if (formattedName.isNotBlank()) {
                        vehicles[formattedName] = mutableListOf()
                    }
                }
            }
            Log.i(TAG, "Found ${vehicles.size} vehicle brands from image assets")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load brand images", e)
        }

        // Try to load CVLink for additional data
        try {
            context.assets.open("Scan/Config/CVLink.xml").use { inputStream ->
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(inputStream, null)

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG && parser.name == "Protocol") {
                        val id = parser.getAttributeValue(null, "id")
                        val name = parser.getAttributeValue(null, "name")
                        if (id != null && name != null) {
                            protocols[id] = name
                        }
                    }
                    eventType = parser.next()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load CVLink data", e)
        }

        cvLinkData = CVLinkData(
            vehicles = vehicles,
            protocols = protocols,
            specialFunctions = emptyMap()
        )

        Log.i(TAG, "Total vehicles loaded: ${vehicles.size}")
    }

    private fun formatBrandName(fileName: String): String {
        return when (fileName.lowercase()) {
            "abarth" -> "Abarth"
            "acura" -> "Acura"
            "alfa", "alfaromeo" -> "Alfa Romeo"
            "alpina" -> "Alpina"
            "astonmartin" -> "Aston Martin"
            "audi" -> "Audi"
            "bentley" -> "Bentley"
            "benz" -> "Mercedes-Benz"
            "bmw" -> "BMW"
            "buick" -> "Buick"
            "byd" -> "BYD"
            "cadillac" -> "Cadillac"
            "changan" -> "Changan"
            "chevrolet" -> "Chevrolet"
            "chrysler" -> "Chrysler"
            "citroen" -> "Citroen"
            "dacia" -> "Dacia"
            "daewoo" -> "Daewoo"
            "daihatsu" -> "Daihatsu"
            "dodge" -> "Dodge"
            "ferrari" -> "Ferrari"
            "fiat" -> "Fiat"
            "ford" -> "Ford"
            "geely" -> "Geely"
            "gm" -> "GM"
            "gmc" -> "GMC"
            "greatwall" -> "Great Wall"
            "haval" -> "Haval"
            "holden" -> "Holden"
            "honda" -> "Honda"
            "hummer" -> "Hummer"
            "hyundai" -> "Hyundai"
            "infiniti" -> "Infiniti"
            "isuzu" -> "Isuzu"
            "iveco" -> "Iveco"
            "jac" -> "JAC"
            "jaguar" -> "Jaguar"
            "jeep" -> "Jeep"
            "kia" -> "Kia"
            "lada" -> "Lada"
            "lamborghini" -> "Lamborghini"
            "lancia" -> "Lancia"
            "landrover" -> "Land Rover"
            "lexus" -> "Lexus"
            "lifan" -> "Lifan"
            "lincoln" -> "Lincoln"
            "lotus" -> "Lotus"
            "mahindra" -> "Mahindra"
            "maserati" -> "Maserati"
            "maybach" -> "Maybach"
            "mazda" -> "Mazda"
            "mclaren" -> "McLaren"
            "mercury" -> "Mercury"
            "mg" -> "MG"
            "mini" -> "Mini"
            "mitsubishi" -> "Mitsubishi"
            "nissan" -> "Nissan"
            "opel" -> "Opel"
            "peugeot" -> "Peugeot"
            "pontiac" -> "Pontiac"
            "porsche" -> "Porsche"
            "proton" -> "Proton"
            "renault" -> "Renault"
            "rollsroyce" -> "Rolls-Royce"
            "rover" -> "Rover"
            "saab" -> "Saab"
            "saturn" -> "Saturn"
            "scion" -> "Scion"
            "seat" -> "Seat"
            "skoda" -> "Skoda"
            "smart" -> "Smart"
            "ssangyong" -> "SsangYong"
            "subaru" -> "Subaru"
            "suzuki" -> "Suzuki"
            "tata" -> "Tata"
            "tesla" -> "Tesla"
            "toyota" -> "Toyota"
            "vauxhall" -> "Vauxhall"
            "volvo" -> "Volvo"
            "vw", "volkswagen" -> "Volkswagen"
            else -> ""
        }
    }

    private fun loadVehicleConfigs() {
        // Load vehicle configurations from assets
        val regions = listOf("USA", "Europe", "Asia", "Domestic")

        for (region in regions) {
            try {
                val assetPath = "Scan/Vehicle/$region/init.xml"
                if (assetExists(assetPath)) {
                    loadVehicleConfigFromXml(assetPath, region)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load vehicle config for $region", e)
            }
        }
    }

    private fun loadVehicleConfigFromXml(assetPath: String, region: String) {
        try {
            context.assets.open(assetPath).use { inputStream ->
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(inputStream, null)

                var eventType = parser.eventType
                var currentMake: String? = null
                var currentModel: String? = null
                var inVehicleTag = false

                while (eventType != XmlPullParser.END_DOCUMENT) {
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "Vehicle" -> {
                                    inVehicleTag = true
                                    currentMake = parser.getAttributeValue(null, "make")
                                        ?: parser.getAttributeValue(null, "brand")
                                        ?: parser.getAttributeValue(null, "manufacturer")
                                    currentModel = parser.getAttributeValue(null, "model")
                                        ?: parser.getAttributeValue(null, "name")
                                }
                                "Make", "Brand", "Manufacturer" -> {
                                    if (inVehicleTag && parser.next() == XmlPullParser.TEXT) {
                                        currentMake = parser.text.trim()
                                    }
                                }
                                "Model", "Name" -> {
                                    if (inVehicleTag && parser.next() == XmlPullParser.TEXT) {
                                        currentModel = parser.text.trim()
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "Vehicle" && inVehicleTag) {
                                if (!currentMake.isNullOrBlank() && !currentModel.isNullOrBlank()) {
                                    val formattedMake = formatBrandName(currentMake)
                                    if (formattedMake.isNotBlank()) {
                                        val vehicles = (cvLinkData?.vehicles as? MutableMap<String, MutableList<String>>) ?: mutableMapOf()
                                        val models = vehicles.getOrPut(formattedMake) { mutableListOf() }
                                        if (!models.contains(currentModel)) {
                                            models.add(currentModel)
                                        }
                                        Log.d(TAG, "Added vehicle from XML: $formattedMake - $currentModel")
                                    }
                                }
                                inVehicleTag = false
                                currentMake = null
                                currentModel = null
                            }
                        }
                    }
                    eventType = parser.next()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse vehicle XML: $assetPath", e)
        }
    }

    private fun loadADASRelations() {
        try {
            context.assets.open("Scan/Config/adas_veh_relation.json").use { inputStream ->
                val json = inputStream.bufferedReader().use { it.readText() }
                val jsonObject = JSONObject(json)

                val vehicles = (cvLinkData?.vehicles as? MutableMap<String, MutableList<String>>) ?: mutableMapOf()

                // Parse ADAS vehicle relations
                val iterator = jsonObject.keys()
                while (iterator.hasNext()) {
                    val key = iterator.next()
                    val vehicleData = jsonObject.optJSONObject(key) ?: jsonObject.optJSONArray(key)

                    if (vehicleData != null) {
                        // Extract brand and model info from the key or data
                        val parts = key.split("_", "-", " ")
                        if (parts.isNotEmpty()) {
                            val brandName = formatBrandName(parts[0])
                            if (brandName.isNotBlank()) {
                                val models = vehicles.getOrPut(brandName) { mutableListOf() }
                                if (parts.size > 1 && !models.contains(parts[1])) {
                                    models.add(parts[1])
                                }
                            }
                        }
                    }
                }
                Log.i(TAG, "Loaded ADAS relations for ${jsonObject.length()} entries")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load ADAS relations", e)
        }
    }

    private fun loadImmoData() {
        try {
            context.assets.open("Scan/Config/immo_car.json").use { inputStream ->
                val json = inputStream.bufferedReader().use { it.readText() }
                val jsonObject = JSONObject(json)

                val vehicles = (cvLinkData?.vehicles as? MutableMap<String, MutableList<String>>) ?: mutableMapOf()

                // Parse immobilizer data and extract vehicle info
                val iterator = jsonObject.keys()
                while (iterator.hasNext()) {
                    val brandKey = iterator.next()
                    val brandData = jsonObject.optJSONObject(brandKey) ?: jsonObject.optJSONArray(brandKey)

                    if (brandData != null) {
                        val brandName = formatBrandName(brandKey)
                        if (brandName.isNotBlank()) {
                            vehicles.getOrPut(brandName) { mutableListOf() }

                            // If it's a JSONObject, check for model data
                            if (brandData is JSONObject) {
                                val modelIterator = brandData.keys()
                                while (modelIterator.hasNext()) {
                                    val modelKey = modelIterator.next()
                                    val models = vehicles[brandName]!!
                                    if (!models.contains(modelKey)) {
                                        models.add(modelKey)
                                    }
                                }
                            }
                        }
                    }
                }
                Log.i(TAG, "Loaded immobilizer data for ${jsonObject.length()} brands")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load immobilizer data", e)
        }
    }

    private fun loadODIConfigurations() {
        val odiPath = "odi_configurations"
        try {
            val odiFiles = context.assets.list(odiPath) ?: emptyArray()
            val vehicles = (cvLinkData?.vehicles as? MutableMap<String, MutableList<String>>) ?: mutableMapOf()

            for (file in odiFiles) {
                if (file.endsWith(".json")) {
                    try {
                        context.assets.open("$odiPath/$file").use { inputStream ->
                            val json = inputStream.bufferedReader().use { it.readText() }
                            val jsonObject = JSONObject(json)

                            // Extract brand from filename
                            val brandFromFile = file.replace(".json", "").replace("_", " ")
                            val brandName = formatBrandName(brandFromFile)

                            // Parse platforms and vehicles
                            val platforms = jsonObject.optJSONArray("platforms")
                            if (platforms != null) {
                                for (i in 0 until platforms.length()) {
                                    val platform = platforms.optJSONObject(i)
                                    if (platform != null) {
                                        val platformVehicles = platform.optJSONArray("vehicles")
                                        if (platformVehicles != null) {
                                            for (j in 0 until platformVehicles.length()) {
                                                val vehicle = platformVehicles.optJSONObject(j)
                                                if (vehicle != null) {
                                                    val model = vehicle.optString("model")
                                                        ?: vehicle.optString("name")
                                                        ?: vehicle.optString("vehicle_name")

                                                    if (model.isNotBlank()) {
                                                        val models = vehicles.getOrPut(brandName) { mutableListOf() }
                                                        if (!models.contains(model)) {
                                                            models.add(model)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Also check for direct vehicle arrays
                            val directVehicles = jsonObject.optJSONArray("vehicles")
                            if (directVehicles != null) {
                                for (i in 0 until directVehicles.length()) {
                                    val vehicle = directVehicles.optJSONObject(i)
                                        ?: directVehicles.optString(i)

                                    if (vehicle is JSONObject) {
                                        val model = vehicle.optString("model")
                                            ?: vehicle.optString("name")
                                        if (model.isNotBlank()) {
                                            val models = vehicles.getOrPut(brandName) { mutableListOf() }
                                            if (!models.contains(model)) {
                                                models.add(model)
                                            }
                                        }
                                    } else if (vehicle is String && vehicle.isNotBlank()) {
                                        val models = vehicles.getOrPut(brandName) { mutableListOf() }
                                        if (!models.contains(vehicle)) {
                                            models.add(vehicle)
                                        }
                                    }
                                }
                            }

                            Log.d(TAG, "Loaded ODI config: $file - ${vehicles[brandName]?.size ?: 0} models")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to load ODI file: $file", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to access ODI configurations directory", e)
        }
    }

    private fun mergeDuplicateBrands() {
        val vehicles = (cvLinkData?.vehicles as? MutableMap<String, MutableList<String>>) ?: return
        val brandMapping = mapOf(
            "VOLKSWAGEN" to "Volkswagen",
            "VW" to "Volkswagen",
            "MERCEDES-BENZ" to "Mercedes Benz",
            "MERCEDES BENZ" to "Mercedes Benz",
            "MERCEDES" to "Mercedes Benz",
            "BMW" to "BMW",
            "AUDI" to "Audi",
            "PORSCHE" to "Porsche",
            "FORD" to "Ford",
            "CHEVROLET" to "Chevrolet",
            "CHEVY" to "Chevrolet",
            "TOYOTA" to "Toyota",
            "HONDA" to "Honda",
            "NISSAN" to "Nissan",
            "MAZDA" to "Mazda",
            "HYUNDAI" to "Hyundai",
            "KIA" to "Kia",
            "CHRYSLER" to "Chrysler",
            "DODGE" to "Dodge",
            "JEEP" to "Jeep",
            "RAM" to "Ram",
            "GMC" to "GMC",
            "CADILLAC" to "Cadillac",
            "BUICK" to "Buick",
            "LINCOLN" to "Lincoln",
            "VOLVO" to "Volvo",
            "SUBARU" to "Subaru",
            "MITSUBISHI" to "Mitsubishi",
            "LEXUS" to "Lexus",
            "INFINITI" to "Infiniti",
            "ACURA" to "Acura",
            "GENESIS" to "Genesis",
            "TESLA" to "Tesla",
            "LAND ROVER" to "Land Rover",
            "LANDROVER" to "Land Rover",
            "JAGUAR" to "Jaguar",
            "MINI" to "Mini",
            "FIAT" to "Fiat",
            "ALFA ROMEO" to "Alfa Romeo",
            "ALFAROMEO" to "Alfa Romeo",
            "MASERATI" to "Maserati",
            "FERRARI" to "Ferrari",
            "LAMBORGHINI" to "Lamborghini",
            "BENTLEY" to "Bentley",
            "ROLLS-ROYCE" to "Rolls Royce",
            "ROLLS ROYCE" to "Rolls Royce",
            "ASTON MARTIN" to "Aston Martin",
            "ASTONMARTIN" to "Aston Martin",
            "PEUGEOT" to "Peugeot",
            "CITROEN" to "Citroen",
            "RENAULT" to "Renault",
            "OPEL" to "Opel",
            "VAUXHALL" to "Vauxhall",
            "SEAT" to "Seat",
            "SKODA" to "Skoda",
            "SMART" to "Smart",
            "SUZUKI" to "Suzuki",
            "ISUZU" to "Isuzu",
            "DAIHATSU" to "Daihatsu",
            "SCION" to "Scion",
            "PONTIAC" to "Pontiac",
            "SATURN" to "Saturn",
            "HUMMER" to "Hummer",
            "SAAB" to "Saab",
            "GEO" to "Geo",
            "PLYMOUTH" to "Plymouth",
            "OLDSMOBILE" to "Oldsmobile",
            "MERCURY" to "Mercury"
        )

        // Create a new map with merged brands
        val mergedVehicles = mutableMapOf<String, MutableList<String>>()

        for ((brand, models) in vehicles) {
            val normalizedBrand = brand.uppercase().trim()
            val canonicalBrand = brandMapping[normalizedBrand] ?: brand

            val mergedModels = mergedVehicles.getOrPut(canonicalBrand) { mutableListOf() }
            for (model in models) {
                if (!mergedModels.contains(model)) {
                    mergedModels.add(model)
                }
            }
        }

        // Sort models for each brand
        mergedVehicles.forEach { (_, models) ->
            models.sort()
        }

        // Update cvLinkData with merged data
        cvLinkData = cvLinkData?.copy(vehicles = mergedVehicles)

        Log.i(TAG, "Merged duplicate brands: ${vehicles.size} -> ${mergedVehicles.size} unique brands")
    }

    private fun assetExists(path: String): Boolean {
        return try {
            context.assets.open(path).close()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getSupportedMakes(): List<String> {
        val makes = cvLinkData?.vehicles?.keys?.sorted() ?: emptyList()
        Log.d(TAG, "getSupportedMakes returning ${makes.size} brands")
        return makes
    }

    fun getModelsForMake(make: String): List<String> {
        return cvLinkData?.vehicles?.get(make)?.sorted() ?: emptyList()
    }

    fun getVehicleConfig(make: String, model: String, year: Int): VehicleConfig? {
        val key = "$make-$model-$year"
        return vehicleConfigs[key]
    }

    fun getDTCDefinition(code: String): DTCDefinition? {
        // First check if we have it in our definitions
        dtcDefinitions[code]?.let { return it }

        // If not, create a basic definition
        return when {
            code.startsWith("P0") -> DTCDefinition(
                code = code,
                description = "Powertrain - Generic OBD-II code",
                symptoms = listOf("Check Engine Light"),
                causes = listOf("Various causes - scan for specific information"),
                solutions = listOf("Diagnose with live data and freeze frame")
            )
            code.startsWith("P1") -> DTCDefinition(
                code = code,
                description = "Powertrain - Manufacturer specific",
                symptoms = listOf("Check Engine Light"),
                causes = listOf("Manufacturer specific - check service manual"),
                solutions = listOf("Refer to manufacturer documentation")
            )
            code.startsWith("C") -> DTCDefinition(
                code = code,
                description = "Chassis code",
                symptoms = listOf("ABS/Traction/Stability light"),
                causes = listOf("Chassis system fault"),
                solutions = listOf("Check chassis control modules")
            )
            code.startsWith("B") -> DTCDefinition(
                code = code,
                description = "Body code",
                symptoms = listOf("Body system malfunction"),
                causes = listOf("Body control module fault"),
                solutions = listOf("Check body control systems")
            )
            code.startsWith("U") -> DTCDefinition(
                code = code,
                description = "Network communication code",
                symptoms = listOf("Communication error"),
                causes = listOf("CAN bus or module communication fault"),
                solutions = listOf("Check wiring and module connections")
            )
            else -> null
        }
    }

    fun getSpecialFunctions(make: String, model: String): List<ServiceFunction> {
        val functions = mutableListOf<ServiceFunction>()

        // Add common functions
        functions.addAll(
            listOf(
                ServiceFunction(
                    id = "oil_reset",
                    name = "Oil Service Reset",
                    description = "Reset oil service indicator",
                    module = "PCM",
                    category = ServiceCategory.RESET
                ),
                ServiceFunction(
                    id = "dpf_regen",
                    name = "DPF Regeneration",
                    description = "Diesel Particulate Filter regeneration",
                    module = "PCM",
                    category = ServiceCategory.SPECIAL_FUNCTION
                ),
                ServiceFunction(
                    id = "throttle_adapt",
                    name = "Throttle Adaptation",
                    description = "Electronic throttle body adaptation",
                    module = "PCM",
                    category = ServiceCategory.ADAPTATION
                ),
                ServiceFunction(
                    id = "abs_bleed",
                    name = "ABS Bleed",
                    description = "ABS brake bleeding procedure",
                    module = "ABS",
                    category = ServiceCategory.SPECIAL_FUNCTION
                ),
                ServiceFunction(
                    id = "tpms_relearn",
                    name = "TPMS Relearn",
                    description = "Tire Pressure Monitoring System relearn",
                    module = "BCM",
                    category = ServiceCategory.CALIBRATION
                )
            )
        )

        return functions
    }

    fun getProtocolForVehicle(make: String, model: String, year: Int): Protocol {
        // Determine protocol based on vehicle year and make
        return when {
            year >= 2008 -> Protocol.ISO15765_4_CAN
            year >= 2004 && (make == "Ford" || make == "Mazda") -> Protocol.ISO15765_4_CAN
            year >= 2003 && make == "Toyota" -> Protocol.ISO14230_4_KWP2000
            year >= 1996 && make == "GM" -> Protocol.SAE_J1850_VPW
            year >= 1996 && make == "Ford" -> Protocol.SAE_J1850_PWM
            else -> Protocol.ISO9141_2
        }
    }
}
