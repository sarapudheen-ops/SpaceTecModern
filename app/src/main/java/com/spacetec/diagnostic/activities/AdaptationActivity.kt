package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.databinding.ActivityAdaptationBinding

class AdaptationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdaptationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdaptationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupAdaptationFunctions()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Adaptation Functions"
        }
    }

    private fun setupAdaptationFunctions() {
        // Create main layout
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        // Adaptation categories
        val categories = arrayOf(
            "Engine Adaptations" to arrayOf(
                "Throttle Body Adaptation",
                "Idle Speed Adaptation",
                "Fuel Injection Adaptation",
                "Turbo Pressure Adaptation",
                "EGR Valve Adaptation"
            ),
            "Transmission Adaptations" to arrayOf(
                "Clutch Adaptation",
                "Shift Point Adaptation",
                "Torque Converter Adaptation",
                "CVT Belt Adaptation",
                "Gear Position Adaptation"
            ),
            "Steering Adaptations" to arrayOf(
                "Steering Angle Sensor Adaptation",
                "Power Steering Adaptation",
                "Lane Keeping Assist Adaptation",
                "Parking Assist Adaptation",
                "Electronic Stability Control Adaptation"
            ),
            "Body Adaptations" to arrayOf(
                "Window Regulator Adaptation",
                "Sunroof Adaptation",
                "Seat Position Adaptation",
                "Mirror Position Adaptation",
                "Door Lock Adaptation"
            ),
            "Climate Adaptations" to arrayOf(
                "HVAC Actuator Adaptation",
                "Temperature Sensor Adaptation",
                "Blower Motor Adaptation",
                "Refrigerant Pressure Adaptation",
                "Cabin Filter Adaptation"
            ),
            "Suspension Adaptations" to arrayOf(
                "Ride Height Adaptation",
                "Damper Adaptation",
                "Air Suspension Adaptation",
                "Level Sensor Adaptation",
                "Electronic Damper Adaptation"
            )
        )

        categories.forEach { (categoryName, adaptations) ->
            // Category header
            val categoryHeader = TextView(this).apply {
                text = categoryName
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 24, 0, 12)
            }
            mainLayout.addView(categoryHeader)

            // Adaptation items
            adaptations.forEach { adaptation ->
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

                val adaptationTextView = TextView(this).apply {
                    text = adaptation
                    textSize = 16f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val statusIcon = TextView(this).apply {
                    text = "⚙️"
                    textSize = 18f
                }

                cardLayout.addView(adaptationTextView)
                cardLayout.addView(statusIcon)
                cardView.addView(cardLayout)

                cardView.setOnClickListener {
                    performAdaptation(adaptation)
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

    private fun performAdaptation(adaptation: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Adaptation Procedure")
            .setMessage(
                "This will perform: $adaptation\n\nIMPORTANT: Follow all safety procedures and ensure the vehicle is in a safe condition before proceeding."
            )
            .setPositiveButton("Start Adaptation") { _, _ ->
                startAdaptationProcess(adaptation)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startAdaptationProcess(adaptation: String) {
        val progressDialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Adaptation in Progress")
            .setMessage("Performing $adaptation...")
            .setCancelable(false)
            .create()
        progressDialog.show()

        // Simulate adaptation process
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            progressDialog.dismiss()

            android.app.AlertDialog.Builder(this)
                .setTitle("Adaptation Complete")
                .setMessage("$adaptation completed successfully!\n\nPlease test the system to ensure proper operation.")
                .setPositiveButton("OK", null)
                .show()
        }, 3000)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
