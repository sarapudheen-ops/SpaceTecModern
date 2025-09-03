package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.adapters.ODISFeatureAdapter
import com.spacetec.diagnostic.databinding.ActivityOdisBinding

class ODISActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOdisBinding
    private lateinit var features: List<ODISFeature>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOdisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up ODIS feature menu
        setupODISMenu()
    }

    private fun setupRecyclerView(features: List<ODISFeature>) {
        val adapter = ODISFeatureAdapter(features) { feature ->
            handleFeatureClick(feature)
        }
        binding.odisRecyclerView.adapter = adapter
    }

    private fun handleFeatureClick(feature: ODISFeature) {
        when (feature.name) {
            "Control Units" -> {
                startActivity(Intent(this, ControlUnitsActivity::class.java))
            }
            "Diagnostic Functions" -> {
                startActivity(Intent(this, DiagnosticFunctionsActivity::class.java))
            }
            "Service Functions" -> {
                startActivity(Intent(this, ServiceFunctionsActivity::class.java))
            }
            "Adaptation" -> {
                startActivity(Intent(this, AdaptationActivity::class.java))
            }
            "Vehicle Configuration" -> {
                startActivity(Intent(this, VehicleConfigurationActivity::class.java))
            }
            "Flash Programming" -> {
                startActivity(Intent(this, FlashProgrammingActivity::class.java))
            }
            "Guided Fault Finding" -> {
                startActivity(Intent(this, GuidedFaultFindingActivity::class.java))
            }
            "Test Plans" -> {
                startActivity(Intent(this, TestPlansActivity::class.java))
            }
            "Measuring Blocks" -> {
                // Use existing LiveDataActivity
                startActivity(Intent(this, LiveDataActivity::class.java))
            }
            "Basic Settings" -> {
                startActivity(Intent(this, AdaptationActivity::class.java))
            }
            "Output Tests" -> {
                // Use existing ActuatorTestActivity
                startActivity(Intent(this, ActuatorTestActivity::class.java))
            }
            "Security Access" -> {
                startActivity(Intent(this, SecurityAccessActivity::class.java))
            }
        }
    }

    data class ODISFeature(val name: String, val description: String)

    private fun setupODISMenu() {
        features = listOf(
            // Core
            ODISFeature("--- Core Functions ---", ""),
            ODISFeature("Control Units", "Access and manage ECU control units."),
            ODISFeature("Diagnostic Functions", "Run diagnostic tests and checks."),
            ODISFeature("Service Functions", "Perform service resets like oil and brakes."),
            ODISFeature("Adaptation", "Adapt and set features."),
            ODISFeature("Vehicle Configuration", "View and modify vehicle configuration"),
            ODISFeature("Guided Fault Finding", "Step-by-step diagnostic procedures"),
            ODISFeature("Measuring Blocks", "View live data from control units"),
            // Advanced
            ODISFeature("--- Advanced ---", ""),
            ODISFeature("Test Plans", "Execute predefined diagnostic plans"),
            ODISFeature("Data Logger", "Advanced, multi-channel data capture"),
            ODISFeature("Component Protection", "Anti-theft and adaptation procedures"),
            // Workshop/Docs
            ODISFeature("--- Workshop ---", ""),
            ODISFeature("Workshop Docs", "Wiring diagrams, repair info, tech bulletins"),
            // Online
            ODISFeature("--- Online ---", ""),
            ODISFeature("Flash Programming", "Update ECU firmware and software"),
            ODISFeature("Online Coding/SVM", "Cloud/SVM code and ECU campaigns"),
            // Reporting
            ODISFeature("--- Reports ---", ""),
            ODISFeature("Advanced Reporting", "Detailed PDF export, attachments, shop email"),
            // Util
            ODISFeature("Output Tests", "Activate components for testing"),
            ODISFeature("Basic Settings", "Perform basic ECU settings and adaptations"),
            ODISFeature("Security Access", "Login and component protection")
        )

        // Set up RecyclerView
        binding.odisRecyclerView.layoutManager = LinearLayoutManager(this)
        setupRecyclerView(features)
    }
}
