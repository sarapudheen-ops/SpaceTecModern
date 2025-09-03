package com.spacetec.diagnostic

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.activities.DiagnosticsActivity
import com.spacetec.diagnostic.activities.TpmsActivity
import com.spacetec.diagnostic.activities.VinScannerActivity
import com.spacetec.diagnostic.databinding.ActivityMainBinding
import com.spacetec.diagnostic.services.RemoteStartService
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var remoteStartService: RemoteStartService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        remoteStartService = RemoteStartService(this)

        // Set up click listeners for buttons - using actual button IDs from layout

        // TPMS Service button
        binding.tpmsButton.setOnClickListener {
            startActivity(Intent(this, TpmsActivity::class.java))
        }

        // Add diagnostics feature as button for now - can be moved to menu later
        binding.btnQuickScan.setOnClickListener {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }

        // VIN Scanner button - add this to your layout
        try {
            binding.vinScannerButton.setOnClickListener {
                startActivity(Intent(this, VinScannerActivity::class.java))
            }
        } catch (e: Exception) {
            // Button not found in layout, add to menu instead
        }
    }

    private fun showRemoteStartDialog() {
        val options = arrayOf("Check Readiness", "Start Engine", "Stop Engine", "Status")
        AlertDialog.Builder(this)
            .setTitle("Remote Start Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> checkReadiness()
                    1 -> startEngine()
                    2 -> stopEngine()
                    3 -> showStatus()
                }
            }
            .show()
    }

    private fun checkReadiness() {
        lifecycleScope.launch {
            val ready = remoteStartService.checkVehicleReadiness()
            Toast.makeText(
                this@MainActivity,
                if (ready) "Vehicle ready for remote start" else "Vehicle not ready",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun startEngine() {
        lifecycleScope.launch {
            val result = remoteStartService.startEngineRemotely(
                vin = "1G1JC5444R7252367",
                techCode = "123456",
                verify = true
            )
            Toast.makeText(
                this@MainActivity,
                result.message,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun stopEngine() {
        lifecycleScope.launch {
            val result = remoteStartService.stopEngineRemotely()
            Toast.makeText(
                this@MainActivity,
                result.message,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showStatus() {
        val status = remoteStartService.getEngineStatus()
        val message = if (status["running"] as Boolean) {
            "Engine running at ${status["rpm"]} RPM\n" +
                "Runtime: ${status["runTimeMinutes"]} min\n" +
                "Remaining: ${status["remainingMinutes"]} min"
        } else {
            "Engine is not running"
        }

        AlertDialog.Builder(this)
            .setTitle("Engine Status")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_about -> {
                showAboutDialog()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(this)
            .setTitle("About")
            .setMessage(
                "SpaceTec Diagnostics v1.0\n\n" +
                    "Advanced diagnostic and remote start system for " +
                    "automotive applications."
            )
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
