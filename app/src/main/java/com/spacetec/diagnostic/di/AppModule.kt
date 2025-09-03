package com.spacetec.diagnostic.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // All dependencies (CacheManager, ErrorHandler, PerformanceMonitor, NetworkMonitor, CrashReporter)
    // are already annotated with @Inject constructor and @Singleton, so Hilt can create them automatically
    // No manual provisions needed
}
