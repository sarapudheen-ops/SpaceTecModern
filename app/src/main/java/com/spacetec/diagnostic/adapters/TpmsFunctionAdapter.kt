package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemTpmsFunctionBinding
import com.spacetec.diagnostic.models.TpmsFunction

/**
 * Adapter for displaying TPMS functions in a grid layout
 */
class TpmsFunctionAdapter(
    private val onFunctionClick: (TpmsFunction) -> Unit
) : ListAdapter<TpmsFunction, TpmsFunctionAdapter.FunctionViewHolder>(FunctionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FunctionViewHolder {
        val binding = ItemTpmsFunctionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FunctionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FunctionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FunctionViewHolder(
        private val binding: ItemTpmsFunctionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(function: TpmsFunction) {
            binding.textTitle.text = function.title
            binding.textDescription.text = function.description
            binding.imageIcon.setImageResource(function.iconResId)

            binding.root.setOnClickListener {
                onFunctionClick(function)
            }
        }
    }

    private class FunctionDiffCallback : DiffUtil.ItemCallback<TpmsFunction>() {
        override fun areItemsTheSame(oldItem: TpmsFunction, newItem: TpmsFunction): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: TpmsFunction, newItem: TpmsFunction): Boolean {
            return oldItem == newItem
        }
    }
}
