package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.ECUScanResult

class ECUScanResultAdapter(
    private val results: List<ECUScanResult>,
    private val onItemClick: (ECUScanResult) -> Unit
) : RecyclerView.Adapter<ECUScanResultAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTextView: TextView = view.findViewById(android.R.id.text1)
        val statusTextView: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val result = results[position]
        holder.nameTextView.text = result.ecu.name
        
        if (result.isOnline) {
            holder.statusTextView.text = "Online - ${result.partNumber}"
            holder.nameTextView.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_green_dark))
        } else {
            holder.statusTextView.text = "Offline"
            holder.nameTextView.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
        }
        
        holder.itemView.setOnClickListener {
            onItemClick(result)
        }
    }

    override fun getItemCount() = results.size
}
