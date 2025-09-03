package com.spacetec.diagnostic.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dashboard_widgets")
data class DashboardWidgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val widgetType: String,
    val dataSource: String,
    val label: String,
    val unit: String,
    val minValue: Float,
    val maxValue: Float,
    val warningThreshold: Float?,
    val criticalThreshold: Float?,
    val position: Int,
    val size: String,
    val refreshRate: Int,
    val isEnabled: Boolean = true
)
