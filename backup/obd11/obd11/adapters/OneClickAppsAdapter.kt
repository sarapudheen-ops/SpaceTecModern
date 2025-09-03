package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemOneClickAppBinding
import com.spacetec.diagnostic.obd11.models.OneClickApp

class OneClickAppsAdapter(
    private val apps: List<OneClickApp>,
    private val onAppClick: (OneClickApp) -> Unit
) : RecyclerView.Adapter<OneClickAppsAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOneClickAppBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(apps[position])
    }
    
    override fun getItemCount() = apps.size
    
    inner class ViewHolder(
        private val binding: ItemOneClickAppBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(app: OneClickApp) {
            binding.apply {
                tvAppName.text = app.name
                tvAppDescription.text = app.description
                tvAppCategory.text = app.category
                ivAppIcon.setImageResource(app.icon)
                
                root.setOnClickListener {
                    onAppClick(app)
                }
            }
        }
    }
}
