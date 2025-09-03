package com.spacetec.diagnostic.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

/**
 * Custom gauge view to replace SpeedView library
 */
open class GaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Properties
    var minSpeed: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    var maxSpeed: Float = 100f
        set(value) {
            field = value
            invalidate()
        }

    var currentSpeed: Float = 0f
        private set

    var unit: String = ""
        set(value) {
            field = value
            invalidate()
        }

    var speedTextSize: Float = 48f
        set(value) {
            field = value
            speedTextPaint.textSize = value
            invalidate()
        }

    var unitTextSize: Float = 24f
        set(value) {
            field = value
            unitTextPaint.textSize = value
            invalidate()
        }

    // Colors
    private var gaugeBackgroundColor = Color.parseColor("#E0E0E0")
    private var gaugeProgressColor = Color.parseColor("#2196F3")
    private var needleColor = Color.parseColor("#FF5722")
    private var textColor = Color.BLACK

    // Sections for colored zones
    private val sections = mutableListOf<Section>()

    // Paints
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val speedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val unitTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Geometry
    private val rect = RectF()
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f

    init {
        backgroundPaint.apply {
            color = gaugeBackgroundColor
            style = Paint.Style.STROKE
            strokeWidth = 40f
            strokeCap = Paint.Cap.ROUND
        }

        progressPaint.apply {
            color = gaugeProgressColor
            style = Paint.Style.STROKE
            strokeWidth = 40f
            strokeCap = Paint.Cap.ROUND
        }

        needlePaint.apply {
            color = needleColor
            style = Paint.Style.FILL
        }

        speedTextPaint.apply {
            color = textColor
            textSize = speedTextSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        unitTextPaint.apply {
            color = textColor
            textSize = unitTextSize
            textAlign = Paint.Align.CENTER
        }

        sectionPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 40f
            strokeCap = Paint.Cap.ROUND
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        centerX = w / 2f
        centerY = h * 0.6f
        radius = min(w, h) * 0.35f

        rect.set(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw background arc
        canvas.drawArc(rect, 135f, 270f, false, backgroundPaint)

        // Draw sections if any
        if (sections.isNotEmpty()) {
            sections.forEach { section ->
                sectionPaint.color = section.color
                val startAngle = 135f + (section.startOffset * 270f)
                val sweepAngle = (section.endOffset - section.startOffset) * 270f
                canvas.drawArc(rect, startAngle, sweepAngle, false, sectionPaint)
            }
        }

        // Draw progress arc
        val progress = (currentSpeed - minSpeed) / (maxSpeed - minSpeed)
        val sweepAngle = progress * 270f
        canvas.drawArc(rect, 135f, sweepAngle, false, progressPaint)

        // Draw needle
        drawNeedle(canvas, progress)

        // Draw speed text if visible
        if (speedTextSize > 0) {
            val speedText = String.format("%.0f", currentSpeed)
            canvas.drawText(speedText, centerX, centerY + 20, speedTextPaint)
        }

        // Draw unit text if visible
        if (unitTextSize > 0 && unit.isNotEmpty()) {
            canvas.drawText(unit, centerX, centerY + 60, unitTextPaint)
        }
    }

    private fun drawNeedle(canvas: Canvas, progress: Float) {
        val angle = 135f + (progress * 270f)
        val angleRad = Math.toRadians(angle.toDouble())

        val needleLength = radius * 0.8f
        val needleEndX = centerX + cos(angleRad).toFloat() * needleLength
        val needleEndY = centerY + sin(angleRad).toFloat() * needleLength

        // Draw needle line
        val needleLinePaint = Paint(needlePaint).apply {
            strokeWidth = 6f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(centerX, centerY, needleEndX, needleEndY, needleLinePaint)

        // Draw center circle
        canvas.drawCircle(centerX, centerY, 15f, needlePaint)
    }

    fun speedTo(speed: Float) {
        currentSpeed = speed.coerceIn(minSpeed, maxSpeed)
        invalidate()
    }

    fun setMinMaxSpeed(min: Float, max: Float) {
        minSpeed = min
        maxSpeed = max
        invalidate()
    }

    fun clearSections() {
        sections.clear()
        invalidate()
    }

    fun addSections(vararg newSections: Section) {
        sections.addAll(newSections)
        invalidate()
    }

    data class Section(
        val startOffset: Float,
        val endOffset: Float,
        val color: Int
    )
}

/**
 * Different gauge styles as separate classes extending GaugeView
 */
class SpeedView(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
class AwesomeSpeedometer(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
class RaySpeedometer(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
class DeluxeSpeedView(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
class TubeSpeedometer(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
class ProgressiveGauge(context: Context, attrs: AttributeSet? = null) : GaugeView(context, attrs)
