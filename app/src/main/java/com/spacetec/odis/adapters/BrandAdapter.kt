package com.spacetec.odis.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.databinding.ItemBrandBinding

class BrandAdapter(
    private val brands: List<BrandItem>,
    private val onBrandClick: (BrandItem) -> Unit
) : RecyclerView.Adapter<BrandAdapter.BrandViewHolder>() {

    data class BrandItem(
        val name: String,
        val iconResId: Int
    )

    inner class BrandViewHolder(private val binding: ItemBrandBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: BrandItem) {
            binding.brandName.text = item.name
            binding.brandIcon.setImageResource(item.iconResId)
            binding.root.setOnClickListener { onBrandClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BrandViewHolder {
        val binding = ItemBrandBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BrandViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BrandViewHolder, position: Int) {
        holder.bind(brands[position])
    }

    override fun getItemCount() = brands.size

    companion object {
        fun getBrandIcon(brandName: String): Int {
            return when (brandName.lowercase()) {
                "volkswagen", "vw" -> R.drawable.ic_vw_logo
                "audi" -> R.drawable.ic_audi_logo
                "seat" -> R.drawable.ic_seat_logo
                "skoda" -> R.drawable.ic_skoda_logo
                "bmw" -> R.drawable.ic_bmw_logo
                "mercedes", "mercedes-benz" -> R.drawable.ic_mercedes_logo
                "toyota" -> R.drawable.ic_toyota_logo
                "honda" -> R.drawable.ic_honda_logo
                "ford" -> R.drawable.ic_ford_logo
                "hyundai" -> R.drawable.ic_hyundai_logo
                "kia" -> R.drawable.ic_kia_logo
                "nissan" -> R.drawable.ic_nissan_logo
                "mazda" -> R.drawable.ic_mazda_logo
                else -> R.drawable.ic_car_brand
            }
        }
    }
}
