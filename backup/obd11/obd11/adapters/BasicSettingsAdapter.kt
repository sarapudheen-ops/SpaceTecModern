package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemBasicSettingBinding
import com.spacetec.diagnostic.obd11.models.BasicSetting

class BasicSettingsAdapter(
    private val settings: List<BasicSetting>,
    private val onSettingClick: (BasicSetting) -> Unit
) : RecyclerView.Adapter<BasicSettingsAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBasicSettingBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(settings[position])
    }
    
    override fun getItemCount() = settings.size
    
    inner class ViewHolder(
        private val binding: ItemBasicSettingBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(setting: BasicSetting) {
            binding.apply {
                tvSettingName.text = setting.name
                tvSettingDescription.text = setting.description
                tvSettingCategory.text = setting.category
                
                root.setOnClickListener {
                    onSettingClick(setting)
                }
            }
        }
    }
}
