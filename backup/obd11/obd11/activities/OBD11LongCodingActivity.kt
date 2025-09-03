package com.spacetec.diagnostic.obd11.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.spacetec.diagnostic.databinding.ActivityObd11LongCodingBinding
import com.spacetec.diagnostic.obd11.adapters.LongCodingBytesAdapter
import com.spacetec.diagnostic.obd11.models.LongCodingByte
import com.spacetec.diagnostic.vci.VCIManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

class OBD11LongCodingActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityObd11LongCodingBinding
    private lateinit var longCodingAdapter: LongCodingBytesAdapter
    private val longCodingBytes = mutableListOf<LongCodingByte>()
    private lateinit var vciManager: VCIManager
    
    private var selectedEcuAddress: String = ""
    private var originalCodingString: String = ""
    private var currentCodingString: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityObd11LongCodingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        setupViews()
        setupRecyclerView()
        
        vciManager = VCIManager.getInstance(this)
        
        // Get ECU info from intent if available
        selectedEcuAddress = intent.getStringExtra("ecu_address") ?: ""
        if (selectedEcuAddress.isNotEmpty()) {
            readCurrentLongCoding()
        }
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Long Coding"
        }
    }
    
    private fun setupViews() {
        binding.btnReadCoding.setOnClickListener {
            readCurrentLongCoding()
        }
        
        binding.btnApplyCoding.setOnClickListener {
            applyLongCoding()
        }
        
        binding.btnRestoreOriginal.setOnClickListener {
            restoreOriginalCoding()
        }
        
        binding.etHexCoding.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            
            override fun afterTextChanged(s: Editable?) {
                val hexString = s.toString().replace(" ", "")
                if (hexString.length % 2 == 0 && hexString.matches(Regex("[0-9A-Fa-f]*"))) {
                    updateBytesFromHex(hexString)
                    currentCodingString = hexString
                    updateApplyButton()
                }
            }
        })
    }
    
    private fun setupRecyclerView() {
        longCodingAdapter = LongCodingBytesAdapter(longCodingBytes) { byte, bit, isChecked ->
            // Handle bit change
            updateBit(byte, bit, isChecked)
        }
        
        binding.rvLongCodingBytes.apply {
            layoutManager = LinearLayoutManager(this@OBD11LongCodingActivity)
            adapter = longCodingAdapter
        }
    }
    
    private fun readCurrentLongCoding() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                showProgress("Reading long coding...")
                
                val coding = readLongCodingFromECU()
                
                withContext(Dispatchers.Main) {
                    originalCodingString = coding
                    currentCodingString = coding
                    binding.etHexCoding.setText(formatHexString(coding))
                    updateBytesFromHex(coding)
                    
                    binding.tvOriginalCoding.text = "Original: ${formatHexString(coding)}"
                    binding.tvOriginalCoding.visibility = View.VISIBLE
                    
                    hideProgress()
                }
                
            } catch (e: Exception) {
                hideProgress()
                Timber.e(e, "Error reading long coding")
                showError("Failed to read long coding: ${e.message}")
            }
        }
    }
    
    private suspend fun readLongCodingFromECU(): String = withContext(Dispatchers.IO) {
        // Read long coding from ECU
        val request = byteArrayOf(
            0x22.toByte(), // Read Data By Identifier
            0x26.toByte(), // Long coding DID high byte
            0x00.toByte()  // Long coding DID low byte
        )
        
        val response = vciManager.sendRequest(request)
        
        if (response.isNotEmpty() && response[0] == 0x62.toByte()) {
            // Extract coding bytes (skip response header)
            response.drop(3).joinToString("") { "%02X".format(it) }
        } else {
            throw Exception("Invalid response from ECU")
        }
    }
    
    private fun updateBytesFromHex(hexString: String) {
        longCodingBytes.clear()
        
        for (i in hexString.indices step 2) {
            val byteValue = hexString.substring(i, i + 2).toInt(16)
            val byteIndex = i / 2
            
            val bits = mutableListOf<LongCodingByte.Bit>()
            for (bitIndex in 0..7) {
                val bitValue = (byteValue shr bitIndex) and 1
                bits.add(
                    LongCodingByte.Bit(
                        position = bitIndex,
                        value = bitValue == 1,
                        description = getBitDescription(byteIndex, bitIndex)
                    )
                )
            }
            
            longCodingBytes.add(
                LongCodingByte(
                    index = byteIndex,
                    value = byteValue,
                    bits = bits
                )
            )
        }
        
        longCodingAdapter.notifyDataSetChanged()
    }
    
    private fun getBitDescription(byteIndex: Int, bitIndex: Int): String {
        // In a real implementation, this would load descriptions from a database
        // based on the ECU type and coding byte/bit position
        return when (byteIndex) {
            0 -> when (bitIndex) {
                0 -> "Daytime Running Lights"
                1 -> "Coming Home Feature"
                2 -> "Leaving Home Feature"
                3 -> "Comfort Turn Signals"
                4 -> "Auto-Lock When Driving"
                5 -> "Auto-Unlock in Park"
                6 -> "Acoustic Lock Confirmation"
                7 -> "Visual Lock Confirmation"
                else -> "Bit $bitIndex"
            }
            1 -> when (bitIndex) {
                0 -> "Needle Sweep on Start"
                1 -> "Lap Timer Display"
                2 -> "Digital Speed Display"
                3 -> "Shift Light"
                4 -> "Oil Temperature Display"
                5 -> "Battery Voltage Display"
                6 -> "G-Force Display"
                7 -> "Boost Pressure Display"
                else -> "Bit $bitIndex"
            }
            else -> "Byte $byteIndex, Bit $bitIndex"
        }
    }
    
    private fun updateBit(byte: LongCodingByte, bit: LongCodingByte.Bit, isChecked: Boolean) {
        // Update bit value
        bit.value = isChecked
        
        // Recalculate byte value
        var newByteValue = 0
        for (b in byte.bits) {
            if (b.value) {
                newByteValue = newByteValue or (1 shl b.position)
            }
        }
        byte.value = newByteValue
        
        // Update hex string
        updateHexStringFromBytes()
        updateApplyButton()
    }
    
    private fun updateHexStringFromBytes() {
        val hexString = longCodingBytes.joinToString("") { 
            "%02X".format(it.value) 
        }
        currentCodingString = hexString
        binding.etHexCoding.setText(formatHexString(hexString))
    }
    
    private fun formatHexString(hex: String): String {
        return hex.chunked(2).joinToString(" ")
    }
    
    private fun updateApplyButton() {
        val hasChanges = currentCodingString != originalCodingString
        binding.btnApplyCoding.isEnabled = hasChanges
        binding.btnRestoreOriginal.isEnabled = hasChanges
        
        if (hasChanges) {
            binding.tvChangedIndicator.visibility = View.VISIBLE
            binding.tvChangedIndicator.text = "Modified"
        } else {
            binding.tvChangedIndicator.visibility = View.GONE
        }
    }
    
    private fun applyLongCoding() {
        AlertDialog.Builder(this)
            .setTitle("Apply Long Coding")
            .setMessage("Are you sure you want to apply the modified long coding?")
            .setPositiveButton("Apply") { _, _ ->
                performLongCodingWrite()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performLongCodingWrite() {
        lifecycleScope.launch {
            try {
                if (!vciManager.isConnected()) {
                    showError("Please connect to vehicle first")
                    return@launch
                }
                
                showProgress("Writing long coding...")
                
                val success = writeLongCodingToECU(currentCodingString)
                
                hideProgress()
                
                if (success) {
                    showSuccess("Long coding applied successfully")
                    originalCodingString = currentCodingString
                    binding.tvOriginalCoding.text = "Original: ${formatHexString(originalCodingString)}"
                    updateApplyButton()
                } else {
                    showError("Failed to apply long coding")
                }
                
            } catch (e: Exception) {
                hideProgress()
                Timber.e(e, "Error writing long coding")
                showError("Error: ${e.message}")
            }
        }
    }
    
    private suspend fun writeLongCodingToECU(hexCoding: String): Boolean = withContext(Dispatchers.IO) {
        // Convert hex string to byte array
        val codingBytes = hexCoding.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        
        // Build write request
        val request = ByteArray(3 + codingBytes.size)
        request[0] = 0x2E.toByte() // Write Data By Identifier
        request[1] = 0x26.toByte() // Long coding DID high byte
        request[2] = 0x00.toByte() // Long coding DID low byte
        codingBytes.copyInto(request, 3)
        
        val response = vciManager.sendRequest(request)
        
        response.isNotEmpty() && response[0] == 0x6E.toByte()
    }
    
    private fun restoreOriginalCoding() {
        AlertDialog.Builder(this)
            .setTitle("Restore Original Coding")
            .setMessage("Restore the original long coding?")
            .setPositiveButton("Restore") { _, _ ->
                binding.etHexCoding.setText(formatHexString(originalCodingString))
                currentCodingString = originalCodingString
                updateBytesFromHex(originalCodingString)
                updateApplyButton()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showProgress(message: String) {
        runOnUiThread {
            binding.progressBar.visibility = View.VISIBLE
            binding.tvProgress.visibility = View.VISIBLE
            binding.tvProgress.text = message
            binding.btnReadCoding.isEnabled = false
            binding.btnApplyCoding.isEnabled = false
        }
    }
    
    private fun hideProgress() {
        runOnUiThread {
            binding.progressBar.visibility = View.GONE
            binding.tvProgress.visibility = View.GONE
            binding.btnReadCoding.isEnabled = true
            updateApplyButton()
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    
    private fun showSuccess(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (currentCodingString != originalCodingString) {
                    AlertDialog.Builder(this)
                        .setTitle("Unsaved Changes")
                        .setMessage("You have unsaved changes. Discard them?")
                        .setPositiveButton("Discard") { _, _ ->
                            finish()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else {
                    finish()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
