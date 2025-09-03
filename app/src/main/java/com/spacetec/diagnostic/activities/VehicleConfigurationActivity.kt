package com.spacetec.diagnostic.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import com.spacetec.diagnostic.databinding.ActivityVehicleConfigurationBinding
import kotlinx.coroutines.*

class VehicleConfigurationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityVehicleConfigurationBinding
    private var selectedModule: ConfigModule? = null
    private val configScope = CoroutineScope(Dispatchers.Main + Job())

    data class ConfigModule(
        val address: String,
        val name: String,
        val longCoding: String,
        val adaptationChannels: List<AdaptationChannel>,
        val equipment: List<Equipment>
    )

    data class AdaptationChannel(
        val number: Int,
        val name: String,
        val currentValue: String,
        val unit: String,
        val range: String
    )

    data class Equipment(
        val code: String,
        val description: String,
        val installed: Boolean
    )

    data class CodingByte(
        val byteNumber: Int,
        val bits: List<CodingBit>
    )

    data class CodingBit(
        val bitNumber: Int,
        val description: String,
        val enabled: Boolean
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVehicleConfigurationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadModules()
    }

    private fun setupUI() {
        binding.apply {
            // Long Coding Tab
            btnReadCoding.setOnClickListener {
                selectedModule?.let { readLongCoding(it) }
            }

            btnWriteCoding.setOnClickListener {
                selectedModule?.let { writeLongCoding(it) }
            }

            btnCodingHelp.setOnClickListener {
                showCodingHelp()
            }

            // Equipment Tab
            btnReadEquipment.setOnClickListener {
                selectedModule?.let { readEquipmentList(it) }
            }

            btnSaveEquipment.setOnClickListener {
                selectedModule?.let { saveEquipmentChanges(it) }
            }

            // Adaptation Tab
            btnReadAdaptation.setOnClickListener {
                selectedModule?.let { readAdaptationValues(it) }
            }

            btnWriteAdaptation.setOnClickListener {
                writeSelectedAdaptation()
            }

            // Setup tabs
            tabLayout.addTab(tabLayout.newTab().setText("Long Coding"))
            tabLayout.addTab(tabLayout.newTab().setText("Equipment"))
            tabLayout.addTab(tabLayout.newTab().setText("Adaptation"))

            tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    when (tab.position) {
                        0 -> showLongCodingPanel()
                        1 -> showEquipmentPanel()
                        2 -> showAdaptationPanel()
                    }
                }
                override fun onTabUnselected(tab: TabLayout.Tab) {}
                override fun onTabReselected(tab: TabLayout.Tab) {}
            })

            // Long coding input watcher
            longCodingInput.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    validateAndDecodeLongCoding(s.toString())
                }
            })
        }
    }

    private fun loadModules() {
        val modules = listOf(
            ConfigModule(
                "09",
                "Central Electronics",
                "0705A60B4F4141526F000088170F0041000000000000005252B02F",
                listOf(
                    AdaptationChannel(1, "Coming Home Delay", "30", "seconds", "0-255"),
                    AdaptationChannel(2, "Leaving Home Delay", "30", "seconds", "0-255"),
                    AdaptationChannel(3, "Footwell Lights Brightness", "100", "%", "0-100"),
                    AdaptationChannel(6, "Daytime Running Lights", "Active", "", "Active/Inactive"),
                    AdaptationChannel(10, "Turn Signal Cycles", "3", "blinks", "1-5")
                ),
                listOf(
                    Equipment("77E", "Adaptive Cruise Control", true),
                    Equipment("8IH", "Xenon Headlights", true),
                    Equipment("PID", "Rain/Light Sensor", true),
                    Equipment("4KF", "Central Locking", true),
                    Equipment("7AL", "Preparation for Tow Hitch", false)
                )
            ),
            ConfigModule(
                "19",
                "Gateway",
                "002500230A2301230223032304",
                listOf(
                    AdaptationChannel(1, "CAN Bus Timing", "Normal", "", "Normal/Fast"),
                    AdaptationChannel(2, "Terminal 15 Wake", "Active", "", "Active/Inactive"),
                    AdaptationChannel(3, "CAN Gateway Mode", "Standard", "", "Standard/Extended")
                ),
                listOf()
            ),
            ConfigModule(
                "5F",
                "Information Electronics",
                "00030005000600004E",
                listOf(
                    AdaptationChannel(1, "Language", "English", "", "Multiple"),
                    AdaptationChannel(2, "Distance Unit", "km", "", "km/miles"),
                    AdaptationChannel(3, "Temperature Unit", "Celsius", "", "C/F"),
                    AdaptationChannel(5, "Clock Format", "24h", "", "12h/24h")
                ),
                listOf(
                    Equipment("7UG", "Navigation System", true),
                    Equipment("9ZX", "Bluetooth", true),
                    Equipment("UI2", "Audi Smartphone Interface", true)
                )
            )
        )

        binding.moduleRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.moduleRecyclerView.adapter = ModuleAdapter(modules) { module ->
            selectModule(module)
        }
    }

    private fun selectModule(module: ConfigModule) {
        selectedModule = module
        binding.selectedModuleText.text = "${module.address} - ${module.name}"

        // Load current data based on active tab
        when (binding.tabLayout.selectedTabPosition) {
            0 -> readLongCoding(module)
            1 -> readEquipmentList(module)
            2 -> readAdaptationValues(module)
        }
    }

    private fun showLongCodingPanel() {
        binding.apply {
            longCodingPanel.visibility = View.VISIBLE
            equipmentPanel.visibility = View.GONE
            adaptationPanel.visibility = View.GONE
        }
    }

    private fun showEquipmentPanel() {
        binding.apply {
            longCodingPanel.visibility = View.GONE
            equipmentPanel.visibility = View.VISIBLE
            adaptationPanel.visibility = View.GONE
        }
    }

    private fun showAdaptationPanel() {
        binding.apply {
            longCodingPanel.visibility = View.GONE
            equipmentPanel.visibility = View.GONE
            adaptationPanel.visibility = View.VISIBLE
        }
    }

    private fun readLongCoding(module: ConfigModule) {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(1000) // Simulate read time

            binding.longCodingInput.setText(module.longCoding)
            validateAndDecodeLongCoding(module.longCoding)

            binding.progressBar.visibility = View.GONE
        }
    }

    private fun validateAndDecodeLongCoding(coding: String) {
        if (coding.length % 2 != 0) {
            binding.codingValidationText.text = "Invalid: Odd number of characters"
            binding.codingValidationText.setTextColor(getColor(android.R.color.holo_red_dark))
            return
        }

        val bytes = coding.chunked(2).mapIndexedNotNull { index, hex ->
            try {
                val value = hex.toInt(16)
                CodingByte(index, decodeByte(index, value))
            } catch (e: Exception) {
                null
            }
        }

        if (bytes.size == coding.length / 2) {
            binding.codingValidationText.text = "Valid coding - ${bytes.size} bytes"
            binding.codingValidationText.setTextColor(getColor(android.R.color.holo_green_dark))
            displayDecodedBits(bytes)
        } else {
            binding.codingValidationText.text = "Invalid: Contains non-hex characters"
            binding.codingValidationText.setTextColor(getColor(android.R.color.holo_red_dark))
        }
    }

    private fun decodeByte(byteIndex: Int, value: Int): List<CodingBit> {
        // Sample decoding - in reality this would use module-specific definitions
        return when (byteIndex) {
            0 -> listOf(
                CodingBit(0, "Coming Home Active", (value and 0x01) != 0),
                CodingBit(1, "Leaving Home Active", (value and 0x02) != 0),
                CodingBit(2, "Daytime Running Lights", (value and 0x04) != 0),
                CodingBit(3, "Cornering Lights", (value and 0x08) != 0)
            )
            1 -> listOf(
                CodingBit(0, "Central Locking Confirmation", (value and 0x01) != 0),
                CodingBit(1, "Comfort Closing", (value and 0x02) != 0),
                CodingBit(2, "Selective Unlocking", (value and 0x04) != 0)
            )
            else -> (0..7).map { bit ->
                CodingBit(bit, "Bit $bit", (value and (1 shl bit)) != 0)
            }
        }
    }

    private fun displayDecodedBits(bytes: List<CodingByte>) {
        binding.decodedBitsLayout.removeAllViews()

        bytes.forEach { byte ->
            val byteLabel = TextView(this).apply {
                text = "Byte ${byte.byteNumber}:"
                textSize = 16f
                setPadding(0, 16, 0, 8)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            binding.decodedBitsLayout.addView(byteLabel)

            byte.bits.forEach { bit ->
                val checkBox = CheckBox(this).apply {
                    text = "${bit.description} (Bit ${bit.bitNumber})"
                    isChecked = bit.enabled
                    setOnCheckedChangeListener { _, isChecked ->
                        updateLongCodingBit(byte.byteNumber, bit.bitNumber, isChecked)
                    }
                }
                binding.decodedBitsLayout.addView(checkBox)
            }
        }
    }

    private fun updateLongCodingBit(byteIndex: Int, bitIndex: Int, enabled: Boolean) {
        val currentCoding = binding.longCodingInput.text.toString()
        val bytes = currentCoding.chunked(2).toMutableList()

        if (byteIndex < bytes.size) {
            var byteValue = bytes[byteIndex].toInt(16)
            if (enabled) {
                byteValue = byteValue or (1 shl bitIndex)
            } else {
                byteValue = byteValue and (1 shl bitIndex).inv()
            }
            bytes[byteIndex] = "%02X".format(byteValue)
            binding.longCodingInput.setText(bytes.joinToString(""))
        }
    }

    private fun writeLongCoding(module: ConfigModule) {
        val newCoding = binding.longCodingInput.text.toString()

        AlertDialog.Builder(this)
            .setTitle("Write Long Coding")
            .setMessage(
                """
                Module: ${module.address} - ${module.name}
                Current: ${module.longCoding}
                New: $newCoding
                
                Are you sure you want to write this coding?
                """.trimIndent()
            )
            .setPositiveButton("Write") { _, _ ->
                performCodingWrite(module, newCoding)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performCodingWrite(module: ConfigModule, coding: String) {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(2000) // Simulate write time

            Toast.makeText(
                this@VehicleConfigurationActivity,
                "Long coding written successfully",
                Toast.LENGTH_SHORT
            ).show()

            binding.progressBar.visibility = View.GONE
        }
    }

    private fun showCodingHelp() {
        AlertDialog.Builder(this)
            .setTitle("Long Coding Help")
            .setMessage(
                """
                Long Coding is a hexadecimal string that configures various features in the module.
                
                Each byte (2 hex characters) contains 8 bits that control different functions.
                
                Tips:
                - Always backup current coding before changes
                - Changes take effect after ignition cycle
                - Some features require additional hardware
                - Invalid coding may cause malfunctions
                """.trimIndent()
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun readEquipmentList(module: ConfigModule) {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(1000)

            binding.equipmentList.removeAllViews()
            module.equipment.forEach { equipment ->
                val checkBox = CheckBox(this@VehicleConfigurationActivity).apply {
                    text = "${equipment.code} - ${equipment.description}"
                    isChecked = equipment.installed
                    tag = equipment
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 8, 0, 8)
                    }
                }
                binding.equipmentList.addView(checkBox)
            }

            binding.progressBar.visibility = View.GONE
        }
    }

    private fun saveEquipmentChanges(module: ConfigModule) {
        val changes = mutableListOf<String>()

        for (i in 0 until binding.equipmentList.childCount) {
            val checkBox = binding.equipmentList.getChildAt(i) as? CheckBox
            checkBox?.let {
                val equipment = it.tag as Equipment
                if (equipment.installed != it.isChecked) {
                    changes.add("${equipment.code}: ${if (it.isChecked) "Add" else "Remove"}")
                }
            }
        }

        if (changes.isEmpty()) {
            Toast.makeText(this, "No changes to save", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Save Equipment Changes")
            .setMessage("Changes:\n${changes.joinToString("\n")}\n\nProceed?")
            .setPositiveButton("Save") { _, _ ->
                performEquipmentWrite()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performEquipmentWrite() {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(2000)

            Toast.makeText(
                this@VehicleConfigurationActivity,
                "Equipment list updated successfully",
                Toast.LENGTH_SHORT
            ).show()

            binding.progressBar.visibility = View.GONE
        }
    }

    private fun readAdaptationValues(module: ConfigModule) {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(1000)

            val adapter = ArrayAdapter(
                this@VehicleConfigurationActivity,
                android.R.layout.simple_spinner_dropdown_item,
                module.adaptationChannels.map { "${it.number} - ${it.name}" }
            )
            binding.adaptationSpinner.adapter = adapter

            binding.adaptationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    displayAdaptationChannel(module.adaptationChannels[position])
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

            if (module.adaptationChannels.isNotEmpty()) {
                displayAdaptationChannel(module.adaptationChannels[0])
            }

            binding.progressBar.visibility = View.GONE
        }
    }

    private fun displayAdaptationChannel(channel: AdaptationChannel) {
        binding.apply {
            adaptationCurrentValue.text = "Current Value: ${channel.currentValue} ${channel.unit}"
            adaptationRange.text = "Range: ${channel.range}"
            adaptationNewValue.setText(channel.currentValue)
        }
    }

    private fun writeSelectedAdaptation() {
        val selectedPosition = binding.adaptationSpinner.selectedItemPosition
        if (selectedPosition < 0) return

        selectedModule?.let { module ->
            val channel = module.adaptationChannels[selectedPosition]
            val newValue = binding.adaptationNewValue.text.toString()

            AlertDialog.Builder(this)
                .setTitle("Write Adaptation")
                .setMessage(
                    """
                    Channel: ${channel.number} - ${channel.name}
                    Current: ${channel.currentValue} ${channel.unit}
                    New: $newValue ${channel.unit}
                    
                    Write new value?
                    """.trimIndent()
                )
                .setPositiveButton("Write") { _, _ ->
                    performAdaptationWrite(channel, newValue)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun performAdaptationWrite(channel: AdaptationChannel, value: String) {
        configScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            delay(1500)

            Toast.makeText(
                this@VehicleConfigurationActivity,
                "Adaptation channel ${channel.number} updated successfully",
                Toast.LENGTH_SHORT
            ).show()

            binding.progressBar.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        configScope.cancel()
    }

    // Adapter for module list
    inner class ModuleAdapter(
        private val modules: List<ConfigModule>,
        private val onItemClick: (ConfigModule) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<ModuleAdapter.ViewHolder>() {

        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val nameText: android.widget.TextView = view.findViewById(android.R.id.text1)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_1, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val module = modules[position]
            holder.nameText.text = "${module.address} - ${module.name}"
            holder.itemView.setOnClickListener { onItemClick(module) }
        }

        override fun getItemCount() = modules.size
    }
}
