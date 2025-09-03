package com.spacetec.diagnostic.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R

class BatteryReportActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battery_report)

        val report = intent.getStringExtra("report") ?: "No report data"
        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Battery Report"
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val textView: android.widget.TextView = findViewById(R.id.textReport)
        textView.text = report
    }
}
