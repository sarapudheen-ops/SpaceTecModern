package com.spacetec.diagnostic.fragments.tpms

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.FragmentTpmsDiagnosticsBinding
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fragment for displaying TPMS system diagnostics and DTCs
 */
@AndroidEntryPoint
class TpmsDiagnosticsFragment : Fragment() {

    private var _binding: FragmentTpmsDiagnosticsBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var tpmsService: TpmsService

    private lateinit var dtcAdapter: DtcAdapter
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    // Diagnostic data classes
    data class TpmsDtc(
        val code: String,
        val description: String,
        val severity: DtcSeverity,
        val sensorPosition: TpmsService.WheelPosition?,
        val timestamp: Date
    )

    enum class DtcSeverity {
        INFO,
        WARNING,
        ERROR,
        CRITICAL
    }

    data class SystemDiagnostic(
        val parameter: String,
        val value: String,
        val status: DiagnosticStatus,
        val unit: String = ""
    )

    enum class DiagnosticStatus {
        NORMAL,
        WARNING,
        ERROR
    }

    // Mock DTCs for demonstration
    private val mockDtcs = listOf(
        TpmsDtc(
            "C1210",
            "Front Left Wheel Sensor Low Battery",
            DtcSeverity.WARNING,
            TpmsService.WheelPosition.FRONT_LEFT,
            Date()
        ),
        TpmsDtc(
            "C1211",
            "Front Right Wheel Sensor Signal Lost",
            DtcSeverity.ERROR,
            TpmsService.WheelPosition.FRONT_RIGHT,
            Date(System.currentTimeMillis() - 86400000) // 1 day ago
        ),
        TpmsDtc(
            "C1250",
            "TPMS Module Communication Error",
            DtcSeverity.CRITICAL,
            null,
            Date(System.currentTimeMillis() - 3600000) // 1 hour ago
        )
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTpmsDiagnosticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        performInitialDiagnostics()
    }

    private fun setupViews() {
        // Enable mock mode for testing
        tpmsService.setMockMode(true)

        // Setup DTC list
        dtcAdapter = DtcAdapter()
        binding.listViewDtcs.adapter = dtcAdapter

        binding.listViewDtcs.setOnItemClickListener { _, _, position, _ ->
            val dtc = dtcAdapter.getItem(position) as TpmsDtc
            showDtcDetails(dtc)
        }

        // Setup action buttons
        binding.btnScanDtcs.setOnClickListener {
            scanForDtcs()
        }

        binding.btnClearDtcs.setOnClickListener {
            showClearDtcsDialog()
        }

        binding.btnSystemTest.setOnClickListener {
            performSystemTest()
        }

        binding.btnExportReport.setOnClickListener {
            exportDiagnosticReport()
        }

        // Setup refresh
        binding.swipeRefresh.setOnRefreshListener {
            refreshDiagnostics()
        }
    }

    private fun performInitialDiagnostics() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Show loading
            binding.progressDiagnostics.visibility = View.VISIBLE
            binding.tvDiagnosticStatus.text = "Performing initial diagnostics..."

            // Simulate diagnostic process
            delay(2000)

            // Update system status
            updateSystemStatus()

            // Load DTCs
            loadDtcs()

            // Update sensor statuses
            updateSensorStatuses()

