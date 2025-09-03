package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.adapters.ActuatorTestAdapter
import com.spacetec.diagnostic.databinding.ActivityActuatorTestBinding
import com.spacetec.diagnostic.models.ActuatorTest
import com.spacetec.diagnostic.models.TestResult
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch

class ActuatorTestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityActuatorTestBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var actuatorTestAdapter: ActuatorTestAdapter

    private var isOfflineMode = false
    private var ecuName: String? = null
    private var ecuAddress: String? = null

    // Common actuator tests
    private val actuatorTests = listOf(
        ActuatorTest(
            id = "fuel_pump",
            name = "Fuel Pump",
            description = "Activate fuel pump for 3 seconds",
            module = "Engine"
        ),
        ActuatorTest(
            id = "cooling_fan",
            name = "Cooling Fan",
            description = "Turn on cooling fan",
            module = "Engine"
        ),
        ActuatorTest(
            id = "abs_motor_test",
            name = "ABS Motor",
            description = "Cycle ABS motor",
            module = "ABS"
        ),
        ActuatorTest(
            id = "light_flash",
            name = "Light Flash",
            description = "Flash high-beams and tail lights",
            module = "Body"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityActuatorTestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Actuator Tests"

        ecuName = intent.getStringExtra("ECU_NAME")
        ecuAddress = intent.getStringExtra("ECU_ADDRESS")

        diagnosticService = DiagnosticService.getInstance()
        isOfflineMode = false // Mock mode for now

        setupRecyclerView()
        setupListeners()
    }

    private fun setupRecyclerView() {
        actuatorTestAdapter = ActuatorTestAdapter { test ->
            runTest(test)
        }
        binding.recyclerViewTests.apply {
            layoutManager = LinearLayoutManager(this@ActuatorTestActivity)
            adapter = actuatorTestAdapter
        }
        actuatorTestAdapter.submitList(actuatorTests)
    }

    private fun setupListeners() {
        // No start all button in current layout
        // Could add one or use FAB for this functionality
    }

    private fun runTest(test: ActuatorTest) {
        lifecycleScope.launch {
            try {
                binding.progressBar.visibility = View.VISIBLE
                binding.textCurrentTest.text = "Running test: ${test.name}..."
                binding.textCurrentTest.visibility = View.VISIBLE

                val testParams = showParameterDialog(test)
                val result = diagnosticService.performActuatorTest(
                    test,
                    testParams
                )

                when (result) {
                    TestResult.SUCCESS -> {
                        binding.textCurrentTest.text = "${test.name}: SUCCESS"
                        Toast.makeText(this@ActuatorTestActivity, "Test successful", Toast.LENGTH_SHORT).show()
                    }
                    TestResult.FAILURE -> {
                        binding.textCurrentTest.text = "${test.name}: FAILURE"
                        Toast.makeText(this@ActuatorTestActivity, "Test failed", Toast.LENGTH_SHORT).show()
                    }
                    TestResult.INCOMPLETE -> {
                        binding.textCurrentTest.text = "${test.name}: INCOMPLETE"
                        Toast.makeText(this@ActuatorTestActivity, "Test incomplete", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        binding.textCurrentTest.text = "${test.name}: UNKNOWN"
                        Toast.makeText(this@ActuatorTestActivity, "Test result unknown", Toast.LENGTH_SHORT).show()
                    }
                }

                logTestResult(test, result)
            } catch (e: Exception) {
                Toast.makeText(this@ActuatorTestActivity, "Test error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private suspend fun showParameterDialog(test: ActuatorTest): Map<String, Any> {
        // In a real app, show dialog to collect test parameters
        return emptyMap()
    }

    private fun logTestResult(test: ActuatorTest, result: TestResult) {
        // In a real app, save test results to database or file
        val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())

        val logEntry = "$timestamp - ${test.name}: $result\n"
        // Save to test history
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, ActuatorTestActivity::class.java)
        }
    }
}
