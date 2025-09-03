package com.spacetec.diagnostic.vci

import android.util.Log

class ProfessionalJ2534Adapter {
    companion object {
        private const val TAG = "ProfessionalJ2534Adapter"
    }

    fun connect(): Boolean {
        Log.d(TAG, "Professional J2534 Adapter - Feature in development")
        return false
    }
}
