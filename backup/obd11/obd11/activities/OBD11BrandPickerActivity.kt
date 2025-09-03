package com.spacetec.diagnostic.obd11.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.adapters.VagBrandAdapter
import com.spacetec.diagnostic.obd11.models.VagBrand
import com.spacetec.diagnostic.obd11.models.VagBrandEnum

class OBD11BrandPickerActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VagBrandAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obd11_brand_picker)
        
        setupToolbar()
        setupRecyclerView()
    }
    
    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Select Vehicle Brand"
            setDisplayHomeAsUpEnabled(true)
        }
    }
    
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_brands)
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        
        val brands = listOf(
            VagBrandEnum.VOLKSWAGEN,
            VagBrandEnum.AUDI,
            VagBrandEnum.SEAT,
            VagBrandEnum.SKODA,
            VagBrandEnum.PORSCHE,
            VagBrandEnum.BENTLEY,
            VagBrandEnum.LAMBORGHINI
        )
        
        adapter = VagBrandAdapter(brands) { selectedBrand ->
            onBrandSelected(selectedBrand)
        }
        
        recyclerView.adapter = adapter
    }
    
    private fun onBrandSelected(brand: VagBrandEnum) {
        val intent = Intent(this, OBD11ModelPickerActivity::class.java)
        intent.putExtra("brand_id", brand.id)
        startActivity(intent)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
