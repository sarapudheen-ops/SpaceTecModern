package com.spacetec.diagnostic.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.spacetec.diagnostic.database.converters.DatabaseConverters
import com.spacetec.diagnostic.database.dao.*
import com.spacetec.diagnostic.database.entities.*

@Database(
    entities = [
        VehicleEntity::class,
        DiagnosticHistoryEntity::class,
        DTCHistoryEntity::class,
        RepairHistoryEntity::class,
        VehicleProfileEntity::class,
        DiagnosticReportEntity::class,
        DashboardWidgetEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class SpaceTecDatabase : RoomDatabase() {

    abstract fun vehicleDao(): VehicleDao
    abstract fun diagnosticHistoryDao(): DiagnosticHistoryDao
    abstract fun dtcHistoryDao(): DTCHistoryDao
    abstract fun repairHistoryDao(): RepairHistoryDao
    abstract fun vehicleProfileDao(): VehicleProfileDao
    abstract fun diagnosticReportDao(): DiagnosticReportDao
    abstract fun dashboardWidgetDao(): DashboardWidgetDao

    companion object {
        @Volatile
        private var INSTANCE: SpaceTecDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS dashboard_widgets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        widgetType TEXT NOT NULL,
                        dataSource TEXT NOT NULL,
                        label TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        minValue REAL NOT NULL,
                        maxValue REAL NOT NULL,
                        warningThreshold REAL,
                        criticalThreshold REAL,
                        position INTEGER NOT NULL,
                        size TEXT NOT NULL,
                        refreshRate INTEGER NOT NULL,
                        isEnabled INTEGER NOT NULL DEFAULT 1
                    )"""
                )
            }
        }

        fun getDatabase(context: Context): SpaceTecDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SpaceTecDatabase::class.java,
                    "spacetec_diagnostic_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
