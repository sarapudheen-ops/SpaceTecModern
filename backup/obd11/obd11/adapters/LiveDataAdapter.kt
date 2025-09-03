package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemLiveDataObd11Binding
import com.spacetec.diagnostic.obd11.models.LiveDataItem

class LiveDataAdapter(
    private val items: List<LiveDataItem>
) : RecyclerView.Adapter<LiveDataAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLiveDataObd11Binding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }
    
    override fun getItemCount() = items.size
    
    inner class ViewHolder(
        private val binding: ItemLiveDataObd11Binding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(item: LiveDataItem) {
            binding.apply {
                tvDataName.text = item.name
                tvDataValue.text = "${item.value} ${item.unit}"
                
                // Update progress bar if within range
                val value = item.value.toFloatOrNull() ?: 0f
                val progress = ((value - item.min) / (item.max - item.min) * 100).toInt()
                progressBar.progress = progress.coerceIn(0, 100)
            }
        }
    }
}
