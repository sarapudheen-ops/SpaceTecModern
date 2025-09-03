package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.activities.VehicleInfoItem
import com.spacetec.diagnostic.databinding.ItemVehicleInfoBinding

class VehicleInfoAdapter : ListAdapter<VehicleInfoItem, VehicleInfoAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemVehicleInfoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemVehicleInfoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: VehicleInfoItem) {
            binding.textLabel.text = item.label
            binding.textValue.text = item.value
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<VehicleInfoItem>() {
        override fun areItemsTheSame(oldItem: VehicleInfoItem, newItem: VehicleInfoItem): Boolean {
            return oldItem.label == newItem.label
        }

        override fun areContentsTheSame(oldItem: VehicleInfoItem, newItem: VehicleInfoItem): Boolean {
            return oldItem == newItem
        }
    }
}
