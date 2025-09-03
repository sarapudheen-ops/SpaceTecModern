package com.spacetec.diagnostic.ui.help

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.spacetec.diagnostic.R

class HelpArticleActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ARTICLE_ID = "article_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_basic_placeholder)

        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Help Article"
        }

        // TODO: Load and display article based on article ID
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
