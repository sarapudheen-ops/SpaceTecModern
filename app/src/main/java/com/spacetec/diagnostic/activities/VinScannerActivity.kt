package com.spacetec.diagnostic.activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ActivityVinScannerBinding
import com.spacetec.diagnostic.vin.CompleteAutelVinDecoder
import kotlinx.coroutines.launch

/**
 * VIN Scanner Activity with complete Autel MaxiSys integration
 * Supports manual input, barcode scanning, and complete vehicle analysis
 */
class VinScannerActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityVinScannerBinding
    private val autelDecoder = CompleteAutelVinDecoder()
    
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startBarcodeScanning()
        } else {
            Toast.makeText(this, "Camera permission required for VIN scanning", Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVinScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        setupClickListeners()
    }
    
    private fun setupUI() {
        binding.apply {
            toolbar.setNavigationOnClickListener { finish() }
            
            // Set version info
            versionInfo.text = "Autel MaxiSys VIN Decoder ${autelDecoder.getVersion()}"
            
            // Setup input validation
            vinInput.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    validateVinInput()
                }
            }
        }
    }
    
    private fun setupClickListeners() {
        binding.apply {
            scanBarcodeButton.setOnClickListener {
                requestCameraPermissionAndScan()
            }
            
            decodeButton.setOnClickListener {
                decodeVin()
            }
            
            clearButton.setOnClickListener {
                clearResults()
            }
            
            // Sample VIN buttons for testing
            sampleVin1.setOnClickListener {
                vinInput.setText("WVWZZZ1JZ3W386752") // VW Golf
                decodeVin()
            }
            
            sampleVin2.setOnClickListener {
                vinInput.setText("WBA3B1C50DF123456") // BMW 3 Series
                decodeVin()
            }
            
            sampleVin3.setOnClickListener {
                vinInput.setText("1XPBDP9X1ED123456") // Peterbilt Truck
                decodeVin()
            }
        }
    }
    
    private fun requestCameraPermissionAndScan() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                startBarcodeScanning()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun startBarcodeScanning() {
        // Barcode scanning placeholder - would integrate ML Kit or ZXing
        Toast.makeText(this, "Barcode scanning feature coming soon", Toast.LENGTH_SHORT).show()
    }
    
    private fun validateVinInput() {
        val vin = binding.vinInput.text.toString().trim()
        if (vin.isNotEmpty()) {
            val isValid = vin.length == 17 && !vin.contains(Regex("[IOQ]"))
            binding.vinInputLayout.error = if (isValid) null else "Invalid VIN format"
        }
    }
    
    private fun decodeVin() {
        val vin = binding.vinInput.text.toString().trim()
        
        if (vin.isEmpty()) {
            binding.vinInputLayout.error = "Please enter a VIN"
            return
        }
        
        binding.vinInputLayout.error = null
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.resultsCard.visibility = android.view.View.GONE
        
        lifecycleScope.launch {
            try {
                val vehicleInfo = autelDecoder.decodeVinComplete(vin)
                displayResults(vehicleInfo)
            } catch (e: Exception) {
                Toast.makeText(this@VinScannerActivity, "Error decoding VIN: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.progressBar.visibility = android.view.View.GONE
            }
        }
    }
    
    private fun displayResults(vehicleInfo: CompleteAutelVinDecoder.CompleteVehicleInfo) {
        binding.apply {
            if (!vehicleInfo.isValid) {
                resultsCard.visibility = android.view.View.GONE
                Toast.makeText(this@VinScannerActivity, "Invalid VIN", Toast.LENGTH_SHORT).show()
                return
            }
            
            resultsCard.visibility = android.view.View.VISIBLE
            
            // Basic Information
            vinResult.text = vehicleInfo.vin
            manufacturerResult.text = vehicleInfo.manufacturer ?: "Unknown"
            modelYearResult.text = vehicleInfo.modelYear?.toString() ?: "Unknown"
            regionResult.text = vehicleInfo.region ?: "Unknown"
            vinTypeResult.text = vehicleInfo.vinType.name.replace("_", " ")
            
            // VIN Components
            wmiResult.text = vehicleInfo.wmi
            vdsResult.text = vehicleInfo.vds
            visResult.text = vehicleInfo.vis
            checkDigitResult.text = if (vehicleInfo.checkDigitValid) "Valid" else "Invalid"
            assemblyPlantResult.text = vehicleInfo.assemblyPlant ?: "Unknown"
            serialNumberResult.text = vehicleInfo.serialNumber
            
            // ADAS Information
            if (vehicleInfo.adasInfo != null) {
                adasCard.visibility = android.view.View.VISIBLE
                adasCarId.text = vehicleInfo.adasInfo.carId
                adasSystems.text = vehicleInfo.adasInfo.systems.joinToString("\n• ", "• ")
                adasCalibration.text = if (vehicleInfo.adasInfo.calibrationRequired) "Required" else "Not Required"
            } else {
                adasCard.visibility = android.view.View.GONE
            }
            
            // Immobilizer Information
            if (vehicleInfo.immoInfo != null) {
                immoCard.visibility = android.view.View.VISIBLE
                immoArea.text = vehicleInfo.immoInfo.area
                immoCarId.text = vehicleInfo.immoInfo.carId
            } else {
                immoCard.visibility = android.view.View.GONE
            }
            
            // Diagnostic Capabilities
            protocolsResult.text = vehicleInfo.supportedProtocols.joinToString(", ")
            diagnosticCapsResult.text = vehicleInfo.diagnosticCapabilities.joinToString("\n• ", "• ")
            
            // Commercial Vehicle Info
            if (vehicleInfo.vinType == CompleteAutelVinDecoder.VinType.COMMERCIAL_VEHICLE) {
                commercialCard.visibility = android.view.View.VISIBLE
                commercialType.text = "Commercial Vehicle"
                commercialFeatures.text = "• J1939 Diagnostics\n• Parameter Setting\n• Forced Regeneration\n• Injector Coding"
            } else {
                commercialCard.visibility = android.view.View.GONE
            }
        }
    }
    
    private fun clearResults() {
        binding.apply {
            vinInput.text?.clear()
            vinInputLayout.error = null
            resultsCard.visibility = android.view.View.GONE
            adasCard.visibility = android.view.View.GONE
            immoCard.visibility = android.view.View.GONE
            commercialCard.visibility = android.view.View.GONE
        }
    }
}
