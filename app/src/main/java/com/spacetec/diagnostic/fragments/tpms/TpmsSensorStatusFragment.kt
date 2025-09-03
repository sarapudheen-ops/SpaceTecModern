package com.spacetec.diagnostic.fragments.tpms

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.FragmentTpmsSensorStatusBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import android.widget.ImageView

/**
 * Fragment for displaying real-time TPMS sensor status in a vehicle layout
 */
@AndroidEntryPoint
class TpmsSensorStatusFragment : Fragment() {

    private var _binding: FragmentTpmsSensorStatusBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var tpmsService: TpmsService

    private val dateFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTpmsSensorStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        observeSensorData()
    }

    private fun setupViews() {
        // Setup refresh button
        binding.btnRefresh.setOnClickListener {
            startSensorScan()
        }

        // Unit toggle not available in current layout
    }

    private fun observeSensorData() {
        // Observe active sensors
        viewLifecycleOwner.lifecycleScope.launch {
            tpmsService.activeSensors.collectLatest { sensors ->
                updateSensorDisplay(sensors)
            }
        }

        // Observe sensor readings
        viewLifecycleOwner.lifecycleScope.launch {
            tpmsService.lastReadings.collectLatest { readings ->
                updateReadingDisplay(readings)
            }
        }

        // Observe scanning state
        viewLifecycleOwner.lifecycleScope.launch {
            tpmsService.isScanning.collectLatest { isScanning ->
                updateScanningState(isScanning)
            }
        }
    }

    private fun startSensorScan() {
        viewLifecycleOwner.lifecycleScope.launch {
            tpmsService.startSensorReading().collect { reading ->
                // Readings are automatically updated through StateFlow
            }
        }
    }

    private fun updateSensorDisplay(sensors: List<TpmsService.TpmsSensor>) {
        sensors.forEach { sensor ->
            when (sensor.position) {
                TpmsService.WheelPosition.FRONT_LEFT -> updateWheelView(
                    binding.cardFrontLeft,
                    binding.tvPressureFL,
                    binding.tvTempFL,
                    binding.ivStatusFL,
                    sensor
                )
                TpmsService.WheelPosition.FRONT_RIGHT -> updateWheelView(
                    binding.cardFrontRight,
                    binding.tvPressureFR,
                    binding.tvTempFR,
                    binding.ivStatusFR,
                    sensor
                )
                TpmsService.WheelPosition.REAR_LEFT -> updateWheelView(
                    binding.cardRearLeft,
                    binding.tvPressureRL,
                    binding.tvTempRL,
                    binding.ivStatusRL,
                    sensor
                )
                TpmsService.WheelPosition.REAR_RIGHT -> updateWheelView(
                    binding.cardRearRight,
                    binding.tvPressureRR,
                    binding.tvTempRR,
                    binding.ivStatusRR,
                    sensor
                )
                TpmsService.WheelPosition.SPARE -> {
                    // Handle spare tire if UI supports it
                    binding.cardSpare.visibility = View.VISIBLE
                    updateWheelView(
                        binding.cardSpare,
                        binding.tvPressureSpare,
                        null, // No temp view for spare
                        binding.ivStatusSpare,
                        sensor
                    )
                }
            }
        }
    }

    private fun updateWheelView(
        wheelView: View?,
        pressureView: TextView?,
        tempView: TextView?,
        statusView: ImageView?,
        sensor: TpmsService.TpmsSensor
    ) {
        statusView?.let { status ->
            // Update status icon based on pressure
            val pressureStatus = getPressureStatus(sensor.pressure)
            status.setColorFilter(
                ContextCompat.getColor(
                    requireContext(),
                    when (pressureStatus) {
                        PressureStatus.NORMAL -> R.color.success
                        PressureStatus.LOW -> R.color.warning
                        PressureStatus.HIGH -> R.color.warning
                        PressureStatus.CRITICAL -> R.color.error
                    }
                )
            )
        }

        pressureView?.text = String.format("%.1f PSI", sensor.pressure)
        tempView?.text = String.format("%.1f°C", sensor.temperature)
    }

    private fun updateReadingDisplay(readings: Map<String, TpmsService.TpmsReading>) {
        readings.forEach { (sensorId, reading) ->
            // Update last update time
            binding.tvLastUpdate.text = "Last Update: ${dateFormatter.format(reading.timestamp)}"

            // Update signal strength indicator if available
            updateSignalStrength(reading.signalStrength)
        }
    }

    private fun updateScanningState(isScanning: Boolean) {
        binding.btnRefresh.isEnabled = !isScanning
        binding.progressBar.visibility = if (isScanning) View.VISIBLE else View.GONE
    }

    private fun updateSignalStrength(strength: Int) {
        // Signal strength indicator not available in current layout
        // Could be added to individual sensor cards if needed
    }

    private fun togglePressureUnit() {
        // Toggle between PSI and Bar
        // This would require storing current unit preference and converting values
    }

    private fun getPressureStatus(pressure: Float): PressureStatus {
        return when {
            pressure < 20 -> PressureStatus.CRITICAL
            pressure < 28 -> PressureStatus.LOW
            pressure > 40 -> PressureStatus.HIGH
            else -> PressureStatus.NORMAL
        }
    }

    private enum class PressureStatus {
        NORMAL,
        LOW,
        HIGH,
        CRITICAL
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
