package com.spacetec.diagnostic.integration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integration tests for TPMS functionality with OBD communication
 */
@MediumTest
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@ExperimentalCoroutinesApi
class TpmsObdIntegrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var tpmsService: TpmsService

    // Mock OBD adapter for testing
    private lateinit var mockObdAdapter: MockObdAdapter

    @Before
    fun setup() {
        hiltRule.inject()
        mockObdAdapter = MockObdAdapter()
        tpmsService.setMockMode(true)
    }

    @Test
    fun testVehicleConfigurationRetrieval() = runTest {
        val obdData = mapOf(
            "01 00" to "41 00 BE 3E B8 13",
            "09 02" to
                "49 02 01 31 47 31 4A 43 35 34 34 34 52 37 32 35 32 33 36 37",
            "01 0D" to "41 0D 00",
            "01 0C" to "41 0C 0C 34",
            "22 C0 00" to "62 C0 00 01 B8"
        )

        val config = tpmsService.getVehicleTpmsConfig(obdData)

        assertNotNull("Vehicle config should not be null", config)
        assertTrue(
            "Recommended pressure should be positive",
            config?.recommendedPressure ?: 0f > 0f
        )
        assertNotNull("Sensor type should be defined", config?.sensorType)
        assertTrue(
            "Frequency should be valid",
            config?.frequency in listOf(
                TpmsService.FREQUENCY_315_MHZ,
                TpmsService.FREQUENCY_433_MHZ
            )
        )
    }

    @Test
    fun testTpmsRelearnModeTriggering() = runTest {
        var relearnCommandSent = false
        mockObdAdapter.onCommand = { command ->
            if (command.contains("7E0") && command.contains("2F C0 01 03")) {
                relearnCommandSent = true
                ObdResponse.Success("6F C0 01 03")
            } else {
                ObdResponse.Success("NO DATA")
            }
        }

        val success = tpmsService.triggerRelearnMode(mockObdAdapter)

        assertTrue("Relearn mode should be triggered successfully", success)
    }

    @Test
    fun testSensorDataWithObdTpmsInfo() = runTest {
        val tpmsSensorData = mapOf(
            "22 C0 10" to "62 C0 10 00 12 34 56",
            "22 C0 11" to "62 C0 11 02 23",
            "22 C0 12" to "62 C0 12 00 19",
            "22 C0 20" to "62 C0 20 00 AB CD EF",
            "22 C0 21" to "62 C0 21 02 1F",
            "22 C0 22" to "62 C0 22 00 1A"
        )

        val sensors = processObdTpmsData(tpmsSensorData)

        assertEquals("Should have at least 2 sensors", 2, sensors.size)
        assertTrue(
            "Sensor IDs should match OBD data",
            sensors.any {
                it.id.contains("123456") || it.id.contains("ABCDEF")
            }
        )
    }

    @Test
    fun testRealTimeDataFlow() = runTest {
        tpmsService.activateAllSensors(
            TpmsService.FREQUENCY_433_MHZ,
            includeSpare = false
        )

        val readings = mutableListOf<TpmsService.TpmsReading>()
        mockObdAdapter.startSimulatingTpmsData()

        tpmsService.startSensorReading().collect { reading ->
            readings.add(reading)
            if (readings.size >= 8) {
                return@collect
            }
        }

        assertTrue("Should have multiple readings", readings.size >= 8)
        assertEquals(
            "Should have 4 unique sensors",
            4,
            readings.map { it.sensorId }.distinct().size
        )

        val sensorGroups = readings.groupBy { it.sensorId }
        sensorGroups.forEach { (_, sensorReadings) ->
            if (sensorReadings.size > 1) {
                val pressures = sensorReadings.map { it.pressure }
                assertTrue("Pressure should vary slightly", pressures.distinct().size > 1)
            }
        }
    }

    @Test
    fun testObdDiagnosticTroubleCodes() = runTest {
        val dtcData = mapOf(
            "03" to "43 01 C1 55 00 00 00",
            "19 02 AF" to "59 02 AF C1 55 09 01 02 03 04"
        )

        val dtcs = readTpmsDtcs(dtcData)

        assertTrue("Should have TPMS related DTCs", dtcs.isNotEmpty())
        assertTrue(
            "Should contain TPMS sensor fault",
            dtcs.any {
                it.code == "C1555" ||
                    it.description.contains("TPMS", ignoreCase = true)
            }
        )
    }

    @Test
    fun testSensorBatteryMonitoring() = runTest {
        val batteryData = mapOf(
            "22 C0 30" to "62 C0 30 2C",
            "22 C0 31" to "62 C0 31 2A",
            "22 C0 32" to "62 C0 32 2E",
            "22 C0 33" to "62 C0 33 1E"
        )

        val batteryStatuses = processBatteryData(batteryData)

        assertEquals("Should have 4 battery statuses", 4, batteryStatuses.size)
        assertTrue("Should detect low battery", batteryStatuses.any { it.voltage < 2.5f })
        assertTrue("Should have normal batteries", batteryStatuses.any { it.voltage >= 2.5f })
    }

    @Test
    fun testProtocolValidation() = runTest {
        val protocols = listOf(
            TpmsService.Companion.TpmsProtocol.DIRECT_TPMS,
            TpmsService.Companion.TpmsProtocol.INDIRECT_TPMS,
            TpmsService.Companion.TpmsProtocol.OEM_SPECIFIC,
            TpmsService.Companion.TpmsProtocol.UNIVERSAL
        )

        protocols.forEach { protocol ->
            val testData = generateProtocolTestData(protocol)

            val reading = tpmsService.decodeTpmsData(testData)

            assertNotNull("Should decode ${protocol.name} protocol", reading)
            when (protocol) {
                TpmsService.Companion.TpmsProtocol.INDIRECT_TPMS -> {
                    assertEquals(
                        "Indirect TPMS pressure should be 0",
                        0f,
                        reading?.pressure
                    )
                }

                else -> {
                    assertTrue(
                        "${protocol.name} should have valid pressure",
                        reading?.pressure ?: 0f > 0f
                    )
                }
            }
        }
    }

    // --- Helpers ---

    private class MockObdAdapter {
        var onCommand: ((String) -> ObdResponse)? = null

        fun sendCommand(command: String): ObdResponse {
            return onCommand?.invoke(command) ?: ObdResponse.Success("NO DATA")
        }

        fun startSimulatingTpmsData(): Flow<Map<String, String>> = flow {
            repeat(5) { i ->
                emit(generateMockTpmsData(i))
                kotlinx.coroutines.delay(1000)
            }
        }

        private fun generateMockTpmsData(iteration: Int): Map<String, String> {
            val basePressure = 35
            val variation = iteration % 3 - 1

            return mapOf(
                "22 C0 11" to "62 C0 11 ${String.format("%02X", basePressure + variation)}",
                "22 C0 21" to "62 C0 21 ${String.format("%02X", basePressure + variation + 1)}",
                "22 C0 31" to "62 C0 31 ${String.format("%02X", basePressure + variation - 1)}",
                "22 C0 41" to "62 C0 41 ${String.format("%02X", basePressure + variation)}"
            )
        }
    }

    private sealed class ObdResponse {
        data class Success(val data: String) : ObdResponse()
        data class Error(val message: String) : ObdResponse()
    }

    private fun processObdTpmsData(
        obdData: Map<String, String>
    ): List<TpmsService.TpmsSensor> {
        val sensors = mutableListOf<TpmsService.TpmsSensor>()

        val flId = obdData["22 C0 10"]?.substringAfter("62 C0 10 ")?.replace(" ", "")
        val flPressure = obdData["22 C0 11"]?.substringAfter("62 C0 11 ")?.let {
            Integer.parseInt(it.trim(), 16).toFloat()
        }

        if (flId != null && flPressure != null) {
            sensors.add(
                TpmsService.TpmsSensor(
                    id = flId,
                    position = TpmsService.WheelPosition.FRONT_LEFT,
                    type = TpmsService.Companion.SensorType.CLAMP_IN,
                    frequency = TpmsService.FREQUENCY_433_MHZ,
                    batteryVoltage = 3.0f,
                    temperature = 25f,
                    pressure = flPressure,
                    lastUpdate = java.util.Date(),
                    isActive = true
                )
            )
        }

        return sensors
    }

    private data class TpmsDtc(val code: String, val description: String)

    private fun readTpmsDtcs(dtcData: Map<String, String>): List<TpmsDtc> {
        val dtcs = mutableListOf<TpmsDtc>()

        dtcData["03"]?.let { response ->
            if (response.contains("C1")) {
                dtcs.add(TpmsDtc("C1555", "TPMS Sensor Fault"))
            }
        }

        return dtcs
    }

    private data class BatteryStatus(val position: String, val voltage: Float)

    private fun processBatteryData(
        batteryData: Map<String, String>
    ): List<BatteryStatus> {
        return batteryData.mapNotNull { (key, value) ->
            val position = when {
                key.contains("30") -> "FL"
                key.contains("31") -> "FR"
                key.contains("32") -> "RL"
                key.contains("33") -> "RR"
                else -> null
            }

            position?.let {
                val voltageHex = value.substringAfter("62 C0 ${key.takeLast(2)} ").trim()
                val voltage = Integer.parseInt(voltageHex, 16) / 10f
                BatteryStatus(position, voltage)
            }
        }
    }

    private fun generateProtocolTestData(
        protocol: TpmsService.Companion.TpmsProtocol
    ): ByteArray {
        return when (protocol) {
            TpmsService.Companion.TpmsProtocol.DIRECT_TPMS -> {
                byteArrayOf(
                    0xA5.toByte(),
                    0x12,
                    0x34,
                    0x56,
                    0x78,
                    0x8C.toByte(),
                    0x41,
                    0x64
                )
            }

            TpmsService.Companion.TpmsProtocol.INDIRECT_TPMS -> {
                byteArrayOf(0xFF.toByte(), 0x00, 0x00, 0x00)
            }

            TpmsService.Companion.TpmsProtocol.UNIVERSAL -> {
                byteArrayOf(
                    0xB4.toByte(),
                    0xAB.toByte(),
                    0xCD.toByte(),
                    0xEF.toByte(),
                    0x00,
                    0x06,
                    0x41
                )
            }

            TpmsService.Companion.TpmsProtocol.OEM_SPECIFIC -> {
                byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04)
            }
        }
    }
}
