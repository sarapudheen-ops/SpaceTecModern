package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityLiveDataBinding
import com.spacetec.diagnostic.models.LiveDataItem
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class LiveDataActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLiveDataBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var liveDataAdapter: LiveDataAdapter

    private val standardPIDs = listOf(
        "0C" to "Engine RPM",
        "0D" to "Vehicle Speed",
        "05" to "Coolant Temperature",
        "0F" to "Intake Air Temperature",
        "11" to "Throttle Position",
        "04" to "Engine Load",
        "10" to "MAF Air Flow Rate",
        "0B" to "Intake Manifold Pressure"
    )

    private val advancedPIDs = listOf(
        "1F" to "Run Time Since Engine Start",
        "2F" to "Fuel Tank Level",
        "46" to "Ambient Air Temperature",
        "5C" to "Engine Oil Temperature",
        "0E" to "Timing Advance",
        "42" to "Control Module Voltage",
        "33" to "Barometric Pressure",
        "5E" to "Fuel Flow Rate"
    )

    private var ecuName: String? = null
    private var ecuAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLiveDataBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ecuName = intent.getStringExtra("ecu_name")
        ecuAddress = intent.getStringExtra("ecu_address")

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Live Data"

        diagnosticService = DiagnosticService.getInstance(this)

        setupUI()
        observeLiveData()
    }

    private fun setupUI() {
        // Setup RecyclerView
        liveDataAdapter = LiveDataAdapter()
        binding.recyclerViewLiveData.apply {
            adapter = liveDataAdapter
            layoutManager = LinearLayoutManager(this@LiveDataActivity)
        }

        // Setup PID group spinner
        val groups = listOf("Standard PIDs", "Advanced PIDs", "All PIDs")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, groups)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPidGroup.adapter = spinnerAdapter

        binding.spinnerPidGroup.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updatePIDSelection(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Setup control buttons
        binding.buttonStartStop.setOnClickListener {
            toggleLiveDataStream()
        }

        binding.buttonRecord.setOnClickListener {
            toggleRecording()
        }

        binding.buttonSnapshot.setOnClickListener {
            takeSnapshot()
        }
    }

    private fun observeLiveData() {
        diagnosticService.liveData
            .onEach { dataMap ->
                val items = dataMap.values.toList()
                liveDataAdapter.submitList(items)

                // Update status
                if (items.isNotEmpty()) {
                    binding.textStatus.text = "Streaming: ${items.size} PIDs"
                }
            }
            .launchIn(lifecycleScope)
    }

    private fun updatePIDSelection(groupIndex: Int) {
        val selectedPIDs = when (groupIndex) {
            0 -> standardPIDs.map { it.first }
            1 -> advancedPIDs.map { it.first }
            else -> (standardPIDs + advancedPIDs).map { it.first }
        }

        // Update the selected PIDs for streaming
        if (diagnosticService.isLiveDataStreaming()) {
            lifecycleScope.launch {
                diagnosticService.stopLiveDataStream()
                diagnosticService.startLiveDataStream(selectedPIDs)
            }
        }
    }

    private fun toggleLiveDataStream() {
        lifecycleScope.launch {
            if (diagnosticService.isLiveDataStreaming()) {
                diagnosticService.stopLiveDataStream()
                binding.buttonStartStop.text = "Start"
                binding.textStatus.text = "Stopped"
                binding.progressBar.visibility = View.GONE
            } else {
                binding.progressBar.visibility = View.VISIBLE
                val selectedGroup = binding.spinnerPidGroup.selectedItemPosition
                updatePIDSelection(selectedGroup)
                binding.buttonStartStop.text = "Stop"
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private var isRecording = false
    private val recordedData = mutableListOf<Map<String, LiveDataItem>>()

    private fun toggleRecording() {
        isRecording = !isRecording
        if (isRecording) {
            recordedData.clear()
            binding.buttonRecord.text = "Stop Recording"
            // Start collecting data
            diagnosticService.liveData
                .onEach { dataMap ->
                    if (isRecording) {
                        recordedData.add(dataMap)
                    }
                }
                .launchIn(lifecycleScope)
        } else {
            binding.buttonRecord.text = "Record"
            // Save recorded data
            saveRecordedData()
        }
    }

    private fun takeSnapshot() {
        val currentData = diagnosticService.liveData.value
        if (currentData.isNotEmpty()) {
            // In a real app, save this to file or database
            binding.textStatus.text = "Snapshot saved: ${currentData.size} PIDs"
        }
    }

    private fun saveRecordedData() {
        // In a real app, save to CSV or database
        binding.textStatus.text = "Saved ${recordedData.size} data points"
    }

    override fun onDestroy() {
        super.onDestroy()
        diagnosticService.stopLiveDataStream()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, LiveDataActivity::class.java)
        }
    }
}
