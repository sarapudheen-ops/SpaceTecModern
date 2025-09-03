package com.spacetec.diagnostic.models

import androidx.annotation.DrawableRes

data class BatteryFunction(
    val id: String,
    val name: String,
    @DrawableRes val icon: Int,
    val description: String
)
