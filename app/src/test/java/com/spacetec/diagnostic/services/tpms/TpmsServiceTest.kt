package com.spacetec.diagnostic.services.tpms

import android.content.Context
import com.spacetec.diagnostic.base.BaseTest
import com.spacetec.diagnostic.services.tpms.TpmsService.Companion.FREQUENCY_315_MHZ
import com.spacetec.diagnostic.services.tpms.TpmsService.Companion.FREQUENCY_433_MHZ
import com.spacetec.diagnostic.services.tpms.TpmsService.Companion.SensorType
import com.spacetec.diagnostic.services.tpms.TpmsService.Companion.TpmsProtocol
import com.spacetec.diagnostic.services.tpms.TpmsService.WheelPosition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.mock

@ExperimentalCoroutinesApi
class TpmsServiceTest : BaseTest() {

    @Mock
    private lateinit var context: Context

    private lateinit var tpmsService: TpmsService

    @Before
    override fun setup() {
        super.setup()
        context = mock(Context::class.java)
        tpmsService = TpmsService(context)
        tpmsService.setMockMode(true)
    }

    @Test
    fun `test sensor activation with mock mode enabled`() = runTest {
        // Given
        val frequency = FREQUENCY_433_MHZ
        val position = WheelPosition.FRONT_LEFT

        // When
        val result = tpmsService.activateSensor(frequency, position)

        // Then
        assertTrue("Activation should be successful", result.success)
        assertNotNull("Sensor ID should not be null", result.sensorId)
        assertEquals("Frequency should match", frequency, result.frequency)
        assertTrue("Sensor ID should contain position", result.sensorId!!.contains(position.name))

        // Verify sensor was added to active sensors
        val activeSensors = tpmsService.activeSensors.first()
        assertEquals("Should have one active sensor", 1, activeSensors.size)
        assertEquals("Active sensor should have correct position", position, activeSensors[0].position)
    }

    @Test
    fun `test activate all sensors`() = runTest {
        // When
        val results = tpmsService.activateAllSensors(FREQUENCY_433_MHZ, includeSpare = true)

        // Then
        assertEquals("Should have 5 results", 5, results.size)
        assertTrue("All activations should be successful", results.values.all { it.success })

        // Verify all positions are present
        assertTrue(results.containsKey(WheelPosition.FRONT_LEFT))
        assertTrue(results.containsKey(WheelPosition.FRONT_RIGHT))
        assertTrue(results.containsKey(WheelPosition.REAR_LEFT))
        assertTrue(results.containsKey(WheelPosition.REAR_RIGHT))
        assertTrue(results.containsKey(WheelPosition.SPARE))

        // Verify sensors were added
        val activeSensors = tpmsService.activeSensors.first()
        assertEquals("Should have 5 active sensors", 5, activeSensors.size)
    }

    @Test
    fun `test sensor reading flow`() = runTest {
        // Given - activate some sensors first
        tpmsService.activateSensor(FREQUENCY_433_MHZ, WheelPosition.FRONT_LEFT)
        tpmsService.activateSensor(FREQUENCY_433_MHZ, WheelPosition.FRONT_RIGHT)

        // When - start reading and collect a few readings
        val readings = mutableListOf<TpmsService.TpmsReading>()
        val job = launch {
            tpmsService.startSensorReading()
                .take(4) // Take 4 readings (2 sensors × 2 cycles)
                .toList(readings)
        }

        // Advance time to trigger readings
        advanceTimeBy(2000)
        job.cancel()

        // Then
        assertEquals("Should have 4 readings", 4, readings.size)
        assertEquals("Should have 2 unique sensor IDs", 2, readings.map { it.sensorId }.distinct().size)

        // Verify readings have valid data
        readings.forEach { reading ->
            assertTrue("Pressure should be positive", reading.pressure > 0)
            assertTrue("Temperature should be realistic", reading.temperature in 10f..40f)
            assertTrue("Battery voltage should be realistic", reading.batteryVoltage in 2.0f..3.5f)
            assertTrue("Signal strength should be in range", reading.signalStrength in 0..100)
        }
    }

    @Test
    fun `test decode TPMS data - Direct TPMS protocol`() {
        // Given - Direct TPMS protocol data
        val rawData = byteArrayOf(
            0xA5.toByte(), // Protocol identifier
            0x12,
            0x34,
            0x56,
            0x78, // Sensor ID
            0x8C.toByte(), // Pressure (140 * 0.25 + 25 = 60 PSI)
            0x41, // Temperature (65 - 40 = 25°C)
            0x64 // Battery (100 * 0.01 + 2.0 = 3.0V)
        )

        // When
        val reading = tpmsService.decodeTpmsData(rawData)

        // Then
        assertNotNull("Reading should not be null", reading)
        assertEquals("Sensor ID should match", "12345678", reading?.sensorId)
        assertEquals("Pressure should be correct", 60f, reading?.pressure ?: 0f, 0.1f)
        assertEquals("Temperature should be correct", 25f, reading?.temperature ?: 0f, 0.1f)
        assertEquals("Battery voltage should be correct", 3.0f, reading?.batteryVoltage ?: 0f, 0.1f)
    }

    @Test
    fun `test decode TPMS data - Universal protocol`() {
        // Given - Universal protocol data
        val rawData = byteArrayOf(
            0xB4.toByte(), // Protocol identifier
            0xAB.toByte(),
            0xCD.toByte(),
            0xEF.toByte(), // Sensor ID
            0x00,
            0x06, // Pressure data (1536 * 0.025 = 38.4 PSI)
            0x41 // Temperature data
        )

        // When
        val reading = tpmsService.decodeTpmsData(rawData)

        // Then
        assertNotNull("Reading should not be null", reading)
        assertEquals("Sensor ID should match", "ABCDEF", reading?.sensorId)
        assertTrue("Pressure should be around 38 PSI", reading?.pressure?.let { it in 38f..39f } ?: false)
    }

