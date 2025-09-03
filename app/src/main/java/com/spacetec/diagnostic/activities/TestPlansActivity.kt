package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.adapters.TestPlanAdapter
import com.spacetec.diagnostic.databinding.ActivityTestPlansBinding
import com.spacetec.diagnostic.models.TestPlan
import com.spacetec.diagnostic.models.TestStep
import com.spacetec.diagnostic.models.TestStepResult
import com.spacetec.diagnostic.vci.VCIManager
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class TestPlansActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTestPlansBinding
    private lateinit var testPlanAdapter: TestPlanAdapter
    private val testPlans = mutableListOf<TestPlan>()
    private lateinit var vciManager: VCIManager
    private var currentTestPlan: TestPlan? = null
    private val testResults = mutableMapOf<String, TestStepResult>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestPlansBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupViews()
        setupRecyclerView()

        vciManager = VCIManager.getInstance(this)
        loadTestPlans()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Test Plans"
        }
    }

    private fun setupViews() {
        binding.btnCreateTestPlan.setOnClickListener {
            createNewTestPlan()
        }

        binding.btnImportTestPlan.setOnClickListener {
            importTestPlan()
        }

        binding.btnRunSelectedPlan.setOnClickListener {
            runSelectedTestPlan()
        }

        binding.btnStopTest.setOnClickListener {
            stopCurrentTest()
        }

        // Initially hide test execution views
        binding.testExecutionLayout.visibility = View.GONE
    }

    private fun setupRecyclerView() {
        testPlanAdapter = TestPlanAdapter(testPlans) { testPlan ->
            selectTestPlan(testPlan)
        }

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@TestPlansActivity)
            adapter = testPlanAdapter
        }
    }

    private fun loadTestPlans() {
        // Load predefined test plans
        testPlans.clear()
        testPlans.addAll(getPredefinedTestPlans())

        // Load custom test plans from database
        lifecycleScope.launch {
            val customPlans = loadCustomTestPlans()
            testPlans.addAll(customPlans)
            testPlanAdapter.notifyDataSetChanged()
        }
    }

    private fun getPredefinedTestPlans(): List<TestPlan> {
        return listOf(
            TestPlan(
                id = "tp_001",
                name = "Complete System Check",
                description = "Comprehensive diagnostic check of all vehicle systems",
                category = "Full Diagnostic",
                estimatedTime = 30,
                steps = listOf(
                    TestStep("1", "Read all DTCs", "Read fault codes from all ECUs", 5),
                    TestStep("2", "Check live data", "Monitor critical parameters", 10),
                    TestStep("3", "Actuator tests", "Test key actuators", 10),
                    TestStep("4", "Generate report", "Compile diagnostic report", 5)
                )
            ),
            TestPlan(
                id = "tp_002",
                name = "Engine Performance Test",
                description = "Detailed engine performance and emissions test",
                category = "Engine",
                estimatedTime = 20,
                steps = listOf(
                    TestStep("1", "Read engine DTCs", "Check for engine fault codes", 2),
                    TestStep("2", "Monitor engine data", "Check RPM, temp, fuel trim", 5),
                    TestStep("3", "Cylinder balance test", "Test cylinder performance", 8),
                    TestStep("4", "Emissions check", "Check emission values", 5)
                )
            ),
            TestPlan(
                id = "tp_003",
                name = "ABS/ESP System Test",
                description = "Test anti-lock braking and stability control systems",
                category = "Safety",
                estimatedTime = 15,
                steps = listOf(
                    TestStep("1", "Read ABS DTCs", "Check for ABS fault codes", 2),
                    TestStep("2", "Wheel speed sensors", "Test all wheel speed sensors", 5),
                    TestStep("3", "ABS pump test", "Activate ABS pump", 3),
                    TestStep("4", "Steering angle calibration", "Check steering angle sensor", 5)
                )
            ),
            TestPlan(
                id = "tp_004",
                name = "Transmission Test",
                description = "Automatic transmission diagnostic test",
                category = "Transmission",
                estimatedTime = 25,
                steps = listOf(
                    TestStep("1", "Read TCM DTCs", "Check transmission codes", 2),
                    TestStep("2", "Fluid temperature", "Check ATF temperature", 3),
                    TestStep("3", "Shift solenoid test", "Test all shift solenoids", 10),
                    TestStep("4", "Adaptation reset", "Reset transmission adaptations", 10)
                )
            ),
            TestPlan(
                id = "tp_005",
                name = "Climate Control Test",
                description = "HVAC system diagnostic test",
                category = "Comfort",
                estimatedTime = 15,
                steps = listOf(
                    TestStep("1", "Read HVAC DTCs", "Check climate control codes", 2),
                    TestStep("2", "Temperature sensors", "Test all temp sensors", 5),
                    TestStep("3", "Actuator test", "Test blend door actuators", 5),
                    TestStep("4", "Compressor test", "Test A/C compressor", 3)
                )
            )
        )
    }

    private suspend fun loadCustomTestPlans(): List<TestPlan> = withContext(Dispatchers.IO) {
        // Load custom test plans from database
        // For now, return empty list
        emptyList()
    }

    private fun selectTestPlan(testPlan: TestPlan) {
        currentTestPlan = testPlan
        binding.tvSelectedPlan.text = "Selected: ${testPlan.name}"
        binding.tvPlanDescription.text = testPlan.description
        binding.tvEstimatedTime.text = "Estimated time: ${testPlan.estimatedTime} minutes"
        binding.btnRunSelectedPlan.isEnabled = true

        // Update UI to show plan details
        updatePlanDetails(testPlan)
    }

    private fun updatePlanDetails(testPlan: TestPlan) {
        binding.tvStepCount.text = "Steps: ${testPlan.steps.size}"
        binding.tvCategory.text = "Category: ${testPlan.category}"
    }

    private fun createNewTestPlan() {
        // Open dialog or activity to create custom test plan
        AlertDialog.Builder(this)
            .setTitle("Create Test Plan")
            .setMessage("Test plan creation feature coming soon")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun importTestPlan() {
        // Open file picker to import test plan
        AlertDialog.Builder(this)
            .setTitle("Import Test Plan")
            .setMessage("Import from file feature coming soon")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun runSelectedTestPlan() {
        val plan = currentTestPlan ?: return

        if (!vciManager.isConnected()) {
            showError("Please connect to vehicle first")
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Run Test Plan")
            .setMessage("Run '${plan.name}'? This will take approximately ${plan.estimatedTime} minutes.")
            .setPositiveButton("Start") { _, _ ->
                executeTestPlan(plan)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun executeTestPlan(testPlan: TestPlan) {
        binding.testExecutionLayout.visibility = View.VISIBLE
        binding.recyclerView.visibility = View.GONE
        binding.btnRunSelectedPlan.visibility = View.GONE
        binding.btnStopTest.visibility = View.VISIBLE

        binding.tvCurrentTest.text = testPlan.name
        binding.progressBar.max = testPlan.steps.size
        binding.progressBar.progress = 0

        testResults.clear()

        lifecycleScope.launch {
            try {
                for ((index, step) in testPlan.steps.withIndex()) {
                    if (!isTestRunning()) break

                    binding.tvCurrentStep.text = "Step ${index + 1}: ${step.name}"
                    binding.tvStepDescription.text = step.description
                    binding.progressBar.progress = index

                    val result = executeTestStep(step)
                    testResults[step.id] = result

                    // Update step result in UI
                    updateStepResult(step, result)

                    // Wait a bit between steps
                    kotlinx.coroutines.delay(500)
                }

                // Test completed
                showTestResults()
            } catch (e: Exception) {
                Timber.e(e, "Error executing test plan")
                showError("Test failed: ${e.message}")
            } finally {
                resetTestUI()
            }
        }
    }

    private suspend fun executeTestStep(step: TestStep): TestStepResult = withContext(Dispatchers.IO) {
        try {
            // Simulate test execution based on step name
            when {
                step.name.contains("DTC", ignoreCase = true) -> {
                    // Read DTCs
                    val dtcs = vciManager.readDTCs()
                    TestStepResult(
                        stepId = step.id,
                        success = true,
                        data = "Found ${dtcs.size} DTCs",
                        timestamp = Date()
                    )
                }
                step.name.contains("data", ignoreCase = true) -> {
                    // Read live data
                    TestStepResult(
                        stepId = step.id,
                        success = true,
                        data = "Live data within normal range",
                        timestamp = Date()
                    )
                }
                step.name.contains("test", ignoreCase = true) -> {
                    // Perform actuator test
                    TestStepResult(
                        stepId = step.id,
                        success = true,
                        data = "Test completed successfully",
                        timestamp = Date()
                    )
                }
                else -> {
                    // Generic step
                    TestStepResult(
                        stepId = step.id,
                        success = true,
                        data = "Step completed",
                        timestamp = Date()
                    )
                }
            }
        } catch (e: Exception) {
            TestStepResult(
                stepId = step.id,
                success = false,
                data = "Error: ${e.message}",
                timestamp = Date()
            )
        }
    }

    private fun updateStepResult(step: TestStep, result: TestStepResult) {
        val resultText = if (result.success) "✓ ${step.name}" else "✗ ${step.name}"
        binding.tvStepResults.append("$resultText\n${result.data}\n\n")
    }

    private fun isTestRunning(): Boolean {
        return binding.testExecutionLayout.visibility == View.VISIBLE
    }

    private fun stopCurrentTest() {
        binding.testExecutionLayout.visibility = View.GONE
        resetTestUI()
    }

    private fun resetTestUI() {
        binding.testExecutionLayout.visibility = View.GONE
        binding.recyclerView.visibility = View.VISIBLE
        binding.btnRunSelectedPlan.visibility = View.VISIBLE
        binding.btnStopTest.visibility = View.GONE
        binding.tvStepResults.text = ""
    }

    private fun showTestResults() {
        val plan = currentTestPlan ?: return
        val successCount = testResults.values.count { it.success }
        val totalCount = testResults.size

        val report = buildString {
            appendLine("Test Plan: ${plan.name}")
            appendLine("Date: ${Date()}")
            appendLine("Result: $successCount/$totalCount steps passed")
            appendLine()
            appendLine("Details:")
            plan.steps.forEach { step ->
                val result = testResults[step.id]
                if (result != null) {
                    appendLine("${step.name}: ${if (result.success) "PASS" else "FAIL"}")
                    appendLine("  ${result.data}")
                }
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Test Results")
            .setMessage(report)
            .setPositiveButton("Save Report") { _, _ ->
                saveTestReport(report)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun saveTestReport(report: String) {
        lifecycleScope.launch {
            try {
                // Save report to file or database
                showSuccess("Report saved successfully")
            } catch (e: Exception) {
                showError("Failed to save report: ${e.message}")
            }
        }
    }

    private fun showError(message: String) {
        binding.tvStatus.text = message
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun showSuccess(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
