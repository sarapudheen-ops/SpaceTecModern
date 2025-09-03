package com.spacetec.diagnostic.activities

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemFreezeFrameBinding

class FreezeFrameAdapter : ListAdapter<FreezeFrameActivity.FreezeFrameItem, FreezeFrameAdapter.FreezeFrameViewHolder>(
    FreezeFrameDiffCallback()
) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FreezeFrameViewHolder {
        val binding = ItemFreezeFrameBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FreezeFrameViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FreezeFrameViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FreezeFrameViewHolder(
        private val binding: ItemFreezeFrameBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: FreezeFrameActivity.FreezeFrameItem) {
            binding.apply {
                textParameterName.text = item.name
                textPid.text = "PID: ${item.pid}"
                textValue.text = "${item.value} ${item.unit}"
            }
        }
    }

    class FreezeFrameDiffCallback : DiffUtil.ItemCallback<FreezeFrameActivity.FreezeFrameItem>() {
        override fun areItemsTheSame(
            oldItem: FreezeFrameActivity.FreezeFrameItem,
            newItem: FreezeFrameActivity.FreezeFrameItem
        ): Boolean {
            return oldItem.pid == newItem.pid
        }

        override fun areContentsTheSame(
            oldItem: FreezeFrameActivity.FreezeFrameItem,
            newItem: FreezeFrameActivity.FreezeFrameItem
        ): Boolean {
            return oldItem == newItem
        }
    }
}
