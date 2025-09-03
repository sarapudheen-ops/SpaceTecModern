package com.spacetec.diagnostic.ui

import android.bluetooth.BluetoothDevice
import android.hardware.usb.UsbDevice

sealed class DeviceInfo {
    data class Bluetooth(val device: BluetoothDevice) : DeviceInfo()
    data class Usb(val device: UsbDevice) : DeviceInfo()
}
