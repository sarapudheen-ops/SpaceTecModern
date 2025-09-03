package com.spacetec.diagnostic.obd11.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.obd11.models.OBD11MenuItem

class OBD11MenuAdapter(
    private val onItemClick: (OBD11MenuItem) -> Unit
) : RecyclerView.Adapter<OBD11MenuAdapter.MenuViewHolder>() {
    
    private var menuItems: List<OBD11MenuItem> = emptyList()
    
    fun submitList(items: List<OBD11MenuItem>) {
        menuItems = items
        notifyDataSetChanged()
    }

    inner class MenuViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.iv_menu_icon)
        val title: TextView = itemView.findViewById(R.id.tv_menu_title)
        val description: TextView = itemView.findViewById(R.id.tv_menu_description)
        val arrow: ImageView = itemView.findViewById(R.id.iv_arrow)

        fun bind(item: OBD11MenuItem) {
            icon.setImageResource(item.iconResId)
            title.text = item.title
            description.text = item.description
            
            itemView.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MenuViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_obd11_menu, parent, false)
        return MenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: MenuViewHolder, position: Int) {
        holder.bind(menuItems[position])
    }

    override fun getItemCount(): Int = menuItems.size
}
