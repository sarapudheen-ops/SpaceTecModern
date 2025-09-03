package com.spacetec.diagnostic.ui.widgets

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.spacetec.diagnostic.databinding.ActivityWidgetConfigurationBinding
import com.spacetec.diagnostic.visualization.adapters.WidgetTypeAdapter
import com.spacetec.diagnostic.visualization.models.WidgetType

class WidgetConfigurationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWidgetConfigurationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWidgetConfigurationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val adapter = WidgetTypeAdapter { widgetType ->
            val resultIntent = Intent().apply {
                putExtra(EXTRA_WIDGET_TYPE, widgetType.name)
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }

        binding.recyclerView.apply {
            layoutManager = GridLayoutManager(this@WidgetConfigurationActivity, 2)
            this.adapter = adapter
        }

        adapter.submitList(WidgetType.values().toList())
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    companion object {
        const val EXTRA_WIDGET_TYPE = "extra_widget_type"
        const val REQUEST_SELECT_WIDGET = 1001
    }
}
