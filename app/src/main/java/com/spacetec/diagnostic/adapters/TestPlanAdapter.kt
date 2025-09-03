package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.TestPlan

class TestPlanAdapter(
    private val testPlans: List<TestPlan>,
    private val onItemClick: (TestPlan) -> Unit
) : RecyclerView.Adapter<TestPlanAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTextView: TextView = view.findViewById(android.R.id.text1)
        val descriptionTextView: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val testPlan = testPlans[position]
        holder.nameTextView.text = testPlan.name
        holder.descriptionTextView.text = "${testPlan.category} • ${testPlan.estimatedTime} min"

        holder.itemView.setOnClickListener {
            onItemClick(testPlan)
        }
    }

    override fun getItemCount() = testPlans.size
}
