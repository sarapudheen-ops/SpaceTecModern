package com.spacetec.vcimanager.core.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: String,
    val username: String,
    val email: String,
    val role: String,
    val isActive: Boolean,
    @ColumnInfo(name = "is_current_user")
    val isCurrentUser: Boolean = false,
    val lastLogin: Date?,
    val createdAt: Date,
    val updatedAt: Date
)
