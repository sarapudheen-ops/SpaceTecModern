package com.spacetec.diagnostic.obd.advanced

import android.util.Log
import com.spacetec.diagnostic.obd.models.*
import com.spacetec.diagnostic.protocol.DiagnosticProtocol
import com.spacetec.diagnostic.protocol.sendCommand
import com.spacetec.diagnostic.utils.HexUtils
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@Singleton
class AdvancedOBDManager @Inject constructor() {

    private var protocol: DiagnosticProtocol? = null
    private val tag = "AdvancedOBDManager"

    fun setProtocol(protocol: DiagnosticProtocol) {
        this.protocol = protocol
    }

    // Mode 06 - Test Results, Oxygen Sensor Monitoring
    suspend fun performMode06Monitoring(): Flow<Mode06Data> = flow {
        val testResults = mutableListOf<OxygenSensorTest>()

        // Test IDs for Mode 06
        val testIds = listOf(
            0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
            0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28,
            0x41, 0x42, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48
        )

        for (testId in testIds) {
            try {
                val command = String.format("06%02X", testId)
                val response = protocol?.sendCommand(command)

                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    val testResult = parseMode06Response(testId, response)
                    testResults.add(testResult)

                    emit(
                        Mode06Data(
                            testId = testId,
                            testResults = testResults.toList(),
                            timestamp = Date()
                        )
                    )
                }

                delay(100) // Small delay between requests
            } catch (e: Exception) {
                Log.e(tag, "Error in Mode 06 test $testId", e)
            }
        }
    }

    // Mode 08 - Control of On-board Systems
    suspend fun performMode08Operations(): Flow<Mode08Data> = flow {
        val controlSystems = mutableListOf<ControlSystemTest>()

        // Test control systems
        val systemTests = listOf(
            ControlSystemTest(0x01, "Evaporative Emission Control System", "EVAP"),
            ControlSystemTest(0x02, "Secondary Air System", "AIR"),
            ControlSystemTest(0x03, "A/C System Refrigerant", "AC"),
            ControlSystemTest(0x04, "A/C System Pressure", "AC_PRESSURE"),
            ControlSystemTest(0x05, "Fan Control System", "FAN"),
            ControlSystemTest(0x06, "Exhaust Gas Recirculation", "EGR"),
            ControlSystemTest(0x07, "Intake Manifold Runner Control", "IMRC"),
            ControlSystemTest(0x08, "Turbocharger/Supercharger", "TURBO")
        )

        for (system in systemTests) {
            try {
                val command = String.format("08%02X", system.testId)
                val response = protocol?.sendCommand(command)

                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    val result = parseMode08Response(system.testId, response)
                    system.result = result
                    system.isSupported = true
                    controlSystems.add(system)

                    emit(
                        Mode08Data(
                            testId = system.testId,
                            controlSystems = controlSystems.toList(),
                            timestamp = Date()
                        )
                    )
                }

                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in Mode 08 system ${system.name}", e)
            }
        }
    }

    // Mode 09 - Vehicle Information
    suspend fun performMode09VehicleInfo(): Flow<Mode09Data> = flow {
        val vehicleInfo = mutableMapOf<String, String>()

        // Mode 09 PIDs
        val mode09PIDs = mapOf(
            0x01 to "VIN Message Count",
            0x02 to "Vehicle Identification Number (VIN)",
            0x03 to "Calibration ID Message Count",
            0x04 to "Calibration ID",
            0x05 to "Calibration Verification Numbers Message Count",
            0x06 to "Calibration Verification Numbers",
            0x07 to "In-use Performance Tracking Message Count",
            0x08 to "In-use Performance Tracking for Spark Ignition",
            0x09 to "ECU Name Message Count",
            0x0A to "ECU Name",
            0x0B to "In-use Performance Tracking for Compression Ignition"
        )

        for ((pid, description) in mode09PIDs) {
            try {
                val command = String.format("09%02X", pid)
                val response = protocol?.sendCommand(command)

                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    val value = parseMode09Response(pid, response)
                    vehicleInfo[description] = value

                    emit(
                        Mode09Data(
                            pid = pid,
                            vehicleInfo = vehicleInfo.toMap(),
                            timestamp = Date()
                        )
                    )
                }

                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in Mode 09 PID $pid", e)
            }
        }
    }

    // Enhanced Diagnostic Protocols
    suspend fun performEnhancedDiagnostics(protocol: EnhancedProtocol): Flow<EnhancedDiagnosticData> = flow {
        when (protocol) {
            EnhancedProtocol.UDS -> performUDSDiagnostics()
            EnhancedProtocol.KWP2000 -> performKWP2000Diagnostics()
            EnhancedProtocol.J1939 -> performJ1939Diagnostics()
            EnhancedProtocol.CAN_TP -> performCANTPDiagnostics()
        }.collect { emit(it) }
    }

    // Manufacturer-specific PIDs
    suspend fun getManufacturerPIDs(manufacturer: VehicleManufacturer): Flow<ManufacturerPIDData> = flow {
        val manufacturerPIDs = getManufacturerSpecificPIDs(manufacturer)

        for (pid in manufacturerPIDs) {
            try {
                val command = pid.command
                val response = protocol?.sendCommand(command)

                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    val value = parseManufacturerPIDResponse(pid, response)

                    emit(
                        ManufacturerPIDData(
                            manufacturer = manufacturer,
                            pid = pid,
                            value = value,
                            timestamp = Date()
                        )
                    )
                }

                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error reading manufacturer PID ${pid.name}", e)
            }
        }
    }

    // Private helper methods
    private fun parseMode06Response(testId: Int, response: String): OxygenSensorTest {
        val data = HexUtils.hexStringToByteArray(response.replace(" ", ""))

        return when (testId) {
            in 0x01..0x08 -> { // Bank 1 Sensors
                OxygenSensorTest(
                    testId = testId,
                    bank = 1,
                    sensor = testId,
                    testValue = HexUtils.bytesToInt(data, 4, 2),
                    minValue = HexUtils.bytesToInt(data, 6, 2),
                    maxValue = HexUtils.bytesToInt(data, 8, 2),
                    unit = "mV",
                    status = if (data.size > 10) "PASS" else "FAIL"
                )
            }
            in 0x21..0x28 -> { // Bank 2 Sensors
                OxygenSensorTest(
                    testId = testId,
                    bank = 2,
                    sensor = testId - 0x20,
                    testValue = HexUtils.bytesToInt(data, 4, 2),
                    minValue = HexUtils.bytesToInt(data, 6, 2),
                    maxValue = HexUtils.bytesToInt(data, 8, 2),
                    unit = "mV",
                    status = if (data.size > 10) "PASS" else "FAIL"
                )
            }
            else -> { // Other tests
                OxygenSensorTest(
                    testId = testId,
                    bank = 0,
                    sensor = 0,
                    testValue = HexUtils.bytesToInt(data, 4, 2),
                    minValue = HexUtils.bytesToInt(data, 6, 2),
                    maxValue = HexUtils.bytesToInt(data, 8, 2),
                    unit = "units",
                    status = "UNKNOWN"
                )
            }
        }
    }

    private fun parseMode08Response(testId: Int, response: String): String {
        val data = HexUtils.hexStringToByteArray(response.replace(" ", ""))

        return when (testId) {
            0x01 -> "EVAP System Test: ${if (data[4] == 0x00.toByte()) "PASS" else "FAIL"}"
            0x02 -> "Secondary Air System: ${if (data[4] == 0x00.toByte()) "ACTIVE" else "INACTIVE"}"
            0x03 -> "A/C Refrigerant: ${HexUtils.bytesToInt(data, 4, 2)} psi"
            0x04 -> "A/C Pressure: ${HexUtils.bytesToInt(data, 4, 2)} kPa"
            0x05 -> "Fan Control: ${if (data[4] == 0x00.toByte()) "ON" else "OFF"}"
            0x06 -> "EGR System: ${HexUtils.bytesToInt(data, 4, 2)}%"
            0x07 -> "IMRC System: ${if (data[4] == 0x00.toByte()) "OPEN" else "CLOSED"}"
            0x08 -> "Turbo/Supercharger: ${HexUtils.bytesToInt(data, 4, 2)} kPa"
            else -> "Unknown test result"
        }
    }

    private fun parseMode09Response(pid: Int, response: String): String {
        val data = HexUtils.hexStringToByteArray(response.replace(" ", ""))

        return when (pid) {
            0x01 -> "VIN Message Count: ${data[4]}"
            0x02 -> { // VIN
                val vinBytes = data.sliceArray(4 until minOf(data.size, 21))
                String(vinBytes, Charsets.UTF_8)
            }
            0x03 -> "Calibration ID Message Count: ${data[4]}"
            0x04 -> { // Calibration ID
                val calIdBytes = data.sliceArray(4 until minOf(data.size, 20))
                String(calIdBytes, Charsets.UTF_8)
            }
            0x05 -> "CVN Message Count: ${data[4]}"
            0x06 -> { // Calibration Verification Numbers
                val cvnBytes = data.sliceArray(4 until minOf(data.size, 8))
                HexUtils.byteArrayToHexString(cvnBytes)
            }
            0x07 -> "Performance Tracking Message Count: ${data[4]}"
            0x08 -> "Performance Tracking (SI): ${HexUtils.bytesToInt(data, 4, 2)}"
            0x09 -> "ECU Name Message Count: ${data[4]}"
            0x0A -> { // ECU Name
                val ecuNameBytes = data.sliceArray(4 until minOf(data.size, 20))
                String(ecuNameBytes, Charsets.UTF_8)
            }
            0x0B -> "Performance Tracking (CI): ${HexUtils.bytesToInt(data, 4, 2)}"
            else -> "Unknown PID"
        }
    }

    private suspend fun performUDSDiagnostics(): Flow<EnhancedDiagnosticData> = flow {
        // UDS (ISO 14229) diagnostic services
        val udsServices = listOf(
            UDSService(0x10, "Diagnostic Session Control"),
            UDSService(0x11, "ECU Reset"),
            UDSService(0x14, "Clear Diagnostic Information"),
            UDSService(0x19, "Read DTC Information"),
            UDSService(0x22, "Read Data By Identifier"),
            UDSService(0x23, "Read Memory By Address"),
            UDSService(0x27, "Security Access"),
            UDSService(0x28, "Communication Control"),
            UDSService(0x2E, "Write Data By Identifier"),
            UDSService(0x31, "Routine Control"),
            UDSService(0x34, "Request Download"),
            UDSService(0x36, "Transfer Data"),
            UDSService(0x37, "Request Transfer Exit")
        )

        for (service in udsServices) {
            try {
                val response = protocol?.sendCommand(String.format("%02X", service.serviceId))
                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    emit(
                        EnhancedDiagnosticData(
                            protocol = EnhancedProtocol.UDS,
                            serviceId = service.serviceId,
                            serviceName = service.serviceName,
                            response = response,
                            timestamp = Date()
                        )
                    )
                }
                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in UDS service ${service.serviceName}", e)
            }
        }
    }

    private suspend fun performKWP2000Diagnostics(): Flow<EnhancedDiagnosticData> = flow {
        // KWP2000 diagnostic services
        val kwpServices = listOf(
            KWPService(0x10, "Start Diagnostic Session"),
            KWPService(0x20, "Stop Diagnostic Session"),
            KWPService(0x18, "Read DTC by Status"),
            KWPService(0x14, "Clear Diagnostic Information"),
            KWPService(0x21, "Read Data by Local Identifier"),
            KWPService(0x23, "Read Memory by Address"),
            KWPService(0x27, "Security Access"),
            KWPService(0x31, "Start Routine by Local Identifier"),
            KWPService(0x32, "Stop Routine by Local Identifier"),
            KWPService(0x33, "Request Routine Results by Local Identifier")
        )

        for (service in kwpServices) {
            try {
                val response = protocol?.sendCommand(String.format("%02X", service.serviceId))
                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    emit(
                        EnhancedDiagnosticData(
                            protocol = EnhancedProtocol.KWP2000,
                            serviceId = service.serviceId,
                            serviceName = service.serviceName,
                            response = response,
                            timestamp = Date()
                        )
                    )
                }
                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in KWP2000 service ${service.serviceName}", e)
            }
        }
    }

    private suspend fun performJ1939Diagnostics(): Flow<EnhancedDiagnosticData> = flow {
        // J1939 diagnostic messages
        val j1939Messages = listOf(
            J1939Message(0x00FECA, "DM1 - Active Diagnostic Trouble Codes"),
            J1939Message(0x00FECB, "DM2 - Previously Active Diagnostic Trouble Codes"),
            J1939Message(0x00FECC, "DM3 - Clear/Reset DTCs"),
            J1939Message(0x00FECD, "DM4 - Freeze Frame Parameters"),
            J1939Message(0x00FECE, "DM5 - Diagnostic Readiness 1"),
            J1939Message(0x00FD7D, "DM6 - Pending Diagnostic Trouble Codes"),
            J1939Message(0x00FD7E, "DM12 - Emissions-Related Active DTCs"),
            J1939Message(0x00FD7F, "DM23 - Emissions-Related Previously Active DTCs"),
            J1939Message(0x00FD80, "DM29 - Regulated DTC Counts"),
            J1939Message(0x00FD81, "DM30 - Scaled Test Results")
        )

        for (message in j1939Messages) {
            try {
                val response = protocol?.sendCommand(String.format("%06X", message.pgn))
                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    emit(
                        EnhancedDiagnosticData(
                            protocol = EnhancedProtocol.J1939,
                            serviceId = message.pgn,
                            serviceName = message.description,
                            response = response,
                            timestamp = Date()
                        )
                    )
                }
                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in J1939 message ${message.description}", e)
            }
        }
    }

    private suspend fun performCANTPDiagnostics(): Flow<EnhancedDiagnosticData> = flow {
        // CAN-TP (ISO-TP) diagnostic services
        val cantpServices = listOf(
            CANTPService(0x1001, "Diagnostic Session Control"),
            CANTPService(0x1002, "ECU Reset"),
            CANTPService(0x1003, "Security Access"),
            CANTPService(0x1004, "Communication Control"),
            CANTPService(0x1005, "Tester Present"),
            CANTPService(0x1006, "Access Timing Parameter"),
            CANTPService(0x1007, "Secured Data Transmission"),
            CANTPService(0x1008, "Control DTC Setting"),
            CANTPService(0x1009, "Response On Event"),
            CANTPService(0x100A, "Link Control")
        )

        for (service in cantpServices) {
            try {
                val response = protocol?.sendCommand(String.format("%04X", service.serviceId))
                if (!response.isNullOrBlank() && !response.contains("NO DATA")) {
                    emit(
                        EnhancedDiagnosticData(
                            protocol = EnhancedProtocol.CAN_TP,
                            serviceId = service.serviceId,
                            serviceName = service.serviceName,
                            response = response,
                            timestamp = Date()
                        )
                    )
                }
                delay(100)
            } catch (e: Exception) {
                Log.e(tag, "Error in CAN-TP service ${service.serviceName}", e)
            }
        }
    }

    private fun getManufacturerSpecificPIDs(manufacturer: VehicleManufacturer): List<ManufacturerPID> {
        return when (manufacturer) {
            VehicleManufacturer.FORD -> getFordPIDs()
            VehicleManufacturer.GM -> getGMPIDs()
            VehicleManufacturer.CHRYSLER -> getChryslerPIDs()
            VehicleManufacturer.TOYOTA -> getToyotaPIDs()
            VehicleManufacturer.HONDA -> getHondaPIDs()
            VehicleManufacturer.NISSAN -> getNissanPIDs()
            VehicleManufacturer.BMW -> getBMWPIDs()
            VehicleManufacturer.MERCEDES -> getMercedesPIDs()
            VehicleManufacturer.AUDI -> getAudiPIDs()
            VehicleManufacturer.VOLKSWAGEN -> getVolkswagenPIDs()
            else -> emptyList()
        }
    }

    private fun getFordPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("F001", "Fuel Rail Pressure", "22F001", "kPa"),
            ManufacturerPID("F002", "Transmission Temperature", "22F002", "°C"),
            ManufacturerPID("F003", "Turbo Boost Pressure", "22F003", "kPa"),
            ManufacturerPID("F004", "EGR Position", "22F004", "%"),
            ManufacturerPID("F005", "Fuel Level", "22F005", "%"),
            ManufacturerPID("F006", "Oil Life Remaining", "22F006", "%"),
            ManufacturerPID("F007", "Battery Voltage", "22F007", "V"),
            ManufacturerPID("F008", "Alternator Load", "22F008", "%")
        )
    }

    private fun getGMPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("G001", "Transmission Fluid Temperature", "22G001", "°C"),
            ManufacturerPID("G002", "Oil Pressure", "22G002", "kPa"),
            ManufacturerPID("G003", "Fuel System Status", "22G003", "status"),
            ManufacturerPID("G004", "Torque Converter Clutch", "22G004", "%"),
            ManufacturerPID("G005", "Battery Current", "22G005", "A"),
            ManufacturerPID("G006", "Fuel Rail Pressure", "22G006", "kPa"),
            ManufacturerPID("G007", "Knock Retard", "22G007", "degrees"),
            ManufacturerPID("G008", "Ignition Timing", "22G008", "degrees")
        )
    }

    private fun getChryslerPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("C001", "Transmission Temperature", "22C001", "°C"),
            ManufacturerPID("C002", "Oil Temperature", "22C002", "°C"),
            ManufacturerPID("C003", "Fuel Level", "22C003", "%"),
            ManufacturerPID("C004", "Battery Voltage", "22C004", "V"),
            ManufacturerPID("C005", "Alternator Duty Cycle", "22C005", "%"),
            ManufacturerPID("C006", "A/C Pressure", "22C006", "kPa"),
            ManufacturerPID("C007", "Fuel Pressure", "22C007", "kPa"),
            ManufacturerPID("C008", "Intake Air Temperature", "22C008", "°C")
        )
    }

    private fun getToyotaPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("T001", "Hybrid Battery SOC", "22T001", "%"),
            ManufacturerPID("T002", "Hybrid Battery Temperature", "22T002", "°C"),
            ManufacturerPID("T003", "Electric Motor RPM", "22T003", "rpm"),
            ManufacturerPID("T004", "Fuel Rail Pressure", "22T004", "kPa"),
            ManufacturerPID("T005", "Oil Temperature", "22T005", "°C"),
            ManufacturerPID("T006", "Transmission Temperature", "22T006", "°C"),
            ManufacturerPID("T007", "A/C Compressor", "22T007", "status"),
            ManufacturerPID("T008", "Power Steering Pressure", "22T008", "kPa")
        )
    }

    private fun getHondaPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("H001", "VTEC System", "22H001", "status"),
            ManufacturerPID("H002", "Transmission Temperature", "22H002", "°C"),
            ManufacturerPID("H003", "Oil Life", "22H003", "%"),
            ManufacturerPID("H004", "Fuel Tank Pressure", "22H004", "kPa"),
            ManufacturerPID("H005", "EGR Position", "22H005", "%"),
            ManufacturerPID("H006", "Knock Sensor", "22H006", "V"),
            ManufacturerPID("H007", "O2 Sensor Heater", "22H007", "status"),
            ManufacturerPID("H008", "Idle Air Control", "22H008", "%")
        )
    }

    private fun getNissanPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("N001", "CVT Fluid Temperature", "22N001", "°C"),
            ManufacturerPID("N002", "Oil Pressure", "22N002", "kPa"),
            ManufacturerPID("N003", "Fuel Level", "22N003", "%"),
            ManufacturerPID("N004", "Battery Voltage", "22N004", "V"),
            ManufacturerPID("N005", "Turbo Boost", "22N005", "kPa"),
            ManufacturerPID("N006", "Intercooler Temperature", "22N006", "°C"),
            ManufacturerPID("N007", "Fuel Pressure", "22N007", "kPa"),
            ManufacturerPID("N008", "Exhaust Temperature", "22N008", "°C")
        )
    }

    private fun getBMWPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("B001", "Oil Service Interval", "22B001", "km"),
            ManufacturerPID("B002", "Brake Fluid Level", "22B002", "%"),
            ManufacturerPID("B003", "Tire Pressure FL", "22B003", "bar"),
            ManufacturerPID("B004", "Tire Pressure FR", "22B004", "bar"),
            ManufacturerPID("B005", "Tire Pressure RL", "22B005", "bar"),
            ManufacturerPID("B006", "Tire Pressure RR", "22B006", "bar"),
            ManufacturerPID("B007", "Diesel Particulate Filter", "22B007", "%"),
            ManufacturerPID("B008", "AdBlue Level", "22B008", "%")
        )
    }

    private fun getMercedesPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("M001", "Service A Due", "22M001", "km"),
            ManufacturerPID("M002", "Service B Due", "22M002", "km"),
            ManufacturerPID("M003", "Oil Quality", "22M003", "%"),
            ManufacturerPID("M004", "Brake Pad Wear FL", "22M004", "%"),
            ManufacturerPID("M005", "Brake Pad Wear FR", "22M005", "%"),
            ManufacturerPID("M006", "Brake Pad Wear RL", "22M006", "%"),
            ManufacturerPID("M007", "Brake Pad Wear RR", "22M007", "%"),
            ManufacturerPID("M008", "Suspension Level", "22M008", "mm")
        )
    }

    private fun getAudiPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("A001", "Oil Change Interval", "22A001", "km"),
            ManufacturerPID("A002", "Inspection Due", "22A002", "km"),
            ManufacturerPID("A003", "DPF Regeneration", "22A003", "%"),
            ManufacturerPID("A004", "Turbo Actuator", "22A004", "%"),
            ManufacturerPID("A005", "Fuel Rail Pressure", "22A005", "bar"),
            ManufacturerPID("A006", "EGR Cooler Temperature", "22A006", "°C"),
            ManufacturerPID("A007", "Glow Plug Status", "22A007", "status"),
            ManufacturerPID("A008", "Intake Flap Position", "22A008", "%")
        )
    }

    private fun getVolkswagenPIDs(): List<ManufacturerPID> {
        return listOf(
            ManufacturerPID("V001", "Oil Change Due", "22V001", "km"),
            ManufacturerPID("V002", "Inspection Due", "22V002", "km"),
            ManufacturerPID("V003", "DPF Soot Load", "22V003", "%"),
            ManufacturerPID("V004", "Fuel Rail Pressure", "22V004", "bar"),
            ManufacturerPID("V005", "Turbo Boost Pressure", "22V005", "mbar"),
            ManufacturerPID("V006", "EGR Position", "22V006", "%"),
            ManufacturerPID("V007", "Throttle Position", "22V007", "%"),
            ManufacturerPID("V008", "Swirl Flap Position", "22V008", "%")
        )
    }

    private fun parseManufacturerPIDResponse(pid: ManufacturerPID, response: String): String {
        val data = HexUtils.hexStringToByteArray(response.replace(" ", ""))

        return when (pid.unit) {
            "kPa" -> "${HexUtils.bytesToInt(data, 4, 2)} kPa"
            "°C" -> "${HexUtils.bytesToInt(data, 4, 2) - 40} °C"
            "%" -> "${(HexUtils.bytesToInt(data, 4, 1) * 100.0 / 255.0).toInt()}%"
            "V" -> "${HexUtils.bytesToInt(data, 4, 2) / 1000.0} V"
            "rpm" -> "${HexUtils.bytesToInt(data, 4, 2)} rpm"
            "bar" -> "${HexUtils.bytesToInt(data, 4, 2) / 100.0} bar"
            "mbar" -> "${HexUtils.bytesToInt(data, 4, 2)} mbar"
            "A" -> "${HexUtils.bytesToInt(data, 4, 2) / 10.0} A"
            "degrees" -> "${HexUtils.bytesToInt(data, 4, 2) / 10.0} degrees"
            "km" -> "${HexUtils.bytesToInt(data, 4, 2)} km"
            "mm" -> "${HexUtils.bytesToInt(data, 4, 2)} mm"
            "status" -> if (data[4] == 0x00.toByte()) "OFF" else "ON"
            else -> response
        }
    }
}
