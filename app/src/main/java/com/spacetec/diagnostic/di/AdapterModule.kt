package com.spacetec.diagnostic.di

import android.content.Context
import com.spacetec.diagnostic.adapter.AdapterIntegrationManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AdapterModule {

    @Provides
    @Singleton
    fun provideAdapterIntegrationManager(
        @ApplicationContext context: Context
    ): AdapterIntegrationManager {
        return AdapterIntegrationManager(context)
    }
}
