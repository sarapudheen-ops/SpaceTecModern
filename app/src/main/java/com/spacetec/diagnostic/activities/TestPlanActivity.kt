package com.spacetec.diagnostic.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.databinding.ActivityTestPlanBinding
import com.spacetec.diagnostic.odis.*
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch

class TestPlanActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTestPlanBinding
    private lateinit var engine: TestPlanEngine
    private lateinit var diag: DiagnosticService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize the singleton and assign
        DiagnosticService.initialize(this)
        diag = DiagnosticService
        engine = TestPlanEngine(diag)

        setupUI()
    }

    private fun setupUI() {
        binding.btnStartPlan.setOnClickListener {
            binding.planResult.text = "Running..."
            runPlan()
        }
    }

    private fun runPlan() {
        val plan = TestPlan(
            name = "No-Start Diagnosis",
            steps = listOf(
                TestPlanStep(
                    description = "Check for Immobilizer/Engine DTCs",
                    action = TestPlanAction.CHECK_DTC,
                    dtcCodes = listOf("P1570", "P0250"), // Immo/ECU lock
                    nextIfOK = 1, // step 2
                    nextIfFail = 5 // step 6 (Immo adaptation)
                ),
                TestPlanStep(
                    description = "Read Engine RPM",
                    action = TestPlanAction.READ_PID,
                    pid = "010C", // Standard OBD-II Engine RPM PID
                    nextIfOK = 2
                ),
                TestPlanStep(
                    description = "Read Battery Voltage",
                    action = TestPlanAction.READ_PID,
                    pid = "0142", // OBD-II Battery Voltage
                    nextIfOK = 3
                ),
                TestPlanStep(
                    description = "Run Fuel Pump Actuator Test",
                    action = TestPlanAction.ACTUATE,
                    actuator = "FUEL_PUMP_ON",
                    nextIfOK = 4
                ),
                TestPlanStep(
                    description = "Check Start Authorization Bit (Immo)",
                    action = TestPlanAction.READ_PID,
                    pid = "23A2", // Example Immo Auth Bit
                    nextIfOK = 6 // done, authorized
                ),
                TestPlanStep(
                    description = "Immobilizer Adaptation Needed",
                    action = TestPlanAction.SECURITY_ACCESS,
                    nextIfOK = 6,
                    nextIfFail = 6
                )
            )
        )

        lifecycleScope.launch {
            val results = mutableListOf<String>()
            engine.runTestPlan(plan, "0x7E0", results)
            binding.planResult.text = results.joinToString("\n")
        }
    }
}
