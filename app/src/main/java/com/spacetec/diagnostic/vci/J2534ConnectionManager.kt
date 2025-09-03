package com.spacetec.diagnostic.vci

import android.util.Log

class J2534ConnectionManager {
    companion object {
        private const val TAG = "J2534ConnectionManager"
    }

    fun connect(): Boolean {
        Log.d(TAG, "J2534ConnectionManager - Feature in development")
        return false
    }
}