    @Test
    fun `test get vehicle TPMS config in mock mode`() = runTest {
        // When
        val config = tpmsService.getVehicleTpmsConfig(emptyMap())

        // Then
        assertNotNull("Config should not be null", config)
        assertEquals("Make should be Toyota", "Toyota", config?.make)
        assertEquals("Model should be Camry", "Camry", config?.model)
        assertEquals("Recommended pressure should be 35 PSI", 35.0f, config?.recommendedPressure)
        assertEquals("Sensor type should be CLAMP_IN", SensorType.CLAMP_IN, config?.sensorType)
        assertEquals("Frequency should be 433 MHz", FREQUENCY_433_MHZ, config?.frequency)
    }

    @Test
    fun `test pressure thresholds calculation`() {
        // Given
        val config = TpmsService.VehicleTpmsConfig(
            make = "Test",
            model = "Vehicle",
            year = 2023,
            recommendedPressure = 32.0f,
            sensorType = SensorType.CLAMP_IN,
            frequency = FREQUENCY_433_MHZ,
            protocol = TpmsProtocol.DIRECT_TPMS
        )

        // When
        val (low, high) = tpmsService.getPressureThresholds(config)

        // Then
        assertEquals("Low threshold should be 75% of recommended", 24.0f, low, 0.1f)
        assertEquals("High threshold should be 125% of recommended", 40.0f, high, 0.1f)
    }

    @Test
    fun `test sensor battery check`() = runTest {
        // Given - activate a sensor
        val result = tpmsService.activateSensor(FREQUENCY_433_MHZ, WheelPosition.FRONT_LEFT)
        val sensorId = result.sensorId!!

        // When
        val batteryVoltage = tpmsService.checkSensorBattery(sensorId)

        // Then
        assertNotNull("Battery voltage should not be null", batteryVoltage)
        assertTrue("Battery voltage should be realistic", batteryVoltage!! in 2.5f..3.0f)
    }

    @Test
    fun `test program sensor in mock mode`() = runTest {
        // Given
        val sensorId = "NEW-SENSOR-001"
        val position = WheelPosition.FRONT_LEFT
        val config = TpmsService.VehicleTpmsConfig(
            make = "Test",
            model = "Vehicle",
            year = 2023,
            recommendedPressure = 35.0f,
            sensorType = SensorType.SNAP_IN,
            frequency = FREQUENCY_315_MHZ,
            protocol = TpmsProtocol.UNIVERSAL
        )

        // When
        val success = tpmsService.programSensor(sensorId, position, config)

        // Then
        assertTrue("Programming should be successful in mock mode", success)
    }

    @Test
    fun `test trigger relearn mode in mock mode`() = runTest {
        // When
        val success = tpmsService.triggerRelearnMode(null)

        // Then
        assertTrue("Relearn mode should be successful in mock mode", success)
    }

    @Test
    fun `test generate test data`() {
        // When
        tpmsService.generateTestData()

        // Then
        val activeSensors = tpmsService.activeSensors.value
        assertEquals("Should have 4 test sensors", 4, activeSensors.size)

        val readings = tpmsService.lastReadings.value
        assertEquals("Should have 4 test readings", 4, readings.size)

        // Verify test sensor IDs
        assertTrue("Should have test sensor IDs", activeSensors.all { it.id.startsWith("TEST-") })
    }

    @Test
    fun `test scanning state management`() = runTest {
        // Given
        assertFalse("Initial scanning state should be false", tpmsService.isScanning.first())

        // When - start scanning
        val job = launch {
            tpmsService.startSensorReading().collect { }
        }

        // Then
        assertTrue("Scanning state should be true", tpmsService.isScanning.first())

        // When - stop scanning
        tpmsService.stopSensorReading()
        job.cancel()

        // Then
        assertFalse("Scanning state should be false after stopping", tpmsService.isScanning.first())
    }

    @Test
    fun `test sensor reading variations`() = runTest {
        // Given - activate a sensor
        tpmsService.activateSensor(FREQUENCY_433_MHZ, WheelPosition.FRONT_LEFT)
        val initialSensor = tpmsService.activeSensors.first()[0]

        // When - collect multiple readings
        val readings = mutableListOf<TpmsService.TpmsReading>()
        val job = launch {
            tpmsService.startSensorReading()
                .take(5)
                .toList(readings)
        }

        advanceTimeBy(5000)
        job.cancel()

        // Then - verify readings have variations
        val pressures = readings.map { it.pressure }
        val temperatures = readings.map { it.temperature }

        assertTrue("Pressure should vary slightly", pressures.distinct().size > 1)
        assertTrue("Temperature should vary slightly", temperatures.distinct().size > 1)
        assertTrue(
            "Pressure variations should be small",
            pressures.all { it in (initialSensor.pressure - 1f)..(initialSensor.pressure + 1f) }
        )
    }

    @Test
    fun `test invalid TPMS data decoding`() {
        // Given - invalid/corrupted data
        val invalidData = byteArrayOf(0x00, 0x00, 0x00)

        // When
        val reading = tpmsService.decodeTpmsData(invalidData)

        // Then
        assertNotNull("Should return a reading even for unknown protocol", reading)
        assertTrue("Sensor ID should indicate OEM format", reading?.sensorId?.startsWith("OEM-") ?: false)
    }
}
