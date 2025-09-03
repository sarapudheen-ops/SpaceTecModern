package com.spacetec.diagnostic.fragments.tpms

import android.os.Bundle
import android.os.CountDownTimer
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.FragmentTpmsRelearnBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Fragment for guiding users through vehicle-specific TPMS relearn procedures
 */
@AndroidEntryPoint
class TpmsRelearnFragment : Fragment(), TextToSpeech.OnInitListener {

    private var _binding: FragmentTpmsRelearnBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var tpmsService: TpmsService

    private var textToSpeech: TextToSpeech? = null
    private var isTtsEnabled = true
    private var currentStepIndex = 0
    private var relearnTimer: CountDownTimer? = null

    // Vehicle relearn procedures
    private data class RelearnProcedure(
        val make: String,
        val model: String,
        val yearRange: String,
        val type: RelearnType,
        val steps: List<RelearnStep>
    )

    private data class RelearnStep(
        val instruction: String,
        val duration: Long? = null, // in milliseconds
        val wheelPosition: TpmsService.WheelPosition? = null,
        val requiresConfirmation: Boolean = false
    )

    private enum class RelearnType {
        STATIONARY,
        DRIVING,
        OBD_INITIATED,
        MANUAL
    }

    private val relearnProcedures = listOf(
        RelearnProcedure(
            make = "Ford",
            model = "F-150",
            yearRange = "2015-2021",
            type = RelearnType.STATIONARY,
            steps = listOf(
                RelearnStep("Turn ignition to ON position (engine off)", requiresConfirmation = true),
                RelearnStep("Press and release brake pedal", requiresConfirmation = true),
                RelearnStep("Turn ignition from OFF to ON 3 times, ending in ON", requiresConfirmation = true),
                RelearnStep("Press and release brake pedal", requiresConfirmation = true),
                RelearnStep("Turn ignition OFF", requiresConfirmation = true),
                RelearnStep("Turn ignition from OFF to ON 3 times, ending in ON", requiresConfirmation = true),
                RelearnStep("Horn will sound - TPMS is in learn mode", duration = 2000),
                RelearnStep(
                    "Starting with LF tire, activate sensor",
                    wheelPosition = TpmsService.WheelPosition.FRONT_LEFT
                ),
                RelearnStep("Horn sounds - move to RF tire", wheelPosition = TpmsService.WheelPosition.FRONT_RIGHT),
                RelearnStep("Horn sounds - move to RR tire", wheelPosition = TpmsService.WheelPosition.REAR_RIGHT),
                RelearnStep("Horn sounds - move to LR tire", wheelPosition = TpmsService.WheelPosition.REAR_LEFT),
                RelearnStep("Horn sounds twice - relearn complete!", duration = 3000)
            )
        ),
        RelearnProcedure(
            make = "Chevrolet",
            model = "Silverado",
            yearRange = "2014-2021",
            type = RelearnType.STATIONARY,
            steps = listOf(
                RelearnStep("Apply parking brake", requiresConfirmation = true),
                RelearnStep("Turn ignition to ON/RUN position", requiresConfirmation = true),
                RelearnStep("Use DIC buttons to display TIRE PRESSURE screen", requiresConfirmation = true),
                RelearnStep("Hold SET/RESET button until 'TIRE LEARNING ACTIVE' displays", duration = 5000),
                RelearnStep(
                    "Starting with LF tire, activate sensor",
                    wheelPosition = TpmsService.WheelPosition.FRONT_LEFT
                ),
                RelearnStep("Horn chirps - move to RF tire", wheelPosition = TpmsService.WheelPosition.FRONT_RIGHT),
                RelearnStep("Horn chirps - move to RR tire", wheelPosition = TpmsService.WheelPosition.REAR_RIGHT),
                RelearnStep("Horn chirps - move to LR tire", wheelPosition = TpmsService.WheelPosition.REAR_LEFT),
                RelearnStep("Two horn chirps - relearn complete!", duration = 3000)
            )
        ),
        RelearnProcedure(
            make = "Honda",
            model = "Accord",
            yearRange = "2016-2021",
            type = RelearnType.DRIVING,
            steps = listOf(
                RelearnStep("Ensure all tires are inflated to specification", requiresConfirmation = true),
                RelearnStep("Turn ignition to ON position", requiresConfirmation = true),
                RelearnStep("Press MENU button", requiresConfirmation = true),
                RelearnStep("Select Vehicle Settings", requiresConfirmation = true),
                RelearnStep("Select TPMS Calibration", requiresConfirmation = true),
                RelearnStep("Select Calibrate", requiresConfirmation = true),
                RelearnStep("Drive vehicle at 30-60 mph for up to 30 minutes", duration = 30000),
                RelearnStep("Calibration complete when TPMS light turns off")
            )
        )
    )

