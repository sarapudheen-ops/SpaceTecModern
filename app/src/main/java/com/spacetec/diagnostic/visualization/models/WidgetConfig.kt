package com.spacetec.diagnostic.visualization.models

import android.graphics.Color
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed class WidgetConfig : Parcelable {
    @Parcelize
    data class GaugeConfig(
        val parameter: String,
        val minValue: Float = 0f,
        val maxValue: Float = 100f,
        val threshold: Float = 80f,
        val unit: String = ""
    ) : WidgetConfig()

    @Parcelize
    data class LineChartConfig(
        val parameters: List<String>,
        val timeWindow: Long = 300000L, // 5 minutes default
        val showLegend: Boolean = true
    ) : WidgetConfig()

    @Parcelize
    data class NumberDisplayConfig(
        val parameter: String,
        val format: String = "%.1f",
        val showTrend: Boolean = true,
        val unit: String = ""
    ) : WidgetConfig()

    @Parcelize
    data class StatusIndicatorConfig(
        val parameter: String,
        val thresholds: Map<Float, String> = mapOf(
            0f to "Low",
            50f to "Normal",
            80f to "High"
        ),
        val colors: Map<String, Int> = mapOf(
            "Low" to Color.GREEN,
            "Normal" to Color.BLUE,
            "High" to Color.RED
        )
    ) : WidgetConfig()
}
