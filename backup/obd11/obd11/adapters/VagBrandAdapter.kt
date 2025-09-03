package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.VagBrand
import com.spacetec.diagnostic.obd11.models.VagBrandEnum

class VagBrandAdapter(
    private val brands: List<VagBrandEnum>,
    private val onBrandClickListener: (VagBrandEnum) -> Unit
) : RecyclerView.Adapter<VagBrandAdapter.BrandViewHolder>() {

    class BrandViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val logoImageView: ImageView = itemView.findViewById(R.id.image_brand_logo)
        val nameTextView: TextView = itemView.findViewById(R.id.text_brand_name)
        val descriptionTextView: TextView = itemView.findViewById(R.id.text_brand_description)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BrandViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vag_brand, parent, false)
        return BrandViewHolder(view)
    }

    override fun onBindViewHolder(holder: BrandViewHolder, position: Int) {
        val brand = brands[position]
        
        with(holder) {
            // Use placeholder drawable for now until we create the actual resources
            logoImageView.setImageResource(R.drawable.ic_launcher_background)
            nameTextView.text = brand.displayName
            descriptionTextView.text = "${brand.displayName} vehicles"
            
            itemView.setOnClickListener {
                onBrandClickListener(brand)
            }
        }
    }

    override fun getItemCount(): Int = brands.size
}
