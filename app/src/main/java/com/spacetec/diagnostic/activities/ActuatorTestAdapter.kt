package com.spacetec.diagnostic.activities

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemActuatorTestBinding
import com.spacetec.diagnostic.models.ActuatorTest

class ActuatorTestAdapter(
    private val onTestClick: (ActuatorTest) -> Unit
) : ListAdapter<ActuatorTest, ActuatorTestAdapter.ActuatorTestViewHolder>(ActuatorTestDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActuatorTestViewHolder {
        val binding = ItemActuatorTestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ActuatorTestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ActuatorTestViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ActuatorTestViewHolder(
        private val binding: ItemActuatorTestBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(test: ActuatorTest) {
            binding.apply {
                textTestName.text = test.name
                textTestDescription.text = test.description
                textModule.text = test.module

                // Set module icon
                imageModule.setImageResource(
                    when (test.module) {
                        "Engine" -> android.R.drawable.ic_menu_manage
                        "ABS" -> android.R.drawable.ic_menu_directions
                        "Body" -> android.R.drawable.ic_menu_gallery
                        else -> android.R.drawable.ic_menu_preferences
                    }
                )

                // Set click listener
                root.setOnClickListener {
                    onTestClick(test)
                }

                // Show warning for certain tests
                if (test.id in listOf("abs_pump", "abs_valve", "fuel_pump")) {
                    imageWarning.visibility = android.view.View.VISIBLE
                } else {
                    imageWarning.visibility = android.view.View.GONE
                }
            }
        }
    }

    class ActuatorTestDiffCallback : DiffUtil.ItemCallback<ActuatorTest>() {
        override fun areItemsTheSame(oldItem: ActuatorTest, newItem: ActuatorTest): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ActuatorTest, newItem: ActuatorTest): Boolean {
            return oldItem == newItem
        }
    }
}
