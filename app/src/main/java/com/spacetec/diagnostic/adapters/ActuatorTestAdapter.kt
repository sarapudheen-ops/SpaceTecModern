package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.ActuatorTest

class ActuatorTestAdapter(
    private val onTestClick: (ActuatorTest) -> Unit
) : ListAdapter<ActuatorTest, ActuatorTestAdapter.TestViewHolder>(TestDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_actuator_test, parent, false)
        return TestViewHolder(view)
    }

    override fun onBindViewHolder(holder: TestViewHolder, position: Int) {
        val test = getItem(position)
        holder.bind(test)
    }

    inner class TestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameTextView: TextView = itemView.findViewById(R.id.textTestName)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.textTestDescription)
        private val moduleTextView: TextView = itemView.findViewById(R.id.textModule)

        fun bind(test: ActuatorTest) {
            nameTextView.text = test.name
            descriptionTextView.text = test.description
            moduleTextView.text = "Module: ${test.module}"

            itemView.setOnClickListener {
                onTestClick(test)
            }
        }
    }

    private class TestDiffCallback : DiffUtil.ItemCallback<ActuatorTest>() {
        override fun areItemsTheSame(oldItem: ActuatorTest, newItem: ActuatorTest): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ActuatorTest, newItem: ActuatorTest): Boolean {
            return oldItem == newItem
        }
    }
}
