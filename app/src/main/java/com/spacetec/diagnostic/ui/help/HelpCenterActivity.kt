package com.spacetec.diagnostic.ui.help

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.ui.help.viewmodels.HelpViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HelpCenterActivity : AppCompatActivity() {

    private val viewModel: HelpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_basic_placeholder)

        setupToolbar()
        viewModel.loadHelpData()
    }

    private fun setupToolbar() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Help Center"
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
