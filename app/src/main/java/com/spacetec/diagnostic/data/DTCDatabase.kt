package com.spacetec.diagnostic.data

object DTCDatabase {

    val commonDTCs = mapOf(
        // Engine codes
        "P0010" to DTCInfo(
            "A Camshaft Position Actuator Circuit (Bank 1)",
            "Variable valve timing solenoid circuit fault",
            listOf("Check engine oil level", "Test VVT solenoid", "Check wiring")
        ),

        "P0011" to DTCInfo(
            "A Camshaft Position - Timing Over-Advanced (Bank 1)",
            "Camshaft timing is too advanced",
            listOf("Check engine oil quality", "Replace VVT solenoid if needed")
        ),

        "P0016" to DTCInfo(
            "Crankshaft Position - Camshaft Position Correlation",
            "Timing chain/belt may have jumped",
            listOf("Check timing chain/belt", "Verify cam/crank sensor signals")
        ),

        "P0087" to DTCInfo(
            "Fuel Rail/System Pressure - Too Low",
            "Low fuel pressure detected",
            listOf("Check fuel pump", "Replace fuel filter", "Test fuel pressure regulator")
        ),

        "P0101" to DTCInfo(
            "Mass Air Flow Circuit Range/Performance",
            "MAF sensor reading out of expected range",
            listOf("Clean MAF sensor", "Check for air leaks", "Replace MAF if needed")
        ),

        "P0128" to DTCInfo(
            "Coolant Thermostat Below Regulating Temperature",
            "Engine not reaching operating temperature",
            listOf("Replace thermostat", "Check coolant level", "Test coolant temp sensor")
        ),

        "P0171" to DTCInfo(
            "System Too Lean (Bank 1)",
            "Air/fuel mixture too lean",
            listOf("Check for vacuum leaks", "Clean MAF sensor", "Test fuel pressure")
        ),

        "P0172" to DTCInfo(
            "System Too Rich (Bank 1)",
            "Air/fuel mixture too rich",
            listOf("Check air filter", "Test fuel pressure regulator", "Check for leaking injectors")
        ),

        "P0300" to DTCInfo(
            "Random/Multiple Cylinder Misfire Detected",
            "Engine is misfiring on multiple cylinders",
            listOf("Check spark plugs", "Test ignition coils", "Check fuel quality")
        ),

        "P0301" to DTCInfo(
            "Cylinder 1 Misfire Detected",
            "Cylinder 1 is misfiring",
            listOf("Replace spark plug cylinder 1", "Swap coil with another cylinder", "Check compression")
        ),

        "P0302" to DTCInfo(
            "Cylinder 2 Misfire Detected",
            "Cylinder 2 is misfiring",
            listOf("Replace spark plug cylinder 2", "Swap coil with another cylinder", "Check compression")
        ),

        "P0303" to DTCInfo(
            "Cylinder 3 Misfire Detected",
            "Cylinder 3 is misfiring",
            listOf("Replace spark plug cylinder 3", "Swap coil with another cylinder", "Check compression")
        ),

        "P0304" to DTCInfo(
            "Cylinder 4 Misfire Detected",
            "Cylinder 4 is misfiring",
            listOf("Replace spark plug cylinder 4", "Swap coil with another cylinder", "Check compression")
        ),

        "P0340" to DTCInfo(
            "Camshaft Position Sensor Circuit Malfunction",
            "No signal from camshaft position sensor",
            listOf("Check sensor wiring", "Test sensor resistance", "Replace sensor if needed")
        ),

        "P0401" to DTCInfo(
            "Exhaust Gas Recirculation Flow Insufficient",
            "EGR system not flowing enough",
            listOf("Clean EGR valve", "Check EGR passages", "Test EGR solenoid")
        ),

        "P0420" to DTCInfo(
            "Catalyst System Efficiency Below Threshold (Bank 1)",
            "Catalytic converter efficiency low",
            listOf("Check for exhaust leaks", "Test oxygen sensors", "May need catalyst replacement")
        ),

        "P0442" to DTCInfo(
            "EVAP System Leak Detected (Small)",
            "Small leak in evaporative emission system",
            listOf("Check gas cap", "Inspect EVAP lines", "Test purge valve")
        ),

        "P0455" to DTCInfo(
            "EVAP System Leak Detected (Large)",
            "Large leak in evaporative emission system",
            listOf("Check gas cap first", "Inspect all EVAP hoses", "Smoke test EVAP system")
        ),

        "P0500" to DTCInfo(
            "Vehicle Speed Sensor Malfunction",
            "No signal from vehicle speed sensor",
            listOf("Check VSS wiring", "Test sensor output", "Check for damaged tone ring")
        ),

        // ABS/Chassis codes
        "C0035" to DTCInfo(
            "Left Front Wheel Speed Sensor Circuit",
            "Left front ABS sensor circuit fault",
            listOf("Check sensor wiring", "Clean sensor tip", "Check tone ring")
        ),

        "C0040" to DTCInfo(
            "Right Front Wheel Speed Sensor Circuit",
            "Right front ABS sensor circuit fault",
            listOf("Check sensor wiring", "Clean sensor tip", "Check tone ring")
        ),

        "C0045" to DTCInfo(
            "Left Rear Wheel Speed Sensor Circuit",
            "Left rear ABS sensor circuit fault",
            listOf("Check sensor wiring", "Clean sensor tip", "Check tone ring")
        ),

        "C0050" to DTCInfo(
            "Right Rear Wheel Speed Sensor Circuit",
            "Right rear ABS sensor circuit fault",
            listOf("Check sensor wiring", "Clean sensor tip", "Check tone ring")
        ),

        "C0131" to DTCInfo(
            "ABS Pump Motor Circuit",
            "ABS pump motor circuit malfunction",
            listOf("Check ABS fuse", "Test pump motor relay", "May need ABS module")
        ),

        // Body codes
        "B0028" to DTCInfo(
            "Right Side Airbag Deployment Control",
            "Right airbag circuit fault",
            listOf("Check airbag connectors", "Scan for crash data", "Do not attempt repair without proper training")
        ),

        "B1000" to DTCInfo(
            "ECU Malfunction",
            "Electronic control unit internal fault",
            listOf("Check power and ground", "Try ECU reset", "May need replacement")
        ),

        "B1318" to DTCInfo(
            "Battery Voltage Low",
            "System voltage below threshold",
            listOf("Test battery", "Check charging system", "Inspect battery connections")
        ),

        // Network codes
        "U0100" to DTCInfo(
            "Lost Communication with ECM/PCM",
            "No communication with engine computer",
            listOf("Check CAN bus wiring", "Test ECM power and ground", "Check for corroded connectors")
        ),

        "U0101" to DTCInfo(
            "Lost Communication with TCM",
            "No communication with transmission module",
            listOf("Check CAN bus continuity", "Verify TCM power", "Scan for other U codes")
        ),

        "U0121" to DTCInfo(
            "Lost Communication with ABS Module",
            "No communication with ABS controller",
            listOf("Check ABS fuse", "Test CAN bus termination", "Verify ABS module power")
        ),

        "U0140" to DTCInfo(
            "Lost Communication with BCM",
            "No communication with body control module",
            listOf("Check BCM fuses", "Test CAN network", "Check for water damage")
        )
    )

    data class DTCInfo(
        val description: String,
        val details: String,
        val solutions: List<String>
    )

    fun getDTCInfo(code: String): DTCInfo? {
        return commonDTCs[code.uppercase()]
    }

    fun searchDTCs(query: String): List<Pair<String, DTCInfo>> {
        val upperQuery = query.uppercase()
        return commonDTCs.entries
            .filter {
                it.key.contains(upperQuery) || it.value.description.uppercase().contains(upperQuery) ||
                    it.value.details.uppercase().contains(upperQuery)
            }
            .map { it.key to it.value }
    }

    fun getDTCsByType(prefix: String): List<Pair<String, DTCInfo>> {
        return commonDTCs.entries
            .filter { it.key.startsWith(prefix.uppercase()) }
            .map { it.key to it.value }
            .sortedBy { it.first }
    }
}
