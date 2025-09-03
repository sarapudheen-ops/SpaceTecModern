package com.spacetec.diagnostic.ui.visualization

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class Car3DVisualizationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var currentRotation = 0f
    private var currentViewMode = ViewMode.EXTERIOR
    private val componentHighlights = mutableMapOf<CarComponent, AlertSeverity>()
    private var isConnected = false
    private var componentClickListener: ((CarComponent) -> Unit)? = null

    private val paint = Paint().apply {
        isAntiAlias = true
        textSize = 48f
        color = Color.WHITE
    }

    private val highlightPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    init {
        setBackgroundColor(Color.BLACK)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw a simple car representation
        drawSimpleCar(canvas)

        // Draw component highlights
        drawComponentHighlights(canvas)

        // Draw connection status
        drawConnectionStatus(canvas)
    }

    private fun drawSimpleCar(canvas: Canvas) {
        val centerX = width / 2f
        val centerY = height / 2f

        // Draw car body (simplified rectangle)
        paint.color = Color.GRAY
        paint.style = Paint.Style.FILL
        canvas.drawRect(
            centerX - 100f,
            centerY - 200f,
            centerX + 100f,
            centerY + 200f,
            paint
        )

        // Draw wheels
        paint.color = Color.DKGRAY
        canvas.drawCircle(centerX - 80f, centerY - 150f, 20f, paint) // Front left
        canvas.drawCircle(centerX + 80f, centerY - 150f, 20f, paint) // Front right
        canvas.drawCircle(centerX - 80f, centerY + 150f, 20f, paint) // Rear left
        canvas.drawCircle(centerX + 80f, centerY + 150f, 20f, paint) // Rear right

        // Draw engine compartment
        paint.color = Color.LTGRAY
        canvas.drawRect(
            centerX - 80f,
            centerY - 200f,
            centerX + 80f,
            centerY - 100f,
            paint
        )
    }

    private fun drawComponentHighlights(canvas: Canvas) {
        val centerX = width / 2f
        val centerY = height / 2f

        componentHighlights.forEach { (component, severity) ->
            highlightPaint.color = when (severity) {
                AlertSeverity.CRITICAL -> Color.RED
                AlertSeverity.HIGH -> Color.YELLOW
                AlertSeverity.MEDIUM -> Color.BLUE
                AlertSeverity.LOW -> Color.GREEN
            }

            // Draw highlight based on component position
            val (x, y) = getComponentPosition(component, centerX, centerY)
            canvas.drawCircle(x, y, 30f, highlightPaint)
        }
    }

    private fun drawConnectionStatus(canvas: Canvas) {
        paint.color = if (isConnected) Color.GREEN else Color.RED
        paint.textSize = 24f
        val text = if (isConnected) "Scanner Connected" else "Scanner Disconnected"
        canvas.drawText(text, 20f, 50f, paint)
    }

    private fun getComponentPosition(component: CarComponent, centerX: Float, centerY: Float): Pair<Float, Float> {
        return when (component) {
            CarComponent.ENGINE_BLOCK -> Pair(centerX, centerY - 150f)
            CarComponent.MAF_SENSOR -> Pair(centerX + 40f, centerY - 150f)
            CarComponent.BATTERY -> Pair(centerX + 60f, centerY - 100f)
            CarComponent.ALTERNATOR -> Pair(centerX - 60f, centerY - 100f)
            CarComponent.TRANSMISSION -> Pair(centerX, centerY)
            CarComponent.ABS_FRONT_LEFT -> Pair(centerX - 80f, centerY - 150f)
            CarComponent.ABS_FRONT_RIGHT -> Pair(centerX + 80f, centerY - 150f)
            CarComponent.ABS_REAR_LEFT -> Pair(centerX - 80f, centerY + 150f)
            CarComponent.ABS_REAR_RIGHT -> Pair(centerX + 80f, centerY + 150f)
            else -> Pair(centerX, centerY)
        }
    }

    fun rotateCamera(degrees: Float) {
        currentRotation += degrees
        invalidate()
    }

    fun setViewMode(viewMode: ViewMode) {
        currentViewMode = viewMode
        invalidate()
    }

    fun highlightComponent(component: CarComponent, severity: AlertSeverity, description: String) {
        componentHighlights[component] = severity
        invalidate()
    }

    fun clearAlerts() {
        componentHighlights.clear()
        invalidate()
    }

    fun showScannerConnected() {
        isConnected = true
        invalidate()
    }

    fun showScannerDisconnected() {
        isConnected = false
        invalidate()
    }

    fun setOnComponentClickListener(listener: (CarComponent) -> Unit) {
        componentClickListener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val x = event.x
            val y = event.y

            // Check if touch is on any component
            val centerX = width / 2f
            val centerY = height / 2f

            for (component in CarComponent.values()) {
                val (compX, compY) = getComponentPosition(component, centerX, centerY)
                val distance = kotlin.math.sqrt(((x - compX) * (x - compX) + (y - compY) * (y - compY)).toDouble())

                if (distance < 40) { // Touch radius
                    componentClickListener?.invoke(component)
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    fun getComponentDetails(component: CarComponent): Map<String, String> {
        return mapOf(
            "Component" to component.name,
            "Status" to "OK",
            "Voltage" to "12.5V"
        )
    }
}
