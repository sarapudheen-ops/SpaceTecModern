package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemTpmsSensorBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter for displaying TPMS sensors in a RecyclerView
 */
class TpmsSensorAdapter(
    private val onSensorClick: (TpmsService.TpmsSensor) -> Unit
) : ListAdapter<TpmsService.TpmsSensor, TpmsSensorAdapter.SensorViewHolder>(SensorDiffCallback()) {

    private var readings: Map<String, TpmsService.TpmsReading> = emptyMap()
    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun updateReadings(newReadings: Map<String, TpmsService.TpmsReading>) {
        readings = newReadings
        notifyDataSetChanged() // Force update all items when readings change
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SensorViewHolder {
        val binding = ItemTpmsSensorBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SensorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SensorViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SensorViewHolder(
        private val binding: ItemTpmsSensorBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(sensor: TpmsService.TpmsSensor) {
            val reading = readings[sensor.id]
            val context = binding.root.context

            // Basic sensor info
            binding.textSensorPosition.text = when (sensor.position) {
                TpmsService.WheelPosition.FRONT_LEFT -> "Front Left"
                TpmsService.WheelPosition.FRONT_RIGHT -> "Front Right"
                TpmsService.WheelPosition.REAR_LEFT -> "Rear Left"
                TpmsService.WheelPosition.REAR_RIGHT -> "Rear Right"
                TpmsService.WheelPosition.SPARE -> "Spare"
            }

            binding.textSensorId.text = "ID: ${sensor.id}"

            // Sensor icon based on position
            val iconRes = when (sensor.position) {
                TpmsService.WheelPosition.FRONT_LEFT -> R.drawable.ic_tire_fl
                TpmsService.WheelPosition.FRONT_RIGHT -> R.drawable.ic_tire_fr
                TpmsService.WheelPosition.REAR_LEFT -> R.drawable.ic_tire_rl
                TpmsService.WheelPosition.REAR_RIGHT -> R.drawable.ic_tire_rr
                TpmsService.WheelPosition.SPARE -> R.drawable.ic_tire_spare
            }
            binding.imageSensorIcon.setImageResource(iconRes)

            // Update with latest reading
            reading?.let { data ->
                // Pressure
                binding.textPressure.text = String.format("%.1f PSI", data.pressure)

                // Color based on pressure
                val pressureColor = when {
                    data.pressure < 25.0f -> R.color.error // Low pressure
                    data.pressure > 45.0f -> R.color.warning // High pressure
                    else -> R.color.success // Normal
                }
                binding.textPressure.setTextColor(ContextCompat.getColor(context, pressureColor))

                // Temperature
                binding.textTemperature.text = String.format("%.0f°C", data.temperature)

                // Battery
                binding.textBattery.text = String.format("%.1fV", data.batteryVoltage)
                val batteryIcon = when {
                    data.batteryVoltage < 2.5f -> R.drawable.ic_battery_low
                    data.batteryVoltage < 2.8f -> R.drawable.ic_battery_medium
                    else -> R.drawable.ic_battery_full
                }
                binding.imageBattery.setImageResource(batteryIcon)

                // Signal strength
                binding.progressSignal.progress = data.signalStrength
                binding.textSignal.text = "${data.signalStrength}%"

                // Last update
                binding.textLastUpdate.text = dateFormat.format(data.timestamp)

                // Status indicator
                binding.imageStatus.setImageResource(R.drawable.ic_connected)
                binding.imageStatus.setColorFilter(ContextCompat.getColor(context, R.color.success))
            } ?: run {
                // No reading available
                binding.textPressure.text = "-- PSI"
                binding.textPressure.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                binding.textTemperature.text = "--°C"
                binding.textBattery.text = "--V"
                binding.imageBattery.setImageResource(R.drawable.ic_battery_unknown)
                binding.progressSignal.progress = 0
                binding.textSignal.text = "--%"
                binding.textLastUpdate.text = "No data"

                binding.imageStatus.setImageResource(R.drawable.ic_disconnected)
                binding.imageStatus.setColorFilter(ContextCompat.getColor(context, R.color.text_secondary))
            }

            // Active status
            if (!sensor.isActive) {
                binding.root.alpha = 0.6f
            } else {
                binding.root.alpha = 1.0f
            }

            // Click listener
            binding.root.setOnClickListener {
                onSensorClick(sensor)
            }
        }
    }

    private class SensorDiffCallback : DiffUtil.ItemCallback<TpmsService.TpmsSensor>() {
        override fun areItemsTheSame(
            oldItem: TpmsService.TpmsSensor,
            newItem: TpmsService.TpmsSensor
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: TpmsService.TpmsSensor,
            newItem: TpmsService.TpmsSensor
        ): Boolean {
            return oldItem == newItem
        }
    }
}
