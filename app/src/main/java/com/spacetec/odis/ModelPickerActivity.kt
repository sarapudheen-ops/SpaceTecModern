package com.spacetec.odis

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.data.VehicleDataManager
import com.spacetec.diagnostic.databinding.ActivityModelPickerBinding
import kotlinx.coroutines.launch

class ModelPickerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityModelPickerBinding
    private lateinit var vehicleDataManager: VehicleDataManager
    private var models = listOf<String>()
    private lateinit var adapter: androidx.recyclerview.widget.RecyclerView.Adapter<ModelVH>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityModelPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        vehicleDataManager = VehicleDataManager(this)
        val brand = intent.getStringExtra("brand") ?: "VW"
        title = "Models — $brand"

        // Initialize RecyclerView
        binding.modelRecycler.layoutManager = LinearLayoutManager(this)
        adapter = object : androidx.recyclerview.widget.RecyclerView.Adapter<ModelVH>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ModelVH {
                val tv = android.widget.TextView(parent.context)
                tv.textSize = 20f
                tv.setPadding(18, 14, 18, 14)
                return ModelVH(tv)
            }
            override fun getItemCount() = models.size
            override fun onBindViewHolder(holder: ModelVH, pos: Int) {
                val item = models[pos]
                (holder.itemView as android.widget.TextView).text = item
                holder.itemView.setOnClickListener {
                    startActivity(
                        Intent(this@ModelPickerActivity, ModelDashboardActivity::class.java).putExtra("brand", brand).putExtra(
                            "model",
                            item
                        )
                    )
                }
            }
        }
        binding.modelRecycler.adapter = adapter

        // Load models dynamically from VehicleDataManager
        loadModelsForBrand(brand)
    }

    private fun loadModelsForBrand(brand: String) {
        lifecycleScope.launch {
            try {
                // Initialize VehicleDataManager
                vehicleDataManager.initialize()

                // Get models for the selected brand
                val dynamicModels = vehicleDataManager.getModelsForMake(brand)

                if (dynamicModels.isNotEmpty()) {
                    models = dynamicModels
                } else {
                    // Fallback to hardcoded models if no dynamic data available
                    models = getModelsForBrand(brand)
                }

                // Update adapter on main thread
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                // On error, fallback to hardcoded models
                models = getModelsForBrand(brand)
                adapter.notifyDataSetChanged()
            }
        }
    }
    class ModelVH(itemView: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView)
    private fun getModelsForBrand(brand: String) = when (brand) {
        "Volkswagen" -> listOf("Polo", "Golf", "Passat", "Jetta")
        "Audi" -> listOf("A3", "A4", "A6", "Q5")
        "BMW" -> listOf("3 Series", "5 Series", "X3", "X5")
        "Toyota" -> listOf("Corolla", "Camry", "RAV4", "Hilux")
        "Honda" -> listOf("Civic", "Accord", "CR-V", "Jazz")
        "Ford" -> listOf("Focus", "Mondeo", "Kuga", "Fiesta")
        "Mercedes" -> listOf("C-Class", "E-Class", "GLA", "S-Class")
        "Hyundai" -> listOf("i10", "i20", "Creta", "Verna")
        "Kia" -> listOf("Seltos", "Sonet", "Sportage", "Picanto")
        else -> listOf("Demo 1", "Demo 2")
    }
}
