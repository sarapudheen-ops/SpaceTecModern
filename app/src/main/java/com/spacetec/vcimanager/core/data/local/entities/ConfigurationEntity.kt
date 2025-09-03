package com.spacetec.vcimanager.core.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "configuration")
data class ConfigurationEntity(
    @PrimaryKey
    val key: String,
    val value: String,
    val type: ConfigurationType,
    val lastUpdated: Long = System.currentTimeMillis()
)

enum class ConfigurationType {
    STRING,
    BOOLEAN,
    INTEGER,
    LONG,
    FLOAT,
    JSON
}
