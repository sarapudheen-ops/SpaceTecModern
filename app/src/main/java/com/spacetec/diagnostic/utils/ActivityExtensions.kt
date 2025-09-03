package com.spacetec.diagnostic.utils

import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/**
 * Extension function to handle back press in a modern way
 */
fun AppCompatActivity.onBackPressedCompat(onBackPressed: () -> Unit) {
    onBackPressedDispatcher.addCallback(
        this,
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                onBackPressed()
            }
        }
    )
}
