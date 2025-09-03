package com.spacetec.diagnostic.maxisys.data

import com.spacetec.diagnostic.maxisys.models.MaxiSysModel
import com.spacetec.diagnostic.maxisys.models.MaxiSysModelData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class MaxiSysVehicleDataManager {

    private val brandModelMap = mapOf(
        "audi" to listOf(
            MaxiSysModel("audi_a3", "A3", "2018-2023", "2.0L TDI"),
            MaxiSysModel("audi_a4", "A4", "2018-2023", "2.0L TFSI"),
            MaxiSysModel("audi_q5", "Q5", "2018-2023", "2.0L TFSI"),
            MaxiSysModel("audi_q7", "Q7", "2018-2023", "3.0L TDI")
        ),
        "bmw" to listOf(
            MaxiSysModel("bmw_3series", "3 Series", "2019-2023", "2.0L TwinPower"),
            MaxiSysModel("bmw_5series", "5 Series", "2017-2023", "3.0L TwinPower"),
            MaxiSysModel("bmw_x3", "X3", "2018-2023", "2.0L TwinPower"),
            MaxiSysModel("bmw_x5", "X5", "2019-2023", "3.0L TwinPower")
        ),
        "mercedes" to listOf(
            MaxiSysModel("mercedes_cclass", "C-Class", "2019-2023", "2.0L Turbo"),
            MaxiSysModel("mercedes_eclass", "E-Class", "2017-2023", "3.0L Turbo"),
            MaxiSysModel("mercedes_glc", "GLC", "2016-2023", "2.0L Turbo"),
            MaxiSysModel("mercedes_gle", "GLE", "2019-2023", "3.0L Turbo")
        ),
        "toyota" to MaxiSysModelData.getModelsForBrand("toyota"),
        "honda" to MaxiSysModelData.getModelsForBrand("honda"),
        "ford" to MaxiSysModelData.getModelsForBrand("ford")
    )

    fun getSupportedBrands(): List<com.spacetec.diagnostic.maxisys.models.MaxiSysBrand> {
        // Map from data.MaxiSysBrand to models.MaxiSysBrand
        return MaxiSysBrand.BRANDS.map { brand ->
            com.spacetec.diagnostic.maxisys.models.MaxiSysBrand(
                id = brand.id,
                name = brand.name,
                displayName = brand.displayName,
                iconResource = getIconResourceForBrand(brand.id)
            )
        }
    }

    private fun getIconResourceForBrand(brandId: String): Int {
        // Return 0 for now, as we don't have the drawable resources defined yet
        return 0
    }

    fun getModelsForBrand(brandId: String): List<MaxiSysModel> {
        return brandModelMap[brandId] ?: emptyList()
    }

    fun getModelsByBrand(brandId: String): List<MaxiSysModel> {
        return brandModelMap[brandId] ?: emptyList()
    }

    fun getModelsByBrandFlow(brandId: String): Flow<List<MaxiSysModel>> = flow {
        // Simulate loading delay
        delay(500)
        emit(getModelsByBrand(brandId))
    }

    fun searchModels(query: String): List<MaxiSysModel> {
        return brandModelMap.values.flatten().filter { model ->
            model.name.contains(query, ignoreCase = true) ||
                model.engineType.contains(query, ignoreCase = true)
        }
    }

    fun getModelById(brandId: String, modelId: String): MaxiSysModel? {
        return getModelsByBrand(brandId).find { it.id == modelId }
    }

    fun getCompatibleProtocols(model: MaxiSysModel): List<String> {
        return when (model.id.substringBefore("_")) {
            "audi", "bmw", "mercedes", "volkswagen" -> listOf(
                "ISO 9141-2",
                "ISO 14230-4 (KWP2000)",
                "ISO 15765-4 (CAN)",
                "SAE J1850 PWM"
            )
            "toy", "hon", "nissan", "mazda" ->
                listOf("ISO 9141-2", "ISO 14230-4 (KWP2000)", "ISO 15765-4 (CAN)")
            else -> listOf("ISO 15765-4 (CAN)", "SAE J1850 VPW", "SAE J1850 PWM")
        }
    }

    companion object {
        private var instance: MaxiSysVehicleDataManager? = null

        fun getInstance(): MaxiSysVehicleDataManager {
            return instance ?: synchronized(this) {
                instance ?: MaxiSysVehicleDataManager().also { instance = it }
            }
        }
    }
}
