package com.spacetec.diagnostic.vci

import android.bluetooth.BluetoothDevice
import android.content.Context
import com.spacetec.diagnostic.base.BaseTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`

@ExperimentalCoroutinesApi
class VCIManagerTest : BaseTest() {

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockBluetoothDevice: BluetoothDevice

    private lateinit var vciManager: VCIManager

    @Before
    override fun setup() {
        super.setup()
        vciManager = VCIManager(mockContext)
    }

    @Test
    fun `test initial connection state is disconnected`() = runTest {
        // Given
        // When
        val state = vciManager.connectionState.first()

        // Then
        assertEquals(VCIManager.ConnectionState.DISCONNECTED, state)
    }

    @Test
    fun `test connect to device updates connection state`() = runTest {
        // Given
        `when`(mockBluetoothDevice.address).thenReturn("00:11:22:33:44:55")
        `when`(mockBluetoothDevice.name).thenReturn("Test OBD2 Device")

        // When
        val result = vciManager.connectToDevice(mockBluetoothDevice)

        // Then
        assertTrue(result)
        assertEquals(VCIManager.ConnectionState.CONNECTED, vciManager.connectionState.first())
    }

    @Test
    fun `test read DTCs returns proper list`() = runTest {
        // Given
        vciManager.enableOfflineMode()

        // When
        val dtcs = vciManager.readDTCs("01")

        // Then
        assertNotNull(dtcs)
        assertTrue(dtcs.isNotEmpty())
        dtcs.forEach { dtc ->
            assertNotNull(dtc.code)
            assertNotNull(dtc.description)
            assertNotNull(dtc.status)
        }
    }

    @Test
    fun `test clear DTCs returns success in offline mode`() = runTest {
        // Given
        vciManager.enableOfflineMode()

        // When
        val result = vciManager.clearDTCs()

        // Then
        assertTrue(result)
    }

    @Test
    fun `test perform service function validates input`() = runTest {
        // Given
        vciManager.enableOfflineMode()

        // When
        val validResult = vciManager.performServiceFunction("oil_reset")
        val invalidResult = vciManager.performServiceFunction("invalid_function")

        // Then
        assertTrue(validResult)
        assertFalse(invalidResult)
    }

    @Test
    fun `test disconnect updates connection state`() = runTest {
        // Given
        vciManager.enableOfflineMode()
        assertEquals(VCIManager.ConnectionState.CONNECTED, vciManager.connectionState.first())

        // When
        vciManager.disconnect()

        // Then
        assertEquals(VCIManager.ConnectionState.DISCONNECTED, vciManager.connectionState.first())
    }

    @Test
    fun `test supported protocols list is not empty`() {
        // Given
        // When
        val protocols = vciManager.getSupportedProtocols()

        // Then
        assertNotNull(protocols)
        assertTrue(protocols.isNotEmpty())
    }

    @Test
    fun `test read live data returns valid parameters`() = runTest {
        // Given
        vciManager.enableOfflineMode()
        val pids = listOf("0C", "0D", "05") // RPM, Speed, Coolant Temp

        // When
        val liveData = vciManager.readLiveData(pids)

        // Then
        assertNotNull(liveData)
        assertEquals(pids.size, liveData.size)
        liveData.forEach { (pid, value) ->
            assertTrue(pids.contains(pid))
            assertNotNull(value)
        }
    }
}
