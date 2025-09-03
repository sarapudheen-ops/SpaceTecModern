package com.spacetec.diagnostic.data.repository

import com.spacetec.diagnostic.database.dao.DashboardWidgetDao
import com.spacetec.diagnostic.database.entities.DashboardWidgetEntity
import com.spacetec.diagnostic.ui.dashboard.DashboardWidget
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

@Singleton
class VehicleDataRepository @Inject constructor(
    private val widgetDao: DashboardWidgetDao
) {

    data class VehicleData(
        val timestamp: Long,
        val rpm: Float,
        val speed: Float,
        val coolantTemp: Float,
        val fuelLevel: Float
    )

    fun observeVehicleData(): Flow<VehicleData> = flow {
        // In production, this would connect to actual vehicle data
        // For now, emit mock data
        while (true) {
            emit(
                VehicleData(
                    timestamp = System.currentTimeMillis(),
                    rpm = (800..3000).random().toFloat(),
                    speed = (0..120).random().toFloat(),
                    coolantTemp = (80..95).random().toFloat(),
                    fuelLevel = (20..80).random().toFloat()
                )
            )
            kotlinx.coroutines.delay(1000)
        }
    }

    suspend fun saveWidget(widget: DashboardWidget) {
        val entity = DashboardWidgetEntity(
            id = widget.id,
            widgetType = widget.widgetType.name,
            dataSource = widget.dataSource,
            label = widget.label,
            unit = widget.unit,
            minValue = widget.minValue,
            maxValue = widget.maxValue,
            warningThreshold = widget.warningThreshold,
            criticalThreshold = widget.criticalThreshold,
            position = widget.position,
            size = widget.size,
            refreshRate = widget.refreshRate,
            isEnabled = widget.isEnabled
        )
        widgetDao.insertWidget(entity)
    }

    suspend fun deleteWidget(widgetId: Int) {
        widgetDao.deleteWidget(widgetId)
    }

    suspend fun updateWidget(widget: DashboardWidget) {
        val entity = DashboardWidgetEntity(
            id = widget.id,
            widgetType = widget.widgetType.name,
            dataSource = widget.dataSource,
            label = widget.label,
            unit = widget.unit,
            minValue = widget.minValue,
            maxValue = widget.maxValue,
            warningThreshold = widget.warningThreshold,
            criticalThreshold = widget.criticalThreshold,
            position = widget.position,
            size = widget.size,
            refreshRate = widget.refreshRate,
            isEnabled = widget.isEnabled
        )
        widgetDao.updateWidget(entity)
    }

    suspend fun getAllWidgets(): List<DashboardWidget> {
        return widgetDao.getAllWidgets().map { entity ->
            DashboardWidget(
                id = entity.id,
                widgetType = DashboardWidget.WidgetType.valueOf(entity.widgetType),
                dataSource = entity.dataSource,
                label = entity.label,
                unit = entity.unit,
                minValue = entity.minValue,
                maxValue = entity.maxValue,
                warningThreshold = entity.warningThreshold,
                criticalThreshold = entity.criticalThreshold,
                position = entity.position,
                size = entity.size,
                refreshRate = entity.refreshRate,
                isEnabled = entity.isEnabled
            )
        }
    }

    fun observeAllWidgets(): Flow<List<DashboardWidget>> {
        return widgetDao.observeAllWidgets().map { entities ->
            entities.map { entity ->
                DashboardWidget(
                    id = entity.id,
                    widgetType = DashboardWidget.WidgetType.valueOf(entity.widgetType),
                    dataSource = entity.dataSource,
                    label = entity.label,
                    unit = entity.unit,
                    minValue = entity.minValue,
                    maxValue = entity.maxValue,
                    warningThreshold = entity.warningThreshold,
                    criticalThreshold = entity.criticalThreshold,
                    position = entity.position,
                    size = entity.size,
                    refreshRate = entity.refreshRate,
                    isEnabled = entity.isEnabled
                )
            }
        }
    }
}
