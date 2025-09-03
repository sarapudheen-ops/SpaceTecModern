package com.spacetec.diagnostic.di

import android.content.Context
import com.google.gson.Gson
import com.spacetec.diagnostic.services.tpms.TpmsRepository
import com.spacetec.diagnostic.services.tpms.TpmsService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for TPMS dependency injection
 */
@Module
@InstallIn(SingletonComponent::class)
object TpmsModule {

    @Provides
    @Singleton
    fun provideTpmsService(
        @ApplicationContext context: Context
    ): TpmsService {
        return TpmsService(context)
    }

    @Provides
    @Singleton
    fun provideTpmsRepository(
        @ApplicationContext context: Context,
        gson: Gson
    ): TpmsRepository {
        return TpmsRepository(context, gson)
    }

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return Gson()
    }
}