    private var selectedProcedure: RelearnProcedure? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTpmsRelearnBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        setupVehicleSelection()
        initializeTextToSpeech()
    }

    private fun setupViews() {
        // Enable mock mode for testing
        tpmsService.setMockMode(true)

        // Setup voice toggle
        binding.switchVoiceGuidance?.setOnCheckedChangeListener { _, isChecked ->
            isTtsEnabled = isChecked
        }

        // Setup control buttons
        binding.btnStartRelearn.setOnClickListener {
            startRelearnProcedure()
        }

        binding.btnNextStep.setOnClickListener {
            moveToNextStep()
        }

        binding.btnPreviousStep.setOnClickListener {
            moveToPreviousStep()
        }

        binding.btnStopRelearn.setOnClickListener {
            stopRelearnProcedure()
        }

        // Initially hide procedure controls
        binding.cardProcedureSteps.visibility = View.GONE
        binding.layoutProcedureControls.visibility = View.GONE
    }

    private fun setupVehicleSelection() {
        // Setup make spinner
        val makes = relearnProcedures.map { it.make }.distinct()
        binding.spinnerMake.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            makes
        )

        binding.spinnerMake.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedMake = makes[position]
                updateModelSpinner(selectedMake)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun updateModelSpinner(make: String) {
        val models = relearnProcedures
            .filter { it.make == make }
            .map { "${it.model} (${it.yearRange})" }

        binding.spinnerModel.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            models
        )

        binding.spinnerModel.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedProcedure = relearnProcedures
                    .filter { it.make == make }
                    .getOrNull(position)
                updateProcedureInfo()
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun updateProcedureInfo() {
        selectedProcedure?.let { procedure ->
            binding.tvProcedureType.text = "Type: ${getProcedureTypeName(procedure.type)}"
            binding.tvStepCount.text = "Total Steps: ${procedure.steps.size}"
            binding.btnStartRelearn.isEnabled = true
        }
    }

    private fun getProcedureTypeName(type: RelearnType): String {
        return when (type) {
            RelearnType.STATIONARY -> "Stationary Relearn"
            RelearnType.DRIVING -> "Driving Relearn"
            RelearnType.OBD_INITIATED -> "OBD-Initiated Relearn"
            RelearnType.MANUAL -> "Manual Relearn"
        }
    }

    private fun startRelearnProcedure() {
        val procedure = selectedProcedure ?: return

        currentStepIndex = 0
        binding.cardProcedureSteps.visibility = View.VISIBLE
        binding.cardCurrentStep.visibility = View.VISIBLE

        displayCurrentStep()
    }

    private fun displayCurrentStep() {
        val procedure = selectedProcedure ?: return
        val step = procedure.steps.getOrNull(currentStepIndex) ?: return

        // Update step counter
        binding.tvProgress.text = "${currentStepIndex + 1} of ${procedure.steps.size}"
        binding.tvStepNumber.text = (currentStepIndex + 1).toString()
        binding.tvStepTitle.text = step.title
        binding.tvStepDescription.text = step.description
        binding.progressSteps.progress = ((currentStepIndex + 1) * 100) / procedure.steps.size
        binding.progressSteps.max = 100

        binding.tvDetailedInstructions.text = step.instruction

        // Speak instruction if TTS is enabled
        if (isTtsEnabled) {
            speakInstruction(step.instruction)
        }

        // Handle wheel position indication
        step.wheelPosition?.let { position ->
            val positionText = when (position) {
                TpmsService.WheelPosition.FRONT_LEFT -> "Front Left"
                TpmsService.WheelPosition.FRONT_RIGHT -> "Front Right"
                TpmsService.WheelPosition.REAR_LEFT -> "Rear Left"
                TpmsService.WheelPosition.REAR_RIGHT -> "Rear Right"
                TpmsService.WheelPosition.SPARE -> "Spare"
            }
            binding.tvStepDescription.text = "Activate sensor at $positionText position"
        }

        // Handle timer if duration is specified
        step.duration?.let { duration ->
            startStepTimer(duration)
        }

        // Update button states
        updateButtonStates(step)
    }

    private fun activateSensorAtPosition(position: TpmsService.WheelPosition) {
        lifecycleScope.launch {
            try {
                val result = tpmsService.activateSensor(
                    frequency = TpmsService.FREQUENCY_433_MHZ,
                    position = position,
                    timeout = 10000L
                )

                if (result.success) {
                    // Play success sound or show visual feedback
                    binding.tvStepDescription.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.success)
                    )
                    binding.tvStepDescription.text = "✓ Sensor activated successfully"
                }
            } catch (e: Exception) {
                // Handle activation error
            }
        }
    }

    private fun startStepTimer(duration: Long) {
        relearnTimer?.cancel()

        binding.llTimer.visibility = View.VISIBLE
        binding.tvTimer.text = formatTime(duration)

        relearnTimer = object : CountDownTimer(duration, 100) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsRemaining = (millisUntilFinished / 1000).toInt()
                binding.tvTimer.text = formatTime(millisUntilFinished)
                binding.progressSteps.progress = ((duration - millisUntilFinished) * 100 / duration).toInt()
            }

            override fun onFinish() {
                binding.progressSteps.progress = 100
                binding.tvTimer.text = "Complete"
                // Auto-advance to next step if not requiring confirmation
                val step = selectedProcedure?.steps?.getOrNull(currentStepIndex)
                if (step?.requiresConfirmation != true) {
                    moveToNextStep()
                }
            }
        }.start()
    }

    private fun updateButtonStates(step: RelearnStep) {
        binding.btnPrevious.isEnabled = currentStepIndex > 0
        binding.btnNext.isEnabled = currentStepIndex < selectedProcedure?.steps?.size ?: 0 - 1
        binding.btnNext.text = if (currentStepIndex == (selectedProcedure?.steps?.size ?: 0) - 1) {
            "Complete"
        } else {
            "Next Step"
        }

        // Disable next button during timer or if confirmation required
        binding.btnNext.isEnabled = relearnTimer == null || !step.requiresConfirmation
    }

    private fun moveToNextStep() {
        val procedure = selectedProcedure ?: return

        relearnTimer?.cancel()

        if (currentStepIndex < procedure.steps.size - 1) {
            currentStepIndex++
            displayCurrentStep()
        } else {
            // Procedure complete
            completeRelearnProcedure()
        }
    }

    private fun moveToPreviousStep() {
        relearnTimer?.cancel()

        if (currentStepIndex > 0) {
            currentStepIndex--
            displayCurrentStep()
        }
    }

    private fun stopRelearnProcedure() {
        relearnTimer?.cancel()
        clearWheelHighlights()

        AlertDialog.Builder(requireContext())
            .setTitle("Stop Relearn?")
            .setMessage("Are you sure you want to stop the relearn procedure?")
            .setPositiveButton("Stop") { _, _ ->
                resetProcedure()
            }
            .setNegativeButton("Continue", null)
            .show()
    }

    private fun completeRelearnProcedure() {
        relearnTimer?.cancel()
        resetWheelHighlights()

        speakInstruction("Relearn procedure complete!")

        AlertDialog.Builder(requireContext())
            .setTitle("Relearn Complete")
            .setMessage("The TPMS relearn procedure has been completed successfully.")
            .setPositiveButton("OK") { _, _ ->
                resetProcedure()
            }
            .show()
    }

    private fun resetProcedure() {
        currentStepIndex = 0
        binding.cardCurrentStep.visibility = View.GONE
        binding.llTimer.visibility = View.GONE
        binding.tvStepDescription.text = "Ready to start relearn procedure"
        binding.tvStepDescription.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.text_primary)
        )
    }

    private fun resetWheelHighlights() {
        // Reset all wheel position highlights to default state
        binding.cardCurrentStep.visibility = View.GONE
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.US
        }
    }

    private fun formatTime(milliseconds: Long): String {
        val seconds = (milliseconds / 1000).toInt()
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d", minutes, remainingSeconds)
    }

    private fun speakInstruction(text: String) {
        if (isTtsEnabled) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        relearnTimer?.cancel()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        _binding = null
    }
}
