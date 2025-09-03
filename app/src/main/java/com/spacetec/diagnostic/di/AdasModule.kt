package com.spacetec.diagnostic.di

import android.content.Context
import com.spacetec.diagnostic.services.adas.AdasService
import com.spacetec.diagnostic.services.keyprogramming.KeyProgrammingService
import com.spacetec.diagnostic.services.wheelalignment.WheelAlignmentService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dependency injection module for ADAS, Wheel Alignment, and Key Programming services
 */
@Module
@InstallIn(SingletonComponent::class)
object AdasModule {

    @Provides
    @Singleton
    fun provideAdasService(
        @ApplicationContext context: Context
    ): AdasService {
        return AdasService(context)
    }

    @Provides
    @Singleton
    fun provideWheelAlignmentService(
        @ApplicationContext context: Context
    ): WheelAlignmentService {
        return WheelAlignmentService(context)
    }

    @Provides
    @Singleton
    fun provideKeyProgrammingService(
        @ApplicationContext context: Context
    ): KeyProgrammingService {
        return KeyProgrammingService(context)
    }
}
