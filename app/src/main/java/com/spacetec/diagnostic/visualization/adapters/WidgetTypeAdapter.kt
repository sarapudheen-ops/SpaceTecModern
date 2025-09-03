package com.spacetec.diagnostic.visualization.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.visualization.models.WidgetType

class WidgetTypeAdapter(
    private val onItemClick: (WidgetType) -> Unit
) : ListAdapter<WidgetType, WidgetTypeAdapter.WidgetTypeViewHolder>(WidgetTypeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WidgetTypeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_widget_type, parent, false)
        return WidgetTypeViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: WidgetTypeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class WidgetTypeViewHolder(
        itemView: View,
        private val onItemClick: (WidgetType) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.iconView)
        private val titleView: TextView = itemView.findViewById(R.id.titleView)

        fun bind(widgetType: WidgetType) {
            iconView.setImageResource(widgetType.iconRes)
            titleView.text = widgetType.displayName

            itemView.setOnClickListener {
                onItemClick(widgetType)
            }
        }
    }
}

private class WidgetTypeDiffCallback : DiffUtil.ItemCallback<WidgetType>() {
    override fun areItemsTheSame(oldItem: WidgetType, newItem: WidgetType): Boolean {
        return oldItem.name == newItem.name
    }

    override fun areContentsTheSame(oldItem: WidgetType, newItem: WidgetType): Boolean {
        return oldItem == newItem
    }
}
