package com.spacetec.diagnostic.vci

import android.util.Log

/**
 * Manages native library capabilities and feature detection
 */
object NativeCapabilities {
    private const val TAG = "NativeCapabilities"

    private var autelSupported = false
    private var j2534Supported = false

    /**
     * Load and detect Autel and J2534 capabilities
     */
    fun loadAutelAndJ2534() {
        try {
            // Attempt to load Autel libraries
            NativeLibLoader.loadLibraries("autel_bluetooth", "MaxiDas")
            autelSupported = true
            Log.d(TAG, "Autel libraries loaded successfully")
        } catch (e: Exception) {
            Log.w(TAG, "Autel libraries not available: ${e.message}")
        }

        try {
            // Attempt to load J2534 libraries
            NativeLibLoader.loadLibraries("j2534", "passthru")
            j2534Supported = true
            Log.d(TAG, "J2534 libraries loaded successfully")
        } catch (e: Exception) {
            Log.w(TAG, "J2534 libraries not available: ${e.message}")
        }
    }

    /**
     * Check if Autel capabilities are supported
     */
    fun isAutelSupported(): Boolean = autelSupported

    /**
     * Check if J2534 capabilities are supported
     */
    fun isJ2534Supported(): Boolean = j2534Supported
}
