package com.spacetec.vcimanager.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.spacetec.vcimanager.core.data.local.converters.DateConverter
import com.spacetec.vcimanager.core.data.local.converters.ListConverter
import com.spacetec.vcimanager.core.data.local.dao.ConfigurationDao
import com.spacetec.vcimanager.core.data.local.dao.UserDao
import com.spacetec.vcimanager.core.data.local.dao.VehicleDao
import com.spacetec.vcimanager.core.data.local.entities.ConfigurationEntity
import com.spacetec.vcimanager.core.data.local.entities.UserEntity
import com.spacetec.vcimanager.core.data.local.entities.VehicleEntity

@Database(
    entities = [
        UserEntity::class,
        VehicleEntity::class,
        ConfigurationEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(
    DateConverter::class,
    ListConverter::class
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun configurationDao(): ConfigurationDao
}
