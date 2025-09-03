package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.services.adas.AdasService

class AdasSystemAdapter(
    private val onClick: (AdasService.AdasSystem) -> Unit
) : ListAdapter<AdasService.AdasSystem, AdasSystemAdapter.ViewHolder>(Diff) {

    object Diff : DiffUtil.ItemCallback<AdasService.AdasSystem>() {
        override fun areItemsTheSame(oldItem: AdasService.AdasSystem, newItem: AdasService.AdasSystem): Boolean =
            oldItem.type == newItem.type
        override fun areContentsTheSame(oldItem: AdasService.AdasSystem, newItem: AdasService.AdasSystem): Boolean =
            oldItem == newItem
    }

    class ViewHolder(view: View, val onClick: (Int) -> Unit) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(android.R.id.text1)
        fun bind(item: AdasService.AdasSystem) {
            title.text = item.name
            itemView.setOnClickListener { onClick(adapterPosition) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return ViewHolder(view) { pos ->
            getItem(pos)?.let { onClick(it) }
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
