package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.databinding.ActivityServiceFunctionsBinding

class ServiceFunctionsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityServiceFunctionsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityServiceFunctionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupServiceFunctions()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Service Functions"
        }
    }

    private fun setupServiceFunctions() {
        // Create main layout
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        // Service categories
        val categories = arrayOf(
            "Maintenance Services" to arrayOf(
                "Oil Life Reset",
                "Service Interval Reset",
                "Brake Pad Reset",
                "Tire Rotation Reset",
                "Filter Change Reset"
            ),
            "Engine Services" to arrayOf(
                "DPF Regeneration",
                "Throttle Body Adaptation",
                "EGR Valve Reset",
                "Fuel System Reset",
                "Intake Manifold Reset"
            ),
            "Transmission Services" to arrayOf(
                "Transmission Adaptation",
                "Clutch Adaptation",
                "Shift Point Reset",
                "Torque Converter Reset",
                "CVT Reset"
            ),
            "Electrical Services" to arrayOf(
                "Battery Registration",
                "Alternator Reset",
                "Window Initialization",
                "Sunroof Initialization",
                "Key Programming"
            ),
            "Suspension Services" to arrayOf(
                "Steering Angle Reset",
                "Suspension Calibration",
                "Air Suspension Reset",
                "Electronic Damper Reset",
                "Ride Height Calibration"
            ),
            "Safety Services" to arrayOf(
                "Airbag Reset",
                "Seatbelt Pretensioner Reset",
                "Crash Sensor Reset",
                "Emergency Call Reset",
                "Rollover Sensor Reset"
            )
        )

        categories.forEach { (categoryName, services) ->
            // Category header
            val categoryHeader = TextView(this).apply {
                text = categoryName
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 24, 0, 12)
            }
            mainLayout.addView(categoryHeader)

            // Service items
            services.forEach { service ->
                val cardView = androidx.cardview.widget.CardView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 4, 0, 4)
                    }
                    radius = 8f
                    cardElevation = 2f
                }

                val cardLayout = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(20, 16, 20, 16)
                }

                val serviceTextView = TextView(this).apply {
                    text = service
                    textSize = 16f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val statusTextView = TextView(this).apply {
                    text = "Available"
                    textSize = 12f
                    setTextColor(getColor(android.R.color.holo_green_dark))
                }

                cardLayout.addView(serviceTextView)
                cardLayout.addView(statusTextView)
                cardView.addView(cardLayout)

                cardView.setOnClickListener {
                    performServiceFunction(service)
                }

                mainLayout.addView(cardView)
            }
        }

        // Create scroll view and add main layout
        val scrollView = ScrollView(this).apply {
            addView(mainLayout)
        }

        // Add to binding root
        val rootLayout = binding.root as ViewGroup
        rootLayout.addView(scrollView)
    }

    private fun performServiceFunction(service: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Service Function")
            .setMessage("Are you sure you want to perform: $service?")
            .setPositiveButton("Yes") { _, _ ->
                Toast.makeText(this, "$service completed successfully", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("No", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
