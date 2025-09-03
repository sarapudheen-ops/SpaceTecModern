package com.spacetec.diagnostic.obd11.models

data class VagBrand(
    val id: String,
    val name: String,
    val description: String,
    val logoResId: Int,
    val models: List<VagModel>
)

data class VagModel(
    val id: String,
    val name: String,
    val description: String,
    val imageResId: Int,
    val yearFrom: Int,
    val yearTo: Int,
    val platform: String,
    val ecus: List<VagECU>
) {
    val displayName: String get() = name
    val iconResId: Int get() = imageResId
    val startYear: Int get() = yearFrom
    val endYear: Int get() = yearTo
    val yearRange: String get() = "$yearFrom-$yearTo"
    val data: String get() = "$name ($yearFrom-$yearTo)"
}

data class VagECU(
    val id: String,
    val name: String,
    val description: String,
    val address: String,
    val iconResId: Int,
    val functions: List<ECUFunction>
)

data class ECUFunction(
    val id: String,
    val name: String,
    val description: String,
    val iconResId: Int,
    val category: ECUFunctionCategory
)

enum class ECUFunctionCategory {
    BASIC_SETTINGS,
    CODING,
    ADAPTATIONS,
    SECURITY_ACCESS,
    LIVE_DATA,
    FAULT_CODES,
    OUTPUT_TESTS,
    SYSTEM_INFO,
    GUIDED_FUNCTIONS,
    BACKUP_RESTORE
}
