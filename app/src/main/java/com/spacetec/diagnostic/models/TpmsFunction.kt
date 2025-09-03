package com.spacetec.diagnostic.models

/**
 * Data class representing a TPMS function menu item
 */
data class TpmsFunction(
    val id: String,
    val title: String,
    val description: String,
    val iconResId: Int
)
