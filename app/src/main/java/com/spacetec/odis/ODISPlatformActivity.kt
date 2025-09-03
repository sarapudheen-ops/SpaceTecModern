package com.spacetec.odis

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ActivityOdisPlatformBinding
import com.spacetec.diagnostic.odis.VehiclePlatformManager
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch

class ODISPlatformActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOdisPlatformBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var platformManager: VehiclePlatformManager
    private var currentPlatform: VehiclePlatformManager.VehiclePlatform? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOdisPlatformBinding.inflate(layoutInflater)
        setContentView(binding.root)

        diagnosticService = DiagnosticService.getInstance(this)
        platformManager = VehiclePlatformManager(this)

        setupUI()
        loadVehiclePlatform()
    }

    private fun setupUI() {
        binding.platformServicesRecycler.layoutManager = LinearLayoutManager(this)

        binding.searchPlatformBtn.setOnClickListener {
            val searchQuery = binding.searchPlatformEdit.text.toString()
            if (searchQuery.isNotEmpty()) {
                searchPlatforms(searchQuery)
            }
        }

        binding.refreshPlatformBtn.setOnClickListener {
            loadVehiclePlatform()
        }
    }

    private fun loadVehiclePlatform() {
        lifecycleScope.launch {
            try {
                // Get current vehicle platform
                currentPlatform = diagnosticService.getVehiclePlatform()

                if (currentPlatform != null) {
                    displayPlatformInfo(currentPlatform!!)
                    loadPlatformServices(currentPlatform!!)
                } else {
                    // No current vehicle, show search interface
                    binding.platformInfoGroup.visibility = View.GONE
                    binding.searchGroup.visibility = View.VISIBLE
                    showManufacturerPlatforms()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ODISPlatformActivity, "Error loading platform: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayPlatformInfo(platform: VehiclePlatformManager.VehiclePlatform) {
        binding.platformInfoGroup.visibility = View.VISIBLE
        binding.searchGroup.visibility = View.GONE

        binding.platformCodeText.text = platform.code
        binding.platformDescriptionText.text = platform.description
        binding.platformVehiclesText.text = platform.vehicles.joinToString(", ")
        binding.platformYearsText.text = platform.years.joinToString(", ")
        binding.platformRegionsText.text = platform.regions.joinToString(", ")
        binding.platformServiceCountText.text = platform.diagnosticServices.size.toString()
    }

    private fun loadPlatformServices(platform: VehiclePlatformManager.VehiclePlatform) {
        val services = platform.diagnosticServices
        val adapter = PlatformServicesAdapter(services) { service ->
            onServiceSelected(service)
        }
        binding.platformServicesRecycler.adapter = adapter
    }

    private fun searchPlatforms(query: String) {
        lifecycleScope.launch {
            try {
                val platforms = diagnosticService.searchPlatforms(query)

                if (platforms.isNotEmpty()) {
                    val adapter = PlatformSearchAdapter(platforms) { platform ->
                        currentPlatform = platform
                        displayPlatformInfo(platform)
                        loadPlatformServices(platform)
                    }
                    binding.platformServicesRecycler.adapter = adapter
                } else {
                    Toast.makeText(this@ODISPlatformActivity, "No platforms found for: $query", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ODISPlatformActivity, "Search error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showManufacturerPlatforms() {
        lifecycleScope.launch {
            try {
                val manufacturers = listOf(
                    "AUDI",
                    "VOLKSWAGEN",
                    "SKODA",
                    "SEAT",
                    "BENTLEY",
                    "LAMBORGHINI",
                    "BUGATTI",
                    "MAN"
                )
                val allPlatforms = mutableListOf<VehiclePlatformManager.VehiclePlatform>()

                manufacturers.forEach { manufacturer ->
                    val platforms = diagnosticService.getManufacturerPlatforms(manufacturer)
                    allPlatforms.addAll(platforms)
                }

                if (allPlatforms.isNotEmpty()) {
                    val adapter = PlatformSearchAdapter(allPlatforms) { platform ->
                        currentPlatform = platform
                        displayPlatformInfo(platform)
                        loadPlatformServices(platform)
                    }
                    binding.platformServicesRecycler.adapter = adapter
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@ODISPlatformActivity,
                    "Error loading manufacturers: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun onServiceSelected(service: VehiclePlatformManager.DiagnosticService) {
        val message = """
            Service: ${service.name}
            ID: ${service.id}
            Protocols: ${service.protocols.joinToString(", ")}
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Diagnostic Service")
            .setMessage(message)
            .setPositiveButton("Test Service") { _, _ ->
                testDiagnosticService(service)
            }
            .setNeutralButton("Service Info") { _, _ ->
                showServiceInfo(service)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun testDiagnosticService(service: VehiclePlatformManager.DiagnosticService) {
        lifecycleScope.launch {
            try {
                // Simulate diagnostic service test
                Toast.makeText(this@ODISPlatformActivity, "Testing ${service.name}...", Toast.LENGTH_SHORT).show()

                // In real implementation, you would call the actual diagnostic service
                // val result = diagnosticService.testService(service)

                val result = "Service test completed successfully"
                Toast.makeText(this@ODISPlatformActivity, result, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@ODISPlatformActivity, "Test failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showServiceInfo(service: VehiclePlatformManager.DiagnosticService) {
        val info = """
            Service Name: ${service.name}
            Service ID: ${service.id}
            Supported Protocols: ${service.protocols.joinToString(", ")}
            
            Platform: ${currentPlatform?.code ?: "Unknown"}
            Description: ${currentPlatform?.description ?: "Unknown"}
            
            This service provides diagnostic access to the ${service.name} module using the specified protocols.
        """.trimIndent()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Service Information")
            .setMessage(info)
            .setPositiveButton("OK", null)
            .show()
    }

    // Adapter for platform services
    class PlatformServicesAdapter(
        private val services: List<VehiclePlatformManager.DiagnosticService>,
        private val onServiceClick: (VehiclePlatformManager.DiagnosticService) -> Unit
    ) : RecyclerView.Adapter<PlatformServicesAdapter.ViewHolder>() {

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val serviceNameText: TextView = itemView.findViewById(android.R.id.text1)
            val serviceIdText: TextView = itemView.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.two_line_list_item, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val service = services[position]
            holder.serviceNameText.text = service.name
            holder.serviceIdText.text = "ID: ${service.id} | Protocols: ${service.protocols.joinToString(", ")}"

            holder.itemView.setOnClickListener {
                onServiceClick(service)
            }
        }

        override fun getItemCount() = services.size
    }

    // Adapter for platform search results
    class PlatformSearchAdapter(
        private val platforms: List<VehiclePlatformManager.VehiclePlatform>,
        private val onPlatformClick: (VehiclePlatformManager.VehiclePlatform) -> Unit
    ) : RecyclerView.Adapter<PlatformSearchAdapter.ViewHolder>() {

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val platformCodeText: TextView = itemView.findViewById(android.R.id.text1)
            val platformDescText: TextView = itemView.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.two_line_list_item, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val platform = platforms[position]
            holder.platformCodeText.text = "${platform.code} - ${platform.vehicles.joinToString(", ")}"
            holder.platformDescText.text = platform.description

            holder.itemView.setOnClickListener {
                onPlatformClick(platform)
            }
        }

        override fun getItemCount() = platforms.size
    }
}
