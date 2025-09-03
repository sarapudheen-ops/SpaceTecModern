package com.spacetec.diagnostic.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R

/**
 * Placeholder activities for TPMS sub-functions
 * These will be implemented in future tasks
 */

class TpmsActivateActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)
        supportActionBar?.apply {
            title = "Activate TPMS Sensors"
            setDisplayHomeAsUpEnabled(true)
        }
    }
}

class TpmsProgramActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)
        supportActionBar?.apply {
            title = "Program TPMS Sensor"
            setDisplayHomeAsUpEnabled(true)
        }
    }
}

class TpmsDiagnosticsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)
        supportActionBar?.apply {
            title = "TPMS Diagnostics"
            setDisplayHomeAsUpEnabled(true)
        }
    }
}

class TpmsHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)
        supportActionBar?.apply {
            title = "Pressure History"
            setDisplayHomeAsUpEnabled(true)
        }
    }
}

class TpmsSettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_placeholder)
        supportActionBar?.apply {
            title = "TPMS Alert Settings"
            setDisplayHomeAsUpEnabled(true)
        }
    }
}
