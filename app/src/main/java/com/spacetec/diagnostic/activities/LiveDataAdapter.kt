package com.spacetec.diagnostic.activities

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemLiveDataBinding
import com.spacetec.diagnostic.models.LiveDataItem

class LiveDataAdapter : ListAdapter<LiveDataItem, LiveDataAdapter.LiveDataViewHolder>(LiveDataDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LiveDataViewHolder {
        val binding = ItemLiveDataBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LiveDataViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LiveDataViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class LiveDataViewHolder(
        private val binding: ItemLiveDataBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LiveDataItem) {
            binding.apply {
                textPidName.text = item.name
                textPidCode.text = "PID: ${item.pid}"
                textValue.text = "${item.value} ${item.unit}"

                // Show min/max if available
                if (item.min != null && item.max != null) {
                    textRange.text = "Range: ${item.min} - ${item.max} ${item.unit}"
                    textRange.visibility = android.view.View.VISIBLE
                } else {
                    textRange.visibility = android.view.View.GONE
                }

                // Color coding based on normal range
                if (item.normalRange != null) {
                    val value = item.value.toDoubleOrNull()
                    if (value != null) {
                        when {
                            value < item.normalRange.start -> {
                                textValue.setTextColor(
                                    ContextCompat.getColor(root.context, android.R.color.holo_blue_dark)
                                )
                                imageStatus.setImageResource(android.R.drawable.ic_dialog_alert)
                                imageStatus.imageTintList = ContextCompat.getColorStateList(
                                    root.context,
                                    android.R.color.holo_blue_dark
                                )
                            }
                            value > item.normalRange.endInclusive -> {
                                textValue.setTextColor(
                                    ContextCompat.getColor(root.context, android.R.color.holo_red_dark)
                                )
                                imageStatus.setImageResource(android.R.drawable.ic_dialog_alert)
                                imageStatus.imageTintList = ContextCompat.getColorStateList(
                                    root.context,
                                    android.R.color.holo_red_dark
                                )
                            }
                            else -> {
                                textValue.setTextColor(
                                    ContextCompat.getColor(root.context, android.R.color.holo_green_dark)
                                )
                                imageStatus.setImageResource(android.R.drawable.ic_menu_compass)
                                imageStatus.imageTintList = ContextCompat.getColorStateList(
                                    root.context,
                                    android.R.color.holo_green_dark
                                )
                            }
                        }
                    }
                } else {
                    // No normal range defined
                    textValue.setTextColor(ContextCompat.getColor(root.context, android.R.color.primary_text_light))
                    imageStatus.setImageResource(android.R.drawable.ic_dialog_info)
                    imageStatus.imageTintList = ContextCompat.getColorStateList(
                        root.context,
                        android.R.color.darker_gray
                    )
                }

                // Add progress bar for values with min/max
                if (item.min != null && item.max != null) {
                    val value = item.value.toDoubleOrNull()
                    if (value != null) {
                        val progress = ((value - item.min) / (item.max - item.min) * 100).toInt()
                        progressBar.progress = progress.coerceIn(0, 100)
                        progressBar.visibility = android.view.View.VISIBLE
                    } else {
                        progressBar.visibility = android.view.View.GONE
                    }
                } else {
                    progressBar.visibility = android.view.View.GONE
                }
            }
        }
    }

    class LiveDataDiffCallback : DiffUtil.ItemCallback<LiveDataItem>() {
        override fun areItemsTheSame(oldItem: LiveDataItem, newItem: LiveDataItem): Boolean {
            return oldItem.pid == newItem.pid
        }

        override fun areContentsTheSame(oldItem: LiveDataItem, newItem: LiveDataItem): Boolean {
            return oldItem == newItem
        }
    }
}
