package com.spacetec.diagnostic.database.di

import android.content.Context
import androidx.room.Room
import com.spacetec.diagnostic.database.SpaceTecDatabase
import com.spacetec.diagnostic.database.dao.*
import com.spacetec.diagnostic.database.repository.*
import com.spacetec.diagnostic.database.utils.DatabaseUtils
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSpaceTecDatabase(@ApplicationContext context: Context): SpaceTecDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            SpaceTecDatabase::class.java,
            "spacetec_diagnostic_database"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideVehicleDao(database: SpaceTecDatabase): VehicleDao {
        return database.vehicleDao()
    }

    @Provides
    fun provideDashboardWidgetDao(database: SpaceTecDatabase): DashboardWidgetDao {
        return database.dashboardWidgetDao()
    }

    @Provides
    fun provideDiagnosticHistoryDao(database: SpaceTecDatabase): DiagnosticHistoryDao {
        return database.diagnosticHistoryDao()
    }

    @Provides
    fun provideDTCHistoryDao(database: SpaceTecDatabase): DTCHistoryDao {
        return database.dtcHistoryDao()
    }

    @Provides
    fun provideRepairHistoryDao(database: SpaceTecDatabase): RepairHistoryDao {
        return database.repairHistoryDao()
    }

    @Provides
    fun provideVehicleProfileDao(database: SpaceTecDatabase): VehicleProfileDao {
        return database.vehicleProfileDao()
    }

    @Provides
    @Singleton
    fun provideDatabaseUtils(
        database: SpaceTecDatabase,
        vehicleRepository: VehicleRepository,
        diagnosticHistoryRepository: DiagnosticHistoryRepository,
        dtcHistoryRepository: DTCHistoryRepository,
        repairHistoryRepository: RepairHistoryRepository
    ): DatabaseUtils {
        return DatabaseUtils(
            database,
            vehicleRepository,
            diagnosticHistoryRepository,
            dtcHistoryRepository,
            repairHistoryRepository
        )
    }
}
