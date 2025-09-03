package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.adapters.DiagnosticFeaturesAdapter
import com.spacetec.diagnostic.models.DiagnosticFeature

class DiagnosticsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var featuresAdapter: DiagnosticFeaturesAdapter

    private val diagnosticFeatures = listOf(
        DiagnosticFeature(
            id = "actuator_test",
            title = "Actuator Test",
            description = "Test vehicle actuators and components",
            iconResId = R.drawable.ic_settings,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "auto_scan",
            title = "Auto Scan",
            description = "Automatically scan all vehicle modules",
            iconResId = R.drawable.ic_search,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "freeze_frame",
            title = "Freeze Frame",
            description = "View freeze frame data for DTCs",
            iconResId = R.drawable.ic_freeze,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "live_data",
            title = "Live Data",
            description = "View real-time vehicle parameters",
            iconResId = R.drawable.ic_chart,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "read_codes",
            title = "Read Codes",
            description = "Read diagnostic trouble codes",
            iconResId = R.drawable.ic_list,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "service_functions",
            title = "Service Functions",
            description = "Perform special service operations",
            iconResId = R.drawable.ic_build,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "vehicle_info",
            title = "Vehicle Information",
            description = "Display vehicle identification data",
            iconResId = R.drawable.ic_info,
            requiresConnection = true
        ),
        DiagnosticFeature(
            id = "battery_test",
            title = "Battery Test",
            description = "Comprehensive battery system testing",
            iconResId = R.drawable.ic_battery,
            requiresConnection = false
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diagnostics)

        supportActionBar?.title = "Diagnostics"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recyclerViewFeatures)
        featuresAdapter = DiagnosticFeaturesAdapter(diagnosticFeatures) { feature ->
            onFeatureSelected(feature)
        }

        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@DiagnosticsActivity)
            adapter = featuresAdapter
        }
    }

    private fun onFeatureSelected(feature: DiagnosticFeature) {
        when (feature.id) {
            "actuator_test" -> startActivity(Intent(this, ActuatorTestActivity::class.java))
            "auto_scan" -> startActivity(Intent(this, AutoScanActivity::class.java))
            "freeze_frame" -> startActivity(Intent(this, FreezeFrameActivity::class.java))
            "live_data" -> startActivity(Intent(this, LiveDataGaugeActivity::class.java))
            "read_codes" -> startActivity(Intent(this, ReadCodesActivity::class.java))
            "service_functions" -> startActivity(Intent(this, ServiceFunctionsActivity::class.java))
            "vehicle_info" -> startActivity(Intent(this, VehicleInfoActivity::class.java))
            "battery_test" -> startActivity(Intent(this, BatteryTestActivity::class.java))
            else -> Toast.makeText(this, "Feature not implemented yet", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
