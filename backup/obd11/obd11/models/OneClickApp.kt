package com.spacetec.diagnostic.obd11.models

data class OneClickApp(
    val id: String,
    val name: String,
    val description: String,
    val icon: Int,
    val category: String,
    val ecuAddress: String,
    val codingAddress: Int,
    val bitPosition: Int,
    val requiredValue: Byte = 0x01,
    val isPopular: Boolean = false,
    val isPremium: Boolean = false
)
