package com.spacetec.diagnostic.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.spacetec.diagnostic.utils.PreferenceManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeManager @Inject constructor(
    private val preferenceManager: PreferenceManager
) {

    enum class ThemeMode {
        LIGHT,
        DARK,
        SYSTEM
    }

    fun applyTheme(themeMode: ThemeMode) {
        when (themeMode) {
            ThemeMode.LIGHT -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
            ThemeMode.DARK -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }
            ThemeMode.SYSTEM -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }

        // Save the theme preference
        preferenceManager.setThemeMode(themeMode.name)
    }

    fun getCurrentTheme(): ThemeMode {
        val savedTheme = preferenceManager.getThemeMode()
        return try {
            ThemeMode.valueOf(savedTheme)
        } catch (e: IllegalArgumentException) {
            ThemeMode.SYSTEM
        }
    }

    fun initializeTheme() {
        val savedTheme = getCurrentTheme()
        applyTheme(savedTheme)
    }

    fun isDarkMode(context: Context): Boolean {
        val currentNightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun toggleTheme(context: Context) {
        val currentTheme = getCurrentTheme()
        val newTheme = when (currentTheme) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> if (isDarkMode(context)) ThemeMode.LIGHT else ThemeMode.DARK
        }
        applyTheme(newTheme)
    }
}
