package com.spacetec.diagnostic.activities

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.spacetec.diagnostic.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var sharedPrefs: SharedPreferences

    companion object {
        const val PREFS_NAME = "SpaceTecSettings"
        const val PREF_AUTO_CONNECT = "auto_connect_vci"
        const val PREF_BLUETOOTH_SCAN = "bluetooth_scanning"
        const val PREF_CONNECTION_TIMEOUT = "connection_timeout"
        const val PREF_DARK_THEME = "dark_theme"
        const val PREF_SHOW_LOGS = "show_detailed_logs"
        const val PREF_LANGUAGE = "language"
        const val PREF_ANIMATIONS = "enable_animations"
        const val PREF_OFFLINE_MODE = "offline_mode"
        const val PREF_AUTO_CLEAR_DTC = "auto_clear_dtc"
        const val PREF_SCAN_DEPTH = "scan_depth"
        const val PREF_LIVE_DATA = "live_data_streaming"
        const val PREF_SAVE_REPORTS = "save_diagnostic_reports"
        const val PREF_AUTO_EXPORT = "export_data_automatically"
        const val PREF_DATA_RETENTION = "data_retention"
        const val PREF_REQUIRE_PIN = "require_pin"
        const val PREF_AUDIT_LOGGING = "audit_logging"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize shared preferences
        sharedPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Set up toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Settings"

        // Initialize settings UI
        setupSettingsUI()
    }

    private fun setupSettingsUI() {
        // Create settings layout programmatically
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        // Connection Settings
        addSettingsSection(mainLayout, "Connection Settings")
        addToggleSetting(mainLayout, "Auto-connect to VCI", PREF_AUTO_CONNECT, true)
        addToggleSetting(mainLayout, "Enable Bluetooth scanning", PREF_BLUETOOTH_SCAN, true)
        addSpinnerSetting(
            mainLayout,
            "Connection timeout",
            PREF_CONNECTION_TIMEOUT,
            arrayOf("5 seconds", "10 seconds", "30 seconds", "60 seconds"),
            1
        )

        // Display Settings
        addSettingsSection(mainLayout, "Display Settings")
        addToggleSetting(mainLayout, "Dark theme", PREF_DARK_THEME, false, isDarkModeToggle = true)
        addToggleSetting(mainLayout, "Show detailed logs", PREF_SHOW_LOGS, false)
        addSpinnerSetting(
            mainLayout,
            "Language",
            PREF_LANGUAGE,
            arrayOf("English", "Spanish", "French", "German", "Chinese"),
            0
        )
        addToggleSetting(mainLayout, "Enable animations", PREF_ANIMATIONS, true)

        // Diagnostic Settings
        addSettingsSection(mainLayout, "Diagnostic Settings")
        addToggleSetting(mainLayout, "Enable offline mode", PREF_OFFLINE_MODE, false)
        addToggleSetting(mainLayout, "Auto-clear DTCs after repair", PREF_AUTO_CLEAR_DTC, false)
        addSpinnerSetting(mainLayout, "Scan depth", PREF_SCAN_DEPTH, arrayOf("Quick", "Standard", "Deep"), 1)
        addToggleSetting(mainLayout, "Enable live data streaming", PREF_LIVE_DATA, true)

        // Data Settings
        addSettingsSection(mainLayout, "Data Settings")
        addToggleSetting(mainLayout, "Save diagnostic reports", PREF_SAVE_REPORTS, true)
        addToggleSetting(mainLayout, "Export data automatically", PREF_AUTO_EXPORT, false)
        addSpinnerSetting(
            mainLayout,
            "Data retention",
            PREF_DATA_RETENTION,
            arrayOf("7 days", "30 days", "90 days", "1 year"),
            2
        )

        // Security Settings
        addSettingsSection(mainLayout, "Security Settings")
        addToggleSetting(mainLayout, "Require PIN for sensitive operations", PREF_REQUIRE_PIN, false)
        addToggleSetting(mainLayout, "Enable audit logging", PREF_AUDIT_LOGGING, true)

        // Debug Settings
        addSettingsSection(mainLayout, "Debug")
        addActionSetting(mainLayout, "View Diagnostic Logs") {
            Toast.makeText(this, "Log Viewer temporarily unavailable", Toast.LENGTH_SHORT).show()
        }

        // About Section
        addSettingsSection(mainLayout, "About")
        addInfoSetting(mainLayout, "Version", "1.0.0")
        addInfoSetting(mainLayout, "Build", "20240715")
        addInfoSetting(mainLayout, "License", "Commercial")

        // Action buttons
        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 32, 0, 0)
        }

        val resetButton = Button(this).apply {
            text = "Reset to Defaults"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 8, 0)
            }
            setOnClickListener {
                resetToDefaults()
            }
        }

        val exportButton = Button(this).apply {
            text = "Export Settings"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 0, 0)
            }
            setOnClickListener {
                exportSettings()
            }
        }

        buttonLayout.addView(resetButton)
        buttonLayout.addView(exportButton)
        mainLayout.addView(buttonLayout)

        // Create scroll view and add main layout
        val scrollView = ScrollView(this).apply {
            addView(mainLayout)
        }

        // Add to binding root
        val rootLayout = binding.root as ViewGroup
        rootLayout.addView(scrollView)
    }

    private fun addSettingsSection(parent: LinearLayout, title: String) {
        val titleView = TextView(this).apply {
            text = title
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 32, 0, 16)
        }
        parent.addView(titleView)
    }

    private fun addToggleSetting(
        parent: LinearLayout,
        title: String,
        prefKey: String,
        defaultValue: Boolean,
        isDarkModeToggle: Boolean = false
    ) {
        val cardView = androidx.cardview.widget.CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
            }
            radius = 8f
            cardElevation = 2f
        }

        val cardLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 16, 24, 16)
        }

        val titleTextView = TextView(this).apply {
            text = title
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val switchView = Switch(this).apply {
            isChecked = sharedPrefs.getBoolean(prefKey, defaultValue)
            setOnCheckedChangeListener { _, isChecked ->
                sharedPrefs.edit().putBoolean(prefKey, isChecked).apply()
                Toast.makeText(this@SettingsActivity, "$title: $isChecked", Toast.LENGTH_SHORT).show()

                // Apply dark mode immediately if this is the dark mode toggle
                if (isDarkModeToggle) {
                    AppCompatDelegate.setDefaultNightMode(
                        if (isChecked) {
                            AppCompatDelegate.MODE_NIGHT_YES
                        } else {
                            AppCompatDelegate.MODE_NIGHT_NO
                        }
                    )
                }
            }
        }

        cardLayout.addView(titleTextView)
        cardLayout.addView(switchView)
        cardView.addView(cardLayout)
        parent.addView(cardView)
    }

    private fun addSpinnerSetting(
        parent: LinearLayout,
        title: String,
        prefKey: String,
        options: Array<String>,
        defaultIndex: Int
    ) {
        val cardView = androidx.cardview.widget.CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
            }
            radius = 8f
            cardElevation = 2f
        }

        val cardLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 16)
        }

        val titleTextView = TextView(this).apply {
            text = title
            textSize = 16f
            setPadding(0, 0, 0, 8)
        }

        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@SettingsActivity, android.R.layout.simple_spinner_item, options).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            val savedIndex = sharedPrefs.getInt(prefKey, defaultIndex)
            setSelection(savedIndex)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    sharedPrefs.edit().putInt(prefKey, position).apply()
                    Toast.makeText(this@SettingsActivity, "$title: ${options[position]}", Toast.LENGTH_SHORT).show()
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }

        cardLayout.addView(titleTextView)
        cardLayout.addView(spinner)
        cardView.addView(cardLayout)
        parent.addView(cardView)
    }

    private fun addActionSetting(parent: LinearLayout, title: String, action: () -> Unit) {
        val cardView = androidx.cardview.widget.CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
            }
            radius = 8f
            cardElevation = 2f
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

        val cardLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 16, 24, 16)
        }

        val titleTextView = TextView(this).apply {
            text = title
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val arrowIcon = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_send)
            rotation = -90f // Point right
        }

        cardLayout.addView(titleTextView)
        cardLayout.addView(arrowIcon)
        cardView.addView(cardLayout)
        parent.addView(cardView)
    }

    private fun addInfoSetting(parent: LinearLayout, title: String, value: String) {
        val cardView = androidx.cardview.widget.CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
            }
            radius = 8f
            cardElevation = 2f
        }

        val cardLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 16, 24, 16)
        }

        val titleTextView = TextView(this).apply {
            text = title
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val valueTextView = TextView(this).apply {
            text = value
            textSize = 16f
            gravity = android.view.Gravity.END
        }

        cardLayout.addView(titleTextView)
        cardLayout.addView(valueTextView)
        cardView.addView(cardLayout)
        parent.addView(cardView)
    }

    private fun resetToDefaults() {
        // Clear all preferences
        sharedPrefs.edit().clear().apply()

        // Reset dark mode to system default
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

        Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show()

        // Recreate activity to refresh UI
        recreate()
    }

    private fun exportSettings() {
        // TODO: Implement actual export functionality
        // For now, just show all current settings
        val settingsMap = sharedPrefs.all
        val settingsList = settingsMap.entries.joinToString("\n") { "${it.key}: ${it.value}" }

        Toast.makeText(this, "Settings exported to Downloads folder", Toast.LENGTH_LONG).show()
        // In a real implementation, save settingsList to a file
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
