package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.util.AttributeSet
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.spacetec.diagnostic.R

class StatusIndicatorWidgetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : BaseWidgetView(context, attrs, defStyleAttr) {

    private val statusText: TextView by lazy { findViewById(R.id.statusText) }
    private var currentStatus: String = ""
    private var currentValue: Float = 0f
    private var thresholds = mapOf<Float, String>()
    private var statusColors = mapOf<String, Int>()

    override val layoutRes: Int = R.layout.widget_status_indicator

    fun setupIndicator(
        title: String,
        thresholds: Map<Float, String> = emptyMap(),
        colors: Map<String, Int> = emptyMap()
    ) {
        setTitle(title)
        this.thresholds = thresholds
        this.statusColors = colors
        updateStatus("")
    }

    fun updateStatus(status: String) {
        currentStatus = status.ifEmpty { "--" }
        statusText.text = currentStatus

        // Update color based on status if available
        val color = statusColors[status] ?: ContextCompat.getColor(context, R.color.text_primary)
        statusText.setTextColor(color)
    }

    private fun updateValue(value: Float) {
        currentValue = value
        // Find the appropriate status based on thresholds
        val status = thresholds.entries
            .filter { (threshold, _) -> value >= threshold }
            .maxByOrNull { it.key }
            ?.value ?: "Unknown"

        updateStatus(status)
    }

    override fun updateValue(value: Any) {
        when (value) {
            is Float -> updateValue(value)
            is Double -> updateValue(value.toFloat())
            is Int -> updateValue(value.toFloat())
            is String -> updateStatus(value)
        }
    }

    override fun clearData() {
        currentStatus = "--"
        currentValue = 0f
        statusText.text = currentStatus
        statusText.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
    }

    override fun getWidgetType(): String = "STATUS_INDICATOR"

    override fun getCurrentData(): String = currentStatus
}
