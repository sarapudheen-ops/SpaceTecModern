package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemDiagnosticFeatureBinding
import com.spacetec.diagnostic.models.DiagnosticFeature

class DiagnosticFeatureAdapter(
    private val onFeatureClick: (DiagnosticFeature) -> Unit
) : ListAdapter<DiagnosticFeature, DiagnosticFeatureAdapter.FeatureViewHolder>(FeatureDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeatureViewHolder {
        val binding = ItemDiagnosticFeatureBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FeatureViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FeatureViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FeatureViewHolder(
        private val binding: ItemDiagnosticFeatureBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onFeatureClick(getItem(position))
                }
            }
        }

        fun bind(feature: DiagnosticFeature) {
            binding.apply {
                featureIcon.setImageResource(feature.iconResId)
                featureTitle.text = feature.title
                featureDescription.text = feature.description

                // Disable if requires connection but not connected
                root.isEnabled = !feature.requiresConnection || isConnected()
                root.alpha = if (root.isEnabled) 1.0f else 0.5f
            }
        }

        private fun isConnected(): Boolean {
            // This will be updated based on actual connection state
            return true // Placeholder
        }
    }

    class FeatureDiffCallback : DiffUtil.ItemCallback<DiagnosticFeature>() {
        override fun areItemsTheSame(oldItem: DiagnosticFeature, newItem: DiagnosticFeature): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DiagnosticFeature, newItem: DiagnosticFeature): Boolean {
            return oldItem == newItem
        }
    }
}
