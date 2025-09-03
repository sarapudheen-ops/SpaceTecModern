package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.DiagnosticFeature

class DiagnosticFeaturesAdapter(
    private val features: List<DiagnosticFeature>,
    private val onFeatureClick: (DiagnosticFeature) -> Unit
) : RecyclerView.Adapter<DiagnosticFeaturesAdapter.FeatureViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeatureViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_diagnostic_feature, parent, false)
        return FeatureViewHolder(view)
    }

    override fun onBindViewHolder(holder: FeatureViewHolder, position: Int) {
        val feature = features[position]
        holder.bind(feature)
    }

    override fun getItemCount(): Int = features.size

    inner class FeatureViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconImageView: ImageView = itemView.findViewById(R.id.feature_icon)
        private val titleTextView: TextView = itemView.findViewById(R.id.feature_title)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.feature_description)
        // Status indicator not available in current layout, so we'll remove its usage

        fun bind(feature: DiagnosticFeature) {
            iconImageView.setImageResource(feature.iconResId)
            titleTextView.text = feature.title
            descriptionTextView.text = feature.description

            // Status indicator not available in current layout
            // Could set icon tint or background color instead if needed

            itemView.setOnClickListener {
                onFeatureClick(feature)
            }
        }
    }
}
