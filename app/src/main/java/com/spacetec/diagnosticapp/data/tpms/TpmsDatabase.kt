package com.spacetec.diagnosticapp.data.tpms

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database for TPMS (Tire Pressure Monitoring System) data
 */
@Database(
    entities = [
        TpmsReading::class,
        TpmsSensor::class,
        TpmsConfiguration::class,
        TpmsAlert::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(DateConverter::class)
abstract class TpmsDatabase : RoomDatabase() {

    abstract fun tpmsDao(): TpmsDao

    companion object {
        private const val DATABASE_NAME = "tpms_database"

        @Volatile
        private var INSTANCE: TpmsDatabase? = null

        fun getInstance(context: Context): TpmsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TpmsDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Migration from version 1 to 2
         * Example: Adding a new column for rapid pressure loss detection
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add rapid pressure loss rate column to readings
                database.execSQL(
                    "ALTER TABLE tpms_readings ADD COLUMN pressureChangeRate REAL DEFAULT 0"
                )

                // Add index for better query performance
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tpms_readings_vehicleId_timestamp " +
                        "ON tpms_readings(vehicleId, timestamp)"
                )
            }
        }

        /**
         * Migration from version 2 to 3
         * Example: Adding vehicle make and model to configuration
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add vehicle information columns
                database.execSQL(
                    "ALTER TABLE tpms_configurations ADD COLUMN vehicleMake TEXT"
                )
                database.execSQL(
                    "ALTER TABLE tpms_configurations ADD COLUMN vehicleModel TEXT"
                )
                database.execSQL(
                    "ALTER TABLE tpms_configurations ADD COLUMN vehicleYear INTEGER"
                )

                // Add composite index for sensor queries
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tpms_sensors_vehicleId_isActive " +
                        "ON tpms_sensors(vehicleId, isActive)"
                )
            }
        }

        /**
         * Database callback for initial setup
         */
        class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Create indexes for better performance
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tpms_readings_sensorId " +
                        "ON tpms_readings(sensorId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tpms_alerts_isAcknowledged " +
                        "ON tpms_alerts(isAcknowledged)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tpms_alerts_timestamp " +
                        "ON tpms_alerts(timestamp)"
                )
            }
        }

        /**
         * Clear all tables (useful for testing)
         */
        suspend fun clearAllTables(database: TpmsDatabase) {
            database.clearAllTables()
        }
    }
}
