package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.VagModel

class VagModelAdapter(
    private val models: List<VagModel>,
    private val onModelClickListener: (VagModel) -> Unit
) : RecyclerView.Adapter<VagModelAdapter.ModelViewHolder>() {

    class ModelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconImageView: ImageView = itemView.findViewById(R.id.modelImage)
        val nameTextView: TextView = itemView.findViewById(R.id.modelName)
        val yearsTextView: TextView = itemView.findViewById(R.id.modelYears)
        val descriptionTextView: TextView = itemView.findViewById(R.id.supportedFeatures)
        // Note: no separate arrow view in this layout
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vag_model, parent, false)
        return ModelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        val model = models[position]
        
        with(holder) {
            iconImageView.setImageResource(model.imageResId)
            nameTextView.text = model.name
            yearsTextView.text = "${model.yearFrom} - ${model.yearTo}"
            descriptionTextView.text = model.description
            
            itemView.setOnClickListener {
                onModelClickListener(model)
            }
        }
    }

    override fun getItemCount(): Int = models.size
}
