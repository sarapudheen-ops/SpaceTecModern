package com.spacetec.diagnostic.maxisys.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.maxisys.adapters.MaxiSysBrandAdapter
import com.spacetec.diagnostic.maxisys.data.MaxiSysVehicleDataManager
import com.spacetec.diagnostic.maxisys.models.MaxiSysBrand

class MaxiSysBrandPickerActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MaxiSysBrandAdapter
    private val vehicleDataManager = MaxiSysVehicleDataManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maxisys_brand_picker)

        setupToolbar()
        setupRecyclerView()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Select MaxiSys Vehicle Brand"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_brands)
        recyclerView.layoutManager = GridLayoutManager(this, 3)

        val brands = vehicleDataManager.getSupportedBrands()

        adapter = MaxiSysBrandAdapter(brands) { selectedBrand ->
            onBrandSelected(selectedBrand)
        }

        recyclerView.adapter = adapter
    }

    private fun onBrandSelected(brand: MaxiSysBrand) {
        val intent = Intent(this, MaxiSysModelPickerActivity::class.java)
        intent.putExtra("brand_id", brand.id)
        intent.putExtra("brand_name", brand.name)
        startActivity(intent)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
