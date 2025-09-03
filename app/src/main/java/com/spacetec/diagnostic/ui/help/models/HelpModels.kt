package com.spacetec.diagnostic.ui.help.models

import androidx.annotation.DrawableRes
import java.io.Serializable

data class HelpCategory(
    val id: String,
    val name: String,
    val description: String,
    @DrawableRes val icon: Int,
    val articleCount: Int = 0
) : Serializable

data class HelpArticle(
    val id: String,
    val title: String,
    val content: String,
    val summary: String,
    val categoryId: String,
    val tags: List<String> = emptyList(),
    val isPopular: Boolean = false,
    val difficulty: DifficultyLevel = DifficultyLevel.BEGINNER,
    val estimatedReadTime: Int = 0, // in minutes
    val lastUpdated: Long = System.currentTimeMillis(),
    val helpfulCount: Int = 0,
    val notHelpfulCount: Int = 0,
    val videoUrl: String? = null,
    val relatedArticles: List<String> = emptyList()
) : Serializable

enum class DifficultyLevel(val displayName: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

data class FAQ(
    val id: String,
    val question: String,
    val answer: String,
    val categoryId: String,
    val isPopular: Boolean = false,
    val tags: List<String> = emptyList()
) : Serializable

data class TutorialStep(
    val id: String,
    val title: String,
    val description: String,
    val instruction: String,
    @DrawableRes val image: Int? = null,
    val videoUrl: String? = null,
    val isCompleted: Boolean = false
) : Serializable

data class Tutorial(
    val id: String,
    val title: String,
    val description: String,
    val categoryId: String,
    val steps: List<TutorialStep>,
    val difficulty: DifficultyLevel = DifficultyLevel.BEGINNER,
    val estimatedDuration: Int = 0, // in minutes
    val completionRate: Float = 0f,
    val isCompleted: Boolean = false
) : Serializable

// Predefined help content
object HelpContent {

    fun getCategories(): List<HelpCategory> {
        return listOf(
            HelpCategory(
                id = "getting_started",
                name = "Getting Started",
                description = "Learn the basics of using SpaceTec diagnostic tools",
                icon = com.spacetec.diagnostic.R.drawable.ic_play_arrow_24,
                articleCount = 8
            ),
            HelpCategory(
                id = "device_connection",
                name = "Device Connection",
                description = "How to connect and configure diagnostic devices",
                icon = com.spacetec.diagnostic.R.drawable.ic_bluetooth_device,
                articleCount = 12
            ),
            HelpCategory(
                id = "vehicle_diagnostics",
                name = "Vehicle Diagnostics",
                description = "Understanding diagnostic procedures and results",
                icon = com.spacetec.diagnostic.R.drawable.ic_diagnostics_filled,
                articleCount = 25
            ),
            HelpCategory(
                id = "troubleshooting",
                name = "Troubleshooting",
                description = "Common issues and their solutions",
                icon = com.spacetec.diagnostic.R.drawable.ic_build_24,
                articleCount = 18
            ),
            HelpCategory(
                id = "maintenance",
                name = "Maintenance",
                description = "Vehicle maintenance and service procedures",
                icon = com.spacetec.diagnostic.R.drawable.ic_services_filled,
                articleCount = 15
            ),
            HelpCategory(
                id = "advanced_features",
                name = "Advanced Features",
                description = "Advanced diagnostic techniques and features",
                icon = com.spacetec.diagnostic.R.drawable.ic_tune_24,
                articleCount = 10
            )
        )
    }

    fun getArticles(): List<HelpArticle> {
        return listOf(
            // Getting Started Articles
            HelpArticle(
                id = "first_time_setup",
                title = "First Time Setup",
                content = """
                    Welcome to SpaceTec! This guide will help you get started with your diagnostic tool.
                    
                    ## What You'll Need
                    - SpaceTec diagnostic device
                    - Vehicle with OBD-II port
                    - Android device with Bluetooth
                    
                    ## Step 1: Download the App
                    Make sure you have the latest version of the SpaceTec app installed from the Google Play Store.
                    
                    ## Step 2: Enable Bluetooth
                    Go to your device settings and enable Bluetooth to connect with your diagnostic tool.
                    
                    ## Step 3: Pair Your Device
                    1. Turn on your SpaceTec diagnostic tool
                    2. Open the app and go to Settings > Device Connection
                    3. Select 'Pair New Device'
                    4. Choose your SpaceTec device from the list
                    
                    ## Step 4: Test Connection
                    Connect your diagnostic tool to your vehicle's OBD-II port and test the connection.
                    
                    You're now ready to start diagnosing!
                """.trimIndent(),
                summary = "Learn how to set up your SpaceTec diagnostic tool for the first time",
                categoryId = "getting_started",
                tags = listOf("setup", "bluetooth", "pairing", "first-time"),
                isPopular = true,
                difficulty = DifficultyLevel.BEGINNER,
                estimatedReadTime = 5
            ),

            HelpArticle(
                id = "connecting_bluetooth",
                title = "Connecting via Bluetooth",
                content = """
                    ## Bluetooth Connection Guide
                    
                    ### Prerequisites
                    - Bluetooth enabled on your device
                    - SpaceTec diagnostic tool powered on
                    - Vehicle ignition in ON position
                    
                    ### Connection Steps
                    1. **Enable Bluetooth**: Go to Settings > Bluetooth and turn it on
                    2. **Open SpaceTec App**: Launch the diagnostic application
                    3. **Go to Connection Settings**: Tap the connection icon in the toolbar
                    4. **Search for Devices**: Tap 'Search for Devices'
                    5. **Select Your Device**: Choose your SpaceTec tool from the list
                    6. **Pair Device**: Confirm pairing when prompted
                    
                    ### Troubleshooting Connection Issues
                    - Ensure devices are within 10 feet of each other
                    - Restart Bluetooth on your phone
                    - Clear Bluetooth cache in Android settings
                    - Make sure the diagnostic tool is not connected to another device
                    
                    ### Connection Status Indicators
                    - 🔴 Red: Not connected
                    - 🟡 Yellow: Connecting
                    - 🟢 Green: Connected and ready
                """.trimIndent(),
                summary = "Step-by-step guide to connect your diagnostic tool via Bluetooth",
                categoryId = "device_connection",
                tags = listOf("bluetooth", "connection", "pairing", "troubleshooting"),
                isPopular = true,
                difficulty = DifficultyLevel.BEGINNER,
                estimatedReadTime = 3
            ),

            HelpArticle(
                id = "reading_dtc_codes",
                title = "Reading Diagnostic Trouble Codes (DTCs)",
                content = """
                    ## Understanding DTCs
                    
                    Diagnostic Trouble Codes (DTCs) are standardized codes that indicate specific problems in your vehicle's systems.
                    
                    ### DTC Format
                    DTCs follow a specific format: **P0XXX**
                    - **P**: Powertrain (P), Body (B), Chassis (C), Network (U)
                    - **0**: Generic (0) or Manufacturer-specific (1)
                    - **XXX**: Specific fault code
                    
                    ### How to Read DTCs
                    1. **Connect to Vehicle**: Ensure your diagnostic tool is connected
                    2. **Select Vehicle**: Choose your vehicle make, model, and year
                    3. **Go to Diagnostics**: Tap the 'Diagnostics' button
                    4. **Read Codes**: Select 'Read Fault Codes'
                    5. **View Results**: Review the codes and their descriptions
                    
                    ### Understanding Code Types
                    - **Active/Current**: Problems currently present
                    - **Pending**: Issues detected but not yet confirmed
                    - **Permanent**: Serious emissions-related codes
                    - **History**: Previously detected codes that may have been cleared
                    
                    ### Next Steps
                    - Research the specific code online
                    - Check related systems
                    - Consult repair manuals
                    - Consider professional diagnosis for complex issues
                """.trimIndent(),
                summary = "Learn how to read and interpret diagnostic trouble codes",
                categoryId = "vehicle_diagnostics",
                tags = listOf("dtc", "codes", "diagnostics", "troubleshooting"),
                isPopular = true,
                difficulty = DifficultyLevel.INTERMEDIATE,
                estimatedReadTime = 7
            ),

            HelpArticle(
                id = "live_data_monitoring",
                title = "Live Data Monitoring",
                content = """
                    ## Real-Time Vehicle Data
                    
                    Live data monitoring allows you to see real-time information from your vehicle's sensors and systems.
                    
                    ### Accessing Live Data
                    1. Connect to your vehicle
                    2. Go to 'Diagnostics' > 'Live Data'
                    3. Select the parameters you want to monitor
                    4. Start monitoring
                    
                    ### Key Parameters to Monitor
                    - **Engine RPM**: Engine speed
                    - **Vehicle Speed**: Current speed
                    - **Coolant Temperature**: Engine temperature
                    - **Intake Air Temperature**: Air temperature entering engine
                    - **Throttle Position**: Accelerator position
                    - **Fuel Pressure**: Fuel system pressure
                    - **O2 Sensor Values**: Oxygen sensor readings
                    
                    ### Recording Data
                    - Use the record function to save data sessions
                    - Export data for analysis
                    - Create graphs and charts
                    
                    ### Diagnostic Applications
                    - Monitor engine performance
                    - Detect intermittent problems
                    - Verify repairs
                    - Optimize fuel efficiency
                    
                    ### Tips for Effective Monitoring
                    - Start with key parameters
                    - Monitor during different driving conditions
                    - Look for patterns and anomalies
                    - Compare with normal values
                """.trimIndent(),
                summary = "Monitor real-time vehicle data for advanced diagnostics",
                categoryId = "vehicle_diagnostics",
                tags = listOf("live-data", "monitoring", "sensors", "real-time"),
                difficulty = DifficultyLevel.INTERMEDIATE,
                estimatedReadTime = 6
            )
        )
    }

    fun getFAQs(): List<FAQ> {
        return listOf(
            FAQ(
                id = "faq_1",
                question = "What vehicles are compatible with SpaceTec?",
                answer = "SpaceTec is compatible with all vehicles manufactured after 1996 (in the US) and 2001 (in Europe) that have an OBD-II port. This includes most cars, light trucks, and SUVs.",
                categoryId = "getting_started",
                isPopular = true,
                tags = listOf("compatibility", "obd-ii", "vehicles")
            ),
            FAQ(
                id = "faq_2",
                question = "Why won't my device connect?",
                answer = "Common connection issues include: Bluetooth not enabled, device not in pairing mode, interference from other devices, or the diagnostic tool not being properly connected to the vehicle's OBD-II port.",
                categoryId = "troubleshooting",
                isPopular = true,
                tags = listOf("connection", "bluetooth", "troubleshooting")
            ),
            FAQ(
                id = "faq_3",
                question = "What does 'No Communication' mean?",
                answer = "'No Communication' typically means the diagnostic tool cannot establish communication with the vehicle's computer. Check that the ignition is on, the OBD-II connector is properly seated, and try a different vehicle if possible.",
                categoryId = "troubleshooting",
                isPopular = true,
                tags = listOf("communication", "error", "obd-ii")
            ),
            FAQ(
                id = "faq_4",
                question = "How do I clear diagnostic codes?",
                answer = "To clear codes: 1) Connect to your vehicle, 2) Go to Diagnostics > Read Codes, 3) Tap 'Clear Codes', 4) Confirm the action. Note: Only clear codes after addressing the underlying issue.",
                categoryId = "vehicle_diagnostics",
                isPopular = true,
                tags = listOf("clear-codes", "dtc", "diagnostics")
            ),
            FAQ(
                id = "faq_5",
                question = "Can I use SpaceTec on multiple vehicles?",
                answer = "Yes, you can use SpaceTec on multiple vehicles. The app will store information for each vehicle separately, including diagnostic history and vehicle-specific settings.",
                categoryId = "getting_started",
                tags = listOf("multiple-vehicles", "storage", "history")
            )
        )
    }
}
