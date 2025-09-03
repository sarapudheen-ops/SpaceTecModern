package com.spacetec.diagnostic.obd11.models

data class OBD11MenuItem(
    val title: String,
    val description: String,
    val iconResId: Int,
    val action: String
)
