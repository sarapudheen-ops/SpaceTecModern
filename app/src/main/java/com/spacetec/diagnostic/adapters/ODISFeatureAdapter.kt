package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.activities.ODISActivity

class ODISFeatureAdapter(
    private val features: List<ODISActivity.ODISFeature>,
    private val onItemClick: (ODISActivity.ODISFeature) -> Unit
) : RecyclerView.Adapter<ODISFeatureAdapter.FeatureViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeatureViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_odis_feature, parent, false)
        return FeatureViewHolder(view)
    }

    override fun onBindViewHolder(holder: FeatureViewHolder, position: Int) {
        val feature = features[position]
        holder.bind(feature)
        holder.itemView.setOnClickListener { onItemClick(feature) }
    }

    override fun getItemCount(): Int = features.size

    class FeatureViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val featureName: TextView = itemView.findViewById(R.id.featureName)
        private val featureDescription: TextView = itemView.findViewById(R.id.featureDescription)

        fun bind(feature: ODISActivity.ODISFeature) {
            featureName.text = feature.name
            featureDescription.text = feature.description
        }
    }
}
