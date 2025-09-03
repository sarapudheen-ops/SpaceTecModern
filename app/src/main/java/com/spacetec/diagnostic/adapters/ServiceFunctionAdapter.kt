package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemServiceFunctionBinding
import com.spacetec.diagnostic.models.ServiceFunction

class ServiceFunctionAdapter(
    private val onItemClick: (ServiceFunction) -> Unit
) : ListAdapter<ServiceFunction, ServiceFunctionAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemServiceFunctionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemServiceFunctionBinding,
        private val onItemClick: (ServiceFunction) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ServiceFunction) {
            binding.textName.text = item.name
            binding.textDescription.text = item.description
            binding.textCategory.text = item.category.name

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ServiceFunction>() {
        override fun areItemsTheSame(oldItem: ServiceFunction, newItem: ServiceFunction): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ServiceFunction, newItem: ServiceFunction): Boolean {
            return oldItem == newItem
        }
    }
}
