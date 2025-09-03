package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R

class VinScannerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)

        supportActionBar?.apply {
            title = "VIN Scanner"
            setDisplayHomeAsUpEnabled(true)
        }

        Toast.makeText(this, "VIN Scanner - Feature in development", Toast.LENGTH_SHORT).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
