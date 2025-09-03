package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.spacetec.diagnostic.R

class NumberDisplayWidgetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseWidgetView(context, attrs, defStyleAttr) {

    private val valueText: TextView by lazy { findViewById(R.id.valueText) }
    private val unitText: TextView by lazy { findViewById(R.id.unitText) }
    private val trendIndicator: ImageView by lazy { findViewById(R.id.trendIndicator) }

    private var currentValue: Float = 0f
    private var previousValue: Float = 0f
    private var unit: String = ""
    private var format: String = "%.1f"
    private var showTrend: Boolean = true

    override val layoutRes: Int = R.layout.widget_number_display

    override fun setupView() {
        super.setupView()
        // Default setup
        setTitle("Value")
        this.unit = ""
    }

    fun setupDisplay(
        title: String,
        format: String = "%.1f",
        showTrend: Boolean = true,
        unit: String = ""
    ) {
        setTitle(title)
        this.format = format
        this.showTrend = showTrend
        this.unit = unit

        unitText.text = unit
        trendIndicator.visibility = if (showTrend) View.VISIBLE else View.GONE
    }

    override fun updateValue(value: Any) {
        previousValue = currentValue
        currentValue = when (value) {
            is Float -> value
            is Double -> value.toFloat()
            is Int -> value.toFloat()
            else -> 0f
        }

        valueText.text = String.format("$format $unit", currentValue).trim()

        if (showTrend && previousValue != 0f) {
            updateTrendIndicator()
        }
    }

    private fun updateTrendIndicator() {
        if (currentValue > previousValue) {
            // Up trend
            trendIndicator.setImageResource(R.drawable.ic_trending_up)
            trendIndicator.setColorFilter(ContextCompat.getColor(context, R.color.green_500))
        } else if (currentValue < previousValue) {
            // Down trend
            trendIndicator.setImageResource(R.drawable.ic_trending_down)
            trendIndicator.setColorFilter(ContextCompat.getColor(context, R.color.red_500))
        } else {
            // No change
            trendIndicator.setImageResource(R.drawable.ic_trending_flat)
            trendIndicator.setColorFilter(ContextCompat.getColor(context, R.color.gray_500))
        }
    }

    override fun clearData() {
        currentValue = 0f
        previousValue = 0f
        valueText.text = "-- $unit"
        trendIndicator.visibility = View.INVISIBLE
    }

    override fun getWidgetType(): String = "NUMBER_DISPLAY"

    override fun getCurrentData(): String = String.format("$format $unit", currentValue).trim()

    fun setUnit(unit: String) {
        this.unit = unit
        unitText.text = unit
    }
}
