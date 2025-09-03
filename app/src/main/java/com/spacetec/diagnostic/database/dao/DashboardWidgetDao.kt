package com.spacetec.diagnostic.database.dao

import androidx.room.*
import com.spacetec.diagnostic.database.entities.DashboardWidgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DashboardWidgetDao {

    @Query("SELECT * FROM dashboard_widgets ORDER BY position ASC")
    suspend fun getAllWidgets(): List<DashboardWidgetEntity>

    @Query("SELECT * FROM dashboard_widgets ORDER BY position ASC")
    fun observeAllWidgets(): Flow<List<DashboardWidgetEntity>>

    @Query("SELECT * FROM dashboard_widgets WHERE id = :widgetId")
    suspend fun getWidget(widgetId: Int): DashboardWidgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidget(widget: DashboardWidgetEntity)

    @Update
    suspend fun updateWidget(widget: DashboardWidgetEntity)

    @Query("DELETE FROM dashboard_widgets WHERE id = :widgetId")
    suspend fun deleteWidget(widgetId: Int)

    @Query("DELETE FROM dashboard_widgets")
    suspend fun deleteAllWidgets()

    @Query("UPDATE dashboard_widgets SET position = :position WHERE id = :widgetId")
    suspend fun updateWidgetPosition(widgetId: Int, position: Int)

    @Query("UPDATE dashboard_widgets SET isEnabled = :enabled WHERE id = :widgetId")
    suspend fun updateWidgetEnabled(widgetId: Int, enabled: Boolean)
}
