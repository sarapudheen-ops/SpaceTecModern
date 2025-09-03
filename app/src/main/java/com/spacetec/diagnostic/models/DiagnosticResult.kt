package com.spacetec.diagnostic.models

data class DiagnosticResult(
    val code: String,
    val description: String,
    val severity: String,
    val system: String
)
