package com.spacetec.diagnostic.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.models.DiagnosticResult

class DiagnosticResultAdapter(
    private val results: List<DiagnosticResult>,
    private val onItemClick: (DiagnosticResult) -> Unit
) : RecyclerView.Adapter<DiagnosticResultAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val codeTextView: TextView = view.findViewById(android.R.id.text1)
        val descriptionTextView: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val result = results[position]
        holder.codeTextView.text = result.code
        holder.descriptionTextView.text = "${result.system} - ${result.description}"

        // Color code based on severity
        val color = when (result.severity) {
            "Severe" -> android.R.color.holo_red_dark
            "Moderate" -> android.R.color.holo_orange_dark
            "Minor" -> android.R.color.holo_orange_light
            else -> android.R.color.darker_gray
        }
        holder.codeTextView.setTextColor(ContextCompat.getColor(holder.itemView.context, color))

        holder.itemView.setOnClickListener {
            onItemClick(result)
        }
    }

    override fun getItemCount() = results.size
}
