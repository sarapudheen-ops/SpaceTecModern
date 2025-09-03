package com.spacetec.diagnostic.visualization.models

import android.os.Parcelable
import java.util.UUID
import kotlinx.parcelize.Parcelize

@Parcelize
data class DashboardWidgetV2(
    val id: String = UUID.randomUUID().toString(),
    val type: WidgetType,
    val title: String,
    val position: WidgetPosition,
    val size: WidgetSize,
    val config: WidgetConfig
) : Parcelable
