package com.spacetec.diagnostic.ui.help

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R

class TutorialsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_basic_placeholder)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Tutorials"
        }

        // TODO: Implement tutorials UI
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
