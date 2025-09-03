package com.spacetec.diagnostic.maxisys.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.maxisys.models.MaxiSysBrand

class MaxiSysBrandAdapter(
    private val brands: List<MaxiSysBrand>,
    private val onBrandClick: (MaxiSysBrand) -> Unit
) : RecyclerView.Adapter<MaxiSysBrandAdapter.BrandViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BrandViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_maxisys_brand, parent, false)
        return BrandViewHolder(view)
    }

    override fun onBindViewHolder(holder: BrandViewHolder, position: Int) {
        val brand = brands[position]
        holder.bind(brand)
    }

    override fun getItemCount(): Int = brands.size

    inner class BrandViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val brandName: TextView = itemView.findViewById(R.id.text_brand_name)

        fun bind(brand: MaxiSysBrand) {
            brandName.text = brand.displayName

            itemView.setOnClickListener {
                onBrandClick(brand)
            }
        }
    }
}