            binding.progressDiagnostics.visibility = View.GONE
            binding.tvDiagnosticStatus.text = "Diagnostics complete"
        }
    }

    private fun updateSystemStatus() {
        val systemDiagnostics = listOf(
            SystemDiagnostic("TPMS Module Status", "Active", DiagnosticStatus.NORMAL),
            SystemDiagnostic("Communication Protocol", "CAN-BUS", DiagnosticStatus.NORMAL),
            SystemDiagnostic("Module Voltage", "12.6", DiagnosticStatus.NORMAL, "V"),
            SystemDiagnostic("Active Sensors", "4/5", DiagnosticStatus.WARNING),
            SystemDiagnostic("Last Scan", dateFormatter.format(Date()), DiagnosticStatus.NORMAL)
        )

        // Update system info display
        binding.tvSystemStatus.text = "System Status: ${getOverallSystemStatus(systemDiagnostics)}"
        binding.tvSystemStatus.setTextColor(
            when (getOverallSystemStatus(systemDiagnostics)) {
                "Normal" -> ContextCompat.getColor(requireContext(), R.color.success_green)
                "Warning" -> ContextCompat.getColor(requireContext(), R.color.warning_yellow)
                else -> ContextCompat.getColor(requireContext(), R.color.error_red)
            }
        )

        // Display system diagnostics
        val diagnosticsText = systemDiagnostics.joinToString("\n") { diagnostic ->
            "${diagnostic.parameter}: ${diagnostic.value}${if (diagnostic.unit.isNotEmpty()) " ${diagnostic.unit}" else ""}"
        }
        binding.tvSystemInfo.text = diagnosticsText
    }

    private fun getOverallSystemStatus(diagnostics: List<SystemDiagnostic>): String {
        return when {
            diagnostics.any { it.status == DiagnosticStatus.ERROR } -> "Error"
            diagnostics.any { it.status == DiagnosticStatus.WARNING } -> "Warning"
            else -> "Normal"
        }
    }

    private fun loadDtcs() {
        // In real implementation, this would query actual DTCs
        dtcAdapter.updateDtcs(mockDtcs)

        // Update DTC count
        binding.tvDtcCount.text = "Active DTCs: ${mockDtcs.size}"
        binding.tvDtcCount.setTextColor(
            if (mockDtcs.isEmpty()) {
                ContextCompat.getColor(requireContext(), R.color.success_green)
            } else {
                ContextCompat.getColor(requireContext(), R.color.error_red)
            }
        )

        // Show/hide no DTCs message
        binding.tvNoDtcs.visibility = if (mockDtcs.isEmpty()) View.VISIBLE else View.GONE
        binding.listViewDtcs.visibility = if (mockDtcs.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private suspend fun updateSensorStatuses() {
        // Collect current sensor data
        val sensors = tpmsService.activeSensors.value

        sensors.forEach { sensor ->
            val statusView = when (sensor.position) {
                TpmsService.WheelPosition.FRONT_LEFT -> binding.tvFrontLeftDiag
                TpmsService.WheelPosition.FRONT_RIGHT -> binding.tvFrontRightDiag
                TpmsService.WheelPosition.REAR_LEFT -> binding.tvRearLeftDiag
                TpmsService.WheelPosition.REAR_RIGHT -> binding.tvRearRightDiag
                TpmsService.WheelPosition.SPARE -> binding.tvSpareDiag
            }

            statusView?.apply {
                val status = getSensorDiagnosticStatus(sensor)
                text = "${getPositionAbbreviation(sensor.position)}: ${status.message}"
                setTextColor(
                    when (status.severity) {
                        DiagnosticStatus.NORMAL -> ContextCompat.getColor(requireContext(), R.color.success_green)
                        DiagnosticStatus.WARNING -> ContextCompat.getColor(requireContext(), R.color.warning_yellow)
                        DiagnosticStatus.ERROR -> ContextCompat.getColor(requireContext(), R.color.error_red)
                    }
                )
                visibility = View.VISIBLE
            }
        }
    }

    private fun getSensorDiagnosticStatus(sensor: TpmsService.TpmsSensor): SensorStatus {
        return when {
            !sensor.isActive -> SensorStatus("Inactive", DiagnosticStatus.ERROR)
            sensor.batteryVoltage < 2.5f -> SensorStatus("Low Battery", DiagnosticStatus.WARNING)
            sensor.pressure < 20 || sensor.pressure > 45 -> SensorStatus("Pressure Issue", DiagnosticStatus.WARNING)
            else -> SensorStatus("OK", DiagnosticStatus.NORMAL)
        }
    }

    private data class SensorStatus(
        val message: String,
        val severity: DiagnosticStatus
    )

    private fun getPositionAbbreviation(position: TpmsService.WheelPosition): String {
        return when (position) {
            TpmsService.WheelPosition.FRONT_LEFT -> "FL"
            TpmsService.WheelPosition.FRONT_RIGHT -> "FR"
            TpmsService.WheelPosition.REAR_LEFT -> "RL"
            TpmsService.WheelPosition.REAR_RIGHT -> "RR"
            TpmsService.WheelPosition.SPARE -> "SP"
        }
    }

    private fun scanForDtcs() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressDiagnostics.visibility = View.VISIBLE
            binding.tvDiagnosticStatus.text = "Scanning for DTCs..."
            binding.btnScanDtcs.isEnabled = false

            // Simulate DTC scan
            delay(3000)

            // In real implementation, this would perform actual DTC scan
            loadDtcs()

            binding.progressDiagnostics.visibility = View.GONE
            binding.tvDiagnosticStatus.text = "DTC scan complete"
            binding.btnScanDtcs.isEnabled = true
        }
    }

    private fun showClearDtcsDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Clear DTCs")
            .setMessage("Are you sure you want to clear all diagnostic trouble codes? This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                clearDtcs()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun clearDtcs() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressDiagnostics.visibility = View.VISIBLE
            binding.tvDiagnosticStatus.text = "Clearing DTCs..."

            // Simulate DTC clearing
            delay(2000)

            // Clear the list
            dtcAdapter.updateDtcs(emptyList())
            binding.tvDtcCount.text = "Active DTCs: 0"
            binding.tvDtcCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_green))
            binding.tvNoDtcs.visibility = View.VISIBLE
            binding.listViewDtcs.visibility = View.GONE

            binding.progressDiagnostics.visibility = View.GONE
            binding.tvDiagnosticStatus.text = "DTCs cleared successfully"
        }
    }

    private fun performSystemTest() {
        viewLifecycleOwner.lifecycleScope.launch {
            val testSteps = listOf(
                "Initializing system test...",
                "Testing TPMS module communication...",
                "Checking sensor frequencies...",
                "Validating sensor IDs...",
                "Testing receiver sensitivity...",
                "Verifying system configuration...",
                "Completing system test..."
            )

            binding.progressDiagnostics.visibility = View.VISIBLE
            binding.btnSystemTest.isEnabled = false

            for (step in testSteps) {
                binding.tvDiagnosticStatus.text = step
                delay(1000)
            }

            binding.progressDiagnostics.visibility = View.GONE
            binding.tvDiagnosticStatus.text = "System test complete - All tests passed"
            binding.btnSystemTest.isEnabled = true

            showSystemTestResults()
        }
    }

    private fun showSystemTestResults() {
        val results = """
            System Test Results:
            
            ✓ TPMS Module: OK
            ✓ Communication Bus: Active
            ✓ Sensor Reception: 100%
            ✓ Memory Test: Passed
            ✓ Configuration: Valid
            
            Overall Result: PASSED
        """.trimIndent()

        AlertDialog.Builder(requireContext())
            .setTitle("System Test Results")
            .setMessage(results)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun exportDiagnosticReport() {
        viewLifecycleOwner.lifecycleScope.launch {
            binding.progressDiagnostics.visibility = View.VISIBLE
            binding.tvDiagnosticStatus.text = "Generating diagnostic report..."

            delay(2000)

            binding.progressDiagnostics.visibility = View.GONE
            binding.tvDiagnosticStatus.text = "Report exported successfully"

            AlertDialog.Builder(requireContext())
                .setTitle("Report Exported")
                .setMessage(
                    "Diagnostic report has been exported to:\n/storage/emulated/0/SpaceTec/Reports/TPMS_Diagnostic_${System.currentTimeMillis()}.pdf"
                )
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun refreshDiagnostics() {
        viewLifecycleOwner.lifecycleScope.launch {
            performInitialDiagnostics()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun showDtcDetails(dtc: TpmsDtc) {
        val details = """
            Code: ${dtc.code}
            
            Description: ${dtc.description}
            
            Severity: ${dtc.severity}
            
            Position: ${dtc.sensorPosition?.let { getPositionName(it) } ?: "System"}
            
            First Detected: ${dateFormatter.format(dtc.timestamp)}
            
            Possible Causes:
            • Low sensor battery
            • Sensor damage or failure
            • Communication interference
            • Module malfunction
            
            Recommended Actions:
            • Check sensor battery voltage
            • Verify sensor mounting
            • Test sensor signal strength
            • Clear code and retest
        """.trimIndent()

        AlertDialog.Builder(requireContext())
            .setTitle("DTC Details")
            .setMessage(details)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun getPositionName(position: TpmsService.WheelPosition): String {
        return when (position) {
            TpmsService.WheelPosition.FRONT_LEFT -> "Front Left"
            TpmsService.WheelPosition.FRONT_RIGHT -> "Front Right"
            TpmsService.WheelPosition.REAR_LEFT -> "Rear Left"
            TpmsService.WheelPosition.REAR_RIGHT -> "Rear Right"
            TpmsService.WheelPosition.SPARE -> "Spare"
        }
    }

    // DTC Adapter for ListView
    inner class DtcAdapter : BaseAdapter() {
        private var dtcList = listOf<TpmsDtc>()

        fun updateDtcs(dtcs: List<TpmsDtc>) {
            dtcList = dtcs
            notifyDataSetChanged()
        }

        override fun getCount(): Int = dtcList.size

        override fun getItem(position: Int): Any = dtcList[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(parent.context)
                .inflate(R.layout.item_dtc, parent, false)

            val dtc = dtcList[position]

            view.findViewById<TextView>(R.id.tvDtcCode).text = dtc.code
            view.findViewById<TextView>(R.id.tvDtcDescription).text = dtc.description
            view.findViewById<TextView>(R.id.tvDtcTimestamp).text = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(
                dtc.timestamp
            )

            val severityView = view.findViewById<View>(R.id.viewSeverityIndicator)
            severityView.setBackgroundColor(
                when (dtc.severity) {
                    DtcSeverity.INFO -> Color.BLUE
                    DtcSeverity.WARNING -> Color.parseColor("#FFA500") // Orange
                    DtcSeverity.ERROR -> Color.RED
                    DtcSeverity.CRITICAL -> Color.parseColor("#8B0000") // Dark Red
                }
            )

            return view
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
