package com.spacetec.diagnostic.activities

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.DTC

class DTCAdapter : ListAdapter<DTC, DTCAdapter.DTCViewHolder>(DTC_COMPARATOR) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DTCViewHolder {
        return DTCViewHolder.create(parent)
    }

    override fun onBindViewHolder(holder: DTCViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    class DTCViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dtcCodeView: TextView = itemView.findViewById(R.id.dtc_code)
        private val dtcDescriptionView: TextView = itemView.findViewById(R.id.dtc_description)

        fun bind(dtc: DTC) {
            dtcCodeView.text = dtc.code
            dtcDescriptionView.text = dtc.description
        }

        companion object {
            fun create(parent: ViewGroup): DTCViewHolder {
                val view: View = LayoutInflater.from(parent.context)
                    .inflate(R.layout.dtc_list_item, parent, false)
                return DTCViewHolder(view)
            }
        }
    }

    companion object {
        private val DTC_COMPARATOR = object : DiffUtil.ItemCallback<DTC>() {
            override fun areItemsTheSame(oldItem: DTC, newItem: DTC): Boolean {
                return oldItem === newItem
            }

            override fun areContentsTheSame(oldItem: DTC, newItem: DTC): Boolean {
                return oldItem.code == newItem.code
            }
        }
    }
}
