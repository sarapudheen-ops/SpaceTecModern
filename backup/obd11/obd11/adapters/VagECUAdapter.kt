package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.VagECU

class VagECUAdapter(
    private val ecus: List<VagECU>,
    private val onECUClickListener: (VagECU) -> Unit
) : RecyclerView.Adapter<VagECUAdapter.ECUViewHolder>() {

    class ECUViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconImageView: ImageView = itemView.findViewById(R.id.ecuIcon)
        val nameTextView: TextView = itemView.findViewById(R.id.ecuName)
        val addressTextView: TextView = itemView.findViewById(R.id.ecuAddress)
        val supportedFunctionsTextView: TextView = itemView.findViewById(R.id.functionsSupported)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ECUViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vag_ecu, parent, false)
        return ECUViewHolder(view)
    }

    override fun onBindViewHolder(holder: ECUViewHolder, position: Int) {
        val ecu = ecus[position]
        
        with(holder) {
            iconImageView.setImageResource(ecu.iconResId)
            nameTextView.text = ecu.name
            addressTextView.text = "Address: ${ecu.address}"
            
            // Display supported functions count
            val functionsCount = ecu.functions.size
            supportedFunctionsTextView.text = "$functionsCount Functions"
            
            itemView.setOnClickListener {
                onECUClickListener(ecu)
            }
        }
    }

    override fun getItemCount(): Int = ecus.size
}
