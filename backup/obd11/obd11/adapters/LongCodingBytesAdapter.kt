package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.databinding.ItemLongCodingByteBinding
import com.spacetec.diagnostic.obd11.models.LongCodingByte

class LongCodingBytesAdapter(
    private val bytes: List<LongCodingByte>,
    private val onBitChanged: (LongCodingByte, LongCodingByte.Bit, Boolean) -> Unit
) : RecyclerView.Adapter<LongCodingBytesAdapter.ViewHolder>() {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLongCodingByteBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(bytes[position])
    }
    
    override fun getItemCount() = bytes.size
    
    inner class ViewHolder(
        private val binding: ItemLongCodingByteBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(byte: LongCodingByte) {
            binding.apply {
                tvByteIndex.text = "Byte ${byte.index}"
                tvByteValue.text = String.format("0x%02X", byte.value)
                
                // Setup bit checkboxes
                val checkBoxes = listOf(cb0, cb1, cb2, cb3, cb4, cb5, cb6, cb7)
                
                byte.bits.forEachIndexed { index, bit ->
                    if (index < checkBoxes.size) {
                        checkBoxes[index].apply {
                            isChecked = bit.value
                            text = bit.description.ifEmpty { "Bit $index" }
                            setOnCheckedChangeListener { _, isChecked ->
                                onBitChanged(byte, bit, isChecked)
                            }
                        }
                    }
                }
            }
        }
    }
}
