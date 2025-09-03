package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11LiveDataBinding
import com.spacetec.diagnostic.obd11.adapters.LiveDataAdapter
import com.spacetec.diagnostic.obd11.models.LiveDataItem
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11LiveDataActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11LiveDataBinding
    private lateinit var liveDataAdapter: LiveDataAdapter
    private val liveDataItems = mutableListOf<LiveDataItem>()
    private lateinit var vciManager: VCIManager

    private var isMonitoring: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11LiveDataBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupViews()

        vciManager = VCIManager.getInstance(this)
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Live Data Monitoring"
        }
    }

    private fun setupRecyclerView() {
        liveDataAdapter = LiveDataAdapter(liveDataItems)

        binding.rvLiveData.apply {
            layoutManager = LinearLayoutManager(this@OBD11LiveDataActivity)
            adapter = liveDataAdapter
        }
    }

    private fun setupViews() {
        binding.btnStartMonitoring.setOnClickListener {
            toggleMonitoring()
        }
    }

    private fun toggleMonitoring() {
        if (isMonitoring) {
            stopMonitoring()
        } else {
            startMonitoring()
        }
    }

    private fun startMonitoring() {
        // Check connection status
        if (!vciManager.isConnected()) {
            showError("Please connect to vehicle first")
            return
        }

        isMonitoring = true
        binding.btnStartMonitoring.text = "Stop Monitoring"
        showProgress(true)

        lifecycleScope.launch {
            try {
                monitorLiveData()
            } catch (e: Exception) {
                showError("Monitoring error: ${e.message}")
                Timber.e(e, "Monitoring error")
                stopMonitoring()
            }
        }
    }

    private fun stopMonitoring() {
        isMonitoring = false
        binding.btnStartMonitoring.text = "Start Monitoring"
        showProgress(false)
        // Clear items
        liveDataItems.clear()
        liveDataAdapter.notifyDataSetChanged()
    }

    private suspend fun monitorLiveData() {
        // Initialize live data items if needed
        if (liveDataItems.isEmpty()) {
            initializeLiveDataItems()
        }
        
        while (isMonitoring) {
            try {
                val updatedData = queryLiveData()
                withContext(Dispatchers.Main) {
                    updateLiveDataItems(updatedData)
                }
                delay(250) // Update 4 times per second for smoother display
            } catch (e: Exception) {
                Timber.e(e, "Error updating live data")
            }
        }
    }

    private fun initializeLiveDataItems() {
        liveDataItems.clear()
        liveDataItems.addAll(
            listOf(
                LiveDataItem(
                    pid = "010C",
                    name = "Engine RPM",
                    value = "0",
                    unit = "RPM",
                    min = 0f,
                    max = 8000f
                ),
                LiveDataItem(
                    pid = "0111",
                    name = "Throttle Position",
                    value = "0",
                    unit = "%",
                    min = 0f,
                    max = 100f
                ),
                LiveDataItem(
                    pid = "010D",
                    name = "Vehicle Speed",
                    value = "0",
                    unit = "km/h",
                    min = 0f,
                    max = 300f
                ),
                LiveDataItem(
                    pid = "0105",
                    name = "Coolant Temperature",
                    value = "0",
                    unit = "°C",
                    min = -40f,
                    max = 215f
                ),
                LiveDataItem(
                    pid = "010F",
                    name = "Intake Air Temperature",
                    value = "0",
                    unit = "°C",
                    min = -40f,
                    max = 215f
                ),
                LiveDataItem(
                    pid = "0133",
                    name = "Barometric Pressure",
                    value = "0",
                    unit = "kPa",
                    min = 0f,
                    max = 255f
                ),
                LiveDataItem(
                    pid = "011F",
                    name = "Engine Run Time",
                    value = "0",
                    unit = "seconds",
                    min = 0f,
                    max = 65535f
                ),
                LiveDataItem(
                    pid = "0110",
                    name = "MAF Air Flow Rate",
                    value = "0",
                    unit = "g/s",
                    min = 0f,
                    max = 655.35f
                ),
                LiveDataItem(
                    pid = "014D",
                    name = "Time with MIL on",
                    value = "0",
                    unit = "minutes",
                    min = 0f,
                    max = 65535f
                ),
                LiveDataItem(
                    pid = "012F",
                    name = "Fuel Tank Level",
                    value = "0",
                    unit = "%",
                    min = 0f,
                    max = 100f
                )
            )
        )
        liveDataAdapter.notifyDataSetChanged()
    }

    private suspend fun queryLiveData(): List<LiveDataItem> = withContext(Dispatchers.IO) {
        val updatedItems = mutableListOf<LiveDataItem>()
        
        for (item in liveDataItems) {
            try {
                val value = readPIDValue(item.pid)
                updatedItems.add(item.copy(value = value))
            } catch (e: Exception) {
                // Keep previous value on error
                updatedItems.add(item)
            }
        }
        
        updatedItems
    }
    
    private suspend fun readPIDValue(pid: String): String {
        // Convert PID to bytes
        val mode = pid.substring(0, 2).toInt(16).toByte()
        val pidByte = pid.substring(2, 4).toInt(16).toByte()
        
        val request = byteArrayOf(mode, pidByte)
        val response = vciManager.sendRequest(request)
        
        // Parse response based on PID
        return parsePIDResponse(pid, response)
    }
    
    private fun parsePIDResponse(pid: String, response: ByteArray): String {
        if (response.size < 3) return "N/A"
        
        // Skip header bytes and get data
        val data = response.drop(2)
        
        return when (pid) {
            "010C" -> { // Engine RPM
                if (data.size >= 2) {
                    val rpm = ((data[0].toInt() and 0xFF) * 256 + (data[1].toInt() and 0xFF)) / 4
                    rpm.toString()
                } else "N/A"
            }
            "0111" -> { // Throttle position
                if (data.isNotEmpty()) {
                    val throttle = (data[0].toInt() and 0xFF) * 100 / 255
                    throttle.toString()
                } else "N/A"
            }
            "010D" -> { // Vehicle speed
                if (data.isNotEmpty()) {
                    (data[0].toInt() and 0xFF).toString()
                } else "N/A"
            }
            "0105" -> { // Coolant temperature
                if (data.isNotEmpty()) {
                    val temp = (data[0].toInt() and 0xFF) - 40
                    temp.toString()
                } else "N/A"
            }
            "010F" -> { // Intake temperature
                if (data.isNotEmpty()) {
                    val temp = (data[0].toInt() and 0xFF) - 40
                    temp.toString()
                } else "N/A"
            }
            "012F" -> { // Fuel level
                if (data.isNotEmpty()) {
                    val level = (data[0].toInt() and 0xFF) * 100 / 255
                    level.toString()
                } else "N/A"
            }
            else -> "N/A"
        }
    }

    private fun updateLiveDataItems(newData: List<LiveDataItem>) {
        // Update existing items to maintain selection state
        for (i in liveDataItems.indices) {
            if (i < newData.size) {
                liveDataItems[i] = liveDataItems[i].copy(value = newData[i].value)
            }
        }
        liveDataAdapter.notifyDataSetChanged()
    }

    private fun showProgress(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
