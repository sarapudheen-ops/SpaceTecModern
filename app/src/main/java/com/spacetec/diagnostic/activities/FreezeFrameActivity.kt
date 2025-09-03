package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityFreezeFrameBinding
import com.spacetec.diagnostic.models.DTC
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch

class FreezeFrameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFreezeFrameBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var freezeFrameAdapter: FreezeFrameAdapter
    private var dtcList = listOf<DTC>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFreezeFrameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Freeze Frame Data"

        diagnosticService = DiagnosticService.getInstance(this)

        setupUI()
        loadDTCs()
    }

    private fun setupUI() {
        // Setup RecyclerView
        freezeFrameAdapter = FreezeFrameAdapter()
        binding.recyclerViewFreezeFrame.apply {
            adapter = freezeFrameAdapter
            layoutManager = LinearLayoutManager(this@FreezeFrameActivity)
        }

        // Setup DTC spinner
        binding.spinnerDtc.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0 && position <= dtcList.size) {
                    loadFreezeFrameData(dtcList[position - 1])
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.buttonRefresh.setOnClickListener {
            loadDTCs()
        }

        binding.buttonExport.setOnClickListener {
            exportFreezeFrameData()
        }
    }

    private fun loadDTCs() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                dtcList = diagnosticService.readDTCs()

                if (dtcList.isNotEmpty()) {
                    // Update spinner with DTCs
                    val dtcNames = mutableListOf("Select a DTC")
                    dtcNames.addAll(dtcList.map { "${it.code} - ${it.description.take(30)}..." })

                    val adapter = ArrayAdapter(
                        this@FreezeFrameActivity,
                        android.R.layout.simple_spinner_item,
                        dtcNames
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerDtc.adapter = adapter

                    binding.textStatus.text = "Found ${dtcList.size} DTCs with freeze frame data"
                } else {
                    binding.textStatus.text = "No DTCs found"
                    Toast.makeText(this@FreezeFrameActivity, "No DTCs with freeze frame data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@FreezeFrameActivity, "Failed to load DTCs: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun loadFreezeFrameData(dtc: DTC) {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                // Read freeze frame data for the selected DTC
                val freezeFrameData = diagnosticService.readFreezeFrameData(dtc.code)

                if (freezeFrameData.isNotEmpty()) {
                    val items = freezeFrameData.map { (pid, value) ->
                        FreezeFrameItem(
                            pid = pid,
                            name = getParameterName(pid),
                            value = value,
                            unit = getParameterUnit(pid)
                        )
                    }
                    freezeFrameAdapter.submitList(items)

                    // Show DTC info
                    binding.textDtcInfo.text = "DTC: ${dtc.code}\n${dtc.description}\nModule: ${dtc.module}"
                    binding.cardDtcInfo.visibility = View.VISIBLE
                } else {
                    Toast.makeText(this@FreezeFrameActivity, "No freeze frame data for ${dtc.code}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@FreezeFrameActivity,
                    "Failed to load freeze frame data: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun exportFreezeFrameData() {
        val currentDtc = if (binding.spinnerDtc.selectedItemPosition > 0) {
            dtcList.getOrNull(binding.spinnerDtc.selectedItemPosition - 1)
        } else {
            null
        }

        if (currentDtc == null) {
            Toast.makeText(this, "Please select a DTC first", Toast.LENGTH_SHORT).show()
            return
        }

        // In a real app, export to CSV or share
        Toast.makeText(this, "Export feature coming soon", Toast.LENGTH_SHORT).show()
    }

    private fun getParameterName(pid: String): String {
        return when (pid) {
            "02" -> "Fuel System Status"
            "03" -> "Fuel System 1 Status"
            "04" -> "Calculated Engine Load"
            "05" -> "Engine Coolant Temperature"
            "06" -> "Short Term Fuel Trim Bank 1"
            "07" -> "Long Term Fuel Trim Bank 1"
            "08" -> "Short Term Fuel Trim Bank 2"
            "09" -> "Long Term Fuel Trim Bank 2"
            "0A" -> "Fuel Pressure"
            "0B" -> "Intake Manifold Pressure"
            "0C" -> "Engine RPM"
            "0D" -> "Vehicle Speed"
            "0E" -> "Timing Advance"
            "0F" -> "Intake Air Temperature"
            "10" -> "MAF Air Flow Rate"
            "11" -> "Throttle Position"
            "12" -> "Commanded Secondary Air Status"
            "13" -> "Oxygen Sensors Present"
            "14" -> "Bank 1 Sensor 1 Voltage"
            "15" -> "Bank 1 Sensor 2 Voltage"
            else -> "Parameter $pid"
        }
    }

    private fun getParameterUnit(pid: String): String {
        return when (pid) {
            "04", "06", "07", "08", "09", "11" -> "%"
            "05", "0F" -> "°C"
            "0A" -> "kPa"
            "0B" -> "kPa"
            "0C" -> "RPM"
            "0D" -> "km/h"
            "0E" -> "° BTDC"
            "10" -> "g/s"
            "14", "15" -> "V"
            else -> ""
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, FreezeFrameActivity::class.java)
        }
    }

    data class FreezeFrameItem(
        val pid: String,
        val name: String,
        val value: String,
        val unit: String
    )
}
