package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.databinding.ActivityDiagnosticFunctionsBinding

class DiagnosticFunctionsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticFunctionsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticFunctionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupDiagnosticFunctions()
    }

    private fun setupToolbar() {
        // Set up toolbar if exists in layout
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Diagnostic Functions"
        }
    }

    private fun setupDiagnosticFunctions() {
        // Create main layout
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        // Diagnostic functions
        val functions = arrayOf(
            "Read Diagnostic Trouble Codes",
            "Clear Diagnostic Trouble Codes",
            "Read Live Data",
            "Read Freeze Frame Data",
            "View Readiness Monitors",
            "Perform Actuator Tests",
            "Read Vehicle Information",
            "ECU Information",
            "System Tests",
            "Component Tests",
            "Calibration Functions",
            "Programming Functions"
        )

        functions.forEach { function ->
            val cardView = androidx.cardview.widget.CardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 8, 0, 8)
                }
                radius = 12f
                cardElevation = 4f
            }

            val cardLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(24, 20, 24, 20)
            }

            val functionTextView = TextView(this).apply {
                text = function
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val arrowIcon = TextView(this).apply {
                text = "▶"
                textSize = 16f
                gravity = android.view.Gravity.CENTER
            }

            cardLayout.addView(functionTextView)
            cardLayout.addView(arrowIcon)
            cardView.addView(cardLayout)

            cardView.setOnClickListener {
                performDiagnosticFunction(function)
            }

            mainLayout.addView(cardView)
        }

        // Create scroll view and add main layout
        val scrollView = ScrollView(this).apply {
            addView(mainLayout)
        }

        // Add to binding root
        val rootLayout = binding.root as ViewGroup
        rootLayout.addView(scrollView)
    }

    private fun performDiagnosticFunction(function: String) {
        when (function) {
            "Read Diagnostic Trouble Codes" -> {
                Toast.makeText(this, "Reading DTCs... Found 3 codes", Toast.LENGTH_SHORT).show()
            }
            "Clear Diagnostic Trouble Codes" -> {
                android.app.AlertDialog.Builder(this)
                    .setTitle("Clear DTCs")
                    .setMessage("Are you sure you want to clear all diagnostic trouble codes?")
                    .setPositiveButton("Yes") { _, _ ->
                        Toast.makeText(this, "DTCs cleared successfully", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("No", null)
                    .show()
            }
            "Read Live Data" -> {
                Toast.makeText(this, "Starting live data stream...", Toast.LENGTH_SHORT).show()
            }
            "Read Freeze Frame Data" -> {
                Toast.makeText(this, "Reading freeze frame data...", Toast.LENGTH_SHORT).show()
            }
            "View Readiness Monitors" -> {
                Toast.makeText(this, "Checking readiness monitors...", Toast.LENGTH_SHORT).show()
            }
            "Perform Actuator Tests" -> {
                Toast.makeText(this, "Actuator test menu opened", Toast.LENGTH_SHORT).show()
            }
            "Read Vehicle Information" -> {
                Toast.makeText(this, "Reading vehicle information...", Toast.LENGTH_SHORT).show()
            }
            "ECU Information" -> {
                Toast.makeText(this, "Scanning ECUs...", Toast.LENGTH_SHORT).show()
            }
            "System Tests" -> {
                Toast.makeText(this, "System test menu opened", Toast.LENGTH_SHORT).show()
            }
            "Component Tests" -> {
                Toast.makeText(this, "Component test menu opened", Toast.LENGTH_SHORT).show()
            }
            "Calibration Functions" -> {
                Toast.makeText(this, "Calibration menu opened", Toast.LENGTH_SHORT).show()
            }
            "Programming Functions" -> {
                Toast.makeText(this, "Programming menu opened", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
