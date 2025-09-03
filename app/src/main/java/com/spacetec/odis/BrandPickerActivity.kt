package com.spacetec.odis

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.spacetec.diagnostic.data.VehicleDataManager
import com.spacetec.diagnostic.databinding.ActivityBrandPickerBinding
import com.spacetec.odis.adapters.BrandAdapter
import com.spacetec.odis.adapters.BrandAdapter.BrandItem
import kotlinx.coroutines.launch

class BrandPickerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBrandPickerBinding
    private lateinit var vehicleDataManager: VehicleDataManager
    private var brands = listOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrandPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        vehicleDataManager = VehicleDataManager(this)

        // Show loading state
        showLoadingState()

        // Initialize vehicle data manager and load brands
        lifecycleScope.launch {
            try {
                vehicleDataManager.initialize()
                brands = vehicleDataManager.getSupportedMakes()

                if (brands.isEmpty()) {
                    // Fallback to hardcoded brands if no data loaded
                    brands = getDefaultBrands()
                }

                setupRecyclerView()
            } catch (e: Exception) {
                // Show error and use fallback data
                Toast.makeText(this@BrandPickerActivity, "Error loading vehicle data: ${e.message}", Toast.LENGTH_SHORT).show()
                brands = getDefaultBrands()
                setupRecyclerView()
            }
        }
    }

    private fun getDefaultBrands(): List<String> {
        return listOf(
            "Volkswagen", "Audi", "BMW", "Mercedes-Benz", "Toyota", "Honda", "Ford", "Hyundai", "Kia", "Nissan", "Mazda", "Seat", "Skoda", "Chevrolet", "Peugeot",
            "Renault", "Opel", "Fiat", "Volvo", "Porsche"
        )
    }

    private fun showLoadingState() {
        title = "Loading Brands..."
    }

    private fun setupRecyclerView() {
        title = "Select Vehicle Brand"

        // Convert brand names to BrandItems with icons
        val brandItems = brands.map { brandName ->
            BrandItem(
                name = brandName,
                iconResId = BrandAdapter.getBrandIcon(brandName)
            )
        }

        // Use GridLayoutManager for a nice grid display
        binding.brandRecycler.layoutManager = GridLayoutManager(this, 2)

        binding.brandRecycler.adapter = BrandAdapter(brandItems) { brandItem ->
            // Navigate to model picker with selected brand
            val intent = Intent(this@BrandPickerActivity, ModelPickerActivity::class.java)
            intent.putExtra("brand", brandItem.name)
            startActivity(intent)
        }
    }
}
