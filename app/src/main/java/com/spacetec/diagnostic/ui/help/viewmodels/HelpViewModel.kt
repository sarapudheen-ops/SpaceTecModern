package com.spacetec.diagnostic.ui.help.viewmodels

import androidx.lifecycle.ViewModel
import com.spacetec.diagnostic.R
import com.spacetec.diagnostic.ui.help.models.HelpArticle
import com.spacetec.diagnostic.ui.help.models.HelpCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class HelpViewModel @Inject constructor() : ViewModel() {

    private val _categories = MutableStateFlow<List<HelpCategory>>(emptyList())
    val categories: StateFlow<List<HelpCategory>> = _categories

    private val _articles = MutableStateFlow<List<HelpArticle>>(emptyList())
    val articles: StateFlow<List<HelpArticle>> = _articles

    private val _selectedCategory = MutableStateFlow<HelpCategory?>(null)
    val selectedCategory: StateFlow<HelpCategory?> = _selectedCategory

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private var allArticles = listOf<HelpArticle>()

    fun loadHelpData() {
        _isLoading.value = true

        // Mock data - in production, load from repository
        _categories.value = listOf(
            HelpCategory("1", "Getting Started", "Start here", R.drawable.ic_help_support),
            HelpCategory("2", "Diagnostics", "Diagnostic features", R.drawable.ic_diagnostics_filled),
            HelpCategory("3", "Troubleshooting", "Common issues", R.drawable.ic_build_24),
            HelpCategory("4", "Advanced Features", "Power user features", R.drawable.ic_settings_24)
        )

        allArticles = listOf(
            HelpArticle(
                id = "1",
                title = "How to Connect to Vehicle",
                content = "Learn how to connect...",
                summary = "Quick guide to connect",
                categoryId = "1"
            ),
            HelpArticle(
                id = "2",
                title = "First Scan",
                content = "Perform your first scan...",
                summary = "First scan guide",
                categoryId = "1"
            ),
            HelpArticle(
                id = "3",
                title = "Reading Fault Codes",
                content = "Understanding fault codes...",
                summary = "Understanding DTCs",
                categoryId = "2"
            ),
            HelpArticle(
                id = "4",
                title = "Connection Issues",
                content = "Troubleshoot connection...",
                summary = "Fix connection problems",
                categoryId = "3"
            )
        )

        _articles.value = allArticles
        _isLoading.value = false
    }

    fun selectCategory(category: HelpCategory) {
        _selectedCategory.value = category
        _articles.value = allArticles.filter { it.categoryId == category.id }
        _searchQuery.value = ""
    }

    fun searchArticles(query: String) {
        _searchQuery.value = query
        if (query.isEmpty()) {
            _articles.value = if (_selectedCategory.value != null) {
                allArticles.filter { it.categoryId == _selectedCategory.value?.id }
            } else {
                allArticles
            }
        } else {
            _articles.value = allArticles.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.content.contains(query, ignoreCase = true)
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        searchArticles("")
    }

    fun loadTroubleshootingArticles() {
        val troubleshootingCategory = _categories.value.find { it.name == "Troubleshooting" }
        troubleshootingCategory?.let { selectCategory(it) }
    }
}
