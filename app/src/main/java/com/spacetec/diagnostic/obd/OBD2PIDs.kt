package com.spacetec.diagnostic.obd

/**
 * Comprehensive OBD2 PID definitions with formulas
 * Supports standard PIDs and common manufacturer-specific PIDs
 */
object OBD2PIDs {

    /**
     * Standard OBD2 PIDs (Mode 01)
     */
    enum class StandardPID(
        val pid: Int,
        val displayName: String,
        val description: String,
        val bytes: Int,
        val units: String,
        val min: Double,
        val max: Double,
        val formula: (ByteArray) -> Double
    ) {
        // Supported PIDs
        PIDS_SUPPORTED_01_20(0x00, "PIDs Supported [01-20]", "Bit encoded PIDs", 4, "", 0.0, 0.0, { 0.0 }),
        PIDS_SUPPORTED_21_40(0x20, "PIDs Supported [21-40]", "Bit encoded PIDs", 4, "", 0.0, 0.0, { 0.0 }),
        PIDS_SUPPORTED_41_60(0x40, "PIDs Supported [41-60]", "Bit encoded PIDs", 4, "", 0.0, 0.0, { 0.0 }),
        PIDS_SUPPORTED_61_80(0x60, "PIDs Supported [61-80]", "Bit encoded PIDs", 4, "", 0.0, 0.0, { 0.0 }),

        // Engine and fuel system
        MONITOR_STATUS(0x01, "Monitor Status", "MIL status and DTC count", 4, "", 0.0, 0.0, { 0.0 }),
        FREEZE_DTC(0x02, "Freeze DTC", "DTC that triggered freeze frame", 2, "", 0.0, 0.0, { 0.0 }),
        FUEL_SYSTEM_STATUS(0x03, "Fuel System Status", "Fuel system status", 2, "", 0.0, 0.0, { 0.0 }),
        ENGINE_LOAD(
            0x04,
            "Engine Load",
            "Calculated engine load",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        COOLANT_TEMP(
            0x05,
            "Coolant Temperature",
            "Engine coolant temperature",
            1,
            "°C",
            -40.0,
            215.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 40.0 }
        ),

        SHORT_TERM_FUEL_TRIM_1(
            0x06,
            "Short Term Fuel Trim B1",
            "Short term fuel trim bank 1",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        LONG_TERM_FUEL_TRIM_1(
            0x07,
            "Long Term Fuel Trim B1",
            "Long term fuel trim bank 1",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        SHORT_TERM_FUEL_TRIM_2(
            0x08,
            "Short Term Fuel Trim B2",
            "Short term fuel trim bank 2",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        LONG_TERM_FUEL_TRIM_2(
            0x09,
            "Long Term Fuel Trim B2",
            "Long term fuel trim bank 2",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        FUEL_PRESSURE(
            0x0A,
            "Fuel Pressure",
            "Fuel pressure",
            1,
            "kPa",
            0.0,
            765.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 3.0 }
        ),

        INTAKE_MANIFOLD_PRESSURE(
            0x0B,
            "MAP",
            "Intake manifold absolute pressure",
            1,
            "kPa",
            0.0,
            255.0,
            { bytes -> (bytes[0].toInt() and 0xFF).toDouble() }
        ),

        ENGINE_RPM(
            0x0C,
            "Engine RPM",
            "Engine speed",
            2,
            "rpm",
            0.0,
            16383.75,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 4.0 }
        ),

        VEHICLE_SPEED(
            0x0D,
            "Vehicle Speed",
            "Vehicle speed",
            1,
            "km/h",
            0.0,
            255.0,
            { bytes -> (bytes[0].toInt() and 0xFF).toDouble() }
        ),

        TIMING_ADVANCE(
            0x0E,
            "Timing Advance",
            "Timing advance",
            1,
            "°",
            -64.0,
            63.5,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) / 2.0 }
        ),

        INTAKE_AIR_TEMP(
            0x0F,
            "Intake Air Temperature",
            "Intake air temperature",
            1,
            "°C",
            -40.0,
            215.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 40.0 }
        ),

