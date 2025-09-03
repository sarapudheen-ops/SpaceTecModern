package com.spacetec.diagnostic.advanced

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.advanced.GuidedDiagnosticEngine.*
import com.spacetec.diagnostic.databinding.ActivityDetailedRepairInfoBinding
import com.spacetec.diagnostic.databinding.ActivityFlowchartDiagnosisBinding
import com.spacetec.diagnostic.models.*
import kotlinx.coroutines.*
import kotlinx.coroutines.launch
import timber.log.Timber

class FlowchartDiagnosisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlowchartDiagnosisBinding
    private lateinit var flowchart: DiagnosticFlowchart
    private val stepHistory = mutableListOf<DiagnosticStep>()
    private val stepResults = mutableMapOf<String, StepResult>()
    private var currentStepIndex = 0
    private lateinit var historyAdapter: FlowchartHistoryAdapter

    companion object {
        fun newIntent(context: Context, flowchart: DiagnosticFlowchart): Intent {
            return Intent(context, FlowchartDiagnosisActivity::class.java).apply {
                putExtra("flowchart_id", flowchart.id)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFlowchartDiagnosisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadFlowchart()
        displayCurrentStep()
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnPrevious.setOnClickListener {
            navigateToPreviousStep()
        }

        binding.btnNext.setOnClickListener {
            navigateToNextStep()
        }

        // Setup history RecyclerView
        historyAdapter = FlowchartHistoryAdapter(stepHistory)
        binding.historyRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@FlowchartDiagnosisActivity)
            adapter = historyAdapter
        }
    }

    private fun loadFlowchart() {
        // Load flowchart based on ID from intent
        val flowchartId = intent.getStringExtra("flowchart_id") ?: "default"

        // For now, create a sample flowchart
        flowchart = createSampleFlowchart(flowchartId)

        binding.problemDescription.text = flowchart.description
    }

    private fun createSampleFlowchart(id: String): DiagnosticFlowchart {
        // Use the flowchart engine to generate a proper flowchart
        val flowchartEngine = DiagnosticFlowchartEngine()
        return flowchartEngine.generateFlowchart(
            symptoms = listOf("Engine won't start"),
            dtcCodes = emptyList(),
            vehicleInfo = null
        )
    }

    private fun displayCurrentStep() {
        val currentStep = getCurrentStep()

        binding.stepNumber.text = "Step ${currentStepIndex + 1} of ${flowchart.steps.size}"
        binding.stepTitle.text = currentStep.title
        binding.stepDescription.text = currentStep.description

        // Update progress
        val progress = ((currentStepIndex + 1).toFloat() / flowchart.steps.size * 100).toInt()
        binding.progressBar.progress = progress

        // Clear and add action buttons
        binding.actionButtonsLayout.removeAllViews()
        currentStep.possibleResults.forEach { result ->
            val button = MaterialButton(this).apply {
                text = result
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 8, 0, 8)
                }
                setOnClickListener {
                    handleActionSelected(result)
                }
            }
            binding.actionButtonsLayout.addView(button)
        }

        // Update navigation buttons
        binding.btnPrevious.isEnabled = stepHistory.isNotEmpty()
        binding.btnNext.isEnabled = false // Next is only enabled after selecting an action

        // Show instructions if available
        // TODO: Add stepInstructions to layout
        binding.stepInstructions.text = currentStep.instructions
        binding.stepInstructions.visibility = if (currentStep.instructions.isNotBlank()) View.VISIBLE else View.GONE
    }

    private fun getCurrentStep(): DiagnosticStep {
        return if (stepHistory.isEmpty()) {
            flowchart.steps.first()
        } else {
            val lastStep = stepHistory.last()
            val lastResult = stepResults[lastStep.id]
            val nextStepId = lastStep.nextSteps[lastResult?.result] ?: flowchart.steps.first().id
            flowchart.steps.find { it.id == nextStepId } ?: flowchart.steps.first()
        }
    }

    private fun handleActionSelected(result: String) {
        val currentStep = getCurrentStep()

        // Store the result
        stepResults[currentStep.id] = StepResult(
            stepId = currentStep.id,
            result = result
        )

        // Add to history if not already there
        if (!stepHistory.contains(currentStep)) {
            stepHistory.add(currentStep)
            historyAdapter.notifyItemInserted(stepHistory.size - 1)
        }

        // Enable next button
        binding.btnNext.isEnabled = true

        // Highlight selected action
        highlightSelectedAction(result)
    }

    private fun highlightSelectedAction(selectedResult: String) {
        for (i in 0 until binding.actionButtonsLayout.childCount) {
            val button = binding.actionButtonsLayout.getChildAt(i) as? MaterialButton
            button?.let {
                if (it.text == selectedResult) {
                    it.setBackgroundColor(getColor(R.color.colorPrimary))
                    it.setTextColor(getColor(android.R.color.white))
                } else {
                    it.setBackgroundColor(getColor(android.R.color.transparent))
                    it.setTextColor(getColor(R.color.text_primary))
                }
            }
        }
    }

    private fun navigateToNextStep() {
        val currentStep = getCurrentStep()
        val currentResult = stepResults[currentStep.id]

        if (currentResult != null && currentStep.nextSteps.containsKey(currentResult.result)) {
            val nextStepId = currentStep.nextSteps[currentResult.result]
            if (nextStepId == "end" || nextStepId == null) {
                // Diagnosis complete
                showDiagnosisComplete()
            } else {
                currentStepIndex++
                displayCurrentStep()
            }
        } else {
            // No next step defined, complete diagnosis
            showDiagnosisComplete()
        }
    }

    private fun navigateToPreviousStep() {
        if (stepHistory.isNotEmpty()) {
            stepHistory.removeLast()
            historyAdapter.notifyItemRemoved(stepHistory.size)

            if (currentStepIndex > 0) {
                currentStepIndex--
            }

            displayCurrentStep()
        }
    }

    private fun showDiagnosisComplete() {
        val resultStep = getCurrentStep()

        Toast.makeText(this, "Diagnosis Complete: ${resultStep.title}", Toast.LENGTH_LONG).show()

        // Save diagnosis results to database or send to server
        saveDiagnosisResults(resultStep)

        // Navigate to results screen - for now, just finish
        finish()
    }

    private fun saveDiagnosisResults(resultStep: DiagnosticStep) {
        lifecycleScope.launch {
            try {
                // Save diagnosis data to preferences or file for now
                // TODO: Implement proper database save when entities are properly defined
                val sharedPref = getSharedPreferences("diagnostic_results", Context.MODE_PRIVATE)
                with(sharedPref.edit()) {
                    putString("last_diagnosis_title", resultStep.title)
                    putString(
                        "last_diagnosis_path",
                        buildString {
                            stepHistory.forEachIndexed { index, step ->
                                val result = stepResults[step.id]
                                appendLine("${index + 1}. ${step.title}: ${result?.result ?: "N/A"}")
                            }
                        }
                    )
                    putLong("last_diagnosis_time", System.currentTimeMillis())
                    apply()
                }

                Toast.makeText(this@FlowchartDiagnosisActivity, "Diagnosis saved successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Timber.e(e, "Failed to save diagnosis results")
                Toast.makeText(this@FlowchartDiagnosisActivity, "Failed to save diagnosis", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

// History adapter
class FlowchartHistoryAdapter(private val history: List<DiagnosticStep>) :
    RecyclerView.Adapter<FlowchartHistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val stepTitle: TextView = view.findViewById(android.R.id.text1)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.stepTitle.text = "✓ ${history[position].title}"
    }

    override fun getItemCount() = history.size
}

class DetailedRepairInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailedRepairInfoBinding
    private lateinit var recommendation: DiagnosticRecommendation

    companion object {
        fun newIntent(context: Context, recommendation: DiagnosticRecommendation): Intent {
            return Intent(context, DetailedRepairInfoActivity::class.java).apply {
                putExtra("recommendation_id", recommendation.id)
                putExtra("recommendation_title", recommendation.title)
                putExtra("recommendation_description", recommendation.description)
                putExtra("recommendation_priority", recommendation.priority.name)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailedRepairInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadRepairInfo()
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun loadRepairInfo() {
        // Load recommendation data from intent or database
        val recommendationId = intent.getStringExtra("recommendation_id") ?: "default"
        val title = intent.getStringExtra("recommendation_title") ?: "Unknown Issue"
        val description = intent.getStringExtra("recommendation_description") ?: "No description available"
        val priorityStr = intent.getStringExtra("recommendation_priority") ?: "MEDIUM"

        // Create recommendation object
        recommendation = DiagnosticRecommendation(
            id = recommendationId,
            title = title,
            description = description,
            priority = Priority.valueOf(priorityStr),
            confidence = 0.8f,
            estimatedCost = "$150-300",
            estimatedTime = "2-3 hours",
            category = RecommendationCategory.IMMEDIATE_ACTION,
            requiredParts = listOf("Part A", "Part B"),
            relatedCodes = listOf("P0301", "P0302")
        )

        displayRepairInfo()
    }

    private fun displayRepairInfo() {
        // Problem Description
        binding.problemDescription.text = recommendation.title
        binding.tvDescription.text = recommendation.description

        // Priority with color coding
        binding.tvPriority.text = recommendation.priority.name
        val priorityColor = when (recommendation.priority) {
            Priority.CRITICAL -> getColor(android.R.color.holo_red_dark)
            Priority.HIGH -> getColor(android.R.color.holo_orange_dark)
            Priority.MEDIUM -> getColor(android.R.color.holo_orange_light)
            Priority.LOW -> getColor(android.R.color.holo_green_dark)
        }
        binding.tvPriority.setTextColor(priorityColor)

        // Confidence
        val confidencePercent = (recommendation.confidence * 100).toInt()
        binding.tvConfidence.text = "$confidencePercent%"
        val confidenceColor = when {
            confidencePercent >= 80 -> getColor(android.R.color.holo_green_dark)
            confidencePercent >= 60 -> getColor(android.R.color.holo_orange_light)
            else -> getColor(android.R.color.holo_red_light)
        }
        binding.tvConfidence.setTextColor(confidenceColor)

        // Parts Information
        binding.tvPartsInformationDetails.text = recommendation.requiredParts.joinToString("\n") { part ->
            "• $part"
        }

        // Time and Cost Estimates
        binding.tvTimeEstimatesDetails.text = "Estimated Time: ${recommendation.estimatedTime ?: "Unknown"}"
        binding.tvCostEstimate.text = recommendation.estimatedCost ?: "Unknown"

        // Related Codes
        binding.tvRelatedCodes.text = recommendation.relatedCodes.joinToString(", ")

        // Setup action buttons
        setupActionButtons()
    }

    private fun setupActionButtons() {
        binding.btnSaveReport.setOnClickListener {
            saveRepairReport()
        }

        binding.btnShareReport.setOnClickListener {
            shareRepairReport()
        }
    }

    private fun saveRepairReport() {
        lifecycleScope.launch {
            try {
                // Generate report data
                val reportData = generateReportData()

                // Save report data to preferences for now
                // TODO: Implement proper database save when entities are properly defined
                val sharedPref = getSharedPreferences("repair_reports", Context.MODE_PRIVATE)
                with(sharedPref.edit()) {
                    putString("last_report_title", recommendation.title)
                    putString("last_report_description", recommendation.description)
                    putLong("last_report_time", System.currentTimeMillis())
                    apply()
                }

                Toast.makeText(this@DetailedRepairInfoActivity, "Report saved successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Timber.e(e, "Failed to save report")
                Toast.makeText(this@DetailedRepairInfoActivity, "Failed to save report", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun shareRepairReport() {
        try {
            val shareText = buildString {
                appendLine("Diagnostic Report")
                appendLine("==================")
                appendLine()
                appendLine("Problem: ${recommendation.title}")
                appendLine("Description: ${recommendation.description}")
                appendLine("Priority: ${recommendation.priority}")
                appendLine("Confidence: ${(recommendation.confidence * 100).toInt()}%")
                appendLine()
                appendLine("Required Parts:")
                recommendation.requiredParts.forEach { part ->
                    appendLine("  • $part")
                }
                appendLine()
                appendLine("Estimated Time: ${recommendation.estimatedTime ?: "Unknown"}")
                appendLine("Estimated Cost: ${recommendation.estimatedCost ?: "Unknown"}")
                appendLine()
                appendLine("Related Codes: ${recommendation.relatedCodes.joinToString(", ")}")
            }

            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
                putExtra(Intent.EXTRA_SUBJECT, "Diagnostic Report - ${recommendation.title}")
            }

            startActivity(Intent.createChooser(shareIntent, "Share Repair Report"))
        } catch (e: Exception) {
            Timber.e(e, "Failed to share report")
            Toast.makeText(this, "Failed to share report", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generateReportData(): String {
        return buildString {
            appendLine("Repair Report")
            appendLine("============")
            appendLine("Title: ${recommendation.title}")
            appendLine("Description: ${recommendation.description}")
            appendLine("Priority: ${recommendation.priority}")
            appendLine("Confidence: ${(recommendation.confidence * 100).toInt()}%")
            appendLine("Time: ${System.currentTimeMillis()}")
        }
    }
}
