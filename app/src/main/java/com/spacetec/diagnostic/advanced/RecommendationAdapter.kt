package com.spacetec.diagnostic.advanced

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemRecommendationBinding

class RecommendationAdapter(
    private val onItemClick: (DiagnosticRecommendation) -> Unit
) : ListAdapter<DiagnosticRecommendation, RecommendationAdapter.ViewHolder>(RecommendationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecommendationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemRecommendationBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(recommendation: DiagnosticRecommendation) {
            binding.apply {
                textTitle.text = recommendation.title
                textDescription.text = recommendation.description
                textPriority.text = recommendation.priority.name
                textConfidence.text = "${(recommendation.confidence * 100).toInt()}%"
                textEstimatedCost.text = recommendation.estimatedCost ?: "N/A"
                textEstimatedTime.text = recommendation.estimatedTime ?: "N/A"

                // Set priority color
                val priorityColor = when (recommendation.priority) {
                    Priority.CRITICAL -> R.color.priority_critical
                    Priority.HIGH -> R.color.priority_high
                    Priority.MEDIUM -> R.color.priority_medium
                    Priority.LOW -> R.color.priority_low
                }
                textPriority.setTextColor(root.context.getColor(priorityColor))

                // Set category background
                val categoryColor = when (recommendation.category) {
                    RecommendationCategory.IMMEDIATE_ACTION -> R.color.category_immediate
                    RecommendationCategory.SCHEDULED_MAINTENANCE -> R.color.category_scheduled
                    RecommendationCategory.MONITORING_REQUIRED -> R.color.category_monitoring
                    RecommendationCategory.INFORMATION_ONLY -> R.color.category_info
                }
                cardRecommendation.setCardBackgroundColor(root.context.getColor(categoryColor))

                root.setOnClickListener {
                    onItemClick(recommendation)
                }
            }
        }
    }

    class RecommendationDiffCallback : DiffUtil.ItemCallback<DiagnosticRecommendation>() {
        override fun areItemsTheSame(oldItem: DiagnosticRecommendation, newItem: DiagnosticRecommendation): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DiagnosticRecommendation, newItem: DiagnosticRecommendation): Boolean {
            return oldItem == newItem
        }
    }
}
