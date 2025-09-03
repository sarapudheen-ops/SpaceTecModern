package com.spacetec.diagnostic.vci

import android.util.Log

class ELM327Adapter {
    companion object {
        private const val TAG = "ELM327Adapter"
    }

    fun connect(): Boolean {
        Log.d(TAG, "ELM327Adapter - Feature in development")
        return false
    }
}
