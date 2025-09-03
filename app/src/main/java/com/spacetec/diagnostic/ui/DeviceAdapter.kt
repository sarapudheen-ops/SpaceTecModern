package com.spacetec.diagnostic.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemDeviceBinding

class DeviceAdapter(
    private val onDeviceClick: (DeviceInfo) -> Unit
) : ListAdapter<DeviceInfo, DeviceAdapter.DeviceViewHolder>(DeviceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DeviceViewHolder(private val binding: ItemDeviceBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onDeviceClick(getItem(position))
                }
            }
        }

        @SuppressLint("MissingPermission")
        fun bind(deviceInfo: DeviceInfo) {
            when (deviceInfo) {
                is DeviceInfo.Usb -> {
                    val device = deviceInfo.device
                    binding.textViewDeviceName.text = device.deviceName
                    binding.textViewVendorId.text = "Vendor ID: ${device.vendorId}"
                    binding.textViewProductId.text = "Product ID: ${device.productId}"

                    if (device.vendorId == 0x2534 && device.productId == 0x1000) {
                        binding.textViewProductName.text = "MaxiVCI V200 (Official)"
                    } else {
                        binding.root.alpha = 0.7f
                    }
                }
                is DeviceInfo.Bluetooth -> {
                    val device = deviceInfo.device
                    binding.textViewDeviceName.text = device.name ?: "Unknown Bluetooth Device"
                    binding.textViewVendorId.text = "Bluetooth Device"
                    binding.textViewProductId.text = device.address
                    binding.textViewProductName.text = "Bluetooth VCI"
                }
            }
        }
    }

    class DeviceDiffCallback : DiffUtil.ItemCallback<DeviceInfo>() {
        override fun areItemsTheSame(oldItem: DeviceInfo, newItem: DeviceInfo): Boolean {
            return when {
                oldItem is DeviceInfo.Usb && newItem is DeviceInfo.Usb -> oldItem.device.deviceId == newItem.device.deviceId
                oldItem is DeviceInfo.Bluetooth && newItem is DeviceInfo.Bluetooth -> oldItem.device.address == newItem.device.address
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: DeviceInfo, newItem: DeviceInfo): Boolean {
            return when {
                oldItem is DeviceInfo.Usb && newItem is DeviceInfo.Usb -> {
                    oldItem.device.deviceName == newItem.device.deviceName &&
                        oldItem.device.vendorId == newItem.device.vendorId &&
                        oldItem.device.productId == newItem.device.productId
                }
                oldItem is DeviceInfo.Bluetooth && newItem is DeviceInfo.Bluetooth -> {
                    oldItem.device.name == newItem.device.name &&
                        oldItem.device.address == newItem.device.address
                }
                else -> false
            }
        }
    }
}
