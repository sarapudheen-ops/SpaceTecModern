package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityReadCodesBinding
import com.spacetec.diagnostic.services.DiagnosticService
import kotlinx.coroutines.launch

class ReadCodesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReadCodesBinding
    private lateinit var diagnosticService: DiagnosticService
    private lateinit var dtcAdapter: DTCAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReadCodesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        diagnosticService = DiagnosticService.getInstance(this)

        setupRecyclerView()
        readDTCs()
    }

    private fun setupRecyclerView() {
        dtcAdapter = DTCAdapter()
        binding.recyclerViewDTCs.apply {
            adapter = dtcAdapter
            layoutManager = LinearLayoutManager(this@ReadCodesActivity)
        }
    }

    private fun readDTCs() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val dtcs = diagnosticService.readDTCs()
                if (dtcs.isNotEmpty()) {
                    dtcAdapter.submitList(dtcs)
                } else {
                    Toast.makeText(this@ReadCodesActivity, "No DTCs found", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReadCodesActivity, "Failed to read DTCs: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, ReadCodesActivity::class.java)
        }
    }
}
