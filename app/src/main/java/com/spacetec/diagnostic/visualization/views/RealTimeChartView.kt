package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.MotionEvent
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.ChartTouchListener
import com.github.mikephil.charting.listener.OnChartGestureListener
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.spacetec.diagnostic.visualization.models.DataPoint
import com.spacetec.diagnostic.visualization.models.DataSeries
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.HashMap
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class RealTimeChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LineChart(context, attrs, defStyleAttr) {

    private val dataSetsMap = HashMap<String, LineDataSet>()
    private val dataSeriesMap = HashMap<String, DataSeries>()
    private val maxDataPoints = 100
    private val updateInterval = 100L // Update every 100ms

    private var updateJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        setupChart()
        setupInteraction()
    }

    private fun setupChart() {
        // General chart settings
        description.isEnabled = false
        setTouchEnabled(true)
        setDrawGridBackground(false)
        isDragEnabled = true
        setScaleEnabled(true)
        setPinchZoom(true)

        // Background and styling
        setBackgroundColor(Color.WHITE)
        setNoDataText("No data available")

        // X-axis configuration
        xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            granularity = 1f
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return timeFormatter.format(Date(value.toLong()))
                }
            }
            textColor = Color.DKGRAY
        }

        // Left Y-axis configuration
        axisLeft.apply {
            setDrawGridLines(true)
            enableGridDashedLine(10f, 10f, 0f)
            setDrawZeroLine(true)
            textColor = Color.DKGRAY
        }

        // Disable right Y-axis
        axisRight.isEnabled = false

        // Legend configuration
        legend.apply {
            form = Legend.LegendForm.LINE
            textSize = 11f
            textColor = Color.DKGRAY
            verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
            orientation = Legend.LegendOrientation.HORIZONTAL
            setDrawInside(false)
        }

        // Initial empty data
        data = LineData()
    }

    private fun setupInteraction() {
        setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
            override fun onValueSelected(e: Entry?, h: Highlight?) {
                e?.let {
                    val seriesId = h?.dataSetIndex?.let { index ->
                        data.dataSets.getOrNull(index)?.label
                    }
                    // Notify listeners about selection
                }
            }

            override fun onNothingSelected() {
                // Handle deselection
            }
        })

        onChartGestureListener = object : OnChartGestureListener {
            override fun onChartGestureStart(me: MotionEvent?, lastPerformedGesture: ChartTouchListener.ChartGesture?) {}
            override fun onChartGestureEnd(me: MotionEvent?, lastPerformedGesture: ChartTouchListener.ChartGesture?) {}
            override fun onChartLongPressed(me: MotionEvent?) {}
            override fun onChartDoubleTapped(me: MotionEvent?) {
                // Reset zoom on double tap
                fitScreen()
            }
            override fun onChartSingleTapped(me: MotionEvent?) {}
            override fun onChartFling(me1: MotionEvent?, me2: MotionEvent?, velocityX: Float, velocityY: Float) {}
            override fun onChartScale(me: MotionEvent?, scaleX: Float, scaleY: Float) {}
            override fun onChartTranslate(me: MotionEvent?, dX: Float, dY: Float) {}
        }
    }

    fun addDataSeries(series: DataSeries) {
        dataSeriesMap[series.id] = series

        val dataSet = LineDataSet(mutableListOf(), series.name).apply {
            color = series.color
            setCircleColor(series.color)
            lineWidth = 2f
            circleRadius = 3f
            setDrawCircleHole(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            cubicIntensity = 0.2f
            setDrawFilled(true)
            fillAlpha = 30
            fillColor = series.color
        }

        dataSetsMap[series.id] = dataSet

        val lineData = data ?: LineData()
        lineData.addDataSet(dataSet)
        data = lineData

        // Add limit lines if normal range is specified
        series.normalRange?.let { range ->
            addNormalRangeLimitLines(range, series.color)
        }

        notifyDataSetChanged()
        invalidate()
    }

    fun removeDataSeries(seriesId: String) {
        dataSetsMap.remove(seriesId)?.let { dataSet ->
            data.removeDataSet(dataSet)
            dataSeriesMap.remove(seriesId)
            notifyDataSetChanged()
            invalidate()
        }
    }

    fun updateDataPoint(seriesId: String, dataPoint: DataPoint) {
        dataSetsMap[seriesId]?.let { dataSet ->
            dataSet.addEntry(Entry(dataPoint.timestamp.toFloat(), dataPoint.value))

            // Remove old entries to maintain window size
            while (dataSet.entryCount > maxDataPoints) {
                dataSet.removeFirst()
            }

            // Update the series data
            dataSeriesMap[seriesId]?.dataPoints?.apply {
                add(dataPoint)
                if (size > maxDataPoints) {
                    removeAt(0)
                }
            }

            data.notifyDataChanged()
            notifyDataSetChanged()

            // Auto-scroll to the latest data
            moveViewToX(data.xMax)
        }
    }

    fun startRealTimeUpdates(dataFlow: Flow<Map<String, Float>>) {
        updateJob?.cancel()
        updateJob = scope.launch {
            dataFlow.collect { updates ->
                updates.forEach { (seriesId, value) ->
                    dataSeriesMap[seriesId]?.let { series ->
                        val dataPoint = DataPoint(
                            timestamp = System.currentTimeMillis(),
                            value = value,
                            unit = series.unit
                        )
                        updateDataPoint(seriesId, dataPoint)
                    }
                }
                invalidate()
            }
        }
    }

    fun stopRealTimeUpdates() {
        updateJob?.cancel()
        updateJob = null
    }

    fun setTimeWindow(windowMillis: Long) {
        val now = System.currentTimeMillis()
        val startTime = now - windowMillis

        dataSetsMap.forEach { (seriesId, dataSet) ->
            val filteredEntries = dataSet.values.filter { entry ->
                entry.x >= startTime
            }

            dataSet.clear()
            filteredEntries.forEach { entry ->
                dataSet.addEntry(entry)
            }
        }

        notifyDataSetChanged()
        invalidate()
    }

    fun clearAllData() {
        dataSetsMap.values.forEach { it.clear() }
        dataSeriesMap.values.forEach { it.dataPoints.clear() }
        notifyDataSetChanged()
        invalidate()
    }

    fun setSeriesVisibility(seriesId: String, isVisible: Boolean) {
        dataSetsMap[seriesId]?.isVisible = isVisible
        dataSeriesMap[seriesId]?.let { it.copy(isVisible = isVisible) }
        notifyDataSetChanged()
        invalidate()
    }

    fun highlightAnomalies(seriesId: String, anomalies: List<DataPoint>) {
        dataSetsMap[seriesId]?.let { dataSet ->
            // Create highlight entries for anomalies
            val highlights = anomalies.mapNotNull { anomaly ->
                dataSet.getEntryForXValue(anomaly.timestamp.toFloat(), anomaly.value)?.let { entry ->
                    Highlight(
                        entry.x,
                        entry.y,
                        0f,
                        0f,
                        dataSetsMap.keys.indexOf(seriesId),
                        -1,
                        YAxis.AxisDependency.LEFT
                    )
                }
            }.toTypedArray()

            highlightValues(highlights)
        }
    }

    private fun addNormalRangeLimitLines(range: ClosedFloatingPointRange<Float>, color: Int) {
        val upperLimit = LimitLine(range.endInclusive, "Upper Limit").apply {
            lineWidth = 2f
            lineColor = Color.argb(100, Color.red(color), Color.green(color), Color.blue(color))
            enableDashedLine(10f, 10f, 0f)
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            textSize = 10f
        }

        val lowerLimit = LimitLine(range.start, "Lower Limit").apply {
            lineWidth = 2f
            lineColor = Color.argb(100, Color.red(color), Color.green(color), Color.blue(color))
            enableDashedLine(10f, 10f, 0f)
            labelPosition = LimitLine.LimitLabelPosition.RIGHT_BOTTOM
            textSize = 10f
        }

        axisLeft.addLimitLine(upperLimit)
        axisLeft.addLimitLine(lowerLimit)
    }

    fun exportChartImage(): Boolean {
        return saveToGallery("realtime_chart_${System.currentTimeMillis()}")
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        scope.cancel()
    }
}
