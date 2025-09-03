package com.spacetec.diagnostic.ui.help.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.ui.help.models.HelpCategory

class HelpCategoryAdapter(
    private val onCategoryClick: (HelpCategory) -> Unit
) : RecyclerView.Adapter<HelpCategoryAdapter.CategoryViewHolder>() {

    private var categories = listOf<HelpCategory>()
    private var selectedCategory: HelpCategory? = null

    fun updateCategories(newCategories: List<HelpCategory>) {
        categories = newCategories
        notifyDataSetChanged()
    }

    fun setSelectedCategory(category: HelpCategory?) {
        selectedCategory = category
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(categories[position])
    }

    override fun getItemCount(): Int = categories.size

    inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleText: TextView = itemView.findViewById(android.R.id.text1)
        private val descriptionText: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(category: HelpCategory) {
            titleText.text = category.name
            descriptionText.text = category.description

            itemView.isSelected = category == selectedCategory
            itemView.setOnClickListener {
                onCategoryClick(category)
            }
        }
    }
}
