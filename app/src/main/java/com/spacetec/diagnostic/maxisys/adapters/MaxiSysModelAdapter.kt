package com.spacetec.diagnostic.maxisys.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.maxisys.models.MaxiSysModel

class MaxiSysModelAdapter(
    private val models: List<MaxiSysModel>,
    private val onModelClick: (MaxiSysModel) -> Unit
) : RecyclerView.Adapter<MaxiSysModelAdapter.ModelViewHolder>() {

    inner class ModelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val modelNameText: TextView = itemView.findViewById(R.id.text_model_name)
        private val modelYearText: TextView = itemView.findViewById(R.id.text_year_range)
        private val modelEngineText: TextView = itemView.findViewById(R.id.text_engine_type)

        fun bind(model: MaxiSysModel) {
            modelNameText.text = model.name
            modelYearText.text = model.yearRange

            // Show engine info if available
            if (model.engineType.isNotEmpty()) {
                modelEngineText.visibility = View.VISIBLE
                modelEngineText.text = model.engineType
            } else {
                modelEngineText.visibility = View.GONE
            }

            itemView.setOnClickListener {
                onModelClick(model)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_maxisys_model, parent, false)
        return ModelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        holder.bind(models[position])
    }

    override fun getItemCount(): Int = models.size
}
