package com.spacetec.diagnostic.maxisys.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.activities.DiagnosticActivity
import com.spacetec.diagnostic.maxisys.adapters.MaxiSysModelAdapter
import com.spacetec.diagnostic.maxisys.data.MaxiSysVehicleDataManager
import com.spacetec.diagnostic.maxisys.models.MaxiSysModel

class MaxiSysModelPickerActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MaxiSysModelAdapter
    private val vehicleDataManager = MaxiSysVehicleDataManager()
    private var brandId: String = ""
    private var brandName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maxisys_model_picker)

        // Get brand info from intent
        brandId = intent.getStringExtra("brand_id") ?: ""
        brandName = intent.getStringExtra("brand_name") ?: ""

        setupToolbar()
        setupRecyclerView()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Select $brandName Model"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_models)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val models = vehicleDataManager.getModelsForBrand(brandId)

        adapter = MaxiSysModelAdapter(models) { selectedModel ->
            onModelSelected(selectedModel)
        }

        recyclerView.adapter = adapter
    }

    private fun onModelSelected(model: MaxiSysModel) {
        // Save selected vehicle info
        val sharedPrefs = getSharedPreferences("maxisys_prefs", MODE_PRIVATE)
        sharedPrefs.edit().apply {
            putString("selected_brand_id", brandId)
            putString("selected_brand_name", brandName)
            putString("selected_model_id", model.id)
            putString("selected_model_name", model.name)
            putString("selected_model_year", model.yearRange)
            apply()
        }

        // Start diagnostic activity with MaxiSys mode
        val intent = Intent(this, DiagnosticActivity::class.java)
        intent.putExtra("connection_type", "maxisys")
        intent.putExtra("brand_id", brandId)
        intent.putExtra("model_id", model.id)
        startActivity(intent)

        // Clear the activity stack
        finishAffinity()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
