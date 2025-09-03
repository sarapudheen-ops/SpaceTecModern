package com.spacetec.diagnostic.vci

import android.os.Build
import android.util.Log

/**
 * JNI Bridge for Autel MaxiVCI Communication Libraries.
 * This object defines the native (C++) functions that are implemented in the .so libraries.
 */
object JNI_Entry {

    // Load the core communication libraries conditionally
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                NativeLibLoader.loadLibraries("c++_shared", "autel_bluetooth", "Comm", "j2534", "MaxiDas", "passthru")
            } catch (e: UnsatisfiedLinkError) {
                Log.e("JNI_Entry", "Failed to load native libraries", e)
            }
        } else {
            // Load and set capability flags without throwing
            NativeCapabilities.loadAutelAndJ2534()
        }
    }

    // --- Connection Management ---

    /**
     * Connects to a device (USB or Bluetooth).
     * @param device The device object (UsbDevice or BluetoothDevice).
     * @param isAutoConnect True if the connection should be automatic.
     * @return 0 on success, non-zero on failure.
     */
    external fun JniConnect(device: Any, isAutoConnect: Boolean): Int

    /**
     * Disconnects from the currently connected device.
     */
    external fun JniDisconnect()

    /**
     * Checks if a J2534 device is currently connected.
     * @return 1 if connected, 0 otherwise.
     */
    external fun JniIsJ2534Connected(): Int

    /**
     * Sets the auto-connect flag for a specific device.
     * @param device The device to set auto-connect for.
     */
    external fun JniSetAutoConnect(device: Any)

    /**
     * Gets the type of the connected VCI.
     * @return An integer representing the VCI type.
     */
    external fun JniGetVCIConnectedUsed(): Int

    // --- VCI Information ---

    /**
     * Gets the VCI's firmware ID.
     * @return The firmware ID string.
     */
    external fun JniGetVCIInfoFirmwareID(): String

    /**
     * Gets the VCI's firmware version.
     * @return The firmware version string.
     */
    external fun JniGetVCIInfoFirmwareVersion(): String

    /**
     * Gets the VCI's operating system version.
     * @return The OS version string.
     */
    external fun JniGetVCIOSVersion(): String

    /**
     * Gets the VCI's J2534 PassThru version.
     * @return The PassThru version string.
     */
    external fun JniGetVCIInfoPassthruVersion(): String

    // --- WiFi Configuration ---

    /**
     * Gets the current WiFi zone code.
     * @return The WiFi zone code.
     */
    external fun JniGetWifiZoneCode(): Int

    /**
     * Sets the WiFi zone code.
     * @param zoneCode The new WiFi zone code.
     */
    external fun JniSetWifiZoneCode(zoneCode: Int)

    // --- Authentication ---

    /**
     * Sets the VCI serial number for authentication.
     * @param serial The VCI serial number.
     */
    external fun JniSetVCISerial(serial: String)

    /**
     * Sets the VCI password for authentication.
     * @param password The VCI password.
     */
    external fun JniSetVCIPassword(password: String)
}
