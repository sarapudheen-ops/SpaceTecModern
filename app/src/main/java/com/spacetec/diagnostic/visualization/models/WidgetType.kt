package com.spacetec.diagnostic.visualization.models

import com.spacetec.diagnostic.R

enum class WidgetType(val displayName: String, val iconRes: Int) {
    LINE_CHART("Line Chart", R.drawable.ic_line_chart),
    GAUGE("Gauge", R.drawable.ic_gauge),
    NUMBER_DISPLAY("Number", R.drawable.ic_number_display),
    STATUS_INDICATOR("Status", R.drawable.ic_status_indicator)
}
