package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemFaultCodeBinding
import com.spacetec.diagnostic.obd11.models.FaultCode

class FaultCodesAdapter(
    private val faultCodes: List<FaultCode>,
    private val onFaultCodeClick: (FaultCode) -> Unit
) : RecyclerView.Adapter<FaultCodesAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFaultCodeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(faultCodes[position])
    }
    
    override fun getItemCount() = faultCodes.size
    
    inner class ViewHolder(
        private val binding: ItemFaultCodeBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(faultCode: FaultCode) {
            binding.apply {
                tvFaultCode.text = faultCode.code
                tvFaultDescription.text = faultCode.description
                tvEcuName.text = "${faultCode.ecuName} (${faultCode.ecuAddress})"
                tvFaultStatus.text = faultCode.status
                
                // Set status indicator color
                when {
                    faultCode.isActive -> ivStatusIndicator.setColorFilter(
                        root.context.getColor(android.R.color.holo_red_dark)
                    )
                    faultCode.isPending -> ivStatusIndicator.setColorFilter(
                        root.context.getColor(android.R.color.holo_orange_dark)
                    )
                    else -> ivStatusIndicator.setColorFilter(
                        root.context.getColor(android.R.color.darker_gray)
                    )
                }
                
                root.setOnClickListener {
                    onFaultCodeClick(faultCode)
                }
            }
        }
    }
}
