package com.spacetec.diagnostic.ui.help.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.ui.help.models.HelpArticle

class HelpArticleAdapter(
    private val onArticleClick: (HelpArticle) -> Unit
) : RecyclerView.Adapter<HelpArticleAdapter.ArticleViewHolder>() {

    private var articles = listOf<HelpArticle>()

    fun updateArticles(newArticles: List<HelpArticle>) {
        articles = newArticles
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ArticleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArticleViewHolder, position: Int) {
        holder.bind(articles[position])
    }

    override fun getItemCount(): Int = articles.size

    inner class ArticleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleText: TextView = itemView.findViewById(android.R.id.text1)
        private val previewText: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(article: HelpArticle) {
            titleText.text = article.title
            previewText.text = article.content.take(100) + "..."

            itemView.setOnClickListener {
                onArticleClick(article)
            }
        }
    }
}
