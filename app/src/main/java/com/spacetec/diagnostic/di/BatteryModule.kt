package com.spacetec.diagnostic.di

import android.content.Context
import com.spacetec.diagnostic.services.battery.BatteryTestingService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BatteryModule {

    @Provides
    @Singleton
    fun provideBatteryTestingService(
        @ApplicationContext context: Context
    ): BatteryTestingService {
        return BatteryTestingService(context)
    }
}
