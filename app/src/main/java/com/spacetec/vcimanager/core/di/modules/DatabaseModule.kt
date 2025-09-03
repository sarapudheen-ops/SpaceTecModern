package com.spacetec.vcimanager.core.di.modules

import android.content.Context
import androidx.room.Room
import com.spacetec.vcimanager.core.data.local.AppDatabase
import com.spacetec.vcimanager.core.data.local.dao.ConfigurationDao
import com.spacetec.vcimanager.core.data.local.dao.UserDao
import com.spacetec.vcimanager.core.data.local.dao.VehicleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "spacetec_database"

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideUserDao(database: AppDatabase): UserDao =
        database.userDao()

    @Provides
    @Singleton
    fun provideVehicleDao(database: AppDatabase): VehicleDao =
        database.vehicleDao()

    @Provides
    @Singleton
    fun provideConfigurationDao(database: AppDatabase): ConfigurationDao =
        database.configurationDao()
}
