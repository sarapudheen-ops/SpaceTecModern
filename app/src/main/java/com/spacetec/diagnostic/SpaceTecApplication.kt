package com.spacetec.diagnostic

import android.app.Application
import android.content.Context
import android.os.StrictMode
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.work.Configuration
import com.spacetec.diagnostic.cache.CacheManager
import com.spacetec.diagnostic.core.crash.CrashReporter
import com.spacetec.diagnostic.core.error.ErrorHandler
import com.spacetec.diagnostic.core.performance.PerformanceMonitor
import com.spacetec.diagnostic.network.NetworkMonitor
import com.spacetec.diagnostic.utils.LogManager
import com.spacetec.diagnostic.utils.TimberReleaseTree
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

// Temporarily disabled Hilt imports:
// import dagger.hilt.android.HiltAndroidApp
// import javax.inject.Inject

// @HiltAndroidApp  // Temporarily disabled
class SpaceTecApplication : Application(), Configuration.Provider {
    companion object {
        lateinit var instance: SpaceTecApplication
            private set
    }
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // @Inject lateinit var errorHandler: ErrorHandler  // Temporarily disabled
    private lateinit var errorHandler: ErrorHandler

    // @Inject lateinit var performanceMonitor: PerformanceMonitor  // Temporarily disabled
    private lateinit var performanceMonitor: PerformanceMonitor

    // @Inject lateinit var networkMonitor: NetworkMonitor  // Temporarily disabled
    private lateinit var networkMonitor: NetworkMonitor

    // @Inject lateinit var cacheManager: CacheManager  // Temporarily disabled
    private lateinit var cacheManager: CacheManager

    // Removed offlineManager - only real hardware connections allowed
    // @Inject lateinit var crashReporter: CrashReporter  // Temporarily disabled
    private lateinit var crashReporter: CrashReporter
    override fun onCreate() {
        super.onCreate()
        instance = this
        // Apply saved theme preference
        applyThemePreference()
        // Initialize logging first (doesn't need injection)
        initializeLogging()
        // Initialize file logging
        LogManager.initializeFileLogging(this)
        // Clean up old logs (keep last 7 days)
        applicationScope.launch {
            LogManager.deleteOldLogs(this@SpaceTecApplication, 7)
        }
        // Configure StrictMode for development
        if (BuildConfig.DEBUG) {
            configureStrictMode()
        }
        // Initialize injected dependencies after onCreate completes
        applicationScope.launch {
            initializeInjectedDependencies()
        }
        Timber.d("SpaceTecApplication initialized")
    }
    private fun initializeInjectedDependencies() {
        // Manually initialize dependencies (Hilt disabled temporarily)
        errorHandler = ErrorHandler(this)
        performanceMonitor = PerformanceMonitor(this)
        networkMonitor = NetworkMonitor(this)
        cacheManager = CacheManager(this)
        crashReporter = CrashReporter(this)

        // Initialize crash reporting first
        initializeCrashReporting()
        // Initialize error handling
        initializeErrorHandling()
        // Initialize performance monitoring
        initializePerformanceMonitoring()
        // Initialize network monitoring
        initializeNetworkMonitoring()
        // Initialize cache management
        initializeCacheManagement()
        Timber.d("Dependencies initialized manually")
    }
    private fun applyThemePreference() {
        val sharedPreferences = getSharedPreferences("spacetec_prefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPreferences.getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDarkMode) {
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                AppCompatDelegate.MODE_NIGHT_NO
            }
        )
        Timber.d("Applied theme preference: Dark mode = $isDarkMode")
    }
    private fun initializeCrashReporting() {
        // crashReporter is now injected by Hilt
        crashReporter.initialize()
        // Set up uncaught exception handler
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            crashReporter.logCrash(throwable)
            // Let the default handler handle it after logging
            Thread.getDefaultUncaughtExceptionHandler()?.uncaughtException(thread, throwable)
        }
    }
    private fun initializeLogging() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(TimberReleaseTree())
        }
    }
    private fun initializeErrorHandling() {
        // errorHandler is now injected by Hilt
        errorHandler.initialize()
    }
    private fun initializePerformanceMonitoring() {
        // performanceMonitor is now injected by Hilt
        performanceMonitor.startMonitoring()
    }
    private fun initializeNetworkMonitoring() {
        // networkMonitor is now injected by Hilt
        networkMonitor.startMonitoring()
    }
    private fun initializeCacheManagement() {
        // cacheManager is now injected by Hilt
        cacheManager.initialize()
    }

    // Removed initializeOfflineMode - only real hardware connections allowed
    private fun configureStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build()
        )
    }
    override fun onLowMemory() {
        super.onLowMemory()
        cacheManager.clearMemoryCache()
        performanceMonitor.logLowMemory()
    }
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when (level) {
            TRIM_MEMORY_UI_HIDDEN -> {
                cacheManager.trimMemoryCache(CacheManager.TrimLevel.MODERATE)
            }
            TRIM_MEMORY_RUNNING_MODERATE,
            TRIM_MEMORY_RUNNING_LOW -> {
                cacheManager.trimMemoryCache(CacheManager.TrimLevel.MODERATE)
            }
            TRIM_MEMORY_RUNNING_CRITICAL -> {
                cacheManager.trimMemoryCache(CacheManager.TrimLevel.CRITICAL)
            }
            TRIM_MEMORY_BACKGROUND,
            TRIM_MEMORY_MODERATE,
            TRIM_MEMORY_COMPLETE -> {
                cacheManager.clearMemoryCache()
            }
        }
    }
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) android.util.Log.DEBUG else android.util.Log.ERROR)
            .setExecutor(Executors.newFixedThreadPool(4))
            .build()
}
