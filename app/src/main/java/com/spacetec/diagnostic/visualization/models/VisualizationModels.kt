package com.spacetec.diagnostic.visualization.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

// Data point for real-time graph plotting
data class DataPoint(
    val timestamp: Long = System.currentTimeMillis(),
    val value: Float,
    val unit: String = "",
    val label: String = ""
)

// Series of data points for a specific parameter
data class DataSeries(
    val id: String,
    val name: String,
    val dataPoints: MutableList<DataPoint> = mutableListOf(),
    val color: Int,
    val minValue: Float? = null,
    val maxValue: Float? = null,
    val normalRange: ClosedFloatingPointRange<Float>? = null,
    val unit: String = "",
    val isVisible: Boolean = true
)

// Historical data container
data class HistoricalData(
    val parameter: String,
    val data: List<DataPoint>,
    val aggregationType: AggregationType = AggregationType.AVERAGE,
    val timeRange: TimeRange
)

enum class AggregationType {
    AVERAGE,
    MINIMUM,
    MAXIMUM,
    SUM,
    COUNT
}

data class TimeRange(
    val start: Long,
    val end: Long,
    val interval: TimeInterval = TimeInterval.AUTO
)

enum class TimeInterval {
    AUTO,
    SECOND,
    MINUTE,
    HOUR,
    DAY,
    WEEK,
    MONTH
}

// Trend analysis result
data class TrendAnalysis(
    val parameter: String,
    val trendType: TrendType,
    val slope: Float,
    val rSquared: Float,
    val prediction: List<DataPoint>,
    val anomalies: List<AnomalyPoint>
)

enum class TrendType {
    INCREASING,
    DECREASING,
    STABLE,
    OSCILLATING,
    UNKNOWN
}

data class AnomalyPoint(
    val dataPoint: DataPoint,
    val severity: AnomalySeverity,
    val reason: String
)

enum class AnomalySeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

// Comparative analysis models
data class ComparisonResult(
    val baseParameter: String,
    val comparedParameter: String,
    val correlation: Float,
    val differenceStats: DifferenceStatistics,
    val insights: List<String>
)

data class DifferenceStatistics(
    val meanDifference: Float,
    val standardDeviation: Float,
    val maxDifference: Float,
    val minDifference: Float
)

// Dashboard widget models - moved to separate files
@Parcelize
data class WidgetPosition(
    val row: Int,
    val column: Int
) : Parcelable

@Parcelize
data class WidgetSize(
    val width: Int,
    val height: Int
) : Parcelable

// Real-time streaming data
data class StreamingDataUpdate(
    val parameter: String,
    val value: Float,
    val timestamp: Long = System.currentTimeMillis(),
    val quality: DataQuality = DataQuality.GOOD
)

enum class DataQuality {
    GOOD,
    UNCERTAIN,
    BAD,
    NO_DATA
}

// Chart interaction events
sealed class ChartInteractionEvent {
    data class DataPointSelected(val series: String, val dataPoint: DataPoint) : ChartInteractionEvent()
    data class RangeSelected(val startX: Float, val endX: Float) : ChartInteractionEvent()
    data class Zoomed(val scaleX: Float, val scaleY: Float) : ChartInteractionEvent()
    data class Panned(val deltaX: Float, val deltaY: Float) : ChartInteractionEvent()
}
