package com.spacetec.diagnostic.maxisys.models

/**
 * Data class representing a vehicle model in the MaxiSys diagnostic system
 */
data class MaxiSysModel(
    val id: String,
    val name: String,
    val yearRange: String,
    val engineType: String = "",
    val transmissionType: String = "",
    val driveType: String = "",
    val fuelType: String = "",
    val displacement: String = "",
    val power: String = "",
    val torque: String = "",
    val vin: String = "",
    val ecuList: List<String> = emptyList(),
    val supportedSystems: List<String> = emptyList(),
    val diagnosticProtocol: String = "",
    val imageUrl: String = ""
) {
    /**
     * Get a display name with year range
     */
    fun getDisplayName(): String {
        return "$name ($yearRange)"
    }

    /**
     * Get engine description
     */
    fun getEngineDescription(): String {
        return buildString {
            if (engineType.isNotEmpty()) append(engineType)
            if (displacement.isNotEmpty()) {
                if (isNotEmpty()) append(" ")
                append(displacement)
            }
            if (fuelType.isNotEmpty()) {
                if (isNotEmpty()) append(" ")
                append(fuelType)
            }
        }
    }

    /**
     * Check if this model supports a specific system
     */
    fun supportsSystem(system: String): Boolean {
        return supportedSystems.contains(system)
    }

    /**
     * Get technical specifications as a map
     */
    fun getTechnicalSpecs(): Map<String, String> {
        return buildMap {
            if (engineType.isNotEmpty()) put("Engine Type", engineType)
            if (displacement.isNotEmpty()) put("Displacement", displacement)
            if (power.isNotEmpty()) put("Power", power)
            if (torque.isNotEmpty()) put("Torque", torque)
            if (transmissionType.isNotEmpty()) put("Transmission", transmissionType)
            if (driveType.isNotEmpty()) put("Drive Type", driveType)
            if (fuelType.isNotEmpty()) put("Fuel Type", fuelType)
            if (diagnosticProtocol.isNotEmpty()) put("Protocol", diagnosticProtocol)
        }
    }
}

/**
 * Common vehicle models for testing and demo purposes
 */
object MaxiSysModelData {
    val sampleModels = listOf(
        // Toyota models
        MaxiSysModel(
            id = "toy_camry_2018_2023",
            name = "Camry",
            yearRange = "2018-2023",
            engineType = "2.5L I4",
            transmissionType = "8-Speed Automatic",
            driveType = "FWD",
            fuelType = "Gasoline",
            displacement = "2487cc",
            power = "203 HP",
            torque = "184 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "BCM", "TPMS"),
            diagnosticProtocol = "CAN"
        ),
        MaxiSysModel(
            id = "toy_corolla_2019_2023",
            name = "Corolla",
            yearRange = "2019-2023",
            engineType = "1.8L I4",
            transmissionType = "CVT",
            driveType = "FWD",
            fuelType = "Gasoline",
            displacement = "1798cc",
            power = "139 HP",
            torque = "126 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "BCM"),
            diagnosticProtocol = "CAN"
        ),

        // Honda models
        MaxiSysModel(
            id = "hon_civic_2016_2021",
            name = "Civic",
            yearRange = "2016-2021",
            engineType = "1.5L Turbo I4",
            transmissionType = "CVT",
            driveType = "FWD",
            fuelType = "Gasoline",
            displacement = "1498cc",
            power = "174 HP",
            torque = "162 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "VSA", "TPMS"),
            diagnosticProtocol = "CAN"
        ),
        MaxiSysModel(
            id = "hon_accord_2018_2023",
            name = "Accord",
            yearRange = "2018-2023",
            engineType = "1.5L Turbo I4",
            transmissionType = "10-Speed Automatic",
            driveType = "FWD",
            fuelType = "Gasoline",
            displacement = "1498cc",
            power = "192 HP",
            torque = "192 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "VSA", "ACC"),
            diagnosticProtocol = "CAN"
        ),

        // Ford models
        MaxiSysModel(
            id = "ford_f150_2015_2020",
            name = "F-150",
            yearRange = "2015-2020",
            engineType = "3.5L EcoBoost V6",
            transmissionType = "10-Speed Automatic",
            driveType = "4WD",
            fuelType = "Gasoline",
            displacement = "3497cc",
            power = "375 HP",
            torque = "470 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "BCM", "4WD"),
            diagnosticProtocol = "CAN"
        ),
        MaxiSysModel(
            id = "ford_mustang_2015_2023",
            name = "Mustang",
            yearRange = "2015-2023",
            engineType = "5.0L V8",
            transmissionType = "6-Speed Manual",
            driveType = "RWD",
            fuelType = "Gasoline",
            displacement = "5038cc",
            power = "460 HP",
            torque = "420 lb-ft",
            supportedSystems = listOf("Engine", "Transmission", "ABS", "SRS", "BCM"),
            diagnosticProtocol = "CAN"
        )
    )

    /**
     * Get models for a specific brand
     */
    fun getModelsForBrand(brandId: String): List<MaxiSysModel> {
        return when (brandId) {
            "toyota" -> sampleModels.filter { it.id.startsWith("toy_") }
            "honda" -> sampleModels.filter { it.id.startsWith("hon_") }
            "ford" -> sampleModels.filter { it.id.startsWith("ford_") }
            else -> emptyList()
        }
    }
}
