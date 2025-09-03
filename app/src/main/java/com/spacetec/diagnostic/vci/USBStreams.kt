package com.spacetec.diagnostic.vci

import android.util.Log

class USBStreams {
    companion object {
        private const val TAG = "USBStreams"

        fun processData(data: ByteArray): ByteArray {
            Log.d(TAG, "Processing USB data")
            return data
        }
    }
}
