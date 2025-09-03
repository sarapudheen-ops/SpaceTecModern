package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityGuidedFaultFindingBinding
import kotlinx.coroutines.*

class GuidedFaultFindingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGuidedFaultFindingBinding
    private var currentStep = 0
    private var selectedFault: FaultScenario? = null
    private val gffScope = CoroutineScope(Dispatchers.Main + Job())

    data class FaultScenario(
        val id: String,
        val title: String,
        val description: String,
        val symptoms: List<String>,
        val affectedSystems: List<String>,
        val steps: List<DiagnosticStep>
    )

    data class DiagnosticStep(
        val stepNumber: Int,
        val title: String,
        val instruction: String,
        val testType: TestType,
        val expectedResult: String,
        val possibleResults: List<TestResult>
    )

    data class TestResult(
        val result: String,
        val action: String,
        val nextStep: Int? = null
    )

    enum class TestType {
        VISUAL_INSPECTION,
        MEASUREMENT,
        ACTUATOR_TEST,
        CODE_SCAN,
        LIVE_DATA,
        COMPONENT_TEST
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuidedFaultFindingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadFaultScenarios()
    }

    private fun setupUI() {
        binding.apply {
            btnStartDiagnosis.setOnClickListener {
                selectedFault?.let {
                    startGuidedDiagnosis(it)
                } ?: Toast.makeText(
                    this@GuidedFaultFindingActivity,
                    "Please select a fault scenario first",
                    Toast.LENGTH_SHORT
                ).show()
            }

            btnNextStep.setOnClickListener {
                proceedToNextStep()
            }

            btnPreviousStep.setOnClickListener {
                if (currentStep > 0) {
                    currentStep--
                    displayCurrentStep()
                }
            }

            btnPerformTest.setOnClickListener {
                performCurrentTest()
            }

            // Initially hide the diagnosis panel
            diagnosisPanel.visibility = View.GONE
        }
    }

    private fun loadFaultScenarios() {
        val scenarios = listOf(
            FaultScenario(
                "ENG001",
                "Engine Won't Start",
                "Vehicle cranks but doesn't start",
                listOf("Engine cranks normally", "No start condition", "No warning lights before cranking"),
                listOf("Engine", "Fuel System", "Ignition System"),
                listOf(
                    DiagnosticStep(
                        1,
                        "Check for Fault Codes",
                        "Connect to Engine ECU and read fault codes",
                        TestType.CODE_SCAN,
                        "No critical fault codes or fuel/ignition related codes",
                        listOf(
                            TestResult("No fault codes found", "Proceed to fuel pressure test", 2),
                            TestResult("P0171 - System too lean", "Check for vacuum leaks", 5),
                            TestResult("P0300 - Random misfire", "Check ignition system", 6)
                        )
                    ),
                    DiagnosticStep(
                        2,
                        "Check Fuel Pressure",
                        "Connect fuel pressure gauge and check pressure with key on",
                        TestType.MEASUREMENT,
                        "Fuel pressure: 50-60 PSI",
                        listOf(
                            TestResult("Pressure within spec", "Check fuel injector operation", 3),
                            TestResult("Low pressure", "Check fuel pump and filter", 7),
                            TestResult("No pressure", "Test fuel pump power supply", 8)
                        )
                    ),
                    DiagnosticStep(
                        3,
                        "Test Fuel Injectors",
                        "Perform injector actuator test via scan tool",
                        TestType.ACTUATOR_TEST,
                        "All injectors clicking audibly",
                        listOf(
                            TestResult("All injectors working", "Check ignition system", 4),
                            TestResult("One or more injectors not clicking", "Test injector resistance", 9),
                            TestResult("No injectors clicking", "Check injector power supply", 10)
                        )
                    ),
                    DiagnosticStep(
                        4,
                        "Check Ignition System",
                        "Remove spark plug and check for spark during cranking",
                        TestType.VISUAL_INSPECTION,
                        "Strong blue spark visible",
                        listOf(
                            TestResult("Good spark", "Check compression", 11),
                            TestResult("Weak spark", "Test ignition coils", 12),
                            TestResult("No spark", "Check crankshaft position sensor", 13)
                        )
                    )
                )
            ),
            FaultScenario(
                "ABS001",
                "ABS Light On",
                "ABS warning light illuminated, possible ABS malfunction",
                listOf("ABS light on", "Possible brake pedal pulsation", "Traction control disabled"),
                listOf("ABS/ESP", "Wheel Speed Sensors", "Hydraulic Unit"),
                listOf(
                    DiagnosticStep(
                        1,
                        "Read ABS Fault Codes",
                        "Connect to ABS module and retrieve fault codes",
                        TestType.CODE_SCAN,
                        "Fault codes indicating specific malfunction",
                        listOf(
                            TestResult("C1234 - Wheel speed sensor", "Check affected sensor", 2),
                            TestResult("C1095 - Pump motor", "Test pump motor operation", 5),
                            TestResult("U0121 - Lost communication", "Check ABS module power/ground", 6)
                        )
                    )
                )
            ),
            FaultScenario(
                "HVAC001",
                "No A/C Cooling",
                "Air conditioning not cooling, blower working normally",
                listOf("No cold air", "Blower fan working", "A/C button illuminates"),
                listOf("HVAC", "A/C Compressor", "Refrigerant System"),
                listOf(
                    DiagnosticStep(
                        1,
                        "Check A/C Request Signal",
                        "Monitor A/C request signal in HVAC live data",
                        TestType.LIVE_DATA,
                        "A/C request active when button pressed",
                        listOf(
                            TestResult("Request signal present", "Check compressor engagement", 2),
                            TestResult("No request signal", "Check A/C button and wiring", 3),
                            TestResult("Intermittent signal", "Check refrigerant pressure sensors", 4)
                        )
                    )
                )
            ),
            FaultScenario(
                "TRANS001",
                "Transmission Shifting Issues",
                "Harsh shifting or delayed gear engagement",
                listOf("Hard shifts", "Delayed engagement", "Possible slip between gears"),
                listOf("Transmission", "TCM", "Valve Body"),
                listOf(
                    DiagnosticStep(
                        1,
                        "Check Transmission Fluid",
                        "Check fluid level and condition with engine running, transmission warm",
                        TestType.VISUAL_INSPECTION,
                        "Fluid at proper level, red/pink color, no burnt smell",
                        listOf(
                            TestResult("Fluid OK", "Read transmission codes", 2),
                            TestResult("Low fluid", "Add fluid and check for leaks", 5),
                            TestResult("Burnt/dark fluid", "Recommend transmission service", 6)
                        )
                    )
                )
            )
        )

        binding.scenarioRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.scenarioRecyclerView.adapter = FaultScenarioAdapter(scenarios) { scenario ->
            selectFaultScenario(scenario)
        }
    }

    private fun selectFaultScenario(scenario: FaultScenario) {
        selectedFault = scenario
        binding.selectedScenarioText.text = """
            Selected: ${scenario.title}
            Description: ${scenario.description}
            Symptoms: ${scenario.symptoms.joinToString(", ")}
            Affected Systems: ${scenario.affectedSystems.joinToString(", ")}
        """.trimIndent()

        binding.btnStartDiagnosis.isEnabled = true
    }

    private fun startGuidedDiagnosis(scenario: FaultScenario) {
        currentStep = 0
        binding.apply {
            scenarioSelectionPanel.visibility = View.GONE
            diagnosisPanel.visibility = View.VISIBLE
            scenarioTitleText.text = scenario.title
        }
        displayCurrentStep()
    }

    private fun displayCurrentStep() {
        selectedFault?.let { scenario ->
            if (currentStep < scenario.steps.size) {
                val step = scenario.steps[currentStep]
                binding.apply {
                    stepNumberText.text = "Step ${step.stepNumber} of ${scenario.steps.size}"
                    stepTitleText.text = step.title
                    stepInstructionText.text = step.instruction
                    expectedResultText.text = "Expected Result: ${step.expectedResult}"

                    // Update button states
                    btnPreviousStep.isEnabled = currentStep > 0
                    btnNextStep.isEnabled = false // Enable after test is performed

                    // Clear previous results
                    testResultsPanel.visibility = View.GONE
                    resultsList.removeAllViews()
                }
            } else {
                // Diagnosis complete
                showDiagnosisComplete()
            }
        }
    }

    private fun performCurrentTest() {
        selectedFault?.let { scenario ->
            val step = scenario.steps[currentStep]

            binding.progressBar.visibility = View.VISIBLE
            binding.btnPerformTest.isEnabled = false

            gffScope.launch {
                // Simulate test execution
                delay(2000)

                binding.progressBar.visibility = View.GONE
                binding.btnPerformTest.isEnabled = true

                // Show test results
                showTestResults(step)
            }
        }
    }

    private fun showTestResults(step: DiagnosticStep) {
        binding.apply {
            testResultsPanel.visibility = View.VISIBLE
            resultsList.removeAllViews()

            // Add result options
            step.possibleResults.forEach { result ->
                val button = android.widget.Button(this@GuidedFaultFindingActivity).apply {
                    text = result.result
                    setOnClickListener {
                        handleTestResult(result)
                    }
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 8, 0, 8)
                    }
                }
                resultsList.addView(button)
            }
        }
    }

    private fun handleTestResult(result: TestResult) {
        AlertDialog.Builder(this)
            .setTitle("Test Result")
            .setMessage(
                """
                Result: ${result.result}
                
                Recommended Action: ${result.action}
                """.trimIndent()
            )
            .setPositiveButton("Continue") { _, _ ->
                if (result.nextStep != null) {
                    // Jump to specific step
                    currentStep = result.nextStep - 1
                    displayCurrentStep()
                } else {
                    // Continue to next step
                    binding.btnNextStep.isEnabled = true
                }
            }
            .show()
    }

    private fun proceedToNextStep() {
        currentStep++
        displayCurrentStep()
    }

    private fun showDiagnosisComplete() {
        AlertDialog.Builder(this)
            .setTitle("Diagnosis Complete")
            .setMessage("Guided fault finding completed. Review the test results and recommended actions.")
            .setPositiveButton("Start New Diagnosis") { _, _ ->
                // Reset to scenario selection
                binding.apply {
                    scenarioSelectionPanel.visibility = View.VISIBLE
                    diagnosisPanel.visibility = View.GONE
                }
                currentStep = 0
                selectedFault = null
            }
            .setNegativeButton("Exit", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        gffScope.cancel()
    }

    // Adapter for fault scenarios
    inner class FaultScenarioAdapter(
        private val scenarios: List<FaultScenario>,
        private val onItemClick: (FaultScenario) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<FaultScenarioAdapter.ViewHolder>() {

        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val titleText: android.widget.TextView = view.findViewById(android.R.id.text1)
            val descText: android.widget.TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val scenario = scenarios[position]
            holder.titleText.text = "${scenario.id} - ${scenario.title}"
            holder.descText.text = scenario.description
            holder.itemView.setOnClickListener { onItemClick(scenario) }
        }

        override fun getItemCount() = scenarios.size
    }
}
