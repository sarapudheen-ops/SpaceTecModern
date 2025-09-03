package com.spacetec.diagnostic.obd11.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.adapters.VagECUAdapter
import com.spacetec.diagnostic.obd11.models.VagBrand
import com.spacetec.diagnostic.obd11.models.VagModel
import com.spacetec.diagnostic.obd11.database.VagECUDatabase

class OBD11ModelDashboardActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VagECUAdapter
    private lateinit var selectedBrand: VagBrand
    private lateinit var selectedModel: VagModel
    private lateinit var modelInfoText: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_obd11_model_dashboard)
        
        getBrandAndModelFromIntent()
        setupToolbar()
        setupViews()
        setupRecyclerView()
    }
    
    private fun getBrandAndModelFromIntent() {
        val brandId = intent.getStringExtra("brand_id") ?: "volkswagen"
        val modelId = intent.getStringExtra("model_id") ?: "golf_7"
        selectedBrand = VagECUDatabase.getBrandById(brandId) ?: VagECUDatabase.brands.first()
        selectedModel = VagECUDatabase.getModelById(brandId, modelId) ?: selectedBrand.models.first()
    }
    
    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "${selectedBrand.name} ${selectedModel.name}"
            setDisplayHomeAsUpEnabled(true)
        }
    }
    
    private fun setupViews() {
        modelInfoText = findViewById(R.id.modelDetails)
        modelInfoText.text = "${selectedModel.yearRange} • ${selectedModel.platform}"
        
        // Set model name
        val modelNameView = findViewById<TextView>(R.id.modelName)
        modelNameView.text = selectedModel.name
        
        // Set ECU count
        val ecuCountView = findViewById<TextView>(R.id.ecuCount)
        ecuCountView.text = "${selectedModel.ecus.size} ECUs"
        
        // Set function count
        val functionCountView = findViewById<TextView>(R.id.functionCount)
        val totalFunctions = selectedModel.ecus.sumOf { it.functions.size }
        functionCountView.text = "$totalFunctions Functions"
    }
    
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        val ecus = selectedModel.ecus
        
        adapter = VagECUAdapter(ecus) { selectedECU ->
            onECUSelected(selectedECU)
        }
        
        recyclerView.adapter = adapter
    }
    
    private fun onECUSelected(ecu: com.spacetec.diagnostic.obd11.models.VagECU) {
        val intent = Intent(this, OBD11ECUActivity::class.java)
        intent.putExtra("selected_brand", selectedBrand.name)
        intent.putExtra("selected_model", selectedModel.name)
        intent.putExtra("selected_ecu", ecu.name)
        startActivity(intent)
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_model_dashboard, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_scan_all -> {
                scanAllECUs()
                true
            }
            R.id.action_coding -> {
                startCodingActivity()
                true
            }
            R.id.action_adaptations -> {
                startAdaptationsActivity()
                true
            }
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
private fun scanAllECUs() {
        val intent = Intent(this, OBD11ScanActivity::class.java)
        intent.putExtra("selected_brand", selectedBrand.name)
        intent.putExtra("selected_model", selectedModel.name)
        startActivity(intent)
    }
    
    private fun startCodingActivity() {
        val intent = Intent(this, OBD11CodingActivity::class.java)
        intent.putExtra("selected_brand", selectedBrand.name)
        intent.putExtra("selected_model", selectedModel.name)
        startActivity(intent)
    }
    
    private fun startAdaptationsActivity() {
        val intent = Intent(this, OBD11AdaptationsActivity::class.java)
        intent.putExtra("selected_brand", selectedBrand.name)
        intent.putExtra("selected_model", selectedModel.name)
        startActivity(intent)
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
