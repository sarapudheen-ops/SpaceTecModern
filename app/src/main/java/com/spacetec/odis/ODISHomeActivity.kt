package com.spacetec.odis

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityOdisHomeBinding
import kotlinx.coroutines.launch

class ODISHomeActivity : AppCompatActivity() {
    private var currentVIN: String? = null
    private var vinDetails: Map<String, String>? = null
    private lateinit var binding: ActivityOdisHomeBinding

    data class ODISMenu(val title: String, val target: String)
    val mainMenu = listOf(
        ODISMenu("Test Plans", "TestPlan"),
        ODISMenu("Component Protection", "ComponentProtection"),
        ODISMenu("Car Brands", "CarBrands"),
        ODISMenu("ECU/Control Units", "ControlUnits"),
        ODISMenu("Diagnostic Functions", "DiagnosticFunctions"),
        ODISMenu("Workshop Docs", "WorkshopDocs")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOdisHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.readVinBtn.setOnClickListener { onReadVin() }
        setupMenu()
        renderVin()
    }

    private fun setupMenu() {
        binding.odisMenuRecycler.layoutManager = LinearLayoutManager(this)
        binding.odisMenuRecycler.adapter = object :
            androidx.recyclerview.widget.RecyclerView.Adapter<MenuVH>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): MenuVH {
                val tv = android.widget.TextView(parent.context)
                tv.textSize = 20f
                tv.setPadding(24, 16, 24, 16)
                return MenuVH(tv)
            }
            override fun getItemCount() = mainMenu.size
            override fun onBindViewHolder(holder: MenuVH, position: Int) {
                val item = mainMenu[position]
                (holder.itemView as android.widget.TextView).text = item.title
                holder.itemView.setOnClickListener {
                    when (item.target) {
                        "TestPlan" -> startActivity(
                            Intent(
                                this@ODISHomeActivity,
                                com.spacetec.diagnostic.activities.TestPlanActivity::class.java
                            )
                        )
                        "ComponentProtection" -> startActivity(
                            Intent(
                                this@ODISHomeActivity,
                                com.spacetec.diagnostic.activities.SecurityAccessActivity::class.java
                            )
                        )
                        "CarBrands" -> startActivity(
                            Intent(this@ODISHomeActivity, com.spacetec.odis.BrandPickerActivity::class.java)
                        )
                        "ControlUnits" -> startActivity(
                            Intent(
                                this@ODISHomeActivity,
                                com.spacetec.diagnostic.activities.ControlUnitsActivity::class.java
                            )
                        )
                        "DiagnosticFunctions" -> startActivity(
                            Intent(
                                this@ODISHomeActivity,
                                com.spacetec.diagnostic.activities.DiagnosticFunctionsActivity::class.java
                            )
                        )
                        "WorkshopDocs" -> showWorkshopDocs()
                    }
                }
            }
        }
    }

    class MenuVH(itemView: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView)

    private fun onReadVin() {
        binding.vinDetails.text = "Reading VIN..."
        val diag = com.spacetec.diagnostic.services.DiagnosticService.getInstance(this)
        lifecycleScope.launch {
            val vin = diag.readVIN()
            currentVIN = vin
            if (vin != null) {
                vinDetails = diag.decodeVIN(vin)
            } else {
                showManualVinInput()
            }
            renderVin()
        }
    }

    private fun renderVin() {
        binding.vinValue.text = currentVIN ?: "Not read yet"
        val details = vinDetails?.entries?.joinToString("\n") { "${it.key}: ${it.value}" } ?: ""
        binding.vinDetails.text = details
    }

    private fun showManualVinInput() {
        val input = android.widget.EditText(this)
        input.hint = "Enter 17-char VIN"
        input.maxLines = 1
        android.app.AlertDialog.Builder(this)
            .setTitle("Manual VIN Entry")
            .setMessage("No VIN read. Enter VIN manually:")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val vin = input.text.toString().trim()
                if (vin.length == 17) {
                    currentVIN = vin
                    vinDetails = com.spacetec.diagnostic.services.DiagnosticService.getInstance(this).decodeVIN(vin)
                    renderVin()
                } else {
                    binding.vinDetails.text = "Invalid VIN length. Must be 17 chars."
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showWorkshopDocs() {
        val docCategories = arrayOf(
            "Wiring Diagrams",
            "Service Procedures",
            "Technical Bulletins",
            "Repair Manuals",
            "Parts Catalogs",
            "Troubleshooting Guides",
            "Maintenance Schedules",
            "Safety Procedures",
            "Diagnostic Trees",
            "Component Specifications"
        )

        android.app.AlertDialog.Builder(this)
            .setTitle("Workshop Documentation")
            .setItems(docCategories) { _, which ->
                val selectedCategory = docCategories[which]
                showDocumentList(selectedCategory)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDocumentList(category: String) {
        val documents = when (category) {
            "Wiring Diagrams" -> arrayOf(
                "Engine Wiring Diagram",
                "Body Control Module Wiring",
                "Transmission Wiring Diagram",
                "HVAC System Wiring",
                "Audio System Wiring"
            )
            "Service Procedures" -> arrayOf(
                "Oil Change Procedure",
                "Brake Pad Replacement",
                "Timing Belt Replacement",
                "Coolant System Flush",
                "Transmission Service"
            )
            "Technical Bulletins" -> arrayOf(
                "TSB-001: Engine Noise Issue",
                "TSB-002: Transmission Shift Quality",
                "TSB-003: HVAC Performance",
                "TSB-004: Electrical System Update",
                "TSB-005: Software Update Required"
            )
            else -> arrayOf(
                "Document 1",
                "Document 2",
                "Document 3",
                "Document 4",
                "Document 5"
            )
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("$category Documents")
            .setItems(documents) { _, which ->
                val selectedDocument = documents[which]
                android.widget.Toast.makeText(this, "Opening: $selectedDocument", android.widget.Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Back", null)
            .show()
    }
}
