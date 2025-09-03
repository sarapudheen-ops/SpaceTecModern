package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemEcuBinding
import com.spacetec.diagnostic.models.ECU
import com.spacetec.diagnostic.models.ECUStatus

class ECUAdapter(
    private val onECUClick: (ECU) -> Unit
) : ListAdapter<ECU, ECUAdapter.ECUViewHolder>(ECUDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ECUViewHolder {
        val binding = ItemEcuBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ECUViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ECUViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ECUViewHolder(
        private val binding: ItemEcuBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(ecu: ECU) {
            binding.apply {
                textEcuName.text = ecu.name
                textEcuAddress.text = ecu.address
                textProtocol.text = ecu.protocol ?: "Unknown"

                // Set status icon and color based on ECU status
                when (ecu.status) {
                    ECUStatus.ACTIVE -> {
                        imageStatus.setImageResource(android.R.drawable.checkbox_on_background)
                        imageStatus.setColorFilter(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_green_light)
                        )
                        textStatus.text = "Active"
                        textStatus.setTextColor(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_green_light)
                        )
                    }
                    ECUStatus.ERROR -> {
                        imageStatus.setImageResource(android.R.drawable.ic_dialog_alert)
                        imageStatus.setColorFilter(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_red_light)
                        )
                        textStatus.text = "Error"
                        textStatus.setTextColor(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_red_light)
                        )
                    }
                    ECUStatus.WARNING -> {
                        imageStatus.setImageResource(android.R.drawable.ic_dialog_info)
                        imageStatus.setColorFilter(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_orange_light)
                        )
                        textStatus.text = "Warning"
                        textStatus.setTextColor(
                            ContextCompat.getColor(itemView.context, android.R.color.holo_orange_light)
                        )
                    }
                    ECUStatus.INACTIVE -> {
                        imageStatus.setImageResource(android.R.drawable.ic_delete)
                        imageStatus.setColorFilter(
                            ContextCompat.getColor(itemView.context, android.R.color.darker_gray)
                        )
                        textStatus.text = "Inactive"
                        textStatus.setTextColor(
                            ContextCompat.getColor(itemView.context, android.R.color.darker_gray)
                        )
                    }
                    ECUStatus.UNKNOWN -> {
                        imageStatus.setImageResource(android.R.drawable.ic_menu_help)
                        imageStatus.setColorFilter(
                            ContextCompat.getColor(itemView.context, android.R.color.darker_gray)
                        )
                        textStatus.text = "Unknown"
                        textStatus.setTextColor(
                            ContextCompat.getColor(itemView.context, android.R.color.darker_gray)
                        )
                    }
                }

                // Show DTC count if any
                if (ecu.dtcCount > 0) {
                    textDtcCount.text = "${ecu.dtcCount} DTCs"
                    textDtcCount.visibility = android.view.View.VISIBLE

                    // Color based on status
                    when (ecu.status) {
                        ECUStatus.ERROR -> {
                            textDtcCount.setTextColor(
                                ContextCompat.getColor(itemView.context, android.R.color.holo_red_light)
                            )
                        }
                        ECUStatus.WARNING -> {
                            textDtcCount.setTextColor(
                                ContextCompat.getColor(itemView.context, android.R.color.holo_orange_light)
                            )
                        }
                        else -> {
                            textDtcCount.setTextColor(
                                ContextCompat.getColor(itemView.context, android.R.color.secondary_text_dark)
                            )
                        }
                    }
                } else {
                    textDtcCount.visibility = android.view.View.GONE
                }

                // Handle click
                root.setOnClickListener {
                    onECUClick(ecu)
                }
            }
        }
    }

    class ECUDiffCallback : DiffUtil.ItemCallback<ECU>() {
        override fun areItemsTheSame(oldItem: ECU, newItem: ECU): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ECU, newItem: ECU): Boolean {
            return oldItem == newItem
        }
    }
}
