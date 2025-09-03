package com.spacetec.diagnostic.advanced

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import com.spacetec.diagnostic.databinding.ActivityAdvancedDiagnosticBinding
import com.spacetec.diagnostic.models.DiagnosticCode
import com.spacetec.diagnostic.models.Vehicle
import com.spacetec.diagnostic.models.VehicleInfo
import com.spacetec.diagnostic.models.toVehicleInfo
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class AdvancedDiagnosticActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdvancedDiagnosticBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var guidedDiagnosticEngine: GuidedDiagnosticEngine

    private lateinit var recommendationAdapter: RecommendationAdapter
    private lateinit var flowchartAdapter: FlowchartAdapter
    private lateinit var symptomAdapter: SymptomAdapter

    private var currentVehicle: Vehicle? = null
    private var selectedSymptoms = mutableListOf<String>()
    private var currentDtcCodes = mutableListOf<DiagnosticCode>()

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, AdvancedDiagnosticActivity::class.java)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdvancedDiagnosticBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        initializeServices()
        setupUI()
        observeStates()
        loadSymptoms()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Advanced Diagnostics"
        }
    }

    private fun initializeServices() {
        diagnosticService = DiagnosticService.getInstance(this)
        guidedDiagnosticEngine = GuidedDiagnosticEngine(this)
    }

    private fun setupUI() {
        setupTabLayout()
        setupRecyclerViews()
        setupClickListeners()
    }

    private fun setupTabLayout() {
        val adapter = AdvancedDiagnosticPagerAdapter(this)
        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Symptoms"
                1 -> "Flowcharts"
                2 -> "Recommendations"
                3 -> "Maintenance"
                else -> ""
            }
        }.attach()
    }

    private fun setupRecyclerViews() {
        // Symptoms RecyclerView
        symptomAdapter = SymptomAdapter { symptom, isSelected ->
            if (isSelected) {
                selectedSymptoms.add(symptom)
            } else {
                selectedSymptoms.remove(symptom)
            }
            updateStartDiagnosisButton()
        }

        binding.recyclerViewSymptoms.apply {
            layoutManager = LinearLayoutManager(this@AdvancedDiagnosticActivity)
            adapter = symptomAdapter
        }

        // Recommendations RecyclerView
        recommendationAdapter = RecommendationAdapter { recommendation ->
            handleRecommendationClick(recommendation)
        }

        binding.recyclerViewRecommendations.apply {
            layoutManager = LinearLayoutManager(this@AdvancedDiagnosticActivity)
            adapter = recommendationAdapter
        }

        // Flowchart RecyclerView
        flowchartAdapter = FlowchartAdapter { flowchart ->
            startFlowchartDiagnosis(flowchart)
        }

        binding.recyclerViewFlowcharts.apply {
            layoutManager = GridLayoutManager(this@AdvancedDiagnosticActivity, 2)
            adapter = flowchartAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnStartDiagnosis.setOnClickListener {
            if (selectedSymptoms.isNotEmpty()) {
                startGuidedDiagnosis()
            } else {
                Toast.makeText(this, "Please select at least one symptom", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnScanCodes.setOnClickListener {
            scanForDiagnosticCodes()
        }

        binding.btnPredictiveMaintenance.setOnClickListener {
            performPredictiveMaintenance()
        }

        binding.fabQuickDiagnosis.setOnClickListener {
            showQuickDiagnosisDialog()
        }
    }

    private fun observeStates() {
        // Observe diagnostic session
        guidedDiagnosticEngine.currentDiagnosticSession
            .onEach { session ->
                session?.let {
                    updateDiagnosticSessionUI(it)
                }
            }
            .launchIn(lifecycleScope)

        // Observe recommendations
        guidedDiagnosticEngine.diagnosticRecommendations
            .onEach { recommendations ->
                recommendationAdapter.submitList(recommendations)
                updateRecommendationsBadge(recommendations.size)
            }
            .launchIn(lifecycleScope)

        // Observe progress
        guidedDiagnosticEngine.diagnosticProgress
            .onEach { progress ->
                binding.progressBarDiagnosis.progress = progress
                if (progress > 0) {
                    binding.progressBarDiagnosis.visibility = View.VISIBLE
                } else {
                    binding.progressBarDiagnosis.visibility = View.GONE
                }
            }
            .launchIn(lifecycleScope)

        // Observe vehicle info
        diagnosticService.currentVehicle
            .onEach { vehicle ->
                currentVehicle = vehicle
                updateVehicleInfoUI(vehicle?.toVehicleInfo())
            }
            .launchIn(lifecycleScope)
    }

    private fun loadSymptoms() {
        val commonSymptoms = listOf(
            "Engine won't start",
            "Engine cranks but won't start",
            "Rough idle",
            "Engine stalling",
            "Poor fuel economy",
            "Black smoke from exhaust",
            "White smoke from exhaust",
            "Engine overheating",
            "Check engine light on",
            "ABS light on",
            "Brake warning light",
            "No A/C cooling",
            "Heater not working",
            "Transmission slipping",
            "Hard shifting",
            "Steering wheel vibration",
            "Brake pedal pulsation",
            "Unusual noises",
            "Electrical issues",
            "Battery warning light"
        )

        symptomAdapter.submitList(commonSymptoms)
    }

    private fun updateStartDiagnosisButton() {
        binding.btnStartDiagnosis.isEnabled = selectedSymptoms.isNotEmpty()
        binding.btnStartDiagnosis.text = if (selectedSymptoms.isNotEmpty()) {
            "Start Diagnosis (${selectedSymptoms.size} symptoms)"
        } else {
            "Start Diagnosis"
        }
    }

    private fun startGuidedDiagnosis() {
        val vehicleInfo = currentVehicle?.toVehicleInfo()
        if (vehicleInfo == null) {
            Toast.makeText(this, "Please connect to vehicle first", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            binding.progressBarDiagnosis.visibility = View.VISIBLE

            try {
                guidedDiagnosticEngine.startGuidedDiagnosis(
                    vehicleInfo,
                    selectedSymptoms.toList(),
                    currentDtcCodes.toList()
                )

                // Switch to recommendations tab
                binding.viewPager.currentItem = 2
            } catch (e: Exception) {
                Toast.makeText(
                    this@AdvancedDiagnosticActivity,
                    "Failed to start diagnosis: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun scanForDiagnosticCodes() {
        if (!diagnosticService.isConnected()) {
            Toast.makeText(this, "Please connect to vehicle first", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            binding.progressBarDiagnosis.visibility = View.VISIBLE

            try {
                val codes = diagnosticService.readDiagnosticCodes()
                currentDtcCodes.clear()
                currentDtcCodes.addAll(codes)

                updateDtcCodesUI(codes)

                if (codes.isNotEmpty()) {
                    // Auto-generate recommendations based on codes
                    val vehicleInfo = currentVehicle?.toVehicleInfo()
                    if (vehicleInfo != null) {
                        guidedDiagnosticEngine.startGuidedDiagnosis(
                            vehicleInfo,
                            selectedSymptoms.toList(),
                            codes
                        )
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@AdvancedDiagnosticActivity,
                    "Failed to scan codes: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                binding.progressBarDiagnosis.visibility = View.GONE
            }
        }
    }

    private fun performPredictiveMaintenance() {
        val vehicleInfo = currentVehicle?.toVehicleInfo()
        if (vehicleInfo == null) {
            Toast.makeText(this, "Please connect to vehicle first", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            binding.progressBarDiagnosis.visibility = View.VISIBLE

            try {
                val liveData = diagnosticService.getLiveData()
                val recommendations = guidedDiagnosticEngine.getPredictiveMaintenanceRecommendations(
                    vehicleInfo,
                    liveData
                )

                showPredictiveMaintenanceDialog(recommendations)
            } catch (e: Exception) {
                Toast.makeText(
                    this@AdvancedDiagnosticActivity,
                    "Failed to generate maintenance recommendations: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                binding.progressBarDiagnosis.visibility = View.GONE
            }
        }
    }

    private fun showQuickDiagnosisDialog() {
        val quickOptions = arrayOf(
            "Engine Problems",
            "Brake System",
            "Electrical Issues",
            "Transmission",
            "HVAC System",
            "Suspension",
            "Fuel System"
        )

        MaterialAlertDialogBuilder(this)
            .setTitle("Quick Diagnosis")
            .setItems(quickOptions) { _, which ->
                val selectedOption = quickOptions[which]
                performQuickDiagnosis(selectedOption)
            }
            .show()
    }

    private fun performQuickDiagnosis(category: String) {
        val symptoms = when (category) {
            "Engine Problems" -> listOf("Engine won't start", "Rough idle", "Poor fuel economy")
            "Brake System" -> listOf("Brake warning light", "Brake pedal pulsation", "ABS light on")
            "Electrical Issues" -> listOf("Battery warning light", "Electrical issues", "Check engine light on")
            "Transmission" -> listOf("Transmission slipping", "Hard shifting")
            "HVAC System" -> listOf("No A/C cooling", "Heater not working")
            "Suspension" -> listOf("Steering wheel vibration", "Unusual noises")
            "Fuel System" -> listOf("Poor fuel economy", "Engine stalling")
            else -> emptyList()
        }

        selectedSymptoms.clear()
        selectedSymptoms.addAll(symptoms)
        symptomAdapter.updateSelectedSymptoms(symptoms)
        updateStartDiagnosisButton()

        // Auto-start diagnosis
        startGuidedDiagnosis()
    }

    private fun startFlowchartDiagnosis(flowchart: DiagnosticFlowchart) {
        val intent = FlowchartDiagnosisActivity.newIntent(this, flowchart)
        startActivity(intent)
    }

    private fun handleRecommendationClick(recommendation: DiagnosticRecommendation) {
        when (recommendation.category) {
            RecommendationCategory.IMMEDIATE_ACTION -> {
                showImmediateActionDialog(recommendation)
            }
            RecommendationCategory.SCHEDULED_MAINTENANCE -> {
                scheduleMaintenanceReminder(recommendation)
            }
            RecommendationCategory.MONITORING_REQUIRED -> {
                startMonitoringMode(recommendation)
            }
            RecommendationCategory.INFORMATION_ONLY -> {
                showInformationDialog(recommendation)
            }
        }
    }

    private fun showImmediateActionDialog(recommendation: DiagnosticRecommendation) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Immediate Action Required")
            .setMessage(
                "${recommendation.title}\n\n${recommendation.description}\n\nEstimated Cost: ${recommendation.estimatedCost}\nEstimated Time: ${recommendation.estimatedTime}"
            )
            .setPositiveButton("View Details") { _, _ ->
                // Show detailed repair information
                showDetailedRepairInfo(recommendation)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDetailedRepairInfo(recommendation: DiagnosticRecommendation) {
        val intent = DetailedRepairInfoActivity.newIntent(this, recommendation)
        startActivity(intent)
    }

    private fun scheduleMaintenanceReminder(recommendation: DiagnosticRecommendation) {
        // Implementation for scheduling maintenance reminder
        Toast.makeText(this, "Maintenance reminder scheduled", Toast.LENGTH_SHORT).show()
    }

    private fun startMonitoringMode(recommendation: DiagnosticRecommendation) {
        // Implementation for monitoring mode
        Toast.makeText(this, "Monitoring mode activated", Toast.LENGTH_SHORT).show()
    }

    private fun showInformationDialog(recommendation: DiagnosticRecommendation) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Information")
            .setMessage(recommendation.description)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showPredictiveMaintenanceDialog(recommendations: List<MaintenanceRecommendation>) {
        if (recommendations.isEmpty()) {
            Toast.makeText(this, "No maintenance recommendations at this time", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = PredictiveMaintenanceActivity.newIntent(this, recommendations)
        startActivity(intent)
    }

    private fun updateDiagnosticSessionUI(session: DiagnosticSession) {
        binding.apply {
            textSessionId.text = "Session: ${session.id.take(8)}"
            textSessionStatus.text = "Active"

            // Update symptoms chips
            chipGroupSymptoms.removeAllViews()
            session.symptoms.forEach { symptom ->
                val chip = Chip(this@AdvancedDiagnosticActivity)
                chip.text = symptom
                chip.isCheckable = false
                chipGroupSymptoms.addView(chip)
            }

            // Update DTC codes chips
            chipGroupDtcCodes.removeAllViews()
            session.dtcCodes.forEach { code ->
                val chip = Chip(this@AdvancedDiagnosticActivity)
                chip.text = code.code
                chip.isCheckable = false
                chipGroupDtcCodes.addView(chip)
            }
        }
    }

    private fun updateRecommendationsBadge(count: Int) {
        val badge = binding.tabLayout.getTabAt(2)?.orCreateBadge
        badge?.apply {
            number = count
            isVisible = count > 0
        }
    }

    private fun updateVehicleInfoUI(vehicle: VehicleInfo?) {
        binding.apply {
            if (vehicle != null) {
                textVehicleInfo.text = "${vehicle.make} ${vehicle.model} ${vehicle.year}"
                textVin.text = "VIN: ${vehicle.vin}"
                cardVehicleInfo.visibility = View.VISIBLE
            } else {
                cardVehicleInfo.visibility = View.GONE
            }
        }
    }

    private fun updateDtcCodesUI(codes: List<DiagnosticCode>) {
        binding.apply {
            if (codes.isNotEmpty()) {
                textDtcCount.text = "${codes.size} codes found"
                textDtcCount.visibility = View.VISIBLE

                // Show first few codes
                val codeText = codes.take(3).joinToString(", ") { it.code }
                textDtcCodes.text = codeText + if (codes.size > 3) "..." else ""
                textDtcCodes.visibility = View.VISIBLE
            } else {
                textDtcCount.visibility = View.GONE
                textDtcCodes.visibility = View.GONE
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
