package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.obd11.models.ECUFunction
import com.spacetec.diagnostic.R

class ECUFunctionAdapter(
    private val functions: List<ECUFunction>,
    private val onFunctionClickListener: (ECUFunction) -> Unit
) : RecyclerView.Adapter<ECUFunctionAdapter.ECUFunctionViewHolder>() {

    inner class ECUFunctionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconImageView: ImageView = itemView.findViewById(R.id.ivFunctionIcon)
        val nameTextView: TextView = itemView.findViewById(R.id.tvFunctionName)
        val descriptionTextView: TextView = itemView.findViewById(R.id.tvFunctionDescription)
        val arrowImageView: ImageView = itemView.findViewById(R.id.ivArrow)
        
        fun bind(function: ECUFunction) {
            iconImageView.setImageResource(function.iconResId)
            nameTextView.text = function.name
            descriptionTextView.text = function.description
            
            itemView.setOnClickListener {
                onFunctionClickListener(function)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ECUFunctionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ecu_function, parent, false)
        return ECUFunctionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ECUFunctionViewHolder, position: Int) {
        holder.bind(functions[position])
    }

    override fun getItemCount(): Int = functions.size
}
