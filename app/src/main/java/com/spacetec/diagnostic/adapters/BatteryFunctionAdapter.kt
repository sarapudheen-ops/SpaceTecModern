package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.BatteryFunction

class BatteryFunctionAdapter(
    private val onClick: (BatteryFunction) -> Unit
) : ListAdapter<BatteryFunction, BatteryFunctionAdapter.ViewHolder>(BatteryFunctionDiffCallback) {

    class ViewHolder(itemView: View, val onClick: (BatteryFunction) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(android.R.id.icon)
        private val title: TextView = itemView.findViewById(android.R.id.text1)
        private val subtitle: TextView = itemView.findViewById(android.R.id.text2)
        private var currentItem: BatteryFunction? = null

        init {
            itemView.setOnClickListener {
                currentItem?.let { onClick(it) }
            }
        }

        fun bind(item: BatteryFunction) {
            currentItem = item
            title.text = item.name
            subtitle.text = item.description
            icon.setImageResource(item.icon)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_battery_function, parent, false)
        return ViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }
}

object BatteryFunctionDiffCallback : DiffUtil.ItemCallback<BatteryFunction>() {
    override fun areItemsTheSame(oldItem: BatteryFunction, newItem: BatteryFunction): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: BatteryFunction, newItem: BatteryFunction): Boolean {
        return oldItem == newItem
    }
}
