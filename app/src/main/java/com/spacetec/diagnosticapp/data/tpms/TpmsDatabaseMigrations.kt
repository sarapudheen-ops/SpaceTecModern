package com.spacetec.diagnosticapp.data.tpms

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database migration scripts for TPMS database
 * Contains all migration paths for database schema updates
 */
object TpmsDatabaseMigrations {

    /**
     * Migration from version 3 to 4
     * Adds support for multiple vehicles per sensor and location tracking
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Add GPS location to readings
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN latitude REAL"
            )
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN longitude REAL"
            )

            // Add sensor rotation tracking
            database.execSQL(
                "ALTER TABLE tpms_sensors ADD COLUMN rotationCount INTEGER DEFAULT 0"
            )

            // Create a sensor history table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_sensor_history (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    sensorId TEXT NOT NULL,
                    vehicleId TEXT NOT NULL,
                    position TEXT NOT NULL,
                    installedDate INTEGER NOT NULL,
                    removedDate INTEGER,
                    FOREIGN KEY (sensorId) REFERENCES tpms_sensors(sensorId) ON DELETE CASCADE
                )
            """
            )

            // Add index for sensor history queries
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_tpms_sensor_history_sensorId " +
                    "ON tpms_sensor_history(sensorId)"
            )
        }
    }

    /**
     * Migration from version 4 to 5
     * Adds predictive maintenance features
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Add wear level tracking
            database.execSQL(
                "ALTER TABLE tpms_sensors ADD COLUMN estimatedWearLevel REAL DEFAULT 0"
            )

            // Add mileage tracking
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN mileage INTEGER"
            )

            // Create maintenance schedule table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_maintenance_schedule (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    sensorId TEXT NOT NULL,
                    maintenanceType TEXT NOT NULL,
                    scheduledDate INTEGER NOT NULL,
                    completedDate INTEGER,
                    notes TEXT,
                    FOREIGN KEY (sensorId) REFERENCES tpms_sensors(sensorId) ON DELETE CASCADE
                )
            """
            )

            // Add pressure trend analysis
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN pressureTrend TEXT"
            )
        }
    }

    /**
     * Migration from version 5 to 6
     * Adds fleet management support
     */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Create fleet table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_fleets (
                    fleetId TEXT PRIMARY KEY NOT NULL,
                    fleetName TEXT NOT NULL,
                    description TEXT,
                    createdDate INTEGER NOT NULL
                )
            """
            )

            // Add fleet reference to configurations
            database.execSQL(
                "ALTER TABLE tpms_configurations ADD COLUMN fleetId TEXT"
            )

            // Create driver assignment table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_driver_assignments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    vehicleId TEXT NOT NULL,
                    driverId TEXT NOT NULL,
                    assignedDate INTEGER NOT NULL,
                    unassignedDate INTEGER,
                    FOREIGN KEY (vehicleId) REFERENCES tpms_configurations(vehicleId) ON DELETE CASCADE
                )
            """
            )

            // Add compliance tracking
            database.execSQL(
                "ALTER TABLE tpms_alerts ADD COLUMN complianceFlag INTEGER DEFAULT 0"
            )
        }
    }

    /**
     * Migration from version 6 to 7
     * Adds advanced analytics and reporting features
     */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Create analytics summary table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_analytics_summary (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    vehicleId TEXT NOT NULL,
                    reportDate INTEGER NOT NULL,
                    avgPressure REAL,
                    avgTemperature REAL,
                    alertCount INTEGER,
                    efficiencyScore REAL,
                    FOREIGN KEY (vehicleId) REFERENCES tpms_configurations(vehicleId) ON DELETE CASCADE
                )
            """
            )

            // Add seasonal adjustment factors
            database.execSQL(
                "ALTER TABLE tpms_configurations ADD COLUMN winterPressureAdjustment REAL DEFAULT 0"
            )
            database.execSQL(
                "ALTER TABLE tpms_configurations ADD COLUMN summerPressureAdjustment REAL DEFAULT 0"
            )

            // Create cost tracking table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_cost_tracking (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    vehicleId TEXT NOT NULL,
                    costType TEXT NOT NULL,
                    amount REAL NOT NULL,
                    currency TEXT DEFAULT 'USD',
                    costDate INTEGER NOT NULL,
                    description TEXT,
                    FOREIGN KEY (vehicleId) REFERENCES tpms_configurations(vehicleId) ON DELETE CASCADE
                )
            """
            )
        }
    }

    /**
     * Migration from version 7 to 8
     * Adds integration with external systems
     */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Add sync status tracking
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN syncStatus TEXT DEFAULT 'PENDING'"
            )
            database.execSQL(
                "ALTER TABLE tpms_readings ADD COLUMN syncTimestamp INTEGER"
            )

            // Create integration log table
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tpms_sync_log (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    entityType TEXT NOT NULL,
                    entityId TEXT NOT NULL,
                    syncDirection TEXT NOT NULL,
                    syncStatus TEXT NOT NULL,
                    syncTimestamp INTEGER NOT NULL,
                    errorMessage TEXT
                )
            """
            )

            // Add external system IDs
            database.execSQL(
                "ALTER TABLE tpms_sensors ADD COLUMN externalId TEXT"
            )
            database.execSQL(
                "ALTER TABLE tpms_configurations ADD COLUMN externalSystemId TEXT"
            )
        }
    }

    /**
     * Get all migrations for database builder
     */
    fun getAllMigrations(): Array<Migration> {
        return arrayOf(
            TpmsDatabase.MIGRATION_1_2,
            TpmsDatabase.MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8
        )
    }

    /**
     * Helper function to safely add column if it doesn't exist
     */
    private fun addColumnIfNotExists(
        database: SupportSQLiteDatabase,
        tableName: String,
        columnName: String,
        columnType: String,
        defaultValue: String? = null
    ) {
        val cursor = database.query("PRAGMA table_info($tableName)")
        var columnExists = false

        while (cursor.moveToNext()) {
            val name = cursor.getString(cursor.getColumnIndex("name"))
            if (name == columnName) {
                columnExists = true
                break
            }
        }
        cursor.close()

        if (!columnExists) {
            val defaultClause = if (defaultValue != null) " DEFAULT $defaultValue" else ""
            database.execSQL("ALTER TABLE $tableName ADD COLUMN $columnName $columnType$defaultClause")
        }
    }
}
