package com.spacetec.diagnostic.visualization.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.spacetec.diagnostic.R

class GaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = ContextCompat.getColor(context, R.color.text_primary)
        textSize = resources.getDimension(R.dimen.text_medium)
    }

    private var minValue = 0f
    private var maxValue = 100f
    private var currentValue = 0f
    private var strokeWidth = 0f
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    private var startAngle = 135f
    private var sweepAngle = 270f
    private var threshold = 80f

    init {
        strokeWidth = resources.getDimension(R.dimen.gauge_stroke_width)
        paint.strokeWidth = strokeWidth
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f
        radius = (w.coerceAtMost(h) - strokeWidth) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw background arc
        paint.color = ContextCompat.getColor(context, R.color.grey_300)
        drawArc(canvas, 1f)

        // Draw progress arc
        val progress = (currentValue - minValue) / (maxValue - minValue)
        paint.color = ContextCompat.getColor(context, R.color.colorPrimary)
        drawArc(canvas, progress)

        // Draw current value text
        val text = "${currentValue.toInt()}"
        val textY = centerY - (textPaint.descent() + textPaint.ascent()) / 2
        canvas.drawText(text, centerX, textY, textPaint)
    }

    private fun drawArc(canvas: Canvas, progress: Float) {
        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )
        canvas.drawArc(rect, startAngle, sweepAngle * progress, false, paint)
    }

    fun setMinMax(min: Float, max: Float) {
        minValue = min
        maxValue = max
        invalidate()
    }

    fun setValue(value: Float) {
        currentValue = value.coerceIn(minValue, maxValue)
        invalidate()
    }

    fun setStrokeWidth(width: Float) {
        strokeWidth = width
        paint.strokeWidth = width
        requestLayout()
        invalidate()
    }

    fun setTextSize(size: Float) {
        textPaint.textSize = size
        invalidate()
    }

    fun setThreshold(value: Float) {
        threshold = value
        invalidate()
    }
}
