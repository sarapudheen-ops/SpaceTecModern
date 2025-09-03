package com.spacetec.diagnostic.obd11

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityObd11MenuBinding
import com.spacetec.diagnostic.obd11.adapters.OBD11MenuAdapter
import com.spacetec.diagnostic.obd11.models.OBD11MenuItem

class OBD11MenuActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11MenuBinding
    private lateinit var menuAdapter: OBD11MenuAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11MenuBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupRecyclerView()
        setupMenuItems()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "OBD11 Professional"
        }
    }
    
    private fun setupRecyclerView() {
        menuAdapter = OBD11MenuAdapter { menuItem ->
            handleMenuItemClick(menuItem)
        }
        
        binding.recyclerViewMenu.apply {
            layoutManager = LinearLayoutManager(this@OBD11MenuActivity)
            adapter = menuAdapter
        }
    }
    
    private fun setupMenuItems() {
        val menuItems = listOf(
            OBD11MenuItem(
                "Vehicle Selection",
                "Select your VAG vehicle brand and model",
                R.drawable.ic_car_selection,
                "vehicle_selection"
            ),
            OBD11MenuItem(
                "One-Click Apps",
                "Quick access to popular coding functions",
                R.drawable.ic_one_click,
                "one_click_apps"
            ),
            OBD11MenuItem(
                "Control Units",
                "Browse and diagnose ECU modules",
                R.drawable.ic_control_unit,
                "control_units"
            ),
            OBD11MenuItem(
                "Coding",
                "Advanced coding and adaptations",
                R.drawable.ic_coding,
                "coding"
            ),
            OBD11MenuItem(
                "Long Coding",
                "Detailed long coding functions",
                R.drawable.ic_long_coding,
                "long_coding"
            ),
            OBD11MenuItem(
                "Live Data",
                "Real-time parameter monitoring",
                R.drawable.ic_live_data,
                "live_data"
            ),
            OBD11MenuItem(
                "Basic Settings",
                "System basic settings and adaptations",
                R.drawable.ic_basic_settings,
                "basic_settings"
            ),
            OBD11MenuItem(
                "Fault Codes",
                "Read and clear diagnostic trouble codes",
                R.drawable.ic_fault_codes,
                "fault_codes"
            )
        )
        
        menuAdapter.submitList(menuItems)
    }
    
    private fun handleMenuItemClick(menuItem: OBD11MenuItem) {
        when (menuItem.action) {
            "vehicle_selection" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11BrandPickerActivity::class.java))
            }
            "one_click_apps" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11OneClickAppsActivity::class.java))
            }
            "control_units" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11ControlUnitsActivity::class.java))
            }
            "coding" -> {
                // Check if vehicle is selected first
                val prefs = getSharedPreferences("obd11_prefs", MODE_PRIVATE)
                val selectedBrand = prefs.getString("selected_brand", null)
                val selectedModel = prefs.getString("selected_model", null)
                
                if (selectedBrand != null && selectedModel != null) {
                    val intent = Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11CodingActivity::class.java)
                    intent.putExtra("selected_brand", selectedBrand)
                    intent.putExtra("selected_model", selectedModel)
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Please select a vehicle first", Toast.LENGTH_SHORT).show()
                }
            }
            "long_coding" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11LongCodingActivity::class.java))
            }
            "live_data" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11LiveDataActivity::class.java))
            }
            "basic_settings" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11BasicSettingsActivity::class.java))
            }
            "fault_codes" -> {
                startActivity(Intent(this, com.spacetec.diagnostic.obd11.activities.OBD11FaultCodesActivity::class.java))
            }
        }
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
