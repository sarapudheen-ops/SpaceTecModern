package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.AdaptationOption

class AdaptationOptionsAdapter(
    private val options: List<AdaptationOption>,
    private val onSelectionChanged: (AdaptationOption, Boolean) -> Unit
) : RecyclerView.Adapter<AdaptationOptionsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(android.R.id.checkbox)
        val nameTextView: TextView = view.findViewById(android.R.id.text1)
        val descriptionTextView: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_adaptation_option, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val option = options[position]
        holder.checkBox.isChecked = option.isSelected
        holder.nameTextView.text = option.name
        holder.descriptionTextView.text = option.description
        
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            onSelectionChanged(option, isChecked)
        }
        
        holder.itemView.setOnClickListener {
            holder.checkBox.isChecked = !holder.checkBox.isChecked
        }
    }

    override fun getItemCount() = options.size
}
