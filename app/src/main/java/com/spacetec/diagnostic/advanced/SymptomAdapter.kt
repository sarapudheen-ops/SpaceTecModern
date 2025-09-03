package com.spacetec.diagnostic.advanced

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemSymptomBinding

class SymptomAdapter(
    private val onSymptomSelected: (String, Boolean) -> Unit
) : ListAdapter<String, SymptomAdapter.ViewHolder>(SymptomDiffCallback()) {

    private val selectedSymptoms = mutableSetOf<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSymptomBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    fun updateSelectedSymptoms(symptoms: List<String>) {
        selectedSymptoms.clear()
        selectedSymptoms.addAll(symptoms)
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: ItemSymptomBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(symptom: String) {
            binding.apply {
                textSymptom.text = symptom
                checkboxSymptom.isChecked = selectedSymptoms.contains(symptom)

                root.setOnClickListener {
                    checkboxSymptom.isChecked = !checkboxSymptom.isChecked
                    val isSelected = checkboxSymptom.isChecked

                    if (isSelected) {
                        selectedSymptoms.add(symptom)
                    } else {
                        selectedSymptoms.remove(symptom)
                    }

                    onSymptomSelected(symptom, isSelected)
                }

                checkboxSymptom.setOnClickListener {
                    val isSelected = checkboxSymptom.isChecked

                    if (isSelected) {
                        selectedSymptoms.add(symptom)
                    } else {
                        selectedSymptoms.remove(symptom)
                    }

                    onSymptomSelected(symptom, isSelected)
                }
            }
        }
    }

    class SymptomDiffCallback : DiffUtil.ItemCallback<String>() {
        override fun areItemsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: String, newItem: String): Boolean {
            return oldItem == newItem
        }
    }
}
