package com.spacetec.diagnostic.advanced

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemFlowchartBinding

class FlowchartAdapter(
    private val onItemClick: (DiagnosticFlowchart) -> Unit
) : ListAdapter<DiagnosticFlowchart, FlowchartAdapter.ViewHolder>(FlowchartDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFlowchartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemFlowchartBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(flowchart: DiagnosticFlowchart) {
            binding.apply {
                textTitle.text = flowchart.title
                textDescription.text = flowchart.description
                textEstimatedTime.text = "${flowchart.estimatedTime} min"
                textDifficulty.text = flowchart.difficulty.name
                textStepCount.text = "${flowchart.steps.size} steps"

                // Set difficulty color
                val difficultyColor = when (flowchart.difficulty) {
                    DiagnosticDifficulty.BASIC -> R.color.difficulty_basic
                    DiagnosticDifficulty.INTERMEDIATE -> R.color.difficulty_intermediate
                    DiagnosticDifficulty.ADVANCED -> R.color.difficulty_advanced
                    DiagnosticDifficulty.EXPERT -> R.color.difficulty_expert
                }
                textDifficulty.setTextColor(root.context.getColor(difficultyColor))

                // Set flowchart icon based on type
                val iconRes = when {
                    flowchart.id.contains("engine") -> R.drawable.ic_engine
                    flowchart.id.contains("abs") -> R.drawable.ic_abs
                    flowchart.id.contains("hvac") -> R.drawable.ic_hvac
                    flowchart.id.contains("transmission") -> R.drawable.ic_transmission
                    else -> R.drawable.ic_diagnostic
                }
                imageIcon.setImageResource(iconRes)

                root.setOnClickListener {
                    onItemClick(flowchart)
                }
            }
        }
    }

    class FlowchartDiffCallback : DiffUtil.ItemCallback<DiagnosticFlowchart>() {
        override fun areItemsTheSame(oldItem: DiagnosticFlowchart, newItem: DiagnosticFlowchart): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DiagnosticFlowchart, newItem: DiagnosticFlowchart): Boolean {
            return oldItem == newItem
        }
    }
}
