package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemControlUnitBinding
import com.spacetec.diagnostic.obd11.models.ControlUnit

class ControlUnitsAdapter(
    private val units: List<ControlUnit>,
    private val onUnitClick: (ControlUnit) -> Unit
) : RecyclerView.Adapter<ControlUnitsAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemControlUnitBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(units[position])
    }
    
    override fun getItemCount() = units.size
    
    inner class ViewHolder(
        private val binding: ItemControlUnitBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(unit: ControlUnit) {
            binding.apply {
                tvUnitName.text = unit.name
                tvUnitAddress.text = "Address: ${unit.address}"
                tvPartNumber.text = unit.partNumber
                tvSoftwareVersion.text = "SW: ${unit.softwareVersion}"
                
                if (unit.hasErrors) {
                    tvErrorCount.text = "${unit.dtcCount} errors"
                    tvErrorCount.visibility = android.view.View.VISIBLE
                } else {
                    tvErrorCount.visibility = android.view.View.GONE
                }
                
                root.setOnClickListener {
                    onUnitClick(unit)
                }
            }
        }
    }
}
