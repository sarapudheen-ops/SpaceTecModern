package com.spacetec.diagnostic.obd11.models

data class LiveDataItem(
    val pid: String = "",
    val name: String,
    val value: String,
    val unit: String,
    val min: Float = 0f,
    val max: Float = 100f,
    val isSelected: Boolean = false,
    val isGraphEnabled: Boolean = false
)
