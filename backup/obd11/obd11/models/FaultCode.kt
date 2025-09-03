package com.spacetec.diagnostic.obd11.models

data class FaultCode(
    val code: String,
    val description: String,
    val ecuName: String,
    val ecuAddress: String,
    val status: String,
    val isActive: Boolean = false,
    val isPending: Boolean = false,
    val isPermanent: Boolean = false,
    val isHistory: Boolean = false,
    val freezeFrameAvailable: Boolean = false,
    val severity: Severity = Severity.NORMAL
) {
    enum class Severity {
        NORMAL, WARNING, CRITICAL
    }
}
