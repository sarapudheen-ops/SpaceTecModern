package com.spacetec.diagnostic.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.databinding.ActivityControlUnitsBinding

class ControlUnitsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityControlUnitsBinding

    data class ECUInfo(
        val name: String,
        val address: String,
        val status: String,
        val partNumber: String? = null,
        val softwareVersion: String? = null
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityControlUnitsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupECUList()
    }

    private fun setupECUList() {
        // Sample ECU data - in real implementation, this would come from vehicle scan
        val ecuList = listOf(
            ECUInfo("01-Engine Control Module", "0x01", "OK", "03L 906 018 CQ", "SW: 9978"),
            ECUInfo("02-Transmission Control", "0x02", "OK", "02E 927 770 AL", "SW: 3681"),
            ECUInfo("03-ABS/ESP Control", "0x03", "OK", "1K0 907 379 AD", "SW: 0104"),
            ECUInfo("08-HVAC Control", "0x08", "OK", "5Q0 907 426 A", "SW: 0351"),
            ECUInfo("09-Central Electronics", "0x09", "OK", "5Q0 937 084 CK", "SW: 0478"),
            ECUInfo("15-Airbag Control", "0x15", "ERROR", "5Q0 959 655 S", "SW: 0033"),
            ECUInfo("17-Instrument Cluster", "0x17", "OK", "5G0 920 320 B", "SW: 0605"),
            ECUInfo("19-Gateway", "0x19", "OK", "7N0 907 530 Q", "SW: 0194"),
            ECUInfo("44-Steering Assist", "0x44", "OK", "5Q0 909 144 R", "SW: 0910"),
            ECUInfo("5F-Information Control", "0x5F", "OK", "5G0 035 020 F", "SW: 0245")
        )

        // Set up RecyclerView with ECU adapter
        binding.ecuRecyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.ecuRecyclerView.adapter = ECUListAdapter(ecuList) { ecu ->
            // Handle ECU selection
            showECUDetails(ecu)
        }
    }

    private fun showECUDetails(ecu: ECUInfo) {
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(ecu.name)
            .setMessage(
                """
                Address: ${ecu.address}
                Status: ${ecu.status}
                Part Number: ${ecu.partNumber ?: "N/A"}
                Software Version: ${ecu.softwareVersion ?: "N/A"}
                """.trimIndent()
            )
            .setPositiveButton("Read Fault Codes") { _, _ ->
                // Launch fault code reading for this ECU
                val intent = Intent(this, ReadCodesActivity::class.java)
                intent.putExtra("ecu_name", ecu.name)
                intent.putExtra("ecu_address", ecu.address)
                startActivity(intent)
            }
            .setNegativeButton("Measuring Blocks") { _, _ ->
                // Launch live data for this ECU
                val intent = Intent(this, LiveDataActivity::class.java)
                intent.putExtra("ecu_name", ecu.name)
                intent.putExtra("ecu_address", ecu.address)
                startActivity(intent)
            }
            .setNeutralButton("Close", null)
            .show()
    }

    // Simple adapter for ECU list
    inner class ECUListAdapter(
        private val ecuList: List<ECUInfo>,
        private val onItemClick: (ECUInfo) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<ECUListAdapter.ViewHolder>() {

        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val nameText: android.widget.TextView = view.findViewById(android.R.id.text1)
            val statusText: android.widget.TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val ecu = ecuList[position]
            holder.nameText.text = ecu.name
            holder.statusText.text = "${ecu.partNumber ?: ""} - Status: ${ecu.status}"
            holder.itemView.setOnClickListener { onItemClick(ecu) }
        }

        override fun getItemCount() = ecuList.size
    }
}
