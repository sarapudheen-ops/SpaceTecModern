package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.adapters.VehicleInfoAdapter
import com.spacetec.diagnostic.databinding.ActivityVehicleInfoBinding
import com.spacetec.diagnostic.reports.models.VehicleInfo
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch
import timber.log.Timber

class VehicleInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVehicleInfoBinding
    private lateinit var adapter: VehicleInfoAdapter
    private lateinit var diagnosticService: DiagnosticService

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, VehicleInfoActivity::class.java)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVehicleInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        initializeService()
        loadVehicleInfo()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Vehicle Information"
        }
    }

    private fun setupRecyclerView() {
        adapter = VehicleInfoAdapter()
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@VehicleInfoActivity)
            adapter = this@VehicleInfoActivity.adapter
        }
    }

    private fun initializeService() {
        diagnosticService = DiagnosticService.getInstance(this)
    }

    private fun loadVehicleInfo() {
        // Show loading state
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                // Query vehicle info from ECU
                val vehicleInfo = diagnosticService.getVehicleInfo()

                if (vehicleInfo != null) {
                    displayVehicleInfo(vehicleInfo)
                } else {
                    Toast.makeText(this@VehicleInfoActivity, "Vehicle info not available", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load vehicle info")
                Toast.makeText(
                    this@VehicleInfoActivity,
                    "Failed to load vehicle info: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun displayVehicleInfo(vehicleInfo: VehicleInfo) {
        val infoItems = listOf(
            VehicleInfoItem("VIN", vehicleInfo.vin),
            VehicleInfoItem("Make", vehicleInfo.make),
            VehicleInfoItem("Model", vehicleInfo.model),
            VehicleInfoItem("Year", vehicleInfo.year.toString()),
            VehicleInfoItem("Engine", vehicleInfo.engine),
            VehicleInfoItem("Transmission", vehicleInfo.transmission ?: "N/A"),
            VehicleInfoItem("Mileage", "${vehicleInfo.mileage ?: 0} km"),
            VehicleInfoItem("License Number", vehicleInfo.licenseNumber ?: "N/A")
        ).filter { it.value.isNotEmpty() && it.value != "N/A" }

        adapter.submitList(infoItems)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}

data class VehicleInfoItem(
    val label: String,
    val value: String
)
