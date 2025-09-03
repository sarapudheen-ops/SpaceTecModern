package com.spacetec.diagnostic.services.tpms

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * TPMS Report Generator
 * Generates professional PDF reports for TPMS sensor data
 * Based on Autel's implementation with enhancements
 */
class TpmsReportGenerator(private val context: Context) {

    data class VehicleInfo(
        val make: String,
        val model: String,
        val year: Int,
        val vin: String,
        val licensePlate: String = "",
        val mileage: Int = 0
    )

    data class TpmsSensorData(
        val position: SensorPosition,
        val sensorId: String,
        val pressure: Float,
        val temperature: Float,
        val batteryStatus: BatteryStatus,
        val signalStrength: Int,
        val lastUpdate: Date
    )

    data class ShopInfo(
        val name: String,
        val address: String,
        val phone: String,
        val email: String = "",
        val logo: Bitmap? = null
    )

    enum class SensorPosition {
        FRONT_LEFT,
        FRONT_RIGHT,
        REAR_LEFT,
        REAR_RIGHT,
        SPARE
    }

    enum class BatteryStatus {
        GOOD,
        LOW,
        CRITICAL,
        UNKNOWN
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private val fileDateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    fun generateReport(
        sensorData: List<TpmsSensorData>,
        vehicleInfo: VehicleInfo,
        technician: String,
        shopInfo: ShopInfo? = null,
        notes: String = ""
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        var y = 50f

        // Draw header with shop info
        y = drawHeader(canvas, paint, shopInfo, y)

        // Draw title
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.parseColor("#FF6B35") // TPMS primary color
        canvas.drawText("TPMS Service Report", 50f, y, paint)
        y += 40f

        // Draw report info
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.BLACK
        canvas.drawText("Date: ${dateFormat.format(Date())}", 50f, y, paint)
        y += 20f
        canvas.drawText("Technician: $technician", 50f, y, paint)
        y += 30f

        // Draw vehicle info section
        y = drawVehicleInfo(canvas, paint, vehicleInfo, y)

        // Draw sensor data section
        y = drawSensorData(canvas, paint, sensorData, y)

        // Draw recommendations
        y = drawRecommendations(canvas, paint, sensorData, y)

        // Draw notes if any
        if (notes.isNotEmpty()) {
            y = drawNotes(canvas, paint, notes, y)
        }

        // Draw footer
        drawFooter(canvas, paint, pageInfo.pageHeight.toFloat())

        document.finishPage(page)

        // Save the document
        val fileName = "TPMS_Report_${vehicleInfo.vin}_${fileDateFormat.format(Date())}.pdf"
        val file = File(getReportDirectory(), fileName)

        try {
            document.writeTo(FileOutputStream(file))
        } finally {
            document.close()
        }

        return file
    }

    private fun drawHeader(canvas: Canvas, paint: Paint, shopInfo: ShopInfo?, y: Float): Float {
        var currentY = y

        shopInfo?.let {
            // Draw shop logo if available
            it.logo?.let { logo ->
                val scaledLogo = Bitmap.createScaledBitmap(logo, 100, 100, true)
                canvas.drawBitmap(scaledLogo, 50f, currentY, paint)
            }

            // Draw shop info
            paint.textSize = 16f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(it.name, 170f, currentY + 30f, paint)

            paint.textSize = 12f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(it.address, 170f, currentY + 50f, paint)
            canvas.drawText("Phone: ${it.phone}", 170f, currentY + 70f, paint)
            if (it.email.isNotEmpty()) {
                canvas.drawText("Email: ${it.email}", 170f, currentY + 90f, paint)
            }

            currentY += 120f
        }

        // Draw separator line
        paint.strokeWidth = 2f
        paint.color = Color.parseColor("#E0E0E0")
        canvas.drawLine(50f, currentY, 545f, currentY, paint)

        return currentY + 30f
    }

    private fun drawVehicleInfo(canvas: Canvas, paint: Paint, vehicleInfo: VehicleInfo, y: Float): Float {
        var currentY = y

        // Section title
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.parseColor("#FF6B35")
        canvas.drawText("Vehicle Information", 50f, currentY, paint)
        currentY += 30f

        // Vehicle details
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.BLACK

        val vehicleDetails = listOf(
            "Make/Model: ${vehicleInfo.make} ${vehicleInfo.model}",
            "Year: ${vehicleInfo.year}",
            "VIN: ${vehicleInfo.vin}",
            "License Plate: ${vehicleInfo.licensePlate}",
            "Mileage: ${String.format("%,d", vehicleInfo.mileage)} km"
        )

        vehicleDetails.forEach { detail ->
            canvas.drawText(detail, 70f, currentY, paint)
            currentY += 20f
        }

        return currentY + 20f
    }

    private fun drawSensorData(canvas: Canvas, paint: Paint, sensorData: List<TpmsSensorData>, y: Float): Float {
        var currentY = y

        // Section title
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.parseColor("#FF6B35")
        canvas.drawText("TPMS Sensor Readings", 50f, currentY, paint)
        currentY += 30f

        // Draw sensor data table
        sensorData.forEach { sensor ->
            currentY = drawSensorCard(canvas, paint, sensor, currentY)
        }

        return currentY + 20f
    }

