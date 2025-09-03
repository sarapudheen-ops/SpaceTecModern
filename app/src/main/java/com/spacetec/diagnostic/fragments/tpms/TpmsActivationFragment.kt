package com.spacetec.diagnostic.fragments.tpms

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.FragmentTpmsActivationBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Fragment for handling TPMS sensor activation with position selection
 */
@AndroidEntryPoint
class TpmsActivationFragment : Fragment() {

    private var _binding: FragmentTpmsActivationBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var tpmsService: TpmsService

    private var selectedFrequency = TpmsService.FREQUENCY_433_MHZ
    private var selectedPosition: TpmsService.WheelPosition? = null
    private var includeSpare = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTpmsActivationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        setupFrequencySelector()
        setupPositionSelection()
    }

    private fun setupViews() {
        // Enable mock mode for testing
        tpmsService.setMockMode(true)

        // Setup activation button
        binding.btnActivate.setOnClickListener {
            if (selectedPosition != null) {
                activateSingleSensor()
            } else {
                Toast.makeText(context, "Please select a wheel position", Toast.LENGTH_SHORT).show()
            }
        }

        // Default to 433MHz frequency
        selectedFrequency = TpmsService.FREQUENCY_433_MHZ

        // Setup finish button
        binding.btnFinish.setOnClickListener {
            // Handle completion
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupFrequencySelector() {
        // Setup position selection cards
        setupPositionCards()
        updateFrequencyDisplay()
    }

    private fun setupPositionSelection() {
        // Initial state
        updateActivateButtonState()
    }

    private fun setupPositionCards() {
        binding.cardPositionFL.setOnClickListener {
            selectWheelPosition(TpmsService.WheelPosition.FRONT_LEFT)
        }
        binding.cardPositionFR.setOnClickListener {
            selectWheelPosition(TpmsService.WheelPosition.FRONT_RIGHT)
        }
        binding.cardPositionRL.setOnClickListener {
            selectWheelPosition(TpmsService.WheelPosition.REAR_LEFT)
        }
        binding.cardPositionRR.setOnClickListener {
            selectWheelPosition(TpmsService.WheelPosition.REAR_RIGHT)
        }
        binding.cardPositionSpare.setOnClickListener {
            selectWheelPosition(TpmsService.WheelPosition.SPARE)
        }
    }

    private fun selectWheelPosition(position: TpmsService.WheelPosition) {
        selectedPosition = position
        updatePositionDisplay()
        updateActivateButtonState()
    }

    private fun updatePositionDisplay() {
        // Reset all card stroke colors
        binding.cardPositionFL.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
        binding.cardPositionFR.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
        binding.cardPositionRL.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
        binding.cardPositionRR.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
        binding.cardPositionSpare.strokeColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)

        // Highlight selected card
        val selectedCard = when (selectedPosition) {
            TpmsService.WheelPosition.FRONT_LEFT -> binding.cardPositionFL
            TpmsService.WheelPosition.FRONT_RIGHT -> binding.cardPositionFR
            TpmsService.WheelPosition.REAR_LEFT -> binding.cardPositionRL
            TpmsService.WheelPosition.REAR_RIGHT -> binding.cardPositionRR
            TpmsService.WheelPosition.SPARE -> binding.cardPositionSpare
            null -> null
        }

        selectedCard?.strokeColor = ContextCompat.getColor(requireContext(), R.color.colorPrimary)

        // Update position text
        binding.tvSelectedPosition.text = when (selectedPosition) {
            TpmsService.WheelPosition.FRONT_LEFT -> "Front Left"
            TpmsService.WheelPosition.FRONT_RIGHT -> "Front Right"
            TpmsService.WheelPosition.REAR_LEFT -> "Rear Left"
            TpmsService.WheelPosition.REAR_RIGHT -> "Rear Right"
            TpmsService.WheelPosition.SPARE -> "Spare"
            null -> "No position selected"
        }
    }

    private fun updateFrequencyDisplay() {
        // Frequency display not available in current layout
        // Could be added to status display if needed
    }

    private fun updateActivateButtonState() {
        binding.btnActivate.isEnabled = selectedPosition != null
    }

    private fun activateSingleSensor() {
        val position = selectedPosition ?: return

        showProgressDialog("Activating sensor...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = tpmsService.activateSensor(
                    frequency = selectedFrequency,
                    position = position,
                    timeout = 30000L
                )

                hideProgressDialog()

                if (result.success) {
                    showSuccessDialog(
                        "Sensor Activated",
                        "Sensor ID: ${result.sensorId}\n" +
                            "Position: ${getPositionName(position)}\n" +
                            "Frequency: ${result.frequency} MHz"
                    )
                } else {
                    showErrorDialog("Activation Failed", result.errorMessage ?: "Unknown error")
                }
            } catch (e: Exception) {
                hideProgressDialog()
                showErrorDialog("Activation Error", e.message ?: "Unknown error")
            }
        }
    }

    private fun showActivateAllDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Activate All Sensors")
            .setMessage(
                "This will activate all ${if (includeSpare) "5 sensors (including spare)" else "4 sensors"}. Continue?"
            )
            .setPositiveButton("Activate") { _, _ ->
                activateAllSensors()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun activateAllSensors() {
        showProgressDialog("Activating all sensors...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val results = tpmsService.activateAllSensors(
                    frequency = selectedFrequency,
                    includeSpare = includeSpare
                )

                hideProgressDialog()

                val successCount = results.values.count { it.success }
                val totalCount = results.size

                if (successCount == totalCount) {
                    showSuccessDialog(
                        "All Sensors Activated",
                        "Successfully activated $successCount sensors"
                    )
                } else {
                    val failedPositions = results.filter { !it.value.success }.keys
                    showWarningDialog(
                        "Partial Success",
                        "Activated $successCount of $totalCount sensors.\n" +
                            "Failed positions: ${failedPositions.joinToString(", ") { getPositionName(it) }}"
                    )
                }

                // Update UI with activation results
                updateActivationResults(results)
            } catch (e: Exception) {
                hideProgressDialog()
                showErrorDialog("Activation Error", e.message ?: "Unknown error")
            }
        }
    }

    private fun updateActivationResults(results: Map<TpmsService.WheelPosition, TpmsService.TpmsActivationResult>) {
        results.forEach { (position, result) ->
            val statusView = when (position) {
                TpmsService.WheelPosition.FRONT_LEFT -> binding.tvFrontLeftStatus
                TpmsService.WheelPosition.FRONT_RIGHT -> binding.tvFrontRightStatus
                TpmsService.WheelPosition.REAR_LEFT -> binding.tvRearLeftStatus
                TpmsService.WheelPosition.REAR_RIGHT -> binding.tvRearRightStatus
                TpmsService.WheelPosition.SPARE -> binding.tvSpareStatus
            }

            statusView?.apply {
                text = if (result.success) "✓ ${result.sensorId}" else "✗ Failed"
                setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (result.success) R.color.success_green else R.color.error_red
                    )
                )
                visibility = View.VISIBLE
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

    private fun showWarningDialog(title: String, message: String) {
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
}
