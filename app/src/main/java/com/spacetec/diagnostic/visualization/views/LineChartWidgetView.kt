package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.spacetec.diagnostic.R

class LineChartWidgetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseWidgetView(context, attrs, defStyleAttr) {

    private val lineChart: LineChart by lazy { findViewById(R.id.lineChart) }
    private val dataSets = mutableMapOf<String, LineDataSet>()
    private var timeWindow: Long = 300000 // 5 minutes default
    private var maxPoints = 100

    override val layoutRes: Int = R.layout.widget_line_chart

    override fun setupView() {
        super.setupView()
        configureChart()
    }

    private fun configureChart() {
        with(lineChart) {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setPinchZoom(true)
            setDrawGridBackground(false)

            // X-axis configuration
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.granularity = 1f

            // Left Y-axis configuration
            axisLeft.setDrawGridLines(true)
            axisLeft.axisMinimum = 0f
            axisLeft.axisMaximum = 100f

            // Disable right Y-axis
            axisRight.isEnabled = false

            // Disable legend
            legend.isEnabled = false

            // Disable description
            description.isEnabled = false
        }
    }

    fun setupChart(
        title: String,
        parameters: List<String>,
        timeWindow: Long = 300000, // 5 minutes
        showLegend: Boolean = false
    ) {
        setTitle(title)
        this.timeWindow = timeWindow

        // Create a dataset for each parameter
        parameters.forEach { param ->
            val dataSet = LineDataSet(null, param).apply {
                color = getColorForParameter(param)
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                setDrawFilled(false)
            }
            dataSets[param] = dataSet
        }

        lineChart.legend.isEnabled = showLegend
    }

    fun updateData(values: Map<String, Float>) {
        val currentTime = System.currentTimeMillis()

        values.forEach { (param, value) ->
            val dataSet = dataSets[param] ?: return@forEach
            val entry = Entry((currentTime % timeWindow).toFloat(), value)
            dataSet.addEntry(entry)

            // Limit the number of points to display
            if (dataSet.entryCount > maxPoints) {
                dataSet.removeFirst()
            }

            // Update the chart data
            if (lineChart.data == null) {
                lineChart.data = LineData(dataSet)
            } else if (lineChart.data.dataSetCount == 0) {
                lineChart.data = LineData(dataSet)
            } else if (lineChart.data.getDataSetByLabel(param, false) == null) {
                lineChart.data.addDataSet(dataSet)
            }
        }

        lineChart.data?.notifyDataChanged()
        lineChart.notifyDataSetChanged()
        lineChart.invalidate()
    }

    override fun updateValue(value: Any) {
        if (value is Map<*, *>) {
            @Suppress("UNCHECKED_CAST")
            updateData(value as Map<String, Float>)
        }
    }

    override fun clearData() {
        dataSets.values.forEach { it.clear() }
        lineChart.clear()
        lineChart.invalidate()
    }

    override fun getWidgetType(): String = "LINE_CHART"

    override fun getCurrentData(): String {
        return dataSets.entries.joinToString("\n") { (param, dataSet) ->
            val lastValue = if (dataSet.entryCount > 0) {
                String.format("%.1f", dataSet.getEntryForIndex(dataSet.entryCount - 1).y)
            } else {
                "--"
            }
            "$param: $lastValue"
        }
    }

    fun setTimeWindow(millis: Long) {
        timeWindow = millis
        // Adjust max points based on time window
        maxPoints = (millis / 1000).toInt() // Roughly 1 point per second
        clearData()
    }

    private fun getColorForParameter(parameter: String): Int {
        return when (parameter.lowercase()) {
            "rpm" -> Color.RED
            "speed" -> Color.BLUE
            "temp" -> Color.RED
            "voltage" -> Color.GREEN
            "fuel" -> Color.BLUE
            else -> Color.GRAY
        }
    }
}