    private fun drawSensorCard(canvas: Canvas, paint: Paint, sensor: TpmsSensorData, y: Float): Float {
        var currentY = y

        // Draw background rect
        val rect = RectF(60f, currentY - 20f, 535f, currentY + 60f)
        paint.color = Color.parseColor("#F5F5F5")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(rect, 8f, 8f, paint)

        // Draw border
        paint.color = getPressureStatusColor(sensor.pressure)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRoundRect(rect, 8f, 8f, paint)

        // Reset paint
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 1f

        // Position
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.BLACK
        canvas.drawText(getPositionName(sensor.position), 80f, currentY, paint)

        // Sensor ID
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.GRAY
        canvas.drawText("ID: ${sensor.sensorId}", 80f, currentY + 15f, paint)

        // Pressure
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = getPressureStatusColor(sensor.pressure)
        canvas.drawText("${sensor.pressure} PSI", 250f, currentY + 10f, paint)

        // Temperature
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.BLACK
        canvas.drawText("${sensor.temperature}°C", 350f, currentY, paint)

        // Battery status
        val batteryColor = when (sensor.batteryStatus) {
            BatteryStatus.GOOD -> Color.parseColor("#4CAF50")
            BatteryStatus.LOW -> Color.parseColor("#FFC107")
            BatteryStatus.CRITICAL -> Color.parseColor("#F44336")
            BatteryStatus.UNKNOWN -> Color.GRAY
        }
        paint.color = batteryColor
        canvas.drawText("Battery: ${sensor.batteryStatus}", 350f, currentY + 20f, paint)

        // Signal strength
        paint.color = Color.BLACK
        canvas.drawText("Signal: ${sensor.signalStrength}%", 450f, currentY + 10f, paint)

        return currentY + 80f
    }

    private fun drawRecommendations(canvas: Canvas, paint: Paint, sensorData: List<TpmsSensorData>, y: Float): Float {
        var currentY = y

        // Section title
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.parseColor("#FF6B35")
        canvas.drawText("Recommendations", 50f, currentY, paint)
        currentY += 30f

        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.BLACK

        val recommendations = mutableListOf<String>()

        // Check for low pressure
        sensorData.filter { it.pressure < 30f }.forEach { sensor ->
            recommendations.add(
                "• ${getPositionName(sensor.position)}: Low pressure detected. Inflate to recommended PSI."
            )
        }

        // Check for high pressure
        sensorData.filter { it.pressure > 40f }.forEach { sensor ->
            recommendations.add(
                "• ${getPositionName(sensor.position)}: High pressure detected. Reduce to recommended PSI."
            )
        }

        // Check for low battery
        sensorData.filter { it.batteryStatus == BatteryStatus.LOW || it.batteryStatus == BatteryStatus.CRITICAL }.forEach { sensor ->
            recommendations.add("• ${getPositionName(sensor.position)}: Low battery. Consider sensor replacement.")
        }

        if (recommendations.isEmpty()) {
            recommendations.add("• All sensors are functioning normally. Continue regular monitoring.")
        }

        recommendations.forEach { recommendation ->
            canvas.drawText(recommendation, 70f, currentY, paint)
            currentY += 20f
        }

        return currentY + 20f
    }

    private fun drawNotes(canvas: Canvas, paint: Paint, notes: String, y: Float): Float {
        var currentY = y

        // Section title
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.parseColor("#FF6B35")
        canvas.drawText("Additional Notes", 50f, currentY, paint)
        currentY += 30f

        // Notes text
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.BLACK

        // Wrap text
        val words = notes.split(" ")
        var line = ""
        val maxWidth = 475f

        words.forEach { word ->
            val testLine = if (line.isEmpty()) word else "$line $word"
            val textWidth = paint.measureText(testLine)

            if (textWidth > maxWidth) {
                canvas.drawText(line, 70f, currentY, paint)
                currentY += 20f
                line = word
            } else {
                line = testLine
            }
        }

        if (line.isNotEmpty()) {
            canvas.drawText(line, 70f, currentY, paint)
            currentY += 20f
        }

        return currentY + 20f
    }

    private fun drawFooter(canvas: Canvas, paint: Paint, pageHeight: Float) {
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.GRAY

        val footerY = pageHeight - 30f
        canvas.drawText("Generated by SpaceTec Diagnostic System", 50f, footerY, paint)
        canvas.drawText("Page 1 of 1", 500f, footerY, paint)
    }

    private fun getPressureStatusColor(pressure: Float): Int {
        return when {
            pressure < 28f -> Color.parseColor("#F44336") // Critical
            pressure < 30f -> Color.parseColor("#FFC107") // Warning
            pressure > 40f -> Color.parseColor("#FFC107") // Warning
            else -> Color.parseColor("#4CAF50") // Normal
        }
    }

    private fun getPositionName(position: SensorPosition): String {
        return when (position) {
            SensorPosition.FRONT_LEFT -> "Front Left"
            SensorPosition.FRONT_RIGHT -> "Front Right"
            SensorPosition.REAR_LEFT -> "Rear Left"
            SensorPosition.REAR_RIGHT -> "Rear Right"
            SensorPosition.SPARE -> "Spare"
        }
    }

    private fun getReportDirectory(): File {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "TPMS_Reports")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }
}
