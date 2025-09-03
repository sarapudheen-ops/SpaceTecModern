package com.spacetec.diagnostic.bluetooth

import android.content.Context
import android.util.Log

class UniversalBluetoothManager(private val context: Context) {
    companion object {
        private const val TAG = "UniversalBluetoothManager"
    }

    fun isBluetoothEnabled(): Boolean {
        Log.d(TAG, "Bluetooth Manager - Feature in development")
        return false
    }
}
