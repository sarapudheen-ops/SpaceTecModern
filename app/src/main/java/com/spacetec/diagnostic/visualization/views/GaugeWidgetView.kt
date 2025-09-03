package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.util.AttributeSet
import android.widget.TextView
import com.spacetec.diagnostic.R

class GaugeWidgetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseWidgetView(context, attrs, defStyleAttr) {

    private val gaugeView: GaugeView by lazy { findViewById(R.id.gaugeView) }
    private val valueText: TextView by lazy { findViewById(R.id.valueText) }
    private val unitText: TextView by lazy { findViewById(R.id.unitText) }
    private var currentValue: Float = 0f
    private var unit: String = ""

    override val layoutRes: Int = R.layout.widget_gauge

    override fun setupView() {
        super.setupView()
        gaugeView.setMinMax(0f, 100f)
    }

    fun setupGauge(
        title: String,
        minValue: Float = 0f,
        maxValue: Float = 100f,
        threshold: Float = 80f,
        unit: String = ""
    ) {
        setTitle(title)
        this.unit = unit
        unitText.text = unit
        gaugeView.setMinMax(minValue, maxValue)
        gaugeView.setThreshold(threshold)
    }

    override fun updateValue(value: Any) {
        currentValue = when (value) {
            is Float -> value
            is Double -> value.toFloat()
            is Int -> value.toFloat()
            else -> 0f
        }

        gaugeView.setValue(currentValue)
        valueText.text = String.format("%.1f %s", currentValue, unit).trim()
    }

    override fun clearData() {
        gaugeView.setValue(0f)
        valueText.text = "-- $unit"
    }

    override fun getWidgetType(): String = "GAUGE"

    override fun getCurrentData(): String = String.format("%.1f %s", currentValue, unit).trim()
}
