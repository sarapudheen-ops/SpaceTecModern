package com.spacetec.diagnostic.visualization.analysis

import com.spacetec.diagnostic.visualization.models.*
import kotlin.math.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TrendAnalysisEngine {

    companion object {
        private const val MIN_DATA_POINTS = 10
        private const val ANOMALY_THRESHOLD_FACTOR = 2.5 // Standard deviations from mean
        private const val TREND_SIGNIFICANCE_THRESHOLD = 0.05
    }

    /**
     * Analyze trends in the given data series
     */
    suspend fun analyzeTrend(
        parameter: String,
        dataPoints: List<DataPoint>
    ): TrendAnalysis = withContext(Dispatchers.Default) {
        if (dataPoints.size < MIN_DATA_POINTS) {
            return@withContext TrendAnalysis(
                parameter = parameter,
                trendType = TrendType.UNKNOWN,
                slope = 0f,
                rSquared = 0f,
                prediction = emptyList(),
                anomalies = emptyList()
            )
        }

        // Prepare data for analysis
        val values = dataPoints.map { it.value.toDouble() }
        val timestamps = dataPoints.map { it.timestamp.toDouble() }

        // Calculate linear regression
        val regression = calculateLinearRegression(timestamps, values)

        // Determine trend type
        val trendType = determineTrendType(values, regression.slope)

        // Detect anomalies
        val anomalies = detectAnomalies(dataPoints, regression)

        // Generate predictions
        val predictions = generatePredictions(dataPoints, regression)

        return@withContext TrendAnalysis(
            parameter = parameter,
            trendType = trendType,
            slope = regression.slope.toFloat(),
            rSquared = regression.rSquared.toFloat(),
            prediction = predictions,
            anomalies = anomalies
        )
    }

    /**
     * Compare two data series and find correlations
     */
    suspend fun compareDataSeries(
        baseParameter: String,
        baseSeries: List<DataPoint>,
        comparedParameter: String,
        comparedSeries: List<DataPoint>
    ): ComparisonResult = withContext(Dispatchers.Default) {
        // Align data points by timestamp
        val alignedData = alignDataPoints(baseSeries, comparedSeries)

        if (alignedData.isEmpty()) {
            return@withContext ComparisonResult(
                baseParameter = baseParameter,
                comparedParameter = comparedParameter,
                correlation = 0f,
                differenceStats = DifferenceStatistics(0f, 0f, 0f, 0f),
                insights = listOf("Insufficient aligned data points for comparison")
            )
        }

        // Calculate correlation coefficient
        val correlation = calculateCorrelation(
            alignedData.map { it.first.value.toDouble() },
            alignedData.map { it.second.value.toDouble() }
        )

        // Calculate difference statistics
        val differences = alignedData.map { it.first.value - it.second.value }
        val diffStats = DifferenceStatistics(
            meanDifference = differences.average().toFloat(),
            standardDeviation = calculateStandardDeviation(differences.map { it.toDouble() }).toFloat(),
            maxDifference = differences.maxOrNull() ?: 0f,
            minDifference = differences.minOrNull() ?: 0f
        )

        // Generate insights
        val insights = generateComparisonInsights(
            baseParameter,
            comparedParameter,
            correlation,
            diffStats
        )

        return@withContext ComparisonResult(
            baseParameter = baseParameter,
            comparedParameter = comparedParameter,
            correlation = correlation.toFloat(),
            differenceStats = diffStats,
            insights = insights
        )
    }

    /**
     * Detect seasonal patterns in historical data
     */
    suspend fun detectSeasonalPatterns(
        parameter: String,
        historicalData: List<DataPoint>,
        periodType: TimeInterval
    ): SeasonalPattern? = withContext(Dispatchers.Default) {
        // Group data by period
        val groupedData = groupDataByPeriod(historicalData, periodType)

        if (groupedData.size < 2) {
            return@withContext null
        }

        // Calculate pattern strength
        val patternStrength = calculatePatternStrength(groupedData)

        if (patternStrength < 0.5) {
            return@withContext null
        }

        // Extract pattern characteristics
        val pattern = extractSeasonalPattern(groupedData)

        return@withContext SeasonalPattern(
            parameter = parameter,
            periodType = periodType,
            strength = patternStrength,
            pattern = pattern,
            nextPrediction = predictNextCycle(pattern, historicalData.last().timestamp)
        )
    }

    private fun calculateLinearRegression(x: List<Double>, y: List<Double>): RegressionResult {
        val n = x.size
        val sumX = x.sum()
        val sumY = y.sum()
        val sumXY = x.zip(y).sumOf { it.first * it.second }
        val sumX2 = x.sumOf { it * it }
        val sumY2 = y.sumOf { it * it }

        val slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX)
        val intercept = (sumY - slope * sumX) / n

        // Calculate R-squared
        val yMean = sumY / n
        val totalSS = y.sumOf { (it - yMean) * (it - yMean) }
        val residualSS = x.zip(y).sumOf { (xi, yi) ->
            val predicted = slope * xi + intercept
            (yi - predicted) * (yi - predicted)
        }
        val rSquared = if (totalSS > 0) 1 - (residualSS / totalSS) else 0.0

        return RegressionResult(slope, intercept, rSquared)
    }

    private fun determineTrendType(values: List<Double>, slope: Double): TrendType {
        val meanValue = values.average()
        val normalizedSlope = slope / meanValue

        return when {
            abs(normalizedSlope) < TREND_SIGNIFICANCE_THRESHOLD -> {
                // Check for oscillation
                if (detectOscillation(values)) TrendType.OSCILLATING else TrendType.STABLE
            }
            normalizedSlope > 0 -> TrendType.INCREASING
            else -> TrendType.DECREASING
        }
    }

    private fun detectOscillation(values: List<Double>): Boolean {
        if (values.size < 4) return false

        var directionChanges = 0
        var lastDirection = 0

        for (i in 1 until values.size) {
            val currentDirection = (values[i] - values[i - 1]).sign.toInt()
            if (currentDirection != 0 && currentDirection != lastDirection && lastDirection != 0) {
                directionChanges++
            }
            if (currentDirection != 0) {
                lastDirection = currentDirection
            }
        }

        return directionChanges > values.size / 3
    }

    private fun detectAnomalies(
        dataPoints: List<DataPoint>,
        regression: RegressionResult
    ): List<AnomalyPoint> {
        val residuals = dataPoints.map { point ->
            val predicted = regression.slope * point.timestamp + regression.intercept
            abs(point.value - predicted)
        }

        val mean = residuals.average()
        val stdDev = calculateStandardDeviation(residuals.map { it.toDouble() })
        val threshold = mean + ANOMALY_THRESHOLD_FACTOR * stdDev

        return dataPoints.zip(residuals).mapNotNull { (point, residual) ->
            if (residual > threshold) {
                val severity = when {
                    residual > threshold * 2 -> AnomalySeverity.CRITICAL
                    residual > threshold * 1.5 -> AnomalySeverity.HIGH
                    residual > threshold * 1.2 -> AnomalySeverity.MEDIUM
                    else -> AnomalySeverity.LOW
                }

                AnomalyPoint(
                    dataPoint = point,
                    severity = severity,
                    reason = "Value deviates significantly from expected trend"
                )
            } else {
                null
            }
        }
    }

    private fun generatePredictions(
        dataPoints: List<DataPoint>,
        regression: RegressionResult
    ): List<DataPoint> {
        val lastTimestamp = dataPoints.last().timestamp
        val averageInterval = if (dataPoints.size > 1) {
            (lastTimestamp - dataPoints.first().timestamp) / (dataPoints.size - 1)
        } else {
            60000L // Default to 1 minute
        }

        return (1..5).map { i ->
            val futureTimestamp = lastTimestamp + (i * averageInterval)
            val predictedValue = (regression.slope * futureTimestamp + regression.intercept).toFloat()

            DataPoint(
                timestamp = futureTimestamp,
                value = predictedValue,
                unit = dataPoints.first().unit,
                label = "Predicted"
            )
        }
    }

    private fun alignDataPoints(
        series1: List<DataPoint>,
        series2: List<DataPoint>
    ): List<Pair<DataPoint, DataPoint>> {
        val tolerance = 1000L // 1 second tolerance
        val aligned = mutableListOf<Pair<DataPoint, DataPoint>>()

        for (point1 in series1) {
            val closestPoint = series2.minByOrNull { abs(it.timestamp - point1.timestamp) }

            if (closestPoint != null && abs(closestPoint.timestamp - point1.timestamp) <= tolerance) {
                aligned.add(point1 to closestPoint)
            }
        }

        return aligned
    }

    private fun calculateCorrelation(x: List<Double>, y: List<Double>): Double {
        if (x.size != y.size || x.isEmpty()) return 0.0

        val xMean = x.average()
        val yMean = y.average()

        val numerator = x.zip(y).sumOf { (xi, yi) ->
            (xi - xMean) * (yi - yMean)
        }

        val xStdDev = sqrt(x.sumOf { (it - xMean) * (it - xMean) })
        val yStdDev = sqrt(y.sumOf { (it - yMean) * (it - yMean) })

        return if (xStdDev * yStdDev > 0) {
            numerator / (xStdDev * yStdDev)
        } else {
            0.0
        }
    }

    private fun calculateStandardDeviation(values: List<Double>): Double {
        val mean = values.average()
        val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
        return sqrt(variance)
    }

    private fun generateComparisonInsights(
        baseParameter: String,
        comparedParameter: String,
        correlation: Double,
        diffStats: DifferenceStatistics
    ): List<String> {
        val insights = mutableListOf<String>()

        // Correlation insight
        when {
            correlation > 0.8 -> insights.add(
                "Strong positive correlation between $baseParameter and $comparedParameter"
            )
            correlation > 0.5 -> insights.add(
                "Moderate positive correlation between $baseParameter and $comparedParameter"
            )
            correlation < -0.8 -> insights.add(
                "Strong negative correlation between $baseParameter and $comparedParameter"
            )
            correlation < -0.5 -> insights.add(
                "Moderate negative correlation between $baseParameter and $comparedParameter"
            )
            else -> insights.add("Weak or no correlation between $baseParameter and $comparedParameter")
        }

        // Difference insights
        if (abs(diffStats.meanDifference) > diffStats.standardDeviation * 2) {
            insights.add("Significant systematic difference detected between parameters")
        }

        if (diffStats.standardDeviation > abs(diffStats.meanDifference)) {
            insights.add("High variability in differences suggests inconsistent relationship")
        }

        return insights
    }

    private fun groupDataByPeriod(
        data: List<DataPoint>,
        periodType: TimeInterval
    ): Map<Int, List<DataPoint>> {
        return data.groupBy { point ->
            val date = java.util.Date(point.timestamp)
            val calendar = java.util.Calendar.getInstance().apply { time = date }

            when (periodType) {
                TimeInterval.HOUR -> calendar.get(java.util.Calendar.HOUR_OF_DAY)
                TimeInterval.DAY -> calendar.get(java.util.Calendar.DAY_OF_WEEK)
                TimeInterval.WEEK -> calendar.get(java.util.Calendar.WEEK_OF_YEAR)
                TimeInterval.MONTH -> calendar.get(java.util.Calendar.MONTH)
                else -> 0
            }
        }
    }

    private fun calculatePatternStrength(groupedData: Map<Int, List<DataPoint>>): Double {
        val averages = groupedData.mapValues { (_, points) ->
            points.map { it.value }.average()
        }

        val overallMean = averages.values.average()
        val variance = averages.values.sumOf { (it - overallMean) * (it - overallMean) } / averages.size

        return sqrt(variance) / overallMean
    }

    private fun extractSeasonalPattern(groupedData: Map<Int, List<DataPoint>>): Map<Int, Double> {
        return groupedData.mapValues { (_, points) ->
            points.map { it.value.toDouble() }.average()
        }
    }

    private fun predictNextCycle(
        pattern: Map<Int, Double>,
        lastTimestamp: Long
    ): List<DataPoint> {
        return pattern.map { (period, value) ->
            DataPoint(
                timestamp = lastTimestamp + (period * 3600000L), // Assuming hourly for simplicity
                value = value.toFloat(),
                label = "Seasonal Prediction"
            )
        }
    }

    private data class RegressionResult(
        val slope: Double,
        val intercept: Double,
        val rSquared: Double
    )
}

data class SeasonalPattern(
    val parameter: String,
    val periodType: TimeInterval,
    val strength: Double,
    val pattern: Map<Int, Double>,
    val nextPrediction: List<DataPoint>
)
