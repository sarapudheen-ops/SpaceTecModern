package com.spacetec.odis

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.activities.ActuatorTestActivity
import com.spacetec.diagnostic.activities.LiveDataActivity
import com.spacetec.diagnostic.activities.ReadCodesActivity
import com.spacetec.diagnostic.databinding.ActivityModelDashboardBinding

class ModelDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityModelDashboardBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityModelDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val brand = intent.getStringExtra("brand") ?: "?"
        val model = intent.getStringExtra("model") ?: "?"
        binding.brandModelTitle.text = "$brand $model"

        // Enhanced ECU information with typical addresses and capabilities
        val modules = getECUModulesForBrand(brand)
        binding.moduleRecycler.layoutManager = LinearLayoutManager(this)
        binding.moduleRecycler.adapter = object : androidx.recyclerview.widget.RecyclerView.Adapter<ModuleVH>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ModuleVH {
                val tv = android.widget.TextView(parent.context)
                tv.textSize = 18f
                tv.setPadding(14, 10, 14, 10)
                return ModuleVH(tv)
            }
            override fun getItemCount() = modules.size
            override fun onBindViewHolder(holder: ModuleVH, pos: Int) {
                val item = modules[pos]
                (holder.itemView as android.widget.TextView).text = item
                holder.itemView.setOnClickListener {
                    showModuleFeature(item)
                }
            }
        }
    }
    class ModuleVH(itemView: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView)
    private fun showModuleFeature(module: String) {
        val features = arrayOf(
            "Read DTCs (Offline)",
            "Clear DTCs (Offline)",
            "Live Data (Simulation)",
            "Actuator Test (Simulation)"
        )
        android.app.AlertDialog.Builder(this)
            .setTitle("$module Features")
            .setMessage("Available functions (offline mode - simulation data):")
            .setItems(features) { _, idx ->
                when (idx) {
                    0 -> {
                        // Launch Read DTCs activity
                        val intent = Intent(this, ReadCodesActivity::class.java)
                        intent.putExtra("ecu_name", module)
                        intent.putExtra("ecu_address", getECUAddress(module))
                        intent.putExtra("offline_mode", true)
                        startActivity(intent)
                    }
                    1 -> {
                        Toast.makeText(this, "Clear DTCs: $module (offline simulation)", Toast.LENGTH_SHORT).show()
                    }
                    2 -> {
                        // Launch Live Data activity
                        val intent = Intent(this, LiveDataActivity::class.java)
                        intent.putExtra("ecu_name", module)
                        intent.putExtra("ecu_address", getECUAddress(module))
                        intent.putExtra("offline_mode", true)
                        startActivity(intent)
                    }
                    3 -> {
                        // Launch Actuator Test activity
                        val intent = Intent(this, ActuatorTestActivity::class.java)
                        intent.putExtra("ecu_name", module)
                        intent.putExtra("ecu_address", getECUAddress(module))
                        intent.putExtra("offline_mode", true)
                        startActivity(intent)
                    }
                }
            }
            .show()
    }

    private fun getECUModulesForBrand(brand: String): List<String> {
        return when (brand) {
            "Volkswagen", "Audi" -> listOf(
                "01-Engine ECU", "02-Transmission", "03-ABS/ESP", "08-HVAC", "09-Central Electronics", "15-Airbag/SRS", "17-Instrument Cluster", "19-Gateway", "44-Steering Assist", "5F-Info Control"
            )
            "BMW" -> listOf(
                "12-DME (Engine)",
                "13-DDE (Diesel)",
                "32-DSC (Stability)",
                "34-EGS (Transmission)",
                "36-SRS (Airbag)",
                "65-IHKA (HVAC)",
                "A0-Instrument Cluster",
                "A4-Gateway"
            )
            "Mercedes" -> listOf(
                "ME-Engine Control",
                "EGS-Transmission",
                "ESP-Stability",
                "SRS-Airbag",
                "SAM-Signal Acquisition",
                "IC-Instrument Cluster",
                "CAN-Gateway"
            )
            "Toyota" -> listOf(
                "Engine ECU",
                "ECT ECU",
                "ABS/VSC",
                "Airbag ECU",
                "A/C ECU",
                "Combination Meter",
                "Body ECU"
            )
            "Honda" -> listOf(
                "PCM (Engine)",
                "TCM (Transmission)",
                "VSA (Stability)",
                "SRS (Airbag)",
                "BCM (Body)",
                "Gauge (Meter)"
            )
            "Ford" -> listOf(
                "PCM (Engine)",
                "TCM (Transmission)",
                "ABS Module",
                "RCM (Restraint)",
                "BCM (Body)",
                "IPC (Cluster)"
            )
            else -> listOf(
                "Engine ECU",
                "Transmission ECU",
                "ABS Module",
                "Airbag ECU",
                "Body Control",
                "Instrument Cluster"
            )
        }
    }

    private fun getECUAddress(module: String): String {
        return when {
            module.contains("Engine") || module.contains("01-") || module.contains("PCM") || module.contains("DME") -> "0x01"
            module.contains("Transmission") || module.contains("02-") || module.contains("TCM") || module.contains(
                "EGS"
            ) -> "0x02"
            module.contains("ABS") || module.contains("03-") || module.contains("ESP") || module.contains("VSA") -> "0x03"
            module.contains("HVAC") || module.contains("08-") || module.contains("A/C") -> "0x08"
            module.contains("Central") || module.contains("09-") || module.contains("BCM") || module.contains("Body") -> "0x09"
            module.contains("Airbag") || module.contains("15-") || module.contains("SRS") || module.contains("RCM") -> "0x15"
            module.contains("Instrument") || module.contains("17-") || module.contains("Cluster") || module.contains(
                "IPC"
            ) -> "0x17"
            module.contains("Gateway") || module.contains("19-") -> "0x19"
            module.contains("Steering") || module.contains("44-") -> "0x44"
            module.contains("Info") || module.contains("5F-") -> "0x5F"
            else -> "0x10"
        }
    }
}
