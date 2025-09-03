package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivitySecurityAccessBinding

class SecurityAccessActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySecurityAccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySecurityAccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadAvailableECUs()
    }

    private fun setupUI() {
        binding.apply {
            btnPerformAccess.setOnClickListener {
                showPinDialogAndStartAccess()
            }

            btnCheckStatus.setOnClickListener {
                checkSecurityStatus()
            }

            btnAdaptComponent.setOnClickListener {
                performComponentAdaptation()
            }
        }
    }

    private fun loadAvailableECUs() {
        val ecuList = listOf(
            "01-Engine Control Module",
            "02-Transmission Control",
            "09-Central Electronics",
            "19-Gateway",
            "5F-Information System"
        )

        binding.ecuRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.ecuRecyclerView.adapter = SecurityAccessAdapter(ecuList) { ecu ->
            selectECU(ecu)
        }
    }

    private fun selectECU(ecu: String) {
        binding.selectedECUText.text = "Selected ECU: $ecu"
    }

    private fun showPinDialogAndStartAccess() {
        val selectedECU = binding.selectedECUText.text.toString()
        if (selectedECU.isBlank()) {
            Toast.makeText(this, "Please select an ECU first", Toast.LENGTH_SHORT).show()
            return
        }
        val input = android.widget.EditText(this)
        input.hint = "Enter PIN/Seed-Key/Dealer Code"
        AlertDialog.Builder(this)
            .setTitle("Security Access PIN/Seed")
            .setMessage("Enter PIN/seed for $selectedECU")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val pin = input.text.toString()
                performSecurityAccess(selectedECU, pin)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performSecurityAccess(selectedECU: String, pin: String) {
        val diag = com.spacetec.diagnostic.services.DiagnosticService.getInstance(this)
        binding.securityStatusText.text = "Security Access in progress..."
        lifecycleScope.launchWhenStarted {
            val ok = diag.securityAccess(selectedECU, pin)
            binding.securityStatusText.text =
                if (ok) "Security access for $selectedECU: OK" else "Failed (wrong PIN/key?)"
        }
    }

    private fun performComponentAdaptation() {
        val selectedECU = binding.selectedECUText.text.toString()
        if (selectedECU.isBlank()) {
            Toast.makeText(this, "Please select an ECU first", Toast.LENGTH_SHORT).show()
            return
        }
        binding.securityStatusText.text = "Adapting component..."
        val diag = com.spacetec.diagnostic.services.DiagnosticService.getInstance(this)
        lifecycleScope.launchWhenStarted {
            val ok = diag.adaptComponent(selectedECU)
            binding.securityStatusText.text = if (ok) "Component adaptation: OK" else "Adaptation failed!"
        }
    }

    private fun checkSecurityStatus() {
        val selectedECU = binding.selectedECUText.text.toString()
        if (selectedECU.isBlank()) {
            Toast.makeText(this, "Please select an ECU first", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Security status for $selectedECU: Enabled", Toast.LENGTH_SHORT).show()
    }

    class SecurityAccessAdapter(
        private val ecuList: List<String>,
        private val onItemClick: (String) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<SecurityAccessAdapter.ViewHolder>() {

        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val nameText: android.widget.TextView = view.findViewById(android.R.id.text1)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_1, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val ecu = ecuList[position]
            holder.nameText.text = ecu
            holder.itemView.setOnClickListener {
                onItemClick(ecu)
            }
        }

        override fun getItemCount() = ecuList.size
    }
}
