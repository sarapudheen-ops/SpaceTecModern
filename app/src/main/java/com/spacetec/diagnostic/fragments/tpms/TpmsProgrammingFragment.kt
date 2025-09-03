package com.spacetec.diagnostic.fragments.tpms

import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.TpmsSensorAdapter
import com.spacetec.diagnostic.databinding.FragmentTpmsProgrammingBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Fragment for implementing TPMS sensor ID programming workflow
 */
@AndroidEntryPoint
class TpmsProgrammingFragment : Fragment() {

    private var _binding: FragmentTpmsProgrammingBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var tpmsService: TpmsService

    private lateinit var sensorAdapter: TpmsSensorAdapter
    private var selectedPosition: TpmsService.WheelPosition? = null
    private var selectedSensorType = TpmsService.Companion.SensorType.CLAMP_IN
    private var selectedFrequency = TpmsService.FREQUENCY_433_MHZ

    // Programming modes
    private enum class ProgrammingMode {
        CLONE_SENSOR,
        NEW_SENSOR,
        OEM_REPLACEMENT
    }

    private var currentMode = ProgrammingMode.NEW_SENSOR

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTpmsProgrammingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        setupModeSelection()
        setupSensorList()
        observeSensorData()
    }

    private fun setupViews() {
        // Enable mock mode for testing
        tpmsService.setMockMode(true)

        // Setup sensor ID input
        binding.etSensorId.filters = arrayOf(
            InputFilter.AllCaps(),
            InputFilter.LengthFilter(8) // Most TPMS IDs are 8 hex characters
        )

        binding.etSensorId.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                validateSensorId(s?.toString() ?: "")
            }
        })

        // Setup frequency input
        binding.etFrequency.setText("433.92")
        selectedFrequency = TpmsService.FREQUENCY_433_MHZ

        // Setup protocol spinner
        val protocols = arrayOf("Standard", "Enhanced", "Custom")
        binding.spinnerProtocol.adapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            protocols
        )

        // Setup position selection
        setupPositionSelection()

        // Setup position spinner
        val positions = arrayOf("Front Left", "Front Right", "Rear Left", "Rear Right", "Spare")
        binding.spinnerPosition.adapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            positions
        )
    }

    private fun setupModeSelection() {
        binding.rgSensorType.setOnCheckedChangeListener { _, checkedId ->
            currentMode = when (checkedId) {
                R.id.rbCloneSensor -> ProgrammingMode.CLONE_SENSOR
                R.id.rbUniversalSensor -> ProgrammingMode.NEW_SENSOR
                R.id.rbOemSensor -> ProgrammingMode.OEM_REPLACEMENT
                else -> ProgrammingMode.NEW_SENSOR
            }
            updateUIForMode()
        }

        // Set default mode
        binding.rbOemSensor.isChecked = true
    }

    private fun setupSensorList() {
        sensorAdapter = TpmsSensorAdapter { sensor ->
            // Handle sensor selection for cloning
            if (currentMode == ProgrammingMode.CLONE_SENSOR) {
                binding.etSensorId.setText(sensor.id)
                selectPosition(sensor.position)
            }
        }

        // RecyclerView for existing sensors would be added if needed
        // Currently using spinner-based selection
    }

    private fun setupPositionSelection() {
        // Position selection handled by spinner
        binding.spinnerPosition.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                selectedPosition = when (position) {
                    0 -> TpmsService.WheelPosition.FRONT_LEFT
                    1 -> TpmsService.WheelPosition.FRONT_RIGHT
                    2 -> TpmsService.WheelPosition.REAR_LEFT
                    3 -> TpmsService.WheelPosition.REAR_RIGHT
                    4 -> TpmsService.WheelPosition.SPARE
                    else -> null
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun selectPosition(position: TpmsService.WheelPosition) {
        selectedPosition = position
        // Update spinner selection if needed
        val spinnerPosition = when (position) {
            TpmsService.WheelPosition.FRONT_LEFT -> 0
            TpmsService.WheelPosition.FRONT_RIGHT -> 1
            TpmsService.WheelPosition.REAR_LEFT -> 2
            TpmsService.WheelPosition.REAR_RIGHT -> 3
            TpmsService.WheelPosition.SPARE -> 4
        }
        binding.spinnerPosition.setSelection(spinnerPosition)
    }

    private fun updatePositionDisplay() {
        // Position display handled by spinner selection
        // No additional UI updates needed
    }

    private fun updateUIForMode() {
        when (currentMode) {
            ProgrammingMode.CLONE_SENSOR -> {
                binding.etSensorId.isEnabled = false
                // Clone mode - read from existing sensor
            }
            ProgrammingMode.NEW_SENSOR -> {
                binding.etSensorId.isEnabled = true
                generateNewSensorId()
            }
            ProgrammingMode.OEM_REPLACEMENT -> {
                binding.etSensorId.isEnabled = false
                // Would load OEM sensor IDs based on vehicle selection
            }
        }
    }

    private fun observeSensorData() {
        viewLifecycleOwner.lifecycleScope.launch {
            tpmsService.activeSensors.collect { sensors ->
                sensorAdapter.submitList(sensors)
            }
        }
    }

    private fun validateSensorId(id: String): Boolean {
        val isValid = id.matches(Regex("[0-9A-F]{8}"))
        binding.tilSensorId.error = if (!isValid && id.isNotEmpty()) {
            "Sensor ID must be 8 hexadecimal characters"
        } else {
            null
        }
        return isValid
    }

    private fun generateNewSensorId() {
        val newId = (0..7).map { "0123456789ABCDEF".random() }.joinToString("")
        binding.etSensorId.setText(newId)
    }

    private fun readExistingSensor() {
        if (selectedPosition == null) {
            Toast.makeText(context, "Please select a wheel position", Toast.LENGTH_SHORT).show()
            return
        }

        showProgressDialog("Reading sensor...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Simulate reading sensor
                delay(2000)

                val mockSensorId = "1A2B3C4D"
                binding.etSensorId.setText(mockSensorId)

                hideProgressDialog()
                showSuccessDialog("Sensor Read", "Sensor ID: $mockSensorId")
            } catch (e: Exception) {
                hideProgressDialog()
                showErrorDialog("Read Failed", e.message ?: "Unknown error")
            }
        }
    }

    private fun programSensor() {
        val sensorId = binding.etSensorId.text.toString()

        if (!validateSensorId(sensorId)) {
            Toast.makeText(context, "Invalid sensor ID", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedPosition == null) {
            Toast.makeText(context, "Please select a wheel position", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Program Sensor")
            .setMessage(
                "Program sensor with:\n" +
                    "ID: $sensorId\n" +
                    "Position: ${getPositionName(selectedPosition!!)}\n" +
                    "Frequency: $selectedFrequency MHz"
            )
            .setPositiveButton("Program") { _, _ ->
                performProgramming(sensorId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performProgramming(sensorId: String) {
        showProgressDialog("Programming sensor...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Simulate programming
                delay(3000)

                hideProgressDialog()

                binding.tvProgramStatus.apply {
                    text = "✓ Programming successful"
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.success_green))
                    visibility = View.VISIBLE
                }

                showSuccessDialog(
                    "Programming Complete",
                    "Sensor $sensorId has been programmed successfully.\n" +
                        "Please verify the sensor is working correctly."
                )
            } catch (e: Exception) {
                hideProgressDialog()

                binding.tvProgramStatus.apply {
                    text = "✗ Programming failed"
                    setTextColor(ContextCompat.getColor(requireContext(), R.color.error_red))
                    visibility = View.VISIBLE
                }

                showErrorDialog("Programming Failed", e.message ?: "Unknown error")
            }
        }
    }

    private fun verifySensor() {
        val sensorId = binding.etSensorId.text.toString()

        if (sensorId.isEmpty()) {
            Toast.makeText(context, "No sensor ID to verify", Toast.LENGTH_SHORT).show()
            return
        }

        showProgressDialog("Verifying sensor...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Simulate verification
                delay(2000)

                hideProgressDialog()

                val verificationResult = """
                    Sensor ID: $sensorId
                    Status: Active
                    Frequency: $selectedFrequency MHz
                    Battery: 3.0V (Good)
                    Signal Strength: 85%
                    Pressure: 32.5 PSI
                    Temperature: 22°C
                """.trimIndent()

                showSuccessDialog("Verification Complete", verificationResult)
            } catch (e: Exception) {
                hideProgressDialog()
                showErrorDialog("Verification Failed", e.message ?: "Unknown error")
            }
        }
    }

    private fun getPositionName(position: TpmsService.WheelPosition): String {
        return when (position) {
            TpmsService.WheelPosition.FRONT_LEFT -> "Front Left"
            TpmsService.WheelPosition.FRONT_RIGHT -> "Front Right"
            TpmsService.WheelPosition.REAR_LEFT -> "Rear Left"
            TpmsService.WheelPosition.REAR_RIGHT -> "Rear Right"
            TpmsService.WheelPosition.SPARE -> "Spare"
        }
    }

    private var progressDialog: AlertDialog? = null

    private fun showProgressDialog(message: String) {
        progressDialog = AlertDialog.Builder(requireContext())
            .setMessage(message)
            .setCancelable(false)
            .show()
    }

    private fun hideProgressDialog() {
        progressDialog?.dismiss()
        progressDialog = null
    }

    private fun showSuccessDialog(title: String, message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showErrorDialog(title: String, message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        progressDialog?.dismiss()
        _binding = null
    }

    private suspend fun delay(millis: Long) {
        kotlinx.coroutines.delay(millis)
    }
}