        MAF_FLOW_RATE(
            0x10,
            "MAF",
            "Mass air flow rate",
            2,
            "g/s",
            0.0,
            655.35,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 100.0 }
        ),

        THROTTLE_POSITION(
            0x11,
            "Throttle Position",
            "Throttle position",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        // Oxygen sensors
        O2_SENSOR_1_VOLTAGE(
            0x14,
            "O2 Sensor 1 Voltage",
            "Bank 1 Sensor 1",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_2_VOLTAGE(
            0x15,
            "O2 Sensor 2 Voltage",
            "Bank 1 Sensor 2",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_3_VOLTAGE(
            0x16,
            "O2 Sensor 3 Voltage",
            "Bank 1 Sensor 3",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_4_VOLTAGE(
            0x17,
            "O2 Sensor 4 Voltage",
            "Bank 1 Sensor 4",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_5_VOLTAGE(
            0x18,
            "O2 Sensor 5 Voltage",
            "Bank 2 Sensor 1",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_6_VOLTAGE(
            0x19,
            "O2 Sensor 6 Voltage",
            "Bank 2 Sensor 2",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_7_VOLTAGE(
            0x1A,
            "O2 Sensor 7 Voltage",
            "Bank 2 Sensor 3",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        O2_SENSOR_8_VOLTAGE(
            0x1B,
            "O2 Sensor 8 Voltage",
            "Bank 2 Sensor 4",
            2,
            "V",
            0.0,
            1.275,
            { bytes -> (bytes[0].toInt() and 0xFF) / 200.0 }
        ),

        // Additional common PIDs
        OBD_COMPLIANCE(0x1C, "OBD Compliance", "OBD standards compliance", 1, "", 0.0, 0.0, { 0.0 }),

        OXYGEN_SENSORS_PRESENT(0x1D, "O2 Sensors Present", "Oxygen sensors present", 1, "", 0.0, 0.0, { 0.0 }),

        AUX_INPUT_STATUS(0x1E, "Aux Input Status", "Auxiliary input status", 1, "", 0.0, 0.0, { 0.0 }),

        RUN_TIME(
            0x1F,
            "Run Time",
            "Engine run time since start",
            2,
            "seconds",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        // Extended PIDs
        DISTANCE_WITH_MIL(
            0x21,
            "Distance with MIL",
            "Distance traveled with MIL on",
            2,
            "km",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        FUEL_RAIL_PRESSURE(
            0x22,
            "Fuel Rail Pressure",
            "Fuel rail pressure relative",
            2,
            "kPa",
            0.0,
            5177.265,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 0.079 }
        ),

        FUEL_RAIL_GAUGE_PRESSURE(
            0x23,
            "Fuel Rail Gauge Pressure",
            "Fuel rail gauge pressure",
            2,
            "kPa",
            0.0,
            655350.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 10.0 }
        ),

        COMMANDED_EGR(
            0x2C,
            "Commanded EGR",
            "Commanded EGR",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        EGR_ERROR(
            0x2D,
            "EGR Error",
            "EGR error",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        EVAP_PURGE(
            0x2E,
            "Evap Purge",
            "Commanded evaporative purge",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        FUEL_LEVEL(
            0x2F,
            "Fuel Level",
            "Fuel tank level input",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        WARM_UPS_SINCE_CODES_CLEARED(
            0x30,
            "Warm-ups",
            "Warm-ups since codes cleared",
            1,
            "count",
            0.0,
            255.0,
            { bytes -> (bytes[0].toInt() and 0xFF).toDouble() }
        ),

        DISTANCE_SINCE_CODES_CLEARED(
            0x31,
            "Distance Since Clear",
            "Distance since codes cleared",
            2,
            "km",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        EVAP_VAPOR_PRESSURE(
            0x32,
            "Evap Vapor Pressure",
            "Evap system vapor pressure",
            2,
            "Pa",
            -8192.0,
            8191.75,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF) - 32768) / 4.0 }
        ),

        ABSOLUTE_BAROMETRIC_PRESSURE(
            0x33,
            "Barometric Pressure",
            "Absolute barometric pressure",
            1,
            "kPa",
            0.0,
            255.0,
            { bytes -> (bytes[0].toInt() and 0xFF).toDouble() }
        ),

        // Catalyst temperature
        CATALYST_TEMP_B1S1(
            0x3C,
            "Catalyst Temp B1S1",
            "Catalyst temperature Bank 1 Sensor 1",
            2,
            "°C",
            -40.0,
            6513.5,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 10.0 - 40.0 }
        ),

        CATALYST_TEMP_B2S1(
            0x3D,
            "Catalyst Temp B2S1",
            "Catalyst temperature Bank 2 Sensor 1",
            2,
            "°C",
            -40.0,
            6513.5,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 10.0 - 40.0 }
        ),

        CATALYST_TEMP_B1S2(
            0x3E,
            "Catalyst Temp B1S2",
            "Catalyst temperature Bank 1 Sensor 2",
            2,
            "°C",
            -40.0,
            6513.5,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 10.0 - 40.0 }
        ),

        CATALYST_TEMP_B2S2(
            0x3F,
            "Catalyst Temp B2S2",
            "Catalyst temperature Bank 2 Sensor 2",
            2,
            "°C",
            -40.0,
            6513.5,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 10.0 - 40.0 }
        ),

        // Battery and electrical
        CONTROL_MODULE_VOLTAGE(
            0x42,
            "Control Module Voltage",
            "Control module voltage",
            2,
            "V",
            0.0,
            65.535,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 1000.0 }
        ),

        ABSOLUTE_LOAD_VALUE(
            0x43,
            "Absolute Load",
            "Absolute load value",
            2,
            "%",
            0.0,
            25700.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 100.0 / 255.0 }
        ),

        FUEL_AIR_COMMANDED_EQUIV_RATIO(
            0x44,
            "Commanded λ",
            "Fuel/Air commanded equivalence ratio",
            2,
            "ratio",
            0.0,
            2.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 2.0 / 65536.0 }
        ),

        RELATIVE_THROTTLE_POSITION(
            0x45,
            "Relative Throttle",
            "Relative throttle position",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        AMBIENT_AIR_TEMP(
            0x46,
            "Ambient Temperature",
            "Ambient air temperature",
            1,
            "°C",
            -40.0,
            215.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 40.0 }
        ),

        ABSOLUTE_THROTTLE_POSITION_B(
            0x47,
            "Absolute Throttle B",
            "Absolute throttle position B",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ABSOLUTE_THROTTLE_POSITION_C(
            0x48,
            "Absolute Throttle C",
            "Absolute throttle position C",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ACCELERATOR_PEDAL_POSITION_D(
            0x49,
            "Accelerator Position D",
            "Accelerator pedal position D",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ACCELERATOR_PEDAL_POSITION_E(
            0x4A,
            "Accelerator Position E",
            "Accelerator pedal position E",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ACCELERATOR_PEDAL_POSITION_F(
            0x4B,
            "Accelerator Position F",
            "Accelerator pedal position F",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        COMMANDED_THROTTLE_ACTUATOR(
            0x4C,
            "Commanded Throttle",
            "Commanded throttle actuator",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        TIME_WITH_MIL_ON(
            0x4D,
            "Time with MIL",
            "Time run with MIL on",
            2,
            "minutes",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        TIME_SINCE_CODES_CLEARED(
            0x4E,
            "Time Since Clear",
            "Time since trouble codes cleared",
            2,
            "minutes",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        // Fuel system
        ETHANOL_FUEL_PERCENT(
            0x52,
            "Ethanol Fuel %",
            "Ethanol fuel percentage",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ABSOLUTE_EVAP_VAPOR_PRESSURE(
            0x53,
            "Absolute Evap Pressure",
            "Absolute evap system vapor pressure",
            2,
            "kPa",
            0.0,
            327.675,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 200.0 }
        ),

        EVAP_VAPOR_PRESSURE_ALT(
            0x54,
            "Evap Pressure Alt",
            "Evap system vapor pressure",
            2,
            "Pa",
            -32767.0,
            32768.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) - 32767.0 }
        ),

        SHORT_TERM_O2_TRIM_B1(
            0x55,
            "Short Term O2 Trim B1",
            "Short term secondary O2 sensor trim bank 1",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        LONG_TERM_O2_TRIM_B1(
            0x56,
            "Long Term O2 Trim B1",
            "Long term secondary O2 sensor trim bank 1",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        SHORT_TERM_O2_TRIM_B2(
            0x57,
            "Short Term O2 Trim B2",
            "Short term secondary O2 sensor trim bank 2",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        LONG_TERM_O2_TRIM_B2(
            0x58,
            "Long Term O2 Trim B2",
            "Long term secondary O2 sensor trim bank 2",
            1,
            "%",
            -100.0,
            99.2,
            { bytes -> ((bytes[0].toInt() and 0xFF) - 128) * 100.0 / 128.0 }
        ),

        FUEL_RAIL_PRESSURE_ABSOLUTE(
            0x59,
            "Fuel Rail Pressure Abs",
            "Fuel rail pressure (absolute)",
            2,
            "kPa",
            0.0,
            655350.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 10.0 }
        ),

        RELATIVE_ACCELERATOR_PEDAL_POS(
            0x5A,
            "Relative Accelerator",
            "Relative accelerator pedal position",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        HYBRID_BATTERY_REMAINING(
            0x5B,
            "Hybrid Battery",
            "Hybrid battery pack remaining life",
            1,
            "%",
            0.0,
            100.0,
            { bytes -> (bytes[0].toInt() and 0xFF) * 100.0 / 255.0 }
        ),

        ENGINE_OIL_TEMP(
            0x5C,
            "Engine Oil Temperature",
            "Engine oil temperature",
            1,
            "°C",
            -40.0,
            215.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 40.0 }
        ),

        FUEL_INJECTION_TIMING(
            0x5D,
            "Fuel Injection Timing",
            "Fuel injection timing",
            2,
            "°",
            -210.0,
            301.992,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 128.0 - 210.0 }
        ),

        ENGINE_FUEL_RATE(
            0x5E,
            "Engine Fuel Rate",
            "Engine fuel rate",
            2,
            "L/h",
            0.0,
            3212.75,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) / 20.0 }
        ),

        EMISSION_REQUIREMENTS(0x5F, "Emission Requirements", "Emission requirements", 1, "", 0.0, 0.0, { 0.0 }),

        // Torque and driver demand
        DRIVER_DEMAND_TORQUE(
            0x61,
            "Driver Demand Torque",
            "Driver's demand engine torque",
            1,
            "%",
            -125.0,
            125.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 125.0 }
        ),

        ACTUAL_ENGINE_TORQUE(
            0x62,
            "Actual Engine Torque",
            "Actual engine torque",
            1,
            "%",
            -125.0,
            125.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 125.0 }
        ),

        ENGINE_REFERENCE_TORQUE(
            0x63,
            "Reference Torque",
            "Engine reference torque",
            2,
            "Nm",
            0.0,
            65535.0,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)).toDouble() }
        ),

        ENGINE_TORQUE_DATA(
            0x64,
            "Engine Torque Data",
            "Engine torque data",
            5,
            "%",
            -125.0,
            125.0,
            { bytes -> (bytes[0].toInt() and 0xFF) - 125.0 }
        ), // First byte only for simplicity

        // Aftertreatment
        PARTICULATE_FILTER_B1(
            0x6A,
            "Particulate Filter B1",
            "Particulate filter bank 1",
            2,
            "kPa",
            0.0,
            327.675,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 0.005 }
        ),

        PARTICULATE_FILTER_B2(
            0x6B,
            "Particulate Filter B2",
            "Particulate filter bank 2",
            2,
            "kPa",
            0.0,
            327.675,
            { bytes -> ((bytes[0].toInt() and 0xFF) * 256 + (bytes[1].toInt() and 0xFF)) * 0.005 }
        )
    }

    /**
     * Get PID by its ID
     */
    fun getPIDById(id: Int): StandardPID? {
        return StandardPID.values().find { it.pid == id }
    }

    /**
     * Get all PIDs in a range
     */
    fun getPIDsInRange(start: Int, end: Int): List<StandardPID> {
        return StandardPID.values().filter { it.pid in start..end }
    }

    /**
     * Parse supported PIDs bitmask
     */
    fun parseSupportedPIDs(bitmask: ByteArray, baseOffset: Int = 0): List<Int> {
        val supported = mutableListOf<Int>()

        bitmask.forEachIndexed { byteIndex, byte ->
            for (bit in 0..7) {
                if ((byte.toInt() and (1 shl (7 - bit))) != 0) {
                    supported.add(baseOffset + byteIndex * 8 + bit + 1)
                }
            }
        }

        return supported
    }

    /**
     * Custom PID support for manufacturer-specific PIDs
     */
    data class CustomPID(
        val id: String,
        val name: String,
        val mode: String,
        val pid: String,
        val equation: String,
        val unit: String,
        val minValue: Double,
        val maxValue: Double,
        val bytes: Int = 2
    )

    /**
     * Common manufacturer-specific PIDs
     */
    object ManufacturerPIDs {
        // Toyota/Lexus
        val TOYOTA_HYBRID_BATTERY_VOLTAGE = CustomPID(
            "TOYOTA_HV_BATTERY",
            "Hybrid Battery Voltage",
            "21",
            "01",
            "(A*256+B)/100",
            "V",
            0.0,
            300.0
        )

        // Ford
        val FORD_OIL_LIFE = CustomPID(
            "FORD_OIL_LIFE",
            "Oil Life Remaining",
            "22",
            "420C",
            "A*100/255",
            "%",
            0.0,
            100.0,
            1
        )

        // GM
        val GM_TRANSMISSION_TEMP = CustomPID(
            "GM_TRANS_TEMP",
            "Transmission Temperature",
            "22",
            "1940",
            "A-40",
            "°C",
            -40.0,
            215.0,
            1
        )

        // VW/Audi Group
        val VAG_TURBO_BOOST = CustomPID(
            "VAG_BOOST",
            "Turbo Boost Pressure",
            "22",
            "115B",
            "((A*256)+B)/1000",
            "bar",
            0.0,
            3.0
        )
    }

    /**
     * Calculate PID value from raw bytes using custom equation
     */
    fun calculateCustomPID(pid: CustomPID, bytes: ByteArray): Double {
        // This is a simplified parser - in production you'd want a proper expression evaluator
        val equation = pid.equation
        var result = equation

        // Replace variables A, B, C, D with byte values
        bytes.forEachIndexed { index, byte ->
            val variable = ('A' + index).toString()
            val value = (byte.toInt() and 0xFF).toString()
            result = result.replace(variable, value)
        }

        // Simple evaluation (would need proper expression parser in production)
        return try {
            // This is a placeholder - implement proper expression evaluation
            0.0
        } catch (e: Exception) {
            0.0
        }
    }
}
