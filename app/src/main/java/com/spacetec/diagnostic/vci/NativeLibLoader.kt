package com.spacetec.diagnostic.vci

import android.util.Log

/**
 * Utility for loading native libraries with fallback handling
 */
object NativeLibLoader {
    private const val TAG = "NativeLibLoader"

    /**
     * Load multiple libraries in order, with graceful error handling
     */
    fun loadLibraries(vararg libraries: String) {
        libraries.forEach { lib ->
            try {
                System.loadLibrary(lib)
                Log.d(TAG, "Successfully loaded library: $lib")
            } catch (e: UnsatisfiedLinkError) {
                Log.w(TAG, "Failed to load library $lib: ${e.message}")
                // Continue with other libraries - some may be optional
            }
        }
    }
}
