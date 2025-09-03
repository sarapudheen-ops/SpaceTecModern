package com.spacetec.diagnostic.obd11.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.adapters.VagModelAdapter
import com.spacetec.diagnostic.obd11.models.VagBrand
import com.spacetec.diagnostic.obd11.models.VagBrandEnum
import com.spacetec.diagnostic.obd11.models.VagModel
import com.spacetec.diagnostic.obd11.database.VagECUDatabase

class OBD11ModelPickerActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VagModelAdapter
    private lateinit var selectedBrand: VagBrand
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obd11_model_picker)
        
        getBrandFromIntent()
        setupToolbar()
        setupRecyclerView()
    }
    
    private fun getBrandFromIntent() {
        val brandId = intent.getStringExtra("brand_id") ?: "volkswagen"
        selectedBrand = VagECUDatabase.getBrandById(brandId) ?: VagECUDatabase.brands[0]
    }
    
    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Select ${selectedBrand.name} Model"
            setDisplayHomeAsUpEnabled(true)
        }
    }
    
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_models)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        val models = selectedBrand.models
        
        adapter = VagModelAdapter(models) { selectedModel ->
            onModelSelected(selectedModel)
        }
        
        recyclerView.adapter = adapter
    }
    
    private fun onModelSelected(model: VagModel) {
        val intent = Intent(this, OBD11ModelDashboardActivity::class.java)
        intent.putExtra("brand_id", selectedBrand.id)
        intent.putExtra("model_id", model.id)
        startActivity(intent)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
