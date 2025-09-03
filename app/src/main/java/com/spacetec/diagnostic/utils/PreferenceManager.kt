package com.spacetec.diagnostic.utils

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferenceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        "spacetec_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_HIGH_CONTRAST = "high_contrast"
        private const val KEY_LARGE_TEXT = "large_text"
        private const val KEY_REDUCE_MOTION = "reduce_motion"
        private const val KEY_TOOLTIPS_ENABLED = "tooltips_enabled"
        private const val KEY_TUTORIAL_COMPLETED = "tutorial_completed"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_LAST_HELP_SEARCH = "last_help_search"
        private const val KEY_PREFERRED_LANGUAGE = "preferred_language"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_AUTO_BACKUP = "auto_backup"
        private const val KEY_BACKUP_FREQUENCY = "backup_frequency"
        private const val KEY_LAST_BACKUP_TIME = "last_backup_time"
        private const val KEY_DIAGNOSTIC_TIMEOUT = "diagnostic_timeout"
        private const val KEY_CONNECTION_TIMEOUT = "connection_timeout"
        private const val KEY_ADVANCED_MODE = "advanced_mode"
        private const val KEY_METRIC_UNITS = "metric_units"
    }

    // Onboarding
    fun isOnboardingCompleted(): Boolean = sharedPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    fun setOnboardingCompleted(completed: Boolean) = sharedPreferences.edit().putBoolean(
        KEY_ONBOARDING_COMPLETED,
        completed
    ).apply()

    // Theme
    fun getThemeMode(): String = sharedPreferences.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
    fun setThemeMode(mode: String) = sharedPreferences.edit().putString(KEY_THEME_MODE, mode).apply()

    // Accessibility
    fun isHighContrastEnabled(): Boolean = sharedPreferences.getBoolean(KEY_HIGH_CONTRAST, false)
    fun setHighContrastEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()

    fun isLargeTextEnabled(): Boolean = sharedPreferences.getBoolean(KEY_LARGE_TEXT, false)
    fun setLargeTextEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_LARGE_TEXT, enabled).apply()

    fun isReduceMotionEnabled(): Boolean = sharedPreferences.getBoolean(KEY_REDUCE_MOTION, false)
    fun setReduceMotionEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply()

    // Tooltips
    fun areTooltipsEnabled(): Boolean = sharedPreferences.getBoolean(KEY_TOOLTIPS_ENABLED, true)
    fun setTooltipsEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_TOOLTIPS_ENABLED, enabled).apply()

    // Tutorial
    fun isTutorialCompleted(tutorialId: String): Boolean = sharedPreferences.getBoolean(
        "$KEY_TUTORIAL_COMPLETED:$tutorialId",
        false
    )
    fun setTutorialCompleted(tutorialId: String, completed: Boolean) = sharedPreferences.edit().putBoolean(
        "$KEY_TUTORIAL_COMPLETED:$tutorialId",
        completed
    ).apply()

    // First launch
    fun isFirstLaunch(): Boolean = sharedPreferences.getBoolean(KEY_FIRST_LAUNCH, true)
    fun setFirstLaunch(first: Boolean) = sharedPreferences.edit().putBoolean(KEY_FIRST_LAUNCH, first).apply()

    // Help system
    fun getLastHelpSearch(): String = sharedPreferences.getString(KEY_LAST_HELP_SEARCH, "") ?: ""
    fun setLastHelpSearch(query: String) = sharedPreferences.edit().putString(KEY_LAST_HELP_SEARCH, query).apply()

    // Language
    fun getPreferredLanguage(): String = sharedPreferences.getString(KEY_PREFERRED_LANGUAGE, "en") ?: "en"
    fun setPreferredLanguage(language: String) = sharedPreferences.edit().putString(KEY_PREFERRED_LANGUAGE, language).apply()

    // Notifications
    fun areNotificationsEnabled(): Boolean = sharedPreferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
    fun setNotificationsEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(
        KEY_NOTIFICATIONS_ENABLED,
        enabled
    ).apply()

    // Sound
    fun isSoundEnabled(): Boolean = sharedPreferences.getBoolean(KEY_SOUND_ENABLED, true)
    fun setSoundEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()

    // Vibration
    fun isVibrationEnabled(): Boolean = sharedPreferences.getBoolean(KEY_VIBRATION_ENABLED, true)
    fun setVibrationEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()

    // Auto backup
    fun isAutoBackupEnabled(): Boolean = sharedPreferences.getBoolean(KEY_AUTO_BACKUP, false)
    fun setAutoBackupEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()

    fun getBackupFrequency(): String = sharedPreferences.getString(KEY_BACKUP_FREQUENCY, "WEEKLY") ?: "WEEKLY"
    fun setBackupFrequency(frequency: String) = sharedPreferences.edit().putString(KEY_BACKUP_FREQUENCY, frequency).apply()

    fun getLastBackupTime(): Long = sharedPreferences.getLong(KEY_LAST_BACKUP_TIME, 0)
    fun setLastBackupTime(time: Long) = sharedPreferences.edit().putLong(KEY_LAST_BACKUP_TIME, time).apply()

    // Diagnostic settings
    fun getDiagnosticTimeout(): Int = sharedPreferences.getInt(KEY_DIAGNOSTIC_TIMEOUT, 30) // seconds
    fun setDiagnosticTimeout(timeout: Int) = sharedPreferences.edit().putInt(KEY_DIAGNOSTIC_TIMEOUT, timeout).apply()

    fun getConnectionTimeout(): Int = sharedPreferences.getInt(KEY_CONNECTION_TIMEOUT, 10) // seconds
    fun setConnectionTimeout(timeout: Int) = sharedPreferences.edit().putInt(KEY_CONNECTION_TIMEOUT, timeout).apply()

    // Advanced mode
    fun isAdvancedModeEnabled(): Boolean = sharedPreferences.getBoolean(KEY_ADVANCED_MODE, false)
    fun setAdvancedModeEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_ADVANCED_MODE, enabled).apply()

    // Units
    fun areMetricUnitsEnabled(): Boolean = sharedPreferences.getBoolean(KEY_METRIC_UNITS, true)
    fun setMetricUnitsEnabled(enabled: Boolean) = sharedPreferences.edit().putBoolean(KEY_METRIC_UNITS, enabled).apply()

    // Feature flags
    fun isFeatureEnabled(featureName: String): Boolean = sharedPreferences.getBoolean("feature_$featureName", false)
    fun setFeatureEnabled(featureName: String, enabled: Boolean) = sharedPreferences.edit().putBoolean(
        "feature_$featureName",
        enabled
    ).apply()

    // Generic methods for custom preferences
    fun getString(key: String, defaultValue: String?): String? = sharedPreferences.getString(key, defaultValue)
    fun putString(key: String, value: String?) = sharedPreferences.edit().putString(key, value).apply()

    fun getBoolean(key: String, defaultValue: Boolean): Boolean = sharedPreferences.getBoolean(key, defaultValue)
    fun putBoolean(key: String, value: Boolean) = sharedPreferences.edit().putBoolean(key, value).apply()

    fun getInt(key: String, defaultValue: Int): Int = sharedPreferences.getInt(key, defaultValue)
    fun putInt(key: String, value: Int) = sharedPreferences.edit().putInt(key, value).apply()

    fun getLong(key: String, defaultValue: Long): Long = sharedPreferences.getLong(key, defaultValue)
    fun putLong(key: String, value: Long) = sharedPreferences.edit().putLong(key, value).apply()

    // Clear all preferences
    fun clearAllPreferences() = sharedPreferences.edit().clear().apply()

    // Reset to defaults
    fun resetToDefaults() {
        sharedPreferences.edit().apply {
            putBoolean(KEY_TOOLTIPS_ENABLED, true)
            putBoolean(KEY_NOTIFICATIONS_ENABLED, true)
            putBoolean(KEY_SOUND_ENABLED, true)
            putBoolean(KEY_VIBRATION_ENABLED, true)
            putBoolean(KEY_HIGH_CONTRAST, false)
            putBoolean(KEY_LARGE_TEXT, false)
            putBoolean(KEY_REDUCE_MOTION, false)
            putBoolean(KEY_ADVANCED_MODE, false)
            putBoolean(KEY_METRIC_UNITS, true)
            putString(KEY_THEME_MODE, "SYSTEM")
            putInt(KEY_DIAGNOSTIC_TIMEOUT, 30)
            putInt(KEY_CONNECTION_TIMEOUT, 10)
            apply()
        }
    }
}
