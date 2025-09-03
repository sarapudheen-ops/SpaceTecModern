package com.spacetec.diagnosticapp.data.tpms

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger/Hilt module for providing TPMS database dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object TpmsDatabaseModule {

    @Provides
    @Singleton
    fun provideTpmsDatabase(@ApplicationContext context: Context): TpmsDatabase {
        return TpmsDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideTpmsDao(database: TpmsDatabase): TpmsDao {
        return database.tpmsDao()
    }

    @Provides
    @Singleton
    fun provideTpmsRepository(tpmsDao: TpmsDao): TpmsRepository {
        return TpmsRepository(tpmsDao)
    }
}
