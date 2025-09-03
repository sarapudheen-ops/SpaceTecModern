package com.spacetec.diagnostic.ui.dashboard

data class DashboardWidget(
    val id: Int = 0,
    val widgetType: WidgetType,
    val dataSource: String,
    val label: String,
    val unit: String,
    val minValue: Float,
    val maxValue: Float,
    val warningThreshold: Float? = null,
    val criticalThreshold: Float? = null,
    val position: Int,
    val size: String, // e.g., "1x1", "2x1", "2x2"
    val refreshRate: Int = 1000, // milliseconds
    val isEnabled: Boolean = true
) {
    enum class WidgetType {
        GAUGE,
        CHART,
        TEXT,
        GRAPH,
        BAR,
        NUMERIC
    }
}
