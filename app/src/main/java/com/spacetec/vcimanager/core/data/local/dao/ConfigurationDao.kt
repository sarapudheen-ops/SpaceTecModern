package com.spacetec.vcimanager.core.data.local.dao

import androidx.room.*
import com.spacetec.vcimanager.core.data.local.entities.ConfigurationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfigurationDao {
    @Query("SELECT * FROM configuration WHERE `key` = :key")
    suspend fun getConfiguration(key: String): ConfigurationEntity?

    @Query("SELECT * FROM configuration WHERE `key` = :key")
    fun observeConfiguration(key: String): Flow<ConfigurationEntity?>

    @Query("SELECT * FROM configuration")
    suspend fun getAllConfigurations(): List<ConfigurationEntity>

    @Query("SELECT * FROM configuration")
    fun observeAllConfigurations(): Flow<List<ConfigurationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfiguration(configuration: ConfigurationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfigurations(configurations: List<ConfigurationEntity>)

    @Update
    suspend fun updateConfiguration(configuration: ConfigurationEntity)

    @Delete
    suspend fun deleteConfiguration(configuration: ConfigurationEntity)

    @Query("DELETE FROM configuration WHERE `key` = :key")
    suspend fun deleteConfigurationByKey(key: String)

    @Query("DELETE FROM configuration")
    suspend fun deleteAllConfigurations()
}
