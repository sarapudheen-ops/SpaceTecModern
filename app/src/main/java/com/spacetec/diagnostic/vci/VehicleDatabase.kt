package com.spacetec.diagnostic.vci

/**
 * Vehicle database with extended coverage
 */
object VehicleDatabase {
    private val vehicleMap = mutableMapOf<String, VehicleProfile>()

    init {
        // Asian vehicles
        addVehicle(
            "TOYOTA",
            "Camry 2020",
            setOf(
                Feature.FULL_ECU_SCAN,
                Feature.ADAPTIVE_LEARNING,
                Feature.TPMS_RESET
            )
        )

        // European vehicles
        addVehicle(
            "BMW",
            "X5 2022",
            setOf(
                Feature.ADVANCED_CODING,
                Feature.ECU_PROGRAMMING,
                Feature.BATTERY_REGISTRATION
            )
        )

        // American vehicles
        addVehicle(
            "FORD",
            "F-150 2021",
            setOf(
                Feature.MODULE_PROGRAMMING,
                Feature.KEY_PROGRAMMING,
                Feature.PATTERN_LEARNING
            )
        )

        // Add more vehicles as needed...
        // German vehicles
        addVehicle(
            "MERCEDES-BENZ",
            "C-Class 2022",
            setOf(
                Feature.FULL_ECU_SCAN,
                Feature.FLASH_UPDATES,
                Feature.ADAS_CALIBRATION
            )
        )

        // Other European vehicles
        addVehicle(
            "AUDI",
            "A6 2021",
            setOf(
                Feature.ECU_PROGRAMMING,
                Feature.KEY_PROGRAMMING,
                Feature.TPMS_RESET
            )
        )

        // More American vehicles
        addVehicle(
            "CHEVROLET",
            "Silverado 2020",
            setOf(
                Feature.BASIC_OBD2,
                Feature.FULL_ECU_SCAN,
                Feature.MODULE_PROGRAMMING
            )
        )

        // Japanese vehicles
        addVehicle(
            "HONDA",
            "Civic 2019",
            setOf(
                Feature.KEY_PROGRAMMING,
                Feature.TPMS_RESET,
                Feature.PATTERN_LEARNING
            )
        )

        // Korean vehicles
        addVehicle(
            "HYUNDAI",
            "Elantra 2021",
            setOf(
                Feature.FLASH_UPDATES,
                Feature.ECU_PROGRAMMING,
                Feature.ADAPTIVE_LEARNING
            )
        )

        // More to be added...
    }

    fun addVehicle(make: String, model: String, features: Set<Feature>) {
        val key = "${make.uppercase()}:${model.uppercase()}"
        vehicleMap[key] = VehicleProfile(make, model, features)
    }

    fun getVehicleProfile(vin: String): VehicleProfile? {
        // Simple VIN decoding - first 3 characters are WMI
        val make = when (vin.substring(0, 3)) {
            "JTD" -> "TOYOTA"
            "5UX" -> "BMW"
            "1FT" -> "FORD"
            else -> null
        }

        // Get model year (10th character)
        val yearChar = vin[9]
        val year = when (yearChar) {
            in 'A'..'Y' -> 2010 + (yearChar - 'A')
            in '1'..'9' -> 2001 + (yearChar - '1')
            else -> null
        }

        // Simple model detection
        val model = when {
            vin.contains("1NX") -> "Camry"
            vin.contains("5UX") -> "X5"
            vin.contains("1FT") -> "F-150"
            else -> null
        }

        return if (make != null && model != null && year != null) {
            val key = "$make:$model $year"
            vehicleMap[key]
        } else {
            null
        }
    }
}

data class VehicleProfile(
    val make: String,
    val model: String,
    val features: Set<Feature>
)

enum class Feature {
    BASIC_OBD2,
    FULL_ECU_SCAN,
    ADVANCED_CODING,
    ECU_PROGRAMMING,
    KEY_PROGRAMMING,
    BATTERY_REGISTRATION,
    TPMS_RESET,
    ADAPTIVE_LEARNING,
    PATTERN_LEARNING,
    MODULE_PROGRAMMING,
    FLASH_UPDATES,
    ADAS_CALIBRATION
}
